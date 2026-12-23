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

	/** (from QuipMixin) true: said by the follower instead, so not sent */
	public static boolean take(ServerPlayer p, Packet<?> packet) {
		Component c = packet instanceof ClientboundSystemChatPacket s ? s.content() : packet instanceof ClientboundSetActionBarTextPacket a ? a.text() : null;
		if (c == null || !Roster.ready() || p.level().getServer() == null || !p.level().getServer().isSameThread()) return false;
		if (Rooms.hush(c)) return true;
		String t = c.getString();
		if (t.contains("In the vault your follower is back on their feet")) return true;             // (said already: vault())
		int i = t.indexOf(": ");
		if (i < 2 || i > 28 || t.length() < i + 3 || !names().containsKey(t.substring(0, i))) return false;
		if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) return false;
		// 3.5u: one message can be a whole exchange (Emma: "Hi Cecil!"  Cecil: "Hehehe...") - each says its own part, in order. If any of
		// them isn't here, it stays where it was
		List<Chatter.Line> out = new ArrayList<>();
		for (String part : parts(t)) {
			int k = part.indexOf(": ");
			String name = part.substring(0, k), key = names().get(name), line = part.substring(k + 2).trim();
			LivingEntity host = met || npc(p, key) ? null : host(p, key);
			if (host == null) return false;
			while (line.length() > 2 && line.startsWith("\"") && line.endsWith("\"") && line.indexOf('"', 1) == line.length() - 1) line = line.substring(1, line.length() - 1);
			if (line.isEmpty()) continue;
			if (host instanceof TamableAnimal g && Hearts.greets(g, Roster.of(g))) continue;          // (3.5v: it says its own hello)
			Crew.Info info = Crew.info(host);
			Roster.F r = host instanceof TamableAnimal f ? Roster.of(f) : null;
			out.add(new Chatter.Line(host, key, info != null ? info.name() : name, info != null ? info.color() : 0xFFFFFF, r, line, p, false, Chatter.Kind.PACK, Chatter.patience(Chatter.Kind.PACK)));
		}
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

	/** that follower near p: p's own first */
	private static LivingEntity host(ServerPlayer p, String key) {
		LivingEntity best = null; double bd = 1e9;
		for (TamableAnimal f : p.level().getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(40), Followers::isPackFollower)) {
			Crew.Info i = Crew.info(f);
			if (i == null || !i.key().equals(key) || !f.isAlive()) continue;
			double d = f.distanceToSqr(p) + (f.getOwner() == p ? 0 : 1e6);
			if (d < bd) { bd = d; best = f; }
		}
		return best;
	}
}
