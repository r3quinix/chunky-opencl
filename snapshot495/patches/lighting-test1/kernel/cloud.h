#ifndef CHUNKYCL_CLOUD_TEST_H
#define CHUNKYCL_CLOUD_TEST_H
// Sky extras buffer: header + 4096 exact 16-bit mask words stored as floats.
bool Cloud_cell(__global const float* data, int x, int z) {
    int i=(z&255)*256+(x&255);
    return (((uint)data[13+(i>>4)]) & (1u<<(i&15))) != 0;
}
// Intersect the five-block-thick Minecraft cloud slab with a bounded 2-D DDA.
// Returns the first occupied cell (opaque approximation).
bool Cloud_hit(__global const float* data, Ray ray, float maxT, float* hitT, float3* normal) {
    if(data[1]<0.5f || maxT<=0.0f) return false;
    float low=data[4], high=low+5.0f, t=0.0f, end=maxT;
    if(fabs(ray.direction.y)>1e-7f) {
        float a=(low-ray.origin.y)/ray.direction.y, b=(high-ray.origin.y)/ray.direction.y;
        t=fmax(0.0f,fmin(a,b)); end=fmin(end,fmax(a,b));
    } else if(ray.origin.y<low || ray.origin.y>high) return false;
    if(!(end>t)) return false;
    float2 d=ray.direction.xz/data[2];
    float2 origin=ray.origin.xz/data[2]+(float2)(data[3],data[5]);
    float2 p=fma(d,(float2)(t),origin);
    // Use the cell on the inward side of an exact grid boundary.
    int2 cell=convert_int2_rtn(p);
    if(d.x<0.0f && p.x==floor(p.x)) --cell.x;
    if(d.y<0.0f && p.y==floor(p.y)) --cell.y;
    int2 step=(int2)(d.x>0?1:-1,d.y>0?1:-1);
    float2 delta=(float2)(fabs(d.x)>1e-12f?fabs(1.0f/d.x):HUGE_VALF,fabs(d.y)>1e-12f?fabs(1.0f/d.y):HUGE_VALF);
    float2 next=(float2)(fabs(d.x)>1e-12f?t+((float)(cell.x+(step.x>0))-p.x)/d.x:HUGE_VALF,
                         fabs(d.y)>1e-12f?t+((float)(cell.y+(step.y>0))-p.y)/d.y:HUGE_VALF);
    *normal=(float3)(0.0f,ray.direction.y>0?-1.0f:1.0f,0.0f);
    for(int i=0;i<1024 && t<end;i++) {
        if(Cloud_cell(data,cell.x,cell.y)) { *hitT=t; return true; }
        if(next.x==next.y) { t=next.x; next+=delta; cell+=step; *normal=(float3)(-step.x,0,0); }
        else if(next.x<next.y) { t=next.x; next.x+=delta.x; cell.x+=step.x; *normal=(float3)(-step.x,0,0); }
        else { t=next.y; next.y+=delta.y; cell.y+=step.y; *normal=(float3)(0,0,-step.y); }
    }
    return false;
}
float3 Cloud_color(Sun sun, float3 normal) {
    // Stylized diffuse cloud lighting, not a participating-media simulation.
    return (float3)(0.62f,0.66f,0.72f)+0.36f*fmax(0.0f,dot(normal,sun.sw));
}
#endif
