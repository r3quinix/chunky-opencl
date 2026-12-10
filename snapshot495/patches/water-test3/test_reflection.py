import math
for angle in range(90):
    f=.02037+.97963*(1-math.cos(math.radians(angle)))**5
    p=f+.15*(1-f)
    for reflected,transmitted in [(15.,.5),(.1,.5),(1.,1.)]:
        r=f/p*reflected; t=(1-f)/(1-p)*transmitted
        expected=p*r+(1-p)*t
        assert abs(expected-(f*reflected+(1-f)*transmitted))<1e-12
print('Primary reflection probability weighting: 270 cases passed')
f=.02037;p=f+.15*(1-f);print('Normal-incidence reflection sampling probability:',f,p)
