# DTO 유효성 및 불리언 반환 분기 단순화

2026-12-12 · Light · LOW · 기준 `6d2dc1251`

`GeneralDTO.isValid()`는 null 여부와 `trim()` 후 문자열이 비어 있는지를 검사해 결과를 직접 반환한다. `isBoolValue()`는 null을 먼저 확인하고 `trim()`으로 앞뒤 공백을 제거한 뒤 `YnNType.Y.isEqual()`로 대소문자를 구분하지 않고 비교한다.

`validatesTextUsingTrimRules()`에서 기존 문자열 판정 기준을 확인했다. `recognizesBooleanValuesAfterTrimming()`은 수정 전 공백이 붙은 `" Y "`를 그대로 비교해 실패했다. 수정 후 Y와 true에 공백, 탭, 줄바꿈, 대소문자를 조합한 6건이 통과했다. `rejectsNegativeAndMissingBooleanValues()`에서 N, 공백뿐인 문자열, 누락된 키와 null 값이 거짓임을 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck --console=plain
```

`GeneralDTOTest` 11건을 포함한 `now-cm-cmm` 테스트 139건과 Spotless 검사가 통과했다.
