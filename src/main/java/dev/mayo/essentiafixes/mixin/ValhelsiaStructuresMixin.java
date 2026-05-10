package dev.mayo.essentiafixes.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(targets = "com.stal111.valhelsia_structures.core.ValhelsiaStructures", remap = false)
public abstract class ValhelsiaStructuresMixin {
    @Inject(method = "isFurnitureInstalled()Z", at = @At("HEAD"), cancellable = true)
    private static void essentiafixes$disableFurnitureCompat(CallbackInfoReturnable<Boolean> callback) {
        callback.setReturnValue(false);
    }
}
