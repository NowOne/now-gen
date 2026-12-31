"""#11 설치 JAR을 신뢰 기준으로 삼아 외부 조립 결과의 런타임을 비교한다."""
import argparse
import hashlib
import json
from pathlib import Path
from zipfile import ZipFile

PIN = "2b8b5333699d1539857066b49d75fa679b23b31e76d84971cfb55ed1aaaa96ac"
VERSION = "1.0.0-verify.11"
ROOT = Path(__file__).resolve().parents[2]


def digest(path):
    with path.open("rb") as file:
        return hashlib.file_digest(file, "sha256").hexdigest()


def libraries(path):
    result = {}
    with ZipFile(path) as jar:
        for name in jar.namelist():
            if name.startswith("BOOT-INF/lib/") and name.endswith(".jar"):
                key = Path(name).name
                if key in result:
                    raise ValueError(f"중복 파일 {key}")
                result[key] = hashlib.sha256(jar.read(name)).hexdigest()
    return result


def compare(candidate, projects):
    if digest(candidate) != PIN:
        raise ValueError("#11 기준 파일 불일치")
    libs = libraries(candidate)
    coordinates = (ROOT / "aiworks/report/2027-01/cms11/platform-runtime.txt").read_text().splitlines()
    expected = {f"{line.split(':')[1]}-{VERSION}.jar" for line in coordinates}
    if len(expected) != 77 or not expected <= libs.keys():
        raise ValueError("플랫폼 좌표 누락")
    report = {"version": VERSION, "candidate": PIN, "platform": {n: libs[n] for n in sorted(expected)}}
    for name in ("A", "B", "minimal"):
        build = projects / name / "build"
        path = build / "libs/now-msa-minimal-consumer.jar"
        actual = libraries(path)
        modules = (build / "reports/platform-runtime.txt").read_text().splitlines()
        wanted = [x for x in coordinates if name != "minimal" or not x.startswith("com.nowone:now-cms-")]
        if modules != wanted or any(libs.get(k) != v for k, v in actual.items()):
            raise ValueError(f"{name} 패키지 변경")
        if name != "minimal" and libs != actual:
            raise ValueError(f"{name} 의존성 누락")
        if name == "A" and digest(path) != PIN:
            raise ValueError("홈페이지 JAR 불일치")
        if name == "minimal" and any(k.startswith("now-cms-") for k in actual):
            raise ValueError("최소 구성에 CMS가 포함됨")
        report[name] = {"sha256": digest(path), "platformCount": len(modules), "libraries": len(actual)}
    return report


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("candidate", type=Path)
    parser.add_argument("projects", type=Path)
    args = parser.parse_args()
    print(json.dumps(compare(args.candidate, args.projects), indent=2))
