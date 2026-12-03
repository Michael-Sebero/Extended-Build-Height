package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.block.BlockStaticLiquid;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lava skips its "is the neighbour loaded" check above y=255, so starting fires could load chunks. */
@Mixin(BlockStaticLiquid.class)
public abstract class MixinBlockStaticLiquid {
    @ModifyConstant(method = {"updateTick", "getCanBlockBurn"}, constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla, World world) {
        return Heights.of(world);
    }
}
