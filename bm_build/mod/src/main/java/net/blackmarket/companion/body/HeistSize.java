package net.blackmarket.companion.body;

import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.scores.Objective;

import java.util.List;

/**
 * 3.5w: IN A HEIST, EVERYONE FITS THROUGH THE DOOR. The owner: "For heists - ensure large follower's are locked to companion mode (and
 * make sure it doesn't affect the player's selection in the overworld)". Each size toggle is a score of yours that your follower reads
 * every tick (compsize.sync); while you're on a job in the vault (bm.gvp: not the Lounge or the
 * Locker Hall, which are down there too) it's held at the companion's size, and your own choice waits in a tag on you
 * (vanilla, saved with you: a crash or a log-off inside loses nothing) and is put back the moment you're out.
 */
public final class HeistSize {
	private HeistSize() {}

	/** the score, its value for companion size, and whose it is */
	private record Size(String obj, int small, String host) {}
	private static final List<Size> SIZES = List.of(new Size("bm.apcs", 1, "bm.appet"), new Size("bm.omcs", 1, "bm.ompet"), new Size("bm.rwcs", 1, "bm.rwpet"), new Size("bm.hxcs", 1, "bm.hxpet"),
		new Size("bm.gucs", 1, "bm.gqpet"), new Size("bm.lhcs", 1, "bm.lhpet"), new Size("bm.xvsz", 1, "bm.xvpet"), new Size("bm.xbsz", 0, "bm.xbpet"),
		new Size("bm.rqcs", 0, "bm.rypet"), new Size("bm.ttcs", 0, "bm.tlpet"), new Size("bm.tvcs", 0, "bm.twpet"), new Size("bm.xjcs", 1, "bm.xjpet"));
	/** 3.6r (life/Rooms): each size switch, and the value that means companion size */
	public static java.util.Map<String, Integer> small() { java.util.Map<String, Integer> m = new java.util.HashMap<>(); for (Size z : SIZES) m.put(z.obj, z.small); return m; }
	private static final String IN = "bm.hsz";

	public static void tick(ServerPlayer p) {
		boolean in = p.level().dimension().identifier().toString().equals("bm:gutter") && p.entityTags().contains("bm.gvp"), was = p.entityTags().contains(IN);
		if (!in && !was) return;
		MinecraftServer s = p.level().getServer();
		if (!in) {
			p.removeTag(IN);
			for (Size z : SIZES) if (p.removeTag(IN + z.obj.substring(2))) set(s, p, z.obj, 1 - z.small);
			return;
		}
		if (!was) p.addTag(IN);
		boolean shrunk = false;
		for (Size z : SIZES) {
			if (value(s, p, z.obj) == z.small) continue;
			// (as you came in: your choice, kept. Changed in here: only put back)
			if (!was) p.addTag(IN + z.obj.substring(2));
			if (!set(s, p, z.obj, z.small)) continue;
			for (TamableAnimal f : Crew.mine(p, 64)) shrunk |= f.entityTags().contains(z.host);
		}
		if (shrunk) p.sendOverlayMessage(Component.literal("Companion size only in the vault. Your own choice is back when you leave.").withColor(0xC8B0FF));
		// (the giants carry you at full size: not in here)
		if (p.getVehicle() instanceof TamableAnimal f && (f.entityTags().contains("bm.tlpet") || f.entityTags().contains("bm.twpet"))) p.stopRiding();
	}

	private static int value(MinecraftServer s, ServerPlayer p, String o) {
		Objective obj = s.getScoreboard().getObjective(o);
		var i = obj == null ? null : s.getScoreboard().getPlayerScoreInfo(p, obj);
		return i == null ? 0 : i.value();
	}

	private static boolean set(MinecraftServer s, ServerPlayer p, String o, int v) {
		Objective obj = s.getScoreboard().getObjective(o);
		if (obj == null) return false;
		s.getScoreboard().getOrCreatePlayerScore(p, obj).set(v);
		return true;
	}
}
