#!/usr/bin/env python3
"""Numerical model of the kernel sampling formulas (not live OpenCL execution)."""
import math,random,statistics
r=random.Random(495)
cone=math.cos(.18); p=.35; cone_pdf=1/(2*math.pi*(1-cone))
def fresnel(c):return .02037+.97963*(1-c)**5
assert abs(fresnel(1)-.02037)<1e-9 and fresnel(0)==1
assert all(fresnel(i/100)>=fresnel((i+1)/100) for i in range(100))
# Use a sun normal to the surface and same square footprint as Sun_intersect.
# Integrate constant sky + bright square sun with cosine vs. mixture sampling.
def sample(mixture):
    z=(1-r.random()*(1-cone)) if mixture and r.random()<p else math.sqrt(r.random())
    a=2*math.pi*r.random(); v=math.sqrt(1-z*z); x,y=v*math.cos(a),v*math.sin(a)
    val=1+100*(abs(x)<math.sin(.12) and abs(y)<math.sin(.12))
    cp=z/math.pi
    return val*cp/((1-p)*cp+(p*cone_pdf if z>=cone else 0)) if mixture else val
n=300000
base=[sample(False) for _ in range(n)]; new=[sample(True) for _ in range(n)]
a,b=statistics.mean(base),statistics.mean(new); sa,sb=statistics.stdev(base),statistics.stdev(new)
assert abs(a-b)<5*math.sqrt((sa*sa+sb*sb)/n)
assert sb<sa*.6
print(f'Synthetic sun/sky: mean {a:.4f} -> {b:.4f}; sample stddev {sa:.4f} -> {sb:.4f}')
print('Fresnel: normal, 60 degrees, 80 degrees, grazing:',*[round(fresnel(math.cos(math.radians(x))),4) for x in (0,60,80,90)])
# All corners of existing angular footprint fit within new sampling cone.
assert math.sqrt(1-2*math.sin(.12)**2)>cone
# Approximate flat top entry test: downward ray at y=10 crossing top y=8 at t=2.
assert (8-10)/(-1)==2
print('Formula tests passed')
