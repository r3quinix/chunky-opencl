#!/usr/bin/env python3
"""Patch the exact known-good 0.4.1 export-test1 archive; no renderer changes."""
import hashlib, json, pathlib, subprocess, sys, tempfile, zipfile
ROOT=pathlib.Path(__file__).resolve().parent
EXPECTED='21cb28c752e28f1f2599a7339a4e72550c9c34d5603aa733c506de32e1b05c6f'
PREFIX='dev/thatredox/chunkynative/util/'
VERSION='0.4.1-snapshot495-mob-compat-test1'
if len(sys.argv)!=3: sys.exit('Usage: build.py BASE_JAR OUTPUT_JAR')
base,out=map(lambda s:pathlib.Path(s).resolve(),sys.argv[1:])
if base==out: sys.exit('Do not overwrite input')
with zipfile.ZipFile(base) as verify:
    expected=json.loads((ROOT/'base-entries.json').read_text())
    actual={n:hashlib.sha256(verify.read(n)).hexdigest() for n in verify.namelist()}
    if len(verify.namelist())!=len(expected) or actual!=expected: sys.exit('Unexpected input entries: use the exact local export-test1 build or a content-identical rebuild')
with tempfile.TemporaryDirectory() as tmp:
    w=pathlib.Path(tmp)
    subprocess.run(['javac','--release','17','-d',tmp,str(ROOT/'src/InheritedFields.java')],check=True)
    export='java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED'
    subprocess.run(['javac','--add-exports',export,'-d',tmp,str(ROOT/'src/PatchReflection.java')],check=True)
    with zipfile.ZipFile(base) as z:
        (w/'orig.class').write_bytes(z.read(PREFIX+'Reflection.class'))
        subprocess.run(['java','--add-exports',export,'-cp',tmp,'PatchReflection',str(w/'orig.class'),str(w/'patched.class')],check=True)
        meta=json.loads(z.read('plugin.json'));meta['version']=VERSION
        with zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as dest:
            for i in z.infolist():
                data=z.read(i.filename)
                if i.filename==PREFIX+'Reflection.class':data=(w/'patched.class').read_bytes()
                elif i.filename=='plugin.json':data=(json.dumps(meta,indent=2)+'\n').encode()
                dest.writestr(i,data)
            dest.write(w/(PREFIX+'InheritedFields.class'),PREFIX+'InheritedFields.class')
    with zipfile.ZipFile(base) as a,zipfile.ZipFile(out) as b:
        assert b.testzip() is None
        assert set(b.namelist())-set(a.namelist())=={PREFIX+'InheritedFields.class'}
        changed={n for n in a.namelist() if a.read(n)!=b.read(n)}
        assert changed=={PREFIX+'Reflection.class','plugin.json'},changed
        print(f'Verified: {len(a.namelist())-len(changed)} unchanged entries; 2 changed, 1 new')
