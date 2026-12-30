# [#266](https://github.com/NowOne/now-msa/issues/266) CI에서 품질 검사 실행과 병합 조건의 단계적 도입

[읽기 전용 관찰 워크플로](../../archive/sources.md#am-quality-3c9703f24)와 [로컬 명령](../../../docs/manual/quality/ci.md)을 연결했다. 빈 러너와 같은 체크아웃에서 기준 커밋을 참조할 수 있게 전체 이력을 가져오고 자격증명을 남기지 않는다. 병합 설정은 변경하지 않았다.

## 검증과 승인

[계획](../../plans/2026_12/task_m4_266.md) → [독립 검증 FINAL 2차 PASS](../../working/2026_12/task_m4_266_verify.md) → 결과 기록

- local/task266 · 마일스톤 4 · 구현 16d9988c6550b039527396aa4e8e885b31d2889e
- python -B -m unittest discover -s scripts/quality 및 python -B scripts/quality/observe.py --offline (기존 GraphQL 한 건 및 서비스 두 건 검출은 관찰용), 워크플로 구조 확인. 1차 074f78d0 PASS 후 XML 누락 시 콘솔이 일시적으로 PASS를 표시하는 문제를 실패 테스트로 재현해 보완했다. 2차 Python 51건과 YAML 검사를 통과했다. 전체 관찰은 23.132초와 24.977초에 각각 118성공·3기존 실패·1생략으로 종료 1, 계약·측정 14건은 16.999초에 모두 통과했다. 1차 원문은 #267 전후 비교 자료로 보존한다.
- 업무 코드 구조 변경이 없어 Graphify 갱신은 생략했다.
- 작업지시자가 2026-12-15 대화에서 #258~267 전체 진행과 최종 결과를 승인했다. 검증과 승인은 별도로 기록한다.
