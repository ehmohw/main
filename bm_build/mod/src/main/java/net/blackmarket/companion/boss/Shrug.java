package net.blackmarket.companion.boss;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;

/**
 * 3.3c: a boss shakes off a player's potion tricks. A splash or lingering potion, or a tipped arrow, that would slow,
 * weaken, poison, wither, float or freeze a boss lasts {@link #CAP} ticks on it at most - the effects are the data pack's
 * {@code #bm:boss_shrugs} list (26.4's "immune to" lists are per mob type, and the bosses are husks, drowned and vindicators
 * like any other, so the list is the pack's own). The pack's own fight mechanics and the market's ability items give
 * their effects by command, not by potion, and are left alone.
 */
public final class Shrug {
	private Shrug() {}

	public static final TagKey<MobEffect> SHRUGS = TagKey.create(Registries.MOB_EFFECT, Identifier.fromNamespaceAndPath("bm", "boss_shrugs"));
	/** the tags a boss host carries (bm.boss: the boss dungeons, the Hollow King and the rest; the others name their own) */
	static final Set<String> BOSS = Set.of("bm.boss", "bm.db", "bm.usov", "bm.avx", "bm.monstrosity", "bm.apboss", "bm.gvboss", "bm.kxboss", "bm.sph");
	public static final int CAP = 40;
	static final Map<UUID, Long> TOLD = new HashMap<>();

	public static boolean boss(Entity e) {
		if (!(e instanceof Mob)) return false;
		for (String t : e.entityTags()) if (BOSS.contains(t)) return true;
		return false;
	}

	/** the effect as it lands on the target: cut short on a boss, otherwise as it was */
	public static MobEffectInstance cut(LivingEntity target, MobEffectInstance in, Entity src) {
		if (!boss(target) || !in.getEffect().is(SHRUGS)) return in;
		if (!in.isInfiniteDuration() && in.getDuration() <= CAP) return in;
		if (src instanceof ServerPlayer p) {
			long t = p.level().getServer().getTickCount();
			Long last = TOLD.get(p.getUUID());
			if (last == null || t - last >= 60) {
				TOLD.put(p.getUUID(), t);
				p.sendSystemMessage(Component.literal("It shrugs it off - potions barely slow a boss.")
					.withStyle(s -> s.withColor(TextColor.fromRgb(0xc0a0ff))), true);
			}
		}
		return new MobEffectInstance(in.getEffect(), CAP, in.getAmplifier(), in.isAmbient(), in.isVisible(), in.showIcon());
	}
}
