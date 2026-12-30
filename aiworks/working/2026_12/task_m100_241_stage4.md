# [#241](https://github.com/NowOne/now-msa/issues/241) · 4단계 · 소속 제약 이행·복구와 전체 회귀

격리 H2에서 과거 유일 키를 새 제약으로 전환한 뒤 원래 키를 복원했다. 인접 기간으로 재가입한 경우에는 새 키와 행을 보존한 채 복구를 중단했다. [최종 보고서](../../report/2026_12/task_m100_241_report.md)의 구현·검증 결과에 대한 최종 승인을 요청한다.

## 검증 결과

[스키마 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserSchemaIntegrationTest.java)에 독립된 사례 네 건을 추가했다. [소속 규칙](../../../docs/reference/now-hr/membership.md)과 [이행 문서](../../../docs/reference/now-hr/membership-migration.md)에는 ADR 0002·0003 이후의 변경, 실제 DDL 확인 항목과 복구 분기를 정리했다. 프로덕션 동작은 3단계와 같다.

| 사례 | 확인한 결과 |
| --- | --- |
| 정상 이행과 복구 | 전·후·복구 후 모두 OID r1·r2 두 행, 활성 대표 1건, 일반 1건, 기간 충돌 0쌍. 각 단계의 인덱스 존재 여부와 새 대표 중복 및 복구 후 기존 키 중복 거절(SQLState 23505) 확인 |
| 대표 누락 및 중복 | 필수 대표 누락 사용자 1명, 이후 서로 다른 부서의 중복 대표 사용자 1명을 각각 감지했다. 두 경우 모두 과거 키를 유지했다. |
| 기존 기간 충돌 | 동일한 일반 소속 중 활성 2행과 비활성 1행에서 충돌 1쌍을 감지했다. |
| 재가입 뒤 복구 시도 | 일반 2건, 대표 1건, 기간 충돌 0쌍, 과거 키 중복 조합 1건. 기존 키 생성을 중단하고 새 인덱스와 대표 중복 거절 동작을 유지했다. |

```text
[변경 전 검사] ─정상→ [새 보호 제약 설치] → [기존 키 해제]
[복구 검사] ─중복 없음→ [기존 키 복원] → [새 제약 해제]
           └중복 있음→ [복구 중단과 데이터 보존]
```

실제 복구 검사에서 상태와 무관하게 모든 행을 집계한다.

```java
if (legacyCollisions() > 0) {
    return false;
}
installLegacyIndex();
```

## 실행 근거

```sh
./gradlew --offline --console=plain \
  :now-hr:now-hr-service-default:test --rerun \
  --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest \
  --tests com.nowone.hr.service.impl.HrGroupUserPeriodOverlapTest \
  --tests '*HrGroupUserConcurrencyIntegrationTest' \
  --tests '*HrGroupUserSchemaIntegrationTest' \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck
./gradlew --offline --console=plain --continue \
  :now-hr:now-hr-service-default:test --rerun \
  :now-hr:now-hr-persistence-jpa:test \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-persistence:spotlessCheck \
  :now-hr:now-hr-persistence-jpa:spotlessCheck
git diff --check
```

대상 실행 종료 0, 전체 실행 종료 1, 변경분 검사 종료 0이다. XML에서 전체 오류·건너뜀은 각각 0건이다. 작업지시자가 2~4단계와 검증 순서 수정 후 3~4단계 재개를 직접 승인했다. 코드 리뷰에서 확인한 기간 경계와 잠금 선행 조건, 메타데이터 단언을 대조했다. 운영 환경의 DDL 대조와 공식 배포는 남아 있다.

## 단계 검증과 승인

- V1.0.0 · `local/task241` · Full / HIGH · 2026-12-14 · [수행계획 §6](../../plans/2026_12/task_m100_241.md)와 [구현계획 v1](../../plans/2026_12/task_m100_241_impl.md) §§1~6. 작업지시자가 1단계 착수와 1~4단계 Batch를 승인했다.
- Hyper-Waterfall과 Skill Router로 범위·전이 조건을 확인하고 Java 규칙과 테스트 우선 절차로 검증했다. 검증 코드와 문서만 바뀌어 AGENTS.md §9에 따라 3단계에서 갱신한 Graphify 결과를 유지했다.
- [구현계획 §6](../../plans/2026_12/task_m100_241_impl.md)의 단위·통합 테스트 4개 클래스를 한 명령으로 재실행했다. 대상 77건 및 형식 검사 통과(종료 0). 전체 회귀는 179건 중 기존 34건 실패(종료 1). 기존 테스트 이름·예외·실패 메시지와 비교해 새 실패가 없었다. JPA 모듈 단독 테스트는 NO-SOURCE이며 서비스 통합 테스트가 JPA를 실행한다.
- 기준선은 서비스 148건 중 114건 통과, 34건 실패, 영속성 모듈 자체 테스트 없음이다. [1단계 실패 목록](task_m100_241_stage1.md)과 대조했다. 실제 운영 DDL은 미확인이다.
- 승인 범위와 단계 검증을 확인한 뒤 커밋하고 최종 검토를 요청한다.
