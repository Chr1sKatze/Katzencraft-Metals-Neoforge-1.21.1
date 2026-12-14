package net.chriskatze.katzencraftmetals.client.sound;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.custom.FoundryControllerBlock;
import net.chriskatze.katzencraftmetals.block.entity.FoundryControllerBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.SoundEngineLoadEvent;
import net.neoforged.neoforge.event.level.LevelEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Detects actual Foundry melting transitions from the synced Controller LIT
 * blockstate and owns the client-side positional sound sequence.
 *
 * No extra network packet is needed: LIT already means "actually melting".
 */
@EventBusSubscriber(
        modid = KatzencraftMetalsMod.MODID,
        value = Dist.CLIENT
)
public final class FoundryControllerSoundManager {

    /*
     * Two chunks in every direction is comfortably beyond the normal audible
     * distance of these mono block sounds while avoiding a full-world scan.
     */
    private static final int CHUNK_SCAN_RADIUS =
            2;

    /*
     * Startup is ~3.2 s (64 ticks). Start the loop a little early and let its
     * own fade-in overlap the end of startup.
     */
    private static final int LOOP_DELAY_TICKS =
            52;

    private static final Map<BlockPos, Boolean>
            LAST_MELTING_STATE =
            new HashMap<>();

    private static final Map<
            BlockPos,
            FoundryControllerLoopSoundInstance
            >
            ACTIVE_LOOPS =
            new HashMap<>();

    private static final Set<FoundryControllerStartupSoundInstance>
            ACTIVE_STARTUPS =
            new HashSet<>();

    private static ClientLevel trackedLevel;

    private FoundryControllerSoundManager() {
    }

    @SubscribeEvent
    public static void onClientTick(
            ClientTickEvent.Post event
    ) {
        Minecraft minecraft =
                Minecraft.getInstance();

        ClientLevel level =
                minecraft.level;

        if (
                level == null
                        || minecraft.player == null
        ) {
            clearForNoLevel();
            return;
        }

        if (trackedLevel != level) {
            clearForNoLevel();
            trackedLevel = level;
        }

        if (minecraft.isPaused()) {
            return;
        }

        ACTIVE_STARTUPS.removeIf(FoundryControllerStartupSoundInstance::isStopped);

        if (
                minecraft.options.getSoundSourceVolume(SoundSource.MASTER) <= 0
                        || minecraft.options.getSoundSourceVolume(SoundSource.BLOCKS) <= 0
        ) {
            clearForNoLevel();
            return;
        }

        ACTIVE_LOOPS.entrySet()
                .removeIf(
                        entry ->
                                entry.getValue()
                                        .isStopped()
                );

        Set<BlockPos> observedControllers = new HashSet<>();
        BlockPos playerPos =
                minecraft.player.blockPosition();

        int playerChunkX =
                playerPos.getX() >> 4;

        int playerChunkZ =
                playerPos.getZ() >> 4;

        for (
                int chunkX =
                        playerChunkX - CHUNK_SCAN_RADIUS;
                chunkX <=
                        playerChunkX + CHUNK_SCAN_RADIUS;
                chunkX++
        ) {
            for (
                    int chunkZ =
                            playerChunkZ - CHUNK_SCAN_RADIUS;
                    chunkZ <=
                            playerChunkZ + CHUNK_SCAN_RADIUS;
                    chunkZ++
            ) {
                LevelChunk chunk =
                        level.getChunkSource()
                                .getChunk(
                                        chunkX,
                                        chunkZ,
                                        ChunkStatus.FULL,
                                        false
                                );

                if (chunk == null) {
                    continue;
                }

                for (
                        BlockEntity blockEntity
                        : chunk.getBlockEntities()
                                .values()
                ) {
                    if (
                            blockEntity
                                    instanceof FoundryControllerBlockEntity controller
                    ) {
                        BlockPos controllerPos = controller.getBlockPos().immutable();
                        observedControllers.add(controllerPos);
                        inspectController(
                                minecraft,
                                level,
                                controllerPos,
                                controller
                        );
                    }
                }
            }
        }

        LAST_MELTING_STATE.keySet().retainAll(observedControllers);
    }

    private static void inspectController(
            Minecraft minecraft,
            ClientLevel level,
            BlockPos pos,
            FoundryControllerBlockEntity controller
    ) {
        BlockPos key =
                pos.immutable();

        BlockState state =
                level.getBlockState(
                        key
                );

        boolean melting =
                state.hasProperty(
                        FoundryControllerBlock.LIT
                )
                        && state.getValue(
                        FoundryControllerBlock.LIT
                );

        Boolean previous =
                LAST_MELTING_STATE.put(
                        key,
                        melting
                );

        if (!melting) {
            return;
        }

        boolean alloying = controller.isActivelyAlloying();

        FoundryControllerLoopSoundInstance
                existingLoop =
                ACTIVE_LOOPS.get(
                        key
                );
        if (existingLoop != null) {
            existingLoop.setAlloying(alloying);
        }

        /*
         * The Controller was already melting when it first entered our scan
         * range (for example when the player walks toward it or joins the
         * world). In that case we should hear the established furnace loop,
         * not pretend a fresh ignition just happened.
         */
        if (previous == null) {
            if (
                    existingLoop == null
                            || existingLoop.isStopped()
            ) {
                startLoopNow(
                        minecraft,
                        level,
                        key,
                        alloying
                );
            }
            return;
        }

        /*
         * Real false -> true transition: actual melting has just started.
         */
        if (!previous) {
            startMeltingSequence(
                    minecraft,
                    level,
                    key,
                    alloying
            );
            return;
        }

        /*
         * Stable active furnace. This also recovers the loop after a chunk was
         * unloaded/reloaded while the same Controller remained LIT.
         */
        if (
                existingLoop == null
                        || existingLoop.isStopped()
        ) {
            startLoopNow(
                    minecraft,
                    level,
                    key,
                    alloying
            );
        }
    }

    private static void startMeltingSequence(
            Minecraft minecraft,
            ClientLevel level,
            BlockPos pos,
            boolean alloying
    ) {
        SoundManager soundManager =
                minecraft.getSoundManager();

        FoundryControllerStartupSoundInstance startup =
                new FoundryControllerStartupSoundInstance(
                        level,
                        pos
                );
        ACTIVE_STARTUPS.add(startup);
        soundManager.play(startup);

        FoundryControllerLoopSoundInstance
                existingLoop =
                ACTIVE_LOOPS.get(
                        pos
                );

        /*
         * If the furnace only paused for less than its fade-out time, keep the
         * existing loop alive. Its own tick() will smoothly rise again while
         * the startup sound plays.
         */
        if (
                existingLoop != null
                        && !existingLoop.isStopped()
        ) {
            existingLoop.setAlloying(alloying);
            return;
        }

        FoundryControllerLoopSoundInstance loop =
                new FoundryControllerLoopSoundInstance(
                        level,
                        pos
                );
        loop.setAlloying(alloying);

        ACTIVE_LOOPS.put(
                pos,
                loop
        );

        soundManager.playDelayed(
                loop,
                LOOP_DELAY_TICKS
        );
    }

    private static void startLoopNow(
            Minecraft minecraft,
            ClientLevel level,
            BlockPos pos,
            boolean alloying
    ) {
        FoundryControllerLoopSoundInstance loop =
                new FoundryControllerLoopSoundInstance(
                        level,
                        pos
                );
        loop.setAlloying(alloying);

        ACTIVE_LOOPS.put(
                pos,
                loop
        );

        minecraft.getSoundManager()
                .play(
                        loop
                );
    }

    private static void clearForNoLevel() {
        if (!ACTIVE_LOOPS.isEmpty() || !ACTIVE_STARTUPS.isEmpty()) {
            SoundManager soundManager = Minecraft.getInstance().getSoundManager();
            ACTIVE_LOOPS.values().forEach(soundManager::stop);
            ACTIVE_STARTUPS.forEach(soundManager::stop);
        }

        LAST_MELTING_STATE.clear();
        ACTIVE_LOOPS.clear();
        ACTIVE_STARTUPS.clear();
        trackedLevel = null;
    }

    @SubscribeEvent
    public static void logout(ClientPlayerNetworkEvent.LoggingOut event) {
        clearForNoLevel();
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel().isClientSide()) {
            clearForNoLevel();
        }
    }

    @EventBusSubscriber(modid = KatzencraftMetalsMod.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
    public static final class Reload {
        private Reload() {
        }

        @SubscribeEvent
        public static void loaded(SoundEngineLoadEvent event) {
            Minecraft.getInstance().execute(FoundryControllerSoundManager::clearForNoLevel);
        }
    }
}
