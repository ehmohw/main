package net.blackmarket.companion.life;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * 5.6: WHO TURNS UP AT HOME. The owner: "Both are obtained through at-home only interactions." It looks over your loaded rooms every ten seconds; once what somebody's waiting for is so, they're stood there half a minute later, and a right-click makes them
 * yours (the pack's p30X/enc). Nobody comes twice, and nobody who's met you is waited for.
 *   Emerson: Emma and Ava live near each other.  Axel: Emma's room is by a dappled forest.  The GameBoy: the Gem of Creativity and the Glitch share a room.  Aristocratus: Cecil and Democratus are in one house.
 *   Axiom: Axel and Dennis share a room.  Patch: the Gems of Chaos and Creativity are in one house, and there are three worn-out things in a chest there. It says so a while beforehand, and it uses those three and nothing else.
 * And Patch at home: once a day, a bit of wear off one thing in its room's chests. Out with you, near broken, it breaks, and it's better than before (once in ten minutes).
 */
final class Newcomers {
	private Newcomers() {}
	private record Who(String key, String tag, int n, String at, String says) {}
	private static final List<Who> ALL = List.of(new Who("emerson", "ym", 304, "emma", "The tide's in, and there's a knock at Emma's door."), new Who("axel", "yx", 305, "emma", "There are leaves blowing in under Emma's door. Somebody's outside."), new Who("gameboy", "gg", 306, "glitch", "Something in the Glitch's room just went PING."),
		new Who("aristo", "ys", 307, "cecil", "Cecil is shouting at somebody. He sounds delighted. There's a guest."), new Who("axiom", "xj", 308, "axel", "The floor shakes, slowly, four times. Axel has a visitor. It's a large one."), new Who("patch", "zp", 309, "gem", "A crash, a jingle, and a long silence. Something's sitting in the pieces."));
	private static final Map<String, Integer> DUE = new HashMap<>(), TOLD = new HashMap<>();
	private static final Map<String, Long> MENDED = new HashMap<>();
	private static final Map<UUID, Integer> BETTER = new HashMap<>();
	static void stopping() { DUE.clear(); TOLD.clear(); MENDED.clear(); BETTER.clear(); }

	/** (Life, each second) */
	static void tick(MinecraftServer s) {
		for (Life.S st : List.copyOf(Life.STATES.values())) if (st.r.key.equals("patch") && st.f.isAlive() && st.f.getHealth() < st.f.getMaxHealth() * 0.4f && st.f.getOwner() instanceof ServerPlayer p && Life.now >= BETTER.getOrDefault(p.getUUID(), -1000000)) better(p, st);
		if (Life.now % 200 >= 20) return;
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.isSpectator()) continue;
			hero(s, p); money(s, p);
			List<Rooms.Live> home = new ArrayList<>(); String me = p.getStringUUID(); for (Rooms.Live l : Rooms.LIVE.values()) if (l.r.owner.equals(me) && l.scan != null && !l.scan.stands.isEmpty()) home.add(l);
			for (Rooms.Live l : home) if (l.r.key.equals("patch") && l.host != null) mend(s, p, l);
			if (home.isEmpty()) continue;
			for (Who w : ALL) {
				if (p.entityTags().contains("bm." + w.tag + "met")) continue;
				Rooms.Live at = ready(s, p, home, w); String k = me + w.key;
				if (at == null) { DUE.remove(k); continue; }
				int due = DUE.computeIfAbsent(k, x -> Life.now + 600); if (Life.now < due) continue;
				DUE.put(k, Life.now + 12000); come(s, p, at, w);
			}
		}
	}
	/** 5.8: Allie Avenger. The owner: "She is recruited once you've set up your first outdoor venue area (she's there to help protect the citizens!)": half a minute after, while you're there, she lands on it */
	private static void hero(MinecraftServer s, ServerPlayer p) {
		if (p.entityTags().contains("bm.zxmet")) return; BlockPos v = Townsfolk.openAir(p); String k = p.getStringUUID() + "allie"; if (v == null) { DUE.remove(k); return; }
		int due = DUE.computeIfAbsent(k, x -> Life.now + 400); if (Life.now < due) return; DUE.put(k, Life.now + 12000); ServerLevel lv = p.level(); BlockPos b = null;
		for (int i = 0; i < 60 && b == null; i++) { BlockPos q = v.offset(Rooms.rnd(9) - 4, 0, Rooms.rnd(9) - 4); for (int y = 2; y >= -3; y--) { BlockPos u = q.above(y); if (lv.getBlockState(u).getCollisionShape(lv, u).isEmpty() && lv.getBlockState(u.above()).getCollisionShape(lv, u.above()).isEmpty() && lv.getBlockState(u.below()).isFaceSturdy(lv, u.below(), net.minecraft.core.Direction.UP) && lv.getBlockState(u).getFluidState().isEmpty()) { b = u; break; } } }
		if (b == null) b = p.blockPosition(); String at = "execute in " + lv.dimension().identifier() + " positioned " + (b.getX() + 0.5) + " " + b.getY() + " " + (b.getZ() + 0.5) + " run ";
		for (String c : List.of("function bm:p310/enc/place", "particle minecraft:heart ~ ~1 ~ 0.6 0.6 0.6 0 10", "particle minecraft:firework ~ ~0.6 ~ 0.3 0.3 0.3 0.2 40", "playsound minecraft:entity.firework_rocket.large_blast neutral @a[distance=..40] ~ ~ ~ 1 1.2")) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), at + c);
		p.sendSystemMessage(Component.literal("Something pink has just landed in the middle of your venue. It bounced. Twice. It's getting up.").withColor(0xE8D8B0).withStyle(x -> x.withItalic(true)));
	}
	/** 6.5: Vivienne Vault. Sixty-four gold ingots on you (bars or blocks, a block's nine), above ground or in anybody's house, and a quarter of a minute: she's heard */
	private static void money(MinecraftServer s, ServerPlayer p) {
		if (p.entityTags().contains("bm.vvmet") || p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return; String k = p.getStringUUID() + "vivi"; int n = 0; for (int i = 0; i < p.getInventory().getContainerSize(); i++) { var it = p.getInventory().getItem(i); if (it.is(net.minecraft.world.item.Items.GOLD_INGOT)) n += it.getCount(); else if (it.is(net.minecraft.world.item.Items.GOLD_BLOCK)) n += 9 * it.getCount(); } if (n < 64) { DUE.remove(k); return; }
		int due = DUE.computeIfAbsent(k, x -> Life.now + 300); if (Life.now < due || Chatter.hushed(p) || p.isPassenger()) return; ServerLevel lv = p.level(); BlockPos b = null, v = p.blockPosition();
		for (int i = 0; i < 90 && b == null; i++) { BlockPos q = v.offset(Rooms.rnd(11) - 5, 0, Rooms.rnd(11) - 5); if (q.distManhattan(v) < 3) continue; for (int y = 2; y >= -3; y--) { BlockPos u = q.above(y); if (lv.getBlockState(u).getCollisionShape(lv, u).isEmpty() && lv.getBlockState(u.above()).getCollisionShape(lv, u.above()).isEmpty() && lv.getBlockState(u.below()).isFaceSturdy(lv, u.below(), net.minecraft.core.Direction.UP) && lv.getBlockState(u).getFluidState().isEmpty()) { b = u; break; } } }
		if (b == null) { DUE.put(k, Life.now + 200); return; } DUE.put(k, Life.now + 12000); String at = "execute in " + lv.dimension().identifier() + " positioned " + (b.getX() + 0.5) + " " + b.getY() + " " + (b.getZ() + 0.5) + " run ";
		for (String c : List.of("function bm:p312/enc/place", "particle minecraft:wax_on ~ ~1 ~ 0.6 0.8 0.6 0 40", "particle minecraft:large_smoke ~ ~0.4 ~ 0.4 0.3 0.4 0.01 14", "playsound minecraft:block.vault.open_shutter neutral @a[distance=..32] ~ ~ ~ 1 1.1", "playsound minecraft:block.note_block.bell neutral @a[distance=..32] ~ ~ ~ 1 1.8")) s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), at + c);
		p.sendSystemMessage(Component.literal("Tick. Tick. Tick. Somebody in a very small hat is standing behind you, and she isn't looking at your face. She's looking at your pockets.").withColor(0xE8D8B0).withStyle(x -> x.withItalic(true)));
	}
	private static Rooms.Live of(List<Rooms.Live> home, String key) { for (Rooms.Live l : home) if (l.r.key.equals(key)) return l; return null; }
	private static double far(Rooms.Live a, Rooms.Live b) { return !a.r.dim.equals(b.r.dim) ? 1e9 : Math.sqrt(Math.pow(a.r.x - b.r.x, 2) + Math.pow(a.r.z - b.r.z, 2) + Math.pow(a.r.y - b.r.y, 2)); }
	private static boolean two(List<Rooms.Live> home, String a, String b, boolean one, double r) { for (Rooms.Live x : home) if (x.r.key.equals(a)) for (Rooms.Live y : home) if (y.r.key.equals(b) && (one ? Holidays.one(x.scan, y.scan) : far(x, y) <= r)) return true; return false; }
	private static Rooms.Live ready(MinecraftServer s, ServerPlayer p, List<Rooms.Live> home, Who w) {
		Rooms.Live at = of(home, w.at);
		boolean ok = at != null && switch (w.key) {
			case "emerson" -> two(home, "emma", "ava", false, 96);
			case "axel" -> woods(Rooms.level(s, at.r), at.r);
			case "gameboy" -> two(home, "gem", "glitch", true, 0);
			case "aristo" -> two(home, "cecil", "demo", false, 28);
			case "axiom" -> two(home, "axel", "dennis", true, 0);
			default -> two(home, "chaos", "gem", false, 28) && bits(s, p, home);
		};
		return ok ? at : null;
	}
	private static boolean woods(ServerLevel lv, Rooms.Room r) {
		if (lv == null) return false;
		for (int x = -64; x <= 64; x += 32) for (int z = -64; z <= 64; z += 32) { BlockPos b = new BlockPos(r.x + x, r.y, r.z + z); if (lv.isLoaded(b) && lv.getBiome(b).unwrapKey().map(k -> k.identifier().getPath().contains("dappled")).orElse(false)) return true; }
		return false;
	}
	private static void come(MinecraftServer s, ServerPlayer p, Rooms.Live l, Who w) {
		if (w.key.equals("patch") && !use(s, l)) return;
		BlockPos b = l.scan.stands.get(Rooms.rnd(l.scan.stands.size())); for (int i = 0; i < 12; i++) { BlockPos q = l.scan.stands.get(Rooms.rnd(l.scan.stands.size())); if (l.host == null || q.distSqr(l.host.blockPosition()) > 5) { b = q; break; } }
		s.getCommands().performPrefixedCommand(s.createCommandSourceStack().withSuppressedOutput(), "execute in " + l.r.dim + " positioned " + (b.getX() + 0.5) + " " + b.getY() + " " + (b.getZ() + 0.5) + " run function bm:p" + w.n + "/enc/place");
		p.sendSystemMessage(Component.literal(w.says).withColor(0xE8D8B0).withStyle(x -> x.withItalic(true))); Life.at(p, "playsound minecraft:block.wooden_door.open neutral @s ~ ~ ~ 0.6 0.8");
	}

	// ================================================================ what Patch is made of
	private record Bit(Container in, int slot, ItemStack it) {}
	private static List<Bit> worn(MinecraftServer s, Rooms.Live l) {
		List<Bit> out = new ArrayList<>(); ServerLevel lv = Rooms.level(s, l.r); if (lv == null) return out;
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c && !(lv.getBlockEntity(b) instanceof net.minecraft.world.level.block.entity.ShelfBlockEntity)) for (int i = 0; i < c.getContainerSize(); i++) { ItemStack it = c.getItem(i); if (it.isDamageableItem() && it.isDamaged()) out.add(new Bit(c, i, it)); }
		return out;
	}
	/** worn right down, and nothing anybody'd miss: no name, no enchantments, none of the pack's */
	private static boolean junk(ItemStack it) { return it.getDamageValue() >= it.getMaxDamage() * 0.7 && !it.isEnchanted() && !it.has(DataComponents.CUSTOM_NAME) && ChaosGem.bmId(it) == null; }
	private static final Map<String, Long> DAY = new HashMap<>();
	private static final Map<String, Rooms.Live> FROM = new HashMap<>();
	private static boolean bits(MinecraftServer s, ServerPlayer p, List<Rooms.Live> home) {
		for (Rooms.Live l : home) if (l.r.key.equals("chaos") || l.r.key.equals("gem")) {
			if (worn(s, l).stream().filter(b -> junk(b.it)).count() < 3) continue;
			int told = TOLD.getOrDefault(p.getStringUUID(), -1);
			if (told < 0) { TOLD.put(p.getStringUUID(), Life.now); DAY.put(p.getStringUUID(), Hearts.day(p)); p.sendSystemMessage(Component.literal("The Gem of Chaos keeps looking at the worn-out things in its chest. Take out anything you want to keep: tonight it's going to use three of them.").withColor(0xB070F0)); return false; }
			// (5.9, the owner: "when I slept thru the night, nothing happened. do I have to wait?": the night you sleep through is a night)
			boolean slept = Hearts.day(p) != DAY.getOrDefault(p.getStringUUID(), Hearts.day(p));
			if (!slept && (Life.now - told < 2400 || !Rooms.night(Rooms.level(s, l.r)))) return false;
			FROM.put(p.getStringUUID(), l); return true;
		}
		TOLD.remove(p.getStringUUID()); return false;
	}
	private static boolean use(MinecraftServer s, Rooms.Live l) {
		Rooms.Live f = FROM.remove(l.r.owner); if (f == null) return false;
		List<Bit> b = worn(s, f); b.removeIf(x -> !junk(x.it)); if (b.size() < 3) return false;
		for (int i = 0; i < 3; i++) { b.get(i).in.setItem(b.get(i).slot, ItemStack.EMPTY); b.get(i).in.setChanged(); }
		return true;
	}

	// ================================================================ and what it does
	private static void mend(MinecraftServer s, ServerPlayer p, Rooms.Live l) {
		String k = l.id == null ? l.r.owner : l.id; if (MENDED.getOrDefault(k, Long.MIN_VALUE) == Ties.today()) return;
		if (!MENDED.containsKey(k)) { MENDED.put(k, Ties.today() - 1); return; }
		List<Bit> b = worn(s, l); if (b.isEmpty()) return;
		Bit w = b.stream().max(Comparator.comparingInt(x -> x.it.getDamageValue())).get(); MENDED.put(k, Ties.today()); int by = Math.max(60, w.it.getMaxDamage() / 5);
		w.it.setDamageValue(Math.max(0, w.it.getDamageValue() - by)); w.in.setChanged(); Life.at(l.host, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..12] ~ ~ ~ 0.8 1.3"); Life.particles(l.host, "minecraft:wax_on", 14);
		if (p.distanceTo(l.host) < 40) { p.sendOverlayMessage(Component.literal("Patch mended ").withColor(0xB070F0).append(w.it.getHoverName()).append(Component.literal(w.it.isDamaged() ? " a bit. It'll do more tomorrow." : ", all the way.").withColor(0xB070F0))); if (Life.STATES.get(l.host) instanceof Life.S st) Life.sayText(st, w.it.isDamaged() ? "I put some gold in that! It only wanted a BIT!" : "It's all better! You can see where I did it! LOOK!", Chatter.Kind.REACT); }
	}
	private static void better(ServerPlayer p, Life.S st) {
		BETTER.put(p.getUUID(), Life.now + 12000);
		Life.at(st.f, "function bm:p309/pose/apart"); Life.at(st.f, "playsound minecraft:block.amethyst_cluster.break neutral @a[distance=..20] ~ ~ ~ 1 0.8"); Life.particles(st.f, "minecraft:crit", 40);
		Duo.later(18, () -> { if (!st.f.isAlive()) return; st.f.setHealth(st.f.getMaxHealth()); st.f.addEffect(new MobEffectInstance(MobEffects.STRENGTH, 1200, 1, true, false)); st.f.addEffect(new MobEffectInstance(MobEffects.SPEED, 1200, 0, true, false)); Life.at(st.f, "function bm:p309/pose/together"); Life.at(st.f, "playsound minecraft:block.amethyst_block.chime neutral @a[distance=..20] ~ ~ ~ 1 1.5"); Life.particles(st.f, "minecraft:wax_on", 40); Life.sayText(st, "TA-DA! BETTER than before!", Chatter.Kind.URGENT); });
	}
}
