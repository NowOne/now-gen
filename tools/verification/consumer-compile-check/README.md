# 외부 소비자의 컴파일과 모듈 조합 검사

`now-cm-data-jpa`가 공개 시그니처로 노출하는 Spring Data·Jakarta Persistence 타입이
**소비자의 컴파일 클래스패스**에 포함되는지 검증하는 최소 소비 프로젝트다.

- 의존은 `com.nowone:now-cm-data-jpa:1.0.0-SNAPSHOT` **하나만** 선언한다.
  `spring-data-jpa`나 `jakarta.persistence-api`를 직접 선언하지 않는다.
  직접 선언하면 계약 검증이 무의미해지기 때문이다.
- 저장소 본 빌드(`settings.gradle`)에는 포함되지 않는다.

## 격리된 저장소에서 조합 검증

`docs/now-gen/architecture.md`의 별도 소비 프로젝트 검증 명령을 사용한다. `-PplatformRepository`를 지정하면 `com.nowone`은 그 저장소에서만 해석한다. `verifyComponents`는 BOM으로 버전을 선택한 JPA 소비 예제를 컴파일하고 BOM의 모든 컴포넌트를 API·실행 클래스패스에 각각 단독으로 불러온다. 이 중 7개 구성에는 필수·금지 의존 규칙도 적용한다. 클라이언트의 공개 타입과 실행 구현, HTTP·REST의 서비스 분리, 권한·콘텐츠·파일의 업무 경계를 비교한다.

## 기존 단일 JPA 컴파일 검증

```bash
# 1) 라이브러리를 로컬 저장소에 게시한다(원격 게시 없음).
./gradlew :now-cm-cmm:publishToMavenLocal \
  :now-cm-data-jpa:publishToMavenLocal \
  :now-cm-data:publishToMavenLocal \
  :now-cm-repository:publishToMavenLocal

# 2) 최소 소비 프로젝트에서 컴파일한다.
./gradlew -p tools/verification/consumer-compile-check compileJava --offline
```

## 판정

| 결과 | 의미 |
| --- | --- |
| 종료 코드 0 | 공개 타입이 소비자 컴파일 클래스패스에 노출된다(계약 성립) |
| 컴파일 실패 | 공개 타입이 노출되지 않는다. 실패 로그의 미해결 심볼이 어떤 의존인지 확인한다 |

런타임 클래스패스는 `compileOnlyApi` 스코프 특성상 해당 타입을 포함하지 않는다.
실행 시에는 소비자와 실행 환경이 직접 제공해야 한다(저장소 전 소비자가 직접 선언하고,
실행 환경은 Spring Boot 스타터가 제공한다).

## 관련 문서

- `aiworks/plans/2026_12/task_m100_173.md` — 수행계획서
- `aiworks/report/2026_12/task_m100_173_report.md` — 최종 결과보고서
- `docs/now-gen/persistence.md` · 모듈 의존 계약
