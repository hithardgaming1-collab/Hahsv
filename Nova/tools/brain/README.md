# Building the Nova understanding model

Python 3 with numpy and scipy (no GPU, about two minutes). Run everything in this folder.

```
python3 gen_data.py data --seed 1                         # phrase specs -> training / dev / test sentences
python3 train.py data nova_brain.bin                      # trains + writes the ~3.3 MB model
python3 evaluate.py nova_brain.bin data --set-thr 0.5 0.9 --final   # picks the thresholds, prints scores
python3 make_golden.py nova_brain.bin data ../../app/src/test/resources/brain_golden.tsv
cp nova_brain.bin ../../app/src/main/assets/nova_brain.bin
```

* `spec_*.py` list what Nova understands: for each intent a canonical command that the skills already handle
  (`cmd`), whether it may run by itself (`risk`), its slots, and example-phrase templates plus a few hand-written
  dev/test phrases. To teach Nova a new wording, add it to the templates; to add a command, add an intent whose
  `cmd` really works in the skills. `find_conflicts.py` lists phrases two intents both produce.
* `textnorm.py` is the python twin of `Cleaner.clean` (checked byte-for-byte against the Kotlin one).
* `feats.py` (hashing, features) and `brain_ref.py` (reference inference) must stay identical to `BrainModel.kt`;
  `BrainTest` compares the Kotlin runtime with `brain_golden.tsv` produced by `brain_ref.py`.
* Train sentences never include a dev/test sentence. Dev picks the temperature and thresholds; test is only read
  by `evaluate.py --final`. All phrases were written by the same author, so scores are optimistic.
