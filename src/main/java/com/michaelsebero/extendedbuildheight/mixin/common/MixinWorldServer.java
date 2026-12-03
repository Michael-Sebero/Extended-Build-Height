package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

@Mixin(WorldServer.class)
public abstract class MixinWorldServer {
    /** The box of scheduled block ticks saved with a chunk; without this, ticks above y=255 are dropped on save. */
    @ModifyConstant(method = "getPendingBlockUpdates(Lnet/minecraft/world/chunk/Chunk;Z)Ljava/util/List;",
            constant = @Constant(intValue = 256))
    private int ebh$height(int vanilla) {
        return Heights.of((World) (Object) this);
    }
}
