# #191 Stage 1 — 기준선 확인 및 회귀 테스트 RED

- **대상:** NowOne/now-msa #191 · `m100` · `local/task191` · 시작 HEAD `8273739af`
- **상태:** 의도한 결함을 재현했다. 모듈 포맷 검사는 통과했지만 신규 테스트 실패가 1건이므로 [통합계획서 §6](../../plans/2026_12/task_m100_191.md#6-중단-조건롤백승인-게이트)에 따라 Stage 2에 자동 진입하지 않는다. Stage 1 실행과 아래 포맷 예외만 적용했으며 커밋하지 않았다.
- **작성 기준:** 저장소의 `java-coding-standards` 문서를 읽고 명시적 타입과 한국어 주석을 적용했다. 기존 캐시 하네스에서는 H2/JPA 구성 방식만 참고했으며 기존 테스트와 지원 클래스는 수정하지 않았다.

## 기존 테스트 기준선과 회귀 결과

| 기존 테스트 클래스 | 변경 전 성공 / 전체 | 변경 후 성공 / 전체 |
| --- | ---: | ---: |
| `ShareCacheKeyContractTest` | 7 / 7 | 7 / 7 |
| `ShareCacheTtlContractTest` | 8 / 8 | 8 / 8 |
| `ShareDbCacheGroupQueryTest` | 3 / 3 | 3 / 3 |
| **합계** | **18 / 18** | **18 / 18** |

`ShareCacheJpaTestSupport`는 추상 지원 클래스이므로 별도 테스트 집계에 포함되지 않는다. 변경 전 모듈 테스트는 종료 코드 **0**이었다. 포맷 정정과 신규 테스트 추가 후 모듈 테스트를 필터 없이 재실행한 결과 기존 18건은 전부 통과했고, 모듈 명령의 종료 코드 **1**은 아래의 신규 RED 1건 때문이다.

## 신규 회귀 테스트

`ShareHistoryTargetVersionTest.java`는 케이스별 고유한 인메모리 H2 DB의 기본 단일 스키마에 `ShareHistoryEntity`만 매핑한다. 엔티티와 DBML에서 확인한 PK 및 `NOT NULL` 컬럼 `oid`, `session_id`, `request_id`, `action_type`, `target_type`, `hist_checksum`을 모두 채우고, `targetVersion`을 지정해 저장한다. `flush()`로 INSERT를 반영하고 영속성 컨텍스트를 비운 후 실제 `ShareHistoryJPAdapterRepository.getNextTargetVersion`을 호출한다. 저장소 프록시는 실제 JPQL을 실행하며 테스트에서 저장소 채번 메서드를 직접 호출하지 않는다.

| 케이스 | 검증 방법 | 실제 결과 |
| --- | --- | --- |
| (a) `incrementsVersionForNullTargetOid()` | 빈 null 체인의 다음 버전 1을 확인한다. 같은 유형의 null 버전 1과 식별자 버전 9를 저장하고 null 체인에서 2를 기대한다. 그 2를 저장한 뒤 3도 기대한다. | **실패(의도된 RED).** `ShareHistoryTargetVersionTest.java:87`의 `assertEquals(2, nextVersion)`에서 실제 1을 받았다. 뒤의 버전 3 단언에는 도달하지 않았다. |
| (b) `preservesVersionForIdentifiedTarget()` | `oid-1`의 버전 1·3·2를 별개 행으로 저장하고, 같은 유형의 null 버전 9를 제외한 `MAX + 1 = 4`를 확인한다. | **통과.** |
| (c) `separatesVersionChainsByTargetType()` | 기준 유형에 null 버전 7이 있어도 다른 유형의 null 체인은 1이다. 동일한 `oid-1`을 두 유형에 각각 버전 3과 1로 저장해 다음 버전이 4와 2로 분리되는지 확인한다. | **통과.** |

`build/test-results/test/TEST-com.nowone.share.persistence.jpa.ShareHistoryTargetVersionTest.xml`의 실패 메시지 원문:

```text
org.opentest4j.AssertionFailedError: expected: <2> but was: <1>
```

정확 필터와 모듈 재실행 모두 (a)만 동일한 단언에서 실패했다. [이벤트 이력 기록 정책 §2.3](../../../docs/reference/event-history.md#23-알려진-함정--null-식별자-행의-target_version-은-항상-1)대로 null에 대한 JPQL 등치 조건이 저장된 행을 매칭하지 못해 다음 버전이 1로 돌아오는 결함을 재현한 것으로 판단한다.

## 기존 main 파일 포맷 예외

최초 모듈 `spotlessJavaCheck`(종료 1)에서 보고된 기존 캐시 파일 네 개만 작업지시자의 별도 승인을 받아 포맷 전용으로 정정했다. 경로는 `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/` 기준이다.

| 파일 | 포맷 정정 |
| --- | --- |
| `entity/ShareDbCacheEntity.java` | `@UniqueConstraint` 인자 줄 분리 |
| `entity/ShareSolidCacheEntity.java` | `@UniqueConstraint` 인자 줄 분리 |
| `repository/ShareDbCacheJPARepository.java` | `findByKey` 선언을 한 줄로 정리 |
| `repository/ShareSolidCacheJPARepository.java` | `findByKey` 선언을 한 줄로 정리 |

`Resolve-Path -LiteralPath`로 확인한 네 절대 경로를 쉼표로 연결해 모듈 `spotlessApply`의 단일 `"-PspotlessIdeHook=<네 절대 경로>"` 인자로 지정했다. 동일한 대상으로 먼저 `--dry-run`을 했고, 훅 없는 모듈 전체 Apply는 실행하지 않았다. `git diff`에서 네 파일의 줄바꿈·들여쓰기만 바뀌었고, 공백을 제외한 내용이 각각 `HEAD`와 동일함을 확인했다. 로직, JPQL, 속성, 어노테이션 인자, 임포트의 의미 변경은 없다. 예외 적용 직후 검사는 신규 테스트 파일의 LF/CRLF 차이만 보고했다. 신규 파일의 작성 시 줄바꿈을 기존 테스트와 같은 CRLF로 맞춘 후 모듈 검사에서 종료 **0**을 확인했다.

## 검증 명령

| 명령 (`.\gradlew.bat`와 `:now-share:now-share-persistence-jpa:` 접두어 사용) | 종료 코드 | JUnit 전체 / 성공 / 실패 / 오류 / 건너뜀 |
| --- | ---: | --- |
| `test --console=plain --dry-run` | 0 | 해당 없음. 대상 모듈 `test` 외 테스트·GenTest 태스크 유입 없음 |
| `test --console=plain` (변경 전) | 0 | **18 / 18 / 0 / 0 / 0**, 실제 실행 |
| `spotlessJavaCheck --console=plain --dry-run` | 0 | 해당 없음 |
| `spotlessJavaCheck --console=plain` (최초 → 예외 적용 직후 → 최종) | 1 → 1 → **0** | 해당 없음. 최종 `spotlessJava` 및 `spotlessJavaCheck` 실제 실행 |
| `spotlessApply "-PspotlessIdeHook=<승인된 네 파일>" --console=plain` (`--dry-run` → 실제 적용) | 0 → 0 | 해당 없음 |
| `test --console=plain --tests "com.nowone.share.persistence.jpa.ShareHistoryTargetVersionTest" --dry-run` | 0 | 해당 없음. 대상 모듈에 한정 |
| `test --console=plain --tests "com.nowone.share.persistence.jpa.ShareHistoryTargetVersionTest"` | 1 | **3 / 2 / 1 / 0 / 0**, 실제 실행, 의도한 RED |
| `test --console=plain` (변경 후, 필터 없음) | 1 | **21 / 20 / 1 / 0 / 0**, 실제 실행. 기존 **18/18** 통과 |

저장소 전체 테스트, GenTest, 운영·공유 DB 및 운영 DDL은 실행하지 않았다. 독립 `compileJava` 검증은 Stage 1 범위 밖이며 테스트의 의존 태스크로만 실행했다. Graphify 갱신은 통합계획서 §7에 따라 산출물 범위 승인이 없어 실행하지 않았다.

## Stage 2 진입 조건과 남은 위험

- **승인 요청:** Stage 1 RED를 통과로 재분류하지 않는다. 계획서 §6의 실패 0 자동 전이 조건을 충족하지 못하므로 Stage 2 진입 방식을 작업지시자가 명시적으로 결정해야 한다.
- **승인 후 최소 변경:** `ShareHistoryJPARepository`에 동일 `targetType`과 `targetOid IS NULL`로 제한하는 `MAX(targetVersion) + 1` 전용 조회를 추가한다. `ShareHistoryJPAdapterRepository`에서는 `targetOid == null`일 때만 새 조회를 사용하고 기존 비-null 조회·공개 시그니처·스키마는 그대로 둔다. 동일 필터로 세 케이스 모두 GREEN이고 (a)의 1 → 2 → 3 체인이 끝까지 실행되어야 한다.
- **검증 한계:** H2 결과로 운영 DB의 NULL 유니크 제약과 인덱스 실행 계획을 보증하지 않는다. 동시 `MAX+1` 채번 충돌과 재시도, 기존 버전 1 중복의 보정, 이력 롤백 정책과의 상호작용은 검증하지 않았다.
