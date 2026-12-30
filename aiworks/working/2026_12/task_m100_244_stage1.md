# [#244](https://github.com/NowOne/now-msa/issues/244) HR-05 1단계 · 소속 이력 필드와 요청 키

대표 해제 후 새 부서를 비우고 미래 예약의 실제 상태를 보존한다. 직접 호출 검사 3건이 수정 전 실패하고 수정 후 통과했다. 실제 서비스 연결은 2단계에서 검증한다.

- RED에서 `HrGroupUserEventListenerTest`는 OUT의 새 부서가 dept-1로 남고 미래 예약의 변경 결과와 대표 변경의 세션이 null이었다. 미래 예약 표본은 발행값 DISABLED로 바로잡았다.
- GREEN에서 `HrGroupUserEventListener`와 `HrGroupUserHistory`가 변환 규칙을 공유한다. `HrGroupUserHistoryTest`의 추가 2건으로 같은 요청의 별도 순번, 문맥이 없는 요청의 충돌 방지와 JSON 특수문자를 확인했다.
- 리뷰에서 직접 호출과 서버 조립을 구분했다. Share의 대상 버전과 체크섬 계산은 유지하고 등록 빈은 변경하지 않았다.

## 실행과 판정

2026-12-14 · V1.0.0 · `local/task244` · Full HIGH. [수행계획 v1](../../plans/2026_12/task_m100_244.md) §5·6, [구현계획 v1](../../plans/2026_12/task_m100_244_impl.md) §2·3의 1~4단계 사전 일괄 승인을 적용한다. Hyper-Waterfall과 Skill Router로 범위를 대조하고 Java 규칙과 tdd의 실패 재현과 동일 검사 재실행로 검증했다.

- 단계 검사 명령은 구현계획 §3의 1단계 명령을 사용했다. 생성 태스크가 없음을 확인했다.
- 수행계획 §6 A는 변경 전 HR 101, Share 연동 1·서비스 22·영속성 10, 관리자 42건이 통과했다. 이번에는 HR 104, Share 33, 관리자 42건으로 총 179건 통과, 종료 0이다.
- B는 변경 전 HR 113건 중 109건 통과, 나머지 모듈은 A와 같다. 이번에는 191건 중 187건이 통과했다. 종료 1은 기존 `HrGroupEventListenerTest`의 전역 캐시 키 3건과 PATH_CHANGE의 new-parent 기대 1건이다. 수행계획 §6 실패 목록과 테스트 이름·예외·원인을 대조했다. 신규 실패와 건너뜀은 없다.
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 그래프를 갱신했다. SQL 파서 미설치 등으로 일부 파일은 분석이 제한된다. 공백 및 허용 파일 검사와 커밋이 끝나면 사전 승인 조건을 대조해 2단계로 진행한다. 별도 단계 승인 요청은 없다.
