package net.blackmarket.companion.life;

import com.mojang.math.Transformation;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Brightness;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.*;

/**
 * 8.1b: GROUND-HUGGING & SLOPE-CONFORMING PUDDLES FOR DREAD MIRES & ALIEN BROOD-MIRES.
 *  - Prevents Dread Mire (bm.mire / bm.mr_puddle) and Brood-Mire (bm.bmire / bm.bxr_puddle) puddles
 *    and melted goop pools (bm.mgoop / bm.bxgoop) from floating off ledges or hovering on hills.
 *  - Snaps grounded Mire hosts down onto the true solid block surface (slabs, stairs, full blocks).
 *  - Samples 5 terrain heights beneath each puddle display to compute a smooth terrain normal,
 *    tilting the puddle flush along inclines & slopes and settling its Y onto the ground.
 *  - On step-downs/ledges where a puddle edge overhangs a drop, dynamically drapes clinging ooze
 *    spill displays flush down the vertical block face and onto the lower step!
 */
public final class MireGround {
	private MireGround() {}

	private static final String DRAPE_TAG = "bm.miredrape";
	private static final double PROBE_R = 1.15;
	private static final float MAX_TILT = (float) Math.toRadians(38.0);
	private static final double[][] CARDINALS = { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } };

	private static final class Smooth {
		float pitch, roll, dy;
		final Display.ItemDisplay[] drapes = new Display.ItemDisplay[8]; // 4 vertical face drapes + 4 lower-step pools
		void clear() {
			for (int i = 0; i < drapes.length; i++) {
				if (drapes[i] != null) { drapes[i].discard(); drapes[i] = null; }
			}
		}
	}

	private static final Map<UUID, Smooth> STATE = new HashMap<>();

	public static void init() {
		Present.watch("bm.mire", "bm.bmire", "bm.mr_puddle", "bm.bxr_puddle", "bm.mgoop", "bm.bxgoop", DRAPE_TAG);
	}

	public static void stopping() {
		for (Smooth s : STATE.values()) s.clear();
		STATE.clear();
		for (Entity e : Present.watched(DRAPE_TAG)) e.discard();
	}

	/** Called right before ChunkMap.sendEntityChanges() via Glue.beforeSend(level). */
	public static void place(ServerLevel lv) {
		MinecraftServer server = lv.getServer();
		if (server == null) return;

		// 1. Ground-snap Dread Mire & Brood-Mire hosts so they never float over air or edges
		for (String tag : new String[] { "bm.mire", "bm.bmire" }) {
			for (Entity e : Present.watched(tag)) {
				if (e.level() != lv || !(e instanceof Mob m) || !m.isAlive() || m.isRemoved()) continue;
				// Don't interrupt Brood-Mire tractor-beam descent (bm.ms == 9) or death-sink (bm.ms == 7)
				int ms = ChaosGem.score(server, m, "bm.ms");
				if (ms == 9 || ms == 7) continue;
				Double gy = surfaceY(lv, m.getX(), m.getY() + 0.6, m.getZ(), 6.0);
				if (gy == null) continue;
				double cur = m.getY();
				if (cur > gy + 0.03) {
					double next = Math.max(gy, cur - 0.35);
					m.setPos(m.getX(), next, m.getZ());
				} else if (cur < gy - 0.06 && gy - cur <= 1.25) {
					m.setPos(m.getX(), gy, m.getZ());
				}
			}
		}

		// 2. Conform every Mire puddle & goop pool display to the terrain slope & drape over ledges
		Set<UUID> seen = new HashSet<>();
		for (String ptag : new String[] { "bm.mr_puddle", "bm.bxr_puddle", "bm.mgoop", "bm.bxgoop" }) {
			boolean alien = ptag.equals("bm.bxr_puddle") || ptag.equals("bm.bxgoop");
			boolean isMain = ptag.equals("bm.mr_puddle") || ptag.equals("bm.bxr_puddle");
			for (Entity e : Present.watched(ptag)) {
				if (e.level() != lv || !(e instanceof Display.ItemDisplay d) || d.isRemoved()) continue;
				seen.add(d.getUUID());
				conformPuddle(lv, d, alien, isMain);
			}
		}

		// 3. Clean up Smooth state & drapes for any puddles that vanished or melted
		if (!STATE.isEmpty() && server.getTickCount() % 10 == 0) {
			var it = STATE.entrySet().iterator();
			while (it.hasNext()) {
				var en = it.next();
				Entity e = lv.getEntity(en.getKey());
				if (e == null || e.isRemoved()) {
					// Only discard if not alive in any other level
					boolean anywhere = false;
					for (ServerLevel ol : server.getAllLevels()) {
						if (ol.getEntity(en.getKey()) != null) { anywhere = true; break; }
					}
					if (!anywhere) {
						en.getValue().clear();
						it.remove();
					}
				}
			}
		}
	}

	private static void conformPuddle(ServerLevel lv, Display.ItemDisplay d, boolean alien, boolean isMain) {
		double x = d.getX(), y = d.getY(), z = d.getZ();
		Double hC = surfaceY(lv, x, y + 1.25, z, 5.0);
		if (hC == null) return;

		// Snap puddle entity Y directly to center surface so it never floats
		if (Math.abs(y - hC) > 0.015) {
			d.setPos(x, hC, z);
			y = hC;
		}

		// Sample 4 cardinal points around the puddle footprint
		double r = isMain ? PROBE_R : 0.65;
		double[] hSide = new double[4];
		boolean[] dropSide = new boolean[4];
		double sumH = hC;
		int countH = 1;
		for (int i = 0; i < 4; i++) {
			double px = x + CARDINALS[i][0] * r;
			double pz = z + CARDINALS[i][1] * r;
			Double hs = surfaceY(lv, px, hC + 1.25, pz, 3.6);
			if (hs == null) {
				hSide[i] = hC - 1.0;
				dropSide[i] = true;
			} else {
				hSide[i] = hs;
				double diff = hC - hs;
				if (diff >= 0.45 && diff <= 2.6) dropSide[i] = true;
				// Clamp huge cliffs out of slope average so puddle doesn't wildly tilt on 10-block cliffs
				double clamped = Math.clamp(hs, hC - 1.15, hC + 1.15);
				sumH += clamped;
				countH++;
			}
		}

		// World-space slope gradients dH/dX and dH/dZ (clamped to gentle-to-steep inclines)
		double dhdx = (Math.clamp(hSide[0], hC - 1.1, hC + 1.1) - Math.clamp(hSide[1], hC - 1.1, hC + 1.1)) / (2.0 * r);
		double dhdz = (Math.clamp(hSide[2], hC - 1.1, hC + 1.1) - Math.clamp(hSide[3], hC - 1.1, hC + 1.1)) / (2.0 * r);

		// Transform world gradients into the display's local Y-rotated frame
		double yaw = Math.toRadians(d.getYRot());
		double cy = Math.cos(yaw), sy = Math.sin(yaw);
		double localRight = dhdx * cy + dhdz * sy;
		double localFwd   = -dhdx * sy + dhdz * cy;

		float targetPitch = (float) Math.clamp(-Math.atan(localFwd), -MAX_TILT, MAX_TILT);
		float targetRoll  = (float) Math.clamp(Math.atan(localRight), -MAX_TILT, MAX_TILT);
		double avgH = sumH / countH;
		// Settle slightly downward on slopes so protruding edges press into the ground instead of hovering
		float slopeMag = (float) Math.hypot(targetPitch, targetRoll);
		float targetDy = (float) Math.clamp((avgH - hC) * 0.45 - slopeMag * 0.14, -0.32, 0.12);

		Smooth sm = STATE.computeIfAbsent(d.getUUID(), k -> new Smooth());
		sm.pitch += (targetPitch - sm.pitch) * 0.35f;
		sm.roll  += (targetRoll - sm.roll) * 0.35f;
		sm.dy    += (targetDy - sm.dy) * 0.35f;

		// Preserve existing display scale & base translation, applying our terrain slope rotation + ground settle
		Transformation cur = DisplayAccess.bm$transformation(d.getEntityData());
		Vector3f sc = new Vector3f(cur.scale());
		if (sc.lengthSquared() < 1e-4f) {
			sm.clear();
			return;
		}
		Vector3f tr = new Vector3f(cur.translation().x(), sm.dy + 0.015f, cur.translation().z());
		Quaternionf tilt = new Quaternionf().rotateX(sm.pitch).rotateZ(sm.roll);
		DisplayAccess da = (DisplayAccess) d;
		da.bm$setTransformation(new Transformation(tr, tilt, sc, new Quaternionf(cur.rightRotation())));
		da.bm$setInterpolation(2);
		da.bm$setInterpolationDelay(0);

		// Drape clinging ooze over step-down block faces & onto lower step blocks for main Mire puddles!
		if (isMain) {
			String goopModel = alien ? "bm:dfx_bgoop" : "bm:dfx_goop";
			for (int i = 0; i < 4; i++) {
				double drop = hC - hSide[i];
				boolean want = dropSide[i] && drop >= 0.45 && drop <= 2.3;
				if (!want) {
					if (sm.drapes[i] != null) { sm.drapes[i].discard(); sm.drapes[i] = null; }
					if (sm.drapes[i + 4] != null) { sm.drapes[i + 4].discard(); sm.drapes[i + 4] = null; }
					continue;
				}
				// Find exact ledge edge position along this cardinal direction
				double edgeX = x + CARDINALS[i][0] * 0.92;
				double edgeZ = z + CARDINALS[i][1] * 0.92;
				double lowerX = x + CARDINALS[i][0] * 1.38;
				double lowerZ = z + CARDINALS[i][1] * 1.38;
				double lowerY = hSide[i];

				// Vertical clinging drape riding down the side of the block
				Display.ItemDisplay vert = sm.drapes[i];
				if (vert == null || vert.isRemoved()) {
					vert = spawnDrape(lv, edgeX, (hC + lowerY) * 0.5, edgeZ, goopModel);
					sm.drapes[i] = vert;
				}
				if (vert != null) {
					vert.setPos(edgeX, (hC + lowerY) * 0.5, edgeZ);
					float faceYaw = i == 0 ? 90f : i == 1 ? -90f : i == 2 ? 180f : 0f;
					vert.setYRot(faceYaw);
					float drapeH = (float) Math.min(1.6, drop + 0.15);
					DisplayAccess vda = (DisplayAccess) vert;
					vda.bm$setTransformation(new Transformation(
						new Vector3f(0f, 0f, 0f),
						new Quaternionf().rotateX((float) (Math.PI * 0.5)),
						new Vector3f(1.35f, drapeH, 0.25f),
						new Quaternionf()));
					vda.bm$setInterpolation(2);
					vda.bm$setInterpolationDelay(0);
				}

				// Lower-step pool puddle resting flush on the block below!
				Display.ItemDisplay low = sm.drapes[i + 4];
				if (low == null || low.isRemoved()) {
					low = spawnDrape(lv, lowerX, lowerY + 0.02, lowerZ, goopModel);
					sm.drapes[i + 4] = low;
				}
				if (low != null) {
					low.setPos(lowerX, lowerY + 0.02, lowerZ);
					DisplayAccess lda = (DisplayAccess) low;
					lda.bm$setTransformation(new Transformation(
						new Vector3f(0f, 0f, 0f),
						new Quaternionf(),
						new Vector3f(1.45f, 0.35f, 1.45f),
						new Quaternionf()));
					lda.bm$setInterpolation(2);
					lda.bm$setInterpolationDelay(0);
				}
			}
		}
	}

	private static Display.ItemDisplay spawnDrape(ServerLevel lv, double x, double y, double z, String model) {
		Display.ItemDisplay d = EntityTypes.ITEM_DISPLAY.create(lv, EntitySpawnReason.EVENT);
		if (d == null) return null;
		d.setPos(x, y, z);
		d.setItemTransform(ItemDisplayContext.FIXED);
		d.setPosRotInterpolationDuration(2);
		d.addTag(DRAPE_TAG);
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(DataComponents.ITEM_MODEL, Identifier.parse(model));
		d.setItemStack(it);
		((DisplayAccess) d).bm$setBrightness(new Brightness(15, 15));
		lv.addFreshEntity(d);
		return d;
	}

	/** Finds the exact top collision Y of the highest solid block at (x, z) starting from startY down to startY - maxDrop. */
	private static Double surfaceY(ServerLevel lv, double x, double startY, double z, double maxDrop) {
		int bx = Mth.floor(x);
		int bz = Mth.floor(z);
		int topY = Mth.floor(startY);
		int minY = Math.max(lv.getMinY(), Mth.floor(startY - maxDrop));
		BlockPos.MutableBlockPos mp = new BlockPos.MutableBlockPos();
		for (int by = topY; by >= minY; by--) {
			mp.set(bx, by, bz);
			BlockState st = lv.getBlockState(mp);
			if (st.isAir()) continue;
			VoxelShape shape = st.getCollisionShape(lv, mp);
			if (shape.isEmpty()) continue;
			double top = by + shape.max(Direction.Axis.Y);
			if (top <= startY + 0.15) return top;
		}
		return null;
	}
}
