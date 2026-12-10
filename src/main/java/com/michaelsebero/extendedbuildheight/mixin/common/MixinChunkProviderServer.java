package com.michaelsebero.extendedbuildheight.mixin.common;

import com.michaelsebero.extendedbuildheight.core.Heights;
import net.minecraft.world.gen.ChunkProviderServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Terrain generation sees the vanilla height too, not just population.
 *
 * <p>{@code vanillaHeightForWorldGen} promises that generators produce exactly what they did before. Population is
 * covered in {@link MixinChunk}; this covers {@code IChunkGenerator#generateChunk}, which is where a generator shapes
 * the terrain itself. Generators that size their noise or height loops from {@code world.getHeight()} (Modern Beta's
 * Beta-style terrain, for one) would otherwise build the column for 512 blocks: slower, and not the terrain they make
 * without this mod. A generator that throws leaves the depth raised; {@code Heights.resetPopulation()} clears it every
 * server tick, as it already does for population.
 */
@Mixin(ChunkProviderServer.class)
public abstract class MixinChunkProviderServer {

    @Inject(method = "provideChunk",
            at = @At(value = "INVOKE",
                     target = "Lnet/minecraft/world/gen/IChunkGenerator;generateChunk(II)Lnet/minecraft/world/chunk/Chunk;"))
    private void ebh$beginGeneration(int x, int z, CallbackInfoReturnable<net.minecraft.world.chunk.Chunk> cir) {
        Heights.beginPopulation();
    }

    @Inject(method = "provideChunk",
            at = @At(value = "INVOKE", shift = At.Shift.AFTER,
                     target = "Lnet/minecraft/world/gen/IChunkGenerator;generateChunk(II)Lnet/minecraft/world/chunk/Chunk;"))
    private void ebh$endGeneration(int x, int z, CallbackInfoReturnable<net.minecraft.world.chunk.Chunk> cir) {
        Heights.endPopulation();
    }
}
