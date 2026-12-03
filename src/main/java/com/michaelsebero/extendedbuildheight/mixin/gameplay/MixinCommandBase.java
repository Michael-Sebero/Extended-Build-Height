package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.command.CommandBase;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** Every block-position argument (/setblock, /fill, /clone, /testforblock, ...) is parsed here with y limited to 0-256. */
@Mixin(CommandBase.class)
public abstract class MixinCommandBase {
    @ModifyConstant(method = "parseBlockPos", constant = @Constant(intValue = 256), require = 0)
    private static int ebh$height(int vanilla) {
        return Heights.server();
    }
}
