"""Validate the delivered family, including archive contents and reference integrity."""
from pathlib import Path
import hashlib, json, struct, zipfile

root = Path(__file__).resolve().parents[2]
pack = root / 'resourcepack/pack'
assets = pack / 'assets/ascending'
for kind in ('pickaxe', 'hoe', 'rod', 'rod_cast'):
    name = f'jade_cloud/{kind}'
    model = json.loads((assets / f'models/item/{name}.json').read_text())
    assert 0 < len(model['elements']) < 1000
    for element in model['elements']:
        assert all(-16 <= a < b <= 32 for a,b in zip(element['from'],element['to']))
        assert len(element['faces']) == 6
        for face in element['faces'].values():
            assert all(0 <= v <= 16 for v in face['uv'])
    texture = (assets / f'textures/item/{name}.png').read_bytes()
    assert texture[:8] == b'\x89PNG\r\n\x1a\n'
    assert struct.unpack('>II', texture[16:24]) == (64,64)
    assert texture[25] == 6, 'RGBA required'
    item = json.loads((assets / f'items/{name}.json').read_text())['model']
    if kind == 'rod':
        assert item['property'] == 'minecraft:fishing_rod/cast'
        assert item['on_true']['model'] == 'ascending:item/jade_cloud/rod_cast'
    print(kind, len(model['elements']), 'elements: valid')

archive = root / 'resourcepack/AscendingGens-Pack.zip'
with zipfile.ZipFile(archive) as z:
    assert z.testzip() is None
    for f in assets.rglob('*'):
        if f.is_file():
            assert z.read(f.relative_to(pack).as_posix()) == f.read_bytes().replace(b'\r\n',b'\n') if f.suffix=='.json' else z.read(f.relative_to(pack).as_posix()) == f.read_bytes()
assert hashlib.sha1(archive.read_bytes()).hexdigest() == (root/'resourcepack/AscendingGens-Pack.sha1.txt').read_text().strip()
refs = json.loads((root/'docs/references/art-direction/manifest.json').read_text())
assert len(refs) == 25
for ref in refs:
    assert hashlib.sha256((root/ref['file']).read_bytes()).hexdigest() == ref['sha256']
print('Pack bytes, SHA-1 and all 25 archived references verified.')
