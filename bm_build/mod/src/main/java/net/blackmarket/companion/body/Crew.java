package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.blackmarket.companion.Followers;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.*;

/**
 * 3.2r: YOUR CREW - the owner: "Can you add 1-4? ... Integrate these features intuitively so they don't overlap or ruin
 * pre-existing features." What the mod knows of your followers, for the HUD, and what you can tell them:
 *
 *   THE HUD       every half second, each of your followers near you (64 blocks): who (the datapack's own host tag, crew.json
 *                 from phase125.WHO), health, what it's doing (following, sitting, holding, fighting), your battle mode for it
 *                 (phase292's bm.fmode), its signature move (phase223's bm.kcd1/bm.kcd2: ready, or how long), and a charge
 *                 where it has one (Emma's: bm.emwc in her Wraithfire Form, bm.emc else).
 *   ATTACK        "go for that one" - the mob under your crosshair: every follower of yours near goes for it for 20 seconds,
 *                 whatever its battle mode (an order is an order), until it falls. Wraithfire Emma marks it too, as your own
 *                 blow does (p130/mark1).
 *   HOLD          they stay where they stand - still fighting what comes within 10 blocks of their post, never following or
 *                 teleporting to you - until you press it again, Regroup, or call them. Sitting ones stay sitting (Sit is
 *                 still their own, on their menus and the Partners page).
 *   REGROUP       hold and orders dropped, and everyone back: with your Partner Wheel the wheel's own recall (p179/w/recall:
 *                 the ring round you, its 8 s rest); without it, they come running (or teleport, past 16 blocks).
 *   SPECIAL       a rally: the signature moves of everyone near come off cooldown at once - they use them on the next foe in
 *                 reach (phase223's own triggers). Once every 30 seconds.
 * Nothing here is saved: hold and orders last the session. Without the mod, none of it is there and nothing else changes.
 */
public final class Crew {
	private Crew() {}

	public record Info(String key, String name, int color, List<String[]> charge, String tag, String call, String home) {}

	static final Map<String, Info> BY_TAG = new HashMap<>();
	private static final List<Info> ORDER = new ArrayList<>();
	static final double NEAR = 64;
	static final int FOCUS_T = 20 * 20, RALLY_T = 30 * 20, HOLD_R = 10;

	/** your order: the one to go for, and till when */
	record Focus(UUID who, long until) {}
	static final Map<UUID, Focus> FOCUS = new HashMap<>();
	/** a follower's post, while it holds */
	static final Map<UUID, Vec3> HOLD = new HashMap<>();
	/** (3.2s) whose order each hold is */
	static final Map<UUID, UUID> HOLD_BY = new HashMap<>();
	/**
	 * (3.2s) NEVER A SECOND COPY - a follower can't be held where its chunk unloads: the Partner Wheel (and every "is she out?"
	 * check in the pack) sees only loaded followers, so one left holding in an unloaded chunk reads as gone - called again, a
	 * second copy, and the first back when its chunk loads. So:
	 *   THE LEASH   walk more than LEASH blocks from their post (or change dimension, or log off) and they leave it - to you
	 *               ("Emma left her post to catch up"); LEASH stays well inside the distance the server keeps loaded.
	 *   THE MARK    a held follower carries the tag bm.held (saved with it, so it outlasts a restart or a chunk that unloads
	 *               anyway - an ender pearl, a /tp, a crash). One found loading with the mark and no hold of ours behind it is a
	 *               stray: if its owner already has another of it out, the stray goes (quietly - no faint, no rest); if not,
	 *               the mark comes off and it's a follower like any other (brought to its owner where it can be).
	 */
	static final String HELD = "bm.held";
	static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("bmcompanion");
	static final java.util.Set<UUID> STRAYS = new java.util.HashSet<>();
	static final Map<UUID, Long> RALLIED = new HashMap<>();

	static {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Crew.class.getResourceAsStream("/data/bmcompanion/crew.json")))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			for (JsonElement el : o.getAsJsonArray("crew")) {
				JsonObject e = el.getAsJsonObject();
				int col;
				try { col = Integer.parseInt(e.get("color").getAsString().replace("#", ""), 16); } catch (Exception x) { col = 0xFFFFFF; }
				List<String[]> ch = new ArrayList<>();
				for (JsonElement c : e.getAsJsonArray("charge")) ch.add(new String[]{c.getAsJsonArray().get(0).getAsString(), c.getAsJsonArray().get(1).getAsString()});
				Info in = new Info(e.get("key").getAsString(), e.get("name").getAsString(), col, ch, e.get("tag").getAsString().split(",")[0], e.has("call") ? e.get("call").getAsString() : "", e.has("home") ? e.get("home").getAsString() : "");
				ORDER.add(in);
				BY_TAG.putIfAbsent(e.get("tag").getAsString().split(",")[0], in);          // (3.5x: the Frog's, Donado's and Pearlman's carry the pack's own extra tests: they were never found)
			}
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: no crew data in the jar - no follower HUD", e);
		}
	}

	public static void init() {
		OneOfEach.init();
		ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % 10 == 5) { leash(s); strays(s); joiners(s); hud(s); } });
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, level) -> {
			if (DEBUG && e instanceof TamableAnimal && e.entityTags().contains(HELD)) LOG.info("[crew] load {} held={} at {}", e.getUUID(), HOLD.containsKey(e.getUUID()), e.position());
			if (e instanceof TamableAnimal && e.entityTags().contains(HELD) && !HOLD.containsKey(e.getUUID())) STRAYS.add(e.getUUID());
		});
	}

	/** every follower there is, in the order of the Partner Wheel's register */
	public static java.util.Collection<Info> everyone() { return ORDER; }

	public static Info named(String key) { for (Info i : BY_TAG.values()) if (i.key().equals(key)) return i; return null; }
	public static Info info(Entity e) {
		for (String t : e.entityTags()) { Info i = BY_TAG.get(t); if (i != null) return i; }
		return null;
	}

	/** your followers near you */
	public static List<TamableAnimal> mine(ServerPlayer p, double r) {
		if (!(p.level() instanceof ServerLevel level)) return List.of();
		return level.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(r), f -> Followers.isPackFollower(f) && f.getOwner() == p && info(f) != null);
	}

	static int score(MinecraftServer s, Entity e, String obj) {
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) return Integer.MIN_VALUE;
		ReadOnlyScoreInfo i = s.getScoreboard().getPlayerScoreInfo(e, o);
		return i == null ? Integer.MIN_VALUE : i.value();
	}

	// ================================================================ the HUD's feed
	static void hud(MinecraftServer s) {
		long now = s.overworld().getGameTime();
		FOCUS.values().removeIf(f -> f.until < now);
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) continue;
			ListTag list = new ListTag();
			List<TamableAnimal> fs = new ArrayList<>(mine(p, NEAR));
			fs.sort(Comparator.comparing(f -> info(f).name()));
			Focus foc = FOCUS.get(p.getUUID());
			for (TamableAnimal f : fs) {
				Info i = info(f);
				CompoundTag t = new CompoundTag();
				t.putString("key", i.key()); t.putString("name", i.name()); t.putInt("col", i.color()); t.putInt("id", f.getId());
				t.putFloat("hp", f.getHealth()); t.putFloat("max", f.getMaxHealth());
				int st = f.isOrderedToSit() ? 1 : HOLD.containsKey(f.getUUID()) ? 2 : f.getTarget() != null ? 3 : 0;
				t.putInt("st", st);
				int m = score(s, f, "bm.fmode"); t.putInt("mode", m == Integer.MIN_VALUE ? 0 : m);
				int sp = Integer.MIN_VALUE;                                // (its signature move: the sooner of its two, in ticks; 0 ready)
				for (String o : new String[]{"bm.kcd1", "bm.kcd2"}) { int v = score(s, f, o); if (v != Integer.MIN_VALUE) sp = sp == Integer.MIN_VALUE ? Math.max(0, v) : Math.min(sp, Math.max(0, v)); }
				if (sp != Integer.MIN_VALUE) t.putInt("sp", sp);
				int busy = score(s, f, "bm.ksg"); if (busy != Integer.MIN_VALUE && busy > 0) t.putBoolean("sg", true);
				for (String[] c : i.charge()) {                            // (a charge: the first that counts now)
					if (!c[1].isEmpty() && c[1].startsWith("tag:") && !f.entityTags().contains(c[1].substring(4))) continue;
					int v = score(s, f, c[0]);
					if (v != Integer.MIN_VALUE) { t.putInt("ch", Math.max(0, Math.min(100, v))); break; }
				}
				if (foc != null && f.getTarget() != null && f.getTarget().getUUID().equals(foc.who())) t.putBoolean("ord", true);
				if (net.blackmarket.companion.ui.Dex.hasShiny(s, p, i.key())) t.putBoolean("sh", true);
				net.blackmarket.companion.life.Roster.F rf = net.blackmarket.companion.life.Roster.of(f);
				String bkey = rf != null ? rf.key : i.key();
				var memo = net.blackmarket.companion.life.Bonds.peek(p.getUUID(), bkey);
				{                                                          // (3.5v: every follower has a bond)
					int pts = memo == null ? 0 : memo.pts;
					int hn = score(s, p, "bm.hn_" + i.key());                 // (Queen Ava's honour, ranks I-III: underneath, three digits of 0-5 it lifts together, to 2, 4 and 5 - phase201)
					if (net.blackmarket.companion.Rarity.isElevated(i.key())) t.putInt("hon", net.blackmarket.companion.Rarity.innateTier(i.key())); // (8.3c: Legendaries = Tier IV, Mythicals = Tier V!)
					else if (hn != Integer.MIN_VALUE) { int d = Math.floorMod(hn, 1000); int lo = Math.min(d / 100, Math.min(d / 10 % 10, d % 10)); t.putInt("hon", lo >= 5 ? 3 : lo >= 4 ? 2 : lo >= 2 ? 1 : 0); }
					t.putInt("blv", net.blackmarket.companion.life.Roster.bondLevel(pts));
					t.putInt("bmax", net.blackmarket.companion.life.Roster.bondMaxLevel());
					t.putFloat("bpr", net.blackmarket.companion.life.Roster.bondProgress(pts));
					t.putInt("bpts", pts);
					t.putInt("bnxt", net.blackmarket.companion.life.Roster.bondNext(pts));
				}
				list.add(t);
			}
			CompoundTag msg = new CompoundTag();
			msg.putString("screen", "crew");
			msg.put("f", list);
			if (foc != null) msg.putInt("foc", (int) ((foc.until - now) / 20));
			Long r = RALLIED.get(p.getUUID());
			if (r != null && r > now) msg.putInt("rally", (int) ((r - now + 19) / 20));
			ServerPlayNetworking.send(p, new BmPayload.ToClient(msg));
		}
	}

	// ================================================================ your orders
	public static void command(MinecraftServer s, ServerPlayer p, CompoundTag t) {
		String c = t.getStringOr("c", "");
		List<TamableAnimal> fs = mine(p, NEAR);
		long now = s.overworld().getGameTime();
		switch (c) {
			case "attack" -> {
				Entity e = p.level().getEntity(t.getIntOr("id", -1));
				if (!(e instanceof LivingEntity le) || fs.isEmpty() || le.distanceToSqr(p) > 48 * 48 || !FollowerAI.okFor(p, le)) {
					say(p, fs.isEmpty() ? "None of your followers are near." : "Look at a mob to set them on it.", 0xAAAAAA); return;
				}
				FOCUS.put(p.getUUID(), new Focus(le.getUUID(), now + FOCUS_T));
				for (TamableAnimal f : fs) if (!f.isOrderedToSit() && !f.entityTags().contains("bm.emcar")) f.setTarget(le);
				// (Wraithfire Emma's mark, as your own blow sets it)
				run(s, p, "scoreboard players operation #me bm.pid = @s bm.pid", "execute as " + le.getStringUUID() + " run function bm:p130/mark1");
				if (p.level() instanceof ServerLevel sl)
					sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, le.getX(), le.getY() + le.getBbHeight() + 0.3, le.getZ(), 12, 0.25, 0.15, 0.25, 0.05);
				p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4f, 0.6f);
				say(p, "⚔ Get " + le.getName().getString() + "!", 0xFF7A5A);
			}
			case "hold" -> {
				boolean any = fs.stream().anyMatch(f -> HOLD.containsKey(f.getUUID()));
				if (any) { for (TamableAnimal f : fs) release(f); say(p, "▶ Follow me.", 0x7AD0FF); return; }
				int n = 0;
				for (TamableAnimal f : fs) if (!f.isOrderedToSit()) { hold(f, p); f.getNavigation().stop(); n++; }
				say(p, n == 0 ? "None of your followers are standing near to hold." : "■ Hold here. (Again, or Regroup: follow me.)", 0xFFD060);
			}
			case "regroup" -> {
				FOCUS.remove(p.getUUID());
				for (TamableAnimal f : fs) { release(f); if (f.getTarget() != null) f.setTarget(null); }
				if (p.entityTags().contains("bm.pwc")) { run(s, p, "function bm:p179/w/recall"); return; }
				int n = 0;
				for (TamableAnimal f : fs) {
					if (f.isOrderedToSit()) continue;
					n++;
					if (f.distanceToSqr(p) > 16 * 16) f.tryToTeleportToOwner();
					else f.getNavigation().moveTo(p, 1.3);
				}
				say(p, n == 0 ? "None of your followers are out to regroup." : "↺ Regroup!", 0x9AE87A);
			}
			case "special" -> {
				Long r = RALLIED.get(p.getUUID());
				if (r != null && r > now) { say(p, "Rally again in " + (r - now + 19) / 20 + " s.", 0xAAAAAA); return; }
				int n = 0;
				for (TamableAnimal f : fs) {
					if (f.isOrderedToSit() || f.distanceToSqr(p) > 32 * 32) continue;
					boolean has = false;
					for (String o : new String[]{"bm.kcd1", "bm.kcd2"}) {
						if (score(s, f, o) != Integer.MIN_VALUE) { has = true; run(s, p, "scoreboard players set " + f.getStringUUID() + " " + o + " 0"); }
					}
					if (has) n++;
				}
				if (n == 0) { say(p, "None of your followers near have a signature move.", 0xAAAAAA); return; }
				RALLIED.put(p.getUUID(), now + RALLY_T);
				p.level().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.35f, 1.6f);
				say(p, "✦ Rally! Signature moves ready.", 0xFFE070);
			}
			case "mode" -> {
				int m = Math.max(0, Math.min(2, t.getIntOr("m", 1)));
				Objective obj = s.getScoreboard().getObjective("bm.fmode");
				if (obj == null) return;
				int n = 0;
				s.getScoreboard().getOrCreatePlayerScore(p, obj).set(m);           // (3.6u: yours too - the pack puts your own on every follower each second (fm/push), so the wheel's lasted one)
				for (TamableAnimal f : fs) {
					s.getScoreboard().getOrCreatePlayerScore(f, obj).set(m);
					if (m == 2 && f.getTarget() != null) f.setTarget(null);
					n++;
				}
				String[] names = { "Aggressive", "Neutral", "Passive" };
				int[] cols = { 0xFF6A5A, 0xFFE870, 0x8AD08A };
				if (n == 0) say(p, "None of your followers are near.", 0xAAAAAA);
				else {
					p.level().playSound(null, p.blockPosition(), SoundEvents.UI_BUTTON_CLICK.value(), SoundSource.PLAYERS, 0.35f, m == 0 ? 1.2f : m == 1 ? 1.0f : 0.85f);
					say(p, "Battle mode: " + names[m] + " (" + n + " follower" + (n == 1 ? "" : "s") + ")", cols[m]);
					hud(s);
				}
			}
			case "home_all" -> {
				FOCUS.remove(p.getUUID());
				for (TamableAnimal f : fs) release(f);
				net.blackmarket.companion.life.ChaosGem.dismissAllFor(p);
				net.blackmarket.companion.life.WorldEnd.dismissAllFor(p);
				net.blackmarket.companion.life.CeruleanMaw.dismissAllFor(p);
				net.blackmarket.companion.life.StarMage.dismissAllFor(p);
				net.blackmarket.companion.life.Pipshark.dismissAllFor(p);
				net.blackmarket.companion.life.Chubby.dismissAllFor(p);
				net.blackmarket.companion.life.GentleCreeper.dismissAllFor(p);
		net.blackmarket.companion.life.MythicPack.dismissAllFor(p);
				run(s, p, "function bm:p179/w/sendall", "tag @s remove bm.pwreo");
				hud(s);
			}
			default -> {}
		}
	}

	/** (hold) a follower's post, or null */
	public static Vec3 post(TamableAnimal f) { return HOLD.get(f.getUUID()); }
	/** 3.2s: still carrying a hold's mark, but not held (left behind unloaded, or after a restart): it waits for strays() -
	 *  which looks for a twin first - and no teleport moves it before that (else it could land by you beside its twin) */
	public static boolean stray(TamableAnimal f) {
		if (!f.entityTags().contains(HELD) || HOLD.containsKey(f.getUUID())) return false;
		STRAYS.add(f.getUUID()); return true;
	}
	/** (attack) the one its owner set it on, while the order stands */
	static LivingEntity ordered(ServerPlayer p) {
		Focus foc = FOCUS.get(p.getUUID());
		if (foc == null) return null;
		Entity e = ((ServerLevel) p.level()).getEntity(foc.who());
		if (!(e instanceof LivingEntity le) || !le.isAlive()) { FOCUS.remove(p.getUUID()); return null; }
		return le;
	}
	/** calling a follower (the datapack's own summon) ends its hold */
	public static void release(TamableAnimal f) { HOLD.remove(f.getUUID()); HOLD_BY.remove(f.getUUID()); f.removeTag(HELD); }

	static void hold(TamableAnimal f, ServerPlayer p) { HOLD.put(f.getUUID(), f.position()); HOLD_BY.put(f.getUUID(), p.getUUID()); f.addTag(HELD); pin(f); }

	/** their post's chunk kept loaded while they hold it - a short ticket (the game's own portal one: 15 s), renewed every half
	 *  second: a teleport away (a pearl, a /tp, a warp) can't unload them before the leash brings them along; done, it lapses */
	static void pin(TamableAnimal f) {
		if (f.level() instanceof ServerLevel l) l.getChunkSource().addTicketWithRadius(net.minecraft.server.level.TicketType.PORTAL, f.chunkPosition(), 2);
	}

	static Entity find(MinecraftServer s, UUID u) {
		for (ServerLevel l : s.getAllLevels()) { Entity e = l.getEntity(u); if (e != null) return e; }
		return null;
	}

	/** how far from their post you may go: well inside what the server keeps loaded (and ticking) around you */
	static double leashOf(MinecraftServer s) {
		int ch = Math.min(s.getPlayerList().getViewDistance(), s.getPlayerList().getSimulationDistance());
		return Math.max(24, Math.min(48, (ch - 1) * 16));
	}

	/** (every half second) each hold: still loaded, its owner still near enough - else it ends */
	static void leash(MinecraftServer s) {
		double leash = leashOf(s);
		for (UUID u : new ArrayList<>(HOLD.keySet())) {
			Entity e = find(s, u);
			if (!(e instanceof TamableAnimal f) || !f.isAlive()) {
				// (gone from the loaded world already: its mark stays on it, and STRAYS deals with it when it's back)
				if (DEBUG) LOG.info("[crew] hold {}: not loaded (found {})", u, e);
				HOLD.remove(u); HOLD_BY.remove(u); continue;
			}
			pin(f);
			ServerPlayer p = s.getPlayerList().getPlayer(HOLD_BY.getOrDefault(u, new UUID(0, 0)));
			Vec3 post = HOLD.get(u);
			if (p == null) { release(f); continue; }                     // (logged off: they stand easy where they are)
			if (p.level() != f.level()) {                                  // (another dimension: left behind, still marked - watched as a stray)
				HOLD.remove(u); HOLD_BY.remove(u); STRAYS.add(u); continue;
			}
			if (p.position().distanceTo(post) <= leash) continue;
			release(f);
			f.tryToTeleportToOwner();
			// (3.2t: the game's own hop looks for a free spot round you and can find none - it missed at 56 blocks and at 600 in
			// t434's runs; then they come to your feet, as the pack's own call puts them)
			if (f.distanceToSqr(p) > 16 * 16 && f.level() == p.level()) f.teleportTo(p.getX(), p.getY(), p.getZ());
			if (DEBUG) LOG.info("[crew] leash: {} released, now {} from its owner", u, Math.sqrt(f.distanceToSqr(p)));
			// (3.2t: no room by you to land - left unmarked, so the pack's own rule takes them home or, with Keep up, back to you
			// once you land: marked, they'd have been kept from that, and stood at the old post)
			Info i = info(f);
			say(p, "■ " + (i == null ? f.getName().getString() : i.name()) + " left " + (i == null ? "their" : "the") + " post to catch up with you.", 0xFFD060);
		}
	}

	/** 3.4l: the owner - "followers brought out while the group is on hold do not stay still but begin following". While any
	 *  follower of yours holds a post, one newly out (called, swapped in, back from home: under 5 s in the world) holds too,
	 *  where it arrived. A follower you called again that was already out keeps what it was doing. */
	static void joiners(MinecraftServer s) {
		if (HOLD_BY.isEmpty()) return;
		for (UUID pu : new java.util.HashSet<>(HOLD_BY.values())) {
			ServerPlayer p = s.getPlayerList().getPlayer(pu);
			if (p == null) continue;
			for (TamableAnimal f : mine(p, NEAR)) {
				if (HOLD.containsKey(f.getUUID()) || f.isOrderedToSit() || f.tickCount > 100 || f.isPassenger()) continue;
				hold(f, p); f.getNavigation().stop();
				if (DEBUG) LOG.info("[crew] {} joins the hold at {}", f.getUUID(), f.position());
			}
		}
	}

	/** (every half second) each marked follower loaded with no hold behind it - watched till it's settled: another of it out
	 *  for the same owner, and the stray goes; its owner here in its dimension, and the mark comes off as it rejoins them */
	static void strays(MinecraftServer s) {
		if (STRAYS.isEmpty()) return;
		for (UUID u : new ArrayList<>(STRAYS)) {
			Entity e = find(s, u);
			if (!(e instanceof TamableAnimal f) || !f.isAlive() || HOLD.containsKey(u)) { STRAYS.remove(u); continue; }   // (unloaded again: its load brings it back)
			Info i = info(f);
			var ref = f.getOwnerReference();
			UUID owner = ref == null ? null : ref.getUUID();
			boolean twin = false;
			if (i != null && owner != null) {
				String tag = null;
				for (String t : f.entityTags()) if (BY_TAG.get(t) == i) { tag = t; break; }
				final String kind = tag;
				for (ServerLevel l : s.getAllLevels()) {
					for (Entity o : l.getAllEntities()) {
						if (o == f || !(o instanceof TamableAnimal t) || !t.isAlive() || kind == null || !t.entityTags().contains(kind)) continue;
						var r = t.getOwnerReference();
						if (r != null && owner.equals(r.getUUID())) { twin = true; break; }
					}
					if (twin) break;
				}
			}
			if (DEBUG) LOG.info("[crew] stray {} twin={} owner={}", u, twin, owner);
			if (twin) {
				org.slf4j.LoggerFactory.getLogger("bmcompanion").info("Black Market: a held {} left in an unloaded chunk came back while another is out - removed",
					i.name());
				for (Entity part : f.getIndirectPassengers()) part.discard();
				f.discard();
				STRAYS.remove(u);
				continue;
			}
			ServerPlayer p = owner == null ? null : s.getPlayerList().getPlayer(owner);
			if (owner == null || i == null) { f.removeTag(HELD); STRAYS.remove(u); continue; }       // (not a follower we know: just the mark off)
			if (p == null || p.level() != f.level()) continue;                                         // (waiting: its owner away)
			if (!f.isOrderedToSit()) f.tryToTeleportToOwner();                                         // (sitting: left sitting)
			f.removeTag(HELD); STRAYS.remove(u);
		}
	}

	static void say(ServerPlayer p, String s, int col) {
		p.sendOverlayMessage(Component.literal(s).withStyle(st -> st.withColor(col)));
	}

	static void run(MinecraftServer s, ServerPlayer p, String... cmds) {
		var src = s.createCommandSourceStack().withSuppressedOutput();
		for (String c : cmds) s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + c);
	}

	static BlockPos at(Vec3 v) { return BlockPos.containing(v); }
}
