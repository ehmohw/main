package net.blackmarket.companion.ui;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;
import net.minecraft.world.scores.ScoreHolder;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.*;

/**
 * THE GUTTER BANK (the vault's), served to the mod's bank screen as the Rat Bank is (ui/Bank): its coins and spoils, each with
 * what's in the account (the datapack's own count, p154/avail_<k>) and on you. Deposit and take run p154/dep and p154/take with
 * the amount, on that currency's page (bm.menu = its page code, as pressing its button would leave it), then the account page
 * (7802) again. The Gutter Bank's own gate is its menu: the player has its pages open (bm.menu 7800..7999).
 * The currencies come from the build (phase154 writes mod_data/gutter.json; mod/menu_data.py puts it in the jar).
 */
public final class Gutter {
	private Gutter() {}

	record Cur(String id, String item, String name, int col, String model, int page) {}

	static final List<Cur> CUR = new ArrayList<>();
	static final Map<String, Cur> BY = new HashMap<>();
	static final String MUTE = "GUTTER BANK";

	static {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Gutter.class.getResourceAsStream("/data/bmcompanion/gutter.json")))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			for (var el : o.getAsJsonArray("cur")) {
				JsonObject e = el.getAsJsonObject();
				int col;
				try { col = Integer.parseInt(e.get("col").getAsString().replace("#", ""), 16); } catch (Exception x) { col = 0xFFCF40; }
				Cur c = new Cur(e.get("id").getAsString(), e.get("item").getAsString(), e.get("name").getAsString(), col, e.get("model").getAsString(), e.get("page").getAsInt());
				CUR.add(c); BY.put(c.id, c);
			}
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: no Gutter Bank data in the jar - its own menus stay", e);
		}
	}

	public static boolean ready() { return !CUR.isEmpty(); }

	static int fake(MinecraftServer s, String name, String obj) {
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) return 0;
		ReadOnlyScoreInfo i = s.getScoreboard().getPlayerScoreInfo(ScoreHolder.forNameOnly(name), o);
		return i == null ? 0 : i.value();
	}

	static boolean open(MinecraftServer s, ServerPlayer p) { int m = Pack.score(s, p, "bm.menu"); return m >= 7800 && m <= 7999; }

	static CompoundTag snapshot(MinecraftServer s, ServerPlayer p) {
		CompoundTag t = new CompoundTag();
		t.putString("screen", "bank");
		t.putString("bank", "gutter");
		ListTag list = new ListTag();
		for (Cur c : CUR) {
			Ui.run(s, p, MUTE, "function bm:p154/avail_" + c.id);
			CompoundTag e = new CompoundTag();
			e.putString("id", c.id); e.putString("item", c.item); e.putString("name", c.name); e.putInt("col", c.col); e.putString("model", c.model);
			e.putInt("bal", Math.max(0, fake(s, "#bka", "bm.rng"))); e.putInt("held", Bank.held(p, c.item));
			list.add(e);
		}
		t.put("cur", list);
		return t;
	}

	static void handle(MinecraftServer s, ServerPlayer p, CompoundTag ask) {
		String op = ask.getStringOr("op", "");
		if (!open(s, p)) { Ui.send(p, Pack.closed("The Gutter Bank is the vault's - open it there.")); return; }
		Cur c = BY.get(ask.getStringOr("cur", ""));
		int n = Math.max(0, Math.min(ask.getIntOr("n", 0), 999999));
		switch (op) {
			case "gb_open" -> {}
			case "gb_dep", "gb_take" -> {
				if (c == null) return;
				Ui.run(s, p, MUTE, "scoreboard players set @s bm.menu " + c.page,
					"function bm:p154/" + (op.equals("gb_dep") ? "dep" : "take") + " {n:" + n + "}",
					"scoreboard players set @s bm.menu 7802");
			}
			default -> { return; }
		}
		Ui.send(p, snapshot(s, p));
	}
}
