package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.List;

/**
 * 8.0j: WARDS — Zorp's Hard-Mode Vorn Signal Jammer & Expanded Golden Cross Protections.
 *
 * VORN SIGNAL JAMMER (vorn_jammer, sold by Zorp in Hard Mode):
 *  - Placeable (Sneak + right-click on block): 64-block safe radius blocking Elite Vorn,
 *    Invasion Night UFOs (Scouts, Warships, Siegebreakers, Harvesters, Motherships),
 *    Vorn Troopers, Bioengineered mobs, Vorn Invasion bosses, and Brood-Mires.
 *  - Right-click placed jammer to rotate 45 degrees; punch to pick back up.
 *  - Rat Pack compatible (Passives tab): portable safety from Elite Vorn & Invasion Night
 *    Vorn UFOs / custom mobs; holding or attaching while an Elite Vorn is idle makes it flee.
 *  - Once an Elite Vorn battle has initiated, neither placed, held, nor packed jammers stop it.
 *
 * GOLDEN CROSS (golden_cross, expanded):
 *  - Placed (64-block safe radius) or on Rat Pack:
 *      * Prevents Dread Shadows from spawning (and makes idle Dread Shadows flee when held/packed;
 *        never affects an active battle).
 *      * Grants safety from Blood Moon mobs on Blood Moon nights and prevents spawning of any
 *        Blood Moon mobs, Blood Moon surge mobs, or Blood Moon bosses (Monstrosity / Herald).
 *      * Prevents Dread mobs (bm.dread) and natural Dread Mires from spawning — only Elites
 *        and Champions (plus regular mobs) can spawn near the player when on the Rat Pack.
 *      * Still only repels Dread Night Stalkers when physically placed down.
 */
public final class Wards {
	private Wards() {}

	public static final String JAMMER = "vorn_jammer";
	public static final String DISPLAY_TAG = "bm.vjd";
	public static final String HIT_TAG = "bm.vji";
	public static final double SAFE_RADIUS = 64.0;

	/** Creates a Vorn Signal Jammer item stack (Hard Mode exclusive from Zorp). */
	public static ItemStack jammer(int count) {
		ItemStack it = new ItemStack(Items.PAPER, Math.max(1, count));
		it.set(DataComponents.MAX_STACK_SIZE, 16);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", JAMMER));
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		it.set(DataComponents.CUSTOM_NAME, Component.literal("Vorn Signal Jammer")
			.withStyle(s -> s.withColor(0x6AFFC8).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("Donadian frequency scramble — the Vorn hive hates it.").withStyle(s -> s.withColor(0xA8E8D8).withItalic(false)),
			Component.literal("Sneak + use on a block: place (64-block Vorn safe zone).").withStyle(s -> s.withColor(0x7DFF6A).withItalic(false)),
			Component.literal("Blocks Elite Vorn, Invasion UFOs & custom Vorn mobs.").withStyle(s -> s.withColor(0x7DFF6A).withItalic(false)),
			Component.literal("Attach to Rat Pack for portable Invasion & Elite Vorn safety.").withStyle(s -> s.withColor(0xFFE08A).withItalic(false)),
			Component.literal("Right-click placed jammer to rotate; punch to pick up.").withStyle(s -> s.withColor(0x9A9A9A).withItalic(false)),
			Component.literal("Hard Mode exclusive — from Zorp.").withStyle(s -> s.withColor(0x6A6A6A).withItalic(false))
		)));
		CompoundTag cd = new CompoundTag();
		cd.putString("bm", JAMMER);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(cd));
		return it;
	}

	static void init() {
		Present.watch("bm.gcd", DISPLAY_TAG);

		// 1. Place Vorn Signal Jammer (Sneak + right-click on block)
		UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel lv) || p.isSpectator()) {
				return InteractionResult.PASS;
			}
			if (!p.isShiftKeyDown()) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem();
			if (!JAMMER.equals(ChaosGem.bmId(held))) return InteractionResult.PASS;

			BlockPos place = hit.getBlockPos().relative(hit.getDirection());
			if (!lv.getBlockState(place).getCollisionShape(lv, place).isEmpty()) {
				return InteractionResult.PASS;
			}
			if (!lv.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(place).inflate(0.4), e -> e.entityTags().contains(DISPLAY_TAG)).isEmpty()) {
				p.sendOverlayMessage(Component.literal("There's already a Vorn Signal Jammer here.").withColor(0x6AFFC8));
				return InteractionResult.SUCCESS;
			}

			Vec3 center = Vec3.atBottomCenterOf(place);
			float yaw = Math.round(p.getYRot() / 45.0f) * 45.0f;

			Display.ItemDisplay disp = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT);
			Interaction box = EntityTypes.INTERACTION.create(lv, EntitySpawnReason.EVENT);
			if (disp == null || box == null) return InteractionResult.PASS;

			ItemStack visual = new ItemStack(Items.PAPER);
			visual.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", JAMMER));
			disp.setPos(center.x, center.y + 0.5, center.z);
			disp.setYRot(yaw);
			disp.setItemStack(visual);
			disp.setItemTransform(ItemDisplayContext.FIXED);
			disp.addTag(DISPLAY_TAG);
			disp.addTag("bm.seen");
			DisplayAccess da = (DisplayAccess) disp;
			da.bm$setTransformation(new Transformation(new Vector3f(0, 0, 0), new Quaternionf(), new Vector3f(1.05f, 1.05f, 1.05f), new Quaternionf()));
			da.bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
			da.bm$setView(3.0f);
			lv.addFreshEntity(disp);

			box.setPos(center.x, center.y, center.z);
			box.addTag(HIT_TAG);
			box.addTag("bm.seen");
			lv.addFreshEntity(box);
			// Size the Interaction hitbox neatly around the jammer (0.75w x 1.05h)
			Shadows.runAs(box, "data merge entity @s {width:0.75f,height:1.05f}");

			if (!p.isCreative()) held.consume(1, p);
			lv.playSound(null, center.x, center.y + 0.5, center.z, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7f, 1.55f);
			lv.sendParticles(new DustParticleOptions(0x42F7C6, 1.4f), center.x, center.y + 0.6, center.z, 22, 0.35, 0.4, 0.35, 0);
			lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, center.x, center.y + 0.8, center.z, 12, 0.25, 0.3, 0.25, 0.08);
			p.sendOverlayMessage(Component.literal("Placed Vorn Signal Jammer (64-block Vorn & Invasion safe zone).").withColor(0x6AFFC8));
			return InteractionResult.SUCCESS;
		});

		// 2. Rotate placed Vorn Signal Jammer 45 degrees on right-click
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel lv)) {
				return InteractionResult.PASS;
			}
			if (!(target instanceof Interaction) || !target.entityTags().contains(HIT_TAG)) return InteractionResult.PASS;
			Display.ItemDisplay disp = findPairedDisplay(lv, target);
			if (disp == null) return InteractionResult.PASS;
			disp.setYRot((disp.getYRot() + 45.0f) % 360.0f);
			lv.playSound(null, disp.getX(), disp.getY(), disp.getZ(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 0.6f, 1.6f);
			p.sendOverlayMessage(Component.literal("Rotated Vorn Signal Jammer.").withColor(0x6AFFC8));
			return InteractionResult.SUCCESS;
		});

		// 3. Pick up placed Vorn Signal Jammer on punch
		AttackEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || !(player instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel lv)) {
				return InteractionResult.PASS;
			}
			if (!(target instanceof Interaction) || !target.entityTags().contains(HIT_TAG)) return InteractionResult.PASS;
			Display.ItemDisplay disp = findPairedDisplay(lv, target);
			Vec3 at = target.position().add(0, 0.5, 0);
			if (disp != null) disp.discard();
			target.discard();
			if (!p.isCreative()) {
				ItemStack ret = jammer(1);
				if (!p.getInventory().add(ret)) Life.give(p, ret);
			}
			lv.playSound(null, at.x, at.y, at.z, SoundEvents.BEACON_DEACTIVATE, SoundSource.BLOCKS, 0.75f, 1.4f);
			lv.sendParticles(new DustParticleOptions(0x42F7C6, 1.2f), at.x, at.y, at.z, 12, 0.25, 0.25, 0.25, 0);
			p.sendOverlayMessage(Component.literal("Picked up Vorn Signal Jammer.").withColor(0x6AFFC8));
			return InteractionResult.SUCCESS;
		});
	}

	private static Display.ItemDisplay findPairedDisplay(ServerLevel lv, Entity hit) {
		Display.ItemDisplay best = null;
		double bd = Double.MAX_VALUE;
		for (Display.ItemDisplay d : lv.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(hit.position(), hit.position()).inflate(1.3), e -> e.entityTags().contains(DISPLAY_TAG))) {
			double dist = d.distanceToSqr(hit);
			if (dist < bd) { bd = dist; best = d; }
		}
		return best;
	}

	// ================================================================ ward queries
	public static boolean hasPackedCross(ServerPlayer p) { return Tethers.hasPackedCross(p); }
	public static boolean hasPackedJammer(ServerPlayer p) { return Tethers.hasPackedJammer(p); }
	public static boolean holdsJammer(ServerPlayer p) { return Tethers.holdsJammer(p); }

	public static boolean nearPlacedCross(ServerLevel lv, Vec3 at, double r) {
		double r2 = r * r;
		for (Entity e : Present.watched("bm.gcd")) {
			if (e.level() == lv && !e.isRemoved() && e.position().distanceToSqr(at) <= r2) return true;
		}
		return false;
	}

	public static boolean nearPlacedJammer(ServerLevel lv, Vec3 at, double r) {
		double r2 = r * r;
		for (Entity e : Present.watched(DISPLAY_TAG)) {
			if (e.level() == lv && !e.isRemoved() && e.position().distanceToSqr(at) <= r2) return true;
		}
		return false;
	}

	/** True if a position is protected by a Golden Cross (placed within 64 blocks OR a player within 64 blocks has one on their Rat Pack). */
	public static boolean crossSafe(ServerLevel lv, Vec3 at) {
		if (nearPlacedCross(lv, at, SAFE_RADIUS)) return true;
		double r2 = SAFE_RADIUS * SAFE_RADIUS;
		for (ServerPlayer p : lv.players()) {
			if (!p.isSpectator() && p.isAlive() && p.position().distanceToSqr(at) <= r2 && hasPackedCross(p)) return true;
		}
		return false;
	}

	public static boolean crossSafe(ServerPlayer p) {
		return p != null && p.level() instanceof ServerLevel lv && (hasPackedCross(p) || nearPlacedCross(lv, p.position(), SAFE_RADIUS));
	}

	/** True if a position is protected by a Vorn Signal Jammer (placed within 64 blocks OR a player within 64 blocks has one on their Rat Pack). */
	public static boolean vornSafe(ServerLevel lv, Vec3 at) {
		if (nearPlacedJammer(lv, at, SAFE_RADIUS)) return true;
		double r2 = SAFE_RADIUS * SAFE_RADIUS;
		for (ServerPlayer p : lv.players()) {
			if (!p.isSpectator() && p.isAlive() && p.position().distanceToSqr(at) <= r2 && hasPackedJammer(p)) return true;
		}
		return false;
	}

	public static boolean vornSafe(ServerPlayer p) {
		return p != null && p.level() instanceof ServerLevel lv && (hasPackedJammer(p) || nearPlacedJammer(lv, p.position(), SAFE_RADIUS));
	}

	// ================================================================ datapack spawn gate (CallFunctionMixin)
	/** Returns true to cancel a datapack spawn/conversion function when warded by a Golden Cross or Vorn Signal Jammer. */
	public static boolean gate(Identifier fnId, CommandSourceStack c) {
		if (fnId == null || !"bm".equals(fnId.getNamespace())) return false;
		ServerLevel lv = c.getLevel();
		if (lv == null) return false;
		String fn = fnId.getPath();
		Vec3 pos = c.getPosition();
		Entity ent = c.getEntity();

		// ---- Golden Cross: Blood Moon mobs & bosses + Dread mobs & natural Dread Mires (Elites & Champions remain unaffected)
		if (fn.equals("p19/surge_roll") || fn.equals("p19/surge") || fn.equals("p19/surge_at")
			|| fn.equals("monst/spawn")
			|| fn.equals("p246/roll")
			|| fn.startsWith("mobs/blood/")
			|| fn.startsWith("p176/broll/")) {
			return crossSafe(lv, pos);
		}
		if (fn.startsWith("p176/mk/")) {
			// Allow operator /function bm:admin/dread_* (tagged bm.dnew), block natural Dread mob conversions when Golden Cross ward is active
			if (ent != null && ent.entityTags().contains("bm.dnew")) return false;
			return crossSafe(lv, pos);
		}

		// ---- Vorn Signal Jammer: Invasion Night UFOs, custom Vorn mobs, Bioengineered mobs, Invasion bosses & Brood-Mires
		if (fn.equals("p32/inv/surge") || fn.equals("p32/inv/boss_pick")
			|| fn.startsWith("p32/bio/roll_")
			|| fn.equals("p258/roll") || fn.equals("p258/inv/try") || fn.equals("p258/inv/drop")) {
			return vornSafe(lv, pos);
		}
		if (fn.equals("p32/spawn/trooper") || fn.equals("p32/spawn/saucer") || fn.equals("p32/spawn/bigslime") || fn.equals("p32/spawn/bphantom")) {
			// Block Invasion Night Vorn mob spawns in warded areas (while leaving operator commands untouched)
			if (!(ent instanceof ServerPlayer) && Nightfall.which(lv.getServer()).equals("invasion") && vornSafe(lv, pos)) {
				return true;
			}
		}
		return false;
	}

	// ================================================================ ambient pulse & night safety tick
	static void tick(MinecraftServer s) {
		// Ambient Donadian frequency pulse on placed jammers
		if (Life.now % 20 == 11) {
			for (Entity e : Present.watched(DISPLAY_TAG)) {
				if (!(e.level() instanceof ServerLevel lv) || e.isRemoved()) continue;
				Vec3 at = e.position();
				boolean viewed = false;
				for (ServerPlayer q : lv.players()) {
					if (q.position().distanceToSqr(at) < 36.0 * 36.0) { viewed = true; break; }
				}
				if (!viewed) continue;
				lv.sendParticles(new DustParticleOptions(0x42F7C6, 1.0f), at.x, at.y + 0.45, at.z, 3, 0.22, 0.18, 0.22, 0);
			}
		}

		if (Life.now % 10 != 4) return;
		String night = Nightfall.which(s);
		if (!night.equals("blood") && !night.equals("invasion")) return;

		ServerLevel ow = s.overworld();
		if (ow == null) return;

		// Blood Moon safety: Blood Moon mobs & Blood Moon bosses won't target or close in on a Golden Cross-warded player
		// (Never interferes with active Dread Shadow or Elite Vorn duels!)
		if (night.equals("blood")) {
			for (ServerPlayer p : ow.players()) {
				if (p.isSpectator() || !p.isAlive() || !crossSafe(p)) continue;
				for (Mob m : ow.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(28), e -> e.isAlive() && isBloodMoonMob(e))) {
					if (m.getTarget() == p) m.setTarget(null);
					if (m.distanceToSqr(p) < 12.0 * 12.0) {
						Vec3 away = m.position().subtract(p.position()).multiply(1, 0, 1);
						if (away.lengthSqr() > 0.01) {
							away = away.normalize().scale(0.45);
							m.setDeltaMovement(away.x, Math.max(m.getDeltaMovement().y, 0.12), away.z);
							m.needsSync = true;
						}
					}
				}
			}
		}

		// Invasion Night safety: Vorn UFOs & custom Vorn mobs won't target or harass a Vorn Signal Jammer-warded player
		// (Never interferes with active Elite Vorn duels!)
		if (night.equals("invasion")) {
			for (ServerPlayer p : ow.players()) {
				if (p.isSpectator() || !p.isAlive() || !vornSafe(p)) continue;
				for (Mob m : ow.getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(32), e -> e.isAlive() && isInvasionVornMob(e))) {
					if (m.getTarget() == p) m.setTarget(null);
					if (m.distanceToSqr(p) < 14.0 * 14.0) {
						Vec3 away = m.position().subtract(p.position()).multiply(1, 0, 1);
						if (away.lengthSqr() > 0.01) {
							away = away.normalize().scale(0.45);
							m.setDeltaMovement(away.x, Math.max(m.getDeltaMovement().y, 0.12), away.z);
							m.needsSync = true;
						}
					}
				}
			}
		}
	}

	private static boolean isBloodMoonMob(Mob m) {
		var t = m.entityTags();
		if (t.contains(Shadows.HOST) || t.contains(Elites.HOST) || t.contains("bm.claimed")) return false;
		return t.contains("bm.blood") || t.contains("bm.surge_mob") || t.contains("bm.monstrosity") || t.contains("bm.herald");
	}

	private static boolean isInvasionVornMob(Mob m) {
		var t = m.entityTags();
		if (t.contains(Elites.HOST) || t.contains(Shadows.HOST) || t.contains("bm.bxtame")) return false;
		return t.contains("bm.vorn") || t.contains("bm.vsauc") || t.contains("bm.vtroop") || t.contains("bm.bio") || t.contains("bm.vboss") || t.contains("bm.bmire");
	}
}
