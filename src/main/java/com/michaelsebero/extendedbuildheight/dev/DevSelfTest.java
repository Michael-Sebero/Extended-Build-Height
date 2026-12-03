package com.michaelsebero.extendedbuildheight.dev;

import com.michaelsebero.extendedbuildheight.core.Heights;
import com.michaelsebero.extendedbuildheight.core.SectionStorage;
import net.minecraft.block.Block;
import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.util.ScreenShotHelper;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.EnumSkyBlock;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.storage.RegionFileCache;
import net.minecraft.world.storage.ThreadedFileIOBase;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.DataInputStream;
import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Developer end-to-end check, run in a dev client with {@code -Dextendedbuildheight.selfTest=build} and then again
 * with {@code =verify} on the same save. The world itself is opened by Embeddium Legacy's
 * {@code -Dembeddiumlegacy.devAutoWorld}. {@code build} places blocks, a chest and a lit platform up to y=511 through
 * {@code setBlockState} and commands, checks them on the server and (after the network round trip) on the client,
 * checks the saved NBT layout, takes a screenshot and exits. {@code verify} checks that everything came back from disk.
 * The result is logged as one line starting with {@code SELFTEST}.
 */
public final class DevSelfTest {
    private static final Logger LOGGER = LogManager.getLogger("ExtendedBuildHeightTest");
    private static final int SCREENSHOT_AFTER = 240;

    private final boolean build;
    private final List<String> failures = Collections.synchronizedList(new ArrayList<>());
    private final List<String> passes = Collections.synchronizedList(new ArrayList<>());

    // Written on the server thread, read on the client thread.
    private volatile BlockPos base;
    private volatile boolean serverReady;
    private volatile boolean commandsRequested;
    private volatile boolean commandsDone;
    private volatile boolean saved;
    private volatile int heightDuringPopulation = -1;

    private int clientTicks;
    private int readyAtTick = -1;
    private int commandsRequestedAtTick = -1;
    private boolean clientChecked;
    private boolean commandsChecked;
    private boolean finished;

    private DevSelfTest(boolean build) {
        this.build = build;
    }

    public static void registerIfRequested() {
        String phase = System.getProperty("extendedbuildheight.selfTest");
        if (phase == null || phase.isEmpty()) {
            return;
        }
        DevSelfTest test = new DevSelfTest(!"verify".equals(phase));
        MinecraftForge.EVENT_BUS.register(test);
        GameRegistry.registerWorldGenerator((random, chunkX, chunkZ, world, generator, provider) -> {
            if (world.provider.getDimension() == 0) {
                test.heightDuringPopulation = world.getHeight();
            }
        }, Integer.MAX_VALUE);
        LOGGER.info("Self-test registered, phase {}", test.build ? "build" : "verify");
    }

    // ---------------------------------------------------------------- server

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        MinecraftServer server = FMLCommonHandler.instance().getMinecraftServerInstance();
        if (server == null || server.getPlayerList().getPlayers().isEmpty()) {
            return;
        }
        WorldServer world = server.getWorld(0);
        EntityPlayerMP player = server.getPlayerList().getPlayers().get(0);

        if (!this.serverReady) {
            BlockPos spawn = world.getSpawnPoint();
            this.base = new BlockPos((spawn.getX() >> 4 << 4) + 24, 0, (spawn.getZ() >> 4 << 4) + 8);
            if (this.build) {
                this.buildStructure(world);
            }
            this.checkWorld("server", world, true);
            this.checkServerOnly(server, world);
            player.capabilities.isFlying = true;
            player.sendPlayerAbilities();
            player.connection.setPlayerLocation(this.base.getX() - 14.5, 392, this.base.getZ() + 0.5, -90f, -12f);
            this.serverReady = true;
            return;
        }

        if (this.build && this.commandsRequested && !this.commandsDone) {
            this.runCommands(server);
            this.commandsDone = true;
        }

        if (this.build && this.commandsDone && !this.saved) {
            this.saveAndInspect(server, world);
            this.saved = true;
        }
    }

    private void buildStructure(WorldServer world) {
        int x = this.base.getX();
        int z = this.base.getZ();
        // 256 changes in one column: more than the clumping threshold, so it goes out as a partial chunk packet.
        for (int y = 256; y < 511; y++) {
            world.setBlockState(new BlockPos(x, y, z), Blocks.GOLD_BLOCK.getDefaultState());
        }
        world.setBlockState(new BlockPos(x, 511, z), Blocks.DIAMOND_BLOCK.getDefaultState());
        for (int dx = -3; dx <= 3; dx++) {
            for (int dz = -3; dz <= 3; dz++) {
                if (dx != 0 || dz != 0) {
                    world.setBlockState(new BlockPos(x + dx, 400, z + dz), Blocks.GLOWSTONE.getDefaultState());
                }
            }
        }
        BlockPos chest = new BlockPos(x + 2, 300, z);
        world.setBlockState(chest, Blocks.CHEST.getDefaultState());
        TileEntity te = world.getTileEntity(chest);
        if (te instanceof TileEntityChest) {
            ((TileEntityChest) te).setInventorySlotContents(0, new ItemStack(Items.DIAMOND, 7));
        }
        this.expect("placing at y=512 is refused", !world.setBlockState(new BlockPos(x, 512, z), Blocks.STONE.getDefaultState()));
    }

    private void runCommands(MinecraftServer server) {
        int x = this.base.getX();
        int z = this.base.getZ();
        int set = server.getCommandManager().executeCommand(server, "setblock " + (x - 2) + " 450 " + z + " minecraft:emerald_block");
        int fill = server.getCommandManager().executeCommand(server,
                "fill " + (x - 1) + " 500 " + (z + 5) + " " + (x + 1) + " 502 " + (z + 7) + " minecraft:stone");
        this.expect("/setblock at y=450 succeeds", set > 0);
        this.expect("/fill at y=500-502 succeeds", fill > 0);
    }

    private void checkServerOnly(MinecraftServer server, WorldServer world) {
        this.expectEq("build limit", Heights.server(), server.getBuildLimit());
        this.expectEq("world.getHeight()", Heights.server(), world.getHeight());
        if (this.build) {
            this.expectEq("world.getHeight() during population", Heights.VANILLA_HEIGHT, this.heightDuringPopulation);
        }
        int x = this.base.getX();
        int z = this.base.getZ();
        this.expectEq("height map at the tower", 512, world.getHeight(x, z));
        this.expectEq("height map under the platform's top", 401, world.getHeight(x + 1, z + 1));
        this.expectEq("sky light above the platform", 15, world.getLightFor(EnumSkyBlock.SKY, new BlockPos(x + 1, 401, z + 1)));
        this.expect("sky light below the platform is shaded",
                world.getLightFor(EnumSkyBlock.SKY, new BlockPos(x + 1, 399, z + 1)) < 15);
        this.expectEq("block light under glowstone", 14, world.getLightFor(EnumSkyBlock.BLOCK, new BlockPos(x + 1, 399, z + 1)));
        TileEntity te = world.getTileEntity(new BlockPos(x + 2, 300, z));
        ItemStack stack = te instanceof TileEntityChest ? ((TileEntityChest) te).getStackInSlot(0) : ItemStack.EMPTY;
        this.expect("chest at y=300 holds 7 diamonds", stack.getItem() == Items.DIAMOND && stack.getCount() == 7);
        if (!this.build) {
            this.expectBlock("server", world, new BlockPos(x - 2, 450, z), Blocks.EMERALD_BLOCK);
            this.expectBlock("server", world, new BlockPos(x, 501, z + 6), Blocks.STONE);
        }
    }

    private void saveAndInspect(MinecraftServer server, WorldServer world) {
        server.saveAllWorlds(false);
        try {
            ThreadedFileIOBase.getThreadedIOInstance().waitForFinish();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        File dir = world.getSaveHandler().getWorldDirectory();
        try (DataInputStream in = RegionFileCache.getChunkInputStream(dir, this.base.getX() >> 4, this.base.getZ() >> 4)) {
            NBTTagCompound level = CompressedStreamTools.read(in).getCompoundTag("Level");
            NBTTagList vanilla = level.getTagList(SectionStorage.VANILLA_SECTIONS, Constants.NBT.TAG_COMPOUND);
            NBTTagList extended = level.getTagList(SectionStorage.EXTENDED_SECTIONS, Constants.NBT.TAG_COMPOUND);
            boolean vanillaInRange = true;
            for (int i = 0; i < vanilla.tagCount(); i++) {
                vanillaInRange &= (vanilla.getCompoundTagAt(i).getByte("Y") & 0xFF) < 16;
            }
            this.expect("saved Sections list only holds y<256", vanillaInRange && vanilla.tagCount() > 0);
            this.expectEq("saved extended sections", 16, extended.tagCount());
        } catch (Exception e) {
            this.fail("reading the saved chunk: " + e);
        }
    }

    // ---------------------------------------------------------------- client

    @SubscribeEvent
    public void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END || this.finished) {
            return;
        }
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.world == null || mc.player == null || !this.serverReady) {
            return;
        }
        this.clientTicks++;
        if (this.readyAtTick < 0) {
            this.readyAtTick = this.clientTicks;
        }
        int since = this.clientTicks - this.readyAtTick;

        if (!this.clientChecked && since >= 100) {
            this.clientChecked = true;
            this.expectEq("client height", Heights.server(), Heights.client());
            this.expectEq("client world.getHeight()", Heights.server(), mc.world.getHeight());
            this.checkWorld("client", mc.world, false);
            this.commandsRequested = true;
            this.commandsRequestedAtTick = this.clientTicks;
        }

        if (this.build && this.commandsDone && !this.commandsChecked && this.clientTicks - this.commandsRequestedAtTick >= 40) {
            this.commandsChecked = true;
            this.expectBlock("client", mc.world, new BlockPos(this.base.getX() - 2, 450, this.base.getZ()), Blocks.EMERALD_BLOCK);
            this.expectBlock("client", mc.world, new BlockPos(this.base.getX(), 501, this.base.getZ() + 6), Blocks.STONE);
        }

        if (since == SCREENSHOT_AFTER) {
            String name = "ebh-selftest-" + (this.build ? "build" : "verify") + ".png";
            ScreenShotHelper.saveScreenshot(mc.gameDir, name, mc.displayWidth, mc.displayHeight, mc.getFramebuffer());
            LOGGER.info("Screenshot saved: {}", new File(new File(mc.gameDir, "screenshots"), name).getAbsolutePath());
        }

        boolean serverDone = !this.build || (this.saved && this.commandsChecked);
        if (since > SCREENSHOT_AFTER && serverDone) {
            this.finished = true;
            if (this.failures.isEmpty()) {
                LOGGER.info("SELFTEST PASS ({}): {} checks", this.build ? "build" : "verify", this.passes.size());
            } else {
                LOGGER.error("SELFTEST FAIL ({}): {} of {} checks failed: {}", this.build ? "build" : "verify",
                        this.failures.size(), this.failures.size() + this.passes.size(), this.failures);
            }
            FMLCommonHandler.instance().exitJava(this.failures.isEmpty() ? 0 : 1, true);
        }
    }

    // ---------------------------------------------------------------- shared

    private void checkWorld(String side, World world, boolean includeTop) {
        int x = this.base.getX();
        int z = this.base.getZ();
        this.expectEq(side + " sections per chunk", Heights.server() >> 4, world.getChunk(x >> 4, z >> 4).getBlockStorageArray().length);
        this.expect(side + " y=511 is inside the world", !world.isOutsideBuildHeight(new BlockPos(x, 511, z)));
        this.expect(side + " y=512 is outside the world", world.isOutsideBuildHeight(new BlockPos(x, 512, z)));
        this.expectBlock(side, world, new BlockPos(x, 256, z), Blocks.GOLD_BLOCK);
        this.expectBlock(side, world, new BlockPos(x, 333, z), Blocks.GOLD_BLOCK);
        this.expectBlock(side, world, new BlockPos(x, 510, z), Blocks.GOLD_BLOCK);
        this.expectBlock(side, world, new BlockPos(x, 511, z), Blocks.DIAMOND_BLOCK);
        this.expectBlock(side, world, new BlockPos(x + 3, 400, z - 3), Blocks.GLOWSTONE);
        this.expectBlock(side, world, new BlockPos(x + 2, 300, z), Blocks.CHEST);
        this.expect(side + " chest tile entity at y=300", world.getTileEntity(new BlockPos(x + 2, 300, z)) instanceof TileEntityChest);
    }

    private void expectBlock(String side, World world, BlockPos pos, Block block) {
        Block actual = world.getBlockState(pos).getBlock();
        this.expect(side + " " + block.getRegistryName() + " at y=" + pos.getY() + " (found " + actual.getRegistryName() + ")", actual == block);
    }

    private void expectEq(String what, int expected, int actual) {
        this.expect(what + " = " + expected + " (was " + actual + ")", expected == actual);
    }

    private void expect(String what, boolean ok) {
        if (ok) {
            this.passes.add(what);
        } else {
            this.fail(what);
        }
    }

    private void fail(String what) {
        this.failures.add(what);
        LOGGER.error("SELFTEST check failed: {}", what);
    }
}
