# #208 Stage 3 — 기존 본문 처리 계약 회귀

- GitHub #208 · `m2` · `local/task208` · Batch. 승인 범위 v2의 본문 처리만 확인했다. 세션 필터·서버 등록·운영 설정은 변경하지 않았다.
- 폼 파라미터 조회, multipart `getParts()` 위임, 기존 암호화 요청 래퍼 및 캐시 본문 보존을 테스트했다. 기존 선언 길이 검사와 원시 본문 바이트 상한을 함께 유지한다.

| 검증 | 종료·근거 |
|---|---|
| `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmPayloadSizeLimitFilterTest' --offline --console=plain` | `0`, 신규 본문 모듈 테스트 24건, 실패·오류·건너뜀 각 `0` |
| `.\gradlew.bat :now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | 변경 테스트 파일 1개를 사전 포맷한 후 `0`; Java 작업 파일의 CRLF 일관성 확인 |
| `.\gradlew.bat :now-cm:now-cm-webmvc:build --offline --console=plain` | `0`, 전체 모듈 35건(본문 24건·기존 11건), 실패·오류·건너뜀 각 `0`. 로그 `task208-stage3-build.log` 및 모듈 JUnit XML. |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | `0`, 그래프 갱신, HTML 미생성. 기존 SQL·Groovy 추출 경고는 남음. 로그 `task208-stage3-graphify.log`. |

## 운영 계층의 책임 및 한계

프록시의 전송 입장 상한, 컨테이너의 폼 및 multipart 파싱 상한, 기존 암호화 래퍼의 본문 캐시 상한, MVC 필터의 선언 길이·동기 원시 본문 읽기 상한은 별개다. 기존 적용 메서드와 필터 순서는 바꾸지 않았다. `max-swallow-size`는 요청 입장 상한이 아니다. 읽지 않은 본문, 운영 스트리밍·업로드·프록시 설정, 응답 커밋 이후의 실패 상태, 운영 메모리 개선 효과는 검증하지 않았다.
