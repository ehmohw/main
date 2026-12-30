package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;

/** 7.2 (body/Fleet): a deck that moves takes you with it. The game carries nobody on a thing that isn't a vehicle, and you're moved by your own client: so it's done here, by as much as the deck moved */
public final class Decks {
	private Decks() {}
	private static Map<Integer, Vec3> was = new HashMap<>();
	public static void tick(Minecraft mc) {
		var p = mc.player; if (p == null || mc.level == null) { was.clear(); return; } Map<Integer, Vec3> now = new HashMap<>(); boolean done = p.isPassenger() || p.isSpectator() || p.getAbilities().flying;
		for (Interaction d : mc.level.getEntitiesOfClass(Interaction.class, p.getBoundingBox().inflate(8), i -> i.getCustomName() != null && "bm.deck".equals(i.getCustomName().getString()))) {
			Vec3 at = d.position(), o = was.get(d.getId()); now.put(d.getId(), at); if (done || o == null || o.distanceToSqr(at) > 9) continue; Vec3 by = at.subtract(o); double top = d.getBoundingBox().maxY, half = d.getBbWidth() / 2 + .3;
			if (Math.abs(p.getX() - o.x) > half || Math.abs(p.getZ() - o.z) > half || p.getY() < top - by.y - .45 || p.getY() > top - by.y + 1.6 + Math.max(0, p.getDeltaMovement().y)) continue; done = true; if (by.lengthSqr() < 1e-9) continue;
			// (off the ground, a jump: carried along, but not up and down)
			boolean feet = p.getY() < top - by.y + .12 && p.getDeltaMovement().y <= .01; p.move(MoverType.SELF, new Vec3(by.x, 0, by.z)); if (feet) { p.setPos(p.getX(), top + .001, p.getZ()); p.setOnGround(true); p.fallDistance = 0; }
		}
		was = now;
	}
}
