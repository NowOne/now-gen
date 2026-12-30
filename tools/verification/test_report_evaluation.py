"""R4 평가는 합성 표본으로 계산식과 판정의 경계를 확인한다."""
import unittest

import report_evaluation as ev


def sample(i, **updates):
    row = dict(issue=f"github:org/repo#{i}", area=ev.AREAS[(i - 1) // 4], tier="STANDARD",
               risk="MEDIUM", mode="INTERACTIVE", conditions=4, group="manual" if i % 2 else "pilot",
               started=f"2026-12-01T00:{i:02}:00+00:00", finished=f"2026-12-01T01:{i:02}:00+00:00",
               plan_chars=20, report_chars=80 if i % 2 else 30, copies=5 if i % 2 else 1,
               active_s=100 if i % 2 else 80, editing_s=None)
    return dict(row, **updates)


class EvaluationTest(unittest.TestCase):
    def setUp(self):
        self.rows = [sample(i) for i in range(1, 13)]
        self.evidence = {r["issue"]: dict(approval="approval ref", verification="FINAL ref",
                                          kind="independent", problems=[])
                         for r in self.rows}

    def test_r7_progress_uses_only_complete_selected_pairs(self):
        self.rows[1]["copies"] = None
        self.evidence[self.rows[3]["issue"]]["verification"] = ""
        text = ev.summary(self.rows, self.evidence)
        self.assertIn("R7 · 지표 완비 5/6쌍 · 품질까지 확인 4/6쌍", text)
        self.assertIn("ui 2/2쌍 · 종료 수동 2건 / 시범 2건 · 지표 완비 1쌍 · 부족 1쌍", text)
        self.assertIn("수동 github:org/repo#1 / 시범 github:org/repo#4", text)
        self.assertIn("시범 후보 필요 · github:org/repo#3 · STANDARD MEDIUM INTERACTIVE · 조건 4개", text)
        self.assertNotIn("수동 후보 필요", text)
        self.assertEqual(text, ev.summary(self.rows[::-1], self.evidence))

    def test_r7_pending_and_incomplete_do_not_create_candidates(self):
        rows = [sample(1, finished=None), sample(2, copies=None), sample(3, area="other"),
                sample(4, copies=None, conditions=6)]
        text = ev.summary(rows, {})
        self.assertIn("ui 0/2쌍 · 종료 수동 0건 / 시범 2건 · 지표 완비 0쌍 · 부족 2쌍", text)
        self.assertNotIn("후보 필요", text)
        self.assertIn("backend 0/2쌍 · 종료 수동 0건 / 시범 0건", text)
        self.assertIn("R7 · 지표 완비 0/6쌍", ev.summary([], {}))

    def test_r7_quota_quality_and_zero_baseline(self):
        extra = sample(2, issue="github:org/repo#20", conditions=9)
        proof = dict(self.evidence[self.rows[1]["issue"]])
        evidence = {**self.evidence, extra["issue"]: proof}
        text = ev.summary([extra, *self.rows], evidence)
        self.assertIn("품질까지 확인 6/6쌍", text)
        self.assertNotIn("후보 필요", text)
        self.assertIn("수동 후보 필요 · github:org/repo#20", ev.summary([extra], {extra["issue"]: proof}))
        self.assertNotIn("후보 필요", ev.summary([extra], {}))
        for row in self.rows:
            row["copies"] = 0
        self.assertIn("수동 전사 합계가 0", ev.summary(self.rows, self.evidence))
        proof["problems"] = ["오판"]
        self.assertNotIn("후보 필요", ev.summary([extra, self.rows[0]], {
            extra["issue"]: proof, self.rows[0]["issue"]: self.evidence[self.rows[0]["issue"]]}))

    def test_targets_and_formulas(self):
        self.rows[1].update(report_chars=10, active_s=100, copies=2)
        self.rows[3].update(report_chars=70, active_s=60, copies=0)
        self.rows[0]["copies"] = 10
        self.rows[2]["copies"] = 0
        result = ev.evaluate(self.rows[::-1], self.evidence)
        self.assertEqual(result["status"], "목표 충족")
        self.assertEqual([m["rate"] for m in result["metrics"]], [50, 80, 20])
        self.assertEqual(result, ev.evaluate(self.rows, self.evidence))
        self.rows[1]["copies"] = 3
        self.assertEqual(ev.evaluate(self.rows, self.evidence)["status"], "목표 미달")

    def test_no_reuse_and_exact_match(self):
        for field, value in (("area", "backend"), ("mode", "BATCH"), ("conditions", 3),
                             ("group", "manual"), ("tier", "LIGHT"), ("risk", "LOW")):
            with self.subTest(field=field):
                second = sample(2, **{field: value})
                self.assertFalse(ev.evaluate([sample(1), second], {})["pairs"])
        result = ev.evaluate(self.rows[:3], {})
        self.assertEqual(len(result["pairs"]), 1)
        self.assertEqual(result["pairs"][0][0]["issue"], sample(1)["issue"])
        with self.assertRaises(ValueError):
            ev.evaluate([sample(1), sample(1)], {})
        with self.assertRaises(ValueError):
            ev.evaluate([sample(1), sample(2, issue="github:org/other#2")], {})

    def test_unobserved_zero_and_in_progress(self):
        self.assertFalse(ev.evaluate([sample(1), sample(2, finished=None)], {})["pairs"])
        self.assertFalse(ev.evaluate([], {})["pairs"])
        self.rows[1].update(copies=None, active_s=None)
        result = ev.evaluate(self.rows, self.evidence)
        self.assertEqual(result["status"], "측정 대기")
        self.assertEqual([m["count"] for m in result["metrics"]], [6, 5, 5])
        for r in self.rows:
            r.update(copies=0, active_s=0 if r["group"] == "manual" else 10)
        result = ev.evaluate(self.rows, self.evidence)
        self.assertIsNone(result["metrics"][1]["rate"])
        self.assertEqual(result["metrics"][1]["delta"], 0)
        self.assertEqual(result["metrics"][2]["count"], 0)
        self.assertIn("수동-시범 -10초", ev.summary(self.rows, self.evidence))
        self.assertEqual(result["status"], "측정 대기")

    def test_more_data_fills_missing_slots(self):
        self.rows[1]["copies"] = None
        extra = dict(sample(2), issue="github:org/repo#20", started="2026-12-02T00:00:00+00:00")
        self.rows.append(extra)
        self.evidence[extra["issue"]] = self.evidence[self.rows[1]["issue"]]
        result = ev.evaluate(self.rows, self.evidence)
        self.assertEqual(result["status"], "목표 충족")
        selected = [r["issue"] for pair in result["pairs"] for r in pair]
        self.assertNotIn(self.rows[1]["issue"], selected)
        self.assertEqual(len(set(selected)), 12)

    def test_invalid_numbers_do_not_count(self):
        for field, value in (("conditions", None), ("copies", -1), ("active_s", True), ("report_chars", 0)):
            with self.subTest(field=field), self.assertRaises(ValueError):
                ev.evaluate([sample(1, **{field: value})], {})

    def test_area_quota(self):
        for row in self.rows:
            row["area"] = "ui"
        self.assertEqual(ev.evaluate(self.rows, self.evidence)["status"], "측정 대기")

    def test_quality_is_separate(self):
        self.assertEqual(ev.evaluate(self.rows, {})["status"], "품질 근거 대기")
        proof = self.evidence[self.rows[0]["issue"]]
        proof["kind"] = "self"
        self.assertEqual(ev.evaluate(self.rows, self.evidence)["status"], "품질 근거 대기")
        self.assertEqual(ev.quality(sample(1, risk="LOW"), proof), "확인")
        proof["kind"] = "independent"
        self.assertEqual(ev.quality(sample(1, risk="LOW"), proof), "근거 대기")
        proof["verification"] = ""
        self.assertEqual(ev.evaluate(self.rows, self.evidence)["status"], "품질 근거 대기")
        proof["problems"] = ["검사 누락"]
        single = {self.rows[0]["issue"]: proof}
        self.assertEqual(ev.evaluate(self.rows[:1], single)["status"], "자동 쓰기 중단")
        with self.assertRaises(ValueError):
            ev.evaluate(self.rows[:1], self.evidence)
        proof["problems"] = ["unknown"]
        with self.assertRaises(ValueError):
            ev.evaluate(self.rows, self.evidence)
