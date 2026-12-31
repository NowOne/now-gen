"""변경 영향, 검사 재사용, 회귀 통제의 경계 사례."""
import json
import tempfile
import subprocess
import unittest
from pathlib import Path
from unittest.mock import patch

import regression
import domains


class ImpactTest(unittest.TestCase):
    def test_catalog_inputs_invalidate_cached_checks(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            cache = root / 'home/caches/modules-2/files-2.1'
            cache.mkdir(parents=True)
            (cache / 'dep').write_text('fixture')
            for item in ('ui/runtime/tools/catalog/guide.mjs', 'tools/verification/a2ui-runtime.json',
                         'tools/verification/export-a2ui-catalog.mjs', 'tools/verification/a2ui-graphql-registry.cjs',
                         'ui/runtime/test/fixtures/a2ui/workspace.page.json',
                         'ui/catalog/a2ui-admin.express.catalog.json',
                         'ui/catalog/a2ui-admin.express.md'):
                with self.subTest(item=item):
                    path = root / item
                    path.parent.mkdir(parents=True, exist_ok=True)
                    before = regression.impact.auto_digest(root, root / 'home')
                    path.write_text('changed')
                    self.assertNotEqual(before, regression.impact.auto_digest(root, root / 'home'))
                    self.assertIn('now-mvc-server', domains.affected({item}))

    def test_ui_risk_in_neutral_file(self):
        self.assertTrue(regression.impact.ui_risk({"ui/runtime/src/app.ts"}, "+await fetch(url)"))
        self.assertTrue(regression.impact.ui_risk({"ui/runtime/test/race.test.ts"}, ""))
        self.assertFalse(regression.impact.ui_risk({"ui/runtime/src/app.ts"}, "+const color = 'red'"))

    def test_separate_ui_tests_remain_in_scope(self):
        path = "ui/runtime/test/domains/hr/membership.test.ts"
        self.assertEqual(regression.impact.kind(path), "ui")
        self.assertFalse(regression.impact.ui_only({path}))

    def test_ui_test_edits_change_source_digest(self):
        import gate
        with tempfile.TemporaryDirectory() as folder, patch.object(gate, "ROOT", Path(folder)):
            path = Path(folder) / "ui/runtime/test/department-users.test.js"
            path.parent.mkdir(parents=True)
            before = gate.sources()
            path.write_text("test()", encoding="utf-8")
            self.assertNotEqual(before, gate.sources())
            self.assertEqual(before, gate.sources(exclude_js=True))

    def test_false_positive_log(self):
        import checks
        for text in ("passed", "1 failed\nPASS", "error: timeout\nPASS", "Tests  1 passed (2)"):
            with self.assertRaises(ValueError):
                checks.validate("unit", text)

    def test_only_explicit_ui_sources_can_reuse(self):
        ui = {"ui/runtime/src/a2ui/catalog.ts", "ui/runtime/src/app.ts"}
        self.assertTrue(regression.impact.ui_only(ui))
        for path in ("ui/runtime/package.json", "components/organization/X.java", "gradle/a.gradle",
                     "database/dbml/hr.dbml", "other", "ui/runtime/src/../x.ts"):
            self.assertFalse(regression.impact.ui_only(ui | {path}))
        self.assertFalse(regression.impact.ui_only(set()))
        self.assertEqual(regression.impact.kind("database/dbml/hr.dbml"), "db")
        self.assertEqual(regression.impact.kind("components/organization/src/X.java"), "java")
        self.assertEqual(regression.impact.kind("gradle/x.gradle"), "build")
        self.assertEqual(domains.affected(ui), set())
        self.assertEqual(domains.affected({"ui/catalog/a2ui-admin.catalog.json"}), {"now-mvc-server"})

    def test_ui_retry_requires_all_proofs(self):
        old = dict(base="base", tree="a", risk="HIGH", status="PASS", inputs="hash",
                   options=[], domains=["now-am"], environment={"jdk": "25"}, baseline="id")
        new = dict(old, tree="b")
        proof = dict(tree="b", checks=dict.fromkeys(regression.impact.UI_CHECKS, "PASS"))
        delta = {"ui/runtime/src/app.ts"}
        regression.impact.check_retry(old, new, delta, proof)
        for change in (dict(inputs=None), dict(inputs="different"), dict(risk="CRITICAL"),
                       dict(status="FAIL"), dict(environment={}), dict(reused_from="old")):
            with self.subTest(change=change), self.assertRaises(ValueError):
                regression.impact.check_retry(dict(old, **change), new, delta, proof)
        for data in (dict(proof, tree="a"), dict(proof, checks={}), dict(proof, checks=dict(proof["checks"], browser="FAIL"))):
            with self.assertRaises(ValueError):
                regression.impact.check_retry(old, new, delta, data)
        with self.assertRaises(ValueError):
            regression.impact.check_retry(old, new, delta | {"build.gradle"}, proof)

    def test_risky_paths_and_repeat_mismatch(self):
        for path in ("SessionController.java", "AsyncJob.java", "TokenFilter.java", "ConcurrentTest.java"):
            self.assertTrue(regression.impact.unstable([path]))
        self.assertFalse(regression.impact.unstable(["Address.java"]))
        run = dict(cases={"A": "PASS"}, modules={"A": ":m"}, command=["qualityGate"],
                   status="PASS", exit_code=0, failures={}, failed_tasks=[])
        regression.impact.confirm_repeat(run, dict(run))
        for data in (dict(cases={}), dict(status="FAIL"), dict(cases={"A": "SKIP"}), dict(command=[])):
            with self.assertRaises(ValueError):
                regression.impact.confirm_repeat(run, dict(run, **data))

    def test_statistics_count_real_runs_once(self):
        record = dict(phase="stage", status="PASS", runs={"gate": dict(cases={"x":"PASS"}, elapsed_ms=321)})
        result = regression.impact.statistics([record, dict(record, reused_from="old"), dict(record, status="BLOCKED")])
        self.assertEqual((result["executed"], result["reused"], result["elapsed_ms"]), (2, 1, 642))
        self.assertAlmostEqual(result["reuse_rate"], 1/3)
        self.assertEqual(result["blocked"], 1)

    def test_known_failures_require_issue_and_resolution(self):
        known = {"A": dict(issue="#351", cause="markup", impact="fixture", status="OPEN")}
        regression.impact.validate_known({"A"}, known)
        for entries in ({}, {"A": {}}, {"A":dict(known["A"], status="RESOLVED")}):
            with self.assertRaises(ValueError):
                regression.impact.validate_known({"A"}, entries)
        regression.impact.validate_known(set(), {"A":dict(known["A"], status="RESOLVED")})

    def test_auto_digest_changes_with_local_inputs(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            cache = root / "home/caches/modules-2/files-2.1"
            cache.mkdir(parents=True)
            (cache / "lib.jar").write_bytes(b"a")
            (root / "settings.gradle").write_text("one")
            first = regression.impact.auto_digest(root, root / "home")
            (cache / "lib.jar").write_bytes(b"b")
            self.assertNotEqual(first, regression.impact.auto_digest(root, root / "home"))
            with self.assertRaises(ValueError):
                regression.impact.auto_digest(root, root / "empty")

    def test_isolation_uses_only_committed_files(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder) / "repo"
            root.mkdir()
            def git(*args):
                return subprocess.check_output(["git", *args], cwd=root).decode().strip()
            git("init", "-q")
            (root / "input").write_text("original")
            git("add", "input")
            git("-c", "user.name=test", "-c", "user.email=test@example.invalid", "commit", "-qm", "initial")
            (root / "input").write_text("changed")
            with regression.impact.isolated(root, git("rev-parse", "HEAD")) as copy:
                (root / "new").write_text("untracked")
                self.assertEqual((copy / "input").read_text(), "original")
                self.assertFalse((copy / "new").exists())
            self.assertFalse(copy.exists())
            self.assertEqual((root / "input").read_text(), "changed")

    def test_medium_gate_and_high_full_repeat(self):
        with patch.object(regression.observe, "execute", return_value={}) as execute:
            regression.measure("stage", [], dict(domains=["now-hr"], risk="MEDIUM", repeat=True))
            self.assertEqual([c.args[0] for c in execute.call_args_list], ["gate", "gate", "boundaries"])
        with patch.object(regression.observe, "full_runs") as full:
            regression.measure("final", [], dict(domains=["now-hr"], risk="HIGH", repeat=True))
            self.assertTrue(full.call_args.kwargs["repeat"])

    def test_ui_retry_preserves_mandatory_final_and_rejects_missing_logs(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder)
            old = dict(base="base", tree="a", risk="MEDIUM", status="PASS", inputs="hash", java_sources="java",
                       options=[], domains=["now-am"], environment={"jdk": "25"}, baseline="id", runs={"gate": {}})
            new = dict(old, tree="b", commit="commit", runs={})
            proof = dict(tree="b", checks=dict.fromkeys(regression.impact.UI_CHECKS, "PASS"),
                         logs=dict.fromkeys(regression.impact.UI_CHECKS, "actual.log"))
            file = root / "proof.json"
            regression.save(file, proof)
            with self.assertRaises(ValueError):
                regression.ui_logs(file, "b")
            (root / "actual.log").write_text("passed")
            with self.assertRaises(ValueError):
                regression.ui_logs(file, "b")
            for kind in regression.impact.UI_CHECKS:
                log = root / ("1-" + kind) / "run.log"
                log.parent.mkdir()
                log.write_text("RUN v5\nTests  5 passed (5)\nDuration  1s" if kind == "unit" else "✓ 8 modules transformed.\n✓ built in 2s" if kind == "build" else "1 passed\nPASS", encoding="utf8")
                regression.save(log.with_suffix(".json"), dict(kind=kind, tree="b", status="PASS", exit_code=0,
                        command=[kind], count=5 if kind == "unit" else 1, sha256=regression.file_digest(log)))
                proof["logs"][kind] = "1-" + kind + "/run.json"
            file.write_text(json.dumps(proof))
            self.assertEqual(set(regression.ui_logs(file, "b")), set(regression.impact.UI_CHECKS))
            (root / "1-browser/run.log").write_text("changed\nPASS")
            with self.assertRaises(ValueError):
                regression.ui_logs(file, "b")
            (root / "1-browser/run.log").write_text("1 passed\nPASS")
            final = dict(old, phase="final", stage="s", commit="commit", runs={})
            key = "a"*32
            (root / key).mkdir()
            path = root / key / "evidence.json"
            regression.save(path, final)
            previous = dict(stage=("s", old), final=(key, final), receipt={"stage": "hash"})
            regression.save(root / "retry-source.json", previous["receipt"])
            with patch.object(regression, "assess", return_value="PASS"), patch.object(
                    regression, "git", side_effect=["commit", "ui/runtime/src/app.ts"]):
                regression.retry_origin(root, previous, new, {}, file)
            with patch.object(regression, "assess", return_value="PASS"), patch.object(
                    regression, "git", side_effect=["commit", "ui/runtime/src/app.ts"]):
                with self.assertRaises(ValueError):
                    regression.retry_origin(root, dict(previous, stage=("s", dict(old, ui_repeat=True))), new, {}, file)
            self.assertEqual(new["runs"], old["runs"])
            self.assertEqual(new["tree"], "b")
            target = {}
            regression.reuse_final(root, new, target)
            self.assertEqual(target["reused_from"], key)
            path.write_text("{}")
            with self.assertRaises(ValueError):
                regression.reuse_final(root, new, {})
            proof["checks"]["browser"] = "FAIL"
            file.write_text(json.dumps(proof))
            with self.assertRaises(ValueError):
                regression.ui_logs(file, "b")

    def test_reused_baseline_dashboard_needs_no_duplicate_metrics(self):
        with tempfile.TemporaryDirectory() as folder:
            root = Path(folder).resolve()
            report = dict(phase="baseline", status="PASS", tree="a"*40, reused_from="previous",
                          runs={"baseline": dict(cases={"A": "PASS"}, elapsed_ms=30)})
            regression.publish(root, report)
            self.assertIn("기존 검사 원본 재사용", (root / "index.html").read_text(encoding="utf-8"))
            summary = regression.metrics.read_run(root / "statistics.json")
            self.assertEqual((summary["reused"], summary["executed"], summary["elapsed_ms"]), (1, 0, 0))
