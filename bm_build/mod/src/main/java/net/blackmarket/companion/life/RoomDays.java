package net.blackmarket.companion.life;

import net.blackmarket.companion.life.Rooms.Live;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7n: DAYS AT HOME, the owner: "add all the starred ones too. Mood and time should all be added as well. I like the follower getting sick idea. Knocking first won't necessarily work if the room doesn't have a door. In which case, they
 * could say they want privacy. But some followers may not mind it. Regardless, it doesn't impact their mood."
 * Mornings, bedtimes, rain on the roof; under the weather for a day now and then, till you bring them soup; knocking (a punch on the door) or barging in; and staying a while (the frame's page: a story, a snack, or just sitting).
 * Lines: days.txt. None of the knocking counts for or against you.
 */
final class RoomDays {
	private RoomDays() {}

	private static final Set<String> SOUP = Set.of("mushroom_stew", "rabbit_stew", "beetroot_soup", "suspicious_stew", "honey_bottle", "milk_bucket");
	private record Knock(String room, int at) {}
	private static final Map<UUID, Knock> KNOCKS = new HashMap<>();
	/** somebody and a room of theirs: are they in it, since when, when they were last seen in it before that, and where they stood a second ago (asked: it's had its chance to mind) */
	private static final class Here { boolean in, asked, home; int since = -100000, last = -100000; BlockPos was; }
	private static final Map<String, Here> HERE = new HashMap<>();

	static void stopping() { KNOCKS.clear(); HERE.clear(); OWED.clear(); WOKEN.clear(); }

	// ================================================================ your being in its bed
	/** something it's got to say, and will, as soon as it can be heard (it used to be lost, if anybody else was talking) */
	private static final class Owed { ServerPlayer p; net.minecraft.world.entity.TamableAnimal f; String key, what, mood, text; int until; }
	private static final List<Owed> OWED = new ArrayList<>();
	private static final Map<UUID, Integer> WOKEN = new HashMap<>();
	static void owe(ServerPlayer p, net.minecraft.world.entity.TamableAnimal f, String key, String what, String mood) { owe(p, f, key, what, mood, null); }
	/** (text: that very line, not one of its own of that kind) */
	static void owe(ServerPlayer p, net.minecraft.world.entity.TamableAnimal f, String key, String what, String mood, String text) {
		OWED.removeIf(o -> o.f == f);
		Owed o = new Owed(); o.text = text; o.p = p; o.f = f; o.key = key; o.what = what; o.mood = mood; o.until = Life.now + (text == null ? 300 : 500);
		boolean now = said(o);
		if (text != null && Boolean.getBoolean("bmcompanion.debug")) net.blackmarket.companion.BMCompanion.LOG.info("OWE {} said {}: {}", key, now, text);
		if (!now) OWED.add(o);
	}
	/** (a prank's own line goes to the front of the queue, but never in place of another that's waiting there: the gloat pushed the yelp out) */
	private static boolean said(Owed o) { return (o.text == null || Chatter.clear(o.p)) && Words.say(o.p, o.f, o.text != null ? o.text : Dangers.word(o.key, o.what), Chatter.Kind.ANSWER, o.mood, ""); }
	/** somebody's still waiting to get a word in */
	static boolean owing(ServerPlayer p) { for (Owed o : OWED) if (o.p == p) return true; return false; }
	/** (Rooms.tick, each second) */
	static void owed() {
		if (Boolean.getBoolean("bmcompanion.debug")) for (Owed o : OWED) if (o.text != null) net.blackmarket.companion.BMCompanion.LOG.info("OWED {} left {} clear {} still {}: {}", o.key, o.until - Life.now, Chatter.clear(o.p), Chatter.still(o.p), o.text);
		OWED.removeIf(o -> Life.now > o.until || !o.f.isAlive() || o.f.isRemoved() || o.p.isRemoved() || said(o));
	}

	/** (Rooms.wake) the owner: "Waking them in general will result in a comment" */
	static void woken(ServerPlayer p, net.minecraft.world.entity.TamableAnimal f, String key) { WOKEN.put(f.getUUID(), Life.now); owe(p, f, key, "hm.wake", "sleepy"); }

	/** the owner: "Using a follower's bed while in their room may result in a cute, frustrated, or snarky comment depending on the time of night or their personality, or if you woke them first" (beds.txt). day: you only tried it */
	private static void bed(ServerLevel lv, ServerPlayer p, BlockPos head, boolean day) {
		Live whose = null; boolean mine = false;
		for (Live l : Rooms.LIVE.values()) {                                                          // (two of them to a room: whoever's asleep in it, or was the last to be; or either)
			if (l.scan == null || l.host == null || l.host.level() != lv || l.visiting != null && !l.over || !l.scan.beds.contains(head) || !Dangers.has(l.r.key, "bd.eve")) continue;
			boolean its = l.task.equals("sleep") && head.equals(l.at) || head.equals(l.ownBed);
			if (whose == null || its && !mine) { whose = l; mine = its; }
		}
		if (whose == null) return;
		Life.S st = Life.STATES.get(whose.host);
		if (st == null || st.f.entityTags().contains(Trance.TAG)) return;
		boolean in = st.lying != 0 && head.equals(whose.at), woke = !day && (in || Life.now - WOKEN.getOrDefault(whose.host.getUUID(), -100000) < 1200);
		if (st.lying != 0 && !in) return;                                                             // (fast asleep, in the other one)
		if (day ? Life.now - whose.triedAt < 1200 : Life.now - whose.bedAt < 100) return;
		if (day) whose.triedAt = Life.now; else whose.bedAt = Life.now;
		if (in) { Rooms.stop(whose); Life.end(st); whose.awake = Life.now + 2400; whose.nextAct = Life.now + 200; st.noSleepUntil = Life.now + 2400; }
		st.lookId = p.getId(); st.lookUntil = Life.now + 160;
		long clock = lv.getServer().overworld().getDefaultClockTime() % 24000L;
		boolean stern = Temper.EVIL.contains(whose.r.key);
		owe(p, whose.host, whose.r.key, day ? "bd.day" : woke ? "bd.woke" : clock >= 17000 && clock < 23500 ? "bd.late" : "bd.eve", woke ? stern ? "angry" : "surprised" : day ? "smile" : "sleepy");
	}

	static void init() {
		net.fabricmc.fabric.api.entity.event.v1.EntitySleepEvents.START_SLEEPING.register((e, pos) -> { if (e instanceof ServerPlayer p && p.level() instanceof ServerLevel lv) try { bed(lv, p, pos, false); } catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: whose bed", x); } });
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (!level.isClientSide() && hand == InteractionHand.MAIN_HAND && player instanceof ServerPlayer p && level instanceof ServerLevel lv && lv.getBlockState(hit.getBlockPos()).getBlock() instanceof net.minecraft.world.level.block.BedBlock && !(p.isShiftKeyDown() && !p.getMainHandItem().isEmpty()) && !lv.isDarkOutside()) try {
				var b = lv.getBlockState(hit.getBlockPos());
				BlockPos head = b.getValue(net.minecraft.world.level.block.BedBlock.PART) == net.minecraft.world.level.block.state.properties.BedPart.HEAD ? hit.getBlockPos() : hit.getBlockPos().relative(b.getValue(net.minecraft.world.level.block.BedBlock.FACING));
				bed(lv, p, head, true);
			} catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: whose bed", x); }
			return InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.AttackBlockCallback.EVENT.register((player, level, hand, pos, dir) -> {
			if (!level.isClientSide() && player instanceof ServerPlayer p && level instanceof ServerLevel lv && lv.getBlockState(pos).getBlock() instanceof DoorBlock) try { if (knock(lv, p, pos) && p.isCreative()) return InteractionResult.SUCCESS; } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a knock", e); }
			return InteractionResult.PASS;
		});
		net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> { if (player instanceof ServerPlayer p && level instanceof ServerLevel lv) try { broke(lv, p, pos, state); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: a broken thing", e); } });
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !SOUP.contains(BuiltInRegistries.ITEM.getKey(p.getMainHandItem().getItem()).getPath())) return InteractionResult.PASS;
			Live l = ill(target);
			return l != null && soup(p, l) ? InteractionResult.SUCCESS : InteractionResult.PASS;
		});
	}

	// ================================================================ the door
	private static Live behind(ServerLevel lv, BlockPos door) {
		for (Live l : Rooms.LIVE.values()) {
			if (l.scan == null || l.scan.stands.isEmpty() || l.host == null || l.host.level() != lv) continue;
			for (Direction d : Direction.values()) if (l.scan.cells.contains(door.relative(d))) return l;
			if (l.scan.cells.contains(door)) return l;
		}
		return null;
	}

	/** true: that was the first of it (in creative a punch would have the door off: one's a knock, another straight after it breaks it) */
	private static boolean knock(ServerLevel lv, ServerPlayer p, BlockPos door) {
		Live l = behind(lv, door);
		if (l == null || in(l, p)) return false;
		Knock was = KNOCKS.put(p.getUUID(), new Knock(l.id, Life.now));
		boolean first = was == null || !was.room.equals(l.id) || Life.now - was.at > 40;
		if (was == null || Life.now - was.at > 8) lv.playSound(null, door, net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace("block.wood.hit")), net.minecraft.sounds.SoundSource.PLAYERS, 1f, 0.8f);
		Life.S st = Life.STATES.get(l.host);
		if (st == null || st.lying != 0 || l.visiting != null || !Dangers.has(l.r.key, "kn.who") || was != null && was.room.equals(l.id) && Life.now - was.at < 200 && l.knocked) return first;
		st.lookId = p.getId(); st.lookUntil = Life.now + 100;
		l.knocked = Words.say(p, l.host, Dangers.word(l.r.key, "kn.who"), Chatter.Kind.ANSWER, "happy", "");
		return first;
	}

	private static boolean in(Live l, ServerPlayer p) { return l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above()); }

	private static boolean door(ServerLevel lv, Live l) {
		if (l.doorAt == Life.now / 200) return l.door;
		l.doorAt = Life.now / 200; l.door = false;
		for (BlockPos c : l.scan.cells) { if (lv.getBlockState(c).getBlock() instanceof DoorBlock) { l.door = true; break; } for (Direction d : Direction.Plane.HORIZONTAL) if (lv.getBlockState(c.relative(d)).getBlock() instanceof DoorBlock) { l.door = true; break; } if (l.door) break; }
		return l.door;
	}

	/**
	 * (Rooms.tick, each second, before anybody does anything) who's walked into which room. The owner: "a follower in their room can accuse you of not knocking when you've already been in their room for a bit": it was only looked at once they'd
	 * nothing else on (a visit, a get-together, their way home), so they noticed you late; and one room was kept for each player, so two who shared one had you coming in every second.
	 */
	static void presence(net.minecraft.server.MinecraftServer s) {
		for (Live l : Rooms.LIVE.values()) {
			if (l.scan == null || l.r == null) continue;
			ServerPlayer p = Rooms.owner(s, l.r);
			if (p == null) continue;
			Here h = HERE.computeIfAbsent(p.getUUID() + "|" + l.id, k -> new Here());
			boolean in = p.level().dimension().identifier().toString().equals(l.r.dim) && in(l, p);
			// (walked in: they stood outside of it a second ago. Not if the room's grown round them, or they've only just been seen at all)
			if (in && !h.in) { h.since = h.was != null && !l.scan.cells.contains(h.was) && !l.scan.cells.contains(h.was.above()) && Life.now - h.last > 400 ? Life.now : -100000; h.asked = false; h.home = l.host != null && l.visiting == null; }
			if (in && !h.in && h.since == Life.now && l.h != null && !p.isSpectator()) { Welcome.came(l, p); partyGreet(p, l); }
			if (in) h.last = Life.now;
			h.in = in; h.was = p.blockPosition();
		}
	}

	private static final Map<String, Integer> ROOM_GREET_CD = new HashMap<>();
	/** Active field followers recognize another follower's room and exchange staggered greetings with any awake host(s). */
	private static void partyGreet(ServerPlayer p, Live l) {
		String roomKey = p.getUUID() + "|" + l.id;
		if (Life.now < ROOM_GREET_CD.getOrDefault(roomKey, 0)) return;
		var crew = net.blackmarket.companion.body.Crew.mine(p, 16);
		if (crew.isEmpty()) return;
		var mates = Holidays.sharing(l);
		// Pick one awake, non-tranced host from the room (protects multi-roommate bunking rooms from overlapping chatter)
		Live hostRoom = null;
		for (Live m : mates) {
			if (m.host != null && !m.host.isRemoved() && m.visiting == null && !Trance.active(m.host) && Life.STATES.get(m.host) instanceof Life.S hs && hs.lying == 0) {
				hostRoom = m;
				break;
			}
		}
		// Pick one speaking party follower (never animals/Gems/tranced) who doesn't live in this room
		TamableAnimal guest = null;
		for (TamableAnimal f : crew) {
			var info = net.blackmarket.companion.body.Crew.info(f);
			if (info == null || RoomLife.petLike(info.key()) || Trance.active(f)) continue;
			boolean livesHere = mates.stream().anyMatch(m -> m.r.key.equals(info.key()));
			if (!livesHere) { guest = f; break; }
		}
		if (guest == null && hostRoom == null) return;
		ROOM_GREET_CD.put(roomKey, Life.now + 2400);
		final TamableAnimal g = guest;
		final Live hr = hostRoom;
		if (g != null) {
			Duo.later(15, () -> {
				if (g.isRemoved() || p.isRemoved() || Trance.active(g)) return;
				var gi = net.blackmarket.companion.body.Crew.info(g);
				if (gi == null) return;
				String hostName = hr != null ? hr.info().name() : l.info().name();
				String line = hr != null ? "Hey, " + hostName + "! Nice seeing you at home!" : "Oh, this is " + hostName + "'s room!";
				Words.say(p, g, line, Chatter.Kind.PACK, "happy", "");
			});
		}
		if (hr != null && hr.host != null) {
			int delay = g != null ? 55 : 20;
			Duo.later(delay, () -> {
				if (hr.host == null || hr.host.isRemoved() || p.isRemoved() || Trance.active(hr.host)) return;
				String line = g != null && net.blackmarket.companion.body.Crew.info(g) != null
					? "Welcome in, you two! Make yourselves at home!"
					: "Oh, hey! Welcome to my room!";
				Words.say(p, hr.host, line, Chatter.Kind.PACK, "happy", "");
			});
		}
	}

	/** (Rooms.live, before the hellos) true: it's had its say. Only as you come in, or never */
	static boolean enter(ServerLevel lv, Live l, Life.S st, ServerPlayer p) {
		Here h = HERE.get(p.getUUID() + "|" + l.id);
		if (h == null || !h.in || h.asked || !h.home || Life.now - h.since > 60) return false;
		if (Quiet.on(l)) { h.asked = Quiet.welcome(l, st, p); return h.asked; }                   // (the owner: "nor do followers get upset if the player visits when they're on DND")
		h.asked = true;
		Knock k = KNOCKS.get(p.getUUID());
		boolean knocked = k != null && k.room.equals(l.id) && Life.now - k.at < 800;
		if (knocked || !l.h.moved || st.lying != 0 || l.visiting != null || !Dangers.has(l.r.key, "kn.barge") || Life.now - l.barged < 2400) return false;
		if (door(lv, l)) {
			if (!Life.chance(0.45) || !Words.say(p, l.host, Dangers.word(l.r.key, "kn.barge"), Chatter.Kind.ANSWER, "surprised", l.host.isInSittingPose() ? "" : "flinch")) return false;
		} else if (!Dangers.has(l.r.key, "kn.nodoor") || l.h.doorDay + 4 > Rooms.day(lv) || !Life.chance(0.3) || !Words.say(p, l.host, Dangers.word(l.r.key, "kn.nodoor"), Chatter.Kind.ANSWER, "", "")) return false;
		else { l.h.doorDay = Rooms.day(lv); Rooms.dirty = true; }
		l.barged = Life.now; l.lastIn = Life.now;
		st.lookId = p.getId(); st.lookUntil = Life.now + 100;
		return true;
	}

	// ================================================================ something it liked, broken and put back
	/** many: how many of them there were (0: it isn't a block, but something hung up or put on show) */
	record Lost(String name, int many, int at) {}

	/** the owner: "Followers may get sad or briefly upset if you break a piece of decor they liked. They'll be relieved if you place it back down. No hits to bond, as you shouldn't be punished for redecorating. This is just for immersion." */
	private static void broke(ServerLevel lv, ServerPlayer p, BlockPos pos, net.minecraft.world.level.block.state.BlockState st) {
		String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
		for (Live l : Rooms.LIVE.values()) {
			if (l.scan == null || l.host == null || l.host.level() != lv || !l.scan.many.containsKey(id) || !Rooms.likes(l.r.key, st, id)) continue;
			boolean here = l.scan.cells.contains(pos);
			for (Direction d : Direction.values()) here |= l.scan.cells.contains(pos.relative(d));
			if (here) lost(l, id, Rooms.nice(id), l.scan.many.get(id));
		}
	}

	private static void lost(Live l, String id, String name, int many) {
		Lost was = l.broken.get(id);
		l.broken.put(id, new Lost(name, was == null ? many : Math.max(was.many, many), Life.now));
		if (name.equals(l.glad)) l.glad = null;
		if (l.sorry == null && Life.now - l.sadAt > 1200) { l.sorry = name; l.sorryAt = Life.now; }
	}

	/** (Rooms.room, every five seconds: the room as it was, and as it is) what's gone from the walls and shelves, and what's back */
	static void compare(Live l, Rooms.Scan had, ServerPlayer near) {
		boolean by = l.host != null && near != null && near.distanceTo(l.host) < 16;
		for (var e : had.loved.entrySet()) if (by && !l.scan.loved.containsKey(e.getKey()) && !l.broken.containsKey(e.getKey()) && !had.many.containsKey(e.getKey())) lost(l, e.getKey(), e.getValue(), 0);
		for (var e : List.copyOf(l.broken.entrySet())) {
			Lost x = e.getValue();
			if (Life.now - x.at > 48000) { l.broken.remove(e.getKey()); continue; }
			if (Life.now - x.at < 20 || (x.many > 0 ? l.scan.many.getOrDefault(e.getKey(), 0) < x.many : !l.scan.loved.containsKey(e.getKey()))) continue;
			l.broken.remove(e.getKey());
			if (x.name.equals(l.sorry)) l.sorry = null;                                             // (back before it could say a word)
			else if (Life.now - l.sadAt < 48000 && by) { l.glad = x.name; l.gladAt = Life.now; }
		}
	}

	private static boolean feelings(Live l, Life.S st, ServerPlayer near, boolean may) {
		if (l.sorry != null && Life.now - l.sorryAt > 500) l.sorry = null;
		if (l.glad != null && Life.now - l.gladAt > 1200) l.glad = null;
		if (l.sorry == null && l.glad == null || !may) return false;
		boolean sad = l.sorry != null;
		if (!Words.say(near, l.host, Rooms.with(Dangers.word(l.r.key, sad ? "dc.broke" : "dc.back"), "{thing}", Rooms.the(sad ? l.sorry : l.glad)), Chatter.Kind.ANSWER, sad ? "sad" : "happy", l.host.isInSittingPose() ? "" : sad ? "flinch" : "cheer")) return false;
		st.lookId = near.getId(); st.lookUntil = Life.now + 100;
		if (sad) { l.sorry = null; l.sadAt = Life.now; } else { l.glad = null; Life.particles(l.host, "minecraft:happy_villager", 5); }
		return true;
	}

	// ================================================================ mornings, nights, rain, and a cold
	/** 6.4b, the owner, of Axiom: "he a robit. no sickness for him". Nor for anybody else with nothing in them to catch it: no colds, sneezes, coughs, yawns or snores */
	static final java.util.Set<String> NO_LUNGS = java.util.Set.of("fract", "axiom", "gameboy", "glitch", "gem", "chaos");
	static boolean sick(Live l, ServerLevel lv) { return l.h != null && !NO_LUNGS.contains(l.r.key) && l.h.sickDay == Rooms.day(lv); }

	/** (RoomLife.live, each second) */
	static boolean live(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (!Dangers.has(l.r.key, "dy.morn")) return false;
		long day = Rooms.day(lv);
		boolean night = Rooms.night(lv), may = close && Chatter.quiet(near);
		if (l.h.moved && l.h.nextSick < 0) { l.h.nextSick = day + 5 + Rooms.rnd(16); Rooms.dirty = true; }
		if (l.h.moved && day >= l.h.nextSick) { if (day - l.h.nextSick < 3) l.h.sickDay = day; l.h.nextSick = day + 14 + Rooms.rnd(22); Rooms.dirty = true; }
		// off to bed: it says goodnight on its way
		if (l.task.equals("sleep") && st.lying == 0 && l.bedDay != day && may && !Chatter.hushed(near)) { l.bedDay = day; if (Words.say(near, l.host, Dangers.word(l.r.key, "dy.bed"), Chatter.Kind.ANSWER, "sleepy", "wave")) return true; }
		if (st.lying != 0) { l.slept = true; return false; }
		if (l.slept && !night) {
			if (Life.now < l.awake) l.slept = false;
			else if (lv.getServer().overworld().getDefaultClockTime() % 24000L > 4000) l.slept = false;
			else if (may) { if (Words.say(near, l.host, Dangers.word(l.r.key, "dy.morn"), Chatter.Kind.ANSWER, "happy", "cheer")) { l.slept = false; return true; } }
		}
		if (feelings(l, st, near, may)) return true;
		if (sick(l, lv)) {
			if (Life.now >= l.sneeze) {
				l.sneeze = Life.now + 400 + Rooms.rnd(700);
				Life.at(l.host, "playsound minecraft:entity.panda.sneeze neutral @a[distance=..14] ~ ~ ~ 0.8 1.1");
				Life.at(l.host, "execute rotated as @s positioned ^ ^" + String.format(java.util.Locale.ROOT, "%.2f", l.host.getBbHeight()) + " ^0.5 run particle minecraft:cloud ~ ~ ~ 0.1 0.05 0.1 0.02 3");
				Life.face(l.host, st.r, "sad", 200);
				if (!l.host.isInSittingPose()) Life.gesture(l.host, "flinch", 12, -1);
			}
			if (may && Life.now >= l.moan && Words.say(near, l.host, Dangers.word(l.r.key, l.h.wetDay == day && Dangers.has(l.r.key, "ot.sick") ? "ot.sick" : "sk.ill"), Chatter.Kind.ANSWER, "sad", "")) { l.moan = Life.now + 1600 + Rooms.rnd(1400); return true; }
			return false;
		}
		if (lv.isRaining() && lv.getBiome(l.host.blockPosition()).value().getPrecipitationAt(l.host.blockPosition(), lv.getSeaLevel()) != Biome.Precipitation.NONE) {
			if (!l.rained && may && l.task.isEmpty() && Life.free(st) && Life.chance(0.12)) {
				l.rained = true;
				if (l.scan.window != null) RoomLife.toWindow(l, st);
				else Words.say(near, l.host, Dangers.word(l.r.key, "dy.rain"), Chatter.Kind.ANSWER, "", "lookup");
				return true;
			}
		} else l.rained = false;
		return false;
	}

	// ================================================================ soup
	private static Live ill(Entity e) {
		Live best = null; double bd = 9;
		for (Live l : Rooms.LIVE.values()) if (l.host != null && l.host.level() == e.level() && l.host.level() instanceof ServerLevel lv && sick(l, lv)) { double d = l.host == e ? -1 : e instanceof net.minecraft.world.entity.Interaction ? l.host.distanceToSqr(e) : 99; if (d < bd) { bd = d; best = l; } }
		return best;
	}

	private static boolean soup(ServerPlayer p, Live l) {
		ItemStack held = p.getMainHandItem();
		Life.S st = Life.STATES.get(l.host);
		if (st == null) return false;
		String id = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
		if (st.lying != 0) { Life.end(st); Rooms.stop(l); }
		l.h.sickDay = -1; Rooms.dirty = true;
		if (!p.isCreative()) { held.shrink(1); ItemStack back = new ItemStack(id.equals("honey_bottle") ? Items.GLASS_BOTTLE : id.equals("milk_bucket") ? Items.BUCKET : Items.BOWL); if (!p.getInventory().add(back)) p.level().addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(p.level(), p.getX(), p.getY() + 0.3, p.getZ(), back)); }
		Life.at(l.host, "playsound minecraft:entity.generic.drink neutral @a[distance=..14] ~ ~ ~ 0.7 1");
		Life.particles(l.host, "minecraft:heart", 6);
		st.lookId = p.getId(); st.lookUntil = Life.now + 160;
		Words.say(p, l.host, Dangers.word(l.r.key, "sk.soup"), Chatter.Kind.URGENT, "happy", "");
		if (l.r.owner.equals(p.getUUID().toString())) { Rooms.bond(l, st, p, 10); Hearts.feel(st, 15); }
		return true;
	}

	// ================================================================ stay a while
	/** (Rooms.action, the button) what shall we do? */
	static void ask(ServerPlayer p, Live l) {
		var i = Rooms.info(l.r.key);
		if (l.host == null) return;
		var common = new CommonDialogData(Component.literal(i.name()).withColor(i.color()), Optional.empty(), true, false, DialogAction.CLOSE,
			List.of(new PlainMessage(Component.literal("Stay a while with " + i.name() + "?").withColor(0xFFFFFF), 260), new PlainMessage(Component.literal("Once a day: +4 bond.").withColor(0x808080), 260)), List.of());
		p.openDialog(Holder.direct(new MultiActionDialog(common, List.of(
			Hearts.btn(Component.literal("Tell me a story").withColor(0xFFE08A), i.name() + " tells you a story.", Rooms.CODE + 5, 200),
			Hearts.btn(Component.literal("Share a snack").withColor(0xFF9AC8), i.name() + " shares some food with you.", Rooms.CODE + 6, 200),
			Hearts.btn(Component.literal("Just sit together").withColor(0x9AD0FF), "Spend a quiet moment together.", Rooms.CODE + 7, 200)),
			Optional.of(new ActionButton(new CommonButtonData(Component.literal("Not now"), 150), Optional.empty())), 1)));
	}

	static void stay(ServerPlayer p, Live l, int how) {
		Life.S st = l.host == null ? null : Life.STATES.get(l.host);
		if (st == null || l.visiting != null || p.distanceTo(l.host) > 24) return;
		if (st.lying != 0) { p.sendOverlayMessage(Component.literal(Rooms.info(l.r.key).name() + " is asleep. Wake them first?").withColor(0xC8B090)); return; }
		Rooms.stop(l);
		l.with = p.getUUID(); l.how = new String[] { "st.story", "st.snack", "st.quiet" }[how];
		Vec3 to = p.position().add(p.getLookAngle().multiply(1, 0, 1).normalize().scale(1.7));
		BlockPos b = BlockPos.containing(to);
		RoomLife.stay(l, st, l.scan.cells.contains(b) && l.scan.stands.contains(b) ? to : p.position());
	}

	/** (RoomLife.begin) it's come over: how long it stays, or 0 */
	static int begin(ServerLevel lv, Live l, Life.S st) {
		if (!(lv.getPlayerByUUID(l.with) instanceof ServerPlayer p) || p.distanceTo(l.host) > 7) return 0;
		st.lookId = p.getId(); st.lookUntil = Life.now + 500;
		Words.say(p, l.host, Dangers.word(l.r.key, l.how), Chatter.Kind.URGENT, "happy", "");
		if (l.how.equals("st.snack")) { p.getFoodData().eat(2, 0.4f); Life.at(l.host, "playsound minecraft:entity.generic.eat neutral @a[distance=..10] ~ ~ ~ 0.5 1"); }
		long day = Rooms.day(lv);
		if (l.h.stayDay != day && l.r.owner.equals(p.getUUID().toString())) { l.h.stayDay = day; Rooms.dirty = true; Rooms.bond(l, st, p, 4); Hearts.feel(st, 8); }
		return l.how.equals("st.snack") ? 260 : l.how.equals("st.story") ? 480 : 600;
	}

	/** (RoomLife.during) false: they've gone */
	static boolean during(ServerLevel lv, Live l, Life.S st) {
		if (!(lv.getPlayerByUUID(l.with) instanceof ServerPlayer p) || p.distanceTo(l.host) > 9) return false;
		st.lookId = p.getId(); st.lookUntil = Life.now + 60;
		if (l.acStep % 8 == 5) { if (l.how.equals("st.quiet")) Life.particles(l.host, "minecraft:heart", 1); else if (l.how.equals("st.story") && !l.host.isInSittingPose()) Life.gesture(l.host, new String[] { "spread", "nod", "point" }[Rooms.rnd(3)], 30, p.getId()); }
		return true;
	}
}
