# #201 1차 Stage 2 — 기존 비밀번호 계약 회귀 확보

- `m2` · `local/task201` · Batch Stage 2 · PW-07
- `PasswordEncoderTest.java`만 바꿨다. 출력 위주의 시험을 제거하고, 합성 입력의 고정 PBKDF2·SHA-512 결과, 오답 거부, 단일 기본 인코더 선택, 팩토리 입력 맵 방어 복사, 복수 등록의 미등록 키 거부를 6개 테스트로 고정했다.
- 개발 중 포맷·줄바꿈 검사에서 먼저 실패한 후 대상 파일만 교정했다. 대상 테스트 실행에서는 실패가 없었다. 정착 상태의 아래 모듈 검증으로 재확인했다.

`.\gradlew.bat :now-cm:now-cm-passwd:build --rerun-tasks --offline --console=plain` → **종료 0**, 17초, 포맷 검사 성공. JUnit XML `now-cm/now-cm-passwd/build/test-results/test/TEST-com.nowone.cm.passwd.PasswordEncoderTest.xml`: 6개 실행, 실패·오류·스킵 0. 원본 로그 `task201-stage2.log`. 생성기·운영 DB·외부 인증은 실행하지 않았다.

Graphify는 Java 변경을 포함한 최종 검증에서 Worktree에만 갱신한다.
