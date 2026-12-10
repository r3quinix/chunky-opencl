#include <cmath>
#include <cstdio>
#include <cstdlib>
#include <algorithm>
#include <array>
using F3=float __attribute__((ext_vector_type(3)));using F2=float __attribute__((ext_vector_type(2)));using I3=int __attribute__((ext_vector_type(3)));using I2=int __attribute__((ext_vector_type(2)));
#define BIND(ret,name,args,sym) extern "C" ret name args asm(sym); extern "C" ret name args
BIND(float,cfabs,(float a),"_Z4fabsf"){return std::fabs(a);}
BIND(float,cfmin,(float a,float b),"_Z4fminff"){return std::fmin(a,b);}
BIND(float,cfmax,(float a,float b),"_Z4fmaxff"){return std::fmax(a,b);}
BIND(float,cfloor,(float a),"_Z5floorf"){return std::floor(a);}
BIND(F3,cvfloor,(F3 a),"_Z5floorDv3_f"){return F3{std::floor(a.x),std::floor(a.y),std::floor(a.z)};}
BIND(F3,cvfma,(F3 a,F3 b,F3 c),"_Z3fmaDv3_fS_S_"){return F3{std::fma(a.x,b.x,c.x),std::fma(a.y,b.y,c.y),std::fma(a.z,b.z,c.z)};}
BIND(F2,cv2fma,(F2 a,F2 b,F2 c),"_Z3fmaDv2_fS_S_"){return F2{std::fma(a.x,b.x,c.x),std::fma(a.y,b.y,c.y)};}
BIND(F3,cnormalize,(F3 a),"_Z9normalizeDv3_f"){return a/std::sqrt(a.x*a.x+a.y*a.y+a.z*a.z);}
BIND(float,cnextafter,(float a,float b),"_Z9nextafterff"){return std::nextafter(a,b);}
BIND(int,cmin,(int a,int b),"_Z3minii"){return std::min(a,b);}
BIND(F3,cfloat3,(I3 a),"_Z14convert_float3Dv3_i"){return F3{(float)a.x,(float)a.y,(float)a.z};}
BIND(I2,cint2,(F2 a),"_Z16convert_int2_rtnDv2_f"){return I2{(int)std::floor(a.x),(int)std::floor(a.y)};}
BIND(F3,cvload3,(size_t a,const float* p),"_Z6vload3mPU8CLglobalKf"){p+=3*a;return F3{p[0],p[1],p[2]};}
BIND(void,cvstore3,(F3 v,size_t a,float* p),"_Z7vstore3Dv3_fmPU8CLglobalf"){p+=3*a;p[0]=v.x;p[1]=v.y;p[2]=v.z;}
BIND(float,cclamp,(float a,float lo,float hi),"_Z5clampfff"){return std::clamp(a,lo,hi);}
BIND(int,iclamp,(int a,int lo,int hi),"_Z5clampiii"){return std::clamp(a,lo,hi);}
BIND(float,cdot,(F3 a,F3 b),"_Z3dotDv3_fS_"){return a.x*b.x+a.y*b.y+a.z*b.z;}
BIND(float,csin,(float a),"_Z3sinf"){return std::sin(a);}
BIND(float,ccos,(float a),"_Z3cosf"){return std::cos(a);}
BIND(float,csqrt,(float a),"_Z4sqrtf"){return std::sqrt(a);}
BIND(float,cpow,(float a,float b),"_Z3powff"){return std::pow(a,b);}
BIND(F3,cvmin,(F3 a,F3 b),"_Z4fminDv3_fS_"){return F3{std::fmin(a.x,b.x),std::fmin(a.y,b.y),std::fmin(a.z,b.z)};}
BIND(F3,cvmax,(F3 a,F3 b),"_Z4fmaxDv3_fS_"){return F3{std::fmax(a.x,b.x),std::fmax(a.y,b.y),std::fmax(a.z,b.z)};}
using F4=float __attribute__((ext_vector_type(4))); using I4=int __attribute__((ext_vector_type(4)));
BIND(int,cmax,(int a,int b),"_Z3maxii"){return std::max(a,b);}
BIND(F3,ccross,(F3 a,F3 b),"_Z5crossDv3_fS_"){return F3{a.y*b.z-a.z*b.y,a.z*b.x-a.x*b.z,a.x*b.y-a.y*b.x};}
// These tests use packed constant colour, not an image. Abort if an atlas read is attempted.
BIND(F4,mockAtlas,(void* a,void* s,I4 i),"_Z11read_imagef20ocl_image2d_array_ro11ocl_samplerDv4_i"){std::abort();}
extern "C" void* __translate_sampler_initializer(int){return nullptr;}
extern "C" void cutout_test(const int*,float*,void*);
extern "C" void glass_geometry(const int*,const int*,const int*,float*,void*);
extern "C" void glass_test(const float*,float*);
extern "C" void lighting_test(const float*,const float*,float*);
extern "C" void reflection_test(const float*,const float*,float*);
extern "C" void geometry_test(const int*,const float*,const float*,float*);
void check(bool c,const char* msg){if(!c){fprintf(stderr,"FAIL: %s\n",msg);exit(1);}}
bool close(float a,float b){return std::fabs(a-b)<0.002f;}
int main(){int water[]={1,-1,-1,0,0,-1,-1,0,0}; constexpr int BIOME_BASE=4119+128*128*3; float settings[BIOME_BASE+8+128*128*12]={};settings[2]=1;settings[4]=12;
 auto trace=[&](std::array<float,6> ray){std::array<float,16> r;geometry_test(water,settings,ray.data(),r.data());return r;};
 auto a=trace({2,20,2,0,-1,0});check(close(a[0],4)&&close(a[1],16),"perspective vertical top and length");
 settings[4109]=1;auto b=trace({2,20000,2,0,-1,0});check(close(b[0],4)&&close(b[5]-b[1],4),"long parallel ray surface and length");
 auto c=trace({2,20000,2,0,-2,0});check(close(c[0],4)&&close(c[5]-c[1],4),"parallel direction normalized");
 settings[1]=1; for(int i=13;i<4109;i++)settings[i]=65535;auto d=trace({2,5,2,0,-1,0});check(d[2]==1&&close(d[5]-d[3],17),"parallel line extended to clouds");
 auto e=trace({2,20000,2,0,-1,0});check(e[2]==1&&close(e[5]-e[3],17),"long parallel cloud first");
 settings[1]=0;auto f=trace({2,20000,2,0,-1,0});check(f[2]==0,"disabled clouds");
 settings[4109]=0;auto g=trace({-5,2,2,1,0,0});check(close(g[0],8)&&std::isinf(g[1]),"side entry is not a top surface");
 auto h=trace({2,2,2,0,-1,0});check(close(h[0],2)&&std::isinf(h[1]),"underwater start is not a surface");
 auto j=trace({1,10,1,.2f,-1,.15f});check(close(j[0],4*std::sqrt(1.0625f))&&close(j[5]+j[1]*j[8],4),"oblique entry");
 check(close(a[11],4)&&close(b[11],4)&&close(j[11],4),"surface height snapped on all rays");
 check(close(a[10],b[10])&&close(a[12],b[12]),"parallel/perspective matching ray surface coordinates");
 check(a[14]<4 && a[14]>3.99f,"sample just within wet voxel");
 auto shade=[&](float c,float spec,float x,float z){float in[5]={c,spec,x,0,z},out[4];reflection_test(settings,in,out);return std::array<float,4>{out[0],out[1],out[2],out[3]};};
 settings[4114]=.04f;settings[4115]=.1f;settings[4116]=.5f;
 auto k=shade(1,.12f,0,0);check(close(k[0],.1379256f)&&close(k[1],.04f)&&close(k[3],.5f),"base specular and custom color");
 check(close(shade(0,.12f,0,0)[0],1),"grazing reflection");
 check(close(shade(1,0,0,0)[0],.02037f),"zero specular retains original Fresnel");
 settings[4118]=1024; int idx=4119+3*(2*128+1);settings[idx]=.09f;settings[idx+1]=.18f;settings[idx+2]=.7f;
 auto l=shade(.77f,.12f,12,20);check(close(l[1],.09f)&&close(l[2],.18f)&&close(l[3],.7f),"atlas coordinates");
 check(l[0]>.13f&&l[0]<.15f,"steep reflection coefficient");
 puts("17 native host geometry/shading cases passed using actual OpenCL helper code (not an OpenCL device)");
 settings[BIOME_BASE]=1024;
 int ti=BIOME_BASE+8+12*(2*128+1);
 settings[ti]=.12f;settings[ti+1]=.24f;settings[ti+2]=.04f;
 settings[ti+9]=.6f;settings[ti+10]=.4f;settings[ti+11]=.2f;
 float in[9]={12,0,20,0,1,0,0,1,0},out[15];
 lighting_test(settings,in,out);
 check(close(out[0],.12f)&&close(out[1],.24f)&&close(out[2],.04f),"foliage atlas color");
 check(close(out[3],.6f)&&close(out[4],.4f)&&close(out[5],.2f),"dry foliage atlas color");
 check(close(out[6],1)&&close(out[7],1)&&close(out[8],1),"constant tint not double applied");
 check(close(out[9],1),"no cloud direct light");
 check(out[11]>0,"normal offset moves off surface");
 check(out[13]>=.99954f&&out[14]<1e-5f,"1000 cone samples are normalized and inside sun disc");
 settings[1]=1; lighting_test(settings,in,out);check(close(out[9],.3f),"cloud shadow in preview");
 settings[1]=0;settings[BIOME_BASE+6]=1;lighting_test(settings,in,out);check(close(out[9],.3f),"non luminous sun");
 puts("8 additional host lighting/biome cases passed");
 auto glass=[](std::array<float,4> c){std::array<float,17> v{};glass_test(c.data(),v.data());return v;};
 auto g1=glass({1,.1f,.05f,.5f});
 check(close(g1[0],.5f)&&close(g1[1],.5f),"half-alpha red diffuse probability");
 check(close(g1[2],1)&&close(g1[3],.55f)&&close(g1[4],.525f),"simple transmission tint");
 check(g1[5]>g1[6]&&g1[6]>g1[7]&&g1[5]<=1.0f,"fancy transmission retains red and cap");
 check(close(g1[8],.5f)&&close(g1[9],.275f)&&close(g1[10],.2625f),"coloured direct shadow filter");
 auto g2=glass({.2f,.4f,.8f,.3f});check(close(g2[1],1-std::pow(.7f,.8f)),"CPU-inspired diffuse formula");
 check(g2[7]>g2[6]&&g2[6]>g2[5],"blue filter retains colour ordering");
 auto g3=glass({.7f,.7f,.7f,0});check(close(g3[0],0)&&close(g3[1],0)&&close(g3[2],1)&&close(g3[8],1),"clear surface passes unfiltered direct light");
 auto g4=glass({.2f,.3f,.4f,1});check(close(g4[0],1)&&close(g4[1],1)&&close(g4[8],0)&&close(g4[9],0)&&close(g4[10],0),"opaque texture remains opaque");
 check(g1[11]>400&&g1[14]<400&&close(g1[12],20)&&close(g1[15],20),"transmitted ray advances to appropriate side");
 auto g5=glass({0,0,0,.4f});check(std::isfinite(g5[5])&&std::isfinite(g5[6])&&std::isfinite(g5[7]),"black tint finite");
 puts("10 glass material and ray-advance cases passed");
 int tree[]={1,-2,0,0,0,-4,0,0,0}; int blocks[]={0,0,1,0,1,6};
 int mats[]={0,0,0,(int)0x80ff2211u,0,0,0,0,0,(int)0xff112233u,0,0}; float gout[7]={};
 glass_geometry(tree,blocks,mats,gout,nullptr);
 check(gout[0]==1&&close(gout[1],1)&&close(gout[2],128/255.0f),"first glass cube entry and alpha");
 check(gout[3]==1&&close(gout[4],1.999f)&&close(gout[5],1)&&gout[6]==6,"continue through glass region to opaque block");
 mats[3]=0x00ff2211; glass_geometry(tree,blocks,mats,gout,nullptr);check(gout[0]==1&&close(gout[1],3)&&close(gout[2],1),"fully transparent glass texel skipped");
 puts("3 actual octree and block-intersection host cases passed (packed constant colours)");
 // Sample packed constant colours using the actual kernel: partial alpha, holes, and glass.
 int cutMats[60]={};
 auto set=[&](int i,int flags,unsigned tint,unsigned argb){cutMats[i*6]=flags;cutMats[i*6+1]=(int)tint;cutMats[i*6+3]=(int)argb;};
 set(0,8,0,0x80448822);set(1,8,0,0x00448822);set(2,0,0x01000000,0x80448822);
 set(3,0,0x02000000,0x40448822);set(4,0,0x03000000,0x40448822);set(5,0,0x04000000,0x40448822);
 set(6,0,0,0x80ff2211);set(7,0,0,0x00ff2211);set(8,0,0,0xff112233);set(9,8,0xff448822,0x80448822);
 float cut[30]={};cutout_test(cutMats,cut,nullptr);
 check(cut[0]==1&&cut[1]==1&&cut[2]==1,"untinted vegetation stays solid");
 check(cut[3]==0&&cut[4]==0&&cut[5]==1,"foliage hole stays open");
 for(int i=2;i<=5;i++)check(cut[i*3]==1&&cut[i*3+1]==1&&cut[i*3+2]==1,"biome cutout remains opaque");
 check(cut[18]==1&&close(cut[19],128/255.f)&&cut[20]==0,"stained glass keeps alpha");
 check(cut[21]==0&&cut[22]==0&&cut[23]==0,"clear glass hole stays open");
 check(cut[24]==1&&cut[25]==1&&cut[26]==0,"opaque material unchanged");
 check(cut[27]==1&&cut[28]==1&&cut[29]==1,"constant-tinted leaves stay opaque");
 puts("10 cutout-versus-glass kernel material cases passed (packed constant colours)");
}
