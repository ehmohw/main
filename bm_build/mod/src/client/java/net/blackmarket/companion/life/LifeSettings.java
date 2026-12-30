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
 *   life.where     bubbles|chat|hotbar|both|off   where what they say is shown (3.5t: one setting for all of it, the pack's lines too)
 *   life.blips     on|off   their voice blips as a line types out
 *   life.chatter   0|1|2    how much they talk on their own (quiet, some, lots) - the server's, sent on joining and on change
 *   life.fetch     on|off   they bring you what drops out of your reach - the server's too
 *   life.motion    on|off   their own movement (looking at things, springs, breathing, gestures)
 */
public final class LifeSettings {
	private LifeSettings() {}

	public enum Where {
		BUBBLES("Speech bubbles", true, false), CHAT("Chat", false, true), HOTBAR("Above the hotbar", false, false), BOTH("Bubbles and chat", true, true), OFF("Nowhere", false, false);
		public final String label; public final boolean bubbles, chat;
		Where(String l, boolean b, boolean c) { label = l; bubbles = b; chat = c; }
	}

	public static Where where = Where.BUBBLES;
	public static boolean blips = true, fetch = true, motion = true, gear = true;
	public static int chatter = 1, pron = 0;                    // (pron: they, he, she - 3.7i)
	/** (PartnersScreen) the pack's order, the order you met them, A to Z */
	public static int partners;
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
		// (before 3.5t: two switches, life.bubbles and life.chat)
		boolean b = !"off".equalsIgnoreCase(p.getProperty("life.bubbles", "on").trim());
		String c = p.getProperty("life.chat", "auto").trim();
		where = b ? (c.equalsIgnoreCase("always") ? Where.BOTH : Where.BUBBLES) : (c.equalsIgnoreCase("never") ? Where.OFF : Where.CHAT);
		try { where = Where.valueOf(p.getProperty("life.where", where.name()).trim().toUpperCase(java.util.Locale.ROOT)); } catch (IllegalArgumentException ignored) {}
		blips = !"off".equalsIgnoreCase(p.getProperty("life.blips", "on").trim());
		fetch = !"off".equalsIgnoreCase(p.getProperty("life.fetch", "on").trim());
		gear = !"off".equalsIgnoreCase(p.getProperty("life.gear", "on").trim());
		motion = !"off".equalsIgnoreCase(p.getProperty("life.motion", "on").trim());
		try { chatter = Math.max(0, Math.min(2, Integer.parseInt(p.getProperty("life.chatter", "1").trim()))); } catch (Exception e) { chatter = 1; }
		try { partners = Math.floorMod(Integer.parseInt(p.getProperty("life.partners", "0").trim()), 3); } catch (Exception e) { partners = 0; }
		pron = switch (p.getProperty("life.pron", "they").trim().toLowerCase(java.util.Locale.ROOT)) { case "he" -> 1; case "she" -> 2; default -> 0; };
	}

	public static void save() {
		try {
			Properties p = load();
			p.setProperty("life.where", where.name().toLowerCase(java.util.Locale.ROOT)); p.remove("life.bubbles"); p.remove("life.chat");
			p.setProperty("life.blips", blips ? "on" : "off");
			p.setProperty("life.fetch", fetch ? "on" : "off");
			p.setProperty("life.gear", gear ? "on" : "off");
			p.setProperty("life.motion", motion ? "on" : "off");
			p.setProperty("life.chatter", Integer.toString(chatter));
			p.setProperty("life.partners", Integer.toString(partners));
			p.setProperty("life.pron", pron == 1 ? "he" : pron == 2 ? "she" : "they");
			Files.createDirectories(cfg().getParent());
			try (Writer w = Files.newBufferedWriter(cfg())) { p.store(w, "Black Market companion"); }
		} catch (Exception ignored) {}
		send();
	}

	public static String calls() { read(); return "They call you: " + (pron == 1 ? "He / Him" : pron == 2 ? "She / Her" : "They / Them"); }

	/** the server's half (chatter, fetching) */
	public static void send() {
		read();
		if (!ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) return;
		CompoundTag t = new CompoundTag();
		t.putString("op", "life_opt");
		t.putInt("fetch", fetch ? 1 : 0);
		t.putInt("chatter", chatter);
		t.putInt("pron", pron); t.putInt("gear", gear ? 1 : 0);
		ClientPlayNetworking.send(new BmPayload.ToServer(t));
	}

}
