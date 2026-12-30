package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * 6.2: A LEAF IN THE MOUTH. The owner, of King Axel: "change Axel's default face to one with a mouth agape haha. he's gonna catch a leaf in that mouth". Every so often, stood about with nothing to do, a leaf comes down out of nowhere, this way and that, and goes in. He's as surprised as anybody. A picture only.
 */
final class LeafCatch {
	private LeafCatch() {}
	private static final String[] LEAF = { "minecraft:leaf_litter", "minecraft:wildflowers" }, SAY = { "HMF! ...Maple! That's a GOOD one!", "(crunch) ...I wasn't even TRYING!", "Pfah! Pfff! ...One of mine!", "Got it! Did you SEE that?! I GOT it!", "(he chews it, thinks it over, and nods) Tastes like home!", "MMF! ...Does this count as breakfast?" };
	private static final class Leaf { TamableAnimal f; Display.ItemDisplay d; int t; float turn; }
	private static final List<Leaf> ALL = new ArrayList<>();
	private static final Map<TamableAnimal, Integer> NEXT = new WeakHashMap<>();
	static void stopping() { for (Leaf l : ALL) if (l.d != null) l.d.discard(); ALL.clear(); NEXT.clear(); }
	/** (Life, each tick) */
	static void run() {
		if (Life.now % 20 == 0) for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("axel") || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv)) continue; int at = NEXT.computeIfAbsent(st.f, k -> Life.now + 1200 + Rooms.rnd(2400)); if (Life.now < at) continue;
			if (st.lying != 0 || Life.busy(st) || st.f.getTarget() != null || st.f.isPassenger() || st.f.getDeltaMovement().horizontalDistanceSqr() > 1e-3 || !(lv.getNearestPlayer(st.f, 12) instanceof ServerPlayer)) { NEXT.put(st.f, Life.now + 200); continue; }
			NEXT.put(st.f, Life.now + 7000 + Rooms.rnd(7000)); drop(lv, st.f);
		}
		ALL.removeIf(l -> !step(l));
	}
	static void drop(ServerLevel lv, TamableAnimal f) {
		Leaf l = new Leaf(); l.f = f; l.turn = Rooms.rnd(360); Vec3 m = mouth(f); l.d = Props.spawn(lv, m.add(0, 2.4, 0), "teleport_duration:2,brightness:{sky:15,block:8},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.3f,0.3f,0.3f]},item:{id:\"" + LEAF[Rooms.rnd(8) == 0 ? 1 : 0] + "\",count:1}"); if (l.d != null) ALL.add(l);
	}
	private static Vec3 mouth(TamableAnimal f) { Display.ItemDisplay h = Seat.part(f, "head"); float yaw = h == null ? f.yBodyRot : h.getYRot(); Vec3 at = h == null ? f.position().add(0, 1.5, 0) : h.position(); return at.add(Vec3.directionFromRotation(0, yaw).scale(0.26)).add(0, 0.09, 0); }
	private static boolean step(Leaf l) {
		if (l.d == null || l.d.isRemoved() || l.f.isRemoved() || !l.f.isAlive() || !(l.f.level() instanceof ServerLevel lv) || l.d.level() != lv) { if (l.d != null) l.d.discard(); return false; }
		double u = ++l.t / 52.0; Vec3 m = mouth(l.f), fw = Vec3.directionFromRotation(0, l.f.yBodyRot), sd = new Vec3(-fw.z, 0, fw.x); double sway = Math.sin(l.t * 0.2) * 0.5 * (1 - u); Vec3 at = m.add(sd.scale(sway)).add(fw.scale(0.25 * (1 - u))).add(0, 2.4 * (1 - u) + Math.abs(Math.cos(l.t * 0.2)) * 0.1 * (1 - u), 0);
		l.d.setPos(at.x, at.y, at.z); l.d.setYRot(l.turn + l.t * 5); Seat.turn(l.d, new Quaternionf().rotateZ((float) Math.sin(l.t * 0.2) * 0.7f).rotateX(0.4f), (float) (0.32 * (u > 0.94 ? 0.6 : 1)), 2);
		if (l.t > 20 && l.f.getDeltaMovement().horizontalDistanceSqr() > 0.01) { l.d.discard(); return false; }           // (he's walked off from under it)
		if (u < 1) return true;
		l.d.discard(); Life.at(l.f, "playsound minecraft:entity.generic.eat neutral @a[distance=..14] ~ ~ ~ 0.7 1.2"); Life.at(l.f, "playsound minecraft:block.leaf_litter.step neutral @a[distance=..14] ~ ~ ~ 0.8 1.2");
		if (Life.STATES.get(l.f) instanceof Life.S st) { Life.face(l.f, st.r, "surprised", 30); Life.gesture(l.f, "nod", 24, -1); Duo.later(26, () -> { if (l.f.isAlive()) Life.sayText(st, SAY[Rooms.rnd(SAY.length)], Chatter.Kind.REACT); }); }
		return false;
	}
}
