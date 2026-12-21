package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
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
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5i: FOLLOWER #65 — THE GEM OF CHAOS.
 * The Dread-corrupted antithesis to The Gem of Creativity (GoC).
 *
 * Implements the full Black Market Follower Checklist cleanly in Java (100% vanilla-safe):
 *  - Boss Unlock Rite: Buy Cracked Prism Catalyst from Vesper (15 DT, Hollow King + GoC required) and shatter it on a
 *    Dread Night (when Creativity cannot be summoned) to battle the 3-phase Wild Gem of Chaos boss.
 *  - Follower #65: Always summonable on Dread Nights (entering Dread Overdrive Form!), full AI/orders/HUD/Partner Wheel
 *    (slot #65, appended at end), Entropy Fracture bouncing shards + detonatable Unstable Crystals, Phase Rift blink.
 *  - Complete Checklist:
 *      1. Interactive Follower Menu (Sit/Stand, Transmutation, 6 Cosmetics, Rare Singularity Aura, Shiny Toggle, Raid/Doll, Dismiss)
 *      2. Item Frame Gimmick (framing chaos_prism grants Dread Ward + buff surge + Dread Night bonus drop)
 *      3. Armor Stand Display Statue (static non-moving full 3D model on armor stands)
 *      4. Display Case Figurine (compact non-clipping cx_figurine inside floor/wall display cases)
 *      5. Matching Chibi Doll (doll_chaos + gdoll_chaos, placeable, form-cyclable, framable)
 *      6. Sitting Pose & Idle Cycle
 *      7. 6 Persisted Cosmetic Palettes (Obsidian, Crimson Dread, Void Violet, Gilded, Diamond, Netherite)
 *      8. Rare Singularity Particle Aura (10 DT or raid unlock)
 *      9. Shiny Clean Paradox Variant (1/25 summon discovery -> permanent toggle)
 *     10. Duos with all 4 everyone-partners (Bender, Capshun, Henry, Nia) + Creation & Collapse Duo Ultimate with GoC
 *     11. Raid Contract (Gutter Vault / Raid Crew support)
 */
public final class ChaosGem {
	private ChaosGem() {}

	public static final String HOST_TAG = "bm.cxpet";
	public static final String BOSS_TAG = "bm.cxboss";
	public static final int COLOR = 0xD848FF;

	private static final String[] LOOK_NAMES = {
		"Obsidian Fracture", "Crimson Dread", "Void Violet", "Gilded Chaos", "Diamond Chaos", "Netherite Chaos"
	};
	private static final String[] LOOK_MODELS = {
		"bm:cx_body", "bm:cx_body_crimson", "bm:cx_body_void", "bm:cx_body_gilded", "bm:cx_body_diamond", "bm:cx_body_netherite"
	};
	private static final String[] PART_ROLES = { "core", "body", "face", "ring1", "ring2", "wing_r", "wing_l" };

	private static final DustParticleOptions DUST_MAG = new DustParticleOptions(0xD838FF, 1.35f);
	private static final DustParticleOptions DUST_CRIM = new DustParticleOptions(0xFF2058, 1.45f);
	private static final DustParticleOptions DUST_CYAN = new DustParticleOptions(0x40F0FF, 1.25f);
	private static final DustParticleOptions DUST_GOLD = new DustParticleOptions(0xFFD050, 1.25f);

	static final class PetState {
		final UUID owner;
		final Map<String, UUID> parts = new HashMap<>();
		int attackCd, specialCd, duoCd, chatterCd, faceTimer, sitIdleCd;
		String face = "grin";
		boolean overdrive, shiny;
		int look;
		int tick;
		PetState(UUID owner) { this.owner = owner; }
	}

	static final class BossState {
		final UUID summoner;
		final ServerBossEvent bar;
		final Map<String, UUID> parts = new HashMap<>();
		Vec3 home;
		int phase = 1, tick = 0, attackCd = 40, specialCd = 110, mirageCd = 160;
		String face = "grin";
		BossState(UUID summoner, ServerBossEvent bar, Vec3 home) {
			this.summoner = summoner; this.bar = bar; this.home = home;
		}
	}

	static final class Crystal {
		final UUID displayId;
		final UUID owner;
		final boolean hostile; // true = boss crystal, false = follower crystal
		int life;
		Crystal(UUID id, UUID owner, boolean hostile, int life) {
			this.displayId = id; this.owner = owner; this.hostile = hostile; this.life = life;
		}
	}

	static final class SceneState {
		final UUID chaosId, gocId;
		int step = 0, nextTick = 0;
		SceneState(UUID c, UUID g) { this.chaosId = c; this.gocId = g; }
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<UUID, BossState> BOSSES = new HashMap<>();
	private static final List<Crystal> CRYSTALS = new ArrayList<>();
	private static final Map<UUID, Long> RIFT_CD = new HashMap<>();
	private static final Map<UUID, Long> FRAME_CD = new HashMap<>();
	private static final Map<UUID, SceneState> SCENES = new HashMap<>();
	private static int globalTick = 0;

	// ================================================================ INIT & HOOKS
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(ChaosGem::ensureObjectives);
		ServerTickEvents.END_SERVER_TICK.register(ChaosGem::tick);

		// Right-click items (Catalyst, Prism, Raid Contract)
		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack st = p.getMainHandItem();
			String bm = bmId(st);
			if (bm == null) return InteractionResult.PASS;
			switch (bm) {
				case "chaos_catalyst" -> { useCatalyst(p, st); return InteractionResult.SUCCESS; }
				case "chaos_prism" -> { usePrism(p, st); return InteractionResult.SUCCESS; }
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

		// Right-click entities (Follower sit/menu, ItemFrame trick, ArmorStand statue, DisplayCase figurine, Placed Doll form cycle)
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			String bm = bmId(held);

			// 1. Clicking The Gem of Chaos follower directly
			if (target instanceof Wolf w && w.entityTags().contains(HOST_TAG)) {
				if (w.getOwner() != p) {
					sayChaos(p, "(it flickers a crimson [ACCESS_DENIED] at you)");
					return InteractionResult.SUCCESS;
				}
				if (p.isShiftKeyDown()) openMenu(p);
				else toggleSit(p, w);
				return InteractionResult.SUCCESS;
			}

			// 2. Item Frame Gimmick (clicking an ItemFrame holding chaos_prism)
			if (target instanceof ItemFrame frame) {
				ItemStack framed = frame.getItem();
				if ("chaos_prism".equals(bmId(framed))) {
					triggerFrameGimmick(p, frame);
					return InteractionResult.SUCCESS;
				}
			}

			// 3. Armor Stand Display Statue (holding chaos_prism and clicking an ArmorStand)
			if (target instanceof ArmorStand stand && "chaos_prism".equals(bm)) {
				toggleArmorStandStatue(p, stand, held);
				return InteractionResult.SUCCESS;
			}

			// 4. Display Case Figurine (holding chaos_prism and clicking a Black Market display case interaction/display)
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
			// Break Armor Stand statue cleanly
			if (target instanceof ArmorStand stand && stand.entityTags().contains("bm.cx_has_statue")) {
				clearStatue(sl, stand);
				give(p, makePrism());
				return InteractionResult.PASS;
			}
			// Pick up placed doll
			if (target instanceof Display.ItemDisplay d && d.entityTags().contains("bm.cxdoll")) {
				boolean gold = d.entityTags().contains("bm.cxgdoll");
				d.discard();
				give(p, gold ? makeGoldenDoll() : makeDoll());
				sl.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.3f);
				return InteractionResult.SUCCESS;
			}
			// Detonate nearby Unstable Crystals when player attacks a mob!
			if (target instanceof LivingEntity le && validFoe(le, p)) {
				detonateNear(sl, le.position(), p, 3.6);
			}
			// Also let player directly hit a boss crystal to stagger boss!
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
			"bm.cx_own", "bm.cx_look", "bm.cx_aura_own", "bm.cx_aura",
			"bm.cx_shiny_own", "bm.cx_shiny", "bm.cx_over_force", "bm.cx_raid",
			"bm.cx_tday", "bm.cx_tcnt", "bm.cx_ch", "bm.cx_fday"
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

	// ================================================================ ITEM FACTORIES (100% Vanilla Components)
	public static ItemStack makeCatalyst() {
		ItemStack st = new ItemStack(Items.AMETHYST_SHARD);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_catalyst");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "chaos_catalyst"));
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ Cracked Prism Catalyst ✦").withStyle(s -> s.withColor(0xFF3078).withBold(true).withItalic(false)));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("A Dread-fractured mirror of Creativity's prism.").withStyle(s -> s.withColor(0xC8A0C0).withItalic(true)),
			Component.literal("Use during a Dread Night in the Overworld").withStyle(s -> s.withColor(0xFF6090).withItalic(false)),
			Component.literal("where Creativity dares not enter.").withStyle(s -> s.withColor(0x9090A0).withItalic(false))
		)));
		return st;
	}

	public static ItemStack makePrism() {
		ItemStack st = new ItemStack(Items.AMETHYST_SHARD);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_prism");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "chaos_prism"));
		st.set(DataComponents.ITEM_NAME, Component.literal("◈ Fractured Dread Prism ◈").withStyle(s -> s.withColor(COLOR).withBold(true).withItalic(false)));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Follower #65 · The Gem of Chaos").withStyle(s -> s.withColor(0xFF55A8).withBold(true).withItalic(false)),
			Component.literal("Right-click: Summon / Send home (works on Dread Nights!)").withStyle(s -> s.withColor(0xD0C8E0).withItalic(false)),
			Component.literal("Sneak + Right-click while out: Phase Rift blink").withStyle(s -> s.withColor(0x70E8FF).withItalic(false)),
			Component.literal("Item Frame: Dread Ward · Armor Stand: Statue").withStyle(s -> s.withColor(0x9090A8).withItalic(false))
		)));
		return st;
	}

	public static ItemStack makeContract() {
		ItemStack st = new ItemStack(Items.PAPER);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_contract");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "chaos_contract"));
		st.set(DataComponents.ITEM_NAME, Component.literal("Raid Contract: The Gem of Chaos").withStyle(s -> s.withColor(0xFF48A0).withBold(true).withItalic(false)));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Right-click to sign The Gem of Chaos onto your Raid Crew.").withStyle(s -> s.withColor(0xC8C0D8).withItalic(false)),
			Component.literal("Joins Gutter Vault raids and boosts raid spoils.").withStyle(s -> s.withColor(0x9090A8).withItalic(true))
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
			Component.literal("A chibi fractured prism with a tiny glowing >:D face.").withStyle(s -> s.withColor(0xC8B8D8).withItalic(true)),
			Component.literal("Place on ground (Sneak+Right-click to cycle forms) or frame.").withStyle(s -> s.withColor(0x9090A8).withItalic(false))
		)));
		return st;
	}

	public static ItemStack makeGoldenDoll() {
		ItemStack st = new ItemStack(Items.PAPER);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "gdoll_chaos");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "gdoll_chaos"));
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ Golden Gem of Chaos Doll ✦").withStyle(s -> s.withColor(0xFFD048).withBold(true).withItalic(false)));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Grants Speed, Night Vision & Strength to players nearby.").withStyle(s -> s.withColor(0xFFE090).withItalic(false))
		)));
		return st;
	}

	// ================================================================ ITEM ACTIONS
	private static void useCatalyst(ServerPlayer p, ItemStack st) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel sl)) return;
		if (sl.dimension() != Level.OVERWORLD) {
			sayChaos(p, "The Cracked Prism hums faintly — it needs the Overworld sky.");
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

	private static void usePrism(ServerPlayer p, ItemStack st) {
		Wolf pet = findOwnPet(p);
		if (pet != null) {
			if (p.isShiftKeyDown()) {
				triggerPhaseRift(p, pet);
			} else {
				dismissPet(p, pet, true);
			}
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
		sayChaos(p, "Raid Contract signed! The Gem of Chaos now answers your Raid Crew calls.");
	}

	// ================================================================ BOSS ENCOUNTER (3 PHASES)
	public static void spawnBoss(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(8)).add(0, 3.2, 0);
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
		var mh = host.getAttribute(Attributes.MAX_HEALTH);
		if (mh != null) mh.setBaseValue(400.0);
		host.setHealth(400.0f);
		var ar = host.getAttribute(Attributes.ARMOR);
		if (ar != null) ar.setBaseValue(8.0);
		host.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		sl.addFreshEntity(host);

		ServerBossEvent bar = new ServerBossEvent(
			UUID.randomUUID(),
			Component.literal("✦ The Gem of Chaos ✦").withStyle(s -> s.withColor(0xFF3080).withBold(true)),
			BossEvent.BossBarColor.PURPLE, BossEvent.BossBarOverlay.NOTCHED_10
		);
		bar.addPlayer(p);
		BossState bs = new BossState(p.getUUID(), bar, at);
		spawnRigParts(sl, host, bs.parts, true, 1.65f, 0, false, false);
		BOSSES.put(host.getUUID(), bs);

		// Dramatic entrance burst + Dread boss audio
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		sl.sendParticles(DUST_CRIM, at.x, at.y, at.z, 60, 1.8, 1.8, 1.8, 0.08);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 50, 1.6, 1.6, 1.6, 0.08);
		sl.playSound(null, BlockPos.containing(at), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.9f, 0.85f);
		playGlitchChime(sl, at, 0.65f);
		for (ServerPlayer q : sl.players()) {
			if (q.distanceToSqr(at) <= 64 * 64) {
				bar.addPlayer(q);
				q.sendSystemMessage(Component.literal("[Black Market] ").withStyle(s -> s.withColor(0x8020A0).withBold(true))
					.append(Component.literal("Creativity cannot enter a Dread Night — its fractured reflection answers instead! ").withStyle(s -> s.withColor(0xD8A8D8)))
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
				it.remove();
				continue;
			}
			if (!host.isAlive() || host.isRemoved()) {
				onBossDefeated(s, sl, host, bs);
				it.remove();
				continue;
			}
			bs.tick++;
			// Renew 60s invisibility lease every second (CLAUDE.md rule: never infinite!)
			if (bs.tick % 20 == 0) {
				host.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				host.removeEffect(MobEffects.GLOWING);
			}
			float hpFrac = host.getHealth() / host.getMaxHealth();
			bs.bar.setProgress(Math.max(0f, Math.min(1f, hpFrac)));
			// Update nearby players on bossbar
			for (ServerPlayer pl : sl.players()) {
				if (pl.distanceToSqr(host) <= 56 * 56) bs.bar.addPlayer(pl);
				else bs.bar.removePlayer(pl);
			}
			// Phase transitions
			int nextPhase = hpFrac <= 0.30f ? 3 : hpFrac <= 0.65f ? 2 : 1;
			if (nextPhase != bs.phase) {
				bs.phase = nextPhase;
				onBossPhaseChange(sl, host, bs);
			}
			// Pick target player
			ServerPlayer target = nearestPlayer(sl, host.position(), 40);
			if (target != null) {
				// Smooth orbiting movement around target
				double ang = bs.tick * (bs.phase == 3 ? 0.055 : bs.phase == 2 ? 0.04 : 0.028);
				double rad = bs.phase == 3 ? 6.5 : 8.5;
				double tx = target.getX() + Math.cos(ang) * rad;
				double tz = target.getZ() + Math.sin(ang) * rad;
				double ty = target.getY() + 2.8 + Math.sin(bs.tick * 0.09) * 0.8;
				Vec3 cur = host.position();
				Vec3 next = cur.lerp(new Vec3(tx, ty, tz), 0.14);
				host.setPos(next.x, next.y, next.z);
				float yaw = yawToward(next, target.position());
				host.setYRot(yaw); host.setYHeadRot(yaw); host.setYBodyRot(yaw);

				// Attacks
				if (--bs.attackCd <= 0) {
					bs.attackCd = bs.phase == 3 ? 34 : bs.phase == 2 ? 46 : 58;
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
			// Ambient Dread particles
			if (bs.tick % 4 == 0) {
				sl.sendParticles(bs.phase == 3 ? DUST_CRIM : DUST_MAG, host.getX(), host.getY() + 0.9, host.getZ(), 4, 0.7, 0.7, 0.7, 0.02);
				if (bs.phase == 3) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, host.getX(), host.getY() + 0.9, host.getZ(), 2, 0.5, 0.5, 0.5, 0.02);
			}
		}
	}

	private static void onBossPhaseChange(ServerLevel sl, Husk host, BossState bs) {
		sl.sendParticles(ParticleTypes.EXPLOSION, host.getX(), host.getY() + 1, host.getZ(), 3, 1.0, 1.0, 1.0, 0.1);
		sl.sendParticles(DUST_CRIM, host.getX(), host.getY() + 1, host.getZ(), 55, 2.0, 1.5, 2.0, 0.1);
		playGlitchChime(sl, host.position(), bs.phase == 3 ? 1.4f : 0.9f);
		sl.playSound(null, host.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.8f, 1.3f);
		if (bs.phase == 2) {
			bs.face = "glitch";
			updateRigModels(sl, bs.parts, 0, false, false, "glitch");
			broadcastNear(sl, host.position(), 48, "The Gem of Chaos: \"[PHASE_2] Gravity is optional! X_X\"", 0xFF48A0);
		} else if (bs.phase == 3) {
			bs.face = "overdrive";
			bs.bar.setColor(BossEvent.BossBarColor.RED);
			bs.bar.setName(Component.literal("✦ The Gem of Chaos — DREAD OVERDRIVE ✦").withStyle(s -> s.withColor(0xFF2050).withBold(true)));
			updateRigModels(sl, bs.parts, 0, true, false, "overdrive");
			for (UUID pid : bs.parts.values()) {
				Entity pe = sl.getEntity(pid);
				if (pe != null) pe.addTag("bm.cxp_over");
			}
			broadcastNear(sl, host.position(), 48, "The Gem of Chaos: \"◈_◈ OVERDRIVE UNLOCKED — SHATTER THE CRYSTALS IF YOU CAN!\"", 0xFF2858);
		}
	}

	private static void bossShardVolley(ServerLevel sl, Husk host, BossState bs, ServerPlayer target) {
		int count = bs.phase == 3 ? 3 : bs.phase == 2 ? 2 : 1;
		Vec3 from = host.position().add(0, 1.0, 0);
		for (int i = 0; i < count; i++) {
			Vec3 to = target.getEyePosition().add((i - (count - 1) / 2.0) * 1.1, 0, 0);
			drawBeam(sl, from, to, bs.phase == 3 ? DUST_CRIM : DUST_MAG, 14);
		}
		if (target.distanceTo(host) <= 18) {
			target.hurtServer(sl, sl.damageSources().indirectMagic(host, host), bs.phase == 3 ? 8.0f : 6.0f);
			applyChaosDebuff(target);
		}
		playGlitchChime(sl, from, 1.25f);
	}

	private static void bossRiftBlink(ServerLevel sl, Husk host, ServerPlayer target) {
		Vec3 dest = target.position().add(randOff(7), 3.0, randOff(7));
		sl.sendParticles(DUST_MAG, host.getX(), host.getY() + 1, host.getZ(), 24, 0.7, 0.7, 0.7, 0.05);
		host.setPos(dest.x, dest.y, dest.z);
		sl.sendParticles(DUST_CYAN, dest.x, dest.y + 1, dest.z, 24, 0.7, 0.7, 0.7, 0.05);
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
		for (UUID pid : bs.parts.values()) {
			Entity pe = sl.getEntity(pid);
			if (pe != null) pe.discard();
		}
		Vec3 at = host.position().add(0, 1.0, 0);
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 70, 1.5, 1.5, 1.5, 0.15);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 60, 1.6, 1.6, 1.6, 0.1);
		sl.playSound(null, BlockPos.containing(at), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.05f);
		playGlitchChime(sl, at, 1.6f);

		// Reward summoner (and any nearby fighter within 48 blocks)
		Set<ServerPlayer> winners = new HashSet<>();
		ServerPlayer sum = s.getPlayerList().getPlayer(bs.summoner);
		if (sum != null) winners.add(sum);
		for (ServerPlayer pl : sl.players()) if (pl.distanceToSqr(at) <= 48 * 48) winners.add(pl);
		for (ServerPlayer pl : winners) {
			unlockFollower(s, pl, true);
		}
	}

	public static void unlockFollower(MinecraftServer s, ServerPlayer p, boolean celebrate) {
		boolean first = score(s, p, "bm.cx_own") < 1;
		setScore(s, p, "bm.cx_own", 1);
		if (!hasItem(p, "chaos_prism")) give(p, makePrism());
		if (first && !hasItem(p, "chaos_contract")) give(p, makeContract());
		if (celebrate) {
			p.sendSystemMessage(Component.literal("[Black Market] ").withStyle(st -> st.withColor(0x9030D0).withBold(true))
				.append(Component.literal("✦ The Singularity Stabilizes! ✦ ").withStyle(st -> st.withColor(COLOR).withBold(true)))
				.append(Component.literal("Follower #65 — The Gem of Chaos — is now yours! (Check your Fractured Dread Prism & Partner Wheel!)").withStyle(st -> st.withColor(0xE8D8F8))));
		}
	}

	// ================================================================ FOLLOWER #65 LIFECYCLE
	public static Wolf findOwnPet(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel sl)) return null;
		for (Wolf w : sl.getEntitiesOfClass(Wolf.class, p.getBoundingBox().inflate(96), e -> e.isAlive() && e.entityTags().contains(HOST_TAG) && e.getOwner() == p)) {
			return w;
		}
		return null;
	}

	public static void summonPet(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel sl)) return;
		if (findOwnPet(p) != null) { dismissPet(p, findOwnPet(p), true); return; }
		setScore(s, p, "bm.cx_own", 1);

		// 1 in 25 Shiny discovery roll if not yet owned!
		boolean shinyNow = score(s, p, "bm.cx_shiny") >= 1;
		if (score(s, p, "bm.cx_shiny_own") < 1 && ThreadLocalRandom.current().nextInt(25) == 0) {
			setScore(s, p, "bm.cx_shiny_own", 1);
			setScore(s, p, "bm.cx_shiny", 1);
			shinyNow = true;
			p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(0x50F0FF).withBold(true))
				.append(Component.literal("\"TRY1NG S0M3TH1NG N3W T0DAY... [PARADOX_WHITE]. Not a single dead crack. Feels weirdly clean >:D\"").withStyle(st -> st.withColor(0xE8FFFF).withItalic(true))));
		}

		int look = Math.max(0, Math.min(LOOK_MODELS.length - 1, score(s, p, "bm.cx_look")));
		boolean over = isDreadNight(s) || score(s, p, "bm.cx_over_force") >= 1;

		Vec3 pos = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.2));
		Wolf w = createEntity(sl, "minecraft:wolf");
		if (w == null) return;
		w.setPos(pos.x, pos.y, pos.z);
		w.tame(p);
		w.setSilent(true);
		w.setPersistenceRequired();
		w.setCustomName(Component.literal("The Gem of Chaos").withStyle(st -> st.withColor(COLOR).withBold(true)));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag("bm.seen");
		w.addTag("bm.ally");
		var mh = w.getAttribute(Attributes.MAX_HEALTH); if (mh != null) mh.setBaseValue(60.0);
		w.setHealth(60.0f);
		var ar = w.getAttribute(Attributes.ARMOR); if (ar != null) ar.setBaseValue(10.0);
		var spd = w.getAttribute(Attributes.MOVEMENT_SPEED); if (spd != null) spd.setBaseValue(0.36);
		var step = w.getAttribute(Attributes.STEP_HEIGHT); if (step != null) step.setBaseValue(1.2);
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		sl.addFreshEntity(w);

		// Copy owner pid and default Neutral mode (1)
		int pid = score(s, p, "bm.pid");
		if (pid > 0) setScore(s, w, "bm.pid", pid);
		setScore(s, w, "bm.fmode", 1);
		setScore(s, w, "bm.cx_ch", over ? 100 : 25);

		PetState ps = new PetState(p.getUUID());
		ps.look = look; ps.shiny = shinyNow; ps.overdrive = over;
		ps.face = over ? "overdrive" : shinyNow ? "shiny" : "grin";
		spawnRigParts(sl, w, ps.parts, false, 1.0f, look, over, shinyNow);
		PETS.put(w.getUUID(), ps);

		sl.sendParticles(over ? DUST_CRIM : shinyNow ? DUST_CYAN : DUST_MAG, pos.x, pos.y + 1.0, pos.z, 28, 0.5, 0.6, 0.5, 0.06);
		playGlitchChime(sl, pos, over ? 1.35f : 1.1f);
		sayChaos(p, over ? "(a Dread tear opens — The Gem of Chaos flares in OVERDRIVE! ◈_◈)" : "(a sharp glitch-chime splits the air — The Gem of Chaos drops in! >:D)");
	}

	public static void dismissPet(ServerPlayer p, Wolf w, boolean msg) {
		if (w == null) return;
		PetState ps = PETS.remove(w.getUUID());
		if (w.level() instanceof ServerLevel sl) {
			if (ps != null) {
				for (UUID pid : ps.parts.values()) {
					Entity pe = sl.getEntity(pid);
					if (pe != null) pe.discard();
				}
			}
			// Clean any stray parts near w just in case
			for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, w.getBoundingBox().inflate(4),
					x -> x.entityTags().contains("bm.cxp_part") && !x.entityTags().contains("bm.cxp_statue") && !x.entityTags().contains("bm.cxp_boss"))) {
				if (d.entityTags().contains("bm.cxo_" + w.getId())) d.discard();
			}
			sl.sendParticles(DUST_MAG, w.getX(), w.getY() + 1.0, w.getZ(), 20, 0.4, 0.4, 0.4, 0.05);
			playGlitchChime(sl, w.position(), 0.75f);
		}
		Crew.release(w);
		w.discard();
		if (msg && p != null) sayChaos(p, "(it folds into a tiny neon glitch and blinks home.)");
	}

	public static void dismissAllFor(ServerPlayer p) {
		Wolf w = findOwnPet(p);
		if (w != null) dismissPet(p, w, false);
	}

	/** Called by Outlive.stopping(s) before world save so no Chaos body is ever left standing! */
	public static void stopping(MinecraftServer s) {
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) dismissPet(null, w, false);
		}
		PETS.clear();
		for (var entry : new ArrayList<>(BOSSES.entrySet())) {
			entry.getValue().bar.removeAllPlayers();
			Entity e = findEntity(s, entry.getKey());
			if (e != null && e.level() instanceof ServerLevel sl) {
				for (UUID pid : entry.getValue().parts.values()) { Entity pe = sl.getEntity(pid); if (pe != null) pe.discard(); }
				e.discard();
			}
		}
		BOSSES.clear();
		for (Crystal c : CRYSTALS) {
			Entity e = findEntity(s, c.displayId);
			if (e != null) e.discard();
		}
		CRYSTALS.clear();
	}

	private static void toggleSit(ServerPlayer p, Wolf w) {
		boolean sit = !w.isOrderedToSit();
		w.setOrderedToSit(sit);
		w.setInSittingPose(sit);
		w.getNavigation().stop();
		PetState ps = PETS.get(w.getUUID());
		if (ps != null && w.level() instanceof ServerLevel sl) {
			for (UUID pid : ps.parts.values()) {
				Entity pe = sl.getEntity(pid);
				if (pe != null) { if (sit) pe.addTag("bm.cxp_sit"); else pe.removeTag("bm.cxp_sit"); }
			}
			ps.face = sit ? "sleep" : (ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "grin");
			updateFaceModel(sl, ps.parts, ps.face);
		}
		playGlitchChime(w.level(), w.position(), sit ? 0.8f : 1.25f);
		sayChaos(p, sit ? "(it lowers into standby mode, gyro rings flat. -_-)" : "(rings snap upright with a static pop! >:D)");
	}

	// ================================================================ RIG PARTS & PRE-SEND SYNC (ZERO SEPARATION!)
	private static void spawnRigParts(ServerLevel sl, Entity host, Map<String, UUID> out, boolean boss, float scale, int look, boolean over, boolean shiny) {
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
			if (d == null) continue;
			d.setPos(host.getX(), host.getY() + 1.05, host.getZ());
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.addTag("bm.cxp_part");
			d.addTag("bm.cxp_" + role);
			d.addTag("bm.cxo_" + host.getId());
			if (boss) d.addTag("bm.cxp_boss");
			if (over) d.addTag("bm.cxp_over");
			setDisplayItem(d, modelForRole(role, look, over, shiny, over ? "overdrive" : shiny ? "shiny" : "grin"));
			if (scale != 1.0f) {
				var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(scale, scale, scale), new org.joml.Quaternionf());
				((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
			}
			sl.addFreshEntity(d);
			out.put(role, d.getUUID());
		}
	}

	private static String modelForRole(String role, int look, boolean over, boolean shiny, String face) {
		return switch (role) {
			case "core" -> "bm:cx_core";
			case "body" -> over ? "bm:cx_body_overdrive" : shiny ? "bm:cx_body_shiny" : LOOK_MODELS[Math.max(0, Math.min(LOOK_MODELS.length - 1, look))];
			case "face" -> "bm:cx_face_" + face;
			case "ring1" -> shiny && !over ? "bm:cx_ring1_shiny" : "bm:cx_ring1";
			case "ring2" -> shiny && !over ? "bm:cx_ring2_shiny" : "bm:cx_ring2";
			case "wing_r" -> shiny && !over ? "bm:cx_wing_r_shiny" : "bm:cx_wing_r";
			case "wing_l" -> shiny && !over ? "bm:cx_wing_l_shiny" : "bm:cx_wing_l";
			default -> "bm:cx_core";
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

	/** Invoked by Glue.beforeSend(level) right before ChunkMap.sendEntityChanges() — ALL 7 parts go out in lockstep! */
	public static void syncParts(ServerLevel level) {
		for (var entry : PETS.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Wolf w) || !w.isAlive()) continue;
			PetState ps = entry.getValue();
			double yOff = w.isOrderedToSit() ? 0.55 : 1.18;
			float yaw = w.getYRot();
			LivingEntity tgt = w.getTarget();
			if (tgt != null && tgt.isAlive()) yaw = yawToward(w.position(), tgt.position());
			else if (w.getOwner() != null && w.distanceTo(w.getOwner()) <= 14 && w.getDeltaMovement().horizontalDistanceSqr() < 0.002) {
				yaw = yawToward(w.position(), w.getOwner().position());
			}
			for (UUID pid : ps.parts.values()) {
				if (level.getEntity(pid) instanceof Display.ItemDisplay d) {
					d.setPos(w.getX(), w.getY() + yOff, w.getZ());
					d.setYRot(yaw); d.setXRot(0f);
				}
			}
		}
		for (var entry : BOSSES.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Husk host) || !host.isAlive()) continue;
			float yaw = host.getYRot();
			for (UUID pid : entry.getValue().parts.values()) {
				if (level.getEntity(pid) instanceof Display.ItemDisplay d) {
					d.setPos(host.getX(), host.getY() + 1.0, host.getZ());
					d.setYRot(yaw); d.setXRot(0f);
				}
			}
		}
	}

	// ================================================================ SERVER TICK (PET AI, DUOS, CRYSTALS, FRAMES, DOLLS)
	private static void tick(MinecraftServer s) {
		globalTick++;
		tickBosses(s);
		tickPets(s);
		tickCrystals(s);
		tickScenes(s);
		if (globalTick % 20 == 0) tickWorldItems(s);
	}

	private static void tickPets(MinecraftServer s) {
		if (PETS.isEmpty()) return;
		boolean dread = isDreadNight(s);
		var it = PETS.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			PetState ps = entry.getValue();
			Entity e = findEntity(s, entry.getKey());
			if (!(e instanceof Wolf w) || !(w.level() instanceof ServerLevel sl)) { it.remove(); continue; }
			if (!w.isAlive() || w.isRemoved()) {
				for (UUID pid : ps.parts.values()) { Entity pe = sl.getEntity(pid); if (pe != null) pe.discard(); }
				it.remove();
				continue;
			}
			ps.tick++;
			ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);
			if (owner == null) { dismissPet(null, w, false); it.remove(); continue; }

			// Renew 60s invisibility lease & keep glowing off host (CLAUDE.md rule!)
			if (ps.tick % 20 == 0) {
				w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				w.removeEffect(MobEffects.GLOWING);
				// Auto Overdrive sync (Dread Night or menu toggle)
				boolean wantOver = dread || score(s, owner, "bm.cx_over_force") >= 1;
				if (wantOver != ps.overdrive) {
					ps.overdrive = wantOver;
					updateRigModels(sl, ps.parts, ps.look, ps.overdrive, ps.shiny, ps.overdrive ? "overdrive" : (ps.shiny ? "shiny" : "grin"));
					for (UUID pid : ps.parts.values()) {
						Entity pe = sl.getEntity(pid);
						if (pe != null) { if (wantOver) pe.addTag("bm.cxp_over"); else pe.removeTag("bm.cxp_over"); }
					}
					if (wantOver) sayChaos(owner, "◈_◈ DREAD OVERDRIVE ENGAGED!");
				}
				// Dread Night passive aura: shields owner from Dread debuffs & boosts power!
				if (dread && owner.level() == sl && owner.distanceToSqr(w) <= 24 * 24) {
					owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
					owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 0, true, false, false));
					owner.removeEffect(MobEffects.DARKNESS);
					owner.removeEffect(MobEffects.WEAKNESS);
				}
				// Rare Singularity Aura particles (if owned & toggled on)
				if (score(s, owner, "bm.cx_aura_own") >= 1 && score(s, owner, "bm.cx_aura") >= 1) {
					for (int k = 0; k < 6; k++) {
						double a = (globalTick * 0.2) + k * Math.PI / 3.0;
						sl.sendParticles(k % 2 == 0 ? DUST_MAG : DUST_CRIM, w.getX() + Math.cos(a) * 0.9, w.getY() + 1.1, w.getZ() + Math.sin(a) * 0.9, 1, 0, 0, 0, 0);
					}
					sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.2, w.getZ(), 2, 0.4, 0.4, 0.4, 0.02);
				}
				// Charge regeneration
				int ch = score(s, w, "bm.cx_ch");
				if (ch < 100) setScore(s, w, "bm.cx_ch", Math.min(100, ch + (ps.overdrive ? 8 : 4)));
			}

			// Combat: Entropy Fracture bouncing crystal shard!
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

			// Sitting idle cycle (sleep -_- with occasional mischievous >:D peek)
			if (w.isOrderedToSit() && ps.tick % 100 == 0) {
				String nextF = ps.face.equals("sleep") ? "grin" : "sleep";
				ps.face = nextF;
				updateFaceModel(sl, ps.parts, nextF);
			}

			// Reset temporary expression face
			if (ps.faceTimer > 0 && --ps.faceTimer == 0 && !w.isOrderedToSit()) {
				ps.face = ps.overdrive ? "overdrive" : (ps.shiny ? "shiny" : "grin");
				updateFaceModel(sl, ps.parts, ps.face);
			}

			// Ambient subtle particles
			if (ps.tick % 8 == 0) {
				sl.sendParticles(ps.overdrive ? DUST_CRIM : ps.shiny ? DUST_CYAN : DUST_MAG, w.getX(), w.getY() + (w.isOrderedToSit() ? 0.6 : 1.15), w.getZ(), 2, 0.35, 0.35, 0.35, 0.01);
			}
		}
	}

	private static void fireEntropyFracture(ServerLevel sl, Wolf w, PetState ps, ServerPlayer owner, LivingEntity primary) {
		Vec3 from = w.position().add(0, 1.2, 0);
		List<LivingEntity> chain = new ArrayList<>();
		chain.add(primary);
		// Rebound up to 2 extra foes within 6 blocks!
		LivingEntity prev = primary;
		for (int hop = 0; hop < 2; hop++) {
			LivingEntity next = null; double best = 36.0;
			for (LivingEntity cand : sl.getEntitiesOfClass(LivingEntity.class, prev.getBoundingBox().inflate(6), x -> validFoe(x, owner) && !chain.contains(x))) {
				double d2 = cand.distanceToSqr(prev);
				if (d2 < best) { best = d2; next = cand; }
			}
			if (next == null) break;
			chain.add(next);
			prev = next;
		}
		DustParticleOptions beamCol = ps.overdrive ? DUST_CRIM : ps.shiny ? DUST_CYAN : DUST_MAG;
		Vec3 cur = from;
		float dmg = ps.overdrive ? 10.0f : 7.0f;
		for (LivingEntity victim : chain) {
			Vec3 to = victim.position().add(0, victim.getBbHeight() * 0.55, 0);
			drawBeam(sl, cur, to, beamCol, 10);
			victim.hurtServer(sl, sl.damageSources().indirectMagic(owner, owner), dmg);
			applyChaosDebuff(victim);
			cur = to;
			dmg *= 0.8f;
		}
		playGlitchChime(sl, from, ps.overdrive ? 1.45f : 1.2f);
		ps.face = "angry"; ps.faceTimer = 25;
		updateFaceModel(sl, ps.parts, "angry");
		// Spawn a detonatable Unstable Crystal next to the primary target (35% chance or every 2nd shot)
		if (ps.specialCd <= 0) {
			ps.specialCd = 100;
			spawnCrystal(sl, primary.position().add(randOff(1.4), 0.7, randOff(1.4)), owner.getUUID(), false, 160);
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

	// ================================================================ PHASE RIFT MOBILITY
	private static void triggerPhaseRift(ServerPlayer p, Wolf w) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		long now = sl.getGameTime();
		long last = RIFT_CD.getOrDefault(p.getUUID(), -9999L);
		if (now - last < 240) {
			int rem = (int) ((240 - (now - last) + 19) / 20);
			p.sendOverlayMessage(Component.literal("Phase Rift recharging (" + rem + "s)").withStyle(s -> s.withColor(0xA090B0)));
			return;
		}
		RIFT_CD.put(p.getUUID(), now);
		Vec3 start = p.position();
		Vec3 dir = p.getLookAngle().normalize();
		Vec3 dest = start;
		for (int step = 1; step <= 8; step++) {
			Vec3 cand = start.add(dir.scale(step));
			BlockPos bp = BlockPos.containing(cand);
			if (sl.getBlockState(bp).isAir() && sl.getBlockState(bp.above()).isAir()) dest = cand;
			else break;
		}
		// Shockwave at departure & arrival
		riftBurst(sl, start, p);
		p.teleportTo(sl, dest.x, dest.y, dest.z, Set.of(), p.getYRot(), p.getXRot(), false);
		p.resetFallDistance();
		riftBurst(sl, dest, p);
		p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 30, 3, false, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.SPEED, 60, 1, false, false, true));
		sl.playSound(null, p.blockPosition(), SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.9f, 1.35f);
		playGlitchChime(sl, dest, 1.5f);
		p.sendOverlayMessage(Component.literal("◈ Phase Rift! ◈").withStyle(s -> s.withColor(0x70E8FF).withBold(true)));
	}

	private static void riftBurst(ServerLevel sl, Vec3 at, ServerPlayer owner) {
		sl.sendParticles(DUST_MAG, at.x, at.y + 1.0, at.z, 26, 1.1, 0.7, 1.1, 0.06);
		sl.sendParticles(DUST_CYAN, at.x, at.y + 1.0, at.z, 18, 0.9, 0.6, 0.9, 0.05);
		for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 6, 4, 6), e -> validFoe(e, owner))) {
			foe.hurtServer(sl, sl.damageSources().indirectMagic(owner, owner), 10.0f);
			applyChaosDebuff(foe);
		}
	}

	// ================================================================ UNSTABLE CRYSTALS
	private static void spawnCrystal(ServerLevel sl, Vec3 pos, UUID owner, boolean hostile, int life) {
		Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
		if (d == null) return;
		d.setPos(pos.x, pos.y, pos.z);
		d.setItemTransform(ItemDisplayContext.FIXED);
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
			d.setYRot((d.getYRot() + 9f) % 360f);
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
			sl.sendParticles(DUST_CRIM, at.x, at.y, at.z, 32, 1.4, 1.0, 1.4, 0.08);
			sl.sendParticles(DUST_CYAN, at.x, at.y, at.z, 22, 1.2, 0.8, 1.2, 0.06);
			sl.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.55f);
			if (c.hostile) {
				// Shattering a boss crystal blasts the boss back for 25 bonus stagger damage!
				for (UUID bu : BOSSES.keySet()) {
					if (sl.getEntity(bu) instanceof Husk boss && boss.isAlive() && boss.distanceToSqr(at) <= 24 * 24) {
						drawBeam(sl, at, boss.position().add(0, 1.0, 0), DUST_CYAN, 16);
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

	// ================================================================ DUOS (ALL 4 EVERYONE-PARTNERS + GOC ULTIMATE!)
	private static void checkDuos(MinecraftServer s, ServerLevel sl, Wolf w, PetState ps, ServerPlayer owner) {
		List<TamableAnimal> allies = sl.getEntitiesOfClass(TamableAnimal.class, w.getBoundingBox().inflate(12),
			e -> e != w && e.isAlive() && e.getOwner() == owner && Followers.isPackFollower(e));
		if (allies.isEmpty()) return;

		// 1. Creation & Collapse Duo Ultimate with The Gem of Creativity (when fighting 2+ foes!)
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
			// Out of combat: occasional Creation & Collapse rival-sibling banter scene!
			if (foes.isEmpty() && ThreadLocalRandom.current().nextInt(12) == 0 && !SCENES.containsKey(owner.getUUID())) {
				startCreationCollapseScene(owner, w, goc);
				ps.duoCd = 1800;
				return;
			}
		}
		// 2. Everyone-partner Duos (Bender, Capshun, Henry, Nia)
		int roll = ThreadLocalRandom.current().nextInt(16);
		if (roll != 0) return;
		if (bender != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0, true, false, true));
			sl.sendParticles(DUST_GOLD, bender.getX(), bender.getY() + 0.9, bender.getZ(), 12, 0.4, 0.4, 0.4, 0.02);
			sayDuo(owner, "Good Boy, Bad Omen", "Bender tries to fetch one of Chaos's floating obsidian shards — both zoom off sparking with Speed II & Strength!");
		} else if (capshun != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 300, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 1, true, false, true));
			sayDuo(owner, "Unreliable Narrator", "Mr. Capshun: \"And then our hero— [ERR: SCRIPT HIJACKED >:D] —wait, give my pencil back!\"");
		} else if (henry != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, true));
			sayDuo(owner, "Nine Lives, Zero Rules", "Henry bats at Chaos's spinning gyro ring like a laser pointer, scattering neon sparks everywhere!");
		} else if (nia != null) {
			ps.duoCd = 900;
			owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 1, true, false, true));
			ps.face = "happy"; ps.faceTimer = 80; updateFaceModel(sl, ps.parts, "happy");
			sayDuo(owner, "Static & Purr", "Nia curls up against Chaos's warm core; Chaos reluctantly switches to ^_^ and radiates a soothing ward.");
		}
	}

	private static void triggerPrismaticSingularity(MinecraftServer s, ServerLevel sl, Wolf chaos, TamableAnimal goc, ServerPlayer owner, List<LivingEntity> foes) {
		setScore(s, chaos, "bm.cx_ch", 0);
		Vec3 center = foes.get(0).position().add(0, 1.0, 0);
		// Dread vortex pull!
		for (LivingEntity f : foes) {
			if (f.position().distanceToSqr(center) <= 9 * 9) {
				Vec3 pull = center.subtract(f.position()).scale(0.65);
				f.setPos(f.getX() + pull.x, f.getY() + 0.35, f.getZ() + pull.z);
			}
		}
		// 5 cascading rainbow + void beams from GoC & Chaos into the singularity!
		int[] cols = { 0xFF3060, 0xFFB020, 0x50F080, 0x40D8FF, 0xD848FF };
		for (int i = 0; i < 5; i++) {
			Vec3 src = (i % 2 == 0 ? goc : chaos).position().add(0, 1.3, 0);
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
						.append(Component.literal("♪ (sketches a neat little smiling rainbow star in mid-air :D) ♪").withStyle(st -> st.withColor(0xD8FFE8).withItalic(true))));
					sc.nextTick = globalTick + 45;
				}
				case 1 -> {
					playGlitchChime(sl, chaos.position(), 1.35f);
					drawBeam(sl, chaos.position().add(0, 1.2, 0), ge.position().add(0, 1.3, 0), DUST_CRIM, 10);
					if (ps != null) { ps.face = "grin"; ps.faceTimer = 60; updateFaceModel(sl, ps.parts, "grin"); }
					p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(COLOR).withBold(true))
						.append(Component.literal("*bzzzt!* (immediately gives the star obsidian spikes, laser eyes, and flips it upside-down >:D)").withStyle(st -> st.withColor(0xF8D0FF).withItalic(true))));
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
					sl.sendParticles(ParticleTypes.FIREWORK, (chaos.getX() + ge.getX()) / 2, chaos.getY() + 1.5, (chaos.getZ() + ge.getZ()) / 2, 16, 0.5, 0.5, 0.5, 0.08);
					if (ps != null) { ps.face = "happy"; ps.faceTimer = 50; updateFaceModel(sl, ps.parts, "happy"); }
					p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(COLOR).withBold(true))
						.append(Component.literal("\"...okay, the sunglasses stay. ^_^\"  [Creation & Collapse +20 Chaos Charge]").withStyle(st -> st.withColor(0xF8D0FF).withItalic(true))));
					setScore(s, chaos, "bm.cx_ch", Math.min(100, score(s, chaos, "bm.cx_ch") + 20));
					it.remove();
				}
			}
		}
	}

	// ================================================================ CHAOS TRANSMUTATION (DAILY UTILITY)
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
			sayChaos(p, "Chaos Transmutation is spent for today (3/3). Resets at dawn!");
			return;
		}
		ItemStack input = p.getOffhandItem();
		if (input.isEmpty() || bmId(input) != null) input = p.getMainHandItem();
		if (input.isEmpty() || bmId(input) != null) {
			sayChaos(p, "Hold any non-Black-Market item in your offhand (or main hand) to transmute! (" + (3 - used) + "/3 left today)");
			return;
		}
		input.shrink(1);
		setScore(s, p, "bm.cx_tcnt", used + 1);
		int roll = ThreadLocalRandom.current().nextInt(100);
		ItemStack out;
		String label;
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
		sayChaos(p, "[ERR] matter_table corrupted → produced " + label + "! (" + (2 - used) + "/3 left today) >:D");
	}

	// ================================================================ ITEM FRAME GIMMICK, ARMOR STAND STATUE, DISPLAY CASE, DOLLS
	private static void triggerFrameGimmick(ServerPlayer p, ItemFrame frame) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		MinecraftServer s = sl.getServer();
		long now = sl.getGameTime();
		if (now - FRAME_CD.getOrDefault(frame.getUUID(), -999L) < 100) return;
		FRAME_CD.put(frame.getUUID(), now);
		Vec3 at = frame.position();
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 22, 0.5, 0.5, 0.5, 0.04);
		sl.sendParticles(DUST_CYAN, at.x, at.y, at.z, 12, 0.4, 0.4, 0.4, 0.03);
		playGlitchChime(sl, at, 1.35f);
		for (ServerPlayer q : sl.players()) {
			if (q.distanceToSqr(at) <= 12 * 12) {
				q.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, true));
				q.addEffect(new MobEffectInstance(MobEffects.SPEED, 400, 1, true, false, true));
				q.addEffect(new MobEffectInstance(MobEffects.HASTE, 400, 0, true, false, true));
				q.removeEffect(MobEffects.DARKNESS);
			}
		}
		int day = (int) (sl.getGameTime() / 24000L);
		if (isDreadNight(s) && score(s, p, "bm.cx_fday") != day) {
			setScore(s, p, "bm.cx_fday", day);
			ItemEntity drop = new ItemEntity(sl, at.x, at.y - 0.3, at.z, new ItemStack(Items.DIAMOND, 2));
			sl.addFreshEntity(drop);
			sayChaos(p, "(the framed Dread Prism glitches violently and drops 2 Diamonds at its foot! >:D)");
		} else {
			sayChaos(p, "(the framed Dread Prism chimes in reverse — Speed II, Haste & Dread Ward!)");
		}
	}

	private static void toggleArmorStandStatue(ServerPlayer p, ArmorStand stand, ItemStack held) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		if (stand.entityTags().contains("bm.cx_has_statue")) {
			clearStatue(sl, stand);
			sayChaos(p, "Removed The Gem of Chaos statue from the armor stand.");
			return;
		}
		stand.addTag("bm.cx_has_statue");
		stand.setInvisible(true);
		MinecraftServer s = sl.getServer();
		int look = score(s, p, "bm.cx_look");
		boolean over = score(s, p, "bm.cx_over_force") >= 1;
		boolean shiny = score(s, p, "bm.cx_shiny") >= 1;
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
			if (d == null) continue;
			d.setPos(stand.getX(), stand.getY() + 1.25, stand.getZ());
			d.setYRot(stand.getYRot()); d.setXRot(0f);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.addTag("bm.cxp_part");
			d.addTag("bm.cxp_" + role);
			d.addTag("bm.cxp_statue");
			d.addTag("bm.cxst_" + stand.getUUID());
			setDisplayItem(d, modelForRole(role, look, over, shiny, over ? "overdrive" : shiny ? "shiny" : "grin"));
			sl.addFreshEntity(d);
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		sl.sendParticles(DUST_MAG, stand.getX(), stand.getY() + 1.2, stand.getZ(), 18, 0.4, 0.4, 0.4, 0.03);
		playGlitchChime(sl, stand.position(), 1.15f);
		sayChaos(p, "Placed static Gem of Chaos statue on Armor Stand! (Punch stand to reclaim.)");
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
		fig.addTag("bm.dcmspin"); // Auto-rotates cleanly via Cases.java!
		fig.addTag("bm.cxfig");
		setDisplayItem(fig, "bm:cx_figurine");
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.45f, 0.45f, 0.45f), new org.joml.Quaternionf());
		((net.blackmarket.companion.mixin.DisplayAccess) fig).bm$setTransformation(tr);
		sl.addFreshEntity(fig);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.02);
		playGlitchChime(sl, at, 1.4f);
		sayChaos(p, "Placed The Gem of Chaos figurine in the Display Case!");
	}

	private static void spawnPlacedDoll(ServerLevel sl, Vec3 pos, float yaw, boolean gold) {
		Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
		if (d == null) return;
		d.setPos(pos.x, pos.y + 0.32, pos.z);
		d.setYRot(yaw); d.setXRot(0f);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.addTag("bm.cxdoll");
		if (gold) d.addTag("bm.cxgdoll");
		setDisplayItem(d, gold ? "bm:gdoll_chaos" : "bm:doll_chaos");
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.62f, 0.62f, 0.62f), new org.joml.Quaternionf());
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
		boolean dread = isDreadNight(s);
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel sl)) continue;
			// Framed prism ambient pulse & Dread Night room ward
			for (ItemFrame f : sl.getEntitiesOfClass(ItemFrame.class, p.getBoundingBox().inflate(14), fr -> "chaos_prism".equals(bmId(fr.getItem())))) {
				sl.sendParticles(dread ? DUST_CRIM : DUST_MAG, f.getX(), f.getY(), f.getZ(), 2, 0.25, 0.25, 0.25, 0.01);
				if (dread && p.distanceToSqr(f) <= 10 * 10) {
					p.removeEffect(MobEffects.DARKNESS);
					p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 240, 0, true, false, false));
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

	// ================================================================ INTERACTIVE FOLLOWER MENU (Codes 9960..9970)
	public static void openMenu(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		boolean out = isOut(p);
		Wolf w = findOwnPet(p);
		boolean sitting = w != null && w.isOrderedToSit();
		int look = Math.max(0, Math.min(LOOK_NAMES.length - 1, score(s, p, "bm.cx_look")));
		boolean auraOwn = score(s, p, "bm.cx_aura_own") >= 1;
		boolean auraOn = auraOwn && score(s, p, "bm.cx_aura") >= 1;
		boolean shinyOwn = score(s, p, "bm.cx_shiny_own") >= 1;
		boolean shinyOn = shinyOwn && score(s, p, "bm.cx_shiny") >= 1;
		boolean overForce = score(s, p, "bm.cx_over_force") >= 1;
		boolean raidOn = score(s, p, "bm.cx_raid") >= 1;
		int day = (int) (p.level().getGameTime() / 24000L);
		int left = score(s, p, "bm.cx_tday") == day ? Math.max(0, 3 - score(s, p, "bm.cx_tcnt")) : 3;

		String snbt = "{type:\"minecraft:multi_action\","
			+ "title:[{text:\"The Gem of Chaos\",color:\"#d848ff\",italic:false,bold:true},{text:\"  ·  Follower #65\",color:\"gray\",italic:false,bold:false}],"
			+ "body:["
			+ "{type:\"minecraft:plain_message\",contents:[{text:\"The Dread-corrupted antithesis of Creativity. Thrives on Dread Nights.\",color:\"#d8b8e8\",italic:true}],width:320},"
			+ "{type:\"minecraft:plain_message\",contents:[{text:\"Look: \",color:\"gray\",italic:false},{text:\"" + LOOK_NAMES[look] + "\",color:\"#ff60b0\",italic:false,bold:true}"
			+ ",{text:\"   ·   Transmute: \",color:\"gray\",italic:false},{text:\"" + left + "/3 today\",color:\"#70e8ff\",italic:false,bold:true}],width:320}"
			+ "],actions:["
			+ btn(out ? (sitting ? "Stand Up" : "Sit Down") : "Call The Gem of Chaos", "#d848ff", "Summon, sit, or stand", 9961) + ","
			+ btn("Chaos Transmutation (" + left + "/3)", "#70e8ff", "Hold any vanilla item in offhand/hand to transmute into chaotic loot!", 9962) + ","
			+ btn("Cosmetic: " + LOOK_NAMES[look], "#ff80c8", "Cycle 6 persisted crystal looks (Obsidian, Crimson, Void, Gilded, Diamond, Netherite)", 9963) + ","
			+ btn(auraOwn ? ("Singularity Aura: " + (auraOn ? "ON" : "OFF")) : "Buy Singularity Aura (10 DT)", "#ffd060", "Rare Dread vortex particle aura", 9964) + ","
			+ btn(shinyOwn ? ("Shiny Paradox: " + (shinyOn ? "ON" : "OFF")) : "Shiny Paradox (Locked · 1/25)", "#60f0ff", "Rare White-Gold & Cyan Glitch palette", 9965) + ","
			+ btn("Dread Overdrive: " + (overForce ? "ALWAYS" : "AUTO"), "#ff3868", "Auto activates on Dread Nights, or force Overdrive anytime", 9966) + ","
			+ btn("Claim Chibi Doll & Raid Contract", "#a8e070", "Raid Crew: " + (raidOn ? "Signed" : "Unsigned") + " · Also gives Cecil's Chibi Doll", 9967) + ","
			+ btn("Send Home", "#c86070", "Dismiss The Gem of Chaos", 9968)
			+ "],columns:2,exit_action:{label:\"Close\"},pause:false,after_action:\"close\"}";

		var src = s.createCommandSourceStack().withSuppressedOutput();
		s.getCommands().performPrefixedCommand(src, "dialog show " + p.getStringUUID() + " " + snbt);
	}

	private static String btn(String label, String color, String tip, int code) {
		return "{label:[{text:\"" + label.replace("\"", "'") + "\",color:\"" + color + "\",italic:false,bold:true}],"
			+ "tooltip:{text:\"" + tip.replace("\"", "'") + "\",color:\"gray\",italic:false},"
			+ "width:185,action:{type:\"minecraft:run_command\",command:\"/trigger bm.act set " + code + "\"}}";
	}

	/** Handles menu trigger codes 9960..9970 from Ui.trigger() / Ui.wheel() cleanly without chat spam. */
	public static boolean handleAction(MinecraftServer s, ServerPlayer p, int code) {
		if (code < 9960 || code > 9970) return false;
		switch (code) {
			case 9960 -> { // Partner Wheel Call / Send Home toggle
				if (isOut(p)) dismissPet(p, findOwnPet(p), true);
				else summonPet(p);
			}
			case 9969 -> openMenu(p); // Partner Wheel right-click / Menu button
			case 9961 -> {
				Wolf w = findOwnPet(p);
				if (w == null) summonPet(p);
				else toggleSit(p, w);
			}
			case 9962 -> transmute(p);
			case 9963 -> {
				int next = (score(s, p, "bm.cx_look") + 1) % LOOK_NAMES.length;
				setScore(s, p, "bm.cx_look", next);
				refreshPetAppearance(s, p);
				sayChaos(p, "Cosmetic look set to: " + LOOK_NAMES[next]);
				openMenu(p);
			}
			case 9964 -> {
				if (score(s, p, "bm.cx_aura_own") >= 1) {
					int on = score(s, p, "bm.cx_aura") >= 1 ? 0 : 1;
					setScore(s, p, "bm.cx_aura", on);
					sayChaos(p, "Singularity Aura: " + (on == 1 ? "ON" : "OFF"));
					openMenu(p);
				} else {
					// Buy rare Singularity Aura for 10 Dread Tokens via Vesper's exact payment function!
					var src = s.createCommandSourceStack().withSuppressedOutput();
					s.getCommands().performPrefixedCommand(src, "scoreboard players set #need bm.pay 10");
					s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s if function bm:p177/pay run scoreboard players set @s bm.cx_aura_own 1");
					if (score(s, p, "bm.cx_aura_own") >= 1) {
						setScore(s, p, "bm.cx_aura", 1);
						sayChaos(p, "✦ Unlocked & equipped rare Singularity Aura! ✦");
						openMenu(p);
					} else {
						p.sendOverlayMessage(Component.literal("You need 10 Dread Tokens (pockets or Rat Bank) for the Singularity Aura.").withStyle(x -> x.withColor(0xFF5570)));
					}
				}
			}
			case 9965 -> {
				if (score(s, p, "bm.cx_shiny_own") < 1) {
					sayChaos(p, "Shiny Clean Paradox hasn't appeared yet (1 in 25 chance on summon!).");
				} else {
					int on = score(s, p, "bm.cx_shiny") >= 1 ? 0 : 1;
					setScore(s, p, "bm.cx_shiny", on);
					refreshPetAppearance(s, p);
					sayChaos(p, "Shiny Clean Paradox: " + (on == 1 ? "ON" : "OFF"));
					openMenu(p);
				}
			}
			case 9966 -> {
				int on = score(s, p, "bm.cx_over_force") >= 1 ? 0 : 1;
				setScore(s, p, "bm.cx_over_force", on);
				refreshPetAppearance(s, p);
				sayChaos(p, "Dread Overdrive: " + (on == 1 ? "ALWAYS ON" : "AUTO (Dread Nights)"));
				openMenu(p);
			}
			case 9967 -> {
				if (score(s, p, "bm.cx_raid") < 1) { setScore(s, p, "bm.cx_raid", 1); sayChaos(p, "Raid Contract signed for Gutter Vault raids!"); }
				if (!hasItem(p, "doll_chaos")) give(p, makeDoll());
				if (!hasItem(p, "chaos_prism")) give(p, makePrism());
				sayChaos(p, "Claimed Chibi Gem of Chaos Doll & ensured Fractured Dread Prism!");
			}
			case 9968 -> {
				Wolf w = findOwnPet(p);
				if (w != null) dismissPet(p, w, true);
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
		ps.look = Math.max(0, Math.min(LOOK_MODELS.length - 1, score(s, p, "bm.cx_look")));
		ps.shiny = score(s, p, "bm.cx_shiny") >= 1;
		ps.overdrive = isDreadNight(s) || score(s, p, "bm.cx_over_force") >= 1;
		ps.face = w.isOrderedToSit() ? "sleep" : (ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "grin");
		updateRigModels(sl, ps.parts, ps.look, ps.overdrive, ps.shiny, ps.face);
		for (UUID pid : ps.parts.values()) {
			Entity pe = sl.getEntity(pid);
			if (pe != null) { if (ps.overdrive) pe.addTag("bm.cxp_over"); else pe.removeTag("bm.cxp_over"); }
		}
	}

	/** Appends Follower #65 at the END of PartnersScreen / PartnerWheel lists when unlocked! */
	public static void appendPartnerRow(ServerPlayer p, net.minecraft.nbt.ListTag acts) {
		if (!ownsChaos(p)) return;
		boolean out = isOut(p);
		CompoundTag lead = new CompoundTag();
		CompoundTag lbl = new CompoundTag();
		lbl.putString("text", out ? "Send The Gem of Chaos home" : "Call The Gem of Chaos");
		lbl.putString("color", "#d848ff");
		lbl.putBoolean("italic", false);
		lead.put("label", lbl);
		CompoundTag act = new CompoundTag();
		act.putString("command", "/trigger bm.act set 9960");
		lead.put("action", act);
		CompoundTag tip = new CompoundTag();
		tip.putString("text", "Follower #65 · Dread antithesis of Creativity (works on Dread Nights!)");
		lead.put("tooltip", tip);
		acts.add(lead);

		CompoundTag menu = new CompoundTag();
		CompoundTag mlbl = new CompoundTag();
		mlbl.putString("text", "The Gem of Chaos Menu");
		mlbl.putString("color", "#ff80c8");
		mlbl.putBoolean("italic", false);
		menu.put("label", mlbl);
		CompoundTag mact = new CompoundTag();
		mact.putString("command", "/trigger bm.act set 9969");
		menu.put("action", mact);
		acts.add(menu);
	}

	// ================================================================ HELPERS & AUDIO
	private static void playGlitchChime(Level level, Vec3 at, float basePitch) {
		BlockPos bp = BlockPos.containing(at);
		level.playSound(null, bp, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 0.7f, basePitch);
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
		for (String t : e.entityTags()) if (t.equals("bm.npc") || t.equals("bm.named") || t.equals("bm.ffpet")) return false;
		return e instanceof net.minecraft.world.entity.monster.Enemy || e.entityTags().contains(BOSS_TAG)
			|| (e instanceof Mob m && m.getTarget() == owner);
	}
}
