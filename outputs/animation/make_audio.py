import subprocess, json, os, re

texts = [
    "妙妙用小正方体搭了一个立体图形，从三个方向看，形状竟然完全一样。",
    "从上面、正面、左面看，都是四个小正方形拼成的田字格。",
    "这说明，这个立体图形，一定藏在一个二乘二乘二的小空间里。",
    "先看最多的情况：底层的四个位置，全部铺满。",
    "第二层也全部铺满，三个视图依然不变，最多就是八个。",
    "再看最少：底层同样要铺满四个，保证从上面看是完整的田字格。",
    "第二层只需要在对角放两个，正面和左面的第二行，就都补齐了。",
    "所以，最少需要六个，最多需要八个。",
]

outdir = "/Users/tkepler/WorkBuddy/数学动画/outputs/animation/audio"
os.makedirs(outdir, exist_ok=True)

res = []
for i, t in enumerate(texts, 1):
    p = os.path.join(outdir, f"{i:02d}.m4a")
    subprocess.run(
        ["say", "-v", "Tingting", "-r", "165", "-o", p,
         "--file-format=m4af", "--data-format=aac", t],
        check=True,
    )
    info = subprocess.run(["afinfo", p], capture_output=True, text=True).stdout
    m = re.search(r"estimated duration:\s*([\d.]+)", info)
    d = float(m.group(1)) if m else 0.0
    res.append({"idx": i, "file": os.path.basename(p), "duration": round(d, 2), "text": t})

with open(os.path.join(outdir, "manifest.json"), "w", encoding="utf-8") as f:
    json.dump(res, f, ensure_ascii=False, indent=2)

total = sum(r["duration"] for r in res)
print(json.dumps({"clips": res, "total": round(total, 2)}, ensure_ascii=False, indent=2))
