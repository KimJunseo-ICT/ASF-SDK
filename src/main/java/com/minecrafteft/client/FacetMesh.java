package com.minecrafteft.client;

import org.joml.Matrix4f;
import org.joml.Vector3f;
import java.util.ArrayList;

/**
 * Shared builder for the Salewa-style item models (pure JOML): flat-shaded quads with planar pixel texels.
 * Output is a float array of x, y, z, u, v, nx, ny, nz per vertex, four vertices per quad, drawn with
 * {@code RenderType.entityCutoutNoCull}. Used by {@link Ai2CaseShape} and {@link AluSplintShape}.
 * <p>
 * A {@link Material} holds atlas regions {x,y,w,h} in texels for faces facing +Z, -Z, ±X and ±Y. With
 * {@code top} set, texels are projected in model space (v = 0 at height {@code top}); with NaN they are
 * centred on the solid being built.
 */
final class FacetMesh {
    record Material(int[] z,int[] back,int[] x,int[] y,float top) {
        static Material uniform(int x,int y,int w,int h) {int[] r={x,y,w,h};return new Material(r,r,r,r,Float.NaN);}
    }

    private final ArrayList<Float> data=new ArrayList<>();
    private final float pixel,atlas;
    private final Vector3f origin=new Vector3f();
    FacetMesh(float pixel,float atlas) {this.pixel=pixel;this.atlas=atlas;}
    int size() {return data.size();}

    float[] finish() {
        float[] out=new float[data.size()];
        for(int i=0;i<out.length;i++) out[i]=data.get(i);
        return out;
    }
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

    /** Rounded rectangle in XY at depth z, counter-clockwise, two facets per corner (12 points). */
    static Vector3f[] outline(float w,float h,float r,float z) {
        float[][] corners={{w-r,h-r,0},{-w+r,h-r,90},{-w+r,-h+r,180},{w-r,-h+r,270}};
        var out=new Vector3f[12];int k=0;
        for(var c:corners) for(int i=0;i<3;i++) {
            double a=Math.toRadians(c[2]+45*i);
            out[k++]=new Vector3f(c[0]+r*(float)Math.cos(a),c[1]+r*(float)Math.sin(a),z);
        }
        return out;
    }
    /**
     * Open box: closed face at {@code base}, open rim at {@code rim}, outer edge rounded by {@code bevel},
     * walls {@code wall} thick. Outside uses {@code outer}, the inside {@code inner}.
     */
    void tray(Material outer,Material inner,float w,float h,float r,float wall,float bevel,float base,float rim) {
        float dir=Math.signum(rim-base);
        var o0=outline(w-bevel,h-bevel,Math.max(.004F,r-bevel*.6F),base);
        var o1=outline(w,h,r,base+dir*bevel);
        var o2=outline(w,h,r,rim);
        var i2=outline(w-wall,h-wall,Math.max(.003F,r-wall),rim);
        var i1=outline(w-wall,h-wall,Math.max(.003F,r-wall),base+dir*wall);
        origin.set(0,0,(base+rim)/2);
        fan(outer,o0,new Vector3f(0,0,base),new Vector3f(0,0,-dir));
        band(outer,o0,o1,false,-dir*.6F);
        band(outer,o1,o2,false,0);
        for(int j=0;j<12;j++) quad(outer,new Vector3f(0,0,dir),o2[j],o2[(j+1)%12],i2[(j+1)%12],i2[j]);
        band(inner,i2,i1,true,0);
        fan(inner,i1,new Vector3f(0,0,base+dir*wall),new Vector3f(0,0,dir));
    }
    /** Rounded plate from z0 to z1 whose z1 face is bevelled in by {@code bevel}. */
    void slab(Material mat,float w,float h,float r,float z0,float z1,float bevel) {
        float dir=Math.signum(z1-z0);
        var a=outline(w,h,r,z0);var b=outline(w,h,r,z1-dir*bevel);var c=outline(w-bevel,h-bevel,Math.max(.003F,r-bevel*.6F),z1);
        origin.set(0,0,(z0+z1)/2);
        fan(mat,a,new Vector3f(0,0,z0),new Vector3f(0,0,-dir));
        band(mat,a,b,false,0);
        band(mat,b,c,false,dir*.6F);
        fan(mat,c,new Vector3f(0,0,z1),new Vector3f(0,0,dir));
    }
    void band(Material mat,Vector3f[] a,Vector3f[] b,boolean inward,float tilt) {
        for(int j=0;j<a.length;j++) {
            int k=(j+1)%a.length;
            var mid=new Vector3f(a[j]).add(a[k]).add(b[k]).add(b[j]).mul(.25F);
            var out=new Vector3f(mid.x-origin.x,mid.y-origin.y,0).normalize().add(0,0,tilt);
            quad(mat,inward?out.negate():out,a[j],a[k],b[k],b[j]);
        }
    }
    void fan(Material mat,Vector3f[] ring,Vector3f centre,Vector3f normal) {
        for(int j=0;j<ring.length;j+=2) quad(mat,normal,centre,ring[j],ring[j+1],ring[(j+2)%ring.length]);
    }
    /** Box with all twelve edges bevelled by {@code c}. */
    /** Plain axis-aligned box (block-model style cuboid). */
    void box(Material mat,float x0,float y0,float z0,float x1,float y1,float z1) {
        origin.set((x0+x1)/2,(y0+y1)/2,(z0+z1)/2);
        Vector3f a=new Vector3f(x0,y0,z0),b=new Vector3f(x1,y0,z0),c=new Vector3f(x1,y1,z0),d=new Vector3f(x0,y1,z0),
                e=new Vector3f(x0,y0,z1),f=new Vector3f(x1,y0,z1),g=new Vector3f(x1,y1,z1),h=new Vector3f(x0,y1,z1);
        quad(mat,new Vector3f(0,0,1),e,f,g,h);
        quad(mat,new Vector3f(0,0,-1),a,b,c,d);
        quad(mat,new Vector3f(1,0,0),b,c,g,f);
        quad(mat,new Vector3f(-1,0,0),a,d,h,e);
        quad(mat,new Vector3f(0,1,0),d,c,g,h);
        quad(mat,new Vector3f(0,-1,0),a,b,f,e);
    }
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
    /** Prism along X with {@code sides} facets (8 = octagon), radius r0 at x0 tapering to r1 at x1. */
    void rodX(Material mat,float x0,float x1,float y,float z,float r0,float r1,int sides) {
        var a=new Vector3f[sides];var b=new Vector3f[sides];
        origin.set((x0+x1)/2,y,z);
        for(int i=0;i<sides;i++) {
            double t=Math.PI/sides+i*2*Math.PI/sides;
            a[i]=new Vector3f(x0,y+(float)Math.cos(t)*r0,z+(float)Math.sin(t)*r0);
            b[i]=new Vector3f(x1,y+(float)Math.cos(t)*r1,z+(float)Math.sin(t)*r1);
        }
        for(int i=0;i<sides;i++) {
            int j=(i+1)%sides;
            var mid=new Vector3f(a[i]).add(a[j]).add(b[i]).add(b[j]).mul(.25F);
            quad(mat,new Vector3f(0,mid.y-y,mid.z-z),a[i],a[j],b[j],b[i]);
        }
        for(int i=0;i+2<=sides;i+=2) {
            quad(mat,new Vector3f(-1,0,0),new Vector3f(x0,y,z),a[i],a[(i+1)%sides],a[(i+2)%sides]);
            quad(mat,new Vector3f(1,0,0),new Vector3f(x1,y,z),b[i],b[(i+1)%sides],b[(i+2)%sides]);
        }
    }
    /** Flat disc facing +Z from z0 to z1 with {@code sides} facets (even), its rim bevelled by {@code bevel}. */
    void disc(Material mat,float cx,float cy,float z0,float z1,float r,int sides,float bevel) {
        var a=new Vector3f[sides];var b=new Vector3f[sides];var c=new Vector3f[sides];
        origin.set(cx,cy,(z0+z1)/2);
        for(int i=0;i<sides;i++) {
            double t=Math.PI/sides+i*2*Math.PI/sides;
            float ca=(float)Math.cos(t),sa=(float)Math.sin(t);
            a[i]=new Vector3f(cx+ca*r,cy+sa*r,z0);b[i]=new Vector3f(cx+ca*r,cy+sa*r,z1-bevel);c[i]=new Vector3f(cx+ca*(r-bevel),cy+sa*(r-bevel),z1);
        }
        band(mat,a,b,false,0);
        band(mat,b,c,false,.8F);
        fan(mat,c,new Vector3f(cx,cy,z1),new Vector3f(0,0,1));
    }
    /**
     * Straight prism of a simple counter-clockwise polygon {x,y} from z0 to z1 (z0 < z1), its back and front rims
     * bevelled in by the given amounts, with optional back and front caps. Texels are projected around
     * (ox, oy, oz), so several prisms sharing that origin line up without seams.
     */
    void prism(Material mat,float[][] poly,float z0,float z1,float backBevel,float frontBevel,boolean backCap,boolean frontCap,float ox,float oy,float oz) {
        origin.set(ox,oy,oz);
        var rings=new java.util.ArrayList<Vector3f[]>();var tilts=new java.util.ArrayList<Float>();
        if(backBevel>0) { rings.add(ring(offset(poly,backBevel),z0));tilts.add(-.6F); }
        rings.add(ring(poly,z0+backBevel));tilts.add(0F);
        rings.add(ring(poly,z1-frontBevel));
        if(frontBevel>0) { tilts.add(.6F);rings.add(ring(offset(poly,frontBevel),z1)); }
        int n=poly.length;
        for(int r=0;r+1<rings.size();r++) {
            var a=rings.get(r);var b=rings.get(r+1);float tilt=tilts.get(r);
            for(int j=0;j<n;j++) {
                int k=(j+1)%n;
                float dx=poly[k][0]-poly[j][0],dy=poly[k][1]-poly[j][1];
                var out=new Vector3f(dy,-dx,0).normalize().add(0,0,tilt);
                quad(mat,out,a[j],a[k],b[k],b[j]);
            }
        }
        if(backCap) cap(mat,rings.get(0),new Vector3f(0,0,-1));
        if(frontCap) cap(mat,rings.get(rings.size()-1),new Vector3f(0,0,1));
    }
    private static Vector3f[] ring(float[][] poly,float z) {
        var out=new Vector3f[poly.length];
        for(int i=0;i<poly.length;i++) out[i]=new Vector3f(poly[i][0],poly[i][1],z);
        return out;
    }
    /** Polygon moved inward by d along each edge (exact for any corner angle). */
    private static float[][] offset(float[][] poly,float d) {
        int n=poly.length;var out=new float[n][];
        for(int i=0;i<n;i++) {
            float[] p=poly[(i+n-1)%n],c=poly[i],q=poly[(i+1)%n];
            float ax=c[1]-p[1],ay=-(c[0]-p[0]),la=(float)Math.hypot(ax,ay);ax/=la;ay/=la;
            float bx=q[1]-c[1],by=-(q[0]-c[0]),lb=(float)Math.hypot(bx,by);bx/=lb;by/=lb;
            float k=d/(1+ax*bx+ay*by);
            out[i]=new float[]{c[0]-(ax+bx)*k,c[1]-(ay+by)*k};
        }
        return out;
    }
    /** Ear-clipped cap of a counter-clockwise ring, one degenerate quad per triangle. */
    private void cap(Material mat,Vector3f[] ring,Vector3f normal) {
        var idx=new java.util.ArrayList<Integer>();
        for(int i=0;i<ring.length;i++) idx.add(i);
        int guard=0;
        while(idx.size()>3 && guard++<200) {
            for(int i=0;i<idx.size();i++) {
                var a=ring[idx.get((i+idx.size()-1)%idx.size())];var b=ring[idx.get(i)];var c=ring[idx.get((i+1)%idx.size())];
                float cross=(b.x-a.x)*(c.y-a.y)-(b.y-a.y)*(c.x-a.x);
                if(cross<=1e-9F) continue;
                boolean inside=false;
                for(int j:idx) {
                    var p=ring[j];
                    if(p==a || p==b || p==c) continue;
                    if(side(a,b,p)>0 && side(b,c,p)>0 && side(c,a,p)>0) { inside=true;break; }
                }
                if(inside) continue;
                quad(mat,normal,a,b,c,c);
                idx.remove(i);
                break;
            }
        }
        if(idx.size()==3) quad(mat,normal,ring[idx.get(0)],ring[idx.get(1)],ring[idx.get(2)],ring[idx.get(2)]);
    }
    private static float side(Vector3f a,Vector3f b,Vector3f p) { return (b.x-a.x)*(p.y-a.y)-(b.y-a.y)*(p.x-a.x); }
    /** Quad with explicit atlas texel coordinates (absolute) per corner. */
    void quadUV(Vector3f outward,Vector3f[] p,float[][] uv) {
        var n=new Vector3f(p[2]).sub(p[0]).cross(new Vector3f(p[3]).sub(p[1]));
        if(n.lengthSquared()<1e-14F) return;
        n.normalize();
        if(n.dot(outward)<0) n.negate();
        for(int k=0;k<4;k++) put(p[k],n,uv[k][0]/atlas,uv[k][1]/atlas);
    }
    /** Quad with the face normal, flipped to agree with {@code outward}; UV from the dominant axis. */
    void quad(Material mat,Vector3f outward,Vector3f a,Vector3f b,Vector3f c,Vector3f d) {
        var n=new Vector3f(c).sub(a).cross(new Vector3f(d).sub(b));
        if(n.lengthSquared()<1e-14F) n=new Vector3f(b).sub(a).cross(new Vector3f(c).sub(a));
        if(n.lengthSquared()<1e-14F) return;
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
        put(point,n,(region[0]+u)/atlas,(region[1]+w)/atlas);
    }
    private void put(Vector3f p,Vector3f n,float u,float v) {
        data.add(p.x);data.add(p.y);data.add(p.z);data.add(u);data.add(v);data.add(n.x);data.add(n.y);data.add(n.z);
    }
}
