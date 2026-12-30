# 로컬 AND·OR 검색의 중첩 분기 단순화

2026-12-12 · Light · LOW · 기준 `d779f2d30`

`AbstractLocalDataAdapter.searchWhere()`는 각 조건을 입력 순서대로 평가한다. OR의 첫 일치와 AND의 첫 불일치를 하나의 조기 반환 조건으로 처리한다. 모든 조건을 통과하면 AND는 참이고, 끝까지 일치하는 조건이 없으면 OR는 거짓이다.

회귀 테스트는 두 번째 조건에서 결과가 결정됐을 때 세 번째 컬럼을 조회하지 않는지 확인한다. 빈 조건 목록을 직접 전달한 행 단위 평가도 AND는 참, OR는 거짓이다. 공개 목록·건수 조회에서는 조건이 비면 기존처럼 전체 행을 대상으로 한다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

변경 전후에 회귀 테스트 3건이 통과했다. 변경 후 데이터 모듈 전체 테스트 107건과 포맷 검사가 통과했다.
