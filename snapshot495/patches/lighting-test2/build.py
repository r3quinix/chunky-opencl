#!/usr/bin/env python3
import pathlib,sys,subprocess,tempfile,zipfile,json,hashlib
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: python3 build.py LIGHTING_TEST1.jar CORE.jar OUTPUT.jar')
base,core,out=map(lambda p:pathlib.Path(p).resolve(),sys.argv[1:])
if out in (base,core):sys.exit('Refusing to overwrite input')
for p,h in [(base,'5801d42f8caf9e592d5eae726b56ed828c3db8d746a44d723f4ce1c37fe83862'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected hash: {p}')
cl='dev/thatredox/chunkynative/opencl/renderer/scene/'
with tempfile.TemporaryDirectory() as d:
    classes=pathlib.Path(d);cp=f'{base}:{core}'
    subprocess.run(['javac','--release','17','-cp',cp,'-d',str(classes),*[str(root/'src'/f'{n}.java') for n in ('SkyExtras','SkyRadiance','ClSky','TestSkyRadiance','TestWaterTint','TestCloudMask','TestBiomeTint')]],check=True)
    for n in ['TestSkyRadiance','TestWaterTint','TestCloudMask','TestBiomeTint']:
        subprocess.run(['java','-cp',f'{classes}:{cp}',n],check=True)
    with zipfile.ZipFile(base) as zi,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zo:
        replacements={cl+n+'.class':(classes/(cl+n+'.class')).read_bytes() for n in ('ClSky','SkyExtras')}
        for name in ['sky.h','rayTracer.cl']:replacements['kernel/'+name]=(root/'kernel'/name).read_bytes()
        for e in zi.infolist():
            data=replacements.get(e.filename,zi.read(e.filename))
            if e.filename=='plugin.json':
                m=json.loads(data);m['version']='0.3.8-snapshot495-lighting-test2';m['description']='Experimental full-float linear sky radiance, independent sky illumination and apparent exposure, corrected sky sampling. Based on ThatRedox OpenCL 0.3.0.';data=(json.dumps(m,indent=2)+'\n').encode()
            zo.writestr(e,data)
        name=cl+'SkyRadiance.class';zo.writestr(name,(classes/name).read_bytes())
with zipfile.ZipFile(out) as z:assert z.testzip() is None
print(out)
