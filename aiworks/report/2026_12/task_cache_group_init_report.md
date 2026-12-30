# 캐시 그룹 ID 최초 생성

2026-12-12 · Light · MEDIUM · 기준 `08343294a`

같은 세션의 두 요청이 동시에 기본 캐시 그룹을 처음 조회하면 같은 HP 접두사 ID를 받는다. 요청 파라미터가 있으면 세션 생성 없이 그 값을 사용한다. 저장된 ID 조회에는 잠금을 사용하지 않고, 최초 생성과 명시적 교체는 공통 세션 뮤텍스로 보호한다. 명시적으로 null을 설정하면 기존처럼 새 ID를 발급한다.

## 검증

서로 다른 요청과 서비스 인스턴스가 같은 세션을 공유하도록 구성하고, 두 요청이 초기값 부재를 관찰한 뒤 조회를 계속하도록 제어했다. 수정 전 concurrentFirstLookupsShareOneSessionGroupId에서 서로 다른 ID가 반환됐다. 수정 후 두 반환값과 세션에 저장된 값이 모두 같았다. 요청 파라미터 우선순위 및 명시적 교체도 검증했다. 이 동시성 검증 범위는 같은 JVM의 공유 세션이다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-webmvc:spotlessCheck :now-cm:now-cm-webmvc:test --rerun :now-inter:web-common-impl:test --tests '*PersistHttpParamServiceTest' --rerun
```

WebMVC 80건, 영속 캐시 5건과 포맷 검사가 통과했다. 별도로 실행한 DefaultSnsAuthHttpActionTest는 수정 전후 모두 7건 중 동일한 3건이 실패했다. 실패한 항목은 loggedOutCannotStartLinkFlow, loggedInDefaultRedirectsButExplicitLinkBindsOwner, ignoresUntrustedGroupAndKeepsOnlyOneSnapshotWithoutFlowCapacity다.
