package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.math.Transformation;
import net.blackmarket.companion.BMCompanion;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 8.3i: MYTHIC & LEGENDARY PACK (#85..#88) — Claude-faithful unified follower engine:
 *   #85 Senor Weevil  (weevil    / Mythical Tier V)  — Acorn-weevil fruit lover with Pale Dryad affinity
 *   #86 The Bloop     (bloop     / Mythical Tier V)  — Deep-sea octopus with resonant BLOOP sonar & tentacle tangle
 *   #87 Kitsy         (kitsy     / Mythical Tier V)  — 4-tailed Kitsune whose fur & attacks shift with the season/biome
 *   #88 Aurelius-IX   (brasswork / Legendary Tier IV)— Vivienne Vault's golden steampunk clockwork robot
 *
 * All 4 feature hard Kaiju-caliber multi-step unlock trials, joint-locked 60 FPS animations,
 * full Home/Room support, Rat Pack + Partner Wheel + Full House + Claude-exact KeepUp,
 * daily pet/feed caps, sit-lock in duels, bespoke EntranceVfx, and choreographed Tier IV/V combat!
 */
public final class MythicPack {
	private MythicPack() {}

	public static final String KEY_WEEVIL = "weevil";
	public static final String KEY_BLOOP  = "bloop";
	public static final String KEY_KITSY  = "kitsy";
	public static final String KEY_BRASS  = "brasswork";

	public static final int CODE_BASE = 101090; // 101090..101149 (15 codes per follower: idx*15 + off)
	public static final int CODE_MAX  = 101149;

	private static final int OFF_TOGGLE = 0, OFF_MENU = 1, OFF_UNPACK = 2, OFF_SIT = 3, OFF_HOME = 4,
		OFF_SWAP = 5, OFF_SHINY = 6, OFF_QUIET = 7, OFF_PART = 8, OFF_AGG = 9, OFF_NEU = 10, OFF_PAS = 11, OFF_SEASON = 12;

	public record Spec(
		int idx, String key, String name, String title, String prefix, int color, String hex,
		String itemId, String itemName, String petTag, String hostTag, String hitTag, String callTag, String askFn,
		int fhw, float scale, double maxHp, double armor, double baseAtk, String[] roles, double[][] offsets
	) {}

	public static final Spec WEEVIL = new Spec(
		0, KEY_WEEVIL, "Se\u00f1or Weevil", "The Booted Acorn Gentleman", "wv", 0xE8B24A, "#e8b24a",
		"weevil_acorn", "Se\u00f1or Weevil's Golden Acorn", "bm.wvpet", "bm.wv_host", "bm.wv_hit", "bm.wv_call", "bm:p282/ask/weevil",
		99, 0.96f, 220.0, 12.0, 14.0,
		new String[] { "body", "head", "hat", "boots", "aura" },
		new double[][] { {0, 0.42, 0}, {0, 0.62, -0.34}, {0, 1.02, -0.22}, {0, 0.14, 0}, {0, 0.56, 0} }
	);
	public static final Spec BLOOP = new Spec(
		1, KEY_BLOOP, "The Bloop", "Abyssal Sonar Octopus", "bp", 0x38D8E8, "#38d8e8",
		"bloop_shell", "The Bloop's Sonar Shell", "bm.blppet", "bm.blp_host", "bm.blp_hit", "bm.blp_call", "bm:p282/ask/bloop",
		100, 1.08f, 250.0, 14.0, 14.5,
		new String[] { "body", "head", "tents_f", "tents_b", "ring" },
		new double[][] { {0, 0.72, 0.04}, {0, 0.58, -0.14}, {0, 0.24, -0.22}, {0, 0.24, 0.24}, {0, 0.58, 0} }
	);
	public static final Spec KITSY = new Spec(
		2, KEY_KITSY, "Kitsie", "Heir to the Seasonal Earth Gem", "kt", 0xFF98C4, "#ff98c4",
		"kitsy_bell", "Kitsie's Seasonal Gem Bell", "bm.ktpet", "bm.kt_host", "bm.kt_hit", "bm.kt_call", "bm:p282/ask/kitsy",
		101, 1.00f, 235.0, 12.0, 15.0,
		new String[] { "body", "head", "tails_l", "tails_r", "orbs" },
		new double[][] { {0, 0.42, 0}, {0, 0.66, -0.36}, {-0.18, 0.56, 0.42}, {0.18, 0.56, 0.42}, {0, 0.85, 0} }
	);
	public static final Spec BRASS = new Spec(
		3, KEY_BRASS, "Aurelius-IX", "Vivienne Vault's Gilded Automaton", "bw", 0xF5C444, "#f5c444",
		"brasswork_key", "Aurelius's Winding Key", "bm.bwpet", "bm.bw_host", "bm.bw_hit", "bm.bw_call", "bm:p282/ask/brasswork",
		102, 1.12f, 260.0, 18.0, 15.0,
		new String[] { "body", "head", "armr", "arml", "gears" },
		new double[][] { {0, 0.64, 0}, {0, 1.32, 0}, {-0.54, 0.96, 0}, {0.54, 0.96, 0}, {0, 1.02, 0.44} }
	);

	public static final List<Spec> ALL = List.of(WEEVIL, BLOOP, KITSY, BRASS);
	public static final Map<String, Spec> BY_KEY = Map.of(KEY_WEEVIL, WEEVIL, KEY_BLOOP, BLOOP, KEY_KITSY, KITSY, KEY_BRASS, BRASS);
	public static final Map<String, Spec> BY_ITEM = Map.of(WEEVIL.itemId, WEEVIL, BLOOP.itemId, BLOOP, KITSY.itemId, KITSY, BRASS.itemId, BRASS);
	public static final int ST_SIT = 1, ST_WALK = 2, ST_ATK = 4, ST_HAPPY = 8, ST_ULT = 16;

	public static Spec byKey(String k) { return k == null ? null : BY_KEY.get(k); }
	public static boolean isHost(Entity e) {
		if (e == null) return false;
		var tags = e.entityTags();
		for (Spec sp : ALL) if (tags.contains(sp.hostTag) || tags.contains(sp.petTag)) return true;
		return false;
	}
	private static Item copperBlockItem() {
		return net.minecraft.core.registries.BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace("copper_block"));
	}

	// ================================================================ PERSISTENT DATA
	static final class Profile {
		boolean owned, packed, shinyOwned, shinyOn, quiet;
		boolean particles = true;
		int seasonLock; // Kitsy only: 0=Auto, 1=Spring, 2=Summer, 3=Autumn, 4=Winter
		int kitsySeasonsMask; // bitmask 1..15 for the 4-biome pilgrimage!
		long lastPetDay = -99999L, lastFeedDay = -99999L;
		int petsToday;
	}
	static final class SaveBlob { Map<String, Map<String, Profile>> data = new HashMap<>(); }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SaveBlob SAVE = new SaveBlob();
	private static Path SAVE_PATH;
	private static boolean dirty;
	private static int globalTick;

	private static Profile of(UUID uid, String key) {
		return SAVE.data.computeIfAbsent(uid.toString(), k -> new HashMap<>()).computeIfAbsent(key, k -> new Profile());
	}
	private static Profile of(ServerPlayer p, String key) { return of(p.getUUID(), key); }
	private static void touch() { dirty = true; }

	private static void load(MinecraftServer s) {
		SAVE_PATH = s.getWorldPath(LevelResource.ROOT).resolve("bmcompanion_mythicpack.json");
		SAVE = new SaveBlob();
		if (Files.exists(SAVE_PATH)) {
			try {
				SaveBlob b = GSON.fromJson(Files.readString(SAVE_PATH, StandardCharsets.UTF_8), SaveBlob.class);
				if (b != null && b.data != null) SAVE = b;
			} catch (Exception e) { BMCompanion.LOG.warn("MythicPack: failed loading save", e); }
		}
		dirty = false;
	}
	private static void save() {
		if (SAVE_PATH == null || !dirty) return;
		net.blackmarket.companion.Perf.writeAtomic(SAVE_PATH, GSON.toJson(SAVE));
		dirty = false;
	}

	// ================================================================ RUNTIME STATE
	static final class PetState {
		final Spec spec;
		final UUID owner;
		final boolean roomHome;
		final Map<String, UUID> parts = new HashMap<>();
		UUID hitId;
		float yaw;
		int tick, cd1, cd2, ultCd, ultTick, atkAnim, happyAnim, chatterCd = 420;
		int lastState = -1;
		String lastPal = "";
		boolean walking;
		UUID tangledId;
		int tangleTicks;
		Vec3 ultCenter;
		PetState(Spec spec, UUID owner, float yaw, boolean roomHome) {
			this.spec = spec; this.owner = owner; this.yaw = yaw; this.roomHome = roomHome;
		}
	}

	static final class WildTrial {
		final Spec spec;
		final ServerLevel lv;
		final UUID player;
		final Vec3 anchor;
		final Map<String, UUID> parts = new HashMap<>();
		UUID hitId;
		float yaw;
		int tick, stage; // 0=offering, 1=ambush active, 2=cleared
		final List<UUID> ambush = new ArrayList<>();
		WildTrial(Spec spec, ServerLevel lv, UUID player, Vec3 anchor, float yaw) {
			this.spec = spec; this.lv = lv; this.player = player; this.anchor = anchor; this.yaw = yaw;
		}
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<String, WildTrial> WILD = new HashMap<>(); // playerUUID+":"+key
	private static final Map<String, Long> WILD_CD = new HashMap<>();
	private static final Map<UUID, Long> LAST_CLICK = new HashMap<>();

	// ================================================================ PUBLIC API
	public static boolean owns(ServerPlayer p, String key) { return p != null && of(p, key).owned; }
	public static boolean hasShiny(ServerPlayer p, String key) { return p != null && of(p, key).shinyOwned; }
	public static boolean isPacked(ServerPlayer p, String key) { return p != null && of(p, key).packed; }
	public static boolean isOut(ServerPlayer p, String key) { return findActivePet(p, key) != null; }

	public static boolean packItem(ServerPlayer p, String itemId) {
		Spec sp = BY_ITEM.get(itemId);
		if (sp == null) return false;
		Profile pr = of(p, sp.key);
		pr.owned = true; pr.packed = true; touch();
		return true;
	}

	public static ItemStack createItem(Spec sp) {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", sp.itemId));
		st.set(DataComponents.ITEM_NAME, txt(sp.itemName, sp.color, true));
		String tierLine = sp == BRASS ? "\u2605 Legendary Follower (Tier IV)" : "\u2726 Mythical Follower (Tier V)";
		st.set(DataComponents.LORE, new ItemLore(List.of(
			txt(tierLine + " — " + sp.title, 0xD8D0F0, false),
			txt("Right-click: Call / Send Home | Shift + Right-click: Menu", 0xAAAAAA, false)
		)));
		CompoundTag tag = new CompoundTag();
		tag.putString("bm", sp.itemId);
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return st;
	}

	public static Wolf findActivePet(ServerPlayer p, String key) {
		if (p == null || !(p.level() instanceof ServerLevel)) return null;
		MinecraftServer s = p.level().getServer();
		for (var e : PETS.entrySet()) {
			PetState ps = e.getValue();
			if (!ps.roomHome && ps.owner.equals(p.getUUID()) && ps.spec.key.equals(key)) {
				for (ServerLevel lv : s.getAllLevels()) {
					if (lv.getEntity(e.getKey()) instanceof Wolf w && w.isAlive() && !w.isRemoved()) return w;
				}
			}
		}
		return null;
	}

	public static void dismissAllFor(ServerPlayer p) {
		for (Spec sp : ALL) dismissFor(p, sp.key);
	}

	public static void dismissFor(ServerPlayer p, String key) {
		if (p == null) return;
		KeepUp.cancel(p, key);
		MinecraftServer s = p.level().getServer();
		for (var e : List.copyOf(PETS.entrySet())) {
			PetState ps = e.getValue();
			if (ps.roomHome || !ps.owner.equals(p.getUUID()) || !ps.spec.key.equals(key)) continue;
			PETS.remove(e.getKey());
			for (ServerLevel lv : s.getAllLevels()) {
				Entity ent = lv.getEntity(e.getKey());
				if (ent instanceof Wolf w) {
					List<Display.ItemDisplay> ds = new ArrayList<>();
					for (UUID pid : ps.parts.values()) if (lv.getEntity(pid) instanceof Display.ItemDisplay d && !d.isRemoved()) ds.add(d);
					if (ps.hitId != null) { Entity h = lv.getEntity(ps.hitId); if (h != null) h.discard(); }
					Crew.release(w);
					if (!ps.parts.isEmpty()) EntranceVfx.playLeave(lv, ps.spec.key, w.position(), ps.parts.values());
					if (!w.isRemoved()) w.discard();
				} else {
					removeParts(lv, ps.parts, ps.hitId);
				}
			}
		}
	}

	public static void stopping(MinecraftServer s) {
		for (var e : List.copyOf(PETS.entrySet())) {
			for (ServerLevel lv : s.getAllLevels()) {
				removeParts(lv, e.getValue().parts, e.getValue().hitId);
				Entity ent = lv.getEntity(e.getKey());
				if (ent != null && !ent.isRemoved()) {
					if (ent instanceof Wolf w) Crew.release(w);
					ent.discard();
				}
			}
		}
		PETS.clear();
		for (WildTrial wt : List.copyOf(WILD.values())) cleanupWild(wt);
		WILD.clear();
		save();
	}

	public static boolean hasItemOrPacked(ServerPlayer p, Spec sp) {
		if (isPacked(p, sp.key)) return true;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (sp.itemId.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) return true;
		}
		return false;
	}

	public static void appendPartnerRows(ServerPlayer p, ListTag acts) {
		for (Spec sp : ALL) {
			if (!hasItemOrPacked(p, sp)) continue;
			boolean out = isOut(p, sp.key);
			int base = CODE_BASE + sp.idx * 15;
			acts.add(OwnShadow.button(out ? "Send " + sp.name + " home" : "Call " + sp.name,
				out ? "#c8c8c8" : sp.hex, out ? "Dismiss " + sp.name : "Summon " + sp.name, base + OFF_TOGGLE));
			acts.add(OwnShadow.button("\u2699 Menu", "white", sp.name + "'s menu", base + OFF_MENU));
			if (isPacked(p, sp.key)) {
				acts.add(OwnShadow.button("Take item back", "gray", "Remove " + sp.itemName + " from Rat Pack", base + OFF_UNPACK));
			}
		}
	}

	// ================================================================ ROOMS (HOMES) SUPPORT
	public static Wolf spawnRoomHost(ServerLevel lv, String ownerUuid, String key, Vec3 pos, float yaw) {
		Spec sp = BY_KEY.get(key);
		if (sp == null) return null;
		UUID uid;
		try { uid = UUID.fromString(ownerUuid); } catch (Exception e) { return null; }
		Wolf w = EntityTypes.WOLF.create(lv, EntitySpawnReason.EVENT);
		if (w == null) return null;
		w.setPos(pos.x, pos.y, pos.z);
		w.setYRot(yaw); w.yBodyRot = yaw; w.setYHeadRot(yaw);
		w.addTag(sp.petTag); w.addTag(sp.hostTag); w.addTag("bm.ffpet"); w.addTag("bm.rmpet");
		w.addTag("bm.seen"); w.addTag("bm.named");
		w.setPersistenceRequired(); w.setSilent(true); w.setInvisible(true); w.setTame(true, false);
		w.setCustomName(txt(sp.name, sp.color, true));
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
		if (!lv.addFreshEntity(w)) return null;

		PetState ps = new PetState(sp, uid, yaw, true);
		String pal = paletteFor(lv, w.blockPosition(), of(uid, sp.key), sp);
		spawnRig(lv, w, ps, pal, 0);
		PETS.put(w.getUUID(), ps);
		return w;
	}

	public static void discardRoomHost(Wolf w) {
		if (w == null) return;
		PetState ps = PETS.remove(w.getUUID());
		if (ps != null && w.level() instanceof ServerLevel lv) removeParts(lv, ps.parts, ps.hitId);
		if (!w.isRemoved()) w.discard();
	}

	// ================================================================ INIT
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(MythicPack::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(MythicPack::stopping);
		ServerTickEvents.END_SERVER_TICK.register(MythicPack::tick);

		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			String id = ChaosGem.bmId(sp.getItemInHand(hand));
			Spec spec = id != null ? BY_ITEM.get(id) : null;
			if (spec == null) return InteractionResult.PASS;
			if (!owns(sp, spec.key)) { Profile pr = of(sp, spec.key); pr.owned = true; touch(); }
			if (sp.isShiftKeyDown()) openMenu(sp, spec);
			else togglePet(sp, spec);
			return InteractionResult.SUCCESS;
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			if (entity instanceof Interaction ia) {
				for (WildTrial wt : List.copyOf(WILD.values())) {
					if (ia.getUUID().equals(wt.hitId)) {
						handleWildClick(sp, wt);
						return InteractionResult.SUCCESS;
					}
				}
			}
			Wolf w = resolveWolf(entity);
			if (w == null) return InteractionResult.PASS;
			PetState ps = PETS.get(w.getUUID());
			if (ps == null) return InteractionResult.PASS;
			if (ps.roomHome) {
				sp.sendOverlayMessage(txt(ps.spec.name + " greets you warmly from home!", ps.spec.color, false));
				return InteractionResult.SUCCESS;
			}
			if (!sp.getUUID().equals(ps.owner)) return InteractionResult.PASS;
			long now = sp.level().getGameTime();
			if (now - LAST_CLICK.getOrDefault(sp.getUUID(), -99L) < 5L) return InteractionResult.SUCCESS;
			LAST_CLICK.put(sp.getUUID(), now);

			ItemStack held = sp.getMainHandItem();
			if (sp.isShiftKeyDown() && held.isEmpty()) {
				petFollower(sp, w, ps);
				return InteractionResult.SUCCESS;
			}
			if (!held.isEmpty() && tryFeed(sp, w, ps, held)) return InteractionResult.SUCCESS;
			boolean sit = !w.isOrderedToSit();
			if (sit && Duel.blockSit(w)) return InteractionResult.SUCCESS;
			w.setOrderedToSit(sit); w.setInSittingPose(sit); w.getNavigation().stop();
			sp.sendOverlayMessage(txt(ps.spec.name + (sit ? " sits and waits." : " follows along!"), ps.spec.color, false));
			return InteractionResult.SUCCESS;
		});

		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, dmg) -> {
			if (!(entity instanceof Wolf w)) return true;
			PetState ps = PETS.get(w.getUUID());
			if (ps == null) return true;
			if (ps.roomHome) { w.setHealth(w.getMaxHealth()); return false; }
			ServerPlayer owner = w.level().getServer() != null ? w.level().getServer().getPlayerList().getPlayer(ps.owner) : null;
			if (owner != null) {
				owner.sendSystemMessage(Component.literal("[").withColor(0x555555)
					.append(Component.literal("Black Market").withColor(0xAA00AA).withStyle(st -> st.withBold(true)))
					.append(Component.literal("] ").withColor(0x555555))
					.append(txt(ps.spec.name + " fainted and returned home to recover!", ps.spec.color, true)));
				dismissFor(owner, ps.spec.key);
			}
			return false;
		});
	}

	private static Wolf resolveWolf(Entity e) {
		if (e instanceof Wolf w && PETS.containsKey(w.getUUID())) return w;
		if (e instanceof Interaction ia && ia.level() instanceof ServerLevel lv) {
			for (var en : PETS.entrySet()) {
				if (ia.getUUID().equals(en.getValue().hitId) && lv.getEntity(en.getKey()) instanceof Wolf w) return w;
			}
		}
		return null;
	}

	// ================================================================ SUMMON / GRANT
	public static void togglePet(ServerPlayer p, Spec sp) {
		if (isOut(p, sp.key)) dismissFor(p, sp.key);
		else summonPet(p, sp);
	}

	public static boolean summonPet(ServerPlayer p, String key) {
		Spec sp = BY_KEY.get(key);
		return sp != null && summonPet(p, sp);
	}

	public static boolean summonPet(ServerPlayer p, Spec sp) {
		if (p == null || !(p.level() instanceof ServerLevel lv) || isOut(p, sp.key)) return false;
		if (!hasRoom(p, sp)) return false;
		KeepUp.cancel(p, sp.key);
		Profile pr = of(p, sp.key);
		if (!pr.shinyOwned && ThreadLocalRandom.current().nextInt(100) == 0) {
			pr.shinyOwned = true; pr.shinyOn = true; touch();
			p.sendSystemMessage(txt("\u2726 SHINY UNLOCKED!! " + sp.name + " shimmered into its rare Shiny form!", 0xFFE680, true));
		}

		Wolf w = EntityTypes.WOLF.create(lv, EntitySpawnReason.EVENT);
		if (w == null) return false;
		double rad = Math.toRadians(p.getYRot());
		Vec3 at = p.position().add(-Math.sin(rad) * 2.0, 0.1, Math.cos(rad) * 2.0);
		w.setPos(at.x, at.y, at.z);
		w.setYRot(p.getYRot()); w.yBodyRot = p.getYRot(); w.setYHeadRot(p.getYRot());
		w.tame(p); w.setPersistenceRequired(); w.setSilent(true); w.setInvisible(true);
		w.addTag(sp.petTag); w.addTag(sp.hostTag); w.addTag("bm.seen"); w.addTag("bm.ally"); w.addTag("bm.named");
		w.setCustomName(txt(sp.name, sp.color, true));
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
		if (sp == BLOOP) w.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, Integer.MAX_VALUE, 0, false, false, false));
		Shadows.set(w, Attributes.MAX_HEALTH, sp.maxHp); w.setHealth((float) sp.maxHp);
		Shadows.set(w, Attributes.ARMOR, sp.armor);
		Shadows.set(w, Attributes.ATTACK_DAMAGE, sp.baseAtk);
		Shadows.set(w, Attributes.MOVEMENT_SPEED, 0.35);
		Shadows.set(w, Attributes.FOLLOW_RANGE, 32.0);
		Shadows.set(w, Attributes.STEP_HEIGHT, 1.2);
		lv.addFreshEntity(w);

		MinecraftServer srv = lv.getServer();
		int pid = ChaosGem.score(srv, p, "bm.pid");
		if (pid > 0) ChaosGem.setScore(srv, w, "bm.pid", pid);
		int fm = Math.clamp(ChaosGem.score(srv, p, "bm.fmode"), 0, 2);
		ChaosGem.setScore(srv, w, "bm.fmode", fm);

		PetState ps = new PetState(sp, p.getUUID(), p.getYRot(), false);
		String pal = paletteFor(lv, w.blockPosition(), pr, sp);
		spawnRig(lv, w, ps, pal, 0);
		PETS.put(w.getUUID(), ps);
		Bonds.noteMet(srv, Bonds.of(p.getUUID(), sp.key));
		EntranceVfx.playArrive(lv, sp.key, at);
		return true;
	}

	private static boolean hasRoom(ServerPlayer p, Spec sp) {
		MinecraftServer s = p.level().getServer();
		if (ChaosGem.score(s, p, "bm.pid") < 1) ChaosGem.runAs(s, p, "function bm:p21/pid");
		boolean vault = KeepUp.inGutter(p) && p.entityTags().contains("bm.gvp");
		ChaosGem.runAs(s, p, "scoreboard players operation #me bm.pid = @s bm.pid");
		ChaosGem.runAs(s, p, vault ? "function bm:p98/count" : "function bm:p58/count");
		int n = ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#fc"), "bm.rng");
		int lim = vault ? Math.max(1, ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#lim"), "bm.rng")) : 3;
		if (n < lim) return true;
		p.sendOverlayMessage(txt(vault ? "Your crew is full." : "You already have 3 followers with you. Send one home first.", 0xFF9A5A, false));
		if (!vault) ChaosGem.runAs(s, p, "function " + sp.askFn);
		return false;
	}

	public static void grantTo(ServerPlayer p, Spec sp, boolean summonNow) {
		Profile pr = of(p, sp.key);
		pr.owned = true; touch();
		Bonds.noteMet(p.level().getServer(), Bonds.of(p.getUUID(), sp.key));
		if (!hasItemOrPacked(p, sp)) {
			ItemStack it = createItem(sp);
			if (!p.getInventory().add(it)) Life.give(p, it);
		}
		p.sendSystemMessage(txt("\u2726 RECRUITED: " + sp.name + " (" + sp.title + ")!", sp.color, true));
		if (summonNow && !isOut(p, sp.key)) summonPet(p, sp);
	}

	// ================================================================ RIG & VISUALS
	private static String paletteFor(ServerLevel lv, BlockPos pos, Profile pr, Spec sp) {
		if (pr.shinyOwned && pr.shinyOn) return "sh";
		if (sp != KITSY) return "std";
		int season = pr.seasonLock > 0 ? pr.seasonLock : detectSeason(lv, pos);
		return switch (season) { case 1 -> "spr"; case 2 -> "sum"; case 4 -> "win"; default -> "aut"; };
	}

	private static int detectSeason(ServerLevel lv, BlockPos pos) {
		String dim = lv.dimension().identifier().getPath();
		if (dim.contains("nether")) return 2;
		if (dim.contains("end")) return 4;
		String bio = lv.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		if (bio.contains("snow") || bio.contains("ice") || bio.contains("frozen") || bio.contains("peaks")) return 4;
		if (bio.contains("desert") || bio.contains("badlands") || bio.contains("savanna") || bio.contains("jungle")) return 2;
		if (bio.contains("cherry") || bio.contains("flower") || bio.contains("meadow") || bio.contains("plains")) return 1;
		return 3; // Autumn default (forests, taiga, swamp, dappled)
	}

	private static ItemStack partStack(Spec sp, int roleIdx, String pal, int state) {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", sp.prefix + "_" + sp.roles[roleIdx - 1] + "_" + pal));
		CompoundTag cd = new CompoundTag();
		cd.putInt("mpk", sp.idx + 1);
		cd.putInt("mpr", roleIdx);
		cd.putInt("st", state);
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return st;
	}

	private static void spawnRig(ServerLevel lv, Wolf w, PetState ps, String pal, int state) {
		for (int i = 0; i < ps.spec.roles.length; i++) {
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT);
			if (d == null) continue;
			d.setPos(w.getX(), w.getY(), w.getZ());
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setPosRotInterpolationDuration(2);
			d.setItemStack(partStack(ps.spec, i + 1, pal, state));
			d.addTag("bm.mp_part");
			applyOffset(d, ps.spec, i, ps.yaw);
			lv.addFreshEntity(d);
			ps.parts.put(ps.spec.roles[i], d.getUUID());
		}
		Interaction ia = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.EVENT);
		if (ia != null) {
			ia.setPos(w.getX(), w.getY(), w.getZ());
			ia.addTag(ps.spec.hitTag);
			lv.addFreshEntity(ia);
			ps.hitId = ia.getUUID();
		}
		ps.lastPal = pal;
		ps.lastState = state;
	}

	private static void applyOffset(Display.ItemDisplay d, Spec sp, int idx, float yaw) {
		double[] o = sp.offsets[idx];
		float sc = sp.scale;
		Vector3f tr = new Vector3f((float) (o[0] * sc), (float) (o[1] * sc), (float) (o[2] * sc));
		((DisplayAccess) d).bm$setTransformation(new Transformation(tr, new Quaternionf(), new Vector3f(sc, sc, sc), new Quaternionf()));
		d.setYRot(yaw);
	}

	private static void removeParts(ServerLevel lv, Map<String, UUID> parts, UUID hitId) {
		for (UUID id : parts.values()) { Entity e = lv.getEntity(id); if (e != null && !e.isRemoved()) e.discard(); }
		if (hitId != null) { Entity h = lv.getEntity(hitId); if (h != null && !h.isRemoved()) h.discard(); }
	}

	/** Called from Glue.beforeSend so displays smoothly glide with their Wolf host every tick! */
	public static void place(ServerLevel lv) {
		for (var en : PETS.entrySet()) {
			PetState ps = en.getValue();
			Entity host = lv.getEntity(en.getKey());
			if (!(host instanceof Wolf w) || w.isRemoved()) continue;
			float yaw = ps.roomHome ? ps.yaw : w.yBodyRot;
			ps.yaw = yaw;
			for (int i = 0; i < ps.spec.roles.length; i++) {
				Entity pe = lv.getEntity(ps.parts.get(ps.spec.roles[i]));
				if (pe instanceof Display.ItemDisplay d && !d.isRemoved()) {
					d.setPos(w.getX(), w.getY(), w.getZ());
					d.setYRot(yaw);
				}
			}
			if (ps.hitId != null && lv.getEntity(ps.hitId) instanceof Interaction ia && !ia.isRemoved()) {
				ia.setPos(w.getX(), w.getY(), w.getZ());
			}
		}
	}

	// ================================================================ TICK LOOP
	private static void tick(MinecraftServer s) {
		globalTick++;
		if (globalTick % 600 == 0) save();

		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			// Full House deferred calls
			for (Spec sp : ALL) {
				if (p.entityTags().contains(sp.callTag)) {
					p.removeTag(sp.callTag);
					if (!isOut(p, sp.key) && owns(p, sp.key)) summonPet(p, sp);
				}
			}
			// Multi-step Mythical & Legendary wild encounter triggers!
			if (globalTick % 120 == 37 && !p.isSpectator() && p.isAlive()) {
				checkWildTriggers(p);
			}
		}

		// Tick active wild trials
		for (var it = WILD.entrySet().iterator(); it.hasNext(); ) {
			WildTrial wt = it.next().getValue();
			wt.tick++;
			ServerPlayer p = s.getPlayerList().getPlayer(wt.player);
			if (p == null || !p.isAlive() || p.level() != wt.lv || p.position().distanceTo(wt.anchor) > 84 || wt.tick > 4800) {
				cleanupWild(wt); it.remove(); continue;
			}
			wt.yaw += 1.6f;
			for (int i = 0; i < wt.spec.roles.length; i++) {
				Entity pe = wt.lv.getEntity(wt.parts.get(wt.spec.roles[i]));
				if (pe instanceof Display.ItemDisplay d) d.setYRot(wt.yaw);
			}
			if (wt.tick % 10 == 0) {
				wt.lv.sendParticles(new DustParticleOptions(wt.spec.color, 1.3f), wt.anchor.x, wt.anchor.y + 0.9, wt.anchor.z, 5, 0.9, 0.5, 0.9, 0.02);
			}
		}

		// Tick active pets
		for (var en : List.copyOf(PETS.entrySet())) {
			UUID wid = en.getKey();
			PetState ps = en.getValue();
			Wolf w = null; ServerLevel sl = null;
			for (ServerLevel lv : s.getAllLevels()) {
				if (lv.getEntity(wid) instanceof Wolf found) { w = found; sl = lv; break; }
			}
			if (w == null || w.isRemoved() || !w.isAlive()) {
				PETS.remove(wid);
				if (sl != null) removeParts(sl, ps.parts, ps.hitId);
				else for (ServerLevel lv : s.getAllLevels()) removeParts(lv, ps.parts, ps.hitId);
				if (!ps.roomHome) {
					ServerPlayer left = s.getPlayerList().getPlayer(ps.owner);
					if (left != null && left.isAlive() && !KeepUp.isRealDeath(w)) {
						KeepUp.fellBehind(left, ps.spec.key, ps.spec.name, ps.spec.color);
					}
				}
				continue;
			}
			tickPet(s, sl, w, ps);
		}
	}

	private static void tickPet(MinecraftServer s, ServerLevel sl, Wolf w, PetState ps) {
		ps.tick++;
		if (ps.roomHome) {
			if (ps.tick % 40 == 0) {
				ps.yaw += 6f;
				if (!w.hasEffect(MobEffects.INVISIBILITY)) w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
			}
			return;
		}
		ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);
		if (owner == null || owner.isRemoved() || !owner.isAlive()) {
			removeParts(sl, ps.parts, ps.hitId); Crew.release(w); w.discard(); PETS.remove(w.getUUID());
			return;
		}
		if (ps.tick % 40 == 0) {
			if (!w.hasEffect(MobEffects.INVISIBILITY)) w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
			if (w.getHealth() < w.getMaxHealth()) w.heal(2.0f);
		}

		// Claude-exact Keep Up!
		if (!w.isOrderedToSit() && !w.isPassenger()) {
			if (w.level() != owner.level()) {
				dismissFor(owner, ps.spec.key);
				if (KeepUp.onSafeGround(owner)) summonPet(owner, ps.spec);
				else KeepUp.fellBehind(owner, ps.spec.key, ps.spec.name, ps.spec.color);
				return;
			}
			double d2 = w.distanceToSqr(owner);
			if (d2 > 96 * 96) {
				removeParts(sl, ps.parts, ps.hitId); Crew.release(w); w.discard(); PETS.remove(w.getUUID());
				KeepUp.fellBehind(owner, ps.spec.key, ps.spec.name, ps.spec.color);
				return;
			}
			if (d2 > 34 * 34 && KeepUp.enabled(owner) && KeepUp.onSafeGround(owner)) {
				Vec3 to = owner.position().add(1.6, 0.15, 1.6);
				w.getNavigation().stop();
				w.teleportTo(to.x, to.y, to.z);
			}
		}

		if (ps.tick % 1200 == 0) {
			Bonds.Memo m = Bonds.of(owner.getUUID(), ps.spec.key);
			m.minutesTogether++;
			Bonds.gain(owner.getUUID(), ps.spec.key, 6);
			Bonds.touch();
		}

		if (ps.cd1 > 0) ps.cd1--;
		if (ps.cd2 > 0) ps.cd2--;
		if (ps.ultCd > 0) ps.ultCd--;
		if (ps.atkAnim > 0) ps.atkAnim--;
		if (ps.happyAnim > 0) ps.happyAnim--;

		// Bloop tentacle tangle active hold!
		if (ps.tangleTicks > 0) {
			ps.tangleTicks--;
			Entity te = ps.tangledId != null ? sl.getEntity(ps.tangledId) : null;
			if (te instanceof LivingEntity le && le.isAlive() && !HeroArts.isBoss(le)) {
				le.setDeltaMovement(0, -0.05, 0);
				if (ps.tangleTicks % 8 == 0) {
					sl.sendParticles(new DustParticleOptions(0x38D8E8, 1.4f), le.getX(), le.getY() + 0.8, le.getZ(), 10, 0.45, 0.5, 0.45, 0.02);
					HeroArts.dealFairDamage(sl, owner, le, 6.0f, 6.0f);
				}
			} else ps.tangleTicks = 0;
		}

		// Combat (respects Aggressive / Neutral / Passive!)
		int fmode = HeroArts.battleMode(s, owner, w);
		List<LivingEntity> foes = (fmode == 2 || w.isOrderedToSit()) ? List.of() : HeroArts.eligibleFoes(owner, w, sl, w.position(), 20.0);
		if (!foes.isEmpty() && !w.isOrderedToSit()) {
			LivingEntity tgt = HeroArts.pickBestTarget(foes, w);
			if (tgt != null) {
				w.setTarget(tgt);
				runCombat(sl, owner, w, tgt, foes, ps);
			}
		}

		// Ambient particles & occasional chatter
		Profile pr = of(owner, ps.spec.key);
		if (pr.particles && ps.tick % 14 == 0) {
			if (ps.spec == BRASS) sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, w.getX(), w.getY() + 1.85, w.getZ(), 1, 0.25, 0.1, 0.25, 0.02);
			else if (ps.spec == BLOOP) sl.sendParticles(ParticleTypes.BUBBLE_POP, w.getX(), w.getY() + 0.9, w.getZ(), 2, 0.5, 0.3, 0.5, 0.02);
			else if (ps.spec == KITSY) sl.sendParticles(new DustParticleOptions(seasonColor(detectSeason(sl, w.blockPosition())), 1.1f), w.getX(), w.getY() + 0.9, w.getZ(), 2, 0.45, 0.3, 0.45, 0.01);
			else sl.sendParticles(new DustParticleOptions(0xFFD25A, 1.0f), w.getX(), w.getY() + 0.8, w.getZ(), 1, 0.4, 0.2, 0.4, 0.01);
		}
		if (!pr.quiet && --ps.chatterCd <= 0) {
			ps.chatterCd = 950 + ThreadLocalRandom.current().nextInt(600);
			if (foes.isEmpty() && w.distanceTo(owner) < 16 && Chatter.quiet(owner)) {
				String line = idleLine(owner, w, ps.spec);
				Speech.say(w, ps.spec.key, ps.spec.name, ps.spec.color, line, owner, Chatter.Kind.IDLE);
				if (ps.spec == BLOOP) playBloopSound(sl, w.blockPosition(), 0.7f);
			}
		}

		// Sync animation state & Kitsy's live seasonal palette!
		ps.walking = !w.isOrderedToSit() && w.getDeltaMovement().horizontalDistanceSqr() > 0.0022;
		int st = (w.isOrderedToSit() ? ST_SIT : 0)
			| (ps.walking ? ST_WALK : 0)
			| (ps.atkAnim > 0 ? ST_ATK : 0)
			| (ps.happyAnim > 0 ? ST_HAPPY : 0)
			| (ps.ultTick > 0 ? ST_ULT : 0);
		String pal = (ps.tick % 40 == 0 || ps.lastPal.isEmpty()) ? paletteFor(sl, w.blockPosition(), pr, ps.spec) : ps.lastPal;
		if (st != ps.lastState || !pal.equals(ps.lastPal)) {
			for (int i = 0; i < ps.spec.roles.length; i++) {
				Entity pe = sl.getEntity(ps.parts.get(ps.spec.roles[i]));
				if (pe instanceof Display.ItemDisplay d) d.setItemStack(partStack(ps.spec, i + 1, pal, st));
			}
			ps.lastState = st;
			ps.lastPal = pal;
		}
	}

	// ================================================================ BESPOKE TIER IV/V COMBAT KITS
	private static void runCombat(ServerLevel sl, ServerPlayer owner, Wolf w, LivingEntity tgt, List<LivingEntity> foes, PetState ps) {
		double dist = w.distanceTo(tgt);
		boolean boss = HeroArts.isBoss(tgt);

		if (ps.spec == WEEVIL) {
			// #85 Senor Weevil: Snoot-Lance Joust + Orchard Fruit Barrage + Pale Dryad Nectar Bloom!
			if (ps.ultCd <= 0 && foes.size() >= 2) {
				ps.ultCd = 380; ps.atkAnim = 24;
				sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.35f);
				sl.sendParticles(ParticleTypes.CHERRY_LEAVES, w.getX(), w.getY() + 1.0, w.getZ(), 42, 2.2, 0.9, 2.2, 0.08);
				for (LivingEntity f : foes) {
					if (f.distanceTo(w) > 8.0) continue;
					HeroArts.dealFairDamage(sl, owner, f, 20.0f, 13.5f);
					if (!HeroArts.isBoss(f)) f.setDeltaMovement(f.getDeltaMovement().add(0, 0.45, 0));
				}
				owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 140, 0, true, false, true));
				for (TamableAnimal ally : Crew.mine(owner, 16)) ally.heal(8.0f); // extra love for Pale Dryad!
			} else if (ps.cd1 <= 0 && dist <= 7.0) {
				ps.cd1 = 46; ps.atkAnim = 16;
				HeroArts.dealFairDamage(sl, owner, tgt, 14.5f, 11.5f);
				sl.sendParticles(new DustParticleOptions(0xFFD25A, 1.3f), tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 18, 0.5, 0.4, 0.5, 0.04);
				sl.playSound(null, tgt.blockPosition(), SoundEvents.TRIDENT_HIT, SoundSource.PLAYERS, 0.8f, 1.35f);
			}
		} else if (ps.spec == BLOOP) {
			// #86 The Bloop: Resonant "BLOOP!" Sonar Shockwave + Tentacle Tangle Restraint!
			if (ps.ultCd <= 0) {
				ps.ultCd = 380; ps.atkAnim = 26;
				playBloopSound(sl, w.blockPosition(), 1.15f);
				sl.sendParticles(ParticleTypes.SONIC_BOOM, w.getX(), w.getY() + 1.0, w.getZ(), 1, 0, 0, 0, 0);
				for (int i = 0; i < 28; i++) {
					double a = i * (Math.PI * 2.0 / 28.0);
					sl.sendParticles(new DustParticleOptions(0x38D8E8, 1.5f), w.getX() + Math.cos(a) * 4.5, w.getY() + 0.8, w.getZ() + Math.sin(a) * 4.5, 2, 0.1, 0.2, 0.1, 0.01);
				}
				for (LivingEntity f : foes) {
					if (f.distanceTo(w) > 8.5) continue;
					HeroArts.dealFairDamage(sl, owner, f, 23.0f, 15.0f);
					if (!HeroArts.isBoss(f)) {
						f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 3, false, true, true));
						Vec3 kb = f.position().subtract(w.position()).multiply(1, 0, 1);
						if (kb.lengthSqr() > 0.01) f.setDeltaMovement(kb.normalize().scale(0.85).add(0, 0.36, 0));
					}
				}
			} else if (ps.cd2 <= 0 && !boss && dist <= 9.0) {
				// Tentacle Tangle!
				ps.cd2 = 130; ps.atkAnim = 20;
				ps.tangledId = tgt.getUUID();
				ps.tangleTicks = 56; // ~2.8s tangled up!
				playBloopSound(sl, tgt.blockPosition(), 0.9f);
				tgt.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 4, false, true, true));
				sl.sendParticles(ParticleTypes.SQUID_INK, tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 24, 0.6, 0.5, 0.6, 0.08);
			} else if (ps.cd1 <= 0 && dist <= 8.5) {
				ps.cd1 = 44; ps.atkAnim = 14;
				playBloopSound(sl, w.blockPosition(), 0.8f);
				HeroArts.dealFairDamage(sl, owner, tgt, 14.0f, 11.5f);
				sl.sendParticles(ParticleTypes.BUBBLE_POP, tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 18, 0.5, 0.4, 0.5, 0.08);
			}
		} else if (ps.spec == KITSY) {
			// #87 Kitsie: Heir to Pearlman's Seasonal Earth Gem — bespoke 4-Season elemental choreography!
			int season = of(owner, KEY_KITSY).seasonLock > 0 ? of(owner, KEY_KITSY).seasonLock : detectSeason(sl, w.blockPosition());
			if (ps.ultCd <= 0) {
				ps.ultCd = 380; ps.atkAnim = 28;
				kitsieSeasonalUlt(sl, owner, w, foes, season);
			} else if (ps.cd1 <= 0 && dist <= 13.0) {
				ps.cd1 = 42; ps.atkAnim = 16;
				kitsieSeasonalStrike(sl, owner, w, tgt, season, boss);
			}
		} else if (ps.spec == BRASS) {
			// #88 Aurelius-IX: Steam-Piston Haymaker + Gear-Saw Boomerang + Overpressure Steam Aegis!
			if (ps.ultCd <= 0) {
				ps.ultCd = 380; ps.atkAnim = 24;
				sl.playSound(null, w.blockPosition(), SoundEvents.PISTON_EXTEND, SoundSource.PLAYERS, 1.0f, 0.75f);
				sl.playSound(null, w.blockPosition(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.65f, 1.1f);
				sl.sendParticles(ParticleTypes.CLOUD, w.getX(), w.getY() + 1.2, w.getZ(), 48, 2.2, 0.8, 2.2, 0.12);
				sl.sendParticles(new DustParticleOptions(0xF5C444, 1.4f), w.getX(), w.getY() + 1.1, w.getZ(), 32, 2.0, 0.8, 2.0, 0.04);
				for (LivingEntity f : foes) {
					if (f.distanceTo(w) > 8.0) continue;
					HeroArts.dealFairDamage(sl, owner, f, 22.0f, 14.5f);
					if (!HeroArts.isBoss(f)) {
						Vec3 kb = f.position().subtract(w.position()).multiply(1, 0, 1);
						if (kb.lengthSqr() > 0.01) f.setDeltaMovement(kb.normalize().scale(0.8).add(0, 0.35, 0));
					}
				}
				owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, true));
			} else if (ps.cd1 <= 0 && dist <= 9.0) {
				ps.cd1 = 44; ps.atkAnim = 16;
				HeroArts.dealFairDamage(sl, owner, tgt, 15.5f, 12.0f);
				sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, tgt.getX(), tgt.getY() + 1.0, tgt.getZ(), 14, 0.4, 0.4, 0.4, 0.06);
				sl.playSound(null, tgt.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 0.85f, 1.1f);
			}
		}
	}

	/** Spawns a short-lived glowing ItemDisplay prop for Kitsie's seasonal choreography (always auto-discarded!). */
	private static Display.ItemDisplay spawnVfxProp(ServerLevel lv, Vec3 pos, Item item, float scale) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT);
		if (d == null) return null;
		d.setPos(pos.x, pos.y, pos.z);
		d.setItemStack(new ItemStack(item));
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.addTag("bm.hput");
		DisplayAccess acc = (DisplayAccess) d;
		acc.bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
		acc.bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
		acc.bm$setGlide(2);
		acc.bm$setInterpolation(2);
		lv.addFreshEntity(d);
		return d;
	}

	/** 8.3i: Kitsie's Seasonal Earth Gem Basic Strikes (Spring blossoms & vibrant grass, Summer water wave & sun, Autumn leaves & jack o' lanterns, Winter ice shards & blue moon snowflakes). */
	private static void kitsieSeasonalStrike(ServerLevel sl, ServerPlayer owner, Wolf w, LivingEntity tgt, int season, boolean boss) {
		Vec3 from = w.position().add(0, 1.15, 0);
		Vec3 to = tgt.position().add(0, tgt.getBbHeight() * 0.55, 0);
		switch (season) {
			case 1 -> { // Spring: Cherry blossoms + vibrant slashing blades of grass!
				sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.45f);
				Display.ItemDisplay blade = spawnVfxProp(sl, from, Items.TALL_GRASS, 0.85f);
				for (int k = 1; k <= 8; k++) {
					int q = k;
					Duo.later(k, () -> {
						Vec3 p = from.lerp(to, q / 8.0);
						if (blade != null && !blade.isRemoved()) {
							blade.setPos(p.x, p.y, p.z);
							((DisplayAccess) blade).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(q * 0.8f).rotateZ(0.55f), new Vector3f(0.95f, 0.95f, 0.95f), new Quaternionf()));
							((DisplayAccess) blade).bm$setInterpolation(1);
						}
						sl.sendParticles(ParticleTypes.CHERRY_LEAVES, p.x, p.y, p.z, 3, 0.25, 0.2, 0.25, 0.02);
						sl.sendParticles(new DustParticleOptions(0x4EE85E, 1.25f), p.x, p.y, p.z, 3, 0.18, 0.18, 0.18, 0);
					});
				}
				Duo.later(8, () -> {
					if (blade != null && !blade.isRemoved()) blade.discard();
					if (tgt.isAlive()) HeroArts.dealFairDamage(sl, owner, tgt, 15.0f, 12.0f);
					sl.sendParticles(ParticleTypes.CHERRY_LEAVES, to.x, to.y, to.z, 18, 0.6, 0.5, 0.6, 0.06);
					sl.sendParticles(new DustParticleOptions(0x3CD84A, 1.4f), to.x, to.y, to.z, 14, 0.45, 0.4, 0.45, 0);
				});
			}
			case 2 -> { // Summer: Crashing water wave + burning solar ember!
				sl.playSound(null, w.blockPosition(), SoundEvents.DOLPHIN_SPLASH, SoundSource.PLAYERS, 0.8f, 1.15f);
				sl.playSound(null, w.blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.55f, 1.35f);
				Display.ItemDisplay sun = spawnVfxProp(sl, from, Items.GLOWSTONE, 0.55f);
				for (int k = 1; k <= 8; k++) {
					int q = k;
					Duo.later(k, () -> {
						Vec3 p = from.lerp(to, q / 8.0);
						if (sun != null && !sun.isRemoved()) {
							sun.setPos(p.x, p.y + 0.2, p.z);
							((DisplayAccess) sun).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(q * 0.5f), new Vector3f(0.55f, 0.55f, 0.55f), new Quaternionf()));
							((DisplayAccess) sun).bm$setInterpolation(1);
						}
						sl.sendParticles(ParticleTypes.SPLASH, p.x, p.y - 0.15, p.z, 5, 0.28, 0.15, 0.28, 0.06);
						sl.sendParticles(ParticleTypes.FLAME, p.x, p.y + 0.15, p.z, 2, 0.12, 0.12, 0.12, 0.02);
						sl.sendParticles(new DustParticleOptions(0x2EA8FF, 1.3f), p.x, p.y - 0.1, p.z, 2, 0.2, 0.1, 0.2, 0);
					});
				}
				Duo.later(8, () -> {
					if (sun != null && !sun.isRemoved()) sun.discard();
					if (tgt.isAlive()) {
						HeroArts.dealFairDamage(sl, owner, tgt, 15.5f, 12.0f);
						tgt.igniteForSeconds(3);
					}
					sl.sendParticles(ParticleTypes.SPLASH, to.x, to.y, to.z, 22, 0.65, 0.4, 0.65, 0.12);
					sl.sendParticles(new DustParticleOptions(0xFF9C28, 1.5f), to.x, to.y + 0.3, to.z, 14, 0.45, 0.4, 0.45, 0);
				});
			}
			case 3 -> { // Autumn: Swirling autumn leaves + ghastly Jack o' Lantern!
				sl.playSound(null, w.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 0.9f, 1.25f);
				Display.ItemDisplay jack = spawnVfxProp(sl, from, Items.JACK_O_LANTERN, 0.68f);
				for (int k = 1; k <= 9; k++) {
					int q = k;
					Duo.later(k, () -> {
						Vec3 p = from.lerp(to, q / 9.0).add(0, Math.sin(q / 9.0 * Math.PI) * 0.75, 0);
						if (jack != null && !jack.isRemoved()) {
							jack.setPos(p.x, p.y, p.z);
							((DisplayAccess) jack).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(q * 0.65f), new Vector3f(0.68f, 0.68f, 0.68f), new Quaternionf()));
							((DisplayAccess) jack).bm$setInterpolation(1);
						}
						sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, p.x, p.y, p.z, 2, 0.18, 0.15, 0.18, 0.02);
						sl.sendParticles(new DustParticleOptions(q % 2 == 0 ? 0xE86A1A : 0xB82818, 1.35f), p.x, p.y, p.z, 3, 0.25, 0.2, 0.25, 0);
					});
				}
				Duo.later(9, () -> {
					if (jack != null && !jack.isRemoved()) jack.discard();
					if (tgt.isAlive()) {
						HeroArts.dealFairDamage(sl, owner, tgt, 15.5f, 12.0f);
						if (!boss) tgt.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 60, 0));
					}
					sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, to.x, to.y, to.z, 14, 0.5, 0.4, 0.5, 0.05);
					sl.sendParticles(new DustParticleOptions(0xF48A24, 1.5f), to.x, to.y, to.z, 16, 0.6, 0.5, 0.6, 0);
				});
			}
			default -> { // Winter: Spinning Ice Shard + swirling Snowflakes & Blue Moon gleam!
				sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.65f);
				Display.ItemDisplay shard = spawnVfxProp(sl, from, Items.PRISMARINE_SHARD, 0.85f);
				for (int k = 1; k <= 8; k++) {
					int q = k;
					Duo.later(k, () -> {
						Vec3 p = from.lerp(to, q / 8.0);
						if (shard != null && !shard.isRemoved()) {
							shard.setPos(p.x, p.y, p.z);
							((DisplayAccess) shard).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateX(q * 0.8f).rotateY(q * 0.6f), new Vector3f(0.85f, 0.85f, 0.85f), new Quaternionf()));
							((DisplayAccess) shard).bm$setInterpolation(1);
						}
						sl.sendParticles(ParticleTypes.SNOWFLAKE, p.x, p.y, p.z, 4, 0.22, 0.2, 0.22, 0.03);
						sl.sendParticles(new DustParticleOptions(0x6EEBFF, 1.3f), p.x, p.y, p.z, 2, 0.14, 0.14, 0.14, 0);
					});
				}
				Duo.later(8, () -> {
					if (shard != null && !shard.isRemoved()) shard.discard();
					if (tgt.isAlive()) {
						HeroArts.dealFairDamage(sl, owner, tgt, 15.0f, 12.0f);
						if (!boss) tgt.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 55, 1));
					}
					sl.sendParticles(ParticleTypes.SNOWFLAKE, to.x, to.y, to.z, 22, 0.55, 0.5, 0.55, 0.06);
					sl.sendParticles(new DustParticleOptions(0x74F2FF, 1.5f), to.x, to.y, to.z, 12, 0.4, 0.4, 0.4, 0);
				});
			}
		}
	}

	/** 8.3i: Kitsie's Seasonal Earth Gem Choreographed Ultimates! */
	private static void kitsieSeasonalUlt(ServerLevel sl, ServerPlayer owner, Wolf w, List<LivingEntity> foes, int season) {
		Vec3 c = w.position();
		sl.playSound(null, w.blockPosition(), SoundEvents.FOX_TELEPORT, SoundSource.PLAYERS, 0.95f, 1.15f);
		sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.3f);
		switch (season) {
			case 1 -> { // SPRING: Cherry Blossoms + Vibrant Blades of Grass Cyclone + Party Heal!
				List<Display.ItemDisplay> blades = new ArrayList<>();
				for (int i = 0; i < 6; i++) {
					double a = i * (Math.PI / 3.0);
					Display.ItemDisplay b = spawnVfxProp(sl, c.add(Math.cos(a) * 1.8, 0.7, Math.sin(a) * 1.8), i % 2 == 0 ? Items.TALL_GRASS : Items.CHERRY_SAPLING, 1.1f);
					if (b != null) blades.add(b);
				}
				for (int t = 1; t <= 22; t++) {
					int q = t;
					Duo.later(t, () -> {
						double r = 1.6 + q * 0.24;
						for (int i = 0; i < blades.size(); i++) {
							Display.ItemDisplay b = blades.get(i);
							if (b.isRemoved()) continue;
							double a = q * 0.36 + i * (Math.PI / 3.0);
							b.setPos(c.x + Math.cos(a) * r, c.y + 0.55 + Math.sin(q * 0.3 + i) * 0.35, c.z + Math.sin(a) * r);
							((DisplayAccess) b).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) -a).rotateZ(0.45f), new Vector3f(1.1f, 1.1f, 1.1f), new Quaternionf()));
							((DisplayAccess) b).bm$setInterpolation(1);
						}
						if (q % 2 == 0) {
							sl.sendParticles(ParticleTypes.CHERRY_LEAVES, c.x, c.y + 1.4, c.z, 14, r * 0.65, 0.7, r * 0.65, 0.05);
							sl.sendParticles(new DustParticleOptions(0x4EE85E, 1.45f), c.x, c.y + 0.6, c.z, 10, r * 0.55, 0.35, r * 0.55, 0);
						}
					});
				}
				Duo.later(16, () -> {
					owner.heal(6.5f);
					owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, true, false, true));
					for (TamableAnimal ally : Crew.mine(owner, 16)) ally.heal(8.5f);
					for (LivingEntity f : foes) {
						if (!f.isAlive() || f.distanceTo(w) > 9.0) continue;
						HeroArts.dealFairDamage(sl, owner, f, 23.0f, 15.0f);
						sl.sendParticles(ParticleTypes.CHERRY_LEAVES, f.getX(), f.getY() + 1.0, f.getZ(), 18, 0.5, 0.5, 0.5, 0.06);
					}
				});
				Duo.later(23, () -> { for (var b : blades) if (!b.isRemoved()) b.discard(); });
			}
			case 2 -> { // SUMMER: Radiant Burning Sun overhead + Crashing Waves of Water!
				Display.ItemDisplay sun = spawnVfxProp(sl, c.add(0, 3.2, 0), Items.GLOWSTONE, 1.45f);
				sl.playSound(null, w.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.95f, 0.85f);
				for (int t = 1; t <= 24; t++) {
					int q = t;
					Duo.later(t, () -> {
						if (sun != null && !sun.isRemoved()) {
							float sc = q < 18 ? 0.6f + q * 0.07f : Math.max(0.1f, 1.85f - (q - 18) * 0.28f);
							((DisplayAccess) sun).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(q * 0.24f).rotateX(q * 0.14f), new Vector3f(sc, sc, sc), new Quaternionf()));
							((DisplayAccess) sun).bm$setInterpolation(1);
						}
						// Expanding crashing water waves!
						double r = 1.0 + q * 0.32;
						for (int i = 0; i < 12; i++) {
							double a = i * (Math.PI / 6.0) + q * 0.12;
							double px = c.x + Math.cos(a) * r, pz = c.z + Math.sin(a) * r;
							sl.sendParticles(ParticleTypes.SPLASH, px, c.y + 0.55 + Math.sin(q * 0.45) * 0.35, pz, 2, 0.15, 0.18, 0.15, 0.08);
							if (i % 2 == 0) sl.sendParticles(new DustParticleOptions(0x28B6FF, 1.55f), px, c.y + 0.35, pz, 1, 0.08, 0.08, 0.08, 0);
						}
						sl.sendParticles(ParticleTypes.FLAME, c.x, c.y + 3.2, c.z, 6, 0.55, 0.55, 0.55, 0.04);
					});
				}
				Duo.later(15, () -> {
					sl.playSound(null, w.blockPosition(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 0.9f, 0.95f);
					for (LivingEntity f : foes) {
						if (!f.isAlive() || f.distanceTo(w) > 9.0) continue;
						HeroArts.dealFairDamage(sl, owner, f, 24.0f, 15.5f);
						f.igniteForSeconds(5);
						if (!HeroArts.isBoss(f)) {
							Vec3 kb = f.position().subtract(c).multiply(1, 0, 1);
							if (kb.lengthSqr() > 0.01) f.setDeltaMovement(kb.normalize().scale(0.8).add(0, 0.35, 0));
						}
					}
				});
				Duo.later(25, () -> { if (sun != null && !sun.isRemoved()) sun.discard(); });
			}
			case 3 -> { // AUTUMN: Swirling Autumn Leaves + Ghastly Floating Jack o' Lanterns!
				sl.playSound(null, w.blockPosition(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0f, 0.85f);
				List<Display.ItemDisplay> jacks = new ArrayList<>();
				for (int i = 0; i < 4; i++) {
					double a = i * (Math.PI * 0.5);
					Display.ItemDisplay j = spawnVfxProp(sl, c.add(Math.cos(a) * 2.2, 1.6, Math.sin(a) * 2.2), Items.JACK_O_LANTERN, 0.92f);
					if (j != null) jacks.add(j);
				}
				for (int t = 1; t <= 24; t++) {
					int q = t;
					Duo.later(t, () -> {
						double r = q < 14 ? 2.2 + q * 0.14 : 4.2 + (q - 14) * 0.38;
						for (int i = 0; i < jacks.size(); i++) {
							Display.ItemDisplay j = jacks.get(i);
							if (j.isRemoved()) continue;
							double a = q * 0.32 + i * (Math.PI * 0.5);
							double px = c.x + Math.cos(a) * r, py = c.y + 1.45 + Math.sin(q * 0.4 + i) * 0.55, pz = c.z + Math.sin(a) * r;
							j.setPos(px, py, pz);
							((DisplayAccess) j).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) (-a + Math.PI)), new Vector3f(0.92f, 0.92f, 0.92f), new Quaternionf()));
							((DisplayAccess) j).bm$setInterpolation(1);
							sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py, pz, 2, 0.16, 0.16, 0.16, 0.02);
						}
						if (q % 2 == 0) {
							sl.sendParticles(new DustParticleOptions(0xF07820, 1.55f), c.x, c.y + 1.2, c.z, 12, r * 0.65, 0.7, r * 0.65, 0);
							sl.sendParticles(new DustParticleOptions(0xB82818, 1.45f), c.x, c.y + 1.0, c.z, 10, r * 0.65, 0.6, r * 0.65, 0);
						}
					});
				}
				Duo.later(16, () -> {
					for (LivingEntity f : foes) {
						if (!f.isAlive() || f.distanceTo(w) > 9.0) continue;
						HeroArts.dealFairDamage(sl, owner, f, 23.5f, 15.0f);
						if (!HeroArts.isBoss(f)) f.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
						sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, f.getX(), f.getY() + 1.0, f.getZ(), 16, 0.5, 0.5, 0.5, 0.05);
					}
				});
				Duo.later(25, () -> { for (var j : jacks) if (!j.isRemoved()) j.discard(); });
			}
			default -> { // WINTER: Glowing Blue Moon overhead + Raining Ice Shards & Snowflakes!
				Display.ItemDisplay moon = spawnVfxProp(sl, c.add(0, 3.6, 0), Items.BLUE_ICE, 1.55f);
				List<Display.ItemDisplay> shards = new ArrayList<>();
				for (int i = 0; i < 6; i++) {
					double a = i * (Math.PI / 3.0);
					Display.ItemDisplay sh = spawnVfxProp(sl, c.add(Math.cos(a) * 2.5, 2.8, Math.sin(a) * 2.5), Items.PRISMARINE_SHARD, 1.0f);
					if (sh != null) shards.add(sh);
				}
				sl.playSound(null, w.blockPosition(), SoundEvents.BEACON_AMBIENT, SoundSource.PLAYERS, 0.9f, 1.6f);
				for (int t = 1; t <= 24; t++) {
					int q = t;
					Duo.later(t, () -> {
						if (moon != null && !moon.isRemoved()) {
							float sc = q < 18 ? 0.7f + q * 0.07f : Math.max(0.1f, 1.95f - (q - 18) * 0.3f);
							((DisplayAccess) moon).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY(q * 0.16f), new Vector3f(sc, sc, sc), new Quaternionf()));
							((DisplayAccess) moon).bm$setInterpolation(1);
						}
						for (int i = 0; i < shards.size(); i++) {
							Display.ItemDisplay sh = shards.get(i);
							if (sh.isRemoved()) continue;
							double a = i * (Math.PI / 3.0) + q * 0.18;
							double r = 2.0 + q * 0.24;
							double y = q < 10 ? 2.8 : Math.max(0.35, 2.8 - (q - 10) * 0.22);
							sh.setPos(c.x + Math.cos(a) * r, c.y + y, c.z + Math.sin(a) * r);
							((DisplayAccess) sh).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf().rotateY((float) -a).rotateX(0.95f), new Vector3f(1.0f, 1.0f, 1.0f), new Quaternionf()));
							((DisplayAccess) sh).bm$setInterpolation(1);
						}
						sl.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 2.5, c.z, 14, 3.6, 1.4, 3.6, 0.04);
						sl.sendParticles(new DustParticleOptions(0x64E8FF, 1.45f), c.x, c.y + 3.4, c.z, 6, 0.8, 0.6, 0.8, 0);
					});
				}
				Duo.later(16, () -> {
					sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.45f);
					for (LivingEntity f : foes) {
						if (!f.isAlive() || f.distanceTo(w) > 9.0) continue;
						HeroArts.dealFairDamage(sl, owner, f, 23.5f, 15.0f);
						if (!HeroArts.isBoss(f)) f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 110, 2));
						sl.sendParticles(ParticleTypes.SNOWFLAKE, f.getX(), f.getY() + 1.0, f.getZ(), 20, 0.6, 0.5, 0.6, 0.06);
					}
				});
				Duo.later(25, () -> {
					if (moon != null && !moon.isRemoved()) moon.discard();
					for (var sh : shards) if (!sh.isRemoved()) sh.discard();
				});
			}
		}
	}

	private static void playBloopSound(ServerLevel lv, BlockPos at, float vol) {
		lv.playSound(null, at, SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, vol, 0.52f);
		Duo.later(3, () -> lv.playSound(null, at, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.PLAYERS, vol * 0.7f, 0.56f));
		Duo.later(6, () -> lv.playSound(null, at, SoundEvents.BUBBLE_COLUMN_UPWARDS_AMBIENT, SoundSource.PLAYERS, vol * 0.85f, 0.72f));
	}

	private static int seasonColor(int s) {
		return switch (s) { case 1 -> 0xFFB6D4; case 2 -> 0xFF8C32; case 4 -> 0x8CF6FF; default -> 0xF4A63A; };
	}

	private static String idleLine(ServerPlayer p, Wolf w, Spec sp) {
		if (sp == WEEVIL) {
			boolean nearDryad = Crew.mine(p, 18).stream().anyMatch(f -> f.entityTags().contains("bm.pdpet") || f.getName().getString().toLowerCase(Locale.ROOT).contains("dryad"));
			if (nearDryad) return "Ah, la Pale Dryad! Your grove smells like the finest golden apples, mi amiga! *tips sombrero*";
			String[] q = { "*tap-tap-tap!* Behold the boots! Behold the snoot!", "Do you happen to have a sweet berry? Or an apple? Or perhaps... TWO apples?", "A gentleman always polishes his boots before entering a dungeon!" };
			return q[ThreadLocalRandom.current().nextInt(q.length)];
		} else if (sp == BLOOP) {
			String[] q = { "*BLOOOOOP!!* (the nearby puddles ripple in harmony)", "*bloop-bloop!* Ready to tangle up whoever looks at us funny!", "(tentacles happily drumming a deep-sea rhythm on the ground)" };
			return q[ThreadLocalRandom.current().nextInt(q.length)];
		} else if (sp == KITSY) {
			boolean nearPearl = Crew.mine(p, 18).stream().anyMatch(f -> f.getName().getString().toLowerCase(Locale.ROOT).contains("pearl"));
			if (nearPearl) return "The Seasonal Earth Gem still remembers Pearlman fondly... I promise I'll carry its light gently, Pearl.";
			String[] q = {
				"Pearlman entrusted the Seasonal Earth Gem to me before he passed — feel how all four seasons answer it?",
				"Blossoms in spring, waves and sun in summer, lanterns in autumn, blue moon snow in winter~",
				"(her four tails sway in rhythm with the Seasonal Earth Gem's warm chime)"
			};
			return q[ThreadLocalRandom.current().nextInt(q.length)];
		} else {
			boolean nearVivi = Crew.mine(p, 18).stream().anyMatch(f -> f.entityTags().contains("bm.vvpet"));
			if (nearVivi) return "Miss Vault! Boiler pressure nominal and gold plating gleaming at 104% efficiency!";
			String[] q = { "*PSSHHT!* Steam pressure optimal. Ready to clockwork-flatten any hostiles, Captain.", "Vivienne insisted on solid brass rivets — not a speck of cheap iron on this frame!", "(his back cogwheels whirr with a proud golden chime)" };
			return q[ThreadLocalRandom.current().nextInt(q.length)];
		}
	}

	// ================================================================ HARD KAIJU-CALIBER MULTI-STEP TRIALS
	private static void checkWildTriggers(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel lv) || !lv.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) return;
		String bio = lv.getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		long now = lv.getGameTime();
		long tod = lv.getDefaultClockTime() % 24000L;

		// 1. #87 Kitsy — 4-Biome Shrine Pilgrimage tracker (persisted!)
		if (!owns(p, KEY_KITSY) && !WILD.containsKey(p.getUUID() + ":" + KEY_KITSY)) {
			ItemStack mh = p.getMainHandItem();
			if (mh.is(Items.SWEET_BERRIES) || mh.is(Items.AMETHYST_SHARD) || mh.is(Items.LANTERN)) {
				int sBit = 1 << (detectSeason(lv, p.blockPosition()) - 1);
				Profile kpr = of(p, KEY_KITSY);
				if ((kpr.kitsySeasonsMask & sBit) == 0) {
					kpr.kitsySeasonsMask |= sBit; touch();
					int done = Integer.bitCount(kpr.kitsySeasonsMask);
					lv.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.1f + done * 0.12f);
					p.sendSystemMessage(txt("\u2726 Kitsie's Four-Season Pilgrimage: ", KITSY.color, true)
						.append(txt("Season attuned! (" + done + "/4 biome seasons completed" + (done == 4 ? " — Kitsie's Seasonal Earth Gem Shrine manifests!!" : ")"), 0xFFE8F4, false)));
				}
				if (kpr.kitsySeasonsMask == 0xF && now >= WILD_CD.getOrDefault(p.getUUID() + ":" + KEY_KITSY, 0L)) {
					spawnWildTrial(p, KITSY);
				}
			}
		}

		// 2. #85 Senor Weevil — requires Pale Dryad (out or at home) + fruit held in Pale Garden / Forest / Cherry / Meadow!
		if (!owns(p, KEY_WEEVIL) && !WILD.containsKey(p.getUUID() + ":" + KEY_WEEVIL) && now >= WILD_CD.getOrDefault(p.getUUID() + ":" + KEY_WEEVIL, 0L)) {
			boolean hasDryad = Crew.mine(p, 24).stream().anyMatch(f -> f.entityTags().contains("bm.pdpet") || f.getName().getString().toLowerCase(Locale.ROOT).contains("dryad"))
				|| Rooms.LIVE.values().stream().anyMatch(l -> l.r.owner.equals(p.getStringUUID()) && l.r.key.equals("dryad"));
			boolean orchard = bio.contains("pale") || bio.contains("forest") || bio.contains("cherry") || bio.contains("meadow");
			ItemStack mh = p.getMainHandItem();
			boolean fruit = mh.is(Items.APPLE) || mh.is(Items.GOLDEN_APPLE) || mh.is(Items.SWEET_BERRIES) || mh.is(Items.GLOW_BERRIES) || mh.is(Items.MELON_SLICE);
			if (hasDryad && orchard && fruit && ThreadLocalRandom.current().nextInt(10) == 0) {
				spawnWildTrial(p, WEEVIL);
			}
		}

		// 3. #86 The Bloop — Deep Ocean + night/rain + holding Nautilus Shell or Heart of the Sea!
		if (!owns(p, KEY_BLOOP) && !WILD.containsKey(p.getUUID() + ":" + KEY_BLOOP) && now >= WILD_CD.getOrDefault(p.getUUID() + ":" + KEY_BLOOP, 0L)) {
			boolean deep = bio.contains("deep") && bio.contains("ocean");
			boolean darkSea = lv.isRaining() || tod >= 13000L;
			ItemStack mh = p.getMainHandItem();
			if (deep && darkSea && (mh.is(Items.NAUTILUS_SHELL) || mh.is(Items.HEART_OF_THE_SEA)) && ThreadLocalRandom.current().nextInt(10) == 0) {
				spawnWildTrial(p, BLOOP);
			}
		}

		// 4. #88 Aurelius-IX — requires Vivienne Vault (bm.vvmet + out/at home) + holding Clock / Gold Block!
		if (!owns(p, KEY_BRASS) && !WILD.containsKey(p.getUUID() + ":" + KEY_BRASS) && now >= WILD_CD.getOrDefault(p.getUUID() + ":" + KEY_BRASS, 0L)) {
			boolean hasVivi = p.entityTags().contains("bm.vvmet") && (
				Crew.mine(p, 24).stream().anyMatch(f -> f.entityTags().contains("bm.vvpet"))
				|| Rooms.LIVE.values().stream().anyMatch(l -> l.r.owner.equals(p.getStringUUID()) && l.r.key.equals("vivi")));
			ItemStack mh = p.getMainHandItem();
			if (hasVivi && (mh.is(Items.CLOCK) || mh.is(Items.GOLD_BLOCK)) && ThreadLocalRandom.current().nextInt(10) == 0) {
				spawnWildTrial(p, BRASS);
			}
		}
	}

	public static boolean spawnWildTrial(ServerPlayer p, Spec sp) {
		if (!(p.level() instanceof ServerLevel lv)) return false;
		String wk = p.getUUID() + ":" + sp.key;
		if (WILD.containsKey(wk)) cleanupWild(WILD.remove(wk));
		WILD_CD.put(wk, lv.getGameTime() + 2400L);
		double rad = Math.toRadians(p.getYRot());
		Vec3 at = p.position().add(-Math.sin(rad) * 5.0, 0.2, Math.cos(rad) * 5.0);
		WildTrial wt = new WildTrial(sp, lv, p.getUUID(), at, p.getYRot() + 180f);
		String pal = sp == KITSY ? "spr" : "std";
		for (int i = 0; i < sp.roles.length; i++) {
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT);
			if (d == null) continue;
			d.setPos(at.x, at.y, at.z);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setItemStack(partStack(sp, i + 1, pal, ST_HAPPY));
			d.addTag("bm.mp_wild");
			applyOffset(d, sp, i, wt.yaw);
			lv.addFreshEntity(d);
			wt.parts.put(sp.roles[i], d.getUUID());
		}
		Interaction ia = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.EVENT);
		if (ia != null) {
			ia.setPos(at.x, at.y, at.z);
			ia.addTag("bm.mp_wild_hit");
			lv.addFreshEntity(ia);
			wt.hitId = ia.getUUID();
		}
		WILD.put(wk, wt);
		if (sp == BLOOP) playBloopSound(lv, BlockPos.containing(at), 1.1f);
		else lv.playSound(null, BlockPos.containing(at), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.25f);
		p.sendSystemMessage(txt("\u2726 " + sp.name + " has appeared nearby! Right-click to begin its trial!", sp.color, true));
		return true;
	}

	private static void handleWildClick(ServerPlayer p, WildTrial wt) {
		if (!wt.player.equals(p.getUUID())) return;
		Spec sp = wt.spec;
		if (wt.stage == 0) {
			boolean ok = switch (sp.idx) {
				case 0 -> count(p, Items.SWEET_BERRIES) >= 16 && count(p, Items.APPLE) >= 8 && count(p, Items.GOLDEN_APPLE) >= 1 && count(p, Items.MELON_SLICE) >= 4;
				case 1 -> (count(p, Items.HEART_OF_THE_SEA) >= 1 || count(p, Items.NAUTILUS_SHELL) >= 4) && (count(p, Items.INK_SAC) + count(p, Items.GLOW_INK_SAC)) >= 16 && count(p, Items.PRISMARINE_CRYSTALS) >= 8;
				case 2 -> count(p, Items.SWEET_BERRIES) >= 16 && count(p, Items.BLAZE_POWDER) >= 4 && count(p, Items.SNOWBALL) >= 4 && count(p, Items.AMETHYST_SHARD) >= 4;
				default -> count(p, Items.GOLD_BLOCK) >= 4 && count(p, copperBlockItem()) >= 4 && count(p, Items.REDSTONE_BLOCK) >= 4 && count(p, Items.CLOCK) >= 2 && count(p, Items.BLAZE_ROD) >= 4;
			};
			if (!ok && !p.getAbilities().instabuild) {
				String req = switch (sp.idx) {
					case 0 -> "16 Sweet Berries + 8 Apples + 1 Golden Apple + 4 Melon Slices (Royal Fruit Banquet!)";
					case 1 -> "1 Heart of the Sea (or 4 Nautilus Shells) + 16 Ink/Glow Ink Sacs + 8 Prismarine Crystals";
					case 2 -> "16 Sweet Berries + 4 Blaze Powder + 4 Snowballs + 4 Amethyst Shards (Four-Season Shrine Offering!)";
					default -> "4 Gold Blocks + 4 Copper Blocks + 4 Redstone Blocks + 2 Clocks + 4 Blaze Rods (Boiler Assembly!)";
				};
				p.sendSystemMessage(txt("\u2726 " + sp.name + "'s Trial: ", sp.color, true)
					.append(txt("Bring " + req + " and click again — then prepare for battle!", 0xFFE680, false)));
				return;
			}
			if (!p.getAbilities().instabuild) {
				switch (sp.idx) {
					case 0 -> { take(p, Items.SWEET_BERRIES, 16); take(p, Items.APPLE, 8); take(p, Items.GOLDEN_APPLE, 1); take(p, Items.MELON_SLICE, 4); }
					case 1 -> { if (!take(p, Items.HEART_OF_THE_SEA, 1)) take(p, Items.NAUTILUS_SHELL, 4); takeEither(p, Items.INK_SAC, Items.GLOW_INK_SAC, 16); take(p, Items.PRISMARINE_CRYSTALS, 8); }
					case 2 -> { take(p, Items.SWEET_BERRIES, 16); take(p, Items.BLAZE_POWDER, 4); take(p, Items.SNOWBALL, 4); take(p, Items.AMETHYST_SHARD, 4); }
					default -> { take(p, Items.GOLD_BLOCK, 4); take(p, copperBlockItem(), 4); take(p, Items.REDSTONE_BLOCK, 4); take(p, Items.CLOCK, 2); take(p, Items.BLAZE_ROD, 4); }
				}
			}
			wt.stage = 1;
			wt.lv.playSound(null, BlockPos.containing(wt.anchor), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.15f);
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5);
				Mob foe = switch (sp.idx) {
					case 0 -> (i < 2 ? EntityTypes.BOGGED : EntityTypes.HUSK).create(wt.lv, EntitySpawnReason.EVENT);
					case 1 -> (i < 2 ? EntityTypes.GUARDIAN : EntityTypes.DROWNED).create(wt.lv, EntitySpawnReason.EVENT);
					case 2 -> (i == 0 ? EntityTypes.STRAY : i == 1 ? EntityTypes.HUSK : i == 2 ? EntityTypes.BOGGED : EntityTypes.WITCH).create(wt.lv, EntitySpawnReason.EVENT);
					default -> (i < 2 ? EntityTypes.PILLAGER : EntityTypes.VINDICATOR).create(wt.lv, EntitySpawnReason.EVENT);
				};
				if (foe != null) {
					foe.setPos(wt.anchor.x + Math.cos(a) * 5.5, wt.anchor.y + 0.5, wt.anchor.z + Math.sin(a) * 5.5);
					foe.setCustomName(txt(sp.name + "'s Trial Guardian", sp.color, false));
					foe.addTag("bm.seen");
					foe.setTarget(p);
					wt.lv.addFreshEntity(foe);
					wt.ambush.add(foe.getUUID());
				}
			}
			p.sendSystemMessage(txt("\u2726 TRIAL AMBUSH! ", sp.color, true)
				.append(txt("Defeat all 4 Trial Guardians, then right-click " + sp.name + " to claim its pact!", 0xFFE680, false)));
			return;
		}
		if (wt.stage == 1) {
			long alive = wt.ambush.stream().filter(id -> { Entity e = wt.lv.getEntity(id); return e != null && e.isAlive(); }).count();
			if (alive > 0) {
				p.sendOverlayMessage(txt("Defeat the " + alive + " remaining Trial Guardian(s) first!", 0xFFE680, false));
				return;
			}
			wt.stage = 2;
		}
		WILD.remove(p.getUUID() + ":" + sp.key);
		cleanupWild(wt);
		wt.lv.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.2f);
		grantTo(p, sp, true);
	}

	private static void cleanupWild(WildTrial wt) {
		if (wt == null) return;
		removeParts(wt.lv, wt.parts, wt.hitId);
	}

	// ================================================================ CLAUDE-EXACT PETTING & FEEDING
	private static void petFollower(ServerPlayer p, Wolf w, PetState ps) {
		Profile pr = of(p, ps.spec.key);
		long today = Ties.today();
		if (pr.lastPetDay != today) { pr.lastPetDay = today; pr.petsToday = 0; }
		ps.happyAnim = 36;
		if (w.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.35, w.getZ(), 6, 0.45, 0.35, 0.45, 0.02);
			if (ps.spec == BLOOP) playBloopSound(sl, w.blockPosition(), 0.7f);
			else sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.4f);
		}
		if (pr.petsToday < 3) {
			pr.petsToday++; touch();
			Bonds.Memo m = Bonds.of(p.getUUID(), ps.spec.key);
			m.pets++;
			Bonds.gain(p.getUUID(), ps.spec.key, 8);
			Bonds.touch();
			p.sendOverlayMessage(txt(ps.spec.name + " beams happily! (+8 Bond)", ps.spec.color, false));
		} else {
			p.sendOverlayMessage(txt(ps.spec.name + " purrs contentedly!", ps.spec.color, false));
		}
	}

	private static boolean tryFeed(ServerPlayer p, Wolf w, PetState ps, ItemStack st) {
		boolean fav = switch (ps.spec.idx) {
			case 0 -> st.is(Items.APPLE) || st.is(Items.GOLDEN_APPLE) || st.is(Items.SWEET_BERRIES) || st.is(Items.GLOW_BERRIES) || st.is(Items.MELON_SLICE) || st.is(Items.CHORUS_FRUIT);
			case 1 -> st.is(Items.COD) || st.is(Items.SALMON) || st.is(Items.TROPICAL_FISH) || st.is(Items.KELP) || st.is(Items.DRIED_KELP);
			case 2 -> st.is(Items.SWEET_BERRIES) || st.is(Items.GLOW_BERRIES) || st.is(Items.COOKED_CHICKEN) || st.is(Items.COOKED_SALMON);
			default -> st.is(Items.GOLD_INGOT) || st.is(Items.COPPER_INGOT) || st.is(Items.COAL) || st.is(Items.BLAZE_POWDER);
		};
		if (!fav && !st.has(DataComponents.FOOD)) return false;
		Profile pr = of(p, ps.spec.key);
		long today = Ties.today();
		if (pr.lastFeedDay == today) {
			Speech.say(w, ps.spec.key, ps.spec.name, ps.spec.color, "Hehe, I'm still full from earlier! Save that treat for tomorrow!", p, Chatter.Kind.ANSWER);
			return true;
		}
		pr.lastFeedDay = today; touch();
		if (!p.getAbilities().instabuild) st.shrink(1);
		w.heal(w.getMaxHealth() * 0.4f);
		ps.happyAnim = 40;
		Bonds.gain(p.getUUID(), ps.spec.key, fav ? 22 : 12);
		Bonds.touch();
		if (w.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.35, w.getZ(), 8, 0.5, 0.35, 0.5, 0.02);
			sl.playSound(null, w.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.85f, 1.15f);
		}
		p.sendOverlayMessage(txt(ps.spec.name + (fav ? " LOVED that treat! (+22 Bond)" : " enjoyed the snack! (+12 Bond)"), ps.spec.color, false));
		return true;
	}

	// ================================================================ MENUS & ACTIONS
	public static void openMenu(ServerPlayer p, String key) {
		Spec sp = BY_KEY.get(key);
		if (sp != null) openMenu(p, sp);
	}

	public static void openMenu(ServerPlayer p, Spec sp) {
		Profile pr = of(p, sp.key);
		boolean out = isOut(p, sp.key);
		int base = CODE_BASE + sp.idx * 15;
		int bond = Roster.bondLevel(Bonds.of(p.getUUID(), sp.key).pts);
		String badge = sp == BRASS ? "\u2605 Legendary (Tier IV)" : "\u2726 Mythical (Tier V)";

		List<ActionButton> acts = new ArrayList<>();
		acts.add(btn(out ? "Send " + sp.name + " home" : "Call " + sp.name, out ? 0xC8C8C8 : sp.color, "Call or dismiss.", base + OFF_TOGGLE));
		if (out) acts.add(btn("Sit / Follow", 0xA8E0FF, "Toggle sitting in place.", base + OFF_SIT));
		if (pr.shinyOwned) acts.add(btn("Shiny: " + (pr.shinyOn ? "ON" : "OFF"), 0xFFE680, "Toggle Shiny palette.", base + OFF_SHINY));
		if (sp == KITSY) {
			String[] sn = { "Auto-Biome", "Spring", "Summer", "Autumn", "Winter" };
			acts.add(btn("Season: " + sn[Math.clamp(pr.seasonLock, 0, 4)], 0xFFB6D4, "Cycle seasonal form (Auto shifts with biome!).", base + OFF_SEASON));
		}
		acts.add(btn("Chatter: " + (pr.quiet ? "Quiet" : "On"), 0xD0D8E8, "Toggle chatter.", base + OFF_QUIET));
		acts.add(btn("Particles: " + (pr.particles ? "On" : "Off"), 0xD0D8E8, "Toggle ambient particles.", base + OFF_PART));
		acts.add(btn("Mode: Aggressive", 0xFF8888, "Attacks nearby hostiles.", base + OFF_AGG));
		acts.add(btn("Mode: Neutral", 0xFFE28A, "Defends you when you fight.", base + OFF_NEU));
		acts.add(btn("Mode: Passive", 0xA8E8B8, "Never attacks.", base + OFF_PAS));

		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(txt(sp.name + "  \u00b7  " + badge, sp.color, true), Optional.empty(), true, false, DialogAction.CLOSE,
				List.of(new PlainMessage(txt(sp.title + " | Bond " + bond + "/100", 0xE6E0F8, false), 300)), List.of()),
			acts, Optional.empty(), 2
		)));
	}

	public static boolean handleAction(ServerPlayer p, int code) {
		if (code < CODE_BASE || code > CODE_MAX) return false;
		int idx = (code - CODE_BASE) / 15;
		int off = (code - CODE_BASE) % 15;
		if (idx < 0 || idx >= ALL.size()) return false;
		Spec sp = ALL.get(idx);
		Profile pr = of(p, sp.key);
		switch (off) {
			case OFF_TOGGLE -> togglePet(p, sp);
			case OFF_MENU -> openMenu(p, sp);
			case OFF_UNPACK -> {
				if (pr.packed) {
					pr.packed = false; touch();
					ItemStack it = createItem(sp);
					if (!p.getInventory().add(it)) Life.give(p, it);
				}
			}
			case OFF_SIT -> {
				Wolf w = findActivePet(p, sp.key);
				if (w != null) {
					boolean sit = !w.isOrderedToSit();
					if (!sit || !Duel.blockSit(w)) { w.setOrderedToSit(sit); w.setInSittingPose(sit); w.getNavigation().stop(); }
				}
			}
			case OFF_HOME -> dismissFor(p, sp.key);
			case OFF_SWAP -> {
				dismissFor(p, sp.key);
				p.removeTag("bm.fhcard");
				ChaosGem.runAs(p.level().getServer(), p, "scoreboard players operation #me bm.pid = @s bm.pid");
				ChaosGem.runAs(p.level().getServer(), p, "function bm:p282/call");
			}
			case OFF_SHINY -> { if (pr.shinyOwned) { pr.shinyOn = !pr.shinyOn; touch(); } openMenu(p, sp); }
			case OFF_QUIET -> { pr.quiet = !pr.quiet; touch(); openMenu(p, sp); }
			case OFF_PART -> { pr.particles = !pr.particles; touch(); openMenu(p, sp); }
			case OFF_AGG -> { ChaosGem.setScore(p.level().getServer(), p, "bm.fmode", 0); openMenu(p, sp); }
			case OFF_NEU -> { ChaosGem.setScore(p.level().getServer(), p, "bm.fmode", 1); openMenu(p, sp); }
			case OFF_PAS -> { ChaosGem.setScore(p.level().getServer(), p, "bm.fmode", 2); openMenu(p, sp); }
			case OFF_SEASON -> { pr.seasonLock = (pr.seasonLock + 1) % 5; touch(); openMenu(p, sp); }
			default -> { return false; }
		}
		return true;
	}

	// ================================================================ ADMIN COMMAND
	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		var root = Commands.literal("mythic")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)));
		for (String alias : new String[] { KEY_WEEVIL, KEY_BLOOP, KEY_KITSY, "kitsie", KEY_BRASS }) {
			root.then(Commands.literal(alias)
				.then(Commands.literal("grant").executes(ctx -> exec(ctx.getSource(), alias, "grant")))
				.then(Commands.literal("summon").executes(ctx -> exec(ctx.getSource(), alias, "summon")))
				.then(Commands.literal("shiny").executes(ctx -> exec(ctx.getSource(), alias, "shiny")))
				.then(Commands.literal("wild").executes(ctx -> exec(ctx.getSource(), alias, "wild")))
				.then(Commands.literal("reset").executes(ctx -> exec(ctx.getSource(), alias, "reset"))));
		}
		return root;
	}

	private static int exec(CommandSourceStack src, String who, String act) {
		if (!(src.getEntity() instanceof ServerPlayer p)) return 0;
		Spec sp = BY_KEY.get(who.toLowerCase(Locale.ROOT));
		if (sp == null && "kitsie".equalsIgnoreCase(who)) sp = KITSY;
		if (sp == null) { src.sendFailure(Component.literal("Unknown mythic: " + who + " (weevil, bloop, kitsie, brasswork)")); return 0; }
		switch (act) {
			case "grant" -> grantTo(p, sp, true);
			case "summon" -> { if (!owns(p, sp.key)) grantTo(p, sp, true); else togglePet(p, sp); }
			case "shiny" -> { Profile pr = of(p, sp.key); pr.shinyOwned = true; pr.shinyOn = true; touch(); p.sendSystemMessage(txt(sp.name + " Shiny unlocked & equipped!", 0xFFE680, true)); }
			case "wild" -> spawnWildTrial(p, sp);
			case "reset" -> { dismissFor(p, sp.key); Profile pr = of(p, sp.key); pr.owned = false; pr.packed = false; pr.kitsySeasonsMask = 0; touch(); p.sendSystemMessage(txt("Reset " + sp.name + ".", 0xAAAAAA, false)); }
		}
		return 1;
	}

	// ================================================================ HELPERS
	private static int count(ServerPlayer p, Item item) {
		int c = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (p.getInventory().getItem(i).is(item)) c += p.getInventory().getItem(i).getCount();
		return c;
	}
	private static boolean take(ServerPlayer p, Item item, int rem) {
		if (count(p, item) < rem) return false;
		for (int i = 0; i < p.getInventory().getContainerSize() && rem > 0; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.is(item)) continue;
			int t = Math.min(rem, s.getCount()); s.shrink(t); rem -= t;
		}
		return true;
	}
	private static void takeEither(ServerPlayer p, Item a, Item b, int rem) {
		for (int i = 0; i < p.getInventory().getContainerSize() && rem > 0; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.is(a) && !s.is(b)) continue;
			int t = Math.min(rem, s.getCount()); s.shrink(t); rem -= t;
		}
	}
	private static net.minecraft.network.chat.MutableComponent txt(String s, int col, boolean bold) {
		return Component.literal(s).setStyle(Style.EMPTY.withColor(col).withItalic(false).withBold(bold));
	}
	private static ActionButton btn(String label, int col, String tip, int code) {
		return new ActionButton(new CommonButtonData(txt(label, col, false), Optional.of(txt(tip, 0xCCCCCC, false)), 145),
			Optional.of(new StaticAction(new net.minecraft.network.chat.ClickEvent.RunCommand("/trigger bm.act set " + code))));
	}
}
