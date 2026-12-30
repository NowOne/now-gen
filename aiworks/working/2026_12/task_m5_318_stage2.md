# #318 선택 빌드와 기본 빌드 검증

JDK 25.0.1과 Gradle Wrapper 9.1.0을 사용했다. Node와 pnpm을 PATH에서 제외하고 실행한 기본 bootJar가 통과했다. UI 도구 검사 태스크는 Node를 찾지 못하면 .nvmrc와 package.json을 확인하라는 메시지를 내고 종료 코드 1을 반환했다.

이전 Vite 빌드 산출물이 있는 상태에서 기본 JAR를 다시 만든 뒤 WebUI 라이브러리 안에 Vite 자산이나 표본 Thymeleaf 조각이 없는 것을 확인했다. 선택 UI JAR에는 매니페스트에서 찾은 JS·CSS와 생성한 Thymeleaf 조각이 들어갔다. 기존 Closure의 네 JS 자산은 두 JAR에서 SHA-256이 일치했다.

같은 작업 트리, JDK·Gradle 및 따뜻한 캐시에서 processResources와 bootJar를 명시적으로 다시 실행했다. 기본은 20.140초, 선택 UI는 23.945초였다. 기존 Closure JS 합계는 694,439바이트, WebJar 기본 CSS 디렉터리는 13,235바이트였다. 추가 Vite JS는 5,652바이트, CSS는 969바이트였다. 로그와 측정은 작업 트리의 build/task318-browser 아래에 있다.
