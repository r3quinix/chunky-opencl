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
#include "lighting.h"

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

// Orthographic camera rays describe lines, not a finite eye point. Preserve
// that line but ensure the start lies before the cloud slab, then move past
// empty space only as far as the first possible octree/cloud intersection.
Ray preparePrimaryRay(Ray ray, int octreeDepth, __global const float* settings) {
    ray.direction=normalize(ray.direction);
    if(settings[4109]<0.5f) return ray;
    if(settings[1]>0.5f && fabs(ray.direction.y)>1e-7f) {
        float h=ray.direction.y<0?settings[4]+5.0f:settings[4];
        float t=(h-ray.origin.y)/ray.direction.y;
        if(t<0.0f) ray.origin=fma(ray.direction,(float3)(t-0.25f),ray.origin);
    }
    // Keep the starting position if inside the octree; otherwise move to the
    // earlier of its entry and cloud entry, with a safety margin.
    float nearT=0.0f,farT=HUGE_VALF,size=(float)(1<<octreeDepth);
    bool enters=Octree_axisInterval(ray.origin.x,ray.direction.x,size,&nearT,&farT)&&
        Octree_axisInterval(ray.origin.y,ray.direction.y,size,&nearT,&farT)&&
        Octree_axisInterval(ray.origin.z,ray.direction.z,size,&nearT,&farT);
    if(!enters)return ray;
    if(settings[1]>0.5f) {
        float lo=settings[4],hi=lo+5.0f;
        if(ray.origin.y>=lo&&ray.origin.y<=hi)nearT=0.0f;
        else if(fabs(ray.direction.y)>1e-7f) {
            float t=( (ray.direction.y<0?hi:lo)-ray.origin.y)/ray.direction.y;
            if(t>=0.0f)nearT=fmin(nearT,t);
        }
    }
    ray.origin=fma(ray.direction,(float3)(fmax(0.0f,nearT-0.25f)),ray.origin);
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
    float waterOpacity = clamp(skyIntensity[4112],0.0f,1.0f);
    float waterVisibility = skyIntensity[4113];

    scene.worldBvh = Bvh_new(worldBvhData, bvhTrigs, &scene.materialPalette);
    scene.actorBvh = Bvh_new(actorBvhData, bvhTrigs, &scene.materialPalette);
    scene.blockPalette = BlockPalette_new(bPalette, quadModels, aabbModels, &scene.materialPalette);
    scene.drawDepth = 256;

    Sun sun = Sun_new(sunData);
    sun.apparentRadiance = vload3(2,skyIntensity);
    bool fastSun=skyIntensity[BIOME_BASE+5]>0.5f;
    bool nonLuminous=skyIntensity[BIOME_BASE+6]>0.5f;

    unsigned int randomState = *randomSeed + gid;
    Random random = &randomState;
    Random_nextState(random);
    Ray ray = preparePrimaryRay(ray_to_camera(projectorType, cameraSettings, width, height, gid, random), *octreeDepth, skyIntensity);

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
        float topEntry; float3 wetPos,surfacePos;
        float wetLength = Water_traceDetailed(waterTree, ray, cloudHit?cloudT:(hit ? record.distance : HUGE_VALF), &topEntry,&wetPos,&surfacePos);
        float3 waterNormal=(float3)(0,1,0);
        if(wetLength>0.0f && isfinite(topEntry)) waterNormal=Water_normal(surfacePos,skyIntensity);
        bool surface = wetLength > 0.0f && isfinite(topEntry);
        float fresnel = surface ? Water_reflectance(-dot(ray.direction,waterNormal),skyIntensity[4117]) : 0.0f;
        // Oversample primary reflection paths and compensate both branches.
        // This improves sampling of bright glints when Fresnel probability is small.
        float reflectProbability = depth==0 && surface ? fresnel+0.15f*(1.0f-fresnel) : fresnel;
        bool reflectWater=surface && Random_nextFloat(random)<reflectProbability;
        if(surface) throughput *= reflectWater ? fresnel/fmax(reflectProbability,1e-8f) : (1.0f-fresnel)/fmax(1.0f-reflectProbability,1e-8f);
        if (reflectWater) {
            // Trace an actual reflected ray from the flat surface. Do not also
            // transmit the same sample; the probability correction above supplies the weight.
            float3 pos = surfacePos;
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
            color += throughput * Water_color(wetPos,skyIntensity) * (1.0f-transmit) * light;
            throughput *= transmit;
        }
        if (cloudHit) {
            // CPU clouds are diffuse white surfaces, not emissive patches.
            float3 pos=fma(ray.direction,(float3)(cloudT),ray.origin);
            IntersectionRecord cr=IntersectionRecord_new(); cr.normal=cloudNormal;
            if(fastSun)color+=throughput*Lighting_direct(scene,waterTree,textureAtlas,skyIntensity,sun,pos,cloudNormal,random);
            ray.origin=Lighting_offset(pos,cloudNormal);
            ray.direction=_Material_diffuseReflection(cr,random);
            if(!fastSun&&!nonLuminous){float w;ray.direction=sampleDiffuseSun(sun,cloudNormal,ray.direction,random,&w);throughput*=w;if(w<=0.0f)break;}
            ray.flags|=RAY_INDIRECT;
            continue;
        }
        if (hit) {
            Biome_apply(skyIntensity,ray,record,material,&sample);
            MaterialPdfSample pdfSample = Material_samplePdf(material, record, sample, ray, random, skyIntensity[TRANSLUCENCY_BASE]>0.5f, skyIntensity[TRANSLUCENCY_BASE+1]);
            if(skyIntensity[4110]>0.5f && !pdfSample.specular)
                color += throughput * sample.color.xyz * sample.color.xyz * sample.emittance * skyIntensity[4111];
            throughput *= pdfSample.spectrum;
            float3 pos=fma(ray.direction,(float3)(record.distance),ray.origin);
            ray.direction = pdfSample.direction;
            if (!pdfSample.specular) {
                if(fastSun)color+=throughput*Lighting_direct(scene,waterTree,textureAtlas,skyIntensity,sun,pos,record.normal,random);
                else if(!nonLuminous){float weight;ray.direction=sampleDiffuseSun(sun,record.normal,ray.direction,random,&weight);throughput*=weight;if(weight<=0.0f)break;}
                ray.flags |= RAY_INDIRECT;
            }
            ray.origin=pdfSample.transmitted?Transmission_advance(pos,ray.direction,record.normal):Lighting_offset(pos,record.normal);
            if(!all(isfinite(throughput)))break;
        } else {
            Sky_intersect(skyTexture, depth==0?skyIntensity[BIOME_BASE+7]:*skyIntensity, ray, &sample);
            // FAST accounts for sun at the diffuse bounce; do not add a second
            // rare high-energy solar hit on those paths. Camera/specular glints remain.
            if(!(ray.flags&RAY_INDIRECT)||(!fastSun&&!nonLuminous))Sun_intersect(sun,textureAtlas,ray,&sample);
            throughput *= sample.color.xyz;
            color += sample.emittance * throughput;
            break;
        }
    }

    if(!all(isfinite(color)))color=(float3)(0);
    int spp = *bufferSpp;
    float3 bufferColor = vload3(gid, res);
    bufferColor = (bufferColor * spp + color) / (spp + 1);
    vstore3(bufferColor, gid, res);
}

// Preview uses the expected diffuse/transmitted mixture, not stochastic glass noise.
float3 Preview_traceLayers(Scene scene,image2d_array_t atlas,image2d_t skyTexture,__global const float* settings,Sun sun,Ray ray,float skyScale) {
    float3 accum=(float3)(0),through=(float3)(1);
    for(int layer=0;layer<64;layer++) {
        IntersectionRecord r=IntersectionRecord_new(); MaterialSample s; Material m;
        bool hit=closestIntersect(scene,atlas,ray,&r,&s,&m);
        float ct;float3 cn;
        if(Cloud_hit(settings,ray,hit?r.distance:HUGE_VALF,&ct,&cn))return accum+through*Lighting_previewCloud(skyTexture,settings,sun,fma(ray.direction,(float3)(ct),ray.origin),cn);
        if(!hit){intersectSky(skyTexture,skyScale,sun,atlas,ray,&s);return accum+through*s.color.xyz;}
        Biome_apply(settings,ray,r,m,&s);
        float3 pos=fma(ray.direction,(float3)(r.distance),ray.origin);
        float3 shade=s.color.xyz*Lighting_previewShade(settings,sun,pos,r.normal);
        if(s.color.w>=0.99999f||r.distance<=0.0f)return accum+through*shade;
        bool fancy=settings[TRANSLUCENCY_BASE]>0.5f;
        float a=Material_diffuseOpacity(s.color,fancy);
        accum+=through*shade*a;
        through*=(1.0f-a)*Material_transmissionTint(s.color,fancy,settings[TRANSLUCENCY_BASE+1]);
        if(fmax(through.x,fmax(through.y,through.z))<1e-5f)return accum;
        ray.origin=Transmission_advance(pos,ray.direction,r.normal);
    }
    return accum;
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
    float waterOpacity = clamp(skyIntensity[4112],0.0f,1.0f);
    float waterVisibility = skyIntensity[4113];

    scene.worldBvh = Bvh_new(worldBvhData, bvhTrigs, &scene.materialPalette);
    scene.actorBvh = Bvh_new(actorBvhData, bvhTrigs, &scene.materialPalette);
    scene.blockPalette = BlockPalette_new(bPalette, quadModels, aabbModels, &scene.materialPalette);
    scene.drawDepth = 256;

    Sun sun = Sun_new(sunData);
    sun.apparentRadiance = vload3(2,skyIntensity);

    unsigned int randomState = 0;
    Random random = &randomState;
    Random_nextState(random);

    Ray ray = preparePrimaryRay(ray_to_camera(projectorType, cameraSettings, width, height, gid, random), *octreeDepth, skyIntensity);

    IntersectionRecord record = IntersectionRecord_new();
    MaterialSample sample;
    Material material;

    ray.material = 0;
    ray.flags = RAY_PREVIEW;

    float3 color=(float3)(0), through=(float3)(1);
    for(int layer=0;layer<64;layer++) {
        record=IntersectionRecord_new();
        bool hit=closestIntersect(scene,textureAtlas,ray,&record,&sample,&material);
        float cloudT;float3 cloudNormal;
        bool cloudHit=Cloud_hit(skyIntensity,ray,hit?record.distance:HUGE_VALF,&cloudT,&cloudNormal);
        float topEntry;float3 wetPos,surfacePos;
        float wetLength=Water_traceDetailed(waterTree,ray,cloudHit?cloudT:(hit?record.distance:HUGE_VALF),&topEntry,&wetPos,&surfacePos);
        if(wetLength>0.0f) {
            float transmit=Water_transmission(wetLength,waterOpacity,waterVisibility);
            if(isfinite(topEntry)) {
                Ray reflected=ray;reflected.origin=surfacePos;
                reflected.origin.y+=fmax(OFFSET,8.0f*FLT_EPSILON*(float)(1<<waterTree.depth));
                float3 n=Water_normal(reflected.origin,skyIntensity);
                reflected.direction=Water_reflect(ray.direction,n);
                float r=Water_reflectance(-dot(ray.direction,n),skyIntensity[4117]);
                color+=through*r*Preview_traceLayers(scene,textureAtlas,skyTexture,skyIntensity,sun,reflected,*skyIntensity);
                through*=1.0f-r;
            }
            color+=through*Water_color(wetPos,skyIntensity)*(1.0f-transmit);
            through*=transmit;
        }
        if(cloudHit){color+=through*Lighting_previewCloud(skyTexture,skyIntensity,sun,fma(ray.direction,(float3)(cloudT),ray.origin),cloudNormal);break;}
        if(!hit){intersectSky(skyTexture,skyIntensity[BIOME_BASE+7],sun,textureAtlas,ray,&sample);color+=through*sample.color.xyz;break;}
        Biome_apply(skyIntensity,ray,record,material,&sample);
        float3 pos=fma(ray.direction,(float3)(record.distance),ray.origin);
        float3 shade=sample.color.xyz*Lighting_previewShade(skyIntensity,sun,pos,record.normal);
        if(sample.color.w>=0.99999f||record.distance<=0.0f){color+=through*shade;break;}
        bool fancy=skyIntensity[TRANSLUCENCY_BASE]>0.5f;
        float a=Material_diffuseOpacity(sample.color,fancy);
        color+=through*shade*a;
        through*=(1.0f-a)*Material_transmissionTint(sample.color,fancy,skyIntensity[TRANSLUCENCY_BASE+1]);
        if(fmax(through.x,fmax(through.y,through.z))<1e-5f)break;
        ray.origin=Transmission_advance(pos,ray.direction,record.normal);
    }
    color = sqrt(color);
    int3 rgb = intFloorFloat3(clamp(color * 255.0f, 0.0f, 255.0f));
    res[gid] = 0xFF000000 | (rgb.x << 16) | (rgb.y << 8) | rgb.z;
}
