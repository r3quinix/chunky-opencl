#!/usr/bin/env python3
import hashlib,json,pathlib,subprocess,sys,tempfile,zipfile
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: python3 build.py WATER_TEST2.jar CHUNKY_CORE.jar OUTPUT.jar')
base,core,out=map(lambda x:pathlib.Path(x).resolve(),sys.argv[1:]);
if out in (base,core):sys.exit('Refusing to overwrite an input')
for p,h in [(base,'6cd5c836b75f9a9f81614885dbea9d05a4fe14379e9dd120a10fc69cffa57509'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected input hash: {p}')
cl='dev/thatredox/chunkynative/opencl/renderer/'
exports=['--add-exports','java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED','--add-exports','java.base/jdk.internal.org.objectweb.asm.tree=ALL-UNNAMED']
with tempfile.TemporaryDirectory() as d:
    tmp=pathlib.Path(d); classes=tmp/'classes';classes.mkdir(); cp=f'{base}:{core}'
    subprocess.run(['javac','--release','17','-cp',cp,'-d',str(classes),str(root/'src'/'SkyExtras.java'),str(root/'src'/'TestCloudMask.java')],check=True)
    subprocess.run(['java','-cp',f'{classes}:{cp}','TestCloudMask'],check=True)
    subprocess.run(['javac',*exports,'-d',str(classes),str(root/'src'/'PatchSky.java')],check=True)
    with zipfile.ZipFile(base) as zin,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zout:
        replace={}
        for n in [cl+'scene/ClSky.class',cl+'ClSceneLoader.class']:
            a=tmp/'input.class';a.write_bytes(zin.read(n)); b=tmp/'output.class'
            subprocess.run(['java',*exports,'-cp',str(classes),'PatchSky',str(a),str(b)],check=True)
            replace[n]=b.read_bytes()
        for n in ('kernel/rayTracer.cl','kernel/water.h','kernel/sky.h','kernel/simplex.h','kernel/noiseTables.h'):replace[n]=(root/n).read_bytes()
        for entry in zin.infolist():
            data=replace.get(entry.filename,zin.read(entry.filename))
            if entry.filename=='plugin.json':
                m=json.loads(data);m['version']='0.3.5-snapshot495-water-test4';m['description']='Experimental simplex waves, parallel ray preparation, water surface detection and scene emitter settings; retains prior fixes. Based on ThatRedox OpenCL 0.3.0.';data=(json.dumps(m,indent=2)+'\n').encode()
            zout.writestr(entry,data)
        n=cl+'scene/SkyExtras.class';zout.writestr(n,(classes/n).read_bytes())
        for name in ('cloud.h','simplex.h','noiseTables.h'):
            zout.writestr('kernel/'+name,(root/'kernel'/name).read_bytes())
with zipfile.ZipFile(out) as z:assert z.testzip() is None
print(out)
