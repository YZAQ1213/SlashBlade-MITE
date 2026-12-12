import json, os, subprocess, sys, time, shutil, zipfile, glob, re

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

native_jars = glob.glob(os.path.join(MC, "libraries", "**", "*natives-windows*.jar"), recursive=True)
native_dir = os.path.join(ROOT, "_natives_" + str(int(time.time())))
os.makedirs(native_dir, exist_ok=True)
for nj in native_jars:
    if "2.9.0" in nj or "2.9.2" in nj:
        continue
    with zipfile.ZipFile(nj) as z:
        for n in z.namelist():
            if n.lower().endswith((".dll", ".so", ".dylib")):
                with open(os.path.join(native_dir, os.path.basename(n)), "wb") as f:
                    f.write(z.read(n))
print("natives:", sorted(os.listdir(native_dir)))

args = ver["minecraftArguments"]
subs = {
    "${auth_player_name}": "ChuangSheng",
    "${auth_session}": "0",
    "${version_name}": "1.6.4-MITE",
    "${game_directory}": MC,
    "${game_assets}": os.path.join(MC, "assets"),
    "${auth_access_token}": "0",
    "${auth_uuid}": "00000000000040008000000000000000",
}
for k, v in subs.items():
    args = args.replace(k, v)
cmd = [JAVA, "-Xmx2G", "-Djava.library.path=" + native_dir,
       "-cp", ";".join(cp), ver["mainClass"]] + args.split() + ["--assetIndex", "legacy"]

logpath = os.path.join(ROOT, "_launch.log")
logf = open(logpath, "w", encoding="utf-8", errors="replace")
proc = subprocess.Popen(cmd, cwd=MC, stdout=logf, stderr=subprocess.STDOUT)
print("pid", proc.pid)

game_log = os.path.join(MC, "logs", "latest.log")
deadline = time.time() + 210
while time.time() < deadline:
    time.sleep(4)
    if proc.poll() is not None:
        print("process exited", proc.returncode)
        break
    try:
        txt = open(game_log, encoding="utf-8", errors="replace").read()
    except Exception:
        continue
    if "chuangsheng" in txt and ("已注册配方" in txt or "CONFLICT" in txt or "Missing resource" in txt):
        break

txt = open(logpath, encoding="utf-8", errors="replace").read()
print("=== stdout tail ===")
print(txt[-2500:])
if os.path.exists(game_log):
    print("=== game log lines of interest ===")
    for line in open(game_log, encoding="utf-8", errors="replace").read().splitlines():
        if re.search(r"chuangsheng|创生|CONFLICT|Missing resource|Loaded .* mods|Stopping|ERROR|FATAL|Narrator", line):
            print(line[:400])
print("still running:", proc.poll() is None, "pid", proc.pid)