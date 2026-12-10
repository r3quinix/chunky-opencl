#!/usr/bin/env python3
"""Build the narrowly scoped experimental parallel-camera patch from the original JARs."""
import hashlib, json, pathlib, subprocess, sys, tempfile, zipfile
root = pathlib.Path(__file__).resolve().parent
if len(sys.argv) != 4:
    sys.exit('Usage: python3 build.py ORIGINAL_PLUGIN.jar CHUNKY_CORE.jar OUTPUT.jar')
plugin, core, output = (pathlib.Path(x).resolve() for x in sys.argv[1:])
if output in (plugin, core):
    sys.exit('Output must not overwrite an input JAR.')
owner = 'dev/thatredox/chunkynative/opencl/renderer/scene/'
with tempfile.TemporaryDirectory() as td:
    tmp = pathlib.Path(td)
    classes = tmp / 'classes'; classes.mkdir()
    with zipfile.ZipFile(plugin) as zin:
        original = zin.read(owner+'ClCamera.class')
        if hashlib.sha256(original).hexdigest() != 'f374f68e397c5aedfeef1a8fb5c39d7698523621e5afbf78bd3a8b40fd52e7bb':
            sys.exit('Unexpected original ClCamera.class; refusing to patch a different build.')
        (tmp/'original.class').write_bytes(original)
        subprocess.run(['javac','--release','17','-cp',f'{core}:{plugin}','-d',str(classes),str(root/'src'/owner/'Snapshot495CameraFix.java')],check=True)
        exports = 'java.base/jdk.internal.org.objectweb.asm=ALL-UNNAMED'
        subprocess.run(['javac','--add-exports',exports,'-d',str(classes),str(root/'src'/'PatchCamera.java')],check=True)
        subprocess.run(['java','--add-exports',exports,'-cp',str(classes),'PatchCamera',str(tmp/'original.class'),str(classes/owner/'ClCamera.class')],check=True)
        with zipfile.ZipFile(output,'w',compression=zipfile.ZIP_DEFLATED) as zout:
            for entry in zin.infolist():
                data = zin.read(entry.filename)
                if entry.filename == owner+'ClCamera.class':
                    data = (classes/entry.filename).read_bytes()
                elif entry.filename == 'plugin.json':
                    meta=json.loads(data)
                    meta['version']='0.3.1-snapshot495-test1'
                    meta['targetVersion']='2.5.0-SNAPSHOT.495.g5acb6c2'
                    meta['description']='Experimental OpenCL parallel-camera fix for Chunky snapshot 495; based on ThatRedox OpenCL 0.3.0.'
                    data=(json.dumps(meta,indent=2)+'\n').encode()
                zout.writestr(entry,data)
            zout.writestr(owner+'Snapshot495CameraFix.class',(classes/owner/'Snapshot495CameraFix.class').read_bytes())
print(output)
