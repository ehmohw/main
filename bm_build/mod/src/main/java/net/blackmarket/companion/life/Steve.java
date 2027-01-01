package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import net.blackmarket.companion.body.Bodies;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.message.v1.ServerMessageEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;

import net.blackmarket.companion.ui.Page;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.WeakHashMap;

/**
 * 5.7: STEVE. The owner: "Add Steve as a follower, who you can rename. ... He helps you battle as a regular MC player would, with swords, shield, armor, etc. He can also fish with you for double loot. Or mine with you in caves (a mode that must be toggled, so
 * he doesn't mine blocks you don't want him to). He has an extra inventory that you can use to store and hold items, and also where you can change his armor and equipment. Recruitable early game by typing "Where's Steve?" In the chat. Can be resummoned if the
 * item is lost."
 *   His things (54 slots, kept by player whether he's out or not): the top row's what he wears and uses (HEAD CHEST LEGS FEET WEAPON SHIELD PICK ROD), the rest's yours. What he has on is drawn over him (steve_art.armor, on each limb's own bone) and counts:
 *   armor and its enchantments on the way in, the weapon's damage and its enchantments on the way out, a shield now and then. It wears, slowly.
 *   Mining (off till it's on): Ores, or whatever kind of block you broke last. Only down where there's no sky, only what's bare to the air and near you, by your own rules (Fabric's block break events), with the pick you gave him.
 *   Fishing: with a rod, by you, while your line's in the water, whatever you catch he catches as well.
 *   His page is on his front page (ui/Page). Kept in bmcompanion_steve.json.
 */
public final class Steve {
	private Steve() {}
	static final int CODE = net.blackmarket.companion.ui.Page.VENUES + 1; static final String KEY = "steve";
	static final int HEAD = 0, CHEST = 1, LEGS = 2, FEET = 3, WEAPON = 4, SHIELD = 5, PICK = 6, ROD = 7;
	private static final String[] ROW = { "helmet", "chest", "legs", "boots", "weapon", "shield", "pickaxe", "fishing rod" };
	/** his other skins (steve_art.skins): what the model's end is, and what it's called */
	private static final String[][] SKINS = { { "", "Steve" }, { "alex", "Alex" }, { "suit", "Suit" }, { "ari", "Ari" }, { "efe", "Efe" }, { "kai", "Kai" }, { "makena", "Makena" }, { "noor", "Noor" }, { "sunny", "Sunny" }, { "zuri", "Zuri" },
		{ "zombie", "Zombie" }, { "husk", "Husk" }, { "drowned", "Drowned" }, { "frostbite", "Frostbite" }, { "skeleton", "Skeleton" }, { "stray", "Stray" }, { "bogged", "Bogged" }, { "parched", "Parched" }, { "wither", "Wither Skeleton" } };
	private static final class Kept { String name = "", skin = ""; int mine; JsonElement bag; }
	private static Map<String, Kept> data = new HashMap<>(); private static MinecraftServer from; private static Path file; private static boolean dirty;
	private static final Gson GSON = new Gson();
	private static final Map<UUID, SimpleContainer> BAG = new HashMap<>();
	private static final Map<UUID, Block> LAST_BROKE = new HashMap<>();
	private static final class At { final Map<String, Props.Prop> on = new HashMap<>(); final Map<String, String> what = new HashMap<>(); BlockPos ore; int dig = -1, hits, next, swung, shield, fish, said; float progress; boolean fishing; ItemStack hand = ItemStack.EMPTY; double armor = -1, tough = -1; }
	private static final Map<TamableAnimal, At> ALL = new WeakHashMap<>();
	private static boolean inner;

	// ================================================================ kept
	private static void load() {
		MinecraftServer s = Life.server; if (s == null || from == s) return;
		from = s; data = new HashMap<>(); BAG.clear(); dirty = false; file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_steve.json");
		try { if (Files.exists(file)) { Map<String, Kept> d = GSON.fromJson(Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, Kept>>() {}.getType()); if (d != null) data = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Steve's things didn't load", e); }
	}
	private static void save() {
		if (from == null || !dirty) return;
		for (var e : BAG.entrySet()) data.computeIfAbsent(e.getKey().toString(), k -> new Kept()).bag = Bags.write(from, e.getValue());
		try { Files.createDirectories(file.getParent()); Path t = file.resolveSibling(file.getFileName() + ".tmp"); Files.writeString(t, GSON.toJson(data)); Files.move(t, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); dirty = false; }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Steve's things didn't save", e); }
	}
	static void stopping() { save(); BAG.clear(); ALL.clear(); LAST_BROKE.clear(); from = null; }
	private static Kept of(String owner) { load(); return data.computeIfAbsent(owner, k -> new Kept()); }
	private static SimpleContainer bag(ServerPlayer p) {
		load(); return BAG.computeIfAbsent(p.getUUID(), u -> { SimpleContainer c = new SimpleContainer(54) { @Override public void setChanged() { super.setChanged(); dirty = true; } }; Bags.read(from, of(p.getStringUUID()).bag, c); return c; });
	}
	/** (Speech, Front, Bubbles) what you call him: "" if you've left it alone */
	public static String name(String owner) { if (owner == null) return ""; load(); Kept k = data.get(owner); return k == null || k.name == null ? "" : k.name; }
	static String known(String owner) { String n = name(owner); return n.isEmpty() ? "Steve" : n; }
	private static String called(ServerPlayer p) { String n = name(p.getStringUUID()); return n.isEmpty() ? "Steve" : n; }
	private static String whose(TamableAnimal f) { Life.S st = Life.STATES.get(f); return st == null ? null : Footwear.who(st); }
	private static boolean has(ServerPlayer p) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if ("grass_block_steve".equals(ChaosGem.bmId(p.getInventory().getItem(i)))) return true; return false; }
	/** (Glue.beforeSend) the pack's just put his own face on: it's the skin's, before anybody sees */
	public static void each(ServerLevel lv) {
		for (Life.S st : Life.STATES.values()) if (st.r.key.equals(KEY) && st.f.level() == lv && !st.f.isRemoved() && Bodies.of(st.f) instanceof Bodies.Body b) for (Display q : b.parts) if (q instanceof Display.ItemDisplay d && !d.isRemoved()) again(d, st.f);
	}
	private static void again(TamableAnimal f) { if (f.level() instanceof ServerLevel lv) each(lv); }
	private static void again(Display.ItemDisplay d, TamableAnimal f) {
		var id = ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); if (id == null || !id.getPath().startsWith("sv_")) return;
		String o = whose(f), p = id.getPath(); Kept k = o == null || from == null ? null : data.get(o); String skin = k == null || k.skin == null ? "" : k.skin, was = UNDER.get(d);
		if (!p.contains("_s") || p.endsWith("_sh")) UNDER.put(d, was = p); if (was == null) was = p.replaceFirst("_s[a-z]+$", "");
		String to = skin.isEmpty() ? was : was.replaceFirst("(_red|_grn|_blk|_sh|_c\\d+)$", "") + "_s" + skin; if (!to.equals(p) && Seat.has(to)) ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$set(Seat.as(d, to));
	}
	private static final Map<Display, String> UNDER = new WeakHashMap<>();
	/** (Footwear.map: every part of him, as it's written) his skin, over whatever shirt he has */
	static String skin(Display.ItemDisplay d, String model) {
		if (!model.startsWith("sv_")) return model;
		TamableAnimal f = d.getVehicle() instanceof TamableAnimal t ? t : null; String o = f == null ? null : whose(f); Kept k = o == null || from == null ? null : data.get(o); if (k == null || k.skin == null || k.skin.isEmpty()) return model;
		String m = model.replaceFirst("(_red|_grn|_blk|_sh|_c\\d|_s[a-z]+)$", "") + "_s" + k.skin; return Seat.has(m) ? m : model;
	}

	// ================================================================ "Where's Steve?"
	static void init() {
		ServerMessageEvents.CHAT_MESSAGE.register((msg, p, bound) -> {
			String t = msg.signedContent().toLowerCase(java.util.Locale.ROOT).replaceAll("[^a-z ]", "").strip();
			if (!t.equals("wheres steve") && !t.equals("where is steve")) return;
			Duo.later(24, () -> where(p));
		});
		PlayerBlockBreakEvents.AFTER.register((lv, p, pos, st, be) -> { if (!lv.isClientSide()) LAST_BROKE.put(p.getUUID(), st.getBlock()); });
		// (his weapon: what it does over and above the pack's blow. Then his shield)
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, taken, blocked) -> {
			if (inner || blocked || !(src.getEntity() instanceof TamableAnimal f) || !Crewed.key(f).equals(KEY) || !(f.getOwner() instanceof ServerPlayer p) || !(e.level() instanceof ServerLevel lv) || !e.isAlive()) return;
			ItemStack w = bag(p).getItem(WEAPON); if (w.isEmpty()) return;
			float n = weapon(w) - 1; n = EnchantmentHelper.modifyDamage(lv, w, e, src, n); if (n <= 0.5f) return;
			inner = true; try { int was = e.getInvulnerableTime(); e.setInvulnerableTime(0); e.hurtServer(lv, src, n * 0.7f); e.setInvulnerableTime(was); EnchantmentHelper.doPostAttackEffectsWithItemSource(lv, e, src, w); } finally { inner = false; }
			wear(lv, p, WEAPON, 1);
		});
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((e, src, n) -> {
			if (!(e instanceof TamableAnimal f) || !Crewed.key(f).equals(KEY) || !(f.getOwner() instanceof ServerPlayer p) || src.getDirectEntity() == null || !(f.level() instanceof ServerLevel lv)) return true;
			At a = at(f); if (bag(p).getItem(SHIELD).isEmpty() || Life.now < a.shield || !Life.chance(0.45)) { for (int i = 0; i < 4; i++) if (Life.chance(0.5)) wear(lv, p, i, 1); return true; }
			a.shield = Life.now + 40; Life.at(f, "function bm:p311/pose/block"); Life.at(f, "playsound minecraft:item.shield.block neutral @a[distance=..16] ~ ~ ~ 0.9 1"); wear(lv, p, SHIELD, 1); return false;
		});
	}
	private static float weapon(ItemStack w) {
		double[] n = { 1 }; var m = w.get(DataComponents.ATTRIBUTE_MODIFIERS); if (m != null) m.forEach(EquipmentSlot.MAINHAND, (a, x) -> { if (a.equals(Attributes.ATTACK_DAMAGE) && x.operation() == AttributeModifier.Operation.ADD_VALUE) n[0] += x.amount(); }); return (float) n[0];
	}
	private static void wear(ServerLevel lv, ServerPlayer p, int slot, int by) {
		SimpleContainer c = bag(p); ItemStack it = c.getItem(slot); if (!it.isDamageableItem()) return;
		it.hurtAndBreak(by, lv, null, x -> { p.sendOverlayMessage(Component.literal(called(p) + "'s " + ROW[slot] + " broke.").withColor(0xFFB060)); Life.at(p, "playsound minecraft:entity.item.break neutral @s ~ ~ ~ 0.8 1"); }); c.setChanged();
	}
	/** the floor there, near this height: with room for him on it. NaN: none */
	private static double ground(ServerLevel lv, double x, double y, double z) {
		for (int i : new int[] { 0, -1, 1, -2, 2, -3, 3, -4, -5, -6, -7, -8 }) {
			BlockPos b = BlockPos.containing(x, y + i, z); var in = lv.getBlockState(b).getCollisionShape(lv, b); var under = lv.getBlockState(b.below()).getCollisionShape(lv, b.below()); double top = !in.isEmpty() ? in.max(Direction.Axis.Y) : 0;
			if (top > 0.6 || in.isEmpty() && (under.isEmpty() || under.max(Direction.Axis.Y) < 0.99) && top == 0 || !lv.getBlockState(b.above()).getCollisionShape(lv, b.above()).isEmpty() || !lv.getFluidState(b).isEmpty()) continue;
			return b.getY() + top;
		}
		return Double.NaN;
	}
	private static void where(ServerPlayer p) {
		if (p.isRemoved() || !p.isAlive()) return;
		for (Life.S s : Life.crew(p)) if (s.r.key.equals(KEY)) { Life.sayText(s, "right here lol", Chatter.Kind.ANSWER); return; }
		if (Rooms.LIVE.values().stream().anyMatch(l -> l.r.key.equals(KEY) && l.host != null && l.r.owner.equals(p.getStringUUID()) && l.host.distanceTo(p) < 24)) { p.sendSystemMessage(Component.literal(called(p) + ": here")); return; }
		if (p.entityTags().contains("bm.zvmet")) {
			if (has(p) || packed(p)) { p.sendSystemMessage(Component.literal("<" + called(p) + "> you have my block. use the block").withColor(0xE8E8E8)); return; }
			Life.at(p, "loot give @s loot bm:items/grass_block_steve"); p.sendSystemMessage(Component.literal("<" + called(p) + "> you dropped this lol").withColor(0xE8E8E8)); return;
		}
		p.sendSystemMessage(Component.literal("Steve joined the game").withColor(0xFFFF55));
		Vec3 l = p.getLookAngle(); double n = Math.max(0.01, Math.sqrt(l.x * l.x + l.z * l.z)); double sx = p.getX() + l.x / n * 3, sz = p.getZ() + l.z / n * 3, sy = ground(p.level(), sx, p.getY(), sz); if (Double.isNaN(sy)) { sx = p.getX(); sz = p.getZ(); sy = ground(p.level(), sx, p.getY(), sz); if (Double.isNaN(sy)) sy = p.getY(); }          // (6.1, the owner: "Steve is floating when he summoned": it was at your own height, whatever the ground did)
		String at = String.format(java.util.Locale.ROOT, "%.2f %.3f %.2f", sx, sy, sz);
		Life.at(p, "execute positioned " + at + " run function bm:p311/enc/place"); Life.at(p, "execute unless entity @e[type=minecraft:interaction,tag=bm.zvenc,distance=..64] run function bm:p311/enc/spawn");
		Duo.later(30, () -> p.sendSystemMessage(Component.literal("<Steve> hey. you called? (right-click me)").withColor(0xE8E8E8)));
	}
	private static boolean packed(ServerPlayer p) { return net.blackmarket.companion.body.Keep.on(p, "bm.zvpet"); }

	// ================================================================ each tick
	private static At at(TamableAnimal f) { return ALL.computeIfAbsent(f, k -> new At()); }
	/** (Life, each tick) */
	static void run() {
		if (Life.now % 600 == 40) save();
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals(KEY) || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv)) continue;
			String o = Footwear.who(st); ServerPlayer p = o == null ? null : lv.getServer().getPlayerList().getPlayer(UUID.fromString(o)); if (p == null) continue;
			At a = at(st.f);
			if (Life.now % 5 == 0) { gear(p, st, lv, a); stats(p, st.f, lv, a); }
			if (st.f.getOwner() != p) continue;
			fish(p, st, lv, a); mine(p, st, lv, a);
		}
	}

	// ---------------------------------------------------------------- what he has on, for show
	private static final String[] MAT = { "leather", "copper", "chainmail", "iron", "golden", "diamond", "netherite", "turtle" };
	private static String material(ItemStack it) { String id = BuiltInRegistries.ITEM.getKey(it.getItem()).getPath(); for (String m : MAT) if (id.startsWith(m + "_")) return m.equals("golden") ? "gold" : m.equals("turtle") ? "turtle_scute" : m; return ""; }
	private static final String[][] ON = { { "head" }, { "body", "armr", "arml" }, { "body", "legr", "legl" }, { "legr", "legl" } }; private static final String[] SLOT = { "head", "chest", "legs", "feet" };
	private static void gear(ServerPlayer p, Life.S st, ServerLevel lv, At a) {
		SimpleContainer c = bag(p); Map<String, ItemStack> want = new HashMap<>(); boolean sleeping = st.lying != 0, home = st.f.entityTags().contains(Rooms.PET);
		if (!sleeping && !home) for (int i = 0; i < 4; i++) {
			ItemStack it = c.getItem(i); String m = material(it); if (m.isEmpty()) continue;
			for (String part : ON[i]) { ItemStack q = Props.stack("bm:sa_" + m + "_" + SLOT[i] + "_" + part); if (it.has(DataComponents.DYED_COLOR)) q.set(DataComponents.DYED_COLOR, it.get(DataComponents.DYED_COLOR)); if (it.hasFoil()) q.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); want.put(SLOT[i] + ":" + part, q); }
		}
		ItemStack hand = sleeping ? ItemStack.EMPTY : a.fishing ? c.getItem(ROD) : a.ore != null ? c.getItem(PICK) : home ? ItemStack.EMPTY : c.getItem(WEAPON);
		if (!hand.isEmpty() && st.sat.isEmpty()) want.put("hand:armr", hand.copyWithCount(1)); if (!sleeping && !home && !c.getItem(SHIELD).isEmpty()) want.put("off:arml", c.getItem(SHIELD).copyWithCount(1));
		for (String k : List.copyOf(a.on.keySet())) { Props.Prop q = a.on.get(k); if (!want.containsKey(k) || q.done || q.e == null || q.e.isRemoved() || q.bone == null || q.bone.isRemoved()) { q.discard(); a.on.remove(k); a.what.remove(k); } }
		for (var e : want.entrySet()) {
			String part = e.getKey().substring(e.getKey().indexOf(':') + 1), look = e.getValue().toString() + e.getValue().get(DataComponents.ITEM_MODEL) + e.getValue().hasFoil() + e.getValue().get(DataComponents.DYED_COLOR); if (look.equals(a.what.get(e.getKey()))) continue;
			Display.ItemDisplay bone = Seat.part(st.f, part); if (bone == null) continue;
			ItemStack it = e.getValue(); CompoundTag t = new CompoundTag(); boolean held = e.getKey().startsWith("hand") || e.getKey().startsWith("off"), shield = e.getKey().startsWith("off");
			// 8.2n: Match vanilla ItemInHandLayer orientation (+90° X in ItemDisplay's Y-up/Z-forward bone frame so weapons/tools point forward & right-side up out of Steve's fist)
			t.putString("a", st.r.pre + part); t.putBoolean("bmwear", true); t.putFloat("s", held ? shield ? 0.95f : 0.9f : 1f); t.putFloat("x", shield ? -0.17f : held ? -0.06f : 0f); t.putFloat("y", held ? shield ? -0.42f : -0.52f : 0f); t.putFloat("z", held ? shield ? 0f : 0.08f : 0f); if (held && !shield) t.putFloat("rx", 90f);
			it = it.copy(); CustomData.set(DataComponents.CUSTOM_DATA, it, t); it.remove(DataComponents.LORE);
			Props.Prop q = a.on.get(e.getKey());
			if (q == null) { q = new Props.Prop(); q.bone = bone; q.landed = true; q.t0 = Life.now; q.dur = Integer.MAX_VALUE; q.from = bone.position(); q.e = Props.spawn(lv, bone.position(), held ? Props.WORN.replace("item_display:\"none\"", shield ? "item_display:\"thirdperson_lefthand\"" : "item_display:\"thirdperson_righthand\"") : Props.WORN); if (q.e == null) continue; q.e.setYRot(bone.getYRot()); Props.ALL.add(q); a.on.put(e.getKey(), q); Bodies.soon(); }
			q.e.getSlot(0).set(it); a.what.put(e.getKey(), look);
		}
	}
	private static final Identifier ARMOR = Identifier.fromNamespaceAndPath("bm", "steve_armor"), TOUGH = Identifier.fromNamespaceAndPath("bm", "steve_toughness");
	private static void stats(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		SimpleContainer c = bag(p); double[] n = new double[2]; EquipmentSlot[] es = { EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET }; int prot = 0; var ench = lv.registryAccess().lookupOrThrow(Registries.ENCHANTMENT);
		for (int i = 0; i < 4; i++) { ItemStack it = c.getItem(i); if (it.isEmpty()) continue; var m = it.get(DataComponents.ATTRIBUTE_MODIFIERS); if (m != null) m.forEach(es[i], (x, y) -> { if (x.equals(Attributes.ARMOR)) n[0] += y.amount(); if (x.equals(Attributes.ARMOR_TOUGHNESS)) n[1] += y.amount(); }); prot += EnchantmentHelper.getItemEnchantmentLevel(ench.getOrThrow(Enchantments.PROTECTION), it); }
		double ar = n[0] + prot * 0.75, to = n[1]; if (ar == a.armor && to == a.tough) return; a.armor = ar; a.tough = to;
		var x = f.getAttribute(Attributes.ARMOR); if (x != null) { x.removeModifier(ARMOR); if (ar > 0) x.addTransientModifier(new AttributeModifier(ARMOR, ar, AttributeModifier.Operation.ADD_VALUE)); }
		var y = f.getAttribute(Attributes.ARMOR_TOUGHNESS); if (y != null) { y.removeModifier(TOUGH); if (to > 0) y.addTransientModifier(new AttributeModifier(TOUGH, to, AttributeModifier.Operation.ADD_VALUE)); }
	}

	// ---------------------------------------------------------------- fishing, when you do
	private static void fish(ServerPlayer p, Life.S st, ServerLevel lv, At a) {
		boolean can = p.fishing != null && p.fishing.isInWater() && !bag(p).getItem(ROD).isEmpty() && st.f.getTarget() == null && st.f.distanceTo(p) < 10 && st.lying == 0;
		if (can && !a.fishing) { a.fishing = true; a.fish = Life.now; Life.at(st.f, "playsound minecraft:entity.fishing_bobber.throw neutral @a[distance=..12] ~ ~ ~ 0.5 1"); if (Life.now - a.said > 6000) { a.said = Life.now; Life.sayText(st, Life.chance(0.5) ? "fishing? im in" : "ok whoever gets the nautilus shell", Chatter.Kind.REACT); } }
		if (!can && a.fishing && p.fishing == null) a.fishing = false;
		if (a.fishing) { st.lookId = p.fishing == null ? p.getId() : p.fishing.getId(); st.lookUntil = Life.now + 10; if (Life.now % 20 == 0) Life.at(st.f, "function bm:p311/pose/fish"); }
	}
	/** (FishedMixin: what your line's just brought in) and the same again, on his */
	public static void caught(ServerPlayer p, ItemStack it) {
		for (Life.S s : Life.crew(p)) if (s.r.key.equals(KEY) && at(s.f).fishing && !it.isEmpty()) {
			ItemStack left = bagIn(p, it.copy()); if (!left.isEmpty()) Life.give(p, left); wear((ServerLevel) p.level(), p, ROD, 1); Life.at(s.f, "playsound minecraft:entity.fishing_bobber.retrieve neutral @a[distance=..12] ~ ~ ~ 0.6 1.1"); Life.at(s.f, "particle minecraft:splash ~ ~0.5 ~ 0.3 0.2 0.3 0.1 12");
			p.sendOverlayMessage(Component.literal(called(p) + " caught ").withColor(0x9AD8FF).append(it.getHoverName()).append(Component.literal(", too.").withColor(0x9AD8FF)));
		}
	}
	/** into the part of his bag that's yours */
	private static ItemStack bagIn(ServerPlayer p, ItemStack it) {
		SimpleContainer c = bag(p); for (int pass = 0; pass < 2; pass++) for (int i = 9; i < 54 && !it.isEmpty(); i++) { ItemStack q = c.getItem(i); if (pass == 0 && !q.isEmpty() && ItemStack.isSameItemSameComponents(q, it) && q.getCount() < q.getMaxStackSize()) { int n = Math.min(it.getCount(), q.getMaxStackSize() - q.getCount()); q.grow(n); it.shrink(n); c.setChanged(); } else if (pass == 1 && q.isEmpty()) { c.setItem(i, it.copy()); it.setCount(0); } }
		return it;
	}

	// ---------------------------------------------------------------- mining, when he's told to
	private static boolean ore(BlockState b) { String id = BuiltInRegistries.BLOCK.getKey(b.getBlock()).getPath(); return id.endsWith("_ore") || id.equals("ancient_debris") || id.equals("amethyst_cluster") || id.equals("glowstone") || id.equals("raw_iron_block") || id.equals("raw_copper_block"); }
	private static void mine(ServerPlayer p, Life.S st, ServerLevel lv, At a) {
		int mode = of(p.getStringUUID()).mine; ItemStack pick = bag(p).getItem(PICK); TamableAnimal f = st.f;
		if (mode == 0 || pick.isEmpty() || f.getTarget() != null || st.lying != 0 || a.fishing || p.isPassenger()) { a.ore = null; return; }
		if (a.ore == null) {
			if (Life.now < a.next || !Life.free(st)) return; a.next = Life.now + 24;
			if (lv.dimension() == net.minecraft.world.level.Level.OVERWORLD && lv.getBrightness(LightLayer.SKY, f.blockPosition()) > 0 || f.distanceTo(p) > 12) return;
			Block same = LAST_BROKE.get(p.getUUID()); double best = 1e9; BlockPos at = null;
			for (BlockPos b : BlockPos.betweenClosed(p.blockPosition().offset(-7, -3, -7), p.blockPosition().offset(7, 4, 7))) {
				BlockState s = lv.getBlockState(b); if (s.isAir() || !(mode == 1 ? ore(s) : same != null && s.is(same) && s.is(BlockTags.MINEABLE_WITH_PICKAXE)) || s.hasBlockEntity() || s.getDestroySpeed(lv, b) < 0 || s.requiresCorrectToolForDrops() && !pick.isCorrectToolForDrops(s)) continue;
				if (b.below().equals(p.blockPosition().below()) || b.equals(p.blockPosition().below()) || b.equals(f.blockPosition().below())) continue;                    // (never out from under anybody)
				boolean bare = false; for (Direction d : Direction.values()) if (lv.getBlockState(b.relative(d)).isAir()) { bare = true; break; } double far = b.distSqr(f.blockPosition()); if (bare && far < best) { best = far; at = b.immutable(); }
			}
			if (at == null) { a.next = Life.now + 60; return; } a.ore = at; a.dig = Life.now + 160; a.progress = 0; Life.go(st, Vec3.atCenterOf(at), 2.4, 1.1); return;
		}
		BlockState s = lv.getBlockState(a.ore); if (s.isAir() || Life.now > a.dig || a.ore.distSqr(p.blockPosition()) > 196) { a.ore = null; a.next = Life.now + 30; return; }
		Vec3 c = Vec3.atCenterOf(a.ore);
		if (f.getEyePosition().distanceTo(c) > 4.6) { if (Life.now % 20 == 0) Life.go(st, c, 2.4, 1.1); return; }
		Life.letGo(st); f.getNavigation().stop(); float yaw = (float) Math.toDegrees(Math.atan2(-(c.x - f.getX()), c.z - f.getZ())); Life.hold(st, yaw, 6); f.setYRot(yaw); f.yBodyRot = yaw; f.setYHeadRot(yaw);
		BlockPos hit = a.ore; if (Life.now % 8 == 0) { Life.at(f, "function bm:p311/pose/" + ((a.hits++ & 1) == 0 ? "mine_up" : "mine")); lv.levelEvent(null, 2001, a.ore, 0); s.getSounds(lv).hitSound().ifPresent(h -> lv.playSound(null, hit, h.value(), net.minecraft.sounds.SoundSource.BLOCKS, 0.4f, 0.8f)); }
		int eff = EnchantmentHelper.getItemEnchantmentLevel(lv.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), pick); float speed = pick.getDestroySpeed(s); if (speed > 1 && eff > 0) speed += eff * eff + 1;
		a.progress += speed / Math.max(0.1f, s.getDestroySpeed(lv, a.ore)) / 34f; lv.destroyBlockProgress(f.getId(), a.ore, Math.min(9, (int) (a.progress * 10))); if (a.progress < 1) return;
		lv.destroyBlockProgress(f.getId(), a.ore, -1); BlockPos b = a.ore; a.ore = null; a.next = Life.now + 12;
		if (!p.mayInteract(lv, b) || !PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(lv, p, b, s, null)) { a.next = Life.now + 200; return; }
		List<ItemStack> drops = Block.getDrops(s, lv, b, null, f, pick); lv.destroyBlock(b, false, f); for (ItemStack d : drops) { ItemStack left = bagIn(p, d); if (!left.isEmpty()) Block.popResource(lv, b, left); } wear(lv, p, PICK, 1);
		if (Life.now - a.said > 5000 && ore(s) && Life.chance(0.3)) { a.said = Life.now; Life.sayText(st, List.of("got it", "more over here", "fortune 3 when", "nice vein").get(Rooms.rnd(4)), Chatter.Kind.REACT); }
	}

	// ================================================================ his page
	static ActionButton front() { return Hearts.btn(Component.literal("Steve's setup").withColor(0x5AD0C8), "His bag, armor, mining, skin and name.", CODE, 200); }
	static boolean action(ServerPlayer p, int c) { if (c != CODE) return false; if (p.entityTags().contains("bm.zvmet")) page(p); return true; }
	private static void page(ServerPlayer p) {
		Kept k = of(p.getStringUUID()); String n = called(p), skin = "Steve"; int in = 0; for (int i = 9; i < 54; i++) if (!bag(p).getItem(i).isEmpty()) in++; for (String[] s : SKINS) if (s[0].equals(k.skin)) skin = s[1];
		new Page(n, 0x00A8A8).text("Give him a fishing rod and he fishes when you do, for double the catch. Lost his block? Say \"Where's Steve?\" in chat.")
			.button("Bag and gear: " + in + "/45", 0xFFE08A, "Open " + n + "'s inventory. The top row is what he uses: helmet, chest, legs, boots, weapon, shield, pickaxe, fishing rod.", Steve::open)
			.button("Mining: " + (k.mine == 0 ? "Off" : k.mine == 1 ? "Ores" : "Same as me"), k.mine == 0 ? 0xB0B0B0 : 0x7AFF7A, "Underground, he mines with the pickaxe you give him and puts it in his bag. Ores: only ores. Same as me: the kind of block you broke last. Click to change.", q -> {
				Kept w = of(q.getStringUUID()); w.mine = (w.mine + 1) % 3; dirty = true; page(q); if (w.mine > 0 && bag(q).getItem(PICK).isEmpty()) q.sendOverlayMessage(Component.literal("Put a pickaxe in the seventh slot of his top row.").withColor(0xFFE08A)); })
			.button("Skin: " + skin, 0x9AD0FF, "Click to choose how he looks.", Steve::skins).button("Name: " + n, 0xE8E8E8, "Click to rename him.", Steve::ask).show(p, 2);
	}
	private static void skins(ServerPlayer p) {
		Kept k = of(p.getStringUUID()); Page g = new Page(called(p) + "'s Skins", 0x00A8A8).wide(130).button("Back", 0xFFD098, "Go back to his page.", Steve::page);
		for (String[] s : SKINS) { boolean on = s[0].equals(k.skin == null ? "" : k.skin); g.button(s[1], on ? 0x7AFF7A : 0xE8E8E8, on ? "He's wearing this one." : "Click to wear this skin.", q -> {
			of(q.getStringUUID()).skin = s[0]; dirty = true; for (Life.S x : Life.crew(q)) if (x.r.key.equals(KEY)) { again(x.f); Life.particles(x.f, "minecraft:poof", 14); Life.at(x.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.7 1.2"); } skins(q); }); }
		g.show(p, 3);
	}
	private static void ask(ServerPlayer p) { String w = called(p).replace("\\", "").replace("\"", ""); Life.at(p, "dialog show @s {type:\"minecraft:confirmation\",title:\"Name\",body:{type:\"minecraft:plain_message\",contents:\"What do you want to call him? Leave it empty for Steve.\"},inputs:[{type:\"minecraft:text\",key:\"n\",label:\"Name\",initial:\"" + w + "\",max_length:24}],yes:{label:\"Save\",action:{type:\"minecraft:dynamic/run_command\",template:\"/bmcompanion steve name $(n)\"}},no:{label:\"Cancel\"}}"); }
	/** (/bmcompanion steve name ...: that page) */
	public static void rename(ServerPlayer p, String n) { if (!p.entityTags().contains("bm.zvmet")) return; n = n.replaceAll("[\\p{Cntrl}§]", "").strip(); of(p.getStringUUID()).name = n.equalsIgnoreCase("steve") ? "" : n.substring(0, Math.min(24, n.length())); dirty = true; p.sendOverlayMessage(Component.literal("He's called " + called(p) + " now.").withColor(0x5AD0C8)); }

	/** his bag: six rows, and the top one takes only what goes there */
	private static void open(ServerPlayer p) { SimpleContainer c = bag(p); p.openMenu(new SimpleMenuProvider((id, inv, q) -> new Bag(id, inv, c), Component.literal(called(p) + ": helmet, chest, legs, boots, weapon..."))); Life.at(p, "playsound minecraft:block.chest.open neutral @s ~ ~ ~ 0.5 1.1"); }
	private static boolean fits(int slot, ItemStack it) {
		return switch (slot) { case HEAD -> eq(it, EquipmentSlot.HEAD); case CHEST -> eq(it, EquipmentSlot.CHEST) && !it.is(Items.ELYTRA); case LEGS -> eq(it, EquipmentSlot.LEGS); case FEET -> eq(it, EquipmentSlot.FEET); case SHIELD -> it.is(Items.SHIELD); case PICK -> it.is(ItemTags.PICKAXES); case ROD -> it.is(Items.FISHING_ROD);
			case WEAPON -> it.is(ItemTags.SWORDS) || it.is(ItemTags.AXES) || it.is(Items.TRIDENT) || it.is(Items.MACE) || it.is(ItemTags.SPEARS); default -> false; };
	}
	private static boolean eq(ItemStack it, EquipmentSlot s) { var e = it.get(DataComponents.EQUIPPABLE); return e != null && e.slot() == s && !material(it).isEmpty(); }
	private static final class Bag extends AbstractContainerMenu {
		private final SimpleContainer c;
		Bag(int id, Inventory inv, SimpleContainer c) {
			super(MenuType.GENERIC_9x6, id); this.c = c;
			for (int i = 0; i < 54; i++) { int n = i; addSlot(new Slot(c, i, 8 + i % 9 * 18, 18 + i / 9 * 18, Slot.Section.CONTAINER) { @Override public boolean mayPlace(ItemStack it) { return n >= 9 || fits(n, it); } @Override public int getMaxStackSize() { return n >= 9 ? super.getMaxStackSize() : 1; } }); }
			addStandardInventorySlots(inv, 8, 140);
		}
		@Override public boolean stillValid(Player p) { return true; }
		@Override public ItemStack quickMoveStack(Player p, int i) {
			Slot s = slots.get(i); if (!s.hasItem()) return ItemStack.EMPTY; ItemStack it = s.getItem(), was = it.copy();
			if (i < 54) { if (!moveItemStackTo(it, 54, slots.size(), true)) return ItemStack.EMPTY; }
			else { boolean put = false; for (int n = 0; n < 8 && !put; n++) if (fits(n, it) && !slots.get(n).hasItem()) { slots.get(n).set(it.split(1)); put = true; } if (!put && !moveItemStackTo(it, 9, 54, false)) return ItemStack.EMPTY; }
			if (it.isEmpty()) s.set(ItemStack.EMPTY); else s.setChanged(); return was;
		}
	}
}
