"""Generira ikone s datumom (stil A tamna / C svijetla) i activity-alias zapise za manifest.
Pokretanje: python3 tools/gen_date_icons.py  (iz korijena repozitorija)"""
import os, glob
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen

FONT = "/usr/share/fonts/truetype/google-fonts/ofl/firasans/FiraSans-Bold.ttf"
RES = "app/src/main/res"
DAYS = ["Ponedjeljak", "Utorak", "Srijeda", "Četvrtak", "Petak", "Subota", "Nedjelja"]
DAYS_EN = ["Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday"]
STYLES = {"dk": dict(bg1="#FF363636", bg2="#FF2C2C2C", num="#FFF7F7F7"),
          "lt": dict(bg1="#FFFFFFFF", bg2="#FFF6F6F7", num="#FF323235")}
ORANGE = "#FFE95420"

font = TTFont(FONT)
gs = font.getGlyphSet()
cmap = font.getBestCmap()

def text_path(txt, cx, top, height, max_w, use_cap=True):
    names = [cmap[ord(ch)] for ch in txt]
    # širina i granice
    x = 0; xmin = ymin = 1e9; xmax = ymax = -1e9
    for n in names:
        bp = BoundsPen(gs); gs[n].draw(bp)
        if bp.bounds:
            a, b, c, d = bp.bounds
            xmin = min(xmin, x + a); xmax = max(xmax, x + c); ymin = min(ymin, b); ymax = max(ymax, d)
        x += gs[n].width
    cap = font["OS/2"].sCapHeight if use_cap else (ymax - ymin)
    s = height / cap
    w = (xmax - xmin) * s
    if w > max_w: s *= max_w / w; w = max_w
    # vrh velikog slova na "top" (os y prema dolje)
    base = top + cap * s
    pen = SVGPathPen(gs)
    x = 0
    for n in names:
        tp = TransformPen(pen, (s, 0, 0, -s, cx - w / 2 - xmin * s + x * s, base))
        gs[n].draw(tp)
        x += gs[n].width
    return pen.getCommands()

def vec(paths):
    body = "\n".join(f'    <path android:fillColor="{c}" android:pathData="{d}" />' for c, d in paths)
    return f'''<?xml version="1.0" encoding="utf-8"?>
<!-- generirano: tools/gen_date_icons.py -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
{body}
</vector>
'''

def write(path, s):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    open(path, "w", encoding="utf-8").write(s)

for f in glob.glob(f"{RES}/drawable/dic_*.xml") + glob.glob(f"{RES}/mipmap-anydpi-v26/dic_*.xml"):
    os.remove(f)

# pozadine
for st, p in STYLES.items():
    write(f"{RES}/drawable/dic_bg_{st}.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android" xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp" android:height="108dp" android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="M0,0h108v108h-108z">
        <aapt:attr name="android:fillColor">
            <gradient android:type="linear" android:startX="54" android:startY="0" android:endX="54" android:endY="108"
                android:startColor="{p['bg1']}" android:endColor="{p['bg2']}" />
        </aapt:attr>
    </path>
</vector>
''')
    # brojevi 1–31 (zajedno s pozadinom u layer-listi)
    for d in range(1, 32):
        write(f"{RES}/drawable/dic_n{d}_{st}.xml", vec([(p["num"], text_path(str(d), 54, 36, 32, 52))]))
        write(f"{RES}/drawable/dic_b{d}_{st}.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<layer-list xmlns:android="http://schemas.android.com/apk/res/android">
    <item android:drawable="@drawable/dic_bg_{st}" />
    <item android:drawable="@drawable/dic_n{d}_{st}" />
</layer-list>
''')
# dani u tjednu + crtica (isti za oba stila)
for suffix, names in (("", DAYS), ("_en", DAYS_EN)):
  for i, name in enumerate(names, 1):
    write(f"{RES}/drawable/dic_w{i}{suffix}.xml", vec([
        (ORANGE, text_path(name, 54, 73.2, 6.6, 38)),
    ]))
# adaptivne ikone i aliasi
aliases = []
for lang in ("", "_en"):
  for st in STYLES:
    for d in range(1, 32):
        for w in range(1, 8):
            n = f"dic_{st}_{d}_{w}{lang}"
            write(f"{RES}/mipmap-anydpi-v26/{n}.xml", f'''<?xml version="1.0" encoding="utf-8"?>
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/dic_b{d}_{st}" />
    <foreground android:drawable="@drawable/dic_w{w}{lang}" />
</adaptive-icon>
''')
            aliases.append(f'''        <activity-alias android:name=".ic.D_{st}_{d}_{w}{lang}" android:targetActivity=".ui.MainActivity" android:enabled="false"
            android:exported="true" android:icon="@mipmap/{n}" android:roundIcon="@mipmap/{n}" android:label="gWork">
            <intent-filter><action android:name="android.intent.action.MAIN" /><category android:name="android.intent.category.LAUNCHER" /></intent-filter>
        </activity-alias>''')
block = "\n".join(aliases)
m = open("app/src/main/AndroidManifest.xml", encoding="utf-8").read()
a = m.index("        <!-- DATE-ICONS-BEGIN -->"); b = m.index("        <!-- DATE-ICONS-END -->")
m = m[:a] + "        <!-- DATE-ICONS-BEGIN -->\n" + block + "\n" + m[b:]
open("app/src/main/AndroidManifest.xml", "w", encoding="utf-8").write(m)
print("ok", len(aliases))
