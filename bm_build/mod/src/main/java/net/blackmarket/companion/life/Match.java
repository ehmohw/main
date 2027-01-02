package net.blackmarket.companion.life;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Brightness;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.LightLayer;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.*;

/**
 * 3.7o: MATCHING, AND THE KINDRED LOOK. The owner: "I like the matching cosmetic idea. Have it so it can be equipped from the rat pack without needing to override the player's armor slots" (and, of the other ideas, a look of their own for a Kindred follower).
 *   MATCHING     whoever's Kindred with you has given you one of theirs (match_art): Emma's bow, Leo's plume, a small halo. It's in the Rat Pack, under Matching: put on there, taken off there, one to a place (head, neck, back), and it's never an item, so it can't be lost and takes up no slot. Everybody with the
 *                mod sees it (client wear/MatchLayer). With that one out with you, there's a faint glimmer on you both.
 *   THE LOOK     a Kindred follower's softly lit, wherever it's dark (a floor under how bright it's drawn, that's all: nothing round it is lit); it's got a gold frame in the Follower Dex; and stood about with you, now and then, it puts a hand to its heart and holds it out to you ("kin", client Anim).
 */
public final class Match {
	private Match() {}

	record Piece(String key, String name, String place) {}
	private static final Map<String, Piece> ALL = new LinkedHashMap<>();
	static {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Match.class.getResourceAsStream("/data/bmcompanion/match.json")), java.nio.charset.StandardCharsets.UTF_8)) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			for (var e : o.entrySet()) ALL.put(e.getKey(), new Piece(e.getKey(), e.getValue().getAsJsonArray().get(0).getAsString(), e.getValue().getAsJsonArray().get(1).getAsString()));
		} catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the matching pieces didn't load", x); }
	}
	private static final Map<UUID, String> SENT = new HashMap<>();
	private static final Map<UUID, Integer> KIN = new HashMap<>();
	private static final Map<Display, Integer> LIT = new WeakHashMap<>();
	private static final int GLOW = 9;

	static boolean has(ServerPlayer p, String k) { Bonds.Memo m = Bonds.peek(p.getUUID(), k); return m != null && (m.cosmetic || Roster.bondLevel(m.pts) >= Roster.bondMaxLevel()) && ALL.containsKey(k); }
	static boolean on(ServerPlayer p, String k) { return has(p, k) && Bonds.peek(p.getUUID(), k).matching; }
	static List<String> worn(ServerPlayer p) { List<String> l = new ArrayList<>(); for (String k : ALL.keySet()) if (on(p, k)) l.add(k); return l; }

	/** (ui/Pack) the Rat Pack's Matching part */
	public static void entries(ServerPlayer p, ListTag list) {
		var ops = RegistryOps.create(NbtOps.INSTANCE, p.level().getServer().registryAccess());
		for (Piece x : ALL.values()) {
			if (!has(p, x.key)) continue;
			Roster.F r = Roster.get(x.key);
			var ci = r == null ? net.blackmarket.companion.body.Crew.named(x.key) : null;
			if (r == null && ci == null) continue;
			String rName = r != null ? r.name : ci.name();
			int rCol = r != null ? r.col : ci.color();
			ItemStack it = new ItemStack(Items.PAPER);
			it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "match_" + x.key));
			it.set(DataComponents.ITEM_NAME, Component.literal(x.name).withStyle(Style.EMPTY.withColor(rCol)));
			Style grey = Style.EMPTY.withColor(0xC8B8A0).withItalic(false);
			it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("One of " + (rName.endsWith("s") ? rName + "'" : rName + "'s") + ", for you.").withStyle(grey),
				Component.literal("Worn on your " + x.place + ", over any armor.").withStyle(grey), Component.literal("With them out, you both glimmer.").withStyle(grey))));
			CompoundTag c = new CompoundTag();
			c.putString("iid", "match_" + x.key); c.putString("cat", "match"); c.putString("name", x.name); c.putInt("col", rCol); c.putInt("n", 1);
			c.putString("kind", "worn"); c.putBoolean("use", true); c.putBoolean("on", on(p, x.key));
			ItemStack.CODEC.encodeStart(ops, it).result().ifPresent(t -> c.put("item", t));
			list.add(c);
		}
	}
	/** (ui/Pack) on, or off. One to a place */
	public static boolean toggle(ServerPlayer p, String iid) {
		if (!iid.startsWith("match_")) return false;
		String k = iid.substring(6);
		if (!has(p, k)) return true;
		boolean to = !on(p, k); Piece me = ALL.get(k);
		if (to) for (Piece o : ALL.values()) if (o.place.equals(me.place) && on(p, o.key)) Bonds.of(p.getUUID(), o.key).matching = false;
		Bonds.Memo m = Bonds.of(p.getUUID(), k); m.matching = to;
		Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 " + (to ? "1.3" : "1.0"));
		if (to && !m.matched) { Life.S st = out(p, k); if (st != null) { m.matched = true; RoomDays.owe(p, st.f, k, null, "", Dangers.word(k, "mt.on")); Life.gesture(st.f, "cheer", 30, p.getId()); Hearts.feel(st, 6); } }
		SENT.remove(p.getUUID()); send(p.level().getServer());
		return true;
	}
	private static Life.S out(ServerPlayer p, String k) {
		for (Life.S st : Life.STATES.values()) if (st.r.key.equals(k) && !st.f.isRemoved() && st.f.level() == p.level() && st.f.distanceTo(p) < 24 && (st.owner == p || Rooms.yours(p, st.f))) return st;
		return null;
	}

	private static void send(MinecraftServer s) {
		boolean all = Life.now % 200 < 20;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			String w = String.join(",", worn(p));
			if (!all && w.equals(SENT.get(p.getUUID()))) continue;
			SENT.put(p.getUUID(), w);
			CompoundTag t = new CompoundTag(); t.putString("screen", "match"); t.putString("u", p.getUUID().toString()); t.putString("w", w);
			for (ServerPlayer q : s.getPlayerList().getPlayers()) if (ServerPlayNetworking.canSend(q, BmPayload.ToClient.TYPE)) ServerPlayNetworking.send(q, new BmPayload.ToClient(t));
		}
	}

	/** (Life, each second) */
	static void tick(MinecraftServer s) {
		send(s);
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (Life.now / 20 % 3 != 0 || p.isSpectator() || p.isInvisible()) continue;
			for (String k : worn(p)) {
				Life.S st = out(p, k);
				if (st != null && st.lying == 0) {
					int c = st.r.col; String dust = String.format(Locale.ROOT, "particle minecraft:dust{color:[%.2f,%.2f,%.2f],scale:0.5} ", (0.4 + 0.6 * (c >> 16 & 255) / 255), (0.4 + 0.6 * (c >> 8 & 255) / 255), (0.4 + 0.6 * (c & 255) / 255));
					Life.at(p, dust + "~ ~1.5 ~ 0.3 0.4 0.3 0 2"); Life.at(st.f, dust + String.format(Locale.ROOT, "~ ~%.2f ~ 0.3 0.4 0.3 0 2", st.f.getBbHeight() * 0.8));
				} else if (st == null) {
					for (var f : net.blackmarket.companion.body.Crew.mine(p, 24)) {
						var ci = net.blackmarket.companion.body.Crew.info(f);
						if (ci != null && ci.key().equals(k) && f.isAlive()) {
							int c = ci.color(); String dust = String.format(Locale.ROOT, "particle minecraft:dust{color:[%.2f,%.2f,%.2f],scale:0.5} ", (0.4 + 0.6 * (c >> 16 & 255) / 255), (0.4 + 0.6 * (c >> 8 & 255) / 255), (0.4 + 0.6 * (c & 255) / 255));
							Life.at(p, dust + "~ ~1.5 ~ 0.3 0.4 0.3 0 2"); Life.at(f, dust + String.format(Locale.ROOT, "~ ~%.2f ~ 0.3 0.4 0.3 0 2", f.getBbHeight() * 0.8));
							break;
						}
					}
				}
			}
		}
		for (Life.S st : Life.STATES.values()) {
			if (st.f.isRemoved()) continue;
			Bonds.Memo m = st.owner == null ? Rooms.memo(st.f) : Bonds.peek(st.owner.getUUID(), st.r.key);
			if (m == null || !m.kindred) continue;
			glow(st);
			// (a hand to its heart, and held out to you)
			ServerPlayer p = st.owner;
			if (p == null || !Life.free(st) || st.moveTo != null || st.lying != 0 || !st.sat.isEmpty() || Life.busy(st) || st.f.distanceTo(p) > 5 || p.getDeltaMovement().horizontalDistanceSqr() > 0.001 || Chatter.hushed(p) || !p.hasLineOfSight(st.f)) continue;
			int next = KIN.computeIfAbsent(st.f.getUUID(), u -> Life.now + 1200 + Rooms.rnd(2400));
			if (Life.now < next) continue;
			KIN.put(st.f.getUUID(), Life.now + 5000 + Rooms.rnd(4000));
			kin(st, p);
		}
	}
	static void kin(Life.S st, ServerPlayer p) {
		st.lookId = p.getId(); st.lookUntil = Life.now + 70;
		Life.gesture(st.f, "kin", 60, p.getId()); Life.face(st.f, st.r, "happy", 60);
		Duo.later(30, () -> { if (!st.f.isRemoved()) Life.at(st.f, String.format(Locale.ROOT, "particle minecraft:heart ~ ~%.2f ~ 0.15 0.1 0.15 0 1", st.f.getBbHeight() + 0.35)); });
	}

	/** never drawn darker than this. The sky's as it is, so in daylight there's nothing to see; what already has a brightness of its own (eyes, fire) keeps it */
	private static void glow(Life.S st) {
		var b = net.blackmarket.companion.body.Bodies.of(st.f);
		if (b == null) return;
		var at = net.minecraft.core.BlockPos.containing(st.f.getX(), st.f.getY() + 0.6, st.f.getZ());
		int want = new Brightness(Math.max(GLOW, st.f.level().getBrightness(LightLayer.BLOCK, at)), st.f.level().getBrightness(LightLayer.SKY, at)).pack();
		for (Display d : b.parts) {
			if (d.isRemoved()) continue;
			var a = (net.blackmarket.companion.mixin.DisplayAccess) d; int is = a.bm$packedBrightness(); Integer ours = LIT.get(d);
			if (is == want) { if (ours == null && is != -1) continue; } else if (is != -1 && (ours == null || ours != is)) continue;
			if (is != want) { a.bm$setBrightness(Brightness.unpack(want)); LIT.put(d, want); }
		}
	}
	static void stopping() { SENT.clear(); KIN.clear(); LIT.clear(); }
}
