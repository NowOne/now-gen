import json
import subprocess
import unittest
from pathlib import Path


class BenchmarkSpecTest(unittest.TestCase):
    def test_public_tasks_have_reproducible_inputs(self):
        spec = json.loads(Path(__file__).with_name("benchmark.json").read_text(encoding="utf-8"))
        self.assertEqual(list(spec["weights"].values()), [30, 20, 15, 15, 10, 5, 5])
        self.assertEqual(spec["budget"], dict(seconds=1800, usd=0, attempts=1))
        self.assertEqual([t["id"] for t in spec["tasks"]], [f"AM-{n:02}" for n in range(1, 11)])
        for task in spec["tasks"]:
            self.assertEqual(task["allowed"], [task["source"], "tests/" + task["id"] + ".txt"])
            self.assertTrue(all(task[k] for k in ("type", "request", "regression", "failure")))
            if task["id"] != "AM-10":
                subprocess.run(["git", "cat-file", "-e", spec["base"] + ":" + task["source"]], check=True)
            self.assertFalse({"answer", "private", "solution"} & task.keys())
