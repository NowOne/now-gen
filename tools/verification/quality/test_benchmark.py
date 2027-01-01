import json
import subprocess
import tempfile
import unittest
from pathlib import Path

import benchmark as b


class BenchmarkTest(unittest.TestCase):
    def test_isolation_and_seal(self):
        with tempfile.TemporaryDirectory() as root:
            sentinel = Path(root, "user.txt")
            sentinel.write_bytes(b"pending")
            folder = b.prepare("AM-01", root)
            other = b.prepare("AM-01", root)
            self.assertNotEqual(folder, other)
            before = b.snapshot(folder)
            self.assertEqual(len(before), 2)
            self.assertEqual(before, b.snapshot(other))
            (folder / b.task_for("AM-01")["source"]).write_bytes(b"changed")
            def seal(seconds=1, cost=0, state="SUBMITTED"):
                return b.seal("AM-01", before, folder, dict(model="m", rules="a"), seconds, cost, state)
            self.assertEqual(seal(cost=None)["state"], "UNKNOWN_COST")
            self.assertEqual(seal(cost=1)["state"], "BUDGET_FAILURE")
            self.assertEqual(seal(1801)["state"], "TIMEOUT")
            for state in ("ENV_ERROR", "INTERRUPTED"):
                self.assertEqual(seal(state=state)["state"], state)
            run = seal()
            decision = dict(run=run["run"], candidate=run["candidate"], critical=True,
                            marks=dict.fromkeys(b.SPEC["weights"], True))
            self.assertEqual(b.grade(run, decision)["state"], "FAIL")
            with self.assertRaises(ValueError):
                b.grade(run, dict(decision, candidate="other"))
            (folder / "extra").touch()
            self.assertEqual(seal()["state"], "SCOPE_FAILURE")
            self.assertEqual(b.snapshot(other), before)
            self.assertEqual(sentinel.read_bytes(), b"pending")

    def test_only_one_change(self):
        first = dict(task="AM-01", settings=dict(model="m", rules="a"), run="1", state="FAIL",
                     seconds=2, usd=None, rework=1, interventions=0)
        second = dict(first, run="2", settings=dict(model="m", rules="b"))
        self.assertIsNone(b.compare([first, second], "rules")["a"]["usd"])
        with self.assertRaises(ValueError):
            b.compare([first, first], "rules")
        second["settings"]["model"] = "other"
        with self.assertRaises(ValueError):
            b.compare([first, second], "rules")

    def test_separate_grader_rechecks_snapshot_and_rejects_rescore(self):
        with tempfile.TemporaryDirectory() as tmp:
            folder = b.prepare("AM-01", tmp)
            source = b.task_for("AM-01")["source"]
            (folder / source).write_bytes(b"changed")
            sealed = b.freeze("AM-01", folder, {"rules": "a"}, Path(tmp), 1, 0)
            run = b.read(sealed / "run.json")
            decision = dict(run=run["run"], candidate=run["candidate"], critical=False,
                            marks=dict.fromkeys(b.SPEC["weights"], True))
            (sealed / "candidate" / source).write_bytes(b"other")
            with self.assertRaises(ValueError):
                b.record(sealed, decision)
            (sealed / "candidate" / source).write_bytes(b"changed")
            self.assertEqual(b.record(sealed, decision)["score"], 100)
            with self.assertRaises(FileExistsError):
                b.record(sealed, decision)

    def test_all_public_exports_are_whitelisted(self):
        with tempfile.TemporaryDirectory() as tmp:
            for task in b.SPEC["tasks"]:
                folder = b.prepare(task["id"], tmp)
                self.assertEqual(set(b.snapshot(folder)), {"request.json", task["source"]})
                request = json.loads((folder / "request.json").read_text(encoding="utf-8"))
                self.assertEqual(request["base"], b.SPEC["base"])
                if task["id"] != "AM-10":
                    original = subprocess.check_output(
                        ["git", "show", request["base"] + ":" + task["source"]], cwd=b.ROOT)
                    self.assertEqual((folder / task["source"]).read_bytes(), original)
