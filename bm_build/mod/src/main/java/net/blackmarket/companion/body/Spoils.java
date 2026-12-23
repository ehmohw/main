package net.blackmarket.companion.body;

import net.blackmarket.companion.mixin.ItemTargetAccess;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 3.6x: APOPHISS'S CROWN REACHES WHOEVER WON IT. The owner: "2 players playing - neither of us got Apophiss's crown when we defeated him in his ethereal form". The crown was sure only on a player's first win
 * ever (then 15 in 100), and it floats down for some seconds and lies on the den's floor, where it's easily left. Now a winner who hasn't been given one since this was put in is sure of it (GOT), and one still
 * on the floor after ten seconds goes to its winner, wherever they are. If the crown never came down at all (everyone left while it fell, or the server stopped), it's simply given.
 */
public final class Spoils {
	private Spoils() {}

	private static final String GOT = "bm.apcrgot", DUE = "bm.apcrown", WON = "bm.apwin", LIES = "bm.apcrd";
	private static final Map<UUID, Integer> WAIT = new HashMap<>(), LATE = new HashMap<>();

	public static void init() {
		Present.watch(LIES, "bm.apcrf", "bm.apend");
		ServerTickEvents.END_SERVER_TICK.register(Spoils::tick);
	}

	private static void tick(MinecraftServer s) {
		if (s.getTickCount() % 10 != 4) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			// (the pack marks a winner WON as he dies, and looks for anyone DUE 48 ticks later, to make the crown)
			if (p.entityTags().contains(WON) && !p.entityTags().contains(GOT)) p.addTag(DUE);
			// (the rest of the win - the Oath, the mace, the hoard - is given six seconds after he falls, by his own scene: whoever'd left the den by then, and so stopped it, never had it)
			if (!p.entityTags().contains(WON) || !Present.watched("bm.apend").isEmpty()) LATE.remove(p.getUUID());
			else if (LATE.merge(p.getUUID(), 1, Integer::sum) >= 10 && p.isAlive()) {
				LATE.remove(p.getUUID());
				s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), "function bm:p131/reward");
			}
			if (!p.entityTags().contains(DUE)) { WAIT.remove(p.getUUID()); continue; }
			if (!Present.watched("bm.apcrf").isEmpty() || !Present.watched("bm.apend").isEmpty()) { WAIT.remove(p.getUUID()); continue; }
			if (WAIT.merge(p.getUUID(), 1, Integer::sum) < 10 || !p.isAlive()) continue;                 // (five seconds with no crown on its way)
			p.removeTag(DUE); p.addTag(GOT); WAIT.remove(p.getUUID());
			s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER), "loot give @s loot bm:items/apo_true_crown");
			told(p);
		}
		for (Entity e : Present.watched(LIES)) {
			if (!(e instanceof ItemEntity i)) continue;
			UUID who = ((ItemTargetAccess) i).bm$target();
			ServerPlayer p = who == null ? null : s.getPlayerList().getPlayer(who);
			if (p == null) continue;
			p.addTag(GOT);
			if (i.tickCount < 200 || !p.isAlive() || p.isSpectator()) continue;
			ItemStack st = i.getItem().copy();
			i.discard();
			if (!p.getInventory().add(st)) { ItemEntity d = new ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), st); d.setNoPickUpDelay(); d.setTarget(who); p.level().addFreshEntity(d); }
			told(p);
		}
	}

	private static void told(ServerPlayer p) {
		p.sendSystemMessage(Component.literal("Apophiss's True Crown finds its way to you.").withColor(0x3AD06A));
	}
}
