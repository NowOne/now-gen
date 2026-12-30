# 필드명 조회 시 같은 키의 이중 조회 제거

2026-12-12 · Light · LOW · 기준 `d1bc431a3`

`EntityInfo.getFieldInfo()`는 `fieldMap.get(name)`을 한 번 호출한다. 정확히 일치하는 필드명이 없을 때만 소문자로 변환한 이름을 컬럼 인덱스에서 찾는다. 두 인덱스 모두 생성자에서 초기화되고 필드 인덱스에는 유효한 필드 객체만 저장된다.

변경 전후에 `code` 필드와 `CODE` 컬럼을 가진 다른 필드를 함께 등록했다. `code`로 조회하면 필드명 일치가 우선했고 `Code`로 조회하면 컬럼명으로 다른 필드를 찾았다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

`EntityInfoTest` 8건을 포함한 데이터 모듈 테스트 111건과 포맷 검사가 통과했다.
