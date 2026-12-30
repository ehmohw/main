package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

/** 5.7: what the venues (net.blackmarket.venues) need of the followers: who's really there, who can work, and saying things as they do. */
public final class Townsfolk {
	private Townsfolk() {}
	private static final Map<String, String> CALLED = Map.of("gem", "Gem", "chaos", "Chaos", "neighbor", "Neighbor", "democ", "Democratus", "democratus", "Democratus");
	public static String name(String key) { Roster.F r = Roster.get(key); return r != null ? r.name : key.isEmpty() ? key : Character.toUpperCase(key.charAt(0)) + key.substring(1); }
	private static String line(String key) { return CALLED.getOrDefault(key, name(key).split(" ")[0]); }

	/** out with somebody, or at home, within so far of there and with nothing on */
	private static List<Life.S> there(ServerLevel lv, BlockPos at, double r) {
		List<Life.S> out = new ArrayList<>(); Vec3 c = Vec3.atCenterOf(at);
		for (Life.S st : Life.STATES.values()) if (!st.f.isRemoved() && st.f.level() == lv && st.owner != null && st.f.position().distanceToSqr(c) < r * r && Life.free(st) && st.lying == 0 && st.f.getTarget() == null && !Chatter.hushed(st.owner)) out.add(st);
		return out;
	}
	/** somebody who's there says what they make of it */
	public static boolean visit(ServerLevel lv, BlockPos at, Map<String, List<String>> lines, String venue) {
		List<Life.S> can = there(lv, at, 12); java.util.Collections.shuffle(can);
		for (Life.S st : can) {
			List<String> l = lines.get(line(st.r.key)); if (l == null || l.isEmpty()) continue;
			String t = Heard.pick("venue." + st.r.key, l); if (t == null) continue;
			t = t.replace("%s", venue); boolean ok = Life.sayText(st, t, Chatter.Kind.IDLE); if (ok) Life.gesture(st.f, "nod", 20, -1); return ok;
		}
		return false;
	}
	/** a gathering: all of them within 24 blocks, and one or two have something to say */
	public static boolean cheer(ServerLevel lv, BlockPos at, List<String> lines, int n) {
		List<Life.S> can = there(lv, at, 24); if (can.isEmpty()) return false; boolean said = false;
		for (Life.S st : can) {
			Life.gesture(st.f, Rooms.rnd(3) == 0 ? "spin" : "cheer", 40, -1); Life.particles(st.f, "minecraft:happy_villager", 3);
			if (!said) for (String l : lines) if (l.startsWith(line(st.r.key) + ": ")) { said = Life.sayText(st, l.substring(l.indexOf(": ") + 2), Chatter.Kind.ANSWER); break; }
		}
		return true;
	}
	public static void thanks(ServerPlayer p, String key, String text) { for (Life.S st : Life.crew(p)) if (st.r.key.equals(key) && st.f.distanceTo(p) < 16) { Life.sayText(st, text, Chatter.Kind.ANSWER); return; } p.sendOverlayMessage(net.minecraft.network.chat.Component.literal(name(key) + " will be glad of that.").withColor(0xFFE08A)); }
	private static final Set<String> NO_WORK = Set.of("fract", "galax", "bender", "henry", "bones", "gdoodle", "glitch", "gem", "chaos");
	/** whoever's with you, or has a room of theirs: nine at the most, so that they fit on the page */
	public static List<String> workers(ServerPlayer p) {
		List<String> out = new ArrayList<>();
		for (Life.S st : Life.crew(p)) if (!out.contains(st.r.key)) out.add(st.r.key);
		String id = p.getUUID().toString(); for (Rooms.Room r : Rooms.rooms()) if (id.equals(r.owner) && !out.contains(r.key)) out.add(r.key);
		for (String k : List.of("emma", "celi", "leo")) if (out.size() < 3 && !out.contains(k)) out.add(k);
		out.removeIf(NO_WORK::contains); return out.size() > 9 ? out.subList(0, 9) : out;
	}
	/** (Outside) an open-air venue near their room, somewhere they'd sooner be than any old field: null if there's none */
	static BlockPos green(ServerLevel lv, BlockPos home, int far) {
		BlockPos best = null; for (var v : net.blackmarket.venues.VenueData.get().venues.values()) {
			if (!v.open || !v.kind().openAir || !v.dim.equals(lv.dimension().identifier().toString())) continue;
			BlockPos b = new BlockPos(v.x, v.y, v.z); if (b.distSqr(home) < far * far && (best == null || b.distSqr(home) < best.distSqr(home))) best = b;
		}
		return best;
	}
	/** has this one ever set up a venue that's out of doors? (Newcomers: Allie Avenger) */
	static BlockPos openAir(ServerPlayer p) { String id = p.getUUID().toString(); for (var v : net.blackmarket.venues.VenueData.get().venues.values()) if (v.kind().openAir && id.equals(v.owner) && v.dim.equals(p.level().dimension().identifier().toString()) && new BlockPos(v.x, v.y, v.z).distSqr(p.blockPosition()) < 40 * 40) return new BlockPos(v.x, v.y, v.z); return null; }
}
