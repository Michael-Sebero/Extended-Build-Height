package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.block.BlockGrass;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Grass skips its "is the neighbour loaded" check above y=255, so spreading could load chunks. */
@Mixin(BlockGrass.class)
public abstract class MixinBlockGrass {
    @ModifyConstant(method = "updateTick", constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla, World world) {
        return Heights.of(world);
    }
}
