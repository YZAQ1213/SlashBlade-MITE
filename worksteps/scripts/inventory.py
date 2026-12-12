#!/usr/bin/env python
"""重新生成 worksteps/inventory.md 所需的原始核查数据。

在 D:\\MITEbuildmod 下运行：
    python worksteps/scripts/inventory.py
输出 Markdown 表格，可直接对照 / 覆盖 inventory.md 的数据部分。
"""
import os
import sys
import zipfile

sys.stdout.reconfigure(encoding="utf-8", errors="replace")

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MC = os.path.join(ROOT, "MITE-1.6.4-R196", ".minecraft")
ZIPS = ["FishModLoader-master.zip", "fish-example-mod-main.zip", "SlashBlade-1.6.2.zip"]


def human(n):
    for unit in ("B", "KB", "MB", "GB"):
        if n < 1024 or unit == "GB":
            return f"{n:,.0f} {unit}" if unit == "B" else f"{n:.1f} {unit}"
        n /= 1024


def main():
    print("## 根目录")
    print("| 名称 | 类型 | 大小 |")
    print("|---|---|---|")
    for entry in sorted(os.listdir(ROOT)):
        p = os.path.join(ROOT, entry)
        if os.path.isdir(p):
            print(f"| {entry} | 目录 | — |")
        else:
            print(f"| {entry} | {os.path.splitext(entry)[1].lstrip('.')} | {human(os.path.getsize(p))} |")

    print()
    print("## zip 条目数")
    print("| zip | 条目数 |")
    print("|---|---|")
    for z in ZIPS:
        p = os.path.join(ROOT, z)
        if os.path.exists(p):
            with zipfile.ZipFile(p) as zf:
                print(f"| {z} | {len(zf.namelist())} |")

    print()
    print("## MITE 参考数据行数")
    ref = os.path.join(MC, "MITE", "reference")
    if os.path.isdir(ref):
        total = 0
        print("| 文件 | 行数 |")
        print("|---|---|")
        for f in sorted(os.listdir(ref)):
            if f.endswith(".txt"):
                with open(os.path.join(ref, f), encoding="utf-8", errors="replace") as fh:
                    n = sum(1 for _ in fh)
                total += n
                print(f"| {f} | {n} |")
        print(f"| **合计** | **{total}** |")


if __name__ == "__main__":
    main()
