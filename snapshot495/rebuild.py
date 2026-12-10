#!/usr/bin/env python3
"""Rebuild the validated snapshot 495 chain; fail closed on content differences."""
import hashlib
import json
import pathlib
import shutil
import subprocess
import sys
import tempfile
import zipfile

ROOT = pathlib.Path(__file__).resolve().parent
REFERENCE = json.loads((ROOT / 'reference.json').read_text())
STEPS = ('test2', 'water-test1', 'water-test2', 'water-test4', 'water-test5',
         'lighting-test1', 'lighting-test2', 'glass-test1', 'glass-test2',
         '0.4.0-rc1', '0.4.0-rc2', 'final')
ORIGINAL = 'd03af8ba385ce325f95e05467c251c80e1ed8ab851eebe06a4d46d9c60d6ad02'
CORE = 'e28d5c0e1910012e4e5a22520d2c6016da73a3c0432625469c81d657fd4dc426'


def sha(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def fingerprint(path):
    with zipfile.ZipFile(path) as jar:
        names = jar.namelist()
        if len(names) != len(set(names)) or jar.testzip() is not None:
            raise ValueError(f'Invalid or duplicate archive entries: {path}')
        entries = [[n, hashlib.sha256(jar.read(n)).hexdigest()] for n in sorted(names)]
        return hashlib.sha256(json.dumps(entries, separators=(',', ':')).encode()).hexdigest()


def main():
    if len(sys.argv) != 4:
        sys.exit('Usage: rebuild.py ORIGINAL_PLUGIN.jar CHUNKY_CORE.jar OUTPUT.jar')
    plugin, core, output = [pathlib.Path(x).resolve() for x in sys.argv[1:]]
    if output.exists() or output in (plugin, core):
        sys.exit('Choose a new output path; refusing to overwrite files')
    if sha(plugin) != ORIGINAL or sha(core) != CORE:
        sys.exit('Unexpected original input SHA-256; use exact supported JARs')
    with tempfile.TemporaryDirectory(prefix='chunkycl495-') as temp:
        work = pathlib.Path(temp)
        shutil.copytree(ROOT / 'patches', work / 'patches')
        prev, expected_archive = plugin, ORIGINAL
        for step in STEPS:
            target = work / f'{step}.jar'
            if step == 'final':
                script = work / 'promote.py'
                shutil.copyfile(ROOT / 'promote.py', script)
            else:
                script = work / 'patches' / step / 'build.py'
            # Only the original verified input or the content-verified previous stage is accepted.
            # The historical scripts retain their strict hash checks in this temporary copy.
            source = script.read_text()
            if step != 'test2' and expected_archive not in source:
                raise ValueError(f'Historical input hash not found: {step}')
            script.write_text(source.replace(expected_archive, sha(prev)))
            args = [str(prev)] + ([] if step in ('water-test2', 'final') else [str(core)]) + [str(target)]
            subprocess.run([sys.executable, str(script), *args], check=True)
            if fingerprint(target) != REFERENCE[step]['entries_sha256']:
                raise ValueError(f'Archive contents differ from validated reference: {step}')
            print(f'{step}: verified all archive contents', flush=True)
            prev, expected_archive = target, REFERENCE[step]['archive_sha256']
        with output.open('xb') as dest, prev.open('rb') as source:
            shutil.copyfileobj(source, dest)
    print(f'Built {output}\nSHA-256: {sha(output)}')


if __name__ == '__main__':
    main()
