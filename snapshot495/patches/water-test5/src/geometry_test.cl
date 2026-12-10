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
