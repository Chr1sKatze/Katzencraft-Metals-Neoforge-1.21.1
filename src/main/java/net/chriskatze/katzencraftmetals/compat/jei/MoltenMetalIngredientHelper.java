package net.chriskatze.katzencraftmetals.compat.jei;

import mezz.jei.api.ingredients.IIngredientHelper;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.subtypes.UidContext;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * JEI identity and lookup helper for {@link MoltenMetalStack}.
 */
public final class MoltenMetalIngredientHelper implements IIngredientHelper<MoltenMetalStack> {

    @Override
    public IIngredientType<MoltenMetalStack> getIngredientType() {
        return MoltenMetalIngredientType.TYPE;
    }

    @Override
    public String getDisplayName(MoltenMetalStack ingredient) {
        return ingredient.displayName().getString();
    }

    @Override
    @SuppressWarnings("removal")
    public String getUniqueId(MoltenMetalStack ingredient, UidContext context) {
        return ingredient.metalId().toString();
    }

    @Override
    public ResourceLocation getResourceLocation(MoltenMetalStack ingredient) {
        return ingredient.metalId();
    }

    @Override
    public MoltenMetalStack copyIngredient(MoltenMetalStack ingredient) {
        return ingredient;
    }

    @Override
    public boolean isValidIngredient(MoltenMetalStack ingredient) {
        return ingredient != null && ingredient.amount() > 0 && ModMoltenMetals.contains(ingredient.metalId());
    }

    @Override
    public String getErrorInfo(@Nullable MoltenMetalStack ingredient) {
        return ingredient == null ? "null" : ingredient.metalId() + "x" + ingredient.amount();
    }
}
