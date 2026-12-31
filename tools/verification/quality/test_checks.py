"""자체 검사와 배포 산출물의 재사용 경계."""
import json
import sys
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

import checks
import regression


class ExternalChecksTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.folder = Path(temp.name)
        self.inputs = self.folder / "inputs.json"
        self.inputs.write_text(json.dumps(dict.fromkeys(
            ("dependencies", "data", "environment", "artifacts"), ["fixture"])))
        self.fixture = self.folder / "fixture"
        self.fixture.write_text("one")

    def run_cli(self, *args):
        with patch.object(sys, "argv", ["checks", str(self.folder), *args]), \
                patch.object(regression, "candidate", return_value=dict(commit="head", tree="tree")), \
                patch.object(regression, "git", return_value="base"), patch.object(regression, "changes", return_value=set()), \
                patch.object(checks.os, "getenv", return_value=""):
            checks.main()

    def test_actual_process_reuse_and_invalidation(self):
        args = ("vitest", "--inputs", str(self.inputs), "--base", "base", "--reuse", "--risk", "MEDIUM",
                "--", sys.executable, "-c", "print('RUN v5.0\\nTests  12 passed (12)\\nDuration  2s')")
        self.run_cli(*args)
        self.run_cli(*args)
        self.assertEqual(checks.summarize(self.folder)[1]["elapsed_ms"], 0)
        self.run_cli(*args)
        self.fixture.write_text("two")
        self.run_cli(*args)
        checks.latest(self.folder, "vitest").with_suffix(".log").write_text("FAIL")
        self.run_cli(*args)
        with patch.object(regression, "ui_risk", return_value=True):
            self.run_cli(*args)
        stats = json.loads((self.folder / "statistics.json").read_text())["vitest"]
        self.assertEqual((stats["reused"], stats["executed"]), (1, 5))

    def test_passed_case_names_are_not_failure_summaries(self):
        text = "RUN v5\n ✓ src/app.test.ts > failed preparation 1ms\nTests  1 passed (1)\nDuration  2s"
        self.assertEqual(checks.validate("unit", text), 1)
        with self.assertRaises(ValueError):
            checks.validate("unit", text + "\n1 skipped")
        with self.assertRaises(ValueError):
            checks.validate("browser", "not ok\nPASS")

    def test_no_execution_or_failed_summary(self):
        for kind, text in (("browser", "0 tests run\nPASS"), ("server_contract", "SKIP\nPASS"),
                           ("browser", "0 passed, 2 failures\nPASS"),
                           ("build", "> Task :build UP-TO-DATE\nBUILD SUCCESSFUL in 1s"),
                           ("catalog", "check\nPASS"), ("server_contract", "1 passed\n2 failures\nPASS"),
                           ("unit", "RUN v5\nTests  1 passed (1)\nDuration  1s\nSKIP")):
            with self.subTest(kind=kind, text=text), self.assertRaises(ValueError):
                checks.validate(kind, text)
        self.assertEqual(checks.validate("catalog", "3 passed\nPASS"), 3)
        self.assertEqual(checks.validate("build", "✓ 8 modules transformed.\n✓ built in 1s"), 1)

    def test_failure_overrides_pass(self):
        args = ("browser", "--", sys.executable, "-c")
        self.run_cli(*args, "print('1 passed\\nPASS')")
        with self.assertRaises(ValueError):
            self.run_cli(*args, "print('1 passed\\nPASS'); raise SystemExit(1)")
        with self.assertRaises(ValueError):
            checks.verify(checks.latest(self.folder, "browser"), "browser", "tree")
        for text in ("FAIL\nPASS", "PASS", "browser failed\nPASS", "SKIPPED\nPASS", "error: timeout\nPASS"):
            with self.assertRaises(ValueError):
                checks.validate("browser", text)

    def test_jar_reuse_never_skips_test(self):
        for hit in (True, False):
            command = checks.jar_command("packagedViteSampleUsesExistingDepartmentQueries", "admin", hit)
            self.assertFalse(any(option.startswith("-PnowJs") for option in command))
            self.assertLess(command.index(checks.ADMIN + ":bootJar"), command.index(checks.ADMIN + ":test"))
            self.assertEqual(command.count("--rerun"), 1 if hit else 2)
            self.assertIn("--rerun", command[command.index(checks.ADMIN + ":test"):])
        data = f"> Task {checks.ADMIN}:bootJar UP-TO-DATE\n> Task {checks.ADMIN}:test\nBUILD SUCCESSFUL in 2s"
        self.assertEqual(checks.validate("jar", data), 1)
        with self.assertRaises(ValueError):
            checks.validate("jar", data.replace(":test", ":test UP-TO-DATE"))

    def test_file_extension_uses_admin_jar_and_rejects_removed_app(self):
        method = "packagedViteSampleUsesExistingDepartmentQueries"
        self.assertEqual(checks.jar_command(method, "admin", False), checks.jar_command(method, "files", False))
        with self.assertRaises(ValueError):
            checks.jar_command(method, "app", False)

    def test_skipped_xml_is_not_a_success(self):
        with patch.object(checks, "ROOT", self.folder):
            results = self.folder / "solutions/admin/build/test-results/test"
            results.mkdir(parents=True)
            file = results / "TEST-NowJsViteJarTest.xml"
            file.write_text('<testsuite><testcase name="testCase(Path)"><skipped/></testcase></testsuite>')
            with self.assertRaises(ValueError):
                checks.jar_result(self.fixture, "testCase")
            file.write_text('<testsuite><testcase name="testCase(Path)"/></testsuite>')
            self.assertEqual(checks.jar_result(self.fixture, "testCase"), checks.digest(self.fixture))

    def test_jar_hash_change_forces_rebuild(self):
        jar = self.folder / "test.jar"
        jar.write_text("v1")
        args = ("jar", "--inputs", str(self.inputs), "--base", "base", "--reuse", "--risk", "HIGH",
                "--jar", str(jar), "--variant", "base")
        calls = []

        def gradle(command, **kwargs):
            calls.append(command.count("--rerun"))
            status = " UP-TO-DATE" if calls[-1] == 1 else ""
            kwargs["stdout"].write((f"> Task {checks.ADMIN}:bootJar{status}\n"
                                    f"> Task {checks.ADMIN}:test\nBUILD SUCCESSFUL in 1s").encode())
            return checks.subprocess.CompletedProcess(command, 0)

        with patch.object(checks.subprocess, "run", side_effect=gradle), \
                patch.object(checks, "jar_result", side_effect=lambda file, method: checks.digest(file)):
            self.run_cli(*args)
            self.run_cli(*args)
            jar.write_text("v2")
            self.run_cli(*args)
        self.assertEqual(calls, [2, 1, 2])
