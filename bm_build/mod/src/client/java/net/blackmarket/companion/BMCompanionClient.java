package net.blackmarket.companion;

import com.mojang.blaze3d.platform.InputConstants;
import net.blackmarket.companion.menu.BmMenus;
import net.blackmarket.companion.menu.BankScreen;
import net.blackmarket.companion.menu.RatPackScreen;
import net.blackmarket.companion.net.BmPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A player with the mod gets the Black Market resource pack built in, on by default (it can still be turned off), and the
 *  pack's menus drawn by the mod (menu/BmDialogScreen) - a key in Controls › Black Market switches back to the game's own. */
public class BMCompanionClient implements ClientModInitializer {
	static final KeyMapping.Category CAT = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("bmcompanion", "keys"));
	static KeyMapping menus, pack, wheel, hud, hudMove, attack, hold, regroup, rally;

	/** an order's own key: to the server (Attack: what you're looking at) */
	static void order(net.minecraft.client.Minecraft mc, KeyMapping k, String c) {
		while (k.consumeClick()) {
			if (mc.player == null || mc.gui.screen() != null || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) continue;
			var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "cmd"); t.putString("c", c);
			if (c.equals("attack")) {
				var e = mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult eh ? eh.getEntity() : mc.crosshairPickEntity;
				t.putInt("id", e == null ? -1 : e.getId());
			}
			ClientPlayNetworking.send(new BmPayload.ToServer(t));
		}
	}

	@Override
	public void onInitializeClient() {
		FabricLoader.getInstance().getModContainer("bmcompanion").ifPresent(mod ->
			ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath("bmcompanion", "blackmarket"), mod,
				Component.literal("Black Market"), PackActivationType.DEFAULT_ENABLED));
		menus = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.menus", InputConstants.UNKNOWN.getValue(), CAT));
		// (3.2j) the Rat Pack without reaching for it: what using it does, if it's with you - unbound until you choose a key
		pack = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.pack", InputConstants.UNKNOWN.getValue(), CAT));
		// (3.2r) the Partner Wheel, held: a radial (G unless you change it); your orders on keys of their own too, unbound till you
		// choose; the crew HUD on and off
		wheel = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.wheel", InputConstants.KEY_G, CAT));
		attack = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.attack", InputConstants.UNKNOWN.getValue(), CAT));
		hold = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.hold", InputConstants.UNKNOWN.getValue(), CAT));
		regroup = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.regroup", InputConstants.UNKNOWN.getValue(), CAT));
		rally = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.rally", InputConstants.UNKNOWN.getValue(), CAT));
		hud = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.crewhud", InputConstants.UNKNOWN.getValue(), CAT));
		hudMove = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.crewhud_move", InputConstants.UNKNOWN.getValue(), CAT));
		net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(ctx -> new net.blackmarket.companion.menu.FollowerPreview.Renderer(ctx.minecraft().getEntityRenderDispatcher()));
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(
			net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("bmcompanion", "crew"),
			net.blackmarket.companion.menu.CrewHud::draw);
		// (the mod's own screens: what the server end sends them)
		ClientPlayNetworking.registerGlobalReceiver(BmPayload.ToClient.TYPE, (msg, ctx) -> ctx.client().execute(() -> {
			var t = msg.tag();
			String kind = t.getStringOr("screen", "");
			var sc = ctx.client().gui.screen();
			if (kind.equals("bodies")) { net.blackmarket.companion.body.ClientBodies.update(t); return; }      // (3.2j: custom mobs' bodies, for your crosshair)
			if (kind.equals("warn")) { net.blackmarket.companion.boss.Warnings.update(t); return; }      // (3.2l: the hard bosses' hazards, drawn)
			if (kind.equals("tradebank")) { net.blackmarket.companion.menu.TradeBank.update(t); return; }      // (3.2j: the trade screen's bank marks)
			if (kind.equals("crew")) { net.blackmarket.companion.menu.CrewHud.update(t); return; }      // (3.2r: your followers, for the HUD)
			if (sc instanceof net.blackmarket.companion.menu.PartnerWheel pw) {      // (3.2r: the wheel's partners)
				if (kind.equals("partners")) pw.update(t); else if (kind.equals("close")) pw.noWheel();
				return;
			}
			if (kind.equals("close") && (sc instanceof RatPackScreen || sc instanceof BankScreen || sc instanceof net.blackmarket.companion.menu.PartnersScreen)) {
				if (sc instanceof RatPackScreen rp) rp.shut(); else if (sc instanceof net.blackmarket.companion.menu.PartnersScreen ps) ps.shut(); else ((BankScreen) sc).shut();
				if (ctx.client().player != null) ctx.client().player.sendOverlayMessage(Component.literal(t.getStringOr("why", "")));
			}
			else if (sc instanceof RatPackScreen rp && kind.equals("ratpack")) rp.update(t);
			else if (sc instanceof net.blackmarket.companion.menu.PartnersScreen ps && kind.equals("partners")) ps.update(t);
			else if (sc instanceof BankScreen bk && kind.equals("bank")) bk.update(t);
		}));
		// 3.2j: the 3D wings and KillerWatt's tendrils, drawn as part of the player (WearLayer)
		net.fabricmc.fabric.api.client.rendering.v1.LivingEntityRenderLayerRegistrationCallback.EVENT.register((type, renderer, helper, ctx) -> {
			if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> ar)
				helper.register(new net.blackmarket.companion.wear.WearLayer((net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.client.renderer.entity.state.AvatarRenderState, net.minecraft.client.model.player.PlayerModel>) (Object) ar));
		});
		// (3.2l: an armour set's piece names the trick the whole set does with the mod - gear/Kit)
		net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, ctx, flag, lines) -> {
			String set = net.blackmarket.companion.gear.Kit.bmSet(stack);
			if (set == null) return;
			var d = net.blackmarket.companion.gear.Kit.describe(set);
			if (d.isEmpty()) return;
			lines.add(net.minecraft.network.chat.Component.literal("With the companion mod (full set):").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
			for (String l : d) if (!l.isEmpty()) lines.add(net.minecraft.network.chat.Component.literal(" " + l).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
		});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { net.blackmarket.companion.body.ClientBodies.clear(); net.blackmarket.companion.boss.Warnings.clear(); net.blackmarket.companion.menu.CrewHud.clear(); });
		// (3.2l: the classic menus get a way back - the owner: "if you switch it to the classic datapack UI, you can't switch it back")
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, sw, sh) -> {
			if (screen instanceof net.blackmarket.companion.menu.ClassicScreen cs)
				net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(cs.wayBack(sw));
		});
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (mc.level != null && !mc.isPaused()) net.blackmarket.companion.body.ClientBodies.tick(mc.level);      // (3.2j: custom mobs turn on the arc)
			if (mc.level != null && !mc.isPaused()) net.blackmarket.companion.boss.Warnings.tick(mc.level);       // (3.2l)
			while (pack.consumeClick()) {
				if (mc.player == null || mc.gui.screen() != null || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) continue;
				var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "key_pack");
				ClientPlayNetworking.send(new BmPayload.ToServer(t));
			}
			// (3.2r) the wheel: opened as the key goes down, acted on as it comes up (PartnerWheel)
			while (wheel.consumeClick()) {
				if (mc.player == null || mc.gui.screen() != null) continue;
				if (!ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) { mc.player.sendOverlayMessage(Component.literal("This server doesn't have the Black Market mod.")); continue; }
				mc.gui.setScreen(new net.blackmarket.companion.menu.PartnerWheel(wheel));
			}
			order(mc, attack, "attack"); order(mc, hold, "hold"); order(mc, regroup, "regroup"); order(mc, rally, "special");
			while (hud.consumeClick()) {
				net.blackmarket.companion.menu.CrewHud.toggle();
				if (mc.player != null) mc.player.sendOverlayMessage(Component.literal(net.blackmarket.companion.menu.CrewHud.shown() ? "Crew HUD: on" : "Crew HUD: off  (Your Settings › Crew HUD… turns it back on, too)"));
			}
			while (hudMove.consumeClick()) if (mc.gui.screen() == null) mc.gui.setScreen(new net.blackmarket.companion.menu.CrewHudEditor(null));
			while (menus.consumeClick()) {
				BmMenus.setPixel(!BmMenus.pixel());
				if (mc.player != null) mc.player.sendOverlayMessage(Component.literal(BmMenus.pixel() ? "Black Market menus: the mod's" : "Black Market menus: classic"));
			}
		});
	}
}
