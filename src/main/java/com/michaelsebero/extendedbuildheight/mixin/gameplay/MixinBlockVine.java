package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.block.BlockVine;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Vines stop growing upwards at y=254. */
@Mixin(BlockVine.class)
public abstract class MixinBlockVine {
    @ModifyConstant(method = "updateTick", constant = @Constant(intValue = 255), require = 0)
    private int ebh$top(int vanilla, World world) {
        return Heights.of(world) - 1;
    }
}
