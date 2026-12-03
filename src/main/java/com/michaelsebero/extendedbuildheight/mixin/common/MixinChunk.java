package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.ExtendedChunk;
import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.entity.Entity;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.ClassInheritanceMultiMap;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.storage.ExtendedBlockStorage;
import net.minecraft.world.gen.IChunkGenerator;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;

/**
 * A chunk column keeps its vanilla layout (sections indexed by {@code y >> 4}, starting at y=0); it just has more of
 * them. Everything below reads the section count from the array itself, so a chunk is always self-consistent.
 */
@Mixin(Chunk.class)
public abstract class MixinChunk implements ExtendedChunk {
    @Shadow @Final @Mutable private ExtendedBlockStorage[] storageArrays;
    @Shadow @Final @Mutable private ClassInheritanceMultiMap<Entity>[] entityLists;
    @Shadow private int queuedLightChecks;

    @Unique @Nullable private NBTTagList ebh$preservedSections;

    /** Every other constructor delegates here, so this is the one place the section count is decided. */
    @SuppressWarnings("unchecked")
    @Inject(method = "<init>(Lnet/minecraft/world/World;II)V", at = @At("RETURN"))
    private void ebh$allocateSections(World world, int x, int z, CallbackInfo ci) {
        int sections = Heights.sectionsOf(world);
        if (this.storageArrays.length != sections) {
            this.storageArrays = new ExtendedBlockStorage[sections];
        }
        if (this.entityLists.length < sections) {
            ClassInheritanceMultiMap<Entity>[] lists = new ClassInheritanceMultiMap[sections];
            System.arraycopy(this.entityLists, 0, lists, 0, this.entityLists.length);
            for (int i = this.entityLists.length; i < sections; i++) {
                lists[i] = new ClassInheritanceMultiMap<>(Entity.class);
            }
            this.entityLists = lists;
        }
        // The relight cursor walks 256 columns per section; "nothing queued" is one past the last section.
        this.queuedLightChecks = sections * 256;
    }

    @ModifyConstant(method = "enqueueRelightChecks", constant = @Constant(intValue = 4096))
    private int ebh$relightCursorEnd(int vanilla) {
        return this.storageArrays.length * 256;
    }

    @ModifyConstant(method = "isEmptyBetween", constant = @Constant(intValue = 256))
    private int ebh$columnHeight(int vanilla) {
        return this.storageArrays.length << 4;
    }

    @ModifyConstant(method = "isEmptyBetween", constant = @Constant(intValue = 255))
    private int ebh$columnTop(int vanilla) {
        return (this.storageArrays.length << 4) - 1;
    }

    /**
     * {@code relightBlock} reads the height map as {@code heightMap[i] & 255}, a leftover from when it was a byte array.
     * Height values go up to the column height (one past the top block), so the mask has to go.
     */
    @ModifyConstant(method = "relightBlock", constant = @Constant(intValue = 255))
    private int ebh$heightMapMask(int vanilla) {
        return -1;
    }

    /**
     * Vanilla ignores {@code setStorageArrays} unless the array length matches exactly, which would silently drop every
     * section a 16-element array from vanilla code or another mod tries to set. Copy what overlaps instead.
     */
    @Inject(method = "setStorageArrays", at = @At("HEAD"), cancellable = true)
    private void ebh$setStorageArrays(ExtendedBlockStorage[] sections, CallbackInfo ci) {
        if (sections.length != this.storageArrays.length) {
            System.arraycopy(sections, 0, this.storageArrays, 0, Math.min(sections.length, this.storageArrays.length));
            ci.cancel();
        }
    }

    @Inject(method = "populate(Lnet/minecraft/world/gen/IChunkGenerator;)V", at = @At("HEAD"))
    private void ebh$beginPopulation(IChunkGenerator generator, CallbackInfo ci) {
        Heights.beginPopulation();
    }

    @Inject(method = "populate(Lnet/minecraft/world/gen/IChunkGenerator;)V", at = @At("RETURN"))
    private void ebh$endPopulation(IChunkGenerator generator, CallbackInfo ci) {
        Heights.endPopulation();
    }

    @Override
    @Nullable
    public NBTTagList ebh$getPreservedSections() {
        return this.ebh$preservedSections;
    }

    @Override
    public void ebh$setPreservedSections(@Nullable NBTTagList sections) {
        this.ebh$preservedSections = sections;
    }
}
