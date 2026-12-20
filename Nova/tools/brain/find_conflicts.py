"""List phrases that are written (by different templates) for two different intents.

   python3 find_conflicts.py [--cap N]
Exact duplicates after cleaning, placeholders replaced by their slot type. Run this after editing any spec file.
"""
import collections
import random
import re
import sys

import gram
import spec
import spec_comm, spec_device, spec_organize, spec_screen_talk, spec_none  # noqa: F401
from textnorm import clean

PH = {"name": "name", "name1": "name", "msg": "msg", "app": "app", "city": "city", "place": "place", "near": "place",
      "item": "item", "todo": "item", "task": "task", "time": "time", "atime": "time", "dur": "dur", "note": "note",
      "event": "event", "query": "query", "music": "query", "topic": "topic"}


def expand_nodes(nodes, cap):
    outs = [""]
    for kind, val in nodes:
        if kind == "t":
            outs = [o + val for o in outs]
        else:
            alts = []
            for a in val:
                alts.extend(expand_nodes(a, cap))
            if kind == "o":
                alts.append("")
            if len(outs) * len(alts) > cap:
                return None
            outs = [o + a for o in outs for a in alts]
        if len(outs) > cap:
            return None
    return outs


def variants(tpl, cap, rng):
    nodes = gram.parse(tpl)
    full = expand_nodes(nodes, cap)
    if full is None:
        full = [gram.sample(tpl, rng) for _ in range(cap)]
    res = set()
    for s in full:
        s = re.sub(r"\s+", " ", s.replace(",", " ")).strip()
        s = re.sub(r"<([a-z0-9]+)>", lambda m: "<" + PH.get(m.group(1), m.group(1)) + ">", s)
        res.add(s)
    return res


def collect(cap=4000):
    rng = random.Random(0)
    seen = collections.defaultdict(lambda: collections.defaultdict(list))   # text -> intent -> [template idx]
    for it in spec.INTENTS:
        for idx, tpl in enumerate(it["train"]):
            for s in variants(tpl, cap, rng):
                seen[s][it["name"]].append(idx)
    none_tpls = [ln.strip() for ln in spec_none.NONE_TRAIN.split("\n") if ln.strip()]
    for idx, tpl in enumerate(none_tpls):
        for s in variants(tpl, cap, rng):
            seen[s][spec.NONE].append(idx)
    return seen


def main():
    cap = 4000
    if "--cap" in sys.argv:
        cap = int(sys.argv[sys.argv.index("--cap") + 1])
    seen = collect(cap)
    conf = {t: d for t, d in seen.items() if len(d) > 1}
    print("distinct phrases:", len(seen), " conflicting:", len(conf))
    pair = collections.defaultdict(list)
    for t, d in conf.items():
        pair[tuple(sorted(d))].append((t, d))
    for k, v in sorted(pair.items(), key=lambda kv: -len(kv[1])):
        print("\n%d  %s" % (len(v), k))
        for t, d in v[:6]:
            print("     %-48s %s" % (t, {i: sorted(set(x)) for i, x in d.items()}))


if __name__ == "__main__":
    main()
