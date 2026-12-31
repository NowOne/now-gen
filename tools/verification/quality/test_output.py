"""한국 날짜별 저장 경로와 이전 실행 재개를 실제 파일로 확인한다."""
import contextlib
import io
import json
import subprocess
import tempfile
import unittest
from datetime import datetime, timezone
from pathlib import Path
from unittest.mock import patch

import domains
import observe
import results
import regression
from collect_am import ROOT


class OutputTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name).resolve()
        self.output = self.root / "aiworks/quiality"
        for target, field, value in ((results, "OUTPUT", self.output), (results, "ROOT", self.root),
                                    (regression, "OUTPUT", self.output)):
            patcher = patch.object(target, field, value)
            patcher.start()
            self.addCleanup(patcher.stop)

    def test_korean_date_and_collision(self):
        stamp = datetime(2026, 12, 15, 15, 0, 1, tzinfo=timezone.utc).astimezone(results.KST)
        with patch.object(results, "now", return_value=stamp):
            first = results.run_folder("improve-quality", ["now-hr"])
            second = results.run_folder("improve-quality", ["now-hr"])
            self.assertEqual(first, self.output / "2026-12-16/improve-quality/00-00-01_now-hr")
            self.assertEqual(second.name, "00-00-01_now-hr_002")
            self.assertEqual(results.run_folder("gate", list(domains.REGISTRY), "_qualityFull").name,
                             "00-00-01_all_qualityFull")
        self.assertTrue(first.is_dir())
        self.assertEqual(results.previous_scan(str(first.relative_to(self.root))), first / "inventory.json")
        (first / "legacy-id.txt").write_text("a"*32, encoding="ascii")
        self.assertEqual(results.previous_scan("a"*32), first / "inventory.json")
        for path in ("../outside", str(first / ".."), "b"*32):
            with self.assertRaises(ValueError):
                results.previous_scan(path)

    def test_workflow_resumes_across_midnight_with_exact_base_and_scope(self):
        base, scope = "c"*40, ["now-hr"]
        with patch.object(results, "now", return_value=datetime(2026, 12, 15, 23, 59, 59, tzinfo=results.KST)):
            first = regression.workflow_folder(base, scope, True)
        with patch.object(results, "now", return_value=datetime(2026, 12, 16, tzinfo=results.KST)):
            self.assertEqual(regression.workflow_folder(base, scope, False), first)
            folder = results.phase_folder(first, "stage")
            self.assertEqual(folder.name, "2026-12-16_00-00-00_stage")
            regression.save(folder / "evidence.json", {"phase": "stage"})
            (first / "stage.txt").write_text(folder.name, encoding="ascii")
            self.assertEqual(regression.latest(first, "stage")[0], folder.name)
            with self.assertRaises(ValueError):
                regression.workflow_folder("d"*40, scope, False)
            with self.assertRaises(ValueError):
                regression.workflow_folder(base, ["now-am"], False)
            retry = regression.workflow_folder(base, scope, True)
            (retry / "baseline.txt").write_text("PENDING", encoding="ascii")
            self.assertEqual(regression.workflow_folder(base, scope, False), retry)
            with self.assertRaises(ValueError):
                regression.latest(retry, "baseline")

    def test_local_observation_preserves_dated_evidence_on_failure_without_changing_candidate(self):
        # 검사 중단 시에도 실행기가 날짜별 요약과 근거를 남기고 두 파일 모두 Git에서 제외한다.
        stamp = datetime(2026, 12, 15, 10, 11, 12, tzinfo=results.KST)
        with (patch.object(results, "now", return_value=stamp),
              patch("sys.argv", ["observe.py", "--domain", "all", "--offline"]),
              patch.object(observe.subprocess, "check_output", return_value="fixture"),
              patch.object(observe, "environment", return_value={}),
              patch.object(observe.gate, "sources", return_value={}),
              patch.object(observe, "full_runs", side_effect=RuntimeError("interrupted")),
              contextlib.redirect_stdout(io.StringIO())):
            with self.assertRaisesRegex(RuntimeError, "interrupted"):
                observe.main()

        run = self.output / "2026-12-15/observation/10-11-12_all"
        summary = run / "summary.md"
        evidence = run / "evidence.json"
        self.assertEqual(list(self.output.glob("*/observation/*/summary.md")), [summary])
        self.assertIn("HOLD", summary.read_text(encoding="utf-8"))
        record = json.loads(evidence.read_text(encoding="utf-8"))
        self.assertEqual(record["status"], "HOLD")
        self.assertEqual(record["domains"], list(domains.REGISTRY))
        for output in (summary, evidence):
            rel = output.relative_to(self.root).as_posix()
            self.assertEqual(subprocess.run(["git", "check-ignore", "-q", "--no-index", "--", rel],
                                            cwd=ROOT).returncode, 0)
