#!/usr/bin/env python3
"""Build the mod icons from the Zombie Golem face and Infected Core sprite."""

from pathlib import Path
from PIL import Image

ROOT = Path(__file__).resolve().parent.parent
TEXTURE = ROOT / "src/main/resources/assets/zombiegolems/textures/entity/zombie_golem.png"
CORE = ROOT / "src/main/resources/assets/zombiegolems/textures/item/infected_core.png"
ICON_400 = ROOT / "media/icon-400.png"
ICON_128 = ROOT / "src/main/resources/assets/zombiegolems/icon.png"

BACKGROUND = (24, 38, 30, 255)


def build():
    texture = Image.open(TEXTURE).convert("RGBA")
    core = Image.open(CORE).convert("RGBA")

    # 40x40 pixel canvas: the 8x10 front head face at 3x nearest-neighbour,
    # then the native 16x16 Infected Core sprite over the lower right.
    canvas = Image.new("RGBA", (40, 40), BACKGROUND)
    head = texture.crop((8, 8, 16, 18)).resize((24, 30), Image.NEAREST)
    canvas.alpha_composite(head, (8, 3))
    canvas.alpha_composite(core, (12, 22))

    canvas.resize((400, 400), Image.NEAREST).save(ICON_400)
    canvas.resize((128, 128), Image.NEAREST).save(ICON_128)
    print(f"Wrote {ICON_400} and {ICON_128}")


if __name__ == "__main__":
    build()
