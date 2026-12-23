package net.blackmarket.companion.body;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Interaction;

import java.io.Reader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 3.4n: CLICKS ANSWERED BY THE COMPANION (the pack's half: modclick.py). The pack noticed a click on one of its interaction
 * entities by looking - ~600 loop lines scanning every interaction, every tick or fifth tick. With the mod, those lines live
 * in bm:mod/click/<n> (one function per tag), and an interaction whose click data changes - a click, a punch, its data set
 * from outside, or loaded with a click still on it - has its tags' functions run as it, at it, at the start of the next tick.
 * The lines still test the click themselves (`if data entity @s interaction`), so a change that isn't a click does nothing.
 */
public final class Clicks {
	private Clicks() {}

	static final Set<Interaction> TOUCHED = Collections.newSetFromMap(new IdentityHashMap<>());
	static Map<String, CommandFunction<CommandSourceStack>> byTag = Map.of();
	public static long answered;

	public static void touched(Interaction i) {
		if (!i.level().isClientSide()) TOUCHED.add(i);
	}

	static void load(MinecraftServer s) {
		Map<String, CommandFunction<CommandSourceStack>> m = new HashMap<>();
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/clicks.json"));
		if (res.isPresent()) {
			try (Reader r = res.get().openAsReader()) {
				JsonObject tags = JsonParser.parseReader(r).getAsJsonObject().getAsJsonObject("tags");
				for (var e : tags.entrySet())
					s.getFunctions().get(Identifier.fromNamespaceAndPath("bm", "mod/click/" + e.getValue().getAsInt())).ifPresent(f -> m.put(e.getKey(), f));
			} catch (Exception ex) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the click tables didn't load: {}", ex.toString());
			}
		}
		byTag = m;
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Clicks::load);
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> load(s));
		ServerEntityEvents.ENTITY_LOAD.register((e, level) -> { if (e instanceof Interaction i) TOUCHED.add(i); });
		ServerTickEvents.START_SERVER_TICK.register(Clicks::tick);
	}

	static void tick(MinecraftServer s) {
		if (TOUCHED.isEmpty()) return;
		List<Interaction> now = new ArrayList<>(TOUCHED);
		TOUCHED.clear();
		if (byTag.isEmpty()) return;
		CommandSourceStack base = null;
		for (Interaction i : now) {
			if (i.isRemoved() || !(i.level() instanceof ServerLevel lvl)) continue;
			for (String t : List.copyOf(i.entityTags())) {
				var f = byTag.get(t);
				if (f == null) continue;
				if (base == null) base = s.getFunctions().getGameLoopSender();
				CommandSourceStack src = base.withEntity(i).withLevel(lvl).withPosition(i.position()).withRotation(i.getRotationVector());
				// (3.6t: somebody met in the world - Leo in his fort - answers for himself, not through your own Leo: life/Quips)
				net.blackmarket.companion.life.Quips.met = i.getVehicle() == null;
				try { ServerFunctionManager.execute(f, src); answered++; }
				catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("a click on {} failed", t, e); }
				finally { net.blackmarket.companion.life.Quips.met = false; }
				if (i.isRemoved()) break;
			}
		}
	}
}
