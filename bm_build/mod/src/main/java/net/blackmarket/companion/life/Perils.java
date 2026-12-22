package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.biome.Biomes;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.6g: THE DEEP DARK, AND WHAT HURT YOU. The owner: "Followers may panic, scold you, or warn you to be more careful if you activate a sculk shrieker. The
 * dialogue can change the closer you get to spawning a warden" / "unique reactions to certain damage you can take (fall damage, drowning, fire damage, cactus
 * damage, lava)" / "Make the followers intelligent so that they actually talk quieter in the Deep Dark. Also, make it so they don't activate sculk sensors."
 * Lines: data/bmcompanion/perils.txt (read with Dangers'). The game's side: ShriekMixin, SensorMixin.
 */
public final class Perils {
	private Perils() {}

	private static final class At { final Map<String, Integer> last = new HashMap<>(); int any = -100000, shriek = -100000; String owed = ""; int till; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	static void stopping() { PLAYERS.clear(); }
	private static At at(ServerPlayer p) { return PLAYERS.computeIfAbsent(p.getUUID(), u -> new At()); }

	private static boolean say(ServerPlayer p, String k, Chatter.Kind kind, String face, String move) {
		List<Life.S> can = new ArrayList<>(), crew = Life.crew(p);
		for (Life.S st : crew) if (st.lying == 0 && st.f.distanceTo(p) < 20 && Dangers.has(st.r.key, k)) can.add(st);
		Life.S st = Life.pick(can);
		if (st == null || !Words.say(p, st.f, Dangers.word(st.r.key, k), kind, face, move)) return false;
		for (Life.S x : crew) if (x.lying == 0) { x.lookId = p.getId(); x.lookUntil = Life.now + 50; }
		return true;
	}

	/** (ShriekMixin) a shrieker of p's has gone off, for the level'th time: 4, and it's coming */
	public static void shriek(ServerPlayer p, int level) {
		if (!Roster.ready() || level < 1) return;
		At a = at(p);
		a.shriek = Life.now; a.owed = "k." + Math.min(4, level); a.till = Life.now + 100;
		owed(p, a);
	}

	private static void owed(ServerPlayer p, At a) {
		int n = a.owed.charAt(2) - '0';
		if (say(p, a.owed, Chatter.Kind.URGENT, n >= 3 ? "panic" : n == 2 ? "worried" : "surprised", n == 1 ? "shake" : n == 4 ? "flinch" : "shiver")) a.owed = "";
	}

	/** (Life, once a second) */
	static void tick(ServerPlayer p) {
		At a = PLAYERS.get(p.getUUID());
		if (a == null || a.owed.isEmpty()) return;
		if (Life.now > a.till) a.owed = ""; else owed(p, a);
	}

	/** (Reactions) true: somebody's said something about it */
	static boolean hurt(ServerPlayer p, DamageSource src, float taken) {
		String k = src.is(DamageTypes.LAVA) ? "d.lava" : src.is(DamageTypes.DROWN) ? "d.drown" : src.is(DamageTypes.CACTUS) ? "d.cactus" : src.is(DamageTypes.FALL) && taken >= 2 ? "d.fall"
			: src.is(DamageTypes.IN_FIRE) || src.is(DamageTypes.ON_FIRE) || src.is(DamageTypes.CAMPFIRE) || src.is(DamageTypes.HOT_FLOOR) ? "d.fire" : "";
		if (k.isEmpty() || !Roster.ready() || p.isDeadOrDying() || p.getHealth() <= 6 && !k.equals("d.lava")) return false;       // (nearly gone: that's said instead)
		At a = at(p);
		if (Life.now - a.any < 160 || Life.now - a.last.getOrDefault(k, -100000) < 900) return false;
		boolean grave = k.equals("d.lava") || k.equals("d.drown");
		if (!say(p, k, grave ? Chatter.Kind.URGENT : Chatter.Kind.ANSWER, grave ? "panic" : k.equals("d.cactus") ? "smirk" : "surprised", grave ? "hop" : k.equals("d.cactus") ? "tilt" : "flinch")) return false;
		a.any = Life.now; a.last.put(k, Life.now);
		return true;
	}

	/** a shrieker's gone off in the last minute */
	static boolean shaken(ServerPlayer p) { At a = PLAYERS.get(p.getUUID()); return a != null && Life.now - a.shriek < 1200; }

	/** somewhere you keep your voice down */
	static boolean hush(Entity e) { return e.level().getBiome(e.blockPosition()).is(Biomes.DEEP_DARK); }

	/** the same words, under the breath: no shouting, no capitals but a sentence's own */
	static String whisper(String s) {
		StringBuilder o = new StringBuilder();
		for (String w : s.split(" ")) {
			int caps = 0, small = 0;
			for (char c : w.toCharArray()) if (Character.isUpperCase(c)) caps++; else if (Character.isLowerCase(c)) small++;
			if (caps > 1 && small == 0) {
				w = w.toLowerCase();
				String so = o.toString().stripTrailing();
				if (so.isEmpty() || ".!?".indexOf(so.charAt(so.length() - 1)) >= 0) for (int i = 0; i < w.length(); i++) if (Character.isLetterOrDigit(w.charAt(i))) { w = w.substring(0, i) + Character.toUpperCase(w.charAt(i)) + w.substring(i + 1); break; }
			}
			o.append(w).append(' ');
		}
		return o.toString().stripTrailing().replaceAll("[!?]*\\?[!?]*", "?").replaceAll("!+", ".");
	}

	/** (SensorMixin) a follower's own noise - its feet, or what it threw; not while you're riding it */
	public static boolean soft(Entity e) {
		if (e instanceof Projectile q) e = q.getOwner();
		if (!(e instanceof net.minecraft.world.entity.TamableAnimal) || Crew.info(e) == null) return false;
		for (Entity r : e.getPassengers()) if (r instanceof ServerPlayer) return false;
		return true;
	}
}
