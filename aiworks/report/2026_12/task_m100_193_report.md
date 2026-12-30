# 중단 결과보고서 v1 — GraphQL 서비스 계약·회귀 테스트 (#193)

> **BLOCKED — Stage 2 포맷 검증 실패.** `:now-cm:now-cm-graphql-service:spotlessJavaCheck`가 종료 코드 1로 실패했다. Batch 강제 중단 규칙에 따라 자동 수정·재시도·다음 Stage 진입을 하지 않았으며 Stage 2는 커밋하지 않았다. **허용된 Java 5개 파일의 포맷·줄바꿈 정리 및 관련 재검증 후 Batch 재개 승인**이 필요하다.

## 1. 작업·승인 상태

- Issue: [github:NowOne/now-msa#193](https://github.com/NowOne/now-msa/issues/193), 마일스톤 `V1.0.0` / `m100`.
- 브랜치·Worktree: `local/task193` / `D:/now_works/wt/task193/now-msa`.
- 수행계획: [v1](../../plans/2026_12/task_m100_193.md), D1~D5와 Stage 1~4는 사용자 “batch 모드 승인”.
- 구현계획: [v1](../../plans/2026_12/task_m100_193_impl.md), 범위 내 소스·테스트 수정·검증·단계별 로컬 커밋은 후속 사용자 “승인”.
- 현재 WSM: `STAGE_IMPLEMENTING`, Stage 2, `mode=BATCH`, `hold=BLOCKED`.
- 마지막 성공 커밋: **`21306b218`**, Stage 1 기준선 및 계획·todo·보고서.
- Stage 2는 작업 트리 변경으로 보존한다. Stage 3~4는 미진입이다.

## 2. 완료·미완료 범위

### 완료 — Stage 1

[Stage 1 보고서](../../working/2026_12/task_m100_193_stage1.md)의 공통 위임·UUID 정상 호환 테스트 **12/12**와 dry-run 2개·compileJava 통과를 근거로 커밋했다. `사전 일괄 승인(수행계획 v1 §6 승인)`으로 Stage 1을 자동 승인했다. 개별 직접 승인 Stage는 없으며, 사용자 승인은 계획과 전체 Stage 범위에 대한 사전 승인이다.

### 미완료 — Stage 2

운영 3개·테스트 2개 파일에 다음을 작성했으나 포맷 검증 미통과로 완료 처리하지 않는다.

- 인터페이스 8개 메서드의 한국어 계약 설명.
- 두 생성자의 `Objects.requireNonNull(cmService, "cmService")`; 기존 protected 필드·공개 시그니처 유지.
- 캐시 조회에서 누락 입력은 `NULL_ERROR(oid)`, 파싱 실패는 `DATA_VALIDATE_ERROR(oid)`로 국소 정규화.
- 하위 get 호출은 catch 바깥에 두어 예외를 보존하고 사용자 입력 원문을 오류 인자로 전달하지 않음.
- null 가드·오류 코드·위임 차단·유효 v4·null 검색 조건 전달 등의 회귀 테스트.

Share 운영 구현체·UuidUtil·DTO·JPA 운영 코드·생성기·GraphQL Resolver·의존성은 변경하지 않았다.

## 3. 실제 검증 근거

| 명령 | 종료·판정 | 로그 |
| --- | --- | --- |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:test --tests "com.nowone.cm.graphql.service.abst.AbstractGqlServiceTest" --tests "com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlServiceTest"` | **0**, 공통 지정 테스트 통과 | `.scratch/workflow/task193-stage2-common-test.log` |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:compileJava :now-cm:now-cm-graphql-service:spotlessJavaCheck` | **1**, compileJava UP-TO-DATE, spotlessJavaCheck FAILED | `.scratch/workflow/task193-stage2-compile-format.log` |

JUnit XML을 `now-cm/now-cm-graphql-service/build/test-results/test/`에서 직접 확인했다.

| testsuite | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| `com.nowone.cm.graphql.service.abst.AbstractGqlServiceTest` | 7 | 0 | 0 | 0 |
| `com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlServiceTest` | 17 | 0 | 0 | 0 |
| 합계 | **24** | **0** | **0** | **0** |

기준선 12건 대비 테스트 실패 회귀는 없지만 **포맷 검사 실패는 Batch 강제 중단 조건**이다. 단위 테스트 통과를 Stage 완료로 간주하지 않는다.

### 포맷 실패 내용

로그는 허용 범위의 다음 5개 파일을 위반 대상으로 보고한다.

1. `now-cm/now-cm-graphql-service/src/main/java/com/nowone/cm/graphql/service/GqlService.java`
2. 같은 서비스 패키지 `abst/AbstractGqlService.java`
3. 같은 서비스 패키지 `abst/AbstractSolidCacheGqlService.java`
4. `now-cm/now-cm-graphql-service/src/test/java/com/nowone/cm/graphql/service/abst/AbstractGqlServiceTest.java`
5. 같은 테스트 패키지 `AbstractSolidCacheGqlServiceTest.java`

로그의 diff에는 LF와 CRLF 불일치가 명시되어 있다. 출력이 일부 생략되어 있어 모든 차이가 줄바꿈뿐이라고 단정하지 않는다. 승인 후 기존 palantirJavaFormat 기준과 기대 줄바꿈에 맞춰 **이 5개 파일만** 정리하고 결과 diff를 대조하는 안을 요청한다. 모듈 전체 `spotlessApply`나 범위 밖 정리는 요청하지 않는다.

## 4. Skill·담당·위험

- Hyper-Waterfall·Skill Router로 HIGH/BUG_FIX·TEST·DOCUMENTATION과 Batch 중단 정책을 적용했다.
- Java Coding Standards·Verification Planning을 사용했다. 공통 코드·테스트 작성 담당 fixer의 변경을 orchestrator가 실제 diff로 검토했고, Gradle 실행·XML 대조·보고는 orchestrator가 수행했다.
- 현재 활동 중인 쓰기 lane은 없다. Stage 2 미커밋 파일을 유지하며 원본 저장소·다른 Worktree·원격 Issue는 변경하지 않았다.
- `graphify update .`, Share 소비·JPA 삭제 폴백 테스트, 전체 직접 소비 컴파일, 최종 리뷰는 **미실행**이다. 중단 후 선행 실행하지 않는다.
- 실제 HTTP·GraphQL 요청 오류·인가·DB·트랜잭션·성능은 계속 검증 범위 밖이다.

## 5. 요청하는 승인과 재개 조건

1. 기존 D1~D5·8개 Java 허용 범위·Stage 1~4·예산은 유지한다.
2. Stage 2의 **위 5개 파일에 한정한 포맷·줄바꿈 정리**, 동일 공통 테스트·compileJava·spotlessJavaCheck 재검증 및 Stage 2 이후 Batch 재개를 승인받는다.
3. 승인 후에도 새 검증 실패·범위 이탈·미결 설계 등 7개 중단 조건은 그대로 적용한다. 실패 Stage는 커밋하지 않는다.
4. 최종 결과 승인·통합·push·Issue 종료는 별도 승인 대상으로 유지한다.
