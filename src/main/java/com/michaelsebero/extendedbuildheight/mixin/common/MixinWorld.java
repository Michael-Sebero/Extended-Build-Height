package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * The world's own bounds checks. {@code isOutsideBuildHeight} is the one nearly everything goes through
 * ({@code getBlockState}, {@code setBlockState}, {@code getTileEntity}, {@code isValid}, light lookups, ...).
 */
@Mixin(World.class)
public abstract class MixinWorld {
    @ModifyConstant(
            method = {
                    "isOutsideBuildHeight",
                    "isAreaLoaded(IIIIIIZ)Z",
                    "getLight(Lnet/minecraft/util/math/BlockPos;)I",
                    "getLight(Lnet/minecraft/util/math/BlockPos;Z)I"
            },
            constant = @Constant(intValue = 256))
    private int ebh$height(int vanilla) {
        return Heights.of((World) (Object) this);
    }

    /** Forge moved the freeze/snow checks into these, so they carry no obfuscated name. */
    @ModifyConstant(method = {"canBlockFreezeBody", "canSnowAtBody"}, constant = @Constant(intValue = 256), remap = false)
    private int ebh$weatherHeight(int vanilla) {
        return Heights.of((World) (Object) this);
    }

    /** {@code getLight} clamps positions above the world to its top block. */
    @ModifyConstant(
            method = {"getLight(Lnet/minecraft/util/math/BlockPos;)I", "getLight(Lnet/minecraft/util/math/BlockPos;Z)I"},
            constant = @Constant(intValue = 255))
    private int ebh$top(int vanilla) {
        return Heights.of((World) (Object) this) - 1;
    }
}
