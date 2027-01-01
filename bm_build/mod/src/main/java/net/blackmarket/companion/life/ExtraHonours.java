package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Honours;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.scores.ScoreHolder;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * 8.2p: Queen Ava's Honours (Tide Conch & Tide Font) for Companion-native followers that aren't in the legacy
 * datapack p201/far/list_dlg roster: The Shadow (shadow), Elite Vorn (vornsuit), and The Gem of Chaos (chaos).
 * Uses the exact same bm.hn_<key> encoding, banked + pocket Royal Pearl & Dread Token payment, and live
 * Vitality/Bulwark/Might attribute boosts (Honours.java) as every other follower.
 */
public final class ExtraHonours {
	private ExtraHonours() {}

	public static final int CODE_SHADOW_OPEN = 100920;
	public static final int CODE_SHADOW_UP   = 100921;
	public static final int CODE_VORN_OPEN   = 100922;
	public static final int CODE_VORN_UP     = 100923;
	public static final int CODE_CHAOS_OPEN  = 100924;
	public static final int CODE_CHAOS_UP    = 100925;
	public static final int CODE_BACK_CONCH  = 100926;

	private record Entry(
		String key,
		String name,
		int color,
		String obj,
		int openCode,
		int upCode,
		Item mat1, int mat1Count, String mat1Name,
		Item mat2, int mat2Count, String mat2Name,
		int heartstones
	) {}

	private static final Entry SHADOW = new Entry(
		OwnShadow.KEY, "The Shadow", 0xE04060, "bm.hn_shadow", CODE_SHADOW_OPEN, CODE_SHADOW_UP,
		Items.OBSIDIAN, 16, "obsidian",
		Items.CRYING_OBSIDIAN, 8, "crying obsidian",
		2
	);
	private static final Entry VORN = new Entry(
		OwnElite.KEY, "Elite Vorn", 0x5CFF70, "bm.hn_vornsuit", CODE_VORN_OPEN, CODE_VORN_UP,
		Items.IRON_BLOCK, 16, "iron block",
		Items.AMETHYST_SHARD, 32, "amethyst shard",
		2
	);
	private static final Entry CHAOS = new Entry(
		"chaos", "The Gem of Chaos", 0xC084FC, "bm.hn_chaos", CODE_CHAOS_OPEN, CODE_CHAOS_UP,
		Items.OBSIDIAN, 16, "obsidian",
		Items.CRYING_OBSIDIAN, 8, "crying obsidian",
		2
	);
	private static final Entry[] ALL = { SHADOW, VORN, CHAOS };

	private static boolean owns(ServerPlayer p, Entry e) {
		if (e == SHADOW) return OwnShadow.owns(p);
		if (e == VORN) return OwnElite.owns(p);
		return ChaosGem.owns(p);
	}

	private static boolean presentNear(ServerPlayer p, Entry e) {
		if (e == SHADOW) {
			var w = OwnShadow.body(p);
			return w != null && w.level() == p.level() && w.distanceTo(p) <= 24.0;
		}
		if (e == VORN) {
			var w = OwnElite.body(p);
			return w != null && w.level() == p.level() && w.distanceTo(p) <= 24.0;
		}
		if (p.level() instanceof ServerLevel lv) {
			return !lv.getEntitiesOfClass(Wolf.class, p.getBoundingBox().inflate(24),
				w -> w.isAlive() && w.entityTags().contains(ChaosGem.HOST_TAG) && w.getOwner() == p).isEmpty();
		}
		return false;
	}

	/** Called by FormButtons.tidy to append Java-native followers to Queen Ava's Tide Conch (and Tide Font) menu. */
	static List<ActionButton> buttons(ServerPlayer p, String title) {
		if (title.equals("QUEEN AVA'S HONOURS  \u00b7  the Tide Conch")) {
			List<ActionButton> out = new ArrayList<>(ALL.length);
			for (Entry e : ALL) {
				boolean met = owns(p, e);
				Component lbl = met
					? Component.literal(e.name).withStyle(st -> st.withBold(true)).withColor(e.color)
					: Component.literal("???").withColor(0x555555);
				out.add(Hearts.btn(lbl, "", e.openCode, 150));
			}
			return out;
		}
		if (title.equals("QUEEN AVA'S HONOURS")) {
			List<ActionButton> out = new ArrayList<>();
			for (Entry e : ALL) {
				if (owns(p, e) && presentNear(p, e)) {
					Component lbl = Component.literal(e.name).withStyle(st -> st.withBold(true)).withColor(e.color);
					out.add(Hearts.btn(lbl, "Honour " + e.name + " at the Tide Font.", e.openCode, 180));
				}
			}
			return out;
		}
		return List.of();
	}

	/** Handled at the top of Rooms.action (works from both BmDialogScreen and vanilla dialogs). */
	public static boolean action(ServerPlayer p, int c) {
		if (c < CODE_SHADOW_OPEN || c > CODE_BACK_CONCH) return false;
		if (c == CODE_BACK_CONCH) {
			reopenList(p);
			return true;
		}
		for (Entry e : ALL) {
			if (c == e.openCode) {
				if (!owns(p, e)) {
					p.sendOverlayMessage(Component.literal("Queen Ava: \"I have not met that one. Bring them to me - or find them first.\"").withColor(0x6AD8E8));
					reopenList(p);
				} else {
					openPage(p, e);
				}
				return true;
			}
			if (c == e.upCode) {
				if (owns(p, e)) tryUpgrade(p, e);
				return true;
			}
		}
		return true;
	}

	private static void reopenList(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		String fn = p.entityTags().contains("bm.hnfar") ? "bm:p201/far/open" : "bm:p201/open";
		ChaosGem.runAs(s, p, "function " + fn);
	}

	private static boolean canAccessHonours(ServerPlayer p) {
		if (p.entityTags().contains("bm.hnany")) return true;
		if (!(p.level() instanceof ServerLevel sl)) return false;
		boolean hasFont = !sl.getEntitiesOfClass(Interaction.class, p.getBoundingBox().inflate(12), e -> e.entityTags().contains("bm.kfont")).isEmpty();
		boolean hasAva = !sl.getEntitiesOfClass(Wolf.class, p.getBoundingBox().inflate(12), e -> e.entityTags().contains("bm.avpet") && e.getOwner() == p).isEmpty();
		return hasFont && hasAva;
	}

	private static int royalPearls(MinecraftServer s, ServerPlayer p) {
		int inv = countBmItem(p, "royal_pearl");
		int bank = Math.max(0, ChaosGem.score(s, p, "bm.bk_rp"));
		return inv + bank;
	}

	private static int countBmItem(ServerPlayer p, String bmId) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!st.isEmpty() && bmId.equals(ChaosGem.bmId(st))) n += st.getCount();
		}
		return n;
	}

	private static int countPlainItem(ServerPlayer p, Item item) {
		int n = 0;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!st.isEmpty() && st.is(item) && !st.has(DataComponents.CUSTOM_DATA)) n += st.getCount();
		}
		return n;
	}

	private static void takeBmItem(ServerPlayer p, String bmId, int count) {
		int left = count;
		for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!st.isEmpty() && bmId.equals(ChaosGem.bmId(st))) {
				int take = Math.min(left, st.getCount());
				st.shrink(take);
				left -= take;
			}
		}
		p.inventoryMenu.broadcastChanges();
	}

	private static void takePlainItem(ServerPlayer p, Item item, int count) {
		int left = count;
		for (int i = 0; i < p.getInventory().getContainerSize() && left > 0; i++) {
			ItemStack st = p.getInventory().getItem(i);
			if (!st.isEmpty() && st.is(item) && !st.has(DataComponents.CUSTOM_DATA)) {
				int take = Math.min(left, st.getCount());
				st.shrink(take);
				left -= take;
			}
		}
		p.inventoryMenu.broadcastChanges();
	}

	private static MutableComponent w(String text, int color, boolean bold) {
		return Component.literal(text).withStyle(st -> st.withItalic(false).withBold(bold)).withColor(color);
	}

	private static void openPage(ServerPlayer p, Entry e) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		int hv = Math.max(0, ChaosGem.score(s, p, e.obj));
		int d = hv % 1000;
		int vit = d % 10, bul = (d / 10) % 10, mig = (d / 100) % 10;
		int lo = Math.min(vit, Math.min(bul, mig));
		int rank = lo >= 5 ? 3 : lo >= 4 ? 2 : lo >= 2 ? 1 : 0;
		boolean blessed = hv >= 1000;

		String dots = "\u25cf".repeat(rank) + "\u25cb".repeat(3 - rank);
		String next = !blessed ? "FREE Royal Blessing (Vitality I)"
			: rank == 0 ? "3 Royal Pearls + " + e.mat1Count + " " + e.mat1Name
			: rank == 1 ? "10 Royal Pearls + 1 Dread Token + " + e.mat2Count + " " + e.mat2Name
			: rank == 2 ? "24 Royal Pearls + 3 Dread Tokens + " + e.heartstones + " Heartstones + 1 Elemental Gem (Water/Rock/Fire)"
			: "At its height (Champion)!";
		int pearls = royalPearls(s, p);

		List<DialogBody> body = List.of(
			new PlainMessage(w("Honour ", 0x6AD8E8, true).append(w(dots + (rank == 3 ? "  Champion" : ""), 0xFFFFFF, false)), 320),
			new PlainMessage(w("Vitality ", 0xFF8A9A, true).append(w("+" + (20 * vit) + "% health", 0xFFFFFF, false)), 320),
			new PlainMessage(w("Bulwark ", 0x9AD0FF, true).append(w("+" + (3 * bul) + " armour, +" + bul + " toughness", 0xFFFFFF, false)), 320),
			new PlainMessage(w("Might ", 0xFFB05A, true).append(w("+" + (15 * mig) + "% attack damage", 0xFFFFFF, false)), 320),
			new PlainMessage(w("Next rank: ", 0x6AD8E8, false).append(w(next, 0xFFFFFF, false)), 320),
			new PlainMessage(w("You have ", 0xAAAAAA, false).append(w(String.valueOf(pearls), 0xD8F4FF, true)).append(w(" Royal Pearls (bag + bank).", 0xAAAAAA, false)), 320)
		);

		String btnLbl = !blessed ? "Receive Royal Blessing" : rank < 3 ? "Honour +1 (Rank " + (rank + 1) + ")" : "Champion (Max)";
		List<ActionButton> acts = List.of(
			Hearts.btn(w(btnLbl, rank >= 3 ? 0xFFD040 : 0x6AD8E8, true), next, e.upCode, 240),
			Hearts.btn(w("\u00ab Back", 0xAAAAAA, false), "Back to Queen Ava's Honours", CODE_BACK_CONCH, 150)
		);

		Component title = w("QUEEN AVA'S HONOURS", 0x6AD8E8, true)
			.append(w("  \u00b7  ", 0xAAAAAA, false))
			.append(w(e.name, e.color, true));
		p.openDialog(Holder.direct(new MultiActionDialog(
			new CommonDialogData(title, Optional.empty(), true, false, DialogAction.CLOSE, body, List.of()),
			acts,
			Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())),
			1
		)));
	}

	private static void tryUpgrade(ServerPlayer p, Entry e) {
		MinecraftServer s = p.level().getServer();
		if (s == null) return;
		if (!canAccessHonours(p)) {
			p.sendOverlayMessage(Component.literal("Bring Queen Ava to the Tide Font \u2014 or use her Tide Conch.").withColor(0x6AD8E8));
			openPage(p, e);
			return;
		}
		int hv = Math.max(0, ChaosGem.score(s, p, e.obj));
		if (hv < 1000) {
			int d = hv % 1000;
			int vit = Math.max(1, d % 10), bul = (d / 10) % 10, mig = (d / 100) % 10;
			ChaosGem.setScore(s, p, e.obj, 1000 + vit + bul * 10 + mig * 100);
			Honours.fresh(s);
			if (p.level() instanceof ServerLevel lv) {
				lv.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.2f);
				lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 16, 0.4, 0.6, 0.4, 0.03);
			}
			p.sendSystemMessage(w("Queen Ava: ", 0x6AD8E8, true)
				.append(w("THE ROYAL BLESSING \u2014 " + e.name + " gains Vitality I, for good.", 0xDDDDDD, false)));
			openPage(p, e);
			return;
		}

		int d = hv % 1000;
		int vit = d % 10, bul = (d / 10) % 10, mig = (d / 100) % 10;
		int lo = Math.min(vit, Math.min(bul, mig));
		if (lo >= 5) {
			p.sendOverlayMessage(Component.literal(e.name + "'s Honour is at its height.").withColor(0x6AD8E8));
			openPage(p, e);
			return;
		}

		int nextRank = lo >= 4 ? 3 : lo >= 2 ? 2 : 1;
		int to = nextRank == 1 ? 2 : nextRank == 2 ? 4 : 5;
		int pearls = nextRank == 1 ? 3 : nextRank == 2 ? 10 : 24;
		int dread = nextRank == 1 ? 0 : nextRank == 2 ? 1 : 3;

		if (royalPearls(s, p) < pearls) {
			p.sendOverlayMessage(Component.literal("That rank takes " + pearls + " Royal Pearls.").withColor(0xFF7060));
			openPage(p, e);
			return;
		}
		if (nextRank == 1 && countPlainItem(p, e.mat1) < e.mat1Count) {
			p.sendOverlayMessage(Component.literal("For " + e.name + ", Queen Ava asks " + e.mat1Count + " " + e.mat1Name + " as well.").withColor(0xFF7060));
			openPage(p, e);
			return;
		}
		if (nextRank == 2 && countPlainItem(p, e.mat2) < e.mat2Count) {
			p.sendOverlayMessage(Component.literal("For " + e.name + ", Queen Ava asks " + e.mat2Count + " " + e.mat2Name + " as well.").withColor(0xFF7060));
			openPage(p, e);
			return;
		}
		if (nextRank == 3 && countBmItem(p, "heartstone") < e.heartstones) {
			p.sendOverlayMessage(Component.literal("For " + e.name + ", Queen Ava asks " + e.heartstones + " Heartstones as well.").withColor(0xFF7060));
			openPage(p, e);
			return;
		}
		String gemUse = null;
		if (nextRank == 3) {
			for (String g : new String[] { "gem_water", "gem_rock", "gem_fire" }) {
				if (countBmItem(p, g) >= 1) { gemUse = g; break; }
			}
			if (gemUse == null) {
				p.sendOverlayMessage(Component.literal("The last rank takes an Elemental Gem \u2014 Water, Rock, or Fire.").withColor(0xFF7060));
				openPage(p, e);
				return;
			}
		}

		if (dread > 0) {
			ChaosGem.setScore(s, ScoreHolder.forNameOnly("#need"), "bm.pay", dread);
			ChaosGem.runAs(s, p, "execute store success score #ok bm.rng run function bm:p177/pay");
			if (ChaosGem.score(s, ScoreHolder.forNameOnly("#ok"), "bm.rng") < 1) {
				ChaosGem.runAs(s, p, "function bm:p177/poor");
				openPage(p, e);
				return;
			}
		}

		// Take Royal Pearls using the pack's own pocket+bank taker
		ChaosGem.runAs(s, p, "function bm:p31/rp/take {n:" + pearls + "}");
		if (nextRank == 1) takePlainItem(p, e.mat1, e.mat1Count);
		else if (nextRank == 2) takePlainItem(p, e.mat2, e.mat2Count);
		else {
			takeBmItem(p, "heartstone", e.heartstones);
			takeBmItem(p, gemUse, 1);
		}

		vit = Math.max(vit, to);
		bul = Math.max(bul, to);
		mig = Math.max(mig, to);
		ChaosGem.setScore(s, p, e.obj, (hv / 1000) * 1000 + vit + bul * 10 + mig * 100);
		Honours.fresh(s);

		if (p.level() instanceof ServerLevel lv) {
			lv.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.2f);
			lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 24, 0.45, 0.65, 0.45, 0.04);
		}
		String rankName = nextRank == 1 ? "Honour I" : nextRank == 2 ? "Honour II" : "Honour III (Champion)";
		p.sendSystemMessage(w("[", 0x555555, false)
			.append(w("Black Market", 0xAA00AA, true))
			.append(w("] ", 0x555555, false))
			.append(w(rankName, 0x6AD8E8, true))
			.append(w(" for ", 0xAAAAAA, false))
			.append(w(e.name, e.color, true))
			.append(w("!", 0xAAAAAA, false)));
		openPage(p, e);
	}
}
