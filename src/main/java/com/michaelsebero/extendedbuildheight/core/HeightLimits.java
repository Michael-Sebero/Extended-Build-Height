package com.michaelsebero.extendedbuildheight.core;

/** Fixed limits. Kept apart from {@link Heights}, which reads the config when it is first used. */
public final class HeightLimits {
    /** The vanilla 1.12.2 build height. Terrain generation never goes above it. */
    public static final int VANILLA_HEIGHT = 256;

    /**
     * The highest supported build height: 32 sections. Every per-section bitmask vanilla puts on the wire and keeps in
     * memory is a 32-bit {@code int} built with {@code 1 << sectionY}; going past 32 sections would mean replacing
     * those code paths instead of nudging their bounds, which is what makes tall-world mods incompatible.
     */
    public static final int MAX_HEIGHT = 512;

    private HeightLimits() {
    }

    /** Clamps a requested height to [{@link #VANILLA_HEIGHT}, {@link #MAX_HEIGHT}] and rounds it up to a whole section. */
    public static int sanitize(int height) {
        int rounded = (height + 15) & ~15;
        return Math.max(VANILLA_HEIGHT, Math.min(MAX_HEIGHT, rounded));
    }
}
