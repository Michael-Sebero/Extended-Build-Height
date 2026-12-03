package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The limit block placement is checked against. Dedicated servers clamp {@code max-build-height} to 256 and the
 * integrated server hard-codes 256; either way, 256 means "the default", so it becomes the extended height. A server
 * owner who set something lower keeps it.
 */
@Mixin(MinecraftServer.class)
public abstract class MixinMinecraftServer {
    @Inject(method = "getBuildLimit", at = @At("RETURN"), cancellable = true)
    private void ebh$buildLimit(CallbackInfoReturnable<Integer> cir) {
        if (cir.getReturnValueI() >= Heights.VANILLA_HEIGHT) {
            cir.setReturnValue(Heights.server());
        }
    }
}
