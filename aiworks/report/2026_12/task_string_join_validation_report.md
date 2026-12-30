# 문자열 목록 결합 시 중복 유효성 검사 제거

2026-12-12 · Light · LOW · 기준 `b185a2e29`

`StringUtil.toStr(List<String>)`은 쉼표를 기본 구분자로 전달한다. null과 빈 목록 검사는 구분자를 받는 오버로드에서만 수행한다.

변경 전 `checksListOnceWhenJoiningWithDefaultDelimiter()`에서 비어 있지 않은 목록의 `isEmpty()` 호출이 2회 확인됐고 변경 후 1회로 줄었다. 두 오버로드 모두 null과 빈 목록에는 null을 반환한다. 항목 순서, 빈 문자열, 앞뒤 공백과 사용자 지정 구분자가 유지되는지도 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck --console=plain
```

`StringUtilTest` 3건을 포함한 공통 모듈 테스트 142건과 Spotless 검사가 통과했다. 요청에 따라 구현했으며 최종 병합 승인 대기 중이다.
