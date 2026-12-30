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
	private static final class Shape { final List<Bit> bits = new java.util.ArrayList<>(); String eyes; int head; Vector3f shR = new Vector3f(.3f, 1.4f, 0), shL = new Vector3f(-.3f, 1.4f, 0); final Map<String, Vector3f> hip = new HashMap<>(); float tall = 1.8f; }
	private static Map<String, Shape> SHAPES;
	/** everybody's body, stood still: the Follower Dex's own (mod/dex_data.py) */
	private static Shape shape(String key) {
		if (SHAPES == null) { SHAPES = new HashMap<>(); try (var in = OwnShadow.class.getResourceAsStream("/assets/bmcompanion/dex.json"); var ey = OwnShadow.class.getResourceAsStream("/data/bmcompanion/eyes.json")) {
			var g = new com.google.gson.Gson(); var eyes = g.fromJson(new java.io.InputStreamReader(ey), com.google.gson.JsonObject.class).keySet(); for (var q : g.fromJson(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8), com.google.gson.JsonArray.class)) {
				var o = q.getAsJsonObject(); Shape h = new Shape(); float top = .2f, cx = 0, cz = 0; int n = 0; for (var e : o.getAsJsonArray("p")) { var b = e.getAsJsonObject(); if (!b.has("m") || !b.has("t") || !b.has("l")) continue; Bit k = new Bit(); k.model = b.get("m").getAsString().replace("bm:", ""); int u = k.model.indexOf('_'); k.role = u < 0 ? k.model : k.model.substring(u + 1); k.t = v3(b.getAsJsonArray("t")); k.s = v3(b.getAsJsonArray("s")); k.l = q4(b.getAsJsonArray("l")); k.r = b.has("r") ? q4(b.getAsJsonArray("r")) : new Quaternionf(); k.d = b.has("d") && b.get("d").getAsString().equals("fixed") ? net.minecraft.world.item.ItemDisplayContext.FIXED : net.minecraft.world.item.ItemDisplayContext.NONE; h.bits.add(k); top = Math.max(top, k.t.y); if (k.role.startsWith("body") || n == 0) { cx = k.t.x; cz = k.t.z; } n++; }
				float f = Math.min(1.62f, 1.62f / top); for (int i = 0; i < h.bits.size(); i++) { Bit k = h.bits.get(i); k.t.sub(cx, 0, cz).mul(f); k.s.mul(f); if (k.role.startsWith("armr")) h.shR = new Vector3f(k.t); if (k.role.startsWith("arml")) h.shL = new Vector3f(k.t); if (k.role.startsWith("leg")) h.hip.put(k.role.substring(3).replaceAll("_.*", ""), new Vector3f(k.t)); if (h.eyes == null && eyes.contains(k.model)) { h.eyes = k.model; h.head = i; } } h.tall = top * f + .35f; if (!h.bits.isEmpty() && h.bits.size() < 26) SHAPES.put(o.get("k").getAsString(), h);
			} } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the shadows' shapes", e); } }
		Shape h = SHAPES.get(key); return h != null ? h : SHAPES.get("emma");
	}
	private static Vector3f v3(com.google.gson.JsonArray a) { return new Vector3f(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat()); }
	private static Quaternionf q4(com.google.gson.JsonArray a) { return new Quaternionf(a.get(0).getAsFloat(), a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat()); }

	/** what runs off a shadow, and what it stands in (the enemy's too: life/Shadows) */
	static final class Drips {
		private final List<Display.ItemDisplay> d = new java.util.ArrayList<>(); private Display.ItemDisplay pool; private final int seed = Rooms.rnd(1000); private float wide = .2f;
		void each(ServerLevel lv, Vec3 at, float yaw, double tall, boolean going) {
			if (pool == null || pool.isRemoved()) { pool = Shadows.show(lv, at.add(0, .03, 0), "dsh_pool", .2f, seed % 360); ((DisplayAccess) pool).bm$setInterpolation(6); d.clear(); for (int i = 0; i < OFF.length; i++) d.add(Shadows.show(lv, at, "dsh_drip", .01f, 0)); }
			wide += ((going ? .55f : .95f) * (float) Math.max(.6, tall / 1.9) - wide) * .08f; pool.setPos(at.x, at.y + .03, at.z); if (Life.now % 5 == 0) Shadows.turn(pool, wide * (1 + .06f * (float) Math.sin(Life.now * .11)), new Quaternionf().rotateY(Life.now * .012f)); double r = Math.toRadians(yaw), c = Math.cos(r), s = Math.sin(r);
			for (int i = 0; i < d.size(); i++) { Display.ItemDisplay q = d.get(i); if (q.isRemoved()) continue; double[] o = OFF[i]; double x = o[0] * tall * .5, z = o[2] * tall * .5, y = o[1] * tall; float t = ((Life.now + seed + i * 37) % (46 + i * 9)) / (46f + i * 9), len = t < .82f ? .15f + t * 1.15f : Math.max(.05f, 1.1f - (t - .82f) * 6), k = (.42f + (i % 3) * .1f) * (float) Math.max(.7, tall / 1.9);
				q.setPos(at.x + c * x - s * z, at.y + y, at.z + s * x + c * z); if (Life.now % 2 == 0) { DisplayAccess a = (DisplayAccess) q; a.bm$setTransformation(new Transformation(new Vector3f(0, -.02f, 0), new Quaternionf(), new Vector3f(k * (1.1f - len * .3f), k * len * 1.5f, k * (1.1f - len * .3f)), new Quaternionf())); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0); }
				if (t >= .82f && t < .84f) lv.sendParticles(ParticleTypes.SQUID_INK, q.getX(), q.getY() - k * .6, q.getZ(), 1, .03, .02, .03, .01); }
			if (going && Life.now % 9 == 0) { Display.ItemDisplay left = Shadows.show(lv, at.add(0, .02, 0), "dsh_pool", .3f, Rooms.rnd(360)); for (int i = 1; i <= 12; i++) { int q = i; Duo.later(i * 3, () -> { if (q == 12) left.discard(); else Shadows.size(left, .3f * (1 - q / 12f)); }); } }                  // (it leaves some of itself behind, and that goes)
		}
		void gone() { for (Display q : d) q.discard(); if (pool != null) pool.discard(); d.clear(); pool = null; }
		private static final double[][] OFF = { { .34, .5, 0 }, { -.34, .46, .02 }, { .14, .36, .16 }, { -.16, .33, -.14 }, { .04, .7, -.2 }, { -.12, .84, .14 }, { .2, .6, .16 }, { .42, .3, .1 }, { -.4, .26, -.06 }, { .1, .8, .17 }, { -.24, .58, .15 }, { .02, .27, .2 } };
	}
	private static final class Own { ServerPlayer p; Wolf w; Display.ItemDisplay[] d; Display.ItemDisplay eyes; Shape h; final Drips drip = new Drips(); float phase, amp, crouch, swing; Vec3 was; int lance = Life.now + 100, born = Life.now; boolean calm; final java.util.ArrayDeque<boolean[]> late = new java.util.ArrayDeque<>(); }
	private static final Map<UUID, Own> ALL = new HashMap<>(); private static final Map<UUID, Integer> BACK = new HashMap<>();
	static void stopping() { from = null; for (Own o : List.copyOf(ALL.values())) gone(o, false); ALL.clear(); BACK.clear(); }

	private static ItemStack thing(String id, String name, int col, int n, String... lore) {
		ItemStack it = new ItemStack(Items.PAPER, n); it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", id)); it.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withColor(col).withItalic(false))); it.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lore).map(l -> (Component) Component.literal(l).withStyle(s -> s.withColor(0xA8A0B0).withItalic(false))).toList()));
		CompoundTag t = new CompoundTag(); t.putString("bm", id); it.set(DataComponents.CUSTOM_DATA, CustomData.of(t)); return it;
	}
	static ItemStack essence(int n) { return thing("shadow_essence", "Shadow Essence", 0xC03050, n, "What's left of a Dread Shadow. It's looking at you.", "Nine of them, used in the dark: your own shadow gets up."); }
	static ItemStack tether() { ItemStack it = thing("shadow_tether", "Shadow Tether", 0xE04060, 1, "Yours, wound on a spindle.", "Use: call your shadow, or let it go.", "Sneak + use: whose shape it takes, and whether it fights."); it.set(DataComponents.MAX_STACK_SIZE, 1); return it; }

	static void init() {
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.PASS; ItemStack it = p.getMainHandItem(); String id = ChaosGem.bmId(it); if (id == null) return InteractionResult.PASS;
			if (id.equals("shadow_essence")) { rite(p, it); return InteractionResult.SUCCESS; }
			if (!id.equals("shadow_tether")) return InteractionResult.PASS;
			if (p.isShiftKeyDown()) { page(p); return InteractionResult.SUCCESS; }
			if (ALL.get(p.getUUID()) instanceof Own o) { gone(o, true); return InteractionResult.SUCCESS; } int back = BACK.getOrDefault(p.getUUID(), 0); if (Life.now < back) { p.sendOverlayMessage(Component.literal("It's still gathering itself: " + (back - Life.now + 19) / 20 + "s").withColor(0xE04060)); return InteractionResult.SUCCESS; } call(p); return InteractionResult.SUCCESS;
		});
	}
	private static final class Known { java.util.LinkedHashSet<String> shapes = new java.util.LinkedHashSet<>(); String now = "emma"; boolean calm; }
	private static Map<String, Known> known = new HashMap<>(); private static MinecraftServer from; private static java.nio.file.Path file;
	private static Known of(ServerPlayer p) {
		MinecraftServer s = p.level().getServer(); if (from != s) { from = s; known = new HashMap<>(); file = s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve("bmcompanion_shadows.json"); try { if (java.nio.file.Files.exists(file)) { Map<String, Known> k = new com.google.gson.Gson().fromJson(java.nio.file.Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, Known>>() {}.getType()); if (k != null) known = k; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: bmcompanion_shadows.json", e); } }
		return known.computeIfAbsent(p.getStringUUID(), k -> new Known());
	}
	private static void save() { try { java.nio.file.Files.createDirectories(file.getParent()); java.nio.file.Files.writeString(file, new com.google.gson.Gson().toJson(known)); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: your shadow wasn't kept", e); } }
	/** (Shadows.fell) */
	static void beat(ServerPlayer p, String key) { Known k = of(p); if (k.shapes.add(key) && k.shapes.size() > 1) p.sendSystemMessage(Component.literal("Your shadow could stand like that one, now.").withColor(0xE04060).withStyle(s -> s.withItalic(true))); if (k.shapes.size() == 1) k.now = key; save(); }
	private static void page(ServerPlayer p) {
		Known k = of(p); var g = new net.blackmarket.companion.ui.Page("Your Shadow", 0xE04060).text("It takes the shape of any Dread Shadow you've put down.", 0xC8B0B8); g.button("It: " + (k.calm ? "only walks with you" : "fights"), k.calm ? 0xB0B0B0 : 0xFF7A8A, "Click to change it.", q -> { k.calm = !k.calm; save(); page(q); });
		for (String w : k.shapes) { String n = Roster.get(w) == null ? w : Roster.get(w).name; g.button((w.equals(k.now) ? "✔ " : "") + n, w.equals(k.now) ? 0xFFD0D8 : 0xA08A92, "Click to give it this shape.", q -> { k.now = w; save(); if (ALL.get(q.getUUID()) instanceof Own o) { gone(o, true); call(q); } page(q); }); } g.show(p, 2);
	}
	private static void rite(ServerPlayer p, ItemStack it) {
		ServerLevel lv = p.level(); if (it.getCount() < 9) { p.sendOverlayMessage(Component.literal("Nine of these, and it'd be enough. You have " + it.getCount() + ".").withColor(0xC03050)); return; } if (!Shadows.dark(lv, p.blockPosition())) { p.sendOverlayMessage(Component.literal("Not in the light. At night, or somewhere dark.").withColor(0xC03050)); return; }
		it.shrink(9); Vec3 c = p.position(); Shadows.snd(lv, c, "bind", 2, 1); Display.ItemDisplay r = Shadows.show(lv, c.add(0, .06, 0), "dsh_rift", .2f, p.getYRot()); for (int i = 1; i <= 14; i++) { int q = i; Duo.later(i, () -> Shadows.size(r, .2f + q * .13f)); }
		for (int i = 0; i < 50; i++) { int q = i; Duo.later(i, () -> { for (int j = 0; j < 9; j++) { double a = j * Math.PI * 2 / 9 + q * .09, k = 2.4 * (1 - q / 60.0); lv.sendParticles(new DustParticleOptions(j % 3 == 0 ? 0xFF1028 : 0x1A0610, 1.5f), c.x + Math.cos(a) * k, c.y + .2 + q * .035, c.z + Math.sin(a) * k, 1, 0, 0, 0, 0); } }); } p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false));
		Duo.later(52, () -> { r.discard(); lv.sendParticles(ParticleTypes.SCULK_SOUL, c.x, c.y + 1, c.z, 40, .4, .6, .4, .06); ItemStack t = tether(); if (!p.getInventory().add(t)) Life.give(p, t); p.sendSystemMessage(Component.literal("Your shadow stands up. It looks at you. It holds out the end of itself, and you take it.").withColor(0xE04060).withStyle(s -> s.withItalic(true))); call(p); });
	}
	private static void call(ServerPlayer p) {
		ServerLevel lv = p.level(); if (ALL.containsKey(p.getUUID())) return; Wolf w = EntityTypes.WOLF.create(lv, EntitySpawnReason.EVENT); if (w == null) return; double r = Math.toRadians(p.getYRot()); Vec3 at = p.position().add(Math.sin(r) * 1.4, 0, -Math.cos(r) * 1.4); if (!lv.noCollision(w, w.getDimensions(w.getPose()).makeBoundingBox(at))) at = p.position(); w.setPos(at.x, at.y, at.z); w.setYRot(p.getYRot());
		w.addTag(HOST); w.addTag("bm.ally"); w.addTag("bm.named"); w.tame(p); w.setPersistenceRequired(); w.setSilent(true); w.setInvisible(true); w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); w.setCustomName(Component.literal(p.getGameProfile().name() + "'s Shadow").withColor(0xE04060)); Shadows.set(w, Attributes.MAX_HEALTH, 160); w.setHealth(160); Shadows.set(w, Attributes.ATTACK_DAMAGE, 14); Shadows.set(w, Attributes.MOVEMENT_SPEED, .36); Shadows.set(w, Attributes.ARMOR, 10); Shadows.set(w, Attributes.FOLLOW_RANGE, 32); Shadows.set(w, Attributes.STEP_HEIGHT, 1.1); lv.addFreshEntity(w);
		Own o = new Own(); o.p = p; o.w = w; o.was = at; o.h = shape(of(p).now); ALL.put(p.getUUID(), o); o.d = new Display.ItemDisplay[o.h.bits.size()]; for (int i = 0; i < o.d.length; i++) { Bit b = o.h.bits.get(i); Display.ItemDisplay d = Shadows.show(lv, at, b.model, 1, 0); d.setItemTransform(b.d); ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(0, 0)); o.d[i] = d; } if (o.h.eyes != null) { o.eyes = Shadows.show(lv, at, "dsh_eyes_" + o.h.eyes, 1, 0); o.eyes.setItemTransform(o.h.bits.get(o.h.head).d); }
		Shadows.snd(lv, at, "rise", 1, 1.4); lv.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + .6, at.z, 26, .3, .6, .3, .02);
	}
	private static void gone(Own o, boolean seen) { ALL.remove(o.p.getUUID()); if (seen && o.w.level() instanceof ServerLevel lv) { lv.sendParticles(ParticleTypes.LARGE_SMOKE, o.w.getX(), o.w.getY() + .9, o.w.getZ(), 30, .25, .6, .25, .02); Shadows.snd(lv, o.w.position(), "whisper", 1, .9); } for (Display d : o.d) if (d != null) d.discard(); if (o.eyes != null) o.eyes.discard(); o.drip.gone(); if (!o.w.isRemoved()) o.w.discard(); }
	/** whose click it is: nobody's. (A tamed wolf sits when it's clicked) */
	static boolean mine(Entity e) { return e != null && e.entityTags().contains(HOST); }

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		for (Own o : List.copyOf(ALL.values())) {
			if (o.p.isRemoved() || o.p.hasDisconnected()) { gone(o, false); continue; } if (!o.w.isAlive() || o.w.isRemoved()) { BACK.put(o.p.getUUID(), Life.now + 3600); if (o.w.level() instanceof ServerLevel lv) Shadows.snd(lv, o.w.position(), "die", 1.2, 1.3); o.p.sendOverlayMessage(Component.literal("Your shadow's put out. Three minutes.").withColor(0xE04060)); gone(o, false); continue; }
			if (o.w.level() != o.p.level() || o.w.distanceTo(o.p) > 40) { ServerPlayer p = o.p; gone(o, false); if (p.isAlive() && !p.isSpectator()) call(p); continue; }
			ServerLevel lv = (ServerLevel) o.w.level(); Wolf w = o.w; if (w.isOrderedToSit()) { w.setOrderedToSit(false); w.setInSittingPose(false); } if (Life.now % 40 == 0) w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); boolean lit = lv.getMaxLocalRawBrightness(w.blockPosition()) > 11; if (Life.now % 20 == 0) { Shadows.set(w, Attributes.ATTACK_DAMAGE, lit ? 7 : 14); Shadows.set(w, Attributes.MOVEMENT_SPEED, lit ? .31 : .36); if (!lit && w.getHealth() < w.getMaxHealth()) w.heal(2); }
			boolean calm = of(o.p).calm; LivingEntity t = w.getTarget(); if (calm && t != null) { w.setTarget(null); t = null; } if (t != null && Foes.spared(t, o.p)) { w.setTarget(null); t = null; }
			if (!calm && t == null && Life.now % 10 == 0) { LivingEntity a = o.p.getLastHurtMob() != null && Life.now % 200 < 160 ? o.p.getLastHurtMob() : null; if (a == null) for (net.minecraft.world.entity.Mob m : lv.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, o.p.getBoundingBox().inflate(14), m -> m.isAlive() && m.getTarget() == o.p && !Foes.spared(m, o.p))) { a = m; break; } if (a != null && a.isAlive() && a.distanceTo(w) < 20 && !Foes.spared(a, o.p)) w.setTarget(a); }
			if (t != null && Life.now >= o.lance && t.distanceTo(w) < 18 && w.hasLineOfSight(t)) lance(lv, o, t, lit);
			if (Life.now % 3 == 0) { lv.sendParticles(ParticleTypes.SMOKE, w.getX(), w.getY() + .05, w.getZ(), 1, .2, .02, .2, .005); }
		}
	}
	private static void lance(ServerLevel lv, Own o, LivingEntity t, boolean lit) {
		o.lance = Life.now + 90 + Rooms.rnd(50); Vec3 a = o.w.position().add(0, 2.5, 0); Display.ItemDisplay d = Shadows.show(lv, a, "dsh_lance", .1f, 0); Shadows.snd(lv, a, "draw", .8, 1.2); for (int i = 1; i <= 10; i++) { int q = i; Duo.later(i, () -> { if (t.isAlive()) Shadows.turn(d, q * .08f, Shadows.aim(t.position().add(0, t.getBbHeight() * .5, 0).subtract(d.position()))); }); }
		Duo.later(12, () -> { if (!t.isAlive() || t.level() != lv) { d.discard(); return; } Shadows.snd(lv, a, "lance", .9, 1.1); Vec3 b = t.position().add(0, t.getBbHeight() * .5, 0); for (int i = 1; i <= 6; i++) { double u = i / 6.0; Duo.later(i, () -> { Vec3 v = a.lerp(b, u); d.setPos(v.x, v.y, v.z); lv.sendParticles(new DustParticleOptions(0xFF1028, 1f), v.x, v.y, v.z, 3, .05, .05, .05, 0); }); } Duo.later(7, () -> { if (t.isAlive() && !Foes.spared(t, o.p)) { t.setInvulnerableTime(0); t.hurtServer(lv, lv.damageSources().mobAttack(o.w), lit ? 7 : 14); } d.discard(); }); });
	}

	/** (body/Glue.beforeSend) you, a third of a second ago */
	public static void each(ServerLevel lv) {
		for (Own o : ALL.values()) {
			if (o.w.level() != lv) continue; Vec3 at = o.w.position(); double v = at.subtract(o.was).multiply(1, 0, 1).length(); o.was = at; boolean moving = v > .015; o.amp += ((moving ? Math.min(1, (float) (v / .2)) : 0) - o.amp) * .35f; o.phase += (float) Math.min(.9, v * 3.4);
			LivingEntity t = o.w.getTarget(); if (t != null && o.w.distanceTo(t) < 2.8 && o.swing <= 0 && Life.now % 4 == 0) o.swing = 1; o.swing = Math.max(0, o.swing - .12f); boolean hit = o.swing > 0;
			float D = (float) Math.PI / 180, look = Math.clamp(net.minecraft.util.Mth.wrapDegrees((t == null && !moving ? o.p.getYHeadRot() : o.w.getYHeadRot()) - o.w.yBodyRot), -60, 60) * D, sw = (float) Math.sin(o.phase) * o.amp, arm = hit ? -(float) Math.sin((1 - o.swing) * Math.PI) * 2f : 0, slump = .16f + .05f * (float) Math.sin(Life.now * .05), sway = .05f * (float) Math.sin(Life.now * .037), lift = .05f + .04f * (float) Math.sin(Life.now * .07);
			Quaternionf turn = new Quaternionf().rotationY(-o.w.yBodyRot * D); Vector3f hips = new Vector3f(0, o.h.tall * .42f, 0); Quaternionf bend = new Quaternionf().rotateX(slump).rotateZ(sway); Transformation head = null;
			for (int i = 0; i < o.d.length; i++) {
				Display.ItemDisplay d = o.d[i]; if (d == null || d.isRemoved()) continue; Bit b = o.h.bits.get(i); Vector3f q = new Vector3f(b.t); Quaternionf l = new Quaternionf(b.l); String n = b.role; boolean leg = n.startsWith("leg") || n.startsWith("shin") || n.startsWith("foot");
				if (leg) { boolean right = n.replaceAll("_.*", "").endsWith("r"), back = n.contains("b") && (n.startsWith("legb") || n.startsWith("shinb") || n.startsWith("footb")); String side = n.replaceFirst("^(leg|shin|foot)", "").replaceAll("_.*", ""); Vector3f h = o.h.hip.getOrDefault(side, q); Quaternionf s = new Quaternionf().rotateX((right != back ? 1 : -1) * sw * .8f); q = s.transform(new Vector3f(q).sub(h)).add(h); l = s.mul(l); }
				else {
					boolean ar = n.startsWith("armr") || n.startsWith("forer") || n.startsWith("handr") || n.startsWith("fistr") || HELD.contains(n.replaceAll("_.*", "")), al = n.startsWith("arml") || n.startsWith("forel") || n.startsWith("handl") || n.startsWith("fistl");
					if (ar || al) { Vector3f h = ar ? o.h.shR : o.h.shL; Quaternionf s = new Quaternionf().rotateX((ar ? -1 : 1) * sw * .6f - .22f + (ar ? arm : arm * .3f)).rotateZ((ar ? -1 : 1) * .1f); q = s.transform(new Vector3f(q).sub(h)).add(h); l = s.mul(l); }
					if (n.startsWith("head") || n.startsWith("hat") || n.startsWith("jaw") || n.startsWith("eyes")) { Quaternionf s = new Quaternionf().rotateY(-look).rotateX(-slump * .6f).rotateZ(.14f * (float) Math.sin(Life.now * .023)); Vector3f h = o.h.bits.get(o.h.head).t; q = s.transform(new Vector3f(q).sub(h)).add(h); l = s.mul(l); }
					q = bend.transform(new Vector3f(q).sub(hips)).add(hips); l = new Quaternionf(bend).mul(l); }
				q.add(0, lift, 0); turn.transform(q); Transformation x = new Transformation(q, new Quaternionf(turn).mul(l), new Vector3f(b.s), new Quaternionf(b.r)); if (i == o.h.head) head = x; d.setPos(at.x, at.y, at.z); DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(x); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0);
			}
			if (o.eyes != null && head != null) { o.eyes.setPos(at.x, at.y, at.z); DisplayAccess a = (DisplayAccess) o.eyes; a.bm$setTransformation(head); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0); }
			o.drip.each(lv, at, o.w.yBodyRot, o.h.tall, moving);
		}
	}
	private static final java.util.Set<String> HELD = java.util.Set.of("weapon", "trident", "scythe", "mace", "spear", "harpoon", "wrench", "gun", "axe", "staff", "sword");
}
