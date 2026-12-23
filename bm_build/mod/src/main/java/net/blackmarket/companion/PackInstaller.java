package net.blackmarket.companion;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * 3.7d: THERE IS NO DATAPACK ANY MORE. The owner's end state: "the Companion alone". Everything that was in it is in this jar (its functions: body/Store; the rest: data/bm and data/minecraft, which the game
 * reads from a mod as it does from a datapack), so nothing is put in a world's datapacks folder. A world from before still has the pack there, and a world's own packs go over a mod's: an old one would
 * quietly undo every change since. So as a world's packs are first looked for (DatapacksMixin: before any of it is read, on a server and in singleplayer), a Black Market pack in the folder is moved out of
 * it, to the world's own blackmarket_retired folder. Never deleted.
 */
public final class PackInstaller {
	private PackInstaller() {}
	private static final Pattern VERSION = Pattern.compile("v(\\d+)\\.(\\d+)([a-z]*)");
	static final String AWAY = "blackmarket_retired";

	/** The pack's version (e.g. "3.2g") from its pack.mcmeta description, or null. */
	public static String versionOf(String mcmeta) {
		if (mcmeta == null || !mcmeta.contains("Black Market")) return null;
		Matcher m = VERSION.matcher(mcmeta);
		return m.find() ? m.group(1) + "." + m.group(2) + m.group(3) : null;
	}

	/** this jar's */
	public static String version() {
		return FabricLoader.getInstance().getModContainer("bmcompanion").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	static String mcmetaOf(Path pack) {
		try {
			if (Files.isDirectory(pack)) {
				Path m = pack.resolve("pack.mcmeta");
				return Files.isRegularFile(m) ? Files.readString(m, StandardCharsets.UTF_8) : null;
			}
			if (!pack.getFileName().toString().toLowerCase().endsWith(".zip")) return null;
			try (ZipFile z = new ZipFile(pack.toFile())) {
				ZipEntry e = z.getEntry("pack.mcmeta");
				if (e == null) return null;
				try (InputStream in = z.getInputStream(e)) { return new String(in.readAllBytes(), StandardCharsets.UTF_8); }
			}
		} catch (IOException e) { return null; }
	}

	/** Every Black Market pack in the folder. */
	public static List<Path> findPacks(Path datapacks) {
		List<Path> out = new ArrayList<>();
		if (!Files.isDirectory(datapacks)) return out;
		try (DirectoryStream<Path> ds = Files.newDirectoryStream(datapacks)) {
			for (Path p : ds) if (versionOf(mcmetaOf(p)) != null) out.add(p);
		} catch (IOException ignored) {}
		return out;
	}

	/** (from DatapacksMixin) */
	public static void retire(Path datapacks) {
		for (Path p : findPacks(datapacks)) {
			String v = versionOf(mcmetaOf(p));
			try {
				Path away = datapacks.toAbsolutePath().normalize().getParent().resolve(AWAY);
				Files.createDirectories(away);
				Path to = away.resolve(p.getFileName().toString());
				for (int i = 2; Files.exists(to); i++) to = away.resolve(i + "_" + p.getFileName());
				Files.move(p, to);
				BMCompanion.LOG.info("Black Market: this world's old datapack (v{}) isn't needed any more: moved to {}/{}", v, AWAY, to.getFileName());
			} catch (IOException e) {
				BMCompanion.LOG.error("Black Market: an old datapack (v{}) is in this world and couldn't be moved out: {}. It goes over the mod's own data: please take {} out of the datapacks folder", v, e.toString(), p.getFileName());
			}
		}
	}
}
