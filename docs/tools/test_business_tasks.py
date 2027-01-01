"""업무 등록 범위와 모듈 경계 회귀 검사."""
import copy
import json
import subprocess
import unittest

from atlas import MODULES
from business_tasks import Catalog, Domain, Plan, ROOT, read


class BusinessTasksTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.catalog = Catalog(MODULES)

    def test_all_business_components_and_routes(self):
        self.catalog.check()
        for key, expected in [("HR 부서 이동", "hr"), ("역할 권한", "am"), ("파일 업로드", "flm"),
                              ("회사 선택", "corp"), ("클라이언트", "ct"), ("계정 잠금", "login"),
                              ("공통 코드", "share"), ("예약 발행", "cms"),
                              ("공통 결재", "approval"), ("별칭 결재", "hr")]:
            self.assertEqual(expected, self.catalog.lookup(key)[0].name)
        for row in json.loads(read(ROOT / "ui/runtime/src/data/screens.json")):
            domain, task = self.catalog.lookup(row["route"])
            self.assertIs(domain.lookup(row["title"]), task)

    def test_upload_points_to_declaration_only(self):
        domain, task = self.catalog.lookup("파일 검사")
        lines = list(domain.locations(task))
        self.assertIn("DefaultFlmFileService.java#", lines[0])
        self.assertNotIn(",", lines[0])
        self.assertIn("DefaultFileUploadService.java#", lines[1])

    def test_shared_label_requires_owner(self):
        with self.assertRaisesRegex(ValueError, "domain"):
            self.catalog.lookup("메뉴 권한")
        for owner in ("cms", "am"):
            domain, task = self.catalog.lookup("메뉴 권한", owner)
            plan = domain.plan([task], False)
            self.assertTrue(all(module in domain.modules for module, _ in plan.java))
            self.assertTrue(all(module.startswith(f"now-{owner}-") or module in domain.spec["consumers"]
                                for module, _ in plan.java))

    def test_foreign_component_is_never_a_consumer_or_owned_module(self):
        for field in ("modules", "consumers"):
            spec = copy.deepcopy(self.catalog.domains["cms"].spec)
            spec[field].append("now-hr-api")
            with self.assertRaisesRegex(ValueError, "now-hr-api"):
                Domain(spec, MODULES)

    def test_foreign_file(self):
        domain = self.catalog.domains["cms"]
        foreign = next((ROOT / MODULES["now-hr-api"] / "src/main").rglob("*.java"))
        task = dict(domain.tasks[0], files=[foreign.relative_to(ROOT).as_posix()])
        with self.assertRaisesRegex(ValueError, "경계"):
            list(domain.locations(task))


    def test_display_name_still_requires_the_selected_class(self):
        import tempfile
        from pathlib import Path
        from prove import verify
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "TEST-example.A.xml"
            xml = ('<testsuite name="권한" tests="1" skipped="0" failures="0" errors="0">'
                   '<testcase name="역할" classname="example.A"/></testsuite>')
            path.write_text(xml, encoding="utf8")
            with self.assertRaises(ValueError):
                verify(path, "example.A", set(), 0)
            self.assertEqual(1, verify(path, "example.A", set(), 0, "권한"))
            with self.assertRaises(ValueError):
                verify(path, "example.B", set(), 0, "권한")

    def test_batches_preserve_each_module(self):
        from business_tasks import batches, command
        plan = self.catalog.plan(False)
        parts = list(batches(plan, False))
        self.assertGreater(len(parts), 1)
        self.assertEqual(plan.java, {k: v for part in parts for k, v in part.java.items()})
        seen = set()
        for part in parts:
            modules = {m for m, _ in part.java}
            self.assertFalse(modules & seen)
            seen.update(modules)
            self.assertLess(len(subprocess.list2cmdline(command(part, False))), 7500)
