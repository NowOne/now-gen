# #201 PBKDF2 후속 Stage 1 — 알고리즘 조회 정합성

- `m2` · `local/task201` · Interactive Stage 1.
- 기존 `PBKDF2PasswordEncoder.getAlgorithm()`을 재정의해 생성자가 검증한 PBKDF2 이름을 반환한다. 기존 키 유도 코드는 동일한 필드를 사용하며 변경하지 않았다. 관리자 서버의 SHA-512 + salt 기본 저장 정책과 기존 저장 형식도 그대로다.
- 기존 `PasswordEncoderTest.java`에 기본 PBKDF2-HMAC-SHA512와 지정 PBKDF2-HMAC-SHA256의 조회값 회귀 2개를 추가했다. 새 Java 파일을 만들지 않았다.

| 검증 | 종료 | 결과 |
|---|---:|---|
| `.\gradlew.bat :now-cm:now-cm-passwd:build :now-cm:now-cm-passwd:javadoc --dry-run --offline --console=plain` | 0 | 생성기와 다른 모듈 테스트 없음 |
| `.\gradlew.bat :now-cm:now-cm-passwd:test --tests com.nowone.cm.passwd.PasswordEncoderTest :now-cm:now-cm-passwd:spotlessJavaCheck --rerun-tasks --offline --console=plain` (최초) | 1 | 테스트 39개 성공, 수정 구간 줄바꿈 포맷 검사 실패 |
| 같은 명령 (두 파일을 Palantir 결과로 정규화한 뒤 재실행) | 0 | 테스트 39개 실행, 실패·오류·스킵 0; 포맷 검사 통과 |

JUnit XML은 `now-cm/now-cm-passwd/build/test-results/test/TEST-com.nowone.cm.passwd.PasswordEncoderTest.xml`이다. 로그는 OpenCode 임시 폴더의 `task201-pbkdf2-contract-dryrun.log`, `task201-pbkdf2-contract-stage1.log`, `task201-pbkdf2-contract-stage1-fixed.log`다. Javadoc 추가와 생성 검증은 Stage 2, Graphify 갱신은 최종 소스 상태의 Stage 3에 실시한다.
