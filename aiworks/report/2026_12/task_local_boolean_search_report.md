# 불리언 검색의 중복 문자열 비교 제거

2026-12-12 · Light · LOW · 기준 `4f015c265`

`SearchUtil.parseExplicitBoolean()`에서 같은 값인 `CmConst.TRUE`와 `"true"`를 연달아 비교하던 분기를 제거했다. 앞뒤 공백을 제거하고 `Locale.ROOT`로 소문자 변환한 뒤 `CmConst.TRUE`와 `CmConst.FALSE`로 분기한다.

변경 전후에 실제 불리언과 공백 및 대소문자가 섞인 문자열의 일치·불일치 검색 결과를 검증했다. null, 공백, Y/N, 숫자, 유사 문자가 포함된 잘못된 검색어는 두 연산 모두에서 일치하지 않는다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck --console=plain
```

`SearchUtilTest` 11건을 포함한 데이터 모듈 테스트 124건과 Spotless 검사가 통과했다. 요청에 따라 구현했으며 최종 병합 승인 대기 중이다.
