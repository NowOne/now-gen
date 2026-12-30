# #209 Stage 2 — 쿠키 쓰기 기본값 상속

- GitHub #209 · `m2` · `local/task209` · 직전 Stage `253d36d14`.
- 운영 diff는 `CmCookieService.addCookies`의 네 위임문이다. 생략한 `HttpOnly`와 `Secure`만 설정값을 따르고 명시한 값은 보존한다. 쿠키 생성·삭제 로직과 `SameSite`·경로·도메인·만료 계약을 바꾸지 않았다.
- 기존 조회 3건을 유지하고, 모의 Servlet 응답으로 쓰기 12건을 추가했다. Servlet에 넘긴 쿠키의 속성과 테스트 전용 Spring `ResponseCookie` 변환으로 생성한 헤더를 각각 검사했다. 실제 컨테이너 직렬화, 브라우저 저장·전송은 검증하지 않았다.

| 명령 | 종료 코드 | 근거 |
|---|---:|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessApply "-PspotlessIdeHook=$main,$test" --offline --console=plain` (두 변경 Java 절대 경로) | 0 | `task209-stage2-spotless-apply.log` |
| `git ls-files --eol -- <변경 Java 두 파일>` | 0 | `task209-stage2-eol.log`: 두 파일 `i/lf w/crlf` |
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.service.impl.CmCookieServiceTest' --offline --console=plain` | 0 | `task209-stage2-test.log`; JUnit XML 15건, 실패·오류·건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | 0 | `task209-stage2-spotless-check.log` |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | 0 | `task209-stage2-graphify.log`; 그래프 갱신, HTML 없음, 일부 SQL/Groovy 추출 경고 |

`java-coding-standards` 및 Palantir 포맷을 적용했다. `git diff --check`와 허용 파일을 대조했다. Stage 3에서 기준선 18건을 포함한 누적 모듈 검증을 실시한다.
