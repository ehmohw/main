package net.blackmarket.companion.life;

import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.List;

/** 3.7x: the owner: "The wreath lags slightly behind a door when opening it". Your own game swings a door the moment you touch it, and the server's word on the wreath came a few ticks after. What hangs on a door is put where the door is here, as soon as it's moved. */
public final class DoorPieces {
	private DoorPieces() {}
	private record On(Display.ItemDisplay d, String kind, long door, boolean front) {}
	private static List<On> all = List.of(); private static int since;

	public static void tick(Minecraft mc) {
		if (mc.level == null) { all = List.of(); return; }
		if (++since % 10 == 0) {
			List<On> o = new ArrayList<>();
			for (var e : mc.level.entitiesForRendering()) if (e instanceof Display.ItemDisplay d && ((ItemDisplayAccess) d).bm$item().get(DataComponents.CUSTOM_DATA) instanceof CustomData c) { CompoundTag t = c.copyTag(); if (t.contains("bmdecor") && t.contains("door")) o.add(new On(d, t.getStringOr("bmdecor", ""), t.getLongOr("door", 0), t.getBooleanOr("front", true))); }
			all = o;
		}
		for (On x : all) {
			if (x.d.isRemoved()) continue;
			Decor.Hung h = Decor.hung(mc.level, x.kind, x.door, x.front);
			if (h == null || x.d.position().distanceToSqr(h.at()) < 1e-5 && Math.abs(x.d.getYRot() - h.yaw()) < 0.01) continue;
			if (x.d.getInterpolation() != null) x.d.getInterpolation().cancel();
			x.d.snapTo(h.at(), h.yaw(), 0);
		}
	}
}
