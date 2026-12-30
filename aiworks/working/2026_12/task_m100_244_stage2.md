# [#244](https://github.com/NowOne/now-msa/issues/244) HR-05 2단계 · 실제 서비스의 커밋 후 기록 경로

테스트 전용 이력 호출을 제거하고 HR 서비스가 커밋 후 저장을 요청하도록 연결했다. 격리 DB에서 대표 해제와 미래 예약 2건은 커밋 전 0건, 커밋 후 3건이었고 업무 취소 시 0건이었다.

- RED에서 `HrGroupUserIntegrationSupport`의 직접 호출을 제거하자 `changeDepartmentOnExistingRow`의 Share 호출이 0건이었다. GREEN에서 `DefaultHrGroupUserService`가 두 이벤트의 발행 시점에 `HrGroupUserHistory`를 통해 콜백을 등록해 같은 검사가 통과했다.
- `HrGroupUserHistoryRecorder`는 새 트랜잭션으로 저장한다. 기존 단위 검사 두 곳과 격리 준비 코드에 의존성을 주입하고 `HrGroupUserHistoryIntegrationTest`에서 같은 시각·과거 관계를 제외하고 롤백 후 실제 상태를 재조회했다.
- 리뷰에서 기존 발행과 리스너 목록을 유지했음을 확인했다. 이번 검사의 Share 경계는 모의 객체다. 실패 격리는 3단계, Spring 프록시와 실제 Share 저장은 4단계에서 확인한다.

## 실행과 판정

2026-12-14 · V1.0.0 · `local/task244` · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_244.md) §5·6, [구현계획 v1](../../plans/2026_12/task_m100_244_impl.md) §2·3의 1~4단계 사전 일괄 승인을 적용한다. Hyper-Waterfall과 Skill Router로 범위를 대조하고 Java 규칙과 tdd의 실패 재현과 동일 검사 재실행로 검증했다.

- 단계 검사 명령은 구현계획 §3의 2단계 명령을 사용했다. 생성 태스크가 없음을 확인했다.
- 수행계획 §6 A는 변경 전 HR 101, Share 연동 1·서비스 22·영속성 10, 관리자 42건이 통과했다. 이번에는 HR 106, Share 33, 관리자 42건으로 총 181건 통과, 종료 0이다.
- B는 변경 전 HR 113건 중 109건 통과, 나머지 모듈은 A와 같다. 이번에는 193건 중 189건이 통과했다. 종료 1은 기존 `HrGroupEventListenerTest`의 전역 캐시 키 3건과 PATH_CHANGE의 new-parent 기대 1건이다. 수행계획 §6 실패 목록과 테스트 이름·예외·원인을 대조했다. 신규 실패와 건너뜀은 없다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 그래프를 갱신했다. SQL 파서 미설치 등으로 일부 파일은 분석이 제한된다. 공백 및 허용 파일 검사와 커밋이 끝나면 사전 승인 조건을 대조해 3단계로 진행한다. 별도 단계 승인 요청은 없다.
