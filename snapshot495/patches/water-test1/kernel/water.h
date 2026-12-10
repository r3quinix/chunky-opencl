#ifndef CHUNKYCL_WATER_TEST_H
#define CHUNKYCL_WATER_TEST_H
#include "octree.h"

// Occupancy-only water octree. All water blocks are full voxels in this first test.
// Use the same local coordinates, slab clipping and robust leaf stepping as Test 2.
float Water_length(Octree tree, Ray ray, float maxT) {
    if (tree.treeData[0] == 0 || maxT <= 0.0f) return 0.0f;
    int depth = tree.depth;
    float size = (float)(1 << depth);
    float nearT = 0.0f, farT = maxT;
    if (!Octree_axisInterval(ray.origin.x,ray.direction.x,size,&nearT,&farT) ||
        !Octree_axisInterval(ray.origin.y,ray.direction.y,size,&nearT,&farT) ||
        !Octree_axisInterval(ray.origin.z,ray.direction.z,size,&nearT,&farT)) return 0.0f;
    float t = nearT, length = 0.0f;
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
        if(data==-1) length+=fmax(0.0f,end-t);
        if(end>=farT) break;
        t=fmax(exitT,nextafter(probe,HUGE_VALF));
    }
    return length;
}

// A deliberately approximate, straight-ray transmission + water-colour blend.
// No actual surface reflection/refraction, water levels, waves, or biome tint yet.
float Water_transmission(float length, float opacity, float visibility) {
    if(length<=0.0f) return 1.0f;
    // Fade the opacity contribution in over the first block, avoiding hard edges
    // on rays grazing a water voxel or hitting submerged geometry very close by.
    return (1.0f-opacity*clamp(length,0.0f,1.0f))*exp(-length/fmax(visibility,0.01f));
}
#endif
