"""문서 작성량과 관측 시간 측정 계약."""
import json
import tempfile
import subprocess
import sys
import unittest
from pathlib import Path


class BaselineTest(unittest.TestCase):
    def test_sample(self):
        result = subprocess.run([sys.executable, "-B", str(Path(__file__).with_name("report_baseline.py"))],
                                capture_output=True, encoding="utf-8")
        self.assertEqual(result.returncode, 0, result.stderr)
        self.assertEqual(len(result.stdout.splitlines()), 7)
        self.assertEqual(result.stdout.splitlines()[1:], [
            "m4_262,1058,812,0,NA,NA,NA",
            "m4_263,1195,830,0,NA,NA,NA",
            "m5_276,615,1980,0,NA,NA,NA",
            "m5_277,2019,2090,0,NA,NA,NA",
            "m6_354,885,3749,0,NA,NA,NA",
            "m6_357,790,5811,1,NA,NA,NA",
        ])

    def test_count_and_clock(self):
        from report_baseline import measure
        token = "a" * 40
        self.assertEqual(measure("가 \n나", token + " " + token), (2, 80, 1))
        self.assertEqual(measure("", "abc", elapsed=90, wait=10, editing=20, copies=0),
                         (0, 3, 0, 80, 20, 0))
        with self.assertRaises(ValueError):
            measure("", "", elapsed=5, wait=4, editing=3, copies=0)

    def test_observation(self):
        with tempfile.TemporaryDirectory() as temp:
            root = Path(temp)
            (root / "plan.md").write_text("ab cd", encoding="utf-8")
            (root / "report.md").write_text("가 나 다", encoding="utf-8")
            data = dict(plan="plan.md", report="report.md", elapsed=1800, wait=300, editing=240, copies=5)
            (root / "sample.json").write_text(json.dumps(data), encoding="utf-8")
            command = Path(__file__).resolve().with_name("report_baseline.py")
            result = subprocess.check_output([sys.executable, "-B", str(command), "--observation", "sample.json"],
                                             cwd=root, encoding="utf-8")
            self.assertEqual(result.splitlines()[-1], "observed,4,3,0,1500,240,5")
