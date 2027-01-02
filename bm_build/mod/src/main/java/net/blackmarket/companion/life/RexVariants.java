package net.blackmarket.companion.life;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * 8.3k: The Atomic Rex (Godzilla) Variant System — Monsterverse / Minus One / GxK Evolved (Pink).
 *
 * Swaps the default `bm:rx_atomic_<part>[_charged]` item models cleanly to `bm:rx_minus1_*` or `bm:rx_evolved_*`
 * across companion Rex, Full-Size Rex, Ridden Rex, and Home-Room Rex, without ever touching Mecha Rex (`_c1`)
 * or wardrobe recolours (`_c2.._c7`). Also drives Minus One glacial-volcanic & Evolved neon-pink breath VFX.
 */
public final class RexVariants {
	public static final int CODE_MENU = 101120;
	public static final int CODE_MV = 101121;
	public static final int CODE_M1 = 101122;
	public static final int CODE_EV = 101123;

	public static final int VARIANT_MV = 0;       // Monsterverse Godzilla (default)
	public static final int VARIANT_MINUS1 = 1;   // Godzilla Minus One
	public static final int VARIANT_EVOLVED = 2;  // Godzilla x Kong: The New Empire (Evolved Pink)

	private static final String KEY = "rex_variant";
	private static final String[] PREFIXES = { "rx_atomic_", "rx_minus1_", "rx_evolved_" };

	private static final DustParticleOptions PINK_CORE = new DustParticleOptions(0xFF3EA8, 1.55f);
	private static final DustParticleOptions PINK_HOT = new DustParticleOptions(0xFFB4EC, 1.25f);
	private static final DustParticleOptions M1_CYAN = new DustParticleOptions(0x52E8FF, 1.55f);
	private static final DustParticleOptions M1_WHITE = new DustParticleOptions(0xE8FCFF, 1.2f);

	private RexVariants() {}

	public static int get(UUID id) {
		Town.House h = Town.of(id);
		long v = h.did.getOrDefault(KEY, 0L);
		return (v >= 0 && v <= 2) ? (int) v : 0;
	}

	public static void set(ServerPlayer p, int variant) {
		int v = Math.max(0, Math.min(2, variant));
		Town.House h = Town.of(p.getUUID());
		h.did.put(KEY, (long) v);
		Town.dirty = true;
		applyAround(p, v);
		ServerLevel lv = (ServerLevel) p.level();
		if (v == VARIANT_EVOLVED) {
			lv.playSound(null, p.blockPosition(), SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.9f, 1.35f);
			lv.sendParticles(PINK_CORE, p.getX(), p.getY() + 1.4, p.getZ(), 24, 1.0, 0.8, 1.0, 0.04);
			p.sendSystemMessage(Component.literal("The Atomic Rex: ").withColor(0xFF5EC2)
					.append(Component.literal("Evolved (Pink) form active — crystalline fins & rose-atomic energy!").withColor(0xFFD0F0)));
		} else if (v == VARIANT_MINUS1) {
			lv.playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.PLAYERS, 0.7f, 0.65f);
			lv.sendParticles(M1_CYAN, p.getX(), p.getY() + 1.4, p.getZ(), 24, 1.0, 0.8, 1.0, 0.04);
			p.sendSystemMessage(Component.literal("The Atomic Rex: ").withColor(0x88E8FF)
					.append(Component.literal("Godzilla Minus One form active — volcanic hide & extending Heat Ray plates!").withColor(0xD8F6FF)));
		} else {
			lv.playSound(null, p.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 0.8f, 0.85f);
			p.sendSystemMessage(Component.literal("The Atomic Rex: ").withColor(0x5AC8FF)
					.append(Component.literal("Monsterverse Godzilla form active!").withColor(0xC8EAFF)));
		}
	}

	public static String label(int v) {
		return switch (v) {
			case VARIANT_MINUS1 -> "Minus One";
			case VARIANT_EVOLVED -> "Evolved (Pink)";
			default -> "Monsterverse";
		};
	}

	public static int labelColor(int v) {
		return switch (v) {
			case VARIANT_MINUS1 -> 0xA8F0FF;
			case VARIANT_EVOLVED -> 0xFF72CA;
			default -> 0x62CCFF;
		};
	}

	public static ActionButton menuButton(ServerPlayer p) {
		int cur = get(p.getUUID());
		MutableComponent lbl = Component.literal("Godzilla Form: " + label(cur))
				.withStyle(x -> x.withColor(labelColor(cur)).withItalic(false));
		Component tip = Component.literal("Switch between Monsterverse Godzilla, Godzilla Minus One, and GxK Evolved (Pink).")
				.withStyle(x -> x.withColor(0xAAAAAA).withItalic(false));
		return new ActionButton(
				new CommonButtonData(lbl, Optional.of(tip), 150),
				Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + CODE_MENU)))
		);
	}

	public static boolean action(ServerPlayer p, int code) {
		if (code < CODE_MENU || code > CODE_EV) return false;
		if (code == CODE_MENU) { openMenu(p); return true; }
		if (code == CODE_MV) { set(p, VARIANT_MV); return true; }
		if (code == CODE_M1) { set(p, VARIANT_MINUS1); return true; }
		if (code == CODE_EV) { set(p, VARIANT_EVOLVED); return true; }
		return false;
	}

	public static void openMenu(ServerPlayer p) {
		int cur = get(p.getUUID());
		List<ActionButton> btns = new ArrayList<>();
		btns.add(choiceBtn("Monsterverse Godzilla" + (cur == VARIANT_MV ? "  [Active]" : ""),
				"Basalt-slate scales, sculpted gill slits, and towering jagged Cherenkov-blue maple-leaf dorsal fins.",
				0x62CCFF, CODE_MV));
		btns.add(choiceBtn("Godzilla Minus One" + (cur == VARIANT_MINUS1 ? "  [Active]" : ""),
				"Volcanic scarred obsidian hide and razor-spiked ivory fins that pop outward and blaze ice-cyan when charging.",
				0xB0F4FF, CODE_M1));
		btns.add(choiceBtn("GxK Evolved (Pink)" + (cur == VARIANT_EVOLVED ? "  [Active]" : ""),
				"Sleeker armored physique, swept neon magenta-pink crystal fins, elbow & tail thagomizer spurs, and pink atomic breath.",
				0xFF6BC8, CODE_EV));

		CommonDialogData common = new CommonDialogData(
				Component.literal("The Atomic Rex — Godzilla Forms").withStyle(x -> x.withColor(0x62CCFF).withBold(true).withItalic(false)),
				Optional.empty(),
				true,
				false,
				net.minecraft.server.dialog.DialogAction.CLOSE,
				List.of(new PlainMessage(Component.literal(
						"Choose your Godzilla form. Applies to default Atomic Rex (Mecha Rex & wardrobe recolours stay unchanged)."), 260)),
				List.of()
		);
		p.openDialog(Holder.direct(new MultiActionDialog(common, btns, Optional.empty(), 1)));
	}

	private static ActionButton choiceBtn(String text, String tip, int color, int code) {
		return new ActionButton(
				new CommonButtonData(
						Component.literal(text).withStyle(x -> x.withColor(color).withItalic(false)),
						Optional.of(Component.literal(tip).withStyle(x -> x.withColor(0xBBBBBB).withItalic(false))),
						220
				),
				Optional.of(new StaticAction(new ClickEvent.RunCommand("/trigger bm.act set " + code)))
		);
	}

	public static LiteralArgumentBuilder<CommandSourceStack> command() {
		return Commands.literal("rex")
				.then(Commands.literal("monsterverse").executes(ctx -> { set(ctx.getSource().getPlayerOrException(), VARIANT_MV); return 1; }))
				.then(Commands.literal("minus1").executes(ctx -> { set(ctx.getSource().getPlayerOrException(), VARIANT_MINUS1); return 1; }))
				.then(Commands.literal("evolved").executes(ctx -> { set(ctx.getSource().getPlayerOrException(), VARIANT_EVOLVED); return 1; }))
				.then(Commands.literal("pink").executes(ctx -> { set(ctx.getSource().getPlayerOrException(), VARIANT_EVOLVED); return 1; }))
				.executes(ctx -> {
					openMenu(ctx.getSource().getPlayerOrException());
					return 1;
				});
	}

	public static void tick(MinecraftServer sv) {
		if ((Life.now & 1L) != 0L) return; // every 2 ticks
		for (ServerPlayer p : sv.getPlayerList().getPlayers()) {
			int v = get(p.getUUID());
			applyAround(p, v);
		}
	}

	private static void applyAround(ServerPlayer p, int variant) {
		ServerLevel lv = (ServerLevel) p.level();
		// Check follower Rex hosts, ridden Rex mount, and home room Rex
		List<Entity> anchors = new ArrayList<>();
		for (Life.S st : Life.crew(p)) {
			if (st.r != null && "rex".equals(st.r.key) && st.f != null && st.f.isAlive()) {
				anchors.add(st.f);
			}
		}
		if (p.getVehicle() != null && p.getVehicle().entityTags().contains("bm.rxh")) {
			anchors.add(p.getVehicle());
		}
		// Also catch room Rex or full-size Rex near the player
		if (anchors.isEmpty() && variant != VARIANT_MV) {
			anchors.add(p);
		}
		if (anchors.isEmpty()) return;

		String targetPrefix = PREFIXES[variant];
		boolean anyCharged = false;
		Vec3 chargedCenter = null;
		float yaw = p.getYRot();

		for (Entity anchor : anchors) {
			if (anchor.level() != lv) continue;
			AABB box = anchor.getBoundingBox().inflate(18.0);
			List<Display.ItemDisplay> displays = lv.getEntitiesOfClass(Display.ItemDisplay.class, box, RexVariants::isRexDisplay);
			for (Display.ItemDisplay d : displays) {
				ItemStack st = d.getItemStack();
				if (st.isEmpty()) continue;
				Identifier id = st.get(DataComponents.ITEM_MODEL);
				if (id == null || !"bm".equals(id.getNamespace())) continue;
				String path = id.getPath();
				// Never touch Mecha Rex or wardrobe recolours (_c1.._c7)!
				if (path.startsWith("rx_mecha_") || hasCostumeSuffix(path)) continue;

				String matchedPrefix = null;
				for (String pf : PREFIXES) {
					if (path.startsWith(pf)) { matchedPrefix = pf; break; }
				}
				if (matchedPrefix == null) continue;

				if (path.endsWith("_charged")) {
					anyCharged = true;
					if (chargedCenter == null) {
						chargedCenter = d.position();
						yaw = d.getYRot();
					}
				}
				if (!matchedPrefix.equals(targetPrefix)) {
					String newPath = targetPrefix + path.substring(matchedPrefix.length());
					ItemStack copy = st.copy();
					copy.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", newPath));
					d.setItemStack(copy);
				}
			}
		}

		// Matching variant VFX when charging / breathing or idle shimmer!
		if (anyCharged && chargedCenter != null) {
			double rad = Math.toRadians(yaw);
			double fx = -Math.sin(rad), fz = Math.cos(rad);
			if (variant == VARIANT_EVOLVED) {
				lv.sendParticles(PINK_CORE, chargedCenter.x, chargedCenter.y + 0.6, chargedCenter.z, 6, 0.7, 0.8, 0.7, 0.02);
				lv.sendParticles(PINK_HOT, chargedCenter.x + fx * 1.4, chargedCenter.y + 0.9, chargedCenter.z + fz * 1.4, 4, 0.25, 0.25, 0.25, 0.03);
				if ((Life.now % 4) == 0) {
					for (int step = 2; step <= 8; step += 2) {
						lv.sendParticles(PINK_CORE, chargedCenter.x + fx * step, chargedCenter.y + 0.8, chargedCenter.z + fz * step, 2, 0.16, 0.16, 0.16, 0.01);
					}
				}
			} else if (variant == VARIANT_MINUS1) {
				lv.sendParticles(M1_CYAN, chargedCenter.x, chargedCenter.y + 0.6, chargedCenter.z, 6, 0.7, 0.8, 0.7, 0.02);
				lv.sendParticles(M1_WHITE, chargedCenter.x + fx * 1.4, chargedCenter.y + 0.9, chargedCenter.z + fz * 1.4, 4, 0.25, 0.25, 0.25, 0.03);
				if ((Life.now % 6) == 0) {
					lv.sendParticles(ParticleTypes.LARGE_SMOKE, chargedCenter.x, chargedCenter.y + 0.4, chargedCenter.z, 2, 0.5, 0.4, 0.5, 0.02);
				}
			}
		} else if (variant == VARIANT_EVOLVED && (Life.now % 14) == 0 && !anchors.isEmpty() && anchors.get(0) != p) {
			Entity a = anchors.get(0);
			lv.sendParticles(PINK_HOT, a.getX(), a.getY() + 1.5, a.getZ(), 2, 0.45, 0.5, 0.45, 0.01);
		}
	}

	private static boolean isRexDisplay(Display.ItemDisplay d) {
		for (String tag : d.entityTags()) {
			if (tag.startsWith("bm.ryp_") || tag.startsWith("bm.rxp_") || tag.equals("bm.rysel") || tag.equals("bm.rxsel")) {
				return true;
			}
		}
		ItemStack st = d.getItemStack();
		if (st.isEmpty()) return false;
		Identifier id = st.get(DataComponents.ITEM_MODEL);
		if (id == null || !"bm".equals(id.getNamespace())) return false;
		String p = id.getPath();
		return p.startsWith("rx_atomic_") || p.startsWith("rx_minus1_") || p.startsWith("rx_evolved_");
	}

	private static boolean hasCostumeSuffix(String path) {
		int len = path.length();
		return len >= 3 && path.charAt(len - 3) == '_' && path.charAt(len - 2) == 'c' && Character.isDigit(path.charAt(len - 1));
	}
}
