"""يولّد icon.png وأيقونات أندرويد وصوت التنبيه الهادئ."""
import os, math, shutil, struct, wave
from PIL import Image, ImageDraw

def draw_icon(s=512):
    img = Image.new("RGBA", (s, s), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, s - 1, s - 1], radius=int(s * .22), fill="#0f766e")
    cx, cy, r = s / 2, s * .46, s * .27
    for i in range(14):
        a = 2 * math.pi * i / 14 + math.pi / 2
        x, y, dr = cx + r * math.cos(a), cy + r * math.sin(a), s * .035
        d.ellipse([x - dr, y - dr, x + dr, y + dr], fill="white")
    d.ellipse([cx - s * .05, cy + r + s * .06, cx + s * .05, cy + r + s * .16], fill="#fde68a")
    d.ellipse([cx - s * .06, cy - s * .06, cx + s * .06, cy + s * .06], fill="#fde68a")
    return img

if not os.path.exists("icon.png"):
    draw_icon().save("icon.png")

def write_chime(path):
    rate, notes, out = 44100, [(528, 0.0), (792, 0.35)], []
    n = int(rate * 2.2)
    for i in range(n):
        t, v = i / rate, 0.0
        for f, st in notes:
            if t >= st:
                tt = t - st
                v += math.sin(2 * math.pi * f * tt) * math.exp(-tt * 3.2) * min(1, tt * 60)
        out.append(int(max(-1, min(1, v * .32)) * 32767))
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with wave.open(path, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(rate)
        w.writeframes(b"".join(struct.pack("<h", x) for x in out))

res = "android/app/src/main/res"
if os.path.isdir(res):
    write_chime(f"{res}/raw/soft_chime.wav")
    src = Image.open("icon.png").convert("RGBA")
    for folder, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        out = f"{res}/mipmap-{folder}"
        os.makedirs(out, exist_ok=True)
        ic = src.resize((px, px), Image.LANCZOS)
        for name in ("ic_launcher.png", "ic_launcher_round.png", "ic_launcher_foreground.png"):
            ic.save(f"{out}/{name}")
    shutil.rmtree(f"{res}/mipmap-anydpi-v26", ignore_errors=True)
    print("android icons + sound written")
