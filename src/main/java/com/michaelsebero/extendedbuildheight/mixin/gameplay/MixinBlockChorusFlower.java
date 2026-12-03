package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.block.BlockChorusFlower;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Chorus flowers stopped growing at y=255. */
@Mixin(BlockChorusFlower.class)
public abstract class MixinBlockChorusFlower {
    @ModifyConstant(method = "updateTick", constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla, World world) {
        return Heights.of(world);
    }
}
