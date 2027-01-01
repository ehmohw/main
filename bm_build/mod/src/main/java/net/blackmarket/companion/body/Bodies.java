package net.blackmarket.companion.body;

import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.2j: CUSTOM HITBOXES. A custom-modelled mob (a follower, a boss, a kaiju) is an invisible vanilla host with its body drawn
 * by item displays the datapack moves each tick. Without the mod you hit the host's plain box, and the click boxes the pack
 * puts over it - the datapack's fallback, untouched. With the mod, the body is the model: its parts' boxes (Geom), so a
 * blow, an arrow or a right-click lands where you see the mob, and not in the air beside it.
 *
 * Which parts are whose (worked out here, every half second, near players; never saved): a part is an item or block display
 * with a shape, tagged bm.*, that doesn't turn to face you. Its host is an invisible Mob tagged bm.*, within reach of it
 * (8 blocks, or twice the host's own size) and sharing a tag stem with it (bm.bop_head and bm.bopet: "bo"); the nearest, and
 * kept while it stays near. A host's TARGETS are what a hit on its body counts as: the click box riding it (a follower's
 * bm.<ab>hit - right-click to sit, its menu), else the boss's relay boxes near it (bm.bhit: a blow passed to the boss),
 * else the host itself. Each modded player is sent the bodies near them ({screen:"bodies", b:[{a, t:[..], p:[..]}]}) when
 * they change; the client tests your crosshair against them (PickBodyMixin). The server tests arrows (ProjectileBodyMixin)
 * and lets a blow reach a part that is farther than the host's plain box (ReachBodyMixin).
 */
public final class Bodies {
	private Bodies() {}

	/** a host's body: its parts and what a hit on them counts as */
	public static final class Body {
		public final Mob host;
		public final List<Display> parts = new ArrayList<>();
		public final List<Entity> targets = new ArrayList<>();
		Body(Mob host) { this.host = host; }

		/** where along from->to (0..1) the segment first meets the body (each box grown by margin), or -1 */
		public double clip(Vec3 from, Vec3 to, double margin) {
			double best = -1;
			for (Display d : parts) {
				float[][] bs = Geom.boxesOf(d);
				if (bs == null || d.isRemoved()) continue;
				Matrix4f w = Geom.world(d, d.position().subtract(from), d.getYRot(), d.getXRot(), DisplayAccess.bm$transformation(d.getEntityData()));
				for (float[] b : bs) {
					double t = Geom.clip(w, b, Vec3.ZERO, to.subtract(from), margin);
					if (t >= 0 && (best < 0 || t < best)) best = t;
				}
			}
			return best;
		}

		/** the part the segment from->to meets first (each box grown by margin), or null - 3.2l: a boss's weak points */
		public Display part(Vec3 from, Vec3 to, double margin) {
			double best = -1; Display hit = null;
			for (Display d : parts) {
				float[][] bs = Geom.boxesOf(d);
				if (bs == null || d.isRemoved()) continue;
				Matrix4f w = Geom.world(d, d.position().subtract(from), d.getYRot(), d.getXRot(), DisplayAccess.bm$transformation(d.getEntityData()));
				for (float[] b : bs) {
					double t = Geom.clip(w, b, Vec3.ZERO, to.subtract(from), margin);
					if (t >= 0 && (best < 0 || t < best)) { best = t; hit = d; }
				}
			}
			return hit;
		}

		/** the whole body as one box (the host's own box with it) */
		public AABB bounds() {
			AABB u = host.getBoundingBox();
			for (Display d : parts) {
				float[][] bs = Geom.boxesOf(d);
				if (bs == null || d.isRemoved()) continue;
				Matrix4f w = Geom.world(d, d.position().subtract(host.position()), d.getYRot(), d.getXRot(), DisplayAccess.bm$transformation(d.getEntityData()));
				for (float[] b : bs) u = u.minmax(Geom.bounds(w, b).move(host.position()));
			}
			return u;
		}
	}

	private static final Map<Level, Map<Integer, Body>> BY_HOST = new HashMap<>();     // host id -> its body
	private static final Map<Level, Map<Integer, Body>> BY_MEMBER = new HashMap<>();   // host and target ids -> the body
	private static final Map<Integer, Integer> PART_HOST = new HashMap<>();            // (sticky: a part's host, by id)
	private static final Map<UUID, String> SENT = new HashMap<>();
	private static final double SCAN = 48, SEND = 64;

	private static boolean soon;
	/** (a part that's only just been put on something: everybody's told this tick, not in half a second) */
	public static void soon() { soon = true; }

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(s -> { if (soon || net.blackmarket.companion.Perf.every(s.getTickCount(), 10, 3)) { soon = false; refresh(s); } });
		// (a player who joins - or comes back - has none of the bodies yet: send them all afresh)
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.JOIN.register((h, sender, s) -> SENT.remove(h.getPlayer().getUUID()));
		net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents.DISCONNECT.register((h, s) -> SENT.remove(h.getPlayer().getUUID()));
	}

	/** the body a host or one of its targets belongs to (null for anything else) */
	public static Body of(Entity e) {
		Map<Integer, Body> m = BY_MEMBER.get(e.level());
		Body b = m == null ? null : m.get(e.getId());
		return b != null && !b.host.isRemoved() ? b : null;
	}

	/** every body in this level whose box meets the given one */
	public static List<Body> near(Level level, AABB box) {
		Map<Integer, Body> m = BY_HOST.get(level);
		if (m == null || m.isEmpty()) return List.of();
		List<Body> out = new ArrayList<>();
		for (Body b : m.values()) if (!b.host.isRemoved() && b.host.getBoundingBox().inflate(reach(b.host)).intersects(box)) out.add(b);
		return out;
	}

	/** every body worked out, in every level (the last half-second's list) */
	public static List<Body> all() {
		List<Body> out = new ArrayList<>();
		for (Map<Integer, Body> m : BY_HOST.values()) for (Body b : m.values()) if (!b.host.isRemoved()) out.add(b);
		return out;
	}

	public static boolean any(Level level) {
		Map<Integer, Body> m = BY_HOST.get(level);
		return m != null && !m.isEmpty();
	}

	static double reach(Mob host) {
		return Math.max(8.0, 2.0 * Math.max(host.getBbWidth(), host.getBbHeight()));
	}

	static boolean bm(Entity e) {
		for (String t : e.entityTags()) if (t.startsWith("bm.")) return true;
		return false;
	}

	private static final java.util.Set<java.util.UUID> CROWD = new java.util.HashSet<>();      // (the crowd rats already checked)

	/** 3.6c: what stands where it was put, though its tag starts as a follower's does (kin goes by those two letters). The owner: "Pearlman's golden
	 *  statue follows the player around" (bm.pmstd / bm.pmpet) - and so did any doll near Donado (bm.dolld / bm.donado), and Emma's near Emma. */
	private static final java.util.Set<String> SET_DOWN = java.util.Set.of("bm.pmstd", "bm.dolld", "bm.emmad", "bm.dstat", "bm.gstat", "bm.knsd", "bm.lepd", "bm.cabprop", "bm.apedestal", "bm.ashow",
		"bm.don_pen", "bm.don_plate", "bm.frog_hut", "bm.frog_plate", "bm.p29disp", "bm.kttoy", "bm.ezcrumb", "bm.mzanv", "bm.sxmound", "bm.svanc", "bm.omttl", "bm.boomd", "bm.gxcage", "bm.xc_cyan", "bm.xc_green", "bm.xc_red", "bm.xc_violet",
		"bm.apspit", "bm.apfire", "bm.apglob", "bm.kxboulder", "bm.tuharp", "bm.rwshell", "bm.axfl",
		"bm.vxw", "bm.vxpy", "bm.hput");          // (3.7a, the owner: "vexis is teleporting the broken mech with him in phase 2": the warframe's wreck and the pylons, by Vexis's own bm.vx.. tags)

	static boolean skipPart(Display d) {
		var tags = d.entityTags();
		for (String t : tags) if (SET_DOWN.contains(t) || t.startsWith("bm.doll_")) return true;
		return tags.contains("bm.cgbd") || tags.contains("bm.cgbdp") || tags.contains("bm.fxs")
			|| tags.contains("bm.crowd") || tags.contains("bm.walker") || tags.contains("bm.acrew")
			|| tags.contains("bm.gvdrat") || tags.contains("bm.vledger_d") || tags.contains("bm.key_display")
			|| tags.contains("bm.cxp_statue") || tags.contains("bm.cxdoll") || tags.contains("bm.cxcrys") || tags.contains("bm.cxshard") || tags.contains("bm.cxfig")
			|| tags.contains("bm.wep_statue") || tags.contains("bm.wedoll") || tags.contains("bm.wefig") || tags.contains("bm.weforge")
			|| tags.contains("bm.miredrape");
	}

	private static boolean metaTag(String t) {
		return t.startsWith("bm.crw_") || t.startsWith("bm.mt") || t.equals("bm.seen") || t.equals("bm.new")
			|| t.equals("bm.td") || t.equals("bm.r3d") || t.equals("bm.rv") || t.equals("bm.lfp")
			|| t.equals("bm.ally") || t.equals("bm.named") || t.equals("bm.hold") || t.equals("bm.park");
	}

	/** do two entities share a tag stem (bm.bop_head / bm.bopet: "bo")? */
	static boolean kin(Entity a, Entity b) {
		var ta = a.entityTags();
		var tb = b.entityTags();
		if (ta.contains("bm.npc") != tb.contains("bm.npc")) return false;
		if (ta.contains("bm.rat_sprite") && a.distanceTo(b) > 1.5) return false;
		for (String x : ta) {
			if (!x.startsWith("bm.") || x.length() < 5 || metaTag(x)) continue;
			for (String y : tb)
				if (y.startsWith("bm.") && y.length() >= 5 && !metaTag(y) && x.charAt(3) == y.charAt(3) && x.charAt(4) == y.charAt(4)) return true;
		}
		return false;
	}

	/** 3.7c: whose each part is, from the moment its own mob made it (SummonMixin). Two of a kind side by side can't take each other's; and a part whose own mob is here is never another's. */
	private static final Map<Integer, Integer> BORN = new HashMap<>();
	public static void born(Display d, Mob m) { if (kin(d, m) && !skipPart(d)) BORN.put(d.getId(), m.getId()); }

	/** 3.6t (two players' Leos side by side: one left with the other's arms and head): a follower's part carries its owner's number (bm.pid), as the follower does. If
	 *  they differ, it's another's, however near it is. (Only followers: a boss's or a shopkeeper's parts needn't be numbered alike.) */
	private static boolean others(net.minecraft.world.scores.Scoreboard sb, net.minecraft.world.scores.Objective pid, Display d, Mob host) {
		Integer own = BORN.get(d.getId());
		if (own != null && own != host.getId() && host.level().getEntity(own) instanceof Mob o && o.isAlive()) return true;
		// (6.5b: somebody who's called and hasn't joined anybody - bm.??encp - is nobody's body: with your own of that one beside them, the two swapped limbs)
		if (net.blackmarket.companion.Followers.isPackFollower(host)) for (String t : d.entityTags()) if (t.length() == 9 && t.endsWith("encp")) return true;
		// (3.7a: Admiral Vexis and its three decoys, all bm.vx..: each one's parts are its own)
		for (String t : d.entityTags()) {
			if (t.equals("bm.avx_part")) return !host.entityTags().contains("bm.avx");
			if (t.length() == 7 && t.startsWith("bm.vxc")) return !host.entityTags().contains("bm.vxcl" + t.charAt(6));
		}
		if (pid == null || !net.blackmarket.companion.Followers.isPackFollower(host)) return false;
		var a = sb.getPlayerScoreInfo(d, pid);
		var b = sb.getPlayerScoreInfo(host, pid);
		return a != null && b != null && a.value() > 0 && b.value() > 0 && a.value() != b.value();
	}

	static void refresh(MinecraftServer s) {
		var sb = s.getScoreboard();
		var pid = sb.getObjective("bm.pid");
		Map<Integer, Integer> sticky = new HashMap<>();
		if (s.getTickCount() % 1200 < 10) BORN.keySet().removeIf(i -> { for (ServerLevel l : s.getAllLevels()) if (l.getEntity(i) != null) return false; return true; });
		for (ServerLevel level : s.getAllLevels()) {
			Map<Integer, Body> hosts = new HashMap<>(), members = new HashMap<>();
			List<Display> parts = new ArrayList<>(), loose = new ArrayList<>();
			List<Interaction> relays = new ArrayList<>();
			List<Display> worn = new ArrayList<>();            // (a Champion's medal and regalia: pieces that wear a bone)
			java.util.Set<Integer> seen = new java.util.HashSet<>();
			java.util.Set<Integer> hide = new java.util.HashSet<>();     // (3.2t: every invisible pack mob - a host the client never draws, measured parts or not)
			for (ServerPlayer p : level.players()) {
				for (Entity e : level.getEntities((Entity) null, p.getBoundingBox().inflate(SCAN), Bodies::bm)) {
					if (!seen.add(e.getId())) continue;
					if (e instanceof Display.ItemDisplay cd && cd.tickCount > 200 && cd.entityTags().contains("bm.crowd") && CROWD.add(cd.getUUID())) {
						// (3.5d: clean up any stray Black Market crowd/guard rat dragged outside the Market by the old kin() bug.
						//  3.5s: each rat looked at once, ten seconds after it loads: this ran a 96-block search for every rat twice a
						//  second, and a Market still loading round you, its marker not there yet, lost its crowd for good)
						boolean inMkt = !level.getEntities((Entity) null, cd.getBoundingBox().inflate(96),
							x -> x.entityTags().contains("bm.mkt") || x.entityTags().contains("bm.market_door")).isEmpty()
							|| !level.getEntities((Entity) null, cd.getBoundingBox().inflate(48),
							x -> x instanceof Mob && x.entityTags().contains("bm.npc")).isEmpty();
						if (!inMkt) { cd.discard(); continue; }
					}
					if (e instanceof Mob m && m.isInvisible() && m.isAlive()) {
						// The Headless Horseman (bm.hhm) uses vanilla invisibility to hide his skull while wearing armor, spear & jack-o'-lantern (no ItemDisplay rig).
						if (!m.entityTags().contains("bm.hhm")) { hosts.put(m.getId(), new Body(m)); hide.add(m.getId()); }
					}
					else if (e instanceof Display.ItemDisplay w && boneTag(w) != null) worn.add(w);
					else if (e instanceof Display d && !skipPart(d) && Geom.boxesOf(d) != null) parts.add(d);
					else if (e instanceof Display d && !skipPart(d)) loose.add(d);
					else if (e instanceof Interaction i && i.entityTags().contains("bm.bhit")) relays.add(i);
				}
			}
			if (!hosts.isEmpty()) {
				for (Display d : parts) {
					Body owner = null;
					Integer was = PART_HOST.get(d.getId());
					if (was != null && hosts.containsKey(was) && d.distanceTo(hosts.get(was).host) <= reach(hosts.get(was).host) + 2 && !others(sb, pid, d, (Mob) hosts.get(was).host)) owner = hosts.get(was);
					else {
						double best = Double.MAX_VALUE;
						for (Body b : hosts.values()) {
							if (d.entityTags().contains("bm.npc") != b.host.entityTags().contains("bm.npc")) continue;
							double dist = d.distanceTo(b.host);
							if (dist <= reach(b.host) && dist < best && kin(d, b.host) && !others(sb, pid, d, (Mob) b.host)) { best = dist; owner = b; }
						}
					}
					if (owner == null) continue;
					owner.parts.add(d);
					sticky.put(d.getId(), owner.host.getId());
				}
				// (3.4u: the rest of each body - its parts whose shape the mod doesn't know: a look's or a form's model, a cosmetic,
				//  a shiny palette. They're its own when they carry the same part prefix as its known parts (bm.ep_ from bm.ep_head)
				//  or its roster prefix. Before, they weren't in the body at all: the glue carried the known parts on with the host
				//  each tick and left these a tick behind, so a moving follower came apart - the owner: "Emma's model just separated
				//  terribly as she was fighting ... her entire torso rising above her head". Their shape stays unknown: they move
				//  with the body, they're not hit.)
				Map<Body, java.util.Set<String>> pres = new HashMap<>();
				for (Body b : hosts.values()) {
					java.util.Set<String> ps = new java.util.HashSet<>();
					for (Display d : b.parts) for (String t : d.entityTags()) { int u = t.indexOf('_'); if (t.startsWith("bm.") && u > 3) ps.add(t.substring(0, u + 1)); }
					var who = net.blackmarket.companion.life.Roster.of(b.host);
					if (who != null) ps.add(who.pre);
					if (b.host.entityTags().contains("bm.cxpet") || b.host.entityTags().contains("bm.cxboss")) ps.add("bm.cxp_");
					if (b.host.entityTags().contains("bm.wepet")) ps.add("bm.wep_");
					pres.put(b, ps);
				}
				for (Display d : loose) {
					Body owner = null;
					Integer was = PART_HOST.get(d.getId());
					if (was != null && hosts.containsKey(was) && d.distanceTo(hosts.get(was).host) <= reach(hosts.get(was).host) + 2 && !others(sb, pid, d, (Mob) hosts.get(was).host)) owner = hosts.get(was);
					else {
						double best = Double.MAX_VALUE;
						for (Body b : hosts.values()) {
							if (d.entityTags().contains("bm.npc") != b.host.entityTags().contains("bm.npc")) continue;
							double dist = d.distanceTo(b.host);
							if (dist > reach(b.host) || dist >= best) continue;
							boolean mine = false;
							for (String t : d.entityTags()) { int u = t.indexOf('_'); if (u > 3 && pres.get(b).contains(t.substring(0, u + 1))) { mine = true; break; } }
							if (mine && !others(sb, pid, d, (Mob) b.host)) { best = dist; owner = b; }
						}
					}
					if (owner == null) continue;
					owner.parts.add(d);
					sticky.put(d.getId(), owner.host.getId());
				}
				hosts.values().removeIf(b -> b.parts.isEmpty());
				for (Body b : hosts.values()) for (Entity r : b.host.getPassengers()) if (r instanceof Interaction) b.targets.add(r);
				for (Interaction r : relays) {
					Body owner = null; double best = Double.MAX_VALUE;
					for (Body b : hosts.values()) {
						double dist = r.distanceTo(b.host);
						if (dist <= reach(b.host) && dist < best && b.targets.stream().noneMatch(t -> t.getVehicle() == b.host)) { best = dist; owner = b; }
					}
					if (owner != null) owner.targets.add(r);
				}
				for (Body b : hosts.values()) {
					if (b.targets.isEmpty()) b.targets.add(b.host);
					members.put(b.host.getId(), b);
					for (Entity t : b.targets) members.put(t.getId(), b);
				}
			}
			BY_HOST.put(level, hosts);
			BY_MEMBER.put(level, members);
			// (each piece's bone: the nearest display carrying the tag the piece names - as the pack's own p205/follow finds it)
			List<int[]> links = new ArrayList<>();
			for (Display w : worn) {
				String tag = boneTag((Display.ItemDisplay) w);
				Display bone = null; double best = 64;
				for (Display d : level.getEntitiesOfClass(Display.class, w.getBoundingBox().inflate(8), d -> d != w && d.entityTags().contains(tag))) {
					double dd = d.distanceToSqr(w);
					if (dd < best) { best = dd; bone = d; }
				}
				if (bone != null) links.add(new int[] { w.getId(), bone.getId(), });
			}
			for (ServerPlayer p : level.players()) send(p, hosts.values(), links, hide);
		}
		PART_HOST.clear();
		PART_HOST.putAll(sticky);
		SENT.keySet().retainAll(s.getPlayerList().getPlayers().stream().map(Entity::getUUID).toList());
	}

	/** the bodies near a modded player, when they've changed since the last time */
	/** a piece that wears a bone (a Champion's medal or regalia: item_model bm:champ_..., custom_data {a:"bm.<bone tag>"}) -> that tag */
	static String boneTag(Display.ItemDisplay d) {
		var st = ((net.blackmarket.companion.mixin.ItemDisplayAccess) d).bm$item();
		var model = st.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
		var cd = st.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
		if (model == null || !model.getPath().startsWith("champ_") && (cd == null || !cd.copyTag().getBooleanOr("bmwear", false))) return null;      // (3.7p, or a costume: life/Holidays)
		String a = cd == null ? "" : cd.copyTag().getStringOr("a", "");
		return a.startsWith("bm.") ? a : null;
	}

	static void send(ServerPlayer p, java.util.Collection<Body> bodies, List<int[]> links, java.util.Set<Integer> hide) {
		if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) return;
		ListTag list = new ListTag();
		StringBuilder key = new StringBuilder();
		for (Body b : bodies) {
			if (b.host.distanceTo(p) > SEND) continue;
			int[] t = b.targets.stream().mapToInt(Entity::getId).toArray(), pa = b.parts.stream().mapToInt(Entity::getId).sorted().toArray();
			CompoundTag c = new CompoundTag();
			c.putInt("a", b.host.getId());
			c.put("t", new IntArrayTag(t));
			c.put("p", new IntArrayTag(pa));
			// (3.4a: a roster follower's key and each part's role, in the order of p - the client's follower life moves its bones)
			var who = net.blackmarket.companion.life.Roster.of(b.host);
			String roles = "";
			if (who != null) {
				StringBuilder rs = new StringBuilder();
				for (int id : pa) { Entity e = p.level().getEntity(id); String r = e == null ? null : net.blackmarket.companion.life.Roster.role(who, e); rs.append(r == null ? "" : r).append(','); }
				roles = rs.toString();
				c.putString("k", who.key);
				c.putString("r", roles);
			}
			list.add(c);
			key.append(b.host.getId()).append(Arrays.toString(t)).append(Arrays.toString(pa)).append(roles).append(';');
		}
		List<Integer> flat = new ArrayList<>();
		for (int[] l : links) {
			Entity piece = p.level().getEntity(l[0]);
			if (piece == null || piece.distanceTo(p) > SEND) continue;
			flat.add(l[0]); flat.add(l[1]);
		}
		int[] wear = flat.stream().mapToInt(Integer::intValue).toArray();
		key.append("w").append(Arrays.toString(wear));
		// (3.2t: the owner saw the Gem's host under its model - a host whose parts had no shape the server could measure was
		// never named, so never hidden. Now every invisible pack mob near you is named, to be hidden, whatever its parts.)
		int[] hid = hide.stream().filter(id -> { Entity h = p.level().getEntity(id); return h != null && h.distanceTo(p) <= SEND; }).mapToInt(Integer::intValue).sorted().toArray();
		key.append("h").append(Arrays.toString(hid));
		String k = p.level().dimension() + ":" + key;
		if (k.equals(SENT.get(p.getUUID()))) return;
		SENT.put(p.getUUID(), k);
		CompoundTag tag = new CompoundTag();
		tag.putString("screen", "bodies");
		tag.put("b", list);
		tag.put("w", new IntArrayTag(wear));
		tag.put("h", new IntArrayTag(hid));
		ServerPlayNetworking.send(p, new BmPayload.ToClient(tag));
	}
}
