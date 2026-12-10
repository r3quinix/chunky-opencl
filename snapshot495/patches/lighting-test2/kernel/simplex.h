#ifndef CHUNKYCL_SIMPLEX_H
#define CHUNKYCL_SIMPLEX_H
// Analytic derivative of 3-D simplex noise, using tables from Chunky snapshot 495.
// Based on public-domain sdnoise1234 (Stefan Gustavson, 2003-2011),
// and the Java translation by Keijiro Takahashi used by Chunky.
#ifndef NOISE_CONSTANT
#define NOISE_CONSTANT __constant
#endif
#include "noiseTables.h"
static int noiseHash(int i,int j,int k) {
    return noisePerm[(i+noisePerm[(j+noisePerm[k&255])&255])&255]&15;
}
static void noiseCorner(float x,float y,float z,int i,int j,int k,float* dx,float* dy,float* dz) {
    float t=0.6f-x*x-y*y-z*z;
    if(t<0.0f)return;
    int g=noiseHash(i,j,k);
    float gx=noiseGrad[g][0],gy=noiseGrad[g][1],gz=noiseGrad[g][2];
    float t2=t*t,t4=t2*t2, dotg=gx*x+gy*y+gz*z;
    float v=-8.0f*t2*t*dotg;
    *dx+=v*x+t4*gx; *dy+=v*y+t4*gy; *dz+=v*z+t4*gz;
}
static void simplexDerivative(float x,float y,float z,float* dx,float* dy,float* dz) {
    float s=(x+y+z)*(1.0f/3.0f);
    int i=(int)floor(x+s),j=(int)floor(y+s),k=(int)floor(z+s);
    float t=(i+j+k)*(1.0f/6.0f);
    float a=x-(i-t),b=y-(j-t),c=z-(k-t);
    int i1=0,j1=0,k1=0,i2=0,j2=0,k2=0;
    if(a>=b){if(b>=c){i1=1;i2=1;j2=1;}else if(a>=c){i1=1;i2=1;k2=1;}else{k1=1;i2=1;k2=1;}}
    else {if(b<c){k1=1;j2=1;k2=1;}else if(a<c){j1=1;j2=1;k2=1;}else{j1=1;i2=1;j2=1;}}
    *dx=*dy=*dz=0.0f;
    noiseCorner(a,b,c,i,j,k,dx,dy,dz);
    noiseCorner(a-i1+1.0f/6.0f,b-j1+1.0f/6.0f,c-k1+1.0f/6.0f,i+i1,j+j1,k+k1,dx,dy,dz);
    noiseCorner(a-i2+2.0f/6.0f,b-j2+2.0f/6.0f,c-k2+2.0f/6.0f,i+i2,j+j2,k+k2,dx,dy,dz);
    noiseCorner(a-1.0f+3.0f/6.0f,b-1.0f+3.0f/6.0f,c-1.0f+3.0f/6.0f,i+1,j+1,k+1,dx,dy,dz);
    *dx*=28.0f; *dy*=28.0f; *dz*=28.0f;
}
#endif
