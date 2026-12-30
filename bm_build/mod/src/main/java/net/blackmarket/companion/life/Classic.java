package net.blackmarket.companion.life;

import java.util.Map;
import java.util.regex.Pattern;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.TamableAnimal;

/**
 * 7.1: CLASSIC LOOKS. The owner, of the ones drawn again with Minecraft's own corners (minecrafty.py): "Keep their original costumes as alternative outfits. But also switch to the new Minecraftier defaults."
 * Everything they were made of is still in the pack, as old_&lt;the same name&gt;: a part that's about to be sent wears that, if you've said so. Only yours do: a Stalker that's after you wears what it likes.
 */
public final class Classic {
	private Classic() {}
	private static final Map<String, Pattern> PARTS = new java.util.HashMap<>(); private static final Map<String, String> NAME = new java.util.LinkedHashMap<>();
	private static void of(String key, String parts) { PARTS.put(key, Pattern.compile("(" + parts + ").*")); }
	static {
		of("gdoodle", "gq_|gk_|gh_"); of("talus", "tl_"); of("trivyrn", "tw_"); of("ferro", "fe_"); of("sapling", "sp3_"); of("dryad", "pd_head"); of("patch", "pt_"); of("mimic", "mm_lid"); of("axiom", "qm_|qx_"); of("eraser", "er_body"); of("knight", "hk_hollow_|ss_head"); of("apo", "apo_head"); of("omega", "om_head"); of("stalker", "st_head|st_body"); of("cairn", "cn_eyes"); of("chef", "cf_head|relax_cf_head");
	}
	public static boolean has(String key) { return PARTS.containsKey(key); }
	public static String plain(String path) { return path.startsWith("old_") ? path.substring(4) : path; }
	static boolean on(ServerPlayer p, String key) { return p != null && has(key) && Bonds.peek(p.getUUID(), key) instanceof Bonds.Memo m && m.beats.getOrDefault("classic", 0) == 1; }
	static void set(ServerPlayer p, String key, boolean on) { if (on) Bonds.of(p.getUUID(), key).beats.put("classic", 1); else Bonds.of(p.getUUID(), key).beats.remove("classic"); Bonds.touch(); }
	/** (Glue.beforeSend, the last of what's done to them) */
	public static void each(ServerLevel level) {
		for (Bodies.Body b : Bodies.all()) {
			if (b.host.level() != level || !(b.host instanceof TamableAnimal f) || f.isRemoved()) continue; String k = Crewed.key(f); Pattern q = PARTS.get(k); if (q == null) continue;
			ServerPlayer p = f.getOwner() instanceof ServerPlayer o ? o : Rooms.lord(f); boolean on = on(p, k);
			for (Display d : b.parts) {
				if (!(d instanceof Display.ItemDisplay i) || d.isRemoved()) continue; var id = ((ItemDisplayAccess) i).bm$item().get(DataComponents.ITEM_MODEL); if (id == null || !id.getNamespace().equals("bm")) continue; String m = id.getPath();
				if (on ? !m.startsWith("old_") && q.matcher(m).matches() : m.startsWith("old_")) ((ItemDisplayAccess) i).bm$set(Seat.as(i, on ? "old_" + m : m.substring(4)));
			}
		}
	}
	/** (operators) everybody of yours that's out, to the other look */
	static void flip(ServerPlayer p) { java.util.Set<String> l = new java.util.HashSet<>(); for (Bodies.Body b : Bodies.all()) if (b.host instanceof TamableAnimal f && f.getOwner() == p && has(Crewed.key(f))) l.add(Crewed.key(f)); for (String k : l) set(p, k, !on(p, k)); }
	/** what they look like, in front of the rest of their wardrobe (Dresser.instead) */
	static boolean more;
	static void wardrobe(ServerPlayer p, String key) {
		var who = net.blackmarket.companion.body.Crew.named(key); String n = Roster.get(key) != null ? Roster.get(key).name : who == null ? key : who.name(); boolean on = on(p, key); var g = new net.blackmarket.companion.ui.Page(n + "'s Wardrobe", Roster.get(key) == null ? 0xFFE066 : Roster.get(key).col);
		g.button((on ? "" : "\u2714 ") + "New Look", on ? 0xFFFFFF : 0x7CFC8A, "The blocky one.", q -> turn(q, key, false)).button((on ? "\u2714 " : "") + "Classic Look", on ? 0x7CFC8A : 0xFFFFFF, "How " + n + " used to look.", q -> turn(q, key, true));
		g.button("Colors, auras & more", 0xE8C8F0, "Everything else there is to wear. Colors work on both looks.", q -> { more = true; try { if (!Dresser.instead(q, key)) q.level().getServer().getCommands().performPrefixedCommand(q.level().getServer().createCommandSourceStack().withSuppressedOutput(), "execute as " + q.getStringUUID() + " at @s run function bm:p119/plain/" + key); } finally { more = false; } });
		g.show(p, 2);
	}
	static void turn(ServerPlayer p, String key, boolean on) {
		if (on(p, key) != on) { set(p, key, on); for (Life.S st : Life.crew(p)) if (st.r.key.equals(key)) { Life.particles(st.f, "minecraft:cloud", 12); Life.at(st.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..16] ~ ~ ~ 1 1"); } }
		if (key.equals("axiom")) Axiom.wardrobe(p); else wardrobe(p, key);
	}
}
