package net.blackmarket.companion.life;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 3.4a: SPEECH BUBBLES AND VOICES. A follower's line types out in a bubble over its head (its colour round the edge; a doing,
 * in brackets, in grey italics), with its voice as it types - a blip a letter or two (a talker), or its call once (an animal:
 * Bender's woof, Nia's mew). Behind a wall the bubble shows faintly; far off it fades. Each is its own setting (Follower Life:
 * Speech bubbles, Voice blips), and lines can go in chat as well, or instead. What it carries home on a fetch shows by its head.
 */
public final class Bubbles {
	private Bubbles() {}

	static final class Line {
		final int host, col; final String key, name, text; final long at; int typed; long lastBlip;
		Line(int host, String key, String name, int col, String text) { this.host = host; this.key = key; this.name = name; this.col = col; this.text = text; this.at = System.currentTimeMillis(); }
		long life() { return (long) (text.length() / CPS * 1000) + 2600 + text.length() * 40L; }
	}

	static final float CPS = 38;
	static final Map<Integer, Line> LINES = new HashMap<>();
	static final Map<Integer, String> HOST_KEYS = new HashMap<>();
	private static final Map<Integer, Double> SMOOTH_HEAD_Y = new HashMap<>();
	private static long lastFrameMs = 0L;

	record Note(String text, int col, long at) {}
	static final Map<Integer, Note> NOTES = new HashMap<>();
	static final long NOTE = 2600;

	/** a line said: in its bubble, in chat, over the hotbar - wherever your setting puts them (LifeSettings.where) */
	/** (3.6g: those speaking under their breath, in the Deep Dark) */
	static final java.util.Set<Integer> QUIET = new java.util.HashSet<>();

	public static void say(boolean quiet, int host, String key, String name, int col, String text) {
		if (quiet) QUIET.add(host); else QUIET.remove(host);
		say(host, key, name, col, text);
	}

	/** 6.9, the owner: "Chatter text boxes are still jittering really bad when in flight on Axiom. Maybe have them appear in chat ... only whilst mounted on Axiom": so there's no box, then, and what's said goes in chat */
	static boolean onAxiom(Minecraft mc) { return mc.player != null && mc.player.getVehicle() instanceof Entity v && ClientLife.BODIES.get(v.getId()) instanceof ClientLife.Body b && b.key.equals("axiom"); }
	private static void say(int host, String key, String name, int col, String text) {
		if (text.isBlank()) return;
		String tune = "";
		if (text.startsWith("♪") && text.indexOf('|') > 0) { tune = text.substring(text.indexOf('|') + 1); text = text.substring(0, text.indexOf('|')); }      // (3.6f: a tune asked for)
		LifeSettings.read();
		var mc = Minecraft.getInstance();
		ClientLife.Who w = ClientLife.ROSTER.get(key);
		String n = !name.isEmpty() ? name : w != null ? w.name : key;
		int c = w != null ? w.col : col;
		// (3.6t, the owner: "I also get chat messages for another player sending a follower home": somebody else's follower has its bubble, over its head, and
		//  never your chat or your hotbar)
		boolean yours = mc.level == null || !(mc.level.getEntity(host) instanceof net.minecraft.world.entity.TamableAnimal f) || f.getOwnerReference() == null || mc.player == null
			|| f.getOwnerReference().getUUID().equals(mc.player.getUUID()) || !(f.getOwner() instanceof net.minecraft.world.entity.player.Player);
		if (mc.player != null && yours && (LifeSettings.where.chat || LifeSettings.where.bubbles && onAxiom(mc))) mc.player.sendSystemMessage(ClientLife.chatLine(n, c, text));
		if (mc.player != null && yours && LifeSettings.where == LifeSettings.Where.HOTBAR) mc.player.sendOverlayMessage(ClientLife.chatLine(n, c, text));
		boolean gemEnsemble = text.startsWith("♪") && (tune.startsWith("eg_") || tune.startsWith("ec_") || tune.startsWith("trio_") || tune.startsWith("duo_"));
		// (3.6c + 4.1g + 4.2f: Launch audio even if bubble HUD is OFF, and NEVER let chatter stop an active ensemble song!)
		if (key.equals("emma") && mc.level != null) {
			if (gemEnsemble && LifeSettings.blips && mc.level.getEntity(host) instanceof Entity her) {
				Hums.stop(host);
				Chiptune.start(her, tune, 2);
			} else if (text.startsWith("♪") && LifeSettings.blips && mc.level.getEntity(host) instanceof Entity her && !Chiptune.isPlaying(host)) {
				Hums.start(her, tune);
			} else if (!text.startsWith("♪") && !Chiptune.isPlaying(host)) {
				Hums.stop(host);
			}
		}
		if ((key.equals("gem") || key.equals("chaos")) && mc.level != null) {
			if (text.startsWith("♪") && LifeSettings.blips && mc.level.getEntity(host) instanceof Entity gemEnt) {
				Chiptune.start(gemEnt, tune, key.equals("chaos") ? 1 : 0);
			}
		}
		if (LifeSettings.where == LifeSettings.Where.OFF) return;
		if (!text.startsWith("♪") && Chiptune.isPlaying(host)) return;
		LINES.put(host, new Line(host, key, n, c, text));
		HOST_KEYS.put(host, key);
		if (LifeSettings.blips && w != null && !w.each) blip(mc, host, w);        // (an animal: its call, once)
	}

	/** a small note at its head ("+7 bond") */
	public static void note(int host, String text, int col) { NOTES.put(host, new Note(text, col, System.currentTimeMillis())); }

	/** 4.1g: Stop Emma's humming mid-tune and clear her note bubble when interrupted. */
	public static void stopHum(int host) {
		Hums.stop(host);
		Chiptune.stop(host);
		Line cur = LINES.get(host);
		if (cur != null && cur.text.startsWith("♪")) LINES.remove(host);
	}
	public static void clear() { LINES.clear(); NOTES.clear(); QUIET.clear(); HOST_KEYS.clear(); SMOOTH_HEAD_Y.clear(); Hums.clear(); Chiptune.clear(); }

	static void blip(Minecraft mc, int host, ClientLife.Who w) {
		if (mc.level == null || w.voice.isEmpty()) return;
		Entity e = mc.level.getEntity(host);
		if (e == null) return;
		SoundEvent se = BuiltInRegistries.SOUND_EVENT.getValue(Identifier.parse(w.voice));
		if (se == null) return;
		float p = w.pitch * (1 + (ThreadLocalRandom.current().nextFloat() * 2 - 1) * w.wobble);
		mc.level.playLocalSound(e.getX(), e.getY() + e.getBbHeight(), e.getZ(), se, SoundSource.NEUTRAL, (w.each ? 0.32f : 0.6f) * (QUIET.contains(host) ? 0.3f : 1), p, false);
	}

	/** (FrameMixin) each frame, with or without a HUD (F1): whatever's being played, note by note */
	public static void frame() { var mc = Minecraft.getInstance(); Stage.play(mc); NightMusic.run(mc); BattleMusic.run(mc); if (mc.level == null || mc.player == null) return; Hums.play(mc); Chiptune.play(mc); }
	/** the HUD layer: each bubble at its follower's head */
	public static void draw(GuiGraphicsExtractor g) {
		var mc = Minecraft.getInstance();
		if (mc.level == null || mc.player == null) { if (mc.level == null) { LINES.clear(); Hums.clear(); Chiptune.clear(); } return; }
		LifeSettings.read();
		long now = System.currentTimeMillis();
		float dt = lastFrameMs == 0L ? 0.016f : Math.clamp((now - lastFrameMs) / 1000f, 0.001f, 0.1f);
		lastFrameMs = now;
		LINES.values().removeIf(l -> now - l.at > l.life() || mc.level.getEntity(l.host) == null);
		if (SMOOTH_HEAD_Y.size() > 128) SMOOTH_HEAD_Y.clear();
		float pt = g.partialTicks();
		var cam = mc.gameRenderer.mainCamera();
		Vec3 eye = cam.position();
		// what they carry home
		for (var en : ClientLife.STATES.entrySet()) {
			if (en.getValue().carried.isEmpty()) continue;
			Entity h = mc.level.getEntity(en.getKey());
			if (h == null) continue;
			Vec3 at = mouth(mc, en.getKey(), h, pt);
			float[] xy = screen(mc, g, eye, at);
			if (xy == null) continue;
			double dist = eye.distanceTo(at);
			// (3.4u, the owner: "if a follower is bringing me a drop, i can see the drop they're holding through walls" - it's
			//  drawn over the screen, so nothing in the world hid it: now only while you could see their mouth)
			if (dist > 32) continue;
			var seen = mc.level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
			if (seen.getType() == HitResult.Type.BLOCK && seen.getLocation().distanceTo(eye) < dist - 0.3) continue;
			float sc = (float) Math.max(0.35, Math.min(1.2, 6 / Math.max(1, dist)));
			g.pose().pushMatrix();
			g.pose().translate(xy[0], xy[1]);
			g.pose().scale(sc, sc);
			g.item(en.getValue().carried, -8, -8);
			g.pose().popMatrix();
		}
		notes(g, mc, eye, now, pt, dt);
		if (!LifeSettings.where.bubbles || onAxiom(mc)) {          // (blips alone, with no bubble: they still type, unseen)
			for (Line l : LINES.values()) type(mc, l, now);
			return;
		}
		// (worked out first, nearest first: a bubble that would cover a nearer one sits above it instead)
		List<Object[]> todo = new java.util.ArrayList<>();
		for (Line l : LINES.values()) {
			Entity h = mc.level.getEntity(l.host);
			type(mc, l, now);
			Vec3 at = top(mc, l.host, h, pt, dt);
			double dist = eye.distanceTo(at);
			if (dist > 28) continue;
			float[] xy = screen(mc, g, eye, at);
			if (xy == null) continue;
			float alpha = (float) Math.min(1, Math.max(0, (28 - dist) / 8));
			long left = l.at + l.life() - now;
			if (left < 400) alpha *= left / 400f;
			var hit = mc.level.clip(new ClipContext(eye, at, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, mc.player));
			if (hit.getType() == HitResult.Type.BLOCK && hit.getLocation().distanceTo(eye) < dist - 0.5) alpha *= 0.35f;
			if (alpha < 0.03f) continue;
			todo.add(new Object[] { l, xy, dist, alpha });
		}
		todo.sort(java.util.Comparator.comparingDouble(o -> (double) o[2]));
		List<float[]> placed = new java.util.ArrayList<>();
		for (Object[] o : todo) {
			Line l = (Line) o[0]; float[] xy = (float[]) o[1]; double dist = (double) o[2]; float alpha = (float) o[3];
			int col = l.col;
			boolean doing = l.text.startsWith("(");
			List<String> rows = wrap(mc, l.text, 150);
			int bw = 0;
			for (String r : rows) bw = Math.max(bw, mc.font.width(r));
			int bh = rows.size() * 10;
			float sc = (float) Math.max(0.6, Math.min(1, 9 / Math.max(1, dist))) * (QUIET.contains(l.host) ? 0.8f : 1);
			// (its box on the screen; lifted clear of any nearer bubble it would cover)
			float lift = 0f;
			for (int tries = 0; tries < 6; tries++) {
				float rx0 = xy[0] - (bw / 2f + 5f) * sc, rx1 = xy[0] + (bw / 2f + 5f) * sc;
				float ry1 = xy[1] - lift - 6f * sc, ry0 = ry1 - (bh + 8f) * sc - 6f;
				float[] hitBox = null;
				for (float[] p : placed) if (rx0 < p[2] && rx1 > p[0] && ry0 < p[3] && ry1 > p[1]) { hitBox = p; break; }
				if (hitBox == null) { placed.add(new float[] { rx0, ry0, rx1, ry1 }); break; }
				lift += ry1 - hitBox[1] + 2f;
			}
			g.pose().pushMatrix();
			g.pose().translate(xy[0], xy[1] - lift);
			g.pose().scale(sc, sc);
			int x0 = -bw / 2 - 5, y0 = -bh - 14, x1 = bw / 2 + 5, y1 = -6;
			int a = (int) (alpha * 0xD0) << 24, ab = (int) (alpha * 0xFF) << 24;
			g.fill(x0, y0, x1, y1, a | 0x14121C);
			g.outline(x0, y0, x1 - x0, y1 - y0, ab | (col & 0xFFFFFF));
			if (lift == 0) for (int i = 0; i < 4; i++) g.fill(-3 + i, y1 + i, 4 - i, y1 + i + 1, ab | (col & 0xFFFFFF));   // (the tail, toward its head)
			String name = l.name;                           // (its name, small, on the edge)
			g.pose().pushMatrix();
			g.pose().translate(x0 + 4, y0 - 4);
			g.pose().scale(0.6f, 0.6f);
			int nw = mc.font.width(name);
			g.fill(-2, -1, nw + 2, 9, a | 0x14121C);
			g.text(mc.font, name, 0, 0, ab | (col & 0xFFFFFF), false);
			g.pose().popMatrix();
			// (typed so far, row by row on the finished line's own rows - so nothing jumps as it types)
			int y = y0 + 4, left = l.typed;
			for (String r : rows) {
				if (left <= 0) break;
				String part = r.substring(0, Math.min(r.length(), left));
				left -= r.length() + 1;
				g.text(mc.font, Component.literal(part).withStyle(st -> st.withItalic(doing)), -bw / 2, y, ab | (doing ? 0xB8B8C0 : 0xF4F4F4), false);
				y += 10;
			}
			g.pose().popMatrix();
		}
	}

	/** the notes, each just under where its follower's bubble goes, drifting up as it fades */
	private static void notes(GuiGraphicsExtractor g, Minecraft mc, Vec3 eye, long now, float pt, float dt) {
		NOTES.values().removeIf(n -> now - n.at > NOTE);
		for (var en : NOTES.entrySet()) {
			Entity h = mc.level.getEntity(en.getKey());
			if (h == null) continue;
			Note n = en.getValue();
			Vec3 at = top(mc, en.getKey(), h, pt, dt);
			double dist = eye.distanceTo(at);
			float[] xy = dist > 20 ? null : screen(mc, g, eye, at);
			if (xy == null) continue;
			float u = (now - n.at) / (float) NOTE, sc = (float) Math.max(0.5, Math.min(0.8, 7 / Math.max(1, dist)));
			int a = (int) (255 * Math.min(1, (1 - u) * 4)) << 24;
			if ((a >>> 24) < 8) continue;
			g.pose().pushMatrix();
			g.pose().translate(xy[0], xy[1] + 2f - 6f * u);
			g.pose().scale(sc, sc);
			int w = mc.font.width(n.text);
			g.text(mc.font, n.text, -w / 2, 0, a | (n.col & 0xFFFFFF), true);
			g.pose().popMatrix();
		}
	}

	/** the line's rows, by words, wrap pixels wide (the rows' lengths add up to the text's, one space between each) */
	static List<String> wrap(Minecraft mc, String text, int wrap) {
		List<String> out = new java.util.ArrayList<>();
		StringBuilder row = new StringBuilder();
		for (String word : text.split(" ", -1)) {
			String next = row.isEmpty() ? word : row + " " + word;
			if (!row.isEmpty() && mc.font.width(next) > wrap) { out.add(row.toString()); row.setLength(0); row.append(word); }
			else { row.setLength(0); row.append(next); }
		}
		out.add(row.toString());
		return out;
	}

	/** reveal letters on time, blipping as it goes (a talker's voice) */
	static void type(Minecraft mc, Line l, long now) {
		int want = (int) Math.min(l.text.length(), (now - l.at) / 1000f * CPS);
		if (want <= l.typed) return;
		ClientLife.Who w = ClientLife.ROSTER.get(l.key);
		boolean voice = LifeSettings.blips && w != null && w.each && !l.text.startsWith("(") && !l.text.startsWith("♪") && !Hums.on(l.host);
		for (int i = l.typed; i < want; i++) {
			char ch = l.text.charAt(i);
			if (voice && Character.isLetterOrDigit(ch) && i % 2 == 0 && now - l.lastBlip > 55) { l.lastBlip = now; blip(mc, l.host, w); }
		}
		l.typed = want;
	}

	/**
	 * 8.3c: Smooth 60-240 FPS bubble anchor over the follower's head!
	 * Anchors X/Z directly to the living host entity's smoothly-interpolated position h.getPosition(pt)
	 * (instead of 20Hz-snapping Display.ItemDisplay entities!), and smoothly damps the relative vertical
	 * head offset so moving and flying followers keep their bubbles glued right above their head with zero stutter.
	 */
	static Vec3 top(Minecraft mc, int host, Entity h, float pt, float dt) {
		double y = h.getBbHeight();
		ClientLife.Body b = ClientLife.BODIES.get(host);
		ClientLife.Who w = ClientLife.who(b);
		Vec3 base = h.getPosition(pt);
		double relHead = y + 0.45;
		if (b != null && w != null) {
			Display body = null, head = null;
			for (int i = 0; i < b.parts.length; i++) {
				if (i < b.roles.length && mc.level.getEntity(b.parts[i]) instanceof Display d) {
					if (b.roles[i].equals("body")) body = d;
					if (b.roles[i].equals(w.head == null ? "body" : w.head)) head = d;
				}
			}
			if (head != null) {
				// Use raw host-vs-part relative height (ignoring Display X/Z lag!) so bubbles glide seamlessly at full framerate!
				double headRelY = head.getY() - h.getY();
				double bodyRelY = body != null ? (body.getY() - h.getY()) : headRelY;
				double up = h.isPassenger() ? 1.0 : Math.max(1.0, h.getBbHeight() * (Grip.mega(h) ? 1.75 : 1) + 0.45 - (headRelY - bodyRelY) - (h.isPassenger() ? 0 : bodyRelY));
				relHead = Math.clamp(headRelY + up, h.getBbHeight() + 0.45, 7.5);
			}
		} else {
			// Tall native followers (World's End, Cerulean Maw, Starlight Mage, Elite Vorn, Shadow) use wolf hosts (bbHeight=0.85)
			String hk = LINES.containsKey(host) ? LINES.get(host).key : HOST_KEYS.get(host);
			if (hk != null) {
				switch (hk) {
					case "worldsend" -> y = Math.max(y, 2.75);
					case "maw"       -> y = Math.max(y, 2.35);
					case "starmage"  -> y = Math.max(y, 2.05);
					case "pipshark"  -> y = Math.max(y, 1.95);
					case "chubby"    -> y = Math.max(y, 2.45);
					case "creeper"   -> y = Math.max(y, 2.35);
					case "vornsuit"  -> y = Math.max(y, 2.25);
					case "shadow"    -> {
						y = Math.max(y, 2.45);
						// 8.3d: Measure The Shadow's live shape height directly from its eyes/halo Display so bubbles always float cleanly above ANY copied form (Emma, Mega Axiom, Apophiss, etc.)!
						for (Display.ItemDisplay disp : mc.level.getEntitiesOfClass(Display.ItemDisplay.class, h.getBoundingBox().inflate(1.5, 2.5, 1.5))) {
							var st = ((net.blackmarket.companion.mixin.ItemDisplayAccess) disp).bm$item();
							if (st == null || st.isEmpty()) continue;
							var mid = st.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
							if (mid == null) continue;
							String mp = mid.getPath();
							if (mp.startsWith("dsh_eyes_") || mp.startsWith("dsp_eyes_") || mp.equals("dsp__halo")) {
								var rs = disp.renderState();
								if (rs != null) {
									float ty = rs.transformation().get(1.0f).translation().y();
									y = Math.max(y, (disp.getY() - h.getY()) + ty + (mp.equals("dsp__halo") ? 0.35 : 0.72));
								}
							}
						}
					}
					default -> {}
				}
			}
			for (Entity pass : h.getPassengers()) {
				if (pass instanceof net.minecraft.world.entity.Interaction inter) {
					y = Math.max(y, inter.getBbHeight() + 0.12);
				}
			}
			relHead = y + 0.45;
		}
		// Smoothly damp only the relative vertical offset (eliminates Display tick-step bounce while locking X/Z 1:1 to host!)
		Double prevRel = SMOOTH_HEAD_Y.get(host);
		double k = 1.0 - Math.exp(-16.0 * dt);
		double smoothRel = (prevRel == null || Math.abs(relHead - prevRel) > 2.5) ? relHead : (prevRel + (relHead - prevRel) * k);
		SMOOTH_HEAD_Y.put(host, smoothRel);
		return new Vec3(base.x, base.y + smoothRel, base.z);
	}

	/** by its mouth (its head part, a little forward) */
	static Vec3 mouth(Minecraft mc, int host, Entity h, float pt) {
		ClientLife.Body b = ClientLife.BODIES.get(host);
		ClientLife.Who w = ClientLife.who(b);
		float yaw = h.getYRot(pt) * (float) Math.PI / 180f;
		Vec3 fwd = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		if (b != null && w != null && w.head != null)
			for (int i = 0; i < b.parts.length; i++)
				if (i < b.roles.length && b.roles[i].equals(w.head) && mc.level.getEntity(b.parts[i]) instanceof Display d)
					return h.getPosition(pt).add(0, Math.clamp(d.getY() - h.getY(), 0.4, 5.0) + 0.1, 0).add(fwd.scale(0.35));
		return h.getPosition(pt).add(0, h.getBbHeight() * 0.7, 0).add(fwd.scale(0.4));
	}

	/** a world point on the HUD (sub-pixel gui coordinates), or null behind you */
	static float[] screen(Minecraft mc, GuiGraphicsExtractor g, Vec3 eye, Vec3 at) {
		var cam = mc.gameRenderer.mainCamera();
		Vec3 f = new Vec3(cam.forwardVector().x(), cam.forwardVector().y(), cam.forwardVector().z());
		if (at.subtract(eye).dot(f) < 0.1) return null;
		Vec3 ndc = mc.gameRenderer.projectPointToScreen(at);
		if (Math.abs(ndc.x) > 1.3 || Math.abs(ndc.y) > 1.3) return null;
		return new float[] { (float) ((ndc.x + 1.0) * 0.5 * g.guiWidth()), (float) ((1.0 - ndc.y) * 0.5 * g.guiHeight()) };
	}
}
