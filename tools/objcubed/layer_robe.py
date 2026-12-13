"""Gives a family's robe the layered front of the Stage B recipe (docs/MODELLING_STANDARDS.md): the outer robe opens down
the front onto a contrasting under-robe with metal edges, knee-length robe flaps front and back, under-robe trousers,
and roundels instead of stepped discs. Edits a family's build.py in place; run once per family, then review by eye.

    from layer_robe import layer
    layer("art/armour/x/build.py", under=("name", ("rim", "light", "base", "shade", "deep")), robe="WHITE", edge="GOLD")
"""
import re


def layer(path, under, robe, edge, flap=None, detail=None, trousers=True, under_var="UNDER"):
    s = open(path, encoding="utf-8").read()
    if f'"{"under_robe"}"' in s:
        raise SystemExit(f"{path}: already layered")
    if isinstance(under, str):
        under_var = under          # an existing material of the family
    else:
        name, ramp = under
        mat = f'{under_var} = Material("{name}", ' + ", ".join(f'_c("{h}")' for h in ramp) + ', kind="cloth")\n'
        s = s.replace("ROMAN = {", mat + "ROMAN = {", 1)
    m = re.search(r'\n(    s\.wrap\(B, BODY, 12\.3, 24\.1, [\d.]+, ' + robe + r', "robe"\)\n)(    add\(B, [^\n]*"lapel"[^\n]*\n)?', s)
    assert m, f"{path}: robe line"
    det = f', detail="{detail}"' if detail else ""
    block = f'''
    # the robe opens down the front onto the under-robe, edged in metal
    add(B, (-1.4, 12.3, -2.66), (1.4, 24.1, -2.56), {under_var}, "under_robe", hide=("south",){det})
    for sx in (-1, 1):
        add(B, (sx * 1.4 - 0.3, 12.3, -2.75), (sx * 1.4 + 0.3, 24.1, -2.55), {edge}, "robe_edge",
            name=f"robe_edge_{{sx:+d}}", hide=("south",))
'''
    robe_line = m.group(1)
    lapel = m.group(2) or ""
    lapel = lapel.replace("-2.78), (", "-2.88), (").replace("-2.75), (", "-2.85), (")
    s = s.replace(m.group(0), "\n" + robe_line + block.lstrip("\n") + lapel, 1)
    s = re.sub(r's\.disc\((B|W), \(([^)]*)\), ([^,]+), ([^,]+), ([A-Z_]+), ("[a-z_]+"), steps=3(?:, detail="[a-z]+")?\)',
               r's.roundel(\1, (\2), \3, \4, \5, \6)', s)
    sk = re.search(r'\n    add\(W, \((-?[\d.]+), ([\d.]+), (-[\d.]+)\), \(([\d.]+), ([\d.]+), (-[\d.]+)\), [A-Z_]+, "skirt_front", '
                   r'rot=\(([^)]*)\), origin=\(([^)]*)\)', s)
    if sk:
        # the family has its own skirt: an under-robe panel down its centre instead of robe flaps
        y1, y2, zf = float(sk.group(2)), float(sk.group(5)), float(sk.group(3))
        end = s.index("\n", s.index(")", sk.end()) )
        while not s[end + 1:].startswith("    ") or s[end + 1:].startswith("        "):
            end = s.index("\n", end + 1)
        panel = (f'\n    # the under-robe continues down the skirt\n'
                 f'    add(W, (-1.2, {y1 + 0.2:.1f}, {zf - 0.17:.2f}), (1.2, {y2:.1f}, {zf - 0.01:.2f}), {under_var}, "skirt_panel", '
                 f'rot=({sk.group(7)}), origin=({sk.group(8)}),\n        hide=("south",))')
        s = s[:end] + panel + s[end:]
        flap = False
    w = re.search(r'\n(    s\.wrap\(W, BODY, [\d.]+, [\d.]+, 0\.(?:55|6), ([A-Z_]+), "(belt|sash)"[^\n]*)', s)
    assert w, f"{path}: belt line"
    f = flap or robe
    flaps = "" if flap is False else f'''
    # knee-length robe flaps over the under-robe
    add(W, (-3.6, 4.6, -2.7), (3.6, 12.3, -2.4), {f}, "robe_front", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-1.3, 4.6, -2.8), (1.3, 12.3, -2.55), {under_var}, "robe_front_inner", rot=(-5, 0, 0), origin=(0, 12.3, -2.55),
        hide=("south",))
    add(W, (-3.6, 4.4, 2.4), (3.6, 12.3, 2.7), {f}, "robe_back", rot=(6, 0, 0), origin=(0, 12.3, 2.55), hide=("north",))'''
    s = s.replace(w.group(0), flaps + "\n" + w.group(1).replace(" 0.55,", " 0.6,"), 1)
    if trousers is True or isinstance(trousers, str):
        s = re.sub(r's\.wrap\(RL, LEG_R, 4\.3, 12\.0, 0\.3, [A-Z_]+, "trousers"',
                   f's.wrap(RL, LEG_R, 4.3, 12.0, 0.3, {trousers if isinstance(trousers, str) else under_var}, "trousers"', s, 1)
    open(path, "w", encoding="utf-8").write(s)
