"""Flat 16x16 icons for every ordinary menu: main menu, crates, pets, milestones, rings, Ascension systems.

    py art/ui/menu_icons.py            # write textures, models and item definitions into resourcepack/pack
    py art/ui/menu_icons.py sheet      # only render the review sheets (run/previews/menu-icons-*.png)

Every menu icon is one line in ICONS below: pack item -> picture. A picture is
    mc:<item>            the vanilla item, exactly as the game draws it
    <grid>               a drawing from menu_grids.txt, pet_grids.txt or enchant_grids.txt in its own colours
    <grid>:a,b,c         the same drawing in other colour ramps (enchant_icons.RAMPS)
then any of  +<grid>     a badge or second layer on top        #<text>   pixel digits in the corner
             =<n>/<m>    a progress bar along the bottom       ~         grey and dark (not available yet)
Items in WORLD keep their 3D model in the world and use the flat picture only inside menus.
"""
import json
import pathlib
import re
import sys

from PIL import Image, ImageDraw

sys.dont_write_bytecode = True
sys.path.insert(0, str(pathlib.Path(__file__).resolve().parent))
import enchant_icons as E     # noqa: E402

ASSETS = E.ROOT / "resourcepack" / "pack" / "assets"
E.RAMPS.update({
    "moss":   ("1c2410", "485628", "6d7f38", "9aab54", "cbd88a"),
    "lilac":  ("33305a", "7d78b4", "aaa6dc", "d2d0f4", "f7f5ff"),
    "ink":    ("0c0e18", "262a3c", "40465e", "666e8c", "a2abc8"),
    "brown":  ("24120a", "54301a", "7a4a28", "a06c3e", "cc9a66"),
    "white":  ("3b4256", "a4b0c8", "d3dbe9", "f2f5fb", "ffffff"),
})


def vanilla(name):
    import zipfile
    import os
    global _JAR
    if "_JAR" not in globals():
        _JAR = zipfile.ZipFile(pathlib.Path(os.environ["APPDATA"]) / ".minecraft/versions/1.21.11/1.21.11.jar")
    return json.loads(_JAR.read(f"assets/minecraft/items/{name}.json"))["model"]


# ==================================================================================================== pets
PETS = {
    # Village Pond
    "cod": "pet_fish:stone,bone", "salmon": "pet_fish:steel,ice", "tadpole": "pet_tadpole", "frog": "pet_frog",
    "tropical_fish": "pet_koi", "turtle": "pet_turtle:jade,leaf",
    # Spirit Spring
    "barnacle": "pet_wisp", "hermit_crab": "pet_crab", "starfish": "pet_sprite_flower:orange,bone",
    "sea_urchin": "pet_hedgehog", "anemone": "pet_sprite_flower", "octopus": "pet_ink:ink,qi",
    # Bamboo Grove
    "squid": "pet_mouse", "pufferfish": "pet_bird", "kelp_sprite": "pet_sprite_leaf", "sea_pickle": "pet_firefly",
    "glow_squid": "pet_mantis", "axolotl": "pet_panda",
    # Moonlit Meadow
    "grass_shrimp": "pet_cricket", "pipefish": "pet_serpent", "seahorse": "pet_butterfly", "cuttlefish": "pet_deer:white,bone",
    "dugong": "pet_stag:lilac,white,gold", "manatee": "pet_rabbit",
    # Peach Blossom
    "tube_critter": "pet_beetle", "brain_blob": "pet_puff", "bubble_buddy": "pet_wisp:gold", "fire_fan": "pet_moth",
    "horn_snail": "pet_monkey", "reef_dolphin": "ench_siren_song:pink,bone",
    # Jade Vein
    "oyster": "pet_imp", "giant_clam": "pet_beetle:purple,ink", "pearl_snail": "pet_snail", "nacre_crab": "pet_crab:ice",
    "pearl_diver": "pet_golem", "pearl_eel": "pet_serpent:lilac,qi,red",
    # Willow River
    "lily_frog": "pet_toad", "duckling": "pet_duck", "otter": "pet_otter", "mud_crab": "pet_crab:orange",
    "flamingo": "pet_heron", "pelican": "pet_crane",
    # Misty Marsh
    "mudskipper": "pet_newt", "fiddler_crab": "pet_scorpion:ink,fire", "archerfish": "pet_toad:purple,gold",
    "bog_turtle": "pet_turtle:moss,wood", "swamp_witch": "pet_hermit", "crocodile": "pet_cobra",
    # Fallen Sect
    "ship_rat": "pet_mouse:stone,pink", "pirate_parrot": "pet_bird:ink,ink,gold", "skeleton_mate": "pet_skull",
    "drowned_sailor": "pet_ghost", "ghost_captain": "pet_elder", "treasure_mimic": "pet_toad:gold,bone",
    # Cloud Peak
    "seagull": "pet_swallow:ink,bone,gold", "flying_fish": "pet_skyfish", "manta_ray": "pet_ray", "sea_lion": "pet_lion",
    "orca": "pet_bear", "blue_whale": "pet_eagle",
    # Thunder Peak
    "gale_gull": "pet_bird:qi,ice,gold", "hurricane_seas_thunder_eel": "pet_otter:gold,bone",
    "hurricane_seas_squall_shark": "pet_wolf", "cyclone_ray": "pet_hawk", "storm_whale": "pet_tiger",
    "tempest_drake": "pet_qilin:purple,gold",
    # Frozen Summit
    "krill": "pet_mote", "ice_fish": "pet_rabbit:ice,pink", "glacier_bay_penguin": "ench_siren_song:qi,white",
    "glacier_bay_walrus": "pet_ape", "glacier_bay_narwhal": "pet_stag:white,ice,ice", "polar_bear": "pet_tiger:white,ink,bone",
    # Celestial Palace
    "snailfish": "pet_star:gold", "amphipod": "pet_butterfly:purple,gold,bone", "sea_pig": "pet_hound",
    "trench_crab": "pet_turtle:purple,gold", "dumbo_octopus": "pet_phoenix", "trench_leviathan": "ench_abyssal_surge:gold,red,jade",
}
HUGE = ("axolotl", "blue_whale", "crocodile", "manatee", "octopus", "pearl_eel", "pelican", "polar_bear", "reef_dolphin",
        "tempest_drake", "treasure_mimic", "trench_leviathan", "turtle")
EGGS = {"shallows": "stone,qi", "tide_pool": "ice,qi", "kelp_forest": "leaf,wood", "seagrass_meadow": "lilac,white",
        "coral_reef": "pink,white", "pearl_bed": "jade,bone", "lagoon": "teal,gold", "mangrove_swamp": "moss,purple",
        "shipwreck": "bone,red", "open_ocean": "white,qi", "hurricane_seas": "purple,gold", "glacier_bay": "qi,white",
        "hadal_trench": "gold,red"}

# ==================================================================================================== abyssal:*
KEY = "ench_pickaxe_common_keys"
KEYS = {"common": "steel", "rare": "qi", "epic": "purple", "legendary": "gold", "abyssal": "teal", "monthly": "red"}
REWARD = {"money": "jade", "tokens": "qi", "pearls": "purple", "shards": "pink", "xp": "gold", "all": "fire"}
RANKS = {"disciple": "steel", "adept": "leaf", "elder": "qi", "sage": "purple", "saint": "gold", "emperor": "red"}
RARITY = {"common": "stone", "uncommon": "leaf", "rare": "qi", "epic": "purple", "legendary": "gold", "mythic": "red",
          "universal": "teal", "huge": "pink", "divine": "ice", "secret": "ink"}
STAR = "shop_prestige"

ICONS = {
    # ---- main menu
    "menu_warps": "mc:compass", "menu_spawn": "m_gate", "menu_mine": "shop_tab_pickaxe", "menu_farm": "mc:wheat",
    "menu_lake": "mc:fishing_rod", "menu_afk": "m_moon_z", "menu_island": "mc:grass_block",
    "menu_island_upgrades": "mc:grass_block+shop_badge_ready", "menu_gen_shop": "mc:hopper", "menu_my_gens": "mc:blast_furnace",
    "menu_collector": "mc:chest", "menu_sell": "m_bag", "menu_gen_slots": "mc:blast_furnace+b_plus", "menu_team": "m_people",
    "menu_omnitool": "shop_tab_pickaxe", "menu_enchants": "mc:enchanted_book", "menu_selector": "mc:spyglass",
    "menu_abilities": "mc:blaze_powder", "menu_pets": "ench_hoe_common_keys:orange", "menu_armor": "mc:iron_chestplate",
    "menu_sell_wands": "mc:blaze_rod", "menu_level": "mc:experience_bottle", "menu_prestige": STAR, "menu_prestige_shop": "m_crown",
    "menu_multi": "m_times", "menu_milestones": "m_scroll", "menu_crates": KEY, "menu_boosters": "m_potion",
    "menu_shop": "mc:emerald", "menu_store": "ench_credit_finder", "menu_ranks": "mc:name_tag", "menu_gamepasses": "m_ticket:gold,bone",
    "menu_pay": "m_coins", "menu_balances": "m_bag:wood,gold", "menu_vaults": "mc:ender_chest", "menu_cosmetics": "mc:armor_stand",
    "menu_cosmetic_ah": "ench_demolition:wood,wood", "menu_case": "m_gift", "menu_leaderboards": "m_trophy",
    "menu_island_top": "m_podium", "menu_tutorial": "mc:oak_sign", "menu_toggles": "m_gear", "menu_fish_game": "ench_double_hook",
    "menu_commands": "mc:writable_book", "menu_is_help": "mc:knowledge_book", "menu_rings": "m_ring", "menu_ring_zones": "mc:ender_eye",
    "menu_ring_forge": "mc:anvil", "menu_prev": "m_left", "menu_next": "m_right", "menu_close": "m_close", "menu_compass": "mc:compass",
    # ---- perks and shared buttons
    "gui_abilities": "mc:blaze_powder", "gui_anim_on": "mc:clock", "gui_anim_off": "mc:clock+b_cross", "gui_bell_on": "mc:bell",
    "gui_bell_off": "mc:bell+b_cross", "gui_confirm": "m_check", "gui_perk_index": "mc:book", "gui_perks": "mc:emerald",
    "gui_roll_max": "m_ticket:gold,bone+b_plus", "gui_selector_key": "m_info", "gui_keys": KEY, "gui_keys_on": KEY,
    "gui_pity_ready": STAR, "gui_dot_on": "m_dot:jade", "gui_dot_off": "m_dot:stone",
    "perkui_ticket": "m_ticket", "perkui_ticket_gold": "m_ticket:gold,bone", "perkui_roll": "m_ticket+b_plus",
    "perkui_pointer_down": "shop_buy_max", "perkui_pointer_up": "shop_buy_max", "perkui_light_off": "m_dot:ink",
    "ability_dragon_fury": "ench_abyssal_surge", "ability_luck_of_the_sea": "ench_rod_common_keys", "ability_psycho_clone": "m_people:purple,lilac,bone",
    "ability_tidal_wave": "ench_moon_tide", "ability_token_booster": "ench_token_greed", "ability_xp_booster": "mc:experience_bottle",
    # ---- crates
    "voucher_ability_box": "m_gift:purple,gold", "voucher_gen_slots": "mc:blast_furnace+b_plus", "voucher_perk_tickets": "m_ticket",
    # ---- pets
    "petui_pets": "ench_hoe_common_keys:orange", "petui_slots": "ench_hoe_common_keys:orange", "petui_slot_empty": "m_plus",
    "petui_slot_locked": "m_lock", "petui_slot_buy": "m_lock:gold,gold", "petui_prev": "m_left", "petui_next": "m_right",
    "petui_back": "m_left", "petui_close": "m_close", "petui_cancel": "m_close", "petui_confirm": "m_check", "petui_clear": "m_refresh",
    "petui_show_on": "m_eye", "petui_show_off": "m_eye~", "petui_equip_best": "m_crown", "petui_upgrades": "shop_buy",
    "petui_multi": "m_times", "petui_forge": "mc:anvil", "petui_unequip_all": "m_shield+b_cross", "petui_delete": "mc:lava_bucket",
    "petui_delete_off": "mc:bucket", "petui_below_multi": "mc:name_tag", "petui_anim_on": "mc:clock", "petui_anim_off": "mc:clock+b_cross",
    "petui_howto": "m_info", "petui_luck": "m_sun", "petui_selector": "m_egg", "petui_unknown": "m_question", "petui_all_unlocked": "m_trophy",
    "petui_forged_on": "mc:gold_ingot", "petui_forged_off": "mc:iron_ingot", "dragon_egg": None,
    # ---- milestones
    "ms_cat_mining": "shop_tab_pickaxe", "ms_cat_farming": "mc:wheat", "ms_cat_fishing": "mc:fishing_rod", "ms_cat_prestige": STAR,
    "ms_overview": "m_scroll", "ms_claim_all": "m_gift", "ms_credits": "ench_credit_finder",
    # ---- Domain Top
    "istop_info": "m_info", "istop_refresh": "m_refresh", "istop_overall": "m_podium", "istop_money": "m_bag",
    "istop_tokens": "ench_token_greed", "istop_pearls": "ench_ruby_greed",
    # ---- rings
    "ringui_auto": "m_refresh", "ringui_best": "m_crown", "ringui_filter": "mc:hopper", "ringui_finder": "mc:spyglass",
    "ringui_forge": "mc:anvil", "ringui_forge_off": "mc:damaged_anvil", "ringui_forge_slot": "m_ring~", "ringui_plus": "m_plus:orange", "ringui_arrow": "m_right", "ringui_info": "m_info",
    "ringui_none": "m_ring~", "ringui_slot_empty": "m_plus", "ringui_slot_locked": "m_lock", "ringui_unequip": "m_ring+b_cross",
    "ringui_zones": "mc:ender_eye", "ringzone_locked": "m_mountain~+shop_badge_locked",
}
ICONS.update({f"crate_key_{k}": f"{KEY}:{v}" for k, v in KEYS.items()})
ICONS.update({f"crate_potion_{k}": f"m_potion:{v},ice,wood" for k, v in REWARD.items()})
ICONS.update({f"ring_{k}": f"m_ring:gold,{REWARD[k]}" for k in ("money", "tokens", "pearls", "shards", "xp")})
ICONS.update({f"ring_{k}_star": f"m_ring:gold,{REWARD[k]}+shop_badge_max" for k in ("money", "tokens", "pearls", "shards", "xp")})
ICONS.update({f"voucher_rank_{k}": f"m_banner:{v},{'bone' if v in ('gold',) else 'gold'}" for k, v in RANKS.items()})
ICONS.update({f"voucher_temprank_{k}": f"m_banner:{v},{'bone' if v in ('gold',) else 'gold'}+b_clock" for k, v in RANKS.items()})
ICONS.update({f"gui_pity_{i}": f"m_ticket={i}/8" for i in range(9)})
ICONS.update({f"petui_rarity_{k}": f"m_dot:{v}" for k, v in RARITY.items() if k in ("common", "uncommon", "rare", "epic", "legendary", "mythic", "huge")})
ICONS.update({f"perkui_light_{k}": f"m_dot:{v}" for k, v in RARITY.items() if k in ("common", "uncommon", "rare", "epic", "legendary", "universal")})
ICONS.update({f"ms_ready_{c}": f"m_gift:{r},gold" for c, r in (("mining", "qi"), ("farming", "leaf"), ("fishing", "purple"), ("prestige", "red"))})
for c, src in (("mining", "shop_tab_pickaxe"), ("farming", "ench_golden_harvest"), ("fishing", "ench_double_hook"), ("prestige", STAR)):
    ICONS[f"ms_done_{c}"] = f"{src}+b_check"
    ICONS.update({f"ms_locked_{c}_{i}": f"{src}~={i}/8" for i in range(9)})
ICONS.update({f"istop_place_{i}": f"m_trophy:{('gold', 'steel', 'orange')[i - 1]},{('red', 'qi', 'red')[i - 1]}" if i <= 3
              else f"m_shield#{i}" for i in range(1, 13)})
ZONES = ["stone", "steel", "leaf", "jade", "teal", "qi", "ice", "lilac", "purple", "pink", "red", "orange", "fire", "gold", "moss", "bone", "white", "ink"]
ICONS.update({f"ringzone_{i}": f"m_mountain:{z},bone" for i, z in enumerate(ZONES, 1)})
# a perk card is the plain item its perks.yml line names
ICONS.update({f"perk_{k}": f"mc:{m.lower()}" for k, m in re.findall(
    r"(?m)^  (\w+):\s+\{name: .*?icon: (\w+)", (E.ROOT / "src/main/resources/perks.yml").read_text(encoding="utf-8"))})
ICONS.update({f"pet/{k}_icon": v for k, v in PETS.items()})
ICONS.update({f"pet/huge_{k}_icon": PETS[k] + "+b_crown" for k in HUGE})
for k in [k for k in ICONS if k.startswith("pet/")]:         # equipped, and marked for deletion
    ICONS[k + "_on"] = ICONS[k] + "+b_check_l"
    ICONS[k + "_x"] = ICONS[k] + "+b_cross_l"
ICONS.update({f"egg/{k}": f"m_egg:{v}" for k, v in EGGS.items()})
ICONS.update({f"egg/{k}_locked": f"m_egg:{v}~+shop_badge_locked" for k, v in EGGS.items()})

# ==================================================================================================== ascending:asset/*
LOCKED = "m_lock"
ASC = {
    "ui/common/back": "m_left", "ui/common/previous": "m_left", "ui/common/next": "m_right", "ui/common/close": "m_close",
    "ui/common/info": "m_info",
    "ui/hub/cultivation": "m_core", "ui/hub/techniques": "mc:enchanted_book", "ui/hub/locked": LOCKED, "ui/hub/collection": "m_book:wood,gold",
    "ui/hub/mastery": STAR, "ui/techniques/info": "m_info",
    "ui/runes/info": "m_info", "ui/runes/locked": LOCKED, "ui/runes/undiscovered": "m_rune_stone~", "ui/runes/roll": "m_crystal",
    "ui/runes/roll_all": "m_crystal+b_plus", "ui/runes/auto_on": "m_refresh", "ui/runes/auto_off": "m_refresh~",
    "ui/runes/upgrade/luck": "m_sun", "ui/runes/upgrade/bulk": "mc:bundle", "ui/runes/upgrade/speed": "ench_phantom_step",
    "ui/runes/upgrade/mastery": "m_crown",
    "dao/earth": "m_mountain", "dao/life": "ench_token_seedling", "dao/fortune": "m_coins", "dao/fate": "m_eye",
    "dao/creation": "ench_eternal_blossom", "dao/destruction": "ench_chain_reaction", "ui/dao/info": "m_info", "ui/dao/locked": LOCKED,
    "mutation/golden": "mc:gold_ingot", "mutation/spiritbound": "pet_wisp:teal", "mutation/celestial": "ench_moon_tide",
    "mutation/corrupted": "pet_skull:purple,red", "mutation/voidborn": "ench_void_devourer", "mutation/immortal": "m_peach",
    "mutation/primordial": "m_core:purple,gold", "ui/mutations/locked": LOCKED, "ui/mutations/undiscovered": "m_question",
    "bloodline/azure_dragon": "ench_abyssal_surge:qi,gold,red", "bloodline/golden_phoenix": "pet_phoenix:gold,fire",
    "bloodline/heavenly_tiger": "pet_tiger", "bloodline/ancient_tortoise": "pet_turtle:jade,leaf", "bloodline/void_serpent": "pet_cobra:purple,lilac,gold",
    "bloodline/celestial_emperor": "m_crown", "ui/bloodlines/locked": LOCKED, "ui/bloodlines/unknown": "m_question",
    "companion/spirit_serpent": "pet_serpent:qi,gold,red", "companion/phoenix": "pet_phoenix", "companion/celestial_fox": "ench_siren_song",
    "companion/heavenly_tiger": "pet_tiger:white,ink,bone", "companion/ancient_tortoise": "pet_turtle:moss,wood",
    "companion/jade_qilin": "pet_qilin", "companion/void_spirit": "pet_ghost:purple,gold", "ui/companions/locked": LOCKED,
    "ui/companions/unknown": "m_question",
    "artefact/celestial_hourglass": "m_hourglass", "artefact/emperors_seal": "m_seal", "artefact/mirror_of_souls": "m_mirror",
    "artefact/lotus_of_eternity": "ench_jackpot:pink,leaf", "artefact/eye_of_heaven": "m_eye", "artefact/primordial_core": "m_core",
    "artefact/book_of_fate": "m_book", "ui/artefacts/info": "m_info", "ui/artefacts/locked": LOCKED, "ui/artefacts/unknown": "m_question",
    "ui/artefacts/lotus": "ench_jackpot:pink,leaf",
    "ui/constellations/info": "m_info", "ui/constellations/locked": LOCKED, "ui/constellations/next": STAR + ":white",
    "ui/constellations/reset": "m_refresh",
    "ui/collection/score": "m_trophy", "ui/collection/evolved_techniques": "mc:enchanted_book", "ui/collection/claimed": "m_check",
    "ui/collection/ready": "m_gift", "ui/collection/locked": LOCKED,
    "ui/cultivation/progress": "m_potion:gold,ice,wood", "ui/cultivation/stage/current": "m_dot:gold", "ui/cultivation/stage/reached": "m_check",
    "ui/cultivation/stage/locked": "m_dot:ink", "ui/cultivation/path/reached": "m_check", "ui/cultivation/path/locked": LOCKED,
    "realm/emblem/mortal": "mc:wheat_seeds", "realm/emblem/qi_awakening": "ench_token_greed:jade",
    "realm/emblem/foundation_establishment": "m_stones", "realm/emblem/core_formation": "m_core", "realm/emblem/nascent_soul": "m_soul",
    "realm/emblem/spirit_ascension": "ench_phoenix_rebirth:qi", "realm/emblem/immortal": "m_peach", "realm/emblem/divinity": "m_sun",
    "realm/emblem/celestial_sovereign": "m_crown", "realm/emblem/locked": LOCKED,
}
CONST = {"creation": "jade", "destruction": "red", "divinity": "gold", "eternity": "leaf", "fate": "purple", "fortune": "orange", "spirit": "qi"}
ASC.update({f"constellation/{k}": f"{STAR}:{v}" for k, v in CONST.items()})
ASC.update({f"constellation/{k}/unlit": f"m_star_rim:{v},ink" for k, v in CONST.items()})
STONES = {"common": "stone", "uncommon": "moss", "rare": "ink", "epic": "purple", "legendary": "brown", "mythic": "red", "divine": "white",
          "primordial": "void"}
ASC.update({f"rune/{f}/{r}": f"m_rune_stone:{s}+g_{f}" for f in ("qi", "earth", "life", "spirit", "fortune", "celestial") for r, s in STONES.items()})

# also shown in the world (discoveries, breakthroughs, followers): flat in menus, 3D outside
WORLD = re.compile(r"ascending:asset/(rune/|realm/emblem/|companion/)")


# ==================================================================================================== drawing
def load():
    g = {}
    for f in ("enchant_grids.txt", "menu_grids.txt", "pet_grids.txt"):
        g.update(E.load_grids(E.HERE / f))
    return g


def slug(spec):
    return re.sub(r"[^a-z0-9]+", "_", spec.replace("~", "_off")).strip("_")


def split(spec):
    m = re.match(r"^((?:mc:)?[a-z0-9_]+)(?::([a-z,]+))?(~?)((?:[+#=][^+#=]+)*)$", spec)
    if not m:
        raise SystemExit(f"bad picture '{spec}'")
    base, ramps, off, rest = m.groups()
    return base, ramps.split(",") if ramps else None, bool(off), re.findall(r"[+#=][^+#=]+", rest)


def paint(grids, name, ramps=None, outline=True):
    g = dict(grids[name])
    if ramps:
        g["ramps"] = ramps + g["ramps"][len(ramps):]
    return E.draw(g, outline)


def bar(n, m):
    """A progress bar along the bottom edge, 14 px wide."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rectangle((0, 12, 15, 15), fill=(16, 14, 20, 255))
    d.rectangle((1, 13, 14, 14), fill=E.rgb("3c4150"))
    if n:
        d.rectangle((1, 13, round(14 * n / m), 14), fill=E.rgb("8fd448"))
        d.line((1, 13, round(14 * n / m), 13), fill=E.rgb("dcf791"))
    return img


def overlay(grids, layers):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for part in layers:
        kind, v = part[0], part[1:]
        if kind == "#":
            img.alpha_composite(E.number(v))
        elif kind == "=":
            img.alpha_composite(bar(*map(int, v.split("/"))))
        elif v.startswith("g_"):
            img.alpha_composite(paint(grids, v))
        else:
            img.alpha_composite(E.ring(paint(grids, v, outline=False)))
    return img


def picture(grids, spec):
    """(flat image or None for a vanilla base, overlay image or None)"""
    base, ramps, off, layers = split(spec)
    top = overlay(grids, layers) if layers else None
    if base.startswith("mc:"):
        return None, top
    img = paint(grids, base, ramps)
    if off:
        img = E.locked(img)
    if top:
        img.alpha_composite(top)
    return img, None


# ==================================================================================================== pack
def targets():
    for k, v in ICONS.items():
        if v:
            yield "abyssal", k, v
    for k, v in ASC.items():
        yield "ascending", f"asset/{k}", v


def is_flat(ns, key):
    """True when this pack item is a flat menu picture: the 3D art scripts in art/assets must leave it alone."""
    return any(ns == n and key == k for n, k, _ in targets()) and not WORLD.match(f"{ns}:{key}")


def model_refs(node, out):
    if isinstance(node, dict):
        for k, v in node.items():
            if k in ("model", "base", "parent") and isinstance(v, str):
                out.add(v)
            else:
                model_refs(v, out)
    elif isinstance(node, list):
        for v in node:
            model_refs(v, out)
    return out


def file_of(ref, kind, ext):
    ns, path = ref.split(":", 1) if ":" in ref else ("minecraft", ref)
    return ASSETS / ns / kind / f"{path}{ext}"


def export(grids):
    ui = ASSETS / "abyssal"
    for old in (ui / "textures" / "item" / "ui").glob("*.png"):
        old.unlink()
    for old in (ui / "models" / "item" / "ui").glob("*.json"):
        old.unlink()
    (ui / "textures" / "item" / "ui").mkdir(parents=True, exist_ok=True)
    replaced, count = set(), 0
    for ns, key, spec in targets():
        s = slug(spec)
        img, top = picture(grids, spec)
        if img is not None:
            img.save(ui / "textures" / "item" / "ui" / f"{s}.png", optimize=True)
            E.write(ui / "models" / "item" / "ui" / f"{s}.json", E.flat(f"abyssal:item/ui/{s}"))
            model = {"type": "minecraft:model", "model": f"abyssal:item/ui/{s}"}
        else:
            model = vanilla(split(spec)[0][3:])
            if top is not None:
                t = slug("over" + "".join(split(spec)[3]))
                top.save(ui / "textures" / "item" / "ui" / f"{t}.png", optimize=True)
                m = E.flat(f"abyssal:item/ui/{t}")
                # in front of a vanilla block, which is up to a block deep in the slot
                m["display"] = {"gui": {"rotation": [0, 0, 0], "translation": [0, 0, 24], "scale": [1, 1, 1]}}
                E.write(ui / "models" / "item" / "ui" / f"{t}.json", m)
                model = {"type": "minecraft:composite", "models": [model, {"type": "minecraft:model", "model": f"abyssal:item/ui/{t}"}]}
        f = ASSETS / ns / "items" / f"{key}.json"
        old = json.loads(f.read_text(encoding="utf-8")) if f.exists() else None
        if old and WORLD.match(f"{ns}:{key}"):
            solid = old["model"]             # the 3D model, out of the menu / world split an earlier run wrote
            while solid.get("property") == "minecraft:display_context" and [c["when"] for c in solid["cases"]] == ["gui"]:
                solid = solid["fallback"]
            model = {"type": "minecraft:select", "property": "minecraft:display_context",
                     "cases": [{"when": "gui", "model": model}], "fallback": solid}
        elif old:
            replaced |= model_refs(old, set())
        E.write(f, {"model": model})
        count += 1
    # 3D models and textures that nothing shows any more
    used = set()
    for p in ASSETS.rglob("items/**/*.json"):
        model_refs(json.loads(p.read_text(encoding="utf-8")), used)
    gone, textures = 0, set()
    for ref in replaced - used:
        p = file_of(ref, "models", ".json")
        if ref.startswith(("abyssal:", "ascending:")) and "/ui/" not in ref.replace("ascending:item/asset/ui/", "") and p.exists():
            textures |= {t for t in json.loads(p.read_text(encoding="utf-8")).get("textures", {}).values() if ":" in t}
            p.unlink()
            gone += 1
    alive = set()
    for p in (ASSETS.parent).rglob("models/**/*.json"):
        alive |= {t for t in json.loads(p.read_text(encoding="utf-8")).get("textures", {}).values() if isinstance(t, str)}
    for t in textures - alive:
        for ext in (".png", ".png.mcmeta"):
            file_of(t, "textures", ext).unlink(missing_ok=True)
    print(f"{count} menu icons written; {gone} unused 3D icon models removed")


# ==================================================================================================== review
def sheet(grids):
    E.PREVIEWS.mkdir(parents=True, exist_ok=True)
    groups = {"pets": [k for k in ICONS if k.startswith(("pet/", "egg/")) and not k.startswith("pet/huge") and not k.endswith(("_on", "_x"))],
              "menu": [k for k in ICONS if not k.startswith(("pet/", "egg/")) and ICONS[k]],
              "ascension": [f"asc/{k}" for k in ASC]}
    for name, keys in groups.items():
        cols = 14
        rows = (len(keys) + cols - 1) // cols
        s = Image.new("RGBA", (cols * 18, rows * 18), E.rgb("8b8b8b"))
        d = ImageDraw.Draw(s)
        for i, k in enumerate(keys):
            x, y = i % cols * 18, i // cols * 18
            d.rectangle((x, y, x + 17, y + 17), outline=E.rgb("6f6f6f"))
            img, top = picture(grids, ASC[k[4:]] if k.startswith("asc/") else ICONS[k])
            if img is None:
                d.line((x + 4, y + 4, x + 13, y + 13), fill=E.rgb("707070"))
                img = top
            if img is not None:
                s.alpha_composite(img, (x + 1, y + 1))
        s.resize((s.width * 5, s.height * 5), Image.NEAREST).save(E.PREVIEWS / f"menu-icons-{name}.png")


if __name__ == "__main__":
    all_grids = load()
    sheet(all_grids)
    if "sheet" not in sys.argv:
        export(all_grids)
