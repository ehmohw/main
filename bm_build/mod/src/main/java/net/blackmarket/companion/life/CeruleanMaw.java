package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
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
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Drowned;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 8.3a: THE CERULEAN MAW — Legendary Follower #80 (Tullius's Living Frozen Ghost Ship).
 *
 * - Innate Tier III Legendary follower (no Queen Ava's Honours required, excluded from Ava's Honours).
 * - Mandatory Tullius Encounter: manifests on Cold/Frozen Oceans (or open ocean at night/rain) ONLY
 *   when the player has Tullius (bm.tupet) sailing beside them! Hail its helm with Tullius nearby
 *   and survive its spectral deckhand test to claim "The Cerulean Helm" summon item.
 * - Full Follower Checklist: 5-part 60 FPS animated ghost ship (hull, living chomping ice-jaw, sails,
 *   broadside cannons, swirling frost wake), 3-follower cap + Full House swap (p282/ask/maw, code 100945),
 *   Rat Pack / Partner Wheel / Send All Home, Follower Dex #80 with Shiny toggle, Party HUD with
 *   Legendary Solar-Amber border, Front menu, petting/sitting/feeding, House/Room UI, Duel bravery &
 *   Duel Sit Lock, High Seas water/ice aura, and Tullius/Leo banter.
 * - Combat:
 *     1. Ice-Jaw Chomp (melee/mid ferocious bite + frost slow)
 *     2. Spectral Broadside Volley (choreographed 4-cannon ghost-cannonball salvo)
 *     3. Maelstrom Wake (Defense/Control — swirling frost whirlpool pulling foes + shielding player & crew!)
 */
public final class CeruleanMaw {
	private CeruleanMaw() {}

	public static final String KEY           = "maw";
	public static final String HOST_TAG      = "bm.mawpet";
	public static final String ITEM_ID       = "maw_helm";
	public static final String DOLL_ID       = "maw_doll";
	public static final String GOLD_DOLL_ID  = "maw_gold_doll";
	public static final int    COLOR         = 0x52D8F2;

	// Action trigger codes (100940..100979 — completely clear of WorldEnd 100850..100919 & ExtraHonours 100920..100929)
	public static final int CODE_TOGGLE      = 100940;
	public static final int CODE_MENU        = 100941;
	public static final int CODE_SIT         = 100942;
	public static final int CODE_HOME        = 100943;
	public static final int CODE_BACK_PACK   = 100944;
	public static final int CODE_SWAP        = 100945; // Full House swap: send Cerulean Maw home -> p282/call
	public static final int CODE_WARDROBE    = 100946;
	public static final int CODE_SETTINGS    = 100947;
	public static final int CODE_SHINY_BUY   = 100948;
	public static final int CODE_SHINY_TOG   = 100949;
	public static final int CODE_COSM_BASE   = 100950; // 100950..100954 (0=default, 1..4 cosmetics)
	public static final int CODE_AURA        = 100955;
	public static final int CODE_QUIET       = 100956;
	public static final int CODE_KEEPUP      = 100957;
	public static final int CODE_PARTICLES   = 100958;
	public static final int CODE_MODE_AGG    = 100959;
	public static final int CODE_MODE_NEU    = 100960;
	public static final int CODE_MODE_PAS    = 100961;
	public static final int CODE_REROLL_BACK = 100962;
	public static final int CODE_SIZE        = 100963; // 8.3g: Toggle Galleon (Full Size) vs Companion Size
	public static final int CODE_SAIL        = 100964; // 8.3g: Board the Galleon helm with up to 3 followers!

	public static final int ST_SIT   = 1 << 0;
	public static final int ST_WALK  = 1 << 1;
	public static final int ST_ATK   = 1 << 2;
	public static final int ST_HAPPY = 1 << 3;
	public static final int ST_CAST  = 1 << 4;

	private static final String[] PART_ROLES = { "hull", "jaw", "sails", "cannons", "wake" };
	private static final String[] COSM_NAMES = {
		"Frozen Cerulean (Default)", "Crimson Corsair", "Glacial Diamond", "Kraken Deep-Violet", "Sunken Sun-Brass"
	};
	private static final int[] COSM_COSTS = { 0, 12, 14, 16, 14 };
	private static final int[] COSM_COLS  = { 0x52D8F2, 0xE84C68, 0xBCEEFF, 0x62E8B8, 0xF0C258 };
	private static final int SHINY_COST   = 24;
	private static final int AURA_COST    = 18;

	private static final DustParticleOptions DUST_FROST = new DustParticleOptions(0x64E8FF, 1.30f);
	private static final DustParticleOptions DUST_DEEP  = new DustParticleOptions(0x2894C4, 1.25f);
	private static final DustParticleOptions DUST_GOLD  = new DustParticleOptions(0xFFE07A, 1.25f);

	private static final String[] IDLE_QUIPS = {
		"(frost-rimed timber creaks gently like an ancient hull rocking at anchor)",
		"(its jagged ice-jaw snaps happily at a passing snowflake)",
		"(pale cerulean lanterns flicker along the quarterdeck in rhythm with the wind)",
		"(a low, contented foghorn hum vibrates through the deck planks)",
		"(salt spray and diamond frost curl lazily off the bowsprit)"
	};
	private static final String[] TULLIUS_BANTER = {
		"Tullius: \"Steady as she goes, old girl! Keep those fangs pointed at the enemy, not my boots.\"",
		"Tullius: \"Ha! Look at her trim, captain — not a barnacle in the Overworld can slow the Cerulean Maw.\"",
		"Tullius: \"Remember the abyssal trench, Maw? We made it back after all.\""
	};
	private static final String[] LEO_BANTER = {
		"Leo: \"Great... not only is Tullius here, he brought his WHOLE haunted warship.\"",
		"Leo: \"Okay, I'll admit it — that ghost ship's broadsides are terrifyingly impressive.\""
	};

	// ================================================================ PERSISTENT SAVE
	static final class Profile {
		boolean owned;
		boolean packed;
		boolean shinyOwned;
		boolean shinyOn;
		int ownedCosmetics; // bitmask 1..4
		int cosmetic;       // 0..4
		boolean auraOwned;
		boolean auraOn;
		boolean quiet;
		boolean keepUp = true;
		boolean particles = true;
		boolean galleon = true; // 8.3g: Full-size Galleon (3.15x, sailable w/ 3 followers) vs Companion size (1.45x)
		long faintUntilTick;
		long lastFedDay = -1;
	}

	static final class SaveBlob {
		Map<String, Profile> players = new HashMap<>();
	}

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SaveBlob DATA = new SaveBlob();
	private static Path SAVE_PATH;
	private static boolean dirty;
	private static int globalTick;

	private static Profile of(UUID id) { return DATA.players.computeIfAbsent(id.toString(), k -> new Profile()); }
	private static Profile of(ServerPlayer p) { return of(p.getUUID()); }
	private static void touch() { dirty = true; }

	private static void load(MinecraftServer s) {
		SAVE_PATH = s.getWorldPath(LevelResource.ROOT).resolve("bmcompanion_maw.json");
		DATA = new SaveBlob();
		if (Files.exists(SAVE_PATH)) {
			try {
				SaveBlob b = GSON.fromJson(Files.readString(SAVE_PATH, StandardCharsets.UTF_8), SaveBlob.class);
				if (b != null && b.players != null) DATA = b;
			} catch (Exception e) {
				BMCompanion.LOG.warn("CeruleanMaw: failed reading save file", e);
			}
		}
		dirty = false;
	}

	private static void save() {
		if (SAVE_PATH == null || !dirty) return;
		net.blackmarket.companion.Perf.writeAtomic(SAVE_PATH, GSON.toJson(DATA));
		dirty = false;
	}

	// ================================================================ RUNTIME STATE
	static final class PetState {
		final UUID owner;
		final boolean roomHome;
		final List<UUID> deckCrew = new ArrayList<>();
		boolean sailing;
		float curScale = 1.45f;
		final Map<String, UUID> parts = new HashMap<>();
		double height = 1.28;
		float yaw;
		String pal = "std";
		int tick;
		int chompCd, volleyCd, wakeCd, anchorCd, swallowCd, swallowTick, chatterCd = 460;
		UUID swallowedId;
		int atkAnim, castAnim, happyAnim;
		int lastSyncedState = -1;
		String lastSyncedPal = "";
		boolean walking;
		PetState(UUID owner, float yaw, boolean roomHome) {
			this.owner = owner; this.yaw = yaw; this.roomHome = roomHome;
		}
	}

	/** Wild Legendary Encounter spawned on cold/frozen seas when Tullius is with the player! */
	static final class WildEncounter {
		final ServerLevel level;
		final UUID player;
		final Vec3 anchor;
		final Map<String, UUID> parts = new HashMap<>();
		UUID hitboxId;
		float yaw;
		int tick;
		int stage; // 0 = haunting (waiting to be hailed w/ Tullius), 1 = spectral deckhand trial (survive / defeat 3 drowned), 2 = claiming
		int calmTicks;
		final List<UUID> deckhands = new ArrayList<>();
		WildEncounter(ServerLevel lv, UUID player, Vec3 anchor, float yaw) {
			this.level = lv; this.player = player; this.anchor = anchor; this.yaw = yaw;
		}
	}

	static final class Cannonball {
		final ServerLevel lv;
		final Display.ItemDisplay disp;
		final UUID ownerId;
		final UUID casterId;
		Vec3 pos, vel;
		int life;
		float dmg;
		Cannonball(ServerLevel lv, Display.ItemDisplay disp, UUID ownerId, UUID casterId, Vec3 pos, Vec3 vel, float dmg) {
			this.lv = lv; this.disp = disp; this.ownerId = ownerId; this.casterId = casterId;
			this.pos = pos; this.vel = vel; this.dmg = dmg;
		}
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<UUID, WildEncounter> WILD = new HashMap<>(); // player UUID -> active wild encounter
	private static final Map<UUID, Long> WILD_COOLDOWN = new HashMap<>();
	private static final List<Cannonball> BALLS = new ArrayList<>();

	public static void stopping(MinecraftServer s) {
		for (var e : List.copyOf(PETS.entrySet())) {
			discardParts(s, e.getValue().parts);
			for (ServerLevel lv : s.getAllLevels()) {
				Entity ent = lv.getEntity(e.getKey());
				if (ent != null && !ent.isRemoved()) {
					if (ent instanceof Wolf w) Crew.release(w);
					for (Entity pass : new ArrayList<>(ent.getPassengers())) {
						if (!(pass instanceof ServerPlayer)) pass.discard();
					}
					ent.discard();
				}
			}
		}
		PETS.clear();
		for (var w : List.copyOf(WILD.values())) cleanupWild(s, w);
		WILD.clear();
		for (var b : BALLS) if (b.disp != null && !b.disp.isRemoved()) b.disp.discard();
		BALLS.clear();
		save();
	}

	// ================================================================ INIT
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(CeruleanMaw::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(CeruleanMaw::stopping);
		ServerTickEvents.END_SERVER_TICK.register(CeruleanMaw::tick);

		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			ItemStack st = sp.getItemInHand(hand);
			if (!ITEM_ID.equals(ChaosGem.bmId(st))) return InteractionResult.PASS;
			if (sp.isShiftKeyDown()) openMenu(sp);
			else togglePet(sp);
			return InteractionResult.SUCCESS;
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			// 1. Check Wild Cerulean Maw encounter hitbox click!
			if (entity instanceof Interaction ia && ia.entityTags().contains("bm.mawwild_hit")) {
				handleWildClick(sp, ia);
				return InteractionResult.SUCCESS;
			}
			// 2. Check owned Cerulean Maw hitbox / wolf click
			Wolf w = resolveMawWolf(entity);
			if (w == null) return InteractionResult.PASS;
			PetState ps = PETS.get(w.getUUID());
			if (ps == null) return InteractionResult.PASS;
			if (!sp.getUUID().equals(ps.owner)) {
				sp.sendOverlayMessage(Component.literal("The Cerulean Maw answers only to its captain.").withColor(COLOR));
				return InteractionResult.SUCCESS;
			}
			ItemStack held = sp.getItemInHand(hand);
			if (ps.roomHome) {
				if (sp.isShiftKeyDown()) { petShip(sp, w, ps); return InteractionResult.SUCCESS; }
				openMenu(sp);
				return InteractionResult.SUCCESS;
			}
			if (sp.isShiftKeyDown()) {
				petShip(sp, w, ps);
				return InteractionResult.SUCCESS;
			}
			if (!held.isEmpty() && isColdTreat(held)) {
				feedShip(sp, w, ps, held);
				return InteractionResult.SUCCESS;
			}
			// 8.3g: In Galleon (Full Size) mode near/over water, right-click boards the helm to sail with up to 3 followers!
			if (of(sp).galleon && isNearWater(sp.level(), w.blockPosition()) && !sp.isPassenger()) {
				boardHelm(sp, w, ps);
				return InteractionResult.SUCCESS;
			}
			toggleSit(sp, w);
			return InteractionResult.SUCCESS;
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (!(entity instanceof Wolf w) || !w.entityTags().contains(HOST_TAG)) return;
			PetState ps = PETS.remove(w.getUUID());
			if (ps == null) return;
			MinecraftServer s = w.level().getServer();
			if (s == null) return;
			discardParts(s, ps.parts);
			Crew.release(w);
			if (ps.roomHome) return;
			ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);
			if (owner != null) {
				Profile pr = of(owner);
				int cdSec = faintCooldownSeconds(s, owner);
				pr.faintUntilTick = s.overworld().getGameTime() + cdSec * 20L;
				touch();
				owner.sendSystemMessage(Component.literal("The Cerulean Maw sank beneath the mist! You can raise it again in " + cdSec + "s.").withColor(0xFF8A7A));
			}
		});
	}

	private static Wolf resolveMawWolf(Entity e) {
		if (e instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		if (e instanceof Interaction ia && ia.entityTags().contains("bm.mawhit") && ia.getVehicle() instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		return null;
	}

	private static boolean isColdTreat(ItemStack st) {
		return st.is(Items.COD) || st.is(Items.SALMON) || st.is(Items.TROPICAL_FISH) || st.is(Items.PACKED_ICE) || st.is(Items.BLUE_ICE) || st.is(Items.PRISMARINE_CRYSTALS);
	}

	private static int faintCooldownSeconds(MinecraftServer s, ServerPlayer p) {
		int r = ChaosGem.score(s, p, "bm.fret");
		return r == 2 ? 45 : r == 1 ? 80 : 120;
	}

	// ================================================================ PUBLIC INTEGRATION HOOKS
	public static boolean owns(ServerPlayer p) {
		if (p == null) return false;
		if (of(p).owned) return true;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) {
				of(p).owned = true; touch(); return true;
			}
		}
		return false;
	}

	public static boolean isOut(ServerPlayer p) { return findActivePet(p) != null; }
	public static boolean hasShiny(ServerPlayer p) { return p != null && of(p).shinyOwned; }
	public static boolean packed(ServerPlayer p) { return p != null && of(p).packed; }
	public static void setPacked(ServerPlayer p, boolean on) {
		Profile pr = of(p); pr.packed = on; if (on) pr.owned = true; touch();
	}

	public static Wolf findActivePet(ServerPlayer p) {
		if (p == null || p.level().getServer() == null) return null;
		for (var e : PETS.entrySet()) {
			if (e.getValue().roomHome || !e.getValue().owner.equals(p.getUUID())) continue;
			for (ServerLevel lv : p.level().getServer().getAllLevels()) {
				if (lv.getEntity(e.getKey()) instanceof Wolf w && w.isAlive()) return w;
			}
		}
		return null;
	}

	public static boolean clearFaintCooldown(ServerPlayer p) {
		Profile pr = of(p);
		if (pr.faintUntilTick > 0) { pr.faintUntilTick = 0; touch(); return true; }
		return false;
	}

	public static ItemStack makeSummonItem() {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "maw_wheel"));
		st.set(DataComponents.CUSTOM_NAME, Component.literal("The Cerulean Helm").withStyle(s -> s.withItalic(false).withBold(true)).withColor(COLOR));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("\u2605 Legendary Follower (Innate Tier III)").withStyle(s -> s.withItalic(false)).withColor(0xFFB838),
			Component.literal("Tullius's living, frozen ghost ship.").withStyle(s -> s.withItalic(true)).withColor(0x9AE4F8),
			Component.literal("Right-click: raise / anchor  ·  Shift+Right-click: menu").withStyle(s -> s.withItalic(false)).withColor(0xAAAAAA)
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bm", ITEM_ID);
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return st;
	}

	public static ItemStack makeDoll(boolean gold) {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", gold ? "maw_gold_doll" : "maw_doll"));
		st.set(DataComponents.CUSTOM_NAME, Component.literal(gold ? "Golden Cerulean Maw Doll" : "Cerulean Maw Doll").withStyle(s -> s.withItalic(false)).withColor(gold ? 0xFFD84A : COLOR));
		CompoundTag cd = new CompoundTag();
		cd.putString("bm", gold ? GOLD_DOLL_ID : DOLL_ID);
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return st;
	}

	public static void grantTo(ServerPlayer p, boolean announce) {
		Profile pr = of(p);
		pr.owned = true;
		touch();
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		Bonds.noteMet(p.level().getServer(), m);
		boolean hasItem = pr.packed;
		for (int i = 0; i < p.getInventory().getContainerSize() && !hasItem; i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) hasItem = true;
		}
		if (!hasItem) Life.give(p, makeSummonItem());
		if (announce) {
			p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(8, 60, 20));
			p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(
				Component.literal("\u2605 THE CERULEAN MAW \u2605").withStyle(s -> s.withBold(true)).withColor(COLOR)));
			p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(
				Component.literal("Legendary Ghost Ship Bound to Your Helm").withColor(0xFFE07A)));
			p.sendSystemMessage(Component.literal("[Black Market] ").withColor(0xB48CFF)
				.append(Component.literal("\u2605 Legendary Follower unlocked: ").withColor(0xFFB838))
				.append(Component.literal("The Cerulean Maw").withStyle(s -> s.withBold(true)).withColor(COLOR))
				.append(Component.literal(" (Tier III battle-ready)!").withColor(0xDDDDDD)));
		}
	}

	/** Partner Wheel / Partners Screen row (mirrors WorldEnd.row). */
	public static void row(ServerPlayer p, ListTag acts) {
		if (!owns(p)) return;
		boolean out = isOut(p);
		acts.add(button(out ? "Send The Cerulean Maw home" : "Call The Cerulean Maw", out ? "#c8c8c8" : "#52d8f2",
			out ? "Return the ghost ship to the depths" : "Raise Tullius's frozen ghost ship beside you", CODE_TOGGLE));
		acts.add(button("\u2699 Menu", "white", "The Cerulean Maw's own menu", CODE_MENU));
		if (packed(p)) acts.add(button("Take the item back", "gray", "Takes The Cerulean Helm off the wheel", CODE_BACK_PACK));
	}

	private static CompoundTag button(String label, String col, String tip, int code) {
		CompoundTag b = new CompoundTag();
		CompoundTag l = new CompoundTag(); l.putString("text", label); l.putString("color", col); l.putBoolean("italic", false); b.put("label", l);
		CompoundTag t = new CompoundTag(); t.putString("text", tip); t.putString("color", "gray"); t.putBoolean("italic", false); b.put("tooltip", t);
		b.putInt("width", 180);
		CompoundTag a = new CompoundTag(); a.putString("type", "minecraft:run_command"); a.putString("command", "/trigger bm.act set " + code); b.put("action", a);
		return b;
	}

	// ================================================================ SUMMON / DISMISS / 3-FOLLOWER CAP
	public static void togglePet(ServerPlayer p) {
		if (isOut(p)) {
			dismissAllFor(p);
			p.sendOverlayMessage(Component.literal("The Cerulean Maw slips back into the frozen mist.").withColor(COLOR));
		} else {
			summonPet(p);
		}
	}

	public static void dismissAllFor(ServerPlayer p) {
		KeepUp.cancel(p, KEY);
		if (p == null || p.level().getServer() == null) return;
		MinecraftServer s = p.level().getServer();
		for (var it = PETS.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			PetState ps = e.getValue();
			if (ps.roomHome || !ps.owner.equals(p.getUUID())) continue;
			boolean animated = false;
			for (ServerLevel lv : s.getAllLevels()) {
				if (lv.getEntity(e.getKey()) instanceof Wolf w) {
					releaseDeckCrew(lv, ps);
					Vec3 at = w.position();
					for (Entity pass : List.copyOf(w.getPassengers())) {
						if (pass instanceof ServerPlayer) pass.stopRiding();
						else pass.discard();
					}
					Crew.release(w);
					w.discard();
					animated = EntranceVfx.playLeave(lv, KEY, at, ps.parts.values());
					if (animated) ps.parts.clear();
					break;
				}
			}
			if (!animated) discardParts(s, ps.parts);
			it.remove();
		}
	}

	public static boolean summonPet(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel sl)) return false;
		MinecraftServer s = sl.getServer();
		Profile pr = of(p);
		if (!owns(p)) {
			p.sendOverlayMessage(Component.literal("You haven't claimed The Cerulean Helm yet.").withColor(0xFF7060));
			return false;
		}
		long now = s.overworld().getGameTime();
		if (pr.faintUntilTick > now) {
			long left = (pr.faintUntilTick - now + 19) / 20;
			p.sendOverlayMessage(Component.literal("The Cerulean Maw is still recovering (" + left + "s).").withColor(0xFF8A7A));
			return false;
		}
		if (isOut(p)) return true;

		// Enforce 3-follower cap & Full House swap menu!
		if (isCrewFull(s, p)) {
			boolean vault = p.entityTags().contains("bm.invlt");
			if (vault) p.sendOverlayMessage(Component.literal("Your Raid Crew is full.").withColor(0xFF8A7A));
			else ChaosGem.runAs(s, p, "function bm:p282/ask/maw");
			return false;
		}

		Wolf w = EntityTypes.WOLF.create(sl, EntitySpawnReason.EVENT);
		if (w == null) return false;
		Vec3 at = spawnSpot(p);
		w.setPos(at.x, at.y, at.z);
		w.setYRot(p.getYRot());
		w.tame(p);
		w.setSilent(true);
		w.setPersistenceRequired();
		w.setCustomName(Component.literal("The Cerulean Maw").withColor(COLOR));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag("bm.ally");
		w.addTag("bm.named");
		w.addTag("bm.seen");

		// Innate Tier IV Legendary attributes (255 HP, Armor 18, Toughness 8, Damage 15.5, fast glide speed)
		if (w.getAttribute(Attributes.MAX_HEALTH) != null) w.getAttribute(Attributes.MAX_HEALTH).setBaseValue(255.0);
		if (w.getAttribute(Attributes.ARMOR) != null) w.getAttribute(Attributes.ARMOR).setBaseValue(18.0);
		if (w.getAttribute(Attributes.ARMOR_TOUGHNESS) != null) w.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(8.0);
		if (w.getAttribute(Attributes.ATTACK_DAMAGE) != null) w.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(15.5);
		if (w.getAttribute(Attributes.MOVEMENT_SPEED) != null) w.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36);
		if (w.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) w.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.85);
		w.setHealth(w.getMaxHealth());
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		w.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200, 0, false, false, false));
		sl.addFreshEntity(w);

		// Stamp bm.pid & bm.fmode so datapack counts & Full House rows find it cleanly
		int pid = ChaosGem.score(s, p, "bm.pid");
		if (pid > 0) ChaosGem.setScore(s, w, "bm.pid", pid);
		int fmode = Math.clamp(ChaosGem.score(s, p, "bm.fmode"), 0, 2);
		ChaosGem.setScore(s, w, "bm.fmode", fmode);

		PetState ps = new PetState(p.getUUID(), p.getYRot(), false);
		ps.pal = paletteFor(pr);
		ps.curScale = pr.galleon ? 3.15f : 1.45f;
		spawnRigParts(sl, w, ps.parts, ps.curScale, ps.pal, 0);
		ensureHitbox(sl, w, false);
		PETS.put(w.getUUID(), ps);

		Bonds.noteMet(s, Bonds.of(p.getUUID(), KEY));
		EntranceVfx.playArrive(sl, KEY, at);
		p.sendOverlayMessage(Component.literal("\u2605 The Cerulean Maw rises from the freezing mist!").withColor(COLOR));
		return true;
	}

	private static boolean isCrewFull(MinecraftServer s, ServerPlayer p) {
		int cap = p.entityTags().contains("bm.invlt") ? 2 : 3;
		int count = 0;
		for (var f : Crew.mine(p, 128)) {
			var info = Crew.info(f);
			if (info != null && !"keeper".equals(info.key()) && !KEY.equals(info.key())) count++;
		}
		if (OwnShadow.out(p) && Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(OwnShadow.PET))) count++;
		if (OwnElite.out(p) && Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(OwnElite.PET))) count++;
		if (WorldEnd.isOut(p) && Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(WorldEnd.HOST_TAG))) count++;
		if (StarMage.isOut(p) && Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(StarMage.HOST_TAG))) count++;
		if (Pipshark.isOut(p) && Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(Pipshark.HOST_TAG))) count++;
		if (Chubby.isOut(p) && Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(Chubby.HOST_TAG))) count++;
		if (GentleCreeper.isOut(p) && Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(GentleCreeper.HOST_TAG))) count++;
		return count >= cap;
	}

	private static Vec3 spawnSpot(ServerPlayer p) {
		double rad = Math.toRadians(p.getYRot());
		return p.position().add(-Math.sin(rad) * 2.6, 0.2, Math.cos(rad) * 2.6);
	}

	// ================================================================ ROOM HOST (HOUSE / ROOM UI)
	public static Wolf spawnRoomHost(ServerLevel lv, String ownerUuidStr, Vec3 at, float yaw) {
		UUID ownerId;
		try { ownerId = UUID.fromString(ownerUuidStr); } catch (Exception e) { return null; }
		Wolf w = EntityTypes.WOLF.create(lv, EntitySpawnReason.EVENT);
		if (w == null) return null;
		w.setPos(at.x, at.y, at.z);
		w.setYRot(yaw);
		w.setSilent(true);
		w.setNoAi(true);
		w.setPersistenceRequired();
		w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 4, false, false, false));
		w.addTag(HOST_TAG);
		w.addTag("bm.ffpet");
		w.addTag(Rooms.PET);
		w.addTag("bm.named");
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		lv.addFreshEntity(w);

		PetState ps = new PetState(ownerId, yaw, true);
		ps.pal = paletteFor(of(ownerId));
		spawnRigParts(lv, w, ps.parts, 1.30f, ps.pal, ST_SIT);
		ensureHitbox(lv, w, false);
		PETS.put(w.getUUID(), ps);
		return w;
	}

	public static void discardRoomHost(ServerLevel lv, Wolf w) {
		PetState ps = PETS.remove(w.getUUID());
		if (ps != null) discardParts(lv.getServer(), ps.parts);
		for (Entity pass : List.copyOf(w.getPassengers())) pass.discard();
		w.discard();
	}

	// ================================================================ 5-PART RIG & SYNC
	private static String paletteFor(Profile pr) {
		if (pr.shinyOwned && pr.shinyOn) return "sh";
		if (pr.cosmetic >= 1 && pr.cosmetic <= 4 && (pr.ownedCosmetics & (1 << pr.cosmetic)) != 0) return "c" + pr.cosmetic;
		return "std";
	}

	private static int roleId(String role) {
		return switch (role) {
			case "hull"    -> 1;
			case "jaw"     -> 2;
			case "sails"   -> 3;
			case "cannons" -> 4;
			case "wake"    -> 5;
			default -> 0;
		};
	}

	private static void spawnRigParts(ServerLevel sl, Entity host, Map<String, UUID> out, float scale, String pal, int stateBits) {
		if (host == null) return;
		spawnRigPartsAt(sl, host, host.getX(), host.getY() + 1.28, host.getZ(), host.getYRot(), out, scale, pal, stateBits);
	}

	private static void spawnRigPartsAt(ServerLevel sl, Entity host, double x, double y, double z, float yaw, Map<String, UUID> out, float scale, String pal, int stateBits) {
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
			if (d == null) continue;
			d.setPos(x, y, z);
			d.setYRot(yaw); d.setXRot(0f);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setPosRotInterpolationDuration(2);
			d.addTag("bm.maw_part");
			d.addTag("bm.maw_" + role);
			if (host != null) d.addTag("bm.mawo_" + host.getId());
			setSyncedItem(d, "bm:maw_" + role + "_" + pal, roleId(role), stateBits);
			((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
			sl.addFreshEntity(d);
			out.put(role, d.getUUID());
		}
	}

	private static void setSyncedItem(Display.ItemDisplay d, String modelId, int role, int stateBits) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(modelId));
		CompoundTag cd = new CompoundTag();
		cd.putInt("maw", role);
		cd.putInt("st", stateBits);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		d.setItemStack(it);
	}

	private static void syncRigItems(ServerLevel sl, Map<String, UUID> parts, String pal, int stateBits) {
		for (String role : PART_ROLES) {
			UUID id = parts.get(role);
			if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
				setSyncedItem(d, "bm:maw_" + role + "_" + pal, roleId(role), stateBits);
			}
		}
	}

	private static void discardParts(MinecraftServer s, Map<String, UUID> parts) {
		if (s == null) return;
		for (UUID id : parts.values()) {
			for (ServerLevel lv : s.getAllLevels()) {
				Entity e = lv.getEntity(id);
				if (e != null) { e.discard(); break; }
			}
		}
		parts.clear();
	}

	private static void ensureHitbox(ServerLevel sl, Wolf w, boolean wild) {
		String tag = wild ? "bm.mawwild_hit" : "bm.mawhit";
		for (Entity p : w.getPassengers()) if (p.entityTags().contains(tag)) return;
		Interaction hit = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.EVENT);
		if (hit == null) return;
		hit.setWidth(1.85f);
		hit.setHeight(2.35f);
		hit.setResponse(true);
		hit.addTag(tag);
		hit.setPos(w.getX(), w.getY(), w.getZ());
		sl.addFreshEntity(hit);
		hit.startRiding(w, true, true);
	}

	/** Called every tick by Glue.beforeSend so the 5 ghost-ship parts glide smoothly with the host. */
	public static void syncParts(ServerLevel level) {
		// 1. Owned pets & room hosts
		for (var entry : PETS.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Wolf w) || !w.isAlive()) continue;
			PetState ps = entry.getValue();
			float wantScale = ps.roomHome ? 1.30f : (of(ps.owner).galleon ? 3.15f : 1.45f);
			if (Math.abs(wantScale - ps.curScale) > 0.01f) {
				ps.curScale = wantScale;
				for (UUID pid : ps.parts.values()) {
					if (level.getEntity(pid) instanceof Display.ItemDisplay d) {
						((DisplayAccess) d).bm$setInterpolation(8);
						((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(wantScale, wantScale, wantScale), new Quaternionf()));
					}
				}
			}
			double targetH = ps.sailing ? 1.45 : (w.isOrderedToSit() ? (wantScale > 2f ? 1.65 : 0.88) : (wantScale > 2f ? 2.25 : 1.28));
			ps.height += Math.clamp(targetH - ps.height, -0.04, 0.04);

			float targetYaw = w.getYRot();
			if (!ps.sailing) {
				LivingEntity tgt = w.getTarget();
				if (tgt != null && tgt.isAlive()) targetYaw = yawToward(w.position(), tgt.position());
				else if (w.getOwner() != null && w.distanceTo(w.getOwner()) <= 16 && w.getDeltaMovement().horizontalDistanceSqr() < 0.002) {
					targetYaw = yawToward(w.position(), w.getOwner().position());
				}
			}
			ps.yaw = ps.sailing ? w.getYRot() : Mth.approachDegrees(ps.yaw, targetYaw, 12f);
			placePartsAt(level, ps.parts, w.getX(), w.getY(), w.getZ(), ps.height, ps.yaw, ps.curScale);
		}
		// 2. Wild encounters
		for (WildEncounter we : WILD.values()) {
			if (we.level != level) continue;
			placePartsAt(level, we.parts, we.anchor.x, we.anchor.y, we.anchor.z, 1.75, we.yaw, 2.20f);
		}
	}

	private static void placePartsAt(ServerLevel lv, Map<String, UUID> parts, double hx, double hy, double hz, double baseH, float yaw, float scale) {
		double rad = Math.toRadians(yaw);
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		double u = scale / 16.0;
		for (var pe : parts.entrySet()) {
			if (!(lv.getEntity(pe.getValue()) instanceof Display.ItemDisplay d)) continue;
			double localU = baseH, localF = 0;
			switch (pe.getKey()) {
				case "jaw"   -> { localU = baseH - 0.5 * u; localF = 4.6 * u; } // hinged right under bow prow!
				case "sails" -> { localU = baseH + 1.4 * u; localF = 0.0; }
				case "wake"  -> { localU = baseH - 4.2 * u; localF = 0.0; }
				default -> {}
			}
			d.setPos(hx + fx * localF, hy + localU, hz + fz * localF);
			d.setYRot(yaw);
			d.setXRot(0f);
		}
	}

	private static boolean isNearWater(ServerLevel sl, BlockPos pos) {
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				for (int dy = -2; dy <= 1; dy++) {
					if (sl.getFluidState(pos.offset(dx, dy, dz)).is(net.minecraft.tags.FluidTags.WATER)) return true;
				}
			}
		}
		return false;
	}

	private static void boardHelm(ServerPlayer p, Wolf w, PetState ps) {
		if (!(w.level() instanceof ServerLevel sl)) return;
		// Temporarily remove the Interaction passenger so the captain can ride cleanly
		for (Entity pass : List.copyOf(w.getPassengers())) {
			if (pass instanceof Interaction) pass.discard();
		}
		w.setOrderedToSit(false);
		w.setInSittingPose(false);
		w.getNavigation().stop();
		ps.sailing = true;
		ps.deckCrew.clear();
		// Gather up to 3 other active followers to sail aboard the Galleon's deck!
		for (TamableAnimal ally : Crew.mine(p, 48)) {
			if (ally == w || !ally.isAlive() || ally.isOrderedToSit() || ally.isPassenger()) continue;
			ps.deckCrew.add(ally.getUUID());
			if (ps.deckCrew.size() >= 3) break;
		}
		p.startRiding(w, true, true);
		sl.playSound(null, w.blockPosition(), SoundEvents.BOAT_PADDLE_WATER, SoundSource.PLAYERS, 1.0f, 0.75f);
		String crewMsg = ps.deckCrew.isEmpty() ? "" : " (" + ps.deckCrew.size() + " crew aboard deck!)";
		p.sendOverlayMessage(Component.literal("At the helm of The Cerulean Maw!" + crewMsg + "  WASD to sail · Shift to dismount.").withColor(COLOR));
	}

	private static void releaseDeckCrew(ServerLevel sl, PetState ps) {
		if (ps == null || ps.deckCrew.isEmpty()) return;
		for (UUID id : ps.deckCrew) {
			Entity e = sl.getEntity(id);
			if (e instanceof TamableAnimal f) {
				f.setNoGravity(false);
				f.resetFallDistance();
			}
		}
		ps.deckCrew.clear();
	}

	private static void tickSailing(ServerLevel sl, ServerPlayer p, Wolf w, PetState ps, Profile pr) {
		var in = p.getLastClientInput();
		w.getNavigation().stop();
		w.setOrderedToSit(false);
		w.setInSittingPose(false);
		w.resetFallDistance();
		p.resetFallDistance();
		w.setNoGravity(true);

		float yaw = p.getYRot();
		w.setYRot(yaw); w.yBodyRot = yaw; w.setYHeadRot(yaw); w.yRotO = yaw;

		double z = (in.forward() ? 1.0 : 0.0) - (in.backward() ? 0.55 : 0.0);
		double x = (in.left() ? 0.55 : 0.0) - (in.right() ? 0.55 : 0.0);
		double rad = Math.toRadians(yaw);
		Vec3 horiz = new Vec3(-Math.sin(rad) * z + Math.cos(rad) * x, 0, Math.cos(rad) * z + Math.sin(rad) * x);
		boolean overWater = isNearWater(sl, w.blockPosition());
		double spd = overWater ? (in.sprint() ? 0.62 : 0.44) : 0.28;
		if (horiz.lengthSqr() > 1e-4) horiz = horiz.normalize().scale(spd);

		// Buoyancy lock smoothly at water surface (or hover lightly just above ground when beaching!)
		BlockPos bp = w.blockPosition();
		double targetY = w.getY();
		boolean foundWater = false;
		for (int dy = 2; dy >= -2; dy--) {
			BlockPos check = bp.above(dy);
			if (sl.getFluidState(check).is(net.minecraft.tags.FluidTags.WATER) && !sl.getFluidState(check.above()).is(net.minecraft.tags.FluidTags.WATER)) {
				targetY = check.getY() + 0.85;
				foundWater = true;
				break;
			}
		}
		double vy = foundWater ? Math.clamp((targetY - w.getY()) * 0.22, -0.18, 0.22)
			: (in.jump() ? 0.14 : (sl.getBlockState(bp.below()).isAir() ? -0.10 : 0.0));

		Vec3 cur = w.getDeltaMovement();
		w.setDeltaMovement(cur.x * 0.45 + horiz.x * 0.55, vy, cur.z * 0.45 + horiz.z * 0.55);
		w.syncVelocity = true;
		w.needsSync = true;

		// Keep up to 3 active followers standing proudly on the Galleon's deck seats!
		// Deck positions in ship-local frame (port rail, starboard rail, foredeck):
		double[][] seats = { { -1.55, 1.35, -0.35 }, { 1.55, 1.35, -0.35 }, { 0.0, 1.45, 2.05 } };
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		double rx = Math.cos(rad),  rz = Math.sin(rad);
		int slot = 0;
		for (var it = ps.deckCrew.iterator(); it.hasNext(); ) {
			Entity ce = sl.getEntity(it.next());
			if (!(ce instanceof TamableAnimal ally) || !ally.isAlive() || ally.isRemoved() || ally.isOrderedToSit()) {
				it.remove();
				continue;
			}
			double[] off = seats[Math.min(slot++, seats.length - 1)];
			double sx = w.getX() + rx * off[0] + fx * off[2];
			double sy = w.getY() + off[1];
			double sz = w.getZ() + rz * off[0] + fz * off[2];
			ally.setNoGravity(true);
			ally.resetFallDistance();
			ally.getNavigation().stop();
			ally.setPos(sx, sy, sz);
			ally.setDeltaMovement(w.getDeltaMovement());
			ally.setYRot(yaw); ally.yBodyRot = yaw; ally.setYHeadRot(yaw);
			ally.syncVelocity = true;
		}

		// Foaming ocean spray & glacial wake while cruising!
		if (pr.particles && horiz.lengthSqr() > 0.01 && ps.tick % 2 == 0) {
			double bx = w.getX() - fx * 3.1, bz = w.getZ() - fz * 3.1;
			sl.sendParticles(ParticleTypes.SPLASH, bx, w.getY() + 0.3, bz, 8, 1.1, 0.25, 1.1, 0.12);
			sl.sendParticles(DUST_FROST, bx, w.getY() + 0.45, bz, 4, 1.0, 0.2, 1.0, 0.02);
		}
	}

	private static float yawToward(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
	}

	// ================================================================ MANDATORY TULLIUS WILD ENCOUNTER
	private static boolean hasTulliusOut(ServerPlayer p, double range) {
		if (!(p.level() instanceof ServerLevel sl)) return false;
		return !sl.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(range),
			f -> f.isAlive() && f.getOwner() == p && f.entityTags().contains("bm.tupet")).isEmpty();
	}

	private static boolean isColdOrOpenSea(ServerLevel sl, BlockPos pos) {
		var b = sl.getBiome(pos);
		if (b.is(Biomes.FROZEN_OCEAN) || b.is(Biomes.DEEP_FROZEN_OCEAN) || b.is(Biomes.COLD_OCEAN) || b.is(Biomes.DEEP_COLD_OCEAN)
			|| b.is(Biomes.SNOWY_BEACH) || b.is(Biomes.ICE_SPIKES) || b.is(Biomes.FROZEN_RIVER)) return true;
		// Also allow regular/deep oceans during rain or night!
		boolean nightOrRain = sl.isRaining() || (sl.getDefaultClockTime() % 24000L) >= 12500L;
		return nightOrRain && (b.is(Biomes.OCEAN) || b.is(Biomes.DEEP_OCEAN) || b.is(Biomes.LUKEWARM_OCEAN) || b.is(Biomes.DEEP_LUKEWARM_OCEAN));
	}

	public static boolean startWildEncounter(ServerPlayer p, boolean force) {
		if (!(p.level() instanceof ServerLevel sl)) return false;
		if (WILD.containsKey(p.getUUID())) return false;
		if (!force && (owns(p) || !hasTulliusOut(p, 32))) return false;
		double rad = Math.toRadians(p.getYRot());
		Vec3 at = p.position().add(-Math.sin(rad) * 20.0, 0.0, Math.cos(rad) * 20.0);
		BlockPos bp = BlockPos.containing(at);
		int surfY = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING, bp.getX(), bp.getZ());
		Vec3 anchor = new Vec3(at.x, Math.max(sl.getSeaLevel(), surfY) + 0.5, at.z);
		float yaw = yawToward(anchor, p.position());

		WildEncounter we = new WildEncounter(sl, p.getUUID(), anchor, yaw);
		spawnRigPartsAt(sl, null, anchor.x, anchor.y + 1.75, anchor.z, yaw, we.parts, 2.20f, "std", 0);
		Interaction hit = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.EVENT);
		if (hit != null) {
			hit.setWidth(3.2f); hit.setHeight(3.6f); hit.setResponse(true);
			hit.addTag("bm.mawwild_hit");
			hit.setPos(anchor.x, anchor.y, anchor.z);
			sl.addFreshEntity(hit);
			we.hitboxId = hit.getUUID();
		}
		WILD.put(p.getUUID(), we);
		WILD_COOLDOWN.put(p.getUUID(), sl.getGameTime() + 6000L);

		// Haunting ghostly foghorn + Tullius reaction!
		sl.playSound(null, BlockPos.containing(anchor), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.HOSTILE, 1.3f, 0.55f);
		sl.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.HOSTILE, 1.0f, 0.55f);
		sl.sendParticles(ParticleTypes.SNOWFLAKE, anchor.x, anchor.y + 2.0, anchor.z, 80, 2.8, 1.8, 2.8, 0.05);
		p.sendSystemMessage(Component.literal("A freezing foghorn echoes across the water... ").withColor(0x9AE4F8)
			.append(Component.literal("The Cerulean Maw").withStyle(s -> s.withBold(true)).withColor(COLOR))
			.append(Component.literal(" has surfaced nearby!").withColor(0x9AE4F8)));
		if (hasTulliusOut(p, 48)) {
			p.sendSystemMessage(Component.literal("Tullius: ").withStyle(s -> s.withBold(true)).withColor(0x72C8D0)
				.append(Component.literal("\"Wait... stop! That's the Cerulean Maw — my old flagship! She sailed out of the trench without me! Approach her helm with me at your side and hold steady!\"").withColor(0xE4F8FC)));
		} else {
			p.sendSystemMessage(Component.literal("The ghost ship won't answer a stranger — bring ").withColor(0xB8C8D8)
				.append(Component.literal("Tullius").withStyle(s -> s.withBold(true)).withColor(0x72C8D0))
				.append(Component.literal(" out to hail its helm!").withColor(0xB8C8D8)));
		}
		return true;
	}

	private static void handleWildClick(ServerPlayer p, Interaction ia) {
		WildEncounter we = WILD.get(p.getUUID());
		if (we == null || !ia.getUUID().equals(we.hitboxId)) {
			p.sendOverlayMessage(Component.literal("The ghost ship ignores your call.").withColor(0x9AE4F8));
			return;
		}
		if (!hasTulliusOut(p, 24)) {
			we.level.playSound(null, BlockPos.containing(we.anchor), SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundSource.HOSTILE, 1.0f, 0.6f);
			we.level.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.0, p.getZ(), 24, 0.8, 0.6, 0.8, 0.08);
			p.sendSystemMessage(Component.literal("The Cerulean Maw roars with freezing spray! ").withColor(0xFF907A)
				.append(Component.literal("Only its drowned captain ").withColor(0xC8D8E4))
				.append(Component.literal("Tullius").withStyle(s -> s.withBold(true)).withColor(0x72C8D0))
				.append(Component.literal(" can command this helm!").withColor(0xC8D8E4)));
			return;
		}
		if (we.stage == 0) {
			we.stage = 1;
			we.calmTicks = 0;
			syncRigItems(we.level, we.parts, "std", ST_CAST);
			we.level.playSound(null, BlockPos.containing(we.anchor), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 1.1f, 0.85f);
			p.sendSystemMessage(Component.literal("Tullius: ").withStyle(s -> s.withBold(true)).withColor(0x72C8D0)
				.append(Component.literal("\"Hold fast, captain! Her frozen crew is testing us — clear the spectral deckhands and she's ours!\"").withColor(0xE4F8FC)));
			for (int i = 0; i < 3; i++) {
				Drowned d = EntityTypes.DROWNED.create(we.level, EntitySpawnReason.EVENT);
				if (d == null) continue;
				double a = i * (Math.PI * 2.0 / 3.0);
				d.setPos(we.anchor.x + Math.cos(a) * 4.5, we.anchor.y + 0.5, we.anchor.z + Math.sin(a) * 4.5);
				d.setCustomName(Component.literal("Spectral Deckhand").withColor(COLOR));
				d.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 0));
				d.setTarget(p);
				we.level.addFreshEntity(d);
				we.deckhands.add(d.getUUID());
			}
		} else if (we.stage == 1) {
			p.sendOverlayMessage(Component.literal("Clear the Spectral Deckhands beside Tullius to claim the Maw!").withColor(COLOR));
		}
	}

	private static void cleanupWild(MinecraftServer s, WildEncounter we) {
		discardParts(s, we.parts);
		if (we.hitboxId != null) {
			Entity e = we.level.getEntity(we.hitboxId);
			if (e != null) e.discard();
		}
		for (UUID did : we.deckhands) {
			Entity e = we.level.getEntity(did);
			if (e != null) e.discard();
		}
	}

	// ================================================================ SERVER TICK
	private static void tick(MinecraftServer s) {
		globalTick++;
		// Full House pending call hook (bm.maw_call set by p282/call)
		for (ServerPlayer pl : s.getPlayerList().getPlayers()) {
			if (pl.entityTags().contains("bm.maw_call")) {
				pl.removeTag("bm.maw_call");
				if (!isOut(pl) && owns(pl)) {
					Duo.later(1, () -> { if (!isOut(pl) && !pl.isRemoved()) summonPet(pl); });
				}
			}
		}
		tickWild(s);
		tickPets(s);
		tickCannonballs();
		if (globalTick % 600 == 0) save();
	}

	private static void tickWild(MinecraftServer s) {
		// Natural rare spawn check every 5s for players on cold/frozen seas WITH Tullius out!
		if (globalTick % 100 == 43) {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				if (p.isSpectator() || !p.isAlive() || owns(p) || WILD.containsKey(p.getUUID())) continue;
				if (!(p.level() instanceof ServerLevel sl)) continue;
				long now = sl.getGameTime();
				if (now < WILD_COOLDOWN.getOrDefault(p.getUUID(), 0L)) continue;
				if (!hasTulliusOut(p, 32)) continue;
				if (!isColdOrOpenSea(sl, p.blockPosition())) continue;
				// ~12% roll every 5s on cold/frozen ocean with Tullius -> reliably findable within ~40s of sailing with Tullius!
				if (ThreadLocalRandom.current().nextInt(8) == 0) {
					startWildEncounter(p, false);
				}
			}
		}
		// Tick active wild encounters
		for (var it = WILD.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			WildEncounter we = e.getValue();
			ServerPlayer p = s.getPlayerList().getPlayer(we.player);
			we.tick++;
			if (p == null || !p.isAlive() || p.level() != we.level || p.position().distanceTo(we.anchor) > 96 || we.tick > 4800) {
				cleanupWild(s, we);
				it.remove();
				continue;
			}
			we.yaw = Mth.approachDegrees(we.yaw, yawToward(we.anchor, p.position()), 4f);
			if (we.tick % 8 == 0) {
				we.level.sendParticles(ParticleTypes.SNOWFLAKE, we.anchor.x, we.anchor.y + 1.6, we.anchor.z, 10, 2.2, 1.4, 2.2, 0.02);
				we.level.sendParticles(DUST_FROST, we.anchor.x, we.anchor.y + 0.8, we.anchor.z, 8, 2.0, 0.5, 2.0, 0.02);
			}
			if (we.stage == 1) {
				boolean anyAlive = false;
				for (UUID did : we.deckhands) {
					if (we.level.getEntity(did) instanceof LivingEntity le && le.isAlive()) { anyAlive = true; break; }
				}
				if (!anyAlive) {
					if (!hasTulliusOut(p, 36)) {
						if (we.tick % 40 == 0) p.sendOverlayMessage(Component.literal("Keep Tullius beside you to claim The Cerulean Maw!").withColor(0x72C8D0));
					} else {
						we.calmTicks++;
						if (we.calmTicks >= 25) {
							we.level.sendParticles(ParticleTypes.END_ROD, we.anchor.x, we.anchor.y + 2.0, we.anchor.z, 55, 2.0, 1.6, 2.0, 0.08);
							we.level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.0f);
							p.sendSystemMessage(Component.literal("Tullius: ").withStyle(s2 -> s2.withBold(true)).withColor(0x72C8D0)
								.append(Component.literal("\"Ha! She still knows my hand on the wheel. Take her helm, captain — the frozen seas sail with us now!\"").withColor(0xE4F8FC)));
							cleanupWild(s, we);
							it.remove();
							grantTo(p, true);
						}
					}
				}
			}
		}
	}

	private static void tickPets(MinecraftServer s) {
		List<ServerPlayer> across = new ArrayList<>();
		for (var it = PETS.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			PetState ps = e.getValue();
			Wolf w = null;
			ServerLevel sl = null;
			for (ServerLevel lv : s.getAllLevels()) {
				if (lv.getEntity(e.getKey()) instanceof Wolf found) { w = found; sl = lv; break; }
			}
			if (w == null || !w.isAlive() || w.isRemoved()) {
				discardParts(s, ps.parts);
				it.remove();
				if (!ps.roomHome) {
					ServerPlayer left = s.getPlayerList().getPlayer(ps.owner);
					if (left != null && left.isAlive() && !KeepUp.isRealDeath(w)) {
						KeepUp.fellBehind(left, KEY, "The Cerulean Maw", COLOR);
					}
				}
				continue;
			}
			ps.tick++;
			if (ps.roomHome) {
				if (ps.tick % 20 == 0) {
					w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
					ensureHitbox(sl, w, false);
					ps.pal = paletteFor(of(ps.owner));
				}
				if (ps.happyAnim > 0) ps.happyAnim--;
				int stBits = ST_SIT | (ps.happyAnim > 0 ? ST_HAPPY : 0);
				if (stBits != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal)) {
					ps.lastSyncedState = stBits; ps.lastSyncedPal = ps.pal;
					syncRigItems(sl, ps.parts, ps.pal, stBits);
				}
				continue;
			}

			ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);
			if (owner == null || !owner.isAlive() || owner.isRemoved()) {
				discardParts(s, ps.parts); Crew.release(w); w.discard(); it.remove(); continue;
			}
			Profile pr = of(owner);
			ps.pal = paletteFor(pr);
			ps.walking = !w.isOrderedToSit() && w.getDeltaMovement().horizontalDistanceSqr() > 0.002;
			if (ps.atkAnim > 0) ps.atkAnim--;
			if (ps.castAnim > 0) ps.castAnim--;
			if (ps.happyAnim > 0) ps.happyAnim--;
			if (ps.chompCd > 0) ps.chompCd--;
			if (ps.volleyCd > 0) ps.volleyCd--;
			if (ps.wakeCd > 0) ps.wakeCd--;
			if (ps.anchorCd > 0) ps.anchorCd--;
			if (ps.swallowCd > 0) ps.swallowCd--;
			if (ps.swallowTick > 0) tickSwallow(sl, owner, w, ps);

			if (ps.tick % 20 == 0 && owner.level() != w.level() && !w.isOrderedToSit()) { across.add(owner); continue; }
			if (ps.tick % 20 == 0 && !ps.sailing && !w.isOrderedToSit() && !w.isPassenger() && owner.level() == sl) {
				double d2 = owner.distanceToSqr(w);
				if (d2 > 96 * 96) {
					discardParts(s, ps.parts); Crew.release(w); w.discard(); it.remove();
					KeepUp.fellBehind(owner, KEY, "The Cerulean Maw", COLOR);
					continue;
				}
				if (d2 > 30 * 30 && (KeepUp.enabled(owner) || pr.keepUp) && KeepUp.onSafeGround(owner)) {
					Vec3 sp = spawnSpot(owner);
					w.teleportTo(sp.x, sp.y, sp.z);
				}
			}

			// 8.3g: Open-sea Galleon sailing with Captain + up to 3 active followers on deck!
			if (ps.sailing) {
				if (owner.getVehicle() != w) {
					ps.sailing = false;
					w.setNoGravity(false);
					releaseDeckCrew(sl, ps);
					ensureHitbox(sl, w, false);
				} else {
					tickSailing(sl, owner, w, ps, pr);
				}
			}

			if (ps.tick % 20 == 0) {
				w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				w.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 1200, 0, false, false, false));
				w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0, false, false, false));
				if (!ps.sailing) ensureHitbox(sl, w, false);
				if (w.getHealth() < w.getMaxHealth()) w.heal(w.getTarget() == null ? 4.0f : 1.5f);

				// High Seas Aura — Dolphin's Grace + Water Breathing when sailing/swimming near the Maw!
				if (owner.distanceTo(w) <= 18 && (owner.isInWater() || sl.isRaining())) {
					owner.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0, true, false, true));
					owner.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, true));
				}

				Bonds.Memo bm = Bonds.of(owner.getUUID(), KEY);
				Bonds.noteMet(s, bm);
				if (ps.tick % 1200 == 0) {
					bm.minutesTogether++;
					int before = Roster.bondLevel(bm.pts);
					Bonds.gain(owner.getUUID(), KEY, 8); Bonds.touch();
					int after = Roster.bondLevel(bm.pts);
					if (after > before) owner.sendSystemMessage(Component.literal("Your bond with The Cerulean Maw is now level " + after + ".").withColor(COLOR));
				}
			}

			// Ambient frost wake particles (respects Particles setting)
			if (pr.particles && ps.tick % 8 == 0) {
				if (pr.auraOwned && pr.auraOn) {
					sl.sendParticles(ParticleTypes.SNOWFLAKE, w.getX(), w.getY() + 1.1, w.getZ(), 4, 0.9, 0.5, 0.9, 0.02);
					sl.sendParticles(DUST_FROST, w.getX(), w.getY() + 0.6, w.getZ(), 3, 0.8, 0.2, 0.8, 0.01);
				} else if (ps.tick % 16 == 0) {
					sl.sendParticles(ParticleTypes.SNOWFLAKE, w.getX(), w.getY() + 0.9, w.getZ(), 2, 0.6, 0.3, 0.6, 0.01);
				}
			}

			// Combat (obeys Aggressive / Neutral / Passive!)
			int fmode = Math.clamp(ChaosGem.score(s, owner, "bm.fmode"), 0, 2);
			ChaosGem.setScore(s, w, "bm.fmode", fmode);
			if (!w.isOrderedToSit() && fmode != 2) {
				tickCombat(sl, owner, w, ps, fmode);
			} else if (w.getTarget() != null) {
				w.setTarget(null);
			}

			// Ambient & Tullius/Leo banter
			if (!pr.quiet && --ps.chatterCd <= 0) {
				ps.chatterCd = 900 + ThreadLocalRandom.current().nextInt(700);
				if (w.getTarget() == null && owner.distanceTo(w) <= 18 && !Chatter.hushed(owner)) {
					if (hasTulliusOut(owner, 18) && ThreadLocalRandom.current().nextInt(2) == 0) {
						owner.sendSystemMessage(Component.literal(TULLIUS_BANTER[ThreadLocalRandom.current().nextInt(TULLIUS_BANTER.length)]).withColor(0x98E4EC));
					} else if (ThreadLocalRandom.current().nextInt(3) == 0 && Crew.mine(owner, 18).stream().anyMatch(f -> f.entityTags().contains("bm.lepet"))) {
						owner.sendSystemMessage(Component.literal(LEO_BANTER[ThreadLocalRandom.current().nextInt(LEO_BANTER.length)]).withColor(0x88C8FF));
					} else {
						Speech.say(w, KEY, "The Cerulean Maw", COLOR, IDLE_QUIPS[ThreadLocalRandom.current().nextInt(IDLE_QUIPS.length)], owner, Chatter.Kind.IDLE);
					}
				}
			}

			int stBits = (w.isOrderedToSit() ? ST_SIT : 0)
				| (ps.walking ? ST_WALK : 0)
				| (ps.atkAnim > 0 ? ST_ATK : 0)
				| (ps.happyAnim > 0 ? ST_HAPPY : 0)
				| (ps.castAnim > 0 ? ST_CAST : 0);
			if (stBits != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal)) {
				ps.lastSyncedState = stBits; ps.lastSyncedPal = ps.pal;
				syncRigItems(sl, ps.parts, ps.pal, stBits);
			}
		}
		for (ServerPlayer ap : across) {
			dismissAllFor(ap);
			if (ap.isAlive() && !ap.isSpectator()) summonPet(ap);
		}
	}

	private static void tickSwallow(ServerLevel sl, ServerPlayer owner, Wolf w, PetState ps) {
		ps.swallowTick--;
		Entity ent = ps.swallowedId != null ? sl.getEntity(ps.swallowedId) : null;
		if (!(ent instanceof LivingEntity prey) || !prey.isAlive() || prey.isRemoved()) {
			ps.swallowedId = null;
			ps.swallowTick = 0;
			return;
		}
		double rad = Math.toRadians(ps.yaw);
		Vec3 mouth = w.position().add(-Math.sin(rad) * 0.9, 0.55, Math.cos(rad) * 0.9);
		if (ps.swallowTick > 0) {
			// Hold prey inside the ship's prow jaws while chomping!
			prey.teleportTo(mouth.x, mouth.y, mouth.z);
			prey.setDeltaMovement(Vec3.ZERO);
			prey.resetFallDistance();
			if (ps.swallowTick % 7 == 0) {
				sl.playSound(null, w.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.95f, 0.62f);
				sl.sendParticles(ParticleTypes.SPLASH, mouth.x, mouth.y + 0.35, mouth.z, 12, 0.45, 0.35, 0.45, 0.14);
				sl.sendParticles(ParticleTypes.SNOWFLAKE, mouth.x, mouth.y + 0.35, mouth.z, 8, 0.4, 0.3, 0.4, 0.06);
				HeroArts.dealFairDamage(sl, owner, prey, 9.0f, 9.0f);
			}
		} else {
			// Spit out battered remains with a frothy sea-foam burp!
			Vec3 spit = new Vec3(-Math.sin(rad), 0, Math.cos(rad)).scale(1.15).add(0, 0.48, 0);
			prey.setDeltaMovement(spit);
			HeroArts.dealFairDamage(sl, owner, prey, 12.0f, 10.0f);
			sl.playSound(null, w.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 0.95f, 0.60f);
			sl.playSound(null, w.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.9f, 0.85f);
			sl.sendParticles(ParticleTypes.SPLASH, mouth.x, mouth.y + 0.5, mouth.z, 34, 0.7, 0.5, 0.7, 0.25);
			sl.sendParticles(DUST_FROST, mouth.x, mouth.y + 0.5, mouth.z, 22, 0.6, 0.4, 0.6, 0.04);
			if (!prey.isAlive()) { Bonds.gain(owner.getUUID(), KEY, 5); Bonds.touch(); }
			ps.swallowedId = null;
		}
	}

	// ================================================================ TIER III LEGENDARY COMBAT
	private static void tickCombat(ServerLevel sl, ServerPlayer owner, Wolf w, PetState ps, int fmode) {
		LivingEntity tgt = w.getTarget();
		if (tgt != null && (!tgt.isAlive() || tgt.level() != sl || tgt.distanceTo(w) > 28 || Foes.spared(tgt, owner))) {
			w.setTarget(null); tgt = null;
		}
		if (tgt == null && ps.tick % 10 == 0) {
			LivingEntity cand = (owner.tickCount - owner.getLastHurtMobTimestamp() <= 160) ? owner.getLastHurtMob() : null;
			if (cand != null && (!cand.isAlive() || cand.level() != sl || cand.distanceTo(owner) > 24 || Foes.spared(cand, owner))) cand = null;
			if (cand == null && (owner.tickCount - owner.getLastHurtByMobTimestamp() <= 160)) {
				LivingEntity h = owner.getLastHurtByMob();
				if (h != null && h.isAlive() && h.level() == sl && h.distanceTo(owner) <= 24 && !Foes.spared(h, owner)) cand = h;
			}
			if (cand == null && fmode == 0) {
				for (Mob m : sl.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(18),
					m -> m.isAlive() && !Foes.spared(m, owner) && (m.getTarget() == owner
						|| net.blackmarket.companion.gear.Kit.hostile(m)
						|| (m.getTarget() instanceof TamableAnimal ta && ta.getOwner() == owner)))) {
					cand = m; break;
				}
			}
			if (cand != null) { w.setTarget(cand); tgt = cand; }
		}
		if (tgt == null) return;
		double dist = w.distanceTo(tgt);
		boolean boss = HeroArts.isBoss(tgt);

		// 0. 8.3i: MAW DASH & SWALLOW WHOLE! Lunges onto a mob with prow jaws wide open, swallowing non-bosses whole inside the hull!
		if (ps.swallowTick <= 0 && ps.swallowCd <= 0 && dist >= 2.5 && dist <= 13.0) {
			ps.swallowCd = 200; // 10s
			ps.atkAnim = 34;
			ps.castAnim = 34;
			Vec3 dashDir = tgt.position().subtract(w.position()).multiply(1, 0, 1);
			if (dashDir.lengthSqr() > 0.01) {
				Vec3 snap = tgt.position().subtract(dashDir.normalize().scale(1.2));
				w.getNavigation().stop();
				w.teleportTo(snap.x, Math.max(w.getY(), tgt.getY()), snap.z);
				ps.yaw = (float) Math.toDegrees(Math.atan2(-dashDir.x, dashDir.z));
			}
			sl.playSound(null, w.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 1.0f, 0.58f);
			sl.playSound(null, w.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.95f, 0.72f);
			sl.sendParticles(ParticleTypes.SPLASH, tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 36, 0.9, 0.6, 0.9, 0.22);
			sl.sendParticles(DUST_FROST, tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 24, 0.8, 0.5, 0.8, 0.04);
			if (!boss) {
				ps.swallowedId = tgt.getUUID();
				ps.swallowTick = 30;
				tgt.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 4, false, true, true));
				HeroArts.dealFairDamage(sl, owner, tgt, 14.0f, 12.0f);
			} else {
				HeroArts.dealFairDamage(sl, owner, tgt, 20.0f, 14.5f);
			}
			return;
		}

		// 1. 8.3i: SWINGING CHAINED ANCHOR LAUNCH! Swings and hurls a spectral anchor on a glowing ice chain!
		if (ps.anchorCd <= 0 && dist >= 4.5 && dist <= 16.0) {
			ps.anchorCd = 135; // ~6.75s
			ps.atkAnim = 24;
			final LivingEntity aimTgt = tgt;
			sl.playSound(null, w.blockPosition(), SoundEvents.IRON_GOLEM_ATTACK, SoundSource.PLAYERS, 0.9f, 0.68f);
			sl.playSound(null, w.blockPosition(), SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 0.95f, 0.65f);
			Vec3 start = w.position().add(0, 1.35, 0);
			Vec3 end = aimTgt.position().add(0, aimTgt.getBbHeight() * 0.5, 0);
			Display.ItemDisplay anc = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
			if (anc != null) {
				anc.setPos(start.x, start.y, start.z);
				anc.setItemTransform(ItemDisplayContext.FIXED);
				anc.setPosRotInterpolationDuration(2);
				anc.addTag("bm.cm_proj");
				ItemStack st = new ItemStack(Items.PAPER);
				st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "maw_cannonball"));
				anc.setItemStack(st);
				((DisplayAccess) anc).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(1.35f, 1.35f, 1.35f), new Quaternionf()));
				((DisplayAccess) anc).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
				sl.addFreshEntity(anc);
				for (int step = 1; step <= 8; step++) {
					final int fStep = step;
					Duo.later(step, () -> {
						if (anc.isRemoved() || !w.isAlive() || w.level() != sl) return;
						Vec3 curEnd = aimTgt.isAlive() ? aimTgt.position().add(0, aimTgt.getBbHeight() * 0.5, 0) : end;
						Vec3 shipOrigin = w.position().add(0, 1.35, 0);
						double u = fStep / 8.0;
						Vec3 pos = shipOrigin.lerp(curEnd, u).add(0, Math.sin(u * Math.PI) * 1.1, 0);
						anc.setPos(pos.x, pos.y, pos.z);
						anc.setYRot(fStep * 48f);
						for (int c = 1; c <= 5; c++) {
							Vec3 cp = shipOrigin.lerp(pos, c / 6.0);
							sl.sendParticles(DUST_FROST, cp.x, cp.y, cp.z, 1, 0.04, 0.04, 0.04, 0);
						}
						if (fStep == 8) {
							sl.playSound(null, BlockPos.containing(pos), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.75f, 0.78f);
							sl.sendParticles(ParticleTypes.SNOWFLAKE, pos.x, pos.y, pos.z, 26, 0.7, 0.5, 0.7, 0.12);
							sl.sendParticles(ParticleTypes.SPLASH, pos.x, pos.y, pos.z, 24, 0.7, 0.5, 0.7, 0.16);
							for (LivingEntity f : HeroArts.eligibleFoes(owner, w, sl, pos, 3.6)) {
								HeroArts.dealFairDamage(sl, owner, f, 18.0f, 13.0f);
								if (!HeroArts.isBoss(f)) {
									f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 2));
									Vec3 pull = w.position().subtract(f.position()).multiply(1, 0, 1);
									if (pull.lengthSqr() > 0.25) f.setDeltaMovement(pull.normalize().scale(0.72).add(0, 0.28, 0));
								}
							}
							anc.discard();
						}
					});
				}
			}
		}

		// 2. Ice-Jaw Chomp (close/mid-range bite!)
		if (dist <= 4.6 && ps.chompCd <= 0) {
			ps.chompCd = 42;
			ps.atkAnim = 18;
			int bondBonus = Math.min(6, Roster.bondLevel(Bonds.of(owner.getUUID(), KEY).pts) / 15);
			HeroArts.dealFairDamage(sl, owner, tgt, 15.0f + bondBonus, 14.0f);
			if (!boss) tgt.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1));
			Vec3 mid = w.position().lerp(tgt.position(), 0.55).add(0, 1.0, 0);
			sl.sendParticles(ParticleTypes.SNOWFLAKE, mid.x, mid.y, mid.z, 22, 0.5, 0.4, 0.5, 0.08);
			sl.sendParticles(DUST_FROST, mid.x, mid.y, mid.z, 14, 0.5, 0.3, 0.5, 0.03);
			sl.playSound(null, BlockPos.containing(mid), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 0.95f, 0.72f);
			sl.playSound(null, BlockPos.containing(mid), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.6f, 1.35f);
			if (!tgt.isAlive()) { Bonds.gain(owner.getUUID(), KEY, 4); Bonds.touch(); }
		}

		// 2. Spectral Broadside Volley (choreographed 4-cannon ghost-fire salvo!)
		if (dist >= 4.0 && dist <= 18.0 && ps.volleyCd <= 0) {
			ps.volleyCd = 180; // 9s
			ps.castAnim = 24;
			final LivingEntity aimTgt = tgt;
			sl.playSound(null, w.blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.55f, 1.35f);
			for (int i = 0; i < 4; i++) {
				final int idx = i;
				Duo.later(i * 4, () -> {
					if (!w.isAlive() || !aimTgt.isAlive() || w.level() != sl) return;
					double side = (idx % 2 == 0) ? 1.15 : -1.15;
					double rad = Math.toRadians(ps.yaw);
					Vec3 start = w.position().add(Math.cos(rad) * side, 1.25, Math.sin(rad) * side);
					Vec3 aim = aimTgt.position().add(0, aimTgt.getBbHeight() * 0.5, 0);
					Vec3 vel = aim.subtract(start).normalize().scale(0.95);
					Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
					if (d == null) return;
					d.setPos(start.x, start.y, start.z);
					d.setItemTransform(ItemDisplayContext.FIXED);
					ItemStack is = new ItemStack(Items.PAPER);
					is.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "maw_cannonball"));
					d.setItemStack(is);
					((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.85f, 0.85f, 0.85f), new Quaternionf()));
					sl.addFreshEntity(d);
					BALLS.add(new Cannonball(sl, d, owner.getUUID(), w.getUUID(), start, vel, 10.5f));
					sl.sendParticles(DUST_FROST, start.x, start.y, start.z, 10, 0.2, 0.2, 0.2, 0.04);
					sl.playSound(null, BlockPos.containing(start), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.7f, 0.85f + idx * 0.08f);
				});
			}
		}

		// 3. Maelstrom Wake (Defense + Control — frost shield for player & crew + freezing whirlpool!)
		if (ps.wakeCd <= 0 && (owner.getHealth() < owner.getMaxHealth() * 0.85f || dist <= 8.5)) {
			ps.wakeCd = 380; // 19s
			ps.castAnim = 30;
			sl.playSound(null, w.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.75f, 1.35f);
			for (int i = 0; i < 28; i++) {
				double a = i * Math.PI * 2.0 / 28.0;
				sl.sendParticles(i % 2 == 0 ? DUST_FROST : DUST_DEEP, w.getX() + Math.cos(a) * 5.0, w.getY() + 0.6, w.getZ() + Math.sin(a) * 5.0, 1, 0, 0, 0, 0);
			}
			// Defense buff for player & all active followers nearby!
			owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 140, 0, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 140, 0, true, false, true));
			for (var ally : Crew.mine(owner, 14)) {
				ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 140, 0, true, false, true));
			}
			// Pull & chill regular nearby hostiles (fair vs bosses)
			for (Mob m : sl.getEntitiesOfClass(Mob.class, w.getBoundingBox().inflate(7.0),
				m -> m.isAlive() && net.blackmarket.companion.gear.Kit.hostile(m) && !Foes.spared(m, owner))) {
				if (!HeroArts.isBoss(m)) {
					Vec3 pull = w.position().subtract(m.position()).multiply(1, 0, 1).normalize().scale(0.55);
					m.setDeltaMovement(pull.x, 0.18, pull.z);
					m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
				} else {
					m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0));
				}
				HeroArts.dealFairDamage(sl, owner, m, 9.0f, 8.0f);
			}
		}
	}

	private static void tickCannonballs() {
		for (var it = BALLS.iterator(); it.hasNext(); ) {
			Cannonball b = it.next();
			b.life++;
			if (b.disp == null || b.disp.isRemoved() || b.life > 34) {
				if (b.disp != null && !b.disp.isRemoved()) b.disp.discard();
				it.remove();
				continue;
			}
			b.pos = b.pos.add(b.vel);
			b.disp.setPos(b.pos.x, b.pos.y, b.pos.z);
			b.lv.sendParticles(DUST_FROST, b.pos.x, b.pos.y, b.pos.z, 2, 0.12, 0.12, 0.12, 0.01);
			ServerPlayer owner = b.lv.getServer().getPlayerList().getPlayer(b.ownerId);
			Entity caster = b.lv.getEntity(b.casterId);
			boolean hit = !b.lv.getBlockState(BlockPos.containing(b.pos)).getCollisionShape(b.lv, BlockPos.containing(b.pos)).isEmpty();
			List<LivingEntity> foes = b.lv.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(b.pos, b.pos).inflate(1.35),
				le -> le.isAlive() && le != owner && le != caster && !(le instanceof TamableAnimal ta && owner != null && ta.getOwner() == owner)
					&& (owner == null || !Foes.spared(le, owner)));
			if (!foes.isEmpty() || hit) {
				for (LivingEntity foe : foes) {
					if (owner != null) HeroArts.dealFairDamage(b.lv, owner, foe, b.dmg, 8.0f);
					if (!HeroArts.isBoss(foe)) foe.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1));
				}
				b.lv.sendParticles(ParticleTypes.SNOWFLAKE, b.pos.x, b.pos.y, b.pos.z, 16, 0.5, 0.5, 0.5, 0.08);
				b.lv.playSound(null, BlockPos.containing(b.pos), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65f, 1.15f);
				b.disp.discard();
				it.remove();
			}
		}
	}

	// ================================================================ INTERACTIONS (SIT, PET, FEED)
	private static void toggleSit(ServerPlayer p, Wolf w) {
		boolean toSit = !w.isOrderedToSit();
		if (toSit && Duel.blockSit(w)) return;
		w.setOrderedToSit(toSit);
		w.setInSittingPose(toSit);
		w.getNavigation().stop();
		if (toSit) w.setTarget(null);
		p.sendOverlayMessage(Component.literal(toSit ? "The Cerulean Maw drops anchor." : "The Cerulean Maw weighs anchor and follows!").withColor(COLOR));
		if (p.level() instanceof ServerLevel sl) {
			sl.playSound(null, w.blockPosition(), toSit ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.IRON_DOOR_OPEN, SoundSource.PLAYERS, 0.8f, 0.72f);
		}
	}

	private static final Map<UUID, Integer> PETTED = new HashMap<>();

	private static void petShip(ServerPlayer p, Wolf w, PetState ps) {
		if (Life.now - PETTED.getOrDefault(w.getUUID(), -100) < 10) return;
		PETTED.put(w.getUUID(), Life.now);
		ps.happyAnim = 36;
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		m.pets++;
		if (p.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 2.1, w.getZ(), 5, 0.5, 0.4, 0.5, 0.02);
			sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.35f);
		}
		if (Life.now - m.lastPetGain > 600) {
			m.lastPetGain = Life.now;
			Bonds.gain(p.getUUID(), KEY, 1);
			Speech.note(p, w, Component.literal("+1 bond").withColor(0x80FF40));
		}
		Bonds.touch();
		Speech.say(w, KEY, "The Cerulean Maw", COLOR, "(a warm harbor bell hums deep inside its frozen hull)", p, Chatter.Kind.ANSWER);
	}

	private static void feedShip(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		long day = p.level().getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		if (m.lastFedDay == day) {
			ps.happyAnim = 24;
			Speech.say(w, KEY, "The Cerulean Maw", COLOR, "(its ice-jaw clicks contentedly — already full of cold offerings today)", p, Chatter.Kind.ANSWER);
			Speech.note(p, w, Component.literal("one meal a day").withColor(0xAAAAAA));
			return;
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastFedDay = day;
		of(p).lastFedDay = day; touch();
		ps.happyAnim = 42;
		w.heal(40.0f);
		int xp = 12;
		Bonds.gain(p.getUUID(), KEY, xp);
		Bonds.touch();
		if (p.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 2.1, w.getZ(), 6, 0.5, 0.4, 0.5, 0.02);
			sl.sendParticles(ParticleTypes.SNOWFLAKE, w.getX(), w.getY() + 1.5, w.getZ(), 18, 0.5, 0.4, 0.5, 0.05);
			sl.playSound(null, w.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 0.7f, 1.25f);
		}
		Speech.say(w, KEY, "The Cerulean Maw", COLOR, "(it snaps up the cold offering with a frosty rumble of delight)", p, Chatter.Kind.ANSWER);
		Speech.note(p, w, Component.literal("+" + xp + " bond").withColor(0xFFE066));
	}

	// ================================================================ MENUS & ACTIONS
	private static MutableComponent txt(String s, int col, boolean bold) {
		return Component.literal(s).withStyle(st -> st.withItalic(false).withBold(bold)).withColor(col);
	}

	private static ActionButton btn(Component lbl, String tip, int code, int w) {
		return new ActionButton(new CommonButtonData(lbl, tip.isEmpty() ? Optional.empty() : Optional.of(txt(tip, 0xAAAAAA, false)), w),
			Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + code))));
	}

	public static void openMenu(ServerPlayer p) {
		Profile pr = of(p);
		boolean out = isOut(p);
		Wolf w = findActivePet(p);
		int bond = Roster.bondLevel(Bonds.of(p.getUUID(), KEY).pts);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		String modeStr = fmode == 0 ? "Aggressive" : fmode == 1 ? "Neutral" : "Passive";

		List<DialogBody> body = List.of(
			new PlainMessage(txt("\u2605 LEGENDARY FOLLOWER", 0xFFB838, true).append(txt("  ·  Innate Tier IV  ·  Bond " + bond + "/100", 0xD8E8F4, false)), 320),
			new PlainMessage(txt("Tullius's living, frozen ghost ship. Commands Ice-Jaw Chomp, Spectral Broadside Volley, Maelstrom Wake (Frost Shield), and a High Seas Aura.", 0xB8DCE8, false), 320),
			new PlainMessage(txt("Status: ", 0xAAAAAA, false).append(txt(out ? (w != null && w.isOrderedToSit() ? "Anchored" : "Sailing with you") : "At rest in the deep", out ? 0x7AFF9A : 0xCCCCCC, true))
				.append(txt("   ·   Mode: ", 0xAAAAAA, false)).append(txt(modeStr, 0xFFE07A, true)), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		acts.add(btn(txt(out ? "Send Home" : "Raise Ship", out ? 0xFF987A : 0x7AFF9A, true), out ? "Return The Cerulean Maw to the depths" : "Summon The Cerulean Maw beside you", CODE_TOGGLE, 160));
		if (out) acts.add(btn(txt(w != null && w.isOrderedToSit() ? "Weigh Anchor" : "Drop Anchor (Sit)", 0x9AE4F8, true), "Toggle stay / follow", CODE_SIT, 160));
		acts.add(btn(txt("Size: " + (pr.galleon ? "Galleon (Full)" : "Companion"), pr.galleon ? 0x7AF0FF : 0xD8E8F4, true), "Toggle Full-Size Sailable Galleon vs Compact Companion Size", CODE_SIZE, 160));
		if (out && pr.galleon) acts.add(btn(txt("Board Helm (Sail)", 0xFFE07A, true), "Take the wheel & sail the open sea with up to 3 followers on deck!", CODE_SAIL, 160));
		acts.add(btn(txt("Wardrobe & Hulls", 0xFFE07A, true), "Shiny hull, heist liveries & frost aura", CODE_WARDROBE, 160));
		acts.add(btn(txt("Settings & Mode", 0xD8C8F4, true), "Combat mode, keep up, quiet & particles", CODE_SETTINGS, 160));
		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(txt("The Cerulean Maw", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of()),
			acts, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2
		)));
	}

	private static void openWardrobe(ServerPlayer p) {
		Profile pr = of(p);
		int coins = countGutterCoins(p);
		List<DialogBody> body = List.of(
			new PlainMessage(txt("Hull Liveries & Frost Aura  ·  Gutter Coins: " + coins, 0xFFE07A, false), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		if (pr.shinyOwned) {
			acts.add(btn(txt("Shiny (Abyssal Gold): " + (pr.shinyOn ? "ON" : "OFF"), pr.shinyOn ? 0xFFE066 : 0xB8B8C8, true), "Toggle Shiny Abyssal Midnight Gold hull", CODE_SHINY_TOG, 220));
		} else {
			acts.add(btn(txt("Unlock Shiny Hull (" + SHINY_COST + " Gutter Coins)", 0xFFE066, true), "Abyssal Midnight Gold hull & violet ghost fire", CODE_SHINY_BUY, 220));
		}
		for (int i = 0; i < COSM_NAMES.length; i++) {
			boolean unlocked = (i == 0) || ((pr.ownedCosmetics & (1 << i)) != 0);
			boolean active = !pr.shinyOn && pr.cosmetic == i;
			String lbl = unlocked ? ((active ? "\u2713 " : "") + COSM_NAMES[i]) : (COSM_NAMES[i] + " (" + COSM_COSTS[i] + " GC)");
			acts.add(btn(txt(lbl, COSM_COLS[i], active), unlocked ? "Equip this hull livery" : "Unlock with Gutter Coins", CODE_COSM_BASE + i, 220));
		}
		String auraLbl = pr.auraOwned ? ("Frost Mist Aura: " + (pr.auraOn ? "ON" : "OFF")) : ("Unlock Frost Mist Aura (" + AURA_COST + " GC)");
		acts.add(btn(txt(auraLbl, pr.auraOn ? 0x7AFFEC : 0x9AC8D8, pr.auraOn), "Swirling snowflake & frost-mist trail", CODE_AURA, 220));
		acts.add(btn(txt("\u00ab Back to Menu", 0xAAAAAA, false), "", CODE_MENU, 160));
		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(txt("The Cerulean Maw  \u00b7  Wardrobe", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of()),
			acts, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 1
		)));
	}

	private static void openSettings(ServerPlayer p) {
		Profile pr = of(p);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		List<ActionButton> acts = List.of(
			btn(txt((fmode == 0 ? "\u2713 " : "") + "Aggressive", 0xFF7A6A, fmode == 0), "Engage nearby hostiles automatically", CODE_MODE_AGG, 150),
			btn(txt((fmode == 1 ? "\u2713 " : "") + "Neutral", 0xFFE07A, fmode == 1), "Only fight targets you engage or that attack you", CODE_MODE_NEU, 150),
			btn(txt((fmode == 2 ? "\u2713 " : "") + "Passive", 0x8AE09A, fmode == 2), "Never attack", CODE_MODE_PAS, 150),
			btn(txt("Size: " + (pr.galleon ? "Galleon (Full)" : "Companion"), pr.galleon ? 0x7AF0FF : 0xD8E8F4, true), "Toggle Full-Size Sailable Galleon vs Companion size", CODE_SIZE, 150),
			btn(txt("Keep Up: " + (pr.keepUp ? "ON" : "OFF"), pr.keepUp ? 0x7AFF9A : 0xAAAAAA, true), "Teleport closer when far behind", CODE_KEEPUP, 150),
			btn(txt("Quiet Mode: " + (pr.quiet ? "ON" : "OFF"), pr.quiet ? 0xFFE07A : 0xAAAAAA, true), "Mute ambient chatter", CODE_QUIET, 150),
			btn(txt("Particles: " + (pr.particles ? "ON" : "OFF"), pr.particles ? 0x7AE8FF : 0xAAAAAA, true), "Toggle frost wake particles", CODE_PARTICLES, 150),
			btn(txt("\u00ab Back to Menu", 0xAAAAAA, false), "", CODE_MENU, 160)
		);
		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(txt("The Cerulean Maw  \u00b7  Settings", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, List.of(), List.of()),
			acts, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2
		)));
	}

	private static int countGutterCoins(ServerPlayer p) {
		int inv = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!st.isEmpty() && "gutter_coin".equals(ChaosGem.bmId(st))) inv += st.getCount();
		}
		int bank = Math.max(0, ChaosGem.score(p.level().getServer(), p, "bm.bk_gc"));
		return inv + bank;
	}

	private static boolean takeGutterCoins(ServerPlayer p, int cost) {
		if (countGutterCoins(p) < cost) return false;
		int left = cost;
		for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!st.isEmpty() && "gutter_coin".equals(ChaosGem.bmId(st))) {
				int take = Math.min(left, st.getCount());
				st.shrink(take);
				left -= take;
			}
		}
		if (left > 0) {
			int bank = Math.max(0, ChaosGem.score(p.level().getServer(), p, "bm.bk_gc"));
			ChaosGem.setScore(p.level().getServer(), p, "bm.bk_gc", Math.max(0, bank - left));
		}
		p.inventoryMenu.broadcastChanges();
		return true;
	}

	public static boolean handleAction(MinecraftServer s, ServerPlayer p, int code) {
		if (code < CODE_TOGGLE || code > CODE_SAIL) return false;
		Profile pr = of(p);
		switch (code) {
			case CODE_TOGGLE -> togglePet(p);
			case CODE_MENU -> openMenu(p);
			case CODE_SIT -> { Wolf w = findActivePet(p); if (w != null) toggleSit(p, w); }
			case CODE_SIZE -> {
				pr.galleon = !pr.galleon; touch();
				p.sendOverlayMessage(Component.literal("The Cerulean Maw size: " + (pr.galleon ? "Galleon (Full Size — sailable!)" : "Companion Size")).withColor(COLOR));
				openMenu(p);
			}
			case CODE_SAIL -> {
				Wolf w = findActivePet(p);
				PetState ps = w == null ? null : PETS.get(w.getUUID());
				if (w != null && ps != null) {
					pr.galleon = true; touch();
					boardHelm(p, w, ps);
				}
			}
			case CODE_HOME -> dismissAllFor(p);
			case CODE_BACK_PACK -> {
				if (pr.packed) { pr.packed = false; touch(); Life.give(p, makeSummonItem()); }
			}
			case CODE_SWAP -> {
				p.removeTag("bm.fhcard");
				dismissAllFor(p);
				ChaosGem.runAs(s, p, "function bm:p282/call");
			}
			case CODE_WARDROBE -> openWardrobe(p);
			case CODE_SETTINGS -> openSettings(p);
			case CODE_SHINY_BUY -> {
				if (takeGutterCoins(p, SHINY_COST)) { pr.shinyOwned = true; pr.shinyOn = true; touch(); p.sendOverlayMessage(Component.literal("Unlocked Shiny Abyssal Gold hull!").withColor(0xFFE066)); }
				else p.sendOverlayMessage(Component.literal("Need " + SHINY_COST + " Gutter Coins.").withColor(0xFF7060));
				openWardrobe(p);
			}
			case CODE_SHINY_TOG -> { pr.shinyOn = !pr.shinyOn; touch(); openWardrobe(p); }
			case CODE_AURA -> {
				if (!pr.auraOwned) {
					if (takeGutterCoins(p, AURA_COST)) { pr.auraOwned = true; pr.auraOn = true; touch(); }
					else p.sendOverlayMessage(Component.literal("Need " + AURA_COST + " Gutter Coins.").withColor(0xFF7060));
				} else { pr.auraOn = !pr.auraOn; touch(); }
				openWardrobe(p);
			}
			case CODE_QUIET -> { pr.quiet = !pr.quiet; touch(); openSettings(p); }
			case CODE_KEEPUP -> { pr.keepUp = !pr.keepUp; touch(); openSettings(p); }
			case CODE_PARTICLES -> { pr.particles = !pr.particles; touch(); openSettings(p); }
			case CODE_MODE_AGG -> { ChaosGem.setScore(s, p, "bm.fmode", 0); openSettings(p); }
			case CODE_MODE_NEU -> { ChaosGem.setScore(s, p, "bm.fmode", 1); openSettings(p); }
			case CODE_MODE_PAS -> { ChaosGem.setScore(s, p, "bm.fmode", 2); openSettings(p); }
			default -> {
				if (code >= CODE_COSM_BASE && code <= CODE_COSM_BASE + 4) {
					int idx = code - CODE_COSM_BASE;
					boolean unlocked = (idx == 0) || ((pr.ownedCosmetics & (1 << idx)) != 0);
					if (!unlocked) {
						if (takeGutterCoins(p, COSM_COSTS[idx])) {
							pr.ownedCosmetics |= (1 << idx);
							pr.cosmetic = idx; pr.shinyOn = false; touch();
						} else p.sendOverlayMessage(Component.literal("Need " + COSM_COSTS[idx] + " Gutter Coins.").withColor(0xFF7060));
					} else {
						pr.cosmetic = idx; pr.shinyOn = false; touch();
					}
					openWardrobe(p);
				}
			}
		}
		return true;
	}

	// ================================================================ ADMIN COMMAND (/bmcompanion maw ...)
	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		return Commands.literal("maw")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			.then(Commands.literal("encounter").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				boolean ok = startWildEncounter(p, true);
				ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Spawned wild Cerulean Maw encounter ahead!" : "Wild Cerulean Maw encounter already active."), false);
				return ok ? 1 : 0;
			}))
			.then(Commands.literal("grant").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				grantTo(p, true);
				return 1;
			}))
			.then(Commands.literal("summon").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				of(p).owned = true; touch();
				summonPet(p);
				return 1;
			}))
			.then(Commands.literal("size").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p); pr.galleon = !pr.galleon; touch();
				ctx.getSource().sendSuccess(() -> Component.literal("Cerulean Maw Size: " + (pr.galleon ? "Galleon (Full Size)" : "Companion")), false);
				return 1;
			}))
			.then(Commands.literal("shiny").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p); pr.owned = true; pr.shinyOwned = true; pr.shinyOn = !pr.shinyOn; touch();
				ctx.getSource().sendSuccess(() -> Component.literal("Cerulean Maw Shiny: " + (pr.shinyOn ? "ON" : "OFF")), false);
				return 1;
			}))
			.then(Commands.literal("reset").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				dismissAllFor(p);
				WildEncounter we = WILD.remove(p.getUUID());
				if (we != null) cleanupWild(ctx.getSource().getServer(), we);
				WILD_COOLDOWN.remove(p.getUUID());
				Profile pr = of(p); pr.owned = false; pr.packed = false; touch();
				ctx.getSource().sendSuccess(() -> Component.literal("Reset Cerulean Maw ownership & wild encounter cooldown."), false);
				return 1;
			}));
	}
}
