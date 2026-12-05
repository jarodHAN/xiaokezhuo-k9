# -*- coding: utf-8 -*-
"""复刻 cube3d.html 的投影逻辑，渲染标准视角用于校验。"""
import math
from PIL import Image, ImageDraw

W, H = 720, 720
CX, CY = W / 2, H / 2
S = 90
CAM = 120
ORANGE = (255, 107, 53)
GREEN = (61, 153, 112)

SET6 = [((0,0,0),ORANGE),((1,0,0),ORANGE),((0,1,0),ORANGE),((1,1,0),ORANGE),
        ((0,1,1),GREEN),((1,0,1),GREEN)]
SET8 = SET6[:4] + [((0,0,1),ORANGE),((1,0,1),ORANGE),((0,1,1),ORANGE),((1,1,1),ORANGE)]

FACES = [
    ((0,0,-1), [(0,0,0),(1,0,0),(1,1,0),(0,1,0)]),
    ((0,0,1),  [(0,0,1),(1,0,1),(1,1,1),(0,1,1)]),
    ((0,-1,0), [(0,0,0),(1,0,0),(1,0,1),(0,0,1)]),
    ((0,1,0),  [(0,1,0),(1,1,0),(1,1,1),(0,1,1)]),
    ((-1,0,0), [(0,0,0),(0,1,0),(0,1,1),(0,0,1)]),
    ((1,0,0),  [(1,0,0),(1,1,0),(1,1,1),(1,0,1)]),
]

LIGHT = (-0.42, -0.68, 0.60)
m = math.sqrt(sum(a*a for a in LIGHT))
LIGHT = tuple(a/m for a in LIGHT)


def make_rot(yaw, pitch):
    def rot(p):
        x, y, z = p
        cy, sy = math.cos(yaw), math.sin(yaw)
        X = x*cy - y*sy
        Y = x*sy + y*cy
        Z = z
        cp, sp = math.cos(pitch), math.sin(pitch)
        return (X, Y*cp - Z*sp, Y*sp + Z*cp)
    return rot


def render(yaw, pitch, cubes, path):
    img = Image.new("RGB", (W, H), "#FBF8F4")
    d = ImageDraw.Draw(img)
    rot = make_rot(yaw, pitch)

    polys = []
    for pos, col in cubes:
        for n, verts in FACES:
            rn = rot(n)
            if rn[1] > 0.001:
                continue
            pts = []
            for v in verts:
                p = (pos[0]+v[0]-1, pos[1]+v[1]-1, pos[2]+v[2]-1)
                X, Y, Z = rot(p)
                f = CAM / (CAM + Y)
                pts.append((CX + X*f*S*2, CY - Z*f*S*2, Y))
            depth = sum(p[2] for p in pts)/4
            polys.append((depth, rn, pts, col))

    polys.sort(key=lambda t: -t[0])
    for depth, rn, pts, col in polys:
        dot = max(0.0, rn[0]*LIGHT[0] + rn[1]*LIGHT[1] + rn[2]*LIGHT[2])
        k = 0.52 + 0.62*dot
        c = tuple(min(255, int(ch*k)) for ch in col)
        d.polygon([(p[0], p[1]) for p in pts], fill=c, outline=(255,255,255), width=1)
    img.save(path)


render(0.55, 0.42, SET6, "/Users/tkepler/WorkBuddy/数学动画/outputs/animation/v_iso6.png")
render(0, math.pi/2, SET6, "/Users/tkepler/WorkBuddy/数学动画/outputs/animation/v_top.png")
render(0, 0, SET6, "/Users/tkepler/WorkBuddy/数学动画/outputs/animation/v_front.png")
render(math.pi/2, 0, SET6, "/Users/tkepler/WorkBuddy/数学动画/outputs/animation/v_left.png")
render(0.55, 0.42, SET8, "/Users/tkepler/WorkBuddy/数学动画/outputs/animation/v_iso8.png")
print("ok")
