package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;

import java.util.Set;

/**
 * 3.5s: WHO A COMBO MAY HIT, in one place (gear combos, Emma's Crescent, the Gem of Chaos): each had its own list, and the gear
 * combos' let a 24-damage blast land on villagers, golems and other players' pets.
 */
public final class Foes {
	private Foes() {}
	/** (body/Fleet) */
	public static boolean foe(LivingEntity e, ServerPlayer p) { return caught(e, p); }
	public static void hit(LivingEntity e, ServerLevel sl, ServerPlayer p, float amount) { spark(e, sl, p, amount); }

	private static final Set<String> FRIENDS = Set.of("bm.npc", "bm.named", "bm.ally", "bm.ffpet", "bm.stalker");

	/** never harmed by a player's or a follower's extra blow, even one aimed at it */
	static boolean spared(LivingEntity e, ServerPlayer p) { if (e != null && e.entityTags().contains(Duel.IDLE)) return true;
		if (e == null || !e.isAlive() || e == p || e.isInvulnerable()) return true;
		if (e instanceof Player || e instanceof ArmorStand || Followers.isPackFollower(e)) return true;
		if (e instanceof TamableAnimal t && (t.isTame() || t.getOwner() != null)) return true;
		for (String t : e.entityTags()) if (FRIENDS.contains(t)) return true;
		return false;
	}

	/** caught by a blast: a monster, a boss, or something already fighting this player */
	static boolean caught(LivingEntity e, ServerPlayer p) {
		if (spared(e, p)) return false;
		return e instanceof Enemy || e.entityTags().contains("bm.boss") || e == p.getLastHurtByMob() || e == p.getLastHurtMob()
			|| (e instanceof Mob m && m.getTarget() == p);
	}

	/** The outline ignores invisibility: a custom mob's host would show as a plain husk or wolf round its model (CLAUDE.md, "Glow"). */
	static void glow(LivingEntity e, int ticks) {
		if (!e.isInvisible()) e.addEffect(new MobEffectInstance(MobEffects.GLOWING, ticks, 0, false, false));
	}

	/** Extra magic damage on top of a blow about to land. Hurting it first starts its half second of invulnerability, and the
	 *  player's own hit then only did the difference (so "+4" added nothing, and ate the knockback): the clock is put back. */
	static void spark(LivingEntity e, ServerLevel sl, ServerPlayer p, float amount) {
		int was = e.getInvulnerableTime();
		e.setInvulnerableTime(0);
		e.hurtServer(sl, sl.damageSources().indirectMagic(p, p), amount);
		e.setInvulnerableTime(was);
	}
}
