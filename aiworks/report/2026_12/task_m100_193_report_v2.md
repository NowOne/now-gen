# 중단 결과보고서 v2 — JPA 삭제 테스트 대역의 추상 메서드 누락 (#193)

> **BLOCKED — Stage 3 테스트 컴파일 실패.** `AbstractSolidCacheJPAAdapterContractTest.RecordingAdapter`가 상위 캐시 저장소 인터페이스의 필수 메서드를 모두 구현하지 않아 `:now-cm:now-cm-data-jpa:compileTestJava`가 종료 1이었다. 자동 수정·재시도 없이 중단했고 Stage 3은 커밋하지 않았다. **해당 테스트 파일 내부 대역의 누락 메서드 보완·재검증 및 Batch 재개 승인**을 요청한다.

## 1. 작업·승인

- Issue / 마일스톤 / 브랜치: [github:NowOne/now-msa#193](https://github.com/NowOne/now-msa/issues/193) / `m100` / `local/task193`.
- Worktree: `D:/now_works/wt/task193/now-msa`.
- 수행계획 v1 D1~D5·Stage 1~4 Batch, 구현계획 v1·소스/테스트·검증·커밋은 승인되었다.
- 이전 Stage 2 포맷 중단은 사용자 별도 “승인”으로 5개 파일만 정리·재검증하여 해소했다. [이전 중단 v1](task_m100_193_report.md)은 이력이다.
- 마지막 성공 Stage: **Stage 2 / `23521bcf1`**, 공통 테스트 24/24 및 컴파일·포맷 검사 통과.
- 현재: `STAGE_IMPLEMENTING`, Stage 3, `BATCH`, `hold=BLOCKED`.

## 2. Stage 3 작성·검증 결과

서로 다른 fixer lane에서 Share 테스트 2개와 JPA 테스트 1개만 작성했다. 세 파일 모두 orchestrator가 실제 내용을 확인했으며 운영 코드는 변경하지 않았다.

| 검증 | 종료 코드·결과 | 로그 |
| --- | --- | --- |
| 구현계획 §5 E의 9개 직접 소비 모듈 및 Share default `compileJava` 그룹(공통 build 제외) | **0**, BUILD SUCCESSFUL, 100 tasks(95 executed·5 UP-TO-DATE) | `.scratch/workflow/task193-stage3-consumer-compile.log` |
| `.\gradlew.bat --offline --console=plain :now-share:now-share-graphql-service-default:test --tests "com.nowone.share.graphql.service.impl.DefaultShareSolidCacheGqlServiceTest" --tests "com.nowone.share.graphql.service.impl.DefaultShareDbCacheGqlServiceTest"` | **0**, 두 실제 소비 구현의 대역 테스트 통과 | `.scratch/workflow/task193-stage3-share-test.log` |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-data-jpa:test --tests "com.nowone.cm.data.jpa.persistence.abst.AbstractSolidCacheJPAAdapterContractTest"` | **1**, compileTestJava FAILED, 테스트 실행 전 실패 | `.scratch/workflow/task193-stage3-jpa-test.log` |

Share JUnit XML: `now-share/now-share-graphql-service-default/build/test-results/test/`; 별도 보관 `.scratch/workflow/task193-stage3-share-xml/`.

- `DefaultShareDbCacheGqlServiceTest`: 7/7.
- `DefaultShareSolidCacheGqlServiceTest`: 7/7.
- 합계 **14/14**, failures/errors/skipped 모두 0.
- JPA 신규 테스트는 **미실행**이다. 컴파일 실패를 JUnit 실패나 통과 건수로 집계하지 않는다.

Share 테스트는 OID-only 수정·cacheId-only 실패·양쪽 ID의 OID 우선·복사/대표 필드 보존·반환/null/예외 보존·삭제 DTO 위임을 검증했다. 소비 compile은 런타임·HTTP·DB 성공을 의미하지 않는다.

## 3. 원인과 제한된 수정안

컴파일러가 `AbstractSolidCacheJPAAdapterContractTest.java:101`의 `RecordingAdapter`에 `removeExpiresAt(int)` 구현이 없음을 보고했다. 실제 `CmSolidCacheRepository.java:23–70` 및 어댑터 상속 경로를 추가 대조한 결과, 다음 **6개 인터페이스 메서드가 테스트 concrete subclass에 필요**하다.

- `getValueByKey(String)`, `getIdByKey(String)`
- `removeByKey(String)`, `removeByGroup(String)`
- `removeOldest(int)`, `removeExpiresAt(int)`

`saveValue`는 운영 추상 어댑터가 이미 구현한다. 테스트 작성 시 부모의 protected 추상 메서드는 처리했지만 상위 인터페이스의 나머지 필수 메서드를 누락했다.

수정안은 **기존 허용 파일 `now-cm/now-cm-data-jpa/src/test/java/com/nowone/cm/data/jpa/persistence/abst/AbstractSolidCacheJPAAdapterContractTest.java` 안에만**, 삭제 계약에서 사용하지 않는 위 6개 메서드를 명시적으로 실패하는 대역으로 추가하는 것이다. 실제 두 remove는 그대로 유지하고 DB 경계인 delete·DTO 변환만 기록한다. 운영 코드·의존성·스키마 변경은 필요하지 않다.

## 4. 독립 리뷰·미실행·위험

- Hyper-Waterfall·Skill Router·Java Coding Standards·Verification Planning을 적용하고, Code Review를 Standards/Spec 읽기 전용 두 lane으로 수행했다.
- Standards의 NPE assertion 지적은 승인된 기존 Share 실패 보존 계약을 대조한 후 같은 리뷰어가 철회했다.
- Spec의 UUID catch 범위 지적은 실제 고정 길이 변환 경로를 확인한 후 같은 리뷰어가 추정이었다고 철회했다.
- 두 축의 남은 actionable finding은 0건이다. 단, 이 정적 리뷰는 실제 컴파일을 대체하지 못했고 테스트 대역의 추상 메서드 누락은 컴파일에서 확인되었다.
- Graphify update·최종 대상 build/포맷 검사·JPA 테스트 실행·Stage 4 보고는 미실행이다. 현재 실행 중인 writer나 검증 명령은 없다.
- Stage 3의 세 테스트는 미커밋으로 보존하며 Stage 1·2 커밋만 완료로 유지한다.

## 5. 현재 승인 요청

기존 D1~D5·8개 파일·Stage 1~4·예산을 유지하면서 **위 JPA 테스트 파일 한 곳의 누락 메서드 보완·지정 테스트 재검증 및 Batch 재개**를 승인받는다. 새 검증 실패 시 다시 즉시 중단한다. 최종 승인·통합·push·Issue 종료는 별도다.
