package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.4a: FOLLOWER LIFE - the server's half (the client's, life/ClientLife and life/Anim, is how they move and how they're heard).
 * For the roster's followers (the prominent ones: phase299), out with their owner:
 *   REACTIONS     thunder, you hurt, you nearly dead, a big kill, the rain coming on, the cold, a jukebox playing near (they
 *                 dance), you going to bed (they settle by you, and say good morning) - each in their own words and ways.
 *   IDLE LIFE     standing about with you (8 s still, no fight): they wander a little, sit on stairs and slabs, nap in the sun,
 *                 say what's on their minds - and play out little scenes together, two or three of them (life/Scenes).
 *   PETTING       sneak + right-click one with an empty hand: it leans in, its own way. With something in hand: a GIFT - its
 *                 favourite, something it likes, something it hates, or (food or flowers) something it's polite about.
 *   EMOTES        the Partner Wheel's emote ring (wave, cheer, dance, sit with me, come here): they answer.
 *   BOND          time, pets, gifts and fights grow your bond (life/Bonds) - and they remember: the day you met, your
 *                 favourite place together, their favourite gift.
 *   FETCHING      what drops in a fight or a dig, out of your reach, one of them brings you (not what you throw away).
 * Every line goes through Speech (a bubble and blips on a modded client, chat on a vanilla one); every move is a gesture the
 * client plays on the follower's own bones ({screen:"lifeg"}); every face is the pack's own (bm.fxe / bm.fxt, phase95).
 */
public final class Life {
	private Life() {}

	static final int RATE = 5;                     // (ticks between thinks)
	static final double NEAR = 48;

	/** one follower's life */
	static final class S {
		final TamableAnimal f; Roster.F r; ServerPlayer owner; boolean said;
		int lastSay = -10000, lookId = -1, lookUntil, flags, sentFlags = -1, sentLook = -2;
		String act = "";                           // ("", "wander", "seat", "nap", "bednap", "dance", "bed", "fetch", "scene", "sitwith", "come")
		int actUntil; int begun;
		Vec3 moveTo; Entity moveToE; double moveDist = 1.2, speed = 0.8; boolean arrived;
		ItemEntity fetching; ItemStack carried = ItemStack.EMPTY; int carriedAt;
		Scenes.Run scene;
		int lastGesture, stage;
		int gestureEnds;                           // (3.6e)
		int rising, risen, already;                // (waking: sat up, stretched and off the bed by then; it's lying there already, as it's first seen)
		int exert;                                 // (jumping jacks, push-ups: till then, nothing smaller cuts in)
		net.minecraft.world.entity.decoration.Cushion cushion;   // (the cushion its idle seat is on, or headed for)
		BlockPos bedPos;                                         // (3.5p: the bed HEAD block it's headed to / sleeping on at night)
		String seatKind = "";                                    // (3.5p: "cushion", "slab", "stair", or "ground" — so lines match!)
		int lying;                                               // (3.5t: 0 up, 1 flat on its back, 2 curled or dozing where it sits - a state, not a gesture)
		Vec3 laidAt, riseAt; float laidYaw; int noSleepUntil, flown = -1000, quirk, quirks;
		float holdYaw, holdNow; int holdTill; double nest = Double.NaN;       // (nest: curled up on something that high)
		//                               // (busy with something: the way it's turned, till then)
		String sat = ""; int satAt, satEnds, heldAt; float satYaw; Vec3 root;                     // (a sitting move of SitPose's, and since when: Seat has its skirt follow it)   // [skirts]
		String later = ""; int laterFor;                         // (told to sit while it's still walking over: once it's there)   // [skirts]
		float seatYaw; boolean edge;                                            // (its seat's got an edge its legs hang over)
		int sitSince = -1;                                       // (when it was told to sit: a cushion only for a sit that holds)
		int hummingUntil, singingUntil, lastSawOwner = -10000;                 // (4.1g/4.2f: Emma humming & Gem/Emma singing lock)
		S(TamableAnimal f) { this.f = f; }
	}

	/** one owner's */
	static final class P {
		Vec3 lastPos = Vec3.ZERO; int idleSince, lastHurtSay = -10000, lastLowSay = -10000, lastColdSay = -10000, lastChatter, lastScene = -10000, nextScene = -1,
			lastThunder = -10000, lastDance = -10000, lastEmote = -10000, wokeAt = -1,
			lastCampfire = -10000, lastBiomeSay = -10000, lastClutch = -10000, lastCushionBond = -10000,
			lastFishSay = -10000, lastOreSay = -10000, lastSnackSay = -10000, lastCreeperWarn = -10000,
			lastChefSnack = -10000, lastLightQuirk = -10000, lastTreasureQuirk = -10000;
		boolean wasRaining, wasLow, sleeping, jukebox, cold, wasFishing;
		String lastPlace = "";
		final java.util.Set<Integer> seen = new java.util.HashSet<>();
		boolean fetch = true, gear = true; int chatter = 1, pron = 0;    // (the player's own settings: fetching on, chatter 0 quiet / 1 some / 2 lots)
		final Map<String, Integer> sceneAt = new HashMap<>();
		long day = -1;
		Vec3 spot; int spotSince;                  // (3.5v: about where you've been a while)
	}

	static final Map<TamableAnimal, S> STATES = new WeakHashMap<>();
	static final Map<UUID, P> PLAYERS = new HashMap<>();
	static final List<ItemStack> SPILL = new ArrayList<>();
	static MinecraftServer server;
	static int now;

	/** The server stopping (Outlive, from StopMixin - Fabric's SERVER_STOPPING never fires on the 26.4 server): every life
	 *  animation let go, the bonds saved. */
	public static void stopping() {
		Barefoot.stopping();   // [feet]
		HeroArts.stopping();
		LegendChatter.stopping();
		Heirlooms.stopping(); Museum.stopping(); Vistas.stopping(); Mounts.stopping(); Shadows.stopping(); Ferro.stopping(); Elites.stopping(); OwnElite.stopping(); Snare.stopping(); Thrones.stopping(); AxiomPlus.stopping(); CakeWear.stopping(); Duel.stopping(); Hunters.stopping(); AxiomFire.stopping(); Watchers.stopping(); OwnShadow.stopping(); Dragging.stopping(); Smudge.stopping(); Axiom.stopping(); Steve.stopping(); Pocket.stopping(); HeroFlight.stopping(); AxiomFight.stopping(); Newcomers.stopping(); Buddies.stopping(); Fiddle.stopping(); Brew.stopping(); Match.stopping(); ShinyCharm.stopping(); LegendQuests.stopping(); net.blackmarket.companion.body.Ufos.stopping();
		Seat.stopping();   // [skirts]
		GemSongs.stopping(); GemDraw.stopping(); MetagrossForge.stopping(); Essences.stopping(); Collectors.stopping();
		Arms.save();
		Boats.stopping();
		Dreams.stopping(); Pranks.stopping(); Town.stopping();
		Eyewear.stopping(); Accessories.stopping(); Latch.stopping(); Unwell.stopping(); Bedroll.stopping(); Forms.stopping(); Blasts.stopping(); Handover.stopping(); Away.stopping(); Bits.stopping(); Heard.save(); Chatter.stopping(); Sights.stopping(); Hearts.stopping(); Travelling.stopping(); Pearlman.stopping(); Dangers.stopping(); Gear.stopping(); Perils.stopping(); Opinions.stopping(); Homecoming.stopping(); Doubles.stopping(); Wardrobe.stopping(); Doings.stopping(); Dress.stopping(); Outdoors.stopping(); Haunts.stopping(); Trance.stopping(); Chase.stopping(); Temper.stopping(); Modes.stopping(); Squabbles.stopping(); for (S st : STATES.values()) { drop(st); if (st.lying != 0) up(st); } HomeLife.stopping(server); Bonds.save(); }

	public static void init() {
		Eyewear.clicks();
		Accessories.clicks();
		net.blackmarket.companion.gear.Treads.init();
		Chase.init();
		Offerings.init(); Radiance.init(); GemSongs.init();
		MetagrossForge.init();
		Heirlooms.init();
		Brew.initClick();
		HomeWear.initClick();
		Arms.initClick();
		Tidy.initClick();
		RoomManager.init();
		Barefoot.clicks();   // [feet]
		Pearlman.init();
		Dangers.init();
		Temper.init();
		Modes.init();
		Squabbles.init();
		Opinions.init();
		Homecoming.init();
		Wardrobe.init();
		Fits.init();
		Doings.init();
		Dress.init();
		Tastes.init();
		Rooms.init();
		Forms.init();
		ServerLifecycleEvents.SERVER_STARTED.register(s -> { server = s; Roster.load(s); Bonds.load(s); Heard.load(s); Rooms.load(s); Arms.load(s); });
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> { Roster.load(s); for (ServerPlayer p : s.getPlayerList().getPlayers()) sendRoster(p); });
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> s.execute(() -> sendRoster(h.getPlayer())));
		// (a client whose channel registers after it joined gets it then)
		net.fabricmc.fabric.api.networking.v1.ClientboundPlayChannelEvents.REGISTER.register((h, sender, s, channels) -> {
			if (channels.contains(BmPayload.ToClient.TYPE.id())) s.execute(() -> sendRoster(h.getPlayer()));
		});
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			now = s.getTickCount();
			if (Roster.ready()) try { Eyewear.tick(); if (now % 20 == 7) { Pajamas.tick(); Outfits.tick(); Fits.tick(); } Accessories.tick(); Latch.tick(); Unwell.tick(); Bedroll.tick(); Props.loose(); Away.fly(); Chatter.tick(); Mouths.tick(); Travelling.tick(s); Pearlman.tick(s); Modes.tick(s); Chase.tick(s); Trance.tick(s); Rooms.tick(s); GemSongs.tick(); GemDraw.tick(); MetagrossForge.tick(); for (ServerPlayer q : s.getPlayerList().getPlayers()) Squabbles.tick(q); } catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("mouths", e); }
			for (ServerPlayer q : s.getPlayerList().getPlayers()) net.blackmarket.companion.gear.Treads.tickFast(q);
		if (now % 10 == 0) for (ServerPlayer q : s.getPlayerList().getPlayers()) net.blackmarket.companion.gear.Treads.tick(q);
			if (now % RATE == 0 && Roster.ready()) try { tick(s); } catch (Exception e) { org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("follower life", e); }
			if (now % 6000 == 0) { Bonds.save(); Heard.save(); }
		});
		Reactions.init();
		Hearts.init();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(s -> Quips.tick());       // (3.6y: whose words they were)
		Touch.init(); OwnShadow.init(); Ferro.init(); Shadows.init(); Duel.init(); Felt.init(); AxiomFire.init(); Elites.init(); OwnElite.init(); Dragging.init();
		EmmaAxe.init();
		GearCombos.init();
		Barefoot.init();   // [feet]
		Essences.init();
		Wards.init();
		DreadChains.init();
		BuildMode.init();
		ShinyCharm.init();
		LegendQuests.init();
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Pranks::load);
		net.blackmarket.companion.body.Present.watch("bm.apend"); net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> Shadows.load(e));
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(sv -> { if (Roster.ready()) { Pranks.run(); Radiance.run(); Cosmos.run(); Mending.run(); AxiomPlus.sweep(); Shadows.sweep(sv); Pocket.run(); GameFight.run(); Heiress.run(); Duel.tick(sv); Wards.tick(sv); Shadows.tick(sv); Elites.tick(sv); OwnElite.tick(sv); Hunters.tick(sv); AxiomFire.tick(); Watchers.tick(sv); OwnShadow.tick(sv); KeepUp.tick(sv); Ferro.tick(sv); Dragging.tick(sv); BuildMode.tick(sv); ShinyCharm.tick(sv); LegendQuests.tick(sv); RexVariants.tick(sv); HeroFlight.run(); try { Duo.run(); Zoomies.run(); Outside.run(); Concert.run(); Museum.run(sv); Steve.run(); Heirlooms.tick(sv); Smudge.run(); Axiom.run(); HeroArts.run(sv); Buddies.run(); Baking.saved(); Lounge.run(); Care.run(); Band.play(); Holidays.run(); Nights.run(); Tricks.run(); Trimmings.run(); Decor.doors(); Quiet.doors(sv); for (ServerPlayer q : sv.getPlayerList().getPlayers()) March.run(q); } catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the household", x); } } });
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents.SERVER_STARTED.register(Town::load);
		ServerTickEvents.END_SERVER_TICK.register(sv -> { if (Roster.ready() && now % 20 == 7) try { Town.tick(sv); Quiet.tick(sv); Brew.tick(sv); Match.tick(sv); Newcomers.tick(sv); if (now % 40 < 20) { Nightfall.tick(sv); Concert.tick(sv); } for (ServerPlayer q : sv.getPlayerList().getPlayers()) Zoomies.tick(q); } catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the household", x); } });
		ServerTickEvents.END_SERVER_TICK.register(sv -> { if (Roster.ready() && now % 20 == 13) try { Headroom.tick(); Outdoors.tide(sv); Dreams.tick(); Pranks.tick(sv); } catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: headroom", x); } });
	}

	/** the client's half of the roster (bodies, bones, voices) */
	static void sendRoster(ServerPlayer p) {
		if (!Roster.ready() || !ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) return;
		CompoundTag t = new CompoundTag();
		t.putString("screen", "liferoster");
		t.putString("j", Roster.forClient);
		ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
	}

	public static P player(ServerPlayer p) { return PLAYERS.computeIfAbsent(p.getUUID(), u -> new P()); }

	/** a roster follower's life, if it is one (and owned) */
	static S state(TamableAnimal f) {
		S s = STATES.get(f);
		if (s == null) {
			Roster.F r = Roster.of(f);
			if (r == null) return null;
			s = new S(f); s.r = r;
			STATES.put(f, s);
		}
		return s;
	}

	private static final Map<UUID, List<S>> CREW_CACHE = new HashMap<>();
	private static final Map<UUID, Integer> CREW_AT = new HashMap<>();

	/** the roster followers out with p (near them, theirs) — 4.1e: cached 10 ticks to avoid 20Hz chunk entity scans */
	static List<S> crew(ServerPlayer p) {
		List<S> cached = CREW_CACHE.get(p.getUUID());
		Integer at = CREW_AT.get(p.getUUID());
		if (cached != null && at != null && now - at < 10 && now >= at) {
			List<S> live = new ArrayList<>(cached.size());
			for (S s : cached) if (s.f.isAlive() && !s.f.isRemoved() && s.f.level() == p.level() && s.f.getOwner() == p) live.add(s);
			return live;
		}
		List<S> out = new ArrayList<>();
		if (!(p.level() instanceof ServerLevel level)) return out;
		for (TamableAnimal f : level.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(NEAR), Followers::isPackFollower)) {
			if (f.getOwner() != p || !f.isAlive()) continue;
			S s = state(f);
			if (s != null) { s.owner = p; out.add(s); }
		}
		CREW_CACHE.put(p.getUUID(), out);
		CREW_AT.put(p.getUUID(), now);
		return out;
	}

	static void tick(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			P pp = player(p);
			List<S> crew = crew(p);
			if (p.position().distanceToSqr(pp.lastPos) > 0.8 * 0.8 || p.isSprinting() || p.isFallFlying()) { pp.idleSince = now; pp.lastPos = p.position(); }
			boolean fight = p.tickCount - p.getLastHurtByMobTimestamp() < 100 || p.tickCount - p.getLastHurtMobTimestamp() < 100;
			for (S st : crew) if (st.f.getTarget() != null) fight = true;
			for (S st : crew) think(st, p, pp, crew, fight);
			if (!crew.isEmpty()) {
				Reactions.tick(p, pp, crew, fight);
				Idle.tick(p, pp, crew, fight);
				Fetch.tick(p, pp, crew, fight);
				Memory.tick(p, pp, crew);
				EmmaAxe.tick(p, pp, crew, fight);
				GearCombos.tick(p, pp, crew, fight);
				Moments.tick(p, pp, crew, fight);
				Boats.tick(p, crew, fight);
				Sights.tick(p, pp, crew, fight);
				Hearts.tick(p, pp, crew, fight);
				if (now % 10 == 0) Team.tick(p, crew, fight);
			}
			Outdoors.run(p, fight);
			Sights.night(p);
			if (net.blackmarket.companion.Perf.every(now, 10, 5)) { boolean war = p.tickCount - p.getLastHurtByMobTimestamp() < 100 || p.tickCount - p.getLastHurtMobTimestamp() < 100; Blasts.tick(p); Away.tick(p, war); Bits.tick(p, war); }
			// 8.2g: Stagger once-per-second subsystems across 4 buckets (ticks 2, 6, 10, 14) to eliminate Tick-0 spikes; reverts to tick 0 if /bmcompanion perf off.
			if (net.blackmarket.companion.Perf.every(now, 20, 2)) {
				net.blackmarket.companion.body.HeistSize.tick(p);
				if (p.level() instanceof ServerLevel here && !pp.sleeping) { Shadows.look(here.getServer(), p); Elites.look(here.getServer(), p); Hunters.look(here.getServer(), p); Dangers.tick(here, p, crew, fight); Perils.tick(p); }
			}
			if (net.blackmarket.companion.Perf.every(now, 20, 6)) {
				if (p.level() instanceof ServerLevel here && !pp.sleeping) { Dress.tick(p, crew, fight); Wardrobe.tick(p, crew, fight); Forms.tick(here, p, crew, fight); Gear.tick(here, p, crew, fight); Ensemble.tick(p, crew); }
			}
			if (net.blackmarket.companion.Perf.every(now, 20, 10)) {
				if (p.level() instanceof ServerLevel here && !pp.sleeping) { Quirks.tick(p, crew, fight); Outdoors.tick(here, p, pp, crew, fight); Haunts.tick(here, p, pp, crew, fight); Vistas.tick(here, p, pp, crew, fight); Opinions.tick(here, p, fight); LegendChatter.tick(p, crew, fight); }
			}
			if (net.blackmarket.companion.Perf.every(now, 20, 14)) {
				if (p.level() instanceof ServerLevel here && !pp.sleeping) { Rooms.abroad(p, crew, fight); Homecoming.tick(here, p, crew, fight); Doubles.tick(here, p, crew, fight); Doings.tick(p, crew, fight); Temper.tick(here, p, fight); }
			}
			Scenes.tick(p, pp, crew, fight);                   // (with none of them left near, a scene still ends - and its props go)
			states(p);
		}
		if (net.blackmarket.companion.Perf.every(now, 20, 18)) HomeLife.tick(s);               // (3.5o: Living Base Hangout Mode for Item Frame home followers)
		Props.sweep(s);
		// (a follower gone - fainted, sent home, unloaded - drops what it carried where it was; 4.1e: capture field wear/footwear before removal so it arrives home wearing exact field clothes!)
		STATES.entrySet().removeIf(e -> {
			S st = e.getValue();
			if (e.getKey().isRemoved() || !e.getKey().isAlive()) {
				if (!e.getKey().entityTags().contains(Rooms.PET) && e.getKey().getOwnerReference() != null) {
					String ow = e.getKey().getOwnerReference().getUUID().toString();
					HomeWear.captureDismiss(ow, st.r.key, e.getKey());
					Footwear.captureDismiss(ow, st.r.key, e.getKey());
				}
				drop(st); return true;
			}
			return false;
		});
	}

	/** the follower's own state, each think: its flags for the client, its activity ending on time */
	static void think(S st, ServerPlayer p, P pp, List<S> crew, boolean fight) {
		TamableAnimal f = st.f;
		int fl = 0;
		if (f.isOrderedToSit() || f.isInSittingPose()) fl |= 1;
		if (f.isPassenger()) fl |= 2;
		if (st.lying != 0 || st.act.equals("bed") || f.entityTags().contains("bm.cdl")) fl |= 4;
		if (f.getTarget() != null) fl |= 8;
		if (f.isInWater()) fl |= 16;
		if (f.isNoAi() || f.entityTags().contains("bm.lfh")) fl |= 32;
		if (hovering(f)) fl |= 64;
		if (st.lying != 0) fl |= st.lying == 1 ? 128 : 256;
		if (now < st.already) fl |= 512;
		if (st.edge && st.act.equals("seat") && st.stage >= 1 && !STILL_LEGS.contains(st.r.key)) fl |= 1024;                           // (its legs are over the edge of something: Lounge)
		if (Moments.holdingUmbrella(f)) fl |= 2048;                                                 // (holds 3D umbrella upright)
		if (Moments.holdingLantern(f)) fl |= 4096;                                                  // (holds 3D handheld lantern)
		if (Moments.umbrellaLeft(f)) fl |= 8192;                                                    // (4.1k: umbrella held in left hand arml)
		if (Moments.lanternLeft(f)) fl |= 16384;                                                    // (4.1k: lantern held in left hand arml)
		boolean sittingNow = (fl & 1) != 0;
		if (sittingNow && (st.flags & 1) == 0 && !Cushions.seated(st)) {
			// (3.5j: cancel any leftover standalone gesture like Touch.pet's "lean" the instant a follower sits!)
			gesture(f, "stop", 0, -1);
		}
		st.flags = fl;
		// Watchdog: never leave bm.lfz stuck on a free walking follower (causes frozen-leg gliding!)
		if (f.entityTags().contains("bm.lfz") && st.lying == 0 && !Trance.active(f) && !Footwear.swapping(f) && !Barefoot.posed(f) && !FootSpa.active(f) && !minds(st.act) && now >= st.exert) {
			f.removeTag("bm.lfz");
		}
		if (!st.later.isEmpty() && st.moveTo == null) { String g = st.later; st.later = ""; if (!st.act.isEmpty()) gesture(f, g, st.laterFor, -1); }   // [skirts]
		if (f.getTarget() != null) { st.lookId = f.getTarget().getId(); st.lookUntil = now + 20; }
		else if (st.lookUntil < now) st.lookId = -1;
		if (!fight && st.act.isEmpty() && st.scene == null && st.moveTo == null && !busy(st) && (st.lookId < 0 || st.lookId == p.getId()) && f.getTarget() == null) faceUp(f, p);
		Cushions.order(st, crew);
		if (!st.act.isEmpty() && (fight || (st.scene != null ? held(st) && st.cushion == null : busy(st) && !Cushions.seated(st)) || (st.actUntil > 0 && now > st.actUntil))) {
			if (st.scene != null) { Scenes.Run r = st.scene; st.scene = null; r.abort(st.r.key + (fight ? ": a fight" : busy(st) ? ": busy (sit " + f.isOrderedToSit() + ", ride " + f.isPassenger() + ", noai " + f.isNoAi() + ", post " + (Crew.post(f) != null) + ", cdl " + f.entityTags().contains("bm.cdl") + ")" : ": out of time")); }
			end(st);
		}
	}

	/** 3.6n: you're overhead (flying, or up on something): it turns round to where you are, and its head goes back (the client's Anim.above) */
	private static void faceUp(TamableAnimal f, ServerPlayer p) {
		double dx = p.getX() - f.getX(), dz = p.getZ() - f.getZ();
		if (p.isSpectator() || p.getY() < f.getY() + 0.8 || dx * dx + dz * dz < 1.5 * 1.5 || f.distanceTo(p) > 40 || !f.getNavigation().isDone()) return;
		float off = net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - f.getYRot());
		if (Math.abs(off) < 30) return;
		float y = f.getYRot() + Math.clamp(off, -18, 18);
		f.setYRot(y); f.setYBodyRot(y); f.setYHeadRot(y);
	}

	/** it can't do anything of its own now: sitting by your order, riding, held at a post, in the pack's own moment */
	/** somebody's up on it. (Never isVehicle(): the box you click on rides it too, so it was "carrying somebody" all day long, and never changed its clothes or its shoes out of doors) */
	public static boolean carrying(Entity f) { for (Entity q : f.getPassengers()) if (q instanceof net.minecraft.world.entity.LivingEntity && !(q instanceof net.minecraft.world.entity.decoration.ArmorStand)) return true; return false; }
	static boolean busy(S st) {
		TamableAnimal f = st.f;
		return f.isNoAi() || held(st);
	}

	/** (4.4, the owner: "Some followers playfully kick their feet when sitting on a block, though it doesn't suit their personality (such as Democratus, Leo, etc)") */
	static final java.util.Set<String> STILL_LEGS = java.util.Set.of("leo", "demo", "ashur", "sovereign", "apo", "omega", "kw", "vexis", "keeper", "cecil", "lightbringer", "bones", "dennis", "tul", "pearlq", "ratking", "chef", "count", "emerson", "aristo", "axiom");

	static boolean hovering(TamableAnimal f) {
		if (server == null || f.entityTags().contains(Rooms.PET) && !Soar.up(f)) return false;      // (at home she's on her feet)
		Objective eme = server.getScoreboard().getObjective("bm.eme");
		if (eme == null) return false;
		var info = server.getScoreboard().getPlayerScoreInfo(f, eme);
		return info != null && info.value() >= 1;
	}

	/** 3.4b: busy for good (sat by you, riding, posted, cuddled) - not just the pack posing it for a moment (NoAI: its own idle
	 *  moves, an arrival, a hug), which a scene waits out rather than ends */
	static boolean held(S st) {
		TamableAnimal f = st.f;
		return f.isOrderedToSit() || f.isPassenger() || Crew.post(f) != null || f.entityTags().contains("bm.cdl")
			|| f.entityTags().contains("bm.lfh");
	}

	/** (/bmcompanion town) */
	public static String town(ServerPlayer p, String what) { return what.equals("after") ? "after: " + Team.now(p) : Town.now(p, what); }
	public static final List<String> TOWN = Town.THINGS;
	/** (/bmcompanion town quirks: everybody's next one, now) */
	public static int quirks(ServerPlayer p) { int n = 0; for (S st : crew(p)) if (Quirks.show(st)) n++; return n; }
	/** (/bmcompanion prank) */
	public static int prank(ServerPlayer p, String kind) { return kind.equals("even") ? Pranks.due(p) : Pranks.now(p, kind) ? 1 : 0; }
	/** (body/FollowerAI) it isn't stuck: it's sat down with its legs out, or is where a moment of its own has it */
	/** (FollowOwnerGoalMixin) */
	public static boolean still(TamableAnimal f) {
		S st = STATES.get(f);
		return st != null && (st.lying != 0 || Footwear.swapping(f) || Trance.active(f) || Barefoot.posed(f));
	}
	public static boolean settled(TamableAnimal f) {
		S st = STATES.get(f);
		if (st == null) return false;
		if (Barefoot.posed(f)) return true;   // [feet]
		if (Axiom.aloft(f) || HeroFlight.on(f)) return true;
		return !st.sat.isEmpty() && now < st.satEnds || st.lying != 0 || st.moveTo == null && (st.act.equals("shore") || st.act.equals("drift") || st.act.equals("duo") || st.act.equals("zoom") || st.act.equals("lounge") || st.act.equals("haunt") || st.act.equals("dance"));
	}
	static boolean free(S st) { return now >= st.rising && st.act.isEmpty() && !st.f.entityTags().contains(Trance.TAG) && !busy(st) && st.f.getTarget() == null; }

	/** stop what it's doing (its gesture too) */
	static void end(S st) {
		if (st.act.equals("prank") && Boolean.getBoolean("bmcompanion.debug") && Pranks.in(st)) net.blackmarket.companion.BMCompanion.LOG.info("PRANK CUT {} (sit {}, ride {}, post {}, tags {}) by {}", st.r.key, st.f.isOrderedToSit(), st.f.isPassenger(), Crew.post(st.f) != null, st.f.entityTags(), StackWalker.getInstance().walk(w -> w.skip(1).limit(4).map(x -> x.getFileName().replace(".java", "") + ":" + x.getLineNumber()).toList()));
		if (st.act.equals("fetch") || st.act.equals("playfetch")) drop(st);
		if (st.scene != null) { Scenes.Run r = st.scene; st.scene = null; r.abort(st.r.key + " stopped (" + (st.act.isEmpty() ? "-" : st.act) + ")"); }
		boolean woke = st.lying != 0;
		if (woke) up(st);
		boolean held = !woke && (st.act.equals("seat") || st.act.equals("nap") || st.act.equals("bednap") || st.act.equals("dance") || st.act.equals("bed") || st.act.equals("sitwith") || st.act.equals("shore") || st.act.equals("haunt") || st.act.equals("shoes"));   // [feet] was: boolean held = st.act.equals("seat") || st.act.equals("nap") || st.act.equals("bednap") || st.act.equals("dance") || st.act.equals("bed") || st.act.equals("sitwith") || st.act.equals("shore") || st.act.equals("haunt");
		if (st.cushion != null) {                       // (up off its cushion)
			var cu = st.cushion; st.cushion = null;
			if (st.stage >= 1 || st.f.getVehicle() == cu) { st.f.setOrderedToSit(false); st.f.setInSittingPose(false); Cushions.off(st.f); }   // (its sit was ours - even if the cushion's gone)
		}
		st.bedPos = null; st.seatKind = ""; st.later = "";   // [skirts]
		if (minds(st.act) && st.lying == 0 && now >= st.exert && !st.f.entityTags().contains(Trance.TAG) && !Barefoot.posed(st.f) && !Footwear.swapping(st.f) && !FootSpa.active(st.f)) st.f.removeTag("bm.lfz");      // (3.6e: the pack's own fidgets are held off a dancer, as off a sleeper)
		st.act = ""; st.actUntil = 0; st.fetching = null; st.moveTo = null; st.moveToE = null; st.arrived = false;
		if (held) gesture(st.f, "stop", 0, -1);
	}

	/** 3.5t: LYING DOWN IS A STATE. It was a gesture like a nod, so the next nod, look or fidget - the pack's own idle moves among
	 *  them - stood the sleeper straight up on the bed. While st.lying is set the client holds it down whatever else it's told
	 *  (flags 128 / 256), no gesture or mood is sent, and the pack's fidgets pass it by (the tag bm.lfz: predicates life/still, fid/roll). */
	static void lie(S st, int how) {
		gesture(st.f, "stop", 0, -1);
		st.sat = ""; st.satEnds = 0;
		Seat.restore(st.f);
		Barefoot.stopPosing(st.f);
		st.lying = how; st.laidAt = st.f.position(); st.laidYaw = st.f.getYRot();
		st.moveTo = null; st.moveToE = null; st.f.getNavigation().stop();
		st.f.addTag("bm.lfz");
		bare(st, true);
		face(st.f, st.r, "asleep", 24000);                                       // (3.7f: eyes shut, not half shut)
		tell = Math.max(tell, now + 2);                                          // (and down it goes, not in half a second)
	}

	private static void loosen(S st) {
		st.exert = 0;
		if (st.lying != 0 || st.act.equals("dance") || st.f.entityTags().contains(Trance.TAG)) return;
		if (Barefoot.posed(st.f)) return;   // [feet]
		if (!Trance.active(st.f) && !Barefoot.posed(st.f) && !Footwear.swapping(st.f) && !FootSpa.active(st.f)) st.f.removeTag("bm.lfz");
	}
	static final java.util.Set<String> WORKOUT = java.util.Set.of("jacks", "pushup", "zombie", "star"), POSE = java.util.Set.of("read", "sip", "pray"), SMALL = java.util.Set.of("nod", "shake", "tilt", "wave", "hop", "spin", "cheer", "laugh", "flinch", "point", "shrug", "stretch", "yawn", "scratch", "lookup", "headdown", "clap", "wiggle", "lean", "twirl", "scribble", "sniff", "shiver");

	/** 3.7f (body/Glue, before a tick's movement is sent): a sleeper brushed against slid as much as a block off its bed, and stayed there. It stays where it lay down */
	public static void worn(ServerLevel level) { Props.worn(level); }
	public static void holdSleepers() {
		Barefoot.hold();   // [feet]
		Care.hold(); Lounge.still();
		for (S st : STATES.values()) pin(st);
		for (S st : STATES.values()) {
			if (steady(st)) { if (st.f.level().getServer() != null && st.heldAt != now) { st.heldAt = now; float d = net.minecraft.util.Mth.wrapDegrees(st.holdYaw - st.holdNow); st.holdNow += Math.max(-16, Math.min(16, d)); } st.f.setYRot(st.holdNow); st.f.setYBodyRot(st.holdNow); st.f.setYHeadRot(st.holdNow); }
			if (st.exert > 0 && now >= st.exert) loosen(st);
			if (now < st.hummingUntil && (st.lying != 0 || st.f.getTarget() != null || st.f.hurtTime > 0 || st.f.isRemoved())) stopHum(st);
			// 4.1g: Gate Emma's cutesy jump-and-wave greeting to seeing her owner for the first time in a while (3+ min apart)
			if (now % 20 == 0 && st.r.key.equals("emma") && !st.f.entityTags().contains(Rooms.PET) && st.owner != null && st.owner.level() == st.f.level() && !st.owner.isSpectator()) {
				double d2 = st.f.distanceToSqr(st.owner);
				if (d2 < 8 * 8 && st.lastSawOwner > 0 && now - st.lastSawOwner > 3600 && free(st) && st.lying == 0) emmaGreet(st.f, st.owner);
				if (d2 < 16 * 16) st.lastSawOwner = now;
			}
			// (the owner: "Right-clicking a sleeping follower on a bed just has them slide off whilst they sleep still, instead of keeping them on the bed until they wake up and move": let go of as soon as it was woken, it was pushed off by whoever stood by. Till it's on its feet, it stays)
			if (st.lying == 0 && now < st.rising && st.riseAt != null && !st.f.isRemoved() && !st.f.isPassenger() && st.f.position().distanceToSqr(st.riseAt) < 4) {
				st.f.setPos(st.riseAt.x, Math.max(st.f.getY(), st.riseAt.y), st.riseAt.z); st.f.setDeltaMovement(0, Math.min(0, st.f.getDeltaMovement().y), 0); st.f.setYRot(st.laidYaw); st.f.setYBodyRot(st.laidYaw); st.f.setYHeadRot(st.laidYaw);
			}
			if (st.lying == 0 || st.laidAt == null || st.f.isRemoved() || st.f.isPassenger()) continue;
			if (now % 20 == 0) face(st.f, st.r, "asleep", 24000);             // (their own "good night" opened their eyes again)
			double x = st.f.getX() - st.laidAt.x, z = st.f.getZ() - st.laidAt.z, d = x * x + z * z;
			if (!Double.isNaN(st.nest) && d < 1) st.f.setPos(st.laidAt.x, st.nest, st.laidAt.z);
			else if (d > 1e-6 && d < 1) st.f.setPos(st.laidAt.x, st.f.getY(), st.laidAt.z);
			if (d >= 1 && d < 2.5 * 2.5) st.f.setPos(st.laidAt.x, st.f.getY(), st.laidAt.z);
			if (d < 2.5 * 2.5) { st.f.setDeltaMovement(0, Math.min(0, st.f.getDeltaMovement().y), 0); st.f.setYRot(st.laidYaw); st.f.setYBodyRot(st.laidYaw); st.f.setYHeadRot(st.laidYaw); }
		}
	}

	/**
	 * The owner: "I'm noticing followers often rotate a lot whilst performing tasks such as doing dishes... instead of staying focused. Maybe cause they're trying to face me?" They were: the pack turns whoever's standing about to its owner, or its stand, and what they were at turned
	 * them back, once a second. Busy with something, it's turned to that, and nothing else turns it (nor its head to you: the flag 4). It comes round to it over a few ticks
	 */
	static void hold(S st, float yaw, int ticks) {
		if (!steady(st)) { var b = Seat.part(st.f, "body"); st.holdNow = b != null ? b.getYRot() : st.f.yBodyRot; }
		st.holdYaw = yaw; st.holdTill = now + ticks;
	}
	static void letGo(S st) { st.holdTill = 0; }
	/** asleep, sat down, holding a pose or busy with something: it's not going anywhere, whatever wants it to */
	static boolean rooted(S st) { return !st.f.isRemoved() && !st.f.isPassenger() && !st.f.entityTags().contains("bm.emcar") && !HeroArts.isBusy(st.f.getUUID()) && st.f.getTarget() == null && (st.lying != 0 || !st.sat.isEmpty() && now < st.satEnds - SitPose.UP || Care.on(st) || Lounge.on(st) || Barefoot.posed(st.f) || Footwear.swapping(st.f) || FootSpa.active(st.f) || Trance.active(st.f) || st.f.isInSittingPose() && st.moveTo == null || steady(st) && st.moveTo == null); }
	/**
	 * The owner: "I've seen followers gliding around whilst sleeping and doing other things, often sliding without even walking". Whatever it was (following a stand nobody sees, a shove from somebody going by, a push from the pack), it all came to this: something moved a body that wasn't
	 * walking. So it's put back, before anybody's told it moved. Only a jump of more than a couple of blocks is meant (it's been fetched, or put somewhere)
	 */
	private static void pin(S st) {
		if (!rooted(st)) { st.root = null; return; }
		Vec3 at = st.lying != 0 && st.laidAt != null ? st.laidAt : Care.spot(st) != null ? Care.spot(st) : st.root, is = st.f.position();
		if (at == null || at.distanceToSqr(is) > 2.5 * 2.5) { st.root = is; return; }
		st.root = at;
		double dx = at.x - is.x, dz = at.z - is.z, d = Math.sqrt(dx * dx + dz * dz);
		if (d < 1e-4) return;
		// (Care's last couple of inches are its own: hold)
		if (Care.spot(st) != null && st.lying == 0) return;
		st.f.setPos(at.x, st.f.getY(), at.z);
		if (!st.f.getNavigation().isDone()) st.f.getNavigation().stop();
		st.f.setDeltaMovement(0, Math.min(0, st.f.getDeltaMovement().y), 0);
	}
	static boolean steady(S st) { return now < st.holdTill && st.lying == 0 && !st.f.isPassenger() && !st.f.isRemoved() && st.f.getTarget() == null; }

	/** (body/Glue, once a body's parts are where the pack wants them) a sleeper lies the way it lay down: the pack goes on turning it to its owner, right across the bed */
	public static void straighten(net.minecraft.server.level.ServerLevel l, TamableAnimal f, List<? extends Entity> parts) {
		S st = STATES.get(f);
		if (st == null) return;
		Float want = st.lying != 0 || now < st.rising ? (Float) st.laidYaw : !st.sat.isEmpty() && now < st.satEnds ? (Float) st.satYaw : steady(st) ? (Float) st.holdNow : null;      // (nor does one who's sitting turn round on the spot, skirt and all, as you walk about)
		if (Barefoot.facing(f) instanceof Float y) want = y;   // [feet]
		if (want == null) return;
		Float off = null;
		for (Entity e : parts) if ("body".equals(Roster.role(st.r, e)) && !e.isRemoved()) { off = net.minecraft.util.Mth.wrapDegrees(want - e.getYRot()); break; }
		if (off == null || Math.abs(off) < 0.5f) return;
		double a = Math.toRadians(off), cos = Math.cos(a), sin = Math.sin(a), hx = f.getX(), hz = f.getZ();
		for (Entity e : parts) {
			if (e.isRemoved() || e.level() != l || e.isPassenger()) continue;
			double x = e.getX() - hx, z = e.getZ() - hz;
			e.teleportTo(l, hx + cos * x - sin * z, e.getY(), hz + sin * x + cos * z, java.util.Set.of(), e.getYRot() + off, e.getXRot(), true);
		}
	}

	/** (Cecil's staff is drawn on the arm: asleep, it wears an arm without one - bare_art.py) */
	private static void bare(S st, boolean on) {
		if (!st.r.key.equals("cecil")) return;
		var b = net.blackmarket.companion.body.Bodies.of(st.f);
		if (b == null) return;
		for (var d : b.parts) if ("arm".equals(Roster.role(st.r, d)) && d instanceof net.minecraft.world.entity.Display.ItemDisplay i) {
			var acc = (net.blackmarket.companion.mixin.ItemDisplayAccess) i;
			ItemStack it = acc.bm$item().copy();
			var id = it.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
			if (id == null || id.getPath().startsWith("bare_") == on || !id.getPath().contains("cec2_arm")) continue;
			it.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, id.withPath(on ? "bare_" + id.getPath() : id.getPath().substring(5)));
			acc.bm$set(it);
		}
	}

	/** how long it takes to get out of bed (Anim.WAKE is the same) */
	static final int RISE = 52;
	static void up(S st) {
		// (the owner: "if I summon a sleeping follower in their room, they shouldn't snap up. There should be a proper wake up animation played": the client has it sit up, stretch, and get to its feet; nothing hurries it, but a fight)
		st.rising = st.lying == 1 && st.f.getTarget() == null ? now + RISE : 0;
		tell = Math.max(tell, now + 2);
		st.riseAt = st.laidAt;
		st.lying = 0; st.laidAt = null; st.nest = Double.NaN; bare(st, false);
		if (!Trance.active(st.f) && !Barefoot.posed(st.f) && !Footwear.swapping(st.f) && !FootSpa.active(st.f)) st.f.removeTag("bm.lfz");
		face(st.f, st.r, "sleepy", 10);
		if (st.rising > now) {
			Duo.later(RISE + 4, () -> {
				if (st.f.isRemoved() || st.lying != 0 || st.f.getTarget() != null || busy(st)) return;
				face(st.f, st.r, "sleepy", 58);
				gesture(st.f, "yawn", 58, -1);
			});
		}
	}

	/** it's in the middle of that: the pack's own fidgets (NoAI, and tagged bm.lfh: "busy", which ended whatever it was at) pass it by. At home ("room") it's often at nothing, and what it does there sees to it itself */
	static boolean minds(String act) { return !act.isEmpty() && !act.equals("room"); }
	static void begin(S st, String act, int ticks) { if (Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("ACT {} {} {} (was {})", st.r.key, act, ticks, st.act); if (minds(act)) st.f.addTag("bm.lfz"); st.stage = 0; st.act = act; st.begun = now; st.actUntil = ticks > 0 ? now + ticks : 0; st.arrived = false; }

	static void go(S st, Vec3 to, double dist, double speed) { st.moveTo = to; st.moveToE = null; st.moveDist = dist; st.speed = speed; st.arrived = false; }

	static void go(S st, Entity to, double dist, double speed) { st.moveToE = to; st.moveTo = to.position(); st.moveDist = dist; st.speed = speed; st.arrived = false; }

	/** what's carried goes back on the ground (a fetch cut short) */
	static void drop(S st) {
		if (st.carried.isEmpty()) return;
		ItemStack it = st.carried; st.carried = ItemStack.EMPTY;
		if (st.f.level() instanceof ServerLevel level && !st.f.isRemoved()) {
			ItemEntity e = new ItemEntity(level, st.f.getX(), st.f.getY() + 0.3, st.f.getZ(), it);
			e.setDefaultPickUpDelay();
			level.addFreshEntity(e);
		} else if (st.owner != null && !st.owner.isRemoved()) {
			if (!st.owner.getInventory().add(it)) give(st.owner, it);
		}
		carry(st.f, ItemStack.EMPTY);
	}

	// ------------------------------------------------------------------------------------------------ to the clients

	/** the flags and look targets of the roster followers near p, when they've changed */
	static final Map<UUID, String> SENT = new HashMap<>();
	/** (till then, every tick: somebody's just turned up asleep) */
	static int tell = -1;
	static void states(ServerPlayer p) {
		if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE) || now % 10 != 0 && now > tell) return;
		ListTag l = new ListTag();
		StringBuilder key = new StringBuilder();
		for (S st : STATES.values()) {
			if (st.f.level() != p.level() || st.f.distanceToSqr(p) > NEAR * NEAR) continue;
			CompoundTag c = new CompoundTag();
			c.putInt("a", st.f.getId()); c.putInt("s", st.flags); c.putInt("l", st.lookId); c.putString("k", st.r.key);
			l.add(c);
			key.append(st.f.getId()).append(':').append(st.flags).append(':').append(st.lookId).append(';');
		}
		String k = key.toString();
		if (k.equals(SENT.get(p.getUUID()))) return;
		SENT.put(p.getUUID(), k);
		CompoundTag t = new CompoundTag();
		t.putString("screen", "life");
		t.put("f", l);
		ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
	}

	/** 4.2f: Lock a performer (Gem of Creativity, Gem of Chaos, or Emma) into an uninterruptible musical performance. */
	static void startSinging(Entity e, int ticks) {
		if (e == null || e.isRemoved() || ticks <= 0) return;
		if (e instanceof TamableAnimal f && STATES.get(f) instanceof S st) {
			st.singingUntil = now + ticks;
			st.hummingUntil = 0;
			face(f, st.r, "happy", ticks);
		}
	}
	static boolean isSinging(Entity e) {
		return e instanceof TamableAnimal f && STATES.get(f) instanceof S st && now < st.singingUntil;
	}
	/** 4.1g: Start Emma's humming state (happy expression + gentle sway, synced so Chatter won't talk over it). */
	static void startHum(S st, int ticks) {
		if (st == null || st.f == null || st.f.isRemoved() || now < st.singingUntil) return;
		st.hummingUntil = now + ticks;
		face(st.f, st.r, "happy", ticks);
		if (!busy(st) && st.lying == 0) gesture(st.f, "dance_sway", ticks, -1);
	}
	/** 4.1g: Stop Emma's humming immediately when interrupted (player pets/feeds/interacts, another follower talks to her, combat, or sleep). */
	static void stopHum(S st) {
		if (st == null || st.f == null || now < st.singingUntil || now >= st.hummingUntil) return;
		st.hummingUntil = 0;
		if (!st.f.isRemoved() && st.f.level() instanceof ServerLevel lv) {
			if (!busy(st) && st.lying == 0 && now < st.gestureEnds) gesture(st.f, "stop", 0, -1);
			var t = new CompoundTag();
			t.putString("screen", "humstop"); t.putInt("a", st.f.getId());
			for (ServerPlayer p : lv.players()) {
				if (p.distanceTo(st.f) < NEAR && net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(p, net.blackmarket.companion.net.BmPayload.ToClient.TYPE))
					net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new net.blackmarket.companion.net.BmPayload.ToClient(t));
			}
		}
	}
	static void stopHum(Entity e) { if (e instanceof TamableAnimal f && STATES.get(f) instanceof S st) stopHum(st); }
	/** 4.1g: Trigger Emma's cutesy jump-and-wave greeting (fid1) when seeing the player for the first time in a while. */
	static void emmaGreet(TamableAnimal f, ServerPlayer p) {
		if (f == null || f.isRemoved() || !f.isAlive() || f.isInSittingPose() || f.entityTags().contains("bm.lfh") || f.entityTags().contains("bm.lfz") || hovering(f)) return;
		if (p != null) {
			float yaw = Care.toward(f.position(), p.position());
			f.setYRot(yaw); f.setYBodyRot(yaw); f.setYHeadRot(yaw);
		}
		f.addTag("bm.emgreet");
		at(f, "execute at @s run function bm:life/emma/fidget");
	}

	/** a move the follower makes on its own bones (the client's Anim): wave, nod, cheer, sit, nap ... ("stop": back to normal) */
	public static void gesture(Entity host, String g, int ticks, int other) {
		if (host.level().getServer() == null) return;
		if (host instanceof TamableAnimal sh && Footwear.swapping(sh) && !g.startsWith("shoes/") && !g.startsWith("sits/") && !g.startsWith("hide:") && !g.startsWith("show:")) return;                 // (7.4, the owner: "shoe change, with nothing interrupting it except battle". Its own are all "shoes/")
		if (Duel.joy(g) && host instanceof TamableAnimal jy && jy.getOwner() instanceof ServerPlayer jp && !host.entityTags().contains(Rooms.PET) && jp.level() == host.level() && jp.distanceTo(host) < 40 && !Duel.safe(jp)) return;       // (6.9: not while you're surrounded)
		if (host instanceof TamableAnimal sg && STATES.get(sg) instanceof S ss && now < ss.singingUntil && !g.equals("dance_sway") && !g.equals("cheer") && !g.startsWith("hide:") && !g.startsWith("show:")) return;      // (4.2f: never interrupt a song performance with idle gestures!)
		if (host instanceof TamableAnimal sl && STATES.get(sl) instanceof S z && (z.lying != 0 || now < z.rising) && !g.startsWith("hide:") && !g.startsWith("show:")) return;      // (asleep, or only just up)
		if (host instanceof TamableAnimal tr && Trance.active(tr) && !g.equals("zombie") && !g.equals("shake") && !g.equals("tilt") && !g.startsWith("hide:") && !g.startsWith("show:")) return;
		// (the owner: "A follower doing exercise seems to interrupt themselves with idle animations at times": a nod, a wave, a hop; and the pack's own fidgets, which the tag keeps off it)
		if (host instanceof TamableAnimal w && STATES.get(w) instanceof S x) {
			// (and, the owner: "ensure activities ... actually play out and don't get randomly interrupted": a book, a cup, a dance at home)
			if (WORKOUT.contains(g) || ticks >= 100 && x.act.equals("room") && (POSE.contains(g) || g.startsWith("dance") || g.equals(Reactions.BALLET))) { x.exert = now + ticks; w.addTag("bm.lfz"); }
			else if (g.equals("stop")) x.exert = Math.min(x.exert, now);
			else if (now < x.exert && !SitPose.is(g) && !g.startsWith("hide:") && !g.startsWith("show:")) { if (!SMALL.contains(g)) x.exert = now; else return; }
		}
		if (Seat.keeps(host, g)) return;   // [skirts]
		g = Seat.gesture(host, g, ticks);   // [skirts]
		if (g == null) return;   // [skirts]
		CompoundTag t = new CompoundTag();
		t.putString("screen", "lifeg");
		t.putInt("a", host.getId()); t.putString("g", g); t.putInt("t", ticks); t.putInt("o", other);
		for (ServerPlayer p : host.level().getServer().getPlayerList().getPlayers())
			if (p.level() == host.level() && p.distanceTo(host) < NEAR && ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE))
				ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
		S st = host instanceof TamableAnimal ta ? STATES.get(ta) : null;
		Seat.sent(st, g, ticks);   // [skirts]
		if (st != null) {
			st.lastGesture = now;
			st.gestureEnds = g.startsWith("dance") && ticks > 600 ? 0 : now + Math.max(2, ticks) + 6;      // (3.6e: when it's over - a dance it broke into goes on then)
		}
	}

	/** what it carries in its mouth or hands, for the client to draw (empty: nothing) */
	static void carry(Entity host, ItemStack it) {
		if (host.level().getServer() == null) return;
		CompoundTag t = new CompoundTag();
		t.putString("screen", "lifec");
		t.putInt("a", host.getId());
		t.putString("i", it.isEmpty() ? "" : BuiltInRegistries.ITEM.getKey(it.getItem()).toString());
		var model = it.isEmpty() ? null : it.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
		if (model != null) t.putString("m", model.toString());   // (the pack's items are vanilla bases with their own model)
		for (ServerPlayer p : host.level().getServer().getPlayerList().getPlayers())
			if (p.level() == host.level() && p.distanceTo(host) < NEAR && ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE))
				ServerPlayNetworking.send(p, new BmPayload.ToClient(t));
	}

	/** one of the pack's faces, by mood (its nearest expression), for ticks */
	static final Map<String, String[]> MOODS = new HashMap<>(Map.of(
		"happy", new String[] { "happy", "grin", "smile", "wink", "proud" },
		"surprised", new String[] { "surprised", "alert", "tsk", "shock" },
		"sad", new String[] { "sad", "hurt" },
		"sleepy", new String[] { "sleepy", "tired", "blink" },
		"angry", new String[] { "angry", "serious", "huff", "hiss" },
		"blush", new String[] { "blush", "happy", "wink" },
		"love", new String[] { "blush", "happy", "wink" }, "asleep", new String[] { "blink", "sleepy" }));
	static { MOODS.put("panic", new String[] { "panic", "shock", "surprised", "alert", "worried" }); MOODS.put("shock", new String[] { "shock", "surprised", "alert" }); MOODS.put("worried", new String[] { "worried", "sad", "hurt" }); }
	public static void face(Entity host, Roster.F r, String mood, int ticks) {
		if (r.exprs.isEmpty() || host.level().getServer() == null) return;
		if (!mood.equals("sleepy") && !mood.equals("asleep") && host instanceof TamableAnimal sl && STATES.get(sl) instanceof S z && z.lying != 0) return;
		if (host instanceof TamableAnimal tr && Trance.active(tr)) return;                                                                                                          // (mid-trance: keep spiral eyes uninterrupted)
		int idx = -1;
		for (String m : MOODS.getOrDefault(mood, new String[] { mood })) { idx = r.exprs.indexOf(m); if (idx >= 0) break; }
		if (idx < 0) return;
		var sb = host.level().getServer().getScoreboard();
		Objective e = sb.getObjective("bm.fxe"), t = sb.getObjective("bm.fxt");
		if (e == null || t == null) return;
		sb.getOrCreatePlayerScore(host, e).set(idx + 1);
		sb.getOrCreatePlayerScore(host, t).set(ticks);
		Mouths.hold(host, ticks);
	}

	private static final float[] GEM_NOTES = { 0.89f, 1.0f, 1.12f, 1.26f, 1.5f, 1.68f, 1.89f };
	static void gemChirp(S st) {
		if (!"gem".equals(st.r.key)) return;
		float p = GEM_NOTES[ThreadLocalRandom.current().nextInt(GEM_NOTES.length)];
		at(st.f, String.format(java.util.Locale.ROOT, "playsound minecraft:block.note_block.bit neutral @a[distance=..18] ~ ~ ~ 0.7 %.2f", p));
	}

	/** a line of its own, for a moment - if it's the moment for one (Chatter) */
	static boolean say(S st, String moment, Map<String, String> fill, boolean must) {
		Chatter.Kind kind = Chatter.of(moment, must);
		if (!must && now - st.lastSay < 80 || !Chatter.open(st.owner, kind)) return false;
		Map<String, String> f = new HashMap<>();
		java.util.Set<String> active = new java.util.HashSet<>();
		active.add(st.r.key);
		if (st.owner != null) {
			f.put("you", st.owner.getName().getString());
			if (Bonds.of(st.owner.getUUID(), st.r.key).lastFedDay == st.f.level().getDefaultClockTime() / 24000L) f.put("fed", "");
			for (S mate : crew(st.owner)) active.add(mate.r.key);
			if (ChaosGem.isOut(st.owner)) active.add("chaos");
		}
		if (fill != null) f.putAll(fill);
		String line = Speech.pick(st.r, moment, f, active);
		return line != null && sayText(st, line, kind);
	}

	static boolean sayText(S st, String text, Chatter.Kind kind) {
		if (!Speech.say(st.f, st.r, text, st.owner, kind)) return false;
		st.lastSay = now;
		gemChirp(st);
		return true;
	}

	/** a command at the follower (particles, sounds), as the server, quietly */
	static void at(Entity e, String cmd) {
		MinecraftServer s = e.level().getServer();
		if (s == null || !(e.level() instanceof ServerLevel level)) return;
		var src = s.createCommandSourceStack().withSuppressedOutput().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.OWNER)
			.withLevel(level).withPosition(e.position()).withEntity(e);
		boolean was = speaking; speaking = true;
		try { s.getCommands().performPrefixedCommand(src, cmd); } catch (Exception ignored) {} finally { speaking = was; }
	}
	/** (it's the mod's own moment: mixin/ParticleHushMixin) */
	public static boolean speaking;

	static void particles(Entity e, String particle, int n) {
		double h = e.getBbHeight() + 0.3;
		at(e, String.format(java.util.Locale.ROOT, "particle %s ~ ~%.2f ~ 0.3 0.25 0.3 0.02 %d", particle, h, n));
	}

	/** onto the ground at p's feet (their inventory full) */
	static void give(ServerPlayer p, ItemStack it) {
		ItemEntity e = new ItemEntity(p.level(), p.getX(), p.getY() + 0.2, p.getZ(), it);
		e.setNoPickUpDelay();
		p.level().addFreshEntity(e);
	}

	static S pick(List<S> l) { return l.isEmpty() ? null : l.get(ThreadLocalRandom.current().nextInt(l.size())); }

	static boolean chance(double p) { return ThreadLocalRandom.current().nextDouble() < p; }

	// ------------------------------------------------------------------------------------------------ walking about

	/** where life sends it: a goal of the follower's own (FollowerAI puts it in, before following you) */
	/** (3.4f) STAY - in a scene, once everyone's on their spot: with nowhere the scene sends it, it holds its spot (never
	 *  wandering back to you mid-line) */
	public static final class Stay extends Goal {
		final TamableAnimal f;
		public Stay(TamableAnimal f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
		@Override public boolean canUse() {
			S st = STATES.get(f);
			if (st == null || f.getTarget() != null || f.getOwner() == null || f.distanceToSqr(f.getOwner()) >= 16 * 16) return false;
			if (st.act.equals("pose") && st.moveTo == null) return true;
			if (Barefoot.posed(f)) return true;   // [feet]
			if (getting(st)) return true;
			if (st.lying != 0 || now < st.rising || st.act.equals("seat") && st.stage >= 1 && st.moveTo == null) return true;
			return st.scene != null && st.scene.gathered && !st.scene.done && st.moveTo == null;
		}
		@Override public boolean canContinueToUse() { return canUse(); }
		@Override public void start() { f.getNavigation().stop(); }
		@Override public void tick() { if (!f.getNavigation().isDone()) f.getNavigation().stop(); }
	}

	/** the owner: "fix Emma's wonky movement after putting up her shoes. She slides across the room backwards?": still getting up off the floor, and facing as she sat, she'd already set off. Up first, and then away */
	static boolean getting(S st) {
		if (st.sat.isEmpty() || now >= st.satEnds + 2) return false;                              // [skirts]
		if (Barefoot.posed(st.f)) return true;   // [feet]
		if (st.sat.startsWith("sits/rise")) return now < st.satEnds - 6;
		if (st.moveTo != null && st.satEnds - now > SitPose.UP) gesture(st.f, "stop", 0, -1);   // [skirts]
		return st.satEnds - now <= SitPose.UP;                                                    // [skirts]
	}

	public static final class Walk extends Goal {
		final TamableAnimal f;
		/** somebody in the way: how far it's come lately (looked at every so often), and which way round it's going, for how much longer */
		private Vec3 mark; private int looks, aside, side = 1;
		public Walk(TamableAnimal f) { this.f = f; setFlags(EnumSet.of(Flag.MOVE)); }
		S st() { return STATES.get(f); }
		/** (every other tick, as goals go, its last steps were a step and a stop) */
		@Override public boolean requiresUpdateEveryTick() { return true; }
		@Override public boolean canUse() {
			S st = st();
			return st != null && st.moveTo != null && now >= st.rising && !getting(st) && !busy(st) && f.getTarget() == null && f.getOwner() != null && f.distanceToSqr(f.getOwner()) < 24 * 24;
		}
		@Override public boolean canContinueToUse() { return canUse(); }
		@Override public void tick() {
			S st = st();
			if (st == null || st.moveTo == null) return;
			// (4.5: sat, that is, till the end of it. What it sat like is remembered after it's got up, and every walk it set out on after that was called off)
			if (!st.sat.isEmpty() && now < st.satEnds || Footwear.swapping(f) || Barefoot.posed(f)) { st.moveTo = null; st.moveToE = null; f.getNavigation().stop(); return; }
			if (steady(st) && st.moveDist > 0) letGo(st);                                         // (off somewhere: it faces where it's going)
			if (st.moveToE != null) {
				if (!st.moveToE.isAlive() || st.moveToE.isRemoved()) { st.moveTo = null; st.moveToE = null; return; }
				st.moveTo = st.moveToE.position();
			}
			if (f.position().distanceToSqr(st.moveTo) <= st.moveDist * st.moveDist) {
				st.arrived = true; st.moveTo = null; f.getNavigation().stop();
				if (st.moveToE != null) f.getLookControl().setLookAt(st.moveToE, 30, 30);
				st.moveToE = null;
				return;
			}
			double fx = f.getX() - st.moveTo.x, fz = f.getZ() - st.moveTo.z;
			// (whoever's standing in its way, you or one of them, pushes back just as hard as it walks: a path knows nothing of people, and it stood there treading the floor till it gave up, and did the dishes from where it was. So it goes round)
			if (++looks >= 14) { if (mark != null && f.position().distanceToSqr(mark) < 0.2 * 0.2 && fx * fx + fz * fz > 0.7 * 0.7) { side = -side; aside = 14; } mark = f.position(); looks = 0; }
			if (aside > 0 && !f.entityTags().contains("bm.lfz")) {
				aside--;
				var pa = f.getNavigation().getPath(); Vec3 to = pa != null && !pa.isDone() ? Vec3.atBottomCenterOf(pa.getNextNodePos()) : st.moveTo, way = to.subtract(f.position()).multiply(1, 0, 1);
				if (way.lengthSqr() < 0.04) way = st.moveTo.subtract(f.position()).multiply(1, 0, 1);
				way = way.normalize(); Vec3 by = new Vec3(-way.z * side, 0, way.x * side);
				if (!f.level().noBlockCollision(f, f.getBoundingBox().move(by.scale(0.5)))) { side = -side; by = by.scale(-1); }
				if (f.level().noBlockCollision(f, f.getBoundingBox().move(by.scale(0.3)))) f.setDeltaMovement(f.getDeltaMovement().add(by.scale(0.085)));
			}
			if (st.moveDist < 0.6 && fx * fx + fz * fz < 2.2 * 2.2 && Math.abs(f.getY() - st.moveTo.y) < 1.1 && Headroom.way(f, st.moveTo)) {   // (3.4f: a spot to stand on exactly -
				f.getNavigation().stop();                                                                          //  the last steps straight there; a
				// (a spot it's to hold: gently, the last of the way, and still once it's there - it ran on past, and hopped up on the shelf)
				double off = fx * fx + fz * fz;
				if (st.moveDist == 0 && off < 0.15 * 0.15) { f.setDeltaMovement(0, f.getDeltaMovement().y, 0); f.getMoveControl().setWait(); return; }
				// (it's behind it, or off to one side: round first, and then the step. It went there sideways, turning as it went)
				float want = (float) Math.toDegrees(Math.atan2(fx, -fz)), by = net.minecraft.util.Mth.wrapDegrees(want - f.yBodyRot);
				if (off > 0.1 * 0.1 && Math.abs(by) > 40 && f.onGround()) {
					float y = f.yBodyRot + Math.clamp(by, -26f, 26f); f.setYRot(y); f.setYBodyRot(y); f.setYHeadRot(y);
					f.getMoveControl().setWait(); f.setDeltaMovement(0, f.getDeltaMovement().y, 0); return;
				}
				f.getMoveControl().setWantedPosition(st.moveTo.x, st.moveTo.y, st.moveTo.z, st.moveDist == 0 && off < 0.8 ? 0.35 : st.speed);             //  path calls the block "reached" a block early)
				return;
			}
			if (f.tickCount % 10 == 0 || f.getNavigation().isDone()) f.getNavigation().moveTo(st.moveTo.x, st.moveTo.y, st.moveTo.z, st.speed);
		}
		@Override public void stop() { f.getNavigation().stop(); }
	}

	// ------------------------------------------------------------------------------------------------ the player's own settings

	public static void options(ServerPlayer p, CompoundTag t) {
		P pp = player(p);
		pp.fetch = t.getIntOr("fetch", 1) != 0;
		pp.chatter = Math.max(0, Math.min(2, t.getIntOr("chatter", 1)));
		pp.pron = Math.max(0, Math.min(2, t.getIntOr("pron", 0))); pp.gear = t.getIntOr("gear", 1) != 0;
	}

	/** 6.2 (PlaySoundHushMixin), the owner: "add a new setting for the player to disable custom sounds from their armor": what the pack's clock plays on somebody's account, while they've something of the pack's on, and they've asked it not to */
	public static boolean quietGear(net.minecraft.world.entity.Entity e) {
		if (!(e instanceof ServerPlayer p) || !net.blackmarket.companion.body.Ticks.running || player(p).gear) return false;
		for (var s : new net.minecraft.world.entity.EquipmentSlot[] { net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST, net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET }) if (ChaosGem.bmId(p.getItemBySlot(s)) != null) return true;
		return false;
	}

	/** the emote ring: you wave, cheer, dance, sit or call - they answer */
	public static void emote(ServerPlayer p, String e) {
		P pp = player(p);
		if (now - pp.lastEmote < 20) return;
		pp.lastEmote = now;
		boolean chaosAnswered = ChaosGem.onEmote(p, e);
		List<S> crew = crew(p);
		crew.removeIf(st -> busy(st) || st.f.getTarget() != null || st.f.distanceTo(p) > 16);
		if (crew.isEmpty()) {
			if (!chaosAnswered) p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("Nobody's near enough to see."));
			return;
		}
		ServerLevel sl = p.level() instanceof ServerLevel l ? l : null;
		if ("pose".equals(e)) {
			// 3.5o Feature #6: Group Pose! Line active followers neatly beside you facing the camera for 8 seconds!
			Vec3 look = p.getLookAngle().multiply(1, 0, 1);
			if (look.lengthSqr() < 0.01) look = new Vec3(0, 0, 1);
			look = look.normalize();
			Vec3 right = new Vec3(-look.z, 0, look.x);
			int slot = 0;
			for (S st : crew) {
				if (st.scene != null || !st.act.isEmpty()) end(st);
				double side = (slot % 2 == 0 ? 1 : -1) * (1.35 + (slot / 2) * 1.35);
				double back = -0.35 - (slot / 2) * 0.25;
				slot++;
				Vec3 spot = p.position().add(right.scale(side)).add(look.scale(back));
				if (sl != null && sl.noCollision(st.f, st.f.getDimensions(st.f.getPose()).makeBoundingBox(spot))) {
					st.f.teleportTo(spot.x, spot.y, spot.z);
				}
				st.f.getNavigation().stop();
				st.f.setYRot(p.getYRot()); st.f.setYHeadRot(p.getYRot()); st.f.setYBodyRot(p.getYRot());
				begin(st, "pose", 160);
				st.lookId = -1; st.lookUntil = now + 160;
				String g = switch (st.r.key) {
					case "gdoodle", "bender", "henry", "nia" -> "playbow";
					case "keeper" -> "spread";
					case "emma", "pearlq", "celi", "ava" -> "wave";
					default -> "cheer";
				};
				gesture(st.f, g, 160, -1);
				face(st.f, st.r, "emma".equals(st.r.key) || "pearlq".equals(st.r.key) ? "blush" : "happy", 160);
				particles(st.f, "minecraft:end_rod", 5);
				Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
				if (now - m.lastFightGain > 1200) { m.lastFightGain = now; Memory.gain(st, 1); }
			}
			at(p, "playsound minecraft:block.amethyst_block.chime player @a[distance=..16] ~ ~ ~ 0.85 1.65");
			p.sendOverlayMessage(net.minecraft.network.chat.Component.literal("✦ Group Pose! Strike a pose for 8 seconds! (Press F5!) ✦")
				.withStyle(st -> st.withColor(0xFF90D8).withBold(true)));
			S talker = pick(crew.stream().filter(s -> !s.r.animal() && !"kw".equals(s.r.key)).toList());
			if (talker == null) talker = pick(crew);
			if (talker != null) sayText(talker, switch (talker.r.key) {
				case "emma" -> "Say cheese! Everyone look at the camera!";
				case "leo" -> "Formation set. Hold still.";
				case "celi" -> "Alright, alright — hold still, don't blink!";
				case "pearlq" -> "Marvelous! Strike your finest pose, everyone!";
				case "gem" -> ":D";
				case "bender" -> "(strikes his noblest Fender Bender pose, ears straight up!)";
				case "gdoodle" -> "(puffs out her golden feathers with a proud HONK!)";
				case "henry" -> "(Henry sits tall with immaculate feline poise)";
				case "nia" -> "(Nia tilts her head cutely, bell gleaming)";
				case "bones" -> "(flares his fins proudly in mid-air!)";
				case "kw" -> "(strikes a crackling, imposing pose)";
				default -> talker.r.animal() ? "(strikes a proud pose beside you!)" : "Group photo! Hold that pose!";
			}, Chatter.Kind.ANSWER);
			return;
		}
		if ("sit".equals(e) && Duel.sitLocked(p)) { Duel.warnNoSit(p); return; }
		S talker = pick(crew);
		for (S st : crew) {
			if (st.scene != null || !st.act.isEmpty()) end(st);
			st.lookId = p.getId(); st.lookUntil = now + 60;
			switch (e) {
				case "wave" -> { gesture(st.f, "wave", 30, p.getId()); face(st.f, st.r, "happy", 40); }
				case "cheer" -> { gesture(st.f, "cheer", 30, p.getId()); face(st.f, st.r, "happy", 40); particles(st.f, "minecraft:happy_villager", 6); }
				case "dance" -> { begin(st, "dance", 240); gesture(st.f, Reactions.danceStyle(st.r.key), 240, -1); face(st.f, st.r, "happy", 120); }
				case "sit" -> {
					var cu = (sl != null && Cushions.sits(st)) ? Cushions.free(sl, p.position(), 8, crew) : null;
					if (cu != null) {
						begin(st, "sitwith", 0);
						st.cushion = cu;
						st.seatKind = "cushion";
						go(st, cu, 1.5, 0.9);
					} else {
						begin(st, "sitwith", 0);
						st.seatKind = "ground";
						go(st, p, 1.8, 0.8);
						gesture(st.f, "sit", 6000, p.getId());
					}
				}
				case "come" -> { go(st, p, 1.4, 1.0); begin(st, "come", 120); }
				default -> {}
			}
			Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
			if (now - m.lastFightGain > 1200) { m.lastFightGain = now; Memory.gain(st, 1); }
		}
		if ("sit".equals(e) && talker != null) {
			Idle.saySeat(talker, true);
		} else {
			String moment = switch (e) { case "wave", "come" -> "wave"; case "cheer" -> "cheer"; case "dance" -> "dance"; default -> null; };
			if (moment != null && talker != null) say(talker, moment, null, true);
		}
		if (e.equals("dance")) particles(talker.f, "minecraft:note", 6);
	}

	// ------------------------------------------------------------------------------------------------ /bmcompanion life (tests)

	/** p's roster followers out with them: what each is doing, and your bond */
	public static String report(ServerPlayer p) {
		if (!Roster.ready()) return "Follower life: the roster isn't loaded (is the pack 3.4a or newer?)";
		StringBuilder sb = new StringBuilder("Follower life for " + p.getName().getString() + ":");
		P pp = player(p);
		sb.append(" idle ").append((now - pp.idleSince) / 20).append("s, fetch ").append(pp.fetch ? "on" : "off").append(", chatter ").append(pp.chatter)
			.append(", next scene in ").append(pp.nextScene < 0 ? "-" : Math.max(0, (pp.nextScene - now) / 20) + "s");
		for (S st : crew(p)) {
			Bonds.Memo m = Bonds.of(p.getUUID(), st.r.key);
			sb.append("\n  ").append(st.r.key).append(": ").append(st.act.isEmpty() ? "-" : st.act)
				.append(st.scene != null ? " [" + st.scene.name + "]" : "").append(" flags ").append(st.flags)
				.append(", bond ").append(m.pts).append(" (").append(Roster.bondName(m.pts)).append("), pets ").append(m.pets)
				.append(st.carried.isEmpty() ? "" : ", carrying " + BuiltInRegistries.ITEM.getKey(st.carried.getItem()));
		}
		return sb.toString();
	}

	public static String scene(ServerPlayer p, String name) {
		if ("emma_axe".equalsIgnoreCase(name)) return EmmaAxe.forceScene(p);
		String why = Scenes.force(p, name);
		return why == null ? "Playing " + name : "Can't play " + name + ": " + why;
	}

	/** 3.4e: (the test hook) one of key's own idle moves, now */
	public static String move(ServerPlayer p, String key) {
		for (S st : crew(p)) if (st.r.key.equals(key)) return Idle.move(st) ? "Moving " + key : "No moves of its own: " + key;
		return "Not out: " + key;
	}
}
