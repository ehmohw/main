package net.blackmarket.companion.life;

import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.nbt.CompoundTag;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/**
 * 3.4a: FOLLOWER LIFE'S SETTINGS, on this computer (config/bmcompanion.properties, beside the crew HUD's). The owner: "the
 * speech blips could get annoying, and so could the chat bubbles. Allow them to be turned on and off individually." So each is
 * its own switch:
 *   life.bubbles   on|off   speech bubbles over their heads
 *   life.blips     on|off   their voice blips as a line types out
 *   life.chat      auto|always|never   their lines in chat too (auto: only when bubbles are off)
 *   life.chatter   0|1|2    how much they talk on their own (quiet, some, lots) - the server's, sent on joining and on change
 *   life.fetch     on|off   they bring you what drops out of your reach - the server's too
 *   life.motion    on|off   their own movement (looking at things, springs, breathing, gestures)
 */
public final class LifeSettings {
	private LifeSettings() {}

	public static boolean bubbles = true, blips = true, fetch = true, motion = true;
	public static String chat = "auto";
	public static int chatter = 1;
	private static boolean read;

	private static Path cfg() { return FabricLoader.getInstance().getConfigDir().resolve("bmcompanion.properties"); }

	private static Properties load() {
		Properties p = new Properties();
		try { if (Files.exists(cfg())) try (Reader r = Files.newBufferedReader(cfg())) { p.load(r); } } catch (Exception ignored) {}
		return p;
	}

	public static void read() {
		if (read) return;
		read = true;
		Properties p = load();
		bubbles = !"off".equalsIgnoreCase(p.getProperty("life.bubbles", "on").trim());
		blips = !"off".equalsIgnoreCase(p.getProperty("life.blips", "on").trim());
		fetch = !"off".equalsIgnoreCase(p.getProperty("life.fetch", "on").trim());
		motion = !"off".equalsIgnoreCase(p.getProperty("life.motion", "on").trim());
		chat = p.getProperty("life.chat", "auto").trim().toLowerCase(java.util.Locale.ROOT);
		if (!chat.equals("always") && !chat.equals("never")) chat = "auto";
		try { chatter = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("life.chatter", "1").trim()))); } catch (Exception e) { chatter = 1; }
	}

	public static void save() {
		try {
			Properties p = load();
			p.setProperty("life.bubbles", bubbles ? "on" : "off");
			p.setProperty("life.blips", blips ? "on" : "off");
			p.setProperty("life.fetch", fetch ? "on" : "off");
			p.setProperty("life.motion", motion ? "on" : "off");
			p.setProperty("life.chat", chat);
			p.setProperty("life.chatter", Integer.toString(chatter));
			Files.createDirectories(cfg().getParent());
			try (Writer w = Files.newBufferedWriter(cfg())) { p.store(w, "Black Market companion"); }
		} catch (Exception ignored) {}
		send();
	}

	/** the server's half (chatter, fetching) */
	public static void send() {
		read();
		if (!ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) return;
		CompoundTag t = new CompoundTag();
		t.putString("op", "life_opt");
		t.putInt("fetch", fetch ? 1 : 0);
		t.putInt("chatter", chatter);
		ClientPlayNetworking.send(new BmPayload.ToServer(t));
	}

	/** do lines go in chat? */
	public static boolean inChat() { read(); return chat.equals("always") || (chat.equals("auto") && !bubbles); }
}
