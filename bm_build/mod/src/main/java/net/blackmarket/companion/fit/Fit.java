package net.blackmarket.companion.fit;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.datafixers.util.Either;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Function;

/**
 * 3.2j: THE PACK'S STRUCTURES FIT THEIR GROUND. The game sets a structure down by one point - the ground (or the sea floor) at
 * one chunk's centre - whatever the land round it does: a big one hangs off a slope or sinks into a hill, and an Underwater
 * Kingdom can reach the shore. With the mod, the whole footprint is looked at first (fit.json, from mod/fit_data.py): if it
 * doesn't fit, the best-fitting spot a chunk or two away is used, the structure itself unchanged (the same pieces, laid by the
 * game's own rules there). A structure under the sea that finds no spot under water across its whole footprint isn't laid
 * at all. Only the pack's structures; only new ground: what's built stays, and without the mod the game places them as ever.
 */
public final class Fit {
	private Fit() {}

	record Rule(String mode, int[] rect, int pad, int tol, int depth) {}
	record Score(double score, boolean fits, boolean wet) {}

	private static Map<Identifier, Rule> rules;
	private static final ThreadLocal<Boolean> BUSY = ThreadLocal.withInitial(() -> false);
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("bmcompanion");

	static Rule rule(Identifier id) {
		if (rules == null) {
			Map<Identifier, Rule> m = new HashMap<>();
			try (Reader r = new InputStreamReader(Objects.requireNonNull(Fit.class.getResourceAsStream("/data/bmcompanion/fit.json")))) {
				for (Map.Entry<String, JsonElement> e : JsonParser.parseReader(r).getAsJsonObject().entrySet()) {
					JsonObject o = e.getValue().getAsJsonObject();
					int[] rect = null;
					if (o.has("r")) { var a = o.getAsJsonArray("r"); rect = new int[] { a.get(0).getAsInt(), a.get(1).getAsInt(), a.get(2).getAsInt(), a.get(3).getAsInt() }; }
					m.put(Identifier.parse(e.getKey()), new Rule(o.get("m").getAsString(), rect, o.get("pad").getAsInt(), o.get("tol").getAsInt(), o.get("d").getAsInt()));
				}
			} catch (Exception ex) {
				LOG.warn("Black Market structure fitting didn't load: {}", ex.toString());
			}
			rules = m;
		}
		return id == null ? null : rules.get(id);
	}

	private static Map<Identifier, Rule> rules() { rule(null); return rules; }

	/** 26.4: the generation context hands out a HolderGetter.Provider, which can't name a structure - so each of the pack's
	 * structures (the rules' ids) is looked up and compared. Remembered per structure: they're fixed while a world is open. */
	private static final Map<Structure, Optional<Identifier>> IDS = java.util.Collections.synchronizedMap(new java.util.IdentityHashMap<>());

	private static Identifier idOf(Structure.GenerationContext ctx, Structure self) {
		return IDS.computeIfAbsent(self, s -> {
			var getter = ctx.registryAccess().lookup(Registries.STRUCTURE);
			if (getter.isEmpty()) return Optional.empty();
			for (Identifier id : rules().keySet()) {
				var h = getter.get().get(net.minecraft.resources.ResourceKey.create(Registries.STRUCTURE, id));
				if (h.isPresent() && h.get().value() == s) return Optional.of(id);
			}
			return Optional.empty();
		}).orElse(null);
	}

	/** the game's own choice, or a better-fitting one nearby (find: the game's choice for a given start chunk) */
	public static Optional<Structure.GenerationStub> fit(Structure self, Structure.GenerationContext ctx, Optional<Structure.GenerationStub> found,
			Function<Structure.GenerationContext, Optional<Structure.GenerationStub>> find) {
		if (found.isEmpty() || BUSY.get()) return found;
		Identifier id = idOf(ctx, self);
		Rule rule = id == null ? null : rule(id);
		if (rule == null) return found;
		BUSY.set(true);
		try {
			Structure.GenerationStub stub = fixed(found.get(), rule);
			Score here = score(ctx, stub, rule);
			if (here.fits()) return Optional.of(stub);
			Structure.GenerationStub best = stub; Score bestS = here;
			ChunkPos c = ctx.chunkPos();
			for (int ring = 1; ring <= 2; ring++) {
				for (int dx = -ring; dx <= ring; dx++) for (int dz = -ring; dz <= ring; dz++) {
					if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) continue;
					Structure.GenerationContext there = new Structure.GenerationContext(ctx.registryAccess(), ctx.chunkGenerator(), ctx.biomeSource(), ctx.climateSampler(),
						ctx.randomState(), ctx.structureTemplateManager(), ctx.seed(), new ChunkPos(c.x() + dx, c.z() + dz), ctx.heightAccessor(), ctx.validBiome());
					Optional<Structure.GenerationStub> o = find.apply(there);
					if (o.isEmpty()) continue;
					Structure.GenerationStub s = fixed(o.get(), rule);
					Score sc = score(there, s, rule);
					if (better(sc, bestS)) { best = s; bestS = sc; }
				}
				if (bestS.fits()) break;
			}
			if (DEBUG) LOG.info("fit: {} at {} -> {} ({} -> {}, fits {}, {})", id, stub.position(), best.position(),
				String.format("%.1f", here.score()), String.format("%.1f", bestS.score()), bestS.fits(), bestS.wet() || rule.mode().equals("land") ? "laid" : "not laid");
			// (under the sea, a spot that reaches dry land or the shallows is no spot - an uneven floor is: it's settled when built)
			if (!bestS.wet() && !rule.mode().equals("land")) return Optional.empty();
			return Optional.of(best);
		} finally {
			BUSY.set(false);
		}
	}

	/** a fitting spot first, then (anything) one that's all over water, then the more level */
	static boolean better(Score a, Score b) {
		if (a.fits() != b.fits()) return a.fits();
		if (a.wet() != b.wet()) return a.wet();
		return a.score() < b.score();
	}

	/** the stub with its pieces laid once (so the footprint read is the one built) */
	static Structure.GenerationStub fixed(Structure.GenerationStub s, Rule rule) {
		if (rule.rect() != null || s.generator().right().isPresent()) return s;
		StructurePiecesBuilder b = s.getPiecesBuilder();
		return new Structure.GenerationStub(s.position(), Either.right(b));
	}

	static Score score(Structure.GenerationContext ctx, Structure.GenerationStub s, Rule rule) {
		int x0, z0, x1, z1;
		BlockPos p = s.position();
		if (rule.rect() != null) {
			x0 = p.getX() + rule.rect()[0]; z0 = p.getZ() + rule.rect()[1];
			x1 = x0 + rule.rect()[2] - 1; z1 = z0 + rule.rect()[3] - 1;
		} else {
			StructurePiecesBuilder b = s.getPiecesBuilder();
			if (b.isEmpty()) return new Score(0, true, true);
			BoundingBox bb = b.getBoundingBox();
			x0 = bb.minX(); z0 = bb.minZ(); x1 = bb.maxX(); z1 = bb.maxZ();
		}
		x0 -= rule.pad(); z0 -= rule.pad(); x1 += rule.pad(); z1 += rule.pad();
		int nx = Math.min(7, Math.max(2, (x1 - x0) / 6 + 1)), nz = Math.min(7, Math.max(2, (z1 - z0) / 6 + 1));
		int lo = Integer.MAX_VALUE, hi = Integer.MIN_VALUE, bad = 0, n = 0;
		boolean land = rule.mode().equals("land");
		for (int i = 0; i < nx; i++) for (int k = 0; k < nz; k++) {
			int x = x0 + (x1 - x0) * i / (nx - 1), z = z0 + (z1 - z0) * k / (nz - 1);
			int top = ctx.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
			int floor = ctx.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, ctx.heightAccessor(), ctx.randomState());
			int depth = top - floor;
			n++;
			if (land) {
				if (depth > 0) bad++;
				lo = Math.min(lo, top); hi = Math.max(hi, top);
			} else {
				if (depth < Math.max(1, rule.depth())) bad++;
				lo = Math.min(lo, floor); hi = Math.max(hi, floor);
			}
		}
		int spread = rule.mode().equals("float") ? 0 : hi - lo;
		return new Score(spread + 30.0 * bad / n, bad == 0 && spread <= rule.tol(), bad == 0);
	}
}
