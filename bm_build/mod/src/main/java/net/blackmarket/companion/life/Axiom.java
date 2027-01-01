package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.mojang.serialization.JsonOps;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 5.6: AXIOM'S WORKS. The owner: "It can be given different smelted ores/minerals to unlock new attacks based off of those items. Its eyes change colors to match the attack it's about to use", "I wanna be able to ride Axiom (who can break 3x3 walls and suck in
 * ores/ingots/minerals/stone into a dedicated storage bin for you (in his UI)."
 *   Ores: right-click it with one, and it's learned that one's blow for good (ORES). In a fight, every few seconds, its eyes go that color; most of a second later, the blow.
 *   Riding: sneak + left-click it (Mounts), or the button. Walk to walk it, sprint to run it, jump to jump, sneak to get off.
 *   6.0, FLYING. The owner: "Axiom can fly. The 4 legs can morph into jet boosters. He's a fast flyer, too. And he works as a portable platform (like a happy ghast) if you dismount in mid-air", "He can fly fast enough to follower you at max elytra speed ... If he starts falling behind,
 *   he'll boost forward ... He will allow 2 followers (of appropriate size) to mount him so they can fly with you". Ridden: jump again (or keep it held) in the air. Off him up there, he hangs where he is, flat, with a deck to stand on (an interaction the game takes for solid: SeatMixin), till you've
 *   stepped off. Not ridden: he goes up when you do (an elytra, or flying), and along the ground too if you've left him far behind. His legs are other models up there (jet_art.py), and all of how he moves is the client's (life/Stomp).
 *   Digging (off till it's turned on): ridden into a wall, it goes through it three by three, by the same rules as your own pickaxe: nothing guarded, nothing that holds things, nothing that can't be broken.
 *   The bin: 54 slots, kept by player, whether Axiom's out or not. What it picks up off the ground near it: nothing, ores and metals, or stone as well.
 * Its page is behind "Axiom's works" on its front page (Front; codes 100390-100399, through Rooms.action). Kept in bmcompanion_axiom.json.
 */
public final class Axiom {
	private Axiom() {}
	static final int CODE = 100390, LAST = 100399;
	private record Ore(String name, int col, String tells, Set<String> items) {}
	private static final Map<String, Ore> ORES = new LinkedHashMap<>();
	static {
		ORES.put("iron", new Ore("Iron", 0xD8D8D8, "Rivet Volley: a hard straight line of them, 8 damage", Set.of("iron_ingot", "raw_iron")));
		ORES.put("copper", new Ore("Copper", 0xE0905A, "Live Wire: lightning that jumps to three monsters, 6 each", Set.of("copper_ingot", "raw_copper")));
		ORES.put("gold", new Ore("Gold", 0xFFD75A, "Gilded Hammer: 8 damage, and gold flies off it", Set.of("gold_ingot", "raw_gold")));
		ORES.put("redstone", new Ore("Redstone", 0xFF4A3A, "Overcharge: 5 damage, and it moves and hits faster for 8 seconds", Set.of("redstone")));
		ORES.put("lapis", new Ore("Lapis", 0x4A6AFF, "Binding: 5 damage, held where it stands, and experience for you", Set.of("lapis_lazuli")));
		ORES.put("emerald", new Ore("Emerald", 0x3AE07A, "Fair Trade: 6 damage, and you're healed", Set.of("emerald")));
		ORES.put("diamond", new Ore("Diamond", 0x6AF0F0, "Cutting Edge: 14 damage to one", Set.of("diamond")));
		ORES.put("amethyst", new Ore("Amethyst", 0xB07AFF, "Resonance: 5 to everything near it, and weakened", Set.of("amethyst_shard")));
		ORES.put("quartz", new Ore("Quartz", 0xF4ECE4, "Nether Shards: three hits of 3, burning", Set.of("quartz")));
		ORES.put("coal", new Ore("Coal", 0x8A8A92, "Furnace Breath: a cone of fire, 5 to all in it", Set.of("coal", "charcoal")));
		ORES.put("netherite", new Ore("Netherite", 0xB07AE0, "Blackout: he goes up out of sight, and comes down on them. 24 damage, and all round it", Set.of("netherite_ingot", "netherite_scrap", "ancient_debris")));
	}
	private static final class Kept { boolean auto; int tool; Set<String> learned = new LinkedHashSet<>(); boolean dig; int take = 1; JsonElement bin; String paint; Set<String> coats = new LinkedHashSet<>(); boolean kingdom, mega, blaze; JsonElement gem, heart; int bottles, xp; }
	private static Map<String, Kept> data = new HashMap<>(); private static MinecraftServer from; private static Path file; private static boolean dirty;
	private static final Gson GSON = new Gson();
	private static final Map<UUID, SimpleContainer> BIN = new HashMap<>();
	/** 8.0j: admin testing toggle — true uses the new blocky speed Wraithfire model (qw_*), false uses the legacy model (qwo_*). */
	public static boolean wfNewModel = true;
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
		return net.minecraft.commands.Commands.literal("axiom")
			.requires(net.minecraft.commands.Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_ADMIN)))
			.then(net.minecraft.commands.Commands.literal("wfmodel")
				.executes(ctx -> {
					wfNewModel = !wfNewModel;
					ctx.getSource().sendSuccess(() -> Component.literal("Wraithfire Axiom model: " + (wfNewModel ? "NEW (blocky speed)" : "OLD (legacy)")).withColor(wfNewModel ? 0x5AD0FF : 0xFFB04A), false);
					return 1;
				})
				.then(net.minecraft.commands.Commands.literal("new").executes(ctx -> {
					wfNewModel = true;
					ctx.getSource().sendSuccess(() -> Component.literal("Wraithfire Axiom model: NEW (blocky speed)").withColor(0x5AD0FF), false);
					return 1;
				}))
				.then(net.minecraft.commands.Commands.literal("old").executes(ctx -> {
					wfNewModel = false;
					ctx.getSource().sendSuccess(() -> Component.literal("Wraithfire Axiom model: OLD (legacy)").withColor(0xFFB04A), false);
					return 1;
				}))
				.then(net.minecraft.commands.Commands.literal("toggle").executes(ctx -> {
					wfNewModel = !wfNewModel;
					ctx.getSource().sendSuccess(() -> Component.literal("Wraithfire Axiom model: " + (wfNewModel ? "NEW (blocky speed)" : "OLD (legacy)")).withColor(wfNewModel ? 0x5AD0FF : 0xFFB04A), false);
					return 1;
				})));
	}
	static final class At { int tapS = -100, rush = -100, tapSG = -100; boolean inS, inSG; int still, jam; int markAt = -1, rest; double walked; float spun, face = Float.NaN; Vec3 mark, last; int picked = -100; Vec3 out; int foot, roar; int flat = Integer.MIN_VALUE, drunk, drank; int sea, charge2, seaAt, auto; boolean sub; Vec3 swim = Vec3.ZERO; int toFly; boolean trig; int trigAt, heat, cool; final Map<UUID, Integer> rammed = new HashMap<>(); int run; int change, blazeChange; double high; boolean dive; double top; int chain, bounce = -1000, tapB; boolean inB; int grip, charge, tap, tapL, tapR, leap = -1000, drillTill, hint, trick, mantle; boolean inL, inR, sky; String drill = ""; Direction wall = Direction.NORTH; final AxiomFight.Mind mind = new AxiomFight.Mind(); int next, over, dug, air, flew, off, said, stuck, near; boolean fly, held, chase, land, moored; Vec3 hover, way = Vec3.ZERO, was; float yaw; net.minecraft.world.entity.Interaction deck; final List<TamableAnimal> riders = new ArrayList<>(); String ore = ""; boolean full; }
	private static final Map<TamableAnimal, At> ALL = new java.util.WeakHashMap<>();

	// ================================================================ kept
	private static void load() {
		MinecraftServer s = Life.server; if (s == null || from == s) return;
		from = s; data = new HashMap<>(); BIN.clear(); dirty = false; file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_axiom.json");
		try { if (Files.exists(file)) { Map<String, Kept> d = GSON.fromJson(Files.readString(file), new com.google.gson.reflect.TypeToken<Map<String, Kept>>() {}.getType()); if (d != null) data = d; } } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Axiom's bin didn't load", e); }
	}
	private static void save() {
		if (from == null || !dirty) return;
		for (var e : BIN.entrySet()) data.computeIfAbsent(e.getKey().toString(), k -> new Kept()).bin = Bags.write(from, e.getValue());
		try { Files.createDirectories(file.getParent()); Path t = file.resolveSibling(file.getFileName() + ".tmp"); Files.writeString(t, GSON.toJson(data)); Files.move(t, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE); dirty = false; }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: Axiom's bin didn't save", e); }
	}
	static void stopping() { for (var e : ALL.entrySet()) { undeck(e.getValue()); off(e.getKey(), e.getValue()); e.getKey().setNoGravity(false); } save(); BIN.clear(); ALL.clear(); from = null; }
	private static Kept of(ServerPlayer p) { load(); return data.computeIfAbsent(p.getStringUUID(), k -> new Kept()); }
	private static SimpleContainer bin(ServerPlayer p) {
		load(); return BIN.computeIfAbsent(p.getUUID(), u -> { SimpleContainer c = new SimpleContainer(54) { @Override public void setChanged() { super.setChanged(); dirty = true; } }; Bags.read(from, of(p).bin, c); return c; });
	}

	// ================================================================ given an ore; got on
	static void init() {
		UseEntityCallback.EVENT.register((player, level, hand, target, hit) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isShiftKeyDown()) return InteractionResult.PASS;
			Entity e = target instanceof net.minecraft.world.entity.Interaction i ? Touch.owner(i, p) : target;
			if (!(e instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) return InteractionResult.PASS;
			ItemStack held = p.getMainHandItem(); String bm = ChaosGem.bmId(held);
			// (8.0: the Wraithfire Engine. AxiomFire)
			if ("wraithfire_heart".equals(bm)) {
				if (tier(p) < 3) { p.sendOverlayMessage(Component.literal("Axiom needs Queen Ava's third honor before he can hold that much power.").withColor(0xE8D8B0)); return InteractionResult.SUCCESS; } Kept k = of(p); if (k.coats == null) k.coats = new LinkedHashSet<>(); k.coats.add("wf"); if (k.heart != null) { k.blaze = true; k.mega = false; dirty = true; save(); p.sendOverlayMessage(Component.literal("Wraithfire Engine: On. (He has a heart already: you keep this one.)").withColor(0x5AD0FF)); return InteractionResult.SUCCESS; }
				SimpleContainer c = new SimpleContainer(1); c.setItem(0, held.copyWithCount(1)); k.heart = Bags.write(Life.server, c); held.shrink(1); k.blaze = true; k.mega = false; dirty = true; save(); p.sendSystemMessage(Component.literal("SECOND HEART DETECTED. IT IS LOUDER THAN MINE. ").withColor(0x5AD0FF).append(Component.literal("The Wraithfire Engine: On. Riding him, press F for the laser: it goes where you look. Up at the sky and it rains fire; down at your feet and the ground splits; F again and he spins. Turn it off under Axiom's works, Forms.").withColor(0xC8C8C8)));
				AxiomFight.sound(f, "block.respawn_anchor.charge", 1.6, .5); AxiomFight.sound(f, "entity.warden.heartbeat", 2, .7); AxiomFight.sound(f, "item.firecharge.use", 1.4, .5); if (f.level() instanceof ServerLevel lv) { lv.sendParticles(net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME, f.getX(), f.getY() + 1.8, f.getZ(), 90, .9, .9, .9, .12); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.FLAME, f.getX(), f.getY() + 1.8, f.getZ(), 90, .9, .9, .9, .12); } Life.gesture(f, "ax_brace", 40, -1); return InteractionResult.SUCCESS;
			}
			if ("ethereal_gem".equals(bm)) {                                                     // (6.4, the owner: "This bad boi requires an ethereal gem to run")
				if (tier(p) < 3) { p.sendOverlayMessage(Component.literal("Axiom needs Queen Ava's third honor before he can hold that much power.").withColor(0xE8D8B0)); return InteractionResult.SUCCESS; } Kept k = of(p); if (k.coats == null) k.coats = new LinkedHashSet<>(); k.coats.add("eth"); if (k.gem != null) { k.mega = true; k.blaze = false; dirty = true; save(); p.sendOverlayMessage(Component.literal("Mega Axiom: On. (He has a gem already: you keep this one.)").withColor(0xE8B0FF)); return InteractionResult.SUCCESS; }
				SimpleContainer c = new SimpleContainer(1); c.setItem(0, held.copyWithCount(1)); k.gem = Bags.write(Life.server, c); held.shrink(1); k.mega = true; k.blaze = false; dirty = true; save(); p.sendSystemMessage(Component.literal("Axiom took the Ethereal Gem. ").withColor(0xE8B0FF).append(Component.literal("Mega Axiom: On. Turn it off, or take the gem back, under Axiom's works.").withColor(0xC8C8C8))); return InteractionResult.SUCCESS;
			}
			// (6.9 / 8.0k: Dread Shadow Essence, Vorn DNA & Holy Essence unlock skins across all forms + signature abilities)
			if ("shadow_essence".equals(bm) || "vorn_dna".equals(bm) || "holy_essence".equals(bm)) {
				String c = bm.equals("vorn_dna") ? "vorn" : bm.equals("holy_essence") ? "holy" : "dread"; Kept k = of(p); if (k.coats == null) k.coats = new LinkedHashSet<>(); if (k.coats.contains(c)) { p.sendOverlayMessage(Component.literal("Axiom has learned all he can from that.").withColor(0x8AD4F8)); return InteractionResult.SUCCESS; }
				held.consume(1, p); k.coats.add(c); k.paint = c; dirty = true; save();
				int col = c.equals("vorn") ? 0x5CFF70 : c.equals("holy") ? 0xFFF2A6 : 0xD01838;
				Life.at(f, "playsound minecraft:block.beacon.power_select neutral @a[distance=..20] ~ ~ ~ 1 " + (c.equals("vorn") ? "1.5" : c.equals("holy") ? "1.7" : "0.6"));
				if (c.equals("holy")) Life.at(f, "playsound minecraft:block.bell.resonate neutral @a[distance=..24] ~ ~ ~ 0.9 1.4");
				Life.particles(f, c.equals("vorn") ? "minecraft:electric_spark" : c.equals("holy") ? "minecraft:end_rod" : "minecraft:squid_ink", 40);
				if (c.equals("holy")) Life.particles(f, "minecraft:electric_spark", 30);
				String lead = c.equals("vorn") ? "Axiom took the Vorn DNA apart. " : c.equals("holy") ? "Axiom absorbed the Holy Essence. " : "Axiom ate the Shadow Essence. ";
				String tail = c.equals("vorn") ? "New skin: Vorn. New ability: the Vorn Forcefield (J while riding)." : c.equals("holy") ? "New skin: Holy (all 3 forms). New abilities: Holy Storm Spire (K while riding) & Sanctified Arc Field (look down + K)." : "New skin: Dread. New ability: the Dread Spin (H while riding).";
				p.sendSystemMessage(Component.literal(lead).withColor(col).append(Component.literal(tail).withColor(0xC8C8C8)));
				if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, c.equals("vorn") ? "THEIR SHIELD: UNDERSTOOD. IMPROVED. IT IS BLUE NOW." : c.equals("holy") ? "SANCTIFIED CHARGE: STORED. VOLTAGE: RIGHTEOUS. THEY WILL HEAR THE THUNDER." : "IT TASTES OF THE DARK. IT TRIED TO FRIGHTEN ME FROM THE INSIDE.", Chatter.Kind.ANSWER); return InteractionResult.SUCCESS;
			}
			if (bm != null || held.isEmpty()) return InteractionResult.PASS;
			String id = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
			for (var o : ORES.entrySet()) if (o.getValue().items().contains(id) && !of(p).learned.contains(o.getKey())) { learn(p, f, o.getKey(), held); return InteractionResult.SUCCESS; }
			return InteractionResult.PASS;
		});
	}
	static boolean knows(ServerPlayer p, String c) { Kept k = of(p); return k.coats != null && k.coats.contains(c); }
	/** (Ui: J, H, K) */
	public static void plusKey(ServerPlayer p, boolean shield) {
		if (!(p.getVehicle() instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) { p.sendOverlayMessage(Component.literal(shield ? "Ride Axiom to raise the forcefield." : "Ride Axiom to use the Dread Spin.").withColor(0x8AD4F8)); return; }
		if (!knows(p, shield ? "vorn" : "dread")) { p.sendOverlayMessage(Component.literal(shield ? "Give Axiom Vorn DNA to teach him the forcefield." : "Give Axiom Shadow Essence to teach him the Dread Spin.").withColor(0x8AD4F8)); return; } if (shield) AxiomPlus.shield(p, f, true); else AxiomPlus.spin(p, f, true);
	}
	public static void holyKey(ServerPlayer p) {
		if (!(p.getVehicle() instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) { p.sendOverlayMessage(Component.literal("Ride Axiom to unleash Holy Lightning.").withColor(0xFFF2A6)); return; }
		if (!knows(p, "holy")) { p.sendOverlayMessage(Component.literal("Give Axiom Holy Essence to teach him Holy Lightning.").withColor(0xFFF2A6)); return; }
		if (p.getXRot() > 40) AxiomPlus.groundZap(p, f, true);
		else AxiomPlus.holySpin(p, f, true);
	}
	/** 7.0, the owner: "Pls add Axiom's dread and vorn skins to his wardrobe. I have no way to switch to those after unlocking them, and the new attacks shouldn't be contingent on him wearing those skins" (they aren't: what he's learned, he knows, whatever he's painted) */
	static boolean more;
	private static void coat(ServerPlayer q, String to) { Kept o = of(q); o.paint = to; dirty = true; save(); for (Life.S st : Life.crew(q)) if (st.r.key.equals("axiom")) { Life.particles(st.f, "minecraft:electric_spark", 24); Life.at(st.f, "playsound minecraft:item.dye.use neutral @a[distance=..20] ~ ~ ~ 1 0.8"); } }
	/** 7.3, the owner: "Can't change Axiom back to his default skin now that he has vorn/dread skin", "please move his skins to his main wardobe page", "Blue steel is his kingdom blue. No need to lock it by default". There were two pages, and a coat on the one hid whatever you'd picked on the other. It's one page:
	 *  a coat (rust, blue, dread, vorn) or a plating, and picking either takes off the other */
	static void wardrobe(ServerPlayer p) {
		Kept k = of(p); List<Looks.Pick> rows = Looks.picks(p, "axiom"); String plate = ""; for (Looks.Pick r : rows) if (r.kind() == 'c' && r.on() && !r.name().equals("Blue steel")) plate = r.name(); String now = k.paint == null ? plate.isEmpty() ? "rust" : "plate" : k.paint;
		var g = new net.blackmarket.companion.ui.Page("Axiom's Wardrobe", 0x4A92E0).text("All three of his forms wear the same skin. His abilities work in all of them.");
		String[][] all = {
			{ "blue", "Blue Steel", "The blue he was made in.", "" },
			{ "rust", "Rusted Autumn", "Orange and brown, as the Autumn Kingdom left him.", "" },
			{ "eth", "Ethereal", "Prismatic crystalline opal and nine-color prism glow across all three forms.", "Give Axiom an Ethereal Gem to unlock this paint job." },
			{ "wf", "Wraithfire", "Charred obsidian-slate with blazing soul-blue and molten-orange reactor inlays across all three forms.", "Give Axiom a Wraithfire Heart to unlock this paint job." },
			{ "dread", "Dread", "Black and red, with the dark in its seams.", "Give Axiom a Shadow Essence to unlock this and the Dread Spin." },
			{ "vorn", "Vorn", "Violet, black and green.", "Give Axiom Vorn DNA to unlock this and the Vorn Forcefield." },
			{ "holy", "Holy", "Sanctified alabaster, celestial sapphire, sun-gold trim, and blazing halo-cyan glow across all three forms.", "Give Axiom a Holy Essence to unlock this and Holy Lightning." }
		};
		int[] col = { 0x4A92E0, 0xD2702A, 0x9AE8FF, 0xFF7A24, 0xD01838, 0x5CFF70, 0x7CF4FF };
		for (int i = 0; i < all.length; i++) { String[] a = all[i]; boolean ok = a[3].isEmpty() || (k.coats != null && k.coats.contains(a[0])) || ("eth".equals(a[0]) && k.gem != null) || ("wf".equals(a[0]) && k.heart != null); g.button((a[0].equals(now) ? "\u2714 " : "") + a[1] + (ok ? "" : " (locked)"), ok ? col[i] : 0x808080, a[0].equals(now) ? "Wearing now." : ok ? a[2] : a[3], q -> { if (ok) coat(q, a[0]); else q.sendOverlayMessage(Component.literal(a[3]).withColor(0xE8D8B0)); wardrobe(q); }); }
		boolean old = Classic.on(p, "axiom"); g.button("Style: " + (old ? "Classic" : "New"), 0xFFFFFF, "New: chunkier pixels. Classic: how he used to look. Works with every skin.", q -> Classic.turn(q, "axiom", !old));
		if (Rooms.hasHome(p.getUUID().toString(), "axiom")) g.button("Accessories & more", 0xE8C8F0, "Hats, glasses and what changes by itself.", q -> { more = true; try { Dresser.instead(q, "axiom"); } finally { more = false; } });
		for (Looks.Pick r : rows) {
			if (r.name().equals("Blue steel")) continue; boolean c = r.kind() == 'c', on = c ? now.equals("plate") && r.on() : r.on();
			g.button((on ? "\u2714 " : "") + r.name() + (r.locked() ? " (locked)" : ""), r.locked() ? 0x808080 : r.color(), r.locked() ? "Locked. Found in heists or sold by the Tailor." : on ? c ? "Wearing now." : "On. Click to turn it off." : c ? "Click to wear this." : "Particles around him. Click to turn them on.", q -> { if (r.locked()) q.sendOverlayMessage(Component.literal(r.name() + " is locked. Look for it in heists or at the Tailor.").withColor(0xC8B090)); else { r.pick().accept(q); if (c) coat(q, "plate"); } wardrobe(q); });
		}
		g.show(p, 2);
	}
	private static boolean mine(TamableAnimal f) { return Crewed.key(f).equals("axiom"); }
	private static void learn(ServerPlayer p, TamableAnimal f, String ore, ItemStack held) {
		Ore o = ORES.get(ore); held.consume(1, p); of(p).learned.add(ore); dirty = true; eyes(f, ore); at(f).over = Life.now + 60; at(f).ore = ore;
		Life.at(f, "playsound minecraft:block.beacon.power_select neutral @a[distance=..20] ~ ~ ~ 1 1.3"); Life.at(f, "playsound minecraft:block.anvil.use neutral @a[distance=..20] ~ ~ ~ 0.5 1.5"); Life.particles(f, "minecraft:electric_spark", 24);
		p.sendSystemMessage(Component.literal("Axiom learned " + o.name() + ". ").withColor(o.col()).append(Component.literal(o.tells() + ".").withColor(0xC8C8C8)));
		if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, "ASSAY COMPLETE. " + o.name().toUpperCase(java.util.Locale.ROOT) + ": UNDERSTOOD. " + of(p).learned.size() + " OF " + ORES.size() + ".", Chatter.Kind.ANSWER);
	}
	/** (Elites) he can't move for so long, and nothing on him fires for so long */
	static void jam(TamableAnimal f, int still, int guns) { At a = at(f); a.still = Life.now + still; a.jam = Life.now + guns; a.trig = false; f.getNavigation().stop(); if (guns != 90) AxiomFire.chill(f); }
	/** (body/UfoWar) a Siegebreaker's pulse. His forcefield eats it; otherwise he's held for so long, his guns are dead for so long, and it's taken out of what he's got at his full, so the bigger he is the more it hurts. False: it did nothing */
	public static boolean pulse(TamableAnimal f, int still, int guns, float share) {
		if (!mine(f) || !f.isAlive()) return false;
		if (AxiomPlus.shielded(f)) { Life.particles(f, "minecraft:enchanted_hit", 30); Life.at(f, "playsound minecraft:item.shield.block neutral @a[distance=..40] ~ ~ ~ 2 0.6"); return false; }
		jam(f, still, guns); f.setInvulnerableTime(0); f.hurtServer((ServerLevel) f.level(), f.damageSources().indirectMagic(f, null), f.getMaxHealth() * share); Life.particles(f, "minecraft:electric_spark", 60);
		if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, Life.now % 2 == 0 ? "SYSTEMS DOWN. REROUTING." : "PULSE HIT. GUNS OFFLINE. THIS IS NOT OVER.", Chatter.Kind.URGENT);
		return true;
	}
	public static boolean is(net.minecraft.world.entity.Entity e) { return e instanceof TamableAnimal f && mine(f); }
	public static boolean mega(net.minecraft.world.entity.Entity e) { return e instanceof TamableAnimal f && Grip.mega(f); }
	/** too big to be carried off, or to sit on somebody else's ship */
	public static boolean huge(TamableAnimal q) { return great(q) || Set.of("axiom", "rex", "chaos", "fract", "galax", "kaiju").contains(Crewed.key(q)); }
	public static void seen(TamableAnimal f) { if (Life.STATES.get(f) instanceof Life.S st) Life.sayText(st, "WARNING. SIEGEBREAKER. IT WAS BUILT FOR ME.", Chatter.Kind.URGENT); }
	static boolean jammed(TamableAnimal f) { At a = ALL.get(f); return a != null && Life.now < a.jam; }
	static At at(TamableAnimal f) { return ALL.computeIfAbsent(f, k -> new At()); }

	// ================================================================ each tick
	/** (Life, each tick, before it's sent) */
	static void run() {
		AxiomFight.pieces(); if (Life.server != null) Mounts.run(Life.server);
		ALL.entrySet().removeIf(e -> { if (e.getKey().isAlive() && !e.getKey().isRemoved()) return false; undeck(e.getValue()); off(e.getKey(), e.getValue()); return true; });
		if (Life.now % 600 == 0) save();
		for (Life.S st : List.copyOf(Life.STATES.values())) {
			if (!st.r.key.equals("axiom") || !st.f.isAlive() || !(st.f.level() instanceof ServerLevel lv) || !(st.f.getOwner() instanceof ServerPlayer p)) continue;
			At a = at(st.f);
			boolean up = p.getVehicle() == st.f; adopt(p, st.f, a); stride(st.f, up && a.grip == 0 && !a.fly && of(p).tool != 2);
			if (a.mind.sky) { a.chase = a.land = false; if (a.grip != 0) let(st.f, a); if (!up && !a.riders.isEmpty()) off(st.f, a); } else if (up) { a.chase = false; steer(p, st.f, lv, a); } else { a.charge = 0; if (a.grip != 0) let(st.f, a); fly(p, st.f, lv, a, st); }
			boolean jets = a.fly || a.chase || a.land || a.mind.sky; if (!jets && !up && !a.riders.isEmpty()) off(st.f, a);
			boolean canBoard = !a.mind.sky && ((up && a.fly) || a.chase);
			Mounts.mark(st.f, Mounts.ROOF, up || jets || Mounts.guests(st.f) || !a.riders.isEmpty()); Mounts.mark(st.f, Grip.WALL, a.grip == 1); Mounts.mark(st.f, Grip.CEIL, a.grip == 2);
			if (a.trig && !up) a.trig = false; if (a.heat > 0 && !(a.trig && Life.now - a.trigAt >= 7)) a.heat--; boolean pumps = of(p).tool == 3; if (a.trig && !pumps && Life.now - a.trigAt >= 7) AxiomFight.turrets(p, st.f, lv, a);
			if (up && pumps && a.trig && Life.now - a.trigAt >= 10 && Life.now % 4 == 0) pump(p, st.f, lv, a); if (!up && of(p).tool > 1 && !(p.getVehicle() instanceof TamableAnimal v && mine(v))) tool(of(p), 0);                    // (6.5b: put away as you get off)
			if (up && !(a.trig && Life.now - a.trigAt >= 7) && of(p).auto) AxiomFight.auto(p, st.f, lv, a); if (!up && a.sea > 0) { boolean afloat = !a.sub; ashore(st.f, a); if (afloat && p.isAlive() && p.level() == lv && p.distanceTo(st.f) < 8) { a.fly = a.moored = true; a.hover = null; a.flew = Life.now; } }          // (8.0, the owner: "I can't stand on Axiom as a portable platform if I dismount him in boat form")
			if (Life.now > a.drillTill) a.drill = ""; shape(st.f, jets && !a.mind.sky || a.mind.sky && Life.now - a.mind.since > 16, up || jets, a.drill);
			if (jets != st.f.entityTags().contains("bm.xjet")) { if (jets) st.f.addTag("bm.xjet"); else { st.f.removeTag("bm.xjet"); st.f.setNoGravity(false); if (!up) off(st.f, a); } }
			if (jets && Life.now % 20 == 0 && a.sea == 0) { if (canBoard) board(p, st.f, a); Life.at(st.f, "playsound minecraft:block.blastfurnace.fire_crackle neutral @a[distance=..24] ~ ~ ~ 1 0.6"); }
			if (Life.now % 20 == 0 && !of(p).kingdom && Outfits.kingdom(st.f)) {                  // (the owner: "The blue is actually the paint job he receives from Emma and her people when he visits")
				of(p).kingdom = true; if (of(p).paint == null) of(p).paint = "blue"; dirty = true; Life.particles(st.f, "minecraft:splash", 30); Life.at(st.f, "playsound minecraft:item.dye.use neutral @a[distance=..20] ~ ~ ~ 1 0.7");
				p.sendSystemMessage(Component.literal("The people of the Underwater Kingdom gave Axiom a fresh coat of blue! ").withColor(0x4A92E0).append(Component.literal("Change it in his Wardrobe.").withColor(0xC8C8C8)));
				Life.sayText(st, "I HAVE BEEN PAINTED. IT IS BLUE. NOBODY HAS EVER PAINTED ME BEFORE.", Chatter.Kind.ANSWER);
			}
			if (!up && !jets) steady(st.f, p, a); else { a.markAt = -1; a.face = Float.NaN; }
			grow(p, st, lv, a, up); AxiomFight.run(p, st, lv, a);
			if (Life.now % 4 == 0) take(p, st.f, lv, a);
			if (Life.now >= a.over && !a.ore.isEmpty()) { eyes(st.f, ""); a.ore = ""; } else if (!a.ore.isEmpty()) eyes(st.f, a.ore);
		}
	}
	/**
	 * 6.9, the owner: "Mega Axiom's pathfinding can go wonky when he's by a 1-block incline, causing him to spin like crazy or constantly move around": there's nowhere on a slope that he fits, so he went to one side of it, and the other, and back. Something his size turns slowly;
	 * and if he's been two seconds at it and got nowhere, he stands where he is (his legs reach: client Stomp), till you're well off, or there's something to hit.
	 */
	private static void steady(TamableAnimal f, ServerPlayer p, At a) {
		if (a.mind.busy() || f.getTarget() != null && f.getTarget().isAlive() || f.isOrderedToSit()) { a.markAt = -1; a.face = Float.NaN; return; }
		boolean mega = Grip.mega(f); float yaw = f.getYRot(); if (!Float.isNaN(a.face)) { float d = net.minecraft.util.Mth.wrapDegrees(yaw - a.face), most = mega ? 6 : 11; if (Math.abs(d) > most) { yaw = a.face + Math.signum(d) * most; f.setYRot(yaw); f.yBodyRot = yaw; f.setYHeadRot(yaw); } a.spun += Math.abs(net.minecraft.util.Mth.wrapDegrees(yaw - a.face)); } a.face = yaw;
		// (brought along when you're taken somewhere, he's set down next to you, and he's too big for that: off, and about six blocks of it)
		if (mega && Life.now % 10 == 0 && f.position().subtract(p.position()).horizontalDistance() < 3.6 && Math.abs(f.getY() - p.getY()) < 7 && f.level() instanceof ServerLevel lv) {
			Vec3 v = f.position().subtract(p.position()).multiply(1, 0, 1); double a0 = v.length() < .3 ? Math.toRadians(p.getYRot() + 180) : Math.atan2(v.z, v.x); for (int i = 0; i < 9; i++) { double q = a0 + (i % 2 == 0 ? 1 : -1) * ((i + 1) / 2) * .7; Vec3 to = net.blackmarket.companion.body.FollowerAI.stand(lv, f, p.getX() + Math.cos(q) * 6.6, f.getY(), p.getZ() + Math.sin(q) * 6.6); if (to != null && f.getNavigation().moveTo(to.x, to.y, to.z, 1.1)) { a.rest = 0; a.markAt = -1; break; } }
		}
		Vec3 at = f.position(); if (a.last != null) a.walked += at.subtract(a.last).horizontalDistance(); a.last = at; if (a.markAt < 0 || a.mark == null) { a.markAt = Life.now; a.mark = at; a.walked = 0; a.spun = 0; return; }
		double off = f.distanceTo(p); if (Life.now < a.rest) { if (off > 16 || off < 5.4) { a.rest = 0; a.markAt = -1; return; } f.getNavigation().stop(); Vec3 v = f.getDeltaMovement(); if (f.onGround()) f.setDeltaMovement(0, v.y, 0); return; }
		if (Life.now - a.markAt < 40) return; double got = at.subtract(a.mark).horizontalDistance(); if (got < 1.4 && (a.walked > got + 1.2 || a.spun > 150) && off < 16 && off > 5.4) { a.rest = Life.now + 100; f.getNavigation().stop(); } a.markAt = -1;
	}
	/** 6.3, the owner: "Emma and Axel got stuck on Axiom after he landed after I logged off midair and rejoined": whoever's on him is on his list, whoever put them there */
	private static void adopt(ServerPlayer p, TamableAnimal f, At a) { for (Entity e : f.getPassengers()) if (e instanceof TamableAnimal q && !a.riders.contains(q)) a.riders.add(q); }
	/** (mixin/HeldMixin) it's not to go anywhere of its own accord: you're on it, it's in the air, or it's in the middle of a blow */
	public static boolean held(Entity f) { At a = f instanceof TamableAnimal t ? ALL.get(t) : null; return a != null && (ridden(f) || aloft(f) || a.mind.busy()); }
	/** Queen Ava's honours: 0 to 3 */
	static int tier(ServerPlayer p) {
		var sb = p.level().getServer().getScoreboard(); var o = sb.getObjective("bm.hn_axiom"); var i = o == null ? null : sb.getPlayerScoreInfo(p, o); if (i == null) return 0;
		int d = Math.floorMod(i.value(), 1000), lo = Math.min(d / 100, Math.min(d / 10 % 10, d % 10)); return lo >= 5 ? 3 : lo >= 4 ? 2 : lo >= 2 ? 1 : 0;
	}
	/** (mixin/RideHandsMixin) @return it was his to answer */
	public static boolean hand(ServerPlayer p, boolean swap) { if (!(p.getVehicle() instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) return false; if (swap) AxiomFight.hands(p, f); else AxiomFight.click(p, f); return true; }
	// ================================================================ the great form
	/** (the owner: "large enough to carry even big followers like Apophiss") */
	static final Set<String> GREAT = Set.of("apo", "omega", "kw", "bloo", "sovereign", "lightbringer", "bones", "rex", "talus", "ferro", "trivyrn");
	static boolean great(TamableAnimal q) { return q.getBbWidth() > 1.15f || q.getBbHeight() > 2.25f || GREAT.contains(Crewed.key(q)); }
	private static boolean ready(ServerPlayer p) { Kept k = of(p); return k.mega && !k.blaze && k.gem != null && tier(p) >= 3; }
	/** (AxiomFire) has he the other heart in, and is he using it? */
	static boolean blazing(TamableAnimal f) { if (!mine(f) || !(f.getOwner() instanceof ServerPlayer p)) return false; Kept k = of(p); return k.blaze && k.heart != null && tier(p) >= 3 && !Grip.mega(f); }
	private static void grow(ServerPlayer p, Life.S st, ServerLevel lv, At a, boolean up) {
		TamableAnimal f = st.f;
		// ---- 8.0j: Wraithfire ignition / cooldown transition (48 ticks, mirroring Mega Axiom's ax_mega)
		boolean wantFire = blazing(f) && !f.entityTags().contains("bm.xjcz"), isFire = Grip.fire(f);
		if (wantFire != isFire) {
			if (f.isNoAi() || f.tickCount < 40 || a.mind.busy() && a.blazeChange == 0 || a.grip != 0 || st.lying != 0) {
				// wait for current animation/state to settle
			} else if (a.blazeChange == 0) {
				a.blazeChange = Life.now; a.mind.seq++; a.mind.move = "blaze"; a.mind.until = Life.now + 48; f.getNavigation().stop();
				Life.gesture(f, wantFire ? "ax_blaze" : "ax_unblaze", 48, -1);
				Life.at(f, "playsound minecraft:entity.warden.heartbeat neutral @a[distance=..36] ~ ~ ~ 1.6 " + (wantFire ? "0.7" : "1.1"));
				Life.at(f, "playsound minecraft:block.respawn_anchor.charge neutral @a[distance=..36] ~ ~ ~ 1.4 " + (wantFire ? "0.6" : "1.3"));
				Life.at(f, "playsound minecraft:block.piston.contract neutral @a[distance=..24] ~ ~ ~ 1 0.6");
				return;
			} else {
				int bt = Life.now - a.blazeChange;
				if (bt < 20) {
					double rr = Math.max(.4, 3.8 - bt * .16);
					for (int i = 0; i < 6; i++) {
						double an = bt * .45 + i * Math.PI / 3.0;
						boolean blue = i % 2 == 0;
						double px = f.getX() + Math.cos(an) * rr, py = f.getY() + .3 + bt * .11, pz = f.getZ() + Math.sin(an) * rr;
						lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(blue ? 0x30C8FF : 0xFF7A14, 1.8f), true, true, px, py, pz, 1, .04, .04, .04, 0);
						lv.sendParticles(blue ? net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME : net.minecraft.core.particles.ParticleTypes.FLAME, true, true, px, py, pz, 1, .03, .03, .03, .02);
					}
					if (bt == 8 || bt == 15) Life.at(f, "playsound minecraft:entity.warden.heartbeat neutral @a[distance=..36] ~ ~ ~ 1.8 " + (bt == 8 ? "1.0" : "1.4"));
					return;
				}
				if (bt == 20) {
					var s0 = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE);
					var v0 = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED);
					if (s0 != null) { if (wantFire) s0.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(Grip.BLAZE, Grip.FIRED - 1, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE)); else s0.removeModifier(Grip.BLAZE); }
					if (v0 != null) { v0.removeModifier(Grip.BLAZE); if (wantFire) v0.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(Grip.BLAZE, .45, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE)); }
					f.refreshDimensions();
					AxiomFight.boomRing(lv, f.position(), wantFire ? 6 : 3.5);
					for (int i = 0; i < 24; i++) {
						double an = i * Math.PI * 2.0 / 24.0;
						boolean blue = i % 2 == 0;
						lv.sendParticles(blue ? net.minecraft.core.particles.ParticleTypes.SOUL_FIRE_FLAME : net.minecraft.core.particles.ParticleTypes.FLAME, true, true, f.getX() + Math.cos(an) * 1.4, f.getY() + 1.2, f.getZ() + Math.sin(an) * 1.4, 0, Math.cos(an) * .45, .12, Math.sin(an) * .45, 1);
					}
					lv.sendParticles(net.minecraft.core.particles.ParticleTypes.END_ROD, true, true, f.getX(), f.getY() + 1.6, f.getZ(), wantFire ? 36 : 14, 1.1, .9, 1.1, .14);
					if (wantFire) {
						Life.at(f, "playsound minecraft:entity.breeze.wind_burst neutral @a[distance=..48] ~ ~ ~ 1.6 0.6");
						Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..48] ~ ~ ~ 1.5 0.7");
						Life.at(f, "playsound minecraft:item.firecharge.use neutral @a[distance=..48] ~ ~ ~ 1.4 0.6");
					} else {
						Life.at(f, "playsound minecraft:block.fire.extinguish neutral @a[distance=..40] ~ ~ ~ 1.4 0.8");
					}
					Life.sayText(st, wantFire ? new String[] { "TWO HEARTS. BOTH FAST. TRY TO KEEP UP.", "WRAITHFIRE ENGINE: ONLINE. HEAT AT MAXIMUM.", "AFTERBURNERS LIT. DO NOT BLINK." }[Rooms.rnd(3)] : "SECOND HEART: BANKED. COOLING DOWN.", Chatter.Kind.ANSWER);
					a.blazeChange = 0;
					return;
				}
			}
		} else {
			a.blazeChange = 0;
		}
		boolean is = Grip.mega(f), want = ready(p) && !f.entityTags().contains("bm.xjcz"); if (want == is) { a.change = 0; return; } if (f.isNoAi() || f.tickCount < 90 || a.mind.busy() && a.change == 0 || a.grip != 0 || st.lying != 0) return;
		var sc = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.SCALE); if (sc == null) return;
		if (a.change == 0) {
			if (want) { double w = 2.0, h = 4.2; if (!lv.noCollision(f, new AABB(f.getX() - w * .7, f.getY() + .1, f.getZ() - w * .7, f.getX() + w * .7, f.getY() + h, f.getZ() + w * .7))) { if (Life.now % 200 == 0) p.sendOverlayMessage(Component.literal("Axiom needs more room to change.").withColor(0xE8D8B0)); return; } }
			a.change = Life.now; a.mind.seq++; a.mind.move = "mega"; a.mind.until = Life.now + 56; f.getNavigation().stop(); Life.gesture(f, want ? "ax_mega" : "ax_unmega", 56, -1); Life.at(f, "playsound minecraft:block.beacon.activate neutral @a[distance=..40] ~ ~ ~ 1.4 " + (want ? "0.6" : "1.2")); Life.at(f, "playsound minecraft:block.piston.contract neutral @a[distance=..24] ~ ~ ~ 1 0.5"); return;
		}
		int t = Life.now - a.change; int[] nine = { 0xFF5A6A, 0xFF9A3A, 0xFFE05A, 0x7AE05A, 0x3AD8C8, 0x4A9AFF, 0x9A6AFF, 0xFF7AD8, 0xFFFFFF };
		if (t < 26) for (int i = 0; i < 9; i++) { double an = t * .32 + i * Math.PI * 2 / 9, rr = 4.2 - t * .13; lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(nine[i], 1.6f), f.getX() + Math.cos(an) * rr, f.getY() + .3 + t * .08, f.getZ() + Math.sin(an) * rr, 2, .05, .05, .05, 0); }
		if (t == 26) {
			if (want) sc.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(Grip.MEGA, Grip.GROWN - 1, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_MULTIPLIED_BASE)); else { sc.removeModifier(Grip.MEGA); a.riders.stream().filter(q -> great(q)).toList().forEach(q -> { seated(q, false); q.stopRiding(); }); }
			f.refreshDimensions(); AxiomFight.boomRing(lv, f.position(), want ? 7 : 4); for (int c : nine) lv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(c, 2.2f), f.getX(), f.getY() + 2, f.getZ(), 26, 1.8, 1.4, 1.8, 0); Life.at(f, "playsound minecraft:entity.generic.explode neutral @a[distance=..48] ~ ~ ~ 1.2 0.6"); if (want) Life.at(f, "playsound minecraft:entity.warden.roar neutral @a[distance=..48] ~ ~ ~ 1 0.8");
			Life.sayText(st, want ? new String[] { "ALL NINE, IN ONE. I AM NOW MORE.", "MEGA. IT IS WRITTEN ON THE INSIDE. I CHECKED.", "I HAVE TEETH NOW. THIS IS THE BEST DAY." }[Rooms.rnd(3)] : "POWERING DOWN. I MISS THE TEETH ALREADY.", Chatter.Kind.ANSWER);
		}
	}
	/** (AxiomFight) something's been eaten: how many bottles that made */
	static int ate(ServerPlayer p, int xp) { Kept k = of(p); k.xp += Math.max(4, xp); int n = k.xp / 7; k.xp %= 7; k.bottles += n; dirty = true; return k.bottles; }
	static boolean ridden(Entity f) { for (Entity e : f.getPassengers()) if (e instanceof ServerPlayer) return true; return false; }
	static void ride(ServerPlayer p, TamableAnimal f) {
		if (p.getVehicle() == f) { p.stopRiding(); return; }
		At a = at(f); undeck(a); a.hover = null; a.land = a.moored = false; if (a.chase) { a.chase = false; a.fly = true; a.flew = Life.now; }
		if (p.isPassenger() || f.distanceTo(p) > 12) { p.sendOverlayMessage(Component.literal("Stand closer to Axiom.").withColor(0x8AD4F8)); return; }
		f.setOrderedToSit(false); f.setInSittingPose(false); if (Life.STATES.get(f) instanceof Life.S st) { st.moveTo = null; if (st.lying != 0) return; }
		Mounts.mark(f, Mounts.ROOF, true); if (!p.startRiding(f, true, true)) return;
		Life.at(f, "playsound minecraft:block.iron_door.open neutral @a[distance=..16] ~ ~ ~ 0.7 0.7");
		p.sendOverlayMessage(Component.literal("Riding Axiom. Right-click: rockets (hold: turrets). N: auto turrets. B: his tools. Hold jump to charge a leap, jump in the air to fly (double-tap sprint: barrel roll). Left-click to attack, swap hands (F) for the Skyfire" + (knows(p, "vorn") ? ", J for the forcefield" : "") + (knows(p, "dread") ? ", H for the Dread Spin" : "") + (knows(p, "holy") ? ", K for Holy Lightning (look down: Ground Zap)" : "") + ". Sneak to get off." + (of(p).dig ? " Digging: On" : "")).withColor(0x8AD4F8));
	}
	/** how high the water over (or just under) him comes; -1000: there's none */
	private static double sea(ServerLevel lv, TamableAnimal f) {
		BlockPos b = BlockPos.containing(f.getX(), f.getY() + .2, f.getZ()); if (lv.getFluidState(b).is(net.minecraft.tags.FluidTags.WATER)) { int n = 0; while (n++ < 60 && lv.getFluidState(b.above()).is(net.minecraft.tags.FluidTags.WATER)) b = b.above(); return b.getY() + lv.getFluidState(b).getHeight(lv, b); }
		for (int i = 1; i <= 2; i++) if (lv.getFluidState(b.below(i)).is(net.minecraft.tags.FluidTags.WATER)) return b.below(i).getY() + lv.getFluidState(b.below(i)).getHeight(lv, b.below(i)); else if (!lv.getBlockState(b.below(i)).isAir()) return -1000; return -1000;
	}
	private static void ashore(TamableAnimal f, At a) { a.sea = 0; a.sub = false; a.charge = 0; a.swim = Vec3.ZERO; f.setNoGravity(false); Life.gesture(f, "stop", 0, -1); }
	/** 6.5, the owner: "pls. pls. give. axiom... and mega axiom... a boat form... like a yamaha engine on that boi.. for blasting thru the water.... and a submarine form for breathing underwater... and allow him to charge his jump to leap outta the water and morph into flight mode....": on top, legs out on either side of him and the
	 *  outboard down, he goes as a boat goes: it takes a moment to get up to it, and it slides in a turn. Look down and go, and he's under: wherever you look, as in the air, and everybody aboard can breathe and see. Look up and go, and he's a boat again. Hold jump, let go: out he comes, and a moment after he's flying */
	private static void sail(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a, net.minecraft.world.entity.player.Input in, int tier, double top) {
		boolean mega = Grip.mega(f); double sit = mega ? 1.5 : .85, deep = top - f.getY(); if (a.sea == 0) { a.sea = 1; a.sub = deep > sit + 1.2; a.seaAt = -1000; board(p, f, a); } if (a.sea == 50) oh(p, f, a, a.sub ? "sub" : "boat"); a.sea++; f.setNoGravity(true); f.setAirSupply(f.getMaxAirSupply()); float pitch = p.getXRot(); if (a.sea % 20 == 5) board(p, f, a);
		boolean was = a.sub; if (!a.sub && in.forward() && pitch > 32) a.sub = true; else if (a.sub && deep < sit + .5 && pitch < 18) a.sub = false; if (was != a.sub) { Life.at(f, "playsound minecraft:" + (a.sub ? "ambient.underwater.enter" : "ambient.underwater.exit") + " neutral @a[distance=..24] ~ ~ ~ 1 0.8"); a.seaAt = -1000; oh(p, f, a, a.sub ? "sub" : "boat"); }
		if (Life.now - a.seaAt > 180) { a.seaAt = Life.now; if (a.charge == 0) Life.gesture(f, a.sub ? "ax_sub" : "ax_boat", 220, -1); } a.drill = a.sub ? "sub" : "boat"; a.drillTill = Life.now + 4;
		if (Life.now % 40 == 0) { p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 120, 0, true, false)); if (a.sub) p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 260, 0, true, false)); for (TamableAnimal q : a.riders) q.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 120, 0, true, false)); }
		// the leap: held, he sinks a little and winds up; let go, and he's out
		if (in.jump()) { a.charge++; double w = Math.min(1, a.charge / 30.0); if (a.charge == 4) Life.gesture(f, "ax_charge", 400, -1); if (a.charge > 3 && a.charge % 3 == 0) { int n = (int) Math.round(w * 10); p.sendOverlayMessage(Component.literal("Breach ").withColor(0xD8D8D8).append(Component.literal("|".repeat(n)).withColor(w >= 1 ? 0xFFD75A : 0x4AD0F8)).append(Component.literal("|".repeat(10 - n)).withColor(0x505050)).append(Component.literal("  Let go to leap out and fly").withColor(0x909090))); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE_POP, f.getX(), f.getY(), f.getZ(), 10, 1, .2, 1, .1); }
			a.swim = a.swim.scale(.9).add(0, a.sub ? 0 : -.012, 0); f.setDeltaMovement(a.swim); turnTo(f, p.getYRot(), 10); f.syncVelocity = true; f.needsSync = true; return; }
		if (a.charge > 0) { int c = a.charge; a.charge = 0; if (c < 5) { a.swim = a.swim.add(0, a.sub ? .35 : .42, 0); } else {
			double w = Math.min(1, c / 30.0), v = 1.1 + w * (1.1 + .35 * tier) + Math.min(1.2, deep * .06); Vec3 l = p.getLookAngle(), d = new Vec3(l.x, Math.max(.75, l.y), l.z).normalize(); a.leap = Life.now; a.high = f.getY(); oh(p, f, a, "breach"); a.toFly = Life.now + 11 + (int) Math.max(0, deep / v); ashore(f, a); a.out = new Vec3(d.x * v * 1.1, d.y * v, d.z * v * 1.1); f.setDeltaMovement(a.out); f.syncVelocity = true; f.needsSync = true; Life.gesture(f, "ax_launch", 22, -1);
			Vec3 s = new Vec3(f.getX(), top, f.getZ()); Duo.later((int) Math.max(1, deep / v), () -> { lv.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, s.x, s.y + .3, s.z, 200, 1.8, .8, 1.8, .6); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, s.x, s.y + .5, s.z, 50, 1.4, 1, 1.4, .18); for (int i = 0; i < 40; i++) { double q = i * Math.PI / 20; lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, s.x, s.y + .2, s.z, 0, Math.cos(q), .3, Math.sin(q), .16); } }); Life.at(f, "playsound minecraft:entity.generic.splash neutral @a[distance=..48] ~ ~ ~ 2 0.5"); Life.at(f, "playsound minecraft:entity.generic.explode neutral @a[distance=..32] ~ ~ ~ 0.7 1.2"); return; } }
		double run = (in.sprint() ? 1.25 : .7) + .13 * tier; Vec3 want = Vec3.ZERO; if (in.forward()) want = p.getLookAngle(); else if (in.backward()) want = p.getLookAngle().scale(-.4); double r = Math.toRadians(p.getYRot()); if (in.left()) want = want.add(Math.cos(r) * .45, 0, Math.sin(r) * .45); if (in.right()) want = want.add(-Math.cos(r) * .45, 0, -Math.sin(r) * .45);
		if (!a.sub) { want = new Vec3(want.x, 0, want.z); double L = want.length(); want = L < .05 ? Vec3.ZERO : want.scale(Math.min(1, L) / L * run); a.swim = new Vec3(net.minecraft.util.Mth.lerp(want == Vec3.ZERO ? .04 : .075, a.swim.x, want.x), a.swim.y, net.minecraft.util.Mth.lerp(want == Vec3.ZERO ? .04 : .075, a.swim.z, want.z)); double up = Math.clamp((top - sit * (1 - Math.min(.35, a.swim.horizontalDistance() * .3)) - f.getY()) * .3 + Math.sin(Life.now * .13) * .006, -.35, .35); a.swim = new Vec3(a.swim.x, a.swim.y * .55 + up * .45, a.swim.z); if (in.forward() && a.swim.horizontalDistance() > .3 && f.horizontalCollision) a.swim = a.swim.add(0, .28, 0); }
		else { want = want.scale(run * .85); if (deep < sit && want.y > 0) want = new Vec3(want.x, 0, want.z); a.swim = a.swim.lerp(want, want == Vec3.ZERO ? .05 : .09); }
		turnTo(f, p.getYRot(), a.sub ? 14 : 9); f.setDeltaMovement(a.swim); f.syncVelocity = true; f.needsSync = true; f.resetFallDistance(); double sp = a.swim.length(); Vec3 w = Vec3.directionFromRotation(0, f.getYRot()), st = f.position().subtract(w.scale(mega ? 2.6 : 1.7));
		if (Life.now % 7 == 0) Shadows.run(lv, st, String.format(java.util.Locale.ROOT, "playsound bmcompanion:axiom.%s neutral @a[distance=..40] ~ ~ ~ %.2f %.2f", a.sub ? "screw" : "motor", .22 + Math.min(.24, sp * .2), .75 + Math.min(.75, sp * .55)));
		if (a.sub) { lv.sendParticles(net.minecraft.core.particles.ParticleTypes.BUBBLE, st.x, st.y + 1.2, st.z, 3 + (int) (sp * 14), .35, .35, .35, .1); if (Life.now % 70 == 0) Shadows.run(lv, st, "playsound bmcompanion:axiom.sonar neutral @a[distance=..32] ~ ~ ~ 0.5 1"); }
		else if (sp > .12) { Vec3 sd = new Vec3(-w.z, 0, w.x); int n = (int) (sp * 12); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, st.x, top + .1, st.z, 6 + n * 2, .4, .1, .4, .2); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, st.x - w.x * .5, top + .1, st.z - w.z * .5, 1 + n / 3, .2, .05, .2, .02); if (sp > .4) for (int s = -1; s <= 1; s += 2) for (int i = 0; i < 3; i++) { Vec3 q = f.position().add(w.scale(1.6 - i * .9)).add(sd.scale(s * (1.2 + i * .35))); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, q.x, top + .1, q.z, 0, sd.x * s, .55, sd.z * s, .16 * sp); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.SPLASH, q.x, top + .2, q.z, 5, .2, .1, .2, .3); } }          // (a rooster's tail, and a bow wave)
	}
	/** 6.5, the owner: "pls... give me an auto-target mode... so he can fire automatically at flying enemies if i'm riding him. would be amazing on invasions nights" */
	public static void autoKey(ServerPlayer p) { if (!(p.getVehicle() instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) { p.sendOverlayMessage(Component.literal("Ride Axiom to set his turrets.").withColor(0x8AD4F8)); return; } Kept k = of(p); k.auto = !k.auto; dirty = true; p.sendOverlayMessage(Component.literal(k.auto ? "Auto turrets: On. He'll fire on anything flying at you." : "Auto turrets: Off").withColor(k.auto ? 0xFFD75A : 0xB0B0B0)); Life.at(f, "playsound minecraft:block.iron_door.open neutral @a[distance=..16] ~ ~ ~ 0.7 " + (k.auto ? "1.6" : "0.9")); }
	private static final net.minecraft.resources.Identifier STRIDE = net.minecraft.resources.Identifier.fromNamespaceAndPath("bmcompanion", "stride");
	/** 6.4, the owner: "Axiom cannot travel up a wall if there's an incline ... he's basically an ATV": between a step and a wall he'd do neither. Ridden, he strides up two blocks at once (three and a half, as big as he gets); past that it's a wall, and he climbs it */
	private static void stride(TamableAnimal f, boolean on) {
		var at = f.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.STEP_HEIGHT); if (at == null) return; double add = Grip.mega(f) ? 2.5 : 1.15; var has = at.getModifier(STRIDE); if (on ? has != null && has.amount() == add : has == null) return;
		at.removeModifier(STRIDE); if (on) at.addTransientModifier(new net.minecraft.world.entity.ai.attributes.AttributeModifier(STRIDE, add, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADD_VALUE));
	}
	/** (Steve's ALLOW_DAMAGE, and the client's: your head in the rock as he goes up a cliff is no harm to you) */
	public static boolean cradled(net.minecraft.world.entity.LivingEntity e, net.minecraft.world.damagesource.DamageSource s) { return s.is(net.minecraft.world.damagesource.DamageTypes.IN_WALL) && e.getVehicle() instanceof TamableAnimal f && mine(f); }
	private static void steer(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		if (Life.now < a.still) { f.setDeltaMovement(0, a.fly || a.grip != 0 ? 0 : Math.min(0, f.getDeltaMovement().y), 0); f.getNavigation().stop(); return; }
		var in = p.getLastClientInput(); a.land = false; a.hover = null; undeck(a); boolean press = in.jump() && !a.held, twice = press && Life.now - a.tap < 9; if (press) a.tap = twice ? -100 : Life.now; a.held = in.jump(); a.air = f.onGround() ? 0 : a.air + 1; int tier = tier(p);
		boolean l2 = in.left() && !a.inL && Life.now - a.tapL < 8, r2 = in.right() && !a.inR && Life.now - a.tapR < 8; if (in.left() && !a.inL) a.tapL = l2 ? -100 : Life.now; if (in.right() && !a.inR) a.tapR = r2 ? -100 : Life.now; a.inL = in.left(); a.inR = in.right();
		f.getNavigation().stop(); f.setOrderedToSit(false); f.setInSittingPose(false); f.resetFallDistance(); p.resetFallDistance();
		if (a.grip != 0) { climb(p, f, lv, a, in, press, tier); return; }
		if (a.toFly > 0 && Life.now >= a.toFly) { a.toFly = 0; if (!f.isInWater()) { up(f, a, 0.55); return; } }
		if (a.toFly > 0 && a.out != null) { if (f.horizontalCollision) a.out = new Vec3(0, a.out.y, 0); f.setNoGravity(true); f.setDeltaMovement(a.out); a.out = a.out.scale(f.isInWater() ? 1 : .9); turnTo(f, p.getYRot(), 12); f.syncVelocity = true; f.needsSync = true; return; }                    // (6.5: out of the water, and nothing else has a say in it till he's flying)
		if (Life.now - a.leap > 9 && a.toFly == 0) { double s = sea(lv, f); if (s > -500 && (f.isInWater() || a.sea > 0 && s - f.getY() > -1.2)) { if (a.fly) { a.fly = a.chase = a.land = false; a.hover = null; undeck(a); a.swim = f.getDeltaMovement().scale(.6); Life.at(f, "playsound minecraft:entity.player.splash.high_speed neutral @a[distance=..32] ~ ~ ~ 1.4 0.7"); } sail(p, f, lv, a, in, tier, s); return; } } if (a.sea > 0) ashore(f, a);
		if (!a.fly) {
			if (f.onGround() && in.jump() || a.charge > 0 && in.jump()) {                       // (held: down it goes, winding up)
				if (a.charge++ == 3) { Life.gesture(f, "ax_charge", 400, -1); Life.at(f, "playsound minecraft:block.piston.contract neutral @a[distance=..20] ~ ~ ~ 1 0.5"); }
				f.setDeltaMovement(0, f.getDeltaMovement().y, 0); turnTo(f, p.getYRot(), 14); double w = Math.min(1, a.charge / 30.0);
				if (a.charge > 3 && a.charge % 5 == 0 && a.charge <= 35) { Life.at(f, String.format(java.util.Locale.ROOT, "playsound minecraft:block.beacon.ambient neutral @a[distance=..20] ~ ~ ~ 0.7 %.2f", 0.7 + w)); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.ELECTRIC_SPARK, f.getX(), f.getY() + 0.3, f.getZ(), 4 + (int) (w * 14), 1.1, 0.1, 1.1, 0.05); }
				if (a.charge > 3 && a.charge % 3 == 0) { int n = (int) Math.round(w * 10); p.sendOverlayMessage(Component.literal("Leap ").withColor(0xD8D8D8).append(Component.literal("|".repeat(n)).withColor(w >= 1 ? 0xFFD75A : 0x8AD4F8)).append(Component.literal("|".repeat(10 - n)).withColor(0x505050)).append(Component.literal("  Let go to jump where you're looking").withColor(0x909090))); }
				return;
			}
			if (a.charge > 0) {                                                                // (let go: where you look is where it goes)
				int c = a.charge; a.charge = 0; a.leap = Life.now; a.high = f.getY(); double w = Math.min(1, c / 30.0); Vec3 look = p.getLookAngle();
				if (c < 5) { Life.gesture(f, "stop", 0, -1); f.setDeltaMovement(Mounts.push(p, in.sprint() ? 0.42 : 0.27).add(0, 0.62, 0)); }
				else {
					double v = 0.75 + w * (0.95 + 0.38 * tier); Vec3 d = new Vec3(look.x, Math.max(0.35, look.y), look.z).normalize(); f.setDeltaMovement(d.x * v * 1.35, d.y * v, d.z * v * 1.35); Life.gesture(f, "ax_launch", 22, -1);
					Life.at(f, "playsound minecraft:entity.generic.explode neutral @a[distance=..32] ~ ~ ~ 0.6 1.3"); Life.at(f, "playsound minecraft:block.piston.extend neutral @a[distance=..24] ~ ~ ~ 1 0.5"); AxiomFight.dust(lv, f.position(), 1.6 + w, 30 + (int) (w * 60)); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, f.getX(), f.getY() + 0.1, f.getZ(), 24, 0.9, 0.1, 0.9, 0.15);
				}
				f.syncVelocity = true; f.needsSync = true; return;
			}
			if (f.onGround() && Life.now - a.leap > 6 && a.mantle == 0 || f.isInWater()) { if (a.leap > 0 && Life.now - a.leap < 400) {
				a.leap = -1000; double drop = a.high - f.getY(); if (drop > 6 && !f.isInWater()) { AxiomFight.bomb(p, f, lv, drop, 0); a.mind.until = Life.now + 12; a.mind.move = "land"; a.mind.seq++; Life.gesture(f, "ax_land", 16, -1); f.setDeltaMovement(Vec3.ZERO); return; }          // (the owner: "Axiom's leap should end in a crash/quake AoE move (even in base form) if he launches up high enough")
			} }
			boolean leapt = !f.onGround() && Life.now - a.leap < 200; if (leapt) a.high = Math.max(a.high, f.getY());
			if (leapt) {                                                                       // (in a leap: it keeps its way, and leans to yours)
				Vec3 was = f.getDeltaMovement(), push = Mounts.push(p, 0.05); f.setDeltaMovement(was.x * 1.05 + push.x, was.y, was.z * 1.05 + push.z); turnTo(f, p.getYRot(), 10); f.syncVelocity = true; f.needsSync = true;
				if (f.verticalCollision && Life.now - a.leap > 1 && ceiling(lv, f, 0.6) >= 0) { grab(f, a, 2, null); return; }
			} else walk(p, f, in, a);
			if (!f.isInWater() && a.air >= 2 && press) up(f, a, 0.5);
			if (in.forward() && f.horizontalCollision && !of(p).dig && of(p).tool != 2 && a.mantle == 0) { Direction d = Direction.fromYRot(p.getYRot()); if (wall(lv, f, d, 0.7) >= 0 && tall(lv, f, d)) { grab(f, a, 1, d); return; } }
			if (a.mantle > 0) { a.mantle--; Vec3 fw = Vec3.atLowerCornerOf(a.wall.getUnitVec3i()); f.setDeltaMovement(fw.x * 0.34, Math.max(f.getDeltaMovement().y, a.mantle > 5 ? 0.42 : -1), fw.z * 0.34); }
		} else {
			f.setNoGravity(true); float yaw = p.getYRot(); turnTo(f, yaw, 24);
			boolean rush = Life.now < a.rush; double sp = (in.sprint() || rush ? tier >= 3 ? 2.7 : 1.6 : tier >= 3 ? 1.35 : 0.85) * (rush ? 1.3 : 1); Vec3 v = Mounts.push(p, sp); if (rush && v.horizontalDistanceSqr() < .01) { double r0 = Math.toRadians(p.getYRot()); v = new Vec3(-Math.sin(r0) * sp, 0, Math.cos(r0) * sp); } float pitch = p.getXRot(); double y = 0;          // (the owner: "Tier 3 also increases his flight speed (only when a player mounts him) significantly")
			if (in.forward() && Math.abs(pitch) > 10) { double q = Math.toRadians(pitch); y = -Math.sin(q) * sp; v = v.scale(Math.cos(q)); }                         // (where you look, up and down too)
			if (of(p).dig && pitch > 62 && !in.jump()) { y = -0.42; v = v.scale(0.2); }                                       // (looking straight down's enough)
			if (in.jump()) y = Math.max(y, 0.5);
			boolean drilling = !a.drill.isEmpty(); if (drilling && !a.drill.equals("side")) { v = v.scale(0.12).add((Math.floor(f.getX()) + 0.5 - f.getX()) * 0.2, 0, (Math.floor(f.getZ()) + 0.5 - f.getZ()) * 0.2); y = Math.clamp(y, -0.42, 0.42); } else if (drilling) v = v.scale(0.4);
			a.way = a.way.lerp(new Vec3(v.x, y, v.z), v.lengthSqr() + y * y < 0.01 ? 0.22 : 0.16); f.setDeltaMovement(a.way); f.syncVelocity = true; f.needsSync = true;
			if (in.sprint() && in.forward() && Life.now % 12 == 0) Life.at(f, "playsound minecraft:entity.breeze.wind_burst neutral @a[distance=..24] ~ ~ ~ 0.35 0.6");
			// something to take hold of, near enough? Jump, twice: and it does. Nothing: over it goes
			double top = ceiling(lv, f, 3.6); Direction wd = null; for (Direction d : Direction.Plane.HORIZONTAL) if (d == Direction.fromYRot(yaw) || a.way.horizontalDistance() < 0.2) if (wall(lv, f, d, 2.2) >= 0 && tall(lv, f, d)) { wd = d; if (d == Direction.fromYRot(yaw)) break; }
			// (7.0, the owner: "Let axiom do a forward barrel roll by double-tapping sprint": twice round, going on, and a burst of speed with it)
			boolean s2 = in.sprint() && !a.inS && Life.now - a.tapS < 9; if (in.sprint() && !a.inS) a.tapS = s2 ? -100 : Life.now; a.inS = in.sprint(); if (s2 && Life.now >= a.trick) { a.rush = Life.now + 24; stunt(p, f, a, "ax_rollf"); }
			boolean b2 = in.backward() && !a.inB && Life.now - a.tapB < 8; if (in.backward() && !a.inB) a.tapB = b2 ? -100 : Life.now; a.inB = in.backward();
			// straight down (the owner: "Double-tapping space whilst on Axiom should send him flying straight down. He will activate his boosters before hitting the ground ... if there's hostile enemies nearby, he'll crash hard purposely ... And he can chain it (like a mace with wind burst)")
			if (a.dive) {
				double g = -1; for (double q = 0; q < 14; q += 0.25) if (solid(lv, f.getX(), f.getY() - q - 0.05, f.getZ())) { g = f.getY() - q; break; } boolean foe = AxiomFight.under(p, f, lv, g < 0 ? f.getY() - 14 : g), low = g >= 0 && f.getY() - g < 6;
				if (f.onGround() || f.isInWater()) { a.dive = false; boolean hit = AxiomFight.bomb(p, f, lv, a.top - f.getY(), a.chain); if (hit) { a.chain++; a.bounce = Life.now; a.way = new Vec3(0, 1.35 + 0.15 * tier, 0); f.setDeltaMovement(a.way); f.syncVelocity = true; Life.gesture(f, "ax_launch", 18, -1); boom(f); p.sendOverlayMessage(Component.literal("x" + a.chain + "  Jump to dive again!").withColor(0xFFD75A)); } else { a.chain = 0; Life.gesture(f, "ax_land", 14, -1); down(f, a); } return; }
				if (low && !foe && in.jump()) {           // (6.9, the owner: "allow Axiom/Mega Axiom to slam into the ground by default if double-space freefall is activated. Holding space after the double-tap will let the boosters fire before hitting the ground")
					 a.dive = false; a.chain = 0; a.way = new Vec3(0, -0.12, 0); f.setDeltaMovement(a.way); f.syncVelocity = true; a.flew = Life.now; Life.gesture(f, "ax_brake", 18, -1); Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..32] ~ ~ ~ 1.2 0.5"); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, f.getX(), g + 0.2, f.getZ(), 50, 1.6, 0.1, 1.6, 0.15); return; }
				Vec3 lean = Mounts.push(p, 0.25); a.way = new Vec3(lean.x, Math.max(-2.6, Math.min(-0.8, a.way.y) - 0.22), lean.z); f.setDeltaMovement(a.way); f.syncVelocity = true; f.needsSync = true; return;
			}
			boolean again = press && Life.now - a.bounce < 45 && Life.now - a.bounce > 6; if (Life.now - a.bounce > 60 && a.chain > 0) a.chain = 0;
			boolean near = top >= 0 || wd != null; if (near && Life.now > a.hint) { a.hint = Life.now + 200; p.sendOverlayMessage(Component.literal("Double-tap jump to grab on.").withColor(0x8AD4F8)); }
			if (twice && Life.now - a.flew > 10) { if (wd != null && (top < 0 || in.forward())) { grab(f, a, 1, wd); return; } if (top >= 0 && a.bounce < Life.now - 60) { grab(f, a, 2, null); return; } again = true; }
			if (again && !f.onGround()) { a.dive = true; a.top = f.getY(); a.bounce = -1000; a.way = new Vec3(0, -0.8, 0); Life.gesture(f, "ax_dive", 200, -1); Life.at(f, "playsound minecraft:item.trident.riptide_1 neutral @a[distance=..32] ~ ~ ~ 1 0.6"); return; }
			if (b2) stunt(p, f, a, "ax_loop");
			if (l2) stunt(p, f, a, "ax_rolll"); else if (r2) stunt(p, f, a, "ax_rollr");
			if (f.onGround() && Life.now - a.flew > 14 && !in.jump() && !(of(p).dig && pitch > 50)) down(f, a);
		}
		if ((in.forward() || p.getXRot() > 62) && of(p).dig && Life.now >= a.dug) dig(p, f, lv, a);
		if (of(p).tool == 2 && tier >= 3 && Life.now - a.picked > 20) level(p, f, lv, a, in.forward()); else a.flat = Integer.MIN_VALUE;
	}
	/** (the right button: down, and up) a tap's a volley; held, the turrets */
	public static void trigger(ServerPlayer p, boolean on) { if (!(p.getVehicle() instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) return; At a = at(f); if (on) { a.trig = true; a.trigAt = Life.now; } else if (a.trig) { a.trig = false; if (of(p).tool == 3) { if (Life.now - a.trigAt < 10) p.sendOverlayMessage(Component.literal("Pump: hold right-click to drink.").withColor(0x6AC8F8)); } else if (Life.now - a.trigAt < 7) AxiomFight.volley(p, f, a); else { Life.gesture(f, "stop", 0, -1); Life.at(f, "playsound minecraft:block.piston.contract neutral @a[distance=..20] ~ ~ ~ 0.7 0.8"); } } }
	/** 6.4, the owner: "I need a keybind for the drill system. I don't like turning it on thru a menu" */
	public static void drillKey(ServerPlayer p) {
		if (!(p.getVehicle() instanceof TamableAnimal f) || !mine(f) || f.getOwner() != p) { p.sendOverlayMessage(Component.literal("Ride Axiom to use his tools.").withColor(0x8AD4F8)); return; }
		Kept k = of(p); int t = k.dig ? 1 : k.tool; boolean big = tier(p) >= 3 && Shadows.score(p.level().getServer(), "#sw_axiom", "bm.cfg") != 1; tool(k, t = t >= (big ? 3 : 1) ? 0 : t + 1); at(f).picked = Life.now; at(f).drunk = 0; String[] w = { "Axiom's tools: put away", "Drill: On. Walk to dig, or look down to dig straight down.", "Leveler: On. Walk, and there's a road.", "Pump: Ready. Hold right-click to drink water or lava." }; int[] c = { 0xB0B0B0, 0xFFD75A, 0x9AE08A, 0x6AC8F8 };
		p.sendOverlayMessage(Component.literal(w[t]).withColor(c[t])); Life.at(f, "playsound minecraft:block.grindstone.use neutral @a[distance=..16] ~ ~ ~ 0.6 " + (t == 0 ? "0.7" : "1." + (t * 2)));
	}
	private static void tool(Kept k, int t) { k.tool = t; k.dig = t == 1; dirty = true; }
	/** 6.5, the owner: "give my tier 3 war machine a mode for rowing thru level. don't ask me how. he just built like dat": five wide, six high (seven and eight, as big as he gets), all at the height he set off at: what's in the way goes in his bin, and any hole in the floor's filled out of it */
	private static final Set<net.minecraft.world.item.Item> FILL = Set.of(Items.COBBLESTONE, Items.COBBLED_DEEPSLATE, Items.DIRT, Items.STONE, Items.NETHERRACK, Items.TUFF, Items.ANDESITE, Items.DIORITE, Items.GRANITE, Items.SAND, Items.GRAVEL, Items.END_STONE);
	private static void level(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a, boolean go) {
		if (a.fly || a.sea > 0 || a.grip != 0) { a.flat = Integer.MIN_VALUE; return; } if (a.flat == Integer.MIN_VALUE || Math.abs(a.flat - f.getY()) > 3) a.flat = (int) Math.floor(f.getY() + .3); if (!go) return; Direction d = Direction.fromYRot(p.getYRot()), side = d.getClockWise(); boolean mega = Grip.mega(f); int half = mega ? 3 : 2, high = mega ? 8 : 6, n = 0, reach = mega ? 5 : 4; BlockPos o = BlockPos.containing(f.getX(), a.flat, f.getZ()); Vec3 at = null;
		for (int deep = 0; deep <= reach && n < 45; deep++) for (int w = -half; w <= half; w++) { for (int h = 0; h < high; h++) { BlockPos b = o.relative(d, deep).relative(side, w).above(h); if (n < 45 && breaks(p, lv, b)) { n++; at = Vec3.atCenterOf(b); } } BlockPos b = o.relative(d, deep).relative(side, w).below(); BlockState u = lv.getBlockState(b); if (u.getCollisionShape(lv, b).isEmpty() && u.getDestroySpeed(lv, b) < 1.6f && !u.hasBlockEntity() && p.mayInteract(lv, b)) { BlockState put = fill(p); if (put != null) { lv.setBlock(b, put, 3); n++; } } }
		if (Math.abs(f.getY() - a.flat) > .05 && Math.abs(f.getY() - a.flat) < 3 && lv.noCollision(f, f.getDimensions(f.getPose()).makeBoundingBox(new Vec3(f.getX(), a.flat, f.getZ())))) f.setPos(f.getX(), a.flat, f.getZ());
		if (at != null) { lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CAMPFIRE_COSY_SMOKE, at.x, at.y, at.z, 4, 1.4, .8, 1.4, .02); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, at.x, at.y, at.z, 14, 1.4, 1, 1.4, .3); } if (n > 0 && Life.now % 5 == 0) Life.at(f, "playsound minecraft:block.grindstone.use neutral @a[distance=..24] ~ ~ ~ 0.8 0.5");
	}
	private static BlockState fill(ServerPlayer p) { if (p.isCreative()) return net.minecraft.world.level.block.Blocks.STONE.defaultBlockState(); SimpleContainer c = bin(p); for (int i = 0; i < c.getContainerSize(); i++) { ItemStack it = c.getItem(i); if (FILL.contains(it.getItem()) && it.getItem() instanceof net.minecraft.world.item.BlockItem q) { it.shrink(1); c.setChanged(); return q.getBlock().defaultBlockState(); } } return null; }
	/** ...and "he also has a mode for sucking up water & lava in bulk... for those tedious builds...". 6.5b, the owner: "revise the pump... 700+ blocks in 2 seconds sounds devastating for a misclick or on a server": so it's HELD (right-click), thirty blocks a second (fifty, as big as he gets) and not three hundred,
	 *  within six (eight), two thousand at a go; it's put away when you get off him; nothing waterlogged that anybody's built is touched; what he's drunk can be put back (his page); and an operator can switch it off, with the leveler (/bmcompanion switch axiomtools) */
	private static final class Drunk { net.minecraft.resources.ResourceKey<net.minecraft.world.level.Level> dim; int at; final java.util.LinkedHashMap<BlockPos, BlockState> was = new java.util.LinkedHashMap<>(); } private static final Map<UUID, Drunk> DRUNK = new HashMap<>(); private static final int FULL = 2000;
	private static void pump(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		if (!p.mayBuild() || tier(p) < 3) return; if (a.drunk >= FULL) { p.sendOverlayMessage(Component.literal("Pump: Full. Press B round to the pump again for more.").withColor(0xFFD75A)); return; } boolean mega = Grip.mega(f); int r = mega ? 8 : 6, most = mega ? 10 : 6; BlockPos o = f.blockPosition(); List<BlockPos> all = new ArrayList<>(); boolean lava = false;
		for (int q = 0; q <= r && all.size() < most; q++) for (int x = -q; x <= q && all.size() < most; x++) for (int y = -q; y <= q && all.size() < most; y++) for (int z = -q; z <= q && all.size() < most; z++) { if (Math.max(Math.abs(x), Math.max(Math.abs(y), Math.abs(z))) != q || x * x + y * y + z * z > r * r) continue; BlockPos b = o.offset(x, y, z); BlockState s = lv.getBlockState(b); if (s.getFluidState().isEmpty() || !p.mayInteract(lv, b)) continue; if (s.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock || s.is(net.minecraft.world.level.block.Blocks.SEAGRASS) || s.is(net.minecraft.world.level.block.Blocks.TALL_SEAGRASS) || s.is(net.minecraft.world.level.block.Blocks.KELP) || s.is(net.minecraft.world.level.block.Blocks.KELP_PLANT) || s.is(net.minecraft.world.level.block.Blocks.BUBBLE_COLUMN)) all.add(b); }
		if (all.isEmpty()) { if (Life.now % 20 == 0) p.sendOverlayMessage(Component.literal(a.drunk > 0 ? "Pump: " + String.format("%,d", a.drunk) + " blocks. All dry here." : "Pump: Nothing to drink here.").withColor(0x6AC8F8)); return; }
		Drunk k = DRUNK.get(p.getUUID()); if (k == null || k.dim != lv.dimension() || Life.now - k.at > 2400 || a.drunk == 0) DRUNK.put(p.getUUID(), k = new Drunk()); k.dim = lv.dimension(); k.at = Life.now;
		for (BlockPos b : all) { BlockState s = lv.getBlockState(b); lava |= s.getFluidState().is(net.minecraft.tags.FluidTags.LAVA); k.was.putIfAbsent(b.immutable(), s); lv.setBlock(b, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16); a.drunk++; }
		Vec3 m = f.position().add(0, 1.6 * (mega ? 1.6 : 1), 0); for (BlockPos b : all) { Vec3 v = Vec3.atCenterOf(b), w = m.subtract(v); lv.sendParticles(lava ? net.minecraft.core.particles.ParticleTypes.FLAME : net.minecraft.core.particles.ParticleTypes.SPLASH, v.x, v.y, v.z, 0, w.x, w.y, w.z, .12); lv.sendParticles(lava ? net.minecraft.core.particles.ParticleTypes.LAVA : net.minecraft.core.particles.ParticleTypes.BUBBLE_POP, v.x, v.y, v.z, 2, .3, .3, .3, .02); }
		if (Life.now % 12 == 0) Life.at(f, "playsound minecraft:item.bucket.fill" + (lava ? "_lava" : "") + " neutral @a[distance=..24] ~ ~ ~ 1 0.6"); p.sendOverlayMessage(Component.literal("Pump: " + String.format("%,d", a.drunk) + " / " + String.format("%,d", FULL)).withColor(lava ? 0xFF9A4A : 0x6AC8F8));
	}
	/** (his page) and back it goes: wherever there's still nothing in the way */
	private static void pour(ServerPlayer p) {
		Drunk k = DRUNK.remove(p.getUUID()); if (k == null || k.was.isEmpty()) { p.sendOverlayMessage(Component.literal("Nothing to put back.").withColor(0x6AC8F8)); return; } ServerLevel lv = p.level().getServer().getLevel(k.dim); int n = 0; if (lv == null) return; List<BlockPos> all = new ArrayList<>(k.was.keySet()); all.sort(java.util.Comparator.comparingInt(BlockPos::getY));
		for (BlockPos b : all) if (lv.isLoaded(b) && lv.getBlockState(b).isAir() && p.mayInteract(lv, b)) { lv.setBlock(b, k.was.get(b), 2 | 16); n++; } p.sendOverlayMessage(Component.literal("Put back " + String.format("%,d", n) + " of " + String.format("%,d", all.size()) + " blocks.").withColor(0x6AC8F8)); p.level().playSound(null, p.blockPosition(), net.minecraft.sounds.SoundEvents.BUCKET_EMPTY, net.minecraft.sounds.SoundSource.PLAYERS, 1, .7f);
	}
	static void turnTo(TamableAnimal f, float yaw, float most) { float n = net.minecraft.util.Mth.approachDegrees(f.getYRot(), yaw, most); f.setYRot(n); f.yBodyRot = n; f.setYHeadRot(n); }
	/** (the owner: "Pls stop him from walking when I'm mounted on him") he stands where he is till you push, whichever way you look */
	private static void walk(ServerPlayer p, TamableAnimal f, net.minecraft.world.entity.player.Input in, At a) {
		boolean s2 = in.sprint() && !a.inSG && Life.now - a.tapSG < 9; if (in.sprint() && !a.inSG) a.tapSG = s2 ? -100 : Life.now; a.inSG = in.sprint();
		if (s2 && Grip.fire(f) && f.level() instanceof ServerLevel lv && AxiomFire.blitzKey(p, f, lv)) return;
		boolean push = in.forward() || in.backward() || in.left() || in.right(); if (push) turnTo(f, p.getYRot(), 16); Vec3 v = push ? Mounts.push(p, (in.sprint() ? 0.42 : 0.27) * (Grip.fire(f) ? 1.45 : 1)) : Vec3.ZERO; double y = f.getDeltaMovement().y; if (f.isInWater()) y = in.jump() ? 0.2 : -0.08;
		if (f.onGround()) a.foot = Life.now; boolean fast = in.sprint() && in.forward() && Life.now - a.foot < 14 && !f.isInWater() && Life.now > a.drillTill && Life.now > a.mind.until;
		if (!fast) { if (a.run > 14) Life.gesture(f, "stop", 0, -1); a.run = 0; } else { double up = Math.min(1, ++a.run / 30.0); v = v.scale(1 + 0.45 * up); if (a.run == 14) { Life.gesture(f, "ax_ram", 4000, -1); if (Life.now > a.roar) { a.roar = Life.now + 600; Life.at(f, "playsound minecraft:entity.ravager.roar neutral @a[distance=..24] ~ ~ ~ 0.4 1.5"); } } }
		f.setDeltaMovement(v.x, y, v.z); f.syncVelocity = true; f.needsSync = true; if (a.run > 12 && f.level() instanceof ServerLevel lv) AxiomFight.ram(p, f, lv, a, a.run);
	}

	// ================================================================ on a wall, under a ceiling
	private static boolean solid(ServerLevel lv, double x, double y, double z) { BlockPos b = BlockPos.containing(x, y, z); var sh = lv.getBlockState(b).getCollisionShape(lv, b); return !sh.isEmpty() && sh.max(Direction.Axis.Y) > 0.4; }
	/** how far off it is, from his side to the wall (-1: none within most) */
	private static double wall(ServerLevel lv, TamableAnimal f, Direction d, double most) {
		double h = f.getBbWidth() * 0.5; for (double q = 0; q <= most; q += 0.1) for (double up : new double[] { 0.3, 0.9, 1.5 }) if (solid(lv, f.getX() + d.getStepX() * (h + q + 0.02), f.getY() + up, f.getZ() + d.getStepZ() * (h + q + 0.02))) return q; return -1;
	}
	/** more of a wall than a step */
	private static boolean tall(ServerLevel lv, TamableAnimal f, Direction d) { double h = f.getBbWidth() * 0.5; int n = 0; for (int i = 0; i < 4; i++) for (double q = 0; q <= 2.2; q += 0.4) if (solid(lv, f.getX() + d.getStepX() * (h + q + 0.05), f.getY() + i + 0.3, f.getZ() + d.getStepZ() * (h + q + 0.05))) { n++; break; } return n >= 3; }
	/** is there more of it, past this ledge? */
	private static boolean further(ServerLevel lv, TamableAnimal f, Vec3 d) { double h = f.getBbWidth() * 0.5; for (double up : new double[] { 1.6, 2.6, 3.6 }) for (double q = 0; q <= 3.2; q += 0.4) if (solid(lv, f.getX() + d.x * (h + q + 0.05), f.getY() + up, f.getZ() + d.z * (h + q + 0.05))) return true; return false; }
	private static double ceiling(ServerLevel lv, TamableAnimal f, double most) { double t = f.getY() + f.getBbHeight(); for (double q = 0; q <= most; q += 0.1) if (solid(lv, f.getX(), t + q + 0.02, f.getZ())) return q; return -1; }
	private static double under(ServerLevel lv, TamableAnimal f, double x, double z, double most) { double t = f.getY() + f.getBbHeight(); for (double q = 0; q < most; q += 0.25) if (solid(lv, f.getX() + x, t + q + 0.02, f.getZ() + z)) return q; return -1; }
	private static void grab(TamableAnimal f, At a, int g, Direction d) {
		if (g == 1) { a.wall = d; } a.grip = g; a.fly = a.chase = false; a.charge = 0; a.leap = -1000; a.way = Vec3.ZERO; f.setNoGravity(true); Life.gesture(f, "stop", 0, -1);
		Life.at(f, "playsound minecraft:block.anvil.land neutral @a[distance=..24] ~ ~ ~ 0.6 0.7"); Life.at(f, "playsound minecraft:item.mace.smash_ground neutral @a[distance=..24] ~ ~ ~ 0.7 0.8"); say(f, a, "GRIP: CONFIRMED.", "WALLS ARE FLOORS THAT GAVE UP. I HAVE NOT.", "DO NOT LOOK DOWN. OR UP. IT DEPENDS.");
	}
	private static void let(TamableAnimal f, At a) { a.grip = 0; a.dive = false; f.setNoGravity(false); }
	private static void climb(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a, net.minecraft.world.entity.player.Input in, boolean press, int tier) {
		f.setNoGravity(true); double sp = (in.sprint() ? 0.32 : 0.18) + 0.03 * tier, fw = (in.forward() ? 1 : 0) - (in.backward() ? 1 : 0), sd = (in.left() ? 1 : 0) - (in.right() ? 1 : 0); Vec3 v;
		if (a.grip == 1) {
			Vec3 d = Vec3.atLowerCornerOf(a.wall.getUnitVec3i()), left = new Vec3(d.z, 0, -d.x); turnTo(f, a.wall.toYRot(), 40);
			if (press) { let(f, a); f.setDeltaMovement(d.scale(-0.7).add(0, 0.4, 0)); up(f, a, 0.4); a.way = d.scale(-0.7).add(0, 0.4, 0); return; }
			double gap = wall(lv, f, a.wall, 2.6 + Grip.wall(f)), hold = Grip.wall(f); if (gap < 0 && fw > 0 && further(lv, f, d)) gap = 1.2; if (gap < 0) { let(f, a); if (fw > 0) { a.mantle = 12; f.setDeltaMovement(d.scale(0.2).add(0, 0.5, 0)); } else up(f, a, 0); return; }
			boolean on = fw > 0 && further(lv, f, d);                                        // (6.5, the owner: "he keeps briefly jumping 1 block inclines and exiting wall climbing mode": a ledge with more wall behind it isn't the top)
			if (fw > 0 && !on && !solid(lv, f.getX() + d.x * (f.getBbWidth() * 0.5 + gap + 0.1), f.getY() + 1.5, f.getZ() + d.z * (f.getBbWidth() * 0.5 + gap + 0.1)) && !solid(lv, f.getX() + d.x * (f.getBbWidth() * 0.5 + gap + 0.1), f.getY() + 0.9, f.getZ() + d.z * (f.getBbWidth() * 0.5 + gap + 0.1))) { let(f, a); a.mantle = 12; f.setDeltaMovement(d.scale(0.2).add(0, 0.55, 0)); return; }       // (the top: over it)
			if (fw > 0 && ceiling(lv, f, Grip.ceil(f) + 0.2) >= 0) { a.grip = 2; return; }       // (and along the ceiling)
			if (fw < 0 && f.onGround()) { let(f, a); return; }
			v = d.scale(Math.clamp(gap - hold, -0.3, 0.5)).add(left.scale(sd * sp * 0.85)).add(0, fw * sp, 0);
		} else {
			if (press) { let(f, a); f.setDeltaMovement(0, -0.3, 0); up(f, a, -0.5); a.way = new Vec3(0, -0.45, 0); return; }
			double gap = ceiling(lv, f, 3.8 + Grip.ceil(f)), hold = Grip.ceil(f); if (gap < 0) { let(f, a); up(f, a, 0); return; } if (in.shift()) return; double r = f.getBbWidth() * 0.5 + 0.7; for (int i = 0; i < 8; i++) { double c = Math.PI / 4 * i, g2 = under(lv, f, Math.cos(c) * r, Math.sin(c) * r, gap); if (g2 >= 0) gap = Math.min(gap, Math.max(g2, hold * 0.35)); }          // (the owner: "I clip into blocks quite a bit as I walk on the ceiling": the lowest of it all round him, not only over his middle)
			if (fw != 0 || sd != 0) turnTo(f, p.getYRot(), 12); Vec3 q = Mounts.push(p, sp); v = new Vec3(q.x, Math.clamp(gap - hold, -0.3, 0.6), q.z);
		}
		f.setDeltaMovement(v); f.syncVelocity = true; f.needsSync = true;
	}

	// ================================================================ showing off
	private static final Set<String> LOVE = Set.of("emma", "allie", "axel", "zib", "donado", "gameboy", "steve", "kettle", "bender", "patch", "pearl", "ava");
	private static final String[] WHEE = { "AGAIN! Do it AGAIN!", "WOOOOOO!", "I can see my house! It's upside down!", "Faster! Can he go FASTER?!", "Best. Seat. EVER!" }, EEK = { "PUT ME DOWN PUT ME DOWN PUT ME DOWN!", "The ground is in the WRONG PLACE!", "I think I left my stomach back there.", "Never. Again. Never.", "I'm not looking. Tell me when it's over." }, DOGS = { "(ears flat, eyes huge, tongue out)", "(clings on with everything it has)" };
	/** 6.5, the owner: "oh boi. followrs need to react to dat action": aboard, or looking on. {what}: those who love it; those who don't */
	private static final Map<String, String[][]> OH = Map.of(
		"boat", new String[][] { { "Faster! FASTER! I've got spray in my EVERYTHING!", "We're a BOAT! Did you know that he could be a BOAT?!", "Woo! Do another turn! A splashy one!" }, { "I'd like to register a complaint with the captain.", "I'm wet. I was dry, and now I'm wet.", "Is anybody else looking at that rock? Somebody look at the rock." } },
		"sub", new String[][] { { "FISH! There's fish! They're looking at US!", "I can breathe! I'm breathing WATER! Is this what fish feel like?!", "It's so quiet down here. ...I like it. ...HELLO, FISH!" }, { "I'm holding my breath anyway. Just in case.", "It's very dark. It's very deep. Why are we going DEEPER?", "Something just touched my foot." } },
		"breach", new String[][] { { "WHOOOOOOA! OUT OF THE WATER! INTO THE SKY!", "HE'S A WHALE! HE'S A FLYING WHALE!", "AGAIN! From DEEPER!" }, { "NO NO NO NO n... we're flying. We're flying now. Fine.", "My stomach's still in the ocean!", "A warning! I would like ONE warning!" } },
		"guns", new String[][] { { "GET 'EM! The one on the left! THE LEFT!", "I want a turret! Can I have a turret?!", "BOOM! Did you SEE that one?!" }, { "MY EARS!", "Could he do that quieter?", "Remind me never to be a phantom." } });
	private static final Map<String, Integer> OHED = new HashMap<>();
	static void oh(ServerPlayer p, TamableAnimal f, At a, String what) {
		String id = p.getStringUUID() + what; if (Life.now < OHED.getOrDefault(id, 0)) return; OHED.put(id, Life.now + (what.equals("breach") ? 500 : 1800)); int i = 0; List<TamableAnimal> who = new ArrayList<>(a.riders); for (Life.S st : Life.crew(p)) if (st.f != f && !who.contains(st.f) && st.f.isAlive() && st.f.level() == f.level() && st.f.distanceTo(f) < 28) who.add(st.f);
		for (TamableAnimal q : who) { if (i++ > 2 || !(Life.STATES.get(q) instanceof Life.S st) || List.of("gem", "chaos").contains(st.r.key)) continue; boolean love = LOVE.contains(st.r.key), leo = st.r.key.equals("leo"), up = a.riders.contains(q); String[] l = st.r.animal() ? DOGS : leo ? new String[] { "Impressive. Hold on.", "Noted. Useful." } : OH.get(what)[love || !up ? 0 : 1]; String w = l[Rooms.rnd(l.length)]; Duo.later(10 + i * 26, () -> { if (!q.isAlive()) return; Life.face(q, st.r, love || !up ? "happy" : leo ? "serious" : "panic", 60); if (!up) Life.gesture(q, "cheer", 30, f.getId()); Life.sayText(st, w, Chatter.Kind.REACT); }); }
	}
	static void stunt(ServerPlayer p, TamableAnimal f, At a, String g) {
		if (Life.now < a.trick) return; a.trick = Life.now + 24; Life.gesture(f, g, g.equals("ax_loop") ? 30 : g.equals("ax_rollf") ? 24 : 20, -1); Life.at(f, "playsound minecraft:entity.breeze.wind_burst neutral @a[distance=..32] ~ ~ ~ 0.8 0.8"); Life.at(f, "playsound minecraft:item.elytra.flying neutral @a[distance=..16] ~ ~ ~ 0.3 1.8");
		int i = 0; for (TamableAnimal q : List.copyOf(a.riders)) if (Life.STATES.get(q) instanceof Life.S st) {
			boolean love = LOVE.contains(st.r.key), leo = st.r.key.equals("leo"); Duo.later(8 + i * 14, () -> { if (!q.isAlive()) return; Life.face(q, st.r, love ? "happy" : leo ? "serious" : "panic", 60); Life.particles(q, love ? "minecraft:note" : "minecraft:splash", 4); }); if (i++ == 0 || Life.chance(0.4)) { if (Life.now - st.flown < 500) continue; st.flown = Life.now; String[] l = st.r.animal() ? DOGS : leo ? new String[] { "Warn me next time.", "Noted. Not again." } : love ? WHEE : EEK; String w = l[Rooms.rnd(l.length)]; Duo.later(12 + i * 14, () -> { if (q.isAlive()) Life.sayText(st, w, Chatter.Kind.REACT); }); }
		}
	}

	// ================================================================ in the air
	/** up there, one way or another: nothing's to fetch it down */
	public static boolean aloft(Entity f) { At a = f instanceof TamableAnimal t ? ALL.get(t) : null; return a != null && (a.fly || a.chase || a.land || a.mind.sky || a.grip != 0); }
	private static void say(TamableAnimal f, At a, String... l) { if (Life.now - a.said < 900 && a.said > 0 || !(Life.STATES.get(f) instanceof Life.S st)) return; a.said = Life.now; Life.sayText(st, l[Rooms.rnd(l.length)], Chatter.Kind.ANSWER); }
	private static void up(TamableAnimal f, At a, double y) {
		a.leap = -1000; a.charge = 0; a.mantle = 0; a.fly = true; a.flew = Life.now; a.way = f.getDeltaMovement().multiply(1, 0, 1).add(0, y, 0); f.setNoGravity(true); f.setDeltaMovement(a.way); boom(f);
		say(f, a, "LEGS: STOWED. BOOSTERS: LIT.", "PERMISSION TO LEAVE THE GROUND: GRANTED, BY ME.", "GRAVITY HAS BEEN NOTIFIED.", "HOLD ON. THAT WAS A WARNING, AND ALSO ADVICE.");
	}
	static void boom(TamableAnimal f) { Life.at(f, "playsound minecraft:block.piston.extend neutral @a[distance=..24] ~ ~ ~ 1 0.5"); Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..32] ~ ~ ~ 1 0.5"); Life.at(f, "particle minecraft:campfire_cosy_smoke ~ ~0.2 ~ 1.1 0.1 1.1 0.03 14"); Life.at(f, "particle minecraft:cloud ~ ~0.2 ~ 1.0 0.1 1.0 0.12 24"); }
	private static void down(TamableAnimal f, At a) {
		a.fly = a.chase = a.land = false; a.hover = null; a.way = Vec3.ZERO; undeck(a); f.setNoGravity(false); f.resetFallDistance();
		Life.at(f, "playsound minecraft:block.anvil.land neutral @a[distance=..24] ~ ~ ~ 0.5 0.5"); Life.at(f, "particle minecraft:cloud ~ ~0.1 ~ 1.2 0.05 1.2 0.06 24");
	}
	private static double size(TamableAnimal f) { return Grip.mega(f) ? Grip.GROWN : Grip.fire(f) ? Grip.FIRED : f.entityTags().contains("bm.xjcz") ? 0.572 : 1; }
	private static void undeck(At a) { if (a.deck != null) { a.deck.discard(); a.deck = null; } }
	/** the follower whose back this is */
	static TamableAnimal deckOf(net.minecraft.world.entity.Interaction i) { for (var e : ALL.entrySet()) if (e.getValue().deck == i) return e.getKey(); return null; }
	private static void still(TamableAnimal f) { f.getNavigation().stop(); f.setNoGravity(true); f.resetFallDistance(); }

	/** nobody up: hanging there for you to stand on, coming down, or keeping up with you */
	private static void fly(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a, Life.S st) {
		Vec3 at = p.position(), v = a.was == null || a.was.distanceToSqr(at) > 100 ? Vec3.ZERO : at.subtract(a.was); a.was = at; double k = size(f);
		if (a.fly) {
			if (a.hover == null) {                                                               // (you've just got off, up here)
				a.hover = f.position(); a.yaw = f.getYRot(); a.off = 0; a.way = Vec3.ZERO; double top = 1.95 * k;
				var d = net.minecraft.world.entity.EntityTypes.INTERACTION.create(lv, net.minecraft.world.entity.EntitySpawnReason.TRIGGERED);
				if (d != null) { var n = new net.minecraft.nbt.CompoundTag(); n.putFloat("width", (float) (2.8 * k)); n.putFloat("height", 0.3f); d.load(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, lv.registryAccess(), n)); d.setPos(a.hover.x, a.hover.y + top - 0.3, a.hover.z); d.setCustomName(Component.literal("bm.deck")); d.addTag("bm.xjdeck"); if (lv.addFreshEntity(d)) a.deck = d; }
				if (p.level() == lv && p.distanceTo(f) < 6 && !p.isPassenger()) p.connection.teleport(a.hover.x, a.hover.y + top + 0.02, a.hover.z, p.getYRot(), p.getXRot());
				say(f, a, a.moored ? "FUNCTION: RAFT. MIND THE EDGE." : "HOLDING POSITION. STAND WHERE YOU LIKE.", "FUNCTION: BALCONY.", "I AM A FLOOR NOW. I HAVE NO COMPLAINTS.");
			}
			if (a.moored && Life.now % 200 == 5) Life.gesture(f, "ax_boat", 220, -1);
			still(f); f.setPos(a.hover.x, a.hover.y, a.hover.z); f.setDeltaMovement(Vec3.ZERO); f.setYRot(a.yaw); f.yBodyRot = a.yaw; f.setYHeadRot(a.yaw);
			double half = 1.4 * k + 0.35, top = a.hover.y + 1.95 * k; for (ServerPlayer q : lv.players()) if (Math.abs(q.getX() - a.hover.x) < half && Math.abs(q.getZ() - a.hover.z) < half && q.getY() > top - 0.4 && q.getY() < top + 4) q.connection.resetFlyingTicks();
			boolean on = p.level() == lv && Math.abs(at.x - a.hover.x) < half && Math.abs(at.z - a.hover.z) < half && at.y > top - 0.5 && at.y < top + 4;
			if (on) a.off = 0; else if (++a.off > 12) { a.fly = a.moored = false; a.hover = null; undeck(a); a.land = true; }
			return;
		}
		boolean stay = a.mind.busy() || f.isOrderedToSit() || f.getTarget() != null || Crew.post(f) != null || st.lying != 0 || p.level() != lv; double d = f.distanceTo(p); boolean winged = p.isFallFlying() || p.getAbilities().flying && v.length() > 0.25 || p.getVehicle() instanceof TamableAnimal c && c.entityTags().contains("bm.emcar");
		if (!a.chase && !stay && !p.isSpectator() && (winged && (d > 5 || !p.onGround()) || d > 15 && v.length() > 0.2 && lv.canSeeSky(f.blockPosition().above(2)))) { a.chase = true; a.land = false; a.flew = Life.now; a.near = 0; a.way = f.getDeltaMovement().add(0, 0.5, 0); boom(f); board(p, f, a); say(f, a, "YOU ARE LEAVING. I AM ALSO LEAVING.", "DISTANCE: UNACCEPTABLE. CORRECTING.", "FORMATION: TWO. CONFIRMED."); }
		if (a.chase) {
			still(f); Vec3 way = v.multiply(1, 0, 1).lengthSqr() > 0.01 ? v.multiply(1, 0, 1).normalize() : Vec3.directionFromRotation(0, p.getYRot());
			Vec3 to = at.add(way.scale(winged ? -3.5 : -4)).add(-way.z * 3.2 * k, winged ? -0.6 : 0.9, way.x * 3.2 * k), gap = to.subtract(f.position()); double far = gap.length();
			if (far > 70) { f.teleportTo(at.x - way.x * 14, at.y + 2, at.z - way.z * 14); a.way = v; }
			Vec3 want = v.add(gap.scale(far > 14 ? 0.16 : 0.10)); double most = Math.max(1.4, v.length() * 1.35 + 0.5); if (far > 14) most += 1.2; if (want.length() > most) want = want.normalize().scale(most);     // (behind: everything it's got)
			if (far > 14 && Life.now % 16 == 0) { Life.at(f, "playsound minecraft:entity.firework_rocket.launch neutral @a[distance=..48] ~ ~ ~ 1.2 0.6"); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.GUST, f.getX(), f.getY() + 0.8, f.getZ(), 1, 0, 0, 0, 0); }
			if (f.horizontalCollision) { want = new Vec3(want.x * 0.4, 0.9, want.z * 0.4); a.stuck++; } else a.stuck = Math.max(0, a.stuck - 1); if (a.stuck > 40) { a.stuck = 0; f.teleportTo(at.x - way.x * 5, at.y + 2, at.z - way.z * 5); }
			a.way = a.way.lerp(want, 0.3); f.setDeltaMovement(a.way); f.syncVelocity = true; f.needsSync = true; f.resetFallDistance();
			float yaw = a.way.horizontalDistance() > 0.15 ? (float) Math.toDegrees(Math.atan2(-a.way.x, a.way.z)) : p.getYRot(); float nx = net.minecraft.util.Mth.rotLerp(0.25f, f.getYRot(), yaw); f.setYRot(nx); f.yBodyRot = nx; f.setYHeadRot(nx);
			if (winged && far < 9 && v.length() > 0.7 && Life.now % 40 == 0 && Rooms.rnd(9) == 0) stunt(p, f, a, new String[] { "ax_rolll", "ax_rollr", "ax_loop" }[Rooms.rnd(3)]);
			a.near = !winged && v.length() < 0.35 && far < 9 || stay ? a.near + 1 : 0; if (a.near > (p.onGround() || stay ? 12 : 60)) { a.chase = false; a.land = true; }
			return;
		}
		if (a.land) {
			still(f); f.setDeltaMovement(a.way = a.way.multiply(0.8, 1, 0.8).lerp(new Vec3(0, -0.45, 0), 0.2)); if (f.onGround() || f.isInWater() || f.getY() < lv.getMinY()) down(f, a);
		}
	}

	// ---- who comes along: two at most, of a size to
	private static void board(ServerPlayer p, TamableAnimal f, At a) {
		a.riders.removeIf(q -> { if (q.isAlive() && q.getVehicle() == f) return false; seated(q, false); return true; });
		// 8.1l: followers ONLY mount Axiom when he activates flight to catch up (a.chase) OR the player mounted him to fly (p.getVehicle()==f && a.fly) — never during flying combat spins!
		if (a.mind.sky || a.land || (!a.chase && !(p.getVehicle() == f && a.fly))) return;
		if (a.riders.size() >= (Grip.mega(f) ? 7 : 2)) return; boolean mega = Grip.mega(f);
		for (Life.S o : Life.crew(p)) {
			if (a.riders.size() >= (mega ? 7 : 2)) return; if (o.f == f || o.f.isPassenger() || o.f.distanceTo(f) > 18 || Crew.post(o.f) != null) continue;
			boolean awake = o.lying == 0 && !o.f.isOrderedToSit() && o.f.getTarget() == null && !Trance.active(o.f) && !o.r.key.equals("axiom"), light = o.r.kind.equals("float") && !great(o.f);                    // (the owner: "the Gem of Creativity seems unable to mount Axiom in his base form"; "In Mega form, every follower can fit")
			if (!awake || !mega && (!Boats.fitsInBoat(o) && !light || Mounts.can(o.f))) continue;
			if (!o.f.startRiding(f, true, true)) continue; o.moveTo = null; seated(o.f, true); a.riders.add(o.f); Life.at(o.f, "playsound minecraft:entity.iron_golem.step neutral @a[distance=..14] ~ ~ ~ 0.7 1.3");
		}
		// (8.0e: allow the Shadow follower to mount Axiom as well)
		if (a.riders.size() < (mega ? 7 : 2)) {
			TamableAnimal sh = OwnShadow.body(p);
			if (sh != null && sh != f && !sh.isPassenger() && sh.distanceTo(f) <= 18 && !sh.isOrderedToSit() && sh.getTarget() == null && sh.startRiding(f, true, true)) {
				seated(sh, true); a.riders.add(sh); Life.at(sh, "playsound minecraft:entity.iron_golem.step neutral @a[distance=..14] ~ ~ ~ 0.7 1.3");
			}
		}
	}
	private static void seated(TamableAnimal q, boolean on) { if (q.isRemoved()) return; q.setOrderedToSit(on); q.setInSittingPose(on); q.getNavigation().stop(); }
	private static void off(TamableAnimal f, At a) {
		int i = 0; ServerLevel lv = f.level() instanceof ServerLevel s ? s : null;
		for (TamableAnimal q : List.copyOf(a.riders)) {
			seated(q, false);
			if (q.getVehicle() == f) {
				double px = q.getX(), py = Math.max(q.getY(), f.getY()), pz = q.getZ();
				q.stopRiding();
				if (lv != null && f.getY() < lv.getMinY() - 16) {
					placeSafely(lv, q, px, py, pz, f.getOwner() instanceof ServerPlayer own ? own : null);
				} else {
					double r = Math.toRadians(f.getYRot()), sd = i++ == 0 ? -1.9 : 1.9;
					Vec3 to = new Vec3(f.getX() + Math.cos(r) * sd, f.getY() + 0.1, f.getZ() + Math.sin(r) * sd);
					q.setPos(q.level().noCollision(q, q.getBoundingBox().move(to.subtract(q.position()))) ? to : f.position().add(0, 0.1, 0));
					q.resetFallDistance();
				}
			}
		}
		a.riders.clear();
	}
	private static void placeSafely(ServerLevel lv, Entity r, double px, double py, double pz, ServerPlayer fallbackOwner) {
		if (py < lv.getMinY()) {
			if (fallbackOwner != null && fallbackOwner.level() == lv && fallbackOwner.isAlive()) {
				px = fallbackOwner.getX(); py = fallbackOwner.getY(); pz = fallbackOwner.getZ();
			} else py = lv.getMinY() + 1;
		}
		BlockPos b = BlockPos.containing(px, py + 0.5, pz);
		for (int i = 0; i < 400 && b.getY() > lv.getMinY() && lv.getBlockState(b.below()).getCollisionShape(lv, b.below()).isEmpty() && lv.getFluidState(b.below()).isEmpty(); i++) b = b.below();
		double to = b.getY() <= lv.getMinY() ? py : b.getY();
		if (b.getY() <= lv.getMinY() && r instanceof TamableAnimal t) {
			if (fallbackOwner != null && fallbackOwner.level() == lv && fallbackOwner.isAlive()) {
				px = fallbackOwner.getX(); to = fallbackOwner.getY(); pz = fallbackOwner.getZ();
			} else {
				t.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.SLOW_FALLING, 120, 0, true, false));
			}
		}
		if (r instanceof ServerPlayer p) p.connection.teleport(px, to, pz, p.getYRot(), p.getXRot());
		else r.setPos(px, to, pz);
		r.resetFallDistance(); r.setDeltaMovement(0, 0, 0);
	}
	/** 8.1i: safely dismount every riding follower and player before a host goes home (so p308/dismiss's `on passengers run kill` or void-tp can never kill mounted followers) */
	public static void ejectRiders(TamableAnimal f) {
		if (f == null || !(f.level() instanceof ServerLevel lv)) return;
		At a = ALL.get(f);
		List<Entity> riders = new ArrayList<>(f.getPassengers());
		if (a != null) {
			undeck(a);
			for (TamableAnimal q : a.riders) if (!riders.contains(q)) riders.add(q);
			a.riders.clear();
		}
		if (riders.isEmpty()) return;
		ServerPlayer hostOwner = f.getOwner() instanceof ServerPlayer own ? own : null;
		int idx = 0;
		for (Entity r : riders) {
			if (r.isRemoved() || (!(r instanceof ServerPlayer) && !(r instanceof TamableAnimal))) continue;
			double px = r.getX(), py = Math.max(r.getY(), f.getY()), pz = r.getZ();
			if (r.getVehicle() == f) r.stopRiding();
			if (r instanceof TamableAnimal t) {
				seated(t, false);
				double yaw = Math.toRadians(f.getYRot());
				double sd = idx == 0 ? -1.4 : idx == 1 ? 1.4 : (idx - 1) * 0.9;
				idx++;
				double tx = f.getX() + Math.cos(yaw) * sd, tz = f.getZ() + Math.sin(yaw) * sd;
				if (!lv.noCollision(t, t.getBoundingBox().move(tx - t.getX(), py - t.getY(), tz - t.getZ()))) { tx = px; tz = pz; }
				ServerPlayer own = t.getOwner() instanceof ServerPlayer o ? o : hostOwner;
				placeSafely(lv, t, tx, py, tz, own);
			} else {
				placeSafely(lv, r, px, py, pz, hostOwner);
			}
		}
	}
	/** its legs and its shard, for the air (jet_art.py's), or its own */
	private static void shape(TamableAnimal f, boolean jets, boolean flat, String drill) {
		var b = net.blackmarket.companion.body.Bodies.of(f); if (b == null) return; String coat = null; for (var d : b.parts) if (d instanceof Display.ItemDisplay i && i.getItemStack().get(DataComponents.ITEM_MODEL) instanceof Identifier q && Classic.plain(q.getPath()).matches("(q[mxw]|qwo)_body.*")) coat = Classic.plain(q.getPath()).replaceFirst("^(q[mxw]|qwo)_body", "");        // (6.5: a tool's in whatever paint he is)
		for (var d : b.parts) {
			if (!(d instanceof Display.ItemDisplay)) continue; var sl = d.getSlot(0); ItemStack it = sl == null ? null : sl.get(); Identifier m = it == null ? null : it.get(DataComponents.ITEM_MODEL); if (m == null || !m.getNamespace().equals("bm")) continue; String p0 = Classic.plain(m.getPath()), p = p0.replaceFirst("^(qw|qwo)_j", "qj_").replaceFirst("^(q[xw]|qwo)_", "qm_"), to = p;
			if (p.startsWith("qm_shin") || p.startsWith("qj_shin")) to = (jets ? "qj" : "qm") + p.substring(2); else if (p.startsWith("qm_core") || p.startsWith("qj_core")) to = (flat ? "qj" : "qm") + p.substring(2);
			else if (p.startsWith("qm_orbs") || p.startsWith("qj_drill")) { String sk = p.replaceFirst("^(qm_orbs|qj_drill_[a-z]+)", ""); if (coat != null && Seat.has("qj_drill_boat" + coat)) sk = coat; to = drill.isEmpty() ? "qm_orbs" + sk : "qj_drill_" + drill + sk; }
			else if (p.startsWith("qm_pulse") || p.startsWith("qj_screw")) { String sk = p.replaceFirst("^(qm_pulse|qj_screw)", ""); if (coat != null && Seat.has("qj_screw" + coat)) sk = coat; to = (drill.equals("boat") ? "qj_screw" : "qm_pulse") + sk; }          // (8.0b: the propeller, turning by itself)
			if (!to.equals(p)) { ItemStack c = it.copy(); c.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", to)); sl.set(c); }
		}
	}
	/** (Glue.beforeSend) 6.3, the owner: "Give Axiom a rusted "Autumn" skin that is unlocked by default": the pack's put its own plating on it; with none chosen, it's in its rust till it's been to the kingdom, and whichever you like after. At home as well */
	public static void each(ServerLevel lv) {
		for (Life.S st : Life.STATES.values()) {
			if (!st.r.key.equals("axiom") || st.f.level() != lv || st.f.isRemoved()) continue; var b = net.blackmarket.companion.body.Bodies.of(st.f); if (b == null) continue; load(); String o = Footwear.who(st); Kept k = o == null ? null : data.get(o); boolean blue = k != null && "blue".equals(k.paint); String coat = k != null && ("dread".equals(k.paint) || "vorn".equals(k.paint) || "holy".equals(k.paint) || "eth".equals(k.paint) || "wf".equals(k.paint)) ? "_" + k.paint : "_rust"; boolean bare = k != null && k.paint != null && !k.paint.equals("plate"); boolean mega = Grip.mega(st.f), fire = !mega && Grip.fire(st.f);
			// Read Axiom's active plating/shiny score (bm.cosxj: 1..6 plating, 7 shiny) so toggling Wraithfire never loses Shiny and falls back to Autumn!
			int cos = 0;
			ServerPlayer owner = st.owner;
			if (owner == null && o != null) try { owner = lv.getServer().getPlayerList().getPlayer(UUID.fromString(o)); } catch (Exception ignored) {}
			if (owner != null) cos = ChaosGem.score(lv.getServer(), owner, "bm.cosxj");
			for (var d : b.parts) {
				if (!(d instanceof Display.ItemDisplay q)) continue; var sl = q.getSlot(0); ItemStack it = sl == null ? null : sl.get(); Identifier m = it == null ? null : it.get(DataComponents.ITEM_MODEL); if (m == null || !m.getNamespace().equals("bm")) continue; String p = Classic.plain(m.getPath()); if (!p.startsWith("qm_") && !p.startsWith("qj_") && !p.startsWith("qx_") && !p.startsWith("qw_") && !p.startsWith("qwo_")) continue; String b0 = p.replaceFirst("^(qw|qwo)_j", "qj_").replaceFirst("^(q[xw]|qwo)_", "qm_"); if (mega && b0.startsWith("qj_core")) b0 = "qm_core" + b0.substring(7);
				if (!bare) {
					b0 = b0.replaceFirst("_(rust|dread|vorn|holy|eth|wf)(_c\\d)$", "$2");
					if (cos >= 1 && cos <= 7 && !b0.matches(".*_c\\d$")) {
						String stripped = b0.replaceFirst("_(rust|dread|vorn|holy|eth|wf)$", "");
						if (Seat.has(stripped + "_c" + cos)) b0 = stripped + "_c" + cos;
					}
				}
				if (bare) b0 = b0.replaceFirst("_c\\d$", ""); String to = b0.matches(".*_c\\d$") ? b0 : blue ? b0.replaceFirst("_(rust|dread|vorn|holy|eth|wf)$", "") : b0.replaceFirst("_(rust|dread|vorn|holy|eth|wf)$", "") + coat; if (mega && to.startsWith("qm_") && Seat.has("qx_" + to.substring(3))) to = "qx_" + to.substring(3);
				if (fire) {
					// 8.0j/8.1e: New blocky speed Wraithfire model supports ALL 14 skins (including Shiny _c7, Holy _holy, Ethereal _eth, Wraithfire _wf).
					String skinPart = to.substring(3);
					String baseNoSkin = skinPart.replaceFirst("_c\\d$", "").replaceFirst("_(rust|dread|vorn|holy|eth|wf)$", "");
					if (wfNewModel) {
						if (to.startsWith("qm_")) {
							if (Seat.has("qw_" + skinPart)) to = "qw_" + skinPart;
							else if (Seat.has("qw_" + baseNoSkin)) to = "qw_" + baseNoSkin;
						} else if (to.startsWith("qj_")) {
							if (Seat.has("qw_j" + skinPart)) to = "qw_j" + skinPart;
							else if (Seat.has("qw_j" + baseNoSkin)) to = "qw_j" + baseNoSkin;
						}
					} else {
						if (to.startsWith("qm_")) {
							if (Seat.has("qwo_" + baseNoSkin)) to = "qwo_" + baseNoSkin;
							else if (Seat.has("qw_" + baseNoSkin)) to = "qw_" + baseNoSkin;
						} else if (to.startsWith("qj_")) {
							if (Seat.has("qwo_j" + baseNoSkin)) to = "qwo_j" + baseNoSkin;
							else if (Seat.has("qw_j" + baseNoSkin)) to = "qw_j" + baseNoSkin;
						}
					}
				}
				if (!to.equals(p) && Seat.has(to)) { ItemStack c = it.copy(); c.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", to)); sl.set(c); }
			}
		}
	}

	// ================================================================ through a wall
	private static void dig(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		Direction d = Direction.fromYRot(p.getYRot()), side = d.getClockWise(); float pitch = p.getXRot(); BlockPos o = BlockPos.containing(f.getX(), f.getY() + 0.1, f.getZ()); int n = 0; boolean big = size(f) > 0.9; Vec3 at = null;
		String way = pitch > 50 ? "down" : pitch < -50 ? "up" : "side"; double nose = way.equals("side") ? f.getBbWidth() * 0.5 : 0;
		if (way.equals("side")) { int low = pitch > 35 ? -1 : pitch < -35 ? 1 : 0; for (int deep = 1; deep <= 2 && n == 0; deep++) for (int w = -1; w <= 1; w++) for (int h = low; h < low + (big ? 4 : 3); h++) { BlockPos b = o.relative(d, deep).relative(side, w).above(h); if (breaks(p, lv, b)) { n++; at = Vec3.atCenterOf(o.relative(d, deep).above(1)); } } }       // (and room over your head)
		else for (int k = way.equals("down") ? 0 : 1; k <= (way.equals("down") ? 2 : big ? 6 : 5) && n == 0; k++) for (int x = -1; x <= 1; x++) for (int z = -1; z <= 1; z++) { BlockPos b = o.offset(x, way.equals("down") ? -k : k, z); if (breaks(p, lv, b)) { n++; at = Vec3.atCenterOf(o.offset(0, way.equals("down") ? -k : k, 0)); } }
		if (n == 0) { a.dug = Life.now + 1; return; }
		a.dug = Life.now + (way.equals("side") ? 6 : 4); a.drill = way; a.drillTill = Life.now + 14;
		lv.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, at.x, at.y, at.z, 10, 0.7, 0.7, 0.7, 0.3); lv.sendParticles(net.minecraft.core.particles.ParticleTypes.SMOKE, at.x, at.y, at.z, 6, 0.5, 0.5, 0.5, 0.02);
		Life.at(f, "playsound minecraft:block.grindstone.use neutral @a[distance=..20] ~ ~ ~ 0.6 " + (way.equals("down") ? "0.6" : "0.8"));
	}
	private static boolean breaks(ServerPlayer p, ServerLevel lv, BlockPos b) {
		BlockState s = lv.getBlockState(b); float hard = s.getDestroySpeed(lv, b);
		if (s.isAir() || !s.getFluidState().isEmpty() || hard < 0 || hard > 50 || s.hasBlockEntity() || s.getCollisionShape(lv, b).isEmpty() && hard == 0 || !p.mayBuild() || !p.mayInteract(lv, b)) return false;
		if (!PlayerBlockBreakEvents.BEFORE.invoker().beforeBlockBreak(lv, p, b, s, null)) return false;
		List<ItemStack> drops = Block.getDrops(s, lv, b, null, p, new ItemStack(Items.NETHERITE_PICKAXE)); lv.destroyBlock(b, false, p);
		if (!p.isCreative()) for (ItemStack it : drops) { ItemStack left = wants(p, it) ? bin(p).addItem(it) : it; if (!left.isEmpty()) Block.popResource(lv, b, left); }
		return true;
	}

	// ================================================================ the bin
	private static final Set<String> STONE = Set.of("cobblestone", "stone", "cobbled_deepslate", "deepslate", "granite", "diorite", "andesite", "tuff", "calcite", "smooth_basalt", "basalt", "blackstone", "netherrack", "end_stone", "dripstone_block", "gravel", "sandstone", "red_sandstone", "cinnabar", "sulfur", "potent_sulfur");
	private static final Set<String> GEMS = Set.of("coal", "charcoal", "redstone", "lapis_lazuli", "emerald", "diamond", "amethyst_shard", "quartz", "netherite_scrap", "ancient_debris", "echo_shard", "prismarine_shard", "prismarine_crystals", "glowstone_dust", "flint", "resin_clump");
	private static boolean wants(ServerPlayer p, ItemStack it) {
		int t = of(p).take; if (t == 0 || it.isEmpty() || ChaosGem.bmId(it) != null || it.has(DataComponents.CUSTOM_NAME)) return false;
		String id = BuiltInRegistries.ITEM.getKey(it.getItem()).getPath();
		return GEMS.contains(id) || id.startsWith("raw_") || id.endsWith("_ore") || id.endsWith("_ingot") || id.endsWith("_nugget") || t == 2 && STONE.contains(id);
	}
	private static void take(ServerPlayer p, TamableAnimal f, ServerLevel lv, At a) {
		if (of(p).take == 0) return;
		boolean any = false;
		for (ItemEntity e : lv.getEntitiesOfClass(ItemEntity.class, f.getBoundingBox().inflate(7, 4, 7), x -> x.isAlive() && !x.hasPickUpDelay() && wants(p, x.getItem()))) {
			SimpleContainer c = bin(p); if (!c.canAddItem(e.getItem())) { if (!a.full) { a.full = true; p.sendOverlayMessage(Component.literal("Axiom's bin is full.").withColor(0xFFB060)); } continue; }
			Vec3 to = f.position().add(0, 0.9, 0).subtract(e.position());
			if (to.length() > 1.7) { e.setDeltaMovement(to.normalize().scale(0.45).add(0, 0.04, 0)); e.syncVelocity = true; continue; }
			ItemStack left = c.addItem(e.getItem()); any = true; a.full = false; if (left.isEmpty()) e.discard(); else e.setItem(left);
		}
		if (any) Life.at(f, "playsound minecraft:entity.item.pickup neutral @a[distance=..10] ~ ~ ~ 0.25 0.7");
	}

	// ================================================================ what the ores taught it (AxiomFight: how)
	static List<String> known(ServerPlayer p) { return List.copyOf(of(p).learned); }
	static int color(String ore) { return ORES.get(ore).col(); }
	/** its eyes, in an ore's color ("": its own again): the head's model, whatever plating it has on */
	static void eyes(TamableAnimal f, String ore) {
		Display.ItemDisplay h = Seat.part(f, "head"); if (h == null) return;
		ItemStack it = h.getSlot(0).get(); Identifier m = it.get(DataComponents.ITEM_MODEL); if (m == null || !Classic.plain(m.getPath()).matches("(q[mxw]|qwo)_head.*")) return; String h0 = Classic.plain(m.getPath()).replaceFirst("^(q[xw]|qwo)_", "qm_");
		String to = h0.replaceFirst("^qm_head(_x[a-z]+)?", ore.isEmpty() ? "qm_head" : "qm_head_x" + ore); if (to.equals(h0)) return;
		ItemStack c = it.copy(); c.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", to)); h.getSlot(0).set(c);
	}

	// ================================================================ its page
	private static ActionButton b(String t, int col, String tip, int n) { return Hearts.btn(Component.literal(t).withColor(col), tip, CODE + n, 200); }
	static ActionButton front() { return b("Axiom's works", 0x8AD4F8, "Riding, digging, the storage bin and its ore attacks.", 0); }
	/** 8.0d, the owner: "Axiom cannot return the ethereal or wraithfire gem once he has it. I can't switch him back": it was two menus down */
	static ActionButton forms() { return b("Form, gem & heart", 0xE8B0FF, "Switch between usual, Mega and Wraithfire, or take the gem or the heart back.", 6); }
	private static TamableAnimal out(ServerPlayer p) { for (Life.S s : Life.crew(p)) if (s.r.key.equals("axiom")) return s.f; return null; }
	/** 8.0: which he is */
	private static void forms(ServerPlayer p) {
		Kept k = of(p); var g = new net.blackmarket.companion.ui.Page("Axiom's Forms", 0xE8B0FF); boolean can = tier(p) >= 3; g.text(can ? "One form at a time. Both need Companion size off to be seen at their best." : "Axiom needs Queen Ava's third honor first.", 0xC8C8C8);
		if (can) { boolean m = k.mega && k.gem != null, w = k.blaze && k.heart != null; g.button("Usual: " + (m || w ? "Off" : "On"), m || w ? 0xB0B0B0 : 0x7AFF7A, "Click for Axiom as he usually is.", q -> { k.mega = k.blaze = false; dirty = true; forms(q); });
			g.button(k.gem == null ? "Mega Axiom: Needs a gem" : "Mega Axiom: " + (m ? "On" : "Off"), k.gem == null ? 0xE8B0FF : m ? 0x7AFF7A : 0xB0B0B0, k.gem == null ? "Right-click Axiom with an Ethereal Gem." : "Bigger, with rocket launchers, jaws and room for everyone, giants too. Click to turn it " + (m ? "off." : "on."), q -> { if (k.gem != null) { k.mega = !m; if (k.mega) k.blaze = false; dirty = true; } forms(q); });
			g.button(k.heart == null ? "Wraithfire Engine: Needs a heart" : "Wraithfire Engine: " + (w ? "On" : "Off"), k.heart == null ? 0x5AD0FF : w ? 0x7AFF7A : 0xB0B0B0, k.heart == null ? "Right-click Axiom with a Wraithfire Heart." : "A huge laser (F while riding; it goes where you look), and heat that mends you all or makes him hit harder. Click to turn it " + (w ? "off." : "on."), q -> { if (k.heart != null) { k.blaze = !w; if (k.blaze) k.mega = false; dirty = true; } forms(q); });
			if (k.gem != null) g.button("Take back the gem", 0xFFD098, "Take the Ethereal Gem out of Axiom.", q -> { com.google.gson.JsonElement was = k.gem; k.gem = null; k.mega = false; back(q, was); forms(q); }); if (k.heart != null) g.button("Take out the heart", 0xFFD098, "Take the Wraithfire Heart out of Axiom.", q -> { com.google.gson.JsonElement was = k.heart; k.heart = null; k.blaze = false; back(q, was); forms(q); }); }
		g.button("← Axiom's works", 0xFFD098, "Go back.", Axiom::page); g.show(p, 1);
	}
	private static void back(ServerPlayer p, com.google.gson.JsonElement was) { SimpleContainer g = new SimpleContainer(1); Bags.read(Life.server, was, g); ItemStack it = g.getItem(0); dirty = true; save(); if (!it.isEmpty() && !p.getInventory().add(it)) Block.popResource(p.level(), p.blockPosition(), it); }
	static void page(ServerPlayer p) {
		Kept k = of(p); TamableAnimal f = out(p); List<ActionButton> a = new ArrayList<>(); int in = 0; for (int i = 0; i < 54; i++) if (!bin(p).getItem(i).isEmpty()) in++;
		if (f != null) a.add(b(p.getVehicle() == f ? "Get off" : "Ride", 0x8AD4F8, "Or sneak + left-click it. Hold jump and let go to leap where you look. Jump in the air to fly. Double-tap: jump to slam down (keep holding jump to brake and land softly; or grab a wall or ceiling), left or right to roll, back to loop. Left-click attacks. Swap hands (F) is the Skyfire. Get off in the air and it hovers.", 1));
		a.add(b("Storage bin: " + in + "/54", 0xFFE08A, "Open Axiom's storage. It keeps this even while it's away.", 2));
		a.add(b("Digging: " + (k.dig ? "On" : "Off"), k.dig ? 0x7AFF7A : 0xB0B0B0, "While you ride, Axiom drills a 3x3 path wherever you walk or fly. Look straight down and he digs down by himself. B goes through his tools as you ride: the drill, and with all three of Ava's honors a leveler (a flat road through anything) and a pump (hold right-click: water and lava). It won't break chests, protected places or unbreakable blocks. Click to turn it " + (k.dig ? "off." : "on."), 3));
		a.add(b("Skins", 0x4A92E0, "Blue Steel, Rusted Autumn, Ethereal, Wraithfire, Dread, Vorn, Holy and plating colors.", 5));
		String form = tier(p) < 3 ? "Locked" : k.mega && k.gem != null ? "Mega Axiom" : k.blaze && k.heart != null ? "Wraithfire Engine" : "Usual"; a.add(b("Form: " + form, tier(p) < 3 ? 0x808080 : 0xE8B0FF, tier(p) < 3 ? "Raise Axiom to Queen Ava's third honor, then give him an Ethereal Gem or a Wraithfire Heart." : "Mega Axiom, or the Wraithfire Engine. One at a time.", 6));
		if (k.bottles > 0 || k.gem != null) a.add(b("Experience bottles: " + k.bottles, 0xC8FF7A, k.bottles > 0 ? "Click to take " + Math.min(16, k.bottles) + "." : "Mega Axiom makes these from weakened monsters he eats.", 8));
		if (DRUNK.get(p.getUUID()) instanceof Drunk dr && !dr.was.isEmpty()) a.add(b("Undo the pump: " + String.format("%,d", dr.was.size()), 0x6AC8F8, "Puts back the water and lava he last drank, wherever the space is still empty.", 9));
		a.add(b("Collects: " + (k.take == 0 ? "Nothing" : k.take == 1 ? "Ores and metals" : "Ores, metals and stone"), 0xB8E0A0, "What Axiom pulls into its bin from the ground nearby. Click to change.", 4));
		StringBuilder t = new StringBuilder("Right-click Axiom with an ore, ingot or mineral to teach it a new attack. (" + k.learned.size() + " of " + ORES.size() + ")\n"); for (var o : ORES.entrySet()) t.append("\n").append(k.learned.contains(o.getKey()) ? "✔ " + o.getValue().name() + " - " + o.getValue().tells() : "✖ " + o.getValue().name());
		p.openDialog(Holder.direct(new MultiActionDialog(new CommonDialogData(Component.literal("Axiom's works").withColor(0x4A92E0), Optional.empty(), true, false, DialogAction.CLOSE, List.of(new PlainMessage(Component.literal(t.toString()).withColor(0xD8D8D8), 320)), List.of()), a,
			Optional.of(new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty())), 2)));
	}
	static boolean action(ServerPlayer p, int c) {
		if (c < CODE || c > LAST) return false;
		Kept k = of(p); TamableAnimal f = out(p);
		if (f == null && c != CODE + 2 && c != CODE && c != CODE + 4 && c < CODE + 5) { p.sendOverlayMessage(Component.literal("Call Axiom first.").withColor(0x8AD4F8)); return true; }
		switch (c - CODE) {
			case 1 -> { ride(p, f); return true; }
			case 2 -> { p.openMenu(new SimpleMenuProvider((id, inv, q) -> ChestMenu.sixRows(id, inv, bin(p)), Component.literal("Axiom's Bin"))); return true; }
			case 3 -> tool(k, k.dig ? 0 : 1);
			case 9 -> pour(p);
			case 6 -> { forms(p); return true; }
			case 7 -> { if (k.gem != null) { SimpleContainer g = new SimpleContainer(1); Bags.read(Life.server, k.gem, g); ItemStack it = g.getItem(0); k.gem = null; k.mega = false; dirty = true; save(); if (!it.isEmpty() && !p.getInventory().add(it)) Block.popResource(p.level(), p.blockPosition(), it); } }
			case 8 -> { int n = Math.min(16, k.bottles); if (n > 0) { k.bottles -= n; dirty = true; ItemStack it = new ItemStack(Items.EXPERIENCE_BOTTLE, n); if (!p.getInventory().add(it)) Block.popResource(p.level(), p.blockPosition(), it); } }
			case 5 -> { wardrobe(p); return true; }
			case 4 -> { k.take = (k.take + 1) % 3; dirty = true; }
			default -> {}
		}
		page(p); return true;
	}
}
