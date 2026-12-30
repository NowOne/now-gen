# 로컬 검색 결과의 중간 목록 제거

2026-12-12 · Light · LOW · 기준 `5e13bfba3`

AbstractLocalDataAdapter.listBySearchSort에서 검색 조건이 있을 때 결과를 정렬용 ArrayList에 바로 수집한다. 기존 구현이 필터 결과를 임시 목록으로 만든 다음 다시 복사하던 단계를 제거했다. 검색 조건이 없으면 입력을 복사한 뒤 정렬한다.

sortingSearchResultsPreservesSourceAndTieOrder를 변경 전후에 실행해 필터 적용 여부에 따른 결과, 동순위 행의 상대 순서와 저장 순서 보존을 확인했다. 최종 검증에서 데이터 모듈 테스트 97건, JPA 페이지 계약 테스트 7건, 포맷 검사가 통과했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:spotlessCheck :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data-jpa:test --tests '*JpaPageOffsetContractTest' --rerun
```
