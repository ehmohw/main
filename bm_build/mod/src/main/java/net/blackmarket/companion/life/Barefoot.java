package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.ShelfBlock;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * [feet] SHOES OFF. The owner: "Emma, Celi, Ava, & Pearl will remove their footwear if they're on a beach, setting their shoes neatly beside them so they can relax in the sun ... Bender can steal the shoes if he's an active follower"; "setting a shelf
 * block on the wall by the floor can create a shoe rack for followers to remove and place their shoes while in their room"; and "actually leave their shoes on the rack and walk around (unless they decide to put them back on, or unless the
 * player calls them to be active)". And their toenails, painted: "persistent until they change it next, or remove it" (RoomShoes keeps the color). And: "if you gift them gold, only while they're barefoot, they will gain anklets and a toe ring (only visible when barefoot, but
 * persistent)", and shears take it off, "with no consequences".
 *   THE BEACH  (Outdoors.shore) down on the sand, off with them, and a while in the sun; then whatever they do at the seaside, barefoot. Moving on, or the weather turns: back for them. In a hurry, they're simply on again.
 *   THE RACK   (Rooms) a shelf at floor level. Three pairs to a shelf, each where the shelf has nothing of yours.
 *   THE KEEPER OF BONDS has no shoes, nor any feet as a rule: "Model feet that are only seen when she rests on a beach or has a shoe rack in her room". They're hung on her skirt, and gone again with the beach, or the rack.
 *   And barefoot, sitting, they cross their ankles (SitPose.cross) and wiggle their toes (toes).
 *   A pair is two models of its own in the world (never saved, never an item: there's nothing to take), and the legs wear models with bare feet (shoes_art.py). The movement's ShoePose's; the skirt's, Seat's.
 */
public final class Barefoot {
	private Barefoot() {}

	private enum At { TAKING, SUN, OFF, FETCHING, PUTTING }
	static final class Pair {
		final Life.S st; final TamableAnimal f; final SitPose.Rig r; final String who; final boolean indoors, never; boolean shelf, left, noProps;         // (indoors: at home, or in somebody else's; shelf: on a rack; never: there aren't any shoes; noProps: arrived barefoot with no free rack slot)
		Vec3 at, sits; float yaw; At now = At.TAKING; int since = Life.now, until, wear = -1; BlockPos rack; int slot;
		final Props.Prop[] shoe = new Props.Prop[2]; final String[] shoeModel = { "", "" }; final int[] color = new int[2]; final boolean[] off = new boolean[2]; String legs = "";
		int taken = -1; Entity by; boolean home;                                          // (the one that's been run off with, and whose mouth, or hands, it's in; and that it's on its way back)
		int nails = -1, coat; float faces; Props.Prop brush, pot;
		final float[] low = new float[2];                                                // (how much lower the ground is, where each of them stands: off the edge of a towel)
		Pair(Life.S st, SitPose.Rig r, String who, boolean indoors, boolean shelf, boolean left) { this.st = st; f = st.f; this.r = r; this.who = who; this.indoors = indoors; this.shelf = shelf; this.left = left; never = !wearer(st.r.key); if (!Pajamas.on(f)) for (int n = 0; n < 2; n++) shoeModel[n] = Footwear.took(Seat.part(f, legRole(st.r.key, (n == 0 ^ left) ? 0 : 1)), indoors); }
		final Props.Prop[] feet = new Props.Prop[2];                                     // (the Keeper's, only there while they're to be seen)
		int wade, waded;                                                                 // (paddling: how many bits of the water's edge it's still got to walk along; when it was last splashed)
		int wig, wigEnds, wigTicks, wigMode; long wigAt;                                           // (toes: when next, till when, for how long, mode; and since when)
		boolean isSun() { return now == At.SUN; }
		final Footwear.Sock[] on = new Footwear.Sock[2]; Footwear.Sock next, fell; int grime, fresh; String socks = ""; boolean sockMirror; int sockAt, fellAt; final Props.Prop[] floor = new Props.Prop[2]; final net.minecraft.world.entity.Interaction[] box = new net.minecraft.world.entity.Interaction[2]; Props.Prop held;      // (on its right foot and its left; what's going on, what's on the floor, and since when)
		boolean sits() { return nails >= 0 || !socks.isEmpty(); }
		final int[] len = new int[2]; boolean trim;                                      // (how long its nails have grown; and that it's shears in its hand, and not a brush)
	}
	private static final Map<TamableAnimal, Pair> PAIRS = new java.util.LinkedHashMap<>();
	private static final java.util.Set<String> FEMALE_SHOES = java.util.Set.of("emma", "celi", "ava", "pearlq", "ashur", "allie", "vivi");
	private static final java.util.Set<String> MALE_SHOES = java.util.Set.of("leo", "demo", "dennis", "chef", "neighbor", "tul", "capshun", "emerson", "axel", "aristo", "steve");
	/** 4.2b: Dynamic Lightbringer form (scoreboard bm.lhform: 0 = female, 1 = male, per player). */
	static int lightbringerForm(String owner) {
		if (owner == null || owner.isEmpty() || Life.server == null) return 0;
		var obj = Life.server.getScoreboard().getObjective("bm.lhform");
		if (obj == null) return 0;
		try {
			ServerPlayer p = Life.server.getPlayerList().getPlayer(java.util.UUID.fromString(owner));
			if (p != null) {
				var sc = Life.server.getScoreboard().getPlayerScoreInfo(p, obj);
				return sc != null && sc.value() == 1 ? 1 : 0;
			}
		} catch (IllegalArgumentException ignored) {}
		return 0;
	}
	static boolean isLightbringerMale(String owner) { return lightbringerForm(owner) == 1; }
	/** Male human-like followers + male Lightbringer: closed-toe ONLY, never barefoot, 3 sock colors (black/white/gray), no polish/self-care/beach lounge. */
	static boolean isMaleFoot(String owner, String key) { return key != null && (MALE_SHOES.contains(key) || (key.equals("lightbringer") && isLightbringerMale(owner))); }
	static boolean isFemaleFoot(String owner, String key) { return key != null && (FEMALE_SHOES.contains(key) || key.equals("keeper") || (key.equals("lightbringer") && !isLightbringerMale(owner))); }
	/** Role name for the leg/shin model that carries shoes & socks (Capshun uses shinr/shinl). */
	static String legRole(String key, int foot) { return "capshun".equals(key) ? (foot == 0 ? "shinr" : "shinl") : (foot == 0 ? "legr" : "legl"); }
	/** somebody with shoes to take off (excludes Pearlman, Cecil, and monster bipeds) */
	static boolean wearer(String key) { return key != null && (FEMALE_SHOES.contains(key) || MALE_SHOES.contains(key) || key.equals("lightbringer")); }
	/** somebody who uses shoe-rack / sock systems at all */
	/** 4.4, the owner: "Ashur hates closed-toed shoes - she will go barefoot in most biomes and scenarios (even in the nether/end) and will only wear socks or shoes if the player chooses them": what you choose is kept (RoomShoes.footLockState), and it's bare feet otherwise */
	static boolean barefooter(String key) { return "ashur".equals(key); }
	/** no pair of their own */
	static boolean none(String key) { return "keeper".equals(key) || barefooter(key); }
	static boolean goes(String key) { return wearer(key) || "keeper".equals(key); }
	private static final Map<TamableAnimal, Integer> NEXT = new WeakHashMap<>();

	/** its own words (shoes.txt) */
	private static Map<String, Map<String, List<String>>> LINES = Map.of();
	static String word(String key, String what) { return Words.one(LINES, key, what); }
	static List<String> words(String key, String what) { return LINES.getOrDefault(key, Map.of()).getOrDefault(what, List.of()); }

	/** (Life.init, first of all: dye/tickle/jewelry/gold/shears, before anything else a click might mean) */
	static void clicks() {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) ->
			!level.isClientSide() && hand == net.minecraft.world.InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && Roster.ready() && (Pedicure.give(p, target, p.getMainHandItem()) || Footwear.handed(p, target, p.getMainHandItem()) || FootSteps.clicked(p, target, p.getMainHandItem()) || gold(p, target, p.getMainHandItem()))
				? net.minecraft.world.InteractionResult.SUCCESS : net.minecraft.world.InteractionResult.PASS);
	}
	/** (Life.init, last: its tick comes after everybody else's) */
	static void init() {
		Footwear.init();
		FootSpa.init();
		LINES = Words.read("shoes.txt");
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(RoomShoes::load);
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> { if (Roster.ready()) tick(); if (Life.now % 6000 == 7) RoomShoes.save(); });
	}

	static void stopping() { Pedicure.stopping(); for (Pair p : List.copyOf(PAIRS.values())) on(p, false); PAIRS.clear(); NEXT.clear(); FootSteps.stopping(); FootSpa.stopping(); SockRun.stopping(); Rack.stopping(); Towels.stopping(); RoomShoes.save(); }

	// ------------------------------------------------------------------------------------------------ who, and in what
	static SitPose.Rig rig(String key, String leg) { return SitPose.rig(key, leg); }

	// ------------------------------------------------------------------------------------------------ the switch
	/**
	 * /bmcompanion lounge off|on (the owner: "an admin-only command that doesnt mention feet or barefoot that can entirely disable this portion of the mod (immediately putting all shoes back onto followers permanently unless
	 * re-enabled), cleaning up leftover shoe models, preventing the animations from occuring"). Kept with the world. Colors and gold are remembered for when it's on again. (Skirts go on sitting down: they're nothing to do with it)
	 */
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
		var c = net.minecraft.commands.Commands.literal("lounge").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_ADMIN)))
			.executes(x -> { x.getSource().sendSuccess(() -> Component.literal("Lounging is " + (RoomShoes.disabled() ? "off." : "on.")), false); return RoomShoes.disabled() ? 0 : 1; });
		for (boolean on : new boolean[] { true, false }) c.then(net.minecraft.commands.Commands.literal(on ? "on" : "off").executes(x -> {
			RoomShoes.disable(!on);
			int n = on ? 0 : clear(x.getSource().getServer());
			if (on) for (Life.S st : List.copyOf(Life.STATES.values())) if (goes(st.r.key) && st.act.equals("shore")) Life.end(st);      // (settled on a beach already: they settle again)
			x.getSource().sendSuccess(() -> Component.literal(on ? "Lounging is on." : "Lounging is off, until it's turned on again. " + n + " tidied away."), true);
			return 1;
		}));
		return c;
	}

	/** Hidden admin toggle: /bmcompanion polishmenu on|off — shows the Polish & Jewelry tab inside Accessories. */
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> polishMenuCommand() {
		var c = net.minecraft.commands.Commands.literal("polishmenu").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_ADMIN)))
			.executes(x -> { x.getSource().sendSuccess(() -> Component.literal("Polish menu is " + (RoomShoes.polishMenuOn() ? "on." : "off.")), false); return RoomShoes.polishMenuOn() ? 1 : 0; });
		for (boolean on : new boolean[] { true, false }) c.then(net.minecraft.commands.Commands.literal(on ? "on" : "off").executes(x -> {
			RoomShoes.setPolishMenu(on);
			x.getSource().sendSuccess(() -> Component.literal("Polish menu is now " + (on ? "on." : "off.")), true);
			return 1;
		}));
		return c;
	}

	/** Admin command: /bmcompanion unlockshoes — unlocks all shoe types and jewelry for Emma, Ava, Celi, Pearl, Ashur, and Keeper. */
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> unlockShoesCommand() {
		return net.minecraft.commands.Commands.literal("unlockshoes").requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_ADMIN)))
			.executes(x -> {
				String owner = x.getSource().getEntity() instanceof ServerPlayer sp ? sp.getUUID().toString() : "";
				if (owner.isEmpty()) return 0;
				for (String k : List.of("emma", "ava", "celi", "pearlq", "keeper", "ashur", "allie", "vivi", "lightbringer")) {
					String id = owner + "|" + k;
					RoomShoes.data.open.add(id);
					RoomShoes.data.stirrup.add(id);
					RoomShoes.data.lace.add(id);
					RoomShoes.data.jewelUnlocked.add(id);
				}
				RoomShoes.dirty = true;
				RoomShoes.save();
				x.getSource().sendSuccess(() -> Component.literal("Unlocked all shoe types & jewelry for Emma, Ava, Celi, Pearl, and Keeper."), true);
				return 1;
			});
	}

	/** everything as it was: shoes on, and nothing of ours left standing anywhere that's loaded */
	private static int clear(net.minecraft.server.MinecraftServer s) {
		int n = PAIRS.size() + FootSteps.clearAll() + FootSpa.clearAll();
		for (Pair a : List.copyOf(PAIRS.values())) on(a, false);
		PAIRS.clear(); NEXT.clear();
		right();
		List<Entity> left = new ArrayList<>();
		for (ServerLevel l : s.getAllLevels()) for (Entity e : l.getAllEntities()) if (e instanceof Display.ItemDisplay d && e.entityTags().contains("bm.lifeprop") && ours(d)) left.add(e);
		for (Entity e : left) e.discard();
		return n + left.size();
	}
	private static boolean ours(Display.ItemDisplay d) {
		var id = ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL);
		if (id == null || !id.getNamespace().equals("bm")) return false;
		for (String p : new String[] { "shoe_", "shoeonly_", "sandaloff_", "flipoff_", "slipperoff_", "laceoff_", "loaferoff_", "rainoff_", "snowoff_", "rain_", "snow_", "loafer_", "msock_", "holey_", "sockdown_", "stripedown_", "fuzzydown_", "longdown_", "stirrupdown_", "holeydown_", "unshod_", "polish_", "footprint_", "sand_mound" }) if (id.getPath().startsWith(p)) return true;
		return false;
	}

	/** has it got shoes on that come off? (not in a form with greaves, nor in the air) */
	static boolean can(Life.S st) {
		if (RoomShoes.disabled()) return false;
		String who = Footwear.who(st);
		if (!RoomShoes.hasRack(who, st.r.key) && (st.f.entityTags().contains(Rooms.PET) || isMaleFoot(who, st.r.key))) return false;       // (4.4, the owner: "Queen Pearl doesn't lounge on beaches": a rack's for at home. 4.2b had asked for one everywhere)
		if (st.r.key.equals("keeper")) return Seat.part(st.f, "skirt") != null && Seat.has("unshod_kb_legr");
		if (!wearer(st.r.key) || Life.hovering(st.f)) return false;
		boolean male = isMaleFoot(who, st.r.key);
		for (int i = 0; i < 2; i++) {
			Display.ItemDisplay d = Seat.part(st.f, legRole(st.r.key, i));
			if (d == null) return false;
			String p = Seat.plain(d);
			if (male ? !Seat.has("msock_white_" + p) : !Seat.has("unshod_" + p)) return false;
		}
		return true;
	}
	static boolean off(TamableAnimal f) { return PAIRS.containsKey(f); }
	/** it's in the middle of it: nothing else moves it */
	static boolean posed(Entity f) { Pair p = f instanceof TamableAnimal t ? PAIRS.get(t) : null; return p != null && (p.now == At.TAKING || p.now == At.SUN || p.now == At.PUTTING || p.sits()); }
	static boolean busy(TamableAnimal f) { Pair p = PAIRS.get(f); return p != null && (posed(f) || p.now == At.FETCHING); }

	// ------------------------------------------------------------------------------------------------ the beach
	static boolean wants(Life.S st) { return !off(st.f) && Life.now >= NEXT.getOrDefault(st.f, 0) && can(st); }

	/** down here, facing as it does: true if there's room by it for a pair of shoes */
	static boolean beach(ServerLevel level, ServerPlayer p, Life.S st) {
		if (isMaleFoot(p.getUUID().toString(), st.r.key)) return false;   // 4.2b: male followers have no beach lounge scenes
		if (!wearer(st.r.key)) {                                                                  // (nothing to take off: down, and feet out)
			Pair a = never(st, p.getUUID().toString(), false);
			if (Towels.at(st.f) instanceof Towels.Towel t) { a.at = t.at(); a.yaw = t.yaw(); }
			a.now = At.SUN; a.until = lounges(st);
			st.f.addTag("bm.lfz"); st.moveTo = null; st.moveToE = null; st.f.getNavigation().stop();
			Life.gesture(st.f, ShoePose.name("rest", a.r), a.until, -1);
			Words.say(p, st.f, word(st.r.key, "sh.off"), Chatter.Kind.REACT, "happy", "");
			return true;
		}
		Display.ItemDisplay leg = Seat.part(st.f, "legr");
		if (leg == null) return false;
		SitPose.Rig r = rig(st.r.key, Seat.plain(leg));
		Towels.Towel on = Towels.at(st.f);
		Vec3 at = on != null ? on.at() : st.f.position(); float yaw = on != null ? on.yaw() : st.f.getYRot();
		// Already barefoot in the field: go straight into feet-in-the-sand without spawning extra shoes!
		if (Footwear.isFieldBare(st.f)) {
			Pair a = new Pair(st, r, p.getUUID().toString(), false, false, false);
			a.at = at; a.yaw = yaw; a.color[0] = a.color[1] = RoomShoes.polish(p.getUUID().toString(), st.r.key); grown(a);
			a.noProps = true; a.off[0] = a.off[1] = true; a.now = At.SUN; a.until = lounges(st);
			PAIRS.put(st.f, a);
			st.f.addTag("bm.lfz"); st.moveTo = null; st.moveToE = null; st.f.getNavigation().stop();
			Life.gesture(st.f, ShoePose.name("rest", r), a.until, -1);
			String w = on == null ? null : on.shade() ? word(st.r.key, "sh.shade") : null;
			if (on != null && w == null) w = word(st.r.key, "sh.towel");
			Words.say(p, st.f, w != null ? w : word(st.r.key, "sh.off"), Chatter.Kind.REACT, "happy", "");
			return true;
		}
		int side = side(level, r, at, yaw);
		if (side < 0) { NEXT.put(st.f, Life.now + 300); return false; }
		Pair a = start(st, r, p.getUUID().toString(), false, false, side == 1, at, yaw);
		low(a, level);
		a.until = ShoePose.TIMES.end + lounges(st);
		Life.gesture(st.f, ShoePose.name(false, false, a.left, r), a.until, -1);
		String w = on == null ? null : on.shade() ? word(st.r.key, "sh.shade") : null;
		if (on != null && w == null) w = word(st.r.key, "sh.towel");
		Words.say(p, st.f, w != null ? w : word(st.r.key, "sh.off"), Chatter.Kind.REACT, "happy", "");
		return true;
	}

	/** (RoomShoes) a guest's, by the door: off, and set down on the floor beside it */
	static boolean floor(ServerLevel level, Life.S st, String who, Vec3 at, float yaw) {
		Display.ItemDisplay leg = Seat.part(st.f, legRole(st.r.key, 0));
		if (leg == null || !can(st) || off(st.f) || !there(st.f, at)) return false;
		SitPose.Rig r = rig(st.r.key, Seat.plain(leg));
		int side = side(level, r, at, yaw);
		if (side < 0) return false;
		Pair a = start(st, r, who, true, false, side == 1, at, yaw);
		low(a, level);
		a.wear = Integer.MAX_VALUE;
		Life.gesture(st.f, ShoePose.name(false, false, a.left, r), ShoePose.TIMES.end + SitPose.UP + 14, -1);
		return true;
	}

	/** which side of it there's room for a pair: 0 its right, 1 its left, -1 neither */
	static int side(ServerLevel level, SitPose.Rig r, Vec3 at, float yaw) {
		int first = ThreadLocalRandom.current().nextInt(2);
		for (int s : new int[] { first, 1 - first }) {
			boolean ok = true;
			for (int n = 0; n < 2 && ok; n++) {
				Vec3 v = at.add(Seat.turned(side(ShoePose.rest(r, false, n, true), s == 1).at(), yaw));
				ok = clear(level, v);
				for (Pair o : PAIRS.values()) {
					if (o.never || o.f.level() != level) continue;
					if (o.now != At.OFF && o.at.distanceToSqr(v) < 0.55 * 0.55) ok = false;                    // (somebody's sitting there)
					for (Props.Prop q : o.shoe) if (q != null && q.e != null && !q.e.isRemoved() && q.e.position().distanceToSqr(v) < 0.34 * 0.34) ok = false;
				}
			}
			if (ok) return s;
		}
		return -1;
	}
	private static void low(Pair a, ServerLevel level) {
		for (int n = 0; n < 2; n++) {
			Vec3 v = a.at.add(Seat.turned(side(ShoePose.rest(a.r, false, n, true), a.left).at(), a.yaw));
			a.low[n] = (float) (top(level, v) - a.at.y);
		}
	}
	/** how high the ground is there: a carpet's an inch of it */
	private static double top(ServerLevel level, Vec3 v) {
		BlockPos b = BlockPos.containing(v.x, v.y + 0.05, v.z);
		var c = level.getBlockState(b).getCollisionShape(level, b);
		return b.getY() + (c.isEmpty() ? 0 : c.max(Direction.Axis.Y));
	}

	private static boolean clear(ServerLevel level, Vec3 v) {
		BlockPos b = BlockPos.containing(v.x, v.y + 0.05, v.z);
		var c = level.getBlockState(b).getCollisionShape(level, b);
		return (c.isEmpty() || c.max(Direction.Axis.Y) < 0.13) && level.getFluidState(b).isEmpty() && level.getBlockState(b.below()).isFaceSturdy(level, b.below(), Direction.UP);
	}

	/** the owner's: "wading". It's had its lie-down, and it's off along the edge of the water, barefoot, till a wave comes. (Outdoors.shore, each second) true while it's at it. to: the next bit of the edge */
	static boolean wading(ServerLevel level, ServerPlayer p, Life.S st, java.util.function.Supplier<Vec3> to) {
		Pair a = PAIRS.get(st.f);
		if (a == null || a.wade <= 0 || a.now != At.OFF || a.indoors) return false;
		if (a.waded > 0 && Life.now - a.waded < 60) return true;                                     // (getting its breath back)
		if (st.moveTo != null && !st.arrived) {
			// (a wave: up its shins, and it's back up the sand)
			if (Life.now - a.waded > 200 && ThreadLocalRandom.current().nextInt(7) == 0 && wet(level, st.f.blockPosition())) {
				a.waded = Life.now; a.wade--;
				st.moveTo = null; st.f.getNavigation().stop();
				Life.at(st.f, "playsound minecraft:entity.generic.splash neutral @a[distance=..16] ~ ~ ~ 0.35 0.8");
				Life.at(st.f, "particle minecraft:splash ~ ~0.1 ~ 0.6 0.05 0.6 0.1 40");
				FootSteps.wet(st.f, 300, 5);
				wiggle(st.f, 2, ShoePose.MODE_STARTLED);
				Life.gesture(st.f, "hop", 18, -1); Life.face(st.f, st.r, "surprised", 70);
				RoomDays.owe(p, st.f, st.r.key, null, "", word(st.r.key, "sh.wade"));
			}
			return true;
		}
		if (--a.wade <= 0) { st.stage = 1; NEXT.put(st.f, Life.now + 2400); return false; }
		Vec3 v = to.get();
		if (v == null) { a.wade = 0; return false; }
		Life.go(st, v, 0.6, 0.42); st.stage = Math.min(st.stage, 900);
		return true;
	}
	private static boolean wet(ServerLevel level, BlockPos b) { for (Direction d : Direction.Plane.HORIZONTAL) for (int y = 0; y >= -1; y--) if (level.getFluidState(b.relative(d).above(y)).is(net.minecraft.tags.FluidTags.WATER)) return true; return level.getFluidState(b).is(net.minecraft.tags.FluidTags.WATER); }

	/** no more beach: back for them, if there's time for it */
	static void leaving(ServerPlayer p, List<Life.S> crew, boolean fight) {
		for (Life.S st : crew) {
			Pair a = PAIRS.get(st.f);
			if (a == null || a.indoors || a.now == At.FETCHING || a.now == At.PUTTING) continue;
			if (a.never || fight || a.now == At.TAKING || p.position().distanceTo(a.at) > 14) { on(a, true); continue; }
			if (a.taken >= 0 || Life.busy(st)) continue;
			fetch(a);
			Words.say(p, st.f, word(st.r.key, "sh.on"), Chatter.Kind.REACT, "", "");
		}
	}

	/** over to them, and on again */
	private static void fetch(Pair a) {
		if (!a.indoors) { Life.end(a.st); Life.begin(a.st, "shoes", 0); }
		a.now = At.FETCHING; a.since = Life.now;
		Life.go(a.st, a.at, 0, a.indoors ? 0.65 : 0.95);
	}

	// ------------------------------------------------------------------------------------------------ Bender
	/** a pair of p's lying about on the sand, that nobody's got hold of */
	static Pair lying(ServerPlayer p, List<Life.S> crew) {
		List<Pair> l = new ArrayList<>();
		for (Life.S st : crew) { Pair a = PAIRS.get(st.f); if (a != null && !a.indoors && a.taken < 0 && (a.now == At.SUN && Life.now - a.since > ShoePose.TIMES.end + 100 || a.now == At.OFF) && a.shoe[0] != null && a.shoe[1] != null) l.add(a); }
		return l.isEmpty() ? null : l.get(ThreadLocalRandom.current().nextInt(l.size()));
	}
	static boolean still(Pair a) { return PAIRS.get(a.f) == a; }
	static void grab(Pair a, Entity dog) {
		a.taken = ThreadLocalRandom.current().nextInt(2); a.by = dog; a.home = false;
		if (a.now == At.SUN) { a.now = At.OFF; Life.gesture(a.f, "stop", 0, -1); }
	}
	/** it's got it back, and it's off to put it with the other */
	static void back(Pair a) { if (!still(a)) return; a.by = a.f; a.home = true; a.since = Life.now; Life.end(a.st); Life.begin(a.st, "shoes", 0); Life.go(a.st, a.at, 0.8, 0.8); }
	/** (dropped, in the middle of it all) */
	static void dropped(Pair a) { if (still(a) && a.taken >= 0 && !a.home) setDown(a, false); }
	private static void setDown(Pair a, boolean by) {
		int n = a.taken; a.taken = -1; a.by = null; a.home = false;
		stand(a, n, 1);
		if (by) { thud(a); Life.gesture(a.f, "nod", 24, -1); if (a.st.act.equals("shoes")) Life.end(a.st); }
	}

	// ------------------------------------------------------------------------------------------------ the rack
	/** a pair's place on a shelf that's free: nothing of yours in it, nor anybody's shoes (-1: none) */
	static int free(ServerLevel level, BlockPos b) {
		if (!(level.getBlockEntity(b) instanceof ShelfBlockEntity s)) return -1;
		for (int k = 0; k < 3; k++) {
			boolean ok = s.getItem(k).isEmpty() && !Rack.at(level, b, k);
			for (Pair a : PAIRS.values()) if (b.equals(a.rack) && a.slot == k && a.f.level() == level) ok = false;
			if (ok) return k;
		}
		return -1;
	}
	static int freeTop(ServerLevel level, BlockPos b) {
		for (int k = 3; k < 6; k++) if (empty(level, b, k)) return k;
		return free(level, b);
	}
	/** (the Keeper) her feet out: down on the beach, or as long as there's a rack in her room */
	static Pair never(Life.S st, String who, boolean room) {
		Pair a = new Pair(st, SitPose.of(st.r.key, false), who, room, room, false);
		a.at = st.f.position(); a.yaw = st.f.getYRot(); a.now = At.OFF; a.wear = Integer.MAX_VALUE; a.off[0] = a.off[1] = true; a.color[0] = a.color[1] = RoomShoes.polish(who, st.r.key); grown(a);
		if (room) a.on[0] = a.on[1] = Footwear.kept(who, st.r.key);                                    // (the socks she had on)
		PAIRS.put(st.f, a);
		return a;
	}

	/** (body/Glue, once her skirt's where it's to be) and they go where it goes: the same place, the same turn, the same easing */
	public static void feet(ServerLevel level) {
		Footwear.each(level); Pedicure.each(level);
		for (Pair a : PAIRS.values()) {
			// (every tick: the pack dresses its legs afresh each second, and for a twentieth of one there it was in its boots again. The owner: "a bit of flashing")
			if (!a.never && a.f.level() == level && !a.f.isRemoved()) dress(a);
			if (!a.never || a.f.level() != level || a.f.isRemoved()) continue;
			Display.ItemDisplay skirt = Seat.part(a.f, "skirt");
			if (skirt == null) continue;
			for (int i = 0; i < 2; i++) {
				Props.Prop p = a.feet[i];
				boolean fresh = p == null || p.done || p.e == null || p.e.isRemoved();
				if (fresh) {
					ItemStack it = new ItemStack(Items.PAPER);
					it.set(DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "unshod_kb_leg" + (i == 0 ? "r" : "l")));
					p = a.feet[i] = Seat.prop(level, skirt.position(), skirt.getYRot(), it);
					if (p == null) continue;
					p.e.addTag(a.st.r.pre + "foot" + (i == 0 ? "r" : "l"));                           // (one of her own parts, from now on: Bodies has it move with her)
				}
				p.e.snapTo(skirt.position(), skirt.getYRot(), skirt.getXRot());
				var from = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(skirt.getEntityData()); var was = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(p.e.getEntityData());
				if (fresh || !net.blackmarket.companion.body.Rig.same(from, was)) {
					var d = (net.blackmarket.companion.mixin.DisplayAccess) p.e;
					d.bm$setInterpolation(fresh ? 0 : ((net.blackmarket.companion.mixin.DisplayAccess) skirt).bm$interpolation()); d.bm$setInterpolationDelay(0); d.bm$setTransformation(from);
				}
			}
			dress(a);
		}
	}
	private static Display.ItemDisplay leg(Pair a, String role) { if (!a.never) return Seat.part(a.f, role); Props.Prop p = a.feet[role.equals("legr") ? 0 : 1]; return p == null || p.e == null || p.e.isRemoved() ? null : p.e; }

	/** toes going: the big one up and the rest down, and the other way about, a few times over */
	private static void toes(Pair a) {
		boolean rests = a.now == At.SUN && (a.never || Life.now - a.since > ShoePose.TIMES.end) || a.now == At.OFF && a.taken < 0;
		if (a.wig == 0) a.wig = Life.now + 60 + ThreadLocalRandom.current().nextInt(160);
		if (rests && Life.now >= a.wig && Life.now >= a.wigEnds) {
			boolean sits = a.now == At.SUN || Seat.sat(a.f) || a.f.isPassenger() || a.never || a.nails >= 0;
			go(a, 1 + ThreadLocalRandom.current().nextInt(3));
			a.wig = a.wigEnds + (sits ? 90 : 500) + ThreadLocalRandom.current().nextInt(sits ? 200 : 900);
		}
		if (a.nails >= 0 && Life.now - a.nails > 118 && !a.trim && Life.now >= a.wigEnds) go(a, 2, ShoePose.MODE_SPLAY);                        // (drying: wide toe-splay!)
		if (a.wigTicks > 0 && (!rests || Life.now >= a.wigEnds)) { a.wigTicks = 0; a.wigMode = ShoePose.MODE_NORMAL; dress(a); }
	}
	/** so many times over. (How they are at any moment is the client's to say: ShoePose.toes) */
	private static void go(Pair a, int times) { go(a, times, ShoePose.MODE_NORMAL); }
	private static void go(Pair a, int times, int mode) { a.wigMode = mode; a.wigTicks = ShoePose.WIGGLE * times; a.wigEnds = Life.now + a.wigTicks; a.wigAt = a.f.level().getGameTime() % 100000L; dress(a); }
	static void wiggle(TamableAnimal f, int times, int mode) { Pair a = PAIRS.get(f); if (a != null && a.off[0] && a.on[0] == null) go(a, times, mode); }
	static void syncWiggle(TamableAnimal f, long began, int ticks, int mode) { Pair a = PAIRS.get(f); if (a != null && a.off[0] && a.on[0] == null) { a.wigMode = mode; a.wigAt = began; a.wigTicks = ticks; a.wigEnds = Life.now + ticks; dress(a); } }

	/** where it sits to reach a place on a shelf: the shelf on its right (or its left) */
	private static Vec3 by(ServerLevel level, BlockPos b, int slot) {
		Direction d = level.getBlockState(b).getValue(ShelfBlock.FACING), l = d.getCounterClockWise();
		double x = (slot % 3 - 1) * 0.3125, z = -0.24 + ShoePose.SHELF;
		return new Vec3(b.getX() + 0.5 + l.getStepX() * x + d.getStepX() * z, b.getY(), b.getZ() + 0.5 + l.getStepZ() * x + d.getStepZ() * z);
	}
	/** (the owner: "for extra shoe pairs, they can go on the top bit of the shelf") places 3 to 5: on top of it, as far above the ones inside */
	private static final double TOP = 0.75;
	/** nothing there: nothing of the player's, no pair of anybody's */
	static boolean empty(ServerLevel level, BlockPos b, int k) {
		if (k > 2) return level.getBlockEntity(b) instanceof ShelfBlockEntity && level.getBlockState(b.above()).isAir() && !Rack.at(level, b, k) && level.getEntitiesOfClass(net.minecraft.world.entity.decoration.HangingEntity.class, new net.minecraft.world.phys.AABB(b.above()).contract(0, 0.45, 0)).isEmpty();
		if (!(level.getBlockEntity(b) instanceof ShelfBlockEntity s) || !s.getItem(k).isEmpty() || Rack.at(level, b, k)) return false;
		for (Pair a : PAIRS.values()) if (b.equals(a.rack) && a.slot == k && a.f.level() == level) return false;
		return true;
	}
	static boolean racked(BlockPos b) { for (Pair a : PAIRS.values()) if (b.equals(a.rack)) return true; return false; }
	static Pair pair(TamableAnimal f) { return PAIRS.get(f); }
	/** a pair on the shelf, just as one that's been taken off would stand there */
	static void display(ServerLevel level, SitPose.Rig r, BlockPos b, int slot, String leg, java.util.function.IntFunction<ItemStack> it, Props.Prop[] to) {
		Direction right = level.getBlockState(b).getValue(ShelfBlock.FACING).getOpposite().getCounterClockWise(); float yaw = right.toYRot();
		for (int n = 0; n < 2; n++) {
			ItemStack stack = it.apply(n);
			if (stack == null || stack.isEmpty()) continue;
			ShoePose.Shoe s = ShoePose.rest(r, true, n, true); Props.Prop p = to[n] = Seat.prop(level, by(level, b, slot).add(0, slot > 2 ? TOP : 0, 0).add(Seat.turned(s.at(), yaw)), yaw - s.turn(), stack);
			if (p != null) { p.landed = true; Seat.turn(p.e, new Quaternionf().rotateX((float) Math.toRadians(s.tip())), r.k() * 16 * s.size(), 0); }
		}
	}
	static Vec3 middle(ServerLevel level, BlockPos b, int slot) { Direction d = level.getBlockState(b).getValue(ShelfBlock.FACING); Vec3 v = by(level, b, slot); return v.add(-d.getStepX() * ShoePose.SHELF, slot > 2 ? 0.25 + TOP : 0.25, -d.getStepZ() * ShoePose.SHELF); }
	static Vec3 stand(ServerLevel level, BlockPos b, int slot) { return by(level, b, slot); }

	/** off, and onto the rack (now: they're there already - nobody was looking) */
	static boolean rack(ServerLevel level, Life.S st, String who, BlockPos b, int slot, boolean now) {
		Display.ItemDisplay leg = Seat.part(st.f, legRole(st.r.key, 0));
		if (leg == null || !can(st) || off(st.f) || !now && !there(st.f, by(level, b, slot))) return false;      // (the owner: "She should actually walk them over to the shelf or only do the animation by it")
		SitPose.Rig r = rig(st.r.key, Seat.plain(leg));
		Direction wall = level.getBlockState(b).getValue(ShelfBlock.FACING).getOpposite(), right = wall.getCounterClockWise(), other = wall.getClockWise();
		BlockPos front = b.relative(wall.getOpposite());
		boolean left = !open(level, front.relative(right)) && open(level, front.relative(other));
		Pair a = start(st, r, who, true, true, left, by(level, b, slot), (left ? other : right).toYRot());
		a.rack = b; a.slot = slot;
		if (now) {
			if (Footwear.kept(who, st.r.key) instanceof Footwear.Sock s) a.on[0] = a.on[1] = s;
			else if (isMaleFoot(who, st.r.key)) a.on[0] = a.on[1] = Footwear.maleSockFor(who, st.r.key);
			for (int n = 0; n < 2; n++) { bare(a, n); stand(a, n, 1); }
			a.now = At.OFF;
		} else Life.gesture(st.f, ShoePose.name(false, true, left, r), ShoePose.TIMES.end + SitPose.UP + 14, -1);
		a.wear = Life.now + 12000 + ThreadLocalRandom.current().nextInt(16000);
		return true;
	}
	private static boolean open(ServerLevel level, BlockPos b) { return level.getBlockState(b).getCollisionShape(level, b).isEmpty(); }

	/** (Rooms) it's had enough of bare feet */
	static boolean tires(TamableAnimal f) { Pair a = PAIRS.get(f); return a != null && a.indoors && a.now == At.OFF && !a.sits() && Life.now >= a.wear; }
	static void till(TamableAnimal f, int when) { Pair a = PAIRS.get(f); if (a != null) a.wear = when; }
	static float way(TamableAnimal f) { Pair a = PAIRS.get(f); return a == null ? f.yBodyRot : a.yaw; }
	static Vec3 seatOf(TamableAnimal f) { Pair a = PAIRS.get(f); return a == null ? null : a.at; }
	static void wearAgain(TamableAnimal f) { Pair a = PAIRS.get(f); if (a != null && a.now == At.OFF && there(f, a.at)) putOn(a); }
	/** is it really there? (That it's arrived somewhere isn't enough: it may have been sent somewhere else on the way) */
	static boolean there(TamableAnimal f, Vec3 at) { double x = f.getX() - at.x, z = f.getZ() - at.z; return x * x + z * z < 0.45 * 0.45 && Math.abs(f.getY() - at.y) < 0.7; }
	/** how long for: two to five minutes, and then it's off to whatever it does at the seaside. Those who'd only sit there anyway, sit there */
	private static int lounges(Life.S st) { var t = Tastes.of(st.r.key); return t != null && java.util.Set.of("sit", "nap", "guard").contains(t.shore()) ? 1000000 : 2400 + ThreadLocalRandom.current().nextInt(3600); }
	/** which way it's sitting (null: it isn't) */
	static Float facing(TamableAnimal f) { Pair a = PAIRS.get(f); return a == null || !posed(f) ? null : (Float) (a.sits() ? a.faces : a.yaw); }
	/** its shoes are on its left (Seat: so the spear goes on the other side) */
	static boolean onLeft(TamableAnimal f) { Pair a = PAIRS.get(f); return a != null && !a.never && a.left; }
	/** (it couldn't get to them: later) */
	static void notNow(TamableAnimal f) { Pair a = PAIRS.get(f); if (a != null) a.wear = Life.now + 2400; }

	/** (Rooms) it's off out, or away: they're on its feet, or gone with it */
	/** (Life.lie) Cleanly ends any seated barefoot pose before lying down to sleep so seated skirt/poses never fight sleep. */
	static void stopPosing(TamableAnimal f) {
		Pair a = f == null ? null : PAIRS.get(f);
		if (a == null) return;
		if (a.now == At.SUN || a.now == At.TAKING || a.now == At.PUTTING || a.sits()) {
			a.now = At.OFF; a.socks = ""; a.nails = -1; tidy(a);
		}
	}
	static void wakeKeepSocks(Life.S st, String who, Footwear.Sock s) {
		if (st == null || st.f == null || who == null || off(st.f) || !wearer(st.r.key)) return;
		Display.ItemDisplay leg = Seat.part(st.f, "legr");
		if (leg == null) return;
		SitPose.Rig r = rig(st.r.key, Seat.plain(leg));
		Pair a = new Pair(st, r, who, true, false, false);
		a.at = st.f.position(); a.yaw = st.f.yBodyRot;
		a.color[0] = a.color[1] = RoomShoes.polish(who, st.r.key); grown(a);
		a.noProps = true; a.off[0] = a.off[1] = true; a.now = At.OFF;
		a.on[0] = a.on[1] = s;
		a.wear = Life.now + 6000;
		PAIRS.put(st.f, a);
		dress(a);
	}
	static void leave(TamableAnimal f, boolean dressed) {
		Pair a = f == null ? null : PAIRS.get(f);
		if (a == null) return;
		if (dressed) on(a, false); else { PAIRS.remove(f); clearProps(a); }
	}

	// ------------------------------------------------------------------------------------------------ socks
	/** not in the middle of any of this */
	static boolean idle(TamableAnimal f) { return !busy(f); }
	/** nothing on its feet at all */
	static boolean bare(TamableAnimal f) { Pair a = PAIRS.get(f); return a != null && a.on[0] == null && a.on[1] == null; }
	static Footwear.Sock sock(TamableAnimal f) { Pair a = PAIRS.get(f); return a == null ? null : a.on[0] != null ? a.on[0] : a.on[1]; }
	/** its shoes are on that shelf */
	static boolean on(TamableAnimal f, BlockPos rack) { Pair a = PAIRS.get(f); return a != null && rack.equals(a.rack); }
	/** (Footwear, clicked) the pair that box is one of: up off the floor, and as an item (null: it isn't one) */
	static ItemStack taken(Entity box) {
		for (Pair a : PAIRS.values()) if ((a.box[0] == box || a.box[1] == box) && a.fell != null && a.socks.isEmpty()) { ItemStack it = Footwear.pair(a.st.r, a.fell, a.grime); swept(a); return it; }
		for (Litter x : LITTER) if (x.box[0] == box || x.box[1] == box) { Roster.F r = Roster.of(x.f); if (r == null) return null; ItemStack it = Footwear.pair(r, x.sock, x.grime); x.gone(); LITTER.remove(x); return it; }
		return null;
	}
	static boolean lies(Entity box) { for (Pair a : PAIRS.values()) if (a.box[0] == box || a.box[1] == box) return true; for (Litter x : LITTER) if (x.box[0] == box || x.box[1] == box) return true; return Footwear.isOldBox(box); }
	/** (Footwear) what it's got off is that pair now, on the floor by it, right here; and on they go, as soon as its socks are seen to. False: there's no room for that */
	static boolean here(TamableAnimal f) {
		Pair a = PAIRS.get(f);
		if (a == null || a.never || a.now != At.OFF || a.sits() || a.taken >= 0 || !(f.level() instanceof ServerLevel level)) return false;
		int side = -1; float yaw = 0; for (int k = 0; k < 8 && side < 0; k++) { yaw = f.yBodyRot + 45 * k; side = side(level, a.r, f.position(), yaw); }
		if (side < 0) return false;
		a.shelf = false; a.rack = null; a.left = side == 1; a.at = f.position(); a.yaw = yaw; low(a, level);
		for (int n = 0; n < 2; n++) { if (a.shoe[n] != null) a.shoe[n].discard(); a.shoe[n] = null; a.shoeModel[n] = ""; stand(a, n, 0); }
		a.wear = Life.now; return true;
	}
	/** (Rack.swap) the pair that's its own now is over there: that's where it'll go for them */
	static void shift(TamableAnimal f, BlockPos b, int slot) {
		Pair a = PAIRS.get(f);
		if (a == null || a.never || a.rack == null || a.now != At.OFF || a.sits() || !(f.level() instanceof ServerLevel level)) return;
		Direction wall = level.getBlockState(b).getValue(ShelfBlock.FACING).getOpposite(), right = wall.getCounterClockWise(), other = wall.getClockWise(); BlockPos front = b.relative(wall.getOpposite());
		a.left = !open(level, front.relative(right)) && open(level, front.relative(other)); a.rack = b; a.slot = slot; a.at = by(level, b, slot); a.yaw = (a.left ? other : right).toYRot();
		for (int n = 0; n < 2; n++) { if (a.shoe[n] != null) a.shoe[n].discard(); a.shoe[n] = null; a.shoeModel[n] = ""; stand(a, n, 0); }
	}
	/** another pair, on the rack */
	static void reshoe(TamableAnimal f) { Pair a = PAIRS.get(f); if (a != null && a.rack != null) for (int n = 0; n < 2; n++) if (a.shoe[n] != null && a.shoe[n].e != null && !a.shoe[n].e.isRemoved() && Seat.part(f, role(a, n)) instanceof Display.ItemDisplay d) { String m = Footwear.off(a.who, a.st.r.key, Seat.plain(d), a.indoors); if (m.isEmpty() || !Seat.has(m)) { a.shoe[n].discard(); a.shoe[n] = null; a.shoeModel[n] = ""; continue; } a.shoeModel[n] = m; a.shoe[n].e.getSlot(0).set(Rack.trod(Seat.as(d, m), m, a.who + "|" + a.st.r.key)); } }
	/** true if this follower's shoes are currently left on the floor (not on a rack) */
	static boolean onFloor(TamableAnimal f) { Pair a = PAIRS.get(f); return a != null && a.now == At.OFF && a.rack == null && a.shoe[0] != null && a.shoe[0].e != null && !a.shoe[0].e.isRemoved(); }
	/** moves floor shoes neatly onto a free slot of the given shoe rack */
	static boolean moveShoesToRack(ServerLevel lv, TamableAnimal f, BlockPos b, int slot) {
		Pair a = PAIRS.get(f);
		if (a == null || !onFloor(f) || !(lv.getBlockState(b).getBlock() instanceof ShelfBlock)) return false;
		Direction wall = lv.getBlockState(b).getValue(ShelfBlock.FACING).getOpposite(), right = wall.getCounterClockWise(), other = wall.getClockWise();
		BlockPos front = b.relative(wall.getOpposite());
		a.left = !open(lv, front.relative(right)) && open(lv, front.relative(other));
		a.rack = b; a.slot = slot; a.at = by(lv, b, slot); a.yaw = (a.left ? other : right).toYRot();
		for (int n = 0; n < 2; n++) { if (a.shoe[n] != null) a.shoe[n].discard(); a.shoe[n] = null; stand(a, n, 0); }
		Life.gesture(f, "bow", 22, -1);
		Life.at(f, "playsound minecraft:block.wool.place neutral @a[distance=..12] ~ ~ ~ 0.6 1.2");
		return true;
	}

	/** where its socks are, on the floor (null: they aren't) */
	static Vec3 dropped(TamableAnimal f) { Pair a = PAIRS.get(f); if (a != null) for (Props.Prop p : a.floor) if (p != null && p.e != null && !p.e.isRemoved()) return p.e.position(); if (litter(f) instanceof Litter x) for (Props.Prop p : x.floor) if (p != null && p.e != null && !p.e.isRemoved()) return p.e.position(); return null; }
	static Footwear.Sock fell(TamableAnimal f) { Pair a = PAIRS.get(f); return a != null && a.fell != null ? a.fell : litter(f) instanceof Litter x ? x.sock : null; }
	static int fellGrime(TamableAnimal f) { Pair a = PAIRS.get(f); return a != null && a.fell != null ? a.grime : litter(f) instanceof Litter x ? x.grime : 0; }
	/** a pair of socks on the floor that nobody's changing just now. They're there till they're picked up, whatever goes on or comes off after */
	private static final class Litter { TamableAnimal f; Footwear.Sock sock; int grime, since = Life.now; final Props.Prop[] floor = new Props.Prop[2]; final net.minecraft.world.entity.Interaction[] box = new net.minecraft.world.entity.Interaction[2]; void gone() { for (int i = 0; i < 2; i++) { if (floor[i] != null) floor[i].discard(); if (box[i] != null) box[i].discard(); } } }
	private static final List<Litter> LITTER = new java.util.ArrayList<>();
	private static Litter litter(TamableAnimal f) { for (Litter x : LITTER) if (x.f == f) return x; return null; }
	private static void leaveThem(Pair a) {
		if (a.fell == null || a.floor[0] == null && a.floor[1] == null) { swept(a); return; }
		Litter x = new Litter(); x.f = a.f; x.sock = a.fell; x.grime = a.grime; for (int i = 0; i < 2; i++) { x.floor[i] = a.floor[i]; x.box[i] = a.box[i]; a.floor[i] = null; a.box[i] = null; } a.fell = null; LITTER.add(x);
		List<Litter> his = LITTER.stream().filter(q -> q.f == a.f).toList(); if (his.size() > 3) { his.get(0).gone(); LITTER.remove(his.get(0)); }
	}
	/** what it had on's still there: to one side, out of the way of the ones that go down in their place (null: they're on the rack already) */
	static Props.Prop[] aside(TamableAnimal f) {
		Pair a = PAIRS.get(f);
		if (a == null || a.rack != null || a.shoe[0] == null && a.shoe[1] == null) return null;
		Props.Prop[] o = { a.shoe[0], a.shoe[1] }; a.shoe[0] = a.shoe[1] = null; Vec3 by = Seat.turned(new Vector3f(0, 0, -0.42f), a.yaw);
		for (Props.Prop p : o) if (p != null && p.e != null) p.e.snapTo(p.e.position().add(by), p.e.getYRot(), 0);
		return o;
	}
	/** (Trance) Drops a held sock directly onto the floor as a pickable Footwear.BOX prop tracked in LITTER so neither Celi nor the player loses it. */
	static void dropSock(ServerLevel level, TamableAnimal f, Footwear.Sock s, int grime, Vec3 at) {
		if (level == null || f == null || s == null) return;
		double y = top(level, at);
		if (Math.abs(y - f.getY()) > 0.6) y = f.getY();
		float yaw = f.yBodyRot + ThreadLocalRandom.current().nextInt(120) - 60;
		Props.Prop pr = Seat.prop(level, new Vec3(at.x, y + 0.01, at.z), yaw, Footwear.item(s, grime));
		if (pr == null) return;
		pr.landed = true;
		Seat.turn(pr.e, new Quaternionf(), 0.90f, 0);
		Litter x = new Litter();
		x.f = f; x.sock = s; x.grime = grime;
		x.floor[0] = pr; x.box[0] = Footwear.box(level, pr.e.position());
		LITTER.add(x);
		List<Litter> his = LITTER.stream().filter(q -> q.f == f).toList();
		if (his.size() > 3) { his.get(0).gone(); LITTER.remove(his.get(0)); }
	}
	static void stow(TamableAnimal f) { Pair a = PAIRS.get(f); if (a != null && a.fell != null) { swept(a); return; } Litter x = litter(f); if (x != null) { x.gone(); LITTER.remove(x); } }
	private static void swept(Pair a) { for (int i = 0; i < 2; i++) { if (a.floor[i] != null) a.floor[i].discard(); a.floor[i] = null; if (a.box[i] != null) a.box[i].discard(); a.box[i] = null; } a.fell = null; }
	static void sockNow(TamableAnimal f, Footwear.Sock s) { Pair a = PAIRS.get(f); if (a == null || a.now != At.OFF || a.sits()) return; leaveThem(a); a.on[0] = a.on[1] = s; Footwear.wears(a.who, a.st.r.key, s); dress(a); }

	/** down it sits, and changes them: off (null), on, or the one for the other */
	static boolean socks(TamableAnimal f, Footwear.Sock s, float yaw, boolean down) {
		Pair a = PAIRS.get(f); Footwear.Sock on = sock(f);
		if (a == null || a.now != At.OFF || a.sits()) return false;
		if (isMaleFoot(a.who, a.st.r.key)) {
			// 4.2b: Male followers never remove socks or flash bare feet — cross-swap directly with a soft cloud puff!
			if (s == null) return false;
			if (!Footwear.isMaleSock(s)) s = Footwear.maleSockFor(a.who, a.st.r.key);
			if (s.equals(on)) return false;
			a.on[0] = a.on[1] = s;
			Footwear.wears(a.who, a.st.r.key, s);
			Life.particles(f, "minecraft:cloud", 6);
			Life.at(f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..10] ~ ~ ~ 0.45 1.35");
			dress(a);
			return true;
		}
		if (s == null && on == null) return false;
		a.fresh = on == null && a.fell != null && a.fell.equals(s) ? a.grime : 0; if (on != null) a.grime = Footwear.grime(a.who, a.st.r.key);      // (the same ones, back on: as they were)
		if (on != null || !java.util.Objects.equals(a.fell, s)) leaveThem(a);                                  // (never more than the one pair)
		a.socks = on == null ? "sockon" : s == null ? "sockoff" : "sockswap"; a.next = s; a.sockAt = Life.now - (down ? ShoePose.SAT : 0); a.sits = f.position(); a.faces = yaw;
		f.setInSittingPose(false);
		f.addTag("bm.lfz");
		// When continuing seated straight after removing shoes, mirror socks onto the opposite side from her shoes so they never clip!
		a.sockMirror = down && !a.left;
		Life.gesture(f, ShoePose.name(a.socks + (down ? "+" : ""), false, a.sockMirror, a.r), ShoePose.sockEnd(a.socks) + SitPose.UP - (down ? ShoePose.SAT : 0), -1);
		return true;
	}
	private static void socking(Pair a, ServerLevel level) {
		int t = Life.now - a.sockAt, s = Math.floorDiv(t - ShoePose.SOCK0, ShoePose.SOCK), u = Math.floorMod(t - ShoePose.SOCK0, ShoePose.SOCK);
		if (s >= 0 && s < ShoePose.feet(a.socks)) {
			int i = s % 2; boolean puts = ShoePose.puts(a.socks, s);
			boolean sockMirror = a.sockMirror;
			int foot = sockMirror ? (1 - i) : i;
			String lr = legRole(a.st.r.key, foot);
			SitPose.Pose p = SitPose.read(ShoePose.name(a.socks, false, sockMirror, a.r), a.st.r.key, t, level.getGameTime() % 100000L);
			Vec3 hand = a.f.position().add(Seat.turned(new Vector3f(p.hand[sockMirror ? 1 : 0]), a.faces));
			if (puts) {
				if (u == 0) { boolean again = a.socks.equals("sockon"); if (again) { if (a.floor[i] != null) a.floor[i].discard(); if (a.box[i] != null) a.box[i].discard(); a.box[i] = null; a.floor[i] = null; } a.held = null;      // (the old pair stays where it was dropped)
					 a.held = sock(a, level, hand, a.next); }
				if (u == ShoePose.TOE_ON) { a.on[foot] = a.next; dress(a, lr, foot); drop(a); Life.at(a.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..10] ~ ~ ~ 0.35 1.6"); }
			} else {
				if (u == ShoePose.TOE_OFF && a.on[foot] != null) { a.held = sock(a, level, hand, a.on[foot]); if (a.fell == null) { a.fell = a.on[foot]; a.fellAt = Life.now; } a.on[foot] = null; dress(a, lr, foot); Life.at(a.f, "playsound minecraft:block.wool.hit neutral @a[distance=..10] ~ ~ ~ 0.4 1.6"); }
				if (u == 25 && a.held != null) {                                                             // (let go of: it lies where it falls)
					Vector3f dropOff = new Vector3f(ShoePose.aside(i));
					if (sockMirror) dropOff.x = -dropOff.x;
					Vec3 v = a.f.position().add(Seat.turned(dropOff, a.faces)); double y = top(level, v);
					if (!clear(level, v) || Math.abs(y - a.f.getY()) > 0.25) { v = a.f.position().add(Seat.turned(new Vector3f(sockMirror ? 0.3f : -0.3f, 0, 0.1f + 0.2f * i), a.faces)); y = top(level, v); if (Math.abs(y - a.f.getY()) > 0.25) y = a.f.getY(); }
					ItemStack floorIt = Footwear.item(a.fell, a.grime);
					drop(a);
					Props.Prop fp = Seat.prop(level, new Vec3(v.x, y + 0.01, v.z), a.faces + 40 + 95 * i + ThreadLocalRandom.current().nextInt(50), floorIt);
					if (fp != null) { fp.landed = true; Seat.turn(fp.e, new Quaternionf(), a.r.k() * 16, 0); a.floor[i] = fp; a.box[i] = Footwear.box(level, fp.e.position()); }
				}
			}
			if (a.held != null && a.held.e != null && a.held.bone == null) { a.held.e.snapTo(hand, a.faces, 0); Seat.turn(a.held.e, new Quaternionf().rotateX(1.25f), a.r.k() * 16, 1); }
		}
		if (t < ShoePose.sockEnd(a.socks)) return;
		sockDone(a);
		if (!Life.minds(a.st.act) && a.st.lying == 0 && !Trance.active(a.f) && !FootSpa.active(a.f) && !Footwear.swapping(a.f)) a.f.removeTag("bm.lfz");
		Life.face(a.f, a.st.r, "happy", 80); Life.gesture(a.f, "stop", 0, -1);
	}
	/** Returns the follower's right or left hand/forearm bone role (supports bipeds, serpents like Omega/Apo, Cecil's arm/larm, Glitch's fistr/fistl). */
	static String handRole(TamableAnimal f, boolean leftHand) {
		if (f == null) return null;
		String[] roles = leftHand ? new String[] { "forel", "arml", "larm", "fistl" } : new String[] { "forer", "armr", "arm", "fistr" };
		for (String r : roles) if (Seat.part(f, r) != null) return r;
		return null;
	}
	/** 4.1e/4.2f: Glue a held item (sock, shoe, broom, mug, cup, book, food) directly to the distal hand/claw tip of a follower's hand/forearm bone at 60 FPS! */
	static Props.Prop glueHand(Life.S st, ServerLevel level, boolean leftHand, ItemStack base, float scale, float rx, int dur) {
		return glueHand(st, level, leftHand, base, scale, rx, 0f, 0f, 0f, dur, false);
	}
	static Props.Prop glueHandWorld(Life.S st, ServerLevel level, boolean leftHand, ItemStack base, float worldScale, float rx, float upOff, float fwdOff, int dur) {
		return glueHand(st, level, leftHand, base, worldScale, rx, 0f, upOff, fwdOff, dur, true);
	}
	private static Props.Prop glueHand(Life.S st, ServerLevel level, boolean leftHand, ItemStack base, float scale, float rx, float rz, float upOff, float fwdOff, int dur, boolean normalizeBoneScale) {
		if (st == null || st.f == null || st.f.isRemoved() || base == null || base.isEmpty()) return null;
		if (!leftHand && (st.r.key.equals("cecil") || st.r.key.equals("celi"))) leftHand = true;
		String role = handRole(st.f, leftHand);
		if (role == null) return null;
		Display.ItemDisplay bone = Seat.part(st.f, role);
		if (bone == null) return null;
		float[][] boxes = net.blackmarket.companion.body.Geom.boxesOf(bone);
		float bx = 0f, by = -0.24f, bz = 0f;
		if (boxes != null && boxes.length > 0) {
			float minX = 1e9f, maxX = -1e9f, minY = 1e9f, maxY = -1e9f, minZ = 1e9f, maxZ = -1e9f;
			for (float[] b : boxes) {
				minX = Math.min(minX, b[0]); maxX = Math.max(maxX, b[3]);
				minY = Math.min(minY, b[1]); maxY = Math.max(maxY, b[4]);
				minZ = Math.min(minZ, b[2]); maxZ = Math.max(maxZ, b[5]);
			}
			float spanY = maxY - minY, spanZ = maxZ - minZ;
			float sx = 0f, sy = 0f, sz = 0f; int cnt = 0;
			if (spanZ > spanY * 1.8f) {
				// Horizontal forearm (e.g. Capshun / Kettle): hand is at the distal minZ tip
				float zCut = minZ + Math.max(0.08f, spanZ * 0.28f);
				for (float[] b : boxes) if (b[2] <= zCut) { sx += (b[0] + b[3]) * 0.5f; sy += (b[1] + b[4]) * 0.5f; sz += (b[2] + b[5]) * 0.5f; cnt++; }
			} else {
				// Vertical or diagonal arm (bipeds, Omega, Apo, Cecil, Keeper, etc.): hand/fingers are at the lowest distal cluster
				float yCut = minY + Math.max(0.10f, spanY * 0.22f);
				for (float[] b : boxes) if (b[1] <= yCut) { sx += (b[0] + b[3]) * 0.5f; sy += (b[1] + b[4]) * 0.5f; sz += (b[2] + b[5]) * 0.5f; cnt++; }
			}
			if (cnt > 0) {
				bx = -(sx / cnt);
				by = (sy / cnt) + 0.02f;
				bz = -(sz / cnt);
			} else {
				bx = -(minX + maxX) * 0.5f;
				by = minY + 0.02f;
				bz = -(minZ + maxZ) * 0.5f;
			}
		}
		float bs = net.blackmarket.companion.mixin.DisplayAccess.bm$transformation(bone.getEntityData()).scale().x();
		float useScale = normalizeBoneScale && bs > 0.25f && bs < 3.0f ? scale / bs : scale;
		ItemStack it = base.copy();
		var tag = new net.minecraft.nbt.CompoundTag();
		tag.putString("a", st.r.pre + role);
		tag.putBoolean("bmwear", true);
		tag.putFloat("x", bx); tag.putFloat("y", by + upOff); tag.putFloat("z", bz + fwdOff);
		tag.putFloat("s", useScale); tag.putFloat("rx", rx);
		if (rz != 0f) tag.putFloat("r", rz);
		net.minecraft.world.item.component.CustomData.set(DataComponents.CUSTOM_DATA, it, tag);
		Props.Prop p = new Props.Prop();
		p.from = bone.position(); p.landed = true; p.bone = bone; p.t0 = Life.now; p.dur = dur;
		p.e = Props.spawn(level, bone.position(), Props.WORN);
		if (p.e == null) return null;
		p.e.getSlot(0).set(it);
		Props.ALL.add(p);
		net.blackmarket.companion.body.Bodies.soon();
		return p;
	}
	private static Props.Prop handGlue(Pair a, ServerLevel level, boolean leftHand, ItemStack base, float scale, float rx) {
		return glueHand(a.st, level, leftHand, base, scale, rx, Integer.MAX_VALUE);
	}
	private static Props.Prop sock(Pair a, ServerLevel level, Vec3 at, Footwear.Sock s) {
		drop(a);
		ItemStack it = Footwear.item(s, s == a.next && !a.socks.equals("sockoff") ? a.fresh : a.grime);
		Props.Prop g = handGlue(a, level, a.sockMirror, it, a.r.k() * 16f, 72f);
		return g != null ? g : Seat.prop(level, at, a.faces, it);
	}
	private static void drop(Pair a) { if (a.held != null) a.held.discard(); a.held = null; }
	private static void sockDone(Pair a) { drop(a); a.socks = ""; a.on[0] = a.on[1] = a.next; Footwear.wears(a.who, a.st.r.key, a.next); a.next = null; dress(a); }

	// ------------------------------------------------------------------------------------------------ nails
	static void redress(TamableAnimal f) { Pair a = PAIRS.get(f); if (a != null) { a.color[0] = a.color[1] = RoomShoes.polish(a.who, a.st.r.key); dress(a); } }
	/** a coat of polish (0: off with what's on), sitting where it is; its shoes are off already */
	static boolean nails(TamableAnimal f, int color, float yaw) {
		Pair a = PAIRS.get(f);
		if (a == null || isMaleFoot(a.who, a.st.r.key) || a.now != At.OFF || a.sits() || a.on[0] != null || !(f.level() instanceof ServerLevel level)) return false;
		a.nails = Life.now; a.sits = f.position(); a.coat = color; a.faces = yaw;
		f.setInSittingPose(false);
		f.addTag("bm.lfz");
		Life.gesture(f, ShoePose.name("nails", a.r), ShoePose.DRY + 10, -1);
		ItemStack pot = new ItemStack(color == 0 ? Items.GLASS_BOTTLE : Items.POTION);
		if (color != 0) pot.set(DataComponents.POTION_CONTENTS, new net.minecraft.world.item.alchemy.PotionContents(java.util.Optional.empty(), java.util.Optional.of(color), List.of(), java.util.Optional.empty()));
		a.pot = Seat.prop(level, f.position().add(Seat.turned(new Vector3f(-0.55f, 0.1f, 0.35f), yaw)), yaw + 30, pot);
		if (a.pot != null) Seat.turn(a.pot.e, new Quaternionf(), 0.24f, 0);
		a.brush = Seat.prop(level, f.position().add(0, 0.5, 0), yaw, new ItemStack(color == 0 ? BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("white_wool")) : Items.BRUSH));
		if (a.brush != null) Seat.turn(a.brush.e, color == 0 ? new Quaternionf() : new Quaternionf().rotateX((float) Math.toRadians(70)).rotateZ((float) Math.toRadians(-45)), color == 0 ? 0.1f : 0.3f, 0);
		return true;
	}
	/** its nails cut short again, with the shears you left it: sat as it is for a coat of polish */
	static boolean trim(TamableAnimal f, float yaw) {
		Pair a = PAIRS.get(f);
		if (a == null || isMaleFoot(a.who, a.st.r.key) || a.now != At.OFF || a.sits() || a.on[0] != null || !(f.level() instanceof ServerLevel level)) return false;
		a.nails = Life.now; a.sits = f.position(); a.trim = true; a.faces = yaw;
		f.setInSittingPose(false);
		f.addTag("bm.lfz");
		Life.gesture(f, ShoePose.name("nails", a.r), ShoePose.DRY + 10, -1);
		a.brush = Seat.prop(level, f.position().add(0, 0.5, 0), yaw, new ItemStack(Items.SHEARS));
		if (a.brush != null) Seat.turn(a.brush.e, new Quaternionf().rotateX((float) Math.toRadians(70)).rotateZ((float) Math.toRadians(-45)), 0.26f, 0);
		return true;
	}
	static boolean painting(TamableAnimal f) { Pair a = PAIRS.get(f); return a != null && a.nails >= 0; }

	private static void nails(Pair a, ServerLevel level) {
		int t = Life.now - a.nails;
		SitPose.Pose p = SitPose.read(ShoePose.name("nails", a.r), a.st.r.key, t, level.getGameTime() % 100000L);
		// (the owner: "when playing the nail polish animation, the brush misses their toes": it hung at a slant wherever her hand was. It's laid from the hand to the nail now, bristles first)
		if (a.brush != null && a.brush.e != null) {
			boolean wool = a.coat == 0 && !a.trim; float size = a.trim ? 0.26f : wool ? 0.1f : 0.3f;
			Vector3f way = new Vector3f(), tip = ShoePose.brush(a.r, p, t, way);
			if (!wool) tip.sub(new Vector3f(way).mul(0.47f * size));                           // (an item's drawn about its middle)
			a.brush.e.snapTo(a.f.position().add(Seat.turned(tip, a.faces)), a.faces, 0);
			Seat.turn(a.brush.e, wool ? new Quaternionf() : new Quaternionf().rotationTo(new Vector3f(0.74f, 0.67f, 0), way), size, 1);
		}
		if (a.trim) {
			if ((t > 24 && t < 56 || t > 76 && t < 108) && t % 6 == 0) Life.at(a.f, "playsound minecraft:entity.sheep.shear neutral @a[distance=..8] ~ ~ ~ 0.16 1.9");      // (a snip for each)
			for (int n = 0; n < 2; n++) if (t == ShoePose.COAT[n]) { a.len[n] = 0; dress(a, n == 0 ? "legr" : "legl", n); }
		} else {
		if (t == 14 || t == 66) Life.at(a.f, a.coat == 0 ? "playsound minecraft:block.wool.hit neutral @a[distance=..10] ~ ~ ~ 0.4 1.5" : "playsound minecraft:item.bottle.empty neutral @a[distance=..10] ~ ~ ~ 0.35 1.7");
		if ((t > 24 && t < 56 || t > 76 && t < 108) && t % 8 == 0) Life.at(a.f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..8] ~ ~ ~ 0.16 1.7");
		for (int n = 0; n < 2; n++) if (t == ShoePose.COAT[n]) { a.color[n] = a.coat; dress(a, n == 0 ? "legr" : "legl", n); }
		}
		if (t == 118) Life.face(a.f, a.st.r, "happy", 80);
		if (t < ShoePose.DRY) return;
		a.nails = -1;
		tidy(a);
		if (!Life.minds(a.st.act) && a.st.lying == 0 && !Trance.active(a.f) && !FootSpa.active(a.f) && !Footwear.swapping(a.f)) a.f.removeTag("bm.lfz");
		Life.gesture(a.f, "stop", 0, -1);
	}
	private static void tidy(Pair a) { for (Props.Prop x : new Props.Prop[] { a.brush, a.pot }) if (x != null) x.discard(); a.brush = a.pot = null; a.trim = false; }

	// ------------------------------------------------------------------------------------------------ gold
	/** p's clicked on somebody of theirs who's barefoot, with gold (crouched, as any present's given) or shears in hand: true if that was what it was for */
	static boolean gold(ServerPlayer p, Entity target, ItemStack held) {
		if (RoomShoes.disabled()) return false;
		boolean ingot = held.is(Items.GOLD_INGOT), shears = held.is(Items.SHEARS);
		if (!ingot && !shears || ingot && !p.isShiftKeyDown() || ChaosGem.bmId(held) != null) return false;
		Pair a = null; double bd = 2.5 * 2.5;
		String me = p.getUUID().toString();
		for (Pair o : PAIRS.values()) {                                                        // (itself, or its click box)
			if (isMaleFoot(me, o.st.r.key) || o.f.level() != p.level() || !o.who.equals(me) || !o.off[0] || !o.off[1] || o.on[0] != null) continue;
			double d = o.f == target || target.getVehicle() == o.f ? 0 : target instanceof net.minecraft.world.entity.Interaction ? target.distanceToSqr(o.f) : 1e9;
			if (d < bd) { bd = d; a = o; }
		}
		if (a == null || RoomShoes.gold(me, a.st.r.key) == ingot) return false;                      // (it has some already: any other present, then. Or there's nothing to cut)
		RoomShoes.setGold(me, a.st.r.key, ingot);
		dress(a);
		if (ingot) {
			if (!p.getAbilities().instabuild) held.shrink(1);
			Life.at(a.f, "playsound minecraft:item.armor.equip_gold neutral @a[distance=..14] ~ ~ ~ 0.8 1.4");
			Life.face(a.f, a.st.r, "happy", 80);
			Words.say(p, a.f, "Thank you! I love it.", Chatter.Kind.ANSWER, "", "");
		} else {
			Life.at(a.f, "playsound minecraft:entity.sheep.shear neutral @a[distance=..14] ~ ~ ~ 0.7 1.4");
			if (!p.getAbilities().instabuild) { ItemStack back = new ItemStack(Items.GOLD_INGOT); if (!p.getInventory().add(back)) Life.give(p, back); }
		}
		return true;
	}

	// ------------------------------------------------------------------------------------------------ the shoes themselves
	/** (Footwear.applyArrived) adopts an arriving follower's barefoot/socked state seamlessly onto their at-home host without flashing shoes or popping props beside them. */
	static void adoptArrived(ServerLevel level, Rooms.Live l, java.util.Collection<? extends Entity> parts, Footwear.Sock sock, int grime) {
		TamableAnimal f = l.host;
		if (f == null || f.isRemoved() || off(f) || !goes(l.r.key)) return;
		Life.S st = Life.state(f);
		if (st == null) return;
		if (l.r.key.equals("keeper")) {
			Pair a = never(st, l.r.owner, true);
			a.on[0] = a.on[1] = sock; a.grime = grime;
			if (sock != null) Footwear.wears(l.r.owner, l.r.key, sock);
			dress(a);
			return;
		}
		if (RoomShoes.disabled() || Life.hovering(f)) return;
		Roster.F rf = Roster.get(l.r.key);
		String rRole = legRole(l.r.key, 0);
		Display.ItemDisplay legr = Seat.part(f, rRole);
		if (legr == null && rf != null) for (Entity e : parts) if (e instanceof Display.ItemDisplay d && rRole.equals(Roster.role(rf, d))) { legr = d; break; }
		if (legr == null) return;
		String m = Seat.plain(legr);
		boolean male = isMaleFoot(l.r.owner, l.r.key);
		if (male ? !Seat.has("msock_white_" + m) : !Seat.has("unshod_" + m)) return;
		if (male && (sock == null || !Footwear.isMaleSock(sock))) sock = Footwear.maleSockFor(l.r.owner, l.r.key);
		SitPose.Rig r = rig(l.r.key, m);
		BlockPos rackPos = null; int slot = -1;
		if (!barefooter(l.r.key)) for (BlockPos b : RoomShoes.shelves(level, l)) {      // (she took nothing off to put there)
			int k = free(level, b);
			if (k >= 0) { rackPos = b; slot = k; break; }
		}
		boolean onRack = rackPos != null;
		boolean left = false; Vec3 at = f.position(); float yaw = f.yBodyRot;
		if (onRack) {
			Direction wall = level.getBlockState(rackPos).getValue(ShelfBlock.FACING).getOpposite(), right = wall.getCounterClockWise(), other = wall.getClockWise();
			BlockPos front = rackPos.relative(wall.getOpposite());
			left = !open(level, front.relative(right)) && open(level, front.relative(other));
			at = by(level, rackPos, slot);
			yaw = (left ? other : right).toYRot();
		}
		Pair a = new Pair(st, r, l.r.owner, true, onRack, left);
		a.at = at; a.yaw = yaw; a.color[0] = a.color[1] = RoomShoes.polish(l.r.owner, l.r.key); grown(a);
		a.rack = rackPos; a.slot = slot; a.noProps = !onRack;
		a.off[0] = a.off[1] = true;
		a.on[0] = a.on[1] = sock; a.grime = grime;
		if (sock != null) Footwear.wears(l.r.owner, l.r.key, sock);
		a.now = At.OFF;
		a.wear = Life.now + 12000 + ThreadLocalRandom.current().nextInt(16000);
		PAIRS.put(f, a);
		if (onRack) for (int n = 0; n < 2; n++) stand(a, n, 1);
		dress(a);
	}
	private static Pair start(Life.S st, SitPose.Rig r, String who, boolean indoors, boolean shelf, boolean left, Vec3 at, float yaw) {
		Pair a = new Pair(st, r, who, indoors, shelf, left);
		a.at = at; a.yaw = yaw; a.color[0] = a.color[1] = isMaleFoot(who, st.r.key) ? 0 : RoomShoes.polish(who, st.r.key); grown(a);
		if (isMaleFoot(who, st.r.key)) {
			a.on[0] = a.on[1] = Footwear.maleSockFor(who, st.r.key);
			Footwear.wears(who, st.r.key, a.on[0]);
		} else if (indoors && Footwear.effectiveKind(who, st.r.key).isEmpty() && !Footwear.isSockless(who, st.r.key) && Seat.part(st.f, legRole(st.r.key, 0)) instanceof Display.ItemDisplay d) { a.on[0] = a.on[1] = Footwear.under(st.r.key, Seat.plain(d)); if (a.on[0] != null) Footwear.wears(who, st.r.key, a.on[0]); }      // (on the beach they're in its shoes)
		PAIRS.put(st.f, a);
		st.f.addTag("bm.lfz"); st.moveTo = null; st.moveToE = null; st.f.getNavigation().stop();
		return a;
	}

	private static ShoePose.Shoe side(ShoePose.Shoe s, boolean left) { return left ? ShoePose.mirror(s) : s; }
	private static String role(Pair a, int n) { return legRole(a.st.r.key, (n == 0 ^ a.left) ? 0 : 1); }

	/** a leg as it should be: bare (its nails done, or not), or in its shoe */
	private static void dress(Pair a, String role, int foot) {
		Display.ItemDisplay d = leg(a, role);
		if (d == null) return;
		String m = Seat.plain(d);
		int n = role.equals(role(a, 0)) ? 0 : 1;
		if (!a.off[n]) { Footwear.leg(d, a.who, a.st.r.key, foot); return; }
		if (a.never && a.indoors && a.st.lying == 0 && a.now == At.OFF && a.socks.isEmpty() && !Footwear.kind(a.who, a.st.r.key, m).isEmpty()) { Footwear.leg(d, a.who, a.st.r.key, foot); return; }      // (the Keeper's sandals, and the like)
		if (isMaleFoot(a.who, a.st.r.key)) {
			Footwear.Sock ms = a.on[foot] != null && Footwear.isMaleSock(a.on[foot]) ? a.on[foot] : Footwear.maleSockFor(a.who, a.st.r.key);
			a.on[foot] = ms;
			if (Seat.has(ms.model() + "_" + m)) { Footwear.dress(d, m, ms, 0); return; }
			return;
		}
		if (a.on[foot] != null && Seat.has(a.on[foot].model() + "_" + m)) { Footwear.dress(d, m, a.on[foot], a.socks.isEmpty() ? Footwear.grime(a.who, a.st.r.key) : a.on[foot] == a.next && !a.socks.equals("sockoff") ? a.fresh : a.grime); return; }
		int c = a.color[foot];
		// (its floats: nails length, wiggle began/ticks, sole dirt/wet/bandage, finish, jewelry, wiggle mode)
		String want = (c == 0 ? "unshod_" : "polish_") + m;
		ItemStack it = Seat.as(d, want);
		var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, net.minecraft.world.item.component.CustomModelData.EMPTY);
		int sole = FootSteps.soleState(a.f), fin = RoomShoes.finish(a.who, a.st.r.key), jwl = RoomShoes.jewel(a.who, a.st.r.key);
		boolean bell = RoomShoes.bell(a.who, a.st.r.key);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(
			floats(was.floats(), a.len[foot], a.wigAt, a.wigTicks, sole, fin, jwl, a.wigMode),
			List.of(RoomShoes.gold(a.who, a.st.r.key), bell),
			was.strings(),
			c == 0 ? List.of() : RoomShoes.toeColors(a.who, a.st.r.key, c)));
		var acc = (net.blackmarket.companion.mixin.ItemDisplayAccess) d;
		if (!ItemStack.isSameItemSameComponents(acc.bm$item(), it)) acc.bm$set(it);
	}
	/** (Footwear.asleep) bare, with its nails as they are */
	static void nude(Display.ItemDisplay d, String who, String key, String m) {
		int c = RoomShoes.polish(who, key); ItemStack it = Seat.as(d, (c == 0 || !Seat.has("polish_" + m) ? "unshod_" : "polish_") + m); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, net.minecraft.world.item.component.CustomModelData.EMPTY);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(
			floats(was.floats(), RoomShoes.length(who, key), 0, 0, 0, RoomShoes.finish(who, key), RoomShoes.jewel(who, key), 0),
			List.of(RoomShoes.gold(who, key), RoomShoes.bell(who, key), false),
			was.strings(),
			c == 0 ? List.of() : RoomShoes.toeColors(who, key, c)));
		Seat.put(d, it);
	}
	/** (Outfits: the zombie's one bare foot, 5.4) her own: polish, finish, gold and anklet, and painted by its fourth flag */
	static void lone(Display.ItemDisplay d, String who, String key) {
		if (who == null || key == null || RoomShoes.disabled()) return;
		var acc = (net.blackmarket.companion.mixin.ItemDisplayAccess) d; int c = RoomShoes.polish(who, key); ItemStack it = acc.bm$item().copy(); var was = it.getOrDefault(DataComponents.CUSTOM_MODEL_DATA, net.minecraft.world.item.component.CustomModelData.EMPTY);
		it.set(DataComponents.CUSTOM_MODEL_DATA, new net.minecraft.world.item.component.CustomModelData(floats(was.floats(), RoomShoes.length(who, key), 0, 0, 0, RoomShoes.finish(who, key), RoomShoes.jewel(who, key), 0),
			List.of(RoomShoes.gold(who, key), RoomShoes.bell(who, key), false, c != 0), was.strings(), c == 0 ? List.of() : RoomShoes.toeColors(who, key, c)));
		if (!ItemStack.isSameItemSameComponents(acc.bm$item(), it)) acc.bm$set(it);
	}
	static List<Float> floats(List<Float> was, int len, long at, int ticks) { return floats(was, len, at, ticks, 0, 0, 0, 0); }
	static List<Float> floats(List<Float> was, int len, long at, int ticks, int sole, int finish, int jewel, int mode) {
		Float[] f = new Float[ShoePose.MODE + 1];
		for (int i = 0; i < f.length; i++) f[i] = i < ShoePose.LENGTH && i < was.size() ? was.get(i) : 0f;
		f[ShoePose.LENGTH] = (float) len; f[ShoePose.BEGAN] = ticks > 0 ? (float) at : 0f; f[ShoePose.TICKS] = (float) ticks;
		f[ShoePose.SOLE] = (float) sole; f[ShoePose.FINISH] = (float) finish; f[ShoePose.JEWEL] = (float) jewel; f[ShoePose.MODE] = (float) mode;
		return List.of(f);
	}
	private static void grown(Pair a) { a.len[0] = a.len[1] = RoomShoes.length(a.who, a.st.r.key); }
	private static void dress(Pair a) { dress(a, legRole(a.st.r.key, 0), 0); dress(a, legRole(a.st.r.key, 1), 1); }
	private static void bare(Pair a, int n) { a.off[n] = true; String lr = role(a, n); dress(a, lr, lr.equals(legRole(a.st.r.key, 0)) ? 0 : 1); }
	private static void shod(Pair a, int n) { a.off[n] = false; String lr = role(a, n); dress(a, lr, lr.equals(legRole(a.st.r.key, 0)) ? 0 : 1); if (a.shoe[n] != null) a.shoe[n].discard(); a.shoe[n] = null; }

	/** (low: 0 while it's in the hand, 1 once it's on the ground; 4.1e: bone-glued to the hand while in hand so shoes never lag behind hands!) */
	private static void put(Pair a, int n, ShoePose.Shoe s, int over, float low) {
		if (s == null || !(a.f.level() instanceof ServerLevel level)) return;
		s = side(s, a.left);
		boolean inHand = low <= 0.02f;
		Props.Prop p = a.shoe[n];
		if (inHand) {
			if (p != null && !p.done && p.e != null && !p.e.isRemoved() && p.bone != null) return; // already bone-glued smoothly on client!
			Display.ItemDisplay leg = Seat.part(a.f, role(a, n));
			if (leg != null) {
				String m = a.shoeModel[n].isEmpty() ? Footwear.off(a.who, a.st.r.key, Seat.plain(leg), a.indoors) : a.shoeModel[n];
				if (m.isEmpty() || !Seat.has(m)) return;
				a.shoeModel[n] = m;
				Props.Prop glued = handGlue(a, level, a.left, Rack.trod(Seat.as(leg, m), m, a.who + "|" + a.st.r.key), a.r.k() * 16f * s.size(), s.tip());
				if (glued != null) {
					if (p != null) p.discard();
					a.shoe[n] = glued;
					return;
				}
			}
		} else if (p != null && p.bone != null) {
			p.discard();
			p = a.shoe[n] = null;
		}
		Vec3 at = a.at.add(Seat.turned(s.at(), a.yaw)).add(0, a.low[n] * Math.max(0, Math.min(1, low)), 0); float yaw = a.yaw - s.turn();
		boolean fresh = p == null || p.done || p.e == null || p.e.isRemoved();
		if (fresh) {
			Display.ItemDisplay leg = Seat.part(a.f, role(a, n));
			if (leg == null) return;
			String m = a.shoeModel[n].isEmpty() ? Footwear.off(a.who, a.st.r.key, Seat.plain(leg), a.indoors) : a.shoeModel[n];
			if (m.isEmpty() || !Seat.has(m)) return;
			a.shoeModel[n] = m;
			p = a.shoe[n] = Seat.prop(level, at, yaw, Rack.trod(Seat.as(leg, m), m, a.who + "|" + a.st.r.key));
			if (p == null) return;
			over = 0;
		} else p.e.snapTo(at, yaw, 0);
		Seat.turn(p.e, new Quaternionf().rotateX((float) Math.toRadians(s.tip())), a.r.k() * 16 * s.size(), over);
	}
	private static void stand(Pair a, int n, int over) { put(a, n, ShoePose.rest(a.r, a.shelf, n, true), over, 1); }

	private static void clearProps(Pair a) { for (Props.Prop s : a.shoe) if (s != null) s.discard(); for (Props.Prop s : a.feet) if (s != null) s.discard(); swept(a); if (a.held != null) a.held.discard(); a.held = null; a.socks = ""; tidy(a); }

	/** on again, this moment */
	private static void on(Pair a, boolean heard) {
		PAIRS.remove(a.f);
		boolean posed = a.now != At.OFF && a.now != At.FETCHING || a.sits();
		for (int n = 0; n < 2; n++) shod(a, n);
		if (!a.f.isRemoved() && a.indoors) leaveThem(a);
		clearProps(a);
		if (a.f.isRemoved()) return;
		if (a.st.lying == 0 && !a.st.act.equals("dance") && !Trance.active(a.f) && !FootSpa.active(a.f)) a.f.removeTag("bm.lfz");
		if (posed) Life.gesture(a.f, "stop", 0, -1);
		if (a.st.act.equals("shoes")) Life.end(a.st);
		if (heard && !a.never) Life.at(a.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.7 1.3");
		NEXT.put(a.f, Life.now + 1200);
	}

	private static void putOn(Pair a) {
		a.now = At.PUTTING; a.since = Life.now;
		a.f.addTag("bm.lfz"); a.st.moveTo = null; a.st.moveToE = null; a.f.getNavigation().stop();
		Life.gesture(a.f, ShoePose.name(true, a.shelf, a.left, a.r), ShoePose.backTicks(a.r) + 8, -1);
	}

	// ------------------------------------------------------------------------------------------------ every tick (Life)
	static void tick() {
		if (Life.now % 20 == 11) right();
		if (Life.now % 40 == 13) Footwear.racks();
		SockRun.run(); Footwear.hands();
		if (!RoomShoes.disabled()) { FootSteps.tick(); FootSpa.tick(); }
		if (Life.now % 20 == 5) LITTER.removeIf(x -> { if (!x.f.isRemoved() && x.f.isAlive() && Life.now - x.since < 48000) return false; x.gone(); return true; });
		for (Pair a : List.copyOf(PAIRS.values())) {
			if (PAIRS.get(a.f) != a) continue;
			if (a.f.isRemoved() || !a.f.isAlive() || !(a.f.level() instanceof ServerLevel level)) { PAIRS.remove(a.f); clearProps(a); continue; }
			try { tick(a, level); } catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: {}'s shoes", a.st.r.key, x); on(a, false); }
		}
	}

	private static void tick(Pair a, ServerLevel level) {
		toes(a);
		int t = Life.now - a.since;
		ShoePose.Times w = ShoePose.TIMES;
		boolean held = a.f.getTarget() != null || Life.busy(a.st);
		switch (a.now) {
			case TAKING -> {
				// (6.4: "their removal animations often get interrupted, causing the shoes to move and change on their own": only a fight, or being carried off, stops it halfway)
				if (a.f.getTarget() != null || a.f.isPassenger() || a.f.position().distanceToSqr(a.at) > 2.2) { on(a, true); return; } a.st.rising = Math.max(a.st.rising, a.since + w.end + 2);
				for (int n = 0; n < 2; n++) {
					if (t == w.pop[n] - 9 || t == w.pop[n] - 4) Life.at(a.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.35 " + (t == w.pop[n] - 9 ? "1.5" : "1.7"));      // (tug. Tug...)
					if (t == w.pop[n]) { bare(a, n); Life.at(a.f, "playsound minecraft:entity.chicken.egg neutral @a[distance=..14] ~ ~ ~ 0.6 " + (n == 0 ? "1.35" : "1.55")); Life.at(a.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..12] ~ ~ ~ 0.5 1.2"); }
					if (t >= w.pop[n] && t <= w.set[n]) put(a, n, ShoePose.shoe(a.r, a.shelf, n, t), 2, (t - w.set[n] + 6) / 6f);
					if (t == w.set[n]) thud(a);
				}
				if (t == w.pat) { stand(a, 0, 3); stand(a, 1, 3); Life.at(a.f, "playsound minecraft:block.wool.hit neutral @a[distance=..10] ~ ~ ~ 0.4 1.5"); }
				if (t < w.end) return;
				a.now = a.indoors ? At.OFF : At.SUN;
				if (a.indoors) Footwear.clearHomeShoe(a.who, a.st.r.key);
				Life.face(a.f, a.st.r, "happy", 200);
				if (a.indoors && Footwear.straight(level, a.f, a.yaw)) return;
				if (a.indoors) { if (a.st.lying == 0 && !Trance.active(a.f) && !FootSpa.active(a.f)) a.f.removeTag("bm.lfz"); Life.gesture(a.f, "stop", 0, -1); }
			}
			case SUN -> {
				boolean ownerLeft = !a.indoors && a.st.owner != null && (a.st.owner.position().distanceTo(a.at) > 11.5 || a.f.position().distanceTo(a.at) > 3.5);
				if (held || ownerLeft || !a.st.act.equals("shore")) {
					a.now = At.OFF; loose(a);
					if (a.st.act.equals("shore")) { Life.gesture(a.f, "stop", 0, -1); if (ownerLeft) Life.end(a.st); }
					return;
				}
				if (t % 100 == 40 && a.st.owner != null && t < a.until - 60 && Life.chance(0.4)) Words.say(a.st.owner, a.f, word(a.st.r.key, "sh.sun"), Chatter.Kind.REACT, "happy", "");
				if (t % 240 == 10) Life.face(a.f, a.st.r, Life.chance(0.6) ? "blink" : "happy", 110);                       // (eyes shut, face up)
				if (t >= a.until) { a.now = At.OFF; a.wade = 5 + ThreadLocalRandom.current().nextInt(5); loose(a); Life.gesture(a.f, "stop", 0, -1); }
			}
			case OFF -> {
				if (a.nails >= 0) { if (held) { a.nails = -1; tidy(a); loose(a); a.color[0] = a.color[1] = RoomShoes.polish(a.who, a.st.r.key); grown(a); dress(a); Life.gesture(a.f, "stop", 0, -1); } else nails(a, level); return; }
				if (!a.socks.isEmpty()) { if (held) { sockDone(a); loose(a); Life.gesture(a.f, "stop", 0, -1); } else socking(a, level); return; }
				if (a.fell != null && Life.now - a.fellAt > 24000) swept(a);                                // (never left lying for good)
				if (a.taken >= 0) { carried(a, level, t); return; }
			}
			case FETCHING -> {
				if (held || !a.indoors && !a.st.act.equals("shoes") || t > 200) { on(a, true); return; }
				if (there(a.f, a.at)) putOn(a); else if (a.st.moveTo == null) Life.go(a.st, a.at, 0, 0.8);
			}
			case PUTTING -> {
				if (held || !a.st.act.equals(a.indoors ? "room" : "shoes")) { on(a, true); return; }
				float back = w.end - t * ShoePose.BACK;
				for (int n = 0; n < 2; n++) {
					if (!a.off[n]) continue;
					ShoePose.Shoe s = ShoePose.shoe(a.r, a.shelf, n, back);
					if (s != null) { if (back < w.pat) put(a, n, s, 2, (back - w.set[n] + 6) / 6f); }
					else { shod(a, n); Life.at(a.f, "playsound minecraft:item.armor.equip_leather neutral @a[distance=..14] ~ ~ ~ 0.7 " + (n == 0 ? "1.25" : "1.1")); }
				}
				if (t >= ShoePose.backTicks(a.r)) { on(a, false); NEXT.put(a.f, Life.now + 3600); return; }
			}
		}
		if (Life.now % 20 != 0) return;
		if (a.nails < 0) grown(a);
		// ---- once a second: is it all as it was? (dressed in something else, the shelf gone or filled, you gone off without them)
		Display.ItemDisplay l = leg(a, legRole(a.st.r.key, 0));
		if (l != null) {
			String m = Seat.plain(l);
			boolean male = isMaleFoot(a.who, a.st.r.key);
			if ((male ? !Seat.has("msock_white_" + m) : !Seat.has("unshod_" + m)) || Life.hovering(a.f) || rig(a.st.r.key, m) != a.r) { on(a, false); return; }
			if (!m.equals(a.legs)) {
				if (!a.legs.isEmpty()) for (int n = 0; n < 2; n++) if (a.shoe[n] != null && a.shoe[n].e != null && Seat.part(a.f, role(a, n)) instanceof Display.ItemDisplay d) { String sm = a.shoeModel[n].isEmpty() ? Footwear.off(a.who, a.st.r.key, Seat.plain(d), a.indoors) : a.shoeModel[n]; a.shoeModel[n] = sm; a.shoe[n].e.getSlot(0).set(Rack.trod(Seat.as(d, sm), sm, a.who + "|" + a.st.r.key)); }
				a.legs = m;
			}
			dress(a);
		}
		if (!a.never && !a.noProps && a.now == At.OFF && a.taken < 0) for (int n = 0; n < 2; n++) if (a.off[n] && (a.shoe[n] == null || a.shoe[n].e == null || a.shoe[n].e.isRemoved())) stand(a, n, 0);
		if (a.never && a.indoors) return;                                                           // (Rooms sees to it)
		if (a.shelf) {
			if (!(level.getBlockEntity(a.rack) instanceof ShelfBlockEntity s)
				|| (a.slot > 2 ? !level.getBlockState(a.rack.above()).isAir() : !s.getItem(a.slot).isEmpty())) {
				on(a, true);
			}
			return;
		}
		if (a.indoors) { if (a.f.level() == level && a.at.distanceToSqr(a.f.position()) > 48 * 48) on(a, true); return; }
		ServerPlayer o = a.st.owner;
		if (o == null || o.isRemoved() || o.level() != level || o.position().distanceTo(a.at) > 16 || a.f.position().distanceTo(a.at) > 16) on(a, true);
	}
	private static void loose(Pair a) { if (a.st.lying == 0 && !a.st.act.equals("dance") && !Trance.active(a.f) && !FootSpa.active(a.f)) a.f.removeTag("bm.lfz"); }

	/** in his mouth, as he goes; or in its owner's hand, on the way back */
	private static void carried(Pair a, ServerLevel level, int t) {
		Props.Prop p = a.shoe[a.taken];
		if (a.by == null || a.by.isRemoved() || !a.by.isAlive() || a.by.level() != level) { setDown(a, false); return; }
		float yaw = a.by instanceof net.minecraft.world.entity.LivingEntity e ? e.yBodyRot : a.by.getYRot();
		if (p != null && p.e != null) {
			p.e.snapTo(a.by.position().add(Seat.turned(a.home ? new Vector3f(-0.26f, 0.62f, 0.26f) : new Vector3f(0.08f, 0.70f, 0.88f), yaw)), a.home ? yaw : yaw + 90, 0);
			Seat.turn(p.e, new Quaternionf().rotateX(a.home ? 0.3f : 0).rotateZ(a.home ? 0 : 0.5f), a.r.k() * 16, 2);
		}
		if (a.home && (a.st.arrived || a.f.position().distanceTo(a.at) < 1 || t > 160 || !a.st.act.equals("shoes"))) setDown(a, true);
	}

	private static void thud(Pair a) {
		if (a.shelf) { Life.at(a.f, "playsound minecraft:block.shelf.place_item neutral @a[distance=..12] ~ ~ ~ 0.6 1.15"); return; }
		if (!(a.f.level() instanceof ServerLevel level)) return;
		BlockState on = level.getBlockState(BlockPos.containing(a.at.x, a.at.y - 0.2, a.at.z));
		String id = on.getSounds(level).hitSound().map(h -> h.value().location().toString()).orElse("minecraft:block.sand.hit");
		Life.at(a.f, "playsound " + id + " neutral @a[distance=..12] ~ ~ ~ 0.5 1.1");
		Life.at(a.f, "particle minecraft:block{block_state:\"" + BuiltInRegistries.BLOCK.getKey(on.getBlock()) + "\"} ~ ~0.05 ~ 0.35 0.02 0.35 0.02 5");
	}

	/** (body/Glue, before a tick's movement is sent) where it sat down is where it sits */
	public static void hold() {
		for (Pair a : PAIRS.values()) {
			if (!posed(a.f) || a.f.isRemoved() || a.f.isPassenger()) continue;
			TamableAnimal f = a.f;
			Vec3 at = a.sits() ? a.sits : a.at;
			if (at != null) {
				double x = at.x - f.getX(), z = at.z - f.getZ(), d = x * x + z * z;
				if (d > 1e-6 && d < 4) { double k = Math.min(1, 0.09 / Math.sqrt(d)); f.setPos(f.getX() + x * k, f.getY(), f.getZ() + z * k); }
			}
			f.setDeltaMovement(0, Math.min(0, f.getDeltaMovement().y), 0);
			float yaw = a.sits() ? a.faces : a.yaw;
			f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
		}
	}

	/** left with bare feet by a server that went down in the middle: put right */
	private static void right() {
		for (Life.S st : Life.STATES.values()) {
			if (st.f.isRemoved() || SitPose.of(st.r.key, false) == null) continue;
			if (!off(st.f) && !Footwear.hasActiveState(st.f, Footwear.who(st), st.r.key) && Footwear.kind(Footwear.who(st), st.r.key).isEmpty()) for (int i = 0; i < 2; i++) { Display.ItemDisplay d = Seat.part(st.f, legRole(st.r.key, i)); if (d != null && Seat.changed(d)) Seat.wear(d, Seat.plain(d)); }
		}
	}
}
