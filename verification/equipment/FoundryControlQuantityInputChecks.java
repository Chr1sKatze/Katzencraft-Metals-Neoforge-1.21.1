package net.chriskatze.katzencraftmetals.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import java.util.*;

/** Native EditBox cursor notifications without a game window or GPU. */
public final class FoundryControlQuantityInputChecks {
    private static void check(boolean condition,String message){if(!condition)throw new AssertionError(message);}
    private static final class FixedFont extends Font {
        FixedFont(){super(ignored->null,false);}
        @Override public int width(String text){return text.length()*6;}
        @Override public String plainSubstrByWidth(String text,int width){return text.substring(0,Math.clamp(width/6,0,text.length()));}
        @Override public String plainSubstrByWidth(String text,int width,boolean tail) {
            int length=Math.clamp(width/6,0,text.length());return tail?text.substring(text.length()-length):text.substring(0,length);
        }
    }
    public static void run() {
        var box=new FoundryQuantityEditBox(new FixedFont(),100,100,25,10,Component.empty());
        box.setMaxLength(12);box.setValue("∞");
        box.setResponder(value->Integer.parseInt(value));
        boolean failed=false;
        try{box.moveCursorTo(0,false);}catch(NumberFormatException expected){failed=true;}
        check(failed,"Original native cursor callback reproduces the recorded infinity parsing crash");
        var input=new FoundryControlQuantityInput();var packets=new ArrayList<Integer>();
        input.displayed("∞");box.setResponder(value->input.changed(value).ifPresent(packets::add));
        box.moveCursorTo(1,false);box.moveCursorTo(0,false);
        check(packets.isEmpty(),"Infinity cursor events neither parse nor send packets");
        for(String invalid:List.of("∞","0+5/6","-1","1000","999999999999","garbage",""))
            check(FoundryControlQuantityInput.number(invalid).isEmpty(),"Non-integer display is never numeric: "+invalid);
        check(FoundryControlQuantityInput.number(null).isEmpty(),"Null is never parsed");
        for(int amount:List.of(0,1,999)) {
            box.setValue(Integer.toString(amount));
            int sent=packets.size();box.moveCursorTo(0,false);box.moveCursorToEnd(false);
            check(packets.size()==sent&&packets.getLast()==amount,"Cursor movement cannot resend/refill numeric allowance "+amount);
        }
        int count=packets.size();input.displayed("0+5/6");box.setValue("0+5/6");box.moveCursorTo(0,false);
        check(packets.size()==count,"Fractional countdown updates are display-only");
        for(boolean focused:new boolean[]{false,true}) {
            box.setFocused(focused);
            check(FoundryControlQuantityInput.adjusted("∞",-1,true,1)==1,"Unlimited plus becomes one ingot safely");
            check(FoundryControlQuantityInput.adjusted("∞",-1,true,-1)==-1,"Unlimited minus remains unlimited");
        }
        check(FoundryControlQuantityInput.adjusted("0",0,true,-1)==-1,"Finite zero minus selects unlimited");
        check(FoundryControlQuantityInput.adjusted("0",0,false,-1)==0,"Minimum reserve never gains an unlimited sentinel");
        for(boolean editing:new boolean[]{false,true}) {
            int mode=3;
            for(int expected:new int[]{2,1,-1}) {
                mode=FoundryControlQuantityInput.adjusted(editing?Integer.toString(mode):null,mode*6,true,-1);
                check(mode==expected,"Manual decrement sequence 3 -> 2 -> 1 -> infinity");
            }
            for(int expected:new int[]{1,2,3}) {
                mode=FoundryControlQuantityInput.adjusted(editing&&mode>=0?Integer.toString(mode):null,mode<0?-1:mode*6,true,1);
                check(mode==expected,"Manual increment sequence infinity -> 1 -> 2 -> 3");
            }
        }
        check(FoundryControlQuantityInput.number("0").orElseThrow()==0,"Direct text editing still accepts finite exhausted zero");
        check(FoundryControlQuantityInput.adjusted("1",1,false,-1)==0,"Minimum reserve still decrements one to zero");
        check(FoundryControlQuantityInput.adjusted("",-1,true,-1)==-1,"Focused empty unlimited editor remains unlimited");
        check(FoundryControlQuantityInput.adjusted("0",0,true,1)==1,"Zero plus one");
        check(FoundryControlQuantityInput.adjusted("1",6,true,-1)==-1,"Manual decrement skips exhausted zero");
        check(FoundryControlQuantityInput.adjusted("999",5994,true,1)==999,"Maximum cannot overflow");
        check(FoundryControlQuantityInput.adjusted("0+5/6",5,true,1)==2,"Fractional fallback comes from exact authoritative units");
        box.setX(109);
        check(box.isMouseOver(127,101),"Previous centered-widget position overlapped the plus hit area");
        box.setX(100);
        box.setCentered(true);input.displayed("∞");box.setValue("∞");
        check(box.getX()==100&&box.getWidth()==25,"Centering leaves widget hit bounds fixed");
        check(box.isMouseOver(101,101)&&box.isMouseOver(124,101),"Entire field remains clickable");
        check(!box.isMouseOver(127,101)&&!box.mouseClicked(127,101,0),"Plus button area cannot be intercepted by shifted EditBox bounds");
        box.setFocused(true);box.setFocused(false);check(!box.isFocused(),"Focus loss remains supported");
        box.active=false;box.setEditable(false);box.setFocused(false);String disabledValue=box.getValue();int sent=packets.size();
        check(!box.mouseClicked(105,105,0),"Disabled numeric widget rejects native click");
        check(!box.charTyped('9',0)&&!box.keyPressed(259,0,0),"Disabled numeric widget rejects typing and keyboard edits");
        check(box.getValue().equals(disabledValue)&&packets.size()==sent,"Disabled events never submit an edit");
        var pressed=new int[1];var disabledButton=net.minecraft.client.gui.components.Button.builder(Component.empty(),b->pressed[0]++).bounds(0,0,17,17).build();disabledButton.active=false;
        check(!disabledButton.mouseClicked(5,5,0)&&!disabledButton.keyPressed(257,0,0)&&pressed[0]==0,"Disabled toggle/step widgets cannot dispatch their action");
        System.out.println("PASS: reproduced native EditBox infinity crash; bounded parsing, cursor packet suppression, display-only synchronization, unlimited +/- and fixed centered hit bounds.");
    }
}
