package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.math.Transformation;
import java.io.InputStreamReader;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.blackmarket.companion.BMCompanion;
import net.blackmarket.companion.Followers;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * 6.8: THE ELITE VORN. The owner: "incorporate some elite vorn with new, taller designs. They can spawn on invasion nights or by dreadnoughts. Menacing, they have their own boss bar and intense alien music. They hit hard against followers, too, and spawn with a alien mire and some elite bioengineered troops. They love to toy and attack
 * more aggressively against players with final boss armor/weapons + the holy variants." And: "Elite vorn can spawn around crashed UFO. Rarely in the morning and more often at night, only once Vorn has been attacked in a dreadnought (so invasion nights are active)."
 *   THE FLAYER (fl) a glaive, and long legs: it's on you, and it's behind you, and the glaive's coming back.   THE VOICE (vo) doesn't touch the ground: bolts, a crown of beams, the floor falling up.   THE SPLICER (sp) is a wall: pods, quakes, and a claw.
 *   They fight as the Dread Shadows do (Shadows, Duel): in phrases, a move into the next, every blow shown first, and a breath after that's yours. Between two of them they'll as soon laugh at you, or pick you up and look at you.
 *   At half: it goes down, something in its back gives, and he thumps the console till it comes back. Nothing blesses you till it's over; and the ship's guns find the place.
 *   THEY'RE SUITS (the owner: "the implication be these are mech suits for small vorn"): there's one of the ordinary little Vorn at the controls, behind glass; and when it's beaten he gets out and calls the ship. What he leaves behind is Vorn DNA; enough of it, and one of the suits is yours (OwnElite).
 *   Its body's made of its bones (data/bmcompanion/elites.json; elite_art.py), and moved by poses: where each joint's to be, and how fast it's to get there (Rig).
 * Nothing of it's saved. /bmcompanion switch elitevorn; /bmcompanion town flayer|voice|splicer.
 */
public final class Elites {
	private Elites() {}
	public static final String HOST = "bm.velhost";
	private static final boolean DEBUG = Boolean.getBoolean("bmcompanion.debug");
	static final Map<String, Integer> COL = Map.of("fl", 0x5CFF70, "vo", 0xC27DFF, "sp", 0xFF7A3A); static final Map<String, String> NAME = Map.of("fl", "The Flayer", "vo", "The Voice", "sp", "The Splicer"), SAYS = Map.of("fl", "Somebody small is driving it, very well", "vo", "Somebody small is up there, listening to you think", "sp", "Somebody small has always wanted to try this");

	// ================================================================ its bones
	static final class Bone { String n, model; int up = -1; Vector3f off; Display.ItemDisplay d; final Quaternionf now = new Quaternionf(), to = new Quaternionf(); float rate = .2f; }
	private static JsonObject shapes;
	private static final float RAD = (float) Math.PI / 180;
	/** "bone x y z; ..." in degrees: x swings a hanging limb forward (and leans a body back), z lifts it out to its right */
	private static final Map<String, String> IDLE = Map.of(
		"fl", "hip -6 0 0; chest -12 0 0; head 14 0 0; uarmr 10 0 24; farmr 42 0 0; weapon -26 0 0; uarml 10 0 -20; farml 40 0 0; thighr 32 0 5; shinr -52 0 0; footr 26 0 0; thighl 14 0 -5; shinl -40 0 0; footl 32 0 0; cape0 -8 0 -4; cape1 -6 0 0; cape2 -8 0 4",
		"vo", "chest -4 0 0; head 6 0 0; uarmr 14 0 40; farmr 46 0 -22; uarml 14 0 -40; farml 46 0 22; warmr 30 0 14; warmfr 84 0 -30; warml 30 0 -14; warmfl 84 0 30; feel0 -8 0 -6; feel1 6 0 0; feel2 -6 0 8",
		"sp", "hip -6 0 0; chest -12 0 0; head 12 0 0; uarmr 12 0 14; farmr 34 0 0; uarml 20 0 -12; farml 44 0 18; thighr 12 0 7; shinr -14 0 0; footr 8 0 0; thighl 8 0 -7; shinl -10 0 0; footl 8 0 0");
	private static final Map<String, String> POSE = new HashMap<>();
	private static void p(String k, String s) { POSE.put(k, s); }
	static {
		p("fl.wind1", "hip -10 34 0; chest -14 30 0; uarmr 40 0 74; farmr 30 0 0; weapon -60 0 0; uarml 30 0 -40; thighr 46 0 8; shinr -60 0 0; thighl -10 0 -6; shinl -30 0 0"); p("fl.hit1", "hip -14 -34 0; chest -22 -44 0; uarmr 74 0 -34; farmr 12 0 0; weapon -84 0 0; uarml -30 0 -40; thighr 10 0 6; shinr -30 0 0; thighl 46 0 -6; shinl -60 0 0");
		p("fl.wind2", "hip -10 -36 0; chest -14 -40 0; uarmr 60 0 -48; farmr 40 0 0; weapon -70 0 0; uarml 10 0 -50; thighl 46 0 -8; shinl -60 0 0"); p("fl.hit2", "hip -14 34 0; chest -20 44 0; uarmr 60 0 70; farmr 6 0 0; weapon -84 0 0; uarml 40 0 -30; thighr 46 0 6; shinr -60 0 0; thighl -6 0 -6");
		p("fl.wind3", "hip 6 0 0; chest 16 0 0; head -10 0 0; uarmr 168 0 14; farmr 34 0 0; weapon -40 0 0; uarml 158 0 -16; farml 40 0 0; thighr 40 0 5; shinr -66 0 0; thighl 30 0 -5; shinl -60 0 0"); p("fl.hit3", "hip -24 0 0; chest -46 0 0; head 30 0 0; uarmr 62 0 -8; farmr 4 0 0; weapon -88 0 0; uarml 60 0 10; farml 6 0 0; thighr 64 0 6; shinr -70 0 0; thighl -12 0 -6; shinl -30 0 0");
		p("fl.throw", "chest -20 -40 0; uarmr 96 0 -10; farmr 4 0 0; uarml -30 0 -44"); p("fl.point", "chest -8 -14 0; uarmr 84 0 0; farmr 6 0 0; weapon -80 0 0; uarml 10 0 -30; head 8 0 0"); p("fl.crouch", "hip -14 0 0; chest -34 0 0; head 34 0 0; uarmr -20 0 40; farmr 60 0 0; uarml 60 0 -30; farml 70 0 0; thighr 74 0 14; shinr -110 0 0; footr 42 0 0; thighl 60 0 -14; shinl -104 0 0; footl 50 0 0");
		p("fl.roar", "hip 4 0 0; chest 22 0 0; head -30 0 0; uarmr -10 0 72; farmr 40 0 0; uarml -10 0 -72; farml 40 0 0"); p("fl.kneel", "hip -20 0 0; chest -40 0 0; head 40 0 0; uarmr 60 0 10; farmr 60 0 0; weapon -140 0 0; uarml 30 0 -10; farml 20 0 0; thighr 84 0 8; shinr -96 0 0; footr 14 0 0; thighl -6 0 -6; shinl -86 0 0; footl 60 0 0"); p("fl.taunt", "chest 4 14 0; head 4 0 16; uarmr 6 0 30; farmr 20 0 0; uarml 70 0 -10; farml 74 0 0"); p("fl.grab", "chest -16 24 0; uarml 92 0 6; farml 8 0 0; uarmr -20 0 40"); p("fl.limp", "hip -10 0 10; chest -30 0 10; head 50 0 10; uarmr 40 0 10; farmr 10 0 0; uarml 40 0 -10; farml 10 0 0; thighr 40 0 5; shinr -80 0 0; thighl 40 0 -5; shinl -80 0 0");
		p("vo.wind1", "chest 6 26 0; uarmr 60 0 88; farmr 40 0 0; uarml 20 0 -30"); p("vo.hit1", "chest -16 -30 0; uarmr 88 0 -20; farmr 6 0 0; uarml -10 0 -50"); p("vo.wind2", "chest 6 -26 0; uarml 60 0 -88; farml 40 0 0; uarmr 20 0 30"); p("vo.hit2", "chest -16 30 0; uarml 88 0 20; farml 6 0 0; uarmr -10 0 50"); p("vo.wind3", "chest 16 0 0; head -20 0 0; uarmr 160 0 30; farmr 30 0 0; uarml 160 0 -30; farml 30 0 0; warmr 120 0 30; warml 120 0 -30"); p("vo.hit3", "chest -26 0 0; head 20 0 0; uarmr 70 0 0; farmr 4 0 0; uarml 70 0 0; farml 4 0 0; warmr 70 0 10; warmfr 10 0 0; warml 70 0 -10; warmfl 10 0 0");
		p("vo.throw", "chest -10 0 0; uarmr 96 0 14; farmr 4 0 0; uarml 96 0 -14; farml 4 0 0"); p("vo.point", "chest -6 0 0; uarmr 88 0 6; farmr 4 0 0"); p("vo.crouch", "chest -20 0 0; head 20 0 0; uarmr 30 0 20; farmr 100 0 -30; uarml 30 0 -20; farml 100 0 30"); p("vo.roar", "chest 20 0 0; head -26 0 0; uarmr 60 0 110; farmr 10 0 0; uarml 60 0 -110; farml 10 0 0; warmr 40 0 80; warmfr 10 0 0; warml 40 0 -80; warmfl 10 0 0"); p("vo.kneel", "chest -40 0 0; head 40 0 0; uarmr 50 0 10; farmr 110 0 -30; uarml 50 0 -10; farml 110 0 30"); p("vo.taunt", "head 4 0 18; chest 0 10 0; warmr 60 0 0; warmfr 80 0 -40; uarmr 6 0 26; uarml 6 0 -26"); p("vo.grab", "chest -8 0 0; uarmr 100 0 20; farmr 30 0 -20; uarml 100 0 -20; farml 30 0 20; head -8 0 0"); p("vo.limp", "chest -30 0 14; head 50 0 14; uarmr 30 0 4; farmr 6 0 0; uarml 30 0 -4; farml 6 0 0");
		p("sp.wind1", "hip -6 30 0; chest -8 34 0; uarmr -40 0 50; farmr 70 0 0; uarml 60 0 -20; thighr -10 0 8; thighl 30 0 -8; shinl -30 0 0"); p("sp.hit1", "hip -12 -30 0; chest -24 -40 0; uarmr 86 0 -26; farmr 6 0 0; uarml -10 0 -30; thighr 34 0 8; shinr -30 0 0; thighl -14 0 -8"); p("sp.wind2", "hip -6 -30 0; chest -8 -34 0; uarml -30 0 -70; farml 50 0 0; uarmr 50 0 20"); p("sp.hit2", "hip -12 30 0; chest -24 40 0; uarml 86 0 30; farml 10 0 0; uarmr -10 0 30"); p("sp.wind3", "hip 6 0 0; chest 14 0 0; head -14 0 0; uarmr 160 0 14; farmr 20 0 0; uarml 160 0 -14; farml 20 0 0"); p("sp.hit3", "hip -20 0 0; chest -46 0 0; head 34 0 0; uarmr 64 0 -6; farmr 4 0 0; uarml 64 0 6; farml 4 0 0; thighr 50 0 10; shinr -50 0 0; thighl 40 0 -10; shinl -46 0 0");
		p("sp.throw", "chest 14 0 0; uarml 130 0 -20; farml 30 0 0"); p("sp.point", "chest -14 -10 0; uarmr 88 0 4; farmr 2 0 0"); p("sp.crouch", "hip -10 0 0; chest -36 0 0; head 34 0 0; uarmr 40 0 20; farmr 60 0 0; uarml 70 0 6; farml 60 0 30; thighr 50 0 12; shinr -70 0 0; thighl 46 0 -12; shinl -66 0 0"); p("sp.roar", "chest 18 0 0; head -20 0 0; uarmr 20 0 80; farmr 60 0 0; uarml 20 0 -80; farml 60 0 0"); p("sp.kneel", "hip -16 0 0; chest -40 0 0; head 40 0 0; uarmr 50 0 6; farmr 10 0 0; uarml 60 0 -4; farml 30 0 0; thighr 76 0 10; shinr -80 0 0; thighl 0 0 -8; shinl -80 0 0"); p("sp.taunt", "head 6 0 -14; chest -2 10 0; uarmr 50 0 4; farmr 80 0 0; uarml 10 0 -30"); p("sp.grab", "chest -18 30 0; uarml 94 0 12; farml 10 0 0; uarmr -10 0 30"); p("sp.limp", "hip -10 0 -8; chest -40 0 -8; head 50 0 -10; uarmr 40 0 6; farmr 6 0 0; uarml 40 0 -6; farml 6 0 0");
	}
	static final class Rig {
		final String k; final float big; final List<Bone> b = new ArrayList<>(); final Map<String, Bone> by = new HashMap<>(); float phase, amp, spin, look, high; Vec3 was; boolean float_; int hurt; double sag;
		Rig(ServerLevel lv, String k, Vec3 at) {
			this.k = k; if (shapes == null) try (var in = Elites.class.getResourceAsStream("/data/bmcompanion/elites.json")) { shapes = new Gson().fromJson(new InputStreamReader(in), JsonObject.class); } catch (Exception e) { throw new IllegalStateException("elites.json", e); }
			JsonObject o = shapes.getAsJsonObject(k); big = o.get("scale").getAsFloat(); was = at; float_ = k.equals("vo");
			for (JsonElement e : o.getAsJsonArray("bones")) { JsonArray a = e.getAsJsonArray(); Bone x = new Bone(); x.n = a.get(0).getAsString(); for (int i = 0; i < b.size(); i++) if (b.get(i).n.equals(a.get(1).getAsString())) x.up = i; JsonArray f = a.get(2).getAsJsonArray(); x.off = new Vector3f(f.get(0).getAsFloat(), f.get(1).getAsFloat(), f.get(2).getAsFloat()); x.model = a.get(3).getAsString(); x.d = Shadows.show(lv, at, x.model, .01f, 0); ((DisplayAccess) x.d).bm$setBrightness(new net.minecraft.util.Brightness(9, 9)); b.add(x); by.put(x.n, x); }
			set("", 1); for (Bone x : b) x.now.set(x.to);
		}
		/** the pose by that name (this one's own), over how it stands when it's doing nothing; how quick: a share of what's left, each tick */
		void set(String pose, float rate) { for (Bone x : b) { x.to.identity(); x.rate = rate; } read(IDLE.get(k)); if (!pose.isEmpty()) read(POSE.getOrDefault(k + "." + pose, "")); }
		private void read(String s) { for (String q : s.split(";")) { String[] w = q.trim().split(" +"); Bone x = w.length < 4 ? null : by.get(w[0]); if (x != null) x.to.identity().rotateZ(Float.parseFloat(w[3]) * RAD).rotateY(Float.parseFloat(w[2]) * RAD).rotateX(Float.parseFloat(w[1]) * RAD); } }
		void gone() { for (Bone x : b) x.d.discard(); }
		/** how bright it is, all of it; or up to there (0 at its feet, 1 at the top) */
		void light(int n) { for (Bone x : b) ((DisplayAccess) x.d).bm$setBrightness(new net.minecraft.util.Brightness(n, n)); }
		void lit(double u, double tall) { for (Bone x : b) if (at(x.n).y - x.d.getY() <= u * tall + .1) ((DisplayAccess) x.d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); }
		double tall() { return (k.equals("sp") ? 3.5 : k.equals("vo") ? 3.9 : 3.6) * big; }
		void hide(String bone, boolean off) { Bone x = by.get(bone); if (x != null) x.off.y = off ? Math.abs(x.off.y) < 500 ? x.off.y - 1000 : x.off.y : x.off.y < -500 ? x.off.y + 1000 : x.off.y; }
		void each(Vec3 at, float yaw, float headYaw) {
			double v = at.subtract(was).multiply(1, 0, 1).length(); was = at; amp += ((float) Math.min(1, v / .16) - amp) * .3f; phase += (float) Math.min(.8, v * 2.1); look += (Math.clamp(headYaw, -70, 70) - look) * .3f; spin += .05f + amp * .05f; int n = Life.now;
			Quaternionf turn = new Quaternionf().rotationY(-yaw * RAD); Vector3f[] pos = new Vector3f[b.size()]; Quaternionf[] rot = new Quaternionf[b.size()]; float s = (float) Math.sin(phase * 1.6) * amp, br = (float) Math.sin(n * .075);
			for (int i = 0; i < b.size(); i++) {
				Bone x = b.get(i); x.now.slerp(x.to, x.rate); Quaternionf r = new Quaternionf(x.now); Vector3f off = new Vector3f(x.off); char side = x.n.charAt(x.n.length() - 1); float w = side == 'r' ? s : -s;
				if (x.n.startsWith("thigh")) r.rotateX(w * .55f); else if (x.n.startsWith("shin")) r.rotateX(-Math.max(0, -w) * .7f - amp * .1f); else if (x.n.startsWith("uarm")) r.rotateX(-w * .22f + br * .03f); else if (x.n.equals("chest")) r.rotateX(br * .035f).rotateZ(s * .04f); else if (x.n.equals("head")) r.rotateY(-look * RAD).rotateX(br * -.03f); else if (x.n.equals("halo")) r.rotateZ(spin); else if (x.n.startsWith("cape")) r.rotateX(-amp * .7f - .07f * (float) Math.sin(n * .11 + x.off.x)); else if (x.n.startsWith("feel")) r.rotateX(.16f * (float) Math.sin(n * .09 + x.off.x) - amp * .5f).rotateZ(.12f * (float) Math.sin(n * .07 + x.off.z)); else if (x.n.startsWith("warm")) r.rotateX(.05f * (float) Math.sin(n * .06 + (side == 'r' ? 0 : 2)));
				if (x.up < 0) { off.y += (float) (-sag * 16 / big) + (float_ ? 2.2f * (float) Math.sin(n * .06) + 3 : -Math.abs(s) * 1.1f); pos[i] = off; rot[i] = r; } else { pos[i] = rot[x.up].transform(off).add(pos[x.up]); rot[i] = new Quaternionf(rot[x.up]).mul(r); }
				Quaternionf q = rot[i]; Vector3f t = new Vector3f(-pos[i].x, pos[i].y, -pos[i].z).mul(big / 16); turn.transform(t); Quaternionf l = new Quaternionf(turn).mul(new Quaternionf(-q.x, q.y, -q.z, q.w)); float g = pos[i].y < -300 ? .001f : big * high;
				x.d.setPos(at.x, at.y, at.z); DisplayAccess a = (DisplayAccess) x.d; a.bm$setTransformation(new Transformation(t, l, new Vector3f(g), new Quaternionf())); a.bm$setInterpolation(2); a.bm$setInterpolationDelay(0);
			}
			if (high < 1) high = Math.min(1, high + .1f);
		}
		/** where that joint is, in the world */
		Vec3 at(String bone) { Bone x = by.get(bone); if (x == null) return was; Vector3f t = DisplayAccess.bm$transformation(x.d.getEntityData()).translation() instanceof org.joml.Vector3fc c ? new Vector3f(c) : new Vector3f(); return new Vec3(x.d.getX() + t.x, x.d.getY() + t.y, x.d.getZ() + t.z); }
	}

	// ================================================================ one of them
	private static final class El {
		boolean wait, poked, idled; int stir; long clock; Display.ItemDisplay sign;
		int pitTicks, pitCd, holyWrath, holyWarn;
		int scaledPlayers = 1, multiCd, titanCd;
		double baseMaxHp;
		final Duel.Hide hide = new Duel.Hide(); String k; int col; Mob host; ServerPlayer p; Rig rig; ServerBossEvent bar; int born = Life.now, busy, rest, lunge, seq, rageAt, dying, last = -1, way = 1, orbit, second, toy = Life.now + 300, lost, jam = Life.now + 260; boolean raging, seen, eager, dark; float sky; double lift; final Deque<Integer> verse = new ArrayDeque<>(); final List<Display> held = new ArrayList<>(); final List<Mob> crew = new ArrayList<>(); Limbs limbs; Duel.Volley ball; Snare snare; Display.ItemDisplay beam, pilot; Vec3 out, land; LivingEntity prey; String m(String s) { return "vel_" + k + "_" + s; }
	}
	private static final List<El> ALL = new ArrayList<>();
	static void stopping() { for (El x : List.copyOf(ALL)) end(x, false); ALL.clear(); }
	static boolean at(ServerLevel lv, BlockPos b, double r) { for (El x : ALL) if (x.host.level() == lv && x.host.distanceToSqr(b.getX(), b.getY(), b.getZ()) < r * r) return true; return false; }
	/** (Duel) somebody's shot at it, where it knelt */
	static void poke(LivingEntity e) { for (El x : ALL) if (x.host == e && x.wait) x.poked = true; }
	static boolean on(ServerPlayer p) { for (El x : ALL) if (x.p == p) return true; return false; }
	/** 8.2s: True once the Elite Vorn battle has actively begun (not waiting/countdown, not dying) and player hasn't died/fled. */
	static boolean fighting(ServerPlayer p) {
		for (El x : ALL) {
			if (x.wait || x.dying > 0 || x.host.isRemoved() || !x.host.isAlive() || x.host.level() != p.level()) continue;
			if (Duel.diedIn(p, x.host.getUUID())) continue;
			if (x.p == p && x.host.distanceTo(p) <= 64) return true;
			if (x.host.distanceTo(p) <= Duel.RING) return true;
		}
		return false;
	}
	static void collectActive(ServerPlayer p, java.util.Set<UUID> out) {
		for (El x : ALL) {
			if (x.wait || x.dying > 0 || x.host.isRemoved() || !x.host.isAlive() || x.host.level() != p.level()) continue;
			if (x.p == p || x.host.distanceTo(p) <= Duel.RING) out.add(x.host.getUUID());
		}
	}
	static void init() {
		Present.watch("bm.crash_seed", "bm.dread_core", "bm.bmire", "bm.mire"); Snare.init(); Thrones.init(); AxiomPlus.init(); CakeWear.init(); Riders.init();
		net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.ALLOW_DEATH.register((e, src, n) -> { if (!e.entityTags().contains(HOST)) return true; if (src.is(net.minecraft.world.damagesource.DamageTypes.GENERIC_KILL)) { e.addTag("bm.zqkill"); return true; } for (El x : ALL) if (x.host == e) { spared(x); return false; } return true; });
	}
	/** it's not its time: it's half way, or it's the end, and both of those take a while */
	private static void spared(El x) { Mob h = x.host; h.deathTime = 0; if (x.dying > 0) h.setHealth(1); else if (!x.raging) { h.setHealth(h.getMaxHealth() * .5f); if (x.rageAt == 0) worse(x); } else { h.setHealth(1); x.dying = Life.now; h.setPermanentlyInvulnerable(true); } }

	/** what they can't leave alone: a boss's own things, and holy ones */
	private static boolean bait(ServerPlayer p) { if (Shadows.bait(p)) return true; for (EquipmentSlot e : EquipmentSlot.values()) { var cd = p.getItemBySlot(e).get(net.minecraft.core.component.DataComponents.CUSTOM_DATA); if (cd != null && cd.copyTag().contains("bm_angel")) return true; } return false; }
	/** the owner: "Dread shadows can spawn in the nether, too. And Elite Vorn in the end. Only in hard mode and at the same rare rate": the End's their own sort of dark. Shadows' own clock, on hard mode, whether you've met the Vorn yet or not */
	private static final Map<UUID, Integer> END = new HashMap<>();
	private static void end(MinecraftServer s, ServerPlayer p, ServerLevel lv) {
		if (!Shadows.hard(s)) return; int at = END.computeIfAbsent(p.getUUID(), k -> Life.now + 5000 + Rooms.rnd(7000)); if (Life.now < at) return;
		if (!Duel.may(p, "vorn") || p.isPassenger() || Wards.vornSafe(p) || Wards.holdsJammer(p)) { END.put(p.getUUID(), Life.now + 200); return; } boolean up = rise(p, any(), true); if (up) Duel.came(p, "vorn"); END.put(p.getUUID(), Life.now + (up ? bait(p) ? 9000 + Rooms.rnd(9000) : 17000 + Rooms.rnd(15000) : 400));
	}
	/** (Life, each second, for each of you) */
	static void look(MinecraftServer s, ServerPlayer p) {
		if (p.isSpectator() || p.isCreative() || Shadows.score(s, "#sw_evorn", "bm.cfg") == 1 || !(p.level() instanceof ServerLevel lv) || lv.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL || on(p) || Chatter.hushed(p) || Shadows.at(lv, p.blockPosition(), 64) || Wards.vornSafe(p) || Wards.holdsJammer(p)) return;
		if (lv.dimension() == Level.END) { end(s, p, lv); return; } if (Shadows.score(s, "#vornmet", "bm.bm") < 1 || lv.dimension() != Level.OVERWORLD || Rooms.dread(s, lv)) return;
		long t = s.overworld().getDefaultClockTime() % 24000L; boolean night = t > 13000 && t < 23000, sky = lv.canSeeSky(p.blockPosition().above()); double odds = 0;
		if (Nightfall.which(s).equals("invasion") && sky) odds = .0045;
		for (Entity e : Present.watched("bm.crash_seed")) if (e.level() == lv && e.entityTags().contains("bm.built") && e.distanceTo(p) < 40) odds = Math.max(odds, night ? .012 : t < 6000 ? .0012 : .0022);
		for (Entity e : Present.watched("bm.dread_core")) if (e.level() == lv && e.distanceTo(p) < 70 && Math.abs(e.getY() - p.getY()) > 12) odds = Math.max(odds, .008);                                                // (under one of their Dreadnoughts: not in it, there's no room)
		if (odds <= 0 || !Life.chance(odds) || !Duel.may(p, "vorn")) return; if (rise(p, any(), true)) Duel.came(p, "vorn");
	}
	private static String any() { return new String[] { "fl", "vo", "sp" }[Rooms.rnd(3)]; }

	/** far: it's marked where it's coming down, a good way off, and it doesn't till somebody goes there */
	static boolean rise(ServerPlayer p, String k, boolean far) { return rise(p, k, far, false); }
	static boolean rise(ServerPlayer p, String k, boolean far, boolean cmdIdle) {
		if (!(p.level() instanceof ServerLevel lv)) return false;
		Vec3 at;
		if (cmdIdle) {
			at = Shadows.commandSpot(lv, p);
		} else {
			at = far ? Shadows.spot(lv, p, 28, 42, false) : Shadows.spot(lv, p, 10, 16, false);
			if (at == null || at.distanceTo(p.position()) < (far ? 24 : 8) || (far && Wards.nearPlacedJammer(lv, at, Wards.SAFE_RADIUS))) return false;
		}
		if (at == null) return false;
		Mob h = EntityTypes.HUSK.create(lv, EntitySpawnReason.EVENT); if (h == null) return false; El x = new El(); x.k = k; x.col = COL.get(k); x.host = h; x.p = p; x.eager = bait(p);
		int tier = 0; for (Life.S st : Life.crew(p)) tier = Math.max(tier, Shadows.tier(p, st.r.key)); h.setPos(at.x, at.y, at.z); face(h, p.position()); Shadows.made(h); for (String t : new String[] { HOST, "bm.seen", "bm.elite", "bm.vorn", "bm.avorn" }) h.addTag(t); h.setPersistenceRequired(); h.setSilent(true); h.setCanPickUpLoot(false); h.setPermanentlyInvulnerable(true);
		h.setCustomName(Component.literal(NAME.get(k) + ", Elite of the Vorn").withColor(x.col)); h.setCustomNameVisible(false); double hp = Duel.health(p, 1000, 260) * (k.equals("sp") ? 1.15 : k.equals("vo") ? .92 : 1); Shadows.set(h, Attributes.MAX_HEALTH, hp); h.setHealth((float) hp); Shadows.set(h, Attributes.ATTACK_DAMAGE, 10 + 3 * tier); Shadows.set(h, Attributes.MOVEMENT_SPEED, k.equals("sp") ? .21 : .24); Shadows.set(h, Attributes.FOLLOW_RANGE, 56); Shadows.set(h, Attributes.KNOCKBACK_RESISTANCE, 1); Shadows.set(h, Attributes.ARMOR, k.equals("sp") ? 18 : 12); Shadows.set(h, Attributes.STEP_HEIGHT, 1.3); Shadows.set(h, Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0);
		var sc = h.getAttribute(Attributes.SCALE); if (sc != null) sc.setBaseValue(1.72); h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); h.setInvisible(true); lv.addFreshEntity(h); x.busy = Life.now + COMES; x.sky = 26;
		x.bar = new ServerBossEvent(UUID.randomUUID(), h.getCustomName(), k.equals("fl") ? BossEvent.BossBarColor.GREEN : k.equals("vo") ? BossEvent.BossBarColor.PURPLE : BossEvent.BossBarColor.YELLOW, BossEvent.BossBarOverlay.NOTCHED_10); ALL.add(x); if (DEBUG) BMCompanion.LOG.info("ELITE {} at {}", k, at);
		if (!far && !cmdIdle) { p.sendSystemMessage(Component.literal("The sky hums. Something up there has picked you out.").withColor(x.col).withStyle(z -> z.withItalic(true))); begin(lv, x); return true; }
		x.wait = x.idled = true; h.setPermanentlyInvulnerable(false); h.addTag(Duel.IDLE); h.addTag("bm.named"); x.sky = 0; x.rig = new Rig(lv, k, at); x.rig.set("kneel", 1); x.rig.light(3); x.sign = put(lv, x, at, "beam", .01f, 0); x.held.remove(x.sign); column(x.sign, .5f, 3.4f, 20); snd(lv, p.position(), "drop", 1.4, .8); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket(10, 70, 20)); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket(Component.literal("Approach to fight, or walk away").withColor(0xB8C8C0))); p.connection.send(new net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket(Component.literal(NAME.get(k)).withColor(x.col)));
		p.sendSystemMessage(Component.literal("The sky hums. An Elite of the Vorn is down, and its lights are off, " + (int) at.distanceTo(p.position()) + " blocks to the " + Shadows.wind(p, at) + ". ").withColor(x.col).append(Component.literal("It won't move till you do. Come close and you've ten seconds to back away; shoot it, and you've none. Keep away, and in a minute it'll be gone.").withColor(0xC8C8C8))); return true;
	}
	private static void begin(ServerLevel lv, El x) { Duel.with(x.p); x.wait = false; x.born = Life.now; x.busy = Life.now + COMES; x.toy = Life.now + 300; x.jam = Life.now + 260; x.baseMaxHp = x.host.getMaxHealth(); x.scaledPlayers = 1; x.multiCd = Life.now + 180; x.titanCd = Life.now + 220; syncGroupScale(lv, x); if (x.sign != null) { x.sign.discard(); x.sign = null; } x.host.removeTag(Duel.IDLE); x.host.removeTag("bm.named"); x.host.setPermanentlyInvulnerable(true); if (!x.idled) { x.rig = new Rig(lv, x.k, x.host.position().add(0, x.sky, 0)); x.rig.set("crouch", 1); } snd(lv, x.host.position(), "drop", 3, 1); }
	private static void lurk(ServerLevel lv, El x) {
		Mob h = x.host; Vec3 c = h.position(); h.getNavigation().stop(); h.setTarget(null); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0); int k = Life.now - x.born;
		// 8.0j: If a Vorn Signal Jammer is attached to the Rat Pack or held in hand while the Elite Vorn is still idle, it glitches and retreats (never affects an active battle)
		ServerPlayer jammer = null;
		if (!x.p.isRemoved() && x.p.level() == lv && x.p.distanceTo(h) <= 64 && (Wards.hasPackedJammer(x.p) || Wards.holdsJammer(x.p))) jammer = x.p;
		else for (ServerPlayer q : lv.players()) if (q.isAlive() && !q.isSpectator() && q.distanceTo(h) <= 48 && (Wards.hasPackedJammer(q) || Wards.holdsJammer(q))) { jammer = q; break; }
		if (jammer != null) {
			snd(lv, c, "fall", 1.4, 1.4);
			lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 1.5, c.z, 26, 0.6, 0.8, 0.6, 0.12);
			lv.sendParticles(new DustParticleOptions(0x42F7C6, 1.6f), c.x, c.y + 1.2, c.z, 20, 0.6, 0.6, 0.6, 0);
			jammer.sendOverlayMessage(Component.literal("The Elite Vorn's suit glitches from your Vorn Signal Jammer and retreats!").withColor(0x6AFFC8));
			if (jammer != x.p && !x.p.isRemoved()) x.p.sendOverlayMessage(Component.literal("The Elite Vorn retreats from the Vorn Signal Jammer.").withColor(0x6AFFC8));
			end(x, false);
			return;
		}
		if (k % 40 == 0) { snd(lv, c, "hum", 2, 1.1); mark(lv, x, c, 4.2, 34); } if (k % 4 == 0) dust(lv, x.col, 1.8f, c.add(0, .4, 0), 5, 1.2); x.rig.sag = x.k.equals("vo") ? .9 : .55; if (k % 60 == 30) { x.rig.light(5); Duo.later(3, () -> { if (x.wait) x.rig.light(3); }); }
		int go = Duel.stir(lv, h, x.poked, x.stir, k, "The suit is powering up...", x.col); x.stir = Math.max(0, go); if (go > 0) Duel.cow(x.p, h, null, "fl.vorn"); if (go > 0 && go % 20 == 1) { snd(lv, c, "charge", .8, .6 + go * .004); x.rig.light(3 + go / 40); } if (go == 0 && k % 20 == 0) x.rig.light(3);
		if (go < 0) { ServerPlayer near = Duel.nearest(lv, h, 200); if (near != null && near != x.p && !on(near)) x.p = near; begin(lv, x); return; }
		if (k > 1200 && go == 0 || x.p.isRemoved() || x.p.level() != lv || x.p.distanceTo(h) > 84) { if (!x.p.isRemoved()) { if (k > 1200 && go == 0) Duel.ignored(x.p, "vorn"); x.p.sendOverlayMessage(Component.literal("The light goes out. The Vorn have lost interest.").withColor(x.col)); } end(x, false); }
	}
	static void snd(ServerLevel lv, Vec3 at, String s, double v, double pi) { Shadows.run(lv, at, String.format(java.util.Locale.ROOT, "playsound bmcompanion:vorn.%s hostile @a[distance=..56] ~ ~ ~ %.2f %.2f", s, v, pi)); }
	private static void face(Mob h, Vec3 to) { float y = (float) Math.toDegrees(Math.atan2(-(to.x - h.getX()), to.z - h.getZ())); h.setYRot(y); h.yBodyRot = y; h.setYHeadRot(y); }
	private static void dust(ServerLevel lv, int c, float s, Vec3 at, int n, double w) { lv.sendParticles(new DustParticleOptions(c, s), at.x, at.y, at.z, n, w, w, w, 0); }

	/** (body/Glue.beforeSend) */
	public static void each(ServerLevel lv) {
		for (El x : ALL) if (x.rig != null && x.host.level() == lv && x.host.isAlive()) { Vec3 at = x.host.position().add(0, x.sky + x.lift, 0); float look = 0; if (x.prey != null) { Vec3 v = x.prey.position().subtract(at); look = net.minecraft.util.Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-v.x, v.z)) - x.host.yBodyRot); } x.rig.each(at, x.host.yBodyRot, look); if (x.limbs != null) x.limbs.each(lv, at, x.host.yBodyRot, x.rig.tall() * .92); }
		Snare.each(lv);
	}

	// ================================================================ each tick
	static void tick(MinecraftServer s) { Snare.tick(); try { Thrones.tick(s); } catch (Exception e) { BMCompanion.LOG.warn("Black Market: the great ones, and followers", e); } for (El x : List.copyOf(ALL)) try { one(x); } catch (Exception e) { BMCompanion.LOG.warn("Black Market: an Elite", e); end(x, false); } }
	private static final int COMES = 104;
	private static void one(El x) {
		Mob h = x.host; if (!(h.level() instanceof ServerLevel lv)) { end(x, false); return; } if (x.p.isRemoved()) { ServerPlayer q = Life.server.getPlayerList().getPlayer(x.p.getUUID()); if (q != null) x.p = q; } if (!h.isRemoved() && !h.isAlive() && !h.entityTags().contains("bm.zqkill")) spared(x); if (h.isRemoved() && h.getRemovalReason() != net.minecraft.world.entity.Entity.RemovalReason.KILLED && x.dying == 0) { if (Duel.diedIn(x.p, h.getUUID())) Duel.clearOnLoss(x.p, "vorn"); end(x, false); return; } if (h.isRemoved() || !h.isAlive()) { if (x.rig == null || Duel.diedIn(x.p, h.getUUID())) { if (Duel.diedIn(x.p, h.getUUID())) Duel.clearOnLoss(x.p, "vorn"); end(x, false); } else spoils(lv, x); return; }
		if (Duel.rushed(lv, x.clock)) { x.born++; x.busy++; x.rest++; x.lunge++; x.orbit++; x.toy++; x.jam++; if (x.holyWrath > Life.now) x.holyWrath++; if (x.rageAt > 0) x.rageAt++; if (x.dying > 0) x.dying++; h.getNavigation().stop(); h.setDeltaMovement(0, h.getDeltaMovement().y, 0); return; } x.clock = System.nanoTime();
		if (x.wait) { if (Life.now % 20 == 0) h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); lurk(lv, x); return; }
		if (x.p.isRemoved()) { ServerPlayer q = Life.server.getPlayerList().getPlayer(x.p.getUUID()); if (q != null) x.p = q; } boolean me = !x.p.isRemoved() && x.p.level() == lv && x.p.distanceTo(h) < 64; x.lost = me ? 0 : x.lost + 1; if (x.lost > 160 || Life.now - x.born > 9600) { if (x.lost > 160 && x.dying == 0 && !x.p.isCreative()) { Duel.fled(x.p, "vorn"); Duel.jingle(x.p, "vorn.fled"); } leaves(lv, x); return; }
		if (Life.now % 20 == 0) { h.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false)); h.setRemainingFireTicks(0); x.eager = bait(x.p); for (Mob m : x.crew) { m.setNoActionTime(0); if (kin(m.getTarget())) m.setTarget(x.p); } if (Life.now - x.born > COMES && x.dying == 0) syncGroupScale(lv, x); }
		int age = Life.now - x.born; if (age > COMES && x.dying == 0 && (x.rageAt == 0 || x.raging)) x.hide.each(h, Life.now < x.rest && x.verse.isEmpty() || x.snare != null && x.snare.busy()); x.bar.setProgress(age < COMES ? Math.clamp((age - 46) / 50f, 0, 1) : Math.clamp(h.getHealth() / h.getMaxHealth(), 0, 1)); if (Life.now % 10 == 0) for (ServerPlayer q : lv.players()) if (x.seen && q.distanceTo(h) < 56) x.bar.addPlayer(q); else x.bar.removePlayer(q);
		if (x.dying > 0) { goes(lv, x, Life.now - x.dying); return; } if (age <= COMES) { comes(lv, x, age); return; }
		if (x.seen && Life.now % 20 == 0) music(lv, x); if (x.seen) DuelAmbience.tickVorn(lv, h, x.p, x.col, x.raging, x.rig != null ? x.rig.tall() : 3.2); if (!x.raging && x.rageAt == 0 && h.getHealth() <= h.getMaxHealth() * .5f) worse(x); if (x.rageAt > 0 && !x.raging) { worsens(lv, x, Life.now - x.rageAt); return; }
		Duel.cow(x.p, h, null, "fl.vorn");
		if (x.raging) { for (ServerPlayer q : lv.players()) if (q.distanceTo(h) < Duel.RING) Duel.nullify(q, NAME.get(x.k), x.col); if (Life.now >= x.orbit) { x.orbit = Life.now + 220 + Rooms.rnd(120); guns(lv, x); } }
		if (Life.now % 150 == 0) snd(lv, h.position(), "hum", 1.2, x.raging ? 1.15 : 1); if (Life.now % 110 == 40) snd(lv, h.position(), "chitter", 1, .8 + Rooms.rnd(40) / 100.0); if (Life.now % 3 == 0) { Vec3 b = x.rig.at("chest"); dust(lv, x.col, .9f, b, 2, .35); if (Life.now < x.holyWrath) { dust(lv, 0xFFE070, 1.5f, b, 3, .5); lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, 4, .45, .5, .45, .18); } }
		if (x.ball != null) { x.busy = Math.max(x.busy, Life.now + 6); if (!x.ball.step()) x.ball = null; }
		LivingEntity prey = prey(lv, x); x.prey = prey; if (prey == null) { h.getNavigation().stop(); return; } if (h.getTarget() != prey) h.setTarget(prey); double d = h.distanceTo(prey), hp = h.getHealth() / h.getMaxHealth();
		if (x.snare == null && Life.now > x.toy) x.snare = Snare.start(lv, h, "bm.bmire", x.m("limb"), x.m("limbtip"), x.col, x.p, () -> x.host.isAlive() && x.dying == 0); if (x.snare == null && x.raging && Life.now > x.toy) x.snare = Snare.self(lv, h, x.m("hex"), x.col, x.p, () -> x.host.isAlive() && x.dying == 0);
		if (x.snare != null && x.snare.busy()) { x.verse.clear(); x.busy = Math.max(x.busy, Life.now + 8); face(h, x.snare.who().position()); if (Life.now % 40 == 0) x.rig.set("grab", .4f); }
		if (x.snare != null && x.snare.over()) { x.toy = Life.now + x.snare.cool(); x.snare = null; }
		if (Life.now < x.busy) { h.getNavigation().stop(); return; }
		if (escapeHole(lv, x)) return;
		if (x.snare != null && x.snare.ripe()) { LivingEntity t = x.snare.who(); x.snare.mine = true; x.seq++; x.verse.clear(); execute(lv, x, t); return; }              // (somebody's being held still for it)
		if (!x.verse.isEmpty()) { int k = x.verse.poll(); x.last = k; x.seq++; h.getNavigation().stop(); face(h, prey.position()); play(lv, x, prey, k); x.busy += x.raging ? 8 : 13; if (x.verse.isEmpty()) { boolean wrath = Life.now < x.holyWrath; double cadence = (1.0 - 0.12 * Math.max(0, x.scaledPlayers - 1)) * (wrath ? .72 : 1.0); x.rest = x.busy + Math.max(14, (int) (((x.raging ? 36 : 50) - (x.eager ? 8 : 0)) * cadence)); x.lunge = x.rest + Math.max(12, (int) ((x.raging || x.eager ? 24 + Rooms.rnd(20) : 44 + Rooms.rnd(36)) * cadence)); int s = x.seq; Duo.later(x.busy - Life.now + 2, () -> { if (x.seq == s && ALL.contains(x) && x.dying == 0) x.rig.set("", .14f); }); } return; }
		if (Life.now < x.rest) { h.getNavigation().stop(); if (Life.now % 6 == 0) lv.sendParticles(ParticleTypes.CLOUD, h.getX(), h.getY() + x.rig.tall() * .8, h.getZ(), 2, .2, .1, .2, .01); return; }
		// 8.3i: Multi-player / multi-follower orbital lock-on barrage when 2+ players or 4+ followers engage!
		var party = Duel.partyScale(lv, h.position());
		if ((party.players() >= 2 || party.followers() >= 4) && Life.now >= x.multiCd && x.dying == 0) {
			x.multiCd = Life.now + Math.max(95, (x.raging ? 130 : 175) - (party.players() - 1) * 18);
			multiAssault(lv, x, party);
			return;
		}
		// 8.3i: Fair telegraphed Gravity Clamp counter against Apophiss!
		if (Life.now >= x.titanCd && x.dying == 0) {
			TamableAnimal apo = findApo(lv, h);
			if (apo != null) {
				x.titanCd = Life.now + (x.raging ? 240 : 320);
				apophissCounter(lv, x, apo);
				return;
			}
		}
		if (Life.now >= x.lunge && Life.now >= x.jam && axiom(x) != null) {
			TamableAnimal ax = axiom(x);
			boolean boostedAx = ax != null && (Grip.mega(ax) || Grip.fire(ax));
			x.jam = Life.now + (boostedAx ? 420 : 620) + Rooms.rnd(220);
			x.verse.add(LIMPET); x.verse.add(x.k.equals("vo") ? BOLTS : DASH); return;
		}
		if (Life.now >= x.lunge && d < 26) {
			boolean far = d > 8; int[][] can = x.raging ? RAGE.get(x.k) : far ? FAR.get(x.k) : NEAR.get(x.k); int[] v = can[Rooms.rnd(can.length)]; if (v[0] == x.last) v = can[Rooms.rnd(can.length)]; if (x.second == 0 && (hp < .8 || x.raging)) { x.second = 1; v = new int[] { ORB }; } else if (x.raging && x.second == 1) { x.second = 2; v = new int[] { SWARM, COMBO }; } else if (!x.raging && Life.chance(x.eager ? .3 : .16)) v = new int[] { Life.chance(.5) ? TOY : LAUGH, COMBO }; for (int k : v) x.verse.add(k); return;
		}
		if (d < 11) {                                                                                                     // (it takes its time about it, all the way round you)
			if (Rooms.rnd(100) == 0) x.way = -x.way; h.getNavigation().stop(); Vec3 v = prey.position().subtract(h.position()).multiply(1, 0, 1); double n = Math.max(.1, v.length()), want = x.k.equals("vo") ? 7.5 : 5.4; v = v.scale(1 / n); double go = x.raging ? .14 : x.k.equals("sp") ? .08 : .10; h.move(MoverType.SELF, new Vec3(-v.z * x.way * go + v.x * (n - want) * .06, -.08, v.x * x.way * go + v.z * (n - want) * .06)); if (h.horizontalCollision) x.way = -x.way; h.needsSync = true; face(h, prey.position());
		}
	}
	/** you, if you've anything on that it wants, or it's angry; rotates across all nearby players in multiplayer! */
	private static LivingEntity prey(ServerLevel lv, El x) {
		var cp = Duel.partyScale(lv, x.host.position());
		ServerPlayer targetP = x.p;
		if (cp.combatants().size() > 1) targetP = cp.combatants().get(Math.floorMod((Life.now - x.born) / 100, cp.combatants().size()));
		boolean you = targetP.isAlive() && !targetP.isCreative() && !targetP.isSpectator() && targetP.level() == lv && targetP.distanceTo(x.host) < 48; if (you && (x.eager || (Life.now / 180) % 3 != 2)) return targetP; LivingEntity b = null; double bd = 34 * 34; for (LivingEntity e : near(lv, x.host.position(), 34, 16)) { double q = e.distanceToSqr(x.host); if (q < bd) { bd = q; b = e; } } return b != null ? b : you ? targetP : null;
	}
	/** 8.3i: Dynamic 1-4 player & multi-follower HP/damage scaling for Elite Vorn. */
	private static void syncGroupScale(ServerLevel lv, El x) {
		var cp = Duel.partyScale(lv, x.host.position());
		int effP = cp.players();
		int extraF = Math.max(0, cp.followers() - 3);
		double targetHp = x.baseMaxHp * (1.0 + 0.40 * (effP - 1) + 0.05 * Math.min(9, extraF));
		double curMax = x.host.getMaxHealth();
		if (targetHp > curMax + 10.0) {
			double delta = targetHp - curMax;
			Shadows.set(x.host, Attributes.MAX_HEALTH, targetHp);
			x.host.setHealth((float) Math.min(targetHp, x.host.getHealth() + delta));
		}
		if (effP > x.scaledPlayers) {
			int addP = effP - x.scaledPlayers;
			x.scaledPlayers = effP;
			Shadows.set(x.host, Attributes.ATTACK_DAMAGE, x.host.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + 1.5 * addP);
			for (ServerPlayer q : cp.combatants()) {
				q.sendOverlayMessage(Component.literal(NAME.get(x.k) + "'s reactor overclocks for " + effP + " challengers!").withColor(x.col));
			}
		}
	}
	/** 8.3i: Multi-target orbital lock-on + radial plasma barrage when 2+ players or 4+ followers fight an Elite Vorn. */
	private static void multiAssault(ServerLevel lv, El x, Duel.CombatParty party) {
		List<LivingEntity> targets = new ArrayList<>();
		for (ServerPlayer q : party.combatants()) if (q.isAlive() && q.distanceTo(x.host) < 42) targets.add(q);
		for (LivingEntity e : near(lv, x.host.position(), 28)) {
			if (targets.size() >= 6) break;
			if (!targets.contains(e)) targets.add(e);
		}
		if (targets.isEmpty()) return;
		x.busy = Life.now + 34;
		x.rig.set("roar", .3f);
		snd(lv, x.host.position(), "charge", 1.8, 1.35);
		shock(lv, x, x.host.position(), 5);
		for (int i = 0; i < Math.min(5, targets.size()); i++) {
			LivingEntity tgt = targets.get(i);
			Vec3 g = floor(lv, tgt.position());
			int delay = i * 4;
			Duo.later(delay, () -> { if (ALL.contains(x) && x.dying == 0) mark(lv, x, g, 2.0, 20); });
			Duo.later(delay + 20, () -> {
				if (!ALL.contains(x) || x.dying > 0) return;
				Display.ItemDisplay d = Shadows.show(lv, g, x.m("beam"), .01f, 0);
				((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
				column(d, 1.6f, 3f, 1);
				Duo.later(4, () -> column(d, .02f, 3f, 5));
				Duo.later(11, d::discard);
				snd(lv, g, "blast", 1.0, 1.6);
				AxiomFight.dust(lv, g, 1.2, 12);
				for (LivingEntity e : near(lv, g, 2.0)) { harm(lv, x, e, 10); push(e, g, .5, .38); }
			});
		}
	}
	private static TamableAnimal findApo(ServerLevel lv, Mob h) {
		for (var f : lv.getEntitiesOfClass(TamableAnimal.class, h.getBoundingBox().inflate(22),
				e -> e.isAlive() && !e.isOrderedToSit() && Followers.isPackFollower(e))) {
			if ("apo".equals(Crewed.key(f))) return f;
		}
		return null;
	}
	/** 8.3i: Fair telegraphed Gravity Clamp counter against Apophiss. */
	private static void apophissCounter(ServerLevel lv, El x, TamableAnimal apo) {
		x.busy = Life.now + 36;
		x.rig.set("grab", .3f);
		snd(lv, x.host.position(), "charge", 1.6, 0.85);
		for (ServerPlayer q : lv.players()) {
			if (q.distanceTo(x.host) < 36) q.sendOverlayMessage(Component.literal(NAME.get(x.k) + " locks a Gravity Clamp onto Apophiss!").withColor(x.col));
		}
		Vec3 g = floor(lv, apo.position());
		mark(lv, x, g, 3.6, 18);
		then(x, 18, () -> {
			if (!apo.isAlive() || x.dying > 0) return;
			Vec3 c = apo.position();
			snd(lv, c, "blast", 1.7, 0.9);
			shock(lv, x, c, 5);
			apo.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 50, 1, false, false));
			for (LivingEntity e : near(lv, c, 4.2)) {
				harm(lv, x, e, e == apo ? 15 : 8);
				push(e, x.host.position(), 0.95, 0.36);
			}
			x.rig.set("", .18f);
		});
	}
	/** the owner, of Vexis: "They also don't attack him": he gave them their orders, once, and nobody's told them that he's stopped */
	static boolean kin(Entity e) { return e instanceof TamableAnimal f && Crewed.key(f).equals("vexis"); }
	private static List<LivingEntity> near(ServerLevel lv, Vec3 c, double r, double up) { return lv.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(r, up, r), e -> e.isAlive() && e.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) < r + e.getBbWidth() * .5 && (e instanceof ServerPlayer p && !p.isCreative() && !p.isSpectator() || Followers.isPackFollower(e) && !e.entityTags().contains(Rooms.PET) && !kin(e))); }
	private static List<LivingEntity> near(ServerLevel lv, Vec3 c, double r) { return near(lv, c, r, 3.4); }
	private static List<LivingEntity> front(ServerLevel lv, El x, double r) { Mob h = x.host; double a = Math.toRadians(h.yBodyRot); Vec3 f = new Vec3(-Math.sin(a), 0, Math.cos(a)); List<LivingEntity> l = new ArrayList<>(near(lv, h.position(), r)); l.removeIf(e -> { Vec3 v = e.position().subtract(h.position()).multiply(1, 0, 1); return v.length() > 1.3 && v.normalize().dot(f) < .25; }); return l; }
	/** (AxiomPlus) Axiom's Holy Lightning overcharges an Elite Vorn into temporarily buffed retaliatory attacks. */
	static void provokeByHoly(LivingEntity e, ServerPlayer p, int ticks) {
		if (!e.entityTags().contains(HOST) || !(e.level() instanceof ServerLevel lv)) return;
		for (El x : ALL) {
			if (x.host != e || x.wait || x.dying > 0 || Life.now - x.born <= COMES) continue;
			x.holyWrath = Math.max(x.holyWrath, Life.now + ticks);
			if (Life.now >= x.holyWarn) {
				x.holyWarn = Life.now + 120;
				Vec3 c = e.position();
				snd(lv, c, "roar", 1.5, 1.15);
				snd(lv, c, "charge", 1.4, 1.45);
				Shadows.ring(lv, c, 3.4, 0xFFE070, 1.8f);
				Shadows.ring(lv, c, 2.7, x.col, 2.0f);
				lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y + 1.8, c.z, 28, .6, .8, .6, .22);
				for (ServerPlayer q : lv.players()) if (q.distanceTo(e) < 40) q.sendOverlayMessage(Component.literal("Overcharged by holy lightning! The Elite Vorn hits much harder — watch your followers!").withColor(0xFF9838));
			}
		}
	}
	static void harm(ServerLevel lv, El x, LivingEntity t, double n) {
		if (t == null || !t.isAlive()) return;
		boolean wrath = Life.now < x.holyWrath;
		double k = (x.eager ? 1.2 : 1) * (x.raging ? 1.2 : 1) * (.8 + x.host.getAttributeValue(Attributes.ATTACK_DAMAGE) * .02) * (t instanceof TamableAnimal w && Crewed.key(w).equals("axiom") ? (wrath ? 1.25 : Grip.mega(w) ? .62 : 1.25) : 1);
		Duel.hit(lv, x.host, t, n * k, wrath);
		dust(lv, wrath ? 0xFFE070 : x.col, 1.5f, t.position().add(0, t.getBbHeight() * .6, 0), 12, .28);
	}
	private static void push(LivingEntity e, Vec3 from, double out, double up) { Vec3 v = e.position().subtract(from).multiply(1, 0, 1); v = v.lengthSqr() < .01 ? new Vec3(1, 0, 0) : v.normalize(); e.setDeltaMovement(v.x * out, up, v.z * out); e.syncVelocity = true; }
	private static void then(El x, int n, Runnable r) { int q = x.seq; Duo.later(n, () -> { if (x.seq == q && x.host.isAlive() && ALL.contains(x)) try { r.run(); } catch (Exception e) { BMCompanion.LOG.warn("Black Market: an Elite's blow", e); } }); }
	private static void stop(El x) { x.seq++; x.verse.clear(); x.lift = 0; x.rig.hide("weapon", false); if (x.ball != null) { x.ball.over = true; x.ball.d.discard(); x.ball = null; } for (Display d : x.held) d.discard(); x.held.clear(); }
	private static void music(ServerLevel lv, El x) { Duel.music(lv, x.host.position(), x.p, x.dying > 0 ? "vorn.ending" : x.rageAt > 0 && Life.now - x.rageAt < 100 ? "vorn.turning" : x.raging || x.rageAt > 0 ? "vorn.rage" : "vorn.battle"); }
	private static Vec3 floor(ServerLevel lv, Vec3 v) { BlockPos b = BlockPos.containing(v.x, v.y + 1.2, v.z); for (int i = 0; i < 7; i++) if (!lv.getBlockState(b.below(i + 1)).getCollisionShape(lv, b.below(i + 1)).isEmpty()) return new Vec3(v.x, b.below(i).getY(), v.z); return v; }
	private static Display.ItemDisplay put(ServerLevel lv, El x, Vec3 at, String m, float k, float yaw) { Display.ItemDisplay d = Shadows.show(lv, at, x.m(m), k, yaw); ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); x.held.add(d); return d; }
	/** a mark on the ground, that shrinks to nothing as what it's for arrives */
	private static void mark(ServerLevel lv, El x, Vec3 g, double r, int ticks) { Display.ItemDisplay d = put(lv, x, g.add(0, .07, 0), "hex", (float) (r / .9), 0); for (int k = 1; k <= ticks; k += 2) { int q = k; Duo.later(k, () -> Shadows.turn(d, (float) (r / .9) * (1 - .55f * q / ticks), new Quaternionf().rotateY(q * .12f))); } Duo.later(ticks + 1, d::discard); for (int k = 0; k < ticks; k += 6) Duo.later(k, () -> Shadows.ring(lv, g, r, x.col, 1f)); }
	private static void shock(ServerLevel lv, El x, Vec3 c, int far) { for (int i = 1; i <= far; i++) { int q = i; Duo.later(i, () -> { Shadows.ring(lv, c, q, x.col, 1.9f); Shadows.ring(lv, c, q - .5, 0x101418, 2.2f); }); } }

	/** 8.0k: Elite Vorn hole-escape teleport ("Orbital Recall & Phase Drop") when knocked into a pit while the player stays on the surface. */
	private static boolean escapeHole(ServerLevel lv, El x) {
		Mob h = x.host;
		if (Life.now % 5 != 0 || x.dying > 0 || Life.now < x.pitCd) return false;
		if (x.snare != null && x.snare.busy()) return false;
		if (!x.p.isAlive() || x.p.level() != lv || x.p.distanceTo(h) > 60) { x.pitTicks = 0; return false; }
		double dy = x.p.getY() - h.getY();
		boolean trappedBelow = dy > 3.2 || (dy > 1.8 && h.distanceTo(x.p) > 14 && !h.hasLineOfSight(x.p));
		if (!trappedBelow) { x.pitTicks = Math.max(0, x.pitTicks - 10); return false; }
		x.pitTicks += 5;
		if (x.pitTicks < 65) return false;
		Vec3 to = null;
		for (int i = 0; i < 14 && to == null; i++) {
			Vec3 v = Shadows.spot(lv, x.p, 6, 11, false);
			if (v != null && Math.abs(v.y - x.p.getY()) <= 2.5 && lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(v.add(0, .05, 0)))) to = v;
		}
		if (to == null) to = floor(lv, x.p.position().add(5.0, 0, 0));
		if (to == null || !lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(to.add(0, .05, 0)))) return false;

		x.pitTicks = 0; x.pitCd = Life.now + 240;
		stop(x); x.busy = Life.now + 38; x.rest = 0;
		Vec3 from = h.position(); Vec3 dest = to;
		Display.ItemDisplay beamUp = put(lv, x, from, "beam", .01f, 0);
		Display.ItemDisplay padUp = Shadows.show(lv, from.add(0, .05, 0), "vel_beacon_ring", 1.4f, 0);
		x.held.add(padUp); Duo.later(16, padUp::discard);
		column(beamUp, 1.8f, 3.2f, 4);
		x.rig.set("crouch", .28f);
		snd(lv, from, "charge", 1.7, 1.25);
		// Ticks 0..13: suit rockets straight up the recall beam out of the pit
		for (int k = 0; k <= 13; k++) {
			int q = k;
			then(x, k, () -> {
				x.sky = (float) (24.0 * Math.pow(q / 13.0, 1.4));
				if (q % 2 == 0) dust(lv, x.col, 1.5f, from.add(0, 1 + q * .8, 0), 6, .7);
			});
		}
		// Tick 14: collapse recall beam, lock targeting hex & drop beam onto surface destination, teleport host
		Display.ItemDisplay[] beamDown = { null };
		then(x, 14, () -> {
			column(beamUp, .02f, 3.2f, 4);
			Duo.later(5, beamUp::discard);
			mark(lv, x, dest, 3.2, 18);
			Display.ItemDisplay padDown = Shadows.show(lv, dest.add(0, .05, 0), "vel_beacon_ring", 1.55f, 0);
			x.held.add(padDown); Duo.later(22, padDown::discard);
			beamDown[0] = put(lv, x, dest, "beam", .01f, 0);
			column(beamDown[0], 2.0f, 3.2f, 5);
			snd(lv, dest, "drop", 1.6, 1.3);
			h.teleportTo(dest.x, dest.y, dest.z);
			h.resetFallDistance();
			h.setDeltaMovement(Vec3.ZERO);
			face(h, x.p.position());
			x.sky = 22f;
		});
		// Ticks 18..32: plunge down the surface drop beam
		for (int k = 18; k <= 32; k++) {
			int q = k - 18;
			then(x, k, () -> {
				x.sky = (float) (22.0 * Math.pow(Math.max(0, 1.0 - q / 14.0), 1.4));
				if (q % 2 == 0) dust(lv, x.col, 1.5f, dest.add(0, Math.max(.5, x.sky), 0), 5, .7);
			});
		}
		// Tick 32: slam landing shockwave on the surface!
		then(x, 32, () -> {
			x.sky = 0;
			x.rig.set("crouch", .5f);
			snd(lv, dest, "step", 2.4, .65);
			shock(lv, x, dest, 6);
			AxiomFight.dust(lv, dest, 2.0, 28);
			if (beamDown[0] != null) { column(beamDown[0], .02f, 3.2f, 5); Duo.later(6, beamDown[0]::discard); }
		});
		then(x, 36, () -> { x.rig.set("", .16f); x.lunge = Math.min(x.lunge, Life.now + 20); });
		return true;
	}

	// ================================================================ how it comes: out of the sky, down its own light
	private static void comes(ServerLevel lv, El x, int k) {
		Mob h = x.host; Vec3 c = h.position(); h.getNavigation().stop(); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0); if (x.p.isAlive()) face(h, x.p.position()); x.prey = x.p;
		// (it was there already, on one knee, with its lights off: they come on, from the feet; and up it gets)
		if (x.idled) { x.sky = 0; x.rig.sag = (x.k.equals("vo") ? .9 : .55) * Math.max(0, 1 - Math.max(0, k - 44) / 14.0); if (k == 2) { x.rig.light(1); snd(lv, c, "laugh", 1.6, 1.8); } if (k >= 8 && k <= 44 && k % 6 == 2) { double u = (k - 8) / 36.0; x.rig.lit(u, x.rig.tall()); snd(lv, c, "charge", 1.2, .7 + u * .7); for (int i = 0; i < 12; i++) { double a = i * .524; dust(lv, x.col, 1.7f, c.add(Math.cos(a) * 1.4, .2 + u * x.rig.tall(), Math.sin(a) * 1.4), 1, 0); } } if (k > 10 && k < 50 && k % 5 == 0) { double a = k * .63; Vec3 g = floor(lv, c.add(Math.cos(a) * 5.4, 0, Math.sin(a) * 5.4)); Duel.rise(lv, g, x.m("blaze"), 1.6f, COMES - k); snd(lv, g, "bolt", .6, .5 + k * .01); } if (k == 52) { x.rig.light(15); x.rig.set("crouch", .2f); snd(lv, c, "step", 2.4, .6); shock(lv, x, c, 7); } if (k == 68) x.rig.set("taunt", .10f); if (k < 84) return; }
		if (k == 2) { x.beam = put(lv, x, c, "beam", .01f, 0); x.held.remove(x.beam); column(x.beam, .2f, 3.2f, 4); mark(lv, x, c, 4.2, 60); }
		if (k == 14) column(x.beam, 2.6f, 3.2f, 8); if (k > 8 && k < 60) for (int i = 0; i < 4; i++) { double a = k * .3 + i * 1.571; dust(lv, x.col, 1.5f, c.add(Math.cos(a) * 2.4, (k * .2 + i) % 7, Math.sin(a) * 2.4), 1, 0); }
		if (k > 10 && k < 50 && k % 5 == 0) { double a = k * .63; Vec3 g = floor(lv, c.add(Math.cos(a) * 5.4, 0, Math.sin(a) * 5.4)); Duel.rise(lv, g, x.m("blaze"), 1.6f, COMES - k); snd(lv, g, "bolt", .6, .5 + k * .01); }
		x.sky = k < 20 ? 26 : (float) (26 * Math.pow(Math.max(0, 1 - (k - 20) / 36.0), 1.4));                        // (it's in no hurry; and then it is)
		if (k == 56) { x.sky = 0; snd(lv, c, "step", 3, .6); snd(lv, c, "blast", 1.6, .8); shock(lv, x, c, 9); AxiomFight.dust(lv, c, 2.6, 40); x.rig.set("crouch", .5f); for (LivingEntity e : near(lv, c, 5)) push(e, c, 1, .4); for (int i = 0; i < 6; i++) { double a = i * 1.047; Duel.rise(lv, floor(lv, c.add(Math.cos(a) * 2.6, 0, Math.sin(a) * 2.6)), x.m("ooze"), 1.1f, 20); } column(x.beam, .05f, 3.2f, 10); }
		if (k == 68) { x.beam.discard(); x.beam = null; x.rig.set("taunt", .10f); snd(lv, c, "chitter", 1.6, .7); }                     // (up it gets, a joint at a time, and it looks at you with its head on one side)
		if (k == 84) { x.rig.set("roar", .34f); snd(lv, c, "roar", 3, 1); x.seen = true; music(lv, x); Duel.title(lv, c, NAME.get(x.k), SAYS.get(x.k), x.col); shock(lv, x, c, 7); troops(lv, x, c); for (Life.S st : Life.crew(x.p)) if (st.f.isAlive() && st.f.distanceTo(x.p) < 26) { boolean bold = Shadows.BRAVE.contains(st.r.key) || Temper.EVIL.contains(st.r.key); Life.face(st.f, st.r, bold ? "serious" : "surprised", 80); if (!bold) Life.gesture(st.f, "flinch", 24, h.getId()); } }
		if (k == COMES - 2) { int n = 0; List<Life.S> l = new ArrayList<>(Life.crew(x.p)); java.util.Collections.shuffle(l); for (Life.S o : l) if (n < 2 && Dangers.has(o.r.key, "ev.see") && o.f.isAlive() && o.f.distanceTo(x.p) < 26) { int w = 100 * n++; Duo.later(1 + w, () -> { if (o.f.isAlive() && x.host.isAlive()) Words.say(x.p, o.f, Dangers.word(o.r.key, "ev.see"), Chatter.Kind.URGENT, Shadows.BRAVE.contains(o.r.key) ? "serious" : "panic", "point"); }); } }
		if (k == COMES) { h.setPermanentlyInvulnerable(false); x.rig.set("", .14f); x.lunge = Life.now + 30; x.toy = Life.now + 420; }
	}
	private static final Map<String, String[]> TROOP = Map.of("fl", new String[] { "vindicator", "stray", "cave_spider" }, "vo", new String[] { "skeleton", "wither_skeleton", "zombie_villager" }, "sp", new String[] { "zombie", "hoglin", "spider" });
	/** what it's made, to keep the rest of you busy: the pack's Bioengineered (p32/bio), and then some; and a Brood-Mire */
	private static void troops(ServerLevel lv, El x, Vec3 c) {
		String[] w = TROOP.get(x.k); for (int i = 0; i < 2; i++) {           // (two, and a mire, and itself: once)
			 int q = i; Duo.later(8 + i * 9, () -> {
			if (!ALL.contains(x)) return; double a = q * 2.1 + .6; Vec3 g = floor(lv, c.add(Math.cos(a) * 4, 0, Math.sin(a) * 4)); if (!lv.getBlockState(BlockPos.containing(g)).getCollisionShape(lv, BlockPos.containing(g)).isEmpty()) g = c; Vec3 g0 = g; Display.ItemDisplay pod = put(lv, x, g.add(0, 14, 0), "pod", 1.6f, 0); x.held.remove(pod); for (int k = 1; k <= 7; k++) { int u = k; Duo.later(k, () -> pod.setPos(g0.x, g0.y + 14 - u * 1.9, g0.z)); }
			Duo.later(8, () -> { pod.discard(); snd(lv, g0, "step", 1.4, 1.2); AxiomFight.dust(lv, g0, 1, 14); Duel.rise(lv, g0, x.m("ooze"), 1f, 10); if (!ALL.contains(x)) return; Shadows.run(lv, g0, "summon minecraft:" + w[q] + " ~ ~ ~ {Tags:[\"bm.velnew\",\"bm.seen\"],PersistenceRequired:1b}"); for (Mob m : lv.getEntitiesOfClass(Mob.class, new AABB(g0, g0).inflate(3), e -> e.entityTags().contains("bm.velnew"))) { m.removeTag("bm.velnew"); Shadows.made(m); m.addTag("bm.velcrew"); Shadows.runAs(m, "function bm:p32/bio/make_" + w[q]); Shadows.set(m, Attributes.MAX_HEALTH, m.getAttributeBaseValue(Attributes.MAX_HEALTH) * 2); m.setHealth(m.getMaxHealth()); Shadows.set(m, Attributes.ARMOR, 10); Shadows.set(m, Attributes.SCALE, m.getAttributeBaseValue(Attributes.SCALE) * 1.12); Component was = m.getCustomName(); m.setCustomName(Component.literal("Elite ").withColor(x.col).append(was == null ? m.getName() : was)); x.crew.add(m); m.setTarget(x.p); } });
		}); }
		Duo.later(50, () -> { if (!ALL.contains(x)) return; Vec3 m = Shadows.spot(lv, x.p, 7, 13, false); if (m != null && lv.getEntitiesOfClass(Mob.class, new AABB(m, m).inflate(48), e -> e.entityTags().contains("bm.bmire")).isEmpty()) { Shadows.run(lv, m, "function bm:p258/beam_lo"); for (Mob q : lv.getEntitiesOfClass(Mob.class, new AABB(m, m).inflate(4, 40, 4), e -> e.entityTags().contains("bm.bmire"))) { q.addTag("bm.velkeep"); x.crew.add(q); } } });
	}
	static void column(Display d, float wide, float high, int ticks) { if (d == null || d.isRemoved()) return; DisplayAccess a = (DisplayAccess) d; a.bm$setTransformation(new Transformation(new Vector3f(0, high * 8, 0), new Quaternionf(), new Vector3f(wide, high * 16, wide), new Quaternionf())); a.bm$setInterpolation(ticks); a.bm$setInterpolationDelay(0); }

	// ================================================================ how it gets worse
	private static final int TURNS = 124;
	private static void worse(El x) { x.rageAt = Life.now; stop(x); if (x.snare != null) x.snare.let(true); x.host.setPermanentlyInvulnerable(true); x.busy = Life.now + TURNS; x.rig.set("kneel", .2f); if (x.host.level() instanceof ServerLevel lv) { music(lv, x); snd(lv, x.host.position(), "turn", 2.4, 1); DuelAmbience.pulseVorn(lv, x.host, x.p, x.col, true); } }
	/** the owner: "give elite vorn and dread shadows a proper transition animation to phase 2": the suit dies on him; he hits the console, and hits it again; it comes back up from the feet, a light at a time, and off the ground; and down */
	private static void worsens(ServerLevel lv, El x, int k) {
		Mob h = x.host; Vec3 c = h.position(), b = x.rig.at("chest"); h.getNavigation().stop(); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0); boolean up = x.k.equals("vo"); double low = up ? .9 : .6;
		x.rig.sag = low * (k < 14 ? k / 14.0 : k < 66 ? 1 : Math.max(0, 1 - (k - 66) / 10.0)); x.lift = k < 72 ? 0 : k < 96 ? 2.7 * (1 - Math.pow(1 - (k - 72) / 24.0, 2)) : Math.max(0, 2.7 * (1 - Math.pow((k - 95) / 5.0, 2)));
		if (k == 1) { x.rig.light(9); snd(lv, c, "fall", 1.6, .7); }
		if (k < 16) { if (k % 3 == 0) { x.rig.light(k % 2 == 0 ? 2 : 11); lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, 22, .5, .8, .5, .35); snd(lv, c, "bolt", .9, .4 + Rooms.rnd(50) / 100.0); } return; }
		if (k == 16) { x.rig.light(1); Shadows.run(lv, c, "playsound minecraft:block.beacon.deactivate hostile @a[distance=..48] ~ ~ ~ 2 0.5"); }                                                                  // (dark; and quiet)
		if (k < 46) { if (k % 7 == 0) lv.sendParticles(ParticleTypes.LARGE_SMOKE, b.x, b.y + .6, b.z, 6, .3, .3, .3, .02); if (k == 24) tell(x, "...Is it off?", 0xB8B0C8); if (k == 30 || k == 36 || k == 40) { x.rig.hurt = Life.now; x.rig.light(k == 40 ? 6 : 3); Duo.later(2, () -> x.rig.light(1)); snd(lv, b, "chitter", 1.2, 1.5 + (k - 30) * .04); Shadows.run(lv, c, "playsound minecraft:entity.iron_golem.damage hostile @a[distance=..40] ~ ~ ~ 1.2 1.6"); } }                 // (thump. Thump. THUMP)
		if (k == 46) { snd(lv, b, "laugh", 1.8, 1.8); Shadows.run(lv, c, "playsound minecraft:block.lever.click hostile @a[distance=..40] ~ ~ ~ 2 0.6"); x.rig.set("crouch", .16f); }
		if (k >= 48 && k < 68 && k % 4 == 0) { double u = (k - 48) / 16.0; x.rig.lit(u, x.rig.tall()); snd(lv, c, "charge", 1.2, .7 + u * .8); for (int i = 0; i < 10; i++) { double a = i * .628; dust(lv, x.col, 1.6f, c.add(Math.cos(a) * 1.3, .2 + u * x.rig.tall(), Math.sin(a) * 1.3), 1, 0); } }                                      // (feet, knees, belt, chest, eyes)
		if (k == 70) { x.rig.light(15); x.rig.set("roar", .22f); snd(lv, c, "charge", 2.4, 1.4); for (int i = 0; i < 3; i++) { Display.ItemDisplay d = put(lv, x, c.add(0, .3 + i * 1.4, 0), "hex", .1f, 0); int q = i; for (int t = 0; t < 28; t++) { int u = t; Duo.later(t, () -> { if (d.isRemoved()) return; Vec3 g = x.host.position().add(0, .2 + q * 1.4 + x.lift, 0); d.setPos(g.x, g.y, g.z); Shadows.turn(d, (float) Math.min(2.6 - q * .35, u * .3), new Quaternionf().rotateY((q % 2 == 0 ? u : -u) * .22f)); }); } Duo.later(28, d::discard); } }
		if (k >= 72 && k < 96) { h.setYRot(h.getYRot() + (k - 70) * 1.1f); h.yBodyRot = h.yHeadRot = h.getYRot(); if (k % 2 == 0) for (int i = 0; i < 4; i++) { double a = k * .3 + i * 1.571, r = 5.5 * (1 - (k % 12) / 12.0) + .4; dust(lv, x.col, 1.8f, c.add(Math.cos(a) * r, .2 + (5.5 - r) * .5, Math.sin(a) * r), 1, 0); } if (k % 6 == 0) Duel.rise(lv, floor(lv, c.add(Math.cos(k) * 2.4, 0, Math.sin(k) * 2.4)), x.m("blaze"), 1.2f, 20); }
		if (k == 94) x.rig.set("hit3", .6f);
		if (k == 100) {
			music(lv, x); x.lift = 0; x.rig.sag = 0; x.rig.set("roar", .4f); snd(lv, c, "roar", 3.4, .8); snd(lv, c, "blast", 2.6, .8); lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + .5, c.z, 6, 1.2, .3, 1.2, 0); AxiomFight.dust(lv, c, 3, 60); shock(lv, x, c, 14); for (int i = 0; i < 10; i++) { double a = i * .628; Duel.rise(lv, floor(lv, c.add(Math.cos(a) * 3.8, 0, Math.sin(a) * 3.8)), x.m("blaze"), 2.3f, 28); }
			for (LivingEntity e : near(lv, c, 7)) push(e, c, 1.4, .45); Duel.title(lv, c, "Overclocked", "Your blessings can't reach you", x.col); x.bar.setName(Component.literal(NAME.get(x.k) + ", Overclocked").withColor(x.col)); x.bar.setCreateWorldFog(true); Shadows.set(h, Attributes.MOVEMENT_SPEED, .29);
		}
		if (k >= TURNS) { x.raging = true; h.setPermanentlyInvulnerable(false); x.busy = x.rest = 0; x.lunge = Life.now + 6; x.second = Math.max(1, x.second); x.orbit = Life.now + 160; x.toy = Life.now + 300; x.rig.set("", .16f); music(lv, x); }
	}
	// ================================================================ and how it goes: it calls the ship, and the ship has a look, and decides against it
	private static void goes(ServerLevel lv, El x, int k) {
		Mob h = x.host; Vec3 c = h.position(), b = x.rig.at("chest"); h.getNavigation().stop(); h.setDeltaMovement(0, Math.min(0, h.getDeltaMovement().y), 0);
		if (k <= 1) { stop(x); if (x.snare != null) x.snare.let(true); music(lv, x); x.rig.set("kneel", .16f); snd(lv, c, "roar", 2.4, .6); }
		if (k < 92) { if (k % 5 == 0) { lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, 14, .5, .7, .5, .35); snd(lv, c, "bolt", .7, .4 + Rooms.rnd(60) / 100.0); } if (k % 9 == 0) { double a = k * 1.9; Duel.rise(lv, c.add(Math.cos(a) * .8, 0, Math.sin(a) * .8), x.m("blaze"), 1.1f, 12); Duel.rise(lv, floor(lv, c.add(Math.cos(a) * 2, 0, Math.sin(a) * 2)), x.m("ooze"), 1f, 18); } if (x.limbs != null && k % 8 == 3 && k < 50) { double a = Rooms.rnd(628) / 100.0; x.limbs.strike(floor(lv, c.add(Math.cos(a) * 3.6, 0, Math.sin(a) * 3.6)), 6); } }
		x.rig.sag = x.k.equals("vo") ? Math.min(.7, k * .01) : .55 * Math.min(1, k / 14.0);
		// (the glass comes up; and out he gets, and he isn't very big; and one arm goes up: home. NOW)
		if (k == 30) { lv.sendParticles(ParticleTypes.CLOUD, b.x, b.y, b.z, 18, .3, .3, .3, .05); Shadows.run(lv, c, "playsound minecraft:block.piston.extend hostile @a[distance=..32] ~ ~ ~ 1 1.4"); x.out = x.rig.at("pilot"); double r = Math.toRadians(h.yBodyRot); x.land = floor(lv, c.add(-Math.sin(r) * 3.4, 0, Math.cos(r) * 3.4)); x.pilot = Shadows.show(lv, x.out, x.m("pilot"), 2f, h.yBodyRot); ((DisplayAccess) x.pilot).bm$setBrightness(new net.minecraft.util.Brightness(12, 12)); x.rig.hide("pilot", true); snd(lv, x.out, "laugh", 1.4, 1.9); }
		if (x.pilot != null && !x.pilot.isRemoved()) {
			Vec3 at = k <= 44 ? x.out.lerp(x.land, (k - 30) / 14.0).add(0, Math.sin((k - 30) / 14.0 * Math.PI) * 1.4, 0) : k < 50 ? x.land.add(0, k % 3 == 0 ? .25 : 0, 0) : k < 72 ? x.land.add(0, (k - 50) * .24, 0) : x.land.add(0, Math.max(0, 5.2 - (k - 71) * (k - 71) * .09), 0); x.pilot.setPos(at.x, at.y, at.z); Shadows.turn(x.pilot, 2, k >= 50 ? new Quaternionf().rotateY(k * .3f).rotateZ(k >= 72 ? k * .5f : .2f) : new Quaternionf());
			if (k == 46) { x.beam = Shadows.show(lv, x.land, x.m("beam"), .01f, 0); ((DisplayAccess) x.beam).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); column(x.beam, 1.4f, 3.2f, 5); snd(lv, c, "drop", 1.8, 1.4); snd(lv, at, "chitter", 1.6, 1.8); }
			if (k >= 64 && k < 72) column(x.beam, k % 2 == 0 ? .25f : 1.4f, 3.2f, 1); if (k == 72) { column(x.beam, .02f, 3.2f, 2); snd(lv, c, "step", 1.2, 1.7); snd(lv, at, "laugh", 1.4, 2); }                    // (they've had a look, up there, and they've decided against it)
			if (k == 80) { x.pilot.discard(); x.beam.discard(); x.beam = null; snd(lv, x.land, "step", 1.6, .9); Shadows.run(lv, x.land, "playsound minecraft:entity.slime.squish hostile @a[distance=..24] ~ ~ ~ 1.6 0.7"); Duel.rise(lv, x.land, x.m("ooze"), .8f, 26); dust(lv, x.col, 2f, x.land.add(0, .4, 0), 30, .3); lv.addFreshEntity(new net.minecraft.world.entity.item.ItemEntity(lv, x.land.x, x.land.y + .5, x.land.z, OwnElite.dna(1))); if (x.limbs != null) x.limbs.limp = true; }
		}
		if (k > 84 && k < 112) { for (int i = 0; i < 8; i++) { double a = k * .5 + i * .785, r = Math.max(.2, 8 * (1 - (k - 84) / 28.0)); dust(lv, i % 2 == 0 ? x.col : 0xFFFFFF, 1.8f, c.add(Math.cos(a) * r, 1 + Math.sin(a * 2 + k * .2) * .8, Math.sin(a) * r), 1, 0); } x.rig.high = Math.max(.04f, 1 - (k - 84) / 27f) - .1f; }                                       // (whatever ran it was never meant to be let out: in it all goes)
		if (k == 86) snd(lv, c, "charge", 2.4, 1.3);
		if (k == 112) { snd(lv, c, "fall", 3, 1); snd(lv, c, "blast", 3, .7); x.rig.gone(); if (x.limbs != null) { x.limbs.gone(); x.limbs = null; } lv.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 1.4, c.z, 6, 1, .8, 1, 0); lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y + 1.2, c.z, 90, .3, .3, .3, .35); shock(lv, x, c, 14); for (int i = 0; i < 10; i++) { double a = i * .628, r = 1 + (i % 3) * 1.3; Duel.rise(lv, floor(lv, c.add(Math.cos(a) * r, 0, Math.sin(a) * r)), x.m(i % 2 == 0 ? "ooze" : "blaze"), 1.2f, 40 + i * 4); } for (Mob m : x.crew) if (m.isAlive() && !m.entityTags().contains("bm.bmire") && m.distanceTo(h) < 24) { m.setInvulnerableTime(0); m.hurtServer(lv, lv.damageSources().magic(), m.getMaxHealth() * .6f); } }
		if (k >= 122) { h.setPermanentlyInvulnerable(false); spoils(lv, x); }
	}
	private static void spoils(ServerLevel lv, El x) {
		if (!x.p.isRemoved()) Duel.won(x.p, "vorn"); Duel.jingle(x.p, "vorn.victory");
		Vec3 at = x.host.position(); DuelAmbience.victoryVorn(lv, at, x.col, x.p); Shadows.run(lv, at, "summon minecraft:experience_orb ~ ~0.6 ~ {Value:420s}"); Shadows.run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:p32/warlord"); for (int i = 0; i < 3; i++) Shadows.run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:items/xenite_" + (x.k.equals("fl") ? "green" : x.k.equals("vo") ? "violet" : "cyan")); if (Life.chance(.4)) Shadows.run(lv, at, "loot spawn ~ ~0.6 ~ loot bm:gv/skiff_part");
		if (x.dying > 0 && !x.p.isRemoved() && x.p.level() == lv) { x.p.sendSystemMessage(Component.literal(NAME.get(x.k) + "'s suit is scrap, and so is whoever was in it. Nobody up there comes down to look.").withColor(x.col).withStyle(z -> z.withItalic(true))); for (Life.S st : Life.crew(x.p)) if (st.f.isAlive() && st.f.distanceTo(x.p) < 40) Life.particles(st.f, "minecraft:heart", 3); Duel.honors(x.p); ShinyCharm.onDuelVictory(lv, at, x.p, false); Shadows.relief(x.p, null, "ev.slain", 40); } end(x, false);
	}
	private static int tier(El x) { int t = 0; if (!x.p.isRemoved()) for (Life.S st : Life.crew(x.p)) t = Math.max(t, Shadows.tier(x.p, st.r.key)); return t; }
	private static void leaves(ServerLevel lv, El x) { snd(lv, x.host.position(), "laugh", 2, .7); Display.ItemDisplay b = Shadows.show(lv, x.host.position(), x.m("beam"), .01f, 0); column(b, 1.9f, 3.2f, 4); Duo.later(14, () -> column(b, .02f, 3.2f, 6)); Duo.later(24, b::discard); end(x, false); }
	private static void end(El x, boolean seen) { if (x.dying == 0) Duel.away(x.crew); ALL.remove(x); Duel.battleOver(x.host.getUUID()); if (x.host.level() instanceof ServerLevel lv && x.seen) { Duel.music(lv, x.host.position(), x.p, ""); DuelAmbience.clear(lv, x.host.position(), x.p, false); } if (x.sign != null) x.sign.discard(); if (x.rig != null) { stop(x); x.rig.gone(); } if (x.snare != null) x.snare.let(false); if (x.limbs != null) x.limbs.gone(); if (x.beam != null) x.beam.discard(); if (x.pilot != null) x.pilot.discard(); if (x.bar != null) x.bar.removeAllPlayers(); if (!x.host.isRemoved() && x.host.isAlive()) x.host.discard(); }

	// ================================================================ what it does
	private static final int COMBO = 0, DASH = 1, LEAP = 2, BOLTS = 3, ORB = 4, OWN = 5, TOY = 6, LAUGH = 7, SWARM = 8, LASH = 9, LIMPET = 10;
	private static final Map<String, int[][]> FAR = Map.of("fl", new int[][] { { DASH, COMBO }, { OWN, DASH }, { BOLTS, LEAP }, { LEAP, COMBO } }, "vo", new int[][] { { BOLTS, OWN }, { ORB }, { BOLTS, DASH, COMBO }, { LEAP, BOLTS } }, "sp", new int[][] { { OWN, DASH }, { LEAP, COMBO }, { DASH, COMBO }, { BOLTS, OWN } });
	private static final Map<String, int[][]> NEAR = Map.of("fl", new int[][] { { COMBO, OWN }, { COMBO, DASH, COMBO }, { LEAP, COMBO } }, "vo", new int[][] { { COMBO, DASH, BOLTS }, { OWN, LEAP }, { LEAP, COMBO } }, "sp", new int[][] { { COMBO, LEAP }, { COMBO, OWN }, { LEAP, COMBO, DASH } });
	private static final Map<String, int[][]> RAGE = Map.of("fl", new int[][] { { DASH, COMBO, DASH, OWN }, { SWARM, DASH }, { LASH, COMBO }, { LEAP, COMBO, LASH }, { OWN, LEAP, DASH }, { ORB } }, "vo", new int[][] { { SWARM, DASH, COMBO }, { OWN, LASH }, { LEAP, BOLTS, OWN }, { ORB }, { DASH, SWARM } }, "sp", new int[][] { { DASH, COMBO, LEAP }, { OWN, SWARM }, { LASH, COMBO }, { LEAP, LEAP, COMBO }, { ORB } });
	private static void play(ServerLevel lv, El x, LivingEntity t, int k) {
		switch (k) { case COMBO -> combo(lv, x, t); case DASH -> dash(lv, x, t); case LEAP -> leap(lv, x, t); case BOLTS -> bolts(lv, x, t, 7, 6); case ORB -> orb(lv, x, t); case TOY -> toy(lv, x, t); case LAUGH -> laugh(lv, x); case SWARM -> swarm(lv, x, t); case LASH -> lash(lv, x, t); case LIMPET -> limpet(lv, x); default -> { switch (x.k) { case "fl" -> glaive(lv, x, t); case "vo" -> crown(lv, x, t); default -> pods(lv, x, t); } } }
	}
	private static void arc(ServerLevel lv, El x, float roll, float k) { Mob h = x.host; double r = Math.toRadians(h.yBodyRot); Vec3 f = new Vec3(-Math.sin(r), 0, Math.cos(r)), a = h.position().add(0, x.lift + 1.5, 0).add(f.scale(1)); Display.ItemDisplay d = put(lv, x, a, "arc", .1f, h.yBodyRot + 180); snd(lv, a, "cut", 1.4, .8 + Rooms.rnd(25) / 100.0); for (int i = 1; i <= 5; i++) { int q = i; Duo.later(i, () -> { if (d.isRemoved()) return; Vec3 w = a.add(f.scale(q * .5)); d.setPos(w.x, w.y, w.z); Shadows.turn(d, k * (.45f + q * .14f), new Quaternionf().rotateZ(roll)); }); } Duo.later(7, d::discard); }
	private static void cone(ServerLevel lv, El x, double r) { Mob h = x.host; double b = Math.toRadians(h.yBodyRot) + Math.PI / 2; Vec3 c = h.position(); for (int i = -8; i <= 8; i++) { double a = b + i * .16; dust(lv, x.col, 1.2f, new Vec3(c.x + Math.cos(a) * r, c.y + .12, c.z + Math.sin(a) * r), 1, 0); } }
	/** one, two; and it holds the last one, and holds it, and there it is */
	private static void combo(ServerLevel lv, El x, LivingEntity t) {
		boolean slow = x.k.equals("sp"); int n = x.raging ? 4 : 3, gap = slow ? 20 : x.raging ? 12 : 15; x.busy = Life.now + n * gap + 24; Mob h = x.host;
		for (int s = 0; s < n; s++) { boolean end = s == n - 1; int t0 = s * gap + (end ? 6 : 0); String w = end ? "3" : s % 2 == 0 ? "1" : "2"; double r = (slow ? 4.4 : 4.7) + (end ? .5 : 0);
			then(x, t0 + 1, () -> { face(h, t.position()); x.rig.set("wind" + w, slow ? .28f : .42f); cone(lv, x, r); if (end) snd(lv, h.position(), "chitter", .8, 1.5); }); for (int k = 4; k < 9; k++) then(x, t0 + k, () -> { Vec3 v = t.position().subtract(h.position()).multiply(1, 0, 1); double d = v.length(); if (d > 2.6) { h.move(MoverType.SELF, v.scale(Math.min(slow ? .7 : 1.0, d - 2.5) / d).add(0, -.1, 0)); h.needsSync = true; } face(h, t.position()); });
			int hit = t0 + (slow ? 13 : 9) + (end ? 4 : 0); then(x, hit - 1, () -> x.rig.set("hit" + w, .75f)); then(x, hit, () -> { arc(lv, x, end ? 1.45f : w.equals("1") ? .35f : -.35f, end ? 2 : 1.65f); for (LivingEntity e : front(lv, x, r)) { harm(lv, x, e, (end ? 17 : 9) * (slow ? 1.2 : 1)); push(e, h.position(), end ? 1 : .3, end ? .45 : .12); } if (end) { Vec3 c = floor(lv, h.position().add(-Math.sin(Math.toRadians(h.yBodyRot)) * 2.4, 0, Math.cos(Math.toRadians(h.yBodyRot)) * 2.4)); AxiomFight.dust(lv, c, 2, 24); snd(lv, c, "step", 2, .8); shock(lv, x, c, 4); } });
		}
	}
	/** a line on the ground, and it's at the other end of it (the Voice isn't seen to go) */
	private static void dash(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; x.busy = Life.now + 38; Vec3 a = h.position(); Vec3[] v = { Vec3.ZERO }; x.rig.set("crouch", .4f); snd(lv, a, "charge", 1, 2); then(x, 6, () -> { Vec3 w = t.position().subtract(h.position()).multiply(1, 0, 1); v[0] = w.lengthSqr() < .1 ? new Vec3(1, 0, 0) : w.normalize(); face(h, t.position()); }); for (int k = 7; k < 16; k += 2) then(x, k, () -> { for (double q = 1; q < 13; q += .5) dust(lv, x.col, 1f, h.position().add(v[0].scale(q)).add(0, .12, 0), 1, .03); });
		then(x, 16, () -> { x.rig.set(x.k.equals("fl") ? "point" : "hit3", .8f); snd(lv, h.position(), "cut", 1.8, .6); Set<LivingEntity> had = new HashSet<>(); for (int k = 0; k < 6; k++) { int q = k; then(x, k, () -> { Vec3 was = h.position(); h.move(MoverType.SELF, v[0].scale(2.0).add(0, -.1, 0)); h.needsSync = true; for (int i = 0; i < 5; i++) dust(lv, i % 2 == 0 ? x.col : 0x101418, 2f, was.lerp(h.position(), i / 5.0).add(0, 1.4, 0), 2, .3); for (LivingEntity e : near(lv, h.position(), 1.7)) if (had.add(e)) { harm(lv, x, e, 14); push(e, was, .9, .4); } if (x.k.equals("sp") && q % 2 == 0) AxiomFight.dust(lv, h.position(), 1.4, 10); }); } }); then(x, 26, () -> { face(h, t.position()); x.rig.set("", .25f); });
	}
	/** up, and down on you, and the ground goes out from under everybody: jump it */
	private static void leap(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; int up = x.raging ? 20 : 26; x.busy = Life.now + up + 34; Vec3 a = h.position(); Vec3[] b = { floor(lv, t.position()) }; x.rig.set("crouch", .5f); h.setNoGravity(true); then(x, 7, () -> { x.rig.set("wind3", .35f); snd(lv, a, "step", 1.6, 1); AxiomFight.dust(lv, a, 1.6, 16); });
		for (int k = 1; k <= up; k++) { int q = k; then(x, 7 + k, () -> { if (q == up / 2) { b[0] = floor(lv, t.position()); mark(lv, x, b[0], 3.6, up - q); } double u = q / (double) up; Vec3 w = a.lerp(b[0], u).add(0, Math.sin(u * Math.PI) * 6.5, 0); if (lv.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(w))) h.teleportTo(w.x, w.y, w.z); h.setDeltaMovement(Vec3.ZERO); face(h, t.position()); dust(lv, x.col, 1.4f, w.add(0, 1, 0), 3, .3); }); }
		then(x, 8 + up, () -> { h.setNoGravity(false); x.rig.set("hit3", .8f); Vec3 c = floor(lv, h.position()); snd(lv, c, "blast", 2.2, .9); AxiomFight.dust(lv, c, 3.2, 46); for (int i = 0; i < 6; i++) { double w = i * 1.047; Duel.rise(lv, floor(lv, c.add(Math.cos(w) * 2.6, 0, Math.sin(w) * 2.6)), x.m("ooze"), 1.2f, 10); } Set<LivingEntity> had = new HashSet<>(); for (LivingEntity e : near(lv, c, 3.6)) { harm(lv, x, e, 17); push(e, c, .9, .65); had.add(e); }
			for (int k = 1; k <= 9; k++) { int q = k; then(x, k, () -> { double r = 3 + q * .9; Shadows.ring(lv, c, r, x.col, 2f); Shadows.ring(lv, c, r - .4, 0x101418, 2f); for (LivingEntity e : near(lv, c, r + .5)) if (e.position().multiply(1, 0, 1).distanceTo(c.multiply(1, 0, 1)) > r - .9 && e.onGround() && Math.abs(e.getY() - c.y) < 1.2 && had.add(e)) { harm(lv, x, e, 9); push(e, c, .5, .45); } }); } });
	}
	private static void bolt(ServerLevel lv, El x, Vec3 a, Vec3 v, double n, double fast) {
		Display.ItemDisplay d = put(lv, x, a, "bolt", .2f, 0); Shadows.turn(d, .75f, Shadows.aim(v)); snd(lv, a, "bolt", 1, .9 + Rooms.rnd(30) / 100.0); boolean[] hit = { false }; for (int k = 1; k <= 18; k++) { Vec3 p0 = a.add(v.scale((k - 1) * fast)), p1 = a.add(v.scale(k * fast)); boolean end = k == 18; Duo.later(k, () -> { if (d.isRemoved()) return; d.setPos(p1.x, p1.y, p1.z); dust(lv, x.col, 1.1f, p0, 2, .05); for (LivingEntity e : near(lv, p1, 3)) if (!hit[0] && e.getBoundingBox().inflate(.3).clip(p0, p1).isPresent()) { hit[0] = true; harm(lv, x, e, n); d.discard(); return; } if (end || !lv.getBlockState(BlockPos.containing(p1)).getCollisionShape(lv, BlockPos.containing(p1)).isEmpty()) { dust(lv, x.col, 1.8f, p1, 8, .2); d.discard(); } }); }
	}
	private static Vec3 at(LivingEntity t, double miss, double lead) { return t.position().add(t.getDeltaMovement().multiply(lead, 0, lead)).add((Rooms.rnd(100) - 50) / 50.0 * miss, t.getBbHeight() * .5, (Rooms.rnd(100) - 50) / 50.0 * miss); }
	private static void bolts(ServerLevel lv, El x, LivingEntity t, int n, int gap) { Mob h = x.host; x.busy = Life.now + 14 + n * gap + 8; x.rig.set("throw", .3f); snd(lv, h.position(), "charge", 1, 1.7); for (int i = 0; i < n; i++) { int q = i; then(x, 12 + i * gap, () -> { if (!t.isAlive()) return; face(h, t.position()); String bone = x.k.equals("vo") ? q % 2 == 0 ? "farmr" : "farml" : x.k.equals("sp") ? "farmr" : "farml"; Vec3 a = x.rig.at(bone); bolt(lv, x, a, at(t, .5, 5).subtract(a).normalize(), 7, 1.5); }); } }
	/** its own sun, more or less. Hit it back (Duel.Volley) */
	private static void orb(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; x.busy = Life.now + 78; x.rig.set("wind3", .2f); snd(lv, h.position(), "charge", 2, 1); Display.ItemDisplay d = put(lv, x, h.position().add(0, x.rig.tall() + 1.2, 0), "orb", .05f, 0); for (ServerPlayer p : lv.players()) if (p.distanceTo(h) < 28) p.sendOverlayMessage(Component.literal("Get ready to hit it back!").withColor(x.col));
		for (int k = 2; k < 60; k += 2) { int q = k; then(x, k, () -> { if (d.isRemoved()) return; Vec3 o = h.position().add(0, x.rig.tall() + 1.2, 0); d.setPos(o.x, o.y, o.z); Shadows.turn(d, .05f + q / 60f * 2.2f, new Quaternionf().rotateY(q * .09f).rotateX(q * .13f)); for (int i = 0; i < 5; i++) { double a = i * 1.257 + q * .14, r = 5 * (1 - (q % 15) / 15.0); dust(lv, x.col, 1.2f, o.add(Math.cos(a) * r, Math.sin(a * 2) * r * .4, Math.sin(a) * r), 1, 0); } }); }
		then(x, 60, () -> { LivingEntity to = x.p.isAlive() && !x.p.isCreative() && !x.p.isSpectator() && x.p.distanceTo(h) < 32 ? x.p : t; if (to == null || !to.isAlive()) { d.discard(); return; } x.held.remove(d); x.rig.set("hit3", .6f); snd(lv, h.position(), "blast", 1, 1.6); Duel.Volley q = new Duel.Volley(); q.lv = lv; q.d = d; q.at = d.position(); q.from = h; q.to = to; q.col = x.col; q.k = 2.2f; q.speed = x.raging ? .55 : .45; q.rally = x.raging ? 1 + Rooms.rnd(3) : Rooms.rnd(2);
			q.burst = at -> { Vec3 c = floor(lv, at); snd(lv, at, "blast", 2.6, .8); lv.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 5, 1, .6, 1, 0); shock(lv, x, c, 7); for (LivingEntity e : near(lv, c, 6)) { harm(lv, x, e, 17); push(e, c, 1.2, .5); } }; q.swat = () -> { x.rig.set("hit1", .8f); arc(lv, x, .2f, 1.8f); snd(lv, h.position(), "laugh", 1.2, 1.3); Shadows.snd(lv, h.position(), "parry", 1.6, .75); Duo.later(8, () -> x.rig.set("", .2f)); };
			q.struck = by -> { Vec3 o = x.rig.at("chest"); stop(x); snd(lv, o, "blast", 2.2, 1.3); snd(lv, o, "roar", 1.6, 1.4); lv.sendParticles(ParticleTypes.EXPLOSION, o.x, o.y, o.z, 4, .7, .7, .7, 0); h.setInvulnerableTime(0); h.hurtServer(lv, by != null ? lv.damageSources().playerAttack(by) : lv.damageSources().magic(), 1); h.setHealth(Math.max(1, h.getHealth() - h.getMaxHealth() * .08f)); x.hide.skip(h); x.rig.set("kneel", .4f); x.busy = Life.now + 74; x.rest = x.busy; x.lunge = x.busy + 24; int s = x.seq; Duo.later(66, () -> { if (x.seq == s && x.dying == 0) x.rig.set("", .15f); }); if (by != null) by.sendOverlayMessage(Component.literal("It's staggered! Now!").withColor(0xFFE08A)); }; x.ball = q; });
	}
	/** THE FLAYER's: out it goes, round and round, and it's coming back whether or not it hit you the first time */
	private static void glaive(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; x.busy = Life.now + 62; x.rig.set("wind1", .3f); face(h, t.position()); for (int k = 2; k < 14; k += 3) then(x, k, () -> { Vec3 v = t.position().subtract(h.position()).multiply(1, 0, 1).normalize(); for (double q = 1.5; q < 14; q += .7) dust(lv, x.col, .9f, h.position().add(v.scale(q)).add(0, .12, 0), 1, .03); });
		then(x, 14, () -> { x.rig.set("throw", .7f); x.rig.hide("weapon", true); Vec3 v = t.position().subtract(h.position()).multiply(1, 0, 1).normalize(), side = new Vec3(-v.z, 0, v.x); Display.ItemDisplay d = put(lv, x, h.position().add(0, 1.2, 0), "weapon", .9f, 0); Set<LivingEntity> out = new HashSet<>(), in = new HashSet<>(); Vec3 a0 = h.position();
			for (int k = 1; k <= 36; k++) { int q = k; then(x, k, () -> { if (d.isRemoved()) return; double u = q / 36.0, far = Math.sin(u * Math.PI) * 13, sw = Math.sin(u * Math.PI * 2) * 3.2; Vec3 b = a0.lerp(h.position(), u).add(v.scale(far)).add(side.scale(sw)).add(0, 1.1, 0); d.setPos(b.x, b.y, b.z); Shadows.turn(d, .95f, new Quaternionf().rotateY(q * 1.15f)); if (q % 4 == 0) snd(lv, b, "cut", .7, 1.4); dust(lv, x.col, 1.4f, b, 3, .4); for (LivingEntity e : near(lv, b.subtract(0, 1, 0), 1.7)) if ((q <= 18 ? out : in).add(e)) { harm(lv, x, e, 11); push(e, b, .3, .25); } }); }
			then(x, 37, () -> { d.discard(); x.rig.hide("weapon", false); x.rig.set("fl".equals(x.k) ? "hit2" : "", .5f); snd(lv, h.position(), "step", .8, 1.8); }); });
	}
	/** THE VOICE's: up it goes, and three beams come down round it, and turn. There's always somewhere to stand, but it's never the same place */
	private static void crown(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; int long_ = 78, n = x.raging ? 4 : 3; x.busy = Life.now + long_ + 26; x.rig.set("roar", .2f); snd(lv, h.position(), "charge", 1.8, 1.2); Vec3 c = h.position(); double a0 = Rooms.rnd(628) / 100.0; int way = Rooms.rnd(2) == 0 ? 1 : -1; for (int k = 1; k < 16; k++) { int q = k; then(x, k, () -> x.lift = q * .1); } List<Display.ItemDisplay> l = new ArrayList<>();
		for (int k = 2; k < 18; k += 4) then(x, k, () -> { for (int i = 0; i < n; i++) { double a = a0 + i * Math.PI * 2 / n; for (double r = 1.5; r < 11; r += .5) dust(lv, x.col, 1f, c.add(Math.cos(a) * r, .12, Math.sin(a) * r), 1, .02); } });
		then(x, 18, () -> { for (int i = 0; i < n; i++) { Display.ItemDisplay d = put(lv, x, c.add(0, 1.0, 0), "beam", .01f, 0); l.add(d); } snd(lv, c, "blast", 1.2, 1.8); }); Map<LivingEntity, Integer> had = new HashMap<>();
		for (int k = 19; k < 18 + long_; k++) { int q = k; then(x, k, () -> { double turn = a0 + way * Math.pow((q - 18) / (double) long_, 1.2) * Math.PI * (x.raging ? 2.6 : 1.9); for (int i = 0; i < l.size(); i++) { double a = turn + i * Math.PI * 2 / n; Vec3 v = new Vec3(Math.cos(a), 0, Math.sin(a)); Display.ItemDisplay d = l.get(i); d.setPos(h.getX(), h.getY() + .9, h.getZ()); DisplayAccess e = (DisplayAccess) d; float len = 11; Vector3f mid = new Vector3f((float) v.x * len / 2, 0, (float) v.z * len / 2); e.bm$setTransformation(new Transformation(mid, new Quaternionf().rotationTo(new Vector3f(0, 1, 0), new Vector3f((float) v.x, 0, (float) v.z)), new Vector3f(.55f, len, .55f), new Quaternionf())); e.bm$setInterpolation(2); e.bm$setInterpolationDelay(0);
				if (q % 2 == 0) { dust(lv, x.col, 1.6f, h.position().add(v.scale(11)).add(0, .9, 0), 3, .2); for (LivingEntity w : near(lv, h.position(), 11)) { Vec3 r = w.position().subtract(h.position()).multiply(1, 0, 1); double along = r.dot(v), off = r.subtract(v.scale(along)).length(); if (along > .6 && off < .55 + w.getBbWidth() * .4 && w.getY() < h.getY() + 1.1 && w.getY() + w.getBbHeight() > h.getY() + .6 && Life.now - had.getOrDefault(w, -100) > 14) { had.put(w, Life.now); harm(lv, x, w, 9); push(w, h.position(), .25, .3); } } } } if (q % 12 == 0) snd(lv, h.position(), "bolt", 1, .5); }); }
		then(x, 18 + long_, () -> { for (Display d : l) d.discard(); x.rig.set("", .2f); }); for (int k = 0; k < 7; k++) { int q = k; then(x, 19 + long_ + k, () -> x.lift = Math.max(0, 1.5 - q * .25)); }
	}
	/** THE SPLICER's: five of whatever's in the tank, thrown high; and nobody should be where they come down, then or for a bit */
	private static void pods(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; int n = x.raging ? 7 : 5; x.busy = Life.now + 20 + n * 8 + 14; for (int i = 0; i < n; i++) { int q = i; then(x, 8 + i * 8, () -> { if (!t.isAlive()) return; x.rig.set(q % 2 == 0 ? "throw" : "wind3", .5f); face(h, t.position()); Vec3 g = floor(lv, q == 0 ? t.position() : t.position().add((Rooms.rnd(100) - 50) / 13.0, 0, (Rooms.rnd(100) - 50) / 13.0)), a = x.rig.at("farml"); Display.ItemDisplay d = put(lv, x, a, "pod", .7f, 0); snd(lv, a, "cut", 1, .5); mark(lv, x, g, 2.1, 22); for (int k = 1; k <= 22; k++) { int u = k; Duo.later(k, () -> { if (d.isRemoved()) return; double w = u / 22.0; Vec3 b = a.lerp(g, w).add(0, Math.sin(w * Math.PI) * 6, 0); d.setPos(b.x, b.y, b.z); Shadows.turn(d, .7f, new Quaternionf().rotateX(u * .4f).rotateY(u * .3f)); dust(lv, x.col, 1.2f, b, 1, .1); }); }
			Duo.later(23, () -> { d.discard(); if (!ALL.contains(x)) return; snd(lv, g, "blast", 1, 1.5); for (LivingEntity e : near(lv, g, 2.1)) { harm(lv, x, e, 10); push(e, g, .3, .35); } for (int i2 = 0; i2 < 4; i2++) { double r = i2 * 1.571; Duel.rise(lv, floor(lv, g.add(Math.cos(r) * 1.1, 0, Math.sin(r) * 1.1)), x.m(i2 % 2 == 0 ? "ooze" : "blaze"), .9f, 70); } for (int k = 10; k < 76; k += 14) Duo.later(k, () -> { if (!ALL.contains(x)) return; Shadows.ring(lv, g, 1.9, x.col, 1.1f); for (LivingEntity e : near(lv, g, 1.9)) if (e.getY() < g.y + 1) { harm(lv, x, e, 3); e.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 30, 1, false, false)); } }); }); }); }
	}
	/** the owner: "They love to toy": up you go, and it looks at you, and then it's bored */
	private static void toy(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; x.busy = Life.now + 72; Vec3 g = floor(lv, t.position()); mark(lv, x, g, 1.9, 20); x.rig.set("grab", .2f); snd(lv, g, "grab", 1.4, 1);
		then(x, 21, () -> { if (!t.isAlive() || t.position().multiply(1, 0, 1).distanceTo(g.multiply(1, 0, 1)) > 2.1) { x.busy = Life.now + 12; snd(lv, h.position(), "chitter", 1.2, .9); return; } snd(lv, g, "laugh", 1.6, 1); if (t instanceof ServerPlayer p) p.sendOverlayMessage(Component.literal(new String[] { "\"How light. How loud.\"", "\"Hold still. I'm looking.\"", "\"This one has a favorite. I can taste it.\"", "\"Run, after. It's better when you run.\"" }[Rooms.rnd(4)]).withColor(x.col).withStyle(z -> z.withItalic(true)));
			for (int k = 0; k < 32; k++) { int q = k; then(x, k, () -> { if (!t.isAlive()) return; face(h, t.position()); Vec3 to = h.position().add(t.position().subtract(h.position()).multiply(1, 0, 1).normalize().scale(4.2)).add(Math.sin(q * .5) * .8, 2.6 + Math.sin(q * .3) * .4, Math.cos(q * .5) * .8), v = to.subtract(t.position()).scale(.3); t.setDeltaMovement(v.length() > .9 ? v.normalize().scale(.9) : v); t.syncVelocity = true; t.resetFallDistance(); for (int i = 0; i < 3; i++) { double a = q * .5 + i * 2.094; dust(lv, x.col, 1.1f, t.position().add(Math.cos(a) * .8, t.getBbHeight() * .5, Math.sin(a) * .8), 1, 0); } }); }
			then(x, 33, () -> { x.rig.set("hit2", .7f); Vec3 v = t.position().subtract(h.position()).multiply(1, 0, 1).normalize(); harm(lv, x, t, 8); t.setDeltaMovement(v.x * 1.5, .35, v.z * 1.5); t.syncVelocity = true; snd(lv, t.position(), "cut", 1.6, .6); }); });
	}
	private static void laugh(ServerLevel lv, El x) { x.busy = Life.now + 40; x.rig.set("taunt", .2f); snd(lv, x.host.position(), "laugh", 2, .9 + Rooms.rnd(20) / 100.0); then(x, 34, () -> x.rig.set("", .2f)); }
	/**
	 * The owner: "Elite Vorn are familiar with war machines like Axiom and his Mega Variant... they have ways of dealing with them... but Mega Axiom is still ready for a fight and isn't easily defeated."
	 * A limpet: it's lobbed, it sticks, and whatever it's stuck to stops. Axiom's stopped dead for a couple of seconds, and hasn't a gun that works for a bit after. Mega Axiom's guns stutter; and then he burns it off, all at once, with whoever threw it stood in front of him.
	 */
	private static void limpet(ServerLevel lv, El x) {
		TamableAnimal f = axiom(x); if (f == null) { x.busy = Life.now + 4; return; } Mob h = x.host; x.busy = Life.now + 40; face(h, f.position()); x.rig.set("throw", .4f); snd(lv, h.position(), "chitter", 1.4, 1.3);
		then(x, 10, () -> { Vec3 a = x.rig.at("farml"); Display.ItemDisplay d = put(lv, x, a, "pod", .6f, 0); x.held.remove(d); snd(lv, a, "cut", 1.2, .5); for (int k = 1; k <= 14; k++) { int q = k; Duo.later(k, () -> { double u = q / 14.0; Vec3 b = a.lerp(f.position().add(0, f.getBbHeight() * .7, 0), u).add(0, Math.sin(u * Math.PI) * 3, 0); d.setPos(b.x, b.y, b.z); Shadows.turn(d, .6f, new Quaternionf().rotateX(q * .5f)); dust(lv, x.col, 1.2f, b, 2, .1); }); }
			Duo.later(15, () -> {
				if (f.isRemoved() || !f.isAlive() || !ALL.contains(x)) { d.discard(); return; } boolean mega = Grip.mega(f) || Grip.fire(f); int n = mega ? 44 : 60; Axiom.jam(f, mega ? 12 : n, n + (mega ? 20 : 80)); snd(lv, f.position(), "charge", 1.6, 1.4); harm(lv, x, f, mega ? 13 : 8); tell(x, Grip.fire(f) ? "It's slapped an EMP limpet onto Wraithfire Axiom!" : mega ? "It's put a limpet on Mega Axiom!" : "Axiom's systems are down!", x.col); if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, mega ? "FOREIGN DEVICE. HOW DARE YOU." : "SYSTEMS: OFF. LEGS: OFF. OPINIONS: STILL ON.", Chatter.Kind.URGENT);
				for (int k = 0; k < n; k += 2) Duo.later(k, () -> { if (f.isRemoved()) return; Vec3 b = f.position().add(0, f.getBbHeight() * .7, 0); d.setPos(b.x, b.y, b.z); lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, b.x, b.y, b.z, 5, f.getBbWidth() * .4, .5, f.getBbWidth() * .4, .2); });
				Duo.later(n, () -> { d.discard(); if (f.isRemoved() || !f.isAlive()) return; Vec3 c = f.position(); if (!mega) { snd(lv, c, "step", 1, 1.6); return; } Life.gesture(f, "ax_rear", 30, h.getId()); Shadows.snd(lv, c, "parry", 2, .7); snd(lv, c, "blast", 2, 1.2); for (int i = 1; i <= 8; i++) { int q = i; Duo.later(i, () -> Shadows.ring(lv, c, q, 0x5AE0FF, 2f)); } tell(x, "Mega Axiom burns it off!", 0x5AE0FF); if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, "OVERRIDE COMPLETE. MY TURN.", Chatter.Kind.URGENT);
					if (ALL.contains(x) && x.dying == 0 && (x.rageAt == 0 || x.raging) && h.distanceTo(f) < 16) { stop(x); h.setHealth(Math.max(1, h.getHealth() - h.getMaxHealth() * .04f)); x.hide.skip(h); x.rig.set("kneel", .4f); x.busy = Life.now + 50; x.rest = x.busy; x.lunge = x.busy + 20; int s = x.seq; Duo.later(44, () -> { if (x.seq == s && x.dying == 0) x.rig.set("", .15f); }); } });
			}); });
	}
	private static TamableAnimal axiom(El x) { for (var f : x.host.level().getEntitiesOfClass(TamableAnimal.class, x.host.getBoundingBox().inflate(22), e -> e.isAlive() && !e.isOrderedToSit() && Followers.isPackFollower(e))) if ("axiom".equals(Crewed.key(f))) return f; return null; }
	private static void tell(El x, String s, int col) { if (!x.p.isRemoved()) x.p.sendOverlayMessage(Component.literal(s).withColor(col)); }
	/** (enraged) everything it's got, in a spiral: through the gaps, or behind something */
	private static void swarm(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; int n = 16; x.busy = Life.now + 24 + n * 4 + 26; x.rig.set("roar", .3f); snd(lv, h.position(), "charge", 2.2, 1.5); shock(lv, x, h.position(), 5); double a0 = Rooms.rnd(628) / 100.0; for (int i = 0; i < n; i++) { int q = i; then(x, 20 + i * 4, () -> { Vec3 o = h.position().add(0, 1.3, 0); int arms = 4; for (int j = 0; j < arms; j++) { double a = a0 + q * .29 + j * Math.PI * 2 / arms; bolt(lv, x, o.add(Math.cos(a) * 1.2, 0, Math.sin(a) * 1.2), new Vec3(Math.cos(a), -.02, Math.sin(a)), 7, .85); } if (q % 4 == 3 && t.isAlive()) { Vec3 b = x.rig.at("head"); bolt(lv, x, b, at(t, .2, 5).subtract(b).normalize(), 8, 1.6); } }); }
		then(x, 22 + n * 4, () -> x.rig.set("kneel", .2f));
	}
	/** (enraged; the owner: "Elite vorn don't have tentacles. So they can use a gravity hold") a well: the ground's marked, everything near it leans in, and in; and then it lets go of all of it at once, upward */
	private static void lash(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; x.busy = Life.now + 58; x.rig.set("throw", .2f); Vec3 g = floor(lv, t.position()); snd(lv, g, "charge", 2, .6); mark(lv, x, g, 4.2, 44); Display.ItemDisplay a = put(lv, x, g.add(0, 1.6, 0), "orb", .1f, 0);
		for (int k = 0; k < 44; k++) { int q = k; then(x, k, () -> { if (!a.isRemoved()) Shadows.turn(a, .3f + q * .034f, new Quaternionf().rotateY(q * .3f).rotateX(q * .17f)); for (int i = 0; i < 3; i++) { double w = q * .33 + i * 2.094, r = 5 * (1 - (q % 11) / 11.0) + .2; dust(lv, x.col, 1.5f, g.add(Math.cos(w) * r, .3 + (5 - r) * .25, Math.sin(w) * r), 1, 0); } if (q > 8) for (LivingEntity e : near(lv, g, 8)) { Vec3 v = g.subtract(e.position()).multiply(1, 0, 1); double d = v.length(); if (d < .7) continue; v = v.scale(.045 * (e instanceof ServerPlayer ? 1 : 1.5) / d); e.setDeltaMovement(e.getDeltaMovement().add(v.x, 0, v.z)); if (e instanceof ServerPlayer) e.syncVelocity = true; } }); }
		then(x, 44, () -> { a.discard(); snd(lv, g, "blast", 2.2, .8); lv.sendParticles(ParticleTypes.EXPLOSION, g.x, g.y + .8, g.z, 5, 1, .3, 1, 0); shock(lv, x, g, 5); for (LivingEntity e : near(lv, g, 4.2)) { harm(lv, x, e, 15); push(e, g, .5, .85); if (e instanceof TamableAnimal && x.p != null) for (Life.S st : Life.crew(x.p)) if (st.f == e) Thrones.flat(st, 34, "dead"); } x.rig.set("", .16f); });
	}
	/** (enraged) the ship's guns, walking across the ground at you, whatever else is going on */
	private static void guns(ServerLevel lv, El x) {
		LivingEntity t = x.prey; if (t == null || !lv.canSeeSky(t.blockPosition().above())) return; DuelAmbience.pulseVorn(lv, x.host, x.p, x.col, x.raging); double a = Rooms.rnd(628) / 100.0; Vec3 v = new Vec3(Math.cos(a), 0, Math.sin(a)), c = t.position(); snd(lv, c, "drop", 1, 1.8); for (int i = -3; i <= 3; i++) { Vec3 g = floor(lv, c.add(v.scale(i * 2.7))); int w = 14 + (i + 3) * 6; Duo.later((i + 3) * 6, () -> { if (ALL.contains(x)) mark(lv, x, g, 1.7, 14); }); Duo.later(w, () -> { if (!ALL.contains(x) || x.dying > 0) return; Display.ItemDisplay d = Shadows.show(lv, g, x.m("beam"), .01f, 0); ((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15)); column(d, 1.5f, 3f, 1); Duo.later(4, () -> column(d, .02f, 3f, 5)); Duo.later(11, d::discard); snd(lv, g, "blast", .9, 1.7); AxiomFight.dust(lv, g, 1.2, 14); for (LivingEntity e : near(lv, g, 1.7)) { harm(lv, x, e, 11); push(e, g, .4, .4); } }); }
	}
	/** whoever the mire's got: it walks over, and it doesn't miss */
	private static void execute(ServerLevel lv, El x, LivingEntity t) {
		Mob h = x.host; x.busy = Life.now + 60; snd(lv, h.position(), "laugh", 1.6, .8); for (int k = 0; k < 40; k++) then(x, k, () -> { if (!t.isAlive()) return; Vec3 v = t.position().subtract(h.position()).multiply(1, 0, 1); double d = v.length(); if (d > 2.8) { h.move(MoverType.SELF, v.scale(Math.min(.55, d - 2.6) / d).add(0, -.1, 0)); h.needsSync = true; } face(h, t.position()); }); then(x, 24, () -> x.rig.set("wind3", .2f)); then(x, 43, () -> x.rig.set("hit3", .85f)); then(x, 44, () -> { arc(lv, x, 1.45f, 2.2f); if (x.snare != null) x.snare.blow(lv, h); }); then(x, 56, () -> x.rig.set("", .2f));
	}
	/** (/bmcompanion town flayer ...) */
	/** 8.2q: /bmcompanion town flayer|voice|splicer spawns ~17 blocks away (outside the 15-block countdown zone) in idle mode so you can initiate normally. */
	static boolean now(ServerPlayer p, String k) { return !on(p) && rise(p, k, false, true); }
	static boolean turn(ServerPlayer p) { for (El x : ALL) if (x.p == p && Life.now - x.born > COMES && x.dying == 0 && x.rageAt == 0) { x.host.setHealth(x.host.getMaxHealth() * .5f); x.hide.skip(x.host); worse(x); return true; } return false; }
	static boolean force(ServerPlayer p, int k) { for (El x : ALL) if (x.p == p && x.dying == 0) { x.verse.clear(); x.verse.add(k); x.second = 2; x.rest = 0; return true; } return false; }
}
