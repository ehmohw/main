package net.blackmarket.companion.life;

import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.4b: A SCENE'S PROPS - things in the world for a moment, then gone: what one of them throws (Leo's own trident, off his
 * model: it flies in an arc, lands stuck in the ground, and Bender carries it back) and the Gem's sketches (line drawings in
 * light that move on their own paths - a duck that waddles and then flies off, a tiny Mr. Capshun, a butterfly, a crown).
 * Each is a display entity the mod moves itself (tagged bm.lifeprop; one with no scene left is cleared away).
 */
final class Props {
	private Props() {}

	static final List<Prop> ALL = new ArrayList<>();

	static final class Prop {
		Display.ItemDisplay e;
		ItemStack item = ItemStack.EMPTY;
		String part = "";                              // (a toss: the thrower's part it is, hidden while it's away)
		Vec3 from, to, dir;
		int t0, dur;
		boolean landed, done, scene;                    // (scene: a scene moves it. Anything else held, loose() does)
		String tag;                                     // (Outfits: which it is)
		String sketch;                                  // (a sketch: its kind; and who it's for)
		Entity aud;
		String cur = "";
		// 3.4e: a held prop (a doll, a coin, a cake, a stick): it follows its holder - at off (x left, y up, z forward), or
		// tossed up and caught (flip), turning (spin), over their head (over); handed on (give) it flies across to the new one
		Display bone;                                   // (3.7q: in an animal's mouth: drawn there by the client, as the head goes. mouth)
		Entity holder; Vec3 off; String motion; Entity was; int gaveAt = -1000; float spin;

		void discard() {
			if (e != null && !e.isRemoved()) e.discard();
			done = true;
		}
	}

	static Display.ItemDisplay spawn(ServerLevel level, Vec3 at, String nbt) {
		MinecraftServer s = level.getServer();
		var src = s.createCommandSourceStack().withSuppressedOutput().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER)
			.withLevel(level).withPosition(at);
		try {
			s.getCommands().performPrefixedCommand(src, "summon minecraft:item_display ~ ~ ~ {Tags:[\"bm.lifeprop\",\"bm.lifenew\"]," + nbt + "}");
		} catch (Exception ignored) {}
		for (Display.ItemDisplay d : level.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(at, at).inflate(0.6), x -> x.entityTags().contains("bm.lifenew"))) {
			d.removeTag("bm.lifenew");
			return d;
		}
		return null;
	}

	/** c throws its part (its own item, off its model) dist blocks ahead, landing in ticks; kept within a few blocks of you */
	static Prop toss(Life.S c, String part, double dist, int ticks, Entity owner) {
		ServerLevel level = (ServerLevel) c.f.level();
		Display.ItemDisplay held = null; double bd = 1e9;
		for (Display.ItemDisplay d : level.getEntitiesOfClass(Display.ItemDisplay.class, c.f.getBoundingBox().inflate(3), x -> x.entityTags().contains(c.r.pre + part))) {
			double dd = d.distanceToSqr(c.f);
			if (dd < bd) { bd = dd; held = d; }
		}
		Prop p = new Prop();
		p.item = held != null ? held.getSlot(0).get().copy() : new ItemStack(Items.TRIDENT);
		if (p.item.isEmpty()) p.item = new ItemStack(Items.TRIDENT);
		p.part = part;
		p.dir = Vec3.directionFromRotation(0, c.f.getYRot());
		Vec3 aim = c.f.position().add(p.dir.scale(dist));
		if (aim.distanceTo(owner.position()) > 8) aim = owner.position().add(aim.subtract(owner.position()).multiply(1, 0, 1).normalize().scale(6));
		Vec3 ground = Idle.near(level, aim, 0, 1.2);
		p.to = ground != null ? ground : aim;
		p.from = c.f.position().add(0, c.f.getBbHeight() * 0.85 + 0.3, 0).add(p.dir.scale(0.3));
		p.t0 = Life.now; p.dur = Math.max(8, ticks);
		p.e = spawn(level, p.from, "teleport_duration:2,item_display:\"fixed\",transformation:{left_rotation:[0.7071f,0f,0f,0.7071f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[1f,1f,1f]}");
		if (p.e == null) return null;
		p.e.getSlot(0).set(p.item.copy());
		ALL.add(p);
		return p;
	}

	/** 3.4e: the item c's part shows (Leo's trident, off his model), or EMPTY */
	static ItemStack part(Life.S c, String part) {
		Display.ItemDisplay held = null; double bd = 1e9;
		for (Display.ItemDisplay d : c.f.level().getEntitiesOfClass(Display.ItemDisplay.class, c.f.getBoundingBox().inflate(3), x -> x.entityTags().contains(c.r.pre + part))) {
			double dd = d.distanceToSqr(c.f);
			if (dd < bd) { bd = dd; held = d; }
		}
		return held == null ? ItemStack.EMPTY : held.getSlot(0).get().copy();
	}

	/** item: an item id (minecraft:cake), or a model of the pack's own (bm:tul_coin - shown on paper) */
	static ItemStack stack(String item) {
		if (item.startsWith("bm:")) {
			ItemStack it = new ItemStack(Items.PAPER);
			it.set(DataComponents.ITEM_MODEL, Identifier.parse(item));
			return it;
		}
		var i = net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(Identifier.parse(item));
		return new ItemStack(i.isPresent() ? i.get() : Items.PAPER);
	}

	/** 3.4e: item held by holder, at off, moving as motion says, for ticks (the scene's end clears it sooner) */
	static Prop held(Entity holder, String item, int ticks, String motion, Vec3 off, double scale) {
		ServerLevel level = (ServerLevel) holder.level();
		Prop p = new Prop();
		p.holder = holder; p.off = off; p.motion = motion; p.item = stack(item);
		p.t0 = Life.now; p.dur = Math.max(10, ticks);
		p.from = at(p, 0);
		String sc = String.format(java.util.Locale.ROOT, "%.2ff", scale);
		p.e = spawn(level, p.from, "teleport_duration:2,item_display:\"fixed\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:["
			+ sc + "," + sc + "," + sc + "]}");
		if (p.e == null) return null;
		p.e.getSlot(0).set(p.item.copy());
		Life.at(p.e, "particle minecraft:poof ~ ~ ~ 0.1 0.1 0.1 0.01 3");
		ALL.add(p);
		return p;
	}

	/** 3.7q, the owner: "snacks (like bones) don't fit properly in a pet follower's mouth" (it hung in the air about where the head was joined on, and showed in its cheek). Across the front of its own snout, held between its teeth, both ends sticking out; and it goes with the head (the client's doing, as a Champion's regalia is). Null: there's no telling where its mouth is */
	static Prop mouth(Life.S st, String item, int ticks) {
		String role = !(st.r.j.get("bones") instanceof com.google.gson.JsonObject b) || !b.has("head") || b.get("head").isJsonNull() ? "head" : b.get("head").getAsString();
		Display.ItemDisplay head = Seat.part(st.f, role);
		float[][] all = head == null ? null : net.blackmarket.companion.body.Geom.boxesOf(head);
		if (all == null || all.length == 0) return null;
		float[] s = null;                                                                        // (the snout: what sticks out furthest in front, below the eyes)
		float low = 1e9f, high = -1e9f; for (float[] b : all) { low = Math.min(low, b[1]); high = Math.max(high, b[4]); }
		for (float[] b : all) if (b[1] < low + (high - low) * 0.4f && b[3] - b[0] > 0.08f && (s == null || b[2] < s[2] - 0.004f)) s = b;
		if (s == null) return null;
		float w = s[3] - s[0], size = Math.max(0.24f, Math.min(0.5f, w * 1.75f));
		ItemStack it = stack(item);
		var t = new net.minecraft.nbt.CompoundTag(); t.putString("a", st.r.pre + role); t.putBoolean("bmwear", true);
		t.putFloat("x", -(s[0] + s[3]) / 2); t.putFloat("y", s[1] + (s[4] - s[1]) * 0.22f); t.putFloat("z", -s[2] - 0.035f); t.putFloat("s", size); t.putFloat("r", 45);
		net.minecraft.world.item.component.CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		Prop p = new Prop(); p.from = head.position(); p.landed = true; p.bone = head; p.t0 = Life.now; p.dur = Math.max(10, ticks); p.item = it;
		p.e = spawn((ServerLevel) st.f.level(), p.from, WORN);
		if (p.e == null) return null;
		p.e.getSlot(0).set(it.copy()); ALL.add(p); net.blackmarket.companion.body.Bodies.soon();
		return p;
	}

	/** where a held prop is now (its holder's off, turned with the holder's body) */
	static Vec3 at(Prop p, int el) {
		Entity h = p.holder;
		float yaw = h instanceof net.minecraft.world.entity.LivingEntity le ? le.yBodyRot : h.getYRot();
		Vec3 o = p.off;
		if (p.motion.equals("over")) o = new Vec3(0, h.getBbHeight() + 0.55 + 0.05 * Math.sin(el * 0.2), 0);
		Vec3 w = o.yRot((float) Math.toRadians(-yaw));
		Vec3 here = h.position().add(w);
		if (p.motion.equals("flip")) {                                  // (up, turning over and over, and caught - the first 24 ticks)
			double u = Math.min(1, el / 24.0);
			here = here.add(0, 2.4 * 4 * u * (1 - u), 0);
		}
		if (p.motion.equals("sip")) here = here.add(0, 0.22 * lift(el), 0);          // (3.7l: up to its mouth, and down. Anim's "sip" keeps the same time)
		if (p.was != null && Life.now - p.gaveAt < 10) {               // (handed on: across from the last one)
			double u = (Life.now - p.gaveAt) / 10.0;
			Vec3 from = p.was.position().add(0, p.was.getBbHeight() * 0.6, 0);
			here = from.add(here.subtract(from).scale(u)).add(0, 0.6 * Math.sin(Math.PI * u), 0);
		}
		return here;
	}

	static double lift(int el) { double k = (el % 60) / 60.0; return k < 0.55 ? 0 : Math.sin(Math.PI * (k - 0.55) / 0.45); }

	/** onto someone else (or you) */
	static void give(Prop p, Entity to, Vec3 off) {
		if (p.holder == null) return;
		p.was = p.holder; p.gaveAt = Life.now; p.holder = to; p.off = off;
	}

	/** the Gem's drawing, for aud: kind duck, capshun, butterfly or crown */
	static Prop sketch(Life.S c, String kind, int ticks, Entity aud) {
		ServerLevel level = (ServerLevel) c.f.level();
		Prop p = new Prop();
		p.sketch = kind; p.aud = aud;
		p.t0 = Life.now; p.dur = Math.max(20, ticks);
		Vec3 toward = aud.position().subtract(c.f.position()).multiply(1, 0, 1);
		p.dir = toward.lengthSqr() < 0.01 ? new Vec3(1, 0, 0) : toward.normalize();
		p.from = c.f.position().add(0, c.f.getBbHeight() * 0.7, 0).add(p.dir.scale(0.4));
		p.e = spawn(level, p.from, "billboard:\"center\",teleport_duration:2,brightness:{sky:15,block:15},item_display:\"fixed\","
			+ "transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.75f,0.75f,0.75f]}");
		if (p.e == null) return null;
		p.cur = kind.equals("duck") ? "duck_w0" : kind + "_0";
		frame(p, p.cur);
		Life.at(p.e, "particle minecraft:end_rod ~ ~ ~ 0.2 0.2 0.2 0.02 8");
		Life.at(p.e, "playsound minecraft:block.amethyst_block.chime neutral @a ~ ~ ~ 0.8 1.6");
		ALL.add(p);
		return p;
	}

	static void frame(Prop p, String f) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "life_sk_" + f));
		p.e.getSlot(0).set(it);
	}

	/** 3.7l: what's held outside a scene (a cup, a book, the food they tempt you with) was put there and never moved again, nor taken away when its time was up */
	/** (3.8d, body/Glue, before a tick's movement is sent) whatever's worn on a bone (glasses, a hat, a snack in its mouth) is where that is and turned as it is, as a crown is. The owner: "The glasses being super jittery": they were sent a tick
	 *  behind, facing south, and each time that came in they were drawn so till the client had put them back */
	public static void worn(net.minecraft.server.level.ServerLevel level) {
		for (Prop p : ALL) if (p.bone != null && !p.done && p.e != null && !p.e.isRemoved() && !p.bone.isRemoved() && p.e.level() == level)
			if (p.e.getX() != p.bone.getX() || p.e.getY() != p.bone.getY() || p.e.getZ() != p.bone.getZ() || p.e.getYRot() != p.bone.getYRot() || p.e.getXRot() != p.bone.getXRot()) p.e.snapTo(p.bone.position(), p.bone.getYRot(), p.bone.getXRot());
	}
	static final String WORN = "teleport_duration:2,item_display:\"none\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0f,0f,0f]}";
	static void loose() { for (Prop p : List.copyOf(ALL)) if ((p.holder != null || p.bone != null) && !p.scene && !p.done) tick(p); }

	/** each tick: the flight and landing, or the sketch's path */
	static void tick(Prop p) {
		if (p.done) return;
		if (p.e == null || p.e.isRemoved()) { p.done = true; return; }
		int el = Life.now - p.t0;
		if (p.bone != null) { if (el >= p.dur || p.bone.isRemoved()) p.discard(); return; }
		if (p.holder != null) {
			if (el >= p.dur || !p.holder.isAlive()) { Life.at(p.e, "particle minecraft:poof ~ ~ ~ 0.1 0.1 0.1 0.01 4"); p.discard(); return; }
			float yaw = p.holder instanceof net.minecraft.world.entity.LivingEntity le ? le.yBodyRot : p.holder.getYRot();
			if (p.motion.equals("spin") || p.motion.equals("flip") && el < 24) p.spin += p.motion.equals("flip") ? 47 : 9;
			else p.spin *= 0.8f;
			if (p.motion.equals("flip") && el == 1) Life.at(p.e, "playsound minecraft:block.chain.place neutral @a ~ ~ ~ 0.6 2.0");
			if (p.motion.equals("flip") && el == 24) Life.at(p.e, "playsound minecraft:entity.item.pickup neutral @a ~ ~ ~ 0.6 1.6");
			float sway = p.motion.equals("dangle") ? (float) (Math.sin(el * 0.28) * 10.0) : 0f;
			p.e.snapTo(at(p, el), yaw + p.spin + sway, p.motion.equals("dangle") ? (float) (Math.cos(el * 0.22) * 4.0) : 0);
			return;
		}
		if (p.sketch == null) {
			if (p.landed) return;
			double u = Math.min(1, el / (double) p.dur);
			Vec3 at = pos(p, u), next = pos(p, Math.min(1, u + 0.05));
			Vec3 v = next.subtract(at);
			float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z)), pitch = (float) -Math.toDegrees(Math.atan2(v.y, Math.sqrt(v.x * v.x + v.z * v.z)));
			if (u >= 1) {
				p.landed = true;
				yaw = (float) Math.toDegrees(Math.atan2(-p.dir.x, p.dir.z));
				p.e.snapTo(p.to.add(0, 0.55, 0).subtract(p.dir.scale(0.15)), yaw, 62);
				Life.at(p.e, "playsound minecraft:item.trident.hit_ground neutral @a ~ ~ ~ 1 1");
				Life.at(p.e, "particle minecraft:block{block_state:\"minecraft:dirt\"} ~ ~-0.4 ~ 0.15 0.05 0.15 0 8");
				return;
			}
			p.e.snapTo(at, yaw, pitch);
			if (el == 1) Life.at(p.e, "playsound minecraft:item.trident.throw neutral @a ~ ~ ~ 1 1");
			return;
		}
		if (el >= p.dur || p.aud == null || !p.aud.isAlive()) {
			Life.at(p.e, "particle minecraft:end_rod ~ ~ ~ 0.25 0.25 0.25 0.03 12");
			Life.at(p.e, "playsound minecraft:block.amethyst_cluster.break neutral @a ~ ~ ~ 0.6 1.8");
			p.discard();
			return;
		}
		double u = el / (double) p.dur;
		Vec3 a = p.aud.position();
		Vec3 perp = new Vec3(-p.dir.z, 0, p.dir.x);
		double h = p.aud.getBbHeight();
		Vec3 at;
		String f;
		switch (p.sketch) {
			case "duck" -> {
				if (u < 0.55) {                                               // waddling across in front of them
					double w = u / 0.55;
					at = a.subtract(p.dir.scale(1.3)).add(perp.scale(-1.3 + 2.6 * w)).add(0, 0.35 + 0.06 * Math.abs(Math.sin(el * 0.6)), 0);
					f = (el / 5) % 2 == 0 ? "duck_w0" : "duck_w1";
				} else {                                                      // ...then up and round them, and away
					double w = (u - 0.55) / 0.45, ang = w * Math.PI * 2.2;
					Vec3 r = perp.scale(Math.cos(ang) * 1.5).add(p.dir.scale(-Math.sin(ang) * 1.5));
					at = a.add(r).add(0, 0.4 + 2.8 * w, 0);
					f = (el / 3) % 2 == 0 ? "duck_f0" : "duck_f1";
				}
			}
			case "capshun" -> {
				at = a.subtract(p.dir.scale(1.1)).add(perp.scale(0.5 * Math.sin(el * 0.05))).add(0, h * 0.8 + 0.06 * Math.sin(el * 0.2), 0);
				f = (el / 8) % 2 == 0 ? "capshun_0" : "capshun_1";
			}
			case "butterfly" -> {
				double ang = el * 0.09;
				at = a.add(perp.scale(Math.cos(ang) * 0.9)).add(p.dir.scale(-Math.sin(ang) * 0.9)).add(0, h + 0.15 + 0.25 * Math.sin(ang * 3), 0);
				f = (el / 3) % 2 == 0 ? "butterfly_0" : "butterfly_1";
			}
			case "ghost" -> {                                                 // 3.4e: Cecil's story's ghost - drifting before them, wavering
				at = a.subtract(p.dir.scale(1.2)).add(perp.scale(0.9 * Math.sin(el * 0.04))).add(0, h * 0.9 + 0.15 * Math.sin(el * 0.11), 0);
				f = (el / 6) % 2 == 0 ? "ghost_0" : "ghost_1";
			}
			default -> {                                                      // the crown: over their head
				double rise = Math.min(1, el / 15.0);
				at = a.add(0, h + 0.1 + 0.3 * rise + 0.04 * Math.sin(el * 0.15), 0);
				f = (el / 10) % 2 == 0 ? "crown_0" : "crown_1";
			}
		}
		if (el < 8) at = p.from.add(at.subtract(p.from).scale(el / 8.0));     // (drawn out of the Gem, then off on its way)
		p.e.snapTo(at, 0, 0);
		if (!f.equals(p.cur)) { p.cur = f; frame(p, f); }
		if (el % 12 == 0) Life.at(p.e, "particle minecraft:end_rod ~ ~ ~ 0.1 0.1 0.1 0.005 1");
	}

	static Vec3 pos(Prop p, double u) {
		Vec3 l = p.from.add(p.to.add(0, 0.6, 0).subtract(p.from).scale(u));
		return l.add(0, 2.6 * 4 * u * (1 - u), 0);
	}

	/** every few seconds: a prop whose scene is over (or one left from before a restart) goes */
	static void sweep(MinecraftServer s) {
		ALL.removeIf(p -> p.done);
		if (Life.now % 100 != 0) return;
		java.util.Set<Display.ItemDisplay> live = new java.util.HashSet<>();
		for (Prop p : ALL) if (p.e != null) live.add(p.e);
		for (var p : s.getPlayerList().getPlayers())
			if (p.level() instanceof ServerLevel level)
				for (Display.ItemDisplay d : level.getEntitiesOfClass(Display.ItemDisplay.class, p.getBoundingBox().inflate(48), x -> x.entityTags().contains("bm.lifeprop")))
					if (!live.contains(d)) d.discard();
	}
}
