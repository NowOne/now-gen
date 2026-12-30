# #191 최종 결과보고서 — 이력 버전 채번 null-safe 처리

## 1. 요약

| 항목 | 내용 |
| --- | --- |
| Issue / 마일스톤 | [NowOne/now-msa #191](https://github.com/NowOne/now-msa/issues/191) / `m100` ([#190](https://github.com/NowOne/now-msa/issues/190) 후속) |
| 브랜치 / 기준 커밋 | `local/task191` / `d28176c58` (`local/devel` 기준) |
| 확인한 커밋 | `8273739af` 통합계획, `e223d1ee4` Stage 1 RED 및 승인된 포맷 정리, `3464a1ba5` Stage 2 GREEN. Stage 3·4 문서 미커밋, 오케스트레이터 담당. |
| 승인 범위 | 작업지시자의 “batch 모드로 실행”에 따른 [통합계획 v1](../../plans/2026_12/task_m100_191.md) §5–6의 소스·문서·검증 및 Stage 1~4 사전 일괄 승인. 최종 승인이나 통합·외부 작업 승인은 포함하지 않는다. |
| 결과 | 같은 유형의 null-oid 이력이 별도 버전 체인으로 순차 증가한다. 식별자 경로와 #190의 도메인별 이력 저장 정책은 그대로다. Stage 2 실제 모듈 테스트 21/21 통과, Stage 3 지정 명령 3개 종료 0 및 재사용 XML 21/21 확인. 최종 보고서는 승인 대기 초안이다. |

## 2. 결함과 원인

- `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java:62–65`는 이벤트의 `targetOid`를 그대로 채번 경로에 넘길 수 있다. 공통 경로에서 null 식별자로 이력을 남기는 것 자체는 정상이다.
- `e223d1ee4` 기준 `ShareHistoryJPAdapterRepository.java:317–319`는 null 여부와 관계없이 `ShareHistoryJPARepository.java:22–26`의 `findNextTargetVersion`에 위임했다. JPQL의 `a.targetOid = :targetOid`에 null을 바인딩하면 SQL 등치 비교가 `UNKNOWN`이 되어 기존 null-oid 행이 제외된다. 따라서 `COALESCE(MAX(a.targetVersion), 0) + 1`이 매번 1을 반환했다. 두 파일의 기준 경로는 §4에 명시했다.
- [`docs/db/dbml/share.dbml:408,416`](../../../docs/db/dbml/share.dbml#L408)은 조회용 `idx_share_history_target (target_type, target_oid, event_time)`과 복합 유니크 인덱스 `uk_share_history_target_version (target_type, target_oid, target_version)`을 정의한다. NULL을 서로 다른 값으로 처리하는 DB에서는 같은 유형의 null-oid 행에 버전 1이 중복돼도 유니크 위반이 아니며, 버전 증가 자체도 이 제약에 위배되지 않는다. DBML은 인덱스 정의 근거이지 운영 DB의 NULL 동작이나 실행 계획의 검증 근거가 아니다.

## 3. D1~D4 결정과 채택하지 않은 대안

| 결정 | 채택 내용 | 채택하지 않은 대안 |
| --- | --- | --- |
| D1 | 어댑터에서 null일 때만 별도 `IS NULL` JPQL로 분기하고 기존 비-null 등치 조회를 그대로 둔다. | `WHERE`의 `OR`/`COALESCE`로 단일화: 비-null 경로의 쿼리를 변경하고 복합 인덱스 활용 가능성에 영향을 줄 수 있다. 집계 결과의 `COALESCE(MAX(...), 0)`는 유지한다. |
| D2 | 같은 `target_type`의 null-oid 행을 한 체인으로 취급한다. 빈 체인은 1, 기존 버전 1이 있으면 다음은 2다. | 항상 1로 고정: 수락 조건 미충족. 기존 행 재채번·마이그레이션: 승인 범위 밖이다. |
| D3 | 내부 영속화 구현만 변경한다. 공개 포트·Javadoc, 호출자·저장 정책, DBML·엔티티 매핑·인덱스, 운영 의존성은 변경하지 않는다. | 공개 포트 변경: 내부 분기로 충분하다. #190의 경로별 저장 정책 통일: 별개의 도메인 결정이다. |
| D4 | 격리 인메모리 H2 단일 스키마에서 실제 어댑터·JPQL을 검증한다. 신규 3건 및 기존 18건에 대해 모듈 회귀를 확인한다. | 운영·공유 DB, 운영 DDL, 전체 스위트와 GenTest: 승인·검증 범위 밖이며, H2 검증으로 대체 증명하지 않는다. |

## 4. Stage별 결과

Java 경로의 공통 접두어는 `now-share/now-share-persistence-jpa/src/`다.

| 단계 | 변경 파일·구현 지점 | 결과 |
| --- | --- | --- |
| 0 · `8273739af` | `aiworks/plans/2026_12/task_m100_191.md`, `aiworks/todos/2026_12/todo_20261205.md`, 로컬 Workflow State | 계획·승인 범위 기록. 검증 미실행. |
| [1](../../working/2026_12/task_m100_191_stage1.md) · `e223d1ee4` | `test/java/com/nowone/share/persistence/jpa/ShareHistoryTargetVersionTest.java`와 단계 문서 추가. 별도 승인으로 `main/java/com/nowone/share/persistence/jpa/` 아래 `entity/ShareDbCacheEntity.java`, `entity/ShareSolidCacheEntity.java`, `repository/ShareDbCacheJPARepository.java`, `repository/ShareSolidCacheJPARepository.java`의 포맷만 정리. | 기존 18/18(종료 0), 정확 필터 RED 2/3 및 변경 후 모듈 20/21(둘 다 종료 1), 최종 Spotless 종료 0. |
| [2](../../working/2026_12/task_m100_191_stage2.md) · `3464a1ba5` | `main/java/com/nowone/share/persistence/jpa/repository/ShareHistoryJPARepository.java:28–32`에 `findNextTargetVersionWithoutOid` 추가. `main/java/com/nowone/share/persistence/jpa/ShareHistoryJPAdapterRepository.java:317–323`에서 `targetOid == null`일 때만 분기. 단계 문서 추가. | 동일 필터 GREEN 3/3, 모듈 21/21, 최종 Spotless와 독립 `compileJava` 종료 0. |
| [3](../../working/2026_12/task_m100_191_stage3.md) · 미커밋 | `docs/reference/event-history.md` §2 표·§2.3·§6–7 및 Stage 3 문서. “항상 1”을 유형별 증가 계약으로 교체. | 지정 명령 3개 모두 종료 0. XML 신규 3/3, 기존 18/18(기존 실행 결과 재사용). |
| 4 · 미커밋 | 이 보고서, `aiworks/todos/2026_12/todo_20261205.md`의 #191 절, `.scratch/workflow/state/task_github_191.md` 갱신. | Stage 3 증거로 보고서 초안 작성. 별도 Gradle 실행 없음. |

**RED → GREEN:** `incrementsVersionForNullTargetOid()`는 Stage 1에서 빈 체인의 1을 통과한 뒤 `expected: <2> but was: <1>`로 실패해 버전 3 단언에 도달하지 못했다. Stage 2에서는 동일 필터로 1 → 2 → 3을 끝까지 확인했고, `preservesVersionForIdentifiedTarget()`과 `separatesVersionChainsByTargetType()`도 통과했다. Stage 1 RED는 결함 재현이며 §6의 실패 0 자동 전이 조건을 충족한 것이 아니다. 이 보고서는 Stage 2가 이미 지시·구현·커밋된 상태에서 결과를 정리한다.

## 5. 검증 결과 표

명령은 `.\gradlew.bat :now-share:now-share-persistence-jpa:<태스크> --console=plain` 형식이다. 정확 필터는 `--tests "com.nowone.share.persistence.jpa.ShareHistoryTargetVersionTest"`다.

| Stage / 태스크 | 종료 | JUnit 전체 / 성공 / 실패 / 오류 / 건너뜀 | 증거 |
| --- | ---: | --- | --- |
| 1 `test` 기존 기준선 | 0 | 18 / 18 / 0 / 0 / 0 | 실제 실행 |
| 1 `test` 정확 필터 | 1 | 3 / 2 / 1 / 0 / 0 | 실제 실행, 의도한 RED |
| 1 `test` 모듈 회귀 | 1 | 21 / 20 / 1 / 0 / 0 | 실제 실행, 기존 18/18 |
| 1 `spotlessJavaCheck` | 1 → 1 → 0 | 해당 없음 | 기존 네 파일 및 신규 테스트 파일 줄바꿈 정리 후 통과 |
| 2 `test` 정확 필터 | 0 | 3 / 3 / 0 / 0 / 0 | 실제 실행, GREEN |
| 2 `test` 모듈 회귀 | 0 → 0 | 21 / 21 / 0 / 0 / 0 (각각) | 포맷 적용 전후 실제 실행 |
| 2 `spotlessJavaCheck` / `compileJava` | 1 → 0 / 0 | 해당 없음 | 두 구현 파일 줄바꿈 정리 후 Spotless 통과. 독립 `compileJava`는 `UP-TO-DATE`(최초 모듈 테스트 명령에서 실제 컴파일). |
| 3 `test` | 0 | **21 / 21 / 0 / 0 / 0** | `UP-TO-DATE`. 모듈 `build/test-results/test/TEST-*.xml` 네 개 직접 확인. |
| 3 `spotlessJavaCheck` | 0 | 해당 없음 | `UP-TO-DATE` |
| 3 `compileJava` | 0 | 해당 없음 | `UP-TO-DATE` |

Stage 3의 세 `--dry-run`은 각각 종료 0이었으며, 금지 태스크는 그래프에 없었다. 기존 XML의 신규 3/3 및 기존 7/7 + 8/8 + 3/3을 집계했다. Stage 3에서는 테스트·포맷 검사·컴파일의 실제 재수행을 주장하지 않는다. Stage 4는 이미 확보한 검증 결과를 보고서에 정리했다.

## 6. 증명되는 것 vs 증명되지 않는 것

| 증명되는 것 | 증명되지 않는 것 |
| --- | --- |
| 격리 H2와 순차 실행에서 동일 유형 null-oid 체인의 1 → 2 → 3 증가, 식별자 체인의 기존 채번 유지, 다른 `target_type`의 체인 분리. | 동일 체인의 **동시 `MAX+1` 채번 충돌** 및 재시도·중복 저장 동작. |
| 테스트한 캐시 키·TTL 및 그룹 조회의 기존 회귀 18/18. 식별자 경로 JPQL과 DBML 인덱스 정의 불변은 소스 근거로 확인 가능. | **운영 DB별 실행 계획·인덱스 선택 및 NULL 취급 차이.** 인덱스 정의는 실제 운영 DB 제약·성능 증거가 아니다. |
| 순차 채번에서 null-oid 버전 1이 있으면 다음은 2. 코드에는 기존 행 갱신이나 마이그레이션이 없다. | **기존 중복 버전 데이터의 보정** 또는 실데이터 상태. 보정·마이그레이션 자체를 수행하지 않았다. |
| #190에서 정한 저장 여부 정책은 변경 대상이 아니며 호출자도 변경하지 않았다. | **`ROLLBACK` 체인 정책과의 상호작용.** |

## 7. 남은 위험·후속

- 동시에 같은 체인을 조회하면 같은 다음 버전을 반환할 수 있다. 충돌 방지나 재시도가 필요하면 별도 승인 후 검토한다.
- 운영 DB별 인덱스·NULL 의미와 `ROLLBACK` 체인 연계, 기존 중복 버전의 운영상 영향은 필요 시 별도 검증한다. 데이터 보정 여부는 이 Batch에서 결정하지 않았다.
- 운영·공유 DB, 운영 DDL, 저장소 전체 스위트, GenTest는 실행하지 않았다. Graphify 갱신은 산출물이 계획서 §5 범위 밖이어서 실행하지 않았다.

## 8. 승인 상태

Stage 1~4 작업 범위는 사전 일괄 승인 대상이다. 이는 Stage 1 RED를 성공으로 바꾸거나, Stage 3·4의 미커밋 상태를 전이 완료로 바꾸거나, 최종 승인을 대체하지 않는다. **현재 요청은 최종 보고서 승인**이다. 다음 네 게이트는 각각 별도 승인 대상이며 이 Batch에서 수행하지 않았다.

1. 최종 보고서 승인 — 대기.
2. `local/devel` 병합 — 별도 승인 대기, 미실행.
3. `devel` push — 별도 승인 대기, 미실행.
4. Issue #191 종료 — 별도 승인 대기, 미실행.
