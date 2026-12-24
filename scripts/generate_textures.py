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


if __name__ == "__main__":
    generate_all()

