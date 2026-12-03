package com.michaelsebero.extendedbuildheight.mixin.client;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.client.gui.GuiOverlayDebug;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** The F3 screen only shows biome and light lines below y=256. */
@Mixin(GuiOverlayDebug.class)
public abstract class MixinGuiOverlayDebug {
    @ModifyConstant(method = "call", constant = @Constant(intValue = 256), require = 0)
    private int ebh$height(int vanilla) {
        return Heights.client();
    }
}
