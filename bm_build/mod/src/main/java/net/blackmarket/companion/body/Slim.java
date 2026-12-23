package net.blackmarket.companion.body;

import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.context.ContextChain;
import com.mojang.brigadier.context.ParsedArgument;
import com.mojang.brigadier.context.ParsedCommandNode;
import com.mojang.brigadier.context.StringRange;
import com.mojang.brigadier.tree.CommandNode;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.blackmarket.companion.mixin.ArgumentSlimAccess;
import net.blackmarket.companion.mixin.ChainSlimAccess;
import net.blackmarket.companion.mixin.ContextSlimAccess;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 3.6t: A SMALLER DATAPACK IN MEMORY. The pack is 79,000 functions, close on a million commands, and Minecraft keeps every one as its parser left it: which
 * nodes it matched, and where in the line each word began and ended. The places are for suggestions, errors as you type and signed chat, never for a loaded function; the
 * nodes ARE read as it runs (Fabric's entity events look at the first), so they stay, one list shared by every command of the same shape. It was more than a gigabyte (the server idled at 2.6 GB, so one with 3 GB or less ran out of memory and shut down). What a command runs on - its arguments, its nodes' own code, the line itself - is untouched.
 */
public final class Slim {
	private Slim() {}

	private static final StringRange NOWHERE = StringRange.at(0);

	public static void chain(ContextChain<?> c) {
		var a = (ChainSlimAccess<?>) (Object) c;
		for (CommandContext<?> x : a.bm$modifiers()) context(x);
		context(a.bm$executable());
	}

	/** the nodes themselves, compared as the very same objects (their own equals walks the whole tree) */
	private static final class Shape {
		final CommandNode<?>[] n; final int h;
		Shape(List<? extends ParsedCommandNode<?>> l) { n = new CommandNode<?>[l.size()]; int x = 1; for (int i = 0; i < n.length; i++) { n[i] = l.get(i).getNode(); x = 31 * x + System.identityHashCode(n[i]); } h = x; }
		@Override public int hashCode() { return h; }
		@Override public boolean equals(Object o) { if (!(o instanceof Shape s) || s.n.length != n.length) return false; for (int i = 0; i < n.length; i++) if (n[i] != s.n[i]) return false; return true; }
	}
	private static final Map<Shape, List<?>> SHAPES = new ConcurrentHashMap<>();          // (functions are read on several threads)

	/** (each reload has a command tree of its own: the last one's shapes go) */
	public static void init() {
		ServerLifecycleEvents.SERVER_STARTED.register(s -> SHAPES.clear());
		ServerLifecycleEvents.END_DATA_PACK_RELOAD.register((s, rm, ok) -> SHAPES.clear());
	}

	@SuppressWarnings("unchecked")
	private static <S> List<ParsedCommandNode<S>> shared(List<ParsedCommandNode<S>> l) {
		return (List<ParsedCommandNode<S>>) SHAPES.computeIfAbsent(new Shape(l), k -> l.stream().map(x -> new ParsedCommandNode<>(x.getNode(), NOWHERE)).toList());
	}

	@SuppressWarnings("unchecked")
	private static <S> void context(CommandContext<S> c) {
		var a = (ContextSlimAccess<S>) (Object) c;
		if (a.bm$source() instanceof net.minecraft.commands.ParseContext) a.bm$source(null);          // (whom it was parsed for, one each: a run puts its own in, copyFor)
		a.bm$nodes(shared(a.bm$nodes()));
		a.bm$range(NOWHERE);
		Map<String, ParsedArgument<S, ?>> m = a.bm$arguments();
		for (ParsedArgument<S, ?> p : m.values()) ((ArgumentSlimAccess) (Object) p).bm$range(NOWHERE);
		a.bm$arguments(Map.copyOf(m));                                  // (a linked hash map each, for a name or two: a small fixed one)
	}
}
