package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.server.management.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** A respawning player is moved up out of blocks, but only to y=256 (a bed at y=300 would leave them inside a block). */
@Mixin(PlayerList.class)
public abstract class MixinPlayerList {
    @ModifyConstant(method = "recreatePlayerEntity", constant = @Constant(doubleValue = 256.0D), require = 0)
    private double ebh$height(double vanilla) {
        return Heights.server();
    }
}
