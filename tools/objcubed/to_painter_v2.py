import re, sys, pathlib
RULES = [
    ("glow", r"glow|_eye|lightning|comet|flame|fire|storm_core|nebula|void_shard|spirit_|dragon_pearl|star$|^star|sky_gem|wind_gem|lantern_glow|amber_eye"),
    ("metal", r"gold|bronze|silver|steel|iron|chain|verdigris"),
    ("jade", r"jade|crystal|^ice|moonstone|frost_white|qilin_jade|amber"),
    ("paper", r"paper|scroll"),
    ("wood", r"wood|bark|bamboo|cane"),
    ("stone", r"slate|clay|^moss"),
    ("cloth", r"cloth|linen|silk|robe|wrap|twine|rope|tassel|cord|straw|fur|feather|ink|lavender|maroon|midnight|crimson$|warden|saffron|plum|deep_blue|navy|violet|umber|cloud|sky|azure|blossom|petal|leaf|herb|wind_white|sect_white|imperial_white|moon_white|grip|green|red_cloth"),
]
def kind(name):
    for k, rx in RULES:
        if re.search(rx, name):
            return k
    return "lacquer"
for p in sys.argv[1:]:
    f = pathlib.Path(p)
    s = f.read_text(encoding="utf-8")
    if "kind=" in s:
        continue
    def sub(m):
        line = m.group(0)
        name = m.group(1)
        return line[:-1] + f', kind="{kind(name)}")'
    # single-line Material(...) definitions (possibly spanning two lines): match up to the closing paren at line end
    s2 = re.sub(r'Material\("([a-z_0-9]+)",[^\n]*?(?:\n[^\n]*?)?\)(?=\s*(?:#.*)?\n)', sub, s)
    s2 = s2.replace('detail="lamellar"', 'detail="plates"')
    f.write_text(s2, encoding="utf-8")
    print(f.parent.name, s2.count("kind="))
