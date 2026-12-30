import unittest
import contextlib
import io
import subprocess
from unittest.mock import patch
from pathlib import Path

import observe


class ObserveTest(unittest.TestCase):
    def test_missing_and_mixed_results(self):
        self.assertEqual(observe.trend([], []), "MISSING")
        self.assertEqual(observe.trend(["SKIP"], ["SKIP"]), "SKIPPED")
        self.assertEqual(observe.trend(["FAIL"], ["PASS"]), "UNSTABLE")
        self.assertEqual(observe.trend(["FAIL"], ["FAIL"]), "FAIL")
        self.assertEqual(observe.trend(["PASS"], ["PASS"]), "PASS")

    def test_boundaries_read_only_the_quality_project(self):
        completed = subprocess.CompletedProcess([], 0, stdout=b"")
        with patch.object(subprocess, "run", return_value=completed), \
                patch.object(observe, "tests", return_value={}) as tests:
            observe.execute("boundaries", ["qualityArchitecture", "-Pdomain=now-hr"], [], [])
        self.assertEqual([call.args[:2] for call in tests.call_args_list],
                         [(":now-quality", "qualityArchitecture")])

    def test_workflow_is_observation_only(self):
        # GitHub Actions 없이 실제 로컬 실행기가 구성하는 검사 목록과 범위를 검증한다.
        selected = observe.domains.parse("all")
        report = {"domains": selected, "runs": {}}
        with patch.object(observe, "python_tests", return_value=0) as python_tests, \
                patch.object(observe, "execute", return_value={"cases": {"sample": "PASS"}}) as execute:
            observe.full_runs(report, observe.options_for(offline=True))
        python_tests.assert_called_once_with()
        calls = [call.args for call in execute.call_args_list]
        self.assertEqual([name for name, *_ in calls], ["full1", "full2", "contracts", "boundaries", "probes"])
        for _, args, modules, _ in calls[:2]:
            self.assertEqual(args, ["qualityFull", "-Pdomain=all"])
            self.assertEqual(set(modules), set(observe.domains.bindings(selected, "full")))
        self.assertEqual(calls[3][1], ["qualityArchitecture", "-Pdomain=all"])
        self.assertEqual(calls[4][1][0], "qualityMeasurements")
        for _, args, _, options in calls:
            self.assertIn("--offline", options)
            for forbidden in ("publish", "deploy", "generateProject", "generateSources", "GenTest", "spotlessApply"):
                self.assertNotIn(forbidden, " ".join(args + options))

        # 별도로 활성화된 관찰 설정이 있으면 기존 권한 및 보존 규칙도 검사한다.
        workflows = Path(__file__).resolve().parents[3] / ".github/workflows"
        for path in workflows.glob("am-quality.y*ml"):
            with self.subTest(workflow=path.name):
                self.check_observation_workflow(path.read_text(encoding="utf-8"))

    def check_observation_workflow(self, text):
        for required in ("contents: read", "fetch-depth: 0", "persist-credentials: false", "continue-on-error: true",
                         "ubuntu-24.04", "25.0.1", "python -B tools/verification/quality/observe.py --domain all"):
            self.assertIn(required, text)
        self.assertEqual(text.count("if: always()"), 2)
        for forbidden in ("pull_request_target", "write-all", "secrets.", "publish", "deploy", "GenTest"):
            self.assertNotIn(forbidden, text)
        self.assertIn("path: aiworks/quiality/*/observation/", text)
        self.assertIn("*/observation/*/summary.md", text)

    def test_missing_xml_is_visible_in_console_and_report(self):
        output = io.StringIO()
        result = subprocess.CompletedProcess([], 0, stdout=b"> Task :now-hr-api:qualitySample\n")
        with patch("observe.subprocess.run", return_value=result), contextlib.redirect_stdout(output):
            data = observe.execute("sample", [], [":now-hr-api"], [])
        self.assertEqual(data["status"], "MISSING")
        self.assertIn("sample MISSING", output.getvalue())
