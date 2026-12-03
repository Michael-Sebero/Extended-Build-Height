package com.michaelsebero.extendedbuildheight.core;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SectionStorageTest {
    private static NBTTagCompound section(int y) {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setByte("Y", (byte) (y & 255));
        tag.setByteArray("Blocks", new byte[]{(byte) y});
        return tag;
    }

    private static NBTTagCompound levelWithSections(int... ys) {
        NBTTagList list = new NBTTagList();
        for (int y : ys) {
            list.appendTag(section(y));
        }
        NBTTagCompound level = new NBTTagCompound();
        level.setTag(SectionStorage.VANILLA_SECTIONS, list);
        return level;
    }

    private static List<Integer> ys(NBTTagList list) {
        List<Integer> result = new ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) {
            result.add(list.getCompoundTagAt(i).getByte("Y") & 0xFF);
        }
        return result;
    }

    private static List<Integer> list(Integer... values) {
        List<Integer> result = new ArrayList<>();
        for (Integer v : values) {
            result.add(v);
        }
        return result;
    }

    @Test
    void vanillaOnlyChunkIsWrittenExactlyAsVanilla() {
        NBTTagCompound level = levelWithSections(0, 3, 15);
        SectionStorage.splitForSave(level, null);

        assertEquals(list(0, 3, 15), ys(level.getTagList(SectionStorage.VANILLA_SECTIONS, Constants.NBT.TAG_COMPOUND)));
        assertFalse(level.hasKey(SectionStorage.EXTENDED_SECTIONS), "no extra tag for chunks that do not need it");
    }

    @Test
    void sectionsAboveVanillaMoveToTheirOwnList() {
        NBTTagCompound level = levelWithSections(0, 15, 16, 31);
        SectionStorage.splitForSave(level, null);

        assertEquals(list(0, 15), ys(level.getTagList(SectionStorage.VANILLA_SECTIONS, Constants.NBT.TAG_COMPOUND)));
        assertEquals(list(16, 31), ys(level.getTagList(SectionStorage.EXTENDED_SECTIONS, Constants.NBT.TAG_COMPOUND)));
    }

    @Test
    void saveThenLoadRoundTrips() {
        NBTTagCompound level = levelWithSections(2, 20, 31);
        SectionStorage.splitForSave(level, null);

        assertEquals(list(2, 20, 31), ys(SectionStorage.sectionsToLoad(level, 32)));
        assertNull(SectionStorage.sectionsBeyond(level, 32));
    }

    @Test
    void loadingDoesNotModifyTheStoredTag() {
        NBTTagCompound level = levelWithSections(2, 20);
        SectionStorage.splitForSave(level, null);
        NBTTagCompound before = level.copy();

        SectionStorage.sectionsToLoad(level, 32);
        SectionStorage.sectionsBeyond(level, 16);

        assertEquals(before, level);
    }

    @Test
    void loweredHeightKeepsHigherSectionsAndWritesThemBack() {
        NBTTagCompound saved = levelWithSections(1, 18, 30);
        SectionStorage.splitForSave(saved, null);

        // Reloaded with a 384-block height (24 sections): 30 does not fit.
        assertEquals(list(1, 18), ys(SectionStorage.sectionsToLoad(saved, 24)));
        NBTTagList preserved = SectionStorage.sectionsBeyond(saved, 24);
        assertEquals(list(30), ys(preserved));

        // Saved again: vanilla wrote what the chunk holds (1 and 18); the preserved section rides along.
        NBTTagCompound resaved = levelWithSections(1, 18);
        SectionStorage.splitForSave(resaved, preserved);
        assertEquals(list(1), ys(resaved.getTagList(SectionStorage.VANILLA_SECTIONS, Constants.NBT.TAG_COMPOUND)));
        assertEquals(list(18, 30), ys(resaved.getTagList(SectionStorage.EXTENDED_SECTIONS, Constants.NBT.TAG_COMPOUND)));

        // Raised back to 512: everything is there again.
        assertEquals(list(1, 18, 30), ys(SectionStorage.sectionsToLoad(resaved, 32)));
    }

    @Test
    void vanillaHeightServerNeverSeesExtendedSections() {
        NBTTagCompound level = levelWithSections(0, 17);
        SectionStorage.splitForSave(level, null);

        assertEquals(list(0), ys(SectionStorage.sectionsToLoad(level, 16)));
        assertEquals(list(17), ys(SectionStorage.sectionsBeyond(level, 16)));
    }

    @Test
    void sanitizeClampsAndRoundsToWholeSections() {
        assertEquals(256, HeightLimits.sanitize(0));
        assertEquals(256, HeightLimits.sanitize(256));
        assertEquals(272, HeightLimits.sanitize(257));
        assertEquals(384, HeightLimits.sanitize(384));
        assertEquals(512, HeightLimits.sanitize(512));
        assertEquals(512, HeightLimits.sanitize(4096));
        assertTrue(HeightLimits.MAX_HEIGHT >> 4 <= 32, "section masks are 32-bit ints");
    }
}
