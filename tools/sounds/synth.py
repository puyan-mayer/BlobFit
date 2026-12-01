import json, wave, struct, os, numpy as np
SR = 22050
OUT = "/mnt/project-files/sounds/"
NOTES = {'C':-9,'C#':-8,'D':-7,'D#':-6,'E':-5,'F':-4,'F#':-3,'G':-2,'G#':-1,'A':0,'A#':1,'B':2}
def hz(n):
    if isinstance(n,(int,float)): return float(n)
    name, octv = n[:-1], int(n[-1])
    return round(440.0 * 2 ** ((NOTES[name] + (octv-4)*12)/12), 2)

def ev(t, f0, dur, wave='square', duty=0.5, f1=None, vol=0.8, a=2, vib=None, slide='exp'):
    e = dict(t=t, wave=wave, f0=hz(f0), f1=hz(f1) if f1 is not None else hz(f0), dur=dur, vol=vol, attack=a)
    if wave=='square': e['duty']=duty
    if vib: e['vib']=dict(rate=vib[0], depth=vib[1])
    return e

def render_event(e, rng):
    n = int(SR*e['dur']/1000)
    t = np.arange(n)/SR
    f0, f1 = e['f0'], e['f1']
    p = t/(e['dur']/1000)
    freq = f0*(f1/f0)**p  # exponential glide
    if 'vib' in e:
        freq = freq*2**(e['vib']['depth']*np.sin(2*np.pi*e['vib']['rate']*t)/12)
    phase = np.cumsum(freq)/SR % 1.0
    w = e['wave']
    if w=='square': s = np.where(phase < e['duty'], 1.0, -1.0)
    elif w=='triangle': s = 4*np.abs(phase-0.5)-1  # 
    elif w=='saw': s = 2*phase-1
    elif w=='noise':
        # sample-and-hold noise, new value each cycle of freq
        idx = np.floor(np.cumsum(freq)/SR).astype(int)
        vals = rng.choice([-1.0,1.0], size=idx.max()+2)
        s = vals[idx]
    # envelope: linear attack, then linear decay to 0 over remainder
    na = max(1,int(SR*e['attack']/1000))
    env = np.ones(n)
    env[:na] = np.linspace(0,1,na)
    env[na:] = np.linspace(1,0,n-na) if e.get('sustain') is None else env[na:]
    return s*env*e['vol']

def render(sound):
    rng = np.random.default_rng(7)
    evs = sound['events']
    total = max(e['t']+e['dur'] for e in evs)
    ec = sound.get('echo')
    if ec: total += ec['delay']*ec['repeats']
    buf = np.zeros(int(SR*total/1000)+10)
    for e in evs:
        s = render_event(e, rng); i = int(SR*e['t']/1000)
        buf[i:i+len(s)] += s
    if ec:
        d = int(SR*ec['delay']/1000); dry = buf.copy()
        for k in range(1, ec['repeats']+1):
            g = ec['feedback']**k
            buf[d*k:] += dry[:len(buf)-d*k]*g
    # crude 1-pole lowpass to tame aliasing on tiny speakers
    peak = np.max(np.abs(buf)) or 1
    buf = buf/peak*sound.get('gain',0.89)
    # 3ms fade out tail to avoid click
    f = int(SR*0.003); buf[-f:] *= np.linspace(1,0,f)
    return buf

def arp(t0, notes, step, dur, **kw):
    return [ev(t0+i*step, n, dur, **kw) for i,n in enumerate(notes)]

S = {}
def add(key, var, label, events, gain=0.89, echo=None, note=''):
    S.setdefault(key, {})[var] = dict(label=label, events=events, gain=gain, note=note, **({'echo':echo} if echo else {}))


MOTIF = ['C6','E6','G6','C7','E7','G7','C8']   # the BlobFit climb
def tri_bass(t0, notes, step, dur, vol=0.55):
    return [ev(t0+i*step, n, dur, wave='triangle', vol=vol) for i,n in enumerate(notes)]

# T0 navigate
add('click','v2','Tick',[ev(0,'C7',12,duty=0.125,vol=1)],gain=0.30,note='T0. 1 note, 12 ms, thin pulse, quietest sound')
# T1 feedback
add('set_ok','v2','Up',[ev(0,'C6',45,duty=0.25), ev(45,'G6',95,duty=0.25)],gain=0.55,note='T1. C to G, the first leap of the motif')
add('error','v2','Down',[ev(0,'G5',45,duty=0.5), ev(45,'C#5',110,duty=0.5)],gain=0.55,note='T1. Mirror of set confirmed: falls a tritone, only sound outside the key')
# T2 small reward
add('xp','v2','Climb 4',arp(0,MOTIF[:3],30,45,duty=0.25)+[ev(90,'C7',100,duty=0.25)],gain=0.6,note='T2. First 4 notes of the motif, fast')
# Alert (functional)
add('rest_over','v2','Get up',[ev(0,'G6',70,duty=0.5,a=1), ev(80,'C7',110,duty=0.5,a=1), ev(260,'G6',70,duty=0.5,a=1), ev(340,'C7',110,duty=0.5,a=1), ev(520,'G6',60,duty=0.5,a=1), ev(580,'C7',60,duty=0.5,a=1), ev(640,'E7',60,duty=0.5,a=1), ev(700,'G7',260,duty=0.5,a=1)],gain=0.95,note='Alert. Call and call again, then a climb. Loudest, hollow 50% pulse to cut through gym noise')
# T3 milestones
lv = arp(0,MOTIF[:6],55,80,duty=0.25) + [ev(330,'C8',380,duty=0.25,vib=(6,0.3))] + tri_bass(0,['C5','E5','G5','C6','E6','G6'],55,80) + [ev(330,'C6',380,wave='triangle',vol=0.55)]
add('level_up','v2','Full climb',lv,gain=0.8,note='T3. The whole motif up to C8 with a triangle bass')
pr = [ev(0,'G6',70,duty=0.25), ev(90,'G6',70,duty=0.25), ev(180,'C7',190,duty=0.25), ev(380,'E7',90,duty=0.25), ev(470,'G7',260,duty=0.25,vib=(6,0.35)),
      ev(0,'E6',70,duty=0.125,vol=0.5), ev(90,'E6',70,duty=0.125,vol=0.5), ev(180,'G6',190,duty=0.125,vol=0.5), ev(380,'C7',90,duty=0.125,vol=0.5), ev(470,'E7',260,duty=0.125,vol=0.5),
      ev(180,'C5',190,wave='triangle',vol=0.6), ev(380,'G5',90,wave='triangle',vol=0.6), ev(470,'C6',260,wave='triangle',vol=0.6)]
add('pr','v2','Fanfare',pr,gain=0.82,note='T3. Ta ta TAA ta TAA: motif notes in a fanfare rhythm, 2 pulses plus bass')
# T4 trophies: one jingle, layers added per tier
def trophy(tier):
    n = {'bronze':4,'silver':4,'gold':5,'platinum':6}[tier]
    top = {'bronze':'C7','silver':'E7','gold':'G7','platinum':'C8'}[tier]
    hold = {'bronze':520,'silver':560,'gold':600,'platinum':700}[tier]
    step=60; end=n*step
    evs = arp(0,MOTIF[:n],step,90,duty=0.25) + [ev(end,top,hold,duty=0.25,vib=(6,0.3) if tier!='bronze' else None)]
    if tier!='bronze':
        third_below = {'C6':'G5','E6':'C6','G6':'E6','C7':'G6','E7':'C7','G7':'E7','C8':'G7'}
        evs += arp(0,[third_below[x] for x in MOTIF[:n]],step,90,duty=0.125,vol=0.45) + [ev(end,third_below[top],hold,duty=0.125,vol=0.45)]
    if tier in ('gold','platinum'):
        evs += [ev(0,'C5',end,wave='triangle',vol=0.6), ev(end,'C6',hold,wave='triangle',vol=0.6)]
    if tier=='platinum':
        evs += arp(end+hold-150,['G7','C8','E7','G7','C8'],45,45,duty=0.125,vol=0.35)
    echo = {'gold':dict(delay=110,feedback=0.3,repeats=2),'platinum':dict(delay=110,feedback=0.4,repeats=3)}.get(tier)
    gain = {'bronze':0.84,'silver':0.86,'gold':0.88,'platinum':0.9}[tier]
    notes = {'bronze':'melody only, ends on C7','silver':'+ harmony pulse, ends on E7','gold':'+ triangle bass + echo, ends on G7','platinum':'+ sparkle + longer echo, ends on C8'}[tier]
    add('trophy_'+tier,'v2','Layered jingle',evs,gain=gain,echo=echo,note='T4. Same jingle, '+notes)
for t in ('bronze','silver','gold','platinum'): trophy(t)
# T5 once in a lifetime
crack = lambda t,v=0.8: ev(t,4000,35,wave='noise',f1=1500,vol=v)
egg = [crack(0,0.5), crack(350,0.65), crack(560,0.8), crack(680,0.9), ev(760,3500,180,wave='noise',f1=700,vol=0.7)]
t0=940
egg += arp(t0,MOTIF,50,75,duty=0.25) + tri_bass(t0,['C5','E5','G5','C6','E6','G6','C7'],50,75)
egg += arp(t0,['G5','C6','E6','G6','C7','E7','G7'],50,75,duty=0.125,vol=0.45)
egg += [ev(t0+380,'G6',110,wave='triangle',f1='C7',vol=1), ev(t0+520,'G6',150,wave='triangle',f1='E7',vol=1)]
add('egg_hatch','v2','Hatch',egg,gain=0.95,echo=dict(delay=110,feedback=0.25,repeats=2),note='T5. Cracks speed up, burst, full motif on all voices, then two baby chirps')
def write(path, buf):
    d = (np.clip(buf,-1,1)*32767).astype('<i2')
    with wave.open(path,'wb') as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes(d.tobytes())


os.makedirs(OUT, exist_ok=True)
for key,vs in S.items():
    for var,snd in vs.items():
        write(f"{OUT}{key}.wav", render(snd))
json.dump(dict(sample_rate=SR, motif=MOTIF, sounds={k:v['v2'] for k,v in S.items()}), open(OUT+"sounds.json","w"), indent=1)
print("ok", len(S))
