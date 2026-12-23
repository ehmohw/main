package net.blackmarket.companion.body;

import net.blackmarket.companion.BMCompanion;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 3.7c: is Rig right? (-Dbmcompanion.rigtest=<one line in how many>) Each of the models' lines, done by the game and then by Rig on the same display from the same start, and what came of it compared. */
final class RigTest {
	private RigTest() {}
	private static final Pattern SEL = Pattern.compile("@e\\[([^\\]]*)\\]");

	static void init() {
		int each = Integer.getInteger("bmcompanion.rigtest", 0);
		if (each > 0) ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() == 20) s.overworld().setChunkForced(0, 0, true);
			if (s.getTickCount() == 100) try { run(s, each); } catch (RuntimeException e) { BMCompanion.LOG.error("RIGTEST failed", e); }
		});
	}

	private static String state(Display d) {
		var t = DisplayAccess.bm$transformation(d.getEntityData()); var a = (DisplayAccess) d;
		var l = t.leftRotation(); var r = t.rightRotation();
		float w = ((d.getYRot() % 360) + 360) % 360; if (w > 359.95f) w = 0;
		return String.format("%.3f %.3f %.3f|%.3f %.3f %.3f %.3f|%.3f %.3f %.3f|%.3f %.3f %.3f %.3f|%d %d %d|%.3f %.3f %.3f|%.1f %.1f|%s|%s", t.translation().x(), t.translation().y(), t.translation().z(), l.x(), l.y(), l.z(), l.w(),
			t.scale().x(), t.scale().y(), t.scale().z(), r.x(), r.y(), r.z(), r.w(), a.bm$interpolation(), d.getTransformationInterpolationDelay(), d.getPosRotInterpolationDuration(), d.getX(), d.getY(), d.getZ(), w, d.getXRot(),
			d instanceof Display.ItemDisplay i ? ((ItemDisplayAccess) i).bm$item() + " " + ((ItemDisplayAccess) i).bm$item().getComponentsPatch() : "", new java.util.TreeSet<>(d.entityTags())).replace("-0.000", "0.000").replace("-0.0", "0.0");
	}

	private static void run(MinecraftServer s, int each) {
		ServerLevel l = s.overworld(); Random rnd = new Random(7);
		Entity m = EntityTypes.MARKER.create(l, EntitySpawnReason.COMMAND); m.setPos(8.5, 200, 8.5); l.addFreshEntity(m);
		Display[] ds = { EntityTypes.ITEM_DISPLAY.create(l, EntitySpawnReason.COMMAND), EntityTypes.BLOCK_DISPLAY.create(l, EntitySpawnReason.COMMAND), EntityTypes.TEXT_DISPLAY.create(l, EntitySpawnReason.COMMAND) };
		for (Display d : ds) { d.setPos(8.5, 200, 8.5); l.addFreshEntity(d); }
		Map<String, int[]> tally = new TreeMap<>(); Map<String, String> bad = new TreeMap<>(); int left = 0, seen = 0; long game = 0, ours = 0;
		for (int i = 0; i < Store.count(); i++) for (String line : Store.text(i)) {
			if (!line.contains("_display") || line.startsWith("$") || rnd.nextInt(each) != 0) continue;
			Rig.Act a = Rig.compile(line);
			if (a == null) { left++; continue; }
			seen++;
			Matcher q = SEL.matcher(line); q.find();
			String sel = q.group(1), kind = line.contains(" run tp @e[") ? "place" : line.contains("data merge") ? line.contains("item:{") ? "pose+item" : "pose" : line.contains("item_model") ? "model" : line.contains("if score @s") ? "own" : "tag";
			Display d = sel.contains("block_display") ? ds[1] : sel.contains("text_display") ? ds[2] : ds[0];
			List<String> tags = new ArrayList<>();
			for (String p : sel.split(",")) if (p.startsWith("tag=") && !p.startsWith("tag=!")) tags.add(p.substring(4));
			float yaw = rnd.nextFloat() * 360 - 180, pitch = rnd.nextFloat() * 60 - 30, y0 = rnd.nextFloat() * 360 - 180;
			Vector3f mv = new Vector3f(rnd.nextFloat(), rnd.nextFloat(), rnd.nextFloat()), sz = new Vector3f(1 + rnd.nextFloat(), 1, 1); Quaternionf rot = new Quaternionf().rotateXYZ(rnd.nextFloat(), rnd.nextFloat(), 0);
			m.setYRot(yaw); m.setXRot(pitch);
			Runnable start = () -> {
				for (String t : List.copyOf(d.entityTags())) d.removeTag(t);
				for (String t : tags) d.addTag(t);
				d.teleportTo(l, 8.5, 200, 8.5, java.util.Set.of(), y0, 0, true); d.setYRot(y0); d.setXRot(0);
				var x = (DisplayAccess) d; x.bm$setTransformation(new com.mojang.math.Transformation(mv, rot, sz, new Quaternionf())); x.bm$setInterpolation(3); x.bm$setInterpolationDelay(1); d.setPosRotInterpolationDuration(2);
				if (d instanceof Display.ItemDisplay) { ItemStack it = new ItemStack(Items.PAPER); it.set(DataComponents.ITEM_MODEL, Identifier.parse("bm:zz")); ((ItemDisplayAccess) d).bm$set(it); }
				if (kind.equals("own")) { var sb = s.getScoreboard(); Matcher o = Pattern.compile("@s (\\S+) = (\\S+) (\\S+) run").matcher(line); if (o.find()) { sb.getOrCreatePlayerScore(d, sb.getObjective(o.group(1))).set(41); sb.getOrCreatePlayerScore(net.minecraft.world.scores.ScoreHolder.forNameOnly(o.group(2)), sb.getObjective(o.group(3))).set(41); } }
			};
			CommandSourceStack src = s.createCommandSourceStack().withLevel(l).withEntity(m).withPosition(new Vec3(8.5, 200, 8.5)).withRotation(new Vec2(pitch, yaw)).withSuppressedOutput();
			int[] n = tally.computeIfAbsent(kind, k -> new int[2]);
			CommandFunction<CommandSourceStack> f;
			try { f = CommandFunction.fromLines(Identifier.parse("bm:zz"), Store.reader, List.of(line)); } catch (IllegalArgumentException e) { continue; }
			start.run(); long t0 = System.nanoTime(); ServerFunctionManager.execute(f, src); game += System.nanoTime() - t0; String x = state(d);
			start.run(); t0 = System.nanoTime(); a.run(src); ours += System.nanoTime() - t0; String y = state(d);
			n[0]++;
			if (!x.equals(y)) { n[1]++; if (n[1] <= 3) bad.put(kind + n[1], line + "\n      game " + x + "\n      ours " + y); }
		}
		for (Display d : ds) d.discard(); m.discard(); l.setChunkForced(0, 0, false);
		StringBuilder b = new StringBuilder();
		tally.forEach((k, v) -> b.append(k).append(' ').append(v[0]).append(" (").append(v[1]).append(" differ)  "));
		BMCompanion.LOG.info("RIGTEST {} lines tried, {} left to the game: {}| the game {} ms, the mod {} ms", seen, left, b, game / 1000000, ours / 1000000);
		bad.forEach((k, v) -> BMCompanion.LOG.info("RIGTEST {}: {}", k, v));
	}
}
