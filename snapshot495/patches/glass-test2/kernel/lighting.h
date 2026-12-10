#ifndef CHUNKYCL_LIGHTING_TEST6_H
#define CHUNKYCL_LIGHTING_TEST6_H
#define BIOME_BASE (4119+128*128*3)
#define BIOME_DATA (BIOME_BASE+8)
float3 Biome_color(__global const float* settings, float3 pos, uint tintType) {
    if(tintType<1 || tintType>4 || settings[BIOME_BASE]<=0.0f) return (float3)(1);
    int x=clamp((int)floor(pos.x*128.0f/settings[BIOME_BASE]),0,127);
    int z=clamp((int)floor(pos.z*128.0f/settings[BIOME_BASE]),0,127);
    int i=BIOME_DATA+12*(z*128+x)+3*(tintType-1);
    return (float3)(settings[i],settings[i+1],settings[i+2]);
}
void Biome_apply(__global const float* settings,Ray ray,IntersectionRecord record,Material material,MaterialSample* sample) {
    // Position just inside the intersected surface, as in the CPU ray tint lookup.
    float3 p=fma(ray.direction,(float3)(record.distance+0.001f),ray.origin);
    sample->color.xyz*=Biome_color(settings,p,material.tint>>24);
}
float3 Lighting_offset(float3 pos,float3 normal) {
    float pad=fmax(0.001f,8.0f*FLT_EPSILON*fmax(fabs(pos.x),fmax(fabs(pos.y),fabs(pos.z))));
    return pos+normal*pad;
}
float3 Lighting_sunDirection(Sun sun,float radiusCos,Random random) {
    float z=1.0f-Random_nextFloat(random)*(1.0f-clamp(radiusCos,0.0f,1.0f));
    float a=2.0f*M_PI_F*Random_nextFloat(random),r=sqrt(fmax(0.0f,1.0f-z*z));
    return normalize(sun.sw*z+sun.su*(r*cos(a))+sun.sv*(r*sin(a)));
}
// Advance to the transmitted side, including a normal offset at grazing angles.
float3 Transmission_advance(float3 pos,float3 dir,float3 normal) {
    return Lighting_offset(pos,dot(dir,normal)<0.0f?-normal:normal);
}
// Clouds and opaque texels block the sun. Partial-alpha texels filter it.
float3 Lighting_visibility(Scene scene,Octree waterTree,image2d_array_t atlas,__global const float* settings,Ray shadow) {
    float3 attenuation=(float3)(1);
    for(int layer=0;layer<64;layer++) {
        IntersectionRecord sr=IntersectionRecord_new(); MaterialSample ss; Material sm;
        bool hit=closestIntersect(scene,atlas,shadow,&sr,&ss,&sm);
        if(hit && (ss.color.w>=0.99999f || sr.distance<=0.0f))return (float3)(0);
        float ct;float3 cn;
        if(Cloud_hit(settings,shadow,hit?sr.distance:HUGE_VALF,&ct,&cn))return (float3)(0);
        float entry;
        float wet=Water_trace(waterTree,shadow,hit?sr.distance:HUGE_VALF,&entry);
        attenuation*=exp(-wet/fmax(0.01f,settings[4113]));
        if(!hit)return attenuation;
        Biome_apply(settings,shadow,sr,sm,&ss);
        attenuation*=Material_shadowTint(ss.color);
        if(fmax(attenuation.x,fmax(attenuation.y,attenuation.z))<1e-5f)return (float3)(0);
        shadow.origin=Transmission_advance(fma(shadow.direction,(float3)(sr.distance),shadow.origin),shadow.direction,sr.normal);
    }
    return (float3)(0);
}
float3 Lighting_direct(Scene scene,Octree waterTree,image2d_array_t atlas,__global const float* settings,Sun sun,float3 pos,float3 normal,Random random) {
    if(settings[BIOME_BASE+6]>0.5f)return (float3)(0);
    Ray shadow;shadow.origin=Lighting_offset(pos,normal);shadow.direction=Lighting_sunDirection(sun,settings[BIOME_BASE+4],random);shadow.flags=0;shadow.material=0;
    float c=fmax(0.0f,dot(normal,shadow.direction));
    if(c<=0.0f||shadow.direction.y<=0.0f)return (float3)(0);
    return (float3)(settings[BIOME_BASE+1],settings[BIOME_BASE+2],settings[BIOME_BASE+3])*c*Lighting_visibility(scene,waterTree,atlas,settings,shadow);
}
// Preview remains cheap: diffuse cloud shading from sky ambient and sun-facing side,
// and an explicit cloud occlusion query for the surface's direct sun component.
float Lighting_previewShade(__global const float* settings,Sun sun,float3 pos,float3 normal) {
    float c=fmax(0.0f,dot(normal,sun.sw));
    Ray r;r.origin=Lighting_offset(pos,normal);r.direction=sun.sw;r.flags=0;r.material=0;
    float ct;float3 cn;
    if(sun.sw.y<=0.0f||settings[BIOME_BASE+6]>0.5f||Cloud_hit(settings,r,HUGE_VALF,&ct,&cn))c=0.0f;
    return 0.3f+0.7f*c;
}
float3 Lighting_previewCloud(image2d_t skyTexture,__global const float* settings,Sun sun,float3 pos,float3 normal) {
    Ray r;r.origin=pos;r.direction=normalize(normal+(float3)(0.0f,0.01f,0.0f));r.flags=0;r.material=0;
    MaterialSample ss;Sky_intersect(skyTexture,*settings,r,&ss);
    float shade=Lighting_previewShade(settings,sun,pos,normal);
    return clamp(ss.color.xyz*0.5f+(float3)(shade*0.65f),0.0f,1.0f);
}
#endif
