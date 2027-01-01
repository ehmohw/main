package net.blackmarket.companion;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.level.storage.LevelResource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicLong;

/**
 * 8.2g: Server-tick performance optimizations with an instant runtime failsafe toggle.
 *
 * Active by default (`enabled = true`). Run `/bmcompanion perf off` at any time to revert
 * immediately to the original unoptimized tick schedule, entity scans, and synchronous saves
 * (zero restart required), or `/bmcompanion perf on` to re-enable.
 *
 * Covers:
 *   1. Staggered 20-tick / 10-tick schedules (eliminates Tick-0 thundering herd spikes).
 *   2. O(1) Regalia bone caching (Honours), O(1) follower prefix check (Orphans),
 *      shared per-player HeroArts foe scan cache & Neutral fast-path, and empty-dimension skip (Glue).
 *   3. Coalesced background atomic JSON saves (`writeAtomic`) with synchronous drain on server stop.
 *   4. Reduced idle ItemFrame sanctuary scan frequency (WorldEnd, ChaosGem).
 */
public final class Perf {
	private Perf() {}

	/** Master runtime switch — true = optimized (default), false = original legacy behavior. */
	public static volatile boolean enabled = true;

	public static final AtomicLong regaliaHits = new AtomicLong();
	public static final AtomicLong foeCacheHits = new AtomicLong();
	public static final AtomicLong asyncWrites = new AtomicLong();

	private static volatile Path configFile;
	private static final ConcurrentHashMap<Path, String> PENDING = new ConcurrentHashMap<>();
	private static final ExecutorService IO = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "bmcompanion-save");
		t.setDaemon(true);
		return t;
	});

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(Perf::loadConfig);
		ServerLifecycleEvents.SERVER_STOPPING.register(s -> flushAll());
	}

	private static void loadConfig(MinecraftServer s) {
		enabled = true;
		regaliaHits.set(0);
		foeCacheHits.set(0);
		asyncWrites.set(0);
		configFile = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_perf.txt");
		try {
			if (Files.exists(configFile)) {
				String v = Files.readString(configFile, StandardCharsets.UTF_8).trim().toLowerCase(java.util.Locale.ROOT);
				if ("off".equals(v) || "false".equals(v)) enabled = false;
			}
		} catch (Exception e) {
			BMCompanion.LOG.warn("Black Market: could not read bmcompanion_perf.txt: {}", e.toString());
		}
		BMCompanion.LOG.info("Black Market: server perf optimizations {}", enabled ? "ON (use /bmcompanion perf off to revert)" : "OFF (legacy mode)");
	}

	private static void saveConfig() {
		if (configFile == null) return;
		writeSync(configFile, enabled ? "on\n" : "off\n");
	}

	/** Staggered periodic tick gate: uses `offset` when optimized, falls back to `0` when legacy mode is active. */
	public static boolean every(int tick, int period, int offset) {
		return Math.floorMod(tick, period) == (enabled ? Math.floorMod(offset, period) : 0);
	}

	/**
	 * Atomic crash-safe file write (`.tmp` + `Files.move(REPLACE_EXISTING)`).
	 * Runs off-thread on the coalescing background writer when `Perf.enabled` is true;
	 * runs synchronously on the calling thread when `Perf.enabled` is false.
	 */
	public static void writeAtomic(Path file, String content) {
		if (file == null || content == null) return;
		if (!enabled) {
			writeSync(file, content);
			return;
		}
		boolean needSubmit = PENDING.put(file, content) == null;
		if (needSubmit) {
			IO.execute(() -> drainOne(file));
		}
	}

	private static void drainOne(Path file) {
		String data = PENDING.remove(file);
		if (data != null) {
			writeSync(file, data);
			asyncWrites.incrementAndGet();
		}
	}

	/** Synchronously drains every queued async write (called on SERVER_STOPPING and `/bmcompanion perf off`). */
	public static void flushAll() {
		try {
			IO.submit(() -> {
				for (Map.Entry<Path, String> e : PENDING.entrySet()) {
					String data = PENDING.remove(e.getKey());
					if (data != null) writeSync(e.getKey(), data);
				}
			}).get();
		} catch (Exception e) {
			// Fallback direct drain on current thread if executor interrupted
			for (Path p : PENDING.keySet().toArray(Path[]::new)) {
				String data = PENDING.remove(p);
				if (data != null) writeSync(p, data);
			}
		}
	}

	private static void writeSync(Path file, String content) {
		try {
			Path parent = file.getParent();
			if (parent != null) Files.createDirectories(parent);
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, content, StandardCharsets.UTF_8);
			try {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
			} catch (Exception atomicUnsupported) {
				Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (Exception e) {
			BMCompanion.LOG.warn("Black Market: failed saving {}: {}", file.getFileName(), e.toString());
		}
	}

	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		return Commands.literal("perf")
			.requires(Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_ADMIN)))
			.executes(ctx -> report(ctx.getSource()))
			.then(Commands.literal("status").executes(ctx -> report(ctx.getSource())))
			.then(Commands.literal("on").executes(ctx -> {
				enabled = true;
				saveConfig();
				ctx.getSource().sendSuccess(() -> Component.literal("Black Market perf optimizations: ON (staggered ticks, cached regalia/scans, async saves).").withColor(0x6AFF9A), false);
				return 1;
			}))
			.then(Commands.literal("off").executes(ctx -> {
				enabled = false;
				flushAll();
				net.blackmarket.companion.body.Honours.clearCache();
				net.blackmarket.companion.body.Orphans.clearCache();
				saveConfig();
				ctx.getSource().sendSuccess(() -> Component.literal("Black Market perf optimizations: OFF (reverted to original legacy system; pending saves flushed).").withColor(0xFFB04A), false);
				return 1;
			}));
	}

	private static int report(CommandSourceStack src) {
		String msg = "Black Market perf: " + (enabled ? "ON (optimized)" : "OFF (legacy original)")
			+ " | regaliaCacheHits=" + regaliaHits.get()
			+ " | foeCacheHits=" + foeCacheHits.get()
			+ " | asyncWrites=" + asyncWrites.get()
			+ " | pending=" + PENDING.size();
		src.sendSuccess(() -> Component.literal(msg).withColor(enabled ? 0x6AFF9A : 0xFFB04A), false);
		return 1;
	}
}
