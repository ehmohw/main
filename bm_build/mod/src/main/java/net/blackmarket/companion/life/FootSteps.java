package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.DyeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FurnaceBlock;
import net.minecraft.world.level.block.SmokerBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * [feet] TACTILE BARE FEET, FOOTPRINTS, DYE POLISH, EXPANDED JEWELRY & COZY HABITS.
 * All gated strictly by RoomShoes.disabled() (/bmcompanion lounge off) and removed cleanly by bombs_away.py.
 */
final class FootSteps {
	private FootSteps() {}

	private static final Map<String, Integer> DYE_RGB = Map.ofEntries(
		Map.entry("white_dye", 0xF9FFFE), Map.entry("light_gray_dye", 0x9D9D97), Map.entry("gray_dye", 0x474F52), Map.entry("black_dye", 0x1D1D21),
		Map.entry("brown_dye", 0x835432), Map.entry("red_dye", 0xB02E26), Map.entry("orange_dye", 0xF9801D), Map.entry("yellow_dye", 0xFED83D),
		Map.entry("lime_dye", 0x80C71F), Map.entry("green_dye", 0x5E7C16), Map.entry("cyan_dye", 0x169C9C), Map.entry("light_blue_dye", 0x3AB3DA),
		Map.entry("blue_dye", 0x3C44AA), Map.entry("purple_dye", 0x8932B8), Map.entry("magenta_dye", 0xC74EBD), Map.entry("pink_dye", 0xF38BAA)
	);

	// ---- sole states (matches shoes_art.py SOLE float index 12)
	static final int CLEAN = 0, SANDY = 1, MUD1 = 2, MUD2 = 3, WET = 4, BANDAGE = 5;

	private static final class Track {
		int state, wetUntil, drySteps, wetPrints, nextReact, nextHabit, nextStub, nextSlide, nextColdToe, lastTickleDay = -1, lastLotionDay = -1;
		long bandageDay = -1, keepsakeDay = -1;
		boolean sore, leftStep, trackedWarned;
		Vec3 lastPos;
		Props.Prop sandMound;
	}
	private static final Map<TamableAnimal, Track> STATE = new WeakHashMap<>();
	private static Track of(TamableAnimal f) { return STATE.computeIfAbsent(f, k -> new Track()); }

	private static final class Print { Props.Prop p; int until; }
	private static final List<Print> PRINTS = new ArrayList<>();
	private static final int MAX_PRINTS = 48;

	private static final class Slide { Life.S st; Vec3 dir; int until; }
	private static final Map<TamableAnimal, Slide> SLIDES = new WeakHashMap<>();

	static void stopping() { clearAll(); }

	static int clearAll() {
		int n = PRINTS.size();
		for (Print p : PRINTS) if (p.p != null) p.p.discard();
		PRINTS.clear();
		for (Track t : STATE.values()) if (t.sandMound != null) { t.sandMound.discard(); t.sandMound = null; n++; }
		STATE.clear();
		SLIDES.clear();
		return n;
	}

	/** current sole visual state (0-5) for Barefoot.dress */
	static int soleState(TamableAnimal f) {
		if (RoomShoes.disabled() || f == null) return CLEAN;
		Track t = STATE.get(f);
		if (t == null) return CLEAN;
		if (t.bandageDay >= 0 && t.bandageDay == Ties.today()) return BANDAGE;
		if (t.wetUntil > Life.now) return WET;
		return t.state;
	}

	/** set wet sheen & footprint trail (e.g. after wading, rain, or foot bath) */
	static void wet(TamableAnimal f, int ticks, int prints) {
		if (RoomShoes.disabled() || f == null) return;
		Track t = of(f);
		t.state = CLEAN;
		t.wetUntil = Math.max(t.wetUntil, Life.now + ticks);
		t.wetPrints = Math.max(t.wetPrints, prints);
		t.trackedWarned = false;
		Barefoot.redress(f);
	}

	/** wash soles clean (e.g. doormat wipe or foot bath) */
	static void clean(TamableAnimal f) {
		Track t = STATE.get(f);
		if (t == null) return;
		t.state = CLEAN; t.wetUntil = 0; t.wetPrints = 0; t.trackedWarned = false;
		Barefoot.redress(f);
	}

	private static final Set<String> PENDING_SORE = new java.util.HashSet<>();

	/** mark follower's feet as tired/sore after returning home from an adventure */
	static void sore(TamableAnimal f) {
		if (RoomShoes.disabled() || f == null) return;
		of(f).sore = true;
	}
	static void sore(String owner, String key) {
		if (RoomShoes.disabled() || owner == null || key == null) return;
		PENDING_SORE.add(owner + "|" + key);
	}
	static void consumePendingSore(String owner, String key, TamableAnimal f) {
		if (f != null && PENDING_SORE.remove(owner + "|" + key)) of(f).sore = true;
	}

	static boolean isSore(TamableAnimal f) { Track t = STATE.get(f); return t != null && t.sore; }
	static void clearSore(TamableAnimal f) { Track t = STATE.get(f); if (t != null) t.sore = false; }

	/** extra open-air barefoot biomes (Cherry Groves, Flower Forests, Meadows, Lush Caves) */
	static boolean cozyBiome(ServerLevel lv, BlockPos at) {
		if (RoomShoes.disabled()) return false;
		String p = lv.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
		return p.contains("cherry_grove") || p.contains("flower_forest") || p.contains("meadow") || p.contains("lush_caves");
	}

	/** is this carpet placed over a heat source (heated floor mat)? */
	static boolean heatedMat(ServerLevel lv, BlockPos c) {
		if (!lv.getBlockState(c).is(BlockTags.WOOL_CARPETS)) return false;
		BlockState u = lv.getBlockState(c.below());
		if (u.is(Blocks.MAGMA_BLOCK) || u.is(Blocks.GLOWSTONE) || u.is(Blocks.SHROOMLIGHT)) return true;
		if ((u.getBlock() instanceof FurnaceBlock || u.getBlock() instanceof SmokerBlock) && u.hasProperty(FurnaceBlock.LIT) && u.getValue(FurnaceBlock.LIT)) return true;
		return false;
	}

	/** is this block a doormat (moss carpet or sponge near door)? */
	static boolean doormat(ServerLevel lv, BlockPos b) {
		BlockState s = lv.getBlockState(b);
		BlockState u = lv.getBlockState(b.below());
		return s.is(Blocks.MOSS_CARPET) || s.is(Blocks.PALE_MOSS_CARPET) || u.is(Blocks.SPONGE) || u.is(Blocks.WET_SPONGE);
	}

	/** ottoman / footstool: wool slab, hay bale, or moss block directly in front of a stair-chair */
	static boolean ottoman(ServerLevel lv, BlockPos stair) {
		if (RoomShoes.disabled()) return false;
		BlockState s = lv.getBlockState(stair);
		if (!(s.getBlock() instanceof StairBlock)) return false;
		Direction front = s.getValue(StairBlock.FACING).getOpposite();
		BlockState f = lv.getBlockState(stair.relative(front));
		String id = BuiltInRegistries.BLOCK.getKey(f.getBlock()).getPath();
		return f.is(Blocks.HAY_BLOCK) || f.is(Blocks.MOSS_BLOCK) || f.is(Blocks.PALE_MOSS_BLOCK) || id.endsWith("_wool") || (id.contains("slab") && (id.contains("wool") || id.contains("moss")));
	}

	// ================================================================ every tick (Barefoot.tick)
	static void tick() {
		if (RoomShoes.disabled()) return;
		// Expire faded footprints
		for (var it = PRINTS.iterator(); it.hasNext(); ) {
			Print pr = it.next();
			if (Life.now >= pr.until || pr.p == null || pr.p.e == null || pr.p.e.isRemoved()) {
				if (pr.p != null) pr.p.discard();
				it.remove();
			}
		}
		// Active sock slides!
		for (var it = SLIDES.entrySet().iterator(); it.hasNext(); ) {
			var e = it.next();
			TamableAnimal f = e.getKey(); Slide sl = e.getValue();
			if (f.isRemoved() || !f.isAlive() || Life.now >= sl.until || !f.onGround() || f.horizontalCollision) {
				it.remove();
				continue;
			}
			f.setDeltaMovement(sl.dir.x * 0.28, f.getDeltaMovement().y, sl.dir.z * 0.28);
			if (Life.now % 2 == 0) Life.at(f, "particle minecraft:poof ~ ~0.05 ~ 0.1 0.02 0.1 0.01 1");
		}
		// Per-follower tactile stepping, wetness, flourishes, sand mounds & subtle habits
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal f = st.f;
			if (f.isRemoved() || !f.isAlive() || !Barefoot.goes(st.r.key) || !(f.level() instanceof ServerLevel lv)) continue;
			boolean bare = Barefoot.bare(f);
			boolean socks = Barefoot.off(f) && Barefoot.sock(f) != null;
			Track t = of(f);

			// Wilt woven flower-chain anklets after 2 in-game days
			if (Life.now % 200 == 19) {
				String who = Footwear.who(st);
				if (who != null && RoomShoes.jewel(who, st.r.key) == 5) {
					long set = RoomShoes.data.flowerDay.getOrDefault(who + "|" + st.r.key, -1L);
					if (set >= 0 && Ties.today() - set >= 2) {
						RoomShoes.setJewel(who, st.r.key, 0);
						Barefoot.redress(f);
						Life.at(f, "particle minecraft:cherry_leaves ~ ~0.2 ~ 0.2 0.1 0.2 0.01 4");
					}
				}
			}

			// Beach sand mound while sunbathing on bare sand (no towel!)
			Barefoot.Pair pair = Barefoot.pair(f);
			boolean sunOnSand = bare && pair != null && pair.isSun() && !pair.indoors && Towels.at(f) == null
				&& lv.getBlockState(f.blockPosition().below()).is(BlockTags.SAND);
			if (sunOnSand) {
				if (t.sandMound == null || t.sandMound.e == null || t.sandMound.e.isRemoved()) {
					Vec3 moundAt = f.position().add(Seat.turned(new org.joml.Vector3f(0, 0.02f, 0.44f), pair.yaw));
					t.sandMound = Seat.prop(lv, moundAt, pair.yaw, Props.stack("bm:sand_mound"));
					if (t.sandMound != null) { t.sandMound.landed = true; Seat.turn(t.sandMound.e, new Quaternionf(), 0.46f, 0); }
					t.state = SANDY;
				}
				// Occasional beach footprint keepsake for empty room frames!
				if (t.keepsakeDay != Ties.today() && Life.now % 200 == 31 && Life.chance(0.08)) {
					t.keepsakeDay = Ties.today();
					String owner = pair.who;
					for (Rooms.Live l : Rooms.LIVE.values()) if (l.r.owner.equals(owner) && l.r.key.equals(st.r.key) && l.scan != null) {
						Hobbies.keep(lv, l, "bm:footprint_keepsake", st.r.name + "'s Beach Footprint Cast", "bfcast_" + st.r.key, "Made on a sunny beach day.");
						break;
					}
				}
			} else if (t.sandMound != null) {
				// Kicking up a puff of sand dust on getting up!
				if (t.sandMound.e != null) Life.at(t.sandMound.e, "particle minecraft:block{block_state:\"minecraft:sand\"} ~ ~0.1 ~ 0.25 0.1 0.25 0.05 10");
				t.sandMound.discard(); t.sandMound = null;
			}

			// Wet drips & glitter topcoat sparkles
			if (bare) {
				if (t.wetUntil > Life.now && Life.now % 14 == 0) {
					Life.at(f, "particle minecraft:falling_water ~ ~0.18 ~ 0.16 0.06 0.16 0 1");
				}
				String who = Footwear.who(st);
				if (who != null && RoomShoes.finish(who, st.r.key) == 3 && pair != null && pair.wigTicks > 0 && Life.now % 6 == 0) {
					Life.at(f, "particle minecraft:end_rod ~ ~0.14 ~ 0.18 0.06 0.18 0.01 1");
				}
				// Character-specific barefoot flourishes (Keeper golden motes, Ethereal/Wraithfire Emma energy wisps!)
				if (Life.now % 18 == 0 && (st.r.key.equals("keeper") || (st.r.key.equals("emma") && Seat.part(f, "legr") instanceof net.minecraft.world.entity.Display.ItemDisplay lg && (Seat.plain(lg).startsWith("ew") || Seat.plain(lg).startsWith("ee"))))) {
					if (st.r.key.equals("keeper")) Life.at(f, "particle minecraft:wax_on ~ ~0.08 ~ 0.16 0.04 0.16 0.01 1");
					else Life.at(f, "particle minecraft:dust{color:[0.95,0.42,0.86],scale:0.65} ~ ~0.14 ~ 0.18 0.06 0.18 0.01 2");
				}
			}

			// Movement tracking: sole dirt/sand/wetness, footprints, sock-slides, and surface reactions
			Vec3 pos = f.position();
			Vec3 prev = t.lastPos;
			t.lastPos = pos;
			if (prev == null || f.isPassenger() || st.lying != 0) continue;
			double moved = Math.hypot(pos.x - prev.x, pos.z - prev.z);

			// Sock sliding on smooth floors!
			if (socks && moved > 0.05 && Life.now >= t.nextSlide && !Barefoot.posed(f) && Life.free(st) && !SLIDES.containsKey(f)) {
				BlockPos underPos = f.blockPosition().below();
				if (slidy(lv.getBlockState(underPos)) && Life.chance(0.018)) {
					Vec3 dir = new Vec3(pos.x - prev.x, 0, pos.z - prev.z).normalize();
					boolean clear = true;
					for (int k = 1; k <= 3 && clear; k++) {
						BlockPos q = BlockPos.containing(pos.x + dir.x * k, pos.y + 0.1, pos.z + dir.z * k);
						clear = lv.getBlockState(q).getCollisionShape(lv, q).isEmpty() && slidy(lv.getBlockState(q.below()));
					}
					if (clear) {
						t.nextSlide = Life.now + 1800 + Rooms.rnd(1800);
						Slide sl = new Slide(); sl.st = st; sl.dir = dir; sl.until = Life.now + 13;
						SLIDES.put(f, sl);
						Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..12] ~ ~ ~ 0.4 1.65");
						Life.face(f, st.r, "happy", 80);
						ServerPlayer near = lv.getNearestPlayer(f, 14) instanceof ServerPlayer sp ? sp : null;
						if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.slide"), Chatter.Kind.REACT, "happy", "");
					}
				}
			}

			if (!bare) continue;

			BlockPos at = f.blockPosition();
			BlockState inBlock = lv.getBlockState(at);
			BlockState under = lv.getBlockState(at.below());
			boolean inWater = lv.getFluidState(at).is(FluidTags.WATER) || lv.isRainingAt(at);

			if (inWater) {
				if (t.wetUntil <= Life.now) { t.state = CLEAN; Barefoot.redress(f); }
				t.wetUntil = Life.now + 300; // ~15s wet sheen
				t.wetPrints = 5;
				t.trackedWarned = false;
			} else if (moved > 0.35 && f.onGround()) {
				onStep(lv, st, f, t, at, inBlock, under);
			}

			// Periodic idle cozy standing/seated barefoot habits & sleepover cold toes
			if (Life.now % 20 == 9 && !Barefoot.posed(f) && !Care.on(st) && !Lounge.on(st) && !HypnoFeet.stuck(f)) {
				idleHabits(lv, st, f, t, at, inBlock, under);
			}
		}
	}

	private static boolean slidy(BlockState s) {
		if (s.is(BlockTags.ICE) || s.is(BlockTags.PLANKS)) return true;
		String id = BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath();
		return id.contains("polished") || id.contains("waxed") || id.contains("quartz") || id.contains("smooth");
	}

	private static void onStep(ServerLevel lv, Life.S st, TamableAnimal f, Track t, BlockPos at, BlockState inBlock, BlockState under) {
		String id = BuiltInRegistries.BLOCK.getKey(under.getBlock()).getPath();
		boolean carpet = inBlock.is(BlockTags.WOOL_CARPETS);

		// Doormat wipe when stepping on moss carpet / sponge with messy feet!
		if ((t.state == SANDY || t.state == MUD1 || t.state == MUD2) && doormat(lv, at) && !Barefoot.posed(f) && Life.free(st)) {
			clean(f);
			SitPose.Rig rig = Barefoot.rig(st.r.key, Seat.part(f, "legr") instanceof net.minecraft.world.entity.Display.ItemDisplay d ? Seat.plain(d) : "");
			if (rig != null) Life.gesture(f, ShoePose.name("wipe", rig), 44, -1);
			Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..10] ~ ~ ~ 0.35 1.35");
			Life.at(f, "particle minecraft:poof ~ ~0.08 ~ 0.18 0.05 0.18 0.02 5");
			ServerPlayer near = lv.getNearestPlayer(f, 12) instanceof ServerPlayer sp ? sp : null;
			if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.wipe"), Chatter.Kind.REACT, "happy", "");
			return;
		}

		// Update bare sole state from surface
		int prevState = t.state;
		if (under.is(BlockTags.SAND)) {
			t.state = SANDY; t.drySteps = 0;
			spawnPrint(lv, f, t, "sand");
		} else if (under.is(BlockTags.SNOW) || inBlock.is(BlockTags.SNOW)) {
			spawnPrint(lv, f, t, "snow");
		} else if (id.contains("mud")) {
			t.state = MUD2; t.drySteps = 0; t.trackedWarned = false;
			spawnPrint(lv, f, t, "mud");
		} else if (under.is(Blocks.GRASS_BLOCK) || under.is(Blocks.DIRT) || under.is(Blocks.PODZOL) || under.is(Blocks.COARSE_DIRT)) {
			if (t.state < MUD1) t.state = MUD1;
			else if (t.state == MUD1 && Life.chance(0.18)) t.state = MUD2;
			t.drySteps = 0;
		} else {
			// Stepping onto solid indoor/dry surfaces: leave wet or muddy footprints!
			if (t.wetPrints > 0) {
				t.wetPrints--;
				spawnPrint(lv, f, t, "wet");
				if (carpet && !t.trackedWarned) trackBanter(lv, st, f, t);
			} else if (t.state == MUD2 || t.state == MUD1) {
				if (t.drySteps < 3) spawnPrint(lv, f, t, "mud");
				if (carpet && !t.trackedWarned) trackBanter(lv, st, f, t);
				if (++t.drySteps > 14) t.state = t.state == MUD2 ? MUD1 : CLEAN;
			} else if (t.state == SANDY) {
				if (++t.drySteps > 12) t.state = CLEAN;
			}
		}
		if (t.state != prevState) Barefoot.redress(f);

		// Playful surface reactions (generous cooldown so never spammy!)
		if (Life.now >= t.nextReact && Life.free(st) && !Barefoot.posed(f)) {
			ServerPlayer near = lv.getNearestPlayer(f, 14) instanceof ServerPlayer sp ? sp : null;
			if (under.is(Blocks.SLIME_BLOCK)) {
				t.nextReact = Life.now + 400;
				Life.gesture(f, "hop", 18, -1); Life.face(f, st.r, "happy", 70);
				Life.at(f, "playsound minecraft:block.slime_block.step neutral @a[distance=..12] ~ ~ ~ 0.6 1.3");
				if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.slime"), Chatter.Kind.REACT, "happy", "");
			} else if (under.is(Blocks.HONEY_BLOCK)) {
				t.nextReact = Life.now + 500;
				Life.gesture(f, "hop", 24, -1); Life.face(f, st.r, "surprised", 80);
				Barefoot.wiggle(f, 2, ShoePose.MODE_STARTLED);
				Life.at(f, "playsound minecraft:block.honey_block.slide neutral @a[distance=..12] ~ ~ ~ 0.6 1.2");
				if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.honey"), Chatter.Kind.REACT, "surprised", "");
			} else if ((under.is(BlockTags.ICE) || under.is(BlockTags.SNOW)) && !st.r.key.equals("celi")) {
				t.nextReact = Life.now + 900;
				Life.gesture(f, "hop", 18, -1); Life.face(f, st.r, "surprised", 70);
				Barefoot.wiggle(f, 2, ShoePose.MODE_STARTLED);
				if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.cold"), Chatter.Kind.REACT, "surprised", "");
			} else if ((under.is(Blocks.GRAVEL) || under.is(Blocks.COBBLESTONE)) && Duo.live(st) == null && Life.chance(0.08)) {
				t.nextReact = Life.now + 1400;
				SitPose.Rig rig = Barefoot.rig(st.r.key, Seat.part(f, "legr") instanceof net.minecraft.world.entity.Display.ItemDisplay d ? Seat.plain(d) : "");
				if (rig != null) Life.gesture(f, ShoePose.name("stub", rig), 45, -1);
				Life.face(f, st.r, "surprised", 70);
				if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.pebble"), Chatter.Kind.REACT, "surprised", "");
			} else if ((under.is(Blocks.MOSS_BLOCK) || under.is(Blocks.PALE_MOSS_BLOCK) || inBlock.is(Blocks.MOSS_CARPET) || inBlock.is(Blocks.PALE_MOSS_CARPET) || carpet) && Life.chance(0.06)) {
				t.nextReact = Life.now + 2400;
				Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				Life.face(f, st.r, "happy", 90);
				Life.particles(f, "minecraft:happy_villager", 2);
				if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.soft"), Chatter.Kind.REACT, "happy", "");
			}
		}

		// Very rare stubbed toe near chests/bedposts/rocky edges -> 3s hop + cute white toe bandage for the day!
		if (Life.now >= t.nextStub && Life.free(st) && !Barefoot.posed(f) && t.bandageDay != Ties.today() && Life.chance(0.0025)) {
			boolean hazard = false;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				String b = BuiltInRegistries.BLOCK.getKey(lv.getBlockState(at.relative(d)).getBlock()).getPath();
				if (b.contains("chest") || b.contains("bed") || b.contains("cobble")) { hazard = true; break; }
			}
			if (hazard) {
				t.nextStub = Life.now + 24000;
				t.bandageDay = Ties.today();
				SitPose.Rig rig = Barefoot.rig(st.r.key, Seat.part(f, "legr") instanceof net.minecraft.world.entity.Display.ItemDisplay d ? Seat.plain(d) : "");
				if (rig != null) Life.gesture(f, ShoePose.name("stub", rig), 62, -1);
				Life.face(f, st.r, "surprised", 90);
				Barefoot.wiggle(f, 2, ShoePose.MODE_STARTLED);
				Barefoot.redress(f);
				ServerPlayer near = lv.getNearestPlayer(f, 14) instanceof ServerPlayer sp ? sp : null;
				if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.stub"), Chatter.Kind.REACT, "surprised", "");
			}
		}
	}

	private static void trackBanter(ServerLevel lv, Life.S st, TamableAnimal f, Track t) {
		t.trackedWarned = true;
		ServerPlayer near = lv.getNearestPlayer(f, 14) instanceof ServerPlayer sp ? sp : null;
		if (near != null && Chatter.quiet(near)) {
			Life.face(f, st.r, "blush", 90);
			Words.say(near, f, Barefoot.word(st.r.key, "sh.tracks"), Chatter.Kind.REACT, "blush", "");
		}
	}

	private static void spawnPrint(ServerLevel lv, TamableAnimal f, Track t, String kind) {
		if (PRINTS.size() >= MAX_PRINTS) { Print old = PRINTS.remove(0); if (old.p != null) old.p.discard(); }
		t.leftStep = !t.leftStep;
		float yaw = f.yBodyRot;
		Vec3 at = f.position().add(Seat.turned(new org.joml.Vector3f(t.leftStep ? 0.11f : -0.11f, 0.015f, 0f), yaw));
		Props.Prop p = Seat.prop(lv, at, yaw, Props.stack("bm:footprint_" + kind));
		if (p == null) return;
		p.landed = true;
		Seat.turn(p.e, new Quaternionf(), 0.24f, 0);
		Print pr = new Print(); pr.p = p; pr.until = Life.now + 120; // ~6 seconds
		PRINTS.add(pr);
	}

	private static void idleHabits(ServerLevel lv, Life.S st, TamableAnimal f, Track t, BlockPos at, BlockState inBlock, BlockState under) {
		// Heated floor mat check on rainy nights / cold biomes
		Rooms.Live live = Duo.live(st);
		if (live != null && live.scan != null && live.task.isEmpty() && Life.free(st) && (lv.isRaining() || lv.getBiome(at).value().getBaseTemperature() < 0.3f) && Life.now >= t.nextReact) {
			if (heatedMat(lv, at)) {
				t.nextReact = Life.now + 3600;
				Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				Life.face(f, st.r, "happy", 100);
				ServerPlayer near = lv.getNearestPlayer(f, 14) instanceof ServerPlayer sp ? sp : null;
				if (near != null && Chatter.quiet(near)) Words.say(near, f, Barefoot.word(st.r.key, "sh.warm"), Chatter.Kind.REACT, "happy", "");
				return;
			}
		}

		// Sleepover "Cold Toes!" banter between barefoot roommates/guests
		if (live != null && live.over && Life.now >= t.nextColdToe && Life.chance(0.02)) {
			ServerPlayer near = lv.getNearestPlayer(f, 14) instanceof ServerPlayer sp ? sp : null;
			if (near != null && Chatter.quiet(near)) {
				for (Rooms.Live o : Rooms.LIVE.values()) {
					if (o != live && o.host != null && o.host.level() == lv && o.host.distanceTo(f) < 4.5 && Barefoot.bare(o.host)) {
						t.nextColdToe = Life.now + 6000;
						Barefoot.wiggle(f, 2, ShoePose.MODE_STARTLED);
						Life.gesture(f, "hop", 16, o.host.getId());
						String w = Barefoot.word(st.r.key, "sh.coldtoes");
						if (w != null) Words.say(near, f, w.replace("{other}", o.info().name()), Chatter.Kind.PACK, "surprised", "");
						return;
					}
				}
			}
		}

		// Cozy standing/seated idle micro-habits (sole-on-calf rub, tiptoe stretch, seated foot-over-knee)
		if (Life.now < t.nextHabit || !Life.free(st) || st.moveTo != null || !Life.chance(0.035)) return;
		SitPose.Rig rig = Barefoot.rig(st.r.key, Seat.part(f, "legr") instanceof net.minecraft.world.entity.Display.ItemDisplay d ? Seat.plain(d) : "");
		if (rig == null) return;
		t.nextHabit = Life.now + 900 + Rooms.rnd(1200);
		if (f.isInSittingPose() || f.isOrderedToSit()) {
			Life.gesture(f, ShoePose.name("cross", rig), 146, -1);
			Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
		} else if (Life.chance(0.5)) {
			Life.gesture(f, ShoePose.name("rub", rig), 62, -1);
		} else {
			Life.gesture(f, ShoePose.name("tiptoe", rig), 78, -1);
			Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
		}
	}

	/** (RoomShoes.live) post-adventure sore feet recovery or seeking a heated floor mat */
	static boolean homeRoutine(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (RoomShoes.disabled() || l.host == null || !Barefoot.goes(l.r.key)) return false;
		Track t = STATE.get(l.host);
		// Post-adventure sore feet: kick shoes off & rub sore arches right away!
		if (t != null && t.sore && Barefoot.bare(l.host) && !Barefoot.posed(l.host) && Life.free(st) && l.task.isEmpty()) {
			t.sore = false;
			SitPose.Rig rig = Barefoot.rig(l.r.key, Seat.part(l.host, "legr") instanceof net.minecraft.world.entity.Display.ItemDisplay d ? Seat.plain(d) : "");
			if (rig != null) {
				Life.gesture(l.host, ShoePose.name("cross", rig), 146, -1);
				Barefoot.wiggle(l.host, 2, ShoePose.MODE_SPLAY);
				if (near != null && near.distanceTo(l.host) < 14 && Chatter.quiet(near)) Words.say(near, l.host, Barefoot.word(l.r.key, "sh.sore"), Chatter.Kind.REACT, "happy", "");
				return true;
			}
		}
		// Heated floor mat seeking on rainy nights or in cold biomes
		if (Barefoot.bare(l.host) && l.scan != null && l.task.isEmpty() && Life.free(st) && (lv.isRaining() || lv.getBiome(l.host.blockPosition()).value().getBaseTemperature() < 0.3f) && Life.chance(0.06)) {
			for (BlockPos c : l.scan.cells) if (heatedMat(lv, c) && c.distSqr(l.host.blockPosition()) > 2) {
				Rooms.task(l, st, "ft:rug", null, Vec3.atBottomCenterOf(c).add(0, 0.0625, 0), 180);
				return true;
			}
		}
		return false;
	}

	// ================================================================ player interactions (Barefoot.clicks)
	static boolean clicked(ServerPlayer p, Entity target, ItemStack held) {
		if (RoomShoes.disabled() || held.isEmpty() || ChaosGem.bmId(held) != null) return false;
		// Locate closest eligible follower
		Life.S st = null; double bd = 2.5 * 2.5;
		for (Life.S o : Life.STATES.values()) {
			if (o.f.level() != p.level() || o.f.isRemoved() || !Barefoot.goes(o.r.key)) continue;
			double d = o.f == target || target.getVehicle() == o.f ? 0 : target instanceof Interaction ? target.distanceToSqr(o.f) : 1e9;
			if (d < bd) { bd = d; st = o; }
		}
		if (st == null || st.f.getOwner() != p && !Rooms.yours(p, st.f)) return false;
		TamableAnimal f = st.f;
		if (!Barefoot.bare(f)) return false;
		String me = p.getUUID().toString();
		Track t = of(f);

		// 1. Feather Tickle! (while seated, lounging, sunbathing, or napping barefoot)
		if (held.is(Items.FEATHER)) {
			boolean relaxed = f.isInSittingPose() || f.isOrderedToSit() || st.lying != 0 || Lounge.on(st) || Barefoot.posed(f) || FootSpa.active(f);
			if (!relaxed) {
				p.sendOverlayMessage(Component.literal("Wait until " + st.r.name + " is sitting or lounging barefoot.").withColor(0xC8B090));
				return true;
			}
			Barefoot.wiggle(f, 3, ShoePose.MODE_STARTLED);
			if (st.lying == 0 && !Barefoot.posed(f)) Life.gesture(f, "laugh", 50, p.getId());
			Life.face(f, st.r, "happy", 100);
			Life.particles(f, "minecraft:heart", 3);
			Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..10] ~ ~ ~ 0.45 1.75");
			Words.say(p, f, Barefoot.word(st.r.key, "sh.tickle"), Chatter.Kind.ANSWER, "happy", "");
			if (t.lastTickleDay != Ties.today()) {
				t.lastTickleDay = (int) Ties.today();
				Memory.gain(st, 2); Hearts.feel(st, 5);
				Speech.note(p, f, Component.literal("+2 bond").withColor(0xFFAAD8));
			}
			return true;
		}

		// 2. Warm Foot Cream / Lotion (Honey Bottle on seated/lounging barefoot follower)
		if (held.is(Items.HONEY_BOTTLE)) {
			if (st.lying != 0) { p.sendOverlayMessage(Component.literal(st.r.name + " is asleep.").withColor(0xC8B090)); return true; }
			if (!p.getAbilities().instabuild) { held.shrink(1); Decor.give(p, new ItemStack(Items.GLASS_BOTTLE)); }
			t.sore = false;
			Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
			Life.face(f, st.r, "happy", 110);
			Life.particles(f, "minecraft:happy_villager", 4);
			Life.at(f, "playsound minecraft:item.bottle.empty neutral @a[distance=..10] ~ ~ ~ 0.4 1.5");
			if (!Barefoot.posed(f) && !Care.on(st) && Care.can(st)) Care.begin(st, "cream", null);
			Words.say(p, f, Barefoot.word(st.r.key, "sh.lotion"), Chatter.Kind.ANSWER, "happy", "");
			if (t.lastLotionDay != Ties.today()) {
				t.lastLotionDay = (int) Ties.today();
				Memory.gain(st, 3); Hearts.feel(st, 8);
				Speech.note(p, f, Component.literal("+3 bond").withColor(0xFFD888));
			}
			return true;
		}

		// 3. Player-Chosen Polish (Any Vanilla Dye! Second dye = two-tone alternating toes! White Dye while painted = French Tips!)
		String dyePath = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
		if (DYE_RGB.containsKey(dyePath)) {
			if (st.lying != 0) { p.sendOverlayMessage(Component.literal(st.r.name + " is asleep.").withColor(0xC8B090)); return true; }
			int cur = RoomShoes.polish(me, st.r.key);
			int rgb = DYE_RGB.get(dyePath);
			String cname = dyePath.replace("_dye", "").replace('_', ' ');
			if (dyePath.equals("white_dye") && cur != 0 && RoomShoes.finish(me, st.r.key) != 1) {
				// Crisp French Tips over existing polish!
				if (!p.getAbilities().instabuild) held.shrink(1);
				RoomShoes.setFinish(me, st.r.key, 1);
				Barefoot.redress(f);
				Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				Life.face(f, st.r, "happy", 90);
				Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..10] ~ ~ ~ 0.4 1.7");
				Words.say(p, f, Barefoot.word(st.r.key, "sh.finish"), Chatter.Kind.ANSWER, "happy", "");
				p.sendOverlayMessage(Component.literal(st.r.name + " now has French-tip toenails!").withColor(0xFFF4F8));
				return true;
			}
			if (!p.getAbilities().instabuild) held.shrink(1);
			if (cur != 0 && cur != rgb && RoomShoes.second(me, st.r.key, cur) == cur) {
				// Second dye creates two-tone alternating-toe design!
				RoomShoes.setSecond(me, st.r.key, rgb);
				if (!Barefoot.posed(f)) Barefoot.nails(f, cur, f.yBodyRot);
				else Barefoot.redress(f);
				Words.say(p, f, Rooms.with(Barefoot.word(st.r.key, "sh.dye"), "{color}", cname + " two-tone"), Chatter.Kind.ANSWER, "happy", "");
				p.sendOverlayMessage(Component.literal(st.r.name + " is painting a two-tone " + cname + " design!").withColor(rgb));
			} else {
				RoomShoes.setPolishPublic(me, st.r.key, rgb);
				RoomShoes.setSecond(me, st.r.key, 0);
				if (!Barefoot.posed(f)) Barefoot.nails(f, rgb, f.yBodyRot);
				else Barefoot.redress(f);
				Words.say(p, f, Rooms.with(Barefoot.word(st.r.key, "sh.dye"), "{color}", cname), Chatter.Kind.ANSWER, "happy", "");
				p.sendOverlayMessage(Component.literal(st.r.name + " is painting her toenails " + cname + "!").withColor(rgb));
			}
			return true;
		}

		// 4. Special Nail Topcoats (plain right-click while barefoot)
		if (!p.isShiftKeyDown()) {
			if (held.is(Items.GLOW_INK_SAC)) {
				if (!p.getAbilities().instabuild) held.shrink(1);
				if (RoomShoes.polish(me, st.r.key) == 0) RoomShoes.setPolishPublic(me, st.r.key, 0x80F8E8);
				RoomShoes.setFinish(me, st.r.key, 2);
				Barefoot.redress(f); Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				Life.particles(f, "minecraft:glow", 6);
				Life.at(f, "playsound minecraft:item.glow_ink_sac.use neutral @a[distance=..10] ~ ~ ~ 0.6 1.3");
				Words.say(p, f, Barefoot.word(st.r.key, "sh.finish"), Chatter.Kind.ANSWER, "happy", "");
				p.sendOverlayMessage(Component.literal(st.r.name + " now has glow-in-the-dark toenails!").withColor(0x88FFF0));
				return true;
			}
			if (held.is(Items.AMETHYST_SHARD) && RoomShoes.polish(me, st.r.key) != 0) {
				if (!p.getAbilities().instabuild) held.shrink(1);
				RoomShoes.setFinish(me, st.r.key, 3);
				Barefoot.redress(f); Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				Life.particles(f, "minecraft:end_rod", 5);
				Life.at(f, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..10] ~ ~ ~ 0.6 1.6");
				Words.say(p, f, Barefoot.word(st.r.key, "sh.finish"), Chatter.Kind.ANSWER, "happy", "");
				p.sendOverlayMessage(Component.literal(st.r.name + " added a glitter topcoat!").withColor(0xE8B8FF));
				return true;
			}
			if (held.is(Items.QUARTZ) && RoomShoes.polish(me, st.r.key) != 0) {
				if (!p.getAbilities().instabuild) held.shrink(1);
				RoomShoes.setFinish(me, st.r.key, 1);
				Barefoot.redress(f); Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				Life.at(f, "playsound minecraft:item.brush.brushing.generic neutral @a[distance=..10] ~ ~ ~ 0.4 1.7");
				Words.say(p, f, Barefoot.word(st.r.key, "sh.finish"), Chatter.Kind.ANSWER, "happy", "");
				p.sendOverlayMessage(Component.literal(st.r.name + " now has French tips!").withColor(0xFFFFFF));
				return true;
			}
		}

		// 5. Expanded Barefoot Jewelry (sneak + right-click while barefoot; shears removes & returns!)
		if (held.is(Items.SHEARS)) {
			int curJ = RoomShoes.jewel(me, st.r.key);
			boolean hasBell = RoomShoes.bell(me, st.r.key);
			if (curJ == 0 && !hasBell) return false;
			Item back = switch (curJ) { case 1 -> Items.GOLD_INGOT; case 2 -> Items.NAUTILUS_SHELL; case 3 -> Items.AMETHYST_SHARD; case 4 -> Items.IRON_NUGGET; case 5 -> Items.PINK_PETALS; case 6 -> Items.IRON_CHAIN; case 7 -> Items.PAPER; default -> null; };
			RoomShoes.setJewel(me, st.r.key, 0);
			RoomShoes.setBell(me, st.r.key, false);
			Barefoot.redress(f);
			Life.at(f, "playsound minecraft:entity.sheep.shear neutral @a[distance=..14] ~ ~ ~ 0.7 1.4");
			if (!p.getAbilities().instabuild && back != null) Decor.give(p, new ItemStack(back));
			if (!p.getAbilities().instabuild && hasBell) Decor.give(p, new ItemStack(Items.GOLD_NUGGET));
			return true;
		}
		if (p.isShiftKeyDown()) {
			if (held.is(Items.BELL) || held.is(Items.GOLD_NUGGET)) {
				boolean next = !RoomShoes.bell(me, st.r.key);
				RoomShoes.setBell(me, st.r.key, next);
				if (next && !p.getAbilities().instabuild) held.shrink(1);
				Barefoot.redress(f);
				Life.at(f, "playsound minecraft:block.note_block.bell neutral @a[distance=..12] ~ ~ ~ 0.6 1.8");
				p.sendOverlayMessage(Component.literal(st.r.name + (next ? "'s anklet now jingles softly on every step!" : "'s anklet bell removed.")).withColor(0xFFE078));
				return true;
			}
			int j = 0; String label = "";
			if (held.is(Items.PRISMARINE_SHARD) || held.is(Items.NAUTILUS_SHELL)) { j = 2; label = "Sea-Glass & Shell Anklet"; }
			else if (held.is(Items.AMETHYST_SHARD)) { j = 3; label = "Beaded Crystal Anklet & Gem Toe Ring"; }
			else if (held.is(Items.IRON_NUGGET) || held.is(Items.QUARTZ)) { j = 4; label = "Silver Ankle Cuff & Double Toe Ring"; }
			else if (held.is(Items.DANDELION) || held.is(Items.PINK_PETALS) || held.is(Items.AZURE_BLUET)) { j = 5; label = "Woven Flower-Chain Anklet"; }
			else if (held.is(Items.IRON_CHAIN)) { j = 6; label = "Jeweled Barefoot Sandals"; }
			else if ((held.is(Items.PAPER) || held.is(Items.STRING)) && st.r.key.equals("celi")) { j = 7; label = "Athletic Ankle Tape Wrap"; }
			if (j != 0) {
				if (!p.getAbilities().instabuild) held.shrink(1);
				RoomShoes.setJewel(me, st.r.key, j);
				if (j == 5) { RoomShoes.data.flowerDay.put(me + "|" + st.r.key, Ties.today()); RoomShoes.dirty = true; }
				Barefoot.redress(f);
				Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
				Life.face(f, st.r, "happy", 90);
				Life.at(f, "playsound minecraft:item.armor.equip_gold neutral @a[distance=..12] ~ ~ ~ 0.7 1.5");
				Words.say(p, f, Barefoot.word(st.r.key, "sh.jewel"), Chatter.Kind.ANSWER, "happy", "");
				p.sendOverlayMessage(Component.literal(st.r.name + " put on the " + label + "!").withColor(0xFFE498));
				return true;
			}
		}
		return false;
	}
}
