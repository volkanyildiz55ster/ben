// Özgün NEBULA robotu: SDF ışın yürütme ile üretilir (üçüncü taraf görsel kullanılmaz).
#include <math.h>
#include <stdio.h>
#include <stdlib.h>
typedef struct { float x,y,z; } V;
static V v(float x,float y,float z){V r={x,y,z};return r;}
static V add(V a,V b){return v(a.x+b.x,a.y+b.y,a.z+b.z);} static V sub(V a,V b){return v(a.x-b.x,a.y-b.y,a.z-b.z);}
static V mul(V a,float s){return v(a.x*s,a.y*s,a.z*s);} static float dot(V a,V b){return a.x*b.x+a.y*b.y+a.z*b.z;}
static float len(V a){return sqrtf(dot(a,a));} static V nor(V a){return mul(a,1/len(a));}
static float clampf(float x,float a,float b){return x<a?a:x>b?b:x;}
static float cone(V p,V a,V b,float ra,float rb){V ab=sub(b,a),ap=sub(p,a);float h=clampf(dot(ap,ab)/dot(ab,ab),0,1);return len(sub(ap,mul(ab,h)))-(ra+(rb-ra)*h);}
static float ell(V p,V c,V r){V q=sub(p,c);float k0=len(v(q.x/r.x,q.y/r.y,q.z/r.z)),k1=len(v(q.x/(r.x*r.x),q.y/(r.y*r.y),q.z/(r.z*r.z)));return k0*(k0-1)/k1;}
static float box(V p,V c,V h,float r){V q=sub(p,c);float x=fabsf(q.x)-h.x+r,y=fabsf(q.y)-h.y+r,z=fabsf(q.z)-h.z+r;
 return len(v(fmaxf(x,0),fmaxf(y,0),fmaxf(z,0)))+fminf(fmaxf(x,fmaxf(y,z)),0)-r;}
static float smin(float a,float b,float k){float h=clampf(.5f+.5f*(b-a)/k,0,1);return b+(a-b)*h-k*h*(1-h);}
#define M(d_,m_) do{float t_=(d_);if(t_<d){d=t_;m=(m_);}}while(0)
static float map(V p,int*mat){
 float d=1e9f;int m=0; V s=v(fabsf(p.x),p.y,p.z);
 // kask ve boyun
 M(ell(p,v(0,7.25f,0),v(.40f,.50f,.44f)),0);
 M(box(p,v(0,6.98f,.17f),v(.25f,.17f,.25f),.12f),0);
 M(box(s,v(.40f,7.22f,0),v(.07f,.16f,.16f),.05f),1);
 M(cone(p,v(0,6.5f,0),v(0,6.95f,0),.19f,.17f),1);
 // göğüs, karın, kalça
 M(smin(ell(s,v(.34f,5.93f,.08f),v(.56f,.47f,.46f)),ell(p,v(0,5.75f,-.05f),v(.72f,.72f,.43f)),.12f),0);
 M(cone(s,v(.18f,6.45f,-.05f),v(.85f,6.22f,-.05f),.17f,.14f),0);
 M(cone(p,v(0,4.55f,0),v(0,5.3f,0),.30f,.34f),1);
 for(int i=0;i<3;i++) M(box(s,v(.17f,4.72f+i*.27f,.25f),v(.15f,.11f,.12f),.07f),0);
 M(smin(ell(p,v(0,4.35f,0),v(.55f,.34f,.36f)),ell(s,v(.3f,4.2f,0),v(.28f,.34f,.33f)),.1f),0);
 // kollar
 M(ell(s,v(1.08f,6.18f,0),v(.43f,.40f,.42f)),0);
 M(cone(s,v(1.08f,6.0f,0),v(1.32f,4.95f,-.03f),.22f,.17f),1);
 M(cone(s,v(1.14f,5.78f,.02f),v(1.28f,5.15f,0),.29f,.22f),0);
 M(ell(s,v(1.34f,4.88f,-.03f),v(.19f,.19f,.19f)),1);
 M(cone(s,v(1.38f,4.68f,0),v(1.56f,3.75f,.14f),.27f,.15f),0);
 M(cone(s,v(1.56f,3.75f,.14f),v(1.59f,3.6f,.16f),.11f,.11f),1);
 M(box(s,v(1.62f,3.38f,.18f),v(.13f,.21f,.16f),.08f),0);
 for(int i=0;i<4;i++){float z=.06f+i*.085f; M(cone(s,v(1.62f,3.22f,z),v(1.57f,2.93f,z+.04f),.046f,.035f),1);}
 M(cone(s,v(1.49f,3.42f,.28f),v(1.42f,3.15f,.34f),.06f,.04f),1);
 // bacaklar
 M(cone(s,v(.34f,4.15f,0),v(.55f,2.45f,.03f),.27f,.18f),1);
 M(cone(s,v(.37f,3.95f,.06f),v(.53f,2.72f,.08f),.37f,.23f),0);
 M(ell(s,v(.56f,2.36f,.1f),v(.22f,.27f,.23f)),0);
 M(cone(s,v(.56f,2.3f,0),v(.72f,.55f,-.02f),.19f,.13f),1);
 M(cone(s,v(.59f,2.02f,.06f),v(.70f,.72f,.02f),.30f,.17f),0);
 M(cone(s,v(.60f,1.85f,-.14f),v(.66f,1.35f,-.12f),.24f,.14f),0);
 M(ell(s,v(.73f,.5f,0),v(.17f,.17f,.17f)),1);
 M(box(s,v(.76f,.19f,.2f),v(.24f,.19f,.48f),.15f),0);
 // ışıklar: vizör, yıldız çekirdek, eklem halkaları
 M(box(p,v(0,7.24f,.425f),v(.27f,.036f,.045f),.03f),2);
 { float ax=fabsf(p.x),ay=fabsf(p.y-5.85f); float star=powf(ax/.25f,.6f)+powf(ay/.32f,.6f)-1;
   M(fmaxf(star*.07f,fabsf(p.z-.52f)-.04f),2); }
 M(ell(s,v(1.48f,6.22f,.16f),v(.055f,.12f,.09f)),2);
 M(ell(s,v(.56f,2.36f,.32f),v(.075f,.075f,.04f)),2);
 M(ell(s,v(1.34f,4.88f,.15f),v(.055f,.055f,.04f)),2);
 M(box(s,v(.76f,.17f,.675f),v(.13f,.02f,.02f),.01f),2);
 if(mat)*mat=m; return d*.9f;
}
static V normal(V p){float e=.004f;return nor(v(map(add(p,v(e,0,0)),0)-map(add(p,v(-e,0,0)),0),map(add(p,v(0,e,0)),0)-map(add(p,v(0,-e,0)),0),map(add(p,v(0,0,e)),0)-map(add(p,v(0,0,-e)),0)));}
static float ao(V p,V n){float o=0,w=1;for(int i=1;i<=5;i++){float h=.07f*i;o+=(h-map(add(p,mul(n,h)),0))*w;w*=.7f;}return clampf(1-1.3f*o,0,1);}
static float band(float x,float c,float w){float d=(x-c)/w;return expf(-d*d);}
int main(){
 int W=1040,H=2000; float yaw=-.24f,cs=cosf(yaw),sn=sinf(yaw);
 unsigned char*col=calloc(W*H,4),*glow=calloc(W*H,3);
 for(int j=0;j<H;j++)for(int i=0;i<W;i++){
  float sx=((i+.5f)/W-.5f)*4.16f, sy=7.93f-(j+.5f)/H*8.0f;
  V eye=v(0,3.4f,26), tgt=v(sx,sy,0), rd=nor(sub(tgt,eye));
  V ro=v(cs*eye.x+sn*eye.z,eye.y,-sn*eye.x+cs*eye.z), d=v(cs*rd.x+sn*rd.z,rd.y,-sn*rd.x+cs*rd.z);
  float t=23; int m=-1,hit=0; for(int k=0;k<160&&t<30;k++){V p=add(ro,mul(d,t));float h=map(p,&m);if(h<.002f){hit=1;break;}t+=h;}
  if(!hit)continue;
  V p=add(ro,mul(d,t)),n=normal(p);
  // görünüm uzayı normali
  V nv=v(cs*n.x-sn*n.z,n.y,sn*n.x+cs*n.z), view=mul(d,-1), r=sub(d,mul(n,2*dot(d,n)));
  V rv=v(cs*r.x-sn*r.z,r.y,sn*r.x+cs*r.z);
  float occ=ao(p,n), fres=powf(1-clampf(dot(n,view),0,1),3);
  V c; int emit=0;
  if(m==2){c=v(.72f,.97f,1);emit=1;}
  else{
   V base=m==0?v(.028f,.052f,.105f):v(.012f,.018f,.032f);
   float key=clampf(dot(nv,nor(v(-.55f,.6f,.6f))),0,1), fill=clampf(dot(nv,nor(v(.7f,.1f,.6f))),0,1);
   c=add(mul(base,.5f+2.6f*key),mul(v(.02f,.07f,.17f),fill));
   // stüdyo yansımaları: metal görünümü
   float k=m==0?1:.4f;
   c=add(c,mul(v(.55f,.8f,1),k*.75f*band(rv.x,-.62f,.13f)*clampf(rv.y+.9f,0,1)));
   c=add(c,mul(v(.05f,.38f,1),k*.8f*band(rv.x,.72f,.17f)));
   c=add(c,mul(v(.18f,.5f,.9f),k*.35f*band(rv.y,.55f,.2f)));
   c=add(c,mul(v(.0f,.55f,1),k*.28f*clampf(-rv.y,0,1)));
   V hkey=nor(add(nor(v(-.45f,.65f,.6f)),v(0,0,1)));
   c=add(c,mul(v(.8f,.92f,1),k*.8f*powf(clampf(dot(nv,hkey),0,1),60)));
   c=add(c,mul(v(.08f,.52f,1),fres*(1.25f*clampf(fabsf(nv.x)*1.4f,0,1))));
   c=mul(c,(.18f+.82f*occ)*.86f);
   // koyu panel çizgileri: zırhı parçalara ayırır
   if(m==0){ float ax=fabsf(p.x),y=p.y; int g=0;
    float lines[]={1.5f,3.35f};
    for(int i=0;i<2;i++){float q=y+(ax-.55f)*.35f; if(fabsf(q-lines[i])<.017f&&ax<1.05f)g=1;}
    if(ax>.9f&&(fabsf(y+ax*.3f-6.1f)<.017f||fabsf(y+ax*.22f-5.5f)<.015f||fabsf(y-ax*.35f-3.75f)<.015f||fabsf(y+ax*.2f-6.72f)<.017f))g=1;
    if(y>5.2f&&y<6.5f&&fabsf(ax-(.12f+(y-5.2f)*.42f))<.015f)g=1;
    if(y>6.9f&&(fabsf(y-7.46f+ax*ax*.5f)<.012f||fabsf(y-7.05f-ax*.25f)<.012f))g=1;
    if(g)c=mul(c,.18f); }
   // zırh derzleri: ince mavi çizgiler
   if(m==0){ float ax=fabsf(p.x);
    float seam=0;
    if(fabsf(p.y-(5.62f+ax*.33f))<.014f&&ax<.78f&&p.z>.2f)seam=1;
    if(ax<.012f&&p.y>6.2f&&p.y<6.45f&&p.z>.2f)seam=1;
    if(p.y>2.85f&&p.y<3.75f&&p.z>.25f&&fabsf(ax-(.49f+(3.4f-p.y)*.13f))<.016f)seam=1;
    if(p.y>.95f&&p.y<1.95f&&p.z>.2f&&fabsf(ax-(.655f+(1.4f-p.y)*.093f))<.016f)seam=1;
    if(p.y>3.95f&&p.y<4.6f&&p.z>.2f&&fabsf(p.y-(4.14f+ax*.55f))<.014f)seam=1;
    if(p.y>7.46f&&ax<.014f&&p.z>0)seam=1;
    if(ax>1.3f&&p.y>3.95f&&p.y<4.55f&&p.z>.14f&&fabsf(ax-(1.43f+(4.5f-p.y)*.19f))<.018f)seam=1;
    if(seam){c=v(.15f,.75f,1);emit=1;}
   }
  }
  int o=(j*W+i)*4;
  col[o]=255*powf(clampf(c.x,0,1),.85f);col[o+1]=255*powf(clampf(c.y,0,1),.85f);col[o+2]=255*powf(clampf(c.z,0,1),.85f);col[o+3]=255;
  if(emit){glow[(j*W+i)*3]=40;glow[(j*W+i)*3+1]=190;glow[(j*W+i)*3+2]=255;}
 }
 FILE*f=fopen("col.raw","wb");fwrite(col,4,W*H,f);fclose(f);f=fopen("glow.raw","wb");fwrite(glow,3,W*H,f);fclose(f);return 0;}
