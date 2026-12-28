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

	private enum Mode { SOAK, TOWEL, PIER, FIRE }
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

		for (Session s : List.copyOf(ACTIVE.values())) {
			TamableAnimal f = s.st.f;
			if (f.isRemoved() || !f.isAlive() || !(f.level() instanceof ServerLevel lv) || f.getTarget() != null || s.st.lying != 0 || !Barefoot.off(f) || !Barefoot.bare(f)) {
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
			if (!Barefoot.goes(st.r.key) || Barefoot.isMaleFoot(Footwear.who(st), st.r.key) || !Barefoot.off(f) || !Barefoot.bare(f) || Barefoot.posed(f)) continue;
			if (ACTIVE.containsKey(f) || Duo.live(st) != null || !Life.free(st) || st.lying != 0) continue;
			if (Life.now < COOL.getOrDefault(f, 0)) continue;
			BlockPos pos = f.blockPosition();
			// Check nearby pier/dock ledge next to water OR lit campfire
			for (int dx = -4; dx <= 4; dx++) for (int dz = -4; dz <= 4; dz++) {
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
			case PIER -> Barefoot.word(key, "sh.pier");
			case FIRE -> Barefoot.word(key, "sh.firewarm");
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
}
