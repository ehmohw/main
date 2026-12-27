package net.blackmarket.companion.life;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSystemChatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 3.5t: THE PACK'S OWN LINES, IN THE BUBBLES. The datapack prints what followers say - Name: "words" - in chat (tellraw) or over
 * the hotbar (title actionbar), some 5,000 of them. On its way to a player with the mod, one from a follower who's out near them
 * is taken off there and said by that follower instead (Chatter: in its turn, in its bubble, or wherever your setting puts it).
 * One from somebody who isn't there (sent home, a boss, a shopkeeper) is left as it was.
 */
public final class Quips {
	private Quips() {}

	private static Map<String, String> names;          // (every name the pack calls a follower by -> its key: mod/menu_data.py)

	private static Map<String, String> names() {
		if (names != null) return names;
		Map<String, String> m = new HashMap<>();
		try (var in = Quips.class.getResourceAsStream("/assets/bmcompanion/menu/followers.json")) {
			JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (var e : o.entrySet()) m.put(e.getKey(), e.getValue().getAsJsonObject().get("key").getAsString());
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("the followers' names didn't read: the pack's lines stay in chat", e);
		}
		m.putIfAbsent("Omega", "omega"); m.putIfAbsent("Chef", "chef"); m.putIfAbsent("The Gem", "gem"); m.putIfAbsent("Vexis", "vexis");
		return names = m;
	}

	/** 3.5v, the owner: "Auto-respawn says 'be back in 2 minutes' even when the player has the 45 second respawn unlocked": every faint line
	 *  names two minutes. With Queen Ava's Tide's Haste (phase201: bm.fret 1, 80 s; 2, 45 s), or in the vault (phase101: 45 s), it's put right on its way out */
	public static Packet<?> vault(ServerPlayer p, Packet<?> packet) {
		Component c = packet instanceof ClientboundSystemChatPacket s ? s.content() : packet instanceof ClientboundSetActionBarTextPacket a ? a.text() : null;
		if (c == null || !p.level().getServer().isSameThread()) return packet;
		String t = c.getString();
		if (!t.contains("2 minutes") || !(t.contains("back") || t.contains("return") || t.contains("faint"))) return packet;
		int haste = ChaosGem.score(p.level().getServer(), p, "bm.fret");
		String secs = haste >= 2 || p.level().dimension().identifier().getPath().equals("gutter") ? "45 seconds" : haste == 1 ? "80 seconds" : null;
		if (secs == null) return packet;
		Component n = swap(c, secs);
		return packet instanceof ClientboundSystemChatPacket s ? new ClientboundSystemChatPacket(n, s.overlay()) : new ClientboundSetActionBarTextPacket(n);
	}

	private static net.minecraft.network.chat.MutableComponent swap(Component c, String secs) {
		var m = c.getContents() instanceof net.minecraft.network.chat.contents.PlainTextContents t ? Component.literal(t.text().replace("2 minutes", secs)) : net.minecraft.network.chat.MutableComponent.create(c.getContents());
		m.setStyle(c.getStyle());
		for (Component x : c.getSiblings()) m.append(swap(x, secs));
		return m;
	}

	private static final Map<java.util.UUID, Integer> KEEP_HUSH = new HashMap<>();
	/** Called when a follower falls behind with Keep Up (bm.pwkeep) enabled: suppress "bye!" farewell and send catch-up line. */
	public static void keepLag(ServerPlayer p, net.minecraft.world.entity.Entity e) {
		if (p == null) return;
		KEEP_HUSH.put(p.getUUID(), Life.now + 4);
		if (!(e instanceof TamableAnimal f)) return;
		var ci = Crew.info(f);
		if (ci == null || RoomLife.petLike(ci.key()) || ci.key().equals("chaos") || ci.key().equals("gem")) return;
		String line = ci.key().equals("leo") ? "I'll catch up when you're safe." : "I'll catch up once you're in a safe spot!";
		raw = true;
		try { p.sendSystemMessage(Component.literal(ci.name() + ": " + line).withColor(ci.color())); } finally { raw = false; }
	}
	/** (from QuipMixin) true: said by the follower instead, so not sent */
	public static boolean take(ServerPlayer p, Packet<?> packet) {
		if (raw) return false;
		Component c = packet instanceof ClientboundSystemChatPacket s ? s.content() : packet instanceof ClientboundSetActionBarTextPacket a ? a.text() : null;
		if (c == null || !Roster.ready() || p.level().getServer() == null || !p.level().getServer().isSameThread()) return false;
		if (Rooms.hush(c)) return true;
		String t = c.getString();
		if (Life.now <= KEEP_HUSH.getOrDefault(p.getUUID(), -1)) {
			String low = t.toLowerCase(java.util.Locale.ROOT);
			if (low.contains("bye") || low.contains("heads home") || low.contains("goes home") || low.contains("farewell") || low.contains("fell behind")) return true;
		}
		if (t.contains("In the vault your follower is back on their feet")) return true;             // (said already: vault())
		int i = t.indexOf(": ");
		if (i < 2 || i > 28 || t.length() < i + 3 || !names().containsKey(t.substring(0, i))) return false;
		if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) return false;
		// 3.5u: one message can be a whole exchange (Emma: "Hi Cecil!"  Cecil: "Hehehe...") - each says its own part, in order. If any of
		// them isn't here, it stays where it was
		List<Chatter.Line> out = new ArrayList<>();
		List<String> said = parts(t);
		// (3.6y: none of them's yours, nor the one you've just clicked: whose words they are is only known once the tick's over - see HELD)
		if (!met && said.stream().map(x -> names().get(x.substring(0, x.indexOf(": ")))).noneMatch(k -> own(p, k) != null || asked(p, k) != null)
				&& said.stream().map(x -> names().get(x.substring(0, x.indexOf(": ")))).allMatch(k -> !npc(p, k) && host(p, k) != null)) { HELD.add(new Held(p, packet, t)); return true; }
		for (String part : said) {
			int k = part.indexOf(": ");
			String name = part.substring(0, k), key = names().get(name), line = part.substring(k + 2).trim();
			LivingEntity host = met || npc(p, key) ? null : host(p, key);
			if (host == null) return false;
			if (host instanceof TamableAnimal g && g.getOwner() == p) SPOKEN.computeIfAbsent(t, x -> new HashMap<>()).putIfAbsent(key, g);
			while (line.length() > 2 && line.startsWith("\"") && line.endsWith("\"") && line.indexOf('"', 1) == line.length() - 1) line = line.substring(1, line.length() - 1);
			if (line.isEmpty()) continue;
			if (host instanceof TamableAnimal g && Hearts.greets(g, Roster.of(g))) continue;          // (3.5v: it says its own hello)
			Crew.Info info = Crew.info(host);
			Roster.F r = host instanceof TamableAnimal f ? Roster.of(f) : null;
			out.add(new Chatter.Line(host, key, info != null ? info.name() : name, info != null ? info.color() : 0xFFFFFF, r, line, p, false, Chatter.Kind.PACK, Chatter.patience(Chatter.Kind.PACK)));
		}
		// (3.7f: the pack's idle remarks, heard a few minutes ago, let go by - not if you've just pressed or clicked something, and may be waiting for the answer)
		if (!out.isEmpty() && !net.blackmarket.companion.ui.Ui.justPressed(p) && asked(p, out.get(0).key()) == null && Heard.ago(out.get(0).key(), out.get(0).text()) < 15) return true;
		out.forEach(Chatter::offer);
		return true;
	}

	/** "A: ...  B: ..." -> its speakers' parts (a new one starts at a name the pack calls a follower by, after a gap) */
	private static List<String> parts(String t) {
		List<String> out = new ArrayList<>();
		int from = 0;
		for (int c = t.indexOf(": ", t.indexOf(": ") + 2); c > 0; c = t.indexOf(": ", c + 2)) {
			int at = -1;
			for (String n : names().keySet()) {
				int b = c - n.length();
				if (b > from + 2 && t.startsWith(n, b) && Character.isWhitespace(t.charAt(b - 1)) && ("\".!?)*".indexOf(t.substring(from, b).stripTrailing().charAt(t.substring(from, b).stripTrailing().length() - 1)) >= 0) && (at < 0 || b < at)) at = b;
			}
			if (at < 0) continue;
			out.add(t.substring(from, at).trim());
			from = at;
		}
		out.add(t.substring(from).trim());
		return out;
	}

	/** 3.6t (body/Clicks): the one who's being answered is met in the world, not a follower */
	public static boolean met;

	/** the one you meet in the world is right here (its interaction: bm.leenc for bm.leopet), and lines in that name are as likely theirs: they stay in chat, as they do
	 *  with no follower out */
	private static boolean npc(ServerPlayer p, String key) {
		for (Crew.Info i : Crew.everyone()) if (i.key().equals(key) && i.tag().length() > 5) {
			String t = i.tag().substring(0, 5) + "enc";
			return !p.level().getEntitiesOfClass(net.minecraft.world.entity.Interaction.class, p.getBoundingBox().inflate(24), e -> e.getVehicle() == null && e.entityTags().contains(t)).isEmpty();
		}
		return false;
	}

	/**
	 * 3.6y, the owner: "My friend's Emma said bye when I sent mine home." A line for you alone - her goodbye, "I'm still resting" - comes when yours isn't there (or not any more), and was given to the nearest of
	 * that name, somebody else's. So one that nobody of yours can say waits for the end of the tick: if another player was sent the very same words, and theirs said them, it was theirs you heard, and theirs says
	 * them to you too; if not, it was yours, and it's shown as the pack sent it.
	 */
	private record Held(ServerPlayer p, Packet<?> packet, String text) {}
	private static final List<Held> HELD = new ArrayList<>();
	private static final Map<String, Map<String, LivingEntity>> SPOKEN = new HashMap<>();
	private static boolean raw;

	/** the one p has just clicked, whoever's it is: it answers for itself (body/Mine) */
	private record Asked(TamableAnimal who, int at) {}
	private static final Map<java.util.UUID, Asked> ASKED = new HashMap<>();
	public static void clicked(ServerPlayer p, TamableAnimal f) { ASKED.put(p.getUUID(), new Asked(f, p.level().getServer().getTickCount())); }
	private static LivingEntity asked(ServerPlayer p, String key) {
		Asked a = ASKED.get(p.getUUID());
		if (a == null || p.level().getServer().getTickCount() - a.at > 3 || !a.who.isAlive()) return null;
		Crew.Info i = Crew.info(a.who);
		return i != null && i.key().equals(key) ? a.who : null;
	}

	private static LivingEntity own(ServerPlayer p, String key) { return host(p, key) instanceof TamableAnimal f && f.getOwner() == p ? f : null; }

	static void tick() {
		if (HELD.isEmpty()) { SPOKEN.clear(); return; }
		List<Held> now = new ArrayList<>(HELD); HELD.clear();
		for (Held h : now) {
			if (h.p.hasDisconnected()) continue;
			var by = SPOKEN.get(h.text);
			boolean theirs = by != null && parts(h.text).stream().allMatch(x -> { var w = by.get(names().get(x.substring(0, x.indexOf(": ")))); return w != null && w.isAlive() && w.level() == h.p.level() && w.distanceTo(h.p) <= 40; });
			if (!theirs) { raw = true; try { h.p.connection.send(h.packet); } finally { raw = false; } continue; }
			for (String part : parts(h.text)) {
				int k = part.indexOf(": ");
				String key = names().get(part.substring(0, k)), line = part.substring(k + 2).trim();
				LivingEntity w = by.get(key);
				while (line.length() > 2 && line.startsWith("\"") && line.endsWith("\"") && line.indexOf('"', 1) == line.length() - 1) line = line.substring(1, line.length() - 1);
				Crew.Info info = Crew.info(w);
				if (!line.isEmpty()) Chatter.offer(new Chatter.Line(w, key, info != null ? info.name() : part.substring(0, k), info != null ? info.color() : 0xFFFFFF, w instanceof TamableAnimal f ? Roster.of(f) : null, line, h.p, false, Chatter.Kind.PACK, Chatter.patience(Chatter.Kind.PACK)));
			}
		}
		SPOKEN.clear();
	}

	/** that follower near p: the one p's just clicked, then p's own */
	private static LivingEntity host(ServerPlayer p, String key) {
		LivingEntity best = asked(p, key); double bd = 1e9;
		if (best != null) return best;
		for (TamableAnimal f : p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(40), Followers::isPackFollower)) {
			Crew.Info i = Crew.info(f);
			if (i == null || !i.key().equals(key) || !f.isAlive()) continue;
			double d = f.distanceToSqr(p) + (f.getOwner() == p ? 0 : 1e6);
			if (d < bd) { bd = d; best = f; }
		}
		return best;
	}
}
