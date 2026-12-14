package net.chriskatze.katzencraftmetals.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.chriskatze.katzencraftmetals.worldgen.NoiseOreOverrides;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.*;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** No active overrides: one empty-map/block check; all native noise/seed behavior stays intact. */
@Mixin(NoiseBasedChunkGenerator.class)
public class NoiseOreGenerationMixin {
    @WrapOperation(method = "doFill", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/levelgen/NoiseChunk;getInterpolatedState()Lnet/minecraft/world/level/block/state/BlockState;"))
    private BlockState katzencraftmetals$filterNoiseOre(NoiseChunk noise, Operation<BlockState> original,
                                                        Blender blender, StructureManager structures,
                                                        RandomState random, ChunkAccess chunk, int minCellY, int cellCountY) {
        BlockState state = original.call(noise);
        if (NoiseOreOverrides.SCOPES.isEmpty() || !NoiseOreOverrides.isTargetBlock(state)) return state;
        var level = ((StructureManagerAccessor) structures).katzencraftmetals$level();
        if (!(level instanceof WorldGenLevel world)) return state;
        var biome = chunk.getNoiseBiome(QuartPos.fromBlock(noise.blockX()), QuartPos.fromBlock(noise.blockY()), QuartPos.fromBlock(noise.blockZ()));
        return NoiseOreOverrides.filter(state, world.getLevel().dimension().location(), biome, NoiseOreOverrides.SCOPES);
    }
}
