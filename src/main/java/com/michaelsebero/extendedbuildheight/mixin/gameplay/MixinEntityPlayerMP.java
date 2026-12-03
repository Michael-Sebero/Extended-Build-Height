package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.mojang.authlib.GameProfile;
import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.world.WorldServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** A new player is moved up out of blocks, but only to y=255. */
@Mixin(EntityPlayerMP.class)
public abstract class MixinEntityPlayerMP {
    @ModifyConstant(method = "<init>", constant = @Constant(doubleValue = 255.0D), require = 0)
    private double ebh$top(double vanilla, MinecraftServer server, WorldServer world, GameProfile profile,
                           PlayerInteractionManager interactionManager) {
        return Heights.of(world) - 1;
    }
}
