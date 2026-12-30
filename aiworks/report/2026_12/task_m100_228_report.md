# #228 EC·ML-DSA JWK 지원 최종 결과보고

## 현재 결론

승인된3개Stage구현·검증·단계커밋완료,최종109개통과,최종결과승인대기다. 모듈포맷검사/Graphify갱신도exit0이다. Stage1 adeed9be0/Stage2 68d69f2c8/Stage3 e22db91cd 모두성공(exit0). 이 보고서·TODO·Stage3 해시 기록은 마지막 문서 커밋에 포함하며, 실제 해시·결과는 최종 응답과 ignored WSM에 기록한다. 최종승인·통합·Issue종료는미승인/PENDING이다.

## 작업·범위

GitHub NowOne/now-msa#228 / V1.0.0 / m100 / local/task228. Worktree /Users/nowone/nowworks/wt/task228/now-msa. 기준735bb1483b7a8cfce9747a06b87c3a8723963db3. 수행계획v2/구현계획v1 및Stage1~3Batch승인·보충승인범위안에서실행.

- EC P-256/P-384/P-521 JWK생성·복원(crv/x/y,고정좌표검증).
- MLDSA44/65/87 RFC9964 AKP/alg/rawpub,엄격SPKI/OID/길이/매개변수검증.
- JwtKey혼합JWKS/Builder/parse필드/alg정규화/불변성과RSA회귀유지.
- 기존RSA는포맷만. JWS서명·검증알고리즘확장·의존성/버전·DB·UI변경없음.
- keyList제네릭은List<?extendsPublicKey>로확장,eraseddescriptor/addKey유지. 외부subclass소스호환·반사generic정보변경제약은남는다.

## 검증 증거

모든명령cwd는해당Worktree. 로그root now-cm/now-cm-token-jwt/build/reports/task228/.

|검증|결과|증거|
|---|---|---|
|생성task안전dry-run|exit0,GenTest/타모듈test없음|preflight-dry-run.log|
|기존4클래스기준선|exit0,61개실패/오류/skip0|baseline-tests.log,baseline-junit-summary.txt|
|Stage1직접변환|exit0,31개실패/오류/skip0|stage1-tests-resume.log|
|Stage2통합|exit0,47개실패/오류/skip0|stage2-tests.log|
|Builderdescriptor|exit0,Listdescriptor/addKey유지|stage2-builder-descriptor.log|
|Stage3최종7클래스|exit0,109개실패/오류/skip0|stage3-tests.log,현재JUnit XML7개|
|전체모듈spotlessJavaCheck|exit0|stage3-format.log|
|GraphifyStage1/2/3|각exit0,HTML생성안함|stage1/2/3-graphify.log|

최종클래스별건수 Provider12/JwtKey16/EC16/MLDSA15/TokenGenerator13/Validation13/Signature24. 실제JUnit경로module build/test-results/test/TEST-각FQCN.xml. 명령원문과cwd/exit는각단계보고에기록했다. stage3소스정착후근거를재사용하며문서만바뀌었다고전체테스트를재실행하지않는다.

## 리뷰·한계·미실행

Oracle읽기전용Stage1/2/3리뷰에서확정결함없음,부모가산출물·JUnit·의미불변포맷·허용범위/stageddiff검사를완료했다. Stage3리뷰/109개XML/로그/Graphify HTML/wiki부재/stageddiff검사후e22db91cd exit0을확인했다. Skills hyper-waterfall/skill-router/verification-planning/java-coding-standards/step-back은실제필요단계에서적용. Skill code-review를실행했다고주장하지않는다.

GraphifySQL17개parser부재/180개부분구문추출/236무심볼경고는그래프완전성한계다. now-cm/now-inter GLOSSARY부재를기록했다. 루트전체build/test·GenTest·관리자서버·운영DB/키·push/merge·Issue조작은실행하지않았다. 실제BC1.80제공자12조합을검증했으나모든외부Provider를보증하지않는다.

## 커밋·예산·승인

- Stage1 adeed9be0,Stage2 68d69f2c8,Stage3 e22db91cd 모두성공(exit0).
- 최종보고/TODO/Stage3기록커밋은이보고서포함마지막문서커밋이다. 자기해시는미리기록하지않고완료여부는부모실행후확인한다. 성공Stage커밋3개+최종문서1개예정=총4개예정/상한6개.
- 자동승인Stage1/2/3. 작업지시자직접Stage별완료승인없음(사전Batch승인으로대체). 출처는사전일괄승인(수행계획v2 §5~§8 및구현계획v1 Stage1~3 사용자승인)이며Graphify metadata 보충승인도유지한다.
- 실제고유작업파일19개: 제품6+test4+plans3+stage보고3+TODO+finalreport+ignoredWSM=19. 승인된Graphify metadata는파일수예외이며강제추적하지않는다.
- 예산시작2026-12-09T13:41:31+0900유지,기록시각2026-12-09T15:28:49+0900·경과107분18초로120분이내,30파일/6커밋상한이내다.
- 소스/test정착15:23:57이후문서만수정했으므로109개통과/모듈포맷/Graphify근거는유효하다. 전체검증을불필요하게반복하지않는다.
- 최종승인후에만별도승인된통합·push/merge·Issue종료를수행한다. 현재요청은최종결과승인이다.

## 과거 차단·재개 이력(해소됨)

# #228 결과보고 — Stage 1 차단

> **현재 Stage 2 완료·Stage 3 실행 중:** 부모가 Stage 2 diff·47개 XML·Oracle 리뷰·Graphify exit0 검토 후 커밋 68d69f2c8 성공(exit0)을 확인했다. 사전 Batch 승인으로 Stage 2 완료 자동 승인 및 Stage 3 진입. STAGE_IMPLEMENTING/stage=3/current_stage=PENDING/hold=NONE, 기록시각: 2026-12-09T15:22:12+0900. 최종 검증 통과를 선기록하지 않는다. 기존 실패·승인 이력과 예산 시작 2026-12-09T13:41:31+0900은 유지한다.

## Stage 2 완료 및 현재 Stage 3 진입

- 실제 Stage 2 커밋 68d69f2c8, 부모 실행 성공(exit0). diff·47개 XML·Oracle 리뷰·Graphify exit0 검토 완료.
- 자동 승인 출처: 사전 일괄 승인(수행계획v2 §5~§8 및 구현계획v1 Stage1~3 사용자승인). Stage 3 제공자 테스트 및 최종 7개 클래스 검증 진행, 현재 미완료.
- Stage 1 adeed9be0 및 Stage 2 68d69f2c8 성공 커밋을 보존하며 최종 검증·최종 승인·통합·종료는 완료로 추정하지 않는다.

## 과거 Stage 2 검증 결과·검토 대기 기록

- 완료보고: aiworks/working/2026_12/task_m100_228_stage2.md. 수정 소스는 JwtKey.java/JwtKeyTest.java 2개이며 부모 검사 및 단계 커밋 대기다.
- 두 파일 한정 포맷 exit0(stage2-scoped-format.log), focused test exit0(stage2-tests.log), 실제47개(JwtKey16/EC16/ML15) failure/error/skip0.
- javap exit0(stage2-builder-descriptor.log), keyList JVM List descriptor 및 addKey 4개 유지. 승인 계획의 generic Signature/외부 subclass 소스 호환 제약은 남는다.
- 부모 Graphify update exit0(stage2-graphify.log),44662 nodes/107667 edges/2233 communities. SQL parser 부재·구문 일부 추출은 기존 그래프 완전성 한계다.
- Oracle 제품 diff·호출 경로·JUnit 읽기 검토에서 커밋 차단 문제 없음. 별도 실행 검증이 아니다.
- Stage 2 커밋 성공 후 사전 Batch 승인으로 Stage 3 진입한다. Stage 3은 제품 소스 변경 없이 제공자 호환·관련7테스트·포맷·Graphify 최종 검증 예정이며 현재 미실행이다.

## Stage 1 완료 및 Stage 2 진입 이력

- 실제 Stage 1 커밋 adeed9be0, 부모 실행 성공(exit0). 단계 소스 및 보고를 포함하며 자기 해시 보완은 다음 커밋에 기록한다.
- 부모 검토 완료: 범위·31개 JUnit XML·포맷 의미 동일·Oracle 리뷰·Graphify exit0·staged diff.
- 자동 승인 출처: 사전 일괄 승인(수행계획v2 §5~§8 및 구현계획v1 Stage1~3 사용자승인). 현재 Stage 2 JwtKey 통합 및 테스트 진행, Stage 2 미완료·Stage 3 미실행.

## 과거 Stage 1 검증 성공 및 검토·커밋 대기 기록

- 완료보고: aiworks/working/2026_12/task_m100_228_stage1.md. 소스 8개 및 보고서를 같은 Stage 커밋에 포함하며 실제 커밋 해시는 부모 실행 후 보완한다.
- 동일 focused 검증 exit0, 실제31개(EC16/ML15) failures/errors/skips0(stage1-tests-resume.log). 두 테스트 한정 IDE hook exit0(stage1-scoped-format-resume.log). 과거 기준선61개 성공 근거는 재사용한다.
- 부모 GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update . exit0(stage1-graphify.log), 44645 nodes/107595 edges/2283 communities. graph.json/GRAPH_REPORT.md 및 승인된 ignored metadata 갱신, HTML 생성 금지 유지. SQL parser 17 files 누락·syntax 180 files 부분 추출 경고는 그래프 완전성 한계이며 제품 테스트 실패가 아니다.
- 부모가 산출물 범위·증거·재스텁 수정 diff·원인 보존 assertion 재도달·RSA/JwtKey 포맷의 imports 정렬 및 공백 제외 본문 동일성과 staged diff를 검사한다. 현재 성공 Stage 커밋·작업 커밋 없음, Stage 2/3 미실행.

## 과거 테스트 setup 수정 재개 승인

| 종류 | 상태 | 범위 | 출처 | 기록시각 |
|---|---|---|---|---|
| Mockito 테스트 setup 수정 및 동일 검증 재개 승인 | APPROVED | 제품 코드·assertion 유지, 재스텁 설정 2곳만 수정 후 Stage 1 동일 검증 및 Stage 2~3 계속, 기존 예산 유지 | Mockito 테스트 설정 두 곳만 수정 후 동일 검증 재개/Stage 2~3 계속 요청에 사용자 `승인` 응답 | 2026-12-09T15:11:09+0900 |

- Oracle 추가 정적 리뷰에서 확정된 제품 버그는 없으나 실행 검증이 아니다. 제품 정상 또는 테스트 통과를 단정하지 않는다.
- 동일 CmException 객체 재전파 assertion은 재스텁 실패 뒤 미도달했으므로 설정 수정 후 동일 검증으로 재확인해야 한다.
- 이 문서 기록은 재개 승인만 반영하며 소스 수정·검증 재실행·통과·커밋을 의미하지 않는다.

## 과거 Stage 1 focused 실패·성공 검증·당시 승인 요청

- scoped Gradle 포맷 exit0, property 없는 별도 포맷 검사 exit0. 기존 테스트 기준선은 61개 failure/error/skip 0으로 성공했다.
- Stage 1 focused 합계 31개 중 29개 통과·2개 실패, JUnit errors0/skip0. 부모가 현재 JUnit XML을 직접 읽어 확인했으며 XML은 보존한다.
- ECJwkGeneratorTest: 16개 중 1개 실패, handlesNullUnsupportedKeyAndPreservesCause line206.
- MLDSAJwkGeneratorTest: 15개 중 1개 실패, handlesNullAndRejectsUnsupportedKeysWhilePreservingCause line215.
- 두 곳 모두 이미 thenThrow한 mock을 when(...).thenThrow(existing)로 재스텁하면서 기존 IllegalStateException이 제품 호출 전에 발생했다. 테스트 setup 오류로 원인을 좁혔으나 제품 정상은 단정하지 않는다.
- 원인 보존 검증을 약화하지 않고 doThrow(existing).when(mock).method() 또는 새 mock으로 setup만 수정한 뒤 동일 검증을 재개하는 사용자 승인을 요청한다. 현재 추가 수정·재시도는 하지 않는다.
- 로그 디렉터리: now-cm/now-cm-token-jwt/build/reports/task228/. 파일: scoped-format-resume.log, format-after-limited-cleanup.log, baseline-tests.log, baseline-junit-summary.txt, stage1-scoped-format.log, stage1-tests.log.
- JUnit XML: now-cm/now-cm-token-jwt/build/test-results/test/TEST-com.nowone.cm.token.jwt.ECJwkGeneratorTest.xml 및 now-cm/now-cm-token-jwt/build/test-results/test/TEST-com.nowone.cm.token.jwt.MLDSAJwkGeneratorTest.xml.
- 제품 생성기 2개·상수·SPI 주석·테스트 2개·기존 3개 파일 포맷까지 총 8개 소스 파일 변경을 미커밋으로 보존한다. Stage 1 미완료·작업 커밋 0, Graphify 및 Stage 2/3 미실행이다. 완료 또는 테스트 통과로 처리하지 않는다.

## 과거 scoped Gradle 재개 승인

| 종류 | 상태 | 범위 | 출처 | 기록시각 |
|---|---|---|---|---|
| scoped Gradle Spotless 및 Stage 1~3 재개 승인 | APPROVED | 기존 모듈 spotlessJavaApply + -PspotlessIdeHook 절대 허용 파일 목록(초기 4개 및 이후 승인된 새 Java들), 전체 spotlessApply 금지, property 없는 별도 spotlessJavaCheck 검증 | 기존 Spotless 파일 한정 실행·포맷 정리·Stage 1~3 재개 및 별도 검증 요청에 사용자 `승인` 응답 | 2026-12-09T14:29:50+0900 |

- 기존 :now-cm:now-cm-token-jwt:spotlessJavaApply를 -PspotlessIdeHook의 절대 허용 파일 목록으로 한정한다. 초기 대상은 JwkGenerator/JwtConst/JwtKey/RSAJwkGenerator 4개이며 이후에는 기존 승인 범위의 새 Java 파일만 포함한다. 전체 spotlessApply·전체 재포맷은 금지한다.
- 검증은 spotlessIdeHook property 없는 별도 모듈 spotlessJavaCheck로 수행한다. 과거 독자 API 런처 방식은 폐기한다. 별도 런처·새 수동 의존성 실행·버전 또는 의존성 변경은 없다.
- 아래 API 경로 및 실패 설명은 과거 승인·실행 이력이며 현재 실행 경로는 이 scoped Gradle 방식이다. 기존 승인 및 Graphify metadata 추가 승인 범위는 유지한다.

## 과거 3차 차단 증거 및 당시 승인 요청

- 공식 Formatter API 첫 실행은 JDK25 stdin 소스 런처의 --release와 --add-exports 7개 충돌로 API 도달 전 컴파일 실패, exit1을 반환했다.
- 부모가 now-cm/now-cm-token-jwt/build/reports/task228/formatter-api-resume.log(9줄)를 직접 읽고 확인했다. classpath 기록은 같은 디렉터리의 formatter-api-classpath.txt다.
- 소스 0·포맷 0·검사 0·실제 테스트 0·커밋 0. 기존 dry-run 증거는 보존하며 제품 테스트 통과로 처리하지 않는다.
- step-back 선택으로 독자 런처 대신 기존 Gradle Spotless의 파일 한정 실행 경로를 읽기 검토한 뒤 사용자 재개 승인을 요청한다. 아직 새 명령·테스트는 미실행이며 추가 재시도하지 않았다.

## 과거 공식 Formatter API 재개 및 Graphify 추가 승인 보충

| 종류 | 상태 | 범위 | 출처 | 기록시각 |
|---|---|---|---|---|
| 공식 Formatter API 재개 승인 | APPROVED | 기존 Spotless와 동일 공식 API+캐시 의존성으로 Stage 1 재개, 버전·소스 범위·120분/30파일/6커밋 유지 | 해당 재개·Graphify metadata 반영 요청에 사용자 `승인` 응답 | 2026-12-09T14:16:04+0900 |
| Graphify 로컬 메타데이터 추가 허용 | APPROVED | 수행계획 v2 §5의 두 출력 한정을 필수 ignored 로컬 metadata 및 정상 임시파일 교체·정리 허용으로 보충 | 사용자 `로컬 메타데이터 허용 (Recommended)` 응답 및 다음 `승인` 응답 | 2026-12-09T14:16:04+0900 |

- Oracle 원인 확정: manifest exports 7개, SPI transitive jackson-datatype-guava:2.22.1 누락. 고정 jar 16개 모두 캐시에 존재하며 jdeps 정적 분석에서 런타임 누락 없음.
- 기존 Spotless와 동일 공식 Formatter API를 사용한다. PALANTIR/formatJavadoc=false, reorderImports → RemoveUnusedImports → formatSource 순서로 허용 기존 Java 4개 미리보기를 계산한 후 한 번 출력한다. exit0일 때만 patch로 반영하며 실패 시 즉시 중단한다.
- 버전·Gradle·의존성·소스 범위·예산은 변경하지 않는다. 이 문서 갱신은 실제 공식 API 실행·소스 변경·검증 통과·커밋을 의미하지 않는다.
- Graphify 수행계획 v2 §5의 graph.json/GRAPH_REPORT.md 두 출력 한정은 사용자 명시 추가 승인으로 보충한다. graphify-out/ 안 manifest, label, sig, pending, buildstate, root, cache, lock, tmp 등 필수 도구 metadata를 ignored 로컬 파일로 허용하며 도구의 정상 임시파일 교체·정리를 허용한다. HTML/wiki 생성 및 강제 추적은 금지한다.
- 기존 계획 설계는 변경하지 않으며 추가 승인 근거를 WSM과 이 보고서에 기록한다. 실제 Graphify update는 미실행이다.

## 과거 2차 차단 증거

- manifest의 jdk.compiler exports 7개(file/main/parser/tree/util/code/api)는 적용되었으나 classpath에 CLI 경유 Jackson GuavaModule 런타임 의존성이 없었다.
- 회수된 실행 결과: exports 7개를 적용한 `java -cp "$CP" com.palantir.javaformat.java.Main --palantir`로 첫 JwkGenerator.java만 실행, exit1. 추가 파일 포맷 및 추가 자동 재시도 없음.
- 부모가 stderr를 직접 읽고 확인했다. 오류 핵심:

```text
java.lang.NoClassDefFoundError: com/fasterxml/jackson/datatype/guava/GuavaModule
```

- stderr: now-cm/now-cm-token-jwt/build/reports/task228/JwkGenerator.java.retry.formatted.stderr (8줄).
- classpath 기록: now-cm/now-cm-token-jwt/build/reports/task228/formatter-classpath.txt.
- stdout: now-cm/now-cm-token-jwt/build/reports/task228/JwkGenerator.java.retry.formatted (빈 파일).
- 위 파일은 모두 ignored로 보존한다. 소스 변경 0·실제 테스트 0·커밋 0이며 기존 dry-run 증거는 유효하다. 완료 또는 테스트 통과로 처리하지 않는다.

## 1차 차단 후 재개 승인 이력

> 사용자 `승인`으로 JVM export 옵션 및 Palantir 의존성으로 좁힌 classpath 보완 후 Stage 1 재개가 승인되었다(기록시각: 2026-12-09T13:46:56+0900). 아래 1차 실패 원문과 재개 승인은 과거 이력이며 현재는 최상단 Stage 2 완료·Stage 3 실행 상태다. 예산 시작 2026-12-09T13:41:31+0900은 초기화하지 않는다.

| 종류 | 상태 | 범위 | 출처 | 기록시각 |
|---|---|---|---|---|
| Stage 1 재개 승인 | APPROVED | formatter JVM export 옵션 및 Palantir 의존성으로 좁힌 classpath 보완 후 동일 Stage 1 재개 | 차단 보고의 formatter 실행옵션 보완 및 재개 요청에 사용자 `승인` 응답 | 2026-12-09T13:46:56+0900 |

## 1. 과거 중단 사유·승인 요청 기록

**BLOCKED: Palantir 2.100.0 CLI가 JDK25의 jdk.compiler 모듈 export 부족으로 IllegalAccessError, 종료 코드 1을 반환했다.** 승인된 강제 중단 정책에 따라 재시도하지 않았다. formatter JVM 모듈 export 옵션 보완 및 Palantir 자체 의존성으로 좁힌 안전한 classpath를 검토한 뒤 동일 Stage 1 범위 재개에 대한 사용자 명시 승인을 요청한다. 버전·의존성 변경, 전체 spotlessApply, 실패 무시, 소스 범위 확대는 제안하지 않는다.

## 2. 작업 식별·승인

- GitHub NowOne/now-msa#228 / V1.0.0 / m100 / local/task228.
- Worktree: /Users/nowone/nowworks/wt/task228/now-msa.
- 기준: 735bb1483b7a8cfce9747a06b87c3a8723963db3.
- 수행계획 v2·구현계획 v1·Stage1~3 Batch 범위·소스검증단계commit은 사용자의 직전 `승인`으로 승인되었다.
- 현재 Stage1 미완료, hold=BLOCKED. 자동승인 Stage 없음, 성공 Stage 커밋 없음, 작업 커밋 없음.
- 선택 Skill: hyper-waterfall/skill-router/verification-planning/ java-coding-standards. 부모 호출과 Stage1 lane의 문서·규칙 확인을 구분한다.

## 3. 실제 실행·증거

- 예산 시작 기록: 2026-12-09T13:41:31+0900. Stage1 lane 사전확인:13:41:53+0900.
- 사전 cwd/브랜치/HEAD/JDK25.0.2·status·로그경로ignore 확인 성공.
- 구현계획 §6 정확 Gradle dry-run exit0. 생성 테스트·타모듈 test 실행 작업 없음.
- 로그: now-cm/now-cm-token-jwt/build/reports/task228/preflight-dry-run.log.
- 부모가 로그의 BUILD SUCCESSFUL과 task 목록을 직접 확인했다. dry-run SKIPPED는 실제 테스트 통과가 아니다.
- 캐시 Palantir CLI --help exit0 후 첫 허용 파일 JwkGenerator.java의 포맷 결과 출력 시 첫 java가 exit1을 반환했다. IllegalAccessError는 lane 실행 tool stderr로 보고됐고 별도 실패 로그 파일은 없다. 실패 명령 원문 회수를 완료했으며 부모가 tool 실패 원문·소스 diff 0·dry-run 로그를 검토했다.
- 실패 시각은 별도 기록이 없다. 빈 출력 파일의 mtime은 2026-12-09 13:43:06+0900이며 실패 시각으로 단정하지 않는다.
- formatter jar: /Users/nowone/.gradle/caches/modules-2/files-2.1/com.palantir.javaformat/palantir-java-format/2.100.0/17e028367d9bcf5be79f4c18880f0f04149c64db/palantir-java-format-2.100.0.jar.
- 당시 classpath는 모든 Gradle 캐시 jar를 합친 값이었다. 아래는 실패 원문 기록이며 재현·재시도하지 않았다.

```sh
CP=$(find '/Users/nowone/.gradle/caches/modules-2/files-2.1' -name '*.jar' -print | paste -sd ':' -); for f in JwkGenerator.java constant/JwtConst.java dto/JwtKey.java impl/RSAJwkGenerator.java; do p="now-cm/now-cm-token-jwt/src/main/java/com/nowone/cm/token/jwt/$f"; out="now-cm/now-cm-token-jwt/build/reports/task228/$(basename "$f").formatted"; java -cp "$CP" com.palantir.javaformat.java.Main --palantir "$p" > "$out" || exit $?; diff -u "$p" "$out"; done
```

첫 java exit1의 stderr 핵심:

```text
java.lang.IllegalAccessError: class com.palantir.javaformat.java.JavaInput (in unnamed module @0x65c6e8ed) cannot access class com.sun.tools.javac.util.Log$DeferredDiagnosticHandler (in module jdk.compiler) because module jdk.compiler does not export com.sun.tools.javac.util to unnamed module @0x65c6e8ed
```

- ignored 부산물: build/reports/task228/JwkGenerator.java.formatted, 0바이트. 소스 파일에 적용하지 않았고 삭제하지 않았다.
- 모듈 spotlessJavaCheck·기존 테스트 기준선·제품 구현·Stage1 focused test·Graphify: 모두 미실행. JUnit 증거 없음.

## 4. 변경·미완료·롤백

소스 변경 0, 기능 구현 0. 미커밋 문서는 수행계획v1/v2·구현계획·TODO와 ignored WSM 및 이 차단 보고다. 부모 git status/diff 확인 결과 tracked 소스 변경은 없다. 임의 수리·재시도·테스트 제외·재포맷·커밋을 수행하지 않았다.

Stage1 생성기·테스트, Stage2 JwtKey 통합, Stage3 제공자 호환·최종 검증은 모두 남아 있다. 완료 또는 테스트 통과로 처리하지 않는다. 마지막 성공 Stage가 없으므로 Stage 롤백 대상도 없다. Worktree와 미완료 부산물을 보존한다.

재개 제안은 JVM 모듈 export 옵션 보완과 Palantir 자체 의존성으로 좁힌 classpath를 검토하는 것이다. 사용자 명시 승인 전 실제 재시도하지 않는다. 승인 후 같은 허용 소스·120분/30파일/6커밋 예산 안에서 수행한다. 원래 예산 시간은 임의 초기화하지 않으며 초과 시 별도 승인이 필요하다. 최종 승인·통합·Issue 종료는 여전히 별도다.
