# bds-cm-cmm 프로젝트 소스 코드 리팩토링 및 효율화 요청 프롬프트 Guide

이 문서는 `bds-cm-cmm` 프로젝트의 소스 코드를 탐색하여 **리팩토링 대상, 코드 품질 개선, 성능 최적화 포인트**를 도출하기 위한 AI(Cursor, GitHub Copilot, Claude 등) 제시용 프롬프트 모음입니다.

---

## 1. 프로젝트 전반 Comprehensive 분석 프롬프트

> **사용 목적:** 프로젝트 전체의 코드 악취, 최신 Java/Spring 표준 준수 여부, 예외 처리 상태 등을 종합적으로 검토할 때 사용합니다.

```text
`bds-cm-cmm` 프로젝트의 소스 코드를 분석하여 리팩토링이 필요한 부분, 성능/구조적 비효율성, 수정이 필요한 위험 요소를 탐색하고 개선 방안을 제안해 주세요.

[탐색 및 분석 기준]
1. 코드 악취 및 가독성 (Code Smells & Readability)
   - 불필요하게 복잡하거나 거대한 클래스/메서드 (Long Method, Large Class)
   - 중복 코드 및 하드코딩된 상수/문자열
   - 명확하지 않은 변수/메서드 명명 규칙 및 주석 미비
2. 성능 및 비효율성 (Performance & Efficiency)
   - N+1 문제, 불필요한 반복문/객체 생성, 비효율적인 DB/JPA 쿼리
   - 스트림(Stream) API, 비동기, Caching 적용 가능 구간
   - 메모리 누수 위험 요소 (Resource leak, Stream/Connection 미반납 등)
3. Modern Java & Spring Best Practices (최신 표준 준수)
   - Spring Boot / Spring Data / Security 모듈 내 권장되지 않는 Deprecated 코드 사용 여부
   - 불변성(Immutability) 보장 (final, 생성자 주입 등)
4. 예외 처리 및 견고성 (Exception Handling & Reliability)
   - Standard/Custom Exception 구분의 모호함, 무분별한 catch (Exception e) 및 로그 누락/중복
   - Null Safety (Optional, @NonNull / @Nullable 사용 상태)

[출력 형식]
- [심각도/우선순위] (High / Medium / Low) 별 분류
- [대상 파일 및 위치] (패키지 / 클래스 / 메서드명)
- [현재 코드의 문제점] (이유와 영향)
- [개선 코드 (Refactored Code)] (Before & After 가시적 비교)
- [기대 효과] (가독성, 성능, 유지보수성 등)
```

---

## 2. 특정 패키지/모듈 Deep-Dive 분석 프롬프트

> **사용 목적:** 공통 유틸리티, 공통 서비스 등 특정 패키지나 모듈을 집중 점검하고자 할 때 사용합니다.

```text
`bds-cm-cmm` 프로젝트 내 `[점검할 패키지 경로, 예: com.bds.cm.cmm.util 또는 com.bds.cm.cmm.service]` 영역을 집중 분석해 주세요.

[요청 사항]
1. 해당 패키지 내 유틸리티/공통 서비스들이 단일 책임 원칙(SRP) 및 DRY(Don't Repeat Yourself) 원칙을 잘 준수하는지 점검해 주세요.
2. 성능 병목이 우려되거나 메모리 효율을 극대화할 수 있는 리팩토링 포인트를 3~5가지 선정해 주세요.
3. Thread-safety 문제나 동시성 이슈가 발생할 수 있는 구문이 있는지 확인해 주세요.
4. 수정 전 코드(Before)와 효율적으로 개선된 코드(After)를 세부 설명과 함께 제시해 주세요.
```

---

## 3. 긴급 점검용 Top 5 Quick Scan 프롬프트

> **사용 목적:** 짧은 시간 안에 보안 위험 요소나 치명적인 안티패턴 위주로 우선순위 높은 결함을 찾고 싶을 때 사용합니다.

```text
`bds-cm-cmm` 프로젝트 소스 전체를 빠르게 스캔하여 가장 시급하게 수정/개선해야 할 Top 5 핵심 항목을 리포트 형태로 작성해 주세요.

[점검 포인트]
- 보안 위협 (Hardcoded secret, SQL Injection, NullPointerException 위험 등)
- 메모리 / CPU 자원 효율성 및 Resource Leak
- 동시성(Concurrency) 이슈 및 Thread-safety 문제
- Deprecated API 및 안티패턴

각 항목별로 [1) 위치, 2) 문제 요인, 3) 권장 수정 코드(Before/After)]를 간결하게 제시해 주세요.
```

---

## 💡 활용 팁 (Best Practices)

- **IDE 연동 활용:** Cursor, IntelliJ GitHub Copilot 등의 도구에서 사용 시 프롬프트 맨 앞에 `@Codebase` 또는 `@bds-cm-cmm`을 첨부하면 프로젝트 전체 컨텍스트를 정확히 인지합니다.
- **Java 버전 명시:** 사용 중인 Java 버전(예: Java 17, Java 21)을 프롬프트 상단에 명시하면 더 최적화된 문법 스타일을 제안받을 수 있습니다.