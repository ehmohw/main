package net.blackmarket.companion.menu;

import com.mojang.blaze3d.vertex.PoseStack;
import net.blackmarket.companion.mixin.client.GuiStateAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.PictureInPictureRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.List;

/**
 * 3.2r: A FOLLOWER, LIVE, IN A MENU - their real model as it stands in the world right now (the invisible host's display
 * parts, posed as they are: sitting, blinking, their cosmetics, their form), turned to face you and slowly round. Drawn
 * the way the game draws you in your inventory: a picture-in-picture of its own (registered in BMCompanionClient).
 */
public final class FollowerPreview {
	private FollowerPreview() {}

	record Part(EntityRenderState s, float x, float y, float z) {}

	public record State(List<Part> parts, Quaternionf rot, float lift, int x0, int y0, int x1, int y1, float scale,
	                    ScreenRectangle scissorArea, ScreenRectangle bounds) implements PictureInPictureRenderState {}

	/** draws the host's model in the box; false (nothing drawn) when there's no model to show */
	public static boolean draw(GuiGraphicsExtractor g, Entity host, int x0, int y0, int x1, int y1, float turn) {
		Minecraft mc = Minecraft.getInstance();
		if (host == null || host.isRemoved() || mc.level == null) return false;
		float pt = mc.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 o = host.getPosition(pt);
		EntityRenderDispatcher d = mc.getEntityRenderDispatcher();
		List<Part> parts = new ArrayList<>();
		float top = host.getBbHeight(), bot = 0;
		// (3.5v: a body's parts don't all ride it - Emma's, up and about, none do - and her menu said she wasn't out)
		java.util.LinkedHashSet<Entity> all = new java.util.LinkedHashSet<>();
		host.getIndirectPassengers().forEach(all::add);
		all.addAll(net.blackmarket.companion.body.ClientBodies.partsOf(mc.level, host));
		// 8.1j / 8.3a: World's End & Cerulean Maw articulated parts track their wolf host by tag
		if (host.entityTags().contains("bm.wepet")) {
			String ownerTag = "bm.weo_" + host.getId();
			for (Display.ItemDisplay wp : mc.level.getEntitiesOfClass(Display.ItemDisplay.class, host.getBoundingBox().inflate(6),
				x -> x.entityTags().contains("bm.wep_part") && x.entityTags().contains(ownerTag))) {
				all.add(wp);
			}
		}
		if (host.entityTags().contains("bm.mawpet")) {
			String ownerTag = "bm.mawo_" + host.getId();
			for (Display.ItemDisplay mp : mc.level.getEntitiesOfClass(Display.ItemDisplay.class, host.getBoundingBox().inflate(6),
				x -> x.entityTags().contains("bm.maw_part") && x.entityTags().contains(ownerTag))) {
				all.add(mp);
			}
		}
		for (Entity e : all) {
			if (!(e instanceof Display)) continue;
			Vec3 p = e.getPosition(pt).subtract(o);
			EntityRenderState st = d.extractEntity(e, pt);
			parts.add(new Part(st, (float) p.x, (float) p.y, (float) p.z));
			top = Math.max(top, (float) p.y + 0.5f);
			bot = Math.min(bot, (float) p.y - 0.1f);
		}
		if (parts.isEmpty()) return false;
		float h = Math.max(0.6f, top - bot);
		float scale = Math.min((y1 - y0) * 0.80f / h, (x1 - x0) * 0.62f);
		// (face the viewer: undo their heading, then the turntable)
		float yaw = host.getYRot(pt);
		Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(-8))
			.rotateY((float) Math.toRadians(yaw + 180 + turn));
		ScreenRectangle sc = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
		((GuiStateAccess) g).bm$state().addPicturesInPictureState(new State(parts, rot, bot + h / 2, x0, y0, x1, y1, scale, sc,
			PictureInPictureRenderState.getBounds(x0, y0, x1, y1, sc)));
		return true;
	}

	/** (3.5x, DexScreen) a model of its own - displays that aren't in the world, all about one point - `tall` blocks filling the box, its middle at `lift` */
	public static void still(GuiGraphicsExtractor g, List<Entity> model, int x0, int y0, int x1, int y1, float turn, float lift, float tall) {
		if (model.isEmpty()) return;
		EntityRenderDispatcher d = Minecraft.getInstance().getEntityRenderDispatcher();
		List<Part> parts = new ArrayList<>();
		for (Entity e : model) try { parts.add(new Part(d.extractEntity(e, 1f), 0, 0, 0)); } catch (RuntimeException ignored) {}          // (never a broken menu)
		if (parts.isEmpty()) return;
		float scale = Math.min((y1 - y0) / tall, (x1 - x0) / (tall * 0.95f));
		Quaternionf rot = new Quaternionf().rotateZ((float) Math.PI).rotateX((float) Math.toRadians(-8)).rotateY((float) Math.toRadians(180 + turn));
		ScreenRectangle sc = new ScreenRectangle(x0, y0, x1 - x0, y1 - y0);
		((GuiStateAccess) g).bm$state().addPicturesInPictureState(new State(parts, rot, lift, x0, y0, x1, y1, scale, sc, PictureInPictureRenderState.getBounds(x0, y0, x1, y1, sc)));
	}

	public static final class Renderer extends PictureInPictureRenderer<State> {
		private final EntityRenderDispatcher dispatcher;
		public Renderer(EntityRenderDispatcher d) { this.dispatcher = d; }

		@Override public Class<State> getRenderStateClass() { return State.class; }
		@Override protected String getTextureLabel() { return "bm follower preview"; }
		@Override protected float getTranslateY(int h, int scale) { return h / 2f; }

		@Override
		protected void renderToTexture(State s, PoseStack pose, SubmitNodeCollector out) {
			Minecraft.getInstance().gameRenderer.lighting().setupFor(com.mojang.blaze3d.platform.Lighting.Entry.ENTITY_IN_UI);
			pose.translate(0, s.lift(), 0);
			CameraRenderState cam = new CameraRenderState();
			cam.orientation = new Quaternionf(s.rot()).conjugate().rotateY((float) Math.PI);
			pose.pushPose();
			pose.rotate(s.rot());
			for (Part p : s.parts()) {
				try { dispatcher.submit(p.s(), cam, p.x(), p.y(), p.z(), pose, out); } catch (RuntimeException ignored) {}
			}
			pose.popPose();
		}
	}
}
