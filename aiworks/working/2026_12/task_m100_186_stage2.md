# Stage 2 완료보고서 — 관리자 GraphQL 실행·로그 계약 (#186)

- Issue / 마일스톤 / 브랜치: [NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186) / `V1.0.0`(문서 `m100`) / `local/task186`.
- 승인: 수행계획 v1 §6 Batch Stage 1~4 및 구현계획 v1/v2.
- 선행 Stage: `f885c96a1`, 공통 계약 테스트 11/11·compileJava 통과.
- 현재: Stage 2 구현·검증 완료, 본 보고서 포함 커밋 후 자동 승인 조건 확인.
- 담당: fixer가 신규 테스트 한 파일 구현·집중 검증, orchestrator가 소스·XML·로그 대조와 문서·커밋을 소유했다.

## 1. 변경·검증 범위

신규 파일:

`now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolverContractTest.java`

- 최소 AnnotationConfigApplicationContext에 실제 관리자 GraphQlDataFetcherExceptionResolver를 등록한다.
- production `messages/message-error` 번들을 사용한다.
- 파일 내부 SDL·DataFetcher·GraphQlSource·DefaultExecutionGraphQlService로 쿼리를 실제 실행하고 response.toMap()을 검증한다.
- 일반 오류 한국어·영어, 도메인 코드·번역, GraphQLError 구현 예외의 우회 방지를 네 번의 실행으로 확인한다.
- 공개 응답 전체의 합성 비밀·가상 내부 경로·임의 확장 부재와 정확한 extensions 키 집합을 확인한다.
- 각 실행의 UUID가 독립적이며, 실제 Log4j2 클래스 로거 이벤트에서 같은 UUID와 원본 throwable이 연결됨을 확인한다.
- 테스트 전용 appender만 추가·제거하며 기존 로그 레벨·부모 전달 설정은 변경하지 않는다.

기존 두 공통 Java 파일·관리자 main Resolver·Gradle·메시지 번들·UI·DBML은 이번 Stage에서 변경하지 않았다.

## 2. 실행 증거

```powershell
./gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" -x :now-cm:now-cm-webui:minifyJS
```

- 종료 코드: **0**, 로그 `BUILD SUCCESSFUL in 5m 12s`.
- 로그: `.scratch/verification/task186-stage2-admin-test.log`.
- XML: `now-mvc-server/now-admin-mvc-server/build/test-results/test/TEST-com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest.xml`.
- JUnit: **tests 1 / failures 0 / errors 0 / skipped 0**. 단일 테스트 안에서 네 GraphQL 쿼리를 실행한다.
- XML 실행 시각: `2026-12-05T05:09:34.400Z`.
- 실제 로그에서 minify·GenTest·bootRun 실행 없음. 관리자 compileJava·compileTestJava가 함께 실행됐다.
- orchestrator가 실제 테스트 파일·XML의 성공 집계와 correlationId/원인 예외 로그·Gradle 성공 로그를 확인했다.

명령이 120초를 넘겨 백그라운드로 전환됐지만 재실행하지 않고 동일 실행의 완료 알림과 결과를 사용했다.

## 3. 한계·미실행

- 컴파일러 deprecated API 경고가 있다. 실패나 테스트 건너뜀은 아니다.
- 포트·DB·전체 Boot 컨텍스트·운영 HTTP/보안 필터 체인 없이 Spring GraphQL 실행·표준 응답 맵 경계까지만 증명한다.
- 운영 로그 접근통제·보관 정책은 검증하지 않았다. 테스트 표식은 합성 데이터다.
- Stage 1 이후 공통 소스·테스트는 변경하지 않아 기존 11/11 증거를 재사용했다.
- 포맷 검사·최종 리뷰·Graphify는 Stage 3 예정으로 미실행이다. 전체 테스트·UI 압축·운영 DB·외부 통합은 실행하지 않았다.

## 4. 다음 단계

Stage 2 커밋·허용 범위·검증 통과를 확인한 뒤 사전 일괄 승인(수행계획서 v1 §6 승인)으로 Stage 3 리뷰·정착 상태 검증에 진입한다. 최종 승인·통합·Issue 종료는 별도다.
