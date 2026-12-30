"""#323 전용. 이전 Git 보관본과 현재 기본 구성에서 관리자 실행 JAR 두 개를 준비한다."""
import hashlib
import io
import json
from pathlib import Path
import shutil
import subprocess
import sys
import tempfile
import zipfile

PREVIOUS = "5c15d47e22efedb2e1d1ffbacbc8d03bdae017e3"
CURRENT = "833c7e2805e8b76c3fc76e5e5938b2f682d25927"
OUT = Path("build/323")
MODULE = Path("now-mvc-server/now-admin-mvc-server")
TASK = ":now-mvc-server:now-admin-mvc-server:bootJar"


def digest(data):
    return hashlib.sha256(data).hexdigest()


def build(source, dest):
    with (dest / "build.log").open("wb") as log:
        subprocess.run([str((source / "gradlew.bat").resolve()), "--offline", "--max-workers=4", TASK],
                       cwd=source, stdout=log, stderr=subprocess.STDOUT, check=True)
    shutil.copyfile(source / MODULE / "build/libs/now-admin-mvc-server-1.0.0-SNAPSHOT.jar", dest / "app.jar")


def inspect(jar, commit):
    with zipfile.ZipFile(jar) as app:
        server = app.read("META-INF/MANIFEST.MF").decode()
        assert "Start-Class:" in server
        web = [n for n in app.namelist() if n.startswith("BOOT-INF/lib/now-cm-webui-")]
        assert len(web) == 1
        config = {n: digest(app.read(n)) for n in app.namelist() if n.startswith("BOOT-INF/classes/application")}
        assert config
        with zipfile.ZipFile(io.BytesIO(app.read(web[0]))) as ui:
            html = ui.read("templates/admin/adminHrDeptUser.html")
            assert (b"nowJsSample" in html) == (commit == CURRENT)
            assert not any(n.endswith("vite/department-users.html") for n in ui.namelist())
            assets = {n.removeprefix("META-INF/resources"): digest(ui.read(n))
                      for n in ui.namelist() if "/nowjs/2.0.0/dist/js/" in n and n.endswith(".js")}
            assert len(assets) == 4
            return dict(commit=commit, jar=digest(jar.read_bytes()), library=digest(app.read(web[0])),
                        template=digest(html), assets=assets, config=config)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    if sys.argv[1:] == ["--build"]:
        subprocess.run(["git", "diff", "--quiet", CURRENT, "--", "now-*", "gradle*", "*.gradle"], check=True)
        with tempfile.TemporaryDirectory(dir=OUT) as tmp:
            snapshot = Path(tmp) / "now-msa"
            archive = Path(tmp) / "source.zip"
            subprocess.run(["git", "archive", "--format=zip", "-o", str(archive), PREVIOUS], check=True)
            with zipfile.ZipFile(archive) as src:
                src.extractall(snapshot)
            for name, source in [("previous", snapshot), ("current", Path.cwd())]:
                dest = OUT / name
                dest.mkdir(exist_ok=True)
                print("building", name, flush=True)
                build(source, dest)
    elif sys.argv[1:] != ["--check"]:
        raise SystemExit("use --build or --check")
    result = {key: inspect(OUT / key / "app.jar", commit)
              for key, commit in [("previous", PREVIOUS), ("current", CURRENT)]}
    a, b = result.values()
    assert a["jar"] != b["jar"] and a["template"] != b["template"]
    assert a["assets"] == b["assets"] and a["config"] == b["config"]
    manifest = OUT / "builds.json"
    if sys.argv[1] == "--build":
        manifest.write_text(json.dumps(result, indent=2), encoding="utf8")
    assert result == json.loads(manifest.read_text(encoding="utf8"))
    for key, row in result.items():
        print(key, row["jar"], row["library"], row["template"])
    print(b["assets"])


if __name__ == "__main__":
    main()
