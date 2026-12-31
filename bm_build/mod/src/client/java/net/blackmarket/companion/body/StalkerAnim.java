package net.blackmarket.companion.body;

import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.Map;

/**
 * 8.0e: 60 FPS procedural hierarchical skeleton animator for the Dread Night Stalker (bm.stalker).
 *
 * Solves all 10 rig parts (body, head, armr, forer, arml, forel, legr, shinr, legl, shinl) from a single
 * forward-kinematic chain every render frame so the torso, head, arms, and legs can NEVER disconnect during
 * turns, speed changes, stand-to-crawl transitions, lunges, or ground emergence.
 *
 * Reads synced CustomData {stk: role (1..10), stkh: hostEntityId, stkb: emergeStartTick, stks: stateCode}
 * stamped by DreadStalker.syncParts on the server. Never touches the tamed Wolf Stalker follower.
 */
public final class StalkerAnim {
	private StalkerAnim() {}

	private static final float D = (float) Math.PI / 180f;
	private static final float SD = 1.2f;
	private static final float U = SD / 16f;
	private static final float EMERGE_TICKS = 34f;

	// Role IDs matching DreadStalker.ROLE_TAGS
	public static final int R_BODY  = 1;
	public static final int R_HEAD  = 2;
	public static final int R_ARMR  = 3;
	public static final int R_FORER = 4;
	public static final int R_ARML  = 5;
	public static final int R_FOREL = 6;
	public static final int R_LEGR  = 7;
	public static final int R_SHINR = 8;
	public static final int R_LEGL  = 9;
	public static final int R_SHINL = 10;

	// Exact display-frame pivots D(x, y, z) = (-x, y, -z) from stalker_art.py
	private static final Vector3f P_BODY  = new Vector3f( 0.0f, 20.0f,  0.0f);
	private static final Vector3f P_HEAD  = new Vector3f( 0.0f, 36.0f, -0.6f);
	private static final Vector3f P_ARMR  = new Vector3f(-4.6f, 31.0f,  0.0f);
	private static final Vector3f P_FORER = new Vector3f(-5.0f, 19.6f,  0.0f);
	private static final Vector3f P_ARML  = new Vector3f( 4.6f, 31.0f,  0.0f);
	private static final Vector3f P_FOREL = new Vector3f( 5.0f, 19.6f,  0.0f);
	private static final Vector3f P_LEGR  = new Vector3f(-1.5f, 20.0f,  0.0f);
	private static final Vector3f P_SHINR = new Vector3f(-1.5f, 11.0f,  0.0f);
	private static final Vector3f P_LEGL  = new Vector3f( 1.5f, 20.0f,  0.0f);
	private static final Vector3f P_SHINL = new Vector3f( 1.5f, 11.0f,  0.0f);

	// Relative joint offsets in display frame
	private static final Vector3f D_HEAD  = new Vector3f(P_HEAD).sub(P_BODY);
	private static final Vector3f D_ARMR  = new Vector3f(P_ARMR).sub(P_BODY);
	private static final Vector3f D_FORER = new Vector3f(P_FORER).sub(P_ARMR);
	private static final Vector3f D_ARML  = new Vector3f(P_ARML).sub(P_BODY);
	private static final Vector3f D_FOREL = new Vector3f(P_FOREL).sub(P_ARML);
	private static final Vector3f D_SHINR = new Vector3f(P_SHINR).sub(P_LEGR);
	private static final Vector3f D_SHINL = new Vector3f(P_SHINL).sub(P_LEGL);

	private static final class St {
		float frameKey = -1f, lastNow = -1000f;
		double px, pz;
		boolean init;
		float speed, phase, crawlBlend, lungeBlend;
		final Transformation[] out = new Transformation[11];
	}

	private static final Map<Integer, St> STATES = new HashMap<>();

	public static Display.RenderState wrap(Display d, Display.RenderState rs) {
		if (rs == null || !(d instanceof Display.ItemDisplay id)) return rs;
		ItemStack st = ((ItemDisplayAccess) id).bm$item();
		if (st == null || st.isEmpty()) return rs;
		CustomData cd = st.get(DataComponents.CUSTOM_DATA);
		if (cd == null) return rs;
		var tag = cd.copyTag();
		int role = tag.getIntOr("stk", 0);
		if (role < R_BODY || role > R_SHINL) return rs;
		int hostId = tag.getIntOr("stkh", 0);
		int emergeStart = tag.getIntOr("stkb", -1);
		int stateCode = tag.getIntOr("stks", 0);
		if (hostId <= 0) return rs;

		var inner = rs.transformation();
		return new Display.RenderState(p -> {
			Transformation was = inner.get(p);
			try {
				Minecraft mc = Minecraft.getInstance();
				if (mc.level == null) return was;
				if (!(mc.level.getEntity(hostId) instanceof LivingEntity host) || host.isRemoved()) return was;
				float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
				float now = (mc.level.getGameTime() % 100000L) + pt;
				if (STATES.size() > 64) STATES.clear();
				St s = STATES.computeIfAbsent(hostId, k -> new St());
				if (s.frameKey != now) {
					s.frameKey = now;
					solveFrame(host, s, now, mc.level.getGameTime() + pt, pt, emergeStart, stateCode);
				}
				Transformation got = s.out[role];
				return got != null ? got : was;
			} catch (Exception ex) {
				return was;
			}
		}, rs.billboardConstraints(), rs.brightnessOverride(), rs.shadowRadius(), rs.shadowStrength(), rs.glowColorOverride());
	}

	private static Quaternionf limb(float sx, float fwd, float out, float turn) {
		return new Quaternionf().rotateY(turn * sx * D).rotateX(-fwd * D).rotateZ(-out * sx * D);
	}

	private static float mix(float a, float b, float t) { return a + (b - a) * t; }
	private static float clamp(float v, float a, float b) { return Math.max(a, Math.min(b, v)); }
	private static float smoothstep(float t) { t = clamp(t, 0f, 1f); return t * t * (3f - 2f * t); }

	private static void solveFrame(LivingEntity host, St s, float now, double worldTime, float pt, int emergeStart, int stateCode) {
		Vec3 hp = host.getPosition(pt);
		float dt = (now - s.lastNow) / 20f;
		boolean fresh = !s.init || dt < 0f || dt > 0.5f;
		s.lastNow = now;
		if (fresh) {
			s.init = true;
			s.px = hp.x;
			s.pz = hp.z;
			s.speed = 0f;
			dt = 0f;
		}
		if (dt > 0f) {
			double dx = hp.x - s.px, dz = hp.z - s.pz;
			double dist = Math.sqrt(dx * dx + dz * dz);
			if (dist > 2.5) dist = 0.0; // teleport/blink — don't spike gait
			float instSpeed = (float) Math.min(12.0, dist / dt);
			s.speed += (instSpeed - s.speed) * Math.min(1f, dt * 10f);
			// Advance stride phase strictly by actual ground covered (1.55 blocks per full crawl cycle)
			s.phase = (s.phase + (float) (dist / 1.55)) % 1.0f;
			s.px = hp.x;
			s.pz = hp.z;
		}

		// Emergence factor: 0.0 = just breaking out of ground, 1.0 = fully risen
		float emerge = 1f;
		if (emergeStart >= 0) {
			float age = (float) (worldTime - emergeStart);
			if (age >= 0f && age < EMERGE_TICKS) emerge = smoothstep(age / EMERGE_TICKS);
		}
		float scale = SD * mix(0.42f, 1.0f, emerge);

		// Determine target crawl / lunge blends
		boolean isScream = stateCode == 3;
		boolean isRend   = stateCode == 4;
		boolean isCoil   = stateCode == 5;
		boolean isLunge  = stateCode == 6 || (!host.onGround() && host.getDeltaMovement().y > 0.08 && emerge >= 0.99f);

		float wantCrawl = (emerge >= 0.95f && !isScream && !isRend) ? smoothstep((s.speed - 0.35f) / 1.4f) : 0f;
		if (isCoil) wantCrawl = 1f;
		s.crawlBlend += (wantCrawl - s.crawlBlend) * (dt == 0f ? 1f : Math.min(1f, dt * 8f));
		s.lungeBlend += ((isLunge ? 1f : 0f) - s.lungeBlend) * (dt == 0f ? 1f : Math.min(1f, dt * 12f));

		float c = s.crawlBlend;
		float sp = smoothstep((s.speed - 3.5f) / 3.0f); // 0 = stalk crawl, 1 = flat-out sprint skitter
		float t = now / 20f; // seconds

		// ---- 1. STANDING IDLE JOINT ANGLES (tall, swaying, eerie head cock)
		float breath = Mth.sin(t * 2.1f);
		float twitch = Mth.sin(t * 0.9f) * 10f + (Mth.sin(t * 5.7f) > 0.94f ? 18f : 0f);

		float offY_s   = -0.2f * breath;
		float bodyX_s  = 8f + 2f * breath;
		float bodyY_s  = 0f;
		float bodyZ_s  = 2.5f * Mth.sin(t * 1.05f);
		float headX_s  = -22f - 4f * breath;
		float headZ_s  = twitch;
		float armRF_s  = 4f + 3f * breath, armRO_s = 7f, foreRF_s = 12f;
		float armLF_s  = 6f - 3f * breath, armLO_s = 7f, foreLF_s = 14f;
		float legRF_s  = -3f, legRO_s = 3f, shinRF_s = 0f;
		float legLF_s  = -3f, legLO_s = 3f, shinLF_s = 0f;

		// ---- 2. PREDATORY QUADRUPEED CRAWL / SPRINT ANGLES
		// Uneven 4-beat creepy skitter phases: right arm, left leg, left arm, right leg
		float phAR = (s.phase + 0.00f) % 1f;
		float phLL = (s.phase + 0.36f) % 1f;
		float phAL = (s.phase + 0.50f) % 1f;
		float phRL = (s.phase + 0.86f) % 1f;

		// Each limb: swing forward fast (lift), plant & pull smoothly back (stance)
		float swAR = gaitSwing(phAR), lfAR = gaitLift(phAR);
		float swAL = gaitSwing(phAL), lfAL = gaitLift(phAL);
		float swRL = gaitSwing(phRL), lfRL = gaitLift(phRL);
		float swLL = gaitSwing(phLL), lfLL = gaitLift(phLL);

		float amp = mix(0.85f, 1.15f, sp);
		float bob = 0.65f * (lfAR + lfAL + lfRL + lfLL) * 0.5f;
		float roll = (lfAR + lfRL - lfAL - lfLL) * mix(4.5f, 7.0f, sp);
		float yawTw = (swAR - swAL) * mix(5.0f, 8.0f, sp);

		float offY_c   = mix(-8.4f, -8.8f, sp) + bob;
		float bodyX_c  = mix(76f, 81f, sp) - 3.0f * (lfAR + lfAL);
		float bodyY_c  = yawTw;
		float bodyZ_c  = roll;
		float headX_c  = -bodyX_c + 10f; // keeps glowing red eyes & gaping maw locked straight ahead on the player!
		float headZ_c  = -0.6f * roll + 8f * Mth.sin(t * 2.7f);

		// Forelimbs: elbows tucked back-outward, forearms reaching far forward to claw the ground and haul body forward
		float armRF_c  = 34f + 24f * amp * swAR + 12f * lfAR;
		float armRO_c  = 16f + 8f * lfAR;
		float foreRF_c = 86f - 28f * amp * swAR + 18f * lfAR;

		float armLF_c  = 34f + 24f * amp * swAL + 12f * lfAL;
		float armLO_c  = 16f + 8f * lfAL;
		float foreLF_c = 86f - 28f * amp * swAL + 18f * lfAL;

		// Hind legs: crouched predatory haunches, knees driving forward under belly & kicking back
		float legRF_c  = 42f + 26f * amp * swRL + 14f * lfRL;
		float legRO_c  = 10f + 4f * lfRL;
		float shinRF_c = -96f - 22f * lfRL + 18f * swRL;

		float legLF_c  = 42f + 26f * amp * swLL + 14f * lfLL;
		float legLO_c  = 10f + 4f * lfLL;
		float shinLF_c = -96f - 22f * lfLL + 18f * swLL;

		// Blend stand <-> crawl cleanly in JOINT SPACE (before FK, so torso & limbs NEVER disconnect!)
		float offY   = mix(offY_s, offY_c, c);
		float bodyX  = mix(bodyX_s, bodyX_c, c);
		float bodyY  = mix(bodyY_s, bodyY_c, c);
		float bodyZ  = mix(bodyZ_s, bodyZ_c, c);
		float headX  = mix(headX_s, headX_c, c);
		float headZ  = mix(headZ_s, headZ_c, c);
		float armRF  = mix(armRF_s, armRF_c, c), armRO = mix(armRO_s, armRO_c, c), foreRF = mix(foreRF_s, foreRF_c, c);
		float armLF  = mix(armLF_s, armLF_c, c), armLO = mix(armLO_s, armLO_c, c), foreLF = mix(foreLF_s, foreLF_c, c);
		float legRF  = mix(legRF_s, legRF_c, c), legRO = mix(legRO_s, legRO_c, c), shinRF = mix(shinRF_s, shinRF_c, c);
		float legLF  = mix(legLF_s, legLF_c, c), legLO = mix(legLO_s, legLO_c, c), shinLF = mix(shinLF_s, shinLF_c, c);

		// ---- 3. SPECIAL STATE OVERLAYS (coiling, lunging, rending, screaming, emerging)
		if (isCoil) {
			float tremble = Mth.sin(now * 2.4f) * 3.5f;
			offY = -10.0f; bodyX = 72f; bodyZ = tremble; headX = -52f; headZ = 24f + tremble * 1.5f;
			armRF = 52f; armRO = 24f; foreRF = 105f;
			armLF = 54f; armLO = 24f; foreLF = 105f;
			legRF = 66f; shinRF = -128f; legLF = 64f; shinLF = -128f;
		}
		if (s.lungeBlend > 0.01f) {
			float lb = s.lungeBlend;
			offY = mix(offY, -4.5f, lb);
			bodyX = mix(bodyX, 66f, lb);
			headX = mix(headX, -52f, lb);
			armRF = mix(armRF, 145f, lb); armRO = mix(armRO, 22f, lb); foreRF = mix(foreRF, 18f, lb);
			armLF = mix(armLF, 142f, lb); armLO = mix(armLO, 22f, lb); foreLF = mix(foreLF, 18f, lb);
			legRF = mix(legRF, -18f, lb); shinRF = mix(shinRF, -28f, lb);
			legLF = mix(legLF, -14f, lb); shinLF = mix(shinLF, -28f, lb);
		}
		if (isRend) {
			float rSw = Mth.sin(now * 0.9f);
			bodyX = 24f; bodyY = 18f * rSw; headX = -24f;
			armRF = 120f - 70f * rSw; armRO = 24f; foreRF = 30f;
			armLF = 40f + 40f * rSw;  armLO = 22f; foreLF = 35f;
		} else if (isScream) {
			bodyX = -8f; headX = -58f; headZ = Mth.sin(now * 2.2f) * 6f;
			armRF = 36f; armRO = 78f; foreRF = 42f;
			armLF = 36f; armLO = 78f; foreLF = 42f;
		}
		if (emerge < 0.99f) {
			// Clawing its way out of the dark earth!
			float em = 1f - emerge;
			bodyX  = mix(bodyX, 34f, em);
			headX  = mix(headX, -38f, em);
			headZ  = mix(headZ, 18f * Mth.sin(em * 5f), em);
			armRF  = mix(armRF, 142f, em); armRO = mix(armRO, 22f, em); foreRF = mix(foreRF, 35f, em);
			armLF  = mix(armLF, 134f, em); armLO = mix(armLO, 22f, em); foreLF = mix(foreLF, 42f, em);
			legRF  = mix(legRF, 22f, em);  shinRF = mix(shinRF, -35f, em);
			legLF  = mix(legLF, 18f, em);  shinLF = mix(shinLF, -35f, em);
		}

		// ---- 4. FORWARD KINEMATICS (every child strictly anchored to its parent joint!)
		Vector3f off = new Vector3f(0f, offY, 0f);

		Quaternionf qBody = new Quaternionf().rotateY(bodyY * D).rotateX(bodyX * D).rotateZ(bodyZ * D);
		Vector3f wBody = new Vector3f(P_BODY).add(off);

		Quaternionf qHead = new Quaternionf(qBody).mul(new Quaternionf().rotateX(headX * D).rotateZ(headZ * D));
		Vector3f wHead = new Vector3f(wBody).add(qBody.transform(new Vector3f(D_HEAD)));

		Quaternionf qArmR = new Quaternionf(qBody).mul(limb(1f, armRF, armRO, 0f));
		Vector3f wArmR = new Vector3f(wBody).add(qBody.transform(new Vector3f(D_ARMR)));
		Quaternionf qForeR = new Quaternionf(qArmR).mul(limb(1f, foreRF, 0f, 0f));
		Vector3f wForeR = new Vector3f(wArmR).add(qArmR.transform(new Vector3f(D_FORER)));

		Quaternionf qArmL = new Quaternionf(qBody).mul(limb(-1f, armLF, armLO, 0f));
		Vector3f wArmL = new Vector3f(wBody).add(qBody.transform(new Vector3f(D_ARML)));
		Quaternionf qForeL = new Quaternionf(qArmL).mul(limb(-1f, foreLF, 0f, 0f));
		Vector3f wForeL = new Vector3f(wArmL).add(qArmL.transform(new Vector3f(D_FOREL)));

		Quaternionf qLegR = limb(1f, legRF, legRO, 0f);
		Vector3f wLegR = new Vector3f(P_LEGR).add(off);
		Quaternionf qShinR = new Quaternionf(qLegR).mul(limb(1f, shinRF, 0f, 0f));
		Vector3f wShinR = new Vector3f(wLegR).add(qLegR.transform(new Vector3f(D_SHINR)));

		Quaternionf qLegL = limb(-1f, legLF, legLO, 0f);
		Vector3f wLegL = new Vector3f(P_LEGL).add(off);
		Quaternionf qShinL = new Quaternionf(qLegL).mul(limb(-1f, shinLF, 0f, 0f));
		Vector3f wShinL = new Vector3f(wLegL).add(qLegL.transform(new Vector3f(D_SHINL)));

		Vector3f sc = new Vector3f(scale, scale, scale);
		Quaternionf id = new Quaternionf();
		s.out[R_BODY]  = new Transformation(wBody.mul(U),  qBody,  sc, id);
		s.out[R_HEAD]  = new Transformation(wHead.mul(U),  qHead,  sc, id);
		s.out[R_ARMR]  = new Transformation(wArmR.mul(U),  qArmR,  sc, id);
		s.out[R_FORER] = new Transformation(wForeR.mul(U), qForeR, sc, id);
		s.out[R_ARML]  = new Transformation(wArmL.mul(U),  qArmL,  sc, id);
		s.out[R_FOREL] = new Transformation(wForeL.mul(U), qForeL, sc, id);
		s.out[R_LEGR]  = new Transformation(wLegR.mul(U),  qLegR,  sc, id);
		s.out[R_SHINR] = new Transformation(wShinR.mul(U), qShinR, sc, id);
		s.out[R_LEGL]  = new Transformation(wLegL.mul(U),  qLegL,  sc, id);
		s.out[R_SHINL] = new Transformation(wShinL.mul(U), qShinL, sc, id);
	}

	/** -1 (fully back) .. +1 (fully forward): stance pulls back smoothly for 62% of cycle, swing snaps forward in 38% */
	private static float gaitSwing(float u) {
		float duty = 0.62f;
		if (u < duty) return 1f - 2f * (u / duty);
		float v = (u - duty) / (1f - duty);
		float snap = 1f - (float) Math.pow(1f - v, 2.2);
		return -1f + 2f * snap;
	}

	/** 0 during stance, smooth arc 0..1..0 during swing */
	private static float gaitLift(float u) {
		float duty = 0.62f;
		if (u < duty) return 0f;
		float v = (u - duty) / (1f - duty);
		return Mth.sin((float) Math.PI * v);
	}
}
