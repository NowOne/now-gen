"""#324의 실제 관리자 JAR 자산 격리와 브라우저 응답 해시를 대조한다."""

import argparse
import hashlib
import io
import json
import subprocess
from pathlib import Path
import zipfile

ROOT = Path("build/324")
RESOURCE_ROOT = Path("now-cm/now-cm-webui/src/main/resources")
PREFIX = "META-INF/resources/webjars/nowjs/2.0.0/"


def digest(data):
    return hashlib.sha256(data).hexdigest()


def inspect_jar(jar, selection):
    with zipfile.ZipFile(jar) as app:
        modules = [
            name for name in app.namelist()
            if name.startswith("BOOT-INF/lib/now-cm-webui-")
        ]
        assert len(modules) == 1
        ui_data = app.read(modules[0])
        config = {
            name: digest(app.read(name))
            for name in app.namelist()
            if name.startswith("BOOT-INF/classes/application") and not name.endswith("/")
        }
    with zipfile.ZipFile(io.BytesIO(ui_data)) as ui:
        names = set(ui.namelist())
        legacy_sample = any(
            name.startswith(PREFIX + "vite/") and not name.endswith("/")
            for name in names
        )
        new_app = any(
            name.startswith(PREFIX + "dist/app/") and not name.endswith("/")
            for name in names
        )
        assert legacy_sample == ("sample" in selection), (jar, "sample", selection)
        assert new_app == ("app" in selection), (jar, "app", selection)
        assert ("templates/vite/department-users.html" in names) == legacy_sample
        assert ("templates/nowjs-app/department-users.html" in names) == new_app
        assets = {
            name.removeprefix("META-INF/resources"): digest(ui.read(name))
            for name in names
            if name.startswith(PREFIX + "dist/js/") and name.endswith(".js")
        }
        base = {
            name: digest(ui.read(name))
            for name in names
            if name.startswith(PREFIX + "base/") and not name.endswith("/")
        }
        base_root = RESOURCE_ROOT / (PREFIX + "base")
        tracked_paths = subprocess.check_output(
            ["git", "ls-files", "-z", "--", str(base_root)]
        ).decode().rstrip("\0").split("\0")
        source_base = {
            Path(name).relative_to(RESOURCE_ROOT).as_posix(): digest(Path(name).read_bytes())
            for name in tracked_paths if name
        }
        assert len(assets) == 4
        assert base == source_base, "JAR base와 현재 Git 원본이 일치해야 한다"
        result = {
            "jar": digest(jar.read_bytes()),
            "webui": digest(ui_data),
            "legacy": assets,
            "base": digest(json.dumps(base, sort_keys=True).encode()),
            "baseCount": len(base),
            "config": config,
            "template": digest(ui.read("templates/admin/adminHrDeptUser.html")),
            "hrPageScript": digest(ui.read(PREFIX + "base/pagejs/hr/admin.hr.dept.user.js")),
        }
        if new_app:
            manifest_path = PREFIX + "dist/app/.vite/manifest.json"
            manifest = json.loads(ui.read(manifest_path))
            entry = manifest["src/app.ts"]
            assert entry["isEntry"] and entry["css"]
            result["app"] = {
                "/webjars/nowjs/2.0.0/dist/app/" + file: digest(
                    ui.read(PREFIX + "dist/app/" + file)
                )
                for file in [entry["file"], *entry["css"]]
            }
            result["manifest"] = digest(ui.read(manifest_path))
        if legacy_sample:
            assert PREFIX + "vite/.vite/manifest.json" not in names
            result["sample"] = {
                name.removeprefix("META-INF/resources"): digest(ui.read(name))
                for name in names if name.startswith(PREFIX + "vite/assets/")
                and not name.endswith("/")
            }
    return result


def compare_browser(result, path):
    evidence = json.loads(path.read_text())
    assert evidence["result"] == "PASS"
    context = evidence["contextPath"]
    actual = {
        name.removeprefix(context): sha
        for name, sha in evidence["legacyAssets"].items()
    }
    assert actual == result["legacy"]
    assert evidence["hrPageScriptHash"] == result["hrPageScript"]
    variant = evidence["variant"]
    if variant == "base":
        assert evidence["legacyRead"] == [6, 1]
        assert evidence["a2uiRead"] == [6, 1]
        return
    actual = {
        name.removeprefix(context): sha
        for name, sha in evidence["assetHashes"].items()
    }
    assert actual == result[variant], variant
    assert all(visit["sampleNodes"] == 1 for visit in evidence["visits"])


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("name")
    parser.add_argument("selection", choices=("base", "sample", "app", "sample-app"))
    parser.add_argument("--browser", type=Path)
    args = parser.parse_args()
    result = inspect_jar(ROOT / f"{args.name}.jar", args.selection)
    if args.name != "default-start":
        initial = json.loads((ROOT / "default-start.json").read_text())
        for key in ("legacy", "base", "baseCount", "config", "template", "hrPageScript"):
            assert result[key] == initial[key], (args.name, key)
    if args.browser:
        compare_browser(result, args.browser)
    (ROOT / f"{args.name}.json").write_text(json.dumps(result, indent=2, sort_keys=True))
    print(
        args.name, "JAR", result["jar"], "WebUI", result["webui"],
        "legacy", len(result["legacy"]), "app", len(result.get("app", {})),
        "sample", len(result.get("sample", {})),
    )


if __name__ == "__main__":
    main()
