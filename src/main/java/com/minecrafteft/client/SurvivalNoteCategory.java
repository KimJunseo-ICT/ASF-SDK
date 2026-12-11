package com.minecrafteft.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

enum SurvivalNoteCategory {
    STRUCTURES("main_1","structure","structures"),CASES("main_2","case","storage"),
    BAGS("main_3","bag","backpacks"),MEDICAL("main_4","med_item","medical"),
    SECURE("main_5","secure_container","secure_containers"),DOGTAGS("main_6","dogtag","dogtags"),
    SPECIAL("main_7","special_item","special"),STATUS("main_8","status_effect","");
    final String id,artwork,labelKey;
    SurvivalNoteCategory(String id,String artwork,String labelKey) { this.id=id;this.artwork=artwork;this.labelKey=labelKey; }
    Component label() { return this==STATUS?SurvivalNote.text("category"):Component.translatable("category.minecrafteft."+labelKey); }
    void drawIcon(GuiGraphics graphics,int x,int y,int size) {
        if(this==STATUS) StatusPresentation.icon(graphics,artwork,x,y,size,1);
        else CategoryArtwork.draw(graphics,artwork,x,y,size);
    }
}
