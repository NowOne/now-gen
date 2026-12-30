# 검색 조건 변환 시 임시 파라미터 맵 생성 제거

2026-12-12 · Light · LOW · 기준 `86d826610`

`SearchInput.Param.toSearchParam()`은 입력 항목을 `SearchParam.Builder.putParam()`에 직접 전달한다. `getParamMap()`과 항목 순회 규칙을 공유하고, 완성된 검색 조건이 빌더와 독립적인 맵을 갖도록 최종 복사는 유지했다.

`SearchInputTest.convertsParametersWithoutBuildingIntermediateMap()`은 변경 전 `getParamMap()` 호출을 감지해 실패했다. 변경 후 해당 호출 없이 마지막 중복 키의 값이 적용되고, null 항목과 null 키는 제외되며 null 값은 빈 문자열이 됨을 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-graphql-controller:test --rerun :now-cm:now-cm-restclient-service:test --rerun :now-cm:now-cm-data:spotlessCheck --console=plain
```

`now-cm-data` 115건, `now-cm-graphql-controller` 44건, `now-cm-restclient-service` 18건 모두 통과했다. 변경 모듈의 Spotless 검사도 통과했다.
