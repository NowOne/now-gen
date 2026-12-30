# #191 Stage 2 — null 대상 식별자 버전 채번 최소 구현

- **대상:** NowOne/now-msa #191 · `m100` · `local/task191` · 시작 HEAD `e223d1ee4`
- **상태:** Stage 2 지시에 따라 D1~D3을 구현하고 RED → GREEN을 확인했다. Stage 커밋은 오케스트레이터가 수행한다.
- **작성 기준:** 저장소의 `java-coding-standards`를 참고해 명시적 타입, 한국어 주석, Palantir Java Format을 적용했다. `now-share/GLOSSARY.md`는 워크트리에 없었으며, 관련 용어와 데이터 모델은 통합계획서 및 DBML에서 확인했다.

## 변경 파일과 설계 근거

Java 파일 경로는 `now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/` 기준이다.

| 변경 파일 및 구현 지점 | 변경 내용 |
| --- | --- |
| `repository/ShareHistoryJPARepository.java:28–32` | 어댑터에서 사용하는 null 대상 식별자 전용 `findNextTargetVersionWithoutOid`를 추가했다. 같은 `targetType`의 `targetOid IS NULL` 행만 모아 `COALESCE(MAX(a.targetVersion), 0) + 1`을 반환한다. 기존 조회 메서드와 JPQL(`:22–26`)은 변경하지 않았다. |
| `ShareHistoryJPAdapterRepository.java:317–323` | `targetOid == null`일 때만 새 조회를 호출한다. 그 외에는 기존 메서드에 동일한 인자를 그대로 전달한다. |
| `aiworks/working/2026_12/task_m100_191_stage2.md:1` | 변경 근거, 검증 증거, 남은 위험 및 Stage 3 진입 조건을 기록했다. |

`WHERE` 절에 단일 `OR` 또는 `COALESCE` 조건을 넣지 않아 비-null 경로의 기존 등치 조건과 복합 인덱스 활용 가능성을 유지했다. 새 경로의 `COALESCE`는 `WHERE` 절이 아니라 집계 결과에만 적용해 빈 체인의 다음 버전을 1로 만든다. 공개 포트 시그니처·Javadoc, 서비스와 호출자, 스키마·엔티티 매핑·인덱스, 운영 의존성 및 테스트는 변경하지 않았다.

## RED → GREEN 및 기존 테스트 회귀

[Stage 1 증거](task_m100_191_stage1.md)에서 정확 필터의 종료 코드는 **1**이었고 신규 3건 중 2건이 통과했다. `incrementsVersionForNullTargetOid()`는 `expected: <2> but was: <1>`에서 실패해 버전 3 단언에 도달하지 못했다. Stage 2의 동일 필터는 종료 코드 **0**, 신규 **3/3 통과**였다.

| 신규 케이스 | Stage 1 | Stage 2 |
| --- | --- | --- |
| `incrementsVersionForNullTargetOid()` | 버전 2 단언 실패(실제 1) | 통과: 같은 유형의 null-oid 체인이 1 → 2 → 3으로 증가 |
| `preservesVersionForIdentifiedTarget()` | 통과 | 통과: 식별자 경로에서 기존과 같이 4 반환 |
| `separatesVersionChainsByTargetType()` | 통과 | 통과: `targetType`별 체인이 독립적 |

모듈 전체 재실행의 JUnit XML에서 기존 `ShareCacheKeyContractTest` 7/7, `ShareCacheTtlContractTest` 8/8, `ShareDbCacheGroupQueryTest` 3/3을 확인했다. **기존 18/18, 전체 21/21 통과**, 실패·오류·건너뜀은 모두 0건이다.

## 실행 증거

아래 명령은 모두 `.\gradlew.bat`와 `:now-share:now-share-persistence-jpa:` 접두어를 사용했다. 모듈의 `build/test-results/test/TEST-*.xml`을 각 테스트 실행 직후 직접 읽어 `tests`, `failures`, `errors`, `skipped` 속성과 성공 `testcase`를 집계했다. 정확 필터에서 XML 1개, 모듈 전체에서 XML 4개를 확인했다.

| 명령 | 종료 코드 | JUnit 전체 / 성공 / 실패 / 오류 / 건너뜀 및 실행 상태 |
| --- | ---: | --- |
| `test`, `spotlessJavaCheck`, `compileJava` 대상 합동 `--console=plain --dry-run` | 0 | 해당 없음. 테스트 태스크는 대상 모듈 `test` 하나이며 GenTest 없음. 테스트 소스의 DB 연결은 인메모리 H2만 사용함을 별도 확인했다. |
| `test --console=plain` (최초 및 포맷 적용 후 최종) | 0 → 0 | 두 실행 모두 **21 / 21 / 0 / 0 / 0**. 최초 실행에서 대상 모듈 `compileJava`, `compileTestJava`, `test`가 실제 실행됐고, 최종 실행에서도 `test`가 실제 실행됐다. |
| `test --console=plain --tests "com.nowone.share.persistence.jpa.ShareHistoryTargetVersionTest"` | 0 | **3 / 3 / 0 / 0 / 0**, 실제 실행. |
| `spotlessJavaCheck --console=plain` (최초 → 최종) | 1 → 0 | 해당 없음. 최초 검사는 수정한 두 Java 파일의 혼합 줄바꿈만 보고했다. 최종 `spotlessJava`와 `spotlessJavaCheck`는 실제 실행됐다. |
| `spotlessApply "-PspotlessIdeHook=<수정한 두 Java 파일의 절대 경로를 쉼표로 결합>" --console=plain` (먼저 `--dry-run`, 이후 적용) | 0 → 0 | 해당 없음. 해당 모듈의 지정한 두 파일만 CRLF로 정리했다. |
| `compileJava --console=plain` (독립 실행) | 0 | 해당 없음. 대상 모듈 `compileJava`는 최초 테스트 명령에서 실제 실행했고 독립 실행에서는 `UP-TO-DATE`였다. |

저장소 전체 테스트, GenTest, 운영·공유 DB 접근, 운영 DDL, 커밋·push·merge·Issue 조작은 하지 않았다. Graphify 갱신은 통합계획서 §7에 따라 산출물 범위 승인이 없어 실행하지 않았다.

## 남은 위험과 Stage 3 진입 조건

- 동일 체인의 동시 `MAX+1` 조회는 같은 버전을 반환할 수 있다. 중복 저장·제약 충돌 여부와 재시도는 검증하지 않았다.
- 운영 DB마다 유니크 인덱스에서 `NULL`을 취급하는 방식이 다를 수 있다. H2 결과는 운영 DB의 제약 동작이나 인덱스 선택·실행 계획을 보증하지 않는다.
- 기존 null-oid 행의 중복 버전은 남는다. 이번 변경은 기존 최댓값 이후의 채번에만 적용되며, 재채번·데이터 보정·마이그레이션을 하지 않는다.
- [통합계획서 §6](../../plans/2026_12/task_m100_191.md#6-중단-조건롤백승인-게이트)에 따라 Stage 3은 사전 승인 범위 내에서 Stage 2 커밋 생성, 최종 검증 종료 코드 0, 신규·기존 실패 0, 허용 파일 범위 준수 및 강제 중단 조건 미해당을 모두 확인한 뒤 진입한다. 검증 및 변경 범위 조건을 충족했으며, 남은 커밋과 단계 전이는 오케스트레이터에 인계한다.
