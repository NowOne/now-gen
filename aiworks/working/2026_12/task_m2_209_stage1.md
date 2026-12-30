# #209 Stage 1 — 기준선과 쿠키 조회 회귀

- GitHub #209 · `m2` · `local/task209` · 기준 `9df99704d`.
- 새 `CmCookieServiceTest`에서 정확한 이름 일치·요청 순서, 이름 불일치, 쿠키 없음의 세 경우를 검증했다. #206의 `CmWebMvcRequest`와 운영 소스는 변경하지 않았다.

| 검증 | 종료 코드 | 근거 |
|---|---:|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain --dry-run` | 0 | `task209-stage1-dry.log`; 생성·서버 기동·배포·범위 밖 포맷 없음 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain` (소스 수정 전) | 0 | `task209-stage1-baseline.log`·`task209-baseline-xml/`: 조회 3건, 본문 크기 7건, 암호화 8건; 총 18건, 실패·오류·건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessApply -PspotlessIdeHook=<신규 테스트 파일 절대 경로> --offline --console=plain` | 0 | 파일 한 개 포맷; `git ls-files --eol` 결과 `i/lf w/crlf` |
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.service.impl.CmCookieServiceTest' --offline --console=plain` | 0 | 모듈 JUnit XML `TEST-com.nowone.web.mvc.cm.service.impl.CmCookieServiceTest.xml`: 3건, 실패·오류·건너뜀 0 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | 0 | 모듈 포맷 검사 성공 |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | 0 | `task209-stage1-graphify.log`; 그래프 생성, HTML 없음. 일부 SQL/Groovy 추출 경고 |

실제 브라우저·외부 소비자는 검증하지 않았다. `verification-planning` 및 `java-coding-standards`를 적용했다. Stage 실행 범위와 자동 승인 조건은 수행계획 v1 §4–5와 Batch 정책을 따른다.
