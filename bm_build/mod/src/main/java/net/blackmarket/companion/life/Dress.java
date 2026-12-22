package net.blackmarket.companion.life;

import net.blackmarket.companion.gear.Kit;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.6k: THE PACK'S OWN GEAR. The owner: "have followers react to certain custom sets and weapons (like Mario set, Apophiss crown & unbound crown, the fake crown,
 * killerwatt's tendrils, etc) only when they get equipped." A set, when its last piece goes on; a crown or a pair of tendrils, when it's put on; a weapon, when it
 * comes to hand (and stays there a second or two: scrolling past isn't picking it up). Each thing is remarked on once in twenty minutes, by somebody with something
 * to say of it (gear.txt) - or, of anything else that's legendary, by anyone (x.gear in trance.txt).
 */
final class Dress {
	private Dress() {}

	private static final Map<String, Map<String, List<String>>> SAYS = new HashMap<>();
	private static final Map<String, String> THING = new HashMap<>();
	private static final Set<String> RARE = Set.of("black_crown", "hollow_crown", "crown_of_the_deep", "admiral_crown", "dread_visage", "unbound_helm", "archmage_staff", "sov_edge", "conq_blade", "conq_axe", "tyrant_trident", "broodfang",
		"frost_longbow", "bobbery_axe", "starfire_lance", "hive_breaker", "singularity_launcher", "eld_maw", "eld_axe", "sepulchre", "pixel_blade", "chainwhip", "treasurers_scepter", "vorn_annihilator", "graviton_edge", "phase_saber",
		"storm_talon", "void_scepter", "molten_gauntlet", "heartwood_branch", "pharaoh_crook", "auroral_crown", "leo_aegis", "apo_mace", "wings_rat_king");
	static {
		for (String[] k : new String[][] { { "apophiss_crown", "fakecrown" }, { "apo_true_crown", "truecrown" }, { "apo_unbound_crown", "unboundcrown" }, { "px_crown", "pxcrown" }, { "killerwatt_tendrils", "tendrils" }, { "ethereal_tendrils", "tendrils" },
			{ "demo_scythe", "scythe" }, { "leo_trident", "trident" }, { "leo_spear", "trident" }, { "emma_crescent", "crescent" }, { "tul_blunderbuss", "blunderbuss" }, { "tul_harpoon", "harpoon" } }) THING.put(k[0], k[1]);
	}
	private static final class At { final Map<String, Integer> last = new HashMap<>(); Set<String> had; String owed = ""; int since, any = -100000; }
	private static final Map<UUID, At> PLAYERS = new HashMap<>();
	static void stopping() { PLAYERS.clear(); }

	static void init() {
		Map<String, List<String>> to = null;
		for (String l : Words.lines("gear.txt")) {
			if (l.startsWith("=")) { SAYS.put(l.substring(1).trim(), to = new HashMap<>()); continue; }
			int c = l.indexOf(": ");
			to.put(l.substring(0, c), List.of(l.substring(c + 2).split(" \\| ")));
		}
	}

	private static String id(ItemStack st) {
		CustomData c = st.isEmpty() ? null : st.get(DataComponents.CUSTOM_DATA);
		return c == null ? "" : c.copyTag().getStringOr("bm", "");
	}

	/** true: there's a set or a crown of ours to be spoken of (Gear says nothing of how much it's worth) */
	static boolean speaks(ServerPlayer p) { At a = PLAYERS.get(p.getUUID()); return a != null && (!a.owed.isEmpty() || Life.now - a.any < 200); }

	/** (Life, once a second) */
	static void tick(ServerPlayer p, List<Life.S> crew, boolean fight) {
		At a = PLAYERS.computeIfAbsent(p.getUUID(), u -> new At());
		Set<String> on = new HashSet<>();
		String set = Kit.setOf(p);
		if (set != null) on.add(set);
		for (EquipmentSlot s : new EquipmentSlot[] { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND }) {
			String i = id(p.getItemBySlot(s));
			if (THING.containsKey(i)) { if (s != EquipmentSlot.MAINHAND || !i.endsWith("crown") && !i.endsWith("tendrils")) on.add(THING.get(i)); }      // (a crown in the hand isn't on your head)
			else if (RARE.contains(i)) on.add("+" + i);
		}
		if (a.had == null) { a.had = on; return; }                         // (as you joined)
		for (String k : on) if (!a.had.contains(k) && Life.now - a.last.getOrDefault(k, -100000) > 24000 && (a.owed.isEmpty() || !k.startsWith("+"))) { a.owed = k; a.since = Life.now; }
		a.had = on;
		if (a.owed.isEmpty()) return;
		if (!on.contains(a.owed) || Life.now - a.since > 400) { a.owed = ""; return; }
		if (Life.now - a.since < 40 || fight || !Chatter.still(p) || Life.now - a.any < 200) return;
		Map<String, List<String>> w = SAYS.get(a.owed);
		List<Life.S> can = new ArrayList<>();
		for (Life.S st : crew) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 16 && !st.f.entityTags().contains(Trance.TAG) && w != null && w.containsKey(st.r.key)) can.add(st);
		boolean own = !can.isEmpty();
		if (!own) for (Life.S st : crew) if (st.lying == 0 && st.scene == null && st.f.distanceTo(p) < 16 && !st.f.entityTags().contains(Trance.TAG) && Dangers.has(st.r.key, "x.gear")) can.add(st);
		Life.S st = Life.pick(can);
		if (st == null) return;
		List<String> l = own ? w.get(st.r.key) : null;
		String s = own ? l.get(st.f.getRandom().nextInt(l.size())) : Dangers.word(st.r.key, "x.gear");
		if (!Words.say(p, st.f, s, Chatter.Kind.ANSWER, "surprised", "tilt")) return;
		a.last.put(a.owed, Life.now); a.any = Life.now; a.owed = "";
		st.lookId = p.getId(); st.lookUntil = Life.now + 70;
	}
}
