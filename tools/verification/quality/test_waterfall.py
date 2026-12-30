"""Hyper-Waterfall이 실제 검사와 비교용 회귀를 구별하는지 확인한다."""
import json
import os
import tempfile
import unittest
from contextlib import redirect_stderr, redirect_stdout
from io import StringIO
from pathlib import Path
from unittest.mock import patch

import gate
import metrics
import waterfall as wf


def run(cases=None):
    cases = cases or {"A/test": "PASS", "B/known": "FAIL", "B/inactive": "SKIP"}
    failed = [k for k, v in cases.items() if v == "FAIL"]
    return dict(cases=cases, modules={k: gate.GATE[-1] for k in cases},
                failures={k: "cause" for k in failed}, status="FAIL" if failed else "PASS",
                failed_tasks=[gate.GATE[-1] + ":qualitySample"] if failed else [],
                exit_code=int(bool(failed)), started="2026-12-15T01:00:00+00:00", elapsed_ms=5)


class WaterfallTest(unittest.TestCase):
    def test_low_scope_and_consumer_impact(self):
        args = ["wf", "scope", "--base", "HEAD", "--risk", "LOW", "--planned", "docs/a.md", "--impact"]
        for actual, expected in ((set(), []), ({"components/organization/src/X.java"}, ["now-hr"])):
            with self.subTest(actual=actual), patch.object(wf, "git", return_value="a"*40), \
                    patch.object(wf, "changes", return_value=actual.copy()), patch("sys.argv", args), \
                    patch.object(wf, "measure") as build, redirect_stdout(StringIO()) as out:
                self.assertEqual(wf.main(), 0)
                result = json.loads(out.getvalue())
                self.assertEqual(result["domains"], expected)
                self.assertEqual(result["unplanned"], sorted(actual))
                build.assert_not_called()

    def test_low_cannot_execute_domain_checks(self):
        for phase in ("baseline", "stage", "final", "report"):
            with self.subTest(phase=phase), patch("sys.argv", ["wf", phase, "--base", "HEAD", "--risk", "LOW"]), \
                    patch.object(wf, "git") as git, redirect_stderr(StringIO()), self.assertRaises(SystemExit):
                wf.main()
            git.assert_not_called()

    def test_planned_scope_includes_real_changes_without_running_builds(self):
        args = ["wf", "scope", "--base", "HEAD", "--risk", "MEDIUM",
                "--planned", "tools/verification/quality/waterfall.py", "--planned", "tools/verification/quality/waterfall.py"]
        out = StringIO()
        with patch.object(wf, "git", return_value="a"*40), patch.object(wf, "measure") as run, \
                patch.object(wf, "changes", return_value={"docs/a.md"}), \
                patch("sys.argv", args), redirect_stdout(out):
            self.assertEqual(wf.main(), 0)
            self.assertEqual(out.getvalue().strip().split(","), list(wf.domains.REGISTRY))
            run.assert_not_called()

        with patch.object(wf, "git", return_value="a"*40), \
                patch.object(wf, "changes", return_value={"components/organization/src/X.java"}), \
                patch("sys.argv", args[:6] + ["--planned", "docs/a.md", "--impact"]):
            with redirect_stdout(StringIO()) as out:
                self.assertEqual(wf.main(), 0)
            data = json.loads(out.getvalue())
            self.assertEqual(data["domains"], ["now-hr"])
            self.assertEqual(data["planned"], ["docs/a.md"])
            self.assertEqual(data["unplanned"], ["components/organization/src/X.java"])

    def test_planned_files_cannot_hide_consumers_or_relax_ui_checks(self):
        domain = next(iter(wf.domains.REGISTRY))
        args = ["wf", "scope", "--base", "HEAD", "--risk", "MEDIUM", "--planned",
                "tools/verification/quality/waterfall.py", "--domain", domain]
        with patch.object(wf, "git", return_value="a"*40), patch.object(wf, "changes", return_value=set()), \
                patch("sys.argv", args), self.assertRaises(ValueError):
            wf.main()
        ui = "ui//src/new.ts"
        with patch.object(wf, "git", return_value="") as git:
            self.assertTrue(wf.ui_risk("HEAD", {ui}, {ui}))
            git.assert_not_called()
            self.assertFalse(wf.ui_risk("HEAD", {ui}))

    def test_planned_input_is_only_for_scope(self):
        for phase in ("baseline", "stage", "final", "report"):
            with self.subTest(phase=phase), redirect_stderr(StringIO()), patch("sys.argv", [
                    "wf", phase, "--base", "HEAD", "--risk", "MEDIUM", "--planned", "docs/a.md"
            ]), patch.object(wf, "git") as git, self.assertRaises(SystemExit):
                wf.main()
            git.assert_not_called()

    def test_planned_paths_are_repository_relative(self):
        self.assertEqual(wf.impact.planned_paths([r"tools\verification\quality\new.py", "./docs/a.md"]),
                         {"tools/verification/quality/new.py", "docs/a.md"})
        for value in ("", ".", "a/../b", "../outside", "/outside", "D:/outside", "docs/*.md", "a/"):
            with self.subTest(value=value), self.assertRaises(ValueError):
                wf.impact.planned_paths([value])

    def test_scope_exempts_only_presentation_and_preserves_mixed_changes(self):
        report = "tools/verification/quality/report_paths.py"
        self.assertEqual(wf.domains.affected([report]), set())
        self.assertEqual(wf.domains.affected([report, "components/organization/src/X.java"]), {"now-hr"})
        for name in ("waterfall", "domains", "unexpected"):
            self.assertEqual(wf.domains.affected([f"tools/verification/quality/{name}.py"]), set(wf.domains.REGISTRY))

    def test_scope_does_not_run_gradle_or_drop_consumers(self):
        with patch.object(wf, "git", return_value="a"*40), patch.object(wf, "measure") as run, \
                patch.object(wf, "changes", return_value={"components/organization/src/X.java"}), \
                patch("sys.argv", ["wf", "scope", "--base", "HEAD", "--risk", "MEDIUM", "--domain", "now-hr,now-am"]):
            self.assertEqual(wf.main(), 0)
            run.assert_not_called()

    def test_no_silent_high_default(self):
        with patch.object(wf, "git", return_value="a"*40), patch.object(wf, "changes", return_value=set()), \
                patch("sys.argv", ["wf", "stage", "--base", "HEAD"]), self.assertRaises(SystemExit):
            wf.main()

    def test_high_can_use_gate_baseline_but_critical_cannot(self):
        self.assertEqual(wf.commands("baseline", ["now-hr"], "HIGH", gate_baseline=True)["baseline"][0], "qualityGate")
        with self.assertRaises(ValueError):
            wf.commands("baseline", ["now-hr"], "CRITICAL", gate_baseline=True)

    def test_since_can_only_narrow_intermediate_scope(self):
        args = ["wf", "stage", "--base", "HEAD", "--risk", "MEDIUM", "--since", "HEAD"]
        with patch("sys.argv", args), patch.object(wf, "git", return_value="a"*40), \
                patch.object(wf, "changes", return_value={"components/organization/src/X.java"}) as changed:
            for phase in ("stage", "final", "report", "baseline"):
                args[1] = phase
                with self.assertRaises(SystemExit):
                    wf.main()
            changed.assert_not_called()
            args[1] = "scope"
            self.assertEqual(wf.main(), 0)
            changed.assert_called_once_with("a"*40)
            with patch.object(wf, "git", side_effect=["a", "b", "c"]), self.assertRaises(ValueError):
                wf.main()

    def test_gate_baseline_does_not_reduce_final_or_accept_new_failures(self):
        report = dict(risk="HIGH", domains=["now-hr"], gate_baseline=True)
        self.assertEqual(wf.level(report, "baseline"), "gate")
        self.assertEqual(wf.level(report, "full1"), "full")
        self.assertEqual(wf.compare(run(), run({"A/test": "PASS"}), gate.GATE), "FAIL")

    def test_medium_collects_gate_and_reuses_stage_without_full(self):
        report = dict(risk="MEDIUM", domains=["now-hr"])
        with patch.object(wf.observe, "execute", return_value=run()) as execute:
            wf.measure("baseline", [], report)
            self.assertEqual(execute.call_args.args[1][0], "qualityGate")
            report["runs"] = {}
            wf.measure("final", [], report)
            self.assertEqual(execute.call_count, 1)
            self.assertEqual(report["runs"], {})

    def test_critical_keeps_two_runs(self):
        report = dict(risk="CRITICAL")
        with patch.object(wf.observe, "execute", return_value=run()) as execute, \
                patch.object(wf.observe, "python_tests", return_value=0):
            wf.measure("final", [], report)
        self.assertEqual(sum(c.args[1][0] == "qualityFull" for c in execute.call_args_list), 2)

    def test_medium_am_pilot_requires_only_gate_cases(self):
        selected = ["now-am"]
        pilot = metrics.read_run(wf.PILOT)["runs"]["full1"]
        classes = {cls: module for module, names in wf.domains.bindings(selected, "gate").items()
                   for cls in names}
        modules = {case: classes[case.split("/")[0].split("$")[0]] for case in pilot["cases"]
                   if case.split("/")[0].split("$")[0] in classes}
        # 과거 표본에는 추가한 필드별 검사기가 없다. 새 필수 검사가 누락된 표본은 거절한다.
        new_class = "com.nowone.am.inter.impl.GqlAmAccessCheckerTest"
        key = new_class + "/deniesUndeclaredAndUnassignedOperations()"
        self.assertIn(new_class, classes)
        modules[key] = classes[new_class]
        sample = run(dict.fromkeys(modules, "PASS"))
        sample["modules"] = modules
        report = dict(phase="baseline", risk="MEDIUM", domains=selected, runs={"baseline": sample})
        self.assertEqual(wf.assess(report, None), "PASS")
        sample["cases"].pop(key)
        self.assertNotEqual(wf.assess(report, None), "PASS")
        sample["cases"][key] = "PASS"
        sample["cases"].pop(next(iter(modules)))
        self.assertNotEqual(wf.assess(report, None), "PASS")

    def test_gate_compares_shared_application_module_by_registered_class(self):
        selected = ["now-hr"]

        def sample(level):
            modules = {cls + "/test": module for module, classes in wf.domains.bindings(selected, level).items()
                       for cls in classes}
            return dict(run(dict.fromkeys(modules, "PASS")), modules=modules)

        baseline = sample("full")
        current = sample("gate")
        rule = "quality.DomainArchitectureTest/now-hr"
        boundary = dict(run({rule: "PASS"}), modules={rule: ":now-quality"})
        report = dict(domains=selected, phase="stage", runs={"gate": current, "boundaries": boundary})
        self.assertEqual(wf.assess(report, baseline), "PASS")
        # Full 전용 클래스는 Gate에서 제외하지만, 같은 연동 클래스의 기존 사례는 빠질 수 없다.
        module = ":now-hr-application"
        key = next(case for case, path in current["modules"].items() if path == module)
        baseline["modules"][key + "2"] = module
        baseline["cases"][key + "2"] = "PASS"
        self.assertEqual(wf.assess(report, baseline), "FAIL")

    def test_medium_rechecks_original_cases_and_rejects_drift(self):
        selected = ["now-hr"]
        modules = {cls + "/test": module for module, classes in wf.domains.bindings(selected, "gate").items()
                   for cls in classes}
        gate_run = run(dict.fromkeys(modules, "PASS"))
        gate_run["modules"] = modules
        rule = "quality.DomainArchitectureTest/now-hr"
        boundary = run({rule: "PASS"})
        boundary["modules"] = {rule: ":now-quality"}
        context = dict(domains=selected, base="abc", baseline="id", environment={"jdk": "25"},
                       before="digest", after="digest", risk="MEDIUM", options=[])
        stage = dict(context, phase="stage", status="PASS", runs={"gate": gate_run, "boundaries": boundary})
        gate_run["command"] = ["qualityGate", "-Pdomain=now-hr"]
        boundary["command"] = ["qualityArchitecture", "-Pdomain=now-hr"]
        final = dict(context, phase="final", runs={})
        self.assertEqual(wf.assess(final, gate_run, stage), "PASS")
        for prior, current in (({"inputs": "same"}, {"inputs": "changed"}),
                               ({"inputs": "same"}, {}), ({}, {"inputs": "new"})):
            with self.subTest(prior=prior, current=current):
                self.assertEqual(wf.assess(dict(final, **current), gate_run, dict(stage, **prior)), "BLOCKED")
        self.assertEqual(wf.assess(dict(final, inputs="same"), gate_run, dict(stage, inputs="same")), "PASS")
        self.assertEqual(wf.assess(final, gate_run), "BLOCKED")
        gate_run["command"].append("--offline")
        self.assertEqual(wf.assess(final, gate_run, stage), "BLOCKED")
        gate_run["command"].pop()
        for key in (*context, "status"):
            with self.subTest(key=key):
                self.assertEqual(wf.assess(final, gate_run, {**stage, key: "changed"}), "BLOCKED")
        self.assertEqual(wf.assess(final, gate_run, {**stage, "runs": {"gate": gate_run}}), "BLOCKED")
        quick = set().union(*wf.domains.bindings(selected, "quick").values())
        case = next(k for k in modules if k.split("/")[0] in quick)
        gate_run["cases"][case] = "SKIP"
        self.assertEqual(wf.assess(stage, gate_run), "FAIL")
        self.assertEqual(wf.assess(final, gate_run, stage), "BLOCKED")

    def test_reuse_stage_requires_latest_candidate_and_complete_original(self):
        selected = ["now-hr"]
        base, tree = "a"*40, "b"*40
        context = dict(domains=selected, base=base, commit=base, tree=tree, environment={"jdk": "25"},
                       before="digest", after="digest", risk="MEDIUM", options=[], status="PASS")
        modules = {cls + "/test": module for module, classes in wf.domains.bindings(selected, "gate").items()
                   for cls in classes}
        sample = run(dict.fromkeys(modules, "PASS"))
        sample.update(modules=modules, command=["qualityGate", "-Pdomain=now-hr"])
        rule = "quality.DomainArchitectureTest/now-hr"
        boundary = run({rule: "PASS"})
        boundary.update(modules={rule: ":now-quality"}, command=["qualityArchitecture", "-Pdomain=now-hr"])
        with tempfile.TemporaryDirectory() as folder, patch.object(wf, "candidate", return_value=dict(commit=base, tree=tree)), \
                patch.object(wf, "git", side_effect=lambda name, *args: "" if name == "diff" else base), \
                patch.object(wf, "changes", return_value=set()), patch.object(wf.gate, "sources", return_value="digest"), \
                patch.object(wf, "environment", return_value=context["environment"]), patch("subprocess.check_output"), \
                patch.object(wf.observe, "options_for", return_value=[]), patch.object(wf, "measure") as measure, \
                patch("sys.argv", ["waterfall", "stage", "--reuse-stage", "--base", base,
                                   "--risk", "MEDIUM", "--domain", "now-hr"]):
            root = Path(folder)
            for phase, key, runs in [("baseline", "c"*32, {"baseline": sample}),
                                      ("stage", "d"*32, {"gate": sample, "boundaries": boundary})]:
                (root / key).mkdir()
                (root / (phase + ".txt")).write_text(key, encoding="ascii")
                wf.save(root / key / "evidence.json", dict(context, phase=phase, baseline="c"*32, runs=runs))
            with patch.object(wf, "workflow_folder", return_value=root):
                self.assertEqual(wf.main(), 0)
                measure.assert_not_called()
                (root / "stage.txt").write_text("PENDING", encoding="ascii")
                with self.assertRaises(ValueError):
                    wf.main()

    def test_plan_metadata_never_silently_disables_verification(self):
        def plan(body):
            def git(cmd, *args):
                return "aiworks/plans/2026_12/task_m0_123.md" if cmd == "diff" else body
            return wf.combined_report(git, "base", "tree")

        self.assertEqual(plan("---\ntitle: test\nmode: INTERACTIVE\n---"),
                         "aiworks/report/2026_12/task_m0_123_report.md")
        for body in ("mode: INTERACTVE", "mode: BATCH\nmode: INTERACTIVE", "mode:", "title: test"):
            with self.subTest(body=body), self.assertRaises(ValueError):
                plan("---\n" + body + "\n---")
        with self.assertRaises(ValueError):
            plan("---\nmode: BATCH")

    def test_reuse_only_original_baseline_with_matching_inputs(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            key = "a"*32
            (root / key).mkdir()
            (root / "baseline.txt").write_text(key, encoding="ascii")
            selected = ["now-hr"]
            modules = {cls + "/test": module for module, classes in wf.domains.bindings(selected, "gate").items()
                       for cls in classes}
            sample = run(dict.fromkeys(modules, "PASS"))
            sample.update(modules=modules, command=["qualityGate", "-Pdomain=now-hr"])
            current = dict(base="a"*40, commit="a"*40, tree="b"*40, domains=selected, risk="MEDIUM",
                           options=[], environment={"jdk": "25"}, before="source", inputs="x"*64)
            first = dict(current, after="source", phase="baseline", status="PASS", runs={"baseline": sample})
            path = root / key / "evidence.json"
            wf.save(path, first)
            wf.seal_baseline(root, path)
            self.assertEqual(wf.reuse_baseline(root, current)["cases"], sample["cases"])
            for name, value in (("inputs", None), ("inputs", "changed"), ("tree", "other"),
                                ("base", "other"), ("before", "changed"), ("risk", "CRITICAL"),
                                ("domains", ["now-am"]), ("environment", {}), ("options", ["--offline"])):
                with self.subTest(name=name), self.assertRaises(ValueError):
                    wf.reuse_baseline(root, dict(current, **{name: value}))
            path.write_bytes(path.read_bytes() + b" ")
            with self.assertRaises(ValueError):
                wf.reuse_baseline(root, current)
            for change in ({"status": "FAIL"}, {"status": "KNOWN"}, {"reused_from": "old"}, {"runs": {}}):
                path.write_text(json.dumps(dict(first, **change)), encoding="utf-8")
                (root / "baseline-source.json").unlink()
                wf.seal_baseline(root, path)
                with self.assertRaises((ValueError, KeyError)):
                    wf.reuse_baseline(root, current)
            (root / "baseline.txt").write_text("PENDING", encoding="ascii")
            with self.assertRaises(ValueError):
                wf.reuse_baseline(root, current)

    def test_input_manifest_requires_real_files_for_each_category(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            manifest = root / "inputs.json"
            files = {k: [k] for k in ("dependencies", "data", "environment", "artifacts")}
            for key in files:
                (root / key).write_text(key, encoding="ascii")
            wf.save(manifest, files)
            before = wf.input_digest(manifest)
            (root / "data").write_text("updated", encoding="ascii")
            self.assertNotEqual(before, wf.input_digest(manifest))
            for invalid in ({}, dict(files, dependencies=[]), dict(files, artifacts=["missing"])):
                manifest.write_text(json.dumps(invalid), encoding="utf-8")
                with self.assertRaises((ValueError, OSError)):
                    wf.input_digest(manifest)

    def test_cli_reuses_original_only_and_reruns_on_input_drift(self):
        base, tree = "a"*40, "b"*40
        modules = {cls + "/test": m for m, classes in wf.domains.bindings(["now-hr"], "gate").items()
                   for cls in classes}
        def execute(phase, options, report):
            sample = run(dict.fromkeys(modules, "PASS"))
            sample.update(modules=modules, command=["qualityGate", "-Pdomain=now-hr"])
            report["runs"]["baseline"] = sample

        with tempfile.TemporaryDirectory() as folder, patch.object(wf, "changes", return_value=set()), \
                patch.object(wf, "candidate", return_value=dict(commit=base, tree=tree)), \
                patch.object(wf, "git", return_value=base), patch.object(wf.gate, "sources", return_value="digest"), \
                patch.object(wf, "environment", return_value={"jdk": "25"}), patch("subprocess.check_output"), \
                patch.object(wf.observe, "options_for", return_value=[]), patch.object(wf, "refresh"), \
                patch.object(wf, "metric") as metric, patch.object(wf, "measure", side_effect=execute) as measure:
            root = Path(folder).resolve()
            manifest = root / "inputs.json"
            files = {k: [k] for k in ("dependencies", "data", "environment", "artifacts")}
            for key in files:
                (root / key).write_text(key, encoding="ascii")
            wf.save(manifest, files)
            args = ["wf", "baseline", "--risk", "MEDIUM", "--domain", "now-hr", "--base", base,
                    "--inputs", str(manifest)]
            sessions = [root / str(n) for n in range(3)]
            with patch("sys.argv", args), patch.object(wf, "workflow_folder", side_effect=sessions):
                self.assertEqual(wf.main(), 0)
                args.extend(["--reuse-baseline", str(sessions[0])])
                self.assertEqual(wf.main(), 0)
                self.assertEqual(measure.call_count, 1)
                self.assertEqual(metric.call_count, 1)
                self.assertIn("reused_from", wf.latest(sessions[1], "baseline")[1])
                (root / "data").write_text("changed", encoding="ascii")
                self.assertEqual(wf.main(), 0)
                self.assertEqual(measure.call_count, 2)
                self.assertNotIn("reused_from", wf.latest(sessions[2], "baseline")[1])

    def test_integrated_reuse_requires_verified_gate_and_only_report_delta(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            stage = dict(status="PASS", phase="stage", risk="MEDIUM", before="src", after="src",
                         options=[], environment={"jdk": "25"}, inputs="digest", domains=["now-hr"],
                         tree="d"*40, runs={"gate": {"cases": {"A/test": "PASS"}}})
            final = dict(stage, phase="final", commit="c"*40, runs={}, stage="a"*32, baseline="e"*32)
            for phase, key, record in [("stage", "a"*32, stage), ("final", "b"*32, final),
                                       ("baseline", "e"*32, {"phase": "baseline"})]:
                (root / key).mkdir()
                (root / (phase+".txt")).write_text(key, encoding="ascii")
                wf.save(root / key / "evidence.json", record)
            report = "aiworks/report/2026_12/task_m0_1_report.md"
            current = dict(stage, base="f"*40, commit="f"*40, tree="9"*40)
            with patch.object(wf, "git", side_effect=[final["commit"], report]), \
                    patch.object(wf, "validate_verification") as validate:
                wf.seal_integration(root, report)
                self.assertEqual(wf.reuse_baseline(root, current), stage["runs"]["gate"])
                validate.assert_called_once()
            with patch.object(wf, "git", side_effect=[final["commit"], "src/X.java"]), self.assertRaises(ValueError):
                wf.reuse_baseline(root, current)
            with self.assertRaises(ValueError):
                wf.reuse_baseline(root, dict(current, inputs="other"))
            (root / "stage.txt").write_text("PENDING", encoding="ascii")
            with self.assertRaises(ValueError):
                wf.reuse_baseline(root, current)

    def test_scope(self):
        for path in ("components/authorization/app/src/test/Foo.java", "database/dbml/am.dbml",
                     "solutions/admin/src/main/resources/graphqlall/am/a.graphqls",
                     "solutions/admin/src/test/java/AmAuthorizationWiringTest.java",
                     "gradle/quality.gradle"):
            self.assertTrue(wf.affects_am(path), path)
        for path in ("components/organization/src/test.java", "now-amp/src/main", "docs/manual/quality/ci.md"):
            self.assertFalse(wf.affects_am(path), path)

    def test_identical_failure_and_skip_are_visible_and_recovery_is_allowed(self):
        self.assertEqual(wf.compare(run(), run(), gate.GATE), "KNOWN")
        fixed = run(dict.fromkeys(run()["cases"], "PASS"))
        self.assertEqual(wf.compare(fixed, run(), gate.GATE), "PASS")

    def test_missing_new_changed_or_masked_results_block(self):
        for change in ({"failures": {"B/known": "other"}}, {"failures": {}},
                       {"status": "ERROR"}, {"status": "MISSING"},
                       {"failed_tasks": [":spotlessJavaCheck"]}, {"exit_code": 0},
                       {"cases": {}}, {"cases": {"A/test": "PASS"}},
                       {"cases": {**run()["cases"], "A/test": "SKIP"}},
                       {"cases": {**run()["cases"], "A/test": "FAIL"}},
                       {"cases": {**run()["cases"], "C/new": "SKIP"}}):
            with self.subTest(change=change):
                self.assertIn(wf.compare({**run(), **change}, run(), gate.GATE), ("FAIL", "BLOCKED"))

    def test_baseline_is_not_an_exemption_for_required_tests(self):
        self.assertEqual(wf.compare(run(), None, gate.GATE), "FAIL")
        self.assertEqual(wf.compare(run({"A/test": "SKIP"}), None, []), "FAIL")
        self.assertEqual(wf.compare(run({"A/test": "PASS"}), None, []), "PASS")

    def test_quick_must_keep_every_case_without_exemptions(self):
        first = run({"A/one": "PASS", "A/two": "PASS", "B/one": "PASS"})
        first["modules"] = {"A/one": gate.APPLICATION, "A/two": gate.APPLICATION, "B/one": gate.ADMIN}
        quick = run({"A/one": "PASS", "B/one": "PASS"})
        quick["modules"] = {"A/one": gate.APPLICATION, "B/one": gate.ADMIN}
        self.assertEqual(wf.compare(quick, first, gate.QUICK), "FAIL")
        first["cases"]["A/two"] = "SKIP"
        self.assertEqual(wf.compare(first, first, gate.QUICK), "FAIL")

    def test_python_suite_is_not_given_an_external_index(self):
        with patch.dict(os.environ, GIT_INDEX_FILE="parent"), patch("observe.subprocess.call") as call:
            wf.observe.python_tests()
            self.assertNotIn("GIT_INDEX_FILE", call.call_args.kwargs.get("env", os.environ))
            self.assertEqual(os.environ["GIT_INDEX_FILE"], "parent")

    def test_only_latest_independent_final_for_same_candidate_can_pass(self):
        with tempfile.TemporaryDirectory() as folder:
            doc = Path(folder) / "verification.md"
            final = dict(commit="a"*40, tree="b"*40)
            valid = ("## 검증 1회차 · FINAL\n- 검증 HEAD " + final["commit"]
                     + " · 트리 " + final["tree"] + "\n- 판정 PASS\n")
            doc.write_text(valid, encoding="utf-8")
            wf.validate_verification(doc, final)
            doc.write_text(valid + "## 검증 범위와 최종 승인\n", encoding="utf-8")
            wf.validate_verification(doc, final)
            for wrong in (valid.replace("PASS", "PASS 근거 확인"), valid.replace(" · 트리", "\n- 트리"),
                          valid.replace("1회차", "0회차"), valid + "- 판정 FAIL\n",
                          "## 검증 FINAL\n", valid + "## 검증 2회차 · STAGE\n- 판정 PASS\n",
                          valid + "- 검증 HEAD 중복\n", valid.replace("PASS", "PASS\n- 판정 PASS"),
                          valid.replace("FINAL", "STAGE"), valid.replace("PASS", "FAIL"),
                          valid.replace(final["commit"], "c"*40), valid.replace(final["tree"], "c"*40),
                          "## 검증 2회차 · FINAL\n- 판정 PASS\n"):
                doc.write_text(valid + wrong, encoding="utf-8")
                with self.assertRaises(ValueError):
                    wf.validate_verification(doc, final)

    def test_gate_includes_quick_once_before_architecture(self):
        with patch.object(wf.observe, "execute", return_value=run()) as execute:
            wf.measure("stage", [], {})
        calls = [c.args[1] for c in execute.call_args_list]
        self.assertEqual([cmd[0] for cmd in calls], ["qualityGate", wf.observe.JPA + ":test"])
        self.assertIn("com.nowone.am.architecture.AmArchitectureTest", calls[1])
        self.assertFalse(any("GenTest" in part for cmd in calls for part in cmd))

    def test_high_runs_full_once_and_keeps_coverage_mutations_and_contracts(self):
        with patch.object(wf.observe, "execute", return_value=run()) as execute, \
                patch.object(wf.observe, "python_tests", return_value=0):
            wf.measure("final", [], {})
        commands = [c.args[1] for c in execute.call_args_list]
        self.assertEqual([c[0] for c in commands].count("qualityFull"), 1)
        self.assertNotIn("AmArchitectureTest", " ".join(commands[-1]))
        for token in ("DirectGrantContractTest", "sampleCoverage", "sampleMutation"):
            self.assertIn(token, " ".join(commands[-1]))

    def test_batch_requires_one_matching_final_report_with_latest_pass(self):
        for mode in ("INTERACTIVE", "BATCH"):
            with self.subTest(mode=mode):
                self.check_combined_report(mode)

    def check_combined_report(self, mode):
        with tempfile.TemporaryDirectory() as folder, patch.object(wf, "ROOT", Path(folder).resolve()):
            root = wf.ROOT
            plan = "aiworks/plans/2026_12/task_m6_342.md"
            report = root / "aiworks/report/2026_12/task_m6_342_report.md"
            separate = root / "aiworks/working/2026_12/task_m6_342_verify.md"
            other = report.with_name("task_m6_343_report.md")
            final = dict(base="a"*40, commit="b"*40, tree="c"*40, baseline="d"*32)
            verdict = ("## 검증 1회차 · FINAL\n- 검증 HEAD " + final["commit"]
                       + " · 트리 " + final["tree"] + "\n- 판정 PASS\n")
            for path in (report, separate, other):
                path.parent.mkdir(parents=True, exist_ok=True)
                path.write_text("# 결과\n" + verdict, encoding="utf-8")

            def git(cmd, *args):
                if cmd == "diff":
                    self.assertIn("--diff-filter=A", args)
                    return plan + "\0"
                if cmd == "show":
                    self.assertEqual(args[-1], final["tree"] + ":" + plan)
                    return "\ufeff---\r\nmode: %s  \r\nbatch: {}\r\n---" % mode
                self.assertEqual(cmd, "rev-parse")
                return final["commit"]

            def check(*paths):
                return wf.check_report(root, final["base"], final["baseline"], paths)

            with patch.object(wf, "latest", return_value=("key", final)), patch.object(wf, "git", side_effect=git), \
                    patch.object(wf, "changes", return_value={report.relative_to(root).as_posix()}) as changes:
                self.assertEqual(check(report)[1], final)
                changes.return_value = set()
                for wrong in ([], [other], [separate], [report, separate], [report, report]):
                    with self.subTest(paths=wrong), self.assertRaises(ValueError):
                        check(*wrong)
                report.write_text(verdict + "## 검증 2회차 · FINAL\n- 판정 FAIL\n", encoding="utf-8")
                with self.assertRaises(ValueError):
                    check(report)
                with patch.object(wf, "git", return_value=final["commit"]):
                    self.assertEqual(check(separate)[1], final)
                    report.write_text(verdict, encoding="utf-8")
                    with self.assertRaises(ValueError):
                        check(report)

    def test_late_verify_request_survives_retry_and_checks_latest_final(self):
        with tempfile.TemporaryDirectory() as folder, patch.object(wf, "ROOT", Path(folder).resolve()):
            root = wf.ROOT
            head, tree = "a"*40, "b"*40
            report = root / "aiworks/report/2026_12/task_m0_123_report.md"
            report.parent.mkdir(parents=True)
            first = dict(tier="LIGHT", risk="MEDIUM", require_verify=False, phase="baseline")
            final = dict(first, phase="final", commit=head, tree=tree, base=head, baseline="c"*32,
                         status="PASS", stage="d"*32, domains=["now-hr"])
            stage = dict(phase="stage")
            runs = {"baseline": ("c"*32, first), "final": ("e"*32, final), "stage": ("d"*32, stage)}
            args = ["wf", "report", "--base", head, "--risk", "MEDIUM"]
            verdict = f"## 검증 1회차 · FINAL\n- 검증 HEAD {head} · 트리 {tree}\n- 판정 PASS\n"
            with patch.object(wf, "git", return_value=head), patch.object(wf, "changes", return_value=set()), \
                    patch.object(wf, "workflow_folder", return_value=root), patch.object(wf, "refresh") as refresh, \
                    patch.object(wf, "latest", side_effect=lambda root, phase: runs[phase]), \
                    patch.object(wf, "checked_baseline"), patch.object(wf, "check_stage", return_value="d"*32), \
                    patch.object(wf, "assess", return_value="PASS"), patch.object(wf, "known_cases", return_value=set()), \
                    patch.object(wf.domains, "select", return_value=["now-hr"]), redirect_stdout(StringIO()):
                # 요청 전 기본 동작과 요청 후 옵션 없는 재시도를 같은 세션에서 대조한다.
                with patch("sys.argv", args):
                    self.assertEqual(wf.main(), 0)
                refresh.reset_mock()
                for flags in (["--require-verify"], []):
                    with patch("sys.argv", args + flags), self.assertRaisesRegex(ValueError, "보고서"):
                        wf.main()
                for bad in (verdict.replace(head, "f"*40), verdict.replace(tree, "f"*40),
                            verdict + "## 검증 2회차 · FINAL\n- 판정 FAIL\n"):
                    report.write_text(bad, encoding="utf-8")
                    with patch("sys.argv", args + ["--verify", str(report)]), self.assertRaises(ValueError):
                        wf.main()
                refresh.assert_not_called()
                report.write_text(verdict, encoding="utf-8")
                with patch("sys.argv", args + ["--verify", str(report)]):
                    self.assertEqual(wf.main(), 0)
                refresh.assert_called_once()
                self.assertFalse(first["require_verify"])

    def test_late_verify_rejects_non_light_baseline(self):
        with tempfile.TemporaryDirectory() as folder, patch.object(wf, "workflow_folder", return_value=Path(folder)), \
                patch.object(wf, "git", return_value="a"*40), patch.object(wf, "changes", return_value=set()), \
                patch.object(wf.domains, "select", return_value=["now-hr"]), \
                patch.object(wf, "latest", return_value=("c"*32, {"tier": "STANDARD"})), \
                patch("sys.argv", ["wf", "report", "--base", "HEAD", "--risk", "MEDIUM", "--require-verify"]), \
                self.assertRaisesRegex(ValueError, "LIGHT"):
            wf.main()

    def test_changed_candidate_and_unrelated_report_cannot_reuse_final(self):
        with tempfile.TemporaryDirectory() as folder, patch.object(wf, "git", return_value="a"*40):
            root = Path(folder)
            record = dict(base="a"*40, commit="a"*40, tree="b"*40, phase="final",
                          baseline="c"*32, status="PASS")
            (root / ("d"*32)).mkdir()
            (root / ("d"*32) / "evidence.json").write_text(json.dumps(record), encoding="utf-8")
            (root / "final.txt").write_text("d"*32, encoding="ascii")
            with patch.object(wf, "changes", return_value={"components/authorization/changed.java"}):
                with self.assertRaises(ValueError):
                    wf.check_report(root, record["base"], record["baseline"], [])
            with patch.object(wf, "changes", return_value=set()):
                with self.assertRaises(ValueError):
                    wf.check_report(root, record["base"], "e"*32, [])
                with self.assertRaises(ValueError):
                    wf.check_report(root, record["base"], record["baseline"], [])
                record.update(risk="MEDIUM", tier="LIGHT")
                (root / ("d"*32) / "evidence.json").write_text(json.dumps(record), encoding="utf-8")
                self.assertEqual(wf.check_report(root, record["base"], record["baseline"], [])[1], record)
                record["require_verify"] = True
                (root / ("d"*32) / "evidence.json").write_text(json.dumps(record), encoding="utf-8")
                with self.assertRaises(ValueError):
                    wf.check_report(root, record["base"], record["baseline"], [])
                record.pop("require_verify")
                for risk, tier in (("HIGH", "LIGHT"), ("CRITICAL", "FULL"), ("MEDIUM", "STANDARD")):
                    record.update(risk=risk, tier=tier)
                    (root / ("d"*32) / "evidence.json").write_text(json.dumps(record), encoding="utf-8")
                    with self.assertRaises(ValueError):
                        wf.check_report(root, record["base"], record["baseline"], [])

    def test_stage_commit_must_match_checked_candidate(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            (root / ("d"*32)).mkdir()
            stage = dict(phase="stage", status="KNOWN", baseline="c"*32, tree="b"*40, base="a"*40)
            wf.save(root / ("d"*32) / "evidence.json", stage)
            (root / "stage.txt").write_text("d"*32, encoding="ascii")
            with patch.object(wf, "git", return_value="components/authorization/file.java\0"):
                with self.assertRaises(ValueError):
                    wf.check_stage(root, stage["base"], stage["baseline"], "f"*40)
            with patch.object(wf, "git", return_value="aiworks/working/2026_12/task_m4_1_stage1.md\0"):
                self.assertEqual(wf.check_stage(root, stage["base"], stage["baseline"], "f"*40), "d"*32)

    def test_existing_failures_cannot_hide_unstable_or_missing_contracts(self):
        report = dict(phase="final", risk="CRITICAL", python=0, trend="PASS",
                      runs={"full1": run(), "full2": run(), "contracts": {}})
        with patch.object(wf, "stage_verdict", return_value="PASS"):
            report["runs"]["full2"]["failures"]["B/known"] = "changed"
            self.assertEqual(wf.assess(report, None), "BLOCKED")
            report["runs"]["full2"] = run()
            report["trend"] = "UNSTABLE"
            self.assertEqual(wf.assess(report, None), "BLOCKED")
            report["trend"] = "PASS"
            del report["runs"]["contracts"]
            self.assertEqual(wf.assess(report, None), "BLOCKED")

    def test_dashboard_tracks_actual_full_round(self):
        for count in (1, 2):
            record = dict(totals={"now-am": {"PASS": 1, "SKIP": 0, "FAIL": 0}},
                          runs={f"full{i}": {} for i in range(1, count + 1)})
            self.assertIn(f"Full {count}회차", wf.dashboard.domain_table(record))

    def test_unrelated_docs_do_not_launch_gradle(self):
        with tempfile.TemporaryDirectory() as folder, patch.object(wf, "OUTPUT", Path(folder)), \
                patch.object(wf, "git", return_value="a"*40), patch.object(wf, "measure") as measure, \
                patch.object(wf, "changes", return_value={"docs/example.md"}), \
                patch("sys.argv", ["waterfall", "stage", "--base", "HEAD", "--risk", "MEDIUM"]):
            (Path(folder) / ("a"*40)).mkdir()
            (Path(folder) / ("a"*40) / "baseline.txt").write_text("old", encoding="ascii")
            self.assertEqual(wf.main(), 0)
            measure.assert_not_called()

    def test_dashboard_preserves_evidence_even_on_failure(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder).resolve()
            report = dict(commit="a"*40, tree="b"*40, phase="stage", status="KNOWN",
                          environment=dict(os="local", jdk="25", gradle="9.1.0"), runs={"gate": run()})
            wf.publish(root, report)
            path, = root.glob("*/gate.json")
            record = metrics.read_run(path)
            self.assertEqual(metrics.summarize(record)["verdict"], "FAIL")
            self.assertEqual(record["tree"], report["tree"])
            for item in record["checks"]:
                self.assertTrue((path.parent / item["evidence"]["path"]).is_file())
            html = (root / "index.html").read_text(encoding="utf-8")
            self.assertIn("KNOWN", html)
            self.assertIn("FAIL", html)
            self.assertNotIn("원문 미확인", html)


if __name__ == "__main__":
    unittest.main()
