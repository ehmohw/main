package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;

/**
 * [feet] FOOT BATHS, PIER-DANGLING, CAMPFIRE WARMING & SPA NIGHT PEDICURES.
 * Strictly gated by RoomShoes.disabled() (/bmcompanion lounge off) and removed whole by bombs_away.py.
 */
final class FootSpa {
	private FootSpa() {}

	// ---- player-infused cauldron scents ("floral", "honey", "salt")
	private static final class Scent { String kind; int until; }
	private static final Map<BlockPos, Scent> SCENTS = new HashMap<>();

	private enum Mode { SOAK, TOWEL, PIER, FIRE, REST }
	private static final class Session {
		Life.S st; Rooms.Live live; Mode mode; BlockPos seat, focus; Vec3 spot; float yaw;
		int since = Life.now, until, phase; boolean hot, cold; String scent = "";
		Props.Prop towel;
	}
	private static final Map<TamableAnimal, Session> ACTIVE = new WeakHashMap<>();
	private static final Map<TamableAnimal, Integer> COOL = new WeakHashMap<>();

	static boolean active(TamableAnimal f) { return f != null && ACTIVE.containsKey(f); }

	private static boolean isFlower(ItemStack it) {
		if (it.is(Items.PINK_PETALS)) return true;
		String p = BuiltInRegistries.ITEM.getKey(it.getItem()).getPath();
		return p.contains("tulip") || p.contains("rose") || p.contains("orchid") || p.contains("daisy") || p.contains("lilac") || p.contains("peony") || p.contains("sunflower") || p.contains("poppy") || p.contains("dandelion") || p.contains("cornflower") || p.contains("lily") || p.contains("wildflower") || p.contains("blossom") || p.contains("allium") || p.contains("bluet") || p.contains("torchflower") || p.contains("eyeblossom");
	}
	static void init() {
		net.fabricmc.fabric.api.event.player.UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(level instanceof ServerLevel lv)
				|| hand != InteractionHand.MAIN_HAND || p.isSpectator() || RoomShoes.disabled()) return InteractionResult.PASS;
			BlockPos b = hit.getBlockPos();
			BlockState s = lv.getBlockState(b);
			if (!s.is(Blocks.WATER_CAULDRON) || s.getValue(LayeredCauldronBlock.LEVEL) < 3) return InteractionResult.PASS;
			ItemStack held = p.getItemInHand(hand);
			String kind = null; String label = null;
			if (isFlower(held)) { kind = "floral"; label = "flower petals"; }
			else if (held.is(Items.HONEY_BOTTLE)) { kind = "honey"; label = "warm honey"; }
			else if (held.is(Items.KELP) || held.is(Items.SEA_PICKLE)) { kind = "salt"; label = "sea-salt botanicals"; }
			if (kind == null) return InteractionResult.PASS;
			if (!p.getAbilities().instabuild) {
				boolean bottle = held.is(Items.HONEY_BOTTLE);
				held.shrink(1);
				if (bottle) Decor.give(p, new ItemStack(Items.GLASS_BOTTLE));
			}
			Scent sc = new Scent(); sc.kind = kind; sc.until = Life.now + 24000;
			SCENTS.put(b.immutable(), sc);
			Life.at(p, "playsound minecraft:entity.generic.splash neutral @a[distance=..10] ~ ~ ~ 0.45 1.5");
			String pt = kind.equals("floral") ? "minecraft:cherry_leaves" : kind.equals("honey") ? "minecraft:wax_on" : "minecraft:bubble_pop";
			Life.at(p, "execute positioned " + (b.getX() + 0.5) + " " + (b.getY() + 1.0) + " " + (b.getZ() + 0.5) + " run particle " + pt + " ~ ~ ~ 0.25 0.1 0.25 0.02 10");
			p.sendOverlayMessage(Component.literal("Infused the foot-soak cauldron with " + label + "!").withColor(0xA8F0D8));
			return InteractionResult.SUCCESS;
		});
	}

	static void stopping() { clearAll(); }
	static int clearAll() {
		int n = ACTIVE.size();
		for (Session s : List.copyOf(ACTIVE.values())) finish(s, false);
		ACTIVE.clear(); COOL.clear(); SCENTS.clear();
		return n;
	}

	private static boolean seatBlock(BlockState s) {
		return s.getBlock() instanceof StairBlock || s.getBlock() instanceof SlabBlock;
	}
	private static boolean hotUnder(BlockState under) {
		if (under.is(Blocks.MAGMA_BLOCK)) return true;
		if (under.getBlock() instanceof CampfireBlock) return under.getValue(CampfireBlock.LIT);
		return false;
	}
	private static boolean coldUnder(BlockState under) {
		return under.is(Blocks.PACKED_ICE) || under.is(Blocks.BLUE_ICE);
	}
	private static boolean taken(BlockPos seat, TamableAnimal self) {
		for (Session s : ACTIVE.values()) if (s.st.f != self && seat.equals(s.seat)) return true;
		return false;
	}

	/** (RoomShoes.live) barefoot at home: look for foot-soak cauldron, indoor pier, or warm hearth campfire */
	static boolean homeRoutine(ServerLevel lv, Rooms.Live l, Life.S st, ServerPlayer near) {
		if (RoomShoes.disabled() || l.scan == null || !Barefoot.off(st.f) || !Barefoot.bare(st.f)) return false;
		if (ACTIVE.containsKey(st.f) || Barefoot.posed(st.f) || st.lying != 0 || !l.task.isEmpty()) return false;
		if (Life.now < COOL.getOrDefault(st.f, 0)) return false;
		if (near == null || near.distanceTo(st.f) > 22) return false;
		if (ThreadLocalRandom.current().nextInt(14) != 0) return false;

		// 1) Foot Soak Station: stair/slab directly adjacent to a full water cauldron!
		for (BlockPos c : l.scan.cells) {
			BlockState cs = lv.getBlockState(c);
			if (!cs.is(Blocks.WATER_CAULDRON) || cs.getValue(LayeredCauldronBlock.LEVEL) < 3) continue;
			boolean hot = hotUnder(lv.getBlockState(c.below()));
			boolean cold = coldUnder(lv.getBlockState(c.below()));
			// Celi adores cold plunges; others prefer warm/hot or plain water
			if (cold && !l.r.key.equals("celi") && !Life.chance(0.15)) continue;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos seat = c.relative(d);
				if (!seatBlock(lv.getBlockState(seat)) || !lv.getBlockState(seat.above()).isAir() || taken(seat, st.f)) continue;
				begin(lv, l, st, Mode.SOAK, seat.immutable(), c.immutable(), hot, cold);
				return true;
			}
		}

		// 2) Campfire Barefoot Warming (hearth indoors, or cool biome / dusk)
		boolean cool = lv.getBiome(st.f.blockPosition()).value().getBaseTemperature() < 0.6f || lv.isRaining() || lv.isDarkOutside();
		if (cool || Life.chance(0.35)) {
			for (BlockPos c : l.scan.cells) {
				BlockState cs = lv.getBlockState(c);
				if (!(cs.getBlock() instanceof CampfireBlock) || !cs.getValue(CampfireBlock.LIT)) continue;
				for (Direction d : Direction.Plane.HORIZONTAL) {
					BlockPos spot = c.relative(d, 2);
					if (l.scan.stands.contains(spot) && !taken(spot, st.f)) {
						begin(lv, l, st, Mode.FIRE, spot.immutable(), c.immutable(), true, false);
						return true;
					}
				}
			}
		}

		// 3) Indoor Dock / Pool Pier Foot-Dangling (slab/stair/plank ledge next to water)
		for (BlockPos c : l.scan.cells) {
			if (!lv.getFluidState(c).is(FluidTags.WATER)) continue;
			for (Direction d : Direction.Plane.HORIZONTAL) {
				BlockPos ledge = c.relative(d);
				BlockState ls = lv.getBlockState(ledge);
				if ((seatBlock(ls) || ls.is(net.minecraft.tags.BlockTags.PLANKS)) && lv.getBlockState(ledge.above()).isAir() && !taken(ledge, st.f)) {
					begin(lv, l, st, Mode.PIER, ledge.immutable(), c.immutable(), false, false);
					return true;
				}
			}
		}
		return false;
	}

	private static void begin(ServerLevel lv, Rooms.Live l, Life.S st, Mode mode, BlockPos seat, BlockPos focus, boolean hot, boolean cold) {
		Session s = new Session();
		s.st = st; s.live = l; s.mode = mode; s.seat = seat; s.focus = focus; s.hot = hot; s.cold = cold;
		Scent sc = SCENTS.get(focus);
		if (sc != null && sc.until > Life.now) s.scent = sc.kind;
		Vec3 at = Vec3.atBottomCenterOf(seat);
		double yOff = lv.getBlockState(seat).getCollisionShape(lv, seat).isEmpty() ? 0 : Math.min(0.55, lv.getBlockState(seat).getCollisionShape(lv, seat).max(Direction.Axis.Y));
		s.spot = mode == Mode.FIRE ? at : at.add(0, yOff, 0);
		s.yaw = Care.toward(s.spot, Vec3.atCenterOf(focus));
		s.until = Life.now + 380 + ThreadLocalRandom.current().nextInt(260);
		ACTIVE.put(st.f, s);
		COOL.put(st.f, Life.now + 4200 + ThreadLocalRandom.current().nextInt(2400));
		Life.begin(st, "room", 0);
		Life.go(st, Vec3.atBottomCenterOf(seat), 0.5, 0.65);
	}

	/** (Barefoot.tick) drive active foot soaks, pier dangling, campfire warming, and ambient scent particles */
	static void tick() {
		if (RoomShoes.disabled()) { if (!ACTIVE.isEmpty()) clearAll(); return; }
		if (Life.now % 35 == 0 && !SCENTS.isEmpty()) {
			SCENTS.entrySet().removeIf(e -> Life.now >= e.getValue().until);
			if (Life.server != null) {
				for (var e : SCENTS.entrySet()) {
					BlockPos b = e.getKey();
					String pt = e.getValue().kind.equals("floral") ? "minecraft:cherry_leaves" : e.getValue().kind.equals("honey") ? "minecraft:wax_on" : "minecraft:bubble_pop";
					for (ServerLevel lv : Life.server.getAllLevels()) {
						if (lv.isLoaded(b) && lv.getBlockState(b).is(Blocks.WATER_CAULDRON)) {
							lv.getServer().getCommands().performPrefixedCommand(
								lv.getServer().createCommandSourceStack().withSuppressedOutput().withLevel(lv),
								"particle " + pt + " " + (b.getX() + 0.5) + " " + (b.getY() + 0.98) + " " + (b.getZ() + 0.5) + " 0.2 0.04 0.2 0.01 2");
							break;
						}
					}
				}
			}
		}

		// Outdoor pier-dangling & campfire warming while paused barefoot outdoors
		if (Life.now % 60 == 23) scanOutdoors();
		if (Life.now % 40 == 9) whims();

		for (Session s : List.copyOf(ACTIVE.values())) {
			TamableAnimal f = s.st.f;
			if (f.isRemoved() || !f.isAlive() || !(f.level() instanceof ServerLevel lv) || f.getTarget() != null || s.st.lying != 0 || !feet(f)) {
				finish(s, false); continue;
			}
			// Phase 0: walking to seat/spot
			if (s.phase == 0) {
				if (f.position().distanceTo(Vec3.atBottomCenterOf(s.seat)) > 1.35) {
					if (Life.now - s.since > 260) { finish(s, false); continue; }
					if (s.st.moveTo == null) Life.go(s.st, Vec3.atBottomCenterOf(s.seat), 0.5, 0.65);
					continue;
				}
				s.phase = 1;
				s.st.moveTo = null; f.getNavigation().stop();
				f.addTag("bm.lfz");
				f.snapTo(s.spot.x, s.spot.y, s.spot.z, s.yaw, 0);
				Life.hold(s.st, s.yaw, Math.max(80, s.until - Life.now));
				SitPose.Rig rig = rigOf(s.st);
				if (s.mode == Mode.FIRE && rig != null) Life.gesture(f, ShoePose.name("firewarm", rig), s.until - Life.now, -1);
				else if (s.mode == Mode.REST && rig != null) Life.gesture(f, ShoePose.name("rest", rig), s.until - Life.now, -1);
				else Life.gesture(f, "sit", s.until - Life.now, -1);
				Barefoot.wiggle(f, 3, ShoePose.MODE_NORMAL);
				sayStart(lv, s);
				if (s.mode == Mode.SOAK) FootSteps.clean(f);
				continue;
			}

			// Phase 1: soaking / pier-dangling / campfire warming
			if (s.phase == 1) {
				Life.hold(s.st, s.yaw, 30);
				int elapsed = Life.now - s.since;
				if (s.mode == Mode.SOAK) {
					if (elapsed % 18 == 0) {
						String cpos = (s.focus.getX() + 0.5) + " " + (s.focus.getY() + 0.95) + " " + (s.focus.getZ() + 0.5);
						Life.at(f, "particle minecraft:bubble_pop " + cpos + " 0.22 0.05 0.22 0.02 3");
						if (s.hot) Life.at(f, "particle minecraft:campfire_cosy_smoke " + cpos + " 0.15 0.1 0.15 0.01 1");
						if (s.cold) Life.at(f, "particle minecraft:snowflake " + cpos + " 0.2 0.08 0.2 0.01 2");
					}
					if (elapsed % 45 == 0) {
						Life.at(f, "playsound minecraft:entity.generic.splash neutral @a[distance=..10] ~ ~ ~ 0.16 1.5");
						Barefoot.wiggle(f, 2, s.cold && !s.st.r.key.equals("celi") ? ShoePose.MODE_STARTLED : ShoePose.MODE_NORMAL);
					}
				} else if (s.mode == Mode.PIER) {
					if (elapsed % 32 == 0) {
						String wpos = (s.focus.getX() + 0.5) + " " + (s.focus.getY() + 0.92) + " " + (s.focus.getZ() + 0.5);
						Life.at(f, "particle minecraft:splash " + wpos + " 0.25 0.05 0.25 0.05 5");
						Life.at(f, "playsound minecraft:entity.generic.splash neutral @a[distance=..12] ~ ~ ~ 0.18 1.4");
						Barefoot.wiggle(f, 2, ShoePose.MODE_NORMAL);
					}
				} else if (s.mode == Mode.FIRE) {
					if (elapsed % 40 == 0) {
						Barefoot.wiggle(f, 2, ShoePose.MODE_SPLAY);
						Life.face(f, s.st.r, "happy", 60);
					}
				}
				if (Life.now >= s.until) {
					if (s.mode == Mode.SOAK) {
						// Transition into short towel-drying animation!
						FootSteps.wet(f, 220, 4);
						s.phase = 2;
						s.until = Life.now + 75;
						SitPose.Rig rig = rigOf(s.st);
						if (rig != null) Life.gesture(f, ShoePose.name("towel", rig), 75, -1);
						s.towel = Seat.prop(lv, f.position().add(0, 0.35, 0), s.yaw, new ItemStack(BuiltInRegistries.ITEM.getValue(net.minecraft.resources.Identifier.withDefaultNamespace("white_wool"))));
						if (s.towel != null && s.towel.e != null) Seat.turn(s.towel.e, new Quaternionf(), 0.18f, 0);
						ServerPlayer near = lv.getNearestPlayer(f, 14) instanceof ServerPlayer sp ? sp : null;
						if (near != null && !Chatter.hushed(near)) Words.say(near, f, Barefoot.word(s.st.r.key, "sh.towel_dry"), Chatter.Kind.REACT, "happy", "");
					} else {
						if (s.mode == Mode.PIER) FootSteps.wet(f, 260, 4);
						finish(s, true);
					}
				}
				continue;
			}

			// Phase 2: towel-drying after foot bath
			if (s.phase == 2) {
				Life.hold(s.st, s.yaw, 20);
				if (Life.now % 16 == 0) Life.at(f, "playsound minecraft:block.wool.hit neutral @a[distance=..8] ~ ~ ~ 0.22 1.5");
				if (Life.now >= s.until) {
					FootSteps.clean(f);
					finish(s, true);
				}
			}
		}
	}

	private static void scanOutdoors() {
		for (Life.S st : Life.STATES.values()) {
			TamableAnimal f = st.f;
			if (f.isRemoved() || !f.isAlive() || !(f.level() instanceof ServerLevel lv)) continue;
			if (!Barefoot.goes(st.r.key) || Barefoot.isMaleFoot(Footwear.who(st), st.r.key) || !feet(f) || Barefoot.posed(f) || Footwear.swapping(f) || WHIMS.get(f) instanceof Whim w && w.play) continue;
			if (ACTIVE.containsKey(f) || Duo.live(st) != null || !Life.free(st) || st.lying != 0) continue;
			if (Life.now < COOL.getOrDefault(f, 0)) continue;
			BlockPos pos = f.blockPosition();
			// Check nearby pier/dock ledge next to water OR lit campfire
			int far = WHIMS.containsKey(f) ? 6 : 4;
			for (int dx = -far; dx <= far; dx++) for (int dz = -far; dz <= far; dz++) {
				BlockPos p = pos.offset(dx, 0, dz);
				BlockState bs = lv.getBlockState(p);
				if (bs.getBlock() instanceof CampfireBlock && bs.getValue(CampfireBlock.LIT) && (lv.isDarkOutside() || lv.getBiome(pos).value().getBaseTemperature() < 0.65f)) {
					for (Direction d : Direction.Plane.HORIZONTAL) {
						BlockPos seat = p.relative(d, 2);
						if (lv.getBlockState(seat).isAir() && lv.getBlockState(seat.below()).isFaceSturdy(lv, seat.below(), Direction.UP) && !taken(seat, f)) {
							begin(lv, null, st, Mode.FIRE, seat.immutable(), p.immutable(), true, false);
							return;
						}
					}
				}
				// (5.4: any bank will do: on the edge of it, with the water a step down)
				BlockPos u = p.below();
				if (WHIMS.containsKey(f) && bs.getCollisionShape(lv, p).isEmpty() && bs.getFluidState().isEmpty() && lv.getBlockState(u).isFaceSturdy(lv, u, Direction.UP) && !taken(p, f)) for (Direction d : Direction.Plane.HORIZONTAL) if (lv.getFluidState(u.relative(d)).is(FluidTags.WATER) && lv.getFluidState(p.relative(d)).isEmpty() && lv.getBlockState(p.relative(d)).getCollisionShape(lv, p.relative(d)).isEmpty()) {
					begin(lv, null, st, Mode.PIER, p.immutable(), u.relative(d).immutable(), spring(lv, u.relative(d)), false);
					ACTIVE.get(f).spot = Vec3.atBottomCenterOf(p).add(d.getStepX() * 0.3, 0, d.getStepZ() * 0.3); return;
				}
				if ((seatBlock(bs) || bs.is(net.minecraft.tags.BlockTags.PLANKS)) && lv.getBlockState(p.above()).isAir() && !taken(p, f)) {
					for (Direction d : Direction.Plane.HORIZONTAL) {
						BlockPos w = p.relative(d);
						if (lv.getFluidState(w).is(FluidTags.WATER) || lv.getFluidState(w.below()).is(FluidTags.WATER)) {
							begin(lv, null, st, Mode.PIER, p.immutable(), w.immutable(), false, false);
							return;
						}
					}
				}
			}
			if (WHIMS.get(f) instanceof Whim w && w.why.equals("lush") && lv.getBlockState(pos.below()).isFaceSturdy(lv, pos.below(), Direction.UP)) { begin(lv, null, st, Mode.REST, pos.immutable(), pos.relative(Direction.from2DDataValue(Rooms.rnd(4))).immutable(), false, false); return; }
		}
	}

	private static void sayStart(ServerLevel lv, Session s) {
		ServerPlayer near = lv.getNearestPlayer(s.st.f, 16) instanceof ServerPlayer sp ? sp : null;
		if (near == null || Chatter.hushed(near)) return;
		String key = s.st.r.key;
		String line = switch (s.mode) {
			case SOAK -> !s.scent.isEmpty() ? Barefoot.word(key, "sh.soak_scent")
				: s.hot ? Barefoot.word(key, "sh.soak_hot")
				: s.cold ? Barefoot.word(key, "sh.soak_cold")
				: Barefoot.word(key, "sh.soak");
			case PIER -> Barefoot.word(key, s.hot ? "sh.spring" : "sh.pier");
			case FIRE -> Barefoot.word(key, "sh.firewarm");
			case REST -> Barefoot.word(key, "sh.lush");
			default -> null;
		};
		if (line != null && !line.isEmpty()) Words.say(near, s.st.f, line, Chatter.Kind.REACT, "happy", "");
	}

	private static void finish(Session s, boolean happy) {
		ACTIVE.remove(s.st.f);
		if (s.towel != null) { s.towel.discard(); s.towel = null; }
		if (!s.st.f.isRemoved()) {
			if (s.st.lying == 0 && !Trance.active(s.st.f) && !Barefoot.posed(s.st.f)) s.st.f.removeTag("bm.lfz");
			if (!Trance.active(s.st.f)) Life.gesture(s.st.f, "stop", 0, -1);
			if (happy) Life.face(s.st.f, s.st.r, "happy", 80);
			if (s.st.act.equals("room") && s.live == null) Life.end(s.st);
		}
	}

	private static SitPose.Rig rigOf(Life.S st) {
		Display.ItemDisplay leg = Seat.part(st.f, "legr");
		return leg == null ? SitPose.of(st.r.key, false) : Barefoot.rig(st.r.key, Seat.plain(leg));
	}

	/** (Week.spa) Spa Night barefoot pedicure upgrade: 2 barefoot followers facing each other painting & fanning toes! */
	static void spaPedicure(RoomLife.Party p, Rooms.Live l, Rooms.Live who, Rooms.Live other, Life.S st) {
		if (RoomShoes.disabled() || l.host == null || other.host == null) return;
		if (!Barefoot.goes(l.r.key) || Barefoot.isMaleFoot(l.r.owner, l.r.key) || !Barefoot.off(l.host) || !Barefoot.bare(l.host)) return;
		if (!Barefoot.goes(other.r.key) || Barefoot.isMaleFoot(other.r.owner, other.r.key) || !Barefoot.off(other.host) || !Barefoot.bare(other.host)) return;
		SitPose.Rig rig = rigOf(st);
		if (rig != null) Life.gesture(l.host, ShoePose.name("nails", rig), 150, other.host.getId());
		Barefoot.wiggle(l.host, 3, ShoePose.MODE_SPLAY);
		Life.at(l.host, "particle minecraft:cloud ~ ~0.25 ~ 0.25 0.08 0.25 0.01 3");
		if (l == who && l.host.level() instanceof ServerLevel lv && lv.getNearestPlayer(l.host, 16) instanceof ServerPlayer sp && !Chatter.hushed(sp)) {
			String line = Barefoot.word(l.r.key, "sh.pedi");
			if (line != null && !line.isEmpty()) Words.say(sp, l.host, line, Chatter.Kind.REACT, "happy", "");
		}
	}

	// ------------------------------------------------------------------------------------------------------------------- 5.4: what's here
	/* The owner: "Add certain environmental triggers that may cause a follower in the field to go barefoot or switch to open toed shoes, even if the biome doesn't normally call for it. Such as a lush cave biome triggering barefoot lounging or
	 * resting feet in the water. Or a body of water in an autumn biome. Or playing barefoot in rain puddles. Or putting feet in a warm spring or by a campfire in a cold biome. For the Royals ... they may find more reasons ... Celi may rarely".
	 * It's a notion one of them takes, now and then, where you've stopped: Footwear changes them (their own way: sat down, shoes set by), this finds something to do with it, and it's over as you move on. Never over a lock, or a pair you handed them. */
	private static final class Whim { final String why, wear; final BlockPos at; final boolean play, roam; boolean half; final int since = Life.now; int until, next; boolean far() { return why.equals("nether") || why.equals("end"); } Whim(String why, String wear, BlockPos at) { this.why = why; this.wear = wear; this.at = at; play = why.equals("rain"); roam = why.equals("walk") || why.equals("cold") || far(); until = Life.now + (why.equals("walk") ? 2600 + Rooms.rnd(3400) : why.equals("cold") || why.equals("nether") ? 1000 + Rooms.rnd(900) : why.equals("end") ? 1800 + Rooms.rnd(1800) : 1500 + Rooms.rnd(1500)); } }
	private static final Map<TamableAnimal, Whim> WHIMS = new WeakHashMap<>();
	private static final Map<String, Integer> THOUGHT = new HashMap<>();          // (owner|key|why: when it last crossed their mind)
	static String whim(TamableAnimal f) { Whim w = WHIMS.get(f); return w == null ? null : w.wear; }
	private static boolean feet(TamableAnimal f) { return Barefoot.off(f) ? Barefoot.bare(f) : Footwear.isFieldBare(f); }
	private static boolean spring(ServerLevel lv, BlockPos w) { for (int i = 0; i < 4; i++) { BlockState b = lv.getBlockState(w.below(i)); if (hotUnder(b)) return true; if (b.getFluidState().isEmpty()) return false; } return false; }
	/** what there is hereabouts to take your shoes off for: "" for nothing */
	private static String why(ServerLevel lv, TamableAnimal f, String key) {
		BlockPos at = f.blockPosition(); if (lv.dimension() != net.minecraft.world.level.Level.OVERWORLD) return "";
		String biome = lv.getBiome(at).unwrapKey().map(k -> k.identifier().getPath()).orElse(""); float temp = Outfits.high(lv, at) ? 0 : lv.getBiome(at).value().getBaseTemperature();
		if (biome.contains("deep_dark")) return "";
		boolean fire = false, warm = false, water = false;
		for (BlockPos b : BlockPos.betweenClosed(at.offset(-5, -1, -5), at.offset(5, 1, 5))) {
			BlockState s = lv.getBlockState(b);
			if (s.getBlock() instanceof CampfireBlock && s.getValue(CampfireBlock.LIT)) fire = true;
			else if (s.getFluidState().is(FluidTags.WATER) && lv.getBlockState(b.above()).isAir()) { water = true; if (!warm) warm = spring(lv, b); }
		}
		if (warm) return "spring";
		if (fire && (temp < 0.65f || lv.isDarkOutside())) return "fire";
		if (biome.contains("lush_caves")) return "lush";
		if (lv.isRaining() && !lv.isThundering() && temp > 0.3f && Moments.exposedToRain(lv, at)) return "rain";
		if (water && !lv.isRaining() && temp > 0.3f && lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, at.above()) > 8) return biome.contains("dappled") || biome.contains("swamp") || temp < 0.65f ? "pond" : "water";
		return "";
	}
	private static int odds(String key, String why) {
		if (key.equals("celi")) return why.equals("rain") ? 5 : why.equals("spring") || why.equals("lush") ? 18 : 11;            // ("Don't completely restrict her")
		if (key.equals("ashur") || key.equals("keeper")) return 0;                                                               // (barefoot already; and hers are for home and the beach)
		if (key.equals("allie")) return why.equals("rain") ? 70 : 85;                                                              // (5.8, the owner: "Allie actually really likes being barefoot")
		return Outfits.sea(key) ? why.equals("rain") ? 45 : 65 : why.equals("rain") ? 20 : 32;
	}
	private static String far(ServerLevel lv) { return lv.dimension() == net.minecraft.world.level.Level.NETHER ? "nether" : lv.dimension() == net.minecraft.world.level.Level.END ? "end" : ""; }
	private static void roamSay(Life.S st, String k) { if (!Chatter.hushed(st.owner)) Words.say(st.owner, st.f, Barefoot.word(st.r.key, k), Chatter.Kind.REACT, "happy", ""); }
	/** On the move, and with nothing to do with water: shoes off for the walk; and in the snow, to see how long it can stand it. Celi's sometimes dared to. */
	/** what's on its feet, off the model that's there now: "bare", an open-toed pair's kind, or "" */
	private static String airy(TamableAnimal f) {
		if (!(Seat.part(f, "legr") instanceof net.minecraft.world.entity.Display.ItemDisplay d)) return "";
		var id = ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item().get(net.minecraft.core.component.DataComponents.ITEM_MODEL); String m = id == null ? "" : "_" + id.getPath();
		return m.contains("_unshod_") || m.contains("_polish_") ? "bare" : m.contains("_flip_") ? "flip" : m.contains("_sandal_") ? "sandal" : m.contains("_lace_") ? "lace" : "";
	}
	/** 5.7, the owner: "Celi may be convinced to go barefoot or change into open-toed shoes if another active follower is wearing them and tells her how comfy it is. Even more likely if two other followers are doing it" */
	private static boolean talkedRound(Life.S st, TamableAnimal f, ServerLevel lv, String who) {
		String id = who + "|celi|friends"; boolean test = Boolean.getBoolean("bmcompanion.roam"); if (Life.now < THOUGHT.getOrDefault(id, -1) && !test || !airy(f).isEmpty() || !f.onGround()) return false;
		if (lv.dimension() != net.minecraft.world.level.Level.OVERWORLD || lv.getBiome(f.blockPosition()).value().getBaseTemperature() <= 0.3f || Moments.exposedToRain(lv, f.blockPosition()) && lv.isRaining()) return false;
		List<Life.S> those = new java.util.ArrayList<>(); for (Life.S o : Life.crew(st.owner)) if (o != st && o.f.distanceTo(f) < 10 && Life.free(o) && !airy(o.f).isEmpty() && !Barefoot.word(o.r.key, "sh.comfy").isEmpty()) those.add(o);
		if (those.isEmpty()) return false;
		THOUGHT.put(id, Life.now + 5000 + Rooms.rnd(4000)); boolean yes = Rooms.rnd(100) < (test ? 100 : those.size() > 1 ? 65 : 35); Life.S o = those.get(Rooms.rnd(those.size())); String kind = airy(o.f);
		if (!Words.say(st.owner, o.f, Barefoot.word(o.r.key, "sh.comfy"), Chatter.Kind.ANSWER, "happy", "point")) return false;
		if (yes) THOUGHT.put(id, Life.now + 16000 + Rooms.rnd(8000)); int day = (int) Ties.today();
		Duo.later(80, () -> {
			if (f.isRemoved() || WHIMS.containsKey(f) || f.getTarget() != null) return;
			Words.say(st.owner, f, Barefoot.word("celi", yes ? "sh.round" : "sh.notround"), Chatter.Kind.ANSWER, yes ? "happy" : "", yes ? "" : "shake");
			if (yes) { COOL.remove(f); WHIMS.put(f, new Whim("walk", kind.equals("bare") ? "__bare" : Seat.has(kind + "_ce_legr") ? kind : "sandal", f.blockPosition().immutable())); }
		});
		return true;
	}
	private static boolean roams(Life.S st, TamableAnimal f, ServerLevel lv, String who, String key) {
		String far = far(lv);                                             // (5.7, the owner: "There should also be barefoot moments in these dimensions")
		if (!far.isEmpty()) {
			String fid = who + "|" + key + "|" + far; boolean test = Boolean.getBoolean("bmcompanion.roam"); if (Life.now < THOUGHT.getOrDefault(fid, -1) && !test || !f.onGround() || hotUnder(lv.getBlockState(f.getOnPos())) || key.equals("ashur") || key.equals("keeper")) return false;
			THOUGHT.put(fid, Life.now + 3600 + Rooms.rnd(3600)); if (Rooms.rnd(100) >= (test ? 100 : key.equals("celi") ? 6 : key.equals("allie") ? 28 : key.equals("vivi") ? 16 : 12)) return false;
			THOUGHT.put(fid, Life.now + 16000 + Rooms.rnd(8000)); WHIMS.put(f, new Whim(far, "__bare", f.blockPosition().immutable())); COOL.remove(f); roamSay(st, "sh." + far); return true;
		}
		if (lv.dimension() != net.minecraft.world.level.Level.OVERWORLD || lv.isThundering() || lv.getBrightness(net.minecraft.world.level.LightLayer.SKY, f.blockPosition().above()) < 9) return false;
		float temp = Outfits.high(lv, f.blockPosition()) ? 0 : lv.getBiome(f.blockPosition()).value().getBaseTemperature(); boolean cold = temp <= 0.3f; if (!cold && (temp > 1.5f || lv.isRaining())) return false;
		String why = cold ? "cold" : "walk", id = who + "|" + key + "|" + why; if (Life.now < THOUGHT.getOrDefault(id, -1) && !Boolean.getBoolean("bmcompanion.roam")) return false;
		THOUGHT.put(id, Life.now + 3600 + Rooms.rnd(3600)); int odds = key.equals("celi") ? cold ? 7 : 5 : key.equals("ashur") || key.equals("keeper") ? 0 : key.equals("allie") ? cold ? 18 : 50 : cold ? 9 : 16; Life.S dare = null;
		if (key.equals("celi") && cold) for (Life.S o : Life.crew(st.owner)) if ((o.r.key.equals("emma") || o.r.key.equals("pearlq") || o.r.key.equals("allie")) && o.f.distanceTo(f) < 10 && Life.free(o)) { dare = o; odds = 20; }
		if (Rooms.rnd(100) >= (Boolean.getBoolean("bmcompanion.roam") ? 100 : odds)) return false;
		THOUGHT.put(id, Life.now + (key.equals("allie") ? 9000 : 16000) + Rooms.rnd(8000)); Life.S d = dare;
		if (d != null && Barefoot.word(d.r.key, "sh.dare") instanceof String line && !line.isEmpty()) { Words.say(st.owner, d.f, line, Chatter.Kind.ANSWER, "happy", "point"); Duo.later(70, () -> { if (!f.isRemoved() && !WHIMS.containsKey(f)) { WHIMS.put(f, new Whim(why, "__bare", f.blockPosition().immutable())); COOL.remove(f); Words.say(st.owner, f, Barefoot.word(key, "sh.dared"), Chatter.Kind.ANSWER, "happy", ""); } }); return true; }
		WHIMS.put(f, new Whim(why, "__bare", f.blockPosition().immutable())); COOL.remove(f); roamSay(st, cold ? "sh.snow" : "sh.walk"); return true;
	}
	private static void whims() {
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			TamableAnimal f = st.f; String key = st.r.key;
			if (f.isRemoved() || !(f.level() instanceof ServerLevel lv) || st.owner == null || f.entityTags().contains(Rooms.PET) || !Barefoot.wearer(key)) continue;
			String who = Footwear.who(st); if (who == null || Barefoot.isMaleFoot(who, key)) continue;
			boolean fight = f.getTarget() != null; Whim w = WHIMS.get(f);
			if (w != null) {
				boolean over = fight || Life.now > w.until && !ACTIVE.containsKey(f) || !w.roam && st.owner.blockPosition().distSqr(w.at) > 16 * 16 || w.roam && !w.why.equals("nether") && !w.why.equals("end") && lv.dimension() != net.minecraft.world.level.Level.OVERWORLD || w.far() && !w.why.equals(far(lv)) || w.why.equals("nether") && hotUnder(lv.getBlockState(f.getOnPos())) || Life.hovering(f) || w.play && !lv.isRaining() || Rooms.dread(lv.getServer(), lv);
				if (over) {
					WHIMS.remove(f); Footwear.release(f); boolean calm = !fight && !Life.hovering(f) && !Rooms.dread(lv.getServer(), lv) && (w.far() || lv.dimension() == net.minecraft.world.level.Level.OVERWORLD);
					if (w.roam) { if (calm) roamSay(st, w.why.equals("cold") ? "sh.coldend" : w.far() ? "sh.farend" : "sh.walkend"); continue; }
					// (5.6, the owner: "followers may decide to adventure a bit barefoot before deciding to put socks/shoes back on. They will comment on it if they decide to")
					if (calm && w.wear.equals("__bare") && Rooms.rnd(100) < (key.equals("celi") ? 18 : 45) && lv.getBiome(f.blockPosition()).value().getBaseTemperature() > 0.3f) { WHIMS.put(f, new Whim("walk", "__bare", f.blockPosition().immutable())); roamSay(st, "sh.walk"); }
					continue;
				}
				if (w.roam) { if (w.why.equals("cold") && !w.half && Life.now - w.since > (w.until - w.since) / 2 && feet(f) && Life.free(st)) { w.half = true; roamSay(st, "sh.coldmid"); if (Rooms.rnd(2) == 0) Life.gesture(f, "hop", 20, -1); } continue; }
				if (w.play && feet(f) && !Footwear.swapping(f) && Life.now >= w.next && Life.free(st) && Moments.exposedToRain(lv, f.blockPosition())) {
					w.next = Life.now + 90 + Rooms.rnd(160); Life.gesture(f, Rooms.rnd(3) == 0 ? "spin" : "hop", 20, -1); FootSteps.wet(f, 300, 5); Barefoot.wiggle(f, 2, ShoePose.MODE_NORMAL);
					Duo.later(9, () -> { if (!f.isRemoved()) { Life.at(f, "particle minecraft:splash ~ ~0.1 ~ 0.45 0.05 0.45 0.1 30"); Life.at(f, "playsound minecraft:entity.generic.splash neutral @a[distance=..14] ~ ~ ~ 0.28 1.5"); } });
					if (Rooms.rnd(4) == 0) { ServerPlayer p = st.owner; if (!Chatter.hushed(p)) Words.say(p, f, Barefoot.word(key, "sh.puddle"), Chatter.Kind.REACT, "happy", ""); }
				}
				continue;
			}
			if (fight || !Life.free(st) || st.lying != 0 || Life.hovering(f) || Barefoot.off(f) || Footwear.swapping(f) || Chatter.hushed(st.owner) || Rooms.dread(lv.getServer(), lv) || Rooms.fieldMode(who, key) != Rooms.FM_SMART || RoomShoes.footLocked(who, key) || Outfits.kingdom(lv, f.position())) continue;
			if (key.equals("celi") && talkedRound(st, f, lv, who)) continue;
			if (roams(st, f, lv, who, key)) continue;
			Life.P pp = Life.PLAYERS.get(st.owner.getUUID()); if (pp == null || Life.now - pp.idleSince < 100 || f.distanceTo(st.owner) > 10) continue;                 // (you've stopped here)
			String why = why(lv, f, key); if (why.isEmpty()) continue;
			String id = who + "|" + key + "|" + why; if (Life.now < THOUGHT.getOrDefault(id, -1) && !Boolean.getBoolean("bmcompanion.whim")) continue;
			boolean yes = ThreadLocalRandom.current().nextInt(100) < (Boolean.getBoolean("bmcompanion.whim") ? 100 : odds(key, why));
			THOUGHT.put(id, Life.now + (yes ? 9000 : 2400) + Rooms.rnd(2400)); if (!yes) continue;
			// (feet in the water, or in puddles, or up to a fire: bare. Else it may be only something airier)
			// (5.9, the owner, of the ten minutes in one pair: "If they have a barefoot moment, allow them to change back if they want before the 10 minutes. And allow a barefoot moment to occur within the 10 minute window": only other shoes wait for it)
			String wear = !Footwear.settled(f, who, key) && !why.equals("rain") && !why.equals("fire") && Rooms.rnd(100) < 25 ? Rooms.rnd(3) == 0 ? "sandal" : "flip" : "__bare";
			WHIMS.put(f, new Whim(why, wear, f.blockPosition().immutable())); if (wear.equals("__bare")) COOL.remove(f);
			if (net.fabricmc.loader.api.FabricLoader.getInstance().isDevelopmentEnvironment()) net.blackmarket.companion.BMCompanion.LOG.info("WHIM {} {} {}", key, why, wear);
		}
	}
}
