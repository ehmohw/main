package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.body.Crew;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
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
	static void stopping() { WAIT.clear(); }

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

	/** (Axiom.run: each tick, before it's sent) */
	static void run(MinecraftServer s) {
		if (!WAIT.isEmpty()) for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			Up u = WAIT.get(p.getUUID()); if (u == null) continue;
			if (Life.now > u.till || !u.f.isAlive() || u.f.level() != p.level() || p.distanceTo(u.f) > 12 || p.isPassenger()) { WAIT.remove(p.getUUID()); continue; }
			if (p.isShiftKeyDown()) continue;
			WAIT.remove(p.getUUID()); up(s, p, u.f);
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
