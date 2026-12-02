package net.blackmarket.companion;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Keeps the world's own copy of the Black Market datapack current.
 *
 * World preservation is the whole point: the pack the world runs lives in the world's own datapacks folder, never only
 * inside this jar, so removing the mod leaves the world exactly as a plain datapack install would.
 *  - No Black Market pack in the folder: the bundled one is written as BlackMarket_DP.zip.
 *  - An older one (whatever its file name): it is replaced in place, under the same name, so it stays enabled.
 *  - The same version or a newer one (say, a zip the owner dropped in by hand): left alone.
 */
public final class PackInstaller {
	public static final String BUNDLED = "/bundled/BlackMarket_DP.zip";
	public static final String DEFAULT_NAME = "BlackMarket_DP.zip";
	private static final Pattern VERSION = Pattern.compile("v(\\d+)\\.(\\d+)([a-z]*)");

	public enum Result { INSTALLED, UPDATED, CURRENT, NEWER_KEPT, NO_BUNDLE, FAILED }

	public record Outcome(Result result, String file, String bundled, String found) {}

	private PackInstaller() {}

	/** The pack's version (e.g. "3.2g") from its pack.mcmeta description, or null. */
	public static String versionOf(String mcmeta) {
		if (mcmeta == null || !mcmeta.contains("Black Market")) return null;
		Matcher m = VERSION.matcher(mcmeta);
		return m.find() ? m.group(1) + "." + m.group(2) + m.group(3) : null;
	}

	/** -1, 0, 1 as a is older, the same as, or newer than b ("3.2g" vs "3.10a": numbers compare as numbers). */
	public static int compare(String a, String b) {
		Matcher x = VERSION.matcher("v" + a), y = VERSION.matcher("v" + b);
		if (!x.find() || !y.find()) return 0;
		for (int i = 1; i <= 2; i++) {
			int c = Integer.compare(Integer.parseInt(x.group(i)), Integer.parseInt(y.group(i)));
			if (c != 0) return c;
		}
		String la = x.group(3), lb = y.group(3);
		int c = Integer.compare(la.length(), lb.length());
		return c != 0 ? c : Integer.signum(la.compareTo(lb));
	}

	public static String bundledVersion() {
		try (InputStream in = PackInstaller.class.getResourceAsStream(BUNDLED)) {
			if (in == null) return null;
			Path tmp = Files.createTempFile("bm_bundled", ".zip");
			try {
				Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
				return versionOf(mcmetaOf(tmp));
			} finally {
				Files.deleteIfExists(tmp);
			}
		} catch (IOException e) {
			return null;
		}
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
				try (InputStream in = z.getInputStream(e)) {
					return new String(in.readAllBytes(), StandardCharsets.UTF_8);
				}
			}
		} catch (IOException e) {
			return null;
		}
	}

	/** Every Black Market pack in the folder, with its version. */
	public static List<Path> findPacks(Path datapacks) {
		List<Path> out = new ArrayList<>();
		if (!Files.isDirectory(datapacks)) return out;
		try (DirectoryStream<Path> ds = Files.newDirectoryStream(datapacks)) {
			for (Path p : ds) if (versionOf(mcmetaOf(p)) != null) out.add(p);
		} catch (IOException ignored) {
		}
		return out;
	}

	public static Outcome ensure(Path datapacks) {
		String bundled = bundledVersion();
		if (bundled == null) return new Outcome(Result.NO_BUNDLE, null, null, null);
		Optional<Path> newest = Optional.empty();
		String newestV = null;
		for (Path p : findPacks(datapacks)) {
			String v = versionOf(mcmetaOf(p));
			if (newestV == null || compare(v, newestV) > 0) { newest = Optional.of(p); newestV = v; }
		}
		try {
			if (newest.isEmpty()) {
				write(datapacks.resolve(DEFAULT_NAME));
				return new Outcome(Result.INSTALLED, DEFAULT_NAME, bundled, null);
			}
			Path p = newest.get();
			int c = compare(bundled, newestV);
			if (c == 0) return new Outcome(Result.CURRENT, p.getFileName().toString(), bundled, newestV);
			if (c < 0) return new Outcome(Result.NEWER_KEPT, p.getFileName().toString(), bundled, newestV);
			if (Files.isDirectory(p)) {
				// an unzipped folder: leave it be and add the zip beside it would load both, so update only zips
				return new Outcome(Result.NEWER_KEPT, p.getFileName().toString(), bundled, newestV);
			}
			write(p);
			return new Outcome(Result.UPDATED, p.getFileName().toString(), bundled, newestV);
		} catch (IOException e) {
			BMCompanion.LOG.error("Black Market: couldn't write the datapack into {}", datapacks, e);
			return new Outcome(Result.FAILED, null, bundled, newestV);
		}
	}

	/** Written beside the target first, then moved over it, so a crash never leaves half a pack behind. */
	private static void write(Path target) throws IOException {
		Files.createDirectories(target.getParent());
		Path tmp = target.resolveSibling(target.getFileName() + ".bm-tmp");
		try (InputStream in = PackInstaller.class.getResourceAsStream(BUNDLED)) {
			if (in == null) throw new IOException("bundled pack missing from the jar");
			Files.copy(in, tmp, StandardCopyOption.REPLACE_EXISTING);
		}
		try {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		} catch (AtomicMoveNotSupportedException e) {
			Files.move(tmp, target, StandardCopyOption.REPLACE_EXISTING);
		}
	}
}
