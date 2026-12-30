"""AM 측정에서 현재 명령으로 확인한 결과만 집계한다."""

import json
import os
import sys
import tempfile
import time
import unittest
from unittest.mock import patch
from pathlib import Path

import collect_am
import metrics


class CollectionTests(unittest.TestCase):
    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.enterContext(patch.dict(collect_am.MODULES, {"am": "am", "admin": "admin"}))
        self.modules = {":am": ["AmTest"], ":admin": ["AdminTest"]}
        self.start = time.time_ns()

    def xml(self, module="am", name="AmTest", outcome=""):
        folder = self.root / module / "build/test-results/test"
        folder.mkdir(parents=True, exist_ok=True)
        file = folder / f"TEST-{name}.xml"
        file.write_text(
            f'<testsuite name="{name}" tests="1" failures="{int("failure" in outcome)}" '
            f'errors="{int("error" in outcome)}" skipped="{int("skipped" in outcome)}">'
            f'<testcase classname="{name}" name="example()">{outcome}</testcase></testsuite>'
        )
        return file

    def collect(self, code=0):
        return collect_am.collect(self.root, self.modules, code, self.start, time.time_ns(),
                                  {"commit": "a" * 40, "tree": "clean", "run_id": "one"},
                                  {"os": "mac", "jdk": "25", "gradle": "9.1.0"})

    def test_missing_admin_xml_holds_manual_check(self):
        self.xml()
        run, details = self.collect()
        self.assertEqual(metrics.summarize(run)["verdict"], "HOLD")
        self.assertEqual(metrics.summarize(run)["executed"], 1)
        self.assertEqual(details["AdminTest"]["issue"], "MISSING")

    def test_zero_exit_does_not_hide_failure_or_disabled_case(self):
        self.xml(outcome='<failure type="java.lang.AssertionError">secret</failure>')
        self.xml("admin", "AdminTest", "<skipped/>")
        run, details = self.collect()
        result = metrics.summarize(run)
        self.assertEqual(result["verdict"], "FAIL")
        self.assertEqual(result["counts"], dict(total=2, passed=0, failed=1, errors=0, skipped=1))
        self.assertEqual(details["AmTest"]["cases"], [
            {"name": "example()", "status": "failed", "type": "java.lang.AssertionError"}])
        self.assertNotIn("secret", json.dumps(details))
        self.assertFalse(result["complete"])

    def test_stale_and_empty_are_distinct_even_on_command_failure(self):
        file = self.xml()
        os.utime(file, (1, 1))
        self.xml("admin", "AdminTest").write_text(
            '<testsuite name="AdminTest" tests="0" failures="0" errors="0" skipped="0"/>')
        run, details = self.collect(1)
        result = metrics.summarize(run)
        self.assertEqual(details["AmTest"]["issue"], "STALE")
        self.assertEqual(result["verdict"], "FAIL")
        self.assertIsNone(result["pass_rate"])
        self.assertIn("EMPTY", result["reasons"]["AdminTest"])
        self.assertIn("EXIT_CODE", result["reasons"]["AmTest"])

    def test_invalid_suite_cannot_mask_another_valid_error(self):
        self.xml("admin", "AdminTest", '<error type="Timeout"/>')
        for bad in ('<broken>', '<testsuite/>', '<!DOCTYPE foo><testsuite/>',
                    '<testsuite name="AmTest" tests="1" failures="0" errors="0" skipped="0"/>',
                    self.xml().read_text().replace('classname="AmTest"', 'classname="Other"'),
                    self.xml().read_text().replace('name="AmTest"', 'name="Other"', 1),
                    self.xml().read_text().replace(
                        "</testsuite>", '<testcase classname="AmTest" name="example()"/></testsuite>'
                    ).replace('tests="1"', 'tests="2"')):
            with self.subTest(xml=bad):
                self.xml().write_text(bad)
                run, details = self.collect(1)
                result = metrics.summarize(run)
                self.assertEqual(result["verdict"], "FAIL")
                self.assertEqual(result["executed"], 1)
                self.assertFalse(result["complete"])
                self.assertEqual(details["AmTest"]["issue"], "INVALID")
                self.assertEqual(details["AdminTest"]["cases"][0]["type"], "Timeout")

    def test_previous_files_are_preserved_and_unexpected_files_rejected(self):
        old = self.xml()
        previous = collect_am.isolate(self.root, self.modules, self.root / "previous")
        self.assertEqual(len(previous), 1)
        self.assertFalse(old.exists())
        self.assertTrue((self.root / "previous" / "am" / old.name).exists())
        self.xml()
        self.xml("admin", "AdminTest")
        self.xml(name="OtherTest")
        with self.assertRaisesRegex(ValueError, "예상 밖"):
            self.collect()

    def test_declarations_ignore_text_and_count_disabled_separately(self):
        text = '''
        // @Test
        @TestConfiguration
        class Demo {
            String s = "@Test";
            String t = """
                @Test
                """;
            /* @Test */
            @Test void normal() {}
            @Test @org.junit.jupiter.api.Disabled("reason") void disabled() {}
            @ParameterizedTest void parameter(String x) {}
        }
        '''
        self.assertEqual(collect_am.declarations(text),
                         {"Test": 2, "Disabled": 1, "ParameterizedTest": 1})

    def test_inventory_includes_zero_modules_and_two_disjoint_scopes(self):
        declarations, scopes = collect_am.inventory()
        self.assertEqual(len(declarations), 5)
        self.assertEqual(declarations[":now-am-starter"], {})
        self.assertEqual([len(names) for names in scopes["A"].values()], [7, 1])
        self.assertIn("com.nowone.am.inter.impl.GqlAmAccessCheckerTest", scopes["A"][":now-am-application"])
        self.assertEqual([len(names) for names in scopes["B"].values()], [15])
        module = ":now-am-application"
        self.assertFalse(set(scopes["A"][module]) & set(scopes["B"][module]))

    def test_measurement_keeps_current_evidence_and_real_process_status(self):
        output = self.root / "out"
        self.xml()
        self.xml("admin", "AdminTest")
        run = collect_am.measure(self.root, self.modules, [sys.executable, "-c", "raise SystemExit(1)"], output,
                                 {"commit": "a" * 40, "tree": "clean"},
                                 {"os": "mac", "jdk": "25", "gradle": "9.1.0"})
        self.assertEqual(metrics.summarize(run)["verdict"], "FAIL")
        self.assertEqual(metrics.summarize(run)["executed"], 0)
        self.assertTrue(all(check["exit_code"] == 1 for check in run["checks"]))

    def test_baseline_comparison_requires_same_candidate_and_new_run(self):
        self.xml()
        self.xml("admin", "AdminTest")
        run, _ = self.collect()
        self.assertEqual(metrics.summarize(run)["verdict"], "PASS")
        self.assertEqual(collect_am.compare(run, run)["comparison"], "HOLD")
        other = dict(run, run_id="two", commit="b" * 40)
        other["checks"] = [dict(c, evidence=dict(c["evidence"], commit="b" * 40, run_id="two"))
                           for c in run["checks"]]
        self.assertEqual(collect_am.compare(run, other)["comparison"], "HOLD")

    def test_commands_are_limited_to_approved_tasks_and_filters(self):
        _, scopes = collect_am.inventory()
        for scope, modules in scopes.items():
            cmd = collect_am.command_for(modules)
            self.assertEqual(cmd[:4], ["./gradlew", "--offline", "--console=plain", "--continue"])
            self.assertEqual(cmd[-2:], ["-x", ":now-cm-webui:minifyJS"])
            self.assertEqual(cmd.count("--rerun"), len(modules))
            self.assertEqual([cmd[i + 1] for i, arg in enumerate(cmd) if arg == "--tests"],
                             [name for tests in modules.values() for name in tests])
            self.assertNotIn("generateSources", " ".join(cmd))
            self.assertNotIn("now-cm-gen", " ".join(cmd))
            self.assertEqual([item for item in cmd if item.endswith(":test")],
                             [module + ":test" for module in modules])

    def test_preflight_rejects_extra_tests_source_generation_or_missing_task(self):
        modules = {":am": ["AmTest"], ":admin": ["AdminTest"]}
        tasks = ":am:test SKIPPED\n:admin:test SKIPPED\n"
        collect_am.check_tasks(tasks, modules)
        for invalid in ("", tasks + ":unrelated:test SKIPPED", tasks + ":gen:generateSources SKIPPED",
                        tasks + ":now-quality:compileJava SKIPPED",
                        tasks + ":now-cm-webui:minifyJS SKIPPED"):
            with self.assertRaises(ValueError):
                collect_am.check_tasks(invalid, modules)

    def test_environment_excludes_paths_and_rejects_other_jdk(self):
        version = ("Gradle 9.1.0\nLauncher JVM:  25.0.2 (Homebrew 25.0.2)\n"
                   "Daemon JVM:    /private/secret (no JDK specified, using current Java home)\n"
                   "OS: Mac OS X 27.2.1 aarch64\n")
        self.assertEqual(collect_am.environment(version)["jdk"], "25.0.2-Homebrew-25.0.2")
        self.assertNotIn("secret", str(collect_am.environment(version)))
        for wrong in (version.replace("25.0.2", "17.0.1"), version.replace("9.1.0", "8.1.0"),
                      version.replace("using current Java home", "different Java home")):
            with self.assertRaises(ValueError):
                collect_am.environment(wrong)

    def test_candidate_must_be_clean_including_untracked_files(self):
        import subprocess
        def git(*args):
            subprocess.run(["git", *args], cwd=self.root, check=True, capture_output=True)

        git("init")
        git("-c", "user.email=test@example.invalid", "-c", "user.name=test",
            "commit", "--allow-empty", "-m", "sample")
        self.assertEqual(len(collect_am.candidate(self.root)["tree"]), 40)
        (self.root / "extra").touch()
        with self.assertRaises(ValueError):
            collect_am.candidate(self.root)

    def test_two_rounds_save_separate_evidence_and_report_skipped_comparison(self):
        def invoke(scope, modules, output):
            self.xml()
            self.xml("admin", "AdminTest", "<skipped/>" if scope == "B" else "")
            run, _ = self.collect()
            run["run_id"] = str(time.time_ns())
            for check in run["checks"]:
                check["evidence"]["run_id"] = run["run_id"]
            return run

        out = self.root / "out"
        out.mkdir()
        result = collect_am.repeat({"A": self.modules, "B": self.modules}, out, invoke)
        self.assertEqual(result["A"]["comparison"], "READY")
        self.assertEqual(result["B"]["comparison"], "HOLD")
        self.assertEqual(len(list(out.glob("*.json"))), 4)

    def test_clean_run_keeps_tree_hash_in_manifest_only(self):
        fixed = {"commit": "a" * 40, "tree": "b" * 40}
        run = collect_am.measure(self.root, self.modules, [sys.executable, "-c", "raise SystemExit(1)"], self.root / "out",
                                 fixed, {"os": "mac", "jdk": "25", "gradle": "9.1.0"})
        self.assertEqual(run["tree"], "clean")
        self.assertEqual(fixed["tree"], "b" * 40)

    def test_unexpected_xml_aborts_after_saving_valid_failure(self):
        failure = self.xml(outcome='<failure type="AssertionError"/>')
        other = self.xml(name="OtherTest")
        output = self.root / "out"
        command = [sys.executable, "-c",
                   "from pathlib import Path; " +
                   "; ".join(f"Path({str(f)!r}).write_bytes({f.read_bytes()!r})"
                             for f in (failure, other)) + "; raise SystemExit(1)"]
        with self.assertRaisesRegex(ValueError, "예상 밖"):
            collect_am.measure(self.root, self.modules, command, output,
                               {"commit": "a"*40, "tree": "clean"},
                               {"os": "mac", "jdk": "25", "gradle": "9.1.0"})
        saved = list(output.glob("*/AmTest.json"))
        self.assertEqual(len(saved), 1)
        self.assertEqual(json.loads(saved[0].read_text())["cases"][0]["status"], "failed")
        self.assertTrue((saved[0].parent / "unexpected.json").is_file())

    def test_gradle_suite_display_name_must_match_the_class_source(self):
        source = self.root / "am/src/test/java/AmTest.java"
        source.parent.mkdir(parents=True)
        source.write_text('@DisplayName("권한 산정")\nclass AmTest {}', encoding="utf-8")
        file = self.xml()
        xml = file.read_text().replace('name="AmTest"', 'name="권한 산정"', 1)
        file.write_text(xml, encoding="utf-8")
        self.xml("admin", "AdminTest")
        self.assertEqual(metrics.summarize(self.collect()[0])["executed"], 2)
        file.write_text(xml.replace("권한 산정", "다른 클래스"), encoding="utf-8")
        self.assertEqual(self.collect()[1]["AmTest"]["issue"], "INVALID")
        file.write_text(xml.replace('classname="AmTest"', 'classname="Other"'), encoding="utf-8")
        self.assertEqual(self.collect()[1]["AmTest"]["issue"], "INVALID")
