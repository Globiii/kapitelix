#!/usr/bin/env python3
"""Builds catalog.json from MusicBrainz only (no Spotify account, no Spotify data).

MusicBrainz core data (release/track titles, lengths) is public domain. Rate limit 1 request/s.
Usage: python3 build_catalog_mb.py [--out catalog.json] [--cache mb_cache.json]
The cache holds the raw MusicBrainz answers, so reruns and changes to the edition rule cost no requests.
"""
import argparse, json, re, sys, time
from datetime import datetime, timezone
from pathlib import Path
import build_catalog as b

HERE = Path(__file__).parent


def release_groups(artist_id):
    out, off = [], 0
    while True:
        r = b.mb_get("release-group", artist=artist_id, limit=100, offset=off)
        out += r["release-groups"]; off += 100
        if off >= r["release-group-count"]:
            return out


def episode_groups(groups, title_re):
    """One group per episode number: an Audio drama, not a compilation or live recording. Returns {number: (title, group)}."""
    rx, found = re.compile(title_re), {}
    for g in sorted(groups, key=lambda g: g.get("first-release-date") or "9999"):
        types = set(g.get("secondary-types", []))
        m = rx.match(g["title"])
        if m and "Audio drama" in types and not types & {"Compilation", "Live"}:
            found.setdefault(int(m.group(1)), (m.group(2).strip(), g))
    return found


def tracks(release):
    return [{"title": t["title"], "length": t.get("length") or 0} for m in release.get("media", []) for t in m.get("tracks", [])]


def pick_release(releases):
    """The official digital edition (what streaming players play). Several exist: drop short teaser editions (under half the
    longest), then take the newest, and with equal dates the one with fewer tracks.
    Measured against Spotify's track lists this agrees for 435 of 481 episodes; the best any rule could do is 440."""
    digital = [r for r in releases if r.get("status") == "Official" and any(m.get("format") == "Digital Media" for m in r.get("media", []))]
    pool = [r for r in (digital or [r for r in releases if r.get("status") == "Official"] or releases) if tracks(r)]
    if not pool:
        return None
    top = max(len(tracks(r)) for r in pool)
    pool = [r for r in pool if len(tracks(r)) >= top / 2]
    return max(pool, key=lambda r: (r.get("date") or "", -len(tracks(r))))


def fetch(cache, cp, key, fn):
    if key not in cache:
        for attempt in range(6):
            try:
                cache[key] = fn(); break
            except Exception as e:  # MusicBrainz answers 503/resets when throttled: back off, the cache keeps finished work
                print(f"  retry {key}: {e}", file=sys.stderr); time.sleep(30 * (attempt + 1))
        else:
            cp.write_text(json.dumps(cache)); sys.exit("MusicBrainz keeps refusing; rerun later, finished work is cached")
    return cache[key]


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=str(HERE / "catalog.mb.json"))
    ap.add_argument("--cache", default=str(HERE / "mb_cache.json"))
    args = ap.parse_args()
    cp = Path(args.cache)
    cache = json.loads(cp.read_text()) if cp.exists() else {}
    series, episodes = [], []
    for ser in b.SERIES_LIST:
        print(f"== {ser['name']}", file=sys.stderr)
        groups = fetch(cache, cp, "groups:" + ser["mbArtistId"], lambda: release_groups(ser["mbArtistId"]))
        found = episode_groups(groups, ser["mbTitle"])
        for n, (title, g) in sorted(found.items()):
            rels = fetch(cache, cp, "rels:" + g["id"], lambda: b.mb_get("release", **{"release-group": g["id"], "inc": "recordings", "limit": 25})["releases"])
            cp.write_text(json.dumps(cache))
            rel = pick_release(rels or [])
            if not rel:
                print(f"  no usable release for {n} {title!r}", file=sys.stderr); continue
            parts = [{"index": i + 1, "title": t["title"], "durationMs": t["length"], "spotifyTrackId": None} for i, t in enumerate(tracks(rel))]
            episodes.append({"seriesId": ser["id"], "number": n, "title": title, "releaseDate": b.normalize_date(g.get("first-release-date") or None),
                             "spotifyAlbumId": None, "musicbrainzId": rel["id"], "coverUrl": None,
                             "totalDurationMs": sum(p["durationMs"] for p in parts), "parts": parts})
        series.append({k: ser[k] for k in ("id", "name", "artistNames")})
    out = {"schemaVersion": b.SCHEMA_VERSION, "generatedAt": datetime.now(timezone.utc).isoformat(timespec="seconds"),
           "series": series, "episodes": episodes}
    Path(args.out).write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n")
    print(f"wrote {args.out}: {len(episodes)} episodes", file=sys.stderr)


if __name__ == "__main__":
    main()
