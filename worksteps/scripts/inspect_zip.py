#!/usr/bin/env python
"""列出 zip 包结构，或读取指定成员（无需 unzip 命令）。

用法：
    python inspect_zip.py <zip 路径>                 # 打印顶层结构统计
    python inspect_zip.py <zip 路径> --all            # 打印全部条目
    python inspect_zip.py <zip 路径> <成员路径>...     # 打印指定成员内容
"""
import sys
import zipfile

sys.stdout.reconfigure(encoding="utf-8", errors="replace")


def top_level(names, depth=2):
    counts = {}
    for n in names:
        parts = n.rstrip("/").split("/")[:depth]
        key = "/".join(parts)
        counts[key] = counts.get(key, 0) + 1
    return counts


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 1
    path = argv[1]
    with zipfile.ZipFile(path) as zf:
        names = zf.namelist()
        if len(argv) == 2:
            print(f"{path}: {len(names)} entries")
            for k, v in sorted(top_level(names).items()):
                print(f"  {k}  ({v})")
        elif argv[2] == "--all":
            for n in names:
                print(n)
        else:
            for member in argv[2:]:
                print("#" * 20, member)
                try:
                    print(zf.read(member).decode("utf-8", "replace"))
                except KeyError:
                    print("  MISSING")
    return 0


if __name__ == "__main__":
    raise SystemExit(main(sys.argv))
