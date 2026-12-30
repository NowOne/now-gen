# 세션 속성 중복 조회 제거

2026-12-12 · Light · LOW · 기준 `7addfe949`

AbstractHttpParamService의 isExist, get, getMap에서 WebUtils.getSessionAttribute로 기존 세션의 속성을 한 번만 읽는다. 존재 여부와 반환값은 그 조회 결과로 결정한다. 캐시에서 값을 찾으면 문자열과 JSON 맵을 기존 방식대로 세션에 복원한다.

변경 전 readsEachPresentSessionAttributeOnce는 연속 조회에 서로 다른 값을 주었을 때 첫 번째 값 대신 두 번째 값이 반환되어 실패했다. 변경 후 세 메서드의 속성 읽기 횟수와 반환값을 검증했다. createsSessionOnlyWhenRestoringCachedAttributes에서는 조회 실패 시 세션 미생성과 캐시 적중 시 복원을 확인했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-webmvc:spotlessCheck :now-cm:now-cm-webmvc:test --rerun :now-inter:web-common-impl:test --tests '*PersistHttpParamServiceTest' --rerun
```

최종 검증에서 WebMVC 모듈 77건과 영속 캐시 구현체 5건, 총 82건 및 포맷 검사가 통과했다.
