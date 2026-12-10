#include "../opencl.h"
#include "octree.h"
#include "rt.h"
#include "block.h"
#include "material.h"
#include "kernel.h"
#include "camera.h"
#include "bvh.h"
#include "sky.h"
#include "water.h"
#include "cloud.h"

Ray ray_to_camera(
        const __global int* projectorType,
        const __global float* cameraSettings,
        const __global int* width,
        const __global int* height,
        int gid,
        Random random
) {
    Ray ray;
    if (*projectorType != -1) {
        float3 cameraPos = vload3(0, cameraSettings);
        float3 m1s = vload3(1, cameraSettings);
        float3 m2s = vload3(2, cameraSettings);
        float3 m3s = vload3(3, cameraSettings);

        float halfWidth = (*width) / (2.0 * (*height));
        float invHeight = 1.0 / (*height);
        float x = -halfWidth + ((gid % (*width)) + Random_nextFloat(random)) * invHeight;
        float y = -0.5 + ((gid / (*width)) + Random_nextFloat(random)) * invHeight;

        switch (*projectorType) {
            case 0:
                ray = Camera_pinHole(x, y, random, cameraSettings + 12);
                break;
        }

        ray.direction = normalize((float3) (
                dot(m1s, ray.direction),
                        dot(m2s, ray.direction),
                        dot(m3s, ray.direction)
        ));
        ray.origin = (float3) (
                dot(m1s, ray.origin),
                        dot(m2s, ray.origin),
                        dot(m3s, ray.origin)
        );

        ray.origin += cameraPos;
    } else {
        ray = Camera_preGenerated(cameraSettings, gid);
    }
    return ray;
}

// Mixture of the existing cosine-weighted diffuse sampler and a uniform sun cone.
// The old Sun_intersect uses a square angular footprint (+/- 0.12 rad on each axis).
// A 0.18-radian cone covers that footprint, including its corners.
// Weight by the actual mixture PDF to avoid adding a second sun contribution.
float3 sampleDiffuseSun(Sun sun, float3 normal, float3 cosineDirection, Random random, float* weight) {
    *weight = 1.0f;
    if (!(sun.flags & 1) || sun.luminosity <= 0.0f || dot(normal,sun.sw) <= -sin(0.18f))
        return cosineDirection;
    const float coneCos = 0.9838436928f; // cos(0.18)
    const float conePdf = 1.0f/(2.0f*M_PI_F*(1.0f-coneCos));
    const float mixProb = 0.35f;
    float3 d = normalize(cosineDirection);
    if (Random_nextFloat(random) < mixProb) {
        float z = 1.0f-Random_nextFloat(random)*(1.0f-coneCos);
        float a = 2.0f*M_PI_F*Random_nextFloat(random);
        float r = sqrt(fmax(0.0f,1.0f-z*z));
        d = normalize(sun.sw*z + sun.su*(r*cos(a)) + sun.sv*(r*sin(a)));
    }
    float cosPdf = fmax(0.0f,dot(normal,d))*M_1_PI_F;
    float pdf = (1.0f-mixProb)*cosPdf + (dot(d,sun.sw)>=coneCos ? mixProb*conePdf : 0.0f);
    *weight = pdf>0.0f ? cosPdf/pdf : 0.0f;
    return d;
}

__kernel void render(
    __global const int* projectorType,
    __global const float* cameraSettings,

    __global const int* octreeDepth,
    __global const int* octreeData,

    __global const int* bPalette,
    __global const int* quadModels,
    __global const int* aabbModels,

    __global const int* worldBvhData,
    __global const int* actorBvhData,
    __global const int* bvhTrigs,

    image2d_array_t textureAtlas,
    __global const int* matPalette,

    image2d_t skyTexture,
    __global const float* skyIntensity,
    __global const int* sunData,

    __global const int* randomSeed,
    __global const int* bufferSpp,
    __global const int* width,
    __global const int* height,
    __global const int* rayDepth,
    __global float* res

) {
    int gid = get_global_id(0);

    Scene scene;
    scene.materialPalette = MaterialPalette_new(matPalette);
    scene.octree = Octree_create(octreeData + 7, *octreeDepth);
    Octree waterTree = Octree_create(octreeData + octreeData[0], octreeData[1]);
    float waterOpacity = as_float(octreeData[2]);
    float waterVisibility = as_float(octreeData[3]);
    float3 waterColor = (float3)(as_float(octreeData[4]), as_float(octreeData[5]), as_float(octreeData[6]));
    scene.worldBvh = Bvh_new(worldBvhData, bvhTrigs, &scene.materialPalette);
    scene.actorBvh = Bvh_new(actorBvhData, bvhTrigs, &scene.materialPalette);
    scene.blockPalette = BlockPalette_new(bPalette, quadModels, aabbModels, &scene.materialPalette);
    scene.drawDepth = 256;

    Sun sun = Sun_new(sunData);
    sun.apparentRadiance = vload3(2,skyIntensity);

    unsigned int randomState = *randomSeed + gid;
    Random random = &randomState;
    Random_nextState(random);
    Ray ray = ray_to_camera(projectorType, cameraSettings, width, height, gid, random);

    ray.material = 0;
    ray.flags = 0;

    float3 color = (float3) (0.0);
    float3 throughput = (float3) (1.0);

    for (int depth = 0; depth < *rayDepth; depth++) {
        IntersectionRecord record = IntersectionRecord_new();
        MaterialSample sample;
        Material material;

        bool hit = closestIntersect(scene, textureAtlas, ray, &record, &sample, &material);
        float cloudT; float3 cloudNormal;
        bool cloudHit=Cloud_hit(skyIntensity,ray,hit?record.distance:HUGE_VALF,&cloudT,&cloudNormal);
        float topEntry;
        float wetLength = Water_trace(waterTree, ray, cloudHit?cloudT:(hit ? record.distance : HUGE_VALF), &topEntry);
        float3 waterNormal=(float3)(0,1,0);
        if(wetLength>0.0f && isfinite(topEntry)) waterNormal=Water_normal(fma(ray.direction,(float3)(topEntry),ray.origin),skyIntensity);
        bool surface = wetLength > 0.0f && isfinite(topEntry);
        float fresnel = surface ? Water_fresnel(-dot(ray.direction,waterNormal)) : 0.0f;
        // Oversample primary reflection paths and compensate both branches.
        // This improves sampling of bright glints when Fresnel probability is small.
        float reflectProbability = depth==0 && surface ? fresnel+0.15f*(1.0f-fresnel) : fresnel;
        bool reflectWater=surface && Random_nextFloat(random)<reflectProbability;
        if(surface) throughput *= reflectWater ? fresnel/fmax(reflectProbability,1e-8f) : (1.0f-fresnel)/fmax(1.0f-reflectProbability,1e-8f);
        if (reflectWater) {
            // Trace an actual reflected ray from the flat surface. Do not also
            // transmit the same sample; the probability correction above supplies the weight.
            float3 pos = fma(ray.direction,(float3)(topEntry),ray.origin);
            float pad = fmax(OFFSET,8.0f*FLT_EPSILON*fmax((float)(1<<waterTree.depth),fabs(topEntry)));
            pos.y += pad;
            ray.origin = pos;
            ray.direction = Water_reflect(ray.direction,waterNormal);
            continue;
        }
        if (wetLength > 0.0f) {
            float transmit = Water_transmission(wetLength, waterOpacity, waterVisibility);
            Ray upRay = ray;
            upRay.direction = (float3)(0.0f, 1.0f, 0.0f);
            MaterialSample ambient;
            Sky_intersect(skyTexture, *skyIntensity, upRay, &ambient);
            float light = clamp(dot(ambient.color.xyz,(float3)(0.2126f,0.7152f,0.0722f)),0.0f,1.0f);
            color += throughput * waterColor * (1.0f-transmit) * light;
            throughput *= transmit;
        }
        if (cloudHit) { color += throughput*Cloud_color(sun,cloudNormal); break; }
        if (hit) {
            MaterialPdfSample pdfSample = Material_samplePdf(material, record, sample, ray, random);
            throughput *= pdfSample.spectrum;
            color += pdfSample.spectrum * sample.emittance * 13.0f * throughput;

            ray.origin = ray.origin + ray.direction * (record.distance - OFFSET);
            ray.direction = pdfSample.direction;
            if (!pdfSample.specular) {
                float weight;
                ray.direction = sampleDiffuseSun(sun,record.normal,ray.direction,random,&weight);
                throughput *= weight;
                if (weight <= 0.0f) break;
                ray.flags |= RAY_INDIRECT;
            }
            ray.origin += ray.direction * OFFSET;
        } else {
            intersectSky(skyTexture, *skyIntensity, sun, textureAtlas, ray, &sample);
            throughput *= sample.color.xyz;
            color += sample.emittance * throughput;
            break;
        }
    }

    int spp = *bufferSpp;
    float3 bufferColor = vload3(gid, res);
    bufferColor = (bufferColor * spp + color) / (spp + 1);
    vstore3(bufferColor, gid, res);
}

__kernel void preview(
    __global const int* projectorType,
    __global const float* cameraSettings,

    __global const int* octreeDepth,
    __global const int* octreeData,

    __global const int* bPalette,
    __global const int* quadModels,
    __global const int* aabbModels,

    __global const int* worldBvhData,
    __global const int* actorBvhData,
    __global const int* bvhTrigs,

    image2d_array_t textureAtlas,
    __global const int* matPalette,

    image2d_t skyTexture,
    __global const float* skyIntensity,
    __global const int* sunData,

    __global const int* width,
    __global const int* height,
    __global int* res
) {
    int gid = get_global_id(0);
    int px = gid % *width;
    int py = gid / *width;

    // Crosshairs?
    if ((px == *width / 2 && (py >= *height / 2 - 5 && py <= *height / 2 + 5)) ||
        (py == *height / 2 && (px >= *width / 2 - 5 && px <= *width / 2 + 5))) {
        res[gid] = 0xFFFFFFFF;
        return;
    }

    Scene scene;
    scene.materialPalette = MaterialPalette_new(matPalette);
    scene.octree = Octree_create(octreeData + 7, *octreeDepth);
    Octree waterTree = Octree_create(octreeData + octreeData[0], octreeData[1]);
    float waterOpacity = as_float(octreeData[2]);
    float waterVisibility = as_float(octreeData[3]);
    float3 waterColor = (float3)(as_float(octreeData[4]), as_float(octreeData[5]), as_float(octreeData[6]));
    scene.worldBvh = Bvh_new(worldBvhData, bvhTrigs, &scene.materialPalette);
    scene.actorBvh = Bvh_new(actorBvhData, bvhTrigs, &scene.materialPalette);
    scene.blockPalette = BlockPalette_new(bPalette, quadModels, aabbModels, &scene.materialPalette);
    scene.drawDepth = 256;

    Sun sun = Sun_new(sunData);
    sun.apparentRadiance = vload3(2,skyIntensity);

    unsigned int randomState = 0;
    Random random = &randomState;
    Random_nextState(random);

    Ray ray = ray_to_camera(projectorType, cameraSettings, width, height, gid, random);

    IntersectionRecord record = IntersectionRecord_new();
    MaterialSample sample;
    Material material;

    ray.material = 0;
    ray.flags = RAY_PREVIEW;

    float3 color;
    bool hit = closestIntersect(scene, textureAtlas, ray, &record, &sample, &material);
    float cloudT; float3 cloudNormal;
    bool cloudHit=Cloud_hit(skyIntensity,ray,hit?record.distance:HUGE_VALF,&cloudT,&cloudNormal);
    if(cloudHit) color=Cloud_color(sun,cloudNormal);
    else if (hit) {
        float shading = dot(record.normal, (float3) (0.25, 0.866, 0.433));
        shading = fmax(0.3f, shading);
        color = sample.color.xyz * shading;
    } else {
        intersectSky(skyTexture, *skyIntensity, sun, textureAtlas, ray, &sample);
        color = sample.color.xyz;
    }

    float topEntry;
    float wetLength = Water_trace(waterTree, ray, cloudHit?cloudT:(hit ? record.distance : HUGE_VALF), &topEntry);
    if (wetLength > 0.0f) {
        float transmit = Water_transmission(wetLength, waterOpacity, waterVisibility);
        color = mix(waterColor, color, transmit);
        if (isfinite(topEntry)) {
            Ray reflected = ray;
            reflected.origin=fma(ray.direction,(float3)(topEntry),ray.origin);
            reflected.origin.y+=fmax(OFFSET,8.0f*FLT_EPSILON*(float)(1<<waterTree.depth));
            float3 n=Water_normal(reflected.origin,skyIntensity);
            reflected.direction=Water_reflect(ray.direction,n);
            IntersectionRecord rr=IntersectionRecord_new(); MaterialSample rs; Material rm;
            bool rh=closestIntersect(scene,textureAtlas,reflected,&rr,&rs,&rm);
            float ct; float3 cn;
            float3 rc;
            if(Cloud_hit(skyIntensity,reflected,rh?rr.distance:HUGE_VALF,&ct,&cn)) rc=Cloud_color(sun,cn);
            else if(rh) rc=rs.color.xyz*fmax(0.3f,dot(rr.normal,(float3)(0.25f,0.866f,0.433f)));
            else { intersectSky(skyTexture,*skyIntensity,sun,textureAtlas,reflected,&rs); rc=rs.color.xyz; }
            color=mix(color,rc,Water_fresnel(-dot(ray.direction,n)));
        }
    }
    color = sqrt(color);
    int3 rgb = intFloorFloat3(clamp(color * 255.0f, 0.0f, 255.0f));
    res[gid] = 0xFF000000 | (rgb.x << 16) | (rgb.y << 8) | rgb.z;
}
