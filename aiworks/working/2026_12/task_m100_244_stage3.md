# [#244](https://github.com/NowOne/now-msa/issues/244) HR-05 3단계 · 제한 재시도와 최종 실패 추적

업무 커밋 후 이력 저장에 실패하면 새 트랜잭션에서 같은 사건의 저장 여부를 확인하고 최대 두 번 더 저장한다. 격리 HR 검사에서 첫 예약 저장이 세 번 실패해도 OUT과 두 무효화가 커밋되고 다음 예약은 처리됐다.

- RED에서 `HrGroupUserHistoryRecorderTest.retriesOnceAfterTransientFailure`가 첫 IllegalStateException으로 중단됐다. GREEN에서 `HrGroupUserHistory`가 같은 값으로 재시도해 두 번째 호출이 성공했다.
- `HrGroupUserHistoryRecorder`에서 실패 후 조회를 분리했다. 마지막 응답 유실, 처리자가 다른 충돌, 조회 장애와 로그의 예외 원문·요청값 배제를 검사했다. `HrGroupUserHistoryIntegrationTest`는 OUT 이후 새 트랜잭션의 업무 상태와 건별 시도를 확인했다.
- 리뷰에서 예외가 나야 확인 조회를 하고 저장 횟수는 최대 3회임을 확인했다. 실패 시 사용자별 이력 목록 조회 비용이 추가되며 재시작 복구는 지원하지 않는다.

## 실행과 판정

2026-12-14 · V1.0.0 · `local/task244` · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_244.md) §5·6, [구현계획 v1](../../plans/2026_12/task_m100_244_impl.md) §2·3의 1~4단계 사전 일괄 승인을 적용한다. Hyper-Waterfall과 Skill Router로 범위를 대조하고 Java 규칙과 tdd의 실패 재현과 동일 검사 재실행로 검증했다.

- 단계 검사 명령은 구현계획 §3의 3단계 명령을 사용했다. 생성 태스크가 없음을 확인했다.
- 수행계획 §6 A는 변경 전 HR 101, Share 연동 1·서비스 22·영속성 10, 관리자 42건이 통과했다. 이번에는 HR 111, Share 33, 관리자 42건으로 총 186건 통과, 종료 0이다.
- B는 변경 전 HR 113건 중 109건 통과, 나머지 모듈은 A와 같다. 이번에는 198건 중 194건이 통과했다. 종료 1은 기존 `HrGroupEventListenerTest`의 전역 캐시 키 3건과 PATH_CHANGE의 new-parent 기대 1건이다. 수행계획 §6 실패 목록과 테스트 이름·예외·원인을 대조했다. 신규 실패와 건너뜀은 없다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 그래프를 갱신했다. SQL 파서 미설치 등으로 일부 파일은 분석이 제한된다. 공백 및 허용 파일 검사와 커밋이 끝나면 사전 승인 조건을 대조해 4단계로 진행한다. 별도 단계 승인 요청은 없다.
