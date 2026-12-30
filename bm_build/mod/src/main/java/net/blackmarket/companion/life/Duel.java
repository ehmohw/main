package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

/**
 * 6.7: A PROPER DUEL: what a Dread Shadow and an Elite of the Vorn have in common.
 *   THE RING     nothing else comes up out of the dark within 48 blocks of one, or of the Scorching Arachno-Lantern (the owner: "They actually prevent other mobs from spawning near them (so players can have a proper duel)"). Only what would have come: whoever's there already, theirs or yours, is let be (body/Hush).
 *   NULLIFIED    in its second half, your blessings are gone and stay gone, "until the player escapes or defeats them": the pack's own (phase280), kept topped up, two ticks short of a second, so that its countdown's never shown.
 *   PARRY        hit it back: who has only just swung, or got a shield up.
 *   MUSIC        client BattleMusic, by name.
 */
final class Duel {
	private Duel() {}
	static final double RING = 48;
	/** (body/Hush) */
	static boolean still(ServerLevel lv, BlockPos at) {
		if (Shadows.at(lv, at, RING)) return true;
		for (Entity e : Present.watched("bm.salboss")) if (e.level() == lv && e.distanceToSqr(at.getX(), at.getY(), at.getZ()) < RING * RING) return true;
		return false;
	}
	static void init() { Present.watch("bm.salboss"); }

	// ---------------- who's swung, and when
	private static final Map<UUID, float[]> ARM = new HashMap<>();
	private static final class Said { int at, told; }
	private static final Map<UUID, Said> NUL = new HashMap<>();
	static void stopping() { ARM.clear(); NUL.clear(); }
	/** (Life, every tick, before the fights) */
	static void tick(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) { float[] a = ARM.computeIfAbsent(p.getUUID(), k -> new float[] { 0, -1000, 0 }); float w = p.isSwinging() ? p.getSwingAnimation(1f) : 0; boolean sw = p.isSwinging(), bl = p.isBlocking(); if (sw && (a[0] <= 0 || w < a[0] - .01f) || bl && a[2] == 0) a[1] = Life.now; a[0] = sw ? Math.max(.001f, w) : 0; a[2] = bl ? 1 : 0; }
		NUL.entrySet().removeIf(e -> Life.now - e.getValue().at > 30);
	}
	/** it's struck at whatever's coming, this moment or the last couple, and it was looking that way */
	static boolean parries(ServerPlayer p, Vec3 at) { float[] a = ARM.get(p.getUUID()); if (a == null || Life.now - a[1] > 3) return false; Vec3 v = at.subtract(p.getEyePosition()); return v.lengthSqr() < 1 || p.getLookAngle().dot(v.normalize()) > .25; }

	// ---------------- what they take off you
	static void nullify(ServerPlayer p, String by, int col) {
		if (p.isCreative() || p.isSpectator() || !p.isAlive()) return; var sb = p.level().getServer().getScoreboard(); var o = sb.getObjective("bm.nul"); if (o == null) return;
		var sc = sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly(p.getScoreboardName()), o); if (sc.get() <= 0) Shadows.runAs(p, "function bm:p280/start"); if (sc.get() < 39 || sc.get() % 20 == 0) sc.set(39);
		Said q = NUL.computeIfAbsent(p.getUUID(), k -> new Said()); if (Life.now - q.told >= 60) { q.told = Life.now; p.sendOverlayMessage(Component.literal("Nullified: no blessing takes while " + by + " is enraged").withColor(col)); } q.at = Life.now;
	}

	// ---------------- what it sounds like
	/** which: "" to stop. To whoever it's after, and whoever's near */
	static void music(ServerLevel lv, Vec3 at, ServerPlayer p, String which) {
		CompoundTag t = new CompoundTag(); t.putString("screen", "battle"); t.putBoolean("on", !which.isEmpty()); t.putString("k", which); for (ServerPlayer q : lv.players()) if ((q == p || q.position().distanceTo(at) < 44) && ServerPlayNetworking.canSend(q, BmPayload.ToClient.TYPE)) ServerPlayNetworking.send(q, new BmPayload.ToClient(t));
	}
	static void title(ServerLevel lv, Vec3 at, String big, String small, int col) { for (ServerPlayer q : lv.players()) if (q.position().distanceTo(at) < 44) { q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(6, 44, 16)); q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(big).withColor(col))); q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(small).withColor(0xD8C8D0))); } }

	// ---------------- things that burn, and things that ooze
	/** a fire (or anything else that comes up, stands, and goes down again): it's as big as k, for so long */
	static Display.ItemDisplay rise(ServerLevel lv, Vec3 at, String model, float k, int life) {
		Display.ItemDisplay d = Shadows.show(lv, at.add(0, k * .5 - .02, 0), model, .01f, Rooms.rnd(360)); ((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
		for (int i = 1; i <= 4; i++) { float q = k * i / 4f * (i == 3 ? 1.15f : 1); Duo.later(i * 2 - 1, () -> Shadows.size(d, q)); } for (int i = 1; i <= 4; i++) { float q = k * (1 - i / 4f) + .01f; Duo.later(life + i * 2, () -> Shadows.size(d, q)); } Duo.later(life + 10, d::discard); return d;
	}

	// ================================================================ something thrown, that can be thrown back
	/** each tick from a to whoever it's for, and (hit back) home again, a little quicker every time. rally: how many times whoever threw it can send it on again */
	static final class Volley {
		Display d; Vec3 at; ServerLevel lv; LivingEntity from, to; double speed = .40, size = 1.6; int age, back, rally, last = -100; boolean home, over; float k = 2.6f; int col = 0xFF1028; java.util.function.Consumer<Vec3> burst; java.util.function.Consumer<ServerPlayer> struck; Runnable swat; ServerPlayer by; String lit = "Hit it back!";
		/** false: it's over */
		boolean step() {
			if (over || d.isRemoved() || !from.isAlive() || ++age > 260) { d.discard(); return false; } LivingEntity t = home ? from : to; if (!t.isAlive() || t.level() != lv) { over = true; burst.accept(at); d.discard(); return false; }
			Vec3 aim = t.position().add(0, home ? Math.max(1, t.getBbHeight() * .7) : t.getBbHeight() * .5, 0), v = aim.subtract(at); double n = v.length(); Vec3 was = at; at = n < speed ? aim : at.add(v.scale(speed / n)); d.setPos(at.x, at.y, at.z); if (age % 2 == 0) Shadows.turn(d, k, new org.joml.Quaternionf().rotateY(age * .16f).rotateZ(age * .23f));
			for (int i = 0; i < 4; i++) lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(i % 2 == 0 ? col : 0x14060E, 1.8f), was.x, was.y, was.z, 1, k * .16, k * .16, k * .16, 0);
			if (!home) {
				for (ServerPlayer p : lv.players()) { if (p.isSpectator() || !p.isAlive()) continue; double q = p.getEyePosition().distanceTo(at); if (q < 7.5 && Life.now - last > 40) { last = Life.now; p.sendOverlayMessage(Component.literal(lit).withColor(0xFFF0C0)); Shadows.run(lv, p.position(), "playsound minecraft:block.note_block.bell player @a[distance=..6] ~ ~ ~ 0.8 1.8"); }
					if (q < 4.6 && parries(p, at)) { home = true; back++; if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("PARRY {}", back); by = p; speed = Math.min(1.5, speed * 1.5 + .12); age = Math.min(age, 100); Shadows.snd(lv, at, "parry", 2, .9 + back * .08); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, at.x, at.y, at.z, 26, .3, .3, .3, .22); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, at.x, at.y, at.z, 20, .4, .4, .4, .5); p.sendOverlayMessage(Component.literal(back > 1 ? "Parried! x" + back : "Parried!").withColor(0xFFE08A)); return true; } }
				boolean wall = !lv.getBlockState(BlockPos.containing(at)).getCollisionShape(lv, BlockPos.containing(at)).isEmpty() && age > 6; if (n < size || wall) { over = true; d.discard(); burst.accept(wall ? was : at); return false; }
			} else if (n < size + .4) {
				if (rally > 0) { rally--; home = false; if (by != null && by.isAlive() && by.level() == lv) to = by; speed = Math.min(1.5, speed * 1.12); swat.run(); return true; }
				over = true; d.discard(); if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("STRUCK"); struck.accept(by); return false;
			}
			return true;
		}
	}
}
