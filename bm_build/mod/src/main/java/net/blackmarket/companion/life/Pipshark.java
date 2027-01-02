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
 * 8.3e: CHOMPING PIPSHARK — Mythical Follower #82.
 *
 * - Innate Tier V Mythical follower (no Queen Ava's Honours required, excluded from Ava's Honours,
 *   animated iridescent opal borders in Party HUD & Follower Dex).
 * - Post-Game Hard-Mode Unlock: good, adorable schooling counterpart to the Chomping Sawshark.
 *   Requires carrying the Sawtooth Token (`tok_saw`, inventory OR Rat Pack — NEVER consumed!).
 * - Signature Schooling Mechanic (Wishiwashi-inspired):
 *     Idles as an adorable tiny deep-sea baby shark with 2 orbiting minnows. The moment combat
 *     begins (when HP > 28%, or when forced in Settings), dozens of glowing spectral fish swirl in
 *     and assemble into a massive towering ABYSSAL SCHOOL LEVIATHAN! Below 28% HP the school scatters
 *     back into tiny brave Pipshark until healed above 50%.
 */
public final class Pipshark {
	private Pipshark() {}

	public static final String KEY           = "pipshark";
	public static final String HOST_TAG      = "bm.pspet";
	public static final String ITEM_ID       = "pipshark_tooth";
	public static final String DOLL_ID       = "ps_doll";
	public static final String GOLD_DOLL_ID  = "ps_gold_doll";
	public static final int    COLOR         = 0x4CE4F2;

	// Action trigger codes: 101000..101029
	public static final int CODE_TOGGLE      = 101000;
	public static final int CODE_MENU        = 101001;
	public static final int CODE_SIT         = 101002;
	public static final int CODE_HOME        = 101003;
	public static final int CODE_BACK_PACK   = 101004;
	public static final int CODE_SWAP        = 101005; // Full House swap -> send Pipshark home -> p282/call
	public static final int CODE_WARDROBE    = 101006;
	public static final int CODE_SETTINGS    = 101007;
	public static final int CODE_SHINY_BUY   = 101008;
	public static final int CODE_SHINY_TOG   = 101009;
	public static final int CODE_COSM_BASE   = 101010; // 101010..101014 (0=default, 1..4 palettes)
	public static final int CODE_AURA        = 101015;
	public static final int CODE_QUIET       = 101016;
	public static final int CODE_KEEPUP      = 101017;
	public static final int CODE_PARTICLES   = 101018;
	public static final int CODE_MODE_AGG    = 101019;
	public static final int CODE_MODE_NEU    = 101020;
	public static final int CODE_MODE_PAS    = 101021;
	public static final int CODE_FORM_CYCLE  = 101022; // 0=Auto (School in combat), 1=Always Solo, 2=Always School

	public static final int ST_SIT    = 1 << 0;
	public static final int ST_WALK   = 1 << 1;
	public static final int ST_ATK    = 1 << 2;
	public static final int ST_HAPPY  = 1 << 3;
	public static final int ST_SCHOOL = 1 << 4;
	public static final int ST_ULT    = 1 << 5;

	private static final String[] PART_ROLES = { "body", "head", "tail", "fins", "flankl", "flankr" };
	private static final String[] COSM_NAMES = {
		"Reef Cerulean (Default)", "Crimson Coral", "Midnight Biolume", "Golden Koi", "Glacier Orca"
	};
	private static final int[] COSM_COSTS = { 0, 12, 14, 16, 14 };
	private static final int[] COSM_COLS  = { 0x4CE4F2, 0xF56E5E, 0x6A86FF, 0xFFD25A, 0x9CE8FF };
	private static final int SHINY_COST   = 24;
	private static final int AURA_COST    = 18;

	private static final DustParticleOptions DUST_AQUA  = new DustParticleOptions(0x4CF2FF, 1.35f);
	private static final DustParticleOptions DUST_DEEP  = new DustParticleOptions(0x1E6CA8, 1.45f);
	private static final DustParticleOptions DUST_PEARL = new DustParticleOptions(0xE8FDFF, 1.25f);

	private static final String[] IDLE_QUIPS = {
		"*blub-blub!* (Pipshark does a happy barrel roll in mid-air while two minnows applaud)",
		"*chomp!* (he snaps at a passing bubble and looks extraordinarily proud of himself)",
		"(dozens of faint spectral fish shimmer behind him for half a second, just making sure you're safe)",
		"*pip-pip!* (his luminous side stripes blink in rhythm like a tiny ocean lantern)",
		"(he nudges your hand gently with his stubby snout — smells like ocean breeze and kelp!)"
	};
	private static final String[] SCHOOL_QUIPS = {
		"*ROOOAAR-BLUB!!* (fifty luminous fish lock into Leviathan formation around tiny Pipshark!)",
		"(the School Leviathan's jaws snap shut with the thunder of a breaking wave!)",
		"*CHOMP!* (a swirling vortex of glowing minnows rallies behind the little shark!)"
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
		int formMode; // 0=Auto, 1=Solo, 2=School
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
		SAVE_PATH = s.getWorldPath(LevelResource.ROOT).resolve("bmcompanion_pipshark.json");
		DATA = new SaveBlob();
		if (Files.exists(SAVE_PATH)) {
			try {
				SaveBlob b = GSON.fromJson(Files.readString(SAVE_PATH, StandardCharsets.UTF_8), SaveBlob.class);
				if (b != null && b.players != null) DATA = b;
			} catch (Exception e) {
				BMCompanion.LOG.warn("Pipshark: failed reading save file", e);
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
		boolean school;
		int schoolHold; // keeps School form up for ~5s after last combat action
		int tick;
		int chompCd, undertowCd, ultCd, chatterCd = 460;
		int atkAnim, happyAnim, ultTick;
		Vec3 ultCenter;
		int blinkTimer = 80, blinkTicks;
		int lastSyncedState = -1;
		String lastSyncedPal = "";
		String lastSyncedExpr = "";
		boolean lastSyncedSchool;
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
		ServerTickEvents.END_SERVER_TICK.register(Pipshark::tick);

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
			if (entity instanceof Interaction inter && inter.entityTags().contains("bm.ps_wild_hit")) {
				return handleWildClick(sp, inter);
			}
			Wolf w = resolvePipWolf(entity);
			if (w == null) return InteractionResult.PASS;
			if (w.entityTags().contains(Rooms.PET)) {
				sp.sendOverlayMessage(txt("Chomping Pipshark is happily splashing around at home!", COLOR, false));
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
	public static boolean hasSawtoothToken(ServerPlayer p) {
		if (p == null) return false;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack it = p.getInventory().getItem(i);
			if ("tok_saw".equals(ChaosGem.bmId(it))) return true;
		}
		return Stash.count(p, "tok_saw") > 0;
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

	public static Wolf resolvePipWolf(Entity e) {
		if (e instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		if (e != null && e.getVehicle() instanceof Wolf w && w.entityTags().contains(HOST_TAG)) return w;
		return null;
	}

	public static boolean isPipHost(Entity e) { return resolvePipWolf(e) != null; }

	public static void onGamemodeChange(ServerPlayer p, net.minecraft.world.level.GameType gm) {
		Wolf w = findActivePet(p);
		if (w == null) return;
		String line = switch (gm) {
			case CREATIVE -> "*blub?!* You're swimming through the SKY now?! Race you!";
			case SPECTATOR -> "*pip?* (Pipshark pokes at the empty air where you used to be, baffled)";
			case ADVENTURE -> "*chomp!* Careful paws, careful fins! I've got the whole school on standby!";
			default -> "*blub-blub!* Back to splashing on solid ground together!";
		};
		say(p, w, line, "happy");
	}

	public static ItemStack makeSummonItem() {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.CUSTOM_NAME, txt("Pipshark's Luminous Tooth", COLOR, true));
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", ITEM_ID));
		st.set(DataComponents.MAX_STACK_SIZE, 1);
		st.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		List<Component> lore = List.of(
			txt("\u2726 Mythical Follower  ·  Innate Tier V", 0xF0C8FF, false),
			txt("Tiny deep-sea Pipshark that rallies an entire Abyssal School Leviathan in battle!", 0xA8E8F4, false),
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
		p.addTag("bm.psmet");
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
				.append(txt("Chomping Pipshark", COLOR, true))
				.append(txt(" splashed straight into your heart! (Innate Tier V Mythical — right-click Pipshark's Luminous Tooth or use the Partner Wheel to summon!)", 0xD8F6FA, false)));
			p.level().playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 0.85f, 1.25f);
		}
	}

	public static void row(ServerPlayer p, ListTag acts) {
		if (!owns(p)) return;
		boolean out = isOut(p);
		acts.add(OwnShadow.button(out ? "Send Pipshark home" : "Call Pipshark", out ? "#c8c8c8" : "#4ce4f2",
			out ? "Chomping Pipshark dives back to the deep" : "Summon Chomping Pipshark (Innate Tier V Mythical)", CODE_TOGGLE));
		acts.add(OwnShadow.button("\u2699 Menu", "white", "Open Pipshark's menu, Wardrobe & Settings", CODE_MENU));
		if (packed(p)) {
			acts.add(OwnShadow.button("Take Tooth", "gray", "Take Pipshark's Luminous Tooth off the Rat Pack", CODE_BACK_PACK));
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
			p.sendOverlayMessage(txt("You haven't befriended Chomping Pipshark yet.", 0xFF8888, false));
			return false;
		}
		if (isOut(p)) return true;

		Profile pr = of(p);
		long now = sl.getServer().overworld().getGameTime();
		if (pr.faintUntilTick > now) {
			long sec = Math.max(1L, (pr.faintUntilTick - now + 19L) / 20L);
			p.sendOverlayMessage(txt("Chomping Pipshark is regrouping his school (" + sec + "s left).", COLOR, false));
			return false;
		}

		if (isCrewFull(p)) {
			sl.getServer().getCommands().performPrefixedCommand(
				sl.getServer().createCommandSourceStack().withEntity(p).withSuppressedOutput(),
				"function bm:p282/ask/pipshark"
			);
			return false;
		}

		Vec3 spawn = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(2.1)).add(0, 0.25, 0);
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
		w.setCustomName(txt("Chomping Pipshark", COLOR, true));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag("bm.pet");
		w.addTag("bm.f_pipshark");
		w.addTag("bm.no_vanilla_snd");
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
		w.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, Integer.MAX_VALUE, 0, false, false, false));
		w.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, Integer.MAX_VALUE, 1, false, false, false));

		// Tier V Mythical stats (matches Honours.applyElevatedHonour Tier V)
		if (w.getAttribute(Attributes.MAX_HEALTH) != null) w.getAttribute(Attributes.MAX_HEALTH).setBaseValue(96.0);
		if (w.getAttribute(Attributes.ARMOR) != null) w.getAttribute(Attributes.ARMOR).setBaseValue(19.0);
		if (w.getAttribute(Attributes.ARMOR_TOUGHNESS) != null) w.getAttribute(Attributes.ARMOR_TOUGHNESS).setBaseValue(8.0);
		if (w.getAttribute(Attributes.ATTACK_DAMAGE) != null) w.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(11.0);
		if (w.getAttribute(Attributes.MOVEMENT_SPEED) != null) w.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.37);
		w.setHealth(w.getMaxHealth());

		int pid = ChaosGem.score(sl.getServer(), p, "bm.pid");
		if (pid != 0) setScore(sl.getServer(), w, "bm.pid", pid);
		int fmode = ChaosGem.score(sl.getServer(), p, "bm.fmode");
		setScore(sl.getServer(), w, "bm.fmode", Math.clamp(fmode, 0, 2));

		sl.addFreshEntity(w);
		PetState ps = new PetState(p.getUUID(), w.getYRot(), false);
		ps.pal = activePalette(pr);
		ps.school = (pr.formMode == 2);
		PETS.put(w.getUUID(), ps);
		spawnRigParts(sl, w, ps);

		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		Bonds.noteMet(sl.getServer(), m);

		EntranceVfx.playArrive(sl, KEY, spawn);
		say(p, w, "*blub-blub!* Ready to swim and chomp!", "happy");
		return true;
	}

	private static boolean isCrewFull(ServerPlayer p) {
		int n = Crew.mine(p, 128).size();
		if (OwnShadow.out(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains("bm.oshpet"))) n++;
		if (OwnElite.out(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains("bm.oepet"))) n++;
		if (WorldEnd.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(WorldEnd.HOST_TAG))) n++;
		if (CeruleanMaw.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(CeruleanMaw.HOST_TAG))) n++;
		if (StarMage.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(StarMage.HOST_TAG))) n++;
		if (Chubby.isOut(p) && Crew.mine(p, 128).stream().noneMatch(e -> e.entityTags().contains(Chubby.HOST_TAG))) n++;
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
		w.setCustomName(txt("Chomping Pipshark", COLOR, true));
		w.setCustomNameVisible(false);
		w.addTag(HOST_TAG);
		w.addTag(Rooms.PET);
		w.addTag("bm.f_pipshark");
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, Integer.MAX_VALUE, 0, false, false, false));
		sl.addFreshEntity(w);
		PetState ps = new PetState(ow, yaw, true);
		ps.pal = activePalette(of(ow));
		ps.school = false;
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

	// ================================================================ RIG PARTS (SOLO <-> SCHOOL)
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

	private static String modelFor(String role, String pal, String expr, boolean school) {
		if (school) return "ps_s" + role + "_" + pal;
		if (role.equals("head") && !expr.isEmpty()) return "ps_head_" + pal + "_" + expr;
		return "ps_" + role + "_" + pal;
	}

	private static ItemStack partStack(String role, int roleIdx, String pal, String expr, boolean school, int stateBits) {
		ItemStack st = new ItemStack(Items.PAPER);
		st.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", modelFor(role, pal, expr, school)));
		CompoundTag t = new CompoundTag();
		t.putInt("ps", roleIdx);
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
			d.setPos(w.getX(), w.getY() + ps.height, w.getZ());
			d.setNoGravity(true);
			d.addTag("bm.ps_part");
			d.addTag("bm.ps_role_" + role);
			d.setItemStack(partStack(role, i + 1, ps.pal, "", ps.school, ps.school ? ST_SCHOOL : 0));
			d.setItemTransform(ItemDisplayContext.FIXED);
			((DisplayAccess) d).bm$setInterpolation(2);
			((DisplayAccess) d).bm$setGlide(2);
			applyPartTransform(d, role, ps.yaw, ps.school);
			sl.addFreshEntity(d);
			ps.parts.put(role, d.getUUID());
		}
		ps.lastSyncedPal = ps.pal;
		ps.lastSyncedExpr = "";
		ps.lastSyncedSchool = ps.school;
		ps.lastSyncedState = ps.school ? ST_SCHOOL : 0;
	}

	private static void applyPartTransform(Display.ItemDisplay d, String role, float yawDeg, boolean school) {
		float sc = school ? 1.55f : 0.78f;
		float u = sc / 16.0f;
		// Offsets in local shark frame (facing -Z):
		float lx = 0f, ly = 0f, lz = 0f;
		if (school) {
			switch (role) {
				case "body"   -> { ly = 0.55f; }
				case "head"   -> { ly = 0.55f; lz = -8.5f * u; }
				case "tail"   -> { ly = 0.55f; lz = 13.5f * u; }
				case "fins"   -> { ly = 0.55f; }
				case "flankl" -> { lx = 15.5f * u; ly = 0.65f; lz = 2.0f * u; }
				case "flankr" -> { lx = -15.5f * u; ly = 0.65f; lz = 2.0f * u; }
			}
		} else {
			switch (role) {
				case "body"   -> { ly = 0.12f; }
				case "head"   -> { ly = 0.12f; lz = -3.8f * u; }
				case "tail"   -> { ly = 0.12f; lz = 5.4f * u; }
				case "fins"   -> { ly = 0.12f; }
				case "flankl" -> { lx = 7.5f * u; ly = 0.24f; lz = 1.5f * u; }
				case "flankr" -> { lx = -7.5f * u; ly = 0.24f; lz = -1.5f * u; }
			}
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
			double baseY = w.getY() + (ps.school ? 0.95 : 0.68);
			for (int i = 0; i < PART_ROLES.length; i++) {
				String role = PART_ROLES[i];
				UUID pid = ps.parts.get(role);
				Entity pe = pid != null ? level.getEntity(pid) : null;
				if (pe instanceof Display.ItemDisplay d) {
					d.setPos(w.getX(), baseY, w.getZ());
					applyPartTransform(d, role, ps.yaw, ps.school);
				}
			}
		}
	}

	// ================================================================ WILD ENCOUNTER (Sawtooth Token)
	public static boolean startWildEncounter(ServerPlayer p, boolean force) {
		if (p == null || !(p.level() instanceof ServerLevel sl)) return false;
		if (!force && (owns(p) || !hasSawtoothToken(p) || WILD.containsKey(p.getUUID()))) return false;
		Vec3 fwd = p.getLookAngle().multiply(1, 0, 1);
		if (fwd.lengthSqr() < 0.01) fwd = new Vec3(0, 0, 1);
		fwd = fwd.normalize();
		Vec3 spot = p.position().add(fwd.scale(7.5));
		BlockPos bp = BlockPos.containing(spot);
		int sy = sl.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, bp.getX(), bp.getZ());
		Vec3 anchor = new Vec3(bp.getX() + 0.5, Math.max(sy, p.getY()) + 0.85, bp.getZ() + 0.5);

		if (WILD.containsKey(p.getUUID())) cleanupWild(WILD.remove(p.getUUID()));
		WildEncounter we = new WildEncounter(sl, p.getUUID(), anchor, p.getYRot() + 180f);

		for (int i = 0; i < PART_ROLES.length; i++) {
			String role = PART_ROLES[i];
			Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(sl, EntitySpawnReason.MOB_SUMMONED);
			if (d == null) continue;
			d.setPos(anchor.x, anchor.y, anchor.z);
			d.setNoGravity(true);
			d.addTag("bm.ps_wild");
			d.setItemStack(partStack(role, i + 1, "std", "happy", false, ST_HAPPY));
			d.setItemTransform(ItemDisplayContext.FIXED);
			applyPartTransform(d, role, we.yaw, false);
			sl.addFreshEntity(d);
			we.parts.put(role, d.getUUID());
		}

		Interaction inter = EntityTypes.INTERACTION.create(sl, EntitySpawnReason.MOB_SUMMONED);
		if (inter != null) {
			inter.setPos(anchor.x, anchor.y - 0.3, anchor.z);
			inter.addTag("bm.ps_wild_hit");
			sl.addFreshEntity(inter);
			we.hitboxId = inter.getUUID();
		}

		WILD.put(p.getUUID(), we);
		sl.sendParticles(ParticleTypes.SPLASH, anchor.x, anchor.y, anchor.z, 36, 0.8, 0.5, 0.8, 0.14);
		sl.sendParticles(DUST_AQUA, anchor.x, anchor.y + 0.3, anchor.z, 24, 0.7, 0.5, 0.7, 0.03);
		sl.playSound(null, BlockPos.containing(anchor), SoundEvents.DOLPHIN_PLAY, SoundSource.PLAYERS, 1.0f, 1.25f);
		p.sendSystemMessage(txt("\u2726 Your Sawtooth Token chimes softly — a tiny glowing ", 0xA8E8F4, false)
			.append(txt("Chomping Pipshark", COLOR, true))
			.append(txt(" is splashing happily nearby! Right-click it to befriend it!", 0xA8E8F4, false)));
		return true;
	}

	private static InteractionResult handleWildClick(ServerPlayer p, Interaction inter) {
		WildEncounter match = null;
		UUID ownerKey = null;
		for (var e : WILD.entrySet()) {
			if (inter.getUUID().equals(e.getValue().hitboxId)) { match = e.getValue(); ownerKey = e.getKey(); break; }
		}
		if (match == null) { inter.discard(); return InteractionResult.SUCCESS; }
		// 8.3i: Multi-step Kaiju-caliber Abyssal Schooling Trial!
		if (match.stage == 0) {
			if (!hasSawtoothToken(p) && !owns(p)) {
				p.sendOverlayMessage(txt("Pipshark peeks shyly — carry the Sawtooth Token (inventory or Rat Pack) to earn its trust!", COLOR, false));
				return InteractionResult.SUCCESS;
			}
			int fish = countFish(p);
			int pris = countPrism(p);
			if (fish < 8 || pris < 4) {
				p.sendSystemMessage(txt("\u2726 Pipshark circles warily! ", COLOR, true)
					.append(txt("Prove you can feed the whole school: bring ", 0xA8E8F4, false))
					.append(txt("8 Raw Fish (Cod/Salmon/Tropical) + 4 Prismarine Shards/Crystals (or 1 Heart of the Sea)", 0xFFE680, true))
					.append(txt(" and right-click it — then prepare for an Abyssal Ambush!", 0xA8E8F4, false)));
				return InteractionResult.SUCCESS;
			}
			if (!p.getAbilities().instabuild) { consumeFish(p, 8); consumePrism(p, 4); }
			match.stage = 1;
			match.level.playSound(null, BlockPos.containing(match.anchor), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.7f, 1.35f);
			match.level.sendParticles(ParticleTypes.SPLASH, match.anchor.x, match.anchor.y + 0.6, match.anchor.z, 55, 1.5, 0.8, 1.5, 0.25);
			for (int i = 0; i < 4; i++) {
				double a = i * (Math.PI * 0.5);
				Mob foe = (i < 2 ? EntityTypes.GUARDIAN : EntityTypes.DROWNED).create(match.level, EntitySpawnReason.EVENT);
				if (foe != null) {
					foe.setPos(match.anchor.x + Math.cos(a) * 5.0, match.anchor.y + 0.5, match.anchor.z + Math.sin(a) * 5.0);
					foe.setCustomName(txt(i < 2 ? "Abyssal School-Guard" : "Trench Raider", 0x4CE4F2, false));
					foe.addTag("bm.seen");
					foe.setTarget(p);
					match.level.addFreshEntity(foe);
					match.ambush.add(foe.getUUID());
				}
			}
			p.sendSystemMessage(txt("\u2726 THE ABYSSAL SCHOOL SURGES! ", COLOR, true)
				.append(txt("Defeat the 4 deep-sea guardians to prove you can swim with the Leviathan, then click Pipshark!", 0xC8F6FF, false)));
			return InteractionResult.SUCCESS;
		}
		if (match.stage == 1) {
			final WildEncounter fm = match;
			long alive = fm.ambush.stream().filter(id -> { Entity e = fm.level.getEntity(id); return e != null && e.isAlive(); }).count();
			if (alive > 0) {
				p.sendOverlayMessage(txt("Defeat the " + alive + " remaining Abyssal guardian(s) to earn Pipshark's trust!", 0xFFE680, false));
				return InteractionResult.SUCCESS;
			}
			match.stage = 2;
		}
		WILD.remove(ownerKey);
		cleanupWild(match);
		grantTo(p, true);
		return InteractionResult.SUCCESS;
	}

	private static int countFish(ServerPlayer p) {
		int c = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(Items.COD) || s.is(Items.SALMON) || s.is(Items.TROPICAL_FISH)) c += s.getCount();
		}
		return c;
	}
	private static int countPrism(ServerPlayer p) {
		int c = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(Items.PRISMARINE_SHARD) || s.is(Items.PRISMARINE_CRYSTALS)) c += s.getCount();
			else if (s.is(Items.HEART_OF_THE_SEA)) c += s.getCount() * 8;
		}
		return c;
	}
	private static void consumeFish(ServerPlayer p, int rem) {
		for (int i = 0; i < p.getInventory().getContainerSize() && rem > 0; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(Items.COD) || s.is(Items.SALMON) || s.is(Items.TROPICAL_FISH)) { int t = Math.min(rem, s.getCount()); s.shrink(t); rem -= t; }
		}
	}
	private static void consumePrism(ServerPlayer p, int rem) {
		for (int i = 0; i < p.getInventory().getContainerSize() && rem > 0; i++) {
			ItemStack s = p.getInventory().getItem(i);
			if (s.is(Items.PRISMARINE_SHARD) || s.is(Items.PRISMARINE_CRYSTALS)) { int t = Math.min(rem, s.getCount()); s.shrink(t); rem -= t; }
			else if (s.is(Items.HEART_OF_THE_SEA)) { s.shrink(1); rem = 0; }
		}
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

		// Full House deferred call
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.entityTags().contains("bm.ps_call")) {
				p.removeTag("bm.ps_call");
				summonPet(p);
			}
			// Natural wild encounter when carrying Sawtooth Token near water/ocean/rain
			if (globalTick % 200 == 47 && !owns(p) && !WILD.containsKey(p.getUUID())
				&& p.level().dimension() == net.minecraft.world.level.Level.OVERWORLD
				&& hasSawtoothToken(p)) {
				long now = p.level().getGameTime();
				if (now - LAST_WILD_ATTEMPT.getOrDefault(p.getUUID(), -9999L) > 2400L) {
					LAST_WILD_ATTEMPT.put(p.getUUID(), now);
					String bio = p.level().getBiome(p.blockPosition()).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
					long tod = p.level().getDefaultClockTime() % 24000L;
					boolean deepOcean = bio.contains("deep") && bio.contains("ocean");
					boolean nightOrStorm = p.level().isRaining() || tod >= 13000L;
					if (deepOcean && nightOrStorm && ThreadLocalRandom.current().nextInt(100) < 12) {
						startWildEncounter(p, false);
					}
				}
			}
		}

		// Tick wild encounters
		for (var e : List.copyOf(WILD.entrySet())) {
			WildEncounter we = e.getValue();
			we.tick++;
			if (we.tick > 2400) { cleanupWild(WILD.remove(e.getKey())); continue; }
			we.yaw += 1.6f;
			for (String role : PART_ROLES) {
				Entity pe = we.level.getEntity(we.parts.get(role));
				if (pe instanceof Display.ItemDisplay d) applyPartTransform(d, role, we.yaw, false);
			}
			if (we.tick % 10 == 0) {
				we.level.sendParticles(ParticleTypes.BUBBLE_POP, we.anchor.x, we.anchor.y + 0.2, we.anchor.z, 3, 0.5, 0.3, 0.5, 0.02);
				we.level.sendParticles(DUST_AQUA, we.anchor.x, we.anchor.y + 0.25, we.anchor.z, 2, 0.45, 0.25, 0.45, 0.01);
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
						KeepUp.fellBehind(left, KEY, "Chomping Pipshark", COLOR);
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
			if (ps.tick % 40 == 0) ps.yaw += 8f;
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
				else KeepUp.fellBehind(owner, KEY, "Chomping Pipshark", COLOR);
				return;
			}
			double d2 = w.distanceToSqr(owner);
			if (d2 > 96 * 96) {
				removeParts(sl, ps.parts); Crew.release(w);
				for (Entity pass : new ArrayList<>(w.getPassengers())) pass.discard();
				w.discard(); PETS.remove(w.getUUID());
				KeepUp.fellBehind(owner, KEY, "Chomping Pipshark", COLOR);
				return;
			}
			if (d2 > 34 * 34 && (KeepUp.enabled(owner) || pr.keepUp) && KeepUp.onSafeGround(owner)) {
				Vec3 to = owner.position().add(1.5, 0.2, 1.5);
				w.teleportTo(to.x, to.y, to.z);
			}
		}

		// Minutes together tracking for Dex
		if (ps.tick % 1200 == 0) {
			Bonds.Memo m = Bonds.of(owner.getUUID(), KEY);
			m.minutesTogether++;
			Bonds.touch();
		}

		// Passive gentle regen
		if (ps.tick % 40 == 0 && w.getHealth() < w.getMaxHealth()) w.heal(1.5f);

		// Determine School Leviathan state (Wishiwashi-style!)
		int fmode = HeroArts.battleMode(s, owner, w);
		List<LivingEntity> foes = (fmode == 2 || w.isOrderedToSit()) ? List.of() : HeroArts.eligibleFoes(owner, w, sl, w.position(), 20.0);
		boolean hasFoe = !foes.isEmpty();
		if (hasFoe) ps.schoolHold = 110;
		else if (ps.schoolHold > 0) ps.schoolHold--;

		float hpFrac = w.getHealth() / Math.max(1f, w.getMaxHealth());
		boolean wantSchool;
		if (pr.formMode == 1) wantSchool = false;
		else if (pr.formMode == 2) wantSchool = true;
		else {
			if (ps.school && hpFrac < 0.28f) wantSchool = false; // Wishiwashi scatter when low!
			else if (!ps.school && hpFrac < 0.50f && !hasFoe) wantSchool = false;
			else wantSchool = (hasFoe || ps.schoolHold > 0 || ps.ultTick > 0) && hpFrac >= 0.28f;
		}
		if (wantSchool != ps.school) {
			ps.school = wantSchool;
			onSchoolShift(sl, w, owner, ps);
		}

		// Combat!
		if (ps.chompCd > 0) ps.chompCd--;
		if (ps.undertowCd > 0) ps.undertowCd--;
		if (ps.ultCd > 0) ps.ultCd--;
		if (ps.atkAnim > 0) ps.atkAnim--;
		if (ps.happyAnim > 0) ps.happyAnim--;

		if (ps.ultTick > 0) {
			tickUlt(sl, w, owner, ps);
		} else if (hasFoe && !w.isOrderedToSit()) {
			LivingEntity tgt = HeroArts.pickBestTarget(foes, w);
			if (tgt != null) {
				ps.yaw = (float) Math.toDegrees(Math.atan2(-(tgt.getX() - w.getX()), tgt.getZ() - w.getZ()));
				w.setTarget(tgt);
				if (ps.ultCd <= 0 && ps.school) {
					startUlt(sl, w, owner, tgt, ps);
				} else if (ps.undertowCd <= 0 && foes.size() >= 2) {
					castUndertow(sl, w, owner, foes, ps);
				} else if (ps.chompCd <= 0 && w.distanceTo(tgt) <= (ps.school ? 5.8 : 3.6)) {
					castChomp(sl, w, owner, tgt, ps);
				}
			}
		} else {
			ps.yaw = w.getYRot();
		}

		// Ambient bubbles & menacing abyssal leviathan pressure aura in School mode!
		if (pr.particles && ps.tick % (ps.school ? 4 : 14) == 0) {
			double rad = ps.school ? 1.35 : 0.45;
			sl.sendParticles(ParticleTypes.BUBBLE_POP, w.getX(), w.getY() + (ps.school ? 1.1 : 0.7), w.getZ(), ps.school ? 6 : 1, rad, 0.45, rad, 0.04);
			if (ps.school) {
				sl.sendParticles(DUST_DEEP, w.getX(), w.getY() + 0.65, w.getZ(), 8, 1.1, 0.4, 1.1, 0.03);
				sl.sendParticles(ParticleTypes.SQUID_INK, w.getX(), w.getY() + 0.75, w.getZ(), 3, 0.85, 0.35, 0.85, 0.02);
			}
			if (pr.auraOwned && pr.auraOn) {
				sl.sendParticles(DUST_AQUA, w.getX(), w.getY() + 1.0, w.getZ(), 3, rad, 0.5, rad, 0.02);
			}
		}

		// Idle chatter
		if (!pr.quiet && !hasFoe && !w.isOrderedToSit()) {
			if (ps.chatterCd > 0) ps.chatterCd--;
			if (ps.chatterCd <= 0 && w.distanceTo(owner) < 16 && Chatter.quiet(owner)) {
				ps.chatterCd = 1100 + ThreadLocalRandom.current().nextInt(600);
				say(owner, w, IDLE_QUIPS[ThreadLocalRandom.current().nextInt(IDLE_QUIPS.length)], "happy");
			}
		}

		ps.walking = w.getDeltaMovement().horizontalDistanceSqr() > 0.0025;
		updateVisuals(sl, w, ps, pr, true);
	}

	private static void onSchoolShift(ServerLevel sl, Wolf w, ServerPlayer owner, PetState ps) {
		double x = w.getX(), y = w.getY() + 0.9, z = w.getZ();
		if (ps.school) {
			sl.sendParticles(ParticleTypes.SPLASH, x, y, z, 55, 1.3, 0.9, 1.3, 0.22);
			sl.sendParticles(DUST_AQUA, x, y, z, 36, 1.2, 0.8, 1.2, 0.05);
			sl.sendParticles(ParticleTypes.BUBBLE_POP, x, y, z, 28, 1.2, 0.7, 1.2, 0.06);
			sl.playSound(null, w.blockPosition(), SoundEvents.ELDER_GUARDIAN_CURSE, SoundSource.PLAYERS, 0.45f, 1.55f);
			sl.playSound(null, w.blockPosition(), SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.95f, 0.95f);
			if (!of(owner).quiet && ThreadLocalRandom.current().nextInt(100) < 45) {
				say(owner, w, SCHOOL_QUIPS[ThreadLocalRandom.current().nextInt(SCHOOL_QUIPS.length)], "angry");
			}
		} else {
			sl.sendParticles(ParticleTypes.BUBBLE_POP, x, y, z, 30, 1.1, 0.7, 1.1, 0.08);
			sl.sendParticles(DUST_PEARL, x, y, z, 18, 0.8, 0.5, 0.8, 0.04);
			sl.playSound(null, w.blockPosition(), SoundEvents.DOLPHIN_SPLASH, SoundSource.PLAYERS, 0.8f, 1.45f);
		}
	}

	private static void castChomp(ServerLevel sl, Wolf w, ServerPlayer owner, LivingEntity tgt, PetState ps) {
		ps.chompCd = ps.school ? 32 : 44;
		ps.atkAnim = 16;
		float raw = ps.school ? 13.5f : 7.0f;
		HeroArts.dealFairDamage(sl, owner, tgt, raw, 10.5f);
		tgt.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1, false, true, true));
		sl.sendParticles(ParticleTypes.SPLASH, tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 20, 0.5, 0.4, 0.5, 0.14);
		sl.sendParticles(DUST_AQUA, tgt.getX(), tgt.getY() + 0.9, tgt.getZ(), 14, 0.45, 0.35, 0.45, 0.04);
		sl.playSound(null, tgt.blockPosition(), SoundEvents.EVOKER_FANGS_ATTACK, SoundSource.PLAYERS, 0.85f, ps.school ? 0.85f : 1.35f);
	}

	private static void castUndertow(ServerLevel sl, Wolf w, ServerPlayer owner, List<LivingEntity> foes, PetState ps) {
		ps.undertowCd = 200;
		ps.atkAnim = 20;
		Vec3 c = w.position().add(0, 0.6, 0);
		for (int i = 0; i < 24; i++) {
			double a = (i / 24.0) * Math.PI * 2.0;
			sl.sendParticles(DUST_AQUA, c.x + Math.cos(a) * 3.8, c.y + 0.3, c.z + Math.sin(a) * 3.8, 2, 0.1, 0.1, 0.1, 0.01);
			sl.sendParticles(ParticleTypes.SPLASH, c.x + Math.cos(a) * 2.6, c.y + 0.4, c.z + Math.sin(a) * 2.6, 2, 0.15, 0.2, 0.15, 0.05);
		}
		for (LivingEntity f : foes) {
			if (f.distanceTo(w) > 7.5) continue;
			HeroArts.dealFairDamage(sl, owner, f, 11.0f, 8.0f);
			if (!HeroArts.isBoss(f)) {
				Vec3 pull = c.subtract(f.position()).multiply(1, 0, 1);
				if (pull.lengthSqr() > 0.2) f.setDeltaMovement(f.getDeltaMovement().add(pull.normalize().scale(0.55).add(0, 0.18, 0)));
			}
		}
		// Ocean tide buff for owner & nearby crew
		owner.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 160, 0, true, false, true));
		owner.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, true));
		for (TamableAnimal ally : Crew.mine(owner, 16)) {
			ally.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 120, 0, true, false, true));
		}
		sl.playSound(null, w.blockPosition(), SoundEvents.TRIDENT_RIPTIDE_2.value(), SoundSource.PLAYERS, 0.9f, 1.05f);
	}

	private static void startUlt(ServerLevel sl, Wolf w, ServerPlayer owner, LivingEntity tgt, PetState ps) {
		ps.ultCd = 420; // 21s Mythical ultimate CD
		ps.ultTick = 44;
		ps.ultCenter = tgt.position();
		sl.playSound(null, w.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 1.25f);
		sl.playSound(null, w.blockPosition(), SoundEvents.TRIDENT_THUNDER.value(), SoundSource.PLAYERS, 0.65f, 1.35f);
	}

	private static void tickUlt(ServerLevel sl, Wolf w, ServerPlayer owner, PetState ps) {
		ps.ultTick--;
		int el = 44 - ps.ultTick;
		Vec3 c = ps.ultCenter != null ? ps.ultCenter : w.position();

		if (el <= 26) {
			// Twin bioluminescent schooling fish tornadoes spiraling inward!
			double r = Math.max(1.2, 5.4 - el * 0.16);
			double ang = el * 0.42;
			for (int arm = 0; arm < 2; arm++) {
				double a = ang + arm * Math.PI;
				double px = c.x + Math.cos(a) * r;
				double pz = c.z + Math.sin(a) * r;
				double py = c.y + 0.4 + (el * 0.11);
				sl.sendParticles(DUST_AQUA, px, py, pz, 4, 0.18, 0.18, 0.18, 0.02);
				sl.sendParticles(ParticleTypes.SPLASH, px, py, pz, 5, 0.2, 0.2, 0.2, 0.08);
				sl.sendParticles(DUST_PEARL, px, py + 0.4, pz, 2, 0.12, 0.12, 0.12, 0.01);
			}
		} else if (el == 28) {
			// ABYSSAL SCHOOL MAELSTROM DETONATION!
			sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 1.0, c.z, 1, 0, 0, 0, 0);
			sl.sendParticles(ParticleTypes.SPLASH, c.x, c.y + 1.0, c.z, 85, 2.6, 1.4, 2.6, 0.28);
			sl.sendParticles(DUST_AQUA, c.x, c.y + 0.8, c.z, 55, 2.5, 0.9, 2.5, 0.06);
			sl.sendParticles(DUST_DEEP, c.x, c.y + 0.6, c.z, 40, 2.4, 0.7, 2.4, 0.05);
			sl.playSound(null, BlockPos.containing(c), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.85f, 1.15f);
			sl.playSound(null, BlockPos.containing(c), SoundEvents.TRIDENT_RIPTIDE_3.value(), SoundSource.PLAYERS, 1.0f, 0.9f);
			for (LivingEntity f : HeroArts.eligibleFoes(owner, w, sl, c, 7.5)) {
				HeroArts.dealFairDamage(sl, owner, f, 26.0f, 16.5f);
				f.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 1, false, true, true));
				if (!HeroArts.isBoss(f)) {
					Vec3 kb = f.position().subtract(c).multiply(1, 0, 1);
					if (kb.lengthSqr() > 0.01) f.setDeltaMovement(kb.normalize().scale(0.65).add(0, 0.42, 0));
				}
			}
			// Party tide shield
			owner.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 160, 0, true, false, true));
		}
	}

	private static void updateVisuals(ServerLevel sl, Wolf w, PetState ps, Profile pr, boolean blinkOk) {
		ps.pal = activePalette(pr);
		String expr = "";
		if (ps.happyAnim > 0) expr = "happy";
		else if (blinkOk && !ps.school) {
			if (ps.blinkTicks > 0) { ps.blinkTicks--; expr = "blink"; }
			else if (--ps.blinkTimer <= 0) { ps.blinkTicks = 4; ps.blinkTimer = 75 + ThreadLocalRandom.current().nextInt(60); expr = "blink"; }
		}
		int state = 0;
		if (w.isOrderedToSit()) state |= ST_SIT;
		if (ps.walking) state |= ST_WALK;
		if (ps.atkAnim > 0) state |= ST_ATK;
		if (ps.happyAnim > 0) state |= ST_HAPPY;
		if (ps.school) state |= ST_SCHOOL;
		if (ps.ultTick > 0) state |= ST_ULT;

		if (state != ps.lastSyncedState || !ps.pal.equals(ps.lastSyncedPal) || !expr.equals(ps.lastSyncedExpr) || ps.school != ps.lastSyncedSchool) {
			for (int i = 0; i < PART_ROLES.length; i++) {
				String role = PART_ROLES[i];
				Entity pe = sl.getEntity(ps.parts.get(role));
				if (pe instanceof Display.ItemDisplay d) {
					d.setItemStack(partStack(role, i + 1, ps.pal, expr, ps.school, state));
				}
			}
			ps.lastSyncedState = state;
			ps.lastSyncedPal = ps.pal;
			ps.lastSyncedExpr = expr;
			ps.lastSyncedSchool = ps.school;
		}
	}

	// ================================================================ INTERACTIONS (CLAUDE'S EXACT RULES)
	private static void toggleSit(ServerPlayer p, Wolf w) {
		if (!w.isOrderedToSit() && Duel.blockSit(w)) {
			p.sendOverlayMessage(txt("Chomping Pipshark refuses to sit down during an active duel!", 0xFF8888, false));
			return;
		}
		boolean sit = !w.isOrderedToSit();
		w.setOrderedToSit(sit);
		w.setTarget(null);
		p.sendOverlayMessage(txt(sit ? "Chomping Pipshark is paddling in place." : "Chomping Pipshark is swimming with you!", COLOR, false));
		w.level().playSound(null, w.blockPosition(), SoundEvents.DOLPHIN_AMBIENT, SoundSource.PLAYERS, 0.7f, sit ? 0.95f : 1.3f);
	}

	private static void petFollower(ServerPlayer p, Wolf w, PetState ps) {
		ps.happyAnim = 36;
		ServerLevel sl = p.level();
		sl.sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.1, w.getZ(), 6, 0.4, 0.3, 0.4, 0.02);
		sl.playSound(null, w.blockPosition(), SoundEvents.DOLPHIN_PLAY, SoundSource.PLAYERS, 0.85f, 1.35f);

		int now = Life.now;
		if (now - PET_CD.getOrDefault(p.getUUID(), -99999) >= 600) {
			PET_CD.put(p.getUUID(), now);
			Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
			m.pets++;
			Bonds.gain(p.getUUID(), KEY, 2);
			Bonds.touch();
		}
		say(p, w, "*blub-blub!* (Pipshark leans happily into your hand!)", "happy");
	}

	private static boolean tryFeed(ServerPlayer p, Wolf w, PetState ps, ItemStack held) {
		boolean fav = held.is(Items.TROPICAL_FISH) || held.is(Items.SALMON) || held.is(Items.COD) || held.is(Items.COOKED_SALMON) || held.is(Items.COOKED_COD);
		boolean like = held.is(Items.KELP) || held.is(Items.DRIED_KELP) || held.is(Items.PUFFERFISH) || held.is(Items.GLOW_INK_SAC);
		boolean gift = held.is(Items.PRISMARINE_CRYSTALS) || held.is(Items.HEART_OF_THE_SEA) || held.is(Items.NAUTILUS_SHELL);
		if (!fav && !like && !gift) return false;

		Bonds.Memo m = Bonds.of(p.getUUID(), KEY);
		long today = Hearts.day(p);
		if (gift) {
			if (m.lastGiftDay == today) {
				say(p, w, "*pip!* One ocean treasure a day is plenty — save that shiny for tomorrow!", "happy");
				p.sendOverlayMessage(txt("one gift a day", 0xAAAAAA, false));
				return true;
			}
			m.lastGiftDay = today;
			if (!p.getAbilities().instabuild) held.shrink(1);
			Bonds.gain(p.getUUID(), KEY, 12);
			Bonds.touch();
			ps.happyAnim = 42;
			p.level().sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.1, w.getZ(), 8, 0.45, 0.35, 0.45, 0.02);
			p.level().playSound(null, w.blockPosition(), SoundEvents.DOLPHIN_PLAY, SoundSource.PLAYERS, 0.9f, 1.4f);
			say(p, w, "*BLUB!!* A shiny reef treasure!! The whole school is cheering!", "happy");
			return true;
		}

		if (m.lastFedDay == today) {
			say(p, w, "*blub...* My tiny tummy is completely full! Save that snack for tomorrow!", "happy");
			p.sendOverlayMessage(txt("one meal a day", 0xAAAAAA, false));
			return true;
		}
		m.lastFedDay = today;
		if (!p.getAbilities().instabuild) held.shrink(1);
		if (w.getHealth() < w.getMaxHealth()) w.heal(20.0f);
		Bonds.gain(p.getUUID(), KEY, fav ? 10 : 5);
		Bonds.touch();
		ps.happyAnim = 40;
		p.level().sendParticles(ParticleTypes.HEART, w.getX(), w.getY() + 1.1, w.getZ(), 7, 0.45, 0.35, 0.45, 0.02);
		p.level().playSound(null, w.blockPosition(), SoundEvents.GENERIC_EAT.value(), SoundSource.PLAYERS, 0.9f, 1.25f);
		say(p, w, fav ? "*CHOMP-BLUB!* Best fish snack EVER!!" : "*munch!* Tasty sea snack!", "happy");
		return true;
	}

	private static void handleFaint(Wolf w, PetState ps, ServerPlayer owner) {
		if (w.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.BUBBLE_POP, w.getX(), w.getY() + 0.8, w.getZ(), 32, 0.7, 0.5, 0.7, 0.06);
			sl.playSound(null, w.blockPosition(), SoundEvents.DOLPHIN_HURT, SoundSource.PLAYERS, 0.9f, 1.0f);
			removeParts(sl, ps.parts);
		}
		PETS.remove(w.getUUID());
		w.discard();
		if (owner != null) {
			Profile pr = of(owner);
			int secs = faintSeconds(owner);
			pr.faintUntilTick = owner.level().getServer().overworld().getGameTime() + secs * 20L;
			touch();
			owner.sendSystemMessage(txt("Chomping Pipshark's school scattered and he retreated to rest (", 0xFF9AA8, false)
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
		String formStr = switch (pr.formMode) { case 1 -> "Always Solo"; case 2 -> "Always School Leviathan"; default -> "Auto (Schools in Battle)"; };

		List<DialogBody> body = List.of(
			new PlainMessage(txt("\u2726 MYTHICAL FOLLOWER", 0xF0C8FF, true).append(txt("  ·  Innate Tier V  ·  Bond " + bond + "/100", 0xE8F8FC, false)), 320),
			new PlainMessage(txt("The adorable schooling counterpart to the Chomping Sawshark. Idles as a tiny glowing baby shark and assembles a massive Abyssal School Leviathan in combat!", 0xB8EAF4, false), 320),
			new PlainMessage(txt("Status: ", 0xAAAAAA, false).append(txt(out ? (w.isOrderedToSit() ? "Paddling in place" : "Swimming with you") : "Resting in the deep", out ? 0x7AFF9A : 0xCCCCCC, true))
				.append(txt("  ·  Combat: ", 0xAAAAAA, false)).append(txt(modeStr, 0xFFE680, true))
				.append(txt("  ·  Form: ", 0xAAAAAA, false)).append(txt(formStr, COLOR, true)), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		acts.add(btn(txt(out ? "Send Home" : "Call Pipshark", out ? 0xFFAA88 : 0x7AFF9A, true), out ? "Return Pipshark to the ocean" : "Summon Chomping Pipshark", CODE_TOGGLE, 148));
		if (out) acts.add(btn(txt(w.isOrderedToSit() ? "Follow Me" : "Stay Here", 0x9EE8FF, false), "Toggle stay / follow", CODE_SIT, 148));
		acts.add(btn(txt("Wardrobe", 0xFFE680, false), "Shiny & reef color palettes", CODE_WARDROBE, 148));
		acts.add(btn(txt("Settings", 0xB8EAF4, false), "School form, combat mode & effects", CODE_SETTINGS, 148));
		acts.add(btn(txt("<< Partner Wheel", 0xCCCCCC, false), "Back to Partners", CODE_BACK_PACK, 148));

		CommonDialogData cd = new CommonDialogData(txt("Chomping Pipshark", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openWardrobe(ServerPlayer p) {
		Profile pr = of(p);
		int gems = ChaosGem.score(p.level().getServer(), p, "bm.gems");
		List<DialogBody> body = List.of(
			new PlainMessage(txt("Pipshark's Wardrobe  ·  Gems: " + gems, 0xFFE680, true), 320),
			new PlainMessage(txt("Unlock Abyssal Opal (Shiny) or 4 ocean reef palettes & his Bubble Aura.", 0xB8EAF4, false), 320)
		);
		List<ActionButton> acts = new ArrayList<>();
		if (pr.shinyOwned) {
			acts.add(btn(txt("Shiny: " + (pr.shinyOn ? "ON" : "OFF"), pr.shinyOn ? 0xFF9ED2 : 0xB0B0B0, pr.shinyOn), "Toggle Abyssal Opal Shiny palette", CODE_SHINY_TOG, 148));
		} else {
			acts.add(btn(txt("Unlock Shiny (" + SHINY_COST + " Gems)", 0xFF9ED2, true), "Unlock Abyssal Opal Shiny palette", CODE_SHINY_BUY, 148));
		}
		for (int i = 0; i < COSM_NAMES.length; i++) {
			boolean owned = i == 0 || ((pr.ownedCosmetics & (1 << i)) != 0);
			boolean active = !pr.shinyOn && pr.cosmetic == i;
			String lbl = (active ? "\u2714 " : "") + COSM_NAMES[i] + (owned ? "" : " (" + COSM_COSTS[i] + "G)");
			acts.add(btn(txt(lbl, COSM_COLS[i], active), owned ? "Equip this palette" : "Buy for " + COSM_COSTS[i] + " Gems", CODE_COSM_BASE + i, 148));
		}
		acts.add(btn(txt(pr.auraOwned ? ("Bubble Aura: " + (pr.auraOn ? "ON" : "OFF")) : ("Bubble Aura (" + AURA_COST + "G)"), 0x72F4FF, pr.auraOn), "Luminous sea aura", CODE_AURA, 148));
		acts.add(btn(txt("<< Back", 0xCCCCCC, false), "Back to Pipshark's menu", CODE_MENU, 148));

		CommonDialogData cd = new CommonDialogData(txt("Pipshark · Wardrobe", 0xFFE680, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	private static void openSettings(ServerPlayer p) {
		Profile pr = of(p);
		int fmode = Math.clamp(ChaosGem.score(p.level().getServer(), p, "bm.fmode"), 0, 2);
		String formStr = switch (pr.formMode) { case 1 -> "Always Solo"; case 2 -> "Always School"; default -> "Auto"; };
		List<DialogBody> body = List.of(new PlainMessage(txt("Configure Chomping Pipshark's School form, combat stance, and effects.", 0xB8EAF4, false), 300));
		List<ActionButton> acts = List.of(
			btn(txt("School Form: " + formStr, COLOR, true), "Cycle Auto (Schools in battle) / Always Solo / Always School Leviathan", CODE_FORM_CYCLE, 148),
			btn(txt((fmode == 0 ? "\u2714 " : "") + "Aggressive", 0xFF8888, fmode == 0), "Attacks nearby hostiles automatically", CODE_MODE_AGG, 148),
			btn(txt((fmode == 1 ? "\u2714 " : "") + "Neutral", 0xFFE680, fmode == 1), "Defends you & fights what you hit", CODE_MODE_NEU, 148),
			btn(txt((fmode == 2 ? "\u2714 " : "") + "Passive", 0x9EE8FF, fmode == 2), "Never attacks", CODE_MODE_PAS, 148),
			btn(txt("Keep Up: " + (pr.keepUp ? "ON" : "OFF"), 0xA8F0C4, pr.keepUp), "Teleport to catch up when far away", CODE_KEEPUP, 148),
			btn(txt("Quiet Mode: " + (pr.quiet ? "ON" : "OFF"), 0xCCCCCC, pr.quiet), "Silence idle chatter", CODE_QUIET, 148),
			btn(txt("Particles: " + (pr.particles ? "ON" : "OFF"), 0x9EE8FF, pr.particles), "Toggle ambient bubble particles", CODE_PARTICLES, 148),
			btn(txt("<< Back", 0xCCCCCC, false), "Back to Pipshark's menu", CODE_MENU, 148)
		);
		CommonDialogData cd = new CommonDialogData(txt("Pipshark · Settings", COLOR, true), Optional.empty(), true, false, DialogAction.CLOSE, body, List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(cd, acts, Optional.empty(), 2)));
	}

	public static boolean handleAction(ServerPlayer p, int code) {
		if (code < CODE_TOGGLE || code > CODE_FORM_CYCLE) return false;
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
			if (spendGems(p, SHINY_COST)) { pr.shinyOwned = true; pr.shinyOn = true; touch(); p.sendOverlayMessage(txt("Unlocked Pipshark's Abyssal Opal Shiny!", 0xFF9ED2, true)); }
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
		if (code == CODE_FORM_CYCLE) { pr.formMode = (pr.formMode + 1) % 3; touch(); openSettings(p); return true; }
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
		return Commands.literal("pipshark")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			.then(Commands.literal("encounter").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				startWildEncounter(p, true);
				ctx.getSource().sendSuccess(() -> txt("Spawned Chomping Pipshark wild encounter nearby.", COLOR, false), false);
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
			.then(Commands.literal("school").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p);
				pr.formMode = (pr.formMode == 2) ? 0 : 2;
				touch();
				ctx.getSource().sendSuccess(() -> txt("Pipshark School Form mode: " + (pr.formMode == 2 ? "Always School Leviathan" : "Auto"), COLOR, false), false);
				return 1;
			}))
			.then(Commands.literal("shiny").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Profile pr = of(p);
				pr.shinyOwned = true; pr.shinyOn = !pr.shinyOn; touch();
				ctx.getSource().sendSuccess(() -> txt("Pipshark Shiny: " + (pr.shinyOn ? "ON" : "OFF"), 0xFF9ED2, false), false);
				return 1;
			}))
			.then(Commands.literal("reset").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				dismissAllFor(p);
				DATA.players.remove(p.getUUID().toString());
				touch();
				ctx.getSource().sendSuccess(() -> txt("Reset Chomping Pipshark profile.", 0xCCCCCC, false), false);
				return 1;
			}));
	}

	// ================================================================ HELPERS
	private static void say(ServerPlayer p, Wolf w, String line, String face) {
		if (p == null || w == null) return;
		Speech.say(w, KEY, "Chomping Pipshark", COLOR, line, p, Chatter.Kind.IDLE);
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
