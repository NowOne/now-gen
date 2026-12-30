# [#245](https://github.com/NowOne/now-msa/issues/245) HR-06 서비스 책임 분리와 JPA 변환·공개 계약 정비

소속 종료와 무효화는 DefaultHrGroupUserService에 통합하고 세 JPA 어댑터는 기존 HrDtoMapper를 다시 사용한다. 신규 클래스는 HrGroupUserPeriodPolicy, HrUserProfilePatch, HrDtoMapper 세 개다. 필수 검사 324건을 통과했고 [독립 검증 3회차](../../working/2026_12/task_m100_245_verify.md) 판정은 **PASS**다. 기존 회귀 실패 14건과 페이지 조회 비용은 그대로 남는다. 구현과 검증 결과에 대한 최종 승인을 요청한다.

2026-12-15 · V1.0.0 · `local/task245` · Standard MEDIUM · Batch · 최종 승인 대기

## 1. 승인과 구현 내역

[통합계획 v1](../../plans/2026_12/task_m100_245.md)의 범위·소스·테스트 및 Batch 예산은 작업지시자가 직접 승인했다. 1단계에서 소속 테스트의 줄바꿈이 Spotless 기준에 맞지 않아 중단했다. 단독 포맷 작업은 자동 승인 검토에서 거부됐다. 수동 수정과 재개를 직접 승인받은 뒤 줄바꿈을 고치고 검사부터 다시 진행했다. 1~4단계는 모두 사전 일괄 승인으로 진행했으며 개별 단계 승인이나 최종 승인을 대신 기록하지 않았다.

4단계 완료 후 작업지시자가 [v2](../../plans/2026_12/task_m100_245_v2.md)의 복원 작업을 직접 지시하고 검증 결과 기록 전용 커밋을 추가 승인했다. 이후 [v3](../../plans/2026_12/task_m100_245_v3.md)의 서비스 통합과 총 9커밋을 승인하고 구현 도중 기존 매퍼 복원을 지시했다. 최종 판정은 두 지시를 반영한 3회차 결과다.

| 단계와 근거 | 커밋 | 변경 및 확인한 동작 | 대상 검사 전·후 |
|---|---|---|---:|
| [1. 소속](../../working/2026_12/task_m100_245_stage1.md) | `0bcc7409d` | 기간·퇴사 정책을 분리하고 대표 해제와 예약 무효화 순서를 확인했다. | 각 50건 |
| [2. 사용자](../../working/2026_12/task_m100_245_stage2.md) | `15063e018` | 프로필과 상태를 함께 바꿔도 저장과 이벤트 발행은 한 번씩이다. | 각 74건 |
| [3. 그룹](../../working/2026_12/task_m100_245_stage3.md) | `884d5747a` | 계층 이동과 비활성화·삭제 조건을 구분했다. 다른 유형의 부모로 이동하면 저장·발행 전에 거부한다. | 각 26건 |
| [4. JPA](../../working/2026_12/task_m100_245_stage4.md) | `82ea61597` | 사용자 31개·그룹 17개 공통 필드를 분리했다. 조회별 연락처·그룹 상세 필드, 페이지 결과와 SQL 횟수를 대조했다. | 각 45건 |
| [4. v2](../../working/2026_12/task_m100_245_stage4.md#restore) | `a84232824` | 이 시점에 공통 매퍼를 제거하고 각 어댑터의 기존 변환을 복원했다. | 각 45건 |
| [1. 통합](../../working/2026_12/task_m100_245_stage1.md#integration)과 [4. 매퍼 복원](../../working/2026_12/task_m100_245_stage4.md#mapper) | `b94f2a088` | 종료 정책 파일을 제거했다. 매퍼와 세 어댑터는 82ea61597의 원본과 일치한다. | 기존 95건, 보완 후 96건 |

Hyper-Waterfall과 Skill Router로 단계와 승인 범위를 확인했다. 구현과 테스트에 프로젝트 Java 코딩 규칙을 적용하고, 검증은 별도 검증자가 verify로 수행했다.

## 2. 유지한 동작

[소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)가 잠금·저장·발행을 담당한다. 서비스 내부의 cleanupAdditionalRelationsForOut은 퇴사 시각과 시작 시각이 정확히 일치하면 무효화하되 미래 예약 취소 이력에서 제외한다.

```text
[사용자 잠금] ── 대표 해제 후 ──→ [일반 소속 판단]
                                  ├─ 시작 누락 또는 이미 종료 → [유지]
                                  ├─ 퇴사 전 시작 → [퇴사 시각에 종료]
                                  ├─ 퇴사와 동시 시작 → [무효화]
                                  └─ 퇴사 후 시작 → [무효화 및 예약 취소 발행]
```

```java
if (isStartedAt(relation, outTime)) {
    changedRelations.add(hrGroupUserRepository.edit(terminateRelation(relation, outTime, updateUser)));
} else if (Objects.equals(relation.getStartTime(), outTime)) {
    changedRelations.add(hrGroupUserRepository.edit(invalidateRelation(relation, updateUser)));
} else if (isFutureReservedAt(relation, outTime)) {
    HrGroupUser.DTO saved = hrGroupUserRepository.edit(invalidateRelation(relation, updateUser));
    changedRelations.add(saved);
    publishFutureReservedRelationInvalidatedEvent(relation, saved, updateUser, outTime);
}
```

[사용자](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrUserJPAdapterRepository.java)·[그룹](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java)·[소속](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupUserJPAdapterRepository.java) 어댑터는 [HrDtoMapper](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrDtoMapper.java)에서 사용자 31개·그룹 17개 공통 필드를 구성한다. 사용자 직접 조회의 원문 요청은 기존 복호화 경로를 거치며 소속 내부에는 표시 연락처만 담는다. 그룹 소유자·경로·깊이는 직접 조회에만 포함한다. 공개 메서드와 확장 메서드, 트랜잭션, 회사별 캐시 처리 및 쿼리를 유지했다. 타입에 맞춰 바꾼 보호된 주입 필드의 이전 이름을 직접 쓰는 소비자는 저장소에서 발견되지 않았다. 등록 시 종료 시각 보정은 기간 정책이 직접 수행한다. 외부 하위 클래스에서 기존 주입 필드명을 참조하거나 등록 시 effectiveEndTime을 재정의했다면 영향이 있을 수 있다.

퇴사 시에는 effectiveEndTime, isStartedAt, isFutureReservedAt을 다시 호출한다. [회귀 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java)에서 현재 소속과 미래 예약을 처리 대상에서 제외하도록 재정의했을 때 통합 전에는 2회 저장했다. 통합 후에는 저장과 발행 모두 0회이며 변경 목록은 비어 있다.

## 3. 검증 결과와 한계

JDK 25·오프라인 Gradle·격리 H2에서 [계획 §6](../../plans/2026_12/task_m100_245.md)의 각 명령을 `--dry-run`으로 확인한 뒤 A, C, B 순으로 실행했다. B는 A의 테스트를 포함하므로 합산하지 않았다.

| 검사 | 최초 통과 / 전체 | 복원 후 통과 / 전체 | 종료 코드 |
|---|---:|---:|---:|
| A 서비스·연동·GraphQL, 4개 모듈 컴파일 및 Spotless | 264 / 264 | 271 / 271 | 0 |
| C 관리자 리스너 등록·SNS 가입 | 53 / 53 | 53 / 53 | 0 |
| B 비교 회귀 | 275 / 289 | 282 / 296 | 1 |

- B는 전역 캐시 호출 3건, 부모 경로 1건, 메타 삭제 2건, 부서 검증 6건, 미사용 모의 설정 2건이 실패했다. 착수 시 XML의 식별자와 예외·원인이 같고 신규 실패·누락·건너뜀이 없다. 기존 실패 수정은 이번 범위에서 제외했다.
- [H2 조회 검사](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserQueryIntegrationTest.java)에서 서로 다른 사용자 1명과 2명의 일반 목록 SQL은 전후 모두 1회였다. 페이지는 각각 3회와 4회로 동일했다. 페이지에서 사용자마다 한 번씩 추가 조회하는 기존 N+1 문제는 남아 있다. 조회 전략을 바꾸려면 별도 성능 검토가 필요하다.
- JPA 모듈 단독 검사는 NO-SOURCE다. 실제 어댑터는 서비스 구현 모듈에서 검증했다. 원문 처리는 시험용 복호화로 경로를 확인했다. 운영 DB, 실제 키를 이용한 복호화, 전체 서버 기동과 소스 생성은 실행하지 않았다.
- 각 단계와 복원 후 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 실행했다. SQL 파서 부재와 일부 소스 추출 한계가 있어 직접 코드와 테스트도 확인했다.

## 4. 작업 범위와 복구

최초 기준은 `b20545eef6b68c4e8657886c39804f338d38d8bd`이고 독립 검증 대상은 `b94f2a088ad31596d3f795c193c249c574193056`이다. 최초 기준과의 차이는 운영 소스 17개, 테스트 5개, 문서 10개로 32개다. 중간에 추가했다가 제거한 종료 정책을 포함해 누적 33/35파일, 결과 기록 포함 9/9커밋이다. 결과 작성 시점(11:06:16 KST)까지 적극 실행 약 44분으로 120분 한도 안이다.

복구가 필요하면 승인 후 단계별 커밋을 역순으로 되돌린다. DB 스키마와 생성 템플릿은 변경하지 않았다. `local/devel` 병합과 원격 반영, 이슈 종료는 수행하지 않았다.
