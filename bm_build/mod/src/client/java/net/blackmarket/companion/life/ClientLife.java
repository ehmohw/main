package net.blackmarket.companion.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3.4a: FOLLOWER LIFE, the client's half. What the server tells a modded client:
 *   liferoster  every roster follower's body plan (bones, parents, springs) and voice
 *   bodies      (with ClientBodies) each roster follower's host, its parts and each part's role
 *   life        each one's state near you (sitting, riding, asleep, fighting, swimming, held) and what it's looking at
 *   lifeg       a gesture to play on its bones (wave, nod, cheer, sit, nap ...)
 *   lifec       what it carries (a fetch)
 *   say         a line it says (Bubbles: a bubble and its voice, or chat - as you've set)
 * Anim moves the bones each frame from all of this.
 */
public final class ClientLife {
	private ClientLife() {}

	public static final class Who {
		public String key, name, kind;
		public int col;
		public final Map<String, String> parent = new HashMap<>();
		public String head, body, armr, arml;
		public final Set<String> legs = new HashSet<>(), front = new HashSet<>(), back = new HashSet<>(), tail = new HashSet<>();
		public final Map<String, float[]> springs = new HashMap<>();
		public String voice = ""; public float pitch = 1, wobble = 0.1f; public boolean each = true;
	}

	public static final class Body {
		final int host; final String key; final int[] parts; final String[] roles;
		Body(int host, String key, int[] parts, String[] roles) { this.host = host; this.key = key; this.parts = parts; this.roles = roles; }
		String role(int part) { for (int i = 0; i < parts.length; i++) if (parts[i] == part) return i < roles.length ? roles[i] : ""; return null; }
	}

	static final int LYING = 128 | 256;             // (life/Life.lie: flat on its back, or curled up)

	/** a follower's live state on this client */
	public static final class State {
		public int flags, look = -1;
		public String g = ""; public float gAt; public int gTicks, gOther = -1;
		public ItemStack carried = ItemStack.EMPTY;
		public final java.util.Map<String, Float> hide = new java.util.HashMap<>();   // (3.4b: a part gone a while - "*" all of it - till when)
		/** 3.5t: a sleeper's parts, as they were when it had settled: the pack goes on posing it (its breathing, a hop) and none of it shows */
		final Map<Integer, com.mojang.math.Transformation> rest = new HashMap<>();
		boolean lying() { return (flags & LYING) != 0 || !rest.isEmpty() && (g.equals("sleep") || g.equals("nap")); }
		boolean waking;
		final Anim.Motion m = new Anim.Motion();
	}

	static final Map<String, Who> ROSTER = new HashMap<>();
	static final Map<Integer, Body> BODIES = new HashMap<>();
	static final Map<Integer, Integer> PART = new HashMap<>();      // part id -> host id
	static final Map<Integer, State> STATES = new HashMap<>();

	public static State state(int host) { return STATES.computeIfAbsent(host, h -> new State()); }

	public static boolean handle(String kind, CompoundTag t) {
		switch (kind) {
			case "liferoster" -> roster(t.getStringOr("j", ""));
			case "life" -> {
				for (Tag x : t.getListOrEmpty("f")) if (x instanceof CompoundTag c) {
					State s = state(c.getIntOr("a", 0));
					int was = s.flags & LYING;
					s.flags = c.getIntOr("s", 0); s.look = c.getIntOr("l", -1);
					int lie = s.flags & LYING;
					if (lie != 0 && was == 0) { s.g = (lie & 128) != 0 ? "sleep" : "nap"; s.gAt = now(0) - ((s.flags & 512) != 0 ? 40 : 0); s.gTicks = 1 << 24; s.gOther = -1; s.rest.clear(); s.waking = false; }      // (512: it was asleep before you ever saw it)
					else if (lie == 0 && was != 0) { s.waking = (was & 128) != 0 && s.g.equals("sleep"); s.gTicks = (int) (now(0) - s.gAt) + (s.waking ? Anim.WAKE : 10); }       // (up: sat up, a stretch, and to its feet)
				}
			}
			case "lifeg" -> {
				State s = state(t.getIntOr("a", 0));
				String g = t.getStringOr("g", "");
				if (g.startsWith("hide:")) { s.hide.put(g.substring(5), now(0) + Math.max(20, t.getIntOr("t", 0))); return true; }
				if (g.startsWith("show:")) { if (g.equals("show:*")) s.hide.remove("*"); s.hide.remove(g.substring(5)); return true; }
				if (g.equals("stop") && SitPose.is(s.g)) { s.gTicks = Math.min(s.gTicks, (int) (now(0) - s.gAt) + net.blackmarket.companion.life.SitPose.UP); return true; }      // (up off the ground, not there one moment and standing the next)   // [skirts]
				if (g.equals("stop") && s.waking && s.g.equals("sleep") && now(0) - s.gAt < s.gTicks) return true;
				if ((s.flags & LYING) != 0) return true;                                    // (asleep: nothing moves it but waking)
				s.g = g; s.gTicks = t.getIntOr("t", 0); s.gOther = t.getIntOr("o", -1); s.gAt = now(0);
				if (s.g.equals("stop")) s.g = "";
			}
			case "lifec" -> {
				State s = state(t.getIntOr("a", 0));
				String i = t.getStringOr("i", "");
				s.carried = i.isEmpty() ? ItemStack.EMPTY : new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(i)));
				String m = t.getStringOr("m", "");
				if (!m.isEmpty() && !s.carried.isEmpty()) s.carried.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, Identifier.parse(m));
			}
			case "say" -> Bubbles.say(t.getBooleanOr("q", false), t.getIntOr("a", 0), t.getStringOr("k", ""), t.getStringOr("n", ""), t.getIntOr("c", 0xFFFFFF), t.getStringOr("t", ""));
			case "saynote" -> Bubbles.note(t.getIntOr("a", 0), t.getStringOr("t", ""), t.getIntOr("c", 0xFFFFFF));
			case "battle" -> BattleMusic.told(t.getBooleanOr("on", false) ? t.getStringOr("k", "shadow.battle") : "");
			case "duel_fx" -> DuelAmbienceClient.told(t);
			case "night" -> NightMusic.told(t.getStringOr("k", ""));
			case "show" -> { if (t.getBooleanOr("on", false)) Stage.start(t.getStringOr("k", ""), t.getIntOr("m", 0), t.getIntOr("g", -1), t.getIntOr("c", -1), t.getIntOr("e", -1), new double[] { t.getDoubleOr("x", 0), t.getDoubleOr("y", 0), t.getDoubleOr("z", 0), t.getDoubleOr("fx", 0), t.getDoubleOr("fz", 1) }); else Stage.stop(); }
			case "humstop" -> Bubbles.stopHum(t.getIntOr("a", 0));
			default -> { return false; }
		}
		return true;
	}

	static void roster(String j) {
		ROSTER.clear();
		if (j.isEmpty()) return;
		try {
			JsonObject o = JsonParser.parseString(j).getAsJsonObject();
			for (var e : o.entrySet()) {
				JsonObject f = e.getValue().getAsJsonObject();
				Who w = new Who();
				w.key = e.getKey(); w.name = f.get("name").getAsString(); w.kind = f.get("kind").getAsString(); w.col = f.get("col").getAsInt();
				if (f.has("parent")) for (var p : f.getAsJsonObject("parent").entrySet()) if (!p.getValue().isJsonNull()) w.parent.put(p.getKey(), p.getValue().getAsString());
				JsonObject b = f.getAsJsonObject("bones");
				if (w.key.equals("keeper")) { w.parent.put("footr", "skirt"); w.parent.put("footl", "skirt"); }          // (Barefoot: the feet she has now and then)   // [feet]
				w.head = str(b, "head"); w.body = str(b, "body"); w.armr = str(b, "armr"); w.arml = str(b, "arml");
				set(b, "legs", w.legs); set(b, "front", w.front); set(b, "back", w.back); set(b, "tail", w.tail);
				if (f.has("springs")) for (JsonElement s : f.getAsJsonArray("springs")) {
					JsonArray a = s.getAsJsonArray();
					w.springs.put(a.get(0).getAsString(), new float[] { a.get(1).getAsFloat(), a.get(2).getAsFloat() });
				}
				JsonObject v = f.getAsJsonObject("voice");
				if (v != null) { w.voice = v.get("s").getAsString(); w.pitch = v.get("p").getAsFloat(); w.wobble = v.get("w").getAsFloat(); w.each = !"once".equals(v.get("m").getAsString()); }
				ROSTER.put(w.key, w);
			}
		} catch (Exception ex) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("follower life: the roster didn't read: {}", ex.toString());
		}
		LifeSettings.send();
	}

	static String str(JsonObject o, String k) { return o.has(k) && !o.get(k).isJsonNull() ? o.get(k).getAsString() : null; }
	static void set(JsonObject o, String k, Set<String> out) { if (o.has(k) && o.get(k).isJsonArray()) for (JsonElement e : o.getAsJsonArray(k)) out.add(e.getAsString()); }

	/** the roster followers among the bodies (ClientBodies has the rest) */
	public static void bodies(CompoundTag t) {
		BODIES.clear(); PART.clear();
		for (Tag x : t.getListOrEmpty("b")) {
			if (!(x instanceof CompoundTag c) || c.getStringOr("k", "").isEmpty()) continue;
			int host = c.getIntOr("a", 0);
			int[] parts = c.getIntArray("p").orElse(new int[0]);
			String[] roles = c.getStringOr("r", "").split(",", -1);
			BODIES.put(host, new Body(host, c.getStringOr("k", ""), parts, roles));
			for (int p : parts) PART.put(p, host);
		}
		STATES.keySet().retainAll(BODIES.keySet());
	}

	public static void clear() { BODIES.clear(); PART.clear(); STATES.clear(); Bubbles.clear(); DuelAmbienceClient.clear(); }

	private static double smooth = Double.NaN; private static float rawWas; private static long nanos;
	/**
	 * game time, in ticks with the fraction, running evenly. The owner: "there's a bit of flashing and jitteriness": the server puts the client's clock right once a second, and with a busy server that's three or four ticks at a go, so every
	 * move there is jumped with it. This one goes by real time, and is only leaned on to agree. (pt 0: asked from a tick, not a frame: as of the last frame)
	 */
	static float now(float pt) {
		var mc = Minecraft.getInstance();
		if (mc.level == null) { smooth = Double.NaN; return 0; }
		float raw = (mc.level.getGameTime() % 100000L) + pt;
		if (Double.isNaN(smooth)) { smooth = rawWas = raw; nanos = System.nanoTime(); return raw; }
		if (pt == 0 || raw == rawWas) return Math.abs(raw - smooth) > 12 ? raw : (float) smooth;
		long at = System.nanoTime();
		double gone = Math.min(4, (at - nanos) / 1e6 / Math.max(1, mc.level.tickRateManager().millisecondsPerTick()));
		nanos = at; rawWas = raw;
		double off = raw - (smooth + gone);
		smooth = Math.abs(off) > 12 ? raw : smooth + gone * (1 + Math.max(-0.35, Math.min(0.35, off * 0.06)));
		return (float) smooth;
	}

	static Who who(Body b) { return b == null ? null : ROSTER.get(b.key); }

	/** a line, in chat (the pack's way: Name: "line") */
	static Component chatLine(String name, int col, String text) {
		boolean doing = text.startsWith("(") || text.startsWith("[") || text.startsWith("\"");
		return Component.literal(name + ": ").withStyle(s -> s.withColor(col).withBold(true))
			.append(Component.literal(doing ? text : "\"" + text + "\"").withStyle(s -> s.withColor(0xE8E8E8).withBold(false).withItalic(doing)));
	}

	static List<Integer> hosts() { return new ArrayList<>(BODIES.keySet()); }
}
