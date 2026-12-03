package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.tileentity.TileEntityEndGateway;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Gateway exits are placed on the highest block, searched downwards from y=255. */
@Mixin(TileEntityEndGateway.class)
public abstract class MixinTileEntityEndGateway {
    @ModifyConstant(method = "findHighestBlock", constant = @Constant(intValue = 255), require = 0)
    private static int ebh$top(int vanilla, World world) {
        return Heights.of(world) - 1;
    }
}
