# #176 소비 모듈 정적 감사 — #182 리스너 등록 대조 · #183 이력 컨텍스트 의존

- 작성일: 2026-12-04
- 대상 브랜치/워크트리: `local/task176`, `D:\now_works\wt\task176\now-msa`
- 상위 이슈: NowOne/now-msa #176
- 하위 이슈: #182(이벤트 발행 지점 ↔ 리스너 빈 등록 대조), #183(이력 기록의 요청 컨텍스트 의존)
- **읽기 전용 감사**: 원 감사에서는 소스 코드를 수정하지 않았다. 산출물은 이 문서 1개였다.
- **정정일: 2026-12-05.** [Issue #182 종결 코멘트](https://github.com/NowOne/now-msa/issues/182#issuecomment-7425852368)(2026-12-04 UTC / 2026-12-05 KST)에 따라 미등록 판정과 권고를 바로잡았다. #183의 구현 후 상태를 §5~8에 덧붙였다. 파일:라인 근거는 2026-12-04 감사 기준선이다.

---

## 1) 감사 범위·방법·한계

### 범위
- `EventPublisher.publish(...)` 호출부 전수 검색(테스트 코드 제외, 운영 코드 기준).
- `AbstractEventListener`를 상속하는 concrete 리스너 클래스 전수 조사 및 `on(...)` 구현 여부 확인.
- `now-mvc-server/now-admin-mvc-server/.../config/bean/*BeanConfig.java` 및 동일 서버의 `config/*Config.java`에서 리스너 `@Bean` 등록 여부 대조.
- `DefaultEventHistoryService` 및 `CmScopedHelper.ctx()` 소비처의 null 검사 여부, 요청 시퀀스 하드코딩, `@Async` 실행 경로 조사.

### 방법
- `grep`/`glob` 기반 정적 검색과 파일 직접 열람. 모든 판정에 `파일:라인` 근거를 붙였다.
- 추측은 "추정"으로 표기했고, 확인하지 못한 항목은 §8에 "확인 필요"로 분리했다.

### 한계 (중요)
- **정적 검토이며 실제 발행·커밋·롤백·비동기 실행 동작을 실행 검증하지 않았다.**
- Spring의 `@TransactionalEventListener`는 **진행 중인 트랜잭션이 없으면 호출되지 않는다**(`fallbackExecution` 기본 `false`). 이 감사는 발행 지점이 `@Transactional` 공개 메서드 안에 있다는 사실을 정적으로 확인했을 뿐, 실제 트랜잭션 활성/커밋 스레드를 런타임에서 측정하지 않았다.
- 리스너 빈 등록 여부는 **이 저장소에 포함된 서버 모듈(`now-admin-mvc-server`) 기준**이다. `now-cm/now-cm-gen/source/**`의 생성기 템플릿/샘플 서버는 `settings.gradle`에 포함되지 않아 판정에서 제외했다.
- `@Async` 프록시 적용 여부, `@TransactionalEventListener` + `@Async` 조합의 실제 호출 스레드/컨텍스트 전파는 정적으로 단정하지 않았다(§6, §8).
- **감사 중 타 레인의 동시 변경**: HEAD(`46ed278`, `[#176] now-cm-event 스냅샷 격리·라우팅 계약…`) 이후 `now-cm-event/build.gradle`, `AbstractEvent.java`, `AbstractEventListener.java`에 미커밋 변경이 발생했다. 이 감사 문서는 **최종 시점의 작업트리 내용**을 반영했으며, 해당 변경은 이 감사의 산출물이 아니다(§3.1, §8 #13).

---

## 2) #182 이벤트 발행 지점 목록

운영 코드의 `EventPublisher.publish(...)` 직접 호출을 이벤트 타입 단위로 집계했다(테스트 코드 제외). `ShareConfig`는 발행 지점이 없어 §3/§8에 별도 기재한다.

| 모듈 | 이벤트 타입 | 발행 지점 (파일:라인) |
| --- | --- | --- |
| now-am | `AmEntityHash` (ADD/EDIT/REMOVE) | `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmEntityHashService.java:78`, `:94`, `:113` |
| now-am | `AmPermSubject` (ADD/REMOVE) | `.../DefaultAmPermSubjectService.java:78`, `:97` |
| now-am | `AmPermSubjectCond` (ADD/REMOVE) | `.../DefaultAmPermSubjectService.java:116`, `:137`; `.../DefaultAmPermSubjectCondService.java:58`, `:77` |
| now-am | `AmPerm` (ADD/EDIT/REMOVE) | `.../DefaultAmPermService.java:68`, `:92`, `:111` |
| now-am | `AmPermHash` (ADD/REMOVE) | `.../DefaultAmPermHashService.java:131`, `:150` |
| now-am | `AmPermHashList` (ADD/REMOVE) | `.../DefaultAmPermHashListService.java:60`, `:79` |
| now-am | `AmResource` (ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE) | `.../DefaultAmResourceService.java:90`, `:116`, `:136`, `:159`, `:171` |
| now-am | `AmRole` (ADD/EDIT/REMOVE) | `.../DefaultAmRoleService.java:59`, `:77`, `:96` |
| now-am | `AmRolePerm` (ADD/EDIT/REMOVE) | `.../DefaultAmRolePermService.java:57`, `:75`, `:94` |
| now-am | `AmRoleSubject` (ADD/EDIT/REMOVE) | `.../DefaultAmRoleSubjectService.java:114`, `:139`, `:158` |
| now-hr | `HrUser` (ADD/EDIT/REMOVE) | `now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrUserService.java:187`, `:206`, `:225` |
| now-hr | `HrUser` (ROLLBACK) | `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultRollbackEventInterService.java:30` (경유: `DefaultShareHistoryService.java:90`) |
| now-hr | `HrUserMeta` (ADD/EDIT/REMOVE) | `.../DefaultHrUserMetaService.java:69`, `:84`, `:103` |
| now-hr | `HrGroup` (ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE) | `.../DefaultHrGroupService.java:79`, `:119`, `:141`, `:169`, `:181` |
| now-hr | `HrGroupMeta` (ADD/EDIT/REMOVE) | `.../DefaultHrGroupMetaService.java:67`, `:82`, `:100` |
| now-hr | `HrGroupUser` (REPRESENTATIVE_DEPT_CHANGE / FUTURE_RESERVED_RELATION_INVALIDATED) | `.../DefaultHrGroupUserService.java:192`, `:248` |
| now-share | `ShareGroup` (ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE) | `now-share/now-share-service-default/.../DefaultShareGroupService.java:57`, `:83`, `:104`, `:127`, `:139` |
| now-share | `ShareHistory` rollback → `HrUser` ROLLBACK | `.../DefaultShareHistoryService.java:90` → `DefaultRollbackEventInterService.java:30` |
| now-cms | `CmsContent` (ADD/EDIT/REMOVE) | `.../DefaultCmsContentService.java:195`, `:337`, `:412`, `:641` |
| now-cms | `CmsContentRevision` (ADD) | `.../DefaultCmsContentService.java:197` |
| now-cms | `CmsContentReview` (ADD) | `.../DefaultCmsContentService.java:647` |
| now-cms | `CmsContentTaxon` (ADD/EDIT) | `.../DefaultCmsContentTaxonService.java:258`, `:299` |
| now-cms | `CmsContentMediaRef` (ADD/EDIT) | `.../DefaultCmsContentMediaRefService.java:280`, `:363` |
| now-cms | `CmsContentBoard` (ADD/EDIT) | `.../DefaultCmsContentBoardService.java:170`, `:426` |
| now-cms | `CmsContentPubEvent` (ADD/EDIT/REMOVE) | `.../DefaultCmsContentPubEventService.java:315`, `:328`, `:345` |
| now-cms | `CmsWebhook` (ADD/EDIT/REMOVE) | `.../DefaultCmsWebhookService.java:229` |
| now-cms | `CmsWebhookEvent` (ADD/EDIT/REMOVE) | `.../DefaultCmsWebhookEventService.java:385`, `:404`, `:422` |
| now-cms | `CmsTaxon` (ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE) | `.../DefaultCmsTaxonService.java:74`, `:110`, `:128`, `:168`, `:180` |
| now-cms | `CmsRoute` (ADD/EDIT/REMOVE/PATH_CHANGE) | `.../DefaultCmsRouteService.java:208`, `:234`, `:256`, `:298` |
| now-cms | `CmsPreviewToken` (ADD/EDIT/REMOVE) | `.../DefaultCmsPreviewTokenService.java:106`, `:119`, `:136` |
| now-cms | `CmsBoard` (REMOVE/기타 type) | `.../DefaultCmsBoardService.java:126`, `:449` |
| now-ct | `CtClientUser` (ADD/EDIT/REMOVE) | `now-ct/now-ct-service-default/.../DefaultCtClientUserService.java:59`, `:72`, `:89` |
| now-ct | `CtClientUri` (ADD/EDIT/REMOVE) | `.../DefaultCtClientUriService.java:59`, `:72`, `:89` |
| now-ct | `CtClient` (ADD/EDIT/REMOVE) | `.../DefaultCtClientService.java:109`, `:122`, `:139` |
| now-corp | `CorpGroup` (ADD/EDIT/REMOVE/PATH_CHANGE/USE_YN_CHANGE) | `now-corp/now-corp-service-default/.../DefaultCorpGroupService.java:60`, `:84`, `:104`, `:131`, `:143` |
| now-corp | `CorpCompany` (ADD/EDIT/REMOVE) | `.../DefaultCorpCompanyService.java:59`, `:83`, `:101` |
| now-login | `LoginConfig` (ADD/EDIT/REMOVE) | `now-login/now-login-service-default/.../DefaultLoginConfigService.java:59`, `:75`, `:94` |

### 발행 경로에 대한 정적 확인
- 발행 구현체는 `SpringEventPublisher`이며 `ApplicationEventPublisher.publishEvent(event)`로 위임한다: `now-cm/now-cm-event-spring/src/main/java/com/nowone/cm/event/impl/SpringEventPublisher.java:8-20`.
- 발행 지점 대부분은 `@Transactional`이 선언된 서비스 공개 메서드 안에 있다(예: `DefaultAmEntityHashService.java:65,85,101`). `DefaultCmsContentService.review(...)`는 private 메서드지만 이를 호출하는 공개 메서드에 `@Transactional`이 선언돼 있다(`:361`, `:517`, `:531`, `:545`).
- 단, **트랜잭션 활성 여부와 커밋 스레드는 정적 확인만 했고 실행 검증하지 않았다**(§1 한계).

---

## 3) #182 리스너 구현체·빈 등록 대조 결과

### 3.1 리스너 구현 형태
- **최종 작업트리 기준** `AbstractEventListener`는 `ADD/EDIT/REMOVE`를 콜백으로 라우팅하는 기본 `on(E)`을 제공하고, `onAdded/onEdited/onRemoved`는 no-op이다: `now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEventListener.java:34-48`, `:58-83`.
  - 참고: 동시 변경 전(HEAD `46ed278`)에는 추상 클래스에 `on`이 없었고 `onAdded/onEdited/onRemoved`만 있었다. 따라서 **아래 concrete 리스너들은 모두 각자 `on(...)`을 오버라이드**하고 있으며, 현재는 추상 클래스 기본 구현도 존재하는 상태다.
- concrete 리스너 33개 전부 `public void on(...)` + `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Async` + `@Transactional(REQUIRES_NEW)` 패턴을 **각자 선언**한다(대표: `AmEntityHashEventListener.java:38-54`, `CmsContentEventListener.java:33-49`, `ShareGroupEventListener.java:34-48`). 추상 클래스의 기본 `on`에는 스프링 애노테이션이 없으므로(`AbstractEventListener.java:13-15` 주석), 이 애노테이션들은 각 구현체 선언에 의존한다.
- 예외적으로 캐시 무효화만 하는 리스너는 이력 기록을 하지 않는다(`AmPermSubjectEventListener.java:49-80`, `AmPermSubjectCondEventListener`).

### 3.2 빈 등록 대조표

**의도적 미등록(작업지시자 결정: 리스너는 필요에 따라 등록)**은 발행 지점이 있어도 대응 빈을 등록하지 않는 것이 결함이 아님을 뜻한다(§4).

등록 근거 파일은 모두 `now-mvc-server/now-admin-mvc-server/src/main/java/com/nowone/web/mvc/spring/config/` 하위다.
- `bean/AmBeanConfig.java`, `bean/HrBeanConfig.java`, `bean/ShareBeanConfig.java`, `bean/CmsBeanConfig.java`
- 그 외 `bean/PublicBeanConfig.java`, `bean/LoginBeanConfig.java`, `config/AdminBeanConfig.java`, `config/CommonBeanConfig.java`, `config/EventListenerConfig.java`에는 리스너 `@Bean`이 없다(`EventListenerConfig.java:1-6`는 빈 본문 없는 `@Configuration`).

| 도메인 | 리스너 (선언 근거) | 발행 지점 존재 | 빈 등록 | 판정 | 근거 파일:라인 |
| --- | --- | --- | --- | --- | --- |
| AM | `AmPermEventListener` (`.../AmPermEventListener.java:26`) | 있음(`AmPerm`) | 등록 | 정상 | `AmBeanConfig.java:55-59` |
| AM | `AmPermHashEventListener` (`:27`) | 있음 | 등록 | 정상 | `AmBeanConfig.java:61-67` |
| AM | `AmPermHashListEventListener` (`:26`) | 있음 | 등록 | 정상 | `AmBeanConfig.java:69-73` |
| AM | `AmPermSubjectEventListener` (`:16`) | 있음 | 등록 | 정상 | `AmBeanConfig.java:75-79` |
| AM | `AmPermSubjectCondEventListener` (`:15`) | 있음 | 등록 | 정상 | `AmBeanConfig.java:81-85` |
| AM | `AmResourceEventListener` (`:19`) | 있음 | 등록 | 정상 | `AmBeanConfig.java:87-95` |
| AM | `AmRoleEventListener` (`:26`) | 있음 | 등록 | 정상 | `AmBeanConfig.java:97-101` |
| AM | `AmRolePermEventListener` (`:28`) | 있음 | 등록 | 정상 | `AmBeanConfig.java:103-109` |
| AM | `AmRoleSubjectEventListener` (`:30`) | 있음 | 등록 | 정상(빈 메서드명 오타 `amRoleSbujectEventListener` 존재) | `AmBeanConfig.java:111-117` |
| AM | `AmEntityHashEventListener` (`:30`) | **있음** (`DefaultAmEntityHashService.java:78,94,113`) | **없음** | **의도적 미등록** | `AmBeanConfig.java` 전체에 import/`@Bean` 없음 |
| HR | `HrUserEventListener` (`.../HrUserEventListener.java:15`) | 있음 | 등록 | 정상 | `HrBeanConfig.java:40-47` |
| HR | `HrUserMetaEventListener` (`:19`) | 있음 | 등록 | 정상 | `HrBeanConfig.java:49-54` |
| HR | `HrGroupEventListener` (`:24`) | 있음 | 등록 | 정상 | `HrBeanConfig.java:56-62` |
| HR | `HrGroupMetaEventListener` (`:25`) | 있음 | 등록 | 정상 | `HrBeanConfig.java:64-70` |
| HR | `HrGroupUserEventListener` (`:14`) | **있음** (`DefaultHrGroupUserService.java:192,248`) | **없음** | **의도적 미등록** | `HrBeanConfig.java:18-21` import에 없고 `@Bean` 없음 |
| SHARE | `ShareGroupEventListener` (`:26`) | 있음 | 등록 | 정상 | `ShareBeanConfig.java:22-25` |
| SHARE | `ShareConfigEventListener` (`:25`) | **없음**(`ShareConfig.Event` 발행 호출 0건) | 등록 | 역방향 불일치(리스너만 존재) | `ShareBeanConfig.java:17-20` |
| CMS | `CmsBoardEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | `CmsBeanConfig.java` 전체 주석 처리 |
| CMS | `CmsContentEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | `CmsBeanConfig.java:12-20`(주석), 그 외 등록 없음 |
| CMS | `CmsContentBoardEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsContentMediaRefEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsContentPubEventEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsContentRevisionEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsContentReviewEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsContentTaxonEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsPreviewTokenEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsRouteEventListener` (`:25`) | 있음 | 없음(주석 처리) | **의도적 미등록** | `CmsBeanConfig.java:12-20`에서 `@Bean`/`new`가 블록 주석 안 |
| CMS | `CmsTaxonEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsWebhookEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CMS | `CmsWebhookEventEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CT | `CtClientEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | `bean/` 및 `config/` 전체에 `Ct*EventListener` `@Bean` 없음 |
| CT | `CtClientUriEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |
| CT | `CtClientUserEventListener` (`:25`) | 있음 | 없음 | **의도적 미등록** | 상동 |

### 3.3 리스너 클래스가 아예 없는 발행 도메인
| 도메인 | 발행 지점 | 리스너 클래스 | 판정 |
| --- | --- | --- | --- |
| CORP | `DefaultCorpGroupService.java:60,84,104,131,143`, `DefaultCorpCompanyService.java:59,83,101` | 없음(`now-corp`에 `AbstractEventListener` 상속 0건) | 리스너 미구현 |
| LOGIN | `DefaultLoginConfigService.java:59,75,94` | 없음(`now-login`에 `AbstractEventListener` 상속 0건) | 리스너 미구현 |

### 3.4 등록되지 않은 리스너의 의도성 근거
- **CMS**: `CmsBeanConfig.java`에 CMS 리스너 등록 블록이 **통째로 주석 처리**되어 있다(`:9-20`). 즉 "의도적으로 비활성" 흔적은 있으나, 그 결과 CMS 13개 리스너가 모두 미등록이다. 기존 문서도 동일 사실을 기록한다: `aiworks/tech/ai_anal.md:24-26`, `aiworks/plans/2026_11/task_m100_94_impl.md:32`.
- **AM `AmEntityHashEventListener`**: `AmBeanConfig`는 다른 9개 AM 리스너를 등록하며, `AmPermHashEventListener`/`AmResourceEventListener`와 달리 이 리스너는 미등록이다. 설정에 이유를 설명하는 주석은 없지만, #182 종결 코멘트는 이 사례를 의도적 미등록으로 명시했다.
- **HR `HrGroupUserEventListener`**: `HrBeanConfig`가 나머지 4개 HR 리스너를 등록하지만 이 리스너는 미등록이다. 관련 단위 테스트는 존재한다(`now-hr/.../HrGroupUserEventListenerTest.java:21-30`). 설정에 주석은 없지만, #182 종결 결정에 따른 의도적 미등록이다.
- **CT**: `now-ct`에는 `*BeanConfig` 자체가 없고, 서버의 다른 config에도 CT 리스너 등록이 없다. CT 도메인은 서버 의존성에는 포함된다(`now-mvc-server/now-admin-mvc-server/build.gradle`의 `:now-ct:now-ct-service-default`). 이 서버에서의 미등록은 #182 종결 결정에 따른 의도적 미등록이다.
- **SHARE `ShareConfigEventListener`**: 반대로 리스너는 등록됐지만 `ShareConfig.Event` 발행 지점이 저장소 전체에 없다. 발행 기능 미구현 상태(추정).

---

## 4) #182 종결 결정과 등록 대조 요약 (코드 변경 없음)

2026-12-05 정정: [#182 종결 코멘트](https://github.com/NowOne/now-msa/issues/182#issuecomment-7425852368)(2026-12-04 UTC / 2026-12-05 KST)에 따라 종전 P0/P1/P2 결함 판정과 등록 보완 권고를 폐기한다.

| 판정 | 대상 | 근거 | 종결 처리 |
| --- | --- | --- | --- |
| 의도적 미등록 | `AmEntityHashEventListener` | 발행 3곳 존재(`DefaultAmEntityHashService.java:78,94,113`) + 미등록 | 빈 등록은 변경하지 않는다. 기존 `ctx` null 위험의 구현 상태는 §5 참조. |
| 의도적 미등록 | `HrGroupUserEventListener` | 발행 2곳 존재(`DefaultHrGroupUserService.java:192,248`) + 미등록 | 이 리스너를 통한 대표부서 변경/미래예약 무효화 이력은 기록되지 않는다. 이 리스너는 `ctx`를 쓰지 않는다. |
| 의도적 미등록 | CMS 13개 리스너 | 발행 다수 + `CmsBeanConfig` 전체 주석 | 이 리스너들을 통한 CMS 이력 기록은 비활성이다. 종전 `CmsContentEventListener` P0 표기(`aiworks/tech/ai_anal.md:24`)는 역사적 기록이다. |
| 의도적 미등록 | CT 3개 리스너 | 발행 3종 존재 + 미등록 | 현재 관리자 서버 빈 등록은 변경하지 않는다. |
| 정보 | CORP / LOGIN | 발행 존재 + 리스너 클래스 없음 | "등록 누락"이 아니라 "리스너 미구현". 이력 요구사항 유무부터 확인. |
| 정보 | SHARE `ShareConfigEventListener` | 등록됨 + 발행 없음 | 역방향 불일치는 정적 관찰로 보존하되 #182 종결 결정상 검토 대상이 아니다. |

> 빈 등록은 런타임 이력 기록 유무를 바꾼다. 현재 등록 상태를 결함으로 보지 않으며 보완 작업은 수행하지 않는다. 도메인 요구가 바뀔 때만 별도 승인으로 다룬다.

---

## 5) #183 컨텍스트 조회·null 검사 지점

**2026-12-05 상태: 이번 #183 작업에서 이력 컨텍스트 null 참조를 구현상 해소했다.** `DefaultEventHistoryService`와 AM `AmEntityHashEventListener`, HR `HrGroupEventListener`·`HrGroupMetaEventListener`·`HrUserMetaEventListener` 네 곳에서 `ctxOrSystem()`과 `nextRequestSeq()`를 사용한다. 격리 Spring 컨텍스트는 미구축이며 리스너 회귀 테스트는 미실행이다. 아래 표는 수정 전 감사 근거이며, §5.4의 나머지 소비처에는 이 결론을 적용하지 않는다.

### 5.1 기준 구현: `DefaultEventHistoryService`
파일: `now-inter/common-impl/src/main/java/com/nowone/common/service/impl/DefaultEventHistoryService.java`

| 항목 | 내용 | 근거 |
| --- | --- | --- |
| (a) 요청 컨텍스트 조회 | `CmRequestContext ctx = CmScopedHelper.ctx();` — **null 검사 없음** | `:32` |
| (a) null 역참조 | `ctx.getCompOid()`, `ctx.getSessionId()`, `ctx.getRequestId()`를 빌더에서 바로 호출 | `:58-60` |
| (b) 요청 시퀀스 하드코딩 | `int requestSeq = 1; // nextRequestSeq();` | `:52` |
| (c) 비동기 경로 | 이 클래스 자체에는 `@Async` 없음. 단, 호출자 리스너들이 `@Async`다(§6) | `:14`(`@Service`), `:27-76` |
| 저장 호출 | `shareEventHistoryInterService.addEvent(historyDTO)` | `:76` |

### 5.2 리스너 내부의 동일 패턴 (직접 `ShareEventHistoryInterService` 사용)
| 파일:라인 (ctx 조회) | null 역참조 | requestSeq 하드코딩 | 비고 |
| --- | --- | --- | --- |
| `now-am/.../AmEntityHashEventListener.java:64` | `:90` `ctx.getSessionId()`, `:91` `ctx.getRequestId()` | `:84` | `@Async`+`AFTER_COMMIT`+`REQUIRES_NEW` (`:39-41`) |
| `now-hr/.../HrGroupEventListener.java:73` | `:99-100` | `:93` | `@Async` (`:42-44`) |
| `now-hr/.../HrGroupMetaEventListener.java:100` | `:135-136` | `:129` | `@Async` (`:43-45`) |
| `now-hr/.../HrUserMetaEventListener.java:60` | `:95-96` | `:89` | `@Async` (`:31-33`) |

> 위 4개 리스너는 `DefaultEventHistoryService`를 거치지 않고 `ShareEventHistoryInterService`에 직접 이력을 넣는다. 따라서 같은 null 위험이 **2벌**로 존재한다.

### 5.3 `CmScopedHelper.ctx()` / `CmRequestContext`의 null 가능성
- `CmScopedHelper.ctx()`는 `CTX.isBound()`가 거짓이면 **명시적으로 `null`을 반환**한다: `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/context/CmScopedHelper.java:9-15`.
- `CmRequestContext`의 `sessionId`, `compOid`는 생성자 인자 그대로 보관하며 null 허용이다: `CmRequestContext.java:17-51`.
- 공식 계약 문서도 `ctx()`가 null을 반환하며 역참조 시 NPE가 발생한다고 명시한다: `docs/architecture/multi-tenant.md:254-269`.

### 5.4 null 검사 없이 컨텍스트를 소비하는 다른 지점
| 소비처 | 내용 | 근거 |
| --- | --- | --- |
| `AmEntityHashEventListener.addEventHistory` | `ctx.getSessionId()/getRequestId()` | `now-am/.../AmEntityHashEventListener.java:64,90-91` |
| `HrGroupEventListener.addEventHistory` | 상동 | `now-hr/.../HrGroupEventListener.java:73,99-100` |
| `HrGroupMetaEventListener.addEventHistory` | 상동 | `now-hr/.../HrGroupMetaEventListener.java:100,135-136` |
| `HrUserMetaEventListener.addEventHistory` | 상동 | `now-hr/.../HrUserMetaEventListener.java:60,95-96` |
| `DefaultEventHistoryService.add` | `ctx` 3개 필드 역참조 | `now-inter/.../DefaultEventHistoryService.java:32,58-60` |
| `DefaultHrGroupInterService` | `CmScopedHelper.ctx().getCompOid()` 즉시 역참조 | `now-hr/now-hr-inter-default/.../DefaultHrGroupInterService.java:132` |
| `DefaultShareModelInterService` | `CmScopedHelper.ctx().getCompOid()` 즉시 역참조 | `now-share/now-share-inter-default/.../DefaultShareModelInterService.java:53` |
| `DefaultLoginHttpAction` | `CmScopedHelper.ctx().setSchemaId(...)` 즉시 역참조 | `now-inter/web-common-impl/.../DefaultLoginHttpAction.java:201` |
| `SecurityAuthenticationProvider` | `CmScopedHelper.ctx().setSchemaId(...)` 즉시 역참조 | `now-inter/security-impl/.../SecurityAuthenticationProvider.java:260` |
| `SchemaCurrentTenantIdentifierResolver` | `ctx == null` **검사 후** 기본 스키마 폴백(올바른 예) | `now-cm/now-cm-multi-tenant/.../SchemaCurrentTenantIdentifierResolver.java:39-42` |

> 참고: `docs/architecture/multi-tenant.md:262`는 `DefaultAmModelInterService.java:60`을 null 미검사 지점으로 적고 있으나, 현재 코드 `:58-65`에는 `ctx()` 호출이 없다(문서 드리프트, §8).

---

## 6) #183 컨텍스트 없이 실행될 수 있는 경로

아래의 NPE 결과는 감사 당시 경로의 추정이다. #183의 다섯 이력 경로는 미바인딩이면 합성 컨텍스트로 폴백하지만, 실제 커밋·비동기 실행 순서와 전파는 미검증이다.

### 6.1 구조적 원인
1. 요청 컨텍스트는 서블릿 필터에서만 바인딩된다: `CmRequestContextFilter.java:47`의 `ScopedValue.where(CmScopedHelper.CTX, cmCtx).call(...)`. 제외 URL은 필터를 그냥 통과한다(`:25-29`).
2. 모든 리스너 메서드가 `@Async` + `@TransactionalEventListener(phase = AFTER_COMMIT)` + `@Transactional(REQUIRES_NEW)`다(대표: `AmEntityHashEventListener.java:39-41`).
3. `@Async` 실행기는 `CmRequestContextTaskDecorator`를 붙인다: `now-mvc-server/.../config/AsyncConfig.java:14-25`.
4. TaskDecorator는 **제출 시점에 컨텍스트를 캡처**하고, 없으면 원본 task를 그대로 실행한다: `CmRequestContextTaskDecorator.java:18`, `:23`, `:36-40`.
   - 즉 `@Async` 제출 시점에 `CTX`가 바인딩돼 있지 않으면 워커 스레드에서도 `ctx()`는 `null`이다.

### 6.2 컨텍스트가 없을 수 있는 구체 경로
| 경로 | 근거 | 결과(추정) |
| --- | --- | --- |
| 요청 스레드 밖에서 발행(스케줄러/배치/워커/애플리케이션 시작/테스트) | `CmsContentPubEventWorker.java:42-51`은 스케줄러에서 **새 컨텍스트를 명시적으로 바인딩**하지만 `sessionId=null`로 만든다(`:48-49`). 다른 워커/배치는 바인딩 근거 없음. | `ctx` 자체는 바인딩될 수 있으나 `sessionId`가 null. 바인딩이 없는 경로는 `ctx == null` → NPE. |
| `@Async` 제출 스레드에 컨텍스트가 없는 경우 | `CmRequestContextTaskDecorator.java:18,23` | 워커에서 `ctx()` null → `DefaultEventHistoryService:58-60` 또는 리스너 `:90-91` 등에서 NPE. |
| `AFTER_COMMIT` 콜백이 요청 스레드/스코프 밖에서 실행되는 경우 | `@TransactionalEventListener(AFTER_COMMIT)` (`AmEntityHashEventListener.java:41`) + 필터 스코프(`CmRequestContextFilter.java:47-50`) | 커밋 완료 콜백 시점에 ScopedValue 바인딩이 이미 해제됐다면 `@Async` 제출 시 ctx 캡처 실패 → NPE. **실제 커밋 스레드/스코프는 실행 검증 필요.** |
| 트랜잭션 없이 발행 | Spring 문서: `@TransactionalEventListener`는 진행 중 트랜잭션이 없으면 호출되지 않음(`fallbackExecution` 기본 false) | 리스너 미호출(이력 유실). 발행 지점은 대부분 `@Transactional`이나 런타임 검증 필요. |
| 테스트에서 리스너 직접 호출 | `HrGroupUserEventListenerTest.java:30` 등은 리스너를 직접 `new`로 생성 | 컨텍스트/커밋/빈 등록을 검증하지 못한다(§7). |

> `@Async`와 `@TransactionalEventListener`가 같은 메서드에 있을 때의 실제 프록시/제출 순서는 정적으로 단정하지 않았다. 이 조합은 "AFTER_COMMIT 콜백 스레드에서 `@Async` 제출"로 해석하는 것이 자연스럽지만, **실행 프로파일별로 확인 필요**(§8).

---

## 7) 후속 태스크 분리 제안 (#182 / #183)

전제: 이 감사는 **정적**이며, 아래 검증은 별도 태스크에서 수행해야 한다. 리스너를 직접 `new`로 호출하는 기존 단위 테스트(`HrGroupUserEventListenerTest`, `AmRoleEventListenerTest` 등)는 다음을 증명하지 못한다.
- 빈이 실제로 등록됐는지
- `@TransactionalEventListener`가 커밋 시점에 호출되는지
- `@Async` 스레드에 컨텍스트가 전파되는지

### 7.1 #182 감사 당시의 검증 제안 — 종결로 미추진

다음은 원 감사의 검증 관점을 보존한 것으로 현재의 등록 보완 권고가 아니다. #182는 필요 기반 등록 원칙으로 종결됐다.
1. **격리 Spring 컨텍스트 테스트**: `now-admin-mvc-server`의 실제 `@Configuration`(`AmBeanConfig`, `HrBeanConfig`, `ShareBeanConfig`, `CmsBeanConfig`)을 로드해 `ApplicationContext.getBeansOfType(EventListener.class)`로 등록 목록을 단언한다.
   - 정적 기준선: 33개 중 15개(AM 9 + HR 4 + SHARE 2) 등록, 18개(AM 1 + HR 1 + CMS 13 + CT 3)는 의도적 미등록.
2. **단일 스키마 DB + 실제 트랜잭션**: H2 단일 스키마에서 서비스 공개 메서드를 호출해 `@Transactional` 커밋 후 `ShareHistory` row가 실제로 insert 되는지 확인한다. 리스너 직접 호출로는 등록·커밋 연동이 증명되지 않는다.
3. **비동기 대기**: `@Async` 완료를 기다리는 동기화 장치(예: Awaitility/CountDownLatch)를 사용해 워커 스레드까지 검증한다.
4. **회귀 방지 관점**: 향후 별도 승인된 요구가 있다면 도메인에서 의도한 등록·미등록 목록을 검증한다. 모든 발행 이벤트에 대응 빈을 강제하지 않는다.

### 7.2 #183 전용 태스크(컨텍스트 의존 검증)
1. **컨텍스트 유/무 매트릭스**: 동일 이벤트를 (a) 필터가 바인딩한 요청 스레드, (b) 바인딩 없는 스레드, (c) `sessionId=null` 워커 컨텍스트에서 각각 발행해 `DefaultEventHistoryService` 및 4개 리스너의 동작을 비교한다.
2. **AFTER_COMMIT 스레드 측정**: 커밋 콜백과 `@Async` 제출 스레드에서 `CmScopedHelper.CTX.isBound()`를 로깅해 실제 전파 여부를 확인한다.
3. **정책 선택지는 태스크에서 결정**: 아래 선택지와 영향만 정리하며, 이 감사에서는 정책을 정하지 않는다.
   - (A) 무시(skip): 컨텍스트 없으면 이력 기록 생략 → 유실, NPE 없음. 감사 추적 공백.
   - (B) 기본값 대체: `sessionId`/`compOid`를 null 또는 `"SYSTEM"`으로 대체 → 기록은 남지만 행위자 추적 불가, 스키마 오귀속 위험.
   - (C) 명시적 실패: 예외 발생 → 데이터 변경 롤백/재시도 정책과 충돌 가능, 운영 가시성은 높음.
   - (D) 컨텍스트 강제 전파: 모든 진입점(워커/배치/테스트)에서 명시적 바인딩 → 가장 안전하지만 진입점 누락 시 재발.
4. **요청 시퀀스**: `requestSeq=1` 하드코딩(`DefaultEventHistoryService.java:52` 외 4곳)이 실제 요구사항인지 확인. 요구사항이 "요청 내 순번"이라면 별도 시퀀스 저장소/채번 설계가 필요하다.

**#183 반영 결과:** 부재 시 기본 식별자로 저장을 계속하는 정책과 컨텍스트 단위 채번을 채택했다. 위 발행 매트릭스와 커밋·비동기 스레드 측정은 미실행이다.

### 7.3 분리 원칙
- #182의 "빈 등록/커밋 연동"과 #183의 "컨텍스트/스레드 경계"는 구분한다. #182는 현재 등록을 결함으로 보지 않고 종결했고, #183은 빈 등록과 무관하게 이력 컨텍스트 정책을 적용했다.

---

## 8) 미해결·확인 필요 항목

| # | 항목 | 상태 | 근거/메모 |
| --- | --- | --- | --- |
| 1 | 실제 커밋 스레드와 `ScopedValue` 바인딩 유지 여부 | **확인 필요** | `CmRequestContextFilter.java:47-50` + `@TransactionalEventListener(AFTER_COMMIT)` 조합의 런타임 동작 미검증 |
| 2 | `@Async` + `@TransactionalEventListener` 동시 사용 시 프록시/제출 순서 | **확인 필요** | 33개 리스너 공통 패턴. 실제 컨텍스트 캡처 시점 측정 필요 |
| 3 | `@Transactional`이 실제로 활성인 발행 지점 전수 | **부분 확인** | 대표 지점만 정적 확인. `fallbackExecution=false`이므로 미활성 시 리스너 미호출 |
| 4 | CT 리스너 미등록이 의도인지 | **의도적 미등록** | `now-ct`에 `*BeanConfig` 없음. #182 종결 결정(현재 서버 기준) |
| 5 | CORP/LOGIN 리스너 미구현이 의도인지 | **확인 필요** | 발행은 있으나 `AbstractEventListener` 상속 0건 |
| 6 | `ShareConfigEventListener`의 발행 기능 부재 | **#182 검토 대상 아님** | 리스너만 등록, `ShareConfig.Event` 발행 0건 |
| 7 | CMS 리스너 13개 전면 비활성의 정책적 의도 | **의도적 미등록** | `CmsBeanConfig.java:9-20` 전체 주석. 기존 문서는 P0로 지적했으나(`aiworks/tech/ai_anal.md:24`) #182 종결 결정으로 정정 |
| 8 | `DefaultAmModelInterService:60` ctx 미검사 문서 기재 | **문서 드리프트** | 현재 `:58-65`에 `ctx()` 호출 없음. `docs/architecture/multi-tenant.md:262` 갱신 필요 |
| 9 | `now-cm-gen/source/**`의 별도 MVC 서버가 실제 배포되는지 | **확인 필요** | `settings.gradle` 미포함. 포함 시 CMS/CT 등록 판정이 달라질 수 있음 |
| 10 | `requestSeq=1` 하드코딩 | **#183에서 대체** | 감사 당시 `DefaultEventHistoryService.java:52`, `AmEntityHashEventListener.java:84`, `HrUserMetaEventListener.java:89`, `HrGroupMetaEventListener.java:129`, `HrGroupEventListener.java:93`. 변경 후 바인딩 컨텍스트 단위 증가, 미바인딩 건별 1 |
| 11 | `HrGroupUserEventListener`는 `ctx`를 쓰지 않음 | 확인됨 | `HrGroupUserEventListener.java:34-91` — `actorUserOid`를 event `params`에서 읽음. 등록 시 #183 NPE 영향 없음 |
| 12 | 빈 메서드명 오타 `amRoleSbujectEventListener` | 확인됨(경미) | `AmBeanConfig.java:112` — 빈 이름만 오타, 등록 자체는 정상 |
| 13 | 감사 중 타 레인의 미커밋 변경 | **인지/미개입** | `git diff` 대상: `now-cm-event/build.gradle`, `AbstractEvent.java`, `AbstractEventListener.java`. 이 감사는 해당 변경을 수정하지 않았고, `AbstractEventListener.on` 기본 구현 반영(§3.1)만 문서에 반영했다 |
| 14 | `AbstractEventListener` 기본 `on()`과 concrete 오버라이드의 관계 | 확인됨(구조) | 추상 기본 `on`에는 `@Async`/`@Transactional`/`@TransactionalEventListener`가 없다(`AbstractEventListener.java:13-15`). 실제 등록될 리스너는 각자 오버라이드한 메서드의 애노테이션으로 동작 |

---

## 부록: 감사에서 사용한 핵심 명령/검색
- `.publish(` 호출 전수 검색(테스트 제외).
- `extends AbstractEventListener` 전수 검색(33건).
- `*BeanConfig.java` 및 `config/*Config.java`의 `EventListener` 등록 검색.
- `CmScopedHelper.ctx()`, `requestSeq`, `@Async`, `@TransactionalEventListener` 검색.

문서 끝.
