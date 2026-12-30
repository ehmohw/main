package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 6.5: DREAD SHADOWS. The owner: "Y'know Dark Link? You could add dread shadows - dark, shadowy versions of your most powerful followers that can appear at night or in caves in low light (hard mode), targeting the follower they've copied and doing extra damage to them. They spawn with champion minions." And: "Dread shadows
 * should be hard. And menacing. With really cool ranged/choreographed attacks that play out both beautifully and menacingly (with effects, custom sound effects, etc). They have their weaknesses (crosses, holy weapons)... but still very strong. They also spawn with a dread mire. Red, glowing eyes, strong against followers (even
 * tier 3) ... They drop shadow essence. Enough of it can spawn your own shadow (life/OwnShadow) ... they are all the more eager to fight a player using Apophiss' crown or final boss armor/tools."
 * It IS that follower: every part of its body, whatever it has on, with no light on any of it (what glows of its own still does), doing what the real one does, half a second late; red eyes where its eyes are; smoke where its feet would be. (shadow_art.py: what it fights with, and its sounds.)
 *   LANCES five of them, drawn out of the air behind it, and sent one by one.   WALTZ three crescents, each with a step between them to stand in.   CLAWS a ring on the ground, and then a hand.
 *   MIRRORS four more of it, round whoever it's after; each goes through in turn, and the real one's last.   THE BLACK SUN up it goes; everything leans in; then it lets go. Stand behind something.
 *   Under six tenths of its health it knows the last two; under three it doesn't rest between. Every blow's shown before it lands.
 *   Weak to: anything holy (it's of the Dread, bm.dread: the pack's own holy bane; here a holy blow stops whatever it was doing), a Golden Cross within twelve blocks (it can do nothing but back away, and burns), and light.
 *   Two or three champions, and a Dread Mire. Hard mode only, for followers with at least one of Ava's honors; once in a good while, twice as often for whoever wears a boss's crown or armor, and then it's after you as well.
 * Nothing of it's saved: it's gone at a stop, and at dawn. /bmcompanion switch dreadshadows; /bmcompanion town shadow (operators).
 */
public final class Shadows {
	private Shadows() {}
	public static final String HOST = "bm.zqhost", PART = "bm.zq_p";
	private static final class Beat { final Map<Integer, Object[]> at = new HashMap<>(); }
	private static final class Sh {
		Mob host; TamableAnimal of; ServerPlayer p; final Map<Integer, Display.ItemDisplay> parts = new HashMap<>(); final Deque<Beat> film = new ArrayDeque<>(); ServerBossEvent bar; int born = Life.now, blow = Life.now + 40, lunge = Life.now + 120, n, lost; String name = ""; double tall = 1.8; boolean going, eager, crossed, kept, seen; int seq, busy, last = -1, second, maw = Life.now + 300; Display.ItemDisplay eyes; int head = -1; String eye = ""; LivingEntity prey; final List<Mob> crew = new ArrayList<>(); final List<Display> held = new ArrayList<>(); int stun; final OwnShadow.Drips drip = new OwnShadow.Drips(); final OwnShadow.Belly belly = new OwnShadow.Belly(); OwnShadow.Puppet pup; Display.ItemDisplay trunk; String trunkOf = ""; Vec3 stood = Vec3.ZERO; String as = ""; OwnShadow.Belly belly() { return pup != null ? pup.belly : belly; }
	}
	private static final List<Sh> ALL = new ArrayList<>();
	private static final Map<UUID, Integer> NEXT = new HashMap<>();
	static final boolean LIVE = true;
	private static final int LATE = 10;
	static void stopping() { for (Display d : THINGS) d.discard(); THINGS.clear(); for (Sh s : List.copyOf(ALL)) end(s, false); ALL.clear(); NEXT.clear(); }

	static int score(MinecraftServer s, String who, String obj) { var o = s.getScoreboard().getObjective(obj); var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(who), o); return i == null ? 0 : i.value(); }
	static boolean hard(MinecraftServer s) { return score(s, "#hard", "bm.cfg") == 1; }
	/** how far Ava's honored this one: 0 to 3 */
	static int tier(ServerPlayer p, String key) {
		var sb = p.level().getServer().getScoreboard(); var o = sb.getObjective("bm.hn_" + key); var i = o == null ? null : sb.getPlayerScoreInfo(p, o); if (i == null) return 0; int d = Math.floorMod(i.value(), 1000), lo = Math.min(d / 100, Math.min(d / 10 % 10, d % 10)); return lo >= 5 ? 3 : lo >= 4 ? 2 : lo >= 2 ? 1 : 0;
	}
	/** the strongest you've got out with you */
	static Life.S best(ServerPlayer p) {
		Life.S b = null; double bd = -1;
		for (Life.S st : Life.crew(p)) { if (st.r.key.equals("sovereign") || !st.f.isAlive() || st.f.isInvulnerable() || st.f.level() != p.level() || st.f.distanceTo(p) > 28 || !(Bodies.of(st.f) instanceof Bodies.Body)) continue; int t = tier(p, st.r.key); if (t < 1) continue; double v = t * 1000 + st.f.getMaxHealth() + 6 * st.f.getAttributeValue(Attributes.ATTACK_DAMAGE) + Rooms.rnd(12); if (v > bd) { bd = v; b = st; } }
		return b;
	}
	/** somewhere a thing like that could be: dark, and wild */
	static boolean dark(ServerLevel lv, BlockPos b) { boolean over = lv.dimension() == net.minecraft.world.level.Level.OVERWORLD; if (!over && lv.dimension() != net.minecraft.world.level.Level.NETHER && lv.dimension() != net.minecraft.world.level.Level.END) return false; if (lv.getBrightness(LightLayer.BLOCK, b) > 5) return false; return !over || lv.getBrightness(LightLayer.SKY, b) < 4 || lv.isDarkOutside(); }

	/** what'd draw one: a boss's crown on your head, or its armor, or what it fought with */
	static boolean bait(ServerPlayer p) { for (net.minecraft.world.entity.EquipmentSlot e : net.minecraft.world.entity.EquipmentSlot.values()) { String id = ChaosGem.bmId(p.getItemBySlot(e)); if (id != null && (id.startsWith("apo") || id.startsWith("dread_") || id.startsWith("hollow_") || id.contains("sovereign") || id.contains("unbound") || id.equals("admiral_crown"))) return true; } return false; }
	/** (Life, each second, for each of you) */
	static void look(MinecraftServer s, ServerPlayer p) {
		if (!LIVE || p.isSpectator() || p.isCreative() || !hard(s) || score(s, "#sw_shadow", "bm.cfg") == 1 || !(p.level() instanceof ServerLevel lv) || lv.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) return;
		int at = NEXT.computeIfAbsent(p.getUUID(), k -> Life.now + 5000 + Rooms.rnd(7000)); if (Life.now < at) return;
		if (!dark(lv, p.blockPosition()) || ALL.stream().anyMatch(x -> x.p == p) || Hunters.on(p) || Chatter.hushed(p) || p.isPassenger()) { NEXT.put(p.getUUID(), Life.now + 200); return; }
		Life.S st = best(p); if (st == null) { NEXT.put(p.getUUID(), Life.now + 1200); return; }
		NEXT.put(p.getUUID(), Life.now + (rise(p, st) ? bait(p) ? 9000 + Rooms.rnd(9000) : 17000 + Rooms.rnd(15000) : 400));
	}
	/** a bit of floor, out of the light, some way off */
	static Vec3 spot(ServerLevel lv, ServerPlayer p, double near, double far, boolean must) {
		for (int i = 0; i < 60; i++) {
			double a = Rooms.rnd(628) / 100.0, r = near + Rooms.rnd(100) / 100.0 * (far - near); BlockPos q = BlockPos.containing(p.getX() + Math.cos(a) * r, p.getY() + 4, p.getZ() + Math.sin(a) * r);
			for (int y = 0; y < 10; y++) { BlockPos b = q.below(y); if (!lv.isLoaded(b)) break; if (lv.getBlockState(b.below()).isFaceSturdy(lv, b.below(), net.minecraft.core.Direction.UP) && lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty() && lv.getFluidState(b).isEmpty() && (!must || dark(lv, b))) return Vec3.atBottomCenterOf(b); }
		}
		return null;
	}

	/** whose shape it's come in: the strongest you've got with you; or, half the time, anybody you've ever had, and any form of theirs (the owner: "they don't have to choose a form based off of your active followers, either. They can choose from any follower you've recruited"). "": the first */
	private static String as(ServerPlayer p, Life.S st) { if (!Life.chance(.5)) return ""; List<String> l = new ArrayList<>(OwnShadow.could(p)); l.remove(st.r.key); l.removeIf(k -> SMALL.contains(k)); return l.isEmpty() ? "" : l.get(Rooms.rnd(l.size())); }
	private static final java.util.Set<String> SMALL = java.util.Set.of("cursor", "speech", "eraser", "inkblot", "sapling", "cake", "spawner", "frog", "batty", "don", "wil");
	/** and who isn't frightened of it (the owner: "Lightbringer is one of the few followers not afraid.") */
	static final java.util.Set<String> BRAVE = java.util.Set.of("lightbringer", "axiom", "omega", "sovereign", "leo");
	/** up out of the ground */
	static boolean rise(ServerPlayer p, Life.S st) {
		if (!(p.level() instanceof ServerLevel lv) || !(Bodies.of(st.f) instanceof Bodies.Body body)) return false; Vec3 at = spot(lv, p, 7, 14, true); if (at == null) at = spot(lv, p, 6, 14, false); if (at == null) return false;
		Mob h = EntityTypes.HUSK.create(lv, EntitySpawnReason.EVENT); if (h == null) return false; int tier = Math.max(1, tier(p, st.r.key)); Sh x = new Sh(); x.host = h; x.of = st.f; x.p = p; x.name = st.r.name;
		h.setPos(at.x, at.y, at.z); h.setYRot((float) Math.toDegrees(Math.atan2(-(p.getX() - at.x), p.getZ() - at.z))); h.addTag(HOST); h.addTag("bm.seen"); h.addTag("bm.elite"); h.setPersistenceRequired(); h.setSilent(true); h.setCanPickUpLoot(false); h.setDropChance(net.minecraft.world.entity.EquipmentSlot.MAINHAND, 0);
		h.setCustomName(Component.literal("Dread Shadow of " + (x.name.startsWith("The ") ? "the " + x.name.substring(4) : x.name)).withColor(0xB01838)); h.setCustomNameVisible(false);
		double hp = Math.min(1300, 260 + 120 * tier + st.f.getMaxHealth() * 1.4); set(h, Attributes.MAX_HEALTH, hp); h.setHealth((float) hp); set(h, Attributes.ATTACK_DAMAGE, 6 + 3 * tier); set(h, Attributes.MOVEMENT_SPEED, .3); set(h, Attributes.FOLLOW_RANGE, 48); set(h, Attributes.KNOCKBACK_RESISTANCE, .6); set(h, Attributes.ARMOR, 4 + 3 * tier); set(h, Attributes.STEP_HEIGHT, 1.2); set(h, Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0);
		var sc = h.getAttribute(Attributes.SCALE); if (sc != null) sc.setBaseValue(Math.clamp(st.f.getBbHeight() / 1.95 * (Grip.mega(st.f) ? 1.6 : 1), .5, 2.6)); h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); h.setInvisible(true);
		var u = body.bounds(); x.tall = Math.clamp(u.maxY - st.f.getY(), .8, 6); lv.addFreshEntity(h); h.setTarget(st.f); String as = as(p, st); if (as.isEmpty()) { film(x); dress(lv, x); } else { x.as = as; x.pup = new OwnShadow.Puppet(lv, p, as, at); x.name = OwnShadow.label(as); h.setCustomName(Component.literal("Dread Shadow of " + (x.name.startsWith("The ") ? "the " + x.name.substring(4) : x.name)).withColor(0xB01838)); }
		x.bar = new ServerBossEvent(UUID.randomUUID(), h.getCustomName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_6); x.bar.setDarkenScreen(true); ALL.add(x);
		// its champions: a skeleton and a zombie; and a third by the third honor
		String[] who = { "zombie", "skeleton", "spider" }; for (int i = 0; i < (tier >= 3 ? 3 : 2); i++) { int q = i; Vec3 c = at; Duo.later(24 + i * 10, () -> { if (x.host.isAlive()) crew(lv, x, who[q], c.add(Math.cos(q * 2.1) * 2.4, 0, Math.sin(q * 2.1) * 2.4)); }); }
		x.eager = bait(p); x.busy = Life.now + 60; h.addTag("bm.dread"); Vec3 at0 = at; Display.ItemDisplay rift = show(lv, at.add(0, .06, 0), "dsh_rift", .2f, 0); for (int i = 1; i <= 12; i++) { int q = i; Duo.later(i, () -> size(rift, .2f + q * .16f)); } for (int i = 0; i < 12; i++) { int q = i; Duo.later(50 + i, () -> size(rift, 2.1f - q * .17f)); } Duo.later(64, rift::discard);
		Duo.later(40, () -> { if (x.host.isAlive()) { Vec3 m = spot(lv, p, 7, 13, false); if (m != null && Present0(lv, m)) run(lv, m, "function bm:p246/spawn"); } });       // (and a Mire, somewhere near)
		for (int i = 0; i < 24; i++) { int q = i; Vec3 c = at; Duo.later(i, () -> { for (int j = 0; j < 6; j++) { double a = q * .5 + j * Math.PI / 3, r = 1.9 - q * .06; lv.sendParticles(ParticleTypes.LARGE_SMOKE, c.x + Math.cos(a) * r, c.y + q * .05, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); lv.sendParticles(new DustParticleOptions(0x2A0410, 2.2f), c.x + Math.cos(a) * r, c.y + .1 + q * .07, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } }); }
		snd(lv, at, "rise", 2, 1); Duo.later(50, () -> snd(lv, at0, "whisper", 1.6, 1)); p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 70, 0, false, false));
		p.sendSystemMessage(Component.literal("Something gets up out of the dark. It has " + x.name + "'s shape.").withColor(0xB01838).withStyle(z -> z.withItalic(true)));
		Life.face(st.f, st.r, BRAVE.contains(st.r.key) ? "serious" : "surprised", 60); others(p, x, st); Duo.later(30, () -> { if (st.f.isAlive() && x.host.isAlive()) Words.say(p, st.f, Dangers.word(st.r.key, "ds.me"), Chatter.Kind.URGENT, BRAVE.contains(st.r.key) ? "serious" : "panic", BRAVE.contains(st.r.key) ? "point" : "flinch"); });
		return true;
	}
	private static boolean Present0(ServerLevel lv, Vec3 at) { return lv.getEntitiesOfClass(Entity.class, new AABB(at, at).inflate(48), e -> e.entityTags().contains("bm.mire")).isEmpty(); }
	static void snd(ServerLevel lv, Vec3 at, String s, double v, double pi) { run(lv, at, String.format(java.util.Locale.ROOT, "playsound bmcompanion:shadow.%s hostile @a[distance=..48] ~ ~ ~ %.2f %.2f", s, v, pi)); }
	private static final org.joml.Quaternionf NO = new org.joml.Quaternionf();
	/** one of its things (shadow_art.py), set down in the air; its yaw's its way */
	static Display.ItemDisplay show(ServerLevel lv, Vec3 at, String model, float k, float yaw) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT); net.minecraft.world.item.ItemStack it = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER); it.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", model));
		d.setPos(at.x, at.y, at.z); d.setYRot(yaw); d.setItemStack(it); d.addTag("bm.hput"); d.addTag(PART); DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(new Transformation(new org.joml.Vector3f(), NO, new org.joml.Vector3f(k), NO)); a.bm$setGlide(2); a.bm$setView(3); lv.addFreshEntity(d); THINGS.add(d); return d;
	}
	private static final List<Display> THINGS = new ArrayList<>();
	static void size(Display d, float k) { turn(d, k, NO); }
	static void turn(Display d, float k, org.joml.Quaternionf q) { if (d.isRemoved()) return; DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(new Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(q), new org.joml.Vector3f(k), NO)); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0); }
	/** pointed: its -z at there */
	static org.joml.Quaternionf aim(Vec3 way) { Vec3 w = way.normalize(); return new org.joml.Quaternionf().rotationTo(new org.joml.Vector3f(0, 0, -1), new org.joml.Vector3f((float) w.x, (float) w.y, (float) w.z)); }
	private static void crew(ServerLevel lv, Sh x, String kind, Vec3 at) {
		Vec3 c = at; if (!lv.getBlockState(BlockPos.containing(c)).getCollisionShape(lv, BlockPos.containing(c)).isEmpty()) c = x.host.position(); String t = "bm.zqnew";
		run(lv, c, "summon minecraft:" + kind + " ~ ~ ~ {Tags:[\"" + t + "\",\"bm.seen\"],PersistenceRequired:1b}"); for (Mob m : lv.getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(3), e -> e.entityTags().contains(t))) { m.removeTag(t); m.addTag("bm.zqcrew"); x.crew.add(m); runAs(m, "function bm:mobs/champion/" + kind); m.setTarget(Rooms.rnd(2) == 0 ? x.of : x.p); }
		run(lv, c, "particle minecraft:sculk_soul ~ ~0.6 ~ 0.4 0.5 0.4 0.03 16"); run(lv, c, "playsound minecraft:entity.zombie_villager.converted hostile @a[distance=..24] ~ ~ ~ 0.4 0.6");
	}
	static void set(LivingEntity e, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> a, double v) { var i = e.getAttribute(a); if (i != null) i.setBaseValue(v); }
	static void run(ServerLevel lv, Vec3 at, String c) { lv.getServer().getCommands().performPrefixedCommand(lv.getServer().createCommandSourceStack().withSuppressedOutput(), String.format(java.util.Locale.ROOT, "execute in %s positioned %.3f %.3f %.3f run %s", lv.dimension().identifier(), at.x, at.y, at.z, c)); }
	static void runAs(Entity e, String c) { if (e.level() instanceof ServerLevel lv) lv.getServer().getCommands().performPrefixedCommand(lv.getServer().createCommandSourceStack().withSuppressedOutput(), "execute as " + e.getStringUUID() + " at @s run " + c); }

	// ================================================================ its body: the other one's, half a second ago
	private static final Map<String, String> TWIN = new HashMap<>();
	/** a part of somebody -> the same part of a shadow (shadow_art.skins): the shape and nothing else; "" if it's not got one, and then it's left out */
	static String twin(String m) {
		return TWIN.computeIfAbsent(m, k -> { String q = k.replaceFirst("^(fit|fitl)_[a-z0-9]+_", "").replaceFirst("^(relax|suit|casual|waist|bare|unshod|shoe|sandal|flip|lace|slipper|sock|long|stripe|fuzzy|holey|stirrup|snow|rain|trek|pj|polish)_", ""); for (String t : new String[] { k, q }) for (String w = t; w.length() > 3; w = w.substring(0, w.lastIndexOf('_'))) { if (Seat.has("dsk_" + w)) return "dsk_" + w; if (w.lastIndexOf('_') < 2) break; } return ""; });
	}
	static net.minecraft.world.item.ItemStack dark(net.minecraft.world.item.ItemStack it) { var m = it.get(net.minecraft.core.component.DataComponents.ITEM_MODEL); String t = m == null ? "" : twin(m.getPath()); if (t.isEmpty()) return net.minecraft.world.item.ItemStack.EMPTY; net.minecraft.world.item.ItemStack q = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.PAPER); q.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", t)); return q; }
	private static void film(Sh x) {
		if (!(Bodies.of(x.of) instanceof Bodies.Body b)) return; Beat f = new Beat(); Vec3 o = x.of.position(); double r = Math.toRadians(x.of.yBodyRot), c = Math.cos(r), s = Math.sin(r);
		for (Display d : b.parts) if (d instanceof Display.ItemDisplay i && !d.isRemoved()) { Vec3 q = d.position().subtract(o); f.at.put(d.getId(), new Object[] { new Vec3(c * q.x + s * q.z, q.y, -s * q.x + c * q.z), d.getYRot() - x.of.yBodyRot, DisplayAccess.bm$transformation(d.getEntityData()), i.getItemStack().copy(), i.getItemTransform() }); }
		x.film.addLast(f); while (x.film.size() > LATE) x.film.removeFirst();
	}
	private static void dress(ServerLevel lv, Sh x) {
		Beat f = x.film.peekFirst(); if (f == null) return; Vec3 o = x.host.position(); double r = Math.toRadians(x.host.yBodyRot), c = Math.cos(r), s = Math.sin(r); boolean more = false;
		for (var e : f.at.entrySet()) {
			Object[] v = e.getValue(); Vec3 q = (Vec3) v[0]; Display.ItemDisplay d = x.parts.get(e.getKey()); Vec3 to = o.add(c * q.x - s * q.z, q.y, s * q.x + c * q.z); float yr = x.host.yBodyRot + (Float) v[1]; Transformation t = (Transformation) v[2]; net.minecraft.world.item.ItemStack it = dark((net.minecraft.world.item.ItemStack) v[3]);
			if (d != null && x.trunk != d && x.trunkOf.isEmpty() && ((net.minecraft.world.item.ItemStack) v[3]).get(net.minecraft.core.component.DataComponents.ITEM_MODEL) instanceof net.minecraft.resources.Identifier id && OwnShadow.Belly.of(id.getPath()) != null) { x.trunk = d; x.trunkOf = id.getPath(); }
			if (d == null || d.isRemoved()) {
				d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT); if (d == null) continue; d.setPos(to.x, to.y, to.z); d.setYRot(yr); d.setItemStack(it); d.setItemTransform((net.minecraft.world.item.ItemDisplayContext) v[4]); DisplayAccess a = (DisplayAccess) d; a.bm$setBrightness(new net.minecraft.util.Brightness(0, 0)); a.bm$setTransformation(t); a.bm$setGlide(2); a.bm$setInterpolation(3); d.addTag(PART); d.addTag("bm.td"); lv.addFreshEntity(d); x.parts.put(e.getKey(), d); more = true; continue;
			}
			d.setPos(to.x, to.y, to.z); d.setYRot(yr); if (!net.minecraft.world.item.ItemStack.matches(d.getItemStack(), it)) d.setItemStack(it);
			Transformation was = DisplayAccess.bm$transformation(d.getEntityData()); if (!was.translation().equals(t.translation()) || !was.leftRotation().equals(t.leftRotation()) || !was.scale().equals(t.scale()) || !was.rightRotation().equals(t.rightRotation())) { DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(t); a.bm$setInterpolation(3); a.bm$setInterpolationDelay(0); }
		}
		look(lv, x, f);
		if (f.at.isEmpty()) return; x.parts.entrySet().removeIf(e -> { if (f.at.containsKey(e.getKey())) return false; e.getValue().discard(); return true; }); if (more) Bodies.soon();
	}
	/** its eyes: on whichever of its parts has any (data/bmcompanion/eyes.json), and put just as that one is */
	private static java.util.Set<String> EYES;
	private static void look(ServerLevel lv, Sh x, Beat f) {
		if (EYES == null) { EYES = new java.util.HashSet<>(); try (var in = Shadows.class.getResourceAsStream("/data/bmcompanion/eyes.json")) { EYES.addAll(new com.google.gson.Gson().fromJson(new java.io.InputStreamReader(in), com.google.gson.JsonObject.class).keySet()); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: eyes.json", e); } }
		for (var e : f.at.entrySet()) {
			var m = ((net.minecraft.world.item.ItemStack) e.getValue()[3]).get(net.minecraft.core.component.DataComponents.ITEM_MODEL); if (m == null) continue; String k = m.getPath(); while (!EYES.contains(k) && k.lastIndexOf('_') > 3) k = k.substring(0, k.lastIndexOf('_')); if (!EYES.contains(k)) continue; Display.ItemDisplay on = x.parts.get(e.getKey()); if (on == null) return;
			if (x.eyes == null || x.eyes.isRemoved()) { x.eyes = show(lv, on.position(), "dsh_eyes_" + k, 1, 0); x.eyes.setItemTransform((net.minecraft.world.item.ItemDisplayContext) e.getValue()[4]); ((DisplayAccess) x.eyes).bm$setInterpolation(3); x.eye = k; }
			else if (!x.eye.equals(k)) { net.minecraft.world.item.ItemStack it = x.eyes.getItemStack().copy(); it.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "dsh_eyes_" + k)); x.eyes.setItemStack(it); x.eye = k; }
			x.eyes.setPos(on.getX(), on.getY(), on.getZ()); x.eyes.setYRot(on.getYRot()); Transformation t = (Transformation) e.getValue()[2], was = DisplayAccess.bm$transformation(x.eyes.getEntityData()); if (!was.translation().equals(t.translation()) || !was.leftRotation().equals(t.leftRotation()) || !was.scale().equals(t.scale())) { DisplayAccess a = (DisplayAccess) x.eyes; a.bm$setTransformation(t); a.bm$setInterpolation(3); a.bm$setInterpolationDelay(0); } return;
		}
	}
	/** (body/Glue.beforeSend) */
	public static void each(ServerLevel lv) { for (Sh x : ALL) if (x.host.level() == lv && x.host.isAlive()) { if (x.pup != null) { LivingEntity t = x.host.getTarget(); x.pup.each(lv, x.host.position(), x.host.yBodyRot, Math.clamp(net.minecraft.util.Mth.wrapDegrees(x.host.getYHeadRot() - x.host.yBodyRot), -60, 60) * (float) Math.PI / 180, Life.now < x.blow && x.blow - Life.now > 16 && t != null); x.tall = x.pup.tall(); continue; } if (x.of.isAlive() && x.of.level() == lv) film(x); dress(lv, x); if (x.belly.on() && x.trunk != null && !x.trunk.isRemoved()) x.belly.each(lv, x.trunk, x.trunkOf); else x.belly.gone(); Vec3 at = x.host.position(); x.drip.each(lv, at, x.host.yBodyRot, x.tall, at.distanceToSqr(x.stood) > .003); x.stood = at; } }

	// ================================================================ what it does
	/** (Life, every tick) */
	static void tick(MinecraftServer s) { if (Life.now % 40 == 0) THINGS.removeIf(Entity::isRemoved); for (Sh x : List.copyOf(ALL)) try { one(x); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a Dread Shadow", e); end(x, false); } }
	private static void one(Sh x) {
		Mob h = x.host; if (!(h.level() instanceof ServerLevel lv)) { end(x, false); return; }
		if (h.isRemoved() || !h.isAlive()) { fell(lv, x); return; }
		boolean there = x.of.isAlive() && !x.of.isRemoved() && x.of.level() == lv && x.of.distanceTo(h) < 56 && !x.p.isRemoved() && x.p.level() == lv; x.lost = there ? 0 : x.lost + 1;
		if (x.lost > 100 || Life.now - x.born > 7200 || lv.dimension() == net.minecraft.world.level.Level.OVERWORLD && lv.getBrightness(LightLayer.SKY, h.blockPosition()) > 9 && !lv.isDarkOutside()) { end(x, true); return; }
		if (Life.now % 20 == 0) { h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); h.setRemainingFireTicks(0); }
		x.bar.setProgress(Math.clamp(h.getHealth() / h.getMaxHealth(), 0, 1)); if (Life.now % 10 == 0) { for (ServerPlayer q : lv.players()) if (x.seen && q.distanceTo(h) < 48) x.bar.addPlayer(q); else x.bar.removePlayer(q); } /* (6.6: it's there from when it's seen you, as the music is) */
		// (6.5b, the owner: "their own tense battle music that kicks in when they first see/target you (not simply when you're near them)": up out of the ground, after one of yours or you, and it can see you)
		if (!x.seen && Life.now - x.born > 44 && h.getTarget() != null && x.p.isAlive() && h.distanceTo(x.p) < 32 && h.hasLineOfSight(x.p)) { x.seen = true; x.bar.addPlayer(x.p); music(lv, x, true); } if (x.seen && Life.now % 20 == 0) music(lv, x, true);
		int light = lv.getBrightness(LightLayer.BLOCK, h.blockPosition()); boolean lit = light > 7;
		// smoke where its feet would be; two red points; and it burns in the light
		if (Life.now % 2 == 0) {
			lv.sendParticles(ParticleTypes.SMOKE, h.getX(), h.getY() + .1, h.getZ(), 5, .3, .06, .3, .01); lv.sendParticles(new DustParticleOptions(0x12040A, 1.9f), h.getX(), h.getY() + .15, h.getZ(), 4, .32, .08, .32, 0); if (x.eyes == null) { double r = Math.toRadians(h.yBodyRot), fx = -Math.sin(r), fz = Math.cos(r), y = h.getY() + x.tall * .84, k = Math.min(.42, x.tall * .17); for (int m = -1; m <= 1; m += 2) lv.sendParticles(new DustParticleOptions(0xFF1028, .75f), h.getX() + fx * k * 1.25 + fz * m * k * .42, y, h.getZ() + fz * k * 1.25 - fx * m * k * .42, 1, 0, 0, 0, 0); }
			if (lit) lv.sendParticles(ParticleTypes.SCULK_SOUL, h.getX(), h.getY() + x.tall * .5, h.getZ(), 1, .3, .4, .3, .02);
		}
		if (lit && Life.now % 20 == 0) { h.setInvulnerableTime(0); h.hurtServer(lv, lv.damageSources().magic(), 2 + (light - 7) * .8f); h.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, false)); if (!x.going) { x.going = true; x.p.sendOverlayMessage(Component.literal("It can't stand the light!").withColor(0xFFE08A)); } }
		if (!there) return; TamableAnimal t = x.of; if (t.getTarget() == null && !t.isOrderedToSit() && Life.now % 20 == 0) t.setTarget(h); if (Life.now % 24 == 0) snd(lv, h.position(), "heart", .9, 1 + .3 * (1 - h.getHealth() / h.getMaxHealth()));
		// (a Golden Cross: it can do nothing but back away)
		if (Life.now % 10 == 0) { Entity c = cross(lv, h); if (c != null) { if (!x.crossed) { x.crossed = true; stop(x); snd(lv, h.position(), "scream", 1.8, 1); x.p.sendOverlayMessage(Component.literal("It can't come near the cross!").withColor(0xFFE08A)); } h.setInvulnerableTime(0); h.hurtServer(lv, lv.damageSources().magic(), 3 + h.getMaxHealth() * .012f); Vec3 w = h.position().subtract(c.position()).multiply(1, 0, 1).normalize().scale(.75); h.setDeltaMovement(w.x, .2, w.z); h.needsSync = true; x.busy = Life.now + 30; lv.sendParticles(ParticleTypes.END_ROD, h.getX(), h.getY() + x.tall * .5, h.getZ(), 6, .3, .5, .3, .05); } else x.crossed = false; }
		boolean you = x.p.isAlive() && !x.p.isCreative() && !x.p.isSpectator() && x.p.distanceTo(h) < 24; LivingEntity prey = x.eager && you && (Life.now / 160) % 2 == 1 ? x.p : t; x.prey = prey; if (h.getTarget() != prey) h.setTarget(prey);
		// (the Lightbringer: she lifts a hand, and it flinches)
		if (Life.now % 160 == 0 && !x.crossed) for (Life.S o : Life.crew(x.p)) if (o.r.key.equals("lightbringer") && o.f.isAlive() && o.f.distanceTo(h) < 12) { stop(x); x.belly().gone(); x.busy = Life.now + 40; h.setInvulnerableTime(0); h.hurtServer(lv, lv.damageSources().magic(), 6 + h.getMaxHealth() * .03f); snd(lv, h.position(), "scream", 1.3, 1.2); Vec3 a = o.f.position().add(0, 1.6, 0), b = h.position().add(0, x.tall * .6, 0); for (int i = 0; i <= 14; i++) { Vec3 q = a.lerp(b, i / 14.0); lv.sendParticles(ParticleTypes.END_ROD, q.x, q.y, q.z, 1, .03, .03, .03, 0); } lv.sendParticles(ParticleTypes.END_ROD, b.x, b.y, b.z, 24, .3, .6, .3, .12); Life.gesture(o.f, "point", 30, h.getId()); }
		if (x.belly().on()) { x.belly().pull(h, prey, n -> harm(lv, x, prey, n), 18 + 7 * Math.max(1, tier(x.p, Roster.of(x.of) == null ? "" : Roster.of(x.of).key))); }
		TamableAnimal wh = wheel(x); if (wh != null) { Vec3 w = h.position().subtract(wh.position()).multiply(1, 0, 1); if (w.length() < 11) { w = w.lengthSqr() < .01 ? new Vec3(1, 0, 0) : w.normalize(); double k = w.length() < 6 ? .5 : .24; h.setDeltaMovement(w.x * k, h.onGround() ? .08 : h.getDeltaMovement().y, w.z * k); h.needsSync = true; h.getNavigation().stop(); if (Life.now % 4 == 0) lv.sendParticles(ParticleTypes.END_ROD, h.getX() - w.x * .7, h.getY() + x.tall * .5, h.getZ() - w.z * .7, 2, .2, .5, .2, .02); if (!x.kept) { x.kept = true; snd(lv, h.position(), "scream", 1.3, 1.1); x.p.sendOverlayMessage(Component.literal("It can't come near the wheel. It's drawing a bow.").withColor(0xFFE08A)); } } if (Life.now >= x.busy && prey.isAlive()) { face(h, prey.position()); if (Life.now >= x.lunge && h.distanceTo(prey) < 30) { x.seq++; if (Life.chance(.65)) arrows(lv, x, prey); else lances(lv, x, prey); x.lunge = x.busy + 26 + Rooms.rnd(24); } return; } }
		if (x.crossed || Life.now < x.busy) { if (Life.now < x.busy) { h.getNavigation().stop(); if (prey.isAlive()) face(h, prey.position()); } return; }
		double d = h.distanceTo(prey), reach = 1.9 + (h.getBbWidth() + prey.getBbWidth()) * .5, hp = h.getHealth() / h.getMaxHealth();
		if (Life.now >= x.lunge && d < 22 && h.hasLineOfSight(prey)) {
			if (d < 6 && Life.now > x.maw && Life.chance(.22) && (x.pup != null ? x.pup.toothy() : x.trunk != null)) { x.maw = Life.now + 900; x.last = -1; h.getNavigation().stop(); x.belly().open(lv, h.position()); x.busy = Life.now + OwnShadow.Belly.LONG; x.lunge = x.busy + 50; ring(lv, h.position(), 6, 0x8A1024, 1.4f); return; }                    // (rare: its belly)
			List<Integer> can = new ArrayList<>(List.of(0, 1, 2)); if (d > 7 || !prey.onGround()) { can.add(5); can.add(5); } if (hp < .6) { can.add(3); can.add(4); } can.remove((Integer) x.last); int k = can.get(Rooms.rnd(can.size())); if (hp < .6 && x.second == 0) { x.second = 1; k = 4; } x.last = k; x.seq++; h.getNavigation().stop();
			switch (k) { case 0 -> lances(lv, x, prey); case 1 -> waltz(lv, x, prey); case 2 -> claws(lv, x, prey); case 3 -> mirrors(lv, x, prey); case 5 -> arrows(lv, x, prey); default -> sun(lv, x); } x.lunge = x.busy + (hp < .3 ? 14 : 50 + Rooms.rnd(50)); return;
		}
		if (Life.now >= x.blow && d < reach && h.hasLineOfSight(prey)) { x.blow = Life.now + (lit ? 34 : 22); x.n++; blow(lv, x, prey, 1); }
	}
	private static void face(Mob h, Vec3 to) { float y = (float) Math.toDegrees(Math.atan2(-(to.x - h.getX()), to.z - h.getZ())); h.setYRot(y); h.yBodyRot = y; h.setYHeadRot(y); }
	private static Entity cross(ServerLevel lv, Mob h) { for (Entity e : lv.getEntities((Entity) null, h.getBoundingBox().inflate(12), e -> e instanceof Display.ItemDisplay)) { var m = ((Display.ItemDisplay) e).getItemStack().get(net.minecraft.core.component.DataComponents.ITEM_MODEL); if (m != null && m.getPath().startsWith("golden_cross")) return e; } return null; }
	private static void stop(Sh x) { x.seq++; for (Display d : x.held) d.discard(); x.held.clear(); x.host.setNoGravity(false); }
	/** (Touch's ALLOW_DAMAGE) something holy: whatever it was doing, it isn't */
	static void holy(LivingEntity e, ServerPlayer p) {
		if (!e.entityTags().contains(HOST) || !(e.level() instanceof ServerLevel lv)) return; var cd = p.getMainHandItem().get(net.minecraft.core.component.DataComponents.CUSTOM_DATA); if (cd == null || !cd.copyTag().contains("bm_angel")) return;
		for (Sh x : ALL) if (x.host == e && Life.now > x.stun) { x.stun = Life.now + 60; stop(x); x.busy = Life.now + 34; x.lunge = Math.max(x.lunge, Life.now + 60); snd(lv, e.position(), "scream", 1.6, 1.15); lv.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + x.tall * .6, e.getZ(), 40, .3, .6, .3, .16); Shadows.run(lv, e.position(), "playsound minecraft:block.bell.use player @a[distance=..24] ~ ~ ~ 1 1.6"); }
	}
	/** the Dread Sovereign: "smiles at his pawns (the only follower they won't attack)" (the owner) */
	static boolean pawn(Entity e) { return e instanceof TamableAnimal f && Roster.of(f) instanceof Roster.F r && r.key.equals("sovereign"); }
	/** the Lightbringer, in her true form, near enough: it can't come close (the owner: "in Ophanim form, repels them, but they still shoot flaming arrows (custom model) and ranged attacks") */
	private static TamableAnimal wheel(Sh x) { for (Life.S o : Life.crew(x.p)) if (o.r.key.equals("lightbringer") && o.f.isAlive() && o.f.level() == x.host.level() && o.f.distanceTo(x.host) < 30 && !o.f.level().getEntitiesOfClass(Display.ItemDisplay.class, o.f.getBoundingBox().inflate(4, 6, 4), d -> d.entityTags().contains("bm.oph")).isEmpty()) return o.f; return null; }
	private static void arrows(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 44; Mob h = x.host; snd(lv, h.position(), "draw", 1.1, 1.4);
		for (int i = 0; i < 6; i++) { int q = i; then(x, 12 + i * 5, () -> {
			if (!t.isAlive()) return; double r = Math.toRadians(h.yBodyRot); Vec3 a0 = h.position().add(-Math.sin(r) * .7 - Math.cos(r) * (q % 2 == 0 ? .5 : -.5), x.tall * .68, Math.cos(r) * .7 - Math.sin(r) * (q % 2 == 0 ? .5 : -.5)), b = t.position().add(t.getDeltaMovement().multiply(4, 0, 4)).add(0, t.getBbHeight() * .5, 0), v = b.subtract(a0).add((Rooms.rnd(100) - 50) / 90.0, (Rooms.rnd(100) - 50) / 140.0, (Rooms.rnd(100) - 50) / 90.0).normalize(); Display.ItemDisplay d = show(lv, a0, "dsh_arrow", .1f, 0); turn(d, .8f, aim(v)); run(lv, a0, "playsound minecraft:entity.arrow.shoot hostile @a[distance=..32] ~ ~ ~ 1 0.6"); run(lv, a0, "playsound minecraft:item.firecharge.use hostile @a[distance=..32] ~ ~ ~ 0.5 1.3"); boolean[] hit = { false };
			for (int k = 1; k <= 16; k++) { Vec3 p0 = a0.add(v.scale((k - 1) * 1.7)), p1 = a0.add(v.scale(k * 1.7)); boolean end = k == 16; Duo.later(k, () -> { if (d.isRemoved()) return; d.setPos(p1.x, p1.y, p1.z); lv.sendParticles(ParticleTypes.FLAME, p0.x, p0.y, p0.z, 2, .05, .05, .05, .01); lv.sendParticles(ParticleTypes.SMOKE, p0.x, p0.y, p0.z, 1, .05, .05, .05, .01); for (LivingEntity e : near(lv, p1, 3)) if (!hit[0] && e.getBoundingBox().inflate(.35).clip(p0, p1).isPresent()) { hit[0] = true; harm(lv, x, e, 6); if (!pawn(e)) e.igniteForSeconds(3); d.discard(); return; } if (end || !lv.getBlockState(BlockPos.containing(p1)).getCollisionShape(lv, BlockPos.containing(p1)).isEmpty()) { lv.sendParticles(ParticleTypes.LAVA, p1.x, p1.y, p1.z, 3, .1, .1, .1, 0); d.discard(); } }); }
		}); }
	}
	/** and what the rest of them make of it (the owner has said how it is with each) */
	private static void others(ServerPlayer p, Sh x, Life.S st) {
		for (Life.S o : Life.crew(p)) if (o.f.isAlive() && o.f.distanceTo(p) < 24) switch (o.r.key) {
			case "kw" -> { Life.go(o, x.host, 4.5, 1); Life.face(o.f, o.r, "happy", 120); Duo.later(46, () -> { if (o.f.isAlive() && x.host.isAlive()) Life.gesture(o.f, "hug", 60, x.host.getId()); }); }        // ("seeks to merge with them")
			case "sovereign" -> { Life.face(o.f, o.r, "happy", 160); Life.gesture(o.f, "bow", 40, x.host.getId()); }
			case "leo" -> { Life.face(o.f, o.r, "surprised", 24); Duo.later(26, () -> { if (o.f.isAlive()) { Life.face(o.f, o.r, "serious", 120); Life.gesture(o.f, "block", 40, x.host.getId()); } }); }                                                         // ("stands his ground despite fear")
			case "emma" -> { Life.face(o.f, o.r, "panic", 50); Life.gesture(o.f, "shiver", 40, x.host.getId()); Duo.later(60, () -> { if (o.f.isAlive()) { Life.face(o.f, o.r, "serious", 80); Life.gesture(o.f, "pray", 30, -1); } }); }            // ("feels genuine fear but tries to have faith")
			case "aristo" -> { Life.face(o.f, o.r, "surprised", 90); Life.gesture(o.f, "lean", 50, x.host.getId()); }
			case "demo" -> Life.gesture(o.f, "tilt", 30, x.host.getId());
			case "axiom" -> Life.gesture(o.f, "ax_rear", 30, x.host.getId());
			default -> { if (!BRAVE.contains(o.r.key)) { Life.face(o.f, o.r, "surprised", 60); if (o != st && Life.chance(.5)) Life.gesture(o.f, "flinch", 24, x.host.getId()); } }
		}
		String[] first = { "sovereign", "kw", "emma", "lightbringer", "aristo", "leo", "demo", "axiom" }; int n = 0; for (String k : first) for (Life.S o : Life.crew(p)) if (o != st && o.r.key.equals(k) && n < 2 && o.f.isAlive()) { int w = 110 + 90 * n++; Duo.later(w, () -> { if (o.f.isAlive() && x.host.isAlive()) Words.say(p, o.f, Dangers.word(k, "ds.me"), Chatter.Kind.URGENT, k.equals("emma") ? "panic" : k.equals("sovereign") || k.equals("kw") ? "happy" : "serious", "point"); }); }
	}
	private static void then(Sh x, int n, Runnable r) { int q = x.seq; Duo.later(n, () -> { if (x.seq == q && x.host.isAlive() && ALL.contains(x)) try { r.run(); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a shadow's blow", e); } }); }
	/** to a follower: so much, and a share of all it has (three honors are no use to it); to you, as anything would */
	private static void harm(ServerLevel lv, Sh x, LivingEntity t, double n) {
		if (t == null || !t.isAlive() || pawn(t)) return; double k = x.eager ? 1.25 : 1; t.setInvulnerableTime(0); if (t instanceof TamableAnimal f && Followers.isPackFollower(f)) { t.hurtServer(lv, lv.damageSources().indirectMagic(x.host, x.host), (float) ((n * (t == x.of ? 1.5 : 1) + Math.min(24, t.getMaxHealth() * .05)) * k)); } else t.hurtServer(lv, x.host.damageSources().mobAttack(x.host), (float) (n * k));
		x.host.heal((float) (n * .3)); lv.sendParticles(new DustParticleOptions(0xFF1028, 1.5f), t.getX(), t.getY() + t.getBbHeight() * .6, t.getZ(), 12, .25, .3, .25, 0); snd(lv, t.position(), "hit", 1.1, .9 + Rooms.rnd(20) / 100.0);
	}
	/** whoever's yours, and you, round a spot */
	private static List<LivingEntity> near(ServerLevel lv, Vec3 c, double r) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, 3, r), e -> e.isAlive() && e.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) < r + e.getBbWidth() * .5 && (e instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() || Followers.isPackFollower(e) && !e.entityTags().contains(Rooms.PET))); }
	static void ring(ServerLevel lv, Vec3 c, double r, int col, float k) { int n = (int) (10 + r * 9); for (int i = 0; i < n; i++) { double a = i * Math.PI * 2 / n; lv.sendParticles(new DustParticleOptions(col, k), c.x + Math.cos(a) * r, c.y + .12, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } }

	// ---------------- LANCES: out of the air behind it, five in a fan; a red thread from each to whoever it's for; and then, one, by one
	private static void lances(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 76; Mob h = x.host; snd(lv, h.position(), "draw", 1.6, 1);
		for (int i = 0; i < 5; i++) {
			double a = Math.toRadians(-64 + i * 32); int q = i; then(x, i * 4, () -> {
				double r = Math.toRadians(h.yBodyRot), rx = -Math.cos(r), rz = -Math.sin(r); Vec3 at = h.position().add(rx * Math.sin(a) * 2.6 + Math.sin(r) * .7, x.tall * .55 + Math.cos(a) * 2.1, rz * Math.sin(a) * 2.6 - Math.cos(r) * .7); Display.ItemDisplay d = show(lv, at, "dsh_lance", .1f, 0); x.held.add(d); lv.sendParticles(ParticleTypes.REVERSE_PORTAL, at.x, at.y, at.z, 14, .1, .1, .1, .05);
				int go = 34 + q * 7 - q * 4; for (int k = 1; k < go; k += 2) { int w = k; then(x, k, () -> { if (d.isRemoved() || !t.isAlive()) return; Vec3 b = t.position().add(0, t.getBbHeight() * .55, 0), v = b.subtract(d.position()); turn(d, Math.min(1.15f, .1f + w * .09f), aim(v)); if (w > go - 16) { int n = (int) (v.length() * 1.5); for (int j = 1; j < n; j++) { Vec3 m = d.position().add(v.scale(j / (double) n)); lv.sendParticles(new DustParticleOptions(0xFF1028, .4f), m.x, m.y, m.z, 1, 0, 0, 0, 0); } } }); }
				then(x, go, () -> {
					Vec3 a0 = d.position(), b = t.position().add(0, t.getBbHeight() * .5, 0), v = b.subtract(a0).normalize(); turn(d, 1.15f, aim(v)); snd(lv, a0, "lance", 1.5, .9 + q * .06); boolean[] hit = { false }; double L = Math.min(26, a0.distanceTo(b) + 7); int fly = (int) Math.ceil(L / 2.4);
					for (int k = 1; k <= fly; k++) { Vec3 p1 = a0.add(v.scale(k * 2.4)), p0 = a0.add(v.scale((k - 1) * 2.4)); boolean end = k == fly; then(x, k, () -> { if (d.isRemoved()) return; d.setPos(p1.x, p1.y, p1.z); for (double s = 0; s < 1; s += .25) { Vec3 m = p0.lerp(p1, s); lv.sendParticles(new DustParticleOptions(0x1A0610, 1.8f), m.x, m.y, m.z, 1, .05, .05, .05, 0); lv.sendParticles(new DustParticleOptions(0xFF1028, .8f), m.x, m.y, m.z, 1, 0, 0, 0, 0); }
						if (!hit[0]) for (LivingEntity e : near(lv, p1, 3)) if (e.getBoundingBox().inflate(.45).clip(p0, p1).isPresent()) { hit[0] = true; harm(lv, x, e, 9); e.setDeltaMovement(v.x * .5, .2, v.z * .5); e.syncVelocity = true; } boolean wall = !lv.getBlockState(BlockPos.containing(p1)).getCollisionShape(lv, BlockPos.containing(p1)).isEmpty(); if (wall || end) { lv.sendParticles(ParticleTypes.LARGE_SMOKE, p1.x, p1.y, p1.z, 6, .1, .1, .1, .03); d.discard(); } }); }
				});
			});
		}
	}
	// ---------------- THE WALTZ: it turns, and a moon goes out of it, flat over the ground; and turns; and turns. Between two moons there's room for one
	private static void waltz(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 88; Mob h = x.host; Vec3 w0 = t.position().subtract(h.position()).multiply(1, 0, 1).normalize(); double base = Math.atan2(w0.z, w0.x);
		for (int s = 0; s < 3; s++) {
			int st = s, t0 = 6 + s * 22, n = s == 1 ? 2 : 3; double[] off = s == 1 ? new double[] { -.36, .36 } : new double[] { -.72, 0, .72 };
			for (int i = 0; i < n; i++) { double a = base + off[i]; then(x, t0, () -> { Vec3 c = h.position(); for (double q = 1.5; q < 15; q += .6) lv.sendParticles(new DustParticleOptions(0x8A0A1E, .9f), c.x + Math.cos(a) * q, c.y + .12, c.z + Math.sin(a) * q, 1, .02, 0, .02, 0); }); }        // (the ways they'll go)
			for (int k = 0; k < 10; k++) { int q = k; then(x, t0 + 4 + k, () -> { float y = h.yBodyRot + 36; h.yBodyRot = y; h.setYRot(y); double a = q * .63 + st; for (int j = 0; j < 5; j++) lv.sendParticles(new DustParticleOptions(j % 2 == 0 ? 0x1A0610 : 0xFF1028, 1.5f), h.getX() + Math.cos(a - j * .16) * 1.7, h.getY() + x.tall * .5, h.getZ() + Math.sin(a - j * .16) * 1.7, 1, 0, .1, 0, 0); }); }
			then(x, t0 + 15, () -> { Vec3 c = h.position(); snd(lv, c, "moon", 1.6, .92 + st * .1); for (int i = 0; i < n; i++) {
				double a = base + off[i]; Vec3 v = new Vec3(Math.cos(a), 0, Math.sin(a)); float yaw = (float) Math.toDegrees(Math.atan2(-v.x, v.z)) + 180; Display.ItemDisplay d = show(lv, c.add(v).add(0, .75, 0), "dsh_moon", .5f, yaw); x.held.add(d); java.util.Set<LivingEntity> had = new java.util.HashSet<>();
				for (int k = 1; k <= 13; k++) { int q = k; then(x, k, () -> { if (d.isRemoved()) return; Vec3 at = c.add(v.scale(1 + q * 1.15)); d.setPos(at.x, c.y + .75, at.z); size(d, .5f + q * .085f); lv.sendParticles(new DustParticleOptions(0xFF1028, 1.1f), at.x, c.y + .3, at.z, 5, .7, .05, .7, 0); lv.sendParticles(ParticleTypes.SMOKE, at.x, c.y + .2, at.z, 4, .6, .05, .6, .01); double wide = .75 + q * .1; for (LivingEntity e : near(lv, at, wide)) if (e.getY() < c.y + 1.5 && had.add(e)) { harm(lv, x, e, 11); e.setDeltaMovement(v.x * .8, .3, v.z * .8); e.syncVelocity = true; } if (q == 13) d.discard(); }); }
			} });
		}
	}
	// ---------------- THE CLAWS: a ring under whoever it is, and two more where they might go; and then it's got them
	private static void claws(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 92; for (int s = 0; s < 3; s++) { int st = s; then(x, 2 + s * 24, () -> {
			if (!t.isAlive()) return; List<Vec3> at = new ArrayList<>(List.of(floor(lv, t.position()))); double b = Rooms.rnd(628) / 100.0; for (int i = 0; i < 1 + st; i++) at.add(floor(lv, t.position().add(Math.cos(b + i * 2.2) * 3.4, 0, Math.sin(b + i * 2.2) * 3.4))); snd(lv, t.position(), "whisper", 1, 1.3);
			for (Vec3 c : at) { for (int k = 0; k < 20; k += 2) { int q = k; then(x, k, () -> { ring(lv, c, 1.7, q % 4 == 0 ? 0xFF1028 : 0x8A0A1E, 1.1f); ring(lv, c, 1.7 * (1 - q / 20.0), 0x2A0410, 1.5f); }); }
				then(x, 20, () -> { snd(lv, c, "claw", 1.4, .9 + Rooms.rnd(25) / 100.0); Display.ItemDisplay d = show(lv, c.add(0, -2.6, 0), "dsh_claw", 1.7f, Rooms.rnd(360)); x.held.add(d); for (int k = 1; k <= 5; k++) { int q = k; then(x, k, () -> { if (!d.isRemoved()) d.setPos(c.x, c.y - 2.6 + q * .68, c.z); }); } AxiomFight.dust(lv, c, 1.3, 22); lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y + .4, c.z, 24, .5, .4, .5, .12);
					for (LivingEntity e : near(lv, c, 1.7)) { harm(lv, x, e, 10); e.setDeltaMovement(0, .1, 0); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 5, false, false)); e.syncVelocity = true; } for (int k = 0; k < 6; k++) { int q = k; then(x, 18 + k, () -> { if (!d.isRemoved()) d.setPos(c.x, c.y + .8 - q * .7, c.z); }); } then(x, 25, d::discard); }); }
		}); }
	}
	private static Vec3 floor(ServerLevel lv, Vec3 v) { BlockPos b = BlockPos.containing(v.x, v.y + 1, v.z); for (int i = 0; i < 6; i++) { if (!lv.getBlockState(b.below(i + 1)).getCollisionShape(lv, b.below(i + 1)).isEmpty()) return new Vec3(v.x, b.below(i).getY(), v.z); } return v; }
	// ---------------- THE MIRRORS: it isn't there; and then there are five of it, all the way round
	private static void mirrors(ServerLevel lv, Sh x, LivingEntity t) {
		x.busy = Life.now + 104; Mob h = x.host; Vec3 was = h.position(); snd(lv, was, "mirror", 1.8, 1); lv.sendParticles(ParticleTypes.LARGE_SMOKE, was.x, was.y + x.tall * .5, was.z, 30, .3, .6, .3, .03); Beat f = x.film.peekFirst(); if (f == null) return; List<List<Display.ItemDisplay>> all = new ArrayList<>(); double b = Rooms.rnd(628) / 100.0; Vec3 c = t.position(); int real = 4;
		for (int i = 0; i < 5; i++) {
			double a = b + i * Math.PI * 2 / 5; Vec3 at = floor(lv, c.add(Math.cos(a) * 5.2, 0, Math.sin(a) * 5.2)); float yaw = (float) Math.toDegrees(Math.atan2(-(c.x - at.x), c.z - at.z)); int q = i;
			if (i == real) { then(x, 8, () -> { if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(at))) h.teleportTo(at.x, at.y, at.z); }); continue; }
			then(x, 6 + i * 3, () -> { List<Display.ItemDisplay> l = new ArrayList<>(); double r = Math.toRadians(yaw), cs = Math.cos(r), sn = Math.sin(r); for (Object[] v : f.at.values()) { Vec3 o = (Vec3) v[0]; Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT); d.setPos(at.x + cs * o.x - sn * o.z, at.y + o.y, at.z + sn * o.x + cs * o.z); d.setYRot(yaw + (Float) v[1]); d.setItemStack(dark((net.minecraft.world.item.ItemStack) v[3])); d.setItemTransform((net.minecraft.world.item.ItemDisplayContext) v[4]); DisplayAccess da = (DisplayAccess) d; da.bm$setBrightness(new net.minecraft.util.Brightness(0, 0)); da.bm$setTransformation((Transformation) v[2]); da.bm$setGlide(3); d.addTag("bm.hput"); d.addTag(PART); lv.addFreshEntity(d); THINGS.add(d); l.add(d); x.held.add(d); } all.add(l); lv.sendParticles(ParticleTypes.SMOKE, at.x, at.y + .5, at.z, 16, .3, .5, .3, .02); lv.sendParticles(new DustParticleOptions(0xFF1028, 1f), at.x + (c.x - at.x) * .07, at.y + x.tall * .84, at.z + (c.z - at.z) * .07, 3, .12, 0, .12, 0); });
		}
		for (int i = 0; i < 5; i++) {
			int q = i, go = 34 + i * 12; double a = b + i * Math.PI * 2 / 5; Vec3 from = c.add(Math.cos(a) * 5.2, 0, Math.sin(a) * 5.2); Vec3[] to = { Vec3.ZERO };
			then(x, go - 10, () -> { to[0] = t.position().subtract(from).multiply(1, 0, 1).normalize(); for (double s = 0; s < 10; s += .4) lv.sendParticles(new DustParticleOptions(0xFF1028, .8f), from.x + to[0].x * s, from.y + .15, from.z + to[0].z * s, 1, 0, 0, 0, 0); });
			then(x, go, () -> { Vec3 v = to[0]; snd(lv, from, "moon", 1.2, 1.2 + q * .07); boolean[] hit = { false }; for (int k = 1; k <= 5; k++) { int w = k; then(x, k, () -> { Vec3 p1 = from.add(v.scale(w * 2)), p0 = from.add(v.scale(w * 2 - 2)); if (q < real) { if (all.size() > q) for (Display.ItemDisplay d : all.get(q)) d.setPos(d.getX() + v.x * 2, d.getY(), d.getZ() + v.z * 2); } else if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(p1))) h.teleportTo(p1.x, p1.y, p1.z); for (int j = 0; j < 6; j++) { Vec3 m = p0.lerp(p1, j / 6.0); lv.sendParticles(new DustParticleOptions(j % 2 == 0 ? 0x1A0610 : 0xFF1028, 1.7f), m.x, m.y + x.tall * .5, m.z, 2, .1, .4, .1, 0); }
				if (!hit[0]) for (LivingEntity e : near(lv, p1, 1.3)) { hit[0] = true; harm(lv, x, e, q == real ? 13 : 7); break; } if (w == 5 && q < real && all.size() > q) { for (Display.ItemDisplay d : all.get(q)) d.discard(); lv.sendParticles(ParticleTypes.LARGE_SMOKE, p1.x, p1.y + x.tall * .5, p1.z, 14, .3, .5, .3, .02); } }); } });
		}
	}
	// ---------------- THE BLACK SUN: up, and it grows, and everything leans in to it; and it lets go. Anything solid between you and it's enough
	private static void sun(ServerLevel lv, Sh x) {
		x.busy = Life.now + 132; Mob h = x.host; Vec3 c = h.position(); h.setNoGravity(true); snd(lv, c, "sun", 2.4, 1); for (ServerPlayer p : lv.players()) if (p.distanceTo(h) < 26) { p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 110, 0, false, false)); p.sendOverlayMessage(Component.literal("Get behind something!").withColor(0xFF5A6A)); }
		for (int k = 1; k <= 14; k++) { int q = k; then(x, k, () -> { double y = c.y + Math.min(3, q * .22); if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(new Vec3(c.x, y, c.z)))) h.teleportTo(c.x, y, c.z); }); } Display.ItemDisplay[] d = { null };
		then(x, 10, () -> { d[0] = show(lv, h.position().add(0, x.tall + 1.8, 0), "dsh_sun", .05f, 0); x.held.add(d[0]); });
		for (int k = 12; k < 88; k += 2) { int q = k; then(x, k, () -> { if (d[0] == null || d[0].isRemoved()) return; h.setDeltaMovement(Vec3.ZERO); Vec3 o = h.position().add(0, x.tall + 1.8, 0); d[0].setPos(o.x, o.y, o.z); float g = .05f + (q - 10) / 78f * 2.7f; turn(d[0], g, new org.joml.Quaternionf().rotateY(q * .05f).rotateZ(q * .11f)); for (int j = 0; j < 8; j++) { double a = j * Math.PI / 4 + q * .07, r = 11 - (q % 20) * .5; lv.sendParticles(new DustParticleOptions(j % 2 == 0 ? 0x2A0410 : 0xFF1028, 1.4f), o.x + Math.cos(a) * r, c.y + .4 + (11 - r) * .45, o.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } ring(lv, c, 10, 0x8A0A1E, 1.2f);
			for (LivingEntity e : near(lv, c, 11)) { Vec3 v = c.subtract(e.position()).multiply(1, 0, 1); if (v.length() > 1.5) { v = v.normalize().scale(.055); e.setDeltaMovement(e.getDeltaMovement().add(v)); e.syncVelocity = true; } } }); }
		then(x, 90, () -> { Vec3 o = h.position().add(0, x.tall + 1.8, 0); snd(lv, o, "burst", 3, 1); if (d[0] != null) d[0].discard(); lv.sendParticles(ParticleTypes.EXPLOSION, o.x, o.y, o.z, 6, 1.2, .8, 1.2, 0); lv.sendParticles(ParticleTypes.SCULK_SOUL, o.x, o.y, o.z, 60, .6, .6, .6, .22); for (int k = 1; k <= 11; k++) { int q = k; then(x, k, () -> { ring(lv, c, q, 0xFF1028, 1.9f); ring(lv, c, q - .4, 0x12040A, 2.4f); }); }
			for (LivingEntity e : near(lv, c, 11)) { Vec3 to = e.getEyePosition(); var hit = lv.clip(new net.minecraft.world.level.ClipContext(o, to, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, h)); if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) continue; then(x, 1 + (int) e.distanceTo(h) / 2, () -> { harm(lv, x, e, 17); Vec3 v = e.position().subtract(c).multiply(1, 0, 1).normalize(); e.setDeltaMovement(v.x * 1.5, .55, v.z * 1.5); e.syncVelocity = true; }); }
			for (int i = 0; i < 9; i++) { double a = Rooms.rnd(628) / 100.0, r = 2 + Rooms.rnd(80) / 10.0; Vec3 g = floor(lv, c.add(Math.cos(a) * r, 0, Math.sin(a) * r)); int w = 14 + i * 2; for (int k = 0; k < w; k += 3) then(x, k, () -> ring(lv, g, .9, 0xFF1028, .9f)); then(x, w - 6, () -> { Display.ItemDisplay l = show(lv, g.add(0, 9, 0), "dsh_lance", 1, 0); x.held.add(l); turn(l, 1, aim(new Vec3(0, -1, 0))); for (int k = 1; k <= 6; k++) { int q = k; then(x, k, () -> { if (!l.isRemoved()) l.setPos(g.x, g.y + 9 - q * 1.4, g.z); }); } then(x, 6, () -> { snd(lv, g, "lance", .8, 1.2); for (LivingEntity e : near(lv, g, 1)) harm(lv, x, e, 8); }); then(x, 22, l::discard); }); }
		});
		then(x, 104, () -> h.setNoGravity(false));
	}
	/** half as hard again as it'd be to anybody else; and it takes a little of what it takes */
	private static void blow(ServerLevel lv, Sh x, LivingEntity t, double k) {
		double n = x.host.getAttributeValue(Attributes.ATTACK_DAMAGE) * (t == x.of ? 1.5 : 1) * k; t.setInvulnerableTime(0); t.hurtServer(lv, x.host.damageSources().mobAttack(x.host), (float) n); Vec3 w = t.position().subtract(x.host.position()).multiply(1, 0, 1).normalize(); t.setDeltaMovement(w.x * .5, .22, w.z * .5); t.syncVelocity = true; x.host.heal((float) (n * .25));
		Vec3 c = t.position().add(0, t.getBbHeight() * .55, 0); for (int i = 0; i < 14; i++) { double u = (i / 13.0 - .5) * 2.4; lv.sendParticles(new DustParticleOptions(i % 3 == 0 ? 0xFF1028 : 0x1A0610, 1.5f), c.x + w.z * u * .7, c.y + u * .6 * (x.n % 2 == 0 ? 1 : -1), c.z - w.x * u * .7, 1, 0, 0, 0, 0); }
		snd(lv, c, "hit", 1.3, .9 + Rooms.rnd(25) / 100.0);
	}

	// ================================================================ and that's the end of it
	private static void fell(ServerLevel lv, Sh x) {
		Vec3 at = x.host.position(); int tier = Math.max(1, tier(x.p, Roster.of(x.of) == null ? "" : Roster.of(x.of).key)); lv.sendParticles(ParticleTypes.SCULK_SOUL, at.x, at.y + x.tall * .5, at.z, 50, .5, x.tall * .3, .5, .06); lv.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + x.tall * .5, at.z, 40, .4, x.tall * .3, .4, .04); snd(lv, at, "die", 2.4, 1); stop(x);
		run(lv, at, "summon minecraft:experience_orb ~ ~0.6 ~ {Value:" + (120 + 60 * tier) + "s}"); run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:entities/champion/zombie"); for (int i = 0; i < tier; i++) run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:items/dread_token"); net.minecraft.world.entity.item.ItemEntity es = new net.minecraft.world.entity.item.ItemEntity(lv, at.x, at.y + .6, at.z, OwnShadow.essence(1 + tier + (x.eager ? 1 : 0))); lv.addFreshEntity(es);
		if (x.of.isAlive() && Life.STATES.get(x.of) instanceof Life.S st && x.p.level() == lv) { Bonds.of(x.p.getUUID(), st.r.key); Memory.gain(st, 6); OwnShadow.beat(x.p, st.r.key); st.f.heal(st.f.getMaxHealth() * .5f); st.f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 2400, 0, true, false)); Life.face(st.f, st.r, "happy", 60); x.p.sendSystemMessage(Component.literal("The Dread Shadow comes apart. " + st.r.name + " stands a little taller.").withColor(0xE8B0C0).withStyle(z -> z.withItalic(true))); Duo.later(30, () -> { if (st.f.isAlive()) Words.say(x.p, st.f, Dangers.word(st.r.key, "ds.won"), Chatter.Kind.REACT, "happy", "cheer"); }); }
		end(x, false);
	}
	/** (client BattleMusic) it plays while it's told to, once a second, and fades when it isn't */
	private static void music(ServerLevel lv, Sh x, boolean on) { var t = new net.minecraft.nbt.CompoundTag(); t.putString("screen", "battle"); t.putBoolean("on", on); for (ServerPlayer q : lv.players()) if ((q == x.p || q.distanceTo(x.host) < 40) && net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(q, net.blackmarket.companion.net.BmPayload.ToClient.TYPE)) net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(q, new net.blackmarket.companion.net.BmPayload.ToClient(t)); }
	private static void end(Sh x, boolean seen) {
		ALL.remove(x); if (x.seen && x.host.level() instanceof ServerLevel ml && ALL.stream().noneMatch(o -> o.seen && o.p == x.p)) music(ml, x, false); stop(x); x.drip.gone(); x.belly.gone(); if (x.pup != null) x.pup.gone(); if (x.eyes != null) x.eyes.discard(); if (x.bar != null) x.bar.removeAllPlayers(); if (seen && x.host.level() instanceof ServerLevel lv && !x.host.isRemoved()) { Vec3 at = x.host.position(); lv.sendParticles(ParticleTypes.LARGE_SMOKE, at.x, at.y + x.tall * .5, at.z, 50, .4, x.tall * .3, .4, .02); run(lv, at, "playsound minecraft:entity.phantom.death hostile @a[distance=..24] ~ ~ ~ 0.8 0.5"); }
		for (Display d : x.parts.values()) d.discard(); x.parts.clear(); if (!x.host.isRemoved() && x.host.isAlive()) x.host.discard();
	}
	/** anything of one left over from a crash: gone as it loads */
	static void sweep(MinecraftServer s) { for (ServerLevel lv : s.getAllLevels()) for (ServerPlayer p : lv.players()) for (Entity e : lv.getEntities((Entity) null, p.getBoundingBox().inflate(64), e -> e.entityTags().contains(HOST) || e.entityTags().contains(PART))) if (ALL.stream().noneMatch(x -> x.host == e || x.parts.containsValue(e) || x.eyes == e || THINGS.contains(e))) e.discard(); }
	/** (/bmcompanion town shadow) */
	static boolean now(ServerPlayer p) { Life.S b = best(p); if (b == null) for (Life.S st : Life.crew(p)) if (st.f.isAlive() && Bodies.of(st.f) instanceof Bodies.Body) b = st; return b != null && rise(p, b); }
}
