# GraphQL 검색 조건 유무 확인 시 임시 맵 생성 제거

2026-12-12 · Light · LOW · 기준 `3db175936`

`AbstractBaseQueryGqlController.isDefaultEmpty()`에서 파라미터 맵을 생성하던 부분을 `hasParamKey()`로 변경했다. null 항목과 null 키를 건너뛰고, null이 아닌 키를 처음 발견하면 즉시 반환한다.

변경 전 `appliesDefaultPageWhenNoParameterHasAKey()`와 `preservesParameterWithNullValueWithoutBuildingMap()`에서 `getParamMap()` 호출을 감지했다. 변경 후 두 테스트 모두 통과했다. 키가 없는 항목만 있으면 기본 첫 페이지를 적용하고, 키가 있으면 값이 null이어도 명시한 검색으로 유지한다. 빈 문자열 키는 GraphQL의 목록, 페이지 목록, 건수 조회에 그대로 전달되는지 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-graphql-controller:test --rerun :now-cm:now-cm-graphql-controller:spotlessCheck --console=plain
```

`AbstractBaseQueryGqlControllerTest` 13건을 포함한 GraphQL 컨트롤러 테스트 47건과 Spotless 검사가 통과했다.
