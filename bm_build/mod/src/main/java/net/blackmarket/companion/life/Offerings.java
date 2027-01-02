package net.blackmarket.companion.life;

import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.UUID;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 7.0: WHAT THE TWO GEMS MAKE OF THINGS. The owner: "Giving dread shadow to the Gem of Chaos results in a new conceptual follower - Fractured Light." (And then: "Lightbringer must be present for the Gem of Chaos to create fractured light.") "Giving one to the Gem of Creativity, with the Lightbringer present, result in Baby Galaxy" (and then, of the Elite Vorn, "pivot so they drop vorn DNA, which is what will actually be used for the baby galaxy follower").
 * A right-click with it in your hand; a few seconds of what comes of it; and there it is, by the Gem, to be right-clicked, as anybody met is (its enc/place).
 */
final class Offerings {
	private Offerings() {}
	private static final Map<UUID, Integer> BUSY = new HashMap<>();
	static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(p.level() instanceof ServerLevel lv)) return InteractionResult.PASS;
			// (8.0e: Vesper in the Black Market buys Vorn DNA and Shadow Essence for 1 Dread Token each)
			if (target instanceof net.minecraft.world.entity.npc.villager.AbstractVillager v && v.entityTags().contains("bm.vesper") && v.getTradingPlayer() == null) {
				ensureVesperTrades(v);
				return InteractionResult.PASS;
			}
			// (8.0j: Zorp sells the Hard-Mode exclusive Vorn Signal Jammer)
			if (target instanceof net.minecraft.world.entity.npc.villager.AbstractVillager v && v.entityTags().contains("bm.npc_alien") && v.getTradingPlayer() == null) {
				ensureZorpTrades(v, lv.getServer());
				return InteractionResult.PASS;
			}
			// (8.1a: Cecil sells the World's End chibi doll once you own World's End)
			if (target instanceof net.minecraft.world.entity.npc.villager.AbstractVillager v && v.entityTags().contains("bm.cecil") && v.getTradingPlayer() == null) {
				ensureCecilWorldEndDoll(v, p);
				return InteractionResult.PASS;
			}
			ItemStack held = p.getMainHandItem(); String id = ChaosGem.bmId(held); boolean dark = "shadow_essence".equals(id); if (!dark && !"vorn_dna".equals(id)) return InteractionResult.PASS;
			if (p.level().getServer().getFunctions().get(net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", dark ? "p313/enc/place" : "p314/enc/place")).isEmpty()) return InteractionResult.PASS; TamableAnimal f = GemSongs.resolveTarget(lv, target); if (f == null) return InteractionResult.PASS; String k = GemSongs.keyOf(f); if (!k.equals(dark ? "chaos" : "gem")) return InteractionResult.PASS; if (Life.now < BUSY.getOrDefault(p.getUUID(), 0)) return InteractionResult.SUCCESS;
			if (p.entityTags().contains(dark ? "bm.wzmet" : "bm.wymet")) {
				if (dark) return InteractionResult.PASS; // (8.0f: allow Shadow Essence bond boost on Gem of Chaos once Fractured Light is already made)
				p.sendOverlayMessage(Component.literal("The Gem of Creativity shakes its head. One baby's enough.").withColor(0xE8D8B0)); return InteractionResult.SUCCESS;
			}
			if (!light(p, lv)) { p.sendOverlayMessage(Component.literal(dark ? "The Gem of Chaos won't take it without the Lightbringer there." : "The Gem of Creativity won't touch it without the Lightbringer there.").withColor(0xE8D8B0)); Life.gesture(f, "shake", 20, p.getId()); return InteractionResult.SUCCESS; }
			held.consume(1, p); BUSY.put(p.getUUID(), Life.now + 200); if (dark) chaos(p, lv, f); else gem(p, lv, f); return InteractionResult.SUCCESS;
		});
	}
	private static boolean light(ServerPlayer p, ServerLevel lv) { for (Life.S st : Life.crew(p)) if (st.r.key.equals("lightbringer") && st.f.level() == lv && st.f.distanceTo(p) < 24) return true; for (Rooms.Live l : Rooms.LIVE.values()) if (l.r.key.equals("lightbringer") && l.r.owner.equals(p.getStringUUID()) && l.host != null && l.host.level() == lv && l.host.distanceTo(p) < 24) return true; return false; }
	private static void say(ServerPlayer p, String s, int col) { p.sendSystemMessage(Component.literal(s).withColor(col).withStyle(x -> x.withItalic(true))); }
	private static Vec3 beside(ServerLevel lv, Vec3 c, ServerPlayer p) { for (int i = 0; i < 80; i++) { BlockPos q = BlockPos.containing(c.x + Rooms.rnd(7) - 3, c.y, c.z + Rooms.rnd(7) - 3); for (int y = 2; y >= -3; y--) { BlockPos u = q.above(y); if (lv.getBlockState(u).getCollisionShape(lv, u).isEmpty() && lv.getBlockState(u.above()).getCollisionShape(lv, u.above()).isEmpty() && lv.getBlockState(u.below()).isFaceSturdy(lv, u.below(), net.minecraft.core.Direction.UP) && lv.getFluidState(u).isEmpty() && Vec3.atBottomCenterOf(u).distanceTo(p.position()) > 1.6) return Vec3.atBottomCenterOf(u); } } return p.position(); }
	private static void come(ServerPlayer p, ServerLevel lv, Vec3 at, int n) { p.level().getServer().getCommands().performPrefixedCommand(p.createCommandSourceStack().withSuppressedOutput().withPermission(net.minecraft.server.permissions.LevelBasedPermissionSet.GAMEMASTER), String.format(java.util.Locale.ROOT, "execute in %s positioned %.2f %.2f %.2f run function bm:p%d/enc/place", lv.dimension().identifier(), at.x, at.y, at.z, n)); }
	/** it can't leave it whole. It takes it to pieces, and there's something in it */
	private static void chaos(ServerPlayer p, ServerLevel lv, TamableAnimal f) {
		Vec3 c = f.position().add(0, 2.6, 0), at = beside(lv, f.position(), p); say(p, "The Gem of Chaos looks at the Lightbringer. The Lightbringer holds up a hand, and it's bright. The Gem starts to pull.", 0xC084FC); Life.at(f, "playsound minecraft:block.respawn_anchor.charge neutral @a[distance=..32] ~ ~ ~ 1 0.6");
		for (int i = 0; i < 60; i++) { int k = i; Duo.later(i, () -> { double r = 1.6 - k * .02; for (int j = 0; j < 4; j++) { double a = k * .35 + j * Math.PI / 2; lv.sendParticles(new DustParticleOptions(k > 36 && j % 2 == 0 ? Radiance.HUES[k % 7] : 0x0A0410, 1.7f), c.x + Math.cos(a) * r, c.y + Math.sin(k * .2 + j) * .5, c.z + Math.sin(a) * r, 2, .05, .05, .05, 0); } lv.sendParticles(ParticleTypes.SQUID_INK, c.x, c.y, c.z, k < 40 ? 2 : 0, .1, .1, .1, .01); if (k % 12 == 0) Shadows.run(lv, c, "playsound minecraft:block.amethyst_block.resonate neutral @a[distance=..32] ~ ~ ~ 1 " + (.6 + k * .02)); }); }
		Duo.later(60, () -> { Shadows.run(lv, c, "playsound minecraft:block.glass.break neutral @a[distance=..40] ~ ~ ~ 1.4 0.6"); Shadows.run(lv, c, "playsound minecraft:block.beacon.activate neutral @a[distance=..40] ~ ~ ~ 1.2 1.6"); lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 120, .2, .2, .2, .35); for (int h = 0; h < 7; h++) { double a = h * Math.PI * 2 / 7; for (int j = 0; j < 26; j++) lv.sendParticles(new DustParticleOptions(Radiance.HUES[h], 1.6f), c.x + Math.cos(a) * j * .22, c.y + j * .03, c.z + Math.sin(a) * j * .22, 1, 0, 0, 0, 0); } });
		Duo.later(84, () -> { come(p, lv, at, 313); say(p, "The shadow comes to pieces, and the light goes in. It's broken, and it's beautiful, and it's looking at you.", 0xDCE8FF); });
	}
	/** it draws round it, until it's something else */
	private static void gem(ServerPlayer p, ServerLevel lv, TamableAnimal f) {
		Vec3 c = f.position().add(0, 2.2, 0), at = beside(lv, f.position(), p); say(p, "The Gem of Creativity looks at the Lightbringer. The Lightbringer nods. It starts to draw.", 0x7AF0FF); Life.at(f, "playsound minecraft:block.beacon.ambient neutral @a[distance=..32] ~ ~ ~ 1 1.6"); int[] col = { 0xFF9AD4, 0xD070F0, 0x8A5CF4, 0x4A62F0, 0x38A8F0 };
		for (int i = 0; i < 70; i++) { int k = i; Duo.later(i, () -> { double g = Math.min(1, k / 50.0); for (int m = 0; m < 2; m++) for (int j = 0; j < 6; j++) { double u = j / 6.0 * g, a = m * Math.PI + k * .16 + u * 3.6, r = .2 + u * 1.9; lv.sendParticles(new DustParticleOptions(k < 14 ? 0x5CFF70 : col[Math.min(4, (int) (u * 5))], 1.4f), c.x + Math.cos(a) * r, c.y + Math.sin(a * .5) * .08, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0); } lv.sendParticles(ParticleTypes.END_ROD, c.x, c.y, c.z, 1, .1, .05, .1, .01); if (k % 7 == 0) Shadows.run(lv, c, "playsound minecraft:block.note_block.chime neutral @a[distance=..32] ~ ~ ~ 0.9 " + String.format(java.util.Locale.ROOT, "%.2f", .7 + k * .018)); }); }
		Duo.later(72, () -> { Shadows.run(lv, c, "playsound minecraft:entity.firework_rocket.twinkle neutral @a[distance=..40] ~ ~ ~ 1.4 1.3"); Shadows.run(lv, c, "playsound minecraft:entity.allay.ambient_with_item neutral @a[distance=..40] ~ ~ ~ 1.4 1.8"); lv.sendParticles(ParticleTypes.FIREWORK, c.x, c.y, c.z, 90, .3, .1, .3, .22); });
		Duo.later(90, () -> { come(p, lv, at, 314); say(p, "It's a galaxy. It's a very small one. It says, \"Ba?\"", 0xFFD8F0); });
	}

	private static void ensureVesperTrades(net.minecraft.world.entity.npc.villager.AbstractVillager v) {
		var offers = v.getOffers();
		boolean hasDna = false, hasEssence = false, hasBell = false;
		boolean hasDnaToShadow = false, hasShadowToDna = false;
		boolean hasDnaToDread = false, hasDreadToDna = false;
		for (var o : offers) {
			String c = ChaosGem.bmId(o.getCostA());
			String r = ChaosGem.bmId(o.getResult());
			if ("vorn_dna".equals(c) && "dread_token".equals(r)) hasDna = true;
			else if ("shadow_essence".equals(c) && "dread_token".equals(r)) hasEssence = true;
			else if ("shadow_essence".equals(c) && "dread_bell".equals(r)) hasBell = true;
			else if ("vorn_dna".equals(c) && "shadow_essence".equals(r)) hasDnaToShadow = true;
			else if ("shadow_essence".equals(c) && "vorn_dna".equals(r)) hasShadowToDna = true;
			else if ("vorn_dna".equals(c) && "dread_essence".equals(r)) hasDnaToDread = true;
			else if ("dread_essence".equals(c) && "vorn_dna".equals(r)) hasDreadToDna = true;
		}
		if (hasDna && hasEssence && hasBell && hasDnaToShadow && hasShadowToDna && hasDnaToDread && hasDreadToDna) return;
		ItemStack token = ChaosGem.stock("dread_token");
		if (!token.isEmpty()) {
			if (!hasDna) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(OwnElite.dna(1)), token.copy(), 999999, 0, 0f));
			if (!hasEssence) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(OwnShadow.essence(1)), token.copy(), 999999, 0, 0f));
		}
		if (!hasBell) {
			ItemStack bell = ChaosGem.stock("dread_bell");
			if (!bell.isEmpty()) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(OwnShadow.essence(3)), bell.copy(), 999999, 0, 0f));
		}
		// 8.3i: Vesper trades Vorn DNA <-> Dread Essence (and Shadow Essence) 1:1 both ways!
		if (!hasDnaToShadow) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(OwnElite.dna(1)), OwnShadow.essence(1), 999999, 0, 0f));
		if (!hasShadowToDna) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(OwnShadow.essence(1)), OwnElite.dna(1), 999999, 0, 0f));
		ItemStack dreadEss = ChaosGem.stock("dread_essence");
		if (!dreadEss.isEmpty()) {
			if (!hasDnaToDread) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(OwnElite.dna(1)), dreadEss.copy(), 999999, 0, 0f));
			if (!hasDreadToDna) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(dreadEss.copy()), OwnElite.dna(1), 999999, 0, 0f));
		}
	}

	private static void ensureZorpTrades(net.minecraft.world.entity.npc.villager.AbstractVillager v, net.minecraft.server.MinecraftServer s) {
		var offers = v.getOffers();
		boolean hard = Shadows.hard(s);
		if (!hard) {
			offers.removeIf(o -> Wards.JAMMER.equals(ChaosGem.bmId(o.getResult())));
			return;
		}
		for (var o : offers) {
			if (Wards.JAMMER.equals(ChaosGem.bmId(o.getResult()))) return;
		}
		ItemStack cell = ChaosGem.stock("power_cell");
		ItemStack red = ChaosGem.stock("xenite_red");
		if (!cell.isEmpty() && !red.isEmpty()) {
			ItemStack c1 = cell.copy(); c1.setCount(1);
			ItemStack c2 = red.copy(); c2.setCount(8);
			offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(c1), java.util.Optional.of(bmCost(c2)), Wards.jammer(1), 999999, 0, 0f));
		}
	}

	private static void ensureCecilWorldEndDoll(net.minecraft.world.entity.npc.villager.AbstractVillager v, ServerPlayer p) {
		var offers = v.getOffers();
		ItemStack coin = ChaosGem.stock("gutter_coin");
		if (coin.isEmpty()) return;
		ItemStack c8 = coin.copy(); c8.setCount(8);
		addDollTradeIfOwned(offers, c8, WorldEnd.DOLL_ID, WorldEnd.owns(p), () -> WorldEnd.dollItem(false));
		// 8.3k: Cecil also sells Chibi Dolls for #85-#88 once unlocked!
		for (var sp : MythicPack.ALL) {
			String did = "doll_" + sp.key();
			addDollTradeIfOwned(offers, c8, did, MythicPack.owns(p, sp.key()), () -> MythicPack.dollItem(sp.key(), false));
		}
	}

	private static void addDollTradeIfOwned(net.minecraft.world.item.trading.MerchantOffers offers, ItemStack cost, String dollId, boolean owned, java.util.function.Supplier<ItemStack> make) {
		if (!owned) {
			offers.removeIf(o -> dollId.equals(ChaosGem.bmId(o.getResult())));
			return;
		}
		for (var o : offers) if (dollId.equals(ChaosGem.bmId(o.getResult()))) return;
		ItemStack res = make.get();
		if (!res.isEmpty()) offers.add(new net.minecraft.world.item.trading.MerchantOffer(bmCost(cost), res, 999999, 0, 0f));
	}

	private static net.minecraft.world.item.trading.ItemCost bmCost(ItemStack sample) {
		var b = net.minecraft.core.component.DataComponentExactPredicate.builder();
		var cd = sample.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
		if (cd != null) b.expect(net.minecraft.core.component.DataComponents.CUSTOM_DATA, cd);
		var im = sample.get(net.minecraft.core.component.DataComponents.ITEM_MODEL);
		if (im != null) b.expect(net.minecraft.core.component.DataComponents.ITEM_MODEL, im);
		var cn = sample.get(net.minecraft.core.component.DataComponents.CUSTOM_NAME);
		if (cn != null) b.expect(net.minecraft.core.component.DataComponents.CUSTOM_NAME, cn);
		return new net.minecraft.world.item.trading.ItemCost(sample.getItem().builtInRegistryHolder(), sample.getCount(), b.build());
	}
}
