package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Present;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.6h: WHO YOU'RE FIGHTING. The owner: "unique reactions to the player fighting certain mobs. For the Warden - 'Wait, you're seriously going to fight it?!' to a
 * Creaking 'You can't kill it by hitting it directly!' To aliens ... To Lucky mobs and prime animals, unique reactions." Your blow starts it; the Vorn, Lucky mobs
 * and Prime animals are remarked on at sight as well (the great vanilla ones have that already: Dangers). Lines: data/bmcompanion/foes.txt.
 */
final class Opinions {
	private Opinions() {}

	private static final class At { final Map<String, Integer> last = new HashMap<>(); int any = -100000; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	private static final String[][] SEEN = { { "bm.vorn", "f.alien" }, { "bm.avorn", "f.alien" }, { "bm.lucky", "f.lucky" }, { "bm.prime", "f.prime" }, { "bm.lprime", "f.prime" } };
	private static final Set<String> PLAIN = Set.of("warden", "creaking", "enderman", "creeper"), BIG = Set.of("bm.boss", "bm.vboss", "bm.npc", "bm.elite", "bm.champion", "bm.blood");

	static void init() {
		for (String[] k : SEEN) Present.watch(k[0]);
		// (a Creaking takes no harm, so there's no "damaged" for it: the swing itself counts)
		AttackEntityCallback.EVENT.register((pl, level, hand, e, hit) -> { if (pl instanceof ServerPlayer p && e instanceof LivingEntity l) struck(p, l); return InteractionResult.PASS; });
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, taken, blocked) -> { if (src.getEntity() instanceof ServerPlayer p && src.getDirectEntity() != p) struck(p, e); });
	}
	static void stopping() { PLAYERS.clear(); }

	/** ("": nothing in particular; the bosses, Elites and Champions have their own words, in Moments and Sights) */
	private static String key(LivingEntity e) {
		Set<String> tags = e.entityTags();
		for (String t : tags) if (BIG.contains(t)) return "";
		if (Sights.isBoss(e)) return "";
		for (String[] k : SEEN) if (tags.contains(k[0])) return e.isBaby() ? "" : k[1];
		for (String t : tags) if (t.startsWith("bm.") && !t.equals("bm.seen")) return "";
		String id = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
		return PLAIN.contains(id) ? "f." + id : "";
	}

	private static void struck(ServerPlayer p, LivingEntity e) {
		if (!Roster.ready() || p.isSpectator()) return;
		String k = key(e);
		if (!k.isEmpty()) say(p, e, k, k.equals("f.warden") || k.equals("f.creaking") ? Chatter.Kind.ANSWER : Chatter.Kind.REACT);
	}

	/** (Life, once a second) */
	static void tick(ServerLevel level, ServerPlayer p, boolean fight) {
		if (p.isSpectator()) return;
		for (String[] k : SEEN) {
			if (fight && k[1].equals("f.prime")) continue;
			for (Entity e : Present.watched(k[0])) if (e.level() == level && e instanceof LivingEntity l && l.isAlive() && l.distanceToSqr(p) < 14 * 14 && k[1].equals(key(l)) && p.hasLineOfSight(l)) { say(p, l, k[1], Chatter.Kind.REACT); break; }
		}
	}

	private static void say(ServerPlayer p, LivingEntity e, String k, Chatter.Kind kind) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		if (Life.now - a.any < 300 || Life.now - a.last.getOrDefault(k, -100000) < (k.equals("f.creeper") || k.equals("f.enderman") ? 12000 : 7200) || !Chatter.open(p, kind)) return;
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : Life.crew(p)) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 20 && Dangers.has(st.r.key, k)) can.add(st);
		Life.S st = Life.pick(can);
		String face = switch (k) { case "f.warden" -> st.r.key.equals("axiom") ? "angry" : "panic"; case "f.prime" -> "happy"; case "f.lucky" -> "surprised"; case "f.creaking" -> "worried"; default -> "angry"; };
		String move = switch (k) { case "f.warden" -> st.r.key.equals("axiom") ? "block" : "flinch"; case "f.creaking", "f.alien" -> "point"; case "f.lucky" -> "hop"; case "f.prime" -> "tilt"; default -> "block"; };
		if (st == null || !Words.say(p, st.f, Dangers.word(st.r.key, k), kind, face, move)) return;
		a.any = Life.now; a.last.put(k, Life.now);
		st.lookId = k.equals("f.warden") ? p.getId() : e.getId(); st.lookUntil = Life.now + 60;
	}
}
