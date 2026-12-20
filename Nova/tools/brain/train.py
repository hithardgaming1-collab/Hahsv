"""Train the Nova understanding model and export app/src/main/assets/nova_brain.bin.

  python3 train.py DATA_DIR OUT_BIN [--epochs N]

DATA_DIR holds train.tsv / dev.tsv (from gen_data.py).  Pure numpy + scipy, no GPU needed.
"""
import argparse
import json
import os
import struct
import sys
import time

import numpy as np
import scipy.sparse as sp

import feats
import spec
import spec_comm, spec_device, spec_organize, spec_screen_talk, spec_none  # noqa: F401

NB, NBT = feats.NB, feats.NBT

# Intents that create or change saved data, or send something, always ask "Did you mean ...?" first.
ASK_EXTRA = {"alarm", "remind", "note", "shop_add", "todo_add", "shop_remove", "todo_remove", "event_add", "sms"}
for _it in spec.INTENTS:
    if _it["name"] in ASK_EXTRA:
        _it["risk"] = "ask"
D, H = 32, 64
INTENT_NAMES = [it["name"] for it in spec.INTENTS] + [spec.NONE]
C = len(INTENT_NAMES)
IDX = {n: i for i, n in enumerate(INTENT_NAMES)}
TAGS = ["O"] + spec.SLOT_TYPES
S = len(TAGS)
TIDX = {t: i for i, t in enumerate(TAGS)}


def read_tsv(path):
    rows = []
    for ln in open(path):
        p = ln.rstrip("\n").split("\t")
        rows.append(p)
    return rows


def csr_from_ids(id_lists, nb, mean=True):
    indptr = [0]
    indices = []
    for ids in id_lists:
        indices.extend(ids)
        indptr.append(len(indices))
    indices = np.asarray(indices, dtype=np.int32)
    indptr = np.asarray(indptr, dtype=np.int64)
    lens = np.diff(indptr).astype(np.float32)
    data = np.repeat(1.0 / np.maximum(lens, 1.0), lens.astype(np.int64)).astype(np.float32) if mean else np.ones(len(indices), np.float32)
    return sp.csr_matrix((data, indices, indptr), shape=(len(id_lists), nb))


def softmax(z):
    z = z - z.max(axis=1, keepdims=True)
    e = np.exp(z)
    return e / e.sum(axis=1, keepdims=True)


class Adam:
    def __init__(self, params, lr):
        self.p = params
        self.lr = lr
        self.m = [np.zeros_like(p) for p in params]
        self.v = [np.zeros_like(p) for p in params]
        self.t = 0

    def step(self, grads, lr=None):
        self.t += 1
        lr = lr or self.lr
        b1, b2 = 0.9, 0.999
        for p, g, m, v in zip(self.p, grads, self.m, self.v):
            m *= b1
            m += (1 - b1) * g
            v *= b2
            v += (1 - b2) * g * g
            mh = m / (1 - b1 ** self.t)
            vh = v / (1 - b2 ** self.t)
            p -= lr * mh / (np.sqrt(vh) + 1e-8)


# ------------------------------------------------------------------------------------------ intent model
def init_intent(rng):
    return dict(E=(rng.standard_normal((NB, D)) * 0.05).astype(np.float32),
                W1=(rng.standard_normal((D, H)) * np.sqrt(2.0 / D)).astype(np.float32), b1=np.zeros(H, np.float32),
                W2=(rng.standard_normal((H, C)) * np.sqrt(1.0 / H)).astype(np.float32), b2=np.zeros(C, np.float32))


def forward(m, X):
    emb = X @ m["E"]
    pre = emb @ m["W1"] + m["b1"]
    z = np.maximum(pre, 0)
    return emb, pre, z, z @ m["W2"] + m["b2"]


def train_intent(train_ids, y, epochs, rng, dev=None, smoothing=0.05, drop=0.12, bs=256):
    m = init_intent(rng)
    opt = Adam([m["E"], m["W1"], m["b1"], m["W2"], m["b2"]], lr=0.01)
    n = len(y)
    steps_total = epochs * ((n + bs - 1) // bs)
    step = 0
    Y = np.full((n, C), smoothing / (C - 1), np.float32)
    Y[np.arange(n), y] = 1 - smoothing
    for ep in range(epochs):
        order = rng.permutation(n)
        tot = 0.0
        for s in range(0, n, bs):
            b = order[s:s + bs]
            ids = []
            for i in b:
                l = train_ids[i]
                if drop > 0 and len(l) > 3:
                    keep = rng.random(len(l)) >= drop
                    kept = [x for x, k in zip(l, keep) if k]
                    l = kept if kept else l
                ids.append(l)
            X = csr_from_ids(ids, NB)
            emb, pre, z, logits = forward(m, X)
            p = softmax(logits)
            tot += float(-(Y[b] * np.log(p + 1e-9)).sum())
            dl = (p - Y[b]) / len(b)
            dW2 = z.T @ dl
            db2 = dl.sum(0)
            dz = dl @ m["W2"].T
            dpre = dz * (pre > 0)
            dW1 = emb.T @ dpre
            db1 = dpre.sum(0)
            demb = dpre @ m["W1"].T
            dE = np.asarray(X.T @ demb)
            lr = 0.01 * 0.5 * (1 + np.cos(np.pi * step / steps_total)) + 1e-4
            opt.step([dE, dW1, db1, dW2, db2], lr=lr)
            step += 1
        msg = "  epoch %d  loss %.4f" % (ep + 1, tot / n)
        if dev is not None:
            acc = (forward(m, dev[0])[3].argmax(1) == dev[1]).mean()
            msg += "  dev acc %.3f" % acc
        print(msg, flush=True)
    return m


def quant_rows(M):
    """int8 per-row with float16 scale; returns (q int8, scale float16, dequantised float32)."""
    mx = np.abs(M).max(axis=1)
    sc = (mx / 127.0).astype(np.float16)
    scf = sc.astype(np.float32)
    scf_safe = np.where(scf == 0, 1.0, scf)
    q = np.clip(np.round(M / scf_safe[:, None]), -127, 127).astype(np.int8)
    deq = (q.astype(np.float32) * scf[:, None]).astype(np.float32)
    return q, sc, deq


# ------------------------------------------------------------------------------------------ tagger
def tag_rows(rows):
    """rows (intent, text, tags) -> per-token feature id lists + labels"""
    ids, labels = [], []
    for r in rows:
        toks = r[1].split()
        tags = r[2].split()
        if len(toks) != len(tags):
            continue
        for i in range(len(toks)):
            ids.append(feats.tag_feats(toks, i, r[0]))
            labels.append(TIDX[tags[i]])
    return ids, np.asarray(labels, dtype=np.int64)


def train_tagger(rows, epochs, rng, bs=4096):
    ids, lab = tag_rows(rows)
    n = len(lab)
    W = np.zeros((NBT, S), np.float32)
    b = np.zeros(S, np.float32)
    opt = Adam([W, b], lr=0.05)
    steps_total = epochs * ((n + bs - 1) // bs)
    step = 0
    for ep in range(epochs):
        order = rng.permutation(n)
        tot = 0.0
        for s in range(0, n, bs):
            sel = order[s:s + bs]
            X = csr_from_ids([ids[i] for i in sel], NBT, mean=False)
            logits = X @ W + b
            p = softmax(logits)
            y = lab[sel]
            tot += float(-np.log(p[np.arange(len(sel)), y] + 1e-9).sum())
            dl = p
            dl[np.arange(len(sel)), y] -= 1
            dl /= len(sel)
            dW = np.asarray(X.T @ dl) + 1e-6 * W
            lr = 0.05 * 0.5 * (1 + np.cos(np.pi * step / steps_total)) + 1e-3
            opt.step([dW, dl.sum(0)], lr=lr)
            step += 1
        print("  tagger epoch %d  loss/token %.4f" % (ep + 1, tot / n), flush=True)
    return W, b


# ------------------------------------------------------------------------------------------ export
def allowed_mask():
    mask = np.zeros((C, S), bool)
    mask[:, 0] = True
    for it in spec.INTENTS:
        for s_ in it["slots"]:
            mask[IDX[it["name"]], TIDX[s_]] = True
    return mask


def header_text(temp, thr_low, thr_high):
    lines = ["NBRN 1", "dims\t%d\t%d\t%d\t%d\t%d\t%d" % (NB, D, H, C, NBT, S), "temp\t%.6f" % temp,
             "thr\t%.4f\t%.4f" % (thr_low, thr_high), "tags\t" + ",".join(TAGS)]
    for it in spec.INTENTS:
        lines.append("intent\t%s\t%s\t%s\t%s\t%s" % (it["name"], it["risk"], it["cmd"], ",".join(it["need"]), ",".join(it["slots"])))
    lines.append("intent\tnone\tnone\t\t\t")
    return "\n".join(lines) + "\n"


def write_bin(path, hdr, m_deq_parts, tg):
    Eq, Es, W1, b1, W2, b2 = m_deq_parts
    Tq, Ts, Tb = tg
    h = hdr.encode("utf-8")
    with open(path, "wb") as f:
        f.write(b"NBRN")
        f.write(struct.pack("<I", len(h)))
        f.write(h)
        f.write(Eq.astype(np.int8).tobytes())
        f.write(Es.astype(np.float16).view(np.uint16).astype("<u2").tobytes())
        f.write(W1.astype("<f4").tobytes())
        f.write(b1.astype("<f4").tobytes())
        f.write(W2.astype("<f4").tobytes())
        f.write(b2.astype("<f4").tobytes())
        f.write(Tq.astype(np.int8).tobytes())
        f.write(Ts.astype(np.float16).view(np.uint16).astype("<u2").tobytes())
        f.write(Tb.astype("<f4").tobytes())


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("data")
    ap.add_argument("out")
    ap.add_argument("--epochs", type=int, default=12)
    ap.add_argument("--tag-epochs", type=int, default=10)
    ap.add_argument("--seed", type=int, default=7)
    a = ap.parse_args()
    rng = np.random.default_rng(a.seed)
    train = read_tsv(os.path.join(a.data, "train.tsv"))
    dev = read_tsv(os.path.join(a.data, "dev.tsv"))
    t0 = time.time()
    tr_ids = [feats.intent_feats(r[1].split()) for r in train]
    y = np.asarray([IDX[r[0]] for r in train])
    dv_ids = [feats.intent_feats(r[1].split()) for r in dev]
    yd = np.asarray([IDX[r[0]] for r in dev])
    Xd = csr_from_ids(dv_ids, NB)
    print("features ready %.0fs  train=%d dev=%d classes=%d" % (time.time() - t0, len(train), len(dev), C), flush=True)
    m = train_intent(tr_ids, y, a.epochs, rng, dev=(Xd, yd))
    Eq, Es, Edeq = quant_rows(m["E"])
    mq = dict(m)
    mq["E"] = Edeq
    logits_dev = forward(mq, Xd)[3]
    print("dev acc float %.4f  quantised %.4f" % ((forward(m, Xd)[3].argmax(1) == yd).mean(), (logits_dev.argmax(1) == yd).mean()))
    # temperature on dev
    best = (1e9, 1.0)
    for T in np.arange(0.5, 4.01, 0.1):
        p = softmax(logits_dev / T)
        nll = -np.log(p[np.arange(len(yd)), yd] + 1e-9).mean()
        if nll < best[0]:
            best = (nll, float(T))
    temp = best[1]
    print("temperature %.1f (dev NLL %.3f)" % (temp, best[0]))
    # tagger: all rows of slot-bearing intents + a share of the rest
    slot_intents = {it["name"] for it in spec.INTENTS if it["slots"]}
    rows_t = [r for r in train if r[0] in slot_intents or rng.random() < 0.25]
    print("tagger rows:", len(rows_t), flush=True)
    W, b = train_tagger(rows_t, a.tag_epochs, rng)
    Tq, Ts, Tdeq = quant_rows(W)
    hdr = header_text(temp, 0.0, 0.0)
    write_bin(a.out, hdr, (Eq, Es, mq["W1"], mq["b1"], mq["W2"], mq["b2"]), (Tq, Ts, b))
    print("wrote", a.out, os.path.getsize(a.out), "bytes  total %.0fs" % (time.time() - t0))


if __name__ == "__main__":
    main()
