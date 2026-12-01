"""Bakes the approved equipment art for the app.

Reads the generator in /mnt/project-files/equipment/tools (read only) and writes into the repo:
  core/src/main/resources/app/blobfit/core/equip_back.png, equip_front.png  (atlases without the load)
  core/src/main/resources/app/blobfit/core/equip_badges.png
  core/src/main/resources/app/blobfit/core/equipment.json  (blob frames, family, badge, live load anchors)

Weight stacks and plate-loaded horns are left out of the atlases. Their calls are recorded
(position, which layer, mirrored or not) so the app draws them live from the selected kg.
"""
import json, os, sys
EQ = '/mnt/project-files/equipment/tools'
sys.path.insert(0, EQ)
sys.path.insert(0, '/mnt/project-files/animations/tools')
from PIL import Image
import parts, kit
from sc_free import *          # SC, comp, blob_layer, PAL, CW, CH, L
import sc_free
from badges import badge_png, FAMILY, G as BADGES

OUT = os.path.join(os.path.dirname(__file__), '..', 'core', 'src', 'main', 'resources', 'app', 'blobfit', 'core')
lib = json.load(open('/mnt/project-files/exercise-library/exercises.corrected.json'))['exercises']
BADGE_OF = {'barbell': 'barbell', 'dumbbell': 'dumbbell', 'kettlebell': 'kettlebell', 'bodyweight': 'body', 'free weight': 'plate',
            'sled': 'plate', 'machine': 'machine', 'cable': 'cable', 'cardio machine': 'cardio'}

orig_stack, orig_horn = parts.stack, kit.plates_horn
calls, mode = [], {'v': 'mark'}

def rec_stack(x, y_bot, n=7, sel=None, lift=0):
    i = len(calls); calls.append(dict(kind='stack', x=x, y=y_bot, n=n, sel=sel, lift=lift))
    if mode['v'] == 'empty': return L()
    ly = orig_stack(x, y_bot, n, sel, lift)
    o = L(); o.px = {k: f'#{i}' for k in ly.px}; calls[i]['px'] = set(ly.px); return o

def rec_horn(x, y, n=None, kg_side=None):
    i = len(calls); calls.append(dict(kind='horn', x=x, y=y))
    if mode['v'] == 'empty': return L()
    ly = orig_horn(x, y, n, kg_side)
    o = L(); o.px = {k: f'#{i}' for k in ly.px}; calls[i]['px'] = set(ly.px); return o

for m in list(sys.modules.values()):
    d = getattr(m, '__dict__', None)
    if not d: continue
    if d.get('stack') is orig_stack: d['stack'] = rec_stack
    if d.get('plates_horn') is orig_horn: d['plates_horn'] = rec_horn

def rle(get, w, h):
    """Run-length string over the w*h pixels, row by row: <count><char>, '.' is clear."""
    out, prev, n = [], None, 0
    for y in range(h):
        for x in range(w):
            c = get(x, y)
            if c == prev: n += 1
            else:
                if prev is not None: out.append(f'{n}{prev}')
                prev, n = c, 1
    out.append(f'{n}{prev}')
    return ''.join(out)

def enc(ly):
    px = {k: v for k, v in ly.px.items() if not v.startswith('#')}
    return rle(lambda x, y: px.get((x, y), '.'), CW, CH)

def img(ly):
    im = Image.new('RGBA', (CW, CH), (0, 0, 0, 0))
    for (x, y), c in ly.px.items():
        if 0 <= x < CW and 0 <= y < CH and not c.startswith('#'): im.putpixel((x, y), PAL[c] + (255,))
    return im

back = Image.new('RGBA', (CW * 2, CH * len(lib)), (0, 0, 0, 0)); front = back.copy()
out = {}
for row, e in enumerate(lib):
    ex = e['id']
    s = e.get('start'); parts.LOAD['kg'] = float(s) if isinstance(s, (int, float)) else 0.0
    frames = []
    for t in (0, 1):
        # Pass 1: mark the load layers to see where they end up.
        calls.clear(); mode['v'] = 'mark'
        b, f, pose, dy = SC[ex](t)
        cb, cf = comp(*b), comp(*f)
        loads = []
        for i, c in enumerate(calls):
            tag = f'#{i}'
            for name, ly in (('back', cb), ('front', cf)):
                pts = {k for k, v in ly.px.items() if v == tag}
                if not pts: continue
                mir = not pts <= c['px']
                loads.append(dict(kind=c['kind'], layer=name, x=c['x'], y=c['y'], n=c.get('n', 0),
                                  lift=c.get('lift', 0), sel=c.get('sel'), mirror=mir))
        # Pass 2: the scene without any load.
        calls.clear(); mode['v'] = 'empty'
        b, f, pose, dy = SC[ex](t)
        cb, cf = comp(*b), comp(*f)
        back.paste(img(cb), (t * CW, row * CH)); front.paste(img(cf), (t * CW, row * CH))
        p = {k: v for k, v in pose.items()}
        p['dy'] = dy
        frames.append(dict(pose=p, loads=loads, back=enc(cb), front=enc(cf)))
    b_ = BADGE_OF[e['equipment']]
    out[ex] = dict(row=row, family=FAMILY[b_], badge=b_, start=parts.LOAD['kg'], frames=frames)

os.makedirs(OUT, exist_ok=True)
# Preview atlases for people, next to the generator (the app reads the JSON only).
back.save('/tmp/equip_back.png'); front.save('/tmp/equip_front.png')
order = json.load(open('/mnt/project-files/equipment/sprites/badges.json'))['order']
inv = {v: k for k, v in PAL.items()}
badges = {}
for k in order:
    bp = badge_png(k).convert('RGBA')
    def g(x, y, bp=bp):
        r, gg, b, a = bp.getpixel((x, y))
        if a < 128: return '.'
        return inv.get((r, gg, b)) or min(PAL, key=lambda c: sum((u - v) ** 2 for u, v in zip(PAL[c], (r, gg, b))))
    badges[k] = rle(g, 11, 11)
json.dump(dict(canvas=[CW, CH], badges=badges, exercises=out), open(os.path.join(OUT, 'equipment.json'), 'w'), separators=(',', ':'))
n = sum(len(f['loads']) for v in out.values() for f in v['frames'])
print('exercises', len(out), 'load anchors', n)
