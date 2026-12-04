package net.blackmarket.companion.boss;

import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.2l: THE HARD FIGHTS, HARDER - the Dread Sovereign, Admiral Vexis and the three Dread bosses, with the mod on the server.
 * The datapack fight is untouched without it: every change here is either Java the datapack can't do, or a tag the datapack
 * reads only when #present bm.mod is 1 (phase287). Everything is worked out afresh each tick; nothing is saved.
 *
 *  SHAPES      the Sovereign's SWEEP is a true arc in front of it (bm.marc), and cover is a real ray through the blocks'
 *              shapes (bm.mcov): a pillar covers you, the air beside it doesn't.
 *  WEAK POINTS where a blow or an arrow lands on the model (Bodies): the Sovereign's plate turns blows until it cracks, its
 *              helm, heart and eye are open; Vexis's cockpit; the Snowbeast's hat; the Witch's head; the Sawshark's head.
 *  CHEESE      no building in a fight (blocks placed crumble), no boats or minecarts, no gliding, no pearls or chorus fruit -
 *              and the boss answers whoever tried, with a move of its own (the Sovereign's chains, Vexis's drop-pods, a sigil).
 *  WARNINGS    each modded player is sent the hazards near them (circles about to burst, shockwave rings, the sweep's arc)
 *              with how far along they are; the client mod draws them (Warnings).
 *  HEALTH      the 1024 cap on max health lifted (MaxHealthMixin), so the Sovereign's and Vexis's pools keep growing with the
 *              party (phase287).
 *  SUSTAIN     healing at 60% in a fight; one totem per fight; a golden apple's cooldown (20 s, 45 s enchanted).
 *  PRECISION   a shield raised just before a blow PARRIES it (back at the boss, half again); a different blow straight after
 *              another lands in full (no invulnerability frames between two attacks); the boss hits harder against strong
 *              gear and a fast kill (ADAPT); and it turns on whoever is shooting it from afar (bm.mpick).
 */
public final class Fights {
	private Fights() {}

	public enum Kind {
		SOV("The Dread Sovereign", 42, "the Sovereign's chains"),
		VEX("Admiral Vexis", 36, "the hive's gravity"),
		DB(null, 32, "the Dread");
		final String name; final double radius; final String hold;
		Kind(String name, double radius, String hold) { this.name = name; this.radius = radius; this.hold = hold; }
	}

	public static final class Fight {
		public final Mob host; public final Kind kind; final String dbk;
		final List<ServerPlayer> fighters = new ArrayList<>();
		final Set<UUID> totems = new HashSet<>();
		final Map<UUID, float[]> ranged = new HashMap<>();      // player -> [damage, last tick]
		final float[] hpSamples = new float[10]; int hpAt = 0; float lastHp = -1;
		double gear = 1.0, speed = 1.0; boolean told;
		long seen;
		Fight(Mob host, Kind kind, String dbk) { this.host = host; this.kind = kind; this.dbk = dbk; }
		public String name() { return kind.name != null ? kind.name : host.getName().getString(); }
		public double adapt() { return Math.min(1.5, gear * speed); }
	}

	private static final Map<Integer, Fight> FIGHTS = new HashMap<>();
	private static final Map<UUID, Integer> GAPPLE = new HashMap<>(), EGAPPLE = new HashMap<>();
	private static final Map<UUID, Long> CHEESED = new HashMap<>(), PARRIED = new HashMap<>(), TOLD = new HashMap<>(), PICKED = new HashMap<>();
	private static final Map<UUID, Object[]> LAST_BLOW = new HashMap<>();      // player -> [tick, damage type]
	private static final List<Object[]> CRUMBLE = new ArrayList<>();          // [level, pos, state, due tick]
	static final double HEAL = 0.6;
	static final int GAPPLE_CD = 20 * 20, EGAPPLE_CD = 45 * 20, PARRY_WINDOW = 8, COMBO = 10, CRUMBLE_T = 30, CHEESE_CD = 160;
	static final double ARC_R = 13.5, ARC_HALF = 75, ARC_UP = 7;
	private static MinecraftServer SERVER;

	public static void init() {
		ServerTickEvents.START_SERVER_TICK.register(Fights::tick);
	}

	// ------------------------------------------------------------------------------------------------- queries (the mixins)

	/** the live fight a player is in, or null */
	public static Fight of(Entity p) {
		if (!(p instanceof ServerPlayer sp) || sp.isSpectator() || sp.isCreative()) return null;
		for (Fight f : FIGHTS.values()) if (f.fighters.contains(sp)) return f;
		return null;
	}

	/** the live fight whose boss this is, or null */
	public static Fight ofHost(Entity e) {
		Fight f = e == null ? null : FIGHTS.get(e.getId());
		return f != null && f.host == e && !e.isRemoved() ? f : null;
	}

	static long now() { return SERVER == null ? 0 : SERVER.getTickCount(); }

	// ------------------------------------------------------------------------------------------------- each tick

	static void tick(MinecraftServer s) {
		SERVER = s;
		long t = s.getTickCount();
		if (t % 5 == 0) find(s);
		FIGHTS.values().removeIf(f -> f.host.isRemoved() || !f.host.isAlive() || !live(s, f) || t - f.seen > 40);
		Set<ServerPlayer> inAny = new HashSet<>();
		for (Fight f : FIGHTS.values()) {
			f.fighters.clear();
			ServerLevel lv = (ServerLevel) f.host.level();
			for (ServerPlayer p : lv.players())
				if (!p.isSpectator() && !p.isCreative() && p.isAlive() && p.distanceTo(f.host) <= f.kind.radius) f.fighters.add(p);
			inAny.addAll(f.fighters);
			shapes(f);
			pick(f, t);
			if (t % 20 == 0) measure(f, t);
			for (ServerPlayer p : f.fighters) cheese(f, p, t);
		}
		// (tags only fighters carry: off everyone else)
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!inAny.contains(p)) for (String tag : new String[] { "bm.marc", "bm.mcov", "bm.mpick" }) p.removeTag(tag);
			apples(p, inAny.contains(p));
		}
		crumble(s, t);
		if (t % 2 == 0) Warnings.send(s);
	}

	/** the hard bosses near players, as they wake */
	static void find(MinecraftServer s) {
		long t = s.getTickCount();
		for (ServerLevel lv : s.getAllLevels()) {
			if (lv.players().isEmpty()) continue;
			Set<Integer> done = new HashSet<>();
			for (ServerPlayer p : lv.players()) {
				for (Mob m : lv.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(56), Fights::boss)) {
					if (!done.add(m.getId())) continue;
					Fight f = FIGHTS.get(m.getId());
					if (f == null || f.host != m) {
						Kind k = m.entityTags().contains("bm.usov") ? Kind.SOV : m.entityTags().contains("bm.avx") ? Kind.VEX : Kind.DB;
						String dbk = null;
						for (String tag : m.entityTags()) if (tag.startsWith("bm.db_")) dbk = tag.substring(6);
						f = new Fight(m, k, dbk);
						if (!live(s, f)) continue;
						FIGHTS.put(m.getId(), f);
					}
					f.seen = t;
				}
			}
		}
	}

	static boolean boss(Mob m) {
		Set<String> t = m.entityTags();
		return t.contains("bm.usov") || t.contains("bm.avx") || (t.contains("bm.db") && !t.contains("bm.dbfall"));
	}

	static boolean live(MinecraftServer s, Fight f) {
		Set<String> t = f.host.entityTags();
		return switch (f.kind) {
			case SOV -> t.contains("bm.svlive");
			case VEX -> t.contains("bm.vxlive");
			case DB -> !t.contains("bm.dbfall") && score(s, f.host, "bm.dba", 0) != 30 && score(s, f.host, "bm.dba", 0) != 31;
		};
	}

	public static int score(MinecraftServer s, Entity e, String obj, int dflt) {
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) return dflt;
		ReadOnlyScoreInfo i = s.getScoreboard().getPlayerScoreInfo(e, o);
		return i == null ? dflt : i.value();
	}

	// ------------------------------------------------------------------------------------------------- 1: shapes

	/** the arc in front of the Sovereign (bm.marc) and real cover from it (bm.mcov) */
	static void shapes(Fight f) {
		if (f.kind != Kind.SOV) return;
		Vec3 o = f.host.position();
		Vec3 eye = o.add(0, 3, 0);
		float yaw = f.host.getYRot();
		for (ServerPlayer p : f.fighters) {
			if (inArc(o, yaw, p.position(), ARC_R, ARC_HALF, ARC_UP)) p.addTag("bm.marc"); else p.removeTag("bm.marc");
			if (covered(f.host, eye, p.getEyePosition())) p.addTag("bm.mcov"); else p.removeTag("bm.mcov");
		}
	}

	public static boolean inArc(Vec3 o, float yaw, Vec3 at, double r, double half, double up) {
		double dx = at.x - o.x, dz = at.z - o.z, dy = at.y - o.y;
		if (dy < -2 || dy > up) return false;
		double d = Math.sqrt(dx * dx + dz * dz);
		if (d > r) return false;
		if (d < 2.5) return true;                                    // (at its feet: the blade passes through you)
		double ang = Math.toDegrees(Math.atan2(-dx, dz));            // (Minecraft's yaw: 0 = +z, 90 = -x)
		double diff = ((ang - yaw) % 360 + 540) % 360 - 180;
		return Math.abs(diff) <= half;
	}

	/** is there anything solid (by its real shape) between from and to? */
	public static boolean covered(Entity by, Vec3 from, Vec3 to) {
		var hit = by.level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, by));
		return hit.getType() != HitResult.Type.MISS;
	}

	// ------------------------------------------------------------------------------------------------- 2: weak points

	/** a blow on the boss's body: how much of it counts, by the part it lands on (1 when there's no part to tell) */
	public static float weak(Fight f, DamageSource src) {
		Entity who = src.getEntity(), what = src.getDirectEntity();
		if (!(who instanceof ServerPlayer p)) return 1f;
		Bodies.Body b = Bodies.of(f.host);
		if (b == null) return 1f;
		Vec3 from, to;
		if (what instanceof Projectile pr) {
			Vec3 v = pr.getDeltaMovement();
			from = pr.position().subtract(v.scale(1.5)); to = pr.position().add(v.scale(1.5));
		} else {
			from = p.getEyePosition(); to = from.add(p.getLookAngle().scale(9));
		}
		Display part = b.part(from, to, 0.15);
		if (part == null) return 1f;
		String name = partName(part);
		float m = mult(f, name);
		if (m > 1.01f) {
			((ServerLevel) f.host.level()).sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, part.getX(), part.getY() + 0.5, part.getZ(), 12, 0.4, 0.4, 0.4, 0.3);
			tell(p, Component.literal("WEAK POINT").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), 10);
			f.host.level().playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1f, 0.8f);
		} else if (m < 0.99f) {
			tell(p, Component.literal("It glances off - find its weak point").withStyle(ChatFormatting.GRAY), 30);
			f.host.level().playSound(null, part.getX(), part.getY(), part.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.35f, 1.8f);
		}
		return m;
	}

	/** (the /bmcompanion aim report) the boss part under a player's crosshair and what a blow there counts for */
	public static String aimed(ServerPlayer p) {
		for (Fight f : FIGHTS.values()) {
			Bodies.Body b = Bodies.of(f.host);
			if (b == null || f.host.level() != p.level()) continue;
			Vec3 from = p.getEyePosition();
			Display part = b.part(from, from.add(p.getLookAngle().scale(9)), 0.15);
			if (part != null) return f.name() + ": " + partName(part) + " x" + mult(f, partName(part));
		}
		return "none";
	}

	static String partName(Display d) {
		for (String t : d.entityTags()) {
			if (t.startsWith("bm.svr_") || t.startsWith("bm.vxr_")) return t.substring(7);
			if (t.startsWith("bm.dbr_") && t.indexOf('_', 7) > 0) return t.substring(t.indexOf('_', 7) + 1);
		}
		return "";
	}

	static final Set<String> SOV_PLATE = Set.of("body", "chest", "armr", "arml", "forer", "forel", "legr", "legl", "shinr", "shinl");
	static final Set<String> VEX_FRAME = Set.of("body", "armr", "arml", "forer", "forel", "legr", "legl", "shinr", "shinl", "footr", "footl", "podr", "podl", "back");

	static float mult(Fight f, String part) {
		int form;
		switch (f.kind) {
			case SOV:
				form = score(SERVER, f.host, "bm.svph", 1);
				if (part.equals("weapon")) return 0.4f;
				if (form <= 1) return part.equals("head") ? 1.5f : SOV_PLATE.contains(part) ? 0.6f : 1f;     // (the helm's slit; the plate)
				if (form == 2) return part.equals("chest") ? 1.5f : 1f;                                       // (the heart)
				return part.equals("head") ? 1.6f : 1f;                                                       // (the eye)
			case VEX:
				form = score(SERVER, f.host, "bm.vxph", 1);
				if (form <= 1) return part.equals("chest") ? 1.6f : VEX_FRAME.contains(part) ? 0.7f : 1f;     // (the cockpit; the frame)
				return part.equals("head") ? 1.5f : 1f;
			default:
				String k = f.dbk == null ? "" : f.dbk;
				return switch (k) {
					case "snow" -> part.equals("hat") ? 1.6f : part.equals("body") ? 0.8f : 1f;
					case "witch" -> part.equals("head") ? 1.4f : 1f;
					case "shark" -> part.equals("head") ? 1.3f : part.startsWith("tail") ? 0.75f : 1f;
					default -> 1f;
				};
		}
	}

	/** an arrow (or anything shot) that struck the boss: whoever shot it is its next target, if they keep at it */
	public static void struck(Fight f, DamageSource src, float amount) {
		if (src.getDirectEntity() instanceof Projectile && src.getEntity() instanceof ServerPlayer p && p.distanceTo(f.host) > 6) {      // (shot from afar)
			float[] r = f.ranged.computeIfAbsent(p.getUUID(), u -> new float[2]);
			if (now() - (long) r[1] > 200) r[0] = 0;
			r[0] += amount; r[1] = now();
		}
	}

	// ------------------------------------------------------------------------------------------------- 3: cheese

	static void cheese(Fight f, ServerPlayer p, long t) {
		String why = null;
		Entity v = p.getVehicle();
		if (v != null && v.entityTags().stream().noneMatch(x -> x.startsWith("bm."))) {
			p.stopRiding();
			why = "can't be fought from a " + v.getType().getDescription().getString().toLowerCase();
		}
		if (p.isFallFlying()) {
			p.stopFallFlying();
			why = "drags you out of the air";
		}
		if (why != null) answer(f, p, why);
	}

	/** someone tried to cheese it: tell them, and the boss answers them (no more than once in 8 s) */
	public static void answer(Fight f, ServerPlayer p, String why) {
		long t = now();
		p.sendOverlayMessage(Component.literal(f.name() + " " + why + "!").withStyle(ChatFormatting.RED));
		Long last = CHEESED.get(p.getUUID());
		if (last != null && t - last < CHEESE_CD) return;
		CHEESED.put(p.getUUID(), t);
		String fn = switch (f.kind) { case SOV -> "sov"; case VEX -> "vex"; case DB -> f.dbk == null ? null : "db_" + f.dbk; };
		if (fn == null) return;
		run(p, "function bm:mod/cheese/" + fn);
	}

	static void run(ServerPlayer p, String cmd) {
		var src = SERVER.createCommandSourceStack().withSuppressedOutput();
		SERVER.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + cmd);
	}

	/** a pearl or chorus fruit in a fight: refused */
	public static boolean refuseUse(ServerPlayer p, ItemStack st) {
		if (!(st.is(Items.ENDER_PEARL) || st.is(Items.CHORUS_FRUIT))) return false;
		Fight f = of(p);
		if (f == null) return false;
		answer(f, p, "holds you here - " + f.kind.hold + " won't let you slip away");
		p.inventoryMenu.sendAllDataToRemote();
		return true;
	}

	/** a block placed in a fight: it crumbles a moment later */
	public static void placed(ServerPlayer p, BlockPos pos) {
		Fight f = of(p);
		if (f == null) return;
		ServerLevel lv = (ServerLevel) p.level();
		CRUMBLE.add(new Object[] { lv, pos.immutable(), lv.getBlockState(pos), now() + CRUMBLE_T });
		answer(f, p, "won't let you build your way out");
	}

	static void crumble(MinecraftServer s, long t) {
		for (Iterator<Object[]> it = CRUMBLE.iterator(); it.hasNext(); ) {
			Object[] c = it.next();
			if ((long) c[3] > t) continue;
			it.remove();
			ServerLevel lv = (ServerLevel) c[0]; BlockPos pos = (BlockPos) c[1];
			BlockState st = lv.getBlockState(pos);
			if (st.getBlock() == ((BlockState) c[2]).getBlock() && !st.isAir()) lv.destroyBlock(pos, true);
		}
	}

	// ------------------------------------------------------------------------------------------------- 6: sustain

	public static float heal(LivingEntity e, float amount) {
		return of(e) != null ? (float) (amount * HEAL) : amount;
	}

	/** may this totem save them? one each, each fight */
	public static boolean totemAllowed(LivingEntity e) {
		Fight f = of(e);
		if (f == null || !f.totems.contains(e.getUUID())) return true;
		((ServerPlayer) e).sendSystemMessage(Component.literal("Your totem has nothing left to give against " + f.name() + ".").withStyle(ChatFormatting.DARK_RED));
		return false;
	}

	public static void totemUsed(LivingEntity e) {
		Fight f = of(e);
		if (f == null) return;
		f.totems.add(e.getUUID());
		((ServerPlayer) e).sendSystemMessage(Component.literal("Your totem saved you - it won't again, this fight.").withStyle(ChatFormatting.GOLD));
	}

	static void apples(ServerPlayer p, boolean fighting) {
		apple(p, fighting, Items.GOLDEN_APPLE, GAPPLE, GAPPLE_CD);
		apple(p, fighting, Items.ENCHANTED_GOLDEN_APPLE, EGAPPLE, EGAPPLE_CD);
	}

	static void apple(ServerPlayer p, boolean fighting, Item it, Map<UUID, Integer> seen, int cd) {
		int n = p.getStats().getValue(Stats.ITEM_USED.get(it));
		Integer was = seen.put(p.getUUID(), n);
		if (fighting && was != null && n > was) {
			p.getCooldowns().addCooldown(new ItemStack(it), cd);
			tell(p, Component.literal("The fight leaves no time for another, yet").withStyle(ChatFormatting.GRAY), 0);
		}
	}

	// ------------------------------------------------------------------------------------------------- 7: precision

	/** a boss's blow on a player: parried (true: it doesn't land), or let through - a different blow straight after another
	 *  ignores the invulnerability left from the first */
	public static boolean blow(ServerPlayer p, DamageSource src, float amount) {
		Fight f = ofHost(src.getEntity());
		if (f == null || !f.fighters.contains(p)) return false;
		long t = now();
		if (p.isUsingItem() && p.getUseItem().is(Items.SHIELD) && p.getTicksUsingItem() <= PARRY_WINDOW) {
			Vec3 look = p.getLookAngle(), to = f.host.position().subtract(p.position());
			Long last = PARRIED.get(p.getUUID());
			if (look.x * to.x + look.z * to.z > 0 && (last == null || t - last > 10)) {
				PARRIED.put(p.getUUID(), t);
				ServerLevel lv = (ServerLevel) p.level();
				lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.2f, 1.4f);
				lv.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.ANVIL_LAND, SoundSource.PLAYERS, 0.5f, 2f);
				lv.sendParticles(net.minecraft.core.particles.ParticleTypes.ENCHANTED_HIT, p.getX(), p.getY() + 1.2, p.getZ(), 30, 0.5, 0.5, 0.5, 0.4);
				f.host.hurtServer(lv, lv.damageSources().playerAttack(p), amount * 1.5f);
				p.sendOverlayMessage(Component.literal("PARRIED!").withStyle(ChatFormatting.AQUA, ChatFormatting.BOLD));
				return true;
			}
		}
		Object[] last = LAST_BLOW.get(p.getUUID());
		String type = src.typeHolder().getRegisteredName();
		if (last != null && t - (long) last[0] < COMBO && !type.equals(last[1])) p.damageCooldownTime = 0;
		LAST_BLOW.put(p.getUUID(), new Object[] { t, type });
		return false;
	}

	/** how hard a boss's blow on a player lands: its measure of them */
	public static float adapt(LivingEntity target, DamageSource src, float amount) {
		if (!(target instanceof ServerPlayer)) return amount;
		Fight f = ofHost(src.getEntity());
		return f == null ? amount : (float) (amount * f.adapt());
	}

	/** every second: the party's gear, and how fast the boss is falling */
	static void measure(Fight f, long t) {
		if (f.fighters.isEmpty()) return;
		double g = 0;
		for (ServerPlayer p : f.fighters)
			g += p.getAttributeValue(Attributes.ARMOR) + p.getAttributeValue(Attributes.ARMOR_TOUGHNESS) + 2 * p.getAttributeValue(Attributes.ATTACK_DAMAGE);
		g /= f.fighters.size();
		f.gear = 1 + Math.max(0, Math.min(0.3, (g - 30) / 40));
		float hp = f.host.getHealth();
		float lost = f.lastHp < 0 ? 0 : Math.max(0, f.lastHp - hp);         // (a refilled pool isn't a loss)
		f.lastHp = hp;
		f.hpSamples[f.hpAt++ % f.hpSamples.length] = lost;
		float sum = 0; for (float x : f.hpSamples) sum += x;
		double dps = sum / f.hpSamples.length, par = 10.0 * f.fighters.size();
		f.speed = dps > par ? Math.min(1.2, 1 + (dps - par) / (4 * par)) : Math.max(1.0, f.speed - 0.01);
		if (!f.told && f.adapt() > 1.05) {
			f.told = true;
			for (ServerPlayer p : f.fighters) p.sendSystemMessage(Component.literal(f.name() + " takes your measure - and hits harder for it.").withStyle(ChatFormatting.DARK_RED, ChatFormatting.ITALIC));
		}
	}

	/** who it turns on: whoever is shooting it from afar (most in the last 10 s, at least 15), else the datapack's nearest */
	static void pick(Fight f, long t) {
		ServerPlayer best = null; float most = 15;
		for (ServerPlayer p : f.fighters) {
			float[] r = f.ranged.get(p.getUUID());
			if (r != null && t - (long) r[1] <= 200 && r[0] >= most) { most = r[0]; best = p; }
		}
		for (ServerPlayer p : f.fighters) if (p != best) p.removeTag("bm.mpick");
		if (best != null && best.addTag("bm.mpick")) {
			Long last = PICKED.get(best.getUUID());
			if (last == null || t - last > 400) {
				PICKED.put(best.getUUID(), t);
				best.sendOverlayMessage(Component.literal(f.name() + " turns on you, archer!").withStyle(ChatFormatting.RED));
			}
		}
	}

	static void tell(ServerPlayer p, Component c, int every) {
		Long last = TOLD.get(p.getUUID());
		if (every > 0 && last != null && now() - last < every) return;
		TOLD.put(p.getUUID(), now());
		p.sendOverlayMessage(c);
	}

	// ------------------------------------------------------------------------------------------------- 4: the hazards, for the client

	/** a hazard on the ground, as the client draws it: kind (0 circle, 1 ring, 2 arc), where, its radius, how far along (0..1,
	 *  or -1 unknown), its facing (an arc) and its colour */
	record Hazard(int kind, double x, double y, double z, double r, double p, float yaw, int rgb) {}

	record Spec(String tag, String obj, int fire, double r, int kind, int rgb) {}
	static final Spec[] SPECS = {
		new Spec("bm.vxmis", "bm.vxt", 30, 3.2, 0, 0xff2a1a),
		new Spec("bm.vxflip", "bm.vxt", 30, 3.5, 0, 0xb066ff),
		new Spec("bm.svcurse", "bm.svt", 28, 2.5, 0, 0x7aff5a),
		new Spec("bm.dbcurse", "bm.dbt", 30, 2.5, 0, 0x7aff5a),
		new Spec("bm.dbfzm", "bm.dbmt", 24, 2.2, 0, 0xff3a5a),
		new Spec("bm.svroot", null, 0, 1.7, 0, 0x6a2a8a),
		new Spec("bm.svring", "bm.svt", 0, 0.55, 1, 0xd81f2e),
		new Spec("bm.vxring", "bm.vxt", 0, 0.6, 1, 0x7aff6a),
	};

	static List<Hazard> hazards(ServerLevel lv, AABB box) {
		List<Hazard> out = new ArrayList<>();
		for (Marker m : lv.getEntitiesOfClass(Marker.class, box, x -> !x.entityTags().isEmpty())) {
			for (Spec sp : SPECS) {
				if (!m.entityTags().contains(sp.tag)) continue;
				int t = sp.obj == null ? -1 : score(lv.getServer(), m, sp.obj, 0);
				if (sp.kind == 1) out.add(new Hazard(1, m.getX(), m.getY(), m.getZ(), Math.max(0, t) * sp.r, sp.r, 0, sp.rgb));
				else out.add(new Hazard(0, m.getX(), m.getY(), m.getZ(), sp.r, t < 0 ? -1 : Math.min(1.0, t / (double) sp.fire), 0, sp.rgb));
				break;
			}
		}
		for (Fight f : FIGHTS.values()) {
			if (f.kind != Kind.SOV || f.host.level() != lv || !box.contains(f.host.position())) continue;
			if (score(lv.getServer(), f.host, "bm.sva", 0) == 8)                 // (the sweep, being wound up)
				out.add(new Hazard(2, f.host.getX(), f.host.getY(), f.host.getZ(), ARC_R, -1, f.host.getYRot(), 0xff2030));
		}
		return out;
	}

	static ListTag encode(List<Hazard> hs) {
		ListTag l = new ListTag();
		for (Hazard h : hs) {
			CompoundTag c = new CompoundTag();
			c.putInt("k", h.kind); c.putDouble("x", h.x); c.putDouble("y", h.y); c.putDouble("z", h.z);
			c.putDouble("r", h.r); c.putDouble("p", h.p); c.putFloat("w", h.yaw); c.putInt("c", h.rgb);
			l.add(c);
		}
		return l;
	}

	static final class Warnings {
		static final Map<UUID, Boolean> HAD = new HashMap<>();
		static void send(MinecraftServer s) {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) continue;
				List<Hazard> hs = hazards(p.level(), p.getBoundingBox().inflate(40));
				boolean had = HAD.getOrDefault(p.getUUID(), false);
				if (hs.isEmpty() && !had) continue;
				HAD.put(p.getUUID(), !hs.isEmpty());
				CompoundTag tag = new CompoundTag();
				tag.putString("screen", "warn");
				tag.put("h", encode(hs));
				ServerPlayNetworking.send(p, new BmPayload.ToClient(tag));
			}
		}
	}
}
