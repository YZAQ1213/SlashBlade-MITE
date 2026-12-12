import subprocess, os, glob, sys, shutil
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
src_dir = os.path.join(ROOT, "mod-src", "src", "main", "java")
res_dir = os.path.join(ROOT, "mod-src", "src", "main", "resources")
out_dir = os.path.join(ROOT, "mod-src", "build", "classes")
jar_path = os.path.join(ROOT, "mod-src", "build", "chuangsheng-1.0.0.jar")
shutil.rmtree(out_dir, ignore_errors=True)
os.makedirs(out_dir, exist_ok=True)
files = [p for p in glob.glob(os.path.join(src_dir, "**", "*.java"), recursive=True)]
print("sources:", len(files))
r = subprocess.run([JAVAC, "-proc:none", "-encoding", "UTF-8", "-source", "17", "-target", "17", "-cp", CP, "-d", out_dir] + files, capture_output=True, text=True)
print("javac rc=", r.returncode)
print(r.stdout[-4000:])
print(r.stderr[-4000:])
if r.returncode == 0:
    if os.path.exists(jar_path): os.remove(jar_path)
    r2 = subprocess.run([JAR, "cf", jar_path, "-C", out_dir, ".", "-C", res_dir, "."], capture_output=True, text=True)
    print("jar rc=", r2.returncode, r2.stdout[-1000:], r2.stderr[-2000:])
    print("jar size:", os.path.getsize(jar_path) if os.path.exists(jar_path) else -1)
    dst = os.path.join(MC, "mods", "chuangsheng-1.0.0.jar")
    shutil.copyfile(jar_path, dst)
    print("installed ->", dst, os.path.getsize(dst))