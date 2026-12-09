import unittest
from build_catalog import *


def album(id, name, typ="album", n=10, date="2000-01-01"):
    return {"id": id, "name": name, "album_type": typ, "total_tracks": n, "release_date": date}


class Tests(unittest.TestCase):
    def test_parse_number(self):
        self.assertEqual(parse_number("123/Die drei ???: Foo"), 123)
        self.assertEqual(parse_number("001/und der Super-Papagei"), 1)
        self.assertEqual(parse_number("Folge 7: Bar"), 7)
        self.assertIsNone(parse_number("Die drei ??? Jubiläumsbox"))

    def test_clean_title(self):
        self.assertEqual(clean_title("123/Die drei ???: Foo"), "Foo")
        self.assertEqual(clean_title("001/und der Super-Papagei"), "und der Super-Papagei")
        self.assertEqual(clean_title("Plain"), "Plain")

    def test_filter(self):
        k = lambda a: keep_album(a, set(), set())[0]
        self.assertTrue(k(album("a", "12/und der Foo")))
        self.assertFalse(k(album("b", "Best of 12/Foo")))
        self.assertFalse(k(album("c", "1/Foo", typ="compilation")))
        self.assertFalse(k(album("d", "Box 1-3")))
        self.assertFalse(k(album("e", "Spezial ohne Nummer")))
        self.assertTrue(keep_album(album("f", "Spezial ohne Nummer"), {"f"}, set())[0])
        self.assertFalse(keep_album(album("g", "5/Foo"), set(), {"g"})[0])

    def test_duplicates_prefer_more_tracks_then_earlier(self):
        a = {**album("a", "5/X", n=30, date="2010-01-01"), "number": 5}
        b = {**album("b", "5/X", n=40, date="2020-01-01"), "number": 5}
        c = {**album("c", "5/X", n=40, date="2015-01-01"), "number": 5}
        kept, dropped = pick_duplicates([a, b, c])
        self.assertEqual([x["id"] for x in kept], ["c"])
        self.assertEqual(len(dropped), 2)

    def test_build_episode_orders_parts(self):
        tr = [{"id": "t2", "name": "B", "duration_ms": 2000, "track_number": 2},
              {"id": "t1", "name": "A", "duration_ms": 1000, "track_number": 1}]
        ep = build_episode("drei-fragezeichen", {**album("a", "3/Die drei ???: X", date="1999"), "images": [{"url": "u"}]}, tr, covers=False)
        self.assertEqual([p["title"] for p in ep["parts"]], ["A", "B"])
        self.assertEqual(ep["totalDurationMs"], 3000)
        self.assertEqual(ep["releaseDate"], "1999-01-01")
        self.assertIsNone(ep["coverUrl"])

    def test_normalize_date(self):
        self.assertEqual(normalize_date("2001-05"), "2001-05-01")
        self.assertEqual(normalize_date("2001-05-17"), "2001-05-17")


if __name__ == "__main__":
    unittest.main()
