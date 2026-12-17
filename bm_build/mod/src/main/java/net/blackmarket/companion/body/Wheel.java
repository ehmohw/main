package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.io.Reader;

/**
 * 3.4o: THE PARTNER WHEEL'S "CARRYING IT COUNTS" (the pack's half: phase179, bm:p179/carry). While you carry the wheel (in your
 * inventory, off hand or on the cursor, or on a Rat Pack you carry: bm.rqt_pwheel), every partner on it counts as with you -
 * the pack's follow rules read that from two tags: bm.pwc (you carry a wheel) and bm.pw_<who> (and <who> is on it: bm.pw<i> 1).
 * The pack's loop re-made them every second for every player (an inventory scan and ~120 tag commands); here they're kept
 * each tick, a tag touched only when it changes. Same tags, so every rule reads them as before. #wheel bm.mod 1 tells the loop
 * to stand down; #nowheel bm.mod 1 hands it back (a test's A/B).
 */
public final class Wheel {
	private Wheel() {}

	static String item, packTag, carryTag;
	static String[] slots = new String[0], tags = new String[0], objs = new String[0];

	static void load(MinecraftServer s) {
		item = null;
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/wheel.json"));
		if (res.isEmpty()) return;
		try (Reader r = res.get().openAsReader()) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			var a = o.getAsJsonArray("slots");
			String[] sl = new String[a.size()], tg = new String[a.size()], ob = new String[a.size()];
			for (int i = 0; i < a.size(); i++) { sl[i] = a.get(i).getAsString(); tg[i] = "bm.pw_" + sl[i]; ob[i] = "bm.pw" + i; }
			slots = sl; tags = tg; objs = ob;
			packTag = o.get("pack_tag").getAsString(); carryTag = o.get("carry_tag").getAsString();
			item = o.get("item").getAsString();
		} catch (Exception ex) {
			net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Partner Wheel's list didn't load, the pack keeps it: {}", ex.toString());
			item = null;
		}
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Wheel::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerTickEvents.START_SERVER_TICK.register(Wheel::tick);
	}

	static boolean is(ItemStack st) {
		if (st.isEmpty()) return false;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		return cd != null && item.equals(cd.copyTag().getStringOr("bm", ""));
	}

	/** what the pack's `if items entity @s container.*|weapon.offhand|player.cursor` saw */
	static boolean carries(ServerPlayer p) {
		Inventory inv = p.getInventory();
		for (int i = 0; i < 36; i++) if (is(inv.getItem(i))) return true;
		if (is(p.getOffhandItem())) return true;
		return is(p.containerMenu.getCarried());
	}

	static void tag(ServerPlayer p, String t, boolean on) {
		if (p.entityTags().contains(t) == on) return;
		if (on) p.addTag(t); else p.removeTag(t);
	}

	static void tick(MinecraftServer s) {
		if (item == null) return;
		var sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		boolean on = !Glue.flag(s, "#nowheel");
		ScoreHolder h = ScoreHolder.forNameOnly("#wheel");
		var cur = sb.getPlayerScoreInfo(h, mod);
		if (cur == null || cur.value() != (on ? 1 : 0)) sb.getOrCreatePlayerScore(h, mod).set(on ? 1 : 0);
		if (!on) return;
		Objective[] ob = new Objective[objs.length];
		for (int i = 0; i < objs.length; i++) ob[i] = sb.getObjective(objs[i]);
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			boolean c = p.entityTags().contains(packTag) || carries(p);
			tag(p, carryTag, c);
			for (int i = 0; i < tags.length; i++) {
				boolean v = false;
				if (c && ob[i] != null) { var si = sb.getPlayerScoreInfo(p, ob[i]); v = si != null && si.value() == 1; }
				tag(p, tags[i], v);
			}
		}
	}
}
