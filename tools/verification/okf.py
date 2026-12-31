"""OKF 메타데이터를 해석 없이 분리하고 원문 그대로 보존한다 (표준 라이브러리 전용)."""
from pathlib import Path


def split(text):
    """닫힌 YAML 봉투와 본문을 반환한다. 메타데이터의 공백·줄바꿈도 유지한다."""
    lines = text.splitlines(keepends=True)
    if not lines or lines[0].rstrip("\r\n") != "---":
        return "", text
    for i, line in enumerate(lines[1:], 1):
        if line.rstrip("\r\n") == "---":
            return "".join(lines[:i + 1]), "".join(lines[i + 1:])
    raise ValueError("닫히지 않은 YAML frontmatter")


def read(path):
    with Path(path).open(encoding="utf-8", newline="") as stream:
        return stream.read()


def body(text):
    return split(text)[1].lstrip("\r\n")


def preserve(path, text):
    """본문을 재생성할 때 기존 봉투만 붙인다. 새 메타데이터는 만들지 않는다."""
    if not Path(path).exists():
        return text
    metadata, old_body = split(read(path))
    separator = old_body[:len(old_body) - len(old_body.lstrip("\r\n"))] if metadata else ""
    return metadata + separator + text


def visible(path, root):
    return not any(part.startswith(".") for part in path.relative_to(root).parts)
