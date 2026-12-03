package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityBeacon;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The beam scan stops at y=255: a beacon under a roof at y=300 would stay lit, and one above y=255 would not check at all. */
@Mixin(TileEntityBeacon.class)
public abstract class MixinTileEntityBeacon {
    @ModifyConstant(method = "updateSegmentColors", constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla) {
        return Heights.of(((TileEntity) (Object) this).getWorld());
    }
}
