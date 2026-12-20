"""Reference implementation (Python) of what the app does with nova_brain.bin.
The Kotlin runtime must give the same answers; golden.tsv is produced from this file."""
import struct

import numpy as np

import feats


class BrainRef:
    def __init__(self, path):
        data = open(path, "rb").read()
        assert data[:4] == b"NBRN"
        hl = struct.unpack("<I", data[4:8])[0]
        hdr = data[8:8 + hl].decode("utf-8").split("\n")
        self.intents = []     # (name, risk, cmd, need[], slots[])
        self.thr_low = self.thr_high = 0.0
        self.temp = 1.0
        for ln in hdr:
            f = ln.split("\t")
            if f[0] == "dims":
                self.NB, self.D, self.H, self.C, self.NBT, self.S = [int(x) for x in f[1:7]]
            elif f[0] == "temp":
                self.temp = float(f[1])
            elif f[0] == "thr":
                self.thr_low, self.thr_high = float(f[1]), float(f[2])
            elif f[0] == "tags":
                self.tags = f[1].split(",")
            elif f[0] == "intent":
                self.intents.append((f[1], f[2], f[3], [x for x in f[4].split(",") if x], [x for x in f[5].split(",") if x]))
        off = 8 + hl
        NB, D, H, C, NBT, S = self.NB, self.D, self.H, self.C, self.NBT, self.S

        def take(dtype, count):
            nonlocal off
            a = np.frombuffer(data, dtype=dtype, count=count, offset=off)
            off += a.nbytes
            return a

        self.Eq = take(np.int8, NB * D).reshape(NB, D)
        self.Es = take("<u2", NB).view(np.float16).astype(np.float32)
        self.W1 = take("<f4", D * H).reshape(D, H)
        self.b1 = take("<f4", H)
        self.W2 = take("<f4", H * C).reshape(H, C)
        self.b2 = take("<f4", C)
        self.Tq = take(np.int8, NBT * S).reshape(NBT, S)
        self.Ts = take("<u2", NBT).view(np.float16).astype(np.float32)
        self.Tb = take("<f4", S)
        assert off == len(data), (off, len(data))
        self.names = [x[0] for x in self.intents]
        self.allowed = []
        for (_, _, _, _, slots) in self.intents:
            al = np.zeros(S, bool)
            al[0] = True
            for s in slots:
                al[self.tags.index(s)] = True
            self.allowed.append(al)

    def probs(self, toks):
        ids = feats.intent_feats(toks)
        acc = np.zeros(self.D, np.float32)
        for i in ids:
            acc += self.Eq[i].astype(np.float32) * self.Es[i]
        emb = acc / np.float32(len(ids))
        z = np.maximum(emb @ self.W1 + self.b1, 0)
        logits = z @ self.W2 + self.b2
        t = logits / np.float32(self.temp)
        t = t - t.max()
        e = np.exp(t)
        return e / e.sum()

    def slots(self, toks, intent_idx):
        name = self.names[intent_idx]
        if not toks or self.intents[intent_idx][4] == []:
            return {}
        al = self.allowed[intent_idx]
        tg = []
        for i in range(len(toks)):
            acc = np.zeros(self.S, np.float32)
            for f in feats.tag_feats(toks, i, name):
                acc += self.Tq[f].astype(np.float32) * self.Ts[f]
            acc += self.Tb
            acc = np.where(al, acc, -np.inf)
            tg.append(int(np.argmax(acc)))
        tg = feats.smooth_tags(tg)
        out = {}
        for t, (a, b) in feats.spans(tg, self.S).items():
            out[self.tags[t]] = " ".join(toks[a:b])
        return out

    def understand(self, text):
        toks = text.split()
        p = self.probs(toks)
        k = int(np.argmax(p))
        return self.names[k], float(p[k]), self.slots(toks, k), p
