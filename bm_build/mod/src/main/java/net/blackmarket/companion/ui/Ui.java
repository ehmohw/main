package net.blackmarket.companion.ui;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;

import java.util.UUID;

/** The server end of the mod's screens: a player's screen asks (BmPayload.ToServer), this answers with what it shows. */
public final class Ui {
	private Ui() {}

	/** while the mod runs a datapack function for a player, that function's own menus (the dialog it would reopen) stay unsent */
	static UUID quiet;

	public static boolean quiet(ServerPlayer p) { return p.getUUID().equals(quiet); }

	public static void init() {
		PayloadTypeRegistry.serverboundPlay().register(BmPayload.ToServer.TYPE, BmPayload.ToServer.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(BmPayload.ToClient.TYPE, BmPayload.ToClient.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(BmPayload.ToServer.TYPE, (msg, ctx) -> {
			ServerPlayer p = ctx.player();
			MinecraftServer s = p.level().getServer();
			s.execute(() -> {
				try {
					String op = msg.tag().getStringOr("op", "");
					if (op.startsWith("rp_") && Pack.ready()) Pack.handle(s, p, msg.tag());
				} catch (Exception e) {
					org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: a screen's request failed", e);
				}
			});
		});
	}

	static void send(ServerPlayer p, CompoundTag t) { ServerPlayNetworking.send(p, new BmPayload.ToClient(t)); }

	/** the datapack's functions, as the player (at them), with its menus held back */
	static void run(MinecraftServer s, ServerPlayer p, String... cmds) {
		UUID was = quiet;
		quiet = p.getUUID();
		try {
			var src = s.createCommandSourceStack().withSuppressedOutput();
			for (String c : cmds) s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + c);
		} finally { quiet = was; }
	}
}
