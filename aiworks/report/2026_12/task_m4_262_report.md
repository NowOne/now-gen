# [#262](https://github.com/NowOne/now-msa/issues/262) 검증 이력과 도메인별 상태를 표시하는 Quality Dashboard 구축

[오프라인 검증 이력](../../../docs/manual/quality/dashboard.md)은 실행별 분모·상태·근거를 기록한다. 잘못된 입력에서 KeyError가 나던 문제는 정렬 전에 입력 전체를 검증해 해결했다.

## 검증과 승인

[계획](../../plans/2026_12/task_m4_262.md) → [독립 검증 FINAL 1차 PASS](../../working/2026_12/task_m4_262_verify.md) → 결과 기록

- local/task262 · 마일스톤 4 · 구현 cdede0c5f35fc3934baff36d47cb3e100c737d30
- python -B -m unittest discover -s scripts/quality 및 python -B scripts/quality/dashboard.py build/quality/index.html aiworks/report/2026_12/task_m4_257/[AB][12].json. Python 43건과 생성 명령 통과. A 57/57과 +0.00%p, B 45/47과 비교 보류, 링크 44건 및 원문 경로 제한, 외부 리소스와 HTML 주입 방지를 확인했다.
- 업무 코드 구조 변경이 없어 Graphify 갱신은 생략했다.
- 작업지시자가 2026-12-15 대화에서 #258~267 전체 진행과 최종 결과를 승인했다. 검증과 승인은 별도로 기록한다.

## Windows 통합 검증

다른 드라이브로 출력하면 원문을 file URI로 연결하도록 보완했다. 후보 d934b4a66에서 별도 드라이브 출력과 기존 43건을 재검증해 FINAL 2차 PASS를 확인했다. 다른 컴퓨터에서 열 때는 원문과 같은 드라이브에 다시 생성한다.
