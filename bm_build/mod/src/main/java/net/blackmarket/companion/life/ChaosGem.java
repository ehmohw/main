package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5k: FOLLOWER #65 — THE GEM OF CHAOS (Unified GoC-Grade Overhaul).
 * The Dread-corrupted twin & antithesis to The Gem of Creativity (GoC).
 *
 * Unified with Claude's Black Market follower architecture:
 *  - 5-part sculpted 233-facet crystal rig (body, face, halo, wing_r, wing_l) matching GoC's exact bone offsets,
 *    scale 0.8f, teleport_duration = 2, registered in Bodies/ClientBodies for silky 60 FPS movement & exact hitboxes.
 *  - Follower Item ("The Gem of Chaos" / chaos_prism): Use = Call / Call Over (recall); Sneak + Use = Wardrobe Menu!
 *  - Partner Wheel: Offhand-add via Rat Pack or Partner Wheel (bm.pw64 = 1), plus Take the item back (code 9970).
 *  - Raid Contract: NEVER auto-given — purchased strictly from The Recruiter in the Heist Den once unlocked (bm.cx_own >= 1).
 *  - Item Frame Trick: Framing chaos_prism lets The Gem of Chaos climb out and live at home around the frame (p68 style!).
 *  - Death Cleanup & Orphan Sweeper: Owner death immediately dismisses active pet & discards all parts; 1s orphan sweep.
 *  - Visible Flying Spinning Crystal Shard Projectiles (Entropy Fracture) + Unstable Crystals + Rich Emoticon Personality & Jukebox Dance!
 */
public final class ChaosGem {
	private ChaosGem() {}

	public static final String HOST_TAG = "bm.cxpet";
	public static final String BOSS_TAG = "bm.cxboss";
	public static final int COLOR = 0xD848FF;

	private static final String[] LOOK_NAMES = {
		"Its own colours", "Crimson Facets", "Void Facets", "Gilded Facets", "Diamond Facets", "Netherite Facets"
	};
	private static final String[] LOOK_COLORS = {
		"#d848ff", "#e8345a", "#8e62ff", "#f2b838", "#48dcff", "#b882b4"
	};
	private static final String[] LOOK_SUFS = {
		"", "_crimson", "_void", "_gilded", "_diamond", "_netherite"
	};
	private static final String[] PART_ROLES = { "body", "face", "halo", "wing_r", "wing_l" };

	private static final DustParticleOptions DUST_MAG  = new DustParticleOptions(0xD838FF, 1.3f);
	private static final DustParticleOptions DUST_CRIM = new DustParticleOptions(0xFF2458, 1.4f);
	private static final DustParticleOptions DUST_CYAN = new DustParticleOptions(0x48F0FF, 1.2f);
	private static final DustParticleOptions DUST_GOLD = new DustParticleOptions(0xFFD050, 1.2f);

	private static final String[] IDLE_QUIPS = {
		"(the Gem flickers with a dark glint: >:D)",
		"(the Gem tilts its crown and grins: ^w^)",
		"(the Gem hums a low 8-bit chord: :3)",
		"(the Gem watches the shadows stretch: o_o)",
		"(the Gem spins a tiny prism spark: >:D)",
		"(the Gem chimes softly in reverse: ^w^)"
	};

	static final class PetState {
		final UUID owner;
		final UUID frameId; // non-null if this is a home Item Frame pet (p68 style!)
		final Map<String, UUID> parts = new HashMap<>();
		int attackCd, specialCd, duoCd, chatterCd = 300, faceTimer, atkAnimTimer, happyTimer;
		String face = "grin";
		boolean overdrive, shiny, walking, dancing;
		int look;
		int tick;
		float yaw;
		PetState(UUID owner, UUID frameId, float yaw) {
			this.owner = owner; this.frameId = frameId; this.yaw = yaw;
		}
	}

	static final class BossState {
		final UUID summoner;
		final ServerBossEvent bar;
		final Map<String, UUID> parts = new HashMap<>();
		Vec3 home;
		int phase = 1, tick = 0, attackCd = 42, specialCd = 115, mirageCd = 170, atkAnimTimer = 0;
		String face = "grin";
		float yaw = 0f;
		BossState(UUID summoner, ServerBossEvent bar, Vec3 home) {
			this.summoner = summoner; this.bar = bar; this.home = home;
		}
	}

	static final class Crystal {
		final UUID displayId;
		final UUID owner;
		final boolean hostile;
		int life;
		Crystal(UUID id, UUID owner, boolean hostile, int life) {
			this.displayId = id; this.owner = owner; this.hostile = hostile; this.life = life;
		}
	}

	/** Visible flying spinning 3D crystal shard projectile for Entropy Fracture & boss volleys! */
	static final class Shard {
		final UUID displayId;
		final UUID sourceId;
		final UUID ownerId;
		final boolean hostile;
		final boolean overdrive;
		final boolean shiny;
		final List<UUID> targets;
		int targetIdx = 0;
		Vec3 pos;
		float dmg;
		int life = 70;
		Shard(UUID displayId, UUID sourceId, UUID ownerId, boolean hostile, boolean over, boolean shiny, Vec3 start, List<UUID> targets, float dmg) {
			this.displayId = displayId; this.sourceId = sourceId; this.ownerId = ownerId;
			this.hostile = hostile; this.overdrive = over; this.shiny = shiny;
			this.pos = start; this.targets = targets; this.dmg = dmg;
		}
	}

	static final class SceneState {
		final UUID chaosId, gocId;
		int step = 0, nextTick = 0;
		SceneState(UUID c, UUID g) { this.chaosId = c; this.gocId = g; }
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<UUID, UUID> FRAME_PETS = new HashMap<>(); // frame UUID -> pet Wolf UUID
	private static final Map<UUID, BossState> BOSSES = new HashMap<>();
	private static final List<Crystal> CRYSTALS = new ArrayList<>();
	private static final List<Shard> SHARDS = new ArrayList<>();
	private static final Map<UUID, SceneState> SCENES = new HashMap<>();
	private static int globalTick = 0;

	// ================================================================ INIT & HOOKS
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(ChaosGem::ensureObjectives);
		ServerTickEvents.END_SERVER_TICK.register(ChaosGem::tick);

		// CRITICAL FIX #1: Cleanly dismiss & discard The Gem of Chaos when its owner dies!
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer p) {
				dismissAllFor(p);
			}
		});

		// Right-click items (Catalyst, The Gem of Chaos prism, Raid Contract)
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack st = p.getMainHandItem();
			String bm = bmId(st);
			if (bm == null) return InteractionResult.PASS;
			switch (bm) {
				case "chaos_catalyst" -> { useCatalyst(p, st); return InteractionResult.SUCCESS; }
				case "chaos_prism" -> { usePrism(p); return InteractionResult.SUCCESS; }
				case "chaos_contract" -> { useContract(p, st); return InteractionResult.SUCCESS; }
				default -> { return InteractionResult.PASS; }
			}
		});

		// Right-click blocks (place Chibi Doll / Golden Doll)
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack st = p.getMainHandItem();
			String bm = bmId(st);
			if (!"doll_chaos".equals(bm) && !"gdoll_chaos".equals(bm)) return InteractionResult.PASS;
			if (!(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			Vec3 pos = hit.getLocation().add(0, 0.02, 0);
			spawnPlacedDoll(sl, pos, p.getYRot() + 180f, "gdoll_chaos".equals(bm));
			if (!p.getAbilities().instabuild) st.shrink(1);
			sl.playSound(null, BlockPos.containing(pos), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, 1.4f);
			return InteractionResult.SUCCESS;
		});

		// Right-click entities (Follower sit/pet/gift/menu, ItemFrame p68 trick, ArmorStand statue, DisplayCase figurine, Doll cycle)
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			String bm = bmId(held);

			// 1. Clicking The Gem of Chaos follower directly
			if (target instanceof Wolf w && w.entityTags().contains(HOST_TAG)) {
				PetState ps = PETS.get(w.getUUID());
				if (ps != null && ps.frameId != null) {
					// Home frame pet: right-click toggles sit/stand, sneak+right-click pets!
					if (p.isShiftKeyDown()) petChaos(p, w, ps);
					else toggleSit(p, w);
					return InteractionResult.SUCCESS;
				}
				if (w.getOwner() != p) {
					sayChaos(p, "(the Gem narrows its eyes at you: >_<)");
					return InteractionResult.SUCCESS;
				}
				if (p.isShiftKeyDown()) {
					if ("chaos_prism".equals(bm)) openWardrobe(p);
					else petChaos(p, w, ps);
				} else if (!held.isEmpty() && tryGift(p, w, ps, held)) {
					return InteractionResult.SUCCESS;
				} else {
					toggleSit(p, w);
				}
				return InteractionResult.SUCCESS;
			}

			// 2. Unified Item Frame Trick (p68 pattern: Right-click = look / sit-stand; Sneak+Right-click = in / out!)
			if (target instanceof ItemFrame frame && "chaos_prism".equals(bmId(frame.getItem()))) {
				handleFrameClick(p, frame);
				return InteractionResult.SUCCESS;
			}

			// 3. Armor Stand Display Statue (holding chaos_prism and clicking an ArmorStand)
			if (target instanceof ArmorStand stand && "chaos_prism".equals(bm)) {
				toggleArmorStandStatue(p, stand, held);
				return InteractionResult.SUCCESS;
			}

			// 4. Display Case Figurine (holding chaos_prism and clicking a Black Market display case)
			if ("chaos_prism".equals(bm) && target.entityTags().stream().anyMatch(t -> t.startsWith("bm.dc"))) {
				placeDisplayCaseFigurine(p, target, held);
				return InteractionResult.SUCCESS;
			}

			// 5. Sneak + Right-click placed Chibi Doll -> cycle Normal / Overdrive / Shiny
			if (target instanceof Display.ItemDisplay d && d.entityTags().contains("bm.cxdoll")) {
				if (p.isShiftKeyDown() && !d.entityTags().contains("bm.cxgdoll")) {
					cycleDollForm(p, d);
					return InteractionResult.SUCCESS;
				}
			}
			return InteractionResult.PASS;
		});

		// Attacking entities: shatter Unstable Crystals OR pick up placed Dolls/Statues
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			if (target instanceof ArmorStand stand && stand.entityTags().contains("bm.cx_has_statue")) {
				clearStatue(sl, stand);
				give(p, makePrism());
				return InteractionResult.PASS;
			}
			if (target instanceof Display.ItemDisplay d && d.entityTags().contains("bm.cxdoll")) {
				boolean gold = d.entityTags().contains("bm.cxgdoll");
				d.discard();
				give(p, gold ? makeGoldenDoll() : makeDoll());
				sl.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
				return InteractionResult.SUCCESS;
			}
			if (target instanceof LivingEntity le && validFoe(le, p)) {
				detonateNear(sl, le.position(), p, 3.6);
			}
			if (target instanceof Display.ItemDisplay d && d.entityTags().contains("bm.cxcrys")) {
				detonateNear(sl, d.position(), p, 2.0);
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.PASS;
		});
	}

	// ================================================================ SCOREBOARD HELPERS
	private static void ensureObjectives(MinecraftServer s) {
		Scoreboard sb = s.getScoreboard();
		for (String name : new String[]{
			"bm.cx_own", "bm.pw64", "bm.cx_look", "bm.cx_aura_own", "bm.cx_aura",
			"bm.cx_shiny_own", "bm.cx_shiny", "bm.cx_over_force", "bm.cx_raid",
			"bm.cx_tday", "bm.cx_tcnt", "bm.cx_ch", "bm.cx_quiet"
		}) {
			if (sb.getObjective(name) == null) {
				sb.addObjective(name, ObjectiveCriteria.DUMMY, Component.literal(name), ObjectiveCriteria.RenderType.INTEGER, false, null);
			}
		}
	}

	public static int score(MinecraftServer s, ScoreHolder h, String obj) {
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) return 0;
		var i = s.getScoreboard().getPlayerScoreInfo(h, o);
		return i == null ? 0 : i.value();
	}

	public static void setScore(MinecraftServer s, ScoreHolder h, String obj, int v) {
		ensureObjectives(s);
		Objective o = s.getScoreboard().getObjective(obj);
		if (o != null) s.getScoreboard().getOrCreatePlayerScore(h, o).set(v);
	}

	public static boolean isDreadNight(MinecraftServer s) {
		Objective bm = s.getScoreboard().getObjective("bm.bm");
		if (bm == null) return false;
		var info = s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#dnight"), bm);
		return info != null && info.value() >= 1;
	}

	public static boolean ownsChaos(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return false;
		return score(s, p, "bm.cx_own") >= 1 || hasItem(p, "chaos_prism");
	}

	public static boolean onWheel(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		return s != null && score(s, p, "bm.pw64") >= 1;
	}

	public static boolean isOut(ServerPlayer p) {
		return findOwnPet(p) != null;
	}

	private static boolean hasItem(ServerPlayer p, String id) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (id.equals(bmId(p.getInventory().getItem(i)))) return true;
		}
		return false;
	}

	public static String bmId(ItemStack st) {
		if (st == null || st.isEmpty()) return null;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return null;
		String v = cd.copyTag().getStringOr("bm", "");
		return v.isEmpty() ? null : v;
	}

	private static void give(ServerPlayer p, ItemStack st) {
		if (!p.getInventory().add(st)) {
			ItemEntity drop = new ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), st);
			drop.setNoPickUpDelay();
			p.level().addFreshEntity(drop);
		}
	}

	@SuppressWarnings("unchecked")
	private static <T extends Entity> T createEntity(ServerLevel sl, String id) {
		EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
		return (T) type.create(sl, EntitySpawnReason.COMMAND);
	}

	// ================================================================ ITEM FACTORIES (Unified with GoC!)
	public static ItemStack makeCatalyst() {
		ItemStack st = new ItemStack(Items.AMETHYST_SHARD);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_catalyst");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "chaos_catalyst"));
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		st.set(DataComponents.MAX_STACK_SIZE, 1);
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ ").withStyle(s -> s.withColor(0xFFB300).withItalic(false))
			.append(Component.literal("Cracked Prism Catalyst").withStyle(s -> s.withColor(0xFF3078).withBold(true).withItalic(false)))
			.append(Component.literal(" ✦").withStyle(s -> s.withColor(0xFFB300).withItalic(false))));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("A Dread-fractured mirror of Creativity's prism.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
			Component.literal("Use during a Dread Night in the Overworld").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("where Creativity dares not enter.").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Black Market goods — no questions asked").withStyle(s -> s.withColor(0x555555).withItalic(true))
		)));
		return st;
	}

	public static ItemStack makePrism() {
		ItemStack st = new ItemStack(Items.AMETHYST_SHARD);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_prism");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "chaos_prism"));
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		st.set(DataComponents.MAX_STACK_SIZE, 1);
		// Exact unified naming & lore pattern as The Gem of Creativity!
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ ").withStyle(s -> s.withColor(0xFFB300).withItalic(false))
			.append(Component.literal("✦ ").withStyle(s -> s.withColor(COLOR).withItalic(false)))
			.append(Component.literal("The Gem of Chaos").withStyle(s -> s.withColor(COLOR).withBold(true).withItalic(false)))
			.append(Component.literal(" ✦").withStyle(s -> s.withColor(COLOR).withItalic(false)))
			.append(Component.literal(" ✦").withStyle(s -> s.withColor(0xFFB300).withItalic(false))));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("A Dread-cut obsidian gem, and all the colours").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
			Component.literal("gone dark inside it.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
			Component.literal("Use: call the Gem (again: call it over).").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Sneak + use: its menu.").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Thrives on Dread Nights — enters Dread Overdrive.").withStyle(s -> s.withColor(0xFF55FF).withItalic(false)),
			Component.literal("(it says: >:D )").withStyle(s -> s.withColor(0x555555).withItalic(false)),
			Component.literal("✦✦✦ Tier III — Trophy goods").withStyle(s -> s.withColor(0xFFB300).withItalic(false)),
			Component.literal("Black Market goods — no questions asked").withStyle(s -> s.withColor(0x555555).withItalic(true))
		)));
		return st;
	}

	public static ItemStack makeContract() {
		ItemStack st = new ItemStack(Items.PAPER);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_contract");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.parse("minecraft:paper"));
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		st.set(DataComponents.MAX_STACK_SIZE, 1);
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ ").withStyle(s -> s.withColor(COLOR).withItalic(false))
			.append(Component.literal("Raid Contract: The Gem of Chaos").withStyle(s -> s.withColor(COLOR).withBold(true).withItalic(false)))
			.append(Component.literal(" ✦").withStyle(s -> s.withColor(COLOR).withItalic(false))));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Signed in violet ink, sealed in obsidian wax.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
			Component.literal("Use once to file The Gem of Chaos on your Raid Crew.").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Black Market goods — no questions asked").withStyle(s -> s.withColor(0x555555).withItalic(true))
		)));
		return st;
	}

	public static ItemStack makeDoll() {
		ItemStack st = new ItemStack(Items.PAPER);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "doll_chaos");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "doll_chaos"));
		st.set(DataComponents.ITEM_NAME, Component.literal("Gem of Chaos Doll").withStyle(s -> s.withColor(COLOR).withBold(true).withItalic(false)));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("A chibi faceted Dread gem with a glowing >:D face.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
			Component.literal("Use on a block to place (Sneak+use to cycle forms).").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Black Market goods — no questions asked").withStyle(s -> s.withColor(0x555555).withItalic(true))
		)));
		return st;
	}

	public static ItemStack makeGoldenDoll() {
		ItemStack st = new ItemStack(Items.PAPER);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "gdoll_chaos");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "gdoll_chaos"));
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ Golden Gem of Chaos Doll ✦").withStyle(s -> s.withColor(0xFFD048).withBold(true).withItalic(false)));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Grants Speed, Night Vision & Strength nearby.").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Black Market goods — no questions asked").withStyle(s -> s.withColor(0x555555).withItalic(true))
		)));
		return st;
	}

	// ================================================================ ITEM ACTIONS (EXACT GoC PATTERN!)
	private static void useCatalyst(ServerPlayer p, ItemStack st) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel sl)) return;
		if (sl.dimension() != Level.OVERWORLD) {
			sayChaos(p, "(the Cracked Prism hums faintly — it needs the Overworld sky)");
			return;
		}
		if (!isDreadNight(s)) {
			playGlitchChime(sl, p.position(), 0.7f);
			p.sendOverlayMessage(Component.literal("The Cracked Prism trembles — shatter it during a Dread Night, when Creativity dares not enter.").withStyle(x -> x.withColor(0xFF5590)));
			return;
		}
		if (!BOSSES.isEmpty()) {
			p.sendOverlayMessage(Component.literal("A Wild Gem of Chaos is already tearing through the sky!").withStyle(x -> x.withColor(0xFF4060)));
			return;
		}
		if (!p.getAbilities().instabuild) st.shrink(1);
		spawnBoss(p);
	}

	/** Matches p231/use.mcfunction: Sneak+Use -> Menu; Use while out -> Recall (call it over); Use while away -> Call! */
	private static void usePrism(ServerPlayer p) {
		if (p.isShiftKeyDown()) {
			openWardrobe(p);
			return;
		}
		Wolf pet = findOwnPet(p);
		if (pet != null) {
			recallPet(p, pet);
		} else {
			summonPet(p);
		}
	}

	private static void useContract(ServerPlayer p, ItemStack st) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		setScore(s, p, "bm.cx_raid", 1);
		if (!p.getAbilities().instabuild) st.shrink(1);
		p.level().playSound(null, p.blockPosition(), SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.9f, 1.1f);
		p.sendSystemMessage(Component.literal("[").withStyle(x -> x.withColor(0x555555))
			.append(Component.literal("Heist").withStyle(x -> x.withColor(0xFFCF40).withBold(true)))
			.append(Component.literal("] ").withStyle(x -> x.withColor(0x555555)))
			.append(Component.literal("Raid Contract: The Gem of Chaos").withStyle(x -> x.withColor(COLOR).withBold(true)))
			.append(Component.literal(" is filed on your Raid Crew!").withStyle(x -> x.withColor(0xAAAAAA))));
	}

	// ================================================================ BOSS ENCOUNTER (3 PHASES, SCULPTED 1.5x MODEL)
	public static void spawnBoss(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(8)).add(0, 3.0, 0);
		Husk host = createEntity(sl, "minecraft:husk");
		if (host == null) return;
		host.setPos(at.x, at.y, at.z);
		host.setNoAi(true);
		host.setNoGravity(true);
		host.setSilent(true);
		host.setPersistenceRequired();
		host.setCustomName(Component.literal("The Gem of Chaos").withStyle(s -> s.withColor(0xFF2870).withBold(true)));
		host.setCustomNameVisible(false);
		host.addTag(BOSS_TAG);
		host.addTag("bm.seen");
		var mh = host.getAttribute(Attributes.MAX_HEALTH); if (mh != null) mh.setBaseValue(400.0);
		host.setHealth(400.0f);
		var ar = host.getAttribute(Attributes.ARMOR); if (ar != null) ar.setBaseValue(8.0);
		host.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		sl.addFreshEntity(host);

		ServerBossEvent bar = new ServerBossEvent(
			UUID.randomUUID(),
			Component.literal("✦ The Gem of Chaos ✦").withStyle(s -> s.withColor(0xFF3080).withBold(true)),
			BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10
		);
		bar.addPlayer(p);
		BossState bs = new BossState(p.getUUID(), bar, at);
		bs.yaw = yawToward(at, p.position());
		spawnRigParts(sl, host, bs.parts, true, 1.45f, 0, false, false, false);
		BOSSES.put(host.getUUID(), bs);

		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		sl.sendParticles(DUST_CRIM, at.x, at.y, at.z, 60, 1.8, 1.8, 1.8, 0.08);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 50, 1.6, 1.6, 1.6, 0.08);
		sl.playSound(null, BlockPos.containing(at), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.9f, 0.85f);
		playGlitchChime(sl, at, 0.65f);
		for (ServerPlayer q : sl.players()) {
			if (q.distanceToSqr(at) <= 64 * 64) {
				bar.addPlayer(q);
				q.sendSystemMessage(Component.literal("[Black Market] ").withStyle(s -> s.withColor(0x8020A0).withBold(true))
					.append(Component.literal("Creativity cannot enter a Dread Night — its fractured twin answers instead! ").withStyle(s -> s.withColor(0xD8A8D8)))
					.append(Component.literal("The Gem of Chaos awakens! >:D").withStyle(s -> s.withColor(0xFF3080).withBold(true))));
			}
		}
	}

	private static void tickBosses(MinecraftServer s) {
		if (BOSSES.isEmpty()) return;
		var it = BOSSES.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			BossState bs = entry.getValue();
			Entity e = findEntity(s, entry.getKey());
			if (!(e instanceof Husk host) || !(host.level() instanceof ServerLevel sl)) {
				bs.bar.removeAllPlayers();
				discardParts(s, bs.parts);
				it.remove();
				continue;
			}
			if (!host.isAlive() || host.isRemoved()) {
				onBossDefeated(s, sl, host, bs);
				it.remove();
				continue;
			}
			bs.tick++;
			if (bs.atkAnimTimer > 0) {
				bs.atkAnimTimer--;
				if (bs.atkAnimTimer == 0) setPartTag(sl, bs.parts, "bm.cxp_atk", false);
			}
			if (bs.tick % 20 == 0) {
				host.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				host.removeEffect(MobEffects.GLOWING);
			}
			float hpFrac = host.getHealth() / host.getMaxHealth();
			bs.bar.setProgress(Math.max(0f, Math.min(1f, hpFrac)));
			for (ServerPlayer pl : sl.players()) {
				if (pl.distanceToSqr(host) <= 56 * 56) bs.bar.addPlayer(pl);
				else bs.bar.removePlayer(pl);
			}
			int nextPhase = hpFrac <= 0.30f ? 3 : hpFrac <= 0.65f ? 2 : 1;
			if (nextPhase != bs.phase) {
				bs.phase = nextPhase;
				onBossPhaseChange(sl, host, bs);
			}
			ServerPlayer target = nearestPlayer(sl, host.position(), 40);
			if (target != null) {
				double ang = bs.tick * (bs.phase == 3 ? 0.05 : bs.phase == 2 ? 0.038 : 0.026);
				double rad = bs.phase == 3 ? 6.5 : 8.5;
				double tx = target.getX() + Math.cos(ang) * rad;
				double tz = target.getZ() + Math.sin(ang) * rad;
				double ty = target.getY() + 2.6 + Math.sin(bs.tick * 0.08) * 0.7;
				Vec3 next = host.position().lerp(new Vec3(tx, ty, tz), 0.12);
				host.setPos(next.x, next.y, next.z);
				float wantYaw = yawToward(next, target.position());
				bs.yaw = Mth.approachDegrees(bs.yaw, wantYaw, 12f);
				host.setYRot(bs.yaw); host.setYHeadRot(bs.yaw); host.setYBodyRot(bs.yaw);

				if (--bs.attackCd <= 0) {
					bs.attackCd = bs.phase == 3 ? 36 : bs.phase == 2 ? 48 : 60;
					bossShardVolley(sl, host, bs, target);
				}
				if (--bs.specialCd <= 0) {
					bs.specialCd = bs.phase == 3 ? 95 : 130;
					if (bs.phase == 1) bossRiftBlink(sl, host, target);
					else if (bs.phase == 2) bossDreadSingularity(sl, host, target);
					else bossCrossRiftBarrage(sl, host, bs, target);
				}
				if (--bs.mirageCd <= 0) {
					bs.mirageCd = bs.phase == 3 ? 120 : 180;
					spawnCrystal(sl, target.position().add(randOff(4.5), 0.7, randOff(4.5)), host.getUUID(), true, 160);
				}
			}
			if (bs.tick % 4 == 0) {
				sl.sendParticles(bs.phase == 3 ? DUST_CRIM : DUST_MAG, host.getX(), host.getY() + 1.2, host.getZ(), 4, 0.7, 0.7, 0.7, 0.02);
				if (bs.phase == 3) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, host.getX(), host.getY() + 1.2, host.getZ(), 2, 0.5, 0.5, 0.5, 0.02);
			}
		}
	}

	private static void onBossPhaseChange(ServerLevel sl, Husk host, BossState bs) {
		sl.sendParticles(ParticleTypes.EXPLOSION, host.getX(), host.getY() + 1.2, host.getZ(), 3, 1.0, 1.0, 1.0, 0.1);
		sl.sendParticles(DUST_CRIM, host.getX(), host.getY() + 1.2, host.getZ(), 55, 2.0, 1.5, 2.0, 0.1);
		playGlitchChime(sl, host.position(), bs.phase == 3 ? 1.4f : 0.9f);
		sl.playSound(null, host.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.8f, 1.3f);
		if (bs.phase == 2) {
			bs.face = "glitch";
			updateRigModels(sl, bs.parts, 0, false, false, "glitch");
			broadcastNear(sl, host.position(), 48, "The Gem of Chaos: \"(its facets fracture with violet light: X_X)\"", 0xFF48A0);
		} else if (bs.phase == 3) {
			bs.face = "overdrive";
			bs.bar.setColor(BossEvent.BossBarColor.RED);
			bs.bar.setName(Component.literal("✦ The Gem of Chaos — DREAD OVERDRIVE ✦").withStyle(s -> s.withColor(0xFF2050).withBold(true)));
			updateRigModels(sl, bs.parts, 0, true, false, "overdrive");
			setPartTag(sl, bs.parts, "bm.cxp_over", true);
			broadcastNear(sl, host.position(), 48, "The Gem of Chaos: \"(DREAD OVERDRIVE ENGAGED — shatter its crystals! ◈_◈)\"", 0xFF2858);
		}
	}

	private static void bossShardVolley(ServerLevel sl, Husk host, BossState bs, ServerPlayer target) {
		bs.atkAnimTimer = 14;
		setPartTag(sl, bs.parts, "bm.cxp_atk", true);
		int count = bs.phase == 3 ? 3 : bs.phase == 2 ? 2 : 1;
		Vec3 from = host.position().add(0, 1.35, 0);
		for (int i = 0; i < count; i++) {
			Vec3 start = from.add((i - (count - 1) / 2.0) * 0.8, 0.15, 0);
			spawnShard(sl, host.getUUID(), host.getUUID(), true, bs.phase == 3, false, start, List.of(target.getUUID()), bs.phase == 3 ? 8.0f : 6.0f);
		}
		playGlitchChime(sl, from, 1.25f);
	}

	private static void bossRiftBlink(ServerLevel sl, Husk host, ServerPlayer target) {
		Vec3 dest = target.position().add(randOff(7), 2.8, randOff(7));
		sl.sendParticles(DUST_MAG, host.getX(), host.getY() + 1.2, host.getZ(), 24, 0.7, 0.7, 0.7, 0.05);
		host.setPos(dest.x, dest.y, dest.z);
		sl.sendParticles(DUST_CYAN, dest.x, dest.y + 1.2, dest.z, 24, 0.7, 0.7, 0.7, 0.05);
		sl.playSound(null, host.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.HOSTILE, 0.8f, 1.4f);
	}

	private static void bossDreadSingularity(ServerLevel sl, Husk host, ServerPlayer target) {
		Vec3 center = target.position().add(0, 0.8, 0);
		sl.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 45, 2.2, 1.0, 2.2, 0.2);
		sl.sendParticles(DUST_CRIM, center.x, center.y, center.z, 35, 2.5, 0.8, 2.5, 0.05);
		sl.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_DEACTIVATE, SoundSource.HOSTILE, 1.0f, 0.6f);
		for (ServerPlayer pl : sl.players()) {
			if (pl.distanceToSqr(center) <= 7 * 7 && !pl.isCreative() && !pl.isSpectator()) {
				Vec3 pull = center.subtract(pl.position()).normalize().scale(0.55);
				pl.push(pull.x, 0.25, pull.z);
				pl.hurtServer(sl, sl.damageSources().indirectMagic(host, host), 7.0f);
			}
		}
	}

	private static void bossCrossRiftBarrage(ServerLevel sl, Husk host, BossState bs, ServerPlayer target) {
		Vec3 c = target.position().add(0, 1.0, 0);
		for (int i = -5; i <= 5; i++) {
			sl.sendParticles(DUST_CRIM, c.x + i * 0.7, c.y, c.z + i * 0.7, 2, 0.1, 0.2, 0.1, 0);
			sl.sendParticles(DUST_CYAN, c.x + i * 0.7, c.y, c.z - i * 0.7, 2, 0.1, 0.2, 0.1, 0);
		}
		sl.playSound(null, BlockPos.containing(c), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.HOSTILE, 0.7f, 1.4f);
		if (target.distanceToSqr(c) <= 5 * 5 && !target.isCreative() && !target.isSpectator()) {
			target.hurtServer(sl, sl.damageSources().indirectMagic(host, host), 9.0f);
		}
		spawnCrystal(sl, c.add(randOff(3.5), 0.6, randOff(3.5)), host.getUUID(), true, 140);
	}

	private static void onBossDefeated(MinecraftServer s, ServerLevel sl, Husk host, BossState bs) {
		bs.bar.removeAllPlayers();
		discardParts(s, bs.parts);
		Vec3 at = host.position().add(0, 1.2, 0);
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 70, 1.5, 1.5, 1.5, 0.15);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 60, 1.6, 1.6, 1.6, 0.1);
		sl.playSound(null, BlockPos.containing(at), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.05f);
		playGlitchChime(sl, at, 1.6f);

		Set<ServerPlayer> winners = new HashSet<>();
		ServerPlayer sum = s.getPlayerList().getPlayer(bs.summoner);
		if (sum != null) winners.add(sum);
		for (ServerPlayer pl : sl.players()) if (pl.distanceToSqr(at) <= 48 * 48) winners.add(pl);
		for (ServerPlayer pl : winners) unlockFollower(s, pl, true);
	}

	/** FIX #2: NEVER auto-gives Raid Contract! Only grants The Gem of Chaos & unlocks it at the Heist Den Recruiter! */
	public static void unlockFollower(MinecraftServer s, ServerPlayer p, boolean celebrate) {
		setScore(s, p, "bm.cx_own", 1);
		if (!hasItem(p, "chaos_prism") && score(s, p, "bm.pw64") < 1) give(p, makePrism());
		if (celebrate) {
			p.sendSystemMessage(Component.literal("[").withStyle(st -> st.withColor(0x555555))
				.append(Component.literal("Black Market").withStyle(st -> st.withColor(0xAA00AA).withBold(true)))
				.append(Component.literal("] ").withStyle(st -> st.withColor(0x555555)))
				.append(Component.literal("✦ The Gem of Chaos ✦ ").withStyle(st -> st.withColor(COLOR).withBold(true)))
				.append(Component.literal("stabilizes and joins you! Hold it in your offhand with your Rat Pack to add it to your Partner Wheel. (Its Raid Contract is now on The Recruiter's ledger in the Heist Den.)").withStyle(st -> st.withColor(0xE8D8F8))));
		}
	}

	// ================================================================ FOLLOWER #65 LIFECYCLE
	public static Wolf findOwnPet(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return null;
		for (var entry : PETS.entrySet()) {
			PetState ps = entry.getValue();
			if (ps.frameId != null || !p.getUUID().equals(ps.owner)) continue;
			Entity e = findEntity(s, entry.getKey());
			if (e instanceof Wolf w && w.isAlive()) return w;
		}
		return null;
	}

	public static void summonPet(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel sl)) return;
		Wolf existing = findOwnPet(p);
		if (existing != null) { recallPet(p, existing); return; }
		setScore(s, p, "bm.cx_own", 1);

		// 1 in 25 Shiny discovery roll if not yet owned (unified with GoC!)
		boolean shinyNow = score(s, p, "bm.cx_shiny") >= 1;
		if (score(s, p, "bm.cx_shiny_own") < 1 && ThreadLocalRandom.current().nextInt(25) == 0) {
			setScore(s, p, "bm.cx_shiny_own", 1);
			setScore(s, p, "bm.cx_shiny", 1);
			shinyNow = true;
			p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(0x50F0FF).withBold(true))
				.append(Component.literal("(its dark facets flare pure pearl-white and cyan — Shiny Paradox unlocked! >:D)").withStyle(st -> st.withColor(0xE8FFFF).withItalic(true))));
		}

		int look = Math.max(0, Math.min(LOOK_SUFS.length - 1, score(s, p, "bm.cx_look")));
		boolean over = isDreadNight(s) || score(s, p, "bm.cx_over_force") >= 1;

		Vec3 pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.0));
		float yaw = yawToward(pos, p.position());
		Wolf w = spawnHostWolf(sl, p, pos, yaw, false);
		if (w == null) return;

		int pid = score(s, p, "bm.pid");
		if (pid > 0) setScore(s, w, "bm.pid", pid);
		setScore(s, w, "bm.fmode", 1);
		setScore(s, w, "bm.cx_ch", over ? 100 : 25);

		PetState ps = new PetState(p.getUUID(), null, yaw);
		ps.look = look; ps.shiny = shinyNow; ps.overdrive = over;
		ps.face = over ? "overdrive" : shinyNow ? "shiny" : "grin";
		spawnRigParts(sl, w, ps.parts, false, 0.8f, look, over, shinyNow, false);
		PETS.put(w.getUUID(), ps);

		sl.sendParticles(over ? DUST_CRIM : shinyNow ? DUST_CYAN : DUST_MAG, pos.x, pos.y + 0.95, pos.z, 26, 0.45, 0.55, 0.45, 0.05);
		playGlitchChime(sl, pos, over ? 1.35f : 1.15f);
		sayChaos(p, over ? "(the Gem blazes crimson under the Dread sky: ◈_◈)" : "(the Gem drops out of a violet spark beside you: >:D)");
	}

	/** Matches GoC p231/recall: calls an active Gem over to your side without dismissing it! */
	public static void recallPet(ServerPlayer p, Wolf w) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		PetState ps = PETS.get(w.getUUID());
		Vec3 dest = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8));
		if (w.level() != sl) {
			// Cross-dimension recall: cleanly re-summon in player's new dimension!
			dismissPet(p, w, false);
			summonPet(p);
			return;
		}
		w.setOrderedToSit(false);
		w.setInSittingPose(false);
		w.teleportTo(dest.x, dest.y, dest.z);
		if (ps != null) {
			setPartTag(sl, ps.parts, "bm.cxp_sit", false);
			ps.face = ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "grin";
			updateFaceModel(sl, ps.parts, ps.face);
			ps.yaw = yawToward(dest, p.position());
		}
		sl.sendParticles(DUST_MAG, dest.x, dest.y + 0.95, dest.z, 20, 0.4, 0.5, 0.4, 0.04);
		playGlitchChime(sl, dest, 1.3f);
		sayChaos(p, "(the Gem drops out of a tiny violet rift beside you: >:D)");
	}

	private static Wolf spawnHostWolf(ServerLevel sl, ServerPlayer owner, Vec3 pos, float yaw, boolean frameHome) {
		Wolf w = createEntity(sl, "minecraft:wolf");
		if (w == null) return null;
		w.setPos(pos.x, pos.y, pos.z);
		w.setYRot(yaw); w.setYHeadRot(yaw); w.setYBodyRot(yaw);
		if (owner != null) w.tame(owner);
		w.setSilent(true);
		w.setPersistenceRequired();
		w.setCustomName(Component.literal("The Gem of Chaos").withStyle(st -> st.withColor(COLOR).withBold(true)));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag("bm.seen");
		w.addTag("bm.ally");
		if (frameHome) {
			w.addTag("bm.ffpet");
			w.setOrderedToSit(true);
			w.setInSittingPose(true);
		}
		var mh = w.getAttribute(Attributes.MAX_HEALTH); if (mh != null) mh.setBaseValue(60.0);
		w.setHealth(60.0f);
		var ar = w.getAttribute(Attributes.ARMOR); if (ar != null) ar.setBaseValue(10.0);
		var spd = w.getAttribute(Attributes.MOVEMENT_SPEED); if (spd != null) spd.setBaseValue(0.36);
		var step = w.getAttribute(Attributes.STEP_HEIGHT); if (step != null) step.setBaseValue(1.2);
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		sl.addFreshEntity(w);
		return w;
	}

	public static void dismissPet(ServerPlayer p, Wolf w, boolean msg) {
		if (w == null) return;
		PetState ps = PETS.remove(w.getUUID());
		if (ps != null && ps.frameId != null) FRAME_PETS.remove(ps.frameId);
		if (w.level() instanceof ServerLevel sl) {
			if (ps != null) discardParts(sl.getServer(), ps.parts);
			for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, w.getBoundingBox().inflate(8),
					x -> x.entityTags().contains("bm.cxp_part") && !x.entityTags().contains("bm.cxp_statue") && dOwnerMatches(x, w.getId()))) {
				d.discard();
			}
			sl.sendParticles(DUST_MAG, w.getX(), w.getY() + 0.95, w.getZ(), 18, 0.35, 0.4, 0.35, 0.04);
			playGlitchChime(sl, w.position(), 0.78f);
		}
		Crew.release(w);
		w.discard();
		if (msg && p != null) sayChaos(p, "(the Gem folds into a quiet violet glint and blinks home: -_-)");
	}

	private static boolean dOwnerMatches(Display.ItemDisplay d, int hostId) {
		return d.entityTags().contains("bm.cxo_" + hostId);
	}

	public static void dismissAllFor(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			PetState ps = PETS.get(u);
			if (ps == null || ps.frameId != null || !p.getUUID().equals(ps.owner)) continue;
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) dismissPet(p, w, false);
			else {
				discardParts(s, ps.parts);
				PETS.remove(u);
			}
		}
	}

	/** Called by Outlive.stopping(s) before world save so no Chaos body is ever left standing! */
	public static void stopping(MinecraftServer s) {
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			PetState ps = PETS.get(u);
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) dismissPet(null, w, false);
			else if (ps != null) { discardParts(s, ps.parts); PETS.remove(u); }
		}
		PETS.clear();
		FRAME_PETS.clear();
		for (var entry : new ArrayList<>(BOSSES.entrySet())) {
			entry.getValue().bar.removeAllPlayers();
			discardParts(s, entry.getValue().parts);
			Entity e = findEntity(s, entry.getKey());
			if (e != null) e.discard();
		}
		BOSSES.clear();
		for (Crystal c : CRYSTALS) { Entity e = findEntity(s, c.displayId); if (e != null) e.discard(); }
		CRYSTALS.clear();
		for (Shard sh : SHARDS) { Entity e = findEntity(s, sh.displayId); if (e != null) e.discard(); }
		SHARDS.clear();
	}

	private static void toggleSit(ServerPlayer p, Wolf w) {
		boolean sit = !w.isOrderedToSit();
		w.setOrderedToSit(sit);
		w.setInSittingPose(sit);
		w.getNavigation().stop();
		PetState ps = PETS.get(w.getUUID());
		if (ps != null && w.level() instanceof ServerLevel sl) {
			setPartTag(sl, ps.parts, "bm.cxp_sit", sit);
			ps.face = sit ? "sleep" : (ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "grin");
			updateFaceModel(sl, ps.parts, ps.face);
		}
		playGlitchChime(w.level(), w.position(), sit ? 0.8f : 1.25f);
		sayChaos(p, sit ? "(the Gem tucks its wings and dims: -_-)" : "(the Gem lifts and brightens: >:D)");
	}

	private static void petChaos(ServerPlayer p, Wolf w, PetState ps) {
		if (!(w.level() instanceof ServerLevel sl)) return;
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.35, w.getZ(), 5, 0.35, 0.25, 0.35, 0.02);
		playGlitchChime(sl, w.position(), 1.48f);
		if (ps != null) {
			ps.face = "happy"; ps.faceTimer = 55; ps.happyTimer = 35;
			updateFaceModel(sl, ps.parts, "happy");
			setPartTag(sl, ps.parts, "bm.cxp_happy", true);
		}
		sayChaos(p, "(the Gem purrs in bitcrushed amethyst: ^w^)");
	}

	private static boolean tryGift(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		if (!(w.level() instanceof ServerLevel sl)) return false;
		if (held.is(Items.AMETHYST_SHARD) || held.is(Items.ECHO_SHARD) || held.is(Items.DIAMOND)) {
			if (!p.getAbilities().instabuild) held.shrink(1);
			w.heal(20f);
			if (ps != null) {
				ps.face = "happy"; ps.faceTimer = 70; ps.happyTimer = 40;
				updateFaceModel(sl, ps.parts, "happy");
				setPartTag(sl, ps.parts, "bm.cxp_happy", true);
			}
			sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.3, w.getZ(), 8, 0.4, 0.3, 0.4, 0.02);
			playGlitchChime(sl, w.position(), 1.55f);
			sayChaos(p, "(it absorbs the crystal shimmer eagerly! ^w^)");
			return true;
		}
		if (held.is(Items.OBSIDIAN) || held.is(Items.CRYING_OBSIDIAN)) {
			if (!p.getAbilities().instabuild) held.shrink(1);
			w.heal(12f);
			if (ps != null) { ps.face = "grin"; ps.faceTimer = 50; updateFaceModel(sl, ps.parts, "grin"); }
			sl.sendParticles(DUST_MAG, w.getX(), w.getY() + 1.1, w.getZ(), 14, 0.35, 0.35, 0.35, 0.03);
			playGlitchChime(sl, w.position(), 1.25f);
			sayChaos(p, "(dark, jagged, just its style: >:D)");
			return true;
		}
		return false;
	}

	// ================================================================ 5-PART SCULPTED RIG & SILKY PRE-SEND SYNC
	private static void spawnRigParts(ServerLevel sl, Entity host, Map<String, UUID> out, boolean boss, float scale, int look, boolean over, boolean shiny, boolean sit) {
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
			if (d == null) continue;
			d.setPos(host.getX(), host.getY() + 0.95, host.getZ());
			d.setYRot(host.getYRot()); d.setXRot(0f);
			d.setItemTransform(ItemDisplayContext.FIXED);
			// CRITICAL FIX #3: Smooth 2-tick position & yaw interpolation (matches GoC!)
			d.setPosRotInterpolationDuration(2);
			d.addTag("bm.cxp_part");
			d.addTag("bm.cxp_" + role);
			d.addTag("bm.cxo_" + host.getId());
			if (boss) d.addTag("bm.cxp_boss");
			if (over) d.addTag("bm.cxp_over");
			if (sit) d.addTag("bm.cxp_sit");
			setDisplayItem(d, modelForRole(role, look, over, shiny, sit ? "sleep" : over ? "overdrive" : shiny ? "shiny" : "grin"));
			var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(scale, scale, scale), new org.joml.Quaternionf());
			((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
			sl.addFreshEntity(d);
			out.put(role, d.getUUID());
		}
	}

	private static String modelForRole(String role, int look, boolean over, boolean shiny, String face) {
		String suf = over ? "_overdrive" : shiny ? "_shiny" : LOOK_SUFS[Math.max(0, Math.min(LOOK_SUFS.length - 1, look))];
		return switch (role) {
			case "body"   -> "bm:cx_body" + suf;
			case "face"   -> "bm:cx_face_" + face;
			case "halo"   -> "bm:cx_halo" + suf;
			case "wing_r" -> "bm:cx_wing_r" + suf;
			case "wing_l" -> "bm:cx_wing_l" + suf;
			default -> "bm:cx_body";
		};
	}

	private static void setDisplayItem(Display.ItemDisplay d, String modelId) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(modelId));
		d.setItemStack(it);
	}

	private static void updateRigModels(ServerLevel sl, Map<String, UUID> parts, int look, boolean over, boolean shiny, String face) {
		for (String role : PART_ROLES) {
			UUID id = parts.get(role);
			if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
				setDisplayItem(d, modelForRole(role, look, over, shiny, face));
			}
		}
	}

	private static void updateFaceModel(ServerLevel sl, Map<String, UUID> parts, String face) {
		UUID id = parts.get("face");
		if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
			setDisplayItem(d, "bm:cx_face_" + face);
		}
	}

	private static void setPartTag(ServerLevel sl, Map<String, UUID> parts, String tag, boolean on) {
		for (UUID pid : parts.values()) {
			Entity pe = sl.getEntity(pid);
			if (pe != null) { if (on) pe.addTag(tag); else pe.removeTag(tag); }
		}
	}

	private static void discardParts(MinecraftServer s, Map<String, UUID> parts) {
		if (s == null || parts == null) return;
		for (UUID pid : parts.values()) {
			Entity pe = findEntity(s, pid);
			if (pe != null) pe.discard();
		}
	}

	/**
	 * Invoked by Glue.beforeSend(level) right before ChunkMap.sendEntityChanges().
	 * Uses GoC's EXACT local bone offsets (^left ^up ^fwd) + smoothed yaw + teleport_duration=2 + Bodies/ClientBodies glue!
	 */
	public static void syncParts(ServerLevel level) {
		for (var entry : PETS.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Wolf w) || !w.isAlive()) continue;
			PetState ps = entry.getValue();
			double yBase = w.isOrderedToSit() ? 0.60 : 0.95;

			float targetYaw = w.getYRot();
			LivingEntity tgt = w.getTarget();
			if (tgt != null && tgt.isAlive()) {
				targetYaw = yawToward(w.position(), tgt.position());
			} else if (ps.frameId != null) {
				ServerPlayer near = nearestPlayer(level, w.position(), 10);
				if (near != null) targetYaw = yawToward(w.position(), near.position());
			} else if (w.getOwner() != null && w.distanceTo(w.getOwner()) <= 14 && w.getDeltaMovement().horizontalDistanceSqr() < 0.002) {
				targetYaw = yawToward(w.position(), w.getOwner().position());
			}
			ps.yaw = Mth.approachDegrees(ps.yaw, targetYaw, 14f);
			placeFiveParts(level, ps.parts, w.getX(), w.getY(), w.getZ(), yBase, ps.yaw, 1.0);
		}
		for (var entry : BOSSES.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Husk host) || !host.isAlive()) continue;
			BossState bs = entry.getValue();
			placeFiveParts(level, bs.parts, host.getX(), host.getY(), host.getZ(), 1.15, bs.yaw, 1.45 / 0.8);
		}
	}

	/** Places all 5 parts at GoC's exact local bone coordinates (^left ^up ^fwd) around (hx, hy, hz). */
	private static void placeFiveParts(ServerLevel level, Map<String, UUID> parts, double hx, double hy, double hz, double yBase, float yawDeg, double wingScale) {
		double rad = Math.toRadians(yawDeg);
		// Minecraft yaw: forward = (-sin(rad), cos(rad)), left = (cos(rad), sin(rad))
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		double lx =  Math.cos(rad), lz = Math.sin(rad);

		for (var pe : parts.entrySet()) {
			if (!(level.getEntity(pe.getValue()) instanceof Display.ItemDisplay d)) continue;
			double localL = 0, localU = yBase, localF = 0;
			if ("wing_r".equals(pe.getKey())) {
				localL = -0.085 * wingScale; localU = yBase + 0.19 * wingScale; localF = -0.165 * wingScale;
			} else if ("wing_l".equals(pe.getKey())) {
				localL =  0.085 * wingScale; localU = yBase + 0.19 * wingScale; localF = -0.165 * wingScale;
			}
			d.setPos(hx + lx * localL + fx * localF, hy + localU, hz + lz * localL + fz * localF);
			d.setYRot(yawDeg); d.setXRot(0f);
		}
	}

	// ================================================================ SERVER TICK (PETS, SHARDS, CRYSTALS, ORPHAN SWEEP, FRAMES)
	private static void tick(MinecraftServer s) {
		globalTick++;
		tickBosses(s);
		tickPets(s);
		tickShards(s);
		tickCrystals(s);
		tickScenes(s);
		if (globalTick % 20 == 0) {
			tickWorldItems(s);
			sweepOrphanParts(s);
		}
	}

	/** CRITICAL FIX #1B: Every second, sweep any orphaned Chaos rig display parts left behind by crashes/deaths/unloads! */
	private static void sweepOrphanParts(MinecraftServer s) {
		Set<UUID> validParts = new HashSet<>();
		for (PetState ps : PETS.values()) validParts.addAll(ps.parts.values());
		for (BossState bs : BOSSES.values()) validParts.addAll(bs.parts.values());
		for (ServerLevel sl : s.getAllLevels()) {
			List<Display.ItemDisplay> stray = new ArrayList<>();
			for (Entity e : sl.getAllEntities()) {
				if (e instanceof Display.ItemDisplay d && !d.isRemoved()) {
					var tg = d.entityTags();
					if (tg.contains("bm.cxp_part") && !tg.contains("bm.cxp_statue") && !validParts.contains(d.getUUID())) {
						stray.add(d);
					}
				}
			}
			for (Display.ItemDisplay d : stray) d.discard();
		}
	}

	private static void tickPets(MinecraftServer s) {
		if (PETS.isEmpty()) return;
		boolean dread = isDreadNight(s);
		var it = PETS.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			PetState ps = entry.getValue();
			Entity e = findEntity(s, entry.getKey());
			if (!(e instanceof Wolf w) || !(w.level() instanceof ServerLevel sl)) {
				discardParts(s, ps.parts);
				if (ps.frameId != null) FRAME_PETS.remove(ps.frameId);
				it.remove();
				continue;
			}
			if (!w.isAlive() || w.isRemoved()) {
				discardParts(s, ps.parts);
				if (ps.frameId != null) FRAME_PETS.remove(ps.frameId);
				it.remove();
				continue;
			}
			ps.tick++;

			// Home Item Frame pet (p68 style): stays anchored cleanly at its frame!
			if (ps.frameId != null) {
				Entity fr = sl.getEntity(ps.frameId);
				if (!(fr instanceof ItemFrame frame) || !frame.isAlive() || !"chaos_prism".equals(bmId(frame.getItem())) || frame.entityTags().contains("bm.cxfr_in")) {
					discardParts(s, ps.parts);
					FRAME_PETS.remove(ps.frameId);
					w.discard();
					it.remove();
					continue;
				}
				if (ps.tick % 20 == 0) {
					w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
					w.removeEffect(MobEffects.GLOWING);
				}
				if (ps.happyTimer > 0 && --ps.happyTimer == 0) setPartTag(sl, ps.parts, "bm.cxp_happy", false);
				if (ps.faceTimer > 0 && --ps.faceTimer == 0) {
					ps.face = w.isOrderedToSit() ? "sleep" : "grin";
					updateFaceModel(sl, ps.parts, ps.face);
				}
				continue;
			}

			// Active follower pet: check owner is online & alive (FIX #1: no leftover model on owner death!)
			ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);
			if (owner == null || !owner.isAlive() || owner.isRemoved()) {
				discardParts(s, ps.parts);
				Crew.release(w);
				w.discard();
				it.remove();
				continue;
			}

			// Smooth walk state detection for wing-sweep animation
			boolean moving = !w.isOrderedToSit() && w.getDeltaMovement().horizontalDistanceSqr() > 0.0025;
			if (moving != ps.walking) {
				ps.walking = moving;
				setPartTag(sl, ps.parts, "bm.cxp_walk", moving);
			}
			if (ps.atkAnimTimer > 0 && --ps.atkAnimTimer == 0) setPartTag(sl, ps.parts, "bm.cxp_atk", false);
			if (ps.happyTimer > 0 && --ps.happyTimer == 0) setPartTag(sl, ps.parts, "bm.cxp_happy", false);

			if (ps.tick % 20 == 0) {
				w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				w.removeEffect(MobEffects.GLOWING);

				// Auto Overdrive sync (Dread Night or Settings toggle)
				boolean wantOver = dread || score(s, owner, "bm.cx_over_force") >= 1;
				if (wantOver != ps.overdrive) {
					ps.overdrive = wantOver;
					updateRigModels(sl, ps.parts, ps.look, ps.overdrive, ps.shiny, w.isOrderedToSit() ? "sleep" : ps.overdrive ? "overdrive" : (ps.shiny ? "shiny" : "grin"));
					setPartTag(sl, ps.parts, "bm.cxp_over", wantOver);
					if (wantOver) sayChaos(owner, "(the Gem flares blazing crimson — Dread Overdrive! ◈_◈)");
				}

				// Dread Night passive aura: shields owner from Darkness/Weakness & empowers!
				if (dread && owner.level() == sl && owner.distanceToSqr(w) <= 24 * 24) {
					owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
					owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 0, true, false, false));
					owner.removeEffect(MobEffects.DARKNESS);
					owner.removeEffect(MobEffects.WEAKNESS);
				}

				// Jukebox dance check!
				boolean juke = !w.isOrderedToSit() && hasPlayingJukeboxNear(sl, w.blockPosition(), 10);
				if (juke != ps.dancing) {
					ps.dancing = juke;
					setPartTag(sl, ps.parts, "bm.cxp_dance", juke);
					if (juke) {
						ps.face = "happy"; updateFaceModel(sl, ps.parts, "happy");
					} else if (ps.faceTimer <= 0) {
						ps.face = ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "grin";
						updateFaceModel(sl, ps.parts, ps.face);
					}
				}
				if (ps.dancing) {
					sl.sendParticles(ParticleTypes.NOTE, w.getX(), w.getY() + 1.5, w.getZ(), 1, 0.3, 0.2, 0.3, 0.5);
				}

				// Rare Singularity Aura particles (if owned & toggled on)
				if (score(s, owner, "bm.cx_aura_own") >= 1 && score(s, owner, "bm.cx_aura") >= 1) {
					for (int k = 0; k < 6; k++) {
						double a = (globalTick * 0.2) + k * Math.PI / 3.0;
						sl.sendParticles(k % 2 == 0 ? DUST_MAG : DUST_CRIM, w.getX() + Math.cos(a) * 0.85, w.getY() + 0.95, w.getZ() + Math.sin(a) * 0.85, 1, 0, 0, 0, 0);
					}
					sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.1, w.getZ(), 2, 0.35, 0.35, 0.35, 0.02);
				}

				int ch = score(s, w, "bm.cx_ch");
				if (ch < 100) setScore(s, w, "bm.cx_ch", Math.min(100, ch + (ps.overdrive ? 8 : 4)));
			}

			// Combat: Launch visible flying spinning Entropy Fracture crystal shard!
			if (ps.attackCd > 0) ps.attackCd--;
			if (ps.specialCd > 0) ps.specialCd--;
			LivingEntity foe = w.getTarget();
			if (foe != null && foe.isAlive() && !w.isOrderedToSit() && foe.distanceToSqr(w) <= 18 * 18 && ps.attackCd <= 0) {
				ps.attackCd = ps.overdrive ? 26 : 36;
				fireEntropyFracture(sl, w, ps, owner, foe);
			}

			// Duo Synergies (every 3s check)
			if (ps.duoCd > 0) ps.duoCd--;
			if (ps.tick % 60 == 0 && !w.isOrderedToSit() && ps.duoCd <= 0 && owner.level() == sl) {
				checkDuos(s, sl, w, ps, owner);
			}

			// Charming GoC-style idle quips & spontaneous emoticon personality!
			if (ps.chatterCd > 0) ps.chatterCd--;
			if (ps.chatterCd <= 0 && !w.isOrderedToSit() && foe == null && owner.level() == sl && owner.distanceToSqr(w) <= 16 * 16) {
				ps.chatterCd = 550 + ThreadLocalRandom.current().nextInt(500);
				if (score(s, owner, "bm.cx_quiet") < 1 && !owner.entityTags().contains("bm.hush")) {
					String line = IDLE_QUIPS[ThreadLocalRandom.current().nextInt(IDLE_QUIPS.length)];
					sayChaos(owner, line);
					playGlitchChime(sl, w.position(), 1.25f + ThreadLocalRandom.current().nextFloat() * 0.25f);
					String emo = line.contains("^w^") ? "happy" : line.contains("o_o") ? "err" : "grin";
					ps.face = emo; ps.faceTimer = 60;
					updateFaceModel(sl, ps.parts, emo);
				}
			}

			// Sitting idle blink cycle
			if (w.isOrderedToSit() && ps.tick % 120 == 0) {
				String nextF = ps.face.equals("sleep") ? "grin" : "sleep";
				ps.face = nextF;
				updateFaceModel(sl, ps.parts, nextF);
			}

			// Reset temporary expression face
			if (ps.faceTimer > 0 && --ps.faceTimer == 0 && !w.isOrderedToSit() && !ps.dancing) {
				ps.face = ps.overdrive ? "overdrive" : (ps.shiny ? "shiny" : "grin");
				updateFaceModel(sl, ps.parts, ps.face);
			}

			// Subtle jewel ambient sparkles
			if (ps.tick % 10 == 0) {
				sl.sendParticles(ps.overdrive ? DUST_CRIM : ps.shiny ? DUST_CYAN : DUST_MAG,
					w.getX(), w.getY() + (w.isOrderedToSit() ? 0.6 : 1.0), w.getZ(), 1, 0.32, 0.32, 0.32, 0.01);
			}
		}
	}

	private static boolean hasPlayingJukeboxNear(ServerLevel sl, BlockPos center, int r) {
		for (int dx = -r; dx <= r; dx++) {
			for (int dy = -3; dy <= 3; dy++) {
				for (int dz = -r; dz <= r; dz++) {
					BlockPos p = center.offset(dx, dy, dz);
					if (sl.getBlockEntity(p) instanceof JukeboxBlockEntity jb && jb.getSongPlayer().isPlaying()) return true;
				}
			}
		}
		return false;
	}

	// ================================================================ VISIBLE FLYING CRYSTAL SHARD ATTACKS!
	private static void fireEntropyFracture(ServerLevel sl, Wolf w, PetState ps, ServerPlayer owner, LivingEntity primary) {
		Vec3 from = w.position().add(0, 1.05, 0);
		List<UUID> chain = new ArrayList<>();
		chain.add(primary.getUUID());
		LivingEntity prev = primary;
		for (int hop = 0; hop < 2; hop++) {
			LivingEntity next = null; double best = 36.0;
			for (LivingEntity cand : sl.getEntitiesOfClass(LivingEntity.class, prev.getBoundingBox().inflate(6), x -> validFoe(x, owner) && !chain.contains(x.getUUID()))) {
				double d2 = cand.distanceToSqr(prev);
				if (d2 < best) { best = d2; next = cand; }
			}
			if (next == null) break;
			chain.add(next.getUUID());
			prev = next;
		}
		float dmg = ps.overdrive ? 10.0f : 7.5f;
		spawnShard(sl, w.getUUID(), owner.getUUID(), false, ps.overdrive, ps.shiny, from, chain, dmg);
		playGlitchChime(sl, from, ps.overdrive ? 1.45f : 1.25f);
		ps.face = "angry"; ps.faceTimer = 28; ps.atkAnimTimer = 14;
		updateFaceModel(sl, ps.parts, "angry");
		setPartTag(sl, ps.parts, "bm.cxp_atk", true);
		if (ps.specialCd <= 0) {
			ps.specialCd = 100;
			spawnCrystal(sl, primary.position().add(randOff(1.3), 0.7, randOff(1.3)), owner.getUUID(), false, 160);
		}
	}

	private static void spawnShard(ServerLevel sl, UUID sourceId, UUID ownerId, boolean hostile, boolean over, boolean shiny, Vec3 start, List<UUID> targets, float dmg) {
		Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
		if (d == null) return;
		d.setPos(start.x, start.y, start.z);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.addTag("bm.cxshard");
		setDisplayItem(d, over ? "bm:cx_shard_overdrive" : shiny ? "bm:cx_shard_shiny" : "bm:cx_shard");
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.7f, 0.7f, 0.7f), new org.joml.Quaternionf());
		((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
		sl.addFreshEntity(d);
		SHARDS.add(new Shard(d.getUUID(), sourceId, ownerId, hostile, over, shiny, start, targets, dmg));
	}

	private static void tickShards(MinecraftServer s) {
		if (SHARDS.isEmpty()) return;
		var it = SHARDS.iterator();
		while (it.hasNext()) {
			Shard sh = it.next();
			Entity de = findEntity(s, sh.displayId);
			if (!(de instanceof Display.ItemDisplay d) || !(d.level() instanceof ServerLevel sl) || --sh.life <= 0) {
				if (de != null) de.discard();
				it.remove();
				continue;
			}
			// Advance to next alive target in ricochet chain
			LivingEntity tgt = null;
			while (sh.targetIdx < sh.targets.size()) {
				Entity te = sl.getEntity(sh.targets.get(sh.targetIdx));
				if (te instanceof LivingEntity le && le.isAlive()) { tgt = le; break; }
				sh.targetIdx++;
			}
			if (tgt == null) {
				d.discard();
				it.remove();
				continue;
			}
			Vec3 goal = tgt.position().add(0, tgt.getBbHeight() * 0.55, 0);
			Vec3 delta = goal.subtract(sh.pos);
			double dist = delta.length();
			double speed = sh.overdrive ? 1.35 : 1.05;
			DustParticleOptions trail = sh.overdrive ? DUST_CRIM : sh.shiny ? DUST_CYAN : DUST_MAG;

			if (dist <= speed + 0.45) {
				// Impact!
				sh.pos = goal;
				d.setPos(goal.x, goal.y, goal.z);
				Entity atk = sl.getEntity(sh.ownerId);
				if (sh.hostile && tgt instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator()) {
					sp.hurtServer(sl, sl.damageSources().indirectMagic(atk, atk), sh.dmg);
					applyChaosDebuff(sp);
				} else if (!sh.hostile) {
					tgt.hurtServer(sl, sl.damageSources().indirectMagic(atk, atk), sh.dmg);
					applyChaosDebuff(tgt);
				}
				sl.sendParticles(trail, goal.x, goal.y, goal.z, 12, 0.25, 0.25, 0.25, 0.04);
				sl.sendParticles(ParticleTypes.CRIT, goal.x, goal.y, goal.z, 6, 0.2, 0.2, 0.2, 0.06);
				sl.playSound(null, BlockPos.containing(goal), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7f, 1.4f + sh.targetIdx * 0.18f);
				sh.dmg *= 0.82f;
				sh.targetIdx++;
				if (sh.targetIdx >= sh.targets.size()) {
					d.discard();
					it.remove();
				}
			} else {
				Vec3 step = delta.normalize().scale(speed);
				sh.pos = sh.pos.add(step);
				d.setPos(sh.pos.x, sh.pos.y, sh.pos.z);
				d.setYRot(yawToward(sh.pos, goal));
				sl.sendParticles(trail, sh.pos.x, sh.pos.y, sh.pos.z, 2, 0.06, 0.06, 0.06, 0);
			}
		}
	}

	private static void applyChaosDebuff(LivingEntity le) {
		switch (ThreadLocalRandom.current().nextInt(5)) {
			case 0 -> le.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1));
			case 1 -> le.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 22, 1));
			case 2 -> le.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1));
			case 3 -> le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 80, 1));
			default -> le.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
		}
	}

	// ================================================================ UNSTABLE CRYSTALS
	private static void spawnCrystal(ServerLevel sl, Vec3 pos, UUID owner, boolean hostile, int life) {
		Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
		if (d == null) return;
		d.setPos(pos.x, pos.y, pos.z);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.addTag("bm.cxcrys");
		setDisplayItem(d, "bm:cx_crystal");
		sl.addFreshEntity(d);
		CRYSTALS.add(new Crystal(d.getUUID(), owner, hostile, life));
		sl.sendParticles(DUST_CRIM, pos.x, pos.y, pos.z, 10, 0.25, 0.35, 0.25, 0.02);
	}

	private static void tickCrystals(MinecraftServer s) {
		if (CRYSTALS.isEmpty()) return;
		var it = CRYSTALS.iterator();
		while (it.hasNext()) {
			Crystal c = it.next();
			Entity e = findEntity(s, c.displayId);
			if (!(e instanceof Display.ItemDisplay d) || !d.isAlive() || --c.life <= 0) {
				if (e != null) e.discard();
				it.remove();
				continue;
			}
			if (c.life % 10 == 0 && d.level() instanceof ServerLevel sl) {
				sl.sendParticles(c.hostile ? DUST_CRIM : DUST_MAG, d.getX(), d.getY(), d.getZ(), 2, 0.15, 0.25, 0.15, 0);
			}
		}
	}

	private static void detonateNear(ServerLevel sl, Vec3 pos, ServerPlayer p, double radius) {
		var it = CRYSTALS.iterator();
		while (it.hasNext()) {
			Crystal c = it.next();
			Entity e = sl.getEntity(c.displayId);
			if (!(e instanceof Display.ItemDisplay d) || d.position().distanceToSqr(pos) > radius * radius) continue;
			Vec3 at = d.position();
			d.discard();
			it.remove();
			sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
			sl.sendParticles(DUST_CRIM, at.x, at.y, at.z, 28, 1.3, 0.9, 1.3, 0.07);
			sl.sendParticles(DUST_CYAN, at.x, at.y, at.z, 18, 1.1, 0.7, 1.1, 0.05);
			sl.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.55f);
			if (c.hostile) {
				for (UUID bu : BOSSES.keySet()) {
					if (sl.getEntity(bu) instanceof Husk boss && boss.isAlive() && boss.distanceToSqr(at) <= 24 * 24) {
						drawBeam(sl, at, boss.position().add(0, 1.2, 0), DUST_CYAN, 16);
						boss.hurtServer(sl, sl.damageSources().indirectMagic(p, p), 25.0f);
						p.sendOverlayMessage(Component.literal("✦ Crystal Shatter — 25 stagger damage to Chaos! ✦").withStyle(s -> s.withColor(0x60F0FF).withBold(true)));
					}
				}
			} else {
				for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 7, 5, 7), x -> validFoe(x, p))) {
					foe.hurtServer(sl, sl.damageSources().indirectMagic(p, p), 14.0f);
				}
			}
		}
	}

	// ================================================================ DUOS (BENDER, CAPSHUN, HENRY, NIA + GOC ULTIMATE!)
	private static void checkDuos(MinecraftServer s, ServerLevel sl, Wolf w, PetState ps, ServerPlayer owner) {
		List<TamableAnimal> allies = sl.getEntitiesOfClass(TamableAnimal.class, w.getBoundingBox().inflate(12),
			e -> e != w && e.isAlive() && e.getOwner() == owner && Followers.isPackFollower(e));
		if (allies.isEmpty()) return;

		TamableAnimal goc = null, bender = null, capshun = null, henry = null, nia = null;
		for (TamableAnimal a : allies) {
			var tg = a.entityTags();
			if (tg.contains("bm.cgpet")) goc = a;
			else if (tg.contains("bm.bvpet")) bender = a;
			else if (tg.contains("bm.mzpet")) capshun = a;
			else if (tg.contains("bm.hypet")) henry = a;
			else if (tg.contains("bm.nipet")) nia = a;
		}
		if (goc != null) {
			List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, w.getBoundingBox().inflate(14), x -> validFoe(x, owner));
			if (foes.size() >= 2 && score(s, w, "bm.cx_ch") >= 60) {
				triggerPrismaticSingularity(s, sl, w, goc, owner, foes);
				ps.duoCd = 600;
				return;
			}
			if (foes.isEmpty() && ThreadLocalRandom.current().nextInt(12) == 0 && !SCENES.containsKey(owner.getUUID())) {
				startCreationCollapseScene(owner, w, goc);
				ps.duoCd = 1800;
				return;
			}
		}
		if (ThreadLocalRandom.current().nextInt(16) != 0) return;
		if (bender != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0, true, false, true));
			sl.sendParticles(DUST_GOLD, bender.getX(), bender.getY() + 0.9, bender.getZ(), 12, 0.4, 0.4, 0.4, 0.02);
			sayDuo(owner, "Good Boy, Bad Omen", "Bender chases one of Chaos's orbiting halo crystals — both zoom off sparking with Speed II & Strength!");
		} else if (capshun != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 300, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 1, true, false, true));
			sayDuo(owner, "Unreliable Narrator", "Mr. Capshun: \"And then our hero— >:D —hey, give my pencil back!\"");
		} else if (henry != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, true));
			sayDuo(owner, "Nine Lives, Zero Rules", "Henry bats at Chaos's orbiting diamond halo like a laser pointer, scattering violet sparks!");
		} else if (nia != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1, true, false, true));
			ps.face = "happy"; ps.faceTimer = 80; updateFaceModel(sl, ps.parts, "happy");
			sayDuo(owner, "Static & Purr", "Nia curls up beside Chaos; the Gem softens to ^w^ and radiates a warm ward.");
		}
	}

	private static void triggerPrismaticSingularity(MinecraftServer s, ServerLevel sl, Wolf chaos, TamableAnimal goc, ServerPlayer owner, List<LivingEntity> foes) {
		setScore(s, chaos, "bm.cx_ch", 0);
		Vec3 center = foes.get(0).position().add(0, 1.0, 0);
		for (LivingEntity f : foes) {
			if (f.position().distanceToSqr(center) <= 9 * 9) {
				Vec3 pull = center.subtract(f.position()).scale(0.65);
				f.setPos(f.getX() + pull.x, f.getY() + 0.35, f.getZ() + pull.z);
			}
		}
		int[] cols = { 0xFF3060, 0xFFB020, 0x50F080, 0x40D8FF, 0xD848FF };
		for (int i = 0; i < 5; i++) {
			Vec3 src = (i % 2 == 0 ? goc : chaos).position().add(0, 1.2, 0);
			drawBeam(sl, src, center.add(randOff(0.7), randOff(0.5), randOff(0.7)), new DustParticleOptions(cols[i], 1.5f), 14);
		}
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 1, 0, 0, 0, 0);
		sl.sendParticles(ParticleTypes.END_ROD, center.x, center.y, center.z, 40, 1.6, 1.2, 1.6, 0.12);
		sl.playSound(null, BlockPos.containing(center), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.0f, 1.5f);
		playGlitchChime(sl, center, 1.4f);
		for (LivingEntity f : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 9, 6, 9), x -> validFoe(x, owner))) {
			f.hurtServer(sl, sl.damageSources().indirectMagic(owner, owner), 28.0f);
			f.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
		}
		owner.sendOverlayMessage(Component.literal("✦ DUO ULTIMATE: PRISMATIC SINGULARITY! ✦").withStyle(st -> st.withColor(0xFF70E0).withBold(true)));
	}

	public static String startCreationCollapseScene(ServerPlayer owner, Wolf chaos, TamableAnimal goc) {
		if (chaos == null) chaos = findOwnPet(owner);
		if (chaos == null) return "Summon The Gem of Chaos first.";
		if (goc == null && owner.level() instanceof ServerLevel sl) {
			var list = sl.getEntitiesOfClass(TamableAnimal.class, owner.getBoundingBox().inflate(24), e -> e.isAlive() && e.getOwner() == owner && e.entityTags().contains("bm.cgpet"));
			if (!list.isEmpty()) goc = list.get(0);
		}
		if (goc == null) return "Summon The Gem of Creativity beside The Gem of Chaos to play Creation & Collapse.";
		SCENES.put(owner.getUUID(), new SceneState(chaos.getUUID(), goc.getUUID()));
		return "Playing Creation & Collapse scene!";
	}

	private static void tickScenes(MinecraftServer s) {
		if (SCENES.isEmpty()) return;
		var it = SCENES.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			ServerPlayer p = s.getPlayerList().getPlayer(entry.getKey());
			SceneState sc = entry.getValue();
			if (p == null || !(p.level() instanceof ServerLevel sl)) { it.remove(); continue; }
			if (globalTick < sc.nextTick) continue;
			Entity ce = sl.getEntity(sc.chaosId), ge = sl.getEntity(sc.gocId);
			if (!(ce instanceof Wolf chaos) || !chaos.isAlive() || ge == null || !ge.isAlive()) { it.remove(); continue; }
			PetState ps = PETS.get(chaos.getUUID());
			switch (sc.step++) {
				case 0 -> {
					sl.playSound(null, ge.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.9f, 1.8f);
					sl.sendParticles(ParticleTypes.HAPPY_VILLAGER, ge.getX(), ge.getY() + 1.3, ge.getZ(), 8, 0.4, 0.4, 0.4, 0);
					p.sendSystemMessage(Component.literal("The Gem of Creativity: ").withStyle(st -> st.withColor(0x5AE0A0).withBold(true))
						.append(Component.literal("(sketches a bright little smiling rainbow star in mid-air: :D)").withStyle(st -> st.withColor(0xD8FFE8).withItalic(true))));
					sc.nextTick = globalTick + 45;
				}
				case 1 -> {
					playGlitchChime(sl, chaos.position(), 1.35f);
					drawBeam(sl, chaos.position().add(0, 1.1, 0), ge.position().add(0, 1.2, 0), DUST_CRIM, 10);
					if (ps != null) { ps.face = "grin"; ps.faceTimer = 60; updateFaceModel(sl, ps.parts, "grin"); }
					p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(COLOR).withBold(true))
						.append(Component.literal("(immediately gives the star obsidian spikes and flips it upside-down: >:D)").withStyle(st -> st.withColor(0xF8D0FF).withItalic(true))));
					sc.nextTick = globalTick + 50;
				}
				case 2 -> {
					sl.playSound(null, ge.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.9f, 1.2f);
					p.sendSystemMessage(Component.literal("The Gem of Creativity: ").withStyle(st -> st.withColor(0x5AE0A0).withBold(true))
						.append(Component.literal("(gasps in offended 8-bit: o_o ...then quietly adds tiny sunglasses to the spikes.)").withStyle(st -> st.withColor(0xD8FFE8).withItalic(true))));
					sc.nextTick = globalTick + 45;
				}
				default -> {
					playGlitchChime(sl, chaos.position(), 1.55f);
					sl.sendParticles(ParticleTypes.FIREWORK, (chaos.getX() + ge.getX()) / 2, chaos.getY() + 1.4, (chaos.getZ() + ge.getZ()) / 2, 16, 0.5, 0.5, 0.5, 0.08);
					if (ps != null) { ps.face = "happy"; ps.faceTimer = 50; updateFaceModel(sl, ps.parts, "happy"); }
					p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(COLOR).withBold(true))
						.append(Component.literal("(...okay, the sunglasses stay: ^w^)").withStyle(st -> st.withColor(0xF8D0FF).withItalic(true))));
					setScore(s, chaos, "bm.cx_ch", Math.min(100, score(s, chaos, "bm.cx_ch") + 20));
					it.remove();
				}
			}
		}
	}

	// ================================================================ CHAOS TRANSMUTATION
	public static void transmute(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel sl)) return;
		int day = (int) (sl.getGameTime() / 24000L);
		if (score(s, p, "bm.cx_tday") != day) {
			setScore(s, p, "bm.cx_tday", day);
			setScore(s, p, "bm.cx_tcnt", 0);
		}
		int used = score(s, p, "bm.cx_tcnt");
		if (used >= 3) {
			sayChaos(p, "(its facets dim — Chaos Transmutation is spent for today, 3/3)");
			return;
		}
		ItemStack input = p.getOffhandItem();
		if (input.isEmpty() || bmId(input) != null) input = p.getMainHandItem();
		if (input.isEmpty() || bmId(input) != null) {
			sayChaos(p, "(hold any regular item in your offhand or hand to transmute — " + (3 - used) + "/3 left)");
			return;
		}
		input.shrink(1);
		setScore(s, p, "bm.cx_tcnt", used + 1);
		int roll = ThreadLocalRandom.current().nextInt(100);
		ItemStack out; String label;
		if (roll < 8) { out = new ItemStack(Items.NETHERITE_SCRAP, 1); label = "Netherite Scrap"; }
		else if (roll < 20) { out = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1); label = "Enchanted Golden Apple"; }
		else if (roll < 42) { out = new ItemStack(Items.DIAMOND, 2 + ThreadLocalRandom.current().nextInt(3)); label = out.getCount() + "x Diamond"; }
		else if (roll < 64) { out = new ItemStack(Items.EXPERIENCE_BOTTLE, 8 + ThreadLocalRandom.current().nextInt(8)); label = out.getCount() + "x Bottle o' Enchanting"; }
		else if (roll < 84) { out = new ItemStack(Items.AMETHYST_SHARD, 6 + ThreadLocalRandom.current().nextInt(6)); label = out.getCount() + "x Amethyst Shard"; }
		else { out = new ItemStack(Items.EMERALD, 6 + ThreadLocalRandom.current().nextInt(6)); label = out.getCount() + "x Emerald"; }
		give(p, out);
		sl.sendParticles(DUST_MAG, p.getX(), p.getY() + 1.2, p.getZ(), 24, 0.5, 0.5, 0.5, 0.08);
		sl.sendParticles(DUST_GOLD, p.getX(), p.getY() + 1.2, p.getZ(), 14, 0.4, 0.4, 0.4, 0.05);
		playGlitchChime(sl, p.position(), 1.5f);
		sayChaos(p, "(it fractures your offering into " + label + "! >:D · " + (2 - used) + "/3 left)");
	}

	// ================================================================ UNIFIED ITEM FRAME TRICK (p68 PATTERN!), ARMOR STAND STATUE, DISPLAY CASE, DOLLS
	private static void handleFrameClick(ServerPlayer p, ItemFrame frame) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		UUID petId = FRAME_PETS.get(frame.getUUID());
		if (p.isShiftKeyDown()) {
			// Sneak + Right-click frame: in / out!
			if (frame.entityTags().contains("bm.cxfr_in")) {
				frame.removeTag("bm.cxfr_in");
				spawnFramePet(sl, frame, p);
			} else {
				frame.addTag("bm.cxfr_in");
				if (petId != null && sl.getEntity(petId) instanceof Wolf w) dismissPet(null, w, false);
				FRAME_PETS.remove(frame.getUUID());
				p.sendOverlayMessage(Component.literal("The Gem of Chaos slips back into its frame.").withStyle(x -> x.withColor(COLOR)));
			}
			playGlitchChime(sl, frame.position(), 1.15f);
		} else {
			// Right-click frame: open wardrobe to try on looks or toggle sit/stand!
			if (petId != null && sl.getEntity(petId) instanceof Wolf w) {
				toggleSit(p, w);
			} else {
				openWardrobe(p);
			}
		}
	}

	private static void spawnFramePet(ServerLevel sl, ItemFrame frame, ServerPlayer near) {
		if (FRAME_PETS.containsKey(frame.getUUID())) return;
		var dir = frame.getDirection();
		Vec3 at = frame.position().add(dir.getStepX() * 0.85, -0.35, dir.getStepZ() * 0.85);
		float yaw = dir.toYRot();
		Wolf w = spawnHostWolf(sl, null, at, yaw, true);
		if (w == null) return;
		MinecraftServer s = sl.getServer();
		int look = near != null ? Math.max(0, Math.min(LOOK_SUFS.length - 1, score(s, near, "bm.cx_look"))) : 0;
		boolean shiny = near != null && score(s, near, "bm.cx_shiny") >= 1;
		boolean over = isDreadNight(s);
		PetState ps = new PetState(near != null ? near.getUUID() : new UUID(0, 0), frame.getUUID(), yaw);
		ps.look = look; ps.shiny = shiny; ps.overdrive = over; ps.face = "grin";
		spawnRigParts(sl, w, ps.parts, false, 0.8f, look, over, shiny, false);
		PETS.put(w.getUUID(), ps);
		FRAME_PETS.put(frame.getUUID(), w.getUUID());
		sl.sendParticles(DUST_MAG, at.x, at.y + 0.9, at.z, 18, 0.35, 0.4, 0.35, 0.04);
		playGlitchChime(sl, at, 1.25f);
		for (ServerPlayer q : sl.players()) {
			if (q.distanceToSqr(at) <= 10 * 10) {
				q.sendOverlayMessage(Component.literal("The Gem of Chaos climbs out of the frame and makes itself at home. ").withStyle(st -> st.withColor(COLOR))
					.append(Component.literal("(Right-click the frame: sit / stand. Sneak + right-click: in / out.)").withStyle(st -> st.withColor(0xAAAAAA))));
			}
		}
	}

	private static void toggleArmorStandStatue(ServerPlayer p, ArmorStand stand, ItemStack held) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		if (stand.entityTags().contains("bm.cx_has_statue")) {
			clearStatue(sl, stand);
			sayChaos(p, "(removed The Gem of Chaos display statue)");
			return;
		}
		stand.addTag("bm.cx_has_statue");
		stand.setInvisible(true);
		MinecraftServer s = sl.getServer();
		int look = Math.max(0, Math.min(LOOK_SUFS.length - 1, score(s, p, "bm.cx_look")));
		boolean over = score(s, p, "bm.cx_over_force") >= 1;
		boolean shiny = score(s, p, "bm.cx_shiny") >= 1;
		Map<String, UUID> sp = new HashMap<>();
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
			if (d == null) continue;
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.addTag("bm.cxp_part");
			d.addTag("bm.cxp_" + role);
			d.addTag("bm.cxp_statue");
			d.addTag("bm.cxst_" + stand.getUUID());
			setDisplayItem(d, modelForRole(role, look, over, shiny, over ? "overdrive" : shiny ? "shiny" : "grin"));
			var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.8f, 0.8f, 0.8f), new org.joml.Quaternionf());
			((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
			sl.addFreshEntity(d);
			sp.put(role, d.getUUID());
		}
		placeFiveParts(sl, sp, stand.getX(), stand.getY(), stand.getZ(), 0.95, stand.getYRot(), 1.0);
		if (!p.getAbilities().instabuild) held.shrink(1);
		sl.sendParticles(DUST_MAG, stand.getX(), stand.getY() + 1.0, stand.getZ(), 18, 0.4, 0.4, 0.4, 0.03);
		playGlitchChime(sl, stand.position(), 1.15f);
		sayChaos(p, "(placed static Gem of Chaos display on the Armor Stand — punch stand to reclaim)");
	}

	private static void clearStatue(ServerLevel sl, ArmorStand stand) {
		stand.removeTag("bm.cx_has_statue");
		stand.setInvisible(false);
		String key = "bm.cxst_" + stand.getUUID();
		for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, stand.getBoundingBox().inflate(4), e -> e.entityTags().contains(key))) {
			d.discard();
		}
	}

	private static void placeDisplayCaseFigurine(ServerPlayer p, Entity caseEntity, ItemStack held) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		Vec3 at = caseEntity.position().add(0, 0.45, 0);
		Display.ItemDisplay fig = createEntity(sl, "minecraft:item_display");
		if (fig == null) return;
		fig.setPos(at.x, at.y, at.z);
		fig.setItemTransform(ItemDisplayContext.FIXED);
		fig.addTag("bm.dcmspin");
		fig.addTag("bm.cxfig");
		setDisplayItem(fig, "bm:cx_figurine");
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.42f, 0.42f, 0.42f), new org.joml.Quaternionf());
		((net.blackmarket.companion.mixin.DisplayAccess) fig).bm$setTransformation(tr);
		sl.addFreshEntity(fig);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.02);
		playGlitchChime(sl, at, 1.4f);
		sayChaos(p, "(placed The Gem of Chaos figurine in the Display Case)");
	}

	private static void spawnPlacedDoll(ServerLevel sl, Vec3 pos, float yaw, boolean gold) {
		Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
		if (d == null) return;
		d.setPos(pos.x, pos.y + 0.34, pos.z);
		d.setYRot(yaw); d.setXRot(0f);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.addTag("bm.cxdoll");
		if (gold) d.addTag("bm.cxgdoll");
		setDisplayItem(d, gold ? "bm:gdoll_chaos" : "bm:doll_chaos");
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.58f, 0.58f, 0.58f), new org.joml.Quaternionf());
		((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
		sl.addFreshEntity(d);
	}

	private static void cycleDollForm(ServerPlayer p, Display.ItemDisplay d) {
		ItemStack cur = ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item();
		var id = cur.get(DataComponents.ITEM_MODEL);
		String path = id == null ? "doll_chaos" : id.getPath();
		String next = path.equals("doll_chaos") ? "bm:doll_chaos_overdrive" : path.equals("doll_chaos_overdrive") ? "bm:doll_chaos_shiny" : "bm:doll_chaos";
		setDisplayItem(d, next);
		playGlitchChime(d.level(), d.position(), 1.5f);
	}

	private static void tickWorldItems(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel sl)) continue;
			// Unified p68 Item Frame trick: any un-tucked frame holding chaos_prism lets Chaos climb out at home!
			for (ItemFrame f : sl.getEntitiesOfClass(ItemFrame.class, p.getBoundingBox().inflate(18),
					fr -> "chaos_prism".equals(bmId(fr.getItem())) && !fr.entityTags().contains("bm.cxfr_in"))) {
				if (!FRAME_PETS.containsKey(f.getUUID())) {
					spawnFramePet(sl, f, p);
				}
			}
			// Placed Golden Doll passive buff aura
			for (Display.ItemDisplay gd : sl.getEntitiesOfClass(Display.ItemDisplay.class, p.getBoundingBox().inflate(8), d -> d.entityTags().contains("bm.cxgdoll"))) {
				p.addEffect(new MobEffectInstance(MobEffects.SPEED, 300, 0, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
				p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 300, 0, true, false, true));
				sl.sendParticles(DUST_GOLD, gd.getX(), gd.getY() + 0.3, gd.getZ(), 2, 0.25, 0.25, 0.25, 0.01);
			}
		}
	}

	// ================================================================ UNIFIED GoC-STYLE WARDROBE & SETTINGS MENUS (Codes 9960..9979)
	public static void openMenu(ServerPlayer p) { openWardrobe(p); }

	public static void openWardrobe(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		boolean out = isOut(p);
		int look = Math.max(0, Math.min(LOOK_NAMES.length - 1, score(s, p, "bm.cx_look")));

		StringBuilder acts = new StringBuilder();
		// Row 1: Home/Call + Settings (exact GoC p99/dlg/gem.mcfunction layout!)
		acts.append("{label:[{text:\"").append(out ? "Send The Gem of Chaos home" : "Call The Gem of Chaos")
			.append("\",color:\"").append(out ? "#ff8888" : "#d848ff")
			.append("\",italic:false,bold:true}],width:190,action:{type:\"minecraft:run_command\",command:\"/trigger bm.act set 9960\"}},");
		acts.append("{label:[{text:\"⚙ \",color:\"#d848ff\",italic:false},{text:\"Settings\",color:\"white\",italic:false,bold:true}],"
			+ "tooltip:{text:\"Its switches in one place: chatter, overdrive, aura, shiny, transmutation...\",color:\"gray\",italic:false},"
			+ "width:190,action:{type:\"minecraft:run_command\",command:\"/trigger bm.act set 9971\"}}");
		// 6 Facet Wardrobe looks
		for (int i = 0; i < LOOK_NAMES.length; i++) {
			boolean worn = (i == look);
			acts.append(",{label:[{text:\"").append(LOOK_NAMES[i]).append("\",color:\"").append(LOOK_COLORS[i])
				.append("\",italic:false,bold:true},{text:\"  \",color:\"white\",italic:false,bold:false},{text:\"")
				.append(worn ? "WORN" : "WEAR").append("\",color:\"").append(worn ? "#7aff7a" : "gray")
				.append("\",italic:false,bold:").append(worn ? "true" : "false")
				.append("}],width:190,action:{type:\"minecraft:run_command\",command:\"/trigger bm.act set ").append(9972 + i).append("\"}}");
		}

		String snbt = "{type:\"minecraft:multi_action\","
			+ "title:[{text:\"The Gem of Chaos\",color:\"#d848ff\",italic:false,bold:true},{text:\"  ·  wardrobe\",color:\"gray\",italic:false,bold:false}],"
			+ "body:[{type:\"minecraft:plain_message\",contents:[{text:\"Pick any facet look at any time — every look reshapes its gem, crystalline wings, and orbiting halo.\",color:\"gray\",italic:false}],width:330}],"
			+ "actions:[" + acts + "],columns:2,exit_action:{label:\"Close\"},pause:false,after_action:\"close\"}";

		var src = s.createCommandSourceStack().withSuppressedOutput();
		s.getCommands().performPrefixedCommand(src, "dialog show " + p.getStringUUID() + " " + snbt);
	}

	public static void openSettings(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		boolean quiet = score(s, p, "bm.cx_quiet") >= 1;
		boolean overForce = score(s, p, "bm.cx_over_force") >= 1;
		boolean auraOwn = score(s, p, "bm.cx_aura_own") >= 1;
		boolean auraOn = auraOwn && score(s, p, "bm.cx_aura") >= 1;
		boolean shinyOwn = score(s, p, "bm.cx_shiny_own") >= 1;
		boolean shinyOn = shinyOwn && score(s, p, "bm.cx_shiny") >= 1;
		boolean raidOn = score(s, p, "bm.cx_raid") >= 1;
		int day = (int) (p.level().getGameTime() / 24000L);
		int left = score(s, p, "bm.cx_tday") == day ? Math.max(0, 3 - score(s, p, "bm.cx_tcnt")) : 3;

		String snbt = "{type:\"minecraft:multi_action\","
			+ "title:[{text:\"The Gem of Chaos\",color:\"#d848ff\",italic:false,bold:true},{text:\"  ·  settings\",color:\"gray\",italic:false,bold:false}],"
			+ "body:[{type:\"minecraft:plain_message\",contents:[{text:\"Raid Crew: \",color:\"gray\",italic:false},{text:\""
			+ (raidOn ? "FILED" : "Buy contract at Heist Den Recruiter")
			+ "\",color:\"" + (raidOn ? "#7aff7a" : "#ffe08a") + "\",italic:false,bold:true}],width:330}],"
			+ "actions:["
			+ btn("Chatter: " + (quiet ? "QUIET" : "ON"), quiet ? "gray" : "#7aff7a", "Toggle its actionbar emoticon quips", 9978) + ","
			+ btn("Dread Overdrive: " + (overForce ? "ALWAYS" : "AUTO"), "#ff3868", "Auto activates on Dread Nights, or force Overdrive anytime", 9966) + ","
			+ btn(auraOwn ? ("Singularity Aura: " + (auraOn ? "ON" : "OFF")) : "Singularity Aura (10 DT)", "#ffd060", "Rare Dread vortex particle aura", 9964) + ","
			+ btn(shinyOwn ? ("Shiny Paradox: " + (shinyOn ? "ON" : "OFF")) : "Shiny Paradox (1/25)", "#60f0ff", "Rare pearl-white & ice-cyan variant (1/25 on summon)", 9965) + ","
			+ btn("Chaos Transmutation (" + left + "/3)", "#70e8ff", "Hold a regular item in offhand/hand to transmute!", 9962) + ","
			+ btn("‹ Back to Wardrobe", "#d848ff", "Return to facet looks", 9969)
			+ "],columns:2,exit_action:{label:\"Close\"},pause:false,after_action:\"close\"}";

		var src = s.createCommandSourceStack().withSuppressedOutput();
		s.getCommands().performPrefixedCommand(src, "dialog show " + p.getStringUUID() + " " + snbt);
	}

	private static String btn(String label, String color, String tip, int code) {
		return "{label:[{text:\"" + label.replace("\"", "'") + "\",color:\"" + color + "\",italic:false,bold:true}],"
			+ "tooltip:{text:\"" + tip.replace("\"", "'") + "\",color:\"gray\",italic:false},"
			+ "width:190,action:{type:\"minecraft:run_command\",command:\"/trigger bm.act set " + code + "\"}}";
	}

	/** Handles menu trigger codes 9960..9979 from Ui.trigger() / Ui.wheel() cleanly without chat spam. */
	public static boolean handleAction(MinecraftServer s, ServerPlayer p, int code) {
		if (code < 9960 || code > 9979) return false;
		switch (code) {
			case 9960 -> {
				if (isOut(p)) dismissPet(p, findOwnPet(p), true);
				else summonPet(p);
			}
			case 9969 -> openWardrobe(p);
			case 9971 -> openSettings(p);
			case 9970 -> {
				// Take the item back off the Partner Wheel / Rat Pack (matches row63!)
				if (score(s, p, "bm.pw64") >= 1) {
					setScore(s, p, "bm.pw64", 0);
					p.removeTag("bm.pw_chaos");
					give(p, makePrism());
					p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f);
					p.sendOverlayMessage(Component.literal("The Gem of Chaos comes off your Rat Pack.").withStyle(x -> x.withColor(COLOR)));
				}
			}
			case 9961 -> {
				Wolf w = findOwnPet(p);
				if (w == null) summonPet(p);
				else toggleSit(p, w);
			}
			case 9962 -> transmute(p);
			case 9964 -> {
				if (score(s, p, "bm.cx_aura_own") >= 1) {
					int on = score(s, p, "bm.cx_aura") >= 1 ? 0 : 1;
					setScore(s, p, "bm.cx_aura", on);
					sayChaos(p, "Singularity Aura: " + (on == 1 ? "ON" : "OFF"));
					openSettings(p);
				} else {
					var src = s.createCommandSourceStack().withSuppressedOutput();
					s.getCommands().performPrefixedCommand(src, "scoreboard players set #need bm.pay 10");
					s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s if function bm:p177/pay run scoreboard players set @s bm.cx_aura_own 1");
					if (score(s, p, "bm.cx_aura_own") >= 1) {
						setScore(s, p, "bm.cx_aura", 1);
						sayChaos(p, "✦ Unlocked & equipped Singularity Aura! ✦");
						openSettings(p);
					} else {
						p.sendOverlayMessage(Component.literal("You need 10 Dread Tokens (pockets or Rat Bank) for the Singularity Aura.").withStyle(x -> x.withColor(0xFF5570)));
					}
				}
			}
			case 9965 -> {
				if (score(s, p, "bm.cx_shiny_own") < 1) {
					sayChaos(p, "(Shiny Paradox hasn't appeared yet — 1 in 25 chance when called)");
				} else {
					int on = score(s, p, "bm.cx_shiny") >= 1 ? 0 : 1;
					setScore(s, p, "bm.cx_shiny", on);
					refreshPetAppearance(s, p);
					openSettings(p);
				}
			}
			case 9966 -> {
				int on = score(s, p, "bm.cx_over_force") >= 1 ? 0 : 1;
				setScore(s, p, "bm.cx_over_force", on);
				refreshPetAppearance(s, p);
				openSettings(p);
			}
			case 9968 -> {
				Wolf w = findOwnPet(p);
				if (w != null) dismissPet(p, w, true);
			}
			case 9978 -> {
				int on = score(s, p, "bm.cx_quiet") >= 1 ? 0 : 1;
				setScore(s, p, "bm.cx_quiet", on);
				openSettings(p);
			}
			case 9972, 9973, 9974, 9975, 9976, 9977 -> {
				int idx = code - 9972;
				setScore(s, p, "bm.cx_look", idx);
				refreshPetAppearance(s, p);
				sayChaos(p, "(its facets shift into " + LOOK_NAMES[idx] + ": >:D)");
				openWardrobe(p);
			}
			default -> { return false; }
		}
		return true;
	}

	private static void refreshPetAppearance(MinecraftServer s, ServerPlayer p) {
		Wolf w = findOwnPet(p);
		if (w == null || !(w.level() instanceof ServerLevel sl)) return;
		PetState ps = PETS.get(w.getUUID());
		if (ps == null) return;
		ps.look = Math.max(0, Math.min(LOOK_SUFS.length - 1, score(s, p, "bm.cx_look")));
		ps.shiny = score(s, p, "bm.cx_shiny") >= 1;
		ps.overdrive = isDreadNight(s) || score(s, p, "bm.cx_over_force") >= 1;
		ps.face = w.isOrderedToSit() ? "sleep" : (ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "grin");
		updateRigModels(sl, ps.parts, ps.look, ps.overdrive, ps.shiny, ps.face);
		setPartTag(sl, ps.parts, "bm.cxp_over", ps.overdrive);
	}

	/**
	 * FIX #4: Unified Partner Wheel row — appears once the player adds The Gem of Chaos (chaos_prism)
	 * to their Partner Wheel / Rat Pack (bm.pw64 >= 1), with exact Call/Home, Menu, and Take the item back buttons!
	 */
	public static void appendPartnerRow(ServerPlayer p, net.minecraft.nbt.ListTag acts) {
		if (!onWheel(p)) return;
		boolean out = isOut(p);
		CompoundTag lead = new CompoundTag();
		CompoundTag lbl = new CompoundTag();
		lbl.putString("text", out ? "Send The Gem of Chaos home" : "Call The Gem of Chaos");
		lbl.putString("color", out ? "#c8c8c8" : "#d848ff");
		lbl.putBoolean("italic", false);
		lead.put("label", lbl);
		CompoundTag act = new CompoundTag();
		act.putString("command", "/trigger bm.act set 9960");
		lead.put("action", act);
		CompoundTag tip = new CompoundTag();
		tip.putString("text", out ? "The Gem of Chaos goes home" : "Call The Gem of Chaos (works on Dread Nights!)");
		lead.put("tooltip", tip);
		acts.add(lead);

		CompoundTag menu = new CompoundTag();
		CompoundTag mlbl = new CompoundTag();
		mlbl.putString("text", "⚙ Menu");
		mlbl.putString("color", "white");
		mlbl.putBoolean("italic", false);
		menu.put("label", mlbl);
		CompoundTag mact = new CompoundTag();
		mact.putString("command", "/trigger bm.act set 9969");
		menu.put("action", mact);
		CompoundTag mtip = new CompoundTag();
		mtip.putString("text", "The Gem of Chaos's own menu — wardrobe, settings and powers");
		menu.put("tooltip", mtip);
		acts.add(menu);

		CompoundTag take = new CompoundTag();
		CompoundTag tlbl = new CompoundTag();
		tlbl.putString("text", "Take the item back");
		tlbl.putString("color", "gray");
		tlbl.putBoolean("italic", false);
		take.put("label", tlbl);
		CompoundTag tact = new CompoundTag();
		tact.putString("command", "/trigger bm.act set 9970");
		take.put("action", tact);
		CompoundTag ttip = new CompoundTag();
		ttip.putString("text", "The Gem of Chaos comes off the Rat Pack");
		take.put("tooltip", ttip);
		acts.add(take);
	}

	// ================================================================ HELPERS & AUDIO
	private static void playGlitchChime(Level level, Vec3 at, float basePitch) {
		BlockPos bp = BlockPos.containing(at);
		level.playSound(null, bp, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 0.65f, basePitch);
		level.playSound(null, bp, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.45f, Math.max(0.5f, basePitch * 0.72f));
		level.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.4f, Math.min(2.0f, basePitch * 1.18f));
	}

	private static void drawBeam(ServerLevel sl, Vec3 a, Vec3 b, DustParticleOptions dust, int steps) {
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			sl.sendParticles(dust, a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t, 1, 0.03, 0.03, 0.03, 0);
		}
	}

	private static void sayChaos(ServerPlayer p, String msg) {
		p.sendOverlayMessage(Component.literal("The Gem of Chaos: ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(COLOR)).withBold(true))
			.append(Component.literal(msg).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xF0D8FF)).withBold(false))));
	}

	private static void sayDuo(ServerPlayer p, String title, String msg) {
		p.sendSystemMessage(Component.literal("✦ Duo Synergy · " + title + ": ").withStyle(s -> s.withColor(0xFF70D8).withBold(true))
			.append(Component.literal(msg).withStyle(s -> s.withColor(0xE8D8F8).withItalic(true))));
	}

	private static void broadcastNear(ServerLevel sl, Vec3 at, double r, String text, int col) {
		for (ServerPlayer q : sl.players()) if (q.distanceToSqr(at) <= r * r) q.sendSystemMessage(Component.literal(text).withStyle(s -> s.withColor(col).withBold(true)));
	}

	private static ServerPlayer nearestPlayer(ServerLevel sl, Vec3 at, double r) {
		ServerPlayer best = null; double bd = r * r;
		for (ServerPlayer q : sl.players()) {
			if (q.isSpectator() || !q.isAlive()) continue;
			double d = q.distanceToSqr(at);
			if (d < bd) { bd = d; best = q; }
		}
		return best;
	}

	private static Entity findEntity(MinecraftServer s, UUID id) {
		for (ServerLevel l : s.getAllLevels()) { Entity e = l.getEntity(id); if (e != null) return e; }
		return null;
	}

	private static float yawToward(Vec3 from, Vec3 to) {
		return (float) (Math.toDegrees(Math.atan2(to.z - from.z, to.x - from.x)) - 90.0);
	}

	private static double randOff(double r) { return (ThreadLocalRandom.current().nextDouble() * 2 - 1) * r; }

	private static boolean validFoe(LivingEntity e, ServerPlayer owner) {
		if (e == null || !e.isAlive() || e == owner || e.isInvulnerable()) return false;
		if (e instanceof Player) return false;
		if (Followers.isPackFollower(e)) return false;
		for (String t : e.entityTags()) if (t.equals("bm.npc") || t.equals("bm.named") || t.equals("bm.ffpet") || t.equals("bm.stalker")) return false;
		return e instanceof net.minecraft.world.entity.monster.Enemy || e.entityTags().contains(BOSS_TAG)
			|| (e instanceof Mob m && m.getTarget() == owner);
	}
}
