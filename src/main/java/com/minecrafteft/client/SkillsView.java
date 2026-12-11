package com.minecrafteft.client;

import com.minecrafteft.network.*;
import com.minecrafteft.profile.PlayerLevel;
import com.minecrafteft.skills.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import java.util.*;
import static com.minecrafteft.network.SkillActionPacket.Action.*;

final class SkillsView {
    private static final int WIDTH=292,HEIGHT=260,BASE=127,OPTION=42;
    /** Character level strip above the cards; it stays put while the cards scroll under it. */
    private static final int STRIP=44,TOP=STRIP+5,FULL=2*WIDTH+5;
    private static final int INK=0xFFE0EBE8,MUTED=0xFFA3BAB8;
    private static final Skill[] SKILLS=Skill.values();
    private record Button(int x,int y,int w,int h,Skill skill,int value,SkillActionPacket.Action action) {
        boolean hit(double px,double py) {return px>=x && px<x+w && py>=y && py<y+h;}
    }
    private final List<Button> buttons=new ArrayList<>();
    private final HoldRepeat hold=new HoldRepeat();
    private Skill expanded;
    private int x,y,offset,max;
    private static String tr(String id,Object... args) {return Component.translatable("skill.minecrafteft."+id,args).getString();}
    private static String decimal(double n) {return String.format(Locale.ROOT,"%.1f",n);}
    private static void label(GuiGraphics g,String s,int x,int y,float scale,int color) {LoadoutPanel.small(g,s,x,y,scale,color);}
    private static int paragraph(GuiGraphics g,String text,int x,int y,int width,float scale,int color) {
        var font=Minecraft.getInstance().font;
        g.pose().pushPose();g.pose().translate(x,y,2);g.pose().scale(scale,scale,1);
        var lines=font.split(Component.literal(text),(int)(width/scale));int top=0;
        for(var line:lines) {g.drawString(font,line,0,top,color,false);top+=font.lineHeight+1;}
        g.pose().popPose();return (int)Math.ceil(top*scale);
    }
    void draw(GuiGraphics g,int x,int y,int mx,int my,double scale,double ox,double oy) {
        this.x=x;this.y=y;buttons.clear();
        var player=Minecraft.getInstance().player;var s=SkillState.of(player);
        if(expanded!=null && s.effective(expanded)<51) expanded=null;
        levelStrip(g,player);
        int area=HEIGHT-TOP,total=0;
        for(int i=0;i<SKILLS.length;i+=2) total+=rowHeight(i)+5;
        max=Math.max(0,total-area);offset=Mth.clamp(offset,0,max);
        // Round the top edge down: rounding up cut the top border line off the first row of cards.
        g.enableScissor((int)Math.ceil(ox+x*scale),(int)Math.floor(oy+(y+TOP)*scale),(int)Math.floor(ox+(x+602)*scale),(int)Math.floor(oy+(y+HEIGHT)*scale));
        try {
            int top=y+TOP-offset;
            for(int i=0;i<SKILLS.length;i+=2) {
                for(int j=i;j<Math.min(i+2,SKILLS.length);j++) card(g,s,SKILLS[j],x+(j%2)*(WIDTH+5),top,player.isCreative());
                top+=rowHeight(i)+5;
            }
            if(max>0) {
                int h=Math.max(15,area*area/(max+area)),topBar=y+TOP+offset*(area-h)/max;
                g.fill(x+591,y+TOP,x+594,y+HEIGHT,0xFF314247);g.fill(x+591,topBar,x+594,topBar+h,0xFF95B0A9);
            }
        } finally {g.disableScissor();}
        hold.update(key->buttons.stream().anyMatch(b->key.equals(holdKey(b)) && b.hit(mx,my) && (b.skill==null || my>=y+TOP)));
    }
    /**
     * Character level: rank emblem, level number, and a cumulative experience gauge with the total so far under its
     * left end, the total needed for the next level under its right end, and above the fill point the experience
     * earned in this level with what is left to the next level. Creative: -/+ above the gauge's left end.
     */
    private void levelStrip(GuiGraphics g,net.minecraft.world.entity.player.Player player) {
        var font=Minecraft.getInstance().font;
        InventoryFrame.panel(g,x,y,FULL,STRIP);
        var row=ProfileView.data(player);
        long[] both=PlayerLevel.settle(row.getInt("Level"),row.getLong("Experience"));
        int level=(int)both[0];long total=both[1],start=PlayerLevel.start(level),next=PlayerLevel.next(level);
        double fill=Mth.clamp((double)(total-start)/Math.max(1,next-start),0,1);
        int emblem=ProfileView.emblem(g,level,x+6,y+5,34);
        String digits=String.format(Locale.ROOT,"%02d",level);
        float size=2F;int dw=(int)Math.ceil(font.width(digits)*size);
        label(g,digits,x+46,y+(STRIP-14)/2,size,0xFFE4EDF1);
        int gx=x+46+Math.max(26,dw)+10,gw=x+FULL-8-gx,gy=y+19;
        g.fill(gx,gy,gx+gw,gy+8,0xFF263438);
        int fx=gx+(int)Math.round(gw*fill);
        g.fill(gx,gy,fx,gy+8,0xFF5F8067);
        int left=gx;
        if(player.isCreative()) {
            button(g,new Button(gx,y+5,14,11,null,-1,LEVEL),"−",0xFF704C45);
            button(g,new Button(gx+17,y+5,14,11,null,1,LEVEL),"+",0xFF375B68);
            left=gx+36;
        }
        String now=String.format(Locale.ROOT,"%,d",total-start)+" ("+tr("level_left",String.format(Locale.ROOT,"%.1f%%",(1-fill)*100))+")";
        float small=.7F;int tw=(int)Math.ceil(font.width(now)*small);
        label(g,now,Mth.clamp(fx-tw/2,left,gx+gw-tw),y+8,small,INK);
        label(g,String.format(Locale.ROOT,"%,d",total),gx,y+31,.66F,MUTED);
        String goal=String.format(Locale.ROOT,"%,d",next);
        label(g,goal,gx+gw-(int)Math.ceil(font.width(goal)*.66F),y+31,.66F,MUTED);
    }
    private static String holdKey(Button b) { return (b.skill==null?"level":b.skill.id())+b.value; }
    private int rowHeight(int first) {
        return BASE+(expanded!=null && expanded.ordinal()/2==first/2?expanded.elites.length*OPTION:0);
    }
    private void button(GuiGraphics g,Button b,String text,int color) {
        buttons.add(b);g.fill(b.x,b.y,b.x+b.w,b.y+b.h,color);
        LoadoutPanel.centered(g,text,b.x+b.w/2F,b.y+3,.65F,INK);
    }
    private void card(GuiGraphics g,SkillState s,Skill skill,int x,int y,boolean creative) {
        int level=s.effective(skill),base=s.level(skill),n=s.bonus(skill);
        int h=BASE+(expanded==skill?OPTION*skill.elites.length:0);
        InventoryFrame.panel(g,x,y,WIDTH,h);
        SkillClient.icon(g,skill.id(),x+6,y+6,30,1);
        label(g,tr(skill.id()+".name"),x+41,y+6,.95F,INK);
        if(level==51) button(g,new Button(x+WIDTH-65,y+4,60,13,skill,0,null),tr("elites"),0xFF994E24);
        String rank=tr("level",level);
        if(level!=base) rank+=" ("+base+String.format(Locale.ROOT,"%+d",level-base)+")";
        label(g,rank,x+41,y+22,.72F,INK);
        if(creative) {
            button(g,new Button(x+108,y+20,14,11,skill,-1,LEVEL),"−",0xFF704C45);
            button(g,new Button(x+125,y+20,14,11,skill,1,LEVEL),"+",0xFF375B68);
        }
        int bx=x+6,by=y+38,bw=WIDTH-12;
        g.fill(bx,by,bx+bw,by+9,0xFF263438);
        g.fill(bx,by,bx+(level==51?bw:(int)(bw*s.xp(skill)/100)),by+9,level==51?0xFF268F90:0xFF5F8067);
        LoadoutPanel.centered(g,level==51?tr("cap"):String.format(Locale.ROOT,"%.2f / 100",s.xp(skill)),bx+bw/2F,by+1,.70F,INK);
        int ty=y+52;
        ty+=paragraph(g,tr(skill.id()+".desc"),bx,ty,bw,.69F,MUTED)+4;
        Object[] values=switch(skill) {
            case ENDURANCE -> new Object[]{n,decimal(n*.4)};
            case STRENGTH -> new Object[]{decimal(n*1.3),decimal(n*.5),decimal(n*.5)};
            case HEALTH -> new Object[]{decimal(n*.6),decimal(n*.6),s.elite(skill,1)?90:50,2*n};
            case METABOLISM -> new Object[]{n,decimal(n*.5)};
        };
        for(String line:tr(skill.id()+".effects",values).split("\n"))
            ty+=paragraph(g,line,bx,ty,bw,.68F,INK);
        paragraph(g,tr(skill.id()+".xp"),bx,ty+4,bw,.62F,MUTED);
        if(expanded!=skill) return;
        int ey=y+BASE;
        for(int i=0;i<skill.elites.length;i++,ey+=OPTION) {
            var id=skill.elites[i];boolean on=s.elite(skill,i);
            g.fill(x+4,ey,x+WIDTH-4,ey+1,0xFF435B5D);SkillClient.icon(g,id,x+7,ey+7,23,1);
            label(g,tr(id+".name"),x+34,ey+4,.73F,INK);
            paragraph(g,tr(id+".desc"),x+34,ey+15,WIDTH-42,.64F,MUTED);
            button(g,new Button(x+WIDTH-36,ey+2,29,11,skill,i,ELITE),on?"ON":"OFF",on?0xFF447463:0xFF454D4B);
        }
    }
    boolean click(double px,double py,int menu) {
        if(py<y || py>=y+HEIGHT) return false;
        for(var b:buttons) if(b.hit(px,py)) {
            // Card buttons scrolled under the level strip are hidden.
            if(b.skill!=null && py<y+TOP) continue;
            if(b.action==null) expanded=expanded==b.skill?null:b.skill;
            else if(b.skill==null) hold.press(holdKey(b),()->ModNetwork.CHANNEL.sendToServer(new ProfileLevelPacket(b.value)));
            else if(b.action==LEVEL) hold.press(holdKey(b),()->ModNetwork.CHANNEL.sendToServer(new SkillActionPacket(LEVEL,b.skill.ordinal(),b.value,menu)));
            else ModNetwork.CHANNEL.sendToServer(new SkillActionPacket(b.action,b.skill.ordinal(),b.value,menu));
            return true;
        }
        return false;
    }
    void release() { hold.release(); }
    boolean scroll(double px,double py,double delta) {
        if(px<x || px>=x+602 || py<y || py>=y+HEIGHT) return false;
        offset=Mth.clamp(offset-(int)Math.signum(delta)*18,0,max);return true;
    }
}
