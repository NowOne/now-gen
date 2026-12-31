"""공통 명령이 누락되거나 오래된 결과를 성공으로 간주하지 않는지 확인한다."""
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest

ROOT = Path(__file__).resolve().parents[3]


class CommandTests(unittest.TestCase):
    def run_plan(self, *args):
        return subprocess.run([sys.executable, "-B", "project-test", *args, "--plan"],
                              cwd=ROOT, capture_output=True, encoding="utf-8", env=dict(os.environ, PYTHONIOENCODING="utf-8"))

    def test_api_selects_only_graphql(self):
        run = self.run_plan("api", "hr")
        self.assertEqual(0, run.returncode, run.stderr)
        self.assertIn("HrUserQueryGqlControllerTest", run.stdout)
        self.assertNotIn("HrGroupOrderIntegrationTest", run.stdout)

    def test_invalid_domain_is_blocked(self):
        run = self.run_plan("domain", "../login")
        self.assertNotEqual(0, run.returncode)
        self.assertIn("지원", run.stderr)

    def test_company_requirements_include_real_browser(self):
        for req in ("REQ-007", "REQ-014", "REQ-015"):
            run = self.run_plan("req", req)
            self.assertEqual(0, run.returncode, run.stderr)
            plan = json.loads(run.stdout)
            self.assertEqual([], plan["unmapped"])
            self.assertEqual(1, plan["steps"].count({"browser": "tenant"}))

    def test_performance_requirement_uses_server_measurement(self):
        run = self.run_plan("req", "REQ-179.2")
        self.assertEqual(0, run.returncode, run.stderr)
        steps = json.loads(run.stdout)["steps"]
        self.assertIn({"check": "hr-load"}, steps)
        self.assertFalse(any("browser" in step for step in steps))
        self.assertNotEqual(0, self.run_plan("perf").returncode)

    def test_requirement_gaps_are_visible(self):
        run = self.run_plan("req", "REQ-094")
        self.assertEqual(0, run.returncode, run.stderr)
        plan = json.loads(run.stdout)
        self.assertIn("ClientResolutionTest", plan["related_tests"]["REQ-094.5"])
        from project_test import requirements
        conditions, links = requirements()
        gaps = sorted(set(conditions) - set(links))
        self.assertEqual(gaps, json.loads(self.run_plan("coverage").stdout)["unmapped"])
        self.assertIn("REQ-094.2", plan["linked"])
        self.assertNotEqual(0, self.run_plan("req", "REQ-094.9").returncode)

    def test_conditions_survive_without_wiki(self):
        from project_test import requirements
        conditions, links = requirements()
        self.assertEqual(conditions, json.loads((ROOT / "tools/verification/test/conditions.json").read_text(encoding="utf-8")))
        self.assertEqual(set(links), set(conditions))
        self.assertIn("REQ-094.5", conditions)

    def test_generator_is_opt_in_and_missing_links_do_not_pass(self):
        from unittest.mock import patch
        import argparse
        import project_test
        result = subprocess.run([sys.executable, "-B", "project-test", "req", "REQ-037"], cwd=ROOT,
                                capture_output=True, encoding="utf-8")
        self.assertEqual(2, result.returncode)
        self.assertIn("--generator-tests", result.stderr)
        args = argparse.Namespace(action="req", name="REQ-094", update_baseline=False)
        with patch.object(project_test, "requirements", return_value=(["REQ-094.5"], {})):
            self.assertEqual(["REQ-094.5"], project_test.plan(args)["unmapped"])

    def test_skipped_missing_and_failed(self):
        from project_test import verdict
        self.assertEqual("MISSING", verdict(0, {}, []))
        self.assertEqual("MISSING", verdict(0, {"a":"PASS"}, ["b"]))
        self.assertEqual("SKIPPED", verdict(0, {"a":"SKIP"}, []))
        self.assertEqual("FAIL", verdict(1, {"a":"FAIL"}, []))
        self.assertEqual("ERROR", verdict(1, {"a":"PASS"}, []))
        self.assertEqual("PASS", verdict(0, {"a":"PASS"}, []))

    def test_impact_includes_shared_and_new_paths(self):
        from project_test import impact
        self.assertIn("now-hr", impact(["components/organization/new/Test.java"]))
        self.assertIn("now-am", impact(["platform/new.java"]))
        self.assertIn("now-cms", impact(["tools/verification/test/browser.cjs"]))
        self.assertEqual([], impact(["docs/guide/README.md"]))
        self.assertIn("now-login", impact(["tools/ai/new.java"]))
        self.assertEqual(["now-hr"], impact(["database/dbml/hr.dbml"]))
        self.assertIn("now-mvc-server", impact(["ui/runtime/test/fixtures/a2ui/workspace.page.json"]))

    def test_no_raw_console_or_failed_values_in_evidence(self):
        from project_test import write_report
        with tempfile.TemporaryDirectory() as folder:
            out = Path(folder)
            write_report(out, {"status":"FAIL", "passed":0, "failed":1, "skipped":0,
                         "target":"quick","missing":[], "unmapped":[], "linked":[],
                         "cases":{"sample.Test/user(SECRET)":"FAIL"}})
            for f in ("summary.json", "result.md"):
                self.assertNotIn("SECRET", (out/f).read_text(encoding="utf-8"))

    def test_missing_visual_baseline_is_not_a_comparison(self):
        from unittest.mock import patch
        import project_test
        with tempfile.TemporaryDirectory() as folder, patch.object(project_test, "ROOT", Path(folder)):
            code, cases, missing, _ = project_test.execute({"browser":"visual"}, Path(folder),
                                                      type("Options", (), {"offline":True, "update_baseline":False}))
            self.assertEqual("MISSING", project_test.verdict(code, cases, missing))
            self.assertEqual(["hr-1280.png", "hr-390.png"], missing)

    def test_admin_screen_evidence_requires_complete_coverage_and_reopened_session(self):
        from unittest.mock import patch
        import project_test
        with tempfile.TemporaryDirectory() as folder, patch.object(project_test, "ROOT", Path(folder)):
            out = Path(folder)
            build = out / "solutions/admin/build"
            build.mkdir(parents=True)
            log = build / "a2ui-browser.log"
            reopened = build / "a2ui-reopened.log"
            passed = 'PASS hr-user 2 open,Grid_HrUser/refresh EMPTY []\n'
            summary = 'COVERAGE {"screens":1,"failed":0,"empty":0,"counts":{"open":1}}\n'
            reopened.write_text("PASS 로그인\nPASS 권한 회수\n")
            for partial in (passed, summary, passed + summary.replace('"failed":0', '"failed":1')):
                log.write_text(partial)
                self.assertTrue(project_test.browser_evidence(out, "a2ui", 0))
            log.write_text(passed + summary)
            reopened.write_text("PASS 로그인\n")
            self.assertTrue(project_test.browser_evidence(out, "a2ui", 0))
            reopened.write_text("PASS 로그인\nPASS 권한 회수\n")
            self.assertEqual([], project_test.browser_evidence(out, "a2ui", 0))

    def test_browser_needs_completed_trace(self):
        from project_test import browser_evidence
        with tempfile.TemporaryDirectory() as folder:
            out = Path(folder)
            self.assertTrue(browser_evidence(out, "hr", 0))
            (out/"hr").mkdir()
            trace = out/"hr"/"trace.json"
            trace.write_text('[{"step":"login"}]')
            self.assertTrue(browser_evidence(out, "hr", 0))
            trace.write_text('[{"step":"done"}]')
            self.assertEqual([], browser_evidence(out, "hr", 0))

    def test_stale_xml_and_raw_error_are_excluded(self):
        from unittest.mock import patch
        import project_test
        with tempfile.TemporaryDirectory() as folder, patch.object(project_test, "ROOT", Path(folder)):
            out = Path(folder)
            results = out/"solutions/admin/build/test-results/test"
            results.mkdir(parents=True)
            xml = results/"TEST-login.xml"
            xml.write_text('<testsuite><testcase classname="LoginTest" name="login(SECRET)">'
                           '<failure message="SECRET">java.lang.IllegalStateException: SECRET\n'
                           ' at com.nowone.LoginTest.login(LoginTest.java:52)</failure>'
                           '</testcase><system-out>SECRET</system-out></testsuite>')
            project_test.server_evidence(out, [project_test.ADMIN], "test", xml.stat().st_mtime_ns + 1)
            self.assertEqual("", (out/"server.log").read_text(encoding="utf-8"))
            project_test.server_evidence(out, [project_test.ADMIN], "test", 0)
            report = (out/"server.log").read_text(encoding="utf-8")
            self.assertIn("IllegalStateException", report)
            self.assertIn("LoginTest.java:52", report)
            self.assertNotIn("SECRET", report)

    def test_selection_matches_full_for_test_runner_changes(self):
        from unittest.mock import patch
        import argparse
        import project_test
        args = argparse.Namespace(action="changed",name=None,update_baseline=False,base="HEAD")
        args.action = "full"
        expected = project_test.plan(args)["steps"]
        args.action = "changed"
        for path in ("project-test", "tools/verification/worktree.py", "ui/runtime/src/Panel.tsx", "gradle/modules.json"):
            with self.subTest(path=path), patch.object(project_test, "changed", return_value=[path]):
                self.assertEqual(expected, project_test.plan(args)["steps"])

    def test_single_word_display_name_is_private_in_all_artifacts(self):
        from unittest.mock import patch
        import project_test
        with tempfile.TemporaryDirectory() as folder, patch.object(project_test, "ROOT", Path(folder)):
            out = Path(folder)
            results = out/"solutions/admin/build/test-results/test"
            results.mkdir(parents=True)
            token = "SampleInputToken123"
            (results/"TEST-login.xml").write_text(
                f'<testsuite><testcase classname="LoginTest" name="{token}">'
                '<failure>java.lang.AssertionError</failure></testcase></testsuite>')
            project_test.server_evidence(out, [project_test.ADMIN], "test", 0)
            project_test.write_report(out, {"status":"FAIL", "passed":1, "failed":1, "skipped":0,
                           "target":"fixtures", "missing":[], "unmapped":[], "linked":[],
                           "cases":{"LoginTest/"+token:"FAIL", "LoginTest/checkLogin()":"PASS"}})
            for name in ("summary.json", "result.md", "server.log"):
                with self.subTest(name=name):
                    self.assertNotIn(token, (out/name).read_text(encoding="utf-8"))
            self.assertIn("LoginTest/checkLogin", (out/"summary.json").read_text(encoding="utf-8"))
