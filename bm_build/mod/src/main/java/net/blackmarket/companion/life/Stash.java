package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.reflect.TypeToken;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.LevelResource;

/**
 * 8.0: AS MANY AS YOU LIKE. The owner: "Remove the pack limit on elemental gems, ethereal gems, wraithfire hearts, scorching hearts, vorn power cells, etc.": the pack keeps one, or sixteen, of a thing; what's over that is kept here, and the Rat Pack (ui/Pack) shows the two as one.
 *   And: "Allow tier 3 upgrades for Ava's Honors to pull items directly out of your rat pack": before one's paid for (CallFunctionMixin) what it asks is put in your pockets out of here and out of the pack's own; what wasn't wanted goes back a moment after.
 * Kept in bmcompanion_stash.json.
 */
public final class Stash {
	private Stash() {}
	private static final class One { int n; JsonElement item; }
	private static Map<String, Map<String, One>> data = new HashMap<>(); private static MinecraftServer from; private static Path file;
	private static final Set<String> MORE = Set.of("ethereal_gem", "scorching_heart", "wraithfire_heart", "power_cell", "shadow_essence", "vorn_dna", "dread_token", "gem_fire", "gem_water", "gem_poison", "gem_earth", "gem_electric", "gem_rock", "gem_air", "gem_grass", "gem_ice");
	/** ours alone: the pack has no place for them */
	public static final Map<String, String> OWN = new LinkedHashMap<>(); static { OWN.put("wraithfire_heart", "Wraithfire Heart"); OWN.put("shadow_essence", "Shadow Essence"); OWN.put("vorn_dna", "Vorn DNA"); }
	/** (cat: the pack's own page for it) */
	public static boolean takes(String id, String cat) { return id != null && !id.isEmpty() && (MORE.contains(id) || "rmat".equals(cat)); }
	private static Map<String, One> of(ServerPlayer p) {
		MinecraftServer s = p.level().getServer(); if (from != s) { from = s; data = new HashMap<>(); file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_stash.json"); try { if (Files.exists(file)) { Map<String, Map<String, One>> d = new Gson().fromJson(Files.readString(file), new TypeToken<Map<String, Map<String, One>>>() {}.getType()); if (d != null) data = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: bmcompanion_stash.json", e); } }
		return data.computeIfAbsent(p.getStringUUID(), k -> new HashMap<>());
	}
	private static void save() { try { Files.createDirectories(file.getParent()); Path t = file.resolveSibling(file.getFileName() + ".tmp"); Files.writeString(t, new Gson().toJson(data)); Files.move(t, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the stash wasn't kept", e); } }
	public static int count(ServerPlayer p, String id) { One o = of(p).get(id); return o == null ? 0 : o.n; }
	/** 8.2f: list all stashed IDs for a player matching a prefix (only called when opening Rat Pack UI). */
	public static List<String> keys(ServerPlayer p, String prefix) {
		List<String> out = new ArrayList<>();
		for (var e : of(p).entrySet()) if (e.getValue() != null && e.getValue().n > 0 && e.getKey().startsWith(prefix)) out.add(e.getKey());
		out.sort(String::compareTo);
		return out;
	}
	/** all of it */
	public static void add(ServerPlayer p, String id, ItemStack it) { if (it.isEmpty()) return; One o = of(p).computeIfAbsent(id, k -> new One()); if (o.item == null) { SimpleContainer c = new SimpleContainer(1); c.setItem(0, it.copyWithCount(1)); o.item = Bags.write(p.level().getServer(), c); } o.n += it.getCount(); it.setCount(0); save(); }
	public static ItemStack show(ServerPlayer p, String id) { One o = of(p).get(id); if (o == null || o.item == null) return ItemStack.EMPTY; SimpleContainer c = new SimpleContainer(1); Bags.read(p.level().getServer(), o.item, c); return c.getItem(0); }
	/** up to so many, and never more than a stack of it */
	public static ItemStack take(ServerPlayer p, String id, int most) { One o = of(p).get(id); if (o == null || o.n <= 0) return ItemStack.EMPTY; ItemStack it = show(p, id); if (it.isEmpty()) return it; int n = Math.min(Math.min(most, o.n), it.getMaxStackSize()); it.setCount(n); o.n -= n; if (o.n <= 0) of(p).remove(id); save(); return it; }

	// ================================================================ Ava's third honor
	private static final List<String> GEMS = List.of("gem_water", "gem_rock", "gem_fire"), ASKS = List.of("heartstone", "tide_scale", "dread_essence", "gravitic_core", "xenite_red", "shadow_remnant", "fallen_star", "ember_scale", "brood_ichor");
	private static int held(ServerPlayer p, String id) { int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (id.equals(ChaosGem.bmId(p.getInventory().getItem(i)))) n += p.getInventory().getItem(i).getCount(); return n; }
	/** out of here, and then out of what the pack's keeping (bm:pw p<you>.<its key>) */
	private static int pull(ServerPlayer p, String id, int want) {
		int got = 0; while (got < want) { ItemStack it = take(p, id, want - got); if (it.isEmpty()) break; got += give(p, id, it); }
		String[] w = net.blackmarket.companion.ui.Pack.where(id); if (got >= want || w == null) return got; MinecraftServer s = p.level().getServer(); int pid = ChaosGem.score(s, p, "bm.pid"); if (pid <= 0 || ChaosGem.score(s, p, w[1]) < 1) return got; Identifier at = Identifier.fromNamespaceAndPath("bm", "pw"); CompoundTag root = s.getCommandStorage().get(at).copy(), mine = root.getCompound("p" + pid).orElse(null); if (mine == null) return got; CompoundTag kept = mine.getCompound(w[0]).orElse(null); if (kept == null) return got;
		ItemStack it = ItemStack.CODEC.parse(RegistryOps.create(NbtOps.INSTANCE, s.registryAccess()), kept).result().orElse(ItemStack.EMPTY); if (it.isEmpty() || !id.equals(ChaosGem.bmId(it))) return got; int n = Math.min(want - got, it.getCount()), left = it.getCount() - n; it.setCount(n);
		if (left > 0) { kept.putInt("count", left); mine.put(w[0], kept); } else { mine.remove(w[0]); ChaosGem.setScore(s, p, w[1], 0); } root.put("p" + pid, mine); s.getCommandStorage().set(at, root); return got + give(p, id, it);
	}
	private static int give(ServerPlayer p, String id, ItemStack it) { int n = it.getCount(); p.getInventory().add(it); int in = n - it.getCount(); if (!it.isEmpty()) add(p, id, it); return in; }
	/** (CallFunctionMixin) one's about to be paid for */
	public static void before(ServerPlayer p) {
		Map<String, Integer> had = new HashMap<>(), got = new HashMap<>(); boolean gem = GEMS.stream().anyMatch(g -> held(p, g) > 0); for (String g : GEMS) { had.put(g, held(p, g)); if (!gem) { int n = pull(p, g, 1); if (n > 0) { got.put(g, n); gem = true; } } }
		for (String a : ASKS) { int h = held(p, a); had.put(a, h); if (h < 64) { int n = pull(p, a, 64 - h); if (n > 0) got.put(a, n); } } if (got.isEmpty()) return;
		Duo.later(2, () -> { for (var e : got.entrySet()) { int over = Math.min(e.getValue(), held(p, e.getKey()) - had.get(e.getKey())); for (int i = 0; i < p.getInventory().getContainerSize() && over > 0; i++) { ItemStack it = p.getInventory().getItem(i); if (!e.getKey().equals(ChaosGem.bmId(it))) continue; int n = Math.min(over, it.getCount()); add(p, e.getKey(), it.split(n)); over -= n; } } });
	}
}
