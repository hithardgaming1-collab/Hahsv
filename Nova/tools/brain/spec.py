"""Registry of everything Nova can understand.

Each intent has
  name   short id
  cmd    the exact command text Nova's existing skills already understand ("canonical command")
         [..] marks a part that is only included when every {slot} inside it was found
  risk   "safe" = may run right away when the model is sure, "ask" = always asks "Did you mean ...?" first
  slots  which slot types the intent can carry; the first ones listed in `need` must be present
  train  phrase templates (see gram.py)  - used to generate training data
  dev    hand-written phrases used to tune settings / thresholds
  test   different hand-written phrases, looked at only for the final honest score
"""
import re

INTENTS = []
BY_NAME = {}

SLOT_TYPES = ["name", "msg", "item", "task", "time", "dur", "city", "place", "query", "app", "topic", "note", "event"]


def I(name, cmd, risk="safe", slots=(), need=(), train="", dev=(), test=()):
    assert name not in BY_NAME, name
    tr = [re.sub(r"\s+", " ", ln.strip()) for ln in train.strip().split("\n") if ln.strip()]
    d = dict(name=name, cmd=cmd, risk=risk, slots=list(slots), need=list(need), train=tr, dev=list(dev), test=list(test))
    INTENTS.append(d)
    BY_NAME[name] = d
    return d


# The "nothing to do" class. Its phrases live in spec_none.py.
NONE = "none"
