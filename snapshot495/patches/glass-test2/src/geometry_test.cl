#include "rayTracer.cl"
// Host-side native compilation of the same geometry helpers, not a GPU test.
__kernel void geometry_test(__global const int* water, __global const float* settings, __global const float* input, __global float* result){
    Ray ray; ray.origin=vload3(0,input); ray.direction=vload3(1,input);ray.flags=0;ray.material=0;
    ray=preparePrimaryRay(ray,3,settings);
    float top, cloudT=0;float3 normal;
    float3 wet,surface;
    float length=Water_traceDetailed(Octree_create(water,3),ray,1000000.0f,&top,&wet,&surface);
    bool cloud=Cloud_hit(settings,ray,1000000.0f,&cloudT,&normal);
    result[0]=length;result[1]=top;result[2]=cloud?1:0;result[3]=cloudT;
    vstore3(ray.origin,0,result+4);vstore3(ray.direction,0,result+7);
    vstore3(surface,0,result+10);
    vstore3(wet,0,result+13);
}

__kernel void reflection_test(__global const float* settings,__global const float* input,__global float* result){
    result[0]=Water_reflectance(input[0],input[1]);
    vstore3(Water_color(vload3(0,input+2),settings),0,result+1);
}

__kernel void lighting_test(__global const float* settings,__global const float* input,__global float* result) {
    float3 pos=vload3(0,input),n=vload3(1,input);
    Sun sun;sun.sw=vload3(2,input);sun.su=(float3)(1,0,0);sun.sv=(float3)(0,0,1);
    vstore3(Biome_color(settings,pos,1),0,result);
    vstore3(Biome_color(settings,pos,4),1,result);
    vstore3(Biome_color(settings,pos,255),2,result);
    result[9]=Lighting_previewShade(settings,sun,pos,n);
    vstore3(Lighting_offset(pos,n),0,result+10);
    unsigned int seed=12345;float mindot=1.0f,maxerr=0.0f;
    for(int i=0;i<1000;i++){
        float3 d=Lighting_sunDirection(sun,0.99955f,&seed);
        mindot=fmin(mindot,dot(d,sun.sw));maxerr=fmax(maxerr,fabs(dot(d,d)-1.0f));
    }
    result[13]=mindot;result[14]=maxerr;
}

// Host-native tests of the actual material helpers, with no GPU or image atlas.
__kernel void glass_test(__global const float* input,__global float* result){
    float4 c=(float4)(input[0],input[1],input[2],input[3]);
    result[0]=Material_diffuseOpacity(c,false);
    result[1]=Material_diffuseOpacity(c,true);
    vstore3(Material_transmissionTint(c,false,1.0f),0,result+2);
    vstore3(Material_transmissionTint(c,true,1.0f),0,result+5);
    vstore3(Material_shadowTint(c),0,result+8);
    float3 p=(float3)(400.0f,20.0f,30.0f),n=(float3)(-1,0,0),d=(float3)(1,0,0);
    vstore3(Transmission_advance(p,d,n),0,result+11);
    vstore3(Transmission_advance(p,-d,n),0,result+14);
}
__kernel void glass_geometry(__global const int* tree,__global const int* blocks,__global const int* mats,__global float* result,read_only image2d_array_t atlas) {
    MaterialPalette mp=MaterialPalette_new(mats);
    BlockPalette bp=BlockPalette_new(blocks,blocks,blocks,&mp);
    Ray r;r.origin=(float3)(-1,0.5f,0.5f);r.direction=(float3)(1,0,0);r.material=0;r.flags=0;
    IntersectionRecord rec=IntersectionRecord_new();MaterialSample s;
    bool h=Octree_octreeIntersect(Octree_create(tree,2),atlas,bp,mp,256,r,&rec,&s);
    result[0]=h?1:0;result[1]=rec.distance;result[2]=s.color.w;
    if(!h)return;
    r.origin=Transmission_advance(fma(r.direction,(float3)(rec.distance),r.origin),r.direction,rec.normal);
    rec=IntersectionRecord_new();
    h=Octree_octreeIntersect(Octree_create(tree,2),atlas,bp,mp,256,r,&rec,&s);
    result[3]=h?1:0;result[4]=rec.distance;result[5]=s.color.w;result[6]=rec.material;
}
__kernel void cutout_test(__global const int* mats,__global float* result,read_only image2d_array_t atlas) {
    MaterialPalette p=MaterialPalette_new(mats);
    for(int i=0;i<10;i++) {
        Material m=Material_get(p,i*6);MaterialSample s;
        bool hit=Material_sample(m,atlas,(float2)(0.5f),&s);
        result[i*3]=hit?1:0;
        result[i*3+1]=hit?s.color.w:0;
        result[i*3+2]=Material_isCutout(m)?1:0;
    }
}
