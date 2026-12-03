package com.michaelsebero.extendedbuildheight.mixin.common;

import net.minecraft.network.play.server.SPacketChunkData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A full chunk is requested with the section mask {@code 65535}, which only names sections 0-15. For a full chunk,
 * widen it to every section. The packet layout is unchanged: the 32-bit section mask simply has more bits set, and the
 * client's {@code Chunk#read} already walks its whole (equally larger) section array.
 */
@Mixin(SPacketChunkData.class)
public abstract class MixinSPacketChunkData {
    @Shadow private boolean fullChunk;

    @ModifyVariable(method = {"extractChunkData", "calculateChunkSize"}, at = @At("HEAD"), argsOnly = true)
    private int ebh$allSectionsForFullChunk(int sectionMask) {
        return this.fullChunk ? -1 : sectionMask;
    }
}
