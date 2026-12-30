# [#241](https://github.com/NowOne/now-msa/issues/241) · 3단계 · 일반 소속 기간 중복 방지와 재가입

## 진행과 검증

- Hyper-Waterfall, Skill Router, TDD와 Java 코딩 규칙을 적용했다. 사용자별 잠금과 일반 소속 조회, 상태와 기간 검사, DBML과 엔티티의 기간 인덱스, 격리 H2 대표 전용 제약과 테스트를 변경했다. 운영 DB에 접속하지 않았다.
- `concurrentOverlappingPeriods`에서 두 요청이 모두 성공했다. `rejectConflictingDemotion`, `rejectConflictingTermination`, `rejectLegacyOpenEndOverlap`에서 예외가 누락됐다. 기대한 실패 4건 확인 후 같은 4건이 통과했다.
- `onlyOneActiveRepresentative`에서 두 번째 대표 직접 쓰기가 성공했다. H2 계산 열과 전용 유일 키를 설치해 SQLState 23505 거절과 인접 재가입 허용을 확인했다.
- 코드 리뷰에서 상태 생략·미지원 상태로 중복 검사 우회, 퇴사와 시작 시각이 같은 빈 구간을 확인했다. `statusOmittedDoesNotBypassOverlap`, `statusInvalidDoesNotBypassOverlap`, `exitAtStart` 세 건의 실패를 재현한 뒤 같은 테스트가 통과했다.
- 대상 4개 클래스 재실행은 73건 중 71건 통과, 2건 실패(종료 1)다. 동시성 24건과 스키마 3건은 모두 통과했다. `DefaultHrGroupUserServiceTest.edit_shouldValidateEndTimeAgainstStoredStart`에서 기존 행의 상태가 없고 시작 100에 종료 100 또는 99를 입력할 때 기간 오류 `period`보다 상태 오류 `itemStatus`가 먼저 발생했다.

## 재개와 결과

[서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java#L336)에서 수정 대상을 결합·정규화한 뒤 기간과 대표 자격 → 상태 → 기간 중복 순으로 검증한다. 기존 오류 우선순위를 복원하고 상태 검사를 통과한 경우에만 중복을 검사한다.

- 2~4단계 재개 후 위 두 실패에서 Batch를 중단했다. 작업지시자가 기존 예산·범위 내에서 검증 순서 수정과 3~4단계 재개를 승인했다. 테스트 단언을 유지하고 실패했던 두 입력을 먼저 재실행해 모두 통과했다.
- 사용자 잠금 아래 같은 사용자·그룹의 활성 일반 소속을 비교한다. `start < otherEnd && end > otherStart`로 겹침을 판정해 인접 기간은 허용한다. 종료 null·0은 업무상 무기한 값으로 비교한다. 기존 대표가 일반 소속으로 남을 때도 검사한다.
- [동시성 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserConcurrencyIntegrationTest.java) 24건과 [스키마 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserSchemaIntegrationTest.java) 3건을 포함해 검증했다. DBML과 엔티티에는 비유일 조회 인덱스를 두었다. [대표 보호 제약](../../../now-hr/now-hr-service-default/src/test/resources/hr/group-user/active-representative-h2.sql)은 격리 H2 전용이며 실제 DB 적용은 별도다.

## 단계 검증과 승인

- V1.0.0 · `local/task241` · Full / HIGH · 2026-12-14 · [수행계획 §6](../../plans/2026_12/task_m100_241.md)와 [구현계획 v1](../../plans/2026_12/task_m100_241_impl.md) §§1~6. 작업지시자가 1단계 착수와 1~4단계 Batch를 승인했다.
- Hyper-Waterfall과 Skill Router로 범위·전이 조건을 확인하고 Java 규칙과 테스트 우선 절차로 검증했다. Graphify 갱신 성공(노드 47,799개, 간선 118,403개). `git diff --check` 통과.
- [구현계획 §6](../../plans/2026_12/task_m100_241_impl.md)의 단위·통합 테스트 4개 클래스를 한 명령으로 재실행했다. 대상 73건 및 형식 검사 통과(종료 0). 전체 회귀는 175건 중 기존 34건 실패(종료 1). 기존 테스트 이름·예외·실패 메시지와 비교해 새 실패가 없었다. JPA 모듈 단독 테스트는 NO-SOURCE이며 서비스 통합 테스트가 JPA를 실행한다.
- 기준선은 서비스 148건 중 114건 통과, 34건 실패, 영속성 모듈 자체 테스트 없음이다. [1단계 실패 목록](task_m100_241_stage1.md)과 대조했다. 실제 운영 DDL은 미확인이다.
- 승인 범위와 단계 검증을 확인한 뒤 커밋하고 사전 승인에 따라 다음 단계로 진행한다. 추가 단계 승인 요청은 없다.
