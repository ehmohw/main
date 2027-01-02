package net.blackmarket.companion.ui;

import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.life.Bonds;
import net.blackmarket.companion.life.ChaosGem;
import net.blackmarket.companion.life.OwnElite;
import net.blackmarket.companion.life.OwnShadow;
import net.blackmarket.companion.life.Roster;
import net.blackmarket.companion.life.WorldEnd;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 3.5x: THE FOLLOWER DEX, the server's half: what YOU know of each follower.
 * 8.1b: Includes The Vorn Suit (vornsuit / OwnElite), World's End (worldsend), and per-follower
 *       unlocked shiny status ("sh") for the Dex's Shiny preview toggle.
 */
public final class Dex {
	private Dex() {}

	private static final Map<String, String> MET = Map.of("kw", "killerwatt", "don", "donado");

	private record ShinyRule(String unlockObj, String curObj, int lookNum) {}
	private static Map<String, ShinyRule> SHINY_RULES;

	private static Map<String, ShinyRule> shinyRules() {
		if (SHINY_RULES != null) return SHINY_RULES;
		Map<String, ShinyRule> map = new HashMap<>();
		try (var in = Dex.class.getResourceAsStream("/data/bmcompanion/outfits.txt")) {
			if (in != null) {
				try (var br = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
					String line;
					while ((line = br.readLine()) != null) {
						String[] parts = line.split("\\|");
						if (parts.length < 3) continue;
						String who = parts[0].trim();
						String curObj = parts[1].trim();
						for (int i = 2; i < parts.length; i++) {
							String kv = parts[i].trim();
							int eq = kv.indexOf('=');
							if (eq <= 0) continue;
							String nm = kv.substring(eq + 1).trim();
							if (!nm.contains("Shiny")) continue;
							try {
								int num = Integer.parseInt(kv.substring(0, eq).trim());
								String unlockObj = switch (curObj) {
									case "bm.cosd" -> "bm.wud";
									case "bm.cosc" -> "bm.wuc";
									case "bm.cosz" -> "bm.wuz";
									default -> "bm.wu" + who;
								};
								map.put(who, new ShinyRule(unlockObj, curObj, num));
							} catch (NumberFormatException ignored) {}
						}
					}
				}
			}
		} catch (Exception ignored) {}
		SHINY_RULES = map;
		return map;
	}

	/** Whether this follower key has a datapack shiny rule. */
	public static boolean hasShinyRule(String k) {
		return shinyRules().containsKey(k);
	}

	/** Whether this player has unlocked this follower's shiny skin. */
	public static boolean hasShiny(MinecraftServer s, ServerPlayer p, String k) {
		if ("chaos".equals(k)) return Pack.score(s, p, "bm.cx_shiny_own") >= 1 || Pack.score(s, p, "bm.cx_shiny") >= 1;
		if ("shadow".equals(k)) return OwnShadow.hasShiny(p);
		if ("worldsend".equals(k)) return WorldEnd.hasShiny(p);
		if (net.blackmarket.companion.life.CeruleanMaw.KEY.equals(k)) return net.blackmarket.companion.life.CeruleanMaw.hasShiny(p);
		if (net.blackmarket.companion.life.StarMage.KEY.equals(k)) return net.blackmarket.companion.life.StarMage.hasShiny(p);
		if (net.blackmarket.companion.life.Pipshark.KEY.equals(k)) return net.blackmarket.companion.life.Pipshark.hasShiny(p);
		if (net.blackmarket.companion.life.Chubby.KEY.equals(k)) return net.blackmarket.companion.life.Chubby.hasShiny(p);
		if (net.blackmarket.companion.life.GentleCreeper.KEY.equals(k)) return net.blackmarket.companion.life.GentleCreeper.hasShiny(p);
		if (net.blackmarket.companion.life.MythicPack.BY_KEY.containsKey(k)) return net.blackmarket.companion.life.MythicPack.hasShiny(p, k);
		ShinyRule rule = shinyRules().get(k);
		if (rule == null) return false;
		int bits = Pack.score(s, p, rule.unlockObj);
		if (bits > 0 && rule.lookNum >= 0 && rule.lookNum < 31 && ((bits >> rule.lookNum) & 1) == 1) return true;
		return Pack.score(s, p, rule.curObj) == rule.lookNum;
	}

	public static void open(MinecraftServer s, ServerPlayer p) {
		Set<String> out = new HashSet<>();
		for (var f : Crew.mine(p, 64)) out.add(Crew.info(f).key());
		if (OwnElite.out(p)) out.add(OwnElite.KEY);
		if (WorldEnd.isOut(p)) out.add(WorldEnd.KEY);
		if (net.blackmarket.companion.life.CeruleanMaw.isOut(p)) out.add(net.blackmarket.companion.life.CeruleanMaw.KEY);
		if (net.blackmarket.companion.life.StarMage.isOut(p)) out.add(net.blackmarket.companion.life.StarMage.KEY);
		if (net.blackmarket.companion.life.Pipshark.isOut(p)) out.add(net.blackmarket.companion.life.Pipshark.KEY);
		if (net.blackmarket.companion.life.Chubby.isOut(p)) out.add(net.blackmarket.companion.life.Chubby.KEY);
		if (net.blackmarket.companion.life.GentleCreeper.isOut(p)) out.add(net.blackmarket.companion.life.GentleCreeper.KEY);
		for (var mps : net.blackmarket.companion.life.MythicPack.ALL) if (net.blackmarket.companion.life.MythicPack.isOut(p, mps.key())) out.add(mps.key());
		long day = s.overworld().getDefaultClockTime() / 24000L;
		ListTag l = new ListTag();
		for (Crew.Info i : Crew.everyone()) {
			String k = i.key();
			CompoundTag c = new CompoundTag();
			Bonds.Memo m = Bonds.peek(p.getUUID(), k);
			c.putString("k", k);
			var a = s.getAdvancements().get(Identifier.fromNamespaceAndPath("bm", "met/" + MET.getOrDefault(k, k)));
			boolean met = out.contains(k) || (k.equals("chaos") ? ChaosGem.owns(p)
				: k.equals("shadow") ? OwnShadow.owns(p)
				: k.equals("worldsend") ? WorldEnd.owns(p)
				: k.equals(net.blackmarket.companion.life.CeruleanMaw.KEY) ? net.blackmarket.companion.life.CeruleanMaw.owns(p)
				: k.equals(net.blackmarket.companion.life.StarMage.KEY) ? net.blackmarket.companion.life.StarMage.owns(p)
			: k.equals(net.blackmarket.companion.life.Pipshark.KEY) ? net.blackmarket.companion.life.Pipshark.owns(p)
			: k.equals(net.blackmarket.companion.life.Chubby.KEY) ? net.blackmarket.companion.life.Chubby.owns(p)
			: k.equals(net.blackmarket.companion.life.GentleCreeper.KEY) ? net.blackmarket.companion.life.GentleCreeper.owns(p)
			: net.blackmarket.companion.life.MythicPack.BY_KEY.containsKey(k) ? net.blackmarket.companion.life.MythicPack.owns(p, k)
				: k.equals("vornsuit") ? OwnElite.owns(p)
				: a != null && p.getAdvancements().getOrStartProgress(a).isDone());
			c.putBoolean("met", met);
			if (met) {
				int pts = m == null ? 0 : m.pts, hn = Math.max(0, Pack.score(s, p, "bm.hn_" + k)) % 1000, lo = Math.min(hn / 100, Math.min(hn / 10 % 10, hn % 10));
				c.putBoolean("out", out.contains(k));
				c.putBoolean("sh", hasShiny(s, p, k));
				c.putInt("lv", Roster.bondLevel(pts)); c.putInt("max", Roster.bondMaxLevel()); c.putFloat("pr", Roster.bondProgress(pts)); c.putString("bn", Roster.bondName(pts));
				c.putInt("hon", net.blackmarket.companion.Rarity.isElevated(k) ? net.blackmarket.companion.Rarity.innateTier(k) : (lo >= 5 ? 3 : lo >= 4 ? 2 : lo >= 2 ? 1 : 0));
				if (m != null) {
					if (m.met >= 0 || m.metGameDay >= 0 || m.minutesTogether > 0 || m.pts > 0) c.putInt("days", Bonds.daysTogether(s, m));
					c.putInt("pets", m.pets); c.putInt("places", m.places.size()); c.putInt("wishes", m.wishes); c.putBoolean("kin", m.kindred);
					String fav = net.blackmarket.companion.life.Hearts.favourite(k);
					if (m.foundFavFood && fav != null) c.putString("fav", fav);
				}
				int code = net.blackmarket.companion.life.Hearts.code(k);
				if (out.contains(k) && code > 0) c.putInt("mind", code);
			}
			l.add(c);
		}
		CompoundTag t = new CompoundTag();
		t.putString("screen", "dex");
		t.put("f", l);
		Ui.send(p, t);
	}

	/** (life/Rooms) p has met this one */
	public static boolean met(ServerPlayer p, String k) {
		var a = p.level().getServer().getAdvancements().get(Identifier.fromNamespaceAndPath("bm", "met/" + MET.getOrDefault(k, k)));
		if (a != null && p.getAdvancements().getOrStartProgress(a).isDone()) return true;
		for (var f : Crew.mine(p, 64)) if (Crew.info(f) != null && Crew.info(f).key().equals(k)) return true;
		boolean mine = k.equals("chaos") ? ChaosGem.owns(p)
			: k.equals("shadow") ? OwnShadow.owns(p)
			: k.equals("worldsend") ? WorldEnd.owns(p)
			: k.equals(net.blackmarket.companion.life.CeruleanMaw.KEY) ? net.blackmarket.companion.life.CeruleanMaw.owns(p)
			: k.equals(net.blackmarket.companion.life.StarMage.KEY) ? net.blackmarket.companion.life.StarMage.owns(p)
			: k.equals(net.blackmarket.companion.life.Pipshark.KEY) ? net.blackmarket.companion.life.Pipshark.owns(p)
			: k.equals(net.blackmarket.companion.life.Chubby.KEY) ? net.blackmarket.companion.life.Chubby.owns(p)
			: k.equals(net.blackmarket.companion.life.GentleCreeper.KEY) ? net.blackmarket.companion.life.GentleCreeper.owns(p)
			: net.blackmarket.companion.life.MythicPack.BY_KEY.containsKey(k) ? net.blackmarket.companion.life.MythicPack.owns(p, k)
			: k.equals("vornsuit") ? OwnElite.owns(p)
			: Crew.everyone().stream().anyMatch(i -> i.key().equals(k) && net.blackmarket.companion.body.Keep.on(p, i.tag()));
		if (mine && a != null) for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) p.getAdvancements().award(a, c);
		return mine;
	}
}
