package net.blackmarket.companion;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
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

	/** The datapack's "the mod is here" flag: #present bm.mod. Its load function sets it to 0 on every load; the mod sets it to 1 at
	 *  the start of every tick - so with the mod gone it stays 0, and every feature the mod takes over falls back to the datapack. */
	private static void markPresent(MinecraftServer server) {
		Scoreboard sb = server.getScoreboard();
		Objective obj = sb.getObjective("bm.mod");
		if (obj == null) return;
		ScoreAccess s = sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly("#present"), obj);
		if (s.get() != 1) s.set(1);
	}

	@Override
	public void onInitialize() {
		Park.init();                                        // (3.4m: nobody is saved inside the pack's worlds - Park)
		ServerTickEvents.START_SERVER_TICK.register(BMCompanion::markPresent);
		net.blackmarket.companion.body.Slim.init();        // (3.6t: the datapack takes a gigabyte less memory)
		net.blackmarket.companion.body.Clicks.init();      // (3.4n: clicks on the pack's interactions answered as they happen - modclick.py)
		net.blackmarket.companion.body.Present.init();     // (3.4n: loop lines skipped while none of their entities is loaded - modtags.py)
		net.blackmarket.companion.body.Carried.init();     // (3.4n: loop lines skipped while nobody carries their item - moditems.py)
		net.blackmarket.companion.body.Unseen.init();      // (3.4p: the new-mob rolls skipped while no mob of their kind is new - modseen.py)
		net.blackmarket.companion.body.Dropped.init();     // (3.4p: loop lines skipped while none of their item is on the ground - moddrops.py)
		net.blackmarket.companion.body.Dims.init();        // (3.4n: the Gutter's and the Hollow Throne's rules, run while someone's there - moddim.py)
		net.blackmarket.companion.body.Faces.init();       // (3.4o: the followers' faces worked out in Java - modfaces.py)
		net.blackmarket.companion.body.Follow.init();      // (3.4p: the follow rules worked out in Java - modfollow.py)
		net.blackmarket.companion.body.Pairs.init();       // (3.4p: pair checks and Champion strikes skipped in Java while they would do nothing - modpairs.py)
		net.blackmarket.companion.body.Regalia.init();     // (3.4q: the Champion's regalia worked out in Java - modregalia.py)
		net.blackmarket.companion.body.Orphans.init();     // (3.4q: orphaned hosts counted in Java - modorph.py)
		net.blackmarket.companion.body.Dolls.init();       // (3.4q: golden dolls' gifts wait for someone near - moddolls.py)
		net.blackmarket.companion.body.Keep.init();        // (3.4r: follower bookkeeping - modkeep.py)
		net.blackmarket.companion.body.Ticks.init();       // (3.4s: the followers' per-tick functions - modtick.py)
		net.blackmarket.companion.body.Wheel.init();       // (3.4o: the Partner Wheel's 'carrying it counts' tags, kept each tick - phase179)
		net.blackmarket.companion.body.Honours.init();     // (3.4o: Ava's honours kept, the Champion's regalia, the Tide's Haste - modhonours.py)
		net.blackmarket.companion.body.Cases.init();       // (3.4o: the display cases' turning - modcases.py)
		net.blackmarket.companion.body.Looks.init();       // (3.4o: auras and cosmetic sparkles asked in Java - modlooks.py)
		net.blackmarket.companion.ui.Ui.init();          // (the mod's screens: the Rat Pack, the banks, the heist)
		net.blackmarket.companion.body.Bodies.init();      // (3.2j: custom mobs are hit where their model is)
		net.blackmarket.companion.body.Glue.init();        // (3.4m: a body's parts carried on with their host, each tick)
		net.blackmarket.companion.life.Arrivals.init();    // (3.4m: a called follower walks in from a few strides off)
		Outlive.init();                                     // (3.4m: followers out go home as the server stops - outlive.py)
		net.blackmarket.companion.body.Waves.init();       // (3.6v: never more than two ravagers in a Hollow Throne wave)
		net.blackmarket.companion.body.Vaults.init();      // (3.6y: a vault that won't open says why)
		net.blackmarket.companion.body.Spoils.init();      // (3.6x: Apophiss's crown reaches whoever won it)
		net.blackmarket.companion.body.Store.init();       // (3.7b: the pack's functions are the mod's, read when they're first run)
		net.blackmarket.companion.body.Truce.init();       // (3.6u: a player who dies is let off)
		net.blackmarket.companion.body.Mine.init();        // (3.6u: your own follower, when somebody else has the same one out - before every other click)
		net.blackmarket.companion.body.Crew.init();        // (3.2r: your crew - the HUD's feed, your orders)
		net.blackmarket.companion.body.FollowerAI.init();  // (3.2n: a follower is its own mob - its own AI, silent, never drawn)
		net.blackmarket.companion.life.Life.init();        // (3.4a: follower life - reactions, idle life, scenes, petting, bond, fetching)
		net.blackmarket.companion.life.ChaosGem.init();    // (3.5i: Follower #65 - The Gem of Chaos, Dread antithesis of Creativity)
		net.blackmarket.companion.body.DreadStalker.init(); // (3.5k: Dread Stalker creative-only kill + daytime cleanup)
		net.blackmarket.companion.body.RiftConfirm.init(); // (3.5j: Pocket Rift holographic preview & 2-step placement confirm)
		net.blackmarket.companion.boss.Fights.init();      // (3.2l: the hard bosses, harder - with the mod on the server)
		net.blackmarket.companion.gear.Kit.init();         // (3.2l: the armour sets' tricks, pairs, trios and openings)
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
		}).then(hums())
		.then(Commands.literal("aim").executes(ctx -> {
			// (3.2l: the hard boss's part under your crosshair, and what a blow there counts for - its weak points)
			var p = ctx.getSource().getPlayerOrException();
			String a = net.blackmarket.companion.boss.Fights.aimed(p);
			ctx.getSource().sendSuccess(() -> Component.literal("Aimed at: " + a), false);
			return a.equals("none") ? 0 : 1;
		})).then(Commands.literal("bodies").executes(ctx -> {
			// (3.2j: which custom mobs near you have their own hitboxes - each one's parts, and what a hit on it counts as)
			var src = ctx.getSource();
			var near = net.blackmarket.companion.body.Bodies.near(src.getLevel(), net.minecraft.world.phys.AABB.ofSize(src.getPosition(), 64, 64, 64));
			StringBuilder sb = new StringBuilder("Custom mobs near you with their own hitboxes: " + near.size());
			for (var b : near) sb.append("\n  ").append(b.host.getName().getString()).append(": ").append(b.parts.size()).append(" parts, a hit counts as ")
				.append(b.targets.size() == 1 && b.targets.get(0) == b.host ? "it" : b.targets.size() + " click box" + (b.targets.size() == 1 ? "" : "es"));
			src.sendSuccess(() -> Component.literal(sb.toString()), false);
			return near.size();
		})).then(Commands.literal("life").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			// (3.4a, for tests and the curious: a player's roster followers - what each is doing, your bond - or a named scene, now)
			.then(Commands.argument("player", net.minecraft.commands.arguments.EntityArgument.player()).executes(ctx -> {
				var p = net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player");
				String r = net.blackmarket.companion.life.Life.report(p);
				ctx.getSource().sendSuccess(() -> Component.literal(r), false);
				return 1;
			}).then(Commands.literal("scene").then(Commands.argument("name", net.minecraft.commands.arguments.StringArgument.word()).executes(ctx -> {
				var p = net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player");
				String r = net.blackmarket.companion.life.Life.scene(p, net.minecraft.commands.arguments.StringArgument.getString(ctx, "name"));
				ctx.getSource().sendSuccess(() -> Component.literal(r), false);
				return r.startsWith("Playing") ? 1 : 0;
			}))).then(Commands.literal("move").then(Commands.argument("who", net.minecraft.commands.arguments.StringArgument.word()).executes(ctx -> {
				// (3.4e: one of that follower's own idle moves, now - the Keeper's weaving)
				var p = net.minecraft.commands.arguments.EntityArgument.getPlayer(ctx, "player");
				String r = net.blackmarket.companion.life.Life.move(p, net.minecraft.commands.arguments.StringArgument.getString(ctx, "who"));
				ctx.getSource().sendSuccess(() -> Component.literal(r), false);
				return r.startsWith("Moving") ? 1 : 0;
			}))))).then(Commands.literal("chaos").requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
				.then(Commands.literal("catalyst").executes(ctx -> {
					var p = ctx.getSource().getPlayerOrException();
					var st = net.blackmarket.companion.life.ChaosGem.makeCatalyst();
					if (!p.getInventory().add(st)) p.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), st));
					ctx.getSource().sendSuccess(() -> Component.literal("Gave Cracked Prism Catalyst (use on a Dread Night in Overworld)."), false);
					return 1;
				})).then(Commands.literal("boss").executes(ctx -> {
					var p = ctx.getSource().getPlayerOrException();
					net.blackmarket.companion.life.ChaosGem.spawnBoss(p);
					return 1;
				})).then(Commands.literal("unlock").executes(ctx -> {
					var p = ctx.getSource().getPlayerOrException();
					net.blackmarket.companion.life.ChaosGem.unlockFollower(ctx.getSource().getServer(), p, true);
					return 1;
				})).then(Commands.literal("doll").executes(ctx -> {
					var p = ctx.getSource().getPlayerOrException();
					var d1 = net.blackmarket.companion.life.ChaosGem.makeDoll();
					var d2 = net.blackmarket.companion.life.ChaosGem.makeGoldenDoll();
					if (!p.getInventory().add(d1)) p.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), d1));
					if (!p.getInventory().add(d2)) p.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), d2));
					ctx.getSource().sendSuccess(() -> Component.literal("Gave Gem of Chaos Chibi Doll & Golden Doll."), false);
					return 1;
				})).then(Commands.literal("scene").executes(ctx -> {
					var p = ctx.getSource().getPlayerOrException();
					String r = net.blackmarket.companion.life.ChaosGem.startCreationCollapseScene(p, null, null);
					ctx.getSource().sendSuccess(() -> Component.literal(r), false);
					return 1;
				})).then(Commands.literal("transmute").executes(ctx -> {
					var p = ctx.getSource().getPlayerOrException();
					net.blackmarket.companion.life.ChaosGem.transmute(p);
					return 1;
				})))));
	}

	/** (each tune its own word: a string argument is refused here, and with it the whole world's loading) */
	private static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> hums() {
		var h = Commands.literal("hum").executes(ctx -> hum(ctx.getSource(), ""));
		for (String t : List.of("theme", "living_mice", "sweden", "wet_hands", "minecraft", "warmth", "so_below", "the_end")) h.then(Commands.literal(t).executes(ctx -> hum(ctx.getSource(), t)));
		return h;
	}

	private static int hum(net.minecraft.commands.CommandSourceStack src, String tune) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
		if (net.blackmarket.companion.life.Hearts.hum(src.getPlayerOrException(), tune)) return 1;
		src.sendFailure(Component.literal("Emma isn't near you. Call her first."));
		return 0;
	}
}
