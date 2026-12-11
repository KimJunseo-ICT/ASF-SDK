package com.minecrafteft.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import static com.minecrafteft.client.SurvivalNote.text;

/** The three panes own independent pixel scroll positions. Text and links use the same wrapped lines. */
final class SurvivalNotesView {
    private static final int TEXT=0xFFE2EBE9, MUTED=0xFFAABDBB, ACCENT=0xFFB7D3AC;
    private static final int GAP=4, ROW=26;
    private final Pane categories=new Pane(), entries=new Pane(), detail=new Pane();
    private SurvivalNoteCategory selectedCategory=SurvivalNoteCategory.STRUCTURES;
    private List<SurvivalNote> matches=SurvivalNote.find(selectedCategory,"");
    private SurvivalNote selected=matches.get(0);
    private final List<Line> lines=new ArrayList<>();
    private Font font;
    private EditBox search;
    private Pane dragging;
    private double grab;
    private int dividerY=-1;
    private long labelEpoch=net.minecraft.Util.getMillis();
    private record Line(int x,int y,FormattedCharSequence text,int color,float scale) { }

    private static final class Pane {
        InventoryFrame.Bounds bounds;
        int scroll,total;
        void layout(int x,int y,int width,int height) {
            bounds=new InventoryFrame.Bounds(x,y,Math.max(1,width),Math.max(1,height));
        }
        void content(int height) { total=Math.max(bounds.height(),height); scrollTo(scroll); }
        void scrollTo(int value) { scroll=Math.max(0,Math.min(value,total-bounds.height())); }
        StashScrollbar bar() {
            return new StashScrollbar(bounds.right()-4,bounds.top()+1,3,Math.max(1,bounds.height()-2),total,bounds.height(),scroll);
        }
        void clip(GuiGraphics g) {
            g.enableScissor(bounds.left()+1,bounds.top()+1,bounds.right()-4,bounds.bottom()-1);
        }
        void frame(GuiGraphics g) {
            g.fill(bounds.left(),bounds.top(),bounds.right(),bounds.bottom(),0xFF657B78);
            InventoryFrame.grid(g,bounds.left()+1,bounds.top()+1,bounds.width()-2,bounds.height()-2);
        }
        void thumb(GuiGraphics g) {
            var b=bar();
            if(b.maxRow()>0) {
                g.fill(b.x(),b.y(),b.x()+b.width(),b.y()+b.height(),0xFF263A40);
                g.fill(b.x(),b.thumbY(),b.x()+b.width(),b.thumbY()+b.thumbHeight(),0xFF92AFAC);
            }
        }
    }

    void init(Font font,InventoryFrame.Bounds area) {
        this.font=font;
        String previous=search==null?"":search.getValue();
        int x=area.left()+2,y=area.top()+2,h=Math.max(1,area.height()-4),w=area.width()-4;
        int left=w*22/100, middle=w*26/100;
        categories.layout(x,y,left,h);
        int listX=x+left+GAP;
        entries.layout(listX,y+18,middle,h-18);
        detail.layout(listX+middle+GAP,y,w-left-middle-2*GAP,h);
        search=new EditBox(font,listX+2,y+2,middle-4,14,text("search"));
        search.setMaxLength(96);
        search.setHint(text("search").withStyle(style->style.withColor(0x93AAA9)));
        search.setValue(previous);
        search.setResponder(this::filter);
        categories.content(SurvivalNoteCategory.values().length*ROW+6);
        entries.content(matches.size()*ROW+6);
        rebuildDetail();
        dragging=null;
    }
    private void filter(String query) {
        matches=SurvivalNote.find(selectedCategory,query);labelEpoch=net.minecraft.Util.getMillis();
        entries.scrollTo(0);
        entries.content(matches.size()*ROW+6);
        select(matches.contains(selected)?selected:matches.stream().findFirst().orElse(null));
    }
    private void select(SurvivalNote next) {
        selected=next;
        detail.scrollTo(0);
        rebuildDetail();
    }
    private int paragraph(Component content,int x,int y,int color) {
        return paragraph(content,x,y,color,1);
    }
    private int paragraph(Component content,int x,int y,int color,float scale) {
        int wrapWidth=Math.max(10,(int)Math.floor((detail.bounds.width()-x-9)/scale));
        for(var line:font.split(content,wrapWidth)) {
            lines.add(new Line(x,y,line,color,scale));
            y+=(int)Math.ceil((font.lineHeight+2)*scale);
        }
        return y;
    }
    private static String[] sentences(String content) {
        // A decimal such as 0.5 is not a sentence boundary, and a parenthetical note stays on its sentence's line.
        return content.strip().split("(?<=[.!?。！？])\\s+(?![(（])|\\R+");
    }
    private int sentenceParagraphs(Component content,int x,int y,int color) {
        for(String sentence:sentences(content.getString()))
            if(!sentence.isBlank()) y=paragraph(SurvivalNote.linkedText(sentence),x,y,color);
        return y;
    }
    private int section(String key,int y) {
        return paragraph(text(key).withStyle(s->s.withBold(true)),7,y+7,ACCENT)+2;
    }
    private void rebuildDetail() {
        lines.clear();
        dividerY=-1;
        int y=7;
        if(selected!=null) {
            int titleBottom=paragraph(Component.literal(selected.title()).withStyle(s->s.withBold(true)),52,12,TEXT);
            // Secure containers have their own list but are filed under storage, like the dogtags under miscellaneous.
            var parent=selected.category==SurvivalNoteCategory.DOGTAGS?text("miscellaneous")
                    :selected.category==SurvivalNoteCategory.SECURE?SurvivalNoteCategory.CASES.label():selected.category.label();
            var meta=Component.empty().append(text("type")).append(" · ").append(parent).append(" › ").append(text(selected.group));
            int metaBottom=paragraph(meta,52,Math.max(26,titleBottom+2),MUTED,.75F);
            if(selected.risk!=SurvivalNote.Risk.NONE) {
                var risk=text("risk").append(" · ").append(Component.literal(selected.risk.label).withStyle(s->s.withColor(selected.risk.color)));
                metaBottom=paragraph(risk,52,metaBottom,MUTED,.75F);
            }
            y=Math.max(57,metaBottom+9);
            y=sentenceParagraphs(selected.field("desc"),7,y,TEXT);
            dividerY=y+8;
            y=dividerY+1;
            if(selected.category==SurvivalNoteCategory.STATUS) {
                y=sentenceParagraphs(selected.field("cause"),7,section("cause",y),TEXT);
                y=sentenceParagraphs(selected.field("duration"),7,section("duration",y),TEXT);
            } else for(String attribute:selected.attributes) y=sentenceParagraphs(selected.field(attribute),7,y+4,TEXT);
            y=section("details",y);
            for(String entry:selected.field("details").getString().split("\\R")) {
                String item=entry.strip();boolean nested=item.startsWith("→");
                if(nested) item=item.substring(1).strip();
                for(String sentence:sentences(item)) {
                    if(sentence.isBlank()) continue;
                    lines.add(new Line(nested?17:7,y,Component.literal(nested?"–":"•").getVisualOrderText(),TEXT,1));
                    y=paragraph(SurvivalNote.linkedText(sentence),nested?27:17,y,TEXT)+3;
                }
            }
        }
        detail.content(y+8);
    }
    void render(GuiGraphics g,int mx,int my,float partial) {
        categories.frame(g);entries.frame(g);detail.frame(g);
        categories.clip(g);
        for(var category:SurvivalNoteCategory.values()) button(g,categories,category.ordinal(),category,null,category.label().getString(),category==selectedCategory,mx,my);
        g.disableScissor();categories.thumb(g);
        search.render(g,mx,my,partial);
        entries.clip(g);
        for(int i=0;i<matches.size();i++) {
            var note=matches.get(i);
            button(g,entries,i,note.category,note,note.bilingualTitle(),note==selected,mx,my);
        }
        if(matches.isEmpty()) {
            int y=entries.bounds.top()+7;
            for(var line:font.split(text("empty"),Math.max(1,entries.bounds.width()-12))) {
                g.drawString(font,line,entries.bounds.left()+5,y,MUTED,false);y+=font.lineHeight+1;
            }
        }
        g.disableScissor();entries.thumb(g);
        detail.clip(g);
        int x=detail.bounds.left(),base=detail.bounds.top()-detail.scroll;
        if(selected!=null && base+46>=detail.bounds.top()) selected.drawIcon(g,x+8,base+8,38);
        if(dividerY>=0) {
            int lineY=base+dividerY;
            if(lineY>=detail.bounds.top() && lineY<detail.bounds.bottom())
                g.fill(x+6,lineY,detail.bounds.right()-7,lineY+1,0xFFD6E5E1);
        }
        for(var line:lines) {
            int y=base+line.y;
            if(y+font.lineHeight*line.scale>=detail.bounds.top() && y<detail.bounds.bottom()) {
                g.pose().pushPose();g.pose().translate(x+line.x,y,0);g.pose().scale(line.scale,line.scale,1);
                g.drawString(font,line.text,0,0,line.color,false);g.pose().popPose();
            }
        }
        g.disableScissor();detail.thumb(g);
    }
    private void button(GuiGraphics g,Pane pane,int index,SurvivalNoteCategory category,SurvivalNote note,String label,boolean active,int mx,int my) {
        var b=pane.bounds;
        int top=b.top()+3+index*ROW-pane.scroll, bottom=top+ROW-2;
        if(bottom<=b.top() || top>=b.bottom()) return;
        boolean hover=b.contains(mx,my) && my>=top && my<bottom;
        int x=b.left()+3,right=b.right()-5;
        g.fill(x,top,right,bottom,active?0xFF8CA99F:0xFF52696B);
        g.fill(x+1,top+1,right-1,bottom-1,active?0xFF304A49:hover?0xFF294045:0xFF182B33);
        if(active) g.fill(x,top,x+2,bottom,ACCENT);
        if(note==null) category.drawIcon(g,x+3,top+3,17);else note.drawIcon(g,x+3,top+3,17);
        int available=Math.max(1,right-x-24);
        float scale=pane==entries?.8F:Math.min(.85F,available/(float)Math.max(1,font.width(label)));
        float overflow=Math.max(0,font.width(label)*scale-available);
        double elapsed=(net.minecraft.Util.getMillis()-labelEpoch)/1000D,travel=overflow/12D,half=travel+1.2;
        double phase=elapsed%(2*half),offset=overflow==0?0:phase<=half?Math.min(overflow,Math.max(0,phase-1.2)*12):Math.max(0,overflow-Math.max(0,phase-half-1.2)*12);
        g.enableScissor(x+22,Math.max(top,b.top()+1),right-2,Math.min(bottom,b.bottom()-1));
        try { LoadoutPanel.small(g,label,(int)Math.round(x+22-offset),top+(int)((ROW-2-font.lineHeight*scale)/2),scale,TEXT); }
        finally { g.disableScissor(); }
    }
    boolean click(double x,double y,int button) {
        boolean field=search.isMouseOver(x,y);
        search.setFocused(field);
        if(field) return search.mouseClicked(x,y,button);
        if(button!=0) return false;
        for(var pane:List.of(categories,entries,detail)) {
            var b=pane.bar();
            if(b.contains(x,y)) {
                dragging=pane;grab=b.onThumb(y)?y-b.thumbY():b.thumbHeight()/2D;
                pane.scrollTo(b.rowAt(y,grab));return true;
            }
        }
        if(categories.bounds.contains(x,y)) {
            int offset=(int)Math.floor(y-categories.bounds.top()-3+categories.scroll);
            if(offset>=0 && offset/ROW<SurvivalNoteCategory.values().length && offset%ROW<ROW-2) {
                selectedCategory=SurvivalNoteCategory.values()[offset/ROW];resetSearch();
            }
            return true;
        }
        if(entries.bounds.contains(x,y)) {
            int offset=(int)Math.floor(y-entries.bounds.top()-3+entries.scroll);
            if(offset>=0 && offset/ROW<matches.size() && offset%ROW<ROW-2) select(matches.get(offset/ROW));
            return true;
        }
        if(detail.bounds.contains(x,y)) {
            for(var line:lines) {
                int dx=(int)Math.floor((x-detail.bounds.left()-line.x)/line.scale);
                double dy=y-detail.bounds.top()+detail.scroll-line.y;
                if(dy<0 || dy>=font.lineHeight*line.scale || dx<0 || dx>=font.width(line.text)) continue;
                var style=font.getSplitter().componentStyleAtWidth(line.text,dx);
                if(style!=null && style.getInsertion()!=null) {
                    var target=SurvivalNote.valueOf(style.getInsertion());
                    if(!matches.contains(target)) { selectedCategory=target.category;resetSearch(); }
                    select(target);
                    int categoryRow=target.category.ordinal()*ROW;
                    if(categoryRow<categories.scroll || categoryRow+ROW+6>categories.scroll+categories.bounds.height()) categories.scrollTo(categoryRow);
                    int row=matches.indexOf(target)*ROW;
                    if(row<entries.scroll || row+ROW+6>entries.scroll+entries.bounds.height()) entries.scrollTo(row);
                    break;
                }
            }
            return true;
        }
        return false;
    }
    boolean scroll(double x,double y,double amount) {
        for(var pane:List.of(categories,entries,detail)) {
            if(pane.bounds.contains(x,y) || pane==entries && search.isMouseOver(x,y)) {
                pane.scrollTo(pane.scroll-(int)Math.round(amount*18));return true;
            }
        }
        return false;
    }
    private void resetSearch() { if(search.getValue().isEmpty()) filter("");else search.setValue(""); }
    boolean drag(double y) {
        if(dragging==null) return false;
        dragging.scrollTo(dragging.bar().rowAt(y,grab));return true;
    }
    void release() { dragging=null; }
    void blur() { release();search.setFocused(false); }
    void tick() { search.tick(); }
    boolean keyPressed(int key,int scan,int modifiers) {
        if(!search.isFocused()) return false;
        if(key==GLFW.GLFW_KEY_ESCAPE || key==GLFW.GLFW_KEY_ENTER || key==GLFW.GLFW_KEY_KP_ENTER) search.setFocused(false);
        else search.keyPressed(key,scan,modifiers);
        return true;
    }
    boolean charTyped(char c,int modifiers) { return search.isFocused() && search.charTyped(c,modifiers); }
}
