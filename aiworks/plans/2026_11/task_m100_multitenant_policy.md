# 멀티테넌트 처리 원칙 재정립 수행계획서 (기본값 = 단일 스키마)

## 1. 작업 식별 및 승인 범위

- 버전: v1 / 작성일: 2026-11-09
- Provider / 프로젝트 / Issue: `github` / `NowOne/now-msa` / **Issue 없음**(저장소 운영 규칙 변경 작업)
- 작업 브랜치: `local/task-multitenant-policy` (**신규 생성함**, 기준 `b5f858da2` = `devel` = `origin/devel`)
  - 브랜치 명명은 `local/task{issue}` 규칙에서 벗어난다. 대응 Issue 가 없어 작업 식별자로 `multitenant-policy` 를 사용했다.
  - 로컬 전용. 원격 push 하지 않는다.
- 시스템 날짜: `2026-11-09` → `yyyy_mm = 2026_11`, `yyyymmdd = 20261109`
- 작업 유형 / 위험도: `DOCUMENTATION` + `ARCHITECTURE` / `MEDIUM`
  - 근거: 소스 코드는 건드리지 않고 저장소 운영 규칙·매뉴얼만 변경한다. 다만 **모든 도메인의 코딩 규칙·검증 기준**에 영향을 주는 규칙 변경이므로 `MEDIUM` 이상으로 본다.
- Task Tiering: **Standard Task (MEDIUM)** — 수행계획서 + 구현계획서 통합 단일 문서, 2단계.
- 이번 사용자 지시의 허용 범위: 원칙을 저장소 문서에 반영하고 커밋까지. **소스 코드 변경·push·merge는 허용되지 않았다.** (2026-11-09 승인: 통합까지)

## 2. 재개 여부 및 기존 작업 보호

- 신규 작업이다. 기존 `.scratch/workflow/state/` 상태 파일은 건드리지 않는다.
- 작업 시작 시 `devel` 브랜치의 작업 트리는 깨끗했다(`git status --short` 무출력). 사용자 미커밋 변경은 없다.

## 3. 목표와 변경안

### 3.1 목표

저장소의 멀티테넌트 처리 원칙을 **"대부분 프로젝트는 단일 스키마"** 로 재정립한다.

작업지시자 지시(2026-11-09):
> "대부분 프로젝트 단일 schema처럼 적용한다. 멀티테넌트는 공통으로 처리한다. compOid가 조건에 추가되는 것은 inter service에서 local cache가 필요할 때 뿐이다. 일반적으로 멀티테넌트를 인식할 필요 없어."

보충 지시:
> "oid가 모든 문서에서 유일하면 cache에서 compOid가 미필요. 하지만 공통코드나 이런 것에 필요. 빈 맵은 예시용으로 필요."

### 3.2 확인한 현재 상태 (직접 읽은 소스)

| 대상 | 확인한 사실 |
| --- | --- |
| `docs/architecture/multi-tenant.md` | "Schema-per-Tenant + compOid 자동추가 금지" 를 SSOT 로 서술. 13절. §12 "최우선 아키텍처 규칙" 이 테넌트 격리를 기본 전제로 서술 |
| `compOid` 자동 조건 추가 코드 | **존재하지 않는다.** Hibernate `@Filter`/`@FilterDef`/`@Where`/`enableFilter` 0건, 테넌트 AOP 0건, `now-cm-data-jpa` 전체에 `compOid`/`tenant`/`schema` 참조 0건 |
| 유일한 opt-in 게이트 | `AbstractBaseQueryGqlController.isCompOid()` — 기본값 `false`. `now-cms` 컨트롤러는 오버라이드하지 않음 |
| 스키마 전환 구현 | `now-cm-multi-tenant` 의 `SchemaCurrentTenantIdentifierResolver` + `SchemaMultiTenantConnectionProvider`. `JpaConfig` 가 Bean 등록 |
| 회사→스키마 맵 | `now_corp_schema` 테이블(`comp_oid`→`schema_id`). `JpaConfig.schemaMap` 은 빈 맵 |
| 도메인별 `multi_tenancy` 설정 | cms·am·flm·sync·admin·생성템플릿에 `SCHEMA`. **hr·corp·ct·login·share 는 설정 자체가 없음** |
| oid 발급 | `DefaultIdGenerator` = `"NOW" + UuidUtil.v7ToCBase32()` (UUIDv7→Crockford base32). 저장소 전체 `nextval`/`AUTO_INCREMENT`/`@GeneratedValue` 0건 |
| inter 캐시 키 | `hrUserCache.get(oid)`, `idToOidCache`(`"USER:"+userId`), `ctClientSolidCache.get(clientOid)`, `"CLIENT_URI_"+clientOid`, `corpCompanySolidCache.get(compOid)`, am 계열 `compOid+":"+PREFIX+userOid` |
| L2 공유 저장소 | `now_share_solid_cache` — `comp_oid` 컬럼 없음. 조회 `key_hash` 단독 조건 |

### 3.3 설계 결정

| # | 설계 지점 | 결정 | 근거 |
| --- | --- | --- | --- |
| D1 | 기본 모델 | **단일 스키마가 기본값.** 멀티테넌트는 공통 인프라가 투명 처리 | 지시: "대부분 프로젝트 단일 schema처럼 적용" |
| D2 | `compOid` 사용처 | **2곳으로 한정** — (가) 업무 조건 (나) inter 서비스 캐시 키 구분자 | 지시: "compOid가 조건에 추가되는 것은 inter service에서 local cache가 필요할 때 뿐" |
| D3 | 캐시 키 판정 | **값이 전역 유일하면 `compOid` 불필요.** 판정 기준 3조(애플리케이션 레벨 생성기 / 단일 컬럼 PK / tenant 간 재사용 없음) | 보충 지시: "oid가 모든 문서에서 유일하면 cache에서 compOid가 미필요" |
| D4 | 공통 코드 | 공통 캐시 계층은 `compOid` 를 키에 붙일 수 있는 **형식 제공**만 하고, 자동으로 붙이지 않는다 | 보충 지시: "공통코드나 이런 것에 필요" |
| D5 | 빈 스키마 맵 | `JpaConfig.schemaMap` 빈 맵은 **결함이 아니다.** 단일 스키마 운영의 정상 상태 | 보충 지시: "빈 맵은 예시용으로 필요" |
| D6 | `user_id` 유일성 | `user_id` 는 로그인 계정 식별자로 **전역 유일** → `idToOidCache` 키에 `compOid` 불필요. DBML 의 `(comp_oid, user_id)` composite unique 보다 도메인 결정 우선 | 작업지시자 보충(2026-11-09): "userId도 unique로 compOid 필요 없음" |
| D7 | 공유 저장소 | `now_share_solid_cache` 는 `comp_oid` 컬럼이 없어도 **DB Schema 가 물리적으로 분리** → 키에 `compOid` 불필요 | 작업지시자 보충(2026-11-09): "now_share_solid_cache 불필요. db schema로 자연스럽게 해결" |
| D8 | 소스 변경 | **없음.** `compOid` 자동 추가 코드가 이미 존재하지 않아 소스 수정이 불필요 | 조사 결과: 자동 추가 코드 0건 |
| D9 | `multi_tenant_connection_provider` 오기입 | **수정하지 않음.** 단일 스키마 기준 무해하며 `aiworks/tech/` 에 기록만 유지 | 작업지시자: "빈 맵은 예시용" · 단일 스키마 검증 원칙 |

## 4. 확인한 기준 문서

- `AGENTS.md` §3(승인 원칙·Task Tiering) · §5(소스 생성 규칙·Multi-Tenant Architecture) · §8(Git·Issue 워크플로우)
- `docs/architecture/multi-tenant.md` (재작성 대상 SSOT)
- `aiworks/tech/multi_tenant_hibernate_config_issue.md` §3(2026-11-08 검증 정책 결정)
- `docs/manual/architecture.md` · `module-structure.md` · `persistence-jpa-guide.md`
- `now-cms/GLOSSARY.md` §1 · §5.3.6
- `docs/db/dbml/{hr,ct,am,corp,share}.dbml` (PK·unique 정의)

## 5. 예상 영향 범위와 제외 범위

### 5.1 영향 범위 (8개 파일)

| 파일 | 변경 내용 |
| --- | --- |
| `docs/architecture/multi-tenant.md` | **전면 재작성** (13절). 기본값 단일 스키마·공통 인프라 위임·`compOid` 사용처 2곳·oid/업무 ID 유일성 판정 기준·공통 코드 tenant 인지·단일 스키마 검증 기준 |
| `AGENTS.md` | §5 Multi-Tenant Architecture 5항목으로 갱신 + §5 소스 생성 참조 문구 정정 |
| `aiworks/tech/multi_tenant_hibernate_config_issue.md` | §3.1 "기본 모델 확정" 추가 (빈 스키마 맵은 결함 아님 명시) |
| `docs/manual/architecture.md` | 도메인 표·entity/schema 모듈 설명을 "테넌트 지원(선택)" 으로 |
| `docs/architecture/module-structure.md` | 동일 정리 |
| `docs/manual/persistence-jpa-guide.md` | ④ 절 제목·표현 정리 |
| `now-cms/GLOSSARY.md` | §1·§5.3.6 기본 모델 명시 |
| `aiworks/todos/2026_11/todo_20261109.md` | **신규** — 작업 기록 |

### 5.2 제외 범위

- **소스 코드 변경** — Java·JS·Gradle·DBML 전부 (조사 결과 소스 수정이 불필요했음)
- `JpaConfig.schemaMap` 빈 맵 채우기
- `multi_tenant_connection_provider` 오기입 수정 (6곳 + 생성 템플릿)
- `now_share_solid_cache` DBML↔엔티티 unique 불일치 (`key_hash` 단독 `@Column(unique=true)` vs DBML `(cache_group,key_hash,cache_key)`)
- 기존 Issue #99~#108 상태 파일·산출물
- push · merge · Issue 생성·코멘트·종료 · 태그 · 브랜치 삭제

## 6. 수락 조건

1. `docs/architecture/multi-tenant.md` 가 **기본값 = 단일 스키마** 로 서술된다.
2. 멀티테넌트 처리가 **공통 인프라 계층의 책임**으로 명시되고, 도메인 코드가 이를 의식하지 않는다고 명시된다.
3. `compOid` 의 사용처가 **업무 조건 / inter 서비스 캐시 키 구분자** 2곳으로 한정된다.
4. 캐시 키의 `compOid` 필요 여부에 **값의 유일성 판정 기준**이 명시된다.
5. `user_id` 가 전역 유일이라는 도메인 결정이 반영된다.
6. 공유 저장소는 **DB Schema 로 격리**되어 `compOid` 가 불필요하다는 결정이 반영된다.
7. 공통 코드가 `compOid` 를 인지할 수 있는 **형식 제공 책임**이 명시된다.
8. 검증 기준이 **단일 스키마 기준**으로 명시된다.
9. `AGENTS.md` 가 매뉴얼과 동일한 원칙을 요약한다.
10. **소스 코드는 변경되지 않았다.**

## 7. 검증 경로

| 주장 | 검증 방법 | 판정 |
| --- | --- | --- |
| §1~§13 조항 존재 | 절 번호·제목 확인 | 수동 확인 |
| §5.4 판정표의 코드 참조 실재 | `DefaultIdGenerator`·`HrUserJPARepository`·`ShareSolidCacheJPARepository` 등 파일:라인 확인 | grep |
| 상호 참조 무결성 | §5.4.1~§5.4.5 참조 절 존재 확인 | grep |
| 소스 무변경 | `git diff --name-only` 에 `.java`·`.js`·`.gradle`·`.dbml` 없음 | git |
| 한자 혼입 점검 | 변경 문서에 CJK 문자 없음 | python |
| AGENTS.md ↔ 매뉴얼 일치 | §5 Multi-Tenant Architecture 5항목이 매뉴얼 §2 핵심 원칙과 대응 | 수동 확인 |

- 소스 변경이 없으므로 **빌드·테스트는 실행하지 않는다.** "미실행"으로 기록한다.

## 8. 위험 및 복구 원칙

- **규칙 변경이 모든 도메인의 코딩 규칙에 영향을 준다.** 도메인별 기존 `compOid` 사용은 임의로 제거하지 않는다 (매뉴얼 §5.6).
- 롤백 단위: 커밋 1개. 브랜치 삭제 또는 revert 로 되돌린다.
- `local/task-multitenant-policy` 는 push 하지 않는다. 통합은 별도 승인 항목이다.

## 9. Skill Router 결과

```yaml
phase: TASK_PLAN
classification:
  taskTypes: [DOCUMENTATION, ARCHITECTURE]
  risk: MEDIUM
  rationale: '소스 코드 변경 없는 저장소 운영 규칙 변경. 다만 모든 도메인의 코딩 규칙·검증 기준에 영향'
approvedScope: '규칙 문서 8개 파일 작성·검증·커밋'
availableSkills: [hyper-waterfall, skill-router, git, writing-for-agents, domain-modeling]
selectedSkills:
  - name: writing-for-agents
    phase: STAGE_1
    reason: '에이전트/사람이 읽는 규칙 문서 재작성 — 규칙 명확성·예시 일관성 확인'
    verifiedInstalled: true
  - name: domain-modeling
    phase: STAGE_1
    reason: 'oid·user_id·compOid 용어 경계 확정'
    verifiedInstalled: true
  - name: git
    phase: STAGE_1
    reason: '브랜치 생성·커밋·상태 확인'
    verifiedInstalled: true
requiredChecks:
  - '소스 파일 무변경 확인 (git diff --name-only)'
  - '문서 상호 참조 무결성 확인'
  - '코드/DBML 참조 라인 실재 확인'
approvalGate: TASK_PLAN_APPROVED
notes:
  - 'Skill Router 출력은 제안이며 승인 증거가 아님'
```

## 10. 결과

Stage 1·2 완료. 산출물과 검증 결과는 [최종 결과보고서](../../report/2026_11/task_m100_multitenant_policy_report.md) 참조.
