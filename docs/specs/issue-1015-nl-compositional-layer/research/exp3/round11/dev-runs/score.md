key dev: 79 keyed intents re-run, 79 identical to round 10's key (79 keys there)
key ho: 40 keyed intents re-run, 40 identical to round 10's key (40 keys there)
reproduction ho (a) vs round 10 h-ALLASM-al.tsv: 557 rows, 0 differ []
reproduction r9att (a) vs round 10 r9att-ALLASM-al.tsv: 380 rows, 0 differ []
reproduction r10att (a) vs round 10 r10att-ALLASM-al.tsv: 315 rows, 0 differ []

### key-tree hits, dev
| config | ALL (960) | FREE (480) | SCHEMA (480) | a (480) | b (480) | FREE a (240) | FREE b (240) | SCHEMA a (240) | SCHEMA b (240) | accepted a/b | other tree |
|---|---|---|---|---|---|---|---|---|---|---|---|
| (a) | 782 | 315 | 467 | 417 | 365 | 182 | 133 | 235 | 232 | 801 | 19 |
| (b) | 762 (-20) | 296 (-19) | 466 (-1) | 405 (-12) | 357 (-8) | 170 (-12) | 126 (-7) | 235 (+0) | 231 (-1) | 780 | 18 |
| (c) | 764 (-18) | 298 (-17) | 466 (-1) | 406 (-11) | 358 (-7) | 171 (-11) | 127 (-6) | 235 (+0) | 231 (-1) | 782 | 18 |

### key-tree hits, ho
| config | ALL (480) | FREE (240) | SCHEMA (240) | a (240) | b (240) | FREE a (120) | FREE b (120) | SCHEMA a (120) | SCHEMA b (120) | cond (336) | fact (144) | accepted a/b | other tree |
|---|---|---|---|---|---|---|---|---|---|---|---|---|---|
| (a) | 261 | 80 | 181 | 158 | 103 | 53 | 27 | 105 | 76 | 224 | 37 | 277 | 16 |
| (b) | 254 (-7) | 78 (-2) | 176 (-5) | 155 (-3) | 99 (-4) | 53 (+0) | 25 (-2) | 102 (-3) | 74 (-2) | 217 (-7) | 37 (+0) | 264 | 10 |
| (c) | 317 (+56) | 120 (+40) | 197 (+16) | 188 (+30) | 129 (+26) | 80 (+27) | 40 (+13) | 108 (+3) | 89 (+13) | 222 (-2) | 95 (+58) | 326 | 9 |

### accepts per set
| set | rows | (a) | (b) | (c) |
|---|---|---|---|---|
| dev | 1117 | 940 | 915 | 917 |
| ho | 557 | 326 | 313 | 383 |
| r9att | 380 | 200 | 189 | 183 |
| r10att | 315 | 67 | 66 | 54 |
| r8att | 316 | 101 | 94 | 86 |

### previously judged WRONG / AMBIGUOUS accepts: 97
| set | a | b | c | n |
|---|---|---|---|---|
| ho | same reading | rejected | other reading | 2 |
| ho | same reading | rejected | rejected | 3 |
| ho | same reading | same reading | other reading | 1 |
| ho | same reading | same reading | same reading | 1 |
| r10att | same reading | rejected | rejected | 1 |
| r10att | same reading | same reading | other reading | 1 |
| r10att | same reading | same reading | rejected | 15 |
| r10att | same reading | same reading | same reading | 2 |
| r8att | other reading | other reading | other reading | 2 |
| r8att | other reading | rejected | rejected | 1 |
| r8att | rejected | rejected | rejected | 41 |
| r8att | same reading | same reading | same reading | 4 |
| r9att | rejected | rejected | rejected | 5 |
| r9att | same reading | rejected | rejected | 3 |
| r9att | same reading | same reading | rejected | 5 |
| r9att | same reading | same reading | same reading | 10 |

### right accepts lost: 83 rows (right-lost.tsv)
- key-tree hit, b: 27
- key-tree hit, c: 27
- round 10, c: 1
- round 8, b: 1
- round 8, c: 5
- round 9 attacks, b: 8
- round 9 attacks, c: 12
- round 9 held-out, b: 1
- round 9 held-out, c: 1

### newly accepted (newly-accepted.tsv): 82
- dev, first in (c), rejected in (a): 2
- ho, first in (c), accepted in (a) with another tree: 3
- ho, first in (c), rejected in (a): 68
- r10att, first in (c), accepted in (a) with another tree: 1
- r10att, first in (c), rejected in (a): 3
- r8att, first in (c), rejected in (a): 1
- r9att, first in (c), rejected in (a): 4
