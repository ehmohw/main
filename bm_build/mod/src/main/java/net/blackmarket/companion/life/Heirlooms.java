package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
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
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.entity.projectile.hurtingprojectile.windcharge.WindCharge;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEnderpearl;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.BoneMealItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 5.1: THE BOND 100 HEIRLOOMS (docs/BOND_100_REWARDS.md; the owner: "Please implement the lvl 100 follower bond rewards"). What each one does when it's used. The things themselves - what they're called, that nothing destroys them or uses them up in a recipe - are Bond100's.
 *   They're paper with a face (nothing vanilla happens as they're used), but for the two you eat. What one of them puts down in the world is remembered (Data.placed), and gives nothing when it's broken, whatever breaks it (HeirloomDropsMixin).
 *   Once a day is by the world's days. None of the ones that move you work in a heist, or anywhere else the pack keeps you to its own rules.
 * Kept in bmcompanion_heirlooms.json. Codes 100600-100639 (the Keeper's ring: which room; and one that's lost), through Rooms.action.
 */
public final class Heirlooms {
	private Heirlooms() {}
	private static final int CODE = 100600, LAST = 100639;
	private static final class Data { Map<String, Long> day = new HashMap<>(); Map<String, String> placed = new HashMap<>(); Map<String, JsonElement> stash = new HashMap<>(); Map<String, String> mode = new HashMap<>(); Set<String> packed = new HashSet<>(); }
	private static Data data = new Data(); private static MinecraftServer from; private static Path file; private static boolean dirty;
	private static final Gson GSON = new GsonBuilder().create();
	private static final Map<UUID, Integer> USED = new HashMap<>(), PEARL = new HashMap<>(), SOFT = new HashMap<>();
	private static final Map<UUID, SimpleContainer> STASH = new HashMap<>();
	private static final Map<UUID, Deque<Vec3>> WAS = new HashMap<>();
	private static final Map<UUID, GlobalPos> FIRM = new HashMap<>();
	private static final Map<UUID, List<String>> LIST = new HashMap<>();
	private static final class Hound { Wolf w; Display.ItemDisplay d; int till; }
	private static final List<Hound> HOUNDS = new ArrayList<>();
	private static final Map<Entity, Integer> MARKS = new HashMap<>();
	private static final String HOUND = "bm.hlhound", MARK = "bm.hlmark";

	// ================================================================ kept
	private static void load() {
		MinecraftServer s = Life.server; if (s == null || from == s) return;
		from = s; data = new Data(); dirty = false; file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_heirlooms.json");
		try { if (Files.exists(file)) { Data d = GSON.fromJson(Files.readString(file), Data.class); if (d != null) data = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: heirlooms didn't load", e); }
		if (data.day == null) data.day = new HashMap<>(); if (data.placed == null) data.placed = new HashMap<>(); if (data.stash == null) data.stash = new HashMap<>(); if (data.mode == null) data.mode = new HashMap<>(); if (data.packed == null) data.packed = new HashSet<>();
	}
	private static void save() {
		if (from == null) return;
		for (var e : STASH.entrySet()) data.stash.put(e.getKey().toString(), write(e.getValue()));
		if (!dirty && STASH.isEmpty() || file == null) return;
		net.blackmarket.companion.Perf.writeAtomic(file, GSON.toJson(data));
		dirty = false;
	}
	static void stopping() {
		save(); STASH.clear(); for (Hound h : HOUNDS) { h.w.discard(); h.d.discard(); } HOUNDS.clear(); for (Entity e : MARKS.keySet()) e.discard(); MARKS.clear(); USED.clear(); WAS.clear(); FIRM.clear(); from = null;
	}
	private static JsonElement write(SimpleContainer c) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, from.registryAccess()); com.google.gson.JsonArray a = new com.google.gson.JsonArray();
		for (int i = 0; i < c.getContainerSize(); i++) { if (c.getItem(i).isEmpty()) continue; int n = i; ItemStack.CODEC.encodeStart(ops, c.getItem(i)).resultOrPartial(x -> {}).ifPresent(j -> { com.google.gson.JsonObject o = new com.google.gson.JsonObject(); o.addProperty("slot", n); o.add("item", j); a.add(o); }); }
		return a;
	}
	private static SimpleContainer stash(ServerPlayer p) {
		return STASH.computeIfAbsent(p.getUUID(), u -> {
			SimpleContainer c = new SimpleContainer(27); JsonElement j = data.stash.get(u.toString());
			if (j != null && j.isJsonArray()) for (var e : j.getAsJsonArray()) { var o = e.getAsJsonObject(); ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, from.registryAccess()), o.get("item")).resultOrPartial(x -> {}).ifPresent(it -> c.setItem(o.get("slot").getAsInt(), it)); }
			return c;
		});
	}
	private static boolean today(ServerPlayer p, String key) { return data.day.getOrDefault(p.getUUID() + "|" + key, Long.MIN_VALUE) == Ties.today(); }
	private static void spend(ServerPlayer p, String key) { data.day.put(p.getUUID() + "|" + key, Ties.today()); dirty = true; }

	// ================================================================ given
	/** (Hearts, ChaosGem: each second one's by you) true: it's just been handed over */
	static boolean give(ServerPlayer p, Entity f, String key, String name, int color, Bonds.Memo me) {
		if (me.bond100 || Bond100.make(p, key).isEmpty()) return false;
		me.bond100 = true; Bonds.touch(); ItemStack it = Bond100.make(p, key); Component what = it.getHoverName(); Life.give(p, it);
		if (Life.STATES.get(f) instanceof Life.S st) { st.lookId = p.getId(); st.lookUntil = Life.now + 220; if (!Life.busy(st)) Life.gesture(f, "bow", 44, p.getId()); Life.face(f, st.r, "love", 240); }
		Life.particles(f, "minecraft:heart", 20); Life.particles(f, "minecraft:end_rod", 28); Life.at(p, "playsound minecraft:ui.toast.challenge_complete player @a[distance=..16] ~ ~ ~ 1.0 1.0");
		p.sendSystemMessage(Component.literal("Bond 100! " + name + " gives you an heirloom: ").withColor(color).append(what));
		return true;
	}
	/** (body/Fleet: Zib has no page of his own, so his bond's kept there) */
	public static boolean reach(ServerPlayer p, Entity f, String key, String name, int color) { Bonds.Memo m = Bonds.of(p.getUUID(), key); return Roster.bondLevel(m.pts) >= 100 && give(p, f, key, name, color, m); }
	/** (Front) it's yours, and it isn't on you, in your Ender Chest or on your Rat Pack */
	static boolean lost(ServerPlayer p, String key) { return Bonds.of(p.getUUID(), key).bond100 && !Bond100.has(p, key) && !packed(p, key) && !today(p, "again:" + key); }
	static void again(ServerPlayer p, String key) { if (!lost(p, key)) return; spend(p, "again:" + key); ItemStack it = Bond100.make(p, key); p.sendSystemMessage(Component.literal("Here's another: ").withColor(0xFFE066).append(it.getHoverName())); Life.give(p, it); }

	// ================================================================ on the Rat Pack
	private static boolean packed(ServerPlayer p, String key) { load(); return data.packed.contains(p.getUUID() + "|" + key); }
	public static void entries(ServerPlayer p, ListTag list, String cat) {
		load(); var ops = RegistryOps.create(NbtOps.INSTANCE, p.level().getServer().registryAccess());
		for (String k : Bond100.KEYS) if (packed(p, k)) {
			ItemStack it = Bond100.make(p, k); CompoundTag c = new CompoundTag(); c.putString("iid", "heirloom_" + k); c.putString("cat", cat); c.putString("name", it.getHoverName().getString()); c.putInt("col", 0xFFE066); c.putInt("n", 1); c.putString("kind", "item"); c.putBoolean("use", !Bond100.eaten(k)); c.putBoolean("takeOnly", false);
			ItemStack.CODEC.encodeStart(ops, it).result().ifPresent(t -> c.put("item", t)); list.add(c);
		}
	}
	public static boolean use(ServerPlayer p, String iid) { if (!iid.startsWith("heirloom_")) return false; String k = iid.substring(9); if (packed(p, k)) used(p, k, null, null, false); return true; }
	public static boolean take(ServerPlayer p, String iid) { if (!iid.startsWith("heirloom_")) return false; String k = iid.substring(9); if (packed(p, k)) { data.packed.remove(p.getUUID() + "|" + k); dirty = true; Life.give(p, Bond100.make(p, k)); } return true; }
	public static boolean put(ServerPlayer p, ItemStack it) { String k = Bond100.keyOf(it); if (k.isEmpty()) return false; load(); if (packed(p, k)) { p.sendOverlayMessage(Component.literal("That one's on your Rat Pack already.").withColor(0xFFE08A)); return true; } data.packed.add(p.getUUID() + "|" + k); dirty = true; it.shrink(1); return true; }

	// ================================================================ what they put down
	private static String at(Level lv, BlockPos b) { return lv.dimension().identifier() + "|" + b.asLong(); }
	/** (HeirloomDropsMixin) one of ours there: nothing falls from it */
	public static boolean ours(Level lv, BlockPos b, BlockState s) { if (from == null || data.placed.isEmpty()) return false; String k = at(lv, b), w = data.placed.get(k); if (w == null || !BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString().equals(w.split(" ")[0])) return false; BlockPos at = b.immutable(); Duo.later(1, () -> { if (!lv.getBlockState(at).is(s.getBlock())) { data.placed.remove(k); dirty = true; } }); return true; }
	private static void mark(ServerLevel lv, BlockPos b, BlockState s, int ticks) { data.placed.put(at(lv, b), BuiltInRegistries.BLOCK.getKey(s.getBlock()) + (ticks > 0 ? " " + (Ties.time() + ticks) : "")); dirty = true; }
	private static boolean place(ServerPlayer p, ServerLevel lv, InteractionHand hand, BlockHitResult hit, Block block, net.minecraft.world.item.Item like, int ticks) {
		if (!p.mayBuild() || hit == null) return false;
		BlockPlaceContext c = new BlockPlaceContext(p, hand, new ItemStack(like), hit);
		// (scaffolding goes on up, or out, from scaffolding, as the real one does)
		if (block == Blocks.SCAFFOLDING && lv.getBlockState(hit.getBlockPos()).is(Blocks.SCAFFOLDING)) { BlockPos b = hit.getBlockPos(); Direction d = p.isShiftKeyDown() ? hit.getDirection() : hit.getDirection() == Direction.UP ? p.getDirection() : Direction.UP; for (int i = 0; i < 8 && lv.getBlockState(b).is(Blocks.SCAFFOLDING); i++) b = b.relative(d); if (!lv.getBlockState(b).canBeReplaced()) return false; c = BlockPlaceContext.at(c, b, d); }
		if (!c.canPlace()) return false;
		BlockPos b = c.getClickedPos(); Block want = block;
		if (block == Blocks.TORCH && hit.getDirection().getAxis().isHorizontal() && lv.getBlockState(b.below()).isAir()) want = Blocks.WALL_TORCH; else if (block == Blocks.TORCH && !Block.canSupportCenter(lv, b.below(), Direction.UP)) want = Blocks.WALL_TORCH;
		BlockState s = want.getStateForPlacement(c);
		if (s == null || !s.canSurvive(lv, b) || !p.mayUseItemAt(b, hit.getDirection(), p.getItemInHand(hand)) || !lv.isUnobstructed(s, b, net.minecraft.world.phys.shapes.CollisionContext.of(p)) || !lv.getWorldBorder().isWithinBounds(b)) return false;
		lv.setBlock(b, s, 11); s.getBlock().setPlacedBy(lv, b, s, p, new ItemStack(like)); mark(lv, b, s, ticks); var snd = s.getSounds(lv); snd.placeSound().ifPresent(x -> lv.playSound(null, b, x.value(), net.minecraft.sounds.SoundSource.BLOCKS, (snd.volume() + 1) / 2, snd.pitch() * 0.8f)); return true;
	}

	// ================================================================ used
	public static void init() {
		// (5.6: the GameBoy's extra life)
		ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, n) -> {
			if (!(e instanceof ServerPlayer p) || src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) return true; load(); if (!Bond100.has(p, "gameboy") || today(p, "gameboy")) return true;
			spend(p, "gameboy"); p.setHealth(8); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 1)); p.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 400, 1)); p.clearFire(); sound(p, "block.note_block.bit", 1, 1); sound(p, "item.totem.use", 0.7, 1.5); Life.at(p, "particle minecraft:totem_of_undying ~ ~1 ~ 0.5 0.8 0.5 0.3 60"); tell(p, "1-UP! CONTINUE!"); return false;
		});
		UseItemCallback.EVENT.register((pl, lv, hand) -> { if (lv.isClientSide() || !(pl instanceof ServerPlayer p)) return InteractionResult.PASS; String k = Bond100.keyOf(p.getItemInHand(hand)); if (k.isEmpty() || Bond100.eaten(k)) return InteractionResult.PASS; press(p, k, hand, null, null); return InteractionResult.FAIL; });
		UseBlockCallback.EVENT.register((pl, lv, hand, hit) -> {
			String k = Bond100.keyOf(pl.getItemInHand(hand)); if (k.isEmpty() || Bond100.eaten(k)) return InteractionResult.PASS;
			BlockState s = lv.getBlockState(hit.getBlockPos()); if (!pl.isShiftKeyDown() && (s.getMenuProvider(lv, hit.getBlockPos()) != null || s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || s.getBlock() instanceof net.minecraft.world.level.block.ButtonBlock || s.getBlock() instanceof net.minecraft.world.level.block.LeverBlock || s.getBlock() instanceof net.minecraft.world.level.block.BedBlock)) return InteractionResult.PASS;      // (a chest is still a chest)
			if (lv.isClientSide() || !(pl instanceof ServerPlayer p)) return InteractionResult.PASS;
			press(p, k, hand, hit, null); return InteractionResult.SUCCESS;
		});
		UseEntityCallback.EVENT.register((pl, lv, hand, e, hit) -> {
			String k = Bond100.keyOf(pl.getItemInHand(hand)); if (!k.equals("henry") && !k.equals("capshun") && !k.equals("chaos") && !k.equals("kw") || lv.isClientSide() || !(pl instanceof ServerPlayer p) || !(e instanceof LivingEntity t)) return InteractionResult.PASS;
			if (net.blackmarket.companion.body.Crew.info(t) != null) return InteractionResult.PASS;                       // (a follower: theirs to talk to, not to be named)
			press(p, k, hand, null, t); return InteractionResult.SUCCESS;
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> {
			if (!(e instanceof ServerPlayer p)) return true;
			if (src.is(net.minecraft.world.damagesource.DamageTypes.ENDER_PEARL) && Life.now - PEARL.getOrDefault(p.getUUID(), -9999) < 400) return false;
			return !(src.is(net.minecraft.tags.DamageTypeTags.IS_FALL) && Life.now < SOFT.getOrDefault(p.getUUID(), 0));
		});
		PlayerBlockBreakEvents.AFTER.register((lv, p, b, s, be) -> { if (!data.placed.isEmpty() && data.placed.remove(at(lv, b)) != null) dirty = true; });
		ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> {
			if (e instanceof FallingBlockEntity f && !data.placed.isEmpty() && ours(lv, f.getStartPos(), f.getBlockState())) Duo.later(1, f::discard);      // (scaffolding with nothing under it)
			if ((e.entityTags().contains(HOUND) || e.entityTags().contains(MARK)) && HOUNDS.stream().noneMatch(h -> h.w == e || h.d == e) && !MARKS.containsKey(e)) Duo.later(2, () -> { if (HOUNDS.stream().noneMatch(h -> h.w == e || h.d == e) && !MARKS.containsKey(e)) e.discard(); });
		});
	}
	private static void press(ServerPlayer p, String k, InteractionHand hand, BlockHitResult hit, LivingEntity on) {
		load(); if (Life.now - USED.getOrDefault(p.getUUID(), -10) < 3) return;                    // (one click is two of them: at the block, and then in the air)
		USED.put(p.getUUID(), Life.now);
		if (p.getCooldowns().isOnCooldown(p.getItemInHand(hand))) return;
		used(p, k, hit, on, p.isShiftKeyDown()); p.swing(hand, net.minecraft.world.item.component.SwingAnimation.DEFAULT, true);
	}
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	private static void tell(ServerPlayer p, String s) { if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("HEIRLOOM {}", s); p.sendOverlayMessage(Component.literal(s).withColor(0xFFE08A)); }
	private static void rest(ServerPlayer p, String k, int ticks) { p.getCooldowns().addCooldown(Bond100.make(p, k), ticks); }
	private static void sound(ServerPlayer p, String id, double vol, double pitch) { Life.at(p, "playsound minecraft:" + id + " player @a[distance=..20] ~ ~ ~ " + vol + " " + pitch); }
	/** not in a heist, nor where the pack has its own rules */
	private static boolean kept(ServerPlayer p) {
		boolean no = p.entityTags().contains("bm.gvp") || p.entityTags().stream().anyMatch(net.blackmarket.companion.guard.Guard.TAGS::contains) || p.level().dimension().identifier().getNamespace().equals("bm");
		if (no) tell(p, "It won't work here."); return no;
	}
	private static HitResult aim(ServerPlayer p, double r) {
		Vec3 a = p.getEyePosition(), b = a.add(p.getLookAngle().scale(r)); HitResult h = p.level().clip(new ClipContext(a, b, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p)); Vec3 end = h.getType() == HitResult.Type.MISS ? b : h.getLocation(); Entity best = null; double bd = a.distanceToSqr(end);
		for (Entity e : p.level().getEntities(p, new AABB(a, end).inflate(1.2), q -> q instanceof LivingEntity && q.isAlive() && !q.isSpectator())) { var c = e.getBoundingBox().inflate(0.35).clip(a, end); if (c.isPresent() && a.distanceToSqr(c.get()) < bd) { bd = a.distanceToSqr(c.get()); best = e; } }
		return best != null ? new EntityHitResult(best) : h;
	}
	private static boolean boss(LivingEntity e) { return e.getMaxHealth() > 150 || e.entityTags().stream().anyMatch(t -> t.contains("boss") || t.startsWith("bm.vb_")); }
	/** 0-7: ahead, and round to the right */
	private static String way(ServerPlayer p, Vec3 to) { double a = net.minecraft.util.Mth.wrapDegrees(Math.toDegrees(Math.atan2(-(to.x - p.getX()), to.z - p.getZ())) - p.getYRot()); String[] w = { "ahead ↑", "ahead, right ↗", "to your right →", "behind, right ↘", "behind you ↓", "behind, left ↙", "to your left ←", "ahead, left ↖" }; return w[(int) Math.round(((a + 360) % 360) / 45) % 8]; }
	private static void go(ServerPlayer p, ServerLevel lv, Vec3 to) {
		ServerLevel was = p.level(); was.sendParticles(ParticleTypes.REVERSE_PORTAL, p.getX(), p.getY() + 1, p.getZ(), 40, 0.4, 0.8, 0.4, 0.05); p.stopRiding(); p.teleportTo(lv, to.x, to.y, to.z, Set.of(), p.getYRot(), p.getXRot(), true); p.fallDistance = 0;
		lv.sendParticles(ParticleTypes.REVERSE_PORTAL, to.x, to.y + 1, to.z, 40, 0.4, 0.8, 0.4, 0.05); Duo.later(1, () -> sound(p, "entity.player.teleport", 0.8, 1.2));
	}
	/** somewhere to stand, at or near that */
	private static Vec3 stand(ServerLevel lv, BlockPos at) {
		for (int r = 0; r <= 4; r++) for (BlockPos b : BlockPos.betweenClosed(at.offset(-r, -r, -r), at.offset(r, r, r))) if (lv.getBlockState(b).getCollisionShape(lv, b).isEmpty() && lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty() && !lv.getBlockState(b.below()).getCollisionShape(lv, b.below()).isEmpty() && lv.getFluidState(b).isEmpty()) return Vec3.atBottomCenterOf(b);
		return null;
	}

	private static void used(ServerPlayer p, String k, BlockHitResult hit, LivingEntity on, boolean sneak) {
		ServerLevel lv = p.level(); if (DEBUG) net.blackmarket.companion.BMCompanion.LOG.info("HEIRLOOM {} at {} on {}", k, hit == null ? null : hit.getBlockPos(), on);
		switch (k) {
			case "emma" -> compass(p, lv, sneak);
			case "celi" -> { WindCharge w = new WindCharge(p, lv, p.getX(), p.getEyeY(), p.getZ()); w.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.5f, 1); lv.addFreshEntity(w); sound(p, "entity.wind_charge.throw", 0.6, 1.0); rest(p, k, 24); }
			case "leo" -> {
				BlockPos b = p.blockPosition(); var at = ContainerLevelAccess.create(lv, b);
				p.openMenu(sneak ? new SimpleMenuProvider((id, inv, q) -> new SmithingMenu(id, inv, at) { @Override public boolean stillValid(Player x) { return x.isAlive(); } }, Component.literal("Field Forge: Smithing")) : new SimpleMenuProvider((id, inv, q) -> new AnvilMenu(id, inv, at) { @Override public boolean stillValid(Player x) { return x.isAlive(); } }, Component.literal("Field Forge: Anvil")));
				sound(p, "block.anvil.place", 0.35, 1.5);
			}
			case "ava" -> { int n = 0; for (MobEffectInstance e : List.copyOf(p.getActiveEffects())) if (e.getEffect().value().getCategory() == net.minecraft.world.effect.MobEffectCategory.HARMFUL) { p.removeEffect(e.getEffect()); n++; } sound(p, "entity.generic.drink", 0.7, 1.1); Life.particles(p, "minecraft:happy_villager", 8); tell(p, n == 0 ? "A lovely cup of tea." : "The tea washes " + (n == 1 ? "it" : "all of it") + " away."); rest(p, k, 200); }
			case "pearlq" -> tide(p, lv, sneak);
			case "cecil" -> { if (kept(p)) return; PEARL.put(p.getUUID(), Life.now); ThrownEnderpearl e = new ThrownEnderpearl(lv, p, new ItemStack(Items.ENDER_PEARL)); e.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.5f, 1); lv.addFreshEntity(e); sound(p, "entity.ender_pearl.throw", 0.5, 0.6); rest(p, k, 40); }
			case "demo" -> { if (hit == null) { tell(p, "Use it on a crop, a sapling, grass or a flower."); return; } if (!p.mayBuild()) return; BlockPos b = hit.getBlockPos(); if (BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), lv, b) || lv.getBlockState(b).isFaceSturdy(lv, b, hit.getDirection()) && BoneMealItem.growWaterPlant(new ItemStack(Items.BONE_MEAL), lv, b.relative(hit.getDirection()), hit.getDirection())) { lv.levelEvent(1505, b, 15); rest(p, k, 4); } }
			case "dennis" -> { ItemStack o = p.getOffhandItem(); if (Bond100.keyOf(o).equals("dennis")) o = p.getMainHandItem(); if (today(p, k)) { tell(p, "The can's empty. It'll be full again tomorrow."); return; } if (!o.isDamaged()) { tell(p, "Hold something worn out in your other hand."); return; } o.setDamageValue(0); spend(p, k); sound(p, "block.anvil.use", 0.6, 1.3); Life.particles(p, "minecraft:wax_on", 10); tell(p, "Good as new."); }
			case "neighbor" -> { if (hit != null && place(p, lv, InteractionHand.MAIN_HAND, hit, Blocks.SCAFFOLDING, Items.SCAFFOLDING, 0)) rest(p, k, 2); }
			case "lightbringer" -> { if (hit != null && place(p, lv, InteractionHand.MAIN_HAND, hit, Blocks.TORCH, Items.TORCH, 0)) rest(p, k, 2); }
			case "fishy" -> { if (hit != null && place(p, lv, InteractionHand.MAIN_HAND, hit, Blocks.REDSTONE_WIRE, Items.REDSTONE, 0)) rest(p, k, 2); }
			case "capshun" -> { String n = data.mode.get(p.getUUID() + "|name"); if (on == null || sneak || n == null) { ask(p, n); return; } if (on instanceof Player) return; on.setCustomName(Component.literal(n)); if (on instanceof Mob m) m.setPersistenceRequired(); sound(p, "item.book.page_turn", 1, 1.2); Life.particles(on, "minecraft:happy_villager", 6); tell(p, "\"" + n + ",\" he wrote. And it was so."); }
			case "ashur" -> smelt(p, lv);
			case "omega" -> ping(p, lv);
			case "gem" -> dye(p, lv, hit, sneak);
			case "sovereign" -> { if (!lv.isRaining()) { tell(p, "The sky is calm already."); return; } lv.getServer().setWeatherParameters(8400, 0, false, false); sound(p, "block.bell.resonate", 1.4, 0.6); sound(p, "block.beacon.deactivate", 0.7, 0.6); tell(p, "THE SKY DOES AS IT IS TOLD."); rest(p, k, 1200); }
			case "emerson" -> { p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 6000, 0, true, false, true)); p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 6000, 0, true, false, true)); p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 6000, 0, true, false, true)); sound(p, "block.conduit.activate", 1, 1.1); Life.at(p, "particle minecraft:splash ~ ~1 ~ 0.6 0.6 0.6 0.1 40"); rest(p, k, 200); }
			case "axel" -> { int n = 0; for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-6, -2, -6), p.blockPosition().offset(6, 2, 6))) { BlockState t = lv.getBlockState(b); if (!(t.getBlock() instanceof net.minecraft.world.level.block.CropBlock c) || !c.isMaxAge(t) || !p.mayInteract(lv, b)) continue; BlockPos at = b.immutable(); for (ItemStack d : Block.getDrops(t, lv, at, null, p, p.getMainHandItem())) Block.popResource(lv, p.blockPosition(), d); lv.setBlock(at, c.getStateForAge(0), 3); n++; } if (n == 0) { tell(p, "Nothing's ripe near here."); return; } sound(p, "block.crop.break", 1, 0.9); sound(p, "block.azalea_leaves.break", 1, 1.2); tell(p, "Picked and replanted " + n + "."); rest(p, k, 40); }
			case "gameboy" -> tell(p, today(p, k) ? "It's saved you once today." : "Carry it: once a day, it saves you from dying.");
			case "aristo" -> { if (today(p, k)) { tell(p, "You've shown it to everybody once today."); return; } spend(p, k); p.addEffect(new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 12000, 0, true, false, true)); sound(p, "item.book.page_turn", 1, 0.9); sound(p, "block.bell.use", 0.7, 1.2); }
			case "axiom" -> { int n = 0; for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(20))) { e.setNoPickUpDelay(); e.teleportTo(p.getX(), p.getY() + 0.3, p.getZ()); n++; } if (n == 0) { tell(p, "Nothing on the ground near you."); return; } sound(p, "block.beacon.power_select", 0.8, 1.6); Life.at(p, "particle minecraft:electric_spark ~ ~0.8 ~ 0.7 0.5 0.7 0.1 30"); rest(p, k, 30); }
			case "fract" -> { if (Radiance.ray(p, lv)) rest(p, k, 160); }
			case "galax" -> { if (Cosmos.pocket(p, lv)) rest(p, k, 900); else tell(p, "Look at a place within 24 blocks."); }
			case "vivi" -> { if (today(p, k)) { tell(p, "It's paid out for today."); return; } int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack g = p.getInventory().getItem(i); if (g.is(Items.GOLD_INGOT)) n += g.getCount(); } n = Math.min(16, n / 8); if (n == 0) { tell(p, "Carry at least 8 gold ingots. It wants something to work with."); return; } spend(p, k); Life.give(p, new ItemStack(Items.GOLD_INGOT, n)); sound(p, "block.note_block.bell", 1, 1.8); sound(p, "block.chain.place", 1, 1.4); Life.at(p, "particle minecraft:wax_on ~ ~1 ~ 0.5 0.6 0.5 0 24"); tell(p, "+" + n + " gold. \"Compound INTEREST, darling.\""); }
			case "allie" -> { if (kept(p)) return; p.setDeltaMovement(p.getDeltaMovement().x, 1.9, p.getDeltaMovement().z); p.syncVelocity = true; p.fallDistance = 0; SOFT.put(p.getUUID(), Life.now + 260); p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 240, 0, true, false, true)); sound(p, "entity.firework_rocket.launch", 1, 1.2); Life.at(p, "particle minecraft:heart ~ ~0.4 ~ 0.4 0.2 0.4 0 6"); Life.at(p, "particle minecraft:firework ~ ~ ~ 0.2 0.1 0.2 0.1 30"); rest(p, k, 260); }
			case "zib" -> { if (sneak) { if (!net.blackmarket.companion.body.Fleet.board(p)) tell(p, "None of the fleet is near you."); } else if (net.blackmarket.companion.body.Fleet.signal(p, true)) rest(p, k, 60); }
			case "steve" -> { p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1400, 0, true, false, true)); sound(p, "item.flintandsteel.use", 0.8, 1); rest(p, k, 1200); }
			case "patch" -> { var cl = ContainerLevelAccess.create(lv, p.blockPosition()); if (sneak) p.openMenu(new SimpleMenuProvider((id, inv, q) -> new net.minecraft.world.inventory.GrindstoneMenu(id, inv, cl) { @Override public boolean stillValid(Player z) { return true; } }, Component.translatable("container.grindstone_title"))); else p.openMenu(new SimpleMenuProvider((id, inv, q) -> new net.minecraft.world.inventory.CraftingMenu(id, inv, cl) { @Override public boolean stillValid(Player z) { return true; } }, Component.translatable("container.crafting"))); sound(p, "block.barrel.open", 0.6, 1.5); }
			case "vexis" -> { p.openMenu(new SimpleMenuProvider((id, inv, q) -> ChestMenu.threeRows(id, inv, p.getEnderChestInventory()), Component.translatable("container.enderchest"))); sound(p, "block.ender_chest.open", 0.5, 1.1); }
			case "bloo" -> { if (kept(p)) return; Vec3 l = p.getLookAngle(); p.setDeltaMovement(l.x * 0.5, 0.95, l.z * 0.5); p.syncVelocity = true; p.fallDistance = 0; SOFT.put(p.getUUID(), Life.now + 100); sound(p, "entity.slime.jump", 1, 0.8); Life.at(p, "particle minecraft:item_slime ~ ~ ~ 0.4 0.1 0.4 0 12"); rest(p, k, 50); }
			case "henry" -> { if (on == null) { tell(p, "Use it on a pet."); return; } if (!(on instanceof net.minecraft.world.entity.animal.Animal) || on instanceof TamableAnimal t && !t.isTame()) { tell(p, "It's for pets."); return; } if (on.getHealth() >= on.getMaxHealth()) { tell(p, "It's feeling fine."); return; } on.setHealth(on.getMaxHealth()); Life.particles(on, "minecraft:heart", 8); Life.at(on, "playsound minecraft:entity.generic.eat neutral @a[distance=..16] ~ ~ ~ 0.8 1.2"); rest(p, k, 20); }
			case "nia" -> { if (p.onGround()) { tell(p, "Use it as you fall."); return; } p.fallDistance = 0; p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 100, 0, true, false, true)); Life.at(p, "particle minecraft:end_rod ~ ~ ~ 0.5 0.2 0.5 0.05 14"); sound(p, "entity.breeze.slide", 0.6, 1.6); rest(p, k, 160); }
			case "glitch" -> { if (kept(p)) return; var w = WAS.get(p.getUUID()); if (w == null || w.size() < 4 || w.peekFirst().distanceTo(p.position()) < 0.8 || w.peekFirst().distanceTo(p.position()) > 48) { tell(p, "NOTHING TO UNDO."); return; } go(p, lv, w.peekFirst()); w.clear(); sound(p, "block.note_block.bit", 1, 0.7); rest(p, k, 160); }
			case "gdoodle" -> { int n = 0; for (Mob m : lv.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(20), q -> q instanceof NeutralMob && q.getTarget() == p)) { ((NeutralMob) m).stopBeingAngry(); m.setTarget(null); Life.particles(m, "minecraft:happy_villager", 6); n++; } sound(p, "entity.goat.ambient", 0.7, 1.7); tell(p, n == 0 ? "Nobody's cross with you." : "HONK. That's settled."); rest(p, k, 100); }
			case "pearl" -> { if (p.fishing == null) { tell(p, "Cast a line first."); return; } var h = (net.blackmarket.companion.mixin.FishingHookAccess) p.fishing; h.bm$lured(0); h.bm$hooked(12); Life.at(p.fishing, "particle minecraft:fishing ~ ~0.1 ~ 0.4 0 0.4 0.05 24"); sound(p, "entity.fishing_bobber.splash", 0.5, 1.4); rest(p, k, 300); }
			case "tul" -> { if (!p.isFallFlying()) { tell(p, "Use it while you're gliding."); return; } ItemStack r = new ItemStack(Items.FIREWORK_ROCKET); r.set(DataComponents.FIREWORKS, new Fireworks(3, List.of())); lv.addFreshEntity(new FireworkRocketEntity(lv, r, p)); rest(p, k, 30); }
			case "keeper" -> rooms(p);
			case "chaos" -> {
				if (kept(p)) return; Entity t = on != null ? on : aim(p, 40) instanceof EntityHitResult e ? e.getEntity() : null; if (!(t instanceof LivingEntity m) || t instanceof Player || boss(m) || net.blackmarket.companion.body.Crew.info(t) != null || t.isPassenger()) { tell(p, "Look at something alive. (Not a boss.)"); return; }
				Vec3 a = p.position(), b = t.position(), d = b.subtract(a); for (int i = 0; i < 24; i++) lv.sendParticles(ParticleTypes.WITCH, a.x + d.x * i / 24, a.y + 1 + d.y * i / 24, a.z + d.z * i / 24, 1, 0, 0, 0, 0); t.teleportTo(a.x, a.y, a.z); go(p, lv, b); sound(p, "entity.shulker.teleport", 1, 0.8); rest(p, k, 100);
			}
			case "kw" -> storm(p, lv, on);
			case "apo" -> tell(p, today(p, k) ? "It's saved you once today." : "Carry it: once a day, it lifts you out of the void.");
			case "bender" -> { p.openMenu(new SimpleMenuProvider((id, inv, q) -> ChestMenu.threeRows(id, inv, stash(p)), Component.literal("Bender's Stash"))); sound(p, "block.barrel.open", 0.6, 1.2); }
			case "bones" -> hound(p, lv);
			case "kettle" -> { if (hit == null) { tell(p, "Use it on the ground."); return; } if (hit.getDirection() != Direction.UP || !place(p, lv, InteractionHand.MAIN_HAND, hit, Blocks.CAMPFIRE, Items.CAMPFIRE, 6000)) { tell(p, "It wants a flat bit of ground."); return; } if (!today(p, k)) { spend(p, k); for (ServerPlayer q : lv.players()) if (q.distanceTo(p) < 8) { q.heal(8); q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 200, 0, true, false, true)); Life.particles(q, "minecraft:heart", 6); } tell(p, "It smells like supper. Everybody by the fire feels better."); } rest(p, k, 100); }
			// 8.3k: Bond 100 Heirlooms for all 10 new Legendary & Mythical followers
			case "worldsend" -> {
				Vec3 c = p.position();
				p.heal(8.0f);
				p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, true));
				int slowed = 0;
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(10), q -> q instanceof Enemy && q.isAlive() && !boss(q))) {
					e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 120, 5, false, true, true));
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 120, 0, false, false, false));
					e.setDeltaMovement(Vec3.ZERO);
					e.syncVelocity = true;
					slowed++;
				}
				for (int i = 0; i < 24; i++) {
					double a = i * Math.PI / 12.0;
					lv.sendParticles(ParticleTypes.END_ROD, c.x + Math.cos(a) * 5.0, c.y + 0.6, c.z + Math.sin(a) * 5.0, 1, 0, 0.1, 0, 0.02);
				}
				sound(p, "block.bell.resonate", 0.9, 1.35);
				tell(p, slowed > 0 ? "The Eleventh Hour strikes — " + slowed + " foes frozen in time." : "The Eleventh Hour chimes warmly.");
				rest(p, k, 600);
			}
			case "maw" -> {
				HitResult h = aim(p, 24);
				Vec3 at = h.getLocation();
				p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 300, 0, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.CONDUIT_POWER, 300, 0, true, false, true));
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(6), q -> q instanceof Enemy && q.isAlive())) {
					Vec3 pull = at.subtract(e.position()).multiply(1, 0, 1);
					if (pull.lengthSqr() > 0.05 && !boss(e)) { pull = pull.normalize().scale(0.85); e.setDeltaMovement(pull.x, 0.35, pull.z); e.syncVelocity = true; }
					e.hurtServer(lv, lv.damageSources().indirectMagic(p, p), boss(e) ? 6.0f : 11.0f);
				}
				lv.sendParticles(ParticleTypes.SPLASH, at.x, at.y + 0.5, at.z, 36, 2.2, 0.6, 2.2, 0.15);
				lv.sendParticles(ParticleTypes.SNOWFLAKE, at.x, at.y + 0.8, at.z, 20, 2.0, 0.8, 2.0, 0.04);
				sound(p, "block.anvil.land", 0.7, 0.65);
				sound(p, "entity.dolphin.splash", 0.9, 0.85);
				rest(p, k, 240);
			}
			case "starmage" -> {
				p.heal(6.0f);
				p.removeEffect(MobEffects.DARKNESS);
				p.removeEffect(MobEffects.BLINDNESS);
				p.removeEffect(MobEffects.WITHER);
				p.removeEffect(MobEffects.POISON);
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600, 0, true, false, true));
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9), q -> q instanceof Enemy && q.isAlive())) {
					e.hurtServer(lv, lv.damageSources().indirectMagic(p, p), boss(e) ? 5.0f : 9.0f);
					lv.sendParticles(ParticleTypes.END_ROD, e.getX(), e.getY() + 0.9, e.getZ(), 10, 0.3, 0.4, 0.3, 0.06);
				}
				lv.sendParticles(ParticleTypes.FIREWORK, p.getX(), p.getY() + 1.2, p.getZ(), 24, 2.2, 0.8, 2.2, 0.05);
				sound(p, "block.amethyst_block.chime", 1.0, 1.45);
				tell(p, "Starlight clears the dark.");
				rest(p, k, 300);
			}
			case "pipshark" -> {
				Vec3 dir = p.getLookAngle().multiply(1, 0, 1);
				if (dir.lengthSqr() < 0.01) dir = new Vec3(0, 0, 1); else dir = dir.normalize();
				Vec3 start = p.position().add(0, 0.8, 0);
				p.addEffect(new MobEffectInstance(MobEffects.SPEED, 140, 1, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 140, 0, true, false, true));
				for (int step = 1; step <= 14; step++) {
					Vec3 pt = start.add(dir.scale(step * 1.1));
					lv.sendParticles(ParticleTypes.BUBBLE_POP, pt.x, pt.y, pt.z, 5, 0.6, 0.3, 0.6, 0.05);
					lv.sendParticles(ParticleTypes.SPLASH, pt.x, pt.y, pt.z, 6, 0.7, 0.3, 0.7, 0.08);
					for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(pt, pt).inflate(1.8), q -> q instanceof Enemy && q.isAlive())) {
						e.hurtServer(lv, lv.damageSources().indirectMagic(p, p), boss(e) ? 4.0f : 8.5f);
					}
				}
				sound(p, "entity.dolphin.swim", 1.0, 1.3);
				sound(p, "entity.evoker_fangs.attack", 0.7, 1.4);
				rest(p, k, 200);
			}
			case "chubby" -> {
				for (ServerPlayer q : lv.players()) if (q.distanceTo(p) < 10) { q.heal(4.0f); q.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 0, true, false, true)); }
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(9), q -> q instanceof Enemy && q.isAlive())) {
					e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 2, false, true, true));
					e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 140, e.getTicksFrozen() + 160));
					e.hurtServer(lv, lv.damageSources().freeze(), boss(e) ? 4.0f : 7.0f);
				}
				lv.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.2, p.getZ(), 48, 3.2, 1.4, 3.2, 0.04);
				sound(p, "block.note_block.chime", 1.0, 1.4);
				tell(p, "Winter cheer! Foes chilled and friends warmed.");
				rest(p, k, 300);
			}
			case "creeper" -> {
				HitResult h = aim(p, 24);
				Vec3 at = h.getLocation();
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(4.5), q -> q instanceof Enemy && q.isAlive())) {
					e.hurtServer(lv, lv.damageSources().explosion(p, p), boss(e) ? 6.0f : 13.0f);
					if (!boss(e)) {
						Vec3 push = e.position().subtract(at).multiply(1, 0, 1);
						if (push.lengthSqr() > 0.01) push = push.normalize().scale(1.1);
						e.setDeltaMovement(push.x, 0.55, push.z);
						e.syncVelocity = true;
					}
				}
				lv.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y + 0.6, at.z, 1, 0, 0, 0, 0);
				lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, at.x, at.y + 0.8, at.z, 18, 1.8, 0.8, 1.8, 0.04);
				sound(p, "entity.generic.explode", 0.75, 1.25);
				tell(p, "A most civilized detonation.");
				rest(p, k, 200);
			}
			case "weevil" -> {
				int grown = 0;
				BlockPos c = p.blockPosition();
				for (BlockPos bp : BlockPos.betweenClosed(c.offset(-8, -2, -8), c.offset(8, 3, 8))) {
					BlockState bs = lv.getBlockState(bp);
					if (bs.getBlock() instanceof net.minecraft.world.level.block.BonemealableBlock && BoneMealItem.growCrop(new ItemStack(Items.BONE_MEAL), lv, bp.immutable())) {
						lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, bp.getX() + 0.5, bp.getY() + 0.6, bp.getZ() + 0.5, 2, 0.2, 0.2, 0.2, 0.02);
						grown++;
					}
				}
				for (TamableAnimal t : lv.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(12), q -> q.isTame() && q.isAlive())) {
					t.heal(6.0f);
					lv.sendParticles(ParticleTypes.HEART, t.getX(), t.getY() + 0.8, t.getZ(), 3, 0.2, 0.2, 0.2, 0.02);
				}
				sound(p, "block.note_block.flute", 1.0, 1.25);
				tell(p, grown > 0 ? "The orchard sings! Ripened " + grown + " plants." : "A sweet orchard melody!");
				rest(p, k, 240);
			}
			case "bloop" -> {
				for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(18), q -> q != p && q.isAlive())) {
					e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 160, 0, false, false, false));
					if (e instanceof Enemy && e.distanceTo(p) <= 10.0) {
						e.hurtServer(lv, lv.damageSources().sonicBoom(p), boss(e) ? 5.0f : 9.0f);
						if (!boss(e)) {
							Vec3 push = e.position().subtract(p.position()).multiply(1, 0, 1);
							if (push.lengthSqr() > 0.01) push = push.normalize().scale(1.1);
							e.setDeltaMovement(push.x, 0.4, push.z);
							e.syncVelocity = true;
						}
					}
				}
				lv.sendParticles(ParticleTypes.SONIC_BOOM, p.getX(), p.getY() + 1.1, p.getZ(), 1, 0, 0, 0, 0);
				lv.sendParticles(ParticleTypes.GLOW, p.getX(), p.getY() + 1.0, p.getZ(), 32, 3.5, 1.2, 3.5, 0.05);
				sound(p, "entity.warden.sonic_boom", 0.55, 0.55);
				tell(p, "BWOOOOMP! Sonar echoes through the deep.");
				rest(p, k, 300);
			}
			case "kitsy" -> {
				String sid = p.getUUID() + "|kitsy_season";
				String cur = data.mode.getOrDefault(sid, "spring");
				if (sneak) {
					String next = switch (cur) { case "spring" -> "summer"; case "summer" -> "autumn"; case "autumn" -> "winter"; default -> "spring"; };
					data.mode.put(sid, next); dirty = true;
					sound(p, "block.amethyst_block.chime", 0.8, 1.3);
					tell(p, "Seasonal Earth Prism: " + Character.toUpperCase(next.charAt(0)) + next.substring(1) + ".");
					return;
				}
				switch (cur) {
					case "spring" -> {
						p.heal(6.0f); p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1, true, false, true));
						lv.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 1.4, p.getZ(), 34, 2.4, 0.9, 2.4, 0.04);
						sound(p, "block.amethyst_block.chime", 0.9, 1.5);
						tell(p, "Spring Bloom: petals restore your vigor.");
					}
					case "summer" -> {
						p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0, true, false, true));
						for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), q -> q instanceof Enemy && q.isAlive())) {
							e.igniteForSeconds(5);
							e.hurtServer(lv, lv.damageSources().onFire(), boss(e) ? 4.0f : 8.5f);
						}
						lv.sendParticles(ParticleTypes.FLAME, p.getX(), p.getY() + 0.9, p.getZ(), 36, 2.8, 0.5, 2.8, 0.06);
						sound(p, "item.firecharge.use", 0.85, 1.1);
						tell(p, "Summer Sun: solar fire sweeps around you.");
					}
					case "autumn" -> {
						p.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false, true));
						for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), q -> q instanceof Enemy && q.isAlive())) {
							if (!boss(e)) { Vec3 push = e.position().subtract(p.position()).multiply(1, 0, 1); if (push.lengthSqr() > 0.01) push = push.normalize().scale(1.15); e.setDeltaMovement(push.x, 0.45, push.z); e.syncVelocity = true; }
							e.hurtServer(lv, lv.damageSources().indirectMagic(p, p), boss(e) ? 4.0f : 7.5f);
						}
						lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.getX(), p.getY() + 1.0, p.getZ(), 28, 2.6, 0.8, 2.6, 0.05);
						sound(p, "entity.breeze.wind_burst", 0.8, 0.95);
						tell(p, "Autumn Gale: ghostly winds scatter your foes.");
					}
					default -> {
						for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(8), q -> q instanceof Enemy && q.isAlive())) {
							e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 140, 3, false, true, true));
							e.setTicksFrozen(Math.min(e.getTicksRequiredToFreeze() + 140, e.getTicksFrozen() + 160));
							e.hurtServer(lv, lv.damageSources().freeze(), boss(e) ? 4.0f : 8.0f);
						}
						lv.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.2, p.getZ(), 42, 2.8, 1.0, 2.8, 0.04);
						sound(p, "block.glass.break", 0.7, 1.5);
						tell(p, "Winter Moon: frost locks your enemies down.");
					}
				}
				rest(p, k, 200);
			}
			case "brasswork" -> {
				p.addEffect(new MobEffectInstance(MobEffects.HASTE, 400, 1, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 1, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0, true, false, true));
				for (TamableAnimal f : net.blackmarket.companion.body.Crew.mine(p, 20)) {
					f.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 1, true, false, false));
					f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 400, 0, true, false, false));
					lv.sendParticles(ParticleTypes.CLOUD, f.getX(), f.getY() + 0.8, f.getZ(), 6, 0.3, 0.3, 0.3, 0.04);
				}
				lv.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 1.0, p.getZ(), 22, 0.8, 0.6, 0.8, 0.06);
				sound(p, "block.piston.extend", 0.9, 1.3);
				sound(p, "block.bell.use", 0.6, 1.6);
				tell(p, "OVERCLOCK ENGAGED! All hands boosted for 20 seconds.");
				rest(p, k, 600);
			}
			default -> {}
		}
	}

	// ---------------------------------------------------------------- the ones with more to them
	private static void compass(ServerPlayer p, ServerLevel lv, boolean sneak) {
		String me = p.getUUID().toString(), id = me + "|emma"; GlobalPos bed = p.getRespawnConfig() == null ? null : p.getRespawnConfig().respawnData().globalPos();
		if (sneak) {
			if (today(p, "emma")) { tell(p, "It's taken you home once today."); return; } if (kept(p)) return;
			ServerLevel to = bed == null ? lv.getServer().overworld() : lv.getServer().getLevel(bed.dimension()); if (to == null) return; BlockPos b = bed == null ? to.getRespawnData().pos() : bed.pos(); Vec3 at = stand(to, b);
			if (at == null) { tell(p, "There's no room to stand at your bed."); return; } spend(p, "emma"); go(p, to, at); tell(p, "There's no place like it!"); return;
		}
		String[] all = { "death", "bed", "emma" }; String now = data.mode.getOrDefault(id, "emma"); int i = 0; for (int j = 0; j < 3; j++) if (all[j].equals(now)) i = j;
		for (int j = 1; j <= 3; j++) {
			String w = all[(i + j) % 3]; GlobalPos to = switch (w) { case "death" -> p.getLastDeathLocation().orElse(null); case "bed" -> bed; default -> { GlobalPos g = null; for (Rooms.Room r : Rooms.rooms()) if (r.owner.equals(me) && r.key.equals("emma")) for (ServerLevel l : lv.getServer().getAllLevels()) if (l.dimension().identifier().toString().equals(r.dim)) g = GlobalPos.of(l.dimension(), new BlockPos(r.x, r.y, r.z)); yield g; } };
			if (to == null) continue;
			data.mode.put(id, w); dirty = true; String n = switch (w) { case "death" -> "Where you last died"; case "bed" -> "Your bed"; default -> "Emma's room"; };
			tell(p, to.dimension() != lv.dimension() ? n + ": in another dimension (" + to.pos().getX() + ", " + to.pos().getY() + ", " + to.pos().getZ() + ")" : n + ": " + (int) Math.sqrt(p.blockPosition().distSqr(to.pos())) + " blocks, " + way(p, Vec3.atCenterOf(to.pos()))); sound(p, "item.lodestone_compass.lock", 0.7, 1.4); return;
		}
		tell(p, "It doesn't know anywhere to point yet.");
	}
	private static void tide(ServerPlayer p, ServerLevel lv, boolean sneak) {
		String id = p.getUUID() + "|pearlq"; boolean dry = "dry".equals(data.mode.get(id));
		if (sneak) { data.mode.put(id, dry ? "wet" : "dry"); dirty = true; tell(p, dry ? "Tide Bottle: pours water." : "Tide Bottle: soaks up water and lava."); sound(p, "item.bottle.fill", 0.8, dry ? 1.3 : 0.8); return; }
		if (!p.mayBuild()) return;
		Vec3 a = p.getEyePosition(), b = a.add(p.getLookAngle().scale(5)); BlockHitResult h = lv.clip(new ClipContext(a, b, ClipContext.Block.OUTLINE, dry ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, p)); if (h.getType() == HitResult.Type.MISS) return;
		if (dry) {
			int n = 0; for (BlockPos q : BlockPos.betweenClosed(h.getBlockPos().offset(-2, -2, -2), h.getBlockPos().offset(2, 2, 2))) { BlockState s = lv.getBlockState(q); if (s.getFluidState().isEmpty() || !lv.mayInteract(p, q)) continue; if (s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock) { lv.setBlock(q, Blocks.AIR.defaultBlockState(), 3); n++; } else if (s.getBlock() instanceof net.minecraft.world.level.block.BucketPickup u && !u.pickupBlock(p, lv, q, s).isEmpty()) n++; }
			if (n > 0) { sound(p, "item.bucket.fill", 1, 0.9); rest(p, "pearlq", 8); } return;
		}
		BlockPos q = h.getBlockPos(); BlockState s = lv.getBlockState(q);
		if (!(s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlockContainer c && c.canPlaceLiquid(p, lv, q, s, Blocks.WATER.defaultBlockState().getFluidState()))) q = s.canBeReplaced() ? q : q.relative(h.getDirection());
		if (!lv.mayInteract(p, q) || !p.mayUseItemAt(q, h.getDirection(), p.getMainHandItem())) return;
		if (((net.minecraft.world.item.BucketItem) Items.WATER_BUCKET).emptyContents(p, lv, q, null)) rest(p, "pearlq", 4);
	}
	private static void ask(ServerPlayer p, String was) {
		String w = was == null ? "" : was.replace("\\", "").replace("\"", "");
		Life.at(p, "dialog show @s {type:\"minecraft:confirmation\",title:\"Endless Name Tag\",body:{type:\"minecraft:plain_message\",contents:\"Write a name, then right-click a mob to give it. Sneak and right-click to change the name.\"},inputs:[{type:\"minecraft:text\",key:\"n\",label:\"Name\",initial:\"" + w + "\",max_length:40}],yes:{label:\"Write it\",action:{type:\"minecraft:dynamic/run_command\",template:\"/bmcompanion heirloom name $(n)\"}},no:{label:\"Never mind\"}}");
	}
	/** (/bmcompanion heirloom name ...: that page) */
	public static void name(ServerPlayer p, String n) { load(); if (!Bond100.has(p, "capshun") && !packed(p, "capshun")) return; n = n.replaceAll("[\\p{Cntrl}§]", "").strip(); if (n.isEmpty()) return; data.mode.put(p.getUUID() + "|name", n.substring(0, Math.min(40, n.length()))); dirty = true; tell(p, "Written: " + n + ". Right-click a mob to give it."); }
	private static void smelt(ServerPlayer p, ServerLevel lv) {
		int left = 32;
		for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(5))) {
			ItemStack it = e.getItem(); if (left <= 0 || Bond100.is(it) || it.has(DataComponents.CUSTOM_DATA)) continue;
			var in = new SingleRecipeInput(it); var r = lv.recipeAccess().getRecipeFor(RecipeType.SMELTING, in, lv); if (r.isEmpty()) continue;
			ItemStack out = r.get().value().assemble(in); if (out.isEmpty()) continue; int n = Math.min(left, it.getCount()); left -= n; ItemStack all = out.copyWithCount(out.getCount() * n); it.shrink(n); if (it.isEmpty()) e.discard(); else e.setItem(it.copy());
			while (!all.isEmpty()) { ItemEntity o = new ItemEntity(lv, e.getX(), e.getY() + 0.1, e.getZ(), all.split(all.getMaxStackSize())); o.setPickUpDelay(10); lv.addFreshEntity(o); } lv.sendParticles(ParticleTypes.FLAME, e.getX(), e.getY() + 0.3, e.getZ(), 10, 0.2, 0.2, 0.2, 0.03);
		}
		if (left == 32) { tell(p, "Drop some raw ore or food on the ground first."); return; } sound(p, "item.firecharge.use", 0.8, 1.2); rest(p, "ashur", 80);
	}
	private static final Map<String, Integer> SEEN = Map.of("diamond_ore", 0x6CF0F0, "emerald_ore", 0x4CE070, "gold_ore", 0xFFD84A, "ancient_debris", 0xB07A5A, "chest", 0xFFB050, "barrel", 0xFFB050, "spawner", 0xFF6A8A, "vault", 0xFF6A8A);
	private static void ping(ServerPlayer p, ServerLevel lv) {
		if (kept(p)) return; int n = 0;
		for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-14, -10, -14), p.blockPosition().offset(14, 10, 14))) {
			String id = BuiltInRegistries.BLOCK.getKey(lv.getBlockState(b).getBlock()).getPath(); Integer c = null; for (var e : SEEN.entrySet()) if (id.endsWith(e.getKey())) c = e.getValue(); if (c == null || n >= 40) continue; n++;
			Display.BlockDisplay d = new Display.BlockDisplay(EntityTypes.BLOCK_DISPLAY, lv); d.setPos(b.getX(), b.getY(), b.getZ()); d.addTag(MARK); d.setGlowingTag(true); MARKS.put(d, Life.now + 160); ((net.blackmarket.companion.mixin.BlockDisplayAccess) d).bm$block(lv.getBlockState(b)); ((net.blackmarket.companion.mixin.DisplayAccess) d).bm$glow(c); lv.addFreshEntity(d);
		}
		sound(p, "block.bell.resonate", 0.8, 1.6); sound(p, "block.note_block.chime", 0.8, 0.7); tell(p, n == 0 ? "The hands go round, and find nothing." : "The hands stop: " + n + " thing" + (n == 1 ? "" : "s") + " worth finding near you."); rest(p, "omega", 600);
	}
	private static final String[] DYES = { "white", "light_gray", "gray", "black", "brown", "red", "orange", "yellow", "lime", "green", "cyan", "light_blue", "blue", "purple", "magenta", "pink" };
	private static void dye(ServerPlayer p, ServerLevel lv, BlockHitResult hit, boolean back) {
		if (hit == null) { tell(p, "Use it on wool, carpet, concrete, terracotta, glass or candles."); return; } BlockPos b = hit.getBlockPos(); BlockState s = lv.getBlockState(b); String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath(), rest = null; int at = -1;
		if (!p.mayBuild() || !lv.mayInteract(p, b)) return;
		for (int i = 0; i < DYES.length; i++) if (id.startsWith(DYES[i] + "_") && (at < 0 || DYES[i].length() > DYES[at].length())) at = i;
		if (at >= 0) rest = id.substring(DYES[at].length() + 1); else { rest = switch (id) { case "glass" -> "stained_glass"; case "glass_pane" -> "stained_glass_pane"; case "terracotta" -> "terracotta"; case "candle" -> "candle"; default -> null; }; }
		if (rest == null || !rest.matches("wool|carpet|concrete|concrete_powder|terracotta|glazed_terracotta|stained_glass|stained_glass_pane|candle")) { tell(p, "It only knows wool, carpet, concrete, terracotta, glass and candles."); return; }
		Block to = BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(DYES[Math.floorMod(at + (back ? -1 : 1), 16)] + "_" + rest)); if (to == Blocks.AIR) return;
		lv.setBlock(b, to.withPropertiesOf(s), 3); lv.playSound(null, b, net.minecraft.sounds.SoundEvents.DYE_USE, net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1f); rest(p, "gem", 3);
	}
	private static void storm(ServerPlayer p, ServerLevel lv, LivingEntity on) {
		HitResult h = on != null ? new EntityHitResult(on) : aim(p, 48); if (h.getType() == HitResult.Type.MISS) { tell(p, "Look at where it should strike."); return; } Vec3 at = h.getLocation();
		var bolt = new net.minecraft.world.entity.LightningBolt(EntityTypes.LIGHTNING_BOLT, lv); bolt.setPos(at); bolt.setVisualOnly(true); lv.addFreshEntity(bolt);
		for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(3), q -> q instanceof Enemy && q.isAlive())) e.hurtServer(lv, lv.damageSources().source(net.minecraft.world.damagesource.DamageTypes.LIGHTNING_BOLT, p), 9);
		rest(p, "kw", 120);
	}
	private static void hound(ServerPlayer p, ServerLevel lv) {
		if (kept(p)) return; Vec3 at = stand(lv, p.blockPosition().relative(p.getDirection(), 2)); if (at == null) at = p.position();
		Wolf w = new Wolf(EntityTypes.WOLF, lv); w.setPos(at); w.tame(p); w.addTag(HOUND); w.addTag("bm.seen"); w.setSilent(true); w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, true, false, false)); w.setCustomName(Component.literal("Bone Hound").withColor(0xECE4D0));
		w.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60); w.setHealth(60); w.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE).setBaseValue(8); w.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0.36);
		Display.ItemDisplay d = new Display.ItemDisplay(EntityTypes.ITEM_DISPLAY, lv); ItemStack it = new ItemStack(Items.PAPER); it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "hl_hound")); d.setPos(at.add(0, 0.55, 0)); d.addTag(HOUND); d.getSlot(0).set(it); ((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setGlide(2);
		Hound h = new Hound(); h.w = w; h.d = d; h.till = Life.now + 900; HOUNDS.add(h); lv.addFreshEntity(w); lv.addFreshEntity(d); lv.sendParticles(ParticleTypes.POOF, at.x, at.y + 0.5, at.z, 16, 0.4, 0.4, 0.4, 0.02); sound(p, "entity.skeleton.ambient", 1, 1.6); sound(p, "block.note_block.flute", 1.2, 1.8); rest(p, "bones", 3600);
	}
	private static void rooms(ServerPlayer p) {
		if (today(p, "keeper")) { tell(p, "It's warm still. Tomorrow, dear."); return; } if (kept(p)) return;
		List<String> ids = new ArrayList<>(); List<ActionButton> a = new ArrayList<>(); String me = p.getUUID().toString();
		for (Rooms.Room r : Rooms.rooms()) if (r.owner.equals(me) && ids.size() < 36 && Rooms.idOf(r) instanceof String id && Rooms.info(r.key) instanceof net.blackmarket.companion.body.Crew.Info i) { a.add(Hearts.btn(Component.literal(i.name() + "'s room" + (r.no > 1 ? " " + r.no : "")).withColor(i.color()), "Go to this room. Works once per day.", CODE + ids.size(), 180)); ids.add(id); }
		if (ids.isEmpty()) { tell(p, "None of your followers has a room yet."); return; } LIST.put(p.getUUID(), ids);
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(Component.literal("Hearthstone Signet").withColor(0xFFD070), Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(Component.literal("Choose a room to travel to. Works once per day.").withColor(0xD8D8D8), 300)), List.of()), a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}
	static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		List<String> l = LIST.get(p.getUUID()); int i = c - CODE; if (l == null || i >= l.size() || today(p, "keeper") || !Bond100.has(p, "keeper") && !packed(p, "keeper") || kept(p)) return true;
		for (Rooms.Room r : Rooms.rooms()) if (l.get(i).equals(Rooms.idOf(r)) && r.owner.equals(p.getUUID().toString())) for (ServerLevel lv : p.level().getServer().getAllLevels()) if (lv.dimension().identifier().toString().equals(r.dim)) { Vec3 at = stand(lv, new BlockPos(r.x, r.y - 1, r.z)); if (at == null) { tell(p, "There's no room to stand in there."); return true; } spend(p, "keeper"); Duo.later(1, () -> go(p, lv, at)); return true; }
		return true;
	}

	// ================================================================ each tick
	static void tick(MinecraftServer s) {
		load(); boolean sec = Life.now % 20 == 5;
		for (Hound h : List.copyOf(HOUNDS)) {
			if (h.w.isRemoved() || !h.w.isAlive() || Life.now > h.till || h.w.getOwner() == null || h.w.getOwner().level() != h.w.level()) { if (h.w.level() instanceof ServerLevel lv) { lv.sendParticles(ParticleTypes.POOF, h.d.getX(), h.d.getY(), h.d.getZ(), 14, 0.3, 0.2, 0.3, 0.02); Life.at(h.d, "playsound minecraft:entity.skeleton.death neutral @a[distance=..16] ~ ~ ~ 0.8 1.5"); } h.w.discard(); h.d.discard(); HOUNDS.remove(h); continue; }
			if (h.w.isInSittingPose()) h.w.setOrderedToSit(false); double sp = h.w.getDeltaMovement().horizontalDistance(); h.d.setPos(h.w.getX(), h.w.getY() + 0.55 + (sp > 0.03 ? Math.abs(Math.sin(Life.now * 0.55)) * 0.14 : 0), h.w.getZ()); h.d.setYRot(h.w.yBodyRot + 180); h.d.setXRot(sp > 0.03 ? (float) Math.sin(Life.now * 0.55) * 8 : 0);
			if (sec && h.w.getTarget() == null) { Mob t = null; double bd = 256; for (Mob m : h.w.level().getEntitiesOfClass(Mob.class, h.w.getBoundingBox().inflate(14), q -> q instanceof Enemy && q.isAlive() && !q.isInvisible())) if (m.distanceToSqr(h.w) < bd) { bd = m.distanceToSqr(h.w); t = m; } if (t != null) h.w.setTarget(t); }
			if (h.w.getTarget() instanceof Player) h.w.setTarget(null);
		}
		if (!MARKS.isEmpty()) MARKS.entrySet().removeIf(e -> { if (Life.now < e.getValue() && !e.getKey().isRemoved()) return false; e.getKey().discard(); return true; });
		if (!sec) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			UUID u = p.getUUID(); if (p.isSpectator()) continue;
			if (Bond100.has(p, "steve")) p.addEffect(new MobEffectInstance(MobEffects.HASTE, 60, 0, true, false, true));
			var w = WAS.computeIfAbsent(u, x -> new ArrayDeque<>()); if (p.isPassenger() || p.isDeadOrDying()) w.clear(); else { w.addLast(p.position()); while (w.size() > 4) w.pollFirst(); }
			if (p.onGround() && !p.isPassenger()) FIRM.put(u, GlobalPos.of(p.level().dimension(), p.blockPosition()));
			// (Apophiss's scale)
			if (p.getY() < p.level().getMinY() - 6 && p.isAlive() && !today(p, "apo") && (Bond100.has(p, "apo") || packed(p, "apo")) && FIRM.get(u) instanceof GlobalPos g && g.dimension() == p.level().dimension()) {
				Vec3 at = stand(p.level(), g.pos()); if (at == null) at = Vec3.atBottomCenterOf(p.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING, g.pos()));
				spend(p, "apo"); p.setDeltaMovement(Vec3.ZERO); go(p, p.level(), at); SOFT.put(u, Life.now + 60); sound(p, "item.totem.use", 0.7, 1.1); Life.particles(p, "minecraft:totem_of_undying", 30); p.sendSystemMessage(Component.literal("The Ouroboros Scale bites its tail, and you're back where you stood.").withColor(0x5AD08A));
			}
		}
		// (Kettle's fires go out)
		if (Life.now % 100 < 20 && !data.placed.isEmpty()) for (var e : List.copyOf(data.placed.entrySet())) {
			String[] v = e.getValue().split(" "), k = e.getKey().split("\\|"); if (v.length < 2 || Ties.time() < Long.parseLong(v[1])) continue;
			for (ServerLevel lv : s.getAllLevels()) if (lv.dimension().identifier().toString().equals(k[0])) { BlockPos b = BlockPos.of(Long.parseLong(k[1])); if (!lv.isLoaded(b)) continue; if (BuiltInRegistries.BLOCK.getKey(lv.getBlockState(b).getBlock()).toString().equals(v[0])) { lv.removeBlock(b, false); lv.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, b.getX() + 0.5, b.getY() + 0.3, b.getZ() + 0.5, 6, 0.2, 0.1, 0.2, 0.01); } data.placed.remove(e.getKey()); dirty = true; }
		}
		if (Life.now % 6000 < 20) save();
	}
	/** /bmcompanion heirloom give <who> (operators); heirloom name <words> (the name tag's page) */
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
		var give = net.minecraft.commands.Commands.literal("give").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)));
		for (String k : Bond100.KEYS) give.then(net.minecraft.commands.Commands.literal(k).executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); Life.give(p, Bond100.make(p, k)); return 1; }));
		give.then(net.minecraft.commands.Commands.literal("all").executes(c -> { ServerPlayer p = c.getSource().getPlayerOrException(); for (String k : Bond100.KEYS) Life.give(p, Bond100.make(p, k)); return Bond100.KEYS.size(); }));
		return net.minecraft.commands.Commands.literal("heirloom").then(give).then(net.minecraft.commands.Commands.literal("name").then(net.minecraft.commands.Commands.argument("n", net.minecraft.commands.arguments.StringArgument.greedyString()).executes(c -> { name(c.getSource().getPlayerOrException(), net.minecraft.commands.arguments.StringArgument.getString(c, "n")); return 1; })));
	}
}
