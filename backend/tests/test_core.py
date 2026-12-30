"""Stdlib unit tests for backend transliteration, correction, auth, and rate limiting."""

from __future__ import annotations

import csv
import pathlib
import sys
import unittest

BACKEND_ROOT = pathlib.Path(__file__).resolve().parents[1]
REPO_ROOT = BACKEND_ROOT.parent
if str(BACKEND_ROOT) not in sys.path:
    sys.path.insert(0, str(BACKEND_ROOT))

from app.security import SlidingWindowRateLimiter, verify_api_key
from app.transliteration import correct_manglish_conservatively, transliterate_malayalam


class BackendCoreTests(unittest.TestCase):
    def test_transliterates_core_sentences_without_translation(self) -> None:
        raw = transliterate_malayalam("നാളെ ഞാൻ ഓഫീസിൽ വരും")
        self.assertEqual(raw, "naale njaan oopheesil varum")
        self.assertNotIn("tomorrow", raw.lower())

        q = transliterate_malayalam("നിങ്ങൾ എവിടെയാണ്?")
        self.assertEqual(q, "ningal evideyaanu?")

    def test_conservative_correction_and_name_preservation(self) -> None:
        corrected, changed = correct_manglish_conservatively("naale njaan  oopheesil varum ?")
        self.assertTrue(changed)
        self.assertEqual(corrected, "naale njan office-il varum?")

        name_text, name_changed = correct_manglish_conservatively("Basil Kochi-yil varum")
        self.assertFalse(name_changed)
        self.assertEqual(name_text, "Basil Kochi-yil varum")

    def test_verify_api_key_behavior(self) -> None:
        self.assertTrue(verify_api_key("", None))
        self.assertFalse(verify_api_key("secret-key", None))
        self.assertFalse(verify_api_key("secret-key", "wrong-key"))
        self.assertTrue(verify_api_key("secret-key", "secret-key"))

    def test_sliding_window_rate_limiter(self) -> None:
        limiter = SlidingWindowRateLimiter(max_requests=2, window_seconds=10.0)
        self.assertTrue(limiter.allow("client-1", now=0.0))
        self.assertTrue(limiter.allow("client-1", now=1.0))
        self.assertFalse(limiter.allow("client-1", now=2.0))
        # Different client is unaffected.
        self.assertTrue(limiter.allow("client-2", now=2.0))
        # After window slides past t=0.0, request is allowed again.
        self.assertTrue(limiter.allow("client-1", now=11.0))

    def test_corpus_csv_is_readable_and_non_empty(self) -> None:
        corpus_path = REPO_ROOT / "tests" / "data" / "manglish_corpus.csv"
        with corpus_path.open(encoding="utf-8") as handle:
            rows = list(csv.DictReader(handle))
        self.assertGreaterEqual(len(rows), 60)
        for row in rows:
            output = transliterate_malayalam(row["malayalam"])
            self.assertTrue(output.strip(), f"Empty transliteration for {row['malayalam']}")


if __name__ == "__main__":
    unittest.main()
