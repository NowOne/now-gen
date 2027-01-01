"""시범 비교 보고서의 수치와 원문 근거를 함께 검증한다."""

import io
import json
import statistics
import subprocess
import unittest
import zipfile
from collections import Counter

import benchmark
import metrics
import regression


def read(path):
    return json.loads(path.read_text(encoding="utf-8"))


class PilotEvidenceTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        # 원본을 작업 폴더에 복사하지 않고 검증 대상만 한 번에 읽는다.
        reports = "aiworks/report/2026_12"
        spec = "tools/verification/quality/benchmark.json"
        data = subprocess.check_output([
            "git", "archive", "--format=zip", regression.PILOT_REVISION, "--", spec,
            f"{reports}/task_m4_260/run1.json", f"{reports}/task_m4_260/run2.json",
            f"{reports}/task_m4_265/pilot.json", f"{reports}/task_m4_267",
        ], cwd=benchmark.ROOT)
        archive = zipfile.ZipFile(io.BytesIO(data))
        cls.addClassCleanup(archive.close)
        root = zipfile.Path(archive)
        cls.reports = root / reports
        cls.pilot = cls.reports / "task_m4_267"
        cls.spec = read(root / spec)

    def test_same_conditions_and_case_outcomes(self):
        before, after = (self.pilot / side for side in ("before", "after"))
        old, new = (read(folder / "manifest.json") for folder in (before, after))
        self.assertNotEqual(old["commit"], new["commit"])
        for key in ("commands", "scopes", "environment"):
            self.assertEqual(old[key], new[key])
        seen = set()
        for group in ("A", "B"):
            baseline = None
            for folder, manifest in ((before, old), (after, new)):
                for index in (1, 2):
                    run = metrics.parse_run((folder / f"{group}{index}.json").read_text(encoding="utf-8"))
                    command = read(folder / run["run_id"] / "command.json")
                    self.assertEqual(command["command"], manifest["commands"][group])
                    self.assertEqual(command["exit_code"], 0 if group == "A" else 1)
                    elapsed = (metrics.timestamp(run["finished_at"]) - metrics.timestamp(run["started_at"])).total_seconds()
                    self.assertAlmostEqual(elapsed, command["elapsed_ns"] / 1e9, delta=0.000002)
                    self.assertEqual(run["commit"], manifest["commit"])
                    self.assertEqual(run["environment"], manifest["environment"])
                    self.assertEqual(run["required"], {
                        name: module for module, names in manifest["scopes"][group].items() for name in names})
                    self.assertNotIn(run["run_id"], seen)
                    seen.add(run["run_id"])
                    summary = metrics.summarize(run)
                    self.assertEqual(summary["verdict"], "PASS" if group == "A" else "FAIL")
                    self.assertEqual(summary["executed"], 57 if group == "A" else 47)
                    self.assertEqual(summary["counts"]["failed"], 0 if group == "A" else 2)
                    self.assertEqual(summary["counts"]["skipped"], 0 if group == "A" else 1)
                    cases = {}
                    for check in run["checks"]:
                        rel = check["evidence"]["path"]
                        self.assertEqual(rel, run["run_id"] + "/" + check["id"] + ".json")
                        detail = read(folder / rel)
                        for key in ("run_id", "commit", "tree"):
                            self.assertEqual(detail[key], run[key])
                        self.assertRegex(detail["sha256"], "^[0-9a-f]{64}$")
                        self.assertEqual(detail["counts"], check["counts"])
                        totals = Counter(c["status"] for c in detail["cases"])
                        for status in ("passed", "failed", "errors", "skipped"):
                            self.assertEqual(check["counts"][status], totals[status])
                        for case in detail["cases"]:
                            identity = check["id"], case["name"]
                            self.assertNotIn(identity, cases)
                            cases[identity] = case["status"], case.get("type")
                    if baseline is None:
                        baseline = cases
                    self.assertEqual(cases, baseline)

    def test_detection_and_benchmark(self):
        first, second = (read(self.reports / f"task_m4_260/run{i}.json") for i in (1, 2))
        for item in (first, second):
            coverage = {c["type"]: (int(c["covered"]), int(c["missed"])) for c in item["coverage"]}
            self.assertEqual(coverage["LINE"], (27, 0))
            self.assertEqual(coverage["BRANCH"], (20, 2))
            self.assertEqual(Counter(m["status"] for m in item["mutations"]), {"KILLED": 18})
        pilot = read(self.reports / "task_m4_265/pilot.json")
        self.assertEqual(self.spec["weights"], benchmark.SPEC["weights"])
        self.assertEqual(self.spec["budget"], benchmark.SPEC["budget"])
        self.assertEqual(benchmark.compare(pilot["runs"], "rules"), pilot["summary"])
        self.assertEqual(len(pilot["runs"]), 6)
        for item in pilot["runs"]:
            self.assertEqual(item["settings"]["spec"], benchmark.digest(self.spec))
            result = benchmark.grade(dict(item, state="SUBMITTED"), item["decision"])
            self.assertEqual((result["state"], result["score"]), (item["state"], item["score"]))

    def test_comparison_values_and_observation(self):
        comparison = read(self.pilot / "comparison.json")
        for group in ("A", "B"):
            pairs = []
            for n in (1, 2):
                old, new = (read(self.pilot / side / f"{group}{n}.json") for side in ("before", "after"))
                pairs.append(metrics.compare(old, new))
            self.assertEqual(pairs, comparison[group]["paired"])
            for side in ("before", "after"):
                rows = [read(self.pilot / side / f"{group}{n}.json") for n in (1, 2)]
                seconds = [(metrics.timestamp(r["finished_at"]) - metrics.timestamp(r["started_at"])).total_seconds()
                           for r in rows]
                data = comparison[group][side]
                self.assertEqual(data["seconds"], seconds)
                self.assertAlmostEqual(data["mean"], statistics.mean(seconds))
                self.assertAlmostEqual(data["variance"], statistics.variance(seconds))
                self.assertEqual(data["counts"], metrics.summarize(rows[0])["counts"])
        report = read(self.pilot / "observation.json")
        self.assertEqual(report["runs"], regression.pilot_runs())
        self.assertEqual(report["before"], report["after"])
        self.assertEqual(report["python"], 0)
        runs = report["runs"]
        self.assertEqual(runs["full1"]["cases"], runs["full2"]["cases"])
        self.assertEqual(Counter(runs["full1"]["cases"].values()), {"PASS": 118, "FAIL": 3, "SKIP": 1})
        self.assertEqual(Counter(runs["contracts"]["cases"].values()), {"PASS": 14})
