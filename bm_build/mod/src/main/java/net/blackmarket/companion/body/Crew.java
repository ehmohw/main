package net.blackmarket.companion.body;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.blackmarket.companion.Followers;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ReadOnlyScoreInfo;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.*;

/**
 * 3.2r: YOUR CREW - the owner: "Can you add 1-4? ... Integrate these features intuitively so they don't overlap or ruin
 * pre-existing features." What the mod knows of your followers, for the HUD, and what you can tell them:
 *
 *   THE HUD       every half second, each of your followers near you (64 blocks): who (the datapack's own host tag, crew.json
 *                 from phase125.WHO), health, what it's doing (following, sitting, holding, fighting), your battle mode for it
 *                 (phase292's bm.fmode), its signature move (phase223's bm.kcd1/bm.kcd2: ready, or how long), and a charge
 *                 where it has one (Emma's: bm.emwc in her Wraithfire Form, bm.emc else).
 *   ATTACK        "go for that one" - the mob under your crosshair: every follower of yours near goes for it for 20 seconds,
 *                 whatever its battle mode (an order is an order), until it falls. Wraithfire Emma marks it too, as your own
 *                 blow does (p130/mark1).
 *   HOLD          they stay where they stand - still fighting what comes within 10 blocks of their post, never following or
 *                 teleporting to you - until you press it again, Regroup, or call them. Sitting ones stay sitting (Sit is
 *                 still their own, on their menus and the Partners page).
 *   REGROUP       hold and orders dropped, and everyone back: with your Partner Wheel the wheel's own recall (p179/w/recall:
 *                 the ring round you, its 8 s rest); without it, they come running (or teleport, past 16 blocks).
 *   SPECIAL       a rally: the signature moves of everyone near come off cooldown at once - they use them on the next foe in
 *                 reach (phase223's own triggers). Once every 30 seconds.
 * Nothing here is saved: hold and orders last the session. Without the mod, none of it is there and nothing else changes.
 */
public final class Crew {
	private Crew() {}

	public record Info(String key, String name, int color, List<String[]> charge) {}

	static final Map<String, Info> BY_TAG = new HashMap<>();
	static final double NEAR = 64;
	static final int FOCUS_T = 20 * 20, RALLY_T = 30 * 20, HOLD_R = 10;

	/** your order: the one to go for, and till when */
	record Focus(UUID who, long until) {}
	static final Map<UUID, Focus> FOCUS = new HashMap<>();
	/** a follower's post, while it holds */
	static final Map<UUID, Vec3> HOLD = new HashMap<>();
	static final Map<UUID, Long> RALLIED = new HashMap<>();

	static {
		try (Reader r = new InputStreamReader(Objects.requireNonNull(Crew.class.getResourceAsStream("/data/bmcompanion/crew.json")))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			for (JsonElement el : o.getAsJsonArray("crew")) {
				JsonObject e = el.getAsJsonObject();
				int col;
				try { col = Integer.parseInt(e.get("color").getAsString().replace("#", ""), 16); } catch (Exception x) { col = 0xFFFFFF; }
				List<String[]> ch = new ArrayList<>();
				for (JsonElement c : e.getAsJsonArray("charge")) ch.add(new String[]{c.getAsJsonArray().get(0).getAsString(), c.getAsJsonArray().get(1).getAsString()});
				BY_TAG.putIfAbsent(e.get("tag").getAsString(), new Info(e.get("key").getAsString(), e.get("name").getAsString(), col, ch));
			}
		} catch (Exception e) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market: no crew data in the jar - no follower HUD", e);
		}
	}

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(s -> { if (s.getTickCount() % 10 == 5) hud(s); });
	}

	public static Info info(Entity e) {
		for (String t : e.entityTags()) { Info i = BY_TAG.get(t); if (i != null) return i; }
		return null;
	}

	/** your followers near you */
	public static List<TamableAnimal> mine(ServerPlayer p, double r) {
		if (!(p.level() instanceof ServerLevel level)) return List.of();
		return level.getEntitiesOfClass(TamableAnimal.class, p.getBoundingBox().inflate(r), f -> Followers.isPackFollower(f) && f.getOwner() == p && info(f) != null);
	}

	static int score(MinecraftServer s, Entity e, String obj) {
		Objective o = s.getScoreboard().getObjective(obj);
		if (o == null) return Integer.MIN_VALUE;
		ReadOnlyScoreInfo i = s.getScoreboard().getPlayerScoreInfo(e, o);
		return i == null ? Integer.MIN_VALUE : i.value();
	}

	// ================================================================ the HUD's feed
	static void hud(MinecraftServer s) {
		long now = s.overworld().getGameTime();
		FOCUS.values().removeIf(f -> f.until < now);
		HOLD.keySet().removeIf(u -> { Entity e = null; for (ServerLevel l : s.getAllLevels()) if ((e = l.getEntity(u)) != null) break; return e == null || !e.isAlive(); });
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (!ServerPlayNetworking.canSend(p, BmPayload.ToClient.TYPE)) continue;
			ListTag list = new ListTag();
			List<TamableAnimal> fs = new ArrayList<>(mine(p, NEAR));
			fs.sort(Comparator.comparing(f -> info(f).name()));
			Focus foc = FOCUS.get(p.getUUID());
			for (TamableAnimal f : fs) {
				Info i = info(f);
				CompoundTag t = new CompoundTag();
				t.putString("key", i.key()); t.putString("name", i.name()); t.putInt("col", i.color()); t.putInt("id", f.getId());
				t.putFloat("hp", f.getHealth()); t.putFloat("max", f.getMaxHealth());
				int st = f.isOrderedToSit() ? 1 : HOLD.containsKey(f.getUUID()) ? 2 : f.getTarget() != null ? 3 : 0;
				t.putInt("st", st);
				int m = score(s, f, "bm.fmode"); t.putInt("mode", m == Integer.MIN_VALUE ? 0 : m);
				int sp = Integer.MIN_VALUE;                                // (its signature move: the sooner of its two, in ticks; 0 ready)
				for (String o : new String[]{"bm.kcd1", "bm.kcd2"}) { int v = score(s, f, o); if (v != Integer.MIN_VALUE) sp = sp == Integer.MIN_VALUE ? Math.max(0, v) : Math.min(sp, Math.max(0, v)); }
				if (sp != Integer.MIN_VALUE) t.putInt("sp", sp);
				int busy = score(s, f, "bm.ksg"); if (busy != Integer.MIN_VALUE && busy > 0) t.putBoolean("sg", true);
				for (String[] c : i.charge()) {                            // (a charge: the first that counts now)
					if (!c[1].isEmpty() && c[1].startsWith("tag:") && !f.entityTags().contains(c[1].substring(4))) continue;
					int v = score(s, f, c[0]);
					if (v != Integer.MIN_VALUE) { t.putInt("ch", Math.max(0, Math.min(100, v))); break; }
				}
				if (foc != null && f.getTarget() != null && f.getTarget().getUUID().equals(foc.who())) t.putBoolean("ord", true);
				list.add(t);
			}
			CompoundTag msg = new CompoundTag();
			msg.putString("screen", "crew");
			msg.put("f", list);
			if (foc != null) msg.putInt("foc", (int) ((foc.until - now) / 20));
			Long r = RALLIED.get(p.getUUID());
			if (r != null && r > now) msg.putInt("rally", (int) ((r - now + 19) / 20));
			ServerPlayNetworking.send(p, new BmPayload.ToClient(msg));
		}
	}

	// ================================================================ your orders
	public static void command(MinecraftServer s, ServerPlayer p, CompoundTag t) {
		String c = t.getStringOr("c", "");
		List<TamableAnimal> fs = mine(p, NEAR);
		long now = s.overworld().getGameTime();
		switch (c) {
			case "attack" -> {
				Entity e = p.level().getEntity(t.getIntOr("id", -1));
				if (!(e instanceof LivingEntity le) || fs.isEmpty() || le.distanceToSqr(p) > 48 * 48 || !FollowerAI.okFor(p, le)) {
					say(p, fs.isEmpty() ? "None of your followers are near." : "Look at a mob to set them on it.", 0xAAAAAA); return;
				}
				FOCUS.put(p.getUUID(), new Focus(le.getUUID(), now + FOCUS_T));
				for (TamableAnimal f : fs) if (!f.isOrderedToSit()) f.setTarget(le);
				// (Wraithfire Emma's mark, as your own blow sets it)
				run(s, p, "scoreboard players operation #me bm.pid = @s bm.pid", "execute as " + le.getStringUUID() + " run function bm:p130/mark1");
				if (p.level() instanceof ServerLevel sl)
					sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, le.getX(), le.getY() + le.getBbHeight() + 0.3, le.getZ(), 12, 0.25, 0.15, 0.25, 0.05);
				p.level().playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.PLAYERS, 0.4f, 0.6f);
				say(p, "⚔ Get " + le.getName().getString() + "!", 0xFF7A5A);
			}
			case "hold" -> {
				boolean any = fs.stream().anyMatch(f -> HOLD.containsKey(f.getUUID()));
				if (any) { for (TamableAnimal f : fs) HOLD.remove(f.getUUID()); say(p, "▶ Follow me.", 0x7AD0FF); return; }
				int n = 0;
				for (TamableAnimal f : fs) if (!f.isOrderedToSit()) { HOLD.put(f.getUUID(), f.position()); f.getNavigation().stop(); n++; }
				say(p, n == 0 ? "None of your followers are standing near to hold." : "■ Hold here. (Again, or Regroup: follow me.)", 0xFFD060);
			}
			case "regroup" -> {
				FOCUS.remove(p.getUUID());
				for (TamableAnimal f : fs) { HOLD.remove(f.getUUID()); if (f.getTarget() != null) f.setTarget(null); }
				if (p.entityTags().contains("bm.pwc")) { run(s, p, "function bm:p179/w/recall"); return; }
				int n = 0;
				for (TamableAnimal f : fs) {
					if (f.isOrderedToSit()) continue;
					n++;
					if (f.distanceToSqr(p) > 16 * 16) f.tryToTeleportToOwner();
					else f.getNavigation().moveTo(p, 1.3);
				}
				say(p, n == 0 ? "None of your followers are out to regroup." : "↺ Regroup!", 0x9AE87A);
			}
			case "special" -> {
				Long r = RALLIED.get(p.getUUID());
				if (r != null && r > now) { say(p, "Rally again in " + (r - now + 19) / 20 + " s.", 0xAAAAAA); return; }
				int n = 0;
				for (TamableAnimal f : fs) {
					if (f.isOrderedToSit() || f.distanceToSqr(p) > 32 * 32) continue;
					boolean has = false;
					for (String o : new String[]{"bm.kcd1", "bm.kcd2"}) {
						if (score(s, f, o) != Integer.MIN_VALUE) { has = true; run(s, p, "scoreboard players set " + f.getStringUUID() + " " + o + " 0"); }
					}
					if (has) n++;
				}
				if (n == 0) { say(p, "None of your followers near have a signature move.", 0xAAAAAA); return; }
				RALLIED.put(p.getUUID(), now + RALLY_T);
				p.level().playSound(null, p.blockPosition(), SoundEvents.RAID_HORN.value(), SoundSource.PLAYERS, 0.35f, 1.6f);
				say(p, "✦ Rally! Signature moves ready.", 0xFFE070);
			}
			default -> {}
		}
	}

	/** (hold) a follower's post, or null */
	public static Vec3 post(TamableAnimal f) { return HOLD.get(f.getUUID()); }
	/** (attack) the one its owner set it on, while the order stands */
	static LivingEntity ordered(ServerPlayer p) {
		Focus foc = FOCUS.get(p.getUUID());
		if (foc == null) return null;
		Entity e = ((ServerLevel) p.level()).getEntity(foc.who());
		if (!(e instanceof LivingEntity le) || !le.isAlive()) { FOCUS.remove(p.getUUID()); return null; }
		return le;
	}
	/** calling a follower (the datapack's own summon) ends its hold */
	public static void release(TamableAnimal f) { HOLD.remove(f.getUUID()); }

	static void say(ServerPlayer p, String s, int col) {
		p.sendOverlayMessage(Component.literal(s).withStyle(st -> st.withColor(col)));
	}

	static void run(MinecraftServer s, ServerPlayer p, String... cmds) {
		var src = s.createCommandSourceStack().withSuppressedOutput();
		for (String c : cmds) s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at @s run " + c);
	}

	static BlockPos at(Vec3 v) { return BlockPos.containing(v); }
}
