# 정렬 조건 추가·교체 분기 단순화

2026-12-12 · Light · LOW · 기준 `2a5ca99b0`

`SearchParam.Builder.addSort()`는 같은 컬럼을 처음 찾은 위치에서 조건을 교체하고 반환한다. 목록 끝까지 일치하는 컬럼이 없으면 새 조건을 추가한다. 빈 목록 전용 분기와 교체 여부 플래그를 제거했다.

회귀 테스트는 이름과 나이를 차례로 등록한 뒤 이름을 내림차순으로 바꾸고 ID를 추가한다. 최종 정렬 순서가 이름 내림차순, 나이 오름차순, ID 오름차순인지 변경 전후에 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

데이터 모듈 테스트 101건과 포맷 검사가 통과했다.
