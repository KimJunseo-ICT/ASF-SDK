package com.minecrafteft.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;
import java.util.List;

/**
 * IFAK digital-camo rip-away pouch, built like the Salewa and AFAK kits
 * (faceted solids, flat-shaded faces, planar pixel-art texels from {@code ifak_pouch_atlas.png}).
 * Pure geometry (JOML only), shared by the held item and the use animation.
 * <p>
 * Pouch space: origin at the zipper seam centre, +Y up, +Z the front with the grey cross patch, -Z the rigid
 * MOLLE back panel. About .22 wide, .28 tall and .13 deep.
 * <ul>
 * <li>{@link Part#BACK_SHELL}: back tray, rigid MOLLE panel with two vertical straps (looping over the top,
 * snapped at the bottom) and the chunky zipper tape around the sides and top;</li>
 * <li>{@link Part#FRONT_SHELL}: the domed lid, hinged along the bottom seam ({@link #lid}), with the cross patch;</li>
 * <li>{@link Part#PULL_TAB}: the "IFAK" pull tab sewn to the lid top, lifting on its own hinge ({@link #tab});</li>
 * <li>{@link Part#ZIP_PULL}: two sliders riding the zipper ({@link #zipper});</li>
 * <li>contents, each centred on its own origin and placed by {@link #stowed}: tourniquet, Israeli bandage and
 * compressed gauze stand in the back tray; the tape roll, nasopharyngeal airway and gloves sit in the lid.</li>
 * </ul>
 * {@link #layout} places everything for an opening amount: 0 zipped, 1 lid folded open.
 * The tab stays against the front shell as it falls open at the end of the zipper pull.
 */
public final class IfakPouchShape {
    public static final float PIXEL=.0085F,FINE=.0045F,ATLAS=128;
    public static final float W=.108F,H=.140F,RADIUS=.032F,WALL=.007F;
    /** Back tray floor, front dome face and the back panel. */
    public static final float BACK=-.045F,FRONT=.072F,PANEL=-.054F,PANEL_W=.098F,PANEL_H=.128F;
    public static final float LID_ANGLE=110,TAB_ANGLE=-70;
    /** Hinge of the lid: the bottom seam. */
    public static final Vector3f HINGE=new Vector3f(0,-H+.004F,.002F);
    /** Hinge of the pull tab, where it is sewn to the lid top. */
    public static final Vector3f TAB_HINGE=new Vector3f(0,H+.003F,.028F);
    private static final float ZIP_OUT=.006F,ZIP_START=-H+.036F;

    public enum Part {BACK_SHELL,FRONT_SHELL,PULL_TAB,ZIP_PULL,TOURNIQUET,BANDAGE,GAUZE,TAPE,AIRWAY,GLOVES}
    public record Placed(Part part,Matrix4f transform) {}

    /** Texture regions {x,y,w,h} for faces facing +Z, -Z, ±X and ±Y; {@code top} as in the AFAK (NaN centres the solid). */
    record Material(int[] z,int[] back,int[] x,int[] y,float top) {}
    static final Material SHELL=new Material(r(0,0,32,36),r(32,0,32,36),r(64,0,16,36),r(80,0,32,16),H+.013F);
    static final Material LINING=uniform(r(0,72,32,32));
    static final Material PANEL_MAT=uniform(r(96,72,32,36));
    static final Material WEB=new Material(r(0,36,32,8),r(0,36,32,8),r(0,36,4,8),r(0,36,32,8),Float.NaN);
    static final Material STRAP=uniform(r(120,28,8,36));
    static final Material ZIP=uniform(r(80,16,32,8));
    static final Material LABEL=new Material(r(0,104,28,16),r(0,104,28,16),r(120,28,8,36),r(0,104,28,16),Float.NaN);
    static final Material LABEL_TOP=new Material(r(0,120,28,8),r(0,120,28,8),r(120,28,8,36),r(0,120,28,8),Float.NaN);
    static final Material PATCH=new Material(r(112,16,12,12),r(112,16,12,12),r(32,36,4,8),r(32,36,4,8),Float.NaN);
    static final Material ELASTIC=uniform(r(112,0,16,8));
    static final Material SNAP=uniform(r(112,8,8,8));
    static final Material PULL=uniform(r(120,8,8,8));
    static final Material TOURNIQUET=uniform(r(0,48,16,24));
    static final Material ROD=uniform(r(64,36,16,8));
    static final Material TAB=uniform(r(80,36,8,8));
    static final Material GAUZE=uniform(r(16,48,16,20));
    static final Material BANDAGE=uniform(r(32,48,16,24));
    static final Material TAPE=uniform(r(48,48,20,20));
    static final Material GLOVE=uniform(r(68,48,16,12));
    static final Material AIRWAY=uniform(r(88,36,12,12));
    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    private static Material uniform(int[] region) {return new Material(region,region,region,region,Float.NaN);}

    private static float[][] meshes;

    private IfakPouchShape() {}

    /** Baked quads of one part: x, y, z, u, v, nx, ny, nz per vertex, four vertices per quad. */
    public static synchronized float[] mesh(Part part) {
        if(meshes==null) meshes=build();
        return meshes[part.ordinal()];
    }

    /** All parts placed for an opening amount (0 zipped, 1 open). */
    public static List<Placed> layout(float open) {
        open=Math.max(0,Math.min(1,open));
        var out=new ArrayList<Placed>();
        out.add(new Placed(Part.BACK_SHELL,new Matrix4f()));
        for(var tool:new Part[]{Part.TOURNIQUET,Part.BANDAGE,Part.GAUZE}) out.add(new Placed(tool,stowed(tool)));
        out.add(new Placed(Part.ZIP_PULL,zipper(0)));
        out.add(new Placed(Part.ZIP_PULL,sliderAt(open)));
        var lid=lidAt(open);
        out.add(new Placed(Part.FRONT_SHELL,lid));
        out.add(new Placed(Part.PULL_TAB,new Matrix4f(lid)));
        for(var tool:new Part[]{Part.TAPE,Part.AIRWAY,Part.GLOVES}) out.add(new Placed(tool,new Matrix4f(lid).mul(stowed(tool))));
        return out;
    }

    /** Lid transform for a fold amount 0..1 (0 closed). */
    public static Matrix4f lid(float fold) {
        return new Matrix4f().translate(HINGE).rotateX((float)Math.toRadians(LID_ANGLE*fold)).translate(-HINGE.x,-HINGE.y,-HINGE.z);
    }

    static Matrix4f lidAt(float open) { return lid(ease(open,.71F,1)); }

    static Matrix4f sliderAt(float open) {
        return zipper(.030F+(zipLength()-.030F)*ease(open,0,.76F));
    }

    /** Pull tab relative to the lid, for a lift amount 0..1 (0 lying down the lid front). */
    public static Matrix4f tab(float lift) {
        return new Matrix4f().translate(TAB_HINGE).rotateX((float)Math.toRadians(TAB_ANGLE*lift)).translate(-TAB_HINGE.x,-TAB_HINGE.y,-TAB_HINGE.z);
    }

    /** Where each tool sits in the closed pouch; lid tools are relative to {@link #lid}. */
    public static Matrix4f stowed(Part tool) {
        return switch(tool) {
            case TOURNIQUET -> new Matrix4f().translate(-.066F,-.004F,-.020F);
            case BANDAGE -> new Matrix4f().translate(.002F,.002F,-.020F);
            case GAUZE -> new Matrix4f().translate(.066F,-.010F,-.022F);
            // Lid tools are packed upside down so they read upright once the lid hangs open.
            case TAPE -> new Matrix4f().translate(-.046F,.050F,.052F).rotateZ((float)Math.PI);
            case AIRWAY -> new Matrix4f().translate(.050F,.010F,.054F).rotateZ((float)Math.PI-.15F);
            case GLOVES -> new Matrix4f().translate(-.030F,-.060F,.054F).rotateZ((float)Math.PI);
            default -> new Matrix4f();
        };
    }

    /** Length of the zipper path from the bottom of the left side, over the top, to the bottom of the right side. */
    public static float zipLength() {
        float arc=(float)(Math.PI/2)*(RADIUS+ZIP_OUT);
        return 2*(H-RADIUS-ZIP_START)+2*arc+2*(W-RADIUS);
    }

    /** Slider transform at distance {@code s} along the zipper; the pull trails along the seam. */
    public static Matrix4f zipper(float s) {
        float side=H-RADIUS-ZIP_START,arc=(float)(Math.PI/2)*(RADIUS+ZIP_OUT),top=2*(W-RADIUS),out=RADIUS+ZIP_OUT;
        s=Math.max(0,Math.min(zipLength(),s));
        float x,y,angle;
        if(s<side) {x=-W-ZIP_OUT;y=ZIP_START+s;angle=180;}
        else if((s-=side)<arc) {float a=(float)Math.toRadians(180-90*s/arc);x=-W+RADIUS+out*(float)Math.cos(a);y=H-RADIUS+out*(float)Math.sin(a);angle=180-90*s/arc;}
        else if((s-=arc)<top) {x=-W+RADIUS+s;y=H+ZIP_OUT;angle=90;}
        else if((s-=top)<arc) {float a=(float)Math.toRadians(90-90*s/arc);x=W-RADIUS+out*(float)Math.cos(a);y=H-RADIUS+out*(float)Math.sin(a);angle=90-90*s/arc;}
        else {s-=arc;x=W+ZIP_OUT;y=H-RADIUS-s;angle=0;}
        return new Matrix4f().translate(x,y,0).rotateZ((float)Math.toRadians(angle-180));
    }

    static float[][] build() {
        var out=new float[Part.values().length][];
        out[Part.BACK_SHELL.ordinal()]=backShell();
        out[Part.FRONT_SHELL.ordinal()]=frontShell();
        out[Part.PULL_TAB.ordinal()]=pullTab();
        out[Part.ZIP_PULL.ordinal()]=zipPull();
        out[Part.TOURNIQUET.ordinal()]=tourniquet();
        out[Part.BANDAGE.ordinal()]=pack(BANDAGE,.028F,.046F,.012F,.007F);
        out[Part.GAUZE.ordinal()]=pack(GAUZE,.026F,.040F,.011F,.005F);
        out[Part.TAPE.ordinal()]=tape();
        out[Part.AIRWAY.ordinal()]=airway();
        out[Part.GLOVES.ordinal()]=pack(GLOVE,.026F,.020F,.006F,.004F);
        return out;
    }

    /** Back tray, rigid MOLLE panel with straps and snaps, the zipper tape and the inner elastic band. */
    private static float[] backShell() {
        var m=new Mesh(PIXEL);
        m.tray(SHELL,LINING,BACK,0,.010F);
        m.slab(PANEL_MAT,PANEL_W,PANEL_H,.020F,PANEL,BACK+.001F);
        for(float y:new float[]{.090F,.030F,-.030F,-.090F})
            m.chamfered(WEB,-PANEL_W+.010F,y-.011F,PANEL-.004F,PANEL_W-.010F,y+.011F,PANEL+.001F,.002F);
        for(int side=-1;side<=1;side+=2) {
            float x=side*.048F;
            m.chamfered(STRAP,x-.013F,-PANEL_H+.016F,PANEL-.008F,x+.013F,PANEL_H-.006F,PANEL-.003F,.002F);
            // Each strap loops over the top edge and is sewn down inside the panel top.
            int start=m.size();
            m.plateYZ(STRAP,new float[][]{{PANEL_H-.012F,PANEL-.0055F},{PANEL_H+.004F,PANEL-.006F},{PANEL_H+.010F,PANEL+.002F},{PANEL_H+.004F,BACK+.004F}},.013F,.0025F);
            m.transform(start,new Matrix4f().translate(x,0,0));
            m.chamfered(SNAP,x-.009F,-PANEL_H+.022F,PANEL-.012F,x+.009F,-PANEL_H+.040F,PANEL-.006F,.003F);
        }
        m.zipTape(ZIP,W+.003F,H+.003F,RADIUS+.003F,-.005F,.005F,-H+RADIUS);
        m.chamfered(ELASTIC,-W+WALL+.002F,-.034F,-.012F,W-WALL-.002F,-.016F,-.006F,.002F);
        return m.finish();
    }

    /** Domed lid with the rubber cross patch and the inner elastic band. */
    private static float[] frontShell() {
        var m=new Mesh(PIXEL);
        m.tray(SHELL,LINING,FRONT,0,.024F);
        m.chamfered(PATCH,-.038F,-.010F,FRONT-.002F,.038F,.066F,FRONT+.005F,.004F);
        m.chamfered(ELASTIC,-W+WALL+.002F,-.010F,.058F,W-WALL-.002F,.006F,.063F,.002F);
        return m.finish();
    }

    /** "IFAK" pull tab: sewn on the lid top, hanging down the front face. */
    private static float[] pullTab() {
        var m=new Mesh(FINE);   // fine texels so the IFAK letters read
        // Plain part over the pouch top, lettered part hanging down the front (centred there so the word lands on it).
        m.plateYZ(LABEL_TOP,new float[][]{{H+.003F,.028F},{H+.003F,.054F},{H-.010F,.074F}},.056F,.003F);
        m.plateYZ(LABEL,new float[][]{{H-.010F,.074F},{H-.048F,.077F}},.056F,.003F);
        return m.finish();
    }

    /** Chunky zipper slider with a cord loop and tab, authored on the left wall: outward -X, hanging -Y. */
    private static float[] zipPull() {
        var m=new Mesh(PIXEL);
        m.chamfered(PULL,-.010F,-.008F,-.007F,0,.008F,.007F,.002F);
        m.chamfered(PULL,-.007F,-.028F,-.002F,-.004F,-.007F,.002F,.0008F);
        m.chamfered(STRAP,-.009F,-.048F,-.006F,-.002F,-.026F,.006F,.0015F);
        return m.finish();
    }

    /** Folded CAT tourniquet: strap bundle, windlass rod with its clip, red tip tab. */
    private static float[] tourniquet() {
        var m=new Mesh(FINE);
        m.chamfered(TOURNIQUET,-.017F,-.054F,-.011F,.017F,.054F,.011F,.004F);
        m.chamfered(TOURNIQUET,-.019F,-.024F,-.013F,.019F,-.006F,.013F,.003F);
        m.octagonX(ROD,-.028F,.028F,.030F,.012F,.0055F);
        m.chamfered(ROD,.017F,.020F,.004F,.029F,.040F,.016F,.002F);
        m.chamfered(TAB,-.012F,.054F,-.004F,.012F,.068F,.004F,.002F);
        return m.finish();
    }

    private static float[] pack(Material mat,float hw,float hh,float hd,float c) {
        var m=new Mesh(FINE);
        m.chamfered(mat,-hw,-hh,-hd,hw,hh,hd,c);
        return m.finish();
    }

    /** Roll of medical tape: an octagonal ring standing on its face (axis Z). */
    private static float[] tape() {
        var m=new Mesh(FINE);
        int start=m.size();
        m.octagonX(TAPE,-.009F,.009F,0,0,.022F);
        m.octagonX(ELASTIC,-.0095F,.0095F,0,0,.009F);
        m.transform(start,new Matrix4f().rotateY((float)Math.PI/2));
        return m.finish();
    }

    /** Nasopharyngeal airway: a soft tube along Y with its flared flange at the top. */
    private static float[] airway() {
        var m=new Mesh(FINE);
        int start=m.size();
        m.octagonX(AIRWAY,-.012F,.034F,0,0,.0075F);
        m.octagonX(AIRWAY,.034F,.039F,0,0,.015F);
        // The tip curves off to one side like the real airway.
        int tip=m.size();
        m.octagonX(AIRWAY,-.030F,-.010F,0,0,.0068F);
        m.transform(tip,new Matrix4f().translate(-.010F,0,0).rotateZ(.45F).translate(.010F,0,0));
        m.transform(start,new Matrix4f().rotateZ((float)Math.PI/2));
        return m.finish();
    }

    private static float ease(float t,float start,float end) {
        float u=Math.max(0,Math.min(1,(t-start)/(end-start)));
        return u*u*(3-2*u);
    }

    /** Flat-shaded quads with planar texel projection, so the pixel grid stays square on every face. */
    static final class Mesh {
        private final ArrayList<Float> data=new ArrayList<>();
        private final float pixel;
        private final Vector3f origin=new Vector3f();
        Mesh(float pixel) {this.pixel=pixel;}
        int size() {return data.size();}
        /** Moves the quads written since {@code from}; their texels stay as authored. */
        void transform(int from,Matrix4f m) {
            var normal=new org.joml.Matrix3f(m).invert().transpose();
            for(int i=from;i<data.size();i+=8) {
                var p=m.transformPosition(new Vector3f(data.get(i),data.get(i+1),data.get(i+2)));
                var n=normal.transform(new Vector3f(data.get(i+5),data.get(i+6),data.get(i+7))).normalize();
                data.set(i,p.x);data.set(i+1,p.y);data.set(i+2,p.z);
                data.set(i+5,n.x);data.set(i+6,n.y);data.set(i+7,n.z);
            }
        }
        float[] finish() {
            float[] out=new float[data.size()];
            for(int i=0;i<out.length;i++) out[i]=data.get(i);
            return out;
        }

        /** Rounded rectangle in XY, counter-clockwise, two facets per corner. */
        private static Vector3f[] outline(float w,float h,float r,float z) {
            float[][] corners={{w-r,h-r,0},{-w+r,h-r,90},{-w+r,-h+r,180},{w-r,-h+r,270}};
            var out=new Vector3f[12];int k=0;
            for(var c:corners) for(int i=0;i<3;i++) {
                double a=Math.toRadians(c[2]+45*i);
                out[k++]=new Vector3f(c[0]+r*(float)Math.cos(a),c[1]+r*(float)Math.sin(a),z);
            }
            return out;
        }
        /**
         * Padded half shell: closed face at {@code base}, open rim at {@code rim}, its outer edge rounded off by
         * {@code bevel} (a large bevel gives the soft dome). The inside is lined.
         */
        void tray(Material outer,Material inner,float base,float rim,float bevel) {
            float dir=Math.signum(rim-base);
            var o0=outline(W-bevel,H-bevel,Math.max(.006F,RADIUS-bevel*.6F),base);
            var oh=outline(W-bevel*.3F,H-bevel*.3F,RADIUS-bevel*.15F,base+dir*bevel*.45F);
            var o1=outline(W,H,RADIUS,base+dir*bevel);
            var o2=outline(W,H,RADIUS,rim);
            var i2=outline(W-WALL,H-WALL,RADIUS-WALL,rim);
            var i1=outline(W-WALL,H-WALL,RADIUS-WALL,base+dir*WALL);
            origin.set(0,0,(base+rim)/2);
            fan(outer,o0,new Vector3f(0,0,base),new Vector3f(0,0,-dir));
            band(outer,o0,oh,false,-dir*.9F);
            band(outer,oh,o1,false,-dir*.3F);
            band(outer,o1,o2,false,0);
            for(int j=0;j<12;j++) quad(outer,new Vector3f(0,0,dir),o2[j],o2[(j+1)%12],i2[(j+1)%12],i2[j]);
            band(inner,i2,i1,true,0);
            fan(inner,i1,new Vector3f(0,0,base+dir*WALL),new Vector3f(0,0,dir));
        }
        /** Flat rounded plate between {@code z0} and {@code z1}. */
        void slab(Material mat,float w,float h,float r,float z0,float z1) {
            var a=outline(w,h,r,z0);var b=outline(w,h,r,z1);
            origin.set(0,0,(z0+z1)/2);
            fan(mat,a,new Vector3f(0,0,z0),new Vector3f(0,0,-1));
            fan(mat,b,new Vector3f(0,0,z1),new Vector3f(0,0,1));
            band(mat,a,b,false,0);
        }
        /** Zipper tape band around the seam, skipping the bottom edge (below {@code bottom}), where the lid is hinged. */
        void zipTape(Material mat,float w,float h,float r,float z0,float z1,float bottom) {
            var a=outline(w,h,r,z0);var b=outline(w,h,r,z1);
            for(int j=0;j<a.length;j++) {
                int k=(j+1)%a.length;
                if(Math.min(a[j].y,a[k].y)<bottom-.001F) continue;
                var mid=new Vector3f(a[j]).add(a[k]).mul(.5F);
                origin.set(mid.x,mid.y,0);
                quad(mat,new Vector3f(mid.x,mid.y,0),a[j],a[k],b[k],b[j]);
                // Short end caps of the tape strip.
                quad(mat,new Vector3f(0,0,-1),a[j],a[k],new Vector3f(a[k]).mul(.97F,.97F,1),new Vector3f(a[j]).mul(.97F,.97F,1));
                quad(mat,new Vector3f(0,0,1),b[j],b[k],new Vector3f(b[k]).mul(.97F,.97F,1),new Vector3f(b[j]).mul(.97F,.97F,1));
            }
        }
        private void band(Material mat,Vector3f[] a,Vector3f[] b,boolean inward,float tilt) {
            for(int j=0;j<a.length;j++) {
                int k=(j+1)%a.length;
                var mid=new Vector3f(a[j]).add(a[k]).add(b[k]).add(b[j]).mul(.25F);
                var out=new Vector3f(mid.x,mid.y,0).normalize().add(0,0,tilt);
                quad(mat,inward?out.negate():out,a[j],a[k],b[k],b[j]);
            }
        }
        private void fan(Material mat,Vector3f[] ring,Vector3f centre,Vector3f normal) {
            for(int j=0;j<ring.length;j+=2) quad(mat,normal,centre,ring[j],ring[j+1],ring[(j+2)%ring.length]);
        }
        /** Box with all twelve edges bevelled by {@code c}. */
        void chamfered(Material mat,float x0,float y0,float z0,float x1,float y1,float z1,float c) {
            float cy=(y0+y1)/2,hw=(x1-x0)/2,hd=(z1-z0)/2,cx=(x0+x1)/2,cz=(z0+z1)/2;
            c=Math.min(c,Math.min(Math.min(hw,hd),(y1-y0)/2)*.9F);
            float[][] rows={{y0,hw-c,hd-c},{y0+c,hw,hd},{y1-c,hw,hd},{y1,hw-c,hd-c}};
            origin.set(cx,cy,cz);
            var rings=new Vector3f[4][];
            for(int i=0;i<4;i++) {
                float y=rows[i][0],w=rows[i][1],d=rows[i][2],e=Math.min(c,Math.min(w,d)*.9F);
                rings[i]=new Vector3f[]{
                        new Vector3f(cx+w-e,y,cz+d),new Vector3f(cx-w+e,y,cz+d),new Vector3f(cx-w,y,cz+d-e),new Vector3f(cx-w,y,cz-d+e),
                        new Vector3f(cx-w+e,y,cz-d),new Vector3f(cx+w-e,y,cz-d),new Vector3f(cx+w,y,cz-d+e),new Vector3f(cx+w,y,cz+d-e)};
            }
            for(int i=0;i<3;i++) for(int j=0;j<8;j++) {
                var a=rings[i][j];var b=rings[i][(j+1)%8];var cc=rings[i+1][(j+1)%8];var d=rings[i+1][j];
                var mid=new Vector3f(a).add(b).add(cc).add(d).mul(.25F);
                quad(mat,new Vector3f(mid).sub(cx,cy,cz),a,b,cc,d);
            }
            fan(mat,rings[0],new Vector3f(cx,y0,cz),new Vector3f(0,-1,0));
            fan(mat,rings[3],new Vector3f(cx,y1,cz),new Vector3f(0,1,0));
        }
        /** Flat strip along a path in the YZ plane: half width {@code hw} along X, thickness 2*t. */
        void plateYZ(Material mat,float[][] path,float hw,float t) {
            int n=path.length;
            var normals=new Vector3f[n];
            for(int i=0;i<n;i++) {
                var sum=new Vector3f();
                for(int s=Math.max(0,i-1);s<=Math.min(n-2,i);s++) {
                    float dy=path[s+1][0]-path[s][0],dz=path[s+1][1]-path[s][1];
                    sum.add(new Vector3f(0,dz,-dy).normalize());
                }
                normals[i]=sum.normalize();
            }
            var mid=new Vector3f();
            for(var p:path) mid.add(0,p[0],p[1]);
            origin.set(mid.div(n));
            for(int i=0;i<n-1;i++) {
                var a=new Vector3f(0,path[i][0],path[i][1]);var b=new Vector3f(0,path[i+1][0],path[i+1][1]);
                var na=new Vector3f(normals[i]).mul(t);var nb=new Vector3f(normals[i+1]).mul(t);
                var ao=new Vector3f(a).add(na);var ai=new Vector3f(a).sub(na);var bo=new Vector3f(b).add(nb);var bi=new Vector3f(b).sub(nb);
                var out=new Vector3f(normals[i]).add(normals[i+1]);
                quad(mat,out,x(ao,-hw),x(ao,hw),x(bo,hw),x(bo,-hw));
                quad(mat,new Vector3f(out).negate(),x(ai,-hw),x(bi,-hw),x(bi,hw),x(ai,hw));
                quad(mat,new Vector3f(1,0,0),x(ao,hw),x(ai,hw),x(bi,hw),x(bo,hw));
                quad(mat,new Vector3f(-1,0,0),x(ao,-hw),x(bo,-hw),x(bi,-hw),x(ai,-hw));
                if(i==0) quad(mat,new Vector3f(a).sub(b),x(ao,-hw),x(ai,-hw),x(ai,hw),x(ao,hw));
                if(i==n-2) quad(mat,new Vector3f(b).sub(a),x(bo,-hw),x(bo,hw),x(bi,hw),x(bi,-hw));
            }
        }
        private static Vector3f x(Vector3f v,float x) {return new Vector3f(x,v.y,v.z);}
        /** Octagonal rod along X. */
        void octagonX(Material mat,float x0,float x1,float y,float z,float r) {
            var a=new Vector3f[8];var b=new Vector3f[8];
            origin.set((x0+x1)/2,y,z);
            for(int i=0;i<8;i++) {
                double t=Math.PI/8+i*Math.PI/4;
                float cy=y+(float)Math.cos(t)*r,cz=z+(float)Math.sin(t)*r;
                a[i]=new Vector3f(x0,cy,cz);b[i]=new Vector3f(x1,cy,cz);
            }
            for(int i=0;i<8;i++) {
                int j=(i+1)%8;
                var mid=new Vector3f(a[i]).add(a[j]).mul(.5F);
                quad(mat,new Vector3f(0,mid.y-y,mid.z-z),a[i],a[j],b[j],b[i]);
            }
            for(int i=0;i<8;i+=2) {
                quad(mat,new Vector3f(-1,0,0),new Vector3f(x0,y,z),a[i],a[i+1],a[(i+2)%8]);
                quad(mat,new Vector3f(1,0,0),new Vector3f(x1,y,z),b[i],b[i+1],b[(i+2)%8]);
            }
        }
        /** Quad with the face normal, flipped to agree with {@code outward}; UV from the dominant axis. */
        void quad(Material mat,Vector3f outward,Vector3f a,Vector3f b,Vector3f c,Vector3f d) {
            var n=new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
            if(n.lengthSquared()<1e-12F) n=new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
            if(n.lengthSquared()<1e-12F) return;
            n.normalize();
            if(n.dot(outward)<0) n.negate();
            for(var v:new Vector3f[]{a,b,c,d}) vertex(mat,v,n);
        }
        private void vertex(Material mat,Vector3f point,Vector3f n) {
            boolean fixed=!Float.isNaN(mat.top());
            var v=fixed?point:new Vector3f(point).sub(origin);
            float ax=Math.abs(n.x),ay=Math.abs(n.y),az=Math.abs(n.z);
            int[] region;float u,w;
            if(ay>=ax && ay>=az) {
                region=mat.y();u=v.x/pixel+region[2]/2F;w=(n.y>0?-v.z:v.z)/pixel+region[3]/2F;
            } else {
                boolean sideways=ax>az;
                region=sideways?mat.x():n.z>=0?mat.z():mat.back();
                float across=sideways?(n.x>0?-v.z:v.z):(n.z>=0?v.x:-v.x);
                u=across/pixel+region[2]/2F;
                w=fixed?(mat.top()-v.y)/pixel:-v.y/pixel+region[3]/2F;
            }
            u=Math.max(.02F,Math.min(region[2]-.02F,u));w=Math.max(.02F,Math.min(region[3]-.02F,w));
            data.add(point.x);data.add(point.y);data.add(point.z);
            data.add((region[0]+u)/ATLAS);data.add((region[1]+w)/ATLAS);
            data.add(n.x);data.add(n.y);data.add(n.z);
        }
    }
}
