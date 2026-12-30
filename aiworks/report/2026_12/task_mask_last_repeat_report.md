# 뒤 N자리 마스킹의 문자 반복 공통화

2026-12-12 · Light · LOW · 기준 `d1bc431a3`

`MaskingUtil.maskLast()`는 가릴 문자 수를 한 번 계산해 `repeat()`로 별표를 만들고 같은 위치에서 시작하는 원문의 끝부분을 붙인다.

변경 전후에 노출 길이가 음수이면 끝 두 자리, 0이면 전체 마스킹, 문자열 길이 이상이면 전체 노출로 처리하는지 검증했다. 앞뒤에 공백이 있는 전화번호, 공백뿐인 문자열, null 입력도 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck
```

`MaskingUtilTest` 10건을 포함한 공통 모듈 테스트 126건과 포맷 검사가 통과했다.
