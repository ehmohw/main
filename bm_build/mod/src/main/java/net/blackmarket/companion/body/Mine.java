package net.blackmarket.companion.body;

import net.blackmarket.companion.Followers;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Scoreboard;

/**
 * 3.6u: YOUR OWN, WHEN SOMEBODY ELSE HAS THE SAME ONE OUT. The owner: "Sometimes, my friend can't pet his own follower because it says they're with someone else, even
 * though they're his". The pack compares the clicked one's number with yours, rightly; but two of the same follower stand in each other's place, and the click lands on
 * whichever box is in front. So a click on another's, with your own of that kind right there, is a click on yours. (Everything else - petting, food, gifts, sitting, menus -
 * then goes on as it would have.)
 * And a follower's number is made to agree with its owner's: the Safekeeper can give a player their old number back while a follower's out, and it would turn its own away.
 */
public final class Mine {
	private Mine() {}

	private static boolean again;

	/** (before every other click handler) */
	public static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (again || level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.PASS;
			TamableAnimal f = follower(target);
			if (f == null) return InteractionResult.PASS;
			if (f.getOwner() == p || net.blackmarket.companion.life.Rooms.yours(p, f)) { number(p, f); return InteractionResult.PASS; }
			TamableAnimal mine = here(p, f);
			if (mine == null) { net.blackmarket.companion.life.Quips.clicked(p, f); return InteractionResult.PASS; }       // (3.6y: theirs answers you itself)
			number(p, mine);
			Entity to = box(p, mine);
			again = true;
			try {
				InteractionResult r = UseEntityCallback.EVENT.invoker().interact(player, level, hand, to, null);
				if (r == InteractionResult.PASS && to instanceof Interaction) to.interact(player, hand, Vec3.ZERO);
				else if (r == InteractionResult.PASS) {                                                // (Emma, Celi, Donado...: clicked on the body itself, which the pack hears of by an advancement)
					var held = p.getItemInHand(hand).copy();
					if (p.interactOn(to, hand, Vec3.ZERO).consumesAction()) net.minecraft.advancements.triggers.CriteriaTriggers.PLAYER_INTERACTED_WITH_ENTITY.trigger(p, held, to);
				}
			} finally { again = false; }
			return InteractionResult.SUCCESS;
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 40 == 13) for (ServerPlayer p : s.getPlayerList().getPlayers()) for (TamableAnimal f : Crew.mine(p, 48)) number(p, f);
		});
	}

	/** (Donado's and Wilfrey's tags are only their names, so Followers doesn't count them - and must not: they carry, they don't fight) */
	static boolean ours(TamableAnimal f) { return Followers.isPackFollower(f) || f.entityTags().contains("bm.donado") || f.entityTags().contains("bm.wilfrey"); }
	private static String kind(TamableAnimal f) {
		for (String t : f.entityTags()) if (t.equals("bm.donado") || t.equals("bm.wilfrey") || t.startsWith("bm.") && t.endsWith("pet") && !t.equals("bm.ffpet")) return t;
		return null;
	}
	private static final String[][] BESIDE = { { "bm.kxhit", "bm.kxpet", "bm.kxid" }, { "bm.aphit", "bm.appet", "bm.pid" } };
	private static boolean same(Entity a, Entity b, String obj) {
		Scoreboard sb = a.level().getScoreboard();
		Objective o = sb.getObjective(obj);
		var x = o == null ? null : sb.getPlayerScoreInfo(a, o); var y = o == null ? null : sb.getPlayerScoreInfo(b, o);
		return x != null && y != null && x.value() == y.value();
	}
	/** what's clicked, to click this follower */
	private static Entity box(ServerPlayer p, TamableAnimal f) {
		for (Entity e : f.getPassengers()) if (e instanceof Interaction) return e;
		for (String[] b : BESIDE) if (f.entityTags().contains(b[1])) for (Interaction i : f.level().getEntitiesOfClass(Interaction.class, f.getBoundingBox().inflate(5), x -> x.entityTags().contains(b[0]))) if (same(i, f, b[2])) return i;
		return f;
	}

	/** the follower this is, or whose click box it is (never one in a frame or a room: those are nobody's) */
	private static TamableAnimal follower(Entity e) {
		if (e instanceof Interaction i) {
			e = i.getVehicle();
			// (KillerWatt's and Apophiss's boxes go beside them, not on them: known by the number they share)
			if (e == null) for (String[] b : BESIDE) if (i.entityTags().contains(b[0])) for (TamableAnimal t : i.level().getEntitiesOfClass(TamableAnimal.class, i.getBoundingBox().inflate(5), x -> x.entityTags().contains(b[1]))) if (same(i, t, b[2])) e = t;
		}
		return e instanceof TamableAnimal f && ours(f) && kind(f) != null && !f.entityTags().contains("bm.ffpet") && f.getOwner() instanceof ServerPlayer ? f : null;
	}

	/** p's own of the same kind, within reach, and where p is looking or right beside the one clicked */
	private static TamableAnimal here(ServerPlayer p, TamableAnimal f) {
		Vec3 eye = p.getEyePosition(), to = eye.add(p.getLookAngle().scale(6));
		TamableAnimal best = null; double bd = 1e9;
		for (TamableAnimal t : p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(7), x -> ours(x) && x.getOwner() == p)) {
			if (!kind(f).equals(kind(t)) || !t.isAlive() || t.entityTags().contains("bm.ffpet") || p.distanceTo(t) > 6) continue;
			if (t.distanceTo(f) > 1.6 && t.getBoundingBox().inflate(0.7).clip(eye, to).isEmpty()) continue;
			double d = t.distanceToSqr(f);
			if (d < bd) { bd = d; best = t; }
		}
		return best;
	}

	/** f is p's (by its owner, the game's own record): its number, and its parts', are p's */
	private static void number(ServerPlayer p, TamableAnimal f) {
		MinecraftServer s = p.level().getServer();
		Scoreboard sb = s.getScoreboard();
		Objective o = sb.getObjective("bm.pid");
		if (o == null || !(f.level() instanceof ServerLevel lv)) return;
		var a = sb.getPlayerScoreInfo(p, o); var b = sb.getPlayerScoreInfo(f, o);
		if (a == null || b == null || a.value() < 1 || a.value() == b.value() || f.entityTags().contains("bm.ffpet")) return;
		int was = b.value();
		for (Entity e : lv.getEntities((Entity) null, f.getBoundingBox().inflate(5), x -> (x instanceof Display || x instanceof Interaction) && Bodies.kin(x, f))) {
			var c = sb.getPlayerScoreInfo(e, o);
			if (c != null && c.value() == was) sb.getOrCreatePlayerScore(e, o).set(a.value());
		}
		sb.getOrCreatePlayerScore(f, o).set(a.value());
		net.blackmarket.companion.BMCompanion.LOG.info("Black Market: {} takes its owner's number again ({} -> {})", f.getName().getString(), was, a.value());
	}
}
