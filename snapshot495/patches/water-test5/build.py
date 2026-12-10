#!/usr/bin/env python3
import pathlib,sys,subprocess,tempfile,zipfile,json,hashlib
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: python3 build.py WATER_TEST4.jar CORE.jar OUTPUT.jar')
base,core,out=map(lambda p:pathlib.Path(p).resolve(),sys.argv[1:])
if out in (base,core):sys.exit('Refusing to overwrite input')
for p,h in [(base,'da20970069085323c629d3a47d31b4c3751efd97216899c56393981bfc93004e'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected hash: {p}')
exports=['--add-exports','java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED','--add-exports','java.base/jdk.internal.org.objectweb.asm.tree=ALL-UNNAMED']
cl='dev/thatredox/chunkynative/opencl/renderer/scene/'
with tempfile.TemporaryDirectory() as d:
    t=pathlib.Path(d);classes=t/'classes';classes.mkdir();cp=f'{base}:{core}'
    subprocess.run(['javac','--release','17','-cp',cp,'-d',str(classes),*[str(root/'src'/n) for n in ('SkyExtras.java','WaterTint.java','TestWaterTint.java','TestCloudMask.java')]],check=True)
    for n in ['TestWaterTint','TestCloudMask']:subprocess.run(['java','-cp',f'{classes}:{cp}',n],check=True)
    subprocess.run(['javac',*exports,'-d',str(classes),str(root/'src'/'PatchSkySize.java')],check=True)
    with zipfile.ZipFile(base) as zi,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zo:
        a=t/'input.class';a.write_bytes(zi.read(cl+'ClSky.class'));b=t/'output.class'
        subprocess.run(['java',*exports,'-cp',str(classes),'PatchSkySize',str(a),str(b)],check=True)
        replacements={cl+'ClSky.class':b.read_bytes(),cl+'SkyExtras.class':(classes/(cl+'SkyExtras.class')).read_bytes()}
        for name in ['water.h','rayTracer.cl']:replacements['kernel/'+name]=(root/'kernel'/name).read_bytes()
        for e in zi.infolist():
            data=replacements.get(e.filename,zi.read(e.filename))
            if e.filename=='plugin.json':
                m=json.loads(data);m['version']='0.3.6-snapshot495-water-test5';m['description']='Experimental CPU-inspired water specular, biome tint atlas, precise surface points; retains prior fixes. Based on ThatRedox OpenCL 0.3.0.';data=(json.dumps(m,indent=2)+'\n').encode()
            zo.writestr(e,data)
        n=cl+'WaterTint.class';zo.writestr(n,(classes/n).read_bytes())
with zipfile.ZipFile(out) as z:assert z.testzip() is None
print(out)
