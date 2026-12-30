package net.blackmarket.venues;

import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Town venues and the followers' economy. It was a patch mod of its own (bmvenues) till 5.7; the owner: "Should we go ahead and fold venues into the main mod? Commit and package this". What it kept (world/data/bm_venues.json) is read as it was.
 * With the old patch still in the mods folder, its classes are these ones by name, so it starts once, whichever of them asks.
 */
public final class BMVenues implements net.fabricmc.api.ModInitializer {
	private static int ticks;
	private static boolean on;

	@Override public void onInitialize() { start(); }

	public static void start() {
		if (on) return; on = true;
		Venues.init();
		ServerLifecycleEvents.SERVER_STARTED.register(VenueData::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> VenueData.save());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ticks++;
			try {
				if (ticks % 40 == 0) { WorkStations.tick(server); VenueScenes.tick(server); }
				if (ticks % 200 == 0) Venues.sweepBroken(server);
			} catch (Exception e) { if (ticks % 1200 < 200) VenueData.LOG.warn("Black Market: venues", e); }
			if (ticks % 600 == 0) VenueData.save();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, access, env) -> dispatcher.register(Commands.literal("bmvenues").executes(c -> { if (c.getSource().getEntity() instanceof ServerPlayer p) VenueMenu.openList(p); return 1; })));
	}
}
