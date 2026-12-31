package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * [skirts] A SKIRT SITS DOWN TOO. The owner: "Ensure characters with longer skirts/gowns have their clothes adjust accordingly as they sit. Ava and Celi look a bit weird due to that." A skirt's drawn on the body, stiff as a bell: it went
 * through the floor, and tipped up behind when they leaned. While one of them's sitting (a move of the mod's: SitPose; or told to sit, where the pack poses it) its body wears a model with no skirt, and the skirt is three
 * things of its own (seat_art.py): a pool of it on the ground round them, and what's over each leg, turning as the leg does. They're only in the world while it sits, and what's left by a crash is put right (right).
 * (Ava told to sit is as she was: the pack has her gown pool already.)
 */
public final class Seat {
	private Seat() {}

	private static final class Sit { Display.ItemDisplay body; String model = ""; final String[] models = { "", "", "" }; final Props.Prop[] cloth = new Props.Prop[3]; String hid = ""; int since, lastDown; float lastYaw; double groundDy; Props.Prop laid; }
	private static final Map<TamableAnimal, Sit> SAT = new IdentityHashMap<>();
	private static final String[] CLOTH = { "pool_", "lapr_", "lapl_" };

	static void stopping() { for (var e : Map.copyOf(SAT).entrySet()) up(e.getKey(), e.getValue()); SAT.clear(); }

	// ------------------------------------------------------------------------------------------------ moves (Life.gesture)
	/** the move that's to be sent instead of g (null: none, now): sitting down's SitPose's way of it, with the skirt seen to - and not till it's got where it's going */
	static String gesture(Entity host, String g, int ticks) {
		if (g.equals("stop") && Barefoot.posed(host)) return null;   // [feet]
		if (SitPose.is(g) || g.equals("stop") || g.startsWith("hide:") || g.startsWith("show:")) return g;
		if (Barefoot.posed(host)) return null;   // [feet]
		if (!g.equals("sit") && !g.equals("nap") || !(host instanceof TamableAnimal f) || !(Roster.of(f) instanceof Roster.F r) || SitPose.of(r.key, false) == null || Life.hovering(f)) return g;
		Display.ItemDisplay leg = part(f, "legr");
		boolean can = leg != null;
		can |= r.key.equals("keeper") && Barefoot.off(f);   // [feet]
		if (!can) return g;
		Life.S st = Life.state(f);
		if (st != null && st.moveTo != null) { st.later = g; st.laterFor = ticks; return null; }
		return SitPose.name(g, SitPose.rig(r.key, leg == null ? "" : plain(leg)));
	}
	private static final Set<String> SIT_STILL = Set.of("nod", "shake", "tilt", "wave", "flinch", "point", "shrug", "yawn", "scratch", "lookup", "headdown", "clap", "wiggle", "lean", "scribble", "sniff", "shiver");
	/** sitting down with its legs out, it stays so: a nod or a wave isn't worth getting up for (4.1e: never keep seated skirt during jump/spin gestures like hop/cheer!) */
	static boolean keeps(Entity host, String g) {
		if (!(host instanceof TamableAnimal f) || !(Life.STATES.get(f) instanceof Life.S st) || st.sat.isEmpty() || Life.now >= st.satEnds - SitPose.UP || st.moveTo != null) return false;
		return SIT_STILL.contains(g);
	}
	/** (it's on its way) */
	static void sent(Life.S st, String g, int ticks) {
		if (st == null) return;
		if (SitPose.is(g)) {
			Display.ItemDisplay b = part(st.f, "body");
			float by = b != null ? b.getYRot() : st.f.getYRot();
			if (st.f instanceof TamableAnimal ta && Barefoot.facing(ta) instanceof Float fy) by = fy;
			st.satYaw = by; st.sat = g; st.satAt = Life.now; st.satEnds = Life.now + ticks;
		}
		else if (g.equals("stop")) st.satEnds = Math.min(st.satEnds, Life.now + SitPose.UP);
		else if (!g.startsWith("hide:") && !g.startsWith("show:")) st.sat = "";
	}
	/** a part out of sight, or back (the skirt's own bell, a spear) */
	static void show(Entity host, String part, boolean on) {
		var t = new net.minecraft.nbt.CompoundTag();
		t.putString("screen", "lifeg"); t.putInt("a", host.getId()); t.putString("g", (on ? "show:" : "hide:") + part); t.putInt("t", on ? 0 : 24000); t.putInt("o", -1);
		for (var p : ((ServerLevel) host.level()).players())
			if (p.distanceTo(host) < Life.NEAR && net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, net.blackmarket.companion.net.BmPayload.ToClient.TYPE))
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new net.blackmarket.companion.net.BmPayload.ToClient(t));
	}

	// ------------------------------------------------------------------------------------------------ a part's other models
	private static final Set<String> OTHER = Set.of("waist", "unshod", "polish", "sandal", "flip", "slipper", "lace", "loafer", "rain", "snow", "trek", "sock", "stripe", "fuzzy", "long", "holey", "stirrup", "casual", "casualw", "relax", "relaxw", "pj");   // [feet]
	private static final Map<String, Boolean> HAS = new HashMap<>();
	/** (they're in the pack in this very jar, or they're not) */
	public static boolean has(String model) { return HAS.computeIfAbsent(model, m -> Seat.class.getResource("/resourcepacks/blackmarket/assets/bm/items/" + m + ".json") != null); }

	/** the part's own model, whatever it's changed for just now */
	static String plain(Display.ItemDisplay d) {
		Identifier id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
		if (id == null || !id.getNamespace().equals("bm")) return "";
		String p = id.getPath();
		if (p.startsWith("msock_black_") || p.startsWith("msock_white_")) return p.substring(12);
		if (p.startsWith("msock_gray_")) return p.substring(11);
		if (p.startsWith("fit_") || p.startsWith("pj_")) {                                     // (4.4b: Outfits; 4.4e: and which of its own it was)
			String was = UNDER.get(d), q = p.startsWith("fit_") ? p.substring(7) : p.substring(3);
			if (was != null && was.startsWith(q + "_")) return was;
			if (p.startsWith("fit_")) p = q;
		}
		if (p.startsWith("bare_cec2_arm")) return p.substring(5);
		int u = p.indexOf('_');
		return u > 0 && OTHER.contains(p.substring(0, u)) ? p.substring(u + 1) : p;
	}
	static boolean changed(Display.ItemDisplay d) { Identifier id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); return id != null && !plain(d).isEmpty() && !plain(d).equals(id.getPath()); }

	/** the same thing (its form, its colors) in another model */
	static ItemStack as(Display.ItemDisplay d, String model) {
		ItemStack it = ((ItemDisplayAccess) d).bm$item().copy();
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", model));
		return it;
	}
	/** 4.4e: what a part had on under its outfit or its pajamas, whole (em_body_o1_m1, not just em_body): a color or a costume was lost as they came off */
	private static final java.util.Map<Display, String> UNDER = new java.util.WeakHashMap<>();
	static void over(Display.ItemDisplay d, String to) {
		String p = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL).getPath(); if (!p.startsWith("fit_") && !p.startsWith("pj_")) UNDER.put(d, p);
		((ItemDisplayAccess) d).bm$set(as(d, to));
	}
	static void back(Display.ItemDisplay d, String plain) { String u = UNDER.remove(d); ((ItemDisplayAccess) d).bm$set(as(d, u != null && u.startsWith(plain + "_") ? u : plain)); }
	/** (Footwear, Barefoot) what's on a foot, and its polish and all: if it's the outfit's own of that very sort already, it stays so, and only the rest is looked at */
	static void put(Display.ItemDisplay d, ItemStack it) {
		var a = (ItemDisplayAccess) d; Identifier now = a.bm$item().get(DataComponents.ITEM_MODEL), want = it.get(DataComponents.ITEM_MODEL);
		if (now != null && want != null && now.getPath().startsWith("fit_") && want.getPath().contains("_leg") && (now.getPath().substring(7).equals(want.getPath()) || want.getPath().startsWith(now.getPath().substring(7) + "_"))) it.set(DataComponents.ITEM_MODEL, now);
		if (!ItemStack.isSameItemSameComponents(a.bm$item(), it)) a.bm$set(it);
	}
	static void wear(Display.ItemDisplay d, String model) {
		model = Footwear.map(d, model);   // [feet]
		model = HomeWear.map(d, model);
		Identifier id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
		// (5.9: the same shoe, in the outfit's own colors: it's right as it is. It was put back to the plain one every tick, for Outfits to change again)
		if (id != null && id.getPath().startsWith("fit_") && model.contains("_leg") && (id.getPath().substring(7).equals(model) || model.startsWith(id.getPath().substring(7) + "_"))) return;
		if (id == null || !id.getPath().equals(model)) ((ItemDisplayAccess) d).bm$set(as(d, model));
	}
	static Display.ItemDisplay part(TamableAnimal f, String role) {
		var b = Bodies.of(f); Roster.F r = Roster.of(f);
		if (b != null && r != null) for (Display d : b.parts) if (d instanceof Display.ItemDisplay i && !d.isRemoved() && role.equals(Roster.role(r, d))) return i;
		return null;
	}

	// ------------------------------------------------------------------------------------------------ each tick, once every part's in its place (body/Glue)
	public static void place(ServerLevel level) {
		int now = Life.now;
		for (var e : List.copyOf(SAT.entrySet())) if (e.getKey().isRemoved() || !e.getKey().isAlive()) { SAT.remove(e.getKey()); up(e.getKey(), e.getValue()); }
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal f = st.f;
			if (f.level() != level || f.isRemoved()) continue;
			if (GOWNS.contains(st.r.key)) fold(f);
			if (st.r.key.equals("emma")) wings(f);
			if (SitPose.of(st.r.key, false) == null) continue;
			Sit s = SAT.get(f);
			// 4.1e Option A: Emma keeps her unified dress model on her torso at all times (zero detached floor-skirt glitches on jumps/sits/stand-ups!)
			if (st.r.key.equals("emma")) { if (s != null) { SAT.remove(f); up(f, s); } continue; }
			if (st.lying != 0) { if (s != null) { SAT.remove(f); up(f, s); } continue; }
			boolean pack = false;                                                                  // (4.4: told to sit, Queen Pearl keeps her dress whole, as Emma and Celi do: her knees came through the pieces it was taken apart into)
			// 4.1x: Celi keeps her unified dress on right-click (pack) sits to eliminate detached floating skirt/waist gaps during sit & stand-up transitions,
			//       and stows/lays her spear while seated so it never pitches diagonally into the floor with her leaning body.
			if (st.r.key.equals("celi") && st.sat.isEmpty() && (f.isInSittingPose() || st.act.equals("seat") && st.stage >= 1) && st.lying == 0 && !Life.hovering(f)) {
				if (s == null) { s = new Sit(); s.since = now; s.lastYaw = f.yBodyRot; SAT.put(f, s); }
				if (!"spear".equals(s.hid)) {
					if (!s.hid.isEmpty()) show(f, s.hid, true);
					show(f, "spear", false);
					lay(level, f, s, f.yBodyRot);
					s.hid = "spear";
				}
				continue;
			}
			SitPose.Pose p = st.sat.isEmpty() || now >= st.satEnds || pack ? null : SitPose.read(st.sat, st.r.key, now - st.satAt, (level.getGameTime() % 100000L));
			// (how far down it is: as far as the body's got, for whoever's watching. The skirt used to be on the floor while the rest of her was still on the way)
			float w = p == null ? 0 : SitPose.ease(st.sat, now - st.satAt, st.satEnds - now);
			if (pack) { if (s == null) { s = new Sit(); s.since = now; s.lastYaw = st.satYaw; SAT.put(f, s); } w = Math.min(1, (now - s.since) / 15f); }
			boolean down0 = !pack && p != null && p.fold * w >= (s != null ? 0.15f : 0.30f);             // (hysteresis so bends during shoe removal never flap the skirt off and back on)
			boolean walking = st.moveTo != null && st.lying == 0;
			boolean standingPose = p != null && p.fold < 0.05f && !Footwear.isChaining(f);
			if (down0 || pack) { if (s != null) s.lastDown = now; }
			if (!pack && (walking || standingPose || p == null || !down0 && (s != null || now - st.satAt > 40))) {
				// Only bridge seated skirt entities during genuine seated chains (never on normal stand-up or sleep!)
				if (s != null && !walking && !standingPose && (Footwear.isChaining(f) || Barefoot.posed(f) && p == null && now - s.lastDown <= 16)) {
					if (s.body != null && !s.body.isRemoved()) {
						String bm = plain(s.body);
						if (!bm.isEmpty() && has("waist_" + bm)) wear(s.body, "waist_" + bm);
					}
					continue;
				}
				if (s != null) { SAT.remove(f); up(f, s); }
				continue;
			}
			if (!pack && !down0 && s == null) continue;   // (don't spawn skirt props at size=0 before she has actually folded down)
			Display.ItemDisplay body = s != null && s.body != null && !s.body.isRemoved() ? s.body : part(f, "body");
			if (body == null) continue;
			if (pack && st.r.key.equals("emma") && !f.isPassenger()) ground(level, f, body, s, w);
			String m = plain(body);
			if (m.isEmpty() || !has("waist_" + m) || Pajamas.on(f) || Outfits.on(f)) { if (s != null && s.body != null) { SAT.remove(f); up(f, s); } continue; }     // (trousers)
			if (s == null) { s = new Sit(); s.since = now; s.lastYaw = p != null ? st.satYaw : body.getYRot(); SAT.put(f, s); }
			s.body = body;
			if (pack && w < 0.3f) continue;
			// Delay the body -> waist_ swap by 1 tick after spawning pool_/lapr_/lapl_ so the client links the skirt parts before the standing skirt hides!
			if ((pack || down0) && now > s.since) wear(body, "waist_" + m);
			Display.ItemDisplay[] legs = { part(f, "legr"), part(f, "legl") };
			if (p == null && (legs[0] == null || legs[1] == null)) continue;
			SitPose.Rig r = SitPose.rig(st.r.key, legs[0] == null ? "" : plain(legs[0]));
			// Lock seated skirt yaw to st.satYaw during SitPose/ShoePose (and keep lastYaw stable) so the skirt never twists mid-animation or right before vanishing!
			float yaw = p != null ? st.satYaw : body.getYRot(), down = SitPose.down(r);
			s.lastYaw = yaw;
			for (int i = 0; i < 3; i++) {
				Vec3 at; Quaternionf q = new Quaternionf(); float size = r.k() * 16;
				if (p != null) {                                                                        // (where it hangs, standing: whoever's watching bends it with the legs it's over, in the same frame. Moved from here, it was never quite where they were)
					at = i == 0 ? f.position().add(0, down, 0) : f.position().add(turned(new Vector3f((i == 1 ? -1 : 1) * r.hipX() * r.k(), r.hipY() * r.k(), 0), yaw));
					if (!down0 && (s.model.isEmpty() || p.fold < 0.05f)) size = 0;                                          // (never puff full seated skirt onto standing legs)
				} else {                                                                                // (as the pack has it: over its legs, wherever it's put them)
					Display.ItemDisplay by = i == 0 ? body : legs[i - 1];
					Transformation t = DisplayAccess.bm$transformation(by.getEntityData());
					at = by.position().add(turned(new Vector3f(t.translation()).mul(w), by.getYRot()));
					if (i == 0) at = at.add(0, down - r.waist() * r.k(), 0); else q.slerp(new Quaternionf(t.leftRotation()), w);
				}
				Props.Prop c = s.cloth[i];
				String mapped = Footwear.map(body, CLOTH[i] + m);   // [feet] (keep Ava's casual dress skirt matched to casualw_av_body!)
				if (c == null || c.done || c.e == null || c.e.isRemoved()) {
					c = s.cloth[i] = prop(level, at, yaw, as(body, mapped));
					if (c == null) continue;
					c.e.addTag(st.r.pre + CLOTH[i].replace("_", ""));                                    // (one of its own parts, for now)
					net.blackmarket.companion.body.Bodies.soon();
					s.models[i] = mapped;
					turn(c.e, q, size, 0);
				} else {
					// 4.1u: Compare each piece against its OWN last-sent model (s.models[i]) — comparing lapr_/lapl_ against s.model (pool_) spammed ItemStack resets 20×/sec!
					if (!mapped.equals(s.models[i])) { c.e.getSlot(0).set(as(body, mapped)); s.models[i] = mapped; }
					c.e.snapTo(at, yaw, 0);
					turn(c.e, q, size, p != null ? 0 : 2);
				}
			}
			s.model = Footwear.map(body, CLOTH[0] + m);
			String away = st.r.key.equals("ava") || st.r.key.equals("keeper") ? "skirt" : st.r.key.equals("celi") && (p != null || f.isInSittingPose()) ? "spear" : "";      // (the bell of Ava's gown, and the Keeper's; Celi's spear, put down for a minute: it's the body's, and it would swing about with her)
			if (!away.equals(s.hid)) {
				if (!s.hid.isEmpty()) show(f, s.hid, true);
				if (!away.isEmpty()) show(f, away, false);
				if (away.equals("spear")) lay(level, f, s, yaw); else if (s.laid != null) { s.laid.discard(); s.laid = null; }
				s.hid = away;
			}
		}
		if (now % 20 == 11) right();
	}

	/** 4.4, the owner: "Emma, if sent home in wraithfire form, won't rest her wings in her room ... having them spread out looks bad". On her feet at home they're swept back behind her, the outer half carried by the inner one, whatever the
	 *  pack's posing: its shape's turned as it's written, before it's sent. {the shape it was left with}: so that it's never turned twice */
	private static final Map<Display.ItemDisplay, Transformation> SWEPT = new java.util.WeakHashMap<>();
	private static void wings(TamableAnimal f) {
		if (!f.entityTags().contains(Rooms.PET) || Life.hovering(f)) return;
		for (int k = 0; k < 2; k++) {
			Display.ItemDisplay in = part(f, k == 0 ? "wingr" : "wingl"), out = part(f, k == 0 ? "wingro" : "winglo");
			if (in == null) continue;
			Transformation a = DisplayAccess.bm$transformation(in.getEntityData()), b = out == null ? null : DisplayAccess.bm$transformation(out.getEntityData());
			boolean done = SWEPT.get(in) instanceof Transformation t && net.blackmarket.companion.body.Rig.same(t, a), did = b == null || SWEPT.get(out) instanceof Transformation t2 && net.blackmarket.companion.body.Rig.same(t2, b);
			if (done && did) continue;
			float g = (float) Math.toRadians(k == 0 ? -66 : 66); Quaternionf q = new Quaternionf().rotateY(g);
			if (!done) turnedBy(in, a, q, null);
			if (!did) turnedBy(out, b, q, new Vector3f(a.translation()));
		}
	}
	private static void turnedBy(Display.ItemDisplay d, Transformation t, Quaternionf q, Vector3f joint) {
		Vector3f at = new Vector3f(t.translation()); if (joint != null) q.transform(at.sub(joint)).add(joint);
		Transformation n = new Transformation(at, new Quaternionf(q).mul(new Quaternionf(t.leftRotation())), new Vector3f(t.scale()), new Quaternionf(t.rightRotation()));
		((DisplayAccess) d).bm$setTransformation(n); SWEPT.put(d, n);
	}
	private static final Set<String> GOWNS = Set.of("ava", "keeper", "lightbringer");
	/** 4.4, the owner: "All followers with separate sitting models (due to skirts) experience glitching and clipping on the new model pieces": as they sat, the gown shrank up into the waist while the skirt that lies round them
	 *  grew out of the floor, and there was nothing between the two. It folds down flat now, and is still there, under them, the whole time. (Its shape only, before it's sent: the pack says when) */
	private static void fold(TamableAnimal f) {
		Display.ItemDisplay skirt = part(f, "skirt"), pool = part(f, "pool");
		if (skirt == null || pool == null) return;
		Transformation t = DisplayAccess.bm$transformation(skirt.getEntityData()); float k = DisplayAccess.bm$transformation(pool.getEntityData()).scale().x();
		if (k < 0.05f || t.scale().x() > 0.02f) return;
		((DisplayAccess) skirt).bm$setTransformation(new Transformation(new Vector3f(t.translation()), new Quaternionf(t.leftRotation()), new Vector3f(k * 0.98f, k * 0.24f, k * 0.98f), new Quaternionf(t.rightRotation())));
	}

	/** (Emma told to sit: the pack's sit is a stool's height off the floor. All of her comes down by the same, as she does on a cushion) */
	private static void ground(ServerLevel level, TamableAnimal f, Display.ItemDisplay body, Sit s, float w) {
		SitPose.Rig r = SitPose.EMMA;
		float t = DisplayAccess.bm$transformation(body.getEntityData()).translation().y();
		double high = r.waist() * r.k(), want = f.getY() + high + (high - SitPose.down(r) - t - high) * w, dy = want - body.getY();
		if (Math.abs(dy) < 0.004 || Math.abs(dy) > 0.6) return;
		if (s != null) s.groundDy += dy;
		for (Entity d : net.blackmarket.companion.body.OneOfEach.parts(level, f)) if (d instanceof Display && !d.isRemoved() && !d.isPassenger()) d.setPos(d.getX(), d.getY() + dy, d.getZ());
	}

	/** Celi's spear, on the ground at her side, where she can get at it (or simply out of the way, if there's something there or a steep drop) */
	private static void lay(ServerLevel level, TamableAnimal f, Sit s, float yaw) {
		Display.ItemDisplay d = part(f, "spear");
		if (d == null) return;
		int side = 1;
		if (Barefoot.onLeft(f)) side = -1;   // [feet]
		Vec3 at = f.position().add(turned(new Vector3f(side * 0.66f, 0.05f, -0.1f), yaw));
		// Find actual solid ground support beneath the spear (handles sitting on logs, stairs, chairs, benches without hovering in mid-air!)
		double supportY = Double.NaN;
		for (int dy = 0; dy <= 1; dy++) {
			var b = net.minecraft.core.BlockPos.containing(at.x, Math.floor(f.getY() - 0.01) - dy, at.z);
			var c = level.getBlockState(b).getCollisionShape(level, b);
			if (!c.isEmpty()) {
				double top = b.getY() + c.max(net.minecraft.core.Direction.Axis.Y);
				if (top <= f.getY() + 0.15 && top >= f.getY() - 1.25) { supportY = top; break; }
			}
		}
		if (Double.isNaN(supportY)) return; // no surface nearby — keep spear tucked away instead of floating
		// Ensure both ends of the spear also have clearance and won't stick out over open air or into walls
		for (float z : new float[] { -0.1f, 0.6f, 1.1f }) {
			Vec3 pt = f.position().add(turned(new Vector3f(side * 0.66f, 0f, z), yaw));
			var above = net.minecraft.core.BlockPos.containing(pt.x, supportY + 0.12, pt.z);
			var ca = level.getBlockState(above).getCollisionShape(level, above);
			if (!ca.isEmpty() && above.getY() + ca.max(net.minecraft.core.Direction.Axis.Y) > supportY + 0.14) return;
			var below = net.minecraft.core.BlockPos.containing(pt.x, supportY - 0.05, pt.z);
			var cb = level.getBlockState(below).getCollisionShape(level, below);
			if (cb.isEmpty() || Math.abs((below.getY() + cb.max(net.minecraft.core.Direction.Axis.Y)) - supportY) > 0.18) return;
		}
		Vec3 groundAt = new Vec3(at.x, supportY + 0.05, at.z);
		s.laid = prop(level, groundAt, yaw, ((ItemDisplayAccess) d).bm$item().copy());
		if (s.laid != null) turn(s.laid.e, new Quaternionf().rotateY((float) Math.toRadians(side * 4)).rotateX((float) Math.PI / 2), SitPose.CELI.k() * 16, 0);
	}

	private static void up(TamableAnimal f, Sit s) {
		// Lift any ground()-lowered parts right back to standing height so Emma never stands up sunken into a block!
		if (s.groundDy != 0 && !f.isRemoved() && f.level() instanceof ServerLevel lv) {
			double lift = -s.groundDy;
			s.groundDy = 0;
			for (Entity d : net.blackmarket.companion.body.OneOfEach.parts(lv, f)) if (d instanceof Display && !d.isRemoved() && !d.isPassenger()) d.setPos(d.getX(), d.getY() + lift, d.getZ());
		}
		// Restore separate skirt bell & waist model FIRST before discarding seated skirt props so Ava's dress never blinks out!
		if (s.body != null && !s.body.isRemoved()) { String m = plain(s.body); if (!m.isEmpty()) wear(s.body, m); }
		if (!s.hid.isEmpty() && !f.isRemoved()) show(f, s.hid, true);
		for (Props.Prop c : s.cloth) if (c != null) c.discard();
		if (s.laid != null) s.laid.discard();
	}

	/** left with no skirt by a server that went down in the middle: put right */
	private static void right() {
		for (Life.S st : Life.STATES.values()) {
			if (st.f.isRemoved() || SitPose.of(st.r.key, false) == null || SAT.containsKey(st.f)) continue;
			Display.ItemDisplay d = part(st.f, "body");
			if (d != null && changed(d)) wear(d, plain(d));
		}
	}
	/** (Life.lie) Immediately restores the full standing body model and discards seated skirt props before sleeping so the torso never separates. */
	static void restore(TamableAnimal f) {
		if (f == null) return;
		Sit s = SAT.remove(f);
		if (s != null) up(f, s);
		else {
			Display.ItemDisplay body = part(f, "body");
			if (body != null && changed(body)) wear(body, plain(body));
		}
	}
	static boolean sat(TamableAnimal f) { return SAT.containsKey(f); }

	// ------------------------------------------------------------------------------------------------ things set down in the world
	/** from a body's own frame (x to its left, y up, z ahead) into the world's */
	static Vec3 turned(Vector3f v, float yaw) {
		double a = Math.toRadians(yaw), s = Math.sin(a), c = Math.cos(a);
		return new Vec3(c * v.x - s * v.z, v.y, s * v.x + c * v.z);
	}

	static Props.Prop prop(ServerLevel level, Vec3 at, float yaw, ItemStack it) {
		Props.Prop p = new Props.Prop();
		p.from = at;
		p.e = Props.spawn(level, at, "teleport_duration:1,item_display:\"fixed\"");
		if (p.e == null) return null;
		p.e.snapTo(at, yaw, 0);
		p.e.getSlot(0).set(it);
		Props.ALL.add(p);
		return p;
	}

	/** (an entity only tips a quarter turn: a shoe goes further than that, so it's the shape that's turned) */
	static void turn(Display.ItemDisplay d, Quaternionf q, float size, int over) {
		Transformation t = new Transformation(new Vector3f(), new Quaternionf(q), new Vector3f(size), new Quaternionf()), was = DisplayAccess.bm$transformation(d.getEntityData());
		if (new Quaternionf(was.leftRotation()).difference(q, new Quaternionf()).angle() < 0.003f && Math.abs(was.scale().x() - size) < 1e-4f) return;
		DisplayAccess a = (DisplayAccess) d;
		a.bm$setInterpolation(over); a.bm$setInterpolationDelay(0); a.bm$setTransformation(t);
	}
}
