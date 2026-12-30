# 문자열 맵 변환 시 수동 복사 제거

2026-12-12 · Light · LOW · 기준 `e7827623d`

`TypeCastUtil.getMapObject()`는 입력이 null이면 새 빈 맵을 반환하고, 그 외에는 `HashMap` 복사 생성자로 모든 항목을 옮긴다.

변경 전후에 null과 빈 맵을 전달해도 각각 수정 가능한 새 맵이 반환되는지 확인했다. null 키와 null 값이 보존되고 원본과 복사본을 서로 독립적으로 변경할 수 있는지도 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-cmm:test --rerun :now-cm:now-cm-cmm:spotlessCheck --console=plain
```

`TypeCastUtilTest` 2건을 포함한 공통 모듈 테스트 131건과 포맷 검사가 통과했다.
