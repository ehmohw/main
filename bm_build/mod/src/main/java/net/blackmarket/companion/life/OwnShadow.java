package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 6.5: YOUR OWN SHADOW. The owner: "They drop shadow essence. Enough of it can spawn your own shadow to join you as a follower - but it doesn't work as the ferro does. These guys hit hard", and "the shadow follower should actually look like a drippy, creepy shadowy version of a follower".
 *   Nine Shadow Essence in your hand, used at night or in the dark: it winds itself onto a spindle (the Shadow Tether). Use that: up it gets, in the shape of the last Dread Shadow you put down, black all through, red-eyed, running to drips, stood in a pool of itself. Use it again: down it goes. Sneak and use: its page (whose shape, of those you've beaten; whether it fights).
 *   It hits hard, and throws lances. In bright light it's thin: slower, and it hits half as hard. If it's put out it's three minutes coming back. It takes nobody's place: it isn't one of your three. Nothing of it's saved but the spindle, and whose shapes it knows (bmcompanion_shadows.json).
 */
public final class OwnShadow {
	private OwnShadow() {}
	private static final String HOST = "bm.zqown";
	private static final class Bit { String model, role; Vector3f t; Quaternionf l, r; Vector3f s; net.minecraft.world.item.ItemDisplayContext d; }
	private static final class Shape { final List<Bit> bits = new java.util.ArrayList<>(); String eyes; int head; Vector3f shR = new Vector3f(.3f, 1.4f, 0), shL = new Vector3f(-.3f, 1.4f, 0); final Map<String, Vector3f> hip = new HashMap<>(); float tall = 1.8f; boolean real; }
	private static Map<String, Shape> SHAPES;
	/** everybody's body, stood still: the Follower Dex's own (mod/dex_data.py) */
	private static Shape shape(String key) {
		if (SHAPES == null) { SHAPES = new HashMap<>(); try (var in = OwnShadow.class.getResourceAsStream("/assets/bmcompanion/dex.json")) {
			var g = new com.google.gson.Gson(); for (var q : g.fromJson(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8), com.google.gson.JsonArray.class)) {
				var o = q.getAsJsonObject(); Shape h = new Shape(); float top = .2f, cx = 0, cz = 0; int n = 0; for (var e : o.getAsJsonArray("p")) { var b = e.getAsJsonObject(); if (!b.has("m") || !b.has("t") || !b.has("l")) continue; Bit k = new Bit(); k.model = b.get("m").getAsString().replace("bm:", ""); int u = k.model.indexOf('_'); k.role = u < 0 ? k.model : k.model.substring(u + 1); k.t = v3(b.getAsJsonArray("t")); k.s = v3(b.getAsJsonArray("s")); k.l = q4(b.getAsJsonArray("l")); k.r = b.has("r") ? q4(b.getAsJsonArray("r")) : new Quaternionf(); k.d = b.has("d") && b.get("d").getAsString().equals("fixed") ? net.minecraft.world.item.ItemDisplayContext.FIXED : net.minecraft.world.item.ItemDisplayContext.NONE; h.bits.add(k); top = Math.max(top, k.t.y); if (k.role.startsWith("body") || n == 0) { cx = k.t.x; cz = k.t.z; } n++; }
				float f = Math.min(1.62f, 1.62f / top); for (int i = 0; i < h.bits.size(); i++) { Bit k = h.bits.get(i); k.t.sub(cx, 0, cz).mul(f); k.s.mul(f); if (k.role.startsWith("armr")) h.shR = new Vector3f(k.t); if (k.role.startsWith("arml")) h.shL = new Vector3f(k.t); if (k.role.startsWith("leg")) h.hip.put(k.role.substring(3).replaceAll("_.*", ""), new Vector3f(k.t)); if (h.eyes == null && eyesOf(k.model) instanceof String ek) { h.eyes = ek; h.head = i; } } h.tall = top * f + .35f; if (!h.bits.isEmpty() && h.bits.size() < 40) SHAPES.put(o.get("k").getAsString(), h);
			} } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the shadows' shapes", e); } }
		Shape h = SHAPES.get(key); return h != null ? h : SHAPES.get("emma");
	}
	/** the part whose eyes these'd be (shadow_art's dsh_eyes_*), or null */
	static String eyesOf(String m) { return stem("dsh_eyes_", m); }
	private static final Map<String, String> STEM = new HashMap<>();
	static String stem(String pre, String m) { String q = STEM.computeIfAbsent(pre + m, k -> { for (String t : new String[] { m, m.replaceFirst("^(fit|fitl)_[a-z0-9]+_", "").replaceFirst("^(relax|suit|casual|waist|pj)_", "") }) for (String w = t; w.length() > 2; w = w.substring(0, w.lastIndexOf('_'))) { if (Seat.has(pre + w)) return w; if (w.lastIndexOf('_') < 2) break; } return ""; }); return q.isEmpty() ? null : q; }
	/** how big it stands: the wicked ones and the great ones loom (the owner: "make some shadow followers really scary/menacing (like the villain ones and large ones - apophiss, omega, vexis..)") */
	private static final Map<String, Float> LOOM = Map.ofEntries(Map.entry("apo", 1.9f), Map.entry("omega", 1.8f), Map.entry("vexis", 1.6f), Map.entry("kw", 1.65f), Map.entry("sovereign", 1.7f), Map.entry("bloo", 1.6f), Map.entry("rex", 1.7f), Map.entry("talus", 1.7f), Map.entry("trivyrn", 1.6f), Map.entry("axiom", 1.4f), Map.entry("lightbringer", 1.45f), Map.entry("demo", 1.35f), Map.entry("ratking", 1.35f), Map.entry("count", 1.25f), Map.entry("stalker", 1.25f), Map.entry("tul", 1.2f), Map.entry("bones", 1.4f), Map.entry("worldsend", 1.35f), Map.entry("maw", 1.35f), Map.entry("brasswork", 1.3f), Map.entry("bloop", 1.2f), Map.entry("chubby", 1.15f), Map.entry("kitsy", 1.15f));
	/** a form, as it was seen: "emma:eth", "axiom:mega", "axiom:wf" (the owner: "shadow followers can copy ethereal/wraithfire forms. they can also copy mega axiom... they don't play!") */
	private static final class Cut { String m, d; float[] t, l, r, s; }
	private static String form(ServerPlayer p, Life.S st) { return st.r.key.equals("axiom") ? Grip.mega(st.f) ? "mega" : Grip.fire(st.f) ? "wf" : "" : Forms.of(p, st); }
	/** (every five seconds) whatever form one of yours is in, stood still: your shadow's looking */
	private static void study(ServerPlayer p) {
		for (Life.S st : Life.crew(p)) {
			String f = form(p, st), k = st.r.key + ":" + f; if (f.isEmpty() || of(p).forms.containsKey(k) || st.moveTo != null || !st.sat.isEmpty() || st.lying != 0 || Life.now < st.gestureEnds || st.f.isInSittingPose() || st.f.getDeltaMovement().horizontalDistanceSqr() > .001 || !(net.blackmarket.companion.body.Bodies.of(st.f) instanceof net.blackmarket.companion.body.Bodies.Body b)) continue;
			List<Cut> l = new java.util.ArrayList<>(); Quaternionf back = new Quaternionf().rotationY(st.f.yBodyRot * (float) Math.PI / 180); for (Display d : b.parts) if (d instanceof Display.ItemDisplay i && !d.isRemoved() && i.getItemStack().get(DataComponents.ITEM_MODEL) instanceof Identifier id) {
				Transformation x = DisplayAccess.bm$transformation(d.getEntityData()); if (x.scale().x() < .05f) continue; Quaternionf own = new Quaternionf().rotationY(-d.getYRot() * (float) Math.PI / 180); Vec3 q = d.position().subtract(st.f.position()); Vector3f t = own.transform(new Vector3f(x.translation())).add((float) q.x, (float) q.y, (float) q.z); back.transform(t); Quaternionf a = new Quaternionf(back).mul(own).mul(new Quaternionf(x.leftRotation())); Quaternionf z = new Quaternionf(x.rightRotation());
				Cut c = new Cut(); c.m = id.getPath(); c.d = i.getItemTransform().name(); c.t = new float[] { t.x, t.y, t.z }; c.l = new float[] { a.x, a.y, a.z, a.w }; c.r = new float[] { z.x, z.y, z.z, z.w }; c.s = new float[] { x.scale().x(), x.scale().y(), x.scale().z() }; l.add(c); }
			if (l.size() < 4 || l.size() > 45) continue; of(p).forms.put(k, l); save(); if (has(p)) p.sendSystemMessage(Component.literal("The Shadow has seen " + label(k) + ". It could stand like that.").withColor(0xE04060).withStyle(q -> q.withItalic(true)));
		}
	}
	private static boolean has(ServerPlayer p) { if (packed(p)) return true; for (int i = 0; i < p.getInventory().getContainerSize(); i++) if ("shadow_tether".equals(ChaosGem.bmId(p.getInventory().getItem(i)))) return true; return false; }
	static String label(String k) { int c = k.indexOf(':'); String w = c < 0 ? k : k.substring(0, c), n = Roster.get(w) != null ? Roster.get(w).name : net.blackmarket.companion.body.Crew.named(w) instanceof net.blackmarket.companion.body.Crew.Info i ? i.name() : w.equals("chaos") ? "The Gem of Chaos" : w; return c < 0 ? n : k.endsWith(":mega") ? "Mega " + n : k.endsWith(":eth") ? "Ethereal " + n : "Wraithfire " + n; }
	private static Shape shape(ServerPlayer p, String key) {
		List<Cut> l = of(p).forms.get(key); if (l == null) { int c = key.indexOf(':'); return shape(c < 0 ? key : key.substring(0, c)); }
		Shape h = new Shape(); float top = .2f; for (Cut c : l) { Bit k = new Bit(); k.model = c.m; String m = c.m.replaceFirst("^(fit|fitl)_[a-z0-9]+_", "").replaceFirst("^(relax|suit|casual|waist|pj)_", ""); int u = m.indexOf('_'); k.role = u < 0 ? m : m.substring(u + 1); k.t = new Vector3f(c.t[0], c.t[1], c.t[2]); k.l = new Quaternionf(c.l[0], c.l[1], c.l[2], c.l[3]); k.r = new Quaternionf(c.r[0], c.r[1], c.r[2], c.r[3]); k.s = new Vector3f(c.s[0], c.s[1], c.s[2]); try { k.d = net.minecraft.world.item.ItemDisplayContext.valueOf(c.d); } catch (Exception e) { k.d = net.minecraft.world.item.ItemDisplayContext.NONE; }
			h.bits.add(k); top = Math.max(top, k.t.y); if (k.role.startsWith("armr")) h.shR = new Vector3f(k.t); if (k.role.startsWith("arml")) h.shL = new Vector3f(k.t); if (k.role.startsWith("leg")) h.hip.put(k.role.substring(3).replaceAll("_.*", ""), new Vector3f(k.t)); if (h.eyes == null && eyesOf(k.model) instanceof String e) { h.eyes = e; h.head = h.bits.size() - 1; } }
		h.tall = top + .35f; h.real = true; return h;
	}
	/** who it could be: anybody you've ever had with you ("They can choose from any follower you've recruited"), including all Java-native Legendaries/Mythicals once unlocked, and any form it's seen */
	static List<String> could(ServerPlayer p) {
		if (shape("emma") == null) return List.of();
		var l = new java.util.LinkedHashSet<String>();
		for (var i : net.blackmarket.companion.body.Crew.everyone()) {
			if (!i.key().equals(KEY) && SHAPES.containsKey(i.key()) && (of(p).shapes.contains(i.key()) || Bonds.peek(p.getUUID(), i.key()) instanceof Bonds.Memo m && (m.pts > 0 || m.met >= 0))) l.add(i.key());
		}
		// 8.3i: Guarantee all Java-native followers are mimickable the moment the player has unlocked them!
		if (WorldEnd.owns(p) && SHAPES.containsKey(WorldEnd.KEY)) l.add(WorldEnd.KEY);
		if (CeruleanMaw.owns(p) && SHAPES.containsKey(CeruleanMaw.KEY)) l.add(CeruleanMaw.KEY);
		if (StarMage.owns(p) && SHAPES.containsKey(StarMage.KEY)) l.add(StarMage.KEY);
		if (Pipshark.owns(p) && SHAPES.containsKey(Pipshark.KEY)) l.add(Pipshark.KEY);
		if (Chubby.owns(p) && SHAPES.containsKey(Chubby.KEY)) l.add(Chubby.KEY);
		if (GentleCreeper.owns(p) && SHAPES.containsKey(GentleCreeper.KEY)) l.add(GentleCreeper.KEY);
		for (var sp : MythicPack.ALL) if (MythicPack.owns(p, sp.key()) && SHAPES.containsKey(sp.key())) l.add(sp.key());
		if (ChaosGem.onWheel(p) && SHAPES.containsKey("chaos")) l.add("chaos");
		if (OwnElite.owns(p) && SHAPES.containsKey(OwnElite.KEY)) l.add(OwnElite.KEY);
		l.addAll(of(p).shapes);
		l.addAll(of(p).forms.keySet());
		return List.copyOf(l);
	}
	/** 8.3i: Returns unlocked Ethereal/Wraithfire/Mega forms (both captured snapshots and unlocked progression forms) for wild Dread Shadow selection. */
	static List<String> unlockedSpecialForms(ServerPlayer p) {
		var out = new java.util.LinkedHashSet<String>(of(p).forms.keySet());
		if (p.entityTags().contains("bm.wfh")) {
			if (Bonds.peek(p.getUUID(), "emma") instanceof Bonds.Memo m && (m.pts > 0 || m.met >= 0)) out.add("emma:wf");
			if (Bonds.peek(p.getUUID(), "axiom") instanceof Bonds.Memo m && (m.pts > 0 || m.met >= 0)) out.add("axiom:wf");
		}
		for (Life.S st : Life.crew(p)) {
			String f = form(p, st);
			if (!f.isEmpty()) out.add(st.r.key + ":" + f);
		}
		return List.copyOf(out);
	}
	private static Vector3f v3(com.google.gson.JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }
	private static Quaternionf q4(com.google.gson.JsonArray a) { return new Quaternionf(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()); }

	/** what runs off a shadow, and what it stands in (the enemy's too: life/Shadows) */
	static final class Drips {
		float girth = 1;                                                                        // (7.6: how far out from its middle there's anything of it to drip)
		boolean pure;                                                                          // (7.5)
		private final List<Display.ItemDisplay> d = new java.util.ArrayList<>(); private Display.ItemDisplay pool; private final int seed = Rooms.rnd(1000); private float wide = .2f;
		void each(ServerLevel lv, Vec3 at, float yaw, double tall, boolean going) {
			if (pool == null || pool.isRemoved()) { pool = Shadows.show(lv, at.add(0, .03, 0), pure ? "dsp__pool" : "dsh_pool", .2f, seed % 360); ((DisplayAccess) pool).bm$setInterpolation(6); d.clear(); for (int i = 0; i < OFF.length; i++) d.add(Shadows.show(lv, at, pure ? "dsp__drip" : "dsh_drip", .01f, 0)); }
			wide += ((going ? .55f : .95f) * (float) Math.max(.6, tall / 1.9) - wide) * .08f; pool.setPos(at.x, at.y + .03, at.z); if (Life.now % 5 == 0) Shadows.turn(pool, wide * (1 + .06f * (float) Math.sin(Life.now * .11)), new Quaternionf().rotateY(Life.now * .012f)); double r = Math.toRadians(yaw), c = Math.cos(r), s = Math.sin(r);
			for (int i = 0; i < d.size(); i++) { Display.ItemDisplay q = d.get(i); if (q.isRemoved()) continue; double[] o = OFF[i]; double x = o[0] * tall * .5 * girth, z = o[2] * tall * .5 * girth, y = o[1] * tall; float t = ((Life.now + seed + i * 37) % (46 + i * 9)) / (46f + i * 9), len = t < .82f ? .15f + t * 1.15f : Math.max(.05f, 1.1f - (t - .82f) * 6), k = (.42f + (i % 3) * .1f) * (float) Math.max(.7, tall / 1.9);
				q.setPos(at.x + c * x - s * z, at.y + y, at.z + s * x + c * z); if (Life.now % 2 == 0) { DisplayAccess a = (DisplayAccess) q; a.bm$setTransformation(new Transformation(new Vector3f(0, -.02f, 0), new Quaternionf(), new Vector3f(k * (1.1f - len * .3f), k * len * 1.5f, k * (1.1f - len * .3f)), new Quaternionf())); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0); }
				if (t >= .82f && t < .84f) lv.sendParticles(pure ? new DustParticleOptions(0xFFF6E2, .7f) : ParticleTypes.SQUID_INK, q.getX(), q.getY() - k * .6, q.getZ(), 1, .03, .02, .03, .01); }
			if (going && Life.now % 9 == 0) { Display.ItemDisplay left = Shadows.show(lv, at.add(0, .02, 0), pure ? "dsp__pool" : "dsh_pool", .3f, Rooms.rnd(360)); for (int i = 1; i <= 12; i++) { int q = i; Duo.later(i * 3, () -> { if (q == 12) left.discard(); else Shadows.size(left, .3f * (1 - q / 12f)); }); } }                  // (it leaves some of itself behind, and that goes)
		}
		void gone() { for (Display q : d) q.discard(); if (pool != null) pool.discard(); d.clear(); pool = null; }
		private static final double[][] OFF = { { .34, .5, 0 }, { -.34, .46, .02 }, { .14, .36, .16 }, { -.16, .33, -.14 }, { .04, .7, -.2 }, { -.12, .84, .14 }, { .2, .6, .16 }, { .42, .3, .1 }, { -.4, .26, -.06 }, { .1, .8, .17 }, { -.24, .58, .15 }, { .02, .27, .2 } };
	}
	/** a shape, stood up and walked about: yours, and any Dread Shadow that's come as somebody who isn't here */
	static final class Puppet {
		Display.ItemDisplay[] d; Display.ItemDisplay eyes, halo; Shape h; final Drips drip = new Drips(); final Belly belly = new Belly(); float phase, amp, swing, sit, big = 1, loom = 1; boolean down; int born = -1, left = -1;                       // (purified: when it came, and when it went)
	 Vec3 was; int body = -1; String key;
		final boolean pure;
		Puppet(ServerLevel lv, ServerPlayer p, String key, Vec3 at) { this(lv, p, key, at, false); }
		/** pure: the Shadow, purified (dsp_: shadow_art.pure) */
		Puppet(ServerLevel lv, ServerPlayer p, String key, Vec3 at, boolean pure) {
			this.pure = pure; drip.pure = pure; if (key.equals("capshun") || key.equals("kettle")) drip.girth = .16f;
			this.key = key; h = shape(p, key); was = at; int c = key.indexOf(':'); loom = h.real ? 1.05f : LOOM.getOrDefault(c < 0 ? key : key.substring(0, c), 1f); big = .3f; d = new Display.ItemDisplay[h.bits.size()];
			for (int i = 0; i < d.length; i++) {
				Bit b = h.bits.get(i);
				String tw = Shadows.twin(b.model);
				if (pure && !tw.isEmpty()) tw = tw.replaceFirst("^dsk_", "dsp_");
				// 8.3i: If a newly added follower has no prebaked dsk_* dark twin, fall back to its own model at pitch-black Brightness(0,0) (or luminous when purified)!
				String useModel = tw.isEmpty() ? b.model : tw;
				d[i] = Shadows.show(lv, at, useModel, 1, 0);
				d[i].setItemTransform(b.d);
				((DisplayAccess) d[i]).bm$setBrightness(pure ? new net.minecraft.util.Brightness(13, 15) : new net.minecraft.util.Brightness(0, 0));
				if (body < 0 && Belly.of(b.model) != null) body = i;
			}
			if (pure) { halo = Shadows.show(lv, at, "dsp__halo", .01f, 0); ((DisplayAccess) halo).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); }
			if (h.eyes != null) { eyes = Shadows.show(lv, at, (pure ? "dsp_eyes_" : "dsh_eyes_") + h.eyes, 1, 0); eyes.setItemTransform(h.bits.get(h.head).d); }
		}
		void gone() { for (Display q : d) if (q != null) q.discard(); if (eyes != null) eyes.discard(); if (halo != null) halo.discard(); drip.gone(); belly.gone(); }
		boolean toothy() { return body >= 0 && !pure; }
		double tall() { return h.tall * big; }
		/** bodyRot: which way it's turned; look: where its head is, from that; hit: is it striking? */
		void each(ServerLevel lv, Vec3 at, float bodyRot, float look, boolean hit) { each(lv, at, bodyRot, look, hit, false, false); }
		void each(ServerLevel lv, Vec3 at, float bodyRot, float look, boolean hit, boolean sitting, boolean riding) {
			float to = loom; if (Life.now % 5 == 0 || big < to || down) { double room = Headroom0(lv, at, h.tall * loom); to = (float) Math.min(loom, Math.max(.5, room / h.tall)); boolean wait = born >= 0 && Life.now - born < 16; if (down || wait) to = .04f; float sp = pure && born >= 0 ? .035f : .06f; big += Math.clamp(to - big, -.06f, sp); }                    // (it gets up out of the floor; and stoops, where it won't fit)
			sit += ((sitting ? 1f : 0f) - sit) * .25f;
			if (was == null || at.distanceToSqr(was) > 36.0) { was = at; drip.gone(); } // 8.3d: clean reset on teleport / Keep Up!
			double v = sitting ? 0 : at.subtract(was).multiply(1, 0, 1).length(); was = at; boolean moving = !sitting && v > .015; amp += ((moving ? Math.min(1, (float) (v / .2)) : 0) - amp) * .35f; phase += (float) Math.min(.9, v * 3.4 / Math.max(1, big)); if (hit && swing <= 0) swing = 1; swing = Math.max(0, swing - .12f);
			float D = (float) Math.PI / 180, sw = (float) Math.sin(phase) * amp * (1f - sit), arm = swing > 0 ? -(float) Math.sin((1 - swing) * Math.PI) * 2f : 0, slump = (.16f + .05f * (float) Math.sin(Life.now * .05)) * (1f - sit * .55f), sway = .05f * (float) Math.sin(Life.now * .037) * (1f - sit * .6f);
			float baseLift = .05f + .04f * (float) Math.sin(Life.now * .07);
			float sitDrop = riding ? -h.tall * .20f : -h.tall * .34f;
			float lift = baseLift * (1f - sit) + sitDrop * sit;
			Quaternionf turn = new Quaternionf().rotationY(-bodyRot * D); Vector3f hips = new Vector3f(0, h.tall * .42f, 0); Quaternionf bend = new Quaternionf().rotateX(slump).rotateZ(sway); Transformation head = null, trunk = null;
			for (int i = 0; i < d.length; i++) {
				Display.ItemDisplay e = d[i]; if (e == null || e.isRemoved()) continue; Bit b = h.bits.get(i); Vector3f q = new Vector3f(b.t); Quaternionf l = new Quaternionf(b.l); String n = b.role; boolean leg = n.startsWith("leg") || n.startsWith("shin") || n.startsWith("foot");
				if (leg) { boolean right = n.replaceAll("_.*", "").endsWith("r"), back = n.startsWith("legb") || n.startsWith("shinb") || n.startsWith("footb"); String side = n.replaceFirst("^(leg|shin|foot)", "").replaceAll("_.*", ""); Vector3f o = h.hip.getOrDefault(side, q); Quaternionf s = new Quaternionf().rotateX((right != back ? 1 : -1) * sw * .8f - 1.42f * sit).rotateZ((right ? -1 : 1) * .14f * sit); q = s.transform(new Vector3f(q).sub(o)).add(o); l = s.mul(l); }
				else {
					boolean ar = n.startsWith("armr") || n.startsWith("forer") || n.startsWith("handr") || n.startsWith("fistr") || HELD.contains(n.replaceAll("_.*", "")), al = n.startsWith("arml") || n.startsWith("forel") || n.startsWith("handl") || n.startsWith("fistl");
					if (ar || al) { Vector3f o = ar ? h.shR : h.shL; Quaternionf s = new Quaternionf().rotateX((ar ? -1 : 1) * sw * .6f - .22f - .42f * sit + (ar ? arm : arm * .3f)).rotateZ((ar ? -1 : 1) * (.1f + .08f * sit)); q = s.transform(new Vector3f(q).sub(o)).add(o); l = s.mul(l); }
					if (n.startsWith("head") || n.startsWith("hat") || n.startsWith("jaw") || n.startsWith("eyes")) { Quaternionf s = new Quaternionf().rotateY(-look).rotateX(-slump * .6f).rotateZ(.14f * (float) Math.sin(Life.now * .023)); Vector3f o = h.bits.get(h.head).t; q = s.transform(new Vector3f(q).sub(o)).add(o); l = s.mul(l); }
					q = bend.transform(new Vector3f(q).sub(hips)).add(hips); l = new Quaternionf(bend).mul(l); }
				q.mul(big).add(0, lift, 0); turn.transform(q); Transformation x = new Transformation(q, new Quaternionf(turn).mul(l), new Vector3f(b.s).mul(big), new Quaternionf(b.r)); if (i == h.head) head = x; if (i == body) trunk = x; e.setPos(at.x, at.y, at.z); put(e, x);
			}
			if (halo != null && head != null && !halo.isRemoved()) {                                     // (over its head, level, and very slowly up and down)
				Vector3f c = new Vector3f(head.translation()), z = new Vector3f(head.scale()); float up = Math.abs(z.y) * .74f + .06f * big + .025f * (float) Math.sin(Life.now * .06), w = Math.clamp(Math.abs(z.x) * .62f, .22f, 1.5f); halo.setPos(at.x, at.y, at.z); int in = born < 0 ? 999 : Life.now - born, out = left < 0 ? -1 : Life.now - left;
				if (in < 60 || out >= 0) { c = new Vector3f(0, h.tall * loom + .2f, 0); up = out < 0 ? 0 : out * .02f; w = out >= 0 ? Math.max(.01f, .34f * loom * Math.min(1, (34 - out) / 12f)) : .34f * loom * Math.min(1, in / 12f); if (in > 46) { float q0 = (in - 46) / 14f; c.lerp(new Vector3f(head.translation()).add(0, Math.abs(z.y) * .74f + .06f * big, 0), q0); w += (Math.clamp(Math.abs(z.x) * .62f, .22f, 1.5f) - w) * q0; } }      // (the first of it to come, and the last to go)
				put(halo, new Transformation(c.add(0, up, 0), new Quaternionf().rotateY(-bodyRot * D).rotateX(.1f), new Vector3f(w, w, w), new Quaternionf()));
			}
			if (eyes != null && head != null) { eyes.setPos(at.x, at.y, at.z); put(eyes, head); } if (body >= 0 && trunk != null) belly.each(lv, d[body], h.bits.get(body).model); if (left < 0) { if (riding) drip.gone(); else drip.each(lv, at, bodyRot, h.tall * big, moving); }
		}
		private static double Headroom0(ServerLevel lv, Vec3 at, double want) { for (double y = 1.9; y < want; y += .5) { var b = net.minecraft.core.BlockPos.containing(at.x, at.y + y, at.z); if (!lv.getBlockState(b).getCollisionShape(lv, b).isEmpty()) return y; } return want; }
	}
	static void put(Display e, Transformation x) { DisplayAccess a = (DisplayAccess) e; a.bm$setTransformation(x); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0); }
	/** the mouth in the middle of it. Not to be seen at all, but for the once in a while it's used ("just give a rare attack where they can open their belly mouth, but it's normally hidden") */
	static final class Belly {
		static final int LONG = 58, CHARGE = 24; private Display.ItemDisplay g; private int from = -1000, stage;
		static String of(String model) { return stem("dsh_gut1_", model); }
		boolean on() { return Life.now - from < LONG; }
		void open(ServerLevel lv, Vec3 at) { from = Life.now; Shadows.run(lv, at, "playsound minecraft:block.honey_block.break hostile @a[distance=..24] ~ ~ ~ 1.4 0.5"); Shadows.snd(lv, at, "whisper", 1.4, .5); }
		/** shut for a moment, on somebody */
		static boolean bite(int t) { return t == 37 || t == 45; }
		int t() { return Life.now - from; }
		void each(ServerLevel lv, Display.ItemDisplay on, String model) {
			if (!on()) { gone(); return; } int t = t(), s = t < CHARGE ? t % 8 < 2 && t > 8 ? 2 : 1 : t < CHARGE + 3 ? 2 : t >= 37 && t < 39 || t >= 45 && t < 47 || t >= 54 ? 1 : t >= 51 ? 2 : 3; if (g == null || g.isRemoved() || s != stage) { String m = "dsh_gut" + s + "_" + of(model); if (g == null || g.isRemoved()) { g = Shadows.show(lv, on.position(), m, 1, 0); g.setItemTransform(on.getItemTransform()); } else { ItemStack it = g.getItemStack().copy(); it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", m)); g.setItemStack(it); } stage = s; }
			g.setPos(on.getX(), on.getY(), on.getZ()); g.setYRot(on.getYRot()); Transformation x = DisplayAccess.bm$transformation(on.getEntityData()), w = DisplayAccess.bm$transformation(g.getEntityData()); if (!w.translation().equals(x.translation()) || !w.leftRotation().equals(x.leftRotation()) || !w.scale().equals(x.scale())) put(g, x);
			if (t < CHARGE) { double a = Life.now * .7; for (int i = 0; i < 3; i++) { double w0 = a + i * 2.094, k = 5.2 * (1 - t / (double) CHARGE) + .6; lv.sendParticles(new DustParticleOptions(i == 0 ? 0xFF1028 : 0x1A0610, 1.6f), on.getX() + Math.cos(w0) * k, on.getY() + .3 + t * .04, on.getZ() + Math.sin(w0) * k, 1, 0, 0, 0, 0); } if (t % 6 == 0) Shadows.run(lv, on.position(), String.format(java.util.Locale.ROOT, "playsound minecraft:entity.warden.sonic_charge hostile @a[distance=..28] ~ ~ ~ 0.5 %.2f", .6 + t * .02)); }
			if (t == CHARGE) { Shadows.snd(lv, on.position(), "scream", 1.8, .6); Shadows.run(lv, on.position(), "playsound minecraft:block.honey_block.break hostile @a[distance=..24] ~ ~ ~ 1.6 0.4"); }
			if (bite(t)) Shadows.run(lv, on.position(), "playsound minecraft:entity.evoker_fangs.attack hostile @a[distance=..24] ~ ~ ~ 1.2 0.6");
		}
		void gone() { if (g != null) { g.discard(); g = null; stage = 0; } }
		/** in they go: drawn to it, and bitten twice ("a charged, devastating attack": a second and more of warning first). Get away from it in time and it's got nothing (it reaches six blocks) */
		void pull(LivingEntity host, LivingEntity prey, java.util.function.DoubleConsumer hurt, double dmg) { int t = t(); if (!on() || prey == null || !prey.isAlive() || prey.level() != host.level() || prey.distanceTo(host) > 6 + host.getBbWidth()) return; Vec3 v = host.position().subtract(prey.position()).multiply(1, 0, 1); if (t > CHARGE && t < 45 && v.length() > 1.1) { v = v.normalize().scale(.15); prey.setDeltaMovement(prey.getDeltaMovement().add(v.x, 0, v.z)); prey.syncVelocity = true; } if (bite(t) && prey.distanceTo(host) < 2.2 + (host.getBbWidth() + prey.getBbWidth()) * .6) hurt.accept(dmg); }
	}
	private static final class Own { ServerPlayer p; Wolf w; Puppet u; int lance = Life.now + 100, maw = Life.now + 300; String form = ""; int mode = 1, bond; LivingEntity prey; int power() { return (form.isEmpty() ? 0 : form.equals("mega") ? 8 : 5) + bond; } }
	private static final Map<UUID, Own> ALL = new HashMap<>(); private static final Map<UUID, Integer> BACK = new HashMap<>();
	static void stopping() { from = null; for (Own o : List.copyOf(ALL.values())) gone(o, false); ALL.clear(); BACK.clear(); for (var e : HOMES.entrySet()) { e.getValue().gone(); e.getKey().discard(); } HOMES.clear(); for (Leaving l : LEAVING) l.u.gone(); LEAVING.clear(); }

	private static ItemStack thing(String id, String name, int col, int n, String... lore) {
		ItemStack it = new ItemStack(Items.PAPER, n); it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", id)); it.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withColor(col).withItalic(false))); it.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lore).map(l -> (Component) Component.literal(l).withStyle(s -> s.withColor(0xA8A0B0).withItalic(false))).toList()));
		CompoundTag t = new CompoundTag(); t.putString("bm", id); it.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); return it;
	}
	static ItemStack essence(int n) { return thing("shadow_essence", "Shadow Essence", 0xC03050, n, "What's left of a Dread Shadow. It's looking at you.", "Nine of them, used in the dark: your own shadow gets up."); }
	static ItemStack tether() { ItemStack it = thing("shadow_tether", "Shadow Tether", 0xE04060, 1, "Yours, wound on a spindle.", "Use: call the Shadow, or let it go.", "Sneak + use: whose shape it takes, and whether it fights."); it.set(DataComponents.MAX_STACK_SIZE, 1); return it; }

	static void init() {
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.PASS; ItemStack it = p.getMainHandItem(); String id = ChaosGem.bmId(it); if (id == null) return InteractionResult.PASS;
			if (id.equals("shadow_essence")) { if (p.isShiftKeyDown()) return InteractionResult.PASS; rite(p, it); return InteractionResult.SUCCESS; }
			if (!id.equals("shadow_tether")) return InteractionResult.PASS;
			if (p.isShiftKeyDown()) { page(p); return InteractionResult.SUCCESS; }
			toggle(p); return InteractionResult.SUCCESS;
		});
	}
	private static final class Known { java.util.LinkedHashSet<String> shapes = new java.util.LinkedHashSet<>(); String now = "emma"; boolean calm, packed, pure, bright; Map<String, List<Cut>> forms = new HashMap<>(); }
	private static Map<String, Known> known = new HashMap<>(); private static MinecraftServer from; private static java.nio.file.Path file;
	private static Known of(ServerPlayer p) {
		MinecraftServer s = p.level().getServer(); if (from != s) { from = s; known = new HashMap<>(); file = s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve("bmcompanion_shadows.json"); try { if (java.nio.file.Files.exists(file)) { Map<String, Known> k = new com.google.gson.Gson().fromJson(java.nio.file.Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, Known>>() {}.getType()); if (k != null) known = k; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: bmcompanion_shadows.json", e); } }
		return known.computeIfAbsent(p.getStringUUID(), k -> new Known());
	}
	private static void save() { if (file != null) net.blackmarket.companion.Perf.writeAtomic(file, new com.google.gson.Gson().toJson(known)); }
	/** (Shadows.fell) */
	static void beat(ServerPlayer p, String key) { Known k = of(p); k.shapes.add(key); if (k.shapes.size() == 1) k.now = key; save(); }
	/** 7.3, the owner: "Can't add the shadow tether to the ratpack". (Tethers) */
	static boolean packed(ServerPlayer p) { return of(p).packed; }
	static void pack(ServerPlayer p, boolean on) { of(p).packed = on; save(); }
	static void open(ServerPlayer p) { page(p); }
	static ItemStack made() { return tether(); }
	/** called, or let go: what using it does */
	private static void toggle(ServerPlayer p) {
		if (ALL.get(p.getUUID()) instanceof Own o) { gone(o, true); return; } int back = BACK.getOrDefault(p.getUUID(), 0);
		if (Life.now < back) { p.sendOverlayMessage(Component.literal("It's still gathering itself: " + (back - Life.now + 19) / 20 + "s").withColor(0xE04060)); return; } Duo.later(1, () -> { if (!out(p) && !p.isRemoved() && room(p)) { shiny(p); call(p); } });         // (a tick on: inside a command, what the pack's asked is only answered once that's over)
	}
	private static void switchOn(ServerPlayer p, net.blackmarket.companion.ui.Page g) { boolean out = ALL.containsKey(p.getUUID()); g.button(out ? "Send away" : "Call", out ? 0xB0B0B0 : 0x8AE08A, out ? "Click to let it go." : "Click to call it to you.", q -> { boolean was = out(q); toggle(q); Duo.later(3, () -> { if (was || out(q)) page(q); }); }); }
	private static void page(ServerPlayer p) {
		Known k = of(p); var g = new net.blackmarket.companion.ui.Page("The Shadow's Shapes", 0xE04060).text("It takes the shape of anybody you've had with you, and of any form it's seen them in.", 0xC8B0B8); switchOn(p, g); if (k.pure) g.button("Purified: " + (k.bright ? "On" : "Off"), k.bright ? 0x8AD0FF : 0xB0B0B0, k.bright ? "It's at peace, and the others are drawn to it. Click for its dark form." : "Click for its purified form.", q -> { bright(q, !of(q).bright); page(q); }); g.button("It: " + (k.calm ? "only walks with you" : "fights"), k.calm ? 0xB0B0B0 : 0xFF7A8A, "Click to change it.", q -> { k.calm = !k.calm; save(); page(q); });
		for (String w : could(p)) { String n = label(w); g.button((w.equals(k.now) ? "✔ " : "") + n, w.equals(k.now) ? 0xFFD0D8 : net.blackmarket.companion.body.Crew.named(w.replaceFirst(":.*", "")) instanceof net.blackmarket.companion.body.Crew.Info i ? i.color() : 0xA08A92, "Click to give it this shape.", q -> { k.now = w; save(); if (ALL.get(q.getUUID()) instanceof Own o) { gone(o, !o.u.pure); call(q); } page(q); }); } g.show(p, 2);
	}
	private static void rite(ServerPlayer p, ItemStack it) {
		ServerLevel lv = p.level(); if (it.getCount() < 9) { p.sendOverlayMessage(Component.literal("Nine of these, and it'd be enough. You have " + it.getCount() + ".").withColor(0xC03050)); return; } if (!Shadows.dark(lv, p.blockPosition())) { p.sendOverlayMessage(Component.literal("Not in the light. At night, or somewhere dark.").withColor(0xC03050)); return; }
		it.shrink(9); Vec3 c = p.position(); Shadows.snd(lv, c, "bind", 2, 1); Display.ItemDisplay r = Shadows.show(lv, c.add(0, .06, 0), "dsh_rift", .2f, p.getYRot()); for (int i = 1; i <= 14; i++) { int q = i; Duo.later(i, () -> Shadows.size(r, .2f + q * .13f)); }
		for (int i = 0; i < 50; i++) { int q = i; Duo.later(i, () -> { for (int j = 0; j < 9; j++) { double a = j * Math.PI * 2 / 9 + q * .09, k = 2.4 * (1 - q / 60.0); lv.sendParticles(new DustParticleOptions(j % 3 == 0 ? 0xFF1028 : 0x1A0610, 1.5f), c.x + Math.cos(a) * k, c.y + .2 + q * .035, c.z + Math.sin(a) * k, 1, 0, 0, 0, 0); } }); } p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false));
		Duo.later(52, () -> { r.discard(); lv.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 1, c.z, 40, .4, .6, .4, .06); ItemStack t = tether(); if (!p.getInventory().add(t)) Life.give(p, t); p.sendSystemMessage(Component.literal("Your shadow stands up. It looks at you. It holds out the end of itself, and you take it.").withColor(0xE04060).withStyle(s -> s.withItalic(true))); if (room(p)) call(p); });
	}
	private static void call(ServerPlayer p) { call(p, true); }
	private static void call(ServerPlayer p, boolean entrance) {
		ServerLevel lv = p.level(); if (ALL.containsKey(p.getUUID()) || shape("emma") == null) return; Wolf w = EntityTypes.WOLF.create(lv, EntitySpawnReason.EVENT); if (w == null) return; double r = Math.toRadians(p.getYRot()); Vec3 at = p.position().add(Math.sin(r) * 1.4, 0, -Math.cos(r) * 1.4); if (!lv.noCollision(w, w.getDimensions(w.getPose()).makeBoundingBox(at))) at = p.position(); w.setPos(at.x, at.y, at.z); w.setYRot(p.getYRot());
		w.addTag(HOST); w.addTag(PET); w.addTag("bm.seen"); w.addTag("bm.ally"); w.addTag("bm.named"); w.tame(p); w.setPersistenceRequired(); w.setSilent(true); w.setInvisible(true); w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); w.setCustomName(Component.literal("The Shadow").withColor(0xE04060)); Shadows.set(w, Attributes.MAX_HEALTH, 160); w.setHealth(160); Shadows.set(w, Attributes.ATTACK_DAMAGE, 14); Shadows.set(w, Attributes.MOVEMENT_SPEED, .36); Shadows.set(w, Attributes.ARMOR, 10); Shadows.set(w, Attributes.FOLLOW_RANGE, 32); Shadows.set(w, Attributes.STEP_HEIGHT, 1.1); lv.addFreshEntity(w);
		int pid = ChaosGem.score(p.level().getServer(), p, "bm.pid"); if (pid > 0) ChaosGem.setScore(p.level().getServer(), w, "bm.pid", pid); Own o = new Own(); o.p = p; o.w = w; o.bond = level(p) / 10; String k = of(p).now; if (!could(p).contains(k)) k = "emma"; int c = k.indexOf(':'); o.form = c < 0 ? "" : k.substring(c + 1); o.u = new Puppet(lv, p, k, at, of(p).bright); ALL.put(p.getUUID(), o);
		if (entrance) Duo.later(24, () -> { if (ALL.containsValue(o)) { if (!Modes.sayRemembered(p, w, KEY)) whisper(o, "sh.call"); } });
		double hp = 160 + (o.u.loom > 1.2f ? 60 : 0) + o.power() * 15; Shadows.set(w, Attributes.MAX_HEALTH, hp); w.setHealth((float) hp);
		if (!entrance) { o.u.big = o.u.loom; return; }
		if (o.u.pure) { comes(lv, o.u, at); return; } Shadows.snd(lv, at, "rise", .3, 1.4); lv.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + .6, at.z, 26, .3, .6, .3, .02);
	}
	// ---- 7.5, purified. The owner: "calming, nice sound effects (when summoned and departed too. This is one of the few shinies to have its own entrance and exit animation)"
	private static void hear(ServerLevel lv, Vec3 at, String s, double v, double pi) { Shadows.run(lv, at, String.format(java.util.Locale.ROOT, "playsound bmcompanion:shadow.%s neutral @a[distance=..32] ~ ~ ~ %.2f %.2f", s, v, pi)); }
	private static void mote(ServerLevel lv, double x, double y, double z, int i) { lv.sendParticles(i % 3 == 0 ? ParticleTypes.ELECTRIC_SPARK : i % 3 == 1 ? new DustParticleOptions(0xFFF4D0, .7f) : ParticleTypes.WAX_OFF, x, y, z, 1, 0, 0, 0, 0); }          // (lit, two in three: dust goes dark at night)
	/** a thread of light, and its halo in it; the light opens; and it's stood there, made out of what was going round it */
	private static void comes(ServerLevel lv, Puppet u, Vec3 at) {
		u.born = Life.now; u.big = .04f; hear(lv, at, "pure_come", .9, 1); Display.ItemDisplay b = Shadows.show(lv, at, "dsp__beam", .01f, 0); ((DisplayAccess) b).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); Shadows.column(b, .04f, 3.4f, 6); Duo.later(9, () -> Shadows.column(b, .2f, 3.4f, 12)); Duo.later(32, () -> Shadows.column(b, .01f, 3.4f, 12)); Duo.later(45, b::discard);
		double tall = u.h.tall * u.loom; for (int t = 0; t < 40; t++) { int q = t; Duo.later(t, () -> { for (int i = 0; i < 3; i++) { double a = q * .28 + i * 2.094, r = 1.25 * (1 - q / 52.0); mote(lv, at.x + Math.cos(a) * r, at.y + tall * (1.15 - q / 40.0 * 1.1), at.z + Math.sin(a) * r, i); } }); }
		Duo.later(40, () -> lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y + tall * .6, at.z, 10, .3, tall * .3, .3, .02));
	}
	private record Leaving(Puppet u, ServerLevel lv, Vec3 at, float yaw) {}
	private static final List<Leaving> LEAVING = new java.util.ArrayList<>();
	/** it goes up, and it goes to small lights; and its halo's last */
	private static void goes(ServerLevel lv, Puppet u, Vec3 at, float yaw) { u.left = Life.now; u.down = true; u.drip.gone(); hear(lv, at, "pure_go", .9, 1); LEAVING.add(new Leaving(u, lv, at, yaw)); }
	private static void leave(ServerLevel lv) {
		LEAVING.removeIf(l -> { if (l.lv != lv) return false; int t = Life.now - l.u.left; if (t > 34) { lv.sendParticles(ParticleTypes.END_ROD, l.at.x, l.at.y + l.u.h.tall * l.u.loom + .9, l.at.z, 6, .1, .1, .1, .03); l.u.gone(); return true; }
			l.u.each(lv, l.at.add(0, t * .02, 0), l.yaw, 0, false); double tall = l.u.h.tall * l.u.loom; for (int i = 0; i < 3; i++) { double a = t * .33 + i * 2.094, r = .35 + t * .02; mote(lv, l.at.x + Math.cos(a) * r, l.at.y + tall * (t / 30.0 + i * .12), l.at.z + Math.sin(a) * r, i); } return false; });
	}
	/** instead of its belly: it holds out its arms. Yours are mended, and what it's fighting has the fight go out of it */
	private static void hold(ServerLevel lv, Own o, LivingEntity foe) {
		Vec3 c = o.w.position(); hear(lv, c, "pure_hold", 1, 1); for (int t = 0; t < 16; t++) { int q = t; Duo.later(t, () -> { for (int i = 0; i < 14; i++) { double a = i * Math.PI / 7 + q * .05, r = .6 + q * .48; mote(lv, c.x + Math.cos(a) * r, c.y + .25 + Math.sin(q * .2) * .5, c.z + Math.sin(a) * r, i); } }); }
		List<LivingEntity> us = new java.util.ArrayList<>(List.of(o.p, o.w)); for (Life.S st : Life.crew(o.p)) us.add(st.f); for (LivingEntity u : us) if (u.isAlive() && u.level() == lv && u.distanceTo(o.w) < 9) { u.heal(6 + o.bond / 2f); u.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, true, false, true)); Life.particles(u, "minecraft:heart", 2); }
		for (net.minecraft.world.entity.Mob m : lv.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, o.w.getBoundingBox().inflate(7), m -> m.isAlive() && (m == foe || net.blackmarket.companion.gear.Kit.hostile(m)) && !Foes.spared(m, o.p))) { m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1)); m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 1)); if (!m.entityTags().contains("bm.boss")) m.setTarget(null); }
	}
	private static void gone(Own o, boolean seen) { ALL.remove(o.p.getUUID()); if (o.u.pure && seen && o.w.level() instanceof ServerLevel lv && !o.w.isRemoved()) { goes(lv, o.u, o.w.position(), o.w.yBodyRot); o.w.discard(); return; } if (seen && o.w.level() instanceof ServerLevel lv) { lv.sendParticles(ParticleTypes.LARGE_SMOKE, o.w.getX(), o.w.getY() + .9, o.w.getZ(), 30, .25, .6, .25, .02); Shadows.snd(lv, o.w.position(), "whisper", .35, .9); } o.u.gone(); if (!o.w.isRemoved()) o.w.discard(); }
	// ================================================================ 7.4: a follower like any other
	/** the owner: "The shadow tether is meant to be a fully-fledged follower". Its host carries a follower's tag and it's in crew.json (mod/menu_data.py), so the HUD, the battle modes, orders, sitting and the pick key are what everybody's are; it's on the Partner Wheel with its Tether on the Rat Pack (row, action: beside the Gem of Chaos's);
	 *  a front page (Front), a bond (it's kept as theirs are, and each ten levels of it hits a point harder), a room of its own (Rooms, Lodgers), words of a sort (lodgers.txt), and a page in the Dex. It takes one of your three places, as anybody does (room) */
	public static final String KEY = "shadow", PET = "bm.zqpet"; public static final int TOGGLE = 100790, MENU = 100791, BACKT = 100792, SHAPE = 100793, SWAP = 100794;
	public static boolean owns(ServerPlayer p) { return has(p) || !of(p).shapes.isEmpty(); }
	public static boolean hasShiny(ServerPlayer p) { return p != null && of(p).pure; }
	public static boolean out(ServerPlayer p) { return ALL.containsKey(p.getUUID()); }
	static boolean clearFaintCooldown(ServerPlayer p) { Integer prev = BACK.remove(p.getUUID()); return prev != null && prev > Life.now; }
	public static void dismiss(ServerPlayer p) { KeepUp.cancel(p, KEY); if (ALL.get(p.getUUID()) instanceof Own o) { whisper(o, "sh.home"); gone(o, true); } }
	/** 8.3h: Claude-exact Keep Up safe-ground return (silent, no cooldown, no purified entrance replay). */
	static void keepUpReturn(ServerPlayer p) { if (p == null || out(p) || !has(p)) return; BACK.remove(p.getUUID()); call(p, false); }
	public static boolean action(ServerPlayer p, int c) {
		if (c < TOGGLE || c > SWAP) return false; if (c == SWAP) { dismiss(p); p.removeTag("bm.fhcard"); ChaosGem.runAs(p.level().getServer(), p, "scoreboard players operation #me bm.pid = @s bm.pid"); ChaosGem.runAs(p.level().getServer(), p, "function bm:p282/call"); return true; } if (!has(p)) { p.sendOverlayMessage(Component.literal("You need the Shadow Tether.").withColor(0xE04060)); return true; }
		switch (c) { case TOGGLE -> { if (out(p)) dismiss(p); else toggle(p); } case MENU -> Front.shadow(p); case BACKT -> { if (packed(p)) { pack(p, false); Life.give(p, tether()); } } default -> page(p); } return true;
	}
	static CompoundTag button(String t, String col, String tip, int code) { CompoundTag b = new CompoundTag(), l = new CompoundTag(), a = new CompoundTag(), q = new CompoundTag(); l.putString("text", t); l.putString("color", col); l.putBoolean("italic", false); a.putString("command", "/trigger bm.act set " + code); q.putString("text", tip); b.put("label", l); b.put("action", a); b.put("tooltip", q); return b; }
	/** (ChaosGem.appendPartnerRow) its row on the wheel and the Partners page */
	public static void row(ServerPlayer p, net.minecraft.nbt.ListTag acts) {
		if (!has(p)) return; boolean o = out(p); acts.add(button(o ? "Send The Shadow home" : "Call The Shadow", o ? "#c8c8c8" : "#e04060", o ? "It lies down again" : "Call it to you", TOGGLE)); acts.add(button("\u2699 Menu", "white", "The Shadow's own menu", MENU)); if (packed(p)) acts.add(button("Take the item back", "gray", "Takes the Shadow Tether off the wheel", BACKT));
	}
	private static int level(ServerPlayer p) { return Roster.bondLevel(Bonds.of(p.getUUID(), KEY).pts); }
	public static String bond(ServerPlayer p) { String w = Ensemble.line(KEY); return "Bond " + level(p) + " of 100. Every 10 levels, it hits harder. It takes the shape of anybody you've had with you. Fights well with: " + w + "."; }
	private static void closer(Own o, int n) { ServerPlayer p = o.p; int a = level(p); Bonds.gain(p.getUUID(), KEY, n); Bonds.touch(); int b = level(p); if (b > a) { p.sendSystemMessage(Component.literal("Your bond with the Shadow is now level " + b + ".").withColor(0xE04060)); whisper(o, "sh.bond"); } }
	private static final Map<UUID, Integer> SAID = new HashMap<>();
	private static boolean whisper(Own o, String key) { boolean s = Words.say(o.p, o.w, Dangers.word(KEY, key), key.equals("sh.idle") ? Chatter.Kind.IDLE : Chatter.Kind.REACT, "", ""); if (s) SAID.put(o.p.getUUID(), Life.now); return s; }
	/** (once a second) */
	private static void follower(Own o, boolean lit) {
		glad(o); ServerPlayer p = o.p; var srv = p.level().getServer();
		Bonds.Memo sm = Bonds.of(p.getUUID(), KEY); Bonds.noteMet(srv, sm);
		int m = Math.clamp(ChaosGem.score(srv, p, "bm.fmode"), 0, 2); ChaosGem.setScore(srv, o.w, "bm.fmode", m); o.mode = m;
		if (Life.now % 1200 < 20) { sm.minutesTogether++; closer(o, 6); }
		LivingEntity t = o.w.getTarget(); if (o.prey != null && !o.prey.isAlive()) { closer(o, 4); if (Rooms.rnd(4) == 0) whisper(o, "sh.kill"); } o.prey = t; if (Life.now - SAID.getOrDefault(p.getUUID(), -9999) < 1200 || Chatter.hushed(p)) return;
		if (p.getHealth() < p.getMaxHealth() * .3f) whisper(o, "sh.low"); else if (t == null && Rooms.rnd(60) == 0) whisper(o, lit && Rooms.rnd(2) == 0 ? "sh.lit" : "sh.idle");
	}
	private static final Map<Wolf, Puppet> HOMES = new HashMap<>();
	/** (Rooms.in) at home: a body that's nobody's, wearing the shape you last had it in */
	static Wolf roomHost(ServerLevel lv, String owner, Vec3 at, float yaw) {
		ServerPlayer p = null; for (ServerPlayer q : lv.getServer().getPlayerList().getPlayers()) if (q.getStringUUID().equals(owner)) p = q; if (p == null || shape("emma") == null) return null; Wolf w = EntityTypes.WOLF.create(lv, EntitySpawnReason.EVENT); if (w == null) return null; w.setPos(at.x, at.y, at.z); w.setYRot(yaw);
		for (String t : new String[] { PET, "bm.ffpet", "bm.rmpet", "bm.named", "bm.seen" }) w.addTag(t); w.setPersistenceRequired(); w.setSilent(true); w.setInvisible(true); w.setTame(true, false); w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); w.setCustomName(Component.literal("The Shadow").withColor(0xE04060)); if (!lv.addFreshEntity(w)) return null;
		String k = of(p).now; if (!could(p).contains(k)) k = "emma"; OWNER.put(w, p.getUUID()); HOMES.put(w, new Puppet(lv, p, k, at, of(p).bright)); return w;
	}

	/** whose click it is: nobody's. (A tamed wolf sits when it's clicked) */
	static boolean mine(Entity e) { return e != null && e.entityTags().contains(HOST); }

	/** (Shade) into the floor, or up out of it */
	static void sink(Wolf w, boolean down) { if (HOMES.get(w) instanceof Puppet u) { u.down = down; if (w.level() instanceof ServerLevel lv) { if (u.pure) { hear(lv, w.position(), "pure_hum", .7, 1); for (int i = 0; i < 14; i++) mote(lv, w.getX() + Math.cos(i * .9) * .4, w.getY() + .1 + i * .06, w.getZ() + Math.sin(i * .9) * .4, i); } else lv.sendParticles(ParticleTypes.LARGE_SMOKE, w.getX(), w.getY() + .2, w.getZ(), 14, .3, .1, .3, .01); } } }
	/** (Shade) somebody else's shape, for now; null: its own again */
	static void reshape(Wolf w, String key) {
		if (!(HOMES.get(w) instanceof Puppet u) || !(w.level() instanceof ServerLevel lv)) return; ServerPlayer p = null; if (OWNER.get(w) instanceof UUID id) p = lv.getServer().getPlayerList().getPlayer(id); if (p == null) return;
		String k = key == null ? of(p).now : key; if (key == null && !could(p).contains(k) || shape(p, k) == null) k = "emma"; if (k.equals(u.key) && u.pure == of(p).bright) return; Puppet n = new Puppet(lv, p, k, w.position(), of(p).bright); n.down = false; u.gone(); HOMES.put(w, n);
	}
	/** 7.5, the owner: "The shadow's shiny is its purified version, which followers actually recognize and prefer". One call in a hundred, as anybody's shiny is (shiny.SHINY_ODDS), and it's yours from then on: a button on its page */
	private static void shiny(ServerPlayer p) {
		Known k = of(p); if (k.pure || Rooms.rnd(100) != 0) return; purify(p);
	}
	static void purify(ServerPlayer p) {
		Known k = of(p); boolean first = !k.pure; k.pure = true; bright(p, true); if (!first) return;
		p.sendSystemMessage(Component.literal("The Shadow comes up pale and warm, and full of small lights. It's purified! ").withColor(0xFFE9AE).append(Component.literal("You can switch between its two forms on its Shapes page.").withColor(0xAAAAAA))); Life.at(p, "playsound minecraft:block.amethyst_block.resonate player @s ~ ~ ~ 1 1.3");
	}
	private static void bright(ServerPlayer p, boolean on) {
		of(p).bright = on; save(); if (ALL.get(p.getUUID()) instanceof Own o && o.u.pure != on && o.w.level() instanceof ServerLevel lv) { Puppet n = new Puppet(lv, p, o.u.key, o.w.position(), on); o.u.gone(); o.u = n; if (on) comes(lv, n, o.w.position()); else Shadows.snd(lv, o.w.position(), "whisper", 1, .9f); }
		for (Wolf w : List.copyOf(HOMES.keySet())) if (p.getUUID().equals(OWNER.get(w))) reshape(w, HOMES.get(w).key);
	}
	/** is it the kind one? (Shade, Ensemble) */
	static boolean pure(Wolf w) { if (HOMES.get(w) instanceof Puppet u) return u.pure; for (Own o : ALL.values()) if (o.w == w) return o.u.pure; return false; }
	private static final Map<UUID, Map<String, Long>> GLAD = new HashMap<>();
	/** (follower) purified, and out with them: each of yours knows who it is, once a day, when there's a moment */
	private static void glad(Own o) {
		if (!o.u.pure || Life.now % 100 >= 20 || Rooms.rnd(4) != 0 || !Chatter.quiet(o.p)) return; long day = Ties.today(); var said = GLAD.computeIfAbsent(o.p.getUUID(), k -> new HashMap<>());
		for (Life.S st : Life.crew(o.p)) if (st.f.distanceTo(o.w) < 10 && st.lying == 0 && Life.free(st) && said.getOrDefault(st.r.key, -1L) != day && Dangers.has(st.r.key, "sw.pure")) { if (!Words.say(o.p, st.f, Dangers.word(st.r.key, "sw.pure"), Chatter.Kind.REACT, "happy", "")) return; said.put(st.r.key, day); st.lookId = o.w.getId(); st.lookUntil = Life.now + 100; Life.particles(st.f, "minecraft:heart", 2); Shade.closer(o.p, o.p.getUUID(), st.r.key, 6); return; }
	}
	private static final Map<Wolf, UUID> OWNER = new java.util.WeakHashMap<>();
	/** (Ensemble) the one that's out with you */
	public static net.minecraft.world.entity.TamableAnimal body(ServerPlayer p) { return ALL.get(p.getUUID()) instanceof Own o && o.w.isAlive() ? o.w : null; }
	/** the owner: "The shadow should use a follower slot." Three out already (or your crew's full, in the vault): who's to go home for it is asked, as it is for anybody (p282/ask/shadow; bm.zq_call: they've gone) */
	private static boolean room(ServerPlayer p) {
		MinecraftServer s = p.level().getServer(); if (ChaosGem.score(s, p, "bm.pid") < 1) ChaosGem.runAs(s, p, "function bm:p21/pid"); boolean vault = p.level().dimension().identifier().toString().equals("bm:gutter") && p.entityTags().contains("bm.gvp"); ChaosGem.runAs(s, p, "scoreboard players operation #me bm.pid = @s bm.pid");
		ChaosGem.runAs(s, p, vault ? "function bm:p98/count" : "function bm:p58/count"); int n = ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#fc"), "bm.rng"), most = vault ? Math.max(1, ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#lim"), "bm.rng")) : 3; if (n < most) return true;
		p.sendOverlayMessage(Component.literal(vault ? "Your crew is full." : "You already have 3 followers with you. Send one home first.").withColor(0xFF9A5A)); if (!vault) ChaosGem.runAs(s, p, "function bm:p282/ask/shadow"); return false;
	}

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.entityTags().contains("bm.zq_call")) { p.removeTag("bm.zq_call"); if (!out(p) && has(p)) toggle(p); }
		if (Life.now % 100 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) try { study(p); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: what your shadow saw", e); }
		for (var e : List.copyOf(HOMES.entrySet())) { Wolf w = e.getKey(); if (w.isRemoved() || !w.isAlive()) { e.getValue().gone(); HOMES.remove(w); } else if (Life.now % 40 == 0) w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); }
		for (Own o : List.copyOf(ALL.values())) {
			if (o.p.isRemoved() || o.p.hasDisconnected() || !o.p.isAlive()) { KeepUp.cancel(o.p, KEY); gone(o, false); continue; }
			// 8.3h: Claude-exact Keep Up! Unloaded / fell >96 blocks behind is NEVER fainting (zero 3-min cooldown!)
			boolean died = KeepUp.isRealDeath(o.w);
			if (!died && (o.w.isRemoved() || (!o.w.isOrderedToSit() && !o.w.isPassenger() && o.w.level() == o.p.level() && o.w.distanceTo(o.p) > 96))) {
				ServerPlayer lp = o.p;
				gone(o, false);
				KeepUp.fellBehind(lp, KEY, "The Shadow", 0xE04060);
				continue;
			}
			if (died || !o.w.isAlive() || o.w.isRemoved()) { BACK.put(o.p.getUUID(), Life.now + 3600); if (o.w.level() instanceof ServerLevel lv) { if (o.u.pure) hear(lv, o.w.position(), "pure_rest", 1, 1); else Shadows.snd(lv, o.w.position(), "die", 1.2, 1.3); } o.p.sendOverlayMessage(Component.literal("The Shadow's put out. Three minutes.").withColor(0xE04060)); gone(o, false); continue; }
			// 8.3d: Fixed Keep Up! Respect sitting & grounded landing; teleport in-place within the same dimension instead of destroying/re-summoning (which replayed the purified shrink+beam animation and looped when flying!).
			if (!o.w.isPassenger() && !o.w.isOrderedToSit()) {
				if (o.w.level() != o.p.level()) {
					ServerPlayer p = o.p;
					gone(o, false);
					if (p.isAlive() && !p.isSpectator() && !KeepUp.inGutter(p)) {
						if (KeepUp.onSafeGround(p)) call(p, false);
						else KeepUp.fellBehind(p, KEY, "The Shadow", 0xE04060);
					}
					continue;
				}
				if (o.w.distanceTo(o.p) > 30 && KeepUp.enabled(o.p) && KeepUp.onSafeGround(o.p)) {
					ServerLevel plv = (ServerLevel) o.p.level();
					double rad = Math.toRadians(o.p.getYRot());
					Vec3 spot = o.p.position().add(Math.sin(rad) * 1.8, 0.05, -Math.cos(rad) * 1.8);
					if (!plv.noCollision(o.w, o.w.getDimensions(o.w.getPose()).makeBoundingBox(spot))) spot = o.p.position();
					o.w.getNavigation().stop();
					o.w.teleportTo(spot.x, spot.y, spot.z);
					o.w.setDeltaMovement(Vec3.ZERO);
					o.w.resetFallDistance();
					o.u.was = spot;
					o.u.drip.gone();
					if (o.u.pure) plv.sendParticles(ParticleTypes.END_ROD, spot.x, spot.y + 1.0, spot.z, 10, 0.35, 0.5, 0.35, 0.03);
					else plv.sendParticles(ParticleTypes.SMOKE, spot.x, spot.y + 0.8, spot.z, 10, 0.3, 0.4, 0.3, 0.02);
				}
			}
			ServerLevel lv = (ServerLevel) o.w.level(); Wolf w = o.w; if (Life.now % 40 == 0) w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); boolean lit = !o.u.pure && lv.getMaxLocalRawBrightness(w.blockPosition()) > 11;               // (purified, it isn't afraid of the light)
			 if (Life.now % 20 == 0) { double hard = 14 + o.power() + (o.u.loom > 1.2f ? 2 : 0); Shadows.set(w, Attributes.ATTACK_DAMAGE, lit ? hard * .5 : hard); Shadows.set(w, Attributes.MOVEMENT_SPEED, lit ? .31 : .36); if (!lit && w.getHealth() < w.getMaxHealth()) w.heal(2); }
			if (Life.now % 20 == 0) follower(o, lit); boolean calm = of(o.p).calm || o.mode == 2 || w.isOrderedToSit(); LivingEntity t = w.getTarget(); if (calm && t != null) { w.setTarget(null); t = null; } if (t != null && Foes.spared(t, o.p)) { w.setTarget(null); t = null; }
			if (!calm && t == null && Life.now % 10 == 0) { LivingEntity a = o.p.getLastHurtMob() != null && Life.now % 200 < 160 ? o.p.getLastHurtMob() : null; if (a == null) for (net.minecraft.world.entity.Mob m : lv.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, o.p.getBoundingBox().inflate(14), m -> m.isAlive() && (m.getTarget() == o.p || o.mode == 0 && net.blackmarket.companion.gear.Kit.hostile(m) || m.getTarget() instanceof net.minecraft.world.entity.TamableAnimal ally && ally.getOwner() == o.p) && !Foes.spared(m, o.p))) { a = m; break; } if (a != null && a.isAlive() && a.distanceTo(w) < 20 && !Foes.spared(a, o.p)) w.setTarget(a); }
			if (o.u.pure && t != null && Life.now >= o.maw && t.distanceTo(w) < 7) { o.maw = Life.now + 520 + Rooms.rnd(320); hold(lv, o, t); }
			if (t != null && Life.now >= o.maw && t.distanceTo(w) < 4.5 && o.u.toothy() && !lit) { o.maw = Life.now + 600 + Rooms.rnd(500); o.u.belly.open(lv, w.position()); } if (o.u.belly.on()) { LivingEntity prey = t; w.getNavigation().stop(); o.u.belly.pull(w, prey, n -> { prey.setInvulnerableTime(0); prey.hurtServer(lv, lv.damageSources().mobAttack(w), (float) n); w.heal((float) n * .3f); }, 32 + o.power() * 2); }
			if (t != null && !o.u.belly.on() && Life.now >= o.lance && t.distanceTo(w) < 18 && w.hasLineOfSight(t)) { lance(lv, o, t, lit); if (o.power() > 0 && !lit) { LivingEntity q = t; Duo.later(6, () -> { if (q.isAlive() && ALL.containsValue(o)) lance(lv, o, q, false); }); } }
			if (o.u.pure) { if (Life.now % 9 == 0) lv.sendParticles(Rooms.rnd(2) == 0 ? ParticleTypes.ELECTRIC_SPARK : new DustParticleOptions(0xFFF4D0, .5f), w.getX(), w.getY() + o.u.tall() * (.2 + Rooms.rnd(80) / 100.0), w.getZ(), 1, .35, .1, .35, 0); } else if (Life.now % 3 == 0) { lv.sendParticles(ParticleTypes.SMOKE, w.getX(), w.getY() + .05, w.getZ(), 1, .2, .02, .2, .005); }
		}
	}
	private static void lance(ServerLevel lv, Own o, LivingEntity t, boolean lit) {
		o.lance = Life.now + 90 + Rooms.rnd(50); Vec3 a = o.w.position().add(0, 2.5, 0); Display.ItemDisplay d = Shadows.show(lv, a, o.u.pure ? "dsp__star" : "dsh_lance", .1f, 0); if (o.u.pure) { ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); hear(lv, a, "pure_draw", .8, 1); } else Shadows.snd(lv, a, "draw", .8, 1.2); for (int i = 1; i <= 10; i++) { int q = i; Duo.later(i, () -> { if (t.isAlive()) Shadows.turn(d, q * .08f, Shadows.aim(t.position().add(0, t.getBbHeight() * .5, 0).subtract(d.position()))); }); }
		Duo.later(12, () -> { if (!t.isAlive() || t.level() != lv) { d.discard(); return; } if (o.u.pure) hear(lv, a, "pure_star", .9, 1); else Shadows.snd(lv, a, "lance", .9, 1.1); Vec3 b = t.position().add(0, t.getBbHeight() * .5, 0); for (int i = 1; i <= 6; i++) { double u = i / 6.0; Duo.later(i, () -> { Vec3 v = a.lerp(b, u); d.setPos(v.x, v.y, v.z); lv.sendParticles(new DustParticleOptions(o.u.pure ? 0xFFE9AE : 0xFF1028, 1f), v.x, v.y, v.z, 3, .05, .05, .05, 0); }); } Duo.later(7, () -> { if (t.isAlive() && !Foes.spared(t, o.p)) { t.setInvulnerableTime(0); t.hurtServer(lv, lv.damageSources().mobAttack(o.w), lit ? 7 : 14); } d.discard(); }); });
	}

	/** (body/Glue.beforeSend) you, a third of a second ago */
	public static void each(ServerLevel lv) {
		leave(lv);
		for (var e : HOMES.entrySet()) {
			Wolf w = e.getKey();
			if (w.level() == lv && !w.isRemoved()) {
				if (Shade.of(w) instanceof LivingEntity who && w.getNavigation().isDone()) {
					e.getValue().each(lv, w.position(), who.yBodyRot, Math.clamp(net.minecraft.util.Mth.wrapDegrees(who.getYHeadRot() - who.yBodyRot), -60, 60) * (float) Math.PI / 180, false, w.isOrderedToSit(), w.isPassenger());
					continue;
				}
				float aimHead = w.getYHeadRot();
				if (OWNER.get(w) instanceof UUID oid && lv.getServer().getPlayerList().getPlayer(oid) instanceof ServerPlayer op && op.level() == lv && op.distanceToSqr(w) <= 100 && !op.isSpectator()) {
					aimHead = (float) Math.toDegrees(Math.atan2(-(op.getX() - w.getX()), op.getZ() - w.getZ()));
				}
				e.getValue().each(lv, w.position(), w.yBodyRot, Math.clamp(net.minecraft.util.Mth.wrapDegrees(aimHead - w.yBodyRot), -60, 60) * (float) Math.PI / 180, false, w.isOrderedToSit(), w.isPassenger());
			}
		}
		for (Own o : ALL.values()) {
			if (o.w.level() != lv) continue;
			LivingEntity t = o.w.getTarget();
			boolean still = t == null && o.w.getDeltaMovement().horizontalDistanceSqr() < .001;
			// 8.2b: Turn head toward the player's actual position (not o.p.getYHeadRot() crosshair direction!)
			float toPlayer = (float) Math.toDegrees(Math.atan2(-(o.p.getX() - o.w.getX()), o.p.getZ() - o.w.getZ()));
			float desiredYaw = still && !o.p.isSpectator() ? toPlayer : o.w.getYHeadRot();
			float look = Math.clamp(net.minecraft.util.Mth.wrapDegrees(desiredYaw - o.w.yBodyRot), -60, 60) * (float) Math.PI / 180;
			o.u.each(lv, o.w.position(), o.w.yBodyRot, look, t != null && o.w.distanceTo(t) < 2.8 && Life.now % 4 == 0 && !o.u.belly.on(), o.w.isOrderedToSit() || o.w.isPassenger(), o.w.isPassenger());
		}
	}
	private static final java.util.Set<String> HELD = java.util.Set.of("weapon", "trident", "scythe", "mace", "spear", "harpoon", "wrench", "gun", "axe", "staff", "sword");
}
