package com.michaelsebero.extendedbuildheight.mixin.client;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The client-only light lookups of {@link ChunkCache}. */
@Mixin(ChunkCache.class)
public abstract class MixinChunkCacheClient {
    @Shadow protected World world;

    @ModifyConstant(method = {"getLightForExt", "getLightFor"}, constant = @Constant(intValue = 256))
    private int ebh$height(int vanilla) {
        return Heights.of(this.world);
    }
}
