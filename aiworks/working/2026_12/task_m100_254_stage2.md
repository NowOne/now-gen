# [#254](https://github.com/NowOne/now-msa/issues/254) · 2단계 · 유일 키 적용과 전용 위치 조정

V1.0.0 · local/task254 · Full HIGH · Batch 1~4단계 자동 승인 · [수행계획 v1](../../plans/2026_12/task_m100_254.md) · [구현계획 v1](../../plans/2026_12/task_m100_254_impl.md)

## 변경과 자체 검토

HrGroupJPARepository에서 루트와 일반 형제를 구분해 기준 뒤의 행을 잠근다. HrGroupJPAdapterRepository는 증가할 때 큰 순번부터, 감소할 때 작은 순번부터 잠근 OID별로 갱신한다. 예를 들어 0·1번 앞에 삽입할 때 1 → 2, 0 → 1 순이다. 한 번의 일괄 갱신에서 대상 조회와 형제 N건의 변경으로 비용이 늘어난다. 공통 트리와 운영 DDL은 유지했다.

HrGroupPartialEditIntegrationTest의 실제 H2 경로 SQL 연결을 HrGroupUserIntegrationSupport로 옮겼다. 새 HrGroupOrderIntegrationTest에서만 unique-keys-h2.sql을 설치해 직접 중복 쓰기 거절, 비활성 형제, 빈 순번과 동일 부모, 맨 앞·사이·루트 이동 및 재정렬을 확인했다.

[형제 정렬](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L223)은 잠근 결과의 내림차순을 활용한다.

```java
for (HrGroupEntity sibling : value < 0 ? siblings.reversed() : siblings) {
    changed += hrGroupJPARepository.shiftSortOrder(sibling.getOid(), value);
}
```

## 검증 근거

착수 기준은 서비스 302건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, 공통 1건으로 344건 모두 통과했다. JPA 자체 테스트는 NO-SOURCE이며 기존 실패는 아래 J 한 곳이다.

[선별 검사](../../plans/2026_12/task_m100_254_impl.md#4-명령과-판정)와 [회귀 명령](../../plans/2026_12/task_m100_254.md#5-검사와-중단-기준)은 각각 dry-run으로 생성·자동 수정 태스크가 없음을 확인했다. XML은 실행별로 `/private/tmp/now254.flrZST6d/`에 분리했다.

- beforeR2 8건은 기존 일괄 처리로 통과했다. H2 외의 실행 순서를 보장하기 위한 변경 후 twoR2 8건, twoA 52건, twoI 24건, twoB 353건 통과.
- B는 기존 344건의 이름과 횟수를 모두 유지했다. 실패·오류·건너뜀 0건이다. J는 기존 HrUserMetaJPAdapterRepository.java 175행 공백 8자만 동일하게 보고해 종료 1이다. 대상 밖이므로 그대로 두었다.
- git diff --check 이상 없음. Graphify 갱신 완료. SQL 파서 미설치와 일부 파일 추출 경고가 있어 관련 쿼리는 직접 확인했다.

## 진행 판단

단계·승인 판단에 skill-router와 hyper-waterfall, Java 검토와 동작 확인에 java-coding-standards와 tdd를 적용했다. 추가 승인 요청은 없다. 2026-12-15T16:22:11+09:00 기준 누적 804초, 승인 상한 7200초·21파일·6커밋 이내다. 3단계에서 실제 경합과 강제 롤백을 검사한다. 필요 시 이 단계의 커밋을 역순으로 되돌린다. 운영 DB 작업은 없다.
