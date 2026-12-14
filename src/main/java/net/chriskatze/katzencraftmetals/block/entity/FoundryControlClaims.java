package net.chriskatze.katzencraftmetals.block.entity;

import net.minecraft.core.*;
import net.minecraft.nbt.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;
import java.util.*;

/** Durable assignment metadata, not a molten inventory. Unloaded Levers retain reservations. */
public final class FoundryControlClaims extends SavedData {
    private record Claim(Set<BlockPos> tanks,String choice,int reserve,Set<BlockPos> anchors) {
        Claim {
            tanks=Set.copyOf(tanks);var owned=new HashSet<>(anchors);owned.retainAll(tanks);anchors=Set.copyOf(owned);
            reserve=Math.clamp(reserve,0,999);
        }
    }
    private long revision;
    long revision(){return revision;}
    private void changed(){revision++;setDirty();}
    private final Map<BlockPos,Claim> claims=new TreeMap<>(FoundryVesselSnapshot.ORDER);
    private final Map<BlockPos,BlockPos> groups=new HashMap<>();
    public static FoundryControlClaims get(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(FoundryControlClaims::new,FoundryControlClaims::load),"katzencraftmetals_foundry_controls");
    }
    public String register(BlockPos pos,Set<BlockPos> tanks,String savedChoice) {
        var old=claims.get(pos);
        return register(pos,tanks,savedChoice,old==null?0:old.reserve(),old==null?tanks:old.anchors());
    }
    String register(BlockPos pos,Set<BlockPos> tanks,String savedChoice,int reserve,Set<BlockPos> anchors) {
        var existing=claims.get(pos);
        var next=new Claim(tanks,existing==null?savedChoice:existing.choice(),reserve,anchors);
        if(next.equals(existing))return existing.choice();
        claims.put(pos.immutable(),next);changed();
        if(existing==null||!existing.tanks().equals(tanks))reconcile();
        return claims.get(pos).choice();
    }
    void reserve(BlockPos pos,int displayed) {
        var old=claims.get(pos);if(old==null||old.reserve()==displayed)return;
        claims.put(pos,new Claim(old.tanks(),old.choice(),displayed,old.anchors()));changed();
    }
    Set<BlockPos> anchors(BlockPos pos){var c=claims.get(pos);return c==null?Set.of():c.anchors();}
    /** Called only when a structure or ledger revision changes, never scanning world/chunks. */
    Map<String,Integer> reserveRules(Set<BlockPos> tanks) {
        var result=new HashMap<String,Integer>();
        for(var c:claims.values())if(!c.choice().isEmpty()&&c.reserve()>0&&!Collections.disjoint(tanks,c.anchors()))
            result.merge(c.choice(),c.reserve()*6,Math::max);
        return Map.copyOf(result);
    }
    public boolean available(BlockPos pos,Set<BlockPos> tanks,String choice) {
        if(choice.isEmpty())return true;
        var matchingGroups=new HashSet<BlockPos>();
        claims.forEach((owner,claim)->{if(!Collections.disjoint(tanks,claim.tanks()))matchingGroups.add(groups.get(owner));});
        return claims.entrySet().stream().noneMatch(e->!e.getKey().equals(pos)&&e.getValue().choice().equals(choice)
                &&matchingGroups.contains(groups.get(e.getKey())));
    }
    public boolean assign(BlockPos pos,Set<BlockPos> tanks,String choice) {
        if(!FoundryControlSettings.validChoice(choice)||!available(pos,tanks,choice))return false;
        var old=claims.get(pos);
        claims.put(pos.immutable(),new Claim(tanks,choice,old==null?0:old.reserve(),old==null?tanks:old.anchors()));changed();reconcile();return true;
    }
    Set<BlockPos> tanks(BlockPos pos) {var c=claims.get(pos);return c==null?Set.of():c.tanks();}
    public String choice(BlockPos pos) {var c=claims.get(pos);return c==null?"":c.choice();}
    public void remove(BlockPos pos) {if(claims.remove(pos)!=null){changed();reconcile();}}
    void pruneLoadedInvalid(ServerLevel level) {
        if(level==null||claims.isEmpty())return;
        boolean removed=false;
        for(var iterator=claims.entrySet().iterator();iterator.hasNext();) {
            var pos=iterator.next().getKey();
            if(level.hasChunkAt(pos)&&!level.getBlockState(pos).is(net.chriskatze.katzencraftmetals.block.ModBlocks.FOUNDRY_LEVER.get())) {
                iterator.remove();removed=true;
            }
        }
        if(removed){changed();reconcile();}
    }
    /** Lowest Y/X/Z wins, independent of block-entity load/menu order. Cleared claims never resurrect. */
    private void reconcile() {
        // Every snapshot participates, including Unassigned controls. A newly merged
        // layout can bridge two unloaded owners whose old snapshots do not overlap.
        groups.clear();var tankOwners=new HashMap<BlockPos,BlockPos>();
        for(var entry:claims.entrySet()) {
            var owner=entry.getKey();groups.put(owner,owner);
            for(var tank:entry.getValue().tanks()) {
                var previous=tankOwners.putIfAbsent(tank,owner);
                if(previous!=null)groups.put(root(owner),root(previous));
            }
        }
        for(var owner:claims.keySet())groups.put(owner,root(owner));
        var accepted=new HashMap<BlockPos,Set<String>>();
        for(var entry:claims.entrySet()) {
            var value=entry.getValue();if(value.choice().isEmpty())continue;
            if(!accepted.computeIfAbsent(groups.get(entry.getKey()),ignored->new HashSet<>()).add(value.choice())) {
                entry.setValue(new Claim(value.tanks(),"",value.reserve(),value.anchors()));changed();
            }
        }
    }
    private BlockPos root(BlockPos pos) {
        var parent=groups.get(pos);
        if(!parent.equals(pos)){parent=root(parent);groups.put(pos,parent);}return parent;
    }

    @Override public CompoundTag save(CompoundTag tag,HolderLookup.Provider lookup) {
        var list=new ListTag();claims.forEach((pos,c)->{var n=new CompoundTag();n.putLong("Pos",pos.asLong());n.putString("Choice",c.choice());n.putInt("Reserve",c.reserve());
            n.putLongArray("Anchors",c.anchors().stream().sorted(FoundryVesselSnapshot.ORDER).mapToLong(BlockPos::asLong).toArray());
            n.putLongArray("Tanks",c.tanks().stream().sorted(FoundryVesselSnapshot.ORDER).mapToLong(BlockPos::asLong).toArray());list.add(n);});tag.put("Claims",list);return tag;
    }
    public static FoundryControlClaims load(CompoundTag tag,HolderLookup.Provider lookup) {
        var data=new FoundryControlClaims();for(var n:tag.getList("Claims",Tag.TAG_COMPOUND)) {
            var t=(CompoundTag)n;var tanks=new HashSet<BlockPos>();for(long p:t.getLongArray("Tanks"))tanks.add(BlockPos.of(p));
            if(tanks.size()<=FoundryTankNetwork.MAX_TANK_COUNT&&FoundryControlSettings.validChoice(t.getString("Choice"))) {
                var anchors=new HashSet<BlockPos>();
                for(long anchor:t.getLongArray("Anchors"))if(tanks.contains(BlockPos.of(anchor)))anchors.add(BlockPos.of(anchor));
                data.claims.put(BlockPos.of(t.getLong("Pos")),new Claim(tanks,t.getString("Choice"),t.getInt("Reserve"),anchors));
            }
        }data.reconcile();return data;
    }
}
