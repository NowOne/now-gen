# DTO 타입별 값 조회 시 이중 조회 제거

2026-12-12 · Light · LOW · 기준 `ee2080789`

`GeneralDTO`의 `getInt()`, `getLong()`, `getDouble()`, `getString()`, `isTrue()`는 키를 한 번만 조회하고 변환과 기본값 처리를 `TypeCastUtil`에 맡긴다. 생성자는 입력이 null이면 빈 맵을 저장한다.

변경 전후에 정상 값의 타입 변환, 키 누락, null 값, 생성자에 null을 전달하는 경우를 검증했다. `isExist()`는 값이 null인 키와 누락된 키를 계속 구분한다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck --console=plain
```

`GeneralDTOTest` 3건을 포함한 공통 모듈 테스트 129건이 모두 통과했다. Spotless로 새 테스트의 줄바꿈을 정리한 뒤 포맷 검사를 통과했다.
