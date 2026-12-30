package net.blackmarket.companion.gear;

import net.blackmarket.companion.boss.Fights;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.2l: THE KIT - what the armour sets, the pairs and trios and the followers' signature moves can do with the mod on the
 * server. Each is a mechanic the datapack can't do (a second jump, a blink, a hit from behind, a vein of ore, a blow that
 * only counts if it lands), kept to one per set and on a cooldown, so a set gets a trick, not a new tier. Without the mod
 * every set is as it was. Nothing is saved: cooldowns and charges are worked out afresh (a restart clears them).
 *
 * The sets (a full set worn: all four pieces of it; a reforged set does its old set's trick, a little better):
 *  AMBUSH       Shadowstep / Umbral - a blow from behind a monster while you're unseen: +40% / +60% (once per foe in 3 s).
 *               And going unseen (crouched, invisible) loses every monster more than 4 blocks off that had you.
 *  SHOULDER     Juggernaut / Bastion - sprint into a monster: it's thrown back and takes 3 / 5 (each foe once in 2 s).
 *  VEIN         Architect / Master Mason - crouch and mine an ore: up to 6 / 12 more of the same ore joined to it come too
 *               (your tool wears for each, and stops short of breaking).
 *  UNDERTOW     Tidecaller, Tidewarden / Leviathan - a blow while you're in water drags the foe to you and slows it;
 *               Leviathan's (in water or rain) also arcs to a second foe for 30% (every 1.5 s).
 *  BLOOD PRICE  Crimson Revenant / Sanguine Lord - under half health your blows heal you 10% / 15% of what they deal
 *               (two hearts a second at most).
 *  MIST STEP    Vampire Lord / Nosferatu - at night, jump again in mid-air: you blink 6 / 8 blocks ahead (10 s / 7 s rest).
 *  SPIN ATTACK  Hero of Time / Fierce Deity - hold crouch with a sword for 1.5 s, let go: a spin hits every monster within
 *               3.5 / 4.5 for 80% / 100% of your attack (8 s rest).
 *  LUCKY BREAK  Lucky - a blow of 2 hearts or more, one time in ten, misses you (every 15 s at most).
 *  SUNSTRIKE    Dawnbringer - in daylight under open sky, your blows on the undead set them alight and deal 2 more.
 *  LOW GRAVITY  Xenoplate / Bounty Hunter - jump again in mid-air (once a jump, every 2 s); the Hunter's is a SCREW ATTACK
 *               (4 to monsters within 2.5 as you rise).
 *  GROUND POUND Plumber - crouch in mid-air, 2 blocks up or more: you slam down - 6 to monsters within 3, thrown up (6 s rest).
 *  VOID SKIN    Eldritch - an arrow or bolt, one time in four, passes through you.
 *  STAR-SHIELD  Starforged - a projectile is turned back at whoever shot it (every 8 s).
 *
 * Followers:
 *  OPENING      a follower's signature move (atk.sig: bm.ksg running) that lands leaves its foe open for 3 s: your next blow
 *               on it +35%.
 *  TAG TEAM     two followers in a pair (bm.mduo, phase288): you and either of them on the same foe within 1.5 s - the
 *               second blow +20% (each foe once in 3 s).
 *  FORMATION    a trio at your side (bm.mtrio): when you and all three have struck the same foe within 8 s, a finishing
 *               blow - 8 to it and 4 round it (every 20 s).
 */
public final class Kit {
	private Kit() {}

	static MinecraftServer SERVER;
	static boolean INNER;                                         // (our own extra blows: not modified again)

	public enum Trick { AMBUSH, SHOULDER, VEIN, UNDERTOW, BLOOD, MIST, SPIN, LUCK, SUN, JUMP, POUND, VOID, DEFLECT }
	public record Set_(Trick trick, int lv) {}
	public static final Map<String, Set_> SETS = Map.ofEntries(
		Map.entry("shadowstep", new Set_(Trick.AMBUSH, 1)), Map.entry("umbral", new Set_(Trick.AMBUSH, 2)),
		Map.entry("juggernaut", new Set_(Trick.SHOULDER, 1)), Map.entry("bastion", new Set_(Trick.SHOULDER, 2)),
		Map.entry("architect", new Set_(Trick.VEIN, 1)), Map.entry("mason", new Set_(Trick.VEIN, 2)),
		Map.entry("tidecaller", new Set_(Trick.UNDERTOW, 1)), Map.entry("tidewarden", new Set_(Trick.UNDERTOW, 1)), Map.entry("leviathan", new Set_(Trick.UNDERTOW, 2)),
		Map.entry("crimson", new Set_(Trick.BLOOD, 1)), Map.entry("sanguine", new Set_(Trick.BLOOD, 2)),
		Map.entry("vampire", new Set_(Trick.MIST, 1)), Map.entry("nosferatu", new Set_(Trick.MIST, 2)),
		Map.entry("hero", new Set_(Trick.SPIN, 1)), Map.entry("deity", new Set_(Trick.SPIN, 2)),
		Map.entry("lucky", new Set_(Trick.LUCK, 1)), Map.entry("solar", new Set_(Trick.SUN, 1)),
		Map.entry("xenoplate", new Set_(Trick.JUMP, 1)), Map.entry("hunter", new Set_(Trick.JUMP, 2)),
		Map.entry("plumber", new Set_(Trick.POUND, 1)), Map.entry("eldritch", new Set_(Trick.VOID, 1)), Map.entry("starforged", new Set_(Trick.DEFLECT, 1)));

	/** the set's trick, in a line or two, for its pieces' tooltips (the client mod shows them) */
	public static List<String> describe(String set) {
		Set_ k = SETS.get(set);
		if (k == null) return List.of();
		boolean two = k.lv == 2;
		return switch (k.trick) {
			case AMBUSH -> List.of("Ambush: a blow from behind while unseen, +" + (two ? 60 : 40) + "%;", "unseen, far monsters lose you.");
			case SHOULDER -> List.of("Shoulder Check: sprint into a monster -", "it's thrown back and takes " + (two ? 5 : 3) + ".");
			case VEIN -> List.of("Vein: crouch and mine an ore - up to " + (two ? 12 : 6), "more of it come too.");
			case UNDERTOW -> List.of("Undertow: blows in water drag foes to you" + (two ? "," : "."), two ? "and arc to one more (in rain too)." : "");
			case BLOOD -> List.of("Blood Price: under half health, blows heal", "you " + (two ? 15 : 10) + "% of what they deal.");
			case MIST -> List.of("Mist Step: at night, jump again in mid-air -", "a blink " + (two ? 8 : 6) + " blocks ahead (" + (two ? 7 : 10) + " s rest).");
			case SPIN -> List.of("Spin Attack: hold crouch with a sword 1.5 s,", "let go - every monster near is struck (8 s rest).");
			case LUCK -> List.of("Lucky Break: one big blow in ten misses you", "(every 15 s at most).");
			case SUN -> List.of("Sunstrike: in open daylight your blows set", "the undead alight, and deal 2 more.");
			case JUMP -> List.of(two ? "Screw Attack: jump again in mid-air -" : "Low Gravity: jump again in mid-air", two ? "the spin strikes what's near (4)." : "(every 2 s).");
			case POUND -> List.of("Ground Pound: crouch in mid-air - slam down,", "6 to the monsters round you (6 s rest).");
			case VOID -> List.of("Void Skin: one arrow in four passes", "straight through you.");
			case DEFLECT -> List.of("Star-shield: a projectile is turned back", "at whoever shot it (every 8 s).");
		};
	}

	static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

	/** the set worn whole, by its bm_set id - or null */
	public static String setOf(LivingEntity p) {
		String under = Partners.joined(p);
		if (under != null) return under;                              // (3.6d: the Unbound Crown is any set's fourth piece)
		String s = null;
		for (EquipmentSlot sl : ARMOR) {
			String t = bmSet(p.getItemBySlot(sl));
			if (t == null || (s != null && !s.equals(t))) return null;
			s = t;
		}
		return s;
	}

	public static String bmSet(ItemStack st) {
		if (st.isEmpty()) return null;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return null;
		var tag = cd.copyTag();
		String s = tag.getStringOr("bm_set", "");
		if (s.isEmpty()) s = tag.getStringOr("bm_arcset", "");          // (the Arcade's sets: phase216)
		return s.isEmpty() ? null : s;
	}

	static Set_ kit(LivingEntity p) {
		String s = setOf(p);
		return s == null ? null : SETS.get(s);
	}

	// ================================================================== state (nothing saved)
	static final class Me {
		Input last = Input.EMPTY;
		boolean airJumped, pounding; long jumpCd, mistCd, spinCd, poundCd, luckCd, deflectCd, healAt, arcAt, formCd, unseenAt;
		int charge;
	}
	static final Map<UUID, Me> ME = new HashMap<>();
	static Me me(ServerPlayer p) { return ME.computeIfAbsent(p.getUUID(), k -> new Me()); }

	/** per foe: who struck it last and when, its opening, its cooldowns */
	static final class Foe {
		final Map<UUID, Long> hits = new HashMap<>();             // (striker -> tick: the player and their followers)
		UUID openFor; long openTill, ambushAt, tagAt, shoveAt;
		final Map<UUID, Long> pairHit = new HashMap<>();          // (player -> the tick one of their paired followers struck it)
		final Map<UUID, Long> ownHit = new HashMap<>();           // (player -> the tick they struck it)
		long seen;
	}
	static final Map<Integer, Foe> FOES = new HashMap<>();
	static Foe foe(Entity e) { Foe f = FOES.computeIfAbsent(e.getId(), k -> new Foe()); f.seen = now(); return f; }

	static final ArrayDeque<Object[]> LATER = new ArrayDeque<>();    // [due tick, runnable]
	static void later(int ticks, Runnable r) { LATER.add(new Object[]{now() + ticks, r}); }

	static long now() { return SERVER == null ? 0 : SERVER.getTickCount(); }

	public static void init() {
		Partners.init();
		ServerTickEvents.END_SERVER_TICK.register(Kit::tick);
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			if (player instanceof ServerPlayer p && level instanceof ServerLevel lv) vein(p, lv, pos, state);
		});
	}

	static void tick(MinecraftServer s) {
		SERVER = s;
		long t = now();
		for (int i = LATER.size(); i > 0; i--) {
			Object[] o = LATER.poll();
			if ((long) o[0] <= t) { try { ((Runnable) o[1]).run(); } catch (RuntimeException ignored) {} }
			else LATER.add(o);
		}
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.isSpectator() || !p.isAlive()) { ME.remove(p.getUUID()); continue; }
			Me m = me(p);
			Input in = p.getLastClientInput();
			Set_ k = kit(p);
			if (k != null) {
				switch (k.trick) {
					case JUMP -> airJump(p, m, in, k.lv, t);
					case MIST -> mist(p, m, in, k.lv, t);
					case SPIN -> spin(p, m, in, k.lv, t);
					case POUND -> pound(p, m, in, t);
					case SHOULDER -> shoulder(p, k.lv, t);
					case AMBUSH -> { if (t % 10 == 0) unseen(p, m, t); }
					default -> {}
				}
			}
			if (p.onGround()) m.airJumped = false;
			m.last = in;
		}
		if (t % 200 == 0) FOES.values().removeIf(f -> t - f.seen > 600);
		if (t % 1200 == 0) ME.keySet().removeIf(u -> s.getPlayerList().getPlayer(u) == null);
	}

	// ================================================================== helpers
	/** (it's just been killed: it was one) */
	public static boolean hostile2(Entity e) { return e instanceof Enemy && !e.entityTags().contains("bm.npc") && !e.entityTags().contains("bm.ally"); }
	public static boolean hostile(Entity e) {
		if (!(e instanceof LivingEntity le) || !le.isAlive() || !(e instanceof Enemy)) return false;
		Set<String> t = e.entityTags();
		return !t.contains("bm.npc") && !t.contains("bm.ally") && !t.contains("bm.named") && !(e instanceof OwnableEntity o && o.getOwner() != null);
	}

	static List<LivingEntity> foesNear(ServerLevel lv, Vec3 at, double r) {
		List<LivingEntity> out = new ArrayList<>();
		for (Entity e : lv.getEntities((Entity) null, new AABB(at, at).inflate(r), Kit::hostile))
			if (e.position().distanceTo(at) <= r) out.add((LivingEntity) e);
		return out;
	}

	static void hit(ServerPlayer p, LivingEntity e, float amt, boolean magic) {
		INNER = true;
		try {
			DamageSource src = magic ? p.damageSources().indirectMagic(p, p) : p.damageSources().playerAttack(p);
			e.hurtServer((ServerLevel) p.level(), src, amt);
		} finally { INNER = false; }
	}

	static void push(Entity e, Vec3 v) {
		e.setDeltaMovement(v);
		e.syncVelocity = true;
		e.needsSync = true;
		if (e instanceof ServerPlayer sp) sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket(sp));     // (a player moves itself: told outright)
	}

	static void fx(ServerLevel lv, SimpleParticleType pt, Vec3 at, int n, double spread, double speed) {
		lv.sendParticles(pt, at.x, at.y, at.z, n, spread, spread * 0.6, spread, speed);
	}

	static void sound(ServerLevel lv, Vec3 at, SoundEvent ev, float vol, float pitch) {
		lv.playSound(null, at.x, at.y, at.z, ev, SoundSource.PLAYERS, vol, pitch);
	}

	static void bar(ServerPlayer p, String txt, int rgb) {
		p.sendSystemMessage(Component.literal(txt).withStyle(st -> st.withColor(TextColor.fromRgb(rgb)).withBold(true)), true);
	}

	static boolean sword(ItemStack st) { return st.is(ItemTags.SWORDS) || st.is(ItemTags.AXES); }

	// ================================================================== moves
	static boolean jumpPressed(Me m, Input in) { return in.jump() && !m.last.jump(); }

	/** LOW GRAVITY (Xenoplate) / SCREW ATTACK (Bounty Hunter) */
	static void airJump(ServerPlayer p, Me m, Input in, int lv, long t) {
		if (p.onGround() || m.airJumped || t < m.jumpCd || !jumpPressed(m, in) || p.isFallFlying() || p.isPassenger() || p.getAbilities().flying) return;
		m.airJumped = true; m.jumpCd = t + 40;
		Vec3 v = p.getDeltaMovement();
		push(p, new Vec3(v.x, lv == 2 ? 0.7 : 0.6, v.z));
		p.resetFallDistance();
		ServerLevel l = (ServerLevel) p.level();
		fx(l, lv == 2 ? ParticleTypes.FLAME : ParticleTypes.END_ROD, p.position(), 12, 0.3, 0.05);
		sound(l, p.position(), SoundEvents.FIREWORK_ROCKET_LAUNCH, 0.6f, 1.6f);
		if (lv == 2) {
			for (LivingEntity e : foesNear(l, p.position().add(0, 1, 0), 2.5)) hit(p, e, 4, false);
			fx(l, ParticleTypes.ELECTRIC_SPARK, p.position().add(0, 1, 0), 30, 0.8, 0.2);
		}
	}

	/** MIST STEP (Vampire Lord / Nosferatu): at night, jump again in mid-air - a blink ahead */
	static void mist(ServerPlayer p, Me m, Input in, int lv, long t) {
		if (p.onGround() || t < m.mistCd || !jumpPressed(m, in) || !p.level().isDarkOutside() || p.isPassenger() || p.getAbilities().flying) return;
		ServerLevel l = (ServerLevel) p.level();
		double yaw = Math.toRadians(p.getYRot());
		Vec3 dir = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 from = p.position(), to = from;
		double reach = lv == 2 ? 8 : 6;
		for (double d = 0.5; d <= reach; d += 0.5) {
			Vec3 at = from.add(dir.scale(d));
			if (!l.noCollision(p, p.getBoundingBox().move(at.subtract(from)))) break;
			to = at;
		}
		if (to.distanceTo(from) < 1) return;
		m.mistCd = t + (lv == 2 ? 140 : 200);
		fx(l, ParticleTypes.LARGE_SMOKE, from.add(0, 1, 0), 25, 0.4, 0.02);
		p.connection.teleport(to.x, to.y, to.z, p.getYRot(), p.getXRot());
		p.resetFallDistance();
		fx(l, ParticleTypes.SMOKE, to.add(0, 1, 0), 25, 0.4, 0.02);
		sound(l, to, SoundEvents.PHANTOM_FLAP, 0.8f, 0.7f);
		bar(p, "Mist Step", 0x9a0010);
	}

	/** SPIN ATTACK (Hero of Time / Fierce Deity): hold crouch with a sword, let go */
	static void spin(ServerPlayer p, Me m, Input in, int lv, long t) {
		boolean holding = in.shift() && p.onGround() && sword(p.getMainHandItem());
		if (holding) {
			m.charge++;
			if (m.charge == 30 && t >= m.spinCd) {
				fx((ServerLevel) p.level(), ParticleTypes.ENCHANTED_HIT, p.position().add(0, 1, 0), 14, 0.5, 0.1);
				sound((ServerLevel) p.level(), p.position(), SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 1.8f);
			}
			return;
		}
		int c = m.charge; m.charge = 0;
		if (c < 30 || t < m.spinCd || in.shift()) return;
		m.spinCd = t + 160;
		ServerLevel l = (ServerLevel) p.level();
		double r = lv == 2 ? 4.5 : 3.5;
		float dmg = (float) (p.getAttributeValue(Attributes.ATTACK_DAMAGE) * (lv == 2 ? 1.0 : 0.8));
		for (LivingEntity e : foesNear(l, p.position(), r)) {
			hit(p, e, dmg, false);
			Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1).normalize().scale(0.6);
			push(e, new Vec3(away.x, 0.25, away.z));
		}
		for (int i = 0; i < 16; i++) {
			double a = i * Math.PI / 8;
			Vec3 at = p.position().add(Math.cos(a) * r * 0.8, 1, Math.sin(a) * r * 0.8);
			l.sendParticles(ParticleTypes.SWEEP_ATTACK, at.x, at.y, at.z, 1, 0, 0, 0, 0);
		}
		sound(l, p.position(), SoundEvents.PLAYER_ATTACK_SWEEP, 1f, 0.8f);
		bar(p, "Spin Attack!", lv == 2 ? 0xe8ecff : 0x3cc85a);
	}

	/** GROUND POUND (Plumber): crouch in mid-air, a slam on landing */
	static void pound(ServerPlayer p, Me m, Input in, long t) {
		ServerLevel l = (ServerLevel) p.level();
		if (m.pounding) {
			if (!p.onGround()) { if (p.getDeltaMovement().y > -1.4) push(p, new Vec3(0, -1.6, 0)); return; }
			m.pounding = false;
			for (LivingEntity e : foesNear(l, p.position(), 3)) {
				hit(p, e, 6, false);
				push(e, new Vec3(0, 0.55, 0));
			}
			fx(l, ParticleTypes.CLOUD, p.position(), 30, 1.2, 0.05);
			l.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY(), p.getZ(), 1, 0, 0, 0, 0);
			sound(l, p.position(), SoundEvents.MACE_SMASH_GROUND_HEAVY, 1f, 1f);
			p.resetFallDistance();
			return;
		}
		if (p.onGround() || t < m.poundCd || !(in.shift() && !m.last.shift()) || p.isPassenger() || p.getAbilities().flying) return;
		BlockPos below = p.blockPosition();
		int clear = 0;
		while (clear < 3 && l.getBlockState(below.below(clear + 1)).getCollisionShape(l, below.below(clear + 1)).isEmpty()) clear++;
		if (clear < 2) return;
		m.pounding = true; m.poundCd = t + 120;
		push(p, new Vec3(0, -1.6, 0));
		sound(l, p.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.6f);
	}

	/** SHOULDER CHECK (Juggernaut / Bastion): sprint into a monster */
	static void shoulder(ServerPlayer p, int lv, long t) {
		if (!p.isSprinting()) return;
		ServerLevel l = (ServerLevel) p.level();
		for (Entity e : l.getEntities(p, p.getBoundingBox().inflate(0.45), Kit::hostile)) {
			Foe f = foe(e);
			if (t - f.shoveAt < 40) continue;
			f.shoveAt = t;
			Vec3 away = e.position().subtract(p.position()).multiply(1, 0, 1);
			if (away.lengthSqr() < 1e-4) away = p.getLookAngle().multiply(1, 0, 1);
			away = away.normalize().scale(lv == 2 ? 1.4 : 1.0);
			hit(p, (LivingEntity) e, lv == 2 ? 5 : 3, false);
			push(e, new Vec3(away.x, 0.35, away.z));
			fx(l, ParticleTypes.CRIT, e.position().add(0, 1, 0), 12, 0.3, 0.2);
			sound(l, e.position(), SoundEvents.SHIELD_BLOCK.value(), 1f, 0.6f);
		}
	}

	/** (Shadowstep / Umbral) unseen: monsters further off than 4 lose you */
	static void unseen(ServerPlayer p, Me m, long t) {
		if (!p.isShiftKeyDown() || !p.hasEffect(MobEffects.INVISIBILITY)) return;
		ServerLevel l = (ServerLevel) p.level();
		for (Entity e : l.getEntities(p, p.getBoundingBox().inflate(32), x -> x instanceof Mob)) {
			Mob mob = (Mob) e;
			if (mob.getTarget() == p && mob.distanceTo(p) > 4 && hostile(mob)) mob.setTarget(null);
		}
	}

	/** VEIN (Architect / Master Mason): crouch and mine an ore - the vein comes with it */
	static boolean VEINING;
	static void vein(ServerPlayer p, ServerLevel l, BlockPos pos, BlockState state) {
		if (VEINING || !p.isShiftKeyDown()) return;
		Set_ k = kit(p);
		if (k == null || k.trick != Trick.VEIN) return;
		Block b = state.getBlock();
		String id = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(b).getPath();
		if (!id.endsWith("_ore") && !id.equals("ancient_debris")) return;
		int max = k.lv == 2 ? 12 : 6, done = 0;
		ArrayDeque<BlockPos> q = new ArrayDeque<>();
		Set<BlockPos> seen = new HashSet<>();
		q.add(pos); seen.add(pos);
		VEINING = true;
		try {
			while (!q.isEmpty() && done < max) {
				BlockPos at = q.poll();
				for (int dx = -1; dx <= 1; dx++) for (int dy = -1; dy <= 1; dy++) for (int dz = -1; dz <= 1; dz++) {
					BlockPos n = at.offset(dx, dy, dz);
					if (done >= max || !seen.add(n) || n.distSqr(pos) > 36 || !l.getBlockState(n).is(b)) continue;
					ItemStack tool = p.getMainHandItem();
					if (tool.isDamageableItem() && tool.getMaxDamage() - tool.getDamageValue() <= 2) return;
					if (p.gameMode.destroyBlock(n)) { done++; q.add(n); }
				}
			}
		} finally {
			VEINING = false;
			if (done > 0) sound(l, Vec3.atCenterOf(pos), SoundEvents.AMETHYST_BLOCK_CHIME, 0.8f, 1.2f);
		}
	}

	// ================================================================== blows
	/** a player hurt: LUCKY BREAK, VOID SKIN, STAR-SHIELD. true: the blow never lands */
	public static boolean dodge(ServerPlayer p, DamageSource src, float amount) {
		if (INNER) return false;
		if (Partners.guard(p, src, amount)) return true;
		Set_ k = kit(p);
		if (k == null) return false;
		Me m = me(p);
		long t = now();
		ServerLevel l = (ServerLevel) p.level();
		boolean shot = src.getDirectEntity() instanceof Projectile;
		switch (k.trick) {
			case LUCK -> {
				if (amount >= 4 && t >= m.luckCd && p.getRandom().nextInt(10) == 0) {
					m.luckCd = t + 300;
					fx(l, ParticleTypes.HAPPY_VILLAGER, p.position().add(0, 1, 0), 16, 0.4, 0.1);
					sound(l, p.position(), SoundEvents.PLAYER_LEVELUP, 0.5f, 2f);
					bar(p, "Lucky break!", 0xffd040);
					return true;
				}
			}
			case VOID -> {
				if (shot && p.getRandom().nextInt(4) == 0) {
					fx(l, ParticleTypes.REVERSE_PORTAL, p.position().add(0, 1, 0), 20, 0.3, 0.05);
					sound(l, p.position(), SoundEvents.ENDERMAN_TELEPORT, 0.4f, 1.6f);
					return true;
				}
			}
			case DEFLECT -> {
				if (shot && t >= m.deflectCd) {
					m.deflectCd = t + 160;
					Entity by = src.getEntity();
					if (by instanceof LivingEntity le && le != p && le.isAlive()) {
						Vec3 a = p.position().add(0, 1.2, 0), b = le.position().add(0, le.getBbHeight() / 2, 0);
						for (int i = 0; i <= 10; i++) {
							Vec3 c = a.lerp(b, i / 10.0);
							l.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 1, 0, 0, 0, 0);
						}
						float back = amount;
						later(1, () -> hit(p, le, back, true));
					}
					fx(l, ParticleTypes.END_ROD, p.position().add(0, 1, 0), 16, 0.4, 0.05);
					sound(l, p.position(), SoundEvents.SHIELD_BLOCK.value(), 1f, 1.5f);
					bar(p, "Star-shield!", 0xffb04a);
					return true;
				}
			}
			default -> {}
		}
		return false;
	}

	/** a blow on a foe, by a player or a player's follower: what it's worth now */
	public static float dealt(LivingEntity target, DamageSource src, float amount) {
		if (INNER || amount <= 0 || !hostile(target)) return amount;
		Entity by = src.getEntity();
		if (by == null) return amount;
		long t = now();
		boolean landing = target.damageCooldownTime <= 10;           // (inside its i-frames a blow is discarded: no tricks for it)
		// (a blow in the foe's i-frames still counts as joining in - a pair's timing, a trio's four - though it earns nothing itself)
		if (by instanceof ServerPlayer p) {
			if (!landing) { joined(p, target, p.getUUID(), t); return amount; }
			return byPlayer(p, target, src, amount, t);
		}
		if (by instanceof OwnableEntity o && o.getOwner() instanceof ServerPlayer p && by.entityTags().contains("bm.ally")) {
			if (!landing) {
				MinecraftServer s = p.level().getServer();
				if (Fights.score(s, by, "bm.mduo", 0) >= 1) foe(target).pairHit.put(p.getUUID(), t);
				if (Fights.score(s, by, "bm.mtrio", 0) >= 1) joined(p, target, by.getUUID(), t);
				return amount;
			}
			return byFollower(p, by, target, amount, t);
		}
		return amount;
	}

	static float byPlayer(ServerPlayer p, LivingEntity target, DamageSource src, float amount, long t) {
		boolean melee = src.getDirectEntity() == p;
		ServerLevel l = (ServerLevel) p.level();
		Foe f = foe(target);
		float mult = 1f, plus = 0f;
		// (OPENING: a follower's signature move left it open)
		if (p.getUUID().equals(f.openFor) && t <= f.openTill) {
			mult *= 1.35f; f.openFor = null;
			fx(l, ParticleTypes.CRIT, target.position().add(0, target.getBbHeight() * 0.6, 0), 20, 0.4, 0.3);
			sound(l, target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.8f);
			bar(p, "OPENING!", 0xffe060);
		}
		// (TAG TEAM: a paired follower struck it a moment ago)
		Long ph = f.pairHit.get(p.getUUID());
		if (ph != null && t - ph <= 30 && t - f.tagAt >= 60) {
			f.tagAt = t; mult *= 1.2f;
			tagFx(l, target);
			bar(p, "TAG TEAM!", 0x7ad0ff);
		}
		f.ownHit.put(p.getUUID(), t);
		Set_ k = kit(p);
		if (k != null && melee) {
			switch (k.trick) {
				case AMBUSH -> {
					if (p.hasEffect(MobEffects.INVISIBILITY) && behind(p, target) && t - f.ambushAt >= 60) {
						f.ambushAt = t; mult *= k.lv == 2 ? 1.6f : 1.4f;
						fx(l, ParticleTypes.SQUID_INK, target.position().add(0, 1, 0), 12, 0.3, 0.05);
						sound(l, target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.6f);
						bar(p, "Ambush!", 0x7b3fd1);
					}
				}
				case SUN -> {
					if (target.is(EntityTypeTags.UNDEAD) && p.level().isBrightOutside() && p.level().canSeeSkyFromBelowWater(p.blockPosition().above())) {
						plus += 2;
						target.igniteForSeconds(4);
						fx(l, ParticleTypes.FLAME, target.position().add(0, 1, 0), 10, 0.3, 0.03);
					}
				}
				case UNDERTOW -> {
					boolean wet = k.lv == 2 ? p.isInWaterOrRain() : p.isInWater();
					if (wet) {
						later(1, () -> {
							Vec3 to = p.position().subtract(target.position()).multiply(1, 0, 1);
							if (to.lengthSqr() > 1) push(target, to.normalize().scale(0.7).add(0, 0.1, 0));
							target.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1));
						});
						fx(l, ParticleTypes.SPLASH, target.position().add(0, 1, 0), 20, 0.4, 0.1);
						Me m = me(p);
						if (k.lv == 2 && t >= m.arcAt) {
							for (LivingEntity o : foesNear(l, target.position(), 5)) {
								if (o == target) continue;
								m.arcAt = t + 30;
								float arc = amount * 0.3f;
								Vec3 a = target.position().add(0, 1, 0), b = o.position().add(0, 1, 0);
								for (int i = 0; i <= 8; i++) { Vec3 c = a.lerp(b, i / 8.0); l.sendParticles(ParticleTypes.BUBBLE_POP, c.x, c.y, c.z, 2, 0.05, 0.05, 0.05, 0); }
								later(1, () -> hit(p, o, arc, true));
								break;
							}
						}
					}
				}
				default -> {}
			}
		}
		float out = amount * mult + plus;
		if (k != null && melee && k.trick == Trick.BLOOD && p.getHealth() < p.getMaxHealth() / 2) {
			Me m = me(p);
			if (t >= m.healAt) {
				m.healAt = t + 20;
				float h = Math.min(out * (k.lv == 2 ? 0.15f : 0.10f), 4f);
				p.heal(h);
				fx(l, ParticleTypes.DAMAGE_INDICATOR, target.position().add(0, 1, 0), 6, 0.3, 0.05);
			}
		}
		trio(p, target, f, p.getUUID(), t);
		return out;
	}

	static float byFollower(ServerPlayer p, Entity fol, LivingEntity target, float amount, long t) {
		ServerLevel l = (ServerLevel) p.level();
		Foe f = foe(target);
		float mult = 1f;
		MinecraftServer s = l.getServer();
		// (its signature move landing: the foe is open to you)
		if (Fights.score(s, fol, "bm.ksg", 0) >= 1) {
			if (!p.getUUID().equals(f.openFor) || t > f.openTill) {
				fx(l, ParticleTypes.ENCHANTED_HIT, target.position().add(0, target.getBbHeight() * 0.6, 0), 16, 0.3, 0.2);
				bar(p, "An opening - strike!", 0xffe060);
			}
			f.openFor = p.getUUID(); f.openTill = t + 60;
		}
		if (Fights.score(s, fol, "bm.mduo", 0) >= 1) {
			Long oh = f.ownHit.get(p.getUUID());
			if (oh != null && t - oh <= 30 && t - f.tagAt >= 60) {
				f.tagAt = t; mult *= 1.2f;
				tagFx(l, target);
				bar(p, "TAG TEAM!", 0x7ad0ff);
			}
			f.pairHit.put(p.getUUID(), t);
		}
		if (Fights.score(s, fol, "bm.mtrio", 0) >= 1) trio(p, target, f, fol.getUUID(), t);
		return amount * mult;
	}

	static void tagFx(ServerLevel l, LivingEntity target) {
		fx(l, ParticleTypes.HEART, target.position().add(0, target.getBbHeight() + 0.3, 0), 3, 0.3, 0);
		fx(l, ParticleTypes.CRIT, target.position().add(0, target.getBbHeight() * 0.6, 0), 14, 0.3, 0.3);
		sound(l, target.position(), SoundEvents.PLAYER_ATTACK_STRONG, 1f, 1.3f);
	}

	static void joined(ServerPlayer p, LivingEntity target, UUID who, long t) {
		Foe f = foe(target);
		if (who.equals(p.getUUID())) f.ownHit.put(who, t);
		trio(p, target, f, who, t);
	}

	/** FORMATION: you and your trio, all four on one foe within 8 s */
	static void trio(ServerPlayer p, LivingEntity target, Foe f, UUID who, long t) {
		MinecraftServer s = p.level().getServer();
		if (Fights.score(s, p, "bm.trio", 0) < 1) return;
		f.hits.put(who, t);
		Me m = me(p);
		if (t < m.formCd || !f.hits.containsKey(p.getUUID())) return;
		int folk = 0;
		for (Iterator<Map.Entry<UUID, Long>> it = f.hits.entrySet().iterator(); it.hasNext(); ) {
			Map.Entry<UUID, Long> e = it.next();
			if (t - e.getValue() > 160) { it.remove(); continue; }
			if (!e.getKey().equals(p.getUUID())) {
				Entity fol = ((ServerLevel) p.level()).getEntity(e.getKey());
				if (fol instanceof OwnableEntity o && o.getOwner() == p && Fights.score(s, fol, "bm.mtrio", 0) >= 1) folk++;
			}
		}
		if (folk < 3 || t - f.hits.get(p.getUUID()) > 160) return;
		m.formCd = t + 400;
		f.hits.clear();
		ServerLevel l = (ServerLevel) p.level();
		later(2, () -> {
			if (!target.isAlive()) return;
			Vec3 at = target.position();
			hit(p, target, 8, true);
			for (LivingEntity o : foesNear(l, at, 3)) if (o != target) hit(p, o, 4, true);
			l.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, at.x, at.y + 1, at.z, 50, 0.6, 0.8, 0.6, 0.4);
			l.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y + 1, at.z, 1, 0, 0, 0, 0);
			sound(l, at, SoundEvents.TOTEM_USE, 0.6f, 1.4f);
		});
		bar(p, "FORMATION STRIKE!", 0xffcf40);
	}

	static boolean behind(ServerPlayer p, LivingEntity e) {
		double yaw = Math.toRadians(e.yBodyRot);
		Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 to = p.position().subtract(e.position()).multiply(1, 0, 1);
		if (to.lengthSqr() < 1e-4) return false;
		return fwd.dot(to.normalize()) < -0.5;
	}
}
