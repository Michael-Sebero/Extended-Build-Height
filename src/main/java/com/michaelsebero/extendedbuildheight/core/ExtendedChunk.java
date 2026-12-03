package com.michaelsebero.extendedbuildheight.core;

import net.minecraft.nbt.NBTTagList;

import javax.annotation.Nullable;

/** Implemented on {@code Chunk} by mixin. */
public interface ExtendedChunk {
    /** Saved sections above the current build height, kept so the next save writes them back unchanged. */
    @Nullable
    NBTTagList ebh$getPreservedSections();

    void ebh$setPreservedSections(@Nullable NBTTagList sections);
}
