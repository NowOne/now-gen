"""품질 산출물을 한국 날짜와 시작 시각으로 구분한다."""
import re
from datetime import datetime, timedelta, timezone
from itertools import count
from pathlib import Path

import domains
from collect_am import ROOT

OUTPUT = ROOT / "aiworks/quiality"
KST = timezone(timedelta(hours=9))
DATE = r"\d{4}-\d{2}-\d{2}"
TIME = r"\d{2}-\d{2}-\d{2}"


def now():
    return datetime.now(KST)


def label(selected):
    if set(selected) == set(domains.REGISTRY):
        return "all"
    names = "_".join(selected)
    return names if len(names) <= 45 else f"{selected[0]}_and_{len(selected)-1}"


def create(parent, name):
    if parent.resolve() != parent.absolute() or not re.fullmatch(r"[a-zA-Z0-9_-]+", name):
        raise ValueError("품질 결과 경로 확인 필요")
    parent.mkdir(parents=True, exist_ok=True)
    for n in count(1):
        folder = parent / (name if n == 1 else f"{name}_{n:03d}")
        try:
            folder.mkdir()
            return folder
        except FileExistsError:
            continue


def run_folder(kind, selected, suffix="", *, output=None):
    stamp = now()
    parent = (output or OUTPUT) / stamp.strftime("%Y-%m-%d") / kind
    return create(parent, stamp.strftime("%H-%M-%S_") + label(selected) + suffix)


def phase_folder(root, phase):
    return create(root, now().strftime("%Y-%m-%d_%H-%M-%S_") + phase)


def previous_scan(reference):
    """출력된 폴더 경로와 이전 버전의 실행 ID를 모두 지원한다."""
    if re.fullmatch(r"[0-9a-f]{32}", reference):
        matches = [p.parent for p in OUTPUT.glob("*/improve-quality/*/legacy-id.txt")
                   if p.resolve() == p and p.read_text(encoding="ascii").strip() == reference]
        if len(matches) != 1:
            raise ValueError("이전 분석의 날짜별 폴더를 지정하세요")
        folder = matches[0]
    else:
        folder = ROOT / Path(reference)
    rel = folder.relative_to(OUTPUT).as_posix()
    source = folder / "inventory.json"
    if not re.fullmatch(rf"{DATE}/improve-quality/{TIME}_[a-zA-Z0-9_-]+", rel) or source.resolve() != source:
        raise ValueError("이전 분석 결과 경로 확인 필요")
    return source
