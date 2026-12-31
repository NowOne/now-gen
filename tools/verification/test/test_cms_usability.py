"""사용성 집계의 누락·경계·오게시 검증용 가상 입력이다."""
import csv
import importlib.util
import tempfile
import unittest
from pathlib import Path

spec = importlib.util.spec_from_file_location("usability", Path(__file__).parents[1] / "cms-usability.py")
app = importlib.util.module_from_spec(spec)
spec.loader.exec_module(app)


class UsabilityTest(unittest.TestCase):
    def setUp(self):
        self.rows = list(app.assignments(3, 3, 1))
        for row in self.rows:
            row.update(기기="PC", 입력방식="키보드", 결과="무도움완료", 소요초="10",
                       조작수="1", 예상독자=app.AUDIENCE.get(row["과업"], ""))
            row.update(dict.fromkeys(app.COUNTS, "0"))

    def test_empty_forms_are_not_observations(self):
        with tempfile.TemporaryDirectory() as tmp:
            path = Path(tmp) / "관찰.csv"
            app.create(path, 3, 5, 2)
            with self.assertRaises(FileExistsError):
                app.create(path, 3, 5, 2)
            with path.open(encoding="utf-8-sig", newline="") as src:
                rows = list(csv.DictReader(src))
            self.assertEqual(45, len(rows))
            result = app.report(rows)
            self.assertEqual(2, result["회차"])
            self.assertEqual(15, result["직원"]["미입력"])
            self.assertIsNone(result["직원"]["무도움완료율(%)"])
            self.assertIsNone(result["운영자"]["입력유실"])
            self.assertEqual("자료미비", result["운영자"]["판정"])

    def test_help_give_up_and_missing_measurements(self):
        self.rows[0].update(결과="도움요청", 막힌지점="범위")
        self.rows[1].update(결과="포기", 막힌지점="버튼")
        self.rows[-1]["오게시"] = ""
        result = app.report(self.rows)
        staff = result["직원"]
        self.assertEqual((13, 15, 86.67), (staff["무도움완료"], staff["배정"], staff["무도움완료율(%)"]))
        self.assertEqual("미달", staff["판정"])
        self.assertEqual(1, staff["도움요청"])
        self.assertEqual(1, staff["포기"])
        self.assertEqual("자료미비", result["운영자"]["판정"])

    def test_time_and_clicks_are_separate_from_completion(self):
        self.rows[15]["소요초"] = "60"
        self.rows[21]["소요초"] = "61.5"
        self.rows[-1]["조작수"] = "3"
        result = app.report(self.rows)
        post = result["운영자"]["과업별"]["공지 게시"]
        self.assertEqual((60, 61.5, 1), (post["중앙값초"], post["최장초"], post["목표초과"]))
        self.assertEqual(100, result["운영자"]["무도움완료율(%)"])
        self.assertEqual(2, result["운영자"]["목표초과"])
        self.assertEqual("미달", result["운영자"]["판정"])
        self.assertEqual("충족", result["직원"]["판정"])

    def test_wrong_audience_and_incidents_cannot_pass(self):
        self.rows[0].update(예상독자="소속부서", 오게시="1")
        self.rows[15]["입력유실"] = "1"
        result = app.report(self.rows)
        self.assertEqual(1, result["직원"]["독자오인"])
        self.assertEqual(14, result["직원"]["무도움완료"])
        for role in ("직원", "운영자"):
            self.assertEqual("미달", result[role]["판정"])

    def test_threshold_and_abandoned_before_post(self):
        rows = list(app.assignments(4, 3, 1))
        for row in rows:
            row.update(기기="PC", 입력방식="키보드", 결과="무도움완료", 소요초="8",
                       조작수="1", 예상독자=app.AUDIENCE.get(row["과업"], ""))
            row.update(dict.fromkeys(app.COUNTS, "0"))
        rows[0].update(결과="포기", 예상독자="해당없음", 조작수="0")
        rows[1].update(결과="도움요청", 예상독자="사내전체")
        staff = app.report(rows)["직원"]
        self.assertEqual(1, staff["독자오인"])
        self.assertEqual(90, staff["무도움완료율(%)"])
        self.assertEqual("충족", staff["판정"])

    def test_rejects_invalid_or_mixed_samples(self):
        for n in (2, 6):
            with self.assertRaises(ValueError):
                list(app.assignments(n, 3, 1))
        for bad in (self.rows[:-1], self.rows[5:], self.rows + self.rows[:1]):
            with self.assertRaises(ValueError):
                app.report(bad)
        for field, invalid in (("소요초", "NaN"), ("회차", "2"), ("오게시", "-1"),
                               ("결과", "성공"), ("후보SHA256", "abc"), ("참여자", "실명")):
            with self.subTest(field=field), self.assertRaises(ValueError):
                app.report([{**self.rows[0], field: invalid}, *self.rows[1:]])


if __name__ == "__main__":
    unittest.main()
