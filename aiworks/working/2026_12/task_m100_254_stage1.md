# [#254](https://github.com/NowOne/now-msa/issues/254) · 1단계 · 일반 이동의 저장 순번 보호

V1.0.0 · local/task254 · Full HIGH · Batch 1~4단계 자동 승인 · [수행계획 v1](../../plans/2026_12/task_m100_254.md) · [구현계획 v1](../../plans/2026_12/task_m100_254_impl.md)

## 변경과 자체 검토

DefaultHrGroupService.edit → 목적지 잠금 → 부모 검증 → 저장 순번 확인 → 저장 또는 전체 거부 순으로 처리한다. HrGroupService와 HrGroupRepository 계약에 기준을 명시하고 HrGroupJPAdapterRepository는 HrGroupJPARepository의 잠금 JPQL에 위임한다. 부모 유지·생략과 NULL 순번은 점유 검사를 건너뛴다. 공통 트리·소속·스키마 변경은 없다.

[일반 이동](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L124)은 저장 순번 3에 해당하는 형제가 있으면 저장 전에 거부한다.

```java
if (order != null && hrGroupRepository.isSortOrderOccupied(parentOid, order)) {
    throw new CmException("sortOrder", CmErrorCode.ALREADY_REGISTERED_VALUE, new String[] {"sortOrder"});
}
```

## 검증 근거

착수 기준은 서비스 302건, 연동 14건, GraphQL 서비스 12건, 컨트롤러 15건, 공통 1건으로 344건 모두 통과했다. JPA 자체 테스트는 NO-SOURCE이며 기존 실패는 아래 J 한 곳이다.

[선별 검사](../../plans/2026_12/task_m100_254_impl.md#4-명령과-판정)와 [회귀 명령](../../plans/2026_12/task_m100_254.md#5-검사와-중단-기준)은 각각 dry-run으로 생성·자동 수정 태스크가 없음을 확인했다. XML은 실행별로 `/private/tmp/now254.flrZST6d/`에 분리했다.

- DefaultHrGroupServiceTest의 R1은 예외 미발생으로 실패한 뒤 점유 응답을 연결해 통과했다. 저장·경로 갱신·발행이 모두 없고 잠금 뒤에 저장 순번을 검사한다. oneR1 1건, oneA 52건, oneB 345건 통과.
- B는 기존 344건의 이름과 횟수를 모두 유지했다. 실패·오류·건너뜀 0건이다. J는 기존 HrUserMetaJPAdapterRepository.java 175행 공백 8자만 동일하게 보고해 종료 1이다. 대상 밖이므로 그대로 두었다.
- git diff --check 이상 없음. Graphify 갱신 완료. SQL 파서 미설치와 일부 파일 추출 경고가 있어 관련 쿼리는 직접 확인했다.

## 진행 판단

단계·승인 판단에 skill-router와 hyper-waterfall, Java 검토와 동작 확인에 java-coding-standards와 tdd를 적용했다. 추가 승인 요청은 없다. 2026-12-15T16:17:04+09:00 기준 누적 497초, 승인 상한 7200초·21파일·6커밋 이내다. 2단계에서 실제 키 적용과 연속 순번 조정을 확인한다. 필요 시 이 단계의 커밋을 역순으로 되돌린다. 운영 DB 작업은 없다.
