#!/usr/bin/env python3
"""Gera docs/banner.png a partir dos assets reais do app.

Usa o ícone da launcher, uma captura real do Painel e a paleta de
core/ui/src/main/kotlin/br/com/diecastcollector/ui/theme/Color.kt.
Uso: python3 tools/banner.py
"""
from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent.parent
ICON = ROOT / "app/src/main/res/drawable-nodpi/ic_launcher_foreground.png"
SHOT = ROOT / "docs/validacao-035-painel.png"
OUT = ROOT / "docs/banner.png"

# Paleta (Color.kt)
INK_BLACK = (0x12, 0x12, 0x12)
GRAPHITE = (0x1E, 0x1E, 0x1E)
SMOKY_GREY = (0x2C, 0x2C, 0x2C)
CHALK = (0xF4, 0xF1, 0xEE)
MUTED = (0x9A, 0x9A, 0x9A)
FLAME_RED = (0xD3, 0x24, 0x2B)
HOT_ORANGE = (0xF2, 0x6B, 0x21)

W, H = 1500, 500


def font(size: int, bold: bool = False) -> ImageFont.FreeTypeFont:
    base = Path("/usr/share/fonts/truetype/noto")
    name = "NotoSans-Bold.ttf" if bold else "NotoSans-Regular.ttf"
    return ImageFont.truetype(str(base / name), size)


def rounded_mask(size: tuple[int, int], radius: int) -> Image.Image:
    mask = Image.new("L", size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius, fill=255)
    return mask


def build() -> None:
    # 1. Fundo: gradiente escuro + brilho vermelho/laranja no canto superior esquerdo.
    bg = Image.new("RGB", (W, H))
    px = bg.load()
    for y in range(H):
        t = y / (H - 1)
        r = round(GRAPHITE[0] + (INK_BLACK[0] - GRAPHITE[0]) * t)
        g = round(GRAPHITE[1] + (INK_BLACK[1] - GRAPHITE[1]) * t)
        b = round(GRAPHITE[2] + (INK_BLACK[2] - GRAPHITE[2]) * t)
        for x in range(W):
            px[x, y] = (r, g, b)

    glow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.ellipse((-260, -320, 620, 560), fill=(*FLAME_RED, 70))
    gd.ellipse((220, 260, 700, 760), fill=(*HOT_ORANGE, 40))
    glow = glow.filter(ImageFilter.GaussianBlur(120))
    bg = Image.alpha_composite(bg.convert("RGBA"), glow)

    # Faixas diagonais sutis à direita, atrás do aparelho.
    stripes = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sd = ImageDraw.Draw(stripes)
    for i in range(6):
        x = 1010 + i * 78
        sd.polygon([(x, H), (x + 34, H), (x + 214, 0), (x + 180, 0)], fill=(*HOT_ORANGE, 14 + i * 3))
    bg = Image.alpha_composite(bg, stripes)

    # 2. Ícone da launcher sobre quadro preto arredondado.
    icon_size = 128
    icon_box = (72, 74, 72 + icon_size, 74 + icon_size)
    bg_draw = ImageDraw.Draw(bg)
    bg_draw.rounded_rectangle(icon_box, 30, fill=(1, 1, 1))
    icon = Image.open(ICON).convert("RGBA").resize((icon_size, icon_size), Image.LANCZOS)
    bg.alpha_composite(icon, (icon_box[0], icon_box[1]))
    bg_draw.rounded_rectangle(icon_box, 30, outline=(*SMOKY_GREY, 255), width=2)

    # 3. Textos.
    d = ImageDraw.Draw(bg)
    tx = 228
    d.text((tx, 76), "Diecast Collector", font=font(72, bold=True), fill=CHALK)
    d.rounded_rectangle((tx, 170, tx + 78, 176), 3, fill=FLAME_RED)
    d.text((tx, 190), "Catálogo offline de miniaturas 1:64", font=font(32), fill=CHALK)

    body = font(25)
    d.text((72, 268), "Do modelo ao exemplar: fotos, histórico, financeiro e relatórios.", font=body, fill=CHALK)
    d.text((72, 304), "Qualquer fabricante. Toda a coleção fica no aparelho.", font=body, fill=MUTED)

    # Selos.
    pills = ["100% offline", "Sem conta", "Backup local", "Android 8+"]
    x, y = 72, 392
    pf = font(22, bold=True)
    for label in pills:
        tw = d.textlength(label, font=pf)
        w = int(tw + 44)
        d.rounded_rectangle((x, y, x + w, y + 46), 23, fill=(*SMOKY_GREY, 210), outline=(*MUTED, 120))
        d.ellipse((x + 14, y + 18, x + 24, y + 28), fill=FLAME_RED)
        d.text((x + 32, y + 10), label, font=pf, fill=CHALK)
        x += w + 14

    # 4. Aparelho com a captura real do Painel.
    shot_h = 468
    shot_w = round(shot_h * 1080 / 1920)
    bezel = 9
    phone_w = shot_w + bezel * 2
    phone_h = shot_h + bezel * 2
    px0 = W - phone_w - 74
    py0 = 16

    shadow = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(shadow).rounded_rectangle(
        (px0 - 20, py0 - 6, px0 + phone_w + 20, py0 + phone_h + 30), 58, fill=(0, 0, 0, 170)
    )
    shadow = shadow.filter(ImageFilter.GaussianBlur(34))
    bg = Image.alpha_composite(bg, shadow)
    d = ImageDraw.Draw(bg)

    d.rounded_rectangle((px0, py0, px0 + phone_w, py0 + phone_h), 38, fill=(0x05, 0x05, 0x05))
    shot = Image.open(SHOT).convert("RGBA").resize((shot_w, shot_h), Image.LANCZOS)
    shot.putalpha(rounded_mask((shot_w, shot_h), 30))
    bg.alpha_composite(shot, (px0 + bezel, py0 + bezel))
    d.rounded_rectangle((px0, py0, px0 + phone_w, py0 + phone_h), 38, outline=(0x45, 0x45, 0x45), width=2)

    OUT.parent.mkdir(parents=True, exist_ok=True)
    bg.convert("RGB").save(OUT, optimize=True)
    print(f"ok: {OUT.relative_to(ROOT)} ({W}x{H})")


if __name__ == "__main__":
    build()
