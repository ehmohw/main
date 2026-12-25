package net.blackmarket.companion.life;

import net.blackmarket.companion.mixin.ItemDisplayAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Mob;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * [feet] FLIP-FLOPS, SLIPPER DANGLE & SURFACE-AWARE BAREFOOT AUDIO.
 *   - Flip-flops & slippers flap as they walk, and gently dangle half-off the toes when lounging, kicking off a ledge, or entranced!
 *   - Barefoot steps adapt to the block underfoot (wood patter, crisp stone pat, muffled carpet/moss, water/mud splish, sand rustle),
 *     plus faint long-toenail clicks on hard stone/wood (length == 1) and delicate anklet bell/shell chimes!
 */
public final class Flops {
	private Flops() {}
	private static final class F { float was, now; boolean hangs, bare; }
	private static final Map<Integer, F> ALL = new HashMap<>();

	public static void tick(Minecraft mc) {
		if (mc.level == null) { ALL.clear(); return; }
		Set<Integer> seen = new HashSet<>();
		long time = mc.level.getGameTime();
		for (ClientLife.Body b : ClientLife.BODIES.values()) for (int i = 0; i < b.parts.length && i < b.roles.length; i++) {
			if (!b.roles[i].equals("legr") && !b.roles[i].equals("legl") || !(mc.level.getEntity(b.parts[i]) instanceof Display.ItemDisplay d) || !(mc.level.getEntity(b.host) instanceof Mob h)) continue;
			var item = ((ItemDisplayAccess) d).bm$item();
			var id = item.get(DataComponents.ITEM_MODEL);
			if (id == null) continue;
			String path = id.getPath();
			boolean bare = path.startsWith("unshod_") || path.startsWith("polish_");
			boolean flip = path.startsWith("flip_"), slip = path.startsWith("slipper_");
			if (!bare && !flip && !slip || !(Anim.raw(d.getId()) instanceof Display.RenderState rs)) continue;
			seen.add(d.getId()); F f = ALL.computeIfAbsent(d.getId(), k -> new F()); if (f.bare) f.bare = false; else f.was = f.now;
			double go = Math.hypot(h.getX() - h.xo, h.getZ() - h.zo);
			Quaternionf q = new Quaternionf().rotateX(Steps.angle(b.host, b.roles[i]) * (float) Math.PI / 180f).mul(new Quaternionf(rs.transformation().get(d.calculateInterpolationProgress(1)).leftRotation()));
			float back = (float) Math.toDegrees(Math.asin(Math.max(-1, Math.min(1, -new Vector3f(0, -1, 0).rotate(q).z))));
			var cmd = item.get(DataComponents.CUSTOM_MODEL_DATA);
			if (bare) {
				if (go > 0.015 && h.onGround() && !h.isPassenger()) {
					f.was = Math.min(f.was, back);
					if (f.was < -5 && back > f.was + 3) {
						f.was = 90;
						stepSound(mc, h, cmd);
					}
					if (back > 4) f.was = 0;
				} else f.was = 0;
				f.now = 0; f.bare = true; continue;
			}
			// Flip-flop & slipper dangling while lounging, sitting with legs up/kicking, or entranced in front of the Hypno-Tron
			ClientLife.State st = ClientLife.STATES.get(b.host);
			boolean loungeDangle = st != null && (st.g.startsWith("sits/") || st.g.startsWith("shoes/") || (st.flags & 1024) != 0);
			boolean tranceDangle = cmd != null && cmd.flags().size() > 2 && cmd.flags().get(2);
			if ((loungeDangle || tranceDangle) && go <= 0.015) {
				boolean right = b.roles[i].equals("legr");
				// Half-off trance dangle lifts one heel gently; lounging sways both soles loosely!
				float sway = tranceDangle && !right ? 0f : 11f + 5f * (float) Math.sin(time * 0.14 + (right ? 0.0 : 1.9));
				f.now += (sway - f.now) * 0.28f;
				f.hangs = false;
				continue;
			}
			float to = go > 0.015 && h.onGround() && !h.isPassenger() ? Math.max(0, Math.min(1, (back - 1.5f) / 11f)) * (slip ? 14 : 21) : 0;
			f.now += (to - f.now) * (to < f.now ? 0.7f : 0.5f);
			if (f.now > 7) f.hangs = true;
			else if (f.hangs && f.now < 3) {
				f.hangs = false;
				sound(mc, h, slip ? "block.wool.step" : "item.book.put", slip ? 0.16f : 0.22f, slip ? 1.35f : 1.55f);
			}
		}
		ALL.keySet().retainAll(seen);
	}

	private static void stepSound(Minecraft mc, Mob h, net.minecraft.world.item.component.CustomModelData cmd) {
		var at = h.blockPosition();
		var in = mc.level.getBlockState(at);
		var under = mc.level.getBlockState(at.below());
		String path = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(under.getBlock()).getPath();
		boolean wet = !mc.level.getFluidState(at).isEmpty() || path.contains("mud") || (cmd != null && cmd.floats().size() > ShoePose.SOLE && Math.round(cmd.floats().get(ShoePose.SOLE)) == 4);
		boolean soft = in.is(net.minecraft.tags.BlockTags.WOOL_CARPETS) || in.getBlock().toString().contains("moss") || under.is(net.minecraft.tags.BlockTags.WOOL) || path.contains("moss") || under.is(net.minecraft.tags.BlockTags.SNOW);
		boolean wood = under.is(net.minecraft.tags.BlockTags.PLANKS) || under.is(net.minecraft.tags.BlockTags.LOGS) || path.contains("wood") || path.contains("bamboo");
		boolean sand = under.is(net.minecraft.tags.BlockTags.SAND) || path.contains("gravel") || path.contains("dirt") || path.contains("grass");
		boolean hard = !soft && !sand && !wet;
		if (wet) sound(mc, h, "entity.generic.splash", 0.18f, 1.55f);
		else if (soft) sound(mc, h, "block.wool.step", 0.16f, 1.25f);
		else if (wood) sound(mc, h, "block.wood.step", 0.20f, 1.48f);
		else if (sand) sound(mc, h, "block.sand.step", 0.18f, 1.32f);
		else sound(mc, h, "entity.chicken.step", 0.28f, 1.35f);
		// Long toenails click softly on hard stone/wood (pays off Emma's own line in shoes.txt!)
		boolean longNails = cmd != null && cmd.floats().size() > ShoePose.LENGTH && cmd.floats().get(ShoePose.LENGTH) >= 0.5f;
		if (longNails && (hard || wood)) sound(mc, h, "block.bone_block.step", 0.09f, 1.95f);
		// Anklet bell jingle or seashell clink!
		boolean bell = cmd != null && cmd.flags().size() > 1 && cmd.flags().get(1);
		int jewel = cmd != null && cmd.floats().size() > ShoePose.JEWEL ? Math.round(cmd.floats().get(ShoePose.JEWEL)) : 0;
		if (bell) sound(mc, h, "block.note_block.bell", 0.08f, 1.92f);
		else if (jewel == 2) sound(mc, h, "block.amethyst_block.chime", 0.07f, 1.85f);
	}
	private static void sound(Minecraft mc, Mob h, String what, float loud, float pitch) {
		mc.level.playLocalSound(h.getX(), h.getY(), h.getZ(), net.minecraft.sounds.SoundEvent.createVariableRangeEvent(net.minecraft.resources.Identifier.withDefaultNamespace(what)), net.minecraft.sounds.SoundSource.NEUTRAL, loud, pitch + mc.level.getRandom().nextFloat() * 0.25f, false);
	}
	/** which of the sole's models, for that part (by its number) */
	public static float at(int id) { F f = ALL.get(id); return f == null ? 0 : (f.was + (f.now - f.was) * Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false)) / 2f; }
}
