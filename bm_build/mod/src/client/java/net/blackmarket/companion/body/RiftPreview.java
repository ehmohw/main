package net.blackmarket.companion.body;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 3.5j: CLIENT-SIDE 3D HOLOGRAPHIC END PORTAL PREVIEW FOR POCKET RIFT.
 * Whenever you hold the Pocket Rift (charges > 0), renders a crisp holographic 5x5 End Portal preview right in the world:
 *  - 12 End Portal Frame outlines (glowing teal-cyan with green Eye-of-Ender pips when clear; bright crimson-red on any obstructed block)
 *  - 9 shimmering End Portal interior tiles (cyan/violet glow at Y+0.78)
 *  - Bright gold-teal pulsing corner pillars when locked (after 1st click, awaiting 2nd click confirmation!)
 * Client-only particles — visible only to you, zero server entities, zero lag.
 */
public final class RiftPreview {
	private RiftPreview() {}

	private static BlockPos locked;
	private static int tick;

	private static final DustParticleOptions FRAME_OK = new DustParticleOptions(0x4FD6C4, 1.05f);
	private static final DustParticleOptions FRAME_LOCK = new DustParticleOptions(0x70FFE8, 1.25f);
	private static final DustParticleOptions EYE_OK = new DustParticleOptions(0x70FF80, 0.85f);
	private static final DustParticleOptions EYE_LOCK = new DustParticleOptions(0xFFE060, 1.0f);
	private static final DustParticleOptions PORTAL_IN = new DustParticleOptions(0x40A8FF, 0.9f);
	private static final DustParticleOptions PORTAL_VOID = new DustParticleOptions(0x9040FF, 0.85f);
	private static final DustParticleOptions BLOCKED = new DustParticleOptions(0xFF2848, 1.35f);

	public static void update(CompoundTag t) {
		if (t.getBooleanOr("locked", false)) {
			locked = new BlockPos(t.getIntOr("x", 0), t.getIntOr("y", 0), t.getIntOr("z", 0));
		} else {
			locked = null;
		}
	}

	public static void clear() { locked = null; }

	public static void tick(ClientLevel level) {
		tick++;
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) { locked = null; return; }
		ItemStack held = mc.player.getMainHandItem();
		if (!isPocketRift(held)) { locked = null; return; }
		if (chargesOf(held) <= 0) { locked = null; return; }
		if (mc.player.isShiftKeyDown() && locked == null) return;
		if (tick % 2 != 0) return;

		boolean isLocked = locked != null;
		BlockPos c = isLocked ? locked : targetCenter(mc.player);
		double yBase = c.getY() + 0.08;
		double yTop = c.getY() + 0.82;

		// 1. Draw all 12 End Portal Frame block holograms
		DustParticleOptions frameCol = isLocked ? FRAME_LOCK : FRAME_OK;
		DustParticleOptions eyeCol = isLocked ? EYE_LOCK : EYE_OK;
		int phase = (tick / 2) % 4;
		for (int dx = -2; dx <= 2; dx++) {
			for (int dz = -2; dz <= 2; dz++) {
				boolean isFrame = (Math.abs(dx) == 2 && Math.abs(dz) <= 1) || (Math.abs(dz) == 2 && Math.abs(dx) <= 1);
				boolean isInner = Math.abs(dx) <= 1 && Math.abs(dz) <= 1;
				if (!isFrame && !isInner) continue;

				BlockPos bp = c.offset(dx, 0, dz);
				boolean ok = isRiftOk(level.getBlockState(bp));
				double x0 = bp.getX(), z0 = bp.getZ();

				if (!ok) {
					// Bright crimson warning box + rising red spark on obstructed block
					level.addParticle(BLOCKED, x0 + 0.15, yTop, z0 + 0.15, 0, 0, 0);
					level.addParticle(BLOCKED, x0 + 0.85, yTop, z0 + 0.85, 0, 0, 0);
					level.addParticle(BLOCKED, x0 + 0.85, yTop, z0 + 0.15, 0, 0, 0);
					level.addParticle(BLOCKED, x0 + 0.15, yTop, z0 + 0.85, 0, 0, 0);
					level.addParticle(BLOCKED, x0 + 0.5, yTop + 0.35, z0 + 0.5, 0, 0.03, 0);
				} else if (isFrame) {
					// Holographic frame corners (alternating top/bottom edges for smooth density without clutter)
					double y = ((dx + dz + phase) & 1) == 0 ? yTop : yBase;
					level.addParticle(frameCol, x0 + 0.1, y, z0 + 0.1, 0, 0, 0);
					level.addParticle(frameCol, x0 + 0.9, y, z0 + 0.9, 0, 0, 0);
					if (phase % 2 == 0) {
						level.addParticle(frameCol, x0 + 0.9, yTop, z0 + 0.1, 0, 0, 0);
						level.addParticle(frameCol, x0 + 0.1, yTop, z0 + 0.9, 0, 0, 0);
					}
					// Glowing Eye of Ender pip centered on top of each frame block
					level.addParticle(eyeCol, x0 + 0.5, yTop + 0.12, z0 + 0.5, 0, 0, 0);
				} else {
					// Shimmering 3x3 End Portal interior plane
					if (((dx + dz + phase) & 1) == 0) {
						level.addParticle(((dx + dz) & 1) == 0 ? PORTAL_IN : PORTAL_VOID, x0 + 0.5, yTop - 0.06, z0 + 0.5, 0, 0, 0);
					}
					if (isLocked && dx == 0 && dz == 0 && tick % 4 == 0) {
						level.addParticle(ParticleTypes.END_ROD, x0 + 0.5, yTop + 0.15, z0 + 0.5, 0, 0.04, 0);
					}
				}
			}
		}

		// 2. When LOCKED, draw 4 glowing gold-teal corner beacon pillars so it's unmistakable while walking around it!
		if (isLocked && tick % 4 == 0) {
			double[] cs = { -2.0, 3.0 };
			for (double cx : cs) {
				for (double cz : cs) {
					for (double h = 0.2; h <= 1.4; h += 0.4) {
						level.addParticle(EYE_LOCK, c.getX() + cx, c.getY() + h, c.getZ() + cz, 0, 0, 0);
					}
				}
			}
		}
	}

	private static boolean isPocketRift(ItemStack st) {
		if (st == null || st.isEmpty()) return false;
		var cd = st.get(DataComponents.CUSTOM_DATA);
		return cd != null && "pocket_rift".equals(cd.copyTag().getStringOr("bm", ""));
	}

	private static int chargesOf(ItemStack st) {
		var cd = st.get(DataComponents.CUSTOM_DATA);
		return cd == null ? 0 : cd.copyTag().getIntOr("charges", 0);
	}

	private static BlockPos targetCenter(net.minecraft.world.entity.Entity p) {
		int bx = Mth.floor(p.getX()), by = Mth.floor(p.getY()), bz = Mth.floor(p.getZ());
		float yaw = Mth.wrapDegrees(p.getYRot());
		if (yaw >= -45f && yaw <= 45f) return new BlockPos(bx, by, bz + 3);
		if (yaw > 45f && yaw <= 135f) return new BlockPos(bx - 3, by, bz);
		if (yaw >= -135f && yaw < -45f) return new BlockPos(bx + 3, by, bz);
		return new BlockPos(bx, by, bz - 3);
	}

	private static boolean isRiftOk(BlockState bs) {
		if (bs.isAir()) return true;
		var b = bs.getBlock();
		return b == Blocks.SHORT_GRASS || b == Blocks.TALL_GRASS || b == Blocks.FERN || b == Blocks.LARGE_FERN
			|| b == Blocks.SNOW || b == Blocks.DEAD_BUSH || b == Blocks.LIGHT || bs.is(BlockTags.SMALL_FLOWERS);
	}
}
