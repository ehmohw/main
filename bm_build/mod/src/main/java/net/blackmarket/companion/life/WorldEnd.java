package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.math.Transformation;
import net.blackmarket.companion.BMCompanion;
import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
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
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Blocks;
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
 * 8.1a: WORLD'S END ("The End" / "Mr. End") — Mythological Pre-Unlocked Tier 3 Follower.
 *
 *  - Ground-forged by dropping 4 catalysts on the ground together:
 *      Dread Catalyst (dread_essence / dread_token / dread_remnant) + Shadow Essence + Holy Essence + Vorn DNA.
 *    Plays the choreographed 13-second ritual music (`bmcompanion:worldsend.forge`) synced to:
 *      1. 4 relics converge into a luminous sphere of light.
 *      2. Earth rumbles; a towering dark hand rises out of the ground, grasps it, and swirls archaic magic around it.
 *      3. The dark hand flings it straight up into the sky and sinks back into the earth.
 *      4. It drifts slowly down while 5 divine lightning bolts strike around it as the Chronometer takes shape.
 *  - Dynamic Alignment Forms (when in Adaptive mode):
 *      Kind followers active (or alone in calm daylight) -> Divine Aspect (platinum, gold, diamond, subtle Vorn inlays).
 *      Villainous followers active (or alone on Dread Night) -> Dreadful Aspect (cracked crimson-obsidian Dread Shadow,
 *        tarnished gold gears, alien spikes, clockwork halo ticking BACKWARD).
 *      Mix of kind & villainous followers -> Twilight / Neutral Aspect (split right down the middle).
 *  - Already Tier 3 out of the box (no Ava's Honours required, immune to Dread Shadow / Dread Night fear),
 *    strong against Elite Vorn & Dread Shadows yet fairly balanced so bosses can still take it down if the player plays recklessly.
 *  - Full Follower Checklist: native menus (99700..99729), Shiny ("Astral Celestial"), 4 Heist Cosmetics + rare "Sands of Eternity"
 *    aura, Rat Pack & Partner Wheel Partners-page row, House & Room UI ("World's End's Room" / "The End's Room" / "Mr. End's Room"),
 *    Item Frame Timepiece Sanctuary gimmick, Display Case Figurine & Chibi/Golden Dolls, sitting lotus animation, Follower Dex, and playful duos.
 */
public final class WorldEnd {
	private WorldEnd() {}

	public static final String KEY      = "worldsend";
	public static final String HOST_TAG = "bm.wepet";
	public static final String ITEM_ID  = "worlds_end_clock";
	public static final String DOLL_ID  = "worlds_end_doll";
	public static final String GDOLL_ID = "worlds_end_gdoll";
	public static final int COLOR       = 0xE8D48A;

	// Synced client animation state bits (must match WorldEndAnim.java)
	static final int ST_SIT      = 1 << 0;
	static final int ST_WALK     = 1 << 1;
	static final int ST_ATK      = 1 << 2;
	static final int ST_HAPPY    = 1 << 3;
	static final int ST_DREAD    = 1 << 4;
	static final int ST_TWILIGHT = 1 << 5;
	static final int ST_CAST     = 1 << 6;

	// Collision-free trigger codes (100850..100889 — avoids Travelling Jukebox 99680..99799!)
	public static final int CODE_MIN      = 100850;
	public static final int CODE_MAX      = 100889;
	public static final int CODE_TOGGLE   = 100850;
	public static final int CODE_MENU     = 100851;
	public static final int CODE_TAKEBACK = 100852;
	public static final int CODE_SIT      = 100853;
	public static final int CODE_WAYS     = 100854;
	public static final int CODE_WARDROBE = 100855;
	public static final int CODE_SETTINGS = 100856;
	public static final int CODE_ROOM     = 100857;
	public static final int CODE_DISMISS  = 100858;
	public static final int CODE_SHINY    = 100859;
	public static final int CODE_AURA     = 100860;
	public static final int CODE_QUIET    = 100861;
	public static final int CODE_KEEPUP   = 100862;
	public static final int CODE_FAINTRET = 100863;
	public static final int CODE_PARTS    = 100864;
	public static final int CODE_ASPECT_0 = 100865; // 100865..100868 (Adaptive, Divine, Twilight, Dreadful)
	public static final int CODE_COSM_0   = 100870; // 100870..100874 (None, c1..c4)
	public static final int CODE_SWAP     = 100880; // Full House swap (send World's End home & call pending follower)

	private static final Set<String> EXTRA_VILLAINS = Set.of(
		"kw", "demo", "count", "eggbert", "batty", "omega", "sovereign", "bones", "stalker",
		"wil", "lantern", "mireling", "ratking", "spawner", "chaos", "vexis", "vornsuit",
		"glitch", "mimic", "cairn", "knight"
	);

	private static final String[] PART_ROLES = { "body", "head", "halo", "wingr", "wingl", "armr", "arml" };
	private static final String[] COSM_NAMES = {
		"Natural Aspect", "Gilded Eternity", "Platinum Sovereign", "Eclipse Obsidian", "Chronos Copper"
	};
	private static final int[] COSM_COSTS = { 0, 12, 14, 16, 14 }; // Gutter Coins
	private static final int[] COSM_COLS  = { 0xE8D48A, 0xF6C844, 0xB8DCFF, 0xE85848, 0x62E8B8 };
	private static final int AURA_COST    = 20;

	private static final DustParticleOptions DUST_GOLD  = new DustParticleOptions(0xF6D264, 1.25f);
	private static final DustParticleOptions DUST_DIAM  = new DustParticleOptions(0x68F0FF, 1.2f);
	private static final DustParticleOptions DUST_DREAD = new DustParticleOptions(0xE8244C, 1.35f);
	private static final DustParticleOptions DUST_VORN  = new DustParticleOptions(0x48F088, 1.15f);
	private static final DustParticleOptions DUST_STAR  = new DustParticleOptions(0xD8D0FF, 1.25f);

	// Playful followers who call World's End "The End" or "Mr. End"
	private static final Map<String, String[]> NICKNAME_BANTER = Map.ofEntries(
		Map.entry("emma", new String[] {
			"Hey Mr. End! Don't look so serious, we're just walking!",
			"Mr. End's clock halo is doing that shiny spinny thing again!"
		}),
		Map.entry("cecil", new String[] {
			"Ah, Mr. End! Care for a spot of tea before the heat death of the universe?",
			"The End has impeccable timing. Naturally."
		}),
		Map.entry("capshun", new String[] {
			"Mr. End! Put in a good word with Tuesday for me, yeah?",
			"Everybody relax, The End's on our side today."
		}),
		Map.entry("ashur", new String[] {
			"Yo, Mr. End! Race you to the next ridge—no stopping time!",
			"The End's scythe is sick, not gonna lie."
		}),
		Map.entry("pistachio", new String[] {
			"Mr. End keeps checking his watch like we're late for destiny.",
			"I asked The End what time it is and he just stared at the sky."
		}),
		Map.entry("dennis", new String[] {
			"Precision gearwork on Mr. End's halo. Whoever forged those teeth knew their craft.",
			"The End doesn't rust. I respect that."
		}),
		Map.entry("lightbringer", new String[] {
			"Even the end of all hours bows to mercy, when mercy walks beside it.",
			"We stood together at the forge, World's End. Walk gently."
		})
	);

	private static final String[] DIVINE_QUIPS = {
		"Every hour is a gift. Take this one slowly.",
		"The pendulum rests in silver light while kind hearts walk beside us.",
		"(its astronomical halo ticks softly, like distant cathedral chimes)",
		"Gold, platinum, starlight — and a quiet promise that the night will pass.",
		"Even ancient things enjoy a peaceful afternoon."
	};
	private static final String[] TWILIGHT_QUIPS = {
		"Light and shadow share the same dial. Neither owns the noon.",
		"(one wing shimmers diamond-white while the other drips quiet ink)",
		"Mercy on one hand, inevitability on the other. Balanced to the second.",
		"Interesting company you keep. The clock reads both dusk and dawn."
	};
	private static final String[] DREAD_QUIPS = {
		"The clock is ticking backward. Shall we see what unravels first?",
		"(its crimson dial narrows; the halo turns counter-clockwise with a dry iron click)",
		"You called the dread out of the earth. Do not flinch when it answers.",
		"All empires run out of sand. Some faster than others."
	};
	private static final String[] DREAD_NIGHT_QUIPS = {
		"Let the Dread Night howl. I have waited out older darks than this.",
		"Stay close to the chime. Time itself holds the door until sunrise.",
		"(its hourglass glows steadily, counting down every second until dawn)"
	};

	// ================================================================ PERSISTENT DATA
	static final class Profile {
		boolean owned;
		boolean packed;
		int aspectMode;       // 0=Adaptive, 1=Divine, 2=Twilight, 3=Dreadful
		int cosmetic;         // 0=none, 1..4=heist look
		int ownedCosmetics;   // bitmask: bit 1..4
		boolean shinyOwned;
		boolean shinyOn;
		boolean auraOwned;
		boolean auraOn;
		boolean quiet;
		boolean keepUp = true;
		boolean particles = true;
		boolean backAfterFaint = true;
	}

	private static final class SaveBlob {
		boolean disabled;
		Map<String, Profile> players = new HashMap<>();
	}

	public static boolean isDisabled() { return DATA.disabled; }

	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static SaveBlob DATA = new SaveBlob();
	private static Path SAVE_PATH;
	private static boolean dirty;

	private static Profile of(UUID id) {
		return DATA.players.computeIfAbsent(id.toString(), k -> new Profile());
	}

	private static Profile of(ServerPlayer p) {
		return of(p.getUUID());
	}

	private static void load(MinecraftServer s) {
		SAVE_PATH = s.getWorldPath(LevelResource.ROOT).resolve("bmcompanion_worldsend.json");
		DATA = new SaveBlob();
		if (Files.exists(SAVE_PATH)) {
			try {
				SaveBlob b = GSON.fromJson(Files.readString(SAVE_PATH, StandardCharsets.UTF_8), SaveBlob.class);
				if (b != null && b.players != null) DATA = b;
			} catch (Exception e) {
				BMCompanion.LOG.warn("WorldEnd: failed reading save file", e);
			}
		}
		dirty = false;
	}

	private static void save() {
		if (SAVE_PATH == null || !dirty) return;
		net.blackmarket.companion.Perf.writeAtomic(SAVE_PATH, GSON.toJson(DATA));
		dirty = false;
	}

	private static void touch() { dirty = true; }

	// ================================================================ RUNTIME STATE
	static final class PetState {
		final UUID owner;
		final boolean roomHome;
		final Map<String, UUID> parts = new HashMap<>();
		double height = 1.48;
		float yaw;
		String pal = "div";
		int aspect = 1; // 1=div, 2=twi, 3=drd
		int tick;
		int atkCd, stasisCd, eclipseCd, chatterCd = 420, atkAnim, castAnim, happyAnim;
		int blinkTimer = 95, blinkTicks;
		int lastSyncedState = -1;
		String lastSyncedPal = "";
		String lastSyncedExpr = "";
		boolean walking;
		PetState(UUID owner, float yaw, boolean roomHome) {
			this.owner = owner; this.yaw = yaw; this.roomHome = roomHome;
		}
	}

	static final class ForgeRitual {
		final ServerLevel level;
		final Vec3 base;
		final UUID triggerPlayer;
		int tick;
		Display.ItemDisplay orb;
		Display.ItemDisplay hand;
		Display.ItemDisplay pool;
		ForgeRitual(ServerLevel lv, Vec3 base, UUID triggerPlayer) {
			this.level = lv; this.base = base; this.triggerPlayer = triggerPlayer;
		}
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<UUID, Long> FAINT_RETURN = new HashMap<>();
	private static final Map<UUID, Long> FAINT_UNTIL = new HashMap<>();

	/** 8.2d: Dynamic faint cooldown matching Tide's Haste unlock (bm.fret): 45s at rank II / gutter, 80s at rank I, 2 minutes default. */
	private static int faintSeconds(ServerPlayer p) {
		if (p == null) return 120;
		MinecraftServer srv = p.level().getServer();
		int haste = srv == null ? 0 : ChaosGem.score(srv, p, "bm.fret");
		if (haste >= 2 || p.level().dimension().identifier().getPath().equals("gutter")) return 45;
		if (haste == 1) return 80;
		return 120;
	}
	private static String faintLabel(int secs) {
		return secs == 120 ? "2 minutes" : (secs + " seconds");
	}
	public static boolean clearFaintCooldown(ServerPlayer p) {
		if (p == null) return false;
		boolean had = FAINT_RETURN.remove(p.getUUID()) != null;
		Long u = FAINT_UNTIL.remove(p.getUUID());
		return had || (u != null && Life.now < u);
	}
	private static final List<ForgeRitual> RITUALS = new ArrayList<>();
	private static int globalTick = 0;

	// ================================================================ PUBLIC QUERIES (Hooks)
	public static boolean owns(ServerPlayer p) {
		if (p == null) return false;
		Profile pr = of(p);
		if (pr.owned || pr.packed) return true;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) {
				pr.owned = true; touch(); return true;
			}
		}
		return false;
	}

	public static boolean packed(ServerPlayer p) {
		return p != null && of(p).packed;
	}

	public static boolean hasShiny(ServerPlayer p) {
		return p != null && of(p).shinyOwned;
	}

	public static void pack(ServerPlayer p, boolean on) {
		if (p == null) return;
		Profile pr = of(p);
		if (on) pr.owned = true;
		pr.packed = on;
		touch(); save();
	}

	public static boolean isOut(ServerPlayer p) {
		if (p == null) return false;
		for (PetState ps : PETS.values()) {
			if (!ps.roomHome && p.getUUID().equals(ps.owner)) return true;
		}
		return false;
	}

	public static ItemStack clockItem() {
		ItemStack it = new ItemStack(Items.CLOCK);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", ITEM_ID));
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		it.set(DataComponents.CUSTOM_NAME, Component.literal("Chronometer of World's End")
			.withStyle(s -> s.withColor(COLOR).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Forged of Dread, Shadow, Holy Light, and Vorn DNA.").withStyle(s -> s.withColor(0xD0C8B8).withItalic(false)),
			Component.literal("Tier III Mythological Companion — adapts to your party.").withStyle(s -> s.withColor(0x8CF0FF).withItalic(false)),
			Component.literal("Use: Call / Call over  |  Sneak + Use: Menu").withStyle(s -> s.withColor(0xB8E0A0).withItalic(false)),
			Component.literal("Place in Item Frame: Timepiece Sanctuary (slows foes & mends gear).").withStyle(s -> s.withColor(0xFFE08A).withItalic(false))
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bm", ITEM_ID);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return it;
	}

	public static ItemStack dollItem(boolean gold) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", gold ? GDOLL_ID : DOLL_ID));
		it.set(DataComponents.CUSTOM_NAME, Component.literal(gold ? "Golden World's End Doll" : "World's End Doll")
			.withStyle(s -> s.withColor(gold ? 0xFFD848 : COLOR).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("A chibi keepsake of \"Mr. End\".").withStyle(s -> s.withColor(0xC8C0D0).withItalic(false)),
			Component.literal("Right-click a block to place, or display in an Item Frame.").withStyle(s -> s.withColor(0x9AD8FF).withItalic(false))
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bm", gold ? GDOLL_ID : DOLL_ID);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return it;
	}

	// ================================================================ INIT & EVENTS
	public static void init() {
		Present.watch(HOST_TAG, "bm.wep_part", "bm.wehit", "bm.wedoll", "bm.webox", "bm.wefig", "bm.weforge");
		ServerLifecycleEvents.SERVER_STARTED.register(WorldEnd::load);
		ServerTickEvents.END_SERVER_TICK.register(WorldEnd::tick);

		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer p) dismissAllFor(p);
		});

		// Summon / Menu item use
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			String bm = ChaosGem.bmId(p.getMainHandItem());
			if (!ITEM_ID.equals(bm)) return InteractionResult.PASS;
			Profile pr = of(p);
			if (!pr.owned) { pr.owned = true; touch(); save(); }
			if (p.isShiftKeyDown()) openMenu(p);
			else useClock(p);
			return InteractionResult.SUCCESS;
		});

		// Place Chibi / Golden Dolls
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			if (!(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			ItemStack st = p.getMainHandItem();
			String bm = ChaosGem.bmId(st);
			if (!DOLL_ID.equals(bm) && !GDOLL_ID.equals(bm)) return InteractionResult.PASS;
			Vec3 pos = hit.getLocation().add(0, 0.02, 0);
			spawnPlacedDoll(sl, pos, p.getYRot() + 180f, GDOLL_ID.equals(bm));
			if (!p.getAbilities().instabuild) st.shrink(1);
			sl.playSound(null, BlockPos.containing(pos), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.35f);
			return InteractionResult.SUCCESS;
		});

		// Right-click World's End (Normal -> Sit/Stand, Food/Offering -> Feed, Shift+Right-click -> Pet / Menu) or pick up placed doll
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			if (!(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			if (target instanceof Interaction && target.entityTags().contains("bm.webox")) {
				return pickupDoll(p, sl, target);
			}
			Wolf w = resolveHost(target);
			if (w == null) return InteractionResult.PASS;
			PetState ps = PETS.get(w.getUUID());
			if (ps == null || !p.getUUID().equals(ps.owner)) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			String bm = ChaosGem.bmId(held);
			if (p.isShiftKeyDown()) {
				if (ITEM_ID.equals(bm)) {
					openMenu(p);
				} else if (!held.isEmpty() && tryFeed(p, w, ps, held)) {
					return InteractionResult.SUCCESS;
				} else {
					petWorldEnd(p, w, ps);
				}
			} else if (!held.isEmpty() && tryFeed(p, w, ps, held)) {
				return InteractionResult.SUCCESS;
			} else {
				toggleSit(p, w, ps);
			}
			return InteractionResult.SUCCESS;
		});

		// Left-click placed doll to pick up
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			if (target instanceof Interaction && target.entityTags().contains("bm.webox")) {
				return pickupDoll(p, sl, target);
			}
			return InteractionResult.PASS;
		});
	}

	private static final Map<UUID, Integer> PETTED = new HashMap<>();
	private static final Map<UUID, Integer> FORGE_WARN = new HashMap<>();

	/** 8.3b: Feeding & offerings for World's End — matches Claude's exact 1 meal/day & 1 gift/day bond rules (no spam!). */
	private static boolean tryFeed(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		if (held == null || held.isEmpty()) return false;
		if (Bond100.is(held)) {
			p.sendOverlayMessage(Component.literal("You can't give away a Bond 100 Heirloom.").withColor(0xFFE08A));
			return true;
		}
		String bm = ChaosGem.bmId(held);
		boolean isFood = held.has(DataComponents.FOOD) && (bm == null || held.is(Items.GOLDEN_APPLE) || held.is(Items.ENCHANTED_GOLDEN_APPLE));
		boolean isTreasure = bm == null && (held.is(Items.GOLD_INGOT) || held.is(Items.DIAMOND) || held.is(Items.AMETHYST_SHARD) || held.is(Items.CLOCK) || held.is(Items.NETHER_STAR) || held.is(Items.GLOWSTONE_DUST));
		if (!isFood && !isTreasure) return false;
		if (!(w.level() instanceof ServerLevel sl)) return false;

		long day = sl.getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		String itemName = held.getHoverName().getString();

		if (isTreasure) {
			if (m.lastGiftDay == day && sl.getGameTime() - m.lastGiftAt < 24000L) {
				ps.happyAnim = 24;
				sayWE(w, p, "One tribute a day is plenty, mortal. Keep that " + itemName + " until tomorrow's dawn.", Chatter.Kind.ANSWER);
				Speech.note(p, w, Component.literal("one gift a day").withColor(0xAAAAAA));
				return true;
			}
			if (!p.getAbilities().instabuild) held.shrink(1);
			m.lastGiftDay = day;
			m.lastGiftAt = sl.getGameTime();
			int xp = held.is(Items.NETHER_STAR) ? 14 : (held.is(Items.DIAMOND) || held.is(Items.CLOCK) ? 12 : 10);
			w.heal(40.0f);
			ps.happyAnim = 42;
			Bonds.gain(p.getUUID(), KEY, xp);
			Bonds.touch();
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 2.6, w.getZ(), 7, 0.45, 0.35, 0.45, 0.02);
			sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 2.0, w.getZ(), 14, 0.4, 0.45, 0.4, 0.05);
			sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.35f);
			sayWE(w, p, held.is(Items.CLOCK) ? "A tiny sibling of my own dial. I will treasure every tick."
				: "Refined matter, polished by eras. Thank you, mortal.", Chatter.Kind.ANSWER);
			Speech.note(p, w, Component.literal("+" + xp + " bond").withColor(0xFFE066));
			return true;
		}

		// Food: strictly 1 meal per in-game day (matching Claude's Touch.java)
		if (m.lastFedDay == day) {
			ps.happyAnim = 24;
			String fullLine = ps.aspect == 3
				? "Even the dark needs no second helping today. Save that " + itemName + " for tomorrow."
				: "I am still content from today's offering. Save that " + itemName + " for tomorrow.";
			sayWE(w, p, fullLine, Chatter.Kind.ANSWER);
			Speech.note(p, w, Component.literal("one meal a day").withColor(0xAAAAAA));
			return true;
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastFedDay = day;
		int xp = held.is(Items.ENCHANTED_GOLDEN_APPLE) ? 14 : held.is(Items.GOLDEN_APPLE) ? 12 : 8;
		w.heal(28.0f);
		ps.happyAnim = 36;
		Bonds.gain(p.getUUID(), KEY, xp);
		Bonds.touch();
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 2.6, w.getZ(), 6, 0.45, 0.35, 0.45, 0.02);
		sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 2.0, w.getZ(), 10, 0.4, 0.45, 0.4, 0.04);
		sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.35f);
		String reply = ps.aspect == 3 ? "A small warmth against the dark. ...Accepted."
			: "Sweetness offered in good faith. My gratitude, friend.";
		sayWE(w, p, reply, Chatter.Kind.ANSWER);
		Speech.note(p, w, Component.literal("+" + xp + " bond").withColor(xp >= 12 ? 0xFFE066 : 0x80FF40));
		return true;
	}

	private static Wolf resolveHost(Entity target) {
		if (target instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		if (target instanceof Interaction && target.entityTags().contains("bm.wehit") && target.getVehicle() instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		return null;
	}

	// ================================================================ SUMMON & LIFECYCLE
	private static void useClock(ServerPlayer p) {
		Wolf existing = findActivePet(p);
		if (existing != null) {
			if (existing.level() == p.level() && existing.distanceTo(p) <= 10) {
				toggleSit(p, existing, PETS.get(existing.getUUID()));
			} else if (existing.level() == p.level()) {
				Vec3 to = spawnSpot(p);
				existing.setOrderedToSit(false); existing.setInSittingPose(false);
				existing.teleportTo(to.x, to.y, to.z);
				sayWE(existing, p, "A step across the minute. I am here.", Chatter.Kind.ANSWER);
			} else {
				dismissAllFor(p);
				summonPet(p);
			}
			return;
		}
		summonPet(p);
	}

	public static void summonPet(ServerPlayer p) {
		if (p == null || !(p.level() instanceof ServerLevel sl)) return;
		if (DATA.disabled) {
			p.sendOverlayMessage(Component.literal("World's End is currently disabled.").withColor(0xC8A880));
			return;
		}
		if (isOut(p)) return;
		if (!owns(p)) {
			p.sendOverlayMessage(Component.literal("You need the Chronometer of World's End.").withColor(COLOR));
			return;
		}
		Long until = FAINT_UNTIL.get(p.getUUID());
		if (until != null && Life.now < until) {
			long rem = (until - Life.now + 19) / 20;
			p.sendOverlayMessage(Component.literal("World's End is still reforming — " + rem + "s left.").withColor(COLOR));
			return;
		}
		FAINT_UNTIL.remove(p.getUUID());
		// Check standard 3-follower cap
		if (!hasSlot(p)) return;

		Profile pr = of(p);
		// 1-in-25 rare Astral Celestial Shiny unlock on summon!
		if (!pr.shinyOwned && ThreadLocalRandom.current().nextInt(25) == 0) {
			pr.shinyOwned = true;
			pr.shinyOn = true;
			touch(); save();
			p.sendSystemMessage(Component.literal("\u2726 World's End arrives wrapped in Astral Celestial starlight! ")
				.withColor(0xD8E8FF)
				.append(Component.literal("Shiny form unlocked in its Wardrobe!").withColor(0xFFE08A)));
			sl.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.9f, 1.2f);
		}

		Vec3 spot = spawnSpot(p);
		Wolf w = EntityTypes.WOLF.create(sl, EntitySpawnReason.EVENT);
		if (w == null) return;
		w.setPos(spot.x, spot.y, spot.z);
		w.setYRot(p.getYRot() + 180f);
		w.tame(p);
		w.setPersistenceRequired();
		w.setSilent(true);
		w.setInvisible(true);
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		w.setCustomName(Component.literal("World's End").withColor(COLOR));
		w.setCustomNameVisible(false);
		for (String tag : new String[] { HOST_TAG, "bm.ally", "bm.named", "bm.seen" }) w.addTag(tag);

		// Pre-unlocked Tier 3 stats — 8.2d: full Tier III Champion-grade armor, toughness, Fire Res, and Resistance I so Dread mobs can't melt it
		if (w.getAttribute(Attributes.MAX_HEALTH) != null) w.getAttribute(Attributes.MAX_HEALTH).setBaseValue(270.0);
		if (w.getAttribute(Attributes.ARMOR) != null) w.getAttribute(Attributes.ARMOR).setBaseValue(22.0);
		if (w.getAttribute(Attributes.ARMOR_TOUGHNESS) != null) w.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(11.0);
		if (w.getAttribute(Attributes.ATTACK_DAMAGE) != null) w.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(17.5);
		if (w.getAttribute(Attributes.MOVEMENT_SPEED) != null) w.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36);
		if (w.getAttribute(Attributes.KNOCKBACK_RESISTANCE) != null) w.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(0.75);
		w.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0, false, false, false));
		w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0, false, false, false));
		w.setHealth(w.getMaxHealth());

		if (!sl.addFreshEntity(w)) return;
		MinecraftServer srv = sl.getServer();
		if (srv != null) {
			int pid = ChaosGem.score(srv, p, "bm.pid");
			if (pid < 1) { ChaosGem.runAs(srv, p, "function bm:p21/pid"); pid = ChaosGem.score(srv, p, "bm.pid"); }
			if (pid > 0) ChaosGem.setScore(srv, w, "bm.pid", pid);
		}

		int aspect = computeAspect(p, sl);
		String pal = paletteFor(pr, aspect);
		PetState ps = new PetState(p.getUUID(), w.getYRot(), false);
		ps.aspect = aspect;
		ps.pal = pal;
		int stBits = aspectBits(aspect);
		spawnRigParts(sl, w, ps.parts, 1.65f, pal, stBits);
		ps.lastSyncedState = stBits;
		ps.lastSyncedPal = pal;
		ensureHitbox(sl, w);
		PETS.put(w.getUUID(), ps);
		FAINT_RETURN.remove(p.getUUID());

		// Entrance choreography
		EntranceVfx.playArrive(sl, KEY, spot);

		String hello = aspect == 3 ? "The dial turns backward. World's End stands at your side."
			: aspect == 2 ? "Twilight holds the scale. World's End answers."
			: "The pendulum steadies in golden light. World's End is with you.";
		Duo.later(10, () -> { if (w.isAlive() && !p.isRemoved()) { if (!Modes.sayRemembered(p, w, KEY)) sayWE(w, p, hello, Chatter.Kind.ANSWER); } });
	}

	private static boolean hasSlot(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return true;
		if (ChaosGem.score(s, p, "bm.pid") < 1) ChaosGem.runAs(s, p, "function bm:p21/pid");
		boolean vault = p.level().dimension().identifier().toString().equals("bm:gutter") && p.entityTags().contains("bm.gvp");
		ChaosGem.runAs(s, p, "scoreboard players operation #me bm.pid = @s bm.pid");
		ChaosGem.runAs(s, p, vault ? "function bm:p98/count" : "function bm:p58/count");
		int n = ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#fc"), "bm.rng");
		if (!vault) {
			int jc = (int) Crew.mine(p, 96).stream().filter(f -> !f.entityTags().contains("bm.kpbpet")).count();
			if (CeruleanMaw.isOut(p) && Crew.mine(p, 96).stream().noneMatch(f -> f.entityTags().contains(CeruleanMaw.HOST_TAG))) jc++;
			if (StarMage.isOut(p) && Crew.mine(p, 96).stream().noneMatch(f -> f.entityTags().contains(StarMage.HOST_TAG))) jc++;
			if (Pipshark.isOut(p) && Crew.mine(p, 96).stream().noneMatch(f -> f.entityTags().contains(Pipshark.HOST_TAG))) jc++;
			if (Chubby.isOut(p) && Crew.mine(p, 96).stream().noneMatch(f -> f.entityTags().contains(Chubby.HOST_TAG))) jc++;
			if (GentleCreeper.isOut(p) && Crew.mine(p, 96).stream().noneMatch(f -> f.entityTags().contains(GentleCreeper.HOST_TAG))) jc++;
			n = Math.max(n, jc);
		}
		int most = vault ? Math.max(1, ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#lim"), "bm.rng")) : 3;
		if (n < most) return true;
		p.sendOverlayMessage(Component.literal(vault ? "Your crew is full." : "You already have 3 followers with you. Send one home first.").withColor(0xFF9A5A));
		if (!vault) ChaosGem.runAs(s, p, "function bm:p282/ask/worldsend");
		return false;
	}

	private static Vec3 spawnSpot(ServerPlayer p) {
		double rad = Math.toRadians(p.getYRot());
		return p.position().add(-Math.sin(rad) * 2.2, 0.1, Math.cos(rad) * 2.2);
	}

	public static Wolf findActivePet(ServerPlayer p) {
		if (p == null) return null;
		MinecraftServer s = p.level().getServer();
		if (s == null) return null;
		for (var e : PETS.entrySet()) {
			if (!e.getValue().roomHome && p.getUUID().equals(e.getValue().owner)) {
				Entity ent = findEntity(s, e.getKey());
				if (ent instanceof Wolf w && w.isAlive()) return w;
			}
		}
		return null;
	}

	/** 8.2a: Current aspect of World's End (1=Divine, 2=Twilight, 3=Dreadful) + trigger cast pose for HeroArts. */
	public static int activeAspect(Wolf w) {
		if (w == null) return 1;
		PetState ps = PETS.get(w.getUUID());
		return ps != null ? ps.aspect : 1;
	}
	public static void setCastPose(Wolf w, int ticks) {
		if (w == null) return;
		PetState ps = PETS.get(w.getUUID());
		if (ps != null) ps.castAnim = Math.max(ps.castAnim, ticks);
	}

	public static void dismissPet(ServerPlayer p, Wolf w, boolean msg) {
		if (w == null) return;
		PetState ps = PETS.remove(w.getUUID());
		if (w.level() instanceof ServerLevel sl) {
			boolean animated = ps != null && EntranceVfx.playLeave(sl, KEY, w.position(), ps.parts.values());
			if (ps != null) {
				if (animated) ps.parts.clear();
				else discardParts(sl.getServer(), ps.parts);
			}
			if (!animated) {
				for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, w.getBoundingBox().inflate(8),
					x -> x.entityTags().contains("bm.wep_part") && x.entityTags().contains("bm.weo_" + w.getId()))) {
					d.discard();
				}
			}
		}
		Crew.release(w);
		for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
		w.discard();
		if (msg && p != null) p.sendOverlayMessage(Component.literal("World's End folds away into a quiet chime.").withColor(COLOR));
	}

	public static void dismissAllFor(ServerPlayer p) {
		KeepUp.cancel(p, KEY);
		if (p == null) return;
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			PetState ps = PETS.get(u);
			if (ps == null || ps.roomHome || !p.getUUID().equals(ps.owner)) continue;
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) dismissPet(p, w, false);
			else { discardParts(s, ps.parts); PETS.remove(u); }
		}
	}

	public static void stopping(MinecraftServer s) {
		save();
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			PetState ps = PETS.get(u);
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) dismissPet(null, w, false);
			else if (ps != null) { discardParts(s, ps.parts); PETS.remove(u); }
		}
		PETS.clear();
		FAINT_RETURN.clear();
		for (ForgeRitual r : RITUALS) cleanupRitual(r);
		RITUALS.clear();
	}

	// ================================================================ ROOM HOST (Rooms.java)
	public static Wolf spawnRoomHost(ServerLevel sl, String ownerStr, Vec3 pos, float yaw) {
		if (DATA.disabled) return null;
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
		w.setCustomName(Component.literal("World's End").withColor(COLOR));
		w.setCustomNameVisible(false);
		for (String t : new String[] { HOST_TAG, "bm.ffpet", "bm.rmpet", "bm.named", "bm.seen" }) w.addTag(t);
		if (!sl.addFreshEntity(w)) return null;

		Profile pr = of(ownerId);
		int aspect = pr.aspectMode == 0 ? 1 : pr.aspectMode;
		String pal = paletteFor(pr, aspect);
		PetState ps = new PetState(ownerId, yaw, true);
		ps.aspect = aspect;
		ps.pal = pal;
		spawnRigParts(sl, w, ps.parts, 1.55f, pal, aspectBits(aspect));
		ps.lastSyncedState = aspectBits(aspect);
		ps.lastSyncedPal = pal;
		ensureHitbox(sl, w);
		PETS.put(w.getUUID(), ps);
		return w;
	}

	public static void discardRoomHost(Wolf w) {
		if (w == null) return;
		dismissPet(null, w, false);
	}

	// ================================================================ DYNAMIC ALIGNMENT ASPECTS
	private static boolean isVillainFollower(String key, Entity f) {
		if (key == null) return false;
		if ("shadow".equals(key)) return !(f instanceof Wolf sw && OwnShadow.pure(sw));
		return Temper.villainCombat(key) || EXTRA_VILLAINS.contains(key);
	}

	/** Computes 1=Divine, 2=Twilight, 3=Dreadful based on ALL active followers & Dread Night! */
	private static int computeAspect(ServerPlayer owner, ServerLevel sl) {
		Profile pr = of(owner);
		if (pr.aspectMode >= 1 && pr.aspectMode <= 3) return pr.aspectMode;
		boolean hasKind = false;
		boolean hasVillain = false;
		Set<UUID> seen = new HashSet<>();

		// 1. Check EVERY active follower in Crew.mine (catches all 75+ followers, ChaosGem, OwnShadow, OwnElite, etc.)
		for (TamableAnimal f : Crew.mine(owner, 64)) {
			if (!f.isAlive() || f.level() != sl || f.entityTags().contains(HOST_TAG)) continue;
			seen.add(f.getUUID());
			if (f.entityTags().contains(ChaosGem.HOST_TAG) || f.entityTags().contains("bm.velown")) {
				hasVillain = true;
			} else if (f.entityTags().contains(OwnShadow.PET)) {
				if (f instanceof Wolf sw && OwnShadow.pure(sw)) hasKind = true;
				else hasVillain = true;
			} else {
				Crew.Info ci = Crew.info(f);
				String k = ci != null ? ci.key() : null;
				if (KEY.equals(k)) continue;
				if (k != null && isVillainFollower(k, f)) hasVillain = true;
				else if (k != null) hasKind = true;
			}
		}
		// 2. Also check Life.crew(owner) for any follower not yet matched by Crew.mine
		for (Life.S st : Life.crew(owner)) {
			if (!st.f.isAlive() || st.f.level() != sl || st.f.distanceTo(owner) > 64 || seen.contains(st.f.getUUID())) continue;
			String k = st.r.key;
			if (KEY.equals(k)) continue;
			if (isVillainFollower(k, st.f)) hasVillain = true;
			else hasKind = true;
		}
		// 3. Direct check on OwnShadow body just in case
		TamableAnimal sh = OwnShadow.body(owner);
		if (sh != null && sh.isAlive() && sh.level() == sl && !seen.contains(sh.getUUID())) {
			if (sh instanceof Wolf sw && OwnShadow.pure(sw)) hasKind = true;
			else hasVillain = true;
		}

		if (hasKind && hasVillain) return 2; // Twilight / Neutral (split right down the middle!)
		if (hasVillain) return 3;            // Dreadful
		if (hasKind) return 1;               // Divine
		// Alone with player: Dreadful during Dread Night, Divine otherwise
		return Watchers.dread(sl) ? 3 : 1;
	}

	private static String paletteFor(Profile pr, int aspect) {
		if (pr.shinyOwned && pr.shinyOn) return "sh";
		if (pr.cosmetic >= 1 && pr.cosmetic <= 4 && (pr.ownedCosmetics & (1 << pr.cosmetic)) != 0) return "c" + pr.cosmetic;
		return aspect == 3 ? "drd" : aspect == 2 ? "twi" : "div";
	}

	private static int aspectBits(int aspect) {
		return aspect == 3 ? ST_DREAD : aspect == 2 ? ST_TWILIGHT : 0;
	}

	// ================================================================ 7-PART RIG & CLIENT SYNC
	private static int roleId(String role) {
		return switch (role) {
			case "body"  -> 1;
			case "head"  -> 2;
			case "halo"  -> 3;
			case "wingr" -> 4;
			case "wingl" -> 5;
			case "armr"  -> 6;
			case "arml"  -> 7;
			default -> 0;
		};
	}

	private static void spawnRigParts(ServerLevel sl, Entity host, Map<String, UUID> out, float scale, String pal, int stateBits) {
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
			if (d == null) continue;
			d.setPos(host.getX(), host.getY() + 1.48, host.getZ());
			d.setYRot(host.getYRot()); d.setXRot(0f);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setPosRotInterpolationDuration(2);
			d.addTag("bm.wep_part");
			d.addTag("bm.wep_" + role);
			d.addTag("bm.weo_" + host.getId());
			// 8.2u: No fullbright override — let Minecraft directional shading sculpt cloth folds, cowl & antique bronze!
			setSyncedItem(d, "bm:we_" + role + "_" + pal, roleId(role), stateBits);
			Transformation tr = new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(scale, scale, scale), new Quaternionf());
			((DisplayAccess) d).bm$setTransformation(tr);
			sl.addFreshEntity(d);
			out.put(role, d.getUUID());
		}
	}

	private static void setSyncedItem(Display.ItemDisplay d, String modelId, int role, int stateBits) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(modelId));
		CompoundTag cd = new CompoundTag();
		cd.putInt("we", role);
		cd.putInt("st", stateBits);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		d.setItemStack(it);
	}

	private static void syncRigItems(ServerLevel sl, Map<String, UUID> parts, String pal, int stateBits, String expr) {
		for (String role : PART_ROLES) {
			UUID id = parts.get(role);
			if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
				String modelId = "head".equals(role) ? ("bm:we_head_" + pal + expr) : ("bm:we_" + role + "_" + pal);
				setSyncedItem(d, modelId, roleId(role), stateBits);
			}
		}
	}

	private static void syncHeadExpr(ServerLevel sl, Map<String, UUID> parts, String pal, int stateBits, String expr) {
		UUID id = parts.get("head");
		if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
			setSyncedItem(d, "bm:we_head_" + pal + expr, roleId("head"), stateBits);
		}
	}

	private static void ensureHitbox(ServerLevel sl, Wolf w) {
		for (Entity p : w.getPassengers()) if (p.entityTags().contains("bm.wehit")) return;
		Interaction hit = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.EVENT);
		if (hit == null) return;
		hit.setWidth(1.35f);
		hit.setHeight(2.75f);
		hit.setResponse(true);
		hit.addTag("bm.wehit");
		hit.setPos(w.getX(), w.getY(), w.getZ());
		sl.addFreshEntity(hit);
		hit.startRiding(w, true, true);
	}

	/** Called every tick by Glue.beforeSend so parts ride smoothly with the invisible host. */
	public static void syncParts(ServerLevel level) {
		for (var entry : PETS.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Wolf w) || !w.isAlive()) continue;
			PetState ps = entry.getValue();
			double targetH = w.isOrderedToSit() ? 1.06 : 1.48;
			ps.height += Math.clamp(targetH - ps.height, -0.018, 0.018);

			float targetYaw = w.getYRot();
			LivingEntity tgt = w.getTarget();
			if (tgt != null && tgt.isAlive()) targetYaw = yawToward(w.position(), tgt.position());
			else if (w.getOwner() != null && w.distanceTo(w.getOwner()) <= 14 && w.getDeltaMovement().horizontalDistanceSqr() < 0.002) {
				targetYaw = yawToward(w.position(), w.getOwner().position());
			}
			ps.yaw = Mth.approachDegrees(ps.yaw, targetYaw, 14f);

			double rad = Math.toRadians(ps.yaw);
			double fx = -Math.sin(rad), fz = Math.cos(rad);
			double lx =  Math.cos(rad), lz = Math.sin(rad);
			double hx = w.getX(), hy = w.getY(), hz = w.getZ();

			for (var pe : ps.parts.entrySet()) {
				if (!(level.getEntity(pe.getValue()) instanceof Display.ItemDisplay d)) continue;
				double localL = 0, localU = ps.height, localF = 0;
				switch (pe.getKey()) {
					case "head"  -> { localU = ps.height + 0.80; localF =  0.00; }
					case "halo"  -> { localU = ps.height + 0.90; localF = -0.50; }
					case "wingr" -> { localL = -0.44; localU = ps.height + 0.44; localF = -0.34; }
					case "wingl" -> { localL =  0.44; localU = ps.height + 0.44; localF = -0.34; }
					case "armr"  -> { localL = -0.54; localU = ps.height + 0.36; localF =  0.04; }
					case "arml"  -> { localL =  0.54; localU = ps.height + 0.36; localF =  0.04; }
					default -> {}
				}
				d.setPos(hx + lx * localL + fx * localF, hy + localU, hz + lz * localL + fz * localF);
				d.setYRot(ps.yaw);
				d.setXRot(0f);
			}
		}
	}

	private static float yawToward(Vec3 from, Vec3 to) {
		return (float) Math.toDegrees(Math.atan2(-(to.x - from.x), to.z - from.z));
	}

	// ================================================================ SERVER TICK
	private static void tick(MinecraftServer s) {
		globalTick++;
		if (DATA.disabled) {
			if (globalTick % 40 == 0) purgeAll(s);
			if (globalTick % 600 == 0) save();
			return;
		}
		tickRituals(s);
		// Full House pending call hook (bm.we_call set by p282/call after sending one of the 3 followers home)
		for (ServerPlayer pl : s.getPlayerList().getPlayers()) {
			if (pl.entityTags().contains("bm.we_call")) {
				pl.removeTag("bm.we_call");
				if (!isOut(pl) && owns(pl)) {
					Duo.later(1, () -> { if (!isOut(pl) && !pl.isRemoved()) summonPet(pl); });
				}
			}
		}
		tickPets(s);
		if (net.blackmarket.companion.Perf.every(globalTick, 10, 5)) scanGroundForge(s);
		if (net.blackmarket.companion.Perf.enabled ? (globalTick % 60 == 29) : (globalTick % 20 == 0)) tickFrameSanctuary(s);
		if (net.blackmarket.companion.Perf.every(globalTick, 20, 9)) sweepOrphans(s);
		if (globalTick % 600 == 0) save();
	}

	/** Removes every active World's End follower, room host, display model part, hitbox, and forge ritual prop across all loaded levels. */
	public static int purgeAll(MinecraftServer s) {
		if (s == null) return 0;
		int removed = 0;
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			PetState ps = PETS.remove(u);
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) {
				Crew.release(w);
				for (Entity pass : new ArrayList<>(w.getPassengers())) { pass.discard(); removed++; }
				w.discard();
				removed++;
			}
			if (ps != null) {
				for (UUID pid : ps.parts.values()) {
					Entity pe = findEntity(s, pid);
					if (pe != null && !pe.isRemoved()) { pe.discard(); removed++; }
				}
			}
		}
		PETS.clear();
		FAINT_RETURN.clear();
		for (ForgeRitual r : new ArrayList<>(RITUALS)) {
			if (r.orb != null && !r.orb.isRemoved()) removed++;
			if (r.hand != null && !r.hand.isRemoved()) removed++;
			if (r.pool != null && !r.pool.isRemoved()) removed++;
			cleanupRitual(r);
		}
		RITUALS.clear();
		// Sweep any stray/orphaned World's End entities across every loaded dimension
		for (ServerLevel sl : s.getAllLevels()) {
			List<Entity> stray = new ArrayList<>();
			for (Entity e : sl.getAllEntities()) {
				if (e.isRemoved()) continue;
				var tags = e.entityTags();
				if (tags.contains(HOST_TAG) || tags.contains("bm.wep_part") || tags.contains("bm.wehit") || tags.contains("bm.weforge")) {
					stray.add(e);
				}
			}
			for (Entity e : stray) {
				if (e instanceof Wolf w) Crew.release(w);
				for (Entity pass : new ArrayList<>(e.getPassengers())) {
					if (!pass.isRemoved()) { pass.discard(); removed++; }
				}
				if (!e.isRemoved()) { e.discard(); removed++; }
			}
		}
		return removed;
	}

	private static void tickPets(MinecraftServer s) {
		// Auto-return after fainting (2 minutes)
		if (!FAINT_RETURN.isEmpty() && globalTick % 20 == 0) {
			var fit = FAINT_RETURN.entrySet().iterator();
			while (fit.hasNext()) {
				var fe = fit.next();
				ServerPlayer fp = s.getPlayerList().getPlayer(fe.getKey());
				if (fp == null) continue;
				Profile pr = of(fp);
				if (!pr.backAfterFaint || isOut(fp)) { fit.remove(); continue; }
				if (Life.now < fe.getValue() || !fp.isAlive() || fp.isRemoved()) continue;
				fit.remove();
				summonPet(fp);
			}
		}
		if (PETS.isEmpty()) return;

		List<ServerPlayer> across = new ArrayList<>();
		var it = PETS.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			PetState ps = entry.getValue();
			Entity ent = findEntity(s, entry.getKey());
			if (!(ent instanceof Wolf w) || !(w.level() instanceof ServerLevel sl) || !w.isAlive() || w.isRemoved()) {
				discardParts(s, ps.parts);
				it.remove();
				if (!ps.roomHome) {
					ServerPlayer left = s.getPlayerList().getPlayer(ps.owner);
					if (left != null && left.isAlive()) {
						Profile pr = of(left);
						boolean died = KeepUp.isRealDeath(ent);
						if (died) {
							int secs = faintSeconds(left);
							long readyAt = Life.now + secs * 20L;
							FAINT_UNTIL.put(left.getUUID(), readyAt);
							if (pr.backAfterFaint) FAINT_RETURN.put(left.getUUID(), readyAt);
							String label = faintLabel(secs);
							left.sendSystemMessage(Component.literal("[").withColor(0x555555)
								.append(Component.literal("Black Market").withColor(0xAA00AA).withStyle(st -> st.withBold(true)))
								.append(Component.literal("] ").withColor(0x555555))
								.append(Component.literal("World's End faints! ").withColor(COLOR).withStyle(st -> st.withBold(true)))
								.append(Component.literal("Its chronometer needs " + label + " before it can reform.").withColor(0xAAAAAA)));
						} else {
							KeepUp.fellBehind(left, KEY, "World's End", COLOR);
						}
					}
				}
				continue;
			}
			ps.tick++;

			// Room host tick
			if (ps.roomHome) {
				if (ps.tick % 20 == 0) {
					w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
					ensureHitbox(sl, w);
					Profile pr = of(ps.owner);
					int aspect = pr.aspectMode == 0 ? (Watchers.dread(sl) ? 3 : 1) : pr.aspectMode;
					String pal = paletteFor(pr, aspect);
					ps.aspect = aspect; ps.pal = pal;
				}
				if (ps.happyAnim > 0) ps.happyAnim--;
				if (ps.blinkTicks > 0) ps.blinkTicks--;
				else if (--ps.blinkTimer <= 0) { ps.blinkTicks = 4; ps.blinkTimer = 75 + ThreadLocalRandom.current().nextInt(70); }
				String expr = ps.happyAnim > 0 ? "_happy" : (ps.blinkTicks > 0 ? "_blink" : "");
				int stBits = (w.isOrderedToSit() ? ST_SIT : 0) | (ps.happyAnim > 0 ? ST_HAPPY : 0) | aspectBits(ps.aspect);
				if (stBits != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal)) {
					ps.lastSyncedState = stBits; ps.lastSyncedPal = ps.pal; ps.lastSyncedExpr = expr;
					syncRigItems(sl, ps.parts, ps.pal, stBits, expr);
				} else if (!expr.equals(ps.lastSyncedExpr)) {
					ps.lastSyncedExpr = expr;
					syncHeadExpr(sl, ps.parts, ps.pal, stBits, expr);
				}
				continue;
			}

			// Active follower tick
			ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);
			if (owner == null || !owner.isAlive() || owner.isRemoved()) {
				discardParts(s, ps.parts); Crew.release(w); w.discard(); it.remove(); continue;
			}

			Profile pr = of(owner);
			ps.walking = !w.isOrderedToSit() && w.getDeltaMovement().horizontalDistanceSqr() > 0.002;
			if (ps.atkAnim > 0) ps.atkAnim--;
			if (ps.castAnim > 0) ps.castAnim--;
			if (ps.happyAnim > 0) ps.happyAnim--;
			if (ps.atkCd > 0) ps.atkCd--;
			if (ps.stasisCd > 0) ps.stasisCd--;
			if (ps.eclipseCd > 0) ps.eclipseCd--;

			// Cross-dimension follow & Claude-exact Keep Up
			if (ps.tick % 20 == 0 && owner.level() != w.level() && !w.isOrderedToSit()) { across.add(owner); continue; }
			if (ps.tick % 20 == 0 && !w.isOrderedToSit() && !w.isPassenger() && owner.level() == sl) {
				double d2 = owner.distanceToSqr(w);
				if (d2 > 96 * 96) {
					discardParts(s, ps.parts); Crew.release(w); w.discard(); it.remove();
					KeepUp.fellBehind(owner, KEY, "World's End", COLOR);
					continue;
				}
				if (d2 > 30 * 30 && (KeepUp.enabled(owner) || pr.keepUp) && KeepUp.onSafeGround(owner)) {
					Vec3 spot = spawnSpot(owner);
					w.teleportTo(spot.x, spot.y, spot.z);
				}
			}

			// Dynamic alignment aspect check every 10 ticks (0.5s) for crisp live form-shifting!
			if (ps.tick % 10 == 0) {
				int nextAspect = computeAspect(owner, sl);
				String nextPal = paletteFor(pr, nextAspect);
				if (nextAspect != ps.aspect) {
					ps.aspect = nextAspect;
					sl.sendParticles(nextAspect == 3 ? DUST_DREAD : nextAspect == 2 ? DUST_DIAM : DUST_GOLD,
						w.getX(), w.getY() + 1.5, w.getZ(), 28, 0.65, 0.85, 0.65, 0.03);
					sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.6, w.getZ(), 12, 0.5, 0.6, 0.5, 0.05);
					sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.75f, nextAspect == 3 ? 0.62f : 1.35f);
					if (!pr.quiet) {
						String shiftLine = nextAspect == 3 ? "Dark company... the clock turns backward."
							: nextAspect == 2 ? "Light and shadow in equal measure. Twilight takes the dial."
							: "Kind company warms the pendulum. Radiance returns.";
						sayWE(w, owner, shiftLine, Chatter.Kind.REACT);
					}
				}
				ps.pal = nextPal;
			}

			if (ps.tick % 20 == 0) {
				w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				w.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 1200, 0, false, false, false));
				w.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 1200, 0, false, false, false));
				ensureHitbox(sl, w);
				// Steady Tier III sustain (stronger out of combat, gentle in combat so Dread mobs don't chip it down)
				if (w.getHealth() < w.getMaxHealth()) w.heal(w.getTarget() == null ? 3.5f : 1.5f);
				// Bond XP & Together-day growth over time
				Bonds.Memo wm = Bonds.of(owner.getUUID(), KEY);
				Bonds.noteMet(s, wm);
				if (ps.tick % 1200 == 0) {
					wm.minutesTogether++;
					int before = Roster.bondLevel(wm.pts);
					Bonds.gain(owner.getUUID(), KEY, 8); Bonds.touch();
					int after = Roster.bondLevel(wm.pts);
					if (after > before) {
						owner.sendSystemMessage(Component.literal("Your bond with World's End is now level " + after + ".").withColor(COLOR));
					}
				}
				// Waiting out Dread Nights — steady time aura grants owner subtle Resistance I nearby
				if (Watchers.dread(sl) && owner.distanceTo(w) <= 14) {
					owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 60, 0, true, false, true));
				}
			}

			// Ambient particles & rare "Sands of Eternity" aura (respects Settings -> Particles!)
			if (pr.particles && ps.tick % 6 == 0) {
				if (pr.auraOwned && pr.auraOn) {
					double ang = ps.tick * 0.18;
					sl.sendParticles(DUST_GOLD, w.getX() + Math.cos(ang) * 1.15, w.getY() + 1.35 + Math.sin(ang * 0.7) * 0.5, w.getZ() + Math.sin(ang) * 1.15, 1, 0, 0, 0, 0);
					sl.sendParticles(DUST_DIAM, w.getX() - Math.cos(ang) * 1.15, w.getY() + 1.75 - Math.sin(ang * 0.7) * 0.5, w.getZ() - Math.sin(ang) * 1.15, 1, 0, 0, 0, 0);
				} else if (ps.tick % 12 == 0) {
					DustParticleOptions d = pr.shinyOwned && pr.shinyOn ? DUST_STAR
						: ps.aspect == 3 ? DUST_DREAD : ps.aspect == 2 ? DUST_VORN : DUST_GOLD;
					sl.sendParticles(d, w.getX(), w.getY() + 1.55, w.getZ(), 1, 0.45, 0.45, 0.45, 0.01);
				}
			}

			// Combat AI (Respects passive battle mode = 2 and sitting)
			int fmode = Math.clamp(ChaosGem.score(s, owner, "bm.fmode"), 0, 2);
			ChaosGem.setScore(s, w, "bm.fmode", fmode);
			boolean calm = w.isOrderedToSit() || fmode == 2;
			if (calm) {
				w.setTarget(null);
			} else {
				tickCombat(sl, owner, w, ps, fmode);
			}

			// Ambient chatter & playful follower nicknames ("The End" / "Mr. End")
			if (!pr.quiet && --ps.chatterCd <= 0) {
				ps.chatterCd = 900 + ThreadLocalRandom.current().nextInt(700);
				if (w.getTarget() == null && owner.distanceTo(w) <= 18 && !Chatter.hushed(owner)) {
					if (!tryPlayfulDuo(owner, w)) {
						String[] pool = Watchers.dread(sl) ? DREAD_NIGHT_QUIPS
							: ps.aspect == 3 ? DREAD_QUIPS : ps.aspect == 2 ? TWILIGHT_QUIPS : DIVINE_QUIPS;
						sayWE(w, owner, pool[ThreadLocalRandom.current().nextInt(pool.length)], Chatter.Kind.IDLE);
					}
				}
			}

			// Expressive mask states (blink, happy, fierce in combat/cast)
			if (ps.blinkTicks > 0) ps.blinkTicks--;
			else if (--ps.blinkTimer <= 0) { ps.blinkTicks = 4; ps.blinkTimer = 75 + ThreadLocalRandom.current().nextInt(70); }
			String expr = ps.happyAnim > 0 ? "_happy"
				: (ps.atkAnim > 0 || ps.castAnim > 0 || w.getTarget() != null ? "_fierce"
				: (ps.blinkTicks > 0 ? "_blink" : ""));

			// Sync animation state bits & palette to client displays
			int stBits = (w.isOrderedToSit() ? ST_SIT : 0)
				| (ps.walking ? ST_WALK : 0)
				| (ps.atkAnim > 0 ? ST_ATK : 0)
				| (ps.happyAnim > 0 ? ST_HAPPY : 0)
				| (ps.castAnim > 0 ? ST_CAST : 0)
				| aspectBits(ps.aspect);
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

	private static boolean tryPlayfulDuo(ServerPlayer owner, Wolf we) {
		if (ThreadLocalRandom.current().nextInt(3) != 0) return false;
		for (Life.S st : Life.crew(owner)) {
			String[] lines = NICKNAME_BANTER.get(st.r.key);
			if (lines != null && st.f.isAlive() && st.f.distanceTo(we) <= 14) {
				String line = lines[ThreadLocalRandom.current().nextInt(lines.length)];
				Words.say(owner, st.f, line, Chatter.Kind.IDLE, "happy", "");
				return true;
			}
		}
		return false;
	}

	// ================================================================ TIER 3 COMBAT (FAIR BOSS BALANCE)
	private static void tickCombat(ServerLevel sl, ServerPlayer owner, Wolf w, PetState ps, int fmode) {
		LivingEntity tgt = w.getTarget();
		if (tgt != null && (!tgt.isAlive() || tgt.level() != sl || tgt.distanceTo(w) > 26 || Foes.spared(tgt, owner))) {
			w.setTarget(null); tgt = null;
		}
		if (tgt == null && ps.tick % 10 == 0) {
			LivingEntity cand = (owner.tickCount - owner.getLastHurtMobTimestamp() <= 160) ? owner.getLastHurtMob() : null;
			if (cand != null && (!cand.isAlive() || cand.level() != sl || cand.distanceTo(owner) > 22 || Foes.spared(cand, owner))) cand = null;
			if (cand == null && (owner.tickCount - owner.getLastHurtByMobTimestamp() <= 160)) {
				LivingEntity h = owner.getLastHurtByMob();
				if (h != null && h.isAlive() && h.level() == sl && h.distanceTo(owner) <= 22 && !Foes.spared(h, owner)) cand = h;
			}
			if (cand == null && fmode == 0) {
				for (Mob m : sl.getEntitiesOfClass(Mob.class, owner.getBoundingBox().inflate(16),
					m -> m.isAlive() && !Foes.spared(m, owner) && (m.getTarget() == owner
						|| net.blackmarket.companion.gear.Kit.hostile(m)
						|| (m.getTarget() instanceof TamableAnimal ta && ta.getOwner() == owner)))) {
					cand = m; break;
				}
			}
			if (cand != null) { w.setTarget(cand); tgt = cand; }
		}
		if (tgt == null) return;
		final LivingEntity target = tgt;

		double dist = w.distanceTo(target);
		boolean boss = target.entityTags().contains(Shadows.HOST) || target.entityTags().contains(Elites.HOST);

		// 1. Pendulum Cleave (melee/mid-range scythe arc)
		if (dist <= 4.4 && ps.atkCd <= 0) {
			ps.atkCd = 44;
			ps.atkAnim = 18;
			int bondBonus = Math.min(6, Roster.bondLevel(Bonds.of(owner.getUUID(), KEY).pts) / 15);
			float dmg = (float) (14 + bondBonus);
			// Cleave target + up to 2 adjacent hostiles
			for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, target.getBoundingBox().inflate(2.4),
				e -> e.isAlive() && (e == target || (e instanceof Mob m && net.blackmarket.companion.gear.Kit.hostile(m) && !Foes.spared(m, owner))))) {
				foe.hurtServer(sl, sl.damageSources().mobAttack(w), foe == target ? dmg : dmg * 0.65f);
			}
			Vec3 mid = w.position().lerp(target.position(), 0.6).add(0, 1.1, 0);
			sl.sendParticles(ps.aspect == 3 ? DUST_DREAD : ps.aspect == 2 ? DUST_VORN : DUST_GOLD, mid.x, mid.y, mid.z, 16, 0.5, 0.3, 0.5, 0.04);
			sl.sendParticles(ParticleTypes.SWEEP_ATTACK, mid.x, mid.y, mid.z, 1, 0, 0, 0, 0);
			sl.playSound(null, BlockPos.containing(mid), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 0.8f, ps.aspect == 3 ? 0.72f : 1.15f);
			if (!target.isAlive()) { Bonds.gain(owner.getUUID(), KEY, 4); Bonds.touch(); }
		}

		// 2. Chrono Stasis (slows/freezes regular hostiles; bosses resist full freeze -> brief Slowness I!)
		if (dist <= 7.5 && ps.stasisCd <= 0) {
			ps.stasisCd = 220;
			ps.castAnim = 22;
			sl.playSound(null, w.blockPosition(), SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.9f, 1.35f);
			for (int i = 0; i < 20; i++) {
				double a = i * Math.PI * 2.0 / 20.0;
				sl.sendParticles(i % 4 == 0 ? DUST_VORN : DUST_DIAM, w.getX() + Math.cos(a) * 4.5, w.getY() + 0.8, w.getZ() + Math.sin(a) * 4.5, 1, 0, 0, 0, 0);
			}
			for (Mob m : sl.getEntitiesOfClass(Mob.class, w.getBoundingBox().inflate(6.0),
				m -> m.isAlive() && (m == target || net.blackmarket.companion.gear.Kit.hostile(m)) && !Foes.spared(m, owner))) {
				boolean isBoss = m.entityTags().contains(Shadows.HOST) || m.entityTags().contains(Elites.HOST);
				if (isBoss) {
					m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0)); // fair counterplay: bosses resist stasis!
				} else {
					m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 60, 4));
					m.setDeltaMovement(Vec3.ZERO);
				}
			}
		}

		// 3. Eclipse Hourglass (burst pillar + self-mend)
		if (dist <= 11.0 && ps.eclipseCd <= 0) {
			ps.eclipseCd = 340;
			ps.castAnim = 26;
			Vec3 at = tgt.position();
			sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0, at.z, 28, 0.5, 1.2, 0.5, 0.08);
			sl.sendParticles(ps.aspect == 3 ? DUST_DREAD : DUST_GOLD, at.x, at.y + 0.8, at.z, 22, 0.7, 0.5, 0.7, 0.03);
			sl.sendParticles(DUST_VORN, at.x, at.y + 0.4, at.z, 12, 0.9, 0.2, 0.9, 0.02);
			sl.playSound(null, BlockPos.containing(at), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9f, ps.aspect == 3 ? 0.6f : 1.05f);
			// Balanced damage: 22 vs normal mobs, 18 vs Dread Shadows/Elite Vorn (still capped by Duel.Hide)
			tgt.hurtServer(sl, sl.damageSources().indirectMagic(w, w), boss ? 18.0f : 22.0f);
			w.heal(12.0f);
		}
	}

	// ================================================================ 4-ITEM GROUND-FORGE RITUAL
	private static boolean isDreadCatalyst(String id) {
		return "dread_essence".equals(id) || "dread_token".equals(id) || "dread_remnant".equals(id);
	}

	private static void scanGroundForge(MinecraftServer s) {
		if (DATA.disabled || RITUALS.size() >= 3) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel sl)) continue;
			List<ItemEntity> drops = sl.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10),
				it -> it.isAlive() && !it.getItem().isEmpty() && it.tickCount >= 12);
			if (drops.size() < 4) continue;

			ItemEntity dread = null, shadow = null, holy = null, vorn = null;
			for (ItemEntity ie : drops) {
				String id = ChaosGem.bmId(ie.getItem());
				if (id == null) continue;
				if (dread == null && isDreadCatalyst(id)) dread = ie;
				else if (shadow == null && "shadow_essence".equals(id)) shadow = ie;
				else if (holy == null && "holy_essence".equals(id)) holy = ie;
				else if (vorn == null && "vorn_dna".equals(id)) vorn = ie;
			}
			if (dread == null || shadow == null || holy == null || vorn == null) continue;
			Vec3 center = dread.position().add(shadow.position()).add(holy.position()).add(vorn.position()).scale(0.25);
			if (dread.position().distanceTo(center) > 3.5 || shadow.position().distanceTo(center) > 3.5
				|| holy.position().distanceTo(center) > 3.5 || vorn.position().distanceTo(center) > 3.5) continue;

			// 8.3b: World's End can only be ground-forged ONCE per player!
			Profile pr = of(p);
			boolean alreadyForging = RITUALS.stream().anyMatch(r -> p.getUUID().equals(r.triggerPlayer));
			if (owns(p) || alreadyForging) {
				if (Life.now - FORGE_WARN.getOrDefault(p.getUUID(), -200) > 100) {
					FORGE_WARN.put(p.getUUID(), Life.now);
					p.sendOverlayMessage(Component.literal("You have already bound World's End — its Chronometer can only be forged once.").withColor(COLOR));
				}
				continue;
			}
			pr.owned = true; touch(); save();

			// Consume 1 of each catalyst
			consumeOne(dread); consumeOne(shadow); consumeOne(holy); consumeOne(vorn);
			startForgeRitual(sl, center, p);
			return;
		}
	}

	private static void consumeOne(ItemEntity ie) {
		ItemStack st = ie.getItem();
		if (st.getCount() <= 1) ie.discard();
		else { st.shrink(1); ie.setItem(st); }
	}

	public static void startForgeRitual(ServerLevel sl, Vec3 center, ServerPlayer p) {
		if (DATA.disabled) {
			if (p != null) p.sendOverlayMessage(Component.literal("World's End is currently disabled.").withColor(0xC8A880));
			return;
		}
		ForgeRitual r = new ForgeRitual(sl, center, p != null ? p.getUUID() : null);
		// Play our custom 13-second choreographed ritual music!
		Shadows.run(sl, center, "playsound bmcompanion:worldsend.forge record @a[distance=..48] ~ ~ ~ 1.0 1.0");
		sl.sendParticles(ParticleTypes.END_ROD, center.x, center.y + 0.5, center.z, 24, 0.4, 0.3, 0.4, 0.05);
		if (p != null) {
			p.sendSystemMessage(Component.literal("Dread, Shadow, Holy Light, and Vorn DNA converge into a blinding radiance...")
				.withColor(COLOR).withStyle(s -> s.withItalic(true)));
		}
		RITUALS.add(r);
	}

	private static void tickRituals(MinecraftServer s) {
		if (RITUALS.isEmpty()) return;
		var it = RITUALS.iterator();
		while (it.hasNext()) {
			ForgeRitual r = it.next();
			r.tick++;
			ServerLevel sl = r.level;
			Vec3 b = r.base;
			int t = r.tick;

			// ---- PHASE 1 (ticks 1..52 / 0.0s..2.6s): Beautiful Convergence Orb rises ----
			if (t == 1) {
				r.orb = spawnProp(sl, b.add(0, 0.6, 0), "we_forge_orb", 0.2f);
				if (r.orb != null) ((DisplayAccess) r.orb).bm$setBrightness(new Brightness(15, 15));
			}
			if (t <= 52 && r.orb != null && !r.orb.isRemoved()) {
				float u = t / 52f;
				double y = b.y + 0.6 + u * 1.4;
				r.orb.setPos(b.x, y, b.z);
				float sc = 0.25f + u * 0.72f;
				setPropTransform(r.orb, sc, new Quaternionf().rotateY(t * 0.14f).rotateX(t * 0.07f));
				double rad = (1.6 - u * 1.2);
				for (int i = 0; i < 4; i++) {
					double a = t * 0.22 + i * Math.PI * 0.5;
					DustParticleOptions dp = i == 0 ? DUST_GOLD : i == 1 ? DUST_DIAM : i == 2 ? DUST_DREAD : DUST_VORN;
					sl.sendParticles(dp, b.x + Math.cos(a) * rad, y + Math.sin(t * 0.15 + i) * 0.25, b.z + Math.sin(a) * rad, 1, 0, 0, 0, 0);
				}
				if (t % 4 == 0) sl.sendParticles(ParticleTypes.END_ROD, b.x, y, b.z, 2, 0.2, 0.2, 0.2, 0.02);
			}

			// ---- PHASE 2 (ticks 52..108 / 2.6s..5.4s): Ground Rumbles & Dark Hand Erupts, Grasps & Swirls Archaic Magic ----
			if (t == 52) {
				sl.playSound(null, BlockPos.containing(b), SoundEvents.WARDEN_DIG, SoundSource.BLOCKS, 1.1f, 0.55f);
				r.pool = spawnProp(sl, b.add(0, 0.04, 0), "dsh_pool", 0.2f);
				r.hand = spawnProp(sl, b.add(0, -1.2, 0), "dsh_hand", 1.55f);
			}
			if (t >= 52 && t <= 108) {
				float u = (t - 52) / 56f;
				// Rumble particles on the ground
				if (t % 3 == 0) {
					double a = ThreadLocalRandom.current().nextDouble() * Math.PI * 2;
					sl.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.DEEPSLATE.defaultBlockState()),
						b.x + Math.cos(a) * 1.1, b.y + 0.1, b.z + Math.sin(a) * 1.1, 4, 0.2, 0.1, 0.2, 0.08);
					sl.sendParticles(ParticleTypes.SQUID_INK, b.x, b.y + 0.5, b.z, 3, 0.4, 0.4, 0.4, 0.02);
				}
				if (r.pool != null && !r.pool.isRemoved()) {
					setPropTransform(r.pool, Math.min(1.65f, 0.3f + u * 2.2f), new Quaternionf().rotateY(t * 0.06f));
				}
				// Hand rises smoothly to y+1.55 and grasps the orb
				double handY = b.y - 1.2 + Math.min(1.0, u * 2.6) * 2.65;
				if (r.hand != null && !r.hand.isRemoved()) {
					r.hand.setPos(b.x, handY, b.z);
					setPropTransform(r.hand, 1.55f, new Quaternionf().rotateY(t * 0.05f));
				}
				if (r.orb != null && !r.orb.isRemoved()) {
					double oy = Math.max(b.y + 2.0, handY + 0.45);
					r.orb.setPos(b.x, oy, b.z);
					setPropTransform(r.orb, 0.95f + 0.08f * (float) Math.sin(t * 0.6f), new Quaternionf().rotateY(t * 0.32f));
					// Swirling archaic magic rings tightly around the grasped orb
					for (int i = 0; i < 6; i++) {
						double a = t * 0.34 + i * Math.PI / 3.0;
						double rr = 1.15 + 0.25 * Math.sin(t * 0.2);
						DustParticleOptions dp = i % 3 == 0 ? DUST_GOLD : i % 3 == 1 ? DUST_DREAD : DUST_VORN;
						sl.sendParticles(dp, b.x + Math.cos(a) * rr, oy + Math.sin(a * 2) * 0.35, b.z + Math.sin(a) * rr, 1, 0, 0, 0, 0);
					}
					if (t % 6 == 0) sl.sendParticles(ParticleTypes.ENCHANT, b.x, oy + 0.2, b.z, 8, 0.7, 0.5, 0.7, 0.4);
				}
			}

			// ---- PHASE 3 (ticks 108..136 / 5.4s..6.8s): Dark Hand Tosses It Straight Up & Sinks Back ----
			if (t == 108) {
				sl.playSound(null, BlockPos.containing(b), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 0.85f, 0.9f);
				sl.sendParticles(ParticleTypes.END_ROD, b.x, b.y + 2.2, b.z, 30, 0.4, 0.4, 0.4, 0.16);
			}
			if (t >= 108 && t <= 136) {
				float u = (t - 108) / 28f;
				float easeOut = 1f - (1f - u) * (1f - u);
				if (r.orb != null && !r.orb.isRemoved()) {
					double oy = b.y + 2.1 + easeOut * 6.8;
					r.orb.setPos(b.x, oy, b.z);
					setPropTransform(r.orb, 0.95f - u * 0.15f, new Quaternionf().rotateY(t * 0.45f));
					sl.sendParticles(ParticleTypes.END_ROD, b.x, oy - 0.3, b.z, 3, 0.12, 0.2, 0.12, 0.02);
					sl.sendParticles(DUST_GOLD, b.x, oy, b.z, 2, 0.25, 0.2, 0.25, 0.01);
				}
				if (r.hand != null && !r.hand.isRemoved()) {
					r.hand.setPos(b.x, b.y + 1.45 - u * 3.0, b.z);
					if (t == 136) { r.hand.discard(); r.hand = null; }
				}
				if (r.pool != null && !r.pool.isRemoved()) {
					setPropTransform(r.pool, Math.max(0.05f, 1.65f * (1f - u)), new Quaternionf().rotateY(t * 0.06f));
					if (t == 136) { r.pool.discard(); r.pool = null; }
				}
			}

			// ---- PHASE 4 (ticks 136..210 / 6.8s..10.5s): Slow Descent + 5 Divine Lightning Strikes as Chronometer Forms ----
			if (t == 136 && r.orb != null && !r.orb.isRemoved()) {
				// Transform the orb into the rotating Chronometer of World's End!
				ItemStack clk = clockItem();
				r.orb.setItemStack(clk);
				sl.sendParticles(ParticleTypes.END_ROD, b.x, b.y + 8.9, b.z, 24, 0.3, 0.3, 0.3, 0.14);
			}
			if (t >= 136 && t <= 212) {
				float u = (t - 136) / 76f;
				double oy = b.y + 8.9 - u * 7.8;
				if (r.orb != null && !r.orb.isRemoved()) {
					r.orb.setPos(b.x, oy, b.z);
					setPropTransform(r.orb, 1.15f, new Quaternionf().rotateY(t * 0.12f));
					if (t % 2 == 0) {
						sl.sendParticles(ParticleTypes.END_ROD, b.x, oy, b.z, 2, 0.25, 0.2, 0.25, 0.01);
						sl.sendParticles(DUST_DIAM, b.x, oy, b.z, 1, 0.3, 0.2, 0.3, 0.01);
					}
				}
				// 5 visual-only Divine Lightning bolts around the forge site
				if (t == 140 || t == 152 || t == 164 || t == 176 || t == 188) {
					int idx = (t - 140) / 12;
					double ang = idx * Math.PI * 2.0 / 5.0;
					double lx = b.x + Math.cos(ang) * 3.6;
					double lz = b.z + Math.sin(ang) * 3.6;
					LightningBolt bolt = EntityTypes.LIGHTNING_BOLT.create(sl, EntitySpawnReason.EVENT);
					if (bolt != null) {
						bolt.setPos(lx, b.y, lz);
						bolt.setVisualOnly(true);
						sl.addFreshEntity(bolt);
					}
					sl.sendParticles(DUST_GOLD, lx, b.y + 0.6, lz, 18, 0.4, 0.5, 0.4, 0.05);
				}
			}

			// ---- PHASE 5 (tick 214 / 10.7s): Relic Settles Gently ----
			if (t >= 214) {
				cleanupRitual(r);
				ItemEntity drop = new ItemEntity(sl, b.x, b.y + 1.1, b.z, clockItem());
				drop.setDeltaMovement(0, 0.06, 0);
				drop.setUnlimitedLifetime();
				drop.setPermanentlyInvulnerable(true);
				sl.addFreshEntity(drop);
				sl.sendParticles(ParticleTypes.END_ROD, b.x, b.y + 1.0, b.z, 32, 0.5, 0.5, 0.5, 0.06);
				sl.playSound(null, BlockPos.containing(b), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.3f);

				ServerPlayer near = r.triggerPlayer != null ? s.getPlayerList().getPlayer(r.triggerPlayer) : null;
				if (near != null) {
					Profile pr = of(near);
					pr.owned = true;
					touch(); save();
					near.sendSystemMessage(Component.literal("\u2726 The Chronometer of World's End settles softly at your feet.")
						.withColor(COLOR));
				}
				it.remove();
			}
		}
	}

	private static Display.ItemDisplay spawnProp(ServerLevel sl, Vec3 pos, String model, float scale) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
		if (d == null) return null;
		d.setPos(pos.x, pos.y, pos.z);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.addTag("bm.weforge");
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", model));
		d.setItemStack(st);
		setPropTransform(d, scale, new Quaternionf());
		sl.addFreshEntity(d);
		return d;
	}

	private static void setPropTransform(Display.ItemDisplay d, float scale, Quaternionf rot) {
		DisplayAccess a = (DisplayAccess) d;
		a.bm$setTransformation(new Transformation(new Vector3f(), rot, new Vector3f(scale, scale, scale), new Quaternionf()));
		a.bm$setInterpolation(2);
		a.bm$setInterpolationDelay(0);
	}

	private static void cleanupRitual(ForgeRitual r) {
		if (r.orb != null) { r.orb.discard(); r.orb = null; }
		if (r.hand != null) { r.hand.discard(); r.hand = null; }
		if (r.pool != null) { r.pool.discard(); r.pool = null; }
	}

	// ================================================================ FRAME SANCTUARY & DOLLS
	private static void tickFrameSanctuary(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel sl)) continue;
			for (ItemFrame fr : sl.getEntitiesOfClass(ItemFrame.class, p.getBoundingBox().inflate(14))) {
				if (!ITEM_ID.equals(ChaosGem.bmId(fr.getItem()))) continue;
				// Gently slow hostiles within 10 blocks
				for (Mob m : sl.getEntitiesOfClass(Mob.class, fr.getBoundingBox().inflate(10),
					m -> m.isAlive() && net.blackmarket.companion.gear.Kit.hostile(m))) {
					m.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false));
				}
				if (globalTick % 60 == 0) {
					sl.sendParticles(DUST_GOLD, fr.getX(), fr.getY() + 0.1, fr.getZ(), 2, 0.2, 0.2, 0.2, 0);
				}
				// Mend 1 durability on damaged worn gear every 15s (300 ticks) when owner stands within 10 blocks
				if (globalTick % 300 == 0 && p.distanceTo(fr) <= 10) {
					for (var slot : new net.minecraft.world.entity.EquipmentSlot[] {
						net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
						net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET,
						net.minecraft.world.entity.EquipmentSlot.MAINHAND }) {
						ItemStack eq = p.getItemBySlot(slot);
						if (!eq.isEmpty() && eq.isDamageableItem() && eq.getDamageValue() > 0) {
							eq.setDamageValue(eq.getDamageValue() - 1);
							sl.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.0, p.getZ(), 3, 0.3, 0.4, 0.3, 0.01);
							break;
						}
					}
				}
			}
		}
	}

	private static void spawnPlacedDoll(ServerLevel sl, Vec3 pos, float yaw, boolean gold) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.EVENT);
		if (d == null) return;
		d.setPos(pos.x, pos.y + 0.42, pos.z);
		d.setYRot(yaw);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.addTag("bm.wedoll");
		if (gold) d.addTag("bm.wedoll_g");
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", gold ? GDOLL_ID : DOLL_ID));
		d.setItemStack(st);
		((DisplayAccess) d).bm$setTransformation(new Transformation(new Vector3f(), new Quaternionf(), new Vector3f(0.85f, 0.85f, 0.85f), new Quaternionf()));
		sl.addFreshEntity(d);

		Interaction box = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.EVENT);
		if (box != null) {
			box.setPos(pos.x, pos.y, pos.z);
			box.setWidth(0.6f); box.setHeight(0.85f); box.setResponse(true);
			box.addTag("bm.webox");
			box.addTag("bm.weof_" + d.getUUID());
			sl.addFreshEntity(box);
		}
	}

	private static InteractionResult pickupDoll(ServerPlayer p, ServerLevel sl, Entity box) {
		UUID dollId = null;
		for (String t : box.entityTags()) {
			if (t.startsWith("bm.weof_")) {
				try { dollId = UUID.fromString(t.substring(8)); } catch (Exception ignored) {}
			}
		}
		boolean gold = false;
		if (dollId != null && sl.getEntity(dollId) instanceof Display.ItemDisplay d) {
			gold = d.entityTags().contains("bm.wedoll_g");
			d.discard();
		}
		box.discard();
		Life.give(p, dollItem(gold));
		sl.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.6f, 1.3f);
		return InteractionResult.SUCCESS;
	}

	private static void sweepOrphans(MinecraftServer s) {
		Set<UUID> validParts = new HashSet<>();
		for (PetState ps : PETS.values()) validParts.addAll(ps.parts.values());
		Set<UUID> validForge = new HashSet<>();
		for (ForgeRitual r : RITUALS) {
			if (r.orb != null) validForge.add(r.orb.getUUID());
			if (r.hand != null) validForge.add(r.hand.getUUID());
			if (r.pool != null) validForge.add(r.pool.getUUID());
		}
		for (Entity e : Present.watched(HOST_TAG)) if (!PETS.containsKey(e.getUUID())) { if (e instanceof TamableAnimal t) Crew.release(t); e.discard(); }
		for (Entity e : Present.watched("bm.wep_part")) if (!e.entityTags().contains("bm.wep_statue") && !validParts.contains(e.getUUID())) e.discard();
		for (Entity e : Present.watched("bm.wehit")) if (!(e.getVehicle() instanceof Wolf w) || !PETS.containsKey(w.getUUID())) e.discard();
		for (Entity e : Present.watched("bm.weforge")) if (!validForge.contains(e.getUUID())) e.discard();
	}

	// ================================================================ INTERACTIONS
	private static void toggleSit(ServerPlayer p, Wolf w, PetState ps) {
		boolean sit = !w.isOrderedToSit();
		if (sit && Duel.blockSit(w)) return;
		if (sit && Duel.sitLocked(p)) { Duel.warnNoSit(p); return; }
		w.setOrderedToSit(sit); w.setInSittingPose(sit); w.getNavigation().stop();
		if (ps != null) ps.lastSyncedState = -1;
		w.level().playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, sit ? 0.8f : 1.25f);
		sayWE(w, p, sit ? "(its wings fold inward like a mantle as it drifts into quiet meditation)" : "(its wings unfurl and the clockwork halo resumes its turn)", Chatter.Kind.ANSWER);
	}

	private static void petWorldEnd(ServerPlayer p, Wolf w, PetState ps) {
		if (!(w.level() instanceof ServerLevel sl)) return;
		if (Life.now - PETTED.getOrDefault(w.getUUID(), -100) < 10) return;
		PETTED.put(w.getUUID(), Life.now);
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 2.6, w.getZ(), 5, 0.4, 0.3, 0.4, 0.02);
		sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.65f, 1.45f);
		if (ps != null) { ps.happyAnim = 40; ps.lastSyncedState = -1; }
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		m.pets++;
		if (Life.now - m.lastPetGain > 600) {
			m.lastPetGain = Life.now;
			Bonds.gain(p.getUUID(), KEY, 1);
			Speech.note(p, w, Component.literal("+1 bond").withColor(0x80FF40));
		}
		Bonds.touch();
		String[] lines = {
			"(the clock hands dip softly in a quiet bow)",
			"(its hourglass shimmers with warm golden sand)",
			"Even the end of time appreciates a gentle hand."
		};
		sayWE(w, p, lines[ThreadLocalRandom.current().nextInt(lines.length)], Chatter.Kind.ANSWER);
	}

	// ================================================================ PARTNERS PAGE ROW & NATIVE MENUS
	public static void row(ServerPlayer p, net.minecraft.nbt.ListTag acts) {
		if (!owns(p)) return;
		boolean out = isOut(p);
		acts.add(OwnShadow.button(out ? "Send World's End home" : "Call World's End", out ? "#c8c8c8" : "#e8d48a",
			out ? "World's End folds away into a quiet chime" : "Call World's End to your side", CODE_TOGGLE));
		acts.add(OwnShadow.button("\u2699 Menu", "white", "Open World's End's menu, Wardrobe & Settings", CODE_MENU));
		if (packed(p)) {
			acts.add(OwnShadow.button("Take the item back", "gray", "Take the Chronometer of World's End off the Rat Pack", CODE_TAKEBACK));
		}
	}

	private static ActionButton btn(String text, int col, String tip, int code) {
		return new ActionButton(
			new CommonButtonData(Component.literal(text).withColor(col), Optional.of(Component.literal(tip)), 195),
			Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + code))));
	}

	private static Component pageTitle(String sub) {
		var base = Component.literal("World's End").withColor(COLOR);
		return sub == null || sub.isEmpty() ? base : base.append(Component.literal("  \u00b7  " + sub).withColor(0xAAAAAA));
	}

	public static void openMenu(ServerPlayer p) {
		if (!owns(p)) {
			p.sendOverlayMessage(Component.literal("You need the Chronometer of World's End.").withColor(COLOR));
			return;
		}
		Long until = FAINT_UNTIL.get(p.getUUID());
		if (until != null && Life.now < until) {
			long rem = (until - Life.now + 19) / 20;
			p.sendOverlayMessage(Component.literal("World's End is still reforming — " + rem + "s left.").withColor(COLOR));
			return;
		}
		FAINT_UNTIL.remove(p.getUUID());
		boolean out = isOut(p);
		Wolf active = findActivePet(p);
		int bond = Roster.bondLevel(Bonds.of(p.getUUID(), KEY).pts);
		Profile pr = of(p);
		String aspectName = pr.aspectMode == 0 ? "Adaptive" : pr.aspectMode == 1 ? "Divine" : pr.aspectMode == 2 ? "Twilight" : "Dreadful";
		String header = "Bond Lv." + bond + " / 100  \u00b7  Tier V Mythical  \u00b7  Aspect: " + aspectName;

		List<ActionButton> acts = new ArrayList<>();
		// Standard tab buttons lifted cleanly by BmDialogScreen into top Wardrobe / Settings tabs!
		acts.add(btn("Wardrobe", 0xFFE08A, "Switch Aspects, Heist Cosmetics, Shiny & Sands of Eternity aura.", CODE_WARDROBE));
		acts.add(btn("Settings", 0x9AD0FF, "Chatter, Keep up, Particles, and Return after fainting.", CODE_SETTINGS));
		acts.add(btn(out ? "Send home" : "Call World's End", out ? 0xD0A8A8 : 0x90E890,
			out ? "Send World's End home." : "Call World's End to your side.", CODE_TOGGLE));
		if (active != null) {
			acts.add(btn(active.isOrderedToSit() ? "Follow me" : "Sit / Meditate", 0xA8E0FF,
				active.isOrderedToSit() ? "Unfold its wings and follow." : "Fold its wings in serene meditation.", CODE_SIT));
		}
		acts.add(btn("Its Ways", 0xD8C0FF, "Learn about World's End's abilities, aspects & Timepiece Sanctuary.", CODE_WAYS));
		if (findRoom(p) != null) {
			acts.add(btn("Room", 0xB8E0A0, "Open World's End's Room menu.", CODE_ROOM));
		}

		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(pageTitle(""), Optional.empty(), true, false, DialogAction.CLOSE,
				List.of(new PlainMessage(Component.literal(header).withColor(0xD8D8D8), 320)), List.of()),
			acts, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	private static void openWardrobe(ServerPlayer p) {
		Profile pr = of(p);
		int coins = countGutterCoins(p);
		List<ActionButton> acts = new ArrayList<>();
		acts.add(btn("Settings", 0x9AD0FF, "Settings for World's End.", CODE_SETTINGS));
		String[] aspLabels = { "Adaptive (Auto)", "Divine Aspect", "Twilight Aspect", "Dreadful Aspect" };
		int[] aspCols = { 0xE8D48A, 0xFFF2B0, 0x98E0FF, 0xE84868 };
		for (int i = 0; i < 4; i++) {
			boolean sel = pr.aspectMode == i && pr.cosmetic == 0 && !pr.shinyOn;
			acts.add(btn((sel ? "\u2714 " : "") + aspLabels[i], aspCols[i],
				i == 0 ? "Shifts dynamically based on kind/villainous followers & Dread Nights." : "Lock World's End to this alignment form.",
				CODE_ASPECT_0 + i));
		}
		for (int c = 1; c <= 4; c++) {
			boolean owned = (pr.ownedCosmetics & (1 << c)) != 0;
			boolean sel = owned && pr.cosmetic == c && !pr.shinyOn;
			String lbl = (sel ? "\u2714 " : "") + COSM_NAMES[c] + (owned ? "" : " (" + COSM_COSTS[c] + " Coins)");
			acts.add(btn(lbl, COSM_COLS[c],
				owned ? "Equip this Heist Cosmetic." : "Buy with " + COSM_COSTS[c] + " Gutter Coins (you have " + coins + ").",
				CODE_COSM_0 + c));
		}
		if (pr.shinyOwned) {
			acts.add(btn((pr.shinyOn ? "\u2714 " : "") + "\u2726 Astral Celestial (Shiny)", 0xD8F0FF,
				"Toggle World's End's rare Astral Celestial starlight form.", CODE_SHINY));
		}
		String auraLbl = (pr.auraOwned && pr.auraOn ? "\u2714 " : "") + "Sands of Eternity Aura"
			+ (pr.auraOwned ? (pr.auraOn ? " (On)" : " (Off)") : " (" + AURA_COST + " Coins)");
		acts.add(btn(auraLbl, 0xFFE680,
			pr.auraOwned ? "Toggle orbiting gold & diamond time motes." : "Buy rare particle aura for " + AURA_COST + " Gutter Coins.",
			CODE_AURA));
		acts.add(btn("\u00ab Back", 0xC8C8C8, "Back to World's End's menu.", CODE_MENU));

		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(pageTitle("wardrobe"), Optional.empty(), true, false, DialogAction.CLOSE,
				List.of(new PlainMessage(Component.literal("Gutter Coins carried: " + coins + ". Heist cosmetics & alignment aspects.").withColor(0xD8D8D8), 320)), List.of()),
			acts, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	private static void openSettings(ServerPlayer p) {
		Profile pr = of(p);
		List<ActionButton> acts = new ArrayList<>();
		acts.add(btn("Wardrobe", 0xFFE08A, "Switch Aspects, Heist Cosmetics, Shiny & aura.", CODE_WARDROBE));
		acts.add(btn("Chatter: " + (pr.quiet ? "off" : "on"), pr.quiet ? 0xD0A8A8 : 0x9AD0FF,
			"Toggle World's End's ambient speech & playful nicknames.", CODE_QUIET));
		acts.add(btn("Keep up: " + (pr.keepUp ? "on" : "off"), pr.keepUp ? 0x9AD0FF : 0xD0A8A8,
			"Teleport to your side if left more than 30 blocks behind.", CODE_KEEPUP));
		acts.add(btn("Particles: " + (pr.particles ? "on" : "off"), pr.particles ? 0x9AD0FF : 0xD0A8A8,
			"Toggle World's End's ambient time-dust & aura particles.", CODE_PARTS));
		acts.add(btn("Return after fainting: " + (pr.backAfterFaint ? "on" : "off"), pr.backAfterFaint ? 0xFFE08A : 0xD0A8A8,
			"Automatically reform 2 minutes after fainting in battle.", CODE_FAINTRET));
		acts.add(btn("\u00ab Back", 0xC8C8C8, "Back to World's End's menu.", CODE_MENU));

		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(pageTitle("settings"), Optional.empty(), true, false, DialogAction.CLOSE,
				List.of(new PlainMessage(Component.literal("Settings for World's End.").withColor(0xD8D8D8), 320)), List.of()),
			acts, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	private static void openWays(ServerPlayer p) {
		String body =
			"• Adaptive Aspects: Kind followers bring out its radiant Divine form; villainous followers or Dread Nights bring out its Dreadful form (clock ticking backward); a mixed crew brings out its split Twilight form.\n"
			+ "• Innate Tier III: Ready to fight Dread Shadows and Elite Vorn without Ava's Honours, and steady through Dread Nights.\n"
			+ "• Combat: Pendulum Cleave (scythe arc), Chrono Stasis (freezes normal foes, briefly slows bosses), and Eclipse Hourglass (burst + self-mend).\n"
			+ "• Timepiece Sanctuary: Place the Chronometer in an Item Frame to slow nearby foes and mend worn gear every 15s.\n"
			+ "• Playful followers like Emma, Cecil, Capshun & Ashur affectionately call it \"The End\" or \"Mr. End\".";
		List<ActionButton> acts = List.of(
			btn("Wardrobe", 0xFFE08A, "World's End's wardrobe & aspects.", CODE_WARDROBE),
			btn("Settings", 0x9AD0FF, "Settings for World's End.", CODE_SETTINGS),
			btn("\u00ab Back", 0xC8C8C8, "Back to World's End's menu.", CODE_MENU)
		);
		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(pageTitle("its ways"), Optional.empty(), true, false, DialogAction.CLOSE,
				List.of(new PlainMessage(Component.literal(body).withColor(0xE8E4D8), 340)), List.of()),
			acts, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}

	public static boolean handleAction(MinecraftServer s, ServerPlayer p, int code) {
		if (code < CODE_MIN || code > CODE_MAX) return false;
		Profile pr = of(p);
		switch (code) {
			case CODE_TOGGLE -> {
				if (isOut(p)) dismissAllFor(p);
				else summonPet(p);
			}
			case CODE_MENU -> openMenu(p);
			case CODE_TAKEBACK -> {
				if (packed(p)) {
					pack(p, false);
					Life.give(p, clockItem());
				}
			}
			case CODE_SIT -> {
				Wolf w = findActivePet(p);
				if (w != null) toggleSit(p, w, PETS.get(w.getUUID()));
				openMenu(p);
			}
			case CODE_WAYS -> openWays(p);
			case CODE_WARDROBE -> openWardrobe(p);
			case CODE_SETTINGS -> openSettings(p);
			case CODE_ROOM -> {
				Rooms.Room r = findRoom(p);
				if (r != null && Rooms.idOf(r) instanceof String id) Rooms.page(p, id, r);
			}
			case CODE_DISMISS -> dismissAllFor(p);
			case CODE_SHINY -> {
				if (pr.shinyOwned) {
					pr.shinyOn = !pr.shinyOn;
					if (pr.shinyOn) pr.cosmetic = 0;
					touch(); save(); refreshAppearance(p);
				}
				openWardrobe(p);
			}
			case CODE_AURA -> {
				if (!pr.auraOwned) {
					if (!spendGutterCoins(p, AURA_COST)) {
						p.sendOverlayMessage(Component.literal("You need " + AURA_COST + " Gutter Coins for Sands of Eternity.").withColor(0xFF9A5A));
						openWardrobe(p); return true;
					}
					pr.auraOwned = true; pr.auraOn = true;
					p.sendOverlayMessage(Component.literal("\u2726 Unlocked Sands of Eternity aura!").withColor(0xFFE680));
				} else {
					pr.auraOn = !pr.auraOn;
				}
				touch(); save(); openWardrobe(p);
			}
			case CODE_QUIET -> { pr.quiet = !pr.quiet; touch(); save(); openSettings(p); }
			case CODE_KEEPUP -> { pr.keepUp = !pr.keepUp; touch(); save(); openSettings(p); }
			case CODE_PARTS -> { pr.particles = !pr.particles; touch(); save(); openSettings(p); }
			case CODE_FAINTRET -> { pr.backAfterFaint = !pr.backAfterFaint; touch(); save(); openSettings(p); }
			case CODE_SWAP -> {
				dismissAllFor(p);
				p.removeTag("bm.fhcard");
				ChaosGem.runAs(s, p, "scoreboard players operation #me bm.pid = @s bm.pid");
				ChaosGem.runAs(s, p, "function bm:p282/call");
			}
			default -> {
				if (code >= CODE_ASPECT_0 && code <= CODE_ASPECT_0 + 3) {
					pr.aspectMode = code - CODE_ASPECT_0;
					pr.cosmetic = 0; pr.shinyOn = false;
					touch(); save(); refreshAppearance(p); openWardrobe(p);
				} else if (code >= CODE_COSM_0 + 1 && code <= CODE_COSM_0 + 4) {
					int c = code - CODE_COSM_0;
					if ((pr.ownedCosmetics & (1 << c)) == 0) {
						if (!spendGutterCoins(p, COSM_COSTS[c])) {
							p.sendOverlayMessage(Component.literal("You need " + COSM_COSTS[c] + " Gutter Coins for " + COSM_NAMES[c] + ".").withColor(0xFF9A5A));
							openWardrobe(p); return true;
						}
						pr.ownedCosmetics |= (1 << c);
						p.sendOverlayMessage(Component.literal("Unlocked " + COSM_NAMES[c] + "!").withColor(COSM_COLS[c]));
					}
					pr.cosmetic = c; pr.shinyOn = false;
					touch(); save(); refreshAppearance(p); openWardrobe(p);
				}
			}
		}
		return true;
	}

	private static void refreshAppearance(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		Profile pr = of(p);
		for (var e : PETS.entrySet()) {
			PetState ps = e.getValue();
			if (!p.getUUID().equals(ps.owner)) continue;
			Entity ent = findEntity(s, e.getKey());
			if (ent instanceof Wolf w && w.level() instanceof ServerLevel sl) {
				ps.aspect = ps.roomHome ? (pr.aspectMode == 0 ? 1 : pr.aspectMode) : computeAspect(p, sl);
				ps.pal = paletteFor(pr, ps.aspect);
				ps.lastSyncedPal = "";
			}
		}
	}

	private static Rooms.Room findRoom(ServerPlayer p) {
		String me = p.getUUID().toString();
		Rooms.Room best = null;
		for (Rooms.Room r : Rooms.rooms()) {
			if (r.owner.equals(me) && KEY.equals(r.key) && (best == null || Rooms.isMain(r))) best = r;
		}
		return best;
	}

	private static int countGutterCoins(ServerPlayer p) {
		int total = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if ("gutter_coin".equals(ChaosGem.bmId(st))) total += st.getCount();
		}
		return total;
	}

	private static boolean spendGutterCoins(ServerPlayer p, int cost) {
		if (p.getAbilities().instabuild) return true;
		if (countGutterCoins(p) < cost) return false;
		int left = cost;
		for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
			ItemStack st = p.getInventory().getItem(i);
			if ("gutter_coin".equals(ChaosGem.bmId(st))) {
				int take = Math.min(left, st.getCount());
				st.shrink(take);
				left -= take;
			}
		}
		return true;
	}

	// ================================================================ ADMIN COMMANDS
	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		return Commands.literal("worldsend")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			.then(Commands.literal("disable").executes(ctx -> {
				DATA.disabled = true; touch(); save();
				int n = purgeAll(ctx.getSource().getServer());
				ctx.getSource().sendSuccess(() -> Component.literal("World's End disabled for now (removed " + n + " active entities/model parts). Use /bmcompanion worldsend enable to re-enable.").withColor(0xFFB060), true);
				return 1;
			}))
			.then(Commands.literal("enable").executes(ctx -> {
				DATA.disabled = false; touch(); save();
				ctx.getSource().sendSuccess(() -> Component.literal("World's End re-enabled.").withColor(0x8AE08A), true);
				return 1;
			}))
			.then(Commands.literal("purge").executes(ctx -> {
				int n = purgeAll(ctx.getSource().getServer());
				ctx.getSource().sendSuccess(() -> Component.literal("Purged " + n + " active World's End follower/model/ritual entities across all loaded dimensions.").withColor(COLOR), true);
				return 1;
			}))
			.then(Commands.literal("give").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				of(p).owned = true; touch(); save();
				Life.give(p, clockItem());
				ctx.getSource().sendSuccess(() -> Component.literal("Gave Chronometer of World's End.").withColor(COLOR), false);
				return 1;
			}))
			.then(Commands.literal("forge").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Vec3 at = spawnSpot(p);
				startForgeRitual((ServerLevel) p.level(), at, p);
				ctx.getSource().sendSuccess(() -> Component.literal("Triggered World's End Ground-Forge Ritual!").withColor(COLOR), false);
				return 1;
			}))
			.then(Commands.literal("doll").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Life.give(p, dollItem(false));
				return 1;
			}))
			.then(Commands.literal("gdoll").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Life.give(p, dollItem(true));
				return 1;
			}))
			.then(Commands.literal("shiny").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p); pr.owned = true; pr.shinyOwned = true; pr.shinyOn = true; pr.cosmetic = 0;
				touch(); save(); refreshAppearance(p);
				ctx.getSource().sendSuccess(() -> Component.literal("Unlocked & equipped World's End Astral Celestial Shiny!").withColor(0xD8F0FF), false);
				return 1;
			}))
			.then(Commands.literal("cosmetics").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p); pr.owned = true; pr.ownedCosmetics = 0b11110; pr.auraOwned = true; pr.auraOn = true;
				touch(); save();
				ctx.getSource().sendSuccess(() -> Component.literal("Unlocked all World's End Heist Cosmetics & Sands of Eternity aura.").withColor(COLOR), false);
				return 1;
			}));
	}

	// ================================================================ HELPERS
	private static void sayWE(Entity host, ServerPlayer p, String text, Chatter.Kind kind) {
		if (host != null && host.isAlive()) {
			Speech.say(host, KEY, "World's End", COLOR, text, p, kind);
		} else if (p != null) {
			p.sendOverlayMessage(Component.literal(text).withColor(COLOR));
		}
	}

	private static Entity findEntity(MinecraftServer s, UUID id) {
		if (s == null || id == null) return null;
		for (ServerLevel lv : s.getAllLevels()) {
			Entity e = lv.getEntity(id);
			if (e != null) return e;
		}
		return null;
	}

	private static void discardParts(MinecraftServer s, Map<String, UUID> parts) {
		if (s == null || parts == null) return;
		for (UUID pid : parts.values()) {
			Entity pe = findEntity(s, pid);
			if (pe != null) pe.discard();
		}
	}
}
