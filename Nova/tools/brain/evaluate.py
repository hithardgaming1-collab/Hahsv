"""Score a trained nova_brain.bin.

  python3 evaluate.py MODEL.bin DATA_DIR [--grid] [--set-thr LOW HIGH]
Dev numbers are used to pick the thresholds; test numbers are only printed at the end.
"""
import argparse
import random
import struct
import sys

import numpy as np

import noise
import slot_gold
from brain_ref import BrainRef
from gen_data import finalize


def load(path):
    rows = []
    for ln in open(path):
        p = ln.rstrip("\n").split("\t")
        rows.append((p[0], p[1]))
    return rows


def noisy(rows, seed, k=3):
    rng = random.Random(seed)
    out = []
    for g, t in rows:
        toks = t.split()
        for j in range(k):
            lvl = [1.0, 1.6, 2.2][j % 3]
            nt, ng = noise.add_noise(toks, ["O"] * len(toks), rng, level=lvl)
            r = finalize(nt, ng)
            if r is not None and r[0]:
                out.append((g, " ".join(r[0])))
    return out


def predict(br, rows):
    res = []
    for g, t in rows:
        p = br.probs(t.split())
        k = int(np.argmax(p))
        res.append((g, br.names[k], float(p[k])))
    return res


def outcome(g, pred, p, risk, low, high):
    if pred == "none" or p < low:
        path = "silent"
    elif risk[pred] == "safe" and p >= high:
        path = "auto"
    else:
        path = "ask"
    if g == "none":
        return {"silent": "none_ok", "auto": "none_auto", "ask": "none_ask"}[path]
    if path == "silent":
        return "silent"
    if path == "auto":
        return "auto_ok" if pred == g else "auto_wrong"
    return "ask_ok" if pred == g else "ask_wrong"


def summarize(res, risk, low, high):
    cnt = {}
    for g, pred, p in res:
        o = outcome(g, pred, p, risk, low, high)
        cnt[o] = cnt.get(o, 0) + 1
    return cnt


def table(res, risk, low, high, label):
    c = summarize(res, risk, low, high)
    n_cmd = sum(1 for g, _, _ in res if g != "none")
    n_none = len(res) - n_cmd
    f = lambda k, d: 100.0 * c.get(k, 0) / max(d, 1)
    print("%-22s n=%-5d commands: auto-ok %5.1f%%  ask-ok %5.1f%%  silent %5.1f%%  ask-wrong %4.1f%%  AUTO-WRONG %4.1f%%  | none(%d): ok %5.1f%%  ask %4.1f%%  AUTO %4.1f%%"
          % (label, len(res), f("auto_ok", n_cmd), f("ask_ok", n_cmd), f("silent", n_cmd), f("ask_wrong", n_cmd), f("auto_wrong", n_cmd),
             n_none, f("none_ok", n_none), f("none_ask", n_none), f("none_auto", n_none)))
    return c


def top1(res):
    cmd = [(g, p) for g, p, _ in res if g != "none"]
    all_ok = sum(1 for g, p, _ in res if g == p)
    return all_ok / len(res), sum(1 for g, p in cmd if g == p) / max(len(cmd), 1)


def slot_eval(br, rows_with_raw):
    gold = slot_gold.parse()
    n = ok = 0
    bad = []
    per = {}
    for g, t in rows_with_raw:
        if t not in gold:
            continue
        name, p, slots, _ = br.understand(t)
        # score slots given the *gold* intent so that intent errors do not hide tagging quality
        gi = br.names.index(g)
        sl = br.slots(t.split(), gi)
        n += 1
        good = slot_gold.same(sl, gold[t])
        ok += good
        per.setdefault(g, [0, 0])
        per[g][0] += good
        per[g][1] += 1
        if not good:
            bad.append((g, t, gold[t], sl))
    return ok, n, per, bad


def set_thresholds(path, low, high):
    data = open(path, "rb").read()
    hl = struct.unpack("<I", data[4:8])[0]
    hdr = data[8:8 + hl].decode().split("\n")
    hdr = [("thr\t%.4f\t%.4f" % (low, high)) if ln.startswith("thr\t") else ln for ln in hdr]
    h = "\n".join(hdr).encode()
    open(path, "wb").write(data[:4] + struct.pack("<I", len(h)) + h + data[8 + hl:])


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("model")
    ap.add_argument("data")
    ap.add_argument("--grid", action="store_true")
    ap.add_argument("--set-thr", nargs=2, type=float)
    ap.add_argument("--final", action="store_true", help="print the test numbers")
    a = ap.parse_args()
    br = BrainRef(a.model)
    risk = {n: r for (n, r, _, _, _) in br.intents}
    dev = load(a.data + "/dev.tsv")
    dev_n = noisy(dev, 11)
    rd, rdn = predict(br, dev), predict(br, dev_n)
    print("DEV  top-1 all / commands: clean %.3f / %.3f   noisy %.3f / %.3f" % (top1(rd) + top1(rdn)))
    if a.grid:
        print("\nthreshold grid on dev (clean+noisy together):")
        both = rd + rdn
        for low in (0.3, 0.4, 0.5):
            for high in (0.6, 0.7, 0.8, 0.85, 0.9, 0.95):
                table(both, risk, low, high, "low %.2f high %.2f" % (low, high))
    if a.set_thr:
        set_thresholds(a.model, *a.set_thr)
        br = BrainRef(a.model)
        print("thresholds written:", br.thr_low, br.thr_high)
    low, high = br.thr_low, br.thr_high
    print("\nthresholds in file: low %.2f  high %.2f" % (low, high))
    table(rd, risk, low, high, "dev clean")
    table(rdn, risk, low, high, "dev noisy")
    if a.final:
        test = load(a.data + "/test.tsv")
        test_n = noisy(test, 23)
        rt, rtn = predict(br, test), predict(br, test_n)
        print("\nTEST top-1 all / commands: clean %.3f / %.3f   noisy %.3f / %.3f" % (top1(rt) + top1(rtn)))
        table(rt, risk, low, high, "TEST clean")
        table(rtn, risk, low, high, "TEST noisy")
        # worst intents on test
        errs = {}
        for g, p, pr in rt:
            if g != p:
                errs.setdefault(g, []).append(p)
        print("test intents with mistakes:", {k: v for k, v in sorted(errs.items(), key=lambda kv: -len(kv[1]))[:14]})
        ok, n, per, bad = slot_eval(br, load(a.data + "/test.tsv") + load(a.data + "/dev.tsv"))
        print("\nSLOTS (given the right intent) exact match on hand-annotated dev+test phrases: %d / %d = %.1f%%" % (ok, n, 100.0 * ok / n))
        print("  per intent:", {k: "%d/%d" % tuple(v) for k, v in per.items()})
        for g, t, gold, sl in bad[:40]:
            print("   MISS", g, "|", t, "| gold", gold, "| got", sl)


if __name__ == "__main__":
    main()
