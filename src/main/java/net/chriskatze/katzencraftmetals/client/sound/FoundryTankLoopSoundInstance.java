package net.chriskatze.katzencraftmetals.client.sound;

import net.chriskatze.katzencraftmetals.sound.ModSounds;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * One native streamed loop per molten vessel, independent of its Controller identity.
 * Volume and pitch adapt smoothly to vessel fullness and size.
 */
final class FoundryTankLoopSoundInstance extends AbstractTickableSoundInstance {
    private static final float VOLUME = 0.50F;
    private static final int MIN_ACTIVE_TICKS = 34;
    private static final int ACTIVE_TICK_SPAN = 37; // 34..70 ticks (~1.7-3.5s swell + hold)
    private static final int MIN_QUIET_TICKS = 156;
    private static final int QUIET_TICK_SPAN = 61; // 156..216 ticks (~7.0-10.0s silent pause after fade)
    private static final float FADE_IN_STEP = 1.0F / 14.0F;
    private static final float FADE_OUT_STEP = 1.0F / 16.0F;

    private boolean molten = true;
    private Vec3 position;
    private float fillRatio = 1.0F;
    private int tankCount = 1;
    private int ageTicks = 0;
    private float baseVolume;
    private float envelope;
    private boolean phaseActive;
    private int phaseTicksRemaining;
    private int drainFadeTicks = 4;
    private float fadeOutStep = VOLUME / 4.0F;
    private boolean emitterAnchored = false;

    FoundryTankLoopSoundInstance(Vec3 position) {
        super(ModSounds.FOUNDRY_TANK_LOOP.get(), SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        moveTo(position);
        baseVolume = VOLUME;
        volume = VOLUME;
        pitch = 1.0F;
        envelope = 1.0F;
        phaseActive = true;
        phaseTicksRemaining = 65;
        looping = true;
        delay = 0;
        relative = false;
        attenuation = SoundInstance.Attenuation.LINEAR;
    }

    FoundryTankLoopSoundInstance(Vec3 position, float fillRatio, int tankCount) {
        this(position);
        updateFill(fillRatio, tankCount);
        baseVolume = targetVolume();
        pitch = targetPitch();
        envelope = 0.0F;
        volume = 0.0F;
        phaseActive = true;
        phaseTicksRemaining = nextActiveTicks();
    }

    private int nextActiveTicks() {
        return MIN_ACTIVE_TICKS + this.random.nextInt(ACTIVE_TICK_SPAN);
    }

    private int nextQuietTicks() {
        return MIN_QUIET_TICKS + this.random.nextInt(QUIET_TICK_SPAN);
    }

    Vec3 position() { return position; }

    void updateFill(float fillRatio, int tankCount) {
        this.fillRatio = Mth.clamp(fillRatio, 0.0F, 1.0F);
        this.tankCount = Math.max(1, tankCount);
    }

    float targetVolume() {
        float sizeFactor = Mth.clamp((tankCount - 1) / 15.0F, 0.0F, 1.0F);
        return 0.14F + 0.18F * fillRatio + 0.06F * sizeFactor;
    }

    float targetPitch() {
        float sizeFactor = Mth.clamp((tankCount - 1) / 15.0F, 0.0F, 1.0F);
        return 1.05F - 0.14F * fillRatio - 0.04F * sizeFactor;
    }

    void setMolten(boolean molten) {
        if (this.molten && !molten) {
            this.drainFadeTicks = 4;
            this.fadeOutStep = this.volume / 4.0F;
        }
        this.molten = molten;
    }

    void moveTo(Vec3 position) {
        this.position = position;
        if (!emitterAnchored) {
            x = position.x;
            y = position.y;
            z = position.z;
        }
    }

    /** Glides the active emitter to the nearest molten Tank surface without multi-tank layering. */
    void updateEmitterPosition(Vec3 target) {
        if (!emitterAnchored) {
            x = target.x;
            y = target.y;
            z = target.z;
            emitterAnchored = true;
            return;
        }
        double dx = target.x - x;
        double dy = target.y - y;
        double dz = target.z - z;
        if (dx * dx + dy * dy + dz * dz > 36.0D) {
            x = target.x;
            y = target.y;
            z = target.z;
            return;
        }
        x += dx * 0.35D;
        y += dy * 0.35D;
        z += dz * 0.35D;
    }
    void cancel() { stop(); }
    @Override public boolean canStartSilent() { return true; }
    @Override public void tick() {
        if (molten) {
            ageTicks++;
            float volWave = (float) (Math.sin(ageTicks * 0.040D) * 0.005D);
            float pitchWave = (float) (Math.sin(ageTicks * 0.055D) * 0.003D);
            float desiredVol = Mth.clamp(targetVolume() + volWave, 0.05F, 0.60F);
            float desiredPitch = Mth.clamp(targetPitch() + pitchWave, 0.65F, 1.35F);
            baseVolume += (desiredVol - baseVolume) * 0.05F;
            pitch += (desiredPitch - pitch) * 0.04F;

            phaseTicksRemaining--;
            if (phaseTicksRemaining <= 0) {
                phaseActive = !phaseActive;
                phaseTicksRemaining = phaseActive ? nextActiveTicks() : nextQuietTicks();
            }
            envelope = phaseActive
                    ? Math.min(1.0F, envelope + FADE_IN_STEP)
                    : Math.max(0.0F, envelope - FADE_OUT_STEP);
            float gain = envelope * envelope * (3.0F - 2.0F * envelope);
            volume = baseVolume * gain;
            return;
        }
        volume = Math.max(0.0F, volume - fadeOutStep);
        drainFadeTicks--;
        if (drainFadeTicks <= 0) stop();
    }
}
