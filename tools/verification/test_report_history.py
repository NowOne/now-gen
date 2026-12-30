"""이슈별 입력 없이 Git에 통합된 보고서만 읽는다."""
import hashlib
import subprocess

from test_report_pilot import PilotCase


class HistoryTest(PilotCase):
    report = "aiworks/report/2026_12/task_m6_12_report.md"

    def git(self, *args):
        return subprocess.check_output(["git", "-c", "user.name=sample", "-c", "user.email=test@example.org",
                                        *args], cwd=self.root, env=self.env, encoding="utf-8").strip()

    def commit(self, minute, path, text):
        self.env.update(GIT_AUTHOR_DATE=f"2026-12-20T10:{minute}:00+09:00",
                        GIT_COMMITTER_DATE=f"2026-12-20T10:{minute}:00+09:00")
        file = self.root / path
        file.parent.mkdir(parents=True, exist_ok=True)
        file.write_text(text, encoding="utf-8")
        self.git("add", path)
        self.git("commit", "-qm", "sample")
        return self.git("rev-parse", "HEAD")

    def setUp(self):
        super().setUp()
        self.base = self.commit("00", "README.md", "base")
        self.branch = self.git("branch", "--show-current")
        self.git("switch", "-qc", "task")
        self.head = self.commit("01", "aiworks/plans/2026_12/task_m6_12.md", "a b c")
        self.tree = self.git("rev-parse", "HEAD^{tree}")
        self.proof = ("## 검증 1회차 · FINAL\n- 판정 FAIL\n## 검증 2회차 · FINAL\n"
                      f"- 검증 HEAD {self.head} · 트리 {self.tree}\n- 판정 PASS\n")

    def test_on_demand_history(self):
        digest = hashlib.sha256(b"auto\n").hexdigest()
        block = f"<!-- waterfall:checks {digest} -->\nauto\n<!-- /waterfall:checks -->\n"
        self.commit("02", self.report, "data\n" + block + self.proof)
        self.git("switch", "-q", self.branch)
        self.commit("03", "aiworks/report/2026_12/task_m0_202612201212_report.md", "internal")
        self.git("merge", "--no-ff", "-qm", "integrate", "task")
        self.commit("04", self.report, "later approval notes")
        text = self.cli("history", "--base", self.base)
        self.assertIn("보고서 1건", text)
        self.assertIn("m6/#12", text)
        self.assertIn("검증→보고 60초", text)
        self.assertIn("보고→통합 60초", text)
        self.assertIn("FINAL PASS", text)
        self.assertIn("실패 1", text)
        self.assertIn(f"계획 3자 · 보고서 {4 + len(''.join(self.proof.split()))}자", text)
        self.assertEqual(self.git("status", "--porcelain"), "")
        self.assertFalse((self.root / ".git/p4-observations").exists())
        self.assertIn("보고서 0건", self.cli("history", "--base", "HEAD"))

    def test_no_merge_time_and_missing_fields(self):
        self.commit("02", self.report, "manual\n<!-- waterfall:checks invalid -->")
        self.commit("03", self.report.replace("_12_report", "_13_report"), "light")
        text = self.cli("history", "--base", self.base)
        self.assertIn("보고서 2건", text)
        self.assertIn("계획 3자 · 보고서 NA", text)
        self.assertIn("계획 NA · 보고서 5자", text)
        self.assertIn("보고→통합 NA", text)
        self.assertIn("FINAL NA", text)
        self.cli("history", "--base", "invalid-revision", ok=False)

    def test_followup_heading_is_not_a_verification_attempt(self):
        self.commit("02", self.report, self.proof + "## 검증 범위와 최종 승인\n")
        self.assertIn("FINAL PASS", self.cli("history", "--base", self.base))

    def test_ambiguous_report_commit_has_no_timing(self):
        self.commit("02", self.report, self.proof)
        self.commit("03", "extra.md", "extra changes")
        self.git("switch", "-q", self.branch)
        self.git("merge", "--no-ff", "-qm", "integrate", "task")
        text = self.cli("history", "--base", self.base)
        self.assertIn("검증→보고 NA · 보고→통합 NA", text)
        self.assertNotIn("FINAL PASS", text)

    def test_do_not_credit_stale_or_broken_pass(self):
        self.commit("02", self.report, self.proof.replace(self.tree, "0" * 40))
        self.commit("03", self.report.replace("_12_report", "_14_report"),
                    self.proof + "## 검증 3회차 · FINAL\n- 판정 BLOCKED\n")
        text = self.cli("history", "--base", self.base)
        self.assertNotIn("FINAL PASS", text)
        self.assertIn("FINAL BLOCKED", text)
        self.assertIn("검증→보고 NA", text)
