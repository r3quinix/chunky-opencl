// This includes stuff regarding materials

#ifndef CHUNKYCLPLUGIN_MATERIAL_H
#define CHUNKYCLPLUGIN_MATERIAL_H

#include "../opencl.h"
#include "rt.h"
#include "textureAtlas.h"
#include "utils.h"
#include "constants.h"
#include "random.h"

typedef struct {
    __global const int* palette;
} MaterialPalette;

MaterialPalette MaterialPalette_new(__global const int* palette) {
    MaterialPalette p;
    p.palette = palette;
    return p;
}

typedef struct {
    unsigned int flags;
    unsigned int tint;
    unsigned int textureSize;
    unsigned int color;
    unsigned int normal_emittance;
    unsigned int specular_metalness_roughness;
} Material;

Material Material_get(MaterialPalette self, int material) {
    Material m;
    m.flags = self.palette[material + 0];
    m.tint = self.palette[material + 1];
    m.textureSize = self.palette[material + 2];
    m.color = self.palette[material + 3];
    m.normal_emittance = self.palette[material + 4];
    m.specular_metalness_roughness = self.palette[material + 5];
    return m;
}

typedef struct {
    float4 color;
    float emittance;
    float specular;
    float metalness;
    float roughness;
} MaterialSample;

// Cutout coverage remains binary, as in the pre-glass renderer.
// Explicit exporter flag handles untinted leaves; biome tint codes cover vegetation models.
bool Material_isCutout(Material self) {
    uint t=self.tint >> 24;
    return (self.flags & 8u) != 0u || (t >= 1u && t <= 4u);
}

bool Material_sample(Material self, image2d_array_t atlas, float2 uv, MaterialSample* sample) {
    // Color
    float4 color;
    if (self.flags & 0b100)
        color = Atlas_read_uv(uv.x, uv.y, self.color, self.textureSize, atlas);
    else
        { color = colorFromArgb(self.color); color.w = ((self.color >> 24) & 255u) / 255.0f; }
    
    if (self.tint == 0xFE000000) {
        // Light block
        sample->color.xyz = 0.5;
        sample->color.w = 1.0;
    } else if (color.w > EPS) {
        sample->color = color;
        if (Material_isCutout(self)) sample->color.w = 1.0f;
    } else {
        return false;
    }

    // Tint
    switch (self.tint >> 24) {
        case 0xFF:
            sample->color.xyz *= colorFromArgb(self.tint).xyz;
            break;
        // Biome-dependent tints are applied after the nearest intersection is chosen.
    }

    // (Normal) emittance
    if (self.flags & 0b010)
        sample->emittance = Atlas_read_uv(uv.x, uv.y, self.normal_emittance, self.textureSize, atlas).w;
    else
        sample->emittance = (self.normal_emittance & 0xFF) / 255.0;

    // specular, metalness, roughness
    if (self.flags & 0b001) {
        float3 smr = Atlas_read_uv(uv.x, uv.y, self.specular_metalness_roughness, self.textureSize, atlas).xyz;
        sample->specular = smr.x;
        sample->metalness = smr.y;
        sample->roughness = smr.z;
    } else {
        sample->specular = (self.specular_metalness_roughness & 0xFF) / 255.0;
        sample->metalness = ((self.specular_metalness_roughness >> 8) & 0xFF) / 255.0;
        sample->roughness = ((self.specular_metalness_roughness >> 16) & 0xFF) / 255.0;
    }
    
    return true;
}

float3 _Material_diffuseReflection(IntersectionRecord record, Random random) {
    float x1 = Random_nextFloat(random);
    float x2 = Random_nextFloat(random);
    float r = sqrt(x1);
    float theta = 2 * M_PI_F * x2;

    float tx = r * cos(theta);
    float ty = r * sin(theta);
    float tz = sqrt(1 - x1);

    // Transform from tangent space to world space
    float xx, xy, xz;
    float ux, uy, uz;
    float vx, vy, vz;

    if (fabs(record.normal.x) > 0.1) {
        xx = 0;
        xy = 1;
    } else {
        xx = 1;
        xy = 0;
    }
    xz = 0;

    ux = xy * record.normal.z - xz * record.normal.y;
    uy = xz * record.normal.x - xx * record.normal.z;
    uz = xx * record.normal.y - xy * record.normal.x;

    r = 1 / sqrt(ux*ux + uy*uy + uz*uz);

    ux *= r;
    uy *= r;
    uz *= r;

    vx = uy * record.normal.z - uz * record.normal.y;
    vy = uz * record.normal.x - ux * record.normal.z;
    vz = ux * record.normal.y - uy * record.normal.x;

    return (float3) (
        ux * tx + vx * ty + record.normal.x * tz,
        uy * tx + vy * ty + record.normal.y * tz,
        uz * tx + vz * ty + record.normal.z * tz
    );
}

float3 _Material_specularReflection(IntersectionRecord record, MaterialSample sample, Ray ray, Random random) {
    float3 direction = ray.direction + (record.normal * (-2 * dot(ray.direction, record.normal)));

    if (sample.roughness > 0) {
        float3 diffuseDirection = _Material_diffuseReflection(record, random);
        diffuseDirection *= sample.roughness;
        direction = diffuseDirection + direction * (1 - sample.roughness);
    }

    if (signbit(dot(record.normal, direction)) == signbit(dot(record.normal, ray.direction))) {
        float factor = copysign(dot(record.normal, ray.direction), -EPS - dot(record.normal, direction));
        direction += factor * record.normal;
    }

    return normalize(direction);
}

// Use the texture alpha as a surface opacity, not merely a cutout test.
float Material_diffuseOpacity(float4 c, bool fancy) {
    float a=clamp(c.w,0.0f,1.0f);
    if(a>=0.99999f || !fancy) return a;
    return 1.0f-pow(1.0f-a,clamp(fmax(c.x,fmax(c.y,c.z)),0.0f,1.0f));
}
float3 Material_transmissionTint(float4 c, bool fancy, float cap) {
    float a=clamp(c.w,0.0f,1.0f);
    if(!fancy)return (1.0f-a)+a*c.xyz;
    float diffuse=Material_diffuseOpacity(c,true);
    float effective=clamp(1.0f-(1.0f-a)/fmax(1.0f-diffuse,5e-8f),0.0f,1.0f);
    float mean=(c.x+c.y+c.z)/3.0f;
    float3 tint=mean>1e-8f?c.xyz*((1.0f-effective)/mean):(float3)(1.0f-effective);
    return fmin(fmax(tint,(float3)(0)),(float3)(fmax(0.0f,cap)));
}
float3 Material_shadowTint(float4 c) {
    float a=clamp(c.w,0.0f,1.0f);
    return (1.0f-a)*((1.0f-a)+a*c.xyz);
}
#define TRANSLUCENCY_BASE (4119+128*128*3+8+128*128*12)
typedef struct {
    float3 direction;
    float3 spectrum;
    bool specular;
    bool transmitted;
} MaterialPdfSample;

MaterialPdfSample Material_samplePdf(Material self, IntersectionRecord record, MaterialSample sample, Ray ray, Random random, bool fancy, float cap) {
    MaterialPdfSample out;
    out.transmitted=false;

    if (sample.metalness > 0 && sample.metalness > Random_nextFloat(random)) {
        // Metal reflection
        out.direction = _Material_specularReflection(record, sample, ray, random);
        out.spectrum = sample.color.xyz;
        out.specular = true;
        return out;
    } else if (sample.specular > 0 && sample.specular > Random_nextFloat(random)) {
        // Specular reflection
        out.direction = _Material_specularReflection(record, sample, ray, random);
        out.spectrum = 1;
        out.specular = true;
        return out;
    } else if(sample.color.w < 0.99999f && Random_nextFloat(random)>=Material_diffuseOpacity(sample.color,fancy)) {
        out.direction=ray.direction;
        out.spectrum=Material_transmissionTint(sample.color,fancy,cap);
        out.specular=true; out.transmitted=true;
        return out;
    } else {
        // Diffuse reflection
        out.direction = _Material_diffuseReflection(record, random);
        out.spectrum = sample.color.xyz;
        out.specular = false;
        return out;
    }
}

#endif
