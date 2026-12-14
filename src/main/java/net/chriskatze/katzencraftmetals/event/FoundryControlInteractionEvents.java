package net.chriskatze.katzencraftmetals.event;

import net.chriskatze.katzencraftmetals.KatzencraftMetalsMod;
import net.chriskatze.katzencraftmetals.block.custom.FoundryButtonBlock;
import net.chriskatze.katzencraftmetals.block.custom.FoundryLeverBlock;
import net.chriskatze.katzencraftmetals.block.entity.FoundryControlBlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Same early interception as Faucet Lock: sneaking/held items can bypass default block use entirely. */
@EventBusSubscriber(modid = KatzencraftMetalsMod.MODID)
public final class FoundryControlInteractionEvents {
    private FoundryControlInteractionEvents() {}

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        if(!event.getEntity().isShiftKeyDown())return;
        var block=event.getLevel().getBlockState(event.getPos()).getBlock();
        if(!(block instanceof FoundryLeverBlock)&&!(block instanceof FoundryButtonBlock))return;
        if(event.getLevel() instanceof net.minecraft.server.level.ServerLevel server&&server.getServer()!=null
                &&server.getWorldBorder()!=null&&!server.mayInteract(event.getEntity(),event.getPos()))return;
        // Both hands are supported. SUCCESS on the client ends its hand fallback;
        // cancellation prevents held-item use, native activation and duplicate opens.
        event.setCanceled(true);
        event.setCancellationResult(FoundryControlBlockEntity.openConfiguration(event.getLevel(),event.getPos(),event.getEntity()));
    }
}
