package net.blackmarket.companion.life;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.blackmarket.companion.body.Crew;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

/**
 * 6.2: ALLIE FLIES. The owner: "She can fly." When you're up in the air (an elytra, flying, on Axiom's back or in Emma's arms) she's up after you, one fist out in front (allie_art's 'jump': what the pack poses anybody in whose feet are off the ground), a trail of pink and white behind her, wobbling a bit; and she comes down when you do.
 * As fast as you are, and faster if she's behind. Not when she's been told to stay, or is fighting, or being carried.
 */
public final class HeroFlight {
	private HeroFlight() {}
	private static final class At { boolean up, land; Vec3 way = Vec3.ZERO, was; int near, stuck, said = -100000; }
	private static final Map<TamableAnimal, At> ALL = new WeakHashMap<>();
	private static final String[] SAY = { "WAIT FOR ME! I CAN DO THAT TOO!", "I'm DOING it! I'm ACTUALLY DOING IT!", "HERO COMING THROUGH! WHICH WAY IS LEFT?!", "Don't look down! I looked DOWN! It's GREAT!" }, DOWN = { "And she sticks the... (thump) ...landing!", "NAILED it! Mostly!", "Ta-DA! My boot's over there!" };
	public static boolean on(Entity f) { At a = f instanceof TamableAnimal t ? ALL.get(t) : null; return a != null && (a.up || a.land); }
	static void stopping() { for (TamableAnimal f : ALL.keySet()) f.setNoGravity(false); ALL.clear(); }
	/** (Life, each tick, before it's sent) */
	static void run() {
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			TamableAnimal f = st.f; if (!st.r.key.equals("allie") || !f.isAlive() || !(f.level() instanceof ServerLevel lv)) continue; At a = ALL.get(f);
			if (!(f.getOwner() instanceof ServerPlayer p) || f.isPassenger()) { if (a != null && (a.up || a.land)) { a.up = a.land = false; f.setNoGravity(false); } continue; }
			if (a == null) ALL.put(f, a = new At());
			Vec3 at = p.position(), v = a.was == null || a.was.distanceToSqr(at) > 100 ? Vec3.ZERO : at.subtract(a.was); a.was = at; double d = f.distanceTo(p);
			boolean stay = f.isOrderedToSit() || f.getTarget() != null || Crew.post(f) != null || st.lying != 0 || p.level() != lv || p.isSpectator(), sky = p.isFallFlying() || p.getAbilities().flying && v.length() > 0.2 || p.getVehicle() instanceof TamableAnimal c && (c.entityTags().contains("bm.emcar") || Axiom.aloft(c));
			if (!a.up && !stay && sky && (d > 4 || at.y > f.getY() + 2)) {
				a.up = true; a.land = false; a.near = 0; st.moveTo = null; a.way = f.getDeltaMovement().add(0, 0.55, 0); Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..24] ~ ~ ~ 0.7 1.6"); lv.sendParticles(ParticleTypes.CLOUD, f.getX(), f.getY() + 0.1, f.getZ(), 14, .3, .05, .3, .08); lv.sendParticles(ParticleTypes.HEART, f.getX(), f.getY() + 1.6, f.getZ(), 3, .3, .2, .3, 0);
				if (Life.now - a.said > 1200) { a.said = Life.now; Life.sayText(st, SAY[Rooms.rnd(SAY.length)], Chatter.Kind.REACT); }
			}
			if (!a.up && !a.land) continue; f.getNavigation().stop(); f.setNoGravity(true); f.resetFallDistance();
			if (a.up) {
				Vec3 w = v.multiply(1, 0, 1).lengthSqr() > 0.01 ? v.multiply(1, 0, 1).normalize() : Vec3.directionFromRotation(0, p.getYRot()), to = at.add(w.scale(-2.2)).add(w.z * 2.8, 0.5 + Math.sin(Life.now * 0.13) * 0.45, -w.x * 2.8), gap = to.subtract(f.position()); double far = gap.length();
				if (far > 70) { f.teleportTo(at.x - w.x * 12, at.y + 2, at.z - w.z * 12); a.way = v; }
				Vec3 want = v.add(gap.scale(far > 14 ? 0.16 : 0.11)); double most = Math.max(1.3, v.length() * 1.35 + 0.5) + (far > 14 ? 1.2 : 0); if (want.length() > most) want = want.normalize().scale(most);
				if (f.horizontalCollision) { want = new Vec3(want.x * 0.4, 0.8, want.z * 0.4); a.stuck++; } else a.stuck = Math.max(0, a.stuck - 1); if (a.stuck > 40) { a.stuck = 0; f.teleportTo(at.x - w.x * 4, at.y + 1.5, at.z - w.z * 4); }
				a.way = a.way.lerp(want, 0.28); a.near = !sky && v.length() < 0.5 || stay ? a.near + 1 : 0; if (a.near > (p.onGround() || stay ? 8 : 60)) { a.up = false; a.land = true; }
				dust(lv, f, Life.now % 2 == 0 ? 0xFF8AD8 : 0xFFF0FC); if (Life.now % 9 == 0) lv.sendParticles(ParticleTypes.END_ROD, f.getX(), f.getY() + 0.8, f.getZ(), 1, .1, .1, .1, .01);
			} else {
				a.way = a.way.multiply(0.86, 1, 0.86).lerp(new Vec3(0, -0.5, 0), 0.2);
				if (f.onGround() || f.isInWater() || f.getY() < lv.getMinY()) { a.land = false; f.setNoGravity(false); lv.sendParticles(ParticleTypes.CLOUD, f.getX(), f.getY() + 0.1, f.getZ(), 10, .3, .05, .3, .06); if (Rooms.rnd(4) == 0) Life.sayText(st, DOWN[Rooms.rnd(DOWN.length)], Chatter.Kind.REACT); continue; }
			}
			f.setDeltaMovement(a.way); f.syncVelocity = true; f.needsSync = true; float yaw = a.way.horizontalDistance() > 0.12 ? (float) Math.toDegrees(Math.atan2(-a.way.x, a.way.z)) : f.getYRot(), n = Mth.rotLerp(0.3f, f.getYRot(), yaw); f.setYRot(n); f.yBodyRot = n; f.setYHeadRot(n);
		}
	}
	private static void dust(ServerLevel lv, TamableAnimal f, int c) { for (int i = 0; i < 2; i++) lv.sendParticles(new DustParticleOptions(c, 1.1f), f.getX() + lv.getRandom().nextGaussian() * .12, f.getY() + 0.7 + lv.getRandom().nextGaussian() * .12, f.getZ() + lv.getRandom().nextGaussian() * .12, 1, 0, 0, 0, 0); }
}
