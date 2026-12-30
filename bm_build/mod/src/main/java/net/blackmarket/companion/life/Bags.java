package net.blackmarket.companion.life;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** 5.6: what a follower's own bags are written down as (Axiom's bin; Steve's things). */
final class Bags {
	private Bags() {}
	static JsonElement write(MinecraftServer s, SimpleContainer c) {
		var ops = RegistryOps.create(JsonOps.INSTANCE, s.registryAccess()); JsonArray a = new JsonArray();
		for (int i = 0; i < c.getContainerSize(); i++) { if (c.getItem(i).isEmpty()) continue; int n = i; ItemStack.CODEC.encodeStart(ops, c.getItem(i)).resultOrPartial(x -> {}).ifPresent(j -> { JsonObject o = new JsonObject(); o.addProperty("slot", n); o.add("item", j); a.add(o); }); }
		return a;
	}
	static void read(MinecraftServer s, JsonElement j, SimpleContainer c) {
		if (j == null || !j.isJsonArray()) return; var ops = RegistryOps.create(JsonOps.INSTANCE, s.registryAccess());
		for (var e : j.getAsJsonArray()) { var o = e.getAsJsonObject(); int n = o.get("slot").getAsInt(); if (n < c.getContainerSize()) ItemStack.CODEC.parse(ops, o.get("item")).resultOrPartial(x -> {}).ifPresent(it -> c.setItem(n, it)); }
	}
}
