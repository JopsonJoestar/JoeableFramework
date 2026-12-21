"""Regression tests for check_delivery.py. Each case uses a disposable repository."""

import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path


class DeliveryCheckTest(unittest.TestCase):
    def setUp(self):
        directory = tempfile.TemporaryDirectory()
        self.addCleanup(directory.cleanup)
        self.root = Path(directory.name)
        self.env = {k: v for k, v in os.environ.items() if not k.startswith("GIT_")}
        self.env["PYTHONUTF8"] = "1"
        self.git("init", "-q")

    def git(self, *args):
        subprocess.run(["git", *args], cwd=self.root, env=self.env, check=True, capture_output=True)

    def check(self, code, *args):
        index = self.root / ".git/index"
        before = index.read_bytes() if index.exists() else None
        script = Path(__file__).resolve().with_name("check_delivery.py")
        result = subprocess.run([sys.executable, "-B", script, *args], cwd=self.root,
                                env=self.env, capture_output=True, encoding="utf-8")
        self.assertEqual(before, index.read_bytes() if index.exists() else None)
        self.assertEqual(code, result.returncode, result.stderr + result.stdout)
        self.assertNotIn("private-line", result.stdout + result.stderr)
        return result.stdout

    def test_new_file_and_local_artifact(self):
        self.check(0)
        name = "新增 [表格].txt"
        (self.root / name).write_bytes(b"private-line  \n")
        (self.root / "asset.bin").write_bytes(b"\0binary  \n")
        (self.root / "local.log").write_bytes(b"private-line  \n")
        self.assertIn(name + ":1:", self.check(2, "--", name))
        self.check(0, "--scope", "staged")
        self.check(2, "--local-only", "local.log")
        (self.root / name).write_bytes(b"fixed\n")
        self.check(0, "--local-only", "local.log")
        self.check(1, "--local-only", "*.log")
        self.assertEqual(b"private-line  \n", (self.root / "local.log").read_bytes())

    def test_partial_staging_and_late_regression(self):
        file = self.root / "a.txt"
        file.write_bytes(b"private-line  \n")
        self.git("add", "--", file.name)
        file.write_bytes(b"fixed\n")
        self.check(0)
        self.check(2, "--scope", "staged")
        self.check(1, "--local-only", file.name)
        self.git("add", "--", file.name)
        self.check(0, "--scope", "staged")
        file.write_bytes(b"fixed\n\n")
        self.check(2)
        self.check(0, "--scope", "staged")
        self.git("add", "--", file.name)
        self.check(2, "--scope", "staged")

    def test_renamed_and_removed(self):
        (self.root / "a.txt").write_bytes(b"one\ntwo\nthree\n")
        self.git("add", "--", "a.txt")
        self.git("-c", "user.name=Test", "-c", "user.email=test@example.invalid",
                 "commit", "--quiet", "-m", "fixture")
        self.git("mv", "a.txt", "b.txt")
        self.check(0)
        (self.root / "b.txt").write_bytes(b"one\ntwo\nthree\nprivate-line \n")
        self.assertIn("b.txt:4:", self.check(2))
        (self.root / "b.txt").unlink()
        self.check(0)


if __name__ == "__main__":
    unittest.main()
