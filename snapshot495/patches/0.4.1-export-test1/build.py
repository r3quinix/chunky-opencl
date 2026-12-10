#!/usr/bin/env python3
"""Build the narrow context-menu export test against the validated 0.4.0."""
import hashlib, json, pathlib, subprocess, sys, tempfile, zipfile
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: build.py BASE_0.4.0.jar CORE_495.jar OUTPUT.jar')
base,core,out=map(lambda p:pathlib.Path(p).resolve(),sys.argv[1:])
if out in (base,core):sys.exit('Cannot overwrite inputs')
# Verify exact entry contents as well as original dependency. ZIP metadata can differ after rebuild.py.
expected=json.loads((root/'base-entries.json').read_text())
with zipfile.ZipFile(base) as z:
    if {n:hashlib.sha256(z.read(n)).hexdigest() for n in z.namelist()}!=expected:sys.exit('Unexpected 0.4.0 input contents')
if hashlib.sha256(core.read_bytes()).hexdigest()!='e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426':sys.exit('Unexpected core SHA-256')
with tempfile.TemporaryDirectory() as d:
    classes=pathlib.Path(d)
    subprocess.run(['javac','--release','17','-cp',f'{base}:{core}','-d',d,*[str(root/'src'/n) for n in ('DenoiseExport.java','OptionalDenoisePlugin.java')]],check=True)
    changes={p.relative_to(classes).as_posix():p.read_bytes() for p in classes.rglob('*.class')}
    with zipfile.ZipFile(base) as a,zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as b:
        for e in a.infolist():
            data=changes.pop(e.filename,a.read(e.filename))
            if e.filename=='plugin.json':
                m=json.loads(data);m['version']='0.4.1-snapshot495-export-test1';data=(json.dumps(m,indent=2)+'\n').encode()
            b.writestr(e,data)
        for n,data in changes.items():b.writestr(n,data)
with zipfile.ZipFile(base) as a,zipfile.ZipFile(out) as b:
    assert b.testzip() is None and set(a.namelist())==set(b.namelist())
    changed=[n for n in a.namelist() if a.read(n)!=b.read(n)]
    assert set(changed)=={'plugin.json','dev/thatredox/chunkynative/opencl/denoise/DenoiseExport.class','dev/thatredox/chunkynative/opencl/denoise/OptionalDenoisePlugin.class'},changed
    print('Only export adapter and metadata changed:',changed)
