package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.mixin.BeaconAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BeaconBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.7h: SMALL THINGS THEY NOTICE. The owner: "Follower's should react to having snowballs, eggs, or ice balls thrown at them. They react to getting caught in cobweb or walking slower on soul sand. They react to
 * beacons, with different dialogue depending on whether it's active, and what effect it gives." Lines: away.txt, th.* go.* bc.*. The game's side: mixin/ThrownMixin, mixin/BeaconAccess.
 */
public final class Bits {
	private Bits() {}

	private static final class At { int thrown = -1000, web = -100000, sand = -100000; Life.S back; int backAt; final Map<Long, String> lit = new HashMap<>(); final Map<Long, Integer> seen = new HashMap<>(); }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	private static At at(ServerPlayer p) { return PLAYERS.computeIfAbsent(p.getUUID(), u -> new At()); }
	static void stopping() { PLAYERS.clear(); }

	/** (ThrownMixin) by's hit f with a snowball, an egg or an ice ball */
	public static void hit(ServerPlayer by, Entity f, String what) {
		if (!Roster.ready() || !(f instanceof TamableAnimal t) || !(Life.STATES.get(t) instanceof Life.S st) || !Dangers.has(st.r.key, "th." + what)) return;
		At a = at(by);
		if (st.lying != 0) { Life.up(st); Life.end(st); st.noSleepUntil = Life.now + 1200; }
		if (st.scene != null || Trance.mute(t)) return;
		boolean stern = Modes.stern(t);
		st.lookId = by.getId(); st.lookUntil = Life.now + 80;
		if (Life.now - a.thrown < 50) { if (!Life.busy(st) && !t.isOrderedToSit()) Life.gesture(t, "flinch", 10, by.getId()); return; }
		if (!Words.say(by, t, Dangers.word(st.r.key, "th." + what), Chatter.Kind.ANSWER, stern ? "serious" : "surprised", t.isOrderedToSit() ? "" : stern ? "shake" : "flinch")) return;
		a.thrown = Life.now;
		if (Dangers.has(st.r.key, "aw.throw") && !t.isOrderedToSit() && Life.chance(0.6)) { a.back = st; a.backAt = Life.now + 34; }              // (it's on)
	}

	/** (Life, every half second, for each player) */
	static void tick(ServerPlayer p, boolean fight) {
		At a = at(p);
		if (a.back != null && Life.now >= a.backAt) {
			Life.S st = a.back; a.back = null;
			if (st.f.isAlive() && st.f.level() == p.level() && st.f.distanceTo(p) < 16) { Life.face(st.f, st.r, "happy", 60); if (!Life.busy(st)) Life.gesture(st.f, "lunge", 14, p.getId()); Away.toss(st, p, "snowball"); }
		}
		if (Life.now % 20 != 0 || fight || p.isSpectator() || !(p.level() instanceof ServerLevel l)) return;
		if (Life.now - a.web > 1600) {
			Life.S who = stuck(p, l, true);
			if (who != null && Words.say(p, who.f, Dangers.word(who.r.key, "go.web"), Chatter.Kind.REACT, Modes.stern(who.f) ? "angry" : "worried", "shake")) a.web = Life.now;
		}
		if (Life.now - a.sand > 4800) {
			Life.S who = stuck(p, l, false);
			if (who != null && Words.say(p, who.f, Dangers.word(who.r.key, "go.sand"), Chatter.Kind.REACT, Modes.stern(who.f) ? "serious" : "worried", "")) a.sand = Life.now;
		}
		if (Life.now % 40 == 0 && !Chatter.hushed(p)) beacon(p, l, a);
	}

	/** you, or one of them, in it: whoever's in it themselves says so, else whoever's nearest you */
	private static Life.S stuck(ServerPlayer p, ServerLevel l, boolean web) {
		Life.S near = null;
		for (TamableAnimal f : Crew.mine(p, 14)) {
			Life.S st = Life.STATES.get(f);
			if (st == null || st.lying != 0 || st.scene != null || !Dangers.has(st.r.key, "go.web")) continue;
			if (in(l, f, web)) return st;
			if (near == null || f.distanceToSqr(p) < near.f.distanceToSqr(p)) near = st;
		}
		return near != null && in(l, p, web) ? near : null;
	}

	private static boolean in(ServerLevel l, LivingEntity e, boolean web) {
		BlockPos b = e.blockPosition();
		if (web) return l.getBlockState(b).is(Blocks.COBWEB) || l.getBlockState(b.above()).is(Blocks.COBWEB);
		return e.onGround() && (l.getBlockState(b.below()).is(Blocks.SOUL_SAND) || l.getBlockState(b).is(Blocks.SOUL_SAND));
	}

	private static void beacon(ServerPlayer p, ServerLevel l, At a) {
		BlockPos at = p.blockPosition();
		BeaconBlockEntity best = null; double bd = 15 * 15;
		for (int x = (at.getX() - 15) >> 4; x <= (at.getX() + 15) >> 4; x++) for (int z = (at.getZ() - 15) >> 4; z <= (at.getZ() + 15) >> 4; z++) {
			if (!l.hasChunk(x, z)) continue;
			for (BlockEntity be : l.getChunk(x, z).getBlockEntities().values()) if (be instanceof BeaconBlockEntity b && b.getBlockPos().distSqr(at) < bd) { bd = b.getBlockPos().distSqr(at); best = b; }
		}
		if (best == null) return;
		BeaconAccess b = (BeaconAccess) best;
		String k = "bc.off";
		if (b.bm$levels() > 0) {
			var one = b.bm$primary(); var two = b.bm$secondary();
			var fx = two != null && two.is(MobEffects.REGENERATION) && Life.chance(0.5) ? two : one;
			k = fx == null ? "bc.on" : fx.is(MobEffects.SPEED) ? "bc.speed" : fx.is(MobEffects.HASTE) ? "bc.haste" : fx.is(MobEffects.RESISTANCE) ? "bc.resist" : fx.is(MobEffects.JUMP_BOOST) ? "bc.jump"
				: fx.is(MobEffects.STRENGTH) ? "bc.strength" : fx.is(MobEffects.REGENERATION) ? "bc.regen" : "bc.on";
		}
		long id = best.getBlockPos().asLong();
		String was = a.lit.get(id), kind = k.equals("bc.off") ? "off" : k.equals("bc.regen") ? "two" : k;
		boolean same = kind.equals(was) || kind.equals("two") && was != null && !was.equals("off");
		if (same && Life.now - a.seen.getOrDefault(id, -100000) < 24000) return;                                    // (this one, as it is, once in twenty minutes; at once if it's lit, goes out or changes)
		if (k.length() > 6 && was == null && Life.chance(0.35)) k = "bc.on";
		List<Life.S> can = new ArrayList<>();
		for (TamableAnimal f : Crew.mine(p, 16)) { Life.S st = Life.STATES.get(f); if (st != null && st.lying == 0 && st.scene == null && Dangers.has(st.r.key, k)) can.add(st); }
		Life.S st = Life.pick(can);
		if (st == null || !Words.say(p, st.f, Dangers.word(st.r.key, k), Chatter.Kind.REACT, k.equals("bc.off") ? "surprised" : "happy", st.f.isOrderedToSit() ? "" : k.equals("bc.off") ? "tilt" : "lookup")) return;
		st.f.getLookControl().setLookAt(Vec3.atCenterOf(best.getBlockPos()));
		a.lit.put(id, kind); a.seen.put(id, Life.now);
	}
}
