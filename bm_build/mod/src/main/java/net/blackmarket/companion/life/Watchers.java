package net.blackmarket.companion.life;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 7.8: WATCHED. The owner: "Allow Dread Shadows to "stalk" and haunt the player on dread nights. HOWEVER - they do not attack. They simply watch and vanish if you stare too long. The stalkers remain the main threat. No other hostile mobs spawn."
 *   On a Dread Night somebody you know the shape of is stood a way off in the dark, turned to you. It's there when you look round; look at it for a second or two and it goes down into the ground. Look away for long enough and it may be nearer. It's only a shape (OwnShadow.Puppet: displays): there's nothing there to hit, or to hit you.
 */
public final class Watchers {
	private Watchers() {}
	private static final class Haunt { ServerPlayer p; OwnShadow.Puppet u; Vec3 at; int born = Life.now, stared, unseen, going, moves, sidestepCd; float headLag; final int nerve = 26 + Rooms.rnd(30), stays = 700 + Rooms.rnd(700); }
	private static final Map<UUID, Haunt> ALL = new HashMap<>(); private static final Map<UUID, Integer> NEXT = new HashMap<>();
	static void stopping() { for (Haunt h : List.copyOf(ALL.values())) h.u.gone(); ALL.clear(); NEXT.clear(); }
	static boolean dread(ServerLevel lv) { return lv.dimension() == Level.OVERWORLD && Nightfall.which(lv.getServer()).equals("dread"); }

	/** can they see it: from their eyes to its head, or its middle */
	private static boolean seen(ServerPlayer p, Vec3 at, double tall, double cone) {
		Vec3 e = p.getEyePosition(), look = p.getViewVector(1); for (double k : new double[] { .85, .5 }) { Vec3 t = at.add(0, tall * k, 0); if (t.subtract(e).normalize().dot(look) >= cone && p.level().clip(new ClipContext(e, t, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p)).getType() == HitResult.Type.MISS) return true; } return false;
	}
	/** somewhere with nothing between you, in the dark. behind: where you aren't looking */
	private static Vec3 place(ServerLevel lv, ServerPlayer p, double near, double far, boolean behind) {
		for (int i = 0; i < 10; i++) { Vec3 v = Shadows.spot(lv, p, near, far, true); if (v != null && v.distanceTo(p.position()) > near - 2 && seen(p, v, 1.9, -2) && !(behind && seen(p, v, 1.9, .5))) return v; } return null;
	}
	static boolean now(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel lv) || ALL.containsKey(p.getUUID())) return false; List<String> who = OwnShadow.could(p); if (who.isEmpty()) return false; Vec3 at = place(lv, p, 15, 30, true); if (at == null) at = place(lv, p, 12, 34, false); if (at == null) return false;
		Haunt h = new Haunt(); h.p = p; h.at = at; h.u = new OwnShadow.Puppet(lv, p, who.get(Rooms.rnd(who.size())), at); ALL.put(p.getUUID(), h); hear(h, "whisper", .55, .7); return true;
	}
	private static void hear(Haunt h, String s, double v, double pi) { Shadows.run((ServerLevel) h.p.level(), h.at, String.format(java.util.Locale.ROOT, "playsound bmcompanion:shadow.%s hostile %s ~ ~ ~ %.2f %.2f 0.12", s, h.p.getStringUUID(), v, pi)); }

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		if (Life.now % 20 == 7) for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel lv) || !dread(lv) || p.isSpectator() || Shadows.score(s, "#sw_shadow", "bm.cfg") == 1) continue;
			if (ALL.containsKey(p.getUUID()) || Life.now < NEXT.computeIfAbsent(p.getUUID(), k -> Life.now + 500 + Rooms.rnd(900))) continue; NEXT.put(p.getUUID(), Life.now + (now(p) ? 1500 + Rooms.rnd(1800) : 160));
		}
		for (Haunt h : List.copyOf(ALL.values())) try { one(h); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a haunting", e); h.u.gone(); ALL.remove(h.p.getUUID(), h); }
	}
	private static void one(Haunt h) {
		if (h.going > 0) { if (Life.now >= h.going) { h.u.gone(); ALL.remove(h.p.getUUID(), h); } return; }
		if (h.p.isRemoved() || !h.p.isAlive() || !(h.p.level() instanceof ServerLevel lv) || lv != h.u.d[0].level()) { h.u.gone(); ALL.remove(h.p.getUUID(), h); return; }
		int k = Life.now - h.born; double d = h.p.position().distanceTo(h.at), tall = h.u.tall();
		if (k % 2 == 0) {
			boolean stare = d < 48 && seen(h.p, h.at, tall, .975);
			boolean glancing = !stare && d > 11 && d < 42 && seen(h.p, h.at, tall, .935);
			if (glancing && Life.now >= h.sidestepCd && h.stared < 8) {
				// (8.0e: peripheral mimicry — subtly sidesteps behind cover when your crosshair nears it)
				Vec3 toP = h.p.position().subtract(h.at).multiply(1, 0, 1);
				if (toP.lengthSqr() > 0.1) {
					Vec3 side = new Vec3(-toP.z, 0, toP.x).normalize().scale((Rooms.rnd(2) == 0 ? 1 : -1) * 2.4);
					Vec3 cand = h.at.add(side);
					var bp = net.minecraft.core.BlockPos.containing(cand);
					if (lv.getBlockState(bp).getCollisionShape(lv, bp).isEmpty() && lv.getBlockState(bp.below()).isFaceSturdy(lv, bp.below(), net.minecraft.core.Direction.UP)) {
						h.at = h.at.lerp(Vec3.atBottomCenterOf(bp), 0.75);
						h.sidestepCd = Life.now + 70;
						hear(h, "whisper", .25, .65);
					}
				}
			}
			if (stare) { h.stared += 2; h.unseen = 0; if (h.stared == 10) hear(h, "heart", .6, .8); }
			else { h.stared = Math.max(0, h.stared - 1); if (!seen(h.p, h.at, tall, .45)) h.unseen += 2; else h.unseen = 0; }
		}
		if (h.stared >= h.nerve || d < 7 || d > 60 || k > h.stays || lv.getServer().getTickCount() % 20 == 0 && Shadows.score(lv.getServer(), "#dnight", "bm.bm") != 1 && k > 200) { goes(lv, h); return; }
		if (h.unseen > 120 && h.moves < 3 && d > 13 && Life.now % 20 == 0) { h.unseen = 0; Vec3 to = place(lv, h.p, Math.max(9, d * .55), Math.max(12, d * .75), true); if (to != null) { String key = h.u.key; h.u.gone(); h.at = to; h.u = new OwnShadow.Puppet(lv, h.p, key, to); h.moves++; hear(h, "whisper", .4, .6); } }          // (nearer, when you'd stopped looking)
	}
	private static void goes(ServerLevel lv, Haunt h) { h.going = Life.now + 18; h.u.down = true; hear(h, "whisper", .7, 1.1); lv.sendParticles(ParticleTypes.LARGE_SMOKE, h.at.x, h.at.y + .6, h.at.z, 14, .25, .6, .25, .01); lv.sendParticles(ParticleTypes.SCULK_SOUL, h.at.x, h.at.y + .8, h.at.z, 4, .2, .5, .2, .02); }
	/** (Glue.beforeSend) it turns with you, mirrors your crouch, and turns its head a beat after you do */
	public static void each(ServerLevel lv) {
		for (Haunt h : ALL.values()) if (h.p.level() == lv && !h.u.d[0].isRemoved()) {
			float bodyYaw = (float) Math.toDegrees(Math.atan2(-(h.p.getX() - h.at.x), h.p.getZ() - h.at.z));
			float wantLook = Math.clamp(net.minecraft.util.Mth.wrapDegrees(h.p.getYHeadRot() - bodyYaw) * 0.25f, -35f, 35f) * (float) Math.PI / 180f;
			h.headLag += (wantLook - h.headLag) * 0.08f; // subtle delayed head mimicry
			h.u.each(lv, h.at, bodyYaw, h.headLag, false, h.p.isShiftKeyDown(), false);
		}
	}
}
