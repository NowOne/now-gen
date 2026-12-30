"""P4 읽기 전용 비교. 기존 관측과 품질 근거를 수정하지 않는다."""
from collections import defaultdict
from fractions import Fraction
from statistics import median

AREAS = ("ui", "backend", "quality")
PROBLEMS = ("검사 누락", "기록 손실", "오판", "추적 실패")
QUOTA = 2


def complete(row):
    return (row["copies"] is not None and row["active_s"] is not None
            and (row["group"] == "pilot" or row["active_s"] > 0))


def match(rows):
    groups = defaultdict(lambda: {"manual": [], "pilot": []})
    for row in rows:
        if row.get("finished") and row["area"] in AREAS:
            key = tuple(row[k] for k in ("area", "tier", "risk", "mode", "conditions"))
            groups[key][row["group"]].append(row)
    pairs = []
    # 관측 누락으로 뒤의 완전한 쌍을 막지 않는다. 감소율을 보고 짝을 고르지 않는다.
    def order(row):
        return not complete(row), row["started"], row["issue"]

    for group in groups.values():
        pairs.extend(zip(sorted(group["manual"], key=order), sorted(group["pilot"], key=order)))
    return sorted(pairs, key=lambda pair: (not all(map(complete, pair)), max(r["started"] for r in pair),
                                           pair[0]["issue"], pair[1]["issue"]))


def metric(pairs, label, target, field):
    values = []
    for a, b in pairs:
        if field == "chars":
            x, y = (r["plan_chars"] + r["report_chars"] for r in (a, b))
        else:
            x, y = a[field], b[field]
        if x is None or y is None or (field != "copies" and x == 0):
            continue
        values.append((x, y))
    rate = delta = None
    if values and field == "copies":
        base = sum(x for x, _ in values)
        delta = base - sum(y for _, y in values)
        if base:
            rate = Fraction(100 * delta, base)
    elif values:
        rate = median(Fraction(100 * (x - y), x) for x, y in values)
    return dict(label=label, target=target, count=len(values), rate=rate, delta=delta)


def quality(row, review):
    if not isinstance(review, dict):
        raise ValueError("이슈별 품질 근거는 객체로 지정하세요")
    problems = review.get("problems")
    if problems is None:
        return "근거 대기"
    if not isinstance(problems, list) or any(p not in PROBLEMS for p in problems):
        raise ValueError("품질 위반 항목을 확인하세요")
    if problems:
        return ", ".join(problems)
    for name in ("approval", "verification"):
        ref = review.get(name)
        if not isinstance(ref, str) or not ref.strip() or ref.strip().upper() in ("NA", "PENDING"):
            return "근거 대기"
    kind = review.get("kind")
    if kind == "self":
        if row["risk"] != "LOW" and row["tier"] != "LIGHT":
            return "근거 대기"
    elif kind != "independent" or row["risk"] == "LOW":
        return "근거 대기"
    return "확인"


def validate_row(row):
    if row["group"] not in ("manual", "pilot") or row["area"] not in (*AREAS, "other"):
        raise ValueError("유형과 비교군을 확인하세요")
    if not row.get("finished"):
        return
    for field in ("conditions", "plan_chars", "report_chars", "active_s", "copies"):
        value = row[field]
        if value is None and field in ("active_s", "copies"):
            continue
        minimum = 1 if field in ("conditions", "report_chars") else 0
        if type(value) is not int or value < minimum:
            raise ValueError(f"{row['issue']}의 {field} 관측값을 확인하세요")


def evaluate(rows, evidence):
    for row in rows:
        validate_row(row)
    issues = {r["issue"] for r in rows}
    if len(issues) != len(rows) or len({i.rsplit("#", 1)[0] for i in issues}) > 1:
        raise ValueError("중복 이슈 또는 프로젝트 혼합. --project로 한 프로젝트를 선택하세요")
    if not isinstance(evidence, dict) or set(evidence) - issues:
        raise ValueError("품질 근거의 이슈 키가 측정 목록과 다릅니다")
    reviews = {r["issue"]: quality(r, evidence.get(r["issue"], {})) for r in rows}
    pairs = match(rows)
    chosen = []
    for area in AREAS:
        chosen.extend([p for p in pairs if p[0]["area"] == area][:QUOTA])
    metrics = [metric(chosen, "직접 작성량", 50, "chars"), metric(chosen, "중복 전사", 80, "copies"),
               metric(chosen, "순처리 시간", 20, "active_s")]
    if any(v not in ("근거 대기", "확인") for v in reviews.values()):
        status = "자동 쓰기 중단"
    elif any(m["count"] < len(AREAS) * QUOTA or m["rate"] is None for m in metrics):
        status = "측정 대기"
    elif any(reviews[r["issue"]] != "확인" for pair in chosen for r in pair):
        status = "품질 근거 대기"
    else:
        status = "목표 충족" if all(m["rate"] >= m["target"] for m in metrics) else "목표 미달"
    return dict(status=status, metrics=metrics, pairs=chosen, reviews=reviews)


def progress(rows, result):
    """R4가 고른 쌍을 그대로 사용한다. 결측과 승인 대기를 따로 센다."""
    pairs = result["pairs"]
    reviews = result["reviews"]
    full = [pair for pair in pairs if all(map(complete, pair))]
    checked = sum(all(reviews[r["issue"]] == "확인" for r in pair) for pair in full)
    total = len(AREAS) * QUOTA
    lines = [f"R7 · 지표 완비 {len(full)}/{total}쌍 · 품질까지 확인 {checked}/{total}쌍"]
    if len(full) == total and not sum(manual["copies"] for manual, _ in full):
        lines.append("수동 전사 합계가 0이므로 전사 감소율은 NA입니다. 횟수 차이를 확인하세요.")

    used = {r["issue"] for pair in full for r in pair}
    for area in AREAS:
        sample = [p for p in pairs if p[0]["area"] == area]
        finished = [r for r in rows if r["area"] == area and r.get("finished")]
        manual = sum(r["group"] == "manual" for r in finished)
        count = sum(pair[0]["area"] == area for pair in full)
        gap = QUOTA - count
        lines.append(f"{area} {len(sample)}/{QUOTA}쌍 · 종료 수동 {manual}건 / 시범 {len(finished)-manual}건"
                     f" · 지표 완비 {count}쌍 · 부족 {gap}쌍")
        for first, second in sample:
            lines.append(f"  수동 {first['issue']} / 시범 {second['issue']}")
            if first["active_s"] == 0 and second["active_s"] is not None:
                lines.append(f"  순처리 시간 기준 0초 · 수동-시범 {-second['active_s']}초")
        if not gap or result["status"] == "자동 쓰기 중단":
            continue
        # 일부 지표만 비교한 쌍에서도 관측이 온전한 쪽은 이후 새 짝을 만날 수 있다.
        candidates = [r for r in finished if complete(r) and r["issue"] not in used
                      and reviews[r["issue"]] == "확인"]
        for row in sorted(candidates, key=lambda r: (r["started"], r["issue"]))[:gap]:
            other = "시범" if row["group"] == "manual" else "수동"
            lines.append(f"  {other} 후보 필요 · {row['issue']} · {row['tier']} {row['risk']} {row['mode']}"
                         f" · 조건 {row['conditions']}개")
    return lines


def summary(rows, evidence):
    result = evaluate(rows, evidence)
    pairs = result["pairs"]
    pending = sum(not r.get("finished") for r in rows)
    lines = [f"R4 · {result['status']} · 비교 {len(pairs)}/6쌍 · 진행 중 {pending}건"]
    lines.extend(progress(rows, result))
    for m in result["metrics"]:
        rate = m["rate"]
        value = "NA" if rate is None else f"{float(rate):.2f}%"
        if rate is None and m["delta"] is not None:
            value += f" (수동 합계 0, 수동-시범 {m['delta']}회)"
        lines.append(f"{m['label']} 감소 {value} · {m['count']}/6쌍 · 목표 {m['target']}%")
    used = {r["issue"] for pair in pairs for r in pair}
    for row in sorted(rows, key=lambda r: r["issue"]):
        issue = row["issue"]
        state = "선정" if issue in used else "미선정"
        if not row.get("finished"):
            state = "진행 중"
        elif row["area"] not in AREAS:
            state = "비교 유형 밖"
        missing = [k for k in ("active_s", "copies", "editing_s") if row.get("finished") and row[k] is None]
        review = result["reviews"][issue]
        if review == "확인":
            review += " (자체)" if evidence[issue]["kind"] == "self" else " (독립)"
        lines.append(f"{issue} · {row['area']} {row['group']} · {state} · 품질 {review}"
                     + (" · NA " + ", ".join(missing) if missing else ""))
    lines.append("확정 전 수치는 참고용입니다. 이 명령은 승인·자동 쓰기 설정을 변경하지 않습니다.")
    return "\n".join(lines)
