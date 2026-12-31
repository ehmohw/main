package net.blackmarket.companion.life;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 6.5: CLICK AND DRAG. The owner: "Let's give a new function to the cursor! He can 'click' and hold/drag a mob for you, helping you transport them wherever they're needed. This is for any mob (within reason)."
 *   With the Cursor out: sneak + right-click a mob with an empty hand, and it's picked up: it hangs in front of you and goes where you look, the Cursor on its corner. Sneak + punch (at anything, or nothing): put down, gently. It can't hurt anybody meanwhile, and nothing's hurt by the drop.
 *   Within reason: nobody's boss, nobody's follower or pet but your own, nothing wider than three blocks; and it's let go if you get eight blocks from it, or go somewhere else.
 */
public final class Dragging {
	private Dragging() {}
	private static final class Drag { ServerPlayer p; Mob m; TamableAnimal c; boolean grav, named; double far; int at = Life.now; }
	private static final Map<UUID, Drag> ALL = new HashMap<>(); private static final java.util.Set<UUID> TOLD = new java.util.HashSet<>();
	static void stopping() { for (Drag d : List.copyOf(ALL.values())) drop(d, false); ALL.clear(); TOLD.clear(); }
	private static TamableAnimal cursor(ServerPlayer p) { for (TamableAnimal f : p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(32), f -> f.isAlive() && f.getOwner() == p && f.entityTags().contains("bm.uxpet"))) return f; return null; }

	// ---- 7.7c, the owner: "The cursor attacks mobs im moving. Can we disable that and also disable AI on the mobs im moving, until they're released?": it's got no mind of its own till it's put down, everybody leaves it be, and nothing they'd already thrown at it lands
	private static final String HELD = "bm.dragged", MINDLESS = "bm.dragai", OURS = "bm.dragnm";
	private static boolean held(Entity e) { for (Drag d : ALL.values()) if (d.m == e) return true; return false; }
	private static void hold(Mob m) {
		m.addTag(HELD); if (!m.isNoAi()) { m.addTag(MINDLESS); m.setNoAi(true); } if (m.addTag("bm.named")) m.addTag(OURS); m.addTag(Duel.IDLE); m.getNavigation().stop();
		for (Mob o : m.level().getEntitiesOfClass(Mob.class, m.getBoundingBox().inflate(32), o -> o.getTarget() == m)) o.setTarget(null);
	}
	private static void free(Mob m) { if (!m.entityTags().contains(HELD)) return; if (m.removeTag(MINDLESS)) m.setNoAi(false); if (m.removeTag(OURS)) m.removeTag("bm.named"); m.removeTag(Duel.IDLE); m.removeTag(HELD); }

	static void init() {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> ALL.isEmpty() || !held(e) || src.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY));
		// (its chunk went, or the server did, with it in the air: it has its wits back when it's next seen)
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> { if (e instanceof Mob m && m.entityTags().contains(HELD) && !held(m)) { free(m); m.setNoGravity(false); } });
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !p.isShiftKeyDown() || p.isSpectator() || !p.getMainHandItem().isEmpty() || !(e instanceof Mob m) || ALL.containsKey(p.getUUID())) return InteractionResult.PASS; TamableAnimal c = cursor(p); if (c == null || m == c) return InteractionResult.PASS;
			for (String t : m.entityTags()) if (t.startsWith("bm.") && (t.endsWith("pet") || t.equals("bm.npc") || t.equals("bm.donado") || t.equals("bm.wilfrey") || t.equals("bm.ally"))) return InteractionResult.PASS;                    // (one of ours: sneak and right-click is how you pet them)
			String no = why(p, m); if (no != null) { p.sendOverlayMessage(Component.literal(no).withColor(0xCFE8FF)); Life.at(c, "playsound minecraft:block.note_block.bass neutral @a[distance=..16] ~ ~ ~ 0.8 0.7"); return InteractionResult.SUCCESS; }
			Drag d = new Drag(); d.p = p; d.m = m; d.c = c; d.grav = m.isNoGravity(); d.far = Math.clamp(p.distanceTo(m), 2.2 + m.getBbWidth(), 5.5); ALL.put(p.getUUID(), d); m.stopRiding(); m.setNoGravity(true); m.setTarget(null); if (m instanceof net.minecraft.world.entity.LivingEntity l) l.setLastHurtByMob(null); hold(m);
			Life.at(m, "playsound minecraft:block.stone_button.click_on neutral @a[distance=..20] ~ ~ ~ 1 1.8"); p.sendOverlayMessage(Component.literal("Dragging. Sneak + punch to let go.").withColor(0xCFE8FF)); return InteractionResult.SUCCESS;
		});
	}
	private static String why(ServerPlayer p, Mob m) {
		for (String t : m.entityTags()) if (t.startsWith("bm.boss") || t.startsWith("bm.vboss") || t.equals("bm.dread") || t.equals("bm.db") || t.equals("bm.stalker") || t.startsWith("bm.zq") || t.equals("bm.xholo")) return "Access denied: that one won't be moved.";
		if (m instanceof net.minecraft.world.entity.boss.wither.WitherBoss || m instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon || m instanceof net.minecraft.world.entity.monster.warden.Warden || m instanceof net.minecraft.world.entity.monster.ElderGuardian) return "Access denied: that one won't be moved."; if (m.getBbWidth() > 3 || m.getBbHeight() > 4.5) return "File too large to move.";
		if (m instanceof TamableAnimal t && t.getOwner() != null && t.getOwner() != p) return "That's somebody else's."; if (!p.mayInteract(p.level(), m.blockPosition())) return "You can't take that from here."; return null;
	}
	/** (mixin/RideHandsMixin: a punch) */
	public static boolean punched(ServerPlayer p) { Drag d = ALL.get(p.getUUID()); if (d == null || !p.isShiftKeyDown() || Life.now - d.at < 6) return false; drop(d, true); return true; }
	private static void drop(Drag d, boolean seen) { ALL.remove(d.p.getUUID()); if (d.m.isRemoved()) return; free(d.m); d.m.setNoGravity(d.grav); d.m.resetFallDistance(); d.m.setDeltaMovement(Vec3.ZERO); d.m.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 50, 0, false, false)); d.m.syncVelocity = true; if (seen) Life.at(d.m, "playsound minecraft:block.stone_button.click_off neutral @a[distance=..20] ~ ~ ~ 1 1.6"); }

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		if (Life.now % 40 == 0) for (ServerPlayer p : s.getPlayerList().getPlayers()) if (!TOLD.contains(p.getUUID()) && cursor(p) != null) { TOLD.add(p.getUUID()); p.sendSystemMessage(Component.literal("The Cursor can move things for you: sneak + right-click a mob with an empty hand to drag it, sneak + punch to let it go.").withColor(0xCFE8FF)); }
		for (Drag d : List.copyOf(ALL.values())) {
			if (!(d.m.level() instanceof ServerLevel lv) || !d.m.isAlive() || d.m.isRemoved() || d.p.isRemoved() || !d.p.isAlive() || d.p.level() != lv || d.p.distanceTo(d.m) > 12 || !d.c.isAlive() || d.c.isRemoved()) { drop(d, true); continue; }
			Vec3 to = d.p.getEyePosition().add(d.p.getLookAngle().scale(d.far)).add(0, -d.m.getBbHeight() * .5, 0), v = to.subtract(d.m.position()); double L = v.length(); v = L < .05 ? Vec3.ZERO : v.scale(Math.min(1, 1.1 / L) * .42); d.m.setDeltaMovement(Vec3.ZERO); d.m.move(net.minecraft.world.entity.MoverType.SELF, v); d.m.needsSync = true; if (d.c.getTarget() == d.m) d.c.setTarget(null); d.m.resetFallDistance(); d.m.getNavigation().stop(); if (d.m.getTarget() != null) d.m.setTarget(null); if (d.m instanceof net.minecraft.world.entity.monster.Creeper c) c.setSwellDir(-1);
			// (the Cursor's on its corner; and a dotted box round it, as there ought to be)
			var b = d.m.getBoundingBox().inflate(.12); Vec3 at = new Vec3(b.maxX + .2, b.maxY + .1, b.minZ - .2); if (!d.c.isPassenger()) { Vec3 w = at.subtract(d.c.position()); d.c.getNavigation().stop(); d.c.setDeltaMovement(w.scale(.3)); if (w.length() > 9) d.c.teleportTo(at.x, at.y, at.z); d.c.resetFallDistance(); d.c.syncVelocity = true; } if (Life.now % 30 == 0) Life.gesture(d.c, "point", 30, d.m.getId());
			if (Life.now % 3 == 0) { double k = (Life.now / 3 % 4) * .12; for (double q = k; q <= 1; q += .48) for (int i = 0; i < 4; i++) { double x = i % 2 == 0 ? b.minX : b.maxX, z = i < 2 ? b.minZ : b.maxZ; dot(lv, x, b.minY + q * b.getYsize(), z); dot(lv, b.minX + q * b.getXsize(), i % 2 == 0 ? b.minY : b.maxY, i < 2 ? b.minZ : b.maxZ); dot(lv, i % 2 == 0 ? b.minX : b.maxX, i < 2 ? b.minY : b.maxY, b.minZ + q * b.getZsize()); } }
		}
	}
	private static void dot(ServerLevel lv, double x, double y, double z) { lv.sendParticles(new DustParticleOptions(0xCFE8FF, .5f), x, y, z, 1, 0, 0, 0, 0); }
}
