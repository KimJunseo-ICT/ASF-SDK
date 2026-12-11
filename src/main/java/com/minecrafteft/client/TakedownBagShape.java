package com.minecrafteft.client;

import org.joml.Vector3f;
import java.util.ArrayList;

/**
 * Hazard 4 Takedown sling backpack (MultiCam), built like the Salewa kit: faceted solids,
 * flat-shaded faces and planar pixel-art texels from {@code takedown_atlas.png}. Pure geometry (JOML only).
 * <p>
 * Bag space, in blocks: origin at the bag centre, +Y along the long axis (top up), +Z the outer face with
 * the pockets, -Z the padded back panel that rests on the wearer. About .30 wide, .82 long, .26 deep.
 * <ul>
 * <li>{@link Part#BODY} the bag with its pockets, MOLLE, handles and back pads;</li>
 * <li>{@link Part#LOOP_STRAP} the single shoulder strap hanging as a loop behind the back panel, for item
 * views only (worn, that space is inside the wearer);</li>
 * <li>{@link #wornSling} the same strap worn: from the bag top over the right shoulder, across the chest to the
 * left hip and back to the bag bottom, in the worn frame of {@code BackpackLayer} (see there).</li>
 * </ul>
 */
public final class TakedownBagShape {
    public static final float PIXEL=.0125F,ATLAS=128;
    /** Worn placement: bag centre below the shoulder line, behind the torso centre, and the tilt (degrees, top to the right shoulder). */
    public static final float WORN_DOWN=.36F,WORN_BACK=.235F,WORN_ROLL=-38;
    /** Worn bag is drawn 1.15x larger and pushed .018 further back so the bigger back pads clear the torso. */
    public static final float WORN_SCALE=1.15F,WORN_PUSH=.018F;

    public enum Part {BODY,LOOP_STRAP}

    record Material(int[] z,int[] back,int[] x,int[] y,float top) {}
    static final Material SHELL=new Material(r(0,0,28,68),r(28,0,28,68),r(56,0,16,68),r(72,0,28,16),.43F);
    static final Material WEB=uniform(r(72,16,32,8));
    static final Material STRAP=uniform(r(72,24,8,36));
    static final Material BUCKLE=uniform(r(80,24,16,8));
    static final Material VELCRO=uniform(r(80,32,16,16));
    static final Material LOGO=uniform(r(96,32,12,12));
    static final Material POCKET_TOP=uniform(r(100,0,28,16));
    static final Material POCKET_MID=uniform(r(0,68,28,24));
    static final Material POCKET_LOW=uniform(r(28,68,28,32));
    static final Material PAD=uniform(r(56,68,24,12));
    static final Material PANEL=uniform(r(80,48,28,56));
    static final Material SLING=uniform(r(108,16,12,64));
    private static int[] r(int x,int y,int w,int h) {return new int[]{x,y,w,h};}
    private static Material uniform(int[] region) {return new Material(region,region,region,region,Float.NaN);}

    // Body sections: height, half width, half depth. Rounded bottom, long straight walls, domed top.
    private static final float[][] BODY={
            {-.410F,.080F,.045F},{-.398F,.118F,.064F},{-.375F,.135F,.074F},{-.340F,.142F,.077F},{-.050F,.145F,.078F},
            {.200F,.138F,.076F},{.300F,.124F,.071F},{.360F,.104F,.062F},{.395F,.078F,.050F},{.412F,.045F,.032F}};
    // Strap path points and their outward surface normals (x, y, z, nx, ny, nz).
    private static final float[][] LOOP={
            {.035F,.330F,-.095F, 0,0,-1},{.030F,.300F,-.150F, 0,.5F,-1},{.015F,.180F,-.205F, 0,.2F,-1},
            {-.005F,0,-.220F, 0,0,-1},{-.025F,-.180F,-.205F, 0,-.2F,-1},{-.040F,-.300F,-.155F, 0,-.5F,-1},
            {-.050F,-.345F,-.098F, 0,-.6F,-.8F}};
    /**
     * Worn strap in the worn frame after the bag tilt is undone: +X the wearer's right, +Y up, +Z behind,
     * origin at the bag centre. The vanilla torso spans x ±.25, y .36 (shoulders) to -.39, z -.36 (chest)
     * to -.11 (back).
     */
    private static final float[][] WORN={
            {.231F,.238F,-.095F, .3F,.5F,.6F},{.200F,.330F,-.120F, 0,1,.3F},{.180F,.386F,-.230F, 0,1,0},
            {.170F,.330F,-.376F, 0,.3F,-1},{.050F,.120F,-.380F, 0,0,-1},{-.120F,-.120F,-.380F, 0,0,-1},
            {-.220F,-.290F,-.372F, -.3F,0,-1},{-.272F,-.300F,-.270F, -1,0,0},{-.268F,-.272F,-.160F, -1,0,0},
            {-.252F,-.241F,-.098F, -.6F,-.2F,.5F}};

    private static float[][] meshes;
    private static final float[][] worn=new float[2][];

    private TakedownBagShape() {}

    public static synchronized float[] mesh(Part part) {
        if(meshes==null) meshes=new float[][]{body(),loop()};
        return meshes[part.ordinal()];
    }

    /** Worn strap, pushed out by {@code armor} along the body normals when a chestplate is worn. */
    public static synchronized float[] wornSling(boolean armor) {
        int i=armor?1:0;
        if(worn[i]==null) {
            var path=new float[WORN.length][];
            for(int k=0;k<WORN.length;k++) {
                var p=WORN[k].clone();
                var n=new Vector3f(p[3],p[4],p[5]).normalize();
                float push=armor?.050F:0;
                // The bag ends stay on the bag; only the part around the body moves with the armour.
                if(k>0 && k<WORN.length-1) {p[0]+=n.x*push;p[1]+=n.y*push;p[2]+=n.z*push;}
                // The ends sit on the bag, so they follow its worn scale and push.
                else {p[0]*=WORN_SCALE;p[1]*=WORN_SCALE;p[2]=p[2]*WORN_SCALE+WORN_PUSH;}
                path[k]=p;
            }
            var m=new Mesh();
            m.strap(SLING,path,.030F,.006F);
            m.chamfered(BUCKLE,.020F,.150F,-.395F,.075F,.185F,-.381F,.004F);
            worn[i]=m.finish();
        }
        return worn[i];
    }

    private static float[] body() {
        var m=new Mesh();
        m.loft(SHELL,BODY);
        // Lower pocket with four MOLLE rows, middle pocket with the loop panel, top pocket with the logo.
        m.chamfered(POCKET_LOW,-.130F,-.372F,.050F,.130F,-.045F,.128F,.026F);
        for(int i=0;i<4;i++) {
            float y=-.310F+.060F*i;
            m.chamfered(WEB,-.118F,y-.008F,.122F,.118F,y+.008F,.134F,.003F);
        }
        m.chamfered(POCKET_MID,-.112F,-.035F,.050F,.112F,.205F,.118F,.028F);
        m.chamfered(VELCRO,-.068F,.010F,.112F,.068F,.165F,.123F,.004F);
        m.chamfered(POCKET_TOP,-.090F,.215F,.045F,.090F,.345F,.098F,.030F);
        m.chamfered(LOGO,-.034F,.245F,.093F,.034F,.311F,.101F,.006F);
        // Zipper pulls on the pocket corners.
        for(int side=-1;side<=1;side+=2) {
            m.chamfered(STRAP,side*.096F-.005F,.170F,.112F,side*.096F+.005F,.205F,.122F,.002F);
            m.chamfered(STRAP,side*.112F-.005F,-.080F,.122F,side*.112F+.005F,-.045F,.132F,.002F);
        }
        // MOLLE ladders down both sides and a compression strap with its buckle.
        for(int side=-1;side<=1;side+=2) {
            for(int i=0;i<10;i++) {
                float y=-.300F+.055F*i;
                if(side>0 && Math.abs(y)<.14F) continue;   // carry handle panel on the right side
                m.chamfered(WEB,Math.min(side*.140F,side*.152F),y-.007F,-.045F,Math.max(side*.140F,side*.152F),y+.007F,.055F,.002F);
            }
            m.chamfered(STRAP,Math.min(side*.147F,side*.155F),-.360F,.030F,Math.max(side*.147F,side*.155F),.150F,.044F,.002F);
            m.chamfered(BUCKLE,Math.min(side*.146F,side*.160F),-.230F,.022F,Math.max(side*.146F,side*.160F),-.190F,.052F,.003F);
        }
        // Right side (+X): webbing panel with a padded vertical carry handle standing off it, sewn down at both ends.
        m.chamfered(WEB,.140F,-.125F,-.032F,.153F,.125F,.032F,.003F);
        m.strap(STRAP,new float[][]{
                {.152F,-.112F,0, 1,0,0},{.170F,-.088F,0, 1,0,0},{.180F,-.040F,0, 1,0,0},{.181F,.040F,0, 1,0,0},
                {.170F,.088F,0, 1,0,0},{.152F,.112F,0, 1,0,0}},.022F,.006F);
        for(int end=-1;end<=1;end+=2)
            m.chamfered(STRAP,.148F,end*.112F-.014F,-.026F,.160F,end*.112F+.014F,.026F,.003F);
        // Grab handles on the top and the bottom.
        m.plateYZ(STRAP,new float[][]{{.395F,-.035F},{.440F,-.025F},{.448F,.012F},{.410F,.030F}},.022F,.004F);
        m.plateYZ(STRAP,new float[][]{{-.385F,.070F},{-.425F,.075F},{-.432F,.040F},{-.405F,.020F}},.022F,.004F);
        // Padded back panel with five ventilated foam pads.
        m.chamfered(PANEL,-.118F,-.360F,-.092F,.118F,.350F,-.066F,.012F);
        for(float y:new float[]{-.290F,-.170F,-.050F,.070F,.190F})
            m.chamfered(PAD,-.088F,y-.042F,-.106F,.088F,y+.042F,-.088F,.010F);
        return m.finish();
    }

    private static float[] loop() {
        var m=new Mesh();
        m.strap(SLING,LOOP,.032F,.006F);
        m.chamfered(BUCKLE,-.040F,-.125F,-.222F,.010F,-.090F,-.206F,.004F);
        return m.finish();
    }

    /** Flat-shaded quads with planar texel projection, so the pixel grid stays square on every face. */
    static final class Mesh {
        private final ArrayList<Float> data=new ArrayList<>();
        private final Vector3f origin=new Vector3f();
        float[] finish() {
            float[] out=new float[data.size()];
            for(int i=0;i<out.length;i++) out[i]=data.get(i);
            return out;
        }
        private static Vector3f[] ring(float[] row) {
            float y=row[0],w=row[1],d=row[2],c=Math.min(w,d)*.45F;
            return new Vector3f[]{
                    new Vector3f(w-c,y,d),new Vector3f(-w+c,y,d),new Vector3f(-w,y,d-c),new Vector3f(-w,y,-d+c),
                    new Vector3f(-w+c,y,-d),new Vector3f(w-c,y,-d),new Vector3f(w,y,-d+c),new Vector3f(w,y,d-c)};
        }
        /** Stack of octagon sections with both ends capped. */
        void loft(Material mat,float[][] rows) {
            var rings=new Vector3f[rows.length][];
            for(int i=0;i<rows.length;i++) rings[i]=ring(rows[i]);
            origin.set(0,0,0);
            for(int i=0;i<rows.length-1;i++) for(int j=0;j<8;j++) {
                var a=rings[i][j];var b=rings[i][(j+1)%8];var c=rings[i+1][(j+1)%8];var d=rings[i+1][j];
                var mid=new Vector3f(a).add(b).add(c).add(d).mul(.25F);
                quad(mat,new Vector3f(mid.x,0,mid.z),a,b,c,d);
            }
            fan(mat,rings[0],new Vector3f(0,rows[0][0],0),new Vector3f(0,-1,0));
            fan(mat,rings[rows.length-1],new Vector3f(0,rows[rows.length-1][0],0),new Vector3f(0,1,0));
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
            var points=new float[path.length][];
            for(int i=0;i<path.length;i++) {
                int a=Math.max(0,i-1),b=Math.min(path.length-1,i+1);
                float dy=path[b][0]-path[a][0],dz=path[b][1]-path[a][1];
                points[i]=new float[]{0,path[i][0],path[i][1],0,dz,-dy};
            }
            strap(mat,points,hw,t);
        }
        /**
         * Padded strap along a 3D path of points with outward surface normals {x,y,z,nx,ny,nz}: half width
         * {@code hw}, thickness 2*t. Each segment restarts the strap texture so it never stretches.
         */
        void strap(Material mat,float[][] path,float hw,float t) {
            int n=path.length;
            var side=new Vector3f[n];var up=new Vector3f[n];var at=new Vector3f[n];
            for(int i=0;i<n;i++) {
                at[i]=new Vector3f(path[i][0],path[i][1],path[i][2]);
                var prev=path[Math.max(0,i-1)];var next=path[Math.min(n-1,i+1)];
                var tangent=new Vector3f(next[0]-prev[0],next[1]-prev[1],next[2]-prev[2]).normalize();
                var normal=new Vector3f(path[i][3],path[i][4],path[i][5]).normalize();
                side[i]=new Vector3f(tangent).cross(normal).normalize();
                up[i]=new Vector3f(side[i]).cross(tangent).normalize();
                if(up[i].dot(normal)<0) up[i].negate();
            }
            int[] region=mat.z();
            for(int i=0;i<n-1;i++) {
                float len=at[i].distance(at[i+1])/PIXEL;
                var c=new Vector3f[2][4];
                for(int k=0;k<2;k++) {
                    var p=at[i+k];var s=new Vector3f(side[i+k]).mul(hw);var u=new Vector3f(up[i+k]).mul(t);
                    c[k][0]=new Vector3f(p).add(s).add(u);c[k][1]=new Vector3f(p).sub(s).add(u);
                    c[k][2]=new Vector3f(p).sub(s).sub(u);c[k][3]=new Vector3f(p).add(s).sub(u);
                }
                float w=2*hw/PIXEL,v1=Math.min(region[3]-.02F,len);
                var outward=new Vector3f(up[i]).add(up[i+1]);
                stripQuad(region,outward,c[0][0],c[0][1],c[1][1],c[1][0],w,v1);
                stripQuad(region,new Vector3f(outward).negate(),c[0][3],c[0][2],c[1][2],c[1][3],w,v1);
                var edge=new Vector3f(side[i]).add(side[i+1]);
                stripQuad(region,edge,c[0][0],c[0][3],c[1][3],c[1][0],2*t/PIXEL+.5F,v1);
                stripQuad(region,new Vector3f(edge).negate(),c[0][1],c[0][2],c[1][2],c[1][1],2*t/PIXEL+.5F,v1);
                if(i==0) stripQuad(region,new Vector3f(at[0]).sub(at[1]),c[0][0],c[0][1],c[0][2],c[0][3],w,1);
                if(i==n-2) stripQuad(region,new Vector3f(at[n-1]).sub(at[n-2]),c[1][0],c[1][1],c[1][2],c[1][3],w,1);
            }
        }
        private void stripQuad(int[] region,Vector3f outward,Vector3f a,Vector3f b,Vector3f c,Vector3f d,float w,float v) {
            var n=new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
            if(n.lengthSquared()<1e-12F) return;
            n.normalize();
            if(n.dot(outward)<0) n.negate();
            w=Math.min(region[2]-.02F,w);
            float[][] uv={{.02F,.02F},{w,.02F},{w,v},{.02F,v}};
            var pts=new Vector3f[]{a,b,c,d};
            for(int k=0;k<4;k++) put(pts[k],n,(region[0]+uv[k][0])/ATLAS,(region[1]+uv[k][1])/ATLAS);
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
                region=mat.y();u=v.x/PIXEL+region[2]/2F;w=(n.y>0?-v.z:v.z)/PIXEL+region[3]/2F;
            } else {
                boolean sideways=ax>az;
                region=sideways?mat.x():n.z>=0?mat.z():mat.back();
                float across=sideways?(n.x>0?-v.z:v.z):(n.z>=0?v.x:-v.x);
                u=across/PIXEL+region[2]/2F;
                w=fixed?(mat.top()-v.y)/PIXEL:-v.y/PIXEL+region[3]/2F;
            }
            u=Math.max(.02F,Math.min(region[2]-.02F,u));w=Math.max(.02F,Math.min(region[3]-.02F,w));
            put(point,n,(region[0]+u)/ATLAS,(region[1]+w)/ATLAS);
        }
        private void put(Vector3f p,Vector3f n,float u,float v) {
            data.add(p.x);data.add(p.y);data.add(p.z);data.add(u);data.add(v);data.add(n.x);data.add(n.y);data.add(n.z);
        }
    }
}
