package net.blackmarket.companion.life;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 4.4c, the owner: "The wraithfire on/Off button should just say "Wraithfire: On" or "Wraithfire: Off" depending on status, and should only be visible when they have a wraithfire heart. The button to override their ethereal/wraithfire appearance with
 * another outfit should only be availa[ble] if they have a wraithfire heart." Every follower's menu, as it's opened (QuietDialogMixin): the buttons for a form say what it is and which way it's switched, and aren't there with nothing held.
 */
public final class FormButtons {
	private FormButtons() {}
	private static int score(ServerPlayer p, String o) { var ob = p.level().getScoreboard().getObjective(o); if (ob == null) return 0; var i = p.level().getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(p.getScoreboardName()), ob); return i == null ? 0 : i.value(); }

	/** null: not one of them. "": it isn't there */
	private static String[] say(ServerPlayer p, String t) {
		t = t.strip().replaceAll("\\s{2,}", "  ");
		if (t.startsWith("Wraithfire Form: ")) return score(p, "bm.emwf") != 1 ? new String[] { "" } : new String[] { "Wraithfire: " + (score(p, "bm.emst") == 1 ? "On" : "Off"), "Turns Emma's Wraithfire form on or off." };
		if (t.startsWith("Take back the heart")) return score(p, "bm.emwf") != 1 ? new String[] { "" } : new String[] { "Return Wraithfire Heart", "Emma returns the Wraithfire Heart, and loses this form." };
		if (t.startsWith("Look: ")) return score(p, "bm.emwf") != 1 ? new String[] { "" } : null;
		if (t.equals("Ethereal / Wraithfire form") || t.equals("Return gem or heart") || t.equals("Give back the gem / heart")) {      // (the Gem of Creativity's)
			int e = score(p, "bm.cgel"); if (e < 10) return new String[] { "" };
			String w = e == 11 ? "Wraithfire" : "Ethereal";
			return t.startsWith("Eth") ? new String[] { w + ": " + (score(p, "bm.cgfo") == 1 ? "On" : "Off"), "Click to turn this form on or off." } : new String[] { "Return " + (e == 11 ? "Wraithfire Heart" : "Ethereal Gem"), "Returns the item to you. This form is lost until you give it back." };
		}
		if (t.equals("Element: Ethereal / Wraithfire") || t.equals("Return gem and heart")) {          // (the Lightbringer's: he may hold both)
			boolean g = score(p, "bm.lheg") == 1, h = score(p, "bm.lhwh") == 1; if (!g && !h) return new String[] { "" };
			return t.startsWith("El") ? new String[] { "Form: " + switch (score(p, "bm.lhel")) { case 1 -> "Ethereal"; case 2 -> "Wraithfire"; default -> "Normal"; }, "Click to switch to the next form." } : new String[] { "Return " + (g && h ? "gem and heart" : g ? "Ethereal Gem" : "Wraithfire Heart"), "Returns what he's holding. Those forms are lost until you give it back." };
		}
		boolean look = t.startsWith("Ethereal / Wraithfire look  "), form = !look && (t.startsWith("Ethereal / Wraithfire  ") || t.startsWith("Joke form  ")), back = t.startsWith("Return gem or heart  ") || t.startsWith("Give back the gem / heart  ");
		if (!look && !form && !back) return null;
		String v = t.substring(t.indexOf("  ") + 2).strip();
		if (v.startsWith("nothing") || v.startsWith("no gem") || v.isEmpty()) return new String[] { "" };
		if (back) return new String[] { "Return " + v.replaceFirst("^(the|an) ", "").replace("elemental gem", "Elemental Gem"), "Returns the item to you. This form is lost until you give it back." };
		int c = v.indexOf(':'); if (c < 0) return null;
		String what = v.substring(0, c); boolean on = v.substring(c + 1).strip().equals("on");
		return new String[] { what + (look ? " look: " : ": ") + (on ? "On" : "Off"), look ? on ? "Showing the " + what + " look. Click to show their regular outfit instead. Powers stay on." : "Showing their regular outfit. Click to show the " + what + " look." : on ? "Click to turn this form off." : "Click to turn this form on." };
	}
	public static Holder<Dialog> tidy(ServerPlayer p, Holder<Dialog> d) {
		if (!(d.value() instanceof MultiActionDialog m)) return d;
		List<ActionButton> out = new ArrayList<>(); boolean any = false;
		String title = m.common().title().getString();
		ActionButton buildBtn = null;
		if (title.equals("Axiom  \u00b7  settings")) {
			buildBtn = BuildMode.axiomButton(p);
		} else if (title.equals("Emma  \u00b7  settings") && score(p, "bm.emwf") == 1) {
			buildBtn = BuildMode.emmaButton(p);
		}
		boolean honoursDlg = title.startsWith("QUEEN AVA'S HONOURS");
		boolean insertedBuild = false;
		for (ActionButton b : m.actions()) {
			String lbl = b.button().label().getString();
			if (honoursDlg) {
				// 8.3a: Strip all Legendary & Mythical followers from Ava's Honours (Tide Conch & Tide Font)
				String norm = lbl.strip().toLowerCase(java.util.Locale.ROOT);
				if (net.blackmarket.companion.Rarity.HONOUR_SKIP_NAMES.contains(norm)) { any = true; continue; }
				int actCode = actCodeOf(b);
				if (net.blackmarket.companion.Rarity.HONOUR_SKIP_CODES.contains(actCode)) { any = true; continue; }
			}
			if (buildBtn != null && !insertedBuild && (lbl.startsWith("Wardrobe") || lbl.contains("Back"))) {
				out.add(buildBtn);
				insertedBuild = true;
				any = true;
			}
			if (b.button().tooltip().map(Component::getString).orElse("").startsWith("A rare particle aura")) { any = true; continue; }      // (Wardrobe, Accessories, Particles)
			String[] s = say(p, lbl);
			if (s == null) { out.add(b); continue; }
			any = true; if (s[0].isEmpty()) continue;
			out.add(new ActionButton(new CommonButtonData(Component.literal(s[0]).withStyle(st -> st.withBold(true)).withColor(s[0].endsWith("Off") ? 0xB0B0B0 : s[0].contains("Wraithfire") || s[0].contains("Soul") ? 0x5AE0FF : 0xE8D8FF), Optional.of(Component.literal(s[1]).withColor(0xAAAAAA)), b.button().width()), b.action()));
		}
		if (buildBtn != null && !insertedBuild) {
			out.add(buildBtn);
			any = true;
		}
		List<ActionButton> extraHonours = ExtraHonours.buttons(p, title);
		if (!extraHonours.isEmpty()) {
			out.addAll(extraHonours);
			any = true;
		}
		List<ActionButton> colBtns = Collectors.extraButtons(p, m);
		if (!colBtns.isEmpty()) {
			out.addAll(colBtns);
			any = true;
		}
		CommonDialogData common = m.common();
		if (honoursDlg) {
			// 8.3e: Disclaimer on the Tide Conch / Queen Ava's Honours page for Legendary & Mythical followers
			List<DialogBody> body = new ArrayList<>(common.body());
			Component note = Component.literal("\u2605 Legendary (Tier IV) ").withStyle(st -> st.withColor(0xFFC848).withBold(true))
				.append(Component.literal("and ").withStyle(st -> st.withColor(0xB8C4D4).withBold(false)))
				.append(Component.literal("\u2726 Mythical (Tier V) ").withStyle(st -> st.withColor(0xE8B8FF).withBold(true)))
				.append(Component.literal("followers arrive already elevated and do not receive Ava's Honours tier upgrades.").withStyle(st -> st.withColor(0xB8C4D4).withBold(false)));
			body.add(new PlainMessage(note, 320));
			common = new CommonDialogData(common.title(), common.externalTitle(), common.canCloseWithEscape(), common.pause(), common.afterAction(), body, common.inputs());
			any = true;
		}
		return any && !out.isEmpty() ? Holder.direct(new MultiActionDialog(common, out, m.exitAction(), m.columns())) : d;
	}

	private static int actCodeOf(ActionButton b) {
		if (b.action().orElse(null) instanceof net.minecraft.server.dialog.action.StaticAction sa
			&& sa.value() instanceof net.minecraft.network.chat.ClickEvent.RunCommand rc) {
			String cmd = rc.command();
			int i = cmd.indexOf("bm.act set ");
			if (i >= 0) {
				try { return Integer.parseInt(cmd.substring(i + 11).trim().split("\\s+")[0]); } catch (NumberFormatException ignored) {}
			}
		}
		return -1;
	}
}
