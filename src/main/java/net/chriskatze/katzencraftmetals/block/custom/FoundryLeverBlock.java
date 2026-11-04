package net.chriskatze.katzencraftmetals.block.custom;

import net.chriskatze.katzencraftmetals.block.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Normal click keeps vanilla redstone behavior; Shift-right-click configures only. */
public final class FoundryLeverBlock extends LeverBlock implements EntityBlock {
    public FoundryLeverBlock(Properties properties){super(properties);}
    @Override protected InteractionResult useWithoutItem(BlockState state,Level level,BlockPos pos,Player player,BlockHitResult hit) {
        if(player.isSpectator())return InteractionResult.PASS;
        if(!player.isShiftKeyDown()) {
            var result=super.useWithoutItem(state,level,pos,player,hit);
            if(!level.isClientSide)FoundryControlAutomation.changed(level);
            return result;
        }
        return FoundryControlBlockEntity.openConfiguration(level,pos,player);
    }
    @Override public BlockEntity newBlockEntity(BlockPos pos,BlockState state){return new FoundryControlBlockEntity(pos,state);}
    @Override public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level,BlockState state,BlockEntityType<T> type) {
        return !level.isClientSide&&type==ModBlockEntities.FOUNDRY_CONTROL.get()?(l,p,s,e)->FoundryControlBlockEntity.tick(l,p,s,(FoundryControlBlockEntity)e):null;
    }
    @Override protected void onRemove(BlockState state,Level level,BlockPos pos,BlockState next,boolean moving) {
        if(!state.is(next.getBlock()))FoundryControlBlockEntity.removed(level,pos);
        super.onRemove(state,level,pos,next,moving);
    }
}
