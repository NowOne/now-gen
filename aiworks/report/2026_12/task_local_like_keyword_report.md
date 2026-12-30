# 로컬 LIKE 검색 키워드 문자열 중복 변환 제거

2026-12-12 · Light · LOW · 기준 `db70b699b`

`SearchUtil.isWhere()`에서 변환한 키워드 문자열을 `matchesLike()`에 전달한다. 기존 와일드카드 판정과 다른 검색 연산자는 그대로 유지했다.

`convertsLikeKeywordOncePerComparison()`에서 한 행을 비교할 때 키워드의 `toString()` 호출 횟수가 2회에서 1회로 줄었다. `distinguishesNullFromTextInLikeSearch()`에서는 null과 문자열 "null"을 구분하고, 단독 `%`가 빈 문자열에는 일치하고 null 대상에는 일치하지 않음을 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck --console=plain
```

`SearchUtilTest` 9건을 포함한 데이터 모듈 테스트 122건과 Spotless 검사가 통과했다. 작업 요청에 따라 구현했으며 최종 병합 승인 대기 중이다.
