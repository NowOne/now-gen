# 단일 검색 파라미터 조회 시 임시 맵 생성 제거

2026-12-12 · Light · LOW · 기준 `3ae826e52`

`SearchInput.Param.getParam(name)`은 항목 목록 끝에서부터 키를 찾고 처음 일치하는 값을 반환한다. 같은 키는 마지막 등록값이 우선하며, 등록된 값이 null이면 빈 문자열을, 키가 없거나 조회 이름이 null이면 null을 반환한다. 전체 맵 변환과 단일 조회에 동일한 null 값 변환 규칙을 적용했다.

회귀 테스트는 변경 전 반환값 검증을 통과한 뒤 `getParamMap()` 호출을 감지해 실패했다. 변경 후에는 같은 입력의 반환값과 전체 맵 변환 호출 0회를 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

데이터 모듈 테스트 108건과 포맷 검사가 통과했다.
