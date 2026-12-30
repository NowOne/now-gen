# Eclipse의 DomainArchitectureTest 패키지 오류

2026-12-16 · Light · LOW · local/devel

- Eclipse가 링크한 소스 루트 `gradle/quality` 바로 아래에 `package quality`가 선언된 파일이 있어 기본 패키지와 충돌했다. 파일을 `gradle/quality/quality/DomainArchitectureTest.java`로 옮겼으며 내용과 테스트 ID는 동일하다.
- `now-cm/.project`와 `.classpath`를 적용한 경로 검사는 이동 전 불일치, 이동 후 일치했다. `:now-cm:compileQualityRulesJava --rerun :now-cm:qualityArchitecture -Pdomain=all`에서 10건이 통과했다. 품질 도구 도메인 테스트 10건도 통과했다. 로그는 `aiworks/quiality/2026-12-16/eclipse-quality/recompile.log`에 있다.
- 사용자 오류 제보에 따라 작업 트리에서 수정했다. Eclipse 화면 재검증은 하지 않았다. 별도 애너테이션 처리기 설정과 운영 소스는 건드리지 않았고 테스트 파일 위치만 변경해 그래프 갱신을 생략했다.
