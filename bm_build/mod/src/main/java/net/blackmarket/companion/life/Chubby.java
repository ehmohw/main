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
 * 8.3e: CHUBBY, THE SNOWMAN — Mythical Follower #83.
 *
 * - Innate Tier V Mythical follower (no Queen Ava's Honours required, excluded from Ava's Honours,
 *   animated iridescent opal borders in Party HUD & Follower Dex).
 * - Post-Game Hard-Mode Unlock: joyful, dancing, muscle-flexing counterpart to the Malevolent Snowbeast!
 *   Requires carrying the Frostbitten Token (`tok_frost`, inventory OR Rat Pack — NEVER consumed!).
 * - Signature Mechanic:
 *     - Kind/Idle: Plump goofy snowman with tall black mistletoe tophat, 3 coal buttons, crimson bowtie,
 *       and a large glowing Star Staff. LOVES to dance (spontaneously dances, dances after victories, and
 *       dances whenever you crouch-dance with him!).
 *     - BUFFED COMBAT MODE: When battle starts (or a Snowbeast appears!), he packs snow onto his arms
 *       making them HUGE and muscular, switches to a fierce angry glare, and aggressively swings his
 *       glowing Star Staff like a heavy Star-Mace! Deals bonus grudge damage against Snowbeasts!
 */
public final class Chubby {
	private Chubby() {}

	public static final String KEY           = "chubby";
	public static final String HOST_TAG      = "bm.cbpet";
	public static final String ITEM_ID       = "chubby_tophat";
	public static final String DOLL_ID       = "cb_doll";
	public static final String GOLD_DOLL_ID  = "cb_gold_doll";
	public static final int    COLOR         = 0xBCEEFF;

	// Action trigger codes: 101030..101059
	public static final int CODE_TOGGLE      = 101030;
	public static final int CODE_MENU        = 101031;
	public static final int CODE_SIT         = 101032;
	public static final int CODE_HOME        = 101033;
	public static final int CODE_BACK_PACK   = 101034;
	public static final int CODE_SWAP        = 101035; // Full House swap -> send Chubby home -> p282/call
	public static final int CODE_WARDROBE    = 101036;
	public static final int CODE_SETTINGS    = 101037;
	public static final int CODE_SHINY_BUY   = 101038;
	public static final int CODE_SHINY_TOG   = 101039;
	public static final int CODE_COSM_BASE   = 101040; // 101040..101044
	public static final int CODE_AURA        = 101045;
	public static final int CODE_QUIET       = 101046;
	public static final int CODE_KEEPUP      = 101047;
	public static final int CODE_PARTICLES   = 101048;
	public static final int CODE_MODE_AGG    = 101049;
	public static final int CODE_MODE_NEU    = 101050;
	public static final int CODE_MODE_PAS    = 101051;
	public static final int CODE_BUFF_CYCLE  = 101052; // 0=Auto (Buffs in combat), 1=Always Kind, 2=Always Buffed
	public static final int CODE_DANCE_NOW   = 101053;

	public static final int ST_SIT   = 1 << 0;
	public static final int ST_WALK  = 1 << 1;
	public static final int ST_ATK   = 1 << 2;
	public static final int ST_HAPPY = 1 << 3;
	public static final int ST_DANCE = 1 << 4;
	public static final int ST_BUFF  = 1 << 5;
	public static final int ST_ULT   = 1 << 6;

	private static final String[] PART_ROLES = { "body", "head", "hat", "armr", "arml", "staff" };
	private static final String[] COSM_NAMES = {
		"Classic Frosty (Default)", "Gingerbread Hearth", "Royal Winter", "Evergreen Lodge", "Candy Cane Party"
	};
	private static final int[] COSM_COSTS = { 0, 12, 14, 16, 14 };
	private static final int[] COSM_COLS  = { 0xBCEEFF, 0xF5D2A8, 0x7EB8FF, 0x8CE29E, 0xFFA4CA };
	private static final int SHINY_COST   = 24;
	private static final int AURA_COST    = 18;

	private static final DustParticleOptions DUST_SNOW = new DustParticleOptions(0xE8F8FF, 1.35f);
	private static final DustParticleOptions DUST_STAR = new DustParticleOptions(0xFFE464, 1.45f);
	private static final DustParticleOptions DUST_FROST = new DustParticleOptions(0x78E4FF, 1.40f);

	private static final String[] IDLE_QUIPS = {
		"Do you like my mistletoe tophat?! Fresh snow every morning, polished buttons, ready to boogie!",
		"Watch this! Left foot, right foot, spin the star wand—WOOHOO!",
		"I'm a lover, not a fighter! ...Unless somebody picks on my friends. Or is a Snowbeast. ESPECIALLY a Snowbeast.",
		"Fun fact: this glowing star wand is great for lighting up dark caves AND bonking rude monsters!",
		"Wait—is my bowtie straight? Can't go adventuring with a crooked bowtie!"
	};
	private static final String[] BUFF_QUIPS = {
		"OH, NOW YOU'VE DONE IT! *packs two boulders of snow onto his biceps* STAR-MACE TIME!!",
		"Don't make the snowman angry! Nobody likes the snowman when he's BUFF!",
		"My bowtie stays neat, my tophat stays tall, and YOUR FACE MEETS MY STAR-MACE!"
	};
	private static final String[] SNOWBEAST_QUIPS = {
		"A SNOWBEAST?! OH HO HO—HOLD MY MISTLETOE, I'VE BEEN WAITING ALL WINTER FOR THIS!!",
		"YOU GIVE GOOD SNOWMEN A BAD NAME!! TASTE MY MUSCULAR STAR-MACE!!"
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
		int buffMode; // 0=Auto, 1=Always Kind, 2=Always Buff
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
		SAVE_PATH = s.getWorldPath(LevelResource.ROOT).resolve("bmcompanion_chubby.json");
		DATA = new SaveBlob();
		if (Files.exists(SAVE_PATH)) {
			try {
				SaveBlob b = GSON.fromJson(Files.readString(SAVE_PATH, StandardCharsets.UTF_8), SaveBlob.class);
				if (b != null && b.players != null) DATA = b;
			} catch (Exception e) {
				BMCompanion.LOG.warn("Chubby: failed reading save file", e);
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
		float yaw;
		String pal = "std";
		boolean buffed;
		int buffHold;
		int danceTicks;
		int crouchStreak;
		boolean lastOwnerSneak;
		int tick;
		int maceCd, bashCd, ultCd, chatterCd = 420;
		int atkAnim, happyAnim, ultTick;
		Vec3 ultCenter;
		int blinkTimer = 75, blinkTicks;
		int lastSyncedState = -1;
		String lastSyncedPal = "";
		String lastSyncedExpr = "";
		boolean lastSyncedBuff;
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
		int stage;
		int dances;
		boolean lastSneak;
		final List<UUID> ambush = new ArrayList<>();
		WildEncounter(ServerLevel lv, UUID player, Vec3 anchor, float yaw) {
			this.level = lv; this.player = player; this.anchor = anchor; this.yaw = yaw;
		}
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<UUID, WildEncounter> WILD = new HashMap<>();
	private static final Map<UUID, Long> LAST_WILD_ATTEMPT = new HashMap<>();
	private static final Map<UUID, Long> LAST_INTERACT = new HashMap<>();
	private static final Map<UUID, Integer> PET_CD = new HashMap<>();

	// ================================================================ INIT
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			load(s);
			PETS.clear();
			WILD.clear();
			LAST_WILD_ATTEMPT.clear();
			LAST_INTERACT.clear();
			PET_CD.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			save();
			cleanupAllWild();
			PETS.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(Chubby::tick);

		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			ItemStack st = sp.getItemInHand(hand);
			if (!ITEM_ID.equals(ChaosGem.bmId(st))) return InteractionResult.PASS;
			if (sp.isShiftKeyDown()) openMenu(sp);
			else togglePet(sp);
			return InteractionResult.SUCCESS;
		});

		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			ItemStack st = sp.getItemInHand(hand);
			if (!ITEM_ID.equals(ChaosGem.bmId(st))) return InteractionResult.PASS;
			if (sp.isShiftKeyDown()) openMenu(sp);
			else togglePet(sp);
			return InteractionResult.SUCCESS;
		});

		UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer sp)) return InteractionResult.PASS;
			if (entity instanceof Interaction inter && inter.entityTags().contains("bm.cb_wild_hit")) {
				return handleWildClick(sp, inter);
			}
			Wolf w = resolveChubbyWolf(entity);
			if (w == null) return InteractionResult.PASS;
			if (w.entityTags().contains(Rooms.PET)) {
				sp.sendOverlayMessage(txt("Chubby is doing a happy jig in his room!", COLOR, false));
				return InteractionResult.SUCCESS;
			}
			PetState ps = PETS.get(w.getUUID());
			if (ps == null || !ps.owner.equals(sp.getUUID())) return InteractionResult.PASS;
			long now = sp.level().getGameTime();
			if (now - LAST_INTERACT.getOrDefault(sp.getUUID(), -99L) < 5L) return InteractionResult.SUCCESS;
			LAST_INTERACT.put(sp.getUUID(), now);

			ItemStack held = sp.getMainHandItem();
			if (sp.isShiftKeyDown() && held.isEmpty()) {
				petFollower(sp, w, ps);
				return InteractionResult.SUCCESS;
			}
			if (!held.isEmpty() && tryFeed(sp, w, ps, held)) {
				return InteractionResult.SUCCESS;
			}
			toggleSit(sp, w);
			return InteractionResult.SUCCESS;
		});

		ServerLivingEntityEvents.ALLOW_DEATH.register((entity, source, dmg) -> {
			if (!(entity instanceof Wolf w) || !w.entityTags().contains(HOST_TAG)) return true;
			if (w.entityTags().contains(Rooms.PET)) { w.setHealth(w.getMaxHealth()); return false; }
			PetState ps = PETS.get(w.getUUID());
			if (ps == null) return true;
			ServerPlayer owner = w.level().getServer() != null ? w.level().getServer().getPlayerList().getPlayer(ps.owner) : null;
			handleFaint(w, ps, owner);
			return false;
		});
	}

	// ================================================================ PUBLIC API
	public static boolean hasFrostbittenToken(ServerPlayer p) {
		if (p == null) return false;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack it = p.getInventory().getItem(i);
			if ("tok_frost".equals(ChaosGem.bmId(it))) return true;
		}
		return Stash.count(p, "tok_frost") > 0;
	}

	public static boolean owns(ServerPlayer p) {
		if (p == null) return false;
		Profile pr = of(p);
		if (pr.owned) return true;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) {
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
		touch();
	}

	public static boolean hasShiny(ServerPlayer p) { return p != null && of(p).shinyOwned; }
	public static boolean isOut(ServerPlayer p) { return findActivePet(p) != null; }

	public static Wolf findActivePet(ServerPlayer p) {
		if (p == null || p.level().getServer() == null) return null;
		UUID pid = p.getUUID();
		for (var e : PETS.entrySet()) {
			if (!e.getValue().roomHome && e.getValue().owner.equals(pid)) {
				for (ServerLevel sl : p.level().getServer().getAllLevels()) {
					Entity ent = sl.getEntity(e.getKey());
					if (ent instanceof Wolf w && w.isAlive() && !w.isRemoved()) return w;
				}
			}
		}
		return null;
	}

	public static Wolf resolveChubbyWolf(Entity e) {
		if (e instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		if (e != null && e.getVehicle() instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		return null;
	}

	public static boolean isChubbyHost(Entity e) { return resolveChubbyWolf(e) != null; }

	public static void onGamemodeChange(ServerPlayer p, net.minecraft.world.level.GameType gm) {
		Wolf w = findActivePet(p);
		if (w == null) return;
		String line = switch (gm) {
			case CREATIVE -> "WHOA! You're floating! Hold on—if I spin my star wand fast enough, can I fly too?!";
			case SPECTATOR -> "Hey—where'd you go?! Did you turn into a ghost?! Don't sneak up on my tophat!";
			case ADVENTURE -> "Adventure mode! Don't worry, my bowtie's tight and my biceps are READY!";
			default -> "Back on our feet! Wanna celebrate with a quick snow-jig?!";
		};
		say(p, w, line, "happy");
	}

	public static ItemStack makeSummonItem() {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.CUSTOM_NAME, txt("Chubby's Mistletoe Tophat", COLOR, true));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", ITEM_ID));
		st.set(DataComponents.MAX_STACK_SIZE, 1);
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		List<Component> lore = List.of(
			txt("\u2726 Mythical Follower  ·  Innate Tier V", 0xF0C8FF, false),
			txt("Jolly dancing snowman who buffs up massive snow-muscles & fights with his glowing Star-Mace!", 0xD2F4FF, false),
			txt("Right-click: Call / Dismiss  ·  Shift+Right-click: Menu", 0xAAAAAA, false)
		);
		st.set(DataComponents.LORE, new ItemLore(lore));
		CompoundTag tag = new CompoundTag();
		tag.putString("bm", ITEM_ID);
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
		return st;
	}

	public static void grantTo(ServerPlayer p, boolean announce) {
		Profile pr = of(p);
		pr.owned = true;
		touch();
		p.addTag("bm.cbmet");
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		Bonds.noteMet(p.level().getServer(), m);
		boolean has = pr.packed;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) { has = true; break; }
		}
		if (!has) {
			Life.give(p, makeSummonItem());
		}
		if (announce) {
			p.sendSystemMessage(txt("\u2726 ", 0xFFE680, true)
				.append(txt("Chubby, the Snowman", COLOR, true))
				.append(txt(" tipped his mistletoe tophat and joined your crew! (Innate Tier V Mythical — right-click Chubby's Mistletoe Tophat or use the Partner Wheel to summon!)", 0xE2F8FF, false)));
			p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.85f, 1.2f);
		}
	}

	public static void row(ServerPlayer p, ListTag acts) {
		if (!owns(p)) return;
		boolean out = isOut(p);
		acts.add(OwnShadow.button(out ? "Send Chubby home" : "Call Chubby", out ? "#c8c8c8" : "#bceeff",
			out ? "Chubby tips his mistletoe tophat and heads home" : "Summon Chubby, the Snowman (Innate Tier V Mythical)", CODE_TOGGLE));
		acts.add(OwnShadow.button("\u2699 Menu", "white", "Open Chubby's menu, Wardrobe & Settings", CODE_MENU));
		if (packed(p)) {
			acts.add(OwnShadow.button("Take Tophat", "gray", "Take Chubby's Mistletoe Tophat off the Rat Pack", CODE_BACK_PACK));
		}
	}

	private static int faintSeconds(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		int haste = s == null ? 0 : ChaosGem.score(s, p, "bm.fret");
		if (haste >= 2 || p.level().dimension().identifier().getPath().equals("gutter")) return 45;
		if (haste == 1) return 80;
		return 120;
	}

	public static boolean clearFaintCooldown(ServerPlayer p) {
		if (p == null) return false;
		Profile pr = of(p);
		long now = p.level().getServer() != null ? p.level().getServer().overworld().getGameTime() : 0L;
		if (pr.faintUntilTick > now) {
			pr.faintUntilTick = 0L;
			touch();
			return true;
		}
		return false;
	}

	// ================================================================ SUMMON / DISMISS / ROOMS
	public static void togglePet(ServerPlayer p) {
		if (isOut(p)) dismissAllFor(p);
		else summonPet(p);
	}

	public static boolean summonPet(ServerPlayer p) {
		if (p == null || !(p.level() instanceof ServerLevel sl)) return false;
		if (!owns(p)) {
			p.sendOverlayMessage(txt("You haven't befriended Chubby yet.", 0xFF8888, false));
			return false;
		}
		if (isOut(p)) return true;

		Profile pr = of(p);
		long now = sl.getServer().overworld().getGameTime();
		if (pr.faintUntilTick > now) {
			long sec = Math.max(1L, (pr.faintUntilTick - now + 19L) / 20L);
			p.sendOverlayMessage(txt("Chubby is packing fresh snow (" + sec + "s left).", COLOR, false));
			return false;
		}

		if (isCrewFull(p)) {
			sl.getServer().getCommands().performPrefixedCommand(
				sl.getServer().createCommandSourceStack().withEntity(p).withSuppressedOutput(),
				"function bm:p282/ask/chubby"
			);
			return false;
		}

		Vec3 spawn = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.1)).add(0, 0.1, 0);
		Wolf w = EntityTypes.WOLF.create(sl, EntitySpawnReason.MOB_SUMMONED);
		if (w == null) return false;
		w.setPos(spawn.x, spawn.y, spawn.z);
		w.setYRot(p.getYRot() + 180f);
		w.setYBodyRot(w.getYRot());
		w.setYHeadRot(w.getYRot());
		w.tame(p);
		w.setSilent(true);
		w.setNoGravity(false);
		w.setPersistenceRequired();
		w.setCustomName(txt("Chubby", COLOR, true));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag("bm.pet");
		w.addTag("bm.f_chubby");
		w.addTag("bm.no_vanilla_snd");
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));

		// Tier V Mythical stats (stout brawler!)
		if (w.getAttribute(Attributes.MAX_HEALTH) != null) w.getAttribute(Attributes.MAX_HEALTH).setBaseValue(104.0);
		if (w.getAttribute(Attributes.ARMOR) != null) w.getAttribute(Attributes.ARMOR).setBaseValue(20.0);
		if (w.getAttribute(Attributes.ARMOR_TOUGHNESS) != null) w.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(8.0);
		if (w.getAttribute(Attributes.ATTACK_DAMAGE) != null) w.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(12.0);
		if (w.getAttribute(Attributes.MOVEMENT_SPEED) != null) w.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.35);
		w.setHealth(w.getMaxHealth());

		int pid = ChaosGem.score(sl.getServer(), p, "bm.pid");
		if (pid != 0) setScore(sl.getServer(), w, "bm.pid", pid);
		int fmode = ChaosGem.score(sl.getServer(), p, "bm.fmode");
		setScore(sl.getServer(), w, "bm.fmode", Math.clamp(fmode, 0, 2));

		sl.addFreshEntity(w);
		PetState ps = new PetState(p.getUUID(), w.getYRot(), false);
		ps.pal = activePalette(pr);
		ps.buffed = (pr.buffMode == 2);
		ps.danceTicks = 60; // Always arrives with a cheerful little jig!
		PETS.put(w.getUUID(), ps);
		spawnRigParts(sl, w, ps);

		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		Bonds.noteMet(sl.getServer(), m);

		EntranceVfx.playArrive(sl, KEY, spawn);
		say(p, w, "Ta-da!! Chubby's here! Ready to dance—or smash a Snowbeast!", "happy");
		return true;
	}

	private static boolean isCrewFull(ServerPlayer p) {
		int n = Crew.mine(p, 128).size();
		if (OwnShadow.out(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains("bm.oshpet"))) n++;
		if (OwnElite.out(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains("bm.oepet"))) n++;
		if (WorldEnd.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(WorldEnd.HOST_TAG))) n++;
		if (CeruleanMaw.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(CeruleanMaw.HOST_TAG))) n++;
		if (StarMage.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(StarMage.HOST_TAG))) n++;
		if (Pipshark.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(Pipshark.HOST_TAG))) n++;
		if (GentleCreeper.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(GentleCreeper.HOST_TAG))) n++;
		return n >= 3;
	}

	public static void stopping(MinecraftServer s) {
		for (var entry : List.copyOf(PETS.entrySet())) {
			for (ServerLevel lv : s.getAllLevels()) {
				removeParts(lv, entry.getValue().parts);
				Entity ent = lv.getEntity(entry.getKey());
				if (ent != null && !ent.isRemoved()) {
					if (ent instanceof Wolf w) Crew.release(w);
					for (Entity pass : new ArrayList<>(ent.getPassengers())) pass.discard();
					ent.discard();
				}
			}
		}
		PETS.clear();
		save();
	}

	public static void dismissAllFor(ServerPlayer p) {
		KeepUp.cancel(p, KEY);
		if (p == null || p.level().getServer() == null) return;
		UUID pid = p.getUUID();
		List<UUID> drop = new ArrayList<>();
		for (var e : PETS.entrySet()) {
			if (!e.getValue().roomHome && e.getValue().owner.equals(pid)) drop.add(e.getKey());
		}
		for (UUID id : drop) {
			PetState ps = PETS.remove(id);
			if (ps == null) continue;
			for (ServerLevel sl : p.level().getServer().getAllLevels()) {
				Entity ent = sl.getEntity(id);
				if (ent != null) {
					Vec3 at = ent.position();
					ent.discard();
					if (!EntranceVfx.playLeave(sl, KEY, at, ps.parts.values())) removeParts(sl, ps.parts);
					ps.parts.clear();
					break;
				}
			}
		}
	}

	public static Wolf spawnRoomHost(ServerLevel sl, String ownerStr, Vec3 pos, float yaw) {
		UUID ow = null;
		try { ow = UUID.fromString(ownerStr); } catch (Exception ignored) {}
		if (ow == null) return null;
		Wolf w = EntityTypes.WOLF.create(sl, EntitySpawnReason.MOB_SUMMONED);
		if (w == null) return null;
		w.setPos(pos.x, pos.y, pos.z);
		w.setYRot(yaw); w.setYBodyRot(yaw); w.setYHeadRot(yaw);
		w.setSilent(true);
		w.setNoAi(true);
		w.setNoGravity(true);
		w.setPersistenceRequired();
		w.setCustomName(txt("Chubby", COLOR, true));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag(Rooms.PET);
		w.addTag("bm.f_chubby");
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
		sl.addFreshEntity(w);
		PetState ps = new PetState(ow, yaw, true);
		ps.pal = activePalette(of(ow));
		ps.buffed = false;
		ps.danceTicks = 120;
		PETS.put(w.getUUID(), ps);
		spawnRigParts(sl, w, ps);
		return w;
	}

	public static void discardRoomHost(Wolf w) {
		if (w == null) return;
		PetState ps = PETS.remove(w.getUUID());
		if (ps != null && w.level() instanceof ServerLevel sl) removeParts(sl, ps.parts);
		if (!w.isRemoved()) w.discard();
	}

	// ================================================================ RIG PARTS (KIND <-> MUSCULAR BUFF!)
	private static String activePalette(Profile pr) {
		if (pr == null) return "std";
		if (pr.shinyOwned && pr.shinyOn) return "sh";
		return switch (pr.cosmetic) {
			case 1 -> "c1";
			case 2 -> "c2";
			case 3 -> "c3";
			case 4 -> "c4";
			default -> "std";
		};
	}

	private static String modelFor(String role, String pal, String expr, boolean buffed) {
		if (role.equals("head")) return expr.isEmpty() ? "cb_head_" + pal : "cb_head_" + pal + "_" + expr;
		if (buffed) {
			if (role.equals("armr")) return "cb_barmr_" + pal;
			if (role.equals("arml")) return "cb_barml_" + pal;
			if (role.equals("staff")) return "cb_mace_" + pal;
		}
		return "cb_" + role + "_" + pal;
	}

	private static ItemStack partStack(String role, int roleIdx, String pal, String expr, boolean buffed, int stateBits) {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", modelFor(role, pal, expr, buffed)));
		CompoundTag t = new CompoundTag();
		t.putInt("cb", roleIdx);
		t.putInt("st", stateBits);
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		return st;
	}

	private static void spawnRigParts(ServerLevel sl, Wolf w, PetState ps) {
		removeParts(sl, ps.parts);
		ps.parts.clear();
		for (int i = 0; i < PART_ROLES.length; i++) {
			String role = PART_ROLES[i];
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.MOB_SUMMONED);
			if (d == null) continue;
			d.setPos(w.getX(), w.getY(), w.getZ());
			d.setNoGravity(true);
			d.addTag("bm.cb_part");
			d.addTag("bm.cb_role_" + role);
			d.setItemStack(partStack(role, i + 1, ps.pal, ps.buffed ? "angry" : "", ps.buffed, ps.buffed ? ST_BUFF : 0));
			d.setItemTransform(ItemDisplayContext.FIXED);
			((DisplayAccess) d).bm$setInterpolation(2);
			((DisplayAccess) d).bm$setGlide(2);
			applyPartTransform(d, role, ps.yaw, ps.buffed);
			sl.addFreshEntity(d);
			ps.parts.put(role, d.getUUID());
		}
		ps.lastSyncedPal = ps.pal;
		ps.lastSyncedExpr = ps.buffed ? "angry" : "";
		ps.lastSyncedBuff = ps.buffed;
		ps.lastSyncedState = ps.buffed ? ST_BUFF : 0;
	}

	private static void applyPartTransform(Display.ItemDisplay d, String role, float yawDeg, boolean buffed) {
		float sc = 0.94f;
		float u = sc / 16.0f;
		float lx = 0f, ly = 0f, lz = 0f;
		switch (role) {
			case "body"  -> { ly = 8.0f * u; }
			case "head"  -> { ly = 22.6f * u; }
			case "hat"   -> { ly = 27.6f * u; }
			case "armr"  -> { lx = (buffed ? -9.0f : -6.6f) * u; ly = (buffed ? 15.2f : 14.5f) * u; lz = (buffed ? -0.6f : 0f) * u; }
			case "arml"  -> { lx = (buffed ?  9.0f :  6.6f) * u; ly = (buffed ? 15.2f : 14.5f) * u; lz = (buffed ? -0.6f : 0f) * u; }
			case "staff" -> { lx = (buffed ? -11.4f : -9.2f) * u; ly = 13.8f * u; lz = (buffed ? -3.4f : -2.2f) * u; }
		}
		float rad = (float) Math.toRadians(180f - yawDeg);
		Quaternionf q = new Quaternionf().rotateY(rad);
		Vector3f off = new Vector3f(lx, ly, lz);
		q.transform(off);
		((DisplayAccess) d).bm$setTransformation(new Transformation(off, q, new Vector3f(sc, sc, sc), new Quaternionf()));
	}

	private static void removeParts(ServerLevel sl, Map<String, UUID> map) {
		for (UUID id : map.values()) {
			Entity e = sl.getEntity(id);
			if (e != null) e.discard();
		}
	}

	public static void syncParts(ServerLevel level) {
		for (var entry : List.copyOf(PETS.entrySet())) {
			Entity ent = level.getEntity(entry.getKey());
			if (!(ent instanceof Wolf w) || !w.isAlive() || w.isRemoved()) continue;
			PetState ps = entry.getValue();
			for (int i = 0; i < PART_ROLES.length; i++) {
				String role = PART_ROLES[i];
				UUID pid = ps.parts.get(role);
				Entity pe = pid != null ? level.getEntity(pid) : null;
				if (pe instanceof Display.ItemDisplay d) {
					d.setPos(w.getX(), w.getY(), w.getZ());
					applyPartTransform(d, role, ps.yaw, ps.buffed);
				}
			}
		}
	}

	// ================================================================ WILD ENCOUNTER (Frostbitten Token)
	public static boolean startWildEncounter(ServerPlayer p, boolean force) {
		if (p == null || !(p.level() instanceof ServerLevel sl)) return false;
		if (!force && (owns(p) || !hasFrostbittenToken(p) || WILD.containsKey(p.getUUID()))) return false;
		Vec3 fwd = p.getLookAngle().multiply(1, 0, 1);
		if (fwd.lengthSqr() < 0.01) fwd = new Vec3(0, 0, 1);
		fwd = fwd.normalize();
		Vec3 spot = p.position().add(fwd.scale(7.0));
		BlockPos bp = BlockPos.containing(spot);
		int sy = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
		Vec3 anchor = new Vec3(bp.getX() + 0.5, sy, bp.getZ() + 0.5);

		if (WILD.containsKey(p.getUUID())) cleanupWild(WILD.remove(p.getUUID()));
		WildEncounter we = new WildEncounter(sl, p.getUUID(), anchor, p.getYRot() + 180f);

		for (int i = 0; i < PART_ROLES.length; i++) {
			String role = PART_ROLES[i];
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.MOB_SUMMONED);
			if (d == null) continue;
			d.setPos(anchor.x, anchor.y, anchor.z);
			d.setNoGravity(true);
			d.addTag("bm.cb_wild");
			d.setItemStack(partStack(role, i + 1, "std", "happy", false, ST_DANCE));
			d.setItemTransform(ItemDisplayContext.FIXED);
			applyPartTransform(d, role, we.yaw, false);
			sl.addFreshEntity(d);
			we.parts.put(role, d.getUUID());
		}

		Interaction inter = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.MOB_SUMMONED);
		if (inter != null) {
			inter.setPos(anchor.x, anchor.y + 0.3, anchor.z);
			inter.addTag("bm.cb_wild_hit");
			sl.addFreshEntity(inter);
			we.hitboxId = inter.getUUID();
		}

		WILD.put(p.getUUID(), we);
		sl.sendParticles(ParticleTypes.SNOWFLAKE, anchor.x, anchor.y + 1.1, anchor.z, 40, 0.8, 0.8, 0.8, 0.05);
		sl.sendParticles(DUST_STAR, anchor.x, anchor.y + 1.4, anchor.z, 20, 0.7, 0.6, 0.7, 0.02);
		sl.playSound(null, BlockPos.containing(anchor), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 1.0f, 1.25f);
		p.sendSystemMessage(txt("\u2726 Your Frostbitten Token sparkles — ", 0xD2F4FF, false)
			.append(txt("Chubby, the Snowman", COLOR, true))
			.append(txt(" is doing a joyful jig nearby! Right-click him to join his dance!", 0xD2F4FF, false)));
		return true;
	}

	private static InteractionResult handleWildClick(ServerPlayer p, Interaction inter) {
		WildEncounter match = null;
		UUID ownerKey = null;
		for (var e : WILD.entrySet()) {
			if (inter.getUUID().equals(e.getValue().hitboxId)) { match = e.getValue(); ownerKey = e.getKey(); break; }
		}
		if (match == null) { inter.discard(); return InteractionResult.SUCCESS; }
		// 8.3i: Multi-step Kaiju-caliber Blizzard Brawl & Victory Dance-Off Trial!
		if (match.stage == 0) {
			if (!hasFrostbittenToken(p) && !owns(p)) {
				p.sendOverlayMessage(txt("Chubby waves cheerfully — carry the Frostbitten Token (inventory or Rat Pack) to recruit him!", COLOR, false));
				return InteractionResult.SUCCESS;
			}
			boolean hasSnow = countItem(p, Items.SNOW_BLOCK) >= 8;
			boolean hasPump = countItem(p, Items.CARVED_PUMPKIN) + countItem(p, Items.JACK_O_LANTERN) >= 1;
			boolean hasBerries = countItem(p, Items.SWEET_BERRIES) >= 8;
			boolean hasStar = countItem(p, Items.GOLD_BLOCK) >= 2 || countItem(p, Items.NETHER_STAR) >= 1;
			if (!hasSnow || !hasPump || !hasBerries || !hasStar) {
				p.sendSystemMessage(txt("\u2726 Chubby tips his mistletoe tophat! ", COLOR, true)
					.append(txt("\"Whoa there friend! Before we team up, help me power my Star-Wand: bring ", 0xD2F4FF, false))
					.append(txt("8 Snow Blocks + 1 Carved Pumpkin + 8 Sweet Berries + 2 Gold Blocks (or 1 Nether Star)", 0xFFE680, true))
					.append(txt(" and click me — fair warning, Snowbeasts HATE this beacon!\"", 0xD2F4FF, false)));
				return InteractionResult.SUCCESS;
			}
			if (!p.getAbilities().instabuild) {
				consumeItem(p, Items.SNOW_BLOCK, 8);
				if (!consumeItem(p, Items.CARVED_PUMPKIN, 1)) consumeItem(p, Items.JACK_O_LANTERN, 1);
				consumeItem(p, Items.SWEET_BERRIES, 8);
				if (!consumeItem(p, Items.GOLD_BLOCK, 2)) consumeItem(p, Items.NETHER_STAR, 1);
			}
			match.stage = 1;
			match.level.playSound(null, BlockPos.containing(match.anchor), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.9f, 1.25f);
			match.level.sendParticles(ParticleTypes.SNOWFLAKE, match.anchor.x, match.anchor.y + 1.4, match.anchor.z, 60, 1.4, 1.0, 1.4, 0.14);
			for (int i = 0; i < 5; i++) {
				double a = i * (Math.PI * 2.0 / 5.0);
				net.minecraft.world.entity.Mob foe = (i < 4 ? EntityTypes.STRAY : EntityTypes.POLAR_BEAR).create(match.level, EntitySpawnReason.EVENT);
				if (foe != null) {
					foe.setPos(match.anchor.x + Math.cos(a) * 5.5, match.anchor.y + 0.5, match.anchor.z + Math.sin(a) * 5.5);
					foe.setCustomName(txt(i < 4 ? "Frostbitten Snowbeast Scout" : "Blizzard Ravager", 0x99E6FF, false));
					foe.addTag("bm.seen");
					foe.setTarget(p);
					match.level.addFreshEntity(foe);
					match.ambush.add(foe.getUUID());
				}
			}
			p.sendSystemMessage(txt("\u2726 CHUBBY'S MUSCLES PUFF UP! ", COLOR, true)
				.append(txt("\"SNOWBEASTS!! Crush those 5 winter crashers so we can celebrate properly!\"", 0xFFE680, false)));
			return InteractionResult.SUCCESS;
		}
		if (match.stage == 1) {
			final WildEncounter fm = match;
			long alive = fm.ambush.stream().filter(id -> { Entity e = fm.level.getEntity(id); return e != null && e.isAlive(); }).count();
			if (alive > 0) {
				p.sendOverlayMessage(txt("Defeat the " + alive + " remaining Snowbeast ambusher(s) first!", 0xFFE680, false));
				return InteractionResult.SUCCESS;
			}
			match.stage = 2;
			p.sendSystemMessage(txt("\u2726 Chubby: ", COLOR, true)
				.append(txt("\"YEAH!! Now crouch-dance 3 times beside me to seal the deal, then click me!\"", 0xD2F4FF, false)));
			return InteractionResult.SUCCESS;
		}
		if (match.stage == 2 && match.dances < 3) {
			p.sendOverlayMessage(txt("Crouch-dance beside Chubby! (" + match.dances + "/3 moves)", 0xFFE680, false));
			return InteractionResult.SUCCESS;
		}
		WILD.remove(ownerKey);
		cleanupWild(match);
		grantTo(p, true);
		return InteractionResult.SUCCESS;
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
			int t = Math.min(rem, s.getCount()); s.shrink(t); rem -= t;
		}
		return true;
	}

	private static void cleanupWild(WildEncounter we) {
		if (we == null) return;
		removeParts(we.level, we.parts);
		if (we.hitboxId != null) {
			Entity h = we.level.getEntity(we.hitboxId);
			if (h != null) h.discard();
		}
	}

	private static void cleanupAllWild() {
		for (WildEncounter we : List.copyOf(WILD.values())) cleanupWild(we);
		WILD.clear();
	}

	// ================================================================ TICK LOOP
	private static void tick(MinecraftServer s) {
		globalTick++;
		if (globalTick % 600 == 0) save();

		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.entityTags().contains("bm.cb_call")) {
				p.removeTag("bm.cb_call");
				summonPet(p);
			}
			// Natural wild encounter when carrying Frostbitten Token in cold/snowy biomes or snow/night
			if (globalTick % 200 == 83 && !owns(p) && !WILD.containsKey(p.getUUID())
				&& p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
				&& hasFrostbittenToken(p)) {
				long now = p.level().getGameTime();
				if (now - LAST_WILD_ATTEMPT.getOrDefault(p.getUUID(), -9999L) > 2400L) {
					LAST_WILD_ATTEMPT.put(p.getUUID(), now);
					String bio = p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
					long tod = p.level().getDefaultClockTime() % 24000L;
					boolean snowy = bio.contains("snow") || bio.contains("ice") || bio.contains("frozen") || bio.contains("peaks");
					boolean blizzardOrNight = p.level().isRaining() || tod >= 13000L;
					if (snowy && blizzardOrNight && ThreadLocalRandom.current().nextInt(100) < 12) {
						startWildEncounter(p, false);
					}
				}
			}
		}

		// Tick wild encounters (joyful spinning jig!)
		for (var e : List.copyOf(WILD.entrySet())) {
			WildEncounter we = e.getValue();
			we.tick++;
			if (we.tick > 4800) { cleanupWild(WILD.remove(e.getKey())); continue; }
			if (we.stage == 2) {
				ServerPlayer wp = s.getPlayerList().getPlayer(we.player);
				if (wp != null && wp.level() == we.level && wp.position().distanceTo(we.anchor) < 10) {
					boolean snk = wp.isShiftKeyDown();
					if (snk && !we.lastSneak && we.dances < 3) {
						we.dances++;
						we.level.playSound(null, wp.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.9f, 1.1f + we.dances * 0.2f);
						we.level.sendParticles(ParticleTypes.NOTE, we.anchor.x, we.anchor.y + 2.2, we.anchor.z, 4, 0.4, 0.2, 0.4, 0.6);
						wp.sendOverlayMessage(txt(we.dances >= 3 ? "Chubby: \"WOOHOO!! Click me to team up!\"" : "Dance-Off with Chubby! (" + we.dances + "/3 moves)", 0xFFE680, false));
					}
					we.lastSneak = snk;
				}
			}
			we.yaw += 2.2f;
			for (String role : PART_ROLES) {
				Entity pe = we.level.getEntity(we.parts.get(role));
				if (pe instanceof Display.ItemDisplay d) applyPartTransform(d, role, we.yaw, false);
			}
			if (we.tick % 12 == 0) {
				we.level.sendParticles(ParticleTypes.SNOWFLAKE, we.anchor.x, we.anchor.y + 1.3, we.anchor.z, 3, 0.55, 0.5, 0.55, 0.02);
				we.level.sendParticles(ParticleTypes.NOTE, we.anchor.x, we.anchor.y + 2.1, we.anchor.z, 1, 0.3, 0.1, 0.3, 0.5);
			}
		}

		// Tick active pets
		for (var entry : List.copyOf(PETS.entrySet())) {
			UUID wid = entry.getKey();
			PetState ps = entry.getValue();
			Wolf w = null;
			ServerLevel sl = null;
			for (ServerLevel lv : s.getAllLevels()) {
				Entity ent = lv.getEntity(wid);
				if (ent instanceof Wolf ww) { w = ww; sl = lv; break; }
			}
			if (w == null || w.isRemoved() || !w.isAlive()) {
				PETS.remove(wid);
				if (sl != null) removeParts(sl, ps.parts);
				else for (ServerLevel lv : s.getAllLevels()) removeParts(lv, ps.parts);
				if (!ps.roomHome) {
					ServerPlayer left = s.getPlayerList().getPlayer(ps.owner);
					if (left != null && left.isAlive() && !KeepUp.isRealDeath(w)) {
						KeepUp.fellBehind(left, KEY, "Chubby", COLOR);
					}
				}
				continue;
			}
			tickPet(s, sl, w, ps);
		}
	}

	private static boolean isSnowbeastFoe(LivingEntity e) {
		if (e == null) return false;
		String name = e.getName().getString().toLowerCase(Locale.ROOT);
		if (name.contains("snowbeast") || name.contains("frostbitten") || name.contains("yeti")) return true;
		for (String t : e.entityTags()) {
			if (t.contains("snow") || t.contains("frost") || t.contains("db_snow")) return true;
		}
		return e instanceof net.minecraft.world.entity.monster.skeleton.Stray;
	}

	private static void tickPet(MinecraftServer s, ServerLevel sl, Wolf w, PetState ps) {
		ps.tick++;
		Profile pr = of(ps.owner);
		ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);

		if (ps.roomHome) {
			if (ps.tick % 200 == 0) ps.danceTicks = 80;
			if (ps.danceTicks > 0) ps.danceTicks--;
			updateVisuals(sl, w, ps, pr, false);
			return;
		}

		if (owner == null || owner.isRemoved() || !owner.isAlive()) {
			removeParts(sl, ps.parts); Crew.release(w);
			for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
			w.discard(); PETS.remove(w.getUUID());
			return;
		}
		if (ps.tick % 40 == 0 && !w.hasEffect(MobEffects.INVISIBILITY)) {
			w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
		}

		// Claude-exact Keep Up
		if (!w.isOrderedToSit() && !w.isPassenger()) {
			if (w.level() != owner.level()) {
				dismissAllFor(owner);
				if (KeepUp.onSafeGround(owner)) summonPet(owner);
				else KeepUp.fellBehind(owner, KEY, "Chubby", COLOR);
				return;
			}
			double d2 = w.distanceToSqr(owner);
			if (d2 > 96 * 96) {
				removeParts(sl, ps.parts); Crew.release(w);
				for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
				w.discard(); PETS.remove(w.getUUID());
				KeepUp.fellBehind(owner, KEY, "Chubby", COLOR);
				return;
			}
			if (d2 > 34 * 34 && (KeepUp.enabled(owner) || pr.keepUp) && KeepUp.onSafeGround(owner)) {
				Vec3 to = owner.position().add(1.5, 0.2, 1.5);
				w.teleportTo(to.x, to.y, to.z);
			}
		}

		if (ps.tick % 1200 == 0) {
			Bonds.Memo m = Bonds.of(owner.getUUID(), KEY);
			m.minutesTogether++;
			Bonds.touch();
		}

		if (ps.tick % 40 == 0 && w.getHealth() < w.getMaxHealth()) w.heal(1.5f);

		// Detect player crouch-dancing -> Chubby joins in with an ecstatic dance!!
		boolean sneak = owner.isShiftKeyDown();
		if (sneak && !ps.lastOwnerSneak && w.distanceTo(owner) < 12) {
			ps.crouchStreak += 25;
			if (ps.crouchStreak >= 45 && ps.danceTicks <= 0 && !ps.buffed) {
				ps.danceTicks = 100;
				ps.crouchStreak = 0;
				say(owner, w, "OH!! DANCE PARTY!! Watch the mistletoe spin!!", "happy");
			}
		}
		ps.lastOwnerSneak = sneak;
		if (ps.crouchStreak > 0) ps.crouchStreak--;
		if (ps.danceTicks > 0) {
			ps.danceTicks--;
			if (ps.danceTicks % 14 == 0 && pr.particles) {
				sl.sendParticles(ParticleTypes.NOTE, w.getX(), w.getY() + 2.25, w.getZ(), 1, 0.35, 0.1, 0.35, (ps.tick % 24) / 24.0);
			}
		}

		// Combat & Buff-Up State!
		int fmode = HeroArts.battleMode(s, owner, w);
		List<LivingEntity> foes = (fmode == 2 || w.isOrderedToSit()) ? List.of() : HeroArts.eligibleFoes(owner, w, sl, w.position(), 20.0);
		boolean hasFoe = !foes.isEmpty();
		boolean seesSnowbeast = foes.stream().anyMatch(Chubby::isSnowbeastFoe);
		if (hasFoe) ps.buffHold = 100;
		else if (ps.buffHold > 0) ps.buffHold--;

		boolean wantBuff = switch (pr.buffMode) {
			case 1 -> false;
			case 2 -> true;
			default -> hasFoe || ps.buffHold > 0 || ps.ultTick > 0;
		};
		if (wantBuff != ps.buffed) {
			ps.buffed = wantBuff;
			onBuffShift(sl, w, owner, ps, seesSnowbeast);
		}

		if (ps.maceCd > 0) ps.maceCd--;
		if (ps.bashCd > 0) ps.bashCd--;
		if (ps.ultCd > 0) ps.ultCd--;
		if (ps.atkAnim > 0) ps.atkAnim--;
		if (ps.happyAnim > 0) ps.happyAnim--;

		if (ps.ultTick > 0) {
			tickUlt(sl, w, owner, ps);
		} else if (hasFoe && !w.isOrderedToSit()) {
			// Prioritize Snowbeasts above all else!
			LivingEntity tgt = foes.stream().filter(Chubby::isSnowbeastFoe).findFirst().orElseGet(() -> HeroArts.pickBestTarget(foes, w));
			if (tgt != null) {
				ps.yaw = (float) Math.toDegrees(Math.atan2(-(tgt.getX() - w.getX()), tgt.getZ() - w.getZ()));
				w.setTarget(tgt);
				if (ps.ultCd <= 0) {
					startUlt(sl, w, owner, tgt, ps);
				} else if (ps.bashCd <= 0 && w.distanceTo(tgt) <= 9.0) {
					castSnowBash(sl, w, owner, tgt, ps);
				} else if (ps.maceCd <= 0 && w.distanceTo(tgt) <= 4.4) {
					castStarMace(sl, w, owner, tgt, ps);
				}
			}
		} else {
			ps.yaw = w.getYRot();
		}

		// Ambient snowflake & menacing frost-aura in Buff combat mode!
		if (pr.particles && ps.tick % (ps.buffed ? 4 : 14) == 0) {
			sl.sendParticles(ParticleTypes.SNOWFLAKE, w.getX(), w.getY() + 1.4, w.getZ(), ps.buffed ? 7 : 1, 0.65, 0.55, 0.65, ps.buffed ? 0.06 : 0.02);
			if (ps.buffed) {
				sl.sendParticles(DUST_FROST, w.getX(), w.getY() + 0.35, w.getZ(), 6, 0.75, 0.2, 0.75, 0.02);
				sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, w.getX(), w.getY() + 1.75, w.getZ(), 2, 0.35, 0.15, 0.35, 0.01);
			}
			if (pr.auraOwned && pr.auraOn) {
				sl.sendParticles(DUST_STAR, w.getX(), w.getY() + 1.6, w.getZ(), 2, 0.5, 0.5, 0.5, 0.02);
			}
		}

		// Occasional spontaneous dance & chatter
		if (!pr.quiet && !hasFoe && !w.isOrderedToSit()) {
			if (ps.chatterCd > 0) ps.chatterCd--;
			if (ps.chatterCd <= 0 && w.distanceTo(owner) < 16 && Chatter.quiet(owner)) {
				ps.chatterCd = 1050 + ThreadLocalRandom.current().nextInt(600);
				if (ThreadLocalRandom.current().nextInt(100) < 40) ps.danceTicks = 90;
				say(owner, w, IDLE_QUIPS[ThreadLocalRandom.current().nextInt(IDLE_QUIPS.length)], "happy");
			}
		}

		ps.walking = w.getDeltaMovement().horizontalDistanceSqr() > 0.0025;
		updateVisuals(sl, w, ps, pr, true);
	}

	private static void onBuffShift(ServerLevel sl, Wolf w, ServerPlayer owner, PetState ps, boolean seesSnowbeast) {
		double x = w.getX(), y = w.getY() + 1.1, z = w.getZ();
		if (ps.buffed) {
			ps.danceTicks = 0;
			// PACK SNOW ONTO ARMS VFX!!
			sl.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 48, 0.85, 0.7, 0.85, 0.14);
			sl.sendParticles(DUST_SNOW, x, y, z, 32, 0.8, 0.6, 0.8, 0.04);
			sl.sendParticles(DUST_STAR, x, y + 0.5, z, 20, 0.65, 0.5, 0.65, 0.04);
			sl.playSound(null, w.blockPosition(), SoundEvents.IRON_GOLEM_REPAIR, SoundSource.PLAYERS, 0.8f, 1.3f);
			sl.playSound(null, w.blockPosition(), SoundEvents.SNOW_GOLEM_SHOOT, SoundSource.PLAYERS, 1.0f, 0.65f);
			if (!of(owner).quiet && (seesSnowbeast || ThreadLocalRandom.current().nextInt(100) < 45)) {
				String[] pool = seesSnowbeast ? SNOWBEAST_QUIPS : BUFF_QUIPS;
				say(owner, w, pool[ThreadLocalRandom.current().nextInt(pool.length)], "angry");
			}
		} else {
			// Shakes off snow-muscles & does a cheerful victory wiggle!
			ps.danceTicks = 65;
			sl.sendParticles(ParticleTypes.SNOWFLAKE, x, y, z, 26, 0.7, 0.6, 0.7, 0.06);
			sl.playSound(null, w.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.8f, 1.35f);
		}
	}

	private static void castStarMace(ServerLevel sl, Wolf w, ServerPlayer owner, LivingEntity tgt, PetState ps) {
		ps.maceCd = 32;
		ps.atkAnim = 18;
		boolean grudge = isSnowbeastFoe(tgt);
		HeroArts.dealFairDamage(sl, owner, tgt, grudge ? 17.5f : 13.0f, grudge ? 13.5f : 10.5f);
		Vec3 kb = tgt.position().subtract(w.position()).multiply(1, 0, 1);
		if (!HeroArts.isBoss(tgt) && kb.lengthSqr() > 0.01) {
			tgt.setDeltaMovement(kb.normalize().scale(0.68).add(0, 0.34, 0));
		}
		sl.sendParticles(DUST_STAR, tgt.getX(), tgt.getY() + 1.0, tgt.getZ(), 22, 0.55, 0.45, 0.55, 0.06);
		sl.sendParticles(ParticleTypes.SNOWFLAKE, tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 18, 0.5, 0.4, 0.5, 0.08);
		sl.playSound(null, tgt.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.85f, 1.15f);
	}

	private static void castSnowBash(ServerLevel sl, Wolf w, ServerPlayer owner, LivingEntity tgt, PetState ps) {
		ps.bashCd = 180;
		ps.atkAnim = 22;
		Vec3 from = w.position().add(0, 0.6, 0);
		Vec3 dir = tgt.position().subtract(w.position()).multiply(1, 0, 1);
		if (dir.lengthSqr() < 0.01) dir = new Vec3(0, 0, 1);
		dir = dir.normalize();
		// Rolling frost-star shockwave line!
		for (int step = 1; step <= 8; step++) {
			Vec3 pt = from.add(dir.scale(step * 1.1));
			sl.sendParticles(ParticleTypes.SNOWFLAKE, pt.x, pt.y + 0.2, pt.z, 6, 0.35, 0.25, 0.35, 0.04);
			sl.sendParticles(DUST_STAR, pt.x, pt.y + 0.4, pt.z, 4, 0.3, 0.25, 0.3, 0.02);
		}
		for (LivingEntity f : HeroArts.eligibleFoes(owner, w, sl, tgt.position(), 4.2)) {
			boolean grudge = isSnowbeastFoe(f);
			HeroArts.dealFairDamage(sl, owner, f, grudge ? 19.0f : 13.5f, grudge ? 12.5f : 9.5f);
			f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 70, 1, false, true, true));
		}
		sl.playSound(null, w.blockPosition(), SoundEvents.MACE_SMASH_GROUND, SoundSource.PLAYERS, 0.9f, 0.95f);
		sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.35f);
	}

	private static void startUlt(ServerLevel sl, Wolf w, ServerPlayer owner, LivingEntity tgt, PetState ps) {
		ps.ultCd = 440; // 22s Mythical ultimate CD
		ps.ultTick = 46;
		ps.ultCenter = tgt.position();
		sl.playSound(null, w.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.3f);
		sl.playSound(null, w.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.8f, 0.85f);
	}

	private static void tickUlt(ServerLevel sl, Wolf w, ServerPlayer owner, PetState ps) {
		ps.ultTick--;
		int el = 46 - ps.ultTick;
		Vec3 c = ps.ultCenter != null ? ps.ultCenter : w.position();

		if (el <= 26) {
			// Blizzard aura + golden North Star halo charging over Chubby's giant Star-Mace!
			double a = el * 0.45;
			double r = 2.6;
			sl.sendParticles(ParticleTypes.SNOWFLAKE, w.getX() + Math.cos(a) * r, w.getY() + 1.2 + el * 0.08, w.getZ() + Math.sin(a) * r, 4, 0.2, 0.2, 0.2, 0.04);
			sl.sendParticles(DUST_STAR, w.getX(), w.getY() + 2.3 + el * 0.04, w.getZ(), 5, 0.45, 0.35, 0.45, 0.02);
		} else if (el == 28) {
			// NORTH STAR AVALANCHE SLAM!!
			sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.9, c.z, 1, 0, 0, 0, 0);
			sl.sendParticles(ParticleTypes.SNOWFLAKE, c.x, c.y + 1.0, c.z, 90, 2.8, 1.2, 2.8, 0.16);
			sl.sendParticles(DUST_STAR, c.x, c.y + 1.0, c.z, 65, 2.6, 1.0, 2.6, 0.06);
			sl.sendParticles(DUST_FROST, c.x, c.y + 0.7, c.z, 45, 2.5, 0.8, 2.5, 0.05);
			sl.playSound(null, BlockPos.containing(c), SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.PLAYERS, 1.0f, 0.95f);
			sl.playSound(null, BlockPos.containing(c), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.85f, 1.25f);
			for (LivingEntity f : HeroArts.eligibleFoes(owner, w, sl, c, 7.5)) {
				boolean grudge = isSnowbeastFoe(f);
				HeroArts.dealFairDamage(sl, owner, f, grudge ? 34.0f : 26.0f, grudge ? 19.5f : 16.5f);
				f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 90, 2, false, true, true));
				if (!HeroArts.isBoss(f)) {
					Vec3 kb = f.position().subtract(c).multiply(1, 0, 1);
					if (kb.lengthSqr() > 0.01) f.setDeltaMovement(kb.normalize().scale(0.8).add(0, 0.48, 0));
				}
			}
			// Celebratory warm-cheer buff for player & crew!
			owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 0, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 140, 0, true, false, true));
			for (TamableAnimal ally : Crew.mine(owner, 16)) ally.heal(6.0f);
		}
	}

	private static void updateVisuals(ServerLevel sl, Wolf w, PetState ps, Profile pr, boolean blinkOk) {
		ps.pal = activePalette(pr);
		String expr = "";
		if (ps.buffed) expr = "angry";
		else if (ps.happyAnim > 0 || ps.danceTicks > 0) expr = "happy";
		else if (blinkOk) {
			if (ps.blinkTicks > 0) { ps.blinkTicks--; expr = "blink"; }
			else if (--ps.blinkTimer <= 0) { ps.blinkTicks = 4; ps.blinkTimer = 70 + ThreadLocalRandom.current().nextInt(60); expr = "blink"; }
		}
		int state = 0;
		if (w.isOrderedToSit()) state |= ST_SIT;
		if (ps.walking) state |= ST_WALK;
		if (ps.atkAnim > 0) state |= ST_ATK;
		if (ps.happyAnim > 0) state |= ST_HAPPY;
		if (ps.danceTicks > 0 && !ps.buffed) state |= ST_DANCE;
		if (ps.buffed) state |= ST_BUFF;
		if (ps.ultTick > 0) state |= ST_ULT;

		if (state != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal) || !expr.equals(ps.lastSyncedExpr) || ps.buffed != ps.lastSyncedBuff) {
			for (int i = 0; i < PART_ROLES.length; i++) {
				String role = PART_ROLES[i];
				Entity pe = sl.getEntity(ps.parts.get(role));
				if (pe instanceof Display.ItemDisplay d) {
					d.setItemStack(partStack(role, i + 1, ps.pal, expr, ps.buffed, state));
				}
			}
			ps.lastSyncedState = state;
			ps.lastSyncedPal = ps.pal;
			ps.lastSyncedExpr = expr;
			ps.lastSyncedBuff = ps.buffed;
		}
	}

	// ================================================================ INTERACTIONS (CLAUDE'S EXACT RULES)
	private static void toggleSit(ServerPlayer p, Wolf w) {
		if (!w.isOrderedToSit() && Duel.blockSit(w)) {
			p.sendOverlayMessage(txt("Chubby refuses to sit down during an active duel!", 0xFF8888, false));
			return;
		}
		boolean sit = !w.isOrderedToSit();
		w.setOrderedToSit(sit);
		w.setTarget(null);
		p.sendOverlayMessage(txt(sit ? "Chubby is chilling in place." : "Chubby is waddling along with you!", COLOR, false));
		w.level().playSound(null, w.blockPosition(), SoundEvents.SNOW_GOLEM_AMBIENT, SoundSource.PLAYERS, 0.8f, sit ? 0.9f : 1.3f);
	}

	private static void petFollower(ServerPlayer p, Wolf w, PetState ps) {
		ps.happyAnim = 38;
		if (!ps.buffed) ps.danceTicks = Math.max(ps.danceTicks, 55);
		ServerLevel sl = p.level();
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.85, w.getZ(), 6, 0.4, 0.3, 0.4, 0.02);
		sl.playSound(null, w.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.85f, 1.4f);

		int now = Life.now;
		if (now - PET_CD.getOrDefault(p.getUUID(), -99999) >= 600) {
			PET_CD.put(p.getUUID(), now);
			Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
			m.pets++;
			Bonds.gain(p.getUUID(), KEY, 2);
			Bonds.touch();
		}
		say(p, w, "Hehe! Careful not to knock my mistletoe crooked! ...Okay, one more pat!", "happy");
	}

	private static boolean tryFeed(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		boolean fav = held.is(Items.PUMPKIN_PIE) || held.is(Items.COOKIE) || held.is(Items.CAKE) || held.is(Items.SWEET_BERRIES);
		boolean like = held.is(Items.APPLE) || held.is(Items.GOLDEN_APPLE) || held.is(Items.CARROT) || held.is(Items.HONEY_BOTTLE);
		boolean gift = held.is(Items.SNOWBALL) || held.is(Items.BLUE_ICE) || held.is(Items.PACKED_ICE) || held.is(Items.AMETHYST_SHARD);
		if (!fav && !like && !gift) return false;

		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		long today = Hearts.day(p);
		if (gift) {
			if (m.lastGiftDay == today) {
				say(p, w, "Ooh, save that chilly gift for tomorrow! My pockets are already full of snow!", "happy");
				p.sendOverlayMessage(txt("one gift a day", 0xAAAAAA, false));
				return true;
			}
			m.lastGiftDay = today;
			if (!p.getAbilities().instabuild) held.shrink(1);
			Bonds.gain(p.getUUID(), KEY, 12);
			Bonds.touch();
			ps.happyAnim = 42;
			if (!ps.buffed) ps.danceTicks = 80;
			p.level().sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.85, w.getZ(), 8, 0.45, 0.35, 0.45, 0.02);
			p.level().playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.35f);
			say(p, w, held.is(Items.SNOWBALL) ? "FRESH SNOW!! That's pure bicep fuel right there, thank you!!" : "A sparkly winter treasure!! I'll tuck it right beside my mistletoe!", "happy");
			return true;
		}

		if (m.lastFedDay == today) {
			say(p, w, "Oof, my snowball belly is totally stuffed! Save that treat for tomorrow!", "happy");
			p.sendOverlayMessage(txt("one meal a day", 0xAAAAAA, false));
			return true;
		}
		m.lastFedDay = today;
		if (!p.getAbilities().instabuild) held.shrink(1);
		if (w.getHealth() < w.getMaxHealth()) w.heal(20.0f);
		Bonds.gain(p.getUUID(), KEY, fav ? 10 : 5);
		Bonds.touch();
		ps.happyAnim = 40;
		if (!ps.buffed) ps.danceTicks = 70;
		p.level().sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.85, w.getZ(), 7, 0.45, 0.35, 0.45, 0.02);
		p.level().playSound(null, w.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.9f, 1.15f);
		say(p, w, fav ? "MMM!! Winter bakery perfection!! Time for a victory jig!" : "Yum!! Nothing beats a snack with friends!", "happy");
		return true;
	}

	private static void handleFaint(Wolf w, PetState ps, ServerPlayer owner) {
		if (w.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.SNOWFLAKE, w.getX(), w.getY() + 1.0, w.getZ(), 36, 0.7, 0.7, 0.7, 0.06);
			sl.playSound(null, w.blockPosition(), SoundEvents.SNOW_GOLEM_DEATH, SoundSource.PLAYERS, 0.9f, 1.0f);
			removeParts(sl, ps.parts);
		}
		PETS.remove(w.getUUID());
		w.discard();
		if (owner != null) {
			Profile pr = of(owner);
			int secs = faintSeconds(owner);
			pr.faintUntilTick = owner.level().getServer().overworld().getGameTime() + secs * 20L;
			touch();
			owner.sendSystemMessage(txt("Chubby melted into a sleepy snowdrift to recover (", 0xFF9AA8, false)
				.append(txt(secs + "s", 0xFFE680, true))
				.append(txt(" cooldown).", 0xFF9AA8, false)));
		}
	}

	// ================================================================ MENUS & ACTIONS
	public static void openMenu(ServerPlayer p) {
		Profile pr = of(p);
		Wolf w = findActivePet(p);
		boolean out = w != null;
		int bond = Roster.bondLevel(Bonds.of(p.getUUID(), KEY).pts);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		String modeStr = switch (fmode) { case 0 -> "Aggressive"; case 2 -> "Passive"; default -> "Neutral"; };
		String buffStr = switch (pr.buffMode) { case 1 -> "Always Kind"; case 2 -> "Always Buffed!"; default -> "Auto (Buffs in Combat)"; };

		List<DialogBody> body = List.of(
			new PlainMessage(txt("\u2726 MYTHICAL FOLLOWER", 0xF0C8FF, true).append(txt("  ·  Innate Tier V  ·  Bond " + bond + "/100", 0xE8F8FF, false)), 320),
			new PlainMessage(txt("The jolly, dancing counterpart to the Malevolent Snowbeast. Very kind—until battle starts, when he packs massive snow-muscles onto his arms and swings his glowing Star Staff like a mace!", 0xC8ECFF, false), 320),
			new PlainMessage(txt("Status: ", 0xAAAAAA, false).append(txt(out ? (w.isOrderedToSit() ? "Chilling in place" : "Waddling with you") : "Warming by the cocoa pot", out ? 0x7AFF9A : 0xCCCCCC, true))
				.append(txt("  ·  Combat: ", 0xAAAAAA, false)).append(txt(modeStr, 0xFFE680, true))
				.append(txt("  ·  Arms: ", 0xAAAAAA, false)).append(txt(buffStr, COLOR, true)), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		acts.add(btn(txt(out ? "Send Home" : "Call Chubby", out ? 0xFFAA88 : 0x7AFF9A, true), out ? "Send Chubby home" : "Summon Chubby, the Snowman", CODE_TOGGLE, 148));
		if (out) {
			acts.add(btn(txt(w.isOrderedToSit() ? "Follow Me" : "Stay Here", 0x9EE8FF, false), "Toggle stay / follow", CODE_SIT, 148));
			acts.add(btn(txt("Dance Jig!", 0xFFE680, false), "Make Chubby bust out his signature snowman jig!", CODE_DANCE_NOW, 148));
		}
		acts.add(btn(txt("Wardrobe", 0xFFE680, false), "Shiny Aurora & 4 winter outfits", CODE_WARDROBE, 148));
		acts.add(btn(txt("Settings", 0xC8ECFF, false), "Muscle mode, combat stance & effects", CODE_SETTINGS, 148));
		acts.add(btn(txt("<< Partner Wheel", 0xCCCCCC, false), "Back to Partners", CODE_BACK_PACK, 148));

		CommonDialogData cd = new CommonDialogData(txt("Chubby, the Snowman", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openWardrobe(ServerPlayer p) {
		Profile pr = of(p);
		int gems = ChaosGem.score(p.level().getServer(), p, "bm.gems");
		List<DialogBody> body = List.of(
			new PlainMessage(txt("Chubby's Wardrobe  ·  Gems: " + gems, 0xFFE680, true), 320),
			new PlainMessage(txt("Unlock Aurora Borealis (Shiny) or 4 festive tophat & bowtie sets + his North Star Aura.", 0xC8ECFF, false), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		if (pr.shinyOwned) {
			acts.add(btn(txt("Shiny: " + (pr.shinyOn ? "ON" : "OFF"), pr.shinyOn ? 0x8CF8E8 : 0xB0B0B0, pr.shinyOn), "Toggle Aurora Borealis Shiny", CODE_SHINY_TOG, 148));
		} else {
			acts.add(btn(txt("Unlock Shiny (" + SHINY_COST + " Gems)", 0x8CF8E8, true), "Unlock Aurora Borealis Shiny", CODE_SHINY_BUY, 148));
		}
		for (int i = 0; i < COSM_NAMES.length; i++) {
			boolean owned = i == 0 || ((pr.ownedCosmetics & (1 << i)) != 0);
			boolean active = !pr.shinyOn && pr.cosmetic == i;
			String lbl = (active ? "\u2714 " : "") + COSM_NAMES[i] + (owned ? "" : " (" + COSM_COSTS[i] + "G)");
			acts.add(btn(txt(lbl, COSM_COLS[i], active), owned ? "Equip outfit" : "Buy for " + COSM_COSTS[i] + " Gems", CODE_COSM_BASE + i, 148));
		}
		acts.add(btn(txt(pr.auraOwned ? ("Star Aura: " + (pr.auraOn ? "ON" : "OFF")) : ("Star Aura (" + AURA_COST + "G)"), 0xFFE680, pr.auraOn), "Sparkling starlight flurry aura", CODE_AURA, 148));
		acts.add(btn(txt("<< Back", 0xCCCCCC, false), "Back to Chubby's menu", CODE_MENU, 148));

		CommonDialogData cd = new CommonDialogData(txt("Chubby · Wardrobe", 0xFFE680, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openSettings(ServerPlayer p) {
		Profile pr = of(p);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		String buffStr = switch (pr.buffMode) { case 1 -> "Always Kind"; case 2 -> "Always Buffed!"; default -> "Auto"; };
		List<DialogBody> body = List.of(new PlainMessage(txt("Configure Chubby's muscular buff form, combat mode, and effects.", 0xC8ECFF, false), 300));
		List<ActionButton> acts = List.of(
			btn(txt("Muscle Mode: " + buffStr, COLOR, true), "Cycle Auto (Buffs in combat) / Always Kind / Always Buffed!", CODE_BUFF_CYCLE, 148),
			btn(txt((fmode == 0 ? "\u2714 " : "") + "Aggressive", 0xFF8888, fmode == 0), "Attacks hostiles automatically", CODE_MODE_AGG, 148),
			btn(txt((fmode == 1 ? "\u2714 " : "") + "Neutral", 0xFFE680, fmode == 1), "Defends you & fights what you hit", CODE_MODE_NEU, 148),
			btn(txt((fmode == 2 ? "\u2714 " : "") + "Passive", 0x9EE8FF, fmode == 2), "Never attacks", CODE_MODE_PAS, 148),
			btn(txt("Keep Up: " + (pr.keepUp ? "ON" : "OFF"), 0xA8F0C4, pr.keepUp), "Teleport to catch up when far away", CODE_KEEPUP, 148),
			btn(txt("Quiet Mode: " + (pr.quiet ? "ON" : "OFF"), 0xCCCCCC, pr.quiet), "Silence idle chatter", CODE_QUIET, 148),
			btn(txt("Particles: " + (pr.particles ? "ON" : "OFF"), 0x9EE8FF, pr.particles), "Toggle snowflake & note particles", CODE_PARTICLES, 148),
			btn(txt("<< Back", 0xCCCCCC, false), "Back to Chubby's menu", CODE_MENU, 148)
		);
		CommonDialogData cd = new CommonDialogData(txt("Chubby · Settings", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	public static boolean handleAction(ServerPlayer p, int code) {
		if (code < CODE_TOGGLE || code > CODE_DANCE_NOW) return false;
		Profile pr = of(p);
		if (code == CODE_TOGGLE) { togglePet(p); return true; }
		if (code == CODE_MENU) { openMenu(p); return true; }
		if (code == CODE_SIT) { Wolf w = findActivePet(p); if (w != null) toggleSit(p, w); openMenu(p); return true; }
		if (code == CODE_HOME) { dismissAllFor(p); return true; }
		if (code == CODE_DANCE_NOW) {
			Wolf w = findActivePet(p);
			if (w != null && PETS.get(w.getUUID()) instanceof PetState ps) {
				ps.danceTicks = 120;
				say(p, w, "WOOHOO! Everybody watch the tophat spin!!", "happy");
			}
			return true;
		}
		if (code == CODE_BACK_PACK) {
			p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack().withEntity(p).withSuppressedOutput(), "function bm:p179/w/open");
			return true;
		}
		if (code == CODE_SWAP) {
			dismissAllFor(p);
			p.level().getServer().getCommands().performPrefixedCommand(p.level().getServer().createCommandSourceStack().withEntity(p).withSuppressedOutput(), "function bm:p282/call");
			return true;
		}
		if (code == CODE_WARDROBE) { openWardrobe(p); return true; }
		if (code == CODE_SETTINGS) { openSettings(p); return true; }
		if (code == CODE_SHINY_BUY) {
			if (spendGems(p, SHINY_COST)) { pr.shinyOwned = true; pr.shinyOn = true; touch(); p.sendOverlayMessage(txt("Unlocked Chubby's Aurora Borealis Shiny!", 0x8CF8E8, true)); }
			openWardrobe(p); return true;
		}
		if (code == CODE_SHINY_TOG) { pr.shinyOn = !pr.shinyOn; touch(); openWardrobe(p); return true; }
		if (code >= CODE_COSM_BASE && code < CODE_COSM_BASE + COSM_NAMES.length) {
			int idx = code - CODE_COSM_BASE;
			boolean owned = idx == 0 || ((pr.ownedCosmetics & (1 << idx)) != 0);
			if (!owned) {
				if (!spendGems(p, COSM_COSTS[idx])) { openWardrobe(p); return true; }
				pr.ownedCosmetics |= (1 << idx);
			}
			pr.cosmetic = idx; pr.shinyOn = false; touch();
			openWardrobe(p); return true;
		}
		if (code == CODE_AURA) {
			if (!pr.auraOwned) {
				if (!spendGems(p, AURA_COST)) { openWardrobe(p); return true; }
				pr.auraOwned = true; pr.auraOn = true;
			} else pr.auraOn = !pr.auraOn;
			touch(); openWardrobe(p); return true;
		}
		if (code == CODE_QUIET) { pr.quiet = !pr.quiet; touch(); openSettings(p); return true; }
		if (code == CODE_KEEPUP) { pr.keepUp = !pr.keepUp; touch(); openSettings(p); return true; }
		if (code == CODE_PARTICLES) { pr.particles = !pr.particles; touch(); openSettings(p); return true; }
		if (code == CODE_BUFF_CYCLE) { pr.buffMode = (pr.buffMode + 1) % 3; touch(); openSettings(p); return true; }
		if (code == CODE_MODE_AGG || code == CODE_MODE_NEU || code == CODE_MODE_PAS) {
			int m = code == CODE_MODE_AGG ? 0 : (code == CODE_MODE_PAS ? 2 : 1);
			setScore(p.level().getServer(), p, "bm.fmode", m);
			Wolf w = findActivePet(p);
			if (w != null) setScore(p.level().getServer(), w, "bm.fmode", m);
			openSettings(p); return true;
		}
		return false;
	}

	// ================================================================ ADMIN TEST COMMAND
	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		return Commands.literal("chubby")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			.then(Commands.literal("encounter").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				startWildEncounter(p, true);
				ctx.getSource().sendSuccess(() -> txt("Spawned Chubby wild encounter nearby.", COLOR, false), false);
				return 1;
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
			.then(Commands.literal("buff").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p);
				pr.buffMode = (pr.buffMode == 2) ? 0 : 2;
				touch();
				ctx.getSource().sendSuccess(() -> txt("Chubby Muscle Mode: " + (pr.buffMode == 2 ? "Always Buffed!" : "Auto"), COLOR, false), false);
				return 1;
			}))
			.then(Commands.literal("dance").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Wolf w = findActivePet(p);
				if (w != null && PETS.get(w.getUUID()) instanceof PetState ps) {
					ps.danceTicks = 140;
					say(p, w, "DANCE TIME!! Watch the mistletoe tophat wobble!!", "happy");
				}
				return 1;
			}))
			.then(Commands.literal("shiny").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p);
				pr.shinyOwned = true; pr.shinyOn = !pr.shinyOn; touch();
				ctx.getSource().sendSuccess(() -> txt("Chubby Shiny: " + (pr.shinyOn ? "ON" : "OFF"), 0x8CF8E8, false), false);
				return 1;
			}))
			.then(Commands.literal("reset").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				dismissAllFor(p);
				DATA.players.remove(p.getUUID().toString());
				touch();
				ctx.getSource().sendSuccess(() -> txt("Reset Chubby profile.", 0xCCCCCC, false), false);
				return 1;
			}));
	}

	// ================================================================ HELPERS
	private static void say(ServerPlayer p, Wolf w, String line, String face) {
		if (p == null || w == null) return;
		Speech.say(w, KEY, "Chubby", COLOR, line, p, Chatter.Kind.IDLE);
	}

	private static boolean spendGems(ServerPlayer p, int cost) {
		int gems = ChaosGem.score(p.level().getServer(), p, "bm.gems");
		if (gems < cost) {
			p.sendOverlayMessage(txt("Need " + cost + " Gems (you have " + gems + ").", 0xFF8888, false));
			return false;
		}
		setScore(p.level().getServer(), p, "bm.gems", gems - cost);
		return true;
	}

	private static void setScore(MinecraftServer s, Entity e, String objName, int val) {
		if (s == null || e == null) return;
		var sb = s.getScoreboard();
		var ob = sb.getObjective(objName);
		if (ob == null) return;
		sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly(e.getScoreboardName()), ob).set(val);
	}

	private static ActionButton btn(Component label, String tip, int code, int width) {
		return new ActionButton(
			new CommonButtonData(label, Optional.of(txt(tip, 0xAAAAAA, false)), width),
			Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + code)))
		);
	}

	private static MutableComponent txt(String s, int col, boolean bold) {
		return Component.literal(s).withStyle(st -> st.withColor(col).withBold(bold).withItalic(false));
	}
}
