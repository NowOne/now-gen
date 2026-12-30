# 검색 목록의 원소 문자열 변환 중복 제거

2026-12-12 · Light · LOW · 기준 `71afa8b5e`

`SearchUtil.toStringList()`는 Java 목록과 JSON 배열에서 얻은 목록을 `stringifyElements()`에 전달한다. 이 메서드는 각 원소를 순서대로 `String.valueOf()`로 변환한다.

변경 전후에 `IN`과 `NOT_IN` 검색을 통해 두 입력 형식에서 null 원소와 논리값이 각각 문자열 "null"과 "true"로 일치하는지 확인했다. JSON 문서 전체가 null인 경우와 잘못된 JSON은 빈 후보 목록으로 처리된다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

데이터 모듈 테스트 110건과 포맷 검사가 통과했다.
