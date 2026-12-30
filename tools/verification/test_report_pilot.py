"""P4 이슈별 관측 기록의 수명과 미관측값."""
from pathlib import Path
import subprocess
import csv
import os
import sys
import tempfile
import unittest


class PilotCase(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)
        self.env = {k: v for k, v in os.environ.items() if k not in ("GIT_DIR", "GIT_WORK_TREE", "GIT_INDEX_FILE", "GIT_COMMON_DIR")}
        self.env["PYTHONIOENCODING"] = "utf-8"
        subprocess.run(["git", "init", "-q"], cwd=self.root, env=self.env, check=True)

    def cli(self, *args, ok=True):
        path = Path(__file__).resolve().with_name("report_pilot.py")
        result = subprocess.run([sys.executable, "-B", str(path), *args], cwd=self.root, env=self.env, capture_output=True)
        self.assertEqual(result.returncode == 0, ok, result.stderr)
        return result.stdout.decode("utf-8")


class PilotTest(PilotCase):
    def test_read_only_evaluation(self):
        issue = "github:sample/test#52"
        self.cli("start", issue, "ui", "FULL", "HIGH", "BATCH", "pilot")
        folder = self.root / ".git/p4-observations"
        before = {p: p.read_bytes() for p in folder.iterdir()}
        text = self.cli("evaluate")
        self.assertIn("진행 중 1건", text)
        self.assertIn("측정 대기", text)
        self.assertEqual(before, {p: p.read_bytes() for p in folder.iterdir()})
        self.assertIn("NA", self.cli("list"))
        self.cli("evaluate", "--project", "github:other/project", ok=False)
        proof = self.root / "reviews.json"
        proof.write_text('{"github:sample/test#52":{"problems":["기록 손실"]}}', encoding="utf-8")
        text = self.cli("evaluate", "--project", "github:sample/test", "--evidence", str(proof))
        self.assertIn("자동 쓰기 중단", text)
        self.assertEqual(before, {p: p.read_bytes() for p in folder.iterdir()})

    def test_start(self):
        self.cli("start", "github:NowOne/now-msa#364", "ui", "FULL", "HIGH", "BATCH", "pilot", "3")
        self.assertIn("github:NowOne/now-msa#364", self.cli("list"))

    def test_resume_finish_and_other_worktree(self):
        from report_update import prepare
        issue = "github:NowOne/now-msa#364"
        args = ["start", issue, "ui", "FULL", "HIGH", "BATCH", "pilot", "3"]
        self.cli(*args, "--at", "2026-12-20T11:00:00+09:00")
        self.cli(*args)
        name = "aiworks/report/2026_12/task_m6_364_report.md"
        plan = self.root / "aiworks/plans/2026_12/task_m6_364.md"
        plan.parent.mkdir(parents=True)
        plan.write_text("abc", encoding="utf8")
        change = prepare(self.root.resolve(), name, "data " * 50)
        block = change.after.decode().split("<!-- waterfall:checks")[1]
        change.path.parent.mkdir(parents=True)
        change.path.write_text("가 나\n<!-- waterfall:checks" + block, encoding="utf8")
        end = ["finish", issue, name, "--at", "2026-12-20T11:05:00+09:00"]
        self.cli(*end, "--wait", "301", ok=False)
        self.cli(*end, "--wait", "30", "--copies", "0")
        self.cli(*end, ok=False)
        git = ["git", "-c", "user.name=sample", "-c", "user.email=sample@example.org"]
        subprocess.run(git + ["commit", "--allow-empty", "--no-gpg-sign", "-qm", "sample"],
                       cwd=self.root, env=self.env, check=True)
        subprocess.run(git + ["worktree", "add", "-q", "--detach", "linked", "HEAD"],
                       cwd=self.root, env=self.env, check=True)
        self.root = self.root / "linked"
        rows = list(csv.DictReader(self.cli("list").splitlines()))
        self.assertEqual(len(rows), 1)
        self.assertEqual([rows[0][k] for k in ("plan_chars", "report_chars", "active_s", "copies", "editing_s")],
                         ["3", "2", "270", "0", "NA"])

    def test_light_unknown_and_multiple_issues(self):
        for i in (1, 2):
            issue = f"gitlab:group/repo#{i}"
            self.cli("start", issue, "other", "LIGHT", "LOW", "INTERACTIVE", "manual", "1")
            report = self.root / f"task_m1_{i}_report.md"
            report.write_text("abc", encoding="utf8")
            self.cli("finish", issue, str(report))
        rows = list(csv.DictReader(self.cli("list").splitlines()))
        self.assertEqual(len(rows), 2)
        self.assertEqual(rows[0]["active_s"], "NA")

    def test_allowed_combinations(self):
        cases = (("LIGHT", "LOW"), ("LIGHT", "MEDIUM"), ("STANDARD", "LOW"),
                 ("STANDARD", "MEDIUM"), ("FULL", "HIGH"), ("FULL", "CRITICAL"))
        for i, (tier, risk) in enumerate(cases, 1):
            for j, mode in enumerate(("INTERACTIVE", "BATCH")):
                with self.subTest(tier=tier, risk=risk, mode=mode):
                    allowed = mode == "INTERACTIVE" or (tier, risk) in {("STANDARD", "MEDIUM"), ("FULL", "HIGH")}
                    self.cli("start", f"github:sample/test#{10*i+j}", "ui", tier, risk, mode, "pilot", "1",
                             ok=allowed)
        self.assertEqual(len(list(csv.DictReader(self.cli("list").splitlines()))), 8)

    def test_late_count_and_approved_change(self):
        import json
        issue = "github:sample/test#37"
        args = ["start", issue, "ui", "LIGHT", "LOW", "INTERACTIVE", "pilot"]
        first = json.loads(self.cli(*args, "--at", "2026-12-20T10:00:00+09:00"))
        self.assertIsNone(first["conditions"])
        report = self.root / "task_m1_37_report.md"
        report.write_text("sample", encoding="utf8")
        end = ["finish", issue, str(report), "--at", "2026-12-20T10:10:00+09:00"]
        self.cli(*end, ok=False)
        self.cli(*args, "2")
        self.cli(*args)
        self.cli(*args, "3", ok=False)
        self.cli(*args, "3", "--change", " ", ok=False)
        changed = json.loads(self.cli(*args, "3", "--change", "승인 기록 2"))
        self.assertEqual(changed["reason"], "승인 기록 2")
        final = json.loads(self.cli(*end))
        self.assertEqual((final["conditions"], final["elapsed_s"]), (3, 600))
        self.assertEqual(final["started"], first["started"])
        self.cli(*args, "4", "--change", "승인 기록 3", ok=False)
        self.assertEqual(len(list(csv.DictReader(self.cli("list").splitlines()))), 1)
        history = list((self.root / ".git/p4-observations").glob("*.scope.json"))
        self.assertEqual([json.loads(p.read_text(encoding="utf8"))["conditions"] for p in sorted(history)], [2, 3])

    def test_reclassification_requires_evidence_and_keeps_start(self):
        import json
        issue = "gitlab:team/service#42"
        initial = json.loads(self.cli("start", issue, "backend", "STANDARD", "MEDIUM", "INTERACTIVE", "pilot", "2"))
        args = ["start", issue, "backend", "FULL", "HIGH", "INTERACTIVE", "pilot"]
        self.cli(*args, ok=False)
        updated = json.loads(self.cli(*args, "--change", "approved-scope-2"))
        self.assertEqual(updated["started"], initial["started"])
        self.assertEqual(updated["conditions"], 2)
        self.assertEqual(updated["reason"], "approved-scope-2")
        rows = list(csv.DictReader(self.cli("list").splitlines()))
        self.assertEqual([(r["tier"], r["risk"]) for r in rows], [("FULL", "HIGH")])
