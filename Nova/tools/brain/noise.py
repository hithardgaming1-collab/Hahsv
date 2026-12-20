"""Make clean training phrases look like what a small speech recogniser (Vosk) really outputs:
mis-heard words, split / merged words, dropped little words, stray fillers. Token tags are kept in step."""
import random

# word -> things it is often heard as (Indian-English accent, small model). Hand written, deliberately rough.
CONFUSE_RAW = """
torch: touch top church took tosh torch's
flashlight: flash light flash lights flesh light flashlights
flash: flesh fresh flush
light: like lights white night late right
wifi: why fi wife i wi fi wife eye why five
bluetooth: blue tooth blue to blue tooth's
turn: term tan turned turns torn ten
on: in an own one of and
off: of up if
switch: which stitch swish
open: opening opened opens a pen
call: cool cold cal calls all called
ring: rain wing rim rink rang
mom: mum mon mama
dad: dead dan that
text: tax next test
message: massage messages
send: sand sent said
saying: say in sing sailing
set: sat said sit sets get
timer: time or time her tamer timber
alarm: a lamp alarms alum a farm
wake: way wait wick week weak
remind: reminded mind re mind
reminder: remainder reminders
note: not node notes no north
notes: nodes notice nets nose
add: ad at and had
list: least lists lost
remove: removed moved remote
shopping: chopping shop in
volume: volumes all you me
louder: loud her lower loudest
quieter: quiet her quite her
brightness: bright ness bright nest
screen: scream skin screens green
battery: buttery bat tree battery's
storage: store age storing
ram: rum ramp ran rap rams
internet: in turn it interned
online: on line in line
camera: cameras cam era camel
photo: foto photos
selfie: self e selfy shelf e selfies
video: videos
music: musics muse ik
song: son long sing songs sung
next: text nest necks
previous: previews pre views
skip: ship skipped scoop skin
play: plea clay played plays pay
pause: paws pores pose post polls
resume: resumed
weather: whether wether
tomorrow: to morrow tomorrows to marrow
tonight: to night tonite
morning: mourning
navigate: navigates navigated
directions: direction
nearby: near by nearly
nearest: nearer near rest
restaurant: restaurants
pharmacy: farm a see
search: surge searched church such
google: goggle go gull
tell: tail tall tells till sell
joke: choke jokes yolk folk
fact: fat facts pact
flip: slip lip clip
coin: corn join coined
roll: role rolled rule
dice: dies ice nice dyes
hello: hallow yellow hullo
thanks: tanks thinks thank
thank: tank think thanks
repeat: repeated repeats
stop: stuff top stock stops
listening: lessening listen in listing
shield: field
dragon: dragged on drag on drag in dragons
scan: scam skin scans can scanned
link: lick lint links think ink
lock: luck lack look
screenshot: screen shot screenshots
scroll: scrawl school scrolled
read: red reed reads lead
notification: notifications
notifications: notification
calendar: calendars colander
schedule: schedules scheduled
meeting: meetings meet in
event: events even
appointment: appointments
settings: setting sittings
setting: settings
mode: mood mud
silent: silence salient
vibrate: vibrates vibrated
mute: moot meet mutt
unmute: on mute un mute
bright: right bite
brighter: righter
dim: him dem
dark: dock dork
loud: lot load louder
low: law no slow
high: hi hey
max: macs marks
maximum: maxim
minimum: minimal
lowest: lowers
highest: hi est
battery: buttery
charge: charges large
charging: charming
free: three tree
left: lift
how: who
much: march
what: watt wat
whats: watts
is: his if
the: a that
a: the uh
to: two too 2
two: to too
for: four fore 4
four: for fore
one: won
eight: ate
photo: photograph
hotspot: hot spot hot spots
airplane: aeroplane air plane
aeroplane: airplane
location: locations
gps: g p s
data: date
mobile: mobil noble
cellular: sell your lar
tethering: tethering's
headphones: head phones
earbuds: ear buds
speaker: speakers speak her
whatsapp: whats app what's up what's app watts up
youtube: you tube
instagram: insta gram
spotify: spot a fi spot if i
gmail: g mail
chrome: crome
maps: map mops
calculator: calculate or
settings: sitting
navigation: navigations
home: whom hope
office: offices
work: walk
airport: air port
station: stations
hospital: hospitals
atm: a t m
petrol: patrol
pump: bump
bank: bang
temple: temples
hotel: hotels
mall: mole maul
gym: jim gem
park: bark
cafe: cafe's
bakery: bakeries
timer: timers
countdown: count down
minutes: minute minuet
minute: minutes
seconds: second
hour: our
hours: ours
half: have
quarter: courter
past: passed
noon: moon
midnight: mid night
alarm: alarm's
sound: sounds
audio: audios
louder: lowder
softer: sofa
quiet: quite quit
silence: silent
""".strip().split("\n")

CONFUSE = {}
for ln in CONFUSE_RAW:
    k, v = ln.split(":", 1)
    CONFUSE.setdefault(k.strip(), []).extend(v.split())

# multi-word sounds that a recogniser may write as one word, or one word it writes as two
MERGE = {("wi", "fi"): "wifi", ("blue", "tooth"): "bluetooth", ("flash", "light"): "flashlight",
         ("hot", "spot"): "hotspot", ("screen", "shot"): "screenshot", ("to", "do"): "todo",
         ("head", "phones"): "headphones", ("ear", "buds"): "earbuds", ("you", "tube"): "youtube",
         ("what", "sapp"): "whatsapp", ("time", "r"): "timer", ("a", "larm"): "alarm", ("count", "down"): "countdown"}
SPLIT = {"flashlight": ["flash", "light"], "wifi": ["wi", "fi"], "bluetooth": ["blue", "tooth"],
         "hotspot": ["hot", "spot"], "screenshot": ["screen", "shot"], "todo": ["to", "do"],
         "headphones": ["head", "phones"], "earbuds": ["ear", "buds"], "youtube": ["you", "tube"],
         "whatsapp": ["whats", "app"], "countdown": ["count", "down"], "somebody": ["some", "body"],
         "anything": ["any", "thing"], "tonight": ["to", "night"], "tomorrow": ["to", "morrow"],
         "nearby": ["near", "by"], "online": ["on", "line"], "airplane": ["air", "plane"],
         "selfie": ["self", "e"], "weather": ["wether"], "timer": ["time", "r"]}

DROPPABLE = {"the", "a", "an", "my", "to", "for", "me", "please", "it", "is", "that", "this", "of", "up", "can", "you",
             "i", "do", "just", "now", "so", "and", "in", "on", "at"}
FILLERS = ["uh", "um", "the", "a", "and", "so", "uh", "oh", "like"]


def _same_span_tag(tags, i):
    """Tag for something inserted right after position i."""
    if i + 1 < len(tags) and tags[i] != "O" and tags[i] == tags[i + 1]:
        return tags[i]
    return "O"


def add_noise(tokens, tags, rng, level=1.0):
    """level 0 = none, 1 = typical, 2 = rough. Never touches the very last meaningful word count (keeps >= 1 token)."""
    toks, tgs = list(tokens), list(tags)
    if level <= 0:
        return toks, tgs
    p_sub, p_drop, p_ins, p_dup, p_char, p_swap = 0.07 * level, 0.08 * level, 0.03 * level, 0.015 * level, 0.02 * level, 0.008 * level
    p_split, p_merge = 0.35 * min(level, 1.5), 0.45 * min(level, 1.5)
    out_t, out_g = [], []
    i = 0
    while i < len(toks):
        w, g = toks[i], tgs[i]
        # merge two known pieces into one word
        if i + 1 < len(toks) and (w, toks[i + 1]) in MERGE and rng.random() < p_merge:
            out_t.append(MERGE[(w, toks[i + 1])]); out_g.append(g)
            i += 2
            continue
        r = rng.random()
        if w in SPLIT and rng.random() < p_split * 0.5:
            parts = SPLIT[w]
            out_t.extend(parts); out_g.extend([g] * len(parts))
            i += 1
            continue
        if w in DROPPABLE and g == "O" and rng.random() < p_drop and len(toks) > 2:
            i += 1
            continue
        if w in CONFUSE and rng.random() < p_sub:
            alt = rng.choice(CONFUSE[w])
            parts = alt.split()
            out_t.extend(parts); out_g.extend([g] * len(parts))
            i += 1
            continue
        if len(w) >= 5 and w.isalpha() and rng.random() < p_char:
            k = rng.randrange(1, len(w) - 1)
            op = rng.random()
            if op < 0.4:
                w = w[:k] + w[k + 1:]
            elif op < 0.7:
                w = w[:k] + rng.choice("aeiourstnlm") + w[k + 1:]
            else:
                w = w[:k] + w[k] + w[k:]
        out_t.append(w); out_g.append(g)
        if rng.random() < p_dup:
            out_t.append(w); out_g.append(g)
        if rng.random() < p_ins:
            out_t.append(rng.choice(FILLERS)); out_g.append(_same_span_tag(tgs, i) if g != "O" and False else "O")
        i += 1
    # adjacent swap (rare)
    for j in range(len(out_t) - 1):
        if rng.random() < p_swap and out_g[j] == out_g[j + 1]:
            out_t[j], out_t[j + 1] = out_t[j + 1], out_t[j]
    if not out_t:
        return list(tokens), list(tags)
    return out_t, out_g


if __name__ == "__main__":
    rng = random.Random(3)
    toks = "turn on the flashlight please".split()
    for lvl in (0.5, 1, 2):
        print(lvl, [" ".join(add_noise(toks, ["O"] * 5, rng, lvl)[0]) for _ in range(5)])
    toks = "set a timer for 10 minutes".split()
    print([" ".join(add_noise(toks, ["O", "O", "O", "O", "dur", "dur"], rng, 1.5)[0]) for _ in range(5)])
