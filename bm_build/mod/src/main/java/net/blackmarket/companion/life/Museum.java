package net.blackmarket.companion.life;

import com.google.gson.Gson;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.blackmarket.venues.VenueData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 5.7, the owner: "I also wanted to add a venue for Fishy's museum so players can place it anywhere". A frame named "Museum" makes one: Fishy sets up beside it (his desk self, the pack's: show him things and ask for his pages just as at the market), and every
 * block of glass within eight blocks is a case, with one of his replicas in it and a plaque on the side that's open. It's the one collection, the world's (bm:cab), as in the Black Market's hall; which wing is out is the venue's own.
 * More of them than cases: other ones each morning. The replicas are pictures, never saved. Fishy himself is saved as he is at the market, and goes with the frame.
 */
public final class Museum {
	private Museum() {}
	static final class Ex { String w, wn, k, m, n; int c; }
	private static Ex[] all;
	private static Ex[] all() {
		if (all == null) try (var in = Museum.class.getResourceAsStream("/data/bmcompanion/cabinet.json")) { all = new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Ex[].class); } catch (Exception e) { all = new Ex[0]; }
		return all;
	}
	private static final class Shown { final List<Entity> out = new ArrayList<>(); String key = ""; ServerLevel lv; }
	private static final Map<String, Shown> OUT = new HashMap<>();
	static void stopping() { for (Shown s : OUT.values()) for (Entity e : s.out) e.discard(); OUT.clear(); }

	/** the wings there are, by name, in order */
	private static List<String> wings() { List<String> l = new ArrayList<>(); for (Ex x : all()) if (!l.contains(x.wn)) l.add(x.wn); return l; }
	public static String showing(VenueData.Venue v) { var w = wings(); return v.show < 1 || v.show > w.size() ? "Everything" : w.get(v.show - 1); }
	public static void next(VenueData.Venue v) { v.show = (v.show + 1) % (wings().size() + 1); VenueData.dirty = true; }
	private static CompoundTag got(MinecraftServer s) { return s.getCommandStorage().get(Identifier.fromNamespaceAndPath("bm", "cab")).getCompound("got").orElse(new CompoundTag()); }
	public static String count(MinecraftServer s) { CompoundTag g = got(s); int n = 0; for (Ex x : all()) if (g.contains(x.k)) n++; return n + " of " + all().length; }
	public static void pages(ServerPlayer p) { p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack().withSuppressedOutput(), "execute as " + p.getStringUUID() + " at @s run function bm:p145/cab/main"); }

	/** glass you can see into: whole blocks of it, any color */
	public static boolean glass(net.minecraft.world.level.block.state.BlockState b) { String n = BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath(); return n.equals("glass") || n.endsWith("_glass"); }

	static void run(MinecraftServer sv) {
		if (Life.now % 40 != 21) return;
		var ven = VenueData.get().venues;
		OUT.entrySet().removeIf(e -> { if (ven.containsKey(e.getKey())) return false; clear(e.getValue()); return true; });
		for (VenueData.Venue v : ven.values()) {
			if (v.kind() != VenueData.Type.MUSEUM) continue;
			ServerLevel lv = net.blackmarket.venues.Venues.levelOf(sv, v.dim); BlockPos at = new BlockPos(v.x, v.y, v.z); Shown s = OUT.computeIfAbsent(v.id, k -> new Shown());
			boolean near = lv != null && lv.isPositionEntityTicking(at) && lv.players().stream().anyMatch(p -> p.distanceToSqr(Vec3.atCenterOf(at)) < 48 * 48);
			if (!near) { clear(s); continue; }
			if (v.open) fishy(lv, v, at); else gone(sv, v);
			if (!v.open) { clear(s); continue; }
			show(lv, v, at, s);
		}
	}
	private static void clear(Shown s) { for (Entity e : s.out) if (!e.isRemoved()) e.discard(); s.out.clear(); s.key = ""; }

	private static Direction face(ServerLevel lv, BlockPos b) { for (Direction d : new Direction[] { Direction.SOUTH, Direction.NORTH, Direction.EAST, Direction.WEST }) if (lv.getBlockState(b.relative(d)).getCollisionShape(lv, b.relative(d)).isEmpty()) return d; return null; }
	private static void show(ServerLevel lv, VenueData.Venue v, BlockPos at, Shown s) {
		List<BlockPos> cases = new ArrayList<>();
		for (BlockPos b : BlockPos.betweenClosed(at.offset(-8, -4, -8), at.offset(8, 5, 8))) if (glass(lv.getBlockState(b)) && face(lv, b) != null) cases.add(b.immutable());
		cases.sort(Comparator.<BlockPos>comparingInt(b -> -b.getY()).thenComparingInt(BlockPos::getX).thenComparingInt(BlockPos::getZ)); if (cases.size() > 100) cases = cases.subList(0, 100);
		CompoundTag g = got(lv.getServer()); List<Ex> have = new ArrayList<>(); String wing = showing(v);
		for (Ex x : all()) if (g.contains(x.k) && (v.show < 1 || x.wn.equals(wing))) have.add(x);
		int from = have.size() > cases.size() && !cases.isEmpty() ? (int) Math.floorMod(Ties.today() * cases.size(), (long) have.size()) : 0;
		String key = cases.hashCode() + "|" + have.size() + "|" + v.show + "|" + from; boolean whole = !s.out.isEmpty() || have.isEmpty() || cases.isEmpty(); for (Entity e : s.out) whole &= !e.isRemoved();
		if (key.equals(s.key) && whole) return;
		clear(s); s.key = key; s.lv = lv;
		for (int i = 0; i < Math.min(cases.size(), have.size()); i++) {
			BlockPos b = cases.get(i); Ex x = have.get((from + i) % have.size()); Direction d = face(lv, b); if (d == null) continue; Vec3 c = Vec3.atCenterOf(b); float yaw = d.toYRot();
			var it = Props.spawn(lv, c, "item_display:\"fixed\",brightness:{sky:15,block:15},transformation:{left_rotation:[0f,1f,0f,0f],right_rotation:[0f,0f,0f,1f],translation:[0f,0.06f,0f],scale:[0.58f,0.58f,0.58f]}");
			if (it == null) continue;
			it.getSlot(0).set(Props.stack(x.m.contains(":") ? x.m : "bm:" + x.m)); it.setYRot(yaw); it.setYHeadRot(yaw); s.out.add(it);
			String by = g.getCompound(x.k).flatMap(t -> t.getString("by")).orElse("someone");
			Vec3 q = c.add(d.getStepX() * 0.515, -0.47, d.getStepZ() * 0.515);
			try {
				var src = lv.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(lv).withPosition(q);
				lv.getServer().getCommands().performPrefixedCommand(src, String.format(Locale.ROOT, "summon minecraft:text_display ~ ~ ~ {Tags:[\"bm.lifeprop\",\"bm.musnew\"],Rotation:[%.1ff,0f],billboard:\"fixed\",line_width:150,background:1610612736,brightness:{sky:15,block:15},text:[{text:\"%s\",color:\"#%06x\",bold:true},{text:\"\\nfrom %s\",color:\"gray\"}],transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.24f,0.24f,0.24f]}}",
					yaw, x.n.replace("\"", ""), x.c, by.replaceAll("[^A-Za-z0-9_ ]", "")));
				for (Display.TextDisplay t : lv.getEntitiesOfClass(Display.TextDisplay.class, new AABB(q, q).inflate(0.5), e -> e.entityTags().contains("bm.musnew"))) { t.removeTag("bm.musnew"); s.out.add(t); }
			} catch (Exception ignored) {}
		}
	}

	// ---------------------------------------------------------------- the curator
	private static boolean stands(ServerLevel lv, BlockPos b) { return lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty() && lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), Direction.UP) && lv.getBlockState(b).getFluidState().isEmpty(); }
	private static void fishy(ServerLevel lv, VenueData.Venue v, BlockPos frame) {
		if (v.keeper != null) {
			Vec3 k = new Vec3(v.keeper[0] + 0.5, v.keeper[1], v.keeper[2] + 0.5); if (!lv.isPositionEntityTicking(BlockPos.containing(k))) return;
			if (!lv.getEntitiesOfClass(Interaction.class, new AABB(k, k).inflate(1.5), e -> e.entityTags().contains("bm.fynhit")).isEmpty()) return;
		}
		Direction out = Direction.SOUTH; for (var f : lv.getEntitiesOfClass(net.minecraft.world.entity.decoration.ItemFrame.class, new AABB(frame).inflate(0.6))) if (f.getUUID().toString().equals(v.id) && f.getDirection().getAxis().isHorizontal()) out = f.getDirection();
		Direction side = out.getClockWise(); BlockPos spot = null;
		for (int[] o : new int[][] { { 1, 0 }, { -1, 0 }, { 2, 0 }, { -2, 0 }, { 1, 1 }, { -1, 1 }, { 0, 0 }, { 0, 1 }, { 2, 1 }, { -2, 1 }, { 0, 2 } }) for (int y = 0; spot == null && y >= -3; y--) { BlockPos b = frame.relative(side, o[0]).relative(out, o[1]).above(y); if (stands(lv, b) && !glass(lv.getBlockState(b.below()))) spot = b; }
		if (spot == null) return;
		if (v.keeper != null) sweep(lv, new Vec3(v.keeper[0] + 0.5, v.keeper[1], v.keeper[2] + 0.5));
		v.keeper = new int[] { spot.getX(), spot.getY(), spot.getZ() }; VenueData.dirty = true;
		var src = lv.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(lv).withPosition(Vec3.atBottomCenterOf(spot)).withRotation(new net.minecraft.world.phys.Vec2(0, out.toYRot()));
		lv.getServer().getCommands().performPrefixedCommand(src, "function bm:p145/npc/spawn");
	}
	private static void sweep(ServerLevel lv, Vec3 k) { for (Entity e : lv.getEntitiesOfClass(Entity.class, new AABB(k, k).inflate(1.6, 3, 1.6), x -> x.entityTags().contains("bm.cabprop") && (x.entityTags().contains("bm.fyn") || x.entityTags().contains("bm.fynhit")))) e.discard(); }
	/** the frame's gone, or it's shut: he packs up */
	public static void gone(MinecraftServer sv, VenueData.Venue v) {
		if (v.keeper == null) return; ServerLevel lv = net.blackmarket.venues.Venues.levelOf(sv, v.dim); if (lv == null) return;
		Vec3 k = new Vec3(v.keeper[0] + 0.5, v.keeper[1], v.keeper[2] + 0.5); if (!lv.isLoaded(BlockPos.containing(k))) return;
		sweep(lv, k); v.keeper = null; VenueData.dirty = true;
	}
}
