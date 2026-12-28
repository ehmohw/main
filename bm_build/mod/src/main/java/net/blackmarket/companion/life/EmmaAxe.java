package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5i: EMMA'S ETHEREAL AXE ("Emma's Crescent") — special scene & Twin Crescent Resonance duo attack when wielding her axe
 * while Emma is your active follower.
 *
 * - SPECIAL SCENE: plays the first time you fight with or draw Emma's Crescent beside Emma (and every 10 minutes after, or on
 *   demand via /bmcompanion life scene emma_axe). Emma reacts with animated beats, expressions, sparkles, and tells you about
 *   the Twin Crescent duo attack.
 * - DUO ATTACK ("Twin Crescent Resonance"): Sneak + Right-Click while holding Emma's Crescent with Emma active within 24 blocks
 *   (16s cooldown). A pink-and-cyan tether links you and Emma; 6 ticks later, two converging crescent energy slashes (yours +
 *   Emma's) form an X cross-slash ahead of you, dealing 24 magic damage, glowing & lifting enemies, granting combat buffs, and
 *   charging Emma's Ethereal meter.
 * - MELEE SYNERGY: swinging Emma's Crescent at a foe while Emma is nearby adds a synchronized cherry-petal spark (+4 bonus
 *   magic damage, 3s cooldown).
 */
final class EmmaAxe {
	private EmmaAxe() {}

	static final class AxeState {
		int lastScene = -20000;
		int lastDuo = -20000;
		int lastSpark = -20000;
		int lastDuoBond = -20000;
		int axeUsedAt = -20000;
		int lastTwirl = -100000; boolean putAway = true; int heldTicks = 0;
		UUID lastTwirlEntity = null;
		int lastHomeTwirl = -100000; boolean homePutAway = true; int homeHeldTicks = 0;
		// Active special scene
		int sceneStep = -1;
		int sceneNext = 0;
		TamableAnimal sceneEmma;
		// Active duo attack strike (2-phase: windup -> X cross-slash 6 ticks later)
		int duoStrikeAt = -1;
		TamableAnimal duoEmma;
		Vec3 duoOrigin;
		Vec3 duoDir;
	}

	private static final Map<UUID, AxeState> STATE = new HashMap<>();

	private static final String[] DUO_LINES = {
		"Together — Twin Crescent!",
		"Right beside you! Let's cleave 'em in half!",
		"My blade, your swing — NOW!",
		"Matched crescents! Here we go!"
	};

	static AxeState of(UUID id) { return STATE.computeIfAbsent(id, u -> new AxeState()); }

	static boolean isEmmaAxe(ItemStack st) {
		if (st == null || st.isEmpty()) return false;
		var cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return false;
		return "emma_crescent".equals(cd.copyTag().getStringOr("bm", ""));
	}

	static Life.S findEmma(List<Life.S> crew, ServerPlayer p, double range) {
		for (Life.S st : crew) {
			if ("emma".equals(st.r.key) && st.f.isAlive() && st.f.level() == p.level() && st.f.distanceTo(p) <= range)
				return st;
		}
		return null;
	}

	static void init() {
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			if (!isEmmaAxe(p.getMainHandItem()) || !(target instanceof LivingEntity victim) || Foes.spared(victim, p)) return InteractionResult.PASS;
			AxeState as = of(p.getUUID());
			as.axeUsedAt = Life.now;
			Life.S emma = findEmma(Life.crew(p), p, 18);
			if (emma == null || emma.f.isOrderedToSit()) return InteractionResult.PASS;
			// Synchronized melee cherry-petal spark (3s cooldown; Trusted+ bond deals +6 instead of +4)
			if (Life.now - as.lastSpark >= 60) {
				as.lastSpark = Life.now;
				ServerLevel sl = (ServerLevel) level;
				boolean trusted = Roster.bondLevel(Bonds.of(p.getUUID(), "emma").pts) >= 4;
				Foes.spark(victim, sl, p, trusted ? 6.0f : 4.0f);
				Life.at(victim, "particle minecraft:cherry_leaves ~ ~1.0 ~ 0.35 0.45 0.35 0.03 10");
				Life.at(victim, "particle minecraft:dust{color:[1.0,0.48,0.88],scale:1.2} ~ ~1.0 ~ 0.25 0.3 0.25 0 8");
				Life.at(victim, "playsound minecraft:block.amethyst_block.chime player @a[distance=..16] ~ ~ ~ 0.55 1.7");
				emma.lookId = victim.getId(); emma.lookUntil = Life.now + 40;
				if (!Life.busy(emma)) Life.gesture(emma.f, "lunge", 12, victim.getId());
			}
			return InteractionResult.PASS;
		});

		UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			if (!isEmmaAxe(p.getMainHandItem())) return InteractionResult.PASS;
			AxeState as = of(p.getUUID());
			as.axeUsedAt = Life.now;
			if (!p.isShiftKeyDown()) return InteractionResult.PASS;
			Life.S emma = findEmma(Life.crew(p), p, 24);
			if (emma == null || emma.f.isOrderedToSit()) return InteractionResult.PASS;
			int cd = Roster.bondLevel(Bonds.of(p.getUUID(), "emma").pts) >= 4 ? 240 : 320;
			if (Life.now - as.lastDuo >= cd) {
				startDuoAttack(p, emma, as);
			}
			return InteractionResult.PASS;
		});
	}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		AxeState as = of(p.getUUID());
		// Complete pending Duo Attack cross-slash
		if (as.duoStrikeAt > 0 && Life.now >= as.duoStrikeAt) {
			as.duoStrikeAt = -1;
			executeDuoSlash(p, as);
		}
		// Advance active special scene
		if (as.sceneStep >= 0) {
			tickScene(p, crew, as, fight);
			return;
		}
		// Detect wielding Emma's Crescent beside Emma
		boolean holding = isEmmaAxe(p.getMainHandItem());
		if (holding) as.heldTicks += Life.RATE;
		else as.heldTicks = 0;

		Life.S emma = findEmma(crew, p, 16);
		if (emma == null || emma.scene != null || emma.f.isOrderedToSit()) {
			// Check at-home Emma (cozy non-combat reaction, separate cooldown)
			if (!holding) as.homePutAway = true;
			else as.homeHeldTicks += Life.RATE;
			Life.S homeEmma = !fight && holding ? findHomeEmma(p, 10) : null;
			if (homeEmma != null && as.homePutAway && as.homeHeldTicks >= 24 && Life.now - as.lastHomeTwirl > 6000 && !Life.busy(homeEmma) && homeEmma.lying == 0) {
				as.homePutAway = false; as.lastHomeTwirl = Life.now;
				homeEmma.lookId = p.getId(); homeEmma.lookUntil = Life.now + 80;
				Life.face(homeEmma.f, homeEmma.r, "surprised", 70);
				Life.gesture(homeEmma.f, "tilt", 36, p.getId());
				Life.at(homeEmma.f, "playsound minecraft:block.amethyst_block.chime player @a[distance=..14] ~ ~ ~ 0.6 1.35");
				Life.sayText(homeEmma, Heard.pick("emma", HOME_AXE), Chatter.Kind.ANSWER);
			}
			if (!holding) as.homeHeldTicks = 0;
			return;
		}
		if (!holding) { as.putAway = true; as.homePutAway = true; as.homeHeldTicks = 0; }

		boolean recentlyFoughtWithAxe = Life.now - as.axeUsedAt <= 240;
		boolean firstDraw = as.lastScene < 0 && as.heldTicks >= 40;
		if (!fight && holding && (recentlyFoughtWithAxe || firstDraw) && Life.now - as.lastScene >= 12000) {
			beginScene(p, emma, as);
		}
		// 4.1o: Limit Emma's excited Crescent Axe twirl reaction to once per summon (plays again after despawn & re-summon)
		boolean freshSummon = as.lastTwirlEntity == null || !as.lastTwirlEntity.equals(emma.f.getUUID());
		if (!fight && holding && as.sceneStep < 0 && as.putAway && freshSummon && as.heldTicks >= 24 && !Life.busy(emma) && emma.lying == 0) {
			as.putAway = false; as.lastTwirl = Life.now; as.lastTwirlEntity = emma.f.getUUID();
			emma.lookId = p.getId(); emma.lookUntil = Life.now + 80;
			Life.face(emma.f, emma.r, "happy", 80);
			Life.gesture(emma.f, "dance_twirl", 56, p.getId());
			Life.particles(emma.f, "minecraft:cherry_leaves", 14);
			Life.at(emma.f, "playsound minecraft:block.amethyst_block.chime player @a[distance=..18] ~ ~ ~ 0.8 1.5");
			Life.sayText(emma, Heard.pick("emma", TWIRL), Chatter.Kind.ANSWER);
		}
	}

	private static Life.S findHomeEmma(ServerPlayer p, double maxDist) {
		String owner = p.getUUID().toString();
		double bestD2 = maxDist * maxDist;
		Life.S best = null;
		for (Rooms.Live l : Rooms.LIVE.values()) {
			if (!l.r.key.equals("emma") || !owner.equals(l.r.owner) || l.host == null || !l.host.isAlive() || l.host.level() != p.level()) continue;
			Life.S st = Life.STATES.get(l.host);
			if (st == null || st.lying != 0 || st.scene != null) continue;
			double d2 = l.host.distanceToSqr(p);
			if (d2 < bestD2) { bestD2 = d2; best = st; }
		}
		return best;
	}

	private static final List<String> HOME_AXE = List.of(
		"Whoa, careful with that indoors! You'll nick my floorboards!",
		"Bringing my Crescent into my room? ...Okay, it DOES look cute by the lamp.",
		"Off duty, remember? Set it down and come hang out!",
		"No swinging it near the furniture! ...Unless you're fighting a dust bunny.",
		"Eee, you kept it polished! Just don't slice my curtains, okay?",
		"I'm relaxing right now — you handle the hero stuff for a minute!");

	private static final List<String> TWIRL = List.of("You've got MY axe! Do the spin! I'll do it too! Ready?", "It looks so SPARKLY on you! Twirl it! Like this!", "Ooh, ooh, hold it up! Higher! ...PERFECT!",
		"We MATCH! We match we match we match!", "That's my favorite weapon, and my favorite partner wielding it!", "Spin with me! Watch the sharp edge!", "Eee! Is it going to be a sparkly sort of day?");

	static String forceScene(ServerPlayer p) {
		Life.S emma = findEmma(Life.crew(p), p, 24);
		if (emma == null) return "Can't play emma_axe: Emma isn't out near you.";
		AxeState as = of(p.getUUID());
		as.sceneStep = -1;
		beginScene(p, emma, as);
		return "Playing emma_axe";
	}

	private static void beginScene(ServerPlayer p, Life.S emma, AxeState as) {
		as.lastScene = Life.now;
		as.axeUsedAt = -20000;
		as.sceneEmma = emma.f;
		as.sceneStep = 0;
		as.sceneNext = Life.now;
		tickScene(p, List.of(emma), as, false);
	}

	private static void tickScene(ServerPlayer p, List<Life.S> crew, AxeState as, boolean fight) {
		if (fight || as.sceneEmma == null || !as.sceneEmma.isAlive() || as.sceneEmma.level() != p.level() || as.sceneEmma.distanceTo(p) > 20) {
			as.sceneStep = -1; as.sceneEmma = null;
			return;
		}
		if (Life.now < as.sceneNext) return;
		Life.S emma = null;
		for (Life.S st : crew) if (st.f == as.sceneEmma) { emma = st; break; }
		if (emma == null) { as.sceneStep = -1; as.sceneEmma = null; return; }

		boolean canMove = !Life.busy(emma);
		emma.lookId = p.getId(); emma.lookUntil = Life.now + 80;
		switch (as.sceneStep) {
			case 0 -> {
				Life.sayText(emma, "Wait — is that MY Crescent?! You're actually fighting with it!", Chatter.Kind.SCENE);
				Life.face(emma.f, emma.r, "surprised", 60);
				if (canMove) Life.gesture(emma.f, "hop", 18, p.getId());
				Life.particles(emma.f, "minecraft:cherry_leaves", 12);
				Life.at(emma.f, "playsound minecraft:block.amethyst_block.chime player @a[distance=..18] ~ ~ ~ 0.8 1.5");
				as.sceneStep = 1; as.sceneNext = Life.now + 56;
			}
			case 1 -> {
				Life.sayText(emma, "Lift your wrist a tiny bit on the upswing — like THIS!", Chatter.Kind.SCENE);
				Life.face(emma.f, emma.r, "happy", 60);
				if (canMove) Life.gesture(emma.f, "dance_twirl", 48, p.getId());
				Life.at(emma.f, "particle minecraft:dust{color:[1.0,0.52,0.9],scale:1.3} ~ ~1.3 ~ 0.6 0.4 0.6 0 18");
				Life.at(emma.f, "particle minecraft:dust{color:[0.38,0.88,1.0],scale:1.2} ~ ~1.3 ~ 0.5 0.4 0.5 0 14");
				Life.at(emma.f, "playsound minecraft:entity.player.attack.sweep player @a[distance=..18] ~ ~ ~ 0.7 1.3");
				as.sceneStep = 2; as.sceneNext = Life.now + 56;
			}
			case 2 -> {
				Life.sayText(emma, "Whoa... okay, you actually make it look way cooler than I expected!", Chatter.Kind.SCENE);
				Life.face(emma.f, emma.r, "blush", 70);
				if (canMove) Life.gesture(emma.f, "lean", 40, p.getId());
				Life.particles(emma.f, "minecraft:heart", 4);
				as.sceneStep = 3; as.sceneNext = Life.now + 56;
			}
			case 3 -> {
				Life.sayText(emma, "Hey — sneak + right-click with the Crescent in a fight and I'll strike right with you! Twin Crescents!", Chatter.Kind.SCENE);
				Life.face(emma.f, emma.r, "happy", 80);
				if (canMove) Life.gesture(emma.f, "cheer", 40, p.getId());
				Life.particles(emma.f, "minecraft:cherry_leaves", 18);
				Life.particles(emma.f, "minecraft:end_rod", 10);
				Life.at(emma.f, "playsound minecraft:block.amethyst_block.resonate player @a[distance=..20] ~ ~ ~ 0.9 1.3");
				Memory.gain(emma, 5);
				as.sceneStep = -1; as.sceneEmma = null;
			}
			default -> { as.sceneStep = -1; as.sceneEmma = null; }
		}
	}

	private static void startDuoAttack(ServerPlayer p, Life.S emma, AxeState as) {
		as.lastDuo = Life.now;
		as.duoEmma = emma.f;
		as.duoOrigin = p.getEyePosition();
		as.duoDir = p.getLookAngle().normalize();
		as.duoStrikeAt = Life.now + 6;

		// Actionbar callout
		Component banner = Component.empty()
			.append(Component.literal("✦ DUO ATTACK: ").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFF7AE0)).withBold(true)))
			.append(Component.literal("Twin Crescent Resonance!").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x5AE0FF)).withBold(true)))
			.append(Component.literal(" ✦").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFF7AE0)).withBold(true)));
		p.sendOverlayMessage(banner);

		// Emma battle shout + pose + tether beam between player and Emma
		String line = DUO_LINES[ThreadLocalRandom.current().nextInt(DUO_LINES.length)];
		Life.sayText(emma, line, Chatter.Kind.ANSWER);
		Life.face(emma.f, emma.r, "happy", 50);
		if (!Life.busy(emma)) Life.gesture(emma.f, "cheer", 24, p.getId());

		Vec3 a = p.position().add(0, 1.1, 0), b = emma.f.position().add(0, 1.1, 0);
		int steps = Math.max(6, Math.min(20, (int) (a.distanceTo(b) * 2)));
		for (int i = 0; i <= steps; i++) {
			double t = i / (double) steps;
			Vec3 pt = a.lerp(b, t);
			String col = (i % 2 == 0) ? "1.0,0.48,0.88" : "0.35,0.88,1.0";
			spawnAt(p, pt, "particle minecraft:dust{color:[" + col + "],scale:1.5} ~ ~ ~ 0.08 0.08 0.08 0 2");
			if (i % 3 == 0) spawnAt(p, pt, "particle minecraft:end_rod ~ ~ ~ 0.05 0.05 0.05 0.01 1");
		}
		Life.at(p, "playsound minecraft:block.beacon.power_select player @a[distance=..24] ~ ~ ~ 0.9 1.5");
		Life.at(emma.f, "playsound minecraft:block.amethyst_block.resonate player @a[distance=..24] ~ ~ ~ 0.9 1.3");

		// Synchronized combat buffs
		p.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100, 1, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, true));
		p.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 80, 1, false, true));
		emma.f.addEffect(new MobEffectInstance(MobEffects.SPEED, 100, 1, false, false));
		emma.f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 100, 1, false, false));

		// Charge Emma's Ethereal meter (+25, capped at 100) if she's in dress form
		MinecraftServer s = p.level().getServer();
		if (s != null) {
			Objective emc = s.getScoreboard().getObjective("bm.emc");
			Objective eme = s.getScoreboard().getObjective("bm.eme");
			if (emc != null && eme != null) {
				var ei = s.getScoreboard().getPlayerScoreInfo(emma.f, eme);
				if (ei == null || ei.value() == 0) {
					var ci = s.getScoreboard().getPlayerScoreInfo(emma.f, emc);
					int cur = ci == null ? 0 : ci.value();
					s.getScoreboard().getOrCreatePlayerScore(emma.f, emc).set(Math.min(100, cur + 25));
				}
			}
		}
		if (Life.now - as.lastDuoBond >= 1200) { as.lastDuoBond = Life.now; Memory.gain(emma, 2); }
	}

	private static void executeDuoSlash(ServerPlayer p, AxeState as) {
		if (!(p.level() instanceof ServerLevel level) || as.duoEmma == null || !as.duoEmma.isAlive() || as.duoEmma.level() != level) return;
		Vec3 dir = p.getLookAngle().normalize();
		Vec3 pStart = p.getEyePosition().add(0, -0.3, 0);
		Vec3 focus = pStart.add(dir.scale(5.2));
		Vec3 eStart = as.duoEmma.position().add(0, 1.1, 0);
		Vec3 eDir = focus.subtract(eStart);
		if (eDir.lengthSqr() < 0.25) eDir = dir;
		else eDir = eDir.normalize();

		Vec3 rightP = new Vec3(-dir.z, 0, dir.x);
		if (rightP.lengthSqr() < 1e-4) rightP = new Vec3(1, 0, 0); else rightP = rightP.normalize();
		Vec3 rightE = new Vec3(-eDir.z, 0, eDir.x);
		if (rightE.lengthSqr() < 1e-4) rightE = new Vec3(1, 0, 0); else rightE = rightE.normalize();

		Set<LivingEntity> hit = new HashSet<>();
		// Slash 1 (Player's pink cherry crescent) & Slash 2 (Emma's cyan/violet ethereal crescent)
		for (int i = 1; i <= 10; i++) {
			double d = i * 1.0;
			Vec3 pt1 = pStart.add(dir.scale(d));
			Vec3 pt2 = eStart.add(eDir.scale(d));
			// Crescent arc width particles
			for (double w = -1.2; w <= 1.2; w += 0.6) {
				Vec3 a1 = pt1.add(rightP.scale(w)).add(0, -Math.abs(w) * 0.15, 0);
				Vec3 a2 = pt2.add(rightE.scale(w)).add(0, Math.abs(w) * 0.15, 0);
				spawnAt(p, a1, "particle minecraft:dust{color:[1.0,0.48,0.88],scale:1.5} ~ ~ ~ 0 0 0 0 1");
				spawnAt(p, a2, "particle minecraft:dust{color:[0.35,0.88,1.0],scale:1.5} ~ ~ ~ 0 0 0 0 1");
			}
			if (i % 2 == 0) {
				spawnAt(p, pt1, "particle minecraft:cherry_leaves ~ ~ ~ 0.5 0.25 0.5 0.02 4");
				spawnAt(p, pt2, "particle minecraft:soul_fire_flame ~ ~ ~ 0.35 0.25 0.35 0.02 3");
			}
			collectFoes(level, p, pt1, 2.2, hit);
			collectFoes(level, p, pt2, 2.2, hit);
		}
		// Convergence X-bloom burst
		spawnAt(p, focus, "particle minecraft:flash{color:[1.0,0.75,1.0,1.0]} ~ ~ ~ 0 0 0 0 1");
		spawnAt(p, focus, "particle minecraft:sweep_attack ~ ~ ~ 1.2 0.4 1.2 0 4");
		spawnAt(p, focus, "particle minecraft:cherry_leaves ~ ~ ~ 1.8 0.8 1.8 0.04 28");
		spawnAt(p, focus, "particle minecraft:soul_fire_flame ~ ~ ~ 1.4 0.7 1.4 0.06 20");
		spawnAt(p, focus, "particle minecraft:end_rod ~ ~ ~ 1.6 0.6 1.6 0.08 18");
		spawnAt(p, focus, "playsound minecraft:entity.player.attack.sweep player @a[distance=..28] ~ ~ ~ 1.0 0.65");
		spawnAt(p, focus, "playsound minecraft:entity.warden.sonic_boom player @a[distance=..28] ~ ~ ~ 0.35 1.65");
		spawnAt(p, focus, "playsound minecraft:block.amethyst_block.chime player @a[distance=..28] ~ ~ ~ 1.0 1.4");
		collectFoes(level, p, focus, 4.5, hit);

		for (LivingEntity e : hit) {
			e.hurtServer(level, level.damageSources().indirectMagic(p, p), 24.0f);
			Foes.glow(e, 80);
			e.setDeltaMovement(e.getDeltaMovement().add(dir.x * 0.35, 0.42, dir.z * 0.35));
			Life.at(e, "particle minecraft:cherry_leaves ~ ~1 ~ 0.3 0.4 0.3 0.03 8");
		}
	}

	private static void collectFoes(ServerLevel level, ServerPlayer p, Vec3 at, double r, Set<LivingEntity> out) {
		AABB box = new AABB(at.x - r, at.y - r, at.z - r, at.x + r, at.y + r, at.z + r);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, box, x -> Foes.caught(x, p))) out.add(e);
	}

	private static void spawnAt(ServerPlayer p, Vec3 pos, String cmd) {
		MinecraftServer s = p.level().getServer();
		if (s == null || !(p.level() instanceof ServerLevel level)) return;
		var src = s.createCommandSourceStack().withSuppressedOutput()
			.withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER)
			.withLevel(level).withPosition(pos).withEntity(p);
		try { s.getCommands().performPrefixedCommand(src, cmd); } catch (Exception ignored) {}
	}
}
