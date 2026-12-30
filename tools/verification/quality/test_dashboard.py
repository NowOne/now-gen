import tempfile
import unittest
from pathlib import Path

import dashboard


class DashboardTest(unittest.TestCase):
    def test_offline_missing_and_invalid(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            good = Path(__file__).parent / "examples/pass.json"
            out = folder / "index.html"
            dashboard.render(out, [good])
            page = out.read_text(encoding="utf-8")
            self.assertIn("비교 대상 없음", page)
            self.assertIn("4 / 4", page)
            self.assertNotIn("<script", page)
            bad = folder / "bad.json"
            bad.write_text("{}", encoding="utf-8")
            with self.assertRaises(ValueError):
                dashboard.render(out, [bad])
            self.assertEqual(page, out.read_text(encoding="utf-8"))

    def test_evidence_is_escaped_and_local(self):
        self.assertEqual(dashboard.escape('<img src="x">'), "&lt;img src=&quot;x&quot;&gt;")
        self.assertNotIn("href", dashboard.evidence(Path("."), "https://bad", Path(".")))
        self.assertNotIn("href", dashboard.evidence(Path("."), "../README.md", Path(".")))

    def test_comparison_and_partial_results(self):
        samples = Path(__file__).parent / "examples"
        with tempfile.TemporaryDirectory() as tmp:
            out = Path(tmp) / "index.html"
            dashboard.render(out, [samples / (x + ".json") for x in ("pass", "fail", "not-run")])
            page = out.read_text(encoding="utf-8")
            self.assertIn("FAIL", page)
            self.assertIn("HOLD", page)
            self.assertIn("미확인", page)
            self.assertIn("%p", page)
            self.assertNotIn("<script", page)
            self.assertNotIn("javascript:", page)
