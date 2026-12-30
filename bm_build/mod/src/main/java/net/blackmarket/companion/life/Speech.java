package net.blackmarket.companion.life;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Pattern;

/**
 * 3.4a: A FOLLOWER SPEAKS. A modded player near it is sent the line ({screen:"say", a: its host, k: who, t: the line}) and their
 * client shows it as they've chosen (life/ClientLife: a speech bubble over its head with its voice blips, or in chat, or both -
 * each on or off, a setting on that computer). An owner without the mod gets it in chat, as the pack's own quips come.
 */
public final class Speech {
	private Speech() {}

	static final double HEAR = 24;

	/** 3.5r: Whole-word proper-name matchers so followers never speak about another follower as if they're present when they aren't out! */
	private static final Map<String, Pattern> FOLLOWER_REFS = Map.ofEntries(
		Map.entry("emma", Pattern.compile("\\bEmma\\b")), Map.entry("emerson", Pattern.compile("\\bEmerson\\b")), Map.entry("axel", Pattern.compile("\\bAxel\\b")), Map.entry("aristo", Pattern.compile("\\bAristocratus\\b|\\bAris\\b")), Map.entry("fract", Pattern.compile("\\bFractured Light\\b")), Map.entry("galax", Pattern.compile("\\bGalax-Wee\\b")), Map.entry("vivi", Pattern.compile("\\bVivienne\\b|\\bViv\\b")), Map.entry("allie", Pattern.compile("\\bAllie\\b")), Map.entry("zib", Pattern.compile("\\bZib\\b")), Map.entry("steve", Pattern.compile("\\bSteve\\b")), Map.entry("axiom", Pattern.compile("\\bAxiom\\b")), Map.entry("gameboy", Pattern.compile("\\bGameBoy\\b")),
		Map.entry("leo", Pattern.compile("\\bLeo\\b")),
		Map.entry("cecil", Pattern.compile("\\bCecil\\b")),
		Map.entry("celi", Pattern.compile("\\bCeli\\b")),
		Map.entry("bender", Pattern.compile("\\b(?:Bender|Bendy)\\b")),
		Map.entry("apo", Pattern.compile("\\bApophiss\\b")),
		Map.entry("tul", Pattern.compile("\\bTullius\\b")),
		Map.entry("fishy", Pattern.compile("\\bFishy\\b")),
		Map.entry("pistachio", Pattern.compile("\\bPistachio\\b")),
		Map.entry("omega", Pattern.compile("\\bOmega\\b(?!\\s+Island)")),
		Map.entry("ashur", Pattern.compile("\\bAshur\\b")),
		Map.entry("ava", Pattern.compile("\\bAva\\b")),
		Map.entry("pearlq", Pattern.compile("\\bPearl\\b")),
		Map.entry("bloo", Pattern.compile("\\bBloo\\b")),
		Map.entry("bones", Pattern.compile("\\bBones\\b")),
		Map.entry("capshun", Pattern.compile("\\bCapshun\\b")),
		Map.entry("kettle", Pattern.compile("\\bKettle\\b")),
		Map.entry("henry", Pattern.compile("\\bHenry\\b")),
		Map.entry("nia", Pattern.compile("\\bNia\\b")),
		Map.entry("kw", Pattern.compile("\\bKillerWatt\\b")),
		Map.entry("demo", Pattern.compile("\\bDemocratus\\b")),
		Map.entry("dennis", Pattern.compile("\\bDennis\\b")),
		Map.entry("chef", Pattern.compile("\\bChef\\b")),
		Map.entry("neighbor", Pattern.compile("\\bNeighbor\\b")),
		Map.entry("lightbringer", Pattern.compile("\\bLightbringer\\b")),
		Map.entry("sovereign", Pattern.compile("\\bSovereign\\b")),
		Map.entry("keeper", Pattern.compile("\\bKeeper\\b")),
		Map.entry("glitch", Pattern.compile("\\bGlitch\\b")),
		Map.entry("gdoodle", Pattern.compile("\\bGolden Doodle\\b")),
		Map.entry("gem", Pattern.compile("\\b(?:The|the) Gem\\b"))
	);

	private static boolean mentionsAbsentFollower(String speakerKey, String rawLine, Set<String> active) {
		if (active == null) return false;
		for (var e : FOLLOWER_REFS.entrySet()) {
			String refKey = e.getKey();
			if (refKey.equals(speakerKey) || active.contains(refKey)) continue;
			if (e.getValue().matcher(rawLine).find()) return true;
		}
		return false;
	}

	/** one of a follower's lines for a moment (never the one it said last), filled in; null if it has none */
	public static String pick(Roster.F r, String moment, Map<String, String> fill) {
		return pick(r, moment, fill, null);
	}

	/** 3.5r: Same as pick(), skipping any line that references another follower who is not currently active on the field */
	public static String pick(Roster.F r, String moment, Map<String, String> fill, Set<String> active) {
		List<String> l = r.lines.get(moment);
		if (l == null || l.isEmpty()) return null;
		List<String> pool = l;
		if (active != null && !"hello".equals(moment)) {
			List<String> ok = new ArrayList<>(l.size());
			for (String s : l) if (!mentionsAbsentFollower(r.key, s, active)) ok.add(s);
			if (ok.isEmpty()) return null;
			pool = ok;
		}
		pool = pool.stream().filter(s -> !s.equals("Needs salt.") && !s.startsWith("Needs salt. ")).toList();        // (3.5v: Celi's, out of nowhere; it's in her food talk now)
		if (fill != null && fill.containsKey("fed")) pool = pool.stream().filter(s -> !HUNGRY.matcher(s).find()).toList();
		if (pool.isEmpty()) return null;
		return fill(Heard.pick(r.key, pool), fill);
	}

	/** 3.5v, the owner: "Followers can sometimes ask for food even after they'd been fed for the day" */
	private static final Pattern HUNGRY = Pattern.compile("(?i)hungry|starv|peckish|snack|fish time|feed me|your pocket|dinner|supper|lunch|treat\\b|something to eat|smell(s|ed)? (that|food)");
	private static final Map<String, String> LAST = new java.util.HashMap<>();

	public static String fill(String t, Map<String, String> fill) {
		if (fill != null) for (var e : fill.entrySet()) t = t.replace("{" + e.getKey() + "}", e.getValue());
		return t;
	}

	/** host says text, in its turn (Chatter); false if it isn't the moment */
	public static boolean say(Entity host, Roster.F r, String text, ServerPlayer owner, Chatter.Kind kind) {
		if (text == null || host.level().getServer() == null) return false;
		return Chatter.offer(new Chatter.Line(host, r.key, r.key.equals("steve") && owner != null ? Steve.known(owner.getStringUUID()) : r.name, r.col, r, text, owner, true, kind, Chatter.patience(kind)));
	}

	/** a follower with no life of its own yet (not on the roster) says text */
	public static boolean say(Entity host, String key, String name, int col, String text, ServerPlayer owner, Chatter.Kind kind) {
		return Chatter.offer(new Chatter.Line(host, key, name, col, null, text, owner, true, kind, Chatter.patience(kind)));
	}

	/** its turn: to everyone near (or, a line of the pack's, to the one it was for); the owner in chat if they haven't the mod */
	static void deliver(Chatter.Line l) {
		Entity host = l.host();
		if (host.level().getServer() == null) return;
		boolean quiet = Perils.hush(host);                                       // (3.6g: the Deep Dark listens)
		String text = quiet ? Perils.whisper(l.text()) : l.text();
		CompoundTag t = new CompoundTag();
		if (quiet) t.putBoolean("q", true);
		t.putString("screen", "say");
		t.putInt("a", host.getId());
		t.putString("k", l.key()); t.putString("n", l.name()); t.putInt("c", l.col());
		t.putString("t", text);
		if (l.r() != null) Mouths.start(host, l.r(), l.text());
		if (l.key().equals("gem") && host instanceof net.minecraft.world.entity.TamableAnimal gemTa) GemDraw.onChatter(gemTa, l.text());
		boolean ownerTold = false;
		for (ServerPlayer p : host.level().getServer().getPlayerList().getPlayers()) {
			if (!l.everyone() && p != l.to()) continue;
			if (p.level() != host.level() || l.everyone() && p.distanceTo(host) > HEAR) continue;
			if (ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) { ServerPlayNetworking.send(p, new BmPayload.ToClient(t)); if (p == l.to()) ownerTold = true; }
		}
		if (l.to() != null && !ownerTold && l.to().distanceTo(host) <= HEAR * 2) l.to().sendSystemMessage(chat(l.name(), l.col(), text));
	}

	/** 3.5t: a small note under what it's saying ("+7 bond"), not another line over the hotbar */
	public static void note(ServerPlayer p, Entity host, Component text) {
		if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) { p.sendOverlayMessage(text); return; }
		CompoundTag t = new CompoundTag();
		t.putString("screen", "saynote");
		t.putInt("a", host.getId());
		t.putString("t", text.getString());
		var col = text.getStyle().getColor();
		t.putInt("c", col == null ? 0xFFFFFF : col.getValue());
		ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
	}

	/** the line as the pack writes its quips: Name: "line" (a doing, in brackets, as it is) */
	public static Component chat(String who, int col, String text) {
		boolean act = text.startsWith("(") || text.startsWith("[") || text.startsWith("\"");
		var name = Component.literal(who + (act && text.startsWith("(") ? " " : ": ")).withStyle(Style.EMPTY.withColor(TextColor.fromRgb(col)).withBold(true));
		var line = Component.literal(act ? text : "\"" + text + "\"").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(lighter(col))));
		return Component.empty().append(name).append(line);
	}

	static int lighter(int c) {
		int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
		return ((r + (255 - r) / 2) << 16) | ((g + (255 - g) / 2) << 8) | (b + (255 - b) / 2);
	}
}
