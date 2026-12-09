#!/usr/bin/env python3
"""Compares two catalog.json files episode by episode: python3 compare_catalogs.py spotify.json musicbrainz.json"""
import json, sys, collections

def load(p):
    c = json.load(open(p))
    return {(e["seriesId"], e["number"]): e for e in c["episodes"] if e["number"]}

a, b = load(sys.argv[1]), load(sys.argv[2])
stat = collections.defaultdict(collections.Counter)
bad = []
for k in sorted(a.keys() | b.keys(), key=lambda k: (k[0], k[1])):
    s = stat[k[0]]
    if k not in b: s["only in first"] += 1; continue
    if k not in a: s["only in second"] += 1; continue
    pa, pb = a[k]["parts"], b[k]["parts"]
    if len(pa) != len(pb): s["different part count"] += 1; bad.append((k, f"{len(pa)} vs {len(pb)} parts")); continue
    worst = max((abs(x["durationMs"] - y["durationMs"]) for x, y in zip(pa, pb)), default=0)
    if worst > 3000: s["durations differ >3s"] += 1; bad.append((k, f"max duration diff {worst} ms")); continue
    s["identical structure"] += 1
for sid, s in stat.items(): print(sid, dict(s))
print("first problems:", bad[:15])
