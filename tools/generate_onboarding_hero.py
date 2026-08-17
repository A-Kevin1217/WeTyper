from pathlib import Path

from PIL import Image, ImageDraw, ImageFilter


WIDTH = 1440
HEIGHT = 900
SCALE = 2
OUT_DIR = Path("app/src/main/res/drawable-nodpi")


def rgba(hex_color, alpha=255):
    hex_color = hex_color.lstrip("#")
    return tuple(int(hex_color[i : i + 2], 16) for i in (0, 2, 4)) + (alpha,)


def lerp(a, b, t):
    return int(a + (b - a) * t)


def p(dark):
    if dark:
        return {
            "top": "#111827",
            "mid": "#172033",
            "bottom": "#102B2E",
            "surface": "#242B38",
            "surface2": "#1A2230",
            "surface3": "#2C3546",
            "outline": "#4A556B",
            "text": "#D9E2F5",
            "muted": "#7D8BA8",
            "weak": "#3A4458",
            "primary": "#8FB1FF",
            "primary_dark": "#365CB7",
            "primary_container": "#263B68",
            "tertiary": "#88D8D2",
            "tertiary_container": "#214B4A",
            "success": "#86DDA2",
            "success_container": "#224A31",
            "warning": "#F1C27A",
            "warning_container": "#503B1F",
            "shadow": rgba("#020713", 150),
        }
    return {
        "top": "#F8FAFF",
        "mid": "#EEF4FF",
        "bottom": "#DDE7FF",
        "surface": "#FFFFFF",
        "surface2": "#F5F7FF",
        "surface3": "#E9EFFB",
        "outline": "#D7DEEF",
        "text": "#5D6B8A",
        "muted": "#AAB6CE",
        "weak": "#D6DEEF",
        "primary": "#3F6DF6",
        "primary_dark": "#244FC4",
        "primary_container": "#DDE5FF",
        "tertiary": "#4B8F8C",
        "tertiary_container": "#D2F2EF",
        "success": "#2E7D32",
        "success_container": "#D9F2DD",
        "warning": "#B26A00",
        "warning_container": "#FFE7B8",
        "shadow": rgba("#63779F", 60),
    }


def sc_box(box):
    return tuple(int(v * SCALE) for v in box)


def gradient_bg(colors):
    img = Image.new("RGBA", (WIDTH * SCALE, HEIGHT * SCALE), rgba(colors["top"]))
    draw = ImageDraw.Draw(img)
    top = rgba(colors["top"])
    mid = rgba(colors["mid"])
    bottom = rgba(colors["bottom"])
    h = HEIGHT * SCALE
    for y in range(h):
        t = y / max(1, h - 1)
        if t < 0.52:
            local = t / 0.52
            color = tuple(lerp(top[i], mid[i], local) for i in range(3)) + (255,)
        else:
            local = (t - 0.52) / 0.48
            color = tuple(lerp(mid[i], bottom[i], local) for i in range(3)) + (255,)
        draw.line((0, y, WIDTH * SCALE, y), fill=color)

    # Broad material panels replace the previous scattered dots/blobs.
    panel = Image.new("RGBA", img.size, (0, 0, 0, 0))
    pd = ImageDraw.Draw(panel)
    pd.rounded_rectangle(sc_box((110, 100, 1330, 780)), radius=96 * SCALE, fill=rgba(colors["surface2"], 32))
    pd.rounded_rectangle(sc_box((250, 215, 1190, 850)), radius=120 * SCALE, fill=rgba(colors["tertiary_container"], 26))
    panel = panel.filter(ImageFilter.GaussianBlur(42 * SCALE))
    img.alpha_composite(panel)
    return img


def shadowed_round(img, box, radius, fill, outline=None, shadow=True, width=1):
    if shadow:
        layer = Image.new("RGBA", img.size, (0, 0, 0, 0))
        ld = ImageDraw.Draw(layer)
        sx = 0
        sy = int(22 * SCALE)
        offset = (sc_box(box)[0] + sx, sc_box(box)[1] + sy, sc_box(box)[2] + sx, sc_box(box)[3] + sy)
        ld.rounded_rectangle(offset, radius=int(radius * SCALE), fill=shadow if isinstance(shadow, tuple) else rgba("#203154", 55))
        layer = layer.filter(ImageFilter.GaussianBlur(42 * SCALE))
        img.alpha_composite(layer)
    d = ImageDraw.Draw(img)
    d.rounded_rectangle(sc_box(box), radius=int(radius * SCALE), fill=fill, outline=outline, width=max(1, int(width * SCALE)))


def line(draw, pts, color, width):
    draw.line([(int(x * SCALE), int(y * SCALE)) for x, y in pts], fill=color, width=int(width * SCALE), joint="curve")


def rr(draw, box, radius, fill, outline=None, width=1):
    draw.rounded_rectangle(sc_box(box), radius=int(radius * SCALE), fill=fill, outline=outline, width=max(1, int(width * SCALE)))


def circle(draw, cx, cy, r, fill, outline=None, width=1):
    draw.ellipse(sc_box((cx - r, cy - r, cx + r, cy + r)), fill=fill, outline=outline, width=max(1, int(width * SCALE)))


def check(draw, cx, cy, size, color, width=7):
    line(
        draw,
        [(cx - size * 0.34, cy + size * 0.02), (cx - size * 0.09, cy + size * 0.26), (cx + size * 0.36, cy - size * 0.28)],
        color,
        width,
    )


def arrow(draw, box, color, width=6):
    x1, y1, x2, y2 = box
    cy = (y1 + y2) / 2
    left = x1 + (x2 - x1) * 0.34
    right = x1 + (x2 - x1) * 0.67
    line(draw, [(left, cy), (right, cy), (right - 16, cy - 14)], color, width)
    line(draw, [(right, cy), (right - 16, cy + 14)], color, width)


def key_icon(draw, cx, cy, colors, size=92):
    stroke = rgba(colors["primary"])
    circle(draw, cx - size * 0.25, cy - size * 0.07, size * 0.14, None, stroke, 7)
    line(draw, [(cx - size * 0.1, cy), (cx + size * 0.36, cy)], stroke, 8)
    line(draw, [(cx + size * 0.2, cy), (cx + size * 0.2, cy + size * 0.18)], stroke, 7)
    line(draw, [(cx + size * 0.34, cy), (cx + size * 0.34, cy + size * 0.12)], stroke, 7)


def lock_icon(draw, cx, cy, colors, size=86):
    stroke = rgba(colors["primary"])
    line(draw, [(cx - size * 0.22, cy - size * 0.02), (cx - size * 0.22, cy - size * 0.2)], stroke, 7)
    draw.arc(sc_box((cx - size * 0.22, cy - size * 0.42, cx + size * 0.22, cy + size * 0.02)), 180, 360, fill=stroke, width=int(7 * SCALE))
    rr(draw, (cx - size * 0.34, cy - size * 0.02, cx + size * 0.34, cy + size * 0.42), 14, rgba(colors["primary_container"]), stroke, 3)
    circle(draw, cx, cy + size * 0.18, size * 0.05, stroke)


def shield_icon(draw, cx, cy, colors, size=110):
    pts = [
        (cx, cy - size * 0.44),
        (cx + size * 0.34, cy - size * 0.27),
        (cx + size * 0.25, cy + size * 0.18),
        (cx, cy + size * 0.42),
        (cx - size * 0.25, cy + size * 0.18),
        (cx - size * 0.34, cy - size * 0.27),
    ]
    draw.polygon([(int(x * SCALE), int(y * SCALE)) for x, y in pts], fill=rgba(colors["tertiary_container"]), outline=rgba(colors["tertiary"]))
    check(draw, cx, cy, size * 0.45, rgba(colors["tertiary"]), 7)


def article_icon(draw, cx, cy, colors, size=100):
    rr(draw, (cx - size * 0.28, cy - size * 0.38, cx + size * 0.28, cy + size * 0.38), 10, rgba(colors["surface2"]), rgba(colors["outline"]), 2)
    rr(draw, (cx - size * 0.16, cy - size * 0.19, cx + size * 0.18, cy - size * 0.12), 4, rgba(colors["primary"]))
    for i, w in enumerate([0.38, 0.32, 0.24]):
        y = cy + (i * 0.14 - 0.02) * size
        rr(draw, (cx - size * 0.18, y, cx + size * w, y + size * 0.04), 3, rgba(colors["muted"]))


def keyboard(draw, colors, box, confirm=True):
    x1, y1, x2, y2 = box
    shadow_color = rgba("#1E2B45", 40)
    rr(draw, box, 34, rgba(colors["surface3"]), rgba(colors["outline"]), 2)
    key = rgba(colors["surface"])
    edge = rgba(colors["outline"])
    rows = [10, 9]
    key_w = (x2 - x1 - 72) / 10
    key_h = 44
    gap = 8
    for row, count in enumerate(rows):
        start = x1 + 28 + row * 32
        y = y1 + 42 + row * 62
        for i in range(count):
            x = start + i * (key_w + gap)
            fill = rgba(colors["primary_container"]) if row == 0 and i in (1, 7) else key
            rr(draw, (x, y, x + key_w, y + key_h), 12, fill, edge, 1)
    y = y1 + 166
    rr(draw, (x1 + 84, y, x1 + 214, y + key_h), 14, key, edge, 1)
    rr(draw, (x1 + 248, y, x2 - 240, y + key_h), 16, key, edge, 1)
    rr(draw, (x2 - 206, y, x2 - 82, y + key_h + 6), 18, rgba(colors["primary"]), None)
    if confirm:
        arrow(draw, (x2 - 190, y, x2 - 98, y + key_h + 6), rgba("#FFFFFF"), 6)


def input_panel(img, colors, box, with_keyboard=True):
    d = ImageDraw.Draw(img)
    shadowed_round(img, box, 40, rgba(colors["surface"], 245), rgba(colors["outline"], 220), shadow=colors["shadow"])
    x1, y1, x2, y2 = box
    rr(d, (x1 + 70, y1 + 70, x2 - 70, y1 + 144), 22, rgba(colors["surface2"]), rgba(colors["outline"]), 2)
    rr(d, (x1 + 118, y1 + 102, x1 + 360, y1 + 116), 7, rgba(colors["text"]))
    rr(d, (x1 + 386, y1 + 78, x1 + 396, y1 + 136), 5, rgba(colors["primary"]))
    rr(d, (x1 + 70, y1 + 198, x1 + 410, y1 + 212), 7, rgba(colors["primary"]))
    rr(d, (x1 + 70, y1 + 240, x1 + 350, y1 + 252), 6, rgba(colors["tertiary"]))
    circle(d, x2 - 95, y2 - 88, 44, rgba(colors["primary"]))
    check(d, x2 - 95, y2 - 88, 52, rgba("#FFFFFF"), 8)
    if with_keyboard:
        keyboard(d, colors, (x1 - 10, y2 + 40, x2 + 10, y2 + 286))


def floating_card(img, colors, box):
    shadowed_round(img, box, 26, rgba(colors["surface"], 242), rgba(colors["outline"], 210), shadow=colors["shadow"])


def make_welcome(dark):
    colors = p(dark)
    img = gradient_bg(colors)
    d = ImageDraw.Draw(img)
    floating_card(img, colors, (142, 280, 344, 478))
    article_icon(d, 210, 344, colors, 92)
    circle(d, 292, 420, 28, rgba(colors["success_container"]), rgba(colors["success"]), 2)
    check(d, 292, 420, 30, rgba(colors["success"]), 5)
    input_panel(img, colors, (330, 178, 1110, 526))
    floating_card(img, colors, (1134, 266, 1246, 378))
    shield_icon(d, 1190, 322, colors, 90)
    return img


def make_terms(dark):
    colors = p(dark)
    img = gradient_bg(colors)
    d = ImageDraw.Draw(img)
    shadowed_round(img, (420, 162, 1018, 680), 40, rgba(colors["surface"], 246), rgba(colors["outline"], 220), shadow=colors["shadow"])
    article_icon(d, 512, 270, colors, 126)
    rr(d, (620, 230, 872, 252), 11, rgba(colors["primary"]))
    for y, w in [(314, 330), (366, 430), (418, 380), (470, 300)]:
        rr(d, (510, y, 510 + w, y + 18), 9, rgba(colors["text"]))
    rr(d, (510, 570, 820, 626), 22, rgba(colors["primary_container"]), rgba(colors["outline"]), 1)
    check(d, 550, 598, 30, rgba(colors["success"]), 5)
    rr(d, (592, 590, 760, 606), 8, rgba(colors["primary"]))
    floating_card(img, colors, (968, 210, 1084, 326))
    lock_icon(d, 1026, 268, colors, 82)
    floating_card(img, colors, (306, 364, 408, 466))
    check(d, 357, 415, 50, rgba(colors["success"]), 8)
    return img


def make_permissions(dark):
    colors = p(dark)
    img = gradient_bg(colors)
    d = ImageDraw.Draw(img)
    shadowed_round(img, (414, 148, 1028, 704), 42, rgba(colors["surface"], 246), rgba(colors["outline"], 220), shadow=colors["shadow"])
    shield_icon(d, 520, 270, colors, 142)
    rr(d, (640, 224, 872, 248), 12, rgba(colors["primary"]))
    rows = [(330, colors["success"]), (392, colors["primary"]), (454, colors["tertiary"]), (516, colors["warning"]), (578, colors["success"])]
    for y, c in rows:
        circle(d, 544, y + 9, 14, rgba(c))
        rr(d, (590, y, 782, y + 16), 8, rgba(colors["text"]))
        rr(d, (590, y + 28, 724, y + 40), 6, rgba(colors["muted"]))
        rr(d, (832, y - 2, 900, y + 30), 16, rgba(colors["success_container"]), rgba(colors["success"]), 2)
        circle(d, 876, y + 14, 12, rgba(colors["success"]))
    floating_card(img, colors, (1034, 330, 1138, 434))
    check(d, 1086, 382, 50, rgba(colors["success"]), 8)
    floating_card(img, colors, (274, 382, 382, 490))
    key_icon(d, 328, 436, colors, 76)
    return img


def make_activation(dark):
    colors = p(dark)
    img = gradient_bg(colors)
    d = ImageDraw.Draw(img)
    shadowed_round(img, (356, 214, 1082, 618), 42, rgba(colors["surface"], 246), rgba(colors["outline"], 220), shadow=colors["shadow"])
    key_icon(d, 496, 338, colors, 122)
    rr(d, (632, 284, 854, 306), 11, rgba(colors["primary"]))
    for x in range(640, 898, 34):
        rr(d, (x, 376, x + 16, 392), 8, rgba(colors["weak"]))
    rr(d, (616, 468, 866, 526), 24, rgba(colors["primary_container"]), rgba(colors["outline"]), 1)
    check(d, 654, 497, 26, rgba(colors["success"]), 5)
    rr(d, (698, 488, 820, 504), 8, rgba(colors["primary"]))
    floating_card(img, colors, (1024, 460, 1140, 576))
    lock_icon(d, 1082, 518, colors, 86)
    return img


def make_disclaimer(dark):
    colors = p(dark)
    img = gradient_bg(colors)
    d = ImageDraw.Draw(img)
    shadowed_round(img, (390, 150, 1050, 706), 42, rgba(colors["surface"], 246), rgba(colors["outline"], 220), shadow=colors["shadow"])
    shield_icon(d, 520, 286, colors, 132)
    rr(d, (634, 230, 852, 252), 11, rgba(colors["warning"]))
    for y, w in [(324, 420), (382, 356), (440, 396), (498, 310), (556, 380)]:
        circle(d, 528, y + 8, 13, rgba(colors["primary_container"]), rgba(colors["outline"]), 1)
        rr(d, (570, y, 570 + w, y + 16), 8, rgba(colors["text"]))
        rr(d, (570, y + 28, 720 + w * 0.26, y + 40), 6, rgba(colors["muted"]))
    rr(d, (512, 620, 762, 660), 18, rgba(colors["warning_container"]), rgba(colors["warning"]), 2)
    floating_card(img, colors, (994, 236, 1104, 346))
    shield_icon(d, 1049, 291, colors, 78)
    return img


def make_complete(dark):
    colors = p(dark)
    img = gradient_bg(colors)
    d = ImageDraw.Draw(img)
    circle(d, 724, 238, 132, rgba(colors["success_container"]), rgba(colors["success"]), 6)
    check(d, 724, 238, 142, rgba(colors["success"]), 13)
    shadowed_round(img, (424, 470, 1016, 690), 34, rgba(colors["surface"], 246), rgba(colors["outline"], 220), shadow=colors["shadow"])
    for x, c in [(510, "success"), (692, "primary"), (874, "tertiary")]:
        circle(d, x, 520, 18, rgba(colors[f"{c}_container"] if c != "primary" else colors["primary_container"]), rgba(colors[c]), 3)
        check(d, x, 520, 20, rgba(colors[c]), 4)
    rr(d, (540, 514, 846, 526), 6, rgba(colors["muted"]))
    keyboard(d, colors, (454, 552, 986, 794))
    floating_card(img, colors, (1036, 212, 1144, 320))
    key_icon(d, 1090, 266, colors, 76)
    return img


PAGES = {
    "welcome": make_welcome,
    "terms": make_terms,
    "permissions": make_permissions,
    "activation": make_activation,
    "disclaimer": make_disclaimer,
    "complete": make_complete,
}


def save_page(name, maker, dark):
    img = maker(dark).resize((WIDTH, HEIGHT), Image.Resampling.LANCZOS)
    suffix = "_dark" if dark else ""
    img.save(OUT_DIR / f"art_setup_{name}{suffix}.png", optimize=True)
    return img


def main():
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    light_strip = Image.new("RGBA", (WIDTH * len(PAGES), HEIGHT), (0, 0, 0, 0))
    dark_strip = Image.new("RGBA", (WIDTH * len(PAGES), HEIGHT), (0, 0, 0, 0))
    for idx, (name, maker) in enumerate(PAGES.items()):
        light = save_page(name, maker, False)
        dark = save_page(name, maker, True)
        light_strip.alpha_composite(light, (idx * WIDTH, 0))
        dark_strip.alpha_composite(dark, (idx * WIDTH, 0))
    preview = Image.new("RGBA", (WIDTH * len(PAGES), HEIGHT * 2), (0, 0, 0, 0))
    preview.alpha_composite(light_strip, (0, 0))
    preview.alpha_composite(dark_strip, (0, HEIGHT))
    preview.resize((WIDTH * len(PAGES) // 3, HEIGHT * 2 // 3), Image.Resampling.LANCZOS).save(
        "/private/tmp/wetyper_onboarding_hero_preview.png",
        optimize=True,
    )


if __name__ == "__main__":
    main()
