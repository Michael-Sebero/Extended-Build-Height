package com.michaelsebero.extendedbuildheight.core;

import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.common.config.Configuration;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.File;

/**
 * Settings read once, before any world exists. The build height decides how many sections every chunk is allocated
 * with, so it cannot change while the game runs; that is why this is not a Forge {@code @Config} with an in-game GUI.
 */
public final class EBHConfig {
    private static final Logger LOGGER = LogManager.getLogger("ExtendedBuildHeight");
    private static volatile EBHConfig instance;

    private final int buildHeight;
    private final boolean vanillaHeightForWorldGen;

    private EBHConfig(int buildHeight, boolean vanillaHeightForWorldGen) {
        this.buildHeight = buildHeight;
        this.vanillaHeightForWorldGen = vanillaHeightForWorldGen;
    }

    public static EBHConfig get() {
        EBHConfig config = instance;
        if (config == null) {
            synchronized (EBHConfig.class) {
                config = instance;
                if (config == null) {
                    instance = config = load();
                }
            }
        }
        return config;
    }

    public int buildHeight() {
        return this.buildHeight;
    }

    public boolean vanillaHeightForWorldGen() {
        return this.vanillaHeightForWorldGen;
    }

    private static EBHConfig load() {
        File home = Launch.minecraftHome != null ? Launch.minecraftHome : new File(".");
        Configuration cfg = new Configuration(new File(new File(home, "config"), "extendedbuildheight.cfg"));

        int requested = cfg.getInt("buildHeight", Configuration.CATEGORY_GENERAL, HeightLimits.MAX_HEIGHT, HeightLimits.VANILLA_HEIGHT,
                HeightLimits.MAX_HEIGHT,
                "Build height in blocks for every dimension, rounded up to a multiple of 16. Vanilla is 256.\n"
                        + "Multiplayer clients use the server's value. Lowering it later does not delete anything: sections\n"
                        + "above the new limit stay in the save untouched until the limit is raised again.");
        boolean worldGen = cfg.getBoolean("vanillaHeightForWorldGen", Configuration.CATEGORY_GENERAL, true,
                "While a chunk is being generated or populated, report the vanilla height (256) from world.getHeight(),\n"
                        + "so terrain, ore and structure generators that scale with it keep generating what they always did.");
        if (cfg.hasChanged()) {
            cfg.save();
        }

        int height = HeightLimits.sanitize(requested);
        if (height != requested) {
            LOGGER.warn("buildHeight {} is not a multiple of 16; using {}", requested, height);
        }
        LOGGER.info("Build height is {} blocks ({} sections per chunk)", height, height >> 4);
        return new EBHConfig(height, worldGen);
    }
}
