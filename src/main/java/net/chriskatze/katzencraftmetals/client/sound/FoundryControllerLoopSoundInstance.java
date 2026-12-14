package net.chriskatze.katzencraftmetals.client.sound;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryControllerBlock;
import net.chriskatze.katzencraftmetals.sound.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Positional looping Foundry furnace sound.
 *
 * The loop fades in after the startup sound and fades out naturally whenever
 * the Controller stops actively melting. There is deliberately no stop sound.
 */
final class FoundryControllerLoopSoundInstance
        extends AbstractTickableSoundInstance {

    private static final float BASE_VOLUME =
            0.30F;

    private static final float ALLOY_VOLUME =
            0.34F;

    private static final float FADE_IN_PER_TICK =
            0.025F;

    /*
     * ~1.1s smooth cooldown fade-out.
     */
    private static final float FADE_OUT_PER_TICK =
            0.014F;

    private final ClientLevel level;
    private final BlockPos pos;
    private int ageTicks;
    private boolean alloying;

    FoundryControllerLoopSoundInstance(
            ClientLevel level,
            BlockPos pos
    ) {
        super(
                ModSounds.FOUNDRY_SMELTING_LOOP.get(),
                SoundSource.BLOCKS,
                SoundInstance.createUnseededRandom()
        );

        this.level = level;
        this.pos = pos.immutable();

        this.x = pos.getX() + 0.5D;
        this.y = pos.getY() + 0.5D;
        this.z = pos.getZ() + 0.5D;

        this.volume = 0.0F;
        this.pitch = 1.0F;
        this.looping = true;
        this.delay = 0;
        this.attenuation =
                SoundInstance.Attenuation.LINEAR;
        this.relative = false;
    }

    void setAlloying(boolean alloying) {
        this.alloying = alloying;
    }

    @Override
    public boolean canStartSilent() {
        return true;
    }

    @Override
    public void tick() {
        if (isStillMelting()) {
            ageTicks++;

            float breath = (float) (Math.sin(ageTicks * 0.055D) * 0.010D);
            float shimmer = (float) (Math.sin(ageTicks * 0.045D) * 0.008D);

            float targetVolume = (alloying ? ALLOY_VOLUME : BASE_VOLUME) + breath;
            float targetPitch = (alloying ? 0.95F : 1.00F) + shimmer;

            if (volume < targetVolume) {
                volume = Math.min(targetVolume, volume + Math.min(FADE_IN_PER_TICK, (targetVolume - volume) * 0.16F + 0.015F));
            } else {
                volume += (targetVolume - volume) * 0.08F;
            }
            pitch += (targetPitch - pitch) * 0.08F;
            return;
        }

        volume =
                Math.max(
                        0.0F,
                        volume - FADE_OUT_PER_TICK
                );

        if (volume <= 0.001F) {
            stop();
        }
    }

    private boolean isStillMelting() {
        Minecraft minecraft =
                Minecraft.getInstance();

        if (
                minecraft.level != level
                        || !level.hasChunkAt(pos)
        ) {
            return false;
        }

        BlockState state =
                level.getBlockState(
                        pos
                );

        return state.is(
                ModBlocks.FOUNDRY_CONTROLLER.get()
        )
                && state.hasProperty(
                FoundryControllerBlock.LIT
        )
                && state.getValue(
                FoundryControllerBlock.LIT
        );
    }
}
