package net.chriskatze.katzencraftmetals.repair;

import net.chriskatze.katzencraftmetals.item.ModItems;
import net.chriskatze.katzencraftmetals.metal.MetalEquipmentProfiles;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CatoRepairConfig {

    public record RepairEntry(Item material, float repairPercent) {}

    private static final Map<Item, RepairEntry> REPAIR_ENTRIES = new HashMap<>();

    static {
        // =========================
        // VANILLA WOOD & STONE
        // =========================
        register(Items.OAK_PLANKS, 0.25F,
                Items.WOODEN_SWORD, Items.WOODEN_PICKAXE, Items.WOODEN_AXE, Items.WOODEN_SHOVEL, Items.WOODEN_HOE);
        register(Items.COBBLESTONE, 0.25F,
                Items.STONE_SWORD, Items.STONE_PICKAXE, Items.STONE_AXE, Items.STONE_SHOVEL, Items.STONE_HOE);

        // =========================
        // VANILLA LEATHER & CHAINMAIL
        // =========================
        register(Items.LEATHER, 0.25F,
                Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS);
        register(Items.IRON_INGOT, 0.25F,
                Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS, Items.CHAINMAIL_BOOTS);

        // =========================
        // COPPER (KATZENCRAFT)
        // =========================
        // Copper uses the approved profile ingredient and vanilla's quarter-durability
        // amount. This mod's custom anvil requires explicit repair entries.
        var copper = MetalEquipmentProfiles.forMetal("minecraft:copper");
        Item copperIngredient = copper.repairIngredient().getItems()[0].getItem();
        for (String part : List.of("sword", "pickaxe", "axe", "shovel", "hoe", "helmet", "chestplate", "leggings", "boots")) {
            var id = ResourceLocation.fromNamespaceAndPath("katzencraftmetals", "copper_" + part);
            REPAIR_ENTRIES.put(BuiltInRegistries.ITEM.getOptional(id).orElseThrow(), new RepairEntry(copperIngredient, 0.25F));
        }

        // =========================
        // IRON & GOLD
        // =========================
        register(Items.IRON_INGOT, 0.50F,
                Items.IRON_PICKAXE, Items.IRON_AXE, Items.IRON_SHOVEL, Items.IRON_HOE, Items.IRON_SWORD,
                Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS, Items.IRON_BOOTS);
        register(Items.GOLD_INGOT, 0.25F,
                Items.GOLDEN_SWORD, Items.GOLDEN_PICKAXE, Items.GOLDEN_AXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_HOE,
                Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS, Items.GOLDEN_BOOTS);

        // =========================
        // STEEL & MYTHRIL
        // =========================
        register(ModItems.STEEL_INGOT.get(), 0.25F,
                ModItems.STEEL_SWORD.get(), ModItems.STEEL_PICKAXE.get(), ModItems.STEEL_AXE.get(),
                ModItems.STEEL_SHOVEL.get(), ModItems.STEEL_HOE.get(),
                ModItems.STEEL_HELMET.get(), ModItems.STEEL_CHESTPLATE.get(),
                ModItems.STEEL_LEGGINGS.get(), ModItems.STEEL_BOOTS.get());
        register(ModItems.MYTHRIL_INGOT.get(), 0.25F,
                ModItems.MYTHRIL_SWORD.get(), ModItems.MYTHRIL_PICKAXE.get(), ModItems.MYTHRIL_AXE.get(),
                ModItems.MYTHRIL_SHOVEL.get(), ModItems.MYTHRIL_HOE.get(),
                ModItems.MYTHRIL_HELMET.get(), ModItems.MYTHRIL_CHESTPLATE.get(),
                ModItems.MYTHRIL_LEGGINGS.get(), ModItems.MYTHRIL_BOOTS.get());
        register(ModItems.SILVER_INGOT.get(), 0.25F,
                ModItems.SILVER_SWORD.get(), ModItems.SILVER_PICKAXE.get(), ModItems.SILVER_AXE.get(),
                ModItems.SILVER_SHOVEL.get(), ModItems.SILVER_HOE.get(),
                ModItems.SILVER_HELMET.get(), ModItems.SILVER_CHESTPLATE.get(),
                ModItems.SILVER_LEGGINGS.get(), ModItems.SILVER_BOOTS.get());

        // =========================
        // DIAMOND STEEL, DIAMOND & NETHERITE
        // =========================
        register(Items.DIAMOND, 0.25F,
                ModItems.DIAMOND_STEEL_SWORD.get(), ModItems.DIAMOND_STEEL_PICKAXE.get(),
                ModItems.DIAMOND_STEEL_AXE.get(), ModItems.DIAMOND_STEEL_SHOVEL.get(), ModItems.DIAMOND_STEEL_HOE.get());
        register(Items.DIAMOND, 0.35F,
                Items.DIAMOND_PICKAXE, Items.DIAMOND_AXE, Items.DIAMOND_SWORD,
                Items.DIAMOND_SHOVEL, Items.DIAMOND_HOE,
                Items.DIAMOND_HELMET, Items.DIAMOND_CHESTPLATE, Items.DIAMOND_LEGGINGS, Items.DIAMOND_BOOTS);
        register(Items.NETHERITE_INGOT, 0.25F,
                Items.NETHERITE_SWORD, Items.NETHERITE_PICKAXE, Items.NETHERITE_AXE,
                Items.NETHERITE_SHOVEL, Items.NETHERITE_HOE,
                Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS);

        // =========================
        // SPECIALTY VANILLA GEAR
        // =========================
        register(Items.TURTLE_SCUTE, 0.25F, Items.TURTLE_HELMET);
        register(Items.PHANTOM_MEMBRANE, 0.25F, Items.ELYTRA);
        register(Items.IRON_INGOT, 0.25F, Items.SHIELD);
        register(Items.BREEZE_ROD, 0.25F, Items.MACE);
    }

    private static void register(Item material, float repairPercent, Item... items) {
        RepairEntry entry = new RepairEntry(material, repairPercent);
        for (Item item : items) {
            REPAIR_ENTRIES.put(item, entry);
        }
    }

    public static RepairEntry get(Item item) {
        return REPAIR_ENTRIES.get(item);
    }

    public static boolean canRepair(Item item) {
        return REPAIR_ENTRIES.containsKey(item);
    }

    public static Iterable<RepairEntry> getAllEntries() {
        return REPAIR_ENTRIES.values();
    }

    private CatoRepairConfig() {
    }
}