package net.blackmarket.companion.life;

import com.google.gson.Gson;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.blackmarket.companion.body.Bodies;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.blackmarket.companion.ui.Page;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * 6.2: THE GAMEBOY'S OTHER SHELLS, AND WHAT IT LAUNCHES. The owner: "give the Gameboy some alternate wardrobe skins", and it "should launch the classic characters out of screen with cool effects and particles, not just morph into them". Shells: nine, on its own page (Front, its room's page); kept by player in bmcompanion_gameboy.json.
 * Launching: as each of the pack's blows begins (bm.gjx goes up), something small in pixels (shells_art.SPRITES, all ours) squeezes out of the screen, grows, and goes for whatever it's fighting: each its own way (a hop, a spin, a dive), with squares of its own colors trailing off it and bursting where it lands. A picture only: the damage is the pack's, as it always was.
 */
public final class Pocket {
	private Pocket() {}
	static final int CODE = Page.VENUES + 2; static final String KEY = "gameboy";
	private static final String[][] SHELLS = { { "", "Its own" }, { "slab", "Two-Button Pad" }, { "bone", "Four-Button Pad" }, { "cube", "Little Cube" }, { "twin", "Twin Screen" }, { "mini", "Pocket Mini" }, { "flip", "Flip" }, { "wide", "Wide" }, { "tablet", "Clip-On Tablet" }, { "wand", "Wand" } };
	private static Map<String, String> data = new HashMap<>(); private static MinecraftServer from; private static Path file; private static boolean dirty;
	private static void load() {
		MinecraftServer s = Life.server; if (s == null || from == s) return; from = s; data = new HashMap<>(); dirty = false; file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_gameboy.json");
		try { if (Files.exists(file)) { Map<String, String> d = new Gson().fromJson(Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, String>>() {}.getType()); if (d != null) data = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Gameboy's shells didn't load", e); }
	}
	private static void save() {
		if (from == null || !dirty) return;
		try { Files.createDirectories(file.getParent()); Path t = file.resolveSibling(file.getFileName() + ".tmp"); Files.writeString(t, new Gson().toJson(data)); Files.move(t, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); dirty = false; } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the Gameboy's shells didn't save", e); }
	}
	static void stopping() { save(); for (Shot s : SHOTS) s.d.discard(); SHOTS.clear(); WAS.clear(); from = null; }

	// ================================================================ shells
	static ActionButton front() { return Hearts.btn(Component.literal("Shells").withColor(0xB8CC4A), "Choose which game system it is.", CODE, 200); }
	static boolean action(ServerPlayer p, int c) { if (c != CODE) return false; page(p); return true; }
	private static void page(ServerPlayer p) {
		load(); String me = p.getStringUUID(), now = data.getOrDefault(me, ""); Page g = new Page("The Gameboy's Shells", 0xB8CC4A).wide(150);
		for (String[] s : SHELLS) { boolean on = s[0].equals(now); g.button(s[1], on ? 0x7AFF7A : 0xE8E8E8, on ? "It's wearing this one." : "Click to change into this one.", q -> {
			if (s[0].isEmpty()) data.remove(me); else data.put(me, s[0]); dirty = true; save();
			for (Life.S st : Life.STATES.values()) if (st.r.key.equals(KEY) && me.equals(Footwear.who(st))) { Life.particles(st.f, "minecraft:electric_spark", 20); Life.at(st.f, "playsound minecraft:block.note_block.bit neutral @a[distance=..16] ~ ~ ~ 0.8 1.8"); }
			page(q); }); }
		g.show(p, 2);
	}
	private static final Map<Display, String> UNDER = new WeakHashMap<>();
	/** (Glue.beforeSend) the pack's put its own shell on it: it's the one you chose, before anybody sees */
	public static void each(ServerLevel lv) {
		for (Life.S st : Life.STATES.values()) if (st.r.key.equals(KEY) && st.f.level() == lv && !st.f.isRemoved() && Bodies.of(st.f) instanceof Bodies.Body b) {
			load(); String o = Footwear.who(st), sh = o == null ? "" : data.getOrDefault(o, "");
			for (Display q : b.parts) {
				if (!(q instanceof Display.ItemDisplay d) || d.isRemoved()) continue; var id = ((ItemDisplayAccess) d).bm$item().get(DataComponents.ITEM_MODEL); if (id == null || !id.getPath().startsWith("gy_")) continue;
				String p = id.getPath(), was = UNDER.get(d); int cut = p.indexOf("_s", 3); boolean ours = false; for (String[] x : SHELLS) if (!x[0].isEmpty() && p.endsWith("_s" + x[0])) { ours = true; cut = p.length() - x[0].length() - 2; }
				if (!ours) UNDER.put(d, was = p); else if (was == null || !was.replaceFirst("_c\\d$", "").equals(p.substring(0, cut))) was = p.substring(0, cut);
				String to = sh.isEmpty() ? was : was.replaceFirst("_c\\d$", "") + "_s" + sh; if (!to.equals(p) && Seat.has(to)) ((ItemDisplayAccess) d).bm$set(Seat.as(d, to));
			}
		}
		fly(lv);
	}

	// ================================================================ out of the screen
	private record What(String name, int[] cols, String how, float size, String sound, float pitch) {}
	private static final Map<String, What> ALL = new HashMap<>();
	private static void w(String n, String how, float size, String sound, float pitch, int... cols) { ALL.put(n, new What(n, cols, how, size, sound, pitch)); }
	static {
		w("hero", "hop", 1.15f, "block.note_block.bit", 1.5f, 0xFFCF3A, 0x2FB8A0, 0xFF5A7A); w("sword", "spin", 1.25f, "item.trident.throw", 1.4f, 0x8AC8FF, 0xFFFFFF, 0xF0B83A); w("mush", "hop", 1.05f, "entity.slime.jump_small", 1.2f, 0x2A9AA8, 0xFFD45A); w("ball", "bounce", 1.0f, "block.note_block.basedrum", 1.8f, 0xFF8A3A, 0x8A5AE0, 0x3AC8A0, 0xFFD84A);
		w("crab", "weave", 1.1f, "block.note_block.didgeridoo", 1.6f, 0xB07AFF, 0x6A3AC0); w("dart", "straight", 1.1f, "entity.firework_rocket.launch", 1.8f, 0x4AC8F0, 0xFF7A2A, 0xFFE05A); w("gem", "rise", .9f, "block.note_block.chime", 1.6f, 0x6AFFB8, 0x20B078); w("bolt", "straight", 1.0f, "block.note_block.bit", 2f, 0xFFE84A, 0xFFFFFF);
	}
	private static final class Shot { Display.ItemDisplay d; What w; LivingEntity to; TamableAnimal by; Vec3 from, at, aim; int t, wait, dur; float side; }
	private static final List<Shot> SHOTS = new ArrayList<>();
	private static final Map<TamableAnimal, Integer> WAS = new WeakHashMap<>();
	private static int score(ServerLevel lv, TamableAnimal f, String o) { var sb = lv.getServer().getScoreboard(); var ob = sb.getObjective(o); var i = ob == null ? null : sb.getPlayerScoreInfo(f, ob); return i == null ? 0 : i.value(); }
	/** (Life, each tick) has it just begun a blow? */
	static void run() {
		if (Life.now % 600 == 0) save();
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals(KEY) || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv)) continue; int x = score(lv, st.f, "bm.gjx"), was = WAS.getOrDefault(st.f, 0); WAS.put(st.f, x); if (x <= was) continue;
			LivingEntity t = st.f.getTarget(); if (t == null || !t.isAlive()) t = lv.getEntitiesOfClass(LivingEntity.class, st.f.getBoundingBox().inflate(14), net.blackmarket.companion.gear.Kit::hostile).stream().min(java.util.Comparator.comparingDouble(st.f::distanceToSqr)).orElse(null);
			switch (score(lv, st.f, "bm.gja")) {
				case 7 -> shoot(lv, st.f, t, "sword", 0, 0); case 8 -> { for (int i = 0; i < 3; i++) shoot(lv, st.f, t, i == 1 ? "bolt" : "dart", i * 4, i - 1); }
				case 11 -> { shoot(lv, st.f, t, "ball", 0, -1); shoot(lv, st.f, t, "mush", 3, 1); shoot(lv, st.f, t, "ball", 6, 0); }
				case 12 -> { String[] n = { "hero", "crab", "sword", "crab", "mush", "crab", "dart" }; for (int i = 0; i < n.length; i++) shoot(lv, st.f, t, n[i], i * 2, (i % 3) - 1 + (i % 2) * .5f); }
				case 13 -> { shoot(lv, st.f, st.owner, "gem", 0, 0); shoot(lv, st.f, st.owner, "gem", 5, .7f); }
				default -> {}
			}
		}
	}
	private static void shoot(ServerLevel lv, TamableAnimal f, LivingEntity to, String n, int wait, float side) { Shot s = new Shot(); s.w = ALL.get(n); s.by = f; s.to = to; s.wait = wait; s.side = side; SHOTS.add(s); }
	private static Vec3 lens(TamableAnimal f) { Vec3 v = Vec3.directionFromRotation(0, Seat.part(f, "body") instanceof Display.ItemDisplay b ? b.getYRot() : f.yBodyRot); return f.position().add(0, 0.86, 0).add(v.scale(0.35)); }
	private static void fly(ServerLevel lv) {
		for (var it = SHOTS.iterator(); it.hasNext(); ) {
			Shot s = it.next(); if (s.by.level() != lv) { if (s.by.isRemoved()) { if (s.d != null) s.d.discard(); it.remove(); } continue; }
			if (s.wait-- > 0) continue;
			if (s.d == null) {                                                                 // (out it comes: a ring of squares off the glass)
				if (s.by.isRemoved()) { it.remove(); continue; } s.from = s.at = lens(s.by); Vec3 fw = Vec3.directionFromRotation(0, s.by.yBodyRot); s.aim = s.to != null ? s.to.position().add(0, s.to.getBbHeight() * 0.5, 0) : s.from.add(fw.scale(8));
				s.d = Props.spawn(lv, s.from, "teleport_duration:1,interpolation_duration:2,billboard:\"fixed\",brightness:{sky:15,block:15},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],translation:[0f,0f,0f],scale:[0.05f,0.05f,0.05f]},item:{id:\"minecraft:paper\",count:1,components:{\"minecraft:item_model\":\"bm:gyl_" + s.w.name + "\"}}");
				if (s.d == null) { it.remove(); continue; } s.dur = (int) Math.clamp(s.from.distanceTo(s.aim) * 1.5, 9, 22);
				for (int i = 0; i < 14; i++) { double a = i * Math.PI / 7; Vec3 r = new Vec3(-fw.z, 0, fw.x).scale(Math.cos(a) * .32).add(0, Math.sin(a) * .28, 0); dust(lv, s.from.add(r), s.w.cols[i % s.w.cols.length], .9f); }
				lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, s.from.x, s.from.y, s.from.z, 6, .15, .15, .15, .12); Life.at(s.d, "playsound minecraft:" + s.w.sound + " neutral @a[distance=..22] ~ ~ ~ 0.7 " + s.w.pitch);
			}
			s.t++; if (s.to != null && s.to.isAlive() && s.to.level() == lv) s.aim = s.to.position().add(0, s.to.getBbHeight() * 0.5, 0); double u = Math.min(1, s.t / (double) s.dur), out = Math.min(1, s.t / 5.0); Vec3 line = s.aim.subtract(s.from), flat = line.multiply(1, 0, 1), sd = flat.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : new Vec3(-flat.z, 0, flat.x).normalize(); double L = Math.max(1, line.length());
			Vec3 at = s.from.add(line.scale(u)); float roll = 0, tilt = 0; double bow = Math.sin(Math.PI * u);
			switch (s.w.how) {
				case "hop" -> { double h = Math.abs(Math.sin(Math.PI * 2 * u)); at = at.add(0, h * 1.1, 0); tilt = (float) (h * -18); } case "bounce" -> { at = at.add(0, Math.abs(Math.cos(Math.PI * 2.5 * u)) * 1.2 * (1 - u * .4) - .2, 0); roll = s.t * -34; } case "spin" -> { at = at.add(0, bow * .5, 0); roll = s.t * -52; }
				case "weave" -> at = at.add(sd.scale(Math.sin(u * Math.PI * 4) * .8 * (1 - u))).add(0, bow * 1.4, 0); case "rise" -> { at = at.add(0, bow * 1.6, 0); } default -> at = at.add(0, bow * .25, 0);
			}
			at = at.add(sd.scale(s.side * bow * Math.min(2.2, L * .3))); float yaw = s.w.how.equals("rise") ? s.t * 24 : (float) Math.toDegrees(Math.atan2(-flat.x, flat.z)) + (s.w.how.equals("hop") ? 0 : 90);
			s.d.setYRot(yaw); s.d.setPos(at.x, at.y, at.z); float z = (float) (s.w.size * (out < 1 ? .1 + 1.05 * out : 1) * (u > .92 ? .9 : 1)); Seat.turn(s.d, new Quaternionf().rotateZ((float) Math.toRadians(roll)).rotateX((float) Math.toRadians(tilt)), z, 2);
			Vec3 mid = s.at.add(at).scale(.5); for (int i = 0; i < 3; i++) dust(lv, mid.add(lv.getRandom().nextGaussian() * .12, lv.getRandom().nextGaussian() * .12, lv.getRandom().nextGaussian() * .12), s.w.cols[(s.t + i) % s.w.cols.length], .75f); s.at = at;
			if (u >= 1) {
				for (int i = 0; i < 26; i++) { double a = lv.getRandom().nextDouble() * Math.PI * 2, r = .3 + lv.getRandom().nextDouble() * .9; dust(lv, at.add(Math.cos(a) * r, lv.getRandom().nextGaussian() * .5, Math.sin(a) * r), s.w.cols[i % s.w.cols.length], 1.15f); }
				lv.sendParticles(s.w.how.equals("rise") ? ParticleTypes.HAPPY_VILLAGER : ParticleTypes.FIREWORK, at.x, at.y, at.z, 9, .2, .2, .2, .12); Life.at(s.d, "playsound minecraft:block.note_block.bit neutral @a[distance=..22] ~ ~ ~ 0.8 " + (s.w.how.equals("rise") ? "2" : "0.6")); s.d.discard(); it.remove();
			}
		}
	}
	private static void dust(ServerLevel lv, Vec3 p, int c, float z) { lv.sendParticles(new DustParticleOptions(c, z), p.x, p.y, p.z, 1, 0, 0, 0, 0); }
}
