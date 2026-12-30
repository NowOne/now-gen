# Stage 1 완료보고서 — 공통 서비스 위임 기준선 (#193)

- Issue / 마일스톤 / 브랜치: [github:NowOne/now-msa#193](https://github.com/NowOne/now-msa/issues/193) / `m100` / `local/task193`.
- 기준: `3f91df1f8c37ad052d34952c7612cf55db2714ae`, 전용 Worktree `D:/now_works/wt/task193/now-msa`.
- 승인: 수행계획 v1 D1~D5·Stage 1~4는 사용자 “batch 모드 승인”, 구현계획 v1·범위 내 수정·검증·단계별 로컬 커밋은 후속 “승인”.
- 상태: Stage 1 구현·검증 완료. 본 보고서와 테스트·계획·todo의 Stage 커밋 생성 후 사전 일괄 승인 조건을 확인해 Stage 2로 진행한다.

## 1. 적용 Skill·역할

Hyper-Waterfall·Skill Router로 HIGH/BUG_FIX·TEST·DOCUMENTATION 승인 게이트를 유지했다. Java Coding Standards의 명시적 타입·생성자 주입·한국어 테스트 설명을 적용했다. 공통 테스트 두 파일 작성은 fixer, 실제 파일 검토·Gradle 실행·XML 대조·문서·커밋은 orchestrator가 맡았다.

## 2. 변경 범위

- `now-cm/now-cm-graphql-service/src/test/java/com/nowone/cm/graphql/service/abst/AbstractGqlServiceTest.java`: 8개 위임의 정확한 인자·1회 호출·반환 참조/값, null 결과·동일 예외 전파.
- 같은 디렉터리 `AbstractSolidCacheGqlServiceTest.java`: 표준·대문자·축약 UUID의 같은 16바이트 변환·호출 1회, 기타 DTO·검색·카운트 위임, 부재·하위 예외 전파.
- 승인된 수행·구현계획, 당일 todo #193 항목을 첫 Stage 커밋에 함께 포함한다.
- 운영 소스는 변경하지 않았다. 생성자 가드와 새 입력 오류 정책은 Stage 2 대상이다.

## 3. 실제 실행한 검증

모든 명령은 Worktree 루트에서 실행했다. 경고는 Gradle 네이티브 접근·Gradle 10 호환 및 Mockito 계측에 따른 JVM 공유 경고이며 실패는 없다.

| 명령 | 종료 코드·결과 | 로그 |
| --- | --- | --- |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:build --dry-run` | 0, 대상 build 전이 확인 | `.scratch/workflow/task193-stage1-dryrun-common.log` |
| `.\gradlew.bat --offline --console=plain :now-share:now-share-graphql-service-default:test :now-cm:now-cm-data-jpa:test :now-mvc-server:now-admin-mvc-server:compileJava --dry-run` | 0, Share/JPA 테스트 및 관리자 컴파일 전이 확인 | `.scratch/workflow/task193-stage1-dryrun-consumers.log` |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:test --tests "com.nowone.cm.graphql.service.abst.AbstractGqlServiceTest" --tests "com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlServiceTest"` | 0, 11 tasks 실제 실행 | `.scratch/workflow/task193-stage1-common-test.log` |
| `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-service:compileJava` | 0, 5 tasks UP-TO-DATE | `.scratch/workflow/task193-stage1-compile.log` |
| `git diff --check` | 0 | 호출 결과 확인 |

두 dry-run 전체 출력에 생성·배포·now-cm-gen:test·minifyJS·서버 기동 작업이 없음을 확인했다. 관리자 경로의 now-cm-webui는 compileJava뿐이었다. dry-run은 테스트 실행 증거가 아니다.

JUnit XML 위치: `now-cm/now-cm-graphql-service/build/test-results/test/`.

| XML testsuite | tests | failures | errors | skipped |
| --- | ---: | ---: | ---: | ---: |
| `com.nowone.cm.graphql.service.abst.AbstractGqlServiceTest` | 5 | 0 | 0 | 0 |
| `com.nowone.cm.graphql.service.abst.AbstractSolidCacheGqlServiceTest` | 7 | 0 | 0 | 0 |
| 합계 | **12** | **0** | **0** | **0** |

착수 소스에는 모듈 자체 테스트가 없었고, 과거 평가의 NO-SOURCE를 이번 실행 결과로 재사용하지 않았다. 실제 추가 기준선은 12/12이며 이후 공통 회귀 비교 기준으로 삼는다.

## 4. 한계·다음 단계 조건

- 빌드 전체·Spotless·Share/JPA 실제 테스트·소비 컴파일·Graphify update는 이 Stage에서 미실행이다. 승인된 후속 Stage에서 수행한다.
- 서비스 대역만 사용했으며 DB·GraphQL 요청·인가·트랜잭션 검증이 아니다.
- 허용 파일 목록 밖 변경이나 검증 실패는 없었다. Stage 커밋·범위·성공 결과를 확인한 뒤 `사전 일괄 승인(수행계획 v1 §6 승인)`으로 Stage 1을 기록하고 Stage 2로 이동한다.
- 최종 승인·통합·push·Issue 종료는 미승인으로 유지한다.
