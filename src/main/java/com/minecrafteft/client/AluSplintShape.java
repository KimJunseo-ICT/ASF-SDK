package com.minecrafteft.client;

import org.joml.Vector3f;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Aluminium splint model: a SAM-style splint, a foam-covered aluminium
 * strip with a terracotta outer face and a navy foam inner face, built like the Salewa kit (flat-shaded
 * quads, square pixel texels from {@code alu_splint_atlas.png}). Pure geometry (JOML only).
 * <p>
 * One mesh covers the whole use: {@link #strip(float, float)} bends the same strip from rolled to flat.
 * <ul>
 * <li>{@code unroll} 0..1: 0 is fully rolled (the item look), 1 is a flat strip; in between the free end lies
 * flat and the rest stays wound, so a motion can pull it open between the hands like the reference video;</li>
 * <li>{@code trough} 0..1: curls the flat part across its width into the C-shape a SAM splint gets before it
 * is laid along the leg (0 flat, 1 a deep channel).</li>
 * </ul>
 * Strip space: origin at the free outer end (the edge a hand holds), the flat part runs along +X, the width
 * along Z (centred), navy foam facing +Y and terracotta facing -Y. The roll sits at the +X end, wound with the
 * terracotta outside; {@link #rollCentre} gives its axis so item views can centre it.
 * Size: .14 wide, .90 long, .008 thick; rolled about .11 across.
 */
public final class AluSplintShape {
    public static final float PIXEL=.0085F,ATLAS=128;
    public static final float LENGTH=.90F,WIDTH=.14F,THICK=.008F,CORE=.020F;
    private static final int SEGMENTS=180,ACROSS=6;
    private static final float[] ORANGE={0,0,112,20},BLUE={0,20,112,20},EDGE={0,40,112,4};
    private static final Map<Integer,float[]> CACHE=new LinkedHashMap<>(64,.75F,true) {
        @Override protected boolean removeEldestEntry(Map.Entry<Integer,float[]> e) {return size()>48;}
    };

    private AluSplintShape() {}

    /** Rolled splint for item views. */
    public static float[] rolled() {return strip(0,0);}
    /** Flat splint. */
    public static float[] flat() {return strip(1,0);}

    /** Strip mesh for an unroll and trough amount; quantised to 1/100 and cached. */
    public static synchronized float[] strip(float unroll,float trough) {
        int qu=Math.round(Math.max(0,Math.min(1,unroll))*100),qt=Math.round(Math.max(0,Math.min(1,trough))*100);
        return CACHE.computeIfAbsent(qu*1000+qt,k->build(qu/100F,qt/100F));
    }

    /** Roll axis (along Z) in strip space for an unroll amount (at 1 the axis the inner end last curled around). */
    public static Vector3f rollCentre(float unroll) {
        var path=centreline(Math.max(0,Math.min(1,unroll)));
        return new Vector3f(path[SEGMENTS+1][0],path[SEGMENTS+1][1],0);
    }

    /**
     * Centreline points {x, y, nx, ny} from the free end (index 0) to the inner end (index SEGMENTS), plus
     * the roll centre at index SEGMENTS+1. The normal points to the navy face.
     */
    private static float[][] centreline(float unroll) {
        float flat=LENGTH*unroll,ds=LENGTH/SEGMENTS,pitch=THICK*1.15F/(float)(2*Math.PI);
        // Wind from the inner end outward: radius grows by one thickness per turn.
        int wound=SEGMENTS-Math.round(flat/ds);
        var spiral=new float[wound+1][];
        float phi=0;
        for(int i=0;i<=wound;i++) {
            float r=CORE+pitch*phi;
            // Terracotta outside: the navy normal points to the roll centre.
            spiral[i]=new float[]{r*(float)Math.cos(phi),r*(float)Math.sin(phi),-(float)Math.cos(phi),-(float)Math.sin(phi)};
            phi+=ds/r;
        }
        var out=new float[SEGMENTS+2][];
        // Outer end of the spiral and its tangent (direction of increasing phi).
        var last=spiral[wound];
        float tx=-last[3],ty=last[2];
        // Flat part continues along the tangent, then everything is moved so the free end sits at the origin
        // with the flat part running along +X and the navy face up.
        for(int i=0;i<=SEGMENTS;i++) {
            int k=SEGMENTS-i;   // index from the inner end
            if(k<=wound) out[i]=spiral[k].clone();
            else {float d=(k-wound)*ds;out[i]=new float[]{last[0]+tx*d,last[1]+ty*d,last[2],last[3]};}
        }
        out[SEGMENTS+1]=new float[]{0,0,0,0};
        float ox=out[0][0],oy=out[0][1];
        // Direction from the free end into the strip is -tangent; rotate it onto +X.
        float ax=-tx,ay=-ty,cos=ax,sin=-ay;
        boolean flip=false;
        for(var p:out) {
            float x=p[0]-ox,y=p[1]-oy;
            p[0]=x*cos-y*sin;p[1]=x*sin+y*cos;
            float nx=p[2]*cos-p[3]*sin,ny=p[2]*sin+p[3]*cos;
            p[2]=nx;p[3]=ny;
        }
        // Navy face must look up on the flat part; mirror Y if the winding came out the other way.
        if(out[0][3]<0) flip=true;
        if(flip) for(var p:out) {p[1]=-p[1];p[3]=-p[3];}
        return out;
    }

    private static float[] build(float unroll,float trough) {
        var line=centreline(unroll);
        float flatLength=LENGTH*unroll;
        var m=new FacetMesh(PIXEL,ATLAS);
        var top=new Vector3f[SEGMENTS+1][ACROSS+1];var bottom=new Vector3f[SEGMENTS+1][ACROSS+1];
        for(int i=0;i<=SEGMENTS;i++) {
            float s=LENGTH*i/SEGMENTS;
            // The channel only forms on the flat part, easing in over the last few centimetres.
            float curl=trough*Math.max(0,Math.min(1,(flatLength-s)/.05F+1))*(s<=flatLength?1:0);
            var p=line[i];
            for(int j=0;j<=ACROSS;j++) {
                float z=WIDTH*(j/(float)ACROSS-.5F),lift=curl*.9F*z*z/(WIDTH*.5F);
                float x=p[0]+p[2]*lift,y=p[1]+p[3]*lift;
                // Under the curl the surface normal leans toward the middle; offsets stay along the strip normal.
                top[i][j]=new Vector3f(x+p[2]*THICK/2,y+p[3]*THICK/2,z);
                bottom[i][j]=new Vector3f(x-p[2]*THICK/2,y-p[3]*THICK/2,z);
            }
        }
        for(int i=0;i<SEGMENTS;i++) {
            var p=line[i];var n=new Vector3f(p[2],p[3],0);
            float u0=i*LENGTH/SEGMENTS/PIXEL,u1=(i+1)*LENGTH/SEGMENTS/PIXEL;
            for(int j=0;j<ACROSS;j++) {
                float v0=j*WIDTH/ACROSS/PIXEL,v1=(j+1)*WIDTH/ACROSS/PIXEL;
                face(m,BLUE,n,new Vector3f[]{top[i][j],top[i+1][j],top[i+1][j+1],top[i][j+1]},u0,u1,v0,v1);
                face(m,ORANGE,new Vector3f(n).negate(),new Vector3f[]{bottom[i][j],bottom[i+1][j],bottom[i+1][j+1],bottom[i][j+1]},u0,u1,v0,v1);
            }
            // Long edges show the layers.
            face(m,EDGE,new Vector3f(0,0,-1),new Vector3f[]{bottom[i][0],bottom[i+1][0],top[i+1][0],top[i][0]},u0,u1,0,4);
            face(m,EDGE,new Vector3f(0,0,1),new Vector3f[]{bottom[i][ACROSS],bottom[i+1][ACROSS],top[i+1][ACROSS],top[i][ACROSS]},u0,u1,0,4);
        }
        // End caps.
        for(int end=0;end<=1;end++) {
            int i=end==0?0:SEGMENTS;
            var t=new Vector3f(line[Math.min(SEGMENTS,i+1)][0]-line[Math.max(0,i-1)][0],line[Math.min(SEGMENTS,i+1)][1]-line[Math.max(0,i-1)][1],0);
            if(end==0) t.negate();
            for(int j=0;j<ACROSS;j++)
                face(m,EDGE,t,new Vector3f[]{bottom[i][j],bottom[i][j+1],top[i][j+1],top[i][j]},j*2,j*2+2,0,4);
        }
        return m.finish();
    }

    private static void face(FacetMesh m,float[] region,Vector3f outward,Vector3f[] p,float u0,float u1,float v0,float v1) {
        float ru0=region[0]+Math.min(region[2]-.02F,u0),ru1=region[0]+Math.min(region[2]-.02F,u1);
        float rv0=region[1]+Math.min(region[3]-.02F,v0),rv1=region[1]+Math.min(region[3]-.02F,v1);
        m.quadUV(outward,p,new float[][]{{ru0,rv0},{ru1,rv0},{ru1,rv1},{ru0,rv1}});
    }
}
