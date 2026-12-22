package net.blackmarket.companion.life;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.6f: YOUR NEW DRIP. The owner: "If you equip new armor, followers may comment ... if the new armor is better ... 'Nice upgrade!' If it's worse ... 'Your
 * other set was better, wasn't it?' If you had no armor prior ... If you're removing your armor, they may compliment your natural appearance or express
 * concern ... contingent on the environment." One word, once you've finished dressing (3 seconds after the last piece), against what you had on before you
 * started. Wings for a breastplate aren't "worse": nothing's said. Lines: sightsee.txt, g.*
 */
final class Gear {
	private Gear() {}

	private static final EquipmentSlot[] WORN = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };
	private record Look(String what, int pieces, double worth, boolean wings) {}
	private static final class At { Look settled, now; int changed, said = -100000; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	static void stopping() { PLAYERS.clear(); }

	private static Look look(ServerPlayer p) {
		StringBuilder w = new StringBuilder(); int n = 0; double v = 0; boolean wings = false;
		for (EquipmentSlot s : WORN) {
			ItemStack st = p.getItemBySlot(s);
			w.append(st.isEmpty() ? "-" : st.getItem() + "/" + st.getOrDefault(DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.EMPTY).copyTag().getStringOr("bm", "") + ";");
			if (st.isEmpty()) continue;
			var m = st.get(DataComponents.ATTRIBUTE_MODIFIERS);
			double a = m == null ? 0 : m.compute(Attributes.ARMOR, 0, s) + m.compute(Attributes.ARMOR_TOUGHNESS, 0, s) + m.compute(Attributes.MAX_HEALTH, 0, s) / 2;
			if (s == EquipmentSlot.CHEST && st.has(DataComponents.GLIDER)) wings = true;
			if (a <= 0) continue;                                     // (a carved pumpkin or a mob's head isn't armour)
			n++; v += a;
			var e = st.get(DataComponents.ENCHANTMENTS);
			if (e != null) v += Math.min(4, e.size()) * 0.75;
		}
		return new Look(w.toString(), n, v, wings);
	}

	/** (Life, once a second) */
	static void tick(ServerLevel l, ServerPlayer p, List<Life.S> crew, boolean fight) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		Look k = look(p);
		if (a.settled == null) { a.settled = a.now = k; return; }
		if (!k.what.equals(a.now.what)) { a.now = k; a.changed = Life.now; return; }
		if (k.what.equals(a.settled.what) || Life.now - a.changed < 60 || fight) return;
		Look was = a.settled;
		a.settled = k;
		if (Life.now - a.said < 600 || crew.isEmpty() || Dress.speaks(p)) return;           // (3.6k: a set or a crown of the pack's has its own words)
		boolean on = false;                                             // (did anything go ON, or only off?)
		String[] x = was.what.split(";"), y = k.what.split(";");
		on = k.pieces >= was.pieces || !k.what.replace("-", "").isEmpty() && k.pieces > 0 && x.length != 0 && !contains(was.what, y);
		String key;
		if (k.pieces == 0) { if (was.pieces == 0 || k.wings) return; key = grim(l, p) ? "g.cold" : "g.bare"; }
		else if (was.pieces == 0) key = "g.first";
		else if (k.wings != was.wings) return;
		else if (k.worth - was.worth >= 2) key = "g.up";
		else if (was.worth - k.worth >= 2) { if (!on) { if (!grim(l, p)) return; key = "g.cold"; } else key = "g.down"; }
		else key = "g.same";
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : crew) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 16 && Dangers.has(st.r.key, key)) can.add(st);
		Life.S st = Life.pick(can);
		if (st == null) return;
		String face = switch (key) { case "g.up", "g.first", "g.bare" -> "happy"; case "g.cold" -> "worried"; case "g.down" -> "deadpan"; default -> "smile"; };
		if (Words.say(p, st.f, Dangers.word(st.r.key, key), Chatter.Kind.ANSWER, face, key.equals("g.up") ? "cheer" : key.equals("g.down") ? "tilt" : key.equals("g.cold") ? "shake" : "nod")) { a.said = Life.now; st.lookId = p.getId(); st.lookUntil = Life.now + 80; }
	}

	/** has it every piece of these? (then nothing new went on) */
	private static boolean contains(String was, String[] now) { for (String s : now) if (!s.replace("-", "").isEmpty() && !was.contains(s.replace("-", ""))) return false; return true; }

	/** somewhere you'd want it on: the Nether, the End, the dark, the night outdoors */
	private static boolean grim(ServerLevel l, ServerPlayer p) {
		if (l.dimension() != Level.OVERWORLD) return l.dimension() == Level.NETHER || l.dimension() == Level.END;
		int light = l.getMaxLocalRawBrightness(p.blockPosition());
		return l.isDarkOutside() && l.canSeeSky(p.blockPosition().above()) && l.getBrightness(net.minecraft.world.level.LightLayer.BLOCK, p.blockPosition()) < 8 || light < 6;
	}
}
