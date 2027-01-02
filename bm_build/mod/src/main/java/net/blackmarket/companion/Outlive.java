package net.blackmarket.companion;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/** 3.4m: the world outlives the pack (outlive.py). As the server stops - before it saves the worlds - every follower out goes
 *  home the way it does at its owner's logout, so no follower's body is saved standing out in the world (without the pack, a
 *  saved body would stand there for good while its host walked off). The datapack writes what that means (bm:mod/stop: every
 *  follow function's own "owner gone" step); without it, or with an older pack that has no bm:mod/stop, nothing is done. */
public final class Outlive {
	private static final Identifier STOP = Identifier.parse("bm:mod/stop");

	private static volatile boolean done;

	public static void init() { ServerLifecycleEvents.SERVER_STARTED.register(s -> done = false); }

	/** StopMixin: stopServer, before it saves. Once a stop. */
	public static void stopping(MinecraftServer s) {
		if (done) return;
		done = true;
		try { net.blackmarket.companion.life.Life.stopping(); } catch (Exception e) { BMCompanion.LOG.warn("follower life failed to stop", e); }
		try { net.blackmarket.companion.life.Rooms.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("rooms at the stop", e); }
		try { net.blackmarket.companion.life.ChaosGem.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("chaos gem failed to stop", e); }
		try { net.blackmarket.companion.life.WorldEnd.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("world's end failed to stop", e); }
		try { net.blackmarket.companion.life.CeruleanMaw.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("cerulean maw failed to stop", e); }
		try { net.blackmarket.companion.life.StarMage.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("starlight mage failed to stop", e); }
		try { net.blackmarket.companion.life.Pipshark.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("pipshark failed to stop", e); }
		try { net.blackmarket.companion.life.Chubby.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("chubby failed to stop", e); }
		try { net.blackmarket.companion.life.GentleCreeper.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("sir sizzle failed to stop", e); }
		try { net.blackmarket.companion.life.MythicPack.stopping(s); } catch (Exception e) { BMCompanion.LOG.warn("mythic pack failed to stop", e); }
		try { net.blackmarket.companion.life.KeepUp.stopping(); } catch (Exception e) { BMCompanion.LOG.warn("keepup failed to stop", e); }
		try { net.blackmarket.companion.life.MireGround.stopping(); } catch (Exception e) { BMCompanion.LOG.warn("mire ground failed to stop", e); }
		try {
			if (s.getFunctions().get(STOP).isEmpty()) { BMCompanion.LOG.info("Black Market: the server stops (this pack has no bm:mod/stop)"); return; }
			BMCompanion.LOG.info("Black Market: the server stops - followers out go home (bm:mod/stop, {} players on)", s.getPlayerList().getPlayerCount());
			s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "function bm:mod/stop");
			// (a host sent home is killed - and a killed mob lingers through its death, ticks a stopping server never runs: it
			//  would be saved, dying. Gone now.)
			int n = 0;
			for (ServerLevel l : s.getAllLevels())
				for (Entity e : l.getAllEntities())
					if (e instanceof LivingEntity le && le.isDeadOrDying() && !(e instanceof Player) && e.entityTags().stream().anyMatch(t -> t.startsWith("bm."))) { e.discard(); n++; }
			if (n > 0) BMCompanion.LOG.info("Black Market: {} hosts sent home as the server stopped", n);
		} catch (Exception e) { BMCompanion.LOG.warn("bm:mod/stop failed as the server stopped", e); }
	}

	private Outlive() {}
}
