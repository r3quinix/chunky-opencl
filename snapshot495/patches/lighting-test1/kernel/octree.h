#ifndef CHUNKYCLPLUGIN_OCTREE_H
#define CHUNKYCLPLUGIN_OCTREE_H

#include "../opencl.h"
#include "rt.h"
#include "constants.h"
#include "primitives.h"
#include "block.h"
#include "utils.h"

typedef struct {
    __global const int* treeData;
    AABB bounds;
    int depth;
} Octree;

Octree Octree_create(__global const int* treeData, int depth) {
    Octree octree;
    octree.treeData = treeData;
    octree.depth = depth;
    octree.bounds = AABB_new(0, 1<<depth, 0, 1<<depth, 0, 1<<depth);
    return octree;
}

int Octree_get(Octree* self, int x, int y, int z) {
    int3 bp = (int3) (x, y, z);

    // Check inbounds
    int3 lv = bp >> self->depth;
    if ((lv.x != 0) | (lv.y != 0) | (lv.z != 0))
        return 0;

    int level = self->depth;
    int data = self->treeData[0];
    while (data > 0) {
        level--;
        lv = 1 & (bp >> level);
        data = self->treeData[data + ((lv.x << 2) | (lv.y << 1) | lv.z)];
    }
    return -data;
}

// Snapshot 495 test 2: robust slab clipping and absolute-distance leaf marching.
// All bounds are in octree-local coordinates. Keep the original ray for model hits.
bool Octree_axisInterval(float o, float d, float size, float* nearT, float* farT) {
    if (fabs(d) < 1.0e-12f) {
        return o >= 0.0f && o < size;
    }
    float a = -o / d;
    float b = (size - o) / d;
    *nearT = fmax(*nearT, fmin(a, b));
    *farT = fmin(*farT, fmax(a, b));
    return *farT > *nearT;
}

float Octree_axisExit(float o, float d, float lo, float hi) {
    if (fabs(d) < 1.0e-12f) return HUGE_VALF;
    return ((d > 0.0f ? hi : lo) - o) / d;
}

bool Octree_octreeIntersect(Octree self, image2d_array_t atlas, BlockPalette palette, MaterialPalette materialPalette, int drawDepth, Ray ray, IntersectionRecord* record, MaterialSample* sample) {
    int depth = self.depth;
    float size = (float)(1 << depth);
    float nearT = 0.0f;
    float farT = HUGE_VALF;
    if (!Octree_axisInterval(ray.origin.x, ray.direction.x, size, &nearT, &farT) ||
        !Octree_axisInterval(ray.origin.y, ray.direction.y, size, &nearT, &farT) ||
        !Octree_axisInterval(ray.origin.z, ray.direction.z, size, &nearT, &farT)) return false;

    // More than 256 leaves can be crossed in a wide orthographic scene.
    // Bound worst-case work while allowing every voxel crossing for typical scenes.
    int limit = max(drawDepth, 3 * min(1 << depth, 8192) + 3);
    float distMarch = nearT;
    for (int i = 0; i < limit; ++i) {
        if (distMarch > record->distance || distMarch >= farT) return false;

        // The original 0.0001 offset can round away near a large octree boundary.
        // Scale the probe by float precision and use FMA to reduce cancellation.
        float pad = fmax(OFFSET, 8.0f * FLT_EPSILON * fmax(size, fabs(distMarch)));
        float probe = fmin(distMarch + pad, distMarch + (farT - distMarch) * 0.5f);
        float3 pos = fma(ray.direction, (float3)(probe), ray.origin);
        int3 bp = intFloorFloat3(pos);
        int3 lv = bp >> depth;
        if (lv.x != 0 || lv.y != 0 || lv.z != 0) return false;

        int level = depth;
        int data = self.treeData[0];
        while (data > 0) {
            level--;
            lv = 1 & (bp >> level);
            data = self.treeData[data + ((lv.x << 2) | (lv.y << 1) | lv.z)];
        }
        data = -data;
        lv = bp >> level;

        if (data != ray.material &&
            BlockPalette_intersectNormalizedBlock(palette, atlas, materialPalette, data, bp, ray, record, sample)) {
            return true;
        }

        // Calculate the next leaf boundary directly from the original ray,
        // instead of accumulating rounded differences at each step.
        float3 lo = convert_float3(lv << level);
        float3 hi = convert_float3((lv + 1) << level);
        float tx = Octree_axisExit(ray.origin.x, ray.direction.x, lo.x, hi.x);
        float ty = Octree_axisExit(ray.origin.y, ray.direction.y, lo.y, hi.y);
        float tz = Octree_axisExit(ray.origin.z, ray.direction.z, lo.z, hi.z);
        float exitT = fmin(tx, fmin(ty, tz));
        // Guarantee forward progress even when a boundary rounds to the same t.
        distMarch = fmax(exitT, nextafter(probe, HUGE_VALF));
    }
    return false;
}

#endif
