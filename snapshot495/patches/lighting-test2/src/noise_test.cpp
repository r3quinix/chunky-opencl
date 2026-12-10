#include <cmath>
#include <cstdio>
#include <algorithm>
#define NOISE_CONSTANT const
#include "simplex.h"
int main(){float x,y,z,a,b,c;double maxError=0;int n=0;while(scanf("%f%f%f%f%f%f",&x,&y,&z,&a,&b,&c)==6){float dx,dy,dz;simplexDerivative(x,y,z,&dx,&dy,&dz);maxError=std::max(maxError,(double)std::max({fabs(dx-a),fabs(dy-b),fabs(dz-c)}));n++;}printf("%d Java-reference derivative samples, max absolute error %.8g\n",n,maxError);return !(n==2500&&maxError<0.003);}
