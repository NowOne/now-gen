# 숫자 검색 키워드의 불필요한 문자열 변환 제거

2026-12-12 · Light · LOW · 기준 `98ea1273e`

`SearchUtil.parseNumber()`가 숫자 키워드를 일괄 문자열로 변환하던 부분을 기존 `toBigDecimal()` 호출로 바꿨다. `BigDecimal`은 그대로 사용하고 `BigInteger`와 정수 기본형의 래퍼는 직접 변환한다. 부동소수점과 기타 숫자의 변환 방식은 유지했다.

`comparesDecimalKeywordWithoutStringConversion`에서 동일한 소수 비교에 대한 키워드의 `toString()` 호출이 변경 전 1회에서 변경 후 0회로 줄었다. `preservesNumericKeywordPrecisionAndNullDefault`로 변경 전후에 long 상한 근처와 범위 밖의 정수, 미세한 소수 차이, float 비교와 null 키워드의 0 처리가 유지됨을 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck --console=plain
```

`SearchUtilTest` 13건을 포함한 `now-cm-data` 테스트 126건과 Spotless 검사가 통과했다. 요청에 따라 구현했으며 최종 병합 승인 대기 중이다.
