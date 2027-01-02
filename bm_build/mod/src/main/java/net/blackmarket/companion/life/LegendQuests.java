package net.blackmarket.companion.life;

import net.blackmarket.companion.body.Crew;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.JukeboxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * 8.3k: KAIJU-CALIBER DIVERSE UNLOCK QUESTS for the 7 reworked Legendary & Mythical followers.
 * Every follower now has a completely distinct physical Minecraft world ritual (no two alike, zero waiting on random timers):
 *   1. The Cerulean Maw   — Boat voyage 100 blocks at night with Tullius -> Ring a Bell on Blue Ice 3x over Ocean at night
 *   2. Lyra (StarMage)    — Hexbound Token in an Amethyst Geode (mine 3 Amethyst Clusters) -> Climb Y>=140 on clear night & Stargaze 3s
 *   3. Chomping Pipshark  — Sawtooth Token real Fishing Rod (catch 3 fish in Ocean) -> Defeat 4 Guardians/Drowned underwater
 *   4. Chubby             — Frostbitten Token -> Build a real Snow Golem in snow -> Jukebox Music Disc + Crouch-Dance 5x
 *   5. Senor Weevil       — Bring The Pale Dryad to Pale Garden -> Bonemeal 2 saplings or Compost 5 fruit/crops
 *   6. The Bloop          — Dive below Y=42 in Deep Ocean -> Blow a Goat Horn (or ring submerged Bell) 3x underwater
 *   7. Kitsie             — Active 4-Season Deeds Pilgrimage (Spring, Summer, Autumn, Winter) -> Drink Honey / eat Golden Apple / chime Amethyst
 * (World's End, Axiom, Sir Sizzle, and Aurelius-IX keep their distinct existing processes untouched.)
 */
public final class LegendQuests {
	private LegendQuests() {}

	// Transient per-session movement/stance trackers (persistent step flags live in Town.House.did!)
	private static final Map<UUID, Vec3> BOAT_LAST = new HashMap<>();
	private static final Map<UUID, Double> BOAT_DIST = new HashMap<>();
	private static final Map<UUID, Integer> STAR_TICKS = new HashMap<>();
	private static final Map<UUID, Integer> FISH_BASE = new HashMap<>();
	private static final Map<UUID, Boolean> LAST_SNEAK = new HashMap<>();
	private static final Map<UUID, Integer> HORN_CD = new HashMap<>();
	private static final Map<UUID, Integer> HONEY_BASE = new HashMap<>();

	public static void init() {
		// 1. Block-break hooks: Lyra (Amethyst Clusters in Geode) & Kitsie (Winter Ice/Snow at night)
		PlayerBlockBreakEvents.AFTER.register((world, player, pos, state, be) -> {
			if (!(world instanceof ServerLevel lv) || !(player instanceof ServerPlayer p) || lv.dimension() != Level.OVERWORLD) return;
			String bid = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath();

			// Lyra Step 1: Mine 3 Amethyst Clusters near Budding Amethyst while carrying Hexbound Token
			if (!StarMage.owns(p) && Tethers.hasToken(p, Tethers.TOK_HEX) && state.is(Blocks.AMETHYST_CLUSTER)) {
				Town.House h = Town.of(p.getUUID());
				long mined = h.did.getOrDefault("q.lyra.geode", 0L);
				if (mined < 3 && nearBlock(lv, pos, Blocks.BUDDING_AMETHYST, 10)) {
					mined++;
					h.did.put("q.lyra.geode", mined);
					Town.touch();
					lv.sendParticles(ParticleTypes.END_ROD, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 16, 0.35, 0.35, 0.35, 0.06);
					lv.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.25f + mined * 0.15f);
					if (mined < 3) {
						p.sendSystemMessage(Component.literal("\u2726 Starlight echoes through the geode! (" + mined + "/3 Amethyst Clusters awakened)").withColor(0xC8A8FF));
					} else {
						p.sendSystemMessage(Component.literal("\u2726 A giggle rises from the crystal dust toward the sky! ").withColor(0xC8A8FF)
							.append(Component.literal("Climb above Y=140 under a clear night sky and stargaze upward (hold Spyglass or sneak looking up for 3s)!").withColor(0xE8D8FF)));
					}
				}
			}

			// Kitsie Winter Deed: Break Ice / Packed Ice / Blue Ice / Snow Block in a snowy biome at night
			if (!MythicPack.owns(p, MythicPack.KEY_KITSY)) {
				long tod = lv.getDefaultClockTime() % 24000L;
				String bio = biomePath(lv, pos);
				if (tod >= 13000L && isSnowyBiome(bio) && (bid.contains("ice") || state.is(Blocks.SNOW_BLOCK))) {
					unlockKitsySeason(lv, p, 8, "Winter Moon");
				}
			}
		});

		// 2. Block-interaction hooks: Cerulean Maw (Bell on Blue Ice), Bloop (Submerged Bell), Weevil (Bonemeal/Composter), Kitsie (Spring/Summer/Autumn deeds)
		UseBlockCallback.EVENT.register((player, world, hand, hit) -> {
			if (world.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || !(world instanceof ServerLevel lv)) return InteractionResult.PASS;
			if (lv.dimension() != Level.OVERWORLD) return InteractionResult.PASS;
			BlockPos pos = hit.getBlockPos();
			BlockState state = lv.getBlockState(pos);
			ItemStack held = p.getItemInHand(hand);
			String bio = biomePath(lv, pos);
			long tod = lv.getDefaultClockTime() % 24000L;

			// Cerulean Maw Step 2: Ring a Bell placed on Blue Ice over Ocean/Cold/Frozen Ocean at night with Tullius!
			if (!CeruleanMaw.owns(p) && state.is(Blocks.BELL)) {
				Town.House h = Town.of(p.getUUID());
				if (h.did.getOrDefault("q.maw.sail", 0L) >= 1L && lv.getBlockState(pos.below()).is(Blocks.BLUE_ICE) && tod >= 13000L && bio.contains("ocean") && hasFollowerOut(p, "tul")) {
					long chimes = h.did.getOrDefault("q.maw.bell", 0L) + 1L;
					h.did.put("q.maw.bell", chimes);
					Town.touch();
					lv.sendParticles(ParticleTypes.SNOWFLAKE, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 22, 0.8, 0.6, 0.8, 0.04);
					lv.playSound(null, pos, SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 1.0f, 0.65f + chimes * 0.1f);
					if (chimes < 3) {
						p.sendSystemMessage(Component.literal("Tullius: ").withStyle(s -> s.withBold(true)).withColor(0x72C8D0)
							.append(Component.literal("\"She heard that chime beneath the ice! Ring the Blue Ice Bell again! (" + chimes + "/3)\"").withColor(0xC8F0FA)));
					} else {
						h.did.put("q.maw.bell", 0L);
						Town.touch();
						p.sendSystemMessage(Component.literal("\u2726 The frozen deep splits open — The Cerulean Maw breaches through the waves!").withColor(0x4AD4F0));
						CeruleanMaw.startWildEncounter(p, true);
					}
				}
				// Bloop Step 2 alternate: Ring a submerged Bell below Y=48 in Deep Ocean
				if (!MythicPack.owns(p, MythicPack.KEY_BLOOP) && p.isUnderWater() && p.getBlockY() <= 48 && bio.contains("deep") && bio.contains("ocean")) {
					advanceBloopSonar(lv, p);
				}
			}

			// Senor Weevil Step 2: Bonemeal Saplings OR Compost fruit/crops 5x in/near Pale Garden with Pale Dryad out
			if (!MythicPack.owns(p, MythicPack.KEY_WEEVIL)) {
				Town.House h = Town.of(p.getUUID());
				if (h.did.getOrDefault("q.weevil.met", 0L) >= 1L && hasFollowerOut(p, "dryad") && (bio.contains("pale") || bio.contains("forest") || bio.contains("cherry"))) {
					boolean isSapling = BuiltInRegistries.BLOCK.getKey(state.getBlock()).getPath().endsWith("_sapling");
					boolean isComposter = state.is(Blocks.COMPOSTER) && isOrchardItem(held);
					if ((held.is(Items.BONE_MEAL) && isSapling) || isComposter) {
						long pts = h.did.getOrDefault("q.weevil.grow", 0L) + (isSapling ? 3L : 1L);
						h.did.put("q.weevil.grow", pts);
						Town.touch();
						lv.sendParticles(ParticleTypes.HAPPY_VILLAGER, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 10, 0.4, 0.4, 0.4, 0.03);
						if (pts < 5) {
							p.sendSystemMessage(Component.literal("\u2726 Senor Weevil's antennae twitch eagerly! Orchard tending: " + pts + "/5").withColor(0xE8A84A));
						} else {
							h.did.put("q.weevil.grow", 0L);
							Town.touch();
							p.sendSystemMessage(Component.literal("\u2726 Tiny boots patter out from under the leaves — Senor Weevil arrives!").withColor(0xE8A84A));
							MythicPack.spawnWildTrial(p, MythicPack.WEEVIL);
						}
					}
				}
			}

			// Kitsie Spring / Summer / Autumn Deeds + Final Convergence
			if (!MythicPack.owns(p, MythicPack.KEY_KITSY)) {
				String heldId = BuiltInRegistries.ITEM.getKey(held.getItem()).getPath();
				// Spring: Bone Meal or plant cherry sapling / flower in Cherry Grove / Flower Forest / Meadow
				if ((bio.contains("cherry") || bio.contains("flower") || bio.contains("meadow"))
					&& (held.is(Items.BONE_MEAL) || held.is(Items.CHERRY_SAPLING) || held.is(Items.PINK_PETALS) || heldId.contains("flower") || heldId.contains("tulip") || heldId.contains("poppy") || heldId.contains("dandelion") || heldId.contains("orchid") || heldId.contains("allium") || heldId.contains("lilac") || heldId.contains("peony"))) {
					unlockKitsySeason(lv, p, 1, "Spring Blossom");
				}
				// Summer: Place or tend a Campfire in Beach / Warm Ocean / Desert / Savanna during daytime
				if (tod < 12500L && (bio.contains("beach") || bio.contains("warm_ocean") || bio.contains("desert") || bio.contains("savanna"))
					&& (held.is(Items.CAMPFIRE) || held.is(Items.SOUL_CAMPFIRE) || state.is(Blocks.CAMPFIRE))) {
					unlockKitsySeason(lv, p, 2, "Summer Sun");
				}
				// Autumn: Place Carved Pumpkin / Jack o'Lantern or harvest Sweet Berries in Taiga / Dark Forest / Windswept
				if ((bio.contains("taiga") || bio.contains("dark_forest") || bio.contains("windswept"))
					&& (held.is(Items.CARVED_PUMPKIN) || held.is(Items.JACK_O_LANTERN) || state.is(Blocks.SWEET_BERRY_BUSH) || heldId.contains("pumpkin"))) {
					unlockKitsySeason(lv, p, 4, "Autumn Gale");
				}
				// Final Awakening alternate: Right-click a flower/lantern with Amethyst Shard once all 4 seasons done
				Town.House h = Town.of(p.getUUID());
				if ((h.did.getOrDefault("q.kitsy.mask", 0L) & 0xF) == 0xF && held.is(Items.AMETHYST_SHARD)) {
					triggerKitsyFinale(lv, p);
				}
			}

			return InteractionResult.PASS;
		});

		// 3. Item-use hook: The Bloop (Goat Horn underwater in Deep Ocean below Y=48)
		UseItemCallback.EVENT.register((player, world, hand) -> {
			if (world.isClientSide() || !(player instanceof ServerPlayer p) || !(world instanceof ServerLevel lv)) return InteractionResult.PASS;
			ItemStack held = p.getItemInHand(hand);
			if (held.is(Items.GOAT_HORN) && !MythicPack.owns(p, MythicPack.KEY_BLOOP) && lv.dimension() == Level.OVERWORLD) {
				String bio = biomePath(lv, p.blockPosition());
				if (p.isUnderWater() && p.getBlockY() <= 48 && bio.contains("deep") && bio.contains("ocean")) {
					int last = HORN_CD.getOrDefault(p.getUUID(), -999);
					if (Life.now - last >= 60) {
						HORN_CD.put(p.getUUID(), Life.now);
						advanceBloopSonar(lv, p);
					}
				}
			}
			return InteractionResult.PASS;
		});

		// 4. Entity-load hook: Chubby Step 1 (Physically build a Snow Golem in a snowy biome carrying Frostbitten Token!)
		ServerEntityEvents.ENTITY_LOAD.register((e, lv) -> {
			if (lv.dimension() != Level.OVERWORLD) return;
			String eid = BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).getPath();
			if (!"snow_golem".equals(eid) || e.entityTags().contains("bm.chub_chk")) return;
			e.addTag("bm.chub_chk");
			String bio = biomePath(lv, e.blockPosition());
			if (!isSnowyBiome(bio)) return;
			ServerPlayer builder = null;
			for (ServerPlayer p : lv.players()) {
				if (!p.isSpectator() && p.distanceToSqr(e) < 100 && !Chubby.owns(p) && Tethers.hasToken(p, Tethers.TOK_FROST)) {
					builder = p; break;
				}
			}
			if (builder == null) return;
			Town.House h = Town.of(builder.getUUID());
			if (h.did.getOrDefault("q.chubby.golem", 0L) < 1L) {
				h.did.put("q.chubby.golem", 1L);
				Town.touch();
				lv.sendParticles(ParticleTypes.SNOWFLAKE, e.getX(), e.getY() + 1.1, e.getZ(), 40, 0.8, 0.9, 0.8, 0.05);
				lv.playSound(null, e.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.35f);
				builder.sendSystemMessage(Component.literal("\u2726 Chubby's spirit stirs inside the fresh snow! ").withColor(0xC8F0FF)
					.append(Component.literal("Place a Jukebox nearby in the snow, play ANY Music Disc, and crouch-dance 5 times beside it!").withColor(0xFFE680)));
			}
		});

		// 5. Combat kill hook: Chomping Pipshark Step 2 (Defeat 4 Guardians or Drowned underwater in an Ocean!)
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, src) -> {
			if (!(entity.level() instanceof ServerLevel lv) || lv.dimension() != Level.OVERWORLD) return;
			if (!(src.getEntity() instanceof ServerPlayer p) || Pipshark.owns(p)) return;
			if (!Tethers.hasToken(p, Tethers.TOK_SAW)) return;
			Town.House h = Town.of(p.getUUID());
			if (h.did.getOrDefault("q.pip.fish", 0L) < 3L) return;
			String eid = BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath();
			if (!("drowned".equals(eid) || "guardian".equals(eid) || "elder_guardian".equals(eid))) return;
			if (!p.isUnderWater() && !entity.isUnderWater()) return;
			String bio = biomePath(lv, entity.blockPosition());
			if (!bio.contains("ocean")) return;
			long kills = h.did.getOrDefault("q.pip.hunt", 0L) + 1L;
			h.did.put("q.pip.hunt", kills);
			Town.touch();
			lv.sendParticles(ParticleTypes.BUBBLE_POP, entity.getX(), entity.getY() + 0.8, entity.getZ(), 18, 0.6, 0.5, 0.6, 0.08);
			if (kills < 4) {
				p.sendSystemMessage(Component.literal("\u2726 Silver fins circle tighter in the deep! Underwater hunt: " + kills + "/4").withColor(0x4AB8E8));
			} else {
				h.did.put("q.pip.hunt", 0L);
				Town.touch();
				p.sendSystemMessage(Component.literal("\u2726 CHOMP!! A shimmering school of Chomping Pipsharks surges right beside you!").withColor(0x4AB8E8));
				Pipshark.startWildEncounter(p, true);
			}
		});
	}

	/** Ticked every server tick from Life. */
	static void tick(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.isSpectator() || !p.isAlive() || !(p.level() instanceof ServerLevel lv) || lv.dimension() != Level.OVERWORLD) continue;
			Town.House h = Town.of(p.getUUID());
			String bio = biomePath(lv, p.blockPosition());
			long tod = lv.getDefaultClockTime() % 24000L;

			// ---- 1. Cerulean Maw Step 1: Sail 100 blocks in a Boat at night over Cold/Frozen/Deep Ocean with Tullius!
			if (!CeruleanMaw.owns(p) && h.did.getOrDefault("q.maw.sail", 0L) < 1L && Life.now % 10 == 0) {
				Entity veh = p.getVehicle();
				boolean inBoat = veh != null && BuiltInRegistries.ENTITY_TYPE.getKey(veh.getType()).getPath().contains("boat");
				if (inBoat && tod >= 13000L && bio.contains("ocean") && hasFollowerOut(p, "tul")) {
					Vec3 prev = BOAT_LAST.put(p.getUUID(), p.position());
					if (prev != null) {
						double step = prev.distanceTo(p.position());
						if (step < 16.0) {
							double dist = BOAT_DIST.getOrDefault(p.getUUID(), 0.0) + step;
							BOAT_DIST.put(p.getUUID(), dist);
							if (dist >= 100.0) {
								h.did.put("q.maw.sail", 1L);
								Town.touch();
								BOAT_DIST.remove(p.getUUID());
								lv.playSound(null, p.blockPosition(), SoundEvents.BELL_RESONATE, SoundSource.PLAYERS, 0.9f, 0.55f);
								p.sendSystemMessage(Component.literal("Tullius: ").withStyle(st -> st.withBold(true)).withColor(0x72C8D0)
									.append(Component.literal("\"I hear her frozen timbers groaning under the keel! Place a Bell on Blue Ice over Ocean water at night and ring it 3 times!\"").withColor(0xC8F0FA)));
							} else if ((int) dist % 30 < 3 && step > 0.5) {
								p.sendOverlayMessage(Component.literal("Sailing with Tullius under the stars... (" + (int) dist + "/100 blocks)").withColor(0x72C8D0));
							}
						}
					}
				} else {
					BOAT_LAST.remove(p.getUUID());
				}
			}

			// ---- 2. Lyra Step 2: Y>=140 clear night stargazing (pitch <= -60 with Spyglass or sneaking for 3s)
			if (!StarMage.owns(p) && Tethers.hasToken(p, Tethers.TOK_HEX) && h.did.getOrDefault("q.lyra.geode", 0L) >= 3L && Life.now % 5 == 0) {
				boolean clearNight = tod >= 13500L && tod <= 22800L && !lv.isRaining() && lv.canSeeSky(p.blockPosition().above());
				boolean gazing = p.getBlockY() >= 140 && p.getXRot() <= -58.0f && (p.isUsingItem() && p.getUseItem().is(Items.SPYGLASS) || p.getMainHandItem().is(Items.SPYGLASS) || p.isShiftKeyDown());
				if (clearNight && gazing) {
					int st = STAR_TICKS.getOrDefault(p.getUUID(), 0) + 5;
					STAR_TICKS.put(p.getUUID(), st);
					lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 2.6, p.getZ(), 4, 0.7, 0.4, 0.7, 0.04);
					if (st == 20) p.sendOverlayMessage(Component.literal("\u2726 A shooting star arcs down toward you... keep looking up!").withColor(0xC8A8FF));
					if (st >= 60) {
						STAR_TICKS.remove(p.getUUID());
						p.sendSystemMessage(Component.literal("\u2726 Starlight cascades from the heavens — Lyra descends in a swirl of sparks!").withColor(0xC8A8FF));
						StarMage.startWildEncounter(p, true);
					}
				} else {
					STAR_TICKS.remove(p.getUUID());
				}
			}

			// ---- 3. Chomping Pipshark Step 1: Real Fishing Rod catches in Ocean carrying Sawtooth Token!
			if (!Pipshark.owns(p) && Tethers.hasToken(p, Tethers.TOK_SAW) && h.did.getOrDefault("q.pip.fish", 0L) < 3L && Life.now % 20 == 7) {
				int curFish = p.getStats().getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT));
				Integer prev = FISH_BASE.put(p.getUUID(), curFish);
				if (prev != null && curFish > prev && bio.contains("ocean")) {
					long got = h.did.getOrDefault("q.pip.fish", 0L) + (curFish - prev);
					h.did.put("q.pip.fish", got);
					Town.touch();
					lv.playSound(null, p.blockPosition(), SoundEvents.DOLPHIN_SPLASH, SoundSource.PLAYERS, 0.9f, 1.3f);
					if (got < 3) {
						p.sendSystemMessage(Component.literal("\u2726 A tiny silver dorsal fin darted past your bobber! Ocean catches: " + got + "/3").withColor(0x4AB8E8));
					} else {
						p.sendSystemMessage(Component.literal("\u2726 The Pipshark school caught the scent! ").withColor(0x4AB8E8)
							.append(Component.literal("Dive underwater in an Ocean and defeat 4 Guardians or Drowned to trigger their feeding frenzy!").withColor(0xC8F0FF)));
					}
				}
			}

			// ---- 4. Chubby Step 2: Crouch-dance 5x beside a playing Jukebox in snow after building Snow Golem!
			if (!Chubby.owns(p) && Tethers.hasToken(p, Tethers.TOK_FROST) && h.did.getOrDefault("q.chubby.golem", 0L) >= 1L) {
				boolean snk = p.isShiftKeyDown();
				boolean was = LAST_SNEAK.getOrDefault(p.getUUID(), false);
				LAST_SNEAK.put(p.getUUID(), snk);
				if (snk && !was && isSnowyBiome(bio) && nearPlayingJukebox(lv, p.blockPosition(), 12)) {
					long d = h.did.getOrDefault("q.chubby.dance", 0L) + 1L;
					h.did.put("q.chubby.dance", d);
					Town.touch();
					lv.sendParticles(ParticleTypes.NOTE, p.getX(), p.getY() + 2.0, p.getZ(), 4, 0.4, 0.2, 0.4, 0.6);
					lv.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8f, 1.0f + d * 0.14f);
					if (d < 5) {
						p.sendOverlayMessage(Component.literal("\u2726 Snow-Dance beside the Jukebox! (" + d + "/5 moves)").withColor(0xC8F0FF));
					} else {
						h.did.put("q.chubby.dance", 0L);
						Town.touch();
						p.sendSystemMessage(Component.literal("\u2726 HO-HO!! Chubby leaps out of the snowdrifts ready to dance and brawl!").withColor(0xC8F0FF));
						Chubby.startWildEncounter(p, true);
					}
				}
			}

			// ---- 5. Senor Weevil Step 1: Enter Pale Garden with The Pale Dryad active!
			if (!MythicPack.owns(p, MythicPack.KEY_WEEVIL) && h.did.getOrDefault("q.weevil.met", 0L) < 1L && Life.now % 40 == 11) {
				if (bio.contains("pale") && hasFollowerOut(p, "dryad")) {
					h.did.put("q.weevil.met", 1L);
					Town.touch();
					lv.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.4f);
					p.sendSystemMessage(Component.literal("\u2726 Tiny boot-prints appear beside The Pale Dryad! ").withColor(0xE8A84A)
						.append(Component.literal("Bonemeal 2 Saplings (or compost 5 fruits/crops) in the Pale Garden/Forest with The Pale Dryad out to summon Senor Weevil!").withColor(0xFFF0C8)));
				}
			}

			// ---- 6. The Bloop Step 1: Dive below Y=42 in Deep Ocean -> receive Silent Abyssal Shell + ominous acoustic cue!
			if (!MythicPack.owns(p, MythicPack.KEY_BLOOP) && h.did.getOrDefault("q.bloop.dive", 0L) < 1L && Life.now % 40 == 19) {
				if (p.isUnderWater() && p.getBlockY() <= 42 && bio.contains("deep") && bio.contains("ocean")) {
					h.did.put("q.bloop.dive", 1L);
					Town.touch();
					Life.give(p, makeQuestItem("bloop_shell", "Silent Abyssal Shell", 0x3AD8E8, "bloop_shell",
						"A heavy deep-sea shell humming at the edge of hearing.",
						"Hold or drop it underwater below Y=48 in a Deep Ocean and blow a Goat Horn (or ring a submerged Bell) 3 times."));
					lv.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.AMBIENT, 1.0f, 0.5f);
					p.sendSystemMessage(Component.literal("\u2726 BWOOOOMP... You found a Silent Abyssal Shell on the trench floor! ").withColor(0x3AD8E8)
						.append(Component.literal("Keep it with you (or set it on prismarine/sea lantern) below Y=48 in a Deep Ocean and blow a Goat Horn 3 times to answer!").withColor(0xC8F8FF)));
				}
			}

			// ---- 7. Kitsie: Dropped Dormant Earth Gem world-imbue (like Rex Egg / Trivyrn Egg!) + Finale Honey/Apple trigger
			if (!MythicPack.owns(p, MythicPack.KEY_KITSY) && Life.now % 20 == 13) {
				// Check dropped Dormant Earth Gem sitting in a seasonal spot!
				for (var ie : lv.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(10))) {
					if (isQuestItem(ie.getItem(), "kitsy_gem")) {
						BlockPos ip = ie.blockPosition();
						String ib = biomePath(lv, ip);
						BlockState under = lv.getBlockState(ip.below());
						BlockState atb = lv.getBlockState(ip);
						if (ib.contains("cherry") || ib.contains("flower") || ib.contains("meadow")) {
							if (under.is(Blocks.CHERRY_LEAVES) || under.is(Blocks.MOSS_BLOCK) || atb.is(net.minecraft.tags.BlockTags.FLOWERS)) unlockKitsySeason(lv, p, 1, "Spring Blossom");
						}
						if (tod < 12500L && (ib.contains("beach") || ib.contains("warm_ocean") || ib.contains("desert") || ib.contains("savanna"))) {
							if (nearBlock(lv, ip, Blocks.CAMPFIRE, 3) || under.is(Blocks.SAND)) unlockKitsySeason(lv, p, 2, "Summer Sun");
						}
						if (ib.contains("taiga") || ib.contains("dark_forest") || ib.contains("windswept")) {
							if (under.is(Blocks.CARVED_PUMPKIN) || under.is(Blocks.JACK_O_LANTERN) || nearBlock(lv, ip, Blocks.JACK_O_LANTERN, 3)) unlockKitsySeason(lv, p, 4, "Autumn Gale");
						}
						if (tod >= 13000L && isSnowyBiome(ib)) {
							if (under.is(Blocks.BLUE_ICE) || under.is(Blocks.PACKED_ICE) || under.is(Blocks.SNOW_BLOCK)) unlockKitsySeason(lv, p, 8, "Winter Moon");
						}
					}
				}
				if ((h.did.getOrDefault("q.kitsy.mask", 0L) & 0xF) == 0xF) {
					int cur = p.getStats().getValue(Stats.ITEM_USED.get(Items.HONEY_BOTTLE))
						+ p.getStats().getValue(Stats.ITEM_USED.get(Items.GOLDEN_APPLE));
					Integer prev = HONEY_BASE.put(p.getUUID(), cur);
					if (prev != null && cur > prev) {
						triggerKitsyFinale(lv, p);
					}
				}
			}
		}
	}

	private static void advanceBloopSonar(ServerLevel lv, ServerPlayer p) {
		Town.House h = Town.of(p.getUUID());
		long calls = h.did.getOrDefault("q.bloop.sonar", 0L) + 1L;
		h.did.put("q.bloop.sonar", calls);
		h.did.put("q.bloop.dive", 1L);
		Town.touch();
		Vec3 at = p.position();
		for (int i = 0; i < 20; i++) {
			double a = i * Math.PI / 10.0;
			lv.sendParticles(new DustParticleOptions(0x3AD8E8, 1.5f), at.x + Math.cos(a) * (1.8 + calls * 0.8), at.y + 0.5, at.z + Math.sin(a) * (1.8 + calls * 0.8), 1, 0, 0, 0, 0);
		}
		lv.playSound(null, p.blockPosition(), SoundEvents.NOTE_BLOCK_BASS.value(), SoundSource.PLAYERS, 1.0f, 0.48f + calls * 0.06f);
		if (calls < 3) {
			p.sendSystemMessage(Component.literal("\u2726 BWOOOOOMP!! Something massive answers from the trench! (" + calls + "/3 sonar calls)").withColor(0x3AD8E8));
		} else {
			h.did.put("q.bloop.sonar", 0L);
			Town.touch();
			p.sendSystemMessage(Component.literal("\u2726 Bioluminescent rings flood the trench — The Bloop ascends from the abyss!").withColor(0x3AD8E8));
			MythicPack.spawnWildTrial(p, MythicPack.BLOOP);
		}
	}

	private static void unlockKitsySeason(ServerLevel lv, ServerPlayer p, int bit, String label) {
		Town.House h = Town.of(p.getUUID());
		long mask = h.did.getOrDefault("q.kitsy.mask", 0L);
		if ((mask & bit) != 0) return;
		if (mask == 0L) {
			Life.give(p, makeQuestItem("kitsy_gem", "Dormant Seasonal Earth Gem", 0xFFB07A, "kitsy_bell",
				"Pearlman's inherited gem — waiting to taste all four seasons.",
				"Attune Spring, Summer, Autumn & Winter across the Overworld."));
		}
		mask |= bit;
		h.did.put("q.kitsy.mask", mask);
		Town.touch();
		int count = Long.bitCount(mask & 0xF);
		lv.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, 1.15f + count * 0.12f);
		lv.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1.2, p.getZ(), 20, 0.7, 0.6, 0.7, 0.05);
		if (count < 4) {
			p.sendSystemMessage(Component.literal("\u2726 Seasonal Earth Gem: " + label + " awakened! (" + count + "/4 seasons completed)").withColor(0xFFB07A));
		} else {
			p.sendSystemMessage(Component.literal("\u2726 All 4 Seasons awakened! ").withColor(0xFFB07A)
				.append(Component.literal("Drink a Honey Bottle, eat a Golden Apple, or chime an Amethyst Shard on a block to summon Kitsie!").withColor(0xFFE8D8)));
		}
	}

	private static ItemStack makeQuestItem(String qid, String name, int col, String modelId, String line1, String line2) {
		ItemStack it = new ItemStack(Items.PAPER);
		it.set(net.minecraft.core.component.DataComponents.ITEM_MODEL, net.minecraft.resources.Identifier.fromNamespaceAndPath("bm", modelId));
		it.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withColor(col).withBold(true).withItalic(false)));
		it.set(net.minecraft.core.component.DataComponents.MAX_STACK_SIZE, 1);
		it.set(net.minecraft.core.component.DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
		it.set(net.minecraft.core.component.DataComponents.LORE, new net.minecraft.world.item.component.ItemLore(List.of(
			Component.literal(line1).withStyle(s -> s.withColor(0xE8DCC8).withItalic(true)),
			Component.literal(line2).withStyle(s -> s.withColor(0x9AD8FF).withItalic(false))
		)));
		net.minecraft.nbt.CompoundTag t = new net.minecraft.nbt.CompoundTag();
		t.putString("bm_quest", qid);
		it.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(t));
		return it;
	}

	private static boolean isQuestItem(ItemStack st, String qid) {
		if (st == null || st.isEmpty()) return false;
		var cd = st.get(net.minecraft.core.component.DataComponents.CUSTOM_DATA);
		return cd != null && qid.equals(cd.copyTag().getStringOr("bm_quest", ""));
	}

	private static void triggerKitsyFinale(ServerLevel lv, ServerPlayer p) {
		Town.House h = Town.of(p.getUUID());
		h.did.put("q.kitsy.mask", 0L);
		Town.touch();
		lv.sendParticles(ParticleTypes.CHERRY_LEAVES, p.getX(), p.getY() + 1.5, p.getZ(), 30, 1.8, 1.0, 1.8, 0.04);
		lv.sendParticles(ParticleTypes.SNOWFLAKE, p.getX(), p.getY() + 1.5, p.getZ(), 24, 1.8, 1.0, 1.8, 0.04);
		lv.playSound(null, p.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, SoundSource.PLAYERS, 1.0f, 1.2f);
		p.sendSystemMessage(Component.literal("\u2726 Four seasons spiral together — Kitsie leaps into view with Pearlman's Seasonal Earth Gem!").withColor(0xFFB07A));
		MythicPack.spawnWildTrial(p, MythicPack.KITSY);
	}

	private static boolean hasFollowerOut(ServerPlayer p, String key) {
		for (var f : Crew.mine(p, 36)) {
			var ci = Crew.info(f);
			if (ci != null && key.equals(ci.key()) && f.isAlive()) return true;
		}
		return false;
	}

	private static boolean nearBlock(ServerLevel lv, BlockPos c, net.minecraft.world.level.block.Block blk, int r) {
		for (BlockPos bp : BlockPos.betweenClosed(c.offset(-r, -r, -r), c.offset(r, r, r))) {
			if (lv.isLoaded(bp) && lv.getBlockState(bp).is(blk)) return true;
		}
		return false;
	}

	private static boolean nearPlayingJukebox(ServerLevel lv, BlockPos c, int r) {
		for (BlockPos bp : BlockPos.betweenClosed(c.offset(-r, -4, -r), c.offset(r, 4, r))) {
			if (lv.isLoaded(bp) && lv.getBlockEntity(bp) instanceof JukeboxBlockEntity jb && jb.getSongPlayer().isPlaying()) return true;
		}
		return false;
	}

	private static String biomePath(ServerLevel lv, BlockPos pos) {
		return lv.getBiome(pos).unwrapKey().map(k -> k.identifier().getPath()).orElse("");
	}

	private static boolean isSnowyBiome(String bio) {
		return bio.contains("snow") || bio.contains("ice") || bio.contains("frozen") || bio.contains("grove") || bio.contains("peaks");
	}

	private static boolean isOrchardItem(ItemStack st) {
		return st.is(Items.APPLE) || st.is(Items.SWEET_BERRIES) || st.is(Items.GLOW_BERRIES) || st.is(Items.MELON_SLICE)
			|| st.is(Items.WHEAT) || st.is(Items.CARROT) || st.is(Items.POTATO) || st.is(Items.PUMPKIN) || st.is(Items.OAK_SAPLING) || st.is(Items.PALE_OAK_SAPLING);
	}

	static void stopping() {
		BOAT_LAST.clear();
		BOAT_DIST.clear();
		STAR_TICKS.clear();
		FISH_BASE.clear();
		LAST_SNEAK.clear();
		HORN_CD.clear();
		HONEY_BASE.clear();
	}
}
