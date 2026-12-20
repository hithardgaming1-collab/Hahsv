"""Turn the phrase specs into training / dev / test files.

  python3 gen_data.py OUT_DIR [--seed N] [--per-intent N] [--none N]

Writes OUT_DIR/train.tsv, dev.tsv, test.tsv with columns:  intent <TAB> text <TAB> tags
`tags` has one entry per word: O or the slot type (name, msg, item, ...).
"""
import argparse
import os
import random
import re
import sys

import gram
import noise
import pools as P
import spec
import spec_comm, spec_device, spec_organize, spec_screen_talk, spec_none  # noqa: F401  (they register intents)
import find_conflicts
from textnorm import clean, number_normalize

# A phrase that two different intents both produce is ambiguous: train on neither.
_SEEN = find_conflicts.collect(3000)
AMBIG = {t for t, d in _SEEN.items() if len(d) > 1}                                   # any collision
AMBIG_REAL = {t for t, d in _SEEN.items() if len([i for i in d if i != spec.NONE]) > 1}  # two real intents
del _SEEN


def skeleton(text):
    return re.sub(r"<([a-z0-9]+)>", lambda m: "<" + find_conflicts.PH.get(m.group(1), m.group(1)) + ">", text)

POOLS = P.pools()
# placeholder -> (slot tag, pool)
PLACEHOLDERS = {
    "name": ("name", POOLS["name"]), "name1": ("name", P.SINGLE), "msg": ("msg", POOLS["msg"]),
    "app": ("app", POOLS["app"]), "city": ("city", POOLS["city"]), "place": ("place", POOLS["place"]),
    "near": ("place", POOLS["near"]), "item": ("item", POOLS["item"]), "todo": ("item", POOLS["todo"]),
    "task": ("task", POOLS["task"]), "time": ("time", POOLS["time"]), "atime": ("time", POOLS["atime"]),
    "dur": ("dur", POOLS["dur"]), "note": ("note", POOLS["note"]), "event": ("event", POOLS["event"]),
    "query": ("query", POOLS["query"]), "music": ("query", POOLS["music"]), "topic": ("topic", POOLS["topic"]),
}
FAKE_RATE = {"name": 0.14, "app": 0.10, "city": 0.08, "place": 0.06, "topic": 0.05}

PREFIX = ["hey", "ok so", "so", "um", "uh", "well", "listen", "alright", "okay", "i mean", "hi", "right", "now",
          "could you kindly", "would you mind", "i was wondering if you could", "i would like you to", "go ahead and",
          "just", "quickly", "can you just", "if you can", "hey there", "yo", "hmm", "ok", "oh", "so now", "then",
          "come on", "see", "look", "alright so", "okay so"]
SUFFIX = ["right now", "for me", "now", "quickly", "thanks", "thank you", "ok", "nova", "okay", "will you", "if you can",
          "real quick", "when you can", "asap", "again", "buddy", "my friend", "today", "then", "right away"]


def fake(rng, tag):
    if tag == "name":
        return " ".join(P.fake_word(rng, 2, 3) for _ in range(rng.choice([1, 1, 1, 2])))
    if tag == "app":
        return P.fake_word(rng, 2, 4)
    return " ".join(P.fake_word(rng, 2, 3) for _ in range(rng.choice([1, 1, 2])))


def fill(template, intent_slots, rng):
    """expanded template string -> (tokens, tags). Checks that only the intent's own slot types are used."""
    toks, tags = [], []
    for word, ph in gram.split_slots(template):
        if ph is None:
            toks.append(word)
            tags.append("O")
            continue
        tag, pool = PLACEHOLDERS[ph]
        assert tag in intent_slots, "slot %s not declared for this intent: %s" % (tag, template)
        if tag in FAKE_RATE and rng.random() < FAKE_RATE[tag]:
            val = fake(rng, tag)
        else:
            val = rng.choice(pool)
        for w in val.split():
            toks.append(w)
            tags.append(tag)
    return toks, tags


def normalise_literals(toks, tags):
    """Spoken number words in the template text become digits, exactly like Nova's Cleaner does (slot words are
    already in cleaned form)."""
    out_t, out_g = [], []
    i = 0
    while i < len(toks):
        if tags[i] != "O":
            out_t.append(toks[i]); out_g.append(tags[i]); i += 1
            continue
        j = i
        while j < len(toks) and tags[j] == "O":
            j += 1
        run = number_normalize(" ".join(toks[i:j])).split()
        out_t.extend(run); out_g.extend(["O"] * len(run))
        i = j
    return out_t, out_g


def finalize(toks, tags):
    """Run the real cleaning step; keep tags aligned if it only stripped words at the start / end."""
    toks, tags = normalise_literals(toks, tags)
    toks = [t for t in toks if t != ""]
    tags = tags[:len(toks)]
    text = " ".join(toks)
    c = clean(text)
    ctoks = c.split(" ") if c else []
    if not ctoks:
        return None
    if ctoks == toks:
        return ctoks, tags
    n, m = len(toks), len(ctoks)
    if m > n:
        return None
    for k in range(0, n - m + 1):
        if toks[k:k + m] == ctoks:
            return ctoks, tags[k:k + m]
    return None


def wrap(toks, tags, rng):
    r = rng.random()
    if r < 0.50:
        return toks, tags
    pre, suf = [], []
    if r < 0.78 or r > 0.92:
        pre = rng.choice(PREFIX).split()
    if r >= 0.70:
        suf = rng.choice(SUFFIX).split()
    return pre + toks + suf, ["O"] * len(pre) + tags + ["O"] * len(suf)


def make_sample(template, slots, rng, noise_p, wrapper_p=1.0, is_none=False):
    text = gram.sample(template, rng).replace("'", "")
    sk = skeleton(text)
    if sk in (AMBIG_REAL if is_none else AMBIG):
        return None
    toks, tags = fill(text, slots, rng)
    if rng.random() < wrapper_p:
        toks, tags = wrap(toks, tags, rng)
    if rng.random() < noise_p:
        n_toks, n_tags = noise.add_noise(toks, tags, rng, level=rng.choice([0.6, 1.0, 1.0, 1.6, 2.2]))
        if len(n_toks) > 2 or len(toks) <= 2:
            toks, tags = n_toks, n_tags
    return finalize(toks, tags)


VOCAB = set()


def word_salad(rng, vocab_list):
    n = rng.randint(2, 7)
    toks = [rng.choice(vocab_list) for _ in range(n)]
    return toks, ["O"] * n


EMPTY_FRAMES = ["turn on the", "open the", "set a", "text", "what is the", "tell me", "show me", "go to", "take a",
                "read my", "how much", "can you", "i want to", "i would like to", "remind me to", "add to my", "search for",
                "navigate to", "play the", "put on", "switch off the", "make it", "get me", "give me a", "let me",
                "i need to", "so what", "and then", "because the", "if you", "but i", "when it", "that is the", "there was a",
                "in the", "on my", "for the", "with a", "at the", "by the", "from my", "of the", "is it", "do you", "are you",
                "did i", "have you", "where is the", "which one", "what about", "how about"]


def build_train(rng, per_intent, n_none):
    rows = []
    seen = set()
    stats = {}

    def add(intent, ct):
        if ct is None:
            return False
        toks, tags = ct
        key = (intent, " ".join(toks), " ".join(tags))
        if key in seen:
            return False
        seen.add(key)
        rows.append((intent, " ".join(toks), " ".join(tags)))
        return True

    skipped = 0
    for it in spec.INTENTS:
        want, got, tries = per_intent, 0, 0
        slots = set(it["slots"])
        while got < want and tries < want * 12:
            tries += 1
            tpl = rng.choice(it["train"])
            ct = make_sample(tpl, slots, rng, noise_p=0.55)
            if ct is None:
                skipped += 1
                continue
            if add(it["name"], ct):
                got += 1
        stats[it["name"]] = got

    # "none" class
    none_tpls = [ln.strip() for ln in spec_none.NONE_TRAIN.split("\n") if ln.strip()]
    got = 0
    tries = 0
    n_templates = int(n_none * 0.62)
    while got < n_templates and tries < n_templates * 12:
        tries += 1
        ct = make_sample(rng.choice(none_tpls), set(), rng, noise_p=0.35, wrapper_p=0.45, is_none=True)
        if add(spec.NONE, ct):
            got += 1
    stats["none(templates)"] = got
    # word salad from every word seen in the intent phrases
    vocab = set()
    for r in rows:
        if r[0] != spec.NONE:
            vocab.update(w for w in r[1].split() if w.isalpha())
    vocab_list = sorted(vocab)
    got = 0
    while got < int(n_none * 0.22):
        toks, tags = word_salad(rng, vocab_list)
        if add(spec.NONE, finalize(toks, tags)):
            got += 1
    stats["none(salad)"] = got
    # empty frames / sentence beginnings that cannot be a command on their own
    got = 0
    tries = 0
    while got < int(n_none * 0.06) and tries < 5000:
        tries += 1
        f = rng.choice(EMPTY_FRAMES).split()
        if rng.random() < 0.5:
            f = rng.choice(PREFIX).split() + f
        if rng.random() < 0.4:
            f = f + rng.choice(["the", "a", "my", "and", "to", "of"]).split()
        if add(spec.NONE, finalize(f, ["O"] * len(f))):
            got += 1
    stats["none(frames)"] = got
    # a few words of a real command with the key word missing, shuffled: not a command
    got = 0
    tries = 0
    cmd_rows = [r for r in rows if r[0] != spec.NONE]
    while got < int(n_none * 0.10) and tries < 20000:
        tries += 1
        r = rng.choice(cmd_rows)
        toks = r[1].split()
        if len(toks) < 4:
            continue
        rng.shuffle(toks)
        toks = toks[: rng.randint(3, min(6, len(toks)))]
        if add(spec.NONE, finalize(toks, ["O"] * len(toks))):
            got += 1
    stats["none(shuffled)"] = got
    rng.shuffle(rows)
    return rows, stats, skipped


def load_eval(which):
    """Hand written phrases -> rows (intent, cleaned text). Slots are looked up separately (slot_gold.py)."""
    out = []
    for it in spec.INTENTS:
        for ph in it[which]:
            c = clean(ph)
            if c:
                out.append((it["name"], c, ph))
    for ph in (spec_none.NONE_DEV if which == "dev" else spec_none.NONE_TEST):
        c = clean(ph)
        if c:
            out.append((spec.NONE, c, ph))
    return out


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("out")
    ap.add_argument("--seed", type=int, default=1)
    ap.add_argument("--per-intent", type=int, default=420)
    ap.add_argument("--none", type=int, default=12000)
    a = ap.parse_args()
    rng = random.Random(a.seed)
    os.makedirs(a.out, exist_ok=True)
    rows, stats, skipped = build_train(rng, a.per_intent, a.none)
    # never train on anything that is also a held-out phrase
    held = {c for w in ("dev", "test") for (_, c, _) in load_eval(w)}
    before = len(rows)
    rows = [r for r in rows if r[1] not in held]
    with open(os.path.join(a.out, "train.tsv"), "w") as f:
        for r in rows:
            f.write("\t".join(r) + "\n")
    for w in ("dev", "test"):
        with open(os.path.join(a.out, w + ".tsv"), "w") as f:
            for intent, c, raw in load_eval(w):
                f.write("%s\t%s\t%s\n" % (intent, c, raw))
    print("train rows:", len(rows), "(removed %d that equal a held-out phrase; %d samples dropped by cleaning)" % (before - len(rows), skipped))
    low = sorted(stats.items(), key=lambda kv: kv[1])[:8]
    print("fewest per intent:", low)
    print("dev:", sum(1 for _ in open(os.path.join(a.out, "dev.tsv"))), "test:", sum(1 for _ in open(os.path.join(a.out, "test.tsv"))))


if __name__ == "__main__":
    main()
