# now-inter 도메인 간 연동

[저장소 작업 규칙](../../AGENTS.md)을 따른다. 하위 프로젝트는 [Gradle 설정](../../settings.gradle)에서 확인한다. [모듈 안내](../../docs/now-gen/ref/now-inter.md)에서 호출자 → 계약 → 기본 구현 순으로 읽는다. 로그인은 [LoginInterService](common/src/main/java/com/nowone/common/inter/LoginInterService.java)부터 확인한다.

## 변경 시 지킬 경계

- 계약 모듈에 인터페이스를 두고 `-impl`에서 계약을 참조한다. 역방향·순환 의존을 만들지 않는다.
- 추상 클래스에는 `Abstract`, 기본 구현에는 `Default` 접두어를 쓴다.
- 도메인 업무 규칙과 영속성 로직, JPA 엔티티를 이 계층에 두지 않는다.
- MVC 모듈에 직접 의존하거나 다른 도메인의 `Service`·`Repository`를 직접 import하지 않는다. [설계 결정 D-001](../../docs/now-gen/requirements/inter.md)을 따른다.
