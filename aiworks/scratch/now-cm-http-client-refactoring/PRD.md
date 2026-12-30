# PRD: now-cm-web-http-client 리팩토링 (java.net.http.HttpClient 마이그레이션)

## 문제 정의

`now-cm/now-cm-web-http-client`는 모든 도메인 서버에서 공통으로 사용하는 HTTP 클라이언트 라이브러리다. 현재 JDK 1.1 시대의 `java.net.HttpURLConnection` 기반으로 작성되어 있으며, 정적 분석 결과 **심각도 High 6건 / Medium 8건 / Low 5건**, 총 19건의 결함이 발견되었다.

핵심 결함은 다음과 같다.

- **H-1** `HttpsURLConnection.setDefault*` 호출로 **JVM 전역 SSL 컨텍스트 오염**. 동일 JVM 내 다른 HTTPS 호출까지 영향을 받음.
- **H-2** `try-with-resources` 미사용으로 `BufferedReader`/`InputStream`/`OutputStream` leak 가능.
- **H-3** `DOSSLSocketFactory.enabledCiphers`의 lazy init이 thread-safe하지 않음.
- **H-4** `e.printStackTrace()` 사용, SLF4j 미활용.
- **H-5** `Result` inner class가 mutable (`httpStatusCode` public field, `changeContent` setter).
- **H-6** Trust-all SSL/HostnameVerifier(`disableSslVerification`)가 운영 빌드에 그대로 포함될 위험.
- **M-8** `HttpURLConnection` 자체가 HTTP/2, connection pool을 지원하지 않음 → 위 H-1, H-2, H-6의 **근본 원인**.

이 결함들은 now-inter, now-share, now-login 등 본 라이브러리를 사용하는 모든 도메인의 HTTPS 호출 안정성·보안·성능에 동시에 영향을 미친다.

## 해결 방안

분석 보고서(`aiworks/tech/now-cm-http-client-refactoring-analysis_20261007.md`)의 권장 순서에 따라 점진적으로 리팩토링한다.

본 PRD는 **첫 번째 이슈(Issue 01) — java.net.http.HttpClient 마이그레이션**을 다룬다. 이 이슈는 다음을 보장한다.

1. **H-1 (JVM 전역 오염)**: HttpClient 인스턴스별 SSL 설정으로 해결.
2. **H-2 (Resource leak)**: `BodyHandlers` + try-with-resources 패턴 적용.
3. **H-6 (Trust-all)**: 마이그레이션 시 trust-all 로직 제거 또는 명시적 opt-in.
4. **M-8 (레거시 API)**: `java.net.http.HttpClient`로 전면 교체, HTTP/2 + connection pool 지원.
5. **H-5 (Result 가변성)**: `record`로 동시 전환.
6. **H-3 (Thread-safety)**: `DOSSLSocketFactory` 제거 또는 `final`/eager init.

이로써 보안·안정성·성능을 동시에 확보하고, 후속 이슈(매직 스트링 상수화, 가독성 정리)의 토대를 마련한다.

## 에픽/목표 개요

### 에픽
`now-cm-web-http-client` 라이브러리 안정성·보안·현대화

### 목표
- 모든 HTTPS 호출이 **인스턴스별 SSL 정책**을 가지며 JVM 전역 오염 없음
- HTTP/2, connection pool 지원으로 외부 호출 성능 향상
- Result DTO의 진정한 불변성 확보
- `try-with-resources` 패턴으로 자원 누수 원천 차단
- SSL/Hostname 우회 코드가 운영 빌드에서 명시적으로 분리

## 영향 범위

| 영역 | 영향 받는 모듈 |
|------|----------------|
| 본 라이브러리 | `now-cm/now-cm-web-http-client` (3 클래스) |
| 컨슈머 (확인 필요) | `now-inter`, `now-share`, `now-login`, 그 외 `HttpUrlConnService`/`ClientRequest`/`Result` 사용처 |
| 빌드 | JDK 25 (이미 java.net.http.HttpClient 지원) |
| 의존성 | 외부 라이브러리 추가 없음 (JDK 표준 API) |

## 의존성 / 전제 조건

- JDK 25 (LTS) — `java.net.http.HttpClient` 사용 가능
- Spring Boot 4.0+ — `RestClient`는 본 마이그레이션에서 사용하지 않음 (HttpClient 직접 사용)
- 기존 컨슈머 모듈(`now-inter`, `now-share` 등) 시그니처 호환성 점검

## 작업 단위 (이슈 목록)

| 번호 | 제목 | 심각도 | 의존 |
|------|------|--------|------|
| 01 | [java.net.http.HttpClient 마이그레이션 (H-1 + H-2 + H-5 + M-8)](issues/01-http-client-migration.md) | 🚨 High × 4 + ⚠️ Medium | — |

> 본 PRD는 단일 이슈로 시작. 후속 분석에서 추가 이슈(매직 스트링, 가독성, 테스트 추가 등)가 필요한 경우 본 PRD 아래 `issues/02-...` 로 추가한다.

## 완료 정의 (Done)

- [ ] `HttpUrlConnService`가 내부적으로 `java.net.http.HttpClient` 사용
- [ ] `HttpsURLConnection.setDefault*` 호출 0건 (grep으로 확인)
- [ ] `try-with-resources` 패턴이 모든 I/O 자원에 적용
- [ ] `Result`가 `record`로 변환되어 진정한 불변성 확보
- [ ] `DOSSLSocketFactory` 의존성 제거 또는 thread-safe 전환
- [ ] `disableSslVerification`가 운영 빌드에서 제외되거나 opt-in 방식으로 전환
- [ ] `ClientRequest` 방어적 복사 적용
- [ ] 단위 테스트 추가 (HttpClient mock 기반)
- [ ] 영향 컨슈머(`now-inter`, `now-share`, `now-login`) 빌드 성공
- [ ] 분석 보고서(`aiworks/tech/now-cm-http-client-refactoring-analysis_20261007.md`)의 권장 1단계 작업 완료

## 비-목표 (Out of Scope)

- 매직 스트링 상수화, 주석 오타 정정 → 후속 이슈로 분리
- 다른 도메인 모듈의 HTTP 호출 패턴 변경 → 본 라이브러리 마이그레이션 후 별도 검토
- 비동기 API(`sendAsync`) 전면 도입 → 본 이슈는 동기 호출만 다룸
- HTTP/3 도입 → JDK 25에서 표준 지원 여부 확인 후 별도 결정
