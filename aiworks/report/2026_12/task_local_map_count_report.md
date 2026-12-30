# 조건 없는 로컬 맵 건수 조회의 전체 복사 제거

2026-12-12 · Light · LOW · 기준 `729f8b5b9`

`DefaultMapDataAdapter.count(SearchParam)`는 검색 컬럼이 비어 있으면 `countAll()`을 호출해 내부 맵의 크기를 반환한다. 검색 컬럼이 있거나 인자가 null이면 기존 상위 구현을 호출한다.

회귀 테스트는 정렬과 페이지 범위만 지정해 저장된 14건을 세고, 저장소를 비운 뒤 다시 세어 0건을 확인한다. 기존 구현에서는 `listAll()` 호출을 감지해 테스트가 실패했다. 변경 후 두 조회에서 호출 횟수는 0회였다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

조건부 검색 건수 검사를 포함해 모듈 테스트 100건과 포맷 검사가 통과했다.
