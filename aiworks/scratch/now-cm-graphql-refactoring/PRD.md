# PRD: now-cm-graphql 리팩토링

## 문제 정의

`now-cm-graphql` 프로젝트군(`now-cm-graphql`, `now-cm-graphql-controller`, `now-cm-graphql-service`)은 모든 도메인 서버가 공통으로 사용하는 라이브러리다. 그러나 정적 분석 결과 **심각도 High 5건 / Medium 11건 / Low 7건**, 총 23건의 결함이 발���되었다.

핵심 결함은 다음과 같다.

- **H-1** `AbstractDataFetcherExceptionResolver#exceptionResolver()`의 `@Bean` 메소드는 실제 호출되지 않아 다국어·에러코드 확장이 모든 도메인 서버에서 비활성 상태다.
- **H-2** `getMessage()`가 이중으로 HTML 인코��되어 클라이언트에 잘못된 문자열이 노출된다.
- **H-3** `GqlSchemaMappingAspect`가 매 요청마다 리플렉션으로 GQL path를 재계산하고, `accessChecker` 결과가 캐싱되지 않는다.
- **H-4** `graphql.GraphQLException`은 graphql-java 14.0부터 deprecated 되었음에도 상속 사용 중.
- **H-5** `GqlBatchLoadHelper`가 IN절을 매 호출마다 Gson으로 직렬화/역직렬화한다.

이 결함들은 10+ 도메인 서버의 GraphQL 응답 형식·로�� 정책·권한 검사 성능·메모리 안정성에 동시에 영향을 미친다.

## 해결 방안

분석 보고서(`aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md`)의 권장 순서에 따라 8개의 작업 단위로 분리해 점진적으로 리팩토��한다.

각 이슈는 다음을 보장한다.

1. 도메인 서버 전체에 동일한 동작 보장 (H-1, H-2)
2. 성능 임팩트가 큰 경로 우선 (H-3, M-9)
3. 라이브러리 업그레이드 차단 요소 ���거 (H-4, M-10)
4. 데이터 폭증 시 메모리 안전성 (H-5, M-8)
5. 그 외 가독성·견고성 항목 정리 (M-1 ~ L-7)

## 에픽/목표 개요

### 에픽

`now-cm-graphql` 공통 라이브러리 안정성·성능·현대화

### 목표

- 모든 도메인 서버에서 다���어 에러 응답·errorId·msgArgs·dataMap이 일관되게 동작
- GqlSchemaMappingAspect 핫패스의 리플렉션 호출을 클래스 1회/메서드 1회로 축소
- 권한 검사 결과를 캐싱해 동일 사용자 반복 호출 비용 절감
- BatchLoad IN절의 JSON 직렬화 제거 및 청크 분할로 메모리 안전성 확보
- Deprecated graphql-java API 사용 제거
- 매직 스���링 상수화 및 null-safety 명시

## 영향 범위

| 영역 | 영향 받는 모듈 |
|------|----------------|
| 상속 구현체 (H-1/H-2) | `now-am`, `now-flm`, `now-hr`, `now-corp`, `now-ct`, `now-login`, `now-share`, `now-sync`, `now-mvc-server` (admin/admin-msa) — 10+ 곳 |
| Aspect 사용 | `now-mvc-server/now-admin-mvc-server` (`SecurityConfig`) |
| BatchLoad 사용 | 도메인별 `@SchemaMapping` 다수 |
| 템플릿 (병��� 점검 필요) | `now-cm/now-cm-gen/project_template`, `now-cm/now-cm-gen/source/...` |

## 의존성 / 전제 조건

- Spring Boot 4.1.1, spring-graphql 2.0.4, graphql-java 23.x (현재 버전)
- Spring Framework `AnnotationUtils` 사용 (L-6)
- owasp-encoder 1.4.0 (XSS 인코딩)
- aspectj 1.9.22

## 작업 단위 (이슈 목록)

| 번호 | 제목 | 심각도 | 의존 |
|------|------|--------|------|
| 01 | [Exception Resolver 재구성 (H-1)](issues/01-exception-resolver-rework.md) | 🔴 High | — |
| 02 | [이중 HTML 인코딩 버그 수정 (H-2)](issues/02-double-html-encoding-fix.md) | 🔴 High | 01 |
| 03 | [GqlSchemaMappingAspect path/권한 캐싱 (H-3 + M-9)](issues/03-aspect-performance-cache.md) | 🔴 High + 🟠 Medium | — |
| 04 | [graphql-java Deprecated API 제거 (H-4 + M-10)](issues/04-graphql-java-api-modernize.md) | 🔴 High + 🟠 Medium | 01, 02 |
| 05 | [GqlBatchLoadHelper 최적화/청킹 (H-5 + M-8 + M-11)](issues/05-batch-load-optimize.md) | 🔴 High + 🟠 Medium | — |
| 06 | [매직 스트링 상수화·가독성 정리 (M-1 + M-5 + L-1 + L-3 + L-4 + L-5)](issues/06-constants-and-readability.md) | 🟠 Medium + 🟢 Low | — |
| 07 | [Aspect / log 정리 (M-2 + M-3 + M-4)](issues/07-aspect-exception-cleanup.md) | 🟠 Medium | — |
| 08 | [Controller / 메시지 / null-safety 정리 (M-6 + M-7 + L-2 + L-6 + L-7)](issues/08-controller-and-null-safety.md) | 🟠 Medium + 🟢 Low | 01, 02 |

## 완료 정의 (Done)

- [ ] 이슈 01 ~ 08 모두 `Status: ready-for-agent` 이상으로 승격
- [ ] 영향 받는 10+ 도메인 서버에서 회귀 테스트 통과
- [ ] `now-cm-graphql` 관련 단위 테스트(`GqlSchemaMappingAspectTest`, `GqlBatchLoadHelperTest`) 보강 후 통과
- [ ] `now-cm-gen` 템플릿(`project_template`, `source/...`) 동일 패턴 ��검 완료
- [ ] 분석 보고서(`aiworks/tech/now-cm-graphql-refactoring-analysis_20261006.md`)의 권장 작업 순서 로드맵과 실제 진행 결과 비교 후 `aiworks/feedback/`에 회고 기록
