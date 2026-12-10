#!/usr/bin/env python3
import pathlib,sys,subprocess,tempfile,zipfile,json,hashlib
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: python3 build.py GLASS_TEST1.jar CORE.jar OUTPUT.jar')
base,core,out=map(lambda p:pathlib.Path(p).resolve(),sys.argv[1:])
if out in (base,core):sys.exit('Refusing to overwrite input')
for p,h in [(base,'4cdae03874a4c523aebdd588726308bf7fb4e9b372b9c52bef8aa1ec50af0b92'),(core,'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426')]:
    if hashlib.sha256(p.read_bytes()).hexdigest()!=h:sys.exit(f'Unexpected hash: {p}')
exports=['--add-exports','java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED','--add-exports','java.base/jdk.internal.org.objectweb.asm.tree=ALL-UNNAMED']
cl='dev/thatredox/chunkynative/common/export/primitives/'
with tempfile.TemporaryDirectory() as d:
    classes=pathlib.Path(d);cp=f'{base}:{core}'
    subprocess.run(['javac',*exports,'-d',str(classes),str(root/'src/PatchCutouts.java')],check=True)
    subprocess.run(['javac','--release','17','-cp',cp,'-d',str(classes),str(root/'src/CutoutPolicy.java')],check=True)
    with zipfile.ZipFile(base) as zi:
        inputfile=classes/'original.class';inputfile.write_bytes(zi.read(cl+'PackedMaterial.class'))
        patched=classes/(cl+'PackedMaterial.class')
        subprocess.run(['java',*exports,'-cp',str(classes),'PatchCutouts',str(inputfile),str(patched)],check=True)
        replacements={cl+n+'.class':(classes/(cl+n+'.class')).read_bytes() for n in ('PackedMaterial','CutoutPolicy')}
        replacements['kernel/material.h']=(root/'kernel/material.h').read_bytes()
        with zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zo:
            for e in zi.infolist():
                data=replacements.pop(e.filename,zi.read(e.filename))
                if e.filename=='plugin.json':
                    m=json.loads(data);m['version']='0.3.10-snapshot495-glass-test2';m['description']='Experimental vegetation cutout correction preserving coloured glass transmission. Based on ThatRedox OpenCL 0.3.0.';data=(json.dumps(m,indent=2)+'\n').encode()
                zo.writestr(e,data)
            for n,b in replacements.items():zo.writestr(n,b)
    subprocess.run(['javac','-cp',f'{out}:{core}','-d',str(classes),str(root/'src/TestCutoutPolicy.java'),str(root/'testsupport/it/unimi/dsi/fastutil/ints/IntArrayList.java')],check=True)
    subprocess.run(['java','-Xverify:all','-cp',f'{classes}:{out}:{core}','TestCutoutPolicy'],check=True)
with zipfile.ZipFile(out) as z:assert z.testzip() is None
print(out)
