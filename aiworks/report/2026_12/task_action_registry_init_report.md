# 액션 레지스트리 초기 등록 정리

2026-12-12 · Light · LOW · 기준 `ebec4a904`

RestActionRegistry, HtmlActionRegistry, FileStreamActionRegistry는 생성자에 전달된 맵의 이름과 액션을 forEach로 순회해 register에 넘긴다. InterActionRegistry와 같은 방식으로 키별 재조회를 제거했다.

세 생성자에 두 이름을 등록하고 조회 결과가 전달한 인스턴스인지 직접 확인했다. null 맵과 빈 맵으로 생성한 뒤 미등록 이름을 조회하면 NOT_FOUND, 공백 이름 또는 null 액션을 등록하면 NULL_ERROR가 발생했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-action:test --rerun :now-cm:now-cm-webmvc:test --rerun :now-cm:now-cm-webmvc-upload:test --rerun :now-cm:now-cm-webmvc:spotlessCheck :now-cm:now-cm-webmvc-upload:spotlessCheck
```

액션 42건, WebMVC 80건, 업로드 19건과 두 변경 모듈의 포맷 검사가 통과했다.
