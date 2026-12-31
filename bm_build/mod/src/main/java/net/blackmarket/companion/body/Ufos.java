package net.blackmarket.companion.body;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Phantom;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 5.0: THE SHIPS. The owner: "improve the hostile UFO models to match the Vorn, and also introduce variety in their designs, with scouts, warships, and a rare mothership on invasion nights. A couple color variants for each? Can you also add passive Donadian UFOs that can spawn
 * near ally motherships with some color variants? These are mostly for atmospheric reasons and they may gift you shards or UFO parts if you protect the ship on invasion nights. Add proper crashing death animations for all UFOs." (Art: ufo_art.py.)
 *   VORN      the pack still sends its saucers (p32/spawn/saucer: a phantom, bm.vsauc); each is made something here as it comes: a scout, that swoops as it always did; a warship, that stands off, circles and fires in threes; or, one invasion night in four, the one mothership,
 *             slow and high, letting scouts out. Three broods of each. The Abductor and the Overseer have hulls of their own.
 *   DONADIAN  displays and nothing else (they can't be hit, nor saved): a few about each ally mothership (the hologram on its deck, bm.xholo). On an invasion night the Vorn go for one near you, or one comes to you with them after it. See them off and it thanks you.
 *   WRECKS    whatever's shot down comes down: spinning, burning, coming apart, and into the ground. It breaks no blocks and hurts nobody.
 */
public final class Ufos {
	private Ufos() {}
	static final String TMP = "bm.ufotmp", DONE = "bm.ufok", RAID = "bm.ufraid";
	static final String[] BROOD = { "hive", "void", "ember" }, PAINT = { "tide", "sun", "rose" };
	static final Map<String, Integer> COLOR = Map.of("hive", 0x7DFF6A, "void", 0xC27DFF, "ember", 0xFF6A4A, "tide", 0x5AE8D8, "sun", 0xFFD070, "rose", 0xFF9AC8);
	static final Set<Entity> MINE = Collections.newSetFromMap(new IdentityHashMap<>());
	private static final List<Entity> STRAY = new ArrayList<>();
	static int now;

	static double rnd(double a, double b) { return ThreadLocalRandom.current().nextDouble(a, b); }
	static int rnd(int n) { return ThreadLocalRandom.current().nextInt(n); }
	static <T> T any(T[] a) { return a[rnd(a.length)]; }

	public static void init() {
		Present.watch("bm.vsauc", "bm.vb_abductor", "bm.vb_overseer", "bm.xholo", "bm.dread_core", "bm.kingdom");
		ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> { try { died(e, src.getEntity()); } catch (Exception x) { warn(x); } });
		ServerEntityEvents.ENTITY_LOAD.register((e, l) -> { if (e instanceof Display && e.entityTags().contains(TMP) && !MINE.contains(e)) STRAY.add(e); });
		ServerTickEvents.END_SERVER_TICK.register(s -> { now++; try { tick(s); } catch (Exception x) { warn(x); } });
	}
	private static void warn(Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: ships", x); }
	/** (Life.stopping) none of ours is saved */
	public static void stopping() { UfoWar.stopping(); Fleet.stopping(); for (Entity e : List.copyOf(MINE)) e.discard(); MINE.clear(); WRECKS.clear(); for (Ship x : SHIPS) if (x.bar != null) x.bar.removeAllPlayers(); SHIPS.clear(); FLY.clear(); if (mbar != null) { mbar.removeAllPlayers(); mbar = null; } CAME.clear(); }

	// ================================================================ bits and pieces
	static Display.ItemDisplay part(ServerLevel lv, Vec3 at, String model, float scale, boolean mine) {
		Display.ItemDisplay d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, lv);
		d.setPos(at); ItemStack it = new ItemStack(Items.PAPER); it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", model)); d.getSlot(0).set(it);
		look(d, scale); shape(d, 0, 0, 0, scale, 0);
		if (mine) { d.addTag(TMP); MINE.add(d); }
		lv.addFreshEntity(d); return d;
	}
	private static void look(Display.ItemDisplay d, float scale) {
		DisplayAccess a = (DisplayAccess) d; a.bm$setGlide(2); a.bm$setView(Math.max(2f, scale)); a.bm$setBrightness(new net.minecraft.util.Brightness(6, 15)); a.bm$setInterpolation(2);
	}
	/** yaw, then leant over by tilt towards way */
	static void shape(Display.ItemDisplay d, float yaw, float tilt, float way, float scale, float up) {
		Quaternionf q = new Quaternionf().rotateY(-yaw).rotateAxis(tilt, (float) Math.cos(way), 0, (float) Math.sin(way));
		((DisplayAccess) d).bm$setInterpolationDelay(0);
		((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(0, up, 0), q, new Vector3f(scale, scale, scale), new Quaternionf()));
	}
	private static String model(Display.ItemDisplay d) { var i = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); return i == null ? "" : i.getPath(); }
	static void sound(ServerLevel lv, Vec3 at, String id, float vol, float pitch) { lv.playSound(null, at.x, at.y, at.z, SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace(id)), SoundSource.HOSTILE, vol, pitch); }
	static void puff(ServerLevel lv, ParticleOptions o, Vec3 at, int n, double wide, double high, double speed) { for (ServerPlayer p : lv.players()) if (p.position().distanceToSqr(at) < 160 * 160) lv.sendParticles(p, o, true, true, at.x, at.y, at.z, n, wide, high, wide, speed); }
	static DustParticleOptions dust(int c, float s) { return new DustParticleOptions(c, s); }
	static int score(MinecraftServer s, String who) { var o = s.getScoreboard().getObjective("bm.bm"); var i = o == null ? null : s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(who), o); return i == null ? 0 : i.value(); }
	static void run(ServerLevel lv, Vec3 at, String c) { lv.getServer().getCommands().performPrefixedCommand(lv.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(lv).withPosition(at), c); }
	private static void as(Entity e, String c) { var s = e.level().getServer(); s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput().withLevel((ServerLevel) e.level()).withPosition(e.position()).withEntity(e), c); }
	private static boolean tonight; static boolean invasion() { return tonight; }
	static double floor(ServerLevel lv, double x, double z) { return lv.getHeight(Heightmap.Types.MOTION_BLOCKING, (int) Math.floor(x), (int) Math.floor(z)); }
	static float yaw(Vec3 from, Vec3 to) { return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z)); }
	static float ease(float a, float b, float k) { return a + net.minecraft.util.Mth.wrapDegrees(b - a) * k; }
	static boolean fair(ServerPlayer p) { return p.isAlive() && !p.isSpectator() && !p.isCreative(); }
	static ServerPlayer near(ServerLevel lv, Vec3 at, double r, boolean fair) { ServerPlayer b = null; double bd = r * r; for (ServerPlayer p : lv.players()) if (p.isAlive() && !p.isSpectator() && (!fair || fair(p))) { double d = p.position().distanceToSqr(at); if (d < bd) { bd = d; b = p; } } return b; }

	// ================================================================ the Vorn's
	static final class Fly { final UfoWar.Hop hop = new UfoWar.Hop(); double lift = rnd(0, 5); int busy; float grip; int rock = 90 + rnd(120), can = 160, lock; TamableAnimal prey; String kind, brood; float a = (float) rnd(0, 6.28), yaw; int fire = 60, spawn = 200, side = rnd(2) == 0 ? 1 : -1; Display.ItemDisplay ring; }
	static final Map<Phantom, Fly> FLY = new IdentityHashMap<>();
	private static ServerBossEvent mbar; private static long mday = -1; private static boolean mcome;
	static String next;                                                                   // (what the next one's to be: a test, or the mothership)

	static void dress(Phantom f, boolean inv) {
		f.addTag(DONE);
		if (next == null && !f.entityTags().contains(RAID) && f.level() instanceof ServerLevel l0 && (UfoWar.about(l0, f.position(), f) >= UfoWar.most(l0.getServer()) || net.blackmarket.companion.life.Wards.vornSafe(l0, f.position()))) { for (Entity e : List.copyOf(f.getPassengers())) e.discard(); f.discard(); return; }          // (7.3: there's enough of them up there; 8.0j: or a Vorn Signal Jammer wards the area)
		Display.ItemDisplay d = null; for (Entity e : f.getPassengers()) if (e instanceof Display.ItemDisplay q) d = q;
		if (d == null) return;
		String k = next != null ? next : f.entityTags().contains(RAID) || rnd(100) >= (inv ? 26 : 10) ? "vs" : "vw", b = any(BROOD); next = null;
				if ((k.equals("vw") || k.equals("vs") && inv) && UfoWar.sieges(f)) k = "va";                    // (7.2, the owner: only with Axiom about, likelier with Mega, and one at a time)
		int size = k.equals("vm") ? 44 : k.equals("va") ? 20 : k.equals("ve") ? 22 : k.equals("vw") ? 15 : 7; float scale = k.equals("vm") ? 8f : k.equals("va") ? 3.6f : k.equals("ve") ? 4f : k.equals("vw") ? 3f : 2.6f;
		f.addTag("bm.ufo_" + k); f.addTag("bm.ufb_" + b);
		if (!k.equals("vs")) {
			f.setPhantomSize(size); f.setNoAi(true); double hp = k.equals("vm") ? 420 : k.equals("va") ? 260 : k.equals("ve") ? 340 : 120;
			if (f.getAttribute(Attributes.MAX_HEALTH) != null) f.getAttribute(Attributes.MAX_HEALTH).setBaseValue(hp);
			if (f.getAttribute(Attributes.ARMOR) != null) f.getAttribute(Attributes.ARMOR).setBaseValue(k.equals("vm") || k.equals("va") || k.equals("ve") ? 10 : 6);
			f.setHealth((float) hp); f.setPersistenceRequired();
		}
		f.setCustomName(Component.literal(k.equals("vm") ? "Vorn Mothership" : k.equals("va") ? "Vorn Siegebreaker" : k.equals("ve") ? "Elite Vorn Harvester" : k.equals("vw") ? "Vorn Warship" : "Vorn Scout").withColor(COLOR.get(b)));
		model(d, "ufo_" + k + "_" + b); look(d, scale);
		// (it sits on the phantom's back, wherever that is at its size: brought down to its middle, so that what you see is what you hit)
		f.positionRider(d); shape(d, 0, 0, 0, scale, (float) (f.getY() + f.getBbHeight() / 2 - d.getY()));
	}
	private static void model(Display.ItemDisplay d, String m) { ItemStack it = ((ItemDisplayAccess) d).bm$item().copy(); it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", m)); ((ItemDisplayAccess) d).bm$set(it); }

	static Fly fly(Phantom f) {
		return FLY.computeIfAbsent(f, q -> { Fly x = new Fly(); x.kind = "vs"; x.brood = "hive"; for (String t : q.entityTags()) { if (t.startsWith("bm.ufo_")) x.kind = t.substring(7); if (t.startsWith("bm.ufb_")) x.brood = t.substring(7); } x.yaw = q.getYRot(); return x; });
	}
	private static void vorn(MinecraftServer s, Phantom f, boolean inv) {
		if (!(f.level() instanceof ServerLevel lv) || !f.isAlive()) return;
		if (!f.entityTags().contains(DONE)) { dress(f, inv); if (f.isRemoved()) return; }
		if (f.getRemainingFireTicks() > 0) f.clearFire();                                            // (by day a phantom burns: it's a ship)
		Fly x = fly(f);
		if (f.getY() < lv.getMinY() - 60) { if (x.ring != null) x.ring.discard(); f.discard(); return; }         // (beamed up, at dawn)
		if (!f.entityTags().contains(RAID)) UfoWar.arms(lv, f, x);
		if (f.entityTags().contains(RAID)) return;
		if (!x.kind.equals("vm")) {                                                                    // (7.2: only the mothership's slow)
			ServerPlayer q = near(lv, f.position(), 90, true); if (x.kind.equals("ve")) { UfoWar.harvest(lv, f, x); return; } UfoWar.steer(lv, f, x, q); Vec3 m = f.position().add(0, f.getBbHeight() / 2, 0);
			if (!x.kind.equals("vs") && q != null && --x.fire <= 0 && q.distanceTo(f) <= 40) { x.fire = 95; for (int i = 0; i < 3; i++) later(i * 7, () -> { if (f.isAlive()) as(f, "function bm:p32/sauc/fire"); }); }
			return;
		}
		Vec3 at = f.position(), mid = at.add(0, f.getBbHeight() / 2, 0); boolean big = x.kind.equals("vm");
		ServerPlayer p = near(lv, at, 110, true); x.a += (big ? 0.0035f : 0.014f) * x.side;
		double r = big ? 24 : 16; Vec3 c = p == null ? at : p.position(); double tx = c.x + Math.cos(x.a) * r, tz = c.z + Math.sin(x.a) * r;
		double low = Math.max(floor(lv, at.x, at.z), floor(lv, tx, tz)), y = Math.max(c.y + (big ? 26 : 11) + Math.sin(now / 30.0 + x.fire) * 1.2, low + (big ? 17 : 8));
		Vec3 way = p == null ? new Vec3(0, y - at.y, 0) : new Vec3(tx, y, tz).subtract(at); double top = big ? 0.17 : 0.42; if (way.length() > top) way = way.normalize().scale(top);
		f.setPos(at.add(way)); f.setDeltaMovement(Vec3.ZERO);
		if (p != null) x.yaw = ease(x.yaw, yaw(at, p.position()), big ? 0.02f : 0.08f);
		f.setYRot(x.yaw); f.setYHeadRot(x.yaw); f.setYBodyRot(x.yaw);
		if (big) {
			if (x.ring == null || x.ring.isRemoved()) { x.ring = part(lv, mid, "ufo_vm_ring_" + x.brood, 8, true); }
			x.ring.setPos(mid);
			if (now % 2 == 0) shape(x.ring, (float) Math.toRadians(x.yaw + 180), 0, 0, 8, (float) Math.sin(now * .05) * 1.6f);      // (7.1b: it's square now, and one that turned would go through the hull: it goes slowly up and down around it)
			if (now % 4 == 0) puff(lv, dust(COLOR.get(x.brood), 2.6f), mid.add(0, -6, 0), 5, 1.4, 2.5, 0);
			if (now % 70 == 0) sound(lv, mid, "block.beacon.ambient", 5, 0.5f);
			if (mbar == null) { mbar = new ServerBossEvent(UUID.randomUUID(), Component.literal("Vorn Mothership").withColor(COLOR.get(x.brood)), BossEvent.BossBarColor.GREEN, BossEvent.BossBarOverlay.NOTCHED_10); }
			mbar.setProgress(Math.max(0, f.getHealth() / f.getMaxHealth()));
			if (now % 20 == 0) for (ServerPlayer q : s.getPlayerList().getPlayers()) if (q.level() == lv && q.distanceTo(f) < 110) mbar.addPlayer(q); else mbar.removePlayer(q);
			if (p != null && --x.spawn <= 0) { x.spawn = 420; if (Present.watched("bm.vsauc").stream().filter(e -> e != f && e.level() == lv && e.distanceTo(f) < 90).count() < 2) { next = "vs"; run(lv, mid.add(0, -5, 0), "function bm:p32/spawn/saucer"); next = null; sound(lv, mid, "block.piston.extend", 4, 0.5f); } }
		} else if (now % 5 == 0) puff(lv, dust(COLOR.get(x.brood), 1.4f), mid.add(Math.sin(Math.toRadians(x.yaw)) * 3.4, -0.2, -Math.cos(Math.toRadians(x.yaw)) * 3.4), 3, 0.5, 0.2, 0);
		if (p == null || --x.fire > 0 || p.distanceTo(f) > 40) return;
		x.fire = big ? 110 : 95;
		for (int i = 0; i < 3; i++) later(i * 7, () -> { if (f.isAlive()) as(f, "function bm:p32/sauc/fire"); });
	}
	/** the owner: "suppress boss spawns if an elite vorn spawns": the pack sends its own once a night, if this says that it hasn't yet */
	static void noBoss(MinecraftServer s) { var o = s.getScoreboard().getObjective("bm.bm"); if (o != null && score(s, "#iboss") == 0) s.getScoreboard().getOrCreatePlayerScore(net.minecraft.world.scores.ScoreHolder.forNameOnly("#iboss"), o).set(1); }
	/** one invasion night in four, once: over somebody who can see the sky */
	private static void mother(MinecraftServer s, boolean inv) {
		if (!inv) { mday = -1; mcome = false; if (mbar != null && Present.watched("bm.vsauc").stream().noneMatch(e -> e.entityTags().contains("bm.ufo_vm"))) { mbar.removeAllPlayers(); mbar = null; } return; }
		long day = score(s, "#day");
		if (mday != day && mday < 0) { mday = day; mcome = rnd(100) < 25; }
		if (net.blackmarket.companion.life.Duel.elite(s)) return;                                  // (one great thing at a time)
		if (!mcome || score(s, "#tod") < 14200 || rnd(12) != 0) return;
		List<ServerPlayer> can = new ArrayList<>(); for (ServerPlayer p : s.overworld().players()) if (fair(p) && s.overworld().canSeeSky(p.blockPosition()) && !net.blackmarket.companion.life.Wards.vornSafe(p)) can.add(p);
		if (!can.isEmpty() && send(can.get(rnd(can.size())), "vm")) mcome = false;
	}
	static boolean send(ServerPlayer p, String kind) {
		ServerLevel lv = p.level(); double a = rnd(0, 6.28), r = kind.equals("vm") ? 46 : 24, x = p.getX() + Math.cos(a) * r, z = p.getZ() + Math.sin(a) * r; Vec3 at = new Vec3(x, Math.max(p.getY(), floor(lv, x, z)) + (kind.equals("vm") ? 40 : 16), z);
		if (!lv.isLoaded(BlockPos.containing(at)) || at.y > lv.getMaxY() + 40) return false;
		Set<Entity> had = Collections.newSetFromMap(new IdentityHashMap<>()); had.addAll(Present.watched("bm.vsauc"));
		run(lv, at, "function bm:p32/spawn/saucer");
		for (Entity e : lv.getEntitiesOfClass(Phantom.class, new net.minecraft.world.phys.AABB(at, at).inflate(4), q -> q.entityTags().contains("bm.vsauc") && !q.entityTags().contains(DONE) && !had.contains(q))) {
			next = kind; dress((Phantom) e, true);
			if (kind.equals("vm")) for (ServerPlayer q : lv.players()) if (q.distanceToSqr(at) < 160 * 160) { q.sendSystemMessage(Component.literal("The stars go out, one after another. A Vorn Mothership is over you.").withColor(0x7DFF6A)); sound(lv, q.position().add(0, 12, 0), "entity.wither.spawn", 0.8f, 0.5f); }
			return true;
		}
		return false;
	}
	/** hulls of their own for the two that are bosses */
	private static void boss(String tag, String m, float scale) {
		for (Entity e : Present.watched(tag)) for (Entity q : e.getPassengers()) if (q instanceof Display.ItemDisplay d && model(d).startsWith("ufo3d")) { model(d, m); look(d, scale); if (e instanceof Phantom f) shape(d, 0, 0, 0, scale, (float) (f.getY() + f.getBbHeight() / 2 - d.getY())); }
	}

	// ================================================================ and down they come
	static final class Bit { Display.ItemDisplay d; Vec3 p, v; float yaw, spin, tilt, roll, way, scale; boolean still; }
	static final class Wreck { ServerLevel lv; final List<Bit> hull = new ArrayList<>(), scraps = new ArrayList<>(); String mark; int age, down = -1, blown = -1, size, color; double half; }
	static final List<Wreck> WRECKS = new ArrayList<>();

	private static void died(LivingEntity e, Entity by) {
		if (!(e instanceof Phantom f) || !(f.level() instanceof ServerLevel lv)) return;
		var t = f.entityTags(); boolean ab = t.contains("bm.vb_abductor"), ov = t.contains("bm.vb_overseer");
		if (!t.contains("bm.vsauc") && !ab && !ov) return;
		Fly x = FLY.remove(f); String k = ab ? "vb" : ov ? "vo" : x == null ? "vs" : x.kind, b = x == null ? ov ? "ember" : "hive" : x.brood;
		if (t.contains(RAID)) for (Ship s : SHIPS) if (s.raiders.remove(f)) { ServerPlayer p = by instanceof ServerPlayer q ? q : by instanceof TamableAnimal a && a.getOwner() instanceof ServerPlayer q ? q : null; if (p != null) s.helped.add(p.getUUID()); }
		if (f.getY() < lv.getMinY() - 20) { if (x != null && x.ring != null) x.ring.discard(); return; }
		for (Entity q : List.copyOf(f.getPassengers())) if (q instanceof Display) q.discard();
		Vec3 mid = f.position().add(0, f.getBbHeight() / 2, 0); Wreck w = new Wreck(); w.lv = lv; w.mark = "v"; w.color = COLOR.get(b); w.size = switch (k) { case "vs" -> 1; case "vw" -> 2; case "va", "ve" -> 3; case "vm" -> 4; default -> 3; };
		float sc = switch (k) { case "vs" -> 2.6f; case "vw" -> 3f; case "va" -> 3.6f; case "ve" -> 4f; case "vm" -> 8f; case "vb" -> 4.4f; default -> 5.8f; };
		Vec3 go = f.getDeltaMovement().multiply(1, 0, 1); if (go.length() < 0.1) go = new Vec3(rnd(-1, 1), 0, rnd(-1, 1)).normalize().scale(w.size > 2 ? 0.1 : 0.28);
		w.hull.add(bit(part(lv, mid, k.equals("vo") ? "ufo_vo_ember" : "ufo_" + k + "_" + b, sc, true), mid, go.add(0, w.size > 2 ? 0 : 0.12, 0), (float) Math.toRadians(f.getYRot() + 180), sc, w.size));
		if (x != null && x.ring != null) { Bit r = bit(x.ring, mid, go.scale(-1.6).add(0, 0.02, 0), now * 0.02f, 8, w.size); r.roll *= 2.2f; w.hull.add(r); }
		w.half = sc * switch (k) { case "vm", "vo" -> 0.35; case "vb" -> 0.5; default -> 0.16; };
		WRECKS.add(w); boom(w, mid, 0.6f);
		UfoWar.lost(f, by, k);
		if (k.equals("ve")) { for (int i = 0; i < 4; i++) run(lv, mid, "loot spawn " + xyz(mid) + " loot bm:p32/saucer"); run(lv, mid, "loot spawn " + xyz(mid) + " loot bm:gv/skiff_part"); }
		if (k.equals("va")) { for (int i = 0; i < 3; i++) run(lv, mid, "loot spawn " + xyz(mid) + " loot bm:p32/saucer"); if (rnd(100) < 40) run(lv, mid, "loot spawn " + xyz(mid) + " loot bm:gv/skiff_part"); }
		if (k.equals("vw")) run(lv, mid, "loot spawn " + xyz(mid) + " loot bm:p32/saucer");
		if (k.equals("vm")) { for (int i = 0; i < 5; i++) run(lv, mid, "loot spawn " + xyz(mid) + " loot bm:p32/saucer"); run(lv, mid, "loot spawn " + xyz(mid) + " loot bm:gv/skiff_part"); if (mbar != null) { mbar.removeAllPlayers(); mbar = null; } }
	}
	static String xyz(Vec3 p) { return String.format(java.util.Locale.ROOT, "%.2f %.2f %.2f", p.x, p.y, p.z); }
	static Bit bit(Display.ItemDisplay d, Vec3 p, Vec3 v, float yaw, float scale, int size) {
		Bit b = new Bit(); b.d = d; b.p = p; b.v = v; b.yaw = yaw; b.scale = scale; b.spin = (float) (rnd(0.05, 0.11) / Math.max(1, size * 0.8)) * (rnd(2) == 0 ? 1 : -1); b.roll = (float) (rnd(0.008, 0.016) / Math.max(1, size * 0.6)); b.way = (float) rnd(0, 6.28); return b;
	}
	static void boom(Wreck w, Vec3 at, float k) {
		puff(w.lv, ParticleTypes.EXPLOSION, at, 2 + w.size * 2, w.size * k, w.size * 0.4 * k, 0); puff(w.lv, ParticleTypes.LARGE_SMOKE, at, 10 * w.size, w.size * k, 0.5, 0.05); puff(w.lv, ParticleTypes.ELECTRIC_SPARK, at, 14 * w.size, w.size * k, 0.6, 0.5); puff(w.lv, dust(w.color, 2.4f), at, 12 * w.size, w.size * k, 0.6, 0);
		sound(w.lv, at, "entity.generic.explode", 1.4f + w.size * 0.6f, (float) rnd(0.9, 1.3) - w.size * 0.1f);
	}
	private static void shed(Wreck w, Vec3 at, int n, double up) {
		for (int i = 0; i < n && w.scraps.size() < 14; i++) { float s = (float) rnd(0.5, 0.9) * (0.7f + w.size * 0.35f); Bit b = bit(part(w.lv, at, "ufo_scrap" + (1 + rnd(3)) + "_" + w.mark, s, true), at, new Vec3(rnd(-0.3, 0.3), rnd(up * 0.5, up), rnd(-0.3, 0.3)), (float) rnd(0, 6), s, 1); b.spin *= 3; b.roll *= 14; w.scraps.add(b); }
	}
	private static boolean solid(ServerLevel lv, Vec3 p) { BlockPos b = BlockPos.containing(p); var s = lv.getBlockState(b); return !s.getCollisionShape(lv, b).isEmpty(); }
	private static boolean wet(ServerLevel lv, Vec3 p) { return !lv.getFluidState(BlockPos.containing(p)).isEmpty(); }

	private static boolean wreck(Wreck w) {
		w.age++; Bit h = w.hull.get(0); ServerLevel lv = w.lv;
		if (w.down < 0) {
			double g = w.size > 2 ? 0.0085 : 0.02;
			for (Bit b : w.hull) {
				if (b.still) continue;
				b.v = new Vec3(b.v.x * 0.995, Math.max(w.size > 2 ? -0.6 : -1.05, b.v.y - g), b.v.z * 0.995); b.p = b.p.add(b.v); b.yaw += b.spin; b.spin *= 1.006f; b.tilt = Math.min(w.size > 2 ? 0.42f : 0.85f, b.tilt + b.roll);
				if (b != h && (solid(lv, b.p.add(0, -0.5, 0)) || wet(lv, b.p))) { b.still = true; boom(w, b.p, 0.8f); shed(w, b.p, 3, 0.4); }      // (a mothership's ring, away on its own)
				b.d.setPos(b.p); shape(b.d, b.yaw, b.tilt, b.way, b.scale, 0);
			}
			double r = w.size * 0.9;
			puff(lv, ParticleTypes.LARGE_SMOKE, h.p, 3 * w.size, r * 0.5, 0.3, 0.02); puff(lv, ParticleTypes.FLAME, h.p, 2 * w.size, r * 0.5, 0.3, 0.03); if (w.age % 2 == 0) puff(lv, ParticleTypes.CAMPFIRE_COSY_SMOKE, h.p.add(0, 0.5, 0), w.size, r * 0.4, 0.2, 0.01);
			if (w.age % 3 == 0) puff(lv, ParticleTypes.ELECTRIC_SPARK, h.p, 4 * w.size, r, 0.4, 0.4);
			if (w.age % 5 == 0) sound(lv, h.p, "block.beacon.ambient", 1.5f + w.size, Math.max(0.5f, 1.9f - w.age * 0.018f));                     // (the whine of it, down and down)
			if (w.age % (w.size > 2 ? 9 : 13) == 6) { Vec3 at = h.p.add(rnd(-r, r), rnd(-0.4, 0.6), rnd(-r, r)); boom(w, at, 0.4f); if (rnd(2) == 0) shed(w, at, 1, 0.5); h.spin += (float) rnd(-0.02, 0.02); }
			if (h.p.y < lv.getMinY() - 10 || !lv.isLoaded(BlockPos.containing(h.p))) return false;
			boolean hit = solid(lv, h.p.add(0, -w.half, 0)) || solid(lv, h.p) || solid(lv, h.p.add(h.v.normalize().scale(w.half + 0.4))), splash = !hit && wet(lv, h.p.add(0, -w.half, 0));
			if (hit || splash || w.age > 320) land(w, h, splash);
		} else if (w.mark.equals("v")) {
			// 6.4, the owner: "crashed vorn UFOs should explode shortly after crashing, instead of shrinking away": it lies there, something in it winds up, and up it goes. (Nothing's broken by it, and nobody's hurt.)
			int t = w.age - w.down, last = 46 + w.size * 10, left = last - t;
			if (w.blown < 0) {
				if (t % 2 == 0) puff(lv, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, h.p.add(0, 0.4, 0), 1, w.size * 0.4, 0.1, 0.012); if (t % 3 == 0) { puff(lv, ParticleTypes.FLAME, h.p, 3 * w.size, w.size * 0.6, 0.3, 0.03); puff(lv, ParticleTypes.LAVA, h.p, 1, w.size * 0.4, 0.2, 0); }
				if (t % Math.max(2, left / 5) == 0) { float up = 1 - left / (float) last; sound(lv, h.p, "block.note_block.bit", 1.2f + w.size * 0.3f, 0.7f + 1.3f * up); puff(lv, dust(w.color, 2.6f), h.p, 6 + (int) (14 * up) * w.size, w.size * 0.7, 0.4, 0); puff(lv, ParticleTypes.ELECTRIC_SPARK, h.p, 4 + (int) (16 * up), w.size * 0.7, 0.4, 0.5); }
				if (left < 16) shape(h.d, h.yaw + (float) rnd(-0.03, 0.03), h.tilt + (float) rnd(-0.03, 0.03), h.way, h.scale * (1 + 0.05f * (16 - left) / 16f), 0);                                  // (it shakes, and swells)
				if (left <= 0) {
					w.blown = w.age; Vec3 at = h.p.add(0, w.half * 0.5, 0); for (Bit b : w.hull) b.d.discard();
					puff(lv, ParticleTypes.EXPLOSION_EMITTER, at, 1 + w.size, w.size * 0.8, w.size * 0.4, 0); puff(lv, ParticleTypes.EXPLOSION, at, 6 * w.size, w.size, w.size * 0.5, 0); puff(lv, ParticleTypes.FLAME, at, 60 * w.size, w.size * 0.4, 0.4, 0.28); puff(lv, dust(w.color, 3.4f), at, 50 * w.size, w.size * 1.3, w.size * 0.7, 0); puff(lv, ParticleTypes.ELECTRIC_SPARK, at, 50 * w.size, w.size, 0.8, 1.1); puff(lv, ParticleTypes.LARGE_SMOKE, at, 36 * w.size, w.size, 0.8, 0.09);
					sound(lv, at, "entity.generic.explode", 3f + w.size, 0.75f); sound(lv, at, "entity.dragon_fireball.explode", 2f + w.size * 0.5f, 0.7f); sound(lv, at, "entity.lightning_bolt.thunder", 1.2f, 1.6f);
					for (Bit b : w.scraps) { b.still = false; Vec3 o = b.p.subtract(at).multiply(1, 0, 1); o = o.length() < 0.2 ? new Vec3(rnd(-1, 1), 0, rnd(-1, 1)) : o; b.v = o.normalize().scale(rnd(0.2, 0.5)).add(0, rnd(0.45, 0.9), 0); b.roll = (float) rnd(-0.3, 0.3); }
					w.scraps.removeIf(b -> { if (w.scraps.indexOf(b) > 7) { b.d.discard(); return true; } return false; }); shed(w, at, 5 + w.size, 1.1);
				}
			} else {
				int q = w.age - w.blown; if (q % 5 == 0) puff(lv, ParticleTypes.CAMPFIRE_COSY_SMOKE, h.p, w.size, w.size * 0.5, 0.2, 0.02);
				if (q > 70) { if (w.scraps.isEmpty()) return false; if (q % 5 == 0) { Bit b = w.scraps.remove(0); puff(lv, ParticleTypes.POOF, b.p, 5, 0.2, 0.15, 0.03); puff(lv, ParticleTypes.FLAME, b.p, 4, 0.1, 0.1, 0.04); sound(lv, b.p, "block.fire.extinguish", 0.4f, 1.5f); b.d.discard(); } }           // (what's left of it burns out, a bit at a time)
			}
		} else {
			int t = w.age - w.down, last = 130 + w.size * 45;
			if (t < last - 30) {
				if (t % 2 == 0) puff(lv, ParticleTypes.CAMPFIRE_SIGNAL_SMOKE, h.p.add(0, 0.4, 0), 1, w.size * 0.4, 0.1, 0.012); if (t % 4 == 0) { puff(lv, ParticleTypes.FLAME, h.p, 2 * w.size, w.size * 0.6, 0.3, 0.02); puff(lv, ParticleTypes.LAVA, h.p, 1, w.size * 0.4, 0.2, 0); }
				if (t % 24 == 8) { puff(lv, ParticleTypes.ELECTRIC_SPARK, h.p, 10, w.size * 0.5, 0.4, 0.4); sound(lv, h.p, "block.fire.extinguish", 0.6f, 0.6f); } if (t % 30 == 0) sound(lv, h.p, "block.fire.ambient", 1.2f, 0.8f);
			} else {
				float k = Math.max(0, (last - t) / 30f); for (Bit b : w.hull) shape(b.d, b.yaw, b.tilt, b.way, Math.max(0.01f, b.scale * k), 0); for (Bit b : w.scraps) shape(b.d, b.yaw, b.tilt, b.way, Math.max(0.01f, b.scale * k), 0);
				if (t % 3 == 0) puff(lv, ParticleTypes.POOF, h.p, 3 * w.size, w.size * 0.7, 0.4, 0.02);
			}
			if (t >= last) return false;
		}
		for (Bit b : w.scraps) if (!b.still) {
			b.v = b.v.multiply(0.98, 1, 0.98).add(0, -0.045, 0); Vec3 to = b.p.add(b.v);
			if (solid(lv, to.add(0, -0.15, 0))) { if (b.v.y < -0.22) { b.v = new Vec3(b.v.x * 0.5, -b.v.y * 0.35, b.v.z * 0.5); b.roll *= 0.4f; to = b.p; } else { b.still = true; to = b.p; } }
			b.p = to; b.yaw += b.spin; b.tilt += b.roll; b.d.setPos(b.p); shape(b.d, b.yaw, b.tilt, b.way, b.scale, 0); if (w.age % 3 == 0) puff(lv, ParticleTypes.SMOKE, b.p, 1, 0.05, 0.05, 0.01);
			if (b.p.y < lv.getMinY() - 10) b.still = true;
		}
		return true;
	}
	private static void land(Wreck w, Bit h, boolean splash) {
		w.down = w.age; ServerLevel lv = w.lv; Vec3 p = h.p;
		if (splash) { puff(lv, ParticleTypes.SPLASH, p, 120 * w.size, w.size, 0.6, 0.4); puff(lv, ParticleTypes.BUBBLE_POP, p, 40 * w.size, w.size, 0.4, 0.1); sound(lv, p, "entity.generic.splash", 3, 0.5f); }
		else { puff(lv, ParticleTypes.EXPLOSION_EMITTER, p, w.size, w.size * 0.5, 0.2, 0); for (int i = 0; i < 24 + w.size * 12; i++) { double a = Math.PI * 2 * i / (24 + w.size * 12); for (ServerPlayer q : lv.players()) if (q.position().distanceToSqr(p) < 160 * 160) lv.sendParticles(q, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, true, p.x + Math.cos(a) * w.size, p.y - w.half + 0.3, p.z + Math.sin(a) * w.size, 0, Math.cos(a), 0.05, Math.sin(a), 0.12 + w.size * 0.05); } }
		boom(w, p, 1.1f); shed(w, p.add(0, 0.5, 0), 3 + w.size * 2, 0.7); sound(lv, p, "block.anvil.land", 1.6f, 0.5f); sound(lv, p, "entity.iron_golem.death", 1.2f + w.size * 0.4f, 0.5f);
		h.p = p.add(0, -w.half * (w.size > 2 ? 0.6 : 0.35), 0); h.still = true; h.tilt = Math.max(h.tilt, 0.24f); h.d.setPos(h.p); shape(h.d, h.yaw, h.tilt, h.way, h.scale, 0);
	}

	// ================================================================ the Donadians
	private static final class Ship { final UfoWar.Hop hop = new UfoWar.Hop();
		ServerLevel lv; String kind, paint, state = "cruise"; Entity anchor; UUID who; Vec3 p, home; float yaw, a = (float) rnd(0, 6.28), scale; double r = rnd(32, 58), high = rnd(-34, 6); int side = rnd(2) == 0 ? 1 : -1, t, wink;
		float hp, max; boolean raided; Display.ItemDisplay hull, ring; ServerBossEvent bar; final Set<Phantom> raiders = Collections.newSetFromMap(new IdentityHashMap<>()); final Set<UUID> helped = new HashSet<>();
		String name() { return kind.equals("dc") ? "Donadian Cruiser" : "Donadian Skimmer"; }
	}
	private static final List<Ship> SHIPS = new ArrayList<>();
	private static final Map<UUID, Long> CAME = new HashMap<>();

	private static Ship ship(ServerLevel lv, Vec3 at, Entity anchor, String kind) {
		Ship x = new Ship(); x.lv = lv; x.kind = kind; x.paint = any(PAINT); x.p = at; x.anchor = anchor; x.home = anchor == null ? at : anchor.position(); x.scale = kind.equals("dc") ? 2.9f : 2.5f; x.hp = x.max = kind.equals("dc") ? 130 : 90;
		x.hull = part(lv, at, "ufo_" + kind + "_" + x.paint, x.scale, true); if (kind.equals("dc")) x.ring = part(lv, at, "ufo_dc_ring_" + x.paint, x.scale, true);
		SHIPS.add(x); return x;
	}
	/** every five seconds: a few about each ally mothership that somebody's near */
	private static void patrol(MinecraftServer s, boolean inv) {
		for (Entity h : Present.watched("bm.xholo")) {
			if (!(h.level() instanceof ServerLevel lv) || near(lv, h.position(), 190, false) == null || Present.watched("bm.dread_core").stream().anyMatch(d -> d.level() == lv && d.distanceTo(h) < 10)) continue;      // (a Dreadnought's: the Vorn's own)
			long n = SHIPS.stream().filter(x -> x.anchor == h).count();
			if (n >= 4 || rnd(3) != 0) continue;
			double a = rnd(0, 6.28); Vec3 at = h.position().add(Math.cos(a) * 80, rnd(-20, 10), Math.sin(a) * 80);
			if (lv.isLoaded(BlockPos.containing(at))) ship(lv, at, h, rnd(4) == 0 ? "dc" : "ds");
		}
		if (!inv) { CAME.clear(); return; }
		int tod = score(s, "#tod");
		for (ServerPlayer p : s.overworld().players()) {
			if (!fair(p) || !s.overworld().canSeeSky(p.blockPosition())) continue;
			Ship by = null; for (Ship x : SHIPS) if (x.lv == p.level() && !x.raided && x.state.equals("cruise") && x.p.distanceToSqr(p.position()) < 90 * 90) by = x;
			if (by != null && rnd(5) == 0) { raid(by, p); continue; }
			// (and wherever you are, one night in two: one that didn't get away)
			if (by != null || tod < 14400 || tod > 21500 || rnd(20) != 0 || SHIPS.stream().anyMatch(x -> p.getUUID().equals(x.who))) continue;
			if (CAME.putIfAbsent(p.getUUID(), rnd(2) == 0 ? 1L : 0L) == null && CAME.get(p.getUUID()) == 1L) distress(p);
		}
	}
	private static boolean distress(ServerPlayer p) {
		ServerLevel lv = p.level(); double a = rnd(0, 6.28), x = p.getX() + Math.cos(a) * 55, z = p.getZ() + Math.sin(a) * 55; Vec3 at = new Vec3(x, Math.max(p.getY(), floor(lv, x, z)) + 26, z);
		if (!lv.isLoaded(BlockPos.containing(at))) return false;
		raid(ship(lv, at, null, rnd(5) == 0 ? "dc" : "ds"), p); return true;
	}
	private static void raid(Ship x, ServerPlayer p) {
		x.raided = true; x.state = "raid"; x.t = 0; x.who = p.getUUID(); int n = x.kind.equals("dc") ? 4 : 3;
		for (int i = 0; i < n; i++) {
			Vec3 at = x.p.add(Math.cos(i * 2.1) * 12, 5, Math.sin(i * 2.1) * 12); run(x.lv, at, "function bm:p32/spawn/saucer");
			for (Phantom f : x.lv.getEntitiesOfClass(Phantom.class, new net.minecraft.world.phys.AABB(at, at).inflate(4), q -> q.entityTags().contains("bm.vsauc") && !q.entityTags().contains(DONE))) { f.addTag(RAID); dress(f, true); f.setNoAi(true); f.setPersistenceRequired(); x.raiders.add(f); }
		}
		if (x.raiders.isEmpty()) { x.state = "cruise"; return; }
		x.bar = new ServerBossEvent(UUID.randomUUID(), Component.literal(x.name() + " under attack!").withColor(COLOR.get(x.paint)), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS); x.bar.addPlayer(p);
		p.sendSystemMessage(Component.literal("A " + x.name() + " is under attack! Shoot down the Vorn scouts chasing it.").withColor(COLOR.get(x.paint))); sound(x.lv, p.position(), "block.bell.use", 1.2f, 1.6f);
	}
	private static void move(Ship x, Vec3 to, double top, float turn) {
		Vec3 way = to.subtract(x.p); if (way.length() > top) way = way.normalize().scale(top);
		if (way.horizontalDistance() > 0.05) x.yaw = ease(x.yaw, yaw(Vec3.ZERO, way), turn);
		x.p = x.p.add(way); x.hull.setPos(x.p);
		if (now % 2 == 0) { float y = (float) Math.toRadians(x.yaw + 180), lean = (float) Math.min(0.2, way.horizontalDistance() * 0.4); shape(x.hull, y, -lean, 0, x.scale, 0); if (x.ring != null) shape(x.ring, y, -lean, 0, x.scale, (float) Math.sin(now * .07) * .12f * x.scale); }
		if (x.ring != null) x.ring.setPos(x.p);
	}
	/** false: it's gone */
	private static boolean ship(MinecraftServer s, Ship x, boolean inv) {
		x.t++; ServerLevel lv = x.lv;
		if (x.hull.isRemoved() || !lv.isLoaded(BlockPos.containing(x.p))) return false;
		ServerPlayer p = x.who == null ? null : s.getPlayerList().getPlayer(x.who); if (p != null && p.level() != lv) p = null;
		if (now % 4 == 0) puff(lv, dust(COLOR.get(x.paint), 1.3f), x.p.add(0, -0.8, 0), 1, 0.4, 0.1, 0);
		switch (x.state) {
			case "cruise" -> {
				if (x.anchor != null && x.anchor.isRemoved() || now % 100 == 0 && near(lv, x.p, 230, false) == null) return false;
				x.a += 0.0062f * x.side; double lo = x.high + Math.sin(now / 260.0 + x.r) * 12;
				ServerPlayer n = now % 10 == 0 || x.wink > 0 ? near(lv, x.p, 12, false) : null;
				// (now and then, one comes down for a look at whoever's below)
				ServerPlayer under = x.r > 45 ? near(lv, new Vec3(x.home.x, lv.getSeaLevel(), x.home.z), 110, false) : null; Vec3 mid = under != null && (now / 1200 + (int) x.r) % 3 == 0 ? under.position().add(0, 16, 0) : x.home.add(0, lo, 0); double r = mid == x.home ? x.r : under != null ? 24 : x.r;
				Vec3 to = mid.add(Math.cos(x.a) * r, 0, Math.sin(x.a) * r); to = new Vec3(to.x, Math.max(to.y, floor(lv, to.x, to.z) + 7), to.z); move(x, to, 0.42, 0.06f);
				if (n != null && x.wink <= 0) { x.wink = 600; sound(lv, x.p, "block.note_block.chime", 1.2f, 1.2f); later(5, () -> sound(lv, x.p, "block.note_block.chime", 1.2f, 1.8f)); puff(lv, dust(COLOR.get(x.paint), 2f), x.p, 24, 1.6, 0.2, 0); }      // (hello)
				if (x.wink > 0) x.wink--;
			}
			case "raid" -> {
				x.raiders.removeIf(f -> !f.isAlive() || f.isRemoved());
				if (x.bar != null) x.bar.setProgress(Math.max(0, x.hp / x.max));
				if (x.raiders.isEmpty()) { if (x.bar != null) { x.bar.removeAllPlayers(); x.bar = null; } x.state = p != null && x.helped.contains(x.who) ? "thanks" : "leave"; x.t = 0; break; }
				if (!inv && x.t > 200 || p == null || x.t > 4000) { free(x); x.state = "leave"; x.t = 0; break; }
				Vec3 c = p.position(); x.p = UfoWar.hop(lv, x.hop, x.p, UfoWar.over(lv, x.p, c.y, 13), 1.3, 26, COLOR.get(x.paint), () -> { double a = rnd(0, 6.28), r = rnd(9, 20); return new Vec3(c.x + Math.cos(a) * r, 0, c.z + Math.sin(a) * r); }); if (!x.raiders.isEmpty()) x.yaw = ease(x.yaw, yaw(x.p, x.raiders.iterator().next().position()), .2f); move(x, x.p, 0, 0);
				int i = 0;
				for (Phantom f : x.raiders) {
					Fly y0 = fly(f); f.setPos(UfoWar.hop(lv, y0.hop, f.position(), x.p.y + 2 + (i % 2) * 2.5, 1.7, 16, COLOR.get(y0.brood), () -> { double a = rnd(0, 6.28), r = rnd(7, 13); return new Vec3(x.p.x + Math.cos(a) * r, 0, x.p.z + Math.sin(a) * r); })); f.setDeltaMovement(Vec3.ZERO); float y = yaw(f.position(), x.p); f.setYRot(y); f.setYHeadRot(y); f.setYBodyRot(y);
					if ((now + i * 17) % 44 == 0) { shot(lv, f.position().add(0, f.getBbHeight() / 2, 0), x.p, COLOR.get(fly(f).brood)); x.hp -= 2; if (rnd(3) == 0) puff(lv, ParticleTypes.LARGE_SMOKE, x.p, 6, 0.6, 0.3, 0.03); }
					i++;
				}
				if (x.hp < x.max * 0.4 && now % 3 == 0) puff(lv, ParticleTypes.LARGE_SMOKE, x.p, 2, 0.5, 0.2, 0.02);
				if (x.hp <= 0) { down(x); p.sendSystemMessage(Component.literal("The " + x.name() + " is going down!").withColor(0xFF9A8A)); return false; }
			}
			case "thanks" -> {
				if (p == null || x.t > 900) { x.state = "leave"; x.t = 0; break; }
				Vec3 in = p.getLookAngle().multiply(1, 0, 1).normalize().scale(4.5), to = p.position().add(in); to = new Vec3(to.x, Math.max(p.getY() + 6.5, floor(lv, to.x, to.z) + 5), to.z);
				boolean by = x.p.distanceTo(to) < 1.6; if (x.wink != -7) move(x, to, 0.45, 0.1f); else move(x, x.p, 0.1, 0);
				if (by && x.wink != -7) { x.wink = -7; x.t = 0; sound(lv, x.p, "block.beacon.activate", 1.4f, 1.7f); }
				if (x.wink == -7) {
					double fl = floor(lv, x.p.x, x.p.z); for (double y = x.p.y - 1; y > fl; y -= 0.5) if (rnd(2) == 0) puff(lv, dust(COLOR.get(x.paint), 1.6f), new Vec3(x.p.x, y, x.p.z), 1, 0.35, 0.1, 0);
					if (x.t == 34) gift(x, p, new Vec3(x.p.x, x.p.y - 1.4, x.p.z)); if (x.t > 90) { x.state = "leave"; x.t = 0; }
				}
			}
			default -> {
				Vec3 up = x.anchor != null ? x.p : x.p.add(Math.cos(x.a) * 20, 14, Math.sin(x.a) * 20);
				if (x.anchor != null && !x.anchor.isRemoved()) { x.state = "cruise"; x.wink = 0; x.hp = x.max; x.helped.clear(); break; }
				move(x, up, 0.3 + x.t * 0.012, 0.05f); if (x.t > 150) { puff(lv, ParticleTypes.END_ROD, x.p, 14, 0.6, 0.3, 0.2); sound(lv, x.p, "entity.firework_rocket.launch", 3, 1.6f); return false; }
			}
		}
		return true;
	}
	static void shot(ServerLevel lv, Vec3 a, Vec3 b, int c) { Vec3 d = b.subtract(a); int n = (int) (d.length() * 2); for (int i = 1; i < n; i++) puff(lv, dust(c, 1f), a.add(d.scale(i / (double) n)), 1, 0, 0, 0); puff(lv, ParticleTypes.ELECTRIC_SPARK, b, 5, 0.5, 0.2, 0.2); sound(lv, a, "entity.guardian.attack", 0.9f, 1.7f); }
	/** the Vorn have nobody left to chase: they're anybody's */
	private static void free(Ship x) { for (Phantom f : x.raiders) { f.setNoAi(false); f.removeTag(RAID); } x.raiders.clear(); if (x.bar != null) { x.bar.removeAllPlayers(); x.bar = null; } }
	private static void down(Ship x) {
		free(x); Wreck w = new Wreck(); w.lv = x.lv; w.mark = "d"; w.color = COLOR.get(x.paint); w.size = x.kind.equals("dc") ? 2 : 1; w.half = x.scale * 0.2; Vec3 go = new Vec3(rnd(-0.25, 0.25), 0.08, rnd(-0.25, 0.25));
		w.hull.add(bit(x.hull, x.p, go, (float) Math.toRadians(x.yaw + 180), x.scale, w.size)); if (x.ring != null) w.hull.add(bit(x.ring, x.p, go.scale(-1.5), 0, x.scale, w.size)); x.hull = null; x.ring = null; WRECKS.add(w); boom(w, x.p, 0.6f);
	}
	private static void gift(Ship x, ServerPlayer p, Vec3 at) {
		String[] c = { "xenite_green", "xenite_violet", "xenite_cyan" }; int n = x.kind.equals("dc") ? 9 : 6; for (int i = 0; i < n; i++) run(x.lv, at, "loot spawn " + xyz(at) + " loot bm:items/" + any(c));
		boolean part = rnd(100) < (x.kind.equals("dc") ? 45 : 25); if (part) run(x.lv, at, "loot spawn " + xyz(at) + " loot bm:gv/skiff_part");
		sound(x.lv, at, "entity.experience_orb.pickup", 1.4f, 0.8f); sound(x.lv, at, "block.note_block.chime", 1.6f, 1.6f);
		p.sendSystemMessage(Component.literal("The " + x.name() + "'s pilot waves, and beams down Xenite Shards" + (part ? " and a skiff part" : "") + ". Thank you!").withColor(COLOR.get(x.paint)));
	}

	// ================================================================
	private record Later(int at, Runnable r) {}
	private static final List<Later> LATER = new ArrayList<>();
	static void later(int t, Runnable r) { LATER.add(new Later(now + t, r)); }

	private static void tick(MinecraftServer s) {
		if (!STRAY.isEmpty()) { for (Entity e : List.copyOf(STRAY)) if (!MINE.contains(e)) e.discard(); STRAY.clear(); }
		if (!LATER.isEmpty()) for (Later l : List.copyOf(LATER)) if (now >= l.at) { LATER.remove(l); l.r.run(); }
		boolean inv = score(s, "#inv") == 1; tonight = inv;
		for (Entity e : Present.watched("bm.vsauc")) if (e instanceof Phantom f) vorn(s, f, inv);
		if (now % 10 == 0) { boss("bm.vb_abductor", "ufo_vb_hive", 4.4f); boss("bm.vb_overseer", "ufo_vo_ember", 5.8f); FLY.keySet().removeIf(f -> { if (!f.isRemoved()) return false; return true; }); }
		UfoWar.tick(s, inv); Fleet.tick(s, inv);
		if (now % 20 == 3) mother(s, inv);
		if (now % 100 == 7) { patrol(s, inv); MINE.removeIf(Entity::isRemoved); }
		for (Ship x : List.copyOf(SHIPS)) if (!ship(s, x, inv)) { SHIPS.remove(x); if (!x.raiders.isEmpty()) free(x); if (x.bar != null) x.bar.removeAllPlayers(); if (x.hull != null) x.hull.discard(); if (x.ring != null) x.ring.discard(); }
		for (Wreck w : List.copyOf(WRECKS)) if (!wreck(w)) { WRECKS.remove(w); for (Bit b : w.hull) b.d.discard(); for (Bit b : w.scraps) b.d.discard(); }
	}

	/** /bmcompanion ship scout|warship|breaker|mothership|donadian|cruiser|distress|battle|guards|harvester|fleet|crash (operators) */
	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		var h = Commands.literal("ship").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)));
		for (String k : new String[] { "scout", "warship", "mothership", "donadian", "cruiser", "distress", "crash", "breaker", "battle", "guards", "harvester", "fleet" }) h.then(Commands.literal(k).executes(ctx -> {
			ServerPlayer p = ctx.getSource().getPlayerOrException(); ServerLevel lv = p.level();
			later(1, () -> {
				Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(14)).add(0, 10, 0);
				switch (k) {
					case "scout" -> send(p, "vs"); case "warship" -> send(p, "vw"); case "mothership" -> send(p, "vm"); case "distress" -> distress(p); case "breaker" -> send(p, "va"); case "harvester" -> send(p, "ve"); case "fleet" -> Fleet.force(p); case "battle" -> UfoWar.force(p); case "guards" -> UfoWar.guard(p);
					case "donadian", "cruiser" -> { Ship x = ship(lv, at, null, k.equals("cruiser") ? "dc" : "ds"); x.home = p.position().add(0, 10, 0); x.r = 14; x.high = 0; }
					default -> { for (Ship x : List.copyOf(SHIPS)) if (x.p.distanceToSqr(p.position()) < 80 * 80) { down(x); SHIPS.remove(x); } for (Entity e : Present.watched("bm.vsauc")) if (e.level() == lv && e.distanceTo(p) < 90 && e instanceof Phantom f) f.hurtServer(lv, lv.damageSources().playerAttack(p), 9999); }
				}
			});
			ctx.getSource().sendSuccess(() -> Component.literal("Ship: " + k), false); return 1;
		}));
		return h;
	}
}
