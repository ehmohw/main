package net.blackmarket.companion.life;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import net.blackmarket.companion.body.Crew;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * 6.7: WHO COMES FIRST. The owner: "Rearrange default pack order with the most prominent followers at the top (Emma, Leo, Cecil, Celi, the Royals- basically anyone with art references + a few key characters like Aristocratus and Emerson)". Only for showing: what saves a follower by its number (the Partner Wheel) goes on as it was.
 * Whoever isn't named here comes after, as the pack has them. When each was met is off its own advancement (bm:met/<who>), to the second.
 */
public final class Dexes {
	private Dexes() {}
	private static final List<String> FIRST = List.of("emma", "leo", "cecil", "celi", "ava", "pearlq", "emerson", "aristo", "demo", "gem", "chaos", "fract", "galax", "omega", "apo", "kw", "sovereign", "lightbringer", "ashur", "keeper", "tul", "vexis", "axel", "axiom", "vivi", "allie", "steve", "zib", "fishy", "pearl", "dennis", "pistachio", "neighbor", "chef", "kettle", "bloo", "gameboy", "patch", "glitch", "gdoodle", "bender", "capshun", "henry", "nia", "bones");
	public static List<String> keys() { var l = new LinkedHashSet<>(FIRST); for (Crew.Info i : Crew.everyone()) l.add(i.key()); return new ArrayList<>(l); }
	private static String name(String k) { if (k.equals("chaos")) return "The Gem of Chaos"; for (Crew.Info i : Crew.everyone()) if (i.key().equals(k)) return i.name(); return Roster.get(k) != null ? Roster.get(k).name : k; }
	public static void order(ServerPlayer p, CompoundTag t) {
		ListTag l = new ListTag(); CompoundTag met = new CompoundTag(); var adv = p.level().getServer().getAdvancements();
		for (String k : keys()) {
			String n = name(k); l.add(StringTag.valueOf(n)); long when = Long.MAX_VALUE; var a = adv.get(Identifier.fromNamespaceAndPath("bm", "met/" + (k.equals("kw") ? "killerwatt" : k.equals("don") ? "donado" : k)));
			if (a != null) { var q = p.getAdvancements().getOrStartProgress(a); if (q.getFirstProgressDate() != null) when = q.getFirstProgressDate().toEpochMilli(); }
			if (when == Long.MAX_VALUE && Bonds.peek(p.getUUID(), k) instanceof Bonds.Memo m && m.met >= 0) when = Long.MAX_VALUE / 2 + m.met;                  // (no word of when: by the world's day, after all those there's word of)
			met.putLong(n, when);
		}
		t.put("order", l); t.put("met", met);
	}
}
