package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.world.level.block.Block;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> lookupProvider) {
        super(output, lookupProvider);
    }

    @Override
    protected void buildRecipes(RecipeOutput recipeOutput) {

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.FOUNDRY_CONTROLLER.get())
                .pattern("DDD").pattern("DFD").pattern("DDD")
                .define('D', FoundryRecipeIngredients.DEEPSLATE).define('F', Items.FURNACE)
                .unlockedBy("has_deepslate", has(FoundryRecipeIngredients.DEEPSLATE)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.FOUNDRY_TANK.get())
                .pattern(" D ").pattern("DGD").pattern(" D ")
                .define('D', FoundryRecipeIngredients.DEEPSLATE).define('G', Items.GLASS)
                .unlockedBy("has_deepslate", has(FoundryRecipeIngredients.DEEPSLATE)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.FOUNDRY_TABLE.get())
                .pattern("S S").pattern("DDD").pattern("DPD")
                .define('S', Items.SMOOTH_STONE_SLAB).define('D', FoundryRecipeIngredients.DEEPSLATE)
                .define('P', net.minecraft.tags.ItemTags.PLANKS)
                .unlockedBy("has_deepslate", has(FoundryRecipeIngredients.DEEPSLATE)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.FOUNDRY_BASIN.get())
                .pattern("D D").pattern("D D").pattern("DDD")
                .define('D', FoundryRecipeIngredients.DEEPSLATE)
                .unlockedBy("has_deepslate", has(FoundryRecipeIngredients.DEEPSLATE)).save(recipeOutput);

        net.minecraft.data.recipes.ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE,ModBlocks.FOUNDRY_LEVER.get())
                .requires(Items.LEVER).requires(FoundryRecipeIngredients.DEEPSLATE)
                .unlockedBy("has_lever",has(Items.LEVER)).save(recipeOutput);
        net.minecraft.data.recipes.ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE,ModBlocks.FOUNDRY_BUTTON.get())
                .requires(Items.STONE_BUTTON).requires(FoundryRecipeIngredients.DEEPSLATE)
                .unlockedBy("has_button",has(Items.STONE_BUTTON)).save(recipeOutput);
        ModFoundryRecipeProvider.build(recipeOutput);
        ModMetalRecipeProvider.build(recipeOutput);
        ModEquipmentRecipeProvider.build(recipeOutput);

        for (var gem : net.chriskatze.katzencraftmetals.gem.GemType.values()) {
            net.minecraft.data.recipes.ShapelessRecipeBuilder.shapeless(
                            RecipeCategory.MISC,
                            net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedSeed(gem)
                    )
                    .requires(net.chriskatze.katzencraftmetals.gem.ModGems.wildSeed(gem))
                    .requires(net.chriskatze.katzencraftmetals.gem.ModGems.crystalCore(gem))
                    .unlockedBy("has_" + gem.id() + "_wild_seed", has(net.chriskatze.katzencraftmetals.gem.ModGems.wildSeed(gem)))
                    .unlockedBy("has_" + gem.id() + "_crystal_core", has(net.chriskatze.katzencraftmetals.gem.ModGems.crystalCore(gem)))
                    .save(recipeOutput);
        }

        // =========================
        // BLAST FURNACE - BUILDING MATERIALS
        // =========================

        // Sand -> Glass
        oreBlasting(recipeOutput,
                Items.SAND,
                RecipeCategory.BUILDING_BLOCKS,
                Items.GLASS,
                0.1f,
                100,
                "glass");

        oreBlasting(recipeOutput,
                Items.RED_SAND,
                RecipeCategory.BUILDING_BLOCKS,
                Items.GLASS,
                0.1f,
                100,
                "glass");

        // Cobblestone -> Stone
        oreBlasting(recipeOutput,
                Items.COBBLESTONE,
                RecipeCategory.BUILDING_BLOCKS,
                Items.STONE,
                0.1f,
                100,
                "stone");

        // Stone -> Smooth Stone
        oreBlasting(recipeOutput,
                Items.STONE,
                RecipeCategory.BUILDING_BLOCKS,
                Items.SMOOTH_STONE,
                0.1f,
                100,
                "smooth_stone");

        // Sandstone -> Smooth Sandstone
        oreBlasting(recipeOutput,
                Items.SANDSTONE,
                RecipeCategory.BUILDING_BLOCKS,
                Items.SMOOTH_SANDSTONE,
                0.1f,
                100,
                "smooth_sandstone");

        // Red Sandstone -> Smooth Red Sandstone
        oreBlasting(recipeOutput,
                Items.RED_SANDSTONE,
                RecipeCategory.BUILDING_BLOCKS,
                Items.SMOOTH_RED_SANDSTONE,
                0.1f,
                100,
                "smooth_red_sandstone");

        // Quartz Block -> Smooth Quartz
        oreBlasting(recipeOutput,
                Items.QUARTZ_BLOCK,
                RecipeCategory.BUILDING_BLOCKS,
                Items.SMOOTH_QUARTZ,
                0.1f,
                100,
                "smooth_quartz");

        // Netherrack -> Nether Brick
        oreBlasting(recipeOutput,
                Items.NETHERRACK,
                RecipeCategory.BUILDING_BLOCKS,
                Items.NETHER_BRICK,
                0.1f,
                100,
                "nether_brick");

        // Stone Bricks -> Cracked Stone Bricks
        oreBlasting(recipeOutput,
                Items.STONE_BRICKS,
                RecipeCategory.BUILDING_BLOCKS,
                Items.CRACKED_STONE_BRICKS,
                0.1f,
                100,
                "cracked_stone_bricks");

        // Nether Bricks -> Cracked Nether Bricks
        oreBlasting(recipeOutput,
                Items.NETHER_BRICKS,
                RecipeCategory.BUILDING_BLOCKS,
                Items.CRACKED_NETHER_BRICKS,
                0.1f,
                100,
                "cracked_nether_bricks");

        // Deepslate Bricks -> Cracked Deepslate Bricks
        oreBlasting(recipeOutput,
                Items.DEEPSLATE_BRICKS,
                RecipeCategory.BUILDING_BLOCKS,
                Items.CRACKED_DEEPSLATE_BRICKS,
                0.1f,
                100,
                "cracked_deepslate_bricks");

        // Deepslate Tiles -> Cracked Deepslate Tiles
        oreBlasting(recipeOutput,
                Items.DEEPSLATE_TILES,
                RecipeCategory.BUILDING_BLOCKS,
                Items.CRACKED_DEEPSLATE_TILES,
                0.1f,
                100,
                "cracked_deepslate_tiles");

        // Polished Blackstone Bricks -> Cracked Polished Blackstone Bricks
        oreBlasting(recipeOutput,
                Items.POLISHED_BLACKSTONE_BRICKS,
                RecipeCategory.BUILDING_BLOCKS,
                Items.CRACKED_POLISHED_BLACKSTONE_BRICKS,
                0.1f,
                100,
                "cracked_polished_blackstone_bricks");

        // =========================
        // CUT BUILDING BLOCK FAMILIES
        // =========================

        cutBlockFamily(
                recipeOutput,
                ModBlocks.STEEL_BLOCK.get(),
                ModBlocks.CUT_STEEL_BLOCK.get(),
                ModBlocks.CUT_STEEL_STAIRS.get(),
                ModBlocks.CUT_STEEL_SLAB.get(),
                "steel"
        );
        cutBlockFamily(recipeOutput, net.minecraft.world.level.block.Blocks.GOLD_BLOCK,
                ModBlocks.CUT_GOLD_BLOCK.get(), ModBlocks.CUT_GOLD_STAIRS.get(), ModBlocks.CUT_GOLD_SLAB.get(), "gold");
        cutBlockFamily(recipeOutput, ModBlocks.PLATINUM_BLOCK.get(),
                ModBlocks.CUT_PLATINUM_BLOCK.get(), ModBlocks.CUT_PLATINUM_STAIRS.get(), ModBlocks.CUT_PLATINUM_SLAB.get(), "platinum");
        cutBlockFamily(recipeOutput, net.minecraft.world.level.block.Blocks.NETHERITE_BLOCK,
                ModBlocks.CUT_NETHERITE_BLOCK.get(), ModBlocks.CUT_NETHERITE_STAIRS.get(), ModBlocks.CUT_NETHERITE_SLAB.get(), "netherite");
        cutBlockFamily(recipeOutput, ModBlocks.MYTHRIL_BLOCK.get(),
                ModBlocks.CUT_MYTHRIL_BLOCK.get(), ModBlocks.CUT_MYTHRIL_STAIRS.get(), ModBlocks.CUT_MYTHRIL_SLAB.get(), "mythril");
        cutBlockFamily(recipeOutput, ModBlocks.BRONZE_BLOCK.get(),
                ModBlocks.CUT_BRONZE_BLOCK.get(), ModBlocks.CUT_BRONZE_STAIRS.get(), ModBlocks.CUT_BRONZE_SLAB.get(), "bronze");
        cutBlockFamily(recipeOutput, ModBlocks.ADAMANTIUM_BLOCK.get(),
                ModBlocks.CUT_ADAMANTIUM_BLOCK.get(), ModBlocks.CUT_ADAMANTIUM_STAIRS.get(), ModBlocks.CUT_ADAMANTIUM_SLAB.get(), "adamantium");
        cutBlockFamily(recipeOutput, ModBlocks.MANDERVILLIUM_BLOCK.get(),
                ModBlocks.CUT_MANDERVILLIUM_BLOCK.get(), ModBlocks.CUT_MANDERVILLIUM_STAIRS.get(), ModBlocks.CUT_MANDERVILLIUM_SLAB.get(), "mandervillium");
        cutBlockFamily(recipeOutput, ModBlocks.TIN_BLOCK.get(),
                ModBlocks.CUT_TIN_BLOCK.get(), ModBlocks.CUT_TIN_STAIRS.get(), ModBlocks.CUT_TIN_SLAB.get(), "tin");
        cutBlockFamily(recipeOutput, ModBlocks.SILVER_BLOCK.get(),
                ModBlocks.CUT_SILVER_BLOCK.get(), ModBlocks.CUT_SILVER_STAIRS.get(), ModBlocks.CUT_SILVER_SLAB.get(), "silver");
        cutBlockFamily(recipeOutput, ModBlocks.WHITEGOLD_BLOCK.get(),
                ModBlocks.CUT_WHITEGOLD_BLOCK.get(), ModBlocks.CUT_WHITEGOLD_STAIRS.get(), ModBlocks.CUT_WHITEGOLD_SLAB.get(), "whitegold");

        steelBuildingAndHorseRecipes(recipeOutput);
        metalDecorativeRecipes(recipeOutput, "gold", Items.GOLD_INGOT, Items.GOLD_NUGGET,
                ModBlocks.GOLD_DOOR.get(), ModBlocks.GOLD_TRAPDOOR.get(), ModBlocks.GOLD_CHAIN.get(),
                ModBlocks.GOLD_LANTERN.get(), ModBlocks.GOLD_LADDER.get(), ModBlocks.GOLD_BUTTON.get(), ModBlocks.GOLD_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "platinum", ModItems.PLATINUM_INGOT.get(), ModItems.PLATINUM_NUGGET.get(),
                ModBlocks.PLATINUM_DOOR.get(), ModBlocks.PLATINUM_TRAPDOOR.get(), ModBlocks.PLATINUM_CHAIN.get(),
                ModBlocks.PLATINUM_LANTERN.get(), ModBlocks.PLATINUM_LADDER.get(), ModBlocks.PLATINUM_BUTTON.get(), ModBlocks.PLATINUM_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "netherite", Items.NETHERITE_INGOT, ModItems.NETHERITE_NUGGET.get(),
                ModBlocks.NETHERITE_DOOR.get(), ModBlocks.NETHERITE_TRAPDOOR.get(), ModBlocks.NETHERITE_CHAIN.get(),
                ModBlocks.NETHERITE_LANTERN.get(), ModBlocks.NETHERITE_LADDER.get(), ModBlocks.NETHERITE_BUTTON.get(), ModBlocks.NETHERITE_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "mythril", ModItems.MYTHRIL_INGOT.get(), ModItems.MYTHRIL_NUGGET.get(),
                ModBlocks.MYTHRIL_DOOR.get(), ModBlocks.MYTHRIL_TRAPDOOR.get(), ModBlocks.MYTHRIL_CHAIN.get(),
                ModBlocks.MYTHRIL_LANTERN.get(), ModBlocks.MYTHRIL_LADDER.get(), ModBlocks.MYTHRIL_BUTTON.get(), ModBlocks.MYTHRIL_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "bronze", ModItems.BRONZE_INGOT.get(), ModItems.BRONZE_NUGGET.get(),
                ModBlocks.BRONZE_DOOR.get(), ModBlocks.BRONZE_TRAPDOOR.get(), ModBlocks.BRONZE_CHAIN.get(),
                ModBlocks.BRONZE_LANTERN.get(), ModBlocks.BRONZE_LADDER.get(), ModBlocks.BRONZE_BUTTON.get(), ModBlocks.BRONZE_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "adamantium", ModItems.ADAMANTIUM_INGOT.get(), ModItems.ADAMANTIUM_NUGGET.get(),
                ModBlocks.ADAMANTIUM_DOOR.get(), ModBlocks.ADAMANTIUM_TRAPDOOR.get(), ModBlocks.ADAMANTIUM_CHAIN.get(),
                ModBlocks.ADAMANTIUM_LANTERN.get(), ModBlocks.ADAMANTIUM_LADDER.get(), ModBlocks.ADAMANTIUM_BUTTON.get(), ModBlocks.ADAMANTIUM_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "mandervillium", ModItems.MANDERVILLIUM_INGOT.get(), ModItems.MANDERVILLIUM_NUGGET.get(),
                ModBlocks.MANDERVILLIUM_DOOR.get(), ModBlocks.MANDERVILLIUM_TRAPDOOR.get(), ModBlocks.MANDERVILLIUM_CHAIN.get(),
                ModBlocks.MANDERVILLIUM_LANTERN.get(), ModBlocks.MANDERVILLIUM_LADDER.get(), ModBlocks.MANDERVILLIUM_BUTTON.get(), ModBlocks.MANDERVILLIUM_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "tin", ModItems.TIN_INGOT.get(), ModItems.TIN_NUGGET.get(),
                ModBlocks.TIN_DOOR.get(), ModBlocks.TIN_TRAPDOOR.get(), ModBlocks.TIN_CHAIN.get(),
                ModBlocks.TIN_LANTERN.get(), ModBlocks.TIN_LADDER.get(), ModBlocks.TIN_BUTTON.get(), ModBlocks.TIN_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "silver", ModItems.SILVER_INGOT.get(), ModItems.SILVER_NUGGET.get(),
                ModBlocks.SILVER_DOOR.get(), ModBlocks.SILVER_TRAPDOOR.get(), ModBlocks.SILVER_CHAIN.get(),
                ModBlocks.SILVER_LANTERN.get(), ModBlocks.SILVER_LADDER.get(), ModBlocks.SILVER_BUTTON.get(), ModBlocks.SILVER_LEVER.get());
        metalDecorativeRecipes(recipeOutput, "whitegold", ModItems.WHITEGOLD_INGOT.get(), ModItems.WHITEGOLD_NUGGET.get(),
                ModBlocks.WHITEGOLD_DOOR.get(), ModBlocks.WHITEGOLD_TRAPDOOR.get(), ModBlocks.WHITEGOLD_CHAIN.get(),
                ModBlocks.WHITEGOLD_LANTERN.get(), ModBlocks.WHITEGOLD_LADDER.get(), ModBlocks.WHITEGOLD_BUTTON.get(), ModBlocks.WHITEGOLD_LEVER.get());
    }

    private void steelBuildingAndHorseRecipes(RecipeOutput recipeOutput) {
        var steelIngot = ModItems.STEEL_INGOT.get();
        var steelNugget = ModItems.STEEL_NUGGET.get();

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.STEEL_DOOR.get(), 3)
                .pattern("SS")
                .pattern("SS")
                .pattern("SS")
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.STEEL_TRAPDOOR.get())
                .pattern("SS")
                .pattern("SS")
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.STEEL_BARS.get(), 16)
                .pattern("SSS")
                .pattern("SSS")
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.STEEL_CHAIN.get())
                .pattern("N")
                .pattern("S")
                .pattern("N")
                .define('N', steelNugget)
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.STEEL_LEVER.get())
                .pattern("T")
                .pattern("S")
                .define('T', Items.STICK)
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.STEEL_BUTTON.get())
                .pattern("NN")
                .define('N', steelNugget)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, ModBlocks.STEEL_PRESSURE_PLATE.get())
                .pattern("SS")
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.STEEL_LADDER.get(), 6)
                .pattern("S S")
                .pattern("SSS")
                .pattern("S S")
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.STEEL_HORSE_ARMOR.get())
                .pattern("  S")
                .pattern("SSS")
                .pattern("S S")
                .define('S', steelIngot)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.STEEL_LANTERN.get())
                .pattern("NNN")
                .pattern("NTN")
                .pattern("NNN")
                .define('N', steelNugget)
                .define('T', Items.TORCH)
                .unlockedBy("has_steel_ingot", has(steelIngot))
                .save(recipeOutput);

        copperBuildingAndWaxingRecipes(recipeOutput);
    }

    private void copperBuildingAndWaxingRecipes(RecipeOutput recipeOutput) {
        var copperIngot = Items.COPPER_INGOT;
        var copperNugget = ModItems.COPPER_NUGGET.get();

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.COPPER_BARS.get(), 16)
                .pattern("CCC")
                .pattern("CCC")
                .define('C', copperIngot)
                .unlockedBy("has_copper_ingot", has(copperIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.COPPER_CHAIN.get())
                .pattern("N")
                .pattern("C")
                .pattern("N")
                .define('N', copperNugget)
                .define('C', copperIngot)
                .unlockedBy("has_copper_ingot", has(copperIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.COPPER_LANTERN.get())
                .pattern("NNN")
                .pattern("NTN")
                .pattern("NNN")
                .define('N', copperNugget)
                .define('T', Items.TORCH)
                .unlockedBy("has_copper_ingot", has(copperIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ModBlocks.COPPER_LADDER.get(), 6)
                .pattern("C C")
                .pattern("CCC")
                .pattern("C C")
                .define('C', copperIngot)
                .unlockedBy("has_copper_ingot", has(copperIngot))
                .save(recipeOutput);

        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, ModItems.COPPER_HORSE_ARMOR.get())
                .pattern("  C")
                .pattern("CCC")
                .pattern("C C")
                .define('C', copperIngot)
                .unlockedBy("has_copper_ingot", has(copperIngot))
                .save(recipeOutput);

        for (var pair : java.util.List.of(
                new WaxPair(ModBlocks.COPPER_CHAIN.get(), ModBlocks.WAXED_COPPER_CHAIN.get()),
                new WaxPair(ModBlocks.EXPOSED_COPPER_CHAIN.get(), ModBlocks.WAXED_EXPOSED_COPPER_CHAIN.get()),
                new WaxPair(ModBlocks.WEATHERED_COPPER_CHAIN.get(), ModBlocks.WAXED_WEATHERED_COPPER_CHAIN.get()),
                new WaxPair(ModBlocks.OXIDIZED_COPPER_CHAIN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_CHAIN.get()),
                new WaxPair(ModBlocks.COPPER_BARS.get(), ModBlocks.WAXED_COPPER_BARS.get()),
                new WaxPair(ModBlocks.EXPOSED_COPPER_BARS.get(), ModBlocks.WAXED_EXPOSED_COPPER_BARS.get()),
                new WaxPair(ModBlocks.WEATHERED_COPPER_BARS.get(), ModBlocks.WAXED_WEATHERED_COPPER_BARS.get()),
                new WaxPair(ModBlocks.OXIDIZED_COPPER_BARS.get(), ModBlocks.WAXED_OXIDIZED_COPPER_BARS.get()),
                new WaxPair(ModBlocks.COPPER_LANTERN.get(), ModBlocks.WAXED_COPPER_LANTERN.get()),
                new WaxPair(ModBlocks.EXPOSED_COPPER_LANTERN.get(), ModBlocks.WAXED_EXPOSED_COPPER_LANTERN.get()),
                new WaxPair(ModBlocks.WEATHERED_COPPER_LANTERN.get(), ModBlocks.WAXED_WEATHERED_COPPER_LANTERN.get()),
                new WaxPair(ModBlocks.OXIDIZED_COPPER_LANTERN.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LANTERN.get()),
                new WaxPair(ModBlocks.COPPER_LADDER.get(), ModBlocks.WAXED_COPPER_LADDER.get()),
                new WaxPair(ModBlocks.EXPOSED_COPPER_LADDER.get(), ModBlocks.WAXED_EXPOSED_COPPER_LADDER.get()),
                new WaxPair(ModBlocks.WEATHERED_COPPER_LADDER.get(), ModBlocks.WAXED_WEATHERED_COPPER_LADDER.get()),
                new WaxPair(ModBlocks.OXIDIZED_COPPER_LADDER.get(), ModBlocks.WAXED_OXIDIZED_COPPER_LADDER.get())
        )) {
            String waxedPath = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(pair.waxed()).getPath();
            String unwaxedPath = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(pair.unwaxed()).getPath();
            net.minecraft.data.recipes.ShapelessRecipeBuilder.shapeless(RecipeCategory.BUILDING_BLOCKS, pair.waxed())
                    .requires(pair.unwaxed())
                    .requires(Items.HONEYCOMB)
                    .group(waxedPath)
                    .unlockedBy("has_" + unwaxedPath, has(pair.unwaxed()))
                    .save(recipeOutput, KatzencraftMetalsMod.MODID + ":" + waxedPath + "_from_honeycomb");
        }
    }

    private void metalDecorativeRecipes(
            RecipeOutput recipeOutput, String metalName,
            net.minecraft.world.level.ItemLike ingot, net.minecraft.world.level.ItemLike nugget,
            Block door, Block trapdoor, Block chain, Block lantern, Block ladder, Block button, Block lever) {
        String unlock = "has_" + metalName + "_ingot";
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, door, 3)
                .pattern("II").pattern("II").pattern("II")
                .define('I', ingot).unlockedBy(unlock, has(ingot)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, trapdoor)
                .pattern("II").pattern("II")
                .define('I', ingot).unlockedBy(unlock, has(ingot)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, chain)
                .pattern("N").pattern("I").pattern("N")
                .define('N', nugget).define('I', ingot).unlockedBy(unlock, has(ingot)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, lantern)
                .pattern("NNN").pattern("NTN").pattern("NNN")
                .define('N', nugget).define('T', Items.TORCH).unlockedBy(unlock, has(ingot)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, ladder, 6)
                .pattern("I I").pattern("III").pattern("I I")
                .define('I', ingot).unlockedBy(unlock, has(ingot)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, button)
                .pattern("NN")
                .define('N', nugget).unlockedBy(unlock, has(ingot)).save(recipeOutput);
        ShapedRecipeBuilder.shaped(RecipeCategory.REDSTONE, lever)
                .pattern("T").pattern("I")
                .define('T', Items.STICK).define('I', ingot).unlockedBy(unlock, has(ingot)).save(recipeOutput);
    }

    private record WaxPair(Block unwaxed, Block waxed) {}

    protected static void oreBlasting(RecipeOutput recipeOutput, net.minecraft.world.item.Item input, RecipeCategory category,
                                      net.minecraft.world.item.Item result, float experience, int cookingTime, String group) {
        SimpleCookingRecipeBuilder.generic(Ingredient.of(input), category, result, experience, cookingTime, net.minecraft.world.item.crafting.RecipeSerializer.BLASTING_RECIPE, BlastingRecipe::new)
                .group(group)
                .unlockedBy("has_" + input.builtInRegistryHolder().key().location().getPath(), has(input))
                .save(recipeOutput, KatzencraftMetalsMod.MODID + ":" + result.builtInRegistryHolder().key().location().getPath() + "_from_blasting_" + input.builtInRegistryHolder().key().location().getPath());
    }

    // =========================
    // CUT BLOCK FAMILY
    // =========================
    private void cutBlockFamily(
            RecipeOutput recipeOutput,
            Block baseBlock,
            Block cutBlock,
            Block stairs,
            Block slab,
            String materialName
    ) {
        String baseName = materialName + "_block";
        String cutName = "cut_" + materialName + "_block";
        String stairsName = "cut_" + materialName + "_stairs";
        String slabName = "cut_" + materialName + "_slab";

        // 4 base blocks -> 4 cut blocks
        ShapedRecipeBuilder.shaped(
                        RecipeCategory.BUILDING_BLOCKS,
                        cutBlock,
                        4
                )
                .pattern("BB")
                .pattern("BB")
                .define('B', baseBlock)
                .unlockedBy(
                        "has_" + baseName,
                        has(baseBlock)
                )
                .save(recipeOutput);

        // 6 cut blocks -> 4 stairs
        ShapedRecipeBuilder.shaped(
                        RecipeCategory.BUILDING_BLOCKS,
                        stairs,
                        4
                )
                .pattern("C  ")
                .pattern("CC ")
                .pattern("CCC")
                .define('C', cutBlock)
                .unlockedBy(
                        "has_" + cutName,
                        has(cutBlock)
                )
                .save(recipeOutput);

        // 3 cut blocks -> 6 slabs
        ShapedRecipeBuilder.shaped(
                        RecipeCategory.BUILDING_BLOCKS,
                        slab,
                        6
                )
                .pattern("CCC")
                .define('C', cutBlock)
                .unlockedBy(
                        "has_" + cutName,
                        has(cutBlock)
                )
                .save(recipeOutput);

        // =========================
        // STONECUTTER: BASE BLOCK
        // =========================

        // 1 base block -> 4 cut blocks
        SingleItemRecipeBuilder.stonecutting(
                        Ingredient.of(baseBlock),
                        RecipeCategory.BUILDING_BLOCKS,
                        cutBlock,
                        4
                )
                .unlockedBy(
                        "has_" + baseName,
                        has(baseBlock)
                )
                .save(
                        recipeOutput,
                        KatzencraftMetalsMod.MODID
                                + ":"
                                + cutName
                                + "_from_"
                                + baseName
                                + "_stonecutting"
                );

        // 1 base block -> 4 cut stairs
        SingleItemRecipeBuilder.stonecutting(
                        Ingredient.of(baseBlock),
                        RecipeCategory.BUILDING_BLOCKS,
                        stairs,
                        4
                )
                .unlockedBy(
                        "has_" + baseName,
                        has(baseBlock)
                )
                .save(
                        recipeOutput,
                        KatzencraftMetalsMod.MODID
                                + ":"
                                + stairsName
                                + "_from_"
                                + baseName
                                + "_stonecutting"
                );

        // 1 base block -> 8 cut slabs
        SingleItemRecipeBuilder.stonecutting(
                        Ingredient.of(baseBlock),
                        RecipeCategory.BUILDING_BLOCKS,
                        slab,
                        8
                )
                .unlockedBy(
                        "has_" + baseName,
                        has(baseBlock)
                )
                .save(
                        recipeOutput,
                        KatzencraftMetalsMod.MODID
                                + ":"
                                + slabName
                                + "_from_"
                                + baseName
                                + "_stonecutting"
                );

        // =========================
        // STONECUTTER: CUT BLOCK
        // =========================

        // 1 cut block -> 1 stair
        SingleItemRecipeBuilder.stonecutting(
                        Ingredient.of(cutBlock),
                        RecipeCategory.BUILDING_BLOCKS,
                        stairs
                )
                .unlockedBy(
                        "has_" + cutName,
                        has(cutBlock)
                )
                .save(
                        recipeOutput,
                        KatzencraftMetalsMod.MODID
                                + ":"
                                + stairsName
                                + "_from_"
                                + cutName
                                + "_stonecutting"
                );

        // 1 cut block -> 2 slabs
        SingleItemRecipeBuilder.stonecutting(
                        Ingredient.of(cutBlock),
                        RecipeCategory.BUILDING_BLOCKS,
                        slab,
                        2
                )
                .unlockedBy(
                        "has_" + cutName,
                        has(cutBlock)
                )
                .save(
                        recipeOutput,
                        KatzencraftMetalsMod.MODID
                                + ":"
                                + slabName
                                + "_from_"
                                + cutName
                                + "_stonecutting"
                );
    }
}