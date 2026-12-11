package com.minecrafteft.client;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import java.util.List;
import java.util.Locale;
import java.text.Normalizer;
import java.util.regex.Pattern;

enum SurvivalNote {
    Sto01("personal_stash_1","컨테이너 식 개인 창고 [1레벨]","Container self-storage [Lv.1]",SurvivalNoteCategory.STRUCTURES,"personal_stash"),
    Sto02("personal_stash_2","컨테이너 식 개인 창고 [2레벨]","Container self-storage [Lv.2]",SurvivalNoteCategory.STRUCTURES,"personal_stash"),
    Sto03("personal_stash_3","컨테이너 식 개인 창고 [3레벨]","Container self-storage [Lv.3]",SurvivalNoteCategory.STRUCTURES,"personal_stash"),
    Sto04("personal_stash_4","컨테이너 식 개인 창고 [4레벨]","Container self-storage [Lv.4]",SurvivalNoteCategory.STRUCTURES,"personal_stash"),
    Case_L01("large_weapon_case","대형 특수 무기 보관함","Large special weapon case",SurvivalNoteCategory.CASES,"weapon_case","capacity","footprint"),
    Case_M01("common_weapon_case","무기 보관함","Weapon case",SurvivalNoteCategory.CASES,"weapon_case","capacity","footprint"),
    Case_M02("weapon_case","특수 무기 보관함","Special weapon case",SurvivalNoteCategory.CASES,"weapon_case","capacity","footprint"),
    Bag01("tactical_sling_khaki","택티컬 슬링백 (카키)","Tactical sling bag (Khaki)",SurvivalNoteCategory.BAGS,"backpack_group","capacity","footprint"),
    Bag02("lbt_8005a_day_pack","LBT-8005A 데이 팩 배낭","LBT-8005A Day Pack backpack (MultiCam Black)",SurvivalNoteCategory.BAGS,"backpack_group","capacity","footprint"),
    Bag03("hazard4_takedown_sling","Hazard 4 테이크다운 슬링백 (멀티캠)","Hazard 4 Takedown sling backpack (MultiCam)",SurvivalNoteCategory.BAGS,"backpack_group","capacity","footprint"),
    Bag04("blackjack_50","Mystery Ranch 블랙잭 50 배낭 (멀티캠)","Mystery Ranch Blackjack 50 backpack (MultiCam)",SurvivalNoteCategory.BAGS,"backpack_group","capacity","footprint"),
    Med_Injector01("morphine_injector","모르핀 주사기","Morphine injector",SurvivalNoteCategory.MEDICAL,"injectors","uses","use_time"),
    Med_Injector02("propital_injector","프로피탈 재생 자극제 주사기","Propital regenerative stimulant injector",SurvivalNoteCategory.MEDICAL,"injectors","uses","use_time"),
    Med_Injector03("zagustin_injector","자구스틴 지혈제 주사기","Zagustin hemostatic drug injector",SurvivalNoteCategory.MEDICAL,"injectors","uses","use_time"),
    Med_Injector04("sj6_injector","SJ6 TGLabs 전투 자극제 주사기","SJ6 TGLabs Combat stimulant injector",SurvivalNoteCategory.MEDICAL,"injectors","uses","use_time"),
    Med_Injector05("etg_change_injector","eTG-change 재생 자극제 주사기","eTG-change regenerative stimulant injector",SurvivalNoteCategory.MEDICAL,"injectors","uses","use_time"),
    Med_Injector06("adrenaline_injector","아드레날린 주사기","Adrenaline injector",SurvivalNoteCategory.MEDICAL,"injectors","uses","use_time"),
    Med_Kit01("ai2_medikit","AI-2 응급 치료 키트","AI-2 medkit",SurvivalNoteCategory.MEDICAL,"medkit","uses","use_time","healing"),
    Med_Kit02("car_medikit","차량용 응급 치료 키트","Car first aid kit",SurvivalNoteCategory.MEDICAL,"medkit","uses","use_time","healing"),
    Med_Kit03("ifak_medikit","IFAK 개인 전술 구급키트","IFAK personal tactical first aid kit",SurvivalNoteCategory.MEDICAL,"medkit","uses","use_time","healing"),
    Med_Kit04("salewa_medikit","Salewa 응급 치료 키트","Salewa first aid kit",SurvivalNoteCategory.MEDICAL,"medkit","uses","use_time","healing"),
    Med_Kit05("afak_medikit","AFAK 개인 전술 응급 처치 키트","AFAK tactical individual first aid kit",SurvivalNoteCategory.MEDICAL,"medkit","uses","use_time","healing"),
    Med_Splint02("alu_splint","알루미늄 부목","Immobilizing splint (alu)",SurvivalNoteCategory.MEDICAL,"injury_tools","uses","use_time","cures"),
    Med_painkillers01("analgin_painkillers","아날긴 진통제","Analgin painkillers",SurvivalNoteCategory.MEDICAL,"painkiller_group","uses","use_time","effect"),
    Pouch01("secure_container_alpha","보안 컨테이너 알파","Secure container Alpha",SurvivalNoteCategory.SECURE,"secure_container","capacity","footprint"),
    Dogtag01("basic_dogtag","기본 인식표","Basic dogtag",SurvivalNoteCategory.DOGTAGS,"dogtag_group"),
    Special_Case01("weapon_case_elmo","특수 무기 보관함 (ELMO)","Special weapon case (ELMO)",SurvivalNoteCategory.SPECIAL,"weapon_case","capacity","footprint"),
    Special_Case02("weapon_case_ar_team","특수 무기 보관함 (AR Team)","Special weapon case (AR Team)",SurvivalNoteCategory.SPECIAL,"weapon_case","capacity","footprint"),
    Special_Case03("weapon_case_hide404","특수 무기 보관함 (H.I.D.E. 404)","Special weapon case (H.I.D.E. 404)",SurvivalNoteCategory.SPECIAL,"weapon_case","capacity","footprint"),
    SE_01("light_bleeding", "가벼운 출혈", "Light Bleeding", Risk.MEDIUM, "injury"),
    SE_02("heavy_bleeding", "과다 출혈", "Heavy Bleeding", Risk.HIGH, "injury"),
    SE_03("fresh_wound", "급성 상처", "Fresh Wound", Risk.LOW, "injury"),
    SE_04("fracture", "골절 - 팔", "Fracture - Arm", Risk.LOW, "injury"),
    SE_05("fracture", "골절 - 다리", "Fracture - Leg", Risk.HIGH, "injury"),
    SE_06("dehydration", "탈수증", "Dehydration", Risk.MEDIUM, "injury"),
    SE_07("malnutrition", "영양실조", "Malnutrition", Risk.MEDIUM, "injury"),
    SE_08("fatigue", "탈진", "Fatigue", Risk.LOW, "debuff"),
    SE_09("tunnel_vision", "터널 시야", "Tunnel Vision", Risk.NONE, "debuff"),
    SE_10("on_painkillers", "진통제 복용", "On_Painkillers", Risk.NONE, "painkiller_group");

    enum Risk {
        HIGH("High",0xFF7878), MEDIUM("Medium",0xFFAD65), LOW("Low",0x8FD8F7), NONE("",0);
        final String label;
        final int color;
        Risk(String label,int color) { this.label=label;this.color=color; }
    }
    private static final List<SurvivalNote> ORDER=List.of(values());
    private static final Pattern LINK=Pattern.compile("\\{(SE_\\d{2})}");
    final String icon,korean,english,group;
    final SurvivalNoteCategory category;
    final List<String> attributes;
    private final String itemId;
    private net.minecraft.world.item.ItemStack preview;
    final Risk risk;
    SurvivalNote(String icon,String korean,String english,Risk risk,String group) {
        this.icon=icon;this.korean=korean;this.english=english;this.risk=risk;this.group=group;
        category=SurvivalNoteCategory.STATUS;attributes=List.of();itemId="";
    }
    SurvivalNote(String itemId,String korean,String english,SurvivalNoteCategory category,String group,String... attributes) {
        this.itemId=itemId;this.korean=korean;this.english=english;this.category=category;this.group=group;
        icon="";risk=Risk.NONE;this.attributes=List.of(attributes);
    }
    private static String normalize(String value) {
        return Normalizer.normalize(value,Normalizer.Form.NFKC).toLowerCase(Locale.ROOT)
                .replace("_","").replace("-","").replaceAll("\\s+","");
    }
    static List<SurvivalNote> find(SurvivalNoteCategory category,String text) {
        String needle=normalize(text);
        return ORDER.stream().filter(n->n.category==category && (normalize(n.korean).contains(needle) || normalize(n.english).contains(needle))).toList();
    }
    String label() {
        if(category!=SurvivalNoteCategory.STATUS) return Component.translatable("note.minecrafteft."+name()+".name").getString();
        String key=switch(this) {
            case SE_04 -> "fracture_arm";
            case SE_05 -> "fracture_leg";
            default -> icon;
        };
        return Component.translatable("status.minecrafteft."+key).getString();
    }
    String title() {
        return normalize(label()).equals(normalize(english))?label():label()+" ("+english+")";
    }
    String bilingualTitle() { return korean+" ("+english+")"; }
    void drawIcon(net.minecraft.client.gui.GuiGraphics graphics,int x,int y,int size) {
        if(category==SurvivalNoteCategory.STATUS) { StatusPresentation.icon(graphics,icon,x,y,size,1);return; }
        if(preview==null) preview=new net.minecraft.world.item.ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(
                net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("minecrafteft",itemId)));
        LoadoutPanel.stack(graphics,preview,x,y,size,size);
    }
    static MutableComponent text(String key) { return Component.translatable("note.minecrafteft."+key); }
    MutableComponent field(String key) { return text(name()+"."+key); }
    static Component linkedText(String source) {
        var result=Component.empty();
        var matcher=LINK.matcher(source);
        int from=0;
        while(matcher.find()) {
            var target=valueOf(matcher.group(1));
            result.append(source.substring(from,matcher.start()));
            result.append(Component.literal(target.label()).withStyle(style->style.withColor(0x82D9FF)
                    .withUnderlined(true).withInsertion(target.name())));
            from=matcher.end();
        }
        return result.append(source.substring(from));
    }
}
