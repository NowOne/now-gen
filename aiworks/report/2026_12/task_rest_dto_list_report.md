# REST 응답 목록의 DTO 변환 공통화

2026-12-12 · Light · LOW · 기준 `3c1c5e826`

`AbstractCmRestClient`의 일반 목록과 페이징 목록에서 각 항목을 `inputToDTO()`로 변환하는 코드를 `toDTOList()`로 추출했다. 기존 `Collectors.toList()`와 응답별 요청 처리를 유지했다.

변경 전후에 `convertsPlainAndPagedListsInResponseOrder()`로 두 응답의 항목이 변환되고 순서와 중복이 보존되는지 검증했다. 페이지 번호, 페이지 크기, 전체 건수도 응답값과 일치했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-restclient-service:test --rerun :now-cm:now-cm-restclient-service:spotlessCheck --console=plain
```

`now-cm-restclient-service` 테스트 18건과 Spotless 검사가 통과했다.
