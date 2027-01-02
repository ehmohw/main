package net.blackmarket.companion.ui;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The server end of the mod's screens: a player's screen asks (BmPayload.ToServer), this answers with what it shows. */
public final class Ui {
	private Ui() {}

	/** while the mod runs a datapack function for a player, that function's own menus (the dialog it would reopen) stay unsent */
	static UUID quiet;
	static String mute = "";                     // (the menu held back: a title it carries, upper case)

	/** while the mod runs a function for this player, is this dialog (its title) the one held back? */
	public static boolean quiet(ServerPlayer p, String title) { return p.getUUID().equals(quiet) && !mute.isEmpty() && title.toUpperCase().contains(mute); }

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(BmPayload.ToServer.TYPE, BmPayload.ToServer.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BmPayload.ToClient.TYPE, BmPayload.ToClient.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BmPayload.ToServer.TYPE, (msg, ctx) -> {
			ServerPlayer p = ctx.player();
			MinecraftServer s = p.level().getServer();
			s.execute(() -> {
				try {
					String op = msg.tag().getStringOr("op", "");
					if (Boolean.getBoolean("bmcompanion.debug")) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("[ui] {}", msg.tag());
					if (op.equals("key_pack")) {      // (3.2j: the Rat Pack's key - what using the Pack does, if it's with you)
						if (Pack.carries(p)) run(s, p, "", "function bm:p179/w/use");
						else p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You need your Rat Pack with you."));
					}
					else if (op.equals("key_pack_add")) {      // (8.0j: quick-add held item directly to the Rat Pack)
						Pack.quickAdd(s, p);
					}
					else if (op.equals("key_recall")) {      // (3.5n: Rat Pack Shift+Right-click follower recall hotkey)
						if (p.entityTags().contains("bm.pwc")) run(s, p, "", "execute unless score @s bm.pid matches 1.. run function bm:p21/pid", "function bm:p179/w/recall");
						else p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You need your Partner Wheel with you (or on your Rat Pack)."));
					}
					else if (op.equals("pw_list")) partners(s, p);
					else if (op.equals("cmd") && msg.tag().getStringOr("c", "").startsWith("fire_")) net.blackmarket.companion.life.Axiom.trigger(p, msg.tag().getStringOr("c", "").equals("fire_on"));
					else if (op.equals("cmd") && msg.tag().getStringOr("c", "").equals("drill")) net.blackmarket.companion.life.Axiom.drillKey(p);
					else if (op.equals("cmd") && msg.tag().getStringOr("c", "").equals("axplus_holy")) net.blackmarket.companion.life.Axiom.holyKey(p);
					else if (op.equals("cmd") && msg.tag().getStringOr("c", "").startsWith("axplus_")) net.blackmarket.companion.life.Axiom.plusKey(p, msg.tag().getStringOr("c", "").endsWith("shield"));
					else if (op.equals("cmd") && msg.tag().getStringOr("c", "").equals("autoguns")) net.blackmarket.companion.life.Axiom.autoKey(p);
					else if (op.equals("front")) net.blackmarket.companion.life.Front.pick(p, msg.tag().getIntOr("id", -1));      // (4.4c: the pick key)
					else if (op.equals("front_key")) net.blackmarket.companion.life.Front.openKey(p, msg.tag().getStringOr("k", "")); // (8.1k: Menu tab on follower Wardrobe/Settings)
					else if (op.equals("life_opt")) net.blackmarket.companion.life.Life.options(p, msg.tag());     // (3.4a: your follower-life settings)
					else if (op.equals("emote")) net.blackmarket.companion.life.Life.emote(p, msg.tag().getStringOr("e", ""));   // (3.4a: the wheel's emote ring)
					else if (op.equals("cmd")) net.blackmarket.companion.body.Crew.command(s, p, msg.tag());     // (3.2r: your orders)
					else if (op.equals("pw_do")) wheel(s, p, msg.tag().getStringOr("cmd", ""));
					else if (op.equals("trigger")) trigger(s, p, msg.tag().getStringOr("cmd", ""));
					else if (op.equals("pw_open")) {      // (3.2r: the Partner Wheel's key, tapped - the wheel's own Partners page)
						if (p.entityTags().contains("bm.pwc")) run(s, p, "", "function bm:p179/w/open");
						else p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You need your Partner Wheel with you (or on your Rat Pack)."));
					}
					else if (op.startsWith("rp_") && Pack.ready()) Pack.handle(s, p, msg.tag());
					else if (op.startsWith("bank_") && Bank.ready()) Bank.handle(s, p, msg.tag());
					else if (op.startsWith("gb_") && Gutter.ready()) Gutter.handle(s, p, msg.tag());
				} catch (Exception e) {
					org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: a screen's request failed", e);
				}
			});
		});
	}

	private static final Pattern TRIG = Pattern.compile("^/?trigger\\s+(bm\\.[A-Za-z0-9_.-]+)(?:\\s+(set|add)\\s+(-?\\d+))?$");

	/** Runs a Black Market menu/dialog /trigger bm.* directly on the player's scoreboard with zero chat feedback. */
	static void trigger(MinecraftServer s, ServerPlayer p, String cmd) {
		Matcher m = TRIG.matcher(cmd.trim());
		if (!m.matches()) return;
		if ("bm.act".equals(m.group(1)) && "set".equals(m.group(2)) && m.group(3) != null) {
			try {
				int code = Integer.parseInt(m.group(3));
				// 3.5r: p282 "A FULL HOUSE" swap button 8543 = send The Gem of Chaos home, then let p282/act call the pending follower!
				if (code == 3352) { Dex.open(s, p); return; }                    // (3.5x: the wheel's Gallery: the Follower Dex, in place of the pack's list and its figures)
				if (net.blackmarket.companion.life.Laundry.action(p, code) || net.blackmarket.companion.life.PolishMenu.action(p, code) || net.blackmarket.companion.life.RoomManager.action(p, code)) return;   // [feet]
				if (net.blackmarket.companion.life.Eyewear.action(p, code) || net.blackmarket.companion.life.Accessories.action(p, code) || net.blackmarket.companion.life.Hearts.action(p, code) || net.blackmarket.companion.life.Travelling.action(p, code) || net.blackmarket.companion.life.Rooms.action(p, code) || net.blackmarket.companion.life.Week.action(p, code)) return;
				if (code == 8543) {
					net.blackmarket.companion.life.ChaosGem.dismissAllFor(p);
				} else if (net.blackmarket.companion.life.WorldEnd.handleAction(s, p, code)) {
					if (code == net.blackmarket.companion.life.WorldEnd.CODE_TOGGLE || code == net.blackmarket.companion.life.WorldEnd.CODE_TAKEBACK) {
						if (p.entityTags().contains("bm.pwc")) partners(s, p);
					}
					return;
				} else if (net.blackmarket.companion.life.CeruleanMaw.handleAction(s, p, code)) {
					if (code == net.blackmarket.companion.life.CeruleanMaw.CODE_TOGGLE || code == net.blackmarket.companion.life.CeruleanMaw.CODE_BACK_PACK) {
						if (p.entityTags().contains("bm.pwc")) partners(s, p);
					}
					return;
				} else if (net.blackmarket.companion.life.StarMage.handleAction(p, code)) {
					if (code == net.blackmarket.companion.life.StarMage.CODE_TOGGLE || code == net.blackmarket.companion.life.StarMage.CODE_BACK_PACK) {
						if (p.entityTags().contains("bm.pwc")) partners(s, p);
					}
					return;
				} else if (net.blackmarket.companion.life.Pipshark.handleAction(p, code)) {
					if (code == net.blackmarket.companion.life.Pipshark.CODE_TOGGLE || code == net.blackmarket.companion.life.Pipshark.CODE_BACK_PACK) {
						if (p.entityTags().contains("bm.pwc")) partners(s, p);
					}
					return;
				} else if (net.blackmarket.companion.life.Chubby.handleAction(p, code)) {
					if (code == net.blackmarket.companion.life.Chubby.CODE_TOGGLE || code == net.blackmarket.companion.life.Chubby.CODE_BACK_PACK) {
						if (p.entityTags().contains("bm.pwc")) partners(s, p);
					}
					return;
				} else if (net.blackmarket.companion.life.GentleCreeper.handleAction(p, code)) {
					if (code == net.blackmarket.companion.life.GentleCreeper.CODE_TOGGLE || code == net.blackmarket.companion.life.GentleCreeper.CODE_BACK_PACK) {
						if (p.entityTags().contains("bm.pwc")) partners(s, p);
					}
					return;
				} else if (net.blackmarket.companion.life.MythicPack.handleAction(p, code)) {
					int off = (code - net.blackmarket.companion.life.MythicPack.CODE_BASE) % 15;
					if (off == 0 || off == 2) { if (p.entityTags().contains("bm.pwc")) partners(s, p); }
					return;
				} else if (net.blackmarket.companion.life.ChaosGem.handleAction(s, p, code)) {
					if (code == net.blackmarket.companion.life.OwnShadow.TOGGLE || code == net.blackmarket.companion.life.OwnShadow.BACKT || code == net.blackmarket.companion.life.OwnElite.TOGGLE || code == net.blackmarket.companion.life.OwnElite.BACKT || code == net.blackmarket.companion.life.ChaosGem.CODE_TOGGLE || code == net.blackmarket.companion.life.ChaosGem.CODE_TAKEBACK) {
						if (p.entityTags().contains("bm.pwc")) partners(s, p);
					}
					return;
				}
				if (press(p, code)) return;
			} catch (NumberFormatException ignored) {}
		}
		ServerScoreboard sb = s.getScoreboard();
		Objective obj = sb.getObjective(m.group(1));
		if (obj == null || obj.getCriteria() != ObjectiveCriteria.TRIGGER) return;
		ReadOnlyScoreInfo info = sb.getPlayerScoreInfo(p, obj);
		if (info == null || info.isLocked()) return;
		String mode = m.group(2);
		int val = 1;
		if (mode != null) {
			try { val = Integer.parseInt(m.group(3)); } catch (NumberFormatException e) { return; }
		}
		ScoreAccess sa = sb.getOrCreatePlayerScore(p, obj);
		sa.lock();
		if ("set".equals(mode)) sa.set(val);
		else sa.add(val);
	}

	/**
	 * 3.5t: A BUTTON IS THE MOD'S. The owner: "No more button presses should be handled by the datapack". The press comes as the mod's
	 * own packet, and is routed and answered here, at once, by the router compiled into the Companion (p28/act and every menu's
	 * own under it: body/Ticks) - no /trigger, no trigger score, no waiting for the pack's next tick.
	 */
	private static final java.util.Map<java.util.UUID, Integer> PRESSED = new java.util.HashMap<>();
	/** in the last five seconds? (life/Quips: what's said now may be the answer) */
	public static boolean justPressed(ServerPlayer p) { Integer t = PRESSED.get(p.getUUID()); return t != null && Math.abs(p.level().getServer().getTickCount() - t) < 100; }

	static boolean press(ServerPlayer p, int code) {
		PRESSED.put(p.getUUID(), p.level().getServer().getTickCount());
		Objective act = p.level().getServer().getScoreboard().getObjective("bm.act");
		if (act == null || code <= 0) return false;
		p.level().getServer().getScoreboard().getOrCreatePlayerScore(p, act, true).set(code);
		return net.blackmarket.companion.body.Ticks.program("bm:p28/act", p);
	}

	/** 3.2r: a partner picked on the Partner Wheel (the mod's radial): that partner's own Partners-page button, run as the page
	 *  runs it - the page opened (its menu set) with the page itself held back, then its code. Only a /trigger bm.act code. */
	static void wheel(MinecraftServer s, ServerPlayer p, String cmd) {
		var m = java.util.regex.Pattern.compile("^/?trigger bm\\.act set (\\d+)$").matcher(cmd.trim());
		if (!m.matches()) return;
		try {
			int code = Integer.parseInt(m.group(1));
			if (net.blackmarket.companion.life.WorldEnd.handleAction(s, p, code)) return;
			if (net.blackmarket.companion.life.CeruleanMaw.handleAction(s, p, code)) return;
			if (net.blackmarket.companion.life.StarMage.handleAction(p, code)) return;
			if (net.blackmarket.companion.life.Pipshark.handleAction(p, code)) return;
			if (net.blackmarket.companion.life.Chubby.handleAction(p, code)) return;
			if (net.blackmarket.companion.life.GentleCreeper.handleAction(p, code)) return;
			if (net.blackmarket.companion.life.MythicPack.handleAction(p, code)) return;
			if (net.blackmarket.companion.life.ChaosGem.handleAction(s, p, code)) return;
		} catch (NumberFormatException ignored) {}
		if (!p.entityTags().contains("bm.pwc")) { p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("You need your Partner Wheel with you (or on your Rat Pack).")); return; }
		run(s, p, "PARTNERS", "function bm:p179/w/open", "scoreboard players set @s bm.act " + m.group(1), "function bm:p28/act",
			"tag @s remove bm.pwreo");      // (3.4h: the owner - V just calls them; the Partners page the dialog reopens after a call stays shut. 3.4k: and nothing more - a reset of bm.menu here left a partner's own menu, opened from the wheel, with every button stale: Emma's Settings, her Wraithfire form)
	}

	static void send(ServerPlayer p, CompoundTag t) { ServerPlayNetworking.send(p, new BmPayload.ToClient(t)); }

	/** the datapack's functions, as the player (at them), with the menu titled `mute` held back (the screen refreshes instead) */
	public static void run(MinecraftServer s, ServerPlayer p, String mute, String... cmds) {
		UUID was = quiet; String wasM = Ui.mute;
		quiet = p.getUUID(); Ui.mute = mute;
		try {
			var src = s.createCommandSourceStack().withSuppressedOutput();
			for (String c : cmds) s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + c);
		} finally { quiet = was; Ui.mute = wasM; }
	}

	/** 3.2l: THE PARTNERS PAGE, whole - the datapack's own rows (p259/w/rows, and the Skiff Escort's) as it builds them for its
	 *  Partners page, before that page cuts them into dialog pages: every partner's buttons with their own commands. The mod's
	 *  screen groups them by partner; pressing one runs that button's own /trigger, as the page does. Nothing is changed. */
	static void partners(MinecraftServer s, ServerPlayer p) {
		if (!p.entityTags().contains("bm.pwc")) { CompoundTag t = new CompoundTag(); t.putString("screen", "close"); t.putString("why", "You need your Partner Wheel with you (or on your Rat Pack)."); send(p, t); return; }
		run(s, p, "", "scoreboard players operation #me bm.pid = @s bm.pid", "data modify storage bm:tmp pw.acts set value []",
			"function bm:p259/w/rows", "execute if score @s bm.pwesc matches 0.. run function bm:p184/wesc/row");
		CompoundTag tmp = s.getCommandStorage().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "tmp"));
		net.minecraft.nbt.ListTag acts = tmp.getCompound("pw").flatMap(c -> c.getList("acts")).orElse(new net.minecraft.nbt.ListTag()).copy();
		net.blackmarket.companion.life.ChaosGem.appendPartnerRow(p, acts);
		net.blackmarket.companion.life.Hearts.rows(p, acts);
		CompoundTag t = new CompoundTag();
		t.putString("screen", "partners");
		t.put("acts", acts); net.blackmarket.companion.life.Dexes.order(p, t);
		send(p, t);
	}
}
