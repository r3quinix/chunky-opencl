#ifndef CHUNKYCL_WATER_TEST_H
#define CHUNKYCL_WATER_TEST_H
#include "octree.h"
#include "simplex.h"

// Occupancy-only water octree. All water blocks are full voxels in this first test.
// Use the same local coordinates, slab clipping and robust leaf stepping as Test 2.
// Track the first entry through a horizontal water surface as well as total wet length.
float Water_traceDetailed(Octree tree, Ray ray, float maxT, float* topEntry, float3* wetPos, float3* surfacePosOut) {
    *wetPos=ray.origin; *surfacePosOut=ray.origin;
    *topEntry = HUGE_VALF;
    bool seenWater = false;
    if (tree.treeData[0] == 0 || maxT <= 0.0f) return 0.0f;
    int depth = tree.depth;
    float size = (float)(1 << depth);
    float nearT = 0.0f, farT = maxT;
    if (!Octree_axisInterval(ray.origin.x,ray.direction.x,size,&nearT,&farT) ||
        !Octree_axisInterval(ray.origin.y,ray.direction.y,size,&nearT,&farT) ||
        !Octree_axisInterval(ray.origin.z,ray.direction.z,size,&nearT,&farT)) return 0.0f;
    float baseT=nearT;
    ray.origin=fma(ray.direction,(float3)(baseT),ray.origin);
    farT-=baseT;
    float t = 0.0f, length = 0.0f;
    int limit = 3 * min(1 << depth,8192) + 3;
    for (int i=0; i<limit && t<farT; ++i) {
        float pad = fmax(OFFSET,8.0f*FLT_EPSILON*fmax(size,fabs(t)));
        float probe = fmin(t+pad,t+(farT-t)*0.5f);
        int3 bp = intFloorFloat3(fma(ray.direction,(float3)(probe),ray.origin));
        int3 lv = bp >> depth;
        if (lv.x!=0 || lv.y!=0 || lv.z!=0) break;
        int level=depth, data=tree.treeData[0];
        while(data>0) {
            --level;
            lv=1 & (bp >> level);
            data=tree.treeData[data+((lv.x<<2)|(lv.y<<1)|lv.z)];
        }
        lv=bp >> level;
        float3 lo=convert_float3(lv << level), hi=convert_float3((lv+1)<<level);
        float exitT=fmin(Octree_axisExit(ray.origin.x,ray.direction.x,lo.x,hi.x),
                         fmin(Octree_axisExit(ray.origin.y,ray.direction.y,lo.y,hi.y),
                              Octree_axisExit(ray.origin.z,ray.direction.z,lo.z,hi.z)));
        float end=fmin(farT,exitT);
        if(data==-1 && end>t) {
            if (!seenWater) {
                seenWater = true;
                *wetPos=fma(ray.direction,(float3)(probe),ray.origin);
                // Compare the exact top-plane entry distance, not the offset probe.
                if (ray.direction.y < -1.0e-6f) {
                    float topT = (hi.y-ray.origin.y)/ray.direction.y;
                    float tol = 16.0f*FLT_EPSILON*fmax(size,fabs(t));
                    if (topT >= -tol && fabs(topT-t) <= tol && topT < farT) {
                        // The first wet leaf can be merged. Require air immediately above
                        // the actual horizontal face so interior leaf edges do not reflect.
                        float3 surfacePos=fma(ray.direction,(float3)(topT),ray.origin);
                        // Use the voxel just inside the wet leaf, not a rounded edge point.
                        if (Octree_get(&tree,bp.x,(int)hi.y,bp.z)==0) {
                            *topEntry = baseT+fmax(0.0f,topT);
                            surfacePos.y=hi.y;
                            *surfacePosOut=surfacePos;
                        }
                    }
                }
            }
            length += end-t;
        }
        if(end>=farT) break;
        t=fmax(exitT,nextafter(probe,HUGE_VALF));
    }
    return length;
}

float Water_trace(Octree tree, Ray ray, float maxT, float* topEntry) {
    float3 wet,surface; return Water_traceDetailed(tree,ray,maxT,topEntry,&wet,&surface);
}

// Water-air Fresnel approximation (IOR 1.333). Flat, full-block surface.
float Water_fresnel(float cosTheta) {
    float x = 1.0f-clamp(cosTheta,0.0f,1.0f);
    return 0.02037f + 0.97963f*x*x*x*x*x;
}

// CPU material's explicit specular branch plus remaining Fresnel reflection.
// This is a CPU-inspired approximation: CPU also branches on opacity and refraction.
float Water_reflectance(float cosTheta,float specular) {
    float s=clamp(specular,0.0f,1.0f);
    return s+(1.0f-s)*Water_fresnel(cosTheta);
}
float3 Water_color(float3 pos,__global const float* settings) {
    if(settings[4118]<=0.0f) return (float3)(settings[4114],settings[4115],settings[4116]);
    // A horizontal top-water atlas; clamped nearest sample avoids interpolating dry columns.
    int x=clamp((int)floor(pos.x*128.0f/settings[4118]),0,127);
    int z=clamp((int)floor(pos.z*128.0f/settings[4118]),0,127);
    int i=4119+3*(z*128+x);
    return (float3)(settings[i],settings[i+1],settings[i+2]);
}

// A deliberately approximate, straight-ray transmission + water-colour blend.
// Refraction, water levels and biome tint are not implemented.
float Water_transmission(float length, float opacity, float visibility) {
    if(length<=0.0f) return 1.0f;
    // Fade the opacity contribution in over the first block, avoiding hard edges
    // on rays grazing a water voxel or hitting submerged geometry very close by.
    return (1.0f-opacity*clamp(length,0.0f,1.0f))*exp(-length/fmax(visibility,0.01f));
}
// Match Chunky SimplexWaterShader's analytic slopes in scene-local coordinates.
float3 Water_normal(float3 pos, __global const float* settings) {
    float2 slope=(float2)(0.0f);
    float f=settings[9], a=settings[10];
    for(int i=0;i<(int)settings[11];i++) {
        float dx,dy,dz;
        simplexDerivative(pos.x*f,pos.z*f,settings[12],&dx,&dy,&dz);
        slope+=a*(float2)(dx,dy);
        f*=2.0f; a*=0.5f;
    }
    return normalize((float3)(slope.x,1.0f,slope.y));
}
float3 Water_reflect(float3 direction,float3 normal) {
    float3 reflected=direction-2.0f*dot(direction,normal)*normal;
    if(reflected.y<=0.0f || dot(direction,normal)>=0.0f) reflected=(float3)(direction.x,-direction.y,direction.z);
    return normalize(reflected);
}
#endif
