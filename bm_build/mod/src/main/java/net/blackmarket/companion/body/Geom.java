package net.blackmarket.companion.body;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.math.Transformation;
import net.blackmarket.companion.mixin.BlockDisplayAccess;
import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * 3.2j: A custom mob's body, as boxes. A custom mob is an invisible host carrying item-display parts (see Bodies); each part
 * fills the boxes its item model's elements fill (shapes.json, from mod/shape_data.py), carried round by the part's own
 * transformation and its entity's position and turn, exactly as the display is drawn:
 * pos · rotationYXZ(-yaw, pitch, 0) · transformation · (item displays) a half turn round Y · the model.
 * A box tested here is an oriented box: the ray is taken into the box's own space, so a turned or stretched part is hit
 * where it is drawn. Used on both sides: the server (arrows, reach) with its current transformation, the client (your
 * crosshair) with the interpolated one it is drawing.
 */
public final class Geom {
	private Geom() {}

	private static final float[][] UNIT = { { 0, 0, 0, 1, 1, 1 } };
	private static final Matrix4f HALF_TURN = new Matrix4f().rotationY((float) Math.PI);
	private static Map<Identifier, float[][][]> shapes;

	/** an item model's boxes: [0] as the model is ("none" and the rest), [1] through its "fixed" transform */
	public static synchronized float[][][] shape(Identifier model) {
		if (model.getPath().startsWith("qw_")) model = Identifier.fromNamespaceAndPath(model.getNamespace(), "qm_" + model.getPath().substring(3));          // (8.0d, the owner: "middle-click, shift left click, and shift right click not working on wraithfire axiom": his parts in that form are his own by another name)   // (3.2t: synchronized - it now fills its cache, from the server's thread and the client's)
		if (shapes == null) {
			Map<Identifier, float[][][]> m = new HashMap<>();
			try (Reader r = new InputStreamReader(Objects.requireNonNull(Geom.class.getResourceAsStream("/data/bmcompanion/shapes.json")))) {
				JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
				for (Map.Entry<String, JsonElement> e : o.entrySet()) {
					JsonObject s = e.getValue().getAsJsonObject();
					float[][] b = boxes(s.getAsJsonArray("b"));
					m.put(Identifier.parse(e.getKey()), new float[][][] { b, s.has("f") ? boxes(s.getAsJsonArray("f")) : b });
				}
			} catch (Exception ex) {
				org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market body shapes didn't load: {}", ex.toString());
			}
			// 3.5o: Register exact oriented hitboxes for Follower #65 (The Gem of Chaos — Gothic Dread Spire & Boss).
			// Underscore fallback below automatically covers all looks (_crimson, _void, _gilded, _diamond, _netherite, _overdrive, _shiny) and eyes!
			float[][] cxBody  = { { -0.34f, -0.56f, -0.34f, 0.34f, 0.62f, 0.34f } };
			float[][] cxEye   = { { -0.22f, -0.22f, -0.22f, 0.22f, 0.22f, 0.22f } };
			float[][] cxCrown = { { -0.36f, -0.18f, -0.36f, 0.36f, 0.26f, 0.36f } };
			float[][] cxWing  = { { -0.48f, -0.42f, -0.14f, 0.48f, 0.42f, 0.14f } };
			m.put(Identifier.parse("bm:cx_body"),   new float[][][] { cxBody,  cxBody });
			m.put(Identifier.parse("bm:cx_eye"),    new float[][][] { cxEye,   cxEye });
			m.put(Identifier.parse("bm:cx_crown"),  new float[][][] { cxCrown, cxCrown });
			m.put(Identifier.parse("bm:cx_wing_r"), new float[][][] { cxWing,  cxWing });
			m.put(Identifier.parse("bm:cx_wing_l"), new float[][][] { cxWing,  cxWing });
			shapes = m;
		}
		if (model.getPath().startsWith("fit_") && model.getPath().length() > 7) return shape(Identifier.fromNamespaceAndPath(model.getNamespace(), model.getPath().substring(7)));      // (4.4b: whatever's on it, a pack sits where it always did)
		if (shapes.containsKey(model)) return shapes.get(model);
		float[][][] got;
		// (3.2t + 4.1e: strip outfit/casual/relax/waist prefixes AND trailing look/skin suffixes so Accessories.fits() resolves boxes for every outfit!)
		String path = model.getPath();
		for (String pre : new String[] { "relaxw_", "relax_", "casualw_", "casual_", "waist_" }) {
			if (path.startsWith(pre)) {
				got = shape(Identifier.fromNamespaceAndPath(model.getNamespace(), path.substring(pre.length())));
				if (got != null) { shapes.put(model, got); return got; }
			}
		}
		for (int cut = path.lastIndexOf('_'); cut > 0; cut = path.lastIndexOf('_', cut - 1)) {
			got = shapes.get(Identifier.fromNamespaceAndPath(model.getNamespace(), path.substring(0, cut)));
			if (got != null) { shapes.put(model, got); return got; }
		}
		shapes.put(model, null);
		return null;
	}

	private static float[][] boxes(JsonArray a) {
		float[][] out = new float[a.size()][6];
		for (int i = 0; i < a.size(); i++) {
			JsonArray b = a.get(i).getAsJsonArray();
			for (int k = 0; k < 6; k++) out[i][k] = b.get(k).getAsFloat();
		}
		return out;
	}

	/** the boxes a display fills (in its model's space), or null when it isn't a part with a shape */
	public static float[][] boxesOf(Display d) {
		if (((net.blackmarket.companion.mixin.DisplayAccess) d).bm$billboard() != Display.BillboardConstraints.FIXED) return null;   // (a part that turns to face you is a glow or a label)
		if (d instanceof Display.ItemDisplay id) {
			ItemStack st = ((ItemDisplayAccess) id).bm$item();
			Identifier model = st.isEmpty() ? null : st.get(DataComponents.ITEM_MODEL);
			float[][][] s = model == null ? null : shape(model);
			if (s == null) return null;
			return ((ItemDisplayAccess) id).bm$mode() == ItemDisplayContext.FIXED ? s[1] : s[0];
		}
		if (d instanceof Display.BlockDisplay bd) return ((BlockDisplayAccess) bd).bm$block().isAir() ? null : UNIT;
		return null;
	}

	/** model space -> the world, for a display at pos, turned yaw / pitch, with this transformation */
	public static Matrix4f world(Display d, Vec3 pos, float yaw, float pitch, Transformation tr) {
		Matrix4f m = new Matrix4f().translation((float) pos.x, (float) pos.y, (float) pos.z)
			.rotate(new Quaternionf().rotationYXZ(-yaw * ((float) Math.PI / 180F), pitch * ((float) Math.PI / 180F), 0F))
			.mul(tr.getMatrix());
		return d instanceof Display.ItemDisplay ? m.mul(HALF_TURN) : m;
	}

	/** where along from->to (0..1) the segment first enters the box (grown by margin blocks), or -1 */
	public static double clip(Matrix4f world, float[] b, Vec3 from, Vec3 to, double margin) {
		Matrix4f inv = new Matrix4f(world).invertAffine();
		Vector3f o = inv.transformPosition(new Vector3f((float) from.x, (float) from.y, (float) from.z));
		Vector3f dir = inv.transformDirection(new Vector3f((float) (to.x - from.x), (float) (to.y - from.y), (float) (to.z - from.z)));
		Vector3f axis = new Vector3f();
		double t0 = 0, t1 = 1;
		for (int i = 0; i < 3; i++) {
			// (the margin is in blocks; in the box's own space it is margin over that axis's stretch)
			float stretch = world.getColumn(i, axis).length();
			double m = stretch > 1e-6 ? margin / stretch : 0;
			double lo = b[i] - m, hi = b[i + 3] + m, oi = o.get(i), di = dir.get(i);
			if (Math.abs(di) < 1e-9) {
				if (oi < lo || oi > hi) return -1;
				continue;
			}
			double a = (lo - oi) / di, c = (hi - oi) / di;
			if (a > c) { double t = a; a = c; c = t; }
			t0 = Math.max(t0, a); t1 = Math.min(t1, c);
			if (t0 > t1) return -1;
		}
		return t0;
	}

	/** the box's corners in the world, as one axis-aligned box */
	public static AABB bounds(Matrix4f world, float[] b) {
		double x0 = Double.MAX_VALUE, y0 = x0, z0 = x0, x1 = -x0, y1 = x1, z1 = x1;
		Vector3f v = new Vector3f();
		for (int i = 0; i < 8; i++) {
			world.transformPosition(v.set((i & 1) == 0 ? b[0] : b[3], (i & 2) == 0 ? b[1] : b[4], (i & 4) == 0 ? b[2] : b[5]));
			x0 = Math.min(x0, v.x); y0 = Math.min(y0, v.y); z0 = Math.min(z0, v.z);
			x1 = Math.max(x1, v.x); y1 = Math.max(y1, v.y); z1 = Math.max(z1, v.z);
		}
		return new AABB(x0, y0, z0, x1, y1, z1);
	}
}
