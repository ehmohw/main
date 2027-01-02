package net.blackmarket.companion.life;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.blackmarket.companion.mixin.DisplayAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;

/**
 * 6.8 / 8.2t: A SUIT OF YOUR OWN — full follower parity with The Shadow (OwnShadow):
 *   - Uses a follower slot (enforces Overworld 3-follower cap & Vault cap + "A FULL HOUSE" swap menu).
 *   - Carries follower tag bm.velpet + bm.velown + bm.pid for counting, HUD, orders, sitting, pick-block Front menu,
 *     and Send All Home.
 *   - Supports Bond levels & Bond XP, combat modes (Aggressive/Neutral/Passive via bm.fmode), kneeling sit pose,
 *     Mega Axiom mounting, and Holy Essence faint-cooldown revival.
 */
public final class OwnElite {
	private OwnElite() {}
	public static final String HOST = "bm.velown";
	public static final String PET = "bm.velpet";
	public static final String KEY = "vornsuit";
	public static final int TOGGLE = 100795, MENU = 100796, BACKT = 100797, SWAP = 100798;

	private static final class Own {
		ServerPlayer p;
		Wolf w;
		Elites.Rig u;
		String k;
		int col, busy, bolts = Life.now + 60, jump = Life.now + 160, n;
		float sky = 22;
		int born = Life.now;
		double lift;
		int mode = 1, bond;
		LivingEntity prey;
		boolean wasSitting;
	}

	private static final Map<UUID, Own> ALL = new HashMap<>();
	private static final Map<UUID, Integer> BACK = new HashMap<>();
	private static final class Known { String now = "fl"; boolean calm, packed; }
	private static Map<String, Known> known = new HashMap<>();
	private static MinecraftServer from;
	private static java.nio.file.Path file;

	static void stopping() { from = null; for (Own o : List.copyOf(ALL.values())) gone(o, false); ALL.clear(); BACK.clear(); }

	private static Known of(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (from != s) {
			from = s;
			known = new HashMap<>();
			file = s.getWorldPath(net.minecraft.world.level.storage.LevelResource.ROOT).resolve("data").resolve("bmcompanion_suits.json");
			try {
				if (java.nio.file.Files.exists(file)) {
					Map<String, Known> k = new com.google.gson.Gson().fromJson(
						java.nio.file.Files.readString(file),
						new com.google.gson.reflect.TypeToken<Map<String, Known>>() {}.getType()
					);
					if (k != null) known = k;
				}
			} catch (Exception e) {
				net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: bmcompanion_suits.json", e);
			}
		}
		return known.computeIfAbsent(p.getStringUUID(), k -> new Known());
	}

	private static void save() { if (file != null) net.blackmarket.companion.Perf.writeAtomic(file, new com.google.gson.Gson().toJson(known)); }

	private static ItemStack thing(String id, String name, int col, int n, String... lore) {
		ItemStack it = new ItemStack(Items.PAPER, n);
		it.set(DataComponents.ITEM_MODEL, Identifier.fromNamespaceAndPath("bm", id));
		it.set(DataComponents.CUSTOM_NAME, Component.literal(name).withStyle(s -> s.withColor(col).withItalic(false)));
		it.set(DataComponents.LORE, new ItemLore(java.util.Arrays.stream(lore).map(l -> (Component) Component.literal(l).withStyle(s -> s.withColor(0xA0B0A8).withItalic(false))).toList()));
		CompoundTag t = new CompoundTag(); t.putString("bm", id); it.set(DataComponents.CUSTOM_DATA, CustomData.of(t));
		return it;
	}

	public static ItemStack dna(int n) { return thing("vorn_dna", "Vorn DNA", 0x5CFF70, n, "What was driving. It's still quite cross.", "Nine of them, used under the open sky: a suit of your own."); }

	static ItemStack key() {
		ItemStack it = thing("vorn_key", "Vorn Command Key", 0x5CFF70, 1,
			"Three buttons, and somebody small on the other end.",
			"Use: call your suit, or send it off.",
			"Sneak + use: which suit it is, and whether it fights.");
		it.set(DataComponents.MAX_STACK_SIZE, 1);
		return it;
	}

	static void init() {
		net.fabricmc.fabric.api.event.player.UseItemCallback.EVENT.register((player, level, hand) -> {
			if (level.isClientSide() || hand != InteractionHand.MAIN_HAND || !(player instanceof ServerPlayer p) || p.isSpectator()) return InteractionResult.PASS;
			ItemStack it = p.getMainHandItem();
			String id = ChaosGem.bmId(it);
			if (id == null) return InteractionResult.PASS;
			if (id.equals("vorn_dna")) { rite(p, it); return InteractionResult.SUCCESS; }
			if (!id.equals("vorn_key")) return InteractionResult.PASS;
			if (p.isShiftKeyDown()) { Front.vornsuit(p); return InteractionResult.SUCCESS; }
			toggle(p);
			return InteractionResult.SUCCESS;
		});
	}

	static boolean packed(ServerPlayer p) { return of(p).packed; }
	static void pack(ServerPlayer p, boolean on) { of(p).packed = on; save(); }
	static void open(ServerPlayer p) { page(p); }
	static ItemStack made() { return key(); }

	public static boolean owns(ServerPlayer p) { return has(p); }
	public static boolean out(ServerPlayer p) { return p != null && ALL.containsKey(p.getUUID()); }
	public static Wolf body(ServerPlayer p) { return p != null && ALL.get(p.getUUID()) instanceof Own o && o.w.isAlive() ? o.w : null; }
	public static String suitKind(Wolf w) { if (w == null) return "fl"; for (Own o : ALL.values()) if (o.w == w) return o.k; return "fl"; }
	static boolean clearFaintCooldown(ServerPlayer p) { Integer prev = BACK.remove(p.getUUID()); return prev != null && prev > Life.now; }
	public static void dismiss(ServerPlayer p) { KeepUp.cancel(p, KEY); if (p != null && ALL.get(p.getUUID()) instanceof Own o) gone(o, true); }
	static void keepUpReturn(ServerPlayer p) { if (p == null || out(p) || !has(p)) return; BACK.remove(p.getUUID()); call(p); }

	private static boolean has(ServerPlayer p) {
		if (packed(p)) return true;
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if ("vorn_key".equals(ChaosGem.bmId(p.getInventory().getItem(i)))) return true;
		}
		return false;
	}

	public static boolean action(ServerPlayer p, int c) {
		if (c < TOGGLE || c > SWAP) return false;
		if (c == SWAP) {
			dismiss(p);
			p.removeTag("bm.fhcard");
			ChaosGem.runAs(p.level().getServer(), p, "scoreboard players operation #me bm.pid = @s bm.pid");
			ChaosGem.runAs(p.level().getServer(), p, "function bm:p282/call");
			return true;
		}
		if (!has(p)) {
			p.sendOverlayMessage(Component.literal("You need the Vorn Command Key.").withColor(0x5CFF70));
			return true;
		}
		switch (c) {
			case TOGGLE -> { if (out(p)) dismiss(p); else toggle(p); }
			case MENU -> Front.vornsuit(p);
			case BACKT -> { if (packed(p)) { pack(p, false); Life.give(p, key()); } }
			default -> page(p);
		}
		return true;
	}

	public static void row(ServerPlayer p, net.minecraft.nbt.ListTag acts) {
		if (!has(p)) return;
		boolean o = ALL.containsKey(p.getUUID());
		acts.add(OwnShadow.button(o ? "Send The Vorn Suit home" : "Call The Vorn Suit", o ? "#c8c8c8" : "#5cff70", o ? "Lets it go" : "Drops it in beside you", TOGGLE));
		acts.add(OwnShadow.button("\u2699 Menu", "white", "The Vorn Suit's own menu", MENU));
		if (packed(p)) acts.add(OwnShadow.button("Take the item back", "gray", "Takes the Vorn Command Key off the wheel", BACKT));
	}

	private static int level(ServerPlayer p) { return Roster.bondLevel(Bonds.of(p.getUUID(), KEY).pts); }

	public static String bond(ServerPlayer p) {
		return "Bond " + level(p) + " of 100. Every 10 levels, your suit hits harder and grows tougher. Switch between Flayer, Voice, and Splicer anytime.";
	}

	private static void closer(Own o, int n) {
		ServerPlayer p = o.p;
		int a = level(p);
		Bonds.gain(p.getUUID(), KEY, n);
		Bonds.touch();
		int b = level(p);
		o.bond = b / 10;
		if (b > a) {
			p.sendSystemMessage(Component.literal("Your bond with The Vorn Suit is now level " + b + ".").withColor(0x5CFF70));
		}
	}

	/** 8.2t: Enforce Overworld 3-follower cap (+ Full House swap dialog bm:p282/ask/vornsuit) and Vault crew cap. */
	private static boolean room(ServerPlayer p) {
		MinecraftServer s = p.level().getServer();
		if (ChaosGem.score(s, p, "bm.pid") < 1) ChaosGem.runAs(s, p, "function bm:p21/pid");
		boolean vault = p.level().dimension().identifier().toString().equals("bm:gutter") && p.entityTags().contains("bm.gvp");
		ChaosGem.runAs(s, p, "scoreboard players operation #me bm.pid = @s bm.pid");
		ChaosGem.runAs(s, p, vault ? "function bm:p98/count" : "function bm:p58/count");
		int n = ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#fc"), "bm.rng");
		// Defense-in-depth: also count active followers directly in Java so a 4th follower can never slip through
		int javaCount = 0;
		for (net.minecraft.world.entity.TamableAnimal f : net.blackmarket.companion.body.Crew.mine(p, 128)) {
			if (!f.isAlive() || f.entityTags().contains("bm.ffpet") || f.entityTags().contains("bm.kpbpet")) continue;
			javaCount++;
		}
		if (WorldEnd.isOut(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(WorldEnd.HOST_TAG))) javaCount++;
		if (CeruleanMaw.isOut(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(CeruleanMaw.HOST_TAG))) javaCount++;
		if (StarMage.isOut(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(StarMage.HOST_TAG))) javaCount++;
		if (Pipshark.isOut(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(Pipshark.HOST_TAG))) javaCount++;
		if (Chubby.isOut(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(Chubby.HOST_TAG))) javaCount++;
		if (GentleCreeper.isOut(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(GentleCreeper.HOST_TAG))) javaCount++;
		if (OwnShadow.out(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(OwnShadow.PET))) javaCount++;
		if (ChaosGem.isOut(p) && net.blackmarket.companion.body.Crew.mine(p, 128).stream().noneMatch(f -> f.entityTags().contains(ChaosGem.HOST_TAG))) javaCount++;
		int active = Math.max(n, javaCount);
		int most = vault ? Math.max(1, ChaosGem.score(s, net.minecraft.world.scores.ScoreHolder.forNameOnly("#lim"), "bm.rng")) : 3;
		if (active < most) return true;
		p.sendOverlayMessage(Component.literal(vault ? "Your crew is full." : "You already have 3 followers with you. Send one home first.").withColor(0xFF9A5A));
		if (!vault) ChaosGem.runAs(s, p, "function bm:p282/ask/vornsuit");
		return false;
	}

	/** called, or let go: what using it does */
	private static void toggle(ServerPlayer p) {
		if (ALL.get(p.getUUID()) instanceof Own o) { gone(o, true); return; }
		int back = BACK.getOrDefault(p.getUUID(), 0);
		if (Life.now < back) {
			p.sendOverlayMessage(Component.literal("It's still in pieces: " + (back - Life.now + 19) / 20 + "s").withColor(0x5CFF70));
			return;
		}
		Duo.later(1, () -> { if (!out(p) && !p.isRemoved() && room(p)) call(p); });
	}

	private static void switchOn(ServerPlayer p, net.blackmarket.companion.ui.Page g) {
		boolean out = ALL.containsKey(p.getUUID());
		g.button(out ? "Send away" : "Call", out ? 0xB0B0B0 : 0x8AE08A, out ? "Click to let it go." : "Click to call it to you.", q -> {
			boolean was = out(q);
			toggle(q);
			Duo.later(3, () -> { if (was || out(q)) page(q); });
		});
	}

	private static void page(ServerPlayer p) {
		Known k = of(p);
		var g = new net.blackmarket.companion.ui.Page("Your Vorn Suit", 0x5CFF70)
			.text("One suit, one very small pilot, and three ways of putting it together.", 0xB8C8C0);
		switchOn(p, g);
		g.button("It: " + (k.calm ? "only walks with you" : "fights"), k.calm ? 0xB0B0B0 : 0x8AE08A, "Click to change it.", q -> {
			k.calm = !k.calm; save(); page(q);
		});
		String[][] w = {
			{ "fl", "A glaive, and long legs. Quick; cuts and leaps." },
			{ "vo", "Four arms, and it floats. Bolts, from well back." },
			{ "sp", "A wall with a drill. The most health; it draws them off you." }
		};
		for (String[] q : w) {
			g.button((q[0].equals(k.now) ? "\u2714 " : "") + Elites.NAME.get(q[0]), Elites.COL.get(q[0]), q[1], r -> {
				k.now = q[0]; save();
				if (ALL.get(r.getUUID()) instanceof Own o) { gone(o, true); call(r); }
				page(r);
			});
		}
		g.button("\u2190 Back to Menu", 0xFFD098, "Return to The Vorn Suit's main menu.", q -> Front.vornsuit(q));
		g.show(p, 2);
	}

	private static void rite(ServerPlayer p, ItemStack it) {
		ServerLevel lv = p.level();
		if (it.getCount() < 9) { p.sendOverlayMessage(Component.literal("Nine of these, and it'd be enough. You have " + it.getCount() + ".").withColor(0x5CFF70)); return; }
		if (!lv.canSeeSky(p.blockPosition().above())) { p.sendOverlayMessage(Component.literal("Out of doors. They'll have to be able to see you.").withColor(0x5CFF70)); return; }
		it.shrink(9);
		Vec3 c = p.position();
		Elites.snd(lv, c, "charge", 2, 1);
		for (int i = 0; i < 46; i++) {
			int q = i;
			Duo.later(i, () -> {
				for (int j = 0; j < 6; j++) {
					double a = j * Math.PI / 3 + q * .16, k = 2.2 * (1 - q / 70.0);
					lv.sendParticles(new DustParticleOptions(j % 3 == 0 ? 0x5CFF70 : j % 3 == 1 ? 0xC27DFF : 0xFF7A3A, 1.4f), c.x + Math.cos(a) * k, c.y + .2 + q * .05, c.z + Math.sin(a) * k, 1, 0, 0, 0, 0);
				}
			});
		}
		Duo.later(50, () -> {
			ItemStack t = key();
			if (!p.getInventory().add(t)) Life.give(p, t);
			p.sendSystemMessage(Component.literal("Somewhere above you, somebody checks a list, and shrugs. A suit's on its way down. There's somebody very small in it, waving.").withColor(0x5CFF70).withStyle(s -> s.withItalic(true)));
			if (room(p)) call(p);
		});
	}

	private static void call(ServerPlayer p) {
		ServerLevel lv = p.level();
		if (ALL.containsKey(p.getUUID())) return;
		Wolf w = EntityTypes.WOLF.create(lv, EntitySpawnReason.EVENT);
		if (w == null) return;
		double r = Math.toRadians(p.getYRot());
		Vec3 at = p.position().add(-Math.sin(r) * 3.4, 0, Math.cos(r) * 3.4);
		if (!lv.noCollision(w, w.getDimensions(w.getPose()).makeBoundingBox(at))) at = p.position();
		w.setPos(at.x, at.y, at.z);
		w.setYRot(p.getYRot() + 180);

		Own o = new Own();
		o.p = p;
		o.w = w;
		o.k = of(p).now;
		o.col = Elites.COL.get(o.k);
		o.bond = level(p) / 10;
		boolean wall = o.k.equals("sp");
		double hp = (wall ? 320 : o.k.equals("fl") ? 220 : 180) + o.bond * 14;
		double atk = (wall ? 15 : o.k.equals("fl") ? 16 : 9) + o.bond;

		w.addTag(HOST);
		w.addTag(PET);
		w.addTag("bm.seen");
		w.addTag("bm.ally");
		w.addTag("bm.named");
		w.tame(p);
		w.setPersistenceRequired();
		w.setSilent(true);
		w.setInvisible(true);
		w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false));
		w.setCustomName(Component.literal(p.getGameProfile().name() + "'s " + Elites.NAME.get(o.k).substring(4)).withColor(o.col));
		Shadows.set(w, Attributes.MAX_HEALTH, hp);
		w.setHealth((float) hp);
		Shadows.set(w, Attributes.ATTACK_DAMAGE, atk);
		Shadows.set(w, Attributes.MOVEMENT_SPEED, wall ? .32 : .38);
		Shadows.set(w, Attributes.ARMOR, wall ? 20 : 12);
		Shadows.set(w, Attributes.FOLLOW_RANGE, 36);
		Shadows.set(w, Attributes.STEP_HEIGHT, 1.2);
		Shadows.set(w, Attributes.KNOCKBACK_RESISTANCE, .8);
		lv.addFreshEntity(w);

		MinecraftServer srv = lv.getServer();
		int pid = ChaosGem.score(srv, p, "bm.pid");
		if (pid > 0) ChaosGem.setScore(srv, w, "bm.pid", pid);
		int fm = Math.clamp(ChaosGem.score(srv, p, "bm.fmode"), 0, 2);
		ChaosGem.setScore(srv, w, "bm.fmode", fm);
		o.mode = fm;

		o.u = new Elites.Rig(lv, o.k, at.add(0, o.sky, 0));
		o.u.set("crouch", 1);
		ALL.put(p.getUUID(), o);
		Elites.snd(lv, at, "drop", 1.2, 1.5);
		Duo.later(34, () -> { if (ALL.get(p.getUUID()) == o && w.isAlive()) Modes.sayRemembered(p, w, KEY); });
	}

	private static void gone(Own o, boolean seen) {
		ALL.remove(o.p.getUUID());
		if (seen && o.w.level() instanceof ServerLevel lv) {
			Vec3 at = o.w.position();
			Elites.snd(lv, at, "drop", 1, 1.8);
			Display.ItemDisplay b = Shadows.show(lv, at, "vel_" + o.k + "_beam", .01f, 0);
			((DisplayAccess) b).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
			Elites.column(b, 1.6f, 3.2f, 3);
			Duo.later(10, () -> Elites.column(b, .02f, 3.2f, 5));
			Duo.later(17, b::discard);
		}
		o.u.gone();
		if (!o.w.isRemoved()) o.w.discard();
	}

	private static List<Mob> foes(Own o, Vec3 c, double r) {
		return o.w.level().getEntitiesOfClass(Mob.class, new AABB(c, c).inflate(r, 3, r),
			m -> m.isAlive() && m != o.w && !Foes.spared(m, o.p)
				&& (m instanceof net.minecraft.world.entity.monster.Enemy || m == o.w.getTarget())
				&& m.distanceToSqr(c) < (r + m.getBbWidth()) * (r + m.getBbWidth()));
	}

	private static void hurt(Own o, LivingEntity t, double n) {
		if (!t.isAlive() || !(t.level() instanceof ServerLevel lv)) return;
		t.setInvulnerableTime(0);
		t.hurtServer(lv, lv.damageSources().mobAttack(o.w), (float) n);
		lv.sendParticles(new DustParticleOptions(o.col, 1.3f), t.getX(), t.getY() + t.getBbHeight() * .6, t.getZ(), 8, .25, .3, .25, 0);
	}

	private static void later(Own o, int n, Runnable r) { Duo.later(n, () -> { if (ALL.get(o.p.getUUID()) == o && o.w.isAlive()) r.run(); }); }

	/** (once a second) sync combat mode & award passive/kill bond XP */
	private static void follower(Own o) {
		ServerPlayer p = o.p;
		MinecraftServer s = p.level().getServer();
		Bonds.Memo em = Bonds.of(p.getUUID(), KEY);
		Bonds.noteMet(s, em);
		int m = Math.clamp(ChaosGem.score(s, p, "bm.fmode"), 0, 2);
		ChaosGem.setScore(s, o.w, "bm.fmode", m);
		o.mode = m;
		if (Life.now % 1200 < 20) { em.minutesTogether++; closer(o, 6); }
		LivingEntity t = o.w.getTarget();
		if (o.prey != null && !o.prey.isAlive()) closer(o, 4);
		o.prey = t;
	}

	/** (Life, every tick) */
	static void tick(MinecraftServer s) {
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			if (p.entityTags().contains("bm.ve_call")) {
				p.removeTag("bm.ve_call");
				if (!out(p) && has(p)) toggle(p);
			}
		}
		for (Own o : List.copyOf(ALL.values())) {
			try { one(o); } catch (Exception e) { net.blackmarket.companion.BMCompanion.LOG.warn("Black Market: your suit", e); gone(o, false); }
		}
	}

	private static void one(Own o) {
		if (o.p.isRemoved() || o.p.hasDisconnected() || !o.p.isAlive()) { KeepUp.cancel(o.p, KEY); gone(o, false); return; }
		Wolf w = o.w;
		boolean died = KeepUp.isRealDeath(w);
		if (!died && (w.isRemoved() || (!w.isOrderedToSit() && !w.isPassenger() && w.level() == o.p.level() && w.distanceTo(o.p) > 96))) {
			ServerPlayer p = o.p;
			int col = o.col;
			gone(o, false);
			KeepUp.fellBehind(p, KEY, "The Vorn Suit", col);
			return;
		}
		if (died || !w.isAlive() || w.isRemoved()) {
			BACK.put(o.p.getUUID(), Life.now + 3600);
			if (w.level() instanceof ServerLevel lv) {
				Elites.snd(lv, w.position(), "fall", 1.4, 1.4);
				lv.sendParticles(ParticleTypes.EXPLOSION, w.getX(), w.getY() + 1.4, w.getZ(), 3, .5, .5, .5, 0);
			}
			o.p.sendOverlayMessage(Component.literal("Your suit's in pieces. Three minutes.").withColor(o.col));
			gone(o, false);
			return;
		}
		if (!w.isPassenger() && !w.isOrderedToSit()) {
			if (w.level() != o.p.level()) {
				ServerPlayer p = o.p; int col = o.col;
				gone(o, false);
				if (p.isAlive() && !p.isSpectator() && !KeepUp.inGutter(p)) {
					if (KeepUp.onSafeGround(p)) call(p);
					else KeepUp.fellBehind(p, KEY, "The Vorn Suit", col);
				}
				return;
			}
			if (w.distanceTo(o.p) > 36 && KeepUp.enabled(o.p) && KeepUp.onSafeGround(o.p)) {
				double rad = Math.toRadians(o.p.getYRot());
				Vec3 spot = o.p.position().add(-Math.sin(rad) * 2.4, 0.1, Math.cos(rad) * 2.4);
				w.getNavigation().stop();
				w.teleportTo(spot.x, spot.y, spot.z);
				w.setDeltaMovement(Vec3.ZERO);
				w.resetFallDistance();
			}
		}
		ServerLevel lv = (ServerLevel) w.level();
		int age = Life.now - o.born;
		if (age < 24) { o.sky = (float) (22 * Math.pow(1 - age / 24.0, 1.3)); w.getNavigation().stop(); return; }
		if (age == 24) {
			o.sky = 0;
			Elites.snd(lv, w.position(), "step", 2, .8);
			AxiomFight.dust(lv, w.position(), 2, 24);
			Shadows.ring(lv, w.position(), 2.6, o.col, 1.8f);
			for (Mob m : foes(o, w.position(), 3.4)) hurt(o, m, 12);
		}
		if (age == 34) o.u.set("", .16f);

		if (Life.now % 40 == 0) {
			w.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 1200, 7, false, false));
			if (w.getHealth() < w.getMaxHealth()) w.heal(4);
		}
		if (Life.now % 20 == 0) follower(o);

		// 8.2t: Sitting / kneeling support (and riding Mega Axiom!)
		boolean seated = w.isOrderedToSit() || w.isPassenger();
		if (seated && !o.wasSitting) {
			o.wasSitting = true;
			o.u.set("kneel", .3f);
		} else if (!seated && o.wasSitting) {
			o.wasSitting = false;
			if (age >= 34 && Life.now >= o.busy) o.u.set("", .2f);
		}

		boolean calm = of(o.p).calm || o.mode == 2 || seated;
		LivingEntity t = w.getTarget();
		if (t != null && (calm || Foes.spared(t, o.p))) { w.setTarget(null); t = null; }
		if (!calm && t == null && Life.now % 10 == 0) {
			LivingEntity a = o.p.getLastHurtMob() != null && Life.now % 200 < 160 ? o.p.getLastHurtMob() : null;
			if (a == null) {
				for (Mob m : lv.getEntitiesOfClass(Mob.class, o.p.getBoundingBox().inflate(16),
					m -> m.isAlive() && (m.getTarget() == o.p || o.mode == 0 && net.blackmarket.companion.gear.Kit.hostile(m) || m.getTarget() instanceof net.minecraft.world.entity.TamableAnimal ally && ally.getOwner() == o.p) && !Foes.spared(m, o.p))) {
					a = m;
					break;
				}
			}
			if (a != null && a.isAlive() && a.distanceTo(w) < 24 && !Foes.spared(a, o.p)) w.setTarget(a);
		}
		if (o.k.equals("sp") && Life.now % 60 == 0 && !calm) {
			for (Mob m : foes(o, w.position(), 9)) if (m.getTarget() == o.p) m.setTarget(w);
		}
		if (seated || t == null || Life.now < o.busy) return;
		double d = w.distanceTo(t);
		LivingEntity q = t;
		if (o.k.equals("vo") && d < 9) {
			w.getNavigation().stop();
			if (d < 5) {
				Vec3 v = w.position().subtract(t.position()).multiply(1, 0, 1).normalize().scale(.16);
				w.move(net.minecraft.world.entity.MoverType.SELF, new Vec3(v.x, -.08, v.z));
			}
		}
		if (Life.now >= o.jump && d > 3 && d < 13 && !o.k.equals("vo") && w.onGround()) { leap(lv, o, q); return; }
		if (Life.now >= o.bolts && d < 20 && w.hasLineOfSight(t)) { bolts(lv, o, q); return; }
		if (d < 3.4 + t.getBbWidth() * .5) {
			String m = o.n++ % 3 == 2 ? "3" : o.n % 2 == 0 ? "1" : "2";
			o.busy = Life.now + (o.k.equals("sp") ? 24 : 16);
			face(w, t.position());
			o.u.set("wind" + m, .45f);
			later(o, 7, () -> o.u.set("hit" + m, .8f));
			later(o, 8, () -> {
				double r = Math.toRadians(w.yBodyRot);
				Vec3 f = new Vec3(-Math.sin(r), 0, Math.cos(r));
				Elites.snd(lv, w.position(), "cut", .9, .9 + Rooms.rnd(30) / 100.0);
				Display.ItemDisplay a = Shadows.show(lv, w.position().add(0, 1.4, 0).add(f), "vel_" + o.k + "_arc", .1f, w.yBodyRot + 180);
				for (int i = 1; i <= 5; i++) {
					int u = i;
					Duo.later(i, () -> {
						if (a.isRemoved()) return;
						Vec3 b = w.position().add(0, 1.4, 0).add(f.scale(1 + u * .4));
						a.setPos(b.x, b.y, b.z);
						Shadows.turn(a, .7f + u * .16f, new Quaternionf().rotateZ(m.equals("3") ? 1.4f : m.equals("1") ? .3f : -.3f));
					});
				}
				Duo.later(7, a::discard);
				for (Mob x : foes(o, w.position().add(f.scale(1.6)), 2.8)) hurt(o, x, w.getAttributeValue(Attributes.ATTACK_DAMAGE) * (m.equals("3") ? 1.5 : 1));
			});
			later(o, 15, () -> { if (!w.isOrderedToSit() && !w.isPassenger()) o.u.set("", .2f); });
		}
	}

	private static void face(Mob h, Vec3 to) { float y = (float) Math.toDegrees(Math.atan2(-(to.x - h.getX()), to.z - h.getZ())); h.setYRot(y); h.yBodyRot = y; h.setYHeadRot(y); }

	private static void leap(ServerLevel lv, Own o, LivingEntity t) {
		Wolf w = o.w;
		o.jump = Life.now + 200;
		o.busy = Life.now + 34;
		Vec3 a = w.position(), b = t.position();
		o.u.set("crouch", .5f);
		later(o, 6, () -> o.u.set("wind3", .4f));
		for (int k = 1; k <= 16; k++) {
			int q = k;
			later(o, 6 + k, () -> {
				double u = q / 16.0;
				Vec3 v = a.lerp(b, u).add(0, Math.sin(u * Math.PI) * 4.2, 0);
				if (lv.noCollision(w, w.getDimensions(w.getPose()).makeBoundingBox(v))) w.teleportTo(v.x, v.y, v.z);
				w.setDeltaMovement(Vec3.ZERO);
				w.resetFallDistance();
				face(w, b.add(b.subtract(a).scale(.2)));
			});
		}
		later(o, 23, () -> {
			o.u.set("hit3", .8f);
			Vec3 c = w.position();
			Elites.snd(lv, c, "blast", 1.2, 1.1);
			AxiomFight.dust(lv, c, 2.4, 30);
			for (int i = 1; i <= 4; i++) { int q = i; Duo.later(i, () -> Shadows.ring(lv, c, q, o.col, 1.7f)); }
			for (Mob m : foes(o, c, 3.6)) {
				hurt(o, m, 24 + o.bond * 1.5);
				Vec3 v = m.position().subtract(c).multiply(1, 0, 1).normalize();
				m.setDeltaMovement(v.x * .5, .4, v.z * .5);
				m.syncVelocity = true;
			}
		});
		later(o, 32, () -> { if (!w.isOrderedToSit() && !w.isPassenger()) o.u.set("", .2f); });
	}

	private static void bolts(ServerLevel lv, Own o, LivingEntity t) {
		Wolf w = o.w;
		boolean voice = o.k.equals("vo");
		int n = voice ? 6 : 3;
		o.bolts = Life.now + (voice ? 58 : 150);
		o.busy = Life.now + 10 + n * 4;
		o.u.set("throw", .4f);
		for (int i = 0; i < n; i++) {
			int q = i;
			later(o, 7 + i * 4, () -> {
				if (!t.isAlive()) return;
				face(w, t.position());
				Vec3 a = o.u.at(voice ? q % 2 == 0 ? "farmr" : "farml" : "farml");
				Vec3 v = t.position().add(t.getDeltaMovement().multiply(4, 0, 4)).add(0, t.getBbHeight() * .5, 0).subtract(a).normalize();
				Display.ItemDisplay d = Shadows.show(lv, a, "vel_" + o.k + "_bolt", .2f, 0);
				((DisplayAccess) d).bm$setBrightness(new net.minecraft.util.Brightness(15, 15));
				Shadows.turn(d, .6f, Shadows.aim(v));
				Elites.snd(lv, a, "bolt", .7, 1 + Rooms.rnd(30) / 100.0);
				boolean[] hit = { false };
				for (int k = 1; k <= 14; k++) {
					Vec3 p0 = a.add(v.scale((k - 1) * 1.7)), p1 = a.add(v.scale(k * 1.7));
					boolean end = k == 14;
					Duo.later(k, () -> {
						if (d.isRemoved()) return;
						d.setPos(p1.x, p1.y, p1.z);
						lv.sendParticles(new DustParticleOptions(o.col, 1f), p0.x, p0.y, p0.z, 2, .05, .05, .05, 0);
						if (o.w.isAlive()) for (Mob m : foes(o, p1, 2)) if (!hit[0] && m.getBoundingBox().inflate(.35).clip(p0, p1).isPresent()) { hit[0] = true; hurt(o, m, (voice ? 12 : 9) + o.bond * 0.7); d.discard(); return; }
						if (end || !lv.getBlockState(BlockPos.containing(p1)).getCollisionShape(lv, BlockPos.containing(p1)).isEmpty()) d.discard();
					});
				}
			});
		}
		later(o, 12 + n * 4, () -> { if (!w.isOrderedToSit() && !w.isPassenger()) o.u.set("", .2f); });
	}

	/** (body/Glue.beforeSend) */
	public static void each(ServerLevel lv) {
		for (Own o : ALL.values()) {
			if (o.w.level() == lv && !o.w.isRemoved()) {
				LivingEntity t = o.w.getTarget();
				boolean still = t == null && o.w.getDeltaMovement().horizontalDistanceSqr() < .001;
				float toPlayer = (float) Math.toDegrees(Math.atan2(-(o.p.getX() - o.w.getX()), o.p.getZ() - o.w.getZ()));
				float desiredYaw = still && !o.p.isSpectator() ? toPlayer : o.w.getYHeadRot();
				float look = Math.clamp(net.minecraft.util.Mth.wrapDegrees(desiredYaw - o.w.yBodyRot), -60, 60);
				o.u.each(o.w.position().add(0, o.sky, 0), o.w.yBodyRot, look);
			}
		}
	}
}
