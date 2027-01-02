package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import net.blackmarket.companion.BMCompanion;
import net.blackmarket.companion.Perf;
import net.blackmarket.companion.ui.Page;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.storage.CommandStorage;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 8.2t: Native Java engine for all 4 Black Market Collectors (Stone Collector, Wood Box, Dennis's Ore Magnet,
 * Pistachio's Spirit Jar):
 *   - Per-item Auto-collect On/Off switches across ALL 4 collectors (both on each item's screen and in "Item Filters").
 *   - Reliable direct inventory pull (main rows 9..35) + ground vacuum (8 blocks) with 1 regular arrow ALWAYS kept
 *     safe in the player's inventory for Infinity bows (both during Auto-collect AND Deposit everything).
 *   - Full Tipped Arrow storage per potion variant (Slowness, Poison, Weakness, etc.) inside Pistachio's Spirit Jar.
 */
public final class Collectors {
	private Collectors() {}

	public static final int CODE_FILTERS    = 100930;
	public static final int CODE_TIPPED     = 100931;
	public static final int CODE_TOGGLE_CUR = 100932;

	private static final Identifier CB_STORAGE = Identifier.fromNamespaceAndPath("bm", "cb");
	private static final Identifier CBDEF_STORAGE = Identifier.fromNamespaceAndPath("bm", "cbdef");
	private static final String[] ORDER = { "stone", "wood", "ore", "mob" };
	private static final String TIPPED_KEY = "tipped_arrow";

	private static final class State {
		Set<String> disabled = new HashSet<>();
		Map<String, Integer> tipped = new LinkedHashMap<>();
	}

	private static Map<String, State> data = new HashMap<>();
	private static MinecraftServer loadedFor;
	private static Path file;
	private static final Map<UUID, String> OPEN_KIND = new HashMap<>();

	public static void stopping() {
		loadedFor = null;
		data = new HashMap<>();
		OPEN_KIND.clear();
	}

	private static State of(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (loadedFor != s) {
			loadedFor = s;
			data = new HashMap<>();
			file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_collectors.json");
			try {
				if (Files.exists(file)) {
					Map<String, State> parsed = new Gson().fromJson(
						Files.readString(file),
						new TypeToken<Map<String, State>>() {}.getType()
					);
					if (parsed != null) {
						for (var e : parsed.entrySet()) {
							State st = e.getValue() == null ? new State() : e.getValue();
							if (st.disabled == null) st.disabled = new HashSet<>();
							if (st.tipped == null) st.tipped = new LinkedHashMap<>();
							data.put(e.getKey(), st);
						}
					}
				}
			} catch (Exception e) {
				BMCompanion.LOG.warn("Black Market: bmcompanion_collectors.json", e);
			}
		}
		return data.computeIfAbsent(p.getStringUUID(), k -> new State());
	}

	private static void save() {
		if (file != null) Perf.writeAtomic(file, new Gson().toJson(data));
	}

	public static boolean isDisabled(ServerPlayer p, String kind, String itemName) {
		return of(p).disabled.contains(kind + ":" + itemName);
	}

	private static boolean toggleItem(ServerPlayer p, String kind, String itemName) {
		State st = of(p);
		String k = kind + ":" + itemName;
		boolean nowOn;
		if (st.disabled.contains(k)) {
			st.disabled.remove(k);
			nowOn = true;
		} else {
			st.disabled.add(k);
			nowOn = false;
		}
		save();
		return nowOn;
	}

	private static boolean isPlain(ItemStack st) {
		return !st.isEmpty() && !st.has(DataComponents.CUSTOM_DATA) && !st.has(DataComponents.CUSTOM_NAME);
	}

	private static String tippedPotionId(ItemStack st) {
		if (!st.is(Items.TIPPED_ARROW) || !isPlain(st)) return null;
		PotionContents pc = st.get(DataComponents.POTION_CONTENTS);
		if (pc == null || pc.potion().isEmpty() || !pc.customEffects().isEmpty() || pc.customColor().isPresent()) return null;
		return pc.potion().get().unwrapKey().map(k -> k.identifier().toString()).orElse(null);
	}

	private static ItemStack makeTippedArrow(String potionId, int count) {
		Identifier id = Identifier.tryParse(potionId);
		if (id == null) return ItemStack.EMPTY;
		Optional<Holder.Reference<Potion>> opt = BuiltInRegistries.POTION.get(id);
		if (opt.isEmpty()) return ItemStack.EMPTY;
		ItemStack st = PotionContents.createItemStack(Items.TIPPED_ARROW, opt.get());
		st.setCount(Math.max(1, Math.min(64, count)));
		return st;
	}

	private static String tippedLabel(String potionId) {
		ItemStack sample = makeTippedArrow(potionId, 1);
		if (!sample.isEmpty()) return sample.getHoverName().getString();
		int colon = potionId.indexOf(':');
		return "Tipped Arrow (" + (colon >= 0 ? potionId.substring(colon + 1) : potionId) + ")";
	}

	private static int countPlainArrows(ServerPlayer p) {
		Inventory inv = p.getInventory();
		int total = 0;
		for (int i = 0; i < 36; i++) {
			ItemStack st = inv.getItem(i);
			if (st.is(Items.ARROW) && isPlain(st)) total += st.getCount();
		}
		ItemStack off = inv.getItem(Inventory.SLOT_OFFHAND);
		if (off.is(Items.ARROW) && isPlain(off)) total += off.getCount();
		return total;
	}

	private static void addAccount(CommandStorage storage, int pid, String kind, String itemName, int amount) {
		if (amount <= 0) return;
		CompoundTag root = storage.get(CB_STORAGE).copy();
		String pKey = "p" + pid;
		String kKey = "k" + kind;
		String iKey = "i" + itemName;
		CompoundTag pTag = root.getCompound(pKey).map(CompoundTag::copy).orElseGet(CompoundTag::new);
		CompoundTag kTag = pTag.getCompound(kKey).map(CompoundTag::copy).orElseGet(CompoundTag::new);
		int prev = kTag.getIntOr(iKey, 0);
		kTag.putInt(iKey, prev + amount);
		pTag.put(kKey, kTag);
		root.put(pKey, pTag);
		storage.set(CB_STORAGE, root);
	}

	private static void addAccounts(CommandStorage storage, int pid, String kind, Map<String, Integer> delta) {
		if (delta.isEmpty()) return;
		CompoundTag root = storage.get(CB_STORAGE).copy();
		String pKey = "p" + pid;
		String kKey = "k" + kind;
		CompoundTag pTag = root.getCompound(pKey).map(CompoundTag::copy).orElseGet(CompoundTag::new);
		CompoundTag kTag = pTag.getCompound(kKey).map(CompoundTag::copy).orElseGet(CompoundTag::new);
		for (var e : delta.entrySet()) {
			String iKey = "i" + e.getKey();
			kTag.putInt(iKey, kTag.getIntOr(iKey, 0) + e.getValue());
		}
		pTag.put(kKey, kTag);
		root.put(pKey, pTag);
		storage.set(CB_STORAGE, root);
	}

	private static int score(MinecraftServer s, ServerPlayer p, String obj) {
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) return 0;
		var info = s.getScoreboard().getPlayerScoreInfo(p, o);
		return info == null ? 0 : info.value();
	}

	private static void setRng(MinecraftServer s, String holder, int val) {
		Objective o = s.getScoreboard().getObjective("bm.rng");
		if (o != null) s.getScoreboard().getOrCreatePlayerScore(ScoreHolder.forNameOnly(holder), o).set(val);
	}

	private static TagKey<Item> tagFor(String kind) {
		return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("bm", "cb_" + kind));
	}

	/**
	 * Called from CallFunctionMixin when bm:p278/c/{stone,wood,ore,mob} runs.
	 * Vacuums ground items within 8 blocks AND pulls directly from player's main inventory (9..35),
	 * obeying per-item filters and ALWAYS keeping at least 1 regular arrow safe for Infinity bows.
	 */
	public static boolean collect(ServerPlayer p, String kind) {
		if (p == null || p.isSpectator() || !(p.level() instanceof ServerLevel lv)) return true;
		MinecraftServer s = lv.getServer();
		int pid = score(s, p, "bm.pid");
		if (pid < 1) return true;

		boolean isMob = "mob".equals(kind);
		TagKey<Item> tag = tagFor(kind);
		State st = of(p);
		Map<String, Integer> added = new HashMap<>();
		boolean tippedChanged = false;
		int pulled = 0;

		int totalArrows = isMob ? countPlainArrows(p) : 0;

		// 1. Ground items within 8 blocks
		List<ItemEntity> ground = lv.getEntitiesOfClass(
			ItemEntity.class,
			p.getBoundingBox().inflate(8.0),
			e -> e.isAlive() && !e.hasPickUpDelay() && !e.entityTags().contains("bm.rqwd") && e.distanceToSqr(p) <= 64.0
		);
		for (ItemEntity ent : ground) {
			ItemStack stack = ent.getItem();
			if (!isPlain(stack)) continue;
			if (isMob && stack.is(Items.TIPPED_ARROW)) {
				String pot = tippedPotionId(stack);
				if (pot != null && !isDisabled(p, "mob", TIPPED_KEY)) {
					int cnt = stack.getCount();
					st.tipped.merge(pot, cnt, Integer::sum);
					tippedChanged = true;
					pulled += cnt;
					ent.discard();
				}
				continue;
			}
			if (!stack.is(tag)) continue;
			String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
			if (isDisabled(p, kind, name)) continue;
			if (isMob && stack.is(Items.ARROW) && totalArrows < 1) {
				// Leave 1 regular arrow on the ground so the player picks it up for their Infinity bow!
				int cnt = stack.getCount();
				if (cnt <= 1) continue;
				int take = cnt - 1;
				added.merge("arrow", take, Integer::sum);
				pulled += take;
				ItemStack rem = stack.copy();
				rem.setCount(1);
				ent.setItem(rem);
				continue;
			}
			int cnt = stack.getCount();
			added.merge(name, cnt, Integer::sum);
			pulled += cnt;
			ent.discard();
		}

		// 2. Direct inventory pull (main inventory rows: slots 9..35; hotbar 0..8 & offhand stay untouched)
		Inventory inv = p.getInventory();
		boolean invChanged = false;
		for (int slot = 9; slot < 36; slot++) {
			ItemStack stack = inv.getItem(slot);
			if (!isPlain(stack)) continue;
			if (isMob && stack.is(Items.TIPPED_ARROW)) {
				String pot = tippedPotionId(stack);
				if (pot != null && !isDisabled(p, "mob", TIPPED_KEY)) {
					int cnt = stack.getCount();
					st.tipped.merge(pot, cnt, Integer::sum);
					tippedChanged = true;
					pulled += cnt;
					inv.setItem(slot, ItemStack.EMPTY);
					invChanged = true;
				}
				continue;
			}
			if (!stack.is(tag)) continue;
			String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
			if (isDisabled(p, kind, name)) continue;
			if (isMob && stack.is(Items.ARROW)) {
				int take = Math.min(stack.getCount(), Math.max(0, totalArrows - 1));
				if (take <= 0) continue;
				added.merge("arrow", take, Integer::sum);
				pulled += take;
				totalArrows -= take;
				stack.shrink(take);
				if (stack.isEmpty()) inv.setItem(slot, ItemStack.EMPTY);
				invChanged = true;
				continue;
			}
			int cnt = stack.getCount();
			added.merge(name, cnt, Integer::sum);
			pulled += cnt;
			inv.setItem(slot, ItemStack.EMPTY);
			invChanged = true;
		}

		if (!added.isEmpty()) addAccounts(s.getCommandStorage(), pid, kind, added);
		if (tippedChanged) save();
		if (invChanged) inv.setChanged();
		if (pulled > 0) {
			lv.playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.3f, 0.7f);
		}
		return true;
	}

	/**
	 * Called from CallFunctionMixin when bm:p278/depall/{stone,wood,ore,mob} runs ("Deposit everything").
	 * Deposits from all inventory slots (0..35), honors per-item filters, deposits Tipped Arrows,
	 * and ALWAYS leaves 1 regular arrow safe for Infinity bows!
	 */
	public static boolean depositAll(ServerPlayer p, String kind) {
		if (p == null || !(p.level() instanceof ServerLevel lv)) return true;
		MinecraftServer s = lv.getServer();
		int pid = score(s, p, "bm.pid");
		if (pid < 1) { setRng(s, "#cbn", 0); return true; }

		boolean isMob = "mob".equals(kind);
		TagKey<Item> tag = tagFor(kind);
		State st = of(p);
		Map<String, Integer> added = new HashMap<>();
		boolean tippedChanged = false;
		int pulled = 0;

		int totalArrows = isMob ? countPlainArrows(p) : 0;
		Inventory inv = p.getInventory();
		boolean invChanged = false;

		// Deposit main rows first (9..35) then hotbar (0..8) so any kept single arrow naturally prefers the hotbar!
		for (int pass = 0; pass < 2; pass++) {
			int from = pass == 0 ? 9 : 0;
			int to = pass == 0 ? 36 : 9;
			for (int slot = from; slot < to; slot++) {
				ItemStack stack = inv.getItem(slot);
				if (!isPlain(stack)) continue;
				if (isMob && stack.is(Items.TIPPED_ARROW)) {
					String pot = tippedPotionId(stack);
					if (pot != null && !isDisabled(p, "mob", TIPPED_KEY)) {
						int cnt = stack.getCount();
						st.tipped.merge(pot, cnt, Integer::sum);
						tippedChanged = true;
						pulled += cnt;
						inv.setItem(slot, ItemStack.EMPTY);
						invChanged = true;
					}
					continue;
				}
				if (!stack.is(tag)) continue;
				String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
				if (isDisabled(p, kind, name)) continue;
				if (isMob && stack.is(Items.ARROW)) {
					int take = Math.min(stack.getCount(), Math.max(0, totalArrows - 1));
					if (take <= 0) continue;
					added.merge("arrow", take, Integer::sum);
					pulled += take;
					totalArrows -= take;
					stack.shrink(take);
					if (stack.isEmpty()) inv.setItem(slot, ItemStack.EMPTY);
					invChanged = true;
					continue;
				}
				int cnt = stack.getCount();
				added.merge(name, cnt, Integer::sum);
				pulled += cnt;
				inv.setItem(slot, ItemStack.EMPTY);
				invChanged = true;
			}
		}

		if (!added.isEmpty()) addAccounts(s.getCommandStorage(), pid, kind, added);
		if (tippedChanged) save();
		if (invChanged) inv.setChanged();
		setRng(s, "#cbn", pulled);
		return true;
	}

	// ================================================================ UI INTEGRATION (FormButtons + Rooms.action)

	private static String kindFromFrontTitle(String title) {
		if (!title.endsWith("  \u00b7  its account")) return null;
		if (title.startsWith("STONE COLLECTOR")) return "stone";
		if (title.startsWith("WOOD BOX")) return "wood";
		if (title.startsWith("DENNIS'S ORE MAGNET")) return "ore";
		if (title.startsWith("PISTACHIO'S SPIRIT JAR")) return "mob";
		return null;
	}

	private static String[] currentItem(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		int g = score(s, p, "bm.cbi");
		CompoundTag def = s.getCommandStorage().get(CBDEF_STORAGE);
		Optional<ListTag> listOpt = def.getList("t");
		if (listOpt.isEmpty()) return null;
		ListTag list = listOpt.get();
		if (g < 0 || g >= list.size()) return null;
		CompoundTag entry = list.getCompound(g).orElse(null);
		if (entry == null) return null;
		String k = entry.getStringOr("k", "");
		String n = entry.getStringOr("n", "");
		return k.isEmpty() || n.isEmpty() ? null : new String[] { k, n };
	}

	/** Injects "Item Filters", "Tipped Arrows" (Spirit Jar), and per-item "Auto-collect: On/Off" into p278 dialogs. */
	public static List<ActionButton> extraButtons(ServerPlayer p, MultiActionDialog m) {
		String title = m.common().title().getString();
		String frontKind = kindFromFrontTitle(title);
		if (frontKind != null) {
			OPEN_KIND.put(p.getUUID(), frontKind);
			List<ActionButton> out = new ArrayList<>();
			if ("mob".equals(frontKind)) {
				int tipTot = totalTipped(p);
				String lbl = tipTot > 0 ? "\uD83C\uDFF9 Tipped Arrows  \u203a  " + tipTot : "\uD83C\uDFF9 Tipped Arrows  \u203a";
				out.add(Hearts.btn(
					Component.literal(lbl).withColor(0xB8F0D8),
					"View, withdraw, deposit, or toggle auto-collect for all Tipped Arrow types.",
					CODE_TIPPED, 150
				));
			}
			int offCount = countDisabled(p, frontKind);
			String flbl = offCount > 0 ? "\u2699 Item Filters (" + offCount + " off)" : "\u2699 Item Filters";
			out.add(Hearts.btn(
				Component.literal(flbl).withColor(0xFFE08A),
				"Turn auto-collect On or Off for any individual item in this collector.",
				CODE_FILTERS, 150
			));
			return out;
		}
		if (title.endsWith("  \u00b7  in your account")) {
			String[] cur = currentItem(p);
			if (cur != null) {
				boolean on = !isDisabled(p, cur[0], cur[1]);
				return List.of(Hearts.btn(
					Component.literal("Auto-collect: " + (on ? "On" : "Off")).withStyle(st -> st.withBold(true)).withColor(on ? 0x8AE08A : 0xFF8A8A),
					on ? "This item is being collected automatically. Click to skip it." : "This item is currently skipped by auto-collect. Click to re-enable.",
					CODE_TOGGLE_CUR, 150
				));
			}
		}
		return List.of();
	}

	public static boolean action(ServerPlayer p, int code) {
		if (code == CODE_FILTERS) {
			String kind = OPEN_KIND.get(p.getUUID());
			if (kind == null) {
				int k = score(p.level().getServer(), p, "bm.cbk");
				kind = k >= 0 && k < ORDER.length ? ORDER[k] : "mob";
			}
			openFilters(p, kind, 0);
			return true;
		}
		if (code == CODE_TIPPED) {
			openTipped(p, 0);
			return true;
		}
		if (code == CODE_TOGGLE_CUR) {
			String[] cur = currentItem(p);
			if (cur != null) {
				boolean nowOn = toggleItem(p, cur[0], cur[1]);
				p.level().playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6f, nowOn ? 1.4f : 0.9f);
				ChaosGem.runAs(p.level().getServer(), p, "function bm:p278/item");
			}
			return true;
		}
		return false;
	}

	// ================================================================ ITEM FILTERS PAGE (ALL 4 COLLECTORS)

	private static String collectorTitle(String kind) {
		return switch (kind) {
			case "stone" -> "Stone Collector";
			case "wood" -> "Wood Box";
			case "ore" -> "Dennis's Ore Magnet";
			default -> "Pistachio's Spirit Jar";
		};
	}

	private static int collectorColor(String kind) {
		return switch (kind) {
			case "stone" -> 0xA8A8B0;
			case "wood" -> 0xC89A5A;
			case "ore" -> 0xE8B04A;
			default -> 0x9AE8C8;
		};
	}

	private static List<String[]> itemsForKind(String kind) {
		List<String[]> list = new ArrayList<>();
		if ("mob".equals(kind)) {
			list.add(new String[] { TIPPED_KEY, "Tipped Arrows (all types)" });
		}
		var named = BuiltInRegistries.ITEM.get(tagFor(kind));
		if (named.isPresent()) {
			List<String[]> items = new ArrayList<>();
			for (Holder<Item> h : named.get()) {
				Item it = h.value();
				String path = BuiltInRegistries.ITEM.getKey(it).getPath();
				String label = new ItemStack(it).getHoverName().getString();
				items.add(new String[] { path, label });
			}
			items.sort(Comparator.comparing(a -> a[1], String.CASE_INSENSITIVE_ORDER));
			list.addAll(items);
		}
		return list;
	}

	private static int countDisabled(ServerPlayer p, String kind) {
		String prefix = kind + ":";
		int n = 0;
		for (String k : of(p).disabled) if (k.startsWith(prefix)) n++;
		return n;
	}

	private static void openFilters(ServerPlayer p, String kind, int pageIdx) {
		OPEN_KIND.put(p.getUUID(), kind);
		List<String[]> items = itemsForKind(kind);
		final int PER_PAGE = 30;
		int totalPages = Math.max(1, (items.size() + PER_PAGE - 1) / PER_PAGE);
		int pg = Math.max(0, Math.min(pageIdx, totalPages - 1));
		int start = pg * PER_PAGE;
		int end = Math.min(items.size(), start + PER_PAGE);

		int offCount = countDisabled(p, kind);
		Page g = new Page(collectorTitle(kind) + "  \u00b7  Item Filters (" + (pg + 1) + "/" + totalPages + ")", collectorColor(kind))
			.wide(175)
			.text("Click any item to toggle auto-collect On (green) or Off (red). " + (offCount == 0 ? "All items enabled." : offCount + " item" + (offCount == 1 ? "" : "s") + " currently off."), 0xD0D8D4);

		for (int i = start; i < end; i++) {
			String itemKey = items.get(i)[0];
			String itemLabel = items.get(i)[1];
			boolean on = !isDisabled(p, kind, itemKey);
			String tip = on
				? ("mob".equals(kind) && "arrow".equals(itemKey) ? "Auto-collecting (always leaves 1 arrow safe for Infinity bow). Click to turn Off." : "Auto-collecting. Click to turn Off.")
				: "Skipped by auto-collect. Click to turn On.";
			g.button((on ? "\u2714 " : "\u2716 ") + itemLabel, on ? 0x8AE08A : 0xFF8A8A, tip, q -> {
				boolean nowOn = toggleItem(q, kind, itemKey);
				q.level().playSound(null, q.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.5f, nowOn ? 1.4f : 0.9f);
				openFilters(q, kind, pg);
			});
		}

		if (pg > 0) {
			int prev = pg - 1;
			g.button("\u00ab Prev page", 0xC8D0D8, "Go to page " + (prev + 1), q -> openFilters(q, kind, prev));
		}
		if (pg + 1 < totalPages) {
			int next = pg + 1;
			g.button("Next page \u00bb", 0xC8D0D8, "Go to page " + (next + 1), q -> openFilters(q, kind, next));
		}
		g.button("Enable all", 0x8AE08A, "Turn auto-collect On for every item in " + collectorTitle(kind) + ".", q -> {
			State st = of(q);
			String prefix = kind + ":";
			st.disabled.removeIf(s -> s.startsWith(prefix));
			save();
			q.level().playSound(null, q.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6f, 1.4f);
			openFilters(q, kind, pg);
		});
		g.button("Disable all", 0xFF8A8A, "Turn auto-collect Off for every item in " + collectorTitle(kind) + ".", q -> {
			State st = of(q);
			for (String[] it : items) st.disabled.add(kind + ":" + it[0]);
			save();
			q.level().playSound(null, q.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6f, 0.8f);
			openFilters(q, kind, pg);
		});
		g.button("\u2190 Back to " + collectorTitle(kind), 0xFFD098, "Return to the collector account page.", q -> {
			ChaosGem.runAs(q.level().getServer(), q, "function bm:p278/front/" + kind);
		});
		g.show(p, 2);
	}

	// ================================================================ TIPPED ARROWS ACCOUNT PAGE (SPIRIT JAR)

	private static int totalTipped(ServerPlayer p) {
		int sum = 0;
		for (int v : of(p).tipped.values()) if (v > 0) sum += v;
		return sum;
	}

	private static void openTipped(ServerPlayer p, int pageIdx) {
		State st = of(p);
		List<Map.Entry<String, Integer>> rows = new ArrayList<>();
		for (var e : st.tipped.entrySet()) if (e.getValue() != null && e.getValue() > 0) rows.add(e);
		rows.sort(Comparator.comparing(e -> tippedLabel(e.getKey()), String.CASE_INSENSITIVE_ORDER));

		final int PER_PAGE = 24;
		int totalPages = Math.max(1, (rows.size() + PER_PAGE - 1) / PER_PAGE);
		int pg = Math.max(0, Math.min(pageIdx, totalPages - 1));
		int start = pg * PER_PAGE;
		int end = Math.min(rows.size(), start + PER_PAGE);

		boolean autoOn = !isDisabled(p, "mob", TIPPED_KEY);
		int tot = totalTipped(p);
		Page g = new Page("Spirit Jar  \u00b7  Tipped Arrows (" + tot + ")", 0x9AE8C8)
			.wide(175)
			.text(rows.isEmpty()
				? "No Tipped Arrows stored yet. Stray, Bogged, Parched, and crafted Tipped Arrows are kept here by exact potion type."
				: "Press a Tipped Arrow type to withdraw a stack, withdraw all, or deposit more.", 0xD0D8D4);

		g.button("Auto-collect Tipped Arrows: " + (autoOn ? "On" : "Off"), autoOn ? 0x8AE08A : 0xFF8A8A,
			autoOn ? "Collecting all vanilla Tipped Arrows automatically. Click to turn Off." : "Tipped Arrows are skipped by auto-collect. Click to turn On.", q -> {
				boolean nowOn = toggleItem(q, "mob", TIPPED_KEY);
				q.level().playSound(null, q.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.6f, nowOn ? 1.4f : 0.9f);
				openTipped(q, pg);
			});
		g.button("\u2b07 Deposit all Tipped Arrows", 0x9AE8C8, "Deposits every plain vanilla Tipped Arrow from your inventory.", q -> {
			int moved = depositAllTipped(q);
			q.sendOverlayMessage(Component.literal(moved > 0 ? "Deposited " + moved + " Tipped Arrows." : "No plain Tipped Arrows in your inventory.").withColor(moved > 0 ? 0x9AE8C8 : 0xAAAAAA));
			openTipped(q, pg);
		});

		for (int i = start; i < end; i++) {
			String pot = rows.get(i).getKey();
			int cnt = rows.get(i).getValue();
			String lbl = tippedLabel(pot);
			g.button(lbl + " \u00d7" + cnt, 0xE8F4FF, "Click to withdraw or deposit " + lbl + ".", q -> openTippedOne(q, pot, pg));
		}

		if (pg > 0) {
			int prev = pg - 1;
			g.button("\u00ab Prev page", 0xC8D0D8, "Go to page " + (prev + 1), q -> openTipped(q, prev));
		}
		if (pg + 1 < totalPages) {
			int next = pg + 1;
			g.button("Next page \u00bb", 0xC8D0D8, "Go to page " + (next + 1), q -> openTipped(q, next));
		}
		g.button("\u2190 Back to Spirit Jar", 0xFFD098, "Return to Pistachio's Spirit Jar.", q -> {
			ChaosGem.runAs(q.level().getServer(), q, "function bm:p278/front/mob");
		});
		g.show(p, 2);
	}

	private static void openTippedOne(ServerPlayer p, String potionId, int returnPage) {
		State st = of(p);
		int cnt = st.tipped.getOrDefault(potionId, 0);
		String lbl = tippedLabel(potionId);
		Page g = new Page(lbl, 0x9AE8C8)
			.wide(175)
			.text("In your Spirit Jar: " + cnt, 0xFFFFFF);

		g.button("\u2b06 Take a stack (64)", cnt > 0 ? 0xFFFFFF : 0x808080, "Withdraw up to 64 into your inventory.", q -> {
			withdrawTipped(q, potionId, 64);
			openTippedOne(q, potionId, returnPage);
		});
		g.button("\u2b06 Take all", cnt > 0 ? 0xFFFFFF : 0x808080, "Withdraw all of this Tipped Arrow type.", q -> {
			withdrawTipped(q, potionId, Integer.MAX_VALUE);
			openTipped(q, returnPage);
		});
		g.button("\u2b07 Deposit all of these", 0x9AE8C8, "Deposit every " + lbl + " from your inventory.", q -> {
			int moved = depositOneTipped(q, potionId);
			q.sendOverlayMessage(Component.literal(moved > 0 ? "Deposited " + moved + " " + lbl + "." : "None in your inventory.").withColor(moved > 0 ? 0x9AE8C8 : 0xAAAAAA));
			openTippedOne(q, potionId, returnPage);
		});
		g.button("\u2190 Back to Tipped Arrows", 0xFFD098, "Return to Tipped Arrows list.", q -> openTipped(q, returnPage));
		g.show(p, 2);
	}

	private static void withdrawTipped(ServerPlayer p, String potionId, int max) {
		State st = of(p);
		int have = st.tipped.getOrDefault(potionId, 0);
		int give = Math.min(have, max);
		if (give <= 0) return;
		int left = give;
		while (left > 0) {
			int chunk = Math.min(64, left);
			ItemStack stack = makeTippedArrow(potionId, chunk);
			if (stack.isEmpty()) break;
			if (!p.getInventory().add(stack)) Life.give(p, stack);
			left -= chunk;
		}
		int rem = have - (give - left);
		if (rem <= 0) st.tipped.remove(potionId);
		else st.tipped.put(potionId, rem);
		save();
		p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 1.2f);
	}

	private static int depositAllTipped(ServerPlayer p) {
		State st = of(p);
		Inventory inv = p.getInventory();
		int moved = 0;
		for (int i = 0; i < 36; i++) {
			ItemStack stack = inv.getItem(i);
			String pot = tippedPotionId(stack);
			if (pot != null) {
				int cnt = stack.getCount();
				st.tipped.merge(pot, cnt, Integer::sum);
				moved += cnt;
				inv.setItem(i, ItemStack.EMPTY);
			}
		}
		if (moved > 0) {
			inv.setChanged();
			save();
			p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 0.9f);
		}
		return moved;
	}

	private static int depositOneTipped(ServerPlayer p, String potionId) {
		State st = of(p);
		Inventory inv = p.getInventory();
		int moved = 0;
		for (int i = 0; i < 36; i++) {
			ItemStack stack = inv.getItem(i);
			if (potionId.equals(tippedPotionId(stack))) {
				int cnt = stack.getCount();
				st.tipped.merge(potionId, cnt, Integer::sum);
				moved += cnt;
				inv.setItem(i, ItemStack.EMPTY);
			}
		}
		if (moved > 0) {
			inv.setChanged();
			save();
			p.level().playSound(null, p.blockPosition(), SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5f, 0.9f);
		}
		return moved;
	}
}
