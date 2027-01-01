package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.body.Crew;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * 6.0: GETTING ON. The owner: "Allow me to shift left click to mount him instead. Do this for KillerWatt, Omega, and Apophiss as well", and "The 3 Kaiju followers ought to have the same shift left click mount functionality. Same for Bones". The game lets you off whatever you're on
 * while sneak's held, so you're up as you let go of it. What each of them does with you up there is its own (the pack's, or Axiom's); King Omega had no ride till now: he takes you on his shoulder.
 */
public final class Mounts {
	private Mounts() {}
	/** the pack's own ride: the tag it looks for, and the function */
	private record How(String tag, String fn) {}
	private static final Map<String, How> PACK = Map.of("bm.kxpet", new How("bm.kxsel2", "bm:p79/pet/mount"), "bm.appet", new How("bm.apsel2", "bm:p131/ride_ask"), "bm.bjpet", new How("", "bm:p196/ride_ask"),
		"bm.rypet", new How("", "bm:p272/ride"), "bm.tlpet", new How("", "bm:p273/ride"), "bm.twpet", new How("", "bm:p274/ride"));
	private record Up(TamableAnimal f, int till) {}
	private static final Map<UUID, Up> WAIT = new HashMap<>();
	/** (on its SCALE, and next to nothing: the client's told of it, and so knows where you sit: mixin/SeatMixin) */
	public static final Identifier SHOULDER = Identifier.fromNamespaceAndPath("bm", "omega_seat"), ROOF = Identifier.fromNamespaceAndPath("bm", "axiom_seat");
	static void mark(TamableAnimal f, Identifier id, boolean on) {
		var a = f.getAttribute(Attributes.SCALE); if (a == null || a.hasModifier(id) == on) return;
		if (on) a.addTransientModifier(new AttributeModifier(id, 0.0001, AttributeModifier.Operation.ADD_MULTIPLIED_BASE)); else a.removeModifier(id);
	}
	static void stopping() { WAIT.clear(); EMMA_FLIGHT.clear(); BuildMode.stopping(); }

	/** 6.5, the owner: "Allow my frens (actual other players) to mount my war machine.. As long as I'm the only one that can control him": while you're about, sneak and punch him: a seat each, and no say in where he goes */
	private static boolean friend(ServerPlayer p, TamableAnimal f) {
		if (!f.isAlive() || !Crewed.key(f).equals("axiom") || !(f.getOwner() instanceof ServerPlayer o) || o == p || o.level() != p.level() || o.distanceTo(f) > 48 || f.entityTags().contains(Rooms.PET) || f.entityTags().contains("bm.ffpet")) return false;
		long n = f.getPassengers().stream().filter(q -> q instanceof net.minecraft.world.entity.player.Player && q != o).count(); if (n >= (Grip.mega(f) ? 4 : 2)) { p.sendOverlayMessage(Component.literal("Axiom's full.").withColor(0x8AD4F8)); return true; } Duo.later(1, () -> { if (f.isAlive() && !p.isPassenger()) { p.setShiftKeyDown(false); if (p.startRiding(f, true, true)) { p.sendOverlayMessage(Component.literal("Aboard Axiom. " + o.getGameProfile().name() + " is driving. Sneak to get off.").withColor(0x8AD4F8)); o.sendOverlayMessage(Component.literal(p.getGameProfile().name() + " climbs on.").withColor(0x8AD4F8)); } } }); return true;
	}
	/** how many friends are up */
	static boolean guests(TamableAnimal f) { for (Entity q : f.getPassengers()) if (q instanceof net.minecraft.world.entity.player.Player w && !f.isOwnedBy(w)) return true; return false; }
	/** Axiom, with somebody up (both sides know: a modifier) */
	public static boolean roof(TamableAnimal f) { var a = f.getAttribute(Attributes.SCALE); return a != null && a.hasModifier(ROOF); }
	static boolean can(TamableAnimal f) { for (String t : f.entityTags()) if (PACK.containsKey(t) || t.equals("bm.ompet")) return true; return Crewed.key(f).equals("axiom"); }
	static void init() {
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !player.isShiftKeyDown() || !(player instanceof ServerPlayer p) || p.isSpectator() || p.isPassenger()) return InteractionResult.PASS;
			Entity e = target instanceof Interaction i ? Axiom.deckOf(i) instanceof TamableAnimal d ? d : Touch.owner(i, p) : target;
			if (e instanceof TamableAnimal w && friend(p, w)) return InteractionResult.SUCCESS;
			if (!(e instanceof TamableAnimal f) || !f.isAlive() || f.getOwner() != p || f.entityTags().contains(Rooms.PET) || f.entityTags().contains("bm.ffpet") || !can(f)) return InteractionResult.PASS;
			WAIT.put(p.getUUID(), new Up(f, Life.now + 100)); p.sendOverlayMessage(Component.literal("Let go of sneak to climb on.").withColor(0xE8D8B0));
			return InteractionResult.SUCCESS;
		});
	}
	/** 6.4: Mega Axiom's legs and all count, not just the small of him that the game knows about */
	public static void punched(ServerPlayer p) {
		if (!p.isShiftKeyDown() || p.isSpectator() || p.isPassenger() || WAIT.containsKey(p.getUUID())) return;
		for (Life.S st : Life.crew(p)) if (st.r.key.equals("axiom") && st.f.level() == p.level() && (Grip.mega(st.f) || Grip.fire(st.f)) && st.f.isAlive()) {
			var box = st.f.getBoundingBox().inflate(2.2, 0, 2.2).expandTowards(0, 3.2, 0); var a = p.getEyePosition();
			if (box.contains(a) || box.clip(a, a.add(p.getLookAngle().scale(5.5))).isPresent()) { WAIT.put(p.getUUID(), new Up(st.f, Life.now + 100)); p.sendOverlayMessage(Component.literal("Let go of sneak to climb on.").withColor(0xE8D8B0)); return; }
		}
	}
	/** 8.2k: Riding Axiom (as owner) or carried by Wraithfire Emma uses Shift to descend and Shift + Space to dismount. */
	public static boolean usesShiftDescent(ServerPlayer p) {
		if (!(p.getVehicle() instanceof TamableAnimal f)) return false;
		if (f.entityTags().contains("bm.emmapet") && f.entityTags().contains("bm.emcar")) return true;
		return Crewed.key(f).equals("axiom") && f.getOwner() == p;
	}

	/** 8.2l: Per-Emma flight state for native WASD steering, sprint boost, and grounded Space charge-launch. */
	private static final class EmmaFlight {
		Vec3 way = new Vec3(0, 0.42, 0);
		int charge = 0;
		int boostTicks = 0;
		int lastLift = -1000;
	}
	private static final Map<TamableAnimal, EmmaFlight> EMMA_FLIGHT = new java.util.WeakHashMap<>();

	private static boolean emmaGrounded(ServerLevel lv, TamableAnimal f) {
		if (f.onGround()) return true;
		if (f.isInWater()) return false;
		return !lv.noCollision(f, f.getBoundingBox().move(0, -0.35, 0));
	}

	private static boolean emmaCeilingBlocked(ServerLevel lv, TamableAnimal f) {
		BlockPos head = BlockPos.containing(f.getX(), f.getY() + 2.3, f.getZ());
		return !lv.getBlockState(head).getCollisionShape(lv, head).isEmpty();
	}

	/** 8.2l: Native Java Wraithfire Emma flight — equal-speed WASD, sprint boost, Shift descent, grounded Space charge-launch. */
	private static void emmaCarry(ServerPlayer p, TamableAnimal f, ServerLevel lv) {
		EmmaFlight ef = EMMA_FLIGHT.get(f);
		if (ef == null) {
			ef = new EmmaFlight();
			ef.lastLift = Life.now;
			EMMA_FLIGHT.put(f, ef);
		}
		var in = p.getLastClientInput();
		float yaw = p.getYRot();
		float pitch = p.getXRot();
		f.getNavigation().stop();
		f.setNoGravity(true);
		f.resetFallDistance();
		p.resetFallDistance();
		Axiom.turnTo(f, yaw, 30);

		boolean jumpOnly = in.jump() && !in.shift();
		boolean grounded = emmaGrounded(lv, f);

		// 1) Grounded Space hold-to-charge flight launch (like Axiom)
		if ((grounded && jumpOnly && Life.now - ef.lastLift > 10 && ef.boostTicks == 0) || (ef.charge > 0 && jumpOnly)) {
			ef.charge++;
			double w = Math.min(1.0, ef.charge / 28.0);
			if (ef.charge == 3) {
				Life.at(f, "playsound minecraft:block.respawn_anchor.charge neutral @a[distance=..20] ~ ~ ~ 0.65 1.15");
			}
			ef.way = Vec3.ZERO;
			f.setDeltaMovement(Vec3.ZERO);
			f.syncVelocity = true;
			f.needsSync = true;
			if (ef.charge >= 3 && ef.charge % 4 == 0 && ef.charge <= 34) {
				Life.at(f, String.format(java.util.Locale.ROOT,
					"playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..20] ~ ~ ~ 0.65 %.2f",
					0.85 + w * 0.9));
				int count = 4 + (int) (w * 12);
				lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, f.getX(), f.getY() + 0.35, f.getZ(), count, 0.75, 0.15, 0.75, 0.04);
				lv.sendParticles(new DustParticleOptions(w >= 1.0 ? 0xFFD75A : 0xFF7AD0, 1.15f),
					f.getX(), f.getY() + 0.45, f.getZ(), 4 + (int) (w * 8), 0.7, 0.25, 0.7, 0.02);
				if (w >= 1.0) {
					lv.sendParticles(ParticleTypes.END_ROD, f.getX(), f.getY() + 0.6, f.getZ(), 6, 0.6, 0.3, 0.6, 0.04);
				}
			}
			if (ef.charge >= 3 && ef.charge % 3 == 0) {
				int n = (int) Math.round(w * 10);
				p.sendOverlayMessage(Component.literal("Wraithfire Boost ").withColor(0xFF7AD0)
					.append(Component.literal("|".repeat(n)).withColor(w >= 1.0 ? 0xFFD75A : 0x5AE0FF))
					.append(Component.literal("|".repeat(10 - n)).withColor(0x505050))
					.append(Component.literal("  Release Space to launch!").withColor(0xB8C8D8)));
			}
			return;
		}

		// 2) Release Space -> trigger flight launch (or cancel cleanly if Shift+Space dismount)
		if (ef.charge > 0) {
			int c = ef.charge;
			ef.charge = 0;
			ef.lastLift = Life.now;
			if (in.shift()) {
				return;
			}
			if (c < 5) {
				// Short tap while grounded: crisp takeoff hop
				ef.way = new Vec3(ef.way.x, emmaCeilingBlocked(lv, f) ? 0.0 : 0.42, ef.way.z);
				f.setDeltaMovement(ef.way);
				f.syncVelocity = true;
				f.needsSync = true;
				return;
			}
			double w = Math.min(1.0, c / 28.0);
			Vec3 look = p.getLookAngle();
			Vec3 dir = new Vec3(look.x, Math.max(0.55, look.y), look.z).normalize();
			double power = 1.05 + w * 1.15;
			double vy = emmaCeilingBlocked(lv, f) ? 0.0 : dir.y * power;
			ef.way = new Vec3(dir.x * power * 1.25, vy, dir.z * power * 1.25);
			ef.boostTicks = 12 + (int) (w * 12);
			f.setDeltaMovement(ef.way);
			f.syncVelocity = true;
			f.needsSync = true;
			Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..32] ~ ~ ~ 0.9 0.95");
			Life.at(f, "playsound minecraft:entity.breeze.wind_burst neutral @a[distance=..32] ~ ~ ~ 0.85 1.1");
			Life.at(f, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..24] ~ ~ ~ 0.9 1.35");
			lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, f.getX(), f.getY() + 0.3, f.getZ(), 22 + (int) (w * 28), 0.75, 0.25, 0.75, 0.14);
			lv.sendParticles(ParticleTypes.END_ROD, f.getX(), f.getY() + 0.5, f.getZ(), 14 + (int) (w * 18), 0.65, 0.35, 0.65, 0.16);
			lv.sendParticles(ParticleTypes.CLOUD, f.getX(), f.getY() + 0.15, f.getZ(), 16 + (int) (w * 16), 0.8, 0.1, 0.8, 0.12);
			lv.sendParticles(new DustParticleOptions(0xFF7AD0, 1.4f), f.getX(), f.getY() + 0.4, f.getZ(), 16 + (int) (w * 14), 0.7, 0.3, 0.7, 0.05);
			p.sendOverlayMessage(Component.literal("Wraithfire Launch!").withColor(w >= 1.0 ? 0xFFD75A : 0x5AE0FF));
			return;
		}

		// 3) Equal-speed omnidirectional WASD + Sprint boost
		double fz = (in.forward() ? 1 : 0) - (in.backward() ? 1 : 0);
		double fx = (in.left() ? 1 : 0) - (in.right() ? 1 : 0);
		boolean moving = fz != 0 || fx != 0;
		boolean sprinting = in.sprint();
		double sp = sprinting ? 0.95 : 0.48;
		Vec3 horiz = Vec3.ZERO;
		if (moving) {
			double rad = Math.toRadians(yaw);
			Vec3 dir = new Vec3(-Math.sin(rad) * fz + Math.cos(rad) * fx, 0, Math.cos(rad) * fz + Math.sin(rad) * fx);
			if (dir.lengthSqr() > 1e-4) horiz = dir.normalize().scale(sp);
		}

		double y = 0.0;
		if (in.forward() && pitch <= -22f) {
			y = Math.min(sprinting ? 0.50 : 0.32, (-pitch - 15.0) / 55.0 * sp);
		} else if (in.forward() && pitch >= 35f) {
			y = -Math.min(sprinting ? 0.48 : 0.30, (pitch - 25.0) / 55.0 * sp);
		}
		if (jumpOnly) {
			y = Math.max(y, sprinting ? 0.50 : 0.32);
		}
		if (in.shift() && !in.jump()) {
			y = Math.min(y, sprinting ? -0.48 : -0.30);
			if (ef.boostTicks > 0) ef.boostTicks = 0; // Shift brakes out of launch early
		}
		if (y > 0 && emmaCeilingBlocked(lv, f)) {
			y = 0.0;
		}

		Vec3 target = new Vec3(horiz.x, y, horiz.z);
		if (ef.boostTicks > 0) {
			ef.boostTicks--;
			double nextY = emmaCeilingBlocked(lv, f) && ef.way.y > 0 ? 0.0 : ef.way.y;
			ef.way = new Vec3(ef.way.x, nextY, ef.way.z).lerp(target, 0.085);
			lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, f.getX(), f.getY() + 0.5, f.getZ(), 4, 0.25, 0.2, 0.25, 0.03);
			lv.sendParticles(ParticleTypes.END_ROD, f.getX(), f.getY() + 0.5, f.getZ(), 2, 0.2, 0.2, 0.2, 0.03);
		} else {
			double blend = (target.lengthSqr() < 1e-4) ? 0.28 : 0.24;
			ef.way = ef.way.lerp(target, blend);
		}

		f.setDeltaMovement(ef.way);
		f.syncVelocity = true;
		f.needsSync = true;

		if (sprinting && moving) {
			if (Life.now % 2 == 0) {
				lv.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, f.getX(), f.getY() + 0.7, f.getZ(), 3, 0.3, 0.15, 0.3, 0.02);
				lv.sendParticles(ParticleTypes.END_ROD, f.getX(), f.getY() + 0.7, f.getZ(), 1, 0.2, 0.15, 0.2, 0.02);
			}
			if (Life.now % 12 == 0) {
				Life.at(f, "playsound minecraft:entity.breeze.wind_burst neutral @a[distance=..20] ~ ~ ~ 0.3 1.25");
			}
		}
	}

	/** (Axiom.run: each tick, before it's sent) */
	static void run(MinecraftServer s) {
		if (!WAIT.isEmpty()) for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			Up u = WAIT.get(p.getUUID()); if (u == null) continue;
			if (Life.now > u.till || !u.f.isAlive() || u.f.level() != p.level() || p.distanceTo(u.f) > 12 || p.isPassenger()) { WAIT.remove(p.getUUID()); continue; }
			if (p.isShiftKeyDown()) continue;
			WAIT.remove(p.getUUID()); up(s, p, u.f);
		}
		if (!EMMA_FLIGHT.isEmpty()) {
			EMMA_FLIGHT.entrySet().removeIf(e -> !e.getKey().isAlive() || !e.getKey().entityTags().contains("bm.emcar") || e.getKey().getPassengers().isEmpty());
		}
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.getVehicle() instanceof TamableAnimal emma && emma.entityTags().contains("bm.emmapet") && emma.entityTags().contains("bm.emcar") && emma.level() instanceof ServerLevel lv) {
				emmaCarry(p, emma, lv);
			}
		}
		for (Life.S st : java.util.List.copyOf(Life.STATES.values())) if (st.r.key.equals("omega") && st.f.isAlive() && st.f.level() instanceof ServerLevel) omega(st.f);
	}
	private static void up(MinecraftServer s, ServerPlayer p, TamableAnimal f) {
		if (Life.STATES.get(f) instanceof Life.S st) { if (st.lying != 0) { Life.up(st); Life.end(st); st.noSleepUntil = Life.now + 600; } st.moveTo = null; }
		if (Crewed.key(f).equals("axiom")) { Axiom.ride(p, f); return; }
		if (f.entityTags().contains("bm.ompet")) { shoulder(p, f); return; }
		for (var h : PACK.entrySet()) if (f.entityTags().contains(h.getKey())) {
			if (!h.getValue().tag.isEmpty()) f.addTag(h.getValue().tag);
			s.getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput().withMaximumPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER), "function " + h.getValue().fn);
			if (!h.getValue().tag.isEmpty()) f.removeTag(h.getValue().tag); return;
		}
	}

	// ================================================================ King Omega's shoulder
	private static void shoulder(ServerPlayer p, TamableAnimal f) {
		if (f.entityTags().contains("bm.omcz")) { if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, "My shoulder? At this size I could offer you a hat rack. Let me have my height back first.", Chatter.Kind.ANSWER); return; }
		f.setOrderedToSit(false); f.setInSittingPose(false); mark(f, SHOULDER, true); if (!p.startRiding(f, true, true)) { mark(f, SHOULDER, false); return; }
		f.addTag("bm.omrd"); p.sendOverlayMessage(Component.literal("On his shoulder. Walk to steer, sprint to hurry, jump, sneak to get off.").withColor(0x9FB4FF));
		Life.at(f, "playsound minecraft:block.beacon.ambient neutral @a[distance=..16] ~ ~ ~ 0.8 0.7");
		if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, new String[] { "Up you come. Mind the crown.", "I used to carry my brother like this. He steered with my ears.", "Tell me where. The dead are in no hurry, but you may be." }[Rooms.rnd(3)], Chatter.Kind.ANSWER);
	}
	private static final Map<TamableAnimal, Vec3> ON = new java.util.WeakHashMap<>();
	private static void omega(TamableAnimal f) {
		ServerPlayer p = null; for (Entity e : f.getPassengers()) if (e instanceof ServerPlayer q) p = q;
		if (p == null) {
			if (!f.entityTags().contains("bm.omrd")) return; f.removeTag("bm.omrd"); mark(f, SHOULDER, false); f.setDeltaMovement(0, f.getDeltaMovement().y, 0); ON.remove(f);
			if (f.getOwner() instanceof ServerPlayer q && q.level() == f.level() && q.distanceTo(f) < 9 && !q.isPassenger()) { double r = Math.toRadians(f.yBodyRot); q.connection.teleport(f.getX() - Math.cos(r) * 1.6, f.getY() + 0.05, f.getZ() - Math.sin(r) * 1.6, q.getYRot(), q.getXRot()); q.resetFallDistance(); }     // (set down, not dropped)
			return;
		}
		steer(p, f, 0.34, 0.56, 0.62);
	}
	/** where you look is where it goes. @return how it's pushed, along the ground */
	static Vec3 steer(ServerPlayer p, TamableAnimal f, double walk, double run, double leap) {
		var in = p.getLastClientInput(); f.getNavigation().stop(); f.setOrderedToSit(false); f.setInSittingPose(false); f.resetFallDistance(); p.resetFallDistance();
		float yaw = p.getYRot(); f.setYRot(yaw); f.yBodyRot = yaw; f.setYHeadRot(yaw); f.yRotO = yaw;
		Vec3 v = push(p, in.sprint() ? run : walk); double y = f.getDeltaMovement().y; if (in.jump() && f.onGround()) y = leap; if (f.isInWater()) y = in.jump() ? 0.2 : -0.08;
		f.setDeltaMovement(v.x, y, v.z); f.syncVelocity = true; f.needsSync = true; return v;
	}
	static Vec3 push(ServerPlayer p, double sp) {
		var in = p.getLastClientInput(); double z = (in.forward() ? 1 : 0) - (in.backward() ? 0.6 : 0), x = (in.left() ? 0.7 : 0) - (in.right() ? 0.7 : 0), r = Math.toRadians(p.getYRot());
		Vec3 v = new Vec3(-Math.sin(r) * z + Math.cos(r) * x, 0, Math.cos(r) * z + Math.sin(r) * x); return v.lengthSqr() > 1e-4 ? v.normalize().scale(sp * (z < 0 ? 0.6 : 1)) : Vec3.ZERO;
	}
	/** (mixin/SeatMixin, both sides) where whoever's on one of these sits, from its feet; null: as the game has it */
	public static Vec3 seat(Entity f, Entity rider) {
		if (!(f instanceof TamableAnimal t) || rider instanceof Interaction) return null; var a = t.getAttribute(Attributes.SCALE); if (a == null) return null;
		double x, y, z;
		if (a.hasModifier(SHOULDER)) { double k = a.getValue() / 2.8; x = -1.42 * k; y = 5.0 * k; z = 0.35 * k; }
		else if (a.hasModifier(ROOF)) {
			double k = a.getBaseValue() / 1.925; int i = 0; boolean mega = Grip.mega(t); if (mega) k = Grip.GROWN; else if (Grip.fire(t)) k *= Grip.FIRED;
			if (rider instanceof net.minecraft.world.entity.player.Player w && !t.isOwnedBy(w)) {                // (6.5: a friend: behind you, one to a side; as big as he gets, along his back)
				int n = 0; for (Entity e : f.getPassengers()) { if (e == rider) break; if (e instanceof net.minecraft.world.entity.player.Player v && !t.isOwnedBy(v)) n++; } double[][] at = mega ? new double[][] { { -1.1, 4.3, -.9 }, { 1.1, 4.3, -.9 }, { -.5, 3.3, -2 }, { .5, 3.3, -2 } } : new double[][] { { -.5 * k, 1.95 * k, -.75 * k }, { .5 * k, 1.95 * k, -.75 * k } }; double[] v = at[n % at.length]; x = v[0]; y = v[1]; z = v[2];
			} else if (mega && rider instanceof TamableAnimal q) {                                           // (6.4: one on each launcher; and a big one astride behind the cage)
				double u = 2.2 / 16; int n = 0; for (Entity e : f.getPassengers()) { if (e == rider) break; if (e instanceof TamableAnimal o && Axiom.great(o) == Axiom.great(q)) n++; } double[][] at = Axiom.great(q) ? new double[][] { { 0, 23, -11.5 }, { 0, 31, 1 }, { -8, 31.6, -.5 }, { 8, 31.6, -.5 } } : new double[][] { { -7.8, 31.6, -.5 }, { 7.8, 31.6, -.5 }, { 0, 25.2, 11.5 }, { -8.4, 23, -10 }, { 8.4, 23, -10 }, { 0, 29.5, -7 } }; double[] v = at[n % at.length]; x = v[0] * u; y = v[1] * u; z = v[2] * u; y += rider.getVehicleAttachmentPoint(f).y;
			} else if (rider instanceof TamableAnimal) { for (Entity e : f.getPassengers()) { if (e == rider) break; if (e instanceof TamableAnimal) i++; } x = (i == 0 ? -0.62 : 0.62) * k; y = 1.92 * k + rider.getVehicleAttachmentPoint(f).y; z = -0.55 * k; } else if (mega && !a.hasModifier(Grip.CEIL)) { x = 0; y = 4.45; z = 0.1; }                                      // (the owner: "kind of hard to see when I'm riding him": over the launchers, not between them)
			else { x = 0; y = 1.98 * k; z = 0.32 * k; }
		} else return null;
		double r = Math.toRadians(t.getYRot()), c = Math.cos(r), s = Math.sin(r); return new Vec3(c * x - s * z, y, s * x + c * z);
	}
}
