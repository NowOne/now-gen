# #237 후속 구현 — Store 제거와 remove의 삭제·반환

기존 `remove()`가 삭제한 값을 반환하고 `removeParamMap()`이 위임하도록 구현했다. 별도 SNS Store는 제거했다. 세션/Persist 계약과 인증·인가 회귀 **16클래스 109사례**를 확인했으며 실패·오류·건너뜀은 없다. **작업지시자가 수정본을 승인했다. 원본 통합은 별도 승인 대상이다.**

## 범위와 승인

- Issue: GitHub [#237](https://github.com/NowOne/now-msa/issues/237), 마일스톤 m2, 작업 브랜치 `local/task234`.
- 기준 `36f84be49`: 앞선 #234 원복은 그대로 유지했다. 기존 작업 공간만 재사용하고 원본·다른 작업 공간의 소스는 수정하지 않았다.
- 작업지시자 원문 `Store만 제거하고 나머지를 유지`, Persist 저장 포함 방향에 `진행`, 마지막 기존 remove 구현 제안에 `승인`.
- 구현·검증 완료 및 수정본 승인 요청 직후 사용자 원문 `승인`으로 이 수정본의 결과 승인을 확인했다. 승인된 변경을 작업 브랜치에 기록하며 원본 통합·원격 작업 승인으로 확대하지 않는다.
- 위험도 HIGH / Full. 계획: [수행계획 v4](../../plans/2026_12/task_m2_237_v4.md), [구현계획 v3](../../plans/2026_12/task_m2_237_impl_v3.md). 대화의 소스 범위 승인과 문서 버전별·단계 결과·최종 승인을 구분한다.
- 적용한 기준: Java coding standards, verification-planning, Hyper-Waterfall/Skill Router 위험도 기준, JPA·Graphify 매뉴얼. DBML·DDL·의존성·생성 테스트는 변경/실행하지 않았다.

## 실제 동작

```java
String remove(HttpServletRequest request, String cacheGroupId, String name);
Map<String, String> removeParamMap(HttpServletRequest request);
Map<String, String> removeParamMap(HttpServletRequest request, String cacheGroupId);
```

```text
삭제: remove
       ├─ Default: 공유 세션 mutex에서 값 확보·삭제 → 문자열(Map은 JSON)
       └─ Persist: 정확 키 DB 잠금·만료 확인·삭제 → DB 값 / 세션 사본 정리

SNS: 기존 세션·그룹·state 확인 → remove → 반환한 인증 정보 검증
     → code 교환 → 연결·가입·로그인·세션 ID 변경
```

- `removeParamMap()`은 같은 삭제 경로에 위임하고 JSON을 Map으로 변환한다. 일반 호출의 기존 세션 그룹 우선·요청 그룹 fallback은 유지하며 새 세션/그룹을 만들지 않는다.
- SNS는 서버 소유 HP 그룹에 state별 스냅샷을 저장한다. 요청 그룹을 신뢰하지 않고, 공용 `ss_hpp_map`이나 다른 state를 함께 삭제하지 않는다.
- `SnsAuthRequestStore`/`SessionSnsAuthRequestStore`/전용 테스트·빈은 제거했다. 기존 중첩 컨텍스트는 저장소 기능 없는 데이터 record로 옮겼다. HTTP `removeAndGet()`은 추가하지 않았다.
- Persist는 하위 Share 전용 원자 삭제·반환 API를 사용한다. JPA의 정확 키 쓰기 잠금과 삭제는 한 REQUIRED 트랜잭션에 참여한다. DB 부재·오류 시 세션 fallback은 없다.
- state/nonce/공급자/client/시작 사용자/만료·시작 client 고정·10개 상한·만료 정리를 유지했다. OIDC·연결 소유자 보호·EXTERNAL 분류·기존 Apple CSRF 정책의 프로덕션 코드는 변경하지 않았다.

## 검증

| 대상 | 클래스 | 사례 | 근거 |
| --- | ---: | ---: | --- |
| Share 잠금/TTL/외부 롤백·계층 위임 | 3 | 7 | Share 담당 집중 실행 재사용 |
| 공통 HttpParam 게시/삭제·wrapper 경합 | 1 | 7 | 보완 집중 실행 재사용 |
| Persist 권위 값·양쪽 삭제·그룹 호환 | 1 | 5 | 보완 집중 실행 재사용 |
| SNS 시작/결과 액션 | 2 | 19 | 보완 후 신규 실행 |
| callback/가입 트랜잭션/서버 인가 조립 | 3 | 17 | 보완 후 신규 실행 |
| AM 접근 판정·모델 계산/무효화 | 6 | 54 | 관련 입력 불변으로 재사용 |
| **합계** | **16** | **109** | **실패·오류·건너뜀 0** |

보완 후 신규 실행은 36사례이며 나머지 73사례는 해당 입력이 동일함을 확인해 재사용했다. 클래스 표시명 중복은 XML 파일+testcase 순번으로 구분했으며 중복 XML을 합산하지 않았다.

정확한 보완 후 신규 명령은 다음과 같고 dry-run·실행 모두 exit0이었다.

```bash
./gradlew :now-inter:web-common-impl:test --tests 'com.nowone.web.http.action.impl.DefaultSnsAuthHttpActionTest' --tests 'com.nowone.web.http.action.impl.DefaultSnsResultHttpActionTest' --console=plain
./gradlew :now-mvc-server:now-admin-mvc-server:test --tests 'com.nowone.web.mvc.spring.config.SnsCallbackSecurityTest' --tests 'com.nowone.web.mvc.spring.config.SnsSignupTransactionTest' --tests 'com.nowone.web.mvc.spring.config.AmAuthorizationWiringTest' -x :now-cm:now-cm-webui:minifyJS --console=plain
```

나머지 집중 명령·종료 코드·XML은 아래 근거 경로에 보존했다. 두 신규 test task는 실제 실행됐고 compileTestJava는 유효한 기존 결과를 사용했다. 2,495개 Java/build/config/resource 입력·HEAD/index/브랜치는 실행 전후 동일했다.

- 근거 루트: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/`
  - `task237-remove-share/`: 정확 Share 명령·exit·로그·XML.
  - `task237-remove-http/review-fix/`: 보완 명령·exit·XML·3파일 SHA.
  - `task237-remove-final/post-review/`: 정확 신규 명령·task 상태·XML SHA·재사용 증명과 109개 증거행.
  - `task237-remove-final/parent-verification.json`: parent의 XML·SHA·범위 대조 결과.
- 변경 Java만 scoped Spotless를 적용했고 exit0이었다. 무관한 기존 CryptoConfig/SecurityConfig/AM 테스트의 서식은 고치지 않았다. 전체 suite·GenTest·실제 SNS·운영 DB 검증은 실행하지 않았다.
- 검토에서 P1없음/P2두 건을 발견해 같은 담당자가 보완했다. 일반 helper 그룹 fallback, set/setMap의 동일 mutex 참여를 고쳤으며 같은 검토자의 재검토에서 열린 P1/P2는 없다. 근거: `task237-remove-final/review.md`.
- Graphify `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`: exit0, 64.899초, 45,096노드/110,461엣지. 프로덕션 입력 불변·HTML/잔여 lock 없음. SQL 추출 11개 누락 등 기존 추출 경고는 로그에 남겼다.

## 한계와 다음 승인

- 삭제 후 검증하므로 검증 실패한 흐름도 소비한다. 로컬 원자성은 같은 JVM·공유 mutex listener를 전제로 한다.
- 외부 트랜잭션에 참여하는 삭제는 외부 롤백으로 복원될 수 있다. 현재 비트랜잭션 SNS 액션에서는 삭제 트랜잭션이 반환 전에 완료된다.
- 기존 setMap 저장 오류 정책은 바꾸지 않았다. Persist 쓰기 실패 후 콜백은 DB 값 부재로 거부될 수 있다.
- 공개 remove 반환형 변경은 외부 구현체·기존 바이너리의 대응/재컴파일이 필요하다. H2 결과로 운영 DB 방언·분산 세션·실제 공급자 로그인을 보증하지 않는다.
- 원본 HEAD와 기존 사용자6파일은 그대로다. 원본에서 별도 문서8파일 수정이 추가 관찰됐지만 수정·복원하지 않았으며 작업 공간의 소스/테스트 입력과는 무관하다.
- 이번 보고서 추가는 문서만의 변경이므로 프로덕션 구조가 같은 Graphify를 다시 실행하지 않는다.
- **현재 상태:** 구현 결과 승인 완료. 승인된 변경은 작업 브랜치에 커밋하며, 원본 통합·push·Issue 변경·브랜치/작업 공간 삭제는 별도 지시 대기다.
