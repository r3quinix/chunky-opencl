#!/usr/bin/env python3
import sys, pathlib, hashlib, zipfile, subprocess, json, tempfile
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: build.py BASE.jar CORE.jar OUTPUT.jar')
base,core,out=[pathlib.Path(p).resolve() for p in sys.argv[1:]]
if out in (base,core):sys.exit('Cannot overwrite inputs')
for p,h in [(base,'fb1e83ee35f8b4c3a21b81408b8caecf5621c2606fcd5e1c73cffe7ef254e716'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected input hash {p}')
with tempfile.TemporaryDirectory() as d:
    classes=pathlib.Path(d)
    sources=[str(root/'src'/n) for n in ('DenoiseExport.java','HdrDenoise.java','OptionalDenoisePlugin.java')]
    subprocess.run(['javac','--release','17','-cp',f'{base}:{core}','-d',d,*sources],check=True)
    with zipfile.ZipFile(base) as zi,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zo:
        for e in zi.infolist():
            data=zi.read(e.filename)
            if e.filename=='plugin.json':
                m=json.loads(data);m.update(version='0.4.0-snapshot495-rc1',main='dev.thatredox.chunkynative.opencl.denoise.OptionalDenoisePlugin',description='Consolidated 0.3.10 rendering baseline with optional external OIDN HDR PNG export. Based on ThatRedox OpenCL 0.3.0.');data=(json.dumps(m,indent=2)+'\n').encode()
            zo.writestr(e,data)
        for p in classes.rglob('*.class'):zo.write(p,p.relative_to(classes).as_posix())
with zipfile.ZipFile(base) as a,zipfile.ZipFile(out) as b:
    assert b.testzip() is None
    assert all(a.read(n)==b.read(n) for n in a.namelist() if n!='plugin.json')
print('All previous entries except plugin metadata byte-identical; archive integrity OK:',out)
