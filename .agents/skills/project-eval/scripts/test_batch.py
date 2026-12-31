"""실제 저장소를 바꾸지 않고 일괄 평가 대상과 산출물을 검증한다."""
import json
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest


class BatchTest(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.modules = self.root / "gradle/modules.json"
        self.modules.parent.mkdir()
        self.registry = {"now-cm-cmm": "platform/core/base", "now-cm-api": "platform/data/api",
                         "now-cms-graphql": "components/content/graphql"}
        self.modules.write_text(json.dumps(self.registry), encoding="utf-8")
        for path in (*self.registry.values(), "platform/unused"):
            (self.root / path).mkdir(parents=True)
            (self.root / path / "build.gradle").touch()

    def run_batch(self, *args, ok=True):
        result = subprocess.run([sys.executable, "-B", str(Path(__file__).with_name("batch.py").resolve()), *args],
                                cwd=self.root, capture_output=True, encoding="utf-8")
        if ok:
            self.assertEqual(result.returncode, 0, result.stderr)
            return json.loads(result.stdout)
        self.assertNotEqual(result.returncode, 0)
        return result.stderr

    def test_only_registered_descendants_get_reports(self):
        plan = self.run_batch("platform")
        self.assertEqual(set(plan["projects"]), {":now-cm-cmm", ":now-cm-api"})
        self.assertEqual(plan["summary"], f"aiworks/agents/evaluation/reports/projects/platform/_all/{plan['run']}.md")
        self.assertFalse((self.root / "aiworks").exists())

    def test_existing_child_or_summary_advances_the_whole_run(self):
        plan = self.run_batch("platform")
        first = self.root / plan["projects"][":now-cm-cmm"]
        first.parent.mkdir(parents=True)
        first.write_text("기존 보고서", encoding="utf-8")
        second = self.run_batch("platform")
        self.assertEqual(second["run"], plan["run"] + "-02")
        summary = self.root / second["summary"]
        summary.parent.mkdir()
        summary.touch()
        third = self.run_batch("platform")
        self.assertTrue(all(p.endswith("-03.md") for p in third["projects"].values()))
        self.assertEqual(first.read_text(encoding="utf-8"), "기존 보고서")

    def test_invalid_parent_leaf_and_malformed_registration_cannot_expand_scope(self):
        for path in ("..", "platform/core/base", "now-missing", "."):
            self.run_batch(path, ok=False)
        self.modules.write_text('{"x":"../outside"}', encoding="utf-8")
        self.assertIn("경로", self.run_batch("platform", ok=False))
        self.modules.write_text('{"a":"platform/core/base","b":"platform/core/base"}', encoding="utf-8")
        self.assertIn("중복", self.run_batch("platform", ok=False))

    def test_check_requires_each_report_and_its_own_link(self):
        plan = self.run_batch("platform")
        summary = self.root / plan["summary"]
        summary.parent.mkdir(parents=True)
        links = []
        for key, name in plan["projects"].items():
            report = self.root / name
            report.parent.mkdir(parents=True)
            report.write_text("평가 결과", encoding="utf-8")
            links.append(f"| {key} | [보고서](../{report.relative_to(summary.parent.parent).as_posix()}) |")
        check = ("platform", "--check", plan["run"])
        header = "| Gradle 경로 | 보고서 |\n| :--- | --- |\n"
        summary.write_text(header + "\n".join(links), encoding="utf-8")
        self.assertEqual(self.run_batch(*check), plan)
        summary.write_text("\n".join(links + [links[0]]), encoding="utf-8")
        self.assertIn("중복", self.run_batch(*check, ok=False))
        summary.write_text("\n".join(links + ["| :now-cms-graphql | |"]), encoding="utf-8")
        self.assertIn("대상 밖", self.run_batch(*check, ok=False))
        summary.write_text("\n".join(links).replace("../core/base/", "../other/"), encoding="utf-8")
        self.assertIn("링크", self.run_batch(*check, ok=False))
        summary.write_text("\n".join(links[:-1]), encoding="utf-8")
        self.assertIn(key, self.run_batch(*check, ok=False))
        summary.write_text("\n".join(links), encoding="utf-8")
        report.write_text("  ", encoding="utf-8")
        self.assertIn(key, self.run_batch(*check, ok=False))

    def test_source_directory_cannot_escape_via_symlink(self):
        (self.root / "platform/link").symlink_to(self.root.parent, target_is_directory=True)
        self.modules.write_text(json.dumps({"link":"platform/link"}), encoding="utf-8")
        self.assertIn("심볼릭 링크", self.run_batch("platform", ok=False))
