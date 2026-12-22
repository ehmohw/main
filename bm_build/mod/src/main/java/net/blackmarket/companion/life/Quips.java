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

	/** (from QuipMixin) true: said by the follower instead, so not sent */
	public static boolean take(ServerPlayer p, Packet<?> packet) {
		Component c = packet instanceof ClientboundSystemChatPacket s ? s.content() : packet instanceof ClientboundSetActionBarTextPacket a ? a.text() : null;
		if (c == null || !Roster.ready() || p.level().getServer() == null || !p.level().getServer().isSameThread()) return false;
		String t = c.getString();
		int i = t.indexOf(": ");
		if (i < 2 || i > 28 || t.length() < i + 3) return false;
		String key = names().get(t.substring(0, i));
		if (key == null || !ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) return false;
		LivingEntity host = host(p, key);
		if (host == null) return false;
		String line = t.substring(i + 2).trim();
		while (line.length() > 2 && line.startsWith("\"") && line.endsWith("\"") && line.indexOf('"', 1) == line.length() - 1) line = line.substring(1, line.length() - 1);
		if (line.isEmpty()) return false;
		Crew.Info info = Crew.info(host);
		Roster.F r = host instanceof TamableAnimal f ? Roster.of(f) : null;
		Chatter.offer(new Chatter.Line(host, key, info != null ? info.name() : t.substring(0, i), info != null ? info.color() : 0xFFFFFF, r, line, p, false,
			Chatter.Kind.PACK, Chatter.patience(Chatter.Kind.PACK)));
		return true;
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
