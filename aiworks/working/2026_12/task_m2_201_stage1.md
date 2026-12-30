# #201 1차 Stage 1 — SLF4J 런타임 복구

- `m2` · `local/task201` · Batch Stage 1 · PW-03
- `now-cm-passwd`의 SLF4J API를 소비 런타임에 전이되는 `implementation`으로 변경했다. 버전, 로깅 구현체, 루트 설정은 바꾸지 않았다.

| 검증 | 종료 코드 | 결과 |
|---|---:|---|
| 수정 전 `.\gradlew.bat :now-cm:now-cm-passwd:build --rerun-tasks --offline --console=plain` | 1 | 기존 2건 실패, `LoggerFactory` 누락 및 후속 초기화 오류 |
| 수정 후 `.\gradlew.bat :now-cm:now-cm-passwd:build :now-cm:now-cm-passwd:dependencyInsight --dependency slf4j-api --configuration runtimeClasspath --rerun-tasks --offline --console=plain` | 0 | 2건 실행, 실패·스킵 0; 런타임에 `slf4j-api:2.0.18` 확인 |
| `jshell --class-path $cp --feedback concise -` | 0 | 대상·공통·암호 main 클래스와 SLF4J API JAR만 포함. NOP 경고는 예상대로이며 `MINIMAL_CONSUMER=true` |

JUnit 증거: `now-cm/now-cm-passwd/build/test-results/test/TEST-com.nowone.cm.passwd.PasswordEncoderTest.xml`. 원본 로그는 OpenCode 임시 디렉터리의 `task201-baseline.log`, `task201-stage1.log`, `task201-consumer.log`다. Java는 미변경이며 Graphify 갱신은 Java 변경을 포함한 최종 검증에 수행한다.
