package net.blackmarket.companion;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

import net.fabricmc.api.EnvType;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.entrypoint.PreLaunchEntrypoint;

/**
 * A dedicated server: before the game starts, so before the world and its datapacks load, the world named in
 * server.properties gets its copy of the pack. No reload, no restart: the first start runs it.
 */
public class EarlyInstall implements PreLaunchEntrypoint {
	static volatile PackInstaller.Outcome early;

	@Override
	public void onPreLaunch() {
		if (FabricLoader.getInstance().getEnvironmentType() != EnvType.SERVER) return;
		Path dir = FabricLoader.getInstance().getGameDir();
		String level = "world";
		Path props = dir.resolve("server.properties");
		if (Files.isRegularFile(props)) {
			Properties p = new Properties();
			try (Reader r = Files.newBufferedReader(props)) {
				p.load(r);
				level = p.getProperty("level-name", "world");
			} catch (IOException ignored) {
			}
		}
		early = PackInstaller.ensure(dir.resolve(level).resolve("datapacks"));
		BMCompanion.report(early, "before the world loaded");
	}
}
