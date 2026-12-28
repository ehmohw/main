package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.BrewingStandBlock;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7o: AT THE BREWING STAND. The owner: "characters with brewing stands in their rooms can brew coffee ... Some are prone to overdrink, get the jitters, and crash afterwards"; "some characters can use brewing stands for potion work or alchemy (Cecil, Democratus, Apophiss, Omega, etc). You
 * may see someone like Emma or Ava try, but fail, or have a gag where it blows up in their face (no real harm is done)".
 *   COFFEE    anybody with the lines for it: brewed, and then drunk (Care's "cup"); and once a day, a cup for you if you're standing by. Most have one or two. Those who overdo it (OVER) have another, and another: three close together, and it's the jitters - quick, shaky, never still - and then
 *             it's all gone at once, and they're asleep wherever there's a bed, or wherever they are.
 *   ALCHEMY   those who know how make something, and it works. Those who don't: a puff of smoke, soot, and a surprised face. Nothing's hurt, and the stand's never touched (nor what you've got in it).
 */
final class Brew {
	private Brew() {}

	static final Set<String> OVER = Set.of("emma", "cecil", "pearl", "ashur", "chef", "neighbor", "pearlq", "kettle");
	private static final Identifier FAST = Identifier.fromNamespaceAndPath("bmcompanion", "jitters");
	private static final int JITTERS = 1500, CUP = 196, MAKE = 100;
	private static final class Cups { String mode = "coffee"; int cups, last = -100000, till, said; }
	private static final Map<Rooms.Live, Cups> AT = new java.util.WeakHashMap<>();
	private static final Map<net.minecraft.world.entity.TamableAnimal, Integer> FIELD_COFFEE = new java.util.WeakHashMap<>();
	private static Cups of(Rooms.Live l) { return AT.computeIfAbsent(l, k -> new Cups()); }

	/** Player hands Black Market coffee to a follower (home or field): plays their coffee-drinking animation; in the field, smoothly puts it away if player moves away. */
	static void initClick() {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != net.minecraft.world.InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator() || !Roster.ready()) return net.minecraft.world.InteractionResult.PASS;
			var held = p.getMainHandItem();
			if (!"coffee".equals(ChaosGem.bmId(held))) return net.minecraft.world.InteractionResult.PASS;
			Life.S st = null; double bd = 2.6 * 2.6;
			for (Life.S o : Life.STATES.values()) {
				if (o.f.level() != p.level() || o.f.isRemoved()) continue;
				double d = o.f == target || target.getVehicle() == o.f ? 0 : target instanceof net.minecraft.world.entity.Interaction ? target.distanceToSqr(o.f) : 1e9;
				if (d < bd) { bd = d; st = o; }
			}
			if (st == null || st.f.getOwner() != p && !Rooms.yours(p, st.f)) return net.minecraft.world.InteractionResult.PASS;
			if (RoomLife.petLike(st.r.key)) return net.minecraft.world.InteractionResult.PASS;
			if (st.lying != 0) { p.sendOverlayMessage(net.minecraft.network.chat.Component.literal(st.r.name + " is asleep.").withColor(0xC8B090)); return net.minecraft.world.InteractionResult.SUCCESS; }
			if (!p.getAbilities().instabuild) held.shrink(1);
			boolean sat = !st.sat.isEmpty() || st.f.isInSittingPose();
			if (!Care.holds(st, "cup", "bm:coffee_mug", Care.facing(st), CUP, sat)) {
				boolean useLeft = st.r.key.equals("cecil") || st.r.key.equals("celi");
				if (st.f.level() instanceof ServerLevel sl) Barefoot.glueHandWorld(st, sl, useLeft, Props.stack("bm:coffee_mug"), 0.28f, 0f, 0.04f, 0.06f, CUP);
				Life.at(st.f, "playsound minecraft:entity.generic.drink neutral @a[distance=..8] ~ ~ ~ 0.4 1.2");
			}
			if (!st.f.entityTags().contains(Rooms.PET)) FIELD_COFFEE.put(st.f, Life.now + CUP);
			Life.face(st.f, st.r, "happy", 100);
			if (Dangers.has(st.r.key, "cf.sip")) Words.say(p, st.f, Dangers.word(st.r.key, "cf.sip"), Chatter.Kind.ANSWER, "happy", "");
			return net.minecraft.world.InteractionResult.SUCCESS;
		});
	}

	private static BlockPos stand(ServerLevel lv, Rooms.Live l) {
		for (BlockPos c : l.scan.cells) for (int i = -1; i < 6; i++) { BlockPos b = i < 0 ? c : c.relative(Direction.values()[i]); if (lv.getBlockState(b).getBlock() instanceof BrewingStandBlock) return b.immutable(); }
		return null;
	}
	private static int today(Rooms.Live l, String what) { return Habits.count(UUID.fromString(l.r.owner), l.r.key, what); }
	static boolean jittery(Rooms.Live l) { Cups c = AT.get(l); return c != null && c.till > Life.now; }

	/** (RoomLife.choose; or /bmcompanion athome coffee, potion) over to the stand, if there's one and it's a mind to */
	static boolean go(ServerLevel lv, Rooms.Live l, Life.S st, String only) {
		if (RoomLife.petLike(l.r.key) || l.scan == null || st.lying != 0 || jittery(l) && only == null || (only == null && Arms.armedAtHome(l))) return false;
		BlockPos b = stand(lv, l);
		if (b == null || !Town.free(l, b)) return false;
		String k = l.r.key; Cups c = of(l); long t = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		boolean over = OVER.contains(k), more = over && Life.now - c.last < 1500 && c.cups > 0;
		boolean coffee = Dangers.has(k, "cf.brew") && today(l, "cf.cup") < (over ? 6 : 2) && (more || Life.now - c.last > 5000) && (over || t < 11500), knows = Dangers.has(k, "al.brew") && today(l, "al.go") < 2, tries = Dangers.has(k, "al.try") && today(l, "al.go") < 1;
		if (only != null) { coffee = only.equals("coffee") && Dangers.has(k, "cf.brew"); knows = only.equals("potion") && Dangers.has(k, "al.brew"); tries = only.equals("potion") && Dangers.has(k, "al.try"); }
		else if (!more && !Life.chance(t < 4500 ? 0.8 : 0.4)) return false;
		String mode = coffee && (more || !knows && !tries || Life.chance(tries ? 0.75 : 0.5)) ? "coffee" : knows ? "potion" : tries ? "try" : coffee ? "coffee" : null;
		if (mode == null || !RoomLife.over(l, st, "brew", b)) return false;
		c.mode = mode;
		return true;
	}

	static int begin(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		if (l.at == null || !(lv.getBlockState(l.at).getBlock() instanceof BrewingStandBlock)) return 0;
		Cups c = of(l); boolean coffee = c.mode.equals("coffee"); UUID o = UUID.fromString(l.r.owner);
		Habits.did(l, coffee ? "cf.cup" : "al.go");
		if (!Care.holds(st, coffee ? "dish" : "craft", coffee ? "bm:coffee_mug" : "bm:brew_flask", Care.toward(st.f.position(), Vec3.atCenterOf(l.at)), coffee ? MAKE : 220)) {
			RoomLife.hold(l, coffee ? "bm:coffee_mug" : "bm:brew_flask", coffee ? MAKE : 220, "", false);
			Life.gesture(st.f, "scribble", 60, -1);
		}
		if (close) RoomDays.owe(near, st.f, l.r.key, null, "", Dangers.word(l.r.key, coffee ? "cf.brew" : c.mode.equals("potion") ? "al.brew" : "al.try"));      // (once it's quiet: a joke wants its first half)
		return coffee ? MAKE + CUP + 6 : 240;
	}
	private static void say(Rooms.Live l, ServerPlayer near, boolean close, String k, double chance) { if (close && Life.chance(chance) && Chatter.quiet(near)) Words.say(near, l.host, Dangers.word(l.r.key, k), Chatter.Kind.ANSWER, "", ""); }
	private static void at(Life.S st, BlockPos b, String what, double up) { Life.at(st.f, String.format(java.util.Locale.ROOT, what, b.getX() + 0.5, b.getY() + up, b.getZ() + 0.5)); }

	/** (each second: k, from 1) false: that's that */
	static boolean during(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close, int k) {
		Cups c = of(l);
		if (l.at == null || k < 5 && !(lv.getBlockState(l.at).getBlock() instanceof BrewingStandBlock)) return false;
		boolean arms = Care.can(st);
		if (c.mode.equals("coffee")) {
			if (k < 5) { at(st, l.at, "particle minecraft:campfire_cosy_smoke %.2f %.2f %.2f 0.04 0.02 0.04 0.003 1", 0.95); if (k % 2 == 1) at(st, l.at, "playsound minecraft:block.bubble_column.upwards_ambient neutral @a[distance=..10] %.2f %.2f %.2f 0.35 1.5", 0.5); }
			if (k == 5) {
				boolean sat = l.perch != null || l.cushion != null || !st.sat.isEmpty();
				if (!Care.holds(st, "cup", "bm:coffee_mug", Care.facing(st), CUP, sat)) {
					RoomLife.hold(l, "bm:coffee_mug", CUP, "sip", sat);
					Life.at(st.f, "playsound minecraft:entity.generic.drink neutral @a[distance=..8] ~ ~ ~ 0.3 1.2");
				}
				c.cups = Life.now - c.last > 3600 ? 1 : c.cups + 1; c.last = Life.now;
				boolean mine = near != null && close && l.r.owner.equals(near.getUUID().toString()) && near.distanceTo(st.f) < 5 && Habits.may(l, "cf.offer") && Dangers.has(l.r.key, "cf.offer");
				if (mine) {
					Habits.did(l, "cf.offer"); RoomDays.owe(near, st.f, l.r.key, null, "happy", Dangers.word(l.r.key, "cf.offer"));
					Life.at(near, "loot give @s loot bm:items/coffee");
				} else say(l, near, close, "cf.sip", 0.7);
			}
			if (k == 14) {
				Hearts.feel(st, 2);
				if (OVER.contains(l.r.key) && c.cups >= 3) jitters(l, st, near, close); else if (OVER.contains(l.r.key) && c.cups > 0) l.brewAt = Life.now + 100 + Rooms.rnd(200);
			}
			return true;
		}
		if (k <= 8) {
			String col = switch (Math.floorMod(l.r.key.hashCode() + k / 3, 4)) { case 0 -> "0.45,0.85,0.5"; case 1 -> "0.7,0.45,0.95"; case 2 -> "0.4,0.7,1.0"; default -> "1.0,0.6,0.8"; };
			at(st, l.at, "particle minecraft:dust{color:[" + col + "],scale:0.8} %.2f %.2f %.2f 0.1 0.12 0.1 0 4", 0.95);
			if (k % 2 == 1) at(st, l.at, "playsound minecraft:block.brewing_stand.brew neutral @a[distance=..10] %.2f %.2f %.2f 0.45 " + (0.9 + k * 0.05), 0.5);
			if (!arms && k % 3 == 0) Life.gesture(st.f, "scribble", 50, -1);
		}
		if (c.mode.equals("potion")) {
			if (k == 9) { at(st, l.at, "particle minecraft:happy_villager %.2f %.2f %.2f 0.25 0.2 0.25 0 8", 1.0); at(st, l.at, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..12] %.2f %.2f %.2f 0.8 1.4", 0.5); Life.face(st.f, st.r, "happy", 90); Hearts.feel(st, 3); say(l, near, close, "al.done", 0.9); }
			return true;
		}
		if (k == 5) at(st, l.at, "playsound minecraft:entity.creeper.primed neutral @a[distance=..12] %.2f %.2f %.2f 0.25 1.7", 0.5);
		if (k == 6) {                                                                                 // (in its face: smoke, and a noise. Nothing's hurt, and nothing's broken)
			at(st, l.at, "particle minecraft:explosion %.2f %.2f %.2f 0.1 0.1 0.1 0 1", 0.9); at(st, l.at, "particle minecraft:large_smoke %.2f %.2f %.2f 0.25 0.2 0.25 0.03 18", 1.0);
			at(st, l.at, "playsound minecraft:entity.generic.explode neutral @a[distance=..16] %.2f %.2f %.2f 0.45 1.6", 0.5);
			Care.end(st); Life.gesture(st.f, "flinch", 16, -1); Life.face(st.f, st.r, "surprised", 90);
			for (int i = 0; i < 6; i++) Duo.later(4 + i * 14, () -> Life.at(st.f, String.format(java.util.Locale.ROOT, "particle minecraft:smoke ~ ~%.2f ~ 0.16 0.12 0.16 0.01 5", head(st))));
			Duo.later(24, () -> { if (l.host != null && near != null && near.distanceTo(l.host) < 14) RoomDays.owe(near, l.host, l.r.key, null, "", Dangers.word(l.r.key, "al.boom")); });
		}
		return k < 11;
	}
	private static double head(Life.S st) { var h = Seat.part(st.f, "head"); return h == null ? st.f.getBbHeight() : Math.max(0.5, h.getY() + net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(h.getEntityData()).translation().y() - st.f.getY() + 0.25); }

	// ------------------------------------------------------------------------------------------------ one too many
	private static void jitters(Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		Cups c = of(l); c.till = Life.now + JITTERS; c.said = 0; c.cups = 0; l.brewAt = 0;
		var a = st.f.getAttribute(Attributes.MOVEMENT_SPEED);
		if (a != null) { a.removeModifier(FAST); a.addTransientModifier(new AttributeModifier(FAST, 0.45, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)); }
	}
	/** (/bmcompanion athome jitters) */
	static boolean over(Rooms.Live l, Life.S st) { if (RoomLife.petLike(l.r.key) || !Dangers.has(l.r.key, "cf.jitter")) return false; jitters(l, st, null, false); of(l).till = Life.now + 500; return true; }
	/** (Life, each second) shaking, and then not */
	static void tick(MinecraftServer s) {
		// 1-cup Black Market coffee never punishes the player with a caffeine crash (only 2+ cups)
		var sb = s.getScoreboard();
		var cof = sb.getObjective("bm.cof");
		var coft = sb.getObjective("bm.coft");
		if (cof != null && coft != null) {
			for (ServerPlayer q : s.getPlayerList().getPlayers()) {
				var cInfo = sb.getPlayerScoreInfo(q, cof);
				var tInfo = sb.getPlayerScoreInfo(q, coft);
				if (cInfo != null && cInfo.value() == 1 && tInfo != null && tInfo.value() <= 1) {
					sb.getOrCreatePlayerScore(q, cof).set(0);
					sb.getOrCreatePlayerScore(q, coft).set(0);
				}
			}
		}
		// Smoothly put away field coffee if the player moves away so the follower resumes following
		FIELD_COFFEE.entrySet().removeIf(e -> {
			var f = e.getKey();
			if (f.isRemoved() || !f.isAlive() || Life.now >= e.getValue()) return true;
			if (f.getOwner() instanceof ServerPlayer op && (op.level() != f.level() || op.distanceTo(f) > 9.5)) {
				Life.S st = Life.STATES.get(f);
				if (st != null) Care.end(st);
				return true;
			}
			return false;
		});
		for (Rooms.Live l : List.copyOf(Rooms.LIVE.values())) {
			if (l.host == null || !(Life.STATES.get(l.host) instanceof Life.S st) || !(l.host.level() instanceof ServerLevel lv)) continue;
			Cups c = AT.get(l);
			if (c == null || c.till == 0) continue;
			ServerPlayer near = lv.getNearestPlayer(l.host, 14) instanceof ServerPlayer p ? p : null;
			if (Life.now < c.till && st.lying == 0) {
				l.nextAct = Math.min(l.nextAct, Life.now + 40);
				if (!Care.on(st) && !Life.rooted(st) && !Life.busy(st) && st.moveTo == null && Life.chance(0.45)) Life.gesture(l.host, new String[] { "shiver", "hop", "wiggle", "shake" }[Rooms.rnd(4)], 18, -1);
				if (Life.now % 80 < 20) Life.face(l.host, st.r, "surprised", 70);
				if (near != null && c.said < 2 && Life.now > c.till - JITTERS + c.said * 700 + 20 && Words.say(near, l.host, Dangers.word(l.r.key, "cf.jitter"), Chatter.Kind.ANSWER, "surprised", "")) c.said++;
				continue;
			}
			if (l.visiting != null || !Life.free(st) && Life.now < c.till + 400) continue;                      // (it'll get home first)
			c.till = 0;
			var a = l.host.getAttribute(Attributes.MOVEMENT_SPEED); if (a != null) a.removeModifier(FAST);
			if (st.lying != 0) continue;
			if (near != null) RoomDays.owe(near, l.host, l.r.key, null, "", Dangers.word(l.r.key, "cf.crash"));
			Ties.feel(UUID.fromString(l.r.owner), l.r.key, "tired", "all that coffee", 3000);
			Rooms.stop(l);
			if (!RoomLife.nap(lv, l, st)) RoomLife.flop(l, st);
		}
	}
	static void stopping() { AT.clear(); }
}
