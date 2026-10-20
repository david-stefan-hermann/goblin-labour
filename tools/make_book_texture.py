#!/usr/bin/env python3
"""The guide book's item texture: vanilla's book bound in goblin skin, with a goblin face on the cover.

    python3 tools/make_book_texture.py [--jar <minecraft-client.jar>]

Starts like bcf-mod-template/tools/make-book-texture.py (vanilla's leather in one colour, here the goblin skin
green of goblin_skin.png), smooths vanilla's darker cover lines away and puts a face on the cover: two square eyes
side by side along the book's foot, their pupils facing each other, and a slanted mouth below them.
"""
import argparse
import io
import zipfile
from pathlib import Path

from PIL import Image

JAR = Path.home() / '.gradle/caches/fabric-loom/26.2/minecraft-client.jar'
OUT = Path(__file__).resolve().parent.parent / 'src/main/resources/assets/goblinlabour/textures/item/guide_book.png'
SKIN = (0x6B, 0xA0, 0x4A)  # goblin_skin.png's G
MAIN_RED = 0x65  # the red of the vanilla cover's main brown
EYE, PUPIL, MOUTH = (0xFF, 0xE4, 0x5A), (0xC0, 0x2A, 0x2A), (0x4F, 0x5C, 0x49)  # the mouth: a greenish dark grey
LINES = [(8, 4), (9, 5), (10, 6), (5, 6), (6, 7)]  # vanilla's darker strokes on the cover, painted over
MARK = {(7, 3): EYE, (8, 3): EYE, (7, 4): EYE, (8, 4): PUPIL,
        (10, 6): PUPIL, (11, 6): EYE, (10, 7): EYE, (11, 7): EYE,
        (5, 6): MOUTH, (6, 7): MOUTH, (7, 8): MOUTH}


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__.split('\n')[0])
    parser.add_argument('--jar', type=Path, default=JAR, help='a Minecraft client jar (default: Loom\'s for 26.2)')
    args = parser.parse_args()
    with zipfile.ZipFile(args.jar) as jar:
        book = Image.open(io.BytesIO(jar.read('assets/minecraft/textures/item/book.png'))).convert('RGBA')
    pixels = []
    for r, g, b, a in book.getdata():
        if a and max(r, g, b) - min(r, g, b) >= 16:  # the leather; the pages are grey
            f = r / MAIN_RED
            r, g, b = (min(255, round(c * f)) for c in SKIN)
        pixels.append((r, g, b, a))
    book.putdata(pixels)
    cover = book.getpixel((7, 5))
    for point in LINES:
        book.putpixel(point, cover)
    for point, colour in MARK.items():
        book.putpixel(point, colour + (255,))
    book.save(OUT)
    print(OUT)


if __name__ == '__main__':
    main()
