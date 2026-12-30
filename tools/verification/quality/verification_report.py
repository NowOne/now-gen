"""커밋 전과 승인 후에 같은 형식으로 최신 독립 검증 근거를 읽는다."""
import argparse
import re
from pathlib import Path


def verification_sections(text):
    # 후속 설명 제목과 구분하되 잘못된 새 회차가 이전 PASS로 돌아가지 않게 한다.
    return re.split(r"(?m)^## 검증 (?=\d|[^\n]*회차|FINAL\b|STAGE\b)", text)[1:]


def final_attempt(section):
    match = re.fullmatch(r"([1-9]\d*)회차 · FINAL", section.split("\n", 1)[0].rstrip())
    return int(match[1]) if match else None


def latest_final(text):
    sections = verification_sections(text)
    if not sections:
        raise ValueError("검증 회차 제목이 필요합니다")
    lines = sections[-1].splitlines()
    attempt = final_attempt(sections[-1])
    if attempt is None:
        raise ValueError("마지막 회차 제목을 확인하세요. 예시는 '## 검증 1회차 · FINAL'입니다")
    candidates = [line for line in lines if line.startswith("- 검증 HEAD")]
    if len(candidates) != 1:
        raise ValueError("최신 FINAL의 검증 HEAD는 한 건이어야 합니다")
    proof = re.fullmatch(r"- 검증 HEAD ([a-f0-9]{40}) · 트리 ([a-f0-9]{40})", candidates[0])
    if not proof:
        raise ValueError("최신 FINAL에 '- 검증 HEAD <전체 SHA> · 트리 <전체 SHA>' 한 줄이 필요합니다")
    if [line for line in lines if line.startswith("- 판정 ")] != ["- 판정 PASS"]:
        raise ValueError("최신 FINAL의 '- 판정 PASS' 한 줄을 확인하세요. 근거는 다음 줄에 적습니다")
    return attempt, proof[1], proof[2]


def validate_report(text, attempt, head, tree):
    number, commit, candidate = latest_final(text)
    if (attempt is not None and attempt != number) or (commit, candidate) != (head, tree):
        raise ValueError("최신 FINAL 회차·후보·판정이 일치하지 않습니다")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description="독립 검증 보고서의 최신 FINAL 형식만 확인합니다.")
    parser.add_argument("report", type=Path)
    args = parser.parse_args()
    try:
        attempt, head, tree = latest_final(args.report.read_text(encoding="utf-8"))
    except (OSError, ValueError) as error:
        parser.error(str(error))
    print(f"형식 확인 · FINAL {attempt}회차 · HEAD {head} · 트리 {tree}")
