package net.blackmarket.companion.ui;

import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.life.Bonds;
import net.blackmarket.companion.life.ChaosGem;
import net.blackmarket.companion.life.Roster;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * 3.5x: THE FOLLOWER DEX, the server's half: what YOU know of each follower. The owner: "I'd prefer if, using the mod, we actually turned the
 * 3D follower gallery into a menu with the models built in that way (like a 3d Pokedex concept)". Everybody's look and words are in the jar
 * (mod/dex_data.py); this says who you've met (the pack's own bm:met/<who> advancements), how close you are, and who's out.
 */
public final class Dex {
	private Dex() {}

	private static final Map<String, String> MET = Map.of("kw", "killerwatt", "don", "donado");

	public static void open(MinecraftServer s, ServerPlayer p) {
		Set<String> out = new HashSet<>();
		for (var f : Crew.mine(p, 64)) out.add(Crew.info(f).key());
		long day = s.overworld().getDefaultClockTime() / 24000L;
		ListTag l = new ListTag();
		for (Crew.Info i : Crew.everyone()) {
			String k = i.key();
			CompoundTag c = new CompoundTag();
			Bonds.Memo m = Bonds.peek(p.getUUID(), k);
			c.putString("k", k);
			var a = s.getAdvancements().get(Identifier.fromNamespaceAndPath("bm", "met/" + MET.getOrDefault(k, k)));
			boolean met = out.contains(k) || (k.equals("chaos") ? ChaosGem.owns(p) : k.equals("shadow") ? net.blackmarket.companion.life.OwnShadow.owns(p) : k.equals("worldsend") ? net.blackmarket.companion.life.WorldEnd.owns(p) : a != null && p.getAdvancements().getOrStartProgress(a).isDone());
			c.putBoolean("met", met);
			if (met) {
				int pts = m == null ? 0 : m.pts, hn = Math.max(0, Pack.score(s, p, "bm.hn_" + k)) % 1000, lo = Math.min(hn / 100, Math.min(hn / 10 % 10, hn % 10));
				c.putBoolean("out", out.contains(k));
				c.putInt("lv", Roster.bondLevel(pts)); c.putInt("max", Roster.bondMaxLevel()); c.putFloat("pr", Roster.bondProgress(pts)); c.putString("bn", Roster.bondName(pts));
				c.putInt("hon", lo >= 5 ? 3 : lo >= 4 ? 2 : lo >= 2 ? 1 : 0);
				if (m != null) {
					if (m.met >= 0) c.putInt("days", (int) Math.max(1, day - m.met + 1));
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
		// (5.8, the owner: "Mod keeps telling me I haven't met the Gem of Chaos yet and I can't set his room... But he's on my wheel": yours by any other sign of it is met, and it's written down)
		boolean mine = k.equals("chaos") ? net.blackmarket.companion.life.ChaosGem.owns(p) : k.equals("shadow") ? net.blackmarket.companion.life.OwnShadow.owns(p) : k.equals("worldsend") ? net.blackmarket.companion.life.WorldEnd.owns(p) : Crew.everyone().stream().anyMatch(i -> i.key().equals(k) && net.blackmarket.companion.body.Keep.on(p, i.tag()));
		if (mine && a != null) for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) p.getAdvancements().award(a, c);
		if (mine) return true;
		return false;
	}
}
