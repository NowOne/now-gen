"""로컬 검사 선택과 하위 명령 실패 전파를 확인한다."""
import os
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

import check_workflow as checks


class SelectionTest(unittest.TestCase):
    def test_report_and_quality_consumers(self):
        self.assertEqual(checks.select(["tools/verification/report_ui.py", "tools/verification/test_report_preview.py"]), ["reports"])
        self.assertEqual(checks.select(["tools/verification/quality/report_paths.py"]), ["quality", "reports"])
        self.assertEqual(checks.select(["tools/verification/quality/regression.py", "tools/verification/report_preview.py",
                                        "platform/AGENTS.md"]), ["instructions", "docs", "quality", "reports"])

    def test_runner_changes_use_targeted_tests(self):
        for path in ("tools/verification/test/project_test.py", "tools/verification/test/test_worktree.py", "project-test"):
            with self.subTest(path=path):
                self.assertEqual(checks.select([path]), ["runner"])
        self.assertIn("runner", checks.select(["tools/verification/worktree.py"]))
        self.assertIn("runner", checks.select(["tools/verification/test/new-tool.py"]))

    def test_module_mapping_runs_all_consumers(self):
        for path in ("gradle/modules.json", "settings.gradle"):
            self.assertEqual(checks.select([path]), ["runner", "contracts", "docs", "quality", "reports"])

    def test_docs_and_fallback(self):
        self.assertEqual(checks.select(["tools/verification/check-docs.py"]), ["contracts", "docs"])
        self.assertEqual(checks.select(["docs/manual/gradle.md"]), ["docs"])
        self.assertEqual(checks.select(["tools/verification/check_workflow.py"]), list(checks.CHECKS))
        self.assertEqual(checks.select(["tools/verification/unknown.py"]), list(checks.CHECKS))
        self.assertEqual(checks.select(["ui/runtime/src/app.ts"]), [])

    def test_data_contracts_route_without_wiki(self):
        for path in ("database/dbml/hr.dbml", "ui/catalog/a2ui-admin.catalog.json",
                     "ui/runtime/test/fixtures/a2ui/independent.page.json"):
            self.assertEqual(checks.select([path]), ["runner", "contracts", "docs", "quality"])
        self.assertEqual(checks.select(["tools/verification/test/conditions.json"]), ["runner"])
        self.assertEqual(checks.select(["tools/verification/contracts/cache.jsonl"]), ["contracts", "docs"])

    def test_empty_or_skipped_suite_is_not_success(self):
        for output in ("Ran 0 tests in 0.01s\n\nOK\n", "Ran 2 tests in 0.1s\n\nOK (skipped=1)\n"):
            with patch.object(checks.subprocess, "run", return_value=subprocess.CompletedProcess([], 0, "", output)), \
                    patch("sys.stdout"), patch("sys.stderr"):
                self.assertFalse(checks.run("reports"))


class RepositoryTest(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.env = {k: v for k, v in os.environ.items() if not k.startswith("GIT_")}
        self.env["PYTHONIOENCODING"] = "utf-8"
        self.git("init", "-q")
        scripts = self.root / "tools/verification"
        scripts.mkdir(parents=True)
        self.entry = scripts / "check_workflow.py"
        shutil.copyfile(checks.__file__, self.entry)
        shutil.copyfile(Path(checks.__file__).with_name("worktree.py"), scripts / "worktree.py")
        (scripts / "quality").mkdir()
        shutil.copyfile(Path(checks.__file__).parent / "quality/impact.py", scripts / "quality/impact.py")
        self.code = scripts / "report_sample.py"
        self.code.write_text("value = 1\n", encoding="utf-8")
        (scripts / "test_report_sample.py").write_text(
            "import unittest, report_sample\nclass ReportTest(unittest.TestCase):\n"
            "    def test_value(self): self.assertEqual(report_sample.value, 1)\n", encoding="utf-8")
        self.commit()
        self.base = self.git("rev-parse", "HEAD").strip()

    def git(self, *args):
        return subprocess.check_output(["git", *args], cwd=self.root, env=self.env, encoding="utf-8")

    def commit(self):
        self.git("add", ".")
        self.git("-c", "user.name=test", "-c", "user.email=test@example.invalid",
                 "commit", "-qm", "sample", "--no-gpg-sign")

    def cli(self, *args, status=0):
        result = subprocess.run([sys.executable, "-B", str(self.entry), "--base", self.base, *args],
                                cwd=self.root, env=self.env, capture_output=True, encoding="utf-8")
        self.assertEqual(result.returncode, status, result.stderr + result.stdout)
        return result.stdout

    def test_failing_report_is_run(self):
        self.code.write_text("value = 2\n", encoding="utf-8")
        self.assertIn("test_report*.py", self.cli("--list"))
        self.assertIn("AssertionError", self.cli(status=1))
        self.commit()
        self.assertIn("AssertionError", self.cli(status=1))

    def test_planned_is_a_read_only_union_with_actual_paths(self):
        self.code.write_text("value = 2\n", encoding="utf-8")
        selected = self.cli("--list", "--planned", "AGENTS.md", "--planned", "AGENTS.md")
        self.assertIn("[reports]", selected)
        self.assertEqual(selected.count("[instructions]"), 1)
        self.cli("--planned", "AGENTS.md", status=2)
        self.cli("--list", "--planned", "../other", status=2)

    def test_untracked_staged_deleted_and_moved(self):
        self.assertIn("NOT_APPLICABLE", self.cli("--list"))
        manual = self.root / "AGENTS.md"
        manual.write_text("test", encoding="utf-8")
        self.assertIn("[instructions]", self.cli("--list"))
        self.git("add", "AGENTS.md")
        self.assertIn("[instructions]", self.cli("--list"))
        self.git("mv", "tools/verification/report_sample.py", "archived.py")
        self.assertIn("[reports]", self.cli("--list"))
        self.git("mv", "archived.py", "tools/verification/report_sample.py")
        self.code.unlink()
        self.assertIn("[reports]", self.cli("--list"))

    def test_invalid_base_stops(self):
        self.base = "missing-ref"
        self.cli("--list", status=2)
