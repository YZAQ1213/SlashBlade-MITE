"""把本地 main 分支推到 GitHub，走 api.github.com（github.com:443 被网络阻断时可用）。

用法:
  python tools/push_github.py            # 推送 origin/main..main 之间的所有提交
  python tools/push_github.py --dry-run  # 只打印计划，不发请求

Token 来源（按优先级）:
  1. 环境变量 GITHUB_TOKEN
  2. 文件 <repo>/.github_token（已在 .gitignore 中）
Token 需要该仓库的 contents:write 权限（classic: repo；fine-grained: Contents = Read and write）。
"""
import base64
import json
import os
import subprocess
import sys
import urllib.error
import urllib.request

OWNER = "YZAQ1213"
REPO = "SlashBlade-MITE"
BRANCH = "main"
ROOT = os.path.dirname(os.path.abspath(__file__))
API = "https://api.github.com/repos/%s/%s" % (OWNER, REPO)


def git(*args, binary=False):
    out = subprocess.run(["git"] + list(args), cwd=ROOT, capture_output=True, check=True).stdout
    return out if binary else out.decode("utf-8").strip()


def token():
    t = os.environ.get("GITHUB_TOKEN", "").strip()
    if not t:
        p = os.path.join(ROOT, ".github_token")
        if os.path.exists(p):
            t = open(p, encoding="utf-8").read().strip()
    return t


def call(method, url, payload=None, tok=None, dry=False):
    if dry:
        print("  [dry] %s %s" % (method, url.split("/repos/")[-1]))
        return {"sha": "dry-%d" % abs(hash(url + json.dumps(payload, sort_keys=True)))}
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(url, data=data, method=method)
    req.add_header("Accept", "application/vnd.github+json")
    req.add_header("User-Agent", "slashblade-mite-push")
    req.add_header("Authorization", "Bearer " + tok)
    if data:
        req.add_header("Content-Type", "application/json")
    with urllib.request.urlopen(req, timeout=120) as r:
        return json.loads(r.read().decode("utf-8"))


def remote_head(tok, dry):
    """返回 (远端 head sha, 远端 tree sha, 标题, 已推送的本地 sha 基线)。"""
    if dry:
        ref = git("rev-parse", "--verify", "origin/%s" % BRANCH)
        return ref, git("rev-parse", ref + "^{tree}"), git("log", "-1", "--format=%s", ref), ref
    ref = call("GET", API + "/git/ref/heads/" + BRANCH, tok=tok)
    sha = ref["object"]["sha"]
    commit = call("GET", API + "/git/commits/" + sha, tok=tok)
    # 远端 sha 是 API 侧的新对象，本地没有；用 .push_state 记住"哪个本地提交已推上去"
    base = git("rev-parse", "HEAD")
    state_path = os.path.join(ROOT, ".push_state")
    if os.path.exists(state_path):
        base = open(state_path, encoding="utf-8").read().strip() or base
    return sha, commit["tree"]["sha"], commit["message"].splitlines()[0], base


def mode_of(commit, path):
    out = git("ls-tree", commit, "--", path)
    return out.split()[0] if out else "100644"


def make_stable_branch(sha, name, tok, dry=False):
    """把已经推到 main 的提交 sha 冻结成独立分支 stable-<name>（存在则更新）。"""
    try:
        call("GET", API + "/git/ref/heads/stable-" + name, tok=tok, dry=dry)
        call("PATCH", API + "/git/refs/heads/stable-" + name, {"sha": sha, "force": True}, tok, dry)
        print("稳定分支 stable-%s -> %s（更新）" % (name, sha[:7]))
    except urllib.error.HTTPError as e:
        if e.code not in (404, 422):
            raise
        call("POST", API + "/git/refs", {"ref": "refs/heads/stable-" + name, "sha": sha}, tok, dry)
        print("稳定分支 stable-%s -> %s（新建）" % (name, sha[:7]))


def push(dry=False, stable=None):
    tok = token()
    if not tok and not dry:
        print("缺少 token：设置环境变量 GITHUB_TOKEN 或写入 .github_token")
        return 2
    head, head_tree, head_subject, base = remote_head(tok, dry)
    if dry:
        print("远端 origin/%s = %s (%s)" % (BRANCH, head[:7], head_subject))
    else:
        print("远端 %s/%s = %s (%s)" % (OWNER, BRANCH, head[:7], head_subject))

    commits = git("rev-list", "--reverse", "%s..%s" % (base, BRANCH)).split()
    if not commits:
        print("没有需要推送的提交")
        if stable and not dry:
            # 没有新提交时也允许把当前远端 head 冻结成稳定分支
            make_stable_branch(head, stable, tok, dry)
        return 0

    parent_remote = head
    parent_tree = head_tree
    for c in commits:
        subject = git("log", "-1", "--format=%s", c)
        body = git("log", "-1", "--format=%B", c)
        author = git("log", "-1", "--format=%an", c)
        email = git("log", "-1", "--format=%ae", c)
        date = git("log", "-1", "--format=%aI", c)
        print("提交 %s %s" % (c[:7], subject))

        diff = git("diff-tree", "-r", "--no-commit-id", "--name-status", c + "^", c)
        entries = []
        for line in diff.splitlines():
            parts = line.split("\t")
            status = parts[0]
            if status.startswith("R") or status.startswith("C"):
                old, path = parts[1], parts[2]
                entries.append({"path": old, "mode": "100644", "type": "blob", "sha": None})
            else:
                path = parts[1]
            if status.startswith("D"):
                entries.append({"path": path, "mode": "100644", "type": "blob", "sha": None})
                continue
            blob = git("cat-file", "-p", "%s:%s" % (c, path), binary=True)
            b64 = base64.b64encode(blob).decode("ascii")
            sha = call("POST", API + "/git/blobs", {"content": b64, "encoding": "base64"}, tok, dry)["sha"]
            entries.append({"path": path, "mode": mode_of(c, path), "type": "blob", "sha": sha})

        tree = call("POST", API + "/git/trees", {"base_tree": parent_tree, "tree": entries}, tok, dry)["sha"]
        new_commit = call("POST", API + "/git/commits", {
            "message": body,
            "tree": tree,
            "parents": [parent_remote],
            "author": {"name": author, "email": email, "date": date},
            "committer": {"name": author, "email": email, "date": date},
        }, tok, dry)["sha"]
        print("  -> 新提交 %s（%d 个文件改动）" % (new_commit[:7], len(entries)))
        parent_remote, parent_tree = new_commit, tree

    call("PATCH", API + "/git/refs/heads/" + BRANCH, {"sha": parent_remote, "force": False}, tok, dry)
    if not dry:
        with open(os.path.join(ROOT, ".push_state"), "w", encoding="utf-8") as fh:
            fh.write(commits[-1] + "\n")
    if stable and not dry:
        make_stable_branch(parent_remote, stable, tok, dry)
    print("已更新 %s/%s -> %s（本地基线 %s）" % (OWNER, BRANCH, parent_remote[:7], commits[-1][:7]))
    return 0


if __name__ == "__main__":
    # --stable 1.4  → 顺手把这次的提交冻结成 stable-1.4 分支（版本号区分稳定版）
    stable = None
    argv = sys.argv[1:]
    if "--stable" in argv:
        i = argv.index("--stable")
        if i + 1 < len(argv):
            stable = argv[i + 1]
        else:
            ver = os.path.join(ROOT, "VERSION")
            stable = open(ver, encoding="utf-8").read().strip() if os.path.exists(ver) else None
    sys.exit(push(dry="--dry-run" in argv, stable=stable))