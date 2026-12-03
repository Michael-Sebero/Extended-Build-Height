package com.michaelsebero.extendedbuildheight.mixin.gameplay;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.command.CommandClone;
import net.minecraft.command.CommandCompare;
import net.minecraft.command.CommandFill;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** /fill, /clone and /testforblocks reject areas reaching above y=255. */
@Mixin({CommandFill.class, CommandClone.class, CommandCompare.class})
public abstract class MixinAreaCommands {
    @ModifyConstant(method = "execute", constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla) {
        return Heights.server();
    }
}
