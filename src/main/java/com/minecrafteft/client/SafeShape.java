package com.minecrafteft.client;

import org.joml.Matrix4f;

/**
 * Small floor safe: worn charcoal steel box with a flush door hung on two barrel hinges at the viewer's right, a white
 * control plate with a key cylinder and a combination dial. Salewa-style flat facets and pixel atlas
 * ({@code textures/block/safe_atlas.png}, 256x256 texels written x2, generator {@code tools/GenerateSafeAtlas.java}).
 * Pure JOML, no game classes.
 * <p>
 * Units are blocks. Origin is the centre of the bottom, +Y up, -Z the front. {@link #carcass()} is fixed;
 * {@link #door()} (1/64 texels) and {@link #hardware()} (plate, key and dial, 1/128 texels) turn together about the
 * vertical hinge axis at ({@link #HINGE_X}, {@link #HINGE_Z}); a positive turn swings the free left edge outwards.
 */
public final class SafeShape {
    public static final float PIXEL=1/64F,FINE=1/128F;
    public static final float WIDTH=52*PIXEL,HEIGHT=60*PIXEL,DEPTH=50*PIXEL;
    private static final float HW=WIDTH/2,HD=DEPTH/2,H=HEIGHT,LIP=2*PIXEL,WALL=4*PIXEL,DOOR=.07F;
    /** Door front plane and hinge axis. */
    static final float FRONT=-HD-.004F;
    public static final float HINGE_X=-HW-.014F,HINGE_Z=-HD-.012F;
    private static final float[] HINGES={.20F,.74F};
    static final float PANEL_Y=.52F,PLATE_X=.115F,KEY_X=.215F,DIAL_X=-.06F;

    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    static final FacetMesh.Material BODY=new FacetMesh.Material(r(0,0,64,64),r(0,64,64,64),r(64,0,64,64),r(64,64,64,64),Float.NaN);
    static final FacetMesh.Material INNER=FacetMesh.Material.uniform(192,0,64,64);
    static final FacetMesh.Material DOOR_MAT=new FacetMesh.Material(r(128,64,48,56),r(128,0,48,56),r(176,0,8,56),r(184,0,48,8),Float.NaN);
    static final FacetMesh.Material HINGE=FacetMesh.Material.uniform(184,8,16,16);
    static final FacetMesh.Material PLATE=new FacetMesh.Material(r(52,128,4,4),r(0,128,44,20),r(52,128,4,4),r(52,128,4,4),Float.NaN);
    static final FacetMesh.Material KEY=new FacetMesh.Material(r(48,128,8,8),r(48,128,8,8),r(56,128,4,4),r(56,128,4,4),Float.NaN);
    static final FacetMesh.Material DIAL=new FacetMesh.Material(r(64,128,24,24),r(64,128,24,24),r(88,128,4,4),r(88,128,4,4),Float.NaN);
    static final FacetMesh.Material KNOB=new FacetMesh.Material(r(96,128,16,16),r(96,128,16,16),r(88,128,4,4),r(88,128,4,4),Float.NaN);

    private static float[] carcass,door,hardware;
    private SafeShape() {}
    public static float[] carcass() { if(carcass==null) carcass=buildCarcass(); return carcass; }
    public static float[] door() { if(door==null) door=buildDoor(); return door; }
    public static float[] hardware() { if(hardware==null) hardware=buildHardware(); return hardware; }

    private static float[] buildCarcass() {
        var m=new FacetMesh(PIXEL,256);
        // Outer skin: sides, top, bottom and back. The front LIP border frames the door.
        for(float s:new float[]{-1,1}) {
            float a=s*HW,b=s*(HW-LIP);
            m.chamfered(BODY,Math.min(a,b),0,-HD,Math.max(a,b),H,HD,.006F);
        }
        m.chamfered(BODY,-HW+LIP,H-LIP,-HD,HW-LIP,H,HD,.004F);
        m.chamfered(BODY,-HW+LIP,0,-HD,HW-LIP,LIP,HD,.004F);
        m.chamfered(BODY,-HW+LIP,LIP,HD-LIP,HW-LIP,H-LIP,HD,.003F);
        // Thick inner walls behind the door recess, a middle shelf.
        float z0=-HD+DOOR+.004F;
        for(float s:new float[]{-1,1}) {
            float a=s*(HW-LIP),b=s*(HW-WALL);
            m.chamfered(INNER,Math.min(a,b),LIP,z0,Math.max(a,b),H-LIP,HD-LIP,.002F);
        }
        m.chamfered(INNER,-HW+WALL,H-WALL,z0,HW-WALL,H-LIP,HD-LIP,.002F);
        m.chamfered(INNER,-HW+WALL,LIP,z0,HW-WALL,WALL,HD-LIP,.002F);
        m.chamfered(INNER,-HW+WALL,WALL,HD-WALL,HW-WALL,H-WALL,HD-LIP,.002F);
        m.chamfered(INNER,-HW+WALL,.455F,z0+.01F,HW-WALL,.475F,HD-WALL,.003F);
        // Fixed hinge knuckles on the body side, between the door knuckles.
        for(float y:HINGES) {
            int from=m.size();
            m.rodX(HINGE,-.028F,.028F,0,0,.016F,.016F,8);
            m.transform(from,new Matrix4f().translate(HINGE_X,y+.083F,HINGE_Z).rotateZ((float)Math.PI/2));
            m.chamfered(HINGE,-HW-.004F,y+.06F,HINGE_Z-.006F,-HW+.002F,y+.106F,-HD+.05F,.002F);
        }
        return m.finish();
    }

    private static float[] buildDoor() {
        var m=new FacetMesh(PIXEL,256);
        m.chamfered(DOOR_MAT,-HW+LIP,LIP,FRONT,HW-LIP,H-LIP,FRONT+DOOR,.006F);
        // Door knuckles on the hinge axis with their leaves across onto the door face.
        for(float y:HINGES) {
            int from=m.size();
            m.rodX(HINGE,-.055F,.055F,0,0,.017F,.017F,8);
            m.transform(from,new Matrix4f().translate(HINGE_X,y,HINGE_Z).rotateZ((float)Math.PI/2));
            m.chamfered(HINGE,HINGE_X,y-.045F,FRONT-.008F,-HW+LIP+.05F,y+.045F,FRONT+.002F,.003F);
        }
        return m.finish();
    }

    private static float[] buildHardware() {
        var m=new FacetMesh(FINE,256);
        // White control plate, rounded by a heavy chamfer.
        float pw=44*FINE/2,ph=20*FINE/2;
        m.chamfered(PLATE,PLATE_X-pw,PANEL_Y-ph,FRONT-.012F,PLATE_X+pw,PANEL_Y+ph,FRONT+.002F,.03F);
        // Discs are built facing +Z at mirrored X, then turned to face the front.
        var turn=new Matrix4f().rotateY((float)Math.PI);
        int from=m.size();
        m.disc(KEY,-KEY_X,PANEL_Y,-FRONT+.010F,-FRONT+.022F,4*FINE,12,.003F);
        m.disc(DIAL,-DIAL_X,PANEL_Y,-FRONT-.002F,-FRONT+.016F,12*FINE,20,.004F);
        m.disc(KNOB,-DIAL_X,PANEL_Y,-FRONT+.014F,-FRONT+.040F,8*FINE,16,.005F);
        m.transform(from,turn);
        return m.finish();
    }
}
