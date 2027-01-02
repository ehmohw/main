package net.blackmarket.companion.life;

import com.google.gson.Gson;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 6.3: DUOS AND TRIOS FOR THE NEW ONES. The owner: "Did you incorporate duo and trio buffs for the new followers?" (Only the ones everybody has: Bender, Mr. Capshun, Henry and Nia.) "Emma and Axel need a duo buff. And Axel has no duo buff with Axiom."
 * With all of one's members out and near you: its effects, on you and on them. And in a fight, now and then, the blow they strike together. All in the mod: a new one is a line here. The first time is announced, and kept (bmcompanion_ensemble.json); each follower's Talk page says who it fights well with.
 */
final class Ensemble {
	private Ensemble() {}
	private record Fx(net.minecraft.core.Holder<MobEffect> e, int lv, String name) {}
	private record Act(List<String> who, String name, List<Fx> fx, int a, int b, float dmg, String how, String sound, String id, List<String> meet, List<String> talk) {}
	private static final List<Act> ALL = new ArrayList<>();
	private static Fx fx(String s) { int lv = s.endsWith("2") ? 1 : 0; return switch (s.replace("2", "")) { case "strength" -> new Fx(MobEffects.STRENGTH, lv, "Strength"); case "speed" -> new Fx(MobEffects.SPEED, lv, "Speed"); case "resist" -> new Fx(MobEffects.RESISTANCE, lv, "Resistance"); case "regen" -> new Fx(MobEffects.REGENERATION, lv, "Regeneration"); case "haste" -> new Fx(MobEffects.HASTE, lv, "Haste"); case "luck" -> new Fx(MobEffects.LUCK, lv, "Luck"); default -> new Fx(MobEffects.JUMP_BOOST, lv, "Jump Boost"); }; }
	private static void a(String who, String name, String fx, int c1, int c2, float dmg, String how, String sound) { List<Fx> l = new ArrayList<>(); for (String s : fx.split(" ")) l.add(fx(s)); ALL.add(new Act(List.of(who.split(" ")), name, l, c1, c2, dmg, how, sound, null, List.of(), List.of())); }
	static {
		a("emma axel", "Falling for You", "regen speed", 0xFFA0D8, 0xF0902A, 9, "whirl", "block.azalea_leaves.break");
		a("axel axiom", "The King's Guard", "resist strength", 0xF0902A, 0x4A92E0, 12, "quake", "item.mace.smash_ground");
		a("emma axiom", "Fresh Coat", "resist speed", 0xFFA0D8, 0x4A92E0, 10, "quake", "block.amethyst_block.resonate");
		a("emerson ava", "Home at Last", "regen resist", 0x5AC8F0, 0xFFE08A, 10, "wave", "block.bubble_column.whirlpool_inside");
		a("emerson emma", "Checked Every Door", "resist regen", 0x5AC8F0, 0xFFA0D8, 9, "wave", "block.bubble_column.whirlpool_inside");
		a("emerson pearlq", "Two Crowns", "resist luck", 0x5AC8F0, 0xF4F0FF, 9, "wave", "block.amethyst_block.chime");
		a("aristo demo", "Unfinished Business", "strength2", 0xB03A5A, 0x9A6AE0, 14, "cross", "entity.player.attack.sweep");
		a("aristo cecil", "The First Laugh", "luck speed", 0xB03A5A, 0x6AA0FF, 9, "burst", "entity.illusioner.cast_spell");
		a("gameboy gem", "Drawn Together", "haste speed", 0xB8CC4A, 0xFF7AC8, 9, "burst", "block.note_block.bit");
		a("gameboy glitch", "Two Players", "speed2", 0xB8CC4A, 0x3AF0C0, 11, "cross", "block.note_block.bit");
		a("gameboy steve", "Block by Block", "haste2", 0xB8CC4A, 0x3AC0C0, 9, "quake", "block.stone.break");
		a("patch chaos", "Kept for Once", "resist luck", 0xF4C93C, 0xB04AE0, 11, "burst", "block.decorated_pot.shatter");
		a("patch kettle", "Odds and Ends", "luck regen", 0xF4C93C, 0xE8B06A, 7, "burst", "block.copper.hit");
		a("allie steve", "Hero and Helper", "haste jump", 0xFF8AD8, 0x3AC0C0, 10, "cross", "block.note_block.bell");
		a("allie zib", "Hats and Capes", "speed jump", 0xFF8AD8, 0x8AE05A, 9, "whirl", "block.note_block.bell");
		a("steve axiom", "Down to Bedrock", "haste2 resist", 0x3AC0C0, 0x4A92E0, 12, "quake", "block.deepslate.break");
		a("axiom kw", "High Voltage", "strength", 0x4A92E0, 0xFFE84A, 13, "cross", "entity.lightning_bolt.impact");
		a("vivi emma", "Best Frenemies", "luck speed", 0xFFC84A, 0xFFA0D8, 10, "whirl", "block.note_block.bell");
		a("vivi axiom", "Not for Sale", "strength resist", 0xFFC84A, 0x4A92E0, 13, "quake", "block.vault.open_shutter");
		a("vivi aristo", "Old Money, New Money", "luck", 0xFFC84A, 0xB03A5A, 10, "cross", "block.chain.place");
		a("vivi steve", "Free Market", "haste luck", 0xFFC84A, 0x3AC0C0, 10, "burst", "entity.experience_orb.pickup");
		a("vivi emma axiom", "Hostile Takeover", "luck strength", 0xFFC84A, 0xFFA0D8, 18, "quake", "block.vault.activate");
		a("emma axel axiom", "The Autumn Court", "regen strength resist", 0xF0902A, 0xFFA0D8, 18, "whirl", "block.bell.use");
		a("emerson ava emma", "All Home for Supper", "regen2 resist", 0x5AC8F0, 0xFFE08A, 17, "wave", "block.bell.use");
		a("gameboy gem glitch", "High Score", "speed2 haste", 0xB8CC4A, 0xFF7AC8, 18, "burst", "ui.toast.challenge_complete");
		a("aristo demo cecil", "The Old Days", "strength luck", 0xB03A5A, 0x9A6AE0, 18, "cross", "entity.illusioner.prepare_blindness");
		a("steve allie patch", "The Fix-It Crew", "haste2 regen", 0x3AC0C0, 0xFF8AD8, 16, "quake", "block.anvil.use");
	}
	/** 7.4c: your shadow's (shadow_bonds.txt) & 8.3k: Legendary/Mythical bonds (legend_bonds.txt). */
	private static void loadBondFile(String file, String prefix) {
		for (var e : new java.util.TreeMap<>(Words.read(file)).entrySet()) { var m = e.getValue(); String[] l = m.get("look").get(0).split(" "); List<Fx> f = new ArrayList<>(); for (String x : m.get("fx").get(0).split(" ")) f.add(fx(x));
			ALL.add(new Act(List.of(m.get("who").get(0).split(" ")), m.get("name").get(0), f, Integer.parseInt(l[0].substring(1), 16), Integer.parseInt(l[1].substring(1), 16), Float.parseFloat(l[3]), l[2], l[4], prefix + e.getKey(), m.get("meet"), m.get("talk"))); }
	}
	static { loadBondFile("shadow_bonds.txt", "sh_"); loadBondFile("legend_bonds.txt", "lg_"); }
	private static final Map<String, Integer> TALK = new HashMap<>();
	private static void lines(ServerPlayer p, Map<String, net.minecraft.world.entity.TamableAnimal> by, List<String> l, Chatter.Kind k) {
		int at = 1; for (String x : l) { int c = x.indexOf(": "); String who = x.substring(0, c).trim(), w = x.substring(c + 2).trim(); Duo.later(at, () -> {
			var f = by.get(who);
			if (f != null && f.isAlive() && f.distanceTo(p) < 24) {
				if (Roster.of(f) != null) Words.say(p, f, w, k, "", "");
				else {
					var ci = net.blackmarket.companion.body.Crew.info(f);
					if (ci != null) Speech.say(f, ci.key(), ci.name(), ci.color(), w.replace("{you}", p.getName().getString()), p, k);
				}
			}
		}); at += 50 + w.length(); }
	}
	private static void together(ServerPlayer p, ServerLevel lv, Act x, List<LivingEntity> us, Map<String, net.minecraft.world.entity.TamableAnimal> by) {
		for (LivingEntity u : us) for (Fx f : x.fx) { var had = u.getEffect(f.e); if (had == null || had.getAmplifier() <= f.lv && had.getDuration() < 25) u.addEffect(new MobEffectInstance(f.e, 110, f.lv, true, false, true)); }
		String who = p.getStringUUID(), id = who + "|" + x.id;
		if (seen.computeIfAbsent(who, k -> new HashSet<>()).add("bond:" + x.id)) {
			save(); var a = lv.getServer().getAdvancements().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", "story/" + (x.who.size() > 2 ? "trio_" : "pair_") + x.id)); if (a != null) for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) p.getAdvancements().award(a, c);
			StringBuilder b = new StringBuilder(); for (Fx f : x.fx) b.append(b.isEmpty() ? "" : ", ").append(f.name).append(f.lv > 0 ? " II" : ""); p.sendSystemMessage(Component.literal((x.who.size() > 2 ? "New trio: " : "New duo: ") + x.name + ". ").withColor(x.b).append(Component.literal("Together they give you " + b + ".").withColor(0xAAAAAA))); lines(p, by, x.meet, Chatter.Kind.SCENE); TALK.put(id, Life.now + 5000); return;
		}
		if (Life.now >= TALK.computeIfAbsent(id, k -> Life.now + 2400 + Rooms.rnd(3000)) && !Chatter.hushed(p) && Chatter.quiet(p)) { TALK.put(id, Life.now + 9000 + Rooms.rnd(7000)); lines(p, by, List.of(Heard.pick("shb|" + who + "|" + x.id, x.talk).split(" / ")), Chatter.Kind.IDLE); if (!x.who.contains("shadow")) { for (int i = 0; i < x.who.size(); i++) for (int j = i + 1; j < x.who.size(); j++) { Bonds.of(p.getUUID(), Hearts.pair(x.who.get(i), x.who.get(j))).pts += 2; Bonds.touch(); } } else for (String k : x.who) if (!k.equals("shadow")) Shade.closer(p, p.getUUID(), k, 2); }
	}
	private static Map<String, Set<String>> seen = new HashMap<>(); private static final Map<String, Integer> NEXT = new HashMap<>(); private static MinecraftServer from; private static Path file;
	private static void load() {
		MinecraftServer s = Life.server; if (s == null || from == s) return; from = s; seen = new HashMap<>(); NEXT.clear(); file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_ensemble.json");
		try { if (Files.exists(file)) { Map<String, Set<String>> d = new Gson().fromJson(Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, Set<String>>>() {}.getType()); if (d != null) seen = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the duos didn't load", e); }
	}
	private static void save() { try { Files.createDirectories(file.getParent()); Files.writeString(file, new Gson().toJson(seen)); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: the duos didn't save", e); } }

	/** (Hearts.page) who it's good with, of these */
	static String line(String key) { StringBuilder b = new StringBuilder(); for (Act x : ALL) if (x.who.contains(key)) { if (!b.isEmpty()) b.append(", "); boolean f = true; for (String w : x.who) if (!w.equals(key)) { b.append(f ? "" : " and ").append(name(w)); f = false; } } return b.toString(); }
	private static String name(String k) {
		if (k.equals("chaos")) return "The Gem of Chaos";
		if (k.equals("shadow")) return "The Shadow";
		if (Roster.get(k) != null) return Roster.get(k).name;
		var ci = net.blackmarket.companion.body.Crew.named(k);
		return ci != null ? ci.name() : k;
	}

	/** (Life, once a second, for each of you) */
	static void tick(ServerPlayer p, List<Life.S> crew) {
		load(); if (p.isSpectator() || !(p.level() instanceof ServerLevel lv)) return; Map<String, net.minecraft.world.entity.TamableAnimal> by = new HashMap<>();
		for (Life.S s : crew) if (s.f.isAlive() && s.f.distanceTo(p) < 24) by.put(s.r.key, s.f);
		for (var f : net.blackmarket.companion.body.Crew.mine(p, 24)) {
			if (!f.isAlive()) continue;
			var ci = net.blackmarket.companion.body.Crew.info(f);
			if (ci != null) by.putIfAbsent(ci.key(), f);
		}
		if (OwnShadow.body(p) instanceof net.minecraft.world.entity.TamableAnimal sh && sh.level() == lv && sh.distanceTo(p) < 24) by.put("shadow", sh);
		boolean chaos = false; for (var w : lv.getEntitiesOfClass(net.minecraft.world.entity.TamableAnimal.class, p.getBoundingBox().inflate(20), e -> e.entityTags().contains("bm.cxpet") && e.getOwner() == p && !e.entityTags().contains("bm.ffpet"))) { chaos = true; by.put("chaos", w); }
		for (Act x : ALL) {
			boolean all = true; for (String k : x.who) if (!by.containsKey(k) && !(k.equals("chaos") && chaos)) { all = false; break; } if (!all) continue; List<LivingEntity> us = new ArrayList<>(List.of(p)); for (String k : x.who) if (by.get(k) != null) us.add(by.get(k)); if (x.id != null) together(p, lv, x, us, by);
			// (6.5: what they do for each other, the news of it and the honor for it are the pack's now, as everybody else's are: bonds6.py. What's left here is the blow they strike together)
			String id = p.getStringUUID() + x.name; if (Life.now < NEXT.getOrDefault(id, 0)) continue; LivingEntity foe = null; double bd = 14; for (LivingEntity q : us) if (q != p && q instanceof net.minecraft.world.entity.Mob m && m.getTarget() != null && m.getTarget().isAlive() && m.distanceTo(m.getTarget()) < bd && !Foes.spared(m.getTarget(), p)) { bd = m.distanceTo(m.getTarget()); foe = m.getTarget(); } if (foe == null) continue;
			NEXT.put(id, Life.now + 260 + Rooms.rnd(120)); strike(p, lv, x, us, foe); return;
		}
	}
	private static void dot(ServerLevel lv, Vec3 v, int c, float z) { lv.sendParticles(new DustParticleOptions(c, z), v.x, v.y, v.z, 1, 0, 0, 0, 0); }
	private static void strike(ServerPlayer p, ServerLevel lv, Act x, List<LivingEntity> us, LivingEntity foe) {
		for (LivingEntity u : us) if (u != p) { Life.gesture(u, "point", 18, foe.getId()); for (int i = 0; i < 12; i++) dot(lv, u.position().add(Math.cos(i * .52) * .8, .2 + i * .12, Math.sin(i * .52) * .8), i % 2 == 0 ? x.a : x.b, 1.2f); }
		Life.at(foe, "playsound minecraft:" + x.sound + " neutral @a[distance=..24] ~ ~ ~ 1 0.8"); Vec3[] c = { foe.position() };
		for (int t = 1; t <= 16; t++) { int q = t; Duo.later(t, () -> {
			if (foe.isAlive() && q < 12) c[0] = foe.position(); Vec3 o = c[0];
			switch (x.how) {
				case "whirl" -> { for (int i = 0; i < 6; i++) { double an = q * .5 + i * Math.PI / 3, r = 2.6 - q * .11; dot(lv, o.add(Math.cos(an) * r, .2 + q * .14 + i * .05, Math.sin(an) * r), i % 2 == 0 ? x.a : x.b, 1.4f); } lv.sendParticles(ParticleTypes.CHERRY_LEAVES, o.x, o.y + 1.6, o.z, 2, .8, .4, .8, 0); }
				case "wave" -> { double r = 3.4 - q * .2; for (int i = 0; i < 16; i++) { double an = i * Math.PI / 8; dot(lv, o.add(Math.cos(an) * r, .15 + Math.sin(q * .2) * .9, Math.sin(an) * r), i % 2 == 0 ? x.a : 0xFFFFFF, 1.3f); } lv.sendParticles(ParticleTypes.SPLASH, o.x, o.y + .4, o.z, 10, 1.2, .2, 1.2, .1); }
				case "cross" -> { double w = (q % 8) / 4.0 - 1, s = q <= 8 ? 1 : -1; Vec3 m = o.add(0, foe.getBbHeight() * .5, 0), d = p.position().subtract(o).multiply(1, 0, 1).normalize(), sd = new Vec3(-d.z, 0, d.x); for (int i = 0; i < 4; i++) dot(lv, m.add(sd.scale((w + i * .06) * 2 * s)).add(0, (w + i * .06) * 1.6, 0), s > 0 ? x.a : x.b, 1.8f); }
				case "quake" -> { if (q % 4 == 0) AxiomFight.dust(lv, o, q * .2, 16); for (int i = 0; i < 6; i++) dot(lv, o.add((Rooms.rnd(20) - 10) * .16, q * .07, (Rooms.rnd(20) - 10) * .16), i % 2 == 0 ? x.a : x.b, 1.5f); }
				default -> { for (LivingEntity u : us) if (u != p) { Vec3 v = u.position().add(0, u.getBbHeight() * .7, 0).lerp(o.add(0, foe.getBbHeight() * .5, 0), Math.min(1, q / 14.0)).add(0, Math.sin(q / 14.0 * Math.PI) * 1.2, 0); for (int i = 0; i < 3; i++) dot(lv, v.add((Rooms.rnd(9) - 4) * .04, (Rooms.rnd(9) - 4) * .04, 0), i == 0 ? 0xFFFFFF : i == 1 ? x.a : x.b, 1.4f); } }
			}
			if (q == 16) { for (LivingEntity e : lv.getEntitiesOfClass(LivingEntity.class, new AABB(o, o).inflate(3), e -> net.blackmarket.companion.gear.Kit.hostile(e) && !Foes.spared(e, p))) { e.setInvulnerableTime(0); e.hurtServer(lv, lv.damageSources().indirectMagic(us.get(us.size() - 1), us.get(us.size() - 1)), e == foe ? x.dmg : x.dmg * .5f); if (!e.entityTags().contains("bm.boss")) { Vec3 w = e.position().subtract(o); e.setDeltaMovement(w.x * .3, x.how.equals("quake") || x.how.equals("wave") ? .7 : .4, w.z * .3); e.syncVelocity = true; } }
				for (int i = 0; i < 30; i++) { double an = i * .21; dot(lv, o.add(Math.cos(an) * 1.8, .5 + (i % 5) * .3, Math.sin(an) * 1.8), i % 2 == 0 ? x.a : x.b, 1.7f); } lv.sendParticles(ParticleTypes.FIREWORK, o.x, o.y + 1, o.z, 16, .3, .4, .3, .15); }
		}); }
	}
}
