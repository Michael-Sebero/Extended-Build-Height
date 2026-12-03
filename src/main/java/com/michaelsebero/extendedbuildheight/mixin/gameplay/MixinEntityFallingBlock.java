package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityFallingBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Falling blocks that have been falling a while are dropped as items once they pass y=256; move that to the top. */
@Mixin(EntityFallingBlock.class)
public abstract class MixinEntityFallingBlock {
    @ModifyConstant(method = "onUpdate", constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla) {
        return Heights.of(((Entity) (Object) this).world);
    }
}
