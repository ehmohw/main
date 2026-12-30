package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Geom;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.7p: THE REAL HOLIDAYS, by the real calendar. The owner said yes to all of it.
 *   CHRISTMAS    (Dec 10 to Jan 2) a tree in the room and a wreath in an empty frame, put up by whoever lives there, and gone again after. The 24th to the 26th they get together and give each other presents (what they're given stays: a keepsake, up in their room), and each has one for you, once a year.
 *   HALLOWEEN    (Oct 20 to 31) a jack-o'-lantern; from the 25th they're in costume at home, and of an evening they go from door to door.
 *   EASTER       (two weeks before the Sunday, and the day after) a basket of eggs.
 *   And for all of them, colored lights strung along the tops of the walls (string): the owner's own idea, and colors.
 *   NEW YEAR'S   (Dec 31 and Jan 1) they stay up, get together, and count down to midnight - the world's midnight, once each real day; and there are rockets.
 * All that's put up is paper (nothing worth taking), or a picture of a thing. /bmcompanion town xmas | halloween | newyear makes it that day till the server stops; offseason, no day at all; today, whatever it really is. Lines: homelife.txt (hd.*).
 */
final class Holidays {
	private Holidays() {}

	private static String forced = "";
	private static final class Deck { final List<Props.Prop> all = new ArrayList<>(), lights = new ArrayList<>(); String strung = ""; Rooms.Scan looked; BlockPos at; Vec3 pos; net.minecraft.world.entity.Interaction hit; Props.Prop hat; Display bone; String season = ""; int retry; }
	private static final Map<Rooms.Live, Deck> DECKS = new HashMap<>();
	private static final int FROM = 17800, MIDNIGHT = 18000;

	static void stopping() { for (Stand x : stands()) bare(x.d); MORE.clear(); DECKS.clear(); MOVING.clear(); forced = ""; }
	static void force(String s) { forced = s; for (Rooms.Live l : Rooms.LIVE.values()) if (l.h != null) { l.h.decked = l.h.decked.isEmpty() ? "" : "?"; l.h.noTree = l.h.noLights = ""; } }

	private static int date() { LocalDate d = LocalDate.now(); return d.getMonthValue() * 100 + d.getDayOfMonth(); }
	static int year() { LocalDate d = LocalDate.now(); return d.getMonthValue() == 1 ? d.getYear() - 1 : d.getYear(); }      // (January's still last year's Christmas)
	/** what's up on the walls */
	static String season() {
		if (!forced.isEmpty()) return forced.equals("newyear") ? "xmas" : forced.equals("none") ? "" : forced;
		int d = date();
		return d == 1231 || d == 101 || d == 102 ? "newyear" : d >= 1210 ? "xmas" : d >= 201 && d <= 215 ? "valentine" : d >= 1020 && d <= 1031 ? "halloween" : easter(LocalDate.now()) ? "easter" : thanks(LocalDate.now()) ? "thanks" : "";
	}
	/** (3.8f) Thanksgiving: the fourth Thursday in November. Up from the 10th till that weekend's over */
	private static boolean thanks(LocalDate d) { return d.getMonthValue() == 11 && d.getDayOfMonth() >= 10 && !d.isAfter(LocalDate.of(d.getYear(), 11, 1).with(java.time.temporal.TemporalAdjusters.dayOfWeekInMonth(4, java.time.DayOfWeek.THURSDAY)).plusDays(3)); }
	/** (the usual reckoning, for the western one) */
	private static boolean easter(LocalDate now) {
		int y = now.getYear(), a = y % 19, b = y / 100, c = y % 100, h = (19 * a + b - b / 4 - (b - (b + 8) / 25 + 1) / 3 + 15) % 30, l = (32 + 2 * (b % 4) + 2 * (c / 4) - h - c % 4) % 7, m = (a + 11 * h + 22 * l) / 451;
		long off = now.toEpochDay() - LocalDate.of(y, (h + l - 7 * m + 114) / 31, (h + l - 7 * m + 114) % 31 + 1).toEpochDay();
		return off >= -14 && off <= 1;
	}
	/** (Outfits) what's worn today, all day: "" on any other. An operator's word goes for this, too */
	static String outfit() {
		if (!forced.isEmpty()) return switch (forced) { case "xmas" -> "xm"; case "easter" -> "ea"; case "thanks" -> "tg"; case "valentine" -> "va"; case "halloween" -> "ha"; default -> ""; };
		int d = date(); LocalDate n = LocalDate.now(); return d == 1224 || d == 1225 ? "xm" : d == 214 ? "va" : d == 1031 ? "ha" : easter(n) && !easter(n.plusDays(2)) && easter(n.plusDays(1)) ? "ea" : d / 100 == 11 && n.equals(LocalDate.of(n.getYear(), 11, 1).with(java.time.temporal.TemporalAdjusters.dayOfWeekInMonth(4, java.time.DayOfWeek.THURSDAY))) ? "tg" : "";
	}
	static boolean gifts() { int d = date(); return forced.equals("xmas") || forced.isEmpty() && d >= 1224 && d <= 1226; }
	static boolean costumes() { int d = date(); return forced.equals("halloween") || forced.isEmpty() && d >= 1025 && d <= 1031; }
	static boolean eve() { int d = date(); return forced.equals("newyear") || forced.isEmpty() && (d == 1231 || d == 101); }
	private static long clock() { return Life.server.overworld().getDefaultClockTime() % 24000L; }
	/** (Town.abed) nobody goes to bed before midnight on New Year's Eve */
	static boolean up(UUID p) { return eve() && clock() < MIDNIGHT + 400 && clock() > 6000 && Town.of(p).did.getOrDefault("newyear", -1L) != LocalDate.now().toEpochDay(); }

	// ================================================================ what's put up
	// ---- the owner: "In the room UI, add options to tell followers to decorate their room for one of the seasons, even if it isn't that season. Setting it to Dynamic means they will decorate appropriately at the right time."
	/** what you've asked for in that room (whoever in it you asked): "": dynamic, by the calendar; a season, all year round; or "none" */
	static String theme(Rooms.Live l) { return l.h.theme; }
	/** what's up in there (an operator's word goes first; then yours; then the calendar's) */
	static String season(Rooms.Live l) { List<String> a = own(l); return a.isEmpty() ? "" : a.get(0); }
	/** what it wants up: what you've chosen for it, or the calendar's; and on top of either, for its birthday, that (but for "None") */
	static List<String> own(Rooms.Live l) {
		if (!forced.isEmpty()) return season().isEmpty() ? List.of() : List.of(season());
		if (l.h.theme.equals("none")) return List.of();
		List<String> a = new ArrayList<>(); String t = l.h.theme.isEmpty() ? season() : l.h.theme;
		if (!t.isEmpty()) a.add(t);
		if (l.h.theme.isEmpty() && since(l.r.key) < MONTH && !a.contains("birthday")) a.add("birthday");
		return a;
	}
	/** ...and everything that goes up in there, whoever's it is. The owner: "it's okay for them to mix & match when birthdays overlap with a holiday. Or if two bunking roommates have different holiday decor assigned through their room UI, it's allowed to overlap some" */
	static List<String> seasons(Rooms.Live l) {
		List<String> a = new ArrayList<>(); List<Rooms.Live> all = new ArrayList<>(sharing(l)); all.sort(java.util.Comparator.comparing(x -> x.id));
		for (Rooms.Live x : all) for (String q : own(x)) if (!a.contains(q)) a.add(q);
		if (a.remove("birthday")) a.add("birthday");
		return a.size() > 3 ? a.subList(0, 3) : a;
	}
	private static final String AND = "+";
	private static boolean in(String joined, String id) { return (AND + joined + AND).contains(AND + id + AND); }
	/** the ones somebody's put up */
	static List<String> up(Rooms.Live l) { List<String> a = new ArrayList<>(seasons(l)); List<Rooms.Live> all = sharing(l); a.removeIf(q -> { String id = id(l, q); return all.stream().noneMatch(x -> in(x.h.decked, id)); }); return a; }
	/** (the owner: "Add birthday decor follower's birthdays. They keep it up for the whole month") a month of the world's: eight days, one moon to the next. Whose, of those who live in there; null: nobody's */
	static final int MONTH = 8;
	private static int since(String key) { int b = Town.birthday(key); return b < 0 ? 1000 : Math.floorMod(-b, Town.YEAR); }
	static String bday(Rooms.Live l) { String who = null; int best = MONTH; for (Rooms.Live x : sharing(l)) if (since(x.r.key) < best) { best = since(x.r.key); who = x.r.key; } return who; }
	/** which time of putting it up: this year's, or the one you asked for */
	static String id(Rooms.Live l) { StringBuilder b = new StringBuilder(); for (String q : seasons(l)) b.append(b.isEmpty() ? "" : AND).append(id(l, q)); return b.toString(); }
	static String id(Rooms.Live l, String q) {
		if (q.isEmpty()) return "";
		List<Rooms.Live> all = sharing(l);
		if (forced.isEmpty() && all.stream().anyMatch(x -> x.h.theme.equals(q))) return q + "!";
		return forced.isEmpty() && q.equals("birthday") && bday(l) instanceof String w ? q + w + (Ties.today() - since(w)) : q + year();
	}
	static void theme(Rooms.Live l, String t) {
		l.h.theme = t;
		String newId = t.equals("none") ? "" : id(l);
		for (Rooms.Live x : sharing(l)) {
			x.h.down.clear(); x.h.noTree = x.h.noLights = ""; x.h.decked = newId;
			Deck d = DECKS.get(x); if (d != null) { bare(d); d.retry = 0; }
			Map<String, Deck> m0 = MORE.get(x); if (m0 != null) { m0.values().forEach(Holidays::bare); m0.clear(); }
			Trimmings.leaving(x);
		}
		Rooms.dirty = true;
	}
	/** (RoomLife.choose) is there anything to put up? */
	static boolean todo(Rooms.Live l) { return l.h.moved && Dangers.has(l.r.key, "hd.tree") && up(l).size() < seasons(l).size(); }

	// ---- the owner: "they can place their decor atop other entities. also, ensure players can take them down if they dont want them in the room (and that removing them wont hurt bond or cause them to put them back up)"
	/** everybody who lives in that room */
	static List<Rooms.Live> sharing(Rooms.Live l) {
		List<Rooms.Live> o = new ArrayList<>();
		for (Rooms.Live x : Rooms.LIVE.values()) if (x == l || x.h != null && x.r.dim.equals(l.r.dim) && one(x.scan, l.scan)) o.add(x);
		return o;
	}
	/** (the owner: "Ensure followers sharing rooms don't overlap decor") is that one room? It was asked one way only, by one spot on the floor: with two frames in a room that isn't sealed, each sees a bit more or less of it, and each thought it was the one to
	 *  decorate. Now: do they have a good part of a floor between them, whichever of the two is asked? */
	private static final Map<Rooms.Scan, Map<Rooms.Scan, Boolean>> ONE = new java.util.WeakHashMap<>();
	static boolean one(Rooms.Scan a, Rooms.Scan b) {
		if (a == null || b == null || a.stands.isEmpty() || b.stands.isEmpty()) return false;
		if (a == b) return true;
		return ONE.computeIfAbsent(a, k -> new java.util.WeakHashMap<>()).computeIfAbsent(b, k -> {
			Rooms.Scan s = a.cells.size() <= b.cells.size() ? a : b, g = s == a ? b : a; int n = 0; for (BlockPos c : s.cells) if (g.cells.contains(c)) n++;
			return n * 3 >= s.cells.size();
		});
	}
	/** (Rooms) nobody lives there any more: it all comes down (the owner: "ensure holiday decor goes down if a room goes from assigned to unassigned"). With a roommate, theirs goes up in its place */
	static void leaving(ServerLevel lv, Rooms.Live l) {
		if (l.h == null) return;
		if (l.scan != null) try { Hobbies.drop(lv, l, "hx"); } catch (Exception ignored) {}
		l.h.decked = ""; l.h.starred = false; Rooms.dirty = true;
		Deck d = DECKS.remove(l); if (d != null) bare(d); Map<String, Deck> m0 = MORE.remove(l); if (m0 != null) m0.values().forEach(Holidays::bare);
		MOVING.values().removeIf(m -> m.l == l); Trimmings.leaving(l);
	}
	/** you've had it down, this season: it stays down (whoever else lives in there) */
	private static boolean off(Rooms.Live l, java.util.function.Function<Rooms.Home, String> what) { List<String> a = seasons(l); return !a.isEmpty() && a.stream().allMatch(q -> off(l, q, what)); }
	private static boolean off(Rooms.Live l, String q, java.util.function.Function<Rooms.Home, String> what) { String id = id(l, q); return sharing(l).stream().anyMatch(x -> in(what.apply(x.h), id)); }
	static boolean noTree(Rooms.Live l) { return off(l, h -> h.noTree); }
	static boolean noLights(Rooms.Live l) { return off(l, h -> h.noLights); }
	/** every corner piece there is: a room has one of each season's */
	private record Stand(Rooms.Live l, Deck d) {}
	private static final Map<Rooms.Live, Map<String, Deck>> MORE = new HashMap<>();
	private static List<Stand> stands() { List<Stand> a = new ArrayList<>(); DECKS.forEach((l, d) -> a.add(new Stand(l, d))); MORE.forEach((l, m) -> m.values().forEach(d -> a.add(new Stand(l, d)))); return a; }
	/** the lights, or (tree) whatever's stood on the floor. Down: nobody minds, nobody's bond is touched, and nobody puts it up again till the next season comes round, or you say so */
	static void toggle(ServerLevel lv, Rooms.Live l, boolean tree) {
		boolean down = tree ? !noTree(l) : !noLights(l); String id = id(l);
		for (Rooms.Live x : sharing(l)) {
			if (tree) x.h.noTree = down ? id : ""; else x.h.noLights = down ? id : "";
			for (Stand y : stands()) { Deck d = y.d; if (y.l != x) continue;
			if (!tree) dark(d);
			else if (down) {
				if (d.at != null) { Vec3 v = d.pos; lv.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, v.x, v.y + 0.6, v.z, 10, 0.25, 0.4, 0.25, 0.01); lv.playSound(null, d.at, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.wool.break")), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1f); }
				tree(d);
			} else d.retry = 0; }
		}
		Rooms.dirty = true;
	}

	/** (the frame's page: "Decorations") */
	static void page(ServerPlayer p, Rooms.Live l) {
		var i = Rooms.info(l.r.key); String t = theme(l); int C = Rooms.CODE + 10;
		var common = new net.minecraft.server.dialog.CommonDialogData(Component.literal(i.name() + "'s Decorations").withColor(i.color()), java.util.Optional.empty(), true, false, net.minecraft.server.dialog.DialogAction.CLOSE, List.of(
			new net.minecraft.server.dialog.body.PlainMessage(Component.literal(t.isEmpty() ? own(l).contains("birthday") ? "Automatic. It's also " + i.name() + "'s birthday month, so birthday decorations are up too." : "Automatic: decorations go up for real-world holidays and birthdays." : t.equals("none") ? "No decorations at any time of year." : "Decorated for " + name(t) + ", all year round." + (sharing(l).size() > 1 ? " Roommates each choose their own theme, and both are shown." : "")).withColor(0xFFFFFF), 300),
			new net.minecraft.server.dialog.body.PlainMessage(Component.literal("Sneak + right-click a decoration to move it. Sneak + punch to keep it as an item. Punch to take it down.").withColor(0x909090), 300)), List.of());
		List<net.minecraft.server.dialog.ActionButton> a = new ArrayList<>();
		String[] all = { "", "xmas", "halloween", "easter", "none", "birthday", "thanks", "valentine", "newyear" };
		int[] colors = { 0x9AD0FF, 0x7AFF7A, 0xFF9A50, 0xFFE88A, 0xD0A8A8, 0xFF9AC8, 0xE09050, 0xFF88B8, 0xFFE478 };
		String[] say = { "Follows the real-world calendar: Christmas, New Year's, Valentine's Day, Easter, Halloween and Thanksgiving. Also decorates for birthdays.", "A tree, wreaths, mistletoe, stockings, and red, blue, green and yellow lights.", "A jack-o'-lantern, bats, a gravestone, and black, orange and purple lights.", "Baskets, eggs, bunnies, flowers, and yellow, blue and pink lights.", "No decorations, including birthdays.", "Balloons, streamers, bunting, a pile of presents, and lights in every color.", "A cornucopia, a wreath of leaves, a paper turkey, pumpkins, and orange, gold and red lights.", "Heart wreaths, roses, paper hearts, and pink, red and white lights.", "A countdown ball, star wreath, confetti, clock, and gold, silver and blue lights." };
		for (int k : new int[] { 0, 1, 8, 7, 2, 6, 3, 5, 4 }) a.add(Hearts.btn(Component.literal((all[k].equals(t) ? "✔ " : "") + (k == 0 ? "Automatic" : k == 4 ? "None" : k == 5 ? "Birthday" : name(all[k]))).withColor(colors[k]), say[k], k == 8 ? Rooms.CODE + 50 : k == 7 ? Rooms.CODE + 29 : k == 6 ? Rooms.CODE + 25 : k == 5 ? Rooms.CODE + 23 : C + 1 + k, 200));
		if (!seasons(l).isEmpty()) {
			a.add(Hearts.btn(Component.literal("Lights: " + (noLights(l) ? "Off" : "On")).withColor(noLights(l) ? 0xD0A8A8 : 0xFFE08A), noLights(l) ? "Click to put the lights back up." : "Click to take down only the lights.", C + 6, 200));
			a.add(Hearts.btn(Component.literal((seasons(l).size() > 1 ? "Tree, balloons and the like: " : season(l).equals("xmas") ? "Tree: " : season(l).equals("easter") ? "Basket: " : season(l).equals("birthday") ? "Balloons: " : season(l).equals("thanks") ? "Cornucopia: " : season(l).equals("valentine") ? "Roses: " : season(l).equals("newyear") ? "Countdown ball: " : "Jack-o'-lantern: ") + (noTree(l) ? "Off" : "On")).withColor(noTree(l) ? 0xD0A8A8 : 0xFFE08A), noTree(l) ? "Click to put this back up." : "Click to take down only this.", C + 7, 200));
			a.add(Hearts.btn(Component.literal("Small decorations: " + (Trimmings.allDown(l) ? "Off" : "On")).withColor(Trimmings.allDown(l) ? 0xD0A8A8 : 0xFFE08A), "The pieces on doors, ceilings, walls and floors. Punch one to take down just that piece.", C + 9, 200));
			a.add(Hearts.btn(Component.literal("Get a decoration set").withColor(0x9AD0FF), "Gives you one door, ceiling, wall and floor decoration to place yourself.", C + 10, 200));
			a.add(Hearts.btn(Component.literal("Get string lights").withColor(0x9AD0FF), "Gives you eight string lights to hang on walls.", C + 8, 200));
		}
		p.openDialog(net.minecraft.core.Holder.direct(new net.minecraft.server.dialog.MultiActionDialog(common, a, java.util.Optional.of(new net.minecraft.server.dialog.ActionButton(new net.minecraft.server.dialog.CommonButtonData(Component.literal("Close"), 150), java.util.Optional.empty())), 1)));
	}
	private static String name(String t) { return t.equals("xmas") ? "Christmas" : t.equals("easter") ? "Easter" : t.equals("birthday") ? "a birthday" : t.equals("thanks") ? "Thanksgiving" : t.equals("valentine") ? "Valentine's Day" : t.equals("newyear") ? "New Year's" : "Halloween"; }
	/** its buttons: 0 opens it */
	static void press(ServerPlayer p, ServerLevel lv, Rooms.Live l, int n) {
		if (n == 13) theme(l, "birthday");
		if (n == 15) theme(l, "thanks");
		if (n >= 1 && n <= 5) theme(l, new String[] { "", "xmas", "halloween", "easter", "none" }[n - 1]);
		if (n == 6 || n == 7) toggle(lv, l, n == 7);
		if (n == 9) Trimmings.toggle(l);
		if (n == 10 && !seasons(l).isEmpty()) { for (String t : seasons(l)) for (String k : new String[] { "door_", "hang_", "wall_", "floor_", "" }) Decor.give(p, Decor.item(k + t, 1)); return; }
		if (n == 8 && !seasons(l).isEmpty()) { for (String t : seasons(l)) Decor.give(p, Decor.item("lights_" + t, 8)); p.sendOverlayMessage(Component.literal("Eight strings of lights. Right-click a wall to hang one.").withColor(0x8AE08A)); return; }
		page(p, l);
	}

	// ---- the owner: "shift-right clicking decor in the room should give you the ability to move it"
	private static final class Move { Rooms.Live l; Deck d; int since = Life.now; BlockPos at; float yaw; }
	private static final Map<UUID, Move> MOVING = new HashMap<>();
	/** how high the floor is in that block (a carpet's nothing), or NaN: something's in it */
	static double floor(ServerLevel lv, BlockPos b) {
		var s = lv.getBlockState(b); var c = s.getCollisionShape(lv, b);
		if (!lv.getFluidState(b).isEmpty() || !s.isAir() && !(s.getBlock() instanceof net.minecraft.world.level.block.CarpetBlock)) return Double.NaN;
		if (!c.isEmpty()) return b.getY() + c.max(Direction.Axis.Y);
		var u = lv.getBlockState(b.below()).getCollisionShape(lv, b.below());
		return u.isEmpty() ? Double.NaN : b.getY() - 1 + Math.min(1, u.max(Direction.Axis.Y));
	}
	private static boolean fits(ServerLevel lv, Rooms.Live l, BlockPos b) { return l.scan.cells.contains(b) && !Double.isNaN(floor(lv, b)) && !taken(lv, b, false); }
	private static void grab(ServerPlayer p, Rooms.Live l, Deck d) {
		if (MOVING.values().stream().anyMatch(m -> m.d == d) || d.at == null) return;
		Move m = new Move(); m.l = l; m.d = d; m.at = d.at; MOVING.put(p.getUUID(), m);
		if (d.hit != null) { d.hit.setWidth(0); d.hit.setHeight(0); }                          // (out of the way of your hand)
		p.sendOverlayMessage(Component.literal("Look where you want it, and right-click to set it down.").withColor(0xFFE08A));
		Life.at(p, "playsound minecraft:block.wool.break neutral @s ~ ~ ~ 0.7 1.3");
	}
	/** (every tick) it goes where you're looking, if there's room for it there; walk off, or take too long about it, and it's where it last was */
	private static void moving() {
		for (var e : List.copyOf(MOVING.entrySet())) {
			Move m = e.getValue(); ServerPlayer p = Life.server.getPlayerList().getPlayer(e.getKey());
			if (m.d.at == null || m.d.all.isEmpty() || stands().stream().noneMatch(x -> x.d == m.d) || m.l.scan == null) { MOVING.remove(e.getKey()); continue; }
			if (p == null || p.isRemoved() || !(p.level() instanceof ServerLevel lv) || lv != m.d.all.get(0).e.level() || p.isSpectator() || p.position().distanceTo(m.d.pos) > 14 || Life.now - m.since > 1200) { set(m, null); MOVING.remove(e.getKey()); continue; }
			Vec3 eye = p.getEyePosition();
			var hit = lv.clip(new net.minecraft.world.level.ClipContext(eye, eye.add(p.getLookAngle().scale(6)), net.minecraft.world.level.ClipContext.Block.OUTLINE, net.minecraft.world.level.ClipContext.Fluid.NONE, p));
			if (hit.getType() != net.minecraft.world.phys.HitResult.Type.BLOCK) continue;
			BlockPos b = lv.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.CarpetBlock ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
			for (int i = 0; i < 3 && Double.isNaN(floor(lv, b)) && lv.getBlockState(b).isAir(); i++) b = b.below();      // (looking at a wall: the floor under that)
			if (!fits(lv, m.l, b)) continue;
			m.yaw = p.getYRot() + 180;
			Vec3 to = new Vec3(b.getX() + 0.5, floor(lv, b), b.getZ() + 0.5), by = to.subtract(m.d.pos);
			if (by.lengthSqr() < 1e-6) continue;
			for (Props.Prop x : m.d.all) if (x.e != null) x.e.setPos(x.e.position().add(by));
			m.d.pos = to; m.at = b.immutable();
		}
	}
	private static void set(Move m, ServerPlayer p) {
		boolean first = DECKS.get(m.l) == m.d;
		for (Rooms.Live x : sharing(m.l)) { if (first) { x.h.placed = m.at.asLong(); x.h.placedYaw = m.yaw; } else x.h.spots.put("tree:" + m.d.season, m.at.asLong() + "," + m.yaw); x.scanAt = -1000; }
		Rooms.dirty = true; tree(m.d); m.d.retry = 0;                                          // (made afresh there, a second from now)
		if (p != null) { Life.at(p, "playsound minecraft:block.wool.place neutral @a[distance=..10] ~ ~ ~ 0.8 1"); p.sendOverlayMessage(Component.literal("There.").withColor(0x8AE08A)); }
	}

	// ---- the lights. The owner: "Do your best to ensure they stay within the walls of the room and are near the top"
	private static void dark(Deck d) { for (Props.Prop p : d.lights) p.discard(); d.lights.clear(); d.strung = ""; d.looked = null; }
	private record Face(BlockPos b, Direction in) {}
	/** along one level all the way round, as near the ceiling as there's wall to hang them on (a cornice of stairs is no wall: it's under that); only on whole blocks, in clear air inside of the room, and not across a picture */
	private static List<Face> walls(ServerLevel lv, Rooms.Live l) {
		Map<Integer, Integer> tops = new HashMap<>(); java.util.Set<Long> done = new java.util.HashSet<>(); int floor = l.r.y - 1;
		for (BlockPos s : l.scan.stands) if (done.add(BlockPos.asLong(s.getX(), 0, s.getZ()))) { int y = s.getY(); while (l.scan.cells.contains(new BlockPos(s.getX(), y + 1, s.getZ()))) y++; tops.merge(y, 1, Integer::sum); floor = Math.min(floor, s.getY()); }
		if (tops.isEmpty()) return List.of();
		int top = Collections.max(tops.entrySet(), Map.Entry.comparingByValue()).getKey();
		List<Face> best = List.of(); double most = 5;                                             // (three or four blocks of wall's no garland)
		for (int y = top; y >= Math.max(floor + 1, top - 2); y--) {
			List<Face> o = new ArrayList<>();
			for (BlockPos c : l.scan.cells) {
				if (c.getY() != y || !lv.getBlockState(c).isAir()) continue;
				for (Direction d : Direction.Plane.HORIZONTAL) { BlockPos w = c.relative(d); if (!l.scan.cells.contains(w) && lv.getBlockState(w).isCollisionShapeFullBlock(lv, w)) o.add(new Face(c, d.getOpposite())); }
			}
			if (!o.isEmpty()) { java.util.Set<BlockPos> hung = new java.util.HashSet<>(); BlockPos m = o.get(0).b; for (var e : lv.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, new net.minecraft.world.phys.AABB(m).inflate(24, 2, 24))) for (BlockPos q : BlockPos.betweenClosed(BlockPos.containing(e.getBoundingBox().minX + 0.01, e.getBoundingBox().minY + 0.01, e.getBoundingBox().minZ + 0.01), BlockPos.containing(e.getBoundingBox().maxX - 0.01, e.getBoundingBox().maxY - 0.01, e.getBoundingBox().maxZ - 0.01))) hung.add(q.immutable()); o.removeIf(f -> hung.contains(f.b)); }
			double n = o.size() * (1 - 0.18 * (top - y));
			if (n > most) { most = n; best = o; }
		}
		return best.size() > 110 ? best.subList(0, 110) : best;
	}
	/** (each second) up they go, once somebody's done the decorating; and round again if the room's changed */
	private static void string(ServerLevel lv, Rooms.Live l, Deck d) {
		List<String> kinds = new ArrayList<>(up(l)); kinds.removeIf(q -> off(l, q, h -> h.noLights)); String now = String.join(AND, kinds);
		boolean want = !kinds.isEmpty() && DECKS.entrySet().stream().noneMatch(e -> e.getValue() != d && !e.getValue().lights.isEmpty() && sharing(l).contains(e.getKey()));
		if (!want) { if (!d.lights.isEmpty()) dark(d); return; }
		if (d.looked == l.scan) return;                                                           // (nobody's looked the room over since)
		d.looked = l.scan;
		List<Face> all = new ArrayList<>(walls(lv, l));
		all.sort(java.util.Comparator.<Face>comparingInt(f -> f.in.get2DDataValue()).thenComparingInt(f -> f.in.getAxis() == Direction.Axis.Z ? f.b.getZ() : f.b.getX()).thenComparingInt(f -> f.in.getAxis() == Direction.Axis.Z ? f.b.getX() : f.b.getZ()));
		String as = now + all.hashCode();
		if (as.equals(d.strung) && d.lights.stream().noneMatch(p -> p.done || p.e == null || p.e.isRemoved())) return;
		dark(d); d.looked = l.scan; d.strung = as;
		for (int i = 0, turn = 0; i < all.size(); turn++) {
			Face f = all.get(i); Direction along = f.in.getAxis() == Direction.Axis.Z ? Direction.EAST : Direction.SOUTH;
			int n = i + 2 < all.size() && all.get(i + 1).equals(new Face(f.b.relative(along), f.in)) && all.get(i + 2).equals(new Face(f.b.relative(along, 2), f.in)) ? 3 : 1;
			Props.Prop p = stood(lv, Vec3.atCenterOf(f.b.relative(along, n / 2)), "bm:home_lights_" + kinds.get(turn % kinds.size()) + "_" + n, f.in.toYRot(), 1);
			if (p != null) d.lights.add(p);
			i += n;
		}
	}

	/** punched: that one's down for the season. The rest stays */
	private static void down(ServerLevel lv, Stand x) {
		String id = id(x.l, x.d.season); for (Rooms.Live o : sharing(x.l)) o.h.noTree = o.h.noTree.isEmpty() ? id : o.h.noTree + AND + id;
		Rooms.dirty = true; Vec3 v = x.d.pos; if (v != null) lv.sendParticles(net.minecraft.core.particles.ParticleTypes.POOF, v.x, v.y + 0.6, v.z, 10, 0.25, 0.4, 0.25, 0.01); BlockPos sndAt = x.l.host != null ? x.l.host.blockPosition() : (v != null ? BlockPos.containing(v) : new BlockPos(x.l.r.x, x.l.r.y, x.l.r.z)); lv.playSound(null, sndAt, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(Identifier.withDefaultNamespace("block.wool.break")), net.minecraft.sounds.SoundSource.BLOCKS, 0.8f, 1f);
		tree(x.d); x.l.scanAt = -1000;
	}
	static final String HIT = "bm.hdeco";
	static void init() {
		Decor.init(); Trimmings.init();
		net.fabricmc.fabric.api.event.player.AttackEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !e.entityTags().contains(HIT) || !(level instanceof ServerLevel lv)) return net.minecraft.world.InteractionResult.PASS;
			for (Stand x : stands()) if (x.d.hit == e) {
				if (p.isShiftKeyDown() && (x.l.r.owner.equals(p.getUUID().toString()) || p.isCreative())) {      // (into your pocket; and they put up another)
					if (MOVING.values().stream().anyMatch(m -> m.d == x.d)) return net.minecraft.world.InteractionResult.SUCCESS;
					Decor.give(p, Decor.item(x.d.season, 1)); tree(x.d);
					// (whoever else lives in there, too: a roommate had one up in the same spot before you'd seen it go. The owner: "picking up a follower's tree did not remove it")
					for (Rooms.Live o : sharing(x.l)) for (Stand y : stands()) if (y.l == o) y.d.retry = Life.now + Trimmings.AGAIN;
					p.sendOverlayMessage(Component.literal("Yours to keep. They'll put up another in a while.").withColor(0x8AE08A));
				}
				else if (x.l.r.owner.equals(p.getUUID().toString()) || p.isCreative()) down(lv, x);
				else p.sendOverlayMessage(Component.literal("That's " + x.l.r.ownerName + "'s to take down.").withColor(0xC8B090));
				return net.minecraft.world.InteractionResult.SUCCESS;
			}
			return net.minecraft.world.InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || p.isSpectator() || !e.entityTags().contains(HIT)) return net.minecraft.world.InteractionResult.PASS;
			if (hand != net.minecraft.world.InteractionHand.MAIN_HAND) return net.minecraft.world.InteractionResult.SUCCESS;
			for (Stand x : stands()) if (x.d.hit == e) {
				if (!x.l.r.owner.equals(p.getUUID().toString()) && !p.isCreative()) p.sendOverlayMessage(Component.literal("That's " + x.l.r.ownerName + "'s to move.").withColor(0xC8B090));
				else if (p.isSecondaryUseActive()) grab(p, x.l, x.d);
				else p.sendOverlayMessage(Component.literal("Sneak + right-click: move it.  Sneak + punch: keep it.  Punch: take it down.").withColor(0xC8B090));
			}
			return net.minecraft.world.InteractionResult.SUCCESS;
		});
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p)) return net.minecraft.world.InteractionResult.PASS;
			Move m = MOVING.get(p.getUUID());
			if (m == null) return net.minecraft.world.InteractionResult.PASS;
			if (hand == net.minecraft.world.InteractionHand.MAIN_HAND && Life.now - m.since > 5) { MOVING.remove(p.getUUID()); set(m, p); }
			return net.minecraft.world.InteractionResult.FAIL;                                    // (and nothing else: no chest opened, no block put down)
		});
	}
	/** is something standing there, or hanging there, already? (still: only what stays where it's put. Not still: anything of the pack's, too - a statue, a doll) */
	static boolean taken(ServerLevel lv, BlockPos b, boolean still) { return taken(lv, b, still, false); }
	static boolean taken(ServerLevel lv, BlockPos b, boolean still, boolean ignoreBroom) {
		if (!ignoreBroom && Tidy.hasBroom(b)) return true;
		var box = new net.minecraft.world.phys.AABB(b).expandTowards(0, 0.9, 0).inflate(0.12, 0, 0.12).contract(0, 0.05, 0);
		return !lv.getEntities((net.minecraft.world.entity.Entity) null, box, e -> !e.isRemoved() && !e.entityTags().contains("bm.lifeprop") && !e.entityTags().contains(HIT) && !e.entityTags().contains(Rooms.ANCHOR) && (
			e instanceof net.minecraft.world.entity.decoration.ArmorStand a && !a.isMarker() || e instanceof net.minecraft.world.entity.decoration.HangingEntity || e instanceof net.minecraft.world.entity.decoration.Cushion || e instanceof net.minecraft.world.entity.vehicle.VehicleEntity
			|| !still && (e instanceof Display || e instanceof net.minecraft.world.entity.Interaction))).isEmpty();
	}
	/** (RoomLife.begin "deck") */
	static int deck(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!todo(l)) return 0;
		List<String> have = up(l), news = new ArrayList<>(seasons(l)); news.removeAll(have); String kind = news.isEmpty() ? season(l) : news.get(0);
		boolean x = kind.equals("xmas"), egg = kind.equals("easter"), cake = kind.equals("birthday");
		l.h.decked = id(l); Rooms.dirty = true;
		boolean fall = kind.equals("thanks"), val = kind.equals("valentine"), ny = kind.equals("newyear");
		if (fall) Hobbies.keep(lv, l, "bm:home_turkey", "Paper Turkey", "hx", "Gobble.");
		else if (val) Hobbies.keep(lv, l, "bm:home_roses", "Rose Bouquet", "hx", "Happy Valentine's Day.");
		else if (ny) Hobbies.keep(lv, l, "bm:home_nyball", "Countdown Ball", "hx", "Happy New Year!");
		else if (cake) Hobbies.keep(lv, l, "bm:home_partyhat", "Party Hat", "hx", "For somebody's birthday.");
		else Hobbies.keep(lv, l, x ? "bm:home_star" : egg ? "bm:home_basket" : new String[] { "minecraft:cobweb", "minecraft:jack_o_lantern", "minecraft:candle" }[Rooms.rnd(3)], x ? "The Star" : egg ? "Easter Eggs" : "Something Spooky", "hx", x ? "Up till January." : egg ? "Hidden, and found again." : "Boo.");
		Life.gesture(l.host, "point", 34, -1); Life.face(l.host, st.r, "happy", 140);
		Life.particles(l.host, x ? "minecraft:snowflake" : val ? "minecraft:heart" : ny || cake ? "minecraft:firework" : egg || fall ? "minecraft:happy_villager" : "minecraft:smoke", 8);
		Life.at(l.host, "playsound minecraft:entity.item_frame.add_item neutral @a[distance=..12] ~ ~ ~ 0.8 1");
		if (x) { Life.at(l.host, "playsound minecraft:block.note_block.bell neutral @a[distance=..14] ~ ~ ~ 0.5 1.5"); if (close && !noTree(l)) RoomDays.owe(near, l.host, l.r.key, "hd.tree", "happy"); }
		return 100;
	}

	/** (Rooms.room, each time it's looked over) nobody walks through the tree */
	static void seen(Rooms.Live l) { for (Stand x : stands()) if (x.d.at != null && l.scan.stands.size() > 8) l.scan.stands.remove(x.d.at); Trimmings.seen(l); }

	private static void tree(Deck d) { for (Props.Prop p : d.all) p.discard(); d.all.clear(); d.at = null; if (d.hit != null) d.hit.discard(); d.hit = null; }
	private static void bare(Deck d) { tree(d); dark(d); if (d.hat != null) d.hat.discard(); d.hat = null; d.bone = null; }

	/** a corner, out of the way: with walls at its back, not under the frame, and nothing standing there that anybody needs to get to */
	static BlockPos corner(ServerLevel lv, Rooms.Live l) {
		BlockPos best = null; double bv = 0.5; BlockPos frame = new BlockPos(l.r.x, l.r.y, l.r.z);
		for (BlockPos b : l.scan.stands) {
			if (!l.scan.cells.contains(b.above()) || Double.isNaN(floor(lv, b)) || taken(lv, b, false)) continue;
			double v = 0;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				var s = lv.getBlockState(b.relative(d));
				if (s.getBlock() instanceof net.minecraft.world.level.block.DoorBlock || s.getBlock() instanceof net.minecraft.world.level.block.BedBlock || s.hasBlockEntity()) v -= 3;
				else if (!l.scan.cells.contains(b.relative(d))) v += 1;
			}
			if (b.distSqr(frame) < 5) v -= 1;
			v += (b.hashCode() & 7) * 0.01;
			if (v > bv) { bv = v; best = b; }
		}
		return best;
	}

	private static Props.Prop stood(ServerLevel lv, Vec3 at, String item, float yaw, double size) {
		String s = String.format(java.util.Locale.ROOT, "%.3ff", size);
		Props.Prop p = new Props.Prop(); p.from = at; p.landed = true;
		p.e = Props.spawn(lv, at, (item.startsWith("bm:home_lights") ? "brightness:{sky:15,block:15}," : "") + "item_display:\"none\",transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[" + s + "," + s + "," + s + "]}");
		if (p.e == null) return null;
		p.e.snapTo(at, yaw, 0); p.e.getSlot(0).set(Props.stack(item)); Props.ALL.add(p);
		return p;
	}

	/** (Town, each second) the tree's up while it's the season and somebody's in; costumes on; and it's all taken down after */
	/** a season's corner piece: up, if there's room for it and it's wanted; and away, if there isn't any more */
	private static void piece(ServerLevel lv, Rooms.Live l, Deck d, String now, boolean first) {
		if (d.at != null && MOVING.values().stream().noneMatch(m -> m.d == d) && (Double.isNaN(floor(lv, d.at)) || !now.equals(d.season) || !l.scan.cells.contains(d.at) || taken(lv, d.at, true))) { tree(d); d.retry = Life.now + 40; }
		if (d.at == null && Life.now >= d.retry && !off(l, now, h -> h.noTree) && stands().stream().noneMatch(e -> e.d != d && e.d.at != null && now.equals(e.d.season) && (l.scan.cells.contains(e.d.at) || sharing(l).contains(e.l)))) {
			d.retry = Life.now + 400; d.season = now;
			String[] w = first ? null : l.h.spots.getOrDefault("tree:" + now, "").split(","); BlockPos put = first ? l.h.placed == Long.MIN_VALUE ? null : BlockPos.of(l.h.placed) : w.length == 2 ? BlockPos.of(Long.parseLong(w[0])) : null; float faced = first ? l.h.placedYaw : w.length == 2 ? Float.parseFloat(w[1]) : 0;                  // (where you put it, if there's still room for it there)
			boolean yours = put != null && fits(lv, l, put);
			BlockPos b = yours ? put : l.scan.stands.size() < 8 ? null : corner(lv, l);
			if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("DECOR {} at {}'s: {} of {} places", now, l.r.key, b, l.scan.stands.size());
			if (b != null) {
				d.at = b; Vec3 v = d.pos = new Vec3(b.getX() + 0.5, floor(lv, b), b.getZ() + 0.5); float yaw = yours ? faced : (b.hashCode() & 3) * 90;
				if (now.equals("xmas")) {
					double k = l.scan.cells.contains(b.above()) && l.scan.cells.contains(b.above(2)) ? 1.42 : 1.3;                              // (no wider than its block)
					add(d, stood(lv, v.add(0, k / 2, 0), "bm:home_tree", yaw, k));
					for (int i = 0; i < 3; i++) { double a = Math.toRadians(yaw + 40 + i * 115); Vec3 q = v.add(Math.cos(a) * 0.46, 0.15, Math.sin(a) * 0.46); if (!l.scan.cells.contains(BlockPos.containing(q))) continue; add(d, stood(lv, q, "bm:home_present_" + i, i * 37f, 0.3)); }
				} else if (now.equals("easter")) add(d, stood(lv, v.add(0, 0.32, 0), "bm:home_basket", yaw + 20, 0.64));
				else if (now.equals("thanks")) add(d, stood(lv, v.add(0, 0.47, 0), "bm:home_cornucopia", yours ? yaw : toward(v, Rooms.spot(l)), 0.94));
				else if (now.equals("valentine")) add(d, stood(lv, v.add(0, 0.47, 0), "bm:home_roses", yours ? yaw : toward(v, Rooms.spot(l)), 0.94));
				else if (now.equals("newyear")) add(d, stood(lv, v.add(0, 0.58, 0), "bm:home_nyball", yours ? yaw : toward(v, Rooms.spot(l)), 1.15));
				else if (now.equals("birthday")) add(d, stood(lv, v.add(0, 0.7, 0), "bm:home_balloons", yaw, 1.4));
				else add(d, stood(lv, v.add(0, 0.35, 0), "minecraft:jack_o_lantern", yours ? yaw : toward(v, Rooms.spot(l)), 0.7));
				l.scan.stands.remove(b);
				d.hit = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);      // (something to punch: a picture of a tree can't be)
				if (d.hit != null) { d.hit.addTag(HIT); d.hit.setPos(v.x, v.y, v.z); d.hit.setWidth(0.9f); d.hit.setHeight(now.equals("xmas") || now.equals("birthday") ? 1.4f : 0.7f); lv.addFreshEntity(d.hit); }
			}
		}
	}
	/** 4.1g: Immediately populate holiday decor on the same tick a room loads (even before the follower host spawns), eliminating visible pop-in. */
	static void ensureRoom(MinecraftServer s, ServerLevel lv, Rooms.Live l) {
		if (l == null || l.h == null || l.scan == null || lv == null) return;
		syncRoom(lv, l);
	}
	private static void syncRoom(ServerLevel lv, Rooms.Live l) {
		if (!l.h.decked.isEmpty()) {                                                               // (one of them's over: down that comes. The others stay up)
			List<String> still = new ArrayList<>(); for (String q : seasons(l)) if (in(l.h.decked, id(l, q))) still.add(id(l, q));
			String left = String.join(AND, still);
			if (!left.equals(l.h.decked)) { l.h.decked = left; Rooms.dirty = true; l.scanAt = -1000; if (left.isEmpty()) { Hobbies.drop(lv, l, "hx"); Deck d = DECKS.remove(l); if (d != null) bare(d); } }
		}
		List<String> ups = up(l); String now = ups.isEmpty() ? "" : ups.get(0); boolean host = sharing(l).stream().min(java.util.Comparator.comparing(x -> x.id)).orElse(l) == l;
		Deck d = DECKS.computeIfAbsent(l, k -> new Deck());
		// (two of them up in one room, from before anybody knew it was one: the first keeps its own)
		if (d.at != null && sharing(l).stream().anyMatch(x -> x != l && x.id.compareTo(l.id) < 0 && DECKS.get(x) instanceof Deck o && o.at != null)) { tree(d); d.retry = Life.now + 40; }
		if (now.isEmpty() && d.at != null) tree(d);
		if (!now.isEmpty()) piece(lv, l, d, now, true);
		// (and one of each other season's, seen to by one of them)
		Map<String, Deck> more = MORE.computeIfAbsent(l, k -> new HashMap<>());
		more.entrySet().removeIf(e -> { if (host && ups.indexOf(e.getKey()) > 0) return false; bare(e.getValue()); return true; });
		if (host) for (int k = 1; k < ups.size(); k++) piece(lv, l, more.computeIfAbsent(ups.get(k), z -> new Deck()), ups.get(k), false);
		if (now.equals("xmas") && d.at != null && Life.now % 80 < 20 && !d.all.isEmpty()) Life.at(d.all.get(0).e, "particle minecraft:end_rod ~ ~0.1 ~ 0.25 0.4 0.25 0.002 1");
		string(lv, l, d);
		// (the wreath they used to put in a frame: the owner, "The wreaths go on doors")
		if (now.equals("xmas") && !l.h.starred && !l.h.decked.isEmpty()) { l.h.starred = true; Rooms.dirty = true; if (Hobbies.has(lv, l, "hx")) { Hobbies.drop(lv, l, "hx"); Hobbies.keep(lv, l, "bm:home_star", "The Star", "hx", "Up till January."); } }
		Trimmings.keep(lv, l, ups);
		if (l.host != null && (Week.masked(l) || party(l) && !Outfits.hatted(l.host))      /* (5.6, the owner: the blocks worn on their heads were "a bit too clunky"; the real costumes are Outfits') */) dress(lv, l, d); else if (d.hat != null) { d.hat.discard(); d.hat = null; d.bone = null; }
	}
	static void tick(MinecraftServer s) {
		for (net.minecraft.world.entity.Entity e : net.blackmarket.companion.body.Present.watched(HIT)) if (stands().stream().noneMatch(x -> x.d.hit == e)) e.discard();      // (left by a crash)
		Trimmings.sweep();
		DECKS.entrySet().removeIf(e -> { if (Rooms.LIVE.get(e.getKey().id) == e.getKey()) return false; bare(e.getValue()); return true; });
		MORE.entrySet().removeIf(e -> { if (Rooms.LIVE.get(e.getKey().id) == e.getKey()) return false; e.getValue().values().forEach(Holidays::bare); return true; });
		for (Rooms.Live l : Rooms.LIVE.values()) {
			ServerLevel lv = Rooms.level(s, l.r);
			if (l.h == null || l.scan == null || lv == null) { Deck d = DECKS.remove(l); if (d != null) bare(d); continue; }
			syncRoom(lv, l);
		}
	}
	private static void add(Deck d, Props.Prop p) { if (p != null) d.all.add(p); }
	private static float toward(Vec3 a, Vec3 b) { return Care.toward(a, b); }

	// ================================================================ costumes
	/** (Accessories) is this follower currently wearing a holiday costume hat or spa mask? */
	static boolean dressed(net.minecraft.world.entity.TamableAnimal f) {
		for (var e : DECKS.entrySet()) if (e.getKey().host == f && e.getValue().hat != null && !e.getValue().hat.done) return true;
		return false;
	}
	/** 4.1f: True when wearing a holiday hat (excludes spa face mask), used so hats override Leo's helmet. */
	static boolean wearingHat(net.minecraft.world.entity.TamableAnimal f) {
		for (var e : DECKS.entrySet()) {
			if (e.getKey().host == f && e.getValue().hat != null && !e.getValue().hat.done && e.getValue().hat.e != null && !e.getValue().hat.e.isRemoved()) {
				Identifier id = e.getValue().hat.e.getSlot(0).get().get(DataComponents.ITEM_MODEL);
				if (id != null && !id.getPath().equals("home_facemask")) return true;
			}
		}
		return false;
	}

	/** (a hat for the day itself: nobody has one on in bed) */
	private static boolean party(Rooms.Live l) { return up(l).contains("birthday") && (Town.birthday(l.r.key) == 0 || forced.equals("birthday")) && !(Life.STATES.get(l.host) instanceof Life.S st && st.lying != 0); }
	/** on its head, and drawn there by the client in the head's own pose, as a Champion's regalia is (Bodies.boneTag, ClientBodies.wear) */
	private static void dress(ServerLevel lv, Rooms.Live l, Deck d) {
		Life.S st = Life.STATES.get(l.host);
		if (st == null) return;
		if (d.hat != null && !d.hat.done && d.hat.e != null && !d.hat.e.isRemoved() && d.bone != null && !d.bone.isRemoved()) return;
		if (d.hat != null) d.hat.discard();
		d.hat = null; d.bone = null;
		if (!Week.masked(l) && (l.r.key.equals("gem") || l.r.key.equals("chaos") || l.r.key.equals("fract"))) return;                         // (6.5, the owner: "not the party hat on the Gem": it sat on its face)
		String[] as = Week.masked(l) ? new String[] { "bm:home_facemask", "a mask" } : new String[] { "bm:home_partyhat", "a party hat" };
		String role = !(st.r.j.get("bones") instanceof com.google.gson.JsonObject b) || !b.has("head") || b.get("head").isJsonNull() ? "head" : b.get("head").getAsString();
		Display.ItemDisplay head = Seat.part(l.host, role);
		float[][] boxes = head == null || as == null ? null : Geom.boxesOf(head);
		if (boxes == null || boxes.length == 0) return;
		float[] big = boxes[0]; double most = -1;
		for (float[] b : boxes) { double v = (double) (b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2]); if (v > most) { most = v; big = b; } }
		if (big[4] - big[1] < 0.6f * Math.max(big[3] - big[0], big[5] - big[2])) {                     // (a crown or a brim: it's the lot of them that's the head)
			big = big.clone();
			for (float[] b : boxes) if ((double) (b[3] - b[0]) * (b[4] - b[1]) * (b[5] - b[2]) > most * 0.2) for (int i = 0; i < 3; i++) { big[i] = Math.min(big[i], b[i]); big[i + 3] = Math.max(big[i + 3], b[i + 3]); }
		}
		float w = Math.max(big[3] - big[0], big[5] - big[2]), h = big[4] - big[1], cx = -(big[0] + big[3]) / 2, cz = -(big[2] + big[5]) / 2, size, y;      // (the boxes are about the middle of the model; and a display's drawn half a turn round from it)
		boolean hat = as[0].equals("bm:home_witch") || as[0].equals("bm:home_santa") || as[0].equals("bm:home_partyhat");
		if (hat) { size = w * (as[0].equals("bm:home_partyhat") ? 0.95f : 1.25f); y = big[4] + size * (l.r.key.equals("kettle") ? 0.2f : 0.47f); }
		else { size = Math.max(w, h) * 1.14f; y = (big[1] + big[4]) / 2; }
		ItemStack it = Props.stack(as[0]);
		CompoundTag t = new CompoundTag(); t.putString("a", st.r.pre + role); t.putBoolean("bmwear", true);
		t.putFloat("x", cx); t.putFloat("y", y); t.putFloat("z", cz); t.putFloat("s", size);
		CustomData.set(DataComponents.CUSTOM_DATA, it, t);
		Props.Prop p = new Props.Prop(); p.from = head.position(); p.landed = true;
		// (nothing to be seen of it, till the client knows whose head it's on)
		p.e = Props.spawn(lv, head.position(), Props.WORN);
		if (p.e == null) return;
		p.e.getSlot(0).set(it); Props.ALL.add(p);
		p.bone = head; p.dur = Integer.MAX_VALUE; d.hat = p; d.bone = head; net.blackmarket.companion.body.Bodies.soon();
	}
	/** (every tick) */
	static void run() { moving(); }

	// ================================================================ the day itself
	private static boolean once(Town.House h, String what, long n) { if (h.did.getOrDefault(what, -1L) == n) return false; h.did.put(what, n); Town.touch(); return true; }

	/** (Town, every other second, with somebody at home) */
	static void day(ServerPlayer p, ServerLevel lv, List<Rooms.Live> home, Town.House h, long day, long t) {
		if (gifts() && t >= 2500 && t < 11500) {
			if (h.did.getOrDefault("gifts", -1L) != day && (forced.isEmpty() || h.did.getOrDefault("gifts", -1L) < day)) { Rooms.Live big = Town.biggest(home); if (big != null && Town.gather(lv, big, "gifts", 5)) once(h, "gifts", day); }
			for (Rooms.Live l : home) if (yours(p, l, h)) return;
		}
		if (costumes()) {
			for (Rooms.Live l : home) {
				if (!in(l, p) || h.did.getOrDefault("boo:" + l.r.key, -1L) == day || !Chatter.quiet(p) || !(Life.STATES.get(l.host) instanceof Life.S st) || st.lying != 0 || !Life.free(st)) continue;
				if (boo(p, l, st)) { once(h, "boo:" + l.r.key, day); return; }
			}
			if (t >= 10000 && t < 12700 && h.did.getOrDefault("trick:3", -1L) != day) for (Rooms.Live l : home) {
				if (h.did.getOrDefault("trickat:" + l.r.key, -1L) == day || !Town.gather(lv, l, "trick", 3)) continue;
				once(h, "trickat:" + l.r.key, day);
				for (int i = 1; i <= 3; i++) if (once(h, "trick:" + i, day)) break;
				break;
			}
		}
		if (up(p.getUUID()) && t >= 16200 && t < 17500 && Life.now >= asked) { asked = Life.now + 400; Rooms.Live big = Town.biggest(home); if (big != null) Town.gather(lv, big, "newyear", 5); }
	}
	private static int asked;
	private static boolean in(Rooms.Live l, ServerPlayer p) { return l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above()); }

	static boolean boo(ServerPlayer p, Rooms.Live l, Life.S st) {
		String line = Outfits.wearing(l.host).equals("ha") ? Dangers.word(l.r.key, "fx.ha") : null;                  // (5.6: only whoever has a real costume on has one to show)
		if (line == null || !Words.say(p, l.host, line, Chatter.Kind.ANSWER, "happy", "spread")) return false;
		st.lookId = p.getId(); st.lookUntil = Life.now + 100;
		return true;
	}

	/** its present to you: a small one, a real one, once a year from each */
	static boolean yours(ServerPlayer p, Rooms.Live l, Town.House h) {
		if (Rooms.giftless(l.r) || !in(l, p) || p.isSpectator() || h.did.getOrDefault("xyou:" + l.r.key, -1L) == year() || !l.h.moved || !Chatter.quiet(p) || !(Life.STATES.get(l.host) instanceof Life.S st) || !Life.free(st) || !l.task.isEmpty() || p.distanceTo(l.host) > 7) return false;
		String[] what = Rooms.treat(l.r.key);
		if (what == null || !Words.say(p, l.host, Dangers.word(l.r.key, "hd.you"), Chatter.Kind.ANSWER, "happy", "")) return false;
		once(h, "xyou:" + l.r.key, year());
		st.lookId = p.getId(); st.lookUntil = Life.now + 160;
		Life.begin(st, "room", 80);
		Duo.later(1, () -> { if (l.host == st.f && !p.isRemoved() && !Care.holds(st, "dish", "bm:home_present_" + Rooms.rnd(3), Care.toward(l.host.position(), p.position()), 70)) RoomLife.hold(l, "bm:home_present_" + Rooms.rnd(3), 70, "", false); });
		Duo.later(70, () -> {
			if (p.isRemoved()) return;
			for (int i = 0, n = 1 + Rooms.rnd(Integer.parseInt(what[1])); i < n; i++) {
				if (what[0].startsWith("bm:")) { Life.at(p, "loot give @s loot bm:items/" + what[0].substring(3)); continue; }
				ItemStack it = new ItemStack(BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(what[0])).orElse(Items.COOKIE));
				if (!p.getInventory().add(it)) Life.give(p, it);
			}
			Life.at(p, "playsound minecraft:item.bundle.drop_contents neutral @s ~ ~ ~ 0.9 1.1"); Life.at(p, "playsound minecraft:block.note_block.bell neutral @s ~ ~ ~ 0.5 1.8");
			if (l.host != null) { Speech.note(p, l.host, Component.literal("a present, from " + Ties.name(l.r.key)).withColor(0xFFB0B0)); Life.particles(l.host, "minecraft:heart", 3); }
			if (l.host != null && Life.STATES.get(l.host) == st && st.act.equals("room") && l.task.isEmpty()) Life.end(st);
		});
		return true;
	}

	// ================================================================ together (RoomLife.Party)
	/** (RoomLife.run) somebody's turn to give: who to other, and what they're given goes up in their room */
	static void give(ServerLevel lv, RoomLife.Party p, Rooms.Live who, Rooms.Live other, ServerPlayer near) {
		RoomLife.hold(who, "bm:home_present_" + (p.step % 3), 200, "", false);
		Props.Prop x = who.prop;
		Life.gesture(who.host, "spread", 30, other.host.getId());
		if (near != null) Words.say(near, who.host, Ties.word(who.r.key, "hd.gift", other.r.key), Chatter.Kind.PACK, "happy", "");
		Duo.later(80, () -> {
			if (other.host == null || who.host == null || x == null || x.done) return;
			Props.give(x, other.host, new Vec3(0, other.host.getBbHeight() * 0.7, 0.45)); x.dur = Life.now - x.t0 + 70;
			Life.at(other.host, "playsound minecraft:item.bundle.insert neutral @a[distance=..12] ~ ~ ~ 0.9 1");
			if (Life.STATES.get(other.host) instanceof Life.S o) { Life.gesture(other.host, "cheer", 34, who.host.getId()); Life.face(other.host, o.r, "happy", 160); if (Life.STATES.get(who.host) instanceof Life.S w) Ties.closer(UUID.fromString(p.host.r.owner), w, o, 8); }
			Life.particles(other.host, "minecraft:happy_villager", 6);
			if (near != null && !near.isRemoved()) Words.say(near, other.host, Ties.word(other.r.key, "hd.ta", who.r.key), Chatter.Kind.PACK, "happy", "");
			Town.House h = Town.of(UUID.fromString(other.r.owner));
			if (h.did.getOrDefault("xgot:" + other.r.key, -1L) == year()) return;                          // (one a year goes up on the wall)
			String look = Rooms.wish(other.r.key);
			if (look != null && other.scan != null && Hobbies.keep(lv, other, "minecraft:" + look, "From " + Ties.name(who.r.key) + ", Christmas " + year(), "x" + year(), "Unwrapped very carefully, and kept.")) once(h, "xgot:" + other.r.key, year());
		});
	}

	/** (RoomLife.run, each second) waiting for midnight. False: it's gone by, or somebody slept through it */
	static boolean countdown(ServerLevel lv, RoomLife.Party p, ServerPlayer near) {
		long t = clock(); UUID id = UUID.fromString(p.host.r.owner);
		if (p.won) return Life.now < p.next;
		if (t < 12000 || t > MIDNIGHT + 300) return false;
		p.until = Life.now + 400;
		if (t < FROM) return true;
		if (t < MIDNIGHT) {
			int n = (int) ((MIDNIGHT - t + 19) / 20);
			if (n > 10 || n == p.step - 100) return true;
			p.step = 100 + n;
			if (near != null) near.sendOverlayMessage(Component.literal(n + "...").withColor(0xFFE066).withStyle(s -> s.withBold(true)));
			Life.at(p.host.host, "playsound minecraft:block.note_block.pling neutral @a[distance=..20] ~ ~ ~ 0.7 " + (n <= 3 ? "1.4" : "1.0"));
			for (Rooms.Live l : p.who) if ((n + l.r.key.hashCode()) % 2 == 0) Life.gesture(l.host, "hop", 16, -1);
			return true;
		}
		p.won = true; p.next = Life.now + 360;
		once(Town.of(id), "newyear", LocalDate.now().toEpochDay());
		if (near != null) near.sendOverlayMessage(Component.literal("Happy New Year!").withColor(0xFFE066).withStyle(s -> s.withBold(true)));
		int i = 0;
		for (Rooms.Live l : p.who) {
			if (!(Life.STATES.get(l.host) instanceof Life.S st)) continue;
			Life.gesture(l.host, "cheer", 60, -1); Life.face(l.host, st.r, "happy", 300); Life.particles(l.host, "minecraft:firework", 12);
			Ties.feel(id, l.r.key, "buzz", "New Year's Eve", 9000);
			if (near != null && i++ < 4) { final int k = i; Duo.later(10 + k * 50, () -> { if (l.host != null && !near.isRemoved()) Words.say(near, l.host, Dangers.word(l.r.key, "hd.year"), Chatter.Kind.PACK, "happy", ""); }); }
		}
		Life.at(p.host.host, "playsound minecraft:block.bell.use neutral @a[distance=..30] ~ ~ ~ 1 1.2");
		BlockPos c = p.host.host.blockPosition(); int top = lv.getHeight(Heightmap.Types.MOTION_BLOCKING, c.getX(), c.getZ());
		int[] colors = { 0xFFD84A, 0xE8453C, 0x57B65A, 0x3F8FE0, 0xE58FAE, 0xF4F1EA };
		if (lv.dimensionType().hasSkyLight()) for (int k = 0; k < 7; k++) {
			int kk = k; double x = c.getX() + 0.5 + Rooms.rnd(13) - 6, z = c.getZ() + 0.5 + Rooms.rnd(13) - 6;
			Duo.later(6 + k * 22, () -> { if (p.host.host != null) Life.at(p.host.host, String.format(java.util.Locale.ROOT, "summon minecraft:firework_rocket %.1f %d %.1f {LifeTime:%d,FireworksItem:{id:\"minecraft:firework_rocket\",count:1,components:{\"minecraft:fireworks\":{flight_duration:2b,explosions:[{shape:\"%s\",colors:[I;%d,%d],has_twinkle:true}]}}}}",
				x, top + 2, z, 24 + Rooms.rnd(8), kk % 3 == 0 ? "large_ball" : kk % 3 == 1 ? "star" : "burst", colors[kk % 6], colors[(kk + 2) % 6])); });
		}
		return true;
	}
}
