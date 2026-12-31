---
name: java-coding-standards
description: now-msa의 Java 소스와 테스트를 작성하거나 검토할 때 타입, 주입 이름, 주석, 포맷 및 Spring Boot 4 기준을 적용한다.
metadata:
  origin: ECC
---

# now-msa Java 코딩 규칙

- Java 코드와 테스트의 import·의존성·테스트 범위는 [Spring Boot 4 선택 기준](../../../docs/now-gen/architecture.md)을 따른다.
- 변수 타입을 명시한다. 지역 변수와 람다 매개변수에 `var`를 쓰지 않는다.
- 의존성은 생성자로 주입한다. 매개변수와 필드 이름은 주입 타입의 첫 글자만 소문자로 바꾼다. 예를 들어 `MemberRepository`는 두 곳 모두 `memberRepository`다.
- 영속성 코드를 작성·리뷰할 때 JPQL과 네이티브 SQL은 [쿼리 작성 위치와 다중 DB 지원 기준](../../../docs/now-gen/persistence.md)을 따른다.
- 모든 인터페이스 메서드에 호출자가 알아야 할 동작을 주석으로 설명한다. 구현에서는 코드만으로 알기 어려운 분기 이유와 제약을 설명한다.
- 새로 작성하는 모든 Java 테스트 메서드에는 첫 번째 애너테이션 바로 위에 Javadoc(`/** ... */`)을 작성한다. 검증할 업무 조건, 입력을 선택한 이유, 기대 결과를 명시한다.
- 도메인 오류는 업무별 런타임 예외로 표현하고, 기술 예외를 변환할 때는 원인과 실패 맥락을 보존한다. Spring 설정은 `@ConfigurationProperties`로 묶는다.
- 소스와 테스트 포맷은 프로젝트 Spotless의 `palantirJavaFormat`을 따른다.
