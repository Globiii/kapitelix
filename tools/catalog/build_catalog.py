#!/usr/bin/env python3
"""Builds catalog.json for the app from Spotify (+ MusicBrainz fallback).

Run on the developer's machine only. Credentials come from the environment or a
git-ignored tools/catalog/.env file:
    SPOTIFY_CLIENT_ID=...   SPOTIFY_CLIENT_SECRET=...
Usage: python3 build_catalog.py [--out catalog.json] [--series ID] [--covers]

Spotify limits (Dev Mode, since Feb 2026): no batch endpoints, search limit max 10.
So we use only: GET /search, /artists/{id}/albums, /albums/{id}. ~1 request per album.
"""
import argparse, base64, json, os, re, sys, time, urllib.error, urllib.parse, urllib.request
from datetime import datetime, timezone
from pathlib import Path

HERE = Path(__file__).parent
SCHEMA_VERSION = 1
SERIES_LIST = json.loads((HERE / "series.json").read_text())  # first artistName of each is the Spotify search term
MB_UA = "ticker-catalog-script/0.1 (personal audiobook tracker; contact via repo owner)"

# Titles that are not a single regular episode.
DENY_TITLE = re.compile(
    r"best of|box\b|sammlung|collection|compilation|jubil|hörspiel zum film|karaoke|"
    r"\bfolgen?\s*\d+\s*[-/&+]\s*\d+|\b\d+\s*[-+&]\s*\d+\s*$|live\b(?!\s+im\s+radio)|adventskalender", re.I)
NUMBER = re.compile(r"^\s*(?:folge\s*)?(\d{1,3})\s*[/:.\-]", re.I)


# ---------- pure helpers (unit-tested) ----------
def parse_number(title):
    m = NUMBER.match(title)
    return int(m.group(1)) if m else None


def clean_title(title):
    """'123/Die drei ???: Der Titel' -> 'Der Titel'."""
    t = NUMBER.sub("", title, count=1).strip()
    t = re.sub(r"^die drei \?\?\?\s*(?:und\s+)?(?:[:\-]\s*)?", lambda m: "und " if "und" in m.group(0).lower() else "", t, flags=re.I)
    return t.strip() or title.strip()


def keep_album(album, allow, deny):
    """Returns (keep, reason)."""
    if album["id"] in deny:
        return False, "deny list"
    if album["id"] in allow:
        return True, "allow list"
    if album.get("album_type") != "album":
        return False, f"album_type={album.get('album_type')}"
    if DENY_TITLE.search(album["name"]):
        return False, "title pattern"
    if parse_number(album["name"]) is None:
        return False, "no episode number"
    return True, ""


def pick_duplicates(albums):
    """One album per episode number: most tracks, then earliest release. Returns (kept, dropped)."""
    best, dropped = {}, []
    for a in albums:
        n = a["number"]
        if n is None:
            best[("x", a["id"])] = a
            continue
        cur = best.get(n)
        key = lambda x: (-x["total_tracks"], x["release_date"] or "9999")
        if cur is None or key(a) < key(cur):
            if cur: dropped.append(cur)
            best[n] = a
        else:
            dropped.append(a)
    return list(best.values()), dropped


def build_episode(series_id, album, tracks, covers):
    parts = [{"index": i + 1, "title": t["name"], "durationMs": t["duration_ms"], "spotifyTrackId": t["id"]}
             for i, t in enumerate(sorted(tracks, key=lambda t: (t.get("disc_number", 1), t["track_number"])))]
    imgs = album.get("images") or []
    return {
        "seriesId": series_id,
        "number": parse_number(album["name"]),
        "title": clean_title(album["name"]),
        "releaseDate": normalize_date(album.get("release_date")),
        "spotifyAlbumId": album["id"],
        "musicbrainzId": None,
        "coverUrl": imgs[0]["url"] if covers and imgs else None,
        "totalDurationMs": sum(p["durationMs"] for p in parts),
        "parts": parts,
    }


def normalize_date(d):
    """Spotify gives YYYY, YYYY-MM or YYYY-MM-DD; keep sortable ISO text."""
    if not d: return None
    return d + "-01-01"[len(d) - 4:] if len(d) in (4, 7) else d


# ---------- HTTP ----------
def http_json(url, headers=None, retries=5):
    for attempt in range(retries):
        req = urllib.request.Request(url, headers=headers or {})
        try:
            with urllib.request.urlopen(req, timeout=30) as r:
                return json.load(r)
        except urllib.error.HTTPError as e:
            body = e.read().decode(errors="replace")
            if e.code == 429:
                if "QUOTA_EXCEEDED" in body:
                    sys.exit("Spotify quota exceeded (per-account, not the 30 s window). Try again later.")
                wait = int(e.headers.get("Retry-After", "5")) + 1
                print(f"429, waiting {wait}s", file=sys.stderr); time.sleep(wait); continue
            if e.code >= 500 and attempt < retries - 1:
                time.sleep(2 ** attempt); continue
            raise RuntimeError(f"{e.code} for {url}: {body[:200]}")
    raise RuntimeError(f"gave up on {url}")


class Spotify:
    def __init__(self, cid, secret):
        auth = base64.b64encode(f"{cid}:{secret}".encode()).decode()
        req = urllib.request.Request(
            "https://accounts.spotify.com/api/token", data=b"grant_type=client_credentials",
            headers={"Authorization": f"Basic {auth}", "Content-Type": "application/x-www-form-urlencoded"})
        with urllib.request.urlopen(req, timeout=30) as r:
            self.h = {"Authorization": "Bearer " + json.load(r)["access_token"]}

    def get(self, path_or_url, **params):
        url = path_or_url if path_or_url.startswith("http") else \
            "https://api.spotify.com/v1" + path_or_url + ("?" + urllib.parse.urlencode(params) if params else "")
        return http_json(url, self.h)

    def paged(self, first):
        while first:
            yield from first["items"]
            first = self.get(first["next"]) if first.get("next") else None

    def find_artist(self, name):
        norm = lambda s: re.sub(r"[^a-z0-9?]", "", s.lower())
        for offset in (0, 10, 20):
            res = self.get("/search", q=name, type="artist", limit=10, offset=offset)["artists"]["items"]
            for a in res:
                if norm(a["name"]) == norm(name):
                    return a
        sys.exit(f"artist {name!r} not found")

    def albums(self, artist_id):
        # limit=10 is safe under the Dev Mode caps; ~25 requests for the full back catalogue
        first = self.get(f"/artists/{artist_id}/albums", include_groups="album", limit=10)
        return list(self.paged(first))

    def album_tracks(self, album_id):
        full = self.get(f"/albums/{album_id}")
        return full, list(self.paged(full["tracks"]))


# ---------- MusicBrainz fallback ----------
_last_mb = 0.0
def mb_get(path, **params):
    global _last_mb
    time.sleep(max(0, 1.05 - (time.time() - _last_mb)))  # 1 request/second
    _last_mb = time.time()
    params["fmt"] = "json"
    return http_json("https://musicbrainz.org/ws/2/" + path + "?" + urllib.parse.urlencode(params), {"User-Agent": MB_UA})


def mb_fill(ep, artist):
    """Fills releaseDate and, if Spotify gave no tracks, the parts. Best effort."""
    q = f'release:"{ep["title"]}" AND artist:"{artist}"'
    hits = mb_get("release", query=q, limit=5).get("releases", [])
    if not hits:
        return False
    rel = hits[0]
    ep["musicbrainzId"] = rel["id"]
    if not ep["releaseDate"] and rel.get("date"):
        ep["releaseDate"] = normalize_date(rel["date"])
    if not ep["parts"]:
        full = mb_get(f"release/{rel['id']}", inc="recordings")
        tracks = [t for m in full.get("media", []) for t in m.get("tracks", [])]
        ep["parts"] = [{"index": i + 1, "title": t["title"], "durationMs": t.get("length") or 0, "spotifyTrackId": None}
                       for i, t in enumerate(tracks)]
        ep["totalDurationMs"] = sum(p["durationMs"] for p in ep["parts"])
    return True


# ---------- main ----------
def load_env():
    f = HERE / ".env"
    if f.exists():
        for line in f.read_text().splitlines():
            if "=" in line and not line.lstrip().startswith("#"):
                k, v = line.split("=", 1); os.environ.setdefault(k.strip(), v.strip())


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--out", default=str(HERE / "catalog.json"))
    ap.add_argument("--series", help="only this series id (default: all in series.json)")
    ap.add_argument("--covers", action="store_true", help="include Spotify cover URLs (check Spotify terms first)")
    ap.add_argument("--base", help="existing catalog.json: reuse its episodes (no track requests) and keep other series; saves quota")
    ap.add_argument("--no-musicbrainz", action="store_true")
    args = ap.parse_args()

    load_env()
    cid, secret = os.environ.get("SPOTIFY_CLIENT_ID"), os.environ.get("SPOTIFY_CLIENT_SECRET")
    if not cid or not secret:
        sys.exit("Set SPOTIFY_CLIENT_ID and SPOTIFY_CLIENT_SECRET (env or tools/catalog/.env)")
    filt = json.loads((HERE / "filters.json").read_text())
    allow, deny = set(filt["allow"]), set(filt["deny"])

    sp = Spotify(cid, secret)
    base = json.loads(Path(args.base).read_text()) if args.base else {"series": [], "episodes": []}
    cache = {e["spotifyAlbumId"]: e for e in base["episodes"]}
    done = {s["id"]: s for s in base["series"]}
    wanted = [s for s in SERIES_LIST if not args.series or s["id"] == args.series]
    episodes = [e for e in base["episodes"] if e["seriesId"] not in {s["id"] for s in wanted}]
    for ser in wanted:
        print(f"== {ser['name']}", file=sys.stderr)
        raw, image = {}, None
        for src in ser.get("sources", [ser["artistNames"][0]]):  # some series are split over several Spotify artists
            artist = sp.find_artist(src)
            imgs = artist.get("images") or []
            image = image or (imgs[1] if len(imgs) > 1 else imgs[0])["url"] if imgs else image
            raw.update({a["id"]: a for a in sp.albums(artist["id"])})
        raw = list(raw.values())
        print(f"{len(raw)} albums from Spotify", file=sys.stderr)
        cands = []
        for a in raw:
            ok, why = keep_album(a, allow, deny)
            if ok:
                cands.append({**a, "number": parse_number(a["name"]), "total_tracks": a.get("total_tracks", 0)})
            else:
                print(f"  skip {a['name']!r}: {why}", file=sys.stderr)
        kept, dropped = pick_duplicates(cands)
        for a in dropped:
            print(f"  duplicate dropped {a['name']!r} ({a['id']})", file=sys.stderr)
        eps = []
        for a in sorted(kept, key=lambda a: a["number"] or 10**6):
            if a["id"] in cache and cache[a["id"]]["seriesId"] == ser["id"]:
                eps.append(cache[a["id"]]); continue
            full, tracks = sp.album_tracks(a["id"])
            eps.append(build_episode(ser["id"], full, tracks, args.covers))
        if not args.no_musicbrainz:
            for ep in eps:
                if not ep["parts"] or not ep["releaseDate"]:
                    print(f"  MusicBrainz fallback for {ep['title']!r}", file=sys.stderr)
                    mb_fill(ep, ser["artistNames"][0])
        episodes += eps
        done[ser["id"]] = {**{k: v for k, v in ser.items() if k != "sources"}, "imageUrl": image}
    series_out = [done[s["id"]] for s in SERIES_LIST if s["id"] in done]

    out = {"schemaVersion": SCHEMA_VERSION,
           "generatedAt": datetime.now(timezone.utc).isoformat(timespec="seconds"),
           "series": series_out, "episodes": episodes}
    Path(args.out).write_text(json.dumps(out, ensure_ascii=False, indent=1) + "\n")
    print(f"wrote {args.out}: {len(episodes)} episodes", file=sys.stderr)


if __name__ == "__main__":
    main()
