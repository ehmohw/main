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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.Creeper;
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
 * 8.3g: SIR SIZZLE, THE GENTLEMAN CREEPER — Mythical Follower #84.
 *
 * - Innate Tier V Mythical follower (excluded from Ava's Honours, iridescent opal borders).
 * - Wearing a gleaming golden monocle, tall black silk tophat, and crisp red bowtie!
 * - Recruitment: Works on ANY Charged Creeper — including one you charge yourself with a
 *   Channeling Trident! Offer it Sugar, a Cookie, Sweet Berries, Glow Berries, or Gunpowder
 *   (or Sneak + Right-click politely with an empty hand) and he defuses his fuse, adjusts his
 *   monocle, and joins your crew!
 * - Combat: ZERO block damage & ZERO friendly fire!
 *     1. Polite Electrostatic Pop (crisp blue-gold plasma blast + stun)
 *     2. Monocle Flash-Arc (chaining lightning across up to 4 foes)
 *     3. Gentleman's Supernova Implosion (Tier V Mythical Ultimate: pulls regular foes inward,
 *        then detonates a huge harmless-to-blocks plasma shockwave!)
 */
public final class GentleCreeper {
	private GentleCreeper() {}

	public static final String KEY           = "creeper";
	public static final String HOST_TAG      = "bm.crpet";
	public static final String ITEM_ID       = "creeper_monocle";
	public static final String DOLL_ID       = "cr_doll";
	public static final String GOLD_DOLL_ID  = "cr_gold_doll";
	public static final int    COLOR         = 0x62E87A;

	// Action trigger codes: 101060..101089
	public static final int CODE_TOGGLE      = 101060;
	public static final int CODE_MENU        = 101061;
	public static final int CODE_SIT         = 101062;
	public static final int CODE_HOME        = 101063;
	public static final int CODE_BACK_PACK   = 101064;
	public static final int CODE_SWAP        = 101065; // Full House swap -> send Sir Sizzle home -> p282/call
	public static final int CODE_WARDROBE    = 101066;
	public static final int CODE_SETTINGS    = 101067;
	public static final int CODE_SHINY_BUY   = 101068;
	public static final int CODE_SHINY_TOG   = 101069;
	public static final int CODE_COSM_BASE   = 101070; // 101070..101074
	public static final int CODE_AURA        = 101075;
	public static final int CODE_QUIET       = 101076;
	public static final int CODE_KEEPUP      = 101077;
	public static final int CODE_PARTICLES   = 101078;
	public static final int CODE_MODE_AGG    = 101079;
	public static final int CODE_MODE_NEU    = 101080;
	public static final int CODE_MODE_PAS    = 101081;

	public static final int ST_SIT   = 1 << 0;
	public static final int ST_WALK  = 1 << 1;
	public static final int ST_ATK   = 1 << 2;
	public static final int ST_HAPPY = 1 << 3;
	public static final int ST_ULT   = 1 << 4;

	private static final String[] PART_ROLES = { "body", "head", "hat", "feet", "aura" };
	private static final String[] COSM_NAMES = {
		"Dapper Emerald (Default)", "Crimson Velvet", "Midnight Gentleman", "Tea-Garden Sage", "Copper Clockwork"
	};
	private static final int[] COSM_COSTS = { 0, 12, 14, 16, 14 };
	private static final int[] COSM_COLS  = { 0x62E87A, 0xE65E6E, 0x6EA4FF, 0x98E8A8, 0xF0BA5C };
	private static final int SHINY_COST   = 24;
	private static final int AURA_COST    = 18;

	private static final DustParticleOptions DUST_SPARK = new DustParticleOptions(0x62F4FF, 1.40f);
	private static final DustParticleOptions DUST_GOLD  = new DustParticleOptions(0xFFE464, 1.40f);
	private static final DustParticleOptions DUST_EMER  = new DustParticleOptions(0x5CF288, 1.30f);

	private static final String[] IDLE_QUIPS = {
		"Ssss... pardon me, merely clearing my throat. Lovely weather for a stroll!",
		"I assure you, my dear friend, not a single cobblestone shall be displaced under my watch.",
		"(he delicately adjusts his golden monocle without the aid of hands—pure poise)",
		"My cousins are terribly uncivilized, exploding at guests without even an introduction.",
		"Is my red bowtie straight? One must maintain standards, even in a dark cavern."
	};
	private static final String[] ULT_QUIPS = {
		"Terribly sorry about the upcoming noise—SUPERNOVA IMPLOSION!",
		"Allow me to demonstrate civilized voltage! *tips silk tophat*"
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
		SAVE_PATH = s.getWorldPath(LevelResource.ROOT).resolve("bmcompanion_creeper.json");
		DATA = new SaveBlob();
		if (Files.exists(SAVE_PATH)) {
			try {
				SaveBlob b = GSON.fromJson(Files.readString(SAVE_PATH, StandardCharsets.UTF_8), SaveBlob.class);
				if (b != null && b.players != null) DATA = b;
			} catch (Exception e) {
				BMCompanion.LOG.warn("GentleCreeper: failed reading save file", e);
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
		int tick;
		int popCd, arcCd, ultCd, chatterCd = 440;
		int atkAnim, happyAnim, ultTick;
		Vec3 ultCenter;
		int blinkTimer = 80, blinkTicks;
		int lastSyncedState = -1;
		String lastSyncedPal = "";
		String lastSyncedExpr = "";
		boolean walking;
		PetState(UUID owner, float yaw, boolean roomHome) {
			this.owner = owner; this.yaw = yaw; this.roomHome = roomHome;
		}
	}

	private static final Map<UUID, PetState> PETS = new HashMap<>();
	private static final Map<UUID, Long> LAST_INTERACT = new HashMap<>();
	private static final Map<UUID, Integer> PET_CD = new HashMap<>();

	// ================================================================ INIT
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			load(s);
			PETS.clear();
			LAST_INTERACT.clear();
			PET_CD.clear();
		});
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> {
			save();
			PETS.clear();
		});
		ServerTickEvents.END_SERVER_TICK.register(GentleCreeper::tick);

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
			// 8.3i: Multi-step Gentleman's Tea & Lightning Nerve Trial on ANY Charged Creeper (including Channeling Trident!)
			if (entity instanceof Creeper cr && cr.isPowered() && cr.isAlive() && !owns(sp)) {
				ItemStack held = sp.getMainHandItem();
				if (!cr.entityTags().contains("bm.cr_courted")) {
					boolean tea = held.is(Items.COOKIE) || held.is(Items.CAKE) || held.is(Items.PUMPKIN_PIE) || held.is(Items.GOLDEN_APPLE);
					if (tea) {
						if (!sp.getAbilities().instabuild) held.shrink(1);
						cr.setSwellDir(-1);
						cr.addTag("bm.cr_courted");
						cr.setCustomName(txt("Distinguished Charged Creeper", COLOR, true));
						if (level instanceof ServerLevel sl) {
							sl.playSound(null, cr.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.35f);
							sl.sendParticles(DUST_GOLD, cr.getX(), cr.getY() + 1.1, cr.getZ(), 24, 0.5, 0.6, 0.5, 0.03);
							sp.sendSystemMessage(txt("\u2726 Sir Sizzle lowers his fuse politely! ", COLOR, true)
								.append(txt("\"Splendid pastry! Now stand your ground through 3 polite static salutes without striking me, then present a Gold Ingot or Diamond while bowing (Sneak + Right-Click)!\"", 0xD8F8E0, false)));
							for (int pulse = 1; pulse <= 3; pulse++) {
								final int fp = pulse;
								Duo.later(pulse * 24, () -> {
									if (!cr.isAlive() || cr.isRemoved() || !sp.isAlive() || sp.level() != sl) return;
									cr.setSwellDir(-1);
									sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, cr.getX(), cr.getY() + 1.0, cr.getZ(), 28, 1.2, 0.6, 1.2, 0.16);
									sl.playSound(null, cr.blockPosition(), SoundEvents.WIND_CHARGE_BURST.value(), SoundSource.PLAYERS, 0.85f, 1.1f + fp * 0.12f);
									if (sp.distanceTo(cr) <= 9.0) {
										sp.hurtServer(sl, sl.damageSources().magic(), 2.0f);
										if (fp == 3) {
											cr.addTag("bm.cr_proved");
											sl.sendParticles(DUST_GOLD, cr.getX(), cr.getY() + 1.4, cr.getZ(), 32, 0.6, 0.6, 0.6, 0.04);
											sp.sendSystemMessage(txt("\u2726 Splendid nerve! ", COLOR, true)
												.append(txt("Now Sneak + Right-Click him with a Gold Ingot or Diamond to present his monocle!", 0xFFE680, false)));
										}
									} else {
										sp.sendOverlayMessage(txt("Too far! Stay within 9 blocks for Sir Sizzle's static salute (" + fp + "/3)!", 0xFFAA66, false));
									}
								});
							}
						}
						return InteractionResult.SUCCESS;
					}
					if (sp.isShiftKeyDown()) {
						sp.sendOverlayMessage(txt("Offer this Charged Creeper a Cookie, Cake, Pumpkin Pie, or Golden Apple to begin Sir Sizzle's trial!", COLOR, false));
						return InteractionResult.SUCCESS;
					}
				} else if (!cr.entityTags().contains("bm.cr_proved")) {
					cr.setSwellDir(-1);
					sp.sendOverlayMessage(txt("Stand your ground within 9 blocks while Sir Sizzle completes his 3 polite static salutes!", 0xFFE680, false));
					return InteractionResult.SUCCESS;
				} else if (sp.isShiftKeyDown() && (held.is(Items.GOLD_INGOT) || held.is(Items.DIAMOND))) {
					if (!sp.getAbilities().instabuild) held.shrink(1);
					cr.setSwellDir(-1);
					Vec3 at = cr.position();
					cr.discard();
					if (level instanceof ServerLevel sl) {
						sl.sendParticles(DUST_SPARK, at.x, at.y + 1.0, at.z, 36, 0.6, 0.7, 0.6, 0.04);
						sl.sendParticles(DUST_GOLD, at.x, at.y + 1.3, at.z, 22, 0.5, 0.5, 0.5, 0.03);
						sl.playSound(null, BlockPos.containing(at), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1.0f, 1.25f);
					}
					grantTo(sp, true);
					return InteractionResult.SUCCESS;
				} else {
					cr.setSwellDir(-1);
					sp.sendOverlayMessage(txt("Sneak + Right-Click with a Gold Ingot or Diamond to present Sir Sizzle's golden monocle!", 0xFFE680, false));
					return InteractionResult.SUCCESS;
				}
			}

			Wolf w = resolveCreeperWolf(entity);
			if (w == null) return InteractionResult.PASS;
			if (w.entityTags().contains(Rooms.PET)) {
				sp.sendOverlayMessage(txt("Sir Sizzle tips his tophat politely from his drawing room!", COLOR, false));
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
	public static boolean unlockShiny(ServerPlayer p) {
		if (p == null) return false;
		Profile pr = of(p);
		if (pr.shinyOwned) return false;
		pr.shinyOwned = true; pr.shinyOn = true; touch();
		return true;
	}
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

	public static Wolf resolveCreeperWolf(Entity e) {
		if (e instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		if (e != null && e.getVehicle() instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		return null;
	}

	public static boolean isCreeperHost(Entity e) { return resolveCreeperWolf(e) != null; }

	public static void onGamemodeChange(ServerPlayer p, net.minecraft.world.level.GameType gm) {
		Wolf w = findActivePet(p);
		if (w == null) return;
		String line = switch (gm) {
			case CREATIVE -> "My word! Levitation! Do try not to bump my tophat on the clouds.";
			case SPECTATOR -> "Oh dear—you've become quite transparent! Do call out so I don't step through you.";
			case ADVENTURE -> "A proper expedition! My monocle is polished and my voltage is set to 'spirited'.";
			default -> "Splendid—both feet back upon the earth!";
		};
		say(p, w, line);
	}

	public static ItemStack makeSummonItem() {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.CUSTOM_NAME, txt("Sir Sizzle's Golden Monocle", COLOR, true));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", ITEM_ID));
		st.set(DataComponents.MAX_STACK_SIZE, 1);
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		List<Component> lore = List.of(
			txt("\u2726 Mythical Follower  ·  Innate Tier V", 0xF0C8FF, false),
			txt("A remarkably polite Charged Creeper in a tophat, monocle & red bowtie. Zero block damage!", 0xBCEFC6, false),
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
		p.addTag("bm.crmet");
		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		Bonds.noteMet(p.level().getServer(), m);
		boolean has = pr.packed;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (ITEM_ID.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) { has = true; break; }
		}
		if (!has) Life.give(p, makeSummonItem());
		if (announce) {
			p.sendSystemMessage(txt("\u2726 ", 0xFFE680, true)
				.append(txt("Sir Sizzle, the Gentleman Creeper", COLOR, true))
				.append(txt(" adjusted his monocle, tipped his tophat, and joined your crew! (Right-click Sir Sizzle's Golden Monocle or use the Partner Wheel to summon!)", 0xD8F8DE, false)));
			p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.85f, 1.25f);
		}
	}

	public static void row(ServerPlayer p, ListTag acts) {
		if (!owns(p)) return;
		boolean out = isOut(p);
		acts.add(OwnShadow.button(out ? "Send Sir Sizzle home" : "Call Sir Sizzle", out ? "#c8c8c8" : "#62e87a",
			out ? "Sir Sizzle tips his tophat and retires for tea" : "Summon Sir Sizzle, the Gentleman Creeper (Innate Tier V Mythical)", CODE_TOGGLE));
		acts.add(OwnShadow.button("\u2699 Menu", "white", "Open Sir Sizzle's menu, Wardrobe & Settings", CODE_MENU));
		if (packed(p)) {
			acts.add(OwnShadow.button("Take Monocle", "gray", "Take Sir Sizzle's Golden Monocle off the Rat Pack", CODE_BACK_PACK));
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
			pr.faintUntilTick = 0L; touch();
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
			p.sendOverlayMessage(txt("You haven't befriended Sir Sizzle yet.", 0xFF8888, false));
			return false;
		}
		if (isOut(p)) return true;

		Profile pr = of(p);
		long now = sl.getServer().overworld().getGameTime();
		if (pr.faintUntilTick > now) {
			long sec = Math.max(1L, (pr.faintUntilTick - now + 19L) / 20L);
			p.sendOverlayMessage(txt("Sir Sizzle is straightening his bowtie (" + sec + "s left).", COLOR, false));
			return false;
		}

		if (isCrewFull(p)) {
			sl.getServer().getCommands().performPrefixedCommand(
				sl.getServer().createCommandSourceStack().withEntity(p).withSuppressedOutput(),
				"function bm:p282/ask/creeper"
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
		w.setCustomName(txt("Sir Sizzle", COLOR, true));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag("bm.pet");
		w.addTag("bm.f_creeper");
		w.addTag("bm.no_vanilla_snd");
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));

		if (w.getAttribute(Attributes.MAX_HEALTH) != null) w.getAttribute(Attributes.MAX_HEALTH).setBaseValue(96.0);
		if (w.getAttribute(Attributes.ARMOR) != null) w.getAttribute(Attributes.ARMOR).setBaseValue(19.0);
		if (w.getAttribute(Attributes.ARMOR_TOUGHNESS) != null) w.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(8.0);
		if (w.getAttribute(Attributes.ATTACK_DAMAGE) != null) w.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(11.5);
		if (w.getAttribute(Attributes.MOVEMENT_SPEED) != null) w.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.36);
		w.setHealth(w.getMaxHealth());

		int pid = ChaosGem.score(sl.getServer(), p, "bm.pid");
		if (pid != 0) setScore(sl.getServer(), w, "bm.pid", pid);
		int fmode = ChaosGem.score(sl.getServer(), p, "bm.fmode");
		setScore(sl.getServer(), w, "bm.fmode", Math.clamp(fmode, 0, 2));

		sl.addFreshEntity(w);
		PetState ps = new PetState(p.getUUID(), w.getYRot(), false);
		ps.pal = activePalette(pr);
		ps.happyAnim = 42;
		PETS.put(w.getUUID(), ps);
		spawnRigParts(sl, w, ps);

		Bonds.noteMet(sl.getServer(), Bonds.of(p.getUUID(), KEY));
		EntranceVfx.playArrive(sl, KEY, spawn);
		say(p, w, "Good day, my friend! *tips tophat* At your courteous service!");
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
		if (Chubby.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(Chubby.HOST_TAG))) n++;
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
		w.setCustomName(txt("Sir Sizzle", COLOR, true));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag(Rooms.PET);
		w.addTag("bm.f_creeper");
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
		sl.addFreshEntity(w);
		PetState ps = new PetState(ow, yaw, true);
		ps.pal = activePalette(of(ow));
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

	// ================================================================ RIG PARTS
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

	private static String modelFor(String role, String pal, String expr) {
		if (role.equals("head") && !expr.isEmpty()) return "cr_head_" + pal + "_" + expr;
		return "cr_" + role + "_" + pal;
	}

	private static ItemStack partStack(String role, int roleIdx, String pal, String expr, int stateBits) {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", modelFor(role, pal, expr)));
		CompoundTag t = new CompoundTag();
		t.putInt("cr", roleIdx);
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
			d.addTag("bm.cr_part");
			d.addTag("bm.cr_role_" + role);
			d.setItemStack(partStack(role, i + 1, ps.pal, "", 0));
			d.setItemTransform(ItemDisplayContext.FIXED);
			((DisplayAccess) d).bm$setInterpolation(2);
			((DisplayAccess) d).bm$setGlide(2);
			applyPartTransform(d, role, ps.yaw);
			sl.addFreshEntity(d);
			ps.parts.put(role, d.getUUID());
		}
		ps.lastSyncedPal = ps.pal;
		ps.lastSyncedExpr = "";
		ps.lastSyncedState = 0;
	}

	private static void applyPartTransform(Display.ItemDisplay d, String role, float yawDeg) {
		float sc = 0.94f;
		float u = sc / 16.0f;
		float ly = switch (role) {
			case "feet" -> 4.0f * u;
			case "body" -> 9.2f * u;
			case "head" -> 21.8f * u;
			case "hat"  -> 26.8f * u;
			case "aura" -> 11.2f * u;
			default     -> 8.0f * u;
		};
		float rad = (float) Math.toRadians(180f - yawDeg);
		Quaternionf q = new Quaternionf().rotateY(rad);
		Vector3f off = new Vector3f(0f, ly, 0f);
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
			for (String role : PART_ROLES) {
				UUID pid = ps.parts.get(role);
				Entity pe = pid != null ? level.getEntity(pid) : null;
				if (pe instanceof Display.ItemDisplay d) {
					d.setPos(w.getX(), w.getY(), w.getZ());
					applyPartTransform(d, role, ps.yaw);
				}
			}
		}
	}

	// ================================================================ TICK LOOP & COMBAT
	private static void tick(MinecraftServer s) {
		globalTick++;
		if (globalTick % 600 == 0) save();

		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.entityTags().contains("bm.cr_call")) {
				p.removeTag("bm.cr_call");
				summonPet(p);
			}
		}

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
						KeepUp.fellBehind(left, KEY, "Sir Sizzle", COLOR);
					}
				}
				continue;
			}
			tickPet(s, sl, w, ps);
		}
	}

	private static void tickPet(MinecraftServer s, ServerLevel sl, Wolf w, PetState ps) {
		ps.tick++;
		Profile pr = of(ps.owner);
		ServerPlayer owner = s.getPlayerList().getPlayer(ps.owner);

		if (ps.roomHome) {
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

		if (!w.isOrderedToSit() && !w.isPassenger()) {
			if (w.level() != owner.level()) {
				dismissAllFor(owner);
				if (KeepUp.onSafeGround(owner)) summonPet(owner);
				else KeepUp.fellBehind(owner, KEY, "Sir Sizzle", COLOR);
				return;
			}
			double d2 = w.distanceToSqr(owner);
			if (d2 > 96 * 96) {
				removeParts(sl, ps.parts); Crew.release(w);
				for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
				w.discard(); PETS.remove(w.getUUID());
				KeepUp.fellBehind(owner, KEY, "Sir Sizzle", COLOR);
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

		if (ps.popCd > 0) ps.popCd--;
		if (ps.arcCd > 0) ps.arcCd--;
		if (ps.ultCd > 0) ps.ultCd--;
		if (ps.atkAnim > 0) ps.atkAnim--;
		if (ps.happyAnim > 0) ps.happyAnim--;

		int fmode = HeroArts.battleMode(s, owner, w);
		List<LivingEntity> foes = (fmode == 2 || w.isOrderedToSit()) ? List.of() : HeroArts.eligibleFoes(owner, w, sl, w.position(), 20.0);

		if (ps.ultTick > 0) {
			tickUlt(sl, w, owner, ps);
		} else if (!foes.isEmpty() && !w.isOrderedToSit()) {
			LivingEntity tgt = HeroArts.pickBestTarget(foes, w);
			if (tgt != null) {
				ps.yaw = (float) Math.toDegrees(Math.atan2(-(tgt.getX() - w.getX()), tgt.getZ() - w.getZ()));
				w.setTarget(tgt);
				if (ps.ultCd <= 0) {
					startUlt(sl, w, owner, tgt, ps);
				} else if (ps.arcCd <= 0 && foes.size() >= 2) {
					castMonocleArc(sl, w, owner, foes, ps);
				} else if (ps.popCd <= 0 && w.distanceTo(tgt) <= 8.5) {
					castPolitePop(sl, w, owner, tgt, ps);
				}
			}
		} else {
			ps.yaw = w.getYRot();
		}

		if (pr.particles && ps.tick % 12 == 0) {
			sl.sendParticles(DUST_SPARK, w.getX(), w.getY() + 1.0, w.getZ(), 2, 0.45, 0.5, 0.45, 0.01);
			if (pr.auraOwned && pr.auraOn) sl.sendParticles(DUST_GOLD, w.getX(), w.getY() + 1.4, w.getZ(), 2, 0.5, 0.4, 0.5, 0.02);
		}

		if (!pr.quiet && foes.isEmpty() && !w.isOrderedToSit()) {
			if (ps.chatterCd > 0) ps.chatterCd--;
			if (ps.chatterCd <= 0 && w.distanceTo(owner) < 16 && Chatter.quiet(owner)) {
				ps.chatterCd = 1100 + ThreadLocalRandom.current().nextInt(600);
				say(owner, w, IDLE_QUIPS[ThreadLocalRandom.current().nextInt(IDLE_QUIPS.length)]);
			}
		}

		ps.walking = w.getDeltaMovement().horizontalDistanceSqr() > 0.0025;
		updateVisuals(sl, w, ps, pr, true);
	}

	private static void castPolitePop(ServerLevel sl, Wolf w, ServerPlayer owner, LivingEntity tgt, PetState ps) {
		ps.popCd = 36;
		ps.atkAnim = 18;
		HeroArts.dealFairDamage(sl, owner, tgt, 12.5f, 10.0f);
		tgt.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 1, false, true, true));
		sl.sendParticles(DUST_SPARK, tgt.getX(), tgt.getY() + 1.0, tgt.getZ(), 22, 0.6, 0.5, 0.6, 0.06);
		sl.sendParticles(DUST_GOLD, tgt.getX(), tgt.getY() + 1.0, tgt.getZ(), 12, 0.5, 0.4, 0.5, 0.04);
		sl.playSound(null, tgt.blockPosition(), SoundEvents.FIREWORK_ROCKET_BLAST, SoundSource.PLAYERS, 0.75f, 1.35f);
	}

	private static void castMonocleArc(ServerLevel sl, Wolf w, ServerPlayer owner, List<LivingEntity> foes, PetState ps) {
		ps.arcCd = 170;
		ps.atkAnim = 22;
		Vec3 prev = w.position().add(0, 1.45, 0);
		int hits = 0;
		for (LivingEntity f : foes) {
			if (f.distanceTo(w) > 14.0) continue;
			Vec3 to = f.position().add(0, f.getBbHeight() * 0.5, 0);
			for (int i = 1; i <= 8; i++) {
				double u = i / 8.0;
				sl.sendParticles(DUST_SPARK, prev.x + (to.x - prev.x) * u, prev.y + (to.y - prev.y) * u, prev.z + (to.z - prev.z) * u, 2, 0.06, 0.06, 0.06, 0.01);
			}
			HeroArts.dealFairDamage(sl, owner, f, 11.5f, 9.0f);
			prev = to;
			if (++hits >= 4) break;
		}
		sl.playSound(null, w.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.55f, 1.55f);
	}

	private static void startUlt(ServerLevel sl, Wolf w, ServerPlayer owner, LivingEntity tgt, PetState ps) {
		ps.ultCd = 420;
		ps.ultTick = 44;
		ps.ultCenter = tgt.position();
		sl.playSound(null, w.blockPosition(), SoundEvents.CREEPER_PRIMED, SoundSource.PLAYERS, 0.75f, 1.35f);
		sl.playSound(null, w.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.75f, 1.3f);
		if (!of(owner).quiet && ThreadLocalRandom.current().nextInt(100) < 55) {
			say(owner, w, ULT_QUIPS[ThreadLocalRandom.current().nextInt(ULT_QUIPS.length)]);
		}
	}

	private static void tickUlt(ServerLevel sl, Wolf w, ServerPlayer owner, PetState ps) {
		ps.ultTick--;
		int el = 44 - ps.ultTick;
		Vec3 c = ps.ultCenter != null ? ps.ultCenter : w.position();

		if (el <= 24) {
			// Implosion vortex pulling regular hostiles inward! (ZERO block damage!)
			double r = Math.max(0.8, 5.2 - el * 0.18);
			for (int i = 0; i < 4; i++) {
				double a = el * 0.42 + i * (Math.PI * 0.5);
				sl.sendParticles(DUST_SPARK, c.x + Math.cos(a) * r, c.y + 0.9, c.z + Math.sin(a) * r, 3, 0.1, 0.2, 0.1, 0.02);
				sl.sendParticles(DUST_GOLD, c.x + Math.cos(-a) * (r * 0.7), c.y + 1.2, c.z + Math.sin(-a) * (r * 0.7), 2, 0.1, 0.15, 0.1, 0.02);
			}
			if (el % 6 == 0) {
				for (LivingEntity f : HeroArts.eligibleFoes(owner, w, sl, c, 7.5)) {
					if (!HeroArts.isBoss(f)) {
						Vec3 pull = c.subtract(f.position()).multiply(1, 0, 1);
						if (pull.lengthSqr() > 0.3) f.setDeltaMovement(pull.normalize().scale(0.38).add(0, 0.12, 0));
					}
				}
			}
		} else if (el == 26) {
			// GENTLEMAN'S SUPERNOVA IMPLOSION (Zero terrain damage, zero friendly fire!)
			sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1.0, c.z, 1, 0, 0, 0, 0);
			sl.sendParticles(DUST_SPARK, c.x, c.y + 1.0, c.z, 75, 2.6, 1.3, 2.6, 0.08);
			sl.sendParticles(DUST_GOLD, c.x, c.y + 1.1, c.z, 55, 2.4, 1.1, 2.4, 0.06);
			sl.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1.0, c.z, 35, 1.8, 1.0, 1.8, 0.14);
			sl.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.25f);
			sl.playSound(null, BlockPos.containing(c), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.7f, 1.35f);
			for (LivingEntity f : HeroArts.eligibleFoes(owner, w, sl, c, 7.8)) {
				HeroArts.dealFairDamage(sl, owner, f, 27.0f, 16.5f);
				if (!HeroArts.isBoss(f)) {
					Vec3 kb = f.position().subtract(c).multiply(1, 0, 1);
					if (kb.lengthSqr() > 0.01) f.setDeltaMovement(kb.normalize().scale(0.85).add(0, 0.45, 0));
				}
			}
		}
	}

	private static void updateVisuals(ServerLevel sl, Wolf w, PetState ps, Profile pr, boolean blinkOk) {
		ps.pal = activePalette(pr);
		String expr = "";
		if (ps.ultTick > 0 || ps.atkAnim > 0) expr = "charge";
		else if (ps.happyAnim > 0) expr = "happy";
		else if (blinkOk) {
			if (ps.blinkTicks > 0) { ps.blinkTicks--; expr = "blink"; }
			else if (--ps.blinkTimer <= 0) { ps.blinkTicks = 4; ps.blinkTimer = 75 + ThreadLocalRandom.current().nextInt(60); expr = "blink"; }
		}
		int state = 0;
		if (w.isOrderedToSit()) state |= ST_SIT;
		if (ps.walking) state |= ST_WALK;
		if (ps.atkAnim > 0) state |= ST_ATK;
		if (ps.happyAnim > 0) state |= ST_HAPPY;
		if (ps.ultTick > 0) state |= ST_ULT;

		if (state != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal) || !expr.equals(ps.lastSyncedExpr)) {
			for (int i = 0; i < PART_ROLES.length; i++) {
				String role = PART_ROLES[i];
				Entity pe = sl.getEntity(ps.parts.get(role));
				if (pe instanceof Display.ItemDisplay d) {
					d.setItemStack(partStack(role, i + 1, ps.pal, expr, state));
				}
			}
			ps.lastSyncedState = state;
			ps.lastSyncedPal = ps.pal;
			ps.lastSyncedExpr = expr;
		}
	}

	// ================================================================ INTERACTIONS
	private static void toggleSit(ServerPlayer p, Wolf w) {
		if (!w.isOrderedToSit() && Duel.blockSit(w)) {
			p.sendOverlayMessage(txt("Sir Sizzle refuses to sit during an active duel!", 0xFF8888, false));
			return;
		}
		boolean sit = !w.isOrderedToSit();
		w.setOrderedToSit(sit);
		w.setTarget(null);
		p.sendOverlayMessage(txt(sit ? "Sir Sizzle is pausing for a spot of tea." : "Sir Sizzle is walking beside you!", COLOR, false));
		w.level().playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.7f, sit ? 0.95f : 1.35f);
	}

	private static void petFollower(ServerPlayer p, Wolf w, PetState ps) {
		ps.happyAnim = 38;
		ServerLevel sl = p.level();
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.85, w.getZ(), 6, 0.4, 0.3, 0.4, 0.02);
		sl.playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.85f, 1.45f);
		int now = Life.now;
		if (now - PET_CD.getOrDefault(p.getUUID(), -99999) >= 600) {
			PET_CD.put(p.getUUID(), now);
			Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
			m.pets++;
			Bonds.gain(p.getUUID(), KEY, 2);
			Bonds.touch();
		}
		say(p, w, "Oh! Most kind of you! *tips silk tophat gracefully*");
	}

	private static boolean tryFeed(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		boolean fav = held.is(Items.COOKIE) || held.is(Items.SUGAR) || held.is(Items.SWEET_BERRIES) || held.is(Items.GLOW_BERRIES);
		boolean like = held.is(Items.CAKE) || held.is(Items.HONEY_BOTTLE) || held.is(Items.APPLE);
		boolean gift = held.is(Items.GUNPOWDER) || held.is(Items.COPPER_INGOT) || held.is(Items.AMETHYST_SHARD) || held.is(Items.GOLD_INGOT);
		if (!fav && !like && !gift) return false;

		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		long today = Hearts.day(p);
		if (gift) {
			if (m.lastGiftDay == today) {
				say(p, w, "One splendid gift per day is quite enough, my friend! Save that for tomorrow.");
				p.sendOverlayMessage(txt("one gift a day", 0xAAAAAA, false));
				return true;
			}
			m.lastGiftDay = today;
			if (!p.getAbilities().instabuild) held.shrink(1);
			Bonds.gain(p.getUUID(), KEY, 12);
			Bonds.touch();
			ps.happyAnim = 42;
			p.level().sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.85, w.getZ(), 8, 0.45, 0.35, 0.45, 0.02);
			p.level().playSound(null, w.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.9f, 1.45f);
			say(p, w, "Exquisite! A gentleman always appreciates fine taste!");
			return true;
		}
		if (m.lastFedDay == today) {
			say(p, w, "I couldn't possibly take another bite today—do save that biscuit for tomorrow!");
			p.sendOverlayMessage(txt("one meal a day", 0xAAAAAA, false));
			return true;
		}
		m.lastFedDay = today;
		if (!p.getAbilities().instabuild) held.shrink(1);
		if (w.getHealth() < w.getMaxHealth()) w.heal(20.0f);
		Bonds.gain(p.getUUID(), KEY, fav ? 10 : 5);
		Bonds.touch();
		ps.happyAnim = 40;
		p.level().sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.85, w.getZ(), 7, 0.45, 0.35, 0.45, 0.02);
		p.level().playSound(null, w.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.9f, 1.2f);
		say(p, w, fav ? "Splendid! Pairs wonderfully with afternoon tea!" : "Most delicious, thank you kindly!");
		return true;
	}

	private static void handleFaint(Wolf w, PetState ps, ServerPlayer owner) {
		if (w.level() instanceof ServerLevel sl) {
			sl.sendParticles(DUST_SPARK, w.getX(), w.getY() + 1.0, w.getZ(), 28, 0.6, 0.6, 0.6, 0.05);
			sl.playSound(null, w.blockPosition(), SoundEvents.CREEPER_HURT, SoundSource.PLAYERS, 0.85f, 1.15f);
			removeParts(sl, ps.parts);
		}
		PETS.remove(w.getUUID());
		w.discard();
		if (owner != null) {
			Profile pr = of(owner);
			int secs = faintSeconds(owner);
			pr.faintUntilTick = owner.level().getServer().overworld().getGameTime() + secs * 20L;
			touch();
			owner.sendSystemMessage(txt("Sir Sizzle politely excused himself to recharge (", 0xFF9AA8, false)
				.append(txt(secs + "s", 0xFFE680, true))
				.append(txt(" cooldown).", 0xFF9AA8, false)));
		}
	}

	// ================================================================ MENUS & ACTIONS
	public static void openMenu(ServerPlayer p) {
		Wolf w = findActivePet(p);
		boolean out = w != null;
		int bond = Roster.bondLevel(Bonds.of(p.getUUID(), KEY).pts);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		String modeStr = switch (fmode) { case 0 -> "Aggressive"; case 2 -> "Passive"; default -> "Neutral"; };

		List<DialogBody> body = List.of(
			new PlainMessage(txt("\u2726 MYTHICAL FOLLOWER", 0xF0C8FF, true).append(txt("  ·  Innate Tier V  ·  Bond " + bond + "/100", 0xE8F8EC, false)), 320),
			new PlainMessage(txt("A remarkably dapper, supercharged friendly Creeper wearing a golden monocle, tall silk tophat, and red bowtie. Zero block damage & zero friendly fire!", 0xBCEFC6, false), 320),
			new PlainMessage(txt("Status: ", 0xAAAAAA, false).append(txt(out ? (w.isOrderedToSit() ? "Taking tea" : "Strolling beside you") : "Polishing his monocle", out ? 0x7AFF9A : 0xCCCCCC, true))
				.append(txt("  ·  Combat: ", 0xAAAAAA, false)).append(txt(modeStr, 0xFFE680, true)), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		acts.add(btn(txt(out ? "Send Home" : "Call Sir Sizzle", out ? 0xFFAA88 : 0x7AFF9A, true), out ? "Send Sir Sizzle home" : "Summon Sir Sizzle", CODE_TOGGLE, 148));
		if (out) acts.add(btn(txt(w.isOrderedToSit() ? "Follow Me" : "Stay Here", 0x9EE8FF, false), "Toggle stay / follow", CODE_SIT, 148));
		acts.add(btn(txt("Wardrobe", 0xFFE680, false), "Shiny Gilded Storm & 4 dapper suits", CODE_WARDROBE, 148));
		acts.add(btn(txt("Settings", 0xBCEFC6, false), "Combat mode, keep up & effects", CODE_SETTINGS, 148));
		acts.add(btn(txt("<< Partner Wheel", 0xCCCCCC, false), "Back to Partners", CODE_BACK_PACK, 148));

		CommonDialogData cd = new CommonDialogData(txt("Sir Sizzle, the Gentleman Creeper", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openWardrobe(ServerPlayer p) {
		Profile pr = of(p);
		int gems = ChaosGem.score(p.level().getServer(), p, "bm.gems");
		List<DialogBody> body = List.of(
			new PlainMessage(txt("Sir Sizzle's Wardrobe  ·  Gems: " + gems, 0xFFE680, true), 320),
			new PlainMessage(txt("Unlock Gilded Storm (Shiny) or 4 tailored gentleman looks & his Static Aura.", 0xBCEFC6, false), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		if (pr.shinyOwned) {
			acts.add(btn(txt("Shiny: " + (pr.shinyOn ? "ON" : "OFF"), pr.shinyOn ? 0xFFE680 : 0xB0B0B0, pr.shinyOn), "Toggle Gilded Storm Shiny", CODE_SHINY_TOG, 148));
		} else {
			acts.add(btn(txt("Shiny (Locked)", 0x707080, false), "Use a Shiny Charm on Sir Sizzle to unlock.", CODE_WARDROBE, 148));
		}
		for (int i = 0; i < COSM_NAMES.length; i++) {
			boolean owned = i == 0 || ((pr.ownedCosmetics & (1 << i)) != 0);
			boolean active = !pr.shinyOn && pr.cosmetic == i;
			String lbl = (active ? "\u2714 " : "") + COSM_NAMES[i] + (owned ? "" : " (" + COSM_COSTS[i] + "G)");
			acts.add(btn(txt(lbl, COSM_COLS[i], active), owned ? "Equip attire" : "Buy for " + COSM_COSTS[i] + " Gems", CODE_COSM_BASE + i, 148));
		}
		acts.add(btn(txt(pr.auraOwned ? ("Static Aura: " + (pr.auraOn ? "ON" : "OFF")) : ("Static Aura (" + AURA_COST + "G)"), 0x72F4FF, pr.auraOn), "Crackling golden sparks", CODE_AURA, 148));
		acts.add(btn(txt("<< Back", 0xCCCCCC, false), "Back to menu", CODE_MENU, 148));

		CommonDialogData cd = new CommonDialogData(txt("Sir Sizzle · Wardrobe", 0xFFE680, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openSettings(ServerPlayer p) {
		Profile pr = of(p);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		List<DialogBody> body = List.of(new PlainMessage(txt("Configure Sir Sizzle's combat stance and effects.", 0xBCEFC6, false), 300));
		List<ActionButton> acts = List.of(
			btn(txt((fmode == 0 ? "\u2714 " : "") + "Aggressive", 0xFF8888, fmode == 0), "Engages hostiles automatically", CODE_MODE_AGG, 148),
			btn(txt((fmode == 1 ? "\u2714 " : "") + "Neutral", 0xFFE680, fmode == 1), "Defends you & fights what you hit", CODE_MODE_NEU, 148),
			btn(txt((fmode == 2 ? "\u2714 " : "") + "Passive", 0x9EE8FF, fmode == 2), "Never attacks", CODE_MODE_PAS, 148),
			btn(txt("Keep Up: " + (pr.keepUp ? "ON" : "OFF"), 0xA8F0C4, pr.keepUp), "Teleport to catch up when far away", CODE_KEEPUP, 148),
			btn(txt("Quiet Mode: " + (pr.quiet ? "ON" : "OFF"), 0xCCCCCC, pr.quiet), "Silence idle chatter", CODE_QUIET, 148),
			btn(txt("Particles: " + (pr.particles ? "ON" : "OFF"), 0x9EE8FF, pr.particles), "Toggle static spark particles", CODE_PARTICLES, 148),
			btn(txt("<< Back", 0xCCCCCC, false), "Back to menu", CODE_MENU, 148)
		);
		CommonDialogData cd = new CommonDialogData(txt("Sir Sizzle · Settings", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	public static boolean handleAction(ServerPlayer p, int code) {
		if (code < CODE_TOGGLE || code > CODE_MODE_PAS) return false;
		Profile pr = of(p);
		if (code == CODE_TOGGLE) { togglePet(p); return true; }
		if (code == CODE_MENU) { openMenu(p); return true; }
		if (code == CODE_SIT) { Wolf w = findActivePet(p); if (w != null) toggleSit(p, w); openMenu(p); return true; }
		if (code == CODE_HOME) { dismissAllFor(p); return true; }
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
			if (spendGems(p, SHINY_COST)) { pr.shinyOwned = true; pr.shinyOn = true; touch(); p.sendOverlayMessage(txt("Unlocked Sir Sizzle's Gilded Storm Shiny!", 0xFFE680, true)); }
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
		return Commands.literal("creeper")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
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
				pr.shinyOwned = true; pr.shinyOn = !pr.shinyOn; touch();
				ctx.getSource().sendSuccess(() -> txt("Sir Sizzle Shiny: " + (pr.shinyOn ? "ON" : "OFF"), 0xFFE680, false), false);
				return 1;
			}))
			.then(Commands.literal("reset").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				dismissAllFor(p);
				DATA.players.remove(p.getUUID().toString());
				touch();
				ctx.getSource().sendSuccess(() -> txt("Reset Sir Sizzle profile.", 0xCCCCCC, false), false);
				return 1;
			}));
	}

	private static void say(ServerPlayer p, Wolf w, String line) {
		if (p == null || w == null) return;
		Speech.say(w, KEY, "Sir Sizzle", COLOR, line, p, Chatter.Kind.IDLE);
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
