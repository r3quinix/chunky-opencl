#!/usr/bin/env python3
"""Rebuild test2 from the supplied original plugin and exact core JAR."""
import pathlib,sys,zipfile,subprocess,tempfile,json,hashlib
root=pathlib.Path(__file__).resolve().parent
if len(sys.argv)!=4:sys.exit('Usage: python3 build.py ORIGINAL_PLUGIN.jar CHUNKY_CORE.jar OUTPUT.jar')
plugin,core,out=map(lambda p:pathlib.Path(p).resolve(),sys.argv[1:])
if out in (plugin,core):sys.exit('Refusing to overwrite an input.')
with tempfile.TemporaryDirectory() as d:
    test1=pathlib.Path(d)/'test1.jar'
    subprocess.run([sys.executable,str(root/'test1'/'build.py'),str(plugin),str(core),str(test1)],check=True)
    with zipfile.ZipFile(test1) as zin, zipfile.ZipFile(out,'w',compression=zipfile.ZIP_DEFLATED) as zout:
        for entry in zin.infolist():
            data=zin.read(entry.filename)
            if entry.filename=='kernel/octree.h':
                data=(root/'kernel'/'octree.h').read_bytes()
            elif entry.filename=='plugin.json':
                meta=json.loads(data)
                meta['version']='0.3.1-snapshot495-test2'
                meta['description']='Experimental snapshot 495 parallel camera and octree traversal fixes; based on ThatRedox OpenCL 0.3.0.'
                data=(json.dumps(meta,indent=2)+'\n').encode()
            zout.writestr(entry,data)
print(out)
