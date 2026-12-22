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
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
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
import net.minecraft.world.entity.Interaction;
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
 * 3.5l: FOLLOWER #65 — THE GEM OF CHAOS (Original Gothic Dread Spire Architecture).
 *
 *  - Original 5-part Gothic Dread Spire rig (body, abyssal eye, broken orbiting crown, crescent-scythe crystal pinions).
 *  - Syncs animation role & state bits via Display ItemStack CustomData {cx, st} so ChaosAnim runs reliably at 60 FPS!
 *  - Native Java ServerPlayer.openDialog(MultiActionDialog) menus (collision-free trigger codes 99650..99679) -> renders
 *    directly in BmDialogScreen pixel-art UI and NEVER silently fails!
 *  - No text emojis: communicates via its shifting Abyssal Slit-Eye (calm/battle/overdrive/happy/sleep/shiny),
 *    expressive crystal posture, and haunting harmonic chimes.
 *  - Original Reliquary Amulet summon item ("Fractured Dread Reliquary" / chaos_prism): Use = Call / Call Over; Sneak+Use = Wardrobe Menu.
 *  - Unified Partner Wheel offhand-add (bm.pw64) + Take off the Pack (code 99660) + Heist Den Recruiter contract (code 8084).
 *  - Owner death cleanup + 1-second orphan model sweeper.
 */
public final class ChaosGem {
	private ChaosGem() {}

	public static final String HOST_TAG = "bm.cxpet";
	public static final String BOSS_TAG = "bm.cxboss";
	public static final int COLOR = 0xD848FF;

	// Synced client animation state bits (must match ChaosAnim.java)
	private static final int ST_SIT       = 1 << 0;
	private static final int ST_WALK      = 1 << 1;
	private static final int ST_ATK       = 1 << 2;
	private static final int ST_HAPPY     = 1 << 3;
	private static final int ST_DANCE     = 1 << 4;
	private static final int ST_OVERDRIVE = 1 << 5;
	private static final int ST_BOSS      = 1 << 6;

	// Collision-free trigger codes (99650..99679)
	public static final int CODE_MIN      = 99650;
	public static final int CODE_MAX      = 99679;
	public static final int CODE_TOGGLE   = 99650;
	public static final int CODE_WARDROBE = 99651;
	public static final int CODE_SETTINGS = 99652;
	public static final int CODE_SIT      = 99653;
	public static final int CODE_TRANSMUT = 99654;
	public static final int CODE_AURA     = 99655;
	public static final int CODE_SHINY    = 99656;
	public static final int CODE_OVERDRV  = 99657;
	public static final int CODE_QUIET    = 99658;
	public static final int CODE_DISMISS  = 99659;
	public static final int CODE_TAKEBACK = 99660;
	public static final int CODE_LOOK_0   = 99670; // 99670..99675

	private static final String[] LOOK_NAMES = {
		"Obsidian Spire", "Crimson Dread", "Abyssal Void", "Gilded Obsidian", "Frost Diamond", "Forged Netherite"
	};
	private static final int[] LOOK_COLORS = {
		0xD848FF, 0xE8345A, 0x8E62FF, 0xF2B838, 0x48DCFF, 0xB882B4
	};
	private static final String[] LOOK_SUFS = {
		"", "_crimson", "_void", "_gilded", "_diamond", "_netherite"
	};
	private static final String[] PART_ROLES = { "body", "eye", "crown", "wing_r", "wing_l" };

	private static final DustParticleOptions DUST_MAG  = new DustParticleOptions(0xD838FF, 1.3f);
	private static final DustParticleOptions DUST_CRIM = new DustParticleOptions(0xFF2458, 1.4f);
	private static final DustParticleOptions DUST_CYAN = new DustParticleOptions(0x48F0FF, 1.2f);
	private static final DustParticleOptions DUST_GOLD = new DustParticleOptions(0xFFD050, 1.2f);

	private static final String[] IDLE_QUIPS = {
		"(the Spire hums a low resonant chord)",
		"(its obsidian crown shifts with a soft amethyst chime)",
		"(the Abyssal Eye narrows, scanning the dark)",
		"(violet static crackles quietly along its pinions)",
		"(the Gem tilts its spire, listening to the wind)",
		"(a faint harmonic ripple echoes from its rift core)"
	};

	static final class PetState {
		final UUID owner;
		final UUID frameId;
		final Map<String, UUID> parts = new HashMap<>();
		int attackCd, specialCd, duoCd, chatterCd = 340, eyeTimer, atkAnimTimer, happyTimer;
		String eye = "calm";
		boolean overdrive, shiny, walking, dancing;
		int look;
		int tick;
		int lastSyncedState = -1;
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
		String eye = "battle";
		int lastSyncedState = -1;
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

	static final class Shard {
		final UUID displayId;
		final UUID sourceId;
		final UUID ownerId;
		final boolean hostile, overdrive, shiny;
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
	private static final Map<UUID, UUID> FRAME_PETS = new HashMap<>();
	private static final Map<UUID, BossState> BOSSES = new HashMap<>();
	private static final List<Crystal> CRYSTALS = new ArrayList<>();
	private static final List<Shard> SHARDS = new ArrayList<>();
	private static final Map<UUID, SceneState> SCENES = new HashMap<>();
	private static int globalTick = 0;

	// ================================================================ INIT & HOOKS
	public static void init() {
		net.blackmarket.companion.body.Present.watch(HOST_TAG, BOSS_TAG, "bm.cxp_part", "bm.cxhit", "bm.cxcrys", "bm.cxshard", "bm.cxdoll", "bm.cxfig", "bm.cxbox");
		ServerLifecycleEvents.SERVER_STARTED.register(ChaosGem::ensureObjectives);
		ServerTickEvents.END_SERVER_TICK.register(ChaosGem::tick);

		// Cleanly dismiss & discard on owner death
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			if (entity instanceof ServerPlayer p) dismissAllFor(p);
		});

		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack st = p.getMainHandItem();
			String bm = bmId(st);
			if (bm == null) return InteractionResult.PASS;
			switch (bm) {
				case "chaos_catalyst" -> { useCatalyst(p, st); return InteractionResult.SUCCESS; }
				case "chaos_prism"    -> { usePrism(p); return InteractionResult.SUCCESS; }
				case "chaos_contract" -> { useContract(p, st); return InteractionResult.SUCCESS; }
				case "dread_heart", "dread_lantern", "dread_totem", "dread_bell", "art_dreadheart", "eld_axe" -> {
					if (p.isShiftKeyDown()) tryDreadDuoCombo(p);
					return InteractionResult.PASS;
				}
				default -> { return InteractionResult.PASS; }
			}
		});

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

		UseEntityCallback.EVENT.register((player, level, hand, hitEntity, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			Entity target = boxed(hitEntity);
			ItemStack held = p.getMainHandItem();
			String bm = bmId(held);

			// 1. Clicking The Gem of Chaos follower directly (either its Wolf host OR its riding bm.cxhit click-box!)
			Wolf clickedChaos = (target instanceof Wolf w0 && w0.entityTags().contains(HOST_TAG)) ? w0
				: (target instanceof Interaction inter && inter.entityTags().contains("bm.cxhit") && inter.getVehicle() instanceof Wolf w1 && w1.entityTags().contains(HOST_TAG)) ? w1
				: null;
			if (clickedChaos != null) {
				PetState ps = PETS.get(clickedChaos.getUUID());
				if (ps != null && ps.frameId != null) {
					if (p.isShiftKeyDown()) petChaos(p, clickedChaos, ps);
					else toggleSit(p, clickedChaos);
					return InteractionResult.SUCCESS;
				}
				if (clickedChaos.getOwner() != p) {
					sayChaos(p, "(its iris narrows sharply with a warning chime)");
					return InteractionResult.SUCCESS;
				}
				if (p.isShiftKeyDown()) {
					if ("chaos_prism".equals(bm)) openWardrobe(p);
					else if (!held.isEmpty() && tryGift(p, clickedChaos, ps, held)) return InteractionResult.SUCCESS;
					else petChaos(p, clickedChaos, ps);
				} else if (!held.isEmpty() && tryGift(p, clickedChaos, ps, held)) {
					return InteractionResult.SUCCESS;
				} else {
					toggleSit(p, clickedChaos);
				}
				return InteractionResult.SUCCESS;
			}

			// 2. Unified Item Frame Trick (p68 pattern)
			if (target instanceof ItemFrame frame && "chaos_prism".equals(bmId(frame.getItem()))) {
				handleFrameClick(p, frame);
				return InteractionResult.SUCCESS;
			}

			// 3. Armor Stand Display Statue
			if (target instanceof ArmorStand stand && "chaos_prism".equals(bm)) {
				toggleArmorStandStatue(p, stand, held);
				return InteractionResult.SUCCESS;
			}

			// 4. Display Case Figurine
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

		AttackEntityCallback.EVENT.register((player, level, hand, hitEntity, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel sl)) return InteractionResult.PASS;
			Entity target = boxed(hitEntity);
			if (target instanceof ArmorStand stand && stand.entityTags().contains("bm.cx_has_statue")) {
				clearStatue(sl, stand);
				give(p, makePrism());
				return InteractionResult.PASS;
			}
			if (target instanceof Display.ItemDisplay d && d.entityTags().contains("bm.cxdoll")) {
				boolean gold = d.entityTags().contains("bm.cxgdoll");
				unbox(sl, d);
				d.discard();
				if (gold) give(p, makeGoldenDoll());
				else runAs(sl.getServer(), p, "loot give @s loot bm:items/doll_chaos");       // (the very one Cecil sells, so they stack)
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
			"bm.cx_own", "bm.pw64", "bm.cx_look", "bm.cx_wucos", "bm.cx_aura_own", "bm.cx_aura",
			"bm.cx_shiny_own", "bm.cx_shiny", "bm.cx_over_force", "bm.cx_raid",
			"bm.cx_tday", "bm.cx_tcnt", "bm.cx_ch", "bm.cx_quiet", "bm.cx_call", "bm.cx_swap"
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
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) { ensureObjectives(s); o = s.getScoreboard().getObjective(obj); }
		if (o != null) s.getScoreboard().getOrCreatePlayerScore(h, o).set(v);
	}

	public static boolean isDreadNight(MinecraftServer s) {
		Objective bm = s.getScoreboard().getObjective("bm.bm");
		if (bm == null) return false;
		var info = s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#dnight"), bm);
		return info != null && info.value() >= 1;
	}

	public static boolean onWheel(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		return s != null && score(s, p, "bm.pw64") >= 1;
	}

	/** earned, on the Rat Pack, or its Reliquary in hand */
	static boolean owns(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		return s != null && (score(s, p, "bm.cx_own") >= 1 || onWheel(p) || hasItem(p, "chaos_prism"));
	}

	public static boolean isOut(ServerPlayer p) { return findOwnPet(p) != null; }

	public static boolean ownsLook(MinecraftServer s, ServerPlayer p, int idx) {
		if (idx == 0) return true; // Default Obsidian Spire is always owned
		if (idx < 0 || idx >= LOOK_NAMES.length) return false;
		return (score(s, p, "bm.cx_wucos") & (1 << idx)) != 0;
	}

	/** Called by Life.emote() so The Gem of Chaos reacts when you wave, cheer, dance, or call! */
	public static boolean onEmote(ServerPlayer p, String emote) {
		Wolf w = findOwnPet(p);
		if (w == null || w.level() != p.level() || w.distanceTo(p) > 18 || w.isOrderedToSit()) return false;
		PetState ps = PETS.get(w.getUUID());
		if (ps == null || !(w.level() instanceof ServerLevel sl)) return false;
		switch (emote) {
			case "wave", "cheer" -> {
				ps.eye = "happy"; ps.eyeTimer = 60; ps.happyTimer = 36; ps.lastSyncedState = -1;
				sl.sendParticles(DUST_MAG, w.getX(), w.getY() + 1.4, w.getZ(), 10, 0.35, 0.35, 0.35, 0.04);
				playChaosChime(sl, w.position(), 1.45f);
			}
			case "dance" -> {
				ps.eye = "happy"; ps.eyeTimer = 180; ps.dancing = true; ps.lastSyncedState = -1;
				sl.sendParticles(ParticleTypes.NOTE, w.getX(), w.getY() + 1.5, w.getZ(), 4, 0.3, 0.2, 0.3, 0.5);
				playChaosChime(sl, w.position(), 1.55f);
			}
			case "come" -> recallPet(p, w);
			case "pose" -> {
				Vec3 look = p.getLookAngle().multiply(1, 0, 1);
				if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
				look = look.normalize();
				Vec3 right = new Vec3(-look.z, 0, look.x);
				Vec3 spot = p.position().add(right.scale(-1.45)).add(look.scale(-0.35));
				w.teleportTo(spot.x, spot.y, spot.z);
				ps.yaw = p.getYRot();
				ps.eye = "happy"; ps.eyeTimer = 160; ps.happyTimer = 160; ps.lastSyncedState = -1;
				sl.sendParticles(DUST_MAG, spot.x, spot.y + 1.4, spot.z, 14, 0.4, 0.4, 0.4, 0.04);
				sl.sendParticles(DUST_CYAN, spot.x, spot.y + 1.4, spot.z, 10, 0.4, 0.4, 0.4, 0.04);
				playChaosChime(sl, spot, 1.55f);
			}
			default -> { return false; }
		}
		return true;
	}

	/** 3.5o Gear Combo Wave 2: Sneak + Right-Click with a Dread relic/weapon beside The Gem of Chaos -> Dread Fracture Rift! */
	private static void tryDreadDuoCombo(ServerPlayer p) {
		Wolf w = findOwnPet(p);
		if (w == null || w.isOrderedToSit() || w.level() != p.level() || w.distanceTo(p) > 24) return;
		PetState ps = PETS.get(w.getUUID());
		if (ps == null || ps.duoCd > 0 || !(p.level() instanceof ServerLevel sl)) return;
		ps.duoCd = 280; // 14s cooldown
		ps.atkAnimTimer = 18;
		ps.eye = "overdrive"; ps.eyeTimer = 60; ps.lastSyncedState = -1;

		Vec3 dir = p.getLookAngle().multiply(1, 0, 1);
		if (dir.lengthSqr() < 0.01) dir = new Vec3(0, 0, 1);
		dir = dir.normalize();
		Vec3 origin = p.position().add(0, 1.1, 0);
		Vec3 center = origin.add(dir.scale(4.0));
		drawBeam(sl, origin, w.position().add(0, 1.2, 0), DUST_MAG, 12);
		for (int i = -4; i <= 4; i++) {
			sl.sendParticles(DUST_CRIM, center.x + i * 0.55, center.y, center.z + i * 0.55, 2, 0.1, 0.2, 0.1, 0);
			sl.sendParticles(DUST_CYAN, center.x + i * 0.55, center.y, center.z - i * 0.55, 2, 0.1, 0.2, 0.1, 0);
		}
		sl.sendParticles(ParticleTypes.REVERSE_PORTAL, center.x, center.y, center.z, 36, 1.4, 0.8, 1.4, 0.15);
		playChaosChime(sl, center, 1.45f);
		sl.playSound(null, BlockPos.containing(center), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.65f, 1.5f);

		for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 8.0, 4.5, 8.0), e -> validFoe(e, p))) {
			foe.hurtServer(sl, sl.damageSources().indirectMagic(p, p), 24.0f);
			Foes.glow(foe, 100);
			foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 1));
		}
		p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 120, 1, true, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.SPEED, 120, 1, true, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 100, 0, true, false, true));
		p.sendOverlayMessage(Component.literal("✦ DUO COMBO: Dread Fracture Rift! ✦").withStyle(st -> st.withColor(COLOR).withBold(true)));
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

	// ================================================================ ITEM FACTORIES (ORIGINAL RELIQUARY RELIC!)
	public static ItemStack makeCatalyst() {
		ItemStack st = new ItemStack(Items.AMETHYST_SHARD);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_catalyst");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "chaos_catalyst"));
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		st.set(DataComponents.MAX_STACK_SIZE, 1);
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ ").withStyle(s -> s.withColor(0xFFB300).withItalic(false))
			.append(Component.literal("Cracked Dread Reliquary").withStyle(s -> s.withColor(0xFF3078).withBold(true).withItalic(false)))
			.append(Component.literal(" ✦").withStyle(s -> s.withColor(0xFFB300).withItalic(false))));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("A split obsidian amulet pulsing with Dread static.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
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
		st.set(DataComponents.ITEM_NAME, Component.literal("✦ ").withStyle(s -> s.withColor(0xFFB300).withItalic(false))
			.append(Component.literal("✦ ").withStyle(s -> s.withColor(COLOR).withItalic(false)))
			.append(Component.literal("Fractured Dread Reliquary").withStyle(s -> s.withColor(COLOR).withBold(true).withItalic(false)))
			.append(Component.literal(" ✦").withStyle(s -> s.withColor(COLOR).withItalic(false)))
			.append(Component.literal(" ✦").withStyle(s -> s.withColor(0xFFB300).withItalic(false))));
		st.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("An antique obsidian pendant cradling a split shard").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
			Component.literal("of The Gem of Chaos.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
			Component.literal("Use: call the Gem (again: call it over).").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Sneak + use: its menu.").withStyle(s -> s.withColor(0x5555FF).withItalic(false)),
			Component.literal("Thrives on Dread Nights — enters Dread Overdrive.").withStyle(s -> s.withColor(0xFF55FF).withItalic(false)),
			Component.literal("✦✦✦ Tier III — Trophy goods").withStyle(s -> s.withColor(0xFFB300).withItalic(false)),
			Component.literal("Black Market goods — no questions asked").withStyle(s -> s.withColor(0x555555).withItalic(true))
		)));
		return st;
	}

	public static ItemStack makeContract() {
		ItemStack st = new ItemStack(Items.PAPER);
		CompoundTag cd = new CompoundTag(); cd.putString("bm", "chaos_contract");
		st.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		st.set(DataComponents.ITEM_MODEL, Identifier.parse("bm:chaos_contract"));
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
			Component.literal("A miniature obsidian Dread Spire with a glowing violet eye.").withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)),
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

	// ================================================================ ITEM ACTIONS
	private static void useCatalyst(ServerPlayer p, ItemStack st) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel sl)) return;
		if (sl.dimension() != Level.OVERWORLD) {
			sayChaos(p, "(the Reliquary hums faintly — it needs the Overworld sky)");
			return;
		}
		if (!isDreadNight(s)) {
			playChaosChime(sl, p.position(), 0.7f);
			p.sendOverlayMessage(Component.literal("The Cracked Reliquary trembles — shatter it during a Dread Night, when Creativity dares not enter.").withStyle(x -> x.withColor(0xFF5590)));
			return;
		}
		if (!BOSSES.isEmpty()) {
			p.sendOverlayMessage(Component.literal("A Wild Gem of Chaos is already tearing through the sky!").withStyle(x -> x.withColor(0xFF4060)));
			return;
		}
		if (!p.getAbilities().instabuild) st.shrink(1);
		spawnBoss(p);
	}

	private static void usePrism(ServerPlayer p) {
		if (p.isShiftKeyDown()) {
			openWardrobe(p);
			return;
		}
		Wolf pet = findOwnPet(p);
		if (pet != null) recallPet(p, pet);
		else summonPet(p);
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

	// ================================================================ BOSS ENCOUNTER
	public static void spawnBoss(ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		Vec3 at = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(8)).add(0, 3.0, 0);
		Husk host = createEntity(sl, "minecraft:husk");
		if (host == null) return;
		host.setPos(at.x, at.y, at.z);
		host.setNoAi(true); host.setNoGravity(true); host.setSilent(true); host.setPersistenceRequired();
		host.setCustomName(Component.literal("The Gem of Chaos").withStyle(s -> s.withColor(0xFF2870).withBold(true)));
		host.setCustomNameVisible(false);
		host.addTag(BOSS_TAG); host.addTag("bm.seen");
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
		bs.lastSyncedState = ST_BOSS;
		spawnRigParts(sl, host, bs.parts, 1.35f, 0, false, false, "battle", ST_BOSS);
		BOSSES.put(host.getUUID(), bs);

		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		sl.sendParticles(DUST_CRIM, at.x, at.y, at.z, 60, 1.8, 1.8, 1.8, 0.08);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 50, 1.6, 1.6, 1.6, 0.08);
		sl.playSound(null, BlockPos.containing(at), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 0.9f, 0.85f);
		playChaosChime(sl, at, 0.65f);
		for (ServerPlayer q : sl.players()) {
			if (q.distanceToSqr(at) <= 64 * 64) {
				bar.addPlayer(q);
				q.sendSystemMessage(Component.literal("[Black Market] ").withStyle(s -> s.withColor(0x8020A0).withBold(true))
					.append(Component.literal("Creativity cannot enter a Dread Night — an obsidian Dread Spire tears open the sky! ").withStyle(s -> s.withColor(0xD8A8D8)))
					.append(Component.literal("The Gem of Chaos awakens!").withStyle(s -> s.withColor(0xFF3080).withBold(true))));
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
				bs.bar.removeAllPlayers(); discardParts(s, bs.parts); it.remove(); refund(s, bs); continue;
			}
			if (!host.isAlive() || host.isRemoved()) {
				onBossDefeated(s, sl, host, bs); it.remove(); continue;
			}
			bs.tick++;
			if (bs.atkAnimTimer > 0) bs.atkAnimTimer--;
			int stBits = ST_BOSS | (bs.phase == 3 ? ST_OVERDRIVE : 0) | (bs.atkAnimTimer > 0 ? ST_ATK : 0);
			if (stBits != bs.lastSyncedState) {
				bs.lastSyncedState = stBits;
				syncRigItems(sl, bs.parts, 0, bs.phase == 3, false, bs.eye, stBits);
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
			if (nextPhase != bs.phase) { bs.phase = nextPhase; onBossPhaseChange(sl, host, bs); }
			ServerPlayer target = nearestPlayer(sl, host.position(), 40);
			if (target != null) {
				double ang = bs.tick * (bs.phase == 3 ? 0.05 : bs.phase == 2 ? 0.038 : 0.026);
				double rad = bs.phase == 3 ? 6.5 : 8.5;
				Vec3 next = host.position().lerp(new Vec3(target.getX() + Math.cos(ang) * rad, target.getY() + 2.6 + Math.sin(bs.tick * 0.08) * 0.7, target.getZ() + Math.sin(ang) * rad), 0.12);
				host.setPos(next.x, next.y, next.z);
				bs.yaw = Mth.approachDegrees(bs.yaw, yawToward(next, target.position()), 12f);
				host.setYRot(bs.yaw); host.setYHeadRot(bs.yaw); host.setYBodyRot(bs.yaw);

				if (--bs.attackCd <= 0) { bs.attackCd = bs.phase == 3 ? 36 : bs.phase == 2 ? 48 : 60; bossShardVolley(sl, host, bs, target); }
				if (--bs.specialCd <= 0) {
					bs.specialCd = bs.phase == 3 ? 95 : 130;
					if (bs.phase == 1) bossRiftBlink(sl, host, target);
					else if (bs.phase == 2) bossDreadSingularity(sl, host, target);
					else bossCrossRiftBarrage(sl, host, bs, target);
				}
				if (--bs.mirageCd <= 0) { bs.mirageCd = bs.phase == 3 ? 120 : 180; spawnCrystal(sl, target.position().add(randOff(4.5), 0.7, randOff(4.5)), host.getUUID(), true, 160); }
			}
			if (bs.tick % 4 == 0) {
				sl.sendParticles(bs.phase == 3 ? DUST_CRIM : DUST_MAG, host.getX(), host.getY() + 1.2, host.getZ(), 4, 0.7, 0.7, 0.7, 0.02);
				if (bs.phase == 3) sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, host.getX(), host.getY() + 1.2, host.getZ(), 2, 0.5, 0.5, 0.5, 0.02);
			}
		}
	}

	/** 3.5s: the rite ended by nobody (its chunk unloaded, the server stopped): the summoner's catalyst comes back */
	private static void refund(MinecraftServer s, BossState bs) {
		ServerPlayer p = s.getPlayerList().getPlayer(bs.summoner);
		if (p == null || p.getAbilities().instabuild) return;
		give(p, makeCatalyst());
		p.sendSystemMessage(Component.literal("The rite broke off before it was finished. Your catalyst is back.").withStyle(x -> x.withColor(COLOR)));
	}

	private static void onBossPhaseChange(ServerLevel sl, Husk host, BossState bs) {
		sl.sendParticles(ParticleTypes.EXPLOSION, host.getX(), host.getY() + 1.2, host.getZ(), 3, 1.0, 1.0, 1.0, 0.1);
		sl.sendParticles(DUST_CRIM, host.getX(), host.getY() + 1.2, host.getZ(), 55, 2.0, 1.5, 2.0, 0.1);
		playChaosChime(sl, host.position(), bs.phase == 3 ? 1.4f : 0.9f);
		sl.playSound(null, host.blockPosition(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 0.8f, 1.3f);
		if (bs.phase == 2) {
			bs.eye = "battle";
			bs.lastSyncedState = -1;
			broadcastNear(sl, host.position(), 48, "The Gem of Chaos: (its obsidian fractures split wide with violet fire!)", 0xFF48A0);
		} else if (bs.phase == 3) {
			bs.eye = "overdrive";
			bs.bar.setColor(BossEvent.BossBarColor.RED);
			bs.bar.setName(Component.literal("✦ The Gem of Chaos — DREAD OVERDRIVE ✦").withStyle(s -> s.withColor(0xFF2050).withBold(true)));
			bs.lastSyncedState = -1;
			broadcastNear(sl, host.position(), 48, "The Gem of Chaos: (DREAD OVERDRIVE — shatter its crystals to break its focus!)", 0xFF2858);
		}
	}

	private static void bossShardVolley(ServerLevel sl, Husk host, BossState bs, ServerPlayer target) {
		bs.atkAnimTimer = 14;
		int count = bs.phase == 3 ? 3 : bs.phase == 2 ? 2 : 1;
		Vec3 from = host.position().add(0, 1.35, 0);
		for (int i = 0; i < count; i++) {
			Vec3 start = from.add((i - (count - 1) / 2.0) * 0.8, 0.15, 0);
			spawnShard(sl, host.getUUID(), host.getUUID(), true, bs.phase == 3, false, start, List.of(target.getUUID()), bs.phase == 3 ? 8.0f : 6.0f);
		}
		playChaosChime(sl, from, 1.25f);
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
		bs.bar.removeAllPlayers(); discardParts(s, bs.parts);
		Vec3 at = host.position().add(0, 1.2, 0);
		sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		sl.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 70, 1.5, 1.5, 1.5, 0.15);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 60, 1.6, 1.6, 1.6, 0.1);
		sl.playSound(null, BlockPos.containing(at), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.05f);
		playChaosChime(sl, at, 1.6f);

		Set<ServerPlayer> winners = new HashSet<>();
		ServerPlayer sum = s.getPlayerList().getPlayer(bs.summoner);
		if (sum != null) winners.add(sum);
		for (ServerPlayer pl : sl.players()) if (pl.distanceToSqr(at) <= 48 * 48) winners.add(pl);
		for (ServerPlayer pl : winners) unlockFollower(s, pl, true);
	}

	public static void unlockFollower(MinecraftServer s, ServerPlayer p, boolean celebrate) {
		setScore(s, p, "bm.cx_own", 1);
		if (!hasItem(p, "chaos_prism") && score(s, p, "bm.pw64") < 1) give(p, makePrism());
		if (celebrate) {
			p.sendSystemMessage(Component.literal("[").withStyle(st -> st.withColor(0x555555))
				.append(Component.literal("Black Market").withStyle(st -> st.withColor(0xAA00AA).withBold(true)))
				.append(Component.literal("] ").withStyle(st -> st.withColor(0x555555)))
				.append(Component.literal("✦ The Gem of Chaos ✦ ").withStyle(st -> st.withColor(COLOR).withBold(true)))
				.append(Component.literal("stabilizes into the Fractured Dread Reliquary! Hold it in your offhand with your Rat Pack to add it to your Partner Wheel. (Its Raid Contract is now sold by The Recruiter in the Heist Den.)").withStyle(st -> st.withColor(0xE8D8F8))));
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

	private static void runAs(MinecraftServer s, ServerPlayer p, String cmd) {
		var src = s.createCommandSourceStack().withSuppressedOutput()
			.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER);
		s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + cmd);
	}

	private static void grantAdv(MinecraftServer s, ServerPlayer p, String id) {
		var src = s.createCommandSourceStack().withSuppressedOutput()
			.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER);
		s.getCommands().performPrefixedCommand(src, "advancement grant " + p.getScoreboardName() + " only bm:story/" + id);
	}

	private static boolean hasAdv(MinecraftServer s, ServerPlayer p, String id) {
		var adv = s.getAdvancements().get(Identifier.fromNamespaceAndPath("bm", "story/" + id));
		return adv != null && p.getAdvancements().getOrStartProgress(adv).isDone();
	}

	/** 3.5r: Enforce Overworld 3-follower cap (+ p282 "A FULL HOUSE" swap menu) & Heist Den raid rules (3 solo / 1 per player in party + Raid Contract). */
	private static boolean checkSummonAllowed(MinecraftServer s, ServerPlayer p) {
		if (!(p.level() instanceof ServerLevel sl)) return false;
		// Ensure player has a bm.pid before running datapack counters/menus
		if (score(s, p, "bm.pid") < 1) runAs(s, p, "function bm:p21/pid");

		boolean inGutter = sl.dimension().identifier().equals(Identifier.fromNamespaceAndPath("bm", "gutter"));
		if (inGutter) {
			if (!p.entityTags().contains("bm.gvp")) {
				p.sendOverlayMessage(Component.literal("The Gem of Chaos won't come here.").withStyle(st -> st.withColor(0xAAAAAA)));
				return false;
			}
			if (score(s, p, "bm.cx_raid") < 1) {
				p.sendSystemMessage(Component.literal("[").withStyle(st -> st.withColor(0x555555))
					.append(Component.literal("Heist").withStyle(st -> st.withColor(0xFFCF40).withBold(true)))
					.append(Component.literal("] ").withStyle(st -> st.withColor(0x555555)))
					.append(Component.literal("The Gem of Chaos").withStyle(st -> st.withColor(COLOR)))
					.append(Component.literal(" needs its ").withStyle(st -> st.withColor(0xAAAAAA)))
					.append(Component.literal("Raid Contract").withStyle(st -> st.withColor(0xFFCF40)))
					.append(Component.literal(" signed to come into the vault (the Recruiter in the den sells it).").withStyle(st -> st.withColor(0xAAAAAA))));
				return false;
			}
			// Heist Den raid cap: 3 followers solo, 1 follower each in a multiplayer party (exact bm:p98/count rules)
			runAs(s, p, "scoreboard players operation #me bm.pid = @s bm.pid");
			runAs(s, p, "function bm:p98/count");
			int fc = score(s, ScoreHolder.forNameOnly("#fc"), "bm.rng");
			int lim = score(s, ScoreHolder.forNameOnly("#lim"), "bm.rng");
			if (lim <= 0) lim = 1;
			if (fc >= lim) {
				p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
				p.sendOverlayMessage(Component.literal("Your crew is full - one follower each in a party, three when you raid alone. (Turn one OFF in the ledger.)")
					.withStyle(st -> st.withColor(0xFF9A5A)));
				return false;
			}
			return true;
		}

		// Overworld / Nether / End: 3-follower cap (Keeper of Bonds excluded by bm:p58/count) + "A FULL HOUSE" swap dialog!
		runAs(s, p, "function bm:p58/count");
		int fc = score(s, ScoreHolder.forNameOnly("#fc"), "bm.rng");
		if (fc >= 3) {
			p.level().playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 0.8f, 0.7f);
			p.sendOverlayMessage(Component.literal("You already have 3 followers with you. ").withStyle(st -> st.withColor(0xFF9A5A))
				.append(Component.literal("Send one home first.").withStyle(st -> st.withColor(0xAAAAAA))));
			runAs(s, p, "function bm:p282/ask/chaos");
			return false;
		}
		return true;
	}

	public static void summonPet(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel sl)) return;
		Wolf existing = findOwnPet(p);
		if (existing != null) { recallPet(p, existing); return; }
		if (!checkSummonAllowed(s, p)) return;
		setScore(s, p, "bm.cx_own", 1);

		boolean shinyNow = score(s, p, "bm.cx_shiny") >= 1;
		if (score(s, p, "bm.cx_shiny_own") < 1 && ThreadLocalRandom.current().nextInt(25) == 0) {
			setScore(s, p, "bm.cx_shiny_own", 1);
			setScore(s, p, "bm.cx_shiny", 1);
			shinyNow = true;
			p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(0x50F0FF).withBold(true))
				.append(Component.literal("(its dark spire turns pristine pearl-alabaster and ice-cyan — Shiny Paradox unlocked!)").withStyle(st -> st.withColor(0xE8FFFF).withItalic(true))));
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
		ps.eye = over ? "overdrive" : shinyNow ? "shiny" : "calm";
		int stBits = over ? ST_OVERDRIVE : 0;
		ps.lastSyncedState = stBits;
		spawnRigParts(sl, w, ps.parts, 0.78f, look, over, shinyNow, ps.eye, stBits);
		PETS.put(w.getUUID(), ps);

		sl.sendParticles(over ? DUST_CRIM : shinyNow ? DUST_CYAN : DUST_MAG, pos.x, pos.y + 1.0, pos.z, 26, 0.45, 0.55, 0.45, 0.05);
		playChaosChime(sl, pos, over ? 1.35f : 1.15f);
		sayChaos(p, over ? "(the Dread Spire blazes crimson under the Dread Moon)" : "(the Obsidian Spire rises from a violet rift beside you)");
	}

	public static void recallPet(ServerPlayer p, Wolf w) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		PetState ps = PETS.get(w.getUUID());
		Vec3 dest = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.8));
		if (w.level() != sl) { dismissPet(p, w, false); summonPet(p); return; }
		w.setOrderedToSit(false);
		w.setInSittingPose(false);
		w.teleportTo(dest.x, dest.y, dest.z);
		if (ps != null) {
			ps.eye = ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "calm";
			ps.yaw = yawToward(dest, p.position());
			ps.lastSyncedState = -1;
		}
		sl.sendParticles(DUST_MAG, dest.x, dest.y + 1.0, dest.z, 20, 0.4, 0.5, 0.4, 0.04);
		playChaosChime(sl, dest, 1.3f);
		sayChaos(p, "(the Spire slips through a hairline rift beside you)");
	}

	private static Wolf spawnHostWolf(ServerLevel sl, ServerPlayer owner, Vec3 pos, float yaw, boolean frameHome) {
		Wolf w = createEntity(sl, "minecraft:wolf");
		if (w == null) return null;
		w.setPos(pos.x, pos.y, pos.z);
		w.setYRot(yaw); w.setYHeadRot(yaw); w.setYBodyRot(yaw);
		if (owner != null) w.tame(owner);
		w.setSilent(true); w.setPersistenceRequired();
		w.setCustomName(Component.literal("The Gem of Chaos").withStyle(st -> st.withColor(COLOR).withBold(true)));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG); w.addTag("bm.seen"); w.addTag("bm.ally");
		if (frameHome) { w.addTag("bm.ffpet"); w.setOrderedToSit(true); w.setInSittingPose(true); }
		var mh = w.getAttribute(Attributes.MAX_HEALTH); if (mh != null) mh.setBaseValue(60.0);
		w.setHealth(60.0f);
		var ar = w.getAttribute(Attributes.ARMOR); if (ar != null) ar.setBaseValue(10.0);
		var spd = w.getAttribute(Attributes.MOVEMENT_SPEED); if (spd != null) spd.setBaseValue(0.36);
		var step = w.getAttribute(Attributes.STEP_HEIGHT); if (step != null) step.setBaseValue(1.2);
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
		sl.addFreshEntity(w);
		// Riding Interaction click-box covering the floating Gothic Spire so right-clicking anywhere sits/stands cleanly!
		ensureHitbox(sl, w);
		return w;
	}

	private static void ensureHitbox(ServerLevel sl, Wolf w) {
		if (!w.getPassengers().isEmpty()) return;
		Interaction hit = createEntity(sl, "minecraft:interaction");
		if (hit != null) {
			hit.setPos(w.getX(), w.getY(), w.getZ());
			hit.setWidth(1.15f);
			hit.setHeight(1.90f);
			hit.setResponse(true);
			hit.addTag("bm.cxhit");
			sl.addFreshEntity(hit);
			hit.startRiding(w, true, true);
		}
	}

	public static void dismissPet(ServerPlayer p, Wolf w, boolean msg) {
		if (w == null) return;
		PetState ps = PETS.remove(w.getUUID());
		if (ps != null && ps.frameId != null) FRAME_PETS.remove(ps.frameId);
		if (w.level() instanceof ServerLevel sl) {
			if (ps != null) discardParts(sl.getServer(), ps.parts);
			for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, w.getBoundingBox().inflate(8),
					x -> x.entityTags().contains("bm.cxp_part") && !x.entityTags().contains("bm.cxp_statue") && x.entityTags().contains("bm.cxo_" + w.getId()))) {
				d.discard();
			}
			sl.sendParticles(DUST_MAG, w.getX(), w.getY() + 1.0, w.getZ(), 18, 0.35, 0.4, 0.35, 0.04);
			playChaosChime(sl, w.position(), 0.78f);
		}
		Crew.release(w);
		for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
		w.discard();
		if (msg && p != null) sayChaos(p, "(the Spire folds into dark crystal dust and fades home)");
	}

	public static void dismissAllFor(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			PetState ps = PETS.get(u);
			if (ps == null || ps.frameId != null || !p.getUUID().equals(ps.owner)) continue;
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) dismissPet(p, w, false);
			else { discardParts(s, ps.parts); PETS.remove(u); }
		}
	}

	public static void stopping(MinecraftServer s) {
		for (UUID u : new ArrayList<>(PETS.keySet())) {
			PetState ps = PETS.get(u);
			Entity e = findEntity(s, u);
			if (e instanceof Wolf w) dismissPet(null, w, false);
			else if (ps != null) { discardParts(s, ps.parts); PETS.remove(u); }
		}
		PETS.clear(); FRAME_PETS.clear();
		for (var entry : new ArrayList<>(BOSSES.entrySet())) {
			entry.getValue().bar.removeAllPlayers();
			discardParts(s, entry.getValue().parts);
			Entity e = findEntity(s, entry.getKey());
			if (e != null) e.discard();
			refund(s, entry.getValue());
		}
		BOSSES.clear();
		for (Crystal c : CRYSTALS) { Entity e = findEntity(s, c.displayId); if (e != null) { if (e.level() instanceof ServerLevel sl) unbox(sl, e); e.discard(); } }
		CRYSTALS.clear();
		for (Shard sh : SHARDS) { Entity e = findEntity(s, sh.displayId); if (e != null) e.discard(); }
		SHARDS.clear();
	}

	private static void toggleSit(ServerPlayer p, Wolf w) {
		boolean sit = !w.isOrderedToSit();
		w.setOrderedToSit(sit); w.setInSittingPose(sit); w.getNavigation().stop();
		PetState ps = PETS.get(w.getUUID());
		if (ps != null) {
			ps.eye = sit ? "sleep" : (ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "calm");
			ps.lastSyncedState = -1;
		}
		playChaosChime(w.level(), w.position(), sit ? 0.78f : 1.25f);
		sayChaos(p, sit ? "(its pinions fold into a quiet diamond cocoon)" : "(its scythe pinions unfurl with a crisp chime)");
	}

	private static void petChaos(ServerPlayer p, Wolf w, PetState ps) {
		if (!(w.level() instanceof ServerLevel sl)) return;
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.4, w.getZ(), 5, 0.35, 0.25, 0.35, 0.02);
		playChaosChime(sl, w.position(), 1.52f);
		if (ps != null) {
			ps.eye = "happy"; ps.eyeTimer = 60; ps.happyTimer = 40;
			ps.lastSyncedState = -1;
		}
		sayChaos(p, "(its iris blossoms with bright violet starlight as it spins)");
	}

	private static boolean tryGift(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		if (!(w.level() instanceof ServerLevel sl)) return false;
		String id = BuiltInRegistries.ITEM.getKey(held.getItem()).toString();
		if (!Touch.isMineralOrOre(id)) return false;
		String itemName = held.getHoverName().getString();
		long day = sl.getDefaultClockTime() / 24000L;
		Bonds.Memo m = Bonds.of(p.getUUID(), "chaos");
		if (m.lastFedDay == day) {
			playChaosChime(sl, w.position(), 0.95f);
			sayChaos(p, "(its obsidian core hums contentedly — already fed minerals today)");
			p.sendOverlayMessage(Component.literal("Already fed The Gem of Chaos minerals today (1 meal per in-game day).").withStyle(s -> s.withColor(0xAAAAAA)));
			return true;
		}
		if (!p.getAbilities().instabuild) held.shrink(1);
		m.lastFedDay = day;
		boolean fav = Touch.isPreciousMineral(id) || held.is(Items.OBSIDIAN) || held.is(Items.CRYING_OBSIDIAN);
		int xp = fav ? 14 : 8;
		w.heal(fav ? 18f : 10f);
		m.gifts.merge(id, fav ? 3 : 1, Integer::sum);
		if (ps != null) { ps.eye = "happy"; ps.eyeTimer = 70; ps.happyTimer = 45; ps.lastSyncedState = -1; }
		sl.sendParticles(fav ? ParticleTypes.HEART : DUST_MAG, w.getX(), w.getY() + 1.3, w.getZ(), fav ? 8 : 14, 0.35, 0.3, 0.35, 0.03);
		if (fav) sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.3, w.getZ(), 6, 0.35, 0.3, 0.35, 0.02);
		playChaosChime(sl, w.position(), fav ? 1.55f : 1.25f);
		sayChaos(p, fav
			? "(the Spire draws the " + itemName + "'s luster into its rift core with a resonant chord)"
			: "(the Spire absorbs the " + itemName + " with a deep, pleased hum)");
		String lvUp = Bonds.gain(p.getUUID(), "chaos", xp);
		Bonds.touch();
		p.sendOverlayMessage(Component.literal(lvUp != null
			? "✦ Bond Up! The Gem of Chaos is now " + lvUp + "! (+" + xp + " Bond XP) ✦"
			: "✦ Fed The Gem of Chaos " + itemName + "! (+" + xp + " Bond XP) ✦")
			.withStyle(s -> s.withColor(fav ? 0xFFE066 : COLOR).withBold(fav || lvUp != null)));
		return true;
	}

	// ================================================================ 5-PART GOTHIC SPIRE RIG & SYNCED CLIENT ANIMATION DATA
	private static int roleId(String role) {
		return switch (role) {
			case "body"   -> 1;
			case "eye"    -> 2;
			case "crown"  -> 3;
			case "wing_r" -> 4;
			case "wing_l" -> 5;
			default -> 0;
		};
	}

	private static void spawnRigParts(ServerLevel sl, Entity host, Map<String, UUID> out, float scale, int look, boolean over, boolean shiny, String eye, int stateBits) {
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
			if (d == null) continue;
			d.setPos(host.getX(), host.getY() + 1.0, host.getZ());
			d.setYRot(host.getYRot()); d.setXRot(0f);
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.setPosRotInterpolationDuration(2);
			d.addTag("bm.cxp_part");
			d.addTag("bm.cxp_" + role);
			d.addTag("bm.cxo_" + host.getId());
			setSyncedDisplayItem(d, modelForRole(role, look, over, shiny, eye), roleId(role), stateBits);
			var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(scale, scale, scale), new org.joml.Quaternionf());
			((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
			sl.addFreshEntity(d);
			out.put(role, d.getUUID());
		}
	}

	private static String modelForRole(String role, int look, boolean over, boolean shiny, String eye) {
		String suf = over ? "_overdrive" : shiny ? "_shiny" : LOOK_SUFS[Math.max(0, Math.min(LOOK_SUFS.length - 1, look))];
		return switch (role) {
			case "body"   -> "bm:cx_body" + suf;
			case "eye"    -> "bm:cx_eye_" + eye;
			case "crown"  -> "bm:cx_crown" + suf;
			case "wing_r" -> "bm:cx_wing_r" + suf;
			case "wing_l" -> "bm:cx_wing_l" + suf;
			default -> "bm:cx_body";
		};
	}

	/** Sets the Display's ItemStack with BOTH item_model AND synced CustomData {cx, st} so ChaosAnim animates smoothly on the client! */
	private static void setSyncedDisplayItem(Display.ItemDisplay d, String modelId, int role, int stateBits) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(modelId));
		if (role > 0) {
			CompoundTag cd = new CompoundTag();
			cd.putInt("cx", role);
			cd.putInt("st", stateBits);
			it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		}
		d.setItemStack(it);
	}

	private static void syncRigItems(ServerLevel sl, Map<String, UUID> parts, int look, boolean over, boolean shiny, String eye, int stateBits) {
		for (String role : PART_ROLES) {
			UUID id = parts.get(role);
			if (id != null && sl.getEntity(id) instanceof Display.ItemDisplay d) {
				setSyncedDisplayItem(d, modelForRole(role, look, over, shiny, eye), roleId(role), stateBits);
			}
		}
	}

	private static void discardParts(MinecraftServer s, Map<String, UUID> parts) {
		if (s == null || parts == null) return;
		for (UUID pid : parts.values()) { Entity pe = findEntity(s, pid); if (pe != null) pe.discard(); }
	}

	public static void syncParts(ServerLevel level) {
		for (var entry : PETS.entrySet()) {
			Entity e = level.getEntity(entry.getKey());
			if (!(e instanceof Wolf w) || !w.isAlive()) continue;
			PetState ps = entry.getValue();
			double yBase = w.isOrderedToSit() ? 0.68 : 1.04;

			float targetYaw = w.getYRot();
			LivingEntity tgt = w.getTarget();
			if (tgt != null && tgt.isAlive()) targetYaw = yawToward(w.position(), tgt.position());
			else if (ps.frameId != null) {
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
			placeFiveParts(level, bs.parts, host.getX(), host.getY(), host.getZ(), 1.25, bs.yaw, 1.35 / 0.78);
		}
	}

	private static void placeFiveParts(ServerLevel level, Map<String, UUID> parts, double hx, double hy, double hz, double yBase, float yawDeg, double wingScale) {
		double rad = Math.toRadians(yawDeg);
		double fx = -Math.sin(rad), fz = Math.cos(rad);
		double lx =  Math.cos(rad), lz = Math.sin(rad);
		for (var pe : parts.entrySet()) {
			if (!(level.getEntity(pe.getValue()) instanceof Display.ItemDisplay d)) continue;
			double localL = 0, localU = yBase, localF = 0;
			if ("wing_r".equals(pe.getKey())) {
				localL = -0.14 * wingScale; localU = yBase + 0.08 * wingScale; localF = -0.14 * wingScale;
			} else if ("wing_l".equals(pe.getKey())) {
				localL =  0.14 * wingScale; localU = yBase + 0.08 * wingScale; localF = -0.14 * wingScale;
			}
			d.setPos(hx + lx * localL + fx * localF, hy + localU, hz + lz * localL + fz * localF);
			d.setYRot(yawDeg); d.setXRot(0f);
		}
	}

	// ================================================================ SERVER TICK
	private static void tick(MinecraftServer s) {
		globalTick++;
		// 3.5r: Process p282 "A FULL HOUSE" swap callbacks (bm.cx_swap = send Chaos home; bm.cx_call = summon Chaos after swap)
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (score(s, p, "bm.cx_swap") >= 1) {
				setScore(s, p, "bm.cx_swap", 0);
				dismissAllFor(p);
			}
			if (score(s, p, "bm.cx_call") >= 1) {
				setScore(s, p, "bm.cx_call", 0);
				summonPet(p);
			}
		}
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

	/** What a crash or an unloaded chunk leaves behind. (3.5s: the bodies too - a host whose state was dropped came back with its
	 *  chunk as a plain wolf called "The Gem of Chaos", or a 400-heart husk standing still; and only these entities are looked
	 *  at, through Present, not every entity in every world each second.) */
	private static void sweepOrphanParts(MinecraftServer s) {
		Set<UUID> valid = new HashSet<>();
		for (PetState ps : PETS.values()) valid.addAll(ps.parts.values());
		for (BossState bs : BOSSES.values()) valid.addAll(bs.parts.values());
		for (Crystal c : CRYSTALS) valid.add(c.displayId);
		for (Shard sh : SHARDS) valid.add(sh.displayId);
		for (Entity e : watched(HOST_TAG)) if (!PETS.containsKey(e.getUUID())) { if (e instanceof TamableAnimal t) Crew.release(t); e.discard(); }
		for (Entity e : watched(BOSS_TAG)) if (e.isAlive() && !BOSSES.containsKey(e.getUUID())) e.discard();
		for (Entity e : watched("bm.cxp_part")) if (!e.entityTags().contains("bm.cxp_statue") && !valid.contains(e.getUUID())) e.discard();
		for (Entity e : watched("bm.cxcrys")) if (!valid.contains(e.getUUID())) e.discard();
		for (Entity e : watched("bm.cxshard")) if (!valid.contains(e.getUUID())) e.discard();
		for (Entity e : watched("bm.cxhit")) if (!(e.getVehicle() instanceof Wolf w) || !PETS.containsKey(w.getUUID())) e.discard();
		// (dolls placed before 3.5s have no click box yet)
		for (Entity e : watched("bm.cxdoll")) if (!e.entityTags().contains("bm.cxboxed") && e.level() instanceof ServerLevel sl) box(sl, e, 0.36, 0.6f, 0.75f);
		for (Entity e : watched("bm.cxbox")) {
			UUID of = boxOf(e);
			if (e.tickCount > 100 && (of == null || !(e.level() instanceof ServerLevel sl) || sl.getEntity(of) == null)) e.discard();
		}
		// (a figurine whose display case is gone)
		for (Entity e : watched("bm.cxfig")) {
			UUID of = boxOf(e);
			if (e.tickCount > 100 && of != null && e.level() instanceof ServerLevel sl && sl.getEntity(of) == null) e.discard();
		}
	}

	private static List<Entity> watched(String tag) { return net.blackmarket.companion.body.Present.watched(tag); }

	private static void tickPets(MinecraftServer s) {
		if (PETS.isEmpty()) return;
		boolean dread = isDreadNight(s);
		List<ServerPlayer> across = new ArrayList<>();
		var it = PETS.entrySet().iterator();
		while (it.hasNext()) {
			var entry = it.next();
			PetState ps = entry.getValue();
			Entity e = findEntity(s, entry.getKey());
			if (!(e instanceof Wolf w) || !(w.level() instanceof ServerLevel sl) || !w.isAlive() || w.isRemoved()) {
				discardParts(s, ps.parts);
				if (ps.frameId != null) FRAME_PETS.remove(ps.frameId);
				it.remove();
				ServerPlayer left = ps.frameId != null ? null : s.getPlayerList().getPlayer(ps.owner);
				if (left != null && left.isAlive()) sayChaos(left, "(too far away to feel you any more, the Spire folds itself home)");
				continue;
			}
			ps.tick++;

			// Home Item Frame pet (p68 style)
			if (ps.frameId != null) {
				Entity fr = sl.getEntity(ps.frameId);
				if (!(fr instanceof ItemFrame frame) || !frame.isAlive() || !"chaos_prism".equals(bmId(frame.getItem())) || frame.entityTags().contains("bm.cxfr_in")) {
					discardParts(s, ps.parts); FRAME_PETS.remove(ps.frameId); w.discard(); it.remove(); continue;
				}
				if (ps.tick % 20 == 0) {
					w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
					w.removeEffect(MobEffects.GLOWING);
					ensureHitbox(sl, w);
				}
				if (ps.happyTimer > 0) ps.happyTimer--;
				if (ps.eyeTimer > 0 && --ps.eyeTimer == 0) ps.eye = w.isOrderedToSit() ? "sleep" : "calm";
				int stBits = (w.isOrderedToSit() ? ST_SIT : 0) | (ps.happyTimer > 0 ? ST_HAPPY : 0) | (ps.overdrive ? ST_OVERDRIVE : 0);
				if (stBits != ps.lastSyncedState) {
					ps.lastSyncedState = stBits;
					syncRigItems(sl, ps.parts, ps.look, ps.overdrive, ps.shiny, ps.eye, stBits);
				}
				continue;
			}

			// Active pet: dismiss cleanly if owner disconnected or died
			ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);
			if (owner == null || !owner.isAlive() || owner.isRemoved()) {
				discardParts(s, ps.parts); Crew.release(w); w.discard(); it.remove(); continue;
			}

			ps.walking = !w.isOrderedToSit() && w.getDeltaMovement().horizontalDistanceSqr() > 0.0022;
			if (ps.atkAnimTimer > 0) ps.atkAnimTimer--;
			if (ps.happyTimer > 0) ps.happyTimer--;

			// (3.5s: through a portal with you, as every follower goes; sitting, it stays where it was put)
			if (ps.tick % 20 == 0 && owner.level() != w.level() && !w.isOrderedToSit()) { across.add(owner); continue; }
			if (ps.tick % 20 == 0) {
				// 3.5r: Enforce Heist Den & Raid follower rules (outside vault / missing Raid Contract / multiplayer 1-follower cap)
				if (owner.level() instanceof ServerLevel osl && osl.dimension().identifier().equals(Identifier.fromNamespaceAndPath("bm", "gutter"))) {
					if (!owner.entityTags().contains("bm.gvp") || score(s, owner, "bm.cx_raid") < 1) {
						discardParts(s, ps.parts); Crew.release(w);
						for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
						w.discard(); it.remove();
						sayChaos(owner, "(the Spire folds away — it waits outside the Heist Den)");
						continue;
					}
					runAs(s, owner, "scoreboard players operation #me bm.pid = @s bm.pid");
					runAs(s, owner, "function bm:p98/count");
					int fc = score(s, ScoreHolder.forNameOnly("#fc"), "bm.rng");
					int lim = score(s, ScoreHolder.forNameOnly("#lim"), "bm.rng");
					if (lim > 0 && fc > lim) {
						discardParts(s, ps.parts); Crew.release(w);
						for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
						w.discard(); it.remove();
						owner.sendSystemMessage(Component.literal("[").withStyle(st -> st.withColor(0x555555))
							.append(Component.literal("Black Market").withStyle(st -> st.withColor(0xAA00AA).withBold(true)))
							.append(Component.literal("] ").withStyle(st -> st.withColor(0x555555)))
							.append(Component.literal("A party raids light - one follower each. ").withStyle(st -> st.withColor(0x9AD0FF)))
							.append(Component.literal("The Gem of Chaos heads home.").withStyle(st -> st.withColor(0xAAAAAA))));
						continue;
					}
				}
				w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false, false));
				w.removeEffect(MobEffects.GLOWING);
				ensureHitbox(sl, w);

				boolean wantOver = dread || score(s, owner, "bm.cx_over_force") >= 1;
				if (wantOver != ps.overdrive) {
					ps.overdrive = wantOver;
					ps.eye = w.isOrderedToSit() ? "sleep" : wantOver ? "overdrive" : (ps.shiny ? "shiny" : "calm");
					ps.lastSyncedState = -1;
					if (wantOver) sayChaos(owner, "(the Dread Spire ignites crimson — Dread Overdrive!)");
				}

				if (dread && owner.level() == sl && owner.distanceToSqr(w) <= 24 * 24) {
					owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
					owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 60, 0, true, false, false));
					owner.removeEffect(MobEffects.DARKNESS);
					owner.removeEffect(MobEffects.WEAKNESS);
				}

				boolean juke = !w.isOrderedToSit() && hasPlayingJukeboxNear(sl, w.blockPosition(), 10);
				if (juke != ps.dancing) {
					ps.dancing = juke;
					if (juke) ps.eye = "happy";
					else if (ps.eyeTimer <= 0) ps.eye = ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "calm";
					ps.lastSyncedState = -1;
				}
				if (ps.dancing) sl.sendParticles(ParticleTypes.NOTE, w.getX(), w.getY() + 1.55, w.getZ(), 1, 0.3, 0.2, 0.3, 0.5);

				if (score(s, owner, "bm.cx_aura_own") >= 1 && score(s, owner, "bm.cx_aura") >= 1) {
					for (int k = 0; k < 6; k++) {
						double a = (globalTick * 0.2) + k * Math.PI / 3.0;
						sl.sendParticles(k % 2 == 0 ? DUST_MAG : DUST_CRIM, w.getX() + Math.cos(a) * 0.85, w.getY() + 1.0, w.getZ() + Math.sin(a) * 0.85, 1, 0, 0, 0, 0);
					}
					sl.sendParticles(ParticleTypes.END_ROD, w.getX(), w.getY() + 1.15, w.getZ(), 2, 0.35, 0.35, 0.35, 0.02);
				}

				int ch = score(s, w, "bm.cx_ch");
				if (ch < 100) setScore(s, w, "bm.cx_ch", Math.min(100, ch + (ps.overdrive ? 8 : 4)));
			}

			if (ps.attackCd > 0) ps.attackCd--;
			if (ps.specialCd > 0) ps.specialCd--;
			LivingEntity foe = w.getTarget();
			if (foe != null && foe.isAlive() && !w.isOrderedToSit() && foe.distanceToSqr(w) <= 18 * 18 && ps.attackCd <= 0) {
				ps.attackCd = ps.overdrive ? 26 : 36;
				fireEntropyFracture(sl, w, ps, owner, foe);
			}

			if (ps.duoCd > 0) ps.duoCd--;
			if (ps.tick % 60 == 0 && !w.isOrderedToSit() && ps.duoCd <= 0 && owner.level() == sl) checkDuos(s, sl, w, ps, owner);

			if (ps.chatterCd > 0) ps.chatterCd--;
			if (ps.chatterCd <= 0 && !w.isOrderedToSit() && foe == null && owner.level() == sl && owner.distanceToSqr(w) <= 16 * 16) {
				ps.chatterCd = 600 + ThreadLocalRandom.current().nextInt(550);
				if (score(s, owner, "bm.cx_quiet") < 1 && !owner.entityTags().contains("bm.hush")) {
					sayChaos(owner, IDLE_QUIPS[ThreadLocalRandom.current().nextInt(IDLE_QUIPS.length)]);
					playChaosChime(sl, w.position(), 1.1f + ThreadLocalRandom.current().nextFloat() * 0.3f);
				}
			}

			if (ps.eyeTimer > 0 && --ps.eyeTimer == 0 && !w.isOrderedToSit() && !ps.dancing) {
				ps.eye = ps.overdrive ? "overdrive" : (ps.shiny ? "shiny" : "calm");
				ps.lastSyncedState = -1;
			}

			// Sync state bitmask & eye model whenever anything changes -> instant 60 FPS ChaosAnim transitions!
			int stBits = (w.isOrderedToSit() ? ST_SIT : 0)
				| (ps.walking ? ST_WALK : 0)
				| (ps.atkAnimTimer > 0 ? ST_ATK : 0)
				| (ps.happyTimer > 0 ? ST_HAPPY : 0)
				| (ps.dancing ? ST_DANCE : 0)
				| (ps.overdrive ? ST_OVERDRIVE : 0);
			if (stBits != ps.lastSyncedState) {
				ps.lastSyncedState = stBits;
				syncRigItems(sl, ps.parts, ps.look, ps.overdrive, ps.shiny, ps.eye, stBits);
			}

			if (ps.tick % 10 == 0) {
				sl.sendParticles(ps.overdrive ? DUST_CRIM : ps.shiny ? DUST_CYAN : DUST_MAG,
					w.getX(), w.getY() + (w.isOrderedToSit() ? 0.65 : 1.05), w.getZ(), 1, 0.32, 0.32, 0.32, 0.01);
			}
		}
		for (ServerPlayer p : across) {       // (after the walk above: calling it adds to PETS)
			dismissAllFor(p);
			summonPet(p);
		}
	}

	private static boolean hasPlayingJukeboxNear(ServerLevel sl, BlockPos c, int r) {
		for (int cx = (c.getX() - r) >> 4; cx <= (c.getX() + r) >> 4; cx++)
			for (int cz = (c.getZ() - r) >> 4; cz <= (c.getZ() + r) >> 4; cz++) {
				var ch = sl.getChunkSource().getChunkNow(cx, cz);
				if (ch == null) continue;
				for (var be : ch.getBlockEntities().values())
					if (be instanceof JukeboxBlockEntity jb && jb.getSongPlayer().isPlaying()) {
						BlockPos q = jb.getBlockPos();
						if (Math.abs(q.getX() - c.getX()) <= r && Math.abs(q.getY() - c.getY()) <= 3 && Math.abs(q.getZ() - c.getZ()) <= r) return true;
					}
			}
		return false;
	}

	// ================================================================ FLYING CRYSTAL SHARD ATTACKS
	private static void fireEntropyFracture(ServerLevel sl, Wolf w, PetState ps, ServerPlayer owner, LivingEntity primary) {
		Vec3 from = w.position().add(0, 1.15, 0);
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
		spawnShard(sl, w.getUUID(), owner.getUUID(), false, ps.overdrive, ps.shiny, from, chain, ps.overdrive ? 10.0f : 7.5f);
		playChaosChime(sl, from, ps.overdrive ? 1.45f : 1.25f);
		ps.eye = ps.overdrive ? "overdrive" : "battle"; ps.eyeTimer = 30; ps.atkAnimTimer = 16;
		ps.lastSyncedState = -1;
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
		setSyncedDisplayItem(d, over ? "bm:cx_shard_overdrive" : shiny ? "bm:cx_shard_shiny" : "bm:cx_shard", 6, 0);
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.72f, 0.72f, 0.72f), new org.joml.Quaternionf());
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
				if (de != null) de.discard(); it.remove(); continue;
			}
			LivingEntity tgt = null;
			while (sh.targetIdx < sh.targets.size()) {
				Entity te = sl.getEntity(sh.targets.get(sh.targetIdx));
				if (te instanceof LivingEntity le && le.isAlive()) { tgt = le; break; }
				sh.targetIdx++;
			}
			if (tgt == null) { d.discard(); it.remove(); continue; }
			Vec3 goal = tgt.position().add(0, tgt.getBbHeight() * 0.55, 0);
			Vec3 delta = goal.subtract(sh.pos);
			double dist = delta.length();
			double speed = sh.overdrive ? 1.35 : 1.05;
			DustParticleOptions trail = sh.overdrive ? DUST_CRIM : sh.shiny ? DUST_CYAN : DUST_MAG;

			if (dist <= speed + 0.45) {
				sh.pos = goal; d.setPos(goal.x, goal.y, goal.z);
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
				if (sh.targetIdx >= sh.targets.size()) { d.discard(); it.remove(); }
			} else {
				sh.pos = sh.pos.add(delta.normalize().scale(speed));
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
			default -> Foes.glow(le, 100);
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
		setSyncedDisplayItem(d, "bm:cx_crystal", 7, 0);
		sl.addFreshEntity(d);
		box(sl, d, 0.45, 0.9f, 0.9f);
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
				if (e != null) { if (e.level() instanceof ServerLevel sl) unbox(sl, e); e.discard(); }
				it.remove(); continue;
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
			Vec3 at = d.position(); unbox(sl, d); d.discard(); it.remove();
			sl.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 1, 0, 0, 0, 0);
			sl.sendParticles(DUST_CRIM, at.x, at.y, at.z, 28, 1.3, 0.9, 1.3, 0.07);
			sl.sendParticles(DUST_CYAN, at.x, at.y, at.z, 18, 1.1, 0.7, 1.1, 0.05);
			sl.playSound(null, BlockPos.containing(at), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 0.55f);
			if (c.hostile) {
				for (UUID bu : BOSSES.keySet()) {
					if (sl.getEntity(bu) instanceof Husk boss && boss.isAlive() && boss.distanceToSqr(at) <= 24 * 24) {
						drawBeam(sl, at, boss.position().add(0, 1.2, 0), DUST_CYAN, 16);
						Foes.spark(boss, sl, p, 25.0f);
						p.sendOverlayMessage(Component.literal("✦ Crystal Shatter — 25 stagger damage to Chaos! ✦").withStyle(s -> s.withColor(0x60F0FF).withBold(true)));
					}
				}
			} else {
				for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(at, 7, 5, 7), x -> validFoe(x, p))) {
					Foes.spark(foe, sl, p, 14.0f);
				}
			}
		}
	}

	// ================================================================ DUOS, TRIOS & BOND ACHIEVEMENTS
	private static void checkDuos(MinecraftServer s, ServerLevel sl, Wolf w, PetState ps, ServerPlayer owner) {
		List<TamableAnimal> allies = sl.getEntitiesOfClass(TamableAnimal.class, w.getBoundingBox().inflate(14),
			e -> e != w && e.isAlive() && e.getOwner() == owner && Followers.isPackFollower(e));
		if (allies.isEmpty()) return;

		TamableAnimal goc = null, bender = null, capshun = null, henry = null, nia = null,
			sovereign = null, emma = null, stalker = null, keeper = null;
		for (TamableAnimal a : allies) {
			var tg = a.entityTags();
			if (tg.contains("bm.cgpet")) goc = a;
			else if (tg.contains("bm.bvpet")) bender = a;
			else if (tg.contains("bm.mzpet")) capshun = a;
			else if (tg.contains("bm.hypet")) henry = a;
			else if (tg.contains("bm.nipet")) nia = a;
			else if (tg.contains("bm.xvpet")) sovereign = a;
			else if (tg.contains("bm.emmapet")) emma = a;
			else if (tg.contains("bm.svpet")) stalker = a;
			else if (tg.contains("bm.tkpet")) keeper = a;
		}

		// ---- TRIO BUFFS (checked first!) ----
		if (goc != null && sovereign != null) {
			boolean first = !hasAdv(s, owner, "trio_cx_spectrum");
			if (first || ThreadLocalRandom.current().nextInt(10) == 0) {
				ps.duoCd = 900;
				grantAdv(s, owner, "trio_cx_spectrum");
				grantAdv(s, owner, "pair_cx_gem");
				grantAdv(s, owner, "pair_cx_sovereign");
				owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 240, 1, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 240, 1, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 0, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 300, 1, true, false, true));
				sl.sendParticles(DUST_GOLD, sovereign.getX(), sovereign.getY() + 1.4, sovereign.getZ(), 18, 0.5, 0.5, 0.5, 0.04);
				sl.sendParticles(DUST_MAG, w.getX(), w.getY() + 1.4, w.getZ(), 18, 0.5, 0.5, 0.5, 0.04);
				sl.sendParticles(ParticleTypes.END_ROD, goc.getX(), goc.getY() + 1.4, goc.getZ(), 18, 0.5, 0.5, 0.5, 0.04);
				playChaosChime(sl, w.position(), 1.6f);
				sayDuo(owner, "The Fractured Crown (Trio)", "Creation, Chaos, and the Bound Sovereign align — prismatic flame and dread chains crown your crew!");
				return;
			}
		}
		if (sovereign != null && stalker != null) {
			boolean first = !hasAdv(s, owner, "trio_cx_dread");
			if (first || ThreadLocalRandom.current().nextInt(10) == 0) {
				ps.duoCd = 900;
				grantAdv(s, owner, "trio_cx_dread");
				grantAdv(s, owner, "pair_cx_sovereign");
				grantAdv(s, owner, "pair_cx_stalker");
				owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 240, 1, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 240, 1, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 360, 0, true, false, false));
				owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 0, true, false, true));
				for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(12), x -> validFoe(x, owner))) {
					foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 140, 1));
					Foes.glow(foe, 140);
				}
				sl.sendParticles(DUST_CRIM, w.getX(), w.getY() + 1.3, w.getZ(), 22, 0.6, 0.5, 0.6, 0.05);
				playChaosChime(sl, w.position(), 0.78f);
				sayDuo(owner, "The Dread Court (Trio)", "The Gem of Chaos, Bound Sovereign, and Stalker unite — dread chains weaken every foe around you!");
				return;
			}
		}

		// ---- DUO: THE GEM OF CHAOS + THE GEM OF CREATIVITY ----
		if (goc != null) {
			List<LivingEntity> foes = sl.getEntitiesOfClass(LivingEntity.class, w.getBoundingBox().inflate(14), x -> validFoe(x, owner));
			if (foes.size() >= 2 && score(s, w, "bm.cx_ch") >= 60) {
				grantAdv(s, owner, "pair_cx_gem");
				triggerPrismaticSingularity(s, sl, w, goc, owner, foes); ps.duoCd = 600; return;
			}
			boolean first = !hasAdv(s, owner, "pair_cx_gem");
			if (foes.isEmpty() && (first || ThreadLocalRandom.current().nextInt(12) == 0) && !SCENES.containsKey(owner.getUUID())) {
				grantAdv(s, owner, "pair_cx_gem");
				owner.addEffect(new MobEffectInstance(MobEffects.HASTE, 240, 0, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 300, 0, true, false, true));
				startCreationCollapseScene(owner, w, goc); ps.duoCd = 1200; return;
			}
			if (first) {
				grantAdv(s, owner, "pair_cx_gem");
				owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0, true, false, true));
				owner.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 0, true, false, true));
				sayDuo(owner, "Creation & Collapse", "The Gems of Creation and Chaos hum in counterpoint — prismatic sparks surge around you!");
				ps.duoCd = 800; return;
			}
		}

		// ---- DUO: THE GEM OF CHAOS + THE BOUND SOVEREIGN (DREAD SOVEREIGN) ----
		if (sovereign != null && (!hasAdv(s, owner, "pair_cx_sovereign") || ThreadLocalRandom.current().nextInt(10) == 0)) {
			ps.duoCd = 850;
			grantAdv(s, owner, "pair_cx_sovereign");
			owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 220, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
			setScore(s, w, "bm.cx_ch", Math.min(100, score(s, w, "bm.cx_ch") + 20));
			for (LivingEntity foe : sl.getEntitiesOfClass(LivingEntity.class, owner.getBoundingBox().inflate(10), x -> validFoe(x, owner))) {
				foe.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100, 0));
				Foes.glow(foe, 100);
			}
			drawBeam(sl, w.position().add(0, 1.3, 0), sovereign.position().add(0, 1.4, 0), DUST_CRIM, 12);
			sl.sendParticles(DUST_MAG, sovereign.getX(), sovereign.getY() + 1.3, sovereign.getZ(), 16, 0.5, 0.5, 0.5, 0.03);
			playChaosChime(sl, w.position(), 0.88f);
			sayDuo(owner, "Crown of the Dread Sovereign", "The Bound Sovereign's chains lock onto Chaos's obsidian crown — Strength II & Resistance surge through you!");
			return;
		}

		// ---- DUO: BENDER / CAPSHUN / HENRY / NIA / EMMA / STALKER / KEEPER ----
		// Unlock missing bond achievements promptly on the first nearby check; repeat buffs on a relaxed rhythm!
		if (bender != null && (!hasAdv(s, owner, "pair_cx_bender") || ThreadLocalRandom.current().nextInt(12) == 0)) {
			ps.duoCd = 900;
			grantAdv(s, owner, "pair_cx_bender");
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0, true, false, true));
			sl.sendParticles(DUST_GOLD, bender.getX(), bender.getY() + 0.9, bender.getZ(), 12, 0.4, 0.4, 0.4, 0.02);
			sayDuo(owner, "Good Boy, Bad Omen", "Bender leaps after one of Chaos's orbiting obsidian crown needles — both surge with Speed II & Strength!");
		} else if (capshun != null && (!hasAdv(s, owner, "pair_cx_capshun") || ThreadLocalRandom.current().nextInt(12) == 0)) {
			ps.duoCd = 900;
			grantAdv(s, owner, "pair_cx_capshun");
			owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 300, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.HASTE, 200, 1, true, false, true));
			sayDuo(owner, "Unreliable Narrator", "Mr. Capshun's sketch lines warp into violet crystal geometry as Chaos hovers over his shoulder!");
		} else if (emma != null && (!hasAdv(s, owner, "pair_cx_emma") || ThreadLocalRandom.current().nextInt(12) == 0)) {
			ps.duoCd = 900;
			grantAdv(s, owner, "pair_cx_emma");
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 220, 0, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 300, 0, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 260, 0, true, false, true));
			setScore(s, w, "bm.cx_ch", Math.min(100, score(s, w, "bm.cx_ch") + 15));
			setScore(s, emma, "bm.emc", Math.min(100, score(s, emma, "bm.emc") + 15));
			drawBeam(sl, w.position().add(0, 1.2, 0), emma.position().add(0, 1.2, 0), DUST_CYAN, 10);
			sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, emma.getX(), emma.getY() + 1.2, emma.getZ(), 10, 0.35, 0.4, 0.35, 0.02);
			sayDuo(owner, "Wraithfire & Rift", "Emma's soul flames entwine with Chaos's violet rift — both charge up while shielding you with Absorption!");
		} else if (stalker != null && (!hasAdv(s, owner, "pair_cx_stalker") || ThreadLocalRandom.current().nextInt(12) == 0)) {
			ps.duoCd = 900;
			grantAdv(s, owner, "pair_cx_stalker");
			owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 360, 0, true, false, false));
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 220, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 200, 0, true, false, true));
			if (isDreadNight(s)) owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 220, 0, true, false, true));
			sl.sendParticles(DUST_CRIM, stalker.getX(), stalker.getY() + 1.0, stalker.getZ(), 14, 0.4, 0.4, 0.4, 0.03);
			sayDuo(owner, "Children of the Dread Night", "The Stalker and Chaos move as twin shadows — granting Dread-born Night Vision, Speed II & Strength!");
		} else if (keeper != null && (!hasAdv(s, owner, "pair_cx_keeper") || ThreadLocalRandom.current().nextInt(12) == 0)) {
			ps.duoCd = 900;
			grantAdv(s, owner, "pair_cx_keeper");
			owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 180, 0, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 200, 0, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.LUCK, 260, 0, true, false, true));
			w.heal(6f);
			for (TamableAnimal a : allies) a.heal(4f);
			drawBeam(sl, w.position().add(0, 1.2, 0), keeper.position().add(0, 1.3, 0), DUST_GOLD, 12);
			sayDuo(owner, "Mended Fracture", "The Keeper of Bonds threads gold through Chaos's cracks — warming the whole crew with Regeneration!");
		} else if (henry != null && (!hasAdv(s, owner, "pair_cx_henry") || ThreadLocalRandom.current().nextInt(12) == 0)) {
			ps.duoCd = 900;
			grantAdv(s, owner, "pair_cx_henry");
			owner.addEffect(new MobEffectInstance(MobEffects.SPEED, 200, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
			sayDuo(owner, "Nine Lives, Zero Rules", "Henry bats at the floating tips of Chaos's scythe pinions, scattering bright violet sparks!");
		} else if (nia != null && (!hasAdv(s, owner, "pair_cx_nia") || ThreadLocalRandom.current().nextInt(12) == 0)) {
			ps.duoCd = 900;
			grantAdv(s, owner, "pair_cx_nia");
			owner.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 160, 1, true, false, true));
			owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 300, 0, true, false, true));
			ps.eye = "happy"; ps.eyeTimer = 80; ps.lastSyncedState = -1;
			sayDuo(owner, "Static & Purr", "Nia settles beside the warm Dread Spire; its slit-eye softens into starlight and radiates a protective ward.");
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
		playChaosChime(sl, center, 1.4f);
		for (LivingEntity f : sl.getEntitiesOfClass(LivingEntity.class, AABB.ofSize(center, 9, 6, 9), x -> validFoe(x, owner))) {
			f.hurtServer(sl, sl.damageSources().indirectMagic(owner, owner), 28.0f);
			Foes.glow(f, 100);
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
						.append(Component.literal("(sketches a bright rainbow star in mid-air: :D)").withStyle(st -> st.withColor(0xD8FFE8).withItalic(true))));
					sc.nextTick = globalTick + 45;
				}
				case 1 -> {
					playChaosChime(sl, chaos.position(), 1.35f);
					drawBeam(sl, chaos.position().add(0, 1.15, 0), ge.position().add(0, 1.2, 0), DUST_CRIM, 10);
					if (ps != null) { ps.eye = "battle"; ps.eyeTimer = 60; ps.lastSyncedState = -1; }
					p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(COLOR).withBold(true))
						.append(Component.literal("(fractures the star into spinning obsidian shards and crowns it with violet flame)").withStyle(st -> st.withColor(0xF8D0FF).withItalic(true))));
					sc.nextTick = globalTick + 50;
				}
				case 2 -> {
					sl.playSound(null, ge.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.9f, 1.2f);
					p.sendSystemMessage(Component.literal("The Gem of Creativity: ").withStyle(st -> st.withColor(0x5AE0A0).withBold(true))
						.append(Component.literal("(blinks in surprise: o_o ...then cheerfully dusts glitter over the obsidian spikes.)").withStyle(st -> st.withColor(0xD8FFE8).withItalic(true))));
					sc.nextTick = globalTick + 45;
				}
				default -> {
					playChaosChime(sl, chaos.position(), 1.55f);
					sl.sendParticles(ParticleTypes.FIREWORK, (chaos.getX() + ge.getX()) / 2, chaos.getY() + 1.4, (chaos.getZ() + ge.getZ()) / 2, 16, 0.5, 0.5, 0.5, 0.08);
					if (ps != null) { ps.eye = "happy"; ps.eyeTimer = 55; ps.happyTimer = 35; ps.lastSyncedState = -1; }
					p.sendSystemMessage(Component.literal("The Gem of Chaos: ").withStyle(st -> st.withColor(COLOR).withBold(true))
						.append(Component.literal("(its slit-eye softens into starlight — a reluctant harmonic truce)").withStyle(st -> st.withColor(0xF8D0FF).withItalic(true))));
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
		int day = (int) (sl.getDefaultClockTime() / 24000L);     // (the day everything else counts by: sleeping brings the next one)
		if (score(s, p, "bm.cx_tday") != day) { setScore(s, p, "bm.cx_tday", day); setScore(s, p, "bm.cx_tcnt", 0); }
		int used = score(s, p, "bm.cx_tcnt");
		if (used >= 3) { sayChaos(p, "(its core dims — Chaos Transmutation is spent for today, 3/3)"); return; }
		ItemStack input = p.getOffhandItem();
		if (input.isEmpty() || bmId(input) != null) input = p.getMainHandItem();
		if (input.isEmpty() || bmId(input) != null) {
			sayChaos(p, "(hold any regular item in your offhand or hand to transmute — " + (3 - used) + "/3 left)");
			return;
		}
		var box = input.get(DataComponents.CONTAINER);
		var bundle = input.get(DataComponents.BUNDLE_CONTENTS);
		if ((box != null && box.nonEmptyItems().iterator().hasNext()) || (bundle != null && !bundle.isEmpty())) {
			sayChaos(p, "(it won't touch that while there are things inside)");
			return;
		}
		input.shrink(1);
		setScore(s, p, "bm.cx_tcnt", used + 1);
		int roll = ThreadLocalRandom.current().nextInt(100);
		ItemStack out; String label;
		if (roll < 8)       { out = new ItemStack(Items.NETHERITE_SCRAP, 1); label = "Netherite Scrap"; }
		else if (roll < 20) { out = new ItemStack(Items.ENCHANTED_GOLDEN_APPLE, 1); label = "Enchanted Golden Apple"; }
		else if (roll < 42) { out = new ItemStack(Items.DIAMOND, 2 + ThreadLocalRandom.current().nextInt(3)); label = out.getCount() + "x Diamond"; }
		else if (roll < 64) { out = new ItemStack(Items.EXPERIENCE_BOTTLE, 8 + ThreadLocalRandom.current().nextInt(8)); label = out.getCount() + "x Bottle o' Enchanting"; }
		else if (roll < 84) { out = new ItemStack(Items.AMETHYST_SHARD, 6 + ThreadLocalRandom.current().nextInt(6)); label = out.getCount() + "x Amethyst Shard"; }
		else                { out = new ItemStack(Items.EMERALD, 6 + ThreadLocalRandom.current().nextInt(6)); label = out.getCount() + "x Emerald"; }
		give(p, out);
		sl.sendParticles(DUST_MAG, p.getX(), p.getY() + 1.2, p.getZ(), 24, 0.5, 0.5, 0.5, 0.08);
		sl.sendParticles(DUST_GOLD, p.getX(), p.getY() + 1.2, p.getZ(), 14, 0.4, 0.4, 0.4, 0.05);
		playChaosChime(sl, p.position(), 1.5f);
		sayChaos(p, "(the Spire fractures your offering into " + label + " — " + (2 - used) + "/3 left)");
	}

	// ================================================================ ITEM FRAME (p68), ARMOR STAND, DISPLAY CASE, DOLLS
	private static void handleFrameClick(ServerPlayer p, ItemFrame frame) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		UUID petId = FRAME_PETS.get(frame.getUUID());
		if (p.isShiftKeyDown()) {
			if (frame.entityTags().contains("bm.cxfr_in")) {
				frame.removeTag("bm.cxfr_in");
				spawnFramePet(sl, frame, p);
			} else {
				frame.addTag("bm.cxfr_in");
				if (petId != null && sl.getEntity(petId) instanceof Wolf w) dismissPet(null, w, false);
				FRAME_PETS.remove(frame.getUUID());
				p.sendOverlayMessage(Component.literal("The Gem of Chaos slips back into its frame.").withStyle(x -> x.withColor(COLOR)));
			}
			playChaosChime(sl, frame.position(), 1.15f);
		} else {
			if (petId != null && sl.getEntity(petId) instanceof Wolf w) toggleSit(p, w);
			else openWardrobe(p);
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
		ps.look = look; ps.shiny = shiny; ps.overdrive = over; ps.eye = "calm";
		int stBits = over ? ST_OVERDRIVE : 0;
		ps.lastSyncedState = stBits;
		spawnRigParts(sl, w, ps.parts, 0.78f, look, over, shiny, ps.eye, stBits);
		PETS.put(w.getUUID(), ps);
		FRAME_PETS.put(frame.getUUID(), w.getUUID());
		sl.sendParticles(DUST_MAG, at.x, at.y + 0.9, at.z, 18, 0.35, 0.4, 0.35, 0.04);
		playChaosChime(sl, at, 1.25f);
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
			clearStatue(sl, stand); give(p, makePrism()); sayChaos(p, "(the statue comes down, and its Reliquary is back with you)"); return;
		}
		stand.addTag("bm.cx_has_statue"); stand.setInvisible(true);
		MinecraftServer s = sl.getServer();
		int look = Math.max(0, Math.min(LOOK_SUFS.length - 1, score(s, p, "bm.cx_look")));
		boolean over = score(s, p, "bm.cx_over_force") >= 1;
		boolean shiny = score(s, p, "bm.cx_shiny") >= 1;
		Map<String, UUID> sp = new HashMap<>();
		for (String role : PART_ROLES) {
			Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
			if (d == null) continue;
			d.setItemTransform(ItemDisplayContext.FIXED);
			d.addTag("bm.cxp_part"); d.addTag("bm.cxp_" + role); d.addTag("bm.cxp_statue"); d.addTag("bm.cxst_" + stand.getUUID());
			// role=0 so statues stay completely static!
			setSyncedDisplayItem(d, modelForRole(role, look, over, shiny, over ? "overdrive" : shiny ? "shiny" : "calm"), 0, 0);
			var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.78f, 0.78f, 0.78f), new org.joml.Quaternionf());
			((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
			sl.addFreshEntity(d);
			sp.put(role, d.getUUID());
		}
		placeFiveParts(sl, sp, stand.getX(), stand.getY(), stand.getZ(), 1.04, stand.getYRot(), 1.0);
		if (!p.getAbilities().instabuild) held.shrink(1);
		sl.sendParticles(DUST_MAG, stand.getX(), stand.getY() + 1.0, stand.getZ(), 18, 0.4, 0.4, 0.4, 0.03);
		playChaosChime(sl, stand.position(), 1.15f);
		sayChaos(p, "(placed static Gem of Chaos display on the Armor Stand — punch stand to reclaim)");
	}

	private static void clearStatue(ServerLevel sl, ArmorStand stand) {
		stand.removeTag("bm.cx_has_statue"); stand.setInvisible(false);
		String key = "bm.cxst_" + stand.getUUID();
		for (Display.ItemDisplay d : sl.getEntitiesOfClass(Display.ItemDisplay.class, stand.getBoundingBox().inflate(4), e -> e.entityTags().contains(key))) d.discard();
	}

	private static void placeDisplayCaseFigurine(ServerPlayer p, Entity caseEntity, ItemStack held) {
		if (!(p.level() instanceof ServerLevel sl)) return;
		Vec3 at = caseEntity.position().add(0, 0.45, 0);
		var there = sl.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(at, at).inflate(0.4), e -> e.entityTags().contains("bm.cxfig"));
		if (!there.isEmpty()) {          // (3.5s: a second click takes it off - they used to pile up, and never came out)
			there.forEach(Entity::discard);
			sayChaos(p, "(the figurine is out of the case)");
			return;
		}
		Display.ItemDisplay fig = createEntity(sl, "minecraft:item_display");
		if (fig == null) return;
		fig.setPos(at.x, at.y, at.z); fig.setItemTransform(ItemDisplayContext.FIXED);
		fig.addTag("bm.dcmspin"); fig.addTag("bm.cxfig"); fig.addTag("bm.cxof_" + caseEntity.getUUID());
		setSyncedDisplayItem(fig, "bm:cx_figurine", 0, 0);
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.45f, 0.45f, 0.45f), new org.joml.Quaternionf());
		((net.blackmarket.companion.mixin.DisplayAccess) fig).bm$setTransformation(tr);
		sl.addFreshEntity(fig);
		sl.sendParticles(DUST_MAG, at.x, at.y, at.z, 14, 0.25, 0.25, 0.25, 0.02);
		playChaosChime(sl, at, 1.4f);
		sayChaos(p, "(placed The Gem of Chaos figurine in the Display Case)");
	}

	private static void spawnPlacedDoll(ServerLevel sl, Vec3 pos, float yaw, boolean gold) {
		Display.ItemDisplay d = createEntity(sl, "minecraft:item_display");
		if (d == null) return;
		d.setPos(pos.x, pos.y + 0.36, pos.z); d.setYRot(yaw); d.setXRot(0f);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.addTag("bm.cxdoll"); if (gold) d.addTag("bm.cxgdoll");
		setSyncedDisplayItem(d, gold ? "bm:gdoll_chaos" : "bm:doll_chaos", 0, 0);
		var tr = new com.mojang.math.Transformation(new org.joml.Vector3f(), new org.joml.Quaternionf(), new org.joml.Vector3f(0.60f, 0.60f, 0.60f), new org.joml.Quaternionf());
		((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setTransformation(tr);
		sl.addFreshEntity(d);
		box(sl, d, 0.36, 0.6f, 0.75f);
	}

	private static void cycleDollForm(ServerPlayer p, Display.ItemDisplay d) {
		ItemStack cur = ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item();
		var id = cur.get(DataComponents.ITEM_MODEL);
		String path = id == null ? "doll_chaos" : id.getPath();
		String next = path.equals("doll_chaos") ? "bm:doll_chaos_overdrive" : path.equals("doll_chaos_overdrive") ? "bm:doll_chaos_shiny" : "bm:doll_chaos";
		setSyncedDisplayItem(d, next, 0, 0);
		playChaosChime(d.level(), d.position(), 1.5f);
	}

	private static void tickWorldItems(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!(p.level() instanceof ServerLevel sl)) continue;
			for (ItemFrame f : sl.getEntitiesOfClass(ItemFrame.class, p.getBoundingBox().inflate(18),
					fr -> "chaos_prism".equals(bmId(fr.getItem())) && !fr.entityTags().contains("bm.cxfr_in"))) {
				if (!FRAME_PETS.containsKey(f.getUUID())) spawnFramePet(sl, f, p);
			}
			for (Display.ItemDisplay gd : sl.getEntitiesOfClass(Display.ItemDisplay.class, p.getBoundingBox().inflate(8), d -> d.entityTags().contains("bm.cxgdoll"))) {
				p.addEffect(new MobEffectInstance(MobEffects.SPEED, 300, 0, true, false, true));
				p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 300, 0, true, false, false));
				p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 300, 0, true, false, true));
				sl.sendParticles(DUST_GOLD, gd.getX(), gd.getY() + 0.3, gd.getZ(), 2, 0.25, 0.25, 0.25, 0.01);
			}
		}
	}

	// ================================================================ NATIVE JAVA MULTI-ACTION DIALOG MENUS (NEVER FAILS!)
	public static void openMenu(ServerPlayer p) { openWardrobe(p); }

	private static ActionButton makeBtn(Component label, String tip, int code, int width) {
		Optional<Component> tipOpt = tip == null || tip.isEmpty() ? Optional.empty()
			: Optional.of(Component.literal(tip).withStyle(s -> s.withColor(0xAAAAAA).withItalic(false)));
		return new ActionButton(
			new CommonButtonData(label, tipOpt, width),
			Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + code)))
		);
	}

	private static final int[] LOOK_PRICES = { 0, 64, 64, 640, 1024, 1536 };

	public static void openWardrobe(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		boolean out = isOut(p);
		int look = Math.max(0, Math.min(LOOK_NAMES.length - 1, score(s, p, "bm.cx_look")));
		if (!ownsLook(s, p, look)) look = 0;

		Component title = Component.literal("The Gem of Chaos").withStyle(st -> st.withColor(COLOR).withBold(true).withItalic(false))
			.append(Component.literal("  ·  wardrobe").withStyle(st -> st.withColor(0xAAAAAA).withBold(false).withItalic(false)));
		Component body = Component.literal("Every finish you've unlocked is yours for good — ").withStyle(st -> st.withColor(0xAAAAAA).withItalic(false))
			.append(Component.literal("locked").withStyle(st -> st.withColor(0x555555).withBold(true).withItalic(false)))
			.append(Component.literal(" finishes and its Singularity Aura are sold by the Tailor in the Heist Den for Gutter Coins.").withStyle(st -> st.withColor(0xAAAAAA).withItalic(false)));

		List<ActionButton> btns = new ArrayList<>();
		btns.add(makeBtn(
			Component.literal(out ? "Send The Gem of Chaos home" : "Call The Gem of Chaos").withStyle(st -> st.withColor(out ? 0xFF8888 : COLOR).withBold(true).withItalic(false)),
			out ? "Dismiss The Gem of Chaos" : "Summon The Gem of Chaos",
			CODE_TOGGLE, 190
		));
		btns.add(makeBtn(
			Component.literal("⚙ ").withStyle(st -> st.withColor(COLOR).withItalic(false))
				.append(Component.literal("Settings").withStyle(st -> st.withColor(0xFFFFFF).withBold(true).withItalic(false))),
			"Chatter, Dread Overdrive, Singularity Aura, Shiny Paradox, Transmutation",
			CODE_SETTINGS, 190
		));
		for (int i = 0; i < LOOK_NAMES.length; i++) {
			boolean owned = ownsLook(s, p, i);
			boolean worn = owned && (i == look);
			final int col = owned ? LOOK_COLORS[i] : 0x555555;
			String status = worn ? "WORN" : owned ? "READY" : "LOCKED";
			int stCol = worn ? 0x7AFF7A : owned ? 0xAAAAAA : 0x555555;
			Component lbl = Component.literal(LOOK_NAMES[i]).withStyle(st -> st.withColor(col).withBold(owned).withItalic(false))
				.append(Component.literal("  ").withStyle(st -> st.withColor(0xFFFFFF).withBold(false).withItalic(false)))
				.append(Component.literal(status).withStyle(st -> st.withColor(stCol).withBold(worn).withItalic(false)));
			String tip = owned ? ("Equip " + LOOK_NAMES[i]) : ("Locked — sold by the Tailor in the Heist Den (" + LOOK_PRICES[i] + " Gutter Coins)");
			btns.add(makeBtn(lbl, tip, CODE_LOOK_0 + i, 190));
		}

		var common = new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(body, 330)), List.of());
		var exit = new ActionButton(new CommonButtonData(Component.literal("Close"), 100), Optional.empty());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(exit), 2)));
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

		Component title = Component.literal("The Gem of Chaos").withStyle(st -> st.withColor(COLOR).withBold(true).withItalic(false))
			.append(Component.literal("  ·  settings").withStyle(st -> st.withColor(0xAAAAAA).withBold(false).withItalic(false)));
		Component body = Component.literal("Raid Crew: ").withStyle(st -> st.withColor(0xAAAAAA).withItalic(false))
			.append(Component.literal(raidOn ? "FILED" : "Buy contract at Heist Den Recruiter").withStyle(st -> st.withColor(raidOn ? 0x7AFF7A : 0xFFE08A).withBold(true).withItalic(false)));

		List<ActionButton> btns = new ArrayList<>();
		btns.add(makeBtn(
			Component.literal("Chatter: " + (quiet ? "QUIET" : "ON")).withStyle(st -> st.withColor(quiet ? 0xAAAAAA : 0x7AFF7A).withBold(true).withItalic(false)),
			"Toggle its ambient actionbar chimes and descriptions", CODE_QUIET, 190
		));
		btns.add(makeBtn(
			Component.literal("Dread Overdrive: " + (overForce ? "ALWAYS" : "AUTO")).withStyle(st -> st.withColor(0xFF3868).withBold(true).withItalic(false)),
			"Auto activates on Dread Nights, or force Overdrive anytime", CODE_OVERDRV, 190
		));
		btns.add(makeBtn(
			Component.literal(auraOwn ? ("Singularity Aura: " + (auraOn ? "ON" : "OFF")) : "Singularity Aura (LOCKED)").withStyle(st -> st.withColor(auraOwn ? 0xFFD060 : 0x555555).withBold(auraOwn).withItalic(false)),
			auraOwn ? "Toggle orbiting Dread vortex particle aura" : "Sold by the Tailor in the Heist Den (Auras · 1280 Gutter Coins)", CODE_AURA, 190
		));
		btns.add(makeBtn(
			Component.literal(shinyOwn ? ("Shiny Paradox: " + (shinyOn ? "ON" : "OFF")) : "Shiny Paradox (1/25)").withStyle(st -> st.withColor(0x60F0FF).withBold(true).withItalic(false)),
			"Rare pearl-alabaster & ice-cyan monolith variant", CODE_SHINY, 190
		));
		btns.add(makeBtn(
			Component.literal("Chaos Transmutation (" + left + "/3)").withStyle(st -> st.withColor(0x70E8FF).withBold(true).withItalic(false)),
			"Hold any regular item in your offhand or main hand to transmute", CODE_TRANSMUT, 190
		));
		btns.add(makeBtn(
			Component.literal("« Back to Wardrobe").withStyle(st -> st.withColor(COLOR).withBold(true).withItalic(false)),
			"Return to facet finishes", CODE_WARDROBE, 190
		));

		var common = new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(body, 330)), List.of());
		var exit = new ActionButton(new CommonButtonData(Component.literal("Close"), 100), Optional.empty());
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.of(exit), 2)));
	}

	/** Handles trigger codes 99650..99679 cleanly without chat spam. Returns true if handled. */
	public static boolean handleAction(MinecraftServer s, ServerPlayer p, int code) {
		if (code < CODE_MIN || code > CODE_MAX) return false;
		if (!owns(p)) {              // (3.5s: a typed /trigger could call it, and even keep it, without ever beating it)
			p.sendOverlayMessage(Component.literal("The Gem of Chaos doesn't answer to you yet.").withStyle(x -> x.withColor(COLOR)));
			return true;
		}
		switch (code) {
			case CODE_TOGGLE -> {
				if (isOut(p)) dismissPet(p, findOwnPet(p), true);
				else summonPet(p);
			}
			case CODE_WARDROBE -> openWardrobe(p);
			case CODE_SETTINGS -> openSettings(p);
			case CODE_TAKEBACK -> {
				if (score(s, p, "bm.pw64") >= 1) {
					setScore(s, p, "bm.pw64", 0);
					p.removeTag("bm.pw_chaos");
					give(p, makePrism());
					p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.7f, 1.2f);
					p.sendOverlayMessage(Component.literal("Fractured Dread Reliquary comes off your Rat Pack.").withStyle(x -> x.withColor(COLOR)));
				}
			}
			case CODE_SIT -> {
				Wolf w = findOwnPet(p);
				if (w == null) summonPet(p);
				else toggleSit(p, w);
			}
			case CODE_TRANSMUT -> transmute(p);
			case CODE_AURA -> {
				if (score(s, p, "bm.cx_aura_own") >= 1) {
					int on = score(s, p, "bm.cx_aura") >= 1 ? 0 : 1;
					setScore(s, p, "bm.cx_aura", on);
					openSettings(p);
				} else {
					p.sendOverlayMessage(Component.literal("Singularity Aura is sold by the Tailor in the Heist Den (Auras · 1280 Gutter Coins).").withStyle(x -> x.withColor(0xFFE08A)));
					openSettings(p);
				}
			}
			case CODE_SHINY -> {
				if (score(s, p, "bm.cx_shiny_own") < 1) {
					sayChaos(p, "(Shiny Paradox hasn't appeared yet — 1 in 25 chance when called)");
				} else {
					int on = score(s, p, "bm.cx_shiny") >= 1 ? 0 : 1;
					setScore(s, p, "bm.cx_shiny", on);
					refreshPetAppearance(s, p);
					openSettings(p);
				}
			}
			case CODE_OVERDRV -> {
				int on = score(s, p, "bm.cx_over_force") >= 1 ? 0 : 1;
				setScore(s, p, "bm.cx_over_force", on);
				refreshPetAppearance(s, p);
				openSettings(p);
			}
			case CODE_DISMISS -> {
				Wolf w = findOwnPet(p);
				if (w != null) dismissPet(p, w, true);
			}
			case CODE_QUIET -> {
				int on = score(s, p, "bm.cx_quiet") >= 1 ? 0 : 1;
				setScore(s, p, "bm.cx_quiet", on);
				openSettings(p);
			}
			case CODE_LOOK_0, CODE_LOOK_0 + 1, CODE_LOOK_0 + 2, CODE_LOOK_0 + 3, CODE_LOOK_0 + 4, CODE_LOOK_0 + 5 -> {
				int idx = code - CODE_LOOK_0;
				if (!ownsLook(s, p, idx)) {
					p.sendOverlayMessage(Component.literal(LOOK_NAMES[idx] + " is locked — buy it from the Tailor in the Heist Den (" + LOOK_PRICES[idx] + " Gutter Coins).").withStyle(x -> x.withColor(0xFFE08A)));
					openWardrobe(p);
					return true;
				}
				setScore(s, p, "bm.cx_look", idx);
				refreshPetAppearance(s, p);
				sayChaos(p, "(its spire refracts into " + LOOK_NAMES[idx] + ")");
				openWardrobe(p);
			}
			default -> { return false; }
		}
		return true;
	}

	private static void refreshPetAppearance(MinecraftServer s, ServerPlayer p) {
		Wolf w = findOwnPet(p);
		if (w == null) return;
		PetState ps = PETS.get(w.getUUID());
		if (ps == null) return;
		ps.look = Math.max(0, Math.min(LOOK_SUFS.length - 1, score(s, p, "bm.cx_look")));
		ps.shiny = score(s, p, "bm.cx_shiny") >= 1;
		ps.overdrive = isDreadNight(s) || score(s, p, "bm.cx_over_force") >= 1;
		ps.eye = w.isOrderedToSit() ? "sleep" : (ps.overdrive ? "overdrive" : ps.shiny ? "shiny" : "calm");
		ps.lastSyncedState = -1; // forces immediate synced ItemStack push on next tick!
	}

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
		act.putString("command", "/trigger bm.act set " + CODE_TOGGLE);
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
		mact.putString("command", "/trigger bm.act set " + CODE_WARDROBE);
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
		tact.putString("command", "/trigger bm.act set " + CODE_TAKEBACK);
		take.put("action", tact);
		CompoundTag ttip = new CompoundTag();
		ttip.putString("text", "Fractured Dread Reliquary comes off the Rat Pack");
		take.put("tooltip", ttip);
		acts.add(take);
	}

	// ================================================================ HELPERS & AUDIO
	private static void playChaosChime(Level level, Vec3 at, float basePitch) {
		BlockPos bp = BlockPos.containing(at);
		level.playSound(null, bp, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.NEUTRAL, 0.7f, Math.min(2.0f, basePitch * 1.05f));
		level.playSound(null, bp, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.NEUTRAL, 0.45f, Math.max(0.5f, basePitch * 0.65f));
		level.playSound(null, bp, SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.NEUTRAL, 0.35f, Math.max(0.5f, basePitch * 0.85f));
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

	private static boolean validFoe(LivingEntity e, ServerPlayer owner) { return Foes.caught(e, owner); }

	// ================================================================ CLICK BOXES (3.5s)
	/** No client can click a display: a placed doll could never be picked up, or a crystal hit. Each gets an interaction where it
	 *  stands, tagged with the display it's for; a box whose display has gone is swept. */
	private static void box(ServerLevel sl, Entity of, double down, float w, float h) {
		Interaction b = createEntity(sl, "minecraft:interaction");
		if (b == null) return;
		b.setPos(of.getX(), of.getY() - down, of.getZ());
		b.setWidth(w); b.setHeight(h); b.setResponse(true);
		b.addTag("bm.cxbox"); b.addTag("bm.cxof_" + of.getUUID());
		of.addTag("bm.cxboxed");
		sl.addFreshEntity(b);
	}

	private static UUID boxOf(Entity b) {
		for (String t : b.entityTags()) if (t.startsWith("bm.cxof_")) try { return UUID.fromString(t.substring(8)); } catch (IllegalArgumentException e) { return null; }
		return null;
	}

	/** the display a click box stands for; anything else is itself */
	private static Entity boxed(Entity hit) {
		if (!(hit instanceof Interaction) || !hit.entityTags().contains("bm.cxbox") || !(hit.level() instanceof ServerLevel sl)) return hit;
		UUID id = boxOf(hit);
		Entity of = id == null ? null : sl.getEntity(id);
		return of == null ? hit : of;
	}

	private static void unbox(ServerLevel sl, Entity of) {
		for (Interaction b : sl.getEntitiesOfClass(Interaction.class, of.getBoundingBox().inflate(2), x -> of.getUUID().equals(boxOf(x)))) b.discard();
	}
}
