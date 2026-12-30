# 로컬 검색 조건 판정 공통화

2026-12-12 · Light · LOW · 기준 `e4b9758a2`

`AbstractLocalDataAdapter`의 목록 조회와 건수 조회에서 같은 필터를 사용하도록 `matchingRows()`를 추출했다. 조건 목록과 AND·OR 설정을 행 순회 전에 읽고 기존 `searchWhere()`로 판정한다. 조건이 없을 때는 기존대로 필터를 건너뛰고, 건수 조회는 정렬이나 페이지 제한을 적용하지 않는다.

변경 전후에 페이지 크기를 1로 제한한 상태에서 AND 일치 1건과 OR 일치 3건이 각각 페이지 전체 건수와 별도 건수 조회에 반영되는지 검증했다. 조건 없이 OR만 지정한 경우에도 전체 행과 건수를 반환했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck --console=plain
```

`AbstractLocalDataAdapterTest` 6건을 포함한 `now-cm-data` 테스트 114건과 Spotless 검사가 통과했다.
