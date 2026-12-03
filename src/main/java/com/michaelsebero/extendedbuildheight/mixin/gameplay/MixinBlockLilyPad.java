package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.block.BlockLilyPad;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Lily pads could not be placed above y=255. */
@Mixin(BlockLilyPad.class)
public abstract class MixinBlockLilyPad {
    @ModifyConstant(method = "canBlockStay", constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla, World world) {
        return Heights.of(world);
    }
}
