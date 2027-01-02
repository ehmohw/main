package net.blackmarket.companion.life;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/** 7.3: the Shadow Tether and the Vorn Command Key, on the Rat Pack (ui/Pack asks each of these in turn). Using either from there opens its page, which calls it and sends it away as well. 8.0j: also handles Golden Cross as a passive portable Dread Shadow ward on the Rat Pack. */
public final class Tethers {
	private Tethers() {}
	public static final java.util.List<String> IDS = java.util.List.of("shadow_tether", "vorn_key", WorldEnd.ITEM_ID, CeruleanMaw.ITEM_ID, StarMage.ITEM_ID, Pipshark.ITEM_ID, Chubby.ITEM_ID, GentleCreeper.ITEM_ID, MythicPack.WEEVIL.itemId(), MythicPack.BLOOP.itemId(), MythicPack.KITSY.itemId(), MythicPack.BRASS.itemId());
	public static final String CROSS = "golden_cross";
	public static final String JAMMER = Wards.JAMMER;
	public static final String TOK_FROST = "tok_frost";
	public static final String TOK_HEX   = "tok_hex";
	public static final String TOK_SAW   = "tok_saw";
	public static final String USUMMONS  = "usummons";
	public static final java.util.List<String> UNDERCROWN_TOKENS = java.util.List.of(TOK_FROST, TOK_HEX, TOK_SAW);

	/** 8.3k: Complete set of ALL follower summon item IDs (all pack followers from follow.json + all Java-native followers). */
	private static java.util.Set<String> ALL_FOLLOWER_ITEMS;

	private static java.util.Set<String> allFollowerItems() {
		if (ALL_FOLLOWER_ITEMS != null) return ALL_FOLLOWER_ITEMS;
		java.util.Set<String> s = new java.util.HashSet<>(IDS);
		s.add("chaos_prism");
		s.add("pwheel");
		s.add("rat_pack");
		s.add("atomic_whistle");
		s.add("mecha_remote");
		s.add("mossback_drum");
		s.add("triune_horn");
		s.add("guardian_key");
		try (var in = Tethers.class.getResourceAsStream("/data/bm/mod/follow.json")) {
			if (in != null) {
				var root = com.google.gson.JsonParser.parseReader(new java.io.InputStreamReader(in, java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject();
				if (root.has("rules")) {
					for (var el : root.getAsJsonArray("rules")) {
						var o = el.getAsJsonObject();
						if (o.has("item")) s.add(o.get("item").getAsString());
					}
				}
			}
		} catch (Exception ignored) {}
		ALL_FOLLOWER_ITEMS = s;
		return s;
	}

	/** 8.3k: True for EVERY follower summon item (original + new), Bond 100 heirloom, Kindred keepsake, Framed Portrait, Shiny Charm, or Doll — immune to fire, lava, explosions, and cactus! */
	public static boolean isProtectedFollowerItem(ItemStack st) {
		if (st == null || st.isEmpty()) return false;
		if (Bond100.is(st) || Hearts.isKeepsake(st) || ShinyCharm.is(st)) return true;
		var cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd != null) {
			var tag = cd.copyTag();
			if (tag.contains("bm_portrait") || tag.contains("bm_quest")) return true;
			String id = tag.getStringOr("bm", "");
			if (!id.isEmpty()) {
				if (allFollowerItems().contains(id) || id.startsWith("doll_") || id.startsWith("gold_doll_") || id.startsWith("portrait_") || id.endsWith("_doll")) return true;
			}
		}
		return false;
	}

	/** Whether this bm item ID is handled by Tethers on the Rat Pack. */
	public static boolean handles(String id) {
		return id != null && (IDS.contains(id) || CROSS.equals(id) || JAMMER.equals(id)
			|| UNDERCROWN_TOKENS.contains(id) || USUMMONS.equals(id));
	}

	/** 8.3b: True when the player carries a Dread Boss Token in inventory (incl. offhand) OR stored on their Rat Pack. */
	public static boolean hasToken(ServerPlayer p, String tokenId) {
		if (p == null || tokenId == null) return false;
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (tokenId.equals(ChaosGem.bmId(inv.getItem(i)))) return true;
		}
		if (tokenId.equals(ChaosGem.bmId(p.getOffhandItem()))) return true;
		return net.blackmarket.companion.ui.Pack.carries(p) && Stash.count(p, tokenId) > 0;
	}

	/** 8.3b: True when the player holds all 3 Dread Boss Tokens across inventory and/or Rat Pack — opens the Undercrown gate! */
	public static boolean hasAllUndercrownTokens(ServerPlayer p) {
		return hasToken(p, TOK_FROST) && hasToken(p, TOK_HEX) && hasToken(p, TOK_SAW);
	}

	/** 8.0j: True when the player carries their Rat Pack and has a Golden Cross attached to it (portable Dread Shadow / Blood Moon / Dread mob ward; does NOT repel Stalkers unless placed). */
	public static boolean hasPackedCross(ServerPlayer p) {
		return p != null && net.blackmarket.companion.ui.Pack.carries(p) && Stash.count(p, CROSS) > 0;
	}

	/** 8.0j: True when the player is holding a Golden Cross in either hand. */
	public static boolean holdsCross(ServerPlayer p) {
		return p != null && (CROSS.equals(ChaosGem.bmId(p.getMainHandItem())) || CROSS.equals(ChaosGem.bmId(p.getOffhandItem())));
	}

	/** 8.0j: True when the player carries their Rat Pack and has a Vorn Signal Jammer attached to it (portable Elite Vorn & Invasion Night ward). */
	public static boolean hasPackedJammer(ServerPlayer p) {
		return p != null && net.blackmarket.companion.ui.Pack.carries(p) && Stash.count(p, JAMMER) > 0;
	}

	/** 8.0j: True when the player is holding a Vorn Signal Jammer in either hand. */
	public static boolean holdsJammer(ServerPlayer p) {
		return p != null && (JAMMER.equals(ChaosGem.bmId(p.getMainHandItem())) || JAMMER.equals(ChaosGem.bmId(p.getOffhandItem())));
	}

	/** 7.7, the owner: "shadow tether still won't go on ratpack": it did, by its screen, but not by using the Rat Pack with it in your other hand: that asks the pack's own list, which knows nothing of these (nor of the heirlooms) */
	static void init() {
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			String on = ChaosGem.bmId(player.getItemInHand(hand)); boolean wheel = "pwheel".equals(on); if (!wheel && !"partner_wheel".equals(on)) return net.minecraft.world.InteractionResult.PASS;
			net.minecraft.world.InteractionHand other = hand == net.minecraft.world.InteractionHand.MAIN_HAND ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND;
			ItemStack it = player.getItemInHand(other); String id = ChaosGem.bmId(it);
			// 8.0j: Chef's Endless Golden Carrot 1-time exception — normal right-click eats it from offhand; Shift+right-click packs it onto the Rat Pack.
			if (!wheel && "chef".equals(Bond100.keyOf(it))) {
				if (!player.isShiftKeyDown()) {
					if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && player.canEat(false)) {
						net.minecraft.world.InteractionResult res = it.use(level, player, other);
						if (res.consumesAction()) return res;
					}
					return net.minecraft.world.InteractionResult.PASS;
				}
				if (player instanceof ServerPlayer p) {
					net.minecraft.network.chat.Component name = it.getHoverName().copy(); int n = it.getCount();
					if (Heirlooms.put(p, it) && it.getCount() < n) {
						p.sendOverlayMessage(name.copy().append(net.minecraft.network.chat.Component.literal(" is on your Rat Pack.").withColor(0xFFE08A)));
						Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2");
					}
				}
				return net.minecraft.world.InteractionResult.SUCCESS;
			}
			if (!wheel && net.blackmarket.companion.ui.Pack.goes(it)) { if (player instanceof ServerPlayer p) { net.minecraft.network.chat.Component name = it.getHoverName().copy(); int n = it.getCount(); net.blackmarket.companion.ui.Pack.offhand(p.level().getServer(), p); p.sendOverlayMessage(name.copy().append(net.minecraft.network.chat.Component.literal(" x" + n + " is on your Rat Pack.").withColor(0xFFE08A))); Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2"); } return net.minecraft.world.InteractionResult.SUCCESS; }
			boolean ward = !wheel && id != null && (CROSS.equals(id) || JAMMER.equals(id) || UNDERCROWN_TOKENS.contains(id) || USUMMONS.equals(id));
			boolean keepsake = !wheel && Hearts.isKeepsake(it);
			if (!(id != null && IDS.contains(id)) && !ward && !keepsake && (wheel || !Bond100.is(it))) return net.minecraft.world.InteractionResult.PASS;
			if (player instanceof ServerPlayer p) { net.minecraft.network.chat.Component name = it.getHoverName().copy(); int n = it.getCount(); if ((put(p, it) || Heirlooms.put(p, it) || Hearts.putKeepsake(p, it)) && it.getCount() < n) { p.sendOverlayMessage(name.copy().append(net.minecraft.network.chat.Component.literal(wheel ? " is on your Partner Wheel." : " is on your Rat Pack.").withColor(0xFFE08A))); Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2"); } }
			return net.minecraft.world.InteractionResult.SUCCESS;
		});
	}
	/** (/bmcompanion town tether) straight onto it, whether it's with you or not */
	static void grant(ServerPlayer p) { OwnShadow.pack(p, true); for (int i = 0; i < p.getInventory().getContainerSize(); i++) if ("shadow_tether".equals(ChaosGem.bmId(p.getInventory().getItem(i)))) { p.getInventory().getItem(i).shrink(1); break; } p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("The Shadow Tether is on your Rat Pack.").withColor(0xFFE08A)); }
	private static boolean on(ServerPlayer p, String id) { var mp = MythicPack.BY_ITEM.get(id); if (mp != null) return MythicPack.isPacked(p, mp.key()); return id.equals("vorn_key") ? OwnElite.packed(p) : id.equals(WorldEnd.ITEM_ID) ? WorldEnd.packed(p) : id.equals(CeruleanMaw.ITEM_ID) ? CeruleanMaw.packed(p) : id.equals(StarMage.ITEM_ID) ? StarMage.packed(p) : id.equals(Pipshark.ITEM_ID) ? Pipshark.packed(p) : id.equals(Chubby.ITEM_ID) ? Chubby.packed(p) : id.equals(GentleCreeper.ITEM_ID) ? GentleCreeper.packed(p) : OwnShadow.packed(p); }
	private static void set(ServerPlayer p, String id, boolean on) { var mp = MythicPack.BY_ITEM.get(id); if (mp != null) { if (on) MythicPack.packItem(p, id); return; } if (id.equals("vorn_key")) OwnElite.pack(p, on); else if (id.equals(WorldEnd.ITEM_ID)) WorldEnd.pack(p, on); else if (id.equals(CeruleanMaw.ITEM_ID)) CeruleanMaw.setPacked(p, on); else if (id.equals(StarMage.ITEM_ID)) StarMage.setPacked(p, on); else if (id.equals(Pipshark.ITEM_ID)) Pipshark.setPacked(p, on); else if (id.equals(Chubby.ITEM_ID)) Chubby.setPacked(p, on); else if (id.equals(GentleCreeper.ITEM_ID)) GentleCreeper.setPacked(p, on); else OwnShadow.pack(p, on); }
	private static ItemStack made(String id) { var mp = MythicPack.BY_ITEM.get(id); if (mp != null) return MythicPack.createItem(mp); return id.equals("vorn_key") ? OwnElite.made() : id.equals(WorldEnd.ITEM_ID) ? WorldEnd.clockItem() : id.equals(CeruleanMaw.ITEM_ID) ? CeruleanMaw.makeSummonItem() : id.equals(StarMage.ITEM_ID) ? StarMage.makeSummonItem() : id.equals(Pipshark.ITEM_ID) ? Pipshark.makeSummonItem() : id.equals(Chubby.ITEM_ID) ? Chubby.makeSummonItem() : id.equals(GentleCreeper.ITEM_ID) ? GentleCreeper.makeSummonItem() : OwnShadow.made(); }
	public static void entries(ServerPlayer p, ListTag list, String cat) {
		var ops = RegistryOps.create(NbtOps.INSTANCE, p.level().getServer().registryAccess());
		// 8.0j: shadow_tether and vorn_key live exclusively on the Partners/Followers page (OwnShadow.row / OwnElite.row), not on the Rat Pack's pocket/tools tab.
		int crosses = Stash.count(p, CROSS);
		if (crosses > 0) {
			ItemStack raw = Stash.show(p, CROSS);
			ItemStack shown = raw.isEmpty() ? new ItemStack(Items.TOTEM_OF_UNDYING) : raw.copy();
			if (raw.isEmpty()) shown.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", CROSS));
			List<Component> lore = new ArrayList<>();
			ItemLore cur = shown.get(DataComponents.LORE);
			if (cur != null) lore.addAll(cur.lines());
			lore.add(Component.literal("On Rat Pack: blocks Dread Shadows, Dread mobs & Blood Moon mobs/bosses.").withStyle(s -> s.withColor(0xFFE08A).withItalic(false)));
			lore.add(Component.literal("Elites & Champions still spawn. Place to repel Stalkers.").withStyle(s -> s.withColor(0xFF9A8A).withItalic(false)));
			shown.set(DataComponents.LORE, new ItemLore(lore));
			CompoundTag c = new CompoundTag();
			c.putString("iid", CROSS); c.putString("cat", "rpas"); c.putString("name", "Golden Cross");
			c.putInt("col", 0xFFD75A); c.putInt("n", crosses); c.putString("kind", "item");
			c.putBoolean("use", false); c.putBoolean("takeOnly", true); c.putBoolean("on", true);
			ItemStack.CODEC.encodeStart(ops, shown).result().ifPresent(t -> c.put("item", t));
			list.add(c);
		}
		int jammers = Stash.count(p, JAMMER);
		if (jammers > 0) {
			ItemStack raw = Stash.show(p, JAMMER);
			ItemStack shown = raw.isEmpty() ? Wards.jammer(1) : raw.copy();
			CompoundTag c = new CompoundTag();
			c.putString("iid", JAMMER); c.putString("cat", "rpas"); c.putString("name", "Vorn Signal Jammer");
			c.putInt("col", 0x6AFFC8); c.putInt("n", jammers); c.putString("kind", "item");
			c.putBoolean("use", false); c.putBoolean("takeOnly", true); c.putBoolean("on", true);
			ItemStack.CODEC.encodeStart(ops, shown).result().ifPresent(t -> c.put("item", t));
			list.add(c);
		}
		// 8.3b: The 3 Dread Boss Tokens (Keyring) + The Sovereign's Summons Undercrown Lodestone Compass (Maps)
		addRelicEntry(p, list, ops, TOK_FROST, "keys", "Frostbitten Token", 0x9AD8FF, true);
		addRelicEntry(p, list, ops, TOK_HEX,   "keys", "Hexbound Token",    0x7AFF5A, true);
		addRelicEntry(p, list, ops, TOK_SAW,   "keys", "Sawtooth Token",    0xFFD21A, true);
		addRelicEntry(p, list, ops, USUMMONS,  "maps", "The Sovereign's Summons", 0xD0182E, false);
	}

	private static void addRelicEntry(ServerPlayer p, ListTag list, RegistryOps<net.minecraft.nbt.Tag> ops, String id, String cat, String name, int col, boolean active) {
		int n = Stash.count(p, id);
		if (n <= 0) return;
		ItemStack raw = Stash.show(p, id);
		if (raw.isEmpty()) return;
		ItemStack shown = raw.copy();
		if (UNDERCROWN_TOKENS.contains(id)) {
			List<Component> lore = new ArrayList<>();
			ItemLore cur = shown.get(DataComponents.LORE);
			if (cur != null) lore.addAll(cur.lines());
			lore.add(Component.literal("On Rat Pack: recognized by the Undercrown gate!").withStyle(s -> s.withColor(col).withItalic(false)));
			shown.set(DataComponents.LORE, new ItemLore(lore));
		}
		CompoundTag c = new CompoundTag();
		c.putString("iid", id); c.putString("cat", cat); c.putString("name", name);
		c.putInt("col", col); c.putInt("n", n); c.putString("kind", "item");
		c.putBoolean("use", false); c.putBoolean("takeOnly", true); c.putBoolean("on", active);
		ItemStack.CODEC.encodeStart(ops, shown).result().ifPresent(t -> c.put("item", t));
		list.add(c);
	}
	public static boolean use(ServerPlayer p, String id) { if (id == null || !IDS.contains(id)) return false; if (on(p, id)) { var mp = MythicPack.BY_ITEM.get(id); if (mp != null) { MythicPack.openMenu(p, mp); return true; } if (id.equals("vorn_key")) OwnElite.open(p); else if (id.equals(WorldEnd.ITEM_ID)) WorldEnd.openMenu(p); else if (id.equals(CeruleanMaw.ITEM_ID)) CeruleanMaw.openMenu(p); else if (id.equals(StarMage.ITEM_ID)) StarMage.openMenu(p); else if (id.equals(Pipshark.ITEM_ID)) Pipshark.openMenu(p); else if (id.equals(Chubby.ITEM_ID)) Chubby.openMenu(p); else if (id.equals(GentleCreeper.ITEM_ID)) GentleCreeper.openMenu(p); else OwnShadow.open(p); } return true; }
	public static boolean take(ServerPlayer p, String id) { if (id == null || !IDS.contains(id)) return false; if (on(p, id)) { set(p, id, false); Life.give(p, made(id)); } return true; }
	public static boolean put(ServerPlayer p, ItemStack it) {
		String id = ChaosGem.bmId(it); if (id == null) return false;
		if (CROSS.equals(id)) {
			if (Stash.count(p, CROSS) > 0) p.sendOverlayMessage(Component.literal("A Golden Cross is already on your Rat Pack.").withColor(0xFFE08A));
			else Stash.add(p, CROSS, it.split(1));
			return true;
		}
		if (JAMMER.equals(id)) {
			if (Stash.count(p, JAMMER) > 0) p.sendOverlayMessage(Component.literal("A Vorn Signal Jammer is already on your Rat Pack.").withColor(0x6AFFC8));
			else Stash.add(p, JAMMER, it.split(1));
			return true;
		}
		if (UNDERCROWN_TOKENS.contains(id) || USUMMONS.equals(id)) {
			if (Stash.count(p, id) > 0) p.sendOverlayMessage(Component.literal("That relic is already on your Rat Pack.").withColor(0xFFE08A));
			else Stash.add(p, id, it.split(1));
			return true;
		}
		if (!IDS.contains(id)) return false;
		if (on(p, id)) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("That one's on there already.").withColor(0xFFE08A)); else { set(p, id, true); it.shrink(1); } return true;
	}
}
