# [component] 업무 컴포넌트

Java 25와 now-msa 루트 빌드를 사용한다. DBML 이름과 Java 패키지에는 `[projectName]`을 사용한다.

1. 임시 출력 폴더의 `components/[component]`에서 계약, 업무 규칙, JPA 저장소, GraphQL, 스타터를 검토한다.
2. 신규 업무라면 컴포넌트 폴더를 옮기고 임시 출력의 `gradle/modules.json`에 있는 다섯 항목을 플랫폼 등록부에 병합한다. 기존 등록부와 업무 코드는 덮어쓰지 않는다.
3. DBML의 기본값, 인덱스와 외래 키를 검증하고 업무별 테스트를 추가한다.
4. 소스까지 생성한 새 업무는 먼저 그 업무에만 포맷을 적용하고 전체 역할의 빌드를 확인한다.

```sh
./gradlew :now-[projectName]-api:spotlessApply :now-[projectName]-application:spotlessApply \
  :now-[projectName]-persistence-jpa:spotlessApply :now-[projectName]-graphql:spotlessApply
./gradlew checkComponents :now-[projectName]-api:build :now-[projectName]-application:build \
  :now-[projectName]-persistence-jpa:build :now-[projectName]-graphql:build :now-[projectName]-starter:build
```

실행 앱에서 기본 구현을 선택할 때는 `runtimeOnly project(':now-[projectName]-starter')`를 사용한다. 원격 어댑터는 선택한 경우에만 `adapters/integration/[component]`에 출력하며 별도 조립이 필요하다. 화면용 호환 산출물은 `ui/runtime`에 따로 생성한다. 관리자 화면 등록부와 실행 앱은 자동으로 변경하지 않는다.
