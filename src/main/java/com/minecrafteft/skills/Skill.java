package com.minecrafteft.skills;

import java.util.Locale;

public enum Skill {
    ENDURANCE("explosive_sprint","dual_hearts"),
    STRENGTH("cqc_fanatic","traceur"),
    HEALTH("hardened_bones","iron_skin","health_boost"),
    METABOLISM("fasting_master","efficient_stamina");
    public final String[] elites;
    Skill(String... elites) {this.elites=elites;}
    public String id() {return name().toLowerCase(Locale.ROOT);}
}
