package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.body.Present;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * 3.8a: THE HYPNO-TRON. The owner: "It functions similarly to using the pocket watch on followers as a gag. They will stare at the screen, most will shake it off, but the ones who can go into permanent trance from the watch can get stuck for awhile unless the
 * player wakes them or another followers come in and shakes them awake. The screen can also be turned off so that they cannot use it (only able to be turned on by the player). For compatible groups, they can get affected together."
 * The screen's a piece of Decor's (from /bmcompanion hypnotron); a right-click's its switch, and nobody else ever touches that. Somebody by it with nothing on wanders over, and whoever else is about comes too; they stare (Trance's spiral eyes). Most shake
 * it off. Of those who can go right under (Trance.DEEP), some do, all of them together: for three to six minutes, or till they're petted, or it's switched off, or somebody comes and shakes them. In sunglasses it does nothing to them.
 */
final class Hypno {
	private Hypno() {}

	private static final String KIND = "hypnotron";
	private static final class Watch { Life.S st; Display.ItemDisplay tv; UUID owner; Vec3 spot; boolean staring, lead, shaded; int since = Life.now, until; Crowd with; }
	private static final class Crowd { boolean under; }
	private static final class Stuck { Life.S st; Display.ItemDisplay tv; UUID owner; int since = Life.now, asked; float yaw; }
	private static final class Help { Life.S a; Stuck b; int since = Life.now, shook; }
	private static final List<Watch> ON = new ArrayList<>();
	private static final List<Stuck> STUCK = new ArrayList<>();
	private static final List<Help> HELP = new ArrayList<>();
	private static final Map<String, Integer> NEXT = new HashMap<>();
	static void stopping() { ON.clear(); STUCK.clear(); HELP.clear(); NEXT.clear(); }

	private static CompoundTag tag(Entity e) { CustomData c = e instanceof Display.ItemDisplay d ? d.getSlot(0).get().get(DataComponents.CUSTOM_DATA) : null; return c == null ? null : c.copyTag(); }
	private static boolean screen(Entity e) { CompoundTag t = tag(e); return t != null && KIND.equals(t.getStringOr("bmdecor", "")); }
	private static boolean lit(Entity e) { return !e.isRemoved() && screen(e) && !tag(e).getBooleanOr("off", false); }

	/** (Decor: a click on something you've put up) */
	static boolean toggle(ServerPlayer p, ServerLevel lv, Entity hit) {
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, hit.getBoundingBox().inflate(1.5), x -> x.entityTags().contains("bm.hput_" + hit.getStringUUID()) && screen(x))) {
			if (!p.mayBuild() || !lv.mayInteract(p, hit.blockPosition())) return true;
			if (HypnoFeet.tune(p, lv, d, p.getMainHandItem())) return true;   // [feet]
			CompoundTag t = tag(d); boolean off = !t.getBooleanOr("off", false); t.putBoolean("off", off);
			ItemStack it = d.getSlot(0).get().copy(); it.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); it.set(DataComponents.ITEM_MODEL, Identifier.parse(off ? "bm:hypnotron_off" : "bm:hypnotron")); d.getSlot(0).set(it);
			Life.at(d, "playsound minecraft:block.lever.click neutral @a[distance=..12] ~ ~ ~ 0.6 " + (off ? "0.8" : "1.2"));
			Life.at(d, "playsound minecraft:block.beacon." + (off ? "deactivate" : "activate") + " neutral @a[distance=..12] ~ ~ ~ 0.25 1.8");
			p.sendOverlayMessage(Component.literal(off ? "Hypno-Tron: off" : "Hypno-Tron: on").withColor(off ? 0xA0A0B0 : 0xC8A0FF));
			if (off) { for (Watch w : List.copyOf(ON)) if (w.tv == d) drop(w, true); boolean first = true; for (Stuck s : List.copyOf(STUCK)) if (s.tv == d) { STUCK.remove(s); if (!s.st.f.isRemoved()) { Trance.rouse(who(s.owner), s.st.f, first); HypnoFeet.rouse(who(s.owner), s.st); } first = false; } }   // [feet] was: if (off) { for (Watch w : List.copyOf(ON)) if (w.tv == d) drop(w, true); boolean first = true; for (Stuck s : List.copyOf(STUCK)) if (s.tv == d) { STUCK.remove(s); if (!s.st.f.isRemoved()) Trance.rouse(who(s.owner), s.st.f, first); first = false; } }
			else Duo.later(30, () -> { if (lit(d)) gather(d, lv, true); });
			return true;
		}
		return false;
	}

	private static ServerPlayer who(UUID owner) { return owner == null || Life.server == null ? null : Life.server.getPlayerList().getPlayer(owner); }
	private static UUID owner(Life.S st) { Rooms.Live l = Duo.live(st); if (l != null) return UUID.fromString(l.r.owner); var o = st.f.getOwnerReference(); return o == null ? null : o.getUUID(); }
	private static Vec3 front(Entity tv) { double y = Math.toRadians(tv.getYRot()); return new Vec3(-Math.sin(y), 0, Math.cos(y)); }
	private static boolean sees(Life.S st, Entity tv) {
		Vec3 eye = st.f.position().add(0, 1.2, 0), d = eye.subtract(tv.position()), at = tv.position().add(front(tv).scale(0.3));
		return d.dot(front(tv)) > 0.6 && Math.abs(d.y) < 4 && st.f.level().clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, st.f)).getType() == HitResult.Type.MISS;
	}
	private static boolean in(Life.S st) { for (Watch w : ON) if (w.st == st) return true; for (Help h : HELP) if (h.a == st) return true; return false; }

	/** those about it with nothing on, and drawn in (all: it's only just been switched on) */
	private static void gather(Display.ItemDisplay tv, ServerLevel lv, boolean all) {
		if (ON.stream().anyMatch(w -> w.tv == tv) || STUCK.stream().anyMatch(s -> s.tv == tv)) return;
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : Life.STATES.values()) if (st.f.level() == lv && st.f.distanceTo(tv) < 10 && !in(st) && Duo.able(st) && !Trance.on(st.f) && !Pranks.in(st) && (all || Life.now >= NEXT.getOrDefault(owner(st) + st.r.key, 0) && Habits.may(st, "hypno")) && sees(st, tv)) can.add(st);
		if (can.isEmpty()) return;
		java.util.Collections.shuffle(can);
		Crowd c = new Crowd(); c.under = Life.chance(0.65); boolean lead = true; int n = 0;
		for (Life.S st : can) {
			if (!lead && !all && Life.chance(0.25)) continue;
			if (n >= 6) break;
			// (side by side in front of it, and then a row behind)
			Vec3 f = front(tv), side = new Vec3(-f.z, 0, f.x), at = null;
			for (int k = n; k < 12 && at == null; k++) {
				double off = (k % 3 == 0 ? 0 : k % 3 == 1 ? 1.05 : -1.05), back = 1.9 + 1.15 * (k / 3);
				Vec3 g = Idle.near(lv, new Vec3(tv.getX(), st.f.getY(), tv.getZ()).add(f.scale(back)).add(side.scale(off)), 0, 0.6);
				if (g != null && Math.abs(g.y - st.f.getY()) < 1.6 && ON.stream().noneMatch(w -> w.tv == tv && w.spot.distanceTo(g) < 0.8)) at = g;
			}
			if (at == null) continue;
			Watch w = new Watch(); w.st = st; w.tv = tv; w.owner = owner(st); w.spot = at; w.with = c; w.lead = lead; w.shaded = Eyewear.shaded(st.f);
			if (!st.act.isEmpty()) Life.end(st);
			Life.begin(st, "hypno", 0); Life.go(st, at, 0, 0.6);
			Habits.did(st, "hypno"); NEXT.put(w.owner + st.r.key, Life.now + 3600 + Rooms.rnd(4800)); ON.add(w); n++; lead = false;
		}
	}
	private static void drop(Watch w, boolean shake) {
		ON.remove(w);
		if (w.st.f.isRemoved()) return;
		if (w.staring && !w.shaded) Trance.stare(w.st.f, w.owner, 1, false);
		if (w.st.act.equals("hypno")) Life.end(w.st);
		if (shake && !w.staring) Life.gesture(w.st.f, "tilt", 24, -1);
	}
	/** out with you, and you've gone on without it */
	private static boolean left(Life.S st) { return Duo.live(st) == null && st.f.getOwner() instanceof ServerPlayer p && (p.level() != st.f.level() || st.f.distanceTo(p) > 12); }

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		if (Life.now % 20 == 9) for (Entity e : List.copyOf(Present.watched(Decor.MINE)))
			if (e instanceof Display.ItemDisplay tv && lit(tv) && tv.level() instanceof ServerLevel lv && Life.chance(0.022) && lv.getNearestPlayer(tv, 40) != null) gather(tv, lv, false);
		for (Watch w : List.copyOf(ON)) {
			Life.S st = w.st;
			if (st.f.isRemoved() || !st.f.isAlive() || !lit(w.tv) || !st.act.equals("hypno") || st.f.getTarget() != null || Life.busy(st) || st.f.level() != w.tv.level() || left(st) || Life.now - w.since > 700) { drop(w, false); continue; }
			if (!w.staring) {
				double d = Math.hypot(st.f.getX() - w.spot.x, st.f.getZ() - w.spot.z);
				if (d > 0.35 && Life.now - w.since < 160) continue;
				if (d > 3 || !sees(st, w.tv)) { drop(w, false); continue; }                             // (couldn't get to it)
				st.moveTo = null; st.moveToE = null; st.f.getNavigation().stop();
				w.staring = true; int n = w.shaded ? 90 : 130 + Rooms.rnd(70); w.until = Life.now + n;
				Life.hold(st, Care.toward(st.f.position(), w.tv.position()), n + 30);
				Life.gesture(st.f, "tilt", 40, -1);
				if (!w.shaded) Duo.later(24, () -> { if (ON.contains(w)) Trance.stare(st.f, w.owner, Math.max(20, w.until - Life.now), w.lead || Life.chance(0.3)); });
				ServerPlayer p = who(w.owner);
				if (w.lead && p != null && p.level() == st.f.level() && p.distanceTo(st.f) < 16) Words.say(p, st.f, Dangers.word(st.r.key, "hy.look"), Chatter.Kind.REACT, "", "");
				continue;
			}
			if (Life.now < w.until) { if (w.shaded || Life.now % 30 != 0) continue; Life.particles(st.f, "minecraft:enchant", 2); continue; }
			ON.remove(w);
			boolean under = !w.shaded && w.with.under && Trance.deep(st.r.key);
			float yaw = Care.toward(st.f.position(), w.tv.position());
			Life.end(st);
			if (w.shaded) { Life.gesture(st.f, "shake", 24, -1); continue; }                             // (nothing much on, from in there)
			if (under) { Trance.sink(who(w.owner), st.f, w.owner, 3600 + Rooms.rnd(3600)); Stuck k = new Stuck(); k.st = st; k.tv = w.tv; k.owner = w.owner; k.yaw = yaw; STUCK.add(k); HypnoFeet.enter(st, w.tv, w.owner); }   // [feet] was: if (under) { Trance.sink(who(w.owner), st.f, w.owner, 3600 + Rooms.rnd(3600)); Stuck k = new Stuck(); k.st = st; k.tv = w.tv; k.owner = w.owner; k.yaw = yaw; STUCK.add(k); }
		}
		for (Stuck k : List.copyOf(STUCK)) {
			Life.S st = k.st;
			if (st.f.isRemoved() || !Trance.on(st.f)) { STUCK.remove(k); if (!st.f.isRemoved()) { st.holdTill = Life.now; HypnoFeet.rouse(who(k.owner), st); } continue; }   // [feet] was: if (st.f.isRemoved() || !Trance.on(st.f)) { STUCK.remove(k); if (!st.f.isRemoved()) st.holdTill = Life.now; continue; }     // (petted, or it wore off)
			if (left(st)) { STUCK.remove(k); Trance.rouse(who(k.owner), st.f, false); HypnoFeet.rouse(who(k.owner), st); st.holdTill = Life.now; continue; }   // [feet] was: if (left(st)) { STUCK.remove(k); Trance.rouse(who(k.owner), st.f, false); st.holdTill = Life.now; continue; }
			Life.hold(st, k.yaw, 30);
			int in = Life.now - k.since;
			if (in < 600 || Life.now % 100 != 13 || HELP.stream().anyMatch(h -> h.b == k)) continue;
			Life.S by = null; double bd = 12;
			for (Life.S o : Life.STATES.values()) if (o != st && o.f.level() == st.f.level() && !Trance.on(o.f) && !in(o) && java.util.Objects.equals(owner(o), k.owner) && Duo.able(o) && o.f.distanceTo(st.f) < bd && o.f.hasLineOfSight(st.f)) { bd = o.f.distanceTo(st.f); by = o; }
			if (by != null) { if (!Life.chance(0.4)) continue; Help h = new Help(); h.a = by; h.b = k; if (!by.act.isEmpty()) Life.end(by); Life.begin(by, "hypno", 0); Life.go(by, st.f, 1.3, 0.7); HELP.add(h); }
			else if (in > 1200 && Life.now - k.asked > 600 && Duo.live(st) instanceof Rooms.Live l && l.visiting == null && st.f.level() instanceof ServerLevel lv) {      // (nobody in: somebody comes to see where it's got to)
				k.asked = Life.now;
				List<Rooms.Live> o = new ArrayList<>(Rooms.LIVE.values()); java.util.Collections.shuffle(o);
				for (Rooms.Live x : o) if (x != l && x.host != null && x.visiting == null && x.r.owner.equals(l.r.owner) && Life.STATES.get(x.host) instanceof Life.S z && Duo.able(z)) { boolean was = Town.asking; Town.asking = true; try { if (Rooms.callOn(lv, x, z, null, l)) break; } finally { Town.asking = was; } }
			}
		}
		for (Help h : List.copyOf(HELP)) {
			Life.S a = h.a, b = h.b.st;
			if (a.f.isRemoved() || b.f.isRemoved() || !a.f.isAlive() || !a.act.equals("hypno") || h.shook == 0 && (!Trance.on(b.f) || Life.now - h.since > 300) || left(a)) { HELP.remove(h); if (!a.f.isRemoved() && a.act.equals("hypno")) Life.end(a); continue; }
			if (h.shook == 0) {
				if (a.f.distanceTo(b.f) > 2.2) continue;
				a.moveTo = null; a.moveToE = null; a.f.getNavigation().stop(); h.shook = Life.now;
				Life.hold(a, Care.toward(a.f.position(), b.f.position()), 90); Life.gesture(a.f, a.r.kind.equals("biped") ? "slap" : "hop", 30, b.f.getId());
				ServerPlayer p = who(h.b.owner); String w = Dangers.word(a.r.key, "hy.help");
				if (w != null && p != null && p.level() == a.f.level() && p.distanceTo(a.f) < 16) Words.say(p, a.f, Pron.fill(w.replace("{other}", b.r.name), Pron.of(b.r.key)), Chatter.Kind.ANSWER, "surprised", "");
				continue;
			}
			if (Life.now - h.shook == 30 && Trance.on(b.f)) Life.gesture(b.f, "flinch", 20, a.f.getId());
			if (Life.now - h.shook == 46) { STUCK.remove(h.b); b.holdTill = Life.now; Trance.rouse(who(h.b.owner), b.f, true); HypnoFeet.rouse(who(h.b.owner), b); }   // [feet] was: if (Life.now - h.shook == 46) { STUCK.remove(h.b); b.holdTill = Life.now; Trance.rouse(who(h.b.owner), b.f, true); }
			if (Life.now - h.shook > 80) { HELP.remove(h); Life.end(a); a.holdTill = Life.now; }
		}
	}
}
