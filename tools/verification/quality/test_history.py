import tempfile
import unittest
from pathlib import Path

import history


class HistoryTest(unittest.TestCase):
    def test_one_id_per_round_despite_reassessment(self):
        root = Path(__file__).resolve().parents[3]
        data = history.evaluation(root / "aiworks/agents/evaluation/reports/2026-12-12")
        self.assertEqual(len(data["findings"]), 58)
        self.assertEqual(data["findings"]["F-03-009"]["state"], "OPEN")
        self.assertTrue(any("am-review2" in item["reference"] and
                            "1603995d83e5cbd9ee8a683b0defe3094e053468" in item["commits"]
                            for item in data["reports"]))
        self.assertIn("PARTIAL", str(data["stages"]))
        self.assertIn("STALE", str(data["stages"]))

    def test_context_does_not_become_a_pass(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = Path(tmp)
            for result in ("PARTIAL", "STALE", "HOLD", "N/A", "생략"):
                file = folder / "verify.md"
                file.write_text("이전 검사 PASS\n- 판정 " + result, encoding="utf-8")
                self.assertNotEqual(history.verification(file)["result"], "PASS")
            for name in ("first", "second"):
                target = folder / name
                target.mkdir()
                (target / "README.md").write_text(
                    "| F-03-001 | AM | x | 1 | 2 | 3 | OPEN | - |\n"
                    "| F-03-001 | HR | y | 1 | 2 | 3 | OPEN | - |", encoding="utf-8")
            rounds = [history.evaluation(folder / name) for name in ("first", "second")]
            self.assertEqual(sum(len(r["findings"]) for r in rounds), 2)
            self.assertIn("HR", str(rounds[0]["findings"]))
            self.assertIn("AM", str(rounds[0]["findings"]))
    def test_previous_round_files_and_explicit_reuse(self):
        base = Path(__file__).resolve().parents[3] / "aiworks/agents/evaluation/reports"
        first = history.evaluation(base / "2026-12-02")
        second = history.evaluation(base / "2026-12-12")
        self.assertGreaterEqual(len(first["reports"]), 6)
        self.assertTrue(any("F-04-013·014·016" in item["text"] for item in second["reuse"]))
        self.assertTrue(all(item["path"].is_relative_to((base / "2026-12-02").resolve())
                            for item in second["reuse"]))
