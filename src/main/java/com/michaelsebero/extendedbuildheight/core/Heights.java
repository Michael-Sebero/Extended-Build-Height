package com.michaelsebero.extendedbuildheight.core;

import net.minecraft.world.World;

import javax.annotation.Nullable;

/**
 * The build height in effect, per logical side.
 *
 * <p>The server side uses the configured height, fixed for the life of the JVM because it decides how many sections
 * every chunk has. The client side starts at the vanilla height and only goes up when a server running this mod says
 * so (see {@code HeightSync}); it falls back to vanilla on disconnect. Keeping the two apart matters in singleplayer,
 * where the integrated server and the client share this class.
 */
public final class Heights {
    public static final int VANILLA_HEIGHT = HeightLimits.VANILLA_HEIGHT;
    public static final int MAX_HEIGHT = HeightLimits.MAX_HEIGHT;

    private static final int SERVER_HEIGHT = EBHConfig.get().buildHeight();
    private static volatile int clientHeight = VANILLA_HEIGHT;

    /**
     * World-generation depth per thread (chunk generation and population). While above zero,
     * {@code World#getHeight()} reports the vanilla height.
     */
    private static final ThreadLocal<int[]> POPULATING = ThreadLocal.withInitial(() -> new int[1]);

    private Heights() {
    }

    /** Height of server-side worlds, in blocks. */
    public static int server() {
        return SERVER_HEIGHT;
    }

    /** Height of client-side worlds, in blocks, as announced by the server. */
    public static int client() {
        return clientHeight;
    }

    /** The build height of the given world, in blocks. {@code null} is treated as a server world. */
    public static int of(@Nullable World world) {
        return world != null && world.isRemote ? clientHeight : SERVER_HEIGHT;
    }

    /** Number of 16-block sections in a chunk column of the given world. */
    public static int sectionsOf(@Nullable World world) {
        return of(world) >> 4;
    }

    /**
     * What {@code WorldProvider#getHeight()} reports. Identical to {@link #of(World)}, except that chunk generation and
     * population on the server see the vanilla height when {@code vanillaHeightForWorldGen} is on, so terrain, ore and
     * structure generators that scale with {@code world.getHeight()} keep generating exactly what they did before.
     */
    public static int advertised(@Nullable World world) {
        if (world != null && !world.isRemote && POPULATING.get()[0] > 0 && EBHConfig.get().vanillaHeightForWorldGen()) {
            return VANILLA_HEIGHT;
        }
        return of(world);
    }

    public static void setClientHeight(int height) {
        clientHeight = HeightLimits.sanitize(height);
    }

    public static void resetClientHeight() {
        clientHeight = VANILLA_HEIGHT;
    }

    public static void beginPopulation() {
        POPULATING.get()[0]++;
    }

    public static void endPopulation() {
        int[] depth = POPULATING.get();
        if (depth[0] > 0) {
            depth[0]--;
        }
    }

    /** Clears a population depth left behind by an exception inside a populator. Called once per server tick. */
    public static void resetPopulation() {
        POPULATING.get()[0] = 0;
    }
}
