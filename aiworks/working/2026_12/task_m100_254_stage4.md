# [#254](https://github.com/NowOne/now-msa/issues/254) · 4단계 · 그룹과 사용자 유일 키의 실측 및 이행 안내

V1.0.0 · local/task254 · Full HIGH · Batch 1~4단계 자동 승인 · [수행계획 v1](../../plans/2026_12/task_m100_254.md) · [구현계획 v1](../../plans/2026_12/task_m100_254_impl.md)

## 변경과 자체 검토

HrGroupOrderIntegrationTest에서 H2 2.4.240의 엔티티 초기 스키마에는 그룹·사용자 OID 기본 키만 유일함을 확인했다. 합성 중복을 네 키별로 한 조합씩 찾아냈다. 중복이 없는 별도 H2에 키를 설치한 뒤 JDBC로 열 순서를 대조했다. 부모·순번, 유형·그룹 ID, 사용자 ID, 이메일 해시의 중복 쓰기는 모두 SQLState 23505로 거부됐다. 루트의 같은 순번, 한 부모의 NULL 순번, NULL 해시는 각각 두 건이 허용됐다.

membership.md와 membership-migration.md에 명령별 처리 기준, 제품별 검증 범위, 중복 확인과 복구 절차를 기록했다. 운영 DDL과 중복 건수는 미확인이다.

## 검증 근거

착수 기준은 서비스 302건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, 공통 1건으로 344건 모두 통과했다. JPA 자체 테스트는 NO-SOURCE이며 기존 실패는 아래 J 한 곳이다.

[선별 검사](../../plans/2026_12/task_m100_254_impl.md#4-명령과-판정)와 [회귀 명령](../../plans/2026_12/task_m100_254.md#5-검사와-중단-기준)은 각각 dry-run으로 생성·자동 수정 태스크가 없음을 확인했다. XML은 실행별로 `/private/tmp/now254.flrZST6d/`에 분리했다.

- fourA 52건, fourI 30건, fourB 359건 통과. XML을 직전 단계와도 대조해 추가 1 → 8 → 3 → 3건과 누락 0건을 확인했다. 두 개발자 문서의 로컬 링크 대상도 확인했다.
- B는 기존 344건의 이름과 횟수를 모두 유지했다. 실패·오류·건너뜀 0건이다. J는 기존 HrUserMetaJPAdapterRepository.java 175행 공백 8자만 동일하게 보고해 종료 1이다. 대상 밖이므로 그대로 두었다.
- git diff --check 이상 없음. 운영 소스 변경이 없어 Graphify 갱신을 생략했다.

## 진행 판단

단계·승인 판단에 skill-router와 hyper-waterfall, Java 검토와 동작 확인에 java-coding-standards와 tdd를 적용했다. 추가 승인 요청은 없다. 2026-12-15T16:26:19+09:00 기준 누적 1052초, 승인 상한 7200초·21파일·6커밋 이내다. 4단계 변경을 고정한 후 구현에 참여하지 않은 검증자에게 전체 검증을 맡긴다. 필요 시 이 단계의 커밋을 역순으로 되돌린다. 운영 DB 작업은 없다.
