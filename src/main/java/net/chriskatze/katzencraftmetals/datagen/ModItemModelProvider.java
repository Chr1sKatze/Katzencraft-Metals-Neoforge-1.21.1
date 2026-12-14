package net.chriskatze.katzencraftmetals.datagen;

import net.chriskatze.katzencraftmetals.metal.StandardMetalForms;
import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.item.ModItems;
import net.minecraft.data.PackOutput;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

public class ModItemModelProvider extends ItemModelProvider {

    public ModItemModelProvider(PackOutput output, ExistingFileHelper existingFileHelper) {
        super(output, KatzencraftMetalsMod.MODID, existingFileHelper);
    }

    @Override
    protected void registerModels() {
        // The Netherite nugget artwork is supplied manually after this implementation.
        // Permit only this pending texture reference; do not synthesize a placeholder.
        var pendingNuggetTexture = modLoc("item/netherite_nugget");
        if (!existingFileHelper.exists(pendingNuggetTexture, TEXTURE)) {
            existingFileHelper.trackGenerated(pendingNuggetTexture, TEXTURE);
        }
        for (var form : StandardMetalForms.entries()) if (!form.form().block) basicItem(form.item());




        basicItem(ModItems.RAW_PLATINUM.get());

        basicItem(ModItems.RAW_MYTHRIL.get());

        basicItem(ModItems.RAW_ADAMANTIUM.get());
        basicItem(ModItems.RAW_MANDERVILLIUM.get());
        basicItem(ModItems.RAW_SILVER.get());

        basicItem(ModItems.SAPPHIRE_GEM.get());
        basicItem(ModItems.AMETHYST_GEM.get());
        basicItem(ModItems.JADE_GEM.get());
        basicItem(ModItems.AQUAMARINE_GEM.get());
        basicItem(ModItems.TOPAZ_GEM.get());
        basicItem(ModItems.OPAL_GEM.get());
        basicItem(ModItems.ONYX_GEM.get());
        basicItem(ModItems.CITRINE_GEM.get());
        basicItem(ModItems.TOURMALINE_GEM.get());
        for (var gem : net.chriskatze.katzencraftmetals.gem.GemType.values()) {
            basicItem(net.chriskatze.katzencraftmetals.gem.ModGems.crystalCore(gem));
            basicItem(net.chriskatze.katzencraftmetals.gem.ModGems.wildSeed(gem));
            basicItem(net.chriskatze.katzencraftmetals.gem.ModGems.cultivatedSeed(gem));
        }

        handheldItem(ModItems.COPPER_SWORD);
        handheldItem(ModItems.COPPER_PICKAXE);
        handheldItem(ModItems.COPPER_AXE);
        handheldItem(ModItems.COPPER_SHOVEL);
        handheldItem(ModItems.COPPER_HOE);
        basicItem(ModItems.COPPER_HELMET.get());
        basicItem(ModItems.COPPER_CHESTPLATE.get());
        basicItem(ModItems.COPPER_LEGGINGS.get());
        basicItem(ModItems.COPPER_BOOTS.get());
        basicItem(ModItems.COPPER_HORSE_ARMOR.get());

        handheldItem(ModItems.SILVER_SWORD);
        handheldItem(ModItems.SILVER_PICKAXE);
        handheldItem(ModItems.SILVER_AXE);
        handheldItem(ModItems.SILVER_SHOVEL);
        handheldItem(ModItems.SILVER_HOE);
        basicItem(ModItems.SILVER_HELMET.get());
        basicItem(ModItems.SILVER_CHESTPLATE.get());
        basicItem(ModItems.SILVER_LEGGINGS.get());
        basicItem(ModItems.SILVER_BOOTS.get());

        handheldItem(ModItems.STEEL_PICKAXE);
        handheldItem(ModItems.STEEL_AXE);
        handheldItem(ModItems.STEEL_SHOVEL);
        handheldItem(ModItems.STEEL_HOE);
        handheldItem(ModItems.STEEL_SWORD);
        handheldItem(ModItems.DIAMOND_STEEL_PICKAXE);
        handheldItem(ModItems.DIAMOND_STEEL_AXE);
        handheldItem(ModItems.DIAMOND_STEEL_SHOVEL);
        handheldItem(ModItems.DIAMOND_STEEL_HOE);
        handheldItem(ModItems.DIAMOND_STEEL_SWORD);
        basicItem(ModItems.STEEL_HELMET.get());
        basicItem(ModItems.STEEL_CHESTPLATE.get());
        basicItem(ModItems.STEEL_LEGGINGS.get());
        basicItem(ModItems.STEEL_BOOTS.get());
        basicItem(ModItems.STEEL_HORSE_ARMOR.get());

        handheldItem(ModItems.MYTHRIL_PICKAXE);
        handheldItem(ModItems.MYTHRIL_AXE);
        handheldItem(ModItems.MYTHRIL_SHOVEL);
        handheldItem(ModItems.MYTHRIL_HOE);
        handheldItem(ModItems.MYTHRIL_SWORD);
        basicItem(ModItems.MYTHRIL_HELMET.get());
        basicItem(ModItems.MYTHRIL_CHESTPLATE.get());
        basicItem(ModItems.MYTHRIL_LEGGINGS.get());
        basicItem(ModItems.MYTHRIL_BOOTS.get());
    }

    private void handheldItem(net.neoforged.neoforge.registries.DeferredItem<?> item) {
        withExistingParent(
                item.getId().getPath(),
                mcLoc("item/handheld")
        ).texture(
                "layer0",
                modLoc("item/" + item.getId().getPath())
        );
    }

    private void blockItem(net.neoforged.neoforge.registries.DeferredItem<?> item) {
        withExistingParent(
                item.getId().getPath(),
                modLoc("block/" + item.getId().getPath())
        );
    }
}