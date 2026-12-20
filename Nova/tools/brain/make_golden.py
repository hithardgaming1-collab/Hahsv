"""Writes the golden file the Kotlin test compares against: what brain_ref.py answers for ~1800 sentences.

  python3 make_golden.py nova_brain.bin DATA_DIR OUT.tsv
columns: text <TAB> intent <TAB> prob <TAB> gap-to-second-best <TAB> slots (k=v;k=v, sorted by k)
"""
import sys

import numpy as np

from brain_ref import BrainRef
from evaluate import load, noisy


def main():
    model, data, out = sys.argv[1:4]
    br = BrainRef(model)
    rows = [t for _, t in load(data + "/dev.tsv")] + [t for _, t in load(data + "/test.tsv")]
    rows += [t for _, t in noisy(load(data + "/test.tsv"), 31, k=1)]
    seen = set()
    n = 0
    with open(out, "w") as f:
        for t in rows:
            if t in seen or not t.strip():
                continue
            seen.add(t)
            toks = t.split()
            p = br.probs(toks)
            order = np.argsort(-p)
            k = int(order[0])
            slots = br.slots(toks, k) if br.intents[k][4] else {}
            f.write("%s\t%s\t%.6f\t%.6f\t%s\n" % (t, br.names[k], p[k], p[k] - p[order[1]], ";".join("%s=%s" % (a, slots[a]) for a in sorted(slots))))
            n += 1
    print("wrote", n, "rows to", out)


if __name__ == "__main__":
    main()
