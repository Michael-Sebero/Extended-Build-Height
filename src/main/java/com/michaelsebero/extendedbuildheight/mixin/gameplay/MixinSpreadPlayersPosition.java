package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** /spreadplayers looks for the ground starting at y=256. */
@Mixin(targets = "net.minecraft.command.CommandSpreadPlayers$Position")
public abstract class MixinSpreadPlayersPosition {
    @ModifyConstant(method = {"getSpawnY", "isSafe"}, constant = @Constant(doubleValue = 256.0D), require = 0)
    private double ebh$height(double vanilla, World world) {
        return Heights.of(world);
    }
}
