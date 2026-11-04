package net.chriskatze.katzencraftmetals.screen;

import java.util.OptionalInt;

/** Distinguishes display/cursor notifications from real bounded integer edits. */
final class FoundryControlQuantityInput {
    private String observed="";
    void displayed(String value){observed=value;}
    OptionalInt changed(String value) {
        if(java.util.Objects.equals(observed,value))return OptionalInt.empty();
        observed=value;return number(value);
    }
    static OptionalInt number(String value) {
        if(value==null||value.isEmpty()||value.length()>3)return OptionalInt.empty();
        int number=0;
        for(int i=0;i<value.length();i++) {
            char digit=value.charAt(i);if(digit<'0'||digit>'9')return OptionalInt.empty();
            number=number*10+digit-'0';
        }
        return OptionalInt.of(number);
    }
    static int adjusted(String editing,int remaining,boolean pourLimit,int delta) {
        var typed=number(editing);
        if(pourLimit&&typed.isEmpty()&&remaining<0)return delta>0?1:-1;
        int fallback=pourLimit?Math.max(0,(remaining+5)/6):Math.max(0,remaining);
        int amount=typed.orElse(fallback);
        if(pourLimit&&amount<=1&&delta<0)return -1;
        return Math.clamp(amount+delta,0,999);
    }
}
