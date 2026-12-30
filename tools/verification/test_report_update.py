"""자동 영역을 제외한 보고서 바이트와 동시 편집 보호."""
import os
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch

from report_update import prepare


class UpdateTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name).resolve()
        self.name = "aiworks/report/2026_12/task_m1_1_report.md"
        self.path = self.root / self.name
        self.first = prepare(self.root, self.name, "기존 검사\n통과 1건")

    def existing(self):
        self.first.apply(self.first.token)
        return self.path.read_bytes()

    def test_preserve_attempts_approval_and_crlf(self):
        text = self.existing().decode()
        block = text[text.index("<!-- waterfall:checks"):].replace("\n", "\r\n")
        prefix = "\ufeff# 변경 효과\r\n\r\n개발자 메모\r\n".encode()
        suffix = "\r\n## 검증 1회차 · FINAL\r\n- 판정 FAIL\r\n## 검증 2회차 · FINAL\r\n- 판정 PASS\r\n승인 대기".encode()
        self.path.write_bytes(prefix + block.encode() + suffix)
        change = prepare(self.root, self.name, "새 검사\n통과 2건")
        self.assertNotIn("개발자 메모", change.diff)
        self.assertIn("-통과 1건", change.diff)
        self.assertIn("+통과 2건", change.diff)
        change.apply(change.token)
        result = self.path.read_bytes()
        self.assertTrue(result.startswith(prefix) and result.endswith(suffix))
        self.assertNotIn(b"\n", result.replace(b"\r\n", b""))
        self.assertFalse(prepare(self.root, self.name, "새 검사\n통과 2건").diff)

    def test_ambiguous_or_modified_markers(self):
        data = self.existing()
        for invalid in (b"", data + data, data.replace(b"<!-- /", b"<!-- "),
                        data.replace("1건".encode(), "2건".encode()), "## 검증 1회차 · FINAL\n".encode() + data):
            self.path.write_bytes(invalid)
            self.assertIsNone(prepare(self.root, self.name, "다음"))
            self.assertEqual(self.path.read_bytes(), invalid)

    def test_path_outside_report_and_link(self):
        for name in ("../x", "aiworks/report/../../x", self.name + ".bak", str(self.path)):
            with self.assertRaises(ValueError):
                prepare(self.root, name, "다음")
        self.existing()
        os.link(self.path, self.root / "other")
        with self.assertRaises(ValueError):
            prepare(self.root, self.name, "다음")

    def test_creation_race(self):
        self.path.parent.mkdir(parents=True)
        self.path.write_bytes(b"raced")
        with self.assertRaises(ValueError):
            self.first.apply(self.first.token)
        self.assertEqual(self.path.read_bytes(), b"raced")

    def test_failed_replace_cleans_temp(self):
        original = self.existing()
        change = prepare(self.root, self.name, "다음")
        with patch("report_update.os.replace", side_effect=PermissionError), self.assertRaises(PermissionError):
            change.apply(change.token)
        self.assertEqual(self.path.read_bytes(), original)
        self.assertEqual(list(self.path.parent.iterdir()), [self.path])

    def test_edit_during_write(self):
        self.existing()
        change = prepare(self.root, self.name, "다음")
        with patch("report_update.os.fsync", side_effect=lambda fd: self.path.write_bytes(b"edited")):
            with self.assertRaises(ValueError):
                change.apply(change.token)
        self.assertEqual(self.path.read_bytes(), b"edited")
        self.assertEqual(list(self.path.parent.iterdir()), [self.path])
