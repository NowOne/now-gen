"""Worktree 간의 도구 경로, 출력 잠금과 브라우저 실행 계약."""
import argparse
import json
import os
from pathlib import Path
import subprocess
import sys
import tempfile
import unittest
from unittest.mock import patch

import project_test as runner


class WorktreeTests(unittest.TestCase):
    def setUp(self):
        tmp = tempfile.TemporaryDirectory()
        self.addCleanup(tmp.cleanup)
        self.root = Path(tmp.name)

    def test_tools_use_local_then_main_and_preserve_explicit_paths(self):
        from worktree import tool_env
        main = self.root / "main"
        for project in (main, self.root):
            for folder in ("build/docs-tools", "build/a2ui-tools/node_modules"):
                (project / folder).mkdir(parents=True)
        env = {"NODE_PATH": "custom", "PYTHONPATH": "user"}
        with patch("worktree.main_root", return_value=main):
            paths = tool_env(self.root, env)
        self.assertEqual(env, {"NODE_PATH": "custom", "PYTHONPATH": "user"})
        for key, folder in (("NODE_PATH", "build/a2ui-tools/node_modules"), ("PYTHONPATH", "build/docs-tools")):
            self.assertEqual(paths[key].split(os.pathsep), [env[key], str(self.root/folder), str(main/folder)])

    def test_empty_checkout_does_not_install_tools(self):
        from worktree import tool_env
        self.assertEqual(tool_env(self.root, {}), {})
        self.assertEqual(list(self.root.iterdir()), [])

    def test_browser_builds_bundle_in_same_invocation_and_reruns_tests(self):
        args = argparse.Namespace(offline=True, update_baseline=False)
        module = ":now-cm-webui:minifyJS"
        with patch.object(runner, "ROOT", self.root), patch.object(runner, "browser_env", return_value={}), \
                patch.object(runner, "server_evidence"), patch.object(runner, "browser_evidence", return_value=[]), \
                patch.object(runner.observe, "tests", return_value={}), \
                patch.object(runner.subprocess, "run", return_value=subprocess.CompletedProcess([], 0, b"")) as run:
            for step in ({"browser": "hr"}, {"browser": "a2ui"}, {"tests": {runner.ADMIN: ["Sample"]}}):
                run.reset_mock()
                _, _, missing, _ = runner.execute(step, self.root, args)
                self.assertTrue(missing)
                run.assert_called_once()
                cmd = run.call_args.args[0]
                self.assertEqual(cmd.count(module), 1)
                self.assertEqual("-x" in cmd, "browser" not in step)
                self.assertIn("--offline", cmd)
                self.assertIn("--rerun", cmd)
                if step.get("browser") == "a2ui":
                    self.assertIn("tools/verification/a2ui-domains.gradle", cmd)

    def test_gradle_waits_per_tree_and_releases_after_exception(self):
        from worktree import build_lock
        code = ("from worktree import build_lock\nfrom pathlib import Path\nimport sys\n"
                "with build_lock(Path(sys.argv[1])): print('acquired', flush=True)")
        def child(root):
            return subprocess.Popen([sys.executable, "-B", "-c", code, str(root)], cwd=runner.ROOT/"tools/verification",
                                    stdout=subprocess.PIPE, stderr=subprocess.PIPE)
        with self.assertRaisesRegex(ValueError, "stop"):
            with build_lock(self.root):
                other = child(self.root/"another")
                self.assertEqual(other.communicate(timeout=15)[0].strip(), b"acquired")
                waiting = child(self.root)
                self.assertTrue(waiting.stderr.readline())
                self.assertIsNone(waiting.poll())
                raise ValueError("stop")
        self.assertEqual(waiting.communicate(timeout=15)[0].strip(), b"acquired")
        self.assertEqual(waiting.returncode, 0)

    def test_ui_runs_a2ui_tests_and_checked_build(self):
        from worktree import ui_tasks
        folder = runner.ROOT / "ui/runtime"
        self.assertEqual(ui_tasks(folder), ["test", "test:templates", "build"])
        config = json.loads((folder / "package.json").read_text(encoding="utf-8"))
        for task in ("test", "test:templates", "build", "catalog:check"):
            with self.subTest(task=task), self.assertRaises(ValueError):
                scripts = dict(config["scripts"], **{task: "echo skipped"})
                (self.root / "package.json").write_text(json.dumps({"scripts": scripts}))
                ui_tasks(self.root)

    def test_ui_plan_is_read_only_and_no_install_by_default(self):
        import worktree
        with patch.object(worktree.subprocess, "run") as run, patch("sys.stdout"):
            self.assertEqual(worktree.main(["ui", "--plan"]), 0)
            run.assert_not_called()

    def test_gradle_exit_code_and_same_lock(self):
        import worktree
        with patch.object(worktree, "ROOT", self.root), patch.object(worktree, "build_lock") as lock, \
                patch.object(worktree.subprocess, "run", return_value=subprocess.CompletedProcess([], 13)) as run:
            self.assertEqual(worktree.main(["gradle", "--offline", "help"]), 13)
            lock.assert_called_once_with(self.root)
            self.assertEqual(run.call_args.args[0][1:], ["--offline", "help"])

    def test_ui_stops_on_failure_and_uses_local_temp(self):
        import worktree
        seen = []
        def run(cmd, **kwargs):
            seen.append(cmd[cmd.index("pnpm") + 2])
            self.assertEqual(Path(kwargs["env"]["TEMP"]).drive, runner.ROOT.drive)
            return subprocess.CompletedProcess(cmd, 3 if seen[-1] == "test:templates" else 0)

        with patch.object(worktree.subprocess, "check_output", side_effect=["v25.6.1", "11.25.0"]), \
                patch.object(worktree, "tool_env", return_value={}), patch.object(worktree, "build_lock"), \
                patch.object(worktree.subprocess, "run", side_effect=run), patch("sys.stdout"):
            self.assertEqual(worktree.main(["ui", "--install"]), 3)
        self.assertEqual(seen, ["--offline", "test", "test:templates"])

    def test_ui_rejects_empty_tool_version_before_install(self):
        import worktree
        with patch.object(worktree.subprocess, "check_output", side_effect=["v25.6.1", "  "]), \
                patch.object(worktree, "tool_env", return_value={}), \
                patch.object(worktree.subprocess, "run") as run, patch("sys.stdout"):
            with self.assertRaisesRegex(ValueError, "pnpm"):
                worktree.main(["ui", "--install"])
            run.assert_not_called()

    def test_windows_resolves_pnpm_from_path_for_version_and_install(self):
        import worktree
        with patch.object(worktree, "os") as platform, patch.object(worktree, "tool_env", return_value={}), \
                patch.object(worktree, "build_lock"), patch("sys.stdout"), \
                patch.object(worktree.subprocess, "check_output", side_effect=["v22.15.0", "10.9.0"]) as version, \
                patch.object(worktree.subprocess, "run", return_value=subprocess.CompletedProcess([], 1)) as run:
            platform.name = "nt"
            self.assertEqual(worktree.main(["ui", "--install"]), 1)
        # cmd의 PATH 검색으로 pnpm.cmd와 독립 실행 파일을 모두 허용한다.
        prefix = ["cmd.exe", "/d", "/c", "pnpm"]
        self.assertEqual(version.call_args_list[0].args[0], ["node", "--version"])
        self.assertEqual(version.call_args_list[1].args[0], [*prefix, "--version"])
        self.assertEqual(run.call_args.args[0], [*prefix, "install", "--offline", "--frozen-lockfile", "--ignore-scripts"])
