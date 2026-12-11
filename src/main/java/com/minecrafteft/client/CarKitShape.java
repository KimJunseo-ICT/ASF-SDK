package com.minecrafteft.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;

/**
 * Car first aid kit (CAR, Med_Kit02): a red soft clamshell pouch with a grey cross and "АПТЕЧКА" print,
 * built like the Salewa kit (faceted solids, flat-shaded faces, planar pixel texels from
 * {@code car_kit_atlas.png}). Pure geometry (JOML only).
 * <p>
 * Case space: origin at the pouch centre, +Y up, +Z the printed front, about .60 wide, .34 tall, .15 deep
 * (the Salewa kit lying on its side). The zipper runs at z = 0 only from half height on the left side, over
 * the top and down to half height on the right side; below that the sides are sewn. So the pouch does not
 * fold open: once unzipped, the front shell is only eased forward a little, bending softly from just below the
 * zipper ends ({@link #BEND_START}) so a narrow gap opens along the top, wide enough to reach in and take a
 * tool out. The bend is a mesh deformation ({@link #front}, {@link #bend}), not a rigid lid.
 * <ul>
 * <li>{@link Part#BASE}: back shell with its half of the zipper tape, sewn side seams, top carry handle and side loop;</li>
 * <li>{@link Part#FRONT}: the front shell with the print, its half of the tape and an elastic pocket inside;
 * bent by a spread amount ({@link #front});</li>
 * <li>{@link Part#ZIP_PULL}: the slider with its black pull tab; {@link #zipPull} moves it along the zipper;</li>
 * <li>{@link Part#CONTENTS}: fixed filler in the base (dressing packs, tourniquet, elastic strap);</li>
 * <li>{@link Part#FRONT_PACKS}: plasters and a glove pack in the front pocket (bent with the front, {@link #frontPacks});</li>
 * <li>tools for the three treatment motions, each at its own origin with a stowed transform:
 * <ul>
 * <li>injection: {@link Part#SYRINGE}, {@link Part#PLUNGER} ({@link #plunger}), {@link Part#CAP} ({@link #cap});
 * built along X with the needle at -X, origin at the barrel centre, stowed by {@link #syringeStowed};</li>
 * <li>bandage: {@link Part#BANDAGE}, a gauze roll along X with a loose tail, origin at the roll centre,
 * stowed by {@link #bandageStowed};</li>
 * <li>pills (analgin style): {@link Part#PILL_BOX}, a carton along X, origin at its centre, stowed by
 * {@link #pillBoxStowed}; {@link Part#BLISTER} slides out of its +X end by {@link #blister}.</li>
 * </ul></li>
 * </ul>
 * {@link #layout} places everything for an opening amount: 0 closed, 1 open. Stages: unzip (the pull runs
 * from the left zipper end at half height over the top to the right end) [0, .5], the gap spreads [.5, 1].
 */
public final class CarKitShape {
    public static final float PIXEL=.0075F,FINE=.0045F,ATLAS=128;
    /** Half width, half height, half depth; corner radius, wall and edge bevel of each shell. */
    public static final float W=.300F,H=.170F,D=.075F,R=.050F,WALL=.006F,BEVEL=.034F;
    /** Height where the zipper ends on both sides. */
    public static final float ZIP_END=0;
    /** The front starts to bend here (a little below the zipper ends, where the sewn sides give). */
    public static final float BEND_START=-.060F;
    /** Lean of the top edge at full spread; the top of the gap opens about .07. */
    public static final float SPREAD_ANGLE=30,PLUNGER_TRAVEL=.070F,BLISTER_TRAVEL=.085F;
    private static final int SPLIT=3;
    private static final float TAPE=.012F;

    public enum Part {BASE,FRONT,ZIP_PULL,CONTENTS,FRONT_PACKS,SYRINGE,PLUNGER,CAP,BANDAGE,PILL_BOX,BLISTER}
    /** A part, its transform and the mesh to draw (the front and its packs are already bent). */
    public record Placed(Part part,Matrix4f transform,float[] mesh) {
        Placed(Part part,Matrix4f transform) {this(part,transform,CarKitShape.mesh(part));}
    }

    private static final FacetMesh.Material PRINT=new FacetMesh.Material(r(0,0,80,48),r(0,48,80,48),r(80,0,24,48),r(0,96,80,24),Float.NaN);
    private static final FacetMesh.Material SHELL=new FacetMesh.Material(r(0,48,80,48),r(0,48,80,48),r(80,0,24,48),r(0,96,80,24),Float.NaN);
    private static final FacetMesh.Material LINING=FacetMesh.Material.uniform(104,0,24,24);
    private static final FacetMesh.Material WEBBING=FacetMesh.Material.uniform(104,24,12,12);
    private static final FacetMesh.Material SLIDER=FacetMesh.Material.uniform(116,24,12,12);
    private static final FacetMesh.Material ELASTIC=FacetMesh.Material.uniform(80,48,24,6);
    private static final FacetMesh.Material POCKET=FacetMesh.Material.uniform(80,54,24,24);
    private static final FacetMesh.Material DRESSING=FacetMesh.Material.uniform(104,36,24,16);
    private static final FacetMesh.Material RUBBER=FacetMesh.Material.uniform(104,52,12,8);
    private static final FacetMesh.Material PLASTER=FacetMesh.Material.uniform(116,52,12,8);
    private static final FacetMesh.Material GLOVES=FacetMesh.Material.uniform(80,78,20,14);
    private static final FacetMesh.Material GAUZE=new FacetMesh.Material(r(104,60,16,12),r(104,60,16,12),r(116,72,12,12),r(104,60,16,12),Float.NaN);
    private static final FacetMesh.Material BOX=new FacetMesh.Material(r(80,92,24,12),r(80,92,24,12),r(104,84,12,8),r(80,104,24,8),Float.NaN);
    private static final FacetMesh.Material FOIL=FacetMesh.Material.uniform(80,112,24,10);
    private static final FacetMesh.Material BUBBLE=FacetMesh.Material.uniform(116,84,6,6);
    private static final FacetMesh.Material BARREL=FacetMesh.Material.uniform(104,96,24,10);
    private static final FacetMesh.Material ROD=FacetMesh.Material.uniform(104,106,24,6);
    private static final FacetMesh.Material STEEL=FacetMesh.Material.uniform(122,84,6,6);
    private static final FacetMesh.Material CAP_MAT=FacetMesh.Material.uniform(104,112,16,6);
    private static final FacetMesh.Material THUMB=FacetMesh.Material.uniform(120,112,8,8);
    /** Zipper tape strip: 64 texels along, 4 across (back beige, teeth, teeth, front beige). */
    private static final int[] TAPE_REGION=r(0,120,64,4);
    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}

    private static float[][] meshes;

    private CarKitShape() {}

    public static synchronized float[] mesh(Part part) {
        if(meshes==null) {
            meshes=new float[Part.values().length][];
            meshes[Part.BASE.ordinal()]=base();
            meshes[Part.FRONT.ordinal()]=subdivide(frontShell());
            meshes[Part.ZIP_PULL.ordinal()]=zipPullMesh();
            meshes[Part.CONTENTS.ordinal()]=contents();
            meshes[Part.FRONT_PACKS.ordinal()]=subdivide(frontPacksMesh());
            meshes[Part.SYRINGE.ordinal()]=syringe();
            meshes[Part.PLUNGER.ordinal()]=plungerMesh();
            meshes[Part.CAP.ordinal()]=capMesh();
            meshes[Part.BANDAGE.ordinal()]=bandage();
            meshes[Part.PILL_BOX.ordinal()]=pillBox();
            meshes[Part.BLISTER.ordinal()]=blisterMesh();
        }
        return meshes[part.ordinal()];
    }

    /** All parts for an opening amount (0 closed, 1 open); every tool stays stowed. */
    public static List<Placed> layout(float open) {
        open=Math.max(0,Math.min(1,open));
        var out=new ArrayList<Placed>();
        out.add(new Placed(Part.BASE,new Matrix4f()));
        out.add(new Placed(Part.CONTENTS,new Matrix4f()));
        out.add(new Placed(Part.ZIP_PULL,sliderAt(open)));
        var syringe=syringeStowed();
        out.add(new Placed(Part.SYRINGE,syringe));
        out.add(new Placed(Part.PLUNGER,new Matrix4f(syringe).mul(plunger(0))));
        out.add(new Placed(Part.CAP,new Matrix4f(syringe)));
        out.add(new Placed(Part.BANDAGE,bandageStowed()));
        var box=pillBoxStowed();
        out.add(new Placed(Part.PILL_BOX,box));
        out.add(new Placed(Part.BLISTER,new Matrix4f(box).mul(blister(0))));
        float spread=ease(open,.5F,1);
        out.add(new Placed(Part.FRONT,new Matrix4f(),front(spread)));
        out.add(new Placed(Part.FRONT_PACKS,new Matrix4f(),frontPacks(spread)));
        return out;
    }

    private static final java.util.Map<Integer,float[]> BENT=new java.util.LinkedHashMap<>(32,.75F,true) {
        @Override protected boolean removeEldestEntry(java.util.Map.Entry<Integer,float[]> e) {return size()>24;}
    };
    /** Front shell bent for a spread amount 0..1 (0 closed, 1 the full gap); quantised to 1/50 and cached. */
    public static float[] front(float spread) {return bent(Part.FRONT,spread);}
    /** The front pocket packs, bent with the front. */
    public static float[] frontPacks(float spread) {return bent(Part.FRONT_PACKS,spread);}
    private static synchronized float[] bent(Part part,float spread) {
        int q=Math.round(Math.max(0,Math.min(1,spread))*50);
        if(q==0) return mesh(part);
        return BENT.computeIfAbsent(part.ordinal()*100+q,k->deform(mesh(part),q/50F));
    }
    /**
     * Transform of the front at height {@code y} for a spread amount: the local lean the bend gives that row
     * (rotation about X through (y = {@link #BEND_START}, z = 0)). Use it to keep a hand or a tool on the top
     * edge of the gap, e.g. {@code bend(H, spread)}.
     */
    public static Matrix4f bend(float y,float spread) {
        float u=Math.max(0,Math.min(1,(y-BEND_START)/(H-BEND_START)));
        float angle=SPREAD_ANGLE*Math.max(0,Math.min(1,spread))*u*u*(3-2*u);
        return new Matrix4f().translate(0,BEND_START,0).rotateX((float)Math.toRadians(angle)).translate(0,-BEND_START,0);
    }
    private static float[] deform(float[] mesh,float spread) {
        var out=mesh.clone();
        for(int i=0;i<out.length;i+=8) {
            var m=bend(mesh[i+1],spread);
            var p=m.transformPosition(new Vector3f(mesh[i],mesh[i+1],mesh[i+2]));
            var n=m.transformDirection(new Vector3f(mesh[i+5],mesh[i+6],mesh[i+7])).normalize();
            out[i]=p.x;out[i+1]=p.y;out[i+2]=p.z;out[i+5]=n.x;out[i+6]=n.y;out[i+7]=n.z;
        }
        return out;
    }
    /**
     * Zipper slider for an unzip amount 0..1: 0 at the left end at half height (closed), 1 at the right end.
     * Local space: X along the zipper (travel direction), Y out of the pouch, Z across the tape.
     */
    public static Matrix4f zipPull(float amount) {
        var path=zipperPath();
        float[] len=new float[path.length];
        for(int i=1;i<path.length;i++) len[i]=len[i-1]+path[i].distance(path[i-1]);
        float s=Math.max(0,Math.min(1,amount))*len[path.length-1];
        int i=1;while(i<path.length-1 && len[i]<s) i++;
        float t=(s-len[i-1])/Math.max(1e-6F,len[i]-len[i-1]);
        var p=new Vector3f(path[i-1]).lerp(path[i],Math.max(0,Math.min(1,t)));
        var d=new Vector3f(path[i]).sub(path[i-1]);
        return new Matrix4f().translate(p).rotateZ((float)Math.atan2(d.y,d.x));
    }
    static Matrix4f sliderAt(float open) {
        return zipPull(ease(open,0,.5F));
    }

    public static Matrix4f syringeStowed() {return new Matrix4f().translate(.060F,-.095F,-D+WALL+.013F);}
    /** Plunger relative to the barrel for a press amount 0..1 (0 drawn back with a full dose). */
    public static Matrix4f plunger(float press) {return new Matrix4f().translate(-PLUNGER_TRAVEL*Math.max(0,Math.min(1,press)),0,0);}
    /** Cap relative to the barrel, pulled off along the needle by {@code distance} blocks. */
    public static Matrix4f cap(float distance) {return new Matrix4f().translate(-distance,0,0);}
    /** Bandage roll (axis along X) standing in the left of the base with its axis vertical. */
    public static Matrix4f bandageStowed() {return new Matrix4f().translate(-.190F,.030F,-D+WALL+.033F).rotateZ((float)Math.toRadians(90));}
    public static Matrix4f pillBoxStowed() {return new Matrix4f().translate(.040F,.070F,-D+WALL+.011F);}
    /** Blister strip relative to the carton, slid out of its +X end by an amount 0..1. */
    public static Matrix4f blister(float out) {return new Matrix4f().translate(BLISTER_TRAVEL*Math.max(0,Math.min(1,out)),0,0);}

    /** Zipper centreline at z = 0: left end at half height, up the left side, over the top, down to the right end. */
    private static Vector3f[] zipperPath() {
        var o=FacetMesh.outline(W+.002F,H+.002F,R,0);
        int[] order={5,4,3,2,1,0};
        var out=new Vector3f[order.length+2];
        out[0]=new Vector3f(-W-.002F,ZIP_END,0);
        for(int i=0;i<order.length;i++) out[i+1]=o[order[i]];
        out[out.length-1]=new Vector3f(W+.002F,ZIP_END,0);
        return out;
    }

    /** Splits every quad into {@link #SPLIT} x {@link #SPLIT} (bilinear) so the front can bend smoothly. */
    private static float[] subdivide(float[] mesh) {
        int n=SPLIT;
        var out=new float[mesh.length*n*n];
        int o=0;
        for(int q=0;q+31<mesh.length;q+=32) {
            for(int a=0;a<n;a++) for(int b=0;b<n;b++) {
                float[][] corners={{a/(float)n,b/(float)n},{(a+1)/(float)n,b/(float)n},{(a+1)/(float)n,(b+1)/(float)n},{a/(float)n,(b+1)/(float)n}};
                for(var c:corners) {
                    float s0=c[0],t0=c[1];
                    for(int i=0;i<8;i++) {
                        float v0=mesh[q+i],v1=mesh[q+8+i],v2=mesh[q+16+i],v3=mesh[q+24+i];
                        out[o++]=(1-t0)*((1-s0)*v0+s0*v1)+t0*((1-s0)*v3+s0*v2);
                    }
                }
            }
        }
        return out;
    }

    private static float[] base() {
        var m=new FacetMesh(PIXEL,ATLAS);
        m.tray(SHELL,LINING,W,H,R,WALL,BEVEL,-D,0);
        tape(m,-TAPE,0,0,2);
        // Thin carry handle arching over the top, sewn to the back half.
        handle(m);
        // Webbing loop on the right side near the top.
        m.chamfered(WEBBING,W-.004F,H-.075F,-.052F,W+.010F,H-.035F,-.026F,.002F);
        // Sewn seams where there is no zipper: both sides below the zipper ends and the bottom edge.
        m.chamfered(SHELL,-W+R,-H-.003F,-.006F,W-R,-H+.006F,.006F,.003F);
        for(int side=-1;side<=1;side+=2) {
            float x0=side<0?-W-.004F:W-.006F,x1=side<0?-W+.006F:W+.004F;
            m.chamfered(SHELL,x0,-H+R*.6F,-.006F,x1,ZIP_END+.004F,.006F,.003F);
        }
        return m.finish();
    }

    /** Front shell: print, its half of the tape, the pocket on the inside. */
    private static float[] frontShell() {
        var m=new FacetMesh(PIXEL,ATLAS);
        m.tray(PRINT,LINING,W,H,R,WALL,BEVEL,D,0);
        tape(m,0,TAPE,2,4);
        // Elastic mesh pocket on the inside, its band along the top.
        m.chamfered(POCKET,-W+.030F,ZIP_END+.015F,D-WALL-.010F,W-.030F,H-.042F,D-WALL-.006F,.002F);
        m.chamfered(ELASTIC,-W+.030F,H-.052F,D-WALL-.012F,W-.030F,H-.040F,D-WALL-.006F,.0015F);
        return m.finish();
    }

    /** Zipper tape and teeth along the path, z0..z1, using tape rows v0..v1. */
    private static void tape(FacetMesh m,float z0,float z1,int v0,int v1) {
        var path=zipperPath();
        float per=16*PIXEL;
        for(int i=1;i<path.length;i++) {
            var a=path[i-1];var b=path[i];
            float length=a.distance(b);
            int pieces=Math.max(1,(int)Math.ceil(length/per));
            var dir=new Vector3f(b).sub(a);
            var out=new Vector3f(dir.y,-dir.x,0).normalize();
            for(int k=0;k<pieces;k++) {
                var p0=new Vector3f(a).lerp(b,k/(float)pieces);var p1=new Vector3f(a).lerp(b,(k+1)/(float)pieces);
                float u1=Math.min(TAPE_REGION[2]-.02F,length/pieces/PIXEL);
                float x=TAPE_REGION[0],y=TAPE_REGION[1];
                var q=new Vector3f[]{new Vector3f(p0.x,p0.y,z0),new Vector3f(p1.x,p1.y,z0),new Vector3f(p1.x,p1.y,z1),new Vector3f(p0.x,p0.y,z1)};
                m.quadUV(out,q,new float[][]{{x,y+v0},{x+u1,y+v0},{x+u1,y+v1},{x,y+v1}});
            }
        }
    }

    /** Flat black strap arching over the top from x = -.11 to .11. */
    private static void handle(FacetMesh m) {
        int n=10;float z0=-.044F,z1=-.028F,th=.004F;
        var inner=new Vector3f[n+1];var outer=new Vector3f[n+1];
        for(int i=0;i<=n;i++) {
            double t=Math.PI*i/n;
            float x=-.11F*(float)Math.cos(t),y=H-.004F+.045F*(float)Math.sin(t);
            float nx=(float)(Math.cos(t)*.045/.11),ny=(float)Math.sin(t);
            var nrm=new Vector3f(nx,ny,0).normalize();
            inner[i]=new Vector3f(x,y,0);outer[i]=new Vector3f(x+nrm.x*th,y+nrm.y*th,0);
        }
        for(int i=0;i<n;i++) {
            var a=inner[i];var b=inner[i+1];var c=outer[i+1];var d=outer[i];
            var out=new Vector3f(d).sub(a);
            m.quad(WEBBING,out,new Vector3f(d.x,d.y,z0),new Vector3f(c.x,c.y,z0),new Vector3f(c.x,c.y,z1),new Vector3f(d.x,d.y,z1));
            m.quad(WEBBING,out.negate(),new Vector3f(a.x,a.y,z0),new Vector3f(b.x,b.y,z0),new Vector3f(b.x,b.y,z1),new Vector3f(a.x,a.y,z1));
            m.quad(WEBBING,new Vector3f(0,0,1),new Vector3f(a.x,a.y,z1),new Vector3f(b.x,b.y,z1),new Vector3f(c.x,c.y,z1),new Vector3f(d.x,d.y,z1));
            m.quad(WEBBING,new Vector3f(0,0,-1),new Vector3f(a.x,a.y,z0),new Vector3f(b.x,b.y,z0),new Vector3f(c.x,c.y,z0),new Vector3f(d.x,d.y,z0));
        }
        // Stitched tabs where the strap meets the pouch.
        for(int side=-1;side<=1;side+=2)
            m.chamfered(WEBBING,side*.11F-.014F,H-.020F,z0-.003F,side*.11F+.014F,H+.004F,z1+.003F,.002F);
    }

    /** Slider body on the tape with a pull tab trailing behind it. */
    private static float[] zipPullMesh() {
        var m=new FacetMesh(FINE,ATLAS);
        m.chamfered(SLIDER,-.012F,-.002F,-.009F,.012F,.008F,.009F,.002F);
        m.chamfered(SLIDER,-.020F,.004F,-.003F,-.006F,.010F,.003F,.0015F);
        m.chamfered(WEBBING,-.046F,.005F,-.007F,-.018F,.010F,.007F,.0015F);
        return m.finish();
    }

    /** Fixed filler: elastic strap, two dressing packs on the right, a folded tourniquet under the bandage. */
    private static float[] contents() {
        var m=new FacetMesh(PIXEL,ATLAS);
        float floor=-D+WALL;
        m.chamfered(ELASTIC,-W+.020F,-.010F,floor,W-.020F,.004F,floor+.006F,.0015F);
        m.chamfered(DRESSING,.195F,-.145F,floor,.272F,-.010F,floor+.018F,.004F);
        m.chamfered(DRESSING,.130F,.020F,floor,.272F,.140F,floor+.014F,.004F);
        m.rodX(RUBBER,-.255F,-.120F,-.098F,floor+.016F,.016F,.016F,10);
        m.rodX(RUBBER,-.250F,-.125F,-.130F,floor+.013F,.013F,.013F,10);
        return m.finish();
    }

    /** Plaster strips and a glove pack tucked under the front pocket band (closed). */
    private static float[] frontPacksMesh() {
        var m=new FacetMesh(PIXEL,ATLAS);
        float z=D-WALL-.010F;
        m.chamfered(GLOVES,-.240F,.022F,z-.014F,-.060F,.120F,z,.004F);
        for(int i=0;i<3;i++) {
            float x=-.030F+.085F*i;
            m.chamfered(PLASTER,x,.030F,z-.008F,x+.070F,.122F,z,.002F);
        }
        return m.finish();
    }

    /** Disposable syringe: barrel with graduations, finger flange, hub and needle. */
    private static float[] syringe() {
        var m=new FacetMesh(FINE,ATLAS);
        m.rodX(BARREL,-.050F,.050F,0,0,.0110F,.0110F,8);
        m.chamfered(BARREL,.047F,-.022F,-.005F,.054F,.022F,.005F,.002F);
        m.rodX(BARREL,-.058F,-.050F,0,0,.0060F,.0045F,8);
        m.rodX(STEEL,-.090F,-.058F,0,0,.0013F,.0013F,4);
        return m.finish();
    }

    /** Plunger rod with its rubber tip inside the barrel and the thumb press. */
    private static float[] plungerMesh() {
        var m=new FacetMesh(FINE,ATLAS);
        m.rodX(THUMB,.030F,.038F,0,0,.0098F,.0098F,8);
        m.rodX(ROD,.038F,.112F,0,0,.0050F,.0050F,6);
        m.rodX(THUMB,.112F,.118F,0,0,.0160F,.0160F,8);
        return m.finish();
    }

    private static float[] capMesh() {
        var m=new FacetMesh(FINE,ATLAS);
        m.rodX(CAP_MAT,-.104F,-.054F,0,0,.0052F,.0070F,8);
        return m.finish();
    }

    /** Gauze roll: axis along X, .075 wide, .033 radius, with a short loose tail hanging from the -Y side. */
    private static float[] bandage() {
        var m=new FacetMesh(PIXEL,ATLAS);
        m.rodX(GAUZE,-.0375F,.0375F,0,0,.033F,.033F,12);
        m.chamfered(GAUZE,-.036F,-.050F,.024F,.036F,-.002F,.028F,.001F);
        return m.finish();
    }

    /** Analgin-style carton: .100 long (X), .046 tall (Y), .022 deep (Z), centred. */
    private static float[] pillBox() {
        var m=new FacetMesh(PIXEL,ATLAS);
        m.chamfered(BOX,-.050F,-.023F,-.011F,.050F,.023F,.011F,.0015F);
        return m.finish();
    }

    /** Foil blister strip with two rows of five pills, centred inside the carton. */
    private static float[] blisterMesh() {
        var m=new FacetMesh(FINE,ATLAS);
        m.chamfered(FOIL,-.046F,-.019F,-.006F,.046F,.019F,-.003F,.0008F);
        for(int row=0;row<2;row++) for(int i=0;i<5;i++)
            m.disc(BUBBLE,-.036F+.018F*i,row==0?.0085F:-.0085F,-.003F,.002F,.0065F,8,.0015F);
        return m.finish();
    }

    private static float ease(float t,float start,float end) {
        float u=Math.max(0,Math.min(1,(t-start)/(end-start)));
        return u*u*(3-2*u);
    }
}
