package net.blackmarket.companion.life;

import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * DO NOT DISTURB. The owner: "allow followers the ability to mark their room as 'Do Not Disturb' if they're unwell, grumpy, or just want some alone time. They can't get visitors in this state, and they won't visit anyone else. The player can also mark their room status
 * as 'Do Not Disturb' thru their room UI. There is no penalty to the player for visiting a follower set to DND, nor do followers get upset if the player visits when they're on DND."
 * The sign hangs under the room's frame. It puts one up by itself (Rooms.Home.quiet, till quietTill), or you do (quietYou: till you take it down); one of its own that you take down stays down that day. It's only ever about the others: you're always let in, never told
 * off for not knocking while it's up, and told so. Words: zoomies.txt (dn.on: putting it up; dn.you: you've come in all the same).
 */
final class Quiet {
	private Quiet() {}

	/** who likes their own company (the rest want it now and then) */
	private static final Set<String> LONERS = Set.of("kw", "celi", "leo", "demo", "henry", "cecil", "omega", "bloo", "vexis", "sovereign", "capshun", "apo", "tul");
	private static final class Sign { Display.TextDisplay d; String season; net.minecraft.core.BlockPos door; boolean front; }
	private static final Map<String, Sign> SIGNS = new HashMap<>();
	private static final Set<String> GREETED = new java.util.HashSet<>();
	private static final Map<String, Long> AVOID_UNTIL = new HashMap<>();

	static void stopping() { for (var sg : SIGNS.values()) if (!sg.d.isRemoved()) sg.d.discard(); SIGNS.clear(); GREETED.clear(); AVOID_UNTIL.clear(); }

	private static String pairKey(UUID owner, String a, String b) { return owner + ":" + (a.compareTo(b) < 0 ? a + ":" + b : b + ":" + a); }
	static boolean isAvoiding(UUID owner, String a, String b) { Long u = AVOID_UNTIL.get(pairKey(owner, a, b)); return u != null && Ties.today() < u; }
	static void avoid(UUID owner, String a, String b, int days) { AVOID_UNTIL.put(pairKey(owner, a, b), Ties.today() + days); }

	/** whether a visitor may bypass a host's DND sign: bringing meds when ill, or apologizing after a squabble when grumpy */
	static boolean mayBypass(Rooms.Live visitor, Rooms.Live host) {
		if (visitor == null || host == null) return false;
		UUID owner = UUID.fromString(host.r.owner);
		if (isAvoiding(owner, visitor.r.key, host.r.key)) return false;
		String w = why(host);
		if (w.equals("ill")) return !RoomLife.petLike(visitor.r.key);
		if (w.equals("grumpy")) {
			String hc = Ties.cross(owner, host.r.key), vc = Ties.cross(owner, visitor.r.key);
			return visitor.r.key.equals(hc) || host.r.key.equals(vc);
		}
		return false;
	}

	/** "" (it isn't), or why: you, ill, grumpy, alone */
	static String why(Rooms.Live l) { return l == null || l.h == null ? "" : l.h.quietYou ? "you" : l.h.quiet != null && !l.h.quiet.isEmpty() && Ties.time() < l.h.quietTill ? l.h.quiet : ""; }
	/** its own sign's up, or that of somebody it shares the room with */
	static boolean on(Rooms.Live l) {
		if (!why(l).isEmpty()) return true;
		if (l.scan == null || l.scan.stands.isEmpty()) return false;
		for (Rooms.Live o : Rooms.LIVE.values()) if (o != l && o.scan != null && o.r.dim.equals(l.r.dim) && o.scan.cells.contains(l.scan.stands.get(0)) && !why(o).isEmpty()) return true;
		return false;
	}

	/** (the frame's page) */
	static String page(Rooms.Live l) {
		String n = Ties.name(l.r.key);
		return switch (why(l)) {
			case "you" -> "Do Not Disturb: you've put the sign up. " + n + " stays in this room, with no visitors, till you take it down.";
			case "ill" -> "Do Not Disturb: " + n + " isn't feeling well, and is staying in. No visitors. You're always welcome, though.";
			case "grumpy" -> "Do Not Disturb: " + n + " is in a mood, and it'll pass. Staying in. No visitors. You're always welcome, though.";
			case "alone" -> "Do Not Disturb: " + n + " wants some time alone in here. No visitors. You're always welcome, though.";
			default -> null;
		};
	}
	/** (its button) */
	static void press(ServerPlayer p, Rooms.Live l) {
		if (l.h == null) return;
		if (!why(l).isEmpty()) { l.h.quietYou = false; l.h.quiet = ""; l.h.quietDay = Ties.today(); }
		else { l.h.quietYou = true; shut(l); }
		GREETED.add(l.id);
		Rooms.dirty = true;
		if (l.host != null) Life.at(l.host, "playsound minecraft:entity.item_frame." + (why(l).isEmpty() ? "remove_item" : "add_item") + " neutral @a[distance=..14] ~ ~ ~ 0.8 1");
	}

	/** the sign's up: whoever's calling (except roommates sharing this room) says goodbye and goes home, and if it's out calling itself, so does it */
	private static void shut(Rooms.Live l) {
		int i = 0;
		var mates = Holidays.sharing(l);
		// (5.0: out on the grass, up on the roof, or at somebody's get-together: in it comes)
		if (l.visiting == null && l.host != null && l.scan != null && !l.homing && !l.scan.cells.contains(l.host.blockPosition()) && !l.scan.cells.contains(l.host.blockPosition().above())) { Rooms.stop(l); l.homing = true; }
		if (l.visiting != null) farewell(l, i++);
		for (Rooms.Live o : List.copyOf(Rooms.LIVE.values())) if (o != l && !mates.contains(o) && o.visiting != null && Rooms.LIVE.get(o.visiting) instanceof Rooms.Live h && (h == l || on(h))) farewell(o, i++);
	}
	/** one after another: a wave, a word, and its shoes, and off. (Still on its way over: it turns round) */
	private static void farewell(Rooms.Live o, int i) {
		if (o.quit) return;
		Life.S st = o.host == null ? null : Life.STATES.get(o.host);
		if (st == null) { o.visitAt = Life.now - 1501; return; }
		RoomLife.finish(o);
		if (!o.task.isEmpty()) Rooms.stop(o);
		if (!o.arrived) { RoomLife.stopped(o); Trips.forget(o); o.visiting = null; o.outside = 0; st.moveTo = null; Life.end(st); o.homing = true; return; }
		boolean slept = st.lying != 0; o.over = false;
		if (slept) Life.end(st);
		Life.begin(st, "room", 0);
		int wait = 20 + i * 80 + (slept ? Life.RISE + 6 : 0);
		o.quit = true; o.visitAt = Life.now - 1500 + wait + 50;
		Duo.later(wait, () -> {
			if (o.host == null || o.visiting == null || !o.quit) return;
			Rooms.Live h = Rooms.LIVE.get(o.visiting);
			if (h != null && h.host != null) { Life.hold(st, Care.toward(o.host.position(), h.host.position()), 50); st.lookId = h.host.getId(); st.lookUntil = Life.now + 60; }
			Life.gesture(o.host, "wave", 34, h == null || h.host == null ? -1 : h.host.getId());
			String line = Dangers.word(o.r.key, "dn.bye");
			if (line != null && h != null && o.host.level() instanceof ServerLevel lv && lv.getNearestPlayer(o.host, 16) instanceof ServerPlayer p && !Chatter.hushed(p)) RoomDays.owe(p, o.host, o.r.key, null, "", Rooms.with(line, "{other}", Ties.name(h.r.key)));
		});
	}
	/** (/bmcompanion athome quiet) */
	static boolean put(Rooms.Live l, String why, int ticks) {
		if (l.h == null) return false;
		l.h.quiet = why; l.h.quietTill = Ties.time() + ticks; l.h.quietDay = Ties.today(); Rooms.dirty = true; GREETED.remove(l.id);
		shut(l);
		if (l.host == null || !(Life.STATES.get(l.host) instanceof Life.S st) || !(l.host.level() instanceof ServerLevel lv)) return true;
		if (lv.getNearestPlayer(l.host, 14) instanceof ServerPlayer p && st.lying == 0 && Chatter.quiet(p) && Words.say(p, l.host, Dangers.word(l.r.key, "dn.on"), Chatter.Kind.ANSWER, why.equals("alone") ? "serious" : "sad", "")) GREETED.add(l.id + "!");
		return true;
	}

	/** (RoomDays.enter: you've walked in on it) true: that's all it has to say about it, and it's kind */
	static boolean welcome(Rooms.Live l, Life.S st, ServerPlayer p) {
		if (GREETED.contains(l.id) || st.lying != 0 || !Words.say(p, l.host, Dangers.word(l.r.key, "dn.you"), Chatter.Kind.ANSWER, "happy", "")) return false;
		GREETED.add(l.id); l.lastIn = Life.now;
		st.lookId = p.getId(); st.lookUntil = Life.now + 100;
		return true;
	}

	/** (Life, each second) does it want to be left alone? and the signs */
	static void tick(MinecraftServer s) {
		long day = Ties.today(), t = s.overworld().getDefaultClockTime() % 24000L;
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.h == null || l.host == null || l.scan == null || !(l.host.level() instanceof ServerLevel lv)) continue;
			if (l.h.quiet != null && !l.h.quiet.isEmpty() && Ties.time() >= l.h.quietTill) { l.h.quiet = ""; Rooms.dirty = true; GREETED.remove(l.id); }
			if (l.h.quietDay == day || !why(l).isEmpty() || !l.h.moved || t > 11500 || t < 1500 || RoomLife.party(l) != null || Town.expecting(l) || l.homing || Town.birthday(l.r.key) == 0 || !Life.chance(0.02)) continue;
			UUID p = UUID.fromString(l.r.owner);
			boolean ill = RoomDays.sick(l, lv), low = Ties.low(p, l.r.key) || Ties.cross(p, l.r.key) != null || Ties.feels(p, l.r.key).equals("tired");
			l.h.quietDay = day; Rooms.dirty = true;                                                // (it makes its mind up once a day)
			if (ill ? Life.chance(0.8) : low ? Life.chance(0.6) : Life.chance(LONERS.contains(l.r.key) ? 0.22 : 0.06)) put(l, ill ? "ill" : low ? "grumpy" : "alone", ill ? (int) (13000 - t) + 2000 : 4000 + Rooms.rnd(4000));
		}
		Set<String> up = new java.util.HashSet<>();
		for (Rooms.Live l : Rooms.LIVE.values()) if (!why(l).isEmpty() && frame(s, l) instanceof ItemFrame f && f.level() instanceof ServerLevel lv) {
			up.add(l.id);
			String season = Holidays.season(l);
			DoorSpot spot = doorSpot(lv, l);
			Sign sg = SIGNS.get(l.id);
			boolean changed = sg == null || sg.d.isRemoved() || sg.d.level() != lv || !sg.d.isAlive()
				|| !season.equals(sg.season)
				|| !java.util.Objects.equals(sg.door, spot == null ? null : spot.upper);
			if (changed) {
				if (sg != null && !sg.d.isRemoved()) sg.d.discard();
				Display.TextDisplay d = hang(lv, f, spot, season);
				if (d != null) { Sign n = new Sign(); n.d = d; n.season = season; n.door = spot == null ? null : spot.upper; n.front = spot != null && spot.front; SIGNS.put(l.id, n); }
			} else if (spot != null && sg.door != null) {
				// Follow the door as it swings open/closed
				Vec3 at = doorPos(lv, spot.upper, spot.front);
				float yaw = doorYaw(lv, spot.upper, spot.front);
				if (at != null && sg.d.position().distanceToSqr(at) > 1e-4) sg.d.snapTo(at, yaw, 0);
			}
		}
		for (String id : List.copyOf(SIGNS.keySet())) if (!up.contains(id)) { SIGNS.remove(id).d.discard(); }
		if (Life.now % 100 < 20) for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.level() instanceof ServerLevel lv)      // (one left behind by a server that stopped)
			for (Display.TextDisplay d : lv.getEntitiesOfClass(Display.TextDisplay.class, p.getBoundingBox().inflate(48), x -> x.entityTags().contains("bm.dndsign"))) if (SIGNS.values().stream().noneMatch(sg -> sg.d == d)) d.discard();
	}
	private record DoorSpot(net.minecraft.core.BlockPos upper, boolean front) {}
	private static DoorSpot doorSpot(ServerLevel lv, Rooms.Live l) {
		if (l.scan == null || l.scan.cells.isEmpty()) return null;
		net.minecraft.core.BlockPos best = null;
		for (net.minecraft.core.BlockPos c : l.scan.cells) {
			for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
				net.minecraft.core.BlockPos b = c.relative(d);
				var st = lv.getBlockState(b);
				if (st.getBlock() instanceof net.minecraft.world.level.block.DoorBlock && st.getValue(net.minecraft.world.level.block.DoorBlock.HALF) == net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER) {
					if (best == null || b.asLong() < best.asLong()) best = b.immutable();
				}
			}
		}
		if (best == null) return null;
		net.minecraft.core.BlockPos in = null;
		net.minecraft.core.Direction facing = lv.getBlockState(best).getValue(net.minecraft.world.level.block.DoorBlock.FACING);
		for (net.minecraft.core.Direction d : net.minecraft.core.Direction.Plane.HORIZONTAL) {
			if (l.scan.cells.contains(best.relative(d))) {
				if (in == null || d.getAxis() == facing.getAxis()) in = best.relative(d);
			}
		}
		boolean front = in == null || !best.relative(facing.getOpposite()).equals(in);
		return new DoorSpot(best.above(), front);
	}
	/** (Life, every 2 ticks) keep DND signs locked to swinging doors just like Decor.doors() */
	static void doors(MinecraftServer s) {
		if (Life.now % 2 != 0 || SIGNS.isEmpty()) return;
		for (var e : SIGNS.entrySet()) {
			Sign sg = e.getValue();
			if (sg.door == null || sg.d == null || sg.d.isRemoved() || !(sg.d.level() instanceof ServerLevel lv) || !lv.isLoaded(sg.door)) continue;
			Vec3 at = doorPos(lv, sg.door, sg.front);
			float yaw = doorYaw(lv, sg.door, sg.front);
			if (at != null && sg.d.position().distanceToSqr(at) > 1e-4) sg.d.snapTo(at, yaw, 0);
		}
	}
	private static Vec3 doorPos(ServerLevel lv, net.minecraft.core.BlockPos upper, boolean front) {
		var s = lv.getBlockState(upper);
		if (!(s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) return null;
		boolean open = s.getValue(net.minecraft.world.level.block.DoorBlock.OPEN);
		net.minecraft.core.Direction f = s.getValue(net.minecraft.world.level.block.DoorBlock.FACING);
		net.minecraft.core.Direction d = !open ? f : s.getValue(net.minecraft.world.level.block.DoorBlock.HINGE) == net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT ? f.getCounterClockWise() : f.getClockWise();
		net.minecraft.core.Direction n = front != open ? d.getOpposite() : d;
		// Positioned well below any door wreath (y = -0.78) and slightly proud of the panel (0.17) so holiday signs never hide behind wreaths.
		Vec3 panel = Vec3.atCenterOf(upper).add(-d.getStepX() * 0.40625, -0.78, -d.getStepZ() * 0.40625);
		return panel.add(n.getStepX() * 0.17, 0, n.getStepZ() * 0.17);
	}
	private static float doorYaw(ServerLevel lv, net.minecraft.core.BlockPos upper, boolean front) {
		var s = lv.getBlockState(upper);
		if (!(s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock)) return 0f;
		boolean open = s.getValue(net.minecraft.world.level.block.DoorBlock.OPEN);
		net.minecraft.core.Direction f = s.getValue(net.minecraft.world.level.block.DoorBlock.FACING);
		net.minecraft.core.Direction d = !open ? f : s.getValue(net.minecraft.world.level.block.DoorBlock.HINGE) == net.minecraft.world.level.block.state.properties.DoorHingeSide.RIGHT ? f.getCounterClockWise() : f.getClockWise();
		net.minecraft.core.Direction n = front != open ? d.getOpposite() : d;
		return n.toYRot();
	}
	private static ItemFrame frame(MinecraftServer s, Rooms.Live l) {
		for (ServerLevel lv : s.getAllLevels()) if (lv.dimension().identifier().toString().equals(l.r.dim)) return lv.getEntity(UUID.fromString(l.id)) instanceof ItemFrame f ? f : null;
		return null;
	}
	private static Display.TextDisplay hang(ServerLevel lv, ItemFrame f, DoorSpot spot, String season) {
		Vec3 at;
		float yaw;
		if (spot != null && doorPos(lv, spot.upper, spot.front) instanceof Vec3 dp) {
			at = dp;
			yaw = doorYaw(lv, spot.upper, spot.front);
		} else {
			if (!f.getDirection().getAxis().isHorizontal()) return null;
			at = f.position().add(f.getDirection().getStepX() * 0.03, -0.64, f.getDirection().getStepZ() * 0.03);
			yaw = f.getDirection().toYRot();
		}
		int bg = switch (season) {
			case "xmas" -> -15320542;       // deep pine green
			case "newyear" -> -15722438;    // midnight navy
			case "valentine" -> -10742744;  // velvet rose
			case "halloween" -> -14805468;  // charcoal
			case "thanks" -> -11918318;     // burnt sienna
			case "easter" -> -12703150;     // soft lilac
			case "birthday" -> -12902838;   // royal plum
			default -> -13230306;           // warm burgundy-brown
		};
		String color = switch (season) {
			case "xmas" -> "#FFE39A";
			case "newyear" -> "#FFE878";
			case "valentine" -> "#FFD0E2";
			case "halloween" -> "#FFA64D";
			case "thanks" -> "#FFD27A";
			case "easter" -> "#FFF4C8";
			case "birthday" -> "#FFB8E0";
			default -> "#FFE3B0";
		};
		String text = switch (season) {
			case "xmas" -> "❄ Do Not\\nDisturb ❄";
			case "newyear" -> "★ Do Not\\nDisturb ★";
			case "valentine" -> "❤ Do Not\\nDisturb ❤";
			case "halloween" -> "☠ Do Not\\nDisturb ☠";
			case "thanks" -> "❧ Do Not\\nDisturb ❧";
			case "easter" -> "✿ Do Not\\nDisturb ✿";
			case "birthday" -> "★ Do Not\\nDisturb ★";
			default -> "Do Not\\nDisturb";
		};
		var src = lv.getServer().createCommandSourceStack().withSuppressedOutput().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER).withLevel(lv).withPosition(at);
		try {
			lv.getServer().getCommands().performPrefixedCommand(src, String.format(java.util.Locale.ROOT, "summon minecraft:text_display ~ ~ ~ {Tags:[\"bm.dndsign\",\"bm.dndnew\"],Rotation:[%.1ff,0f],billboard:\"fixed\",background:%d,line_width:90,view_range:0.5f,text:{text:\"%s\",color:\"%s\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.44f,0.44f,0.44f]}}", yaw, bg, text, color));
		} catch (Exception ignored) {}
		for (Entity e : lv.getEntitiesOfClass(Display.TextDisplay.class, new AABB(at, at).inflate(0.8), x -> x.entityTags().contains("bm.dndnew"))) { e.removeTag("bm.dndnew"); return (Display.TextDisplay) e; }
		return null;
	}
}
