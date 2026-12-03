package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.World;
import net.minecraft.world.WorldProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * {@code World#getHeight()} delegates here. This is what other mods (and Embeddium Legacy's renderer) read to learn
 * how tall the world is. {@code getActualHeight()}, which generators and portal searches use, is left alone.
 */
@Mixin(WorldProvider.class)
public abstract class MixinWorldProvider {
    @Shadow protected World world;

    /** Added by Forge, so not obfuscated. */
    @ModifyConstant(method = "getHeight", constant = @Constant(intValue = 256), remap = false)
    private int ebh$height(int vanilla) {
        return Heights.advertised(this.world);
    }
}
