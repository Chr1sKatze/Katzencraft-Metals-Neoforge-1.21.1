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
        if (row == 0) {
            sendButton(FoundryFaucetOutputMenu.CLEAR_SELECTION_BUTTON);
            return;
        }
        List<MoltenMetalDefinition> list = metals();
        int index = row - 1;
        if (index < 0 || index >= list.size()) {
            return;
        }
        int button = menu.getButtonForMetal(list.get(index));
        if (button >= 0) {
            sendButton(button);
        }
    }
}
