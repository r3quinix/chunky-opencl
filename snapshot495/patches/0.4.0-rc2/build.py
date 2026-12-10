#!/usr/bin/env python3
import sys,pathlib,hashlib,zipfile,subprocess,json,tempfile,os
from tools.fx_compile_stubs import compile_stubs
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: build.py RC1.jar CORE.jar OUTPUT.jar (optional JAVAFX_CP with real JavaFX jars)')
base,core,out=[pathlib.Path(p).resolve() for p in sys.argv[1:]]
if out in (base,core):sys.exit('Cannot overwrite inputs')
for p,h in [(base,'1c1bcd270250b85f09b91234ed24d6fb5410952b872175ae7fcdab90f549fb54'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected input hash {p}')
with tempfile.TemporaryDirectory() as d:
    classes=pathlib.Path(d)/'plugin';classes.mkdir()
    fx=os.environ.get('JAVAFX_CP')
    if not fx:
        print('OpenJFX unavailable: compiling against API signatures only (not runtime tests).')
        fx=compile_stubs(pathlib.Path(d)/'fx')
    sources=[str(p) for p in (root/'src').glob('*.java') if not p.name.startswith('Test')]
    subprocess.run(['javac','--release','17','-cp',f'{base}:{core}:{fx}','-d',str(classes),*sources],check=True)
    new={p.relative_to(classes).as_posix():p for p in classes.rglob('*.class')}
    with zipfile.ZipFile(base) as zi,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zo:
        for e in zi.infolist():
            if e.filename in new:continue
            data=zi.read(e.filename)
            if e.filename=='plugin.json':
                m=json.loads(data);m.update(version='0.4.0-snapshot495-rc2',description='Consolidated 0.3.10 rendering baseline with optional OIDN HDR PNG export and persistent Denoising controls. Based on ThatRedox OpenCL 0.3.0.');data=(json.dumps(m,indent=2)+'\n').encode()
            zo.writestr(e,data)
        for n,p in new.items():zo.write(p,n)
with zipfile.ZipFile(base) as a,zipfile.ZipFile(out) as b:
    assert b.testzip() is None and len(b.namelist())==len(set(b.namelist()))
    assert not any(n.startswith('javafx/') for n in b.namelist())
    assert all(a.read(n)==b.read(n) for n in a.namelist() if n!='plugin.json' and '/denoise/' not in n)
print('Renderer entries byte-identical; no JavaFX stubs packaged; archive integrity OK:',out)
