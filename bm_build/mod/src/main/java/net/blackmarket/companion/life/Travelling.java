package net.blackmarket.companion.life;

import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.game.ClientboundSoundEntityPacket;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.JukeboxSong;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.5x: THE NEIGHBOR'S TRAVELLING JUKEBOX. The owner: "a special portable jukebox player that can take in any music disc, be added to the rat pack,
 * and be played from there, if you play enough unique music discs for the Neighbor".
 *   EARNED   ten different songs on a jukebox with the Neighbor there (he keeps count): it's his, and then it's yours.
 *   LEARNS   used with a disc in the other hand, it learns the tune; you keep the disc (so nothing's ever stuck in it). What it knows is
 *            yours, not the item's (Bonds.Memo of the Neighbor): lose the thing, and the next one knows them all.
 *   PLAYS    from the player, wherever they walk; everyone within 48 hears it. Once, round and round, or a song at random after each.
 *            Your followers hear it as they do a jukebox: their own theme (Hearts), and a dance when you stand still.
 * The pack only has the item and its place on the Rat Pack (phase302): using it raises bm.pjk, seen here.
 */
public final class Travelling {
	private Travelling() {}

	static final int NEED = 10, OPEN = 99680, STOP = 99681, MODE = 99682, LEARN = 99683, SONG = 99700, LAST = 99799;
	private static final double HEAR = 48;

	private static final class Now { String id = ""; Holder<JukeboxSong> song; int ends, mode; final Set<UUID> heard = new HashSet<>(); }
	private static final Map<UUID, Now> NOW = new HashMap<>();
	private static Now of(ServerPlayer p) { return NOW.computeIfAbsent(p.getUUID(), u -> new Now()); }

	/** the song it's playing for p now ("" for none) */
	static String playing(ServerPlayer p) { Now n = NOW.get(p.getUUID()); return n == null ? "" : n.id; }
	static void stopping() { NOW.clear(); }

	private static Bonds.Memo memo(ServerPlayer p) { return Bonds.of(p.getUUID(), "neighbor"); }

	/** the Neighbor hears a song he hasn't before (Hearts.music): toward his gift */
	static void heard(ServerPlayer p, String id, Life.S him) {
		Bonds.Memo m = memo(p);
		if (!m.songs.add(id)) return;
		Bonds.touch();
		int n = m.songs.size();
		if (m.jukebox) return;
		if (n < NEED) { Speech.note(p, him.f, Component.literal(n + " of " + NEED + " songs").withColor(0xFFB45A)); return; }
		if (!give(p)) return;
		m.jukebox = true;
		Life.sayText(him, "That's ten! Ten songs, neighbor! Here - I made this for the road, but it's got no business being on a road without YOU.", Chatter.Kind.ANSWER);
		Life.face(him.f, him.r, "love", 200); Life.particles(him.f, "minecraft:note", 16);
		if (!Life.busy(him)) Life.gesture(him.f, "dance_pop", 100, -1);
		for (String s : m.songs) if (!m.learned.contains(s)) m.learned.add(s);          // (it knows the ten you played him)
		Hearts.award(p, "jukebox");
	}

	private static boolean give(ServerPlayer p) {
		ItemStack it = ChaosGem.stock("neighbor_jukebox");
		if (it.isEmpty()) return false;
		if (!p.getInventory().add(it)) Life.give(p, it);
		return true;
	}

	static void tick(MinecraftServer s) {
		var used = s.getScoreboard().getObjective("bm.pjk");
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (used != null && ChaosGem.score(s, p, "bm.pjk") >= 1) { ChaosGem.setScore(s, p, "bm.pjk", 0); use(p); }
			Now n = NOW.get(p.getUUID());
			if (n == null || n.id.isEmpty()) continue;
			if (!p.isAlive() || p.isSpectator()) { stop(p); continue; }
			if (Life.now >= n.ends) { next(p, n); continue; }
			// (somebody who walks into earshot hears it from its start: the game can't join a song half-way)
			if (Life.now % 20 == 0 && Life.now < n.ends - 400) for (ServerPlayer o : p.level().players()) if (o != p && o.distanceTo(p) < HEAR && !n.heard.contains(o.getUUID())) send(p, o, n);
		}
	}

	private static void next(ServerPlayer p, Now n) {
		List<String> l = memo(p).learned;
		if (n.mode == 0 || l.isEmpty()) { stop(p); return; }
		String id = n.id;
		if (n.mode == 2 && l.size() > 1) do id = l.get(ThreadLocalRandom.current().nextInt(l.size())); while (id.equals(n.id));
		play(p, id);
	}

	private static Optional<Holder.Reference<JukeboxSong>> song(ServerPlayer p, String id) { return p.level().registryAccess().lookupOrThrow(Registries.JUKEBOX_SONG).get(Identifier.parse(id)); }

	private static void play(ServerPlayer p, String id) {
		var h = song(p, id);
		if (h.isEmpty()) return;
		stop(p);
		Now n = of(p);
		n.id = id; n.song = h.get(); n.ends = Life.now + h.get().value().lengthInTicks() + 20;
		for (ServerPlayer o : ((ServerLevel) p.level()).players()) if (o == p || o.distanceTo(p) < HEAR) send(p, o, n);
		p.sendOverlayMessage(Component.translatable("record.nowPlaying", h.get().value().description()).withColor(0xFFB45A));
	}

	private static void send(ServerPlayer from, ServerPlayer to, Now n) {
		n.heard.add(to.getUUID());
		to.connection.send(new ClientboundSoundEntityPacket(n.song.value().soundEvent(), SoundSource.RECORDS, from, 3.0f, 1.0f, ThreadLocalRandom.current().nextLong()));
	}

	static void stop(ServerPlayer p) {
		Now n = of(p);
		if (n.song != null) for (UUID u : n.heard) { ServerPlayer o = p.level().getServer().getPlayerList().getPlayer(u); if (o != null) o.connection.send(new ClientboundStopSoundPacket(n.song.value().soundEvent().value().location(), SoundSource.RECORDS)); }
		n.id = ""; n.song = null; n.heard.clear();
	}

	/** the disc p's holding (either hand), or null */
	private static String disc(ServerPlayer p) {
		for (ItemStack it : new ItemStack[] { p.getOffhandItem(), p.getMainHandItem() }) {
			var j = it.get(DataComponents.JUKEBOX_PLAYABLE);
			if (j != null) { var k = j.song().unwrapKey(); if (k.isPresent()) return k.get().identifier().toString(); }
		}
		return null;
	}

	private static void use(ServerPlayer p) {
		String d = disc(p);
		if (d != null && !memo(p).learned.contains(d)) { learn(p, d); play(p, d); return; }
		menu(p);
	}

	private static void learn(ServerPlayer p, String d) {
		Bonds.Memo m = memo(p);
		if (m.learned.contains(d) || m.learned.size() >= LAST - SONG) return;
		m.learned.add(d); Bonds.touch();
		Life.at(p, "playsound minecraft:block.note_block.chime player @s ~ ~ ~ 0.8 1.4");
		song(p, d).ifPresent(h -> p.sendSystemMessage(Component.literal("The jukebox has learned ").withColor(0xAAAAAA).append(Component.empty().append(h.value().description()).withColor(0xFFB45A)).append(Component.literal(". (The disc's still yours.)").withColor(0xAAAAAA))));
	}

	/** (Ui) one of its buttons */
	public static boolean action(ServerPlayer p, int c) {
		if (c < OPEN || c > LAST) return false;
		Now n = of(p); List<String> l = memo(p).learned;
		if (c >= SONG && c - SONG < l.size()) play(p, l.get(c - SONG));
		else if (c == STOP) stop(p);
		else if (c == MODE) n.mode = (n.mode + 1) % 3;
		else if (c == LEARN) { String d = disc(p); if (d != null) learn(p, d); }
		menu(p);
		return true;
	}

	private static MutableComponent t(String s, int col) { return Component.literal(s).withStyle(x -> x.withColor(col).withItalic(false)); }
	private static ActionButton btn(Component l, String tip, int code, int w) {
		return new ActionButton(new CommonButtonData(l, tip.isEmpty() ? Optional.empty() : Optional.of(t(tip, 0xAAAAAA)), w), Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + code))));
	}

	/** a song's name, without the shop's: "Black Market - Emma's Theme" is Emma's Theme here */
	private static MutableComponent name(JukeboxSong s, int col) { String n = s.description().getString(); return n.startsWith("Black Market - ") ? t(n.substring(15), col) : Component.empty().append(s.description()).withStyle(x -> x.withColor(col).withItalic(false)); }

	private static void menu(ServerPlayer p) {
		Now n = of(p); List<String> l = memo(p).learned; String d = disc(p);
		List<ActionButton> b = new ArrayList<>();
		b.add(btn(t("■ Stop", n.id.isEmpty() ? 0x888888 : 0xFF8A7A), "", STOP, 150));
		b.add(btn(t("After a song: ", 0xFFFFFF).append(t(switch (n.mode) { case 1 -> "again"; case 2 -> "another"; default -> "stop"; }, 0xFFE066)), "Stop, play it again, or play any other one it knows.", MODE, 150));
		if (d != null && !l.contains(d)) b.add(btn(t("Teach it the disc you're holding", 0x7AFF7A), "It learns the tune. The disc stays yours.", LEARN, 150));
		for (int i = 0; i < l.size(); i++) {
			var h = song(p, l.get(i));
			if (h.isEmpty()) continue;
			boolean on = l.get(i).equals(n.id);
			b.add(btn(on ? t("♪ ", 0xFFE066).append(name(h.get().value(), 0xFFE066)) : name(h.get().value(), 0xFFFFFF), "", SONG + i, 150));
		}
		Component body = l.isEmpty() ? t("It doesn't know any songs yet. Hold a music disc in your other hand and use it: it learns the tune, and you keep the disc.", 0xAAAAAA)
			: t("It knows " + l.size() + (l.size() == 1 ? " song" : " songs") + ". To teach it another, use it with a disc in your other hand.", 0xAAAAAA);
		var common = new CommonDialogData(t("The Travelling Jukebox", 0xFFB45A).withStyle(x -> x.withBold(true)), Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(body, 310)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, b, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}
}
