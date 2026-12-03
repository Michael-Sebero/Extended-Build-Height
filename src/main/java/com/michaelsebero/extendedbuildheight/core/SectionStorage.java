package com.michaelsebero.extendedbuildheight.core;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;

import javax.annotation.Nullable;

/**
 * How sections above the vanilla height are kept in the region files.
 *
 * <p>Vanilla stores a chunk's sections in the {@code Sections} list and, when loading, indexes a 16-element array by
 * each section's {@code Y}. A section with {@code Y >= 16} in that list would make vanilla (or this mod with a lower
 * height) throw, and Forge answers a chunk that fails to load by generating a new one in its place. So the list stays
 * exactly as vanilla expects, and anything higher goes to {@link #EXTENDED_SECTIONS}, written in the same per-section
 * format by the same vanilla code (so mods that change that format, such as block-ID extenders, still apply). Removing
 * this mod therefore loses only what was built above y=255 instead of whole chunks.
 */
public final class SectionStorage {
    public static final String VANILLA_SECTIONS = "Sections";
    public static final String EXTENDED_SECTIONS = "ExtendedBuildHeightSections";

    /** Sections with {@code Y} below this belong in the vanilla list. */
    public static final int VANILLA_SECTION_COUNT = HeightLimits.VANILLA_HEIGHT >> 4;

    private SectionStorage() {
    }

    /**
     * Rewrites a freshly written chunk tag so the vanilla list only holds vanilla-range sections, and appends the
     * sections that were above the configured height when the chunk was loaded, so they survive this save.
     */
    public static void splitForSave(NBTTagCompound level, @Nullable NBTTagList preserved) {
        NBTTagList written = level.getTagList(VANILLA_SECTIONS, Constants.NBT.TAG_COMPOUND);
        NBTTagList vanilla = new NBTTagList();
        NBTTagList extended = new NBTTagList();

        for (int i = 0; i < written.tagCount(); i++) {
            NBTTagCompound section = written.getCompoundTagAt(i);
            (sectionY(section) < VANILLA_SECTION_COUNT ? vanilla : extended).appendTag(section);
        }
        if (preserved != null) {
            for (int i = 0; i < preserved.tagCount(); i++) {
                extended.appendTag(preserved.getCompoundTagAt(i).copy());
            }
        }

        level.setTag(VANILLA_SECTIONS, vanilla);
        if (extended.isEmpty()) {
            level.removeTag(EXTENDED_SECTIONS);
        } else {
            level.setTag(EXTENDED_SECTIONS, extended);
        }
    }

    /**
     * The list vanilla's chunk reader should iterate: every stored section, from both lists, whose {@code Y} fits in a
     * chunk of {@code sectionCount} sections. The stored tags are not modified.
     */
    public static NBTTagList sectionsToLoad(NBTTagCompound level, int sectionCount) {
        NBTTagList result = new NBTTagList();
        collect(level.getTagList(VANILLA_SECTIONS, Constants.NBT.TAG_COMPOUND), sectionCount, true, result);
        collect(level.getTagList(EXTENDED_SECTIONS, Constants.NBT.TAG_COMPOUND), sectionCount, true, result);
        return result;
    }

    /**
     * Stored sections that do not fit in a chunk of {@code sectionCount} sections (the height was lowered since they
     * were saved), or {@code null} if there are none. They are carried along and written back unchanged.
     */
    @Nullable
    public static NBTTagList sectionsBeyond(NBTTagCompound level, int sectionCount) {
        NBTTagList result = new NBTTagList();
        collect(level.getTagList(VANILLA_SECTIONS, Constants.NBT.TAG_COMPOUND), sectionCount, false, result);
        collect(level.getTagList(EXTENDED_SECTIONS, Constants.NBT.TAG_COMPOUND), sectionCount, false, result);
        return result.isEmpty() ? null : result;
    }

    private static void collect(NBTTagList from, int sectionCount, boolean inRange, NBTTagList into) {
        for (int i = 0; i < from.tagCount(); i++) {
            NBTTagCompound section = from.getCompoundTagAt(i);
            int y = sectionY(section);
            if ((y < sectionCount) == inRange) {
                into.appendTag(section);
            }
        }
    }

    /** Vanilla writes {@code Y} as {@code (byte) (y & 255)}; read it back unsigned. */
    private static int sectionY(NBTTagCompound section) {
        return section.getByte("Y") & 0xFF;
    }
}
