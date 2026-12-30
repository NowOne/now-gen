# 로컬 IN·NOT_IN 포함 판정 공통화

2026-12-12 · Light · LOW · 기준 `da8401638`

`SearchUtil.isWhere()`는 `IN`과 `NOT_IN`에서 같은 후보 목록 변환과 문자열 포함 검사를 사용한다. `NOT_IN`은 포함 결과를 반전한다. 빈 후보 목록은 대상 값을 문자열로 변환하기 전에 처리한다.

회귀 테스트 두 건으로 목록, JSON 배열, 단일 숫자 키워드의 일치·불일치를 확인했다. 대상 값이 있을 때 빈 목록과 잘못된 JSON은 `IN=false`, `NOT_IN=true`이고, 대상 값 자체가 null이면 두 연산 모두 false다. 변경 전후에 같은 결과를 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

데이터 모듈 테스트 103건과 포맷 검사가 통과했다.
