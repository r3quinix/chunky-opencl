#!/usr/bin/env python3
"""Build experimental water occupancy patch from the exact Test 2 and core jars."""
import hashlib,json,pathlib,subprocess,sys,tempfile,zipfile
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: python3 build.py TEST2.jar CHUNKY_CORE.jar OUTPUT.jar')
base,core,out=map(lambda x:pathlib.Path(x).resolve(),sys.argv[1:])
if out in (base,core):sys.exit('Refusing to overwrite an input')
for p,h in [(base,'341f8be4973da852b67ad11c854a78653f6c9cb28008c0ba6efd415074014bc8'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected input hash: {p}')
owner='dev/thatredox/chunkynative/common/export/'
cl='dev/thatredox/chunkynative/opencl/renderer/'
exports='java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED'
with tempfile.TemporaryDirectory() as d:
    tmp=pathlib.Path(d); classes=tmp/'classes';classes.mkdir()
    cp=f'{base}:{core}'
    subprocess.run(['javac','--release','17','-cp',cp,'-d',str(classes),str(root/'src'/owner/'WaterExport.java'),str(root/'src'/'TestWaterExport.java')],check=True)
    subprocess.run(['java','-cp',f'{classes}:{cp}','TestWaterExport'],check=True)
    subprocess.run(['javac','--add-exports',exports,'-d',str(classes),str(root/'src'/'PatchWater.java')],check=True)
    with zipfile.ZipFile(base) as zin,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zout:
        replace={}
        for n in [owner+'AbstractSceneLoader.class',cl+'ClSceneLoader.class']:
            a=tmp/'input.class';a.write_bytes(zin.read(n));b=classes/n;b.parent.mkdir(parents=True,exist_ok=True)
            subprocess.run(['java','--add-exports',exports,'-cp',str(classes),'PatchWater',str(a),str(b)],check=True)
            replace[n]=b.read_bytes()
        replace['kernel/rayTracer.cl']=(root/'kernel'/'rayTracer.cl').read_bytes()
        for entry in zin.infolist():
            data=replace.get(entry.filename,zin.read(entry.filename))
            if entry.filename=='plugin.json':
                meta=json.loads(data);meta['version']='0.3.2-snapshot495-water-test1';meta['description']='Experimental water occupancy and transparency, retains snapshot 495 test2 camera and octree fixes; based on ThatRedox OpenCL 0.3.0.';data=(json.dumps(meta,indent=2)+'\n').encode()
            zout.writestr(entry,data)
        for n in [owner+'WaterExport.class',owner+'WaterExport$Builder.class']:
            zout.writestr(n,(classes/n).read_bytes())
        zout.writestr('kernel/water.h',(root/'kernel'/'water.h').read_bytes())
print(out)
