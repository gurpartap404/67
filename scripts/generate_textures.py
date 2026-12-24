#!/usr/bin/env python3
"""Generate crisp 16x16 pixel-art item textures for Doomsday Heroes."""

from pathlib import Path
from PIL import Image

ASSETS_DIR = Path(__file__).resolve().parent.parent / "src/main/resources/assets/doomsdayheroes/textures"
OUT_DIR = ASSETS_DIR / "item"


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

    ensure_item_jsons()



def ensure_item_jsons():
    """Write canonical 1.21.11 item definitions and item models (no fake armor assets)."""
    import json

    base = Path(__file__).resolve().parent.parent / "src/main/resources/assets/doomsdayheroes"
    items_dir = base / "items"
    models_dir = base / "models/item"
    skins_dir = base / "textures/entity/skins"
    for d in (items_dir, models_dir, skins_dir):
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

    print(f"Verified/wrote {len(all_items)} item definitions and {len(all_items)} item models")


if __name__ == "__main__":
    generate_all()
