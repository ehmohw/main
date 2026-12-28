package net.blackmarket.companion.life;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.Collections;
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
 * 3.7w: THE WEEK. The owner: "tracking days of the week for certain follower events to occur on those days (such as tea parties on Wednesday afternoons, sleepovers on Fridays, Book club on Sunday night, dance parties on Thursdays, etc)"; "Allow the player
 * to modify or set the weekly schedule in-game with a new scheduling item. Any follower will gift it the first time they are given a home. It can go on the ratpack. If it is ever lost, a new one can be requested from the room UI. The schedule is set to
 * dynamic by default (determined randomly by followers the first time). It can be changed to 'determined' and the player can assign the activities for the week"; "The female followers have spa nights with mani-pedis and face masks. Male followers may
 * attend but would likely feel awkward."
 *   A week's seven of the world's own days; the first of them's a Sunday. Each has something on (or nothing), in whichever room there's most space, and they're asked round for it as for anything else (Town.ask, RoomLife.Party). Nobody minds who comes.
 *   DYNAMIC is the week they've drawn up; DETERMINED, the one you have. Both are kept. Lines: week.txt.
 */
public final class Week {
	private Week() {}

	/** key, name, what it's called of a morning, from and till (the clock), who to ask at most, and the kind of party */
	record Thing(String key, String name, String said, int from, int till, int most, String party, int color) {}
	static final Map<String, Thing> ALL = new LinkedHashMap<>();
	private static void t(String key, String name, String said, int from, int till, int most, String party, int color) { ALL.put(key, new Thing(key, name, said, from, till, most, party, color)); }
	static {
		t("fit", "Morning Workout", "a workout this morning", 1200, 4000, 5, "fit", 0xFFB070); t("tea", "Tea Party", "a tea party this afternoon", 6300, 9200, 5, "tea", 0xC8E8B0); t("band", "Band Practice", "band practice this afternoon", 6300, 9400, 4, "band", 0xFFD060);
		t("books", "Book Club", "book club tonight", 11000, 12900, 5, "books", 0xD0B090); t("dance", "Dance Party", "a dance party tonight", 11000, 12900, 5, "dance", 0xFF90D0); t("game", "Game Night", "game night tonight", 11000, 12900, 5, "game", 0x90C8FF);
		t("spa", "Spa Night", "spa night tonight", 11000, 12900, 5, "spa", 0xB0F0D8); t("tales", "Story Night", "story night tonight", 11000, 12900, 5, "tale", 0xC0A8F0); t("supper", "Potluck Supper", "a potluck tonight", 10400, 12200, 5, "eat", 0xFFB890); t("sleepover", "Sleepover", "a sleepover tonight", 12000, 13400, 3, "pillow", 0xA8B8FF);
	}
	static final String[] DAYS = { "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday" };
	/** (Town.House) given: it's been given; packed: it's in the Rat Pack; fixed: yours, not theirs */
	static final class Plan { boolean given, packed, fixed; Map<Integer, String> theirs = new HashMap<>(), yours = new HashMap<>(); }

	private static Plan of(UUID p) {
		Town.House h = Town.of(p); if (h.plan == null) { h.plan = new Plan(); Town.dirty = true; }
		Plan w = h.plan;
		if (w.theirs.size() < 7) {                                                                     // (theirs, drawn up once: seven of the ten, any order)
			List<String> k = new ArrayList<>(ALL.keySet()); Collections.shuffle(k); w.theirs.clear(); for (int i = 0; i < 7; i++) w.theirs.put(i, k.get(i));
			Town.dirty = true;
		}
		return w;
	}
	static int today() { return (int) Math.floorMod(Ties.today(), 7L); }
	static Thing on(UUID p, int day) { Plan w = of(p); return ALL.get((w.fixed ? w.yours : w.theirs).getOrDefault(day, "")); }

	// ================================================================ the day
	private static final Map<UUID, String> SPA = new HashMap<>();
	/** (Town.tick) */
	static void tick(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, Town.House h, long day, long t) {
		UUID id = p.getUUID(); Plan w = of(id);
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) { ItemStack it = p.getInventory().getItem(i); if (is(it) && !it.has(DataComponents.ENCHANTMENT_GLINT_OVERRIDE)) look(it); }      // (3.7x: one given before)
		if (!w.given) { gift(p, home, w); }
		Thing x = on(id, today());
		if (x == null) return;
		if (t >= 600 && t < 3000 && w.given && h.did.getOrDefault("said", -1L) != day && Chatter.quiet(p)) for (Rooms.Live l : home) if (l.host.distanceTo(p) < 12 && Life.STATES.get(l.host) instanceof Life.S st && Duo.able(st)) {
			String s = Dangers.word(l.r.key, "wk.on");
			if (s != null && Words.say(p, l.host, Rooms.with(s, "{what}", x.said), Chatter.Kind.PACK, "happy", "")) h.did.put("said", day);
			break;
		}
		if (t >= x.from && t < x.till && h.did.getOrDefault("week", -1L) != day && start(lv, home, x)) { h.did.put("week", day); Town.dirty = true; }
	}
	static boolean female(String key) { return Pron.of(key) == Pron.SHE; }
	static boolean start(ServerLevel lv, List<Rooms.Live> home, Thing x) {
		List<Rooms.Live> can = new ArrayList<>(home); can.removeIf(l -> !Town.could(l) || Quiet.on(l) || RoomLife.humanParty(x.party) && RoomLife.petLike(l.r.key) || x.party.equals("band") && !Band.room(lv, l) || x.key.equals("spa") && !female(l.r.key));
		if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("WEEK {}: could host: {}; of {}", x.key, can.stream().map(l -> l.r.key).toList(), home.stream().map(l -> l.r.key + (female(l.r.key) ? " f " : " ") + Town.could(l) + " " + l.task).toList());
		if (can.isEmpty()) return false;
		can.sort(Comparator.comparingInt(l -> -l.scan.stands.size()));
		// (spa night's the women's: they're asked first, and perhaps one of the men, who won't know where to look)
		if (x.key.equals("spa")) { boolean man = Life.chance(0.6); Town.first = l -> female(l.r.key) ? 1000 : man ? 0 : -1000; }
		try { for (Rooms.Live l : can) if (Town.invite(lv, l, x.party, x.most)) return true; } finally { Town.first = null; }
		return false;
	}
	/** (RoomLife.meet) this one was on the calendar: it's made more of */
	static void met(RoomLife.Party p) {
		UUID id = UUID.fromString(p.host.r.owner); Thing x = on(id, today());
		if (x == null || !x.party.equals(p.kind)) return;
		if (!p.kind.equals("pillow")) p.until = Math.max(p.until, Life.now + 1500);
		else for (Rooms.Live l : p.who) if (l.visiting != null) { l.force = true; l.overAsked = -1; }      // (and they're staying)
	}

	// ================================================================ spa night
	private static final Set<Rooms.Live> MASKED = new HashSet<>();
	/** (Holidays) a mask's a costume, of a sort */
	static boolean masked(Rooms.Live l) { return MASKED.contains(l); }
	static void spa(RoomLife.Party p, Rooms.Live l, Rooms.Live who, Rooms.Live other, Life.S st) {
		MASKED.add(l);
		if (l == who) { if (!Care.holds(st, "craft", "minecraft:brush", Care.toward(l.host.position(), other.host.position()), 170)) Life.gesture(l.host, "scribble", 90, other.host.getId()); }
		else Life.face(l.host, st.r, !female(l.r.key) ? "worried" : Life.chance(0.5) ? "blink" : "happy", 170);
		Life.at(l.host, "particle minecraft:bubble_pop ~ ~1.1 ~ 0.3 0.2 0.3 0.01 2");
		if (l == who) Life.at(l.host, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~ ~ 0.2 1.6");
		FootSpa.spaPedicure(p, l, who, other, st);   // [feet]
	}
	static void after(RoomLife.Party p) {
		for (Rooms.Live l : p.who) {
			MASKED.remove(l);
			if (p.step < 3 || l.host == null || !(Life.STATES.get(l.host) instanceof Life.S st)) continue;
			Hearts.feel(st, 8); Life.particles(l.host, "minecraft:happy_villager", 3);
			RoomShoes.pampered(l);   // [feet]
		}
	}
	static void stopping() { MASKED.clear(); }

	// ================================================================ the planner
	private static final int CODE = 99830;
	private static final Map<UUID, Integer> DAY = new HashMap<>();
	static ItemStack item() {
		ItemStack it = new ItemStack(net.minecraft.world.item.Items.PAPER); look(it); it.set(DataComponents.ITEM_NAME, Component.literal("The Weekly Planner").withColor(0xFFD890));
		it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("What's on at home, every day of the week.").withColor(0xB0A090), Component.literal("Use it to look, or to change it.").withColor(0x9AD0FF), Component.literal("It'll go on your Rat Pack.").withColor(0x808080))));
		CompoundTag t = new CompoundTag(); t.putString("bm", ID); CustomData.set(DataComponents.CUSTOM_DATA, it, t); return it;
	}
	/** (the owner: "it's massive and I can hardly tell it's in my inventory. Please make it look like a signed book"; 4.1m: distinct orange cover) */
	public static final net.minecraft.resources.Identifier MODEL = net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "weekly_planner_book");
	private static void look(ItemStack it) { it.set(DataComponents.ITEM_MODEL, MODEL); it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true); it.set(DataComponents.MAX_STACK_SIZE, 1); }
	public static final String ID = "week_planner";
	private static boolean is(ItemStack it) { CustomData c = it.isEmpty() ? null : it.get(DataComponents.CUSTOM_DATA); return c != null && c.copyTag().getStringOr("bm", "").equals(ID); }
	private static boolean pack(ItemStack it) { CustomData c = it.isEmpty() ? null : it.get(DataComponents.CUSTOM_DATA); return c != null && c.copyTag().getStringOr("bm", "").equals("partner_wheel"); }
	private static boolean carries(ServerPlayer p) { for (int i = 0; i < p.getInventory().getContainerSize(); i++) if (is(p.getInventory().getItem(i))) return true; return false; }

	private static void gift(ServerPlayer p, List<Rooms.Live> home, Plan w) {
		if (!Chatter.quiet(p)) return;
		for (Rooms.Live l : home) if (l.host.distanceTo(p) < 7 && Life.STATES.get(l.host) instanceof Life.S st && Duo.able(st) && Dangers.word(l.r.key, "wk.gift") instanceof String s && Words.say(p, l.host, s, Chatter.Kind.ANSWER, "happy", "cheer")) {
			w.given = true; Town.dirty = true; st.lookId = p.getId(); st.lookUntil = Life.now + 80; Decor.give(p, item());
			Life.at(p, "playsound minecraft:item.book.page_turn player @s ~ ~ ~ 1 1"); p.sendOverlayMessage(Component.literal("The Weekly Planner: use it to see the week, and to change it.").withColor(0xFFD890)); return;
		}
	}
	/** (Rooms' page) it's been given, and you haven't got it */
	static boolean lost(ServerPlayer p) { Plan w = of(p.getUUID()); return w.given && !w.packed && !carries(p); }
	static void another(ServerPlayer p) { if (lost(p)) { Decor.give(p, item()); p.sendOverlayMessage(Component.literal("Another planner, the same week in it.").withColor(0xFFD890)); } }
	/** (Rooms' page) "Wednesday: Tea Party" */
	static Component line(ServerPlayer p) { Thing x = on(p.getUUID(), today()); return Component.literal("It's " + DAYS[today()] + (x == null ? "." : ": ")).withColor(0xAAAAAA).append(Component.literal(x == null ? "" : x.name).withColor(x == null ? 0xAAAAAA : x.color)); }

	static void init() {
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			// (the Rat Pack used with it in the other hand: that's how anything's put on. The pack's own list of what it takes knows nothing of this)
			if (pack(player.getItemInHand(hand)) && is(player.getItemInHand(hand == net.minecraft.world.InteractionHand.MAIN_HAND ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND))) {
				if (player instanceof ServerPlayer p) { put(p, p.getItemInHand(hand == net.minecraft.world.InteractionHand.MAIN_HAND ? net.minecraft.world.InteractionHand.OFF_HAND : net.minecraft.world.InteractionHand.MAIN_HAND)); p.sendOverlayMessage(Component.literal("The Weekly Planner is on your Rat Pack, in the Pocket.").withColor(0xFFD890)); Life.at(p, "playsound minecraft:item.armor.equip_leather player @s ~ ~ ~ 0.8 1.2"); }
				return InteractionResult.SUCCESS;
			}
			if (!is(player.getItemInHand(hand)) || hand == net.minecraft.world.InteractionHand.OFF_HAND && pack(player.getMainHandItem())) return InteractionResult.PASS;
			player.getItemInHand(hand).set(DataComponents.ITEM_MODEL, MODEL);
			if (player instanceof ServerPlayer p) { DAY.remove(p.getUUID()); page(p); }
			return InteractionResult.SUCCESS;
		});
	}
	private static ActionButton button(String s, int color, String tip, int code, int wide) { return Hearts.btn(Component.literal(s).withColor(color), tip, code, wide); }
	static void page(ServerPlayer p) {
		Plan w = of(p.getUUID()); Integer pick = DAY.get(p.getUUID()); List<Component> b = new ArrayList<>(); List<ActionButton> a = new ArrayList<>();
		if (pick != null) {
			b.add(Component.literal("What's on, of a " + DAYS[pick] + "?").withColor(0xFFD890));
			int i = 0; for (Thing x : ALL.values()) a.add(button(x.name, x.color, when(x), CODE + 10 + i++, 150));
			a.add(button("Nothing", 0xA0A0A0, "A day to themselves.", CODE + 10 + ALL.size(), 150)); a.add(button("Back", 0xFFFFFF, "", CODE, 150));
		} else {
			b.add(line(p));
			b.add(Component.literal(w.fixed ? "Determined: this is the week you've set. Choose a day to change it." : "Dynamic: this is the week they've drawn up between them. Make it yours, and you can change any day of it.").withColor(0xB0A090));
			for (int d = 0; d < 7; d++) { Thing x = on(p.getUUID(), d); a.add(button((d == today() ? "> " : "") + DAYS[d] + ": " + (x == null ? "nothing on" : x.name), x == null ? 0xA0A0A0 : x.color, x == null ? "A day to themselves." : when(x) + (w.fixed ? " Press to change it." : ""), CODE + 2 + d, 210)); }
			a.add(button("The week: " + (w.fixed ? "Determined" : "Dynamic"), w.fixed ? 0xFFE08A : 0x9AD0FF, w.fixed ? "Press to go back to the week they drew up. Yours is kept." : "Press to set it yourself.", CODE + 1, 210));
			if (!w.fixed) a.add(button("Have them draw up another", 0xC0E8C0, "Seven things, in some other order.", CODE + 9, 210));
		}
		var common = new CommonDialogData(Component.literal("The Weekly Planner").withColor(0xFFD890), Optional.empty(), true, false, DialogAction.CLOSE, b.stream().<DialogBody>map(c -> new PlainMessage(c, 300)).toList(), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, a, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), pick != null ? 2 : 1)));
	}
	private static String when(Thing x) { return x.from < 5000 ? "In the morning." : x.from < 10000 ? "In the afternoon." : x.key.equals("sleepover") ? "From nightfall, till morning." : "In the evening."; }
	/** (ui/Ui) a button of its: true if it was one */
	public static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > CODE + 10 + ALL.size()) return false;
		Plan w = of(p.getUUID()); if (!w.given || lost(p)) return true;
		int n = c - CODE; Integer pick = DAY.get(p.getUUID());
		if (n == 0) DAY.remove(p.getUUID());
		else if (n == 1) { w.fixed = !w.fixed; if (w.fixed && w.yours.isEmpty()) w.yours.putAll(w.theirs); }
		else if (n < 9) { if (w.fixed) DAY.put(p.getUUID(), n - 2); else p.sendOverlayMessage(Component.literal("That's the week they've drawn up. Press \"Dynamic\" to set your own.").withColor(0xC8B090)); }
		else if (n == 9) { if (!w.fixed) w.theirs.clear(); }
		else if (pick != null && w.fixed) { List<String> k = new ArrayList<>(ALL.keySet()); w.yours.put(pick, n - 10 < k.size() ? k.get(n - 10) : ""); DAY.remove(p.getUUID()); Town.of(p.getUUID()).did.remove("week"); }
		Town.dirty = true; page(p); return true;
	}

	// ---- on the Rat Pack (ui/Pack)
	public static void entry(ServerPlayer p, ListTag list, String cat) {
		if (!of(p.getUUID()).packed) return;
		CompoundTag c = new CompoundTag(); c.putString("iid", ID); c.putString("cat", cat); c.putString("name", "The Weekly Planner"); c.putInt("col", 0xFFD890); c.putInt("n", 1); c.putString("kind", "item"); c.putBoolean("use", true); c.putBoolean("takeOnly", false);
		ItemStack.CODEC.encodeStart(RegistryOps.create(NbtOps.INSTANCE, p.level().getServer().registryAccess()), item()).result().ifPresent(t -> c.put("item", t)); list.add(c);
	}
	public static boolean use(ServerPlayer p, String iid) { if (!iid.equals(ID)) return false; if (of(p.getUUID()).packed) { DAY.remove(p.getUUID()); page(p); } return true; }
	public static boolean take(ServerPlayer p, String iid) { if (!iid.equals(ID)) return false; Plan w = of(p.getUUID()); if (w.packed) { w.packed = false; Town.dirty = true; Decor.give(p, item()); } return true; }
	public static boolean put(ServerPlayer p, ItemStack it) { if (!is(it)) return false; Plan w = of(p.getUUID()); w.packed = w.given = true; Town.dirty = true; it.shrink(1); return true; }

	/** (/bmcompanion town week <- today's, now; or one by name) */
	static boolean now(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, String key) { Thing x = key.isEmpty() ? on(p.getUUID(), today()) : ALL.get(key); if (x == null) return false; of(p.getUUID()).yours.put(today(), x.key); of(p.getUUID()).fixed = true; return start(lv, home, x); }
}
