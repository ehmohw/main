package net.blackmarket.companion.life;

import net.blackmarket.companion.Followers;
import net.blackmarket.companion.life.Rooms.Live;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.phys.AABB;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7m, the owner: "I would enjoy if certain followers reacted to having a live entity (like an axolotl, a fish, etc) in their room. They could give it a name (with an actual name tag appearing). Some may even request you cage
 * a hostile mob in their room (behind glass, iron bars, or fences), which they can also name."
 * A creature that's been in a resident's room a quarter of a minute is met, and (by those with a word for it) named: a real name, shown, and it won't despawn. It's tagged bm.named, as the pack tags anything you've named, so nothing
 * of a follower's harms it, and bm.kept, so none of them goes for it. One you've named already keeps its name, and a tamed one is yours to name. Lines: pets.txt. Kept with the room (Rooms.Home.pets).
 */
public final class Pets {
	private Pets() {}

	public static final String KEPT = "bm.kept";
	/** who'd like what, behind glass */
	private static final Map<String, String> WANTS = Map.ofEntries(Map.entry("celi", "stray"), Map.entry("cecil", "creeper"), Map.entry("kw", "wither_skeleton"), Map.entry("apo", "blaze"), Map.entry("tul", "skeleton"), Map.entry("dennis", "silverfish"),
		Map.entry("ashur", "magma_cube"), Map.entry("bones", "drowned"), Map.entry("capshun", "witch"), Map.entry("kettle", "slime"), Map.entry("sovereign", "zombie"), Map.entry("glitch", "endermite"), Map.entry("keeper", "spider"), Map.entry("vexis", "pillager"), Map.entry("gameboy", "creeper"), Map.entry("aristo", "evoker"), Map.entry("axiom", "silverfish"), Map.entry("fract", "skeleton"), Map.entry("galax", "slime"), Map.entry("patch", "husk"), Map.entry("vivi", "phantom"), Map.entry("allie", "pillager"), Map.entry("zib", "slime"), Map.entry("steve", "creeper"));
	/** the pack's own: no pets of these */
	private static final Set<String> OURS = Set.of("bm.npc", "bm.boss", "bm.elite", "bm.champion", "bm.blood", "bm.ally", "bm.ffpet", "bm.stalker", "bm.wil_body");
	private static final Map<UUID, Integer> SEEN = new HashMap<>();
	private static final Map<String, String> DIED = new HashMap<>();                              // (room id -> a name)

	static void init() {
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
			if (!e.entityTags().contains(KEPT)) return;
			String u = e.getUUID().toString();
			for (Live l : Rooms.LIVE.values()) if (l.h != null && l.h.pets.containsKey(u)) { DIED.put(l.id, l.h.pets.remove(u)); Rooms.dirty = true; }
		});
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> {
			if (e instanceof Mob m && m.isCustomNameVisible() && (m.entityTags().contains(KEPT) || m.entityTags().contains("bm.named"))) {
				m.setCustomNameVisible(false);
			}
		});
	}
	static void stopping() { SEEN.clear(); DIED.clear(); }

	/** on its way to somebody who asked for it, or there already */
	private static final String WANTED = "bm.wanted";

	/**
	 * (RoomLife.tick, each half second) the owner: "You'll want to make sure followers at home that are requesting a hostile mob... don't kill it when you somehow bring it to them." Nor those out with you: one of a sort that's been
	 * asked for is let be by all of them while it's in a boat, a minecart or on a lead, and once it's in that room (or in a cage that opens on it). Hit it yourself, and it's a monster like any other.
	 */
	static void escort(net.minecraft.server.MinecraftServer s) {
		Set<String> sorts = new HashSet<>();
		for (Rooms.Room r : Rooms.rooms()) if (WANTS.containsKey(r.key)) sorts.add(WANTS.get(r.key));
		for (ServerLevel lv : s.getAllLevels()) for (ServerPlayer p : lv.players()) for (Mob m : lv.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(48), x -> x instanceof Enemy && x.isAlive())) {
			boolean was = m.entityTags().contains(WANTED);
			if (m.entityTags().contains(KEPT) || !was && m.entityTags().contains("bm.named")) continue;
			boolean now = sorts.contains(kind(m)) && counts(m) && !(m.getLastHurtByMob() instanceof ServerPlayer)
				&& (m.isPassenger() && !(m.getVehicle() instanceof LivingEntity) || m.isLeashed() || inRoom(lv, m));
			if (now == was) { if (now) calm(lv, m); continue; }
			if (now) { m.addTag(WANTED); m.addTag("bm.named"); calm(lv, m); } else { m.removeTag(WANTED); if (!m.hasCustomName()) m.removeTag("bm.named"); }
		}
	}

	/** anybody already after it leaves off */
	private static void calm(ServerLevel lv, Mob m) {
		for (TamableAnimal f : lv.getEntitiesOfClass(TamableAnimal.class, m.getBoundingBox().inflate(32), x -> x.getTarget() == m && Followers.isPackFollower(x))) { f.setTarget(null); f.getNavigation().stop(); }
	}

	private static boolean inRoom(ServerLevel lv, Mob m) {
		for (Live l : Rooms.LIVE.values()) if (l.scan != null && !l.scan.stands.isEmpty() && kind(m).equals(WANTS.get(l.r.key)) && l.scan.stands.get(0).distSqr(m.blockPosition()) < 40 * 40 && in(lv, l).contains(m)) return true;
		return false;
	}

	/** (body/FollowerAI) not for a follower to go for */
	public static boolean spared(LivingEntity e) { return e.entityTags().contains(KEPT) || e.entityTags().contains(WANTED); }

	/** "an axolotl" */
	static String a(String kind) { String w = kind.replace('_', ' '); return ("aeiou".indexOf(w.charAt(0)) >= 0 ? "an " : "a ") + w; }
	private static String kind(Entity e) { return BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath(); }

	/** (the frame's page) */
	static List<String> page(Live l) {
		List<String> o = new ArrayList<>();
		if (l.h == null) return o;
		String n = Rooms.info(l.r.key).name();
		if (!l.h.pets.isEmpty()) o.add("Living here too: " + String.join(", ", l.h.pets.values()) + ".");
		String w = WANTS.get(l.r.key);
		if (w != null && !l.h.caged) o.add(n + " would like " + a(w) + " for company, safely caged: glass, iron bars or a fence.");
		return o;
	}

	private static boolean counts(LivingEntity e) {
		if (!(e instanceof Mob) || !e.isAlive() || e.isInvisible() || Followers.isPackFollower(e) || e.isVehicle() && e.getFirstPassenger() instanceof ServerPlayer) return false;
		for (String t : e.entityTags()) if (OURS.contains(t)) return false;
		return !(e instanceof net.minecraft.world.entity.npc.villager.AbstractVillager);
	}

	/** what's living in the room: in it, or in a tank or a cage that opens on it */
	static List<Mob> in(ServerLevel lv, Live l) {
		List<Mob> o = new ArrayList<>();
		if (l.scan == null || l.scan.cells.isEmpty()) return o;
		AABB box = null;
		for (BlockPos c : l.scan.cells) box = box == null ? new AABB(c) : box.minmax(new AABB(c));
		for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, box.inflate(2.5), Pets::counts)) {
			BlockPos b = e.blockPosition();
			boolean here = false;
			for (BlockPos q : BlockPos.betweenClosed(b.offset(-2, -1, -2), b.offset(2, 1, 2))) if (l.scan.cells.contains(q) && (q.equals(b) || clear(lv, q, b))) { here = true; break; }
			if (here) o.add((Mob) e);
		}
		return o;
	}
	/** nothing solid between: glass, bars, a fence, water or air (a mob in the next room's behind a wall) */
	private static boolean clear(ServerLevel lv, BlockPos a, BlockPos b) {
		int n = Math.max(Math.abs(a.getX() - b.getX()), Math.max(Math.abs(a.getY() - b.getY()), Math.abs(a.getZ() - b.getZ())));
		for (int i = 1; i < n; i++) {
			BlockPos m = BlockPos.containing(a.getX() + 0.5 + (b.getX() - a.getX()) * i / (double) n, a.getY() + 0.5 + (b.getY() - a.getY()) * i / (double) n, a.getZ() + 0.5 + (b.getZ() - a.getZ()) * i / (double) n);
			if (lv.getBlockState(m).canOcclude()) return false;
		}
		return true;
	}
	private static boolean caged(Live l, Mob m) { return !l.scan.cells.contains(m.blockPosition()) && !l.scan.cells.contains(m.blockPosition().above()); }

	/** (RoomLife.live, each second) true: it's said something of it */
	static boolean live(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (Life.now % 200 == 0) {
			// Sweep nearby loaded follower-named mobs (even if they wandered outside room cells) so nametags never show through walls.
			for (Mob m : lv.getEntitiesOfClass(Mob.class, l.host.getBoundingBox().inflate(32), e -> e.isCustomNameVisible() && (e.entityTags().contains(KEPT) || e.entityTags().contains("bm.named")))) {
				m.setCustomNameVisible(false);
			}
		}
		if (Life.now % 100 >= 20 || st.lying != 0 || !Dangers.has(l.r.key, "pt.new")) return false;
		boolean may = close && Chatter.quiet(near);
		String lost = DIED.get(l.id);
		if (lost != null) { if (may && Words.say(near, l.host, Dangers.word(l.r.key, "pt.gone").replace("{name}", lost), Chatter.Kind.ANSWER, "sad", "")) { DIED.remove(l.id); return true; } return false; }
		List<Mob> all = in(lv, l);
		boolean cage = false;
		Set<String> here = new HashSet<>();
		for (Mob m : all) {
			String u = m.getUUID().toString();
			here.add(u);
			boolean foe = m instanceof Enemy;
			cage |= foe && l.h.pets.containsKey(u);
			if (l.h.pets.containsKey(u)) {
				if (m.isCustomNameVisible() && (m.entityTags().contains(KEPT) || m.entityTags().contains("bm.named"))) m.setCustomNameVisible(false);
				if (m.hasCustomName() && !m.getCustomName().getString().equals(l.h.pets.get(u))) { l.h.pets.put(u, m.getCustomName().getString()); Rooms.dirty = true; }
				continue;
			}
			// (loose, that's no pet yet)
			if (foe && !caged(l, m)) { if (may && kind(m).equals(WANTS.get(l.r.key)) && !l.met.contains(u) && Words.say(near, l.host, Rooms.with(Dangers.word(l.r.key, "pt.loose"), "{pet}", a(kind(m))), Chatter.Kind.ANSWER, "surprised", "point")) { l.met.add(u); return true; } continue; }
			if (l.h.pets.size() >= 8) continue;
			// (it's to have settled in: a quarter of a minute, or a whole one where the walls have gaps and things wander through)
			if (SEEN.merge(m.getUUID(), 1, Integer::sum) < (l.scan.closed ? 3 : 12) || !may) continue;
			if (m.entityTags().contains(KEPT)) { l.h.pets.put(u, m.hasCustomName() ? m.getCustomName().getString() : "somebody"); Rooms.dirty = true; continue; }     // (a neighbor's named it)
			return meet(lv, l, st, near, m, foe);
		}
		if (cage != l.h.caged) { l.h.caged = cage; Rooms.dirty = true; }
		// (taken elsewhere, or set loose: it isn't dead, it just isn't here)
		for (String u : List.copyOf(l.h.pets.keySet())) if (here.contains(u)) l.away.remove(u); else if (l.away.merge(u, 1, Integer::sum) > 24) { l.away.remove(u); l.h.pets.remove(u); Rooms.dirty = true; }
		String w = WANTS.get(l.r.key);
		long day = Rooms.day(lv);
		if (may && w != null && !l.h.caged && l.h.moved && l.h.askDay + 2 < day && Life.chance(0.06) && Words.say(near, l.host, Rooms.with(Dangers.word(l.r.key, "pt.ask"), "{pet}", a(w)), Chatter.Kind.ANSWER, "", "tilt")) { l.h.askDay = day; Rooms.dirty = true; return true; }
		return false;
	}

	private static boolean meet(ServerLevel lv, Live l, Life.S st, ServerPlayer near, Mob m, boolean foe) {
		String key = l.r.key, k = kind(m), u = m.getUUID().toString();
		st.lookId = m.getId(); st.lookUntil = Life.now + 160;
		boolean yours = m instanceof TamableAnimal t && t.isTame() || m instanceof AbstractHorse h && h.isTamed();
		boolean cage = foe && Dangers.has(key, "pt.cage");
		// (first what it is; then, a few seconds on, what it's called)
		if ((!cage || m.hasCustomName()) && !l.met.contains(u)) {
			if (Words.say(near, l.host, Rooms.with(Dangers.word(key, "pt.new"), "{pet}", a(k)), Chatter.Kind.ANSWER, "surprised", st.f.isInSittingPose() ? "" : "tilt")) l.met.add(u);
			return true;
		}
		if (m.hasCustomName() || yours || !Dangers.has(key, "pt.names")) {
			String n = m.hasCustomName() ? m.getCustomName().getString() : yours ? null : "the " + k.replace('_', ' ');
			if (n == null) { SEEN.put(m.getUUID(), -200); return false; }                            // (yours: you'll name it, or you won't)
			keep(l, m, n, false);
			return false;
		}
		String name = name(key);
		if (name == null) return false;
		String line = Dangers.word(key, cage ? "pt.cage" : "pt.name");
		if (line == null || !Words.say(near, l.host, line.replace("{name}", name).replace("{pet}", a(k)), Chatter.Kind.ANSWER, "happy", st.f.isInSittingPose() ? "" : "cheer")) return true;
		keep(l, m, name, true);
		Life.particles(m, "minecraft:happy_villager", 6);
		lv.playSound(null, m.blockPosition(), net.minecraft.sounds.SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, net.minecraft.sounds.SoundSource.NEUTRAL, 0.6f, 1.2f);
		return true;
	}

	private static void keep(Live l, Mob m, String name, boolean tag) {
		if (tag) { m.setCustomName(Component.literal(name)); m.setCustomNameVisible(false); }
		if (tag || m.hasCustomName()) m.setPersistenceRequired();
		m.removeTag(WANTED); m.addTag(KEPT); m.addTag("bm.named");
		l.h.pets.put(m.getUUID().toString(), name);
		Rooms.dirty = true;
	}

	/** one of its names that nobody at home has */
	private static String name(String key) {
		Set<String> used = new HashSet<>();
		for (Live o : Rooms.LIVE.values()) if (o.h != null) used.addAll(o.h.pets.values());
		var all = Dangers.LINES.get(key).get("pt.names");
		List<String> can = new ArrayList<>(all); can.removeAll(used);
		if (can.isEmpty()) for (int i = 2; i < 9; i++) { String n = all.get(Rooms.rnd(all.size())) + " " + i; if (!used.contains(n)) return n; }
		return can.isEmpty() ? null : can.get(Rooms.rnd(can.size()));
	}

	/** (RoomLife.choose) one to go and see */
	static Mob one(ServerLevel lv, Live l) {
		if (l.h.pets.isEmpty()) return null;
		List<Mob> can = new ArrayList<>();
		for (Mob m : in(lv, l)) if (l.h.pets.containsKey(m.getUUID().toString())) can.add(m);
		return can.isEmpty() ? null : can.get(Rooms.rnd(can.size()));
	}

	/** a caged monster that's somebody's pet doesn't keep you from your bed */
	public static boolean kept(Entity e) { return e.entityTags().contains(KEPT); }
}
