"""Sculpt the Jade Cloud pickaxe as separate Java item model volumes."""
import json
from pathlib import Path

pack = Path(__file__).resolve().parents[2] / 'resourcepack/pack/assets/ascending'
model_file = pack / 'models/item/jade_cloud/pickaxe.json'
base = json.loads(model_file.read_text())
model_file = model_file.with_name('sculpted_pickaxe.json')
elements = []


def piece(name, x, y, z, width, height, depth, material, angle=0):
    """Each part uses its own paletted UV tile, shaded by the actual cube faces."""
    col, row = material % 4, material // 4
    uv = [col * 4, row * 4, col * 4 + 4, row * 4 + 4]
    value = {
        'name': name,
        'from': [x, y, z],
        'to': [round(x + width, 4), round(y + height, 4), round(z + depth, 4)],
        'faces': {side: {'texture': '#t', 'uv': uv} for side in ('north', 'south', 'east', 'west', 'up', 'down')},
    }
    if angle:
        value['rotation'] = {'origin': [x, y + height / 2, z + depth / 2], 'axis': 'z', 'angle': angle}
    elements.append(value)


piece('lacquer shaft', 6.9, 2.2, 7.25, 1.2, 10.25, 1.5, 0)
piece('rounded spine', 7.05, 2.35, 7.05, 0.9, 10.0, 1.9, 1)
for y in (3.65, 5.55, 7.45, 9.35):
    piece('raised grip winding', 6.8, y, 7.1, 1.4, 0.32, 1.8, 2, 22.5)
piece('lower brass collar', 6.55, 2.05, 6.85, 1.9, 0.6, 2.3, 2)
piece('jade pommel', 6.9, 0.96, 7.4, 0.95, 0.95, 1.2, 3, -45)
piece('suspended pommel pin', 7.35, 1.6, 7.55, 0.33, 0.7, 0.8, 2)
piece('bronze socket', 6.35, 10.95, 6.5, 2.3, 2.75, 3, 2)
piece('front jade seal', 6.8, 11.3, 6.16, 1.3, 1.3, 0.44, 3, 45)
piece('rear jade seal', 6.8, 11.3, 9.38, 1.3, 1.3, 0.44, 3, 45)
piece('counterweight mount', 4.9, 11.9, 7.05, 2.3, 1.15, 1.9, 2, 22.5)
piece('ivory counterweight', 3.05, 10.95, 7.35, 2.7, 1.01, 1.3, 4, 33)
piece('bevel under ivory', 2.95, 10.72, 7.65, 2.7, 0.35, 0.7, 5, 33)
for name, x, y, width, angle, thickness in [
    ('root', 8.05, 12.42, 3.4, -6, 2.0),
    ('elbow', 11.19, 12.14, 2.37, -23, 1.57),
    ('swept point', 13.25, 11.29, 2.31, -46, 1.1),
    ('tip', 14.76, 9.66, 1.37, -59, 0.65),
]:
    piece(name + ' jade core', x, y, 8 - thickness / 2, width, 1.28, thickness, 6, angle)
    piece(name + ' cutting bevel', x + 0.025, y + 0.74, 8 - thickness * 0.30, width - 0.02, 0.65,
          thickness * 0.60, 7, angle)

base['elements'] = elements
base['textures'] = {'t': 'ascending:item/jade_cloud/forge_materials', 'particle': '#t'}
model_file.write_text(json.dumps(base, indent=2) + '\n', encoding='utf-8')
item_file = pack / 'items/jade_cloud/sculpted_pickaxe.json'
item_file.write_text(json.dumps({'model': {'type': 'minecraft:model',
                                        'model': 'ascending:item/jade_cloud/sculpted_pickaxe'}},
                                indent=2) + '\n', encoding='utf-8')

# Native RGBA palette tiles, separated from the concept sprite's silhouette.
import struct
import zlib

palette = (
    (0x171a21, 0x242936, 0x353b48), (0x242936, 0x343d4b, 0x454e61),
    (0x76512f, 0xc3914c, 0xf1ce81), (0x1a695f, 0x41ba91, 0xa8ffcf),
    (0xb19a67, 0xe2d5ac, 0xfff3d5), (0x74654e, 0xa9956e, 0xd1bd8d),
    (0x124a42, 0x227662, 0x4aad87), (0x28765f, 0x56c7a1, 0xaaf5cd),
)
rows = bytearray()
for y in range(16):
    rows.append(0)
    for x in range(16):
        index = x // 4 + 4 * (y // 4)
        rgb = palette[index][2 if x % 4 == 0 else 0 if x % 4 == 3 else 1] if index < len(palette) else 0
        rows.extend(struct.pack('>I', (rgb << 8) | (255 if index < len(palette) else 0)))


def chunk(kind, data):
    return struct.pack('>I', len(data)) + kind + data + struct.pack('>I', zlib.crc32(kind + data))


texture = pack / 'textures/item/jade_cloud/forge_materials.png'
texture.write_bytes(b'\x89PNG\r\n\x1a\n'
                    + chunk(b'IHDR', struct.pack('>IIBBBBB', 16, 16, 8, 6, 0, 0, 0))
                    + chunk(b'IDAT', zlib.compress(rows))
                    + chunk(b'IEND', b''))
print(f'Sculpted Jade Cloud pickaxe: {len(elements)} separately modeled components.')
