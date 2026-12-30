# HTTP 파라미터의 세션 저장 중복 제거

2026-12-12 · Light · LOW · 기준 `133f528ad`

`AbstractHttpParamService.set()`과 `setMap()`은 세션 속성을 쓸 때 같은 비공개 메서드를 호출한다. 이 메서드는 세션별 mutex를 잡고 속성을 쓴 뒤 잠금을 해제한다. 캐시 쓰기와 맵의 JSON 직렬화는 잠금 밖에서 실행한다.

기존 동시성 테스트는 문자열과 맵 각각에 대해 삭제 중인 값의 직렬화가 끝난 뒤 새 값이 게시되는지 확인한다. 추가한 테스트는 이름이나 맵이 null일 때 세션 생성이나 캐시 쓰기가 발생하는지, 저장된 맵에 null을 전달해도 세션과 캐시의 기존 값이 보존되는지 확인한다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-webmvc:test --rerun :now-cm:now-cm-webmvc:spotlessCheck
```

WebMVC 테스트 81건이 모두 통과했고 포맷 검사도 통과했다.
