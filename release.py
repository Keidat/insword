"""Run at repository root after gradle clean build."""
from pathlib import Path
from zipfile import ZipFile, ZipInfo
from hashlib import sha1, sha256
import os, re, shutil, subprocess, sys

subprocess.run([sys.executable, "verify_pack.py"], check=True)
descriptor = Path("src/main/resources/plugin.yml").read_bytes()
version = re.search(rb"^version: (\d+\.\d+\.\d+)\r?$", descriptor, re.M)[1].decode()
if os.getenv("GITHUB_REF_TYPE") == "tag" and os.environ["GITHUB_REF_NAME"] != "v"+version:
    sys.exit("Git tag and plugin.yml version differ")
out = Path("dist")
out.mkdir(exist_ok=True)
jar = out / f"Saint-{version}.jar"
source = Path("build/libs") / jar.name
with ZipFile(source) as z:
    if z.read("plugin.yml") != descriptor or "saint/Saint.class" not in z.namelist():
        sys.exit("Rebuild the plugin")
shutil.copyfile(source, jar)
pack = out / f"Saint-Pack-{version}.zip"
root = Path("pack")
with ZipFile(pack,"w") as z:
    for path in sorted(root.rglob("*")):
        name = path.relative_to(root).as_posix()
        if path.is_file() and (name in ("pack.mcmeta","pack.png") or
                (name.startswith("assets/") and path.suffix in (".png",".json",".mcmeta"))):
            z.writestr(ZipInfo(name),path.read_bytes())
with ZipFile(pack) as z:
    z.read("pack.mcmeta")
    z.read("assets/minecraft/items/iron_sword.json")
(out/"SHA256SUMS.txt").write_text("".join(
    f"{sha256(p.read_bytes()).hexdigest()}  {p.name}\n" for p in (jar,pack)))
digest = sha1(pack.read_bytes()).hexdigest()
repo = os.getenv("GITHUB_REPOSITORY","OWNER/REPO")
url = f"https://github.com/{repo}/releases/download/v{version}/{pack.name}"
(out/"server-pack.txt").write_text(f"resource-pack={url}\nresource-pack-sha1={digest}\n")
print(jar, pack, digest)
