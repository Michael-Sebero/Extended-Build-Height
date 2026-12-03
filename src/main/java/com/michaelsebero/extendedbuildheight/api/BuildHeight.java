package com.michaelsebero.extendedbuildheight.api;

import com.michaelsebero.extendedbuildheight.core.HeightLimits;
import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.World;

/**
 * Public API. Most mods need nothing from here: {@code world.getHeight()}, {@code world.isOutsideBuildHeight(pos)}
 * and {@code chunk.getBlockStorageArray().length} all reflect the extended height. The bottom of the world stays at
 * y=0 and sections stay indexed by {@code y >> 4}.
 */
public final class BuildHeight {
    /** The vanilla build height. Terrain generation stays below it. */
    public static final int VANILLA = HeightLimits.VANILLA_HEIGHT;

    private BuildHeight() {
    }

    /**
     * The exclusive upper build limit of {@code world}: the lowest y at which blocks can no longer be placed. Unlike
     * {@code world.getHeight()}, this is never lowered to {@link #VANILLA} while a chunk is being populated.
     */
    public static int getBuildHeight(World world) {
        return Heights.of(world);
    }

    /** Number of 16-block sections in each chunk column of {@code world}. */
    public static int getSectionCount(World world) {
        return Heights.sectionsOf(world);
    }
}
