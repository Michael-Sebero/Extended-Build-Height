package com.michaelsebero.extendedbuildheight.mixin.client;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.client.network.NetHandlerPlayClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** A chunk packet marks y 0-256 for re-rendering; a partial update above that would otherwise never show. */
@Mixin(NetHandlerPlayClient.class)
public abstract class MixinNetHandlerPlayClient {
    @ModifyConstant(method = "handleChunkData", constant = @Constant(intValue = 256))
    private int ebh$height(int vanilla) {
        return Heights.client();
    }
}
