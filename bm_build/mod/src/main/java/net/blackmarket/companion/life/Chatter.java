package net.blackmarket.companion.life;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * 3.5t: ONE CONVERSATION AT A TIME. The owner: "there are so many lines now ... they aren't randomly talking over one another, or
 * randomly triggered to stop mid-sentence and react to something else". Every line a follower says goes through here - the mod's
 * own, the scenes', the ones the pack prints (Quips) - and is let through, made to wait its turn, or dropped:
 *   IDLE     small talk. Only into silence, and only so often in all (your Chatter setting), however many are out.
 *   REACT    something just happened (rain, an ore, a kill). Waits a few seconds for its turn, or is dropped: old news isn't said.
 *   PACK     a line the datapack prints. Its conversations come a line at a time, so these queue in order and none is lost.
 *   ANSWER   you did something to them (fed, petted, waved). Always heard, next.
 *   SCENE    a scene's own line, already timed: said at once, and small talk and reactions hold their tongues till it's over.
 *   URGENT   a creeper behind you. Said at once.
 * A line on its way is never cut off: the next waits until there's been time to read it. Asleep, only URGENT is said.
 */
public final class Chatter {
	private Chatter() {}

	public enum Kind { IDLE, REACT, PACK, ANSWER, SCENE, URGENT }

	record Line(Entity host, String key, String name, int col, Roster.F r, String text, ServerPlayer to, boolean everyone, Kind kind, int until) {}

	private static final class Floor {
		boolean hush; String lastWho = ""; int look = 0, busy = -1, lastIdle = -100000, lastReact = -100000, scene = -100000;
		final ArrayDeque<Line> next = new ArrayDeque<>();
	}

	private static final Map<UUID, Floor> FLOORS = new HashMap<>();
	private static final int[] IDLE_GAP = { Integer.MAX_VALUE, 900, 300 }, REACT_GAP = { 600, 200, 80 };      // (quiet, some, lots)

	private static Floor floor(ServerPlayer p) { return FLOORS.computeIfAbsent(p.getUUID(), u -> new Floor()); }

	/** how long a line needs: typed out at 38 letters a second, then read */
	static int ticks(String text) { return text.length() * 20 / 38 + 26 + text.length() / 2; }

	/** 3.6h, the owner: "please ensure the systems work well together. For example, followers probably wouldn't be having casual conversation in the deep dark":
	 *  no small talk now. The one place that says so - idle lines, talks, squabbles, scenes, wishes, humming, dancing and dozing off all ask it: in the Deep Dark or
	 *  with a warden about, on a job, nearly dead, up against a boss, or just after a shrieker. What's said of danger itself goes on as ever. */
	static boolean hushed(ServerPlayer p) {
		Floor f = floor(p);
		if (Life.now < f.look) return f.hush;
		f.look = Life.now + 20;
		return f.hush = Perils.hush(p) || Perils.shaken(p) || p.entityTags().contains("bm.gvp") || p.getHealth() <= 6 && p.isAlive()
			|| p.level() instanceof net.minecraft.server.level.ServerLevel l && !l.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, p.getBoundingBox().inflate(28), Moments::isMajorBoss).isEmpty();
	}

	/** nobody's talking to p, or about to - whatever the place (quiet: and it's a place for small talk) */
	static boolean still(ServerPlayer p) { Floor f = floor(p); return Life.now >= f.busy && f.next.isEmpty(); }

	/** no answer's waiting its turn (another would take its place) */
	static boolean clear(ServerPlayer p) { for (Line l : floor(p).next) if (l.kind == Kind.ANSWER) return false; return true; }

	/** nobody's talking to p, or about to, and it's no bad moment */
	static boolean quiet(ServerPlayer p) { if (hushed(p)) return false; Floor f = floor(p); return Life.now >= f.busy && f.next.isEmpty(); }

	/** would a line of this kind be let through now? (asked before one is picked, so none is used up on nothing) */
	static boolean open(ServerPlayer p, Kind k) {
		if (p == null) return true;
		Floor f = floor(p);
		int talk = Life.player(p).chatter;
		if ((k == Kind.IDLE || k == Kind.REACT) && (Pranks.on(p) || RoomDays.owing(p))) return false;            // (somebody's about to say something better)
		return switch (k) {
			case IDLE -> talk > 0 && quiet(p) && Life.now - f.scene > 100 && Life.now - f.lastIdle >= IDLE_GAP[talk];
			case REACT -> Life.now - f.scene > 100 && Life.now - f.lastReact >= REACT_GAP[talk] && f.next.isEmpty() && f.busy - Life.now < 60;
			default -> true;
		};
	}

	/** (Dreams) it's talking in its sleep */
	static boolean muttering;
	static boolean offer(Line l) {
		if (l.text == null || l.text.isBlank() || !l.host.isAlive()) return false;
		{ String own = Own.fix(l.key, l.text); if (own == null) return false; if (own != l.text) l = new Line(l.host, l.key, l.name, l.col, l.r, own, l.to, l.everyone, l.kind, l.until); }
		if (Trance.mute(l.host)) return false;                                                    // (3.6k: under the watch, it's only nonsense)
		String fit = Silent.fix(l.key, Kin.fix(l.key, Pron.fill(l.to == null ? l.text : l.text.replace("{you}", l.to.getGameProfile().name()), l.to == null ? 0 : Life.player(l.to).pron)));           // (3.7i: he, she or they, as you've said)
                                                 // (3.6h: no words from those who haven't any)
		fit = Zibbish.say(l.key, fit);                                                             // (7.3: what he means, said his way)
		if (!fit.equals(l.text)) l = new Line(l.host, l.key, l.name, l.col, l.r, fit, l.to, l.everyone, l.kind, l.until);
		Life.S st = l.host instanceof net.minecraft.world.entity.TamableAnimal t ? Life.STATES.get(t) : null;
		if (st != null && (st.lying != 0 || Dreams.walks(st.f)) && l.kind != Kind.URGENT && !muttering) return false;                // (asleep / sleepwalking)
		// 4.1g/4.2f: Never let any chatter interrupt an active Gem/Emma song performance!
		boolean isHum = l.text.startsWith("♪");
		if (!isHum && !GemSongs.allowRecognition) {
			if (st != null && Life.now < st.singingUntil) return false;
			if (l.kind != Kind.URGENT) {
				for (Life.S o : Life.STATES.values()) {
					if (Life.now < o.singingUntil && o.f.level() == l.host.level() && o.f.distanceToSqr(l.host) < 16 * 16) return false;
				}
			}
		}
		if (st != null && Life.now < st.hummingUntil && !isHum) {
			if (l.kind == Kind.IDLE || l.kind == Kind.REACT) return false;
			Life.stopHum(st);
		}
		if (!isHum && !l.key.equals("emma") && (l.kind == Kind.SCENE || l.kind == Kind.PACK || l.kind == Kind.ANSWER)) {
			for (Life.S o : Life.STATES.values()) {
				if (o.r.key.equals("emma") && Life.now < o.hummingUntil && o.f.level() == l.host.level() && o.f.distanceToSqr(l.host) < 14 * 14) Life.stopHum(o);
			}
		}
		if (l.to == null) { Speech.deliver(l); return true; }
		if (!open(l.to, l.kind) || Heard.resting(l.key, l.text, l.kind)) return false;
		Floor f = floor(l.to);
		// (3.7f: small talk goes round: whoever had the last of it waits twice as long, when there's anybody else to speak)
		if (l.kind == Kind.IDLE && l.key.equals(f.lastWho) && Life.now - f.lastIdle < 2 * Math.min(IDLE_GAP[Life.player(l.to).chatter], 100000) && net.blackmarket.companion.body.Crew.mine(l.to, 16).size() > 1) return false;
		if (l.kind == Kind.IDLE) f.lastWho = l.key;
		if (l.kind == Kind.IDLE) f.lastIdle = Life.now;
		if (l.kind == Kind.REACT) f.lastReact = Life.now;
		if (l.kind == Kind.SCENE) { f.scene = Life.now + ticks(l.text); f.next.removeIf(x -> x.kind == Kind.IDLE || x.kind == Kind.REACT); }
		if (l.kind == Kind.SCENE || l.kind == Kind.URGENT || Life.now >= f.busy && f.next.isEmpty()) { speak(f, l); return true; }
		if (l.kind == Kind.ANSWER) {            // (your latest word gets the answer; next, ahead of the pack's)
			if (Boolean.getBoolean("bmcompanion.debug")) for (Line x : f.next) if (x.kind == Kind.ANSWER) net.blackmarket.companion.BMCompanion.LOG.info("PUSHED OUT {}: {} (by {}: {})", x.key, x.text, l.key, l.text);
			f.next.removeIf(x -> x.kind == Kind.ANSWER || x.kind == Kind.REACT);
			f.next.addFirst(l);
		} else {
			if (f.next.size() >= 8) f.next.pollFirst();
			f.next.addLast(l);
		}
		return true;
	}

	private static void speak(Floor f, Line l) {
		f.busy = Math.max(f.busy, Life.now + ticks(l.text));
		Heard.note(l.key, l.text);
		Speech.deliver(l);
	}

	static void tick() {
		for (Iterator<Floor> it = FLOORS.values().iterator(); it.hasNext();) {
			Floor f = it.next();
			while (!f.next.isEmpty() && Life.now >= f.busy) {
				Line l = f.next.pollFirst();
				// (the owner: "Emma kept talking even after going to sleep": what was waiting its turn when she dropped off)
				if (l.kind != Kind.URGENT && l.host instanceof net.minecraft.world.entity.TamableAnimal t && (Life.STATES.get(t) instanceof Life.S z && z.lying != 0 || Dreams.walks(t))) continue;
				if (Life.now > l.until && l.kind == Kind.ANSWER && Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("TOO LATE {}: {}", l.key, l.text);
				if (Life.now > l.until || !l.host.isAlive() || l.host.isRemoved() || l.to.isRemoved() || l.host.level() != l.to.level()) continue;
				speak(f, l);
			}
			if (f.next.isEmpty() && Life.now - f.busy > 24000) it.remove();
		}
	}

	/** how long a line of this kind is worth waiting to say */
	static int patience(Kind k) { return Life.now + switch (k) { case REACT -> 80; case ANSWER -> 160; case PACK -> 400; default -> 0; }; }

	/** a line's kind, by the moment it's for (the roster's own lines) */
	static Kind of(String moment, boolean must) {
		return switch (moment) {
			case "idle", "sun", "seat", "hello" -> Kind.IDLE;
			case "low" -> Kind.URGENT;
			case "pet", "love", "like", "meh", "hate", "wave", "cheer", "bond" -> Kind.ANSWER;
			case "rain", "cold", "thunder", "kill", "hurt", "dance", "fetch", "spot", "days" -> Kind.REACT;
			default -> must ? Kind.ANSWER : Kind.REACT;
		};
	}

	public static void stopping() { FLOORS.clear(); }
}
