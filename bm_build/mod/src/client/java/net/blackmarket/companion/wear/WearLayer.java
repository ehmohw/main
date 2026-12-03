package net.blackmarket.companion.wear;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.InputStreamReader;
import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 3.2j: THE WINGS AND THE TENDRILS, ON YOU. The pack's great wing sets (the Seraph's Wings, the Dread Carapace, the Last
 * Night, the First Light) have 3D models, but a display can't ride a player: teleported after you every tick they trail a
 * moving wearer, so worn wings are the flat elytra layer unless you switch the 3D ones on. KillerWatt's Tendrils were only
 * ever that flat layer. With the mod they are drawn as part of your own model - the wings in the pack's own poses (wear.json,
 * from mod/wear_data.py), KillerWatt's tendrils as his own 3D tendrils at a player's size - so they never lag, and everyone
 * with the mod sees them. The flat layer steps aside for them (WingsMixin); without the mod it's what everyone sees.
 *
 * Each part is placed as the pack places its displays - a virtual display at the wearer's feet, turned to their body, its
 * transformation the pose's - inside the game's own turn of the body (so a glider's wings lie along the flight with them).
 * STATES (from what the game shows of the wearer): hidden (invisible, swimming, asleep, a spectator), glide, ride, sneak, fall
 * (dropping fast), rest - each a pose, or two it sways between; a change eases over the state's blend time. The tendrils
 * also have RANGED (coiled) and the strike flash, from the look the pack gives the item.
 */
public final class WearLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	record Part(Identifier model, Quaternionf q, Vector3f t, float k) {}
	record State(String a, String b, int half, int blend) {}
	record Look(String set, String v, String look) {}
	static final class Set { final Map<String, State> states = new HashMap<>(); final Map<String, List<Part>> poses = new HashMap<>(); }

	private static Map<String, Look> looks;
	private static Map<String, Set> sets;

	/** a player's motion between states: where each part was when the state changed, and when */
	static final class Anim { String state = ""; float since; List<Part> from = List.of(), last = List.of(); }
	private static final Map<Integer, Anim> ANIM = new HashMap<>();
	private static final Map<Identifier, ItemStack> STACKS = new HashMap<>();
	private final ItemStackRenderState item = new ItemStackRenderState();

	public WearLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

	static void load() {
		if (sets != null) return;
		looks = new HashMap<>(); sets = new HashMap<>();
		try (Reader r = new InputStreamReader(Objects.requireNonNull(WearLayer.class.getResourceAsStream("/assets/bmcompanion/wear.json")))) {
			JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("assets").entrySet()) {
				JsonObject a = e.getValue().getAsJsonObject();
				looks.put(e.getKey(), new Look(a.get("set").getAsString(), a.has("v") ? a.get("v").getAsString() : "", a.has("look") ? a.get("look").getAsString() : ""));
			}
			for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("sets").entrySet()) {
				Set s = new Set();
				JsonObject so = e.getValue().getAsJsonObject();
				for (Map.Entry<String, JsonElement> st : so.getAsJsonObject("states").entrySet()) {
					JsonArray a = st.getValue().getAsJsonArray();
					s.states.put(st.getKey(), new State(a.get(0).getAsString(), a.get(1).getAsString(), a.get(2).getAsInt(), Math.max(1, a.get(3).getAsInt())));
				}
				for (Map.Entry<String, JsonElement> p : so.getAsJsonObject("poses").entrySet()) {
					List<Part> parts = new ArrayList<>();
					for (JsonElement pe : p.getValue().getAsJsonArray()) {
						JsonArray a = pe.getAsJsonArray();
						parts.add(new Part(Identifier.parse(a.get(0).getAsString()),
							new Quaternionf(a.get(1).getAsFloat(), a.get(2).getAsFloat(), a.get(3).getAsFloat(), a.get(4).getAsFloat()),
							new Vector3f(a.get(5).getAsFloat(), a.get(6).getAsFloat(), a.get(7).getAsFloat()), a.get(8).getAsFloat()));
					}
					s.poses.put(p.getKey(), parts);
				}
				sets.put(e.getKey(), s);
			}
		} catch (Exception ex) {
			org.slf4j.LoggerFactory.getLogger("bmcompanion").warn("Black Market worn models didn't load: {}", ex.toString());
		}
	}

	/** the look a chest item wears, when the mod draws it (null: the game's own layer, as without the mod) */
	public static Look lookOf(ItemStack chest) {
		if (chest == null || chest.isEmpty()) return null;
		var eq = chest.get(DataComponents.EQUIPPABLE);
		if (eq == null || eq.assetId().isEmpty()) return null;
		load();
		return looks.get(eq.assetId().get().identifier().toString());
	}

	/** does the mod draw this wearer's chest piece? (the flat layer stands aside) */
	public static boolean covers(HumanoidRenderState s) { return lookOf(s.chestEquipment) != null; }

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector out, int light, AvatarRenderState s, float yRot, float xRot) {
		Look look = lookOf(s.chestEquipment);
		if (look == null) return;
		Set set = sets.get(look.set());
		if (set == null) return;
		String st = state(s, look);
		if (st == null) { ANIM.remove(s.id); return; }
		State state = set.states.getOrDefault(st, set.states.get("rest"));
		if (state == null) return;
		float now = s.ageInTicks;
		Anim an = ANIM.computeIfAbsent(s.id, i -> new Anim());
		if (!st.equals(an.state)) { an.state = st; an.since = now; an.from = an.last; }

		List<Part> pose = pose(set, state, now);
		if (pose == null) return;
		float e = Math.min(1f, (now - an.since) / state.blend());
		e = e * e * (3 - 2 * e);
		List<Part> shown = an.from.size() == pose.size() && e < 1 ? blend(an.from, pose, e) : pose;
		an.last = shown;

		for (Part p : shown) {
			Identifier model = look.v().isEmpty() ? p.model() : Identifier.fromNamespaceAndPath(p.model().getNamespace(), p.model().getPath() + look.v());
			ps.pushPose();
			// (out of the model's space - flipped, shrunk to 0.9375, set down 1.501 - back to the feet, in the game's turn of the body)
			ps.translate(0f, 1.501f, 0f);
			ps.scale(1 / 0.9375f, 1 / 0.9375f, 1 / 0.9375f);
			ps.scale(-1f, -1f, 1f);
			// (a display's frame, its front +z; the part's own transformation; an item display's half turn)
			ps.mulPose(new Matrix4f().rotationY((float) Math.PI).translate(p.t()).rotate(p.q()).scale(p.k()).rotateY((float) Math.PI));
			ItemStack stack = STACKS.computeIfAbsent(model, m -> { ItemStack is = new ItemStack(Items.PAPER); is.set(DataComponents.ITEM_MODEL, m); return is; });
			item.clear();
			Minecraft mc = Minecraft.getInstance();
			mc.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.FIXED, mc.level, null, 0);
			item.submit(ps, out, light, OverlayTexture.NO_OVERLAY, 0);
			ps.popPose();
		}
	}

	/** which state the wearer is in, as others see them (null: drawn not at all) */
	static String state(AvatarRenderState s, Look look) {
		if (s.isInvisible || s.isSpectator || s.isVisuallySwimming || s.pose == Pose.SLEEPING) return null;
		if (s.isFallFlying) return "glide";
		if (s.isPassenger) return "ride";
		if (look.look().equals("hit")) return "hit";
		if (s.isCrouching) return "sneak";
		Minecraft mc = Minecraft.getInstance();
		Entity e = mc.level == null ? null : mc.level.getEntity(s.id);
		if (e != null && !e.onGround() && e.getY() - e.yo < -0.4) return "fall";
		if (look.look().equals("rng")) return "rng";
		return "rest";
	}

	/** the state's pose now: one, or a slow sway between two */
	static List<Part> pose(Set set, State st, float now) {
		List<Part> a = set.poses.get(st.a());
		if (st.b().isEmpty() || st.half() <= 0) return a;
		List<Part> b = set.poses.get(st.b());
		if (a == null || b == null || a.size() != b.size()) return a;
		float w = 0.5f - 0.5f * (float) Math.cos(Math.PI * now / st.half());
		return blend(a, b, w);
	}

	static List<Part> blend(List<Part> a, List<Part> b, float w) {
		List<Part> out = new ArrayList<>(a.size());
		for (int i = 0; i < a.size(); i++) {
			Part x = a.get(i), y = b.get(i);
			out.add(new Part(w < 0.5f ? x.model() : y.model(), new Quaternionf(x.q()).slerp(y.q(), w),
				new Vector3f(x.t()).lerp(y.t(), w), x.k() + (y.k() - x.k()) * w));
		}
		return out;
	}
}
