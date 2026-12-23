package net.blackmarket.companion.body;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.math.Transformation;
import net.blackmarket.companion.BMCompanion;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.execution.ExecutionContext;
import net.minecraft.commands.execution.Frame;
import net.minecraft.commands.execution.UnboundEntryAction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 3.7c: EVERY MODEL, RUN BY THE MOD. A character is a hidden mob and a dozen displays; posing them, setting each in its place and changing its model was the game's own commands, 186,000 of them, every one a
 * search through the world's entities and (for a pose) the display written out as data, changed, and read back in. Each of those lines is read here once into what it does (Store, as its function is first run)
 * and done directly: the parts found by their tags in a list kept as they come and go, their transformation set, and that's all. The lines it doesn't know (a dozen odd ones in a hundred) stay the game's.
 * -Dbmcompanion.rigtest=true (RigTest) does each line both ways on a display of its own and compares.
 */
public final class Rig {
	private Rig() {}

	// ------------------------------------------------------------ the displays by tag (from Present, which hears of every entity that comes, goes or changes a tag)
	private static final Map<String, Set<Display>> BY = new HashMap<>();
	static void added(Display d) { for (String t : d.entityTags()) tagged(d, t); }
	static void removed(Display d) { for (String t : d.entityTags()) untagged(d, t); }
	static void tagged(Display d, String t) { BY.computeIfAbsent(t, k -> Collections.newSetFromMap(new IdentityHashMap<>())).add(d); }
	static void untagged(Display d, String t) { Set<Display> s = BY.get(t); if (s != null) { s.remove(d); if (s.isEmpty()) BY.remove(t); } }
	static void clear() { BY.clear(); }

	// ------------------------------------------------------------ @e[type=..._display,tag=..,tag=!..,distance=..N,sort=nearest,limit=N]
	record Sel(Class<? extends Display> type, String[] tags, String[] not, double near, boolean sort, int limit) {
		List<Display> find(CommandSourceStack src) {
			Set<Display> from = null;
			for (String t : tags) { Set<Display> s = BY.get(t); if (s == null) return List.of(); if (from == null || s.size() < from.size()) from = s; }
			if (from == null) return List.of();
			List<Display> out = new ArrayList<>(4);
			next:
			for (Display d : from) {
				if (!type.isInstance(d) || d.isRemoved() || !(d.level() instanceof ServerLevel l) || l.getEntity(d.getId()) != d) continue;
				Set<String> ts = d.entityTags();
				for (String t : tags) if (!ts.contains(t)) continue next;
				for (String t : not) if (ts.contains(t)) continue next;
				if (near >= 0 && (l != src.getLevel() || d.distanceToSqr(src.getPosition()) > near * near)) continue;
				out.add(d);
			}
			if (sort && out.size() > 1) { Vec3 p = src.getPosition(); out.sort(java.util.Comparator.comparingDouble(d -> d.distanceToSqr(p))); }
			return out.size() > limit ? out.subList(0, limit) : out;
		}
	}

	static Sel sel(String s) {
		Class<? extends Display> type = null; List<String> yes = new ArrayList<>(), no = new ArrayList<>(); double near = -1; boolean sort = false; int limit = Integer.MAX_VALUE;
		for (String a : s.split(",")) {
			int q = a.indexOf('=');
			if (q < 0) return null;
			String k = a.substring(0, q), v = a.substring(q + 1);
			switch (k) {
				case "type" -> type = switch (v.startsWith("minecraft:") ? v.substring(10) : v) { case "item_display" -> Display.ItemDisplay.class; case "block_display" -> Display.BlockDisplay.class; case "text_display" -> Display.TextDisplay.class; default -> null; };
				case "tag" -> { if (v.startsWith("!")) no.add(v.substring(1)); else yes.add(v); }
				case "distance" -> { if (!v.startsWith("..")) return null; near = Double.parseDouble(v.substring(2)); }
				case "sort" -> { if (!v.equals("nearest")) return null; sort = true; }
				case "limit" -> limit = Integer.parseInt(v);
				default -> { return null; }
			}
		}
		return type == null || yes.isEmpty() ? null : new Sel(type, yes.toArray(String[]::new), no.toArray(String[]::new), near, sort, limit);
	}

	// ------------------------------------------------------------ what a line does
	interface Act { void run(CommandSourceStack src); }

	private static final String GATE = "(?:unless score #bm\\.\\w+ bm\\.mtag matches 0 )?", E = "@e\\[([^\\]]*)\\]";
	private static final Pattern AS = Pattern.compile("execute " + GATE + "as " + E + " run (.*)"),
		MERGE = Pattern.compile("data merge entity @s(?:\\[type=(?:minecraft:)?(\\w+)\\])? (\\{.*\\})"),
		MODEL = Pattern.compile("data modify entity @s item\\.components\\.\"minecraft:item_model\" set value \"([\\w:./\\-]+)\""),
		OWN = Pattern.compile("if score @s (bm\\.\\w+) = (#\\w+) (bm\\.\\w+) run tag @s (add|remove) (bm\\.\\w+)"),
		TAG = Pattern.compile("(?:execute " + GATE + "run )?tag " + E + " (add|remove) (bm\\.\\w+)"),
		PLACE = Pattern.compile("execute ((?:(?:positioned|rotated) (?:as @s|\\S+ \\S+(?: \\S+)?) )+)run tp " + E + " ~ ~ ~ (\\S+ \\S+)"),
		STEP = Pattern.compile("(positioned|rotated) (as @s|[~^\\-\\d]\\S* [~^\\-\\d]\\S*(?: [~^\\-\\d]\\S*)?) ");

	static Act compile(String l) {
		try {
			Matcher m;
			if (l.startsWith("execute ") && l.contains("run tp @e[") && (m = PLACE.matcher(l)).matches()) return place(m.group(1), sel(m.group(2)), m.group(3));
			if (l.contains("tag @e[") && (m = TAG.matcher(l)).matches()) {
				Sel s = sel(m.group(1)); String t = m.group(3); boolean add = m.group(2).equals("add");
				return s == null ? null : src -> { for (Display d : s.find(src)) { if (add) d.addTag(t); else d.removeTag(t); } };
			}
			if (!l.startsWith("execute ") || !(m = AS.matcher(l)).matches()) return null;
			Sel s = sel(m.group(1)); String rest = m.group(2);
			if (s == null) return null;
			if ((m = MERGE.matcher(rest)).matches()) return m.group(1) != null && !m.group(1).equals("item_display") || m.group(1) != null && s.type != Display.ItemDisplay.class ? null : pose(s, TagParser.parseCompoundFully(m.group(2)));
			if ((m = MODEL.matcher(rest)).matches()) {
				if (s.type != Display.ItemDisplay.class) return null;
				Identifier model = Identifier.parse(m.group(1));
				return src -> { for (Display d : s.find(src)) {
					var a = (ItemDisplayAccess) d; ItemStack it = a.bm$item();
					if (it.isEmpty() || model.equals(it.get(DataComponents.ITEM_MODEL))) continue;
					it = it.copy(); it.set(DataComponents.ITEM_MODEL, model); a.bm$set(it);          // (3.7e: and nothing else: the game sent the start again with it, and the part's last movement was played over)
				} };
			}
			if ((m = OWN.matcher(rest)).matches()) {
				String mine = m.group(1), who = m.group(2), theirs = m.group(3), t = m.group(5); boolean add = m.group(4).equals("add");
				return src -> {
					List<Display> ds = s.find(src);
					if (ds.isEmpty()) return;
					var sb = src.getServer().getScoreboard(); var o = sb.getObjective(mine); var p = sb.getObjective(theirs);
					if (o == null || p == null) return;
					var v = sb.getPlayerScoreInfo(net.minecraft.world.scores.ScoreHolder.forNameOnly(who), p);
					if (v == null) return;
					for (Display d : ds) { var x = sb.getPlayerScoreInfo(d, o); if (x != null && x.value() == v.value()) { if (add) d.addTag(t); else d.removeTag(t); } }
				};
			}
		} catch (CommandSyntaxException | RuntimeException e) { return null; }           // (not one of ours: the game reads it)
		return null;
	}

	/** where it stands (each `positioned` and `rotated`, worked out by the game's own coordinates), and the parts set there */
	private static Act place(String steps, Sel s, String turn) throws CommandSyntaxException {
		if (s == null) return null;
		List<Function<CommandSourceStack, CommandSourceStack>> go = new ArrayList<>();
		Matcher m = STEP.matcher(steps); int at = 0;
		while (m.lookingAt()) {
			boolean pos = m.group(1).equals("positioned"); String v = m.group(2);
			if (v.equals("as @s")) go.add(pos ? c -> c.getEntity() == null ? null : c.withPosition(c.getEntity().position()) : c -> c.getEntity() == null ? null : c.withRotation(c.getEntity().getRotationVector()));
			else {
				StringReader r = new StringReader(v);
				Coordinates k = pos ? Vec3Argument.vec3().parse(r) : RotationArgument.rotation().parse(r);
				if (r.canRead()) return null;
				go.add(pos ? c -> c.withPosition(k.getPosition(c)) : c -> c.withRotation(k.getRotation(c)));
			}
			at = m.end(); m.region(at, steps.length());
		}
		if (at != steps.length()) return null;
		StringReader r = new StringReader(turn);
		Coordinates rot = RotationArgument.rotation().parse(r);
		if (r.canRead()) return null;
		return src -> {
			List<Display> ds = s.near < 0 ? s.find(src) : null;
			if (ds != null && ds.isEmpty()) return;                                    // (nobody to place: nothing to work out)
			CommandSourceStack c = src;
			for (var f : go) { c = f.apply(c); if (c == null) return; }
			if (ds == null) ds = s.find(c);
			Vec3 p = c.getPosition(); Vec2 a = rot.getRotation(c);
			if (!net.minecraft.world.level.Level.isInSpawnableBounds(net.minecraft.core.BlockPos.containing(p))) return;
			for (Display d : ds) set(d, c.getLevel(), p, a.y, a.x);
		};
	}

	static void set(Display d, ServerLevel l, Vec3 p, float yaw, float pitch) {
		// (the short way round from how it stands, as the game's tp turns one)
		d.teleportTo(l, p.x, p.y, p.z, Set.of(), d.getYRot() + Mth.wrapDegrees(yaw - d.getYRot()), Math.clamp(d.getXRot() + Mth.wrapDegrees(pitch - d.getXRot()), -90f, 90f), true);
	}

	/** the same move, size and turns, each for itself (a hair's breadth allowed: a display written out and read back is a rounding off) */
	public static boolean same(Transformation a, Transformation b) {
		return near(a.translation().x(), b.translation().x()) && near(a.translation().y(), b.translation().y()) && near(a.translation().z(), b.translation().z())
			&& near(a.scale().x(), b.scale().x()) && near(a.scale().y(), b.scale().y()) && near(a.scale().z(), b.scale().z()) && turn(a.leftRotation(), b.leftRotation()) && turn(a.rightRotation(), b.rightRotation());
	}
	private static boolean near(float x, float y) { return Math.abs(x - y) < 1e-5f; }
	private static boolean turn(org.joml.Quaternionfc p, org.joml.Quaternionfc q) { return near(p.x(), q.x()) && near(p.y(), q.y()) && near(p.z(), q.z()) && near(p.w(), q.w()); }


	private static float[] floats(Tag t, int n) {
		if (!(t instanceof ListTag l) || l.size() != n) return null;
		float[] f = new float[n];
		for (int i = 0; i < n; i++) { if (!(l.get(i) instanceof NumericTag x)) return null; f[i] = x.floatValue(); }
		return f;
	}

	private static final Set<String> KNOWN = Set.of("transformation", "interpolation_duration", "start_interpolation", "teleport_duration", "item"), PARTS = Set.of("translation", "scale", "left_rotation", "right_rotation");

	private static Act pose(Sel s, CompoundTag t) {
		for (String k : t.keySet()) if (!KNOWN.contains(k)) return null;
		Vector3f move = null, size = null; Quaternionf left = null, right = null; boolean shape = false;
		if (t.contains("transformation")) {
			if (!(t.get("transformation") instanceof CompoundTag x)) return null;
			shape = true;
			for (String k : x.keySet()) {
				if (!PARTS.contains(k)) return null;
				float[] f = floats(x.get(k), k.endsWith("rotation") ? 4 : 3);
				if (f == null) return null;
				switch (k) {
					case "translation" -> move = new Vector3f(f[0], f[1], f[2]);
					case "scale" -> size = new Vector3f(f[0], f[1], f[2]);
					case "left_rotation" -> left = new Quaternionf(f[0], f[1], f[2], f[3]).normalize();
					default -> right = new Quaternionf(f[0], f[1], f[2], f[3]).normalize();
				}
			}
		}
		int over = t.getIntOr("interpolation_duration", Integer.MIN_VALUE), from = t.getIntOr("start_interpolation", Integer.MIN_VALUE), tp = t.getIntOr("teleport_duration", Integer.MIN_VALUE);
		CompoundTag item = t.get("item") instanceof CompoundTag i ? i : null;
		if (t.contains("item") && (item == null || s.type != Display.ItemDisplay.class)) return null;
		final Vector3f mv = move, sz = size; final Quaternionf lf = left, rt = right; final boolean sh = shape;
		return src -> { for (Display d : s.find(src)) {
			var a = (DisplayAccess) d;
			boolean any = false;
			if (sh) {
				Transformation was = DisplayAccess.bm$transformation(d.getEntityData());
				Transformation now = new Transformation(mv != null ? mv : was.translation(), lf != null ? lf : was.leftRotation(), sz != null ? sz : was.scale(), rt != null ? rt : was.rightRotation());
				// (3.7e: by what it's made of, not `equals`, which compares the finished shape: at size nothing every turn is the same shape, so a hidden part never got the turn it was given, came back
				//  at an old angle, and - the start sent, the turn not - played its last movement again and again: the Gem of Creativity's ring as it sat)
				if (!same(now, was)) { a.bm$setTransformation(now); any = true; }
			}
			if (item != null) {
				var i = (ItemDisplayAccess) d; var ops = d.registryAccess().createSerializationContext(NbtOps.INSTANCE);
				CompoundTag had = i.bm$item().isEmpty() ? new CompoundTag() : (CompoundTag) ItemStack.CODEC.encodeStart(ops, i.bm$item()).result().orElse(new CompoundTag());
				CompoundTag will = had.copy().merge(item);
				if (!will.equals(had)) { i.bm$set(ItemStack.CODEC.parse(ops, will).result().orElse(ItemStack.EMPTY)); any = true; }
			}
			if (tp != Integer.MIN_VALUE && d.getPosRotInterpolationDuration() != tp) { d.setPosRotInterpolationDuration(Math.clamp(tp, 0, 59)); any = true; }
			// (the start is what sets a client's easing going: sent with a change, and with nothing changed not sent, nor the time it takes - or the client plays the last movement over)
			if (!any) continue;
			if (over != Integer.MIN_VALUE && over != a.bm$interpolation()) a.bm$setInterpolation(over);
			a.bm$setInterpolationDelay(from != Integer.MIN_VALUE ? from : 0);
		} };
	}

	// ------------------------------------------------------------ as an entry of a function
	private static int told;
	public static int ran;
	record Entry(Act act, String line) implements UnboundEntryAction<CommandSourceStack> {
		@Override public void execute(CommandSourceStack src, ExecutionContext<CommandSourceStack> ctx, Frame frame) {
			ctx.incrementCost();
			ran++;
			if (RigTest.LIVE) { RigTest.live(act, line, src); return; }
			try { act.run(src); }
			catch (RuntimeException e) { if (told++ < 20) BMCompanion.LOG.warn("Black Market: a model's line went wrong: {}", line.length() > 200 ? line.substring(0, 200) : line, e); }
		}
	}
	static UnboundEntryAction<CommandSourceStack> entry(String l) { Act a = compile(l); return a == null ? null : new Entry(a, l); }
}
