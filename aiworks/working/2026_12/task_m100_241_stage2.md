# [#241](https://github.com/NowOne/now-msa/issues/241) · 2단계 · 대표 단일성과 저장 실패 복원

동시 대표 등록은 두 요청 모두 성공하고 최종 대표 한 곳, 일반 소속 한 건, 커밋 후 교체 이력 요청 한 건이 남았다. [동시성 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserConcurrencyIntegrationTest.java)의 `concurrentRepresentatives`는 수정 전 기대 1건·실제 2건으로 실패했다. 최초 구현 후 어댑터 메서드 누락으로 컴파일이 실패해 중단했고, 작업지시자가 기존 범위와 예산으로 2~4단계 재개를 승인한 뒤 해당 메서드를 수정했다. 같은 단독 테스트 재실행 결과 1건 통과(종료 0)다.

```text
[사용자 행 잠금] → [대표 자격 및 기존 행 확인] → [다른 행이면 이전 OID만 해제] → [저장·커밋] → [이력 요청]
```

[서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)와 [어댑터](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java)가 사용자 행을 먼저 잠근다. 소속 저장소와 JPA 쿼리에서 해제 조건을 이전 대표 OID로 좁혔다.

```java
if (!Objects.equals(target.getOid(), previous.getOid())) {
    repository.invalidateCurrentRepresentativeDept(target.getUserOid(), previous.getOid());
}
```

기존 두 단위 테스트 클래스와 격리 DB 공용 준비 코드도 갱신했다. 동일 행 부서 이동 테스트는 해제 후 재지정에서 직접 갱신으로 변경해 `edit_shouldChangeDepartmentOnTheSameRowAndPublishOnce`로 이름을 바꿨다. 동일 부서 행 교체는 이전 행만 해제한다. 저장 직전 강제 실패와 실제 DB CHECK 위반 모두 기존 OID·부서·상태를 복원했다. 커밋 실패 전 발행 요청 1건과 커밋 후 이력 요청 0건을 구분했다. 실제 HR 리스너를 커밋 후 동기 호출하고 외부 이력 저장은 모의 객체로 확인했다. 코드 검토에서 대상 OID와 갱신 건수, 부분 수정 재조회, 경합 시 잠금 순서를 대조했다. 일반 기간 경합은 3단계에서 처리한다.

## 단계 검증과 승인

- V1.0.0 · `local/task241` · Full / HIGH · 2026-12-14 · [수행계획 §6](../../plans/2026_12/task_m100_241.md)와 [구현계획 v1](../../plans/2026_12/task_m100_241_impl.md) §§1~6. 작업지시자가 1단계 착수와 1~4단계 Batch를 승인했다.
- Hyper-Waterfall과 Skill Router로 범위·전이 조건을 확인하고 Java 규칙과 테스트 우선 절차로 검증했다. Graphify 갱신 성공(종료 0).
- [구현계획 §6](../../plans/2026_12/task_m100_241_impl.md)의 단위·통합 테스트 4개 클래스를 한 명령으로 재실행했다. 대상 54건 및 형식 검사 통과(종료 0). 전체 회귀는 156건 중 기존 34건 실패(종료 1). 기존 테스트 이름·예외·실패 메시지와 비교해 새 실패가 없었다. JPA 모듈 단독 테스트는 NO-SOURCE이며 서비스 통합 테스트가 JPA를 실행한다.
- 기준선은 서비스 148건 중 114건 통과, 34건 실패, 영속성 모듈 자체 테스트 없음이다. [1단계 실패 목록](task_m100_241_stage1.md)과 대조했다. 실제 운영 DDL은 미확인이다.
- 승인 범위와 단계 검증을 확인한 뒤 커밋하고 사전 승인에 따라 다음 단계로 진행한다. 추가 단계 승인 요청은 없다.
