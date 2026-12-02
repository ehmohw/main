package net.blackmarket.companion;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;

public class BMCompanion implements ModInitializer {
	public static final Logger LOG = LoggerFactory.getLogger("bmcompanion");

	static void report(PackInstaller.Outcome o, String when) {
		switch (o.result()) {
			case INSTALLED -> LOG.info("Black Market: installed v{} into the world's datapacks ({}), {}", o.bundled(), o.file(), when);
			case UPDATED -> LOG.info("Black Market: updated {} from v{} to v{}, {}", o.file(), o.found(), o.bundled(), when);
			case CURRENT -> LOG.info("Black Market: the world's pack ({}) is current: v{}", o.file(), o.found());
			case NEWER_KEPT -> LOG.info("Black Market: the world has v{} ({}), newer than or unlike this jar's v{} - kept as it is", o.found(), o.file(), o.bundled());
			case NO_BUNDLE -> LOG.warn("Black Market: this jar carries no datapack");
			case FAILED -> LOG.error("Black Market: couldn't write the datapack");
		}
	}

	@Override
	public void onInitialize() {
		// Any server (a singleplayer world too): make sure the world has its own copy. A dedicated server already did this
		// before loading (EarlyInstall); a singleplayer world can only be given it now, so a fresh install needs the world
		// reopened - worldgen and dimensions can't arrive with a reload.
		ServerLifecycleEvents.SERVER_STARTED.register(server -> {
			if (EarlyInstall.early != null && server.isDedicatedServer()) return;
			Path dp = server.getWorldPath(LevelResource.DATAPACK_DIR);
			PackInstaller.Outcome o = PackInstaller.ensure(dp);
			report(o, "as the world started");
			if (o.result() == PackInstaller.Result.INSTALLED || o.result() == PackInstaller.Result.UPDATED) {
				// (no reload: a reload can't bring new dimensions or worldgen, and fails on them - the world is reopened instead)
				server.getPlayerList().broadcastSystemMessage(Component.literal(
					"Black Market v" + o.bundled() + " was added to this world. Save, quit and reopen the world to finish setting it up."), false);
			}
		});

		CommandRegistrationCallback.EVENT.register((dispatcher, registry, env) -> dispatcher.register(Commands.literal("bmcompanion").executes(ctx -> {
			MinecraftServer server = ctx.getSource().getServer();
			Path dp = server.getWorldPath(LevelResource.DATAPACK_DIR);
			List<String> found = new ArrayList<>();
			for (Path p : PackInstaller.findPacks(dp)) found.add(p.getFileName() + " (v" + PackInstaller.versionOf(PackInstaller.mcmetaOf(p)) + ")");
			ctx.getSource().sendSuccess(() -> Component.literal("Black Market Companion: carries v" + PackInstaller.bundledVersion()
				+ ". This world's datapacks: " + (found.isEmpty() ? "none" : String.join(", ", found))
				+ ". Removing the mod leaves the world's own copy in place."), false);
			return 1;
		})));
	}
}
