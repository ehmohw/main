package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.6k: THE LUCKY POCKET WATCH, ON A FOLLOWER. The owner: "won't freeze them, but it may make their eyes spiral briefly for a moment before they shake the trance
 * off. Using the pocket watch on Emma, Ava, Celi, or Pearl multiple times in a row will put them in a permanent trance that the player must pet them to get them
 * out of ... Other followers can react." The spirals are a face of the pack's own ("trance": trance_art.py), put on the head here every tick it lasts, over
 * whatever its moods say. One that's gone right under (three swings; the tag bm.trance, so it lasts) sways, and talks nonsense, and nothing else is heard from
 * it till it's petted. Called home and back, it's awake. Lines: data/bmcompanion/trance.txt.
 */
public final class Trance {
	private Trance() {}

	static final String TAG = "bm.trance";
	private static final Set<String> DEEP = Set.of("emma", "ava", "celi", "pearlq");
	private static final class T { int until, swings, last = -1000, say, sway; boolean shook, deep; int till; String off = "w.off"; boolean hush; UUID owner; List<Display.ItemDisplay> heads = List.of(); int looked = -1000; }
	private static final Map<TamableAnimal, T> ON = new HashMap<>();
	private static boolean mine;                                    // (a line of ours: let through)
	private static final Map<String, String[]> HEADS = new HashMap<>();
	static void stopping() { ON.clear(); OUT.clear(); }
	private static final List<TamableAnimal> OUT = new ArrayList<>();

	/** (Chatter) one that's gone under says only what we give it */
	static boolean mute(Entity host) { return !mine && host.entityTags().contains(TAG); }

	/** (CallFunctionMixin) the watch used: true if it was held up to one of p's followers - the pack's own (freezing what it's pointed at) isn't run */
	public static boolean watch(ServerPlayer p) {
		TamableAnimal f = aimed(p);
		if (f == null) return false;
		if (Roster.ready()) swing(p, f);
		return true;
	}

	/** (Touch) ...or right up against it */
	static boolean held(ServerPlayer p, TamableAnimal f) { if (!Roster.ready() || Crew.info(f) == null || f.entityTags().contains("bm.ffpet")) return false; swing(p, f); return true; }

	/** (CallFunctionMixin) ...and it never freezes a follower, whoever's */
	public static boolean spared(Entity e) { return e instanceof TamableAnimal && Followers.isPackFollower(e); }

	private static TamableAnimal aimed(ServerPlayer p) {
		Vec3 eye = p.getEyePosition(), dir = p.getLookAngle();
		TamableAnimal best = null; double near = 10;
		for (TamableAnimal f : Crew.mine(p, 10)) {
			if (f.entityTags().contains("bm.ffpet")) continue;
			for (double h = 0.2; h <= 2.2; h += 0.4) {
				Vec3 to = f.position().add(0, h, 0).subtract(eye);
				double along = to.dot(dir);
				if (along > 0.3 && along < near && to.subtract(dir.scale(along)).length() < 0.55 && p.hasLineOfSight(f)) { near = along; best = f; }
			}
		}
		return best;
	}

	private static boolean say(ServerPlayer p, TamableAnimal f, String k, Chatter.Kind kind, String other) { return say(p, f, k, kind, other, 0); }
	private static boolean say(ServerPlayer p, TamableAnimal f, String k, Chatter.Kind kind, String other, int by) {
		var i = Crew.info(f);
		String s = i == null ? null : Dangers.word(i.key(), k);
		if (s == null) return false;
		mine = true;
		try { return Words.say(p, f, other == null ? s : Pron.fill(s.replace("{other}", other), by), kind, "", ""); } finally { mine = false; }
	}

	private static void swing(ServerPlayer p, TamableAnimal f) {
		var i = Crew.info(f);
		Life.S st = Life.STATES.get(f);
		if (i == null || st != null && st.lying != 0) return;
		T t = ON.computeIfAbsent(f, x -> new T());
		t.owner = p.getUUID();
		Life.at(f, "playsound minecraft:block.note_block.chime player @a[distance=..16] ~ ~ ~ 0.8 " + (0.6 + 0.15 * Math.min(3, t.swings)));
		Life.particles(f, "minecraft:enchant", 10);
		if (t.deep || Life.now - t.last < 8) return;
		t.swings = Life.now - t.last < 100 ? t.swings + 1 : 1;
		t.last = Life.now;
		if (st != null && !st.act.isEmpty() && !st.act.equals("dance")) Life.end(st);
		f.getLookControl().setLookAt(p, 40, 40);
		if (DEEP.contains(i.key()) && t.swings >= 3) { under(p, f, t); return; }
		t.shook = false; t.until = Life.now + (t.swings > 1 ? 60 : 40);
		if (st != null && !Life.busy(st)) Life.gesture(f, "tilt", 36, p.getId());
	}

	// ---------------------------------------------------------------- (Hypno) a screen, in place of the watch
	static boolean deep(String key) { return DEEP.contains(key); }
	static boolean on(TamableAnimal f) { return f.entityTags().contains(TAG); }
	/** its eyes on the screen for so long; and then it shakes it off (aloud, or not) */
	static void stare(TamableAnimal f, UUID owner, int ticks, boolean aloud) { T t = ON.computeIfAbsent(f, x -> new T()); if (t.deep) return; t.owner = owner; t.shook = false; t.until = Life.now + ticks; t.last = Life.now; t.off = "hy.off"; t.hush = !aloud; }
	/** ...or it doesn't: for that long, unless it's woken */
	static void sink(ServerPlayer p, TamableAnimal f, UUID owner, int ticks) { T t = ON.computeIfAbsent(f, x -> new T()); if (t.deep) return; t.owner = owner; t.till = Life.now + ticks; t.off = "hy.off"; t.deep = true; t.until = Integer.MAX_VALUE; t.say = Life.now + 100; t.sway = Life.now + 20; f.addTag(TAG); f.addTag("bm.lfz"); if (p != null && p.distanceTo(f) < 16) Speech.note(p, f, Component.literal("pet to wake").withColor(0xC8A0FF)); }
	/** (nobody's petted it: it was shaken, or the thing's been switched off) */
	static void rouse(ServerPlayer p, TamableAnimal f, boolean aloud) {
		T t = ON.remove(f); if (t == null && !on(f)) return;
		if (t != null && t.heads.isEmpty() && Crew.info(f) != null) t.heads = heads(f, Crew.info(f).key());
		clear(f, t);
		if (Life.STATES.get(f) instanceof Life.S st) { Life.gesture(f, "shake", 26, -1); Life.face(f, st.r, "surprised", 60); }
		Life.particles(f, "minecraft:poof", 5);
		if (aloud && p != null) say(p, f, DEEP.contains(Crew.info(f).key()) ? "w.woke" : "hy.off", Chatter.Kind.ANSWER, null);
	}

	private static void under(ServerPlayer p, TamableAnimal f, T t) {
		t.deep = true; t.until = Integer.MAX_VALUE; t.say = Life.now + 160; t.sway = Life.now;
		f.addTag(TAG); f.addTag("bm.lfz");                          // (lfz: the pack's own fidgets leave it be)
		say(p, f, "w.under", Chatter.Kind.URGENT, null);
		Speech.note(p, f, Component.literal("pet to wake").withColor(0xC8A0FF));
		List<TamableAnimal> rest = new ArrayList<>();
		for (TamableAnimal o : Crew.mine(p, 16)) if (o != f && !o.entityTags().contains(TAG) && Crew.info(o) != null && Dangers.has(Crew.info(o).key(), "w.see")) rest.add(o);
		if (!rest.isEmpty()) SEEN.add(new Object[] { Life.now + 90, p.getUUID(), rest.get(f.getRandom().nextInt(rest.size())), f, Crew.info(f).name() });
	}
	private static final List<Object[]> SEEN = new ArrayList<>();

	/** (Touch) petted: true if that's what woke it */
	static boolean wake(ServerPlayer p, TamableAnimal f) {
		if (!f.entityTags().contains(TAG)) return false;
		T t = ON.get(f);
		clear(f, t);
		ON.remove(f);
		Life.S st = Life.STATES.get(f);
		if (st != null) { Life.gesture(f, "shake", 26, p.getId()); Life.face(f, st.r, "surprised", 40); }
		Life.particles(f, "minecraft:poof", 6); Life.particles(f, "minecraft:heart", 2);
		Life.at(f, "playsound minecraft:block.note_block.chime player @a[distance=..16] ~ ~ ~ 1 1.6");
		say(p, f, "w.woke", Chatter.Kind.URGENT, null);
		return true;
	}

	private static void clear(TamableAnimal f, T t) {
		f.removeTag(TAG);
		Life.S st = Life.STATES.get(f);
		if (st == null || st.lying == 0 && !Life.minds(st.act)) f.removeTag("bm.lfz");
		if (t != null) for (Display.ItemDisplay d : t.heads) if (d.isAlive()) face(d, false);
	}

	// ------------------------------------------------------------------------------------------------------------------- the face
	/** the display (or two) its face is on: the pack's own word for it (mod/faces.json), or simply its head */
	static List<Display.ItemDisplay> heads(TamableAnimal f, String key) {
		String[] tags = HEADS.computeIfAbsent(key, k -> {
			String[] h = net.blackmarket.companion.body.Faces.head(k);
			Roster.F r = Roster.of(f);
			return h != null ? h : r == null ? new String[0] : new String[] { r.j.get("pre").getAsString() + "head" };
		});
		List<Display.ItemDisplay> out = new ArrayList<>();
		if (tags.length == 0) return out;
		var body = net.blackmarket.companion.body.Bodies.of(f);
		for (Display.ItemDisplay d : f.level().getEntitiesOfClass(Display.ItemDisplay.class, f.getBoundingBox().inflate(5), x -> x.entityTags().containsAll(List.of(tags))))
			if (body == null || net.blackmarket.companion.body.Bodies.of(d) == body || net.blackmarket.companion.body.Bodies.of(d) == null && d.distanceTo(f) < 3.5) out.add(d);
		return out;
	}

	private static void face(Display.ItemDisplay d, boolean on) {
		ItemStack it = ((ItemDisplayAccess) d).bm$item();
		CustomModelData c = it.get(DataComponents.CUSTOM_MODEL_DATA);
		boolean is = c != null && !c.strings().isEmpty() && c.strings().get(0).equals("trance");
		if (is == on) return;
		ItemStack n = it.copy();
		n.set(DataComponents.CUSTOM_MODEL_DATA, new CustomModelData(c == null ? List.of() : c.floats(), c == null ? List.of() : c.flags(), List.of(on ? "trance" : ""), c == null ? List.of() : c.colors()));
		((ItemDisplayAccess) d).bm$set(n);
	}

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		for (var it = SEEN.iterator(); it.hasNext(); ) {
			Object[] o = it.next();
			if (Life.now < (int) o[0]) continue;
			it.remove();
			ServerPlayer p = s.getPlayerList().getPlayer((UUID) o[1]);
			TamableAnimal who = (TamableAnimal) o[2], f = (TamableAnimal) o[3];
			if (p == null || !who.isAlive() || !f.isAlive() || !f.entityTags().contains(TAG)) continue;
			who.getLookControl().setLookAt(f, 40, 40);
			Life.S st = Life.STATES.get(who);
			if (st != null) { st.lookId = f.getId(); st.lookUntil = Life.now + 80; }
			say(p, who, "w.see", Chatter.Kind.ANSWER, (String) o[4], Crew.info(f) == null ? 0 : Pron.of(Crew.info(f).key()));
		}
		// (one that was under when the world was last left)
		if (Life.now % 40 == 0) for (var e : Life.STATES.entrySet()) if (e.getKey().entityTags().contains(TAG) && !ON.containsKey(e.getKey())) {
			T t = new T(); t.deep = true; t.until = Integer.MAX_VALUE; t.say = Life.now + 100; t.sway = Life.now;
			if (e.getValue().owner != null) t.owner = e.getValue().owner.getUUID();
			ON.put(e.getKey(), t);
		}
		for (TamableAnimal f : List.copyOf(OUT)) if (f.isAlive()) { T t = new T(); ON.put(f, t); rouse(f.getOwner() instanceof ServerPlayer p ? p : Rooms.lord(f), f, true); } OUT.clear();
		for (var it = ON.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			TamableAnimal f = e.getKey(); T t = e.getValue();
			if (!f.isAlive() || f.isRemoved()) { it.remove(); continue; }
			var i = Crew.info(f);
			if (i == null) { it.remove(); continue; }
			if (Life.now - t.looked > 20) { t.looked = Life.now; t.heads = heads(f, i.key()); }
			if (t.deep && t.till > 0 && Life.now >= t.till) { it.remove(); OUT.add(f); continue; }
			boolean on = Life.now < t.until;
			for (Display.ItemDisplay d : t.heads) if (d.isAlive()) face(d, on);
			ServerPlayer p = t.owner == null ? null : s.getPlayerList().getPlayer(t.owner);
			Life.S st = Life.STATES.get(f);
			if (t.deep) {
				if (st != null && !st.act.isEmpty()) Life.end(st);
				if (st != null && Life.now >= t.sway && !Life.busy(st)) { t.sway = Life.now + 100; Life.gesture(f, "dance_sway", 104, -1); }
				if (Life.now % 12 == 0 && f.level() instanceof ServerLevel) Life.particles(f, "minecraft:enchant", 1);
				if (p != null && Life.now >= t.say) { t.say = Life.now + 260 + f.getRandom().nextInt(240); if (p.distanceTo(f) < 20 && Chatter.still(p)) say(p, f, t.till > 0 && Life.chance(0.5) && Dangers.has(i.key(), "hy.deep") ? "hy.deep" : "w.deep", Chatter.Kind.ANSWER, null); }
			} else if (!on && !t.shook) {
				t.shook = true;
				if (st != null && !Life.busy(st)) Life.gesture(f, "shake", 22, -1);
				Life.particles(f, "minecraft:poof", 3);
				if (p != null && !t.hush) say(p, f, t.off, Chatter.Kind.ANSWER, null);
				t.off = "w.off"; t.hush = false;
			} else if (!on && Life.now - t.last > 200) it.remove();
		}
	}
}
