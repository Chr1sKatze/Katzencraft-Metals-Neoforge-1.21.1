package net.chriskatze.katzencraftmetals.block.entity;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryControllerBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryTankBlock;
import net.chriskatze.katzencraftmetals.network.ModNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.storage.DimensionDataStorage;
import net.minecraft.world.phys.AABB;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.conditions.ICondition;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** Regression checks for Phase H core correctness, conservation, and data-integrity fixes. */
public final class FoundryIntegrityChecks {

    private static final ResourceLocation IRON = ResourceLocation.withDefaultNamespace("iron");

    private FoundryIntegrityChecks() {
    }

    private static void check(boolean ok, String message) {
        if (!ok) {
            throw new AssertionError(message);
        }
    }

    private static final class RecipeManagerAccess extends RecipeManager {
        RecipeManagerAccess() {
            super(RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
            injectContext(ICondition.IContext.EMPTY, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
        }

        void load(Map<ResourceLocation, JsonElement> recipes, ResourceManager resources) {
            apply(recipes, resources, InactiveProfiler.INSTANCE);
        }
    }

    private static final class AlloyWorld extends ServerLevel {
        Map<BlockPos, BlockState> blocks;
        Map<BlockPos, BlockEntity> entities;
        DimensionDataStorage data;
        RecipeManager recipes;
        long time;
        boolean queriedEntities;

        private AlloyWorld() {
            super(null, null, null, null, null, null, null, false, 0, List.of(), false, null);
        }

        @Override public RecipeManager getRecipeManager() { return recipes; }
        @Override public long getGameTime() { return time; }
        @Override public boolean hasChunkAt(BlockPos pos) { return true; }
        @Override public BlockState getBlockState(BlockPos p) { return blocks.getOrDefault(p, Blocks.AIR.defaultBlockState()); }
        @Override public BlockEntity getBlockEntity(BlockPos p) { return entities.get(p); }
        @Override public DimensionDataStorage getDataStorage() { return data; }
        @Override public boolean setBlock(BlockPos p, BlockState state, int flags, int depth) { blocks.put(p.immutable(), state); return true; }
        @Override public void sendBlockUpdated(BlockPos p, BlockState a, BlockState b, int flags) {}
        @Override public void blockEntityChanged(BlockPos p) {}
        @Override public <T extends Entity> List<T> getEntitiesOfClass(Class<T> clazz, AABB box, Predicate<? super T> filter) {
            if (clazz == ItemEntity.class) queriedEntities = true;
            return List.of();
        }
    }

    private static AlloyWorld alloyWorld(HolderLookup.Provider lookup, RecipeManager recipes) throws Exception {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var u = (sun.misc.Unsafe) f.get(null);
        var w = (AlloyWorld) u.allocateInstance(AlloyWorld.class);
        var random = Level.class.getDeclaredField("random");
        random.setAccessible(true);
        random.set(w, RandomSource.create(7));
        w.blocks = new HashMap<>();
        w.entities = new HashMap<>();
        w.recipes = recipes;
        w.time = 16;
        var temp = Files.createTempDirectory(Path.of(System.getProperty("katzencraft.equipment.root"), "build"), "foundry-integrity-");
        w.data = new DimensionDataStorage(temp.toFile(), null, lookup);
        return w;
    }

    public static void run(HolderLookup.Provider lookup) throws Exception {
        checkBasinAndTableHopperSafety(lookup);
        checkSameTickTankAddRemoveSafety(lookup);
        checkTankPistonImmovability();
        checkPausedAlloyFuelBurnDown(lookup);
        checkIncumbentVesselContinuity(lookup);
        checkLockedHopperIntakeGuard(lookup);
        checkOverCapacityLoadNormalization(lookup);
        checkFaucetRotationAndMirror();
        checkDedicatedServerNetworkRegistration();
        checkGeneratedLangAndLoot();
        System.out.println("PASS: Phase H Foundry integrity checks (Basin/Table IItemHandler & rollback, same-tick dismantling, piston immobility, paused alloy burn-down, incumbent continuity, locked-hopper guard, load normalization, faucet rotate/mirror, ModNetworking dist, STEEL_HOE/STEEL_DOOR).");
    }

    private static void checkBasinAndTableHopperSafety(HolderLookup.Provider lookup) throws Exception {
        var w = FoundryDismantlingChecks.world(lookup);
        var basinPos = new BlockPos(0, 10, 0);
        var basinState = ModBlocks.FOUNDRY_BASIN.get().defaultBlockState();
        var basin = new FoundryBasinBlockEntity(basinPos, basinState);
        basin.setLevel(w);
        w.blocks.put(basinPos, basinState);
        w.entities.put(basinPos, basin);

        var tablePos = new BlockPos(2, 10, 0);
        var tableState = ModBlocks.FOUNDRY_TABLE.get().defaultBlockState();
        var table = new FoundryTableBlockEntity(tablePos, tableState);
        table.setLevel(w);
        w.blocks.put(tablePos, tableState);
        w.entities.put(tablePos, table);

        for (var container : List.of(basin, table)) {
            int required = container.getRequiredMoltenAmount();
            check(container.insert(IRON, required) == required, "Insert full molten amount");
            for (int i = 0; i < container.getCoolingDuration(); i++) {
                FoundryBasinBlockEntity.serverTick(w, container.getBlockPos(), container.getBlockState(), container);
            }
            check(container.isCooled() && !container.getResultCopy().isEmpty(), "Container finished cooling");

            // 1. NeoForge IItemHandler simulation must NOT clear cooled result.
            var capSub = FoundryCapabilities.class.getAnnotation(EventBusSubscriber.class);
            check(capSub != null && capSub.bus() == EventBusSubscriber.Bus.MOD, "FoundryCapabilities subscribes to MOD bus");
            var capMethod = FoundryCapabilities.class.getDeclaredMethod("registerCapabilities", RegisterCapabilitiesEvent.class);
            check(capMethod.isAnnotationPresent(SubscribeEvent.class), "FoundryCapabilities.registerCapabilities has @SubscribeEvent");
            var registered = Capabilities.ItemHandler.BLOCK.getCapability(w, container.getBlockPos(), container.getBlockState(), container, Direction.DOWN);
            var handler = registered != null ? registered : FoundryCapabilities.itemHandler(container);
            ItemStack simulated = handler.extractItem(0, 1, true);
            check(!simulated.isEmpty() && container.isCooled() && !container.getResultCopy().isEmpty(), "Simulated extraction preserves cooled cast");
            ItemStack rejectedInsert = handler.insertItem(0, new ItemStack(Items.DIRT), false);
            check(rejectedInsert.getCount() == 1 && rejectedInsert.is(Items.DIRT), "IItemHandler rejects item insertion");

            // 2. Vanilla Container full-hopper same-tick rollback must restore cooled result.
            ItemStack expected = container.getResultCopy();
            ItemStack removed = container.removeItem(0, 1);
            check(ItemStack.isSameItemSameComponents(removed, expected) && container.isEmpty(), "removeItem yields result and clears temporarily");
            container.setItem(0, removed);
            check(container.isCooled() && container.getMoltenAmount() == required && ItemStack.isSameItemSameComponents(container.getResultCopy(), expected),
                    "Same-tick setItem rollback restores cooled cast for full hopper");

            // 3. Real extraction clears cleanly, and arbitrary setItem afterwards stays rejected.
            ItemStack actual = handler.extractItem(0, 1, false);
            check(ItemStack.isSameItemSameComponents(actual, expected) && container.isEmpty() && !container.isCooled(), "Real extraction yields and clears");
            container.setItem(0, new ItemStack(Items.IRON_INGOT));
            check(container.isEmpty(), "Arbitrary setItem after clear remains rejected");
        }
    }

    private static void checkSameTickTankAddRemoveSafety(HolderLookup.Provider lookup) throws Exception {
        var w = FoundryDismantlingChecks.world(lookup);
        var p0 = BlockPos.ZERO;
        var p1 = p0.east();
        FoundryDismantlingChecks.tanks(w, Set.of(p0));
        var c = FoundryDismantlingChecks.controller(w);
        check(c.getOwnedTankNetwork().insert(IRON, 12) == 12, "Insert 12 iron into p0");

        // Place p1 connected to p0 without ticking the Controller yet.
        var p0State = w.getBlockState(p0);
        var p1State = ModBlocks.FOUNDRY_TANK.get().defaultBlockState().setValue(FoundryTankBlock.WEST, true);
        w.blocks.put(p1, p1State);
        w.blocks.put(p0, p0State.updateShape(Direction.EAST, p1State, w, p0, p1));
        FoundryTankNetwork.handleTankPlaced(w, p1, p0);

        // Immediately break p1 on the same tick before Controller resolves.
        w.destroyBlock(p1, true, null, 512);
        check(FoundryDetachedVessels.get(w).snapshots().isEmpty(), "No phantom overlapping escrow created on same-tick add+remove");
        check(c.getOwnedTankNetwork() != null && c.getOwnedTankNetwork().getTankPositions().equals(Set.of(p0))
                && c.getOwnedTankNetwork().getMoltenAmount(IRON) == 12, "Controller retains 12 iron in p0");

        // Breaking Controller and reconnecting must not throw IllegalStateException.
        w.destroyBlock(c.getBlockPos(), true, null, 512);
        check(FoundryDetachedVessels.get(w).snapshots().size() == 1, "Controller removal detaches cleanly");
        var replacement = FoundryDismantlingChecks.controller(w);
        check(replacement.getOwnedTankNetwork().getMoltenAmount(IRON) == 12, "Replacement claims detached vessel cleanly");
    }

    private static void checkTankPistonImmovability() {
        check(ModBlocks.FOUNDRY_TANK.get().defaultBlockState().getPistonPushReaction() == PushReaction.BLOCK,
                "FoundryTankBlock must reject piston pushing");
    }

    private static void checkPausedAlloyFuelBurnDown(HolderLookup.Provider lookup) throws Exception {
        var repository = ServerPacksSource.createVanillaTrustedRepository();
        repository.reload();
        repository.setSelected(List.of("vanilla", "mod_data"));
        RecipeManagerAccess recipes = new RecipeManagerAccess();
        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, repository.openAllSelected())) {
            var all = new LinkedHashMap<ResourceLocation, JsonElement>();
            SimpleJsonResourceReloadListener.scanDirectory(resources, "recipe", new Gson(), all);
            var alloyId = ResourceLocation.parse("katzencraftmetals:foundry_alloy/steel");
            check(all.containsKey(alloyId), "Steel alloy recipe JSON exists");
            recipes.load(Map.of(alloyId, all.get(alloyId)), resources);
        }

        var w = alloyWorld(lookup, recipes);
        var tankPos = BlockPos.ZERO;
        w.blocks.put(tankPos, ModBlocks.FOUNDRY_TANK.get().defaultBlockState());
        var controllerPos = tankPos.west();
        var controllerState = ModBlocks.FOUNDRY_CONTROLLER.get().defaultBlockState().setValue(FoundryControllerBlock.FACING, Direction.WEST);
        var controller = new FoundryControllerBlockEntity(controllerPos, controllerState);
        controller.setLevel(w);
        w.blocks.put(controllerPos, controllerState);
        w.entities.put(controllerPos, controller);
        check(controller.ensureTankNetwork(), "Controller attaches tank in AlloyWorld");
        check(controller.getOwnedTankNetwork().insert(IRON, 6) == 6, "Insert 6 iron for steel alloy");
        controller.getMetalDiscoveryForPersistence().discoverCurrentTankMetals();

        // Give 1 coal, start 1-batch steel alloy, run 1 tick to ignite (burnTimeRemaining = 800).
        controller.getFuelInventory().setItem(0, new ItemStack(Items.COAL, 1));
        check(controller.startAlloy(0, 1), "Start steel alloy batch");
        FoundryControllerBlockEntity.serverTick(w, controllerPos, controllerState, controller);
        check(controller.getBurnTimeRemaining() == 800 && controller.getFuelInventory().getItem(0).isEmpty(), "First alloy tick ignites coal");

        // Drain the iron so the alloy job pauses on missing ingredients, then tick 10 times.
        check(controller.getOwnedTankNetwork().extract(IRON, 6) == 6, "Drain iron to pause alloy job");
        for (int i = 0; i < 10; i++) {
            FoundryControllerBlockEntity.serverTick(w, controllerPos, controllerState, controller);
        }
        check(controller.getBurnTimeRemaining() == 790, "Paused alloy job continues ticking down existing burn time");

        // Drain remaining burn time down to 0 and put another coal in fuel slot: paused alloy must NOT ignite spare coal.
        controller.getFuelInventory().setItem(0, new ItemStack(Items.COAL, 1));
        for (int i = 0; i < 790; i++) {
            FoundryControllerBlockEntity.serverTick(w, controllerPos, controllerState, controller);
        }
        check(controller.getBurnTimeRemaining() == 0 && controller.getFuelInventory().getItem(0).getCount() == 1,
                "Paused alloy job does not consume fresh coal after burn exhausts");
    }

    private static void checkIncumbentVesselContinuity(HolderLookup.Provider lookup) throws Exception {
        var w = FoundryDismantlingChecks.world(lookup);
        var westTank = new BlockPos(-1, 0, 0);
        var controllerPos = new BlockPos(0, 0, 0);
        var eastTank1 = new BlockPos(1, 0, 0);
        var eastTank2 = new BlockPos(2, 0, 0);

        FoundryDismantlingChecks.tanks(w, Set.of(westTank));
        var controllerState = ModBlocks.FOUNDRY_CONTROLLER.get().defaultBlockState().setValue(FoundryControllerBlock.FACING, Direction.NORTH);
        var controller = new FoundryDismantlingChecks.Controller(controllerPos);
        controller.setBlockState(controllerState);
        controller.setLevel(w);
        w.blocks.put(controllerPos, controllerState);
        w.entities.put(controllerPos, controller);
        check(controller.ensureTankNetwork() && controller.getOwnedTankNetwork().getTankPositions().equals(Set.of(westTank)),
                "Controller initially owns 1-tank West vessel");
        controller.getOwnedTankNetwork().insert(IRON, 12);

        // Place a larger independent 2-tank vessel on the Controller's East side.
        FoundryDismantlingChecks.tanks(w, Set.of(eastTank1, eastTank2));
        controller.markTankStructureDirty();
        check(controller.ensureTankNetwork() && controller.getOwnedTankNetwork().getTankPositions().equals(Set.of(westTank)),
                "Incumbent Controller retains its 1-tank West vessel over larger adjacent East vessel");
        check(controller.getOwnedTankNetwork().getMoltenAmount(IRON) == 12 && FoundryDetachedVessels.get(w).snapshots().isEmpty(),
                "Incumbent metal stays active without detaching");
    }

    private static void checkLockedHopperIntakeGuard(HolderLookup.Provider lookup) throws Exception {
        var w = alloyWorld(lookup, new RecipeManagerAccess());
        var tankPos = BlockPos.ZERO;
        var openTank = ModBlocks.FOUNDRY_TANK.get().defaultBlockState().setValue(FoundryTankBlock.HATCH_OPEN, true);
        w.blocks.put(tankPos, openTank);
        var controllerPos = tankPos.west();
        var controllerState = ModBlocks.FOUNDRY_CONTROLLER.get().defaultBlockState().setValue(FoundryControllerBlock.FACING, Direction.WEST);
        var controller = new FoundryControllerBlockEntity(controllerPos, controllerState);
        controller.setLevel(w);
        w.blocks.put(controllerPos, controllerState);
        w.entities.put(controllerPos, controller);
        check(controller.ensureTankNetwork(), "Controller attaches tank");

        // Disabled Hopper above an open hatch must NOT fall through to loose-item suction.
        var hopperPos = tankPos.above();
        var disabledHopper = Blocks.HOPPER.defaultBlockState()
                .setValue(HopperBlock.FACING, Direction.DOWN)
                .setValue(HopperBlock.ENABLED, false);
        var hopperBe = new HopperBlockEntity(hopperPos, disabledHopper);
        w.blocks.put(hopperPos, disabledHopper);
        w.entities.put(hopperPos, hopperBe);
        w.queriedEntities = false;
        FoundryTankIntakeHatch.processOpenHatches(controller);
        check(!w.queriedEntities, "Redstone-locked Hopper above hatch does not fall through to loose-item suction");

        // Solid obstruction above open hatch must also be skipped without querying entities.
        w.entities.remove(hopperPos);
        w.blocks.put(hopperPos, Blocks.STONE.defaultBlockState());
        w.queriedEntities = false;
        FoundryTankIntakeHatch.processOpenHatches(controller);
        check(!w.queriedEntities, "Solid obstruction above hatch skips intake safely");
    }

    private static void checkOverCapacityLoadNormalization(HolderLookup.Provider lookup) {
        var controller = new FoundryControllerBlockEntity(BlockPos.ZERO, ModBlocks.FOUNDRY_CONTROLLER.get().defaultBlockState());
        var storageTag = new CompoundTag();
        var contents = new CompoundTag();
        contents.putInt(IRON.toString(), 500);
        storageTag.put("Contents", contents);
        storageTag.putLongArray("TankPositions", new long[]{BlockPos.ZERO.asLong()});
        var root = new CompoundTag();
        root.put("ControllerTankStorage", storageTag);

        controller.getTankStorageForPersistence().load(root);
        var snapshot = controller.getTankStorageForPersistence().snapshot();
        check(snapshot.contents().getOrDefault(IRON, 0) == FoundryTankNetwork.TANK_CAPACITY,
                "Over-capacity loaded storage normalizes to tank capacity without throwing in snapshot()");
    }

    private static void checkFaucetRotationAndMirror() {
        var north = ModBlocks.FOUNDRY_FAUCET.get().defaultBlockState().setValue(FoundryFaucetBlock.FACING, Direction.NORTH);
        check(north.rotate(Rotation.CLOCKWISE_90).getValue(FoundryFaucetBlock.FACING) == Direction.EAST,
                "Horizontal Faucet rotates FACING");
        check(north.mirror(Mirror.LEFT_RIGHT).getValue(FoundryFaucetBlock.FACING) == Direction.SOUTH,
                "Horizontal Faucet mirrors FACING (LEFT_RIGHT flips N/S)");
        check(north.rotate(Rotation.CLOCKWISE_90).mirror(Mirror.FRONT_BACK).getValue(FoundryFaucetBlock.FACING) == Direction.WEST,
                "Horizontal Faucet mirrors FACING (FRONT_BACK flips E/W)");

        var down = ModBlocks.FOUNDRY_FAUCET.get().defaultBlockState()
                .setValue(FoundryFaucetBlock.FACING, Direction.DOWN)
                .setValue(FoundryFaucetBlock.DOWN_ROTATION, Direction.NORTH);
        check(down.rotate(Rotation.CLOCKWISE_90).getValue(FoundryFaucetBlock.DOWN_ROTATION) == Direction.EAST,
                "Downward Faucet rotates DOWN_ROTATION");
    }

    private static void checkDedicatedServerNetworkRegistration() {
        var sub = ModNetworking.class.getAnnotation(EventBusSubscriber.class);
        check(sub != null, "ModNetworking annotated with @EventBusSubscriber");
        var dists = Arrays.asList(sub.value());
        check(dists.contains(Dist.CLIENT) && dists.contains(Dist.DEDICATED_SERVER),
                "ModNetworking must register on both CLIENT and DEDICATED_SERVER");
    }

    private static void checkGeneratedLangAndLoot() throws Exception {
        var root = Path.of(System.getProperty("katzencraft.equipment.root"), "src/generated/resources");
        var langJson = JsonParser.parseString(Files.readString(root.resolve("assets/katzencraftmetals/lang/en_us.json"))).getAsJsonObject();
        check("Steel Hoe".equals(langJson.get("item.katzencraftmetals.steel_hoe").getAsString()),
                "STEEL_HOE translation must be 'Steel Hoe'");

        var doorLootText = Files.readString(root.resolve("data/katzencraftmetals/loot_table/blocks/steel_door.json"));
        check(doorLootText.contains("\"half\": \"lower\""),
                "steel_door loot table must require half=lower via createDoorTable");
    }
}
