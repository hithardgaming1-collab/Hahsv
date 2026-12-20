"""Hashed features shared by the trainer, the Python reference and (re-written 1:1) the Kotlin runtime.

Hash = FNV-1a 32-bit over the UTF-8 bytes. Text is always Nova's cleaned text (ASCII a-z 0-9 . :).
"""
import functools

NB = 1 << 16      # intent-model embedding buckets
NBT = 1 << 16     # slot-tagger buckets


def fnv(s):
    h = 2166136261
    for b in s.encode("utf-8"):
        h = ((h ^ b) * 16777619) & 0xFFFFFFFF
    return h


@functools.lru_cache(maxsize=None)
def word_feats(w):
    ids = [fnv("w:" + w) % NB]
    p = "<" + w + ">"
    for n in (3, 4, 5):
        for i in range(len(p) - n + 1):
            ids.append(fnv("c:" + p[i:i + n]) % NB)
    return tuple(ids)


def intent_feats(toks):
    ids = []
    for w in toks:
        ids.extend(word_feats(w))
    n = len(toks)
    for i in range(-1, n):
        l = "^" if i < 0 else toks[i]
        r = "$" if i + 1 >= n else toks[i + 1]
        ids.append(fnv("b:" + l + " " + r) % NB)
    return ids


def tag_feats(toks, i, c):
    n = len(toks)
    w = toks[i]
    p1 = toks[i - 1] if i > 0 else "^"
    p2 = toks[i - 2] if i > 1 else "^"
    p3 = toks[i - 3] if i > 2 else "^"
    n1 = toks[i + 1] if i + 1 < n else "$"
    n2 = toks[i + 2] if i + 2 < n else "$"
    pos = min(i, 5)
    rpos = min(n - 1 - i, 5)
    pos4 = min(i, 4)
    rpos4 = min(n - 1 - i, 4)
    shape = "d" if any("0" <= ch <= "9" for ch in w) else "a"
    fs = ["b", "w:" + w, "p1:" + p1, "n1:" + n1, "p2:" + p2, "n2:" + n2, "pw:" + p1 + "|" + w, "wn:" + w + "|" + n1,
          "p21:" + p2 + "|" + p1, "p321:" + p3 + "|" + p2 + "|" + p1,
          "pre3:" + w[:3], "suf3:" + w[-3:], "suf2:" + w[-2:], "sh:" + shape, "pos:%d" % pos, "rpos:%d" % rpos,
          "ci:" + c + "|w:" + w, "ci:" + c + "|p1:" + p1, "ci:" + c + "|n1:" + n1, "ci:" + c + "|pos:%d" % pos4,
          "ci:" + c + "|rpos:%d" % rpos4, "ci:" + c + "|p2:" + p2, "ci:" + c + "|n2:" + n2]
    return [fnv(f) % NBT for f in fs]


def smooth_tags(tags):
    """Fill a one-word gap between two words of the same slot (A O A -> A A A)."""
    t = list(tags)
    for i in range(1, len(t) - 1):
        if t[i] == 0 and t[i - 1] != 0 and t[i - 1] == t[i + 1]:
            t[i] = t[i - 1]
    return t


def spans(tags, n_tags):
    """best (longest, first on ties) contiguous span per tag -> {tag: (start, end_exclusive)}"""
    best = {}
    i = 0
    while i < len(tags):
        if tags[i] == 0:
            i += 1
            continue
        j = i
        while j < len(tags) and tags[j] == tags[i]:
            j += 1
        cur = best.get(tags[i])
        if cur is None or (j - i) > (cur[1] - cur[0]):
            best[tags[i]] = (i, j)
        i = j
    return best
