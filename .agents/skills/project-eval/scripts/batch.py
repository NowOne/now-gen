"""저장소 루트에서 하위 프로젝트와 보고서 경로를 조회한다. 파일을 쓰거나 Gradle을 실행하지 않는다."""
import argparse
from datetime import datetime, timedelta, timezone
from itertools import count
import json
from pathlib import Path
import re
import sys

sys.path.insert(0, str(Path(__file__).resolve().parents[4] / 'tools/verification'))
from docs_contracts import read_modules


REPORTS = Path("aiworks/agents/evaluation/reports/projects")


def descendants(parent):
    if not re.fullmatch(r"[\w-]+(?:/[\w-]+)*", parent) or not Path(parent).is_dir():
        raise ValueError("저장소 내 프로젝트 상대 경로를 지정하세요")
    selected = {":" + name: folder for name, folder in sorted(read_modules().items())
                if folder.startswith(parent + "/")}
    if not selected:
        raise ValueError("등록된 하위 프로젝트가 없습니다. 단일 평가는 --all 없이 요청하세요")
    for folder in selected.values():
        path = Path(folder)
        if path.resolve() != path.absolute():
            raise ValueError(f"프로젝트 경로에 심볼릭 링크가 있습니다 {path}")
        if not (path / "build.gradle").is_file():
            raise ValueError(f"등록된 하위 프로젝트에 build.gradle이 없습니다 {path}")
    return selected


def plan(parent, projects, run):
    reports = {key: (REPORTS / folder / f"{run}.md").as_posix()
               for key, folder in projects.items()}
    summary = REPORTS / parent / "_all" / f"{run}.md"
    for path in [summary, *map(Path, reports.values())]:
        if path.resolve() != path.absolute():
            raise ValueError(f"보고서 경로에 심볼릭 링크가 있습니다 {path}")
    return dict(run=run, summary=summary.as_posix(), projects=reports)


def next_plan(parent, projects):
    day = datetime.now(timezone(timedelta(hours=9))).date().isoformat()
    for n in count(1):
        data = plan(parent, projects, day if n == 1 else f"{day}-{n:02d}")
        if not any(Path(p).exists() for p in [data["summary"], *data["projects"].values()]):
            return data


def check_reports(data):
    summary = Path(data["summary"])
    rows = {}
    for line in summary.read_text(encoding="utf-8").splitlines():
        cells = line.strip().strip("|").split("|")
        key = cells[0].strip().strip("`")
        if len(cells) > 1 and re.fullmatch(r"(?::[a-z][a-z0-9-]*)+", key):
            if key in rows or key not in data["projects"]:
                raise ValueError(f"중복 또는 대상 밖 프로젝트 {key}")
            rows[key] = re.findall(r"\]\(([^)]+\.md)\)", line)
    errors = []
    for key, name in data["projects"].items():
        report = Path(name)
        expected = "../" + report.relative_to(summary.parent.parent).as_posix()
        if rows.get(key, []).count(expected) != 1:
            errors.append(f"{key} 종합표 행 또는 링크 확인 필요 {expected}")
        if not report.is_file() or not report.read_text(encoding="utf-8").strip():
            errors.append(f"{key} 보고서 누락 또는 빈 파일 {report}")
    if errors:
        raise ValueError("\n".join(errors))


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("parent", help="상위 프로젝트 경로 (예: components/organization)")
    parser.add_argument("--check", help="보고서와 종합표 링크를 확인할 회차 (YYYY-MM-DD 또는 YYYY-MM-DD-NN)")
    args = parser.parse_args()
    try:
        projects = descendants(args.parent)
        if args.check is None:
            data = next_plan(args.parent, projects)
        else:
            if not re.fullmatch(r"\d{4}-\d{2}-\d{2}(-\d{2,})?", args.check):
                raise ValueError("검사할 회차 형식을 확인하세요")
            data = plan(args.parent, projects, args.check)
            check_reports(data)
    except (OSError, ValueError) as error:
        parser.error(str(error))
    print(json.dumps(data, indent=2, ensure_ascii=False))


if __name__ == "__main__":
    main()
