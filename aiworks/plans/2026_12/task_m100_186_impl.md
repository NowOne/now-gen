# 구현계획서 v1 — GraphQL 예외 공개 범위 제한 (#186)

- 작성일: 2026-12-05.
- Issue / 마일스톤 / 브랜치: [NowOne/now-msa#186](https://github.com/NowOne/now-msa/issues/186) / `V1.0.0`(문서 `m100`) / `local/task186`.
- 기준: `5c8460e9b` (`local/devel`), `D:/now_works/wt/task186/now-msa`.
- 상위 계약: [수행계획서 v1](task_m100_186.md) §3 D1~D4, §5 허용 파일, §6 Stage 1~4.
- 승인 근거: 수행계획서 승인 요청 뒤 사용자 “승인”, 이어서 “batch 모드로 승인”. 수행계획과 Stage 1~4의 Batch 범위는 승인되었다.
- 현재 상태: `IMPL_PLAN_DRAFTED`. **이 구현계획서와 소스 변경 승인은 아직 PENDING**이다. Stage 실행·테스트·커밋은 시작하지 않았다.

## 1. 변경 원칙

1. 공통 Resolver 한 파일의 실제 누출 경계만 수정한다. CmGraphQLException·CmException·관리자 main Resolver·메시지 번들·의존성은 수정하지 않는다.
2. 다국어 메시지를 새 static 문구로 덮지 않는다. 기존 `error.common`, msgId·msgArgs·msgNameId, HTML 출력 전 1회 인코딩을 활용한다.
3. 수행계획 D1에 따라 **msgId가 없거나 번역이 누락되었을 때만 원문 fallback을 공통 안내로 교체**한다. 번역이 있는 도메인 예외의 코드·인자·필드명 치환은 유지한다.
4. 기존 protected 메서드 시그니처와 생성자 주입을 유지한다. 메서드 정리나 스타일 변경은 승인된 세 파일의 필요한 부분으로 한정한다.
5. `var` 금지, 명시 타입, 상세 한국어 테스트 설명·주석, palantirJavaFormat을 적용한다.

## 2. 공통 Resolver 상세 설계

### 2.1 메시지 선택

- cause가 CmException이 아니면 `messageSource.getMessage("error.common", null, "error.common", locale)`을 사용한다. 원본 메시지·원인·스택을 인자나 default에 넣지 않는다.
- CmException의 msgId가 null/빈 값이면 동일 공통 안내로 처리한다.
- msgId가 있으면 MessageSource에서 번역 존재 여부를 구별한다. 번역이 없으면 공통 안내를 사용하며 `getMessage()` 원문으로 돌아가지 않는다.
- 번역이 있으면 기존 msgArgs를 적용하고 msgNameId 치환을 유지한다. msgNameId의 번역이 없는 경우 기존처럼 식별자를 유지하되 예외 원문을 추가하지 않는다.
- 마지막 `Encode.forHtml()`은 유지한다. 비밀정보 차단의 근거는 메시지 선택·필드 필터이며 HTML 인코딩이 아니다.
- 일반 예외, 래핑된 일반 예외, 원인 없는 CmGraphQLException, GraphQLError 구현 예외를 모두 동일한 경계로 처리한다. GraphQLError 원본 반환 경로를 다시 만들지 않는다.

### 2.2 상관 ID와 로그

- 오류 객체를 구성하는 경로에서 UUID를 한 번 생성한다. 정상 응답이나 모든 로그의 전역 추적 구조를 바꾸지 않는다.
- 생성한 문자열을 `extensions.correlationId`와 기존 `log(Throwable, String)` 경로에 전달한다. 메시지 인자는 `correlationId=<UUID>` 형태이며 원본 throwable의 서버 로그 기록을 유지한다.
- Resolver 내부의 중복 로그가 생기지 않도록 기존 resolveToSingleError의 선행 로그와 오류 구성 시점 로그를 하나로 정리한다. 원본 일반 예외 또는 래핑 예외의 실제 cause를 로깅하며, 원인 없는 래핑 예외는 래핑 객체 자체를 기록한다.
- 공유 mutable 필드·ThreadLocal·MDC 변경 없이 요청별 지역 변수만 사용한다. 클라이언트 제공 requestId를 새 공개 ID의 근거로 사용하지 않는다.
- 직접 getGraphQLError 호출에서도 ID 생성 정책이 일관되도록 구성한다.

### 2.3 확장 필드

| 오류 종류 | 직접 extensions | 최종 GraphQL 표준 표현 |
| --- | --- | --- |
| 일반/비공개 오류 | `message`, `correlationId` | 왼쪽 필드 및 프레임워크가 추가하는 `classification` |
| CmException 도메인 오류 | `message`, `correlationId`, `errorId` | 왼쪽 필드 및 프레임워크가 추가하는 `classification` |

CmException이지만 번역이 없는 경우에도 공개 도메인 errorId 자체는 기존 계약대로 유지한다. 이는 메시지 원문 공개 여부와 분리한다.

기존 gqe.getExtensions()를 복사·변경하지 않는다. `error`, `success`, `msgArgs`, `dataMap`, 임의 키, 예외 클래스명·스택·원문을 넣지 않는다. 프레임워크 분류값은 `DataFetchingException`이어야 하며 실제 라이브러리 동작을 계약 테스트로 고정한다. `path`, `locations` 등 GraphQL 표준 오류 필드는 그대로 유지한다.

## 3. 단위 계약 테스트

대상: `now-cm/now-cm-graphql/src/test/java/com/nowone/cm/graphql/exception/AbstractDataFetcherExceptionResolverTest.java`.

기존 분기 테스트의 getGraphQLError 대체 구현만으로 보안을 검증하지 않는다. 테스트 전용 하위 클래스는 필요한 protected 메서드를 노출하되 실제 오류 구성은 호출한다. mock DataFetchingEnvironment에 실제 오류 빌더가 필요한 실행 경로·locale 등을 설정한다.

| 시나리오 | 확인할 결과 |
| --- | --- |
| 합성 비밀·가상 내부 경로·HTML이 포함된 일반 예외 | 공통 번역, 원문·스택·표식이 직접/최종 오류 표현에 없음 |
| 일반 예외를 감싼 CmGraphQLException | 동일 공통 정책, UUID 존재 |
| Throwable이면서 GraphQLError인 합성 예외 | 원본 오류 message/extensions 반환 금지 |
| 원인 없는 CmGraphQLException | null cause에서도 안전한 공통 안내 |
| 한국어·영어 일반 오류 | `error.common`의 각 locale 번역 사용 |
| 번역이 있는 CmException | 기존 errorId·번역 유지 |
| 공개 msgArgs·msgNameId | 기존 인자 치환·필드명 번역 유지 |
| msgId 없음/빈 값·번역 누락 | 원문 fallback 없음, 공통 번역 |
| error.common도 누락 | 고정된 안전 키 `error.common`, 원문 아님 |
| 번역 문자열에 HTML 특수문자 포함 | HTML 인코딩 정확히 1회 |
| dataMap에 합성 비밀 및 임의 키 포함 | 응답 전체에 해당 키·값 없음, 원본 예외 데이터 불변 |
| 일반/도메인 응답의 직접·최종 확장 키 | §2.3의 정확한 집합 및 분류값 |
| 연속 오류 | 형식이 유효한 UUID가 각각 존재하고 독립적임 |

실제 비밀·실제 내부 경로·운영 데이터는 사용하지 않는다. 일반 오류 원문 인코딩을 기대하는 오래된 테스트는 원문 비공개 계약으로 대체한다.

## 4. 관리자 격리 실행·로그 계약 테스트

신규 파일: `now-mvc-server/now-admin-mvc-server/src/test/java/com/nowone/web/mvc/spring/exception/GraphQlDataFetcherExceptionResolverContractTest.java`.

- 실제 `GraphQlDataFetcherExceptionResolver`를 Bean으로 등록하는 최소 Spring 테스트 컨텍스트를 사용한다. 전체 애플리케이션 자동 설정·DB·네트워크 포트는 열지 않는다.
- 프로덕션의 `messages/message-error` 번들을 읽는 MessageSource를 구성한다. 단위 테스트용 임의 문구만으로 관리자 다국어 연결을 증명하지 않는다.
- 작은 GraphQL schema를 테스트 파일의 문자열로 정의하고 테스트 DataFetcher에서 합성 일반/도메인 예외를 던진다. 별도 schema 리소스 파일은 추가하지 않는다.
- Spring GraphQlSource와 실행 서비스의 예외 resolver 등록 경로를 거쳐 쿼리를 실행하고, 최종 GraphQL 표준 응답 맵으로 직렬화한다. 직접 Resolver 메서드 호출만으로 대체하지 않는다.
- 한국어/영어 일반 오류, 공개 도메인 오류, 일반 오류를 가장한 GraphQLError의 비공개 처리, 확장 필드의 정확한 집합을 확인한다.
- 서버의 실제 로깅 백엔드에 테스트용 메모리 캡처를 연결해 응답 correlationId와 동일한 로그 ID·원본 throwable을 확인한다. 테스트 후 appender·로그 설정을 반드시 복원한다.
- 운영 로그 접근통제·저장 기간·운영 HTTP/보안 필터 체인은 이 테스트로 검증했다고 주장하지 않는다.
- 기존 의존성으로 하네스나 로그 캡처가 불가능하면 임의 의존성 추가 없이 중단한다.

## 5. 실행 단계·쓰기 소유권·검증

같은 파일을 여러 에이전트가 동시에 수정하지 않는다. 문서·상태·승인 해석은 orchestrator가 계속 소유한다. 구현 담당은 승인 범위 내 코드와 관련 집중 검증을 소유하고, 최종 증거 판정은 orchestrator가 담당한다.

| Stage | 쓰기 범위 | 검증과 산출물 |
| --- | --- | --- |
| 1 | 공통 Resolver·기존 단위 테스트, stage1 보고서 | 공통 정확 필터 테스트, 공통 compileJava. 결과·XML·로그 검토 후 Stage 커밋 |
| 2 | 신규 관리자 계약 테스트, stage2 보고서 | 관리자 정확 필터 테스트. 실제 번들·실행 서비스·로그 캡처 증거와 Stage 커밋 |
| 3 | 위 세 Java 파일의 리뷰 수정만, stage3 보고서, 승인 범위의 Graphify 출력 | 리뷰 후 변경된 경계의 테스트만 재검증, 컴파일·포맷 검사, Graphify 갱신·diff 확인 후 Stage 커밋 |
| 4 | stage4 보고서·최종 보고서·todo·상태 | 수락 조건 증거·한계·범위 일치, git diff --check, 문서 Stage 커밋 후 FINAL_REPORT_DRAFTED |

각 Stage는 보고서와 소스를 같은 커밋에 포함한다. Stage 4가 완료돼도 최종 승인·통합·push·Issue 종료는 PENDING이다. Stage 범위는 상위 계획과 같은 1~4, 예산은 120분·30파일·6커밋이다.

### 계획 명령 — 아직 모두 미실행

Stage 1의 첫 동작은 task/실행 그래프 사전 확인이다. `--dry-run` 결과에 now-cm-gen 테스트·UI 실행·소스 생성·운영 연동 task가 있으면 실제 task를 실행하지 않고 중단한다. Stage 2에 대해서도 관리자 정확 필터 명령의 task 그래프를 같은 방식으로 확인한다.

```powershell
./gradlew.bat :now-cm:now-cm-graphql:tasks --all
./gradlew.bat :now-cm:now-cm-graphql:test --tests "com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest" --dry-run
./gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest" --dry-run
./gradlew.bat :now-cm:now-cm-graphql:test --tests "com.nowone.cm.graphql.exception.AbstractDataFetcherExceptionResolverTest"
./gradlew.bat :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.spring.exception.GraphQlDataFetcherExceptionResolverContractTest"
./gradlew.bat :now-cm:now-cm-graphql:compileJava :now-mvc-server:now-admin-mvc-server:compileJava
./gradlew.bat :now-cm:now-cm-graphql:spotlessJavaCheck :now-mvc-server:now-admin-mvc-server:spotlessJavaCheck
$env:GRAPHIFY_VIZ_NODE_LIMIT = "0"
graphify update .
git diff --check
```

위 명령은 계획일 뿐 실행 결과가 아니다. 보고서에는 실제 명령·종료 코드·근거 경로를 한국어로 기록한다.

### 정적 가용성 근거와 한계

- 루트 `build.gradle:55-72,103-107`에서 하위 프로젝트 Java·Spotless·JUnit Platform 구성을 확인했다. `:296-310`에서 JUnit Jupiter·Mockito Jupiter·AssertJ 및 JUnit Platform launcher의 공통 테스트 의존성을 확인했다. 따라서 common 모듈의 개별 build.gradle에 testImplementation이 없다는 이유로 의존성이 없다고 판단하지 않는다.
- `now-cm/now-cm-graphql/build.gradle:27-35`는 SLF4J API·OWASP encoder·Spring GraphQL을 선언한다. common 테스트에서는 새 로깅 구현을 추가하지 않고 실제 로그 캡처는 Log4j2를 선언한 관리자 서버 테스트에서 담당한다.
- 관리자 `build.gradle:49-54,192-195`의 Log4j2·Spring GraphQL·테스트 의존성을 확인했다. 실제 해석된 runtime classpath와 appender 가용성은 승인 후 확인한다.
- 기존 `CmsGraphqlSchemaTest.java:29-36,46-92`는 스키마 조립·문서 검증까지만 하며 실행 하네스 선례가 아니다. §4의 최소 실행 하네스는 이번 작업의 신규 검증 코드다.
- 로컬 캐시 graphql-java 25.1 JAR의 javap 조사에서 오류 빌더 기본 분류가 DataFetchingException임을 확인한 조사 결과를 받았다. 이것은 현재 Gradle 의존성 해석 완료나 테스트 통과 증거가 아니다. 실제 응답 맵 테스트로 재확인한다.
- CmException의 생성자·builder와 getMsgId/getMsgArgs/getMsgNameId를 기존 테스트 입력 구성에 사용한다. 모델 클래스 수정이나 새로운 공개 예외 타입 추가는 하지 않는다.

## 6. 검증 증거·실패 처리·완료 판정

- 명령별 종료 코드·로그 파일, 각 모듈 `build/test-results/test/TEST-*.xml`의 tests/failures/errors/skipped를 기록한다. 새 Worktree에서 과거 다른 작업의 결과를 가져와 통과로 처리하지 않는다.
- 정착된 소스에서 유효한 결과만 재사용한다. 코드나 테스트 입력을 바꾼 뒤에는 해당 증거를 재검증한다.
- 검증 실패 시 로그·XML을 읽어 실패 범위를 확인하고 **Batch를 즉시 BLOCKED로 중단**한다. 자동 재수정·재시도로 중단 게이트를 우회하지 않는다.
- Graphify CLI는 있지만 기존 graph.json은 없다. update 결과를 확인하고 실패 시 일반 탐색으로 이미 대체했다는 사실과 별개로 Batch hold를 기록한다. HTML은 생성하지 않는다.
- 미결 설계·범위 밖 변경·예산 초과·파괴적 조작·외부 시스템 연동·사용자 미커밋 충돌도 동일 중단 조건이다. 미완료 Stage는 커밋하지 않는다.
- 단계 커밋의 SHA와 보고서를 롤백 단위로 남긴다. 실제 revert·삭제는 별도 승인 후에만 수행한다.
- 전체 테스트·GenTest·운영/공유 DB·운영 DDL·의존성 변경·UI 테스트·전체 자동 포맷·push/merge·Issue 조작은 실행하지 않는다.

## 7. 구현 승인 요청

수행계획 D1~D4와 Stage 1~4의 Batch 사전 일괄 승인은 확보했다. **이 구현계획서 v1과 §2~5 범위의 소스·테스트 수정 및 단계별 커밋**을 승인받은 뒤 실행한다. 새로운 공개 정책이나 허용 파일 확장은 제안하지 않는다.

이 구현계획 승인은 이미 승인된 **Batch Stage 1~4 실행의 선행 게이트**다. 최종 보고서 승인·merge·push·Issue 종료는 포함하지 않는다.
