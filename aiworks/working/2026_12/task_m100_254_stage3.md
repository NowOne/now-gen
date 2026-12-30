# [#254](https://github.com/NowOne/now-msa/issues/254) · 3단계 · 동시 이동과 강제 롤백

V1.0.0 · local/task254 · Full HIGH · Batch 1~4단계 자동 승인 · [수행계획 v1](../../plans/2026_12/task_m100_254.md) · [구현계획 v1](../../plans/2026_12/task_m100_254_impl.md)

## 변경과 자체 검토

HrGroupOrderIntegrationTest와 HrGroupUserIntegrationSupport에서 실제 부모 잠금 진입을 동기화했다. A의 B와 R의 X가 D 아래 3번으로 이동할 때 먼저 저장한 B를 커밋하기 전 X가 잠금 호출에 도달한다. 커밋 후 D의 3번은 B 한 건이고 X는 sortOrder 업무 오류로 거부된다. X와 자손 Y는 원위치를 유지하며 B의 EDIT 한 건만 확정된다.

일반 이동과 전용 맨 앞 삽입에서 flush → clear → 변경 재조회 → 강제 예외 순으로 검사했다. 별도 트랜잭션에서 이름·위치·자손과 형제가 원상 복구됐다. 발행 한 건과 커밋 후 처리 0건을 구별했다.

## 검증 근거

착수 기준은 서비스 302건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, 공통 1건으로 344건 모두 통과했다. JPA 자체 테스트는 NO-SOURCE이며 기존 실패는 아래 J 한 곳이다.

[선별 검사](../../plans/2026_12/task_m100_254_impl.md#4-명령과-판정)와 [회귀 명령](../../plans/2026_12/task_m100_254.md#5-검사와-중단-기준)은 각각 dry-run으로 생성·자동 수정 태스크가 없음을 확인했다. XML은 실행별로 `/private/tmp/now254.flrZST6d/`에 분리했다.

- threeR3, threeR3b, threeR3c 각각 3건 통과. threeA 52건, threeI 27건, threeB 356건 통과.
- B는 기존 344건의 이름과 횟수를 모두 유지했다. 실패·오류·건너뜀 0건이다. J는 기존 HrUserMetaJPAdapterRepository.java 175행 공백 8자만 동일하게 보고해 종료 1이다. 대상 밖이므로 그대로 두었다.
- git diff --check 이상 없음. 운영 소스 변경이 없어 Graphify 갱신을 생략했다.

## 진행 판단

단계·승인 판단에 skill-router와 hyper-waterfall, Java 검토와 동작 확인에 java-coding-standards와 tdd를 적용했다. 추가 승인 요청은 없다. 2026-12-15T16:24:13+09:00 기준 누적 926초, 승인 상한 7200초·21파일·6커밋 이내다. 실제 배포 DB는 미확인이다. 4단계에서 초기 및 키 적용 H2를 대조하고 이행 절차를 기록한다. 필요 시 이 단계의 커밋을 역순으로 되돌린다. 운영 DB 작업은 없다.
