# #201 1차 Stage 3 — 인코더 입력·비교·설정 계약

- `m2` · `local/task201` · Batch Stage 3 · PW-02, PW-04~PW-06, PW-08
- 일반 인코더는 `CharBuffer`의 논리 범위만 읽고 위치·한계·마크를 보존한다. 쓰기 가능한 버퍼에서 논리 범위만 소거한다. PBKDF2는 원본의 내용과 커서를 보존하고, 두 경로 모두 소유한 임시 데이터를 정리한다.
- HEX 저장 표현만 대소문자를 무시한다. Base64 계열과 `NONE`의 원문은 정확히 비교한다. PBKDF2는 저장 표현을 검사한 후 `MessageDigest.isEqual`로 비교한다.
- 지원하지 않는 명시적 설정은 초기화 시 거부하고, 필요 입력이 없거나 저장 표현이 잘못되면 검증에서 거부한다. 암호 백엔드 오류는 전달한다. 비밀번호 저장 기본값·공개 메서드 시그니처·정상 해시 기준값은 유지했다.
- 입력 소유권, salt, 실패·예외, 팩토리 선택 계약을 한국어로 문서화했다.

## 검증

- `.\gradlew.bat :now-cm:now-cm-passwd:build --rerun-tasks --offline --console=plain` → 종료 0(34초). 포맷 검사 통과. `now-cm/now-cm-passwd/build/test-results/test/TEST-com.nowone.cm.passwd.PasswordEncoderTest.xml` 기준 37개 실행, 실패·오류·스킵 0. 원본 로그: `task201-stage3.log`.
- 합성 값으로 다섯 종류의 버퍼와 범위·커서·마크 보존, 정상·오답, 출력 표현, 잘못된 설정·저장값, 백엔드 오류 전파를 확인했다.
- `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` → 종료 0. Worktree에 `graph.json`·`GRAPH_REPORT.md` 갱신(42,087 노드), HTML 미생성. SQL 파서 미설치 및 일부 빌드 파일 구문 추출 경고가 있어 그래프는 보조 자료로만 사용했다. 원본 로그: `task201-graphify.log`.
- 검증 범위는 바뀐 모듈의 빌드·계약이다. 운영 로그인, 외부 소비 환경의 사용자 정의 인코더, 저장 해시 분포는 확인하지 않았다. 운영 DB·생성기를 실행하지 않았다.
