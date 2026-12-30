# #206 Stage 3 완료 — MVC 이름별 쿠키 조회

- `m2` · `local/task206` · 수행·구현계획서 v3에 따른 Stage 3. 단일 쿠키 조회와 동일한 대소문자 구분 비교를 `CmWebMvcRequest.getCookieValues`에 적용했다. 일치 값의 입력 순서와 결과 목록의 변경 가능성을 유지했다.
- 독립 테스트의 컴파일·런타임 클래스패스에 Servlet API가 없음을 확인했다(오프라인 Gradle 의존성 조회 종료 0, `task206-stage3-classpath.log`). 운영 선언의 좌표·버전을 그대로 테스트 스코프에 추가했다.

```powershell
./gradlew.bat --offline --console=plain :now-cm:now-cm-webmvc:test --tests com.nowone.web.mvc.cm.http.CmWebMvcRequestTest :now-cm:now-cm-webmvc:spotlessJavaCheck
```

- 최초 종료 1: 테스트는 통과했으나 Spotless가 줄바꿈 혼용을 보고했다(`task206-stage3-test-spotless.log`). 기존 승인에 따라 승인 대상 파일의 줄바꿈만 정규화했다(`task206-stage3-eol.log`).
- 동일 명령 재실행 종료 0 (`BUILD SUCCESSFUL in 5s`, `task206-stage3-eol-test-spotless.log`). Spotless 통과, Gradle은 이전 `test` 결과를 재사용했다. `now-cm/now-cm-webmvc/build/test-results/test/TEST-com.nowone.web.mvc.cm.http.CmWebMvcRequestTest.xml`: 이름 비교·복수 값 순서·부재·목록 변경 가능성 검증 3건, 실패·오류·건너뜀 0.
- 로그는 OpenCode 임시 디렉터리 기준이다. 실제 서버와 공유 데이터는 사용하지 않았다.
