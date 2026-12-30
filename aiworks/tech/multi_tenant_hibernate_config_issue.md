# 멀티테넌트(Schema-per-Tenant) Hibernate 설정 결함 — 기록 및 해결책

- 작성일: 2026-11-08 / 기록자: AI(에이전트) / 관련 작업: #101(`[CMS] 예약 발행·발행 이벤트 워커 구현`)
- 상태: **코드·설정 변경 없음. 기록만 남김.** 실제 수정은 별도 이슈로 분리한다.
- 작업지시자 결정(2026-11-08): **멀티테넌트 이슈는 기록만 해놓고, 앞으로의 검증은 단일 인스턴스(단일 스키마)인 것처럼 수행한다.**
- 작업지시자 결정(2026-11-09): **기본값은 단일 스키마다.** 멀티테넌트 지원은 공통 인프라가 투명하게 처리하며, 도메인 코드는 이를 의식하지 않는다. 빈 스키마 맵은 결함이 아니다. `compOid`는 업무 조건 또는 inter service 로컬 캐시 키 구분자로만 사용한다. (규칙 SSOT: `docs/architecture/multi-tenant.md`)

## 1. 결함 요약

| 항목 | 내용 |
| --- | --- |
| 결함 | `spring.jpa.properties.hibernate.multi_tenant_connection_provider` 에 **resolver 클래스**(`com.nowone.cm.tenant.SchemaCurrentTenantIdentifierResolver`)가 지정되어 있다. provider 용도는 `com.nowone.cm.tenant.SchemaMultiTenantConnectionProvider` 다 |
| 부수 결함 | 두 클래스 모두 **no-arg 생성자가 없다**(resolver: `(Map)`/`(String, Map)`, provider: `(DataSource)`). Hibernate 는 클래스명으로 지정하면 직접 인스턴스화하므로 no-arg 가 필요하다 → 현 설정은 해석/기동 자체가 불가능 |
| 발생 범위 | `now-cms/now-cms-webmvc-server/src/main/resources/application.yml:96`, `now-mvc-server/now-admin-mvc-server/src/main/resources/application.yml:133`, `now-sync`·`now-am`·`now-cm-gen/project_template` 의 동일 패턴(총 5~6곳) |
| 매핑 원천 | `now_corp_schema` 테이블(`comp_oid` → `schema_id`)이 회사→스키마의 유일한 원천. `now-cm-multi-tenant` 는 공통 라이브러리라 `now-corp` 를 의존할 수 없음 → **호스트 앱이 맵을 만들어 주입**해야 한다 |
| 미매핑 동작 | `SchemaCurrentTenantIdentifierResolver.toSchemaId` 는 맵 미등록 시 원본 id 를 스키마명으로 반환 → 존재하지 않는 스키마 전환 시도 → 런타임 실패(기본 스키마 폴백 아님) |
| 참조 규칙 | `docs/architecture/multi-tenant.md` (Schema-per-Tenant, `comp_oid` 는 격리 조건이 아님), `now-cms/GLOSSARY.md` §5.3.5(워커의 테넌트 Schema 선택) |

## 2. 해결책 (3계층)

### ① 서버 설정 — 빈 이름으로 지정
```yaml
spring:
  jpa:
    properties:
      hibernate:
        multi_tenancy: SCHEMA
        tenant_identifier_resolver: schemaCurrentTenantIdentifierResolver        # 빈 이름
        multi_tenant_connection_provider: schemaMultiTenantConnectionProvider   # 빈 이름
```
Hibernate 는 **bean 이름으로도** 지정할 수 있다. 빈 이름 지정으로 no-arg 강제 문제가 사라지고 ②의 생성자 주입이 가능해진다.

### ② 공통 라이브러리 — 빈 등록 (`now-cm-multi-tenant` 에 `@Configuration` 1개 신설)
```java
@Configuration
public class CmSchemaMultiTenantConfig {

    /** 스키마 테넌트 연결 제공자. DataSource 을 주입받아 실제 스키마 전환을 수행한다. */
    @Bean
    public MultiTenantConnectionProvider<String> schemaMultiTenantConnectionProvider(DataSource dataSource) {
        return new SchemaMultiTenantConnectionProvider(dataSource);
    }

    /** 회사 OID → 스키마 ID 맵을 주입받아 테넌트 식별자를 해석한다. */
    @Bean
    public CurrentTenantIdentifierResolver<String> schemaCurrentTenantIdentifierResolver(
            @Qualifier("tenantSchemaMap") Map<String, String> tenantSchemaMap,
            @Value("${now.tenant.default-schema:}") String defaultSchema) {
        return new SchemaCurrentTenantIdentifierResolver(defaultSchema, tenantSchemaMap);
    }
}
```
`now-cm-multi-tenant` 는 `hibernate-core` + `spring-context` 만 의존하므로 `DataSource`(`javax.sql`) 추가 의존은 필요 없다.

### ③ 회사→스키마 맵 제공 (호스트 앱 책임)

| 방식 | 내용 | 장단점 |
| --- | --- | --- |
| (a) 설정 기반 | `now.tenant.schema-map.<COMP_OID>=<schema_id>` 프로퍼티 주입 | 단순·결정적. 회사 추가 시 재기동 필요 |
| (b) DB 기반 (권장) | `now_corp_schema` 조회 결과를 캐시(TTL 또는 변경 이벤트)해 맵 갱신 | 회사 추가/변경 즉시 반영. `now-corp` inter 사용 |

**fail-fast 권장**: 워커의 `now.cms.pub-event.worker.comp-oids` 에 나열된 회사가 맵에 없으면 기동 시 실패시킨다. #101 워커는 현재 회사 단위 예외 격리로 "조용히 건너뛰는" 동작을 한다.

### 안전 지점
1. **H2 로컬/테스트 프로필**: 현 `test-db` 프로필에도 `multi_tenancy: SCHEMA` 가 켜져 있어 존재하지 않는 스키마 전환 시도가 가능하다 → 로컬/테스트 프로필은 multi-tenancy 를 끄거나 `NO_SCHEMA` 만 쓰도록 분리 권장.
2. **미매핑 정책 유지**: 미매핑 회사는 **스킵**(기본 스키마 폴백 금지)해야 하므로 resolver 의 "미매핑 → 원본 id 반환" 동작은 유지한다(NO_SCHEMA 로 바꾸면 기본 스키마에서 조용히 실행되어 `now-cms/GLOSSARY.md` §5.3.5 요구를 위반한다). 사전 차단은 ③의 fail-fast 로 한다.
3. **프로젝트 템플릿**: `now-cm-gen/project_template/now-project/.../application.yml` 이 동일 오설정을 포함 → 템플릿을 함께 고쳐 신규 프로젝트가 결함을 재현하지 않게 한다.

## 3. 검증 정책 (2026-11-08 작업지시자 결정)

- **앞으로는 멀티테넌트를 고려하지 않고, 단일 인스턴스·단일 스키마인 것처럼 검증한다.**
- 검증 기준: H2 단일 스키마(= 기본 스키마) 에서 도메인 동작·트랜잭션·선점/중복 방지·GraphQL 계약을 확인한다. 스키마 전환·회사별 라우팅·운영 DB 잠금 동작은 **검증 범위에서 제외**한다.
- 제외 항목의 처리: "미검증"으로 보고하고 추정 통과로 기록하지 않는다. 검증 기준선·회귀 비교도 단일 스키마 기준으로 산출한다.
- 이 결함의 실제 수정(#2)은 **별도 이슈**로 다룬다. 본 문서는 기록 목적이며 즉시 수정하지 않는다.

## 3.1 기본 모델 확정 (2026-11-09 작업지시자 결정)

- **기본값은 단일 스키마다.** 멀티테넌트 지원은 공통 인프라 계층의 투명한 처리 사항이며, 도메인 코드는 이를 의식하지 않는다.
- **빈 스키마 맵(`JpaConfig.schemaMap`)은 결함이 아니다.** 단일 스키마 운영의 정상 상태다. 이를 채우려고 하지 않는다.
- **`compOid`는 격리 조건이 아니다.** 업무 조건 또는 inter service 로컬 캐시의 키 구분자로만 사용한다.
- oid가 모든 문서에서 유일하면 캐시 키에 `compOid`를 붙이지 않는다. 공통 코드는 `compOid`를 인지할 수 있는 키 형식을 제공한다.
- §2 해결책은 **멀티테넌트를 실제로 운영할 도메인이 생겼을 때** 검토한다. 그전까지는 적용하지 않는다.
- 규칙 SSOT: `docs/architecture/multi-tenant.md`

## 4. 관련 산출물

- 최종 결과보고서: `aiworks/report/2026_11/task_m100_101_report.md` (잔여 위험 R2)
- 도메인 용어집: `now-cms/GLOSSARY.md` §5.3.6(멀티테넌트 조립)
- 워커 구현: `now-cms/now-cms-service-default/src/main/java/com/nowone/cms/service/worker/CmsContentPubEventWorker.java`
- 공통 인프라: `now-cm/now-cm-multi-tenant/src/main/java/com/nowone/cm/tenant/` (`SchemaCurrentTenantIdentifierResolver`, `SchemaMultiTenantConnectionProvider`)
