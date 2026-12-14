package net.chriskatze.katzencraftmetals.block.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import java.util.*;

/** Exact-unit allowance and durable admission claims, never a second molten inventory. */
public final class FoundryControlPourBudget {
    public static final int UNLIMITED=-1, MAX_UNITS=999*6;
    private int remaining=UNLIMITED;
    private record Claim(BlockPos faucet,int units) { }
    private final Map<UUID,Claim> claims=new LinkedHashMap<>();
    public int remaining(){return remaining;}
    public void setRemaining(int units){remaining=Math.clamp(units,UNLIMITED,MAX_UNITS);}
    public int available(){return remaining==UNLIMITED?Integer.MAX_VALUE:Math.max(0,remaining-claims.values().stream().mapToInt(Claim::units).sum());}
    public int claim(UUID id,BlockPos faucet,int requested,boolean complete) {
        var existing=claims.get(id);
        if(existing!=null) {
            int target=(int)Math.min((long)requested,(long)existing.units()+(long)available());
            if(target>existing.units()) {
                claims.put(id,new Claim(existing.faucet(),target));
                return target;
            }
            return existing.units();
        }
        int amount=Math.min(requested,available());
        if(amount<6||complete&&amount<requested)return 0;
        claims.put(id,new Claim(faucet.immutable(),amount));return amount;
    }
    public boolean canSpend(UUID id,int units) {
        var claim=claims.get(id);
        return claim!=null&&claim.units()>=units&&(remaining==UNLIMITED||remaining>=units);
    }
    public boolean spend(UUID id,int units) {
        if(!canSpend(id,units))return false;
        var claim=claims.get(id);claims.put(id,new Claim(claim.faucet(),claim.units()-units));
        if(remaining!=UNLIMITED)remaining-=units;
        return true;
    }
    public void release(UUID id){claims.remove(id);}
    public Map<UUID,BlockPos> reservations(){var result=new LinkedHashMap<UUID,BlockPos>();claims.forEach((id,c)->result.put(id,c.faucet()));return result;}
    public CompoundTag save() {
        var tag=new CompoundTag();tag.putInt("Remaining",remaining);var list=new ListTag();
        claims.forEach((id,c)->{var entry=new CompoundTag();entry.putUUID("Job",id);entry.putLong("Faucet",c.faucet().asLong());entry.putInt("Units",c.units());list.add(entry);});
        tag.put("Claims",list);return tag;
    }
    public void load(CompoundTag tag) {
        claims.clear();remaining=tag.contains("Remaining")?Math.clamp(tag.getInt("Remaining"),UNLIMITED,MAX_UNITS):UNLIMITED;
        for(var entry:tag.getList("Claims",Tag.TAG_COMPOUND)) {
            var c=(CompoundTag)entry;int units=c.getInt("Units");
            if(c.hasUUID("Job")&&units>0&&units<=54)claims.put(c.getUUID("Job"),new Claim(BlockPos.of(c.getLong("Faucet")),units));
        }
    }
}
