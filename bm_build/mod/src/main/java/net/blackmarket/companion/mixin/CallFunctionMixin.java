package net.blackmarket.companion.mixin;

import net.blackmarket.companion.body.OneOfEach;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.ExecutionCommandSource;
import net.minecraft.commands.execution.ExecutionContext;
import net.minecraft.commands.execution.Frame;
import net.minecraft.commands.execution.tasks.CallFunction;
import net.minecraft.commands.functions.InstantiatedFunction;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3.5z (OneOfEach): a follower who has only just gone home isn't called again yet. */
@Mixin(CallFunction.class)
public abstract class CallFunctionMixin<T extends ExecutionCommandSource<T>> {
	@Shadow @Final private InstantiatedFunction<T> function;
	@Shadow @Final private boolean returnParentFrame;
	@Shadow @Final private net.minecraft.commands.CommandResultCallback resultCallback;

	@Inject(method = "execute(Lnet/minecraft/commands/ExecutionCommandSource;Lnet/minecraft/commands/execution/ExecutionContext;Lnet/minecraft/commands/execution/Frame;)V", at = @At("HEAD"), cancellable = true)
	private void bm$gate(T source, ExecutionContext<T> context, Frame frame, CallbackInfo ci) {
		if (!((Object) source instanceof CommandSourceStack c)) return;
		if (net.blackmarket.companion.life.Wards.gate(this.function.id(), c)) {
			this.resultCallback.onResult(false, 0);
			if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
			ci.cancel();
			return;
		}
		String fn0 = this.function.id().getPath();
		// 8.3b: Undercrown gate & 3 altar hollows recognize the 3 Dread Boss Tokens even when stored on the player's Rat Pack!
		if (fn0.equals("p237/gate/has") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer gp) {
			if (net.blackmarket.companion.life.Tethers.hasAllUndercrownTokens(gp)) {
				this.resultCallback.onResult(true, 1);
				ci.cancel();
				return;
			}
		}
		if ((fn0.equals("p237/gate/hollow_snow") || fn0.equals("p237/gate/hollow_witch") || fn0.equals("p237/gate/hollow_shark"))
			&& c.getLevel() instanceof net.minecraft.server.level.ServerLevel hlv) {
			String tok = fn0.endsWith("snow") ? net.blackmarket.companion.life.Tethers.TOK_FROST
				: fn0.endsWith("witch") ? net.blackmarket.companion.life.Tethers.TOK_HEX
				: net.blackmarket.companion.life.Tethers.TOK_SAW;
			int col = fn0.endsWith("snow") ? 0x99D9FF : fn0.endsWith("witch") ? 0x7AFF59 : 0xFFD11A;
			var pos = c.getPosition();
			for (var pl : hlv.players()) {
				if (pl.position().distanceToSqr(pos) <= 36.0 && net.blackmarket.companion.life.Tethers.hasToken(pl, tok)) {
					hlv.sendParticles(new net.minecraft.core.particles.DustParticleOptions(col, 1.4f), pos.x, pos.y + 0.4, pos.z, 4, 0.15, 0.15, 0.15, 0);
					ci.cancel();
					return;
				}
			}
		}
		if (c.getEntity() == null) return;
		if (c.getEntity() instanceof net.minecraft.server.level.ServerPlayer p && this.function.id().getPath().contains("/has")) {      // (3.6d: the Unbound Crown, gear/Partners)
			Integer v = net.blackmarket.companion.gear.Partners.whole(this.function.id().getPath(), p);
			if (v != null) { this.resultCallback.onResult(v == 1, v); ci.cancel(); return; }
		}
		String fn = this.function.id().getPath();
		if (fn.startsWith("p201/pay/") && fn.endsWith("3") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q) net.blackmarket.companion.life.Stash.before(q);          // (8.0: the third honor may be paid out of the Rat Pack)
		if (fn.startsWith("p119/plain/") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q && net.blackmarket.companion.life.Dresser.instead(q, fn.substring(11))) {      // (4.4b: one wardrobe)
			if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
			ci.cancel();
			return;
		}
		// (6.2: the menu on Steve's Block, and on Axiom's key, is the front page too: the pack's had none of what's theirs alone)
		if (fn.equals("p271/forms/open") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q && net.blackmarket.companion.life.Ferro.page(q)) { if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); } ci.cancel(); return; }      // (7.6: its shields and its arms)
		if (fn.equals("p119/plain/zib") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q && net.blackmarket.companion.life.Front.zib(q)) { if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); } ci.cancel(); return; }          // (7.2: the fleet's on his front page)
		if (fn.equals("p119/plain/cake") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q && net.blackmarket.companion.life.CakeWear.wardrobe(q)) { if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); } ci.cancel(); return; }
		if ((fn.equals("p311/menu") || fn.equals("p308/menu") || fn.equals("p306/menu")) && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q && net.blackmarket.companion.life.Front.instead(q, fn.equals("p311/menu") ? "steve" : fn.equals("p306/menu") ? "gameboy" : "axiom")) {
			if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
			ci.cancel();
			return;
		}
		if (fn.equals("fm/mark") && c.getEntity() instanceof net.minecraft.world.entity.LivingEntity hit && hit.level() instanceof net.minecraft.server.level.ServerLevel lv) {          // (3.7e: an innocent you hit)
			for (var q : lv.players()) if (q.entityTags().contains("bm.fmme") && net.blackmarket.companion.life.Temper.sparedMark(hit, q)) { ci.cancel(); return; }
		}
		if (fn.equals("p34/watch/use") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer w && net.blackmarket.companion.life.Trance.watch(w)      // (3.6k: the pocket watch, held up to a follower)
			|| fn.equals("p34/watch/toggle") && net.blackmarket.companion.life.Trance.spared(c.getEntity())) {
			if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
			ci.cancel();
			return;
		}
		if (fn.equals("p278/c/stone") || fn.equals("p278/c/wood") || fn.equals("p278/c/ore") || fn.equals("p278/c/mob")) {
			if (c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q) {
				net.blackmarket.companion.life.Collectors.collect(q, fn.substring(7));
				if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
				ci.cancel();
				return;
			}
		}
		if (fn.equals("p278/depall/stone") || fn.equals("p278/depall/wood") || fn.equals("p278/depall/ore") || fn.equals("p278/depall/mob")) {
			if (c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q) {
				net.blackmarket.companion.life.Collectors.depositAll(q, fn.substring(12));
				if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
				ci.cancel();
				return;
			}
		}
		if (fn.equals("p179/w/sendall") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q) {
			net.blackmarket.companion.life.KeepUp.clearPlayer(q);
			net.blackmarket.companion.life.WorldEnd.dismissAllFor(q);
			net.blackmarket.companion.life.CeruleanMaw.dismissAllFor(q);
			net.blackmarket.companion.life.StarMage.dismissAllFor(q);
			net.blackmarket.companion.life.Pipshark.dismissAllFor(q);
			net.blackmarket.companion.life.Chubby.dismissAllFor(q);
			net.blackmarket.companion.life.GentleCreeper.dismissAllFor(q);
			net.blackmarket.companion.life.MythicPack.dismissAllFor(q);
			net.blackmarket.companion.life.OwnElite.dismiss(q);
			net.blackmarket.companion.life.OwnShadow.dismiss(q);
		}
		if (fn.equals("p179/w/fetch") && c.getEntity() != null && net.blackmarket.companion.life.Snare.isHeld(c.getEntity())) {
			// 8.3i: Never teleport an ensnared follower on recall — prevents rapid rubber-banding between player and trap!
			if (c.getEntity() instanceof net.minecraft.world.entity.TamableAnimal tf && tf.getOwner() instanceof net.minecraft.server.level.ServerPlayer op) {
				op.sendOverlayMessage(net.minecraft.network.chat.Component.literal(tf.getName().getString() + " is ensnared — break the snare first!").withColor(0xFF7A5A));
			}
			if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
			ci.cancel();
			return;
		}
		if (fn.equals("p179/w/recall") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q) {
			net.blackmarket.companion.life.KeepUp.recallAll(q);
		}
		if (fn.equals("p179/k/off") && c.getEntity() instanceof net.minecraft.server.level.ServerPlayer q) {
			net.blackmarket.companion.life.KeepUp.clearPlayer(q);
		}
		if (fn.endsWith("host") && fn.startsWith("life/") && fn.contains("/home") && c.getEntity() instanceof net.minecraft.world.entity.TamableAnimal hf) {
			net.blackmarket.companion.life.Axiom.ejectRiders(hf);
		}
		if (fn.equals("life/axiom/home_host") && net.blackmarket.companion.life.Liftoff.go(c.getEntity())) { if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); } ci.cancel(); return; }          // (7.0: Mega Axiom goes home as he is)
		if (!OneOfEach.gate(this.function.id(), c.getEntity())) return;
		if (this.returnParentFrame) { frame.returnFailure(); frame.discard(); }
		ci.cancel();
	}
}
