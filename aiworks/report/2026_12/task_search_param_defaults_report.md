# SearchParam 기본값 초기화 경로 통합

2026-12-12 · Light · LOW · 기준 `d4326b068`

공개 기본 생성자 `SearchParam()`는 빈 빌더를 `SearchParam(Builder)`에 전달한다. 두 생성 경로가 빌더에 정의된 기본값과 컬렉션 복사 로직을 공유한다.

변경 전후에 기본 생성자와 빈 빌더로 각각 생성한 객체의 페이지 번호 0, 크기 10, offset과 limit -1, 네 개의 옵션 false를 확인했다. 파라미터와 검색·정렬 목록이 비어 있고, 공개된 두 목록에 원소를 추가하면 예외가 발생하는지도 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-data:spotlessApply :now-cm:now-cm-data:test --rerun :now-cm:now-cm-data:spotlessCheck
```

데이터 모듈 테스트 109건이 모두 통과했고 포맷 검사도 통과했다.
