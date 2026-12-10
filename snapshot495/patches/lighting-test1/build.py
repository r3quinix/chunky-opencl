#!/usr/bin/env python3
import pathlib,sys,subprocess,tempfile,zipfile,json,hashlib
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: python3 build.py WATER_TEST5.jar CORE.jar OUTPUT.jar')
base,core,out=map(lambda p:pathlib.Path(p).resolve(),sys.argv[1:])
if out in (base,core):sys.exit('Refusing to overwrite input')
for p,h in [(base,'5250234a8a0293c23432629d6b08bdf853c2b582bf5f0a02b8caba93cb605e68'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected hash: {p}')
exports=['--add-exports','java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED','--add-exports','java.base/jdk.internal.org.objectweb.asm.tree=ALL-UNNAMED']
cl='dev/thatredox/chunkynative/opencl/renderer/scene/'
mat='dev/thatredox/chunkynative/common/export/primitives/PackedMaterial.class'
with tempfile.TemporaryDirectory() as d:
    t=pathlib.Path(d);classes=t/'classes';classes.mkdir();cp=f'{base}:{core}'
    subprocess.run(['javac','--release','17','-cp',cp,'-d',str(classes),*[str(root/'src'/n) for n in ('SkyExtras.java','WaterTint.java','BiomeTint.java','TestWaterTint.java','TestCloudMask.java','TestBiomeTint.java')]],check=True)
    for n in ['TestWaterTint','TestCloudMask','TestBiomeTint']:subprocess.run(['java','-cp',f'{classes}:{cp}',n],check=True)
    subprocess.run(['javac',*exports,'-d',str(classes),str(root/'src'/'PatchClasses.java')],check=True)
    with zipfile.ZipFile(base) as zi,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zo:
        replacements={cl+'SkyExtras.class':(classes/(cl+'SkyExtras.class')).read_bytes()}
        for i,name in enumerate([cl+'ClSky.class',mat]):
            a=t/f'input{i}.class';a.write_bytes(zi.read(name));b=t/f'output{i}.class'
            subprocess.run(['java',*exports,'-cp',str(classes),'PatchClasses',str(a),str(b)],check=True)
            replacements[name]=b.read_bytes()
        for name in ['rayTracer.cl','material.h','block.h']:replacements['kernel/'+name]=(root/'kernel'/name).read_bytes()
        for e in zi.infolist():
            data=replacements.get(e.filename,zi.read(e.filename))
            if e.filename=='plugin.json':
                m=json.loads(data);m['version']='0.3.7-snapshot495-lighting-test1';m['description']='Experimental diffuse clouds, FAST sun sampling, cloud shadows, biome tint atlas and initialized light samples. Based on ThatRedox OpenCL 0.3.0.';data=(json.dumps(m,indent=2)+'\n').encode()
            zo.writestr(e,data)
        for name in [cl+'BiomeTint.class','kernel/lighting.h']:
            zo.writestr(name,((classes/name) if name.endswith('.class') else (root/name)).read_bytes())
with zipfile.ZipFile(out) as z:assert z.testzip() is None
print(out)
