package com.michaelsebero.extendedbuildheight;

import com.michaelsebero.extendedbuildheight.core.Heights;
import com.michaelsebero.extendedbuildheight.dev.DevSelfTest;
import com.michaelsebero.extendedbuildheight.network.HeightSync;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.network.NetworkCheckHandler;
import net.minecraftforge.fml.relauncher.Side;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.spongepowered.asm.mixin.MixinEnvironment;

import java.util.Map;

@Mod(
        modid = ExtendedBuildHeight.MODID,
        useMetadata = true,
        // Embeddium Legacy renders the sections above y=255; vanilla's renderer is fixed at 16 sections. It is client-only,
        // so a dedicated server does not need it.
        dependencies = "required-after:mixinbooter;required-client:embeddiumlegacy"
)
public class ExtendedBuildHeight {
    public static final String MODID = "extendedbuildheight";
    private static final Logger LOGGER = LogManager.getLogger("ExtendedBuildHeight");

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        HeightSync.register();
        MinecraftForge.EVENT_BUS.register(HeightSync.class);
        if (event.getSide().isClient()) {
            DevSelfTest.registerIfRequested();
        }
        LOGGER.info("Server build height: {} (vanilla {})", Heights.server(), Heights.VANILLA_HEIGHT);
    }

    /**
     * {@code -Dextendedbuildheight.audit=true} applies every mixin now instead of when its target class first loads,
     * so a mod conflict that breaks one of them shows up at startup rather than in the middle of a game.
     */
    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        if (Boolean.getBoolean("extendedbuildheight.audit")) {
            LOGGER.info("Auditing mixins");
            MixinEnvironment.getCurrentEnvironment().audit();
            LOGGER.info("Mixin audit finished");
        }
    }

    /**
     * A client without this mod would misread this server's chunk packets (they carry more than 16 sections), so it is
     * refused. A server without this mod is fine to join: the client simply stays at the vanilla height.
     */
    @NetworkCheckHandler
    public boolean checkRemote(Map<String, String> mods, Side remoteSide) {
        return remoteSide == Side.SERVER || mods.containsKey(MODID);
    }
}
