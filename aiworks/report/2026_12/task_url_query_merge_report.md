# URL 쿼리 문자열 병합 시 추가 임시 맵 생성 제거

2026-12-12 · Light · LOW · 기준 `2ba99d897`

`UrlUtil.addQueryString()`은 추가 쿼리를 별도 맵에 담아 복사하던 절차를 없애고 기존 URL의 파라미터 맵에 바로 반영한다. `queryStringToMap()`과 파싱 코드를 공유한다.

변경 전후에 중복 키가 처음 나온 위치에 마지막 값이 남는지, 인코딩된 키와 구분자가 올바르게 처리되는지 확인했다. 기존 쿼리가 없는 URL, 값 없는 키, 빈 항목, 물음표만 있는 추가 쿼리와 프래그먼트 위치도 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck --console=plain
```

`UrlUtilTest` 15건을 포함한 공통 모듈 테스트 145건과 Spotless 검사가 통과했다. 요청에 따라 구현했으며 최종 병합 승인 대기 중이다.
