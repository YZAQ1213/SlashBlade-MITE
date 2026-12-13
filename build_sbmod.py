import sys
import subprocess, os, glob, shutil

try:
    sys.stdout.reconfigure(errors="replace")   # 控制台是 GBK，javac 报错里偶发非 GBK 字符
except Exception:
    pass

def publish(note=None, stable=None):
    """构建成功后：有源码改动就提交，并尝试推送到 GitHub（token 缺失或网络不通只警告）。"""
    import datetime, sys
    def git(*a):
        return subprocess.run(["git"] + list(a), cwd=ROOT, capture_output=True, text=True,
                              encoding="utf-8", errors="replace")
    st = git("status", "--porcelain").stdout.strip()
    if not st:
        print("[git] 源码无改动，跳过提交")
        return
    git("add", "-A")
    stamp = datetime.datetime.now().strftime("%Y-%m-%d %H:%M")
    msg = note or ("构建版本 " + stamp)
    c = git("commit", "-m", msg)
    if c.returncode != 0:
        print("[git] 提交失败:", (c.stderr or c.stdout).strip()[:400])
        return
    head = git("log", "-1", "--format=%h %s").stdout.strip()
    print("[git] 已提交", head)
    pushcmd = [sys.executable, os.path.join(ROOT, "push_github.py")]
    if stable:
        pushcmd += ["--stable", stable]
    p = subprocess.run(pushcmd,
                       cwd=ROOT, capture_output=True, text=True, encoding="utf-8", errors="replace")
    tail = ((p.stdout or "") + (p.stderr or "")).strip().splitlines()
    print("[git] 推送", "失败:" if p.returncode != 0 else "完成:", " / ".join(tail[-3:]) if tail else "")
ROOT = r"D:\MITEbuildmod"
MC = os.path.join(ROOT, "MITE-1.6.4-R196", ".minecraft")
JAVAC = r"C:\Program Files\Java\jdk-17\bin\javac.exe"
JAR = r"C:\Program Files\Java\jdk-17\bin\jar.exe"
CP = ";".join([
    os.path.join(MC, ".fml", "remappedJars", "1.6.4-MITE.jar-3.4.4.jar"),
    os.path.join(MC, "mods", "rustedironcore-1.6.1.jar"),
    os.path.join(MC, "libraries", "net", "xiaoyu233", "fishmodloader", "fishmodloader", "v3.4.4", "FishModLoader-v3.4.4.jar"),
    os.path.join(MC, "libraries", "com", "google", "guava", "guava", "14.0", "guava-14.0.jar"),
    os.path.join(MC, "libraries", "org", "lwjgl", "lwjgl", "lwjgl", "2.9.4-nightly-20150209", "lwjgl-2.9.4-nightly-20150209.jar"),
])
MOD = os.path.join(ROOT, "sb-mod-src")
src_dir = os.path.join(MOD, "src", "main", "java")
res_dir = os.path.join(MOD, "src", "main", "resources")
out_dir = os.path.join(MOD, "build", "classes")
jar_path = os.path.join(MOD, "build", "slashblade-0.1.0.jar")
shutil.rmtree(out_dir, ignore_errors=True)
os.makedirs(out_dir, exist_ok=True)
files = sorted(glob.glob(os.path.join(src_dir, "**", "*.java"), recursive=True))
print("sources:", len(files))
r = subprocess.run([JAVAC, "-proc:none", "-encoding", "UTF-8", "-source", "17", "-target", "17", "-cp", CP, "-d", out_dir] + files, capture_output=True)
print("javac rc=", r.returncode)
print(r.stdout.decode("utf-8", "replace")[-4000:])
print(r.stderr.decode("utf-8", "replace")[-4000:])
if r.returncode == 0:
    if os.path.exists(jar_path):
        os.remove(jar_path)
    r2 = subprocess.run([JAR, "cf", jar_path, "-C", out_dir, ".", "-C", res_dir, "."], capture_output=True)
    print("jar rc=", r2.returncode, r2.stdout.decode("utf-8", "replace")[-1000:], r2.stderr.decode("utf-8", "replace")[-2000:])
    print("jar size:", os.path.getsize(jar_path) if os.path.exists(jar_path) else -1)
    dst = os.path.join(MC, "mods", "slashblade-0.1.0.jar")
    shutil.copyfile(jar_path, dst)
    print("installed ->", dst, os.path.getsize(dst))
    publish(stable=(sys.argv[sys.argv.index("--stable") + 1] if "--stable" in sys.argv and sys.argv.index("--stable") + 1 < len(sys.argv) else None))