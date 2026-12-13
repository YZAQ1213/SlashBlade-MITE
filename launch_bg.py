import json, os, subprocess, sys, shutil, zipfile, glob, time

ROOT = r"D:\MITEbuildmod"
MC = os.path.join(ROOT, "MITE-1.6.4-R196", ".minecraft")
JAVA = r"C:\Program Files\Java\jdk-17\bin\java.exe"
ver = json.load(open(os.path.join(MC, "versions", "1.6.4-MITE", "1.6.4-MITE.json"), encoding="utf-8"))

cp = [os.path.join(MC, "versions", "1.6.4-MITE", "1.6.4-MITE.jar")]
seen = set()
for lib in ver["libraries"]:
    name = lib["name"]
    path = (lib.get("downloads") or {}).get("artifact", {}).get("path")
    if path is None:
        g, a, v = name.split(":")
        path = "/".join([g.replace(".", "/"), a, v, f"{a}-{v}.jar"])
    full = os.path.join(MC, "libraries", *path.split("/"))
    if os.path.exists(full) and full not in seen:
        seen.add(full)
        cp.append(full)

# 每次启动都会把 lwjgl dll 解压到独立目录；启动前清掉旧目录，避免长期堆积（曾积累 202 份 / 330 MB）
for _old in glob.glob(os.path.join(ROOT, "_natives_*")):
    if os.path.isdir(_old):
        shutil.rmtree(_old, ignore_errors=True)

native_dir = os.path.join(ROOT, "_natives_" + str(int(time.time())))
os.makedirs(native_dir, exist_ok=True)
for nj in glob.glob(os.path.join(MC, "libraries", "**", "*natives-windows*.jar"), recursive=True):
    if "2.9.0" in nj or "2.9.2" in nj:
        continue
    with zipfile.ZipFile(nj) as z:
        for n in z.namelist():
            if n.lower().endswith((".dll", ".so", ".dylib")):
                with open(os.path.join(native_dir, os.path.basename(n)), "wb") as f:
                    f.write(z.read(n))

args = ver["minecraftArguments"]
for k, v in {
    "${auth_player_name}": "ChuangSheng", "${auth_session}": "0",
    "${version_name}": "1.6.4-MITE", "${game_directory}": MC,
    "${game_assets}": os.path.join(MC, "assets"), "${auth_access_token}": "0",
    "${auth_uuid}": "00000000000040008000000000000000",
}.items():
    args = args.replace(k, v)
import os as _os
_extra = _os.environ["SB_JVMARG"].split() if _os.environ.get("SB_JVMARG") else []
_xmx = _os.environ.get("MC_XMX", "1280M")
cmd = [JAVA, "-Xmx" + _xmx, "-Xms256M", "-XX:MaxMetaspaceSize=256M", "-XX:ReservedCodeCacheSize=128M", "-XX:G1PeriodicGCInterval=60000"] + _extra + ["-Djava.library.path=" + native_dir, "-cp", ";".join(cp), ver["mainClass"]] + args.split() + ["--assetIndex", "legacy"]
logf = open(os.path.join(ROOT, "_launch_bg.log"), "w", encoding="utf-8", errors="replace")
proc = subprocess.Popen(cmd, cwd=MC, stdout=logf, stderr=subprocess.STDOUT)
open(os.path.join(ROOT, "_launch_bg.pid"), "w").write(str(proc.pid))
print("started pid", proc.pid)
