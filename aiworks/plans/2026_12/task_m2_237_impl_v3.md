# #237 후속 구현계획 — 기존 remove의 삭제·반환

[수행계획](task_m2_237_v4.md)의 범위를 구현한다. 이 문서는 승인 방향의 기술적 기록이며 버전별·최종 승인을 대신하지 않는다.

## 후속 정정 구현 — 기존 Map의 단일 흐름

사용자의 단일 SSO 흐름 정정 지시가 아래 과거 state별 구현보다 우선한다.

1. RED: 동일 세션의 두 번째 시작이 기존 Map 하나의 state·nonce·시작 client를 대체한다는 액션 테스트를 먼저 실행하여 실제 실패를 기록한다.
2. GREEN: 시작 액션에서 URL을 구성한 뒤 기존 `saveGetParam`과 `setParamMap`으로 서버 인증 정보를 한 번에 저장한다. 5초 저장 쿨다운과 무관하게 인증 정보는 새 값으로 대체한다. 불필요한 루프/prefix/상한/넓은 잠금은 제거한다.
3. 콜백은 기존 그룹 명시 `getParamMap`으로 현재 state를 비교한 후 `removeParamMap` 반환값의 state/기존 보안 조건을 검증한다. 동시 시작과의 충돌은 실패로 처리한다. 별도 CAS·추가 잠금으로 범위를 늘리지 않는다.
4. 같은 담당자가 두 액션 테스트와 callback 보안 fixture를 수정한다. 공통 HttpParam/Persist/Share/JPA 및 그 테스트는 변경하지 않는다.
5. 기존 정상·재사용·바인딩·TTL·시작 client·연결/가입·Apple 경로 검증을 유지한다. 기존 “두 독립 흐름 성공” 및 10개 관리 테스트는 단일 흐름 대체/이전 callback 거부로 바꾼다.
6. 최종 diff에 다중 흐름 전용 코드가 남거나 다른 클래스로 옮겨지지 않았는지 검토한다. 변경한 소스의 Graphify만 갱신한다. 기존 결과는 관련 입력이 동일할 때만 재사용한다.

검토 보류: 공용 Map은 일반 로그인 GET의 `saveGetParam`에서도 채워진다. 요청으로 서버 발급 state/nonce를 위조할 수 없도록 공통 GET 수집에서 두 키만 제외하는 최소 보완이 필요하다. 이 공통 collector·계약/회귀 테스트 확대는 아직 미승인이며, 현재 수정본은 커밋/통합하지 않는다.

2026-12-11 통합 승인: 위 보류 사유와 공통 GET 수집의 state/nonce 제외 처리가 없음을 작업지시자에게 고지한 뒤, 작업지시자가 **“그냥 통합”**을 명시했다. 추가 보완 없이 현재 수정본의 커밋 및 `local/devel` 통합을 승인한 것으로 기록한다. 알려진 보안 문제의 해결이나 collector 변경 승인을 의미하지 않으며, 원격 push·Issue 종료·Worktree 정리는 승인 범위에 포함하지 않는다.

작업지시자의 별도 등록 지시에 따라 위 보류 사유는 [GitHub #238](https://github.com/NowOne/now-msa/issues/238)로 분리했다. 이번 통합에는 해당 보완을 포함하지 않는다.

통합 전 검증: `DefaultSnsAuthHttpActionTest` 7건, `DefaultSnsResultHttpActionTest` 17건, `PersistHttpParamServiceTest` 5건, `SnsCallbackSecurityTest` 10건을 실행했다. 총 39건 중 38건 통과, `normalLoginGetMustNotForgeSnsCallbackContextWithoutAuthStart` 1건은 #238과 동일 원인으로 실패했다. 실제 일반 로그인 GET 수집 후 mock 공급자 호출까지 진행됨을 확인했으며, 실제 OAuth/JWT 검증 우회나 계정 탈취를 재현한 것은 아니다. 이 실패 테스트를 수정하거나 제외하지 않았다.

`web-common-impl:spotlessCheck`는 통과했다. 관리자 서버 포맷 검사는 변경하지 않은 `CryptoConfig.java`, `SecurityConfig.java`, `AmAuthorizationWiringTest.java`에서 실패했으며 범위 밖 포맷은 수정하지 않았다. Graphify는 Worktree에서 HTML 없이 갱신했고 종료 코드 0이었다. XML 근거는 두 대상 모듈의 `build/test-results/test/`에 있으며, 테스트 전체 성공으로 기록하지 않는다.

## API와 처리 순서

```java
String remove(HttpServletRequest request, String cacheGroupId, String name);
Map<String, String> removeParamMap(HttpServletRequest request);
Map<String, String> removeParamMap(HttpServletRequest request, String cacheGroupId);
```

`remove`는 저장한 문자열 또는 Map의 JSON 문자열을 반환하고 부재 시 null을 반환한다. 반환값이 필요 없는 기존 호출은 무시할 수 있다. `removeParamMap`은 고정 `ss_hpp_map` 이름으로 호출하고 JSON을 Map으로 변환한다. SNS의 독립 흐름은 state별 이름을 사용하여 다른 흐름을 삭제하지 않는다.

```text
시작: 서버 소유 HP 그룹 + state별 인증 스냅샷
      → 주입된 HttpParamService.setMap → 인증 URL
콜백: 기존 세션·그룹·state 확인
      → remove로 삭제한 스냅샷 획득
      → state/공급자/client/사용자/만료 검증
      → code 교환·연결/가입·로그인
```

## 구현 경계

- HTTP/SNS: HttpParamService, AbstractHttpParamService, PersistHttpParamService, 인증 시작/결과 액션, SnsConfig와 관련 테스트.
- 상태 데이터는 기존 AuthRequestContext를 독립 데이터 record로 옮긴다. 저장소나 별도 factory 추상화를 재도입하지 않는다.
- 로컬 세션: Spring 세션 mutex listener와 같은 backing session의 mutex를 사용한다.
- Persist: 세션 사본이 아니라 DB 삭제 결과만 반환한다. 로컬 사본은 정리하고 DB 오류는 전파한다.
- Share: 기존 범용 CmSolidCache 계약 전체로 확대하지 않고 Share 전용 캐시 inter/service/repository에 원자 삭제·반환 경로를 추가한다. 기존 키 인코딩을 그대로 사용한다.
- JPA: 별도 PESSIMISTIC_WRITE 조회로 정확한 키의 행을 잠그고 삭제한다. 만료된 행은 삭제하되 값을 반환하지 않는다. 기존 REQUIRED 트랜잭션 전파를 유지한다. 현재 SNS 비트랜잭션 호출에서는 어댑터 반환 전에 커밋되며, 외부 트랜잭션 참여 시에는 외부의 완료를 따른다.
- 기존 OIDC·계정 연결·외부회원 분류·Apple CSRF 보호를 수정하지 않는다.

## 검증 소유권

| 주장 | 담당 | 근거 |
| --- | --- | --- |
| Share 원자 삭제·TTL·트랜잭션 경계 | Share 구현 담당 | 격리 H2, 독립 EntityManager/트랜잭션 경합, XML |
| 문자열/Map 반환·세션과 Persist 정리 | HTTP 구현 담당 | HttpParam/Persist 대상 테스트 |
| Store 제거 후 인증 검증·독립 흐름 유지 | HTTP 구현 담당 | 두 SNS 액션·callback 보안 테스트 |
| 타 변경 미포함·최종 입력 동일성 | parent | 변경 manifest·diff·SHA·정확 명령/종료 코드/XML 검사 |
| 보안·설계 검토 | 별도 읽기 전용 검토 | 실제 diff의 누락·계약 위반 확인 |

테스트는 합쳐진 소스가 확정된 뒤 관련 모듈과 클래스만 실행한다. 이미 유효한 Share 증거는 Share 입력이 같으면 재사용한다. 전체 루트 build/test, GenTest, 운영 DB/외부 공급자 호출은 금지한다.

필수 사례: 첫 삭제의 값 반환/두 번째 null, 문자열·Map, 무세션 미생성, wrapper 경합, DB null/예외의 세션 fallback 금지, 만료 경계, 동시 DB 소비 1건, 기존 외부 트랜잭션 롤백 의미 유지, 요청 그룹 변조 거부, 잘못된 인증 정보 소비 후 재사용 거부, 다른 state 보존, 기존 로그인 client 고정과 계정 연결 보호.

포맷은 변경한 Java만 대상으로 한다. 기존 CryptoConfig/SecurityConfig/AM 테스트의 서식 위반을 무관하게 수정하지 않는다. 최종 Graphify는 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`로 작업 공간에서만 실행한다.
