"""Tiny phrase grammar used to write training phrases compactly.

  {a|b|c}   pick one (an empty choice is allowed: {a|b|})
  [x y]     optional, included about half of the time
  <name>    a slot placeholder, filled from a pool; its words get the slot's tag
  @MACRO    replaced by the macro text before anything else

Everything is written already in the form Nova's Cleaner produces: lower-case, no apostrophes
(dont, whats, im), digits for numbers. gen_data.py double-checks that with the real cleaner twin.
"""
import random
import re

MACROS = {}


def macro(name, text):
    MACROS[name] = text


def expand_macros(s):
    # longest names first so @TORCH2 is not eaten by @TORCH
    for k in sorted(MACROS, key=len, reverse=True):
        s = s.replace("@" + k, MACROS[k])
    return s


class _P:
    def __init__(self, s):
        self.s = s
        self.i = 0

    def seq(self, stop):
        out = []
        buf = []
        while self.i < len(self.s) and self.s[self.i] not in stop:
            c = self.s[self.i]
            if c == "{":
                if buf:
                    out.append(("t", "".join(buf)))
                    buf = []
                self.i += 1
                alts = [self.seq("|}")]
                while self.s[self.i] == "|":
                    self.i += 1
                    alts.append(self.seq("|}"))
                assert self.s[self.i] == "}", self.s
                self.i += 1
                out.append(("c", alts))
            elif c == "[":
                if buf:
                    out.append(("t", "".join(buf)))
                    buf = []
                self.i += 1
                alts = [self.seq("|]")]
                while self.s[self.i] == "|":
                    self.i += 1
                    alts.append(self.seq("|]"))
                assert self.s[self.i] == "]", self.s
                self.i += 1
                out.append(("o", alts))
            else:
                buf.append(c)
                self.i += 1
        if buf:
            out.append(("t", "".join(buf)))
        return out


def _eval(nodes, rng):
    parts = []
    for kind, val in nodes:
        if kind == "t":
            parts.append(val)
        elif kind == "c":
            parts.append(_eval(rng.choice(val), rng))
        else:
            if rng.random() < 0.5:
                parts.append(_eval(rng.choice(val), rng))
    return "".join(parts)


_cache = {}


def parse(tpl):
    tpl = expand_macros(tpl)
    if tpl not in _cache:
        p = _P(tpl)
        nodes = p.seq("")
        assert p.i == len(tpl), "unbalanced template: " + tpl
        _cache[tpl] = nodes
    return _cache[tpl]


def sample(tpl, rng):
    """One random expansion, whitespace-collapsed, commas removed."""
    return re.sub(r"\s+", " ", _eval(parse(tpl), rng).replace(",", " ")).strip()


def count_variants(tpl, cap=10 ** 9):
    def cnt(nodes):
        n = 1
        for kind, val in nodes:
            if kind == "c":
                n *= sum(cnt(a) for a in val)
            elif kind == "o":
                n *= 1 + sum(cnt(a) for a in val)
        return min(n, cap)
    return cnt(parse(tpl))


def split_slots(text):
    """'call <name> now' -> [('call', None), ('<name>', 'name'), ('now', None)]"""
    out = []
    for tok in text.split(" "):
        m = re.fullmatch(r"<([a-z]+)>", tok)
        out.append((tok, m.group(1) if m else None))
    return out


def parse_annotated(text):
    """Hand-written dev/test phrases: 'give [name mom] a ring' -> tokens, tags.

    Square brackets mark a slot: first word is the slot type, the rest are its words."""
    toks, tags = [], []
    i = 0
    while i < len(text):
        if text[i] == "[":
            j = text.index("]", i)
            inner = text[i + 1:j].split(" ")
            slot, words = inner[0], inner[1:]
            assert words, text
            for w in words:
                toks.append(w)
                tags.append(slot)
            i = j + 1
        elif text[i] == " ":
            i += 1
        else:
            j = i
            while j < len(text) and text[j] not in " [":
                j += 1
            toks.append(text[i:j])
            tags.append("O")
            i = j
    return toks, tags


if __name__ == "__main__":
    macro("X", "{a|b}")
    r = random.Random(1)
    for t in ["call @X [now|later] <name>", "{turn|switch} {on|off} the [big] light"]:
        print(t, "->", [sample(t, r) for _ in range(4)], count_variants(t))
    print(parse_annotated("give [name mom] a [msg i will be late] ring"))
