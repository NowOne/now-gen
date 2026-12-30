"""측정 기록의 공개 판정·비교 규칙을 합성 자료로 검증한다."""

import json
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

import metrics


def sample():
    return {
        "version": 1,
        "run_id": "sample-1",
        "commit": "a" * 40,
        "tree": "clean",
        "started_at": "2026-12-15T10:00:00+09:00",
        "finished_at": "2026-12-15T10:01:00+09:00",
        "environment": {"os": "linux", "jdk": "25", "gradle": "9.1.0"},
        "kind": "example",
        "required": {"access": ":now-am-application",
                     "wiring": ":now-admin-mvc-server"},
        "checks": [
            {"id": key, "status": "EXECUTED", "exit_code": 0,
             "counts": {"passed": 2, "failed": 0, "errors": 0, "skipped": 0, "total": 2},
             "evidence": {"run_id": "sample-1", "commit": "a" * 40, "tree": "clean",
                          "path": f"results/{key}.xml"}}
            for key in ("access", "wiring")
        ],
    }


class VerdictTests(unittest.TestCase):
    def test_fractional_seconds_preserve_instant_and_order(self):
        data = sample()
        for digits in ("1", "12", "123", "1234", "12345", "123456"):
            with self.subTest(digits=digits):
                data["started_at"] = f"2026-12-15T10:00:00.{digits}+09:00"
                data["finished_at"] = f"2026-12-15T01:00:00.{digits:0<6}Z"
                self.assertEqual(metrics.summarize(data)["verdict"], "PASS")
                data["finished_at"] = "2026-12-15T01:00:00.099999Z"
                with self.assertRaises(ValueError):
                    metrics.summarize(data)
        data["started_at"] = "2026-12-15T01:00:00.000001Z"
        data["finished_at"] = "2026-12-14T20:00:00-05:00"
        with self.assertRaises(ValueError):
            metrics.summarize(data)
        data["finished_at"] = "2026-12-15T01:00:01.1234567Z"
        with self.assertRaises(ValueError):
            metrics.summarize(data)

    def test_missing_admin_check_holds_am_run(self):
        data = sample()
        data["checks"].pop()
        result = metrics.summarize(data)
        self.assertEqual(result["verdict"], "HOLD")
        self.assertEqual(result["reasons"], {"wiring": ["MISSING_CHECK"]})

    def test_only_executed_checks_supply_the_denominator(self):
        data = sample()
        result = metrics.summarize(data)
        self.assertEqual((result["verdict"], result["executed"], result["pass_rate"]),
                         ("PASS", 4, 1.0))
        data["checks"] = []
        data["declared"] = 57
        result = metrics.summarize(data)
        self.assertEqual((result["verdict"], result["executed"], result["pass_rate"]),
                         ("HOLD", 0, None))

    def test_failures_take_priority_over_incomplete_results(self):
        for field in ("errors", "failed", "exit_code"):
            with self.subTest(field=field):
                data = sample()
                data["checks"].pop()
                check = data["checks"][0]
                if field == "exit_code":
                    check["exit_code"] = 1
                else:
                    check["counts"].update(passed=1, **{field: 1})
                result = metrics.summarize(data)
                self.assertEqual(result["verdict"], "FAIL")
                self.assertIn("MISSING_CHECK", result["reasons"]["wiring"])
                self.assertIn(field.upper(), result["reasons"]["access"])
                self.assertEqual(result["pass_rate"], 1 if field == "exit_code" else 0.5)

    def test_incomplete_checks_and_stale_evidence_do_not_count_as_success(self):
        for reason in ("NOT_RUN", "NO_EVIDENCE", "RUN_ID_MISMATCH", "COMMIT_MISMATCH",
                       "TREE_MISMATCH", "SKIPPED", "EMPTY"):
            with self.subTest(reason=reason):
                data = sample()
                check = data["checks"][1]
                if reason == "NOT_RUN":
                    check.clear()
                    check.update(id="wiring", status="NOT_RUN")
                elif reason == "NO_EVIDENCE":
                    del check["evidence"]
                elif reason == "SKIPPED":
                    check["counts"].update(skipped=1, passed=1)
                elif reason == "EMPTY":
                    check["counts"].update(passed=0, total=0)
                else:
                    key = reason.removesuffix("_MISMATCH").lower()
                    check["evidence"][key] = "b" * 40
                    check["counts"].update(failed=2, passed=0)
                result = metrics.summarize(data)
                self.assertEqual(result["verdict"], "HOLD")
                self.assertEqual(result["reasons"], {"wiring": [reason]})
                self.assertEqual(result["executed"], 3 if reason == "SKIPPED" else 2)
                self.assertEqual(result["counts"]["failed"], 0)

    def test_malformed_or_ambiguous_records_are_rejected(self):
        changes = [
            lambda d: d.update(version=2),
            lambda d: d.update(version=True),
            lambda d: d.update(required={}, checks=[]),
            lambda d: d.update(declared=-1),
            lambda d: d.update(tree="dirty"),
            lambda d: d.update(commit="abcd"),
            lambda d: d.update(started_at="2026-12-15T10:00:00"),
            lambda d: d.update(finished_at="2026-12-15T09:59:59+09:00"),
            lambda d: d.update(checks={}),
            lambda d: d["checks"].append(d["checks"][0]),
            lambda d: d["checks"][0].update(id="other"),
            lambda d: d["checks"][0].update(status="NOT_RUN"),
            lambda d: d["checks"][0].update(exit_code=False),
            lambda d: d["checks"][0]["counts"].update(skipped=-1, total=1),
            lambda d: d["checks"][0]["counts"].update(total=3),
            lambda d: d["checks"][0]["counts"].update(errors=False),
            lambda d: d["checks"][0]["evidence"].update(path="../other.xml"),
            lambda d: d["checks"][0]["evidence"].update(path="/outside/result.xml"),
            lambda d: d["checks"][0]["evidence"].update(path="results/wiring.xml"),
        ]
        for index, change in enumerate(changes):
            data = sample()
            change(data)
            with self.subTest(case=index), self.assertRaises(ValueError):
                metrics.summarize(data)


    def test_examples_are_unambiguous_and_match_their_verdicts(self):
        directory = Path(__file__).parent / "examples"
        for name, expected in (("pass", "PASS"), ("fail", "FAIL"), ("not-run", "HOLD"),
                               ("stale", "HOLD"), ("declared", "HOLD")):
            result = metrics.summarize(metrics.read_run(directory / (name + ".json")))
            self.assertEqual(result["verdict"], expected)
        with self.assertRaises(ValueError):
            metrics.parse_run('{"version": 2, "version": 1}')

    def test_current_command_failure_survives_missing_report(self):
        data = sample()
        check = data["checks"][0]
        check["exit_code"] = 1
        del check["evidence"]
        result = metrics.summarize(data)
        self.assertEqual(result["verdict"], "FAIL")
        self.assertEqual(result["reasons"]["access"], ["NO_EVIDENCE", "EXIT_CODE"])
        self.assertFalse(result["complete"])
        self.assertEqual(result["executed"], 2)


class ComparisonTests(unittest.TestCase):
    def test_same_run_id_cannot_establish_a_trend(self):
        for field in ("counts", "commit", "tree", "identical"):
            current = sample()
            if field == "counts":
                current["checks"][0]["counts"].update(passed=1, failed=1)
            elif field in ("commit", "tree"):
                current[field] = "b" * 40
                for check in current["checks"]:
                    check["evidence"][field] = current[field]
            for pair in ((sample(), current), (current, sample())):
                with self.subTest(field=field):
                    self.assertEqual(metrics.compare(*pair), {
                        "comparison": "HOLD", "reasons": ["SAME_RUN_ID"],
                        "pass_rate_delta_pp": None,
                    })

    def test_distinct_runs_of_the_same_commit_can_compare(self):
        current = sample()
        current["run_id"] = "sample-2"
        for check in current["checks"]:
            check["evidence"]["run_id"] = current["run_id"]
        self.assertEqual(metrics.compare(sample(), current), {
            "comparison": "READY", "reasons": [], "pass_rate_delta_pp": 0.0,
        })

    def test_different_required_scope_blocks_trend(self):
        current = sample()
        current["required"].pop("wiring")
        current["checks"].pop()
        result = metrics.compare(sample(), current)
        self.assertEqual(result["comparison"], "HOLD")
        self.assertIn("REQUIRED_MISMATCH", result["reasons"])
        self.assertIsNone(result["pass_rate_delta_pp"])

    def test_matching_complete_runs_can_compare_across_commits(self):
        examples = Path(__file__).parent / "examples"
        old = metrics.read_run(examples / "fail.json")
        new = metrics.read_run(examples / "pass.json")
        new["checks"].reverse()
        result = metrics.compare(old, new)
        self.assertEqual(result["comparison"], "READY")
        self.assertEqual(result["pass_rate_delta_pp"], 25.0)
        self.assertEqual(metrics.compare(new, old)["pass_rate_delta_pp"], -25.0)

    def test_incompatible_or_incomplete_runs_never_produce_deltas(self):
        for field in ("version", "environment", "kind", "incomplete", "failed_and_missing"):
            data = sample()
            if field == "version":
                data[field] = 2
            elif field == "environment":
                data[field]["jdk"] = "26"
            elif field == "kind":
                data[field] = "full"
            else:
                data["checks"].pop()
                if field == "failed_and_missing":
                    data["checks"][0]["exit_code"] = 1
            for pair in ((sample(), data), (data, sample())):
                with self.subTest(field=field):
                    result = metrics.compare(*pair)
                    self.assertEqual(result["comparison"], "HOLD")
                    self.assertIsNone(result["pass_rate_delta_pp"])


class ReviewTests(unittest.TestCase):
    def test_evaluation_and_independent_review_are_not_test_results(self):
        data = sample()
        data["evaluation"] = {"round": "2026-12-12", "stage": "05", "progress": "PARTIAL",
                              "findings": {"F-05-017": "OPEN", "F-05-003": "PARTIAL"}}
        data["verification"] = {"commit": data["commit"], "tree": "clean", "result": "BLOCKED"}
        result = metrics.summarize(data)
        self.assertEqual(result["verdict"], "PASS")
        self.assertEqual(result["evaluation"], data["evaluation"])
        self.assertEqual(result["verification"]["result"], "BLOCKED")
        data["verification"].update(commit="b" * 40, result="PASS")
        self.assertFalse(metrics.summarize(data)["verification"]["matches_candidate"])
        data["evaluation"]["progress"] = "RESOLVED"
        with self.assertRaises(ValueError):
            metrics.summarize(data)

    def test_unexpected_metadata_is_rejected_without_echoing_it(self):
        for target in ("run", "environment", "check", "evidence", "counts"):
            data = sample()
            check = data["checks"][0]
            obj = {"run": data, "environment": data["environment"], "check": check,
                   "evidence": check["evidence"], "counts": check["counts"]}[target]
            obj["raw_log"] = "should-not-appear"
            with self.subTest(target=target), self.assertRaises(ValueError) as error:
                metrics.summarize(data)
            self.assertNotIn("should-not-appear", str(error.exception))


class CommandTests(unittest.TestCase):
    def test_large_sum_never_exposes_internal_paths(self):
        script = Path(__file__).with_name("metrics.py")
        data = sample()
        # 두 입력은 각각 640자리지만 합계는 641자리다.
        count = 5 * 10**639
        for check in data["checks"]:
            check["counts"].update(passed=count, total=count)
        with tempfile.TemporaryDirectory() as directory:
            path = Path(directory) / "private-run.json"
            path.write_text(json.dumps(data), encoding="utf-8")
            run = subprocess.run(
                [sys.executable, "-B", "-X", "int_max_str_digits=640", script, path],
                capture_output=True, text=True,
            )
        self.assertEqual(run.stderr, "")
        if hasattr(sys, "get_int_max_str_digits"):
            self.assertEqual(run.returncode, 2)
            self.assertEqual(json.loads(run.stdout), {"error": "INPUT_ERROR"})
        else:
            # 정수 변환 제한이 없는 초기 Python 3.9에서는 정상 출력된다.
            self.assertEqual(run.returncode, 0)
            self.assertEqual(json.loads(run.stdout)["executed"], 10**640)

    def test_json_command_exit_codes_and_read_only_examples(self):
        script = Path(__file__).with_name("metrics.py")
        examples = script.parent / "examples"
        for names, code, key, value in [
            (["pass"], 0, "verdict", "PASS"),
            (["fail"], 1, "verdict", "FAIL"),
            (["declared"], 3, "verdict", "HOLD"),
            (["stale", "pass"], 3, "comparison", "HOLD"),
            (["pass", "pass"], 3, "comparison", "HOLD"),
            (["fail", "pass"], 0, "pass_rate_delta_pp", 25.0),
            (["absent"], 2, "error", "INPUT_ERROR"),
        ]:
            with self.subTest(names=names):
                files = [examples / (name + ".json") for name in names]
                original = {path: path.read_bytes() for path in files if path.exists()}
                run = subprocess.run([sys.executable, "-B", script, *files],
                                     capture_output=True, text=True)
                self.assertEqual(run.returncode, code)
                self.assertEqual(json.loads(run.stdout)[key], value)
                self.assertEqual(original, {path: path.read_bytes() for path in original})

class IntegrityTests(unittest.TestCase):
    def test_unexplained_command_failure_blocks_trend(self):
        data = sample()
        data["checks"][0]["exit_code"] = 1
        self.assertEqual(metrics.summarize(data)["verdict"], "FAIL")
        self.assertEqual(metrics.compare(sample(), data)["reasons"], ["INCOMPLETE"])

    def test_round_requires_a_calendar_date(self):
        data = sample()
        data["evaluation"] = {"round": "2026-02-29-02", "stage": "03",
                              "progress": "PENDING", "findings": {}}
        with self.assertRaises(ValueError):
            metrics.summarize(data)
        data["evaluation"]["round"] = "2028-02-29-02"
        self.assertEqual(metrics.summarize(data)["evaluation"], data["evaluation"])
