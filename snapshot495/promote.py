#!/usr/bin/env python3
"""Promote the exact user-tested RC2 without changing executable content."""
import hashlib, json, pathlib, sys, zipfile
if len(sys.argv) != 3:
    sys.exit('Usage: python3 promote.py RC2.jar FINAL.jar')
base, out = map(lambda p: pathlib.Path(p).resolve(), sys.argv[1:])
if base == out: sys.exit('Refusing to overwrite input')
if hashlib.sha256(base.read_bytes()).hexdigest() != '612c0512bf5c57114cbf458133a0868bbc736a1b4d5018499dc43d75fe9c9d61':
    sys.exit('Unexpected RC2 SHA-256')
with zipfile.ZipFile(base) as a, zipfile.ZipFile(out, 'w') as b:
    for entry in a.infolist():
        data = a.read(entry.filename)
        if entry.filename == 'plugin.json':
            meta = json.loads(data)
            meta['version'] = '0.4.0-snapshot495'
            meta['description'] = 'Local snapshot 495 release with GPU rendering fixes, optional OIDN HDR PNG export and persistent Denoising controls. Based on ThatRedox OpenCL 0.3.0.'
            data = (json.dumps(meta, indent=2) + '\n').encode()
        b.writestr(entry, data)
with zipfile.ZipFile(base) as a, zipfile.ZipFile(out) as b:
    assert b.testzip() is None
    assert a.namelist() == b.namelist()
    changed = [n for n in a.namelist() if a.read(n) != b.read(n)]
    assert changed == ['plugin.json'], changed
    print(f'Verified {len(a.namelist())-1} unchanged archive entries; only plugin.json changed.')
print('SHA-256:', hashlib.sha256(out.read_bytes()).hexdigest())
