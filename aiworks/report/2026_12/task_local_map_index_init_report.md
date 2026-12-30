# 로컬 맵 초기 적재 시 ID 인덱스의 이중 생성 제거

2026-12-12 · Light · LOW · 기준 `3facd1c8d`

`DefaultMapDataAdapter` 생성자는 입력 순서대로 행을 얕게 복사해 내부 ID 인덱스에 직접 등록한다. 기존의 임시 인덱스 할당과 전체 엔트리에 대한 `putAll()`을 제거했다. `replace()`는 별도 인덱스에 모든 행을 검증한 뒤 기존 데이터를 교체한다.

사용자 지정 ID를 `b`, `a` 순으로 적재하고 원본의 ID와 값을 변경한 뒤에도 기존 ID로 조회한 값과 목록 순서가 보존되는지 변경 전후에 확인했다. 생성자의 중복 ID 거부와 교체 실패 시 기존 목록 보존도 기존 테스트로 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

데이터 모듈 테스트 104건과 포맷 검사가 통과했다.
