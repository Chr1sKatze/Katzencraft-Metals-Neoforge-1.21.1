package net.chriskatze.katzencraftmetals.item;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.metal.MetalEquipmentProfiles;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.ArmorMaterial;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registration adapter; all balance, repair, sound and layer properties come from profiles. */
public final class ModArmorMaterials {
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS =
            DeferredRegister.create(Registries.ARMOR_MATERIAL, KatzencraftMetalsMod.MODID);

    public static final Holder<ArmorMaterial> STEEL = register("steel", "katzencraftmetals:steel");
    public static final Holder<ArmorMaterial> MYTHRIL = register("mythril", "katzencraftmetals:mythril");
    public static final Holder<ArmorMaterial> COPPER = register("copper", "minecraft:copper");
    public static final Holder<ArmorMaterial> SILVER = register("silver", "katzencraftmetals:silver");

    private static Holder<ArmorMaterial> register(String id, String metalId) {
        return ARMOR_MATERIALS.register(id, () -> MetalEquipmentProfiles.forMetal(metalId).armorMaterial());
    }

    public static void register(IEventBus modEventBus) {
        ARMOR_MATERIALS.register(modEventBus);
    }

    private ModArmorMaterials() {}
}
