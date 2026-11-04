package net.chriskatze.katzencraftmetals.block.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.chriskatze.katzencraftmetals.metal.ModMoltenMetals;

/** Persisted request policy. Displayed reserve units are ingot equivalents, six molten units each. */
public record FoundryControlSettings(String choice, boolean onlyFull, boolean completeCast, int reserve, boolean autoOff, boolean together) {
    public FoundryControlSettings(String choice,boolean onlyFull,boolean completeCast,int reserve,boolean autoOff) {
        this(choice,onlyFull,completeCast,reserve,autoOff,false);
    }
    public static final String UNASSIGNED = "", ALL = "all";
    public static final int MAX_RESERVE = 999;
    public static final FoundryControlSettings DEFAULT = new FoundryControlSettings(UNASSIGNED,false,false,0,false);
    public FoundryControlSettings {
        if (!validChoice(choice)) choice=UNASSIGNED;
        reserve=Math.clamp(reserve,0,MAX_RESERVE);
    }
    public static boolean validChoice(String choice) {
        if (UNASSIGNED.equals(choice)||ALL.equals(choice)) return true;
        var id=choice==null?null:ResourceLocation.tryParse(choice);
        return id!=null&&ModMoltenMetals.contains(id);
    }
    public int reserveMoltenUnits() { return reserve*6; }
    public FoundryControlSettings withChoice(String value) {return new FoundryControlSettings(value,onlyFull,completeCast,reserve,autoOff,together);}
    public CompoundTag save() {
        var tag=new CompoundTag();tag.putString("Choice",choice);tag.putBoolean("OnlyFull",onlyFull);
        tag.putBoolean("CompleteCast",completeCast);tag.putInt("Reserve",reserve);tag.putBoolean("AutoOff",autoOff);tag.putBoolean("Together",together);return tag;
    }
    public static FoundryControlSettings load(CompoundTag tag) {
        return new FoundryControlSettings(tag.getString("Choice"),tag.getBoolean("OnlyFull"),tag.getBoolean("CompleteCast"),tag.getInt("Reserve"),tag.getBoolean("AutoOff"),tag.getBoolean("Together"));
    }
}
