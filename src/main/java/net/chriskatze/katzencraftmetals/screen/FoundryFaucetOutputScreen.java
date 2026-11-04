package net.chriskatze.katzencraftmetals.screen;

import net.chriskatze.katzencraftmetals.menu.FoundryFaucetOutputMenu;
import net.chriskatze.katzencraftmetals.metal.MoltenMetalDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import java.util.List;

/** Original Faucet Lock presentation is owned by the shared native-size card screen. */
public class FoundryFaucetOutputScreen extends FoundryMetalCardsScreen<FoundryFaucetOutputMenu> {
    public FoundryFaucetOutputScreen(FoundryFaucetOutputMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }
    @Override protected List<MoltenMetalDefinition> metals() { return menu.getMetals(); }
    @Override protected boolean automaticSelected() { return menu.isAutomaticSelected(); }
    @Override protected boolean metalSelected(MoltenMetalDefinition metal) { return menu.isSelected(metal); }
    @Override protected Component cardTitle() { return Component.literal("FAUCET LOCK"); }
    @Override protected void selectRow(int row) {
        sendButton(row == 0 ? FoundryFaucetOutputMenu.CLEAR_SELECTION_BUTTON
                : FoundryFaucetOutputMenu.SELECT_METAL_BUTTON_BASE + row - 1);
    }
}
