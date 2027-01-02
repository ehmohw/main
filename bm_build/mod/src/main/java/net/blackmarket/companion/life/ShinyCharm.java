package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.ui.Dex;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 8.3k: SHINY CHARM & RARE SHINY OVERWORLD MOBS.
 * Replaces the retired 1-in-100 on-summon shiny roll cleanly without taking away any previously unlocked shinies:
 *  - Rare Overworld Shiny Mob Variant (1-in-500 natural hostile mob spawns): visible white sparkles + crisp audio cue,
 *    guaranteed to drop a Shiny Charm on defeat.
 *  - Rare Heist completion drop (odds improve with heist tier and consecutive heists completed in a row).
 *  - Rare Elite Vorn / Dread Shadow drop (~1 in 75 base; Apex Dread Shadows ~1 in 50 base, improving with duel combo
 *    so 5 Dread/Elite Vorn wins in a row reaches ~1 in 35 for Apex).
 *  - Right-click any owned follower with a Shiny Charm to permanently unlock & equip their Shiny costume (cannot be
 *    used twice on the same follower) + triggers Canon-aware Shiny chatter!
 */
public final class ShinyCharm {
	private ShinyCharm() {}

	public static final String ITEM_ID = "shiny_charm";
	public static final String MOB_TAG = "bm.shiny_mob";
	private static final String CHK_TAG = "bm.shchk";
	private static final DustParticleOptions WHITE_SPARKLE = new DustParticleOptions(0xFFFFFF, 1.15f);
	private static final DustParticleOptions PRISM_GOLD    = new DustParticleOptions(0xFFF4B8, 1.0f);

	private static final Set<Mob> ACTIVE_SHINIES = Collections.newSetFromMap(new WeakHashMap<>());
	private static final Map<UUID, Integer> LAST_SHINY_BANTER = new HashMap<>();

	/** Create `count` Shiny Charm items. */
	public static ItemStack make(int count) {
		ItemStack it = new ItemStack(Items.PAPER, Math.max(1, count));
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", ITEM_ID));
		it.set(DataComponents.CUSTOM_NAME, Component.literal("\u2726 Shiny Charm").withStyle(s -> s.withColor(0xFFF090).withBold(true).withItalic(false)));
		it.set(DataComponents.MAX_STACK_SIZE, 16);
		it.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		it.set(DataComponents.LORE, new ItemLore(List.of(
			Component.literal("A prism of starlight that wakes a follower's hidden palette.").withStyle(s -> s.withColor(0xE8E0F4).withItalic(true)),
			Component.literal("Right-click one of your followers to unlock their Shiny costume.").withStyle(s -> s.withColor(0xB8E0FF).withItalic(false)),
			Component.literal("Cannot be used twice on the same follower.").withStyle(s -> s.withColor(0x9A9A9A).withItalic(false))
		)));
		CompoundTag t = new CompoundTag();
		t.putString("bm", ITEM_ID);
		it.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		return it;
	}

	public static boolean is(ItemStack st) {
		return st != null && !st.isEmpty() && ITEM_ID.equals(ChaosGem.bmId(st));
	}

	public static void init() {
		// 1. 1-in-500 natural Overworld hostile mob -> Shiny Variant!
		ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> {
			if (!(e instanceof Mob m) || !(e instanceof Enemy) || lv.dimension() != Level.OVERWORLD) return;
			if (m.entityTags().contains(MOB_TAG)) {
				ACTIVE_SHINIES.add(m);
				return;
			}
			if (m.entityTags().contains(CHK_TAG)) return;
			m.addTag(CHK_TAG);
			if (isSpecialOrExcluded(m)) return;
			if (ThreadLocalRandom.current().nextInt(500) != 0) return;

			m.addTag(MOB_TAG);
			m.setPersistenceRequired();
			if (!m.hasCustomName()) {
				m.setCustomName(Component.literal("\u2726 Shiny " + m.getType().getDescription().getString()).withStyle(s -> s.withColor(0xFFF6D0).withBold(true)));
				m.setCustomNameVisible(true);
			}
			ACTIVE_SHINIES.add(m);

			// Sparkle burst + crisp audio cue to nearby players within 48 blocks
			Vec3 at = m.position();
			lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y + m.getBbHeight() * 0.6, at.z, 26, 0.5, 0.6, 0.5, 0.08);
			for (ServerPlayer p : lv.players()) {
				if (p.isSpectator() || p.distanceToSqr(at.x, at.y, at.z) > 48 * 48) continue;
				lv.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.AMBIENT, 0.9f, 1.55f);
				lv.playSound(null, p.blockPosition(), SoundEvents.EXPERIENCE_ORB_PICKUP, SoundSource.AMBIENT, 0.6f, 1.85f);
				p.sendOverlayMessage(Component.literal("\u2726 A gleaming Shiny creature appeared nearby!").withStyle(s -> s.withColor(0xFFF4B8).withBold(true)));
			}
		});

		// 2. Guaranteed Shiny Charm drop when a Shiny Overworld Mob is defeated
		ServerLivingEntityEvents.AFTER_DEATH.register((e, src) -> {
			if (!(e instanceof Mob m) || !m.entityTags().contains(MOB_TAG) || !(m.level() instanceof ServerLevel lv)) return;
			ACTIVE_SHINIES.remove(m);
			Vec3 at = m.position();
			ItemEntity drop = new ItemEntity(lv, at.x, at.y + 0.5, at.z, make(1));
			lv.addFreshEntity(drop);
			lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.8, at.z, 36, 0.6, 0.7, 0.6, 0.1);
			lv.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 0.9, at.z, 18, 0.4, 0.5, 0.4, 0.08);
			lv.playSound(null, m.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.7f);
			if (src.getEntity() instanceof ServerPlayer p) {
				p.sendSystemMessage(Component.literal("\u2726 Shiny creature defeated! Dropped a Shiny Charm!").withStyle(s -> s.withColor(0xFFF090).withBold(true)));
			}
		});

		// 3. Right-click an owned follower with a Shiny Charm to unlock their Shiny costume
		UseEntityCallback.EVENT.register((player, world, hand, target, hit) -> {
			if (world.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p)) return InteractionResult.PASS;
			ItemStack held = p.getItemInHand(hand);
			if (!is(held)) return InteractionResult.PASS;
			if (!(target instanceof TamableAnimal f) || !f.isAlive()) return InteractionResult.PASS;
			Crew.Info info = Crew.info(f);
			if (info == null) return InteractionResult.PASS;
			if (f.getOwner() != p) {
				p.sendOverlayMessage(Component.literal("You can only use a Shiny Charm on your own followers.").withColor(0xFF9A8A));
				return InteractionResult.SUCCESS;
			}
			String key = info.key();
			MinecraftServer s = p.level().getServer();
			if (s == null) return InteractionResult.PASS;

			if (!supportsShiny(key)) {
				p.sendOverlayMessage(Component.literal(info.name() + " doesn't have a Shiny costume.").withColor(0xC8B8A0));
				return InteractionResult.SUCCESS;
			}
			if (Dex.hasShiny(s, p, key)) {
				p.sendOverlayMessage(Component.literal("\u2726 " + info.name() + " already has their Shiny costume unlocked!").withColor(0xFFE08A));
				return InteractionResult.SUCCESS;
			}

			if (!applyShinyUnlock(s, p, f, key, info.name(), info.color())) {
				p.sendOverlayMessage(Component.literal("Couldn't unlock Shiny for " + info.name() + " right now.").withColor(0xFF9A8A));
				return InteractionResult.SUCCESS;
			}

			if (!p.isCreative()) held.shrink(1);
			// Award advancements (per-follower shiny + universal shiny charm use)
			awardAdv(s, p, "bm", "story/shiny_" + key);
			awardAdv(s, p, "bmcompanion", "shiny_charm");

			// Visual & audio celebration + canon Shiny reaction chatter!
			if (f.level() instanceof ServerLevel lv) {
				Vec3 at = f.position();
				lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 1.0, at.z, 40, 0.7, 0.8, 0.7, 0.08);
				lv.sendParticles(ParticleTypes.FIREWORK, at.x, at.y + 1.2, at.z, 26, 0.5, 0.7, 0.5, 0.12);
				lv.playSound(null, f.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.6f);
				lv.playSound(null, f.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.7f, 1.7f);
			}
			sayShinyUnlockAndReact(p, f, key, info.name(), info.color());
			return InteractionResult.SUCCESS;
		});
	}

	private static boolean isSpecialOrExcluded(Mob m) {
		if (m instanceof TamableAnimal) return true;
		for (String t : m.entityTags()) {
			if (t.startsWith("bm.")) return true; // exclude bosses, Dread/Vorn/Bloodmoon/Heist/NPCs/followers
		}
		return m.getMaxHealth() > 100.0f;
	}

	/** Ticked from Life / Duel every tick to emit visible white sparkles on Shiny Overworld mobs and ambient shiny banter. */
	static void tick(MinecraftServer s) {
		if (Life.now % 4 == 0 && !ACTIVE_SHINIES.isEmpty()) {
			Iterator<Mob> it = ACTIVE_SHINIES.iterator();
			while (it.hasNext()) {
				Mob m = it.next();
				if (m == null || m.isRemoved() || !m.isAlive()) { it.remove(); continue; }
				if (!(m.level() instanceof ServerLevel lv)) continue;
				double x = m.getX(), y = m.getY() + m.getBbHeight() * 0.55, z = m.getZ();
				double r = Math.max(0.45, m.getBbWidth() * 0.65);
				lv.sendParticles(WHITE_SPARKLE, x, y, z, 3, r, m.getBbHeight() * 0.4, r, 0.0);
				if (Life.now % 8 == 0) {
					lv.sendParticles(ParticleTypes.END_ROD, x, y + 0.15, z, 1, r * 0.8, m.getBbHeight() * 0.35, r * 0.8, 0.015);
				}
				if (Life.now % 20 == 0) {
					lv.sendParticles(PRISM_GOLD, x, y + 0.25, z, 1, r * 0.7, 0.3, r * 0.7, 0.0);
				}
			}
		}

		// Occasional calm ambient chatter where followers compliment a shiny companion (respecting Canon relationships!)
		if (Life.now % 200 == 137) {
			for (ServerPlayer p : s.getPlayerList().getPlayers()) {
				if (p.isSpectator() || Chatter.hushed(p) || !Chatter.quiet(p)) continue;
				if (Life.now - LAST_SHINY_BANTER.getOrDefault(p.getUUID(), -99999) < 9600) continue; // >= 8 min between shiny compliments
				if (Rooms.rnd(8) != 0) continue;
				List<TamableAnimal> crew = Crew.mine(p, 16);
				if (crew.size() < 2) continue;
				List<TamableAnimal> shinies = new ArrayList<>();
				for (TamableAnimal f : crew) {
					Crew.Info ci = Crew.info(f);
					if (ci != null && Dex.hasShiny(s, p, ci.key())) shinies.add(f);
				}
				if (shinies.isEmpty()) continue;
				TamableAnimal target = shinies.get(Rooms.rnd(shinies.size()));
				String tKey = Crew.info(target).key();
				String tName = Crew.info(target).name();
				if (tryPeerComment(p, target, tKey, tName, crew)) {
					LAST_SHINY_BANTER.put(p.getUUID(), Life.now);
				}
			}
		}
	}

	static void stopping() {
		ACTIVE_SHINIES.clear();
		LAST_SHINY_BANTER.clear();
	}

	// ================================================================ Rare Heist & Duel Drops
	/** Called by Dangers when a heist finishes (won=true on stage 4, won=false on stage 5). */
	static void onHeistResult(ServerPlayer p, boolean won, int tier) {
		Town.House h = Town.of(p.getUUID());
		if (!won) {
			h.did.put("heist.streak", 0L);
			Town.touch();
			return;
		}
		long streak = h.did.getOrDefault("heist.streak", 0L) + 1L;
		h.did.put("heist.streak", streak);
		Town.touch();
		int t = Math.max(1, Math.min(5, tier));
		// Very rare base (~1 in 90 on Tier 1), improving smoothly with heist tier and consecutive wins
		int denom = Math.max(22, 95 - (t - 1) * 10 - (int) Math.min(8, streak - 1) * 5);
		if (ThreadLocalRandom.current().nextInt(denom) == 0) {
			Life.give(p, make(1));
			p.sendSystemMessage(Component.literal("\u2726 Rare Heist Bonus! You found a Shiny Charm in the vault!").withStyle(s -> s.withColor(0xFFF090).withBold(true)));
			Life.at(p, "playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 1 1.65");
		}
	}

	/** Called on Dread Shadow (standard or Apex) and Elite Vorn victory. */
	static void onDuelVictory(ServerLevel lv, Vec3 at, ServerPlayer p, boolean apex) {
		if (p == null || p.isRemoved()) return;
		int streak = Math.max(0, Town.of(p.getUUID()).chain);
		// Apex Dread Shadow: ~1 in 50 base, ~1 in 35 at 5 wins in a row (floor 1 in 20)
		// Standard Dread Shadow / Elite Vorn: ~1 in 75 base, ~1 in 55 at 5 wins in a row (floor 1 in 30)
		int denom = apex
			? Math.max(20, 50 - 3 * Math.min(10, streak))
			: Math.max(30, 75 - 4 * Math.min(10, streak));
		if (ThreadLocalRandom.current().nextInt(denom) == 0) {
			ItemEntity drop = new ItemEntity(lv, at.x, at.y + 0.65, at.z, make(1));
			lv.addFreshEntity(drop);
			lv.sendParticles(ParticleTypes.END_ROD, at.x, at.y + 0.9, at.z, 28, 0.5, 0.6, 0.5, 0.08);
			p.sendSystemMessage(Component.literal("\u2726 Rare Drop! A Shiny Charm crystallized from the duel!").withStyle(s -> s.withColor(0xFFF090).withBold(true)));
			Life.at(p, "playsound minecraft:block.amethyst_block.chime player @s ~ ~ ~ 1 1.7");
		}
	}

	// ================================================================ Unlock Dispatch
	private static boolean supportsShiny(String key) {
		if (key.equals("vornsuit")) return false;
		if (key.equals("chaos") || key.equals("shadow") || key.equals("worldsend")
			|| key.equals(CeruleanMaw.KEY) || key.equals(StarMage.KEY)
			|| key.equals(Pipshark.KEY) || key.equals(Chubby.KEY)
			|| key.equals(GentleCreeper.KEY) || MythicPack.BY_KEY.containsKey(key)) return true;
		return Dex.hasShinyRule(key);
	}

	private static boolean applyShinyUnlock(MinecraftServer s, ServerPlayer p, TamableAnimal f, String key, String name, int col) {
		if (key.equals("worldsend")) return WorldEnd.unlockShiny(p);
		if (key.equals(CeruleanMaw.KEY)) return CeruleanMaw.unlockShiny(p);
		if (key.equals(StarMage.KEY)) return StarMage.unlockShiny(p);
		if (key.equals(Pipshark.KEY)) return Pipshark.unlockShiny(p);
		if (key.equals(Chubby.KEY)) return Chubby.unlockShiny(p);
		if (key.equals(GentleCreeper.KEY)) return GentleCreeper.unlockShiny(p);
		if (MythicPack.BY_KEY.containsKey(key)) return MythicPack.unlockShiny(p, key);
		if (key.equals("shadow")) { OwnShadow.purify(p); return true; }
		if (key.equals("chaos")) { ChaosGem.unlockShiny(s, p); return true; }
		// Original datapack followers: run bm:p221/hit/<key> which sets the wardrobe unlock bit, equips & applies it cleanly!
		var fn = s.getFunctions().get(Identifier.fromNamespaceAndPath("bm", "p221/hit/" + key));
		if (fn.isEmpty()) return false;
		var src = s.createCommandSourceStack().withSuppressedOutput();
		s.getCommands().performPrefixedCommand(src, "execute as " + p.getStringUUID() + " at " + f.getStringUUID() + " run function bm:p221/hit/" + key);
		return true;
	}

	private static void awardAdv(MinecraftServer s, ServerPlayer p, String ns, String path) {
		var a = s.getAdvancements().get(Identifier.fromNamespaceAndPath(ns, path));
		if (a != null) for (String c : p.getAdvancements().getOrStartProgress(a).getRemainingCriteria()) p.getAdvancements().award(a, c);
	}

	// ================================================================ Canon Shiny Chatter!
	private static final Map<String, String> SELF_REACT = Map.ofEntries(
		Map.entry("emma", "Starlight velvet and gold?! Oh, {you}, I LOVE it! Does it shimmer when I spin?!"),
		Map.entry("celi", "Aurora blue and gold... okay, I'll admit it. This actually looks pretty sharp."),
		Map.entry("leo", "Dark forged plate with my old tunic... solid craft. Thank you, {you}."),
		Map.entry("worldsend", "(platinum eclipses into astral starlight across its mask) ...A rare gleam indeed, {you}."),
		Map.entry("maw", "WHOA! Midnight gold and violet lantern-fire! Look at me hull, Captain {you}!"),
		Map.entry("starmage", "EEEEE!! Rose-gold starlight! Teehee, look at my sparkles now, {you}!!"),
		Map.entry("pipshark", "(CHOMP!! The whole school gleams brilliant coral-gold and does ecstatic backflips!)"),
		Map.entry("chubby", "Ho-ho! Frost-gold waistcoat and royal aurora ice! Now THAT'S a dancing outfit!"),
		Map.entry("creeper", "My word—gilded storm emerald! Positively dashing. Thank you most kindly, {you}."),
		Map.entry("weevil", "¡Ay, qué elegante! Royal lapis and spun gold—best-dressed beetle in the whole orchard!"),
		Map.entry("bloop", "(BWOOOOMP!! Glowing imperial violet & pearl rings pulse proudly across every tentacle!)"),
		Map.entry("kitsy", "Moon-silver fur and celestial gold... Pearlman's Gem is singing! Thank you, {you}~"),
		Map.entry("brasswork", "POLISH UPGRADED TO SOVEREIGN PLATINUM-GOLD! MISS VAULT WILL BE SPEECHLESS!")
	);

	// Canon-relationship reactions: "speaker|shinyTarget" -> line
	private static final Map<String, String> CANON_COMMENTS = Map.ofEntries(
		Map.entry("leo|emma", "Royal starlight suits you, Emma. You look just like your mother on festival nights."),
		Map.entry("celi|emma", "Starlight velvet? Okay, show-off, I have to admit—that actually looks amazing on you."),
		Map.entry("ava|emma", "Oh, sweetheart, look at that starlight gown! Let me fix your bow—just stunning!"),
		Map.entry("axel|emma", "Whoa, Emma! Starlight and gold? Even the autumn leaves can't outshine that!"),
		Map.entry("vivi|emma", "Velvet and champagne gold? Finally, Emma, somebody taught you what expensive looks like!"),
		Map.entry("starmage|emma", "Ooh!! Emma, we're matching starlight buddies now!! Teehee!"),
		Map.entry("emma|celi", "CELI!! Aurora colors?! You look like a northern lights princess—don't freeze me!"),
		Map.entry("leo|celi", "Aurora steel. Sharp look, Celi. Suits the cold."),
		Map.entry("chubby|celi", "Ho-ho! Look at Celi sparkling like fresh glacier frost! Splendid!"),
		Map.entry("emma|leo", "Leo! Dark armor with your rusty tunic?! That looks SO cool—like a legendary knight!"),
		Map.entry("celi|leo", "Obsidian plate, kept the old tunic. Classic Leo. Looks good on you."),
		Map.entry("ava|leo", "Look how handsome that dark forged armor is, Leo—and still your faithful old cloak."),
		Map.entry("tul|maw", "By the deep... midnight gold and ghost-violet sails?! She's never looked finer!"),
		Map.entry("cecil|starmage", "WHOA, Lyra! Rose-gold starlight?! Teach me how you got your hood to sparkle like that!"),
		Map.entry("emma|starmage", "Lyra!! You're glowing like a shooting star! That's the cutest outfit ever!"),
		Map.entry("vivi|brasswork", "Platinum-gold chassis, Aurelius?! Oh, darling, you just doubled your own valuation!"),
		Map.entry("axiom|brasswork", "(gives Aurelius-IX a slow, approving metallic nod at the new gleam)"),
		Map.entry("pearl|kitsy", "Well look at that silver coat... the Earth Gem really chose the right keeper, kid."),
		Map.entry("axel|kitsy", "Moon-silver tails?! Kitsie, you look like a myth walked straight out of the woods!"),
		Map.entry("dryad|weevil", "(a pale branch leans gently down, admiring Señor Weevil's gleaming golden shell)"),
		Map.entry("aristo|creeper", "Gilded emerald and fresh silk, Sir Sizzle? Truly, a triumph of high society!"),
		Map.entry("celi|chubby", "...Okay, the aurora frost trim on your top hat is actually pretty cool, Chubby."),
		Map.entry("bloop|pipshark", "(happy BWOOOMP!! Admiring Pipshark's gleaming coral-gold fins!)"),
		Map.entry("pipshark|bloop", "(CHOMP-CHOMP! Zipping starry circles around The Bloop's glowing pearl stripes!)"),
		Map.entry("fract|worldsend", "(soft prismatic chimes—reflecting World's End's new astral starlight warmly)"),
		Map.entry("shadow|worldsend", "...brighter than midnight now. Still quiet. I like it."),
		Map.entry("dennis|axiom", "Aye, look at the shine on ye, Axiom! Proper showroom finish, big lad!"),
		Map.entry("axel|axiom", "Look at that gleam, Axiom! Ready to guard the whole kingdom in style!"),
		Map.entry("aristo|cecil", "Sunset robes, Cecil? Bold, flamboyant, and unmistakably you."),
		Map.entry("lightbringer|kw", "Ultraviolet lightning... even your sparks look freer now, KillerWatt."),
		Map.entry("sovereign|apo", "PALE SCALES OF ALABASTER. DRAMATIC AS EVER, SERPENT.")
	);

	private static void sayShinyUnlockAndReact(ServerPlayer p, TamableAnimal f, String key, String name, int col) {
		// 1. Self reaction (for followers that didn't already speak via bm:p221/hit)
		String self = SELF_REACT.get(key);
		if (self != null) {
			String line = self.replace("{you}", p.getName().getString());
			if (Roster.of(f) != null) Words.say(p, f, line, Chatter.Kind.ANSWER, "happy", "cheer");
			else Speech.say(f, key, name, col, line, p, Chatter.Kind.ANSWER);
		}
		// 2. A nearby companion reacts 2.5s later respecting Canon relationships!
		Duo.later(52, () -> {
			if (p.isRemoved() || !f.isAlive()) return;
			tryPeerComment(p, f, key, name, Crew.mine(p, 18));
		});
	}

	private static boolean tryPeerComment(ServerPlayer p, TamableAnimal shinyMob, String shinyKey, String shinyName, List<TamableAnimal> crew) {
		List<TamableAnimal> peers = new ArrayList<>();
		for (TamableAnimal o : crew) {
			if (o == shinyMob || !o.isAlive()) continue;
			Crew.Info ci = Crew.info(o);
			if (ci == null || ci.key().equals("shadow") && !CANON_COMMENTS.containsKey("shadow|" + shinyKey)) continue;
			peers.add(o);
		}
		if (peers.isEmpty()) return false;
		Collections.shuffle(peers);
		// Prefer a canon-relationship match first!
		for (TamableAnimal o : peers) {
			Crew.Info ci = Crew.info(o);
			String canon = CANON_COMMENTS.get(ci.key() + "|" + shinyKey);
			if (canon != null) {
				speakAs(p, o, ci, canon);
				return true;
			}
		}
		// Fallback general compliment from a talking follower
		for (TamableAnimal o : peers) {
			Crew.Info ci = Crew.info(o);
			if (ci.key().equals("shadow") || ci.key().equals("gem") || ci.key().equals("chaos") || ci.key().equals("pipshark") || ci.key().equals("bloop")) continue;
			String line = switch (Rooms.rnd(3)) {
				case 0 -> "Whoa, " + shinyName + " — that shiny look really catches the light!";
				case 1 -> "Looking sharp in those shiny colors, " + shinyName + "!";
				default -> "I almost didn't recognize you at first, " + shinyName + " — love the new gleam!";
			};
			speakAs(p, o, ci, line);
			return true;
		}
		return false;
	}

	private static void speakAs(ServerPlayer p, TamableAnimal o, Crew.Info ci, String line) {
		if (Roster.of(o) != null) Words.say(p, o, line, Chatter.Kind.REACT, "happy", "");
		else Speech.say(o, ci.key(), ci.name(), ci.color(), line, p, Chatter.Kind.REACT);
	}

	/** Admin command `/bmcompanion shinycharm [count]`. */
	public static com.mojang.brigadier.builder.LiteralArgumentBuilder<net.minecraft.commands.CommandSourceStack> command() {
		return Commands.literal("shinycharm")
			.requires(Commands.hasPermission(new net.minecraft.server.permissions.PermissionCheck.Require(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)))
			.executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Life.give(p, make(1));
				ctx.getSource().sendSuccess(() -> Component.literal("Gave 1 Shiny Charm.").withColor(0xFFF090), false);
				return 1;
			})
			.then(Commands.literal("5").executes(ctx -> {
				ServerPlayer p = ctx.getSource().getPlayerOrException();
				Life.give(p, make(5));
				ctx.getSource().sendSuccess(() -> Component.literal("Gave 5 Shiny Charms.").withColor(0xFFF090), false);
				return 1;
			}));
	}
}
