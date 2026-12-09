"""Draws the Play Store icon (512x512), feature graphic (1024x500) and crops the screenshots to Play's max 2:1 ratio.
Paths mirror app/src/main/res/drawable/ic_launcher_foreground.xml. Needs Pillow. Run from the repo root."""
import re
from PIL import Image, ImageDraw, ImageFont

BG = (0x4F, 0x37, 0x8B)
BAND = "M27,62 C27,20 81,20 81,62"
CUP_L = "M24,56 L30,56 Q32,56 32,58 L32,72 Q32,74 30,74 L24,74 Q22,74 22,72 L22,58 Q22,56 24,56 Z"
CUP_R = "M78,56 L84,56 Q86,56 86,58 L86,72 Q86,74 84,74 L78,74 Q76,74 76,72 L76,58 Q76,56 78,56 Z"
PAGE_L = "M53,48 C48,44.5 42,43.5 36,45.5 L36,74 C42,72 48,73 53,76.5 Z"
PAGE_R = "M55,48 C60,44.5 66,43.5 72,45.5 L72,74 C66,72 60,73 55,76.5 Z"
TICK = "M57.5,61 L60,58.5 L63.5,62 L68.5,56 L71,58.5 L63.5,67 Z"

def points(d, n=24):
    t = re.findall(r"[MLCQZ]|-?[\d.]+", d); i = 0; pts = []; cur = (0, 0)
    num = lambda k: float(t[i + k])
    while i < len(t):
        c = t[i]; i += 1
        if c in "ML": cur = (num(0), num(1)); pts.append(cur); i += 2
        elif c == "C":
            p0 = cur; p1 = (num(0), num(1)); p2 = (num(2), num(3)); p3 = (num(4), num(5)); i += 6
            for k in range(1, n + 1):
                u = k / n; a, b, c2, e = (1-u)**3, 3*u*(1-u)**2, 3*u*u*(1-u), u**3
                pts.append((a*p0[0]+b*p1[0]+c2*p2[0]+e*p3[0], a*p0[1]+b*p1[1]+c2*p2[1]+e*p3[1]))
            cur = p3
        elif c == "Q":
            p0 = cur; p1 = (num(0), num(1)); p2 = (num(2), num(3)); i += 4
            for k in range(1, n + 1):
                u = k / n; a, b, e = (1-u)**2, 2*u*(1-u), u*u
                pts.append((a*p0[0]+b*p1[0]+e*p2[0], a*p0[1]+b*p1[1]+e*p2[1]))
            cur = p2
    return pts

def glyph(img, ox, oy, s, ss=4):
    """Draw the icon glyph; (ox,oy) = canvas position of viewport 0,0, s = pixels per viewport unit."""
    w, h = img.size; big = Image.new("RGBA", (w * ss, h * ss), (0, 0, 0, 0)); d = ImageDraw.Draw(big)
    P = lambda pts: [((ox + x * s) * ss, (oy + y * s) * ss) for x, y in pts]
    r = 2.5 * s * ss
    for x, y in P(points(BAND, 400)): d.ellipse([x - r, y - r, x + r, y + r], fill="white")
    for p in (CUP_L, CUP_R, PAGE_L): d.polygon(P(points(p)), fill="white")
    d.polygon(P(points(PAGE_R)), fill=(0xF3, 0xED, 0xFF)); d.polygon(P(points(TICK)), fill=(0x1B, 0x8A, 0x4B))
    img.alpha_composite(big.resize((w, h), Image.LANCZOS))

# Icon: crop the 108 viewport to 16..92 so the glyph fills the square.
icon = Image.new("RGBA", (512, 512), BG + (255,)); s = 512 / 76; glyph(icon, -16 * s, -16 * s, s)
icon.convert("RGB").save("docs/play/icon-512.png")

# Feature graphic
fg = Image.new("RGBA", (1024, 500), BG + (255,)); s = 400 / 76; glyph(fg, 60 - 16 * s, 50 - 16 * s, s)
d = ImageDraw.Draw(fg); B = "/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf"; R = "/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf"
d.text((520, 150), "Kapitelix", font=ImageFont.truetype(B, 92), fill="white")
d.text((524, 275), "Behalte den Überblick über", font=ImageFont.truetype(R, 34), fill=(0xE9, 0xDD, 0xFF))
d.text((524, 322), "deine Hörspiele.", font=ImageFont.truetype(R, 34), fill=(0xE9, 0xDD, 0xFF))
fg.convert("RGB").save("docs/play/feature-graphic-1024x500.png")

# Screenshots: 1080x2400 -> 1080x2160 (2:1, Play's limit), dropping status bar and gesture bar.
for n in ("series", "episodes", "episode"):
    Image.open(f"docs/screenshots/{n}.png").convert("RGB").crop((0, 110, 1080, 2270)).save(f"docs/play/screenshots/{n}.png")
