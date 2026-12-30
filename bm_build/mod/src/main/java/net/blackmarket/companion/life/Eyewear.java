package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.body.Crew;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.LevelResource;

/**
 * 3.8a: GLASSES AND SUNGLASSES. The owner: "sunglasses, regular glasses ... these carry over to when they're active followers ... make sure it scales for larger followers". A pair's picked off the page (the "Glasses" button on a room frame's page, or
 * in the drawer: a loom), and handed to them: right-click, and it's on, at home and out with you, till it's swapped for another or taken off. Anybody can wear any of them.
 * It's worn as a costume is (Holidays.dress; ClientBodies.fitted): a display on the head's own bone, at a place and a size read from data/bmcompanion/eyes.json (eyewear_art.py): where that very head's eyes are, and how far apart.
 * Who has what on is kept with the world: bmcompanion_eyewear.json.
 */
public final class Eyewear {
	private Eyewear() {}

	public static final int CODE = 99900, LAST = 99929;
	private static final Map<String, String> ALL = new LinkedHashMap<>();
	static {
		ALL.put("round_gold", "Round Gold Glasses"); ALL.put("round_black", "Round Black Glasses"); ALL.put("slim_black", "Slim Black Glasses"); ALL.put("square_black", "Square Black Glasses"); ALL.put("square_red", "Square Red Glasses"); ALL.put("cat_purple", "Purple Cat-Eye Glasses"); ALL.put("half_silver", "Silver Half-Moon Glasses");
		ALL.put("sun_black", "Black Sunglasses"); ALL.put("sun_aviator", "Gold Aviators"); ALL.put("sun_white", "White Sunglasses"); ALL.put("sun_heart", "Heart Sunglasses"); ALL.put("sun_pixel", "Pixel Shades");
	}
	private static final int[] COLORS = { 0xF0D080, 0xB8B8C8, 0xA8A8B8, 0xB8B8C8, 0xFF9A9A, 0xC8A0F0, 0xD8DCE8, 0x9090A8, 0xF0D080, 0xF4F4FF, 0xFF8AB0, 0x8A8AA0 };

	private static Map<String, String> worn = new HashMap<>();                                       // (owner|follower -> the pair)
	private static Map<String, float[]> eyes;
	private static Path file; private static boolean dirty; private static MinecraftServer from;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static final Map<UUID, String> PAGE = new HashMap<>();

	private static final class On { Props.Prop p; Display bone; String kind, look; TamableAnimal f; }
	private static final Map<TamableAnimal, On> ON = new HashMap<>();
	private static final Map<TamableAnimal, Integer> RETRY = new HashMap<>();

	private static void load() {
		MinecraftServer s = Life.server;
		if (s == null || from == s) return;
		from = s; worn = new HashMap<>(); dirty = false; file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_eyewear.json");
		try { if (Files.exists(file)) { Map<String, String> m = GSON.fromJson(Files.readString(file), new TypeToken<Map<String, String>>() {}.getType()); if (m != null) worn = m; } }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: followers' glasses didn't load: {}", e.toString()); }
	}
	private static void save() {
		if (!dirty || file == null) return;
		try { Files.createDirectories(file.getParent()); Path t = file.resolveSibling(file.getFileName() + ".tmp"); Files.writeString(t, GSON.toJson(worn)); Files.move(t, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); dirty = false; }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: followers' glasses didn't save: {}", e.toString()); }
	}
	static void stopping() { save(); for (On o : ON.values()) if (o.p != null) o.p.discard(); ON.clear(); RETRY.clear(); PAGE.clear(); from = null; }

	// ---------------------------------------------------------------- whose eyes are where
	private static float[] eyes(Display.ItemDisplay head) {
		if (eyes == null) {
			eyes = new HashMap<>();
			try (var in = Eyewear.class.getResourceAsStream("/data/bmcompanion/eyes.json")) { Map<String, float[]> m = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), new TypeToken<Map<String, float[]>>() {}.getType()); eyes.putAll(m); }
			catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: no eyes to put glasses on: {}", e.toString()); }
		}
		Identifier m = head.getSlot(0).get().get(DataComponents.ITEM_MODEL);
		if (m == null) return null;
		for (String n = m.getPath(); !n.isEmpty(); n = n.substring(0, n.length() - 1)) { float[] e = eyes.get(n); if (e != null) return e; }
		return null;
	}
	private static Display.ItemDisplay head(TamableAnimal f) {
		Crew.Info i = Crew.info(f);
		if (i != null) for (Display.ItemDisplay d : Trance.heads(f, i.key())) if (eyes(d) != null) return d;
		return null;
	}
	/** has it a face for them? (Neighbor already has glasses built into his face texture.) */
	static boolean fits(TamableAnimal f) { Crew.Info i = f == null ? null : Crew.info(f); return f != null && f.isAlive() && (i == null || !i.key().equals("neighbor")) && head(f) != null; }

	private static String who(TamableAnimal f, String key) {
		for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f) return l.r.owner + "|" + key;
		var o = f.getOwnerReference(); return o == null ? null : o.getUUID() + "|" + key;
	}
	static String on(TamableAnimal f) { load(); Crew.Info i = Crew.info(f); String w = i == null ? null : who(f, i.key()); return w == null ? null : worn.get(w); }

	/** (Handover) on this body from the start, as it was on the other */
	static void now(TamableAnimal f, String owner) { load(); Crew.Info i = Crew.info(f); String k = i == null ? null : worn.get(owner + "|" + i.key()); if (k != null) put(f, k); }

	private static void put(TamableAnimal f, String kind) {
		Display.ItemDisplay head = head(f); Roster.F r = Roster.of(f);
		if (head == null || r == null || !(f.level() instanceof ServerLevel lv)) { RETRY.put(f, Life.now + 20); return; }
		String bone = null; for (String t : head.entityTags()) if (t.startsWith(r.pre) && (bone == null || t.length() < bone.length())) bone = t;
		float[] e = eyes(head); if (bone == null || e == null) { RETRY.put(f, Life.now + 200); return; }
		float s = e[3] / 6;
		ItemStack it = Props.stack("bm:eyewear_" + kind);
		CompoundTag t = new CompoundTag(); t.putString("a", bone); t.putBoolean("bmwear", true);
		t.putFloat("x", -(e[0] - 8) / 16); t.putFloat("y", (e[1] - 8) / 16); t.putFloat("z", -(e[2] - 8) / 16 + (0.2f * s + 0.25f) / 16); t.putFloat("s", s); t.putFloat("rx", -e[4]);      // (a display's drawn half a turn round from its model)
		CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		On o = new On(); o.f = f; o.kind = kind; o.bone = head; o.look = String.valueOf(head.getSlot(0).get().get(DataComponents.ITEM_MODEL));
		o.p = new Props.Prop(); o.p.from = head.position(); o.p.landed = true; o.p.bone = head; o.p.dur = Integer.MAX_VALUE;
		o.p.e = Props.spawn(lv, head.position(), Props.WORN);
		if (o.p.e == null) { RETRY.put(f, Life.now + 20); return; }
		o.p.e.getSlot(0).set(it); Props.ALL.add(o.p);
		On was = ON.put(f, o); if (was != null && was.p != null) was.p.discard();
		RETRY.remove(f); Bodies.soon();
	}

	private static final Map<TamableAnimal, String> SUN_CACHE = new java.util.WeakHashMap<>();
	private static final Map<TamableAnimal, Integer> SUN_AT = new java.util.WeakHashMap<>();

	/** 4.1f: Daily sunglasses pick in warm sunny biomes (Emma may pick Heart Sunglasses or regular Black Sunglasses). */
	private static String smartSunglasses(String owner, String key) {
		int roll = Math.floorMod((int) (Ties.today() * 13L + key.hashCode() * 31L + (owner == null ? 0 : owner.hashCode() * 7L)), 10);
		return switch (key) {
			case "emma" -> roll < 6 ? "sun_heart" : "sun_black";
			case "ava", "pearlq" -> roll < 5 ? "sun_white" : "sun_black";
			case "leo", "tul", "ashur", "pearl" -> roll < 5 ? "sun_aviator" : "sun_black";
			case "glitch", "capshun" -> roll < 5 ? "sun_pixel" : "sun_black";
			default -> "sun_black";
		};
	}

	static String on(String owner, String key) { load(); return owner == null || key == null ? null : worn.get(owner + "|" + key); }
	static boolean fitsKey(String key) { return key != null && !key.equals("neighbor") && !key.equals("gem") && !key.equals("fract"); }

	/** (Life, every tick) 4.1e: throttled to 2Hz with 20-tick biome cache */
	static void tick() {
		load();
		if (Life.now % 1200 == 11) save();
		if (Life.now % 10 != 0) return;
		for (var it = ON.entrySet().iterator(); it.hasNext(); ) {
			On o = it.next().getValue();
			boolean gone = o.p.e == null || o.p.e.isRemoved() || o.bone.isRemoved();
			if (gone) { o.p.discard(); it.remove(); continue; }                                       // (its body's gone, or been changed: with it, and on again if there's a new one)
		}
		if (Life.now % 40 == 0) RETRY.keySet().removeIf(Entity::isRemoved);
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal f = st.f;
			if (f.isRemoved() || !f.isAlive()) continue;
			On o = ON.get(f); String want = on(f); if (want == null && "co".equals(Outfits.now(f)) && Outfits.on(f)) want = "sun_" + (st.r.key.equals("pearlq") ? "white" : st.r.key.equals("leo") ? "aviator" : "black");      // (5.3: they come with the jacket)
			// Smart mode: auto-pop sunglasses in Beach, Desert, Mesa/Badlands, Savanna, Jungle, or bright warm biomes during sunny daytime (4.1e/4.1f: cached 20 ticks)
			if (f.level() instanceof ServerLevel lv && fits(f) && !f.entityTags().contains("bm.rmpet")) {
				Integer sat = SUN_AT.get(f);
				String sunPick;
				if (sat != null && Life.now - sat < 20 && Life.now >= sat) {
					sunPick = SUN_CACHE.getOrDefault(f, "");
				} else {
					SUN_AT.put(f, Life.now);
					sunPick = "";
					Crew.Info ci = Crew.info(f);
					var oref = f.getOwnerReference();
					String owner = oref == null ? null : oref.getUUID().toString();
					String dim = lv.dimension().identifier().getPath();
					if (ci != null && owner != null && Rooms.isSmart(owner, ci.key()) && !Rooms.keeps(owner, ci.key(), "glasses") && !dim.equals("the_nether") && !dim.equals("the_end")) {
						var bioHolder = lv.getBiome(f.blockPosition());
						String bio = bioHolder.unwrapKey().map(k -> k.identifier().getPath()).orElse("");
						float temp = bioHolder.value().getBaseTemperature();
						boolean bright = (bio.contains("beach") || bio.contains("desert") || bio.contains("badlands") || bio.contains("mesa") || bio.contains("savanna") || bio.contains("jungle") || temp >= 1.2f);
						boolean sunny = lv.canSeeSky(f.blockPosition().above()) && !lv.isRaining() && (lv.getDefaultClockTime() % 24000L < 12500L);
						if (bright && sunny) sunPick = smartSunglasses(owner, ci.key());
					}
					SUN_CACHE.put(f, sunPick);
				}
				// Preserve any sunglasses the player already put on them (e.g. Emma keeping regular sun_black on)
				if (!sunPick.isEmpty() && (want == null || !want.startsWith("sun_"))) want = sunPick;
			}
			if (want != null) for (Rooms.Live l : Rooms.LIVE.values()) if (l.host == f && Week.masked(l)) want = null;      // (a mask on, for spa night)
			if (want != null && !ALL.containsKey(want)) want = null;
			if (o != null && want != null && o.kind.equals(want)) {
				if (Life.now % 20 == 0 && o.bone instanceof Display.ItemDisplay h && !o.look.equals(String.valueOf(h.getSlot(0).get().get(DataComponents.ITEM_MODEL)))) put(f, want);      // (another form, another head)
				continue;
			}
			if (o != null) { o.p.discard(); ON.remove(f); }
			if (want != null && Life.now >= RETRY.getOrDefault(f, 0)) put(f, want);
		}
	}

	// ---------------------------------------------------------------- in your hand, and in theirs
	static ItemStack pair(String kind) {
		ItemStack it = Props.stack("bm:eyewear_" + kind);
		it.set(DataComponents.ITEM_NAME, Component.literal(ALL.get(kind)));
		it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("Right-click a follower to have them put these on.").withColor(0xA0A0B0).withStyle(s -> s.withItalic(false)))));
		CompoundTag t = new CompoundTag(); t.putString("bmglasses", kind); CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		return it;
	}
	private static String kind(ItemStack it) { CustomData c = it.isEmpty() ? null : it.get(DataComponents.CUSTOM_DATA); String k = c == null ? "" : c.copyTag().getStringOr("bmglasses", ""); return ALL.containsKey(k) ? k : null; }

	/** (Life.init, before anything else a click might mean) */
	static void clicks() {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (hand != InteractionHand.MAIN_HAND || level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !Roster.ready()) return InteractionResult.PASS;
			String k = kind(p.getMainHandItem());
			return k != null && handed(p, target, k) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
		// (a loom by somebody with no socks to keep in it)
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv) || p.isSpectator() || hand != InteractionHand.MAIN_HAND || p.isSecondaryUseActive() || !lv.getBlockState(hit.getBlockPos()).is(Blocks.LOOM)) return InteractionResult.PASS;
			Rooms.Live mine = null;
			for (Rooms.Live l : Rooms.LIVE.values()) if (l.scan != null && l.r.owner.equals(p.getUUID().toString()) && l.r.dim.equals(lv.dimension().identifier().toString()) && (l.scan.cells.contains(hit.getBlockPos()) || l.scan.cells.contains(hit.getBlockPos().relative(hit.getDirection())))) {
				if (Barefoot.goes(l.r.key) && !RoomShoes.disabled()) return InteractionResult.PASS;   // [feet]
				if (mine == null && fits(l.host)) mine = l;
			}
			if (mine == null) return InteractionResult.PASS;
			Life.at(p, "playsound minecraft:block.barrel.open neutral @a[distance=..10] ~ ~ ~ 0.6 1.3"); at(p, mine); page(p, mine); return InteractionResult.SUCCESS;
		});
	}

	private static boolean handed(ServerPlayer p, Entity target, String kind) {
		Life.S st = null; double bd = 2.5 * 2.5;
		for (Life.S o : Life.STATES.values()) { if (o.f.level() != p.level() || o.f.isRemoved()) continue; double d = o.f == target || target.getVehicle() == o.f ? 0 : target instanceof Interaction ? target.distanceToSqr(o.f) : 1e9; if (d < bd) { bd = d; st = o; } }
		if (st == null || st.f.getOwner() != p && !Rooms.yours(p, st.f)) return false;
		if (!fits(st.f)) { p.sendOverlayMessage(Component.literal(st.r.name + " hasn't got the face for glasses.").withColor(0xC8B090)); return true; }
		if (st.lying != 0) { p.sendOverlayMessage(Component.literal(st.r.name + " is asleep.").withColor(0xC8B090)); return true; }
		p.getMainHandItem().shrink(1);
		wear(st, kind);
		Words.say(p, st.f, Dangers.word(st.r.key, kind.startsWith("sun_") ? "gl.sun" : "gl.on"), Chatter.Kind.ANSWER, "", "");
		return true;
	}
	/** (kind null: off) */
	private static void wear(Life.S st, String kind) {
		String w = who(st.f, st.r.key); if (w == null) return;
		if (kind == null) worn.remove(w); else worn.put(w, kind);
		dirty = true;
		int sep = w.indexOf('|');
		if (sep > 0) Accessories.markSwap(w.substring(0, sep), st.r.key, 32);
		if (!Life.busy(st) && st.lying == 0) Life.gesture(st.f, "nod", 30, -1);                                       // (its head down to them, and up with them on)
		Life.at(st.f, "particle minecraft:poof ~ ~1.62 ~ 0.14 0.08 0.14 0.02 4");
		Life.at(st.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..10] ~ ~ ~ 0.55 " + (kind == null ? "1.35" : "1.7"));
		if (kind != null) Life.face(st.f, st.r, "happy", 80);
	}

	// ---------------------------------------------------------------- the drawer
	static void at(ServerPlayer p, Rooms.Live l) { PAGE.put(p.getUUID(), l.id); }

	static boolean clear(Rooms.Live l, Life.S st) {
		load();
		String w = l.r.owner + "|" + l.r.key;
		String k = l.host == null ? worn.get(w) : on(l.host);
		if (k == null) return false;
		if (st != null) wear(st, null);
		else { worn.remove(w); dirty = true; }
		return true;
	}
	private static void page(ServerPlayer p, Rooms.Live l) {
		load();
		String name = l.info().name(), k = l.host == null ? worn.get(l.r.owner + "|" + l.r.key) : on(l.host);
		List<net.minecraft.server.dialog.ActionButton> a = new ArrayList<>();
		Accessories.at(p, l); a.add(Hearts.btn(Component.literal("← Accessories").withColor(0xFFD098), "Go back to accessories.", Accessories.CODE + 1, 200));
		if (k != null) a.add(Hearts.btn(Component.literal("Take glasses off").withColor(0x9AD0FF), "Takes off the " + ALL.get(k) + ".", CODE + 2, 200));
		int n = 0; for (var e : ALL.entrySet()) {
			boolean eq = e.getKey().equals(k);
			a.add(Hearts.btn(Component.literal((eq ? "✔ " : "") + e.getValue()).withColor(COLORS[n]), eq ? "Click to take these off." : "Click to put these on " + name + ".", CODE + 3 + n, 200));
			n++;
		}
		var common = new net.minecraft.server.dialog.CommonDialogData(Component.literal(name + "'s Glasses").withColor(l.info().color()), java.util.Optional.empty(), true, false, net.minecraft.server.dialog.DialogAction.CLOSE,
			List.of(new net.minecraft.server.dialog.body.PlainMessage(Component.literal(k == null ? name + " isn't wearing glasses. Click a pair to put them on." : name + " is wearing the " + ALL.get(k) + ". Click another pair to switch.").withColor(0xD8D8D8), 300)), List.of());
		p.openDialog(net.minecraft.core.Holder.direct(new net.minecraft.server.dialog.MultiActionDialog(common, a, java.util.Optional.of(new net.minecraft.server.dialog.ActionButton(new net.minecraft.server.dialog.CommonButtonData(Component.literal("Close"), 150), java.util.Optional.empty())), 2)));
	}
	public static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		if (c == CODE) { if (Rooms.page(p) instanceof String id && Rooms.liveOrVirtual(id) instanceof Rooms.Live l) at(p, l); else return true; }
		if (!(PAGE.get(p.getUUID()) instanceof String id) || !(Rooms.liveOrVirtual(id) instanceof Rooms.Live l) || !l.r.owner.equals(p.getUUID().toString())) return true;
		int n = c - CODE;
		if (n <= 1) { page(p, l); return true; }
		if (n == 2) {
			load();
			var tgt = Accessories.liveTarget(l);
			String k = tgt == null ? worn.get(l.r.owner + "|" + l.r.key) : on(tgt);
			if (k == null) { page(p, l); return true; }
			Life.S st = tgt == null ? null : Life.STATES.get(tgt);
			if (st != null && st.lying != 0) { p.sendOverlayMessage(Component.literal(l.info().name() + " is asleep.").withColor(0xC8B090)); return true; }
			if (Accessories.cooling(l.r.owner, l.r.key, p, l.info().name())) { page(p, l); return true; }
			if (st != null) wear(st, null);
			else { worn.remove(l.r.owner + "|" + l.r.key); dirty = true; Accessories.markSwap(l.r.owner, l.r.key, 32); }
			page(p, l);
			return true;
		}
		List<String> all = List.copyOf(ALL.keySet()); if (n - 3 >= all.size()) return true;
		String pick = all.get(n - 3);
		var tgt = Accessories.liveTarget(l);
		Life.S st = tgt == null ? null : Life.STATES.get(tgt);
		if (st != null && st.lying != 0) { p.sendOverlayMessage(Component.literal(l.info().name() + " is asleep.").withColor(0xC8B090)); return true; }
		if (tgt != null && !fits(tgt)) { p.sendOverlayMessage(Component.literal(l.info().name() + " hasn't got the face for glasses.").withColor(0xC8B090)); return true; }
		if (Accessories.cooling(l.r.owner, l.r.key, p, l.info().name())) { page(p, l); return true; }
		load();
		String cur = tgt == null ? worn.get(l.r.owner + "|" + l.r.key) : on(tgt);
		String next = pick.equals(cur) ? null : pick;
		if (st != null) {
			wear(st, next);
			if (next != null) Words.say(p, st.f, Dangers.word(st.r.key, next.startsWith("sun_") ? "gl.sun" : "gl.on"), Chatter.Kind.ANSWER, "", "");
		} else {
			if (next == null) worn.remove(l.r.owner + "|" + l.r.key); else worn.put(l.r.owner + "|" + l.r.key, next);
			Accessories.markSwap(l.r.owner, l.r.key, 32);
			dirty = true;
		}
		p.sendOverlayMessage(Component.literal(next == null ? "Took the " + ALL.get(pick) + " off " + l.info().name() + "." : "Put the " + ALL.get(pick) + " on " + l.info().name() + ".").withColor(COLORS[n - 3]));
		page(p, l);
		return true;
	}
}
