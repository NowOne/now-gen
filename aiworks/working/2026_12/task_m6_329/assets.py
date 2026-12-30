"""선택·기본·표본 JAR의 기존 자산과 선택 청크를 대조한다."""
import hashlib
import io
import json
import re
import sys
from pathlib import Path
from zipfile import ZipFile


def digest(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()


def inspect(path: Path) -> dict:
    with ZipFile(path) as jar:
        webui = next(name for name in jar.namelist()
                     if name.startswith("BOOT-INF/lib/now-cm-webui-") and name.endswith(".jar"))
        with ZipFile(io.BytesIO(jar.read(webui))) as ui:
            files = {name: ui.read(name) for name in ui.namelist() if not name.endswith("/")}
    old = {name: digest(data) for name, data in files.items()
           if "/base/" in name or ("/dist/js/" in name and name.endswith(".min.js"))}
    maps = {name: json.loads(data) for name, data in files.items()
            if "/dist/js/" in name and name.endswith(".min.js.map")}
    app = sorted(name for name in files if "/dist/app/" in name)
    sample = sorted(name for name in files if "META-INF/resources/webjars/nowjs/2.0.0/vite/" in name)
    return {"old": old, "maps": maps, "app": app, "sample": sample,
            "sha256": digest(path.read_bytes())}


def normalize_map(value: dict) -> dict:
    content = json.dumps(value, ensure_ascii=False).replace("\\\\", "/")
    return json.loads(re.sub(r"/wt/task\d+/", "/wt/task/", content))


def main() -> None:
    baseline, selected, base, sample = [inspect(Path(name)) for name in sys.argv[1:5]]
    assert sum("/base/" in name for name in baseline["old"]) == 535
    assert sum(name.endswith(".min.js") and "/dist/js/" in name for name in baseline["old"]) == 4
    assert len(baseline["maps"]) == 4
    for result in (selected, base, sample):
        assert result["old"] == baseline["old"]
        assert {k: normalize_map(v) for k, v in result["maps"].items()} == {
            k: normalize_map(v) for k, v in baseline["maps"].items()
        }
    assert selected["maps"] == base["maps"] == sample["maps"]
    assert not base["app"] and not base["sample"]
    assert not sample["app"] and len(sample["sample"]) == 3
    assert not selected["sample"] and len(selected["app"]) == 5
    assert any(re.search(r"/ai-.*\.js$", name) for name in selected["app"])
    report = {name: {"sha256": result["sha256"], "legacyEqual": True,
                      "app": len(result["app"]), "sample": len(result["sample"])}
              for name, result in (("selected", selected), ("base", base), ("sample", sample))}
    report["legacy"] = {"base": 535, "js": 4, "maps": 4, "previousWorktreePathNormalized": True}
    Path(sys.argv[5]).write_text(json.dumps(report, indent=2), encoding="utf-8")
    print(json.dumps(report, indent=2))


if __name__ == "__main__":
    main()
