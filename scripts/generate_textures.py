#!/usr/bin/env python3
"""Generate crisp 16x16 pixel-art item textures for Doomsday Heroes."""

from pathlib import Path
from PIL import Image

ASSETS_DIR = Path(__file__).resolve().parent.parent / "src/main/resources/assets/doomsdayheroes/textures"
OUT_DIR = ASSETS_DIR / "item"
EQUIP_HUMANOID_DIR = ASSETS_DIR / "entity/equipment/humanoid"
EQUIP_LEGGINGS_DIR = ASSETS_DIR / "entity/equipment/humanoid_leggings"
LEGACY_ARMOR_DIR = ASSETS_DIR / "models/armor"
ENTITY_DIR = ASSETS_DIR / "entity"


def render_grid(grid, palette, out_path):
    assert len(grid) == 16, f"{out_path.name}: expected 16 rows, got {len(grid)}"
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(grid):
        assert len(row) == 16, f"{out_path.name}: row {y} has len {len(row)}"
        for x, ch in enumerate(row):
            if ch == "." or ch == " ":
                continue
            px[x, y] = palette[ch]
    img.save(out_path)


def generate_all():
    OUT_DIR.mkdir(parents=True, exist_ok=True)

    # 1. stormbreaker_shard — Groot-wood handle + silver/uru axe blade + hammer poll + cyan lightning
    render_grid([
        "..........ee....",
        "........eOWWO...",
        ".......eWSSWWO..",
        ".....OOSSCSCWWO.",
        "....OMMSSCCSWWO.",
        "...OMBMSSCWSMMO.",
        "...OMBDMSSSSMO..",
        "....OOBHDBSMO...",
        ".....OHDB.OOe...",
        "....OHDB...e....",
        "...OHDB.........",
        "..OHDB..........",
        ".OHDB...........",
        ".OBB............",
        "..O.............",
        "................",
    ], {
        "O": (24, 34, 48, 255),      # dark outline
        "B": (68, 44, 26, 255),      # dark wood bark
        "H": (112, 74, 42, 255),     # mid wood handle
        "D": (152, 106, 62, 255),    # wood highlight
        "M": (104, 118, 138, 255),   # dark uru steel
        "S": (176, 194, 214, 255),   # uru steel
        "W": (236, 248, 255, 255),   # bright white edge / lightning core
        "C": (48, 208, 255, 255),    # electric cyan
        "e": (132, 238, 255, 215),   # glowing arc spark
    }, OUT_DIR / "stormbreaker_shard.png")

    # 2. latverian_mask — Dr. Doom's forged steel faceplate with emerald hood & glowing eyes
    render_grid([
        "....gggggggg....",
        "...gGGGGGGGGg...",
        "..gGDDGGGGDDGg..",
        "..gGMSSSSSSMGg..",
        ".gGMSLLLLLLSMGg.",
        ".gGMOOOSSOOOMGg.",
        ".gGMOWESSWEMOGg.",
        ".gGMSLLSSLLSMGg.",
        "..gDMSMMMMSSMD..",
        "..gDMOMOMOMOMD..",
        "...gMSMMMMMSg...",
        "...gGMSSSSMGg...",
        "....gDMMMMDg....",
        "....gGgMMgGg....",
        ".....gg..gg.....",
        "................",
    ], {
        "g": (14, 52, 28, 255),      # dark emerald hood outline
        "G": (26, 104, 52, 255),     # Latverian emerald
        "D": (48, 148, 76, 255),     # emerald highlight
        "M": (82, 90, 98, 255),      # forged dark steel
        "S": (154, 164, 174, 255),   # steel plate
        "L": (208, 218, 226, 255),   # specular steel shine
        "O": (18, 22, 26, 255),      # dark recessed eye/grille slit
        "W": (144, 255, 176, 255),   # bright eldritch eye glint
        "E": (40, 218, 100, 255),    # emerald eye energy
    }, OUT_DIR / "latverian_mask.png")

    # 3. elastic_serum — Sleek glass vial with glowing cobalt/sky elastic liquid & metal cap
    render_grid([
        "......OOOO......",
        ".....OSSSSO.....",
        ".....OMMMMO.....",
        "......OggO......",
        ".....OgWWgO.....",
        "....OgCCCCgO....",
        "...OgCBWWBCgO...",
        "...OgCBBBBBgO...",
        "...OgBBLBBBgO...",
        "...OgBBDBBBgO...",
        "...OgBDDDDBgO...",
        "...OgBDDDDDgO...",
        "....OgDDDDgO....",
        ".....OggggO.....",
        "......OOOO......",
        "................",
    ], {
        "O": (22, 34, 58, 255),      # bottle outline
        "S": (196, 210, 224, 255),   # silver cap highlight
        "M": (118, 134, 152, 255),   # silver cap shadow
        "g": (172, 216, 240, 220),   # glass edge
        "W": (240, 252, 255, 255),   # bright specular highlight
        "C": (108, 226, 255, 255),   # elastic meniscus highlight
        "B": (34, 148, 246, 255),    # vibrant elastic blue
        "L": (92, 194, 255, 255),    # inner swirl highlight
        "D": (16, 86, 196, 255),     # deep serum blue
    }, OUT_DIR / "elastic_serum.png")

    # 4. solar_flare — Blazing golden-orange solar orb with white-hot core & flame wisps
    render_grid([
        ".......r........",
        "......rO..r.....",
        "....r.OOOr......",
        "...rOOFYFOOr....",
        "....OFYYYYFO.r..",
        "..rOFYYWWYYFO...",
        "..OFYYWWWWYYFO..",
        ".rOYYWWWWWWYYOr.",
        "..OFYYWWWWYYFO..",
        "..rOFYYWWYYFO...",
        "...OFYYYYYYFO...",
        "...rOOFYFFOOr...",
        "....r.OOOr.r....",
        ".....r.rO.......",
        "........r.......",
        "................",
    ], {
        "r": (178, 36, 14, 220),     # outer ember wisp
        "O": (226, 78, 18, 255),     # blazing orange-red
        "F": (255, 142, 24, 255),    # bright solar orange
        "Y": (255, 218, 62, 255),    # golden yellow
        "W": (255, 252, 212, 255),   # white-hot solar core
    }, OUT_DIR / "solar_flare.png")

    # 5. psionic_core — Translucent violet-cyan forcefield sphere with orbiting rings
    render_grid([
        "................",
        "..........cc....",
        "......pppcc.....",
        "....ppVVLLpc....",
        "...pVVMMMMVLp...",
        "...pVMCCCCMVp...",
        "..cVVMCWWCMVp...",
        "..cpVMWWWWMVpc..",
        "...pVMCWWCMVpc..",
        "...pVMCCCCMVp...",
        "...cpVMMMMVp....",
        "...cpVVLLVVp....",
        "..cc..pppp......",
        ".cc.............",
        "................",
        "................",
    ], {
        "p": (92, 46, 168, 255),     # deep violet shell
        "V": (146, 88, 232, 255),    # psionic violet
        "M": (188, 132, 255, 255),   # lavender glow
        "L": (224, 194, 255, 255),   # soft lilac shine
        "C": (118, 232, 255, 255),   # cyan forcefield core
        "W": (244, 250, 255, 255),   # crisp white glint
        "c": (106, 218, 255, 210),   # orbiting psionic ring
    }, OUT_DIR / "psionic_core.png")

    # 6. cosmic_stone — Faceted deep-space indigo/purple gem with bright starlight cross
    render_grid([
        ".......ww.......",
        "......OSSO......",
        ".....OSccSO.....",
        "....OScWWcSO....",
        "...OSIIWWccSO...",
        "..OIDDWWWWcDIO..",
        "..OIINPWWPNIIO..",
        ".wOIDNPWWPNDIOw.",
        "..OIINPWWPNIIO..",
        "..OIDDPccPDIIO..",
        "...OSIIccIISO...",
        "....OSDDPPSO....",
        ".....OSccSO.....",
        "......OSSO......",
        ".......ww.......",
        "................",
    ], {
        "O": (20, 12, 44, 255),      # dark cosmic border
        "S": (68, 42, 132, 255),     # outer indigo bevel
        "D": (42, 24, 96, 255),      # deep nebula shade
        "I": (102, 54, 196, 255),    # violet facet
        "P": (176, 82, 242, 255),    # bright cosmic magenta
        "N": (132, 112, 255, 255),   # astral periwinkle
        "c": (96, 224, 255, 255),    # starlight cyan
        "W": (245, 252, 255, 255),   # white supernova flare
        "w": (196, 240, 255, 190),   # subtle outer twinkle
    }, OUT_DIR / "cosmic_stone.png")

    # 7. nanotech_node — Hexagonal crimson-and-gold armored node with glowing arc-blue reactor
    render_grid([
        "......OOOO......",
        "....OOGGGGOO....",
        "...OGRRRRRRGO...",
        "..OGRRMMMMRRGO..",
        "..OGRMSCCSMRGO..",
        ".OGRMSCWCCSMRGO.",
        ".OGMMCWWWWCMMGO.",
        ".OGMMCWYYWCMMGO.",
        ".OGMMCWWWWCMMGO.",
        ".OGRMSCWCCSMRGO.",
        "..OGRMSCCSMRGO..",
        "..OGRRMMMMRRGO..",
        "...OGRRRRRRGO...",
        "....OOGGGGOO....",
        "......OOOO......",
        "................",
    ], {
        "O": (34, 14, 16, 255),      # dark casing outline
        "R": (182, 28, 34, 255),     # crimson armor
        "G": (236, 186, 62, 255),    # titanium gold trim
        "M": (88, 96, 108, 255),     # dark steel ring
        "S": (148, 162, 178, 255),   # silver collar
        "C": (48, 198, 255, 255),    # arc blue energy
        "W": (222, 250, 255, 255),   # bright arc core
        "Y": (255, 255, 255, 255),   # pure white center
    }, OUT_DIR / "nanotech_node.png")

    # 8. super_soldier_serum — Vertical metallic syringe/ampoule with vivid blue serum & red/white stripes
    render_grid([
        "......OOOO......",
        ".....OSSSSO.....",
        ".....OMLLMO.....",
        "......OggO......",
        ".....ORWWRO.....",
        "....OgCCCCgO....",
        "....OgCWWBgO....",
        "....OgBBBBgO....",
        "....OgRRRRgO....",
        "....OgWWWWgO....",
        "....OgBBBBgO....",
        "....OgBLBBgO....",
        "....OgDDDDgO....",
        ".....OMMMMO.....",
        "......OSSO......",
        "................",
    ], {
        "O": (20, 28, 44, 255),      # steel outline
        "S": (188, 200, 214, 255),   # brushed steel cap
        "L": (224, 232, 240, 255),   # bright steel glint
        "M": (110, 122, 138, 255),   # steel shadow
        "g": (176, 214, 238, 225),   # glass tube
        "R": (214, 42, 48, 255),     # red serum seal/band
        "W": (246, 250, 255, 255),   # white band / glint
        "C": (96, 220, 255, 255),    # bright meniscus
        "B": (32, 118, 236, 255),    # vivid cobalt serum
        "D": (18, 68, 172, 255),     # deep serum shadow
    }, OUT_DIR / "super_soldier_serum.png")

    # 9. doom_chestplate — Silver armored cuirass with emerald cloak shoulders & gold clasps
    render_grid([
        "..gGGg....gGGg..",
        ".gGHHGg..gGHHGg.",
        ".gGMYYSMMSYYMGg.",
        "gGMSSLLLLSSMMGg.",
        "gGMSLLLLLLSMMGg.",
        "gGDMSSSSSSMMDGg.",
        "gGGMSMMMMSSMGg..",
        "..gGMSMMSSMGg...",
        "..gGHHGGHHGg....",
        "..gGGBYYBGGg....",
        "..gGKYOOYKGg....",
        "..gGGgYYgGGg....",
        "..gGHHGGHHGg....",
        "...gGGGGGGg.....",
        "....gg..gg......",
        "................",
    ], {
        "g": (14, 52, 28, 255),
        "G": (24, 102, 50, 255),
        "H": (44, 146, 74, 255),
        "K": (28, 32, 38, 255),
        "D": (76, 86, 98, 255),
        "M": (122, 134, 148, 255),
        "S": (172, 184, 198, 255),
        "L": (222, 232, 242, 255),
        "Y": (224, 184, 62, 255),
        "O": (18, 22, 26, 255),
        "B": (92, 58, 34, 255),
    }, OUT_DIR / "doom_chestplate.png")

    # 10. doom_leggings — Emerald tunic skirt, gold belt, and forged silver greaves
    render_grid([
        "................",
        "..KKBBYYBBKK....",
        "..KKKYOOYKKK....",
        "..gGGgYYgGGg....",
        "..gGHHGGHHGg....",
        "..gGGg..gGGg....",
        "..gGGg..gGGg....",
        "..DMMD..DMMD....",
        "..MSSM..MSSM....",
        "..SLLS..SLLS....",
        "..DMMD..DMMD....",
        "..KDDK..KDDK....",
        "..DMMD..DMMD....",
        "..SLLS..SLLS....",
        "..KDDK..KDDK....",
        "................",
    ], {
        "g": (14, 52, 28, 255),
        "G": (24, 102, 50, 255),
        "H": (44, 146, 74, 255),
        "K": (28, 32, 38, 255),
        "D": (76, 86, 98, 255),
        "M": (122, 134, 148, 255),
        "S": (172, 184, 198, 255),
        "L": (222, 232, 242, 255),
        "Y": (224, 184, 62, 255),
        "O": (18, 22, 26, 255),
        "B": (92, 58, 34, 255),
    }, OUT_DIR / "doom_leggings.png")

    # 11. doom_boots — Heavy silver-iron armored sabatons with emerald trim
    render_grid([
        "................",
        "................",
        "................",
        "................",
        "................",
        "................",
        ".gGGGg..gGGGg...",
        ".DMMMD..DMMMD...",
        ".MSLSM..MSLSM...",
        ".SLLLS..SLLLS...",
        ".DMMMD..DMMMD...",
        "DMSSMD..DMSSMD..",
        "SLLLLD..DLLLLS..",
        "MLLMMD..DMMLLM..",
        "KKKKKK..KKKKKK..",
        "................",
    ], {
        "g": (14, 52, 28, 255),
        "G": (24, 102, 50, 255),
        "K": (28, 32, 38, 255),
        "D": (76, 86, 98, 255),
        "M": (122, 134, 148, 255),
        "S": (172, 184, 198, 255),
        "L": (222, 232, 242, 255),
    }, OUT_DIR / "doom_boots.png")

    # Verify all 11 item icon files exist and are 16x16 RGBA
    expected = [
        "stormbreaker_shard", "latverian_mask", "elastic_serum", "solar_flare",
        "psionic_core", "cosmic_stone", "nanotech_node", "super_soldier_serum",
        "doom_chestplate", "doom_leggings", "doom_boots",
    ]
    for name in expected:
        p = OUT_DIR / f"{name}.png"
        im = Image.open(p)
        assert im.size == (16, 16) and im.mode == "RGBA", f"Invalid texture {p}"
        print(f"Generated {p.relative_to(p.parents[6])} ({im.size[0]}x{im.size[1]} {im.mode})")

    generate_doom_textures()
    generate_extra_hero_suits()
    ensure_item_and_equipment_jsons()


def _fill(px, x0, y0, w, h, color):
    for y in range(y0, y0 + h):
        for x in range(x0, x0 + w):
            px[x, y] = color


def _draw_pattern(px, x0, y0, rows, pal):
    for dy, row in enumerate(rows):
        for dx, ch in enumerate(row):
            if ch in (".", " "):
                continue
            px[x0 + dx, y0 + dy] = pal[ch]


def _paint_doom_head_and_hood(px, pal):
    # Inner head (8x8x8) at (0, 0) — forged steel mask surrounded by hood shadow
    _fill(px, 8, 0, 8, 8, pal["g"])    # top (hood interior)
    _fill(px, 16, 0, 8, 8, pal["K"])   # bottom (dark steel chin/neck)
    _fill(px, 0, 8, 8, 8, pal["g"])    # right side
    _fill(px, 16, 8, 8, 8, pal["g"])   # left side
    _fill(px, 24, 8, 8, 8, pal["g"])   # back

    # Side metallic cheek edges visible inside hood
    _fill(px, 6, 9, 2, 6, pal["D"])
    _fill(px, 7, 10, 1, 4, pal["M"])
    _fill(px, 16, 9, 2, 6, pal["D"])
    _fill(px, 16, 10, 1, 4, pal["M"])

    # Front iron faceplate (8x8 at 8,8) — symmetrical forged steel mask with glowing eyes
    _draw_pattern(px, 8, 8, [
        "gDMMMMDg",
        "DSSLLSSD",
        "DMOSSOMD",
        "DEWSSWED",
        "DSLLLLSD",
        "DMOMMOMD",
        "DMMSSMMD",
        "gDDSSDDg",
    ], pal)

    # Outer hood / hat layer (8x8x8) at (32, 0) — deep Latverian emerald cloak hood
    _fill(px, 40, 0, 8, 8, pal["G"])   # hood top
    _draw_pattern(px, 40, 0, [
        "gGGGGGGg",
        "GHHHHHHG",
        "GHGGGGHG",
        "GGGGGGGG",
        "GGGggGGG",
        "GGGGGGGG",
        "gGggggGg",
        "gGGGGGGg",
    ], pal)
    _fill(px, 48, 0, 8, 8, pal["g"])   # hood bottom

    # Hood right side (32, 8) — draped cowl framing mask
    _draw_pattern(px, 32, 8, [
        ".gGGGGGg",
        "gGHHHGGG",
        "gGGGGGgG",
        "gGggggGG",
        "gGGGGGGG",
        "gGHHGGGG",
        ".gGGgGGG",
        "..gGGGGg",
    ], pal)
    # Hood front rim (40, 8) — open in center to show iron mask cleanly
    _draw_pattern(px, 40, 8, [
        "gGHHHHGg",
        "GH....HG",
        "G......G",
        "G......G",
        "G......G",
        "G......G",
        "g......g",
        "gG....Gg",
    ], pal)
    # Hood left side (48, 8) — mirror draped cowl
    _draw_pattern(px, 48, 8, [
        "gGGGGGg.",
        "GGGHHHGG",
        "GgGGGGg.",
        "GGggggGg",
        "GGGGGGGg",
        "GGGGHHGg",
        "GGGgGGg.",
        "gGGGGg..",
    ], pal)
    # Hood back (56, 8) — vertical emerald folds
    _draw_pattern(px, 56, 8, [
        "gGHHHHGg",
        "GGgHHgGG",
        "GGgGGgGG",
        "GHgGGgHG",
        "GHGGGGHG",
        "GGgGGgGG",
        "GGgHHgGG",
        "gGHHHHGg",
    ], pal)


def _paint_doom_torso(px, pal, include_overlay=True):
    # Inner body (8x12x4) at (16, 16) — silver chestplate + emerald tunic + gold belt
    _fill(px, 20, 16, 8, 4, pal["D"])  # shoulders/top
    _fill(px, 28, 16, 8, 4, pal["g"])  # bottom

    # Front chestplate & tunic (20, 20)
    _draw_pattern(px, 20, 20, [
        "DMMSSMMD",
        "MSLLLLSM",
        "MSSLLSSM",
        "DMMSSMMD",
        "ggDDDDgg",
        "GGgHHgGG",
        "GGHGGHGG",
        "KBBYYBBK",
        "KKYOOYKK",
        "GGgYYgGG",
        "GGHGGHGG",
        "gGGGGGGg",
    ], pal)
    # Right side (16, 20)
    _draw_pattern(px, 16, 20, [
        "DMMS",
        "MSLS",
        "MMMD",
        "DDMD",
        "gGGg",
        "GGGG",
        "GHGG",
        "KBBK",
        "KBBK",
        "GGGG",
        "GGHG",
        "gGGg",
    ], pal)
    # Left side (28, 20)
    _draw_pattern(px, 28, 20, [
        "SMMD",
        "SLSM",
        "DMMM",
        "DMDD",
        "gGGg",
        "GGGG",
        "GGHG",
        "KBBK",
        "KBBK",
        "GGGG",
        "GHGG",
        "gGGg",
    ], pal)
    # Back plate / emerald cloak (32, 20) — flowing vertical folds
    _draw_pattern(px, 32, 20, [
        "gGHHHHGg",
        "GGgHHgGG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GGgHHgGG",
        "GGgHHgGG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GGgHHgGG",
        "gGHHHHGg",
    ], pal)

    if not include_overlay:
        return

    # Outer jacket layer (8x12x4) at (16, 32) — cloak clasps, gold medallions & draped cape
    _draw_pattern(px, 20, 36, [
        "GG.SS.GG",
        "GYO..OYG",
        "G.Y..Y.G",
        "........",
        "........",
        "........",
        "........",
        "..BYYB..",
        "..YOOY..",
        "...YY...",
        "G......G",
        "g......g",
    ], pal)
    # Back cloak outer layer (32, 36) — deep vertical folds
    _draw_pattern(px, 32, 36, [
        "gGHHHHGg",
        "GGgHHgGG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GGgHHgGG",
        "GGgHHgGG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GHgGGgHG",
        "GGgHHgGG",
        "gGHHHHGg",
    ], pal)


def _paint_doom_arm(px, pal, x0, y0, outer_left=False):
    # Arm (4x12x4) at (x0, y0)
    # Top (shoulder cap)
    _fill(px, x0 + 4, y0, 4, 4, pal["S"])
    _fill(px, x0 + 5, y0 + 1, 2, 2, pal["L"])
    # Bottom (gauntlet fist)
    _fill(px, x0 + 8, y0, 4, 4, pal["D"])

    # Four faces: brushed steel plates with subtle dark seam instead of heavy stripes
    face = [
        "MSLM",
        "SLLS",
        "MSSM",
        "DDDD",
        "DMMD",
        "MSSM",
        "MSSM",
        "DMMD",
        "SLLS",
        "MSSM",
        "DSSD",
        "KDDK",
    ]
    for fx in (0, 4, 8, 12):
        _draw_pattern(px, x0 + fx, y0 + 4, face, pal)
    # Subtle emerald shoulder trim on upper face
    if outer_left:
        _draw_pattern(px, x0 + 8, y0 + 4, ["GHHG", "G..G"], pal)
    else:
        _draw_pattern(px, x0, y0 + 4, ["GHHG", "G..G"], pal)


def _paint_doom_arm_overlay(px, pal, x0, y0):
    # Flared pauldrons + gauntlet cuffs on sleeve layer (4x12x4)
    _fill(px, x0 + 4, y0, 4, 4, pal["L"])
    for fx in (0, 4, 8, 12):
        _draw_pattern(px, x0 + fx, y0 + 4, [
            "SLLS",
            "GYYG",
            "DMMD",
            "....",
            "....",
            "....",
            "....",
            "SLLS",
            "MSSM",
            "D..D",
            "....",
            "....",
        ], pal)


def _paint_doom_leg(px, pal, x0, y0, is_leggings=False):
    _fill(px, x0 + 4, y0, 4, 4, pal["g"] if is_leggings else pal["D"])
    _fill(px, x0 + 8, y0, 4, 4, pal["K"])
    if is_leggings:
        rows = [
            "GHGG",
            "gGGG",
            "GHHG",
            "GGGG",
            "gDDg",
            "DMMD",
            "DMMD",
            "DMMD",
            "....",
            "....",
            "....",
            "....",
        ]
    else:
        rows = [
            "GHGG",
            "gGGG",
            "GHHG",
            "DMMD",
            "MSSM",
            "SLLS",
            "MSSM",
            "DMMD",
            "MSSM",
            "SLLS",
            "MLLM",
            "KDDK",
        ]
    for fx in (0, 4, 8, 12):
        _draw_pattern(px, x0 + fx, y0 + 4, rows, pal)


def _paint_doom_leg_overlay(px, pal, x0, y0):
    # Emerald tunic flap + silver knee guard + heavy armored boot cuff
    for fx in (0, 4, 8, 12):
        _draw_pattern(px, x0 + fx, y0 + 4, [
            "GHGG",
            "GGGG",
            "gGGg",
            "....",
            "SLLS",
            "MSSM",
            "....",
            "....",
            "DMMD",
            "SLLS",
            "....",
            "....",
        ], pal)


def generate_doom_textures():
    for d in (EQUIP_HUMANOID_DIR, EQUIP_LEGGINGS_DIR, LEGACY_ARMOR_DIR, ENTITY_DIR):
        d.mkdir(parents=True, exist_ok=True)

    pal = {
        "g": (14, 52, 28, 255),      # dark emerald shadow / outline
        "G": (24, 102, 50, 255),     # Latverian emerald cloak
        "H": (44, 146, 74, 255),     # emerald highlight fold
        "K": (28, 32, 38, 255),      # dark iron undersuit / grille
        "D": (76, 86, 98, 255),      # dark forged steel
        "M": (122, 134, 148, 255),   # mid steel plate
        "S": (172, 184, 198, 255),   # brushed silver armor
        "L": (222, 232, 242, 255),   # specular chrome shine
        "O": (18, 22, 26, 255),      # deep shadow slit
        "E": (42, 226, 108, 255),    # eldritch emerald eye glow
        "W": (164, 255, 196, 255),   # bright eye core
        "Y": (224, 184, 62, 255),    # ornate Latverian gold
        "B": (92, 58, 34, 255),      # dark leather belt
    }

    # 1. Layer 1 / humanoid armor (64x32 RGBA)
    layer1 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px1 = layer1.load()
    _paint_doom_head_and_hood(px1, pal)
    _paint_doom_torso(px1, pal, include_overlay=False)
    _paint_doom_arm(px1, pal, 40, 16, outer_left=False)
    _paint_doom_leg(px1, pal, 0, 16, is_leggings=False)

    layer1_paths = [
        EQUIP_HUMANOID_DIR / "doom.png",
        LEGACY_ARMOR_DIR / "doom_layer_1.png",
    ]
    for p in layer1_paths:
        layer1.save(p)
        print(f"Generated {p.relative_to(p.parents[6])} (64x32 RGBA)")

    # 2. Layer 2 / humanoid leggings (64x32 RGBA)
    layer2 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px2 = layer2.load()
    _draw_pattern(px2, 20, 20, [
        "........",
        "........",
        "........",
        "........",
        "........",
        "........",
        "........",
        "GGBYYBGG",
        "KKBYOBKK",
        "GGgYYgGG",
        "GGHGGHGG",
        "gGGGGGGg",
    ], pal)
    _draw_pattern(px2, 32, 20, [
        "........",
        "........",
        "........",
        "........",
        "........",
        "........",
        "........",
        "GGgGGgGG",
        "gGHHHHGg",
        "GGgGGgGG",
        "GHGGGGHG",
        "gGGGGGGg",
    ], pal)
    _draw_pattern(px2, 16, 20, [
        "....", "....", "....", "....", "....", "....", "....",
        "GBBG", "KBBK", "GGGG", "GGHG", "gGGg",
    ], pal)
    _draw_pattern(px2, 28, 20, [
        "....", "....", "....", "....", "....", "....", "....",
        "GBBG", "KBBK", "GGGG", "GHGG", "gGGg",
    ], pal)
    _paint_doom_leg(px2, pal, 0, 16, is_leggings=True)

    layer2_paths = [
        EQUIP_LEGGINGS_DIR / "doom.png",
        LEGACY_ARMOR_DIR / "doom_layer_2.png",
    ]
    for p in layer2_paths:
        layer2.save(p)
        print(f"Generated {p.relative_to(p.parents[6])} (64x32 RGBA)")

    # 3. Full-body 64x64 player skin overlay (textures/entity/doom_skin.png)
    skin = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    pxs = skin.load()
    _paint_doom_head_and_hood(pxs, pal)
    _paint_doom_torso(pxs, pal, include_overlay=True)
    _paint_doom_arm(pxs, pal, 40, 16, outer_left=False)     # right arm
    _paint_doom_arm(pxs, pal, 32, 48, outer_left=True)      # left arm
    _paint_doom_arm_overlay(pxs, pal, 40, 32)               # right sleeve
    _paint_doom_arm_overlay(pxs, pal, 48, 48)               # left sleeve
    _paint_doom_leg(pxs, pal, 0, 16, is_leggings=False)     # right leg
    _paint_doom_leg(pxs, pal, 16, 48, is_leggings=False)    # left leg
    _paint_doom_leg_overlay(pxs, pal, 0, 32)                # right pants
    _paint_doom_leg_overlay(pxs, pal, 0, 48)                # left pants

    skin_path = ENTITY_DIR / "doom_skin.png"
    skin.save(skin_path)
    print(f"Generated {skin_path.relative_to(skin_path.parents[6])} (64x64 RGBA)")


def _paint_standard_box_faces(px, x0, y0, top_col, bot_col, front_rows, right_rows, left_rows, back_rows, pal):
    _fill(px, x0 + 4, y0, 4, 4, top_col)
    _fill(px, x0 + 8, y0, 4, 4, bot_col)
    _draw_pattern(px, x0, y0 + 4, right_rows, pal)
    _draw_pattern(px, x0 + 4, y0 + 4, front_rows, pal)
    _draw_pattern(px, x0 + 8, y0 + 4, left_rows, pal)
    _draw_pattern(px, x0 + 12, y0 + 4, back_rows, pal)


def _paint_head(px, top_rows, bot_col, front_rows, right_rows, left_rows, back_rows, pal, hat_overlay=None):
    _draw_pattern(px, 8, 0, top_rows, pal)
    _fill(px, 16, 0, 8, 8, bot_col)
    _draw_pattern(px, 0, 8, right_rows, pal)
    _draw_pattern(px, 8, 8, front_rows, pal)
    _draw_pattern(px, 16, 8, left_rows, pal)
    _draw_pattern(px, 24, 8, back_rows, pal)
    if hat_overlay:
        htop, hfront, hright, hleft, hback = hat_overlay
        if htop:
            _draw_pattern(px, 40, 0, htop, pal)
        if hfront:
            _draw_pattern(px, 40, 8, hfront, pal)
        if hright:
            _draw_pattern(px, 32, 8, hright, pal)
        if hleft:
            _draw_pattern(px, 48, 8, hleft, pal)
        if hback:
            _draw_pattern(px, 56, 8, hback, pal)


def _paint_torso(px, top_col, bot_col, front_rows, right_rows, left_rows, back_rows, pal, overlay=None):
    _fill(px, 20, 16, 8, 4, top_col)
    _fill(px, 28, 16, 8, 4, bot_col)
    _draw_pattern(px, 16, 20, right_rows, pal)
    _draw_pattern(px, 20, 20, front_rows, pal)
    _draw_pattern(px, 28, 20, left_rows, pal)
    _draw_pattern(px, 32, 20, back_rows, pal)
    if overlay:
        ofront, oright, oleft, oback = overlay
        if ofront:
            _draw_pattern(px, 20, 36, ofront, pal)
        if oright:
            _draw_pattern(px, 16, 36, oright, pal)
        if oleft:
            _draw_pattern(px, 28, 36, oleft, pal)
        if oback:
            _draw_pattern(px, 32, 36, oback, pal)


def _save_hero_suit(name, pal, head_spec, torso_spec, arm_rows, arm_top, arm_bot, leg_rows, leg_top, leg_bot,
                    leggings_rows, leggings_torso_front, leggings_torso_side, leggings_torso_back,
                    arm_overlay=None, leg_overlay=None):
    """Save 64x32 humanoid armor, 64x32 leggings, and 64x64 full-body skin overlay for a hero."""
    top_rows, hbot, hfront, hright, hleft, hback, hat_overlay = head_spec
    ttop, tbot, tfront, tright, tleft, tback, torso_overlay = torso_spec

    # 1. Layer 1 / humanoid equipment (64x32)
    l1 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px1 = l1.load()
    _paint_head(px1, top_rows, hbot, hfront, hright, hleft, hback, pal, hat_overlay=hat_overlay)
    _paint_torso(px1, ttop, tbot, tfront, tright, tleft, tback, pal, overlay=None)
    _paint_standard_box_faces(px1, 40, 16, arm_top, arm_bot, arm_rows, arm_rows, arm_rows, arm_rows, pal)
    _paint_standard_box_faces(px1, 0, 16, leg_top, leg_bot, leg_rows, leg_rows, leg_rows, leg_rows, pal)
    p1 = EQUIP_HUMANOID_DIR / f"{name}.png"
    l1.save(p1)
    print(f"Generated {p1.relative_to(p1.parents[6])} (64x32 RGBA)")

    # 2. Layer 2 / humanoid leggings (64x32)
    l2 = Image.new("RGBA", (64, 32), (0, 0, 0, 0))
    px2 = l2.load()
    _draw_pattern(px2, 20, 20, leggings_torso_front, pal)
    _draw_pattern(px2, 16, 20, leggings_torso_side, pal)
    _draw_pattern(px2, 28, 20, leggings_torso_side, pal)
    _draw_pattern(px2, 32, 20, leggings_torso_back, pal)
    _paint_standard_box_faces(px2, 0, 16, leg_top, leg_bot, leggings_rows, leggings_rows, leggings_rows, leggings_rows, pal)
    p2 = EQUIP_LEGGINGS_DIR / f"{name}.png"
    l2.save(p2)
    print(f"Generated {p2.relative_to(p2.parents[6])} (64x32 RGBA)")

    # 3. Full-body 64x64 player skin overlay
    sk = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    pxs = sk.load()
    _paint_head(pxs, top_rows, hbot, hfront, hright, hleft, hback, pal, hat_overlay=hat_overlay)
    _paint_torso(pxs, ttop, tbot, tfront, tright, tleft, tback, pal, overlay=torso_overlay)
    _paint_standard_box_faces(pxs, 40, 16, arm_top, arm_bot, arm_rows, arm_rows, arm_rows, arm_rows, pal)
    _paint_standard_box_faces(pxs, 32, 48, arm_top, arm_bot, arm_rows, arm_rows, arm_rows, arm_rows, pal)
    _paint_standard_box_faces(pxs, 0, 16, leg_top, leg_bot, leg_rows, leg_rows, leg_rows, leg_rows, pal)
    _paint_standard_box_faces(pxs, 16, 48, leg_top, leg_bot, leg_rows, leg_rows, leg_rows, leg_rows, pal)
    if arm_overlay:
        for fx in (0, 4, 8, 12):
            _draw_pattern(pxs, 40 + fx, 36, arm_overlay, pal)
            _draw_pattern(pxs, 48 + fx, 52, arm_overlay, pal)
    if leg_overlay:
        for fx in (0, 4, 8, 12):
            _draw_pattern(pxs, 0 + fx, 36, leg_overlay, pal)
            _draw_pattern(pxs, 0 + fx, 52, leg_overlay, pal)
    ps = ENTITY_DIR / f"{name}_skin.png"
    sk.save(ps)
    print(f"Generated {ps.relative_to(ps.parents[6])} (64x64 RGBA)")


def generate_extra_hero_suits():
    for d in (EQUIP_HUMANOID_DIR, EQUIP_LEGGINGS_DIR, ENTITY_DIR):
        d.mkdir(parents=True, exist_ok=True)

    # ── THOR: Dark metallic Asgardian armor, 6 silver discs, crimson cape, winged helm ──
    thor_pal = {
        "k": (18, 22, 30, 255),      # obsidian trim
        "D": (34, 42, 56, 255),      # dark Asgardian gunmetal
        "M": (56, 68, 86, 255),      # slate metal
        "S": (172, 188, 206, 255),   # bright silver disc / wing
        "L": (228, 238, 248, 255),   # specular silver shine
        "R": (166, 24, 30, 255),     # crimson cape
        "r": (110, 14, 18, 255),     # dark cape fold
        "H": (212, 46, 52, 255),     # cape highlight
        "B": (62, 198, 255, 255),    # storm cyan eye / rune glow
        "W": (224, 248, 255, 255),   # bright lightning eye core
        "G": (218, 178, 66, 255),    # subtle gold buckle
    }
    _save_hero_suit(
        "thor", thor_pal,
        head_spec=(
            ["kDDSSDDk", "DMLLLLMD", "DSMMMMMD", "DMMMMMMD", "DMMMMMMD", "DSMMMMMD", "DMLLLLMD", "kDDSSDDk"],
            thor_pal["k"],
            ["kDDLLDDk", "DSMMMMMD", "DMk..kMD", "DBW..WBD", "DS....SD", "kD....Dk", "kDD..DDk", ".k....k."],
            ["kDDSSDDk", "DMLSSSMD", "DMLLSLMD", "DSSMMMSD", "DMMSSMMD", "kDMSSMDk", "kDDMMDDk", ".kDDDDk."],
            ["kDDSSDDk", "DMSSSLMD", "DMLSLMMD", "DSSMMMSD", "DMMSSMMD", "kDMSSMDk", "kDDMMDDk", ".kDDDDk."],
            ["kDDSSDDk", "DMLLLLMD", "DSSMMSSD", "DMMSSMMD", "DMMMMMMD", "kDDSSDDk", "kDDMMDDk", ".kDDDDk."],
            (
                ["..L..L..", ".SL..LS.", ".SM..MS.", "........", "........", "........", "........", "........"],
                ["L.SSSS.L", "S......S", "........", "........", "........", "........", "........", "........"],
                ["....LL..", "...SLLS.", "..SSLLS.", "..SMMMS.", ".kS..Sk.", "........", "........", "........"],
                ["..LL....", ".SLLS...", ".SLLSS..", ".SMMMS..", ".kS..Sk.", "........", "........", "........"],
                ["L.SSSS.L", "SSMMMMSS", "kDDSSDDk", "........", "........", "........", "........", "........"],
            ),
        ),
        torso_spec=(
            thor_pal["R"], thor_pal["k"],
            ["RDMSSMDR", "RSLDDLSR", "DMSkDMMD", "DSMDDSMD", "DMMDDMMD", "DSMDDSMD", "DMMDDMMD", "kDGSSGDk", "kDMSSMDk", "DMSMMDMD", "DMMSSMMD", "kDDDDDDk"],
            ["RRMD", "RLMD", "DMMD", "DSMD", "DMMD", "DSMD", "DMMD", "kDDk", "DMMD", "DMMD", "kDDk", "kkkk"],
            ["DMRR", "DMLR", "DMMD", "DMSD", "DMMD", "DMSD", "DMMD", "kDDk", "DMMD", "DMMD", "kDDk", "kkkk"],
            ["rRHHHHRr", "RRrHHrRR", "RHrRRrHR", "RHrRRrHR", "RHrRRrHR", "RRrHHrRR", "RRrHHrRR", "RHrRRrHR", "RHrRRrHR", "RHrRRrHR", "RRrHHrRR", "rRHHHHRr"],
            (
                ["RS....SR", "SL....LS", "........", "........", "........", "........", "........", "..GSSG..", "........", "........", "........", "........"],
                ["rR..", "rR..", "....", "....", "....", "....", "....", "....", "....", "....", "....", "...."],
                ["..Rr", "..Rr", "....", "....", "....", "....", "....", "....", "....", "....", "....", "...."],
                ["rRHHHHRr", "RRrHHrRR", "RHrRRrHR", "RHrRRrHR", "RHrRRrHR", "RRrHHrRR", "RRrHHrRR", "RHrRRrHR", "RHrRRrHR", "RHrRRrHR", "RRrHHrRR", "rRHHHHRr"],
            ),
        ),
        arm_rows=["SMMS", "DMMD", "kDDk", "SMMS", "DMMD", "BSSB", "SMMS", "DMMD", "LSSL", "DMMD", "kSSk", "kkkk"],
        arm_top=thor_pal["S"], arm_bot=thor_pal["k"],
        leg_rows=["DMMD", "DMMD", "DMMD", "DMMD", "kSSk", "DMMD", "SMMS", "LSSL", "SMMS", "DMMD", "LSSL", "kkkk"],
        leg_top=thor_pal["D"], leg_bot=thor_pal["k"],
        leggings_rows=["DMMD", "SMMS", "DMMD", "DMMD", "kSSk", "DMMD", "DMMD", "kDDk", "....", "....", "....", "...."],
        leggings_torso_front=["........"] * 7 + ["kDGSSGDk", "kDMSSMDk", "DMSMMDMD", "DMMSSMMD", "kDDDDDDk"],
        leggings_torso_side=["...."] * 7 + ["kDDk", "DMMD", "DMMD", "kDDk", "kkkk"],
        leggings_torso_back=["........"] * 7 + ["rRHHHHRr", "RRrHHrRR", "RHrRRrHR", "RHrRRrHR", "rRHHHHRr"],
        arm_overlay=["SLSS", "....", "....", "....", "....", "B..B", "....", "....", "LSSL", "....", "....", "...."],
        leg_overlay=["....", "....", "....", "....", "SLLS", "....", "....", "SLLS", "MSSM", "....", "....", "...."],
    )

    # ── MR. FANTASTIC: Blue & white Fantastic Four jumpsuit, black boots/gloves, '4' emblem ──
    mf_pal = {
        "k": (18, 22, 28, 255),      # black gloves/boots/emblem outline
        "d": (24, 30, 38, 255),      # dark charcoal highlight
        "b": (14, 58, 138, 255),     # deep F4 blue shadow
        "B": (26, 98, 206, 255),     # iconic F4 royal blue
        "L": (58, 138, 236, 255),    # blue suit highlight
        "W": (242, 246, 252, 255),   # crisp F4 white collar / belt / emblem
        "S": (198, 210, 226, 255),   # soft white shade
        "T": (188, 198, 212, 255),   # Reed's silver temples
        "C": (82, 186, 255, 255),    # subtle cyan elastic seam
    }
    _save_hero_suit(
        "mr_fantastic", mf_pal,
        head_spec=(
            ["........"] * 8,
            (0, 0, 0, 0),
            ["........"] * 8,
            ["........", "........", "........", "TT......", "TT......", "........", "........", "........"],
            ["........", "........", "........", "......TT", "......TT", "........", "........", "........"],
            ["........"] * 8,
            (None, None, None, None, None),
        ),
        torso_spec=(
            mf_pal["W"], mf_pal["b"],
            ["bWWSSWWb", "BLkWkWLB", "BLkWkWLB", "BLkkkkLB", "BLWWkWLB", "BLWWkWLB", "BLWWWWLB", "bBBLLBBb", "SSSSSSSS", "WWWWWWWW", "bBBBBBBb", "bBLBBLBb"],
            ["bWWb", "BLLB", "BBBB", "BBBB", "BBBB", "BBBB", "BBBB", "bBBb", "SSSS", "WWWW", "BBBB", "bBBb"],
            ["bWWb", "BLLB", "BBBB", "BBBB", "BBBB", "BBBB", "BBBB", "bBBb", "SSSS", "WWWW", "BBBB", "bBBb"],
            ["bWWSSWWb", "bBLLLLBb", "BLBBBBLB", "BBBBBBBB", "bBLBBLBb", "BBBBBBBB", "bBBBBBBb", "bBLBBLBb", "SSSSSSSS", "WWWWWWWW", "bBBBBBBb", "bBLBBLBb"],
            (
                ["..W..W..", "...WW...", "........", "........", "........", "........", "........", "........", "........", "WWWWWWWW", "........", "........"],
                None, None, None,
            ),
        ),
        arm_rows=["BLLB", "BBBB", "bBBb", "BBBB", "BLLB", "BBBB", "SSSS", "WWWW", "kddk", "kkkk", "kddk", "kkkk"],
        arm_top=mf_pal["L"], arm_bot=mf_pal["k"],
        leg_rows=["bBBb", "BBBB", "BLLB", "BBBB", "bBBb", "BBBB", "SSSS", "WWWW", "kddk", "kkkk", "kddk", "kkkk"],
        leg_top=mf_pal["B"], leg_bot=mf_pal["k"],
        leggings_rows=["bBBb", "BBBB", "BLLB", "BBBB", "bBBb", "BBBB", "bBBb", "kddk", "....", "....", "....", "...."],
        leggings_torso_front=["........"] * 7 + ["bBBLLBBb", "SSSSSSSS", "WWWWWWWW", "bBBBBBBb", "bBLBBLBb"],
        leggings_torso_side=["...."] * 7 + ["bBBb", "SSSS", "WWWW", "BBBB", "bBBb"],
        leggings_torso_back=["........"] * 7 + ["bBLBBLBb", "SSSSSSSS", "WWWWWWWW", "bBBBBBBb", "bBLBBLBb"],
        arm_overlay=["....", "....", "....", "....", "....", "....", "WWWW", "....", "k..k", "....", "....", "...."],
        leg_overlay=["....", "....", "....", "....", "....", "....", "WWWW", "....", "kddk", "....", "....", "...."],
    )

    # ── HUMAN TORCH: Blazing orange-red glowing Fantastic Four suit with flame highlights ──
    ht_pal = {
        "k": (96, 18, 8, 255),       # deep charred crimson outline
        "R": (176, 36, 12, 255),     # fiery red-orange base
        "O": (236, 92, 16, 255),     # blazing orange suit
        "F": (255, 162, 24, 255),    # bright flame gold
        "Y": (255, 224, 68, 255),    # solar yellow highlight
        "W": (255, 252, 214, 255),   # white-hot flame core / '4'
    }
    _save_hero_suit(
        "human_torch", ht_pal,
        head_spec=(
            ["kROFFORk", "ROFYYFOR", "OFYWWYFO", "FYWWWWYF", "FYWWWWYF", "OFYWWYFO", "ROFYYFOR", "kROFFORk"],
            ht_pal["k"],
            ["kROFFORk", "OFYWWYFO", "OOFOOFOO", "OOWOOWOO", "ROFYYFOR", "OOFFFFOO", "kROOFORk", "kROFFORk"],
            ["kROFFORk", "ROFYYFOR", "OFYWWYFO", "OFFYYFFO", "ROOFFOOR", "kROFFORk", "kROOOORk", "kkROORkk"],
            ["kROFFORk", "ROFYYFOR", "OFYWWYFO", "OFFYYFFO", "ROOFFOOR", "kROFFORk", "kROOOORk", "kkROORkk"],
            ["kROFFORk", "ROFYYFOR", "OFYWWYFO", "FYWWWWYF", "OFYWWYFO", "ROFYYFOR", "kROFFORk", "kkROORkk"],
            (
                ["Y.F..F.Y", ".Y.WW.Y.", "..FYYF..", "F..YY..F", "Y......Y", "..F..F..", "F.Y..Y.F", "Y..FF..Y"],
                ["Y.F..F.Y", "F......F", "........", "........", "........", "........", "........", "........"],
                ["Y.F..F.Y", "F.Y..Y.F", "........", "........", "........", "........", "........", "........"],
                ["Y.F..F.Y", "F.Y..Y.F", "........", "........", "........", "........", "........", "........"],
                ["Y.F..F.Y", "F.Y..Y.F", "........", "........", "........", "........", "........", "........"],
            ),
        ),
        torso_spec=(
            ht_pal["F"], ht_pal["k"],
            ["kRFFFFRk", "ROkYkYOR", "OFkYkYFO", "OFkkkkFO", "OFYYkYFO", "OFYYkYFO", "ROYYYYOR", "kROFFORk", "FFFFFFFF", "YYYYYYYY", "kROFFORk", "ROFYYFOR"],
            ["kROk", "ROFR", "OFYO", "OFYO", "ROFR", "OFYO", "ROFR", "kROk", "FFFF", "YYYY", "ROFR", "kROk"],
            ["kROk", "ROFR", "OFYO", "OFYO", "ROFR", "OFYO", "ROFR", "kROk", "FFFF", "YYYY", "ROFR", "kROk"],
            ["kRFFFFRk", "ROFYYFOR", "OFYWWYFO", "OFYWWYFO", "ROFYYFOR", "OFYWWYFO", "ROFYYFOR", "kROFFORk", "FFFFFFFF", "YYYYYYYY", "kROFFORk", "ROFYYFOR"],
            (
                ["F..WW..F", "Y......Y", "........", "........", "........", "........", "........", "........", "........", "Y.WWWW.Y", "F......F", "Y.F..F.Y"],
                None, None,
                ["Y..FF..Y", ".F.WW.F.", "Y..YY..Y", "F..FF..F", ".Y.WW.Y.", "F..YY..F", "Y..FF..Y", "F..WW..F", "Y..YY..Y", ".F.FF.F.", "Y..WW..Y", "F..YY..F"],
            ),
        ),
        arm_rows=["ROOR", "OFFO", "FYYF", "YWWY", "FYYF", "OFFO", "ROOR", "OFFO", "FYYF", "YWWY", "FYYF", "kRRk"],
        arm_top=ht_pal["Y"], arm_bot=ht_pal["R"],
        leg_rows=["kRRk", "ROOR", "OFFO", "FYYF", "YWWY", "FYYF", "OFFO", "ROOR", "OFFO", "FYYF", "YWWY", "kRRk"],
        leg_top=ht_pal["O"], leg_bot=ht_pal["R"],
        leggings_rows=["kRRk", "ROOR", "OFFO", "FYYF", "FYYF", "OFFO", "ROOR", "kRRk", "....", "....", "....", "...."],
        leggings_torso_front=["........"] * 7 + ["kROFFORk", "FFFFFFFF", "YYYYYYYY", "kROFFORk", "ROFYYFOR"],
        leggings_torso_side=["...."] * 7 + ["kROk", "FFFF", "YYYY", "ROFR", "kROk"],
        leggings_torso_back=["........"] * 7 + ["kROFFORk", "FFFFFFFF", "YYYYYYYY", "kROFFORk", "ROFYYFOR"],
        arm_overlay=["Y..Y", "F..F", "....", "....", "Y..Y", "....", "F..F", "....", "Y..Y", "W..W", "....", "...."],
        leg_overlay=["....", "F..F", "....", "Y..Y", "....", "....", "F..F", "....", "Y..Y", "W..W", "....", "...."],
    )

    # ── INVISIBLE WOMAN: Sleek blue & white Fantastic Four suit with light cyan psionic trim ──
    iw_pal = {
        "k": (18, 28, 48, 255),      # dark navy emblem outline
        "b": (16, 62, 146, 255),     # deep F4 blue
        "B": (34, 114, 224, 255),    # vibrant cobalt blue
        "L": (84, 162, 246, 255),    # sleek sky blue highlight
        "W": (244, 248, 255, 255),   # crisp white collar / belt / '4'
        "C": (106, 234, 255, 255),   # light cyan psionic trim
        "c": (196, 248, 255, 255),   # bright psionic shimmer
        "H": (236, 206, 116, 255),   # subtle blonde hair trim
    }
    _save_hero_suit(
        "invisible_woman", iw_pal,
        head_spec=(
            ["........"] * 8,
            (0, 0, 0, 0),
            ["........", "........", "........", "........", "........", "........", "........", "........"],
            ["........"] * 8,
            ["........"] * 8,
            ["........"] * 8,
            (
                ["HHHHHHHH", "H..CC..H", "........", "........", "........", "........", "........", "........"],
                ["cCCCCCCc", "H......H", "........", "........", "........", "........", "........", "........"],
                ["cCCCCCCc", "HHHHHHHH", "........", "........", "........", "........", "........", "........"],
                ["cCCCCCCc", "HHHHHHHH", "........", "........", "........", "........", "........", "........"],
                ["cCCCCCCc", "HHHHHHHH", "HH....HH", "........", "........", "........", "........", "........"],
            ),
        ),
        torso_spec=(
            iw_pal["W"], iw_pal["b"],
            ["cWWCCWWc", "BLkWkWLB", "BLkWkWLB", "BLkkkkLB", "BLWWkWLB", "BLWWkWLB", "BLWWWWLB", "bCCLLCCb", "CCCCCCCC", "WWWWWWWW", "bBBBBBBb", "cBLBBLBc"],
            ["cWWc", "BLLB", "BBBB", "BBBB", "BBBB", "BBBB", "BBBB", "bCCb", "CCCC", "WWWW", "BBBB", "cBBc"],
            ["cWWc", "BLLB", "BBBB", "BBBB", "BBBB", "BBBB", "BBBB", "bCCb", "CCCC", "WWWW", "BBBB", "cBBc"],
            ["cWWCCWWc", "bBLLLLBb", "BLBBBBLB", "BBBBBBBB", "cBLBBLBc", "BBBBBBBB", "bBBBBBBb", "bCCLLCCb", "CCCCCCCC", "WWWWWWWW", "bBBBBBBb", "cBLBBLBc"],
            (
                ["C..WW..C", ".cWWWWc.", "........", "........", "........", "........", "........", "C......C", "cCCCCCCc", "........", "........", "........"],
                None, None,
                ["C..cc..C", "........", "........", "........", "........", "........", "........", "........", "cCCCCCCc", "........", "........", "........"],
            ),
        ),
        arm_rows=["BLLB", "BBBB", "bCCb", "BBBB", "BLLB", "BBBB", "CCCC", "WWWW", "BBBB", "BLLB", "CCCC", "cBBc"],
        arm_top=iw_pal["C"], arm_bot=iw_pal["b"],
        leg_rows=["bBBb", "BBBB", "BLLB", "BBBB", "bCCb", "BBBB", "CCCC", "WWWW", "BBBB", "BLLB", "CCCC", "cBBc"],
        leg_top=iw_pal["B"], leg_bot=iw_pal["b"],
        leggings_rows=["bBBb", "BBBB", "BLLB", "BBBB", "bCCb", "BBBB", "bBBb", "cCCc", "....", "....", "....", "...."],
        leggings_torso_front=["........"] * 7 + ["bCCLLCCb", "CCCCCCCC", "WWWWWWWW", "bBBBBBBb", "cBLBBLBc"],
        leggings_torso_side=["...."] * 7 + ["bCCb", "CCCC", "WWWW", "BBBB", "cBBc"],
        leggings_torso_back=["........"] * 7 + ["bCCLLCCb", "CCCCCCCC", "WWWWWWWW", "bBBBBBBb", "cBLBBLBc"],
        arm_overlay=["cCCc", "....", "....", "....", "....", "....", "cCCc", "....", "....", "....", "cCCc", "...."],
        leg_overlay=["....", "....", "....", "....", "cCCc", "....", "cCCc", "....", "....", "....", "cCCc", "...."],
    )

    # ── THE THING: Craggy orange rocky stone skin with blue Fantastic Four trunks & belt ──
    th_pal = {
        "k": (94, 42, 16, 255),      # deep terracotta crack / mortar
        "D": (148, 72, 26, 255),     # dark craggy stone
        "O": (204, 112, 38, 255),    # classic orange rock plate
        "L": (236, 152, 62, 255),    # warm amber rock highlight
        "S": (248, 186, 102, 255),   # sunlit stone edge
        "b": (16, 56, 134, 255),     # deep blue trunks
        "B": (28, 102, 212, 255),    # classic F4 blue trunks
        "W": (242, 246, 252, 255),   # white belt stripe / buckle
        "E": (132, 218, 255, 255),   # bright blue eyes
    }
    _save_hero_suit(
        "the_thing", th_pal,
        head_spec=(
            ["kOOLkOOk", "OOLOOSLO", "OOkDkOOk", "LOOkkOOL", "kDLOOOLD", "OOLkDOOL", "kOOkOOLk", "DOOLkOOk"],
            th_pal["k"],
            ["kLSLLSLk", "kLLLLLLk", "DkEOOEDk", "OOLkOLOO", "kDDkODDk", "OOkOOLOk", "kDLOOLDk", "kOOkOOOk"],
            ["kOOLkOOk", "OOLOOOLO", "kDkOOkDk", "OOLOOOLD", "kOOLkOOk", "DOOLOOkO", "kOOkDOOk", "kOOLkDDk"],
            ["kOOkLOOk", "OLOOOLOO", "kDkOOkDk", "DLOOOLOO", "kOOkLOOk", "OkOOLOOD", "kOODkOOk", "kDDkLOOk"],
            ["kOOLkOOk", "OOSLOOLO", "kDkOOLkD", "OOLkOOLO", "kDLOOOLD", "OOkOOLkO", "kOOLkOOk", "kDDkOODk"],
            (
                ["S.L..L.S", "........", "........", "........", "........", "........", "........", "........"],
                ["LSSLkSSL", "........", "........", "........", "........", "........", "........", "........"],
                None, None, None,
            ),
        ),
        torso_spec=(
            th_pal["O"], th_pal["b"],
            ["kOOLkLOk", "OOSLkSLO", "kDDkOODk", "OOLOOLOO", "kOOkDOOk", "OLOOOOLO", "kDLOOLDk", "bWWWWWWb", "BBBBBBBB", "bBWWWWBb", "BBBBBBBB", "bBBBBBBb"],
            ["kOOk", "OSLO", "kDDk", "OOLO", "kOOk", "OLOO", "kDOk", "bWWb", "BBBB", "bBBb", "BBBB", "bBBb"],
            ["kOOk", "OLSO", "kDDk", "OLOO", "kOOk", "OOLO", "kODk", "bWWb", "BBBB", "bBBb", "BBBB", "bBBb"],
            ["kOOLkLOk", "OSLOOSLO", "kDDkOODk", "OOLkOOLO", "kOOkDOOk", "LOOOLOOk", "kDLOOLDk", "bWWWWWWb", "BBBBBBBB", "bBBBBBBb", "BBBBBBBB", "bBBBBBBb"],
            (
                ["L..k..L.", "........", "........", "........", "........", "........", "........", "........", "........", "...WW...", "........", "........"],
                None, None, None,
            ),
        ),
        arm_rows=["kOSk", "OLLk", "kDDk", "OOLO", "kOOk", "LOOD", "kDDk", "OSLO", "kOOk", "LOOL", "kDDk", "kOOk"],
        arm_top=th_pal["L"], arm_bot=th_pal["D"],
        leg_rows=["bBBb", "BBBB", "bBBb", "kDDk", "OSLO", "kOOk", "LOOD", "kDDk", "OOLO", "kOOk", "LOOL", "kDDk"],
        leg_top=th_pal["B"], leg_bot=th_pal["k"],
        leggings_rows=["bBBb", "BBBB", "bBBb", "kDDk", "OSLO", "kOOk", "LOOD", "kDDk", "....", "....", "....", "...."],
        leggings_torso_front=["........"] * 7 + ["bWWWWWWb", "BBBBBBBB", "bBWWWWBb", "BBBBBBBB", "bBBBBBBb"],
        leggings_torso_side=["...."] * 7 + ["bWWb", "BBBB", "bBBb", "BBBB", "bBBb"],
        leggings_torso_back=["........"] * 7 + ["bWWWWWWb", "BBBBBBBB", "bBBBBBBb", "BBBBBBBB", "bBBBBBBb"],
        arm_overlay=["S..S", "....", "....", "....", "....", "....", "....", "L..L", "....", "....", "....", "...."],
        leg_overlay=["....", "....", "....", "....", "S..S", "....", "....", "....", "....", "L..L", "....", "...."],
    )


def ensure_item_and_equipment_jsons():
    """Write canonical 1.21.11 item definitions, item models, and equipment layer JSONs."""
    import json

    base = Path(__file__).resolve().parent.parent / "src/main/resources/assets/doomsdayheroes"
    items_dir = base / "items"
    models_dir = base / "models/item"
    equip_dir = base / "equipment"
    for d in (items_dir, models_dir, equip_dir):
        d.mkdir(parents=True, exist_ok=True)

    all_items = [
        "stormbreaker_shard", "latverian_mask", "elastic_serum", "solar_flare",
        "psionic_core", "cosmic_stone", "nanotech_node", "super_soldier_serum",
        "doom_chestplate", "doom_leggings", "doom_boots",
    ]
    handheld_items = {"stormbreaker_shard"}

    for name in all_items:
        item_def = {
            "model": {
                "type": "minecraft:model",
                "model": f"doomsdayheroes:item/{name}",
            }
        }
        (items_dir / f"{name}.json").write_text(json.dumps(item_def, indent=2) + "\n", encoding="utf-8")

        model_def = {
            "parent": "minecraft:item/handheld" if name in handheld_items else "minecraft:item/generated",
            "textures": {
                "layer0": f"doomsdayheroes:item/{name}",
            }
        }
        (models_dir / f"{name}.json").write_text(json.dumps(model_def, indent=2) + "\n", encoding="utf-8")

    heroes = ["doom", "thor", "mr_fantastic", "human_torch", "invisible_woman", "the_thing"]
    for hero in heroes:
        equip_def = {
            "layers": {
                "humanoid": [{"texture": f"doomsdayheroes:{hero}"}],
                "humanoid_leggings": [{"texture": f"doomsdayheroes:{hero}"}],
            }
        }
        (equip_dir / f"{hero}.json").write_text(json.dumps(equip_def, indent=2) + "\n", encoding="utf-8")

    print(f"Verified/wrote {len(all_items)} item definitions, {len(all_items)} item models, and {len(heroes)} equipment JSONs")


if __name__ == "__main__":
    generate_all()

