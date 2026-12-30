I have a complete analysis. Here is my assessment.

## 결론 요약

**구조 자체는 AI가 다루기 좋은 형태입니다** (14모듈 레이어 분리, 일관된 명명, 프레임워크 추상화 활용). 하지만 **생성 결과가 "부분 생성" 상태이며, 확정적 결함(bug)이 다수** 존재합니다. 즉 "구조는 좋은데 채워지지 않았다" 상태입니다.

---

## 1. 잘 된 부분 (유지할 것)

| 항목 | 평가 |
|---|---|
| 14모듈 레이어 분리 (cmm → persistence → service → graphql → webmvc) | ✅ 매우 좋음. AI가 "어디에 뭘 넣는지" 판단하기 명확 |
| `X` 인터페이스 + `DefaultX` 구현 패턴 | ✅ 표준. 파생 코드 생성에 적합 |
| `CmsContent` DTO 클래스 내 `Event/Id/DTO/Input/Request/Response` 중첩 | ✅ 엔티티 1개 = 파일 1개로 대응. AI 변경 시 영향 범위 파악 용이 |
| 추상 클래스 기반 (`AbstractCmService`, `AbstractJPAAdapter`, `AbstractBaseQueryGqlController`) | ✅ 보일러plate 제거. AI가 override만 작성 |
| GraphQL 게이트 패턴 (`CmsContentQueryGate.INSTANCE`) | ✅ 명확 |
| `docs/db/dbml/cms.dbml`을 SSOT로 두는 구조 | ✅ AI가 스펙→코드 동기화에 사용 가능 |

---

## 2. 확정적 결함 (즉시 수정 필요)

### 🔴 P0-1. `CmsContentEventListener`가 Bean으로 등록되지 않음 — **이벤트 이력 영구히 유실**

`CmsContentEventListener`는 `@Component`/`@Service`/`@Configuration`注解이 **하나도 없습니다**. `@TransactionalEventListener`는 Spring이 관리하는 Bean의 메서드여야 동작하므로, 현재는 **리스너가 존재하지 않는 것과 동일**합니다.

→ `DefaultCmsContentService.add/edit/remove`이 발행한 `CmsContent.Event`는 아무도 받지 않습니다. GLOSSARY.md §3.2의 "`Cms*Event` → `now-share.ShareHistory`" 규약이 **완전히 깨져 있습니다.**

### 🔴 P0-2. `EventPublisher` null 체크가 상수를 죽이고 있음

```java
// DefaultCmsContentService
if (eventPublisher != null) {   // ← 생성자 주입인데 null 검사?
    eventPublisher.publish(...);
}
```
생성자 주입이므로 `eventPublisher`는 절대 null이 아닙니다. 이 null 체크는 "Bean이 없어서 null일 수 있다"는 잘못된 방어이며, **P0-1의 symptom을 가린 것**입니다. `EventPublisher` 구현 Bean 자체가 `now-cms-webmvc-server`에 없습니다.

### 🔴 P0-3. `CmsContentJPAdapterRepository.edit()`가 `itemStatus`/`loginOid`를 유실

`updateToEntity()`는 `itemStatus`를 체크하지만 `loginOid`는 아예 처리하지 않습니다. 또한 `AbstractEntity.setItemStatus()`는 `CmConst.ItemStatus.isExist()` 검증이 있어 임의 값이 무시됩니다.

### 🟠 P1-1. `convertToDTO()`가 `itemStatus`·`loginOid`를 누락

```java
return CmsContent.DTO.builder()
        .oid(...)....updateTime(entity.getUpdateTime())
        .build();   // ← itemStatus, loginOid 빠짐
```
Entity→DTO 변환 시 `itemStatus`가 null이 됩니다. soft delete(`itemStatus=DISABLED/TRASHED/DELETED`) 정책이 **조회 결과에서 사라집니다.** GLOSSARY.md §7의 "소프트 삭제, hard delete 금지" 규약 위반.

### 🟠 P1-2. `CmsContentEntity`에 `login_oid` 컬럼이 없음

`AbstractEntity` → `AbstractEditEntity`가 `loginOid`를 가지고 있는지 DBML과 대조 필요. `now_cms_cnt` DBML에 `login_oid`가 **없는데** `CmmDTO.DTO`는 `loginOid`를 필드로 가집니다 — DTO/Entity/DBML 3자 불일치.

### 🟠 P1-3. `CmsContentRestRepository.getServiceName()` 경로 규칙 위반

```java
return "/rs_repository/" + value + "CmsContent";
```
REST Controller는 `/rs_repository/addCmsContent` 형태입니다. `value`에 `add`/`list`/`get` 등 오퍼레이션명이 들어가는 컨벤션인지 확인 필요 — 이게框架의 `AbstractRestRepository` 계약에 어긋나면 전체 REST 어댑터가 404를 냅니다.

### 🟠 P1-4. `CmsContentRestRepository`가 `@Service` + `CmsContentRepository` 구현 → **JPA 어댑터와 이중 Bean 충돌**

둘 다 `implements CmsContentRepository`이며 `@Repository`/`@Service`로 등록됩니다. `now-cms-webmvc-server`에는 JPA 어댑터만 들어오므로 지금은 충돌하지 않지만, `now-cms-persistence-rest`를 추가하면 `NoUniqueBeanDefinitionException`입니다.

### 🟠 P1-5. `DefaultCmsContentService.remove()` — `get()`이 2번 호출됨

```java
CmsContent.DTO beforeDTO = get(dto.getOid());  // DB 조회 1
CmsContent.DTO savedDTO = super.remove(dto);  // 내부에서 또 조회
```

### 🟡 P2-1. `CmsContentEventListener`가 `now-share` 연동契約을 문서화하지 않음

GLOSSARY.md는 `ShareEventHistoryInterService.add(event)`를 요구하는데, 리스너는 `EventHistoryService`만 호출합니다. `now-share` 모듈 연동 누락.

---

## 3. 구조적 공백 (생성 미완료)

**DBML 13개 테이블 중 실제 구현된 것은 1개(`now_cms_cnt`)뿐입니다.**

| DBML 테이블 | DTO/Entity | 비고 |
|---|---|---|
| `now_cms_cnt` | ✅ CmsContent | 유일하게 구현 |
| `now_cms_cnt_rev` | ❌ | contentrevision.graphqls만 존재 |
| `now_cms_cnt_pub_evt` | ❌ | |
| `now_cms_route` | ❌ | |
| `now_cms_preview_token` | ❌ | |
| `now_cms_cnt_media_ref` | ❌ | GLOSSARY.md OQ-CMS-001 |
| `now_cms_taxon` / `now_cms_cnt_taxon` | ❌ | |
| `now_cms_webhook` / `now_cms_webhook_event` | ❌ | |
| `now_cms_content_review` | ❌ | |
| `now_cms_board` / `now_cms_cnt_board` | ❌ | |

**빈 모듈 3개:**
- `now-cms-inter` — 소스 0개 (GLOSSARY.md는 7종 InterService 명시)
- `now-cms-inter-default` — 소스 0개
- `now-cms-webmvc` — 소스 0개

**부족한 파일:**
- `CmsConst`, `CmsContentStatusType` enum (GLOSSARY.md §4가 `now-cms-cmm`에 있다고 명시) → 현재 `CmsContent`가 `CmConst`를 직접 참조
- `now_cms_cnt` 테이블 DDL 없음 (`db-schema.sql`은 `bds_user` 계열만 — CMS 무관)
- `now-cms-webmvc-server`에 graphqls 스키마 리소스 없음 (`now-cm-webmvc-boot` 경로도 실재하지 않음). 스키마는 `now-admin-mvc-server`에 있음 → **now-cms 단독 서버는 GraphQL 스키마 없이 기동됨**
- `now-cms-service-default`에 Validator 없음 (`now-hr`는 `HrUserValidator` 보유)
- `now-cms-service-default`에 `@Scheduled` Worker 없음 (예약 발행이 핵심 기능인데)

---

## 4. AI 친화성 저해 요소

| 문제 | 영향 |
|---|---|
| `// 추가 ====` 주석이 전 파일에 남아 있음 | AI가 "여기에 뭘 추가하지?"와 혼란. 의도는 "추가 영역 표시"로 보임 |
| 생성일 스탬프가 모든 파일 헤더에 박혀 있음 | AI가 파일을 새로 생성할 때 헤더 규칙을 추론해야 함 |
| `now-cms-webmvc-server`가 컴파일되지만 GraphQL 스키마 부재 | AI가 "기동 테스트"를 해도 스키마 로딩 실패 |
| dead code 다수 (`// @Slf4j`, `QueryDslConfig`의 주석 블록, `CmsContentEntity`의 `@AllArgsConstructor` 14인자) | AI가 쓸데없는 패턴을 학습 |
| `Request`/`RequestInput`/`Response`/`ResponseInput` 4종이 RSocket용인데 RSocket 어댑터 없음 | AI가 쓰지 않는 API를 유지보수 대상으로 인식 |

---

## 5. 권장 작업 순서

**Phase 1 — 확정 결함 수정 (저위험, 즉시)**
1. `CmsContentEventListener`에 `@Component` 부여 + `EventPublisher` 구현 Bean 등록 + null 체크 제거
2. `convertToDTO()`에 `itemStatus`/`loginOid` 복원, `updateToEntity()`에 `loginOid` 처리
3. `CmsContentEntity` ↔ DBML ↔ DTO 필드 3자 대조 정합화
4. `CmsContentRestRepository.getServiceName()` 경로 계약 검증

**Phase 2 — 빈 모듈 채우기**
5. `now-cms-cmm`에 `CmsConst`, `CmsContentStatusType` enum 추가 (status 필드를 String → enum 타입으로)
6. `now-cms-inter` / `now-cms-inter-default`에 7종 InterService 구현
7. `now-cms-webmvc-server`에 graphqls 스키마 및 `now_cms_cnt` DDL 추가

**Phase 3 — 나머지 12개 테이블 확장**
8. `CmsContentRevision` → `CmsContentPubEvent` → `CmsRoute` → ... 순서로 세中图 생성9. 각 엔티티마다 Validator / Worker / 상태전이 테스트 추가

**Phase 4 — 정리**
10. `// 추가 ====` 주석 제거 (또는 의미 있는 TODO로 교체)
11. 사용 안 하는 `Request`/`RequestInput`/`Response`/`ResponseInput` 제거 또는 RSocket 어댑터 구현

---

**한 가지 확인이 필요합니다.** 작업지시자 승인 규칙에 따라 수정은 별도 이슈로 등록해야 합니다. Phase 1의 P0 항목(`CmsContentEventListener` Bean 미등록, `EventPublisher` 미주입)은 "도메인 이벤트 이력이100% 유실되는" 상태이므로 우선 처리 대상으로 볼 수 있습니다.

Phase 1만 진행할지, 전체 4단계를 한 번에 계획서 작성할지 알려주시면 이슈 등록 → 브랜치 → 수행계획서 순으로 진행하겠습니다.