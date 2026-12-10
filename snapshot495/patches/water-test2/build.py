#!/usr/bin/env python3
"""Repackage the exact Water Test 1 jar with the revised OpenCL kernels."""
import hashlib,json,pathlib,sys,zipfile
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=3:sys.exit('Usage: python3 build.py WATER_TEST1.jar OUTPUT.jar')
base,out=map(lambda x:pathlib.Path(x).resolve(),sys.argv[1:]);
if base==out:sys.exit('Refusing to overwrite input')
if hashlib.sha256(base.read_bytes()).hexdigest()!='2fb8ac62c3f455ee85c5ae081a05adfed2a1ac3886df89bd2ebb23a1133eae8c':sys.exit('Unexpected input JAR')
with zipfile.ZipFile(base) as zin,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zout:
    for entry in zin.infolist():
        data=zin.read(entry.filename)
        if entry.filename in ('kernel/rayTracer.cl','kernel/water.h'):data=(root/entry.filename).read_bytes()
        if entry.filename=='plugin.json':
            m=json.loads(data);m['version']='0.3.3-snapshot495-water-test2';m['description']='Experimental flat-water Fresnel reflections and diffuse sun importance sampling; retains previous snapshot 495 fixes. Based on ThatRedox OpenCL 0.3.0.';data=(json.dumps(m,indent=2)+'\n').encode()
        zout.writestr(entry,data)
with zipfile.ZipFile(out) as z:assert z.testzip() is None
print(out)
