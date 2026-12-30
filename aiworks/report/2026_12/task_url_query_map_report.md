# URL 쿼리 갱신 시 임시 맵 재복사 제거

2026-12-12 · Light · LOW · 기준 `35b628890`

`UrlUtil.getUrl()`의 오버로드 세 개와 `addQueryString()`은 `queryStringToMap()`이 호출마다 생성하는 삽입 순서 맵을 직접 갱신한다. 네 경로에서 기존 쿼리를 담은 맵의 복사 생성을 제거했다.

변경 전후에 단일 키 추가 시 기존 키가 있으면 인코딩까지 포함한 URL 원문이 반환되는지 확인했다. 맵·가변 인자·쿼리 문자열 병합에서는 기존 키의 위치에서 값이 교체되고 새 키와 프래그먼트가 순서대로 이어지는지 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck
```

공통 모듈 테스트 116건과 포맷 검사가 통과했다.
