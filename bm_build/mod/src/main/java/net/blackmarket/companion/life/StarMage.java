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
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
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
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 8.3b: LYRA, THE STARLIGHT MAGE — Mythical Follower #81.
 *
 * - Innate Tier III Mythical follower (no Queen Ava's Honours required, excluded from Ava's Honours,
 *   animated iridescent opal borders in Party HUD & Follower Dex).
 * - Post-Game Hard-Mode Unlock: serves as the good, starry-eyed counterpart to the Watchful Witch.
 *   Can ONLY be recruited if the player holds the Hexbound Token (in inventory OR on their Rat Pack).
 *   The Hexbound Token is NEVER consumed!
 * - Wild Encounter: under Overworld night skies once you hold the Hexbound Token, Lyra manifests inside
 *   a glowing Constellation Circle reading her floating Starlight Grimoire. Right-click her to break her
 *   hiding spell and claim Lyra's Starlight Grimoire.
 * - Full Follower Checklist: 6-part 60 FPS animated rig (body, expressive calm/blink/happy/cast hooded head,
 *   Crescent Starlight Wand arm, conducting arm, orbiting open Grimoire, spinning star halo), Claude's exact
 *   petting (30s bond CD + guaranteed hearts) & feeding (1 meal/day, 1 gift/day), 3-follower cap + Full House
 *   swap (p282/ask/starmage, bm.fhw=95, code 100975), Rat Pack / Partner Wheel / Send All Home, Dex #81 w/
 *   Shiny toggle, House/Room UI, Duel bravery & sit lock, Cecil/Emma/Allie banter, gamemode reactions.
 * - Combat (Healer / Barrier Support + Starfall Hybrid):
 *     1. Starlight Bolt (spinning starlight projectile w/ bonus vs undead/dread)
 *     2. Constellation Mend & Astral Bubble (heals player + ALL followers, Regen II + Absorption II + cleanse!)
 *     3. Starfall Shower (Mythical choreographed 5-star meteor rain w/ boss-fair damage!)
 */
public final class StarMage {
	private StarMage() {}

	public static final String KEY           = "starmage";
	public static final String HOST_TAG      = "bm.smpet";
	public static final String ITEM_ID       = "starmage_grimoire";
	public static final String DOLL_ID       = "sm_doll";
	public static final String GOLD_DOLL_ID  = "sm_gold_doll";
	public static final int    COLOR         = 0xC898FF;

	// Action trigger codes: 100970..100999 (completely clear of WorldEnd 100850..100919, ExtraHonours 100920..100929, CeruleanMaw 100940..100962)
	public static final int CODE_TOGGLE      = 100970;
	public static final int CODE_MENU        = 100971;
	public static final int CODE_SIT         = 100972;
	public static final int CODE_HOME        = 100973;
	public static final int CODE_BACK_PACK   = 100974;
	public static final int CODE_SWAP        = 100975; // Full House swap -> send Lyra home -> p282/call
	public static final int CODE_WARDROBE    = 100976;
	public static final int CODE_SETTINGS    = 100977;
	public static final int CODE_SHINY_BUY   = 100978;
	public static final int CODE_SHINY_TOG   = 100979;
	public static final int CODE_COSM_BASE   = 100980; // 100980..100984 (0=default, 1..4 heist outfits)
	public static final int CODE_AURA        = 100985;
	public static final int CODE_QUIET       = 100986;
	public static final int CODE_KEEPUP      = 100987;
	public static final int CODE_PARTICLES   = 100988;
	public static final int CODE_MODE_AGG    = 100989;
	public static final int CODE_MODE_NEU    = 100990;
	public static final int CODE_MODE_PAS    = 100991;
	public static final int CODE_REROLL_BACK = 100992;

	public static final int ST_SIT   = 1 << 0;
	public static final int ST_WALK  = 1 << 1;
	public static final int ST_ATK   = 1 << 2;
	public static final int ST_HAPPY = 1 << 3;
	public static final int ST_CAST  = 1 << 4;

	private static final String[] PART_ROLES = { "body", "head", "armr", "arml", "book", "halo" };
	private static final String[] COSM_NAMES = {
		"Starlight Lavender (Default)", "Moonlit Sapphire", "Sakura Blossom", "Emerald Astral", "Solar Solstice"
	};
	private static final int[] COSM_COSTS = { 0, 12, 14, 16, 14 };
	private static final int[] COSM_COLS  = { 0xC898FF, 0x76B4FF, 0xFF9EC4, 0x78E8B4, 0xFFD272 };
	private static final int SHINY_COST   = 24;
	private static final int AURA_COST    = 18;

	private static final DustParticleOptions DUST_STAR = new DustParticleOptions(0xC898FF, 1.25f);
	private static final DustParticleOptions DUST_GOLD = new DustParticleOptions(0xFFE680, 1.20f);
	private static final DustParticleOptions DUST_DAWN = new DustParticleOptions(0x9EF6FF, 1.25f);

	private static final String[] IDLE_QUIPS = {
		"Hehehe~ Oops, my hood slid down again! Good thing my eyes glow in the dark!",
		"Teehee! I mapped three new constellations in my grimoire while we were walking!",
		"Pfft—hehe! Please tell me nobody mistakes me for the Watchful Witch... my starlight is MUCH cuter!",
		"Hehe, hold still! Your aura is a tiny bit crooked—let me dust some sparkles on it~",
		"(she hides a tiny giggle behind her hood while her ponytail bounces happily)",
		"Teehee~ If the night ever feels too dark, just look at my wand! I keep a spare star inside!"
	};
	private static final String[] CECIL_BANTER = {
		"Lyra: \"Ooh, Cecil! Your hood stays up SO neatly—do you sew wire into the brim or is it pure arcane posture?!\"",
		"Cecil: \"Hmph. Finally, another mage who respects the silhouette of a proper pointed hood.\"",
		"Lyra: \"Wait—can I take notes when you fire that giant laser from your staff?! Just one sketch!\""
	};
	private static final String[] EMMA_BANTER = {
		"Lyra: \"Emma! Your Ethereal wings sparkle just like the Northern Crown constellation!\"",
		"Emma: \"Aw, thanks Lyra! I'm SO glad we finally have a hooded mage who isn't trying to hex us!\""
	};
	private static final String[] ALLIE_BANTER = {
		"Lyra: \"Allie! If you bring the rainbows and I bring the starlight, we're basically unstoppable!\"",
		"Allie: \"YES! Team Sparkle-Heal is officially in business!\""
	};

	// ================================================================ PERSISTENT SAVE
	static final class Profile {
		boolean owned;
		boolean packed;
		boolean shinyOwned;
		boolean shinyOn;
		int ownedCosmetics;
		int cosmetic;
		boolean auraOwned;
		boolean auraOn;
		boolean quiet;
		boolean keepUp = true;
		boolean particles = true;
		long faintUntilTick;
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
		SAVE_PATH = s.getWorldPath(LevelResource.ROOT).resolve("bmcompanion_starmage.json");
		DATA = new SaveBlob();
		if (Files.exists(SAVE_PATH)) {
			try {
				SaveBlob b = GSON.fromJson(Files.readString(SAVE_PATH, StandardCharsets.UTF_8), SaveBlob.class);
				if (b != null && b.players != null) DATA = b;
			} catch (Exception e) {
				BMCompanion.LOG.warn("StarMage: failed reading save file", e);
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
		final Map<String, UUID> parts = new HashMap<>();
		double height = 0.72;
		float yaw;
		String pal = "std";
		int tick;
		int boltCd, mendCd, starfallCd, chatterCd = 420;
		int atkAnim, castAnim, happyAnim;
		int blinkTimer = 85, blinkTicks;
		int lastSyncedState = -1;
		String lastSyncedPal = "";
		String lastSyncedExpr = "";
		boolean walking;
		PetState(UUID owner, float yaw, boolean roomHome) {
			this.owner = owner; this.yaw = yaw; this.roomHome = roomHome;
		}
	}

	static final class WildEncounter {
		final ServerLevel level;
		final UUID player;
		final Vec3 anchor;
		final Map<String, UUID> parts = new HashMap<>();
		UUID hitboxId;
		float yaw;
		int tick;
		int stage; // 0 = waiting for Hexbound Token + starlight offering, 1 = Hex-Breaker ambush active, 2 = cleared!
		final List<UUID> ambush = new ArrayList<>();
		WildEncounter(ServerLevel lv, UUID player, Vec3 anchor, float yaw) {
			this.level = lv; this.player = player; this.anchor = anchor; this.yaw = yaw;
		}
	}

	static final class StarBolt {
		final ServerLevel lv;
		final Display.ItemDisplay disp;
		final UUID ownerId;
		final UUID casterId;
		final UUID targetId;
		Vec3 pos, vel;
		int life;
		float dmg;
		StarBolt(ServerLevel lv, Display.ItemDisplay disp, UUID ownerId, UUID casterId, UUID targetId, Vec3 pos, Vec3 vel, float dmg) {
			this.lv = lv; this.disp = disp; this.ownerId = ownerId; this.casterId = casterId; this.targetId = targetId;
			this.pos = pos; this.vel = vel; this.dmg = dmg;
		}
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<UUID, WildEncounter> WILD = new HashMap<>();
	private static final Map<UUID, Long> WILD_COOLDOWN = new HashMap<>();
	private static final Map<UUID, Integer> PETTED = new HashMap<>();
	private static final List<StarBolt> BOLTS = new ArrayList<>();

	public static void stopping(MinecraftServer s) {
		for (var e : List.copyOf(PETS.entrySet())) {
			discardParts(s, e.getValue().parts);
			for (ServerLevel lv : s.getAllLevels()) {
				Entity ent = lv.getEntity(e.getKey());
				if (ent != null && !ent.isRemoved()) {
					if (ent instanceof Wolf w) Crew.release(w);
					for (Entity pass : new ArrayList<>(ent.getPassengers())) pass.discard();
					ent.discard();
				}
			}
		}
		PETS.clear();
		for (var w : List.copyOf(WILD.values())) cleanupWild(s, w);
		WILD.clear();
		for (var b : BOLTS) if (b.disp != null && !b.disp.isRemoved()) b.disp.discard();
		BOLTS.clear();
		save();
	}

	// ================================================================ INIT
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(StarMage::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(StarMage::stopping);
		ServerTickEvents.END_SERVER_TICK.register(StarMage::tick);

		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			ItemStack st = sp.getItemInHand(hand);
			if (!ITEM_ID.equals(ChaosGem.bmId(st))) return InteractionResult.PASS;
			if (sp.isShiftKeyDown()) openMenu(sp);
			else togglePet(sp);
			return InteractionResult.SUCCESS;
		});

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			if (!(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			ItemStack st = sp.getItemInHand(hand);
			String id = ChaosGem.bmId(st);
			if (!DOLL_ID.equals(id) && !GOLD_DOLL_ID.equals(id)) return InteractionResult.PASS;
			Vec3 pos = hit.getLocation().add(0, 0.02, 0);
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
			if (d != null) {
				d.setPos(pos.x, pos.y + 0.35, pos.z);
				d.setYRot(sp.getYRot() + 180f);
				d.setItemTransform(ItemDisplayContext.FIXED);
				ItemStack disp = new ItemStack(Items.PAPER);
				disp.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", id));
				d.setItemStack(disp);
				((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.85f, 0.85f, 0.85f), new Quaternionf()));
				sl.addFreshEntity(d);
				if (!sp.getAbilities().instabuild) st.shrink(1);
				sl.playSound(null, BlockPos.containing(pos), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.45f);
			}
			return InteractionResult.SUCCESS;
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			// 1. Wild Starlight Mage encounter click
			if (entity instanceof Interaction ia && ia.entityTags().contains("bm.smwild_hit")) {
				handleWildClick(sp, ia);
				return InteractionResult.SUCCESS;
			}
			// 2. Owned Lyra hitbox / wolf click
			Wolf w = resolveMageWolf(entity);
			if (w == null) return InteractionResult.PASS;
			PetState ps = PETS.get(w.getUUID());
			if (ps == null) return InteractionResult.PASS;
			if (!sp.getUUID().equals(ps.owner)) {
				sp.sendOverlayMessage(Component.literal("Lyra waves politely, but she's studying with her own partner!").withColor(COLOR));
				return InteractionResult.SUCCESS;
			}
			ItemStack held = sp.getItemInHand(hand);
			if (ps.roomHome) {
				if (sp.isShiftKeyDown()) { petMage(sp, w, ps); return InteractionResult.SUCCESS; }
				openMenu(sp);
				return InteractionResult.SUCCESS;
			}
			if (sp.isShiftKeyDown()) {
				if (ITEM_ID.equals(ChaosGem.bmId(held))) { openMenu(sp); return InteractionResult.SUCCESS; }
				if (!held.isEmpty() && tryFeedOrGift(sp, w, ps, held)) return InteractionResult.SUCCESS;
				petMage(sp, w, ps);
				return InteractionResult.SUCCESS;
			}
			if (!held.isEmpty() && tryFeedOrGift(sp, w, ps, held)) {
				return InteractionResult.SUCCESS;
			}
			toggleSit(sp, w, ps);
			return InteractionResult.SUCCESS;
		});

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof Wolf w && w.entityTags().contains(HOST_TAG)) {
				PetState ps = PETS.remove(w.getUUID());
				if (ps != null && !ps.roomHome) {
					MinecraftServer s = w.level().getServer();
					discardParts(s, ps.parts);
					ServerPlayer op = s != null ? s.getPlayerList().getPlayer(ps.owner) : null;
					if (op != null && w.level() instanceof ServerLevel sl) {
						int cdSecs = faintSeconds(op);
						of(op).faintUntilTick = sl.getGameTime() + cdSecs * 20L;
						touch(); save();
						op.sendSystemMessage(Component.literal("[").withColor(0x555555)
							.append(Component.literal("Black Market").withColor(0xAA00AA).withStyle(st -> st.withBold(true)))
							.append(Component.literal("] ").withColor(0x555555))
							.append(Component.literal("Lyra retreated into her Starlight Grimoire! ").withColor(COLOR).withStyle(st -> st.withBold(true)))
							.append(Component.literal("She'll catch her breath in " + cdSecs + "s.").withColor(0xAAAAAA)));
					}
				}
			}
		});
	}

	// ================================================================ PUBLIC API & HOOKS
	public static boolean owns(ServerPlayer p) {
		if (p == null) return false;
		Profile pr = of(p);
		if (pr.owned || pr.packed) return true;
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(inv.getItem(i)))) {
				pr.owned = true; touch();
				return true;
			}
		}
		return false;
	}

	public static boolean packed(ServerPlayer p) { return p != null && of(p).packed; }
	public static void setPacked(ServerPlayer p, boolean v) {
		if (p == null) return;
		Profile pr = of(p);
		pr.packed = v;
		if (v) pr.owned = true;
		touch(); save();
	}

	public static boolean hasShiny(ServerPlayer p) { return p != null && of(p).shinyOwned; }
	public static boolean isOut(ServerPlayer p) { return findActivePet(p) != null; }

	public static Wolf findActivePet(ServerPlayer p) {
		if (p == null) return null;
		MinecraftServer s = p.level().getServer();
		if (s == null) return null;
		for (var e : PETS.entrySet()) {
			PetState ps = e.getValue();
			if (ps.roomHome || !p.getUUID().equals(ps.owner)) continue;
			for (ServerLevel sl : s.getAllLevels()) {
				Entity ent = sl.getEntity(e.getKey());
				if (ent instanceof Wolf w && w.isAlive()) return w;
			}
		}
		return null;
	}

	public static Wolf resolveMageWolf(Entity e) {
		if (e instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		if (e instanceof Interaction ia && ia.entityTags().contains("bm.smhit") && ia.getVehicle() instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		return null;
	}

	public static boolean isMageHost(Entity e) { return resolveMageWolf(e) != null; }

	public static void onGamemodeChange(ServerPlayer p, net.minecraft.world.level.GameType gm) {
		Wolf w = findActivePet(p);
		if (w == null || w.level() != p.level() || w.distanceTo(p) > 24) return;
		String line = switch (gm) {
			case CREATIVE -> "Whoa, Creative mode?! You're floating even higher than my Grimoire!";
			case SPECTATOR -> "H-hey! Where did you vanish to?! Even my star-sight can't spot you!";
			case ADVENTURE -> "Adventure mode! I'll keep my mending barrier extra sharp for you!";
			default -> "Back to Survival! Don't worry, I've got heals and stars ready!";
		};
		Speech.say(w, KEY, "Lyra", COLOR, line, p, Chatter.Kind.REACT);
	}

	public static ItemStack makeSummonItem() {
		ItemStack it = new ItemStack(Items.BOOK);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", ITEM_ID));
		it.set(DataComponents.CUSTOM_NAME, Component.literal("\u2726 Lyra's Starlight Grimoire \u2726").withStyle(s -> s.withItalic(false).withBold(true)).withColor(COLOR));
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Mythical Follower #81 — Innate Tier III").withStyle(s -> s.withItalic(false).withColor(0xE8C8FF)),
			Component.literal("Starlight Healer, Barrier Mage & Starfall Caster.").withStyle(s -> s.withItalic(false).withColor(0xB8A8D8)),
			Component.literal("Right-click: Call / Dismiss  ·  Shift+Right-click: Menu").withStyle(s -> s.withItalic(false).withColor(0xAAAAAA))
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bm", ITEM_ID);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return it;
	}

	public static void grantTo(ServerPlayer p, boolean announce) {
		Profile pr = of(p);
		pr.owned = true;
		touch(); save();
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		Bonds.noteMet(p.level().getServer(), m);
		Bonds.touch();
		if (!hasItemInInv(p) && !pr.packed) {
			ItemStack it = makeSummonItem();
			if (!p.getInventory().add(it)) Life.give(p, it);
		}
		if (announce) {
			p.sendSystemMessage(Component.literal("\u2726 MYTHICAL FOLLOWER UNLOCKED: ").withStyle(s -> s.withBold(true)).withColor(0xF6D2FF)
				.append(Component.literal("Lyra, the Starlight Mage").withStyle(s -> s.withBold(true)).withColor(COLOR))
				.append(Component.literal(" joined your roster! (Innate Tier III)").withColor(0xE8E0F8)));
		}
	}

	private static boolean hasItemInInv(ServerPlayer p) {
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(inv.getItem(i)))) return true;
		}
		return false;
	}

	public static void row(ServerPlayer p, ListTag acts) {
		if (!owns(p)) return;
		boolean out = isOut(p);
		acts.add(OwnShadow.button(out ? "Send Lyra home" : "Call Lyra", out ? "#c8c8c8" : "#c898ff",
			out ? "Lyra tucks away into her Starlight Grimoire" : "Summon Lyra, the Starlight Mage", CODE_TOGGLE));
		acts.add(OwnShadow.button("\u2699 Menu", "white", "Open Lyra's menu, Wardrobe & Settings", CODE_MENU));
		if (packed(p)) {
			acts.add(OwnShadow.button("Take Grimoire", "gray", "Take Lyra's Starlight Grimoire off the Rat Pack", CODE_BACK_PACK));
		}
	}

	public static boolean clearFaintCooldown(ServerPlayer p) {
		if (p == null || !(p.level() instanceof ServerLevel sl)) return false;
		Profile pr = of(p);
		if (pr.faintUntilTick > sl.getGameTime()) {
			pr.faintUntilTick = 0; touch(); save();
			return true;
		}
		return false;
	}

	private static int faintSeconds(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		int haste = s == null ? 0 : ChaosGem.score(s, p, "bm.fret");
		if (haste >= 2 || p.level().dimension().identifier().getPath().equals("gutter")) return 45;
		if (haste == 1) return 80;
		return 120;
	}

	// ================================================================ SUMMON / DISMISS / FULL HOUSE
	public static void togglePet(ServerPlayer p) {
		if (isOut(p)) dismissAllFor(p);
		else summonPet(p);
	}

	public static boolean summonPet(ServerPlayer p) {
		if (p == null || !(p.level() instanceof ServerLevel sl)) return false;
		if (isOut(p)) return true;
		if (!owns(p)) {
			p.sendOverlayMessage(Component.literal("You haven't recruited Lyra yet.").withColor(COLOR));
			return false;
		}
		Profile pr = of(p);
		if (pr.faintUntilTick > sl.getGameTime()) {
			long rem = (pr.faintUntilTick - sl.getGameTime() + 19) / 20;
			p.sendOverlayMessage(Component.literal("Lyra is still catching her breath — " + rem + "s left.").withColor(COLOR));
			return false;
		}
		if (!hasSlot(p)) return false;

		// 1-in-25 Celestial Dawn Shiny unlock on summon!
		if (!pr.shinyOwned && ThreadLocalRandom.current().nextInt(25) == 0) {
			pr.shinyOwned = true; pr.shinyOn = true; touch(); save();
			p.sendSystemMessage(Component.literal("\u2726 Lyra arrives shimmering in Celestial Dawn starlight! ").withColor(0xFFD8F0)
				.append(Component.literal("Shiny form unlocked in her Wardrobe!").withColor(0xFFE680)));
			sl.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.3f);
		}

		Vec3 spot = spawnSpot(p);
		Wolf w = EntityTypes.WOLF.create(sl, EntitySpawnReason.EVENT);
		if (w == null) return false;
		w.setPos(spot.x, spot.y, spot.z);
		w.setYRot(p.getYRot() + 180f);
		w.tame(p);
		w.setPersistenceRequired();
		w.setSilent(true);
		w.setInvisible(true);
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		w.setCustomName(Component.literal("Lyra").withColor(COLOR));
		w.setCustomNameVisible(false);
		for (String tag : new String[] { HOST_TAG, "bm.ally", "bm.named", "bm.seen" }) w.addTag(tag);

		// Mythical Tier III stats
		if (w.getAttribute(Attributes.MAX_HEALTH) != null) w.getAttribute(Attributes.MAX_HEALTH).setBaseValue(265.0);
		if (w.getAttribute(Attributes.ARMOR) != null) w.getAttribute(Attributes.ARMOR).setBaseValue(22.0);
		if (w.getAttribute(Attributes.ARMOR_TOUGHNESS) != null) w.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(11.0);
		if (w.getAttribute(Attributes.ATTACK_DAMAGE) != null) w.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(15.5);
		if (w.getAttribute(Attributes.MOVEMENT_SPEED) != null) w.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.37);
		if (w.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) w.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.65);
		w.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0, false, false, false));
		w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0, false, false, false));
		w.setHealth(w.getMaxHealth());

		if (!sl.addFreshEntity(w)) return false;
		MinecraftServer srv = sl.getServer();
		if (srv != null) {
			int pid = ChaosGem.score(srv, p, "bm.pid");
			if (pid < 1) { ChaosGem.runAs(srv, p, "function bm:p21/pid"); pid = ChaosGem.score(srv, p, "bm.pid"); }
			if (pid > 0) ChaosGem.setScore(srv, w, "bm.pid", pid);
		}

		String pal = paletteFor(pr);
		PetState ps = new PetState(p.getUUID(), w.getYRot(), false);
		ps.pal = pal;
		spawnRigPartsAt(sl, w, w.getX(), w.getY() + 0.72, w.getZ(), w.getYRot(), ps.parts, 1.32f, pal, 0, "");
		ps.lastSyncedState = 0; ps.lastSyncedPal = pal; ps.lastSyncedExpr = "";
		ensureHitbox(sl, w);
		PETS.put(w.getUUID(), ps);

		EntranceVfx.playArrive(sl, KEY, spot);

		Duo.later(10, () -> {
			if (w.isAlive() && !p.isRemoved()) {
				if (!Modes.sayRemembered(p, w, KEY)) {
					Speech.say(w, KEY, "Lyra", COLOR, "Starlight check! Grimoire check! Hood mostly out of my eyes—let's go!", p, Chatter.Kind.ANSWER);
				}
			}
		});
		return true;
	}

	private static boolean hasSlot(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return true;
		if (ChaosGem.score(s, p, "bm.pid") < 1) ChaosGem.runAs(s, p, "function bm:p21/pid");
		boolean vault = p.level().dimension().identifier().toString().equals("bm:gutter") && p.entityTags().contains("bm.gvp");
		ChaosGem.runAs(s, p, "scoreboard players operation #me bm.pid = @s bm.pid");
		ChaosGem.runAs(s, p, vault ? "function bm:p98/count" : "function bm:p58/count");
		int n = ChaosGem.score(s, ScoreHolder.forNameOnly("#fc"), "bm.rng");
		if (!vault) {
			int jc = (int) Crew.mine(p, 96).stream().filter(f -> !f.entityTags().contains("bm.kpbpet")).count();
			n = Math.max(n, jc);
		}
		int most = vault ? Math.max(1, ChaosGem.score(s, ScoreHolder.forNameOnly("#lim"), "bm.rng")) : 3;
		if (n < most) return true;
		p.sendOverlayMessage(Component.literal(vault ? "Your crew is full." : "You already have 3 followers with you. Send one home first.").withColor(0xFF9A5A));
		if (!vault) ChaosGem.runAs(s, p, "function bm:p282/ask/starmage");
		return false;
	}

	public static void dismissAllFor(ServerPlayer p) {
		KeepUp.cancel(p, KEY);
		if (p == null) return;
		MinecraftServer s = p.level().getServer();
		for (var it = PETS.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			PetState ps = e.getValue();
			if (ps.roomHome || !p.getUUID().equals(ps.owner)) continue;
			boolean animated = false;
			if (s != null) {
				for (ServerLevel sl : s.getAllLevels()) {
					Entity ent = sl.getEntity(e.getKey());
					if (ent instanceof Wolf w) {
						Vec3 at = w.position();
						Crew.release(w);
						for (Entity pass : List.copyOf(w.getPassengers())) pass.discard();
						w.discard();
						animated = EntranceVfx.playLeave(sl, KEY, at, ps.parts.values());
						if (animated) ps.parts.clear();
						break;
					}
				}
			}
			if (!animated) discardParts(s, ps.parts);
			it.remove();
		}
	}

	private static Vec3 spawnSpot(ServerPlayer p) {
		double rad = Math.toRadians(p.getYRot());
		return p.position().add(-Math.sin(rad) * 2.0, 0.1, Math.cos(rad) * 2.0);
	}

	// ================================================================ ROOM HOST (Rooms.java)
	public static Wolf spawnRoomHost(ServerLevel sl, String ownerStr, Vec3 pos, float yaw) {
		UUID ownerId;
		try { ownerId = UUID.fromString(ownerStr); } catch (Exception e) { return null; }
		Wolf w = EntityTypes.WOLF.create(sl, EntitySpawnReason.EVENT);
		if (w == null) return null;
		w.setPos(pos.x, pos.y, pos.z);
		w.setYRot(yaw);
		w.setPersistenceRequired();
		w.setSilent(true);
		w.setInvisible(true);
		w.setTame(true, false);
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120000, 4, false, false, false));
		w.setCustomName(Component.literal("Lyra").withColor(COLOR));
		w.setCustomNameVisible(false);
		for (String t : new String[] { HOST_TAG, "bm.ffpet", "bm.rmpet", "bm.named", "bm.seen" }) w.addTag(t);
		if (!sl.addFreshEntity(w)) return null;

		String pal = paletteFor(of(ownerId));
		PetState ps = new PetState(ownerId, yaw, true);
		ps.pal = pal;
		spawnRigPartsAt(sl, w, pos.x, pos.y + 0.72, pos.z, yaw, ps.parts, 1.25f, pal, ST_SIT, "");
		ps.lastSyncedState = ST_SIT; ps.lastSyncedPal = pal; ps.lastSyncedExpr = "";
		ensureHitbox(sl, w);
		PETS.put(w.getUUID(), ps);
		return w;
	}

	public static void discardRoomHost(Wolf w) {
		if (w == null) return;
		PetState ps = PETS.remove(w.getUUID());
		if (ps != null) discardParts(w.level().getServer(), ps.parts);
		Crew.release(w);
		for (Entity pass : List.copyOf(w.getPassengers())) pass.discard();
		w.discard();
	}

	// ================================================================ 6-PART RIG SYNC
	private static String paletteFor(Profile pr) {
		if (pr.shinyOwned && pr.shinyOn) return "sh";
		return switch (pr.cosmetic) {
			case 1 -> "c1";
			case 2 -> "c2";
			case 3 -> "c3";
			case 4 -> "c4";
			default -> "std";
		};
	}

	private static int roleId(String role) {
		return switch (role) {
			case "body" -> 1;
			case "head" -> 2;
			case "armr" -> 3;
			case "arml" -> 4;
			case "book" -> 5;
			case "halo" -> 6;
			default -> 0;
		};
	}

	private static void spawnRigPartsAt(ServerLevel sl, Entity host, double x, double y, double z, float yaw, Map<String, UUID> out, float scale, String pal, int stateBits, String expr) {
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
			if (d == null) continue;
			d.setPos(x, y, z);
			d.setYRot(yaw); d.setXRot(0f);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setPosRotInterpolationDuration(2);
			d.addTag("bm.sm_part");
			d.addTag("bm.sm_" + role);
			if (host != null) d.addTag("bm.smo_" + host.getId());
			String model = "head".equals(role) ? ("bm:sm_head_" + pal + expr) : ("bm:sm_" + role + "_" + pal);
			setSyncedItem(d, model, roleId(role), stateBits);
			((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf()));
			sl.addFreshEntity(d);
			out.put(role, d.getUUID());
		}
	}

	private static void setSyncedItem(Display.ItemDisplay d, String modelId, int role, int stateBits) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(modelId));
		CompoundTag cd = new CompoundTag();
		cd.putInt("sm", role);
		cd.putInt("st", stateBits);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		d.setItemStack(it);
	}

	private static void syncRigItems(ServerLevel sl, Map<String, UUID> parts, String pal, int stateBits, String expr) {
		for (String role : PART_ROLES) {
			UUID id = parts.get(role);
			if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
				String model = "head".equals(role) ? ("bm:sm_head_" + pal + expr) : ("bm:sm_" + role + "_" + pal);
				setSyncedItem(d, model, roleId(role), stateBits);
			}
		}
	}

	private static void syncHeadExpr(ServerLevel sl, Map<String, UUID> parts, String pal, int stateBits, String expr) {
		UUID id = parts.get("head");
		if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
			setSyncedItem(d, "bm:sm_head_" + pal + expr, roleId("head"), stateBits);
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

	private static void ensureHitbox(ServerLevel sl, Wolf w) {
		for (Entity p : w.getPassengers()) if (p.entityTags().contains("bm.smhit")) return;
		Interaction hit = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.EVENT);
		if (hit == null) return;
		hit.setWidth(1.05f);
		hit.setHeight(2.05f);
		hit.setResponse(true);
		hit.addTag("bm.smhit");
		hit.setPos(w.getX(), w.getY(), w.getZ());
		sl.addFreshEntity(hit);
		hit.startRiding(w, true, true);
	}

	public static void syncParts(ServerLevel level) {
		for (var entry : PETS.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Wolf w) || !w.isAlive()) continue;
			PetState ps = entry.getValue();
			double targetH = w.isOrderedToSit() ? 0.56 : 0.72;
			ps.height += Math.clamp(targetH - ps.height, -0.02, 0.02);

			float targetYaw = w.getYRot();
			LivingEntity tgt = w.getTarget();
			if (tgt != null && tgt.isAlive()) targetYaw = yawToward(w.position(), tgt.position());
			else if (w.getOwner() != null && w.distanceTo(w.getOwner()) <= 16 && w.getDeltaMovement().horizontalDistanceSqr() < 0.002) {
				targetYaw = yawToward(w.position(), w.getOwner().position());
			}
			ps.yaw = Mth.approachDegrees(ps.yaw, targetYaw, 14f);
			placePartsAt(level, ps.parts, w.getX(), w.getY(), w.getZ(), ps.height, ps.yaw, ps.roomHome ? 1.25f : 1.32f);
		}
		for (WildEncounter we : WILD.values()) {
			if (we.level != level) continue;
			placePartsAt(level, we.parts, we.anchor.x, we.anchor.y, we.anchor.z, 0.85, we.yaw, 1.38f);
		}
	}

	private static void placePartsAt(ServerLevel lv, Map<String, UUID> parts, double hx, double hy, double hz, double baseH, float yaw, float scale) {
		double rad = Math.toRadians(yaw);
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		double lx =  Math.cos(rad), lz = Math.sin(rad);
		double u = scale / 16.0;
		for (var pe : parts.entrySet()) {
			if (!(lv.getEntity(pe.getValue()) instanceof Display.ItemDisplay d)) continue;
			double localL = 0, localU = baseH, localF = 0;
			switch (pe.getKey()) {
				case "head" -> { localU = baseH + 14.5 * u; localF = 0.0; }
				case "armr" -> { localL = -4.2 * u; localU = baseH + 8.0 * u; localF = 0.4 * u; }
				case "arml" -> { localL =  4.2 * u; localU = baseH + 8.0 * u; localF = 0.4 * u; }
				case "book" -> { localL =  9.2 * u; localU = baseH + 8.5 * u; localF = 3.8 * u; }
				case "halo" -> { localU = baseH + 16.0 * u; localF = -5.4 * u; }
				default -> {}
			}
			d.setPos(hx + lx * localL + fx * localF, hy + localU, hz + lz * localL + fz * localF);
			d.setYRot(yaw);
			d.setXRot(0f);
		}
	}

	private static float yawToward(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
	}

	// ================================================================ POST-GAME HEXBOUND TOKEN WILD ENCOUNTER
	public static boolean startWildEncounter(ServerPlayer p, boolean force) {
		if (!(p.level() instanceof ServerLevel sl)) return false;
		if (WILD.containsKey(p.getUUID())) return false;
		if (!force && (owns(p) || !Tethers.hasToken(p, Tethers.TOK_HEX))) return false;
		double rad = Math.toRadians(p.getYRot());
		Vec3 at = p.position().add(-Math.sin(rad) * 14.0, 0.0, Math.cos(rad) * 14.0);
		BlockPos bp = BlockPos.containing(at);
		int surfY = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
		Vec3 anchor = new Vec3(at.x, surfY + 0.05, at.z);
		float yaw = yawToward(anchor, p.position());

		WildEncounter we = new WildEncounter(sl, p.getUUID(), anchor, yaw);
		spawnRigPartsAt(sl, null, anchor.x, anchor.y + 0.85, anchor.z, yaw, we.parts, 1.38f, "std", 0, "");
		Interaction hit = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.EVENT);
		if (hit != null) {
			hit.setWidth(1.5f); hit.setHeight(2.2f); hit.setResponse(true);
			hit.addTag("bm.smwild_hit");
			hit.setPos(anchor.x, anchor.y, anchor.z);
			sl.addFreshEntity(hit);
			we.hitboxId = hit.getUUID();
		}
		WILD.put(p.getUUID(), we);
		WILD_COOLDOWN.put(p.getUUID(), sl.getGameTime() + 6000L);

		sl.playSound(null, BlockPos.containing(anchor), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.1f, 1.35f);
		sl.sendParticles(ParticleTypes.END_ROD, anchor.x, anchor.y + 1.4, anchor.z, 50, 1.6, 1.2, 1.6, 0.05);
		p.sendSystemMessage(Component.literal("A gentle ring of starlight shimmers under the night sky... ").withColor(0xDCD0FF)
			.append(Component.literal("A hooded mage").withStyle(s -> s.withBold(true)).withColor(COLOR))
			.append(Component.literal(" is reading a floating grimoire nearby!").withColor(0xDCD0FF)));
		return true;
	}

	private static void handleWildClick(ServerPlayer p, Interaction ia) {
		WildEncounter we = WILD.get(p.getUUID());
		if (we == null || !ia.getUUID().equals(we.hitboxId)) {
			p.sendOverlayMessage(Component.literal("The starry mage peeks nervously from under her hood.").withColor(COLOR));
			return;
		}
		// 8.3i: Multi-step Kaiju-caliber Starlight Trial!
		// Stage 0 -> 1: Show Hexbound Token (never consumed) + offer 8 Amethyst Shards + 1 Lantern/Sea Lantern/Glowstone
		if (we.stage == 0) {
			if (!Tethers.hasToken(p, Tethers.TOK_HEX)) {
				we.level.playSound(null, BlockPos.containing(we.anchor), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 0.85f);
				we.level.sendParticles(DUST_STAR, we.anchor.x, we.anchor.y + 1.2, we.anchor.z, 20, 0.6, 0.5, 0.6, 0.02);
				p.sendSystemMessage(Component.literal("Lyra: ").withStyle(s -> s.withBold(true)).withColor(COLOR)
					.append(Component.literal("\"Hehe—eep! Wait! You'll need the Watchful Witch's ").withColor(0xF0E6FF))
					.append(Component.literal("Hexbound Token").withStyle(s -> s.withBold(true)).withColor(0x7AFF5A))
					.append(Component.literal(" (I won't take it!) before we can break the last hex on my circle!\"").withColor(0xF0E6FF)));
				return;
			}
			int shards = countItem(p, Items.AMETHYST_SHARD);
			boolean hasLight = countItem(p, Items.LANTERN) + countItem(p, Items.SEA_LANTERN) + countItem(p, Items.GLOWSTONE) + countItem(p, Items.SOUL_LANTERN) >= 1;
			if (shards < 8 || !hasLight) {
				we.level.playSound(null, BlockPos.containing(we.anchor), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.35f);
				p.sendSystemMessage(Component.literal("Lyra: ").withStyle(s -> s.withBold(true)).withColor(COLOR)
					.append(Component.literal("\"Ooh, you HAVE the Hexbound Token! Hehehe~ To shatter the Watchful Witch's lingering snare, bring me ").withColor(0xF0E6FF))
					.append(Component.literal("8 Amethyst Shards + 1 Lantern (or Sea Lantern / Glowstone)").withStyle(s -> s.withBold(true)).withColor(0xFFE680))
					.append(Component.literal(" and click me again — and get ready for a fight!\"").withColor(0xF0E6FF)));
				return;
			}
			if (!p.getAbilities().instabuild) {
				consumeItem(p, Items.AMETHYST_SHARD, 8);
				if (!consumeItem(p, Items.LANTERN, 1)) if (!consumeItem(p, Items.SEA_LANTERN, 1)) if (!consumeItem(p, Items.SOUL_LANTERN, 1)) consumeItem(p, Items.GLOWSTONE, 1);
			}
			we.stage = 1;
			we.level.playSound(null, BlockPos.containing(we.anchor), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.35f);
			we.level.sendParticles(ParticleTypes.END_ROD, we.anchor.x, we.anchor.y + 1.4, we.anchor.z, 40, 1.2, 1.0, 1.2, 0.08);
			// Spawn Hex-Breaker Ambush: 2 Witches + 2 Vexes!
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5);
				Mob foe = (i < 2 ? EntityTypes.WITCH : EntityTypes.VEX).create(we.level, EntitySpawnReason.EVENT);
				if (foe != null) {
					foe.setPos(we.anchor.x + Math.cos(a) * 5.0, we.anchor.y + 1.0, we.anchor.z + Math.sin(a) * 5.0);
					foe.setCustomName(Component.literal(i < 2 ? "Hexbound Coven-Keeper" : "Starlight-Snare Wisp").withColor(0xB86BFF));
					foe.addTag("bm.seen");
					foe.setTarget(p);
					we.level.addFreshEntity(foe);
					we.ambush.add(foe.getUUID());
				}
			}
			p.sendSystemMessage(Component.literal("Lyra: ").withStyle(s -> s.withBold(true)).withColor(COLOR)
				.append(Component.literal("\"Eek—the Witch's residual hex noticed us! Clear out those 4 Hexbound guardians and I'll be free! Hehe, I believe in you~\"").withColor(0xF6ECFF)));
			return;
		}
		if (we.stage == 1) {
			long alive = we.ambush.stream().filter(id -> { Entity e = we.level.getEntity(id); return e != null && e.isAlive(); }).count();
			if (alive > 0) {
				p.sendOverlayMessage(Component.literal("Defeat the " + alive + " remaining Hexbound guardian(s) to free Lyra!").withColor(0xFFE680));
				return;
			}
			we.stage = 2;
		}
		// Stage 2: Trial complete! (Hexbound Token NOT consumed!)
		we.level.sendParticles(ParticleTypes.END_ROD, we.anchor.x, we.anchor.y + 1.4, we.anchor.z, 65, 1.4, 1.4, 1.4, 0.09);
		we.level.sendParticles(ParticleTypes.HEART, we.anchor.x, we.anchor.y + 1.8, we.anchor.z, 12, 0.7, 0.6, 0.7, 0.03);
		we.level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.2f);
		p.sendSystemMessage(Component.literal("Lyra: ").withStyle(s -> s.withBold(true)).withColor(COLOR)
			.append(Component.literal("\"Hehehe~! You broke the last hex! Keep your token—here, take my Starlight Grimoire! I'm SO excited to travel with you!\"").withColor(0xF6ECFF)));
		cleanupWild(p.level().getServer(), we);
		WILD.remove(p.getUUID());
		grantTo(p, true);
	}

	private static int countItem(ServerPlayer p, net.minecraft.world.item.Item item) {
		int c = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack s = p.getInventory().getItem(i); if (s.is(item)) c += s.getCount(); }
		return c;
	}

	private static boolean consumeItem(ServerPlayer p, net.minecraft.world.item.Item item, int n) {
		if (countItem(p, item) < n) return false;
		int rem = n;
		for (int i = 0; i < p.getInventory().getContainerSize() && rem > 0; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (!s.is(item)) continue;
			int t = Math.min(rem, s.getCount());
			s.shrink(t); rem -= t;
		}
		return true;
	}

	private static void cleanupWild(MinecraftServer s, WildEncounter we) {
		discardParts(s, we.parts);
		if (we.hitboxId != null) {
			Entity e = we.level.getEntity(we.hitboxId);
			if (e != null) e.discard();
		}
	}

	// ================================================================ SERVER TICK
	private static void tick(MinecraftServer s) {
		globalTick++;
		// Full House pending call hook (bm.sm_call set by p282/call)
		for (ServerPlayer pl : s.getPlayerList().getPlayers()) {
			if (pl.entityTags().contains("bm.sm_call")) {
				pl.removeTag("bm.sm_call");
				if (!isOut(pl) && owns(pl)) {
					Duo.later(1, () -> { if (!isOut(pl) && !pl.isRemoved()) summonPet(pl); });
				}
			}
		}
		tickWild(s);
		tickPets(s);
		tickBolts();
		if (globalTick % 600 == 0) save();
	}

	private static void tickWild(MinecraftServer s) {
		if (globalTick % 120 == 71) {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				if (p.isSpectator() || !p.isAlive() || owns(p) || WILD.containsKey(p.getUUID())) continue;
				if (!(p.level() instanceof ServerLevel sl)) continue;
				if (!sl.dimension().equals(net.minecraft.world.level.Level.OVERWORLD)) continue;
				long now = sl.getGameTime();
				if (now < WILD_COOLDOWN.getOrDefault(p.getUUID(), 0L)) continue;
				// Deep midnight skies + carrying Hexbound Token + holding Amethyst Shard / Spyglass / Lantern / Book!
				long tod = sl.getDefaultClockTime() % 24000L;
				if (tod < 14000L || tod > 22000L) continue;
				if (!Tethers.hasToken(p, Tethers.TOK_HEX)) continue;
				ItemStack mh = p.getMainHandItem();
				boolean starFocus = mh.is(Items.AMETHYST_SHARD) || mh.is(Items.SPYGLASS) || mh.is(Items.LANTERN) || mh.is(Items.SEA_LANTERN) || mh.is(Items.ENCHANTED_BOOK);
				if (starFocus && ThreadLocalRandom.current().nextInt(10) == 0) {
					startWildEncounter(p, false);
				}
			}
		}
		for (var it = WILD.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			WildEncounter we = e.getValue();
			ServerPlayer p = s.getPlayerList().getPlayer(we.player);
			we.tick++;
			if (p == null || !p.isAlive() || p.level() != we.level || p.position().distanceTo(we.anchor) > 84 || we.tick > 4800) {
				cleanupWild(s, we);
				it.remove();
				continue;
			}
			we.yaw = Mth.approachDegrees(we.yaw, yawToward(we.anchor, p.position()), 6f);
			if (we.tick % 6 == 0) {
				double a = we.tick * 0.12;
				for (int i = 0; i < 4; i++) {
					double ang = a + i * (Math.PI * 0.5);
					we.level.sendParticles(i % 2 == 0 ? DUST_STAR : DUST_GOLD,
						we.anchor.x + Math.cos(ang) * 1.9, we.anchor.y + 0.15, we.anchor.z + Math.sin(ang) * 1.9, 1, 0, 0, 0, 0);
				}
				if (we.tick % 18 == 0) {
					we.level.sendParticles(ParticleTypes.END_ROD, we.anchor.x, we.anchor.y + 1.5, we.anchor.z, 3, 0.5, 0.4, 0.5, 0.02);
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
						KeepUp.fellBehind(left, KEY, "Lyra", COLOR);
					}
				}
				continue;
			}
			ps.tick++;
			if (ps.blinkTicks > 0) ps.blinkTicks--;
			else if (--ps.blinkTimer <= 0) { ps.blinkTicks = 4; ps.blinkTimer = 70 + ThreadLocalRandom.current().nextInt(70); }

			if (ps.roomHome) {
				if (ps.tick % 20 == 0) {
					w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
					ensureHitbox(sl, w);
					ps.pal = paletteFor(of(ps.owner));
				}
				if (ps.happyAnim > 0) ps.happyAnim--;
				String expr = ps.happyAnim > 0 ? "_happy" : (ps.blinkTicks > 0 ? "_blink" : "");
				int stBits = ST_SIT | (ps.happyAnim > 0 ? ST_HAPPY : 0);
				if (stBits != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal)) {
					ps.lastSyncedState = stBits; ps.lastSyncedPal = ps.pal; ps.lastSyncedExpr = expr;
					syncRigItems(sl, ps.parts, ps.pal, stBits, expr);
				} else if (!expr.equals(ps.lastSyncedExpr)) {
					ps.lastSyncedExpr = expr;
					syncHeadExpr(sl, ps.parts, ps.pal, stBits, expr);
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
			if (ps.boltCd > 0) ps.boltCd--;
			if (ps.mendCd > 0) ps.mendCd--;
			if (ps.starfallCd > 0) ps.starfallCd--;

			if (ps.tick % 20 == 0 && owner.level() != w.level() && !w.isOrderedToSit()) { across.add(owner); continue; }
			if (ps.tick % 20 == 0 && !w.isOrderedToSit() && !w.isPassenger() && owner.level() == sl) {
				double d2 = owner.distanceToSqr(w);
				if (d2 > 96 * 96) {
					discardParts(s, ps.parts); Crew.release(w); w.discard(); it.remove();
					KeepUp.fellBehind(owner, KEY, "Lyra", COLOR);
					continue;
				}
				if (d2 > 30 * 30 && (KeepUp.enabled(owner) || pr.keepUp) && KeepUp.onSafeGround(owner)) {
					Vec3 sp = spawnSpot(owner);
					w.teleportTo(sp.x, sp.y, sp.z);
				}
			}

			if (ps.tick % 20 == 0) {
				w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				w.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0, false, false, false));
				w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0, false, false, false));
				ensureHitbox(sl, w);
				if (w.getHealth() < w.getMaxHealth()) w.heal(w.getTarget() == null ? 4.0f : 1.8f);

				// Starlight Mend & Astral Bubble check even out of direct targeting!
				if (!w.isOrderedToSit() && ps.mendCd <= 0 && owner.distanceTo(w) <= 18) {
					boolean needHeal = owner.getHealth() < owner.getMaxHealth() * 0.80f
						|| owner.hasEffect(MobEffects.POISON) || owner.hasEffect(MobEffects.WITHER)
						|| owner.hasEffect(MobEffects.WEAKNESS) || owner.hasEffect(MobEffects.BLINDNESS);
					if (!needHeal) {
						for (var ally : Crew.mine(owner, 16)) {
							if (ally.getHealth() < ally.getMaxHealth() * 0.75f) { needHeal = true; break; }
						}
					}
					if (needHeal) castConstellationMend(sl, owner, w, ps);
				}

				Bonds.Memo bm = Bonds.of(owner.getUUID(), KEY);
				Bonds.noteMet(s, bm);
				if (ps.tick % 1200 == 0) {
					bm.minutesTogether++;
					int before = Roster.bondLevel(bm.pts);
					Bonds.gain(owner.getUUID(), KEY, 8); Bonds.touch();
					int after = Roster.bondLevel(bm.pts);
					if (after > before) owner.sendSystemMessage(Component.literal("Your bond with Lyra is now level " + after + ".").withColor(COLOR));
				}
			}

			// Ambient sparkles (respects Particles toggle)
			if (pr.particles && ps.tick % 10 == 0) {
				if (pr.auraOwned && pr.auraOn) {
					sl.sendParticles(DUST_STAR, w.getX(), w.getY() + 1.3, w.getZ(), 3, 0.55, 0.45, 0.55, 0.01);
					sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.6, w.getZ(), 2, 0.4, 0.3, 0.4, 0.01);
				} else if (ps.tick % 20 == 0) {
					sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.4, w.getZ(), 1, 0.35, 0.3, 0.35, 0.01);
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

			// Ambient & Cecil/Emma/Allie banter
			if (!pr.quiet && --ps.chatterCd <= 0) {
				ps.chatterCd = 850 + ThreadLocalRandom.current().nextInt(650);
				if (w.getTarget() == null && owner.distanceTo(w) <= 18 && !Chatter.hushed(owner)) {
					var allies = Crew.mine(owner, 18);
					boolean hasCecil = allies.stream().anyMatch(f -> f.entityTags().contains("bm.cepet"));
					boolean hasEmma  = allies.stream().anyMatch(f -> f.entityTags().contains("bm.empet"));
					boolean hasAllie = allies.stream().anyMatch(f -> f.entityTags().contains("bm.aapet"));
					if (hasCecil && ThreadLocalRandom.current().nextInt(2) == 0) {
						owner.sendSystemMessage(Component.literal(CECIL_BANTER[ThreadLocalRandom.current().nextInt(CECIL_BANTER.length)]).withColor(0xD8B4FF));
					} else if (hasEmma && ThreadLocalRandom.current().nextInt(3) == 0) {
						owner.sendSystemMessage(Component.literal(EMMA_BANTER[ThreadLocalRandom.current().nextInt(EMMA_BANTER.length)]).withColor(0xFFB8E4));
					} else if (hasAllie && ThreadLocalRandom.current().nextInt(3) == 0) {
						owner.sendSystemMessage(Component.literal(ALLIE_BANTER[ThreadLocalRandom.current().nextInt(ALLIE_BANTER.length)]).withColor(0xFFE09E));
					} else {
						Speech.say(w, KEY, "Lyra", COLOR, IDLE_QUIPS[ThreadLocalRandom.current().nextInt(IDLE_QUIPS.length)], owner, Chatter.Kind.IDLE);
					}
				}
			}

			String expr = ps.castAnim > 0 ? "_cast" : ps.happyAnim > 0 ? "_happy" : (ps.blinkTicks > 0 ? "_blink" : "");
			int stBits = (w.isOrderedToSit() ? ST_SIT : 0)
				| (ps.walking ? ST_WALK : 0)
				| (ps.atkAnim > 0 ? ST_ATK : 0)
				| (ps.happyAnim > 0 ? ST_HAPPY : 0)
				| (ps.castAnim > 0 ? ST_CAST : 0);
			if (stBits != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal)) {
				ps.lastSyncedState = stBits; ps.lastSyncedPal = ps.pal; ps.lastSyncedExpr = expr;
				syncRigItems(sl, ps.parts, ps.pal, stBits, expr);
			} else if (!expr.equals(ps.lastSyncedExpr)) {
				ps.lastSyncedExpr = expr;
				syncHeadExpr(sl, ps.parts, ps.pal, stBits, expr);
			}
		}
		for (ServerPlayer ap : across) {
			dismissAllFor(ap);
			if (ap.isAlive() && !ap.isSpectator()) summonPet(ap);
		}
	}

	// ================================================================ MYTHICAL TIER III HEALER + STARFALL COMBAT
	private static void castConstellationMend(ServerLevel sl, ServerPlayer owner, Wolf w, PetState ps) {
		ps.mendCd = 360; // 18s
		ps.castAnim = 32;
		sl.playSound(null, w.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.75f, 1.55f);
		sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.45f);
		// Shimmering constellation ring around player & Lyra!
		for (int i = 0; i < 24; i++) {
			double a = i * Math.PI * 2.0 / 24.0;
			sl.sendParticles(i % 2 == 0 ? DUST_STAR : DUST_GOLD, owner.getX() + Math.cos(a) * 2.6, owner.getY() + 0.5, owner.getZ() + Math.sin(a) * 2.6, 1, 0, 0, 0, 0);
		}
		sl.sendParticles(ParticleTypes.END_ROD, owner.getX(), owner.getY() + 1.2, owner.getZ(), 18, 0.6, 0.7, 0.6, 0.05);
		// Heal + Cleanse + Astral Bubble!
		owner.heal(8.0f);
		owner.removeEffect(MobEffects.POISON);
		owner.removeEffect(MobEffects.WITHER);
		owner.removeEffect(MobEffects.WEAKNESS);
		owner.removeEffect(MobEffects.SLOWNESS);
		owner.removeEffect(MobEffects.BLINDNESS);
		owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 140, 1, true, false, true));
		owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 240, 1, true, false, true));
		for (var ally : Crew.mine(owner, 18)) {
			ally.heal(25.0f);
			ally.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 140, 1, true, false, true));
			ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 160, 0, true, false, true));
		}
		if (!of(owner).quiet && ThreadLocalRandom.current().nextInt(2) == 0) {
			Speech.say(w, KEY, "Lyra", COLOR, "Astral Bubble, up! Don't worry, I've got you!", owner, Chatter.Kind.REACT);
		}
	}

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

		// 1. Starlight Bolt (basic ranged starlight cast)
		if (dist <= 18.0 && ps.boltCd <= 0) {
			ps.boltCd = 44; // 2.2s
			ps.atkAnim = 14;
			Vec3 start = w.position().add(0, 1.35, 0);
			Vec3 aim = tgt.position().add(0, tgt.getBbHeight() * 0.5, 0);
			Vec3 vel = aim.subtract(start).normalize().scale(0.95);
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
			if (d != null) {
				d.setPos(start.x, start.y, start.z);
				d.setItemTransform(ItemDisplayContext.FIXED);
				ItemStack is = new ItemStack(Items.PAPER);
				is.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "sm_starbolt"));
				d.setItemStack(is);
				((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.75f, 0.75f, 0.75f), new Quaternionf()));
				sl.addFreshEntity(d);
				int bondBonus = Math.min(6, Roster.bondLevel(Bonds.of(owner.getUUID(), KEY).pts) / 15);
				BOLTS.add(new StarBolt(sl, d, owner.getUUID(), w.getUUID(), tgt.getUUID(), start, vel, 13.5f + bondBonus));
				sl.sendParticles(DUST_STAR, start.x, start.y, start.z, 8, 0.2, 0.2, 0.2, 0.03);
				sl.playSound(null, BlockPos.containing(start), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.55f);
			}
		}

		// 2. Starfall Shower (Mythical choreographed 5-star meteor cascade!)
		if (dist <= 18.0 && ps.starfallCd <= 0) {
			ps.starfallCd = 400; // 20s
			ps.castAnim = 38;
			final Vec3 zone = tgt.position();
			sl.playSound(null, w.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.8f, 1.45f);
			sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.8, w.getZ(), 24, 0.5, 0.5, 0.5, 0.08);
			for (int i = 0; i < 5; i++) {
				final int idx = i;
				Duo.later(6 + i * 5, () -> {
					if (!w.isAlive() || w.level() != sl) return;
					double a = idx * (Math.PI * 2.0 / 5.0);
					double r = idx == 0 ? 0.0 : 2.3;
					Vec3 hit = zone.add(Math.cos(a) * r, 0.1, Math.sin(a) * r);
					// Draw sparkling falling comet streak from y+7 down to impact!
					for (int s = 0; s < 10; s++) {
						double frac = s / 9.0;
						sl.sendParticles(s % 2 == 0 ? DUST_GOLD : DUST_STAR,
							hit.x + (1.0 - frac) * 1.4, hit.y + (1.0 - frac) * 6.5, hit.z + (1.0 - frac) * 0.8, 1, 0, 0, 0, 0);
					}
					sl.sendParticles(ParticleTypes.END_ROD, hit.x, hit.y + 0.5, hit.z, 18, 0.55, 0.4, 0.55, 0.09);
					sl.sendParticles(DUST_DAWN, hit.x, hit.y + 0.4, hit.z, 14, 0.6, 0.3, 0.6, 0.04);
					sl.playSound(null, BlockPos.containing(hit), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.25f + idx * 0.08f);
					sl.playSound(null, BlockPos.containing(hit), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 0.65f, 1.15f);
					for (Mob m : sl.getEntitiesOfClass(Mob.class, new net.minecraft.world.phys.AABB(hit, hit).inflate(3.2),
						m -> m.isAlive() && net.blackmarket.companion.gear.Kit.hostile(m) && !Foes.spared(m, owner))) {
						HeroArts.dealFairDamage(sl, owner, m, 11.5f, 8.5f);
						if (!HeroArts.isBoss(m)) m.addEffect(new MobEffectInstance(MobEffects.GLOWING, 80, 0));
						if (!m.isAlive()) { Bonds.gain(owner.getUUID(), KEY, 4); Bonds.touch(); }
					}
				});
			}
		}
	}

	private static void tickBolts() {
		for (var it = BOLTS.iterator(); it.hasNext(); ) {
			StarBolt b = it.next();
			b.life++;
			if (b.disp == null || b.disp.isRemoved() || b.life > 32) {
				if (b.disp != null && !b.disp.isRemoved()) b.disp.discard();
				it.remove();
				continue;
			}
			// Gentle homing steer toward target
			if (b.targetId != null && b.lv.getEntity(b.targetId) instanceof LivingEntity t && t.isAlive()) {
				Vec3 want = t.position().add(0, t.getBbHeight() * 0.5, 0).subtract(b.pos).normalize().scale(0.95);
				b.vel = b.vel.lerp(want, 0.24);
			}
			b.pos = b.pos.add(b.vel);
			b.disp.setPos(b.pos.x, b.pos.y, b.pos.z);
			b.disp.setYRot((b.life * 28f) % 360f);
			b.lv.sendParticles(b.life % 2 == 0 ? DUST_STAR : DUST_GOLD, b.pos.x, b.pos.y, b.pos.z, 1, 0.08, 0.08, 0.08, 0);
			ServerPlayer owner = b.lv.getServer().getPlayerList().getPlayer(b.ownerId);
			Entity caster = b.lv.getEntity(b.casterId);
			boolean hitBlk = !b.lv.getBlockState(BlockPos.containing(b.pos)).getCollisionShape(b.lv, BlockPos.containing(b.pos)).isEmpty();
			List<LivingEntity> foes = b.lv.getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(b.pos, b.pos).inflate(1.25),
				le -> le.isAlive() && le != owner && le != caster && !(le instanceof TamableAnimal ta && owner != null && ta.getOwner() == owner)
					&& (owner == null || !Foes.spared(le, owner)));
			if (!foes.isEmpty() || hitBlk) {
				for (LivingEntity foe : foes) {
					if (owner != null) {
						HeroArts.dealFairDamage(b.lv, owner, foe, b.dmg, 11.0f);
						if (!foe.isAlive()) { Bonds.gain(owner.getUUID(), KEY, 4); Bonds.touch(); }
					}
				}
				b.lv.sendParticles(ParticleTypes.END_ROD, b.pos.x, b.pos.y, b.pos.z, 12, 0.35, 0.35, 0.35, 0.06);
				b.lv.playSound(null, BlockPos.containing(b.pos), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65f, 1.65f);
				b.disp.discard();
				it.remove();
			}
		}
	}

	// ================================================================ INTERACTIONS (CLAUDE'S EXACT PET & FEED RULES!)
	private static void toggleSit(ServerPlayer p, Wolf w, PetState ps) {
		boolean toSit = !w.isOrderedToSit();
		if (toSit && Duel.blockSit(w)) return;
		w.setOrderedToSit(toSit);
		w.setInSittingPose(toSit);
		w.getNavigation().stop();
		if (toSit) w.setTarget(null);
		if (ps != null) ps.lastSyncedState = -1;
		if (p.level() instanceof ServerLevel sl) {
			sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, toSit ? 0.95f : 1.35f);
		}
		Speech.say(w, KEY, "Lyra", COLOR, toSit ? "Ooh, study break! I'll hover right here and review my star charts!" : "Pages closed! Ready to adventure again!", p, Chatter.Kind.ANSWER);
	}

	private static void petMage(ServerPlayer p, Wolf w, PetState ps) {
		if (Life.now - PETTED.getOrDefault(w.getUUID(), -100) < 10) return;
		PETTED.put(w.getUUID(), Life.now);
		ps.happyAnim = 42;
		ps.lastSyncedState = -1;
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		m.pets++;
		if (p.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.95, w.getZ(), 5, 0.35, 0.3, 0.35, 0.02);
			sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.55f);
		}
		if (Life.now - m.lastPetGain > 600) {
			m.lastPetGain = Life.now;
			Bonds.gain(p.getUUID(), KEY, 1);
			Speech.note(p, w, Component.literal("+1 bond").withColor(0x80FF40));
		}
		Bonds.touch();
		String[] lines = {
			"Hehe—careful, you're gonna knock my hood crooked! ...Okay, maybe one more pat.",
			"(her constellation halo spins happily with tiny gold sparkles!)",
			"Aww, thank you! You're way nicer than the grumpy witches back at the tower!"
		};
		Speech.say(w, KEY, "Lyra", COLOR, lines[ThreadLocalRandom.current().nextInt(lines.length)], p, Chatter.Kind.ANSWER);
	}

	private static boolean tryFeedOrGift(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		if (held == null || held.isEmpty()) return false;
		if (Bond100.is(held)) {
			p.sendOverlayMessage(Component.literal("You can't give away a Bond 100 Heirloom.").withColor(0xFFE08A));
			return true;
		}
		String bm = ChaosGem.bmId(held);
		boolean isFood = held.has(DataComponents.FOOD) && (bm == null || held.is(Items.GOLDEN_APPLE) || held.is(Items.ENCHANTED_GOLDEN_APPLE));
		boolean isGift = bm == null && (held.is(Items.AMETHYST_SHARD) || held.is(Items.GLOWSTONE_DUST) || held.is(Items.PRISMARINE_CRYSTALS)
			|| held.is(Items.GOLD_INGOT) || held.is(Items.DIAMOND) || held.is(Items.NETHER_STAR));
		if (!isFood && !isGift) return false;
		if (!(w.level() instanceof ServerLevel sl)) return false;

		long day = sl.getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		String itemName = held.getHoverName().getString();

		if (isGift) {
			if (m.lastGiftDay == day && sl.getGameTime() - m.lastGiftAt < 24000L) {
				ps.happyAnim = 24;
				Speech.say(w, KEY, "Lyra", COLOR, "Whoa, my pockets are already overflowing with shiny things today! Save that " + itemName + " for tomorrow!", p, Chatter.Kind.ANSWER);
				Speech.note(p, w, Component.literal("one gift a day").withColor(0xAAAAAA));
				return true;
			}
			if (!p.getAbilities().instabuild) held.shrink(1);
			m.lastGiftDay = day; m.lastGiftAt = sl.getGameTime();
			int xp = held.is(Items.NETHER_STAR) ? 14 : (held.is(Items.AMETHYST_SHARD) || held.is(Items.DIAMOND) ? 12 : 9);
			w.heal(35.0f);
			ps.happyAnim = 46;
			Bonds.gain(p.getUUID(), KEY, xp); Bonds.touch();
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.95, w.getZ(), 7, 0.4, 0.35, 0.4, 0.02);
			sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.5, w.getZ(), 14, 0.4, 0.4, 0.4, 0.05);
			sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.5f);
			Speech.say(w, KEY, "Lyra", COLOR, held.is(Items.AMETHYST_SHARD)
				? "AMETHYST?! Ooh, my Grimoire LOVES these! Thank you, thank you!!"
				: "Ooh, " + itemName + "! It's so sparkly—I'll tuck it right inside my star-pouch!", p, Chatter.Kind.ANSWER);
			Speech.note(p, w, Component.literal("+" + xp + " bond").withColor(0xFFE066));
			return true;
		}

		// Food: strictly 1 meal per in-game day (matching Claude's Touch.java)
		if (m.lastFedDay == day) {
			ps.happyAnim = 24;
			Speech.say(w, KEY, "Lyra", COLOR, "Hehe, I'm still super full from earlier! Save that " + itemName + " for tomorrow!", p, Chatter.Kind.ANSWER);
			Speech.note(p, w, Component.literal("one meal a day").withColor(0xAAAAAA));
			return true;
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastFedDay = day;
		boolean sweet = held.is(Items.SWEET_BERRIES) || held.is(Items.GLOW_BERRIES) || held.is(Items.COOKIE) || held.is(Items.PUMPKIN_PIE) || held.is(Items.HONEY_BOTTLE) || held.is(Items.GOLDEN_APPLE);
		int xp = sweet ? 12 : 8;
		w.heal(28.0f);
		ps.happyAnim = 42;
		Bonds.gain(p.getUUID(), KEY, xp); Bonds.touch();
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.95, w.getZ(), 6, 0.4, 0.35, 0.4, 0.02);
		sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, 1.4f);
		Speech.say(w, KEY, "Lyra", COLOR, sweet
			? "Ooh, " + itemName + "!! Sweet snacks make my starlight spells twice as bright!"
			: "Mmm, thank you! Even starlight mages can't cast on an empty stomach!", p, Chatter.Kind.ANSWER);
		Speech.note(p, w, Component.literal("+" + xp + " bond").withColor(sweet ? 0xFFE066 : 0x80FF40));
		return true;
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
		boolean out = isOut(p);
		Wolf w = findActivePet(p);
		int bond = Roster.bondLevel(Bonds.of(p.getUUID(), KEY).pts);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		String modeStr = fmode == 0 ? "Aggressive" : fmode == 1 ? "Neutral" : "Passive";

		List<DialogBody> body = List.of(
			new PlainMessage(txt("\u2726 MYTHICAL FOLLOWER", 0xF0C8FF, true).append(txt("  ·  Innate Tier V  ·  Bond " + bond + "/100", 0xE8E0F8, false)), 320),
			new PlainMessage(txt("The good, starry-eyed counterpart to the Watchful Witch. Casts Starlight Bolts, Constellation Mend & Astral Bubble (party heal + cleanse + shield), and Starfall Shower.", 0xD2C4F0, false), 320),
			new PlainMessage(txt("Status: ", 0xAAAAAA, false).append(txt(out ? (w != null && w.isOrderedToSit() ? "Hovering (Study Break)" : "Adventuring with you") : "Tucked inside her Grimoire", out ? 0x7AFF9A : 0xCCCCCC, true))
				.append(txt("  ·  Combat: ", 0xAAAAAA, false)).append(txt(modeStr, 0xFFE680, true)), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		if (out) {
			acts.add(btn(txt(w != null && w.isOrderedToSit() ? "Resume Following" : "Sit / Study Break", COLOR, true), "Toggle stay / follow", CODE_SIT, 148));
			acts.add(btn(txt("Send Home", 0xFF9A8A, false), "Dismiss Lyra back to her Grimoire", CODE_HOME, 148));
		} else {
			acts.add(btn(txt("Call Lyra", COLOR, true), "Summon Lyra, the Starlight Mage", CODE_TOGGLE, 148));
		}
		acts.add(btn(txt("Wardrobe", 0xFFE680, false), "Celestial Dawn Shiny & 4 Starlight Robes", CODE_WARDROBE, 148));
		acts.add(btn(txt("Settings", 0xD8D0F0, false), "Combat stance, quiet mode, keep up & particles", CODE_SETTINGS, 148));
		acts.add(btn(txt("<< Partners", 0xB898FF, false), "Back to Partners", CODE_REROLL_BACK, 148));

		CommonDialogData cd = new CommonDialogData(txt("Lyra, the Starlight Mage", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openWardrobe(ServerPlayer p) {
		Profile pr = of(p);
		int gems = ChaosGem.score(p.level().getServer(), p, "bm.gems");
		List<DialogBody> body = List.of(
			new PlainMessage(txt("Lyra's Wardrobe  ·  Gems: " + gems, 0xFFE680, true), 320),
			new PlainMessage(txt("Collect Celestial Dawn (Shiny) or 4 Starlight robes & her Constellation Aura.", 0xD2C4F0, false), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		if (pr.shinyOwned) {
			acts.add(btn(txt((pr.shinyOn ? "\u2714 " : "") + "Shiny: Celestial Dawn", 0xFFB8EC, true), "Toggle Celestial Dawn Shiny form", CODE_SHINY_TOG, 148));
		} else {
			acts.add(btn(txt("Unlock Shiny (" + SHINY_COST + " Gems)", 0xFFD88A, false), "Or 1-in-25 chance when summoned!", CODE_SHINY_BUY, 148));
		}
		for (int i = 0; i < COSM_NAMES.length; i++) {
			boolean owned = i == 0 || (pr.ownedCosmetics & (1 << i)) != 0;
			boolean active = !pr.shinyOn && pr.cosmetic == i;
			String lbl = (active ? "\u2714 " : "") + COSM_NAMES[i] + (owned ? "" : " (" + COSM_COSTS[i] + "g)");
			acts.add(btn(txt(lbl, COSM_COLS[i], active), owned ? "Equip robe" : "Purchase with Gems", CODE_COSM_BASE + i, 148));
		}
		acts.add(btn(txt((pr.auraOwned ? (pr.auraOn ? "\u2714 " : "") + "Starlight Aura" : "Starlight Aura (" + AURA_COST + "g)"), 0xC898FF, pr.auraOn),
			"Orbiting starlight sparkle trail", CODE_AURA, 148));
		acts.add(btn(txt("<< Back", 0xCCCCCC, false), "Return to Lyra's menu", CODE_MENU, 148));
		CommonDialogData cd = new CommonDialogData(txt("Lyra · Wardrobe", 0xFFE680, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openSettings(ServerPlayer p) {
		Profile pr = of(p);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		List<DialogBody> body = List.of(new PlainMessage(txt("Adjust Lyra's behavior and visual effects.", 0xD2C4F0, false), 300));
		List<ActionButton> acts = List.of(
			btn(txt((fmode == 0 ? "\u2714 " : "") + "Aggressive", 0xFF8888, fmode == 0), "Fights hostiles automatically", CODE_MODE_AGG, 148),
			btn(txt((fmode == 1 ? "\u2714 " : "") + "Neutral", 0xFFE680, fmode == 1), "Defends you & fights what you hit", CODE_MODE_NEU, 148),
			btn(txt((fmode == 2 ? "\u2714 " : "") + "Passive", 0x88FFAA, fmode == 2), "Never attacks (still heals you!)", CODE_MODE_PAS, 148),
			btn(txt("Chatter: " + (pr.quiet ? "Quiet" : "On"), pr.quiet ? 0xAAAAAA : COLOR, false), "Toggle Lyra's chatter", CODE_QUIET, 148),
			btn(txt("Keep Up: " + (pr.keepUp ? "On" : "Off"), pr.keepUp ? 0x7AFF9A : 0xAAAAAA, false), "Teleport beside you if far", CODE_KEEPUP, 148),
			btn(txt("Particles: " + (pr.particles ? "On" : "Off"), pr.particles ? COLOR : 0xAAAAAA, false), "Toggle ambient sparkles", CODE_PARTICLES, 148),
			btn(txt("<< Back", 0xCCCCCC, false), "Return to Lyra's menu", CODE_MENU, 148)
		);
		CommonDialogData cd = new CommonDialogData(txt("Lyra · Settings", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	public static boolean handleAction(ServerPlayer p, int code) {
		if (code < CODE_TOGGLE || code > CODE_REROLL_BACK) return false;
		MinecraftServer s = p.level().getServer();
		Profile pr = of(p);
		switch (code) {
			case CODE_TOGGLE -> togglePet(p);
			case CODE_MENU -> openMenu(p);
			case CODE_SIT -> { Wolf w = findActivePet(p); if (w != null) toggleSit(p, w, PETS.get(w.getUUID())); }
			case CODE_HOME -> dismissAllFor(p);
			case CODE_BACK_PACK -> {
				if (pr.packed) {
					pr.packed = false; touch(); save();
					ItemStack it = makeSummonItem();
					if (!p.getInventory().add(it)) Life.give(p, it);
					p.sendOverlayMessage(Component.literal("Took Lyra's Starlight Grimoire off your Rat Pack.").withColor(COLOR));
				}
			}
			case CODE_SWAP -> {
				dismissAllFor(p);
				if (s != null) Duo.later(1, () -> ChaosGem.runAs(s, p, "function bm:p282/call"));
			}
			case CODE_WARDROBE -> openWardrobe(p);
			case CODE_SETTINGS -> openSettings(p);
			case CODE_SHINY_BUY -> {
				int g = ChaosGem.score(s, p, "bm.gems");
				if (g < SHINY_COST) p.sendOverlayMessage(Component.literal("Need " + SHINY_COST + " Gems.").withColor(0xFF8888));
				else {
					ChaosGem.setScore(s, p, "bm.gems", g - SHINY_COST);
					pr.shinyOwned = true; pr.shinyOn = true; touch(); save();
					p.sendOverlayMessage(Component.literal("\u2726 Unlocked Celestial Dawn Shiny form!").withColor(0xFFB8EC));
				}
				openWardrobe(p);
			}
			case CODE_SHINY_TOG -> {
				if (pr.shinyOwned) { pr.shinyOn = !pr.shinyOn; touch(); save(); }
				openWardrobe(p);
			}
			case CODE_AURA -> {
				if (!pr.auraOwned) {
					int g = ChaosGem.score(s, p, "bm.gems");
					if (g < AURA_COST) p.sendOverlayMessage(Component.literal("Need " + AURA_COST + " Gems.").withColor(0xFF8888));
					else { ChaosGem.setScore(s, p, "bm.gems", g - AURA_COST); pr.auraOwned = true; pr.auraOn = true; touch(); save(); }
				} else { pr.auraOn = !pr.auraOn; touch(); save(); }
				openWardrobe(p);
			}
			case CODE_QUIET -> { pr.quiet = !pr.quiet; touch(); save(); openSettings(p); }
			case CODE_KEEPUP -> { pr.keepUp = !pr.keepUp; touch(); save(); openSettings(p); }
			case CODE_PARTICLES -> { pr.particles = !pr.particles; touch(); save(); openSettings(p); }
			case CODE_MODE_AGG, CODE_MODE_NEU, CODE_MODE_PAS -> {
				int m = code == CODE_MODE_AGG ? 0 : code == CODE_MODE_NEU ? 1 : 2;
				ChaosGem.setScore(s, p, "bm.fmode", m);
				openSettings(p);
			}
			case CODE_REROLL_BACK -> { if (s != null) ChaosGem.runAs(s, p, "function bm:p179/w/open"); }
			default -> {
				if (code >= CODE_COSM_BASE && code < CODE_COSM_BASE + COSM_NAMES.length) {
					int idx = code - CODE_COSM_BASE;
					boolean owned = idx == 0 || (pr.ownedCosmetics & (1 << idx)) != 0;
					if (!owned) {
						int g = ChaosGem.score(s, p, "bm.gems");
						if (g < COSM_COSTS[idx]) { p.sendOverlayMessage(Component.literal("Need " + COSM_COSTS[idx] + " Gems.").withColor(0xFF8888)); openWardrobe(p); return true; }
						ChaosGem.setScore(s, p, "bm.gems", g - COSM_COSTS[idx]);
						pr.ownedCosmetics |= (1 << idx);
					}
					pr.cosmetic = idx; pr.shinyOn = false; touch(); save();
					openWardrobe(p);
				}
			}
		}
		return true;
	}

	// ================================================================ ADMIN COMMAND
	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		return Commands.literal("mage")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			.then(Commands.literal("encounter").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				boolean ok = startWildEncounter(p, true);
				ctx.getSource().sendSuccess(() -> Component.literal(ok ? "Spawned wild Starlight Mage encounter ahead!" : "Wild encounter already active.").withColor(COLOR), false);
				return ok ? 1 : 0;
			}))
			.then(Commands.literal("grant").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				grantTo(p, true);
				return 1;
			}))
			.then(Commands.literal("summon").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				if (!owns(p)) grantTo(p, false);
				summonPet(p);
				return 1;
			}))
			.then(Commands.literal("shiny").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p);
				pr.shinyOwned = true; pr.shinyOn = !pr.shinyOn; touch(); save();
				p.sendSystemMessage(Component.literal("Lyra Celestial Dawn Shiny: " + (pr.shinyOn ? "ON" : "OFF")).withColor(0xFFB8EC));
				return 1;
			}))
			.then(Commands.literal("reset").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				dismissAllFor(p);
				WildEncounter we = WILD.remove(p.getUUID());
				if (we != null) cleanupWild(p.level().getServer(), we);
				DATA.players.remove(p.getUUID().toString());
				touch(); save();
				p.sendSystemMessage(Component.literal("Reset Lyra progress for " + p.getName().getString()).withColor(0xFF9A8A));
				return 1;
			}));
	}
}
