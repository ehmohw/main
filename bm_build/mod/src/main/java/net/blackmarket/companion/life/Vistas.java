package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.blackmarket.companion.body.Crew;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 5.9: THE LAY OF THE LAND. The owner: "Allow followers in the field to react to large fires, lava lakes (above ground or below ground), the ocean... tall mountain peaks, etc." What there is to be seen from where you stand, really seen: a fan of looks all round you, every few
 * seconds. One of them stops, turns to it and says so, and now and then another answers. Each thing once in twenty minutes, and not the same one again till you've been well away from it. Lines: vistas.txt (vs.*).
 *   fire: eight or more blocks alight    lava, sea: a good stretch of it    peak: high up, with the land dropping away    mount: a mountain from below    cave: a great hollow, underground    falls: water (or lava) coming down eight blocks or more
 */
final class Vistas {
	private Vistas() {}
	private static final class At { final Map<String, Integer> said = new HashMap<>(); final Map<String, BlockPos> where = new HashMap<>(); String owed = ""; UUID spoke; Vec3 look; int due; boolean second; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	static void stopping() { PLAYERS.clear(); }

	/** (Life, each second, for each player) */
	static void tick(ServerLevel lv, ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		if (crew.isEmpty() || fight || p.isSpectator() || pp.sleeping || Chatter.hushed(p)) { a.owed = ""; return; }
		if (!a.owed.isEmpty()) {
			if (Life.now < a.due) return; boolean ok = say(p, a, crew);
			if (ok && !a.second && crew.size() > 1 && Life.chance(0.4)) { a.second = true; a.due = Life.now + 130; } else if (ok || Life.now > a.due + (a.second ? 100 : 400)) a.owed = "";
			return;
		}
		if ((Life.now / 20 + Math.abs(p.getUUID().hashCode())) % 4 != 0) return;
		Object[] v = see(lv, p, a); if (v == null) return;
		String k = (String) v[0]; a.owed = k; a.look = (Vec3) v[1]; a.due = Life.now; a.second = false; a.said.put(k, Life.now); a.where.put(k, p.blockPosition());
	}
	private static boolean fresh(At a, String k, ServerPlayer p) { int t = a.said.getOrDefault(k, -1000000); if (Life.now >= t && Life.now - t < 24000) return false; BlockPos b = a.where.get(k); return b == null || Life.now - t > 72000 || b.distSqr(p.blockPosition()) > 160 * 160; }

	private static Object[] see(ServerLevel lv, ServerPlayer p, At a) {
		Vec3 eye = p.getEyePosition(); BlockPos at = p.blockPosition(); boolean sky = lv.canSeeSky(at.above()), over = lv.dimension() == Level.OVERWORLD; if (p.isInWater()) return null;
		if (fresh(a, "fire", p)) {
			int n = 0; Vec3 m = Vec3.ZERO; for (BlockPos b : BlockPos.betweenClosed(at.offset(-14, -5, -14), at.offset(14, 9, 14))) if (lv.getBlockState(b).getBlock() instanceof BaseFireBlock && !lv.getBlockState(b.below()).is(net.minecraft.world.level.block.Blocks.NETHERRACK)) { n++; m = m.add(Vec3.atCenterOf(b)); }
			if (n >= 8) return new Object[] { "fire", m.scale(1.0 / n) };
		}
		Set<BlockPos> lava = new HashSet<>(), sea = new HashSet<>(), fall = new HashSet<>(); Vec3 l = Vec3.ZERO, s = Vec3.ZERO, w = null, up = null; int far = 0, open = 0, high = 0, deep = 0; double top = 0, reach = 0; int yaws = 28;
		for (int i = 0; i < yaws; i++) for (float pitch : new float[] { 38, 28, 20, 15, 11, 8, 5, 3, 1.5f, -4, -16, -28 }) {
			Vec3 d = Vec3.directionFromRotation(pitch, i * 360f / yaws); double len = pitch < 12 ? 72 : 40;
			var h = lv.clip(new ClipContext(eye, eye.add(d.scale(len)), ClipContext.Block.VISUAL, ClipContext.Fluid.ANY, p)); boolean miss = h.getType() == HitResult.Type.MISS; double dist = miss ? len : h.getLocation().distanceTo(eye); BlockPos b = h.getBlockPos();
			if (!lv.isLoaded(b)) continue;
			if (pitch == -4) reach += dist; if (miss && (pitch == -4 || pitch == 5)) open++;
			if (pitch == 20 && dist > 34) deep++;
			if (miss) continue; var f = lv.getFluidState(b);
			if (!f.isEmpty() && !f.isSource() && w == null && tall(lv, b)) { fall.add(b.immutable()); w = Vec3.atCenterOf(b); }
			if (f.is(FluidTags.LAVA) && f.isSource()) { if (lava.add(b.immutable())) l = l.add(Vec3.atCenterOf(b)); }
			else if (f.is(FluidTags.WATER) && f.isSource()) { if (sea.add(b.immutable())) { s = s.add(Vec3.atCenterOf(b)); if (dist > 22) far++; } }
			else if (f.isEmpty() && pitch < 0 && dist > 28 && b.getY() - at.getY() > 14) { high++; if (b.getY() > top) { top = b.getY(); up = Vec3.atCenterOf(b); } }
		}
		if (lava.size() >= (lv.dimension() == Level.NETHER ? 40 : 11) && fresh(a, "lava", p)) return new Object[] { "lava", l.scale(1.0 / lava.size()) };
		if (w != null && !lv.dimension().equals(Level.NETHER) && fresh(a, "falls", p)) return new Object[] { "falls", w };
		if (over && sky && sea.size() >= 28 && far >= 14 && fresh(a, "sea", p)) { Vec3 m = s.scale(1.0 / sea.size()); if (ocean(lv, BlockPos.containing(m)) || sea.stream().filter(b -> ocean(lv, b)).count() > sea.size() / 2) return new Object[] { "sea", m }; }
		if (over && sky && at.getY() >= 130 && open >= yaws && deep >= 9 && fresh(a, "peak", p)) return new Object[] { "peak", eye.add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(30)) };
		if (over && sky && high >= 9 && top - at.getY() > 26 && fresh(a, "mount", p)) return new Object[] { "mount", up };
		if (over && !sky && at.getY() < lv.getSeaLevel() - 4 && lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, at) == 0 && reach / yaws > 24 && roof(lv, at) > 14 && fresh(a, "cave", p)) return new Object[] { "cave", eye.add(p.getLookAngle().scale(20)) };
		return null;
	}
	private static boolean ocean(ServerLevel lv, BlockPos b) { return lv.isLoaded(b) && lv.getBiome(b).unwrapKey().map(k -> k.identifier().getPath().contains("ocean")).orElse(false); }
	private static int roof(ServerLevel lv, BlockPos at) { for (int y = 1; y < 40; y++) if (!lv.getBlockState(at.above(y)).isAir()) return y; return 40; }
	/** falling, and eight blocks of it or more */
	private static boolean tall(ServerLevel lv, BlockPos b) { int n = 1; for (int y = 1; y < 12 && falling(lv, b.above(y)); y++) n++; for (int y = 1; y < 12 && falling(lv, b.below(y)); y++) n++; return falling(lv, b) && n >= 8; }
	private static boolean falling(ServerLevel lv, BlockPos b) { var t = lv.getBlockState(b); return !t.getFluidState().isEmpty() && t.hasProperty(net.minecraft.world.level.block.LiquidBlock.LEVEL) && t.getValue(net.minecraft.world.level.block.LiquidBlock.LEVEL) >= 8; }

	private static boolean say(ServerPlayer p, At a, List<Life.S> crew) {
		List<Life.S> can = new ArrayList<>(); for (Life.S st : crew) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 20 && !st.f.getUUID().equals(a.spoke)) can.add(st); if (can.isEmpty() && !a.second) can.addAll(crew);
		String k = "vs." + a.owed, line = null; Life.S who = null; int best = -1;
		for (Life.S st : can) { String s = Dangers.word(st.r.key, k); if (s == null || s.isEmpty()) continue; int n = Math.min(Heard.ago(st.r.key, s), 240) + Rooms.rnd(60); if (n > best) { best = n; who = st; line = s; } }
		if (who == null) return true; if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("VISTA {} {} {}", a.owed, who.r.key, line); boolean bad = a.owed.equals("fire"), stern = Modes.stern(who.f);
		if (!Words.say(p, who.f, line, Chatter.Kind.REACT, bad ? stern ? "angry" : "worried" : a.owed.equals("lava") || a.owed.equals("cave") ? "surprised" : "happy", "")) return false;
		a.spoke = who.f.getUUID(); TamableAnimal f = who.f; Vec3 at = a.look; boolean still = !Life.busy(who) && !f.isPassenger();
		if (still && at != null) {
			float yaw = Care.toward(f.position(), at); if (f.getNavigation().isDone()) Life.hold(who, yaw, 70); Life.gesture(f, a.owed.equals("mount") || a.owed.equals("falls") ? "lookup" : bad ? "point" : a.owed.equals("peak") ? "stretch" : who.r.animal() ? "wag" : "point", 40, -1);
			for (int i = 0; i < 6; i++) Duo.later(1 + i * 10, () -> { if (!f.isRemoved()) f.getLookControl().setLookAt(at); });
		}
		if (!bad) { Bonds.Memo m = Bonds.of(p.getUUID(), who.r.key); long day = Hearts.day(p); if (m.places.getOrDefault("vista", -1L) != day) { m.places.put("vista", day); Memory.gain(who, 1); Bonds.touch(); } }
		return true;
	}
}
