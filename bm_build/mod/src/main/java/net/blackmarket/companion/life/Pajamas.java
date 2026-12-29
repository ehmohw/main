package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 4.4: PAJAMAS. The owner: "I think it'd be fun to work on pajama sets for each follower to change into before going to bed (a quick 180 animation and particles to indicate them changing, they should still remove shoes or socks
 * as normal). There could be a fun interaction if they're summoned if they were sleeping in pajamas (they show up in PJs, are a bit groggy, but change into their normal clothes and carry on) ... The player can have them wear this
 * PJ outfit through their accessories drawer at any time (locking it for 5-10 mins if dynamic outfit changes at home are on; permanent if not, until the player changes them)."
 *   BEDTIME   a turn on the spot, a puff, and it's in them; then its shoes, as ever, and so to bed (Rooms.choose asks bed()). Up again, it's dressed within a minute.
 *   CALLED    out of bed: it comes as it is, yawning, says so (pj.up), and then it's dressed.
 *   YOU       from the drawer (Accessories): five to ten minutes, or for good where its outfit's locked.
 * The parts are pajama_art's: pj_<model> in place of a body's and an arm's; trousers (pjl_<model>) over a leg, so a bare foot or a sock comes out of the end of them. An outfit you've locked at home is left alone.
 */
public final class Pajamas {
	private Pajamas() {}

	/** owner|key -> till when, by you (Long.MAX_VALUE: for good) */
	private static final Map<String, Long> YOURS = new HashMap<>();
	private static final Map<TamableAnimal, Boolean> ON = new WeakHashMap<>();
	private static final Map<TamableAnimal, int[]> TURN = new WeakHashMap<>();       // {when it's changed, to what}
	private static final Map<TamableAnimal, Integer> UP = new WeakHashMap<>();       // (called out of bed: when it's to be dressed)
	private static final Map<TamableAnimal, Integer> ROSE = new WeakHashMap<>();
	private static final Map<Display, Props.Prop> LEGS = new WeakHashMap<>();
	static void stopping() { YOURS.clear(); ON.clear(); TURN.clear(); UP.clear(); ROSE.clear(); for (Props.Prop p : LEGS.values()) p.discard(); LEGS.clear(); }

	public static boolean on(Entity f) { return f instanceof TamableAnimal t && ON.getOrDefault(t, false); }
	static boolean has(String key) { return Seat.has("acc_pajamas_" + key); }
	static boolean yours(String owner, String key) { return YOURS.containsKey(owner + "|" + key) || Rooms.keeps(owner, key, "pj_on"); }

	/** has its owner fixed what it wears at home? */
	private static boolean locked(Rooms.Room r) { return RoomShoes.footLocked(r.owner, r.key) || HomeWear.has(r.key) && !Rooms.wear(r.owner, r.key).isEmpty(); }

	/** (Accessories, the drawer) on or off, by you */
	static void press(ServerPlayer p, Rooms.Live l) {
		String id = l.r.owner + "|" + l.r.key; boolean was = yours(l.r.owner, l.r.key) || l.host != null && on(l.host);
		YOURS.remove(id); Rooms.keeps(l.r.owner, l.r.key, "pj_on", false);
		if (!was) { if (locked(l.r)) Rooms.keeps(l.r.owner, l.r.key, "pj_on", true); else YOURS.put(id, (long) Life.now + 6000 + Rooms.rnd(6000)); }
		TamableAnimal f = Accessories.liveTarget(l);
		if (f != null && Life.STATES.get(f) instanceof Life.S st && st.lying == 0) turn(st, !was);
	}

	/** a turn on the spot; halfway round, it's changed */
	private static void turn(Life.S st, boolean to) {
		TURN.put(st.f, new int[] { Life.now + 9, to ? 1 : 0 });
		Life.gesture(st.f, "spin", 20, -1); Life.face(st.f, st.r, to ? "sleepy" : "happy", 60);
		Life.at(st.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.7 " + (to ? "0.8" : "1.2"));
	}

	/** (Rooms.choose, at bedtime, before its shoes) true: it's changing */
	static boolean bed(Rooms.Live l, Life.S st) {
		if (!has(l.r.key) || l.visiting != null && !l.over || on(l.host) || locked(l.r) && !yours(l.r.owner, l.r.key) || Rooms.dread(l.host.level().getServer(), (ServerLevel) l.host.level())) return false;
		if (TURN.containsKey(l.host)) return true;
		if (st.lying != 0 || !Life.free(st)) return false;
		turn(st, true); Rooms.task(l, st, "pj:on", null, null, 26);
		return true;
	}

	/** (Handover) the one at home was asleep in its pajamas: so is the one that comes */
	static void called(TamableAnimal host, TamableAnimal f, Collection<? extends Entity> parts, boolean asleep) {
		if (!on(host)) return;
		ON.put(f, true); if (asleep) UP.put(f, Life.now + 34 + 110);
		for (Entity e : parts) if (e instanceof Display.ItemDisplay d) dress(d, true);
	}
	/** (Handover) and home again as it is */
	static void home(TamableAnimal f, TamableAnimal now, Collection<? extends Entity> parts) { if (on(f)) { ON.put(now, true); for (Entity e : parts) if (e instanceof Display.ItemDisplay d) dress(d, true); } }

	/** (Life, each second) */
	static void tick() {
		YOURS.values().removeIf(t -> Life.now > t);
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (l.host == null || !has(l.r.key) || !(l.host.level() instanceof ServerLevel lv) || !(Life.STATES.get(l.host) instanceof Life.S st)) continue;
			boolean on = on(l.host), you = yours(l.r.owner, l.r.key);
			if (st.lying != 0) ROSE.put(l.host, Life.now);
			if (TURN.containsKey(l.host) || st.lying != 0 || Life.busy(st) || !l.task.isEmpty() || st.moveTo != null) continue;
			if (you && !on) turn(st, true);
			// (up again: it potters about in them for a bit, first)
			else if (on && !you && (!Town.abed(lv, l) || Rooms.dread(lv.getServer(), lv)) && Life.now - ROSE.getOrDefault(l.host, -100000) > 500) turn(st, false);
		}
		for (Life.S st : Life.STATES.values()) {
			if (st.f.entityTags().contains(Rooms.PET) || !has(st.r.key)) continue;
			boolean on = on(st.f), you = st.owner != null && yours(st.owner.getUUID().toString(), st.r.key);
			if (TURN.containsKey(st.f) || st.lying != 0) continue;
			if (UP.get(st.f) instanceof Integer at) {
				if (Life.now < at - 80 || st.f.getTarget() != null) { if (st.f.getTarget() != null) { UP.remove(st.f); ON.put(st.f, false); } continue; }
				if (Life.now < at) { if (st.owner != null && !st.said) { st.said = true; Life.gesture(st.f, "yawn", 44, -1); Words.say(st.owner, st.f, Dangers.word(st.r.key, "pj.up"), Chatter.Kind.ANSWER, "sleepy", ""); } continue; }
				UP.remove(st.f); st.said = false; if (on && !you) turn(st, false);
			} else if (on != you && !Life.busy(st) && st.f.getTarget() == null) turn(st, you);
		}
	}

	/** (body/Glue, each tick, after what else they wear) */
	public static void each(ServerLevel level) {
		TURN.entrySet().removeIf(e -> {
			TamableAnimal f = e.getKey();
			if (f.isRemoved()) return true;
			if (f.level() != level || Life.now < e.getValue()[0]) return false;
			ON.put(f, e.getValue()[1] == 1); if (Accessories.redo(f)) { } Life.particles(f, "minecraft:cloud", 9); Life.particles(f, e.getValue()[1] == 1 ? "minecraft:note" : "minecraft:happy_villager", 3);
			net.blackmarket.companion.body.Regalia.now(f);
			return true;
		});
		for (var e : ON.entrySet()) {
			TamableAnimal f = e.getKey();
			if (f == null || f.isRemoved() || f.level() != level || !(Bodies.of(f) instanceof Bodies.Body b)) continue;
			for (Display q : b.parts) if (q instanceof Display.ItemDisplay d && !d.isRemoved()) dress(d, e.getValue());
		}
		LEGS.entrySet().removeIf(e -> {
			if (!e.getKey().isRemoved() && e.getValue().e != null && !e.getValue().e.isRemoved()) return false;
			e.getValue().discard(); return true;
		});
	}

	/** its model with no pajamas on, down to the one the pack gave it: "" if there are none cut for it */
	private static String cut(Display.ItemDisplay d, String pre) {
		String m = Seat.plain(d);
		for (int i = 0; i < 3 && !m.isEmpty(); i++) { if (Seat.has(pre + m)) return m; int u = m.lastIndexOf('_'); if (u < 4) break; m = m.substring(0, u); }
		return "";
	}
	private static void dress(Display.ItemDisplay d, boolean on) {
		var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
		if (id == null || !id.getNamespace().equals("bm")) return;
		String p = id.getPath(), leg = on ? cut(d, "pjl_") : "";
		if (!leg.isEmpty()) {
			if (LEGS.get(d) instanceof Props.Prop || !(d.level() instanceof ServerLevel lv)) return;
			Props.Prop q = new Props.Prop(); q.from = d.position(); q.landed = true; q.bone = d; q.dur = Integer.MAX_VALUE;
			q.e = Props.spawn(lv, d.position(), Props.WORN);
			if (q.e == null) return;
			String tag = null; for (String t : d.entityTags()) if (t.startsWith("bm.") && (tag == null || t.length() > tag.length())) tag = t;
			var it = Props.stack("bm:pjl_" + leg); var t = new net.minecraft.nbt.CompoundTag(); t.putString("a", tag == null ? "" : tag); t.putBoolean("bmwear", true); t.putFloat("s", 1);
			net.minecraft.world.item.component.CustomData.set(DataComponents.CUSTOM_DATA, it, t);
			q.e.getSlot(0).set(it); Props.ALL.add(q); LEGS.put(d, q); Bodies.soon();
			return;
		}
		if (!on && LEGS.remove(d) instanceof Props.Prop q) q.discard();
		if (on) { String m = cut(d, "pj_"); if (!m.isEmpty() && !p.equals("pj_" + m)) ((ItemDisplayAccess) d).bm$set(Seat.as(d, "pj_" + m)); }
		else if (p.startsWith("pj_")) ((ItemDisplayAccess) d).bm$set(Seat.as(d, p.substring(3)));
	}
	/** the trousers go on and off with the body they're on (Handover holds them as it holds what else is worn) */
	static java.util.List<Entity> hold(TamableAnimal f) {
		var out = new java.util.ArrayList<Entity>();
		if (Bodies.of(f) instanceof Bodies.Body b) for (Display d : b.parts) if (LEGS.remove(d) instanceof Props.Prop q && q.e != null) { Props.ALL.remove(q); out.add(q.e); }
		return out;
	}
}
