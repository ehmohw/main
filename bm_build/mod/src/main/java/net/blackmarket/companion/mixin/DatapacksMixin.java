package net.blackmarket.companion.mixin;

import net.blackmarket.companion.PackInstaller;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.world.level.validation.DirectoryValidator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.nio.file.Path;

/** 3.7d (PackInstaller): before a world's datapacks are looked for */
@Mixin(ServerPacksSource.class)
public abstract class DatapacksMixin {
	@Inject(method = "createPackRepository(Ljava/nio/file/Path;Lnet/minecraft/world/level/validation/DirectoryValidator;)Lnet/minecraft/server/packs/repository/PackRepository;", at = @At("HEAD"))
	private static void bm$retire(Path datapacks, DirectoryValidator links, CallbackInfoReturnable<PackRepository> cir) { PackInstaller.retire(datapacks); }
}
