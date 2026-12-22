package net.blackmarket.companion.life;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.blackmarket.companion.body.Crew;
import net.blackmarket.companion.body.Present;
import net.blackmarket.companion.ui.Dex;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.NoticeDialog;
import net.minecraft.server.dialog.body.DialogBody;
import net.minecraft.server.dialog.body.PlainMessage;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Cushion;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.decoration.painting.Painting;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.BedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.entity.RandomizableContainerBlockEntity;
import net.minecraft.world.level.block.entity.ShelfBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.scores.ScoreHolder;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 3.6o: ROOMS OF THEIR OWN. The owner: "Implement the rooms, a place for followers to stay if they aren't active, only if a frame is up. Certain followers should
 * like certain things in their rooms ... If you put chests or other storage containers in their rooms, they will fill them with custom belongings (and they prefer
 * if you don't steal them). The more you decorate and improve their room, the more bonus bond points you get."
 *
 * An item renamed "<Name>'s Room" in an item frame makes the room round it theirs. While that follower isn't out with you, it's in there. The body is the pack's own framed
 * follower's (p68): a hidden stand is its owner, carrying your scores for it, so it wears what you've dressed it in. Call it and it's gone from its room;
 * send it home and it's back. Nothing of it is saved standing: it's put away when nobody's near and when the server stops.
 */
public final class Rooms {
	private Rooms() {}

	static final String ANCHOR = "bm.rma", PET = "bm.rmpet";
	private static final String[] TIER = { "A bare spot", "A start", "Snug", "Homely", "Splendid", "Perfect" };
	private static final int[] TIER_AT = { 0, 20, 40, 60, 80, 95 };
	private static final Pattern SIGN = Pattern.compile("(?i)^\\s*(.+?)\\s+room\\s*$");

	// ------------------------------------------------------------------------------------------------ what's kept with the world
	static final class Room { String dim, owner, ownerName, key; int x, y, z; }
	static final class Home { int best; long visitDay = -1; boolean moved; Map<String, Long> taken = new HashMap<>(); Set<String> put = new HashSet<>(), shown = new HashSet<>(); }
	static final class Data { Map<String, Room> rooms = new HashMap<>(); Map<String, Home> homes = new HashMap<>(); }
	private static Data data = new Data();
	private static Path file;
	private static boolean dirty;
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	record Thing(net.minecraft.world.item.Item item, String name, String note) {}
	private static final Map<String, List<Thing>> THINGS = new HashMap<>();

	// ------------------------------------------------------------------------------------------------ and what isn't
	static final class Scan {
		boolean closed, bed, light; int score, decor, favs, seats, gifts;
		final Set<BlockPos> cells = new HashSet<>(); final List<BlockPos> stands = new ArrayList<>(), boxes = new ArrayList<>(), beds = new ArrayList<>(), liked = new ArrayList<>();
		final Set<String> likedKinds = new HashSet<>(); final List<ItemFrame> empty = new ArrayList<>();
	}
	static final class Live {
		String id; Room r; Home h; TamableAnimal host; ArmorStand anchor; Scan scan;
		int scanAt = -1000, retry, nextAct, nextStock, nextHint, lastIn = -100000, outside, changed, seenScore = -1, miss, taskUntil;
		String task = ""; BlockPos at; Cushion cushion;
		String visiting; int visitAt; boolean arrived, answered; Component say;
	}
	private static final Map<String, Live> LIVE = new HashMap<>();
	private static final Map<UUID, Integer> STRAY = new HashMap<>(), TOLD = new HashMap<>();
	/** (Quips) the pack's own notes about a framed follower aren't about this */
	private static int hushUntil = -1;
	static boolean hush(Component c) { if (Life.now > hushUntil) return false; String t = c.getString(); return t.contains("frame") || t.contains("goes home") || t.contains("heads home") || t.contains("won't come out"); }

	public static void init() {
		Present.watch(ANCHOR, PET);
		String who = null;
		for (String l : Words.lines("belongings.txt")) {
			if (l.startsWith("@")) { who = l.substring(1).trim(); THINGS.put(who, new ArrayList<>()); continue; }
			int c = l.indexOf(": "), t = l.indexOf(" ~ ");
			var item = BuiltInRegistries.ITEM.getOptional(Identifier.withDefaultNamespace(l.substring(0, c)));
			if (item.isPresent()) THINGS.get(who).add(new Thing(item.get(), l.substring(c + 2, t), l.substring(t + 3)));
		}
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.register((player, level, hand, e, hit) -> {
			if (!(player instanceof ServerPlayer p) || !(e instanceof ItemFrame) || p.isSecondaryUseActive() || p.isSpectator()) return InteractionResult.PASS;
			Room r = data.rooms.get(e.getUUID().toString());
			if (r == null) return InteractionResult.PASS;
			page(p, e.getUUID().toString(), r);
			return InteractionResult.SUCCESS;
		});
	}

	static void load(MinecraftServer s) {
		file = s.getWorldPath(LevelResource.ROOT).resolve("data").resolve("bmcompanion_rooms.json");
		data = new Data(); LIVE.clear(); STRAY.clear(); TOLD.clear(); hushUntil = -1; dirty = false;
		try { if (Files.exists(file)) { Data d = GSON.fromJson(Files.readString(file), Data.class); if (d != null && d.rooms != null && d.homes != null) data = d; } }
		catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: followers' rooms didn't load: {}", e.toString()); }
	}

	static void save() {
		if (!dirty || file == null) return;
		try {
			Files.createDirectories(file.getParent());
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, GSON.toJson(data));
			Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING, java.nio.file.StandardCopyOption.ATOMIC_MOVE);
			dirty = false;
		} catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: followers' rooms didn't save: {}", e.toString()); }
	}

	/** (Outlive, before the pack's own stop): nobody's saved standing in a room */
	public static void stopping(MinecraftServer s) {
		for (Live l : LIVE.values()) away(l);
		LIVE.clear();
		save();
	}

	private static Home home(Room r) { return data.homes.computeIfAbsent(r.owner + "|" + r.key, k -> new Home()); }
	private static ServerPlayer owner(MinecraftServer s, Room r) { return s.getPlayerList().getPlayer(UUID.fromString(r.owner)); }
	private static Crew.Info info(String key) { for (Crew.Info i : Crew.everyone()) if (i.key().equals(key)) return i; return null; }
	private static ServerLevel level(MinecraftServer s, Room r) { for (ServerLevel l : s.getAllLevels()) if (l.dimension().identifier().toString().equals(r.dim)) return l; return null; }
	static int tier(int score) { int t = 0; for (int i = 0; i < TIER_AT.length; i++) if (score >= TIER_AT[i]) t = i; return t; }

	/** "Emma's Room" -> emma */
	static String who(ItemStack st) {
		Component n = st.get(DataComponents.CUSTOM_NAME);
		if (n == null) return null;
		Matcher m = SIGN.matcher(n.getString().replace('\u2019', '\'').replace('\u2018', '\'').replace('`', '\''));
		if (!m.matches()) return null;
		String t = m.group(1).toLowerCase(Locale.ROOT).trim();
		String k = named(t.replaceAll("('s|'|s')$", ""));
		if (k == null && t.endsWith("s'")) k = named(t.substring(0, t.length() - 1));
		return k != null ? k : t.endsWith("s") ? named(t.substring(0, t.length() - 1)) : null;
	}

	private static String named(String t) {
		t = t.replaceAll("^(the|mr\\.?) ", "");
		if (t.isEmpty()) return null;
		for (Crew.Info i : Crew.everyone()) if (i.key().equals(t) || i.name().toLowerCase(Locale.ROOT).replaceAll("^(the|mr\\.?) ", "").equals(t)) return i.key();
		for (Crew.Info i : Crew.everyone()) for (String w : i.name().toLowerCase(Locale.ROOT).split("[ ,.]+")) if (w.length() > 2 && w.equals(t) && !Set.of("the", "king", "queen", "dread").contains(w)) return i.key();
		return null;
	}

	// ------------------------------------------------------------------------------------------------ every tick (Life)
	static void tick(MinecraftServer s) {
		if (Life.now % 5 == 0) for (Live l : LIVE.values()) if (l.host != null && out(s, l.r)) away(l);
		if (Life.now % 40 == 7) for (ServerPlayer p : s.getPlayerList().getPlayers()) if (p.level() instanceof ServerLevel lv) find(s, lv, p);
		if (Life.now % 20 != 3) return;
		strays();
		for (var e : List.copyOf(data.rooms.entrySet())) {
			try { room(s, e.getKey(), e.getValue()); }
			catch (Exception x) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: {}'s room", e.getValue().key, x); LIVE.remove(e.getKey()); }
		}
		if (Life.now % 6000 == 3) save();
	}

	/** frames with a name on them, round you */
	private static void find(MinecraftServer s, ServerLevel lv, ServerPlayer p) {
		for (ItemFrame f : lv.getEntitiesOfClass(ItemFrame.class, p.getBoundingBox().inflate(16))) {
			String key = who(f.getItem()), id = f.getUUID().toString();
			if (key == null || f.entityTags().contains("bm.ff") || p.isSpectator()) continue;
			Room had = data.rooms.get(id);
			if (had != null && had.key.equals(key)) continue;
			ServerPlayer near = p;
			for (ServerPlayer q : lv.players()) if (!q.isSpectator() && q.distanceToSqr(f) < near.distanceToSqr(f)) near = q;
			if (near.distanceTo(f) > 8) continue;
			String no = null, name = info(key).name();
			if (key.equals("chaos") || s.getFunctions().get(Identifier.fromNamespaceAndPath("bm", "p68/spawn_" + key)).isEmpty()) no = name + " won't settle down in a room.";
			else if (!Dex.met(near, key)) no = "You haven't met " + name + " yet.";
			else for (var e : data.rooms.entrySet()) if (!e.getKey().equals(id) && e.getValue().key.equals(key) && e.getValue().owner.equals(near.getUUID().toString()))
				no = name + " has a room already, at " + e.getValue().x + " " + e.getValue().y + " " + e.getValue().z + ".";
			if (no != null) {
				if (Life.now - TOLD.getOrDefault(f.getUUID(), -100000) > 1200) { TOLD.put(f.getUUID(), Life.now); near.sendOverlayMessage(Component.literal(no).withColor(0xC8B090)); }
				continue;
			}
			Room r = new Room();
			r.dim = lv.dimension().identifier().toString(); r.owner = near.getUUID().toString(); r.ownerName = near.getScoreboardName(); r.key = key;
			BlockPos b = f.blockPosition(); r.x = b.getX(); r.y = b.getY(); r.z = b.getZ();
			Live old = LIVE.remove(id);
			if (old != null) away(old);
			data.rooms.put(id, r); dirty = true;
			near.sendOverlayMessage(Component.literal(name + "'s Room! ").withColor(info(key).color()).append(Component.literal("Right-click the frame to see how it's doing.").withColor(0xAAAAAA)));
		}
	}

	/** its follower's out with its owner */
	private static boolean out(MinecraftServer s, Room r) {
		Crew.Info i = info(r.key);
		Set<Entity> all = i == null ? null : Present.entities(i.tag());
		if (all == null) { ServerPlayer p = owner(s, r); if (p != null) for (TamableAnimal f : Crew.mine(p, 64)) if (Crew.info(f) == i) return true; return false; }
		for (Entity e : all) if (e instanceof TamableAnimal t && t.isAlive() && !t.entityTags().contains("bm.ffpet") && t.getOwnerReference() != null && t.getOwnerReference().getUUID().toString().equals(r.owner)) return true;
		return false;
	}

	private static void room(MinecraftServer s, String id, Room r) {
		ServerLevel lv = level(s, r);
		BlockPos b = new BlockPos(r.x, r.y, r.z);
		Live l = LIVE.get(id);
		if (lv == null || !lv.isPositionEntityTicking(b)) { if (l != null) { away(l); LIVE.remove(id); } return; }
		ServerPlayer near = null;
		for (ServerPlayer p : lv.players()) if (!p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(b)) < 48 * 48 && (near == null || p.distanceToSqr(Vec3.atCenterOf(b)) < near.distanceToSqr(Vec3.atCenterOf(b)))) near = p;
		if (near == null) { if (l != null) { away(l); LIVE.remove(id); } return; }
		if (l == null) { l = new Live(); l.id = id; l.r = r; l.h = home(r); l.nextStock = Life.now + 100; l.nextHint = Life.now + 600; l.retry = Life.now + 30; LIVE.put(id, l); }
		if (!(lv.getEntity(UUID.fromString(id)) instanceof ItemFrame f) || !r.key.equals(who(f.getItem()))) {
			if (++l.miss < 3) return;                                             // (the chunk's things may come in after it)
			away(l); LIVE.remove(id); data.rooms.remove(id); dirty = true; return;
		}
		l.miss = 0;
		if (l.scan == null || Life.now - l.scanAt >= 100) { l.scan = scan(lv, f, r); l.scanAt = Life.now; }
		if (out(s, r)) { if (l.host != null) away(l); l.retry = Life.now + 60; return; }
		if (l.host == null || !l.host.isAlive()) {
			if (l.host != null) { away(l); l.retry = Life.now + 200; }
			if (Life.now < l.retry) return;
			l.retry = Life.now + 600;
			in(s, lv, l, f);
			if (l.host == null) return;
		}
		live(s, lv, l, near);
	}

	// ------------------------------------------------------------------------------------------------ in and out
	private static void in(MinecraftServer s, ServerLevel lv, Live l, ItemFrame f) {
		if (l.scan.stands.isEmpty()) return;
		BlockPos at = l.scan.stands.get(0);
		for (BlockPos b : l.scan.stands) if (b.distSqr(f.blockPosition()) < at.distSqr(f.blockPosition())) at = b;
		UUID u = UUID.randomUUID();
		Vec3 v = Vec3.atBottomCenterOf(at);
		String ints = (int) (u.getMostSignificantBits() >> 32) + "," + (int) u.getMostSignificantBits() + "," + (int) (u.getLeastSignificantBits() >> 32) + "," + (int) u.getLeastSignificantBits();
		Life.at(f, String.format(Locale.ROOT, "summon minecraft:armor_stand %.2f %.2f %.2f {UUID:[I;%s],Rotation:[%.1ff,0f],Tags:[\"%s\"],Marker:1b,Invisible:1b,NoGravity:1b,Invulnerable:1b,Silent:1b}",
			v.x, v.y, v.z, ints, f.getDirection().getAxis().isHorizontal() ? f.getDirection().toYRot() : 0f, ANCHOR));
		if (!(lv.getEntity(u) instanceof ArmorStand a)) return;
		// (your scores for it: its form, its outfit, its honours)
		var sb = s.getScoreboard();
		for (var e : List.copyOf(sb.listPlayerScores(ScoreHolder.forNameOnly(l.r.ownerName)).object2IntEntrySet())) {
			String o = e.getKey().getName();
			if (e.getIntValue() == 0 || !o.startsWith("bm.") || o.startsWith("bm.ff") || e.getKey().getCriteria().isReadOnly() || Set.of("bm.pid", "bm.act", "bm.menu", "bm.orph").contains(o)) continue;
			sb.getOrCreatePlayerScore(a, e.getKey()).set(e.getIntValue());
		}
		hushUntil = Life.now + 5;
		Life.at(a, "function bm:p21/pid");
		Life.at(a, "scoreboard players operation #ff bm.pid = @s bm.pid");
		Life.at(a, "execute at @s run function bm:p68/spawn_" + l.r.key);
		var pid = sb.getObjective("bm.pid");
		var mine = pid == null ? null : sb.getPlayerScoreInfo(a, pid);
		if (mine != null) for (TamableAnimal t : lv.getEntitiesOfClass(TamableAnimal.class, a.getBoundingBox().inflate(10), x -> x.entityTags().contains("bm.ffpet"))) {
			var i = sb.getPlayerScoreInfo(t, pid);
			if (i != null && i.value() == mine.value()) { l.host = t; break; }
		}
		if (l.host == null) { sb.resetAllPlayerScores(a); a.discard(); return; }                    // (it won't come out just now: a Dread Night, a rest after a faint)
		l.anchor = a;
		l.host.addTag(PET);
		Life.at(l.host, "data merge entity @s {Invulnerable:1b}");
		l.host.setHealth(l.host.getMaxHealth());
		if (!l.scan.cells.contains(l.host.blockPosition())) l.host.teleportTo(v.x, v.y, v.z);
		l.nextAct = Life.now + 60; l.task = ""; l.visiting = null; l.outside = 0;
	}

	private static void away(Live l) {
		stop(l);
		if (l.host != null && l.host.isAlive()) { hushUntil = Life.now + 5; Life.at(l.host, "execute at @s run function bm:p68/drop"); }
		if (l.anchor != null) { if (l.anchor.level().getServer() != null) l.anchor.level().getServer().getScoreboard().resetAllPlayerScores(l.anchor); l.anchor.discard(); }
		l.host = null; l.anchor = null; l.visiting = null;
	}

	/** one that's been left standing somehow (a crash, a chunk that went first) */
	private static void strays() {
		Set<Entity> ours = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Live l : LIVE.values()) { if (l.host != null) ours.add(l.host); if (l.anchor != null) ours.add(l.anchor); }
		for (Entity e : Present.watched(ANCHOR)) if (!ours.contains(e)) e.discard();
		for (Entity e : Present.watched(PET)) {
			if (ours.contains(e)) continue;
			int n = STRAY.merge(e.getUUID(), 1, Integer::sum);
			if (n == 3 || n == 8) { hushUntil = Life.now + 5; Life.at(e, "execute at @s run function bm:p68/drop"); }
			if (n > 14) { e.discard(); STRAY.remove(e.getUUID()); }
		}
		if (Life.now % 1200 == 3) STRAY.clear();
	}

	// ------------------------------------------------------------------------------------------------ the room itself
	private static boolean wall(ServerLevel lv, BlockPos p, BlockState b) {
		Block k = b.getBlock();
		return b.isCollisionShapeFullBlock(lv, p) || k instanceof DoorBlock || k instanceof TrapDoorBlock || k instanceof FenceBlock || k instanceof FenceGateBlock || k instanceof WallBlock
			|| k instanceof IronBarsBlock || k instanceof StairBlock || k instanceof SlabBlock;
	}

	private static Set<BlockPos> flood(ServerLevel lv, BlockPos from) {
		Set<BlockPos> in = new HashSet<>();
		if (wall(lv, from, lv.getBlockState(from))) return null;
		ArrayDeque<BlockPos> q = new ArrayDeque<>(); q.add(from); in.add(from);
		while (!q.isEmpty()) {
			BlockPos c = q.poll();
			for (Direction d : Direction.values()) {
				BlockPos n = c.relative(d);
				if (in.contains(n) || !lv.isLoaded(n) || wall(lv, n, lv.getBlockState(n))) continue;
				if (in.size() > 1600 || Math.abs(n.getX() - from.getX()) > 18 || Math.abs(n.getZ() - from.getZ()) > 18 || Math.abs(n.getY() - from.getY()) > 12) return null;
				in.add(n); q.add(n);
			}
		}
		return in.size() < 4 ? null : in;
	}

	private static final String[] DECOR = { "potted", "flower_pot", "carpet", "banner", "candle", "lantern", "_head", "skull", "decorated_pot", "bookshelf", "stained_glass", "jukebox", "campfire", "bell",
		"chain", "glazed", "leaves", "sapling", "cake", "lectern", "loom", "cartography", "anvil", "enchanting", "brewing", "cauldron", "note_block", "amethyst", "coral", "sea_pickle", "shelf", "wool",
		"quartz", "vine", "moss", "azalea", "globe", "target", "smithing", "grindstone", "lightning_rod", "copper_bulb", "end_rod", "beacon", "dragon_egg", "tinted", "sculk", "froglight", "curtain", "statue" };

	static Scan scan(ServerLevel lv, ItemFrame f, Room r) {
		Scan s = new Scan();
		BlockPos b = f.blockPosition();
		Set<BlockPos> in = flood(lv, b);
		if (in == null) in = flood(lv, b.relative(f.getDirection().getOpposite(), 2));            // (hung outside, by the door)
		s.closed = in != null;
		if (in == null) for (BlockPos p : BlockPos.betweenClosed(b.offset(-5, -3, -5), b.offset(5, 2, 5))) if (!wall(lv, p, lv.getBlockState(p))) s.cells.add(p.immutable());
		if (in != null) s.cells.addAll(in);
		Set<BlockPos> seen = new HashSet<>(s.cells);
		for (BlockPos c : s.cells) for (Direction d : Direction.values()) seen.add(c.relative(d));
		Set<String> decor = new HashSet<>();
		for (BlockPos p : seen) {
			BlockState st = lv.getBlockState(p);
			if (st.isAir()) continue;
			String id = BuiltInRegistries.BLOCK.getKey(st.getBlock()).getPath();
			if (st.getLightEmission() >= 7) s.light = true;
			if (st.getBlock() instanceof BedBlock && st.getValue(BedBlock.PART) == BedPart.HEAD) { s.bed = true; s.beds.add(p); }
			if (Tastes.likes(r.key, st)) { s.likedKinds.add(id); if (s.liked.size() < 24) s.liked.add(p); }
			else if (st.is(BlockTags.FLOWERS)) decor.add(id);
			else for (String k : DECOR) if (id.contains(k)) { decor.add(id); break; }
			if (st.hasBlockEntity() && s.boxes.size() < 24) {
				var be = lv.getBlockEntity(p);
				if (be instanceof ShelfBlockEntity || be instanceof RandomizableContainerBlockEntity x && x.getLootTable() == null && x.getContainerSize() >= 27) s.boxes.add(p);
			}
		}
		for (BlockPos c : s.cells) if (lv.getBlockState(c).getCollisionShape(lv, c).isEmpty() && lv.getFluidState(c).isEmpty() && lv.getBlockState(c.above()).getCollisionShape(lv, c.above()).isEmpty()
			&& lv.getBlockState(c.below()).isFaceSturdy(lv, c.below(), Direction.UP)) s.stands.add(c);
		AABB box = null;
		for (BlockPos c : s.cells) box = box == null ? new AABB(c) : box.minmax(new AABB(c));
		int hung = 0;
		if (box != null) {
			for (Painting p : lv.getEntitiesOfClass(Painting.class, box.inflate(0.6))) if (hung < 3) hung++;
			int frames = 0;
			for (ItemFrame i : lv.getEntitiesOfClass(ItemFrame.class, box.inflate(0.3))) {
				if (i == f || !s.cells.contains(i.blockPosition())) continue;
				if (i.getItem().isEmpty()) { s.empty.add(i); continue; }
				if (frames++ < 3) hung++;
				if (present(i.getItem(), r)) s.gifts++;
			}
			if (!lv.getEntitiesOfClass(ArmorStand.class, box, a -> !a.isMarker() && !a.isInvisible()).isEmpty()) hung++;
			s.seats = lv.getEntitiesOfClass(Cushion.class, box, c -> true).size();
		}
		for (BlockPos p : s.boxes) if (lv.getBlockEntity(p) instanceof ShelfBlockEntity x) for (ItemStack i : x.getItems()) if (!i.isEmpty() && present(i, r)) s.gifts++;
		s.decor = decor.size() + hung;
		s.favs = s.likedKinds.size();
		int fav = Tastes.of(r.key) == null ? Math.min(24, Math.max(0, s.decor - 8) * 6) : Math.min(24, s.favs * 6);
		s.score = (s.closed ? 15 + Math.min(5, s.cells.size() / 12) : 0) + (s.bed ? 10 : 0) + (s.light ? 10 : 0) + fav + Math.min(24, s.decor * 2) + (s.boxes.isEmpty() ? 0 : 5) + (s.seats > 0 ? 3 : 0) + (s.gifts > 0 ? 4 : 0);
		s.score = Math.min(s.closed ? 100 : 45, s.score);
		return s;
	}

	/** something it's fond of, or that you gave it, on show */
	private static boolean present(ItemStack st, Room r) {
		String id = BuiltInRegistries.ITEM.getKey(st.getItem()).toString();
		Bonds.Memo m = Bonds.peek(UUID.fromString(r.owner), r.key);
		return Tastes.gift(r.key, id) || m != null && (m.gifts.containsKey(id) || m.gifts.containsKey(id.substring(id.indexOf(':') + 1)));
	}

	// ------------------------------------------------------------------------------------------------ living in it
	private static void live(MinecraftServer s, ServerLevel lv, Live l, ServerPlayer near) {
		TamableAnimal f = l.host;
		ServerPlayer own = owner(s, l.r);
		if (own != null && (own.level() != lv || own.isSpectator() || own.distanceTo(f) > 48)) own = null;
		Life.S st = Life.state(f);
		if (st != null) {
			st.owner = own != null ? own : near;
			st.flags = (f.isInSittingPose() ? 1 : 0) | (f.isPassenger() ? 2 : 0) | (st.lying != 0 ? 4 | (st.lying == 1 ? 128 : 256) : 0) | (f.isNoAi() ? 32 : 0);
			if (st.lookUntil < Life.now) st.lookId = -1;
		}
		boolean close = near.distanceTo(f) < 14, trance = f.entityTags().contains(Trance.TAG);
		if (l.visiting != null) { visit(lv, l, st, near, close); return; }
		if (trance) return;
		if (own != null) welcome(l, st, own);
		belongings(lv, l, st, near);
		if (st == null) { if (Life.now >= l.nextAct && f.getNavigation().isDone()) { l.nextAct = Life.now + 100 + rnd(160); wander(l, null); } tether(l, null); return; }
		if (doing(lv, l, st, near, close)) return;
		if (tether(l, st) || Life.now < l.nextAct || !Life.free(st) || st.moveTo != null) return;
		choose(lv, l, st, near, close);
	}

	private static int rnd(int n) { return ThreadLocalRandom.current().nextInt(n); }

	/** you've come in; you've done it up; what's wanting */
	private static void welcome(Live l, Life.S st, ServerPlayer p) {
		TamableAnimal f = l.host;
		boolean in = l.scan.cells.contains(p.blockPosition()) || l.scan.cells.contains(p.blockPosition().above());
		if (!in) return;
		String key = l.r.key, name = info(key).name();
		boolean lines = st != null;
		int score = l.scan.score;
		if (l.seenScore != score) { l.seenScore = score; l.changed = Life.now; }
		boolean fresh = Life.now - l.lastIn > 1200;
		l.lastIn = Life.now;
		if (st != null && st.lying != 0) return;                                                    // (let it sleep)
		if (score > l.h.best && (Life.now - l.changed >= 100 || l.h.best == 0)) {
			int was = l.h.best, n = Math.max(1, score / 2 - was / 2);
			String what = !l.h.moved ? "r.move" : score >= 95 && was < 95 ? "r.top" : "r.better";
			if (lines && !Words.say(p, f, Dangers.word(key, what), Chatter.Kind.ANSWER, "happy", "cheer")) return;       // (it'll say so when it can)
			l.h.best = score; l.h.moved = true; dirty = true;
			bond(l, st, p, n);
			Life.particles(f, "minecraft:heart", 4);
			if (tier(score) > tier(was)) p.sendOverlayMessage(Component.literal(name + "'s Room: ").withColor(info(key).color()).append(Component.literal(TIER[tier(score)] + "  " + score + "/100").withColor(0xFFE08A)));
			l.nextHint = Math.max(l.nextHint, Life.now + 400);
			return;
		}
		long day = Hearts.day(p);
		if (l.h.visitDay != day) {
			if (lines && !Words.say(p, f, Dangers.word(key, "r.home"), Chatter.Kind.ANSWER, "happy", "wave")) return;
			l.h.visitDay = day; dirty = true;
			bond(l, st, p, 1 + 2 * tier(score));                                                  // (the better the room, the more it's worth to call in)
			if (st != null) Hearts.feel(st, 4 + 2 * tier(score));
			return;
		}
		if (!lines) return;
		if (fresh) { Words.say(p, f, Dangers.word(key, "r.home"), Chatter.Kind.REACT, "happy", "wave"); return; }
		if (Life.now < l.nextHint || !Chatter.quiet(p)) return;
		List<String> want = new ArrayList<>();
		if (!l.scan.closed) want.add("r.open");
		if (!l.scan.bed) want.add("r.bed");
		if (!l.scan.light) want.add("r.light");
		if (l.scan.favs < 4) want.add("r.fav");
		if (l.scan.decor < 8) want.add("r.decor");
		if (want.isEmpty()) { l.nextHint = Life.now + 6000; return; }
		String what = want.get(rnd(want.size())), line = Dangers.word(key, what);
		if (line != null && line.contains("{thing}")) { String t = missing(l); if (t == null) return; line = with(line, "{thing}", t); }
		if (Words.say(p, f, line, Chatter.Kind.REACT, "", "")) l.nextHint = Life.now + 2400 + rnd(1600);
	}

	private static void bond(Live l, Life.S st, ServerPlayer p, int n) {
		if (st != null) { st.owner = p; Memory.gain(st, n); } else Bonds.gain(p.getUUID(), l.r.key, n);
		Speech.note(p, l.host, Component.literal((n > 0 ? "+" : "") + n + " bond").withColor(n > 0 ? 0xFF9AC8 : 0xC08080));
	}

	private static final Map<String, String> NICE = Map.ofEntries(Map.entry("bed", "a bed"), Map.entry("carpet", "a carpet"), Map.entry("wool", "some wool"), Map.entry("flower", "some flowers"),
		Map.entry("coral", "some coral"), Map.entry("leaves", "some leaves"), Map.entry("log", "a good log"), Map.entry("sapling", "a sapling"), Map.entry("berry", "a berry bush"), Map.entry("moss", "some moss"),
		Map.entry("azalea", "an azalea"), Map.entry("stained_glass", "some coloured glass"), Map.entry("glazed_terracotta", "some glazed terracotta"), Map.entry("amethyst", "some amethyst"), Map.entry("shelf", "a shelf"),
		Map.entry("snow", "some snow"), Map.entry("ice", "a bit of ice"), Map.entry("blue_ice", "some blue ice"), Map.entry("packed_ice", "some packed ice"), Map.entry("hay_block", "a hay bale"), Map.entry("gold_block", "a block of gold"),
		Map.entry("emerald_block", "a block of emerald"), Map.entry("raw_gold", "a block of raw gold"), Map.entry("raw_iron_block", "a block of raw iron"), Map.entry("deepslate", "some deepslate"), Map.entry("obsidian", "some obsidian"),
		Map.entry("glowstone", "some glowstone"), Map.entry("tnt", "some TNT"), Map.entry("rail", "a bit of rail"), Map.entry("scaffolding", "some scaffolding"), Map.entry("kelp", "some kelp"), Map.entry("sea_pickle", "a sea pickle"),
		Map.entry("water_cauldron", "a cauldron of water"), Map.entry("lava_cauldron", "a cauldron of lava"), Map.entry("magma", "a magma block"), Map.entry("sculk", "a bit of sculk"), Map.entry("chiseled_quartz", "some carved quartz"),
		Map.entry("cartography", "a cartography table"), Map.entry("repeater", "a repeater"), Map.entry("redstone", "some redstone"), Map.entry("flowering", "a flowering azalea"), Map.entry("chain", "a length of chain"),
		Map.entry("iron_chain", "a length of chain"), Map.entry("trapdoor", "a trapdoor"), Map.entry("enchanting_table", "an enchanting table"), Map.entry("anvil", "an anvil"), Map.entry("observer", "an observer"), Map.entry("shroomlight", "a shroomlight"));
	private static final Set<String> SKIP = Set.of("chiseled", "command", "fire", "lava", "shield", "string", "armor_stand", "painting", "cushion", "farmland");

	private static List<String> wants(Live l) {
		Tastes.Taste t = Tastes.of(l.r.key);
		List<String> out = new ArrayList<>();
		if (t == null) return out;
		for (String b : t.blocks()) {
			boolean has = false;
			for (String k : l.scan.likedKinds) has |= ("_" + k + "_").contains("_" + b + "_") || b.equals("flower") && !k.contains("pot");
			if (!has && !SKIP.contains(b)) out.add(NICE.getOrDefault(b, ("aeiou".indexOf(b.charAt(0)) >= 0 ? "an " : "a ") + b.replace('_', ' ')));
		}
		return out;
	}
	private static String missing(Live l) { List<String> w = wants(l); return w.isEmpty() ? null : w.get(rnd(w.size())); }

	/** a name put into a line, with a capital where a sentence starts, and all in capitals for one who talks in them */
	private static String with(String line, String slot, String t) {
		StringBuilder b = new StringBuilder(line);
		boolean loud = line.replace(slot, "").chars().noneMatch(Character::isLowerCase) && line.length() > slot.length() + 8;
		for (int i; (i = b.indexOf(slot)) >= 0; ) {
			String before = b.substring(0, i).replaceAll("[\\s\"'(]+$", "");
			boolean start = before.isEmpty() || ".!?:".indexOf(before.charAt(before.length() - 1)) >= 0;
			b.replace(i, i + slot.length(), loud ? t.toUpperCase(Locale.ROOT) : start ? Character.toUpperCase(t.charAt(0)) + t.substring(1) : t);
		}
		return b.toString();
	}

	// ------------------------------------------------------------------------------------------------ its belongings
	private static String mark(Live l, int i) { return l.r.key + ":" + i + ":" + l.r.owner.substring(0, 8); }
	private static String marked(ItemStack st) { if (st.isEmpty()) return null; CustomData c = st.get(DataComponents.CUSTOM_DATA); return c == null ? null : c.copyTag().getStringOr("bmb", null); }

	private static ItemStack thing(Live l, int i) {
		Thing t = THINGS.get(l.r.key).get(i);
		ItemStack it = new ItemStack(t.item);
		CompoundTag c = new CompoundTag(); c.putString("bmb", mark(l, i));
		CustomData.set(DataComponents.CUSTOM_DATA, it, c);
		Crew.Info in = info(l.r.key);
		it.set(DataComponents.CUSTOM_NAME, Component.literal(t.name).withStyle(s -> s.withColor(in.color()).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal(t.note).withStyle(s -> s.withColor(0xAAAAAA).withItalic(true)), Component.literal("Belongs to " + in.name()).withStyle(s -> s.withColor(0x707070).withItalic(false)))));
		return it;
	}

	private static void belongings(ServerLevel lv, Live l, Life.S st, ServerPlayer near) {
		List<Thing> all = THINGS.get(l.r.key);
		if (all == null || Life.now % 40 >= 20) return;
		for (ServerPlayer p : lv.players()) if (p.containerMenu != p.inventoryMenu && p.distanceTo(l.host) < 40) return;         // (somebody's looking through them: wait and see)
		Map<String, Integer> have = new HashMap<>();
		for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof Container c) for (int k = 0; k < c.getContainerSize(); k++) { String m = marked(c.getItem(k)); if (m != null) have.merge(m, 1, Integer::sum); }
		long day = lv.getServer().overworld().getDefaultClockTime() / 24000L;
		for (int i = 0; i < all.size(); i++) {
			String m = mark(l, i), n = String.valueOf(i);
			boolean here = have.containsKey(m);
			if (here && l.h.taken.containsKey(n)) {                                                      // (you put it back)
				if (st != null && st.lying == 0 && near.distanceTo(l.host) < 16 && !Words.say(near, l.host, Dangers.word(l.r.key, "r.back"), Chatter.Kind.ANSWER, "happy", "nod")) return;
				long was = l.h.taken.remove(n);
				l.h.put.add(n); dirty = true;
				if (was >= 0 && near.getUUID().toString().equals(l.r.owner)) { bond(l, st, near, 2); if (st != null) Hearts.feel(st, 12); }
				return;
			}
			if (here) { if (l.h.put.add(n)) dirty = true; continue; }
			if (!l.h.put.contains(n)) continue;
			ServerPlayer thief = null;
			for (ServerPlayer p : lv.players()) if (p.distanceTo(l.host) < 32) for (int k = 0; k < p.getInventory().getContainerSize() && thief == null; k++) if (m.equals(marked(p.getInventory().getItem(k)))) thief = p;
			if (thief != null && st != null && !st.f.entityTags().contains(Trance.TAG)) {
				if (st.lying != 0) { Life.end(st); stop(l); }                                       // (it felt that, even asleep)
				l.host.getLookControl().setLookAt(thief, 40, 40);
				st.lookId = thief.getId(); st.lookUntil = Life.now + 120;
				if (!Words.say(thief, l.host, with(Dangers.word(l.r.key, "r.steal"), "{item}", all.get(i).name), Chatter.Kind.ANSWER, "sad", "shake")) return;
			}
			boolean you = thief != null && thief.getUUID().toString().equals(l.r.owner);
			l.h.put.remove(n); l.h.taken.put(n, you ? day : -day - 1); dirty = true;
			if (you) { bond(l, st, thief, -2); if (st != null) Hearts.feel(st, -12); }
			return;
		}
		if (l.h.taken.entrySet().removeIf(e -> day - (e.getValue() >= 0 ? e.getValue() : -e.getValue() - 1) >= 7)) dirty = true;      // (a week on, it finds another)
		if (l.scan.boxes.isEmpty() || Life.now < l.nextStock || l.h.put.size() >= Math.min(all.size(), 2 + l.scan.score / 20) || !l.task.isEmpty()) return;
		l.nextStock = Life.now + 260 + rnd(300);
		BlockPos b = l.scan.boxes.get(rnd(l.scan.boxes.size()));
		if (st != null && Life.free(st) && near.distanceTo(l.host) < 24) { Vec3 to = Haunts.beside(lv, b, l.host.position()); if (to != null) { task(l, st, "stock", b, to, 160); return; } }
		if (st == null || st.lying == 0) stock(lv, l, b);
	}

	private static void stock(ServerLevel lv, Live l, BlockPos b) {
		if (!(lv.getBlockEntity(b) instanceof Container c) || c instanceof RandomizableContainerBlockEntity x && x.getLootTable() != null) return;
		List<Integer> left = new ArrayList<>(), slots = new ArrayList<>();
		for (int i = 0; i < THINGS.get(l.r.key).size(); i++) if (!l.h.put.contains(String.valueOf(i)) && !l.h.taken.containsKey(String.valueOf(i))) left.add(i);
		for (int k = 0; k < c.getContainerSize(); k++) if (c.getItem(k).isEmpty()) slots.add(k);
		if (left.isEmpty() || slots.isEmpty()) return;
		int i = left.get(rnd(left.size()));
		c.setItem(slots.get(rnd(slots.size())), thing(l, i));
		c.setChanged();
		if (c instanceof ShelfBlockEntity) lv.sendBlockUpdated(b, lv.getBlockState(b), lv.getBlockState(b), 3);
		l.h.put.add(String.valueOf(i)); dirty = true;
	}

	/** what you've given it goes up where it can be seen: in a frame with nothing in it, or on a shelf */
	private static boolean show(ServerLevel lv, Live l) {
		Bonds.Memo m = Bonds.peek(UUID.fromString(l.r.owner), l.r.key);
		if (m == null) return false;
		for (String g : m.gifts.keySet()) {
			Identifier id = Identifier.tryParse(g);
			if (id == null || !id.getNamespace().equals("minecraft") || l.h.shown.contains(g)) continue;
			var item = BuiltInRegistries.ITEM.getOptional(id);
			if (item.isEmpty() || item.get() == Items.AIR) continue;
			ItemStack it = new ItemStack(item.get());
			if (it.has(DataComponents.FOOD)) continue;
			it.set(DataComponents.LORE, new ItemLore(List.of(Component.literal("A present from " + l.r.ownerName + ". " + info(l.r.key).name() + " kept it.").withStyle(s -> s.withColor(0xFF9AC8).withItalic(true)))));
			for (ItemFrame f : l.scan.empty) if (f.isAlive() && f.getItem().isEmpty()) { f.setItem(it); return shown(l, g); }
			for (BlockPos b : l.scan.boxes) if (lv.getBlockEntity(b) instanceof ShelfBlockEntity x) for (int k = 0; k < x.getContainerSize(); k++) if (x.getItem(k).isEmpty()) {
				x.setItem(k, it); x.setChanged(); lv.sendBlockUpdated(b, lv.getBlockState(b), lv.getBlockState(b), 3); return shown(l, g);
			}
			return false;
		}
		return false;
	}
	private static boolean shown(Live l, String g) { l.h.shown.add(g); dirty = true; l.scanAt = -1000; Life.particles(l.host, "minecraft:happy_villager", 5); return true; }

	// ------------------------------------------------------------------------------------------------ its day
	private static void task(Live l, Life.S st, String what, BlockPos at, Vec3 to, int ticks) {
		l.task = what; l.at = at; l.taskUntil = Life.now + ticks;
		Life.begin(st, "room", 0);
		if (to != null) Life.go(st, to, 0.5, 0.65);
	}

	private static void stop(Live l) {
		if (l.task.isEmpty()) return;
		l.task = ""; l.at = null; l.nextAct = Life.now + 60 + rnd(160);
		if (l.host == null) return;
		if (l.cushion != null) { l.cushion = null; l.host.setOrderedToSit(false); l.host.setInSittingPose(false); Cushions.off(l.host); }
		Life.S st = Life.STATES.get(l.host);
		if (st != null) Life.end(st);
	}

	private static boolean night(ServerLevel lv) { long t = lv.getServer().overworld().getDefaultClockTime() % 24000L; return t >= 12800 && t < 23300; }

	/** true while it's about something */
	private static boolean doing(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		if (l.task.isEmpty()) return false;
		TamableAnimal f = l.host;
		if (l.task.equals("sleep")) {
			BlockState b = lv.getBlockState(l.at);
			if (!night(lv) || !(b.getBlock() instanceof BedBlock) || b.getValue(BedBlock.OCCUPIED) || st.lying != 0 && st.laidAt != null && f.position().distanceToSqr(st.laidAt) > 1) { stop(l); return true; }
			if (st.lying == 0 && (st.arrived || Life.now > l.taskUntil)) { st.bedPos = l.at; Idle.settleOnBed(lv, st, b); }
			return true;
		}
		if (l.task.equals("seat")) {
			if (l.cushion == null || !l.cushion.isAlive() || Life.now > l.taskUntil || f.isPassenger() && f.getVehicle() != l.cushion) { stop(l); return true; }
			if (!f.isPassenger() && f.distanceTo(l.cushion) < 2.4 && !Cushions.mount(f, l.cushion)) stop(l);
			return true;
		}
		if (!st.arrived && Life.now < l.taskUntil) return true;
		if (!st.arrived && !l.task.equals("stock")) { stop(l); return true; }                       // (it can't get there)
		if (l.at != null) f.getLookControl().setLookAt(Vec3.atCenterOf(l.at));
		switch (l.task) {
			case "stock" -> {
				stock(lv, l, l.at);
				Life.gesture(f, "scribble", 30, -1);
				Life.at(f, "playsound minecraft:block." + (lv.getBlockState(l.at).getBlock() instanceof net.minecraft.world.level.block.BarrelBlock ? "barrel" : "chest") + ".close neutral @a[distance=..12] ~ ~ ~ 0.4 1.1");
			}
			case "show" -> { if (show(lv, l)) { Life.gesture(f, "nod", 24, -1); Life.face(f, st.r, "happy", 100); } }
			case "liked" -> {
				Hearts.H h = Hearts.ALL.get(l.r.key);
				Life.gesture(f, h != null && h.home != null ? h.home.move() : st.r.animal() ? "wag" : "nod", 50, -1);
				Life.face(f, st.r, "happy", 100);
				if (close && Chatter.quiet(near) && Life.chance(0.35)) {
					String line = h != null && h.home != null && Life.chance(0.4) ? h.home.say().get(rnd(h.home.say().size())) : Dangers.word(l.r.key, "c.near");
					Words.say(near, f, line, Chatter.Kind.IDLE, "", "");
				}
			}
			default -> {}
		}
		stop(l);
		return true;
	}

	private static void choose(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		TamableAnimal f = l.host;
		l.nextAct = Life.now + 140 + rnd(220);
		String kind = st.r.kind;
		boolean legs = !Set.of("float", "fish", "serpent", "table").contains(kind) && !l.r.key.equals("gem");
		if (night(lv) && legs && !l.scan.beds.isEmpty()) {
			for (BlockPos b : l.scan.beds) {
				boolean used = lv.getBlockState(b).getValue(BedBlock.OCCUPIED);
				for (Live o : LIVE.values()) used |= o != l && o.task.equals("sleep") && b.equals(o.at);
				if (used) continue;
				Vec3 to = Haunts.beside(lv, b, f.position());
				task(l, st, "sleep", b, to == null ? Vec3.atBottomCenterOf(b) : to, 200);
				return;
			}
		}
		if (l.h.shown.size() < 40 && (!l.scan.empty.isEmpty() || l.scan.boxes.stream().anyMatch(b -> lv.getBlockEntity(b) instanceof ShelfBlockEntity)) && Life.chance(0.4)) { task(l, st, "show", null, spot(l), 160); return; }
		if (!night(lv) && Life.chance(0.12) && callOn(lv, l, st)) return;
		int r = rnd(100);
		if (r < 40 && !l.scan.liked.isEmpty()) {
			BlockPos b = l.scan.liked.get(rnd(l.scan.liked.size()));
			Vec3 to = Haunts.beside(lv, b, f.position());
			if (to != null && l.scan.cells.contains(BlockPos.containing(to))) { task(l, st, "liked", b, to, 180); return; }
		}
		if (r < 60 && legs && l.scan.seats > 0) {
			for (Cushion c : lv.getEntitiesOfClass(Cushion.class, f.getBoundingBox().inflate(14, 4, 14), x -> x.isAlive() && x.getPassengers().isEmpty())) {
				if (!l.scan.cells.contains(c.blockPosition())) continue;
				task(l, st, "seat", c.blockPosition(), c.position(), 700 + rnd(500));
				l.cushion = c;
				return;
			}
		}
		if (r < 72 && close) { st.lookId = near.getId(); st.lookUntil = Life.now + 100; f.getLookControl().setLookAt(near, 30, 30); Life.gesture(f, Life.chance(0.5) ? "wave" : "tilt", 28, near.getId()); return; }
		wander(l, st);
	}

	private static Vec3 spot(Live l) { return l.scan.stands.isEmpty() ? l.host.position() : Vec3.atBottomCenterOf(l.scan.stands.get(rnd(l.scan.stands.size()))); }

	private static void wander(Live l, Life.S st) {
		Vec3 to = spot(l);
		if (st != null) task(l, st, "stroll", null, to, 160); else l.host.getNavigation().moveTo(to.x, to.y, to.z, 0.65);
	}

	/** out of its room and not on a visit: home again */
	private static boolean tether(Live l, Life.S st) {
		BlockPos b = l.host.blockPosition();
		if (l.scan.stands.isEmpty() || l.scan.cells.contains(b) || l.scan.cells.contains(b.above())) { l.outside = 0; return false; }
		Vec3 to = spot(l);
		if (++l.outside > 8 || l.host.distanceToSqr(to) > 32 * 32) { l.host.teleportTo(to.x, to.y, to.z); l.outside = 0; return true; }
		if (st != null) { if (st.act.isEmpty() && st.moveTo == null) Life.go(st, to, 0.5, 0.8); } else l.host.getNavigation().moveTo(to.x, to.y, to.z, 0.8);
		return true;
	}

	// ------------------------------------------------------------------------------------------------ calling on each other
	private static boolean callOn(ServerLevel lv, Live l, Life.S st) {
		List<Live> can = new ArrayList<>();
		for (Live o : LIVE.values()) {
			if (o == l || o.host == null || o.visiting != null || o.scan == null || o.scan.stands.isEmpty() || o.host.level() != lv || o.host.distanceTo(l.host) > 40 || !o.r.owner.equals(l.r.owner) || Life.STATES.get(o.host) == null) continue;
			if (Life.STATES.get(o.host).lying != 0 || o.scan.cells.contains(l.host.blockPosition())) continue;       // (asleep; or they share it)
			boolean busy = false;
			for (Live x : LIVE.values()) busy |= o.id.equals(x.visiting);
			if (!busy) can.add(o);
		}
		if (can.isEmpty()) return false;
		Live o = can.get(rnd(can.size()));
		l.visiting = o.id; l.visitAt = Life.now; l.arrived = false; l.answered = false;
		Life.begin(st, "room", 0);
		Vec3 to = spot(o);
		if (l.anchor != null) l.anchor.setPos(to.x, to.y, to.z);                                      // (it keeps near its stand)
		Life.go(st, to, 0.5, 0.75);
		return true;
	}

	private static void visit(ServerLevel lv, Live l, Life.S st, ServerPlayer near, boolean close) {
		Live o = LIVE.get(l.visiting);
		TamableAnimal f = l.host;
		int t = Life.now - l.visitAt;
		if (st == null || o == null || o.host == null || t > 1500) {
			Vec3 to = spot(l);
			l.visiting = null; l.outside = 0;
			if (l.anchor != null) l.anchor.setPos(to.x, to.y, to.z);
			if (st != null) { Life.end(st); Life.go(st, to, 0.5, 0.75); }
			return;
		}
		if (!st.act.equals("room")) Life.begin(st, "room", 0);
		if (!l.arrived) {
			boolean in = o.scan.cells.contains(f.blockPosition());
			if (!in && t < 280) return;
			if (!in) { Vec3 to = spot(o); f.teleportTo(to.x, to.y, to.z); Life.particles(f, "minecraft:poof", 5); }       // (no way round on foot)
			l.arrived = true; l.visitAt = Life.now - 300;
			st.moveTo = null;
			f.getLookControl().setLookAt(o.host, 40, 40);
			Life.gesture(f, "wave", 30, o.host.getId());
			if (close && !Chatter.hushed(near)) Words.say(near, f, with(Objects.requireNonNullElse(Dangers.word(l.r.key, "r.visit"), ""), "{other}", info(o.r.key).name()), Chatter.Kind.PACK, "happy", "");
			return;
		}
		Life.S h = Life.STATES.get(o.host);
		if (!l.answered && t > 380) {
			l.answered = true;
			if (h != null && h.lying == 0) {
				o.host.getLookControl().setLookAt(f, 40, 40);
				Life.gesture(o.host, "nod", 28, f.getId());
				if (near.distanceTo(o.host) < 14 && !Chatter.hushed(near)) Words.say(near, o.host, with(Objects.requireNonNullElse(Dangers.word(o.r.key, "r.host"), ""), "{other}", info(l.r.key).name()), Chatter.Kind.PACK, "happy", "");
			}
			return;
		}
		if (t % 200 < 20) { f.getLookControl().setLookAt(o.host, 40, 40); Life.gesture(f, new String[] { "nod", "laugh", "tilt" }[rnd(3)], 30, o.host.getId()); }
	}

	// ------------------------------------------------------------------------------------------------ the frame, clicked
	private static void page(ServerPlayer p, String id, Room r) {
		if (!(p.level() instanceof ServerLevel lv) || !(lv.getEntity(UUID.fromString(id)) instanceof ItemFrame f)) return;
		Live l = LIVE.get(id);
		if (l == null) { l = new Live(); l.r = r; l.h = home(r); }
		Scan s = scan(lv, f, r);
		l.scan = s; if (l.id != null) l.scanAt = Life.now;
		Crew.Info i = info(r.key);
		List<Component> b = new ArrayList<>();
		int t = tier(s.score);
		b.add(Component.literal(TIER[t]).withColor(0xFFE08A).append(Component.literal("   " + s.score + " / 100").withColor(0xFFFFFF)));
		b.add(Component.literal("■".repeat(s.score / 5)).withColor(i.color()).append(Component.literal("■".repeat(20 - s.score / 5)).withColor(0x404040)));
		b.add(Component.literal(l.host != null ? l.visiting != null ? i.name() + " is out calling on a neighbour." : i.name() + " is at home." : out(lv.getServer(), r) ? i.name() + " is out with " + r.ownerName + "." : i.name() + " will be along in a moment.").withColor(0xAAAAAA));
		b.add(tick(s.closed, "Walls, a roof and a door").append("   ").append(tick(s.light, "Light")).append("   ").append(tick(s.bed, "A bed")));
		b.add(tick(!s.boxes.isEmpty(), "Somewhere to keep things").append("   ").append(tick(s.seats > 0, "A cushion")).append("   ").append(tick(s.gifts > 0, "A present on show")));
		b.add(Component.literal("Things " + i.name() + " loves: ").withColor(0xAAAAAA).append(Component.literal(Math.min(4, s.favs) + " of 4 kinds").withColor(s.favs >= 4 ? 0x8AE08A : 0xFFFFFF))
			.append(Component.literal("      Decoration: ").withColor(0xAAAAAA)).append(Component.literal(Math.min(12, s.decor) + " of 12 kinds").withColor(s.decor >= 12 ? 0x8AE08A : 0xFFFFFF)));
		List<String> w = wants(l);
		if (s.favs < 4 && !w.isEmpty()) b.add(Component.literal(i.name() + " would love " + String.join(", ", w.subList(0, Math.min(3, w.size()))) + ".").withColor(0xFF9AC8));
		b.add(Component.literal("Call in once a day: +" + (1 + 2 * t) + " bond. Each time the room gets better than it's ever been, more again.").withColor(0x808080));
		if (!l.h.taken.isEmpty()) b.add(Component.literal("Something of theirs is missing.").withColor(0xC08080));
		var common = new CommonDialogData(Component.literal(i.name() + "'s Room").withColor(i.color()), Optional.empty(), true, false, DialogAction.CLOSE,
			b.stream().<DialogBody>map(c -> new PlainMessage(c, 320)).toList(), List.of());
		p.openDialog(Holder.direct(new NoticeDialog(common, new ActionButton(new CommonButtonData(Component.literal("Close"), 150), Optional.empty()))));
	}

	private static net.minecraft.network.chat.MutableComponent tick(boolean on, String what) { return Component.literal((on ? "✔ " : "✘ ") + what).withColor(on ? 0x8AE08A : 0x909090); }
}
