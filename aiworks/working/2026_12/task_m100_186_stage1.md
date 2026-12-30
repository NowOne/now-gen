# Stage 1 완료보고서 — 공통 GraphQL 공개 오류 계약 (#186)

- Issue / 마일스톤 / 브랜치: [NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186) / `V1.0.0`(문서 `m100`) / `local/task186`.
- 승인 근거: 수행계획 v1 D1~D4·Batch Stage 1~4, 구현계획 v1 및 minifyJS 제외 변경을 기록한 구현계획 v2.
- 현재 단계: Stage 1 구현·검증 완료, 본 보고서 포함 Stage 커밋 후 Batch 자동 승인 조건을 확인한다.
- 기준 커밋: `5c8460e9b`. 문서·최종 검증 owner는 orchestrator, 두 Java 파일 구현·집중 검증 담당은 fixer다.

## 1. 변경 범위

- `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java`
  - 기존 `error.common` MessageSource 키로 일반 예외 안내를 번역한다.
  - CmException의 msgId·msgArgs·msgNameId 번역과 HTML 1회 인코딩을 유지한다.
  - msgId 없음·빈 값·번역 누락은 원문 fallback 대신 공통 안내로 처리한다.
  - 오류당 UUID를 응답 correlationId와 기존 log 오버로드에 한 번 전달한다.
  - 기존 응답 허용 필드에 correlationId만 추가하고 dataMap·msgArgs·임의 확장은 반환하지 않는다.
- 같은 모듈 `src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java`
  - 실제 GraphqlErrorBuilder·toSpecification을 사용해 메시지·위치·경로·분류·확장 키 집합을 검증한다.
  - 합성 비밀·가상 경로·GraphQLError 구현 예외의 임의 확장, 원인 없는 래퍼, ko/en, 도메인 치환·인코딩, 누락 번역, UUID 독립성을 검증한다.
- 작업 문서: 수행/구현계획 v1·구현계획 v2·todo·최초 중단 보고 및 본 단계 보고. 기존 todo의 타 작업 항목은 변경하지 않았다.

Java 모델·관리자 main Resolver·메시지 번들·Gradle·DBML·UI 소스는 변경하지 않았다.

## 2. 실제 검증

| 명령 | 종료 코드 | 로그 |
| --- | --- | --- |
| `./gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" -x :now-cm:now-cm-webui:minifyJS --dry-run` | 0 | `.scratch/verification/task186-stage1-admin-dry-run-v2.log` |
| `./gradlew.bat :now-cm:now-cm-graphql:test --tests "com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest"` | 0 | `.scratch/verification/task186-stage1-common-test.log` |
| `./gradlew.bat :now-cm:now-cm-graphql:compileJava` | 0 | `.scratch/verification/task186-stage1-common-compile.log` |

JUnit XML:

`now-cm/now-cm-graphql/build/test-results/test/TEST-com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest.xml`

**tests 11 / failures 0 / errors 0 / skipped 0**. XML 시각 `2026-12-05T04:59:36.771Z`의 실제 실행 결과다. orchestrator가 XML·소스 diff·로그를 직접 대조했다.

관리자 v2 dry-run에서 minifyJS 및 하위 4개 task가 제외됐음을 확인했다. 최초 tasks/common dry-run 성공 증거는 재사용했으며 최초 중단 로그를 삭제하지 않았다.

## 3. 한계·미실행

- 공통 모듈 테스트의 SLF4J는 provider가 없어 NOP 경고가 있다. 이번 로그 연결 검증은 spy로 동일 throwable·UUID의 log 호출을 확인한 것이며 실제 로그 백엔드 출력 검증이 아니다. 실제 관리자 Log4j2 캡처는 Stage 2에서 수행한다.
- 관리자 정확 필터 테스트는 아직 dry-run만 했다. Spring 실행·프로덕션 번들 연결은 Stage 2의 수락 조건이다.
- Graphify 갱신·Java 포맷 검사는 Stage 3 예정으로 미실행이다. 전체 테스트·GenTest·UI 생성·운영 DB·push/merge/Issue 조작은 실행하지 않았다.
- 공개 번역 msgArgs가 업무상 공개 가능한 값이라는 승인된 전제는 유지한다. 자동 비밀정보 판별은 보장하지 않는다.

## 4. 다음 단계 진입 조건

본 Stage의 검증 통과·허용 파일 범위·보고서 및 Stage 커밋을 확인한 뒤, `사전 일괄 승인(수행계획서 v1 §6 Stage 1~4 승인)`으로 Stage 1을 승인하고 Stage 2에 진입한다. 최종 승인·통합·Issue 종료는 계속 별도 승인 대상이다.
