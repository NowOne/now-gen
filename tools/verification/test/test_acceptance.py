import sys
from pathlib import Path
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
from acceptance import aggregate, inventory, refresh, resolve


class AcceptanceTest(unittest.TestCase):
    def test_checkout_newlines_do_not_trigger_rewrites(self):
        with TemporaryDirectory() as folder:
            path = Path(folder) / "coverage.md"
            original = b"---\r\ntitle: demo\r\n---\r\nfirst\r\nsecond\r\n"
            path.write_bytes(original)
            outputs = {path: "---\r\ntitle: demo\r\n---\r\nfirst\nsecond\n"}
            with patch("acceptance.generate", return_value=(outputs, set(), ())), patch("builtins.print"):
                refresh(False)
                refresh(True)
                self.assertEqual(original, path.read_bytes())
                for change in ("first \nsecond", "first\n\nsecond", "first\nchanged"):
                    outputs[path] = original.decode().replace("first\r\nsecond", change)
                    with self.assertRaisesRegex(ValueError, "coverage.md"):
                        refresh(False)

    def test_live_script_keeps_blank_lines_after_windows_checkout(self):
        import prd
        page = "<main>PRD</main></body>"
        guide = "<!-- PRD:BEGIN -->panel<!-- PRD:END -->\n\n</body>"
        expected = prd.live_pages(page, guide)
        saved = expected[prd.MANUAL / "now-gen.html"]
        for newline in ("\n", "\r\n"):
            actual = prd.live_pages(page, saved.replace("\n", newline))
            self.assertEqual(expected, {p: text.replace("\r\n", "\n") for p, text in actual.items()})

    def test_missing_duplicate_or_unproved_condition_fails(self):
        row = dict(id="A", status="충족", source=["a"], tests=["b"], note="근거")
        for rows in ([], [row, row], [dict(row, tests=[])], [dict(row, status="완료")]):
            with self.assertRaises(ValueError):
                inventory({"A"}, rows)

    def test_mixed_results_never_pass(self):
        self.assertEqual("부분", aggregate(["충족", "미구현"]))
        self.assertEqual("충족", aggregate(["충족", "충족"]))

    def test_scope_and_status_are_independent(self):
        row = dict(id="A", scope="후속", status="부분", source=["a"], tests=[], note="일부 구현")
        self.assertEqual("부분", inventory({"A"}, [row])["A"]["status"])
        with self.assertRaisesRegex(ValueError, "출시 범위"):
            inventory({"A.1", "A.2"}, [dict(row, id="A.1"), dict(row, id="A.2", scope="출시")])
        for invalid in (dict(status="후속"), dict(scope="완료"), dict(scope="제외"), dict(status="해당 없음")):
            with self.assertRaises(ValueError):
                inventory({"A"}, [{**row, **invalid}])

    def test_rejects_stale_or_external_references(self):
        for name in ("../build.gradle", "/etc/passwd", "MissingTest", "tools/verification/acceptance.py#missing"):
            with self.assertRaises(ValueError):
                resolve(name, {})

    def test_manuals_follow_new_requirement_and_status(self):
        import prd
        items = {"REQ-181": "REQ-181 · 추가 업무\n\n3 업무 · 상\n\n입력 <상세>를 저장한다."}
        groups = {"REQ-181": ["REQ-181.1"]}
        conditions = {"REQ-181.1": "저장 후 다시 읽는다."}
        chapters = {"REQ-181": "product-10.md"}
        for scope, state, rate in (("출시", "부분", "0.0%"), ("출시", "충족", "100.0%"),
                                   ("후속", "충족", "—"), ("후속", "미구현", "—"), ("제외", "해당 없음", "—")):
            evidence = {"REQ-181.1": {"scope": scope, "status": state, "note": "확인 중"}}
            html, guide = prd.manuals(items, conditions, chapters, groups, evidence,
                                      {"REQ-181": state}, {})
            self.assertIn(f'data-scope="{scope}" data-state="{state}"', html)
            if scope == "후속" and state == "충족":
                self.assertIn('id="overall">100.0%', html)
                self.assertIn('출시 대상 0건 · 완료 0건', html)
            self.assertIn('id="REQ-181.1"', html)
            self.assertIn('입력 &lt;상세&gt;', html)
            self.assertIn('product-10.md', html)
            self.assertIn('id="rate">' + rate, html)
            self.assertIn('출시 범위 완료율 ' + rate, guide)
            self.assertIn('조건 1개', guide)
            self.assertNotIn('REQ-180"', html)

    def test_live_update_is_published_for_both_pages(self):
        import prd
        import json
        def snapshot(title):
            files = prd.live_pages('<main>' + title + '</main></body>', '<div><!-- PRD:BEGIN -->완료<!-- PRD:END --></div></body>')
            version = files[prd.MANUAL / 'prd-version.js'].split('"')[1]
            data = json.loads(files[prd.MANUAL / 'prd-data.js'].split(' = ', 1)[1].removesuffix(';\n'))
            self.assertEqual(version, data['version'])
            self.assertEqual(title, data['prd'])
            self.assertEqual('완료', data['guide'])
            for name in ['prd.html', 'now-gen.html']:
                self.assertIn(version, files[prd.MANUAL / name])
            return version

        self.assertEqual(snapshot('진행'), snapshot('진행'))
        self.assertNotEqual(snapshot('진행'), snapshot('완료'))
