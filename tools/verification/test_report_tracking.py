"""임시 Git 저장소에서 승인·검증 연결과 관측 누적을 확인한다."""
import json
import subprocess

from test_report_pilot import PilotCase


class ApprovalCase(PilotCase):
    issue = "github:sample/test#52"
    report = "aiworks/report/2026_12/task_m6_52_report.md"

    def git(self, *args):
        return subprocess.check_output(["git", "-c", "user.name=sample", "-c", "user.email=test@example.org",
                                        *args], cwd=self.root, env=self.env, encoding="utf-8").strip()

    def setUp(self):
        super().setUp()
        plan = self.root / "aiworks/plans/2026_12/task_m6_52.md"
        plan.parent.mkdir(parents=True)
        plan.write_text("plan")
        self.git("add", ".")
        self.git("commit", "-qm", "plan")
        head = self.git("rev-parse", "HEAD")
        tree = self.git("rev-parse", "HEAD^{tree}")
        self.proof = f"## 검증 1회차 · FINAL\n- 검증 HEAD {head} · 트리 {tree}\n- 판정 PASS\n"
        self.path = self.root / self.report
        self.path.parent.mkdir(parents=True)
        self.approved = self.commit_report(self.proof)
        self.approval = f"FINAL_APPROVED {self.approved[:9]}, integrated"
        self.state = self.root / "aiworks/.scratch/workflow/state/task_github_52.md"
        self.state.parent.mkdir(parents=True)
        self.data = dict(provider="github", project="sample/test", issue=52, milestone="m6", risk="HIGH",
                         workflow=dict(state="FINAL_APPROVED", hold="NONE", mode="BATCH"),
                         approvals=dict(initial="APPROVED", final_report="APPROVED"),
                         verification=dict(attempt=1, result="PASS", head_commit=head, verified_commit=head,
                                           scope="FINAL", candidate_tree=tree, report=self.report, verifier="reviewer"))
        self.write_state()

    def commit_report(self, text):
        self.path.write_text(text, encoding="utf-8")
        self.git("add", self.report)
        self.git("commit", "-qm", "report")
        return self.git("rev-parse", "HEAD")

    def write_state(self):
        self.state.write_text("---\n" + json.dumps(self.data) + "\n---\n" + self.approval, encoding="utf-8")


class ApprovalTest(ApprovalCase):
    def test_final_format_before_and_after_approval(self):
        from quality.verification_report import latest_final, validate_report

        attempt, head, tree = latest_final(self.proof)
        text = self.proof + "## 검증 범위와 최종 승인\n"
        validate_report(text, attempt, head, tree)
        with self.assertRaises(ValueError):
            validate_report(text, attempt + 1, head, tree)
        for bad in (self.proof.replace("PASS", "PASS 근거 확인"),
                    self.proof.replace(" · 트리", "\n- 트리"), self.proof + "## 검증 2회차 · FINAL\n"):
            with self.subTest(report=bad), self.assertRaises(ValueError):
                validate_report(bad, attempt, head, tree)

    def test_check_without_observations_is_read_only(self):
        proof = json.loads(self.cli("check", self.issue))
        self.assertEqual(proof["approved_commit"], self.approved)
        self.assertNotIn("problems", proof)
        self.assertFalse((self.root / ".git/p4-observations").exists())
        self.cli("check", "github:other/test#52", ok=False)
        self.cli("link", self.issue, "--approved", self.approved, "--reviewed", ok=False)
        for obj, field, invalid in [(self.data["approvals"], "final_report", "PENDING"),
                                    (self.data["workflow"], "hold", "BLOCKED"),
                                    (self.data["verification"], "candidate_tree", "e"*40),
                                    (self.data["verification"], "result", "FAIL")]:
            old = obj[field]
            obj[field] = invalid
            self.write_state()
            self.cli("check", self.issue, ok=False)
            obj[field] = old
        self.approval = "FINAL_APPROVED"
        self.write_state()
        self.cli("check", self.issue, ok=False)

    def test_incomplete_measurement_cannot_fall_back_to_approval(self):
        self.cli("start", self.issue, "ui", "FULL", "HIGH", "BATCH", "pilot", "3")
        self.cli("check", self.issue, ok=False)


class EvidenceTest(ApprovalCase):
    def setUp(self):
        super().setUp()
        self.cli("start", self.issue, "ui", "FULL", "HIGH", "BATCH", "pilot", "3")
        self.cli("finish", self.issue, self.report)
        self.link = ["link", self.issue, "--approved", self.approved]

    def test_shared_review_and_retry(self):
        self.cli("check", self.issue, ok=False)
        self.cli(*self.link, ok=False)
        self.cli(*self.link, "--reviewed")
        self.cli(*self.link, "--reviewed")
        self.cli(*self.link, "--problem", "오판", ok=False)
        self.cli("check", self.issue)
        other = self.root / "other"
        self.git("worktree", "add", "--detach", str(other))
        self.root = other
        self.assertIn("품질 확인 (독립)", self.cli("evaluate"))
        self.cli("check", self.issue)
        self.data["verification"]["result"] = "FAIL"
        self.write_state()
        self.cli("check", self.issue, ok=False)

    def test_approval_must_match_recorded_commit(self):
        changed = self.commit_report(self.proof + "changed body\n")
        self.cli("link", self.issue, "--approved", changed, "--reviewed", ok=False)
        for invalid in ("", "FINAL_APPROVED unknown", self.approval + "\nFINAL_APPROVED"):
            self.approval = invalid
            self.write_state()
            self.cli(*self.link, "--reviewed", ok=False)
        self.approval = f"FINAL_APPROVED {self.approved}"
        self.write_state()
        proof = json.loads(self.cli("link", self.issue, "--reviewed"))
        self.assertEqual(proof["approved_commit"], self.approved)
        self.approval = f"FINAL_APPROVED {changed}"
        self.write_state()
        self.cli("check", self.issue, ok=False)

    def test_non_report_change_invalidates_approval_target(self):
        (self.root / "extra").write_text("outside report")
        self.git("add", "extra")
        changed = self.commit_report(self.proof + "approval\n")
        self.approval = f"FINAL_APPROVED {changed}"
        self.write_state()
        self.cli("link", self.issue, "--approved", changed, "--reviewed", ok=False)
        self.cli("check", self.issue, ok=False)

    def test_unapproved_mismatch_or_stale(self):
        for obj, field, bad in [(self.data, "project", "another/test"),
                                (self.data["approvals"], "final_report", "PENDING"),
                                (self.data["verification"], "candidate_tree", "f"*40),
                                (self.data["verification"], "report", self.report.replace("52", "53")),
                                (self.data["verification"], "attempt", 2)]:
            prior = obj[field]
            obj[field] = bad
            self.write_state()
            self.cli(*self.link, "--reviewed", ok=False)
            obj[field] = prior
        self.write_state()
        self.path.write_text("changed")
        self.cli(*self.link, "--reviewed", ok=False)
        fail = self.commit_report(self.proof + "## 검증 2회차 · FINAL\n- 판정 FAIL\n")
        self.approval = f"FINAL_APPROVED {fail}"
        self.write_state()
        self.cli("link", self.issue, "--approved", fail, "--reviewed", ok=False)
        self.approval = f"FINAL_APPROVED {self.approved}"
        self.write_state()
        self.cli(*self.link, "--reviewed", ok=False)
        self.assertIn("품질 근거 대기", self.cli("evaluate"))

    def test_issue_warning(self):
        self.cli(*self.link, "--problem", "검사 누락")
        self.cli("check", self.issue, ok=False)
        self.assertIn("자동 쓰기 중단", self.cli("evaluate"))


class ObservationTest(PilotCase):
    issue = "gitlab:sample/test#8"

    def setUp(self):
        super().setUp()
        self.cli("start", self.issue, "ui", "LIGHT", "LOW", "INTERACTIVE", "manual", "1",
                 "--at", "2026-12-20T11:00:00+09:00")
        self.report = self.root / "task_m2_8_report.md"
        self.report.write_text("report")
        self.finish = ["finish", self.issue, str(self.report), "--at", "2026-12-20T11:01:00+09:00"]
        self.observe = ["observe", self.issue]

    def test_accumulate_and_finalize(self):
        self.assertIn("미관측", self.cli("status", self.issue))
        event = [*self.observe, "plan", "--editing", "10", "--copies", "0"]
        self.cli(*event)
        self.cli(*event)
        self.cli(*self.observe, "plan", "--editing", "30", ok=False)
        self.cli(*self.observe, "verify-1", "--editing", "8", "--copies", "2")
        self.cli(*self.finish, "--observed", "editing", "copies", "--wait", "45", ok=False)
        self.cli(*self.finish, "--copies", "2", "--observed", "copies", ok=False)
        row = json.loads(self.cli(*self.finish, "--observed", "editing", "copies", "--wait", "5"))
        self.assertEqual((row["editing_s"], row["copies"], row["active_s"]), (18, 2, 55))
        self.assertIn("active_s=55", self.cli("status", self.issue))
        self.cli(*self.observe, "late", "--editing", "1", ok=False)

    def test_partial_totals_require_confirmation(self):
        self.cli(*self.observe, "report", "--copies", "0", "--editing", "8")
        self.assertIn("미확정", self.cli("status", self.issue))
        row = json.loads(self.cli(*self.finish, "--observed", "copies"))
        self.assertIsNone(row["editing_s"])
        self.assertEqual(row["copies"], 0)
        self.assertIn("active_s=NA", self.cli("status", self.issue))

    def test_legacy_and_lock(self):
        legacy = self.root / "aiworks/.scratch/r4-evidence.json"
        legacy.parent.mkdir(parents=True)
        original = json.dumps({self.issue: dict(approval="approval", verification="self check",
                                                 kind="self", problems=[])})
        legacy.write_text(original)
        start = next((self.root / ".git/p4-observations").glob("*.start.json"))
        lock = start.with_suffix("").with_suffix(".lock")
        lock.touch()
        self.cli(*self.observe, "test", "--copies", "0", ok=False)
        self.cli(*self.finish, ok=False)
        self.assertTrue(lock.exists())
        lock.unlink()
        self.cli(*self.finish)
        self.cli("check", self.issue)
        self.assertIn("품질 확인 (자체)", self.cli("evaluate"))
        self.assertEqual(legacy.read_text(), original)

    def test_invalid_or_missing(self):
        self.cli(*self.observe, "plan", ok=False)
        self.cli(*self.observe, "plan", "--copies", "-1", ok=False)
        self.cli(*self.observe, "../plan", "--editing", "0", ok=False)
        self.cli("observe", "gitlab:sample/test#9", "plan", "--copies", "0", ok=False)
        self.cli(*self.finish, "--observed", "copies", ok=False)
        self.cli(*self.observe, "plan", "--editing", "3")
        self.cli(*self.finish, "--editing", "1", ok=False)
        row = json.loads(self.cli(*self.finish, "--copies", "0", "--editing", "5"))
        self.assertEqual(row["editing_s"], 5)
