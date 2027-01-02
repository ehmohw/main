package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

/**
 * 6.7: A PROPER DUEL: what a Dread Shadow and an Elite of the Vorn have in common.
 *   THE RING     nothing else comes up out of the dark within 48 blocks of one, or of the Scorching Arachno-Lantern (the owner: "They actually prevent other mobs from spawning near them (so players can have a proper duel)"). Only what would have come: whoever's there already, theirs or yours, is let be (body/Hush).
 *   NULLIFIED    in its second half, your blessings are gone and stay gone, "until the player escapes or defeats them": the pack's own (phase280), kept topped up, two ticks short of a second, so that its countdown's never shown.
 *   PARRY        hit it back: who has only just swung, or got a shield up.
 *   MUSIC        client BattleMusic, by name.
 */
public final class Duel {
	private Duel() {}
	static final double RING = 48;
	/** (body/Hush) */
	static boolean still(ServerLevel lv, BlockPos at) {
		if (Shadows.at(lv, at, RING) || Elites.at(lv, at, RING)) return true;
		for (Entity e : Present.watched("bm.salboss")) if (e.level() == lv && e.distanceToSqr(at.getX(), at.getY(), at.getZ()) < RING * RING) return true;
		return false;
	}
	static void init() {
		Present.watch("bm.salboss"); net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> { if (e instanceof ServerPlayer p) { snap(p, "You died: the winning streak's over."); markDied(p); DIED_AT.put(p.getUUID(), Life.now); DreadAtmosphere.onPlayerDeath(p); if (Shadows.on(p)) clearOnLoss(p, "duel"); if (Elites.on(p)) clearOnLoss(p, "vorn"); } });
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> { if (!e.entityTags().contains(IDLE)) return true; if (src.getEntity() instanceof ServerPlayer) { Shadows.poke(e); Elites.poke(e); } return src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL); });
		// (the owner: "Life-leeching weapons and passives won't work on Elite Vorn or Dread Shadows": whatever a blow at one of them gives you back, you haven't got it. However it's given: an enchantment, the pack's own, a set)
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, took, blocked) -> { if ((e.entityTags().contains(Shadows.HOST) || e.entityTags().contains(Elites.HOST)) && src.getEntity() instanceof ServerPlayer p && DRY != null) DRY.computeIfAbsent(p.getUUID(), k -> new float[] { 0, p.getHealth(), p.getAbsorptionAmount() })[0] = Life.now + 3; if (src.getEntity() instanceof ServerPlayer p) Snare.felt(e, p); });
	}
	/** {till when, what they had the tick before, and over and above that} */
	private static final Map<UUID, float[]> DRY = new HashMap<>();
	private static void dry(ServerPlayer p) {
		float[] d = DRY.get(p.getUUID()); if (d == null) { if (Shadows.on(p) || Elites.on(p) || Life.now % 10 == 0 && still((ServerLevel) p.level(), p.blockPosition())) DRY.put(p.getUUID(), new float[] { 0, p.getHealth(), p.getAbsorptionAmount() }); return; }
		if (Life.now <= d[0] && p.isAlive()) { if (p.getHealth() > d[1] && d[1] > 0) p.setHealth(d[1]); if (p.getAbsorptionAmount() > d[2]) p.setAbsorptionAmount(d[2]); } else if (Life.now % 100 == 0 && !still((ServerLevel) p.level(), p.blockPosition())) { DRY.remove(p.getUUID()); return; }
		d[1] = p.getHealth(); d[2] = p.getAbsorptionAmount();
	}

	// ================================================================ when one may come at all
	/**
	 * The owner: "add some guards and protections. No more than 1 can spawn in a 5-10 min interval. If one is defeated, another can't spawn until the next night. 2-3 max on invasion or blood moon nights. And they can't spawn during another active boss or simultaneously." Both kinds go through here, and it's kept with the world (Town.House.did).
	 */
	/** (7.0, the owner: "The Elite Vorn cooldown should be separate from the Dread Shadow cooldown": who's asking, "duel" or "vorn", and each has its own wait, its own count for the night and its own win. Still never the two at once) */
	/** 8.2c: Heal stale future duel timestamps (e.g. after /time set rolled world clock backward) and diagnose exact blocker. */
	private static void healClock(Town.House h, String who, long now) {
		long next = h.did.getOrDefault(who + ".next", 0L);
		long won = h.did.getOrDefault(who + ".won", 0L);
		boolean changed = false;
		if (next > now + 15000L) { h.did.put(who + ".next", 0L); changed = true; }
		if (won > now + 30000L) { h.did.put(who + ".won", 0L); changed = true; }
		if (changed) Town.touch();
	}
	static void clearCooldown(ServerPlayer p, String who) {
		Town.House h = Town.of(p.getUUID());
		h.did.put(who + ".next", 0L);
		h.did.put(who + ".won", 0L);
		h.did.put(who + ".count", 0L);
		Town.touch();
	}
	static void clearOnLoss(ServerPlayer p, String who) {
		if (p == null) return;
		Town.House h = Town.of(p.getUUID());
		h.did.put(who + ".next", 0L);
		h.did.put(who + ".won", 0L);
		h.did.put(who + ".count", Math.max(0L, h.did.getOrDefault(who + ".count", 0L) - 1));
		Town.touch();
	}
	static String whyBlocked(ServerPlayer p, String who) {
		if (!(p.level() instanceof ServerLevel lv)) return "not in level";
		if (Watchers.dread(lv)) return "Dread Night (Watchers only)";
		if (Shadows.on(p)) return "active Dread Shadow";
		if (Elites.on(p)) return "active Elite Vorn";
		if (still(lv, p.blockPosition())) return "within 48 blocks of active duel/boss";
		for (ServerPlayer q : lv.players()) if (q != p && q.distanceTo(p) < 128 && (Shadows.on(q) || Elites.on(q))) return "another player's duel nearby";
		if (Hunters.on(p)) return "Hunters active";
		var nb = lv.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(96), m -> m.isAlive() && (m.entityTags().contains("bm.boss") || m.entityTags().contains("bm.vboss") || m.entityTags().contains("bm.salboss") || m instanceof net.minecraft.world.entity.boss.wither.WitherBoss || m instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon || m instanceof net.minecraft.world.entity.monster.warden.Warden || m instanceof net.minecraft.world.entity.monster.ElderGuardian) && !(m instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame()));
		if (!nb.isEmpty()) return "boss nearby: " + nb.get(0).getName().getString();
		MinecraftServer s = lv.getServer(); Town.House h = Town.of(p.getUUID()); long now = clock(s);
		healClock(h, who, now);
		long next = h.did.getOrDefault(who + ".next", 0L);
		if (now < next) return who + ".next cooldown (" + ((next - now + 19) / 20) + "s left)";
		String w = Nightfall.which(s);
		if (w.equals("blood") || w.equals("invasion")) {
			long night = now / 24000L;
			if (h.did.getOrDefault(who + ".night", -1L) == night && h.did.getOrDefault(who + ".count", 0L) >= 2 + night * 7 % 2) return w + " night cap reached";
			return "";
		}
		long won = h.did.getOrDefault(who + ".won", 0L);
		if (now < won) return who + ".won cooldown (next dusk in " + ((won - now + 19) / 20) + "s)";
		return "";
	}
	static boolean may(ServerPlayer p, String who) { return whyBlocked(p, who).isEmpty(); }
	/** by the world's own clock, that sleeping moves on and nothing sets back */
	private static long clock(MinecraftServer s) { return s.overworld().getDefaultClockTime(); }
	/** (body/UfoWar) an Elite's out now; or there's been one tonight, for anybody */
	public static boolean elite(MinecraftServer s) { for (ServerPlayer p : s.getPlayerList().getPlayers()) if (Elites.on(p)) return true; return false; }
	public static boolean eliteNight(MinecraftServer s) { long night = clock(s) / 24000L; for (ServerPlayer p : s.getPlayerList().getPlayers()) if (Elites.on(p) || Town.of(p.getUUID()).did.getOrDefault("vorn.night", -1L) == night) return true; return false; }
	/** somebody else's fight: the pack's bosses, the great vanilla ones, and anything with a name over it and that much health */
	private static boolean boss(ServerLevel lv, ServerPlayer p) { return !lv.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(96), m -> m.isAlive() && (m.entityTags().contains("bm.boss") || m.entityTags().contains("bm.vboss") || m.entityTags().contains("bm.salboss") || m instanceof net.minecraft.world.entity.boss.wither.WitherBoss || m instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon || m instanceof net.minecraft.world.entity.monster.warden.Warden || m instanceof net.minecraft.world.entity.monster.ElderGuardian) && !(m instanceof net.minecraft.world.entity.TamableAnimal t && t.isTame())).isEmpty(); }
	/** 8.2c: One's come — only records night/count; cooldown is ONLY applied if you ignore it without fighting (ignored) or win (won)! */
	static void came(ServerPlayer p, String who) { MinecraftServer s = p.level().getServer(); Town.House h = Town.of(p.getUUID()); long now = clock(s), night = now / 24000L; h.did.put(who + ".count", h.did.getOrDefault(who + ".night", -1L) == night ? h.did.getOrDefault(who + ".count", 0L) + 1 : 1L); h.did.put(who + ".night", night); Town.touch(); }
	/** 8.3h: Walking away from or ignoring an idle encounter NEVER triggers the duel cooldown (only winning activates cooldown). */
	static void ignored(ServerPlayer p, String who) { }
	/** Fleeing an initiated fight or dying NEVER activates duel cooldown — only winning activates it! */
	static void fled(ServerPlayer p, String who) { if (p == null) return; snap(p, "You ran: the winning streak's over."); clearOnLoss(p, who); }
	/** and been beaten: that's the last, till it's dark again tomorrow. (And five to ten minutes from now, whatever sort of night it is) */
	private static final Map<UUID, Integer> DIED_AT = new HashMap<>();
	static void won(ServerPlayer p, String who) { if (Life.now - DIED_AT.getOrDefault(p.getUUID(), -99999) < 1200) return; /* 8.3h: you died in it - a loss never sets the cooldown */ MinecraftServer s = p.level().getServer(); Town.House h = Town.of(p.getUUID()); long now = clock(s), t = now % 24000L, dusk = now - t + 13000 + (t >= 13000 ? 24000 : 0); h.did.put(who + ".won", dusk); h.did.put(who + ".next", Math.max(h.did.getOrDefault(who + ".next", 0L), now + 6000 + Rooms.rnd(6000))); Town.touch(); }

	/**
	 * 6.9, the owner: "Don't let followers play victory celebration animations when tons of enemies are still nearby. They constantly celebrate when im surrounded lol. only when its safe do they play that animation". Anything that's after you or yours within two dozen blocks, or anything that would be, within a dozen, that you can see. (Looked at twice a second)
	 */
	private static final Map<UUID, int[]> SAFE = new HashMap<>();
	static boolean safe(ServerPlayer p) {
		int[] a = SAFE.get(p.getUUID()); if (a != null && Life.now >= a[0] && Life.now - a[0] < 10) return a[1] == 1; boolean ok = true;
		if (p.level() instanceof ServerLevel lv) for (net.minecraft.world.entity.Mob m : lv.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, p.getBoundingBox().inflate(24, 12, 24), m -> m.isAlive() && net.blackmarket.companion.gear.Kit.hostile(m) && !Foes.spared(m, p))) { LivingEntity t = m.getTarget(); if (t == p || t != null && net.blackmarket.companion.Followers.isPackFollower(t) || m.distanceTo(p) < 12 && m.hasLineOfSight(p)) { ok = false; break; } }
		if (Shadows.at((ServerLevel) p.level(), p.blockPosition(), 32) || Elites.at((ServerLevel) p.level(), p.blockPosition(), 32)) ok = false; SAFE.put(p.getUUID(), new int[] { Life.now, ok ? 1 : 0 }); return ok;
	}
	/** what it brought goes with it, if it wasn't beaten: they aren't left standing about, or saved with the world */
	static void away(List<? extends net.minecraft.world.entity.Mob> crew) { for (var m : crew) if (m.isAlive() && !m.isRemoved() && m.level() instanceof ServerLevel lv) { lv.sendParticles(net.minecraft.core.particles.ParticleTypes.LARGE_SMOKE, m.getX(), m.getY() + m.getBbHeight() * .5, m.getZ(), 14, .3, .5, .3, .02); if (m.getVehicle() instanceof net.minecraft.world.entity.Mob v && v.entityTags().contains("bm.mount")) v.discard(); m.discard(); } }
	/** what's kept till then */
	private static final java.util.Set<String> JOY = java.util.Set.of("cheer", "jacks", "star", "tumble", "hop", "laugh", "wave", "hug", "wag", "playbow");
	static boolean joy(String g) { return JOY.contains(g) || g.startsWith("dance"); }
	/** stood where it is, and nothing's to be done to it: its host's tag, while it waits */
	static final String IDLE = "bm.idlefoe";
	static ServerPlayer nearest(ServerLevel lv, LivingEntity h, double r) { ServerPlayer b = null; for (ServerPlayer q : lv.players()) if (!q.isSpectator() && !q.isCreative() && q.isAlive() && q.distanceTo(h) < r && (b == null || q.distanceTo(h) < b.distanceTo(h))) b = q; return b; }
	/**
	 * 6.9, the owner: "Add a bit of guard so the player doesn't accidentally stumble into a fight and then get punished... (the shadow is taking form...) giving them about 10 seconds to flee before the spawn animation plays... And firing at them from a distance will immediately activate them."
	 * @return 0: nobody's near. Over: so many ticks of somebody being too near. Under: it's time
	 */
	static int stir(ServerLevel lv, LivingEntity h, boolean poked, int was, int k, String says, int col) {
		if (poked) return -1; if (k < 20) return 0; boolean near = false, clear = false; for (ServerPlayer o : lv.players()) if (o.isAlive() && !o.isSpectator() && o.distanceTo(h) < (was > 0 ? 24 : 15)) { near = true; if (inView(o, h, was > 0)) { clear = true; break; } }
		// (it starts for somebody who has it on their screen; once it has, looking away's no matter, but a wall is: it waits behind one, and settles in the end)
		if (!clear) { if (near && was > 1) return was - 1; if (was > 0) for (ServerPlayer o : lv.players()) if (o.distanceTo(h) < 44) o.sendOverlayMessage(Component.literal("It settles again.").withColor(0xB8B0C8)); return 0; }
		int n = was + 1; if (n >= 200) return -1; if (n % 10 == 1) for (ServerPlayer o : lv.players()) if (o.distanceTo(h) < 26) o.sendOverlayMessage(Component.literal(says + " " + (int) Math.ceil((200 - n) / 20.0) + "s").withColor(col).append(Component.literal("  Back away to leave it be.").withColor(0xC8C8C8))); return n;
	}
	/** the owner: "a player *must* be able to see a dread shadow/elite vorn in order for the countdown to begin. No activation when blocks are between them and eyesight is blocked. Glass included. I'm not saying the crosshair has to be on them. They just have to be on-screen": nothing solid from their eyes to its head, its middle or its shoulders (glass is solid; grass isn't), and, unless it's only a wall that matters, somewhere on the screen */
	static boolean inView(ServerPlayer p, LivingEntity h, boolean anywhere) {
		net.minecraft.world.phys.Vec3 e = p.getEyePosition(), look = p.getViewVector(1), side = new net.minecraft.world.phys.Vec3(h.getZ() - e.z, 0, e.x - h.getX()).normalize().scale(h.getBbWidth() * .45);
		for (int i = 0; i < 4; i++) {
			net.minecraft.world.phys.Vec3 t = h.position().add(0, h.getBbHeight() * (i == 0 ? .92 : .55), 0); if (i == 2) t = t.add(side); if (i == 3) t = t.subtract(side);
			if (!anywhere && t.subtract(e).normalize().dot(look) < .62) continue;
			if (p.level().clip(new net.minecraft.world.level.ClipContext(e, t, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, p)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) return true;
		}
		return false;
	}
	/** the server's behind, and is running its ticks one on top of another (never when it's been told to go faster) */
	static boolean rushed(ServerLevel lv, long last) { return last != 0 && lv.tickRateManager().tickrate() <= 20.5f && System.nanoTime() - last < 28_000_000L; }

	// ================================================================ how hard
	/** the owner: "should pose a challenge even for a decked out player with three active, tier 3 followers": everybody who's with you counts, by how far they've been honored */
	static double health(ServerPlayer p, double base, double each) { int n = 0; for (Life.S st : Life.crew(p)) if (st.f.isAlive() && st.f.distanceTo(p) < 40) n += 1 + Shadows.tier(p, st.r.key); return base + each * Math.min(12, n); }
	/** how much it can be hurt in a second. More than that, all at once, and most of it's wasted: the time for that's when it's open. By what it had, not by who did what: some of what's done to it never asks (Shadows.one) */
	static final class Hide {
		private final float[] was = new float[20]; private int at = -1; private float last = -1;
		/** (a parry's its own reward) */
		void skip(LivingEntity h) { last = h.getHealth(); }
		void each(LivingEntity h, boolean open) { float now = h.getHealth(); if (last < 0) last = now; at = (at + 1) % 20; was[at] = Math.max(0, last - now); float sum = 0; for (float f : was) sum += f; float cap = h.getMaxHealth() * (open ? .034f : .013f); if (sum > cap && was[at] > 0) { float over = Math.min(was[at], sum - cap), back = over * (open ? .76f : .84f); h.setHealth(Math.min(h.getMaxHealth(), now + back)); was[at] -= back; } last = h.getHealth(); }
	}
	/** 6.9 / 8.2c: ONLY Tier 3 followers are brave enough to stand against a Dread Shadow (or Elite Vorn); any non-Tier-3 follower goes home as soon as the countdown activates! */
	private static final Map<UUID, Integer> COWED = new HashMap<>();
	static void cow(ServerPlayer p, net.minecraft.world.entity.Mob host, Life.S but, String line) {
		if (Life.now % 10 != 0) return;
		boolean dreadDuel = "fl.dread".equals(line);
		int n = 0;
		for (Life.S st : List.copyOf(Life.crew(p))) {
			if ((!dreadDuel && (st == but || but != null && st.f == but.f)) || !st.f.isAlive() || st.f.distanceTo(host) > 40 || Shadows.pawn(st.f) || Axiom.ridden(st.f) || Shadows.tier(p, st.r.key) >= 3 || Elites.kin(st.f) && line.equals("fl.vorn")) continue;
			boolean stays = !dreadDuel && Shadows.BRAVE.contains(st.r.key);
			if (Life.now - COWED.getOrDefault(st.f.getUUID(), -9000) < (stays ? 6000 : 200)) continue;
			COWED.put(st.f.getUUID(), Life.now);
			if (!(net.blackmarket.companion.body.Crew.info(st.f) instanceof net.blackmarket.companion.body.Crew.Info i)) continue;
			int w = 6 + n++ * (stays ? 60 : 12); Life.S s = st;
			if (stays) { Duo.later(w + 30, () -> { if (s.f.isAlive() && Dangers.has(s.r.key, line)) Words.say(p, s.f, Dangers.word(s.r.key, line), Chatter.Kind.URGENT, "serious", "point"); }); continue; }
			Duo.later(w, () -> { if (!s.f.isAlive()) return; if (s.f.isPassenger()) s.f.stopRiding(); if (!s.act.isEmpty()) Life.end(s); s.f.setTarget(null); Life.face(s.f, s.r, "panic", 80); Life.gesture(s.f, "flinch", 24, host.getId()); if (Dangers.has(s.r.key, line)) Words.say(p, s.f, Dangers.word(s.r.key, line), Chatter.Kind.URGENT, "panic", ""); });
			for (int k = 0; k < 22; k++) Duo.later(w + 22 + k, () -> { if (!s.f.isAlive()) return; Vec3 v = s.f.position().subtract(host.position()).multiply(1, 0, 1); v = v.length() < .1 ? new Vec3(1, 0, 0) : v.normalize(); s.f.setTarget(null); Life.go(s, s.f.position().add(v.scale(7)), 1, 1.5); });
			Duo.later(w + 52, () -> { if (!s.f.isAlive() || p.isRemoved()) return; p.sendSystemMessage(Component.literal(s.r.name + " was too frightened to stay, and ran home. ").withColor(0xFF9A5A).append(Component.literal("Only Tier III followers are brave enough to fight a Dread Shadow.").withColor(0xC8C8C8))); var src = p.level().getServer().createCommandSourceStack().withSuppressedOutput(); String as = "execute as " + p.getStringUUID() + " at @s run "; p.level().getServer().getCommands().performPrefixedCommand(src, as + "scoreboard players operation #me bm.pid = @s bm.pid"); p.level().getServer().getCommands().performPrefixedCommand(src, as + "function bm:" + i.home()); });
		}
		// Non-Life.STATES followers (ChaosGem & OwnShadow) also go home on Dread Shadow countdown if below Tier III!
		if (dreadDuel) {
			if (ChaosGem.findActivePet(p) instanceof net.minecraft.world.entity.animal.wolf.Wolf cw && cw.distanceTo(host) <= 40 && Shadows.tier(p, "chaos") < 3 && Life.now - COWED.getOrDefault(cw.getUUID(), -9000) >= 200) {
				COWED.put(cw.getUUID(), Life.now);
				Duo.later(30, () -> { if (!p.isRemoved() && ChaosGem.isOut(p)) { ChaosGem.dismissAllFor(p); p.sendSystemMessage(Component.literal("The Gem of Chaos recoiled from the Dread Shadow and returned home. ").withColor(0xFF9A5A).append(Component.literal("Only Tier III followers are brave enough to fight a Dread Shadow.").withColor(0xC8C8C8))); } });
			}
			if (OwnShadow.body(p) instanceof net.minecraft.world.entity.TamableAnimal sw && sw.distanceTo(host) <= 40 && Shadows.tier(p, "shadow") < 3 && Life.now - COWED.getOrDefault(sw.getUUID(), -9000) >= 200) {
				COWED.put(sw.getUUID(), Life.now);
				Duo.later(30, () -> { if (!p.isRemoved() && OwnShadow.out(p)) { OwnShadow.dismiss(p); p.sendSystemMessage(Component.literal("The Shadow shrank away and returned home. ").withColor(0xFF9A5A).append(Component.literal("Only Tier III followers are brave enough to fight a Dread Shadow.").withColor(0xC8C8C8))); } });
			}
			if (OwnElite.body(p) instanceof net.minecraft.world.entity.TamableAnimal vw && vw.distanceTo(host) <= 40 && Shadows.tier(p, "vornsuit") < 3 && Life.now - COWED.getOrDefault(vw.getUUID(), -9000) >= 200) {
				COWED.put(vw.getUUID(), Life.now);
				Duo.later(30, () -> { if (!p.isRemoved() && OwnElite.out(p)) { OwnElite.dismiss(p); p.sendSystemMessage(Component.literal("The Vorn Suit pulled back and returned home. ").withColor(0xFF9A5A).append(Component.literal("Only Tier III followers are brave enough to fight a Dread Shadow.").withColor(0xC8C8C8))); } });
			}
		}
	}
	/** a blow of theirs: to one of yours, even harder than to you (and dramatically boosted while holy-provoked); to you, partly armor-piercing (bm:sunder) */
	static void hit(ServerLevel lv, net.minecraft.world.entity.Mob by, LivingEntity t, double n) {
		hit(lv, by, t, n, false);
	}
	// ---------------- 8.3c: Apex Countermeasures (prevents 2-3 Legendaries/Mythicals or Wraithfire Axiom from cheesing Dread Shadows / Elite Vorn!)
	private static final class BurstTrack { int winStart; float sum; int aegisUntil; int counterCd; }
	private static final Map<UUID, BurstTrack> BURST = new HashMap<>();

	/** Counts active Tier IV (Legendary) & Tier V (Mythical) followers fighting beside the player. */
	static int elevatedCount(ServerPlayer p) {
		if (p == null) return 0;
		int n = 0;
		for (var f : net.blackmarket.companion.body.Crew.mine(p, 48)) {
			if (!f.isAlive() || f.isOrderedToSit()) continue;
			var info = net.blackmarket.companion.body.Crew.info(f);
			if (info != null && net.blackmarket.companion.Rarity.isElevated(info.key())) n++;
		}
		return n;
	}

	/** 8.3i: Counts alive non-creative players (up to 4 for boss scaling) and active non-sitting followers within 48 blocks of a Dread Shadow or Elite Vorn. */
	record CombatParty(int players, int followers, List<ServerPlayer> combatants) {}
	static CombatParty partyScale(ServerLevel lv, Vec3 center) {
		List<ServerPlayer> list = new java.util.ArrayList<>();
		for (ServerPlayer q : lv.players()) {
			if (q.isAlive() && !q.isSpectator() && !q.isCreative() && q.position().distanceToSqr(center) <= 48.0 * 48.0) list.add(q);
		}
		int fols = 0;
		for (var e : lv.getEntitiesOfClass(net.minecraft.world.entity.TamableAnimal.class, new net.minecraft.world.phys.AABB(center, center).inflate(48, 24, 48),
				f -> f.isAlive() && !f.isOrderedToSit() && net.blackmarket.companion.Followers.isPackFollower(f) && !f.entityTags().contains(Rooms.PET))) {
			fols++;
		}
		return new CombatParty(Math.min(4, Math.max(1, list.size())), fols, list);
	}
	/** 8.3i: True if Axiom (Mega/Wraithfire/Legendary) or Apophiss (Mythical) is actively engaged near this boss. */
	static boolean hasTitanThreat(ServerLevel lv, LivingEntity boss) {
		for (var f : lv.getEntitiesOfClass(net.minecraft.world.entity.TamableAnimal.class, boss.getBoundingBox().inflate(24),
				e -> e.isAlive() && !e.isOrderedToSit() && net.blackmarket.companion.Followers.isPackFollower(e))) {
			String k = Crewed.key(f);
			if ("apo".equals(k) || ("axiom".equals(k) && (Grip.mega(f) || Grip.fire(f)))) return true;
		}
		return false;
	}

	/**
	 * Filters follower damage dealt to Dread Shadows & Elite Vorn:
	 *  - Scales down burst stacking when 1/2/3 Legendaries or Mythicals are out at once (0.90x / 0.72x / 0.56x).
	 *  - Applies additional Anti-Titan dampener when Mega/Wraithfire Axiom or Apophiss is bursting them.
	 *  - Triggers a 1.2s Adaptive Void/EMP Aegis + counter shockwave if followers dump too much damage within 1.5s!
	 */
	static float filterFollowerBossDmg(ServerLevel lv, ServerPlayer owner, LivingEntity foe, float dmg) {
		if (foe == null || !foe.isAlive() || dmg <= 0f) return dmg;
		boolean isShadow = foe.entityTags().contains(Shadows.HOST);
		boolean isElite  = foe.entityTags().contains(Elites.HOST);
		if (!isShadow && !isElite) return dmg;
		int elev = elevatedCount(owner);
		boolean titan = hasTitanThreat(lv, foe);
		float mult = elev >= 3 ? 0.56f : elev == 2 ? 0.72f : elev == 1 ? 0.90f : 1.0f;
		if (titan) mult *= 0.82f;
		float out = dmg * mult;
		if (BURST.size() > 64) BURST.clear();
		BurstTrack bt = BURST.computeIfAbsent(foe.getUUID(), k -> new BurstTrack());
		if (Life.now < bt.aegisUntil) {
			// Adaptive Aegis active: cuts rapid burst stacking by 70%
			lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(isShadow ? 0xD01838 : 0x5CFF70, 1.3f),
				foe.getX(), foe.getY() + foe.getBbHeight() * 0.55, foe.getZ(), 4, 0.45, 0.45, 0.45, 0);
			return out * 0.30f;
		}
		if (Life.now - bt.winStart > 30) { bt.winStart = Life.now; bt.sum = 0f; }
		bt.sum += out;
		float threshold = titan ? 22.0f : elev >= 3 ? 26.0f : elev == 2 ? 32.0f : 42.0f;
		if (bt.sum >= threshold && Life.now >= bt.counterCd) {
			bt.aegisUntil = Life.now + (titan ? 28 : 24);
			bt.counterCd  = Life.now + (titan ? 95 : 110);
			bt.sum = 0f;
			// Sweeping Apex Counter-Pulse against nearby stacked followers!
			Vec3 c = foe.position().add(0, foe.getBbHeight() * 0.5, 0);
			int col = isShadow ? 0xE01840 : 0x5CFF70;
			for (int i = 0; i < 20; i++) {
				double a = i * Math.PI * 2.0 / 20.0;
				lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(col, 1.65f), c.x + Math.cos(a) * 4.5, c.y, c.z + Math.sin(a) * 4.5, 1, 0.05, 0.1, 0.05, 0);
			}
			lv.playSound(null, foe.blockPosition(), isShadow ? net.minecraft.sounds.SoundEvents.WITHER_HURT : net.minecraft.sounds.SoundEvents.BEACON_DEACTIVATE, net.minecraft.sounds.SoundSource.HOSTILE, 0.9f, 0.72f);
			if (owner != null) {
				for (var ally : net.blackmarket.companion.body.Crew.mine(owner, 48)) {
					if (!ally.isAlive() || ally.level() != lv || ally.distanceTo(foe) > 9.5) continue;
					ally.setInvulnerableTime(0);
					float cdmg = (float) Math.min(38.0, 10.0 + ally.getMaxHealth() * (titan ? 0.12 : elev >= 3 ? 0.11 : 0.08));
					ally.hurtServer(lv, lv.damageSources().indirectMagic(foe, foe), cdmg);
					Vec3 push = ally.position().subtract(foe.position()).multiply(1, 0, 1);
					if (push.lengthSqr() > 0.01) {
						push = push.normalize().scale(0.85);
						ally.setDeltaMovement(push.x, 0.35, push.z);
						ally.syncVelocity = true;
					}
				}
			}
		}
		return out;
	}

	static void hit(ServerLevel lv, net.minecraft.world.entity.Mob by, LivingEntity t, double n, boolean holyWrath) {
		t.setInvulnerableTime(0);
		if (t instanceof net.minecraft.world.entity.TamableAnimal && net.blackmarket.companion.Followers.isPackFollower(t)) {
			ServerPlayer owner = ((net.minecraft.world.entity.TamableAnimal) t).getOwner() instanceof ServerPlayer o ? o : null;
			boolean green = !t.entityTags().contains(WorldEnd.HOST_TAG) && !t.entityTags().contains(CeruleanMaw.HOST_TAG) && !t.entityTags().contains(StarMage.HOST_TAG) && !t.entityTags().contains(Pipshark.HOST_TAG) && !t.entityTags().contains(Chubby.HOST_TAG) && !t.entityTags().contains(GentleCreeper.HOST_TAG) && !MythicPack.isHost(t) && owner != null && Life.STATES.get(t) instanceof Life.S st && Shadows.tier(owner, st.r.key) < 3;
			int elev = owner != null ? elevatedCount(owner) : 0;
			double apexBoost = elev >= 3 ? 1.30 : elev == 2 ? 1.16 : 1.0;
			double folMult = (holyWrath ? 2.15 : 1.55) * apexBoost;
			double pct = (holyWrath ? Math.min(44.0, t.getMaxHealth() * .095) : Math.min(28.0, t.getMaxHealth() * .06)) * apexBoost;
			t.hurtServer(lv, lv.damageSources().indirectMagic(by, by), (float) ((n * folMult + pct) * (green ? 6 : 1)));
			return;
		}
		if (holyWrath) n *= 1.38;
		// (7.0, the owner, of a Splicer: "in the resulting 1v1, it could barely leave a scratch on me": half of a blow gets past the armor; and with nobody left at your side, it's got its whole mind on you)
		if (t instanceof ServerPlayer alone && Life.crew(alone).stream().noneMatch(st -> st.f.isAlive() && st.f.level() == lv && st.f.distanceTo(alone) < 40)) n *= 1.35;
		// (7.0, the owner: "The projectile attacks from the elite/dread shadows isn't armor bypassing as it should be": anything that reaches you from further off than an arm goes past the armor, all of it)
		if (by.distanceTo(t) - (by.getBbWidth() + t.getBbWidth()) * .5 > 4.2) { t.hurtServer(lv, lv.damageSources().source(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "sunder")), by, by), (float) (n * .62)); return; }
		t.hurtServer(lv, by.damageSources().mobAttack(by), (float) (n * .7)); if (!t.isAlive()) return; t.setInvulnerableTime(0); t.hurtServer(lv, lv.damageSources().source(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "sunder")), by, by), (float) (n * .5));
	}

	// ---------------- who's swung, and when
	private static final Map<UUID, float[]> ARM = new HashMap<>();
	private static final class Said { int at, told; }
	private static final Map<UUID, Said> NUL = new HashMap<>();
	/** 8.2s: battle host UUIDs a player died in (immediately lifts sit lock even if they respawn nearby before boss despawns) */
	private static final Map<UUID, java.util.Set<UUID>> DIED_IN = new HashMap<>();
	private static final Map<UUID, Integer> SIT_WARN = new HashMap<>();
	static void stopping() { DRY.clear(); COWED.clear(); ARM.clear(); NUL.clear(); DIED_IN.clear(); SIT_WARN.clear(); BURST.clear(); DreadAtmosphere.stopping(); }

	static void markDied(ServerPlayer p) {
		java.util.Set<UUID> active = new java.util.HashSet<>();
		Shadows.collectActive(p, active);
		Elites.collectActive(p, active);
		if (!active.isEmpty()) DIED_IN.computeIfAbsent(p.getUUID(), k -> new java.util.HashSet<>()).addAll(active);
	}
	static void battleOver(UUID hostId) {
		if (hostId == null || DIED_IN.isEmpty()) return;
		DIED_IN.values().removeIf(set -> { set.remove(hostId); return set.isEmpty(); });
	}
	static boolean diedIn(ServerPlayer p, UUID hostId) {
		var set = DIED_IN.get(p.getUUID());
		return set != null && set.contains(hostId);
	}
	/** 8.2s: True from the moment a Dread Shadow or Elite Vorn battle begins until the player dies, flees, or wins. */
	public static boolean sitLocked(ServerPlayer p) {
		return p != null && !p.isSpectator() && p.isAlive() && !p.isRemoved() && (Shadows.fighting(p) || Elites.fighting(p));
	}
	public static void warnNoSit(ServerPlayer p) {
		if (p == null || p.isRemoved()) return;
		if (Life.now - SIT_WARN.getOrDefault(p.getUUID(), -1000) < 20) return;
		SIT_WARN.put(p.getUUID(), Life.now);
		p.sendOverlayMessage(Component.literal("You can't sit followers down during an active battle!").withColor(0xFF7A6A));
	}
	private static boolean isFollower(net.minecraft.world.entity.TamableAnimal f) {
		if (f.entityTags().contains(Rooms.PET) || f.entityTags().contains("bm.ffpet")) return false;
		return net.blackmarket.companion.Followers.isPackFollower(f)
			|| f.entityTags().contains("bm.donado")
			|| f.entityTags().contains("bm.wilfrey")
			|| f.entityTags().contains("bm.zqown")
			|| f.entityTags().contains("bm.velown");
	}
	/** 8.2s: Blocks ordering a follower to sit while its owner is in an active Dread Shadow or Elite Vorn battle. */
	public static boolean blockSit(net.minecraft.world.entity.TamableAnimal f) {
		if (f == null || f.level().isClientSide() || f.isPassenger() || !isFollower(f)) return false;
		if (!(f.getOwner() instanceof ServerPlayer owner) || !sitLocked(owner)) return false;
		warnNoSit(owner);
		return true;
	}
	/** (Life, every tick, before the fights) */
	static void tick(MinecraftServer s) {
		Nulls.tick(s); Riders.tick(); DreadAtmosphere.tick(s); DreadChains.tick(s); ArachnoLantern.tick(s);
		for (ServerPlayer p : s.getPlayerList().getPlayers()) { float[] a = ARM.computeIfAbsent(p.getUUID(), k -> new float[] { 0, -1000, 0 }); float w = p.isSwinging() ? p.getSwingAnimation(1f) : 0; boolean sw = p.isSwinging(), bl = p.isBlocking(); if (sw && (a[0] <= 0 || w < a[0] - .01f) || bl && a[2] == 0) a[1] = Life.now; a[0] = sw ? Math.max(.001f, w) : 0; a[2] = bl ? 1 : 0; dry(p); }
		NUL.entrySet().removeIf(e -> Life.now - e.getValue().at > 30);
	}
	/** it's struck at whatever's coming, this moment or the last couple, and it was looking that way */
	static boolean parries(ServerPlayer p, Vec3 at) { float[] a = ARM.get(p.getUUID()); if (a == null || Life.now - a[1] > 3) return false; Vec3 v = at.subtract(p.getEyePosition()); return v.lengthSqr() < 1 || p.getLookAngle().dot(v.normalize()) > .25; }

	// ---------------- what they take off you
	static void nullify(ServerPlayer p, String by, int col) {
		if (p.isCreative() || p.isSpectator() || !p.isAlive()) return; var sb = p.level().getServer().getScoreboard(); var o = sb.getObjective("bm.nul"); if (o == null) return;
		var sc = sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly(p.getScoreboardName()), o); if (sc.get() <= 0) Shadows.runAs(p, "function bm:p280/start"); if (sc.get() < 39 || sc.get() % 20 == 0) sc.set(39);
		Said q = NUL.computeIfAbsent(p.getUUID(), k -> new Said()); if (Life.now - q.told >= 60) { q.told = Life.now; p.sendOverlayMessage(Component.literal("Nullified: no blessing takes while " + by + " is enraged").withColor(col)); } q.at = Life.now;
	}

	// ---------------- what it sounds like
	/** which: "" to stop. To whoever it's after, and whoever's near */
	static void music(ServerLevel lv, Vec3 at, ServerPlayer p, String which) {
		CompoundTag t = new CompoundTag(); t.putString("screen", "battle"); t.putBoolean("on", !which.isEmpty()); t.putString("k", which); for (ServerPlayer q : lv.players()) if ((q == p || q.position().distanceTo(at) < 44) && ServerPlayNetworking.canSend(q, BmPayload.ToClient.TYPE)) ServerPlayNetworking.send(q, new BmPayload.ToClient(t));
	}
	/**
	 * 7.0, the owner: "grant massive bond EXP when slaying Elite Vorn & Dread Shadows. Enough to level up a follower immediately. This adds a fun way to get that lvl 100 goal. The XP granted will have to by dynamic": as much as the level that each of them's on is wide, so it's one whole level, whichever it is, and what they'd got toward the next is kept.
	 * "Only the followers u went into a dread shadow/elite vorn fight with at the beginning get the XP. No swapping mid-fight to get easy levels for multiple followers": who's there is taken down once, as it begins (and that's whoever fell in it, too). Anybody who came in later gets the usual, and no more.
	 */
	private static final Map<UUID, java.util.Set<String>> WITH = new HashMap<>();
	static void with(ServerPlayer p) { java.util.Set<String> s = new java.util.LinkedHashSet<>(); WITH.put(p.getUUID(), s); for (Life.S st : Life.crew(p)) if (st.f.isAlive() && st.f.distanceTo(p) < 64 && Shadows.tier(p, st.r.key) >= 3) s.add(st.r.key); if (ChaosGem.isOut(p)) s.add("chaos"); if (OwnShadow.out(p)) s.add("shadow"); if (OwnElite.out(p)) s.add("vornsuit"); if (WorldEnd.isOut(p)) s.add(WorldEnd.KEY); if (CeruleanMaw.isOut(p)) s.add(CeruleanMaw.KEY); if (StarMage.isOut(p)) s.add(StarMage.KEY); if (Pipshark.isOut(p)) s.add(Pipshark.KEY); if (Chubby.isOut(p)) s.add(Chubby.KEY); if (GentleCreeper.isOut(p)) s.add(GentleCreeper.KEY); for (var sp : MythicPack.ALL) if (MythicPack.isOut(p, sp.key())) s.add(sp.key());
		Town.House h = Town.of(p.getUUID()); if (h.chain > 0 && !h.chained.containsAll(s)) snap(p, "Somebody new's with you: the winning streak starts over."); }
	/** 8.0, the owner: "shadow dread/elite vorn victories in succession can chain (assuming u use the same followers). 1 win = 1 level, 2 wins = 2 levels, up to 5 wins in a row = 5 levels for the followers u kept using. Dying breaks the chain. So does fleeing a fight u started. using any 1 different follower ... also breaks the chain. The chain is shared between vorn elite and shadows" */
	static void snap(ServerPlayer p, String why) { Town.House h = Town.of(p.getUUID()); if (h.chain == 0) return; h.chain = 0; h.chained.clear(); Town.touch(); p.sendSystemMessage(Component.literal(why).withColor(0xC08080)); }
	static void honors(ServerPlayer p) {
		java.util.Set<String> s = WITH.remove(p.getUUID()); if (s == null || s.isEmpty() || p.isRemoved()) return; net.minecraft.network.chat.MutableComponent out = Component.literal("Bond level up! ").withColor(0xFFE066); int n = 0; Town.House h = Town.of(p.getUUID()); int win = h.chain = Math.min(5, h.chain + 1); h.chained = new java.util.HashSet<>(s); Town.touch();
		for (String k : s) {
			Bonds.Memo m = Bonds.of(p.getUUID(), k); int l = Roster.bondLevel(m.pts); if (l + 1 >= Roster.bondAt.length) continue; int to = Math.min(Roster.bondAt.length - 1, l + win), more = Math.max(1, Roster.bondAt[to] - Roster.bondAt[l]); if (Roster.bondLevel(m.pts + more) < to) more = Roster.bondAt[to] - m.pts; Life.S st = null; for (Life.S q : Life.crew(p)) if (q.r.key.equals(k)) st = q;
			if (st != null) Memory.gain(st, more); else Bonds.gain(p.getUUID(), k, more);
			var mp = MythicPack.byKey(k);
			String who = k.equals("chaos") ? "The Gem of Chaos" : k.equals("shadow") ? "The Shadow" : k.equals("vornsuit") ? "The Vorn Suit" : k.equals(WorldEnd.KEY) ? "World's End" : k.equals(CeruleanMaw.KEY) ? "The Cerulean Maw" : k.equals(StarMage.KEY) ? "Lyra" : k.equals(Pipshark.KEY) ? "Chomping Pipshark" : k.equals(Chubby.KEY) ? "Chubby" : k.equals(GentleCreeper.KEY) ? "Sir Sizzle" : mp != null ? mp.name() : Roster.get(k) == null ? k : Roster.get(k).name;
			int col = k.equals("chaos") ? 0xC084FC : k.equals("shadow") ? 0xE04060 : k.equals("vornsuit") ? 0x5CFF70 : k.equals(WorldEnd.KEY) ? 0xE8D48A : k.equals(CeruleanMaw.KEY) ? CeruleanMaw.COLOR : k.equals(StarMage.KEY) ? StarMage.COLOR : k.equals(Pipshark.KEY) ? Pipshark.COLOR : k.equals(Chubby.KEY) ? Chubby.COLOR : k.equals(GentleCreeper.KEY) ? GentleCreeper.COLOR : mp != null ? mp.color() : Roster.get(k) == null ? 0xFFFFFF : Roster.get(k).col;
			out.append(Component.literal((n++ == 0 ? "" : ", ") + who + " ").withColor(col)).append(Component.literal("" + Roster.bondLevel(m.pts)).withColor(0xFFFFFF));
		}
		for (Life.S q : Life.crew(p)) if (!s.contains(q.r.key) && q.f.isAlive() && q.f.distanceTo(p) < 48) Memory.gain(q, 6);
		if (n > 0) { p.sendSystemMessage(out); p.sendSystemMessage(Component.literal(win >= 5 ? "Winning streak: 5. That's the most there is: 5 levels each win, for as long as you keep it." : "Winning streak: " + win + ". Win the next one with the same followers for " + (win + 1) + " levels each. Dying, running, or bringing somebody new ends it.").withColor(0xFFB04A)); Life.at(p, "playsound minecraft:entity.player.levelup player @s ~ ~ ~ 0.8 0.9"); }
	}
	/** 7.0, the owner: "need a victory tune for if u defeat one.. And a negative music tune if u flee after starting a battle, indicating there's no spawn cooldown": once, to whoever was in it; the victory one waits until what plays as it falls has nearly gone */
	static void jingle(ServerPlayer p, String which) {
		boolean ran = which.endsWith(".fled"); Duo.later(ran ? 26 : 120, () -> { if (p.isRemoved()) return; for (ServerPlayer q : p.level().players()) if (q == p || !ran && q.distanceTo(p) < 48) { CompoundTag t = new CompoundTag(); t.putString("screen", "battle"); t.putBoolean("on", true); t.putString("k", which); if (ServerPlayNetworking.canSend(q, BmPayload.ToClient.TYPE)) ServerPlayNetworking.send(q, new BmPayload.ToClient(t)); }
			if (ran) p.sendSystemMessage(Component.literal("You ran. It hasn't gone far: it can come back at any time.").withColor(0xB0687A).withStyle(z -> z.withItalic(true))); });
	}
	static void title(ServerLevel lv, Vec3 at, String big, String small, int col) { for (ServerPlayer q : lv.players()) if (q.position().distanceTo(at) < 44) { q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(6, 44, 16)); q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(big).withColor(col))); q.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal(small).withColor(0xD8C8D0))); } }

	// ---------------- things that burn, and things that ooze
	/** a fire (or anything else that comes up, stands, and goes down again): it's as big as k, for so long */
	static Display.ItemDisplay rise(ServerLevel lv, Vec3 at, String model, float k, int life) {
		Display.ItemDisplay d = Shadows.show(lv, at.add(0, k * .5 - .02, 0), model, .01f, Rooms.rnd(360)); ((net.blackmarket.companion.mixin.DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
		for (int i = 1; i <= 4; i++) { float q = k * i / 4f * (i == 3 ? 1.15f : 1); Duo.later(i * 2 - 1, () -> Shadows.size(d, q)); } for (int i = 1; i <= 4; i++) { float q = k * (1 - i / 4f) + .01f; Duo.later(life + i * 2, () -> Shadows.size(d, q)); } Duo.later(life + 10, d::discard); return d;
	}

	// ================================================================ something thrown, that can be thrown back
	/** each tick from a to whoever it's for, and (hit back) home again, a little quicker every time. rally: how many times whoever threw it can send it on again */
	static final class Volley {
		Display d; Vec3 at; ServerLevel lv; LivingEntity from, to; double speed = .40, size = 1.6; int age, back, rally, last = -100; boolean home, over; float k = 2.6f; int col = 0xFF1028; java.util.function.Consumer<Vec3> burst; java.util.function.Consumer<ServerPlayer> struck; Runnable swat; ServerPlayer by; String lit = "Hit it back!";
		/** false: it's over */
		boolean step() {
			if (over || d.isRemoved() || !from.isAlive() || ++age > 260) { d.discard(); return false; } LivingEntity t = home ? from : to; if (!t.isAlive() || t.level() != lv) { over = true; burst.accept(at); d.discard(); return false; }
			Vec3 aim = t.position().add(0, home ? Math.max(1, t.getBbHeight() * .7) : t.getBbHeight() * .5, 0), v = aim.subtract(at); double n = v.length(); Vec3 was = at; at = n < speed ? aim : at.add(v.scale(speed / n)); d.setPos(at.x, at.y, at.z); if (age % 2 == 0) Shadows.turn(d, k, new org.joml.Quaternionf().rotateY(age * .16f).rotateZ(age * .23f));
			for (int i = 0; i < 4; i++) lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(i % 2 == 0 ? col : 0x14060E, 1.8f), was.x, was.y, was.z, 1, k * .16, k * .16, k * .16, 0);
			if (!home) {
				for (ServerPlayer p : lv.players()) { if (p.isSpectator() || !p.isAlive()) continue; double q = p.getEyePosition().distanceTo(at); if (q < 7.5 && Life.now - last > 40) { last = Life.now; p.sendOverlayMessage(Component.literal(lit).withColor(0xFFF0C0)); Shadows.run(lv, p.position(), "playsound minecraft:block.note_block.bell player @a[distance=..6] ~ ~ ~ 0.8 1.8"); }
					if (q < 4.6 && parries(p, at)) { home = true; back++; if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("PARRY {}", back); by = p; speed = Math.min(1.5, speed * 1.5 + .12); age = Math.min(age, 100); Shadows.snd(lv, at, "parry", 2, .9 + back * .08); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, at.x, at.y, at.z, 26, .3, .3, .3, .22); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, at.x, at.y, at.z, 20, .4, .4, .4, .5); p.sendOverlayMessage(Component.literal(back > 1 ? "Parried! x" + back : "Parried!").withColor(0xFFE08A)); return true; } }
				boolean wall = !lv.getBlockState(BlockPos.containing(at)).getCollisionShape(lv, BlockPos.containing(at)).isEmpty() && age > 6; if (n < size || wall) { over = true; d.discard(); burst.accept(wall ? was : at); return false; }
			} else if (n < size + .4) {
				if (rally > 0) { rally--; home = false; if (by != null && by.isAlive() && by.level() == lv) to = by; speed = Math.min(1.5, speed * 1.12); swat.run(); return true; }
				over = true; d.discard(); if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("STRUCK"); struck.accept(by); return false;
			}
			return true;
		}
	}
}
