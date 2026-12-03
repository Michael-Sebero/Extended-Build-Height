package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.block.state.IBlockState;
import net.minecraft.network.play.server.SPacketBlockChange;
import net.minecraft.network.play.server.SPacketChunkData;
import net.minecraft.network.Packet;
import net.minecraft.server.management.PlayerChunkMap;
import net.minecraft.server.management.PlayerChunkMapEntry;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.common.ForgeModContainer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import javax.annotation.Nullable;
import java.util.Arrays;

/**
 * Vanilla batches block changes as {@code short}s of {@code x << 12 | z << 8 | y}: eight bits of y, so y=256 and up
 * would corrupt the x/z bits and update the wrong block on the client. Changes in that range are kept here instead,
 * and sent the same way vanilla sends a small batch (one {@code SPacketBlockChange} each) or a large one (a partial
 * chunk packet of the touched sections). Changes below y=256 never come here; vanilla's batching is untouched.
 */
@Mixin(PlayerChunkMapEntry.class)
public abstract class MixinPlayerChunkMapEntry {
    @Shadow @Final private PlayerChunkMap playerChunkMap;
    @Shadow @Final private ChunkPos pos;
    @Shadow @Nullable private Chunk chunk;
    @Shadow private boolean sentToPlayers;

    @Shadow public abstract void sendPacket(Packet<?> packet);
    @Shadow private void sendBlockEntity(@Nullable TileEntity be) {}

    /** Local positions packed as {@code y << 8 | z << 4 | x}. */
    @Unique private int[] ebh$highChanges = new int[8];
    @Unique private int ebh$highChangeCount;
    @Unique private int ebh$highSections;

    @Inject(method = "blockChanged", at = @At("HEAD"), cancellable = true)
    private void ebh$blockChanged(int x, int y, int z, CallbackInfo ci) {
        if (y < Heights.VANILLA_HEIGHT) {
            return;
        }
        ci.cancel();
        if (!this.sentToPlayers) {
            return;
        }
        // A set, so marking the entry twice in one tick is harmless.
        this.playerChunkMap.entryChanged((PlayerChunkMapEntry) (Object) this);
        this.ebh$highSections |= 1 << (y >> 4);

        int packed = y << 8 | (z & 15) << 4 | (x & 15);
        for (int i = 0; i < this.ebh$highChangeCount; i++) {
            if (this.ebh$highChanges[i] == packed) {
                return;
            }
        }
        if (this.ebh$highChangeCount == this.ebh$highChanges.length) {
            this.ebh$highChanges = Arrays.copyOf(this.ebh$highChanges, this.ebh$highChanges.length << 1);
        }
        this.ebh$highChanges[this.ebh$highChangeCount++] = packed;
    }

    @Inject(method = "update", at = @At("HEAD"))
    private void ebh$sendHighChanges(CallbackInfo ci) {
        if (this.ebh$highChangeCount == 0) {
            return;
        }
        if (this.sentToPlayers && this.chunk != null) {
            WorldServer world = this.playerChunkMap.getWorldServer();
            if (this.ebh$highChangeCount >= ForgeModContainer.clumpingThreshold) {
                // Not a full-chunk mask (that is exactly 65535), so only these sections are sent.
                this.sendPacket(new SPacketChunkData(this.chunk, this.ebh$highSections));
            } else {
                for (int i = 0; i < this.ebh$highChangeCount; i++) {
                    int packed = this.ebh$highChanges[i];
                    BlockPos blockPos = new BlockPos(this.pos.x << 4 | packed & 15, packed >>> 8, this.pos.z << 4 | packed >> 4 & 15);
                    this.sendPacket(new SPacketBlockChange(world, blockPos));
                    IBlockState state = world.getBlockState(blockPos);
                    if (state.getBlock().hasTileEntity(state)) {
                        this.sendBlockEntity(world.getTileEntity(blockPos));
                    }
                }
            }
        }
        this.ebh$highChangeCount = 0;
        this.ebh$highSections = 0;
    }
}
