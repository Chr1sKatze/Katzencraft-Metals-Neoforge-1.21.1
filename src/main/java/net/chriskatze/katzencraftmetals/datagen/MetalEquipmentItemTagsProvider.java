package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.config.ToolLevels;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.chriskatze.katzencraftmetals.metal.MetalEquipmentProfiles;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.data.tags.ItemTagsProvider;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import java.util.concurrent.CompletableFuture;

public final class MetalEquipmentItemTagsProvider extends ItemTagsProvider {
    public MetalEquipmentItemTagsProvider(PackOutput out,CompletableFuture<HolderLookup.Provider> lookup,
            CompletableFuture<net.minecraft.data.tags.TagsProvider.TagLookup<net.minecraft.world.level.block.Block>> blocks,ExistingFileHelper files){
        super(out,lookup,blocks,"katzencraftmetals",files);
    }
    @Override protected void addTags(HolderLookup.Provider lookup){
        tag(FoundryRecipeIngredients.DEEPSLATE).add(
                net.minecraft.world.item.Items.DEEPSLATE, net.minecraft.world.item.Items.COBBLED_DEEPSLATE,
                net.minecraft.world.item.Items.POLISHED_DEEPSLATE, net.minecraft.world.item.Items.DEEPSLATE_BRICKS,
                net.minecraft.world.item.Items.CRACKED_DEEPSLATE_BRICKS, net.minecraft.world.item.Items.DEEPSLATE_TILES,
                net.minecraft.world.item.Items.CRACKED_DEEPSLATE_TILES, net.minecraft.world.item.Items.CHISELED_DEEPSLATE);
        for (var form : net.chriskatze.katzencraftmetals.metal.StandardMetalForms.entries()) {
            String metalPath = form.metal().id().getPath();
            if (form.form() == net.chriskatze.katzencraftmetals.metal.MetalDefinition.Form.NUGGET) {
                var metalTag = cTag("nuggets/" + metalPath);
                tag(metalTag).add(form.item());
                tag(net.neoforged.neoforge.common.Tags.Items.NUGGETS).addTag(metalTag);
            } else if (form.form() == net.chriskatze.katzencraftmetals.metal.MetalDefinition.Form.INGOT) {
                var metalTag = cTag("ingots/" + metalPath);
                tag(metalTag).add(form.item());
                tag(net.neoforged.neoforge.common.Tags.Items.INGOTS).addTag(metalTag);
            } else if (form.form() == net.chriskatze.katzencraftmetals.metal.MetalDefinition.Form.STORAGE_BLOCK) {
                var metalTag = cTag("storage_blocks/" + metalPath);
                tag(metalTag).add(form.item());
                tag(net.neoforged.neoforge.common.Tags.Items.STORAGE_BLOCKS).addTag(metalTag);
            }
        }

        var rawPlatinumTag = cTag("raw_materials/platinum");
        tag(rawPlatinumTag).add(ModItems.RAW_PLATINUM.get());
        tag(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS).addTag(rawPlatinumTag);

        var rawMythrilTag = cTag("raw_materials/mythril");
        tag(rawMythrilTag).add(ModItems.RAW_MYTHRIL.get());
        tag(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS).addTag(rawMythrilTag);

        var platinumOreTag = cTag("ores/platinum");
        tag(platinumOreTag).add(
                net.chriskatze.katzencraftmetals.block.ModBlocks.PLATINUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.DEEPSLATE_PLATINUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.NETHER_PLATINUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.END_PLATINUM_ORE.get().asItem());
        tag(net.neoforged.neoforge.common.Tags.Items.ORES).addTag(platinumOreTag);

        var mythrilOreTag = cTag("ores/mythril");
        tag(mythrilOreTag).add(
                net.chriskatze.katzencraftmetals.block.ModBlocks.MYTHRIL_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.DEEPSLATE_MYTHRIL_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.NETHER_MYTHRIL_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.END_MYTHRIL_ORE.get().asItem());
        tag(net.neoforged.neoforge.common.Tags.Items.ORES).addTag(mythrilOreTag);

        var rawAdamantiumTag = cTag("raw_materials/adamantium");
        tag(rawAdamantiumTag).add(ModItems.RAW_ADAMANTIUM.get());
        tag(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS).addTag(rawAdamantiumTag);

        var rawMandervilliumTag = cTag("raw_materials/mandervillium");
        tag(rawMandervilliumTag).add(ModItems.RAW_MANDERVILLIUM.get());
        tag(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS).addTag(rawMandervilliumTag);

        var rawSilverTag = cTag("raw_materials/silver");
        tag(rawSilverTag).add(ModItems.RAW_SILVER.get());
        tag(net.neoforged.neoforge.common.Tags.Items.RAW_MATERIALS).addTag(rawSilverTag);

        var adamantiumOreTag = cTag("ores/adamantium");
        tag(adamantiumOreTag).add(
                net.chriskatze.katzencraftmetals.block.ModBlocks.ADAMANTIUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.DEEPSLATE_ADAMANTIUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.NETHER_ADAMANTIUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.END_ADAMANTIUM_ORE.get().asItem());
        tag(net.neoforged.neoforge.common.Tags.Items.ORES).addTag(adamantiumOreTag);

        var mandervilliumOreTag = cTag("ores/mandervillium");
        tag(mandervilliumOreTag).add(
                net.chriskatze.katzencraftmetals.block.ModBlocks.MANDERVILLIUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.DEEPSLATE_MANDERVILLIUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.NETHER_MANDERVILLIUM_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.END_MANDERVILLIUM_ORE.get().asItem());
        tag(net.neoforged.neoforge.common.Tags.Items.ORES).addTag(mandervilliumOreTag);

        var silverOreTag = cTag("ores/silver");
        tag(silverOreTag).add(
                net.chriskatze.katzencraftmetals.block.ModBlocks.SILVER_ORE.get().asItem(),
                net.chriskatze.katzencraftmetals.block.ModBlocks.DEEPSLATE_SILVER_ORE.get().asItem());
        tag(net.neoforged.neoforge.common.Tags.Items.ORES).addTag(silverOreTag);

        for(int level=1;level<=8;level++)tag(ToolLevels.tag(level));
        for(var profile:MetalEquipmentProfiles.activeProfiles()){
            var id=ResourceLocation.fromNamespaceAndPath(profile.vanilla()?"minecraft":"katzencraftmetals",profile.id()+"_pickaxe");
            tag(ToolLevels.tag(profile.miningLevel())).add(BuiltInRegistries.ITEM.getOptional(id).orElseThrow());
        }
        tag(ItemTags.SWORDS).add(ModItems.COPPER_SWORD.get(), ModItems.STEEL_SWORD.get(), ModItems.DIAMOND_STEEL_SWORD.get(), ModItems.MYTHRIL_SWORD.get(), ModItems.SILVER_SWORD.get());
        tag(ItemTags.PICKAXES).add(ModItems.COPPER_PICKAXE.get(), ModItems.STEEL_PICKAXE.get(), ModItems.DIAMOND_STEEL_PICKAXE.get(), ModItems.MYTHRIL_PICKAXE.get(), ModItems.SILVER_PICKAXE.get());
        tag(ItemTags.AXES).add(ModItems.COPPER_AXE.get(), ModItems.STEEL_AXE.get(), ModItems.DIAMOND_STEEL_AXE.get(), ModItems.MYTHRIL_AXE.get(), ModItems.SILVER_AXE.get());
        tag(ItemTags.SHOVELS).add(ModItems.COPPER_SHOVEL.get(), ModItems.STEEL_SHOVEL.get(), ModItems.DIAMOND_STEEL_SHOVEL.get(), ModItems.MYTHRIL_SHOVEL.get(), ModItems.SILVER_SHOVEL.get());
        tag(ItemTags.HOES).add(ModItems.COPPER_HOE.get(), ModItems.STEEL_HOE.get(), ModItems.DIAMOND_STEEL_HOE.get(), ModItems.MYTHRIL_HOE.get(), ModItems.SILVER_HOE.get());
        tag(ItemTags.HEAD_ARMOR).add(ModItems.COPPER_HELMET.get(), ModItems.STEEL_HELMET.get(), ModItems.MYTHRIL_HELMET.get(), ModItems.SILVER_HELMET.get());
        tag(ItemTags.CHEST_ARMOR).add(ModItems.COPPER_CHESTPLATE.get(), ModItems.STEEL_CHESTPLATE.get(), ModItems.MYTHRIL_CHESTPLATE.get(), ModItems.SILVER_CHESTPLATE.get());
        tag(ItemTags.LEG_ARMOR).add(ModItems.COPPER_LEGGINGS.get(), ModItems.STEEL_LEGGINGS.get(), ModItems.MYTHRIL_LEGGINGS.get(), ModItems.SILVER_LEGGINGS.get());
        tag(ItemTags.FOOT_ARMOR).add(ModItems.COPPER_BOOTS.get(), ModItems.STEEL_BOOTS.get(), ModItems.MYTHRIL_BOOTS.get(), ModItems.SILVER_BOOTS.get());
    }

    private static net.minecraft.tags.TagKey<net.minecraft.world.item.Item> cTag(String path) {
        return net.minecraft.tags.TagKey.create(
                net.minecraft.core.registries.Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath("c", path));
    }
}

