package net.chriskatze.katzencraftmetals.compat.jei;

import mezz.jei.api.ingredients.IIngredientType;

/**
 * Custom JEI ingredient type representing pooled molten metals inside a Foundry.
 */
public final class MoltenMetalIngredientType {

    public static final IIngredientType<MoltenMetalStack> TYPE = () -> MoltenMetalStack.class;

    private MoltenMetalIngredientType() {
    }
}
