package net.chriskatze.katzencraftmetals.block.entity;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.block.custom.FoundryControllerBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryFaucetBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryTankBlock;
import net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig;
import net.chriskatze.katzencraftmetals.event.HeroOfTheVillageEvents;
import net.chriskatze.katzencraftmetals.event.MobEquipmentEvents;
import net.chriskatze.katzencraftmetals.item.ModArmorMaterials;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.chriskatze.katzencraftmetals.menu.FoundryFaucetOutputMenu;
import net.chriskatze.katzencraftmetals.menu.KatzencraftAnvilMenu;
import net.chriskatze.katzencraftmetals.metal.MetalRecyclingRecipes;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.chriskatze.katzencraftmetals.network.ModNetworking;
import net.chriskatze.katzencraftmetals.recipe.FoundryAlloyIngredient;
import net.chriskatze.katzencraftmetals.recipe.FoundryAlloyRecipe;
import net.chriskatze.katzencraftmetals.recipe.FoundryMeltingRecipe;
import net.chriskatze.katzencraftmetals.recipe.ModRecipes;
import net.chriskatze.katzencraftmetals.repair.CatoRepairConfig;
import net.chriskatze.katzencraftmetals.worldgen.NoiseOreOverrides;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.MultiPackResourceManager;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimpleJsonResourceReloadListener;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.profiling.InactiveProfiler;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Drowned;
import net.minecraft.world.entity.monster.Pillager;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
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
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.function.Supplier;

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
        int blockUpdates;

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
        @Override public void sendBlockUpdated(BlockPos p, BlockState a, BlockState b, int flags) { blockUpdates++; }
        @Override public void blockEntityChanged(BlockPos p) {}
        @Override public RegistryAccess registryAccess() { return RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY); }
        @Override public Supplier<ProfilerFiller> getProfilerSupplier() { return () -> InactiveProfiler.INSTANCE; }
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
        checkSixNuggetVanillaIngotParity(lookup);
        checkRepairConfigCoverage();
        checkHeroOfTheVillageBlocking();
        checkMobEquipmentPreservation(lookup);
        checkPackagingAndDeletedArtifacts();
        checkControllerItemHandler(lookup);
        checkFaucetOutputMenuSyncIds(lookup);
        checkAlloyHardening(lookup);
        checkDetachedOverCapacityLoad(lookup);
        checkPourBudgetDynamicExpansion();
        checkMeltingRecipeTagSafety();
        checkModArmorMaterialsDeferredRegister();
        checkNoiseOreFastPath();
        checkGoldOreMeltingAndRecycling(lookup);
        checkSteelBlockRecipesAndTags();
        checkP2BalanceAndCleanup();
        checkBasinCoolingSyncThrottle(lookup);
        checkP3TexturesAndButtonModels();
        checkP3RendererAndSmoother(lookup);
        System.out.println("PASS: Phase H + P0 + P1 + P2 + P3 verification checks (integrity, P0 parity/config/repair/mobs, P1 capabilities/hardening/bounding, P2 ores/recycling/tags/balance/cooling, P3 lever/button textures+models, cross-block UV bounds, smoother cache, Faucet BER, Controller E-key guard).");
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

    private static void checkSixNuggetVanillaIngotParity(HolderLookup.Provider lookup) throws Exception {
        var repository = ServerPacksSource.createVanillaTrustedRepository();
        repository.reload();
        repository.setSelected(List.of("vanilla", "mod_data"));
        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, repository.openAllSelected())) {
            var allRecipes = new LinkedHashMap<ResourceLocation, JsonElement>();
            SimpleJsonResourceReloadListener.scanDirectory(resources, "recipe", new Gson(), allRecipes);

            var selected = new LinkedHashMap<ResourceLocation, JsonElement>();
            for (String vanillaKey : List.of("iron_nugget", "iron_ingot_from_nuggets", "gold_nugget", "gold_ingot_from_nuggets")) {
                var id = ResourceLocation.withDefaultNamespace(vanillaKey);
                check(allRecipes.containsKey(id), "Required vanilla nugget recipe present: " + id);
                selected.put(id, allRecipes.get(id));
            }
            for (String meltKey : List.of("iron_ingot", "iron_nugget", "gold_ingot", "gold_nugget")) {
                var id = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "foundry_melting/" + meltKey);
                check(allRecipes.containsKey(id), "Foundry melting recipe present: " + id);
                selected.put(id, allRecipes.get(id));
            }

            var manager = new RecipeManagerAccess();
            manager.load(selected, resources);

            verifySixNuggetMetal(lookup, manager, Items.IRON_INGOT, Items.IRON_NUGGET, IRON);
            verifySixNuggetMetal(lookup, manager, Items.GOLD_INGOT, Items.GOLD_NUGGET, ResourceLocation.withDefaultNamespace("gold"));
        }
    }

    private static void verifySixNuggetMetal(HolderLookup.Provider lookup, RecipeManagerAccess manager,
                                             Item ingot, Item nugget, ResourceLocation metalId) {
        var ingotInput = CraftingInput.of(1, 1, List.of(new ItemStack(ingot)));
        var nuggetOut = manager.getRecipeFor(RecipeType.CRAFTING, ingotInput, null).orElseThrow()
                .value().assemble(ingotInput, lookup);
        check(nuggetOut.is(nugget) && nuggetOut.getCount() == 6,
                "One " + ingot + " must craft 6 " + nugget);

        var sixNuggets = CraftingInput.of(3, 2, Collections.nCopies(6, new ItemStack(nugget)));
        var ingotOut = manager.getRecipeFor(RecipeType.CRAFTING, sixNuggets, null).orElseThrow()
                .value().assemble(sixNuggets, lookup);
        check(ingotOut.is(ingot) && ingotOut.getCount() == 1,
                "Six " + nugget + " (3x2) must craft 1 " + ingot);

        var nineNuggets = CraftingInput.of(3, 3, Collections.nCopies(9, new ItemStack(nugget)));
        check(manager.getRecipeFor(RecipeType.CRAFTING, nineNuggets, null).isEmpty(),
                "Nine " + nugget + " (3x3) must not match old vanilla ingot recipe");

        var meltIngotInput = new SingleRecipeInput(new ItemStack(ingot));
        var meltIngotRecipe = manager.getRecipeFor(ModRecipes.FOUNDRY_MELTING_TYPE.get(), meltIngotInput, null).orElseThrow().value();
        var resolvedIngot = FoundryMeltingRecipes.resolve(List.of(meltIngotRecipe), meltIngotInput.item()).orElseThrow();

        var meltNuggetInput = new SingleRecipeInput(new ItemStack(nugget));
        var meltNuggetRecipe = manager.getRecipeFor(ModRecipes.FOUNDRY_MELTING_TYPE.get(), meltNuggetInput, null).orElseThrow().value();
        var resolvedNugget = FoundryMeltingRecipes.resolve(List.of(meltNuggetRecipe), meltNuggetInput.item()).orElseThrow();

        check(resolvedIngot.moltenMetal().equals(metalId) && resolvedIngot.moltenAmount() == 6,
                "Ingot melts to 6 units for " + metalId);
        check(resolvedNugget.moltenMetal().equals(metalId) && resolvedNugget.moltenAmount() == 1,
                "Nugget melts to 1 unit for " + metalId);
        check(resolvedNugget.moltenAmount() * 6 == resolvedIngot.moltenAmount(),
                "Zero nugget/ingot Foundry conservation delta for " + metalId);
    }

    private static void checkRepairConfigCoverage() throws Exception {
        Map<Item, Item> expectedMaterials = new LinkedHashMap<>();
        expectedMaterials.put(ModItems.COPPER_PICKAXE.get(), Items.COPPER_INGOT);
        expectedMaterials.put(Items.IRON_PICKAXE, Items.IRON_INGOT);
        expectedMaterials.put(ModItems.STEEL_PICKAXE.get(), ModItems.STEEL_INGOT.get());
        expectedMaterials.put(ModItems.STEEL_CHESTPLATE.get(), ModItems.STEEL_INGOT.get());
        expectedMaterials.put(ModItems.MYTHRIL_CHESTPLATE.get(), ModItems.MYTHRIL_INGOT.get());
        expectedMaterials.put(ModItems.MYTHRIL_SWORD.get(), ModItems.MYTHRIL_INGOT.get());
        expectedMaterials.put(Items.DIAMOND_HELMET, Items.DIAMOND);
        expectedMaterials.put(Items.NETHERITE_SWORD, Items.NETHERITE_INGOT);
        expectedMaterials.put(Items.GOLDEN_SWORD, Items.GOLD_INGOT);
        expectedMaterials.put(Items.STONE_PICKAXE, Items.COBBLESTONE);
        expectedMaterials.put(Items.WOODEN_AXE, Items.OAK_PLANKS);
        expectedMaterials.put(Items.LEATHER_BOOTS, Items.LEATHER);
        expectedMaterials.put(Items.CHAINMAIL_CHESTPLATE, Items.IRON_INGOT);
        expectedMaterials.put(Items.TURTLE_HELMET, Items.TURTLE_SCUTE);
        expectedMaterials.put(Items.ELYTRA, Items.PHANTOM_MEMBRANE);
        expectedMaterials.put(Items.SHIELD, Items.IRON_INGOT);
        expectedMaterials.put(Items.MACE, Items.BREEZE_ROD);

        for (var entry : expectedMaterials.entrySet()) {
            var repair = CatoRepairConfig.get(entry.getKey());
            check(repair != null && repair.material() == entry.getValue() && repair.repairPercent() > 0.0F,
                    "Repair entry configured for " + entry.getKey() + " -> " + entry.getValue());
        }

        // Exercise KatzencraftAnvilMenu directly on Steel, Mythril, and Netherite gear.
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) f.get(null);
        var player = (TestPlayer) unsafe.allocateInstance(TestPlayer.class);

        for (var repairTest : List.of(
                Map.entry(ModItems.STEEL_PICKAXE.get(), ModItems.STEEL_INGOT.get()),
                Map.entry(ModItems.MYTHRIL_CHESTPLATE.get(), ModItems.MYTHRIL_INGOT.get()),
                Map.entry(Items.NETHERITE_SWORD, Items.NETHERITE_INGOT))) {
            var damaged = new ItemStack(repairTest.getKey());
            int startDamage = Math.min(200, damaged.getMaxDamage() - 1);
            damaged.setDamageValue(startDamage);
            var menu = new KatzencraftAnvilMenu(0, new Inventory(player));
            check(menu.getSlot(0).mayPlace(damaged), "Custom anvil accepts " + repairTest.getKey());
            menu.getSlot(0).set(damaged);
            menu.getSlot(1).set(new ItemStack(repairTest.getValue()));
            ItemStack repaired = menu.getSlot(2).getItem();
            int expectedDamage = Math.max(0, startDamage - Math.round(damaged.getMaxDamage() * 0.25F));
            check(repaired.is(repairTest.getKey()) && repaired.getDamageValue() == expectedDamage,
                    "Custom anvil repairs 25% durability for " + repairTest.getKey());
        }
    }

    private static void checkHeroOfTheVillageBlocking() throws Exception {
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) f.get(null);
        var player = (TestPlayer) unsafe.allocateInstance(TestPlayer.class);

        var hotvEvent = new MobEffectEvent.Applicable(player, new MobEffectInstance(MobEffects.HERO_OF_THE_VILLAGE, 200), null);
        HeroOfTheVillageEvents.onEffectApplicable(hotvEvent);
        check(hotvEvent.getResult() == MobEffectEvent.Applicable.Result.DO_NOT_APPLY,
                "Hero of the Village must be rejected with DO_NOT_APPLY");

        var regenEvent = new MobEffectEvent.Applicable(player, new MobEffectInstance(MobEffects.REGENERATION, 200), null);
        HeroOfTheVillageEvents.onEffectApplicable(regenEvent);
        check(regenEvent.getResult() == MobEffectEvent.Applicable.Result.DEFAULT,
                "Unrelated status effects remain DEFAULT");
    }

    private static void checkMobEquipmentPreservation(HolderLookup.Provider lookup) throws Exception {
        var w = alloyWorld(lookup, new RecipeManagerAccess());

        var reloadedZombie = new Zombie(EntityType.ZOMBIE, w);
        reloadedZombie.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.DIAMOND_SWORD));
        MobEquipmentEvents.onEntityJoin(new EntityJoinLevelEvent(reloadedZombie, w, true));
        check(reloadedZombie.getMainHandItem().is(Items.DIAMOND_SWORD),
                "Chunk-reloaded Zombie must keep existing equipment");

        var witherSkeleton = new WitherSkeleton(EntityType.WITHER_SKELETON, w);
        witherSkeleton.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STONE_SWORD));
        MobEquipmentEvents.onEntityJoin(new EntityJoinLevelEvent(witherSkeleton, w, false));
        check(witherSkeleton.getMainHandItem().is(Items.STONE_SWORD),
                "Wither Skeleton must keep Stone Sword");

        var drowned = new Drowned(EntityType.DROWNED, w);
        drowned.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.TRIDENT));
        MobEquipmentEvents.onEntityJoin(new EntityJoinLevelEvent(drowned, w, false));
        check(drowned.getMainHandItem().is(Items.TRIDENT),
                "Drowned must keep Trident");

        var pillager = new Pillager(EntityType.PILLAGER, w);
        pillager.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.CROSSBOW));
        MobEquipmentEvents.onEntityJoin(new EntityJoinLevelEvent(pillager, w, false));
        check(pillager.getMainHandItem().is(Items.CROSSBOW),
                "Pillager must keep Crossbow");
    }

    private static void checkPackagingAndDeletedArtifacts() throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));

        String gradleProps = Files.readString(repoRoot.resolve("gradle.properties"));
        check(gradleProps.contains("minecraft_version_range=[1.21.1,1.22)"),
                "gradle.properties version range covers 1.21.1");

        String modsToml = Files.readString(repoRoot.resolve("src/main/templates/META-INF/neoforge.mods.toml"));
        check(!modsToml.contains("Example mod description."),
                "neoforge.mods.toml description updated");
        check(!modsToml.contains("modId=\"spell_engine\"\ntype=\"required\"")
                        && !modsToml.contains("modId=\"spell_engine\"\r\ntype=\"required\"")
                        && modsToml.contains("modId=\"spell_engine\""),
                "RPG dependencies marked optional in neoforge.mods.toml");

        check(!Files.exists(repoRoot.resolve("src/main/resources/data/minecraft/tags/worldgen/placed_feature/monster_room.json")),
                "Malformed monster_room.json tag removed");
        check(!Files.exists(repoRoot.resolve("src/main/resources/data/minecraft/tags/worldgen/placed_feature/monster_room_deep.json")),
                "Malformed monster_room_deep.json tag removed");
        check(!Files.exists(repoRoot.resolve("src/main/resources/datapacks/katzencraft_overrides")),
                "Dormant katzencraft_overrides datapack removed");

        check(KatzencraftCommonConfig.disableExperience()
                        && KatzencraftCommonConfig.forceDefaultGamerules()
                        && KatzencraftCommonConfig.overrideVanillaAnvil()
                        && KatzencraftCommonConfig.disableEnchantingTable()
                        && KatzencraftCommonConfig.overrideMobEquipment()
                        && KatzencraftCommonConfig.disableHeroOfTheVillage(),
                "KatzencraftCommonConfig safe getters default to true when queried prior to config load");
    }

    private static void checkControllerItemHandler(HolderLookup.Provider lookup) throws Exception {
        var repository = ServerPacksSource.createVanillaTrustedRepository();
        repository.reload();
        repository.setSelected(List.of("vanilla", "mod_data"));
        var recipes = new RecipeManagerAccess();
        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, repository.openAllSelected())) {
            var all = new LinkedHashMap<ResourceLocation, JsonElement>();
            SimpleJsonResourceReloadListener.scanDirectory(resources, "recipe", new Gson(), all);
            var meltId = ResourceLocation.parse("katzencraftmetals:foundry_melting/raw_iron");
            check(all.containsKey(meltId), "Raw iron melting recipe JSON exists");
            recipes.load(Map.of(meltId, all.get(meltId)), resources);
        }

        var w = alloyWorld(lookup, recipes);
        var tankPos = new BlockPos(0, 10, 0);
        var controllerPos = tankPos.west();
        var controllerState = ModBlocks.FOUNDRY_CONTROLLER.get().defaultBlockState().setValue(FoundryControllerBlock.FACING, Direction.WEST);
        var controller = new FoundryControllerBlockEntity(controllerPos, controllerState);
        controller.setLevel(w);
        w.blocks.put(tankPos, ModBlocks.FOUNDRY_TANK.get().defaultBlockState());
        w.blocks.put(controllerPos, controllerState);
        w.entities.put(controllerPos, controller);
        check(controller.ensureTankNetwork(), "Controller attaches tank for IItemHandler test");

        var handler = FoundryCapabilities.itemHandler(controller);
        check(handler.getSlots() == FoundryControllerBlockEntity.SLOT_COUNT, "Controller IItemHandler exposes 12 slots");

        // Fuel slots (8..11) accept fuel only; input slots (0..7) accept meltable items only; out-of-range slots reject.
        int fuelSlot0 = FoundryControllerBlockEntity.INPUT_SLOT_COUNT;
        check(handler.isItemValid(fuelSlot0, new ItemStack(Items.COAL)), "Fuel slot accepts Coal");
        check(handler.isItemValid(fuelSlot0 + FoundryControllerBlockEntity.FUEL_SLOT_COUNT - 1, new ItemStack(Items.BLAZE_ROD)),
                "Last fuel slot accepts Blaze Rod");
        check(!handler.isItemValid(FoundryControllerBlockEntity.SLOT_COUNT, new ItemStack(Items.COAL)),
                "Out-of-range slot rejects Coal");
        check(!handler.isItemValid(0, new ItemStack(Items.COAL)), "Input slot rejects non-meltable Coal");
        check(!handler.isItemValid(fuelSlot0, new ItemStack(Items.RAW_IRON)), "Fuel slot rejects non-fuel Raw Iron");

        var simCoal = handler.insertItem(fuelSlot0, new ItemStack(Items.COAL, 4), true);
        check(simCoal.isEmpty() && controller.getFuelInventory().getItem(0).isEmpty(), "Simulated fuel insert does not mutate inventory");
        var remCoal = handler.insertItem(fuelSlot0, new ItemStack(Items.COAL, 4), false);
        check(remCoal.isEmpty() && controller.getFuelInventory().getItem(0).getCount() == 4, "Fuel insert stores 4 Coal");

        // Input slot 0 accepts Raw Iron; extractItem never removes items.
        var remIron = handler.insertItem(0, new ItemStack(Items.RAW_IRON, 3), false);
        check(remIron.isEmpty() && controller.getInputInventory().getItem(0).getCount() == 3, "Input insert stores 3 Raw Iron");
        check(handler.extractItem(0, 64, false).isEmpty() && controller.getInputInventory().getItem(0).getCount() == 3,
                "Controller IItemHandler is insert-only on inputs");
        check(handler.extractItem(fuelSlot0, 64, false).isEmpty() && controller.getFuelInventory().getItem(0).getCount() == 4,
                "Controller IItemHandler is insert-only on fuel");
    }

    private static void checkFaucetOutputMenuSyncIds(HolderLookup.Provider lookup) throws Exception {
        var w = alloyWorld(lookup, new RecipeManagerAccess());
        var tankPos = new BlockPos(0, 10, 0);
        var controllerPos = tankPos.west();
        var faucetPos = tankPos.east();
        var controllerState = ModBlocks.FOUNDRY_CONTROLLER.get().defaultBlockState().setValue(FoundryControllerBlock.FACING, Direction.WEST);
        var controller = new FoundryControllerBlockEntity(controllerPos, controllerState);
        controller.setLevel(w);
        var faucetState = ModBlocks.FOUNDRY_FAUCET.get().defaultBlockState().setValue(FoundryFaucetBlock.FACING, Direction.EAST);
        var faucet = new FoundryFaucetBlockEntity(faucetPos, faucetState);
        faucet.setLevel(w);

        w.blocks.put(tankPos, ModBlocks.FOUNDRY_TANK.get().defaultBlockState());
        w.blocks.put(controllerPos, controllerState);
        w.blocks.put(faucetPos, faucetState);
        w.entities.put(controllerPos, controller);
        w.entities.put(faucetPos, faucet);

        check(controller.ensureTankNetwork(), "Controller attaches tank for Faucet menu sync ID check");
        ResourceLocation gold = ResourceLocation.withDefaultNamespace("gold");
        controller.getOwnedTankNetwork().insert(IRON, 6);
        controller.getOwnedTankNetwork().insert(gold, 6);
        controller.getMetalDiscoveryForPersistence().discoverCurrentTankMetals();

        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) f.get(null);
        var player = (TestPlayer) unsafe.allocateInstance(TestPlayer.class);
        var levelField = Entity.class.getDeclaredField("level");
        levelField.setAccessible(true);
        levelField.set(player, w);
        var posField = Entity.class.getDeclaredField("blockPosition");
        posField.setAccessible(true);
        posField.set(player, faucetPos);

        var menu = new FoundryFaucetOutputMenu(0, new Inventory(player), faucet);
        int ironSync = ModMoltenMetals.getSyncId(IRON);
        int goldSync = ModMoltenMetals.getSyncId(gold);
        int netheriteSync = ModMoltenMetals.getSyncId(ResourceLocation.withDefaultNamespace("netherite"));
        check(menu.getButtonForMetal(ModMoltenMetals.bySyncId(ironSync).orElseThrow()) == FoundryFaucetOutputMenu.SELECT_METAL_BUTTON_BASE + ironSync,
                "Faucet button ID matches compact sync ID for Iron");
        check(menu.getButtonForMetal(ModMoltenMetals.bySyncId(goldSync).orElseThrow()) == FoundryFaucetOutputMenu.SELECT_METAL_BUTTON_BASE + goldSync,
                "Faucet button ID matches compact sync ID for Gold");
        check(menu.clickMenuButton(player, FoundryFaucetOutputMenu.SELECT_METAL_BUTTON_BASE + ironSync)
                        && faucet.getSelectedOutputMetalId().equals(Optional.of(IRON)),
                "Faucet menu selects Iron by sync ID");
        check(!menu.clickMenuButton(player, FoundryFaucetOutputMenu.SELECT_METAL_BUTTON_BASE + netheriteSync)
                        && faucet.getSelectedOutputMetalId().equals(Optional.of(IRON)),
                "Faucet menu rejects undiscovered metal sync ID without altering selection");
    }

    private static void checkAlloyHardening(HolderLookup.Provider lookup) throws Exception {
        boolean threw = false;
        try {
            new FoundryAlloyRecipe(
                    List.of(new FoundryAlloyIngredient(IRON, 6), new FoundryAlloyIngredient(IRON, 6)),
                    ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "steel"),
                    6,
                    100
            );
        } catch (IllegalArgumentException expected) {
            threw = true;
        }
        check(threw, "FoundryAlloyRecipe rejects duplicate ingredient metals");

        var job = new FoundryAlloyJobState();
        var badTag = new CompoundTag();
        badTag.putString("ActiveAlloyRecipe", "katzencraftmetals:foundry_alloy/steel");
        badTag.putString("ActiveAlloyOutput", "katzencraftmetals:nonexistent");
        badTag.putInt("ActiveAlloyOutputAmount", 6);
        badTag.putInt("ActiveAlloyBatchCount", 1);
        badTag.putInt("ActiveAlloyMaxProgress", 100);
        var ingTag = new CompoundTag();
        ingTag.putInt(IRON.toString(), 6);
        badTag.put("RequiredAlloyIngredients", ingTag);
        job.load(badTag);
        check(!job.hasActiveJob(), "FoundryAlloyJobState rejects unknown output metal on load");

        var w = alloyWorld(lookup, new RecipeManagerAccess());
        var tankPos = new BlockPos(0, 10, 0);
        var controllerPos = tankPos.west();
        var controllerState = ModBlocks.FOUNDRY_CONTROLLER.get().defaultBlockState().setValue(FoundryControllerBlock.FACING, Direction.WEST);
        var controller = new FoundryControllerBlockEntity(controllerPos, controllerState);
        controller.setLevel(w);
        w.blocks.put(tankPos, ModBlocks.FOUNDRY_TANK.get().defaultBlockState());
        w.blocks.put(controllerPos, controllerState);
        w.entities.put(controllerPos, controller);
        check(controller.ensureTankNetwork(), "Controller attaches tank for alloy batch check");

        ResourceLocation steel = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "steel");
        var net = controller.getOwnedTankNetwork();
        net.insert(IRON, 6);
        long revBefore = net.getStorageRevision();
        check(net.applyAlloyBatch(Map.of(IRON, 6), steel, 6), "Single-step alloy batch succeeds");
        check(net.getStorageRevision() == revBefore + 1, "Single-step alloy batch increments revision once");
        check(net.getMoltenAmount(IRON) == 0 && net.getMoltenAmount(steel) == 6, "Single-step alloy batch updates inventory cleanly");
    }

    private static void checkDetachedOverCapacityLoad(HolderLookup.Provider lookup) {
        var vessel = new CompoundTag();
        vessel.putUUID("Id", UUID.randomUUID());
        vessel.putLong("Anchor", BlockPos.ZERO.asLong());
        vessel.putLong("RenderOrigin", BlockPos.ZERO.asLong());
        vessel.putLongArray("Positions", new long[]{BlockPos.ZERO.asLong()});
        var contents = new CompoundTag();
        contents.putInt(IRON.toString(), 500);
        contents.putInt("katzencraftmetals:nonexistent", 50);
        vessel.put("Contents", contents);

        var root = new CompoundTag();
        var list = new ListTag();
        list.add(vessel);
        root.put("Vessels", list);

        var loaded = FoundryDetachedVessels.load(root, lookup);
        check(loaded.snapshots().size() == 1, "Detached over-capacity load succeeds without throwing");
        var snap = loaded.snapshots().values().iterator().next();
        int totalLoaded = snap.contents().values().stream().mapToInt(Integer::intValue).sum();
        check(totalLoaded == FoundryTankNetwork.TANK_CAPACITY
                        && snap.contents().getOrDefault(IRON, 0) == FoundryTankNetwork.TANK_CAPACITY
                        && snap.contents().size() == 1,
                "Detached load normalizes over-capacity contents and strips unknown metals");
    }

    private static void checkPourBudgetDynamicExpansion() {
        var budget = new FoundryControlPourBudget();
        var jobId = UUID.randomUUID();
        budget.setRemaining(12);
        check(budget.claim(jobId, BlockPos.ZERO, 54, false) == 12, "Initial claim gets 12");
        check(budget.spend(jobId, 6) && budget.remaining() == 6, "Spend 6 leaves 6 remaining");
        budget.setRemaining(54);
        check(budget.claim(jobId, BlockPos.ZERO, 48, false) == 48, "Raising limit expands existing active claim dynamically");
        budget.setRemaining(FoundryControlPourBudget.UNLIMITED);
        check(budget.claim(jobId, BlockPos.ZERO, 108, false) == 108, "UNLIMITED expansion never overflows int");
    }

    private static void checkMeltingRecipeTagSafety() {
        var tagRecipe = new FoundryMeltingRecipe(
                Ingredient.of(ItemTags.PICKAXES),
                IRON,
                18,
                100,
                Optional.of(new FoundryMeltingRecipe.Recovery(1, true))
        );
        check(tagRecipe.moltenAmount() == 18, "Tag-backed durability recycling recipe constructs before tag bind");

        boolean threwNonDamageable = false;
        try {
            new FoundryMeltingRecipe(
                    Ingredient.of(Items.STICK),
                    IRON,
                    18,
                    100,
                    Optional.of(new FoundryMeltingRecipe.Recovery(1, true))
            );
        } catch (IllegalArgumentException expected) {
            threwNonDamageable = true;
        }
        check(threwNonDamageable, "Direct non-damageable item still fails durability recycling validation");
    }

    private static void checkModArmorMaterialsDeferredRegister() {
        check(ModArmorMaterials.STEEL.is(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "steel"))
                        && ModArmorMaterials.MYTHRIL.is(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "mythril"))
                        && ModArmorMaterials.COPPER.is(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "copper")),
                "DeferredRegister ModArmorMaterials hold expected IDs");
        check(BuiltInRegistries.ARMOR_MATERIAL.containsKey(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "steel"))
                        && BuiltInRegistries.ARMOR_MATERIAL.containsKey(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "mythril"))
                        && BuiltInRegistries.ARMOR_MATERIAL.containsKey(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "copper")),
                "ArmorMaterials registered in BuiltInRegistries.ARMOR_MATERIAL");
    }

    private static void checkNoiseOreFastPath() {
        check(NoiseOreOverrides.isTargetBlock(Blocks.DEEPSLATE_IRON_ORE.defaultBlockState())
                        && NoiseOreOverrides.isTargetBlock(Blocks.RAW_IRON_BLOCK.defaultBlockState())
                        && NoiseOreOverrides.isTargetBlock(Blocks.COPPER_ORE.defaultBlockState())
                        && NoiseOreOverrides.isTargetBlock(Blocks.RAW_COPPER_BLOCK.defaultBlockState()),
                "NoiseOreOverrides targets Iron/Copper noise vein blocks");
        check(!NoiseOreOverrides.isTargetBlock(Blocks.STONE.defaultBlockState())
                        && !NoiseOreOverrides.isTargetBlock(Blocks.DEEPSLATE.defaultBlockState())
                        && !NoiseOreOverrides.isTargetBlock(Blocks.AIR.defaultBlockState())
                        && !NoiseOreOverrides.isTargetBlock(Blocks.GOLD_ORE.defaultBlockState()),
                "NoiseOreOverrides skips non-target blocks before biome lookup");
    }

    private static void checkGoldOreMeltingAndRecycling(HolderLookup.Provider lookup) throws Exception {
        var repository = ServerPacksSource.createVanillaTrustedRepository();
        repository.reload();
        repository.setSelected(List.of("vanilla", "mod_data"));
        try (var resources = new MultiPackResourceManager(PackType.SERVER_DATA, repository.openAllSelected())) {
            var allRecipes = new LinkedHashMap<ResourceLocation, JsonElement>();
            SimpleJsonResourceReloadListener.scanDirectory(resources, "recipe", new Gson(), allRecipes);

            var selected = new LinkedHashMap<ResourceLocation, JsonElement>();
            for (String ore : List.of("gold_ore", "deepslate_gold_ore", "nether_gold_ore")) {
                var key = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "foundry_melting/" + ore);
                check(allRecipes.containsKey(key), "Gold ore melting recipe present: " + key);
                selected.put(key, allRecipes.get(key));
            }
            var manager = new RecipeManagerAccess();
            manager.load(selected, resources);

            ResourceLocation gold = ResourceLocation.withDefaultNamespace("gold");
            for (Item oreItem : List.of(Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE, Items.NETHER_GOLD_ORE)) {
                var input = new SingleRecipeInput(new ItemStack(oreItem));
                var recipe = manager.getRecipeFor(ModRecipes.FOUNDRY_MELTING_TYPE.get(), input, null).orElseThrow().value();
                var resolved = FoundryMeltingRecipes.resolve(List.of(recipe), input.item()).orElseThrow();
                check(resolved.moltenMetal().equals(gold) && resolved.moltenAmount() == 6,
                        "Gold ore melts to 6 units: " + oreItem);
            }
        }

        check(MetalRecyclingRecipes.values().size() == 54,
                "All 6 equipment metals x 9 gear slots registered for recycling (expected 54, found " + MetalRecyclingRecipes.values().size() + ")");

        Map<Item, Integer> expectedFullYields = Map.of(
                ModItems.COPPER_PICKAXE.get(), 18,
                Items.IRON_PICKAXE, 18,
                Items.GOLDEN_AXE, 18,
                ModItems.STEEL_PICKAXE.get(), 18,
                ModItems.MYTHRIL_CHESTPLATE.get(), 48,
                Items.NETHERITE_SWORD, 12
        );
        for (var def : MetalRecyclingRecipes.values()) {
            var recipe = def.recipe();
            Item inputItem = BuiltInRegistries.ITEM.getOptional(def.input()).orElseThrow();
            Integer expected = expectedFullYields.get(inputItem);
            if (expected != null) {
                var resolved = FoundryMeltingRecipes.resolve(List.of(recipe), new ItemStack(inputItem)).orElseThrow();
                check(resolved.moltenAmount() == expected, "Full durability recycling yield for " + def.input());
            }
            if (def.input().equals(ResourceLocation.withDefaultNamespace("iron_shovel"))) {
                var nearlyBroken = new ItemStack(Items.IRON_SHOVEL);
                nearlyBroken.setDamageValue(nearlyBroken.getMaxDamage() - 1);
                check(FoundryMeltingRecipes.resolve(List.of(recipe), nearlyBroken).isEmpty(),
                        "1-durability Iron Shovel resolves to 0 recovery (no infinite 1-ingot exploit)");
            }
        }
    }

    private static void checkSteelBlockRecipesAndTags() throws Exception {
        Path genRoot = Path.of(System.getProperty("katzencraft.equipment.root"), "src/generated/resources/data");

        for (String name : List.of("steel_door", "steel_trapdoor", "steel_bars", "steel_chain",
                "steel_lever", "steel_button", "steel_pressure_plate", "steel_ladder", "steel_horse_armor")) {
            Path recipePath = genRoot.resolve("katzencraftmetals/recipe/" + name + ".json");
            check(Files.exists(recipePath), "Generated Steel recipe exists: " + name);
            var json = JsonParser.parseString(Files.readString(recipePath)).getAsJsonObject();
            check(json.has("result"), "Steel recipe JSON valid: " + name);
        }

        for (var tagCheck : Map.of(
                "swords", List.of("steel_sword", "mythril_sword"),
                "pickaxes", List.of("steel_pickaxe", "mythril_pickaxe"),
                "axes", List.of("steel_axe", "mythril_axe"),
                "shovels", List.of("steel_shovel", "mythril_shovel"),
                "hoes", List.of("steel_hoe", "mythril_hoe"),
                "head_armor", List.of("steel_helmet", "mythril_helmet"),
                "chest_armor", List.of("steel_chestplate", "mythril_chestplate"),
                "leg_armor", List.of("steel_leggings", "mythril_leggings"),
                "foot_armor", List.of("steel_boots", "mythril_boots")).entrySet()) {
            String content = Files.readString(genRoot.resolve("minecraft/tags/item/" + tagCheck.getKey() + ".json"));
            for (String item : tagCheck.getValue()) {
                check(content.contains("katzencraftmetals:" + item),
                        "Item tag " + tagCheck.getKey() + " includes " + item);
            }
        }

        check(Files.readString(genRoot.resolve("c/tags/item/ingots/steel.json")).contains("katzencraftmetals:steel_ingot"),
                "Common c:ingots/steel tag generated");
        check(Files.readString(genRoot.resolve("c/tags/item/storage_blocks/steel.json")).contains("katzencraftmetals:steel_block"),
                "Common c:storage_blocks/steel tag generated");
        check(Files.readString(genRoot.resolve("c/tags/item/raw_materials/platinum.json")).contains("katzencraftmetals:raw_platinum"),
                "Common c:raw_materials/platinum tag generated");
        check(Files.readString(genRoot.resolve("c/tags/item/ores/mythril.json")).contains("katzencraftmetals:nether_mythril_ore"),
                "Common c:ores/mythril tag includes nether_mythril_ore");
    }

    private static void checkP2BalanceAndCleanup() throws Exception {
        check(ModBlocks.NETHER_PLATINUM_ORE.get().defaultDestroyTime() == 3.0f,
                "Nether Platinum Ore hardness updated to 3.0");
        check(ModBlocks.NETHER_MYTHRIL_ORE.get().defaultDestroyTime() == 4.5f,
                "Nether Mythril Ore hardness updated to 4.5");

        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        String monsterRoomJson = Files.readString(
                repoRoot.resolve("src/generated/resources/data/katzencraftmetals/worldgen/placed_feature/extra_monster_room_placed.json"));
        check(monsterRoomJson.contains("\"count\": 100"),
                "Extra monster rooms reduced from 200 to 100");

        for (String removedPath : List.of(
                "src/main/resources/assets/katzencraftmetals/models/block/casting_table.json",
                "src/main/resources/assets/katzencraftmetals/textures/block/coke_block.png",
                "src/main/resources/assets/katzencraftmetals/textures/item/coke.png",
                "src/main/resources/data/katzencraftmetals/enchantment",
                "src/main/java/net/chriskatze/katzencraftmetals/client/renderer/FoundryControllerTankFrameCorrectionRenderer.java",
                "src/main/java/net/chriskatze/katzencraftmetals/client/renderer/FoundryControllerTankFaucetOverlayRenderer.java",
                "src/main/java/net/chriskatze/katzencraftmetals/datagen/NamedDataProvider.java",
                "src/main/java/net/chriskatze/katzencraftmetals/item/ModToolTiers.java",
                "src/main/java/net/chriskatze/katzencraftmetals/datagen/FoundryMeltingRecipeBuilder.java")) {
            check(!Files.exists(repoRoot.resolve(removedPath)), "Removed dead asset/code: " + removedPath);
        }
    }

    private static void checkBasinCoolingSyncThrottle(HolderLookup.Provider lookup) throws Exception {
        var w = alloyWorld(lookup, new RecipeManagerAccess());
        var pos = new BlockPos(0, 10, 0);
        var state = ModBlocks.FOUNDRY_BASIN.get().defaultBlockState();
        var basin = new FoundryBasinBlockEntity(pos, state);
        basin.setLevel(w);
        w.blocks.put(pos, state);
        w.entities.put(pos, basin);

        check(basin.insert(IRON, FoundryBasinBlockEntity.REQUIRED_MOLTEN_AMOUNT) == FoundryBasinBlockEntity.REQUIRED_MOLTEN_AMOUNT,
                "Fill basin for cooling throttle test");
        w.blockUpdates = 0;
        for (int t = 0; t < FoundryBasinBlockEntity.MAX_COOLING_PROGRESS; t++) {
            FoundryBasinBlockEntity.serverTick(w, pos, w.getBlockState(pos), basin);
        }
        check(basin.isCooled(), "Basin completes cooling after 100 server ticks");
        check(w.blockUpdates > 0 && w.blockUpdates <= 10,
                "Cooling sync packets throttled cleanly (sent " + w.blockUpdates + " instead of 100)");

        // Client tick locally interpolates coolingProgress without claiming cooled=true prematurely.
        var cw = alloyWorld(lookup, new RecipeManagerAccess());
        var clientField = Level.class.getDeclaredField("isClientSide");
        clientField.setAccessible(true);
        clientField.setBoolean(cw, true);
        var clientBasin = new FoundryBasinBlockEntity(pos, state);
        clientBasin.setLevel(cw);
        var amountField = FoundryBasinBlockEntity.class.getDeclaredField("moltenAmount");
        amountField.setAccessible(true);
        amountField.setInt(clientBasin, FoundryBasinBlockEntity.REQUIRED_MOLTEN_AMOUNT);
        var metalField = FoundryBasinBlockEntity.class.getDeclaredField("storedMetal");
        metalField.setAccessible(true);
        metalField.set(clientBasin, IRON);
        var progressField = FoundryBasinBlockEntity.class.getDeclaredField("coolingProgress");
        progressField.setAccessible(true);
        progressField.setInt(clientBasin, 1);

        FoundryBasinBlockEntity.clientTick(cw, pos, state, clientBasin);
        check(clientBasin.getCoolingProgress() == 2 && !clientBasin.isCooled(),
                "Client tick interpolates cooling progress smoothly without owning completion");
    }

    private static void checkP3TexturesAndButtonModels() throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path texDir = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures/block");
        for (String texName : List.of("foundry_lever.png", "foundry_button.png")) {
            var img = javax.imageio.ImageIO.read(texDir.resolve(texName).toFile());
            check(img != null && img.getWidth() == 16 && img.getHeight() == 16,
                    texName + " is a valid 16x16 PNG");
        }

        for (String genModel : List.of(
                "src/generated/resources/assets/katzencraftmetals/models/block/foundry_button.json",
                "src/generated/resources/assets/katzencraftmetals/models/block/foundry_button_pressed.json",
                "src/generated/resources/assets/katzencraftmetals/models/item/foundry_button.json")) {
            String json = Files.readString(repoRoot.resolve(genModel));
            check(json.contains("katzencraftmetals:block/foundry_button") && !json.contains("polished_andesite"),
                    "Generated foundry_button model uses foundry_button texture: " + genModel);
        }

        String buttonBlockstate = Files.readString(
                repoRoot.resolve("src/generated/resources/assets/katzencraftmetals/blockstates/foundry_button.json"));
        check(!buttonBlockstate.contains("\"uvlock\": true"),
                "Foundry button blockstate avoids uvlock rotation on custom packed UVs");
    }

    private static void checkP3RendererAndSmoother(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        String screenSrc = Files.readString(
                repoRoot.resolve("src/main/java/net/chriskatze/katzencraftmetals/screen/FoundryControllerScreen.java"));
        check(screenSrc.contains("keyInventory.matches("),
                "FoundryControllerScreen guards inventory key while editing alloyQuantityBox");

        var world = FoundryDismantlingChecks.world(lookup);
        var faucetPos = new BlockPos(0, 64, 0);
        var downState = ModBlocks.FOUNDRY_FAUCET.get().defaultBlockState().setValue(FoundryFaucetBlock.FACING, Direction.DOWN);
        var faucet = new FoundryFaucetBlockEntity(faucetPos, downState);
        faucet.setLevel(world);

        var faucetBerClass = Class.forName("net.chriskatze.katzencraftmetals.client.renderer.FoundryFaucetBlockEntityRenderer");
        var berCtor = faucetBerClass.getDeclaredConstructor(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context.class);
        var ber = berCtor.newInstance((Object) null);
        var offScreenMethod = faucetBerClass.getMethod("shouldRenderOffScreen", FoundryFaucetBlockEntity.class);
        check(!((Boolean) offScreenMethod.invoke(ber, faucet)),
                "FoundryFaucetBlockEntityRenderer enables frustum culling via shouldRenderOffScreen=false");
        var boundsMethod = faucetBerClass.getMethod("getRenderBoundingBox", FoundryFaucetBlockEntity.class);
        AABB bounds = (AABB) boundsMethod.invoke(ber, faucet);
        check(bounds.maxY >= faucetPos.getY() + 2.0D,
                "Bottom-mounted Faucet render bounds include attached Tank block above");

        // Verify FoundryControllerLiquidSmoother interpolates smoothly then returns cached map once settled.
        var smootherClass = Class.forName("net.chriskatze.katzencraftmetals.client.renderer.FoundryControllerLiquidSmoother");
        var smootherCtor = smootherClass.getDeclaredConstructor();
        smootherCtor.setAccessible(true);
        Object smoother = smootherCtor.newInstance();
        var getDisplayed = smootherClass.getDeclaredMethod("getDisplayedAmounts",
                Object.class, Level.class, Map.class, int.class, float.class);
        getDisplayed.setAccessible(true);
        Object id = new Object();
        var aw = alloyWorld(lookup, new RecipeManagerAccess());
        aw.time = 0;
        getDisplayed.invoke(smoother, id, aw, Map.of(), 108, 0.0f);
        aw.time = 3;
        getDisplayed.invoke(smoother, id, aw, Map.of(IRON, 12), 108, 0.0f);
        aw.time = 6;
        @SuppressWarnings("unchecked")
        Map<ResourceLocation, Float> mid = (Map<ResourceLocation, Float>) getDisplayed.invoke(
                smoother, id, aw, Map.of(IRON, 12), 108, 0.0f);
        float midIron = mid.getOrDefault(IRON, 0.0f);
        check(midIron > 0.0f && midIron < 12.0f,
                "Liquid smoother interpolates during active rise (got " + midIron + ")");
        aw.time = 100;
        @SuppressWarnings("unchecked")
        Map<ResourceLocation, Float> settled1 = (Map<ResourceLocation, Float>) getDisplayed.invoke(
                smoother, id, aw, Map.of(IRON, 12), 108, 0.0f);
        @SuppressWarnings("unchecked")
        Map<ResourceLocation, Float> settled2 = (Map<ResourceLocation, Float>) getDisplayed.invoke(
                smoother, id, aw, Map.of(IRON, 12), 108, 0.5f);
        check(settled1 == settled2 && Math.abs(settled1.getOrDefault(IRON, 0.0f) - 12.0f) < 0.001f,
                "Settled liquid smoother reuses cached map instance without per-frame allocation");

        // Verify cross-block shader interface seam split at Y=1.0 keeps every V in [frameMinV, frameMaxV].
        var rendererClass = Class.forName("net.chriskatze.katzencraftmetals.client.renderer.FoundryControllerTankLiquidRenderer");
        var metricsClass = Class.forName("net.chriskatze.katzencraftmetals.client.renderer.FoundryControllerTankLiquidRenderer$InterfaceMetrics");
        var metricsCtor = metricsClass.getDeclaredConstructor(float.class, float.class, float.class);
        metricsCtor.setAccessible(true);
        float bandHalf = 0.09f;
        Object metrics = metricsCtor.newInstance(0.06f, 0.02f, bandHalf);
        var bandMethod = rendererClass.getDeclaredMethod("renderInterfaceShaderBand",
                Direction.class, VertexConsumer.class, PoseStack.Pose.class, BlockPos.class,
                float.class, float.class, float.class, float.class,
                float.class, float.class, float.class, metricsClass,
                long.class, long.class, float.class, float.class, float.class);
        bandMethod.setAccessible(true);

        List<Float> capturedVs = new java.util.ArrayList<>();
        VertexConsumer vCapture = new VertexConsumer() {
            @Override public VertexConsumer addVertex(float x, float y, float z) { return this; }
            @Override public VertexConsumer setColor(int r, int g, int b, int a) { return this; }
            @Override public VertexConsumer setUv(float u, float v) { capturedVs.add(v); return this; }
            @Override public VertexConsumer setUv1(int u, int v) { return this; }
            @Override public VertexConsumer setUv2(int u, int v) { return this; }
            @Override public VertexConsumer setNormal(float x, float y, float z) { return this; }
        };
        float frameMinV = 0.1875f;
        float frameMaxV = 0.2500f;
        var pose = new PoseStack().last();
        bandMethod.invoke(null, Direction.NORTH, vCapture, pose, BlockPos.ZERO,
                0.0625f, 0.9375f, 0.0625f, 0.9375f,
                1.0f, 1.0f - bandHalf, 1.0f, metrics, 42L, 100L, 0.25f, frameMinV, frameMaxV);
        bandMethod.invoke(null, Direction.NORTH, vCapture, pose, BlockPos.ZERO.above(),
                0.0625f, 0.9375f, 0.0625f, 0.9375f,
                0.0f, 0.0f, bandHalf, metrics, 42L, 100L, 0.25f, frameMinV, frameMaxV);
        check(!capturedVs.isEmpty(), "Cross-block split interface emits vertices");
        for (float v : capturedVs) {
            check(v >= frameMinV - 1e-6f && v <= frameMaxV + 1e-6f,
                    "Cross-block interface V remains within frame bounds: " + v);
        }
    }

    private static final class TestPlayer extends Player {
        private TestPlayer() {
            super(null, BlockPos.ZERO, 0, new GameProfile(UUID.randomUUID(), "fixture"));
        }
        @Override public boolean isSpectator() { return false; }
        @Override public boolean isCreative() { return false; }
        @Override public boolean canInteractWithBlock(BlockPos pos, double distance) { return true; }
    }
}
