# 전화번호 포맷의 중복 분기 제거

2026-12-12 · Light · LOW · 기준 `77327fbef`

`DataNormUtil.format()`에서 휴대폰과 일반 지역번호가 10자리와 11자리의 구분 규칙을 공유한다. 서울 번호는 9자리와 10자리 모두 `02` 뒤에 첫 하이픈을 넣는다.

변경 전후에 서울, 휴대폰, 일반 지역번호 각 2건과 지원 범위 밖의 길이 2건을 검증했다. 예를 들어 10자리 `0212345678`은 `02-1234-5678`, `0111234567`은 `011-123-4567`로 표시된다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck
.\gradlew.bat --offline :now-cm:now-cm-cmm:spotlessApply :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck
.\gradlew.bat --offline :now-cm:now-cm-cmm:spotlessJavaCheck --rerun :now-cm:now-cm-cmm:spotlessCheck
```

첫 포맷 검사에서 발견한 테스트 파일의 줄바꿈을 수정했다. 전체 테스트 124건과 재실행한 포맷 검사가 통과했다.
