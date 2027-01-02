package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.functions.CommandFunction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerFunctionManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;

import java.io.Reader;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 3.4o: QUEEN AVA'S HONOURS, KEPT BY THE COMPANION (the pack's half: modhonours.py). Three jobs of the pack's loops, done here
 * from bm/mod/honours.json on the same scores:
 * - each follower out keeps its owner's honour (bm.hn_<who>, from the owner online or a stand-in bm.ffa); when it differs from
 *   the one applied (bm.hnap), the pack's own p201/apply runs as the follower - so the ranks themselves are still the pack's;
 * - the Champion's regalia (bm.chp) rides the bone it's worn on (custom_data "a"): moved onto it each tick, its transformation
 *   copied when it changes, gone when its bone is;
 * - the Tide's Haste: a faint timer over 80 s (rank I) or 45 s (rank II) is brought down to it.
 * #honours bm.mod 1 tells the pack's lines to stand down; #nohonour bm.mod 1 hands them back (a test's A/B).
 */
public final class Honours {
	private Honours() {}

	record Folk(String tag, EntityType<?> type, String obj) {}
	static List<Folk> folk = List.of();
	static List<String> haste = List.of();
	static boolean regalia;
	static CommandFunction<CommandSourceStack> apply;

	static void load(MinecraftServer s) {
		folk = List.of(); haste = List.of(); regalia = false; apply = null;
		var res = s.getResourceManager().getResource(Identifier.fromNamespaceAndPath("bm", "mod/honours.json"));
		if (res.isEmpty()) return;
		try (Reader r = res.get().openAsReader()) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			List<Folk> f = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("folk")) {
				JsonObject x = e.getAsJsonObject();
				f.add(new Folk(x.get("tag").getAsString(), BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(x.get("type").getAsString())), x.get("obj").getAsString()));
			}
			List<String> h = new ArrayList<>();
			for (JsonElement e : o.getAsJsonArray("haste")) h.add(e.getAsString());
			apply = s.getFunctions().get(Identifier.parse(o.get("apply").getAsString())).orElse(null);
			if (apply == null && !f.isEmpty()) throw new IllegalStateException("no " + o.get("apply").getAsString());
			folk = f; haste = h; regalia = o.get("regalia").getAsBoolean();
		} catch (Exception ex) {
			net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the honours didn't load, the pack keeps them: {}", ex.toString());
			folk = List.of(); haste = List.of(); regalia = false; apply = null;
		}
	}

	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> {
			load(s);
			var sb = s.getScoreboard();
			for (String obj : new String[] { "bm.hn_chaos", "bm.hn_shadow", "bm.hn_vornsuit" }) {
				if (sb.getObjective(obj) == null)
					sb.addObjective(obj, net.minecraft.world.scores.criteria.ObjectiveCriteria.DUMMY,
						net.minecraft.network.chat.Component.literal(obj), net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.INTEGER, false, null);
			}
		});
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> { clearCache(); load(s); });
		ServerLifecycleEvents.SERVER_STOPPED.register(s -> clearCache());
		ServerTickEvents.START_SERVER_TICK.register(Honours::tick);
	}

	static Scoreboard sb;
	static Integer get(ScoreHolder h, Objective o) { if (o == null) return null; var i = sb.getPlayerScoreInfo(h, o); return i == null ? null : i.value(); }
	static void set(ScoreHolder h, Objective o, int v) { var i = sb.getPlayerScoreInfo(h, o); if (i == null || i.value() != v) sb.getOrCreatePlayerScore(h, o).set(v); }
	static final ScoreHolder HON = ScoreHolder.forNameOnly("#honours"), ME = ScoreHolder.forNameOnly("#me"), HV = ScoreHolder.forNameOnly("#hv"),
			FMODE = ScoreHolder.forNameOnly("#fmode"), FMP = ScoreHolder.forNameOnly("#fmp"), FPART = ScoreHolder.forNameOnly("#fpart");

	static void tick(MinecraftServer s) {
		if (folk.isEmpty() && haste.isEmpty() && !regalia) return;
		sb = s.getScoreboard();
		Objective mod = sb.getObjective("bm.mod");
		if (mod == null) return;
		boolean on = !Glue.flag(s, "#nohonour");
		set(HON, mod, on ? 1 : 0);
		if (!on) return;
		try { keep(s); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: honours failed", e); }
		try { haste(s); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Tide's Haste failed", e); }
	}

	/** each follower out: its owner's honour, applied by the pack when it changes */
	/** (life/Handover) this one, now: it's only just been made, and it's to be seen as it was */
	public static void fresh(MinecraftServer s) { if (sb == null) sb = s.getScoreboard(); if (Glue.flag(s, "#nohonour")) return; try { keep(s); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: honours failed", e); } }
	static void keep(MinecraftServer s) {
		Objective pid = sb.getObjective("bm.pid"), hnap = sb.getObjective("bm.hnap"), rng = sb.getObjective("bm.rng"), fmode = sb.getObjective("bm.fmode");
		if (pid == null || hnap == null || rng == null || folk.isEmpty()) return;
		CommandSourceStack base = null;
		Set<Entity> stands = Present.entities("bm.ffa");
		for (Folk f : folk) {
			Set<Entity> hosts = Present.entities(f.tag);
			Objective obj = sb.getObjective(f.obj);
			if (hosts == null || hosts.isEmpty()) continue;
			String fkey = f.obj.startsWith("bm.hn_") ? f.obj.substring(6) : f.obj;
			boolean elevated = net.blackmarket.companion.Rarity.isElevated(fkey);
			Objective kua = elevated ? sb.getObjective("bm.kua") : null;
			for (Entity e : hosts.toArray(Entity[]::new)) {
				if (e.isRemoved() || !e.isAlive() || e.getType() != f.type || !(e.level() instanceof ServerLevel lvl)) continue;
				if (elevated && e instanceof net.minecraft.world.entity.LivingEntity le) {
					// 8.3c: Legendaries receive modest Tier IV stats; Mythicals receive modest Tier V stats!
					applyElevatedHonour(le, hnap, kua, net.blackmarket.companion.Rarity.innateTier(fkey));
					continue;
				}
				Integer p = get(e, pid);
				if (p == null || p < 1) continue;
				int hv = 0;
				for (ServerPlayer pl : s.getPlayerList().getPlayers())
					if (p.equals(get(pl, pid))) { Integer v = get(pl, obj); hv = v == null ? 0 : v; }
				if (stands != null)
					for (Entity a : stands)
						if (!a.isRemoved() && a instanceof net.minecraft.world.entity.decoration.ArmorStand && p.equals(get(a, pid))) { Integer v = get(a, obj); hv = v == null ? 0 : v; }
				if (e.entityTags().contains("bm.rmpet")) {
					net.minecraft.world.scores.ScoreHolder whose = net.blackmarket.companion.life.Rooms.lord(e); if (whose == null) whose = net.blackmarket.companion.life.Rooms.stand(e);
					if (whose == null) continue;
					Integer v = get(whose, obj); hv = v == null ? 0 : v;
				}
				Integer was = get(e, hnap);
				if (was != null && was == hv) continue;
				set(e, hnap, hv);
				// (what the pack's own line had set by now: the follower's mode, id and quiet; whose; the rank)
				if (fmode != null) { Integer m = get(e, fmode); set(FMODE, rng, m == null ? 0 : m); }
				set(FMP, rng, p);
				set(FPART, rng, e.entityTags().contains("bm.fnop") ? 1 : 0);
				set(ME, pid, p); set(HV, rng, hv);
				if (base == null) base = s.getFunctions().getGameLoopSender();
				ServerFunctionManager.execute(apply, base.withEntity(e).withLevel(lvl).withPosition(e.position()).withRotation(e.getRotationVector()));
			}
		}
		// 4.1w / 8.2p: Sync Queen Ava's Honours for Companion-native followers (Chaos Gem, The Shadow, Elite Vorn)
		keepChaos(s, pid, hnap);
		keepShadowAndElite(s, hnap);
	}

	private static final Identifier ID_VIT = Identifier.fromNamespaceAndPath("bm", "royal_vitality");
	private static final Identifier ID_BUL = Identifier.fromNamespaceAndPath("bm", "royal_bulwark");
	private static final Identifier ID_MIG = Identifier.fromNamespaceAndPath("bm", "royal_might");

	private static void applyJavaHonour(net.minecraft.world.entity.LivingEntity le, Objective hnap, Objective kua, int hv) {
		Integer was = get(le, hnap);
		if (was != null && was == hv) return;
		set(le, hnap, hv);
		int d = Math.floorMod(hv, 1000);
		int vit = d % 10, bul = (d / 10) % 10, mig = (d / 100) % 10;
		if (kua != null) set(le, kua, mig);
		var mh = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
		if (mh != null) {
			mh.removeModifier(ID_VIT);
			if (vit > 0) mh.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_VIT, 0.2 * vit, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
			le.setHealth(le.getMaxHealth());
		}
		var ar = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
		if (ar != null) {
			ar.removeModifier(ID_BUL);
			if (bul > 0) ar.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_BUL, 3.0 * bul, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
		}
		var tg = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
		if (tg != null) {
			tg.removeModifier(ID_BUL);
			if (bul > 0) tg.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_BUL, bul, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
		}
		var ad = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
		if (ad != null) {
			ad.removeModifier(ID_MIG);
			if (mig > 0) ad.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_MIG, 0.15 * mig, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	/** 8.3c: Slight, balanced Tier IV (Legendary) and Tier V (Mythical) attribute bumps — strong, never crazy OP! */
	private static void applyElevatedHonour(net.minecraft.world.entity.LivingEntity le, Objective hnap, Objective kua, int tier) {
		int code = tier >= 5 ? 3777 : 2666;
		Integer was = get(le, hnap);
		if (was != null && was == code) return;
		set(le, hnap, code);
		if (kua != null) set(le, kua, 5);
		double hpMult  = tier >= 5 ? 1.30 : 1.15; // Tier III = +100%, Tier IV = +115%, Tier V = +130%
		double armor   = tier >= 5 ? 19.0 : 17.0; // Tier III = +15,   Tier IV = +17,   Tier V = +19
		double tough   = tier >= 5 ?  8.0 :  7.0; // Tier III = +5,    Tier IV = +7,    Tier V = +8
		double dmgMult = tier >= 5 ? 0.95 : 0.85; // Tier III = +75%,  Tier IV = +85%,  Tier V = +95%
		var mh = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH);
		if (mh != null) {
			mh.removeModifier(ID_VIT);
			mh.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_VIT, hpMult, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
			le.setHealth(le.getMaxHealth());
		}
		var ar = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR);
		if (ar != null) {
			ar.removeModifier(ID_BUL);
			ar.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_BUL, armor, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
		}
		var tg = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS);
		if (tg != null) {
			tg.removeModifier(ID_BUL);
			tg.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_BUL, tough, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
		}
		var ad = le.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE);
		if (ad != null) {
			ad.removeModifier(ID_MIG);
			ad.addPermanentModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(ID_MIG, dmgMult, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
		}
	}

	static void keepShadowAndElite(MinecraftServer s, Objective hnap) {
		Objective kua = sb.getObjective("bm.kua");
		for (ServerPlayer pl : s.getPlayerList().getPlayers()) {
			var sw = net.blackmarket.companion.life.OwnShadow.body(pl);
			if (sw != null && sw.isAlive()) {
				applyElevatedHonour(sw, hnap, kua, 5);
			}
			var vw = net.blackmarket.companion.life.OwnElite.body(pl);
			if (vw != null && vw.isAlive()) {
				applyElevatedHonour(vw, hnap, kua, 5);
			}
		}
	}

	static void keepChaos(MinecraftServer s, Objective pid, Objective hnap) {
		Set<Entity> hosts = Present.entities("bm.cxpet");
		if (hosts == null || hosts.isEmpty()) return;
		Objective kua = sb.getObjective("bm.kua");
		if (kua == null) kua = sb.addObjective("bm.kua", net.minecraft.world.scores.criteria.ObjectiveCriteria.DUMMY, net.minecraft.network.chat.Component.literal("bm.kua"), net.minecraft.world.scores.criteria.ObjectiveCriteria.RenderType.INTEGER, false, null);
		for (Entity e : hosts.toArray(Entity[]::new)) {
			if (e.isRemoved() || !e.isAlive() || !(e instanceof net.minecraft.world.entity.LivingEntity le)) continue;
			applyElevatedHonour(le, hnap, kua, 5);
		}
	}

	/** right before entity packets go out (after Places & Glue): regalia onto their bones in this level */
	static void afterBones(ServerLevel level) {
		MinecraftServer s = level.getServer();
		if (!regalia || Glue.flag(s, "#nohonour")) return;
		if (sb == null) sb = s.getScoreboard();
		try { regalia(level); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: regalia failed", e); }
	}

	/** 8.2g: O(1) cache from regalia piece UUID -> its bound bone Display UUID (avoids 20Hz 17x17x17 entity searches per regalia piece). */
	private static final java.util.Map<java.util.UUID, java.util.UUID> BONE_CACHE = new java.util.HashMap<>();
	public static void clearCache() { BONE_CACHE.clear(); }

	/** the Champion's regalia onto the bone each piece is worn on (null level = all levels) */
	static void regalia(ServerLevel onlyLevel) {
		Set<Entity> pieces = Present.entities("bm.chp");
		if (pieces == null || pieces.isEmpty()) { if (!BONE_CACHE.isEmpty()) BONE_CACHE.clear(); return; }
		boolean opt = net.blackmarket.companion.Perf.enabled;
		if (opt && BONE_CACHE.size() > 512) BONE_CACHE.clear();
		for (Entity e : pieces.toArray(Entity[]::new)) {
			if (e.isRemoved() || !(e instanceof Display.ItemDisplay d) || d.entityTags().contains("bm.chp_wil") || !(d.level() instanceof ServerLevel lvl)) continue;
			if (onlyLevel != null && lvl != onlyLevel) continue;
			CustomData cd = ((ItemDisplayAccess) d).bm$item().get(DataComponents.CUSTOM_DATA);
			String a = cd == null ? "" : cd.copyTag().getStringOr("a", "");
			if (a.isEmpty()) continue;                            // (the pack's macro can't run without it either)
			Display.ItemDisplay bone = null;
			if (opt) {
				java.util.UUID cachedId = BONE_CACHE.get(d.getUUID());
				if (cachedId != null && lvl.getEntity(cachedId) instanceof Display.ItemDisplay cb && !cb.isRemoved() && cb.entityTags().contains(a) && cb.distanceToSqr(d) <= 72.25) {
					bone = cb;
					net.blackmarket.companion.Perf.regaliaHits.incrementAndGet();
				}
			}
			if (bone == null) {
				double best = 1064.0001;
				Objective ids = sb.getObjective("bm.pid");
				Integer mine = OneOfEach.val(sb, d, ids);
				for (Display.ItemDisplay o : lvl.getEntitiesOfClass(Display.ItemDisplay.class, d.getBoundingBox().inflate(8.5), x -> x != d && x.entityTags().contains(a))) {
					// (3.6a: its own wearer's bone - the nearest of anybody's, and a crown hopped onto the framed Emma its Emma walked past)
					Integer whose = mine == null ? null : OneOfEach.val(sb, o, ids);
					if (whose != null && !whose.equals(mine)) continue;
					double q = o.distanceToSqr(d) + (mine != null && whose == null ? 1000 : 0);      // (a bone with no owner's mark: only if there's no other)
					if (q <= best) { best = q; bone = o; }
				}
				if (opt && bone != null) BONE_CACHE.put(d.getUUID(), bone.getUUID());
			}
			if (bone == null) { BONE_CACHE.remove(d.getUUID()); d.kill(lvl); continue; }
			if (d.getX() != bone.getX() || d.getY() != bone.getY() || d.getZ() != bone.getZ() || d.getYRot() != bone.getYRot() || d.getXRot() != bone.getXRot())
				d.teleportTo(lvl, bone.getX(), bone.getY(), bone.getZ(), Set.of(), bone.getYRot(), bone.getXRot(), false);
			var tb = DisplayAccess.bm$transformation(bone.getEntityData());
			if (!tb.equals(DisplayAccess.bm$transformation(d.getEntityData()))) {
				DisplayAccess da = (DisplayAccess) d;
				da.bm$setTransformation(tb);
				da.bm$setInterpolation(((DisplayAccess) bone).bm$interpolation());
				da.bm$setInterpolationDelay(0);
			}
		}
	}

	/** the Tide's Haste: a faint rests 80 s at rank I, 45 s at rank II */
	static void haste(MinecraftServer s) {
		if (haste.isEmpty()) return;
		Objective fret = sb.getObjective("bm.fret");
		if (fret == null) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			Integer r = get(p, fret);
			if (r == null || (r != 1 && r != 2)) continue;
			int cap = r == 1 ? 80 : 45;
			for (String cdn : haste) {
				Objective cd = sb.getObjective(cdn);
				Integer v = get(p, cd);
				if (v != null && v > cap) set(p, cd, cap);
			}
		}
	}
}
