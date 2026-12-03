package net.blackmarket.companion.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.*;

/**
 * THE RAT BANK, served to the mod's screen: every currency on one page, its balance (the datapack's bm.bk_* scores) and how many
 * the player carries. Deposit all and take 1 / 10 / all run the datapack's own functions (p31/bank/dep_, take_, take_all_);
 * "take 64" is take_ with n:64, and a part deposit clears that many and adds them to the same score, as dep_ does for all.
 * Whether the player may bank here is the datapack's own test (p31/bank/can: the card, or the Teller's counter).
 * The currencies come from the build (phase261 writes mod_data/bank.json; mod/menu_data.py puts it in the jar).
 */
public final class Bank {
	private Bank() {}

	record Cur(String id, String obj, String name, int col, String model) {}

	static final List<Cur> CUR = new ArrayList<>();
	static final Map<String, Cur> BY = new HashMap<>();

	static {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Bank.class.getResourceAsStream("/data/bmcompanion/bank.json")))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			for (var el : o.getAsJsonArray("cur")) {
				JsonObject e = el.getAsJsonObject();
				int col;
				try { col = Integer.parseInt(e.get("col").getAsString().replace("#", ""), 16); } catch (Exception x) { col = 0xFFFFFF; }
				Cur c = new Cur(e.get("id").getAsString(), e.get("obj").getAsString(), e.get("name").getAsString(), col, e.get("model").getAsString());
				CUR.add(c); BY.put(c.id, c);
			}
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: no bank data in the jar - the bank's own menus stay", e);
		}
	}

	public static boolean ready() { return !CUR.isEmpty(); }

	static int held(ServerPlayer p, String id) {
		Inventory inv = p.getInventory();
		int n = 0;
		for (int i = 0; i < inv.getContainerSize(); i++) if (Pack.bmId(inv.getItem(i)).equals(id)) n += inv.getItem(i).getCount();
		return n;
	}

	/** the datapack's own test: may this player bank where they stand? */
	static boolean can(MinecraftServer s, ServerPlayer p) {
		Ui.run(s, p, "THE RAT BANK", "scoreboard players set #bmcan bm.pay 0", "execute if function bm:p31/bank/can run scoreboard players set #bmcan bm.pay 1");
		Objective o = s.getScoreboard().getObjective("bm.pay");
		if (o == null) return false;
		ReadOnlyScoreInfo i = s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly("#bmcan"), o);
		return i != null && i.value() == 1;
	}

	static CompoundTag snapshot(MinecraftServer s, ServerPlayer p) {
		CompoundTag t = new CompoundTag();
		t.putString("screen", "bank");
		t.putString("bank", "rat");
		ListTag list = new ListTag();
		for (Cur c : CUR) {
			CompoundTag e = new CompoundTag();
			e.putString("id", c.id); e.putString("item", c.id); e.putString("name", c.name); e.putInt("col", c.col); e.putString("model", c.model);
			e.putInt("bal", Math.max(0, Pack.score(s, p, c.obj))); e.putInt("held", held(p, c.id));
			list.add(e);
		}
		t.put("cur", list);
		return t;
	}

	// ---------------------------------------------------------------- trading from the account (mod only)
	/** a trader's offer was picked: if the player's pockets are short of a currency it costs that the bank keeps, and they may bank
	 *  where they stand (their card), the bank's own take_ function brings the rest out first - then the game moves the payment in
	 *  from their pockets as ever. Only what fits in their pockets is taken, and whatever the trade doesn't use stays there. */
	public static void payFor(ServerPlayer p, List<ItemStack> costs, List<ItemStack> inSlots) {
		if (!ready()) return;
		MinecraftServer s = p.level().getServer();
		boolean checked = false;
		for (ItemStack cost : costs) {
			if (cost.isEmpty()) continue;
			Cur c = BY.get(Pack.bmId(cost));
			if (c == null) continue;
			int have = held(p, c.id);
			for (ItemStack st : inSlots) if (Pack.bmId(st).equals(c.id)) have += st.getCount();
			int need = cost.getCount() - have;
			if (need <= 0) continue;
			if (!checked) { if (!can(s, p)) return; checked = true; }
			int bal = Math.max(0, Pack.score(s, p, c.obj));
			int n = Math.min(need, Math.min(bal, room(p, c.id, cost.getMaxStackSize())));
			if (n <= 0) {
				if (bal <= 0) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Not enough " + c.name + " - in your pockets or your bank."));
				else p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("No room in your pockets to take " + c.name + " out of the bank."));
				continue;
			}
			Ui.run(s, p, "THE RAT BANK", "function bm:p31/bank/take_" + c.id + " {n:" + n + "}");
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Took " + n + " " + c.name + " from your Rat Bank account for this trade."));
		}
		if (checked) tradeInfo(p);
	}

	/** (3.2j) the trade screen's bank line: what the account holds of each currency, if the player may bank where they stand
	 *  (their card) - sent when a trader's screen opens and after each trade the bank helped pay; the client marks the offers it
	 *  can top up. {screen:"tradebank", on:0} when they can't. */
	public static void tradeInfo(ServerPlayer p) {
		if (!ready()) return;
		MinecraftServer s = p.level().getServer();
		CompoundTag t = new CompoundTag();
		t.putString("screen", "tradebank");
		boolean on = can(s, p);
		t.putBoolean("on", on);
		if (on) {
			ListTag list = new ListTag();
			for (Cur c : CUR) {
				CompoundTag e = new CompoundTag();
				e.putString("id", c.id); e.putString("name", c.name); e.putInt("col", c.col); e.putInt("bal", Math.max(0, Pack.score(s, p, c.obj)));
				list.add(e);
			}
			t.put("cur", list);
		}
		Ui.send(p, t);
	}

	/** room in the pockets (main inventory) for more of a currency */
	static int room(ServerPlayer p, String id, int max) {
		Inventory inv = p.getInventory();
		int r = 0;
		for (int i = 0; i < 36; i++) {
			var st = inv.getItem(i);
			if (st.isEmpty()) r += max;
			else if (Pack.bmId(st).equals(id)) r += Math.max(0, st.getMaxStackSize() - st.getCount());
		}
		return r;
	}

	static void handle(MinecraftServer s, ServerPlayer p, CompoundTag ask) {
		String op = ask.getStringOr("op", "");
		if (!can(s, p)) { Ui.send(p, Pack.closed("You need your Banker's Card - or the Teller's counter.")); return; }
		Cur c = BY.get(ask.getStringOr("cur", ""));
		int n = ask.getIntOr("n", 0);
		switch (op) {
			case "bank_open" -> {}
			case "bank_every" -> Ui.run(s, p, "THE RAT BANK", "function bm:p31/bank/dep_every");
			case "bank_dep" -> {
				if (c == null) return;
				if (n <= 0) Ui.run(s, p, "THE RAT BANK", "function bm:p31/bank/dep_" + c.id);
				else if (held(p, c.id) > 0) {
					String sel = "*[minecraft:custom_data~{bm:\"" + c.id + "\"}]";
					Ui.run(s, p, "THE RAT BANK",
						"execute unless score @s " + c.obj + " matches 0.. run scoreboard players set @s " + c.obj + " 0",
						"execute store result score #bmn bm.pay run clear @s " + sel + " " + Math.min(n, 999999),
						"scoreboard players operation @s " + c.obj + " += #bmn bm.pay",
						"playsound minecraft:block.chain.place player @s ~ ~ ~ 0.8 1.4",
						"title @s actionbar [{text:\"Deposited \",color:\"gray\",italic:false},{score:{name:\"#bmn\",objective:\"bm.pay\"},color:\"gold\"},{text:\" " + c.name.replace("\"", "") + ".\",color:\"gray\",italic:false}]");
				}
			}
			case "bank_take" -> {
				if (c == null) return;
				if (n <= 0) Ui.run(s, p, "THE RAT BANK", "function bm:p31/bank/take_all_" + c.id);
				else Ui.run(s, p, "THE RAT BANK", "function bm:p31/bank/take_" + c.id + " {n:" + Math.min(n, 999999) + "}");
			}
			default -> { return; }
		}
		Ui.send(p, snapshot(s, p));
	}
}
