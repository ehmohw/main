package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 7.4c [feet] THE PEDICURE KIT. The owner: "Giving a compatible follower a brush if they're home with a shoe rack up grants them a portable pedicure kit, allowing polish changes once a day on the field (they choose at random and don't have to change their nails at all on any given day). This stops if a shoe rack
 * is removed from their room and resumes if placed back. The kit can be disabled from their polish UI with an option that only shows once they have the kit. Ensure polish customization can also be locked by the player."
 * Once a day, some time in it, they think about it (kitDay); four days in ten they leave it as it is. If it can be seen (open toes, or bare feet) they sit down and do it, when you've stopped for a moment; in closed shoes it's done and nothing's said. Somebody who's wearing them can hold it up: a fight, or you walking off, and it's another try later.
 * A lock (PolishMenu, or Shoes & socks) stops this as it does their own at home (RoomShoes.coat). What it's hooked into is all [feet] files.
 */
final class Pedicure {
	private Pedicure() {}
	/** (-Dbmcompanion.kit=true) no waiting for it, for a look */
	private static final boolean NOW = Boolean.getBoolean("bmcompanion.kit");
	private static final class Do { int at = Life.now, color; String who; Props.Prop pot, brush; float yaw; SitPose.Rig r; Vec3 sits; boolean done; }
	private static final Map<TamableAnimal, Do> ON = new HashMap<>(); private static final Map<TamableAnimal, Integer> NEXT = new WeakHashMap<>(); private static final Map<TamableAnimal, Integer> TRIES = new WeakHashMap<>();
	static boolean on(TamableAnimal f) { return ON.containsKey(f); }
	static boolean can(String owner, String key) { return Barefoot.goes(key) && !Barefoot.isMaleFoot(owner, key) && !Barefoot.words(key, "sh.colors").isEmpty(); }

	/** (Barefoot's click) p's right-clicked one of theirs with a brush. True: that's what it was for */
	static boolean give(ServerPlayer p, Entity target, ItemStack held) {
		if (RoomShoes.disabled() || !held.is(Items.BRUSH) || ChaosGem.bmId(held) != null) return false; String me = p.getStringUUID(); Rooms.Live l = null;
		for (Rooms.Live x : Rooms.LIVE.values()) if (x.host != null && x.host.level() == p.level() && x.r.owner.equals(me) && (x.host == target || target.getVehicle() == x.host || target instanceof net.minecraft.world.entity.Interaction && target.distanceTo(x.host) < 1.2)) l = x;
		if (l == null) { for (Life.S st : Life.STATES.values()) if ((st.f == target || target.getVehicle() == st.f) && st.f.getOwner() == p && can(me, st.r.key) && !RoomShoes.kit(me, st.r.key)) { p.sendOverlayMessage(Component.literal("Give " + st.r.name + " a brush at home, with a shoe rack up.").withColor(0xFFB8E0)); return true; } return false; }
		String key = l.r.key, name = l.info().name(); if (!can(me, key)) return false;
		if (!RoomShoes.hasRack(me, key)) { p.sendOverlayMessage(Component.literal(name + " needs a shoe rack in the room first.").withColor(0xFFB8E0)); return true; }
		if (RoomShoes.kit(me, key)) { p.sendOverlayMessage(Component.literal(name + " already has a pedicure kit.").withColor(0xFFB8E0)); return true; }
		if (!p.getAbilities().instabuild) held.shrink(1); RoomShoes.data.kit.add(me + "|" + key); RoomShoes.data.kitOff.remove(me + "|" + key); RoomShoes.dirty = true;
		Life.at(l.host, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..14] ~ ~ ~ 0.8 1.5"); Life.particles(l.host, "minecraft:happy_villager", 6); if (Barefoot.word(key, "pk.gift") instanceof String w) Words.say(p, l.host, w, Chatter.Kind.ANSWER, "happy", "");
		p.sendSystemMessage(Component.literal(name + " has a pedicure kit now! ").withColor(0xFFB8E0).append(Component.literal("Once a day, " + name + " may change polish while out with you. It works while there's a shoe rack in the room. You can lock their polish, or put the kit away, under Shoes & socks.").withColor(0xAAAAAA))); return true;
	}

	/** (each second, for whoever's out with you) */
	private static void field(Life.S st, String who) {
		TamableAnimal f = st.f; String key = st.r.key, id = who + "|" + key; if (on(f) || !RoomShoes.kit(who, key) || RoomShoes.kitOff(who, key) || !RoomShoes.hasRack(who, key) || RoomShoes.polishLocked(who, key) || !can(who, key) || st.owner == null) return;
		long day = Ties.today(); if (RoomShoes.data.kitDay.getOrDefault(id, -1L) == day) return; int next = NEXT.computeIfAbsent(f, k -> Life.now + 1200 + (NOW ? 0 : Rooms.rnd(6000))); if (Life.now < (NOW ? next - 1100 : next)) return;
		String on = Footwear.showing(f); boolean seen = Barefoot.off(f) && Barefoot.sock(f) == null || "__bare".equals(on) || Footwear.isOpenToe(on);
		if (seen && (Footwear.stillBlocked(f, st.owner) && !Barefoot.off(f) || !Life.free(st) || st.lying != 0 || f.getTarget() != null || Life.hovering(f) || Outfits.pending(f) || Footwear.swapping(f) || Chatter.hushed(st.owner) || !f.onGround())) return;
		if (!NOW && Rooms.rnd(10) < 4) { RoomShoes.data.kitDay.put(id, day); RoomShoes.dirty = true; return; }                    // (it likes what it has on)
		Integer c = RoomShoes.fancy(who, key); if (c == null) { RoomShoes.data.kitDay.put(id, day); RoomShoes.dirty = true; return; }
		if (!seen) { RoomShoes.lay(who, key); RoomShoes.data.kitDay.put(id, day); RoomShoes.dirty = true; return; }           // (closed shoes: nobody saw it done)
		if (Barefoot.off(f)) { if (Barefoot.nails(f, c, f.yBodyRot)) { Duo.later(ShoePose.COAT[0] - 1, () -> RoomShoes.lay(who, key)); done(st, id, day); } else NEXT.put(f, Life.now + 600); return; }
		if (!(f.level() instanceof ServerLevel lv)) return; Do d = new Do(); d.color = c; d.who = who; d.yaw = Seat.part(f, "body") instanceof Display.ItemDisplay b ? b.getYRot() : f.yBodyRot; d.r = SitPose.rig(key, Seat.part(f, "legr") instanceof Display.ItemDisplay g ? Seat.plain(g) : ""); d.sits = f.position();
		ON.put(f, d); st.moveTo = null; st.moveToE = null; f.getNavigation().stop(); f.setInSittingPose(false); f.addTag("bm.lfz"); Life.gesture(f, ShoePose.name("nails", d.r), ShoePose.DRY + 10, -1);
		ItemStack pot = new ItemStack(c == 0 ? Items.GLASS_BOTTLE : Items.POTION); if (c != 0) pot.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(java.util.Optional.empty(), java.util.Optional.of(c), List.of(), java.util.Optional.empty()));
		d.pot = Seat.prop(lv, f.position().add(Seat.turned(new Vector3f(-.55f, .1f, .35f), d.yaw)), d.yaw + 30, pot); if (d.pot != null) Seat.turn(d.pot.e, new Quaternionf(), .24f, 0); d.brush = Seat.prop(lv, f.position().add(0, .5, 0), d.yaw, new ItemStack(Items.BRUSH));
	}
	private static void done(Life.S st, String id, long day) {
		RoomShoes.data.kitDay.put(id, day); RoomShoes.dirty = true; ServerPlayer p = st.owner; Duo.later(ShoePose.DRY - 30, () -> { if (p != null && !st.f.isRemoved() && st.f.getTarget() == null && Barefoot.word(st.r.key, "pk.did") instanceof String w) Words.say(p, st.f, w, Chatter.Kind.REACT, "happy", ""); });
	}

	/** (Footwear.each: every tick, before it's sent) */
	static void each(ServerLevel lv) {
		if (Life.now % 20 == 9 && !RoomShoes.data.kit.isEmpty() && !RoomShoes.disabled()) for (Life.S st : List.copyOf(Life.STATES.values())) if (st.f.level() == lv && !st.f.isRemoved() && !st.f.entityTags().contains(Rooms.PET) && st.owner != null && st.f.getOwner() == st.owner) field(st, st.owner.getStringUUID());
		for (Iterator<Map.Entry<TamableAnimal, Do>> it = ON.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next(); TamableAnimal f = e.getKey(); Do d = e.getValue(); if (f.level() != lv && !f.isRemoved()) continue; int t = Life.now - d.at; Life.S st = Life.STATES.get(f); String key = st == null ? "" : st.r.key;
			boolean off = f.isRemoved() || !f.isAlive() || st == null || f.getTarget() != null || Life.carrying(f) || st.lying != 0 || st.owner == null || st.owner.level() != f.level() || st.owner.distanceTo(f) > 8 || f.position().distanceTo(d.sits) > 1.2;
			if (off || t >= ShoePose.DRY) {
				it.remove(); for (Props.Prop x : new Props.Prop[] { d.pot, d.brush }) if (x != null) x.discard(); if (f.isRemoved()) continue; Life.gesture(f, "stop", 0, -1); if (!Trance.active(f) && (st == null || st.lying == 0)) f.removeTag("bm.lfz"); if (off && !d.done) NEXT.put(f, Life.now + 1800 + Rooms.rnd(1200)); continue;
			}
			f.getNavigation().stop(); f.setDeltaMovement(0, Math.min(0, f.getDeltaMovement().y), 0);
			SitPose.Pose p = SitPose.read(ShoePose.name("nails", d.r), key, t, lv.getGameTime() % 100000L);
			if (d.brush != null && d.brush.e != null && p != null) { Vector3f way = new Vector3f(), tip = ShoePose.brush(d.r, p, t, way); tip.sub(new Vector3f(way).mul(.47f * .3f)); d.brush.e.snapTo(f.position().add(Seat.turned(tip, d.yaw)), d.yaw, 0); Seat.turn(d.brush.e, new Quaternionf().rotationTo(new Vector3f(.74f, .67f, 0), way), .3f, 1); }
			if (t == 14 || t == 66) Life.at(f, "playsound minecraft:item.bottle.empty neutral @a[distance=..10] ~ ~ ~ 0.35 1.7"); if ((t > 24 && t < 56 || t > 76 && t < 108) && t % 8 == 0) Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~ ~ 0.16 1.7");
			if (t == ShoePose.COAT[1] && !d.done) { d.done = true; RoomShoes.lay(d.who, key); done(st, d.who + "|" + key, Ties.today()); }
		}
	}
	static void stopping() { for (Do d : ON.values()) for (Props.Prop x : new Props.Prop[] { d.pot, d.brush }) if (x != null) x.discard(); ON.clear(); }
}
