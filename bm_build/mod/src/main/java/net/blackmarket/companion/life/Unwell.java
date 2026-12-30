package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 3.7z: SNEEZES, COUGHS, YAWNS AND SNORES. The owner: "add sneezing! And coughing. For unwell followers, these increase exponentially. Otherwise, it's rare. Add a chance for a follower to snore at night (accompanied by a growing and shrinking
 * bubble", and "add yawning in early morning or before bed".
 *   Well: once in a great while. With a cold (RoomDays.sick) each comes sooner than the last, till they're only seconds apart; soup, or a night's sleep, and it's over.
 *   Snoring: about one in three, for a night (the same ones all that night). The bubble's a pane of glass by its nose, a picture and nothing else.
 */
final class Unwell {
	private Unwell() {}

	private static final class At { int next = Life.now + 2400 + Rooms.rnd(16000), n, yawn = Life.now + 200 + Rooms.rnd(900); boolean sick, chilly; int snore = Life.now + 40; Props.Prop bubble; int blown; }
	private static final java.util.Set<String> DEEP = java.util.Set.of("leo", "demo", "tul", "omega", "emerson", "apo", "bloo", "dennis", "sovereign", "bones"), MEN = java.util.Set.of("cecil", "axel", "aristo", "chef", "neighbor", "pistachio", "capshun", "steve", "pearl", "fishy", "kw", "vexis");
	private static final Map<Life.S, At> ALL = new WeakHashMap<>();
	static void stopping() { for (At a : ALL.values()) if (a.bubble != null) a.bubble.discard(); ALL.clear(); }

	/** (Life, every tick) */
	static void tick() {
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			TamableAnimal f = st.f; if (RoomDays.NO_LUNGS.contains(st.r.key)) continue;
			if (f == null || f.isRemoved() || !(f.level() instanceof ServerLevel lv)) { At a = ALL.remove(st); if (a != null && a.bubble != null) a.bubble.discard(); continue; }
			At a = ALL.computeIfAbsent(st, x -> new At());
			if (a.bubble != null) blow(st, a);
			if ((Life.now + f.getId()) % 10 != 0 || lv.getNearestPlayer(f, 24) == null) continue;
			long clock = lv.getServer().overworld().getDefaultClockTime() % 24000L;
			if (st.lying != 0) { if (clock > 13000 && Life.now >= a.snore) { a.snore = Life.now + 74 + Rooms.rnd(30); if (snores(st, lv)) snore(st, a); } continue; }
			a.snore = Life.now + 200 + Rooms.rnd(400);
			Rooms.Live l = Duo.live(st); boolean sick = l != null && RoomDays.sick(l, lv);
			if (sick && !a.sick) { a.n = 0; a.next = Life.now + 300 + Rooms.rnd(500); }
			if (!sick && a.sick) a.next = Life.now + 6000 + Rooms.rnd(16000);
			a.sick = sick;
			// 4.1f: Followers sneeze/cough more in cold biomes and rain/thunder, except cold-lovers (e.g. Celi)
			Tastes.Taste taste = Tastes.of(st.r.key);
			boolean likesCold = taste != null && "like".equals(taste.cold());
			boolean hatesCold = taste != null && "hate".equals(taste.cold());
			boolean coldAir = false, rainWet = false, storm = false;
			if (!likesCold) {
				var bp = f.blockPosition();
				boolean indoorsCozy = f.getTicksFrozen() == 0
					&& !lv.canSeeSky(bp.above())
					&& lv.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, bp.above()) >= 8;
				if (!indoorsCozy) {
					var bio = lv.getBiome(bp).value();
					boolean outdoors = f.getTicksFrozen() > 0 || lv.canSeeSky(bp.above()) || lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, bp.above()) >= 8;
					coldAir = f.getTicksFrozen() > 0 || (outdoors && (bio.coldEnoughToSnow(bp, lv.getSeaLevel()) || bio.getBaseTemperature() < 0.15f));
					rainWet = (lv.isRaining() || lv.isThundering()) && Moments.exposedToRain(lv, bp);
					storm = (rainWet && lv.isThundering()) || (coldAir && (lv.isRaining() || lv.isThundering()));
				}
			}
			boolean chilly = !sick && (coldAir || rainWet);
			if (chilly && !a.chilly) {
				int cap = Life.now + (storm ? (hatesCold ? 300 : 450) + Rooms.rnd(500) : (hatesCold ? 500 : 700) + Rooms.rnd(800));
				if (a.next > cap) a.next = cap;
			}
			if (!chilly && a.chilly && !sick) a.next = Math.max(a.next, Life.now + 6000 + Rooms.rnd(16000));
			a.chilly = chilly;
			if (Life.now >= a.next && free(st)) {
				// (well: a quarter of an hour apart, or more. Cold/rain: every ~45-140s. Ill: a minute and a half, decaying exponentially.)
				int gap = sick ? Math.max(90, (int) (1700 * Math.pow(0.66, a.n))) + Rooms.rnd(60)
					: storm ? (hatesCold ? 650 : 900) + Rooms.rnd(900)
					: chilly ? (hatesCold ? 950 : 1350) + Rooms.rnd(1400)
					: 14000 + Rooms.rnd(26000);
				a.next = Life.now + gap; if (++a.n > 9) a.n = 5;
				now(st, Life.chance(sick ? 0.5 : chilly ? 0.62 : 0.7) ? "sneeze" : "cough");
			}
			else if ((clock > 23000 || clock < 1800 || clock > 11800 && clock < 14500) && Life.now >= a.yawn && free(st)) { a.yawn = Life.now + 1500 + Rooms.rnd(2600); now(st, "yawn"); }
		}
	}
	private static boolean free(Life.S st) {
		if (Barefoot.posed(st.f)) return false;   // [feet]
		return !Life.busy(st) && !Care.on(st) && !Lounge.on(st) && st.sat.isEmpty() && st.f.getTarget() == null && !st.f.isPassenger() && !Life.hovering(st.f) && !Zoomies.in(st); }

	static void now(Life.S st, String what) {
		TamableAnimal f = st.f; float pitch = DEEP.contains(st.r.key) ? 0.5f + Math.floorMod(st.r.key.hashCode(), 4) * 0.04f : MEN.contains(st.r.key) ? 0.68f + Math.floorMod(st.r.key.hashCode(), 4) * 0.05f : 0.95f + Math.floorMod(st.r.key.hashCode(), 6) * 0.08f;          // (6.5, the owner: "Leo sneezes like a girl btw")
		switch (what) {
			case "sneeze" -> {
				Life.gesture(f, "sneeze", 26, -1); Life.face(f, st.r, "asleep", 24);
				Life.at(f, "playsound minecraft:entity.panda.pre_sneeze neutral @a[distance=..14] ~ ~ ~ 0.5 " + pitch);
				Duo.later(14, () -> { if (f.isRemoved()) return; Life.at(f, "playsound minecraft:entity.panda.sneeze neutral @a[distance=..16] ~ ~ ~ 0.8 " + pitch); Life.at(f, "execute rotated as @s positioned ~ ~" + String.format(java.util.Locale.ROOT, "%.2f", mouth(st)) + " ~ run particle minecraft:splash ^ ^ ^0.6 0.1 0.05 0.1 0.02 6"); Life.face(f, st.r, "worried", 30); });
			}
			case "cough" -> { Life.gesture(f, "cough", 30, -1); Life.face(f, st.r, "hurt", 30); for (int i = 0; i < 3; i++) if (i < 2 || Life.chance(0.6)) Duo.later(4 + i * 8, () -> { if (!f.isRemoved()) Life.at(f, "playsound minecraft:entity.panda.pre_sneeze neutral @a[distance=..14] ~ ~ ~ 0.7 " + (pitch * 0.7f)); }); }
			case "yawn" -> { if (st.moveTo != null || !Care.can(st) || Care.begin(st, "yawn", null) <= 0) Life.gesture(f, "yawn", 50, -1); Life.face(f, st.r, "asleep", 44); Life.at(f, "playsound minecraft:entity.fox.sleep neutral @a[distance=..12] ~ ~ ~ 0.5 " + (pitch * 0.75f)); }
			case "snore" -> { At a = ALL.computeIfAbsent(st, x -> new At()); snore(st, a); a.snore = Life.now + 80; }
			default -> {}
		}
	}
	/** where its face is, up from its feet */
	private static float mouth(Life.S st) { var h = Seat.part(st.f, "head"); return h == null ? 1 : (float) Math.max(0.3, Math.min(2.6, h.getY() - st.f.getY() + 0.2)); }

	private static boolean snores(Life.S st, ServerLevel lv) { return Math.floorMod((st.r.key + Rooms.day(lv) / 1).hashCode() * 31 >>> 3, 3) == 0; }
	private static void snore(Life.S st, At a) {
		TamableAnimal f = st.f; float low = 0.55f + Math.floorMod(st.r.key.hashCode(), 5) * 0.08f;
		Life.at(f, "playsound minecraft:entity.fox.sleep neutral @a[distance=..12] ~ ~ ~ 0.6 " + low);
		if (a.bubble != null) a.bubble.discard();
		// Compute the actual lying head world position (the -90° lie-down is client-side in Anim, so server head.getPos() is still standing!)
		Vec3 base = st.laidAt != null ? st.laidAt : f.position();
		float h = mouth(st);
		float t0 = h + 0.35f;
		Vec3 at = st.lying == 1
			? base.add(Seat.turned(new org.joml.Vector3f(0.04f, 0.34f, -(h - t0 * 0.5f)), st.laidYaw))
			: base.add(Seat.turned(new org.joml.Vector3f(0.18f, 0.38f, 0.24f), st.laidYaw));
		a.bubble = Seat.prop((ServerLevel) f.level(), at, st.laidYaw, Props.stack("minecraft:light_blue_stained_glass")); a.blown = Life.now;
		if (a.bubble != null) { a.bubble.landed = true; Seat.turn(a.bubble.e, new Quaternionf(), 0.01f, 0); }
	}
	private static float tall(Life.S st) { return mouth(st) + 0.35f; }
	/** out, and in; and out a bit more; and it's gone */
	private static void blow(Life.S st, At a) {
		int t = Life.now - a.blown;
		if (st.lying == 0 || t > 66 || a.bubble.e == null || a.bubble.e.isRemoved()) { if (t > 60 && st.lying != 0) Life.at(st.f, "playsound minecraft:block.bubble_column.bubble_pop neutral @a[distance=..8] ~ ~ ~ 0.3 1.7"); a.bubble.discard(); a.bubble = null; return; }
		if (t % 4 != 1) return;
		float k = (float) (Math.sin(t * Math.PI / 33) * 0.5 + 0.5) * (0.6f + t / 120f);
		Seat.turn(a.bubble.e, new Quaternionf().rotateY(t * 0.02f).rotateZ(0.6f), 0.03f + 0.21f * k, 4);
	}
}
