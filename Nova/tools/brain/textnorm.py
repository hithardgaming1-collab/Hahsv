"""Python twin of Nova's Kotlin text cleaning (Cleaner.clean + NumberWords.normalize).

The model only ever sees text that went through Cleaner.clean on the phone, so training text must go
through the same steps. tests: tools check this file against the real Kotlin on many strings.
"""
import re

ONES = ["zero", "one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten",
        "eleven", "twelve", "thirteen", "fourteen", "fifteen", "sixteen", "seventeen", "eighteen", "nineteen"]
TENS = {"twenty": 20, "thirty": 30, "forty": 40, "fourty": 40, "fifty": 50,
        "sixty": 60, "seventy": 70, "eighty": 80, "ninety": 90}
SCALES = {"thousand": 1_000, "lakh": 100_000, "lakhs": 100_000, "lac": 100_000,
          "million": 1_000_000, "crore": 10_000_000, "billion": 1_000_000_000}
KEEP_ONE_AFTER = {"the", "no", "any", "this", "that", "which", "every", "each", "another", "some"}
NONE, UNIT, TEEN, TENS_, HUNDRED, SCALE = 0, 1, 2, 3, 4, 5

LEAD = re.compile(r"^(?:(?:hey|ok|okay) )?nova\b ?")
POLITE = re.compile(
    r"^(?:(?:please|can you|could you|would you|will you|i want you to|i want to|i would like to|id like to|i need you to) )+")


def _is_num_word(w):
    return w in ONES or w in TENS or w == "hundred" or w in SCALES


def number_normalize(text):
    tokens = [t for t in re.split(r"\s+", text.strip()) if t]
    out = []
    i = 0
    while i < len(tokens):
        first = tokens[i]
        if not _is_num_word(first):
            out.append(first)
            i += 1
            continue
        next_is_number = i + 1 < len(tokens) and _is_num_word(tokens[i + 1])
        if first == "one" and not next_is_number and i > 0 and tokens[i - 1] in KEEP_ONE_AFTER:
            out.append(first)
            i += 1
            continue
        total = 0
        cur = 0
        last = NONE
        j = i
        while j < len(tokens):
            w = tokens[j]
            idx = ONES.index(w) if w in ONES else -1
            if 0 <= idx <= 9:
                if last in (NONE, TENS_, HUNDRED, SCALE):
                    cur += idx
                    last = UNIT
                else:
                    break
            elif 10 <= idx <= 19:
                if last in (NONE, HUNDRED, SCALE):
                    cur += idx
                    last = TEEN
                else:
                    break
            elif w in TENS:
                if last in (NONE, HUNDRED, SCALE):
                    cur += TENS[w]
                    last = TENS_
                else:
                    break
            elif w == "hundred":
                cur = 100 if cur == 0 else cur * 100
                last = HUNDRED
            elif w in SCALES:
                total += (1 if cur == 0 else cur) * SCALES[w]
                cur = 0
                last = SCALE
            elif w == "and" and last in (HUNDRED, SCALE) and j + 1 < len(tokens) and _is_num_word(tokens[j + 1]):
                pass
            else:
                break
            j += 1
        value = str(total + cur)
        if j + 1 < len(tokens) and tokens[j] == "point" and tokens[j + 1] in ONES and ONES.index(tokens[j + 1]) <= 9:
            sb = value + "."
            k = j + 1
            while k < len(tokens) and tokens[k] in ONES and ONES.index(tokens[k]) <= 9:
                sb += str(ONES.index(tokens[k]))
                k += 1
            value = sb
            j = k
        out.append(value)
        i = j
    return " ".join(out)


def clean(raw):
    s = raw.lower().replace("'", "").replace("\u2019", "")
    s = re.sub(r"[^a-z0-9.: ]", " ", s)
    s = re.sub(r"\s+", " ", s).strip()
    s = LEAD.sub("", s, count=1)
    s = POLITE.sub("", s, count=1)
    s = re.sub(r" please$", "", s)
    s = number_normalize(s)
    s = re.sub(r"\s+", " ", s).strip().rstrip(".")
    return s
