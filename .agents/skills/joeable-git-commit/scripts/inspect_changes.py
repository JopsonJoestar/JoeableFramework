#!/usr/bin/env python3
"""Read-only commit inventory. Run from the repository root, using Python 3.10+."""

import argparse
import hashlib
import io
import json
import posixpath
import re
import subprocess
import sys
from collections import Counter
from dataclasses import dataclass
from pathlib import Path, PurePosixPath
from xml.etree import ElementTree

LARGE = 10 * 1024 * 1024
MANIFESTS = {"pom.xml", "package.json", "pnpm-workspace.yaml"}
OPERATIONS = ("MERGE_HEAD", "CHERRY_PICK_HEAD", "REVERT_HEAD", "rebase-apply",
              "rebase-merge", "sequencer", "BISECT_START", "index.lock")


def git(*args, data=None):
    return subprocess.run(
        ["git", "--no-optional-locks", *args], input=data,
        stdout=subprocess.PIPE, stderr=subprocess.PIPE, check=True,
    ).stdout


@dataclass(frozen=True)
class Change:
    xy: str
    path: str
    original: str = ""
    head_oid: str = ""
    index_oid: str = ""
    submodule: bool = False
    index_link: bool = False


def inventory():
    # Porcelain v2 uses fixed-width metadata, then a literal path. A rename
    # carries a second NUL-delimited path, even if the name includes whitespace.
    raw = git("status", "--porcelain=v2", "--branch", "-z", "--untracked-files=all",
              "--find-renames", "--ignore-submodules=none")
    fields = iter(raw.decode("utf-8").split("\0"))
    branch, changes, conflicts = {}, [], []
    for item in fields:
        if item.startswith("# branch."):
            key, value = item[9:].split(" ", 1)
            branch[key] = value
        elif item.startswith("? "):
            changes.append(Change("??", item[2:]))
        elif item.startswith("u "):
            conflicts.append(item.split(" ", 10)[-1])
        elif item.startswith(("1 ", "2 ")):
            moved = item[0] == "2"
            parts = item.split(" ", 9 if moved else 8)
            changes.append(Change(parts[1], parts[-1], next(fields) if moved else "",
                                  parts[6], parts[7], parts[2].startswith("S"),
                                  parts[4] == "120000"))
        elif item:
            raise ValueError("无法识别 Git 状态")
    return raw, branch, changes, conflicts


def read_blobs(objects, review):
    """Read index blobs in one Git call. Only object IDs enter the batch protocol."""
    if not objects:
        return {}
    data = "\n".join(objects.values()).encode() + b"\n"
    sizes = git("cat-file", "--batch-check=%(objectsize)", data=data).splitlines()
    small = {}
    for path, size in zip(objects, sizes, strict=True):
        if int(size) >= LARGE:
            review.append([path, "大文件未扫描内容，核对交付用途"])
        else:
            small[path] = objects[path]
    if not small:
        return {}
    data = "\n".join(small.values()).encode() + b"\n"
    stream = io.BytesIO(git("cat-file", "--batch", data=data))
    result = {}
    for path, oid in small.items():
        header = stream.readline().split()
        if len(header) != 3 or header[1] != b"blob" or header[0].decode() != oid:
            raise ValueError("无法取得 Git 文件内容")
        result[path] = stream.read(int(header[2]))
        if stream.read(1) != b"\n":
            raise ValueError("Git 文件内容不完整")
    return result


def is_manifest(path):
    return posixpath.basename(path) in MANIFESTS


def index_manifests():
    manifests = {}
    for entry in git("ls-files", "--stage", "-z").decode().split("\0"):
        if entry:
            meta, path = entry.split("\t", 1)
            mode, oid, stage = meta.split()
            if stage == "0" and mode.startswith("100") and is_manifest(path):
                manifests[path] = oid
    return manifests


def discover(manifests, review):
    # Use the closest package boundary. Workspace files locate roots, without
    # interpreting arbitrary YAML or running Maven, pnpm or package scripts.
    modules = {}
    for path, content in sorted(manifests.items()):
        folder, name = posixpath.split(path)
        folder = folder or "."
        try:
            if name == "pom.xml":
                xml = ElementTree.fromstring(content)
                label = xml.findtext("{*}artifactId")
                for node in xml.findall("{*}modules/{*}module"):
                    sub = posixpath.normpath(posixpath.join(folder, (node.text or "").strip()))
                    modules.setdefault(sub, posixpath.basename(sub))
            elif name == "package.json":
                label = json.loads(content).get("name")
            else:
                modules.setdefault(folder, posixpath.basename(folder))
                continue
            if isinstance(label, str) and label.strip():
                modules[folder] = label.strip()
            else:
                modules.setdefault(folder, posixpath.basename(folder))
        except (ElementTree.ParseError, ValueError, AttributeError, LookupError):
            review.append([path, "工程配置无法解析，按目录核对"])
            modules.setdefault(folder, posixpath.basename(folder))
    return modules


def owner(path, modules):
    file = PurePosixPath(path)
    for parent in file.parents:
        folder = parent.as_posix()
        if folder != "." and folder in modules:
            return folder
    if file.parts[:2] == (".agents", "skills") and len(file.parts) >= 4:
        return "/".join(file.parts[:3])
    return file.parts[0] if len(file.parts) > 1 else "."


SENSITIVE_NAME = re.compile(
    r"^(?:\.env(?:\..+)?|\.netrc|\.npmrc|\.pypirc|id_(?:ed25519|rsa)|"
    r"credentials(?:\.json)?|.+\.(?:key|p12|pfx|jks|pem|log|bak))$", re.I,
)
SECRET = re.compile(
    rb"-----BEGIN (?:[A-Z0-9 ]+ )?PRIVATE KEY-----|"
    rb"(?im:^[ \t]*['\"]?(?:password|passwd|secret|api[_-]?key|access[_-]?token)['\"]?"
    rb"[ \t]*[:=][ \t]*['\"]?(?!\$\{)[\w+./=!@#$%^&*~-]{6,}['\"]?[ \t]*(?:[,;#}]|\r?$))"
)
CONFLICT = re.compile(rb"^(?:<{7}|>{7}|\|{7}) ", re.M)


def inspect_file(path, content, review):
    if SENSITIVE_NAME.fullmatch(posixpath.basename(path)):
        review.append([path, "核对本机配置、凭据或临时文件"])
    if b"\0" not in content[:8192]:
        if CONFLICT.search(content):
            review.append([path, "疑似冲突标记"])
        if "locales" in PurePosixPath(path).parts and path.endswith(".json"):
            # English labels may simply repeat the translation key.
            content = re.sub(rb'(?im)^[ \t]*"(\w+)"[ \t]*:[ \t]*"\1"[ \t]*,?[ \t]*\r?$', b"", content)
        if SECRET.search(content):
            review.append([path, "疑似敏感内容，仅在本地核实变更行"])


def inspect(scope, details):
    if git("rev-parse", "--show-prefix").strip():
        sys.exit("请从工作树根目录运行")
    raw, branch, changes, conflicts = inventory()
    staged = [c for c in changes if c.xy[0] not in ".?"]
    if scope == "auto":
        scope = "staged" if staged else "all"
    selected = staged if scope == "staged" else changes
    git_dir = Path(git("rev-parse", "--absolute-git-dir").decode().rstrip("\r\n"))
    stop = [name for name in OPERATIONS if (git_dir / name).exists()]
    if branch.get("head") in (None, "(detached)"):
        stop.append("未检出分支")
    if conflicts:
        stop.append("存在未合并路径")
    if selected:
        for role in ("AUTHOR", "COMMITTER"):
            try:
                git("-c", "user.useConfigOnly=true", "var", "GIT_" + role + "_IDENT")
            except subprocess.CalledProcessError:
                stop.append(f"请核对 Git {role} 身份")

    review, files = [], []
    snapshot = hashlib.sha256(raw)
    objects = index_manifests()
    for c in selected:
        # A removed project still belongs to the module named in its previous POM.
        old = c.original or c.path
        if is_manifest(old) and c.head_oid.strip("0"):
            objects.setdefault(old, c.head_oid)
        if scope == "staged" and c.xy[0] != "D" and not c.submodule and not c.index_link:
            objects[c.path] = c.index_oid

    blobs = read_blobs(objects, review)
    manifests = {p: b for p, b in blobs.items() if is_manifest(p)}
    root = Path.cwd().resolve()
    deleted = {c.path for c in staged if c.xy[0] == "D"}
    for c in selected:
        if c.xy == "??" and c.path in deleted:
            review.append([c.path, "暂存删除后同路径重新出现，核对最终内容"])
        if c.submodule or c.path.endswith("/"):
            review.append([c.path, "嵌套仓库或子模块，核对提交边界"])
            continue
        if c.xy[0] not in ".?" and c.xy[1] != ".":
            review.append([c.path, "暂存区和工作区均有变更"])
        if scope == "staged":
            if c.index_link:
                review.append([c.path, "暂存符号链接，需核对目标"])
                continue
            if c.xy[0] == "D" or c.path not in blobs:
                continue
            content = blobs[c.path]
        else:
            path = Path(c.path)
            if c.xy.endswith("D") or c.xy == "D.":
                continue
            if path.is_symlink() or not path.resolve().is_relative_to(root) or not path.is_file():
                review.append([c.path, "符号链接或非常规文件，需核对"])
                continue
            stat = path.stat()
            if stat.st_size >= LARGE:
                review.append([c.path, "大文件未扫描内容，核对交付用途"])
                snapshot.update(f"{stat.st_size}:{stat.st_mtime_ns}".encode())
                continue
            content = path.read_bytes()
            snapshot.update(hashlib.sha256(content).digest())
            if is_manifest(c.path):
                manifests[c.path] = content
        inspect_file(c.path, content, review)

    modules = discover(manifests, review)
    groups = Counter()
    for c in selected:
        folder = owner(c.path, modules)
        groups[folder] += 1
        if details:
            item = {"xy": c.xy, "path": c.path, "module": folder}
            if c.original:
                item["from"] = c.original
            files.append(item)
    report = {
        "branch": branch.get("head"), "head": branch.get("oid"), "upstream": branch.get("upstream"),
        "scope": scope, "selected": len(selected), "staged": len(staged),
        "unstaged": sum(c.xy[1] not in ".?" for c in changes),
        "untracked": sum(c.xy == "??" for c in changes),
        "snapshot": snapshot.hexdigest(), "stop": stop, "conflicts": conflicts, "review": review,
        "modules": [{"dir": d, "name": modules.get(d, posixpath.basename(d)), "count": n}
                    for d, n in sorted(groups.items())],
    }
    if details:
        report["files"] = files
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="只读分析 Git 提交候选范围，输出 UTF-8 JSON")
    parser.add_argument("--scope", choices=["auto", "staged", "all"], default="auto")
    parser.add_argument("--files", action="store_true", help="列出候选路径、原路径及 Git 状态")
    args = parser.parse_args()
    try:
        result = inspect(args.scope, args.files)
    except subprocess.CalledProcessError as error:
        sys.exit(f"Git 读取失败（{error.cmd[2]}），请检查仓库位置和权限")
    except (OSError, ValueError) as error:
        sys.exit(f"检查失败（{type(error).__name__}），请核对文件和 Git 状态")
    sys.stdout.buffer.write((json.dumps(result, ensure_ascii=False) + "\n").encode("utf-8"))
    sys.exit(2 if result["stop"] else 0)
