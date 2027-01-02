package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 8.0f: HOLY ESSENCE, SHADOW ESSENCE UTILITIES & GOLDEN CROSS ROTATION.
 *  - Golden Cross rotation: right-clicking a placed floor Golden Cross (bm.gci) rotates it 45 degrees.
 *  - Lightbringer purification: right-clicking the Lightbringer with Shadow Essence or Dread Essence purifies 1 into Holy Essence.
 *  - Bond XP boost (1-5 random levels, 1x per follower per in-game day):
 *      Holy Essence -> good/neutral followers (including purified Shadow).
 *      Shadow Essence -> villainous/Dread followers (Temper.VILLAIN_COMBAT + dark Shadow).
 *  - Holy Essence in air (5-minute cooldown): instant revival of fainted followers, cleanse negative effects + Nullified, and heal player + nearby followers.
 *  - Shadow Essence (Sneak + right-click in air, dark/night): Shadow Beacon — immediately summons a Dread Shadow nearby.
 */
public final class Essences {
	private Essences() {}

	private static final int HOLY_COOLDOWN_TICKS = 6000; // 5 minutes
	private static final Map<UUID, Integer> HOLY_CD = new HashMap<>();

	static void stopping() {
		HOLY_CD.clear();
	}

	/** Builds a Holy Essence item (purified by the Lightbringer). */
	public static ItemStack holyEssence(int count) {
		ItemStack it = new ItemStack(Items.PAPER, Math.max(1, count));
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "holy_essence"));
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		it.set(DataComponents.CUSTOM_NAME, Component.literal("Holy Essence")
			.withStyle(s -> s.withColor(0xFFF2A6).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Purified by the Lightbringer's radiance.").withStyle(s -> s.withColor(0xE8D8A0).withItalic(false)),
			Component.literal("Use on a good/neutral follower: +1 to 5 bond levels (1/day).").withStyle(s -> s.withColor(0xB8D8FF).withItalic(false)),
			Component.literal("Use in air: revive fainted followers, cleanse & heal (5m cd).").withStyle(s -> s.withColor(0xA8F0B8).withItalic(false))
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bm", "holy_essence");
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return it;
	}

	static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel lv)) {
				return InteractionResult.PASS;
			}
			// 1. Rotate placed Golden Cross (bm.gci Interaction hitbox)
			if (target instanceof Interaction && target.entityTags().contains("bm.gci")) {
				return rotateGoldenCross(p, lv, target);
			}

			ItemStack held = p.getMainHandItem();
			String id = ChaosGem.bmId(held);
			if (id == null) return InteractionResult.PASS;
			boolean isHoly = "holy_essence".equals(id);
			boolean isShadow = "shadow_essence".equals(id);
			boolean isDread = "dread_essence".equals(id);
			if (!isHoly && !isShadow && !isDread) return InteractionResult.PASS;

			// Resolve follower (field or home, including ChaosGem, OwnShadow, and OwnElite)
			TamableAnimal f = GemSongs.resolveTarget(lv, target);
			if (f == null && target instanceof TamableAnimal ta && (ta.entityTags().contains(OwnShadow.PET) || ta.entityTags().contains(OwnElite.PET) || ta.entityTags().contains(OwnElite.HOST) || ta.entityTags().contains(ChaosGem.HOST_TAG))) {
				f = ta;
			}
			if (f == null) return InteractionResult.PASS;

			String key = GemSongs.keyOf(f);
			if (key == null || key.isEmpty()) {
				if (f.entityTags().contains(OwnShadow.PET)) key = OwnShadow.KEY;
				else if (f.entityTags().contains(OwnElite.PET) || f.entityTags().contains(OwnElite.HOST)) key = OwnElite.KEY;
				else if (f.entityTags().contains(ChaosGem.HOST_TAG)) key = "chaos";
				else return InteractionResult.PASS;
			}

			// 2. Lightbringer purifies Dread Essence or Shadow Essence into Holy Essence
			if ("lightbringer".equals(key) && (isShadow || isDread)) {
				return purifyWithLightbringer(p, lv, f, held, isDread);
			}

			// Preserve Axiom's Dread & Holy skin unlock handlers (Axiom.java handles shadow_essence and first holy_essence on Axiom)
			if ("axiom".equals(key) && (isShadow || isHoly && !Axiom.knows(p, "holy"))) {
				return InteractionResult.PASS;
			}

			// 3. Bond XP boost (Holy Essence for good/neutral, Shadow Essence for villainous)
			if (isHoly || isShadow) {
				return applyEssenceBondBoost(p, lv, f, key, held, isHoly);
			}
			return InteractionResult.PASS;
		});

		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel lv) || p.isSpectator()) {
				return InteractionResult.PASS;
			}
			ItemStack held = p.getMainHandItem();
			String id = ChaosGem.bmId(held);
			if ("holy_essence".equals(id)) {
				return useHolyRevival(p, lv, held);
			}
			if ("shadow_essence".equals(id) && p.isShiftKeyDown()) {
				return useShadowBeacon(p, lv, held);
			}
			return InteractionResult.PASS;
		});
	}

	/** Rotates a placed floor Golden Cross by 45 degrees on right-click. */
	private static InteractionResult rotateGoldenCross(ServerPlayer p, ServerLevel lv, net.minecraft.world.entity.Entity hit) {
		Display.ItemDisplay cross = null;
		double bestDist = Double.MAX_VALUE;
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(hit.position(), hit.position()).inflate(1.2), e -> e.entityTags().contains("bm.gcd"))) {
			double dist = d.distanceToSqr(hit);
			if (dist < bestDist) {
				bestDist = dist;
				cross = d;
			}
		}
		if (cross == null) return InteractionResult.PASS;

		Identifier model = cross.getItemStack().get(DataComponents.ITEM_MODEL);
		if (model != null && "golden_cross_wall".equals(model.getPath())) {
			p.sendOverlayMessage(Component.literal("Wall crosses stay flush against the wall.").withColor(0xE8D8B0));
			return InteractionResult.SUCCESS;
		}
		float nextYaw = (cross.getYRot() + 45f) % 360f;
		cross.setYRot(nextYaw);
		lv.playSound(null, cross.getX(), cross.getY(), cross.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6f, 1.4f);
		p.sendOverlayMessage(Component.literal("Rotated Golden Cross.").withColor(0xFFE08A));
		return InteractionResult.SUCCESS;
	}

	/** Lightbringer purifies 1 Shadow Essence or Dread Essence into 1 Holy Essence. */
	private static InteractionResult purifyWithLightbringer(ServerPlayer p, ServerLevel lv, TamableAnimal f, ItemStack held, boolean isDread) {
		held.consume(1, p);
		ItemStack holy = holyEssence(1);
		if (!p.getInventory().add(holy)) Life.give(p, holy);

		Vec3 c = f.position().add(0, 1.2, 0);
		lv.playSound(null, c.x, c.y, c.z, SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.NEUTRAL, 1.0f, 1.45f);
		lv.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_POWER_SELECT, SoundSource.NEUTRAL, 0.8f, 1.6f);
		for (int i = 0; i < 16; i++) {
			double a = i * Math.PI * 2.0 / 16.0;
			lv.sendParticles(new DustParticleOptions(0xFFF2A6, 1.3f), c.x + Math.cos(a) * 0.9, c.y + 0.15, c.z + Math.sin(a) * 0.9, 2, 0.05, 0.08, 0.05, 0);
		}
		lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.3, c.z, 24, 0.35, 0.5, 0.35, 0.06);

		if (Life.STATES.get(f) instanceof Life.S st) {
			Life.sayText(st, isDread ? "Let the dread burn away. Keep the light that remains." : "Even a shadow remembers the dawn. Hold it gently.", Chatter.Kind.ANSWER);
			Life.gesture(f, "cheer", 24, p.getId());
		}
		p.sendOverlayMessage(Component.literal("The Lightbringer purified it into Holy Essence!").withColor(0xFFF2A6));
		return InteractionResult.SUCCESS;
	}

	/** Whether a follower draws power from Shadow Essence (villainous/Dread) vs Holy Essence (good/neutral). */
	private static boolean isVillainFollower(TamableAnimal f, String key) {
		if (OwnShadow.KEY.equals(key)) {
			// Purified Shadow is radiant and prefers Holy Essence; dark Shadow prefers Shadow Essence
			return !(f instanceof Wolf w && OwnShadow.pure(w));
		}
		if (OwnElite.KEY.equals(key)) return true;
		return Temper.villainCombat(key);
	}

	/** Grants 1-5 random bond levels (1x per follower per in-game day) if alignment matches. */
	private static InteractionResult applyEssenceBondBoost(ServerPlayer p, ServerLevel lv, TamableAnimal f, String key, ItemStack held, boolean isHoly) {
		boolean villain = isVillainFollower(f, key);
		String name = displayName(key);

		if (isHoly && villain) {
			lv.playSound(null, f.getX(), f.getY(), f.getZ(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.6f, 1.2f);
			Life.gesture(f, "shake", 20, p.getId());
			p.sendOverlayMessage(Component.literal(name + " recoils from the Holy Essence. Use Shadow Essence for villainous followers.").withColor(0xFF9A8A));
			return InteractionResult.SUCCESS;
		}
		if (!isHoly && !villain) {
			lv.playSound(null, f.getX(), f.getY(), f.getZ(), SoundEvents.VILLAGER_NO, SoundSource.NEUTRAL, 0.7f, 1.1f);
			Life.gesture(f, "shake", 20, p.getId());
			p.sendOverlayMessage(Component.literal(name + " recoils from the Shadow Essence. Have the Lightbringer purify it into Holy Essence first.").withColor(0xE8B8A8));
			return InteractionResult.SUCCESS;
		}

		Town.House house = Town.of(p.getUUID());
		long today = Ties.today();
		String dayKey = "ess.bond." + key;
		if (house.did.getOrDefault(dayKey, -1L) == today) {
			p.sendOverlayMessage(Component.literal(name + " has already received an essence bond boost today.").withColor(0xE8D8B0));
			return InteractionResult.SUCCESS;
		}

		Bonds.Memo memo = Bonds.of(p.getUUID(), key);
		int beforeLvl = Roster.bondLevel(memo.pts);
		if (beforeLvl >= Roster.bondAt.length - 1) {
			p.sendOverlayMessage(Component.literal(name + " is already at maximum bond!").withColor(0xFFE066));
			return InteractionResult.SUCCESS;
		}

		int roll = 1 + ThreadLocalRandom.current().nextInt(5); // 1-5 levels
		int targetLvl = Math.min(Roster.bondAt.length - 1, beforeLvl + roll);
		int xpGain = Math.max(1, Roster.bondAt[targetLvl] - Roster.bondAt[beforeLvl]);
		if (Roster.bondLevel(memo.pts + xpGain) < targetLvl) {
			xpGain = Roster.bondAt[targetLvl] - memo.pts;
		}

		held.consume(1, p);
		house.did.put(dayKey, today);
		Town.touch();

		if (Life.STATES.get(f) instanceof Life.S st) {
			Memory.gain(st, xpGain);
			Life.gesture(f, "cheer", 26, p.getId());
			Life.face(st.f, st.r, "happy", 70);
		} else {
			Bonds.gain(p.getUUID(), key, xpGain);
			Bonds.touch();
		}

		int afterLvl = Roster.bondLevel(Bonds.of(p.getUUID(), key).pts);
		int gained = Math.max(1, afterLvl - beforeLvl);
		int accent = isHoly ? 0xFFF2A6 : 0xE04060;

		Vec3 c = f.position().add(0, 1.1, 0);
		lv.playSound(null, c.x, c.y, c.z, SoundEvents.PLAYER_LEVELUP, SoundSource.NEUTRAL, 0.85f, isHoly ? 1.25f : 0.75f);
		lv.sendParticles(ParticleTypes.HEART, c.x, c.y + 0.4, c.z, 6 + gained * 2, 0.4, 0.4, 0.4, 0.05);
		lv.sendParticles(new DustParticleOptions(accent, 1.4f), c.x, c.y, c.z, 26, 0.45, 0.55, 0.45, 0);

		p.sendSystemMessage(Component.literal(name + " gained +" + gained + " bond " + (gained == 1 ? "level" : "levels") + "! ")
			.withColor(accent)
			.append(Component.literal("(Bond " + afterLvl + ")").withColor(0xFFFFFF)));
		return InteractionResult.SUCCESS;
	}

	/** Holy Essence in air: instant revival of fainted followers, cleanse negative effects + Nullified, and heal (5-min cooldown). */
	private static InteractionResult useHolyRevival(ServerPlayer p, ServerLevel lv, ItemStack held) {
		int readyAt = HOLY_CD.getOrDefault(p.getUUID(), 0);
		if (Life.now < readyAt) {
			int remSec = (readyAt - Life.now + 19) / 20;
			int mins = remSec / 60;
			int secs = remSec % 60;
			String fmt = mins > 0 ? (mins + "m " + secs + "s") : (secs + "s");
			p.sendOverlayMessage(Component.literal("Holy Essence is recharging: " + fmt + ".").withColor(0xE8D8B0));
			return InteractionResult.SUCCESS;
		}

		held.consume(1, p);
		HOLY_CD.put(p.getUUID(), Life.now + HOLY_COOLDOWN_TICKS);

		// 1. Clear all follower faint cooldowns (datapack bm.*cd objectives + ChaosGem + OwnShadow)
		MinecraftServer server = lv.getServer();
		Scoreboard sb = server.getScoreboard();
		ScoreHolder holder = ScoreHolder.forNameOnly(p.getScoreboardName());
		int revived = 0;
		for (Objective obj : sb.getObjectives()) {
			String name = obj.getName();
			if (name.length() == 7 && name.startsWith("bm.") && name.endsWith("cd")) {
				var info = sb.getPlayerScoreInfo(holder, obj);
				if (info != null && info.value() > 0) {
					sb.getOrCreatePlayerScore(holder, obj).set(0);
					revived++;
				}
			}
		}
		if (ChaosGem.clearFaintCooldown(p)) revived++;
		if (OwnShadow.clearFaintCooldown(p)) revived++;
		if (OwnElite.clearFaintCooldown(p)) revived++;
		if (WorldEnd.clearFaintCooldown(p)) revived++;
		if (CeruleanMaw.clearFaintCooldown(p)) revived++;
		if (StarMage.clearFaintCooldown(p)) revived++;
		if (Pipshark.clearFaintCooldown(p)) revived++;
		if (Chubby.clearFaintCooldown(p)) revived++;
		if (GentleCreeper.clearFaintCooldown(p)) revived++;

		// 2. Clear Nullified (bm.nul) on player
		Objective nulObj = sb.getObjective("bm.nul");
		if (nulObj != null) {
			var nulInfo = sb.getPlayerScoreInfo(holder, nulObj);
			if (nulInfo != null && nulInfo.value() > 0) {
				sb.getOrCreatePlayerScore(holder, nulObj).set(0);
			}
		}

		// 3. Cleanse negative effects & heal player + nearby followers
		cleanseEntity(p);
		p.heal(10.0f);
		p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, false, true, true));

		int healedFollowers = 0;
		for (TamableAnimal f : Crew.mine(p, 24)) {
			if (!f.isAlive() || f.level() != lv) continue;
			cleanseEntity(f);
			f.heal(f.getMaxHealth() * 0.5f);
			f.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 120, 1, false, true, true));
			lv.sendParticles(ParticleTypes.HEART, f.getX(), f.getY() + 1.1, f.getZ(), 4, 0.3, 0.3, 0.3, 0.04);
			healedFollowers++;
		}

		Vec3 c = p.position().add(0, 1.0, 0);
		lv.playSound(null, c.x, c.y, c.z, SoundEvents.TOTEM_USE, SoundSource.PLAYERS, 0.65f, 1.35f);
		lv.playSound(null, c.x, c.y, c.z, SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.85f, 1.4f);
		for (int i = 0; i < 24; i++) {
			double a = i * Math.PI * 2.0 / 24.0;
			lv.sendParticles(new DustParticleOptions(0xFFF2A6, 1.5f), c.x + Math.cos(a) * 1.8, c.y, c.z + Math.sin(a) * 1.8, 2, 0.08, 0.2, 0.08, 0);
		}
		lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 0.3, c.z, 40, 0.7, 0.8, 0.7, 0.09);

		String msg = revived > 0
			? "Radiant light washes over you! Cleansed & healed, and " + revived + " fainted follower" + (revived == 1 ? "" : "s") + " revived."
			: healedFollowers > 0
				? "Radiant light washes over you and your followers! Cleansed & healed."
				: "Radiant light washes over you! Cleansed & healed.";
		p.sendSystemMessage(Component.literal(msg).withColor(0xFFF2A6));
		return InteractionResult.SUCCESS;
	}

	private static void cleanseEntity(net.minecraft.world.entity.LivingEntity e) {
		e.removeEffect(MobEffects.DARKNESS);
		e.removeEffect(MobEffects.WITHER);
		e.removeEffect(MobEffects.WEAKNESS);
		e.removeEffect(MobEffects.SLOWNESS);
		e.removeEffect(MobEffects.POISON);
		e.removeEffect(MobEffects.BLINDNESS);
		e.removeEffect(MobEffects.MINING_FATIGUE);
		e.removeEffect(MobEffects.HUNGER);
	}

	/** Shadow Essence (Sneak + right-click in air, dark/night): Shadow Beacon — immediately summons a Dread Shadow nearby. */
	private static InteractionResult useShadowBeacon(ServerPlayer p, ServerLevel lv, ItemStack held) {
		if (lv.getDifficulty() == Difficulty.PEACEFUL) {
			p.sendOverlayMessage(Component.literal("Dread Shadows cannot be summoned in Peaceful mode.").withColor(0xC03050));
			return InteractionResult.SUCCESS;
		}
		if (!Shadows.dark(lv, p.blockPosition())) {
			p.sendOverlayMessage(Component.literal("The Shadow Beacon only answers at night or in the dark.").withColor(0xC03050));
			return InteractionResult.SUCCESS;
		}
		if (Tethers.hasPackedCross(p)) {
			p.sendOverlayMessage(Component.literal("Your Rat Pack's Golden Cross wards off Dread Shadows. Remove it to summon one.").withColor(0xFFE08A));
			return InteractionResult.SUCCESS;
		}
		if (Shadows.nearCross(lv, p.position(), 64.0)) {
			p.sendOverlayMessage(Component.literal("A Golden Cross nearby wards off Dread Shadows (64-block safe radius).").withColor(0xFFE08A));
			return InteractionResult.SUCCESS;
		}
		if (Shadows.on(p)) {
			p.sendOverlayMessage(Component.literal("A Dread Shadow is already stalking you.").withColor(0xC03050));
			return InteractionResult.SUCCESS;
		}
		Life.S st = Shadows.best(p);
		if (st == null) {
			p.sendOverlayMessage(Component.literal("You need an active honored follower (Tier 1+) with you to summon a Dread Shadow.").withColor(0xC03050));
			return InteractionResult.SUCCESS;
		}

		boolean spawned = Shadows.rise(p, st, true);
		if (!spawned) {
			p.sendOverlayMessage(Component.literal("Not enough open ground nearby for a Dread Shadow to rise.").withColor(0xC03050));
			return InteractionResult.SUCCESS;
		}

		held.consume(1, p);
		Vec3 c = p.position().add(0, 1.0, 0);
		Shadows.snd(lv, c, "wake", 0.5, 0.7);
		lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, 24, 0.4, 0.5, 0.4, 0.05);
		lv.sendParticles(new DustParticleOptions(0xB01020, 1.6f), c.x, c.y, c.z, 24, 0.5, 0.5, 0.5, 0);
		return InteractionResult.SUCCESS;
	}

	private static String displayName(String key) {
		if ("chaos".equals(key)) return "The Gem of Chaos";
		if (OwnShadow.KEY.equals(key)) return "The Shadow";
		if (OwnElite.KEY.equals(key)) return "The Vorn Suit";
		if (WorldEnd.KEY.equals(key)) return "World's End";
		if (CeruleanMaw.KEY.equals(key)) return "The Cerulean Maw";
		if (StarMage.KEY.equals(key)) return "Lyra";
		if (Pipshark.KEY.equals(key)) return "Chomping Pipshark";
		if (Chubby.KEY.equals(key)) return "Chubby";
		if (GentleCreeper.KEY.equals(key)) return "Sir Sizzle";
		Roster.F rf = Roster.get(key);
		if (rf != null && rf.name != null && !rf.name.isEmpty()) return rf.name;
		Crew.Info info = Crew.named(key);
		return info != null ? info.name() : key;
	}
}
