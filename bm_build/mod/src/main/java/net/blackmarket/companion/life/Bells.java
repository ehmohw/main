package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** (mixin/BellMixin's way in to Nests) */
public final class Bells {
	private Bells() {}
	public static void rang(ServerLevel lv, BlockPos at) { if (Roster.ready()) Nests.rang(lv, at.immutable()); }
}
