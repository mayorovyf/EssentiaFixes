package dev.mayo.essentiafixes.mixin;

import dev.mayo.essentiafixes.compat.BbsNatureSpiritSoundHooks;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.ordana.bbs.mixins.SoundsMixin", remap = false)
public abstract class BbsSoundsMixin {
    @Redirect(
            method = "getSoundGroupMixin(Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/ordana/bbs/ModSoundTypes;assignSounds(Lnet/minecraft/world/level/block/Block;Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable;)Lnet/minecraft/world/level/block/SoundType;"
            )
    )
    private SoundType essentiafixes$assignSounds(Block block, CallbackInfoReturnable<SoundType> callback) {
        return BbsNatureSpiritSoundHooks.assignSounds(block, callback);
    }
}
