# #209 Stage 3 — 작업 브랜치 누적 검증

- GitHub #209 · `m2` · `local/task209` · 검증 소스 `3fd0d7e38` · 최초 기준 `9df99704d`.
- 운영 파일의 누적 변경은 `CmCookieService.addCookies` 위임문 4곳이다. `CmWebMvcRequest` 및 기존 #206 테스트는 무변경이다. 승인된 목록과 변경 경로를 대조하고 `git diff --check`와 Java 줄바꿈을 확인했다.
- Java 호출부 검색에서 클래스 밖의 `addCookies` 호출은 찾지 못했다. WebMVC Boot 설정은 서비스 생성 시 속성값을 넘긴다. 로그인 화면의 `remember.me.js`는 자신이 발급한 `__remb_me_*` 쿠키를 읽고, 이 서비스가 발급하지 않는다. 실제 브라우저, 운영 환경, 라이브러리 외부 소비자는 검증하지 않았다.

| 검증 | 종료 코드 | 증거 |
|---|---:|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain --dry-run` | 0 | `task209-stage3-dry.log`, 생성·서버 기동·배포·범위 밖 포맷 없음 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain` | 0 | `task209-stage3-build.log`, 모듈 JUnit XML 33건: 기준선 18건과 서비스 조회 3건·쓰기 12건, 실패·오류·건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | 0 | `task209-stage3-spotless.log`, 앞선 검증과 동일한 입력으로 `UP-TO-DATE` |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | 0 (재사용) | `task209-stage2-graphify.log`, 같은 소스의 성공 근거 재사용. 그래프 JSON 존재, HTML 없음. 일부 SQL/Groovy 추출 경고 |

최종 결과 승인과 통합·push·Issue 종료는 이 Stage의 범위 밖이다.
