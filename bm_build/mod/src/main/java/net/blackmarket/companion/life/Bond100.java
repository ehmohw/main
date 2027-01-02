package net.blackmarket.companion.life;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.DamageResistant;
import net.minecraft.world.item.component.ItemLore;

import java.util.List;

/**
 * Bond 100 heirloom rewards (design doc: docs/BOND_100_REWARDS.md).
 * What each is; what they do is Heirlooms.
 */
public final class Bond100 {
	private Bond100() {}

	public static final String TAG = "bm_bond100";

	public static boolean is(ItemStack stack) {
		return !keyOf(stack).isEmpty();
	}

	public static String keyOf(ItemStack stack) {
		if (stack == null || stack.isEmpty()) return "";
		CustomData cd = stack.get(DataComponents.CUSTOM_DATA);
		return cd == null ? "" : cd.copyTag().getStringOr(TAG, "");
	}

	/** its name; its picture; its color; a word from whoever it's from; what it does */
	private record Def(String name, String model, int color, String word, String does) {}
	private static final java.util.Map<String, Def> DEFS = new java.util.LinkedHashMap<>();
	static {
		DEFS.put("emma", new Def("Sovereign's Keepsake Compass", "bm:hl_emma", 0xFF8AD0, "She drew all the points on it herself.", "Right-click: find your last death, your bed or Emma's room. Sneak + right-click: go home, once a day."));
		DEFS.put("celi", new Def("Wind-Bound Spear Charm", "bm:hl_celi", 0x8AD8FF, "There's a gust tied into the knot.", "Right-click: throw a wind charge. Never runs out."));
		DEFS.put("leo", new Def("Field Forge", "bm:hl_leo", 0xC8D0E0, "Dented. Reliable.", "Right-click: open an anvil anywhere. Sneak + right-click: a smithing table."));
		DEFS.put("ava", new Def("Bottomless Royal Tea", "bm:hl_ava", 0xD8C8FF, "Still hot. It's always still hot.", "Right-click: wash away every harmful effect, and keep the good ones."));
		DEFS.put("pearlq", new Def("Tide Bottle", "bm:hl_pearlq", 0x7AE0F0, "A little of the sea, darling. The best bit.", "Right-click: pour water, or soak up water and lava. Sneak + right-click: switch."));
		DEFS.put("cecil", new Def("Void Bookmark", "bm:hl_cecil", 0xB08AFF, "It marks where you're GOING to be!", "Right-click: throw an ender pearl. No damage, and it never runs out."));
		DEFS.put("demo", new Def("Harvester's Coin", "bm:hl_demo", 0xC8B06A, "It was his wages, once.", "Right-click a crop, sapling, grass or flower: endless bone meal."));
		DEFS.put("dennis", new Def("Pocket Repair Oil", "bm:hl_dennis", 0xF0B040, "Nine parts oil. Dinnae ask aboot the tenth.", "Right-click: fully repair what's in your other hand, once a day."));
		DEFS.put("neighbor", new Def("Endless Scaffolding", "minecraft:scaffolding", 0xF0D8A0, "For any stage, anywhere.", "Right-click: place scaffolding. Never runs out, and drops nothing when broken."));
		DEFS.put("capshun", new Def("Endless Name Tag", "minecraft:name_tag", 0xE0E0E0, "\"It always had one more name in it.\"", "Right-click a mob: name it. Sneak + right-click: change the name."));
		DEFS.put("ashur", new Def("Smelter's Brand", "bm:hl_ashur", 0xFF8A3A, "It's only a LITTLE bit on fire!", "Right-click: smelt raw ore and food dropped near you, 32 at a time."));
		DEFS.put("omega", new Def("Chrono-Watch", "bm:hl_omega", 0x6AE0D8, "It runs slow. So does he.", "Right-click: show valuable ores, chests and spawners near you for 8 seconds."));
		DEFS.put("lightbringer", new Def("Endless Torch", "minecraft:torch", 0xFFE08A, "A small piece of the morning.", "Right-click: place torches. Never runs out, and drops nothing when broken."));
		DEFS.put("gem", new Def("Bottomless Palette", "bm:hl_gem", 0x8AF0B0, "(it's drawn a smile on the back!)", "Right-click wool, concrete, terracotta, glass, carpet or candles: change the color. Sneak: go back one."));
		DEFS.put("sovereign", new Def("Sovereign's Signet", "bm:hl_sovereign", 0xC86AFF, "THE STORM KNEELS.", "Right-click: stop rain and thunder for 7 minutes."));
		DEFS.put("emerson", new Def("Lantern of the Deep Gate", "bm:hl_emerson", 0x5AC8E0, "It was lit for whoever was out late.", "Right-click: breathe, see and swim fast underwater for 5 minutes."));
		DEFS.put("axel", new Def("Harvest King's Basket", "bm:hl_axel", 0xF0902A, "There's always room for one more pumpkin.", "Right-click: pick and replant every ripe crop within 6 blocks."));
		DEFS.put("gameboy", new Def("The Extra Life", "bm:hl_gameboy", 0xB8CC4A, "It only ever found one. It gave it to you.", "Carry it: once a day, it saves you from dying."));
		DEFS.put("aristo", new Def("Letter of Good Standing", "bm:hl_aristo", 0x8A7AF0, "\"Be kind to this person. They were kind to me.\"", "Right-click: villagers treat you as a hero for 10 minutes. Works once per day."));
		DEFS.put("axiom", new Def("Heart Magnet", "bm:hl_axiom", 0x4A92E0, "It points at whatever you've dropped.", "Right-click: pull every dropped item within 20 blocks to you."));
		DEFS.put("fract", new Def("The Kindest Shard", "bm:hl_fract", 0xA8C8FF, "(it's warm. It isn't sharp. It made sure)", "Right-click: a ray of light, 32 blocks. Twice the damage to the Dread and the Vorn."));
		DEFS.put("galax", new Def("Baby's First Black Hole", "bm:hl_galax", 0xC08AF8, "\"Ba!\" (it made you one)", "Right-click: a black hole where you're looking. It drags monsters in, then goes off."));
		DEFS.put("vivi", new Def("The Interest Purse", "bm:hl_vivi", 0xE0A040, "It's warm. It's breeding.", "Right-click: earn 1 gold ingot for every 8 you're carrying, up to 16. Works once per day."));
		DEFS.put("allie", new Def("Up, Up and Oops", "bm:hl_allie", 0xFF6AB0, "It's a cape clip. It's got a rocket in it. That was a mistake.", "Right-click: shoot straight up, then glide down slowly."));
		DEFS.put("steve", new Def("The First Pickaxe", "bm:hl_steve", 0x3AC0C0, "wood. still works", "Carry it: mine faster, all the time. Right-click: light up the dark around you for a minute."));
		DEFS.put("patch", new Def("The Everything Drawer", "bm:hl_patch", 0xB070F0, "It rattles. That's how you know it's working.", "Right-click: open a crafting table anywhere. Sneak + right-click: a grindstone."));
		DEFS.put("vexis", new Def("Vexis's Silver Key", "bm:hl_vexis", 0xA0FFB0, "It opens one door. The door is wherever you are.", "Right-click: open your Ender Chest anywhere."));
		DEFS.put("zib", new Def("Donadian Distress Beacon", "bm:hl_zib", 0x3AD8C8, "The mothership knows your voice now.", "Right-click: call the Donadian fleet, even without Zib. Sneak + right-click: beam up onto a ship."));
		DEFS.put("fishy", new Def("Endless Redstone", "minecraft:redstone", 0xFF5A5A, "I say, it just keeps COMING!", "Right-click: place redstone dust. Never runs out, and drops nothing when broken."));
		DEFS.put("bloo", new Def("Bounce Cushion", "bm:hl_bloo", 0x7AB0FF, "Sat on once. Sprang back.", "Right-click: bounce high, and land softly."));
		DEFS.put("henry", new Def("Treats Pouch", "bm:hl_henry", 0xD0A070, "(he's counted them. He knows.)", "Right-click a pet: heal it fully."));
		DEFS.put("nia", new Def("Sparkle Feather", "bm:hl_nia", 0xE8C8FF, "(she caught it herself. Twice.)", "Right-click while falling: float down gently."));
		DEFS.put("glitch", new Def("Debug Compass", "minecraft:recovery_compass", 0x5AF0FF, "CTRL+Z", "Right-click: blink back to where you were 3 seconds ago."));
		DEFS.put("gdoodle", new Def("Golden Feather", "bm:hl_gdoodle", 0xFFD84A, "(HONK.)", "Right-click: calm angry bees, wolves, piglins and endermen near you."));
		DEFS.put("pearl", new Def("Lucky Shell", "bm:hl_pearl", 0xFFA8B8, "For you, boss? On the house.", "Right-click while fishing: get a bite right away."));
		DEFS.put("tul", new Def("Endless Rocket", "minecraft:firework_rocket", 0x8AC8E8, "Wind in yer sails, forever.", "Right-click while gliding: a long rocket boost. Never runs out."));
		DEFS.put("keeper", new Def("Hearthstone Signet", "bm:hl_keeper", 0xFFD070, "Somebody's always left the light on.", "Right-click: travel to any follower's room, once a day."));
		DEFS.put("chaos", new Def("Rift Marble", "bm:hl_chaos", 0xFF5AB0, "(you are here. No. You are THERE.)", "Right-click a creature: swap places with it."));
		DEFS.put("kw", new Def("Stormcaller's Rod", "bm:hl_kw", 0xA0FF7A, "Point it at whatever you're ashamed of.", "Right-click: call lightning on monsters where you look. It breaks and burns nothing."));
		DEFS.put("apo", new Def("Ouroboros Scale", "bm:hl_apo", 0x5AD08A, "One of HIS. You may weep.", "Carry it: once a day, it saves you from falling into the void."));
		DEFS.put("bender", new Def("Rat's Vault Key", "bm:hl_bender", 0xF0C860, "(he's buried something for you!)", "Right-click: open your own private stash of 27 slots."));
		DEFS.put("bones", new Def("Ossuary Whistle", "bm:hl_bones", 0xECE4D0, "(only good boys can hear it.)", "Right-click: call a Bone Hound to fight beside you for 45 seconds."));
		DEFS.put("kettle", new Def("Endless Campfire Pot", "bm:hl_kettle", 0xFFB06A, "It's NEVER all gone!", "Right-click the ground: set up a campfire for 5 minutes. Once a day, it heals everyone near it."));
		DEFS.put("pistachio", new Def("Bottomless Berry Basket", "bm:hl_pistachio", 0xFF7A8A, "I've popped a few more in. I do hope that's all right.", "Eat: sweet berries, very quickly. Never runs out."));
		// 8.3k: Full Claude-parity Bond 100 Heirlooms for all 10 new Legendary & Mythical followers
		DEFS.put("worldsend", new Def("Hourglass of the Eleventh Hour", "bm:hl_worldsend", 0xE8D48C, "Keep one extra chime in your pocket, mortal.", "Right-click: freeze nearby monsters in temporal stasis for 6s and restore 4 hearts."));
		DEFS.put("maw", new Def("Phantom Ship's Anchor", "bm:hl_maw", 0x4AD4F0, "Drop anchor anywhere, Captain—even on dry land!", "Right-click: crash a phantom anchor ahead, dragging foes together and granting ocean vigor."));
		DEFS.put("starmage", new Def("Constellation Grimoire", "bm:hl_starmage", 0xC8A8FF, "Heehee! I drew little stars in all the margins!", "Right-click: weave a starlight dome that cleanses dark debuffs, heals, and zaps nearby monsters."));
		DEFS.put("pipshark", new Def("Tide-Caller's Tooth", "bm:hl_pipshark", 0x4AB8E8, "(one sharp gleaming tooth—the whole school answers!)", "Right-click: launch a rushing school of shimmering pipsharks forward and surge ahead with speed."));
		DEFS.put("chubby", new Def("Starlight Snowglobe", "bm:hl_chubby", 0xC8F0FF, "Shake well for instant winter spirit, pal!", "Right-click: conjure a swirling frost chime that slows monsters and heals nearby allies."));
		DEFS.put("creeper", new Def("Polite Detonator", "bm:hl_creeper", 0x5CE86A, "All the dignity of a blast, none of the property damage.", "Right-click: unleash a refined emerald blast where you look that launches foes without breaking blocks."));
		DEFS.put("weevil", new Def("Orchard Flute", "bm:hl_weevil", 0xE8A84A, "¡Música para las frutas, amigo!", "Right-click: play a lively orchard melody that ripens crops & saplings within 8 blocks and heals pets."));
		DEFS.put("bloop", new Def("Abyssal Conch", "bm:hl_bloop", 0x3AD8E8, "(BWOOOOMP! The deep sea answers!)", "Right-click: emit a bioluminescent sonar pulse revealing nearby creatures and knocking back hostiles."));
		DEFS.put("kitsy", new Def("Seasonal Earth Prism", "bm:hl_kitsy", 0xFFB07A, "All four seasons humming in the palm of your hand~", "Right-click: unleash the active season's blessing (Spring, Summer, Autumn, Winter). Sneak + right-click: switch season."));
		DEFS.put("brasswork", new Def("Grand Regulator Key", "bm:hl_brasswork", 0xE8C05A, "WIND CLOCKWISE FOR MAXIMUM OPERATIONAL EFFICIENCY.", "Right-click: overclock yourself and nearby followers with Haste II, Speed II, and Strength I for 20s."));
	}
	public static final java.util.Set<String> KEYS = new java.util.LinkedHashSet<>(DEFS.keySet());
	static { KEYS.add("chef"); }
	/** the two you eat: the game sees to that (Bond100EatMixin gives them back) */
	public static boolean eaten(String key) { return key.equals("chef") || key.equals("pistachio"); }

	/** Fireproof, one to a stack, glinting, and marked as its own. */
	private static ItemStack decorate(ServerPlayer p, ItemStack it, String key, Component name, List<Component> lore) {
		it.set(DataComponents.MAX_STACK_SIZE, 1);
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		if (p != null) {
			var fireTag = p.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getOrThrow(DamageTypeTags.IS_FIRE);
			it.set(DataComponents.DAMAGE_RESISTANT, new DamageResistant(fireTag));
		}
		it.set(DataComponents.CUSTOM_NAME, name);
		it.set(DataComponents.LORE, new ItemLore(lore));
		CompoundTag t = new CompoundTag();
		t.putString(TAG, key);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		return it;
	}
	private static List<Component> lore(String word, String does, String who) {
		List<Component> l = new java.util.ArrayList<>(); l.add(Component.literal(word).withStyle(s -> s.withColor(0xE8DCC8).withItalic(true)));
		StringBuilder line = new StringBuilder(); for (String w : does.split(" ")) { if (line.length() + w.length() > 42) { String x = line.toString(); l.add(Component.literal(x).withStyle(s -> s.withColor(0x9AD0FF).withItalic(false))); line.setLength(0); } if (!line.isEmpty()) line.append(' '); line.append(w); }
		String x = line.toString(); l.add(Component.literal(x).withStyle(s -> s.withColor(0x9AD0FF).withItalic(false))); l.add(Component.empty());
		l.add(Component.literal("Bond 100 heirloom from " + who).withStyle(s -> s.withColor(0xFFE066).withItalic(false))); l.add(Component.literal("Can't be destroyed or used up. Ask for another if you lose it.").withStyle(s -> s.withColor(0x888888).withItalic(false)));
		return l;
	}
	private static Component title(String n, int c) { return Component.literal(n).withStyle(s -> s.withColor(c).withBold(true).withItalic(false)); }

	public static ItemStack make(ServerPlayer p, String key) {
		if (key.equals("chef")) return decorate(p, new ItemStack(Items.GOLDEN_CARROT), "chef", title("Chef's Endless Golden Carrot", 0xFFAA33), lore("Always crisp. ALWAYS.", "Eat: an ordinary golden carrot. Never runs out.", "the Chef"));
		Def d = DEFS.get(key); if (d == null) return ItemStack.EMPTY;
		ItemStack it = new ItemStack(eaten(key) ? Items.COOKIE : Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.parse(d.model));
		if (key.equals("pistachio")) { it.set(DataComponents.FOOD, Items.SWEET_BERRIES.components().get(DataComponents.FOOD)); it.set(DataComponents.CONSUMABLE, net.minecraft.world.item.component.Consumables.defaultFood().consumeSeconds(0.5f).build()); }
		else it.set(DataComponents.USE_COOLDOWN, new net.minecraft.world.item.component.UseCooldown(1, java.util.Optional.of(net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "hl_" + key))));
		String who = Ties.name(key); return decorate(p, it, key, title(d.name, d.color), lore(d.word, d.does, key.equals("chaos") ? "the Gem of Chaos" : who.startsWith("The ") ? "the " + who.substring(4) : who));
	}
	public static void giveChefCarrot(ServerPlayer p) { Life.give(p, make(p, "chef")); }

	/** Called when a ServerPlayer finishes eating a Bond 100 food item. Restores it into the exact hand it was held in. */
	public static void restoreAfterEat(ServerPlayer p, InteractionHand hand, ItemStack before) {
		String key = keyOf(before);
		if (!eaten(key)) return;
		ItemStack fresh = before.copyWithCount(1);
		if (p.getItemInHand(hand).isEmpty()) {
			p.setItemInHand(hand, fresh);
		} else if (!keyOf(p.getItemInHand(hand)).equals(key)) {
			Life.give(p, fresh);
		}
	}

	public static boolean has(ServerPlayer p, String key) {
		var inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (key.equals(keyOf(inv.getItem(i)))) return true;
		}
		var ec = p.getEnderChestInventory();
		for (int i = 0; i < ec.getContainerSize(); i++) {
			if (key.equals(keyOf(ec.getItem(i)))) return true;
		}
		return false;
	}
}
