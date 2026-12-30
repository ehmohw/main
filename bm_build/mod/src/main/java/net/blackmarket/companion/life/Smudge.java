package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 5.4: PAINTING, AND THE MESS OF IT. The owner: "Allow painting as a past time for some suitable followers, like Ava, Emma, etc. They can get paint stains on their clothes and wash off by a cauldron. Also allow them to get flour stains on them whilst baking cakes or cookies".
 *   An easel, out of doors (Pastimes "paint") or at home where there's no banner to paint (Practice): a picture that comes on as they work at it. PAINTERS do it.
 *   A stain is dabs of color worn on the body and a cheek (homelife_art.stains), on whichever body it's in: kept by owner and follower, so it comes along when you call. It goes at a full water cauldron (Care's "clean", which it now wants to see to), in the rain, in water, at bedtime, or by itself in a day. Lines: paint.txt.
 */
final class Smudge {
	private Smudge() {}
	static final Set<String> PAINTERS = Set.of("ava", "emma", "pearlq", "celi", "keeper", "cecil", "pistachio");
	private static final class Mess { String kind; int since = Life.now; TamableAnimal on; final List<Props.Prop> dabs = new ArrayList<>(); boolean told; }
	private static final Map<String, Mess> MESS = new HashMap<>();
	private static final class Easel { Props.Prop q; Life.S st; int began = Life.now, pic, stage, done = -1; ServerLevel lv; Vec3 at; float yaw; }
	private static final List<Easel> EASELS = new ArrayList<>();
	static void stopping() { for (Mess m : MESS.values()) bare(m); MESS.clear(); for (Easel e : EASELS) drop(e.q); EASELS.clear(); }

	private static String id(Life.S st) { String w = Outfits.who(st); return w == null ? null : w + "|" + st.r.key; }
	private static void drop(Props.Prop q) { if (q != null) { Props.ALL.remove(q); q.discard(); } }
	private static void bare(Mess m) { for (Props.Prop q : m.dabs) drop(q); m.dabs.clear(); m.on = null; }
	static boolean dirty(Life.S st) { return MESS.containsKey(id(st)); }
	/** kind: "paint", "flour" */
	static void get(Life.S st, String kind) {
		String id = st == null ? null : id(st); if (id == null || RoomLife.petLike(st.r.key)) return;
		Mess m = MESS.get(id); if (m != null && m.kind.equals(kind)) { m.since = Life.now; return; }
		if (m != null) bare(m); m = new Mess(); m.kind = kind; MESS.put(id, m);
	}
	static void wash(Life.S st, boolean say) {
		Mess m = MESS.remove(id(st)); if (m == null) return; bare(m); Life.particles(st.f, "minecraft:splash", 12); Life.particles(st.f, "minecraft:bubble_pop", 8);
		if (say && st.f.level().getNearestPlayer(st.f, 12) instanceof ServerPlayer p && !Chatter.hushed(p) && Dangers.has(st.r.key, "pt.wash")) RoomDays.owe(p, st.f, st.r.key, "pt.wash", "happy");
	}

	private static void put(Mess m, TamableAnimal f, String role) {
		if (!(Seat.part(f, role) instanceof Display.ItemDisplay d) || !(f.level() instanceof ServerLevel lv)) return;
		String p = Seat.plain(d); int a = p.indexOf('_'), b = a < 0 ? -1 : p.indexOf('_', a + 1); String model = "stain_" + m.kind + "_" + (b < 0 ? p : p.substring(0, b)); if (!Seat.has(model)) return;
		Props.Prop q = new Props.Prop(); q.from = d.position(); q.landed = true; q.bone = d; q.dur = Integer.MAX_VALUE; q.tag = model; q.e = Props.spawn(lv, d.position(), Props.WORN); if (q.e == null) return;
		String tag = null; for (String t : d.entityTags()) if (t.startsWith("bm.") && (tag == null || t.length() > tag.length())) tag = t;
		var it = Props.stack("bm:" + model); var t = new CompoundTag(); t.putString("a", tag == null ? "" : tag); t.putBoolean("bmwear", true); t.putFloat("s", 1); CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		q.e.getSlot(0).set(it); Props.ALL.add(q); m.dabs.add(q); net.blackmarket.companion.body.Bodies.soon();
	}

	/** an easel, with a picture on it that comes on while somebody's at it */
	static void easel(ServerLevel lv, Life.S st, Vec3 at, Vec3 from) {
		Easel e = new Easel(); e.st = st; e.lv = lv; e.at = at; e.yaw = Care.toward(at, from); e.pic = Math.floorMod(st.r.key.hashCode() + (int) Ties.today() + Life.now / 700, 3); show(e); EASELS.add(e);
		Life.at(st.f, "playsound minecraft:block.wood.place neutral @a[distance=..12] ~ ~ ~ 0.5 1.3");
	}
	private static void show(Easel e) { drop(e.q); e.q = Outside.prop(e.lv, e.at, "bm:out_easel_" + e.pic + "_" + e.stage, 1); if (e.q != null) e.q.e.setYRot(e.yaw); }

	/** (Practice) somewhere in the room for one: a place to stand, and one in front of it */
	static Practice.Plan spot(ServerLevel lv, Rooms.Live l) {
		if (!PAINTERS.contains(l.r.key)) return null; Practice.Plan best = null; double bd = 1e9;
		for (BlockPos c : l.scan.stands) for (Direction d : Direction.Plane.HORIZONTAL) {
			BlockPos b = c.relative(d); if (!l.scan.stands.contains(b) || !lv.getBlockState(b).isAir() || !lv.getBlockState(b.above()).isAir() || !lv.getBlockState(c).isAir()) continue;
			boolean wall = !lv.getBlockState(b.relative(d)).getCollisionShape(lv, b.relative(d)).isEmpty(); double q = c.distSqr(l.host.blockPosition()) + (wall ? 0 : 30); if (q >= bd) continue;
			if (!lv.getEntities((net.minecraft.world.entity.Entity) null, new net.minecraft.world.phys.AABB(b), x -> x instanceof net.minecraft.world.entity.LivingEntity || x instanceof net.minecraft.world.entity.Interaction).isEmpty()) continue;
			bd = q; Vec3 s = Vec3.atBottomCenterOf(c); best = new Practice.Plan(s, Vec3.atBottomCenterOf(b).add(0, 1, 0), null, b.immutable());
		}
		return best;
	}

	/** (Life, each tick) */
	static void run() {
		EASELS.removeIf(e -> {
			boolean at = Care.on(e.st) && !e.st.f.isRemoved(); int t = Life.now - e.began;
			if (at && e.stage < 2 && t >= (e.stage == 0 ? 130 : 330)) { e.stage++; show(e); if (Life.chance(0.45)) get(e.st, "paint"); }
			if (!at && e.done < 0 && t > 5) { e.done = Life.now + (e.stage == 2 ? 160 : 30); if (e.stage == 2 && !e.st.f.isRemoved()) { Life.gesture(e.st.f, Life.chance(0.5) ? "cheer" : "tilt", 30, -1); Life.at(e.st.f, String.format(java.util.Locale.ROOT, "particle minecraft:happy_villager %.2f %.2f %.2f 0.3 0.3 0.3 0 6", e.at.x, e.at.y + 1, e.at.z)); } }
			if (e.done >= 0 && Life.now >= e.done || e.lv != e.st.f.level() && !e.st.f.isRemoved()) { drop(e.q); return true; } return false;
		});
		if (Life.now % 20 != 14 || MESS.isEmpty()) return;
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (st.f.isRemoved()) continue; String id = id(st); Mess m = MESS.get(id); if (m == null) continue;
			if (Pajamas.on(st.f) || st.lying != 0 || Life.now - m.since > 24000) { MESS.remove(id); bare(m); continue; }
			if (st.f.isInWater() || Moments.exposedToRain((ServerLevel) st.f.level(), st.f.blockPosition()) && st.f.level().isRaining() && Life.now - m.since > 200) { wash(st, false); continue; }
			if (m.on != st.f || m.dabs.stream().anyMatch(q -> q.e == null || q.e.isRemoved() || q.bone == null || q.bone.isRemoved())) { bare(m); m.on = st.f; put(m, st.f, "body"); put(m, st.f, "head"); }
			if (!m.told && Life.now - m.since > 60 && st.f.level().getNearestPlayer(st.f, 10) instanceof ServerPlayer p && Chatter.quiet(p) && Dangers.has(st.r.key, "pt.mess") && m.kind.equals("paint")) m.told = Words.say(p, st.f, Dangers.word(st.r.key, "pt.mess"), Chatter.Kind.REACT, "surprised", "");
		}
	}
}
