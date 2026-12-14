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
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HopperBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.WeatheringCopper;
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
        checkP3JeiIntegration(lookup);
        checkControllerFireAndAudio();
        checkAuthoredTextures();
        checkCopperDecorativeFamilies(lookup);
        checkFourMetalBuildingSets(lookup);
        checkDiamondSteelTier(lookup);
        checkBronzeMetal(lookup);
        checkFiveNewMetals(lookup);
        checkGemstoneSystem(lookup);
        System.out.println("PASS: Phase H + P0 + P1 + P2 + P3 verification checks (integrity, P0 parity/config/repair/mobs, P1 capabilities/hardening/bounding, P2 ores/recycling/tags/balance/cooling, P3 textures+models, cross-block UV bounds, smoother cache, Faucet BER, E-key guard, JEI compat, Controller fire+audio, 26 authored textures, Copper decorative oxidation families + Steel Lantern + Copper Nugget/Horse Armor + Steel Lever & 4-metal building sets + Diamond Steel tool tier + Bronze + Adamantium/Mandervillium/Tin/Silver/White Gold + 11 Gemstones/3D Crystals/Wild & Cultivated Flowers).");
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

        check(MetalRecyclingRecipes.values().size() == 63,
                "All 7 equipment metals x 9 gear slots registered for recycling (expected 63, found " + MetalRecyclingRecipes.values().size() + ")");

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
        check(((Boolean) offScreenMethod.invoke(ber, faucet)),
                "FoundryFaucetBlockEntityRenderer uses global BER pass (shouldRenderOffScreen=true) so liquid renders before the faucet entrance");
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

    private static void checkP3JeiIntegration(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));

        // Verify optional JEI isolation: no mezz.jei references anywhere outside compat/jei.
        Path mainJava = repoRoot.resolve("src/main/java");
        try (var stream = Files.walk(mainJava)) {
            for (Path javaFile : stream.filter(p -> p.toString().endsWith(".java")).toList()) {
                Path rel = mainJava.relativize(javaFile);
                if (rel.toString().replace('\\', '/').contains("compat/jei/")) {
                    continue;
                }
                String content = Files.readString(javaFile);
                check(!content.contains("mezz.jei."),
                        "Strict optional JEI isolation violated in " + rel);
            }
        }

        // Verify plugin bytecode carries @JeiPlugin (CLASS retention), implements IModPlugin, and UID matches.
        Class<?> pluginClass = Class.forName("net.chriskatze.katzencraftmetals.compat.jei.FoundryJeiPlugin");
        try (var classStream = pluginClass.getResourceAsStream("FoundryJeiPlugin.class")) {
            check(classStream != null, "FoundryJeiPlugin.class readable");
            String classBytes = new String(classStream.readAllBytes(), java.nio.charset.StandardCharsets.ISO_8859_1);
            check(classBytes.contains("Lmezz/jei/api/JeiPlugin;"),
                    "FoundryJeiPlugin bytecode carries @JeiPlugin");
        }
        check(mezz.jei.api.IModPlugin.class.isAssignableFrom(pluginClass),
                "FoundryJeiPlugin implements IModPlugin");
        var plugin = (mezz.jei.api.IModPlugin) pluginClass.getDeclaredConstructor().newInstance();
        check(plugin.getPluginUid().equals(ResourceLocation.parse("katzencraftmetals:jei_plugin")),
                "FoundryJeiPlugin UID matches katzencraftmetals:jei_plugin");

        for (int baseTicks : List.of(17, 100, 140)) {
            check(net.chriskatze.katzencraftmetals.compat.jei.FoundryJeiTypes.effectiveMeltingTicks(baseTicks)
                            == FoundryControllerBlockEntity.effectiveMeltingTicks(baseTicks),
                    "JEI melting ticks parity for " + baseTicks);
        }

        var castingDisplays = net.chriskatze.katzencraftmetals.compat.jei.FoundryJeiTypes.buildCastingDisplays();
        check(castingDisplays.size() == ModMoltenMetals.values().size() * 2,
                "JEI casting displays cover both ingot Table and block Basin for all metals");
        var fuelDisplays = net.chriskatze.katzencraftmetals.compat.jei.FoundryJeiTypes.buildFuelDisplays();
        check(fuelDisplays.size() == net.chriskatze.katzencraftmetals.fuel.FoundryFuelCatalog.values().size(),
                "JEI fuel displays match FoundryFuelCatalog");

        // Verify generated en_us language file contains all JEI translation keys.
        Path langDir = repoRoot.resolve("src/generated/resources/assets/katzencraftmetals/lang");
        String lang = Files.readString(langDir.resolve("en_us.json"));
        for (String key : List.of(
                "jei.katzencraftmetals.category.melting",
                "jei.katzencraftmetals.category.recycling",
                "jei.katzencraftmetals.category.alloying",
                "jei.katzencraftmetals.category.casting",
                "jei.katzencraftmetals.category.fuels",
                "jei.katzencraftmetals.tooltip.density",
                "jei.katzencraftmetals.tooltip.durability_scaled")) {
            check(lang.contains(key), "en_us.json contains JEI translation key " + key);
        }
    }

    private static void checkControllerFireAndAudio() throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path baseTex = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures/block/foundry_controller_front.png");
        Path onTex = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures/block/foundry_controller_front_on.png");
        Path onMcmeta = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures/block/foundry_controller_front_on.png.mcmeta");
        Path onModel = repoRoot.resolve("src/generated/resources/assets/katzencraftmetals/models/block/foundry_controller_on.json");

        var baseImg = javax.imageio.ImageIO.read(baseTex.toFile());
        var onImg = javax.imageio.ImageIO.read(onTex.toFile());
        check(baseImg.getWidth() == 16 && baseImg.getHeight() == 16, "foundry_controller_front.png is 16x16");
        check(onImg.getWidth() == 16 && onImg.getHeight() == 256, "foundry_controller_front_on.png is 16x256 (16 frames)");

        // Outer frame remains identical to base front texture across every frame; firebox differs from base.
        boolean fireboxDiffersAcrossFrames = false;
        int firstFrameCenterRgb = onImg.getRGB(7, 9);
        for (int f = 0; f < 16; f++) {
            int yOff = f * 16;
            for (int x = 0; x < 16; x++) {
                check(onImg.getRGB(x, yOff) == baseImg.getRGB(x, 0), "Top outer frame unchanged in frame " + f);
                check(onImg.getRGB(x, yOff + 15) == baseImg.getRGB(x, 15), "Bottom outer frame unchanged in frame " + f);
            }
            check(onImg.getRGB(7, yOff + 10) != baseImg.getRGB(7, 10), "Firebox lit at flame hearth in frame " + f);
            if (onImg.getRGB(7, yOff + 9) != firstFrameCenterRgb) {
                fireboxDiffersAcrossFrames = true;
            }
        }
        check(fireboxDiffersAcrossFrames, "Controller fire animation varies dynamically across frames");

        var mcmetaJson = JsonParser.parseString(Files.readString(onMcmeta)).getAsJsonObject();
        var anim = mcmetaJson.getAsJsonObject("animation");
        check(anim.get("frametime").getAsInt() == 2 && anim.get("interpolate").getAsBoolean(),
                "foundry_controller_front_on.png.mcmeta sets frametime=2 and interpolate=true");

        var onModelJson = JsonParser.parseString(Files.readString(onModel)).getAsJsonObject();
        check(onModelJson.getAsJsonObject("textures").get("front").getAsString()
                .equals("katzencraftmetals:block/foundry_controller_front_on"),
                "Preserved foundry_controller_on.json references foundry_controller_front_on");

        var animateMethod = FoundryControllerBlock.class.getMethod(
                "animateTick", BlockState.class, Level.class, BlockPos.class, RandomSource.class);
        check(animateMethod.getDeclaringClass() != FoundryControllerBlock.class,
                "FoundryControllerBlock leaves animateTick clear of custom particles");
        FoundryControllerBlockEntity.class.getMethod("isActivelyAlloying");

        var soundsJson = JsonParser.parseString(Files.readString(
                repoRoot.resolve("src/main/resources/assets/katzencraftmetals/sounds.json"))).getAsJsonObject();
        check(soundsJson.getAsJsonObject("foundry_smelting_start").getAsJsonArray("sounds").get(0)
                .getAsJsonObject().get("attenuation_distance").getAsInt() == 8,
                "foundry_smelting_start attenuation distance tuned to 8");
        check(soundsJson.getAsJsonObject("foundry_smelting_loop").getAsJsonArray("sounds").get(0)
                .getAsJsonObject().get("attenuation_distance").getAsInt() == 8,
                "foundry_smelting_loop attenuation distance tuned to 8");

        var decoder = Class.forName("net.minecraft.client.sounds.JOrbisAudioStream").getConstructor(java.io.InputStream.class);
        for (var entry : List.of(
                Map.entry("src/main/resources/assets/katzencraftmetals/sounds/foundry/foundry_smelting_start.ogg", new double[]{2.9, 3.6}),
                Map.entry("src/main/resources/assets/katzencraftmetals/sounds/foundry/foundry_smelting_loop.ogg", new double[]{9.5, 10.5}))) {
            try (var in = Files.newInputStream(repoRoot.resolve(entry.getKey()));
                 var stream = (net.minecraft.client.sounds.AudioStream) decoder.newInstance(in)) {
                check(stream.getFormat().getChannels() == 1 && stream.getFormat().getSampleRate() == 44100,
                        entry.getKey() + " is mono 44.1kHz Vorbis");
                long bytes = 0;
                var tailOut = new java.io.ByteArrayOutputStream();
                for (int i = 0; i < 10000; i++) {
                    var pcm = stream.read(16384);
                    if (!pcm.hasRemaining()) break;
                    int n = pcm.remaining();
                    bytes += n;
                    byte[] chunk = new byte[n];
                    pcm.get(chunk);
                    tailOut.write(chunk);
                }
                double duration = bytes / (44100.0 * 2.0);
                double[] bounds = entry.getValue();
                check(duration >= bounds[0] && duration <= bounds[1],
                        entry.getKey() + " decoded duration out of bounds: " + duration);
                if (entry.getKey().endsWith("foundry_smelting_start.ogg")) {
                    byte[] pcmBytes = tailOut.toByteArray();
                    int peakTail = 0;
                    for (int pos = Math.max(0, pcmBytes.length - 440); pos + 1 < pcmBytes.length; pos += 2) {
                        short s = (short) ((pcmBytes[pos] & 0xFF) | (pcmBytes[pos + 1] << 8));
                        peakTail = Math.max(peakTail, Math.abs(s));
                    }
                    check(peakTail < 200, "foundry_smelting_start.ogg ends silently without cutoff click (tail peak=" + peakTail + ")");
                }
            }
        }
    }

    private static void checkAuthoredTextures() throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path texRoot = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures");
        Path genItemModels = repoRoot.resolve("src/generated/resources/assets/katzencraftmetals/models/item");

        // 1. Nine Copper equipment item sprites (16x16) and regenerated item models.
        for (String piece : List.of("sword", "pickaxe", "axe", "shovel", "hoe",
                "helmet", "chestplate", "leggings", "boots")) {
            String itemName = "copper_" + piece;
            Path png = texRoot.resolve("item/" + itemName + ".png");
            check(Files.isRegularFile(png), "Copper item texture exists: " + png);
            var img = javax.imageio.ImageIO.read(png.toFile());
            check(img.getWidth() == 16 && img.getHeight() == 16, itemName + ".png is 16x16");

            var modelJson = JsonParser.parseString(Files.readString(genItemModels.resolve(itemName + ".json"))).getAsJsonObject();
            check(modelJson.getAsJsonObject("textures").get("layer0").getAsString()
                    .equals("katzencraftmetals:item/" + itemName),
                    "Generated item model points to authored katzencraftmetals:item/" + itemName);
        }

        // 2. Two Copper worn armor layers (64x32) and wired ArmorMaterial layers.
        for (int layer = 1; layer <= 2; layer++) {
            Path png = texRoot.resolve("models/armor/copper_layer_" + layer + ".png");
            check(Files.isRegularFile(png), "Copper armor layer exists: " + png);
            var img = javax.imageio.ImageIO.read(png.toFile());
            check(img.getWidth() == 64 && img.getHeight() == 32, "copper_layer_" + layer + ".png is 64x32");
        }
        var layers = ModArmorMaterials.COPPER.value().layers();
        check(!layers.isEmpty()
                && layers.getFirst().texture(false).equals(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "textures/models/armor/copper_layer_1.png"))
                && layers.getFirst().texture(true).equals(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "textures/models/armor/copper_layer_2.png")),
                "ModArmorMaterials.COPPER uses authored katzencraftmetals copper armor layers");

        // 3. Eight Foundry Control GUI toggle icons (native 13x13 1:1 blit).
        for (String key : List.of("full", "complete", "auto_off", "together")) {
            for (String state : List.of("on", "off")) {
                Path png = texRoot.resolve("gui/foundry_control_" + key + "_" + state + ".png");
                check(Files.isRegularFile(png), "Foundry Control icon exists: " + png);
                var img = javax.imageio.ImageIO.read(png.toFile());
                check(img.getWidth() == 13 && img.getHeight() == 13, png.getFileName() + " is 13x13");
            }
        }

        // 4. Seven per-metal Foundry Table ingot textures (16x16, y=4..11 opaque) + untouched fallback.
        Path baseIngot = texRoot.resolve("block/foundry_table_ingot_base.png");
        check(Files.isRegularFile(baseIngot), "foundry_table_ingot_base.png fallback preserved");
        for (String metal : List.of("iron", "copper", "gold", "steel", "platinum", "mythril", "netherite")) {
            Path png = texRoot.resolve("block/foundry_table_ingot_" + metal + ".png");
            check(Files.isRegularFile(png), "Foundry Table ingot texture exists: " + png);
            var img = javax.imageio.ImageIO.read(png.toFile());
            check(img.getWidth() == 16 && img.getHeight() == 16, png.getFileName() + " is 16x16");
            for (int x = 0; x < 16; x++) {
                check((img.getRGB(x, 0) >>> 24) == 0 && (img.getRGB(x, 15) >>> 24) == 0,
                        png.getFileName() + " preserves transparent vertical margins");
                check((img.getRGB(x, 4) >>> 24) == 255 && (img.getRGB(x, 11) >>> 24) == 255,
                        png.getFileName() + " fills y=4..11 ingot UV region");
            }
        }
    }

    private static void checkCopperDecorativeFamilies(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path texRoot = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures");
        Path genData = repoRoot.resolve("src/generated/resources/data");

        // 1. Copper Nugget, Copper Horse Armor, Steel Lantern + 32 Copper decorative blocks registered.
        check(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("katzencraftmetals:copper_nugget")).isPresent(),
                "katzencraftmetals:copper_nugget registered");
        check(BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("katzencraftmetals:copper_horse_armor")).isPresent(),
                "katzencraftmetals:copper_horse_armor registered");
        check(BuiltInRegistries.BLOCK.getOptional(ResourceLocation.parse("katzencraftmetals:steel_lantern")).isPresent(),
                "katzencraftmetals:steel_lantern registered");
        check(ModBlocks.STEEL_LANTERN.get().defaultBlockState().getLightEmission() == 15,
                "steel_lantern emits light level 15");

        var stages = List.of("", "exposed_", "weathered_", "oxidized_");
        var expectedAges = List.of(
                WeatheringCopper.WeatherState.UNAFFECTED,
                WeatheringCopper.WeatherState.EXPOSED,
                WeatheringCopper.WeatherState.WEATHERED,
                WeatheringCopper.WeatherState.OXIDIZED);

        for (String family : List.of("copper_chain", "copper_bars", "copper_lantern", "copper_ladder")) {
            for (int i = 0; i < stages.size(); i++) {
                String unwaxedName = stages.get(i) + family;
                String waxedName = "waxed_" + unwaxedName;
                Block unwaxed = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", unwaxedName))
                        .orElseThrow(() -> new AssertionError("Missing unwaxed copper block: " + unwaxedName));
                Block waxed = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", waxedName))
                        .orElseThrow(() -> new AssertionError("Missing waxed copper block: " + waxedName));
                check(unwaxed instanceof WeatheringCopper wc && wc.getAge() == expectedAges.get(i),
                        unwaxedName + " implements WeatheringCopper with age " + expectedAges.get(i));
                check(!(waxed instanceof WeatheringCopper),
                        waxedName + " must NOT implement WeatheringCopper");
                check(BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", unwaxedName)).isPresent()
                        && BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", waxedName)).isPresent(),
                        "BlockItems registered for " + unwaxedName + " and " + waxedName);
                if (family.equals("copper_lantern")) {
                    check(unwaxed.defaultBlockState().getLightEmission() == 15 && waxed.defaultBlockState().getLightEmission() == 15,
                            unwaxedName + " / " + waxedName + " emit light level 15");
                }
            }
        }

        // 2. Oxidizables (12 transitions) and Waxables (16 pairs) NeoForge data maps generated cleanly.
        var oxValues = JsonParser.parseString(Files.readString(
                genData.resolve("neoforge/data_maps/block/oxidizables.json"))).getAsJsonObject().getAsJsonObject("values");
        check(oxValues.size() == 12, "oxidizables.json contains all 12 oxidation edges (got " + oxValues.size() + ")");
        for (String family : List.of("copper_chain", "copper_bars", "copper_lantern", "copper_ladder")) {
            for (int i = 0; i < stages.size() - 1; i++) {
                String from = "katzencraftmetals:" + stages.get(i) + family;
                String to = "katzencraftmetals:" + stages.get(i + 1) + family;
                check(oxValues.getAsJsonObject(from).get("next_oxidation_stage").getAsString().equals(to),
                        "oxidizables maps " + from + " -> " + to);
            }
        }

        var waxValues = JsonParser.parseString(Files.readString(
                genData.resolve("neoforge/data_maps/block/waxables.json"))).getAsJsonObject().getAsJsonObject("values");
        check(waxValues.size() == 16, "waxables.json contains all 16 wax mappings (got " + waxValues.size() + ")");
        for (String family : List.of("copper_chain", "copper_bars", "copper_lantern", "copper_ladder")) {
            for (String stage : stages) {
                String from = "katzencraftmetals:" + stage + family;
                String to = "katzencraftmetals:waxed_" + stage + family;
                check(waxValues.getAsJsonObject(from).get("waxed").getAsString().equals(to),
                        "waxables maps " + from + " -> " + to);
            }
        }

        // 3. Ladders tagged climbable & new recipes parse cleanly.
        String climbableJson = Files.readString(genData.resolve("minecraft/tags/block/climbable.json"));
        for (String stage : stages) {
            check(climbableJson.contains("katzencraftmetals:" + stage + "copper_ladder"),
                    "climbable tag includes " + stage + "copper_ladder");
            check(climbableJson.contains("katzencraftmetals:waxed_" + stage + "copper_ladder"),
                    "climbable tag includes waxed_" + stage + "copper_ladder");
        }

        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, lookup);
        Path recipeDir = genData.resolve("katzencraftmetals/recipe");
        for (String recipeName : List.of("steel_lantern", "copper_bars", "copper_chain", "copper_lantern",
                "copper_ladder", "copper_horse_armor", "copper_nugget_from_ingot", "copper_ingot_from_nuggets")) {
            var json = JsonParser.parseString(Files.readString(recipeDir.resolve(recipeName + ".json"))).getAsJsonObject();
            net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, json).getOrThrow();
        }
        var meltCopperNuggetJson = JsonParser.parseString(Files.readString(
                recipeDir.resolve("foundry_melting/copper_nugget.json"))).getAsJsonObject();
        var meltCopperNugget = (FoundryMeltingRecipe) net.minecraft.world.item.crafting.Recipe.CODEC
                .parse(ops, meltCopperNuggetJson).getOrThrow();
        var resolvedCopperNugget = FoundryMeltingRecipes.resolve(
                List.of(meltCopperNugget), new ItemStack(ModItems.COPPER_NUGGET.get())).orElseThrow();
        check(resolvedCopperNugget.moltenMetal().equals(ResourceLocation.withDefaultNamespace("copper"))
                && resolvedCopperNugget.moltenAmount() == 1,
                "copper_nugget melts into 1 unit of molten copper");
        for (String family : List.of("copper_chain", "copper_bars", "copper_lantern", "copper_ladder")) {
            for (String stage : stages) {
                Path waxRecipe = recipeDir.resolve("waxed_" + stage + family + "_from_honeycomb.json");
                check(Files.exists(waxRecipe), "Waxing recipe exists: " + waxRecipe.getFileName());
                var json = JsonParser.parseString(Files.readString(waxRecipe)).getAsJsonObject();
                net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, json).getOrThrow();
            }
        }

        // 4. All copied & synthesized textures have expected dimensions.
        for (String path16 : List.of(
                "item/copper_nugget.png", "item/copper_horse_armor.png", "item/steel_lantern.png",
                "block/copper_bars.png", "block/exposed_copper_bars.png", "block/weathered_copper_bars.png", "block/oxidized_copper_bars.png",
                "block/copper_chain.png", "block/exposed_copper_chain.png", "block/weathered_copper_chain.png", "block/oxidized_copper_chain.png",
                "item/copper_chain.png", "item/exposed_copper_chain.png", "item/weathered_copper_chain.png", "item/oxidized_copper_chain.png",
                "block/copper_ladder.png", "block/exposed_copper_ladder.png", "block/weathered_copper_ladder.png", "block/oxidized_copper_ladder.png",
                "item/copper_lantern.png", "item/exposed_copper_lantern.png", "item/weathered_copper_lantern.png", "item/oxidized_copper_lantern.png")) {
            var img = javax.imageio.ImageIO.read(texRoot.resolve(path16).toFile());
            check(img != null && img.getWidth() == 16 && img.getHeight() == 16, path16 + " is 16x16");
        }
        for (String lanternBlock : List.of("block/steel_lantern.png", "block/copper_lantern.png",
                "block/exposed_copper_lantern.png", "block/weathered_copper_lantern.png", "block/oxidized_copper_lantern.png")) {
            var img = javax.imageio.ImageIO.read(texRoot.resolve(lanternBlock).toFile());
            check(img != null && img.getWidth() == 16 && img.getHeight() == 48, lanternBlock + " is 16x48 (3-frame animated)");
            check(Files.exists(texRoot.resolve(lanternBlock + ".mcmeta")), lanternBlock + ".mcmeta exists");
        }
        var horseTex = javax.imageio.ImageIO.read(texRoot.resolve("entity/horse/armor/horse_armor_copper.png").toFile());
        check(horseTex != null && horseTex.getWidth() == 64 && horseTex.getHeight() == 64,
                "entity/horse/armor/horse_armor_copper.png is 64x64");

        // 5. Steel chain 2D item sprite/model + vanilla block rename overrides.
        var steelChainItemImg = javax.imageio.ImageIO.read(texRoot.resolve("item/steel_chain.png").toFile());
        check(steelChainItemImg != null && steelChainItemImg.getWidth() == 16 && steelChainItemImg.getHeight() == 16,
                "item/steel_chain.png is 16x16");
        var steelChainItemModel = JsonParser.parseString(Files.readString(
                repoRoot.resolve("src/generated/resources/assets/katzencraftmetals/models/item/steel_chain.json"))).getAsJsonObject();
        check(steelChainItemModel.get("parent").getAsString().equals("minecraft:item/generated")
                        && steelChainItemModel.getAsJsonObject("textures").get("layer0").getAsString()
                        .equals("katzencraftmetals:item/steel_chain"),
                "steel_chain item model uses minecraft:item/generated with katzencraftmetals:item/steel_chain");

        var vanillaLang = JsonParser.parseString(Files.readString(
                repoRoot.resolve("src/main/resources/assets/minecraft/lang/en_us.json"))).getAsJsonObject();
        check(vanillaLang.get("block.minecraft.chain").getAsString().equals("Iron Chain"), "Vanilla chain renamed to Iron Chain");
        check(vanillaLang.get("block.minecraft.lever").getAsString().equals("Wooden Lever"), "Vanilla lever renamed to Wooden Lever");
        check(vanillaLang.get("block.minecraft.lantern").getAsString().equals("Iron Lantern"), "Vanilla lantern renamed to Iron Lantern");
        check(vanillaLang.get("block.minecraft.ladder").getAsString().equals("Wooden Ladder"), "Vanilla ladder renamed to Wooden Ladder");
    }

    private static void checkFourMetalBuildingSets(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path texRoot = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures");
        Path genData = repoRoot.resolve("src/generated/resources/data");

        // Vanilla Gold/Netherite blocks remain untouched in minecraft namespace.
        check(BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace("gold_block")) == Blocks.GOLD_BLOCK,
                "Vanilla gold_block intact");
        check(BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace("netherite_block")) == Blocks.NETHERITE_BLOCK,
                "Vanilla netherite_block intact");
        check(BuiltInRegistries.BLOCK.get(ResourceLocation.withDefaultNamespace("light_weighted_pressure_plate"))
                        == Blocks.LIGHT_WEIGHTED_PRESSURE_PLATE,
                "Vanilla light_weighted_pressure_plate intact");

        var steelLeverImg = javax.imageio.ImageIO.read(texRoot.resolve("block/steel_lever.png").toFile());
        check(steelLeverImg != null && steelLeverImg.getWidth() == 16 && steelLeverImg.getHeight() == 16,
                "Redesigned block/steel_lever.png is 16x16");

        String climbableJson = Files.readString(genData.resolve("minecraft/tags/block/climbable.json"));
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, lookup);
        Path recipeDir = genData.resolve("katzencraftmetals/recipe");

        for (String m : List.of("gold", "platinum", "netherite", "mythril")) {
            List<String> suffixes = List.of(
                    "cut_" + m + "_block", "cut_" + m + "_stairs", "cut_" + m + "_slab",
                    m + "_door", m + "_trapdoor", m + "_chain", m + "_lantern",
                    m + "_ladder", m + "_button", m + "_lever");
            for (String name : suffixes) {
                var id = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", name);
                Block block = BuiltInRegistries.BLOCK.getOptional(id)
                        .orElseThrow(() -> new AssertionError("Missing block: " + id));
                Item item = BuiltInRegistries.ITEM.getOptional(id)
                        .orElseThrow(() -> new AssertionError("Missing block item: " + id));
                if (name.endsWith("_lantern")) {
                    check(block.defaultBlockState().getLightEmission() == 15, id + " emits light level 15");
                }
                if (m.equals("netherite")) {
                    check(new ItemStack(item).has(net.minecraft.core.component.DataComponents.FIRE_RESISTANT),
                            id + " item is fire resistant");
                }
                var recipeJson = JsonParser.parseString(Files.readString(recipeDir.resolve(name + ".json"))).getAsJsonObject();
                net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, recipeJson).getOrThrow();
            }
            check(climbableJson.contains("katzencraftmetals:" + m + "_ladder"), "climbable tag includes " + m + "_ladder");

            for (String tex16 : List.of(
                    "block/cut_" + m + "_block.png", "block/" + m + "_door_top.png", "block/" + m + "_door_bottom.png",
                    "item/" + m + "_door.png", "block/" + m + "_trapdoor.png", "block/" + m + "_chain.png",
                    "item/" + m + "_chain.png", "block/" + m + "_ladder.png", "item/" + m + "_lantern.png",
                    "block/" + m + "_lever.png")) {
                var img = javax.imageio.ImageIO.read(texRoot.resolve(tex16).toFile());
                check(img != null && img.getWidth() == 16 && img.getHeight() == 16, tex16 + " is 16x16");
            }
            var lanternBlockImg = javax.imageio.ImageIO.read(texRoot.resolve("block/" + m + "_lantern.png").toFile());
            check(lanternBlockImg != null && lanternBlockImg.getWidth() == 16 && lanternBlockImg.getHeight() == 48,
                    "block/" + m + "_lantern.png is 16x48");
            check(Files.exists(texRoot.resolve("block/" + m + "_lantern.png.mcmeta")),
                    "block/" + m + "_lantern.png.mcmeta exists");
        }

        // Verify sound types across chains, ladders, lanterns, and cut blocks.
        for (var chain : List.of(
                ModBlocks.STEEL_CHAIN.get(),
                ModBlocks.COPPER_CHAIN.get(), ModBlocks.EXPOSED_COPPER_CHAIN.get(),
                ModBlocks.WEATHERED_COPPER_CHAIN.get(), ModBlocks.OXIDIZED_COPPER_CHAIN.get(),
                ModBlocks.WAXED_COPPER_CHAIN.get(), ModBlocks.WAXED_EXPOSED_COPPER_CHAIN.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_CHAIN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN.get(),
                ModBlocks.GOLD_CHAIN.get(), ModBlocks.PLATINUM_CHAIN.get(),
                ModBlocks.NETHERITE_CHAIN.get(), ModBlocks.MYTHRIL_CHAIN.get())) {
            check(chain.defaultBlockState().getSoundType() == net.minecraft.world.level.block.SoundType.CHAIN,
                    "Chain uses SoundType.CHAIN: " + chain);
        }
        for (var copperSoundBlock : List.of(
                ModBlocks.STEEL_LADDER.get(),
                ModBlocks.COPPER_LADDER.get(), ModBlocks.EXPOSED_COPPER_LADDER.get(),
                ModBlocks.WEATHERED_COPPER_LADDER.get(), ModBlocks.OXIDIZED_COPPER_LADDER.get(),
                ModBlocks.WAXED_COPPER_LADDER.get(), ModBlocks.WAXED_EXPOSED_COPPER_LADDER.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_LADDER.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LADDER.get(),
                ModBlocks.GOLD_LADDER.get(), ModBlocks.PLATINUM_LADDER.get(),
                ModBlocks.NETHERITE_LADDER.get(), ModBlocks.MYTHRIL_LADDER.get(),
                ModBlocks.CUT_GOLD_BLOCK.get(), ModBlocks.CUT_GOLD_STAIRS.get(), ModBlocks.CUT_GOLD_SLAB.get(),
                ModBlocks.CUT_PLATINUM_BLOCK.get(), ModBlocks.CUT_PLATINUM_STAIRS.get(), ModBlocks.CUT_PLATINUM_SLAB.get(),
                ModBlocks.CUT_NETHERITE_BLOCK.get(), ModBlocks.CUT_NETHERITE_STAIRS.get(), ModBlocks.CUT_NETHERITE_SLAB.get(),
                ModBlocks.CUT_MYTHRIL_BLOCK.get(), ModBlocks.CUT_MYTHRIL_STAIRS.get(), ModBlocks.CUT_MYTHRIL_SLAB.get())) {
            check(copperSoundBlock.defaultBlockState().getSoundType() == net.minecraft.world.level.block.SoundType.COPPER,
                    "Ladder/cut block uses SoundType.COPPER: " + copperSoundBlock);
        }
        for (var lantern : List.of(
                ModBlocks.STEEL_LANTERN.get(),
                ModBlocks.COPPER_LANTERN.get(), ModBlocks.EXPOSED_COPPER_LANTERN.get(),
                ModBlocks.WEATHERED_COPPER_LANTERN.get(), ModBlocks.OXIDIZED_COPPER_LANTERN.get(),
                ModBlocks.WAXED_COPPER_LANTERN.get(), ModBlocks.WAXED_EXPOSED_COPPER_LANTERN.get(),
                ModBlocks.WAXED_WEATHERED_COPPER_LANTERN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN.get(),
                ModBlocks.GOLD_LANTERN.get(), ModBlocks.PLATINUM_LANTERN.get(),
                ModBlocks.NETHERITE_LANTERN.get(), ModBlocks.MYTHRIL_LANTERN.get())) {
            check(lantern.defaultBlockState().getSoundType() == net.minecraft.world.level.block.SoundType.LANTERN,
                    "Lantern uses SoundType.LANTERN: " + lantern);
        }

        // Verify distinct Mythril equipment artwork (no placeholder iron/axe copies) & armor layers.
        byte[] axeBytes = Files.readAllBytes(texRoot.resolve("item/mythril_axe.png"));
        for (String piece : List.of("sword", "pickaxe", "axe", "shovel", "hoe",
                "helmet", "chestplate", "leggings", "boots")) {
            Path p = texRoot.resolve("item/mythril_" + piece + ".png");
            var img = javax.imageio.ImageIO.read(p.toFile());
            check(img != null && img.getWidth() == 16 && img.getHeight() == 16, "mythril_" + piece + ".png is 16x16");
            if (!piece.equals("axe")) {
                check(!java.util.Arrays.equals(axeBytes, Files.readAllBytes(p)),
                        "mythril_" + piece + ".png has unique sprite (not axe placeholder)");
            }
        }
        for (int layer = 1; layer <= 2; layer++) {
            var img = javax.imageio.ImageIO.read(texRoot.resolve("models/armor/mythril_layer_" + layer + ".png").toFile());
            check(img != null && img.getWidth() == 64 && img.getHeight() == 32,
                    "mythril_layer_" + layer + ".png is 64x32");
        }
        var mythLayers = ModArmorMaterials.MYTHRIL.value().layers();
        check(!mythLayers.isEmpty()
                && mythLayers.getFirst().texture(false).equals(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "textures/models/armor/mythril_layer_1.png"))
                && mythLayers.getFirst().texture(true).equals(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "textures/models/armor/mythril_layer_2.png")),
                "ModArmorMaterials.MYTHRIL uses authored mythril armor layers");
    }

    private static void checkDiamondSteelTier(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path itemTex = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures/item");
        Path recipeDir = repoRoot.resolve("src/generated/resources/data/katzencraftmetals/recipe");
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, lookup);

        for (String tool : List.of("sword", "pickaxe", "axe", "shovel", "hoe")) {
            var id = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "diamond_steel_" + tool);
            Item item = BuiltInRegistries.ITEM.getOptional(id)
                    .orElseThrow(() -> new AssertionError("Missing Diamond Steel tool: " + id));
            var repair = CatoRepairConfig.get(item);
            check(repair != null && repair.material() == Items.DIAMOND,
                    "Diamond Steel custom anvil repair uses Diamond: " + id);

            Path dsPng = itemTex.resolve("diamond_steel_" + tool + ".png");
            Path sPng = itemTex.resolve("steel_" + tool + ".png");
            var img = javax.imageio.ImageIO.read(dsPng.toFile());
            check(img != null && img.getWidth() == 16 && img.getHeight() == 16, dsPng.getFileName() + " is 16x16");
            check(!java.util.Arrays.equals(Files.readAllBytes(dsPng), Files.readAllBytes(sPng)),
                    dsPng.getFileName() + " has distinct diamond-tipped pixels from " + sPng.getFileName());

            var recipeJson = JsonParser.parseString(Files.readString(
                    recipeDir.resolve("diamond_steel_" + tool + ".json"))).getAsJsonObject();
            net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, recipeJson).getOrThrow();
        }

        // Verify exact progression gates: Steel=5, Diamond Steel=6, Platinum=5, Netherite=6, Mythril=7.
        check(net.chriskatze.katzencraftmetals.metal.MetalEquipmentProfiles.STEEL.miningLevel() == 5,
                "Steel capability is 5");
        check(net.chriskatze.katzencraftmetals.metal.MetalEquipmentProfiles.DIAMOND_STEEL.miningLevel() == 6,
                "Diamond Steel capability is 6");
        check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(ModBlocks.PLATINUM_ORE.get()) == 5,
                "Platinum Ore requires level 5 (Steel)");
        check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(Blocks.ANCIENT_DEBRIS) == 6,
                "Netherite Ore requires level 6 (Diamond Steel)");
        check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(ModBlocks.MYTHRIL_ORE.get()) == 7,
                "Mythril Ore requires level 7 (Netherite)");
    }

    private static void checkBronzeMetal(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path texRoot = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures");
        Path genData = repoRoot.resolve("src/generated/resources/data");
        Path recipeDir = genData.resolve("katzencraftmetals/recipe");
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, lookup);

        var bronzeId = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "bronze");
        var bronzeDef = net.chriskatze.katzencraftmetals.metal.MetalCatalog.get(bronzeId)
                .orElseThrow(() -> new AssertionError("Missing Bronze in MetalCatalog"));
        check(net.chriskatze.katzencraftmetals.metal.MetalCatalog.values().get(7) == bronzeDef,
                "Bronze appended at MetalCatalog index 7");
        check(net.chriskatze.katzencraftmetals.metal.ModMoltenMetals.getSyncId(bronzeId) == 7,
                "Bronze syncId == 7");
        check(bronzeDef.equipment() == null, "Bronze has no tools/armor");

        check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(ModBlocks.BRONZE_BLOCK.get())
                == net.chriskatze.katzencraftmetals.config.MiningLevels.STONE, "bronze_block requires Stone (3)");
        for (String suffix : List.of("cut_bronze_block", "cut_bronze_stairs", "cut_bronze_slab",
                "bronze_door", "bronze_trapdoor", "bronze_chain", "bronze_lantern",
                "bronze_ladder", "bronze_button", "bronze_lever")) {
            var id = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", suffix);
            Block b = BuiltInRegistries.BLOCK.getOptional(id)
                    .orElseThrow(() -> new AssertionError("Missing Bronze block: " + id));
            check(BuiltInRegistries.ITEM.getOptional(id).isPresent(), "Missing Bronze block item: " + id);
            check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(b)
                    == net.chriskatze.katzencraftmetals.config.MiningLevels.STONE,
                    id + " requires Stone (3)");
            var recipeJson = JsonParser.parseString(Files.readString(recipeDir.resolve(suffix + ".json"))).getAsJsonObject();
            net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, recipeJson).getOrThrow();
        }
        check(ModBlocks.BRONZE_CHAIN.get().defaultBlockState().getSoundType() == net.minecraft.world.level.block.SoundType.CHAIN,
                "bronze_chain uses SoundType.CHAIN");
        check(ModBlocks.BRONZE_LADDER.get().defaultBlockState().getSoundType() == net.minecraft.world.level.block.SoundType.COPPER,
                "bronze_ladder uses SoundType.COPPER");
        check(ModBlocks.BRONZE_LANTERN.get().defaultBlockState().getSoundType() == net.minecraft.world.level.block.SoundType.LANTERN
                && ModBlocks.BRONZE_LANTERN.get().defaultBlockState().getLightEmission() == 15,
                "bronze_lantern uses SoundType.LANTERN and emits light 15");

        var alloyJson = JsonParser.parseString(Files.readString(recipeDir.resolve("foundry_alloy/bronze.json"))).getAsJsonObject();
        net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, alloyJson).getOrThrow();
        check(alloyJson.get("output_metal").getAsString().equals("katzencraftmetals:bronze")
                && alloyJson.get("output_amount").getAsInt() == 6, "Bronze alloy outputs 6 units of katzencraftmetals:bronze");

        for (String tex16 : List.of(
                "item/bronze_ingot.png", "item/bronze_nugget.png", "item/bronze_door.png",
                "item/bronze_chain.png", "item/bronze_lantern.png",
                "block/bronze_block.png", "block/foundry_table_ingot_bronze.png",
                "block/cut_bronze_block.png", "block/bronze_door_top.png", "block/bronze_door_bottom.png",
                "block/bronze_trapdoor.png", "block/bronze_chain.png",
                "block/bronze_ladder.png", "block/bronze_lever.png")) {
            var img = javax.imageio.ImageIO.read(texRoot.resolve(tex16).toFile());
            check(img != null && img.getWidth() == 16 && img.getHeight() == 16, tex16 + " is 16x16");
        }
        var moltenBronze = javax.imageio.ImageIO.read(texRoot.resolve("block/molten_bronze.png").toFile());
        check(moltenBronze != null && moltenBronze.getWidth() == 16 && moltenBronze.getHeight() == 320,
                "block/molten_bronze.png is 16x320");
        check(Files.exists(texRoot.resolve("block/molten_bronze.png.mcmeta")), "block/molten_bronze.png.mcmeta exists");
        var bronzeLantern = javax.imageio.ImageIO.read(texRoot.resolve("block/bronze_lantern.png").toFile());
        check(bronzeLantern != null && bronzeLantern.getWidth() == 16 && bronzeLantern.getHeight() == 48,
                "block/bronze_lantern.png is 16x48");
        check(Files.exists(texRoot.resolve("block/bronze_lantern.png.mcmeta")), "block/bronze_lantern.png.mcmeta exists");
    }

    private static void checkFiveNewMetals(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path texRoot = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures");
        Path recipeDir = repoRoot.resolve("src/generated/resources/data/katzencraftmetals/recipe");
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, lookup);

        var expected = List.of("adamantium", "mandervillium", "tin", "silver", "whitegold");
        for (int i = 0; i < expected.size(); i++) {
            String m = expected.get(i);
            var id = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", m);
            var def = net.chriskatze.katzencraftmetals.metal.MetalCatalog.get(id)
                    .orElseThrow(() -> new AssertionError("Missing catalog metal: " + m));
            int expectedIdx = 8 + i;
            check(net.chriskatze.katzencraftmetals.metal.MetalCatalog.values().get(expectedIdx) == def,
                    m + " appended at index " + expectedIdx);
            check(net.chriskatze.katzencraftmetals.metal.ModMoltenMetals.getSyncId(id) == expectedIdx,
                    m + " syncId == " + expectedIdx);
            if (!m.equals("silver")) check(def.equipment() == null, m + " has no equipment");

            int req = switch (m) {
                case "adamantium", "mandervillium" -> net.chriskatze.katzencraftmetals.config.MiningLevels.STEEL;
                case "tin" -> net.chriskatze.katzencraftmetals.config.MiningLevels.STONE;
                default -> net.chriskatze.katzencraftmetals.config.MiningLevels.IRON;
            };
            var storage = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", m + "_block"))
                    .orElseThrow(() -> new AssertionError("Missing storage block: " + m));
            check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(storage) == req, m + "_block mining level");

            for (String suffix : List.of("cut_%s_block", "cut_%s_stairs", "cut_%s_slab",
                    "%s_door", "%s_trapdoor", "%s_chain", "%s_lantern", "%s_ladder", "%s_button", "%s_lever")) {
                String path = suffix.formatted(m);
                Block b = BuiltInRegistries.BLOCK.getOptional(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", path))
                        .orElseThrow(() -> new AssertionError("Missing block: " + path));
                check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(b) == req, path + " mining level");
                var recipeJson = JsonParser.parseString(Files.readString(recipeDir.resolve(path + ".json"))).getAsJsonObject();
                net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, recipeJson).getOrThrow();
            }

            var molten = javax.imageio.ImageIO.read(texRoot.resolve("block/molten_" + m + ".png").toFile());
            check(molten != null && molten.getWidth() == 16 && molten.getHeight() == 320, "molten_" + m + ".png is 16x320");
            check(Files.exists(texRoot.resolve("block/molten_" + m + ".png.mcmeta")), "molten_" + m + ".png.mcmeta exists");
            var lan = javax.imageio.ImageIO.read(texRoot.resolve("block/" + m + "_lantern.png").toFile());
            check(lan != null && lan.getWidth() == 16 && lan.getHeight() == 48, m + "_lantern.png is 16x48");
            check(Files.exists(texRoot.resolve("block/" + m + "_lantern.png.mcmeta")), m + "_lantern.png.mcmeta exists");
            for (String t16 : List.of("item/" + m + "_ingot.png", "item/" + m + "_nugget.png",
                    "item/" + m + "_door.png", "item/" + m + "_chain.png", "item/" + m + "_lantern.png",
                    "block/" + m + "_block.png", "block/foundry_table_ingot_" + m + ".png",
                    "block/cut_" + m + "_block.png", "block/" + m + "_door_top.png", "block/" + m + "_door_bottom.png",
                    "block/" + m + "_trapdoor.png", "block/" + m + "_chain.png",
                    "block/" + m + "_ladder.png", "block/" + m + "_lever.png")) {
                var img = javax.imageio.ImageIO.read(texRoot.resolve(t16).toFile());
                check(img != null && img.getWidth() == 16 && img.getHeight() == 16, t16 + " is 16x16");
            }
        }

        // Alloys: Tin (Iron + Copper) & White Gold (Gold + Silver)
        for (String alloy : List.of("tin", "whitegold")) {
            var alloyJson = JsonParser.parseString(Files.readString(recipeDir.resolve("foundry_alloy/" + alloy + ".json"))).getAsJsonObject();
            net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, alloyJson).getOrThrow();
            check(alloyJson.get("output_metal").getAsString().equals("katzencraftmetals:" + alloy)
                    && alloyJson.get("output_amount").getAsInt() == 6, alloy + " alloy output");
        }

        // Ore checks: Adamantium (4), Mandervillium (4, half frequency of Platinum), Silver (2, Overworld only)
        check(ModBlocks.MANDERVILLIUM_ORE.get().defaultBlockState() != null && ModBlocks.SILVER_ORE.get().defaultBlockState() != null, "Ores registered");
        var adamDef = net.chriskatze.katzencraftmetals.metal.MetalCatalog.get(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "adamantium")).orElseThrow();
        var mandDef = net.chriskatze.katzencraftmetals.metal.MetalCatalog.get(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "mandervillium")).orElseThrow();
        var silvDef = net.chriskatze.katzencraftmetals.metal.MetalCatalog.get(ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "silver")).orElseThrow();
        check(adamDef.oreGeneration().size() == 4 && mandDef.oreGeneration().size() == 4 && silvDef.oreGeneration().size() == 2,
                "Expected ore dimension counts: Adamantium=4, Mandervillium=4, Silver=2");
        check(mandDef.oreGeneration().getFirst().attemptsPerChunk() * 2 == 6
                && adamDef.oreGeneration().getFirst().attemptsPerChunk() == 5,
                "Mandervillium sparser than Adamantium/Platinum");

        // Silver Gold-equivalent equipment & armor layers
        for (String part : List.of("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots")) {
            var id = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "silver_" + part);
            Item item = BuiltInRegistries.ITEM.getOptional(id).orElseThrow(() -> new AssertionError("Missing Silver gear: " + id));
            var rep = CatoRepairConfig.get(item);
            check(rep != null && rep.material() == ModItems.SILVER_INGOT.get(), "Silver anvil repair: " + id);
            var img = javax.imageio.ImageIO.read(texRoot.resolve("item/silver_" + part + ".png").toFile());
            check(img != null && img.getWidth() == 16 && img.getHeight() == 16, "silver_" + part + ".png is 16x16");
        }
        check(ModItems.SILVER_PICKAXE.get().getDefaultInstance().getMaxDamage() == 32, "Silver pickaxe durability == Gold (32)");
        check(ModItems.SILVER_CHESTPLATE.get().getDefaultInstance().getMaxDamage() == 112, "Silver chestplate durability == Gold (112)");
        for (int layer = 1; layer <= 2; layer++) {
            var img = javax.imageio.ImageIO.read(texRoot.resolve("models/armor/silver_layer_" + layer + ".png").toFile());
            check(img != null && img.getWidth() == 64 && img.getHeight() == 32, "silver_layer_" + layer + ".png is 64x32");
        }
    }

    private static void checkGemstoneSystem(HolderLookup.Provider lookup) throws Exception {
        Path repoRoot = Path.of(System.getProperty("katzencraft.equipment.root"));
        Path texRoot = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/textures");
        Path genAssets = repoRoot.resolve("src/generated/resources/assets/katzencraftmetals");
        Path genData = repoRoot.resolve("src/generated/resources/data/katzencraftmetals");
        var ops = net.minecraft.resources.RegistryOps.create(com.mojang.serialization.JsonOps.INSTANCE, lookup);

        check(net.chriskatze.katzencraftmetals.gem.GemType.values().length == 11, "11 registered gemstone types");
        check(net.chriskatze.katzencraftmetals.gem.GemType.DIAMOND.gemItem() == Items.DIAMOND, "Diamond drops vanilla diamond");
        check(net.chriskatze.katzencraftmetals.gem.GemType.EMERALD.gemItem() == Items.EMERALD, "Emerald drops vanilla emerald");
        check(net.chriskatze.katzencraftmetals.gem.GemType.AMETHYST.gemItem() == Items.AMETHYST_SHARD, "Amethyst drops vanilla amethyst_shard");

        var mcLang = JsonParser.parseString(Files.readString(repoRoot.resolve("src/main/resources/assets/minecraft/lang/en_us.json"))).getAsJsonObject();
        check("Amethyst".equals(mcLang.get("item.minecraft.amethyst_shard").getAsString()), "Amethyst Shard renamed to Amethyst");

        for (var shape : net.chriskatze.katzencraftmetals.gem.GemType.CrystalShape.values()) {
            for (String suffix : List.of("", "_v1", "_v2", "_v3", "_v4")) {
                Path p = repoRoot.resolve("src/main/resources/assets/katzencraftmetals/models/" + shape.parentModel() + suffix + ".json");
                check(Files.exists(p), "3D parent model exists: " + p.getFileName());
                String json = Files.readString(p);
                check(!json.contains("base_plinth") && !json.contains("base_bed")
                        && !json.contains("base_seat") && !json.contains("base_cluster"),
                        "No flat square base platform in " + p.getFileName());
            }
        }

        for (var gem : net.chriskatze.katzencraftmetals.gem.GemType.values()) {
            var crystal = net.chriskatze.katzencraftmetals.gem.ModGems.crystal(gem);
            var wild = net.chriskatze.katzencraftmetals.gem.ModGems.wildFlower(gem);
            var cult = net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedFlower(gem);

            check(net.chriskatze.katzencraftmetals.config.BlockRequirements.getRequirement(crystal)
                    == net.chriskatze.katzencraftmetals.config.MiningLevels.STONE, gem.id() + "_crystal requires Stone (3)");
            check(!(wild instanceof net.minecraft.world.level.block.BonemealableBlock)
                    && !(cult instanceof net.minecraft.world.level.block.BonemealableBlock), gem.id() + " flowers ignore Bone Meal");

            Path bsPath = genAssets.resolve("blockstates/" + gem.id() + "_crystal.json");
            check(Files.exists(bsPath), gem.id() + "_crystal blockstate");
            String bsJson = Files.readString(bsPath);
            check(bsJson.contains(gem.id() + "_crystal\"")
                    && bsJson.contains(gem.id() + "_crystal_v1")
                    && bsJson.contains(gem.id() + "_crystal_v2")
                    && bsJson.contains(gem.id() + "_crystal_v3")
                    && bsJson.contains(gem.id() + "_crystal_v4")
                    && bsJson.contains("variant=4")
                    && crystal.defaultBlockState().hasProperty(net.chriskatze.katzencraftmetals.gem.GemCrystalBlock.VARIANT),
                    gem.id() + "_crystal blockstate includes all 5 randomized variants");
            check(Files.exists(genAssets.resolve("models/block/" + gem.id() + "_crystal.json")), gem.id() + "_crystal block model");
            check(Files.exists(genAssets.resolve("models/block/" + gem.id() + "_crystal_v1.json")), gem.id() + "_crystal_v1 block model");
            check(Files.exists(genAssets.resolve("models/block/" + gem.id() + "_crystal_v2.json")), gem.id() + "_crystal_v2 block model");
            check(Files.exists(genAssets.resolve("models/block/" + gem.id() + "_crystal_v3.json")), gem.id() + "_crystal_v3 block model");
            check(Files.exists(genAssets.resolve("models/block/" + gem.id() + "_crystal_v4.json")), gem.id() + "_crystal_v4 block model");
            check(Files.exists(genAssets.resolve("models/item/" + gem.id() + "_crystal.json")), gem.id() + "_crystal 3D item model");
            check(Files.exists(texRoot.resolve("block/" + gem.id() + "_crystal.png")), gem.id() + "_crystal.png texture");

            var recipeJson = JsonParser.parseString(Files.readString(
                    genData.resolve("recipe/" + gem.id() + "_flower_seed.json"))).getAsJsonObject();
            net.minecraft.world.item.crafting.Recipe.CODEC.parse(ops, recipeJson).getOrThrow();
        }

        // Verify ore bonus gem loot tables & Gold Ore Citrine GLMs
        check(Files.readString(genData.resolve("loot_table/blocks/adamantium_ore.json")).contains("minecraft:emerald")
                && Files.readString(genData.resolve("loot_table/blocks/adamantium_ore.json")).contains("katzencraftmetals:jade_gem"),
                "Adamantium ore drops Emerald + Jade");
        check(Files.readString(genData.resolve("loot_table/blocks/mythril_ore.json")).contains("katzencraftmetals:aquamarine_gem")
                && Files.readString(genData.resolve("loot_table/blocks/mythril_ore.json")).contains("katzencraftmetals:sapphire_gem"),
                "Mythril ore drops Aquamarine + Sapphire");
        check(Files.readString(genData.resolve("loot_table/blocks/mandervillium_ore.json")).contains("katzencraftmetals:topaz_gem"),
                "Mandervillium ore drops Topaz");
        check(Files.readString(genData.resolve("loot_table/blocks/silver_ore.json")).contains("katzencraftmetals:opal_gem")
                && Files.readString(genData.resolve("loot_table/blocks/silver_ore.json")).contains("katzencraftmetals:onyx_gem"),
                "Silver ore drops Opal + Onyx");
        check(Files.readString(genData.resolve("loot_table/blocks/platinum_ore.json")).contains("katzencraftmetals:tourmaline_gem")
                && Files.readString(genData.resolve("loot_table/blocks/platinum_ore.json")).contains("minecraft:amethyst_shard"),
                "Platinum ore drops Tourmaline + Amethyst");
        check(Files.exists(genData.resolve("loot_modifiers/gold_ore_citrine.json"))
                && Files.exists(genData.resolve("loot_modifiers/deepslate_gold_ore_citrine.json")),
                "Citrine global loot modifiers generated for Gold & Deepslate Gold Ore");

        // Verify crystal drops using real BlockTags bound temporarily, ignoring Silk Touch and Fortune
        var diamondCrystal = net.chriskatze.katzencraftmetals.gem.ModGems.crystal(net.chriskatze.katzencraftmetals.gem.GemType.DIAMOND);
        var enchants = lookup.lookupOrThrow(net.minecraft.core.registries.Registries.ENCHANTMENT);
        var stonePick = new ItemStack(Items.STONE_PICKAXE);
        stonePick.enchant(enchants.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.SILK_TOUCH), 1);
        stonePick.enchant(enchants.getOrThrow(net.minecraft.world.item.enchantment.Enchantments.FORTUNE), 3);
        var f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        var dummyServerLevel = (net.minecraft.server.level.ServerLevel) ((sun.misc.Unsafe) f.get(null))
                .allocateInstance(net.minecraft.server.level.ServerLevel.class);
        var randField = Level.class.getDeclaredField("random");
        randField.setAccessible(true);
        randField.set(dummyServerLevel, RandomSource.create(99));

        Map<net.minecraft.tags.TagKey<Block>, List<net.minecraft.core.Holder<Block>>> savedTags = new HashMap<>();
        BuiltInRegistries.BLOCK.getTags().forEach(p -> savedTags.put(p.getFirst(), p.getSecond().stream().toList()));
        var testTags = new HashMap<>(savedTags);
        testTags.put(net.minecraft.tags.BlockTags.MINEABLE_WITH_PICKAXE, List.of(diamondCrystal.builtInRegistryHolder()));
        testTags.put(net.minecraft.tags.BlockTags.NEEDS_STONE_TOOL, List.of(diamondCrystal.builtInRegistryHolder()));
        testTags.put(net.minecraft.tags.BlockTags.INCORRECT_FOR_WOODEN_TOOL, List.of(diamondCrystal.builtInRegistryHolder()));
        BuiltInRegistries.BLOCK.bindTags(testTags);
        try {
            for (int trial = 0; trial < 32; trial++) {
                var drops = diamondCrystal.defaultBlockState().getDrops(
                        new net.minecraft.world.level.storage.loot.LootParams.Builder(dummyServerLevel)
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, stonePick));
                int gems = drops.stream().filter(s -> s.is(Items.DIAMOND)).mapToInt(ItemStack::getCount).sum();
                boolean droppedBlock = drops.stream().anyMatch(s -> s.is(diamondCrystal.asItem()));
                check(!droppedBlock && gems >= 1 && gems <= 2,
                        "Diamond crystal drops 1..2 gems ignoring Silk Touch and Fortune (got gems=" + gems + ")");
            }
            var woodDrops = diamondCrystal.defaultBlockState().getDrops(
                    new net.minecraft.world.level.storage.loot.LootParams.Builder(dummyServerLevel)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                            .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, new ItemStack(Items.WOODEN_PICKAXE)));
            check(woodDrops.isEmpty(), "Diamond crystal drops nothing with Wooden Pickaxe");
        } finally {
            BuiltInRegistries.BLOCK.bindTags(savedTags);
        }

        // Verify Wild vs Cultivated flower drop contracts
        var wildDiamond = net.chriskatze.katzencraftmetals.gem.ModGems.wildFlower(net.chriskatze.katzencraftmetals.gem.GemType.DIAMOND);
        var cultDiamond = net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedFlower(net.chriskatze.katzencraftmetals.gem.GemType.DIAMOND);
        var flowerLoot = new net.minecraft.world.level.storage.loot.LootParams.Builder(dummyServerLevel)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.ORIGIN, net.minecraft.world.phys.Vec3.ZERO)
                .withParameter(net.minecraft.world.level.storage.loot.parameters.LootContextParams.TOOL, ItemStack.EMPTY);
        check(wildDiamond.defaultBlockState().setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 0).getDrops(flowerLoot).isEmpty(),
                "Immature Wild Flower drops nothing");
        check(wildDiamond.defaultBlockState().setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 3).getDrops(flowerLoot)
                .stream().anyMatch(s -> s.is(Items.DIAMOND)), "Mature Wild Flower drops gem");
        var cultSeed = net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedSeed(net.chriskatze.katzencraftmetals.gem.GemType.DIAMOND);
        check(cultDiamond.defaultBlockState().setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 0).getDrops(flowerLoot)
                .stream().anyMatch(s -> s.is(cultSeed)), "Immature Cultivated Flower always drops seed");
        var cultMatureDrops = cultDiamond.defaultBlockState().setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 3).getDrops(flowerLoot);
        check(cultMatureDrops.stream().anyMatch(s -> s.is(cultSeed)) && cultMatureDrops.stream().anyMatch(s -> s.is(Items.DIAMOND)),
                "Mature Cultivated Flower drops both seed and gem when broken");
        check(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.isDouble(3)
                && wildDiamond.defaultBlockState().setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 3)
                        .setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER)
                        .getDrops(flowerLoot).isEmpty()
                && cultDiamond.defaultBlockState().setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 3)
                        .setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER)
                        .getDrops(flowerLoot).isEmpty(),
                "Double-high upper flower half drops nothing to prevent duplication");
        var age2Upper = cultDiamond.defaultBlockState()
                .setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 2)
                .setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.UPPER);
        var age3Lower = cultDiamond.defaultBlockState()
                .setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.AGE, 3)
                .setValue(net.chriskatze.katzencraftmetals.gem.AbstractGemFlowerBlock.HALF, net.minecraft.world.level.block.state.properties.DoubleBlockHalf.LOWER);
        var age0Lower = cultDiamond.defaultBlockState();
        var flowerWorld = alloyWorld(lookup, null);
        flowerWorld.blocks.put(BlockPos.ZERO, age3Lower);
        check(!age2Upper.updateShape(net.minecraft.core.Direction.DOWN, age3Lower, flowerWorld, BlockPos.ZERO.above(), BlockPos.ZERO).isAir()
                && age2Upper.updateShape(net.minecraft.core.Direction.DOWN, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), flowerWorld, BlockPos.ZERO.above(), BlockPos.ZERO).isAir()
                && age2Upper.updateShape(net.minecraft.core.Direction.DOWN, age0Lower, flowerWorld, BlockPos.ZERO.above(), BlockPos.ZERO).isAir(),
                "Double-high upper flower survives ripening (age 2->3) below while breaking when lower is removed or reset");
        check(net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig.cultivatedFlowerExtraSeedChance() == 0.20D
                && net.chriskatze.katzencraftmetals.config.KatzencraftCommonConfig.crystalCoreDropChance() == 0.10D,
                "Gem config defaults loaded safely");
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
