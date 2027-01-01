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
	static KeyMapping menus, pack, packAdd, recall, wheel, partnersKey, hud, hudMove, attack, hold, regroup, rally, drill, auto, axShield, axSpin, axHoly;

	/** an order's own key: to the server (Attack: what you're looking at) */
	static void order(net.minecraft.client.Minecraft mc, KeyMapping k, String c) {
		while (k.consumeClick()) {
			if (mc.player == null || mc.gui.screen() != null || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) continue;
			var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "cmd"); t.putString("c", c);
			if (c.equals("attack")) {
				var e = aimed(mc);
				t.putInt("id", e == null ? -1 : e.getId());
			}
			ClientPlayNetworking.send(new BmPayload.ToServer(t));
		}
	}

	/** (3.3a) the mob you're looking at, for an attack order: the one in reach, or else the first along your view out to 32
	 *  blocks, short of any wall (the server takes orders out to 48) - an order shouldn't need you close enough to punch it */
	public static net.minecraft.world.entity.Entity aimed(net.minecraft.client.Minecraft mc) {
		if (mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult eh) return eh.getEntity();
		if (mc.crosshairPickEntity != null) return mc.crosshairPickEntity;
		var cam = mc.getCameraEntity();
		if (cam == null || mc.level == null) return null;
		double r = 32;
		var eye = cam.getEyePosition(1f);
		var wall = cam.pick(r, 1f, false);
		double reach = wall.getType() == net.minecraft.world.phys.HitResult.Type.MISS ? r : wall.getLocation().distanceTo(eye);
		var end = eye.add(cam.getViewVector(1f).scale(reach));
		var box = cam.getBoundingBox().expandTowards(cam.getViewVector(1f).scale(reach)).inflate(1);
		var hit = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(cam, eye, end, box,
			en -> en instanceof net.minecraft.world.entity.LivingEntity && en.isAlive() && !en.isSpectator() && en != mc.player
			&& !(en instanceof net.minecraft.world.entity.TamableAnimal ta && ta.isOwnedBy(mc.player)), reach * reach);      // (not your own, standing in the way)
		return hit == null ? null : hit.getEntity();
	}

	private static boolean firing;
	/** 6.5, the owner: "Right click should let me shoot mega axiom's rocket launchers. And holding right click should unleash the turrets!!!": on his back, with nothing in hand that has a use of its own, the right button's his */
	public static boolean guns(net.minecraft.client.Minecraft mc) {
		if (mc.player == null || !(mc.player.getVehicle() instanceof net.minecraft.world.entity.TamableAnimal f) || !f.isInvisible() || !f.isOwnedBy(mc.player) || !net.blackmarket.companion.life.Mounts.roof(f)) return false; var it = mc.player.getMainHandItem(); if (it.isEmpty()) return true;
		var cd = it.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA); return it.getUseAnimation() == net.minecraft.world.item.ItemUseAnimation.NONE && !(it.getItem() instanceof net.minecraft.world.item.BlockItem) && (cd == null || !cd.copyTag().contains("bm") || it.has(net.minecraft.core.component.DataComponents.WEAPON) || it.has(net.minecraft.core.component.DataComponents.TOOL)) && !it.has(net.minecraft.core.component.DataComponents.FOOD) && !it.is(net.minecraft.world.item.Items.FIREWORK_ROCKET);
	}
	private static void fire(net.minecraft.client.Minecraft mc) {
		boolean on = mc.gui.screen() == null && mc.options.keyUse.isDown() && guns(mc); if (on == firing || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) return; firing = on;
		var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "cmd"); t.putString("c", on ? "fire_on" : "fire_off"); ClientPlayNetworking.send(new BmPayload.ToServer(t));
	}

	private static boolean keysChecked;

	/** the Partner Wheel's key as the player has it bound (V unless they changed it) */
	public static String wheelKey() { return wheel == null ? "V" : wheel.getTranslatedKeyMessage().getString(); }

	@Override
	public void onInitializeClient() {
		FabricLoader.getInstance().getModContainer("bmcompanion").ifPresent(mod ->
			ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath("bmcompanion", "blackmarket"), mod,
				Component.literal("Black Market"), PackActivationType.DEFAULT_ENABLED));
		menus = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.menus", InputConstants.UNKNOWN.getValue(), CAT));
		// (3.2j) the Rat Pack without reaching for it: what using it does, if it's with you - unbound until you choose a key
		pack = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.pack", InputConstants.UNKNOWN.getValue(), CAT));
		// (8.0j) quick-add held mainhand item directly to the Rat Pack whenever it's in your inventory
		packAdd = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.pack_add", InputConstants.UNKNOWN.getValue(), CAT));
		// (3.5n) Rat Pack follower recall (same as Shift + Right-click on the Rat Pack, default R, rebindable in Controls -> Black Market)
		recall = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.recall", InputConstants.KEY_R, CAT));
		// (3.2r) the Partner Wheel, held: a radial (V unless you change it); your orders on keys of their own too, unbound till you
		// choose; the crew HUD on and off. (3.3a: it was G, which is vanilla's Quick Actions key - that opened first, so the
		// wheel never did. A wheel still on G while Quick Actions is too moves to V once, below.)
		wheel = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.wheel", InputConstants.KEY_V, CAT));
		partnersKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.partners", InputConstants.KEY_B, CAT));
		attack = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.attack", InputConstants.UNKNOWN.getValue(), CAT));
		hold = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.hold", InputConstants.UNKNOWN.getValue(), CAT));
		regroup = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.regroup", InputConstants.UNKNOWN.getValue(), CAT));
		auto = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.autoguns", InputConstants.KEY_N, CAT));      // (6.5: his turrets by themselves)
		axShield = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.axshield", InputConstants.KEY_J, CAT)); axSpin = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.axspin", InputConstants.KEY_H, CAT)); axHoly = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.axholy", InputConstants.KEY_K, CAT));      // (6.9/8.0k: Vorn, Dread & Holy)
		drill = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.drill", InputConstants.KEY_B, CAT));      // (6.4: Axiom's drill, on and off)
		rally = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.rally", InputConstants.UNKNOWN.getValue(), CAT));
		hud = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.crewhud", InputConstants.UNKNOWN.getValue(), CAT));
		hudMove = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bmcompanion.crewhud_move", InputConstants.UNKNOWN.getValue(), CAT));
		net.fabricmc.fabric.api.client.rendering.v1.PictureInPictureRendererRegistry.register(ctx -> new net.blackmarket.companion.menu.FollowerPreview.Renderer(ctx.minecraft().getEntityRenderDispatcher()));
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(
			net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("bmcompanion", "duel_fx"),
			net.blackmarket.companion.life.DuelAmbienceClient::draw);
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(
			net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("bmcompanion", "crew"),
			net.blackmarket.companion.menu.CrewHud::draw);
		net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry.attachElementBefore(
			net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath("bmcompanion", "bubbles"),
			net.blackmarket.companion.life.Bubbles::draw);      // (3.4a: what your followers say, over their heads)
		// (the mod's own screens: what the server end sends them)
		ClientPlayNetworking.registerGlobalReceiver(BmPayload.ToClient.TYPE, (msg, ctx) -> ctx.client().execute(() -> {
			var t = msg.tag();
			String kind = t.getStringOr("screen", "");
			if (kind.equals("match")) { net.blackmarket.companion.wear.MatchLayer.update(t); return; }
			var sc = ctx.client().gui.screen();
			if (kind.equals("bodies")) { net.blackmarket.companion.body.ClientBodies.update(t); net.blackmarket.companion.life.ClientLife.bodies(t); return; }
			if (net.blackmarket.companion.life.ClientLife.handle(kind, t)) return;      // (3.4a: follower life - their states, gestures, lines)      // (3.2j: custom mobs' bodies, for your crosshair)
			if (kind.equals("warn")) { net.blackmarket.companion.boss.Warnings.update(t); return; }      // (3.2l: the hard bosses' hazards, drawn)
			if (kind.equals("rift_preview")) { net.blackmarket.companion.body.RiftPreview.update(t); return; } // (3.5j: Pocket Rift hologram lock)
			if (kind.equals("tradebank")) { net.blackmarket.companion.menu.TradeBank.update(t); return; }      // (3.2j: the trade screen's bank marks)
			if (kind.equals("dex")) { if (Boolean.getBoolean("bmcompanion.debug")) org.slf4j.LoggerFactory.getLogger("bmcompanion").info("[ui] dex over {}", sc); ctx.client().gui.setScreen(new net.blackmarket.companion.menu.DexScreen(sc, t)); return; }      // (3.5x: the Follower Dex)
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
			if (renderer instanceof net.minecraft.client.renderer.entity.player.AvatarRenderer<?> ar) {
				helper.register(new net.blackmarket.companion.wear.MatchLayer((net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.client.renderer.entity.state.AvatarRenderState, net.minecraft.client.model.player.PlayerModel>) (Object) ar));
				helper.register(new net.blackmarket.companion.wear.WearLayer((net.minecraft.client.renderer.entity.RenderLayerParent<net.minecraft.client.renderer.entity.state.AvatarRenderState, net.minecraft.client.model.player.PlayerModel>) (Object) ar));
			}
		});
		// (3.2l: an armour set's piece names the trick the whole set does with the mod - gear/Kit)
		net.fabricmc.fabric.api.client.item.v1.ItemTooltipCallback.EVENT.register((stack, ctx, flag, lines) -> {
			String set = net.blackmarket.companion.gear.Kit.bmSet(stack);
			if (set == null) return;
			var d = new java.util.ArrayList<>(net.blackmarket.companion.gear.Kit.describe(set));
			d.addAll(net.blackmarket.companion.gear.Partners.describe(set));
			if (net.blackmarket.companion.gear.Partners.crown(stack)) d.addAll(java.util.List.of("Worn with three pieces of another set, it's", "that set's fourth: it wakes, and the Regalia", "sleeps."));
			if (d.isEmpty()) return;
			lines.add(net.minecraft.network.chat.Component.literal("With the companion mod (full set):").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
			for (String l : d) if (!l.isEmpty()) lines.add(net.minecraft.network.chat.Component.literal(" " + l).withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
		});
		net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { net.blackmarket.companion.body.ClientBodies.clear(); net.blackmarket.companion.boss.Warnings.clear(); net.blackmarket.companion.body.RiftPreview.clear(); net.blackmarket.companion.menu.CrewHud.clear(); net.blackmarket.companion.life.ClientLife.clear(); });
		// (3.2l: the classic menus get a way back - the owner: "if you switch it to the classic datapack UI, you can't switch it back")
		net.fabricmc.fabric.api.client.screen.v1.ScreenEvents.AFTER_INIT.register((mc, screen, sw, sh) -> {
			if (screen instanceof net.blackmarket.companion.menu.ClassicScreen cs)
				net.fabricmc.fabric.api.client.screen.v1.Screens.getWidgets(screen).add(cs.wayBack(sw));
		});
		ClientTickEvents.END_CLIENT_TICK.register(net.blackmarket.companion.life.DoorPieces::tick);
		ClientTickEvents.END_CLIENT_TICK.register(net.blackmarket.companion.life.Decks::tick);
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			net.blackmarket.companion.life.DuelAmbienceClient.tick(mc);
			net.blackmarket.companion.menu.PartnerWheel.watch(mc);
			if (!mc.isPaused()) net.blackmarket.companion.life.Flops.tick(mc);   // [feet]
			if (!keysChecked && mc.options != null) {      // (3.3a: the wheel off vanilla's Quick Actions key, once)
				keysChecked = true;
				if (wheel.same(mc.options.keyQuickActions)) {
					wheel.setKey(wheel.getDefaultKey());
					KeyMapping.resetMapping();
					mc.options.save();
				}
			}
			if (mc.level != null && !mc.isPaused()) net.blackmarket.companion.body.ClientBodies.tick(mc.level);      // (3.2j: custom mobs turn on the arc)
			if (mc.level != null && !mc.isPaused()) net.blackmarket.companion.boss.Warnings.tick(mc.level);       // (3.2l)
			if (mc.level != null && !mc.isPaused()) net.blackmarket.companion.body.RiftPreview.tick(mc.level);    // (3.5j: Pocket Rift 3D hologram)
			while (pack.consumeClick()) {
				if (mc.player == null || mc.gui.screen() != null || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) continue;
				var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "key_pack");
				ClientPlayNetworking.send(new BmPayload.ToServer(t));
			}
			while (packAdd.consumeClick()) {
				if (mc.player == null || mc.gui.screen() != null || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) continue;
				var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "key_pack_add");
				ClientPlayNetworking.send(new BmPayload.ToServer(t));
			}
			while (recall.consumeClick()) {
				if (mc.player == null || mc.gui.screen() != null || !ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) continue;
				var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "key_recall");
				ClientPlayNetworking.send(new BmPayload.ToServer(t));
			}
			// (3.5e) the wheel: tap to toggle open/closed; Partners Page has its own rebindable key (default B)
			while (wheel.consumeClick()) {
				if (mc.player == null || mc.gui.screen() != null) continue;
				if (System.currentTimeMillis() - net.blackmarket.companion.menu.PartnerWheel.closedAt < 250) continue;
				if (!ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) { mc.player.sendOverlayMessage(Component.literal("This server doesn't have the Black Market mod.")); continue; }
				mc.gui.setScreen(new net.blackmarket.companion.menu.PartnerWheel(wheel));
			}
			while (partnersKey.consumeClick()) {
				if (mc.player == null || mc.gui.screen() != null) continue;
				if (!ClientPlayNetworking.canSend(BmPayload.ToServer.TYPE)) { mc.player.sendOverlayMessage(Component.literal("This server doesn't have the Black Market mod.")); continue; }
				var t = new net.minecraft.nbt.CompoundTag(); t.putString("op", "pw_open");
				ClientPlayNetworking.send(new BmPayload.ToServer(t));
			}
			order(mc, attack, "attack"); order(mc, hold, "hold"); order(mc, regroup, "regroup"); order(mc, rally, "special"); order(mc, drill, "drill"); order(mc, auto, "autoguns"); if (mc.player != null && mc.player.getVehicle() != null) { order(mc, axShield, "axplus_shield"); order(mc, axSpin, "axplus_spin"); order(mc, axHoly, "axplus_holy"); } fire(mc);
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
