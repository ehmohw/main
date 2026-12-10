package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/**
 * 3.4a: FETCHING. Out of a fight, an item on the ground near you (dropped by a mob or a dig, not something you threw away,
 * not one of the pack's own) that's been there 2 s and is out of your reach: one of them goes for it, carries it back in its
 * mouth or hands, and gives it to you. Your own setting turns it off.
 */
final class Fetch {
	private Fetch() {}

	static void tick(ServerPlayer p, Life.P pp, List<Life.S> crew, boolean fight) {
		ServerLevel level = (ServerLevel) p.level();
		for (Life.S st : crew) {
			if (!st.act.equals("fetch")) continue;
			if (st.stage == 0) {
				ItemEntity it = st.fetching;
				if (it == null || !it.isAlive()) { Life.end(st); continue; }
				if (st.f.distanceToSqr(it) < 1.6 * 1.6) {
					st.carried = it.getItem().copy();
					it.discard();
					st.fetching = null;
					Life.carry(st.f, st.carried);
					st.stage = 1;
					st.actUntil = Life.now + 400;
					Life.go(st, p, 1.6, 1.0);
				}
			} else if (st.arrived || st.f.distanceToSqr(p) < 2.2 * 2.2) {
				ItemStack it = st.carried;
				st.carried = ItemStack.EMPTY;
				Life.carry(st.f, ItemStack.EMPTY);
				if (!p.getInventory().add(it)) Life.give(p, it);
				else p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.ITEM_PICKUP, net.minecraft.sounds.SoundSource.PLAYERS, 0.3f, 1.4f);
				st.lookId = p.getId(); st.lookUntil = Life.now + 40;
				Life.say(st, "fetch", null, false);
				Life.gesture(st.f, st.r.animal() ? "wag" : "nod", 20, p.getId());
				Life.end(st);
			}
		}
		if (fight || !pp.fetch || Life.now % 10 != 0) return;
		for (ItemEntity it : level.getEntitiesOfClass(ItemEntity.class, p.getBoundingBox().inflate(10, 4, 10), e -> e.isAlive() && e.getAge() > 40 && !e.hasPickUpDelay())) {
			if (it.distanceToSqr(p) < 3 * 3 || claimed(crew, it)) continue;
			if (it.getOwner() == p) continue;                                       // (what you threw stays thrown)
			boolean pack = false;
			for (String t : it.entityTags()) if (t.startsWith("bm.") && !t.equals("bm.twchk")) { pack = true; break; }   // (bm.twchk: the pack has looked at it, nothing more)
			if (pack) continue;
			Life.S best = null; double bd = 1e9;
			for (Life.S st : crew) {
				if (!Life.free(st) || st.scene != null || !st.r.fetches()) continue;
				double d = st.f.distanceToSqr(it);
				if (d < bd && d < 16 * 16) { bd = d; best = st; }
			}
			if (best == null) return;
			Life.begin(best, "fetch", 300);
			best.fetching = it;
			Life.go(best, it, 0.8, 1.1);
			return;
		}
	}

	static boolean claimed(List<Life.S> crew, ItemEntity it) {
		for (Life.S st : crew) if (st.fetching == it) return true;
		return false;
	}
}
