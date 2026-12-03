package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The block-access snapshot used by mob pathfinding (and vanilla chunk meshing). */
@Mixin(ChunkCache.class)
public abstract class MixinChunkCache {
    @Shadow protected World world;

    @ModifyConstant(method = "getBlockState", constant = @Constant(intValue = 256))
    private int ebh$height(int vanilla) {
        return Heights.of(this.world);
    }

    /** Added by Forge, so not obfuscated. */
    @ModifyConstant(method = "isSideSolid", constant = @Constant(intValue = 256), remap = false)
    private int ebh$sideSolidHeight(int vanilla) {
        return Heights.of(this.world);
    }
}
