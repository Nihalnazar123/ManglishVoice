"""FastAPI contract tests (run with `pytest` once backend requirements are installed)."""

from __future__ import annotations

import os
import unittest

try:
    from fastapi.testclient import TestClient
    from app.main import app

    FASTAPI_AVAILABLE = True
except ImportError:
    FASTAPI_AVAILABLE = False


@unittest.skipUnless(FASTAPI_AVAILABLE, "fastapi/httpx not installed in this environment")
class BackendApiTests(unittest.TestCase):
    def setUp(self) -> None:
        os.environ.pop("MANGLISH_API_KEY", None)
        self.client = TestClient(app)

    def test_health_endpoint(self) -> None:
        res = self.client.get("/health")
        self.assertEqual(res.status_code, 200)
        self.assertEqual(res.json()["status"], "ok")

    def test_convert_without_and_with_correction(self) -> None:
        res = self.client.post("/v1/manglish/convert", json={"text": "നാളെ ഞാൻ ഓഫീസിൽ വരും", "correct": False})
        self.assertEqual(res.status_code, 200)
        data = res.json()
        self.assertEqual(data["raw_manglish"], "naale njaan oopheesil varum")
        self.assertEqual(data["manglish"], "naale njaan oopheesil varum")
        self.assertFalse(data["corrected"])

        res_corr = self.client.post("/v1/manglish/convert", json={"text": "നാളെ ഞാൻ ഓഫീസിൽ വരും", "correct": True})
        self.assertEqual(res_corr.status_code, 200)
        self.assertEqual(res_corr.json()["manglish"], "naale njan office-il varum")
        self.assertTrue(res_corr.json()["corrected"])

    def test_rejects_blank_and_oversized_input(self) -> None:
        self.assertEqual(self.client.post("/v1/manglish/convert", json={"text": "   "}).status_code, 422)
        self.assertEqual(self.client.post("/v1/manglish/convert", json={"text": "a" * 1001}).status_code, 422)

    def test_enforces_api_key_when_configured(self) -> None:
        os.environ["MANGLISH_API_KEY"] = "test-secret"
        try:
            unauth = self.client.post("/v1/manglish/convert", json={"text": "നാളെ"})
            self.assertEqual(unauth.status_code, 401)
            ok = self.client.post(
                "/v1/manglish/convert",
                json={"text": "നാളെ"},
                headers={"X-API-Key": "test-secret"},
            )
            self.assertEqual(ok.status_code, 200)
        finally:
            os.environ.pop("MANGLISH_API_KEY", None)
