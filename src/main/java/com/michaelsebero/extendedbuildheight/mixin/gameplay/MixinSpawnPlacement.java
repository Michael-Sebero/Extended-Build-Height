package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Spawning a player moves them up out of blocks, but gives up at y=256. */
@Mixin(Entity.class)
public abstract class MixinSpawnPlacement {
    @ModifyConstant(method = "preparePlayerToSpawn", constant = @Constant(doubleValue = 256.0D), require = 0)
    private double ebh$height(double vanilla) {
        return Heights.of(((Entity) (Object) this).world);
    }
}
