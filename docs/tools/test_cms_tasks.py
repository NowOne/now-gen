"""공통 업무 검색, 실행 범위와 CMS 등록 누락을 검사한다."""
import copy
import json
from pathlib import Path
import subprocess
import sys
import unittest
from unittest.mock import patch

from business_tasks import Catalog, Domain, command, run, ROOT
from atlas import MODULES


class TaskTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.catalog = Catalog(MODULES)
        cls.cms = cls.catalog.domains["cms"]

    def test_lookup(self):
        for key in ("예약 발행", "CMS 예약발행", "발행 예약", "예약시각"):
            domain, task = self.catalog.lookup(key)
            self.assertIs(domain, self.cms)
            self.assertEqual("예약 발행", task["name"])
        for key in ("CmsContent", "미등록 업무"):
            self.assertIsNone(self.catalog.lookup(key))

    def test_deadline_checks(self):
        task = self.cms.lookup("예약 발행")
        lines = list(self.cms.locations(task))
        self.assertIn("CmsPublicationPolicy.java#", lines[0])
        self.assertTrue(lines[0].endswith("  due"))
        self.assertIn("CmsContentPubEventJPARepository.java#", lines[1])
        self.assertTrue(lines[1].endswith("  findDueCandidates"))
        args = command(self.cms.plan([task], False), False)
        self.assertEqual(8, args.count("--tests"))
        self.assertIn("com.nowone.cms.service.worker.CmsSchedulerTest", args)
        self.assertEqual(3, args.count("--rerun"))
        self.assertIn("--parallel", args)
        self.assertNotIn("--offline", args)
        quick = command(self.cms.plan([task], True), True)
        self.assertIn("--offline", quick)
        self.assertIn(":now-cms-persistence-jpa:test", quick)

    def test_every_topic(self):
        self.cms.check()
        for task in self.cms.tasks:
            with self.subTest(task=task["name"]):
                self.assertTrue(list(self.cms.locations(task)))
                quick = self.cms.plan([task], True)
                full = self.cms.plan([task], False)
                self.assertTrue(set(quick.java) < set(full.java))
                self.assertTrue(quick.java)
                self.assertEqual(full, self.cms.plan([task, task], False))

    def test_screen_coverage(self):
        screens = json.loads((ROOT / "ui/runtime/src/data/screens.json").read_text("utf8"))
        for row in screens:
            if row["route"].startswith("cms-"):
                self.assertIsNotNone(self.cms.lookup(row["route"]), row["route"])

    def test_missing_method_and_unmapped_test(self):
        task = dict(self.cms.tasks[0], locations=["CmsPublicationPolicy.noSuchMethod"])
        with self.assertRaises(ValueError):
            list(self.cms.locations(task))
        with patch.dict(self.cms.tests, {"UnmappedTest": [("now-cms-api", Path("UnmappedTest.java"))]}):
            with self.assertRaisesRegex(ValueError, "UnmappedTest"):
                self.cms.check()

    def test_multiple_domains(self):
        spec = copy.deepcopy(self.cms.spec)
        spec["domain"] = "other"
        spec["modules"] = ["now-content"]
        spec["consumers"] = []
        other = Domain(spec, MODULES)
        with patch.dict(self.catalog.domains, {"other": other}):
            with self.assertRaisesRegex(ValueError, "domain"):
                self.catalog.lookup("게시판 관리")
            self.assertIs(other, self.catalog.lookup("게시판 관리", "other")[0])
            self.assertIs(self.cms, self.catalog.lookup("cms 게시판 관리")[0])

    def test_conflicting_alias(self):
        spec = copy.deepcopy(self.cms.spec)
        spec["tasks"][1]["aliases"].append(spec["tasks"][0]["name"])
        with self.assertRaises(ValueError):
            Domain(spec, MODULES)

    def test_read_only_by_default(self):
        result = subprocess.run(
            [sys.executable, "-B", "-X", "utf8", str(ROOT / "docs/tools/atlas.py"), "직원 댓글"],
            capture_output=True, encoding="utf8", check=True)
        self.assertIn("DefaultCmsStaffComments.java", result.stdout)
        self.assertNotIn("> Task", result.stdout)

    @patch("business_tasks.subprocess.run")
    def test_exit_and_missing_result(self, execute):
        plan = self.cms.plan([self.cms.lookup("예약 발행")], True)
        execute.return_value = subprocess.CompletedProcess([], 1)
        self.assertEqual(1, run(plan, False))
        execute.return_value = subprocess.CompletedProcess([], 0)
        with self.assertRaises(ValueError):
            run(plan, False)

    def test_read_only_screen_and_class(self):
        for key, expected in [("cms-content", "ui.md cms-content"), ("CmsContent", "cms.md CmsContent")]:
            result = subprocess.run(
                [sys.executable, "-B", "-X", "utf8", str(ROOT / "docs/tools/atlas.py"), key],
                capture_output=True, encoding="utf8", check=True)
            self.assertIn(expected, result.stdout)

    def test_unregistered_screen(self):
        spec = copy.deepcopy(self.cms.spec)
        spec["tasks"][0]["aliases"].append("cms-missing")
        with self.assertRaisesRegex(ValueError, "cms-missing"):
            Domain(spec, MODULES).check()

    @patch("builtins.print")
    @patch("business_tasks.subprocess.run")
    def test_node_skips(self, execute, _print):
        from business_tasks import run_node
        for totals in ("# tests 0\n# pass 0\n", "# tests 2\n# pass 1\n# skipped 1\n"):
            execute.return_value = subprocess.CompletedProcess([], 0, totals)
            with self.assertRaises(ValueError):
                run_node(["demo.test.mjs"])

    def test_new_domain_registration(self):
        import tempfile
        with tempfile.TemporaryDirectory() as temp, patch("business_tasks.REGISTRY", Path(temp)):
            spec = {
                "domain": "library",
                "modules": ["now-content"],
                "groups": {"자료실": {"tests": ["ContentApplicationTest"]}},
                "tasks": [{"name": "자료실 생성", "req": "REQ-040.16",
                           "locations": ["DefaultSpaceService.create"], "group": "자료실",
                           "quick": ["ContentApplicationTest"]}],
            }
            (Path(temp) / "library.json").write_text(json.dumps(spec), encoding="utf8")
            catalog = Catalog({"now-content": MODULES["now-content"]})
            catalog.check()
            domain, task = catalog.lookup("자료실 생성")
            args = command(domain.plan([task], False), True)
            self.assertIn(":now-content:test", args)
            self.assertFalse(any("now-cms" in a for a in args))


if __name__ == "__main__":
    unittest.main()
