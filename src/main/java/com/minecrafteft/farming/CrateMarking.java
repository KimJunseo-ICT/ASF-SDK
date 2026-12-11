package com.minecrafteft.farming;

/** Painted marking on a supply crate's front panel; {@link #NONE} is the original unmarked crate kept for old worlds. */
public enum CrateMarking {
    NONE(""),TOOLS("crate_tools"),RATIONS("crate_rations"),MEDICAL("crate_medical");
    private final String texture;
    CrateMarking(String texture) { this.texture=texture; }
    /** Texture name under {@code textures/block/markings/}, empty for none. */
    public String texture() { return texture; }
}
