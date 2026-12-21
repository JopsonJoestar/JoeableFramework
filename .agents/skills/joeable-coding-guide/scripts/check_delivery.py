#!/usr/bin/env python3
"""Check delivery whitespace from the repository root with Python 3.10+."""

import argparse
import os
import re
import shutil
import subprocess
import sys
import tempfile
from pathlib import Path


def git(*args, data=None, env=None, allowed=(0,)):
    result = subprocess.run(
        ["git", "--no-optional-locks", "--literal-pathspecs", "-c", "core.quotePath=false", *args],
        input=data, stdout=subprocess.PIPE, stderr=subprocess.PIPE, env=env,
    )
    if result.returncode not in allowed:
        raise ValueError(f"git {args[0]} 执行失败，退出码 {result.returncode}")
    if result.returncode == 2 and not result.stdout:
        raise ValueError("Git 检查失败且未返回诊断")
    return result.stdout


def include_new_files(directory, files):
    # Copy the index so partial staging and staged renames stay intact.
    index = Path(git("rev-parse", "--git-path", "index").decode().strip())
    temp_index = directory / "index"
    if index.exists():
        shutil.copyfile(index, temp_index)
    # Intent-to-add may create an empty blob. Keep all writes out of the repository.
    objects = directory / "objects"
    objects.mkdir()
    source = Path(git("rev-parse", "--git-path", "objects").decode().strip()).resolve()
    alternates = [str(source), os.environ.get("GIT_ALTERNATE_OBJECT_DIRECTORIES")]
    env = dict(os.environ, GIT_INDEX_FILE=str(temp_index), GIT_OBJECT_DIRECTORY=str(objects),
               GIT_ALTERNATE_OBJECT_DIRECTORIES=os.pathsep.join(filter(None, alternates)))
    git("add", "--intent-to-add", "--pathspec-from-file=-", "--pathspec-file-nul", data=files, env=env)
    return env


def check(scope, paths, local_only):
    if git("rev-parse", "--show-prefix").strip():
        raise ValueError("请在仓库根目录运行")
    if git("ls-files", "--unmerged", "-z", "--", *paths):
        raise ValueError("检查范围内存在未合并路径")
    with tempfile.TemporaryDirectory() as temp:
        env = None
        if scope == "staged":
            target = "--cached"
        else:
            files = git("ls-files", "--others", "--exclude-standard", "-z", "--", *paths)
            if b"/\0" in files:
                raise ValueError("发现未跟踪的嵌套仓库，请先确认交付边界")
            if local_only:
                names = files.split(b"\0")
                for path in local_only:
                    name = Path(path).as_posix().encode()
                    if name not in names:
                        raise ValueError("本机产物须是检查范围内未跟踪文件的准确相对路径")
                    names.remove(name)
                    print(f"本机产物（不交付） {path}")
                files = b"\0".join(names)
            if files:
                env = include_new_files(Path(temp), files)
            head = git("rev-parse", "--verify", "--quiet", "HEAD", allowed=(0, 1))
            target = (head or git("hash-object", "-t", "tree", "--stdin", data=b"")).decode().strip()
        output = git("diff", "--no-ext-diff", "--no-textconv", "--no-color", "--check",
                     target, "--", *paths, env=env, allowed=(0, 2))
    # Git also prints offending source lines, which can contain credentials.
    issues = []
    for line in output.split(b"\n"):
        if not line:
            continue
        if line.startswith(b"+"):
            if re.match(rb"^.+:\d+: ", line):
                raise ValueError("诊断与源码行无法区分，请单独检查对应文件")
            continue
        if not re.match(rb"^.+:\d+: ", line):
            raise ValueError("无法解析 Git 检查结果")
        issues.append(line)
    if output and not issues:
        raise ValueError("缺少 Git 检查结果")
    for issue in issues:
        print(issue.decode("utf-8", errors="replace"))
    print(f"{scope} 检查发现 {len(issues)} 处问题")
    return 2 if issues else 0


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="按 Git 规则检查交付差异，不修改工作区和真实暂存区")
    parser.add_argument("--scope", choices=("all", "staged"), default="all",
                        help="all 检查最终工作区（含未跟踪文件），staged 仅检查暂存内容")
    parser.add_argument("paths", nargs="*", help="仓库相对路径，可指定多个文件或目录，默认整个仓库")
    parser.add_argument("--local-only", action="append", default=[], metavar="FILE",
                        help="声明已核实不交付的未跟踪本机产物，逐个指定文件")
    args = parser.parse_args()
    try:
        if args.scope == "staged" and args.local_only:
            raise ValueError("--scope staged 不接受 --local-only")
        sys.exit(check(args.scope, args.paths, args.local_only))
    except (OSError, ValueError) as error:
        sys.exit(f"检查未完成，{error if isinstance(error, ValueError) else type(error).__name__}")
