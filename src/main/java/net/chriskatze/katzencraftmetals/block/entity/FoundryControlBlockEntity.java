package net.chriskatze.katzencraftmetals.block.entity;

import net.chriskatze.katzencraftmetals.block.ModBlocks;
import net.chriskatze.katzencraftmetals.menu.FoundryControlMenu;
import net.minecraft.core.*;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.*;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import java.util.*;

/** Server-owned configuration, association and lifecycle for shared automation requests. */
public final class FoundryControlBlockEntity extends BlockEntity implements MenuProvider {
    final FoundryControlPourBudget pourBudget=new FoundryControlPourBudget();
    private int limitEditRevision;
    public int limitEditRevision(){return limitEditRevision;}
    public int pourRemaining(){return pourBudget.remaining();}
    public void setPourLimit(int displayed) {
        if(level==null||level.isClientSide)return;
        limitEditRevision=(limitEditRevision+1)&32767;
        pourBudget.setRemaining(displayed<0?-1:Math.clamp(displayed,0,999)*6);
        FoundryControlAutomation.changed(level);setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
        if(pourRemaining()==0)FoundryControlAutomation.exhausted(this);
    }
    void budgetChanged(){setChanged();FoundryControlAutomation.changed(level);}
    private UUID controlIdentity=UUID.randomUUID();
    UUID identity(){return controlIdentity;}
    private FoundryControlSettings settings=FoundryControlSettings.DEFAULT;
    private FoundryControlAssociation.View association=FoundryControlAssociation.NONE;
    private long refreshTick=Long.MIN_VALUE;
    public FoundryControlBlockEntity(BlockPos pos,BlockState state) {super(ModBlockEntities.FOUNDRY_CONTROL.get(),pos,state);}
    public boolean isLever(){return getBlockState().is(ModBlocks.FOUNDRY_LEVER.get());}
    public FoundryControlSettings settings(){
        if(level instanceof ServerLevel server&&refreshTick!=Long.MIN_VALUE)syncClaim(server);
        return settings;
    }
    Set<BlockPos> connectedTanks(){return association.tanks();}
    void refreshNow(){refreshTick=Long.MIN_VALUE;refresh();}
    public boolean associated(){return !association.tanks().isEmpty();}
    public Set<net.minecraft.resources.ResourceLocation> discovered(){return association.discovered();}
    public void refresh() {
        if(!(level instanceof ServerLevel server))return;
        FoundryControlAutomation.register(this);
        if(refreshTick!=level.getGameTime()) {
            if(refreshTick!=Long.MIN_VALUE&&level.getGameTime()-refreshTick<20) {syncClaim(server);return;}
            refreshTick=level.getGameTime();association=FoundryControlAssociation.resolve(server,worldPosition,getBlockState());
            if(isLever()) {
                var data=FoundryControlClaims.get(server);
                data.pruneLoadedInvalid(server);
                var cells=association.tanks();
                // A partial chunk view must not shrink or release an unloaded Lever reservation.
                var previous=data.tanks(worldPosition);
                boolean partial=previous.stream().anyMatch(p->hasUnloadedNeighbor(server,p))
                        ||cells.stream().anyMatch(p->hasUnloadedNeighbor(server,p));
                if(!partial) {
                    var anchors=cells.isEmpty()?data.anchors(worldPosition):association.anchors();
                    acceptChoice(data.register(worldPosition,cells,settings.choice(),settings.reserve(),anchors));
                }
            }
        }
        syncClaim(server);
    }
    private static boolean hasUnloadedNeighbor(ServerLevel server,BlockPos pos) {
        if(!server.hasChunkAt(pos))return true;
        for(var direction:Direction.values())if(!server.hasChunkAt(pos.relative(direction)))return true;
        return false;
    }
    private void syncClaim(ServerLevel server) {if(isLever())acceptChoice(FoundryControlClaims.get(server).choice(worldPosition));}
    private void acceptChoice(String choice) {if(!settings.choice().equals(choice))update(settings.withChoice(choice));}
    public boolean available(String choice) {
        if(choice.isEmpty()||choice.equals(settings.choice()))return true;
        if(!(level instanceof ServerLevel server))return false;
        var claims=FoundryControlClaims.get(server);claims.pruneLoadedInvalid(server);
        return associated()&&(!isLever()||claims.available(worldPosition,association.tanks(),choice));
    }
    public boolean select(String choice) {
        if(!(level instanceof ServerLevel server)||!FoundryControlSettings.validChoice(choice))return false;
        // Edits re-resolve topology immediately instead of trusting a cached client association.
        refreshTick=Long.MIN_VALUE;refresh();
        if(!choice.equals(settings.choice())&&!choice.isEmpty()&&!choice.equals(FoundryControlSettings.ALL)&&!association.discovered().contains(net.minecraft.resources.ResourceLocation.parse(choice)))return false;
        if(!available(choice))return false;
        var claims=FoundryControlClaims.get(server);claims.pruneLoadedInvalid(server);
        if(isLever()&&!claims.assign(worldPosition,association.tanks(),choice))return false;
        update(settings.withChoice(choice));return true;
    }
    public void update(FoundryControlSettings next) {
        if(level==null||level.isClientSide)return;
        if(!isLever()&&next.autoOff())next=new FoundryControlSettings(next.choice(),next.onlyFull(),next.completeCast(),next.reserve(),false,next.together());
        if(settings.equals(next))return;settings=next;
        if(isLever()&&level instanceof ServerLevel server)FoundryControlClaims.get(server).reserve(worldPosition,next.reserve());
        FoundryControlAutomation.changed(level);setChanged();level.sendBlockUpdated(worldPosition,getBlockState(),getBlockState(),net.minecraft.world.level.block.Block.UPDATE_CLIENTS);
    }
    public static void removed(net.minecraft.world.level.Level level,BlockPos pos) {
        if(level instanceof ServerLevel server){FoundryControlClaims.get(server).remove(pos);FoundryControlAutomation.remove(level,pos);}
    }
    @Override public void onLoad(){super.onLoad();if(level instanceof ServerLevel){FoundryControlAutomation.loaded(this);}}
    @Override public void onChunkUnloaded(){super.onChunkUnloaded();if(level instanceof ServerLevel){FoundryControlAutomation.remove(level,worldPosition);}}
    public static void tick(net.minecraft.world.level.Level level,BlockPos pos,BlockState state,FoundryControlBlockEntity entity) {
        if(!level.isClientSide&&(entity.refreshTick==Long.MIN_VALUE||level.getGameTime()%20==Math.floorMod(pos.asLong(),20))){entity.refresh();FoundryControlAutomation.controlTick(entity);}
    }
    @Override protected void saveAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.saveAdditional(tag,lookup);tag.putUUID("ControlIdentity",controlIdentity);tag.put("Control",settings.save());tag.put("PourBudget",pourBudget.save());tag.putInt("LimitEditRevision",limitEditRevision);}
    @Override protected void loadAdditional(CompoundTag tag,HolderLookup.Provider lookup){super.loadAdditional(tag,lookup);if(tag.hasUUID("ControlIdentity"))controlIdentity=tag.getUUID("ControlIdentity");settings=FoundryControlSettings.load(tag.getCompound("Control"));pourBudget.load(tag.getCompound("PourBudget"));limitEditRevision=tag.getInt("LimitEditRevision")&32767;}
    @Override public CompoundTag getUpdateTag(HolderLookup.Provider lookup){var tag=new CompoundTag();saveAdditional(tag,lookup);return tag;}
    @Override public ClientboundBlockEntityDataPacket getUpdatePacket(){return ClientboundBlockEntityDataPacket.create(this);}
    /** Shared block/event entry point. Opening is independent of association and molten inventory. */
    public static net.minecraft.world.InteractionResult openConfiguration(net.minecraft.world.level.Level level,BlockPos pos,Player player) {
        if(player.isSpectator()||player.level()!=level||player.distanceToSqr(pos.getX()+.5,pos.getY()+.5,pos.getZ()+.5)>64)
            return net.minecraft.world.InteractionResult.FAIL;
        if(level instanceof ServerLevel server&&server.getServer()!=null&&server.getWorldBorder()!=null&&!server.mayInteract(player,pos))
            return net.minecraft.world.InteractionResult.FAIL;
        if(level.isClientSide)return net.minecraft.world.InteractionResult.SUCCESS;
        if(player instanceof net.minecraft.server.level.ServerPlayer server
                &&level.getBlockEntity(pos) instanceof FoundryControlBlockEntity control&&!control.isRemoved()) {
            return server.openMenu(control,buffer->buffer.writeBlockPos(pos)).isPresent()
                    ?net.minecraft.world.InteractionResult.CONSUME:net.minecraft.world.InteractionResult.FAIL;
        }
        return net.minecraft.world.InteractionResult.FAIL;
    }
    @Override public Component getDisplayName(){return Component.translatable("gui.katzencraftmetals.foundry_control");}
    @Override public AbstractContainerMenu createMenu(int id,Inventory inventory,Player player){return new FoundryControlMenu(id,inventory,this);}
}
