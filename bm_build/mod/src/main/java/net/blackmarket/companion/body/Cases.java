package net.blackmarket.companion.body;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Transformation;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.blackmarket.companion.mixin.DisplayAccess;
import org.joml.Quaternionf;

import java.io.Reader;
import java.util.Set;

/**
 * 3.4o: THE DISPLAY CASES' TURNING, KEPT BY THE COMPANION (the pack's half: modcases.py). A case set to turn turns what's in it:
 * a mob figurine 3 degrees a tick (the pack read and wrote its Rotation through NBT every tick), a follower figurine 3 degrees a
 * tick (`rotate`), and an item on the cushion a sixth of a turn a second (its left_rotation, interpolated). Here in Java, the
 * same turn, the same step score (bm.dca). #cases bm.mod 1 tells the pack's lines to stand down; #nocase bm.mod 1 hands them back.
 */
public final class Cases {
	private Cases() {}

	static boolean mob, fig;
	static Quaternionf[] steps;
	static long ticks;

	static void load(MinecraftServer s) {
		mob = false; fig = false; steps = null;
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/cases.json"));
		if (res.isEmpty()) return;
		try (Reader r = res.get().openAsReader()) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			mob = o.get("mob").getAsBoolean(); fig = o.get("fig").getAsBoolean();
			if (o.has("item") && o.get("item").isJsonArray()) {
				JsonArray a = o.getAsJsonArray("item");
				Quaternionf[] q = new Quaternionf[a.size()];
				for (int i = 0; i < q.length; i++) {
					JsonArray v = a.get(i).getAsJsonArray();
					q[i] = new Quaternionf(v.get(0).getAsFloat(), v.get(1).getAsFloat(), v.get(2).getAsFloat(), v.get(3).getAsFloat());
				}
				steps = q;
			}
		} catch (Exception ex) {
			net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the cases' turning didn't load, the pack keeps it: {}", ex.toString());
			mob = false; fig = false; steps = null;
		}
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Cases::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerTickEvents.START_SERVER_TICK.register(Cases::tick);
	}

	static void tick(MinecraftServer s) {
		ticks++;
		if (!mob && !fig && steps == null) return;
		var sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		boolean on = !Glue.flag(s, "#nocase");
		ScoreHolder h = ScoreHolder.forNameOnly("#cases");
		var cur = sb.getPlayerScoreInfo(h, mod);
		if (cur == null || cur.value() != (on ? 1 : 0)) sb.getOrCreatePlayerScore(h, mod).set(on ? 1 : 0);
		if (!on) return;
		Set<Entity> turning = Present.entities("bm.dcmspin");
		if (turning != null && !turning.isEmpty())
			for (Entity e : turning.toArray(Entity[]::new)) {
				if (e.isRemoved() || !e.isAlive()) continue;
				if (mob && e.entityTags().contains("bm.dcmob")) {
					// (as the pack did it: the yaw in hundredths, +300, back under 180 degrees)
					int y = Mth.floor((double) e.getYRot() * 100.0) + 300;
					if (y >= 18000) y -= 36000;
					float r = y * 0.01f;
					e.setYRot(r); e.setYHeadRot(r);
					if (e instanceof LivingEntity le) le.setYBodyRot(r);
					e.yRotO = r;
				} else if (fig && e instanceof Display.ItemDisplay) {
					float r = Mth.wrapDegrees(e.getYRot() + 3f);
					e.setYRot(r); e.setYHeadRot(r);
				}
			}
		if (steps != null && ticks % 20 == 0) {
			Set<Entity> items = Present.entities("bm.dcspin");
			Objective dca = sb.getObjective("bm.dca");
			if (items != null && !items.isEmpty() && dca != null)
				for (Entity e : items.toArray(Entity[]::new)) {
					if (e.isRemoved() || !(e instanceof Display.ItemDisplay d)) continue;
					var si = sb.getPlayerScoreInfo(d, dca);
					int a = (si == null ? 0 : si.value()) + 1;
					if (a >= steps.length) a = 0;
					sb.getOrCreatePlayerScore(d, dca).set(a);
					DisplayAccess da = (DisplayAccess) d;
					Transformation t = DisplayAccess.bm$transformation(d.getEntityData());
					da.bm$setTransformation(new Transformation(t.translation(), new Quaternionf(steps[a]), t.scale(), t.rightRotation()));
					da.bm$setInterpolation(20);
					da.bm$setInterpolationDelay(0);
				}
		}
	}
}
