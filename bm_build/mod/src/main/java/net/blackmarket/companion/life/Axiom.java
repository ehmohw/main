package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 5.6: AXIOM'S WORKS. The owner: "It can be given different smelted ores/minerals to unlock new attacks based off of those items. Its eyes change colors to match the attack it's about to use", "I wanna be able to ride Axiom (who can break 3x3 walls and suck in
 * ores/ingots/minerals/stone into a dedicated storage bin for you (in his UI)."
 *   Ores: right-click it with one, and it's learned that one's blow for good (ORES). In a fight, every few seconds, its eyes go that color; most of a second later, the blow.
 *   Riding: sneak + left-click it (Mounts), or the button. Walk to walk it, sprint to run it, jump to jump, sneak to get off.
 *   6.0, FLYING. The owner: "Axiom can fly. The 4 legs can morph into jet boosters. He's a fast flyer, too. And he works as a portable platform (like a happy ghast) if you dismount in mid-air", "He can fly fast enough to follower you at max elytra speed ... If he starts falling behind,
 *   he'll boost forward ... He will allow 2 followers (of appropriate size) to mount him so they can fly with you". Ridden: jump again (or keep it held) in the air. Off him up there, he hangs where he is, flat, with a deck to stand on (an interaction the game takes for solid: SeatMixin), till you've
 *   stepped off. Not ridden: he goes up when you do (an elytra, or flying), and along the ground too if you've left him far behind. His legs are other models up there (jet_art.py), and all of how he moves is the client's (life/Stomp).
 *   Digging (off till it's turned on): ridden into a wall, it goes through it three by three, by the same rules as your own pickaxe: nothing guarded, nothing that holds things, nothing that can't be broken.
 *   The bin: 54 slots, kept by player, whether Axiom's out or not. What it picks up off the ground near it: nothing, ores and metals, or stone as well.
 * Its page is behind "Axiom's works" on its front page (Front; codes 100390-100399, through Rooms.action). Kept in bmcompanion_axiom.json.
 */
public final class Axiom {
	private Axiom() {}
	static final int CODE = 100390, LAST = 100399;
	private record Ore(String name, int col, String tells, Set<String> items) {}
	private static final Map<String, Ore> ORES = new LinkedHashMap<>();
	static {
		ORES.put("iron", new Ore("Iron", 0xD8D8D8, "Rivet Volley: a hard straight line of them, 8 damage", Set.of("iron_ingot", "raw_iron")));
		ORES.put("copper", new Ore("Copper", 0xE0905A, "Live Wire: lightning that jumps to three monsters, 6 each", Set.of("copper_ingot", "raw_copper")));
		ORES.put("gold", new Ore("Gold", 0xFFD75A, "Gilded Hammer: 8 damage, and gold flies off it", Set.of("gold_ingot", "raw_gold")));
		ORES.put("redstone", new Ore("Redstone", 0xFF4A3A, "Overcharge: 5 damage, and it moves and hits faster for 8 seconds", Set.of("redstone")));
		ORES.put("lapis", new Ore("Lapis", 0x4A6AFF, "Binding: 5 damage, held where it stands, and experience for you", Set.of("lapis_lazuli")));
		ORES.put("emerald", new Ore("Emerald", 0x3AE07A, "Fair Trade: 6 damage, and you're healed", Set.of("emerald")));
		ORES.put("diamond", new Ore("Diamond", 0x6AF0F0, "Cutting Edge: 14 damage to one", Set.of("diamond")));
		ORES.put("amethyst", new Ore("Amethyst", 0xB07AFF, "Resonance: 5 to everything near it, and weakened", Set.of("amethyst_shard")));
		ORES.put("quartz", new Ore("Quartz", 0xF4ECE4, "Nether Shards: three hits of 3, burning", Set.of("quartz")));
		ORES.put("coal", new Ore("Coal", 0x8A8A92, "Furnace Breath: a cone of fire, 5 to all in it", Set.of("coal", "charcoal")));
	}
	private static final class Kept { Set<String> learned = new LinkedHashSet<>(); boolean dig; int take = 1; JsonElement bin; }
	private static Map<String, Kept> data = new HashMap<>(); private static MinecraftServer from; private static Path file; private static boolean dirty;
	private static final Gson GSON = new Gson();
	private static final Map<UUID, SimpleContainer> BIN = new HashMap<>();
	private static final class At { int next, blow = -1, over, dug, air, flew, off, said, stuck, near; boolean fly, held, chase, land; Vec3 hover, way = Vec3.ZERO, was; float yaw; net.minecraft.world.entity.Interaction deck; final List<TamableAnimal> riders = new ArrayList<>(); String ore = ""; boolean full; LivingEntity on; }
	private static final Map<TamableAnimal, At> ALL = new java.util.WeakHashMap<>();

	// ================================================================ kept
	private static void load() {
		MinecraftServer s = Life.server; if (s == null || from == s) return;
		from = s; data = new HashMap<>(); BIN.clear(); dirty = false; file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_axiom.json");
		try { if (Files.exists(file)) { Map<String, Kept> d = GSON.fromJson(Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, Kept>>() {}.getType()); if (d != null) data = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Axiom's bin didn't load", e); }
	}
	private static void save() {
		if (from == null || !dirty) return;
		for (var e : BIN.entrySet()) data.computeIfAbsent(e.getKey().toString(), k -> new Kept()).bin = Bags.write(from, e.getValue());
		try { Files.createDirectories(file.getParent()); Path t = file.resolveSibling(file.getFileName() + ".tmp"); Files.writeString(t, GSON.toJson(data)); Files.move(t, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); dirty = false; }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Axiom's bin didn't save", e); }
	}
	static void stopping() { for (var e : ALL.entrySet()) { undeck(e.getValue()); off(e.getKey(), e.getValue()); e.getKey().setNoGravity(false); } save(); BIN.clear(); ALL.clear(); from = null; }
	private static Kept of(ServerPlayer p) { load(); return data.computeIfAbsent(p.getStringUUID(), k -> new Kept()); }
	private static SimpleContainer bin(ServerPlayer p) {
		load(); return BIN.computeIfAbsent(p.getUUID(), u -> { SimpleContainer c = new SimpleContainer(54) { @Override public void setChanged() { super.setChanged(); dirty = true; } }; Bags.read(from, of(p).bin, c); return c; });
	}

	// ================================================================ given an ore; got on
	static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isShiftKeyDown()) return InteractionResult.PASS;
			Entity e = target instanceof net.minecraft.world.entity.Interaction i ? Touch.owner(i, p) : target;
			if (!(e instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem(); String bm = ChaosGem.bmId(held);
			if (bm != null || held.isEmpty()) return InteractionResult.PASS;
			String id = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
			for (var o : ORES.entrySet()) if (o.getValue().items().contains(id) && !of(p).learned.contains(o.getKey())) { learn(p, f, o.getKey(), held); return InteractionResult.SUCCESS; }
			return InteractionResult.PASS;
		});
	}
	private static boolean mine(TamableAnimal f) { return Crewed.key(f).equals("axiom"); }
	private static void learn(ServerPlayer p, TamableAnimal f, String ore, ItemStack held) {
		Ore o = ORES.get(ore); held.consume(1, p); of(p).learned.add(ore); dirty = true; eyes(f, ore); at(f).over = Life.now + 60; at(f).ore = ore;
		Life.at(f, "playsound minecraft:block.beacon.power_select neutral @a[distance=..20] ~ ~ ~ 1 1.3"); Life.at(f, "playsound minecraft:block.anvil.use neutral @a[distance=..20] ~ ~ ~ 0.5 1.5"); Life.particles(f, "minecraft:electric_spark", 24);
		p.sendSystemMessage(Component.literal("Axiom learned " + o.name() + ". ").withColor(o.col()).append(Component.literal(o.tells() + ".").withColor(0xC8C8C8)));
		if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, "ASSAY COMPLETE. " + o.name().toUpperCase(java.util.Locale.ROOT) + ": UNDERSTOOD. " + of(p).learned.size() + " OF " + ORES.size() + ".", Chatter.Kind.ANSWER);
	}
	private static At at(TamableAnimal f) { return ALL.computeIfAbsent(f, k -> new At()); }

	// ================================================================ each tick
	/** (Life, each tick, before it's sent) */
	static void run() {
		if (Life.server != null) Mounts.run(Life.server);
		ALL.entrySet().removeIf(e -> { if (e.getKey().isAlive() && !e.getKey().isRemoved()) return false; undeck(e.getValue()); off(e.getKey(), e.getValue()); return true; });
		if (Life.now % 600 == 0) save();
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("axiom") || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv) || !(st.f.getOwner() instanceof ServerPlayer p)) continue;
			At a = at(st.f);
			boolean up = p.getVehicle() == st.f; if (up) { a.chase = false; steer(p, st.f, lv, a); } else fly(p, st.f, lv, a, st);
			boolean jets = a.fly || a.chase || a.land; Mounts.mark(st.f, Mounts.ROOF, up || jets || !a.riders.isEmpty()); shape(st.f, jets, up || jets);
			if (jets != st.f.entityTags().contains("bm.xjet")) { if (jets) st.f.addTag("bm.xjet"); else { st.f.removeTag("bm.xjet"); st.f.setNoGravity(false); off(st.f, a); } }
			if (jets && Life.now % 20 == 0) { board(p, st.f, a); Life.at(st.f, "playsound minecraft:block.blastfurnace.fire_crackle neutral @a[distance=..24] ~ ~ ~ 1 0.6"); }
			if (Life.now % 4 == 0) take(p, st.f, lv, a);
			fight(p, st.f, lv, a);
		}
	}
	static boolean ridden(Entity f) { for (Entity e : f.getPassengers()) if (e instanceof ServerPlayer) return true; return false; }
	static void ride(ServerPlayer p, TamableAnimal f) {
		if (p.getVehicle() == f) { p.stopRiding(); return; }
		At a = at(f); undeck(a); a.hover = null; a.land = false; if (a.chase) { a.chase = false; a.fly = true; a.flew = Life.now; }
		if (p.isPassenger() || f.distanceTo(p) > 12) { p.sendOverlayMessage(Component.literal("Stand closer to Axiom.").withColor(0x8AD4F8)); return; }
		f.setOrderedToSit(false); f.setInSittingPose(false); if (Life.STATES.get(f) instanceof Life.S st) { st.moveTo = null; if (st.lying != 0) return; }
		Mounts.mark(f, Mounts.ROOF, true); if (!p.startRiding(f, true, true)) return;
		Life.at(f, "playsound minecraft:block.iron_door.open neutral @a[distance=..16] ~ ~ ~ 0.7 0.7");
		p.sendOverlayMessage(Component.literal("Riding Axiom. Walk to steer, sprint to run. Jump twice, or hold it, to fly. Sneak to get off." + (of(p).dig ? " Digging: On" : "")).withColor(0x8AD4F8));
	}
	private static void steer(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		var in = p.getLastClientInput(); a.land = false; a.hover = null; undeck(a); boolean press = in.jump() && !a.held; a.held = in.jump(); a.air = f.onGround() ? 0 : a.air + 1;
		if (!a.fly) {
			Mounts.steer(p, f, 0.27, 0.42, 0.62);
			if (!f.isInWater() && a.air >= 2 && press || a.air >= 7 && in.jump()) up(f, a, 0.5);
		} else {
			f.getNavigation().stop(); f.setOrderedToSit(false); f.setInSittingPose(false); f.resetFallDistance(); p.resetFallDistance(); f.setNoGravity(true);
			float yaw = p.getYRot(); f.setYRot(yaw); f.yBodyRot = yaw; f.setYHeadRot(yaw); f.yRotO = yaw;
			double sp = in.sprint() ? 1.6 : 0.85; Vec3 v = Mounts.push(p, sp); float pitch = p.getXRot(); double y = 0;
			if (in.forward() && Math.abs(pitch) > 10) { double q = Math.toRadians(pitch); y = -Math.sin(q) * sp; v = v.scale(Math.cos(q)); }                         // (where you look, up and down too)
			if (in.jump()) y = Math.max(y, 0.5);
			a.way = a.way.lerp(new Vec3(v.x, y, v.z), v.lengthSqr() + y * y < 0.01 ? 0.22 : 0.16); f.setDeltaMovement(a.way); f.syncVelocity = true; f.needsSync = true;
			if (in.sprint() && in.forward() && Life.now % 12 == 0) Life.at(f, "playsound minecraft:entity.breeze.wind_burst neutral @a[distance=..24] ~ ~ ~ 0.35 0.6");
			if (f.onGround() && Life.now - a.flew > 14 && !in.jump()) down(f, a);
		}
		if (in.forward() && of(p).dig && Life.now >= a.dug) dig(p, f, lv, a);
	}

	// ================================================================ in the air
	/** up there, one way or another: nothing's to fetch it down */
	public static boolean aloft(Entity f) { At a = f instanceof TamableAnimal t ? ALL.get(t) : null; return a != null && (a.fly || a.chase || a.land); }
	private static void say(TamableAnimal f, At a, String... l) { if (Life.now - a.said < 900 && a.said > 0 || !(Life.STATES.get(f) instanceof Life.S st)) return; a.said = Life.now; Life.sayText(st, l[Rooms.rnd(l.length)], Chatter.Kind.ANSWER); }
	private static void up(TamableAnimal f, At a, double y) {
		a.fly = true; a.flew = Life.now; a.way = f.getDeltaMovement().multiply(1, 0, 1).add(0, y, 0); f.setNoGravity(true); f.setDeltaMovement(a.way); boom(f);
		say(f, a, "LEGS: STOWED. BOOSTERS: LIT.", "PERMISSION TO LEAVE THE GROUND: GRANTED, BY ME.", "GRAVITY HAS BEEN NOTIFIED.", "HOLD ON. THAT WAS A WARNING, AND ALSO ADVICE.");
	}
	private static void boom(TamableAnimal f) { Life.at(f, "playsound minecraft:block.piston.extend neutral @a[distance=..24] ~ ~ ~ 1 0.5"); Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..32] ~ ~ ~ 1 0.5"); Life.at(f, "particle minecraft:campfire_cosy_smoke ~ ~0.2 ~ 1.1 0.1 1.1 0.03 14"); Life.at(f, "particle minecraft:cloud ~ ~0.2 ~ 1.0 0.1 1.0 0.12 24"); }
	private static void down(TamableAnimal f, At a) {
		a.fly = a.chase = a.land = false; a.hover = null; a.way = Vec3.ZERO; undeck(a); f.setNoGravity(false); f.resetFallDistance();
		Life.at(f, "playsound minecraft:block.anvil.land neutral @a[distance=..24] ~ ~ ~ 0.5 0.5"); Life.at(f, "particle minecraft:cloud ~ ~0.1 ~ 1.2 0.05 1.2 0.06 24");
	}
	private static double size(TamableAnimal f) { return f.entityTags().contains("bm.xjcz") ? 0.572 : 1; }
	private static void undeck(At a) { if (a.deck != null) { a.deck.discard(); a.deck = null; } }
	/** the follower whose back this is */
	static TamableAnimal deckOf(net.minecraft.world.entity.Interaction i) { for (var e : ALL.entrySet()) if (e.getValue().deck == i) return e.getKey(); return null; }
	private static void still(TamableAnimal f) { f.getNavigation().stop(); f.setNoGravity(true); f.resetFallDistance(); }

	/** nobody up: hanging there for you to stand on, coming down, or keeping up with you */
	private static void fly(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a, Life.S st) {
		Vec3 at = p.position(), v = a.was == null || a.was.distanceToSqr(at) > 100 ? Vec3.ZERO : at.subtract(a.was); a.was = at; double k = size(f);
		if (a.fly) {
			if (a.hover == null) {                                                               // (you've just got off, up here)
				a.hover = f.position(); a.yaw = f.getYRot(); a.off = 0; a.way = Vec3.ZERO; double top = 1.95 * k;
				var d = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
				if (d != null) { var n = new net.minecraft.nbt.CompoundTag(); n.putFloat("width", (float) (2.8 * k)); n.putFloat("height", 0.3f); d.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, lv.registryAccess(), n)); d.setPos(a.hover.x, a.hover.y + top - 0.3, a.hover.z); d.setCustomName(Component.literal("bm.deck")); d.addTag("bm.xjdeck"); if (lv.addFreshEntity(d)) a.deck = d; }
				if (p.level() == lv && p.distanceTo(f) < 6 && !p.isPassenger()) p.connection.teleport(a.hover.x, a.hover.y + top + 0.02, a.hover.z, p.getYRot(), p.getXRot());
				say(f, a, "HOLDING POSITION. STAND WHERE YOU LIKE.", "FUNCTION: BALCONY.", "I AM A FLOOR NOW. I HAVE NO COMPLAINTS.");
			}
			still(f); f.setPos(a.hover.x, a.hover.y, a.hover.z); f.setDeltaMovement(Vec3.ZERO); f.setYRot(a.yaw); f.yBodyRot = a.yaw; f.setYHeadRot(a.yaw);
			double half = 1.4 * k + 0.35, top = a.hover.y + 1.95 * k; for (ServerPlayer q : lv.players()) if (Math.abs(q.getX() - a.hover.x) < half && Math.abs(q.getZ() - a.hover.z) < half && q.getY() > top - 0.4 && q.getY() < top + 4) q.connection.resetFlyingTicks();
			boolean on = p.level() == lv && Math.abs(at.x - a.hover.x) < half && Math.abs(at.z - a.hover.z) < half && at.y > top - 0.5 && at.y < top + 4;
			if (on) a.off = 0; else if (++a.off > 12) { a.fly = false; a.hover = null; undeck(a); a.land = true; }
			return;
		}
		boolean stay = f.isOrderedToSit() || f.getTarget() != null || Crew.post(f) != null || st.lying != 0 || p.level() != lv; double d = f.distanceTo(p); boolean winged = p.isFallFlying() || p.getAbilities().flying && v.length() > 0.25 || p.getVehicle() instanceof TamableAnimal c && c.entityTags().contains("bm.emcar");
		if (!a.chase && !stay && !p.isSpectator() && (winged && (d > 5 || !p.onGround()) || d > 15 && v.length() > 0.2 && lv.canSeeSky(f.blockPosition().above(2)))) { a.chase = true; a.land = false; a.flew = Life.now; a.near = 0; a.way = f.getDeltaMovement().add(0, 0.5, 0); boom(f); board(p, f, a); say(f, a, "YOU ARE LEAVING. I AM ALSO LEAVING.", "DISTANCE: UNACCEPTABLE. CORRECTING.", "FORMATION: TWO. CONFIRMED."); }
		if (a.chase) {
			still(f); Vec3 way = v.multiply(1, 0, 1).lengthSqr() > 0.01 ? v.multiply(1, 0, 1).normalize() : Vec3.directionFromRotation(0, p.getYRot());
			Vec3 to = at.add(way.scale(winged ? -3.5 : -4)).add(-way.z * 3.2 * k, winged ? -0.6 : 0.9, way.x * 3.2 * k), gap = to.subtract(f.position()); double far = gap.length();
			if (far > 70) { f.teleportTo(at.x - way.x * 14, at.y + 2, at.z - way.z * 14); a.way = v; }
			Vec3 want = v.add(gap.scale(far > 14 ? 0.16 : 0.10)); double most = Math.max(1.4, v.length() * 1.35 + 0.5); if (far > 14) most += 1.2; if (want.length() > most) want = want.normalize().scale(most);     // (behind: everything it's got)
			if (far > 14 && Life.now % 16 == 0) { Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..48] ~ ~ ~ 1.2 0.6"); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.GUST, f.getX(), f.getY() + 0.8, f.getZ(), 1, 0, 0, 0, 0); }
			if (f.horizontalCollision) { want = new Vec3(want.x * 0.4, 0.9, want.z * 0.4); a.stuck++; } else a.stuck = Math.max(0, a.stuck - 1); if (a.stuck > 40) { a.stuck = 0; f.teleportTo(at.x - way.x * 5, at.y + 2, at.z - way.z * 5); }
			a.way = a.way.lerp(want, 0.3); f.setDeltaMovement(a.way); f.syncVelocity = true; f.needsSync = true; f.resetFallDistance();
			float yaw = a.way.horizontalDistance() > 0.15 ? (float) Math.toDegrees(Math.atan2(-a.way.x, a.way.z)) : p.getYRot(); float nx = net.minecraft.util.Mth.rotLerp(0.25f, f.getYRot(), yaw); f.setYRot(nx); f.yBodyRot = nx; f.setYHeadRot(nx);
			a.near = !winged && v.length() < 0.35 && far < 9 || stay ? a.near + 1 : 0; if (a.near > (p.onGround() || stay ? 12 : 60)) { a.chase = false; a.land = true; }
			return;
		}
		if (a.land) {
			still(f); f.setDeltaMovement(a.way = a.way.multiply(0.8, 1, 0.8).lerp(new Vec3(0, -0.45, 0), 0.2)); if (f.onGround() || f.isInWater() || f.getY() < lv.getMinY()) down(f, a);
		}
	}

	// ---- who comes along: two at most, of a size to
	private static void board(ServerPlayer p, TamableAnimal f, At a) {
		a.riders.removeIf(q -> { if (q.isAlive() && q.getVehicle() == f) return false; seated(q, false); return true; }); if (a.riders.size() >= 2 || a.land) return;
		for (Life.S o : Life.crew(p)) {
			if (a.riders.size() >= 2) return; if (o.f == f || o.f.isPassenger() || o.f.distanceTo(f) > 18 || !Boats.fitsInBoat(o) || Mounts.can(o.f) || Crew.post(o.f) != null) continue;
			if (!o.f.startRiding(f, true, true)) continue; o.moveTo = null; seated(o.f, true); a.riders.add(o.f); Life.at(o.f, "playsound minecraft:entity.iron_golem.step neutral @a[distance=..14] ~ ~ ~ 0.7 1.3");
		}
	}
	private static void seated(TamableAnimal q, boolean on) { if (q.isRemoved()) return; q.setOrderedToSit(on); q.setInSittingPose(on); q.getNavigation().stop(); }
	private static void off(TamableAnimal f, At a) {
		int i = 0; for (TamableAnimal q : List.copyOf(a.riders)) { seated(q, false); if (q.getVehicle() == f) { q.stopRiding(); double r = Math.toRadians(f.getYRot()), sd = i++ == 0 ? -1.9 : 1.9; Vec3 to = new Vec3(f.getX() + Math.cos(r) * sd, f.getY() + 0.1, f.getZ() + Math.sin(r) * sd); q.setPos(q.level().noCollision(q, q.getBoundingBox().move(to.subtract(q.position()))) ? to : f.position().add(0, 0.1, 0)); q.resetFallDistance(); } } a.riders.clear();
	}
	/** its legs and its shard, for the air (jet_art.py's), or its own */
	private static void shape(TamableAnimal f, boolean jets, boolean flat) {
		var b = net.blackmarket.companion.body.Bodies.of(f); if (b == null) return;
		for (var d : b.parts) {
			if (!(d instanceof Display.ItemDisplay)) continue; var sl = d.getSlot(0); ItemStack it = sl == null ? null : sl.get(); Identifier m = it == null ? null : it.get(DataComponents.ITEM_MODEL); if (m == null || !m.getNamespace().equals("bm")) continue; String p = m.getPath(), to = p;
			if (p.startsWith("qm_shin") || p.startsWith("qj_shin")) to = (jets ? "qj" : "qm") + p.substring(2); else if (p.startsWith("qm_core") || p.startsWith("qj_core")) to = (flat ? "qj" : "qm") + p.substring(2);
			if (!to.equals(p)) { ItemStack c = it.copy(); c.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", to)); sl.set(c); }
		}
	}

	// ================================================================ through a wall
	private static void dig(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		Direction d = Direction.fromYRot(p.getYRot()); Direction side = d.getClockWise(); float pitch = p.getXRot(); int low = pitch > 35 ? -1 : pitch < -35 ? 1 : 0; BlockPos o = BlockPos.containing(f.getX(), f.getY() + 0.1, f.getZ()); int n = 0;
		for (int deep = 1; deep <= 2 && n == 0; deep++) for (int w = -1; w <= 1; w++) for (int h = low; h < low + 3; h++) {
			BlockPos b = o.relative(d, deep).relative(side, w).above(h); if (deep == 2 && low == 0 && false) continue;
			if (breaks(p, lv, b)) n++;
		}
		if (n == 0) { a.dug = Life.now + 2; return; }
		a.dug = Life.now + 7;
		if (a.over < Life.now) { eyes(f, "iron"); a.over = Life.now + 9; a.ore = "iron"; }
		Life.at(f, "playsound minecraft:block.piston.extend neutral @a[distance=..20] ~ ~ ~ 0.5 0.7");
	}
	private static boolean breaks(ServerPlayer p, ServerLevel lv, BlockPos b) {
		BlockState s = lv.getBlockState(b); float hard = s.getDestroySpeed(lv, b);
		if (s.isAir() || !s.getFluidState().isEmpty() || hard < 0 || hard > 50 || s.hasBlockEntity() || s.getCollisionShape(lv, b).isEmpty() && hard == 0 || !p.mayBuild() || !p.mayInteract(lv, b)) return false;
		if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(lv, p, b, s, null)) return false;
		List<ItemStack> drops = Block.getDrops(s, lv, b, null, p, new ItemStack(Items.NETHERITE_PICKAXE)); lv.destroyBlock(b, false, p);
		if (!p.isCreative()) for (ItemStack it : drops) { ItemStack left = wants(p, it) ? bin(p).addItem(it) : it; if (!left.isEmpty()) Block.popResource(lv, b, left); }
		return true;
	}

	// ================================================================ the bin
	private static final Set<String> STONE = Set.of("cobblestone", "stone", "cobbled_deepslate", "deepslate", "granite", "diorite", "andesite", "tuff", "calcite", "smooth_basalt", "basalt", "blackstone", "netherrack", "end_stone", "dripstone_block", "gravel", "sandstone", "red_sandstone");
	private static final Set<String> GEMS = Set.of("coal", "charcoal", "redstone", "lapis_lazuli", "emerald", "diamond", "amethyst_shard", "quartz", "netherite_scrap", "ancient_debris", "echo_shard", "prismarine_shard", "prismarine_crystals", "glowstone_dust", "flint", "resin_clump");
	private static boolean wants(ServerPlayer p, ItemStack it) {
		int t = of(p).take; if (t == 0 || it.isEmpty() || ChaosGem.bmId(it) != null || it.has(DataComponents.CUSTOM_NAME)) return false;
		String id = BuiltInRegistries.ITEM.getKey(it.getItem()).getPath();
		return GEMS.contains(id) || id.startsWith("raw_") || id.endsWith("_ore") || id.endsWith("_ingot") || id.endsWith("_nugget") || t == 2 && STONE.contains(id);
	}
	private static void take(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		if (of(p).take == 0) return;
		boolean any = false;
		for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, f.getBoundingBox().inflate(7, 4, 7), x -> x.isAlive() && !x.hasPickUpDelay() && wants(p, x.getItem()))) {
			SimpleContainer c = bin(p); if (!c.canAddItem(e.getItem())) { if (!a.full) { a.full = true; p.sendOverlayMessage(Component.literal("Axiom's bin is full.").withColor(0xFFB060)); } continue; }
			Vec3 to = f.position().add(0, 0.9, 0).subtract(e.position());
			if (to.length() > 1.7) { e.setDeltaMovement(to.normalize().scale(0.45).add(0, 0.04, 0)); e.syncVelocity = true; continue; }
			ItemStack left = c.addItem(e.getItem()); any = true; a.full = false; if (left.isEmpty()) e.discard(); else e.setItem(left);
		}
		if (any) Life.at(f, "playsound minecraft:entity.item.pickup neutral @a[distance=..10] ~ ~ ~ 0.25 0.7");
	}

	// ================================================================ what the ores taught it
	private static void fight(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		if (Life.now < a.over && !a.ore.isEmpty()) eyes(f, a.ore); else if (!a.ore.isEmpty() && a.blow < 0) { eyes(f, ""); a.ore = ""; }
		if (a.blow >= 0) { if (Life.now >= a.blow) { a.blow = -1; if (a.on != null && a.on.isAlive() && a.on.distanceTo(f) < 14) blow(p, f, lv, a.on, a.ore); a.on = null; } return; }
		LivingEntity t = f.getTarget(); List<String> known = List.copyOf(of(p).learned);
		if (t == null || !t.isAlive() || known.isEmpty() || Life.now < a.next || t.distanceTo(f) > 12 || Foes.spared(t, p)) return;
		a.next = Life.now + 130 + Rooms.rnd(60); a.on = t; a.ore = known.get(Rooms.rnd(known.size())); a.blow = Life.now + 16; a.over = Life.now + 26; eyes(f, a.ore);
		Life.at(f, "playsound minecraft:block.beacon.power_select neutral @a[distance=..20] ~ ~ ~ 0.7 1.6");
	}
	private static void hurt(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity e, float n) { if (Foes.spared(e, p)) return; e.setInvulnerableTime(0); e.hurtServer(lv, f.damageSources().mobAttack(f), n); }
	private static List<LivingEntity> near(ServerPlayer p, ServerLevel lv, Vec3 c, double r) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r), e -> net.blackmarket.companion.gear.Kit.hostile(e) && e.position().distanceTo(c) <= r && !Foes.spared(e, p)); }
	private static void line(TamableAnimal f, Entity e, String particle) { Vec3 a = f.position().add(0, 1.3, 0), d = e.position().add(0, e.getBbHeight() * 0.5, 0).subtract(a); for (int i = 1; i < 14; i++) { Vec3 q = d.scale(i / 14.0).add(0, 1.3, 0); Life.at(f, String.format(java.util.Locale.ROOT, "particle %s ~%.2f ~%.2f ~%.2f 0.05 0.05 0.05 0 2", particle, q.x, q.y, q.z)); } }
	private static String dust(int c) { return String.format(java.util.Locale.ROOT, "minecraft:dust{color:[%.2f,%.2f,%.2f],scale:1.3}", (c >> 16 & 255) / 255f, (c >> 8 & 255) / 255f, (c & 255) / 255f); }
	private static void blow(ServerPlayer p, TamableAnimal f, ServerLevel lv, LivingEntity e, String ore) {
		String du = dust(ORES.get(ore).col()); String s = "block.anvil.land"; float pi = 1.4f;
		switch (ore) {
			case "iron" -> { line(f, e, "minecraft:crit"); hurt(p, f, lv, e, 8); }
			case "copper" -> { int n = 0; Entity last = f; for (LivingEntity x : near(p, lv, e.position(), 6)) { if (n++ >= 3) break; line(f, x, "minecraft:electric_spark"); hurt(p, f, lv, x, 6); } s = "entity.lightning_bolt.impact"; }
			case "gold" -> { line(f, e, du); hurt(p, f, lv, e, 8); if (Life.chance(0.5)) Block.popResource(lv, e.blockPosition(), new ItemStack(Items.GOLD_NUGGET, 1 + Rooms.rnd(3))); s = "block.bell.use"; }
			case "redstone" -> { line(f, e, du); hurt(p, f, lv, e, 5); f.addEffect(new MobEffectInstance(MobEffects.SPEED, 160, 1, true, false)); f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 160, 0, true, false)); s = "block.respawn_anchor.charge"; }
			case "lapis" -> { line(f, e, du); hurt(p, f, lv, e, 5); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 6)); p.giveExperiencePoints(4); s = "block.enchantment_table.use"; }
			case "emerald" -> { line(f, e, du); hurt(p, f, lv, e, 6); p.heal(4); Life.at(p, "particle minecraft:happy_villager ~ ~1 ~ 0.4 0.5 0.4 0 8"); s = "entity.villager.yes"; }
			case "diamond" -> { line(f, e, du); hurt(p, f, lv, e, 14); s = "item.trident.hit"; }
			case "amethyst" -> { for (LivingEntity x : near(p, lv, f.position(), 5.5)) { hurt(p, f, lv, x, 5); x.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 1)); } Life.at(f, "particle " + du + " ~ ~0.8 ~ 2.6 0.6 2.6 0 90"); s = "block.amethyst_block.resonate"; }
			case "quartz" -> { for (int i = 0; i < 3; i++) Duo.later(1 + i * 4, () -> { if (e.isAlive() && f.isAlive()) { line(f, e, du); hurt(p, f, lv, e, 3); e.igniteForSeconds(4); } }); s = "block.nether_gold_ore.break"; }
			default -> { Vec3 look = e.position().subtract(f.position()).normalize(); for (LivingEntity x : near(p, lv, f.position(), 6)) if (x.position().subtract(f.position()).normalize().dot(look) > 0.55) { hurt(p, f, lv, x, 5); x.igniteForSeconds(5); } for (int i = 1; i < 7; i++) Life.at(f, String.format(java.util.Locale.ROOT, "particle minecraft:flame ~%.2f ~1.1 ~%.2f %.2f 0.2 %.2f 0.02 %d", look.x * i, look.z * i, i * 0.16, i * 0.16, 6 + i * 2)); s = "item.firecharge.use"; pi = 0.7f; }
		}
		Life.at(f, "playsound minecraft:" + s + " neutral @a[distance=..20] ~ ~ ~ 0.8 " + pi);
	}
	/** its eyes, in an ore's color ("": its own again): the head's model, whatever plating it has on */
	private static void eyes(TamableAnimal f, String ore) {
		Display.ItemDisplay h = Seat.part(f, "head"); if (h == null) return;
		ItemStack it = h.getSlot(0).get(); Identifier m = it.get(DataComponents.ITEM_MODEL); if (m == null || !m.getPath().startsWith("qm_head")) return;
		String to = m.getPath().replaceFirst("^qm_head(_x[a-z]+)?", ore.isEmpty() ? "qm_head" : "qm_head_x" + ore); if (to.equals(m.getPath())) return;
		ItemStack c = it.copy(); c.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", to)); h.getSlot(0).set(c);
	}

	// ================================================================ its page
	private static ActionButton b(String t, int col, String tip, int n) { return Hearts.btn(Component.literal(t).withColor(col), tip, CODE + n, 200); }
	static ActionButton front() { return b("Axiom's works", 0x8AD4F8, "Riding, digging, the storage bin and its ore attacks.", 0); }
	private static TamableAnimal out(ServerPlayer p) { for (Life.S s : Life.crew(p)) if (s.r.key.equals("axiom")) return s.f; return null; }
	static void page(ServerPlayer p) {
		Kept k = of(p); TamableAnimal f = out(p); List<ActionButton> a = new ArrayList<>(); int in = 0; for (int i = 0; i < 54; i++) if (!bin(p).getItem(i).isEmpty()) in++;
		if (f != null) a.add(b(p.getVehicle() == f ? "Get off" : "Ride", 0x8AD4F8, "Or sneak + left-click it. Walk to steer, sprint to run. Jump twice to fly: it goes where you look. Get off in the air and it hovers for you to stand on.", 1));
		a.add(b("Storage bin: " + in + "/54", 0xFFE08A, "Open Axiom's storage. It keeps this even while it's away.", 2));
		a.add(b("Digging: " + (k.dig ? "On" : "Off"), k.dig ? 0x7AFF7A : 0xB0B0B0, "While you ride, Axiom breaks a 3x3 path through walls ahead. It won't break chests, protected places or unbreakable blocks. Click to turn it " + (k.dig ? "off." : "on."), 3));
		a.add(b("Collects: " + (k.take == 0 ? "Nothing" : k.take == 1 ? "Ores and metals" : "Ores, metals and stone"), 0xB8E0A0, "What Axiom pulls into its bin from the ground nearby. Click to change.", 4));
		StringBuilder t = new StringBuilder("Right-click Axiom with an ore, ingot or mineral to teach it a new attack. (" + k.learned.size() + " of " + ORES.size() + ")\n"); for (var o : ORES.entrySet()) t.append("\n").append(k.learned.contains(o.getKey()) ? "✔ " + o.getValue().name() + " - " + o.getValue().tells() : "✖ " + o.getValue().name());
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(Component.literal("Axiom's works").withColor(0x4A92E0), Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(Component.literal(t.toString()).withColor(0xD8D8D8), 320)), List.of()), a,
			Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}
	static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		Kept k = of(p); TamableAnimal f = out(p);
		if (f == null && c != CODE + 2 && c != CODE && c != CODE + 4) { p.sendOverlayMessage(Component.literal("Call Axiom first.").withColor(0x8AD4F8)); return true; }
		switch (c - CODE) {
			case 1 -> { ride(p, f); return true; }
			case 2 -> { p.openMenu(new SimpleMenuProvider((id, inv, q) -> ChestMenu.sixRows(id, inv, bin(p)), Component.literal("Axiom's Bin"))); return true; }
			case 3 -> { k.dig = !k.dig; dirty = true; }
			case 4 -> { k.take = (k.take + 1) % 3; dirty = true; }
			default -> {}
		}
		page(p); return true;
	}
}
