# 최종 결과보고서 v3 — GraphQL 예외 공개 범위 제한 (#186)

- Issue: [github:NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186).
- 마일스톤 / 브랜치: GitHub `V1.0.0`(번호 2), 문서 `m100` / `local/task186`.
- Worktree: `D:/now_works/wt/task186/now-msa`.
- 기준: `5c8460e9b` (`local/devel`).
- 실행 방식: HIGH, Batch Stage 1~4. 수행계획·별도 구현계획·두 중단 사유의 재개를 각각 사용자 승인받았다.
- 상태: 구현·대상 검증·보고 정리 후 **최종 승인 대기**. merge·push·Issue 종료는 하지 않는다.

## 1. 결과 요약

CmException의 기존 다국어 처리와 공개 오류 코드는 유지하면서, 일반 예외 원문과 임의 확장 데이터의 공개를 막고 상관 ID를 응답·서버 로그에 연결했다.

현재 브랜치에는 Issue 최초 평가 이후의 일부 수정이 이미 있었다. 기존 일반 오류 마스킹·extensions 제한을 되돌리지 않고 남은 공통 번역 키·원문 fallback·상관 ID·실제 계약 검증만 수정했다.

### 실제 기능·테스트 변경: 세 Java 파일

1. `now-cm/now-cm-graphql/src/main/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolver.java`
   - 일반 오류는 기존 MessageSource의 `error.common`으로 번역한다.
   - msgId가 존재하고 번역되면 msgArgs·msgNameId 치환과 HTML 인코딩 1회를 유지한다.
   - msgId 없음·빈 값·번역 누락은 예외 원문 대신 공통 안내로 처리한다. 리소스도 없으면 안전한 키 문자열 `error.common`을 반환한다.
   - 오류당 서버 UUID를 생성해 `extensions.correlationId`와 기존 오류 로그에 연결한다.
   - 보호 메서드 시그니처·생성자 주입을 유지한다.
2. 같은 모듈 `src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java`
   - 실제 오류 빌더·표준 표현, 다국어·치환·인코딩, 일반/위장 GraphQLError, 무원인 래퍼, 원문·임의 데이터 비공개, UUID·정확한 키 집합을 검증한다.
3. `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolverContractTest.java`
   - 실제 관리자 Resolver·production 메시지 번들·최소 Spring 컨텍스트·GraphQL 실행 서비스·Log4j2 캡처를 연결한다.

관리자 main Resolver·CmException·CmGraphQLException·Gradle·메시지 번들·DBML·UI·의존성은 수정하지 않았다. 세 파일 포맷은 Palantir 규칙에 맞췄고 포맷 정리 전후의 본문은 공백을 제외하면 동일함을 확인했다.

## 2. 공개 응답 계약

| 대상 | 공개 메시지 | 직접 extensions |
| --- | --- | --- |
| 일반 예외·비도메인 GraphQLError | locale의 error.common | message, correlationId |
| 번역된 CmException | 기존 도메인 번역·공개 인자·필드명 치환 | message, correlationId, errorId |
| msgId 없음·번역 누락 CmException | locale의 error.common | message, correlationId, errorId |

최종 GraphQL 표준 응답에는 프레임워크의 `classification: DataFetchingException`이 추가된다. path·locations 등 표준 필드는 유지한다. `msgArgs`, `dataMap`, legacy `success`·`error` 및 임의 확장 객체는 반환하지 않는다.

HTML 인코딩은 표현 처리로만 유지하며 비밀정보 차단의 근거로 삼지 않는다. 번역 msgArgs는 공개 가능한 업무 값이라는 승인된 전제다. 어떤 문자열이든 자동으로 민감정보를 탐지·제거하는 기능은 아니다.

## 3. Issue 수락 조건별 증거

| 수락 조건 | 결과와 실제 증거 |
| --- | --- |
| 일반 오류의 내부 원문·스택·구성값 비공개 | 공통·관리자 테스트의 합성 비밀·가상 경로·예외 클래스·임의 확장 부재 검사 통과 |
| 공개 도메인 코드·번역·클라이언트 계약 | 기존 errorId와 번역·인자·필드명·HTML 1회 인코딩 회귀 통과. 원문 fallback 제한은 D1로 별도 승인받은 변경 |
| 응답 상관 ID로 서버 로그 추적 | 관리자 테스트의 네 실행에서 독립 UUID와 실제 Log4j2 원본 throwable·동일 ID 연결 확인 |
| extensions 허용 목록 테스트 고정 | 직접 확장과 toSpecification 및 실행 응답 맵의 정확한 키·값 집합 검사 통과 |
| 오래된 인코딩 기대를 공개 계약 테스트로 교체 | 원문 노출 기대를 제거하고 실제 빌더·직렬화·부재 검증으로 교체, 공통 11/11 통과 |

관리자 테스트는 **JUnit 1건 안에서 네 GraphQL 쿼리**를 실제 실행한다. 네 쿼리를 JUnit 4건으로 부풀려 집계하지 않는다.

## 4. 정착 상태 검증

소스·테스트 writer가 모두 완료한 뒤 결과를 대조했다. Stage 3 재포맷 이후 아래 검증을 다시 실행했으며 이후 기능 소스를 변경하지 않았다.

| 실제 명령 (`./gradlew.bat` 뒤 인자) | 종료 | 로그 (`.scratch/verification/`) |
| --- | --- | --- |
| `:now-cm:now-cm-graphql:test --tests "com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest"` | 0 | `task186-stage3-common-test-v3.log` |
| `:now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" -x :now-cm:now-cm-webui:minifyJS` | 0 | `task186-stage3-admin-test-v3.log` |
| `:now-cm:now-cm-graphql:compileJava :now-mvc-server:now-admin-mvc-server:compileJava` | 0 | `task186-stage3-compile-v3.log` |
| `:now-cm:now-cm-graphql:spotlessJavaCheck :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck` | 0 | `task186-stage3-format-check-v3.log` |

JUnit XML:

- `now-cm/now-cm-graphql/build/test-results/test/TEST-com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest.xml`: **11/0/0/0**, 시각 `2026-12-05T05:18:29.987Z`.
- `now-mvc-server/now-admin-mvc-server/build/test-results/test/TEST-com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest.xml`: **1/0/0/0**, 시각 `2026-12-05T05:19:14.298Z`.
- 합계 **12건, 실패 0·오류 0·건너뜀 0**. 실행하지 않은 전체 스위트의 통과를 주장하지 않는다.

`GRAPHIFY_VIZ_NODE_LIMIT=0`으로 `graphify update .`를 한 번 실행해 종료 0을 확인했다. 로그는 `.scratch/verification/task186-stage3-graphify.log`. 실제 graph.json은 41,419노드·98,365링크이며 세 변경 Java 파일의 노드를 확인했다. graph.html은 없고 ignore 정책대로 그래프 출력은 커밋하지 않았다.

최종 문서·범위·승인 상태·로그·JUnit·그래프 대조와 `git diff --check` 결과는 `.scratch/verification/task186-stage4-doc-check.log`에 기록한다. 문서만 바꾸는 Stage 4에서 테스트를 중복 실행하지 않는다.

## 5. 중단·재개·커밋 추적

| Stage | 커밋·결과 | 보고서 |
| --- | --- | --- |
| 1 | `f885c96a1`, 공통 구현·11/11·컴파일 | [Stage 1](../../working/2026_12/task_m100_186_stage1.md) |
| 2 | `8bc5749f6`, 관리자 실제 실행·로그 연결 1/1 | [Stage 2](../../working/2026_12/task_m100_186_stage2.md) |
| 3 | `8a98a02ae`, 범위 한정 포맷·12/12 재검증·compile·spotless·Graphify | [Stage 3](../../working/2026_12/task_m100_186_stage3.md) |
| 4 | 본 최종 보고서·todo·Stage 4 보고서를 함께 커밋 | [Stage 4](../../working/2026_12/task_m100_186_stage4.md) |

- 첫 중단: 관리자 dry-run에 UI 생성 task 포함. 실제 실행 전에 멈추고 사용자 승인 후 minifyJS 제외로 재개했다. [중단 보고 v1](task_m100_186_report.md), [구현계획 v2](../../plans/2026_12/task_m100_186_impl_v2.md).
- 둘째 중단: 공통 spotlessJavaCheck 종료 1. 수리·재시도 없이 멈춘 뒤 사용자 승인으로 세 파일만 포맷 정리·재검증했다. [중단 보고 v2](task_m100_186_report_v2.md), [구현계획 v3](../../plans/2026_12/task_m100_186_impl_v3.md).
- 자동 승인 Stage의 출처는 사전 일괄 승인(수행계획서 v1 §6 승인)이며, 각각 검증·범위·커밋 조건 확인 후 전이했다.

## 6. 한계·미실행·롤백

- 전체 테스트/build·GenTest·운영/공유 DB·운영 DDL·UI 압축·전체 Boot/HTTP/보안 필터 체인·운영 로그 접근통제는 검증하지 않았다.
- Graphify는 SQL parser 부재로 17개 SQL 파일을 추출하지 못했고 180개 파일의 구문 오류·부분 추출 경고가 있다. 코드 AST 갱신이며 문서 의미 추출·전체 그래프 완전성은 보장하지 않는다. 범위 밖 설치·파일 수정은 하지 않았다.
- deprecated API·Gradle deprecation 경고는 남아 있다. 공통 단위 테스트의 NOP logger 경고와 별개로 실제 로그 연결은 관리자 Log4j2 테스트로 증명했다.
- 공통·서버 GLOSSARY 파일은 현재 없으며 실제 소스·필수 매뉴얼·GLOSSARY-MAP으로 조사했다.
- 변경 기능에 대한 증거이며 운영 민감정보가 실제 노출되었던 사실을 확인한 것은 아니다.
- 롤백 단위는 위 Stage 커밋이다. 실제 revert·브랜치/Worktree 삭제는 별도 승인 후 수행한다.
- 원본 저장소·다른 Worktree·외부 Issue는 변경하지 않았다.

## 7. 최종 승인 요청

이 최종 결과보고서와 Stage 1~4 구현·검증 결과의 **최종 승인**을 요청한다. `local/devel` 통합·devel push·Issue 종료·Worktree 정리는 각각 별도 승인 대상이며 아직 실행하지 않았다.
