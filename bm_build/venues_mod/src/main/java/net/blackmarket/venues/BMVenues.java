package net.blackmarket.venues;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.List;

/**
 * Standalone Fabric patch mod: Black Market Venues & Economy (bmvenues).
 * Zero new vanilla registry entries; designed to merge cleanly into Black Market Companion once playtested.
 */
public final class BMVenues implements ModInitializer {
	private int ticks;

	@Override
	public void onInitialize() {
		Venues.init();
		ServerLifecycleEvents.SERVER_STARTED.register(VenueData::load);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> VenueData.save());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ticks++;
			if (ticks % 40 == 0) {
				WorkStations.tick(server);
				VenueScenes.tick(server);
			}
			if (ticks % 200 == 0) Venues.sweepBroken(server);
			if (ticks % 600 == 0) VenueData.save();
		});
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, env) ->
			dispatcher.register(Commands.literal("bmvenues")
				.executes(ctx -> { if (ctx.getSource().getEntity() instanceof ServerPlayer p) VenueMenu.openList(p); return 1; })
				.then(Commands.literal("list").executes(ctx -> { if (ctx.getSource().getEntity() instanceof ServerPlayer p) VenueMenu.openList(p); return 1; }))
				.then(Commands.literal("wallet").executes(ctx -> { if (ctx.getSource().getEntity() instanceof ServerPlayer p) VenueMenu.openWallet(p); return 1; }))
				.then(Commands.literal("open").then(Commands.argument("idx", IntegerArgumentType.integer(0)).executes(ctx -> {
					if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
						VenueData.Venue v = at(p, IntegerArgumentType.getInteger(ctx, "idx"));
						if (v != null) VenueMenu.openVenue(p, v);
					}
					return 1;
				})))
				.then(Commands.literal("toggle").then(Commands.argument("idx", IntegerArgumentType.integer(0)).executes(ctx -> {
					if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
						VenueData.Venue v = at(p, IntegerArgumentType.getInteger(ctx, "idx"));
						if (v != null) { v.open = !v.open; VenueData.dirty = true; VenueMenu.openVenue(p, v); }
					}
					return 1;
				})))
				.then(Commands.literal("tip").then(Commands.argument("idx", IntegerArgumentType.integer(0)).executes(ctx -> {
					if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
						VenueData.Venue v = at(p, IntegerArgumentType.getInteger(ctx, "idx"));
						if (v != null) { Economy.tipVenue(p, v); VenueMenu.openVenue(p, v); }
					}
					return 1;
				})))
				.then(Commands.literal("donate").then(Commands.argument("idx", IntegerArgumentType.integer(0)).executes(ctx -> {
					if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
						VenueData.Venue v = at(p, IntegerArgumentType.getInteger(ctx, "idx"));
						if (v != null) { Economy.donateChurch(p, v); VenueMenu.openVenue(p, v); }
					}
					return 1;
				})))
				.then(Commands.literal("celebrate").then(Commands.argument("idx", IntegerArgumentType.integer(0)).executes(ctx -> {
					if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
						VenueData.Venue v = at(p, IntegerArgumentType.getInteger(ctx, "idx"));
						if (v != null) Centerpiece.celebrate(p, v);
					}
					return 1;
				})))
				.then(Commands.literal("shop").then(Commands.argument("idx", IntegerArgumentType.integer(0)).executes(ctx -> {
					if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
						int idx = IntegerArgumentType.getInteger(ctx, "idx");
						VenueData.Venue v = at(p, idx);
						if (v != null) VenueMenu.openShop(p, v, idx);
					}
					return 1;
				})))
				.then(Commands.literal("buy")
					.then(Commands.argument("idx", IntegerArgumentType.integer(0))
						.then(Commands.argument("offer", IntegerArgumentType.integer(0)).executes(ctx -> {
							if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
								int idx = IntegerArgumentType.getInteger(ctx, "idx");
								VenueData.Venue v = at(p, idx);
								if (v != null) { Economy.buyOffer(p, v, IntegerArgumentType.getInteger(ctx, "offer")); VenueMenu.openShop(p, v, idx); }
							}
							return 1;
						}))))
				.then(Commands.literal("schedule").then(Commands.argument("idx", IntegerArgumentType.integer(0)).executes(ctx -> {
					if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
						int idx = IntegerArgumentType.getInteger(ctx, "idx");
						VenueData.Venue v = at(p, idx);
						if (v != null) VenueMenu.openSchedule(p, v, idx);
					}
					return 1;
				})))
				.then(Commands.literal("work")
					.then(Commands.argument("idx", IntegerArgumentType.integer(0))
						.then(Commands.argument("follower", StringArgumentType.word())
							.then(Commands.argument("day", IntegerArgumentType.integer(0, 6)).executes(ctx -> {
								if (ctx.getSource().getEntity() instanceof ServerPlayer p) {
									int idx = IntegerArgumentType.getInteger(ctx, "idx");
									VenueData.Venue v = at(p, idx);
									if (v != null) {
										String msg = WorkStations.toggleWorkDay(p, v, StringArgumentType.getString(ctx, "follower"), IntegerArgumentType.getInteger(ctx, "day"));
										p.sendOverlayMessage(Component.literal(msg).withColor(0xFFE08A));
										VenueMenu.openSchedule(p, v, idx);
									}
								}
								return 1;
							})))))
			)
		);
		VenueData.LOG.info("Black Market Venues & Economy initialized!");
	}

	private static VenueData.Venue at(ServerPlayer p, int idx) {
		List<VenueData.Venue> all = Venues.venuesFor(p);
		if (idx < 0 || idx >= all.size()) {
			p.sendOverlayMessage(Component.literal("Venue not found.").withColor(0xFF9888));
			return null;
		}
		return all.get(idx);
	}
}
