"""Generates HTML sources for Turtlenook Play Store graphics.
Output: <out>/feature_graphic.html and <out>/screen_N.html
"""
import sys, pathlib

out = pathlib.Path(sys.argv[1]); out.mkdir(parents=True, exist_ok=True)
logo = pathlib.Path(sys.argv[2]).read_text()

INK = "#2E3B3F"; MIST = "#DCEBEE"; TEAL = "#4F7C8A"; SAGE = "#8FB39A"; SAND = "#F3E6CF"

FACES = {  # label, fill, mood
    "Happy": ("#F6E7B8", "smile"), "Calm": ("#CFE6DA", "soft"), "Sad": ("#CCDAEC", "frown"),
    "Angry": ("#EBCFC6", "angry"), "Scared": ("#DDD3EA", "scared"), "Frustrated": ("#EFDCC4", "flat"),
    "Tired": ("#D9DDE2", "sleepy"), "Overwhelmed": ("#E3D6DE", "wavy"),
}

def face(label, size=150):
    fill, m = FACES[label]
    s = 'stroke="#3A4245" stroke-width="3.2" fill="none" stroke-linecap="round"'
    eyes = {
        "soft": f'<path d="M33 44 q5 -5 10 0 M57 44 q5 -5 10 0" {s}/>',
        "sleepy": f'<path d="M33 44 q5 5 10 0 M57 44 q5 5 10 0" {s}/>',
        "scared": f'<circle cx="38" cy="43" r="5" {s}/><circle cx="62" cy="43" r="5" {s}/>',
    }.get(m, '<circle cx="38" cy="43" r="3.6" fill="#3A4245"/><circle cx="62" cy="43" r="3.6" fill="#3A4245"/>')
    if m == "angry": eyes += f'<path d="M31 34 l12 5 M69 34 l-12 5" {s}/>'
    if m == "frown": eyes += f'<path d="M31 37 l11 -4 M69 37 l-11 -4" {s}/>'
    mouth = {
        "smile": f'<path d="M34 60 q16 16 32 0" {s}/>', "soft": f'<path d="M38 62 q12 8 24 0" {s}/>',
        "frown": f'<path d="M36 70 q14 -12 28 0" {s}/>', "angry": f'<path d="M36 70 q14 -12 28 0" {s}/>',
        "scared": f'<ellipse cx="50" cy="66" rx="6" ry="8" {s}/>', "flat": f'<path d="M38 66 h24" {s}/>',
        "sleepy": f'<path d="M40 66 h20" {s}/>', "wavy": f'<path d="M34 66 q4 -6 8 0 t8 0 t8 0 t8 0" {s}/>',
    }[m]
    return (f'<svg width="{size}" height="{size}" viewBox="0 0 100 100"><circle cx="50" cy="50" r="46" '
            f'fill="{fill}" stroke="#3A4245" stroke-width="2.4"/>{eyes}{mouth}</svg>')

BASE_CSS = f"""
*{{box-sizing:border-box;margin:0;padding:0}}
body{{font-family:'Inter',sans-serif;color:{INK};-webkit-font-smoothing:antialiased}}
"""

def page(css, body, w, h):
    return (f'<!DOCTYPE html><html><head><meta charset="utf-8"><style>{BASE_CSS}'
            f'html,body{{width:{w}px;height:{h}px;overflow:hidden}}{css}</style></head><body>{body}</body></html>')

# ---------- Feature graphic 1024x500 ----------
fg_css = f"""
.fg{{width:1024px;height:500px;background:linear-gradient(120deg,{MIST} 0%,#E9F2EF 55%,{SAND} 100%);position:relative;overflow:hidden}}
.hill{{position:absolute;border-radius:50%;}}
.h1{{width:900px;height:420px;background:#CFE2DA;left:-260px;bottom:-300px}}
.h2{{width:700px;height:380px;background:#E9DCC2;right:-260px;bottom:-280px;opacity:.75}}
.logo{{position:absolute;left:92px;top:86px;width:328px;height:328px;border-radius:72px;overflow:hidden;
      box-shadow:0 18px 40px rgba(46,59,63,.16)}}
.logo svg{{width:100%;height:100%;display:block}}
.txt{{position:absolute;left:470px;top:118px;width:520px}}
.name{{font-family:'Inter Display','Inter';font-weight:700;font-size:76px;letter-spacing:-1.5px;color:{INK}}}
.tag{{font-size:29px;line-height:1.3;font-weight:500;color:#3F6E7B;margin-top:10px}}
.chips{{display:flex;gap:10px;margin-top:30px;flex-wrap:wrap}}
.chip{{background:rgba(255,255,255,.75);border:2px solid #C4D9DE;border-radius:999px;padding:9px 18px;
      font-size:20px;font-weight:600;color:{INK}}}
"""
fg = f"""<div class="fg"><div class="hill h1"></div><div class="hill h2"></div>
<div class="logo">{logo}</div>
<div class="txt"><div class="name">Turtlenook</div>
<div class="tag">The calm plan built<br>around your child.</div>
<div class="chips"><span class="chip">Works offline</span><span class="chip">No ads</span><span class="chip">No tracking</span></div>
</div></div>"""
(out / "feature_graphic.html").write_text(page(fg_css, fg, 1024, 500))

# ---------- Screenshots 1080x1920 ----------
SHOT_CSS = f"""
.shot{{width:1080px;height:1920px;background:linear-gradient(180deg,{MIST} 0%,#EEF4F2 60%,{SAND} 100%);position:relative;overflow:hidden}}
.head{{position:absolute;top:96px;left:80px;right:80px;text-align:center}}
svg{{display:block}}.logobox svg{{width:100%;height:100%}}.head h1,.head p{{text-wrap:balance}}.head h1{{font-family:'Inter Display','Inter';font-weight:700;font-size:76px;line-height:1.08;letter-spacing:-1.2px}}
.head p{{font-size:38px;line-height:1.35;color:#3F6E7B;margin-top:22px;font-weight:500}}
.phone{{position:absolute;left:150px;top:470px;width:780px;height:1600px;border-radius:84px;background:#1E2628;padding:22px;
       box-shadow:0 30px 70px rgba(46,59,63,.28)}}
.scr{{width:100%;height:100%;border-radius:64px;overflow:hidden;position:relative;background:#F3F7F9}}
.status{{height:70px;display:flex;justify-content:space-between;align-items:center;padding:0 52px;font-size:26px;font-weight:600;color:#3E4B50}}
.cam{{position:absolute;top:22px;left:50%;width:30px;height:30px;margin-left:-15px;border-radius:50%;background:#1E2628}}
.app{{padding:20px 44px}}
.row{{display:flex;justify-content:space-between;align-items:center}}
.pill{{border-radius:999px;padding:14px 26px;font-size:26px;font-weight:600}}
.h{{font-size:52px;font-weight:700;letter-spacing:-.5px}}
.sub{{font-size:28px;color:#3E4B50;line-height:1.4}}
.card{{border-radius:40px;padding:34px}}
"""

def shot(title, sub, screen_html, bg="#F3F7F9", dark=False):
    status_color = "#B7C1C4" if dark else "#3E4B50"
    body = f"""<div class="shot"><div class="head"><h1>{title}</h1><p>{sub}</p></div>
<div class="phone"><div class="scr" style="background:{bg}"><div class="cam"></div>
<div class="status" style="color:{status_color}"><span>9:41</span><span>&#9679;&#9679;&#9679;</span></div>
{screen_html}</div></div></div>"""
    return page(SHOT_CSS, body, 1080, 1920)

screens = []

# 1 Child home
screens.append(shot("Calm Mode, one tap away",
    "A big, quiet button your child can find in a hard moment.",
f"""<div class="app">
<div class="row"><div class="h">Hi, Mia</div>
<div class="row" style="gap:12px"><span class="pill" style="background:#E7E5F3;color:#2E2C4A">Help</span>
<span class="pill" style="background:#E3EDF1;color:#3E4B50">Parents/Guardian</span></div></div>
<div style="margin:70px auto 0;width:470px;height:470px;border-radius:50%;background:{TEAL};display:flex;flex-direction:column;
align-items:center;justify-content:center;color:#fff;box-shadow:0 0 0 30px #D8EAF0">
<div style="font-size:92px;font-weight:700;letter-spacing:4px">CALM</div></div>
<div class="sub" style="text-align:center;margin-top:64px;font-size:34px">Tap when feelings get big</div>
<div style="display:flex;gap:28px;margin-top:70px">
<div class="card" style="flex:1;background:#F5E9D6;text-align:center">{face("Calm",120)}<div style="font-size:32px;font-weight:600;margin-top:16px">How I feel</div></div>
<div class="card" style="flex:1;background:#E7E5F3;text-align:center"><div style="height:120px;display:flex;align-items:center;justify-content:center">
<svg width="110" height="110" viewBox="0 0 100 100"><circle cx="50" cy="50" r="40" fill="#D8EAF0" stroke="{TEAL}" stroke-width="5"/><circle cx="50" cy="50" r="20" fill="{TEAL}" opacity=".5"/></svg></div>
<div style="font-size:32px;font-weight:600;margin-top:16px">My calm things</div></div></div>
</div>"""))

# 2 Feelings
grid = "".join(f'<div style="background:#fff;border-radius:34px;padding:22px 0 18px;text-align:center">{face(k,140)}'
               f'<div style="font-size:28px;font-weight:600;margin-top:8px">{k}</div></div>' for k in FACES)
screens.append(shot("Words for big feelings",
    "Picture cards help your child show how they feel, even without words.",
f"""<div class="app"><div class="h" style="text-align:center;margin-top:10px">How do you feel?</div>
<div class="sub" style="text-align:center;margin-top:8px">You can skip</div>
<div style="display:grid;grid-template-columns:1fr 1fr;gap:24px;margin-top:40px">{grid}</div></div>"""))

# 3 Calm Mode list
acts = [("Bubble breathing", "Watch the bubble get big and small.", "#D8EAF0"),
        ("Glitter jar", "Tap to shake. Watch the sparkles fall.", "#E7E5F3"),
        ("Trace the loop", "Follow the dot with your finger.", "#F5E9D6"),
        ("My comfort thing", "Go and get Bunny. Hold it close.", "#DCEBDD"),
        ("Soft sound", "Listen to a soft, steady sound.", "#E3EDF1")]
lst = "".join(f'<div class="card" style="background:{c};margin-top:22px;padding:30px 36px"><div style="font-size:36px;font-weight:700">{a}</div>'
              f'<div class="sub" style="margin-top:6px">{d}</div></div>' for a, d, c in acts)
screens.append(shot("Their calming tools, in their order",
    "You choose what works for your child. Calm Mode shows only those.",
f"""<div class="app"><div class="h" style="text-align:center;margin-top:6px">My calm things</div>
<div class="sub" style="text-align:center;margin-top:10px;font-size:32px">You are safe. Take your time.</div>
{lst}
<div style="margin-top:34px;text-align:center"><span class="pill" style="background:{TEAL};color:#fff;font-size:32px;padding:22px 60px">I'm done</span></div></div>"""))

# 4 Bubble breathing (low light palette)
screens.append(shot("Gentle, low-stimulation activities",
    "Soft colours, slow motion, no sudden sounds. A low-light mode for evenings.",
f"""<div class="app" style="color:#D5DBDD;text-align:center"><div class="h" style="margin-top:20px">Bubble breathing</div>
<div style="margin:120px auto 0;width:560px;height:560px;border-radius:50%;background:radial-gradient(circle at 40% 35%,#4A6670,#2B3D43);
display:flex;align-items:center;justify-content:center;box-shadow:0 0 0 40px rgba(157,184,192,.08),0 0 0 90px rgba(157,184,192,.05)">
<div style="font-size:52px;font-weight:600;color:#CFDDE1">Breathe in&hellip;</div></div>
<div style="font-size:32px;margin-top:110px;color:#B7C1C4">or just watch</div>
<div style="display:flex;gap:24px;justify-content:center;margin-top:90px">
<span class="pill" style="background:#23292C;color:#B7C1C4;font-size:30px;padding:22px 40px">Something else</span>
<span class="pill" style="background:#9DB8C0;color:#15282E;font-size:30px;padding:22px 52px">I'm done</span></div></div>""",
    bg="#15191B", dark=True))

# 5 Parent mode
items = [("Meltdown guide", "One-tap help for a hard moment"), ("Sensory settings", "Sound, light, motion, colours, breathing"),
         ("Calming activities", "Choose, order and add your own"), ("Feelings history", "Daily check-ins from the last 14 days"),
         ("Share calm plan", "A PDF for Mia's teacher or carer"), ("About & privacy", "What this app is and is not")]
plist = "".join(f'<div style="background:#fff;border-radius:30px;padding:28px 34px;margin-top:18px"><div style="font-size:34px;font-weight:600">{a}</div>'
                f'<div class="sub" style="font-size:26px;margin-top:4px">{d}</div></div>' for a, d in items)
screens.append(shot("A plan built around your child",
    "Set up their sensory needs, triggers and comforts once, behind a parent PIN.",
f"""<div class="app" style="background:#F6F8F8"><div class="sub" style="font-size:28px;font-weight:600;color:#3F6E7B">Parent Mode</div>
<div class="h" style="margin-top:6px">Hello, Ana</div>{plist}</div>""", bg="#F6F8F8"))

# 6 Share plan
screens.append(shot("Home and school on the same page",
    "Share your child's calm plan with teachers and therapists as a one-page PDF.",
f"""<div class="app" style="background:#F6F8F8"><div class="h">Share calm plan</div>
<div class="sub" style="margin-top:10px">A one-page PDF for Mia's teacher, therapist or carer.</div>
<div style="background:#fff;border-radius:24px;margin-top:36px;padding:44px 46px;box-shadow:0 6px 22px rgba(0,0,0,.08)">
<div style="font-size:40px;font-weight:700;color:#3F6E7B">Mia's calm plan</div>
<div style="font-size:26px;font-weight:700;margin-top:30px">What helps Mia calm down</div>
<div class="sub" style="font-size:26px;margin-top:8px">&bull;&nbsp; Bubble breathing<br>&bull;&nbsp; Glitter jar<br>&bull;&nbsp; Holding Bunny</div>
<div style="font-size:26px;font-weight:700;margin-top:28px">Things that can be too much</div>
<div class="sub" style="font-size:26px;margin-top:8px">&bull;&nbsp; Loud, sudden sounds<br>&bull;&nbsp; Bright lights</div>
<div style="font-size:26px;font-weight:700;margin-top:28px">Note for the teacher</div>
<div class="sub" style="font-size:26px;margin-top:8px">Offer a quiet corner before asking questions.</div></div>
<div style="text-align:center;margin-top:50px"><span class="pill" style="background:#3F6E7B;color:#fff;font-size:32px;padding:24px 56px">Create PDF and share</span></div></div>""",
    bg="#F6F8F8"))

# 7 Privacy
screens.append(shot("Private by design",
    "Everything stays on your phone. No account, no ads, no tracking.",
f"""<div class="app" style="text-align:center"><div class="logobox" style="margin:90px auto 0;width:300px;height:300px;border-radius:70px;overflow:hidden">{logo}</div>
<div class="h" style="margin-top:60px">Turtlenook</div>
{''.join(f'<div class="card" style="background:#fff;margin-top:24px;text-align:left;font-size:34px;font-weight:600">{t}</div>' for t in ["Works offline","No sign-up or account","No ads, no tracking","Parent PIN keeps settings safe"])}
</div>"""))

for i, h in enumerate(screens, 1):
    (out / f"screen_{i}.html").write_text(h)
print("ok", len(screens))
