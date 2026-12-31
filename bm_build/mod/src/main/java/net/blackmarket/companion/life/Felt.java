package net.blackmarket.companion.life;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 7.8: YOU CAN TELL IT LANDED. The owner: "i need a better visual sound/visual indicator my attacks r hitting these mobs & the dread mire. Nothing too distracting, but maybe dread/machine particulates flying off with the hits".
 *   Bits come off whoever it was, away from where they were hit: black muck and a fleck of red off the Dread, scrap and sparks off the Vorn's machines, green slop off their mire. A short, soft knock with it, for you. More of both for a harder hit; your followers' blows are half as much, and make no noise.
 */
final class Felt {
	private Felt() {}
	private static final Map<LivingEntity, Integer> LAST = new WeakHashMap<>();
	static void init() { net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents.AFTER_DAMAGE.register((e, src, base, took, blocked) -> { if (took > 0 && e.level() instanceof ServerLevel lv && src.getEntity() instanceof LivingEntity by) felt(lv, e, by, src.getDirectEntity() == null ? by.position() : src.getDirectEntity().position(), took); }); }
	private static void felt(ServerLevel lv, LivingEntity e, LivingEntity by, Vec3 from, float took) {
		var t = e.entityTags(); boolean ship = t.contains("bm.vsauc"), machine = ship || t.contains(Elites.HOST), slop = t.contains("bm.bmire") || t.contains("bm.wumire"), dread = t.contains(Shadows.HOST) || t.contains("bm.mire"); if (!machine && !slop && !dread) return;
		boolean you = by instanceof ServerPlayer; if (!you && !(by instanceof TamableAnimal f && f.getOwner() != null)) return; if (Life.now - LAST.getOrDefault(e, -9) < (you ? 2 : 6)) return; LAST.put(e, Life.now);
		var b = e.getBoundingBox(); Vec3 c = b.getCenter(), v = from.subtract(c).multiply(1, 0, 1); v = v.lengthSqr() < .01 ? new Vec3(0, 0, 1) : v.normalize(); double y = you ? Math.clamp(by.getEyeY() + by.getLookAngle().y * Math.min(4, by.distanceTo(e)), b.minY + .3, b.maxY - .15) : c.y; Vec3 at = new Vec3(c.x + v.x * b.getXsize() * .55, y, c.z + v.z * b.getZsize() * .55);
		boolean hard = took >= 14; int n = (hard || ship ? 12 : 7) / (you ? 1 : 2); ParticleOptions bit = new BlockParticleOption(ParticleTypes.BLOCK, (machine ? Blocks.NETHERITE_BLOCK : slop ? Blocks.SLIME_BLOCK : Blocks.SCULK).defaultBlockState()), fleck = machine ? ParticleTypes.ELECTRIC_SPARK : new DustParticleOptions(slop ? 0x5CFF70 : 0xFF1028, 1f);
		for (int i = 0; i < n; i++) { double a = (Rooms.rnd(100) - 50) / 50.0, w = .25 + Rooms.rnd(30) / 100.0; lv.sendParticles(i % 3 == 2 ? fleck : bit, at.x, at.y, at.z, 0, v.x * w - v.z * a * .3, .12 + Rooms.rnd(22) / 100.0, v.z * w + v.x * a * .3, 1); }
		if (!dread && !slop) { if (hard) lv.sendParticles(ParticleTypes.SMOKE, at.x, at.y, at.z, 3, .08, .08, .08, .02); } else if (!slop) lv.sendParticles(ParticleTypes.SQUID_INK, at.x, at.y, at.z, hard ? 3 : 1, .06, .06, .06, .05);
		// (8.0, the owner: "did u add particulates and sound effects to Vorn UFOs I hit? Hard to tell Im hitting them": they're a long way up, so it's bigger, and seen from there, and the knock's at your own ear)
		if (ship) { for (int i = 0; i < (you ? 3 : 1); i++) { lv.sendParticles(ParticleTypes.ELECTRIC_SPARK, true, true, at.x, at.y, at.z, 14, .5, .4, .5, .5); lv.sendParticles(ParticleTypes.LAVA, true, true, at.x, at.y, at.z, 3, .4, .2, .4, 0); } if (you) { lv.sendParticles(ParticleTypes.EXPLOSION, true, true, at.x, at.y, at.z, 1, 0, 0, 0, 0); Life.at(by, String.format(java.util.Locale.ROOT, "playsound minecraft:block.anvil.land player @s ~ ~ ~ %.2f %.2f", hard ? .32 : .2, 1.7 + Rooms.rnd(25) / 100.0)); Life.at(by, "playsound minecraft:entity.iron_golem.damage player @s ~ ~ ~ 0.4 1.5"); } return; }
		if (!you) return; double p = .9 + Rooms.rnd(25) / 100.0, k = hard ? .8 : .55;
		for (String s : machine ? new String[] { "minecraft:block.copper.hit", "minecraft:entity.iron_golem.damage" } : new String[] { slop ? "minecraft:block.slime_block.hit" : "minecraft:block.sculk.break", "minecraft:entity.slime.squish" })
			Shadows.run(lv, at, String.format(java.util.Locale.ROOT, "playsound %s hostile @a[distance=..14] ~ ~ ~ %.2f %.2f", s, s.contains("golem") ? k * .5 : k, s.contains("golem") ? p + .6 : p));
	}
}
