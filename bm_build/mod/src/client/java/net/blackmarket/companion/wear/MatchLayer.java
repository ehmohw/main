package net.blackmarket.companion.wear;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 3.7o: MATCHING, on you. What a player has on from the Rat Pack's Matching part (the server says who has what: life/Match), hung on the player's own head or body, so it nods, sneaks and swims with them. Over a helmet or a chestplate it sits a little further out; with an elytra on, or the mod's own
 * wings, large wing-like back pieces wait while compact central back emblems (like Axiom's Guardian's X) still sit cleanly over the center harness.
 */
public final class MatchLayer extends RenderLayer<AvatarRenderState, PlayerModel> {
	private static final Map<UUID, List<String>> WORN = new HashMap<>();
	private static final Map<String, ItemStack> STACKS = new HashMap<>();
	// 8.2u: Complete BACK & NECK sets loaded dynamically from match.json (with full hardcoded fallback so axiom/gameboy/fract/emerson/aristo/steve always attach to body!)
	private static final Set<String> BACK = new HashSet<>(Set.of("bones", "nia", "keeper", "axiom", "gameboy", "fract", "bloop", "kitsy", "brasswork"));
	private static final Set<String> NECK = new HashSet<>(Set.of("demo", "pearl", "emerson", "aristo", "steve"));
	private static final Set<String> HANGS = Set.of("gem", "lightbringer", "worldsend");
	private static final Set<String> BACK_OVER_WINGS = Set.of("axiom", "gameboy", "brasswork");
	static {
		try (var in = MatchLayer.class.getResourceAsStream("/data/bmcompanion/match.json")) {
			if (in != null) {
				JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				for (Map.Entry<String, JsonElement> e : o.entrySet()) {
					var arr = e.getValue().getAsJsonArray();
					if (arr.size() >= 2) {
						String place = arr.get(1).getAsString();
						if ("back".equals(place)) BACK.add(e.getKey());
						else if ("neck".equals(place)) NECK.add(e.getKey());
					}
				}
			}
		} catch (Exception ignored) {}
	}
	private final ItemStackRenderState item = new ItemStackRenderState();

	public MatchLayer(RenderLayerParent<AvatarRenderState, PlayerModel> parent) { super(parent); }

	public static void update(CompoundTag t) {
		String w = t.getStringOr("w", "");
		try { UUID u = UUID.fromString(t.getStringOr("u", "")); if (w.isEmpty()) WORN.remove(u); else WORN.put(u, List.of(w.split(","))); } catch (IllegalArgumentException e) { /* not a player */ }
	}
	public static void clear() { WORN.clear(); }

	@Override
	public void submit(PoseStack ps, SubmitNodeCollector out, int light, AvatarRenderState s, float yRot, float xRot) {
		if (WORN.isEmpty() || s.isInvisible || s.isSpectator) return;
		Minecraft mc = Minecraft.getInstance();
		Entity e = mc.level == null ? null : mc.level.getEntity(s.id);
		List<String> worn = e == null ? null : WORN.get(e.getUUID());
		if (worn == null) return;
		for (String k : worn) {
			boolean back = BACK.contains(k), body = back || NECK.contains(k);
			boolean over = !(body ? s.chestEquipment : s.headEquipment).isEmpty();
			boolean hasWings = over && (WearLayer.covers(s) || s.chestEquipment.has(DataComponents.GLIDER));
			if (back && hasWings && !BACK_OVER_WINGS.contains(k)) continue;
			ModelPart part = body ? getParentModel().body : getParentModel().head;
			ps.pushPose();
			part.translateAndRotate(ps);
			ps.scale(-1f, -1f, 1f);                                        // (up is up, and its face is -z: match_art's own way round)
			if (HANGS.contains(k)) ps.translate(0f, 0.035f * (float) Math.sin(s.ageInTicks * 0.09f), 0f);
			if (k.equals("gem")) ps.mulPose(new org.joml.Matrix4f().rotationY(s.ageInTicks * 0.04f));
			if (over) {
				if (body) {
					if (back) ps.translate(0f, 0f, hasWings ? 0.11f : 0.06f);
					else ps.scale(1.16f, 1.02f, 1.35f);
				} else ps.scale(1.13f, 1.13f, 1.13f);
			}
			ItemStack stack = STACKS.computeIfAbsent(k, m -> { ItemStack is = new ItemStack(Items.PAPER); is.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", "match_" + m)); return is; });
			item.clear();
			mc.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.FIXED, mc.level, null, 0);
			item.submit(ps, out, k.equals("lightbringer") ? 0xF000F0 : light, OverlayTexture.NO_OVERLAY, 0);
			ps.popPose();
		}
	}
}
