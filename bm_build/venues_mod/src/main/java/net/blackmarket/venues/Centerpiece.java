package net.blackmarket.venues;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import java.util.List;

/**
 * Player-built Town Centerpiece (tree, statue, plaza, square) for holiday celebrations,
 * community meetups, and festival chimes.
 */
public final class Centerpiece {
	private Centerpiece() {}

	private static final List<String> CHEERS = List.of(
		"Emma: Everyone gather 'round! It looks SO pretty today!",
		"Celi: Alright, alright — who brought the snacks?",
		"Leo: Good crowd. Proud of this town.",
		"Ava: The lights look lovely by the centerpiece.",
		"Chef: Hot dishes are ready by the square!",
		"The Gem of Chaos: (drifts over the crowd, turning one snowflake into a tiny violet star)"
	);

	public static void celebrate(ServerPlayer p, VenueData.Venue v) {
		if (v.kind() != VenueData.Type.CENTERPIECE) {
			p.sendOverlayMessage(Component.literal("That venue isn't a Town Centerpiece.").withColor(0xD8B090));
			return;
		}
		ServerLevel lv = Venues.levelOf(p.level().getServer(), v.dim);
		if (lv == null) return;
		BlockPos bp = new BlockPos(v.x, v.y, v.z);
		long day = lv.getDefaultClockTime() / 24000L;
		v.lastGatherDay = day;
		VenueData.log(day, p.getName().getString(), "Hosted a gathering at " + v.name, 0);
		VenueData.dirty = true;

		if (lv.isPositionEntityTicking(bp)) {
			lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, bp.getX() + 0.5, bp.getY() + 1.5, bp.getZ() + 0.5, 24, 3.0, 1.8, 3.0, 0.05);
			lv.sendParticles(ParticleTypes.END_ROD, bp.getX() + 0.5, bp.getY() + 2.5, bp.getZ() + 0.5, 20, 2.5, 2.0, 2.5, 0.03);
			lv.playSound(null, bp, SoundEvents.BELL_RESONATE, SoundSource.BLOCKS, 1.0f, 1.15f);
		}
		String cheer = CHEERS.get((int) Math.floorMod(day + p.tickCount, CHEERS.size()));
		for (ServerPlayer sp : p.level().getServer().getPlayerList().getPlayers()) {
			sp.sendSystemMessage(Component.literal("★ [" + v.name + "] ").withColor(0xFF9AC8).append(Component.literal(cheer).withColor(0xF8F0E8)));
		}
	}
}
