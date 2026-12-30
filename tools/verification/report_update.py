"""보고서에서 도구가 생성한 검사 요약만 교체한다."""
import difflib
import hashlib
import os
import re
import stat
import tempfile
from dataclasses import dataclass
from pathlib import Path

START = "<!-- waterfall:checks "
END = "<!-- /waterfall:checks -->"


def digest(data):
    return hashlib.sha256(data).hexdigest()


def snapshot(root, path):
    # 링크·정션을 거쳐 다른 파일에 쓰거나 기존 링크를 교체하지 않는다.
    if path.resolve() != path or not path.is_relative_to(root) or path.is_symlink():
        raise ValueError("보고서 경로 이탈")
    if not path.exists():
        return None
    info = path.stat()
    if not stat.S_ISREG(info.st_mode) or info.st_nlink != 1:
        raise ValueError("일반 보고서 파일만 허용")
    return path.read_bytes()


@dataclass(frozen=True)
class Change:
    root: Path
    path: Path
    before: bytes | None
    after: bytes
    diff: str

    @property
    def token(self):
        old = digest(self.before) if self.before is not None else "new"
        return digest((old + digest(self.after)).encode())

    def apply(self, token):
        if token != self.token or snapshot(self.root, self.path) != self.before:
            raise ValueError("미리보기 후 변경")
        if self.before == self.after:
            return
        self.path.parent.mkdir(parents=True, exist_ok=True)
        if snapshot(self.root, self.path) != self.before:
            raise ValueError("보고서 변경")
        temp = None
        try:
            with tempfile.NamedTemporaryFile(dir=self.path.parent, delete=False) as stream:
                temp = Path(stream.name)
                stream.write(self.after)
                stream.flush()
                os.fsync(stream.fileno())
            if self.before is None:
                # 신규 생성은 동시에 생긴 파일을 절대 덮어쓰지 않는다.
                os.link(temp, self.path)
            else:
                temp.chmod(stat.S_IMODE(self.path.stat().st_mode))
                if snapshot(self.root, self.path) != self.before:
                    raise ValueError("적용 중 편집 감지")
                os.replace(temp, self.path)
        finally:
            if temp is not None:
                temp.unlink(missing_ok=True)


def generated_block(text):
    if text.count("waterfall:checks") != 2:
        return None
    match = re.search(r"(?m)^<!-- waterfall:checks ([0-9a-f]{64}) -->(\r?\n)"
                      r"([\s\S]*?)^<!-- /waterfall:checks -->(?=\r?$)", text)
    if not match or re.search(r"(?m)^## 검증 ", text[:match.start()]):
        return None
    old = match[3].replace("\r\n", "\n")
    if digest(old.encode()) != match[1]:
        return None
    return match


def prepare(root, relative, summary):
    if not re.fullmatch(r"aiworks/report/\d{4}_\d{2}/task_m\d+_\d+_report\.md", relative):
        raise ValueError("합본 경로 확인 필요")
    path = root / relative
    before = snapshot(root, path)
    body = summary.rstrip("\n") + "\n"
    marker = START + digest(body.encode()) + " -->"
    block = marker + "\n" + body + END
    if before is None:
        _, milestone, number, _ = path.stem.split("_")
        title = f"{milestone.upper()} · {number}"
        draft = (f"# {title} 결과 초안\n\n"
                 "<!-- 변경된 동작과 남은 제약을 먼저 설명하세요. -->\n\n"
                 "## 수락 결과\n\n<!-- 계획의 ID별로 입력과 관찰 결과, 재현 명령을 적으세요. -->\n\n"
                 + block + "\n")
        return Change(root, path, None, draft.encode(), draft)

    text = before.decode("utf-8")
    match = generated_block(text)
    if not match:
        return None
    old = match[3].replace("\r\n", "\n")
    after = text[:match.start()] + block.replace("\n", match[2]) + text[match.end():]
    diff = difflib.unified_diff(old.splitlines(), body.splitlines(), "기존 검사", "새 검사", lineterm="")
    return Change(root, path, before, after.encode(), "\n".join(diff))
