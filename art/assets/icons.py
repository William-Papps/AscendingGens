"""Item and menu icons in 3D (replacing the inherited flat icons at the same paths in the abyssal namespace).

    py art/assets/icons.py [category ...]        # vouchers elixirs rings menu ui

vouchers: rank vouchers (an imperial edict scroll in the rank's colours; timed ranks carry an hourglass charm), perk
tickets, the ability box and the generator slot voucher. elixirs: the crate potions (calabash gourds in the reward's
colour). rings: the five ring kinds and their starred versions. menu: the 52 main menu buttons (menu_<id>).
Props come from props.py; sources in art/assets/icons/<category>/.
"""
import math
import os
import pathlib
import re
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = pathlib.Path(HERE).parents[1]
sys.path.insert(0, str(ROOT / "tools" / "objcubed"))
sys.path.insert(0, HERE)
from toolkit import ToolBuilder, ICON     # noqa: E402
import props as P                         # noqa: E402
from props import Sub, tone, GOLD, SILVER, JADE, WHITE_JADE, RED, GLOW, PAPER, LACQUER, DARKWOOD, BRONZE  # noqa: E402
from forge import G, M, NIGHT             # noqa: E402

PACK = ROOT / "resourcepack" / "pack"
sys.path.insert(0, str(ROOT / "art" / "ui"))
import menu_icons                         # noqa: E402
OUT = os.path.join(HERE, "icons")
DONE = []

# currencies: Spirit Stones (money), Qi (tokens), Spirit Pearls (pearls), Soul Shards (shards), cultivation XP (xp)
CUR = {"money": "5EE6B0", "tokens": "6EC6FF", "pearls": "C9A0F0", "shards": "F27A9A", "xp": "F2C24E",
       "all": "FFF4D8"}


def glow(name, hexs):
    t = tone(name, hexs)
    return G(name + "_g", *("%02X%02X%02X" % c[:3] for c in (t.rim, t.light, t.base, t.shade, t.deep)))


def build(category, path, fn, size=128):
    if menu_icons.is_flat("abyssal", path):
        return                      # flat 16x16 menu pictures: art/ui/menu_icons.py
    t = ToolBuilder(path.replace("/", "_"), os.path.join(OUT, category), kind="icon", size=size)
    anim = fn(Sub(t), t)
    a, f = anim if anim else (None, 0)
    t.finish(PACK, "abyssal", path, animation=a, frames=f, display=ICON)
    DONE.append(path)


def ranks():
    text = (ROOT / "src" / "main" / "resources" / "store.yml").read_text(encoding="utf-8")
    body = text.split("\nranks:\n", 1)[1]
    return re.findall(r'^  ([a-z_]+):\n    name: "[^"]+"\n    colors: \["#([0-9A-Fa-f]{6})"(?:, "#([0-9A-Fa-f]{6})")?', body,
                      re.M)


# ====================================================================== vouchers
def vouchers():
    for rid, c1, c2 in ranks():
        ribbon = tone(f"rank_{rid}", (c2 or c1).upper())
        seal = tone(f"rank_{rid}_seal", c1.upper())
        for temp in (False, True):
            def fn(S, t, ribbon=ribbon, seal=seal, temp=temp):
                P.scroll(S, ribbon=ribbon, seal=seal, hourglass=temp)
            build("vouchers", ("voucher_temprank_" if temp else "voucher_rank_") + rid, fn)

    def tickets(S, t):
        for k in range(3):
            P.talisman(Sub(t, (-2.4 + 2.4 * k, -0.6 * k, -1.0 + 1.0 * k), 0.85), ink=tone("ticket_ink", "9A4AD8"),
                       key=f"ticket{k}", glow=True)
        return t.pulse([v[1] for k, v in t.keys.items() if k.startswith("ticket") and k.endswith("head")][:1], 0.4)
    build("vouchers", "voucher_perk_tickets", tickets)

    def abox(S, t):
        P.chest(S, body=tone("abox", "6A3AC8"), open_glow=glow("abox_glow", "FFB05A"))
        return t.pulse([v[1] for k, v in t.keys.items() if k == "chest_glow"], 0.45)
    build("vouchers", "voucher_ability_box", abox)

    def slots(S, t):
        P.generator(Sub(t, (-1.0, -1.0, 0), 0.8))
        S.box((4.6, 4.6, 4.0), (5.0, 1.6, 1.2), GLOW, "plus_h", emissive=True)
        S.box((4.6, 4.6, 4.0), (1.6, 5.0, 1.2), GLOW, "plus_v", emissive=True)
        return t.pulse([GLOW], 0.35)
    build("vouchers", "voucher_gen_slots", slots)


# ====================================================================== elixirs (crate potions)
def elixirs():
    for kind, col in CUR.items():
        liquid = glow(f"elixir_{kind}", col)

        def fn(S, t, liquid=liquid):
            return t.pulse([P.gourd(S, liquid)], 0.3)
        build("elixirs", f"crate_potion_{kind}", fn)


# ====================================================================== rings
def rings():
    for kind in ("money", "tokens", "pearls", "shards", "xp"):
        gem = glow(f"ringgem_{kind}", CUR[kind])
        for star in (False, True):
            def fn(S, t, gem=gem, star=star):
                P.ring(S, gem, metal=GOLD if star else SILVER, star=star)
                return t.pulse([gem, GLOW] if star else [gem], 0.35)
            build("rings", f"ring_{kind}" + ("_star" if star else ""), fn)


# ====================================================================== main menu buttons
def badge(t, fn, at=(4.2, -4.2, 4.0), s=0.42, **kw):
    fn(Sub(t, at, s), **kw)


MENU = {
    "abilities": lambda S, t: (P.talisman(S, ink=tone("abil", "F2A030"), glow=True), P.flame(Sub(t, (0, -1.0, 1.0), 0.4))),
    "afk": lambda S, t: (P.lotus_flower(S), S.cloud(S.tool, (3.6, 4.6, 0), 3.0, P.M("afk_cloud", "FFFFFF", "F6FAFF",
                                                                                   "E6EEF8", "C8D4E6", "98A8C0"), "afk_cloud", parts=3)),
    "armor": lambda S, t: armor_icon(S),
    "balances": lambda S, t: P.coin_stack(S, face=tone("bal", CUR["money"])),
    "boosters": lambda S, t: (P.gourd(S, glow("boost", "F2C24E")), P.arrow(Sub(t, (4.6, 3.6, 3.0), 0.4), direction=1)),
    "case": lambda S, t: P.chest(S, open_glow=glow("case_glow", "FFE0A0")),
    "close": lambda S, t: P.cross(S),
    "collector": lambda S, t: collector_icon(S),
    "commands": lambda S, t: P.scroll(S, ribbon=JADE),
    "compass": lambda S, t: P.compass(S),
    "cosmetic_ah": lambda S, t: P.scales(S),
    "cosmetics": lambda S, t: fan_icon(S),
    "crates": lambda S, t: P.chest(S, body=tone("crate", "3A6AC8")),
    "enchants": lambda S, t: (P.book(S, cover=tone("tech_book", "6A3AC8"), glow=True)),
    "farm": lambda S, t: (P.hoe(S), crop_badge(t)),
    "fish_game": lambda S, t: P.fish(S),
    "gamepasses": lambda S, t: pass_icon(S),
    "gen_shop": lambda S, t: (P.generator(Sub(t, (0, 0, 0), 0.8)), P.coin(Sub(t, (4.6, -4.6, 4.0), 0.4))),
    "gen_slots": lambda S, t: (P.generator(Sub(t, (-1.0, -1.0, 0), 0.8)), plus(t)),
    "is_help": lambda S, t: (P.book(S, cover=tone("help", "3A8AC8"))),
    "island": lambda S, t: P.island(S),
    "island_top": lambda S, t: P.trophy(S),
    "island_upgrades": lambda S, t: (P.pagoda(Sub(t, (-1.0, 0, 0), 0.9)), P.arrow(Sub(t, (4.8, 3.0, 3.0), 0.42), direction=1)),
    "lake": lambda S, t: lake_icon(S, t),
    "leaderboards": lambda S, t: P.podium(S),
    "level": lambda S, t: P.flame(S),
    "milestones": lambda S, t: P.banner(S, cloth=JADE),
    "mine": lambda S, t: (P.pickaxe(S), P.crystal(Sub(t, (-3.6, -3.0, 2.0), 0.45), tone("ore", "6EC6FF"))),
    "multi": lambda S, t: multi_icon(S, t),
    "my_gens": lambda S, t: P.generator(S),
    "next": lambda S, t: P.arrow(S, direction=1),
    "omnitool": lambda S, t: (P.pickaxe(S), P.hoe(Sub(t, (0, 0, -1.0), 1.0))),
    "pay": lambda S, t: (P.coin(S), P.arrow(Sub(t, (4.6, -4.6, 3.0), 0.4), direction=1)),
    "pets": lambda S, t: P.paw(S),
    "prestige": lambda S, t: P.star(S),
    "prestige_shop": lambda S, t: (P.star(Sub(t, (-1.0, 1.0, 0), 0.8)), P.coin(Sub(t, (4.6, -4.6, 4.0), 0.4))),
    "prev": lambda S, t: P.arrow(S, direction=-1),
    "ranks": lambda S, t: P.crown(S),
    "ring_forge": lambda S, t: (P.anvil(S), P.ring(Sub(t, (0, 3.4, 0), 0.4), glow("rf_gem", CUR["pearls"]))),
    "ring_zones": lambda S, t: (P.ring(Sub(t, (-1.0, 0.6, 0), 0.8), glow("rz_gem", CUR["tokens"])), P.compass(Sub(t, (4.4, -4.4, 3.0), 0.42))),
    "rings": lambda S, t: P.ring(S, glow("rings_gem", CUR["shards"]), metal=GOLD),
    "selector": lambda S, t: key_icon(S),
    "sell": lambda S, t: bag_icon(S),
    "sell_wands": lambda S, t: wand_icon(S),
    "shop": lambda S, t: P.lantern(S),
    "spawn": lambda S, t: P.gate(S),
    "store": lambda S, t: (P.crown(Sub(t, (0, -1.0, 0), 0.9), mat=GOLD, gem=tone("store_gem", "5EE6B0"))),
    "team": lambda S, t: (P.banner(Sub(t, (-2.6, 0, -1.0), 0.85), cloth=RED), P.banner(Sub(t, (2.6, -0.6, 1.0), 0.85), cloth=JADE)),
    "toggles": lambda S, t: (P.toggle(Sub(t, (0, 2.6, 0), 0.8), on=True), P.toggle(Sub(t, (0, -2.8, 0), 0.8), on=False)),
    "tutorial": lambda S, t: P.book(S, cover=tone("tut", "F2C24E")),
    "vaults": lambda S, t: P.chest(S, body=tone("vault", "6A7488"), trim=GOLD),
    "warps": lambda S, t: (P.gate(Sub(t, (0, 0.8, 0), 0.85)), S.cloud(S.tool, (0, -6.2, 2.4), 6.0, P.M("warp_cloud", "FFFFFF",
                                                                                                "F6FAFF", "E6EEF8", "C8D4E6", "98A8C0"), "warp_cloud", parts=4)),
}


def plus(t, at=(4.6, 4.6, 4.0)):
    S = Sub(t, at, 1.0)
    S.box((0, 0, 0), (5.0, 1.6, 1.2), GLOW, "plus_h", emissive=True)
    S.box((0, 0, 0), (1.6, 5.0, 1.2), GLOW, "plus_v", emissive=True)


def armor_icon(S):
    m = tone("menu_armor", "3FAE8A")
    S.box((0, 0, 0), (9.0, 10.0, 4.0), m, "cuirass", detail="lamellar", trim=GOLD)
    for sx in (1, -1):
        S.box((sx * 5.6, 3.6, 0), (3.6, 3.0, 4.6), m, "pauldron", rot=(0, 0, sx * -18), origin=(sx * 4.4, 3.6, 0),
              trim=GOLD, name=f"pauldron_{sx:+d}")
    S.box((0, -5.6, 0), (9.4, 1.4, 4.4), GOLD, "belt")
    S.gem(S.tool, (0, 1.0, 2.2), 1.8, GLOW, "heart_gem", rot=(0, 0, 45))


def collector_icon(S):
    S.disc(S.tool, (0, -2.0, 0), 5.6, 7.0, BRONZE, "cauldron", steps=3, facing="y", detail="engrave")
    S.disc(S.tool, (0, 1.8, 0), 6.0, 1.0, BRONZE, "cauldron_rim", steps=3, facing="y")
    S.disc(S.tool, (0, 2.0, 0), 5.0, 0.6, glow("cauldron_qi", "5EE6B0"), "cauldron_qi", steps=3, facing="y", emissive=True)
    for k, (x, z) in enumerate(((-3.0, 0), (3.0, 0), (0, 3.0))):
        S.box((x, -6.4, z), (1.2, 2.2, 1.2), BRONZE, "cauldron_leg", name=f"cauldron_leg_{k}")
    P.crystal(Sub(S.t, S.p((0, 4.4, 0)), 0.35 * S.s), tone("coll_crystal", "5EE6B0"), key="coll_crystal", n=3)


def fan_icon(S):
    paper = tone("fan_paper", "F7B2D4", accent="FFFFFF")
    for k in range(9):
        a = -60 + 15 * k
        S.box((0, 0, 0), (2.2, 12.0, 0.3), paper if k % 2 else tone("fan_paper2", "F2C8DA"), f"fan_rib{k % 2}",
              rot=(0, 0, a), origin=(0, -5.4, 0), detail="patina", name=f"fan_rib_{k}")
    S.box((0, -5.6, 0.4), (1.2, 1.2, 0.8), GOLD, "fan_pivot")
    S.box((0, -7.0, 0.4), (0.4, 2.0, 0.4), RED, "fan_tassel")


def crop_badge(t):
    S = Sub(t, (-3.4, -3.6, 2.0), 0.5)
    for k in range(3):
        S.box((-2.0 + 2.0 * k, 0, 0), (0.5, 9.0, 0.5), P.LEAFG, "stalk", name=f"stalk_{k}")
        S.box((-2.0 + 2.0 * k, 5.0, 0), (1.4, 3.0, 1.4), GOLD, "grain", name=f"grain_{k}", detail="weave")


def pass_icon(S):
    S.box((0, 0, 0), (10.0, 13.0, 0.8), GOLD, "pass", detail="engrave")
    S.box((0, 0, 0.5), (7.6, 10.4, 0.3), tone("pass_face", "3A2A6A"), "pass_face", detail="script")
    S.gem(S.tool, (0, 1.4, 0.8), 3.0, GLOW, "pass_gem", rot=(0, 0, 45))
    S.box((0, 5.8, 0.6), (3.0, 1.4, 0.5), GLOW, "pass_slot", emissive=True)


def lake_icon(S, t):
    S.disc(S.tool, (0, -4.6, 0), 7.0, 1.2, P.WATER, "lake_water", steps=3, facing="y", detail="patina")
    S.disc(S.tool, (0, -5.4, 0), 7.4, 0.8, P.STONE, "lake_rim", steps=3, facing="y")
    P.lotus_flower(Sub(t, (-2.0, 1.6, 0), 0.55))
    P.fish(Sub(t, (3.0, -2.8, 2.0), 0.35))


def multi_icon(S, t):
    P.flame(Sub(t, (0, 0, 0), 0.9))
    S.box((3.8, 3.8, 3.6), (4.6, 1.4, 1.0), GOLD, "x_a", rot=(0, 0, 45), emissive=True)
    S.box((3.8, 3.8, 3.6), (4.6, 1.4, 1.0), GOLD, "x_b", rot=(0, 0, -45), emissive=True)


def key_icon(S):
    S.crescent(S.tool, (-3.0, 3.0, 0), 3.0, 1.2, 1.2, GOLD, "key_bow", start=0, end=360, segs=10)
    S.box((1.0, -1.0, 0), (1.4, 10.0, 1.2), GOLD, "key_shaft", rot=(0, 0, 45), origin=(-1.0, 1.0, 0))
    S.box((3.4, -3.0, 0), (2.4, 1.0, 1.2), GOLD, "key_tooth", rot=(0, 0, 45), origin=(3.4, -3.0, 0))
    S.gem(S.tool, (-3.0, 3.0, 0.6), 1.8, glow("key_gem", "5EE6B0"), "key_gem", rot=(0, 0, 45))


def bag_icon(S):
    cloth = tone("bag", "C8483A")
    S.disc(S.tool, (0, -2.0, 0), 5.6, 8.0, cloth, "bag_body", steps=3, facing="y", detail="weave")
    S.disc(S.tool, (0, 2.4, 0), 2.4, 1.2, GOLD, "bag_tie", steps=2, facing="y")
    S.cone_plates(S.tool, (0, 5.6, 0), 3.0, -40, 6, 0.6, cloth, "bag_top")
    P.coin(Sub(S.t, S.p((0, -2.0, 5.6)), 0.42 * S.s), key="bag_coin")


def wand_icon(S):
    S.box((0, -1.0, 0), (1.0, 13.0, 1.0), DARKWOOD, "wand_shaft", rot=(0, 0, -35), origin=(0, 0, 0))
    S.gem(S.tool, (3.8, 5.4, 0), 3.0, glow("wand_gem", "5EE6B0"), "wand_gem", rot=(45, 45, 0))
    S.crescent(S.tool, (3.8, 5.4, 0), 2.6, 0.5, 0.5, GOLD, "wand_claw", start=180, end=360, segs=5)
    P.coin(Sub(S.t, S.p((-4.0, -4.2, 3.0)), 0.36 * S.s), key="wand_coin")


def menu():
    for mid, fn in MENU.items():
        def wrap(S, t, fn=fn):
            fn(S, t)
            used = {v[1] for v in t.keys.values()}
            anim = [m for m in used if m.name.endswith(("_g", "_g_s")) or m in (GLOW,)]
            return t.pulse(anim, 0.3) if anim else None
        build("menu", f"menu_{mid}", wrap)


CATS = {"vouchers": vouchers, "elixirs": elixirs, "rings": rings, "menu": menu}



# ====================================================================== ui.* registry icons (AscendingGens menus)
UI_REF = {   # hub and collection entries show the system's own 3D art
    "ui.hub.runes": "ascending:asset/rune/celestial/legendary", "ui.collection.runes": "ascending:asset/rune/qi/epic",
    "ui.hub.dao": "ascending:asset/dao/life", "ui.hub.companions": "ascending:asset/companion/celestial_fox",
    "ui.collection.companions": "ascending:asset/companion/celestial_fox",
    "ui.hub.mutations": "ascending:asset/mutation/celestial", "ui.collection.mutations": "ascending:asset/mutation/celestial",
    "ui.mutations.info": "ascending:asset/mutation/golden",
    "ui.hub.bloodlines": "ascending:asset/bloodline/azure_dragon",
    "ui.collection.bloodlines": "ascending:asset/bloodline/azure_dragon",
    "ui.bloodlines.info": "ascending:asset/bloodline/golden_phoenix",
    "ui.hub.artefacts": "ascending:asset/artefact/eye_of_heaven",
    "ui.collection.artefacts": "ascending:asset/artefact/eye_of_heaven",
    "ui.hub.constellations": "ascending:asset/constellation/divinity",
    "ui.companions.info": "ascending:asset/companion/spirit_serpent",
}


def lock_badge(t, at=(4.0, -4.0, 4.0), s=0.5):
    S = Sub(t, at, s)
    S.box((0, -1.6, 0), (5.0, 4.0, 2.0), GOLD, "lockb_body", detail="engrave")
    S.crescent(S.tool, (0, 0.4, 0), 1.8, 0.7, 0.7, GOLD, "lockb_shackle", start=0, end=180, segs=5)
    S.box((0, -1.8, 1.05), (0.7, 1.4, 0.15), P.INK, "lockb_hole")


def stone_seal(S, t, mat, glyph_glow=None, key="seal"):
    S.disc(S.tool, (0, 0, 0), 6.4, 1.6, mat, key, steps=3, detail="engrave")
    S.disc(S.tool, (0, 0, 0), 6.8, 1.0, GOLD if glyph_glow else P.STONE, key + "_rim", steps=3)
    if glyph_glow is not None:
        S.gem(S.tool, (0, 0, 1.2), 3.4, glyph_glow, key + "_core", rot=(0, 0, 45))


GREY = tone("ui_grey", "8A8E96")
DIM = tone("ui_dim", "5A5E6A")
VIOLET = glow("ui_violet", "B48CF5")
JADEG = glow("ui_jade", "5EE6B0")
GOLDG = glow("ui_gold", "F2C24E")


def locked(S, t):
    stone_seal(S, t, GREY)
    lock_badge(t, at=(0, -0.4, 1.6), s=0.95)


def unknown(S, t):
    stone_seal(S, t, DIM)
    S.cloud(S.tool, (0, 0.6, 1.4), 6.0, tone("ui_mist", "C8CCD8"), "mist", parts=4)


UI = {
    "ui.cultivation.stage.reached": lambda S, t: stone_seal(S, t, JADE, JADEG),
    "ui.cultivation.stage.current": lambda S, t: (stone_seal(S, t, tone("ui_cur", "F2D27A"), GOLDG),
                                                  S.crescent(S.tool, (0, 0, 1.4), 7.4, 0.5, 0.5, GLOW, "cur_ring",
                                                             start=0, end=360, segs=12, emissive=True)),
    "ui.cultivation.stage.locked": lambda S, t: stone_seal(S, t, GREY),
    "ui.cultivation.progress": lambda S, t: P.gourd(S, GOLDG),
    "ui.cultivation.path.reached": lambda S, t: P.lotus_flower(S),
    "ui.cultivation.path.locked": lambda S, t: P.lotus_flower(S, mat=tone("ui_lotus_grey", "A8ACB4")),
    "ui.common.close": lambda S, t: P.cross(S),
    "ui.common.back": lambda S, t: P.arrow(S, direction=-1, mat=SILVER),
    "ui.common.previous": lambda S, t: P.arrow(S, direction=-1),
    "ui.common.next": lambda S, t: P.arrow(S, direction=1),
    "ui.common.info": lambda S, t: P.book(S, cover=JADE),
    "ui.runes.info": lambda S, t: P.book(S, cover=tone("ui_runebook", "6A3AC8"), glow=True),
    "ui.runes.locked": locked, "ui.runes.undiscovered": unknown,
    "ui.runes.roll": lambda S, t: P.crystal(S, VIOLET, n=3),
    "ui.runes.roll_all": lambda S, t: P.crystal(S, VIOLET, n=5),
    "ui.runes.auto_on": lambda S, t: P.lantern(S, body=JADEG),
    "ui.runes.auto_off": lambda S, t: P.lantern(S, body=GREY),
    "ui.runes.upgrade.luck": lambda S, t: P.coin(S),
    "ui.runes.upgrade.bulk": lambda S, t: P.chest(S, body=tone("ui_bulk", "6A3AC8")),
    "ui.runes.upgrade.speed": lambda S, t: P.hourglass(S),
    "ui.runes.upgrade.mastery": lambda S, t: P.star(S),
    "ui.dao.info": lambda S, t: P.book(S, cover=tone("ui_daobook", "C8A040")),
    "ui.dao.locked": locked, "ui.mutations.locked": locked, "ui.mutations.undiscovered": unknown,
    "ui.bloodlines.locked": locked, "ui.bloodlines.unknown": unknown,
    "ui.companions.locked": locked, "ui.companions.unknown": unknown,
    "ui.artefacts.info": lambda S, t: P.book(S, cover=tone("ui_artbook", "C8483A"), glow=True),
    "ui.artefacts.locked": locked, "ui.artefacts.unknown": unknown,
    "ui.artefacts.lotus": lambda S, t: P.lotus_flower(S),
    "ui.hub.cultivation": lambda S, t: P.flame(S),
    "ui.hub.techniques": lambda S, t: P.book(S, cover=tone("ui_techbook", "6A3AC8"), glow=True),
    "ui.hub.locked": locked,
    "ui.constellations.info": lambda S, t: P.book(S, cover=NIGHT, glow=True),
    "ui.constellations.locked": locked,
    "ui.constellations.next": lambda S, t: P.star(S),
    "ui.constellations.dim": lambda S, t: P.star(S, mat=tone("ui_dimstar", "6A6E7A")),
    "ui.constellations.reset": lambda S, t: P.hourglass(S),
    "ui.techniques.info": lambda S, t: P.book(S, cover=tone("ui_techbook", "6A3AC8")),
    "ui.collection.score": lambda S, t: P.trophy(S),
    "ui.collection.evolved_techniques": lambda S, t: P.book(S, cover=tone("ui_evo", "C8A040"), glow=True),
    "ui.collection.claimed": lambda S, t: stone_seal(S, t, JADE, JADEG),
    "ui.collection.ready": lambda S, t: P.chest(S, open_glow=GOLDG),
    "ui.collection.locked": locked,
    "ui.hub.collection": lambda S, t: P.scroll(S, ribbon=JADE),
    "ui.hub.mastery": lambda S, t: P.trophy(S),
}


def ui():
    import forge
    for aid, fn in UI.items():
        def wrap(t, fn=fn):
            fn(Sub(t), t)
            used = {v[1] for v in t.keys.values()}
            anim = [m for m in used if m.name.endswith(("_g", "_g_s")) or m in (GLOW,)]
            return t.pulse(anim, 0.3) if anim else None
        forge.build(aid, "ui", wrap, size=128)
    forge.DONE.update(UI_REF)
    forge.write_registry()


CATS["ui"] = ui


# ====================================================================== other menu buttons (pets, rings, perks, gui, milestones, top)
def seal_btn(S, t, ok=True):
    m = JADE if ok else tone("btn_red", "C83A2A")
    S.disc(S.tool, (0, 0, 0), 6.2, 1.6, m, "sbtn", steps=3, detail="engrave")
    S.disc(S.tool, (0, 0, 0), 6.6, 1.0, GOLD, "sbtn_rim", steps=3)
    if ok:   # a check mark
        S.box((-1.6, -0.6, 1.0), (1.6, 4.0, 1.0), GLOW, "check_a", rot=(0, 0, 40), emissive=True)
        S.box((1.2, 0.6, 1.0), (1.6, 7.0, 1.0), GLOW, "check_b", rot=(0, 0, -35), emissive=True)
    else:
        P.cross(Sub(t, (0, 0, 1.0), 0.55), mat=GLOW)


def grey_of(fn):
    return lambda S, t: fn(S, t, grey=True)


def lantern_btn(S, t, on=True):
    P.lantern(S, body=glow("btn_lan", "F2C24E") if on else tone("btn_lan_off", "6A6E7A"))


def anvil_btn(S, t, glowing=True):
    P.anvil(S)
    if glowing:
        S.gem(S.tool, (0, 2.2, 0), 2.2, glow("btn_anvil", "FF9A4A"), "anvil_spark", rot=(45, 45, 0))


def gemstone(S, t, hexs, name):
    S.gem(S.tool, (0, 0, 0), 8.0, glow(name, hexs), name + "_stone", rot=(35, 45, 0))
    S.disc(S.tool, (0, -5.6, 0), 3.6, 0.8, GOLD, name + "_base", steps=2, facing="y")


RARITY_HEX = {"common": "C8CCD4", "uncommon": "6EE08A", "rare": "6EAAFF", "epic": "B47CF5", "legendary": "F2C24E",
              "mythic": "F25A6A", "huge": "FF9AE0"}

BUTTONS = {
    "petui_all_unlocked": lambda S, t: seal_btn(S, t), "petui_confirm": lambda S, t: seal_btn(S, t),
    "petui_cancel": lambda S, t: seal_btn(S, t, ok=False), "petui_close": lambda S, t: P.cross(S),
    "petui_clear": lambda S, t: P.cross(S, mat=SILVER), "petui_back": lambda S, t: P.arrow(S, direction=-1, mat=SILVER),
    "petui_next": lambda S, t: P.arrow(S, direction=1), "petui_prev": lambda S, t: P.arrow(S, direction=-1),
    "petui_anim_on": lambda S, t: lantern_btn(S, t), "petui_anim_off": lambda S, t: lantern_btn(S, t, False),
    "petui_show_on": lambda S, t: lantern_btn(S, t), "petui_show_off": lambda S, t: lantern_btn(S, t, False),
    "petui_delete": lambda S, t: P.flame(S, mat=glow("btn_del", "F25A3A")),
    "petui_delete_off": lambda S, t: P.flame(S, mat=tone("btn_del_off", "6A6E7A")),
    "petui_equip_best": lambda S, t: P.crown(S), "petui_forge": lambda S, t: anvil_btn(S, t),
    "petui_forged_on": lambda S, t: anvil_btn(S, t), "petui_forged_off": lambda S, t: anvil_btn(S, t, False),
    "petui_howto": lambda S, t: P.book(S, cover=JADE), "petui_luck": lambda S, t: P.coin(S),
    "petui_multi": lambda S, t: P.flame(S), "petui_below_multi": lambda S, t: P.flame(S, mat=tone("btn_low", "8A8E96")),
    "petui_pets": lambda S, t: P.paw(S), "petui_selector": lambda S, t: key_icon(S),
    "petui_slot_buy": lambda S, t: (P.coin(S), plus(t)), "petui_slots": lambda S, t: (P.paw(S), plus(t)),
    "petui_unequip_all": lambda S, t: (P.paw(S), P.cross(Sub(t, (4.2, -4.2, 3.0), 0.42))),
    "petui_unknown": lambda S, t: (P.paw(S, mat=tone("btn_unknown", "8A8E96"))),
    "petui_upgrades": lambda S, t: (P.star(Sub(t, (-1.0, -1.0, 0), 0.8)), P.arrow(Sub(t, (4.4, 4.0, 3.0), 0.4))),
    "ringui_auto": lambda S, t: lantern_btn(S, t), "ringui_best": lambda S, t: P.crown(S),
    "ringui_filter": lambda S, t: P.scales(S), "ringui_finder": lambda S, t: P.compass(S),
    "ringui_forge": lambda S, t: anvil_btn(S, t), "ringui_forge_off": lambda S, t: anvil_btn(S, t, False),
    "ringui_info": lambda S, t: P.book(S, cover=tone("btn_ringbook", "C8A040")),
    "ringui_none": lambda S, t: P.cross(S, mat=SILVER),
    "ringui_unequip": lambda S, t: (P.ring(S, glow("btn_ring", "F27A9A")), P.cross(Sub(t, (4.2, -4.2, 3.0), 0.42))),
    "ringui_zones": lambda S, t: (P.ring(Sub(t, (-1.0, 0.6, 0), 0.8), glow("btn_ringz", "6EC6FF")),
                                  P.compass(Sub(t, (4.4, -4.4, 3.0), 0.42))),
    "perkui_roll": lambda S, t: P.crystal(S, glow("btn_roll", "B48CF5"), n=4),
    "perkui_ticket": lambda S, t: P.talisman(S, ink=tone("btn_ticket", "9A4AD8"), glow=True),
    "perkui_ticket_gold": lambda S, t: P.talisman(S, paper=tone("btn_goldpaper", "F2D27A"), ink=RED, glow=True),
    "ability_dragon_fury": lambda S, t: __import__("techniques").dragon_head(Sub(t, (0, 0, -1.0), 0.8)),
    "ability_luck_of_the_sea": lambda S, t: (P.coin(S), __import__("techniques").moon_wave(Sub(t, (0, -3.0, 2.0), 0.45))),
    "ability_psycho_clone": lambda S, t: __import__("techniques").footprints(S),
    "ability_tidal_wave": lambda S, t: __import__("techniques").moon_wave(S),
    "ability_token_booster": lambda S, t: P.gourd(S, glow("btn_tok", "6EC6FF")),
    "ability_xp_booster": lambda S, t: P.gourd(S, glow("btn_xp", "F2C24E")),
    "gui_abilities": lambda S, t: P.talisman(S, ink=tone("abil", "F2A030"), glow=True),
    "gui_anim_on": lambda S, t: lantern_btn(S, t), "gui_anim_off": lambda S, t: lantern_btn(S, t, False),
    "gui_bell_on": lambda S, t: P.bell(S), "gui_bell_off": lambda S, t: P.bell(S, muted=True),
    "gui_cat_help": lambda S, t: P.book(S, cover=tone("help", "3A8AC8")), "gui_cat_island": lambda S, t: P.island(S),
    "gui_cat_progress": lambda S, t: P.star(S), "gui_cat_rings": lambda S, t: P.ring(S, glow("cat_ring", "F27A9A")),
    "gui_cat_shop": lambda S, t: P.lantern(S), "gui_cat_style": lambda S, t: fan_icon(S),
    "gui_cat_tool": lambda S, t: P.pickaxe(S), "gui_cat_travel": lambda S, t: P.gate(S),
    "gui_confirm": lambda S, t: seal_btn(S, t), "gui_keys": lambda S, t: key_icon(S),
    "gui_keys_on": lambda S, t: (key_icon(S), S.gem(S.tool, (4.0, -4.0, 2.0), 2.0, GLOW, "keys_on")),
    "gui_perk_index": lambda S, t: P.book(S, cover=tone("perkbook", "6A3AC8")),
    "gui_perks": lambda S, t: P.talisman(S, ink=tone("perk_ink", "9A4AD8"), glow=True),
    "gui_roll_max": lambda S, t: P.star(S), "gui_selector_key": lambda S, t: key_icon(S),
    "ms_cat_farming": lambda S, t: __import__("techniques").sheaf(S), "ms_cat_fishing": lambda S, t: P.fish(S),
    "ms_cat_mining": lambda S, t: P.pickaxe(S), "ms_cat_prestige": lambda S, t: P.star(S),
    "ms_claim_all": lambda S, t: P.chest(S, open_glow=GLOW), "ms_credits": lambda S, t: P.coin(S),
    "ms_overview": lambda S, t: P.scroll(S, ribbon=JADE),
    "istop_info": lambda S, t: P.book(S, cover=JADE), "istop_money": lambda S, t: P.coin_stack(S, face=tone("bal", CUR["money"])),
    "istop_overall": lambda S, t: P.trophy(S), "istop_pearls": lambda S, t: gemstone(S, t, CUR["pearls"], "top_pearl"),
    "istop_tokens": lambda S, t: gemstone(S, t, CUR["tokens"], "top_token"), "istop_refresh": lambda S, t: P.hourglass(S),
}
MS_EMBLEM = {"farming": lambda t: __import__("techniques").sheaf(Sub(t, (3.8, -3.8, 2.4), 0.42)),
             "fishing": lambda t: P.fish(Sub(t, (3.8, -3.8, 2.4), 0.36)),
             "mining": lambda t: P.pickaxe(Sub(t, (3.8, -3.8, 2.4), 0.42)),
             "prestige": lambda t: P.star(Sub(t, (3.8, -3.8, 2.4), 0.42))}
for _c, _e in MS_EMBLEM.items():
    BUTTONS[f"ms_done_{_c}"] = lambda S, t, e=_e: (seal_btn(S, t), e(t))
    BUTTONS[f"ms_ready_{_c}"] = lambda S, t, e=_e: (P.chest(S, open_glow=GLOW), e(t))
for _r, _h in RARITY_HEX.items():
    BUTTONS[f"petui_rarity_{_r}"] = lambda S, t, h=_h, r=_r: gemstone(S, t, h, f"rar_{r}")

# perk cards: a medallion by family, its emblem by what the perk is about
PERK_FAMILY = [("rod", ("hook", "angler", "bait", "line", "net", "siren", "oyster", "pearl", "ocean", "tid", "kraken",
                        "leviathan", "poseidon", "sea", "coral", "current")),
               ("hoe", ("harvest", "soil", "thumb", "fields", "bloom", "orchard", "farmer", "bountiful", "market",
                        "reaper")),
               ("pickaxe", ())]
PERK_EMBLEM = [(("hook",), "double_hook"), (("net",), "net_cast"), (("siren", "song"), "siren_song"),
               (("pearl", "oyster"), "credit_pearl"), (("leviathan", "kraken"), "leviathans_call"),
               (("heart_of_ocean", "poseidon", "tide", "tidal", "tsunami", "current", "sea", "coral"), "moon_tide"),
               (("angler", "bait", "line"), "feeding_frenzy"), (("harvest", "reaper"), "combine_harvester"),
               (("moon",), "harvest_moon"), (("soil", "thumb", "bloom", "fertile"), "fertilizer"),
               (("fields", "golden", "bountiful", "orchard", "farmer"), "golden_harvest"),
               (("market", "pocket", "riches", "hoard", "change"), "pirates_booty"),
               (("blast", "shockwave", "charge", "strike"), "overcharge"), (("swing", "arc"), "sweep"),
               (("vein", "pebble", "grit", "twin"), "credit_finder"), (("focus",), "echo"),
               (("lucky", "charm", "luck"), "jade_fortune"), (("token",), "token_seedling")]


def perk_cards():
    import techniques as T
    names = sorted(p.stem for p in (PACK / "assets" / "abyssal" / "items").glob("perk_*.json"))
    for name in names:
        pid = name[5:]
        fam = next(f for f, keys in PERK_FAMILY if not keys or any(k in pid for k in keys))
        tech = next((tch for keys, tch in PERK_EMBLEM if any(k in pid for k in keys)), "qi_gathering")
        emblem = T.EMBLEM[tech][0]

        def fn(S, t, fam=fam, emblem=emblem):
            T.medallion(t, fam)
            E = Sub(t, (0, 0, 0.8), 0.62)
            emblem(E, E)
            used = {v[1] for v in t.keys.values()}
            a = [m for m in used if m.name.endswith(("_g", "_g_s")) or m in (GLOW,)]
            return t.pulse(a, 0.3) if a else None
        build("perks", name, fn)


def buttons():
    for name, fn in BUTTONS.items():
        def wrap(S, t, fn=fn):
            fn(S, t)
            used = {v[1] for v in t.keys.values()}
            a = [m for m in used if m.name.endswith(("_g", "_g_s")) or m in (GLOW,)]
            return t.pulse(a, 0.3) if a else None
        build("buttons", name, wrap)


CATS["buttons"] = buttons
CATS["perks"] = perk_cards


# ====================================================================== enchant icons (ench_*)
KEY_HEX = {"common": "C8CCD4", "rare": "6EAAFF", "epic": "B47CF5", "legendary": "F2C24E", "abyssal": "5EE6B0"}
ENCH_EMBLEM = [(("keys",), "KEY"), (("momentum",), "ARROW"),
               (("wisdom", "scholar", "sage", "knowledge", "experienced", "enlighten"), "BOOK"),
               (("jackpot", "booty", "hoard", "market", "merchant", "coin", "cash", "value"), "pirates_booty"),
               (("ruby",), "ruby_greed"), (("token",), "token_seedling"), (("credit",), "credit_finder"),
               (("explosive", "blast", "detonate", "depth", "seismic", "tremor", "overload", "surge"), "overcharge"),
               (("shockwave",), "echo"), (("sweep", "scythe", "reaper", "whirlwind", "tractor", "plow", "trawler"), "sweep"),
               (("hook", "lure", "bite", "chum", "catch"), "double_hook"), (("net",), "net_cast"),
               (("siren",), "siren_song"), (("leviathan", "kraken", "abyssal_call"), "leviathans_call"),
               (("sunken", "treasure"), "sunken_chest"), (("pearl",), "credit_pearl"),
               (("tide", "tsunami", "monsoon", "riptide", "whirlpool", "current", "poseidon", "geyser", "rain"), "moon_tide"),
               (("harvest", "crop", "orchard", "grove", "field"), "golden_harvest"),
               (("bloom", "blossom", "growth", "sprout", "seed", "root", "overgrowth", "thumb", "gaia"), "fertilizer"),
               (("lucky", "fortune"), "jade_fortune"), (("demeter",), "demeters_gift"), (("frenzy",), "feeding_frenzy"),
               (("greed", "finder", "vein", "gem", "gold", "abyssal"), "credit_finder")]


def ench_family():
    text = (ROOT / "src" / "main" / "resources" / "enchants.yml").read_text(encoding="utf-8")
    fam = {}
    for mode in ("pickaxe", "hoe", "rod"):
        body = re.split(r"\n[a-z_]+:\n", text.split(f"\n{mode}:\n", 1)[1], maxsplit=1)[0]
        for m in re.finditer(r"^  - \{id: ([a-z_]+),", body, re.M):
            fam[m.group(1)] = mode
    return fam


def enchants():
    import techniques as T
    fam_of = ench_family()
    names = sorted(p.stem for p in (PACK / "assets" / "abyssal" / "items").glob("ench_*.json"))
    for name in names:
        eid = name[5:]
        if eid in fam_of or eid.endswith(("_ready", "_max", "_locked")):
            continue        # the enchants in enchants.yml have flat 16x16 shop icons: art/ui/enchant_icons.py
        fam = fam_of.get(eid) or ("rod" if any(k in eid for k in PERK_FAMILY[0][1] + ("catch", "fish", "lure", "bite",
                                                                                         "chum", "trawler", "angler"))
                                  else "hoe" if any(k in eid for k in PERK_FAMILY[1][1] + ("crop", "seed", "grow",
                                                                                           "plow", "tractor", "scythe",
                                                                                           "sprout", "root", "farm"))
                                  else "pickaxe")
        kind = next((e for keys, e in ENCH_EMBLEM if any(k in eid for k in keys)), "qi_gathering")

        def fn(S, t, fam=fam, kind=kind, eid=eid):
            T.medallion(t, fam)
            E = Sub(t, (0, 0, 0.8), 0.62)
            if kind == "KEY":
                rar = next((r for r in KEY_HEX if r in eid), "common")
                T.P_key(E, glow("ench_key_" + rar, KEY_HEX[rar]))
            elif kind == "ARROW":
                P.arrow(E, mat=GOLD)
            elif kind == "BOOK":
                P.book(E, cover=tone("ench_book", "6A3AC8"), glow=True)
            else:
                T.EMBLEM[kind][0](E, E)
            used = {v[1] for v in t.keys.values()}
            a = [m for m in used if m.name.endswith(("_g", "_g_s")) or m in (GLOW,)]
            return t.pulse(a, 0.3) if a else None
        build("enchants", name, fn)


CATS["enchants"] = enchants


# ====================================================================== ring zones (ringzone_1..18, ringzone_locked)
ZONE_GEMS = ["C8CCD4", "6EE08A", "5EE6B0", "6EC6FF", "6EAAFF", "B48CF5", "C9A0F0", "F27A9A", "F25A6A", "FF9A4A",
             "F2C24E", "FFE27A", "E6F6FF", "B4EEFF", "D8C8FF", "FFD6EA", "FFFFFF", "FFF4D8"]


def ringzones():
    stages = [tone("rz_stone", "8A8E96"), JADE, GOLD, tone("rz_crystal", "C4DEF8"), tone("rz_celestial", "DCC8FF")]
    for n in range(1, 19):
        def fn(S, t, n=n):
            base = stages[min(4, (n - 1) // 4)]
            S.disc(S.tool, (0, -5.6, 0), 6.0, 1.4, base, "rz_base", steps=3, facing="y", detail="engrave")
            S.disc(S.tool, (0, -4.0, 0), 3.6, 2.0, base, "rz_pillar", steps=3, facing="y")
            gem = glow(f"rz_gem_{n}", ZONE_GEMS[n - 1])
            P.ring(Sub(t, (0, 0.8, 0), 0.7), gem, metal=GOLD if n > 8 else SILVER, star=n >= 13)
            for k in range(min(6, (n + 2) // 3)):          # stars of progress around the base
                a = 360.0 * k / max(1, min(6, (n + 2) // 3)) + 30
                S.gem(S.tool, (5.4 * math.sin(math.radians(a)), -4.6, 5.4 * math.cos(math.radians(a))), 1.0, gem,
                      "rz_mark", name=f"rz_mark_{k}")
            return t.pulse([gem], 0.3)
        build("ringzones", f"ringzone_{n}", fn)

    def locked_fn(S, t):
        S.disc(S.tool, (0, -5.6, 0), 6.0, 1.4, tone("rz_grey", "6A6E7A"), "rz_base", steps=3, facing="y",
               detail="engrave")
        P.ring(Sub(t, (0, 0.8, 0), 0.7), tone("rz_grey_gem", "8A8E96"), metal=tone("rz_grey_metal", "9A9EA6"))
        S.box((0, -1.6, 5.4), (5.0, 4.0, 2.0), GOLD, "lock_body", detail="engrave")
        S.crescent(S.tool, (0, 0.4, 5.4), 1.8, 0.7, 0.7, GOLD, "lock_shackle", start=0, end=180, segs=5)
    build("ringzones", "ringzone_locked", locked_fn)


CATS["ringzones"] = ringzones


# ====================================================================== tribulation formation, rarity fish
def formation():
    import forge

    def fn(t):
        S = Sub(t)
        ink = glow("form_ink", "8EC8FF")
        S.crescent(S.tool, (0, 0, 0), 7.4, 0.6, 0.4, GOLD, "form_outer", start=0, end=360, segs=16)
        S.crescent(S.tool, (0, 0, 0), 5.6, 0.4, 0.4, ink, "form_mid", start=0, end=360, segs=14, emissive=True)
        S.crescent(S.tool, (0, 0, 0), 3.0, 0.4, 0.4, ink, "form_inner", start=0, end=360, segs=10, emissive=True)
        for k in range(8):           # eight trigram bars between the rings
            a = 45 * k
            for j in range(3):
                broken = (k >> j) & 1
                r = 6.2 + 0.0 * j
                x, y = (4.0 + 0.55 * j) * math.cos(math.radians(a)), (4.0 + 0.55 * j) * math.sin(math.radians(a))
                if broken:
                    for side in (-1, 1):
                        S.box((x + side * 0.45 * -math.sin(math.radians(a)), y + side * 0.45 * math.cos(math.radians(a)), 0),
                              (0.35, 0.7, 0.3), GLOW, "trigram", rot=(0, 0, a), emissive=True,
                              name=f"trigram_{k}_{j}_{side:+d}")
                else:
                    S.box((x, y, 0), (0.35, 1.7, 0.3), GLOW, "trigram", rot=(0, 0, a), emissive=True,
                          name=f"trigram_{k}_{j}")
        import techniques as T
        T.taiji(Sub(t, (0, 0, 0), 0.42))
        return t.pulse([ink, GLOW], 0.45)
    forge.build("fx.tribulation.formation", "fx", fn, size=128)
    forge.write_registry()


FISH_HEX = {"common": "A8B4A0", "uncommon": "6EE08A", "rare": "6EAAFF", "epic": "B47CF5", "legendary": "F2C24E",
            "mythic": "F25A6A", "divine": "FFF4D8", "secret": "3A3A5A"}


def rarity_fish():
    for k, (rar, hexs) in enumerate(FISH_HEX.items()):
        def fn(S, t, rar=rar, hexs=hexs, k=k):
            col = glow(f"fish_{rar}", hexs) if k >= 4 else tone(f"fish_{rar}", hexs)
            P.fish(S, col=col)
            if k >= 3:    # fancier fish: barbels and a fin crest
                S.box((5.8, -2.2, 1.0), (0.3, 0.3, 3.0), GOLD, "barbel", rot=(20, 30, 0))
                S.box((5.8, -2.2, -1.0), (0.3, 0.3, 3.0), GOLD, "barbel_l", rot=(-20, -30, 0))
            if k >= 5:
                S.crescent(S.tool, (0, 0, 0), 7.4, 0.4, 0.3, GLOW, "aura", start=0, end=360, segs=12, emissive=True)
            if rar == "secret":
                S.gem(S.tool, (6.4, 0.8, 0), 1.2, glow("fish_secret_eye", "B48CF5"), "secret_eye")
            return t.pulse([m for m in {v[1] for v in t.keys.values()} if m.name.endswith("_g") or m is GLOW], 0.35) \
                if k >= 4 or rar == "secret" else None
        build("fish", f"fish/{rar}", fn)


CATS["formation"] = formation
CATS["fish"] = rarity_fish


# ====================================================================== breakthrough pillar and seal
def breakthrough():
    import forge

    def pillar(t):
        S = Sub(t)
        core = glow("bt_core", "FFF6D8")
        S.box((0, 0, 0), (6.0, 16.0, 6.0), core, "bt_beam", rot=(0, 45, 0), emissive=True)
        S.box((0, 0, 0), (9.0, 16.0, 3.0), glow("bt_sheath", "FFE7A0"), "bt_sheath", emissive=True)
        S.box((0, 0, 0), (3.0, 16.0, 9.0), glow("bt_sheath", "FFE7A0"), "bt_sheath2", emissive=True)
        for k, y in enumerate((-6.0, -2.0, 2.0, 6.0)):
            for j in range(8):
                a = 45 * j + 22.5 * (k % 2)
                x, z = 5.6 * math.sin(math.radians(a)), 5.6 * math.cos(math.radians(a))
                S.box((x, y, z), (2.0, 0.3, 0.6), GLOW, "bt_rune", rot=(0, a + 90, 0), emissive=True,
                      name=f"bt_rune_{k}_{j}")
        return t.pulse([core, GLOW], 0.4)

    def seal(t):
        S = Sub(t)
        jade = glow("bt_seal_jade", "5EE6B0")
        S.disc(S.tool, (0, 0, -0.4), 7.2, 0.6, tone("bt_seal_stone", "3FAE8A", accent="FFFFFF"), "bt_disc", steps=3,
               detail="engrave")
        S.crescent(S.tool, (0, 0, 0), 7.4, 0.7, 0.5, GOLD, "bt_outer", start=0, end=360, segs=16)
        S.crescent(S.tool, (0, 0, 0), 5.0, 0.4, 0.4, jade, "bt_mid", start=0, end=360, segs=14, emissive=True)
        for k in range(8):
            a = 45 * k
            x, y = 6.2 * math.cos(math.radians(a)), 6.2 * math.sin(math.radians(a))
            S.box((x, y, 0.1), (0.6, 1.8, 0.4), GLOW, "bt_glyph", rot=(0, 0, a), emissive=True, name=f"bt_glyph_{k}")
        for k in range(8):
            S.box((0, 2.2, 0.2), (1.6, 3.6, 0.4), glow("bt_petal", "FFD6EA"), "bt_petal", rot=(0, 0, 45 * k),
                  origin=(0, 0, 0.2), emissive=True, name=f"bt_petal_{k}")
        S.gem(S.tool, (0, 0, 0.6), 2.0, GLOW, "bt_heart", rot=(0, 0, 45))
        return t.pulse([jade, GLOW], 0.4)
    forge.build("fx.breakthrough.pillar", "fx", pillar, size=128)
    forge.build("fx.breakthrough.seal", "fx", seal, size=128)
    forge.write_registry()


CATS["breakthrough"] = breakthrough


if __name__ == "__main__":
    for c in (sys.argv[1:] or list(CATS)):
        CATS[c]()
        print(c, "done")
    print(len(DONE), "icons")
