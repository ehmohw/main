package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5y: PEARLMAN IN A FIGHT. The owner: "I would actually give him some attack functionality referencing the lore (throwing pebbles at mobs to slow them,
 * distracting them with sales pitches, etc). But no actual damaging attacks." So nothing here ever hurts anything:
 *   A PEBBLE     every 3 seconds, at the nearest thing after you: it's slowed for 4.
 *   THE PITCH    every 16, up to three of them within 9 blocks stop and hear him out for 5 seconds. Whoever you hit wakes up. The ones who stay to
 *                the end have signed something: Weakness for 6. (No boss buys.)
 *   A SMALL CLOUD  the Seasonal Gem does weather: on fire, and he rains on you. Just you.
 * Passive (the crew's battle mode): only the cloud. Sitting, he minds the shop.
 */
final class Pearlman {
	private Pearlman() {}

	private static final class At { long pebble, pitch, cloud, said; }
	private record Stone(ItemEntity it, LivingEntity to, long until) {}
	private record Sale(TamableAnimal by, ServerPlayer p, int hits, long until) {}
	private static final Map<UUID, At> HIM = new HashMap<>();
	private static final List<Stone> STONES = new ArrayList<>();
	private static final Map<Mob, Sale> SOLD = new HashMap<>();

	private static final String[] PITCH = {
		"Hold it, hold it! Before ya bite anybody: how's your current sword treatin' ya?",
		"You look like a fella who appreciates a quality hat!",
		"Special offer! Tonight only! Put the claws down and I'll tell ya about it!",
		"Whoa, whoa! Have you considered NOT doin' this, for three easy payments?",
		"I got a genuine lucky shell here. Lucky for who? Great question!",
		"Step right up! No, not that close. There ya go. Now THIS is a spoon.",
		"You got a real mean look, pal. I can get ya two for that." };
	private static final String[] SIGNED = { "Sign here. And here. Pleasure doin' business!", "Should've read the fine print, pal!", "No refunds!" };
	private static final String[] THROW = { "That one's on the house!", "Free sample!", "Artisanal! That's an ARTISANAL pebble!" };
	private static final String[] RAIN = { "Hold still, you're on fire! C'mon, little cloud, c'mon...", "Rain. Rain, rain - there! Weather's extra, normally." };

	static final int PRICE = 48;

	/** 3.6c, the owner: he "should not give his golden statue away every time you trade with him ... unlock as a buyable item in his trades (for a high
	 *  cost) after the first free one". So: his travelling self sells one a visit, to whoever's earned theirs. */
	static void init() {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || !(e instanceof net.minecraft.world.entity.npc.villager.AbstractVillager v) || !v.entityTags().contains("bm.pearl") || v.getTradingPlayer() != null) return net.minecraft.world.InteractionResult.PASS;
			var offers = v.getOffers();
			boolean has = false, may = player.entityTags().contains("bm.pmstat");
			for (var it = offers.iterator(); it.hasNext(); ) if (statue(it.next().getResult())) { if (may) has = true; else it.remove(); }
			if (may && !has) {
				ItemStack st = ChaosGem.stock("pearl_statue");
				if (!st.isEmpty()) offers.add(new net.minecraft.world.item.trading.MerchantOffer(new net.minecraft.world.item.trading.ItemCost(Items.EMERALD_BLOCK, PRICE), st, 1, 0, 0f));
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
	}

	private static boolean statue(ItemStack st) {
		var cd = st.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
		return cd != null && cd.copyTag().getStringOr("bm", "").equals("pearl_statue");
	}

	static void stopping() { for (Stone s : STONES) s.it.discard(); STONES.clear(); SOLD.clear(); HIM.clear(); }

	static void tick(MinecraftServer s) {
		long now = Life.now;
		for (var it = STONES.iterator(); it.hasNext(); ) { Stone st = it.next(); if (fly(st, now)) { st.it.discard(); it.remove(); } }
		for (var it = SOLD.entrySet().iterator(); it.hasNext(); ) { var e = it.next(); if (!listen(e.getKey(), e.getValue(), now)) it.remove(); }
		if (now % 10 != 3) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!p.isAlive() || p.isSpectator()) continue;
			for (TamableAnimal f : Crew.mine(p, 24)) {
				var i = Crew.info(f);
				if (i != null && i.key().equals("pearl") && !f.isOrderedToSit()) { work(s, p, f, now); break; }
			}
		}
	}

	private static void work(MinecraftServer s, ServerPlayer p, TamableAnimal f, long now) {
		At a = HIM.computeIfAbsent(p.getUUID(), u -> new At());
		if (p.isOnFire() && now >= a.cloud && !p.isInLava()) {
			a.cloud = now + 400;
			p.clearFire();
			Life.at(p, "particle minecraft:cloud ~ ~2.9 ~ 0.45 0.08 0.45 0 26");
			Life.at(p, "particle minecraft:falling_water ~ ~2.7 ~ 0.4 0.05 0.4 0 40");
			Life.at(p, "playsound minecraft:weather.rain neutral @a[distance=..16] ~ ~ ~ 0.5 1.5");
			Life.at(p, "playsound minecraft:block.fire.extinguish neutral @a[distance=..16] ~ ~ ~ 0.5 1.3");
			gest(f, 9, 24); say(p, f, a, RAIN, now, 0);
		}
		if (ChaosGem.score(s, p, "bm.fmode") == 2) return;
		ServerLevel sl = (ServerLevel) p.level();
		List<Mob> foes = sl.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(14), m -> m.getTarget() == p && Foes.caught(m, p) && !SOLD.containsKey(m) && f.distanceTo(m) < 18);
		if (foes.isEmpty()) return;
		foes.sort(Comparator.comparingDouble(m -> m.distanceToSqr(p)));
		if (now >= a.pitch) {
			List<Mob> buy = foes.stream().filter(m -> m.distanceTo(f) < 9 && !boss(m)).limit(3).toList();
			if (!buy.isEmpty()) {
				a.pitch = now + 320; a.pebble = Math.max(a.pebble, now + 40);
				for (Mob m : buy) {
					SOLD.put(m, new Sale(f, p, m.getLastHurtByMobTimestamp(), now + 100));
					Life.particles(m, "minecraft:happy_villager", 6);
				}
				f.getLookControl().setLookAt(buy.get(0));
				Life.at(f, "playsound minecraft:block.bell.use neutral @a[distance=..20] ~ ~ ~ 0.6 1.7");
				gest(f, 7, 34); say(p, f, a, PITCH, now, 0);
				return;
			}
		}
		if (now >= a.pebble) {
			Mob m = foes.get(0);
			if (!f.hasLineOfSight(m)) return;
			a.pebble = now + 60;
			ItemEntity it = new ItemEntity(sl, f.getX(), f.getY() + 0.9, f.getZ(), new ItemStack(Items.STONE_BUTTON));
			it.setNeverPickUp(); it.setNoGravity(true);
			aim(it, m);
			if (!sl.addFreshEntity(it)) return;
			STONES.add(new Stone(it, m, now + 30));
			f.getLookControl().setLookAt(m);
			Life.at(f, "playsound minecraft:entity.snowball.throw neutral @a[distance=..16] ~ ~ ~ 0.7 0.8");
			gest(f, 8, 14); say(p, f, a, THROW, now, 400);
		}
	}

	private static void aim(ItemEntity it, LivingEntity to) {
		Vec3 d = to.position().add(0, to.getBbHeight() * 0.6, 0).subtract(it.position());
		it.setDeltaMovement(d.normalize().scale(Math.min(0.9, Math.max(0.2, d.length()))));
	}

	/** (true: it's done) */
	private static boolean fly(Stone s, long now) {
		if (s.it.isRemoved() || now > s.until || !s.to.isAlive() || s.to.level() != s.it.level()) return true;
		if (s.to.getBoundingBox().inflate(0.6).contains(s.it.position())) {
			s.to.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 80, 2));
			Life.at(s.it, "particle minecraft:crit ~ ~ ~ 0.1 0.1 0.1 0.2 8");
			Life.at(s.it, "playsound minecraft:block.stone.hit neutral @a[distance=..16] ~ ~ ~ 1 1.5");
			return true;
		}
		aim(s.it, s.to);
		return false;
	}

	/** one tick of being sold something (false: it's over) */
	private static boolean listen(Mob m, Sale s, long now) {
		if (!m.isAlive() || m.isRemoved() || !s.by.isAlive() || s.by.isRemoved() || s.by.level() != m.level()) return false;
		if (m.getLastHurtByMobTimestamp() != s.hits) return false;                      // (somebody hit it: it's remembered what it was doing)
		if (now >= s.until) {
			m.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 120, 0));
			At a = HIM.get(s.p.getUUID());
			if (a != null) say(s.p, s.by, a, SIGNED, now, 80);
			return false;
		}
		m.setTarget(null);
		m.getNavigation().stop();
		m.getLookControl().setLookAt(s.by, 30, 30);
		if (m instanceof Creeper c) c.setSwellDir(-1);
		return true;
	}

	private static boolean boss(Mob m) { return m.entityTags().contains("bm.boss") || m.getMaxHealth() >= 150 || m.entityTags().contains("bm.stalker"); }

	private static void gest(TamableAnimal f, int st, int t) { Life.at(f, "function bm:p128/pm/gest {s:" + st + ",t:" + t + "}"); }

	/** gap: ticks since he last said one of these (0: say it anyway) */
	private static void say(ServerPlayer p, TamableAnimal f, At a, String[] l, long now, int gap) {
		if (now < a.said + gap) return;
		var i = Crew.info(f);
		if (Speech.say(f, i.key(), i.name(), i.color(), l[ThreadLocalRandom.current().nextInt(l.length)], p, Chatter.Kind.REACT)) a.said = now;
	}
}
