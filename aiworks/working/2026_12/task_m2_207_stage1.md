# #207 Stage 1 — 정상 REST 요청 호환성 기준

- `m2` · `local/task207` · Batch. 승인 근거: 수행계획 v1 §4–5 및 테스트 전용 의존성 보완·Stage 재개 승인(v2).
- 범위: `now-cm-webmvc`의 테스트 클래스와 테스트 전용 Gradle 의존성. 운영 소스·런타임 의존성·의존성 버전은 변경하지 않았다.

## 검증한 계약

임시 키와 저장소의 Bouncy Castle 암호 구현을 사용하고 Servlet 요청만 대역으로 구성했다. 선택값이 없는 기존 ARIA-GCM 요청과 AES-GCM을 명시한 요청에서 원래 파라미터가 모두 복원되고, 응답에서 사용할 요청 키 번들의 모드가 유지됨을 확인했다. 외부 서비스와 운영 키는 사용하지 않았다.

저장소의 `ClientHttpApi`가 `MsgEncrypt` 결과를 HTTP 파라미터로 넘기는 소스 경로는 확인했다. 실제 클라이언트 연결 및 외부 소비자 호환성은 미검증이다.

## 검증 결과

| 실행 명령(`.\gradlew.bat` 기준) | 종료·근거 |
|---|---|
| `:now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest' --offline --console=plain --dry-run` | `0`, 생성·게시·서버 기동 태스크 없음 |
| `:now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest' --offline --console=plain` | `0`, 테스트 2건·실패/오류/건너뜀 각 0건. 대상 모듈 `build/test-results/test/TEST-com.nowone.web.mvc.cm.http.service.abst.AbstractHttpDataCryptoServiceTest.xml` 확인 |
| `:now-cm:now-cm-webmvc:spotlessCheck --offline --console=plain` | `0` |
| `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` | `0`, 그래프·보고서 갱신, HTML 없음. 일부 SQL 파서·Groovy 추출 경고가 있어 Graphify 결과는 탐색 보조로만 사용한다. 로그: `task207-stage1-graphify.log`. |
