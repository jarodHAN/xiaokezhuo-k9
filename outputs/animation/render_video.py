# -*- coding: utf-8 -*-
"""逐帧渲染「三视图还原立体图形」讲解动画，并合成带旁白的 MP4。"""
import os, sys, json, math, wave, subprocess
from PIL import Image, ImageDraw, ImageFont
import imageio_ffmpeg

FF = imageio_ffmpeg.get_ffmpeg_exe()
ROOT = "/Users/tkepler/WorkBuddy/数学动画/outputs/animation"
AUD = os.path.join(ROOT, "audio")
OUT_FRAMES = os.path.join(ROOT, "video_frames")
W, H = 1080, 1920
FPS = 30

# ---------- 配色 ----------
ORANGE = ("#FFB08A", "#FF6B35", "#E85A28")
GREEN = ("#79C8A3", "#3D9970", "#2E7D5B")
OUTLINE = ("#FFF3EA", "#F6E2D2", "#EFD6C2")
INK, SUB, CREAM, LINE = "#0A0A0A", "#3D3D3D", "#F5F0E8", "#E5E5E5"
ORANGE_MAIN, GREEN_MAIN = "#FF6B35", "#3D9970"

# ---------- 等距参数（像素） ----------
A, B, C = 105, 52, 112
HH = C                  # 层间垂直偏移 = 单块高度（此前误用 2B+C 导致上层悬空）
CX, CY = 540, 515

FONT_PATH = "/System/Library/Fonts/Hiragino Sans GB.ttc"
_fcache = {}

def font(size, bold=False):
    key = (size, bold)
    if key not in _fcache:
        _fcache[key] = ImageFont.truetype(FONT_PATH, size, index=(1 if bold else 0))
    return _fcache[key]

# ---------- 文本工具 ----------
def tw(d, s, f):
    return d.textlength(s, font=f)

def wrap(d, s, f, maxw):
    lines, cur = [], ""
    for ch in s:
        if ch == "\n":
            lines.append(cur); cur = ""; continue
        if tw(d, cur + ch, f) <= maxw:
            cur += ch
        else:
            lines.append(cur); cur = ch
    if cur:
        lines.append(cur)
    return lines

def draw_text(d, x, y, s, f, fill, anchor="la", maxw=None, lh=None):
    """anchor: la 左对齐 / ma 居中"""
    if maxw:
        lines = wrap(d, s, f, maxw)
    else:
        lines = s.split("\n")
    lh = lh or int(f.size * 1.42)
    for i, ln in enumerate(lines):
        d.text((x, y + i * lh), ln, font=f, fill=fill, anchor=anchor)
    return y + len(lines) * lh

# ---------- 缓动 ----------
def clamp01(v):
    return 0.0 if v < 0 else (1.0 if v > 1 else v)

def ease_out_back(p, s=1.6):
    p = clamp01(p) - 1
    return 1 + (s + 1) * p ** 3 + s * p ** 2

def ease_out_cubic(p):
    p = clamp01(p)
    return 1 - (1 - p) ** 3

# ---------- 立方体 ----------
def draw_cube(d, x, y, z, colors, dy=0, dashed=False):
    sx = CX + (x - y) * A
    sy = CY + (x + y) * B - z * HH + dy
    top = [(sx, sy), (sx + A, sy + B), (sx, sy + 2 * B), (sx - A, sy + B)]
    left = [(sx - A, sy + B), (sx, sy + 2 * B), (sx, sy + 2 * B + C), (sx - A, sy + B + C)]
    right = [(sx + A, sy + B), (sx, sy + 2 * B), (sx, sy + 2 * B + C), (sx + A, sy + B + C)]
    stroke = "#FF8A5B" if dashed else "#FFFFFF"
    sw = 1
    for poly, col in ((top, colors[0]), (left, colors[1]), (right, colors[2])):
        d.polygon(poly, fill=col, outline=stroke, width=sw)

BASE4 = [(0, 0, 0), (0, 1, 0), (1, 0, 0), (1, 1, 0)]
FULL8 = [(0, 0, 0), (0, 1, 0), (1, 0, 0), (0, 0, 1), (1, 1, 0), (1, 0, 1), (0, 1, 1), (1, 1, 1)]
SIX = [(0, 0, 0), (0, 1, 0), (1, 0, 0), (1, 1, 0), (0, 1, 1), (1, 0, 1)]

# ---------- 文案 ----------
CAPS = [
    "妙妙用小正方体搭了一个立体图形，从三个方向看，形状竟然完全一样。",
    "从上面、正面、左面看，都是四个小正方形拼成的田字格。",
    "这说明，这个立体图形，一定藏在一个 2×2×2 的小空间里。",
    "先看最多的情况：底层的四个位置，全部铺满。",
    "第二层也全部铺满，三个视图依然不变，最多就是八个。",
    "再看最少：底层同样要铺满四个，保证从上面看是完整的田字格。",
    "第二层只需要在对角放两个，正面和左面的第二行，就都补齐了。",
    "所以，最少需要六个，最多需要八个。",
]
KICKERS = ["三视图还原 · 动画讲解", "第 1 步 · 看清三个方向", "第 2 步 · 锁定空间范围",
           "第 3 步 · 求最多", "第 3 步 · 求最多", "第 4 步 · 求最少", "第 4 步 · 求最少", "结论"]
TITLES = ["三视图还原立体图形", "三个方向，同一个形状", "它一定藏在这个小空间里", "最多：底层先铺满",
          "最多：八块全满", "最少：底层也要满", "最少：顶层对角两块", "最少六个，最多八个"]

# ---------- 田字格 ----------
def grid(d, x, y, size, gap=8, r=14, dy=0):
    cell = (size - gap) / 2
    for i in range(2):
        for j in range(2):
            x0 = x + j * (cell + gap)
            y0 = y + dy + i * (cell + gap)
            d.rounded_rectangle([x0, y0, x0 + cell, y0 + cell], radius=r, fill=ORANGE_MAIN)

def card(d, x, y, w, h, r=24, fill="#FFFFFF", outline=LINE, ow=2, dy=0):
    d.rounded_rectangle([x, y + dy, x + w, y + dy + h], radius=r, fill=fill, outline=outline, width=ow)

# ---------- 主绘制 ----------
def frame(t):
    img = Image.new("RGB", (W, H), "#FFFFFF")
    d = ImageDraw.Draw(img)

    # 时间轴定位
    i = 0
    for k in range(len(STEP_DUR)):
        if t >= STEP_START[k]:
            i = k
    lt = t - STEP_START[i]

    # 顶部通用：标签 + 标题（淡入上滑）
    pa = ease_out_cubic(lt / 0.55)
    dy0 = int((1 - pa) * 18)
    draw_text(d, 72, 60 + dy0, KICKERS[i], font(28), ORANGE_MAIN)
    draw_text(d, 72, 106 + dy0, TITLES[i], font(64, True), INK)

    # 主体
    if i == 0:
        p = ease_out_cubic((lt - 0.2) / 0.6)
        draw_text(d, 72, 250 + int((1 - p) * 16), "从上面、正面、左面看，形状完全一样", font(40), SUB)
        for k in range(3):
            pk = ease_out_back((lt - 0.55 - k * 0.16) / 0.5)
            grid(d, 240 + k * 220, 760, 160, dy=int((1 - pk) * 46))
        pq = ease_out_cubic((lt - 1.15) / 0.6)
        draw_text(d, 540, 1075 + int((1 - pq) * 20), "最少要用几个？最多要用几个？",
                  font(44, True), ORANGE_MAIN, anchor="ma")

    elif i == 1:
        for k in range(3):
            pk = ease_out_back((lt - 0.25 - k * 0.28) / 0.55)
            x = 72 + k * 328
            card(d, x, 700, 280, 330, dy=int((1 - pk) * 56))
            grid(d, x + 36, 728 + int((1 - pk) * 56), 208)
            draw_text(d, x + 140, 972 + int((1 - pk) * 56), ["从上面看", "从正面看", "从左面看"][k],
                      font(32), INK, anchor="ma")
        ph = ease_out_cubic((lt - 1.15) / 0.6)
        draw_text(d, 540, 1110 + int((1 - ph) * 18), "每个方向都是 2 × 2 = 4 个", font(36), SUB, anchor="ma")

    elif i == 2:
        for k, (x, y, z) in enumerate(FULL8):
            pk = ease_out_back((lt - 0.35 - k * 0.13) / 0.45)
            draw_cube(d, x, y, z, OUTLINE, dy=int((1 - pk) * 70), dashed=True)
        p1 = ease_out_cubic((lt - 1.5) / 0.5)
        draw_text(d, 540, 952 + int((1 - p1) * 18), "三个视图都是 2 × 2", font(40, True), INK, anchor="ma")
        p2 = ease_out_cubic((lt - 1.85) / 0.5)
        draw_text(d, 540, 1032 + int((1 - p2) * 18), "所以，图形一定装在这个 2 × 2 × 2 的空间里",
                  font(36), SUB, anchor="ma")
        p3 = ease_out_cubic((lt - 2.3) / 0.55)
        draw_text(d, 540, 1140 + int((1 - p3) * 22), "最多只有 8 个位置", font(48, True), ORANGE_MAIN, anchor="ma")

    elif i in (3, 5):
        for k, (x, y, z) in enumerate(BASE4):
            pk = ease_out_back((lt - 0.3 - k * 0.26) / 0.45)
            draw_cube(d, x, y, z, ORANGE, dy=int((1 - pk) * 150))
        pn = ease_out_cubic((lt - 1.45) / 0.5)
        draw_text(d, 540, 950 + int((1 - pn) * 20), "4 块", font(88, True), ORANGE_MAIN, anchor="ma")
        pt = ease_out_cubic((lt - 1.75) / 0.5)
        draw_text(d, 540, 1078 + int((1 - pt) * 16),
                  "底层四个位置，各放一个" if i == 3 else "底层同样要铺满四个", font(36), SUB, anchor="ma")

    elif i == 4:
        for k, (x, y, z) in enumerate(FULL8):
            pk = ease_out_back((lt - 0.25 - k * 0.19) / 0.45)
            draw_cube(d, x, y, z, ORANGE, dy=int((1 - pk) * 150))
        pn = ease_out_cubic((lt - 1.95) / 0.5)
        draw_text(d, 540, 950 + int((1 - pn) * 20), "8 块", font(88, True), ORANGE_MAIN, anchor="ma")
        pt = ease_out_cubic((lt - 2.25) / 0.5)
        draw_text(d, 540, 1078 + int((1 - pt) * 16), "第二层再铺满，一共八块", font(36), SUB, anchor="ma")

    elif i == 6:
        for k, (x, y, z) in enumerate(SIX):
            pk = ease_out_back((lt - 0.3 - k * 0.34) / 0.48)
            col = GREEN if z == 1 else ORANGE
            draw_cube(d, x, y, z, col, dy=int((1 - pk) * 150))
        pn = ease_out_cubic((lt - 2.35) / 0.5)
        draw_text(d, 540, 950 + int((1 - pn) * 20), "6 块", font(88, True), GREEN_MAIN, anchor="ma")
        pt = ease_out_cubic((lt - 2.65) / 0.5)
        draw_text(d, 540, 1078 + int((1 - pt) * 16), "第二层只需在对角放两块", font(36), SUB, anchor="ma")

    elif i == 7:
        p1 = ease_out_back((lt - 0.3) / 0.6)
        p2 = ease_out_back((lt - 0.62) / 0.6)
        for k, (x, col, txt, num, note) in enumerate([
            (72, GREEN_MAIN, "最 少 能 用", "6", "底层 4 块 + 顶层对角 2 块"),
            (556, ORANGE_MAIN, "最 多 能 用", "8", "上下两层各 4 块，全部填满")]):
            p = p1 if k == 0 else p2
            dy = int((1 - p) * 60)
            card(d, x, 680, 452, 540, r=28, outline=col, ow=3, dy=dy)
            cx = x + 226
            draw_text(d, cx, 790 + dy, txt, font(36, True), col, anchor="ma")
            draw_text(d, cx, 890 + dy, num, font(150, True), col, anchor="ma")
            draw_text(d, cx, 1108 + dy, note, font(30), SUB, anchor="ma")

    # 字幕条（淡入上滑）
    pc = ease_out_cubic(lt / 0.5)
    sy = 1560 + int((1 - pc) * 26)
    d.rounded_rectangle([72, sy, 1008, sy + 180], radius=24, fill="#0A0A0A")
    f = font(36)
    lines = wrap(d, CAPS[i], f, 868)
    total_h = len(lines) * 52
    y0 = sy + 90 - total_h // 2 + 10
    for k, ln in enumerate(lines):
        d.text((108, y0 + k * 52), ln, font=f, fill="#FFFFFF")
    return img

# ---------- 时间轴 ----------
MAN = json.load(open(os.path.join(AUD, "manifest.json"), encoding="utf-8"))
AUD_DUR = [c["duration"] for c in MAN]
GAP = 0.7
STEP_DUR = [d + GAP for d in AUD_DUR]
STEP_START = []
_acc = 0.0
for d in STEP_DUR:
    STEP_START.append(_acc)
    _acc += d
TOTAL = _acc + 1.2


def build_audio():
    sr = 22050
    wavs = []
    for i in range(8):
        src = os.path.join(AUD, f"{i+1:02d}.m4a")
        dst = os.path.join(AUD, f"{i+1:02d}.wav")
        if not os.path.exists(dst):
            subprocess.run([FF, "-y", "-i", src, "-ar", str(sr), "-ac", "1",
                            "-c:a", "pcm_s16le", dst],
                           check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        with wave.open(dst, "rb") as w:
            wavs.append(w.readframes(w.getnframes()))

    total_samples = int(TOTAL * sr)
    buf = bytearray(total_samples * 2)
    one = int(STEP_START[0] * sr)  # 0
    for i, data in enumerate(wavs):
        off = int(STEP_START[i] * sr) * 2
        n = min(len(data), len(buf) - off)
        buf[off:off + n] = data[:n]

    out = os.path.join(ROOT, "audio_full.wav")
    with wave.open(out, "wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(sr)
        w.writeframes(bytes(buf))
    return out


def main():
    os.makedirs(OUT_FRAMES, exist_ok=True)
    if len(sys.argv) > 1 and sys.argv[1] == "probe":
        for sec in [4.2, 12.2, 19.6, 25.2, 31.6, 38.6, 45.6, 51.6]:
            frame(sec).save(os.path.join(ROOT, f"probe_{sec:.1f}.png"))
        print("probe done")
        return

    audio = build_audio()
    n = int(math.ceil(TOTAL * FPS))
    print(f"total {TOTAL:.2f}s, {n} frames")
    for k in range(n):
        frame(k / FPS).save(os.path.join(OUT_FRAMES, f"f{k:05d}.png"))

    out = os.path.join(ROOT, "三视图讲解动画.mp4")
    cmd = [FF, "-y", "-framerate", str(FPS), "-i", os.path.join(OUT_FRAMES, "f%05d.png"),
           "-i", audio, "-c:v", "libx264", "-preset", "medium", "-crf", "20",
           "-pix_fmt", "yuv420p", "-c:a", "aac", "-b:a", "160k",
           "-movflags", "+faststart", "-shortest", out]
    subprocess.run(cmd, check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    print("done", out, os.path.getsize(out) // 1024, "KB")


if __name__ == "__main__":
    main()
