package net.blackmarket.companion.life;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.4a: A FOLLOWER SPEAKS. A modded player near it is sent the line ({screen:"say", a: its host, k: who, t: the line}) and their
 * client shows it as they've chosen (life/ClientLife: a speech bubble over its head with its voice blips, or in chat, or both -
 * each on or off, a setting on that computer). An owner without the mod gets it in chat, as the pack's own quips come.
 */
public final class Speech {
	private Speech() {}

	static final double HEAR = 24;

	/** one of a follower's lines for a moment (never the one it said last), filled in; null if it has none */
	public static String pick(Roster.F r, String moment, Map<String, String> fill) {
		List<String> l = r.lines.get(moment);
		if (l == null || l.isEmpty()) return null;
		String last = LAST.get(r.key + "/" + moment);
		String t = l.get(ThreadLocalRandom.current().nextInt(l.size()));
		if (l.size() > 1 && t.equals(last)) t = l.get((l.indexOf(t) + 1) % l.size());
		LAST.put(r.key + "/" + moment, t);
		return fill(t, fill);
	}

	private static final Map<String, String> LAST = new java.util.HashMap<>();

	public static String fill(String t, Map<String, String> fill) {
		if (fill != null) for (var e : fill.entrySet()) t = t.replace("{" + e.getKey() + "}", e.getValue());
		return t;
	}

	/** host says text (to everyone near; the owner in chat if they haven't the mod) */
	public static void say(Entity host, Roster.F r, String text, ServerPlayer owner) {
		if (text == null || text.isBlank() || host.level().getServer() == null) return;
		CompoundTag t = new CompoundTag();
		t.putString("screen", "say");
		t.putInt("a", host.getId());
		t.putString("k", r.key);
		t.putString("t", text);
		Mouths.start(host, r, text);
		boolean ownerTold = false;
		for (ServerPlayer p : host.level().getServer().getPlayerList().getPlayers()) {
			if (p.level() != host.level() || p.distanceTo(host) > HEAR) continue;
			if (ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) { ServerPlayNetworking.send(p, new BmPayload.ToClient(t)); if (p == owner) ownerTold = true; }
		}
		if (owner != null && !ownerTold && owner.distanceTo(host) <= HEAR * 2) owner.sendSystemMessage(chat(r, text));
	}

	/** the line as the pack writes its quips: Name: "line" (a doing, in brackets, as it is) */
	public static Component chat(Roster.F r, String text) {
		boolean act = text.startsWith("(") || text.startsWith("[") || text.startsWith("\"");
		var name = Component.literal(r.name + (act && text.startsWith("(") ? " " : ": ")).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(r.col)).withBold(true));
		var line = Component.literal(act ? text : "\"" + text + "\"").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(lighter(r.col))));
		return Component.empty().append(name).append(line);
	}

	static int lighter(int c) {
		int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
		return ((r + (255 - r) / 2) << 16) | ((g + (255 - g) / 2) << 8) | (b + (255 - b) / 2);
	}
}
