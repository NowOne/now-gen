# #201 PBKDF2 후속 Stage 3 — 최종 검증

- `m2` · `local/task201` · Interactive Stage 3.
- 최종 Java 변경은 기존 `PBKDF2PasswordEncoder.java`와 `PasswordEncoderTest.java` 두 파일뿐이다. 기본 관리자 서버의 SHA-512 + salt 설정, 저장·로그인 호출자, DBML, 기존 저장 및 해시 계산 결과를 바꾸지 않았다. 새 Java 파일도 추가하지 않았다.
- `.\gradlew.bat :now-cm:now-cm-passwd:build :now-cm:now-cm-passwd:javadoc --rerun-tasks --offline --console=plain` → 종료 0(3분 42초), 대상 빌드·포맷 검사·Javadoc 성공. `PasswordEncoderTest.xml`에 기존 37개와 신규 2개가 실행됐고 실패·오류·스킵은 0이다.
- `now-cm/now-cm-passwd/build/docs/javadoc/com/nowone/cm/passwd/impl/PBKDF2PasswordEncoder.html` 생성과 버퍼 계약 문구 확인. 대상 클래스 Javadoc 경고는 0이고, 미수정 파일의 문서 경고 56건은 범위 밖이다. 실행 로그는 `task201-pbkdf2-contract-stage3.log`다.
- `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` → 종료 0. Worktree의 `graph.json`과 `GRAPH_REPORT.md`를 갱신했다(42,142 노드). HTML은 생성하지 않았다. SQL 파서 미설치와 일부 파일 구문 추출 경고는 참고용 그래프의 한계다. 실행 로그는 `task201-pbkdf2-contract-graphify.log`다.
- `git diff --check 2f7a327d3 HEAD --` 및 대상 Java 범위 대조 통과. 관리자 서버·로그인·공통 호출자·Gradle·DBML diff 없음.
- 전체 저장소 빌드, 운영 DB·로그인, KDF 신규 저장·이관, push·이슈 종료는 수행하지 않았다.
