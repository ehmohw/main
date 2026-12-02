package net.blackmarket.companion;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.pack.PackActivationType;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/** A player with the mod gets the Black Market resource pack built in, on by default (it can still be turned off). */
public class BMCompanionClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		FabricLoader.getInstance().getModContainer("bmcompanion").ifPresent(mod ->
			ResourceLoader.registerBuiltinPack(Identifier.fromNamespaceAndPath("bmcompanion", "blackmarket"), mod,
				Component.literal("Black Market"), PackActivationType.DEFAULT_ENABLED));
	}
}
