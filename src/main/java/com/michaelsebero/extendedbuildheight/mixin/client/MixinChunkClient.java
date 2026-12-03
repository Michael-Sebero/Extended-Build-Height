package com.michaelsebero.extendedbuildheight.mixin.client;

import net.minecraft.network.PacketBuffer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Chunk.class)
public abstract class MixinChunkClient {
    @Shadow @Final private ExtendedBlockStorage[] storageArrays;

    /**
     * Section data is read positionally, so a section this chunk has no slot for would shift everything after it and
     * corrupt the column. That can only happen if the height sync failed; fail loudly instead of rendering garbage.
     */
    @Inject(method = "read", at = @At("HEAD"))
    private void ebh$checkSectionMask(PacketBuffer buf, int availableSections, boolean fullChunk, CallbackInfo ci) {
        int sections = this.storageArrays.length;
        if (sections < 32 && (availableSections >>> sections) != 0) {
            throw new IllegalStateException("Extended Build Height: the server sent chunk sections above this client's build height ("
                    + (sections << 4) + "). The server's build height was not received; please report this.");
        }
    }
}
