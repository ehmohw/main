package net.blackmarket.companion.life;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 3.6l: what each of them likes: the cold, the heat, the seaside, the blocks it's drawn to, and gifts besides its others (data/bmcompanion/tastes.txt) */
final class Tastes {
	private Tastes() {}

	record Taste(String cold, String hot, String shore, List<String> blocks, Set<String> gifts) {}
	private static final Map<String, Taste> BY = new HashMap<>();

	static void init() {
		for (String l : Words.lines("tastes.txt")) {
			String[] w = l.split(" \\| ");
			BY.put(w[0].trim(), new Taste(w[1].trim(), w[2].trim(), w[3].trim(), List.of(w[4].trim().split(" ")), Set.of(w[5].trim().split(" "))));
		}
	}

	static Taste of(String key) { return BY.get(key); }

	/** (Touch) something it would like to be given */
	static boolean gift(String key, String id) { Taste t = BY.get(key); return t != null && t.gifts.contains(id.substring(id.indexOf(':') + 1)); }

	/** a block it's fond of (whole words of the id: "bed" isn't bedrock) */
	static boolean likes(String key, BlockState s) {
		Taste t = BY.get(key);
		if (t == null || s.isAir()) return false;
		String id = "_" + BuiltInRegistries.BLOCK.getKey(s.getBlock()).getPath() + "_";
		for (String b : t.blocks) if (id.contains("_" + b + "_") || b.equals("flower") && s.is(BlockTags.FLOWERS)) return true;
		return false;
	}
}
