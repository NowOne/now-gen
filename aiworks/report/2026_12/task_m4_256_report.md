# [#256](https://github.com/NowOne/now-msa/issues/256) 검증 결과의 측정 기준과 JSON v1 · 최종 결과

필수 검사 일부만 통과한 결과를 전체 성공으로 처리하지 않도록 검사 근거와 실행 범위를 확인한다. 네 Python 환경에서 같은 테스트 19건이 모두 통과했고 [독립 검증 3회차](../../working/2026_12/task_m4_256_verify.md)는 PASS다. 작업지시자는 검증한 구현을 최종 승인했다. 로컬 통합은 별도 결정 사항이다.

## 변경과 사용 방법

[마일스톤 4](https://github.com/NowOne/now-msa/milestone/4) · `local/task256` · [통합계획 v1](../../plans/2026_12/task_m4_256.md) · Standard MEDIUM · INTERACTIVE

**필수 검사와 후보 확인 → 이번 실행의 근거 집계 → PASS·FAIL·HOLD 판정 → 비교 가능 여부 확인**

1단계에서 [판정 도구](../../../scripts/quality/metrics.py)와 합성 예제를 추가했다. 소스의 선언 수는 집계에서 제외한다. AM 2건만 통과하고 관리자 검사가 빠지면 확인한 통과율은 100%여도 전체는 HOLD다. 현재 명령이 실패하면 근거가 누락돼도 FAIL을 유지한다.

2단계에서 평가 진행·발견 해결·독립 검증 상태를 분리하고 비교 규칙과 [사용 안내](../../../docs/manual/quality/quality-metrics.md)를 추가했다. 조건이 일치해도 실행 ID가 같으면 변화량 계산을 보류한다.

```python
if not reasons and before["run_id"] == after["run_id"]:
    reasons.append("SAME_RUN_ID")
```

## 검증과 승인

Hyper-Waterfall과 Skill Router에 따라 테스트 우선으로 구현하고 별도 세션에서 verify를 실행했다. 1회차는 검증자 미배정으로 BLOCKED, 2회차는 FAIL이었다. 실행 ID 충돌, 소수 초 해석, 대형 합계 출력에서 발생한 차단 결함 3건을 수정했다.

- `python3 -B -m unittest discover -s scripts/quality -p 'test_*.py' -v`와 동일한 검사를 Python 3.9.6·3.9.22·3.12.10·3.14.3에서 실행했다. 각 19건 통과, 총 76회 실행 중 실패·건너뜀 0건이다.
- `python3 -B scripts/quality/metrics.py scripts/quality/examples/fail.json scripts/quality/examples/pass.json`에서 합성 통과율은 75%에서 100%로 25%p 상승했다. 실제 프로젝트 수치는 아직 측정하지 않았다.
- 최초 기준 `1603995d8`부터 후보 `36afa5419`까지 누적 변경과 검증 전후 일치, 문서·예제, 회귀 및 오류 입력을 확인했다. 차단 결함이 남지 않았다.
- 검증 지원 도구·테스트·문서만 변경했다. 업무 모듈 구조가 유지돼 Graphify 갱신을 생략했고 Gradle과 GenTest는 실행하지 않았다. 실제 실행과 XML 출처 확인은 [#257](https://github.com/NowOne/now-msa/issues/257) 범위다.

2026-12-15 작업지시자는 FINAL 3회차 PASS 보고 직후 “승인”으로 #256의 구현 결과를 최종 승인했다. 병합·원격 반영·이슈 종료·작업 공간 정리는 포함하지 않는다.
