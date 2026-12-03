package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.ExtendedChunk;
import com.michaelsebero.extendedbuildheight.core.Heights;
import com.michaelsebero.extendedbuildheight.core.SectionStorage;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.AnvilChunkLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Saving and loading go through vanilla's own per-section code; only the list the sections end up in differs. See
 * {@link SectionStorage} for why.
 */
@Mixin(AnvilChunkLoader.class)
public abstract class MixinAnvilChunkLoader {
    @Inject(method = "writeChunkToNBT", at = @At("RETURN"))
    private void ebh$splitSections(Chunk chunk, World world, NBTTagCompound level, CallbackInfo ci) {
        SectionStorage.splitForSave(level, ((ExtendedChunk) chunk).ebh$getPreservedSections());
    }

    /** The section array vanilla fills before handing it to the chunk ({@code new ExtendedBlockStorage[16]}). */
    @ModifyConstant(method = "readChunkFromNBT", constant = @Constant(intValue = 16))
    private int ebh$sectionCount(int vanilla, World world, NBTTagCompound level) {
        return Heights.sectionsOf(world);
    }

    @Redirect(method = "readChunkFromNBT",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/nbt/NBTTagCompound;getTagList(Ljava/lang/String;I)Lnet/minecraft/nbt/NBTTagList;"))
    private NBTTagList ebh$sectionsToLoad(NBTTagCompound tag, String key, int type, World world, NBTTagCompound level) {
        if (tag == level && SectionStorage.VANILLA_SECTIONS.equals(key)) {
            return SectionStorage.sectionsToLoad(level, Heights.sectionsOf(world));
        }
        return tag.getTagList(key, type);
    }

    @Inject(method = "readChunkFromNBT", at = @At("RETURN"))
    private void ebh$preserveSectionsAboveHeight(World world, NBTTagCompound level, CallbackInfoReturnable<Chunk> cir) {
        Chunk chunk = cir.getReturnValue();
        if (chunk != null) {
            ((ExtendedChunk) chunk).ebh$setPreservedSections(SectionStorage.sectionsBeyond(level, Heights.sectionsOf(world)));
        }
    }
}
