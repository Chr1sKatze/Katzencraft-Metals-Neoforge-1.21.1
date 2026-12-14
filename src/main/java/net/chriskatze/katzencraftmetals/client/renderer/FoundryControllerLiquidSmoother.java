package net.chriskatze.katzencraftmetals.client.renderer;

import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.DRAIN_ANIMATION_TICKS;
import static net.chriskatze.katzencraftmetals.client.renderer.FoundryTankRenderConstants.RISE_ANIMATION_TICKS;

/**
 * Client-only smoothing for one Controller-owned molten column.
 *
 * Targets come directly from the Controller's synchronized storage. No Tank
 * lookup, structure scan, or storage aggregation occurs here.
 */
final class FoundryControllerLiquidSmoother {

    private final Map<Object, State> states =
            new WeakHashMap<>();

    Map<ResourceLocation, Float> getDisplayedAmounts(Object identity, Level level,
            Map<ResourceLocation, Integer> targetAmounts, int capacity, float partialTick) {
        if (level == null) return Map.of();
        double renderTime = level.getGameTime() + partialTick;
        List<MoltenMetalDefinition> ordered = ModMoltenMetals.heaviestFirst();

        State state = states.get(identity);
        if (state == null || state.ordered != ordered) {
            state = new State(ordered, targetAmounts, renderTime);
            states.put(identity, state);
        }

        return state.updateAndGet(targetAmounts, capacity, renderTime);
    }

    private static final class State {

        private final List<MoltenMetalDefinition> ordered;
        private final ResourceLocation[] ids;
        private final float[] starts;
        private final float[] targets;
        private final double[] startTimes;
        private final float[] durations;
        private final float[] sampled;
        private final int[] lastTargets;
        private Map<ResourceLocation, Float> cachedDisplayedAmounts;
        private int lastCapacity = -1;
        private boolean settled;

        private State(
                List<MoltenMetalDefinition> ordered,
                Map<ResourceLocation, Integer> initialAmounts,
                double time
        ) {
            this.ordered = ordered;
            int count = ordered.size();
            this.ids = new ResourceLocation[count];
            this.starts = new float[count];
            this.targets = new float[count];
            this.startTimes = new double[count];
            this.durations = new float[count];
            this.sampled = new float[count];
            this.lastTargets = new int[count];

            float cumulative = 0.0f;
            for (int i = 0; i < count; i++) {
                ResourceLocation id = ordered.get(i).id();
                int raw = Math.max(0, initialAmounts.getOrDefault(id, 0));
                cumulative += raw;
                ids[i] = id;
                lastTargets[i] = raw;
                starts[i] = cumulative;
                targets[i] = cumulative;
                startTimes[i] = time;
                durations[i] = 0.0f;
            }
        }

        private Map<ResourceLocation, Float> updateAndGet(
                Map<ResourceLocation, Integer> targetAmounts,
                int capacity,
                double time
        ) {
            int count = ids.length;
            boolean sameTargets = (capacity == lastCapacity);
            if (sameTargets) {
                for (int i = 0; i < count; i++) {
                    int raw = Math.max(0, targetAmounts.getOrDefault(ids[i], 0));
                    if (raw != lastTargets[i]) {
                        sameTargets = false;
                        break;
                    }
                }
            }

            if (sameTargets && settled && cachedDisplayedAmounts != null) {
                return cachedDisplayedAmounts;
            }

            float cumulative = 0.0f;
            float previous = 0.0f;
            boolean allDone = true;

            for (int i = 0; i < count; i++) {
                int raw = Math.max(0, targetAmounts.getOrDefault(ids[i], 0));
                lastTargets[i] = raw;
                cumulative += raw;

                float current = sample(i, time);
                if (Math.abs(cumulative - targets[i]) > 0.0001f) {
                    float duration = cumulative >= current
                            ? RISE_ANIMATION_TICKS
                            : DRAIN_ANIMATION_TICKS;
                    starts[i] = current;
                    targets[i] = cumulative;
                    startTimes[i] = time;
                    durations[i] = Math.max(1.0f, duration);
                    current = sample(i, time);
                }

                if (durations[i] > 0.0f && time < startTimes[i] + durations[i]) {
                    allDone = false;
                }

                current = Math.max(previous, current);
                sampled[i] = current;
                previous = current;
            }

            Map<ResourceLocation, Float> displayedAmounts = new LinkedHashMap<>();
            float previousBoundary = 0.0f;

            for (int i = 0; i < count; i++) {
                float boundary = Mth.clamp(sampled[i], previousBoundary, capacity);
                float amount = Math.max(0.0f, boundary - previousBoundary);
                if (amount > 0.0001f) {
                    displayedAmounts.put(ids[i], amount);
                }
                previousBoundary = boundary;
            }

            lastCapacity = capacity;
            settled = allDone;
            cachedDisplayedAmounts = Map.copyOf(displayedAmounts);
            return cachedDisplayedAmounts;
        }

        private float sample(int index, double time) {
            float duration = durations[index];
            if (duration <= 0.0f) {
                return targets[index];
            }
            float progress = Mth.clamp(
                    (float) ((time - startTimes[index]) / duration),
                    0.0f,
                    1.0f
            );
            return Mth.lerp(progress, starts[index], targets[index]);
        }
    }
}
