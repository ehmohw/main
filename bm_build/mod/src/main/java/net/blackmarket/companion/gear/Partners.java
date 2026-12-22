package net.blackmarket.companion.gear;

import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.life.Allies;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 3.6d: WHO YOU BRING DECIDES WHAT YOU WEAR. The owner: the final boss's set "really rules the hard mode end-game. I don't necessarily want to nerf it ...
 * Any suggestions on how to balance it and bring value to using other sets?" - and then "Implement your fixes". So nothing's weaker, and:
 *   PARTNERS   a full set, with a follower it suits at your side (24 blocks), wakes something between the two of you that no other set has. (The Regalia
 *              has had its own since 2.7: Apophiss beside you, Resistance II and Regeneration II.)
 *   THE CROWN  Apophiss's Unbound Crown was the whole Regalia by itself. It still is; but worn with three pieces of another set it's that set's fourth
 *              piece instead, and that set wakes - one at a time, not both. (CallFunctionMixin answers the pack's own "is it worn whole?" for it.)
 */
public final class Partners {
	private Partners() {}

	enum Do { GUARD, MEND, GUNS, ORE, FORTUNE, SHADE, TIDE, CHARGE, REAP, NIGHT, TALE, DAWN, STARS, HUSH, GAME }
	record Duo(Do what, List<String> who, String names, String says) {}
	private static final Map<String, Duo> BY = new HashMap<>();
	private static void duo(Do d, String who, String names, String says, String... sets) { Duo x = new Duo(d, List.of(who.split(" ")), names, says); for (String s : sets) BY.put(s, x); }
	static {
		duo(Do.GUARD, "leo", "Leo", "he takes a hit meant for you (every 20 s).", "tidewarden");
		duo(Do.MEND, "emma", "Emma", "she mends you and your whole crew.", "pearlguard");
		duo(Do.GUNS, "zib vexis", "Zib or Vexis", "they fire with you, every 3 s.", "starforged", "warplate");
		duo(Do.ORE, "dennis", "Dennis", "one ore in three gives double.", "architect", "mason");
		duo(Do.FORTUNE, "pearl ratking gem", "Pearlman or the Rat King", "Luck II, and kills can drop emeralds.", "lucky", "smuggler", "kingpin");
		duo(Do.SHADE, "cecil", "Cecil", "crouch, and monsters forget you.", "shadowstep", "umbral");
		duo(Do.TIDE, "bones ava tul", "Bones, Ava or Tullius", "Strength and Regeneration in water or rain.", "tidecaller", "leviathan");
		duo(Do.CHARGE, "bloo", "Bloo", "Strength, and foes near you slow.", "juggernaut", "bastion");
		duo(Do.REAP, "demo kw", "Democratus or KillerWatt", "every kill gives back 2 hearts.", "crimson", "sanguine");
		duo(Do.NIGHT, "count batty", "the Count or Batty", "by night, Speed II and Regeneration.", "vampire", "nosferatu", "vhunter");
		duo(Do.TALE, "capshun kettle", "Mr. Capshun or Kettle", "a hero's Strength and Haste.", "hero", "deity");
		duo(Do.DAWN, "lightbringer", "the Lightbringer", "Strength, and the undead near you burn.", "solar");
		duo(Do.STARS, "don zib glitch", "Donado, Zib or Glitch", "Speed II, and no fall hurts you.", "xenoplate", "hunter");
		duo(Do.HUSH, "sovereign keeper", "the Sovereign or the Keeper", "monsters near you are Weakened.", "eldritch");
		duo(Do.GAME, "pxemma pxleo pxcecil", "an 8-bit friend", "Speed, Haste and a higher jump.", "plumber", "bomber");
	}

	/** (the tooltip) */
	public static List<String> describe(String set) {
		if ("conqueror".equals(set)) return List.of("With Apophiss beside you: Resistance II,", "Regeneration II.");
		Duo d = BY.get(set);
		return d == null ? List.of() : List.of("With " + d.names + " beside you:", d.says);
	}

	// ------------------------------------------------------------------------------------------------------------------- the crown
	private static final EquipmentSlot[] REST = { EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET };

	public static boolean crown(ItemStack st) {
		CustomData cd = st.isEmpty() ? null : st.get(DataComponents.CUSTOM_DATA);
		return cd != null && cd.copyTag().getStringOr("bm", "").equals("apo_unbound_crown");
	}

	/** the other set three pieces of which p wears under the Unbound Crown, or null */
	static String joined(LivingEntity p) {
		if (!crown(p.getItemBySlot(EquipmentSlot.HEAD))) return null;
		String s = null;
		for (EquipmentSlot sl : REST) { String t = Kit.bmSet(p.getItemBySlot(sl)); if (t == null || s != null && !s.equals(t)) return null; s = t; }
		return "conqueror".equals(s) ? null : s;
	}

	/** (CallFunctionMixin) the pack asks whether p wears a set whole: 1 or 0 when the crown decides it, null when it doesn't */
	public static Integer whole(String fn, ServerPlayer p) {
		String s;
		if (fn.startsWith("sets/has/")) s = fn.substring(9);
		else if (fn.equals("p2/sets/has/conqueror")) return joined(p) != null ? 0 : null;
		else if (fn.startsWith("p202/set/has_")) s = fn.substring(13);
		else return null;
		return s.equals(joined(p)) ? 1 : null;
	}

	// ------------------------------------------------------------------------------------------------------------------- the partners
	private record Now(Duo duo, TamableAnimal f) {}
	private static final Map<UUID, Now> NOW = new HashMap<>();
	private static final Map<UUID, Long> GUARD = new HashMap<>();

	private static Duo with(ServerPlayer p, Do d) { Now n = NOW.get(p.getUUID()); return n != null && n.duo.what == d && n.f.isAlive() ? n.duo : null; }

	public static void init() {
		ServerTickEvents.END_SERVER_TICK.register(s -> {
			if (s.getTickCount() % 20 != 11) return;
			NOW.keySet().removeIf(u -> s.getPlayerList().getPlayer(u) == null);
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				Now was = NOW.remove(p.getUUID());
				if (!p.isAlive() || p.isSpectator()) continue;
				String set = Kit.setOf(p);
				if (set == null) continue;
				ServerLevel l = (ServerLevel) p.level();
				// (three sets whose bonus the pack gives without asking first: under the crown, given from here)
				if (joined(p) != null) {
					String fn = set.equals("tidewarden") || set.equals("pearlguard") ? "p202/set/" + set : List.of("hunter", "bomber", "plumber", "vhunter").contains(set) ? "p216/set/" + set : null;
					if (fn != null) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "execute as " + p.getStringUUID() + " at @s run function bm:" + fn);
				}
				Duo d = BY.get(set);
				if (d == null) continue;
				for (TamableAnimal f : Crew.mine(p, 24)) {
					var i = Crew.info(f);
					if (i == null || !d.who.contains(i.key())) continue;
					NOW.put(p.getUUID(), new Now(d, f));
					if (was == null || was.duo != d) { Kit.bar(p, "✦ " + d.names + ": " + d.says, 0xFFD88A); Kit.fx(l, ParticleTypes.END_ROD, f.position().add(0, 1, 0), 14, 0.4, 0.05); }
					second(p, l, d, f, s.getTickCount() / 20);
					break;
				}
			}
		});
		PlayerBlockBreakEvents.AFTER.register((level, player, pos, state, be) -> {
			if (!(player instanceof ServerPlayer p) || !(level instanceof ServerLevel l) || p.isCreative() || with(p, Do.ORE) == null) return;
			String id = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();
			if (!id.endsWith("_ore") && !id.equals("ancient_debris") || p.getRandom().nextInt(3) != 0 || !p.hasCorrectToolForDrops(state)) return;
			for (ItemStack st : Block.getDrops(state, l, pos, be, p, p.getMainHandItem()))
				if (!(st.getItem() instanceof net.minecraft.world.item.BlockItem)) Block.popResource(l, pos, st);       // (never the ore itself: silk-touched, it could be mined for ever)
			Kit.fx(l, ParticleTypes.WAX_ON, Vec3.atCenterOf(pos), 10, 0.4, 0.05);
		});
		ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
			if (!(src.getEntity() instanceof ServerPlayer p) || !(e instanceof Enemy) || !(e.level() instanceof ServerLevel l)) return;
			if (with(p, Do.REAP) != null) { p.heal(4); Kit.fx(l, ParticleTypes.DAMAGE_INDICATOR, p.position().add(0, 1, 0), 6, 0.4, 0.05); }
			if (with(p, Do.FORTUNE) != null && p.getRandom().nextInt(6) == 0) Block.popResource(l, e.blockPosition(), new ItemStack(Items.EMERALD));
		});
	}

	private static void give(LivingEntity e, Holder<MobEffect> what, int lv) { e.addEffect(new MobEffectInstance(what, 50, lv, true, false, true)); }

	private static void second(ServerPlayer p, ServerLevel l, Duo d, TamableAnimal f, int t) {
		switch (d.what) {
			case MEND -> { if (t % 4 == 0) { p.heal(1); for (TamableAnimal o : Crew.mine(p, 16)) if (o.getHealth() < o.getMaxHealth()) { o.heal(3); Kit.fx(l, ParticleTypes.HEART, o.position().add(0, 1.4, 0), 1, 0.2, 0); } } }
			case GUNS -> {
				if (t % 3 != 0) return;
				LivingEntity foe = null;
				for (LivingEntity e : Kit.foesNear(l, p.position(), 14)) if (f.hasLineOfSight(e) && (e == p.getLastHurtMob() || e instanceof Mob m && m.getTarget() == p) && (foe == null || e.distanceToSqr(f) < foe.distanceToSqr(f))) foe = e;
				if (foe == null) return;
				Vec3 a = f.position().add(0, 1.2, 0), b = foe.position().add(0, foe.getBbHeight() / 2, 0);
				for (int i = 0; i <= 14; i++) { Vec3 c = a.lerp(b, i / 14.0); l.sendParticles(ParticleTypes.ELECTRIC_SPARK, c.x, c.y, c.z, 1, 0, 0, 0, 0); }
				Kit.sound(l, a, SoundEvents.BEACON_POWER_SELECT, 0.5f, 2f);
				Kit.hit(p, foe, 8, true);
			}
			case FORTUNE -> give(p, MobEffects.LUCK, 1);
			case SHADE -> { if (p.isShiftKeyDown()) for (Mob m : l.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(24), m -> m.getTarget() == p && Kit.hostile(m) && m.distanceTo(p) > 5 && !m.entityTags().contains("bm.boss"))) m.setTarget(null); }
			case TIDE -> { if (p.isInWaterOrRain()) { give(p, MobEffects.STRENGTH, 0); give(p, MobEffects.REGENERATION, 0); } }
			case CHARGE -> { give(p, MobEffects.STRENGTH, 0); for (LivingEntity e : Kit.foesNear(l, p.position(), 5)) give(e, MobEffects.SLOWNESS, 0); }
			case NIGHT -> { if (l.isDarkOutside()) { give(p, MobEffects.SPEED, 1); give(p, MobEffects.REGENERATION, 0); } }
			case TALE -> { give(p, MobEffects.STRENGTH, 0); give(p, MobEffects.HASTE, 0); }
			case DAWN -> { give(p, MobEffects.STRENGTH, 0); for (LivingEntity e : Kit.foesNear(l, p.position(), 6)) if (e.getType().builtInRegistryHolder().is(EntityTypeTags.UNDEAD)) e.igniteForSeconds(2); }
			case STARS -> give(p, MobEffects.SPEED, 1);
			case HUSH -> { for (LivingEntity e : Kit.foesNear(l, p.position(), 8)) give(e, MobEffects.WEAKNESS, 0); }
			case GAME -> { give(p, MobEffects.SPEED, 0); give(p, MobEffects.HASTE, 0); give(p, MobEffects.JUMP_BOOST, 1); }
			default -> {}
		}
	}

	/** (Kit.dodge) true: this blow never reaches p */
	static boolean guard(ServerPlayer p, DamageSource src, float amount) {
		if (with(p, Do.STARS) != null && src.is(net.minecraft.tags.DamageTypeTags.IS_FALL)) return true;
		if (amount < 4 || !(src.getEntity() instanceof LivingEntity by) || with(p, Do.GUARD) == null) return false;
		long t = Kit.now();
		if (t < GUARD.getOrDefault(p.getUUID(), 0L)) return false;
		GUARD.put(p.getUUID(), t + 400);
		TamableAnimal leo = NOW.get(p.getUUID()).f;
		ServerLevel l = (ServerLevel) p.level();
		Kit.fx(l, ParticleTypes.CRIT, p.position().add(0, 1.2, 0), 16, 0.4, 0.2);
		Kit.sound(l, p.position(), SoundEvents.SHIELD_BLOCK.value(), 1f, 0.9f);
		Allies.guarded(leo, by, p);
		return true;
	}
}
