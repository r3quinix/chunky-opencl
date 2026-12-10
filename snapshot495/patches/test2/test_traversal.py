"""Float32 model of the changed slab/leaf traversal (unit-size leaves, synthetic hits).
Not an OpenCL runtime test; intentionally excludes materials and BVH.
"""
import numpy as np
F=np.float32
S=F(1024); EPS=F(np.finfo(F).eps); OFFSET=F(.0001)

def trace(origin,direction,target):
    o=np.array(origin,dtype=F); d=np.array(direction,dtype=F)
    near=F(0); far=F(np.inf)
    for a,b in zip(o,d):
        if abs(b)<F(1e-12):
            if not 0<=a<S:return None
        else:
            t0=F(-a/b); t1=F((S-a)/b)
            near=max(near,min(t0,t1));far=min(far,max(t0,t1))
            if far<=near:return None
    t=near
    for i in range(3*int(S)+3):
        if t>=far:return None
        pad=max(OFFSET,F(8)*EPS*max(S,abs(t)))
        probe=min(F(t+pad),F(t+F((far-t)*F(.5))))
        # calculate in double then round once, to model float FMA
        p=(o.astype(float)+d.astype(float)*float(probe)).astype(F)
        bp=np.floor(p).astype(int)
        if np.any(bp<0) or np.any(bp>=int(S)):return None
        if tuple(bp)==target:return i+1
        exits=[F((F(b+(v>0))-a)/v) if abs(v)>=F(1e-12) else F(np.inf) for a,v,b in zip(o,d,bp)]
        t=max(min(exits),np.nextafter(probe,F(np.inf)))
    return None

# Original upper-edge probe rounds back to the exclusive upper voxel boundary.
assert F(F(1024)+F(-.2)*OFFSET)==F(1024)
assert trace((1024,500,500),(-.2,-.9,.38),(1023,499,500))==1
# Original fixed 256-step budget cannot reach these unit leaves.
assert trace((0,500.5,500.5),(1,0,0),(400,500,500))==401
assert trace((1024,500.5,500.5),(-1,0,0),(400,500,500))==624
assert trace((-10,500.5,500.5),(1,0,0),(0,500,500))==1
assert trace((-10,500.5,500.5),(-1,0,0),(0,500,500)) is None
assert trace((0,1024,500),(1,0,0),(400,500,500)) is None
assert trace((0,10,20),(0,1,0),(0,100,20))==91
print('PASS: upper-boundary float32 regression and 7 synthetic traversal tests')
