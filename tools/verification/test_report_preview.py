"""보고서 초안의 공개 CLI와 후보 대조."""
import json
import os
import subprocess
import tempfile
from unittest.mock import patch
import sys
import unittest
from pathlib import Path


class PreviewTest(unittest.TestCase):
    def test_missing_session(self):
        result = subprocess.run([sys.executable, "-B", str(Path(__file__).with_name("report_preview.py")),
                                 "--session", "missing", "--base", "HEAD", "--plan-blob", "a"*40],
                                capture_output=True, env=dict(os.environ, PYTHONIOENCODING="utf-8"))
        self.assertNotEqual(result.returncode, 0)
        self.assertIn("미확인".encode(), result.stderr)
        self.assertEqual(result.stdout, b"")


class SessionTest(unittest.TestCase):
    def setUp(self):
        import report_preview as preview
        self.preview = preview
        self.wf = wf = preview.wf
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name).resolve()
        self.session = self.root / ".git" / "session"
        self.enterContext(patch.object(wf, "ROOT", self.root))
        for key in ("GIT_INDEX_FILE", "GIT_DIR", "GIT_WORK_TREE", "GIT_COMMON_DIR"):
            if key in os.environ:
                self.addCleanup(os.environ.__setitem__, key, os.environ.pop(key))
        wf.git("init", "-q")
        self.commit()
        self.base, self.base_tree = wf.git("rev-parse", "HEAD", "HEAD^{tree}").splitlines()
        self.plan = "aiworks/plans/2026_12/task_m1_1.md"
        self.path = self.root / self.plan
        self.path.parent.mkdir(parents=True)
        self.path.write_text("---\nmode: INTERACTIVE\n---\n", encoding="utf-8")
        self.commit()
        self.blob = wf.git("rev-parse", "HEAD:" + self.plan)
        self.keys = {p: str(i)*32 for i, p in enumerate(("baseline", "stage", "final"), 1)}
        self.build()

    def commit(self):
        self.wf.git("add", ".")
        self.wf.git("-c", "user.name=sample", "-c", "user.email=sample@example.org",
                    "commit", "-qm", "sample", "--allow-empty", "--no-gpg-sign")

    def build(self):
        wf = self.wf
        self.records = {}
        head = wf.git("rev-parse", "HEAD", "HEAD^{tree}").splitlines()
        for phase, key in self.keys.items():
            commit, tree = (self.base, self.base_tree) if phase == "baseline" else head
            record = dict(phase=phase, base=self.base, commit=commit, tree=tree,
                          risk="MEDIUM", tier="STANDARD", status="PASS", domains=["now-hr"],
                          environment=dict(os="Windows", jdk="25", gradle="9.1.0"),
                          options=[], before="input", after="input", runs={})
            if phase != "baseline":
                record["baseline"] = self.keys["baseline"]
            if phase == "final":
                record["stage"] = self.keys["stage"]
            else:
                for name, command in wf.commands(phase, ["now-hr"], "MEDIUM").items():
                    modules = ({"quality.DomainArchitectureTest/now-hr": ":now-quality"} if name == "boundaries"
                               else {cls + "/test": m for m, classes in wf.domains.bindings(["now-hr"], "gate").items()
                                     for cls in classes})
                    record["runs"][name] = dict(command=command, cases=dict.fromkeys(modules, "PASS"),
                                                modules=modules, failures={}, failed_tasks=[], exit_code=0, status="PASS")
            self.records[phase] = record
            (self.session / key).mkdir(parents=True, exist_ok=True)
            (self.session / (phase+".txt")).write_text(key, encoding="ascii")

    def write_records(self):
        for phase, item in self.records.items():
            (self.session / self.keys[phase] / "evidence.json").write_text(json.dumps(item), encoding="utf-8")

    def run_preview(self):
        self.write_records()
        return self.preview.preview(self.session, self.base, self.blob)

    def test_read_only(self):
        report = self.root / "aiworks/report/2026_12/task_m1_1_report.md"
        report.parent.mkdir(parents=True)
        report.write_text("## 검증 1회차 · FINAL\n- 판정 FAIL", encoding="utf-8")
        before = self.wf.git("status", "--porcelain")
        with patch.object(self.wf, "git", wraps=self.wf.git) as git:
            result = self.run_preview()
        lookups = [call.args for call in git.call_args_list if call.args[0] == "rev-parse"]
        self.assertEqual(sum("HEAD" in args or "HEAD^{tree}" in args for args in lookups), 1)
        self.assertIn("| stage | gate | 실행 | 0 |", result)
        self.assertIn("| stage | boundaries | 실행 | 0 | 1 |", result)
        self.assertNotIn("- 판정", result)
        self.assertEqual(before, self.wf.git("status", "--porcelain"))
        self.assertIn("FAIL", report.read_text(encoding="utf-8"))

    def test_reuse_excludes_private_paths(self):
        self.records["baseline"]["reused_from"] = "private-source"
        result = self.run_preview()
        self.assertIn("| baseline | baseline | 재사용 |", result)
        self.assertNotIn("private-source", result)

    def test_invalid_inputs(self):
        for phase, field, bad in [("stage", "runs", {}), ("final", "stage", "obsolete"),
                                  ("final", "tree", "0"*40), ("final", "commit", self.base),
                                  ("final", "status", "FAIL"), ("baseline", "tier", "LIGHT"),
                                  ("final", "baseline", "wrong"), ("final", "reused_from", "bad")]:
            with self.subTest(field=field), self.assertRaises((KeyError, ValueError)):
                with patch.dict(self.records[phase], {field: bad}):
                    if field in ("tree", "commit"):
                        self.run_preview()
                    else:
                        self.write_records()
                        records = [self.wf.latest(self.session, p) for p in self.keys]
                        self.preview.validate(self.session, self.base, records[0], records[1], records[2][1])

    def test_plan_and_worktree_drift(self):
        extra = self.root / "extra.txt"
        extra.write_text("extra", encoding="utf-8")
        with self.assertRaises(ValueError):
            self.run_preview()
        self.wf.git("add", "extra.txt")
        with self.assertRaises(ValueError):
            self.run_preview()
        self.wf.git("restore", "--staged", "extra.txt")
        extra.unlink()
        self.path.write_text("changed", encoding="utf-8")
        with self.assertRaises(ValueError):
            self.run_preview()
        self.commit()
        self.build()
        with self.assertRaises(ValueError):
            self.run_preview()

    def test_wrong_mode_and_multiple_plans(self):
        for text in ("---\nmode: AUTO\n---", "---\nmode: BATCH\nmode: BATCH\n---", "---\nmode: BATCH\n---"):
            self.path.write_text(text, encoding="utf-8")
            if text.count("mode: BATCH") == 1:
                self.path.with_name("task_m1_2.md").write_text(text, encoding="utf-8")
            self.commit()
            self.build()
            self.blob = self.wf.git("rev-parse", "HEAD:" + self.plan)
            with self.assertRaises(ValueError):
                self.run_preview()

    def test_full_candidate(self):
        wf = self.wf
        selected = ["now-hr"]
        for record in self.records.values():
            record.update(tier="FULL", risk="HIGH")
        first, step, final = self.records.values()
        modules = {cls + "/test": m for m, classes in wf.domains.bindings(selected, "full").items()
                   for cls in classes}
        full = dict(modules=modules, cases=dict.fromkeys(modules, "PASS"), failures={}, failed_tasks=[],
                    exit_code=0, status="PASS", command=wf.commands("baseline", selected, "HIGH")["baseline"])
        first["runs"]["baseline"] = full
        probe = wf.domains.REGISTRY["now-hr"]["probe"]
        case = probe["test"] + "/sample"
        probes = dict(full, modules={case: probe["module"]}, cases={case: "PASS"}, measurements={"now-hr": {}})
        final.update(python=0, trend="SINGLE", runs={"full1": dict(full), "probes": probes})
        self.assertIn("| final | full1 | 실행 |", self.run_preview())
        final["runs"]["full1"]["status"] = "MISSING"
        with self.assertRaises(ValueError):
            self.run_preview()

    def test_missing_plan(self):
        self.path.unlink()
        self.commit()
        self.build()
        with self.assertRaises(ValueError):
            self.run_preview()


    def cli(self, *extra):
        from contextlib import redirect_stdout, redirect_stderr
        from io import StringIO
        out, err = StringIO(), StringIO()
        args = ["preview", "--session", str(self.session), "--base", self.base, "--plan-blob", self.blob, *extra]
        with patch.object(sys, "argv", args), redirect_stdout(out), redirect_stderr(err):
            code = self.preview.main()
        return code, out.getvalue(), err.getvalue()

    @property
    def report(self):
        return self.root / "aiworks/report/2026_12/task_m1_1_report.md"

    def token(self):
        code, output, error = self.cli()
        self.assertEqual(code, 0, error)
        self.assertIn("--apply ", output)
        return output.split("--apply ")[-1].strip()

    def test_explicit_apply(self):
        self.write_records()
        token = self.token()
        self.assertFalse(self.report.exists())
        self.assertEqual(self.cli("--apply", token)[0], 0)
        content = self.report.read_bytes()
        self.assertIn(b"<!-- waterfall:checks", content)
        self.assertNotIn(b"- PASS", content)
        self.assertIn("변경 없음", self.cli()[1])
        self.assertEqual(self.report.read_bytes(), content)



    def test_edited_report_and_changed_session(self):
        self.write_records()
        token = self.token()
        self.records["baseline"]["reused_from"] = "private-path"
        self.write_records()
        self.assertEqual(self.cli("--apply", token)[0], 2)
        self.assertFalse(self.report.exists())
        self.assertEqual(self.cli("--apply", self.token())[0], 0)
        self.records["baseline"].pop("reused_from")
        self.write_records()
        token = self.token()
        old = self.report.read_bytes() + b"\n## approval pending\n"
        self.report.write_bytes(old)
        self.assertEqual(self.cli("--apply", token)[0], 2)
        self.assertEqual(self.report.read_bytes(), old)
        self.assertEqual(self.cli("--apply", self.token())[0], 0)
        self.assertTrue(self.report.read_bytes().endswith(b"## approval pending\n"))

    def test_report_without_markers_is_preview_only(self):
        self.write_records()
        self.report.parent.mkdir(parents=True)
        self.report.write_bytes(b"manual")
        code, text, _ = self.cli()
        self.assertEqual(code, 0)
        self.assertNotIn("--apply ", text)
        self.assertEqual(self.cli("--apply", "bad")[0], 2)
        self.assertEqual(self.report.read_bytes(), b"manual")

    def test_environment_cannot_add_verdict(self):
        for record in self.records.values():
            record["environment"]["os"] = "Windows\n## 검증 1회차 · FINAL\n- 판정 PASS"
        with self.assertRaises(ValueError):
            self.run_preview()


    def ui_run(self, kind="vitest", number=1, text="RUN v5\nTests 7 passed (7)\nDuration 1s"):
        folder = self.root / ".git" / "external"
        path = folder / f"{number}-{kind}" / "run.json"
        path.parent.mkdir(parents=True)
        log = path.with_suffix(".log")
        log.write_text(text, encoding="utf-8")
        identity = dict(commit=self.records["final"]["commit"], tree=self.records["final"]["tree"],
                        kind=kind, command=["private-command"], cwd="private-folder", inputs=None, environment="env")
        record = dict(**identity, identity=identity, status="PASS", exit_code=0, elapsed_ms=213,
                      count=self.wf.checks.validate(kind, text), sha256=self.wf.checks.digest(log))
        path.write_text(json.dumps(record), encoding="utf-8")
        return path

    def test_auto_external(self):
        self.write_records()
        path = self.ui_run()
        code, output, err = self.cli("--ui", str(path.parent.parent))
        self.assertEqual(code, 0, err)
        self.assertIn("| vitest | 실행 | 7 | 213 |", output)
        self.assertIn("| stage | gate |", output)
        self.assertNotIn("private-", output)


    def test_ui_only_default_folder(self):
        src = self.root / "ui/runtime/src/app.ts"
        src.parent.mkdir(parents=True)
        src.write_text("sample", encoding="utf-8")
        self.commit()
        self.build()
        folder = self.root / "aiworks/.scratch/task_m1_1/external"
        folder.parent.mkdir(parents=True)
        (self.root / ".git/info/exclude").write_text("aiworks/.scratch/\n", encoding="utf-8")
        self.ui_run().parent.parent.rename(folder)
        with patch.object(self.preview.wf, "ROOT", self.root):
            args = ["preview", "--base", self.base, "--plan-blob", self.blob, "--require-ui", "vitest"]
            with patch.object(sys, "argv", args), patch("sys.stdout") as out:
                self.assertEqual(self.preview.main(), 0)
                text = out.write.call_args_list[0].args[0]
                self.assertIn("| vitest | 실행 | 7 | 213 |", text)
                token = text.split("--apply ")[1].strip()
            with patch.object(sys, "argv", args + ["--apply", token]), patch("sys.stdout"):
                self.assertEqual(self.preview.main(), 0)
            self.assertIn("## UI 검사", self.report.read_text(encoding="utf-8"))
            self.assertNotIn("자체 검사 **PASS**", text)

    def test_external_missing_stale_tampered_or_failed(self):
        import report_ui
        path = self.ui_run()
        folder = path.parent.parent
        record = self.records["final"]
        def collect(*required):
            return report_ui.collect(self.wf, folder, record["commit"], record["tree"], required)
        with self.assertRaises(ValueError):
            collect("browser")
        latest = self.ui_run(number=2)
        data = json.loads(latest.read_text(encoding="utf-8"))
        for change in (dict(status="BLOCKED"), dict(tree="a"*40), dict(commit="b"*40),
                       dict(elapsed_ms=-1), dict(exit_code=1), dict(count=0)):
            latest.write_text(json.dumps(dict(data, **change)), encoding="utf-8")
            with self.subTest(change=change), self.assertRaises(ValueError):
                collect()
        latest.write_text(json.dumps(data), encoding="utf-8")
        latest.with_suffix(".log").write_text("PASS", encoding="utf-8")
        with self.assertRaises(ValueError):
            collect()

    def test_reused_vitest(self):
        import report_ui
        path = self.ui_run()
        source = json.loads(path.read_text(encoding="utf-8"))
        source["inputs"] = source["identity"]["inputs"] = "d"*64
        source["identity"].update(base=self.base, risk="MEDIUM")
        source.update(base=self.base, risk="MEDIUM")
        path.write_text(json.dumps(source), encoding="utf-8")
        latest = self.ui_run(number=2)
        data = dict(source, origin=str(path), elapsed_ms=0)
        for key in ("exit_code", "sha256"):
            del data[key]
        latest.write_text(json.dumps(data), encoding="utf-8")
        def collect():
            return report_ui.collect(self.wf, path.parent.parent, source["commit"], source["tree"], ["vitest"])
        self.assertIn("| vitest | 재사용 | 7 | 0 |", collect())
        path.with_suffix(".log").write_text("changed", encoding="utf-8")
        with self.assertRaises(ValueError):
            collect()

    def test_cannot_drop_ui_or_bypass_domain(self):
        self.write_records()
        folder = str(self.ui_run().parent.parent)
        token = self.cli("--ui", folder)[1].split("--apply ")[1].strip()
        self.assertEqual(self.cli("--ui", folder, "--apply", token)[0], 0)
        self.assertEqual(self.cli()[0], 2)
        for relative in ("ui/runtime/src/app.ts", "components/organization/application/src/Sample.java"):
            src = self.root / relative
            src.parent.mkdir(parents=True, exist_ok=True)
            src.write_text("sample", encoding="utf-8")
        self.commit()
        self.build()
        self.ui_run(number=2)
        with patch.object(sys, "argv", ["preview", "--base", self.base, "--plan-blob", self.blob, "--ui", folder]), \
                patch("sys.stderr"):
            self.assertEqual(self.preview.main(), 2)
