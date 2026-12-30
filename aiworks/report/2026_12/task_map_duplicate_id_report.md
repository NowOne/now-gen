# 로컬 맵 중복 ID 처리 변경

2026-12-12 · Light · MEDIUM · F-03-002 · 기준 `a9e1dfb92`

DefaultMapDataAdapter의 생성자와 replace는 입력 목록에 같은 ID가 두 번 들어오면 단건 add와 동일한 IllegalStateException을 던진다. replace는 임시 맵에서 전체 입력을 검증한 뒤 데이터를 교체하므로 입력 뒤쪽에서 중복이 발견돼도 기존 값과 순서를 보존한다. 새 목록 안에서 ID가 유일하면 기존 ID의 값과 순서를 바꿀 수 있다.

## 호환 범위

저장소 안에서 이 클래스의 직접 사용처는 데이터 모듈의 단위 테스트와 JPA 페이지 계약 테스트다. 두 곳의 기존 초기 데이터는 고유 ID를 사용한다. 저장소 밖에서 동일 ID의 마지막 값이 남는 동작에 의존한 호출자는 전달 전에 값을 선택해 ID당 한 행만 보내야 한다.

## 검증

구현 전에는 constructorRejectsDuplicateConfiguredId와 duplicateDuringReplacePreservesExistingRowsAndOrder가 예외 없이 끝나 실패했다. 고유 ID로 기존 행을 교체하는 replaceAllowsExistingIdsInNewOrder는 통과했다. 구현 후 아래 검증에서 now-cm-data 전체 96건과 JPA 페이지 계약 7건이 모두 통과했고 포맷 검사도 성공했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:spotlessCheck :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data-jpa:test --tests '*JpaPageOffsetContractTest' --rerun
```
