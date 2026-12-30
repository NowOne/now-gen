# 멀티테넌트 처리 원칙 재정립 최종 결과보고서

- 작업: 멀티테넌트 처리 원칙 재정립 (기본값 = 단일 스키마)
- Issue: 없음 (저장소 운영 규칙 변경) / 마일스톤: `m100`
- 작업 브랜치: `local/task-multitenant-policy` (기준 `b5f858da2` = `devel` = `origin/devel`)
- 작업 유형 / 위험도: `DOCUMENTATION` + `ARCHITECTURE` / `MEDIUM`
- Task Tiering: Standard Task (2단계)
- 수행계획서: [task_m100_multitenant_policy.md](../../plans/2026_11/task_m100_multitenant_policy.md) v1 (2026-11-09)
- 최종 승인: 2026-11-09 (작업지시자 "승인")

## 1. 작업지시자 지시

| # | 지시 | 반영 위치 |
| --- | --- | --- |
| 1 | "대부분 프로젝트 단일 schema처럼 적용한다." | 매뉴얼 §1·§3 |
| 2 | "멀티테넌트는 공통으로 처리한다." | 매뉴얼 §2.2·§4 |
| 3 | "compOid가 조건에 추가되는 것은 inter service에서 local cache가 필요할 때 뿐이다." | 매뉴얼 §5 (사용처 A/B 2곳으로 한정) |
| 4 | "일반적으로 멀티테넌트를 인식할 필요 없어." | 매뉴얼 §6 (테넌트 관련 코드 미사용) |
| 5 | "oid가 모든 문서에서 유일하면 cache에서 compOid가 미필요." | 매뉴얼 §5.4.1·§5.4.2 |
| 6 | "공통코드나 이런 것에 필요." | 매뉴얼 §5.5 (형식 제공 책임) |
| 7 | "빈 맵은 예시용으로 필요." | 매뉴얼 §4.1.4 · `aiworks/tech/multi_tenant_hibernate_config_issue.md` §3.1 |
| 8 | "userId도 unique로 compOid 필요 없음." | 매뉴얼 §5.4.3 |
| 9 | "now_share_solid_cache 불필요. db schema로 자연스럽게 해결." | 매뉴얼 §5.4.4 |

## 2. 변경 파일 (8개)

| 파일 | 변경 내용 |
| --- | --- |
| `docs/architecture/multi-tenant.md` | **전면 재작성** (13절, 341줄 → 275줄) |
| `AGENTS.md` | §5 Multi-Tenant Architecture 5항목으로 갱신 + §5 소스 생성 참조 문구 정정 |
| `aiworks/tech/multi_tenant_hibernate_config_issue.md` | §3.1 "기본 모델 확정" 추가 (빈 스키마 맵은 결함 아님 명시) |
| `docs/manual/architecture.md` | 도메인 표 2행 + entity/schema 모듈 설명을 "테넌트 지원(선택)" 으로 |
| `docs/architecture/module-structure.md` | 모듈 표 2행 + 참고 문단을 동일 취지로 정리 |
| `docs/manual/persistence-jpa-guide.md` | ④ 절 제목·표현·§2 ③ 항목 정리 |
| `now-cms/GLOSSARY.md` | §1 도입 문구 + §5.3.6 기본 모델 명시 |
| `aiworks/todos/2026_11/todo_20261109.md` | **신규** — 작업 기록 |

## 3. 매뉴얼 구조 (재작성 후)

| 절 | 내용 |
| --- | --- |
| §1 | 개요 — 기본값은 단일 스키마, 멀티테넌트는 공통 인프라 관심사 |
| §2 | 핵심 원칙 8항 |
| §3 | 기본 모델: 단일 스키마 (금지 표, Schema-per-Tenant 적용 조건 3개) |
| §4 | 공통 인프라가 처리하는 것 (resolver·provider·컨텍스트·`SchemaInterService`, 빈 맵 정상성 명시) |
| §5 | `compOid` 사용 규칙 (A 업무 조건 / B 캐시 키 / 금지 / §5.4 유일성 판정 / §5.5 공통 코드 / §5.6 기존 코드 수정) |
| §6 | Service·Repository 구현 원칙 |
| §7 | 캐시 처리 (6항) |
| §8 | 비동기·배치 처리 |
| §9 | Cross-Tenant 접근 |
| §10 | 검증 기준 (2026-11-08 결정 인용) |
| §11 | MUST / MUST NOT (8항 / 8항) |
| §12 | 코드 생성·리팩토링 검증 체크리스트 (10항) |
| §13 | 최우선 아키텍처 규칙 |

## 4. 캐시 키 `compOid` 판정 (최종)

oid 는 `DefaultIdGenerator`(`"NOW" + UuidUtil.v7ToCBase32()`, UUIDv7→Crockford base32)로 애플리케이션 레벨에서 발급된다. 저장소 전체에 `nextval`/`AUTO_INCREMENT`/`@GeneratedValue` 가 **0건**이므로 tenant 별 시퀀스 중복 위험이 없다.

| 캐시 키 | 유일성 근거 | 판정 |
| --- | --- | --- |
| `hrUserCache.get(oid)` | `oid` 단일 PK (`hr.dbml:161`) + 애플리케이션 생성기 | `compOid` 불필요 |
| `ctClientSolidCache.get(clientOid)` | `oid` 단일 PK (`ct.dbml:36`), `comp_oid` 컬럼 자체 없음 | `compOid` 불필요 |
| `corpCompanySolidCache.get(compOid)` | `compOid` 가 곧 회사 식별자 | `compOid` 불필요 |
| `idToOidCache` (`"USER:"+userId`) | `user_id` 전역 유일 (작업지시자 결정 2026-11-09) — 대응 쿼리 `findOidByUserId` 도 `comp_oid` 조건 없음 | `compOid` 불필요 |
| `amRole`/`amPerm`/`amMenu` | `compOid` 접두어가 이미 포함 | 기존 유지 |
| `now_share_solid_cache` (L2) | 테넌트별 DB Schema 가 테이블 물리 분리 | `compOid` 불필요 |

→ **현재 inter 서비스 캐시 키는 전부 `compOid` 불필요로 확정.** 기존 코드가 이미 원칙과 일치하므로 소스 보정 0건.

## 5. 의도적 미변경

| 항목 | 사유 |
| --- | --- |
| `compOid` 자동 조건 추가 코드 | 저장소에 **존재하지 않음** (Hibernate filter/`@Where`/AOP 0건). 유일한 게이트 `AbstractBaseQueryGqlController.isCompOid()` 는 기본 `false` → 소스 수정 불필요 |
| `JpaConfig.schemaMap` 빈 맵 | 지시 "빈 맵은 예시용으로 필요". 단일 스키마 운영의 정상 상태로 문서화 |
| `multi_tenant_connection_provider` 오기입 | 6곳 + 생성 템플릿. 단일 스키마 기준 무해 → `aiworks/tech/multi_tenant_hibernate_config_issue.md` 에 기록만 유지 |
| `now_share_solid_cache` DBML↔엔티티 unique 불일치 | DB Schema 로 자연 해결됨이 확인되어 불필요 |
| 기존 도메인 `compOid` 조건 | 업무 조건일 수 있으므로 임의 제거 금지 (매뉴얼 §5.6) |

## 6. 검증

| 주장 | 방법 | 결과 |
| --- | --- | --- |
| 소스 무변경 | `git diff --name-only` 에 `.java`·`.js`·`.gradle`·`.dbml` 없음 | **통과** (8개 파일 전부 `.md`) |
| 코드/DBML 참조 실재 | `DefaultIdGenerator`·`UuidUtil`·`HrUserJPARepository:28-29`·`ShareSolidCacheJPARepository:36-38`·`hr.dbml:161`·`ct.dbml:36`·`am.dbml:48,134`·`corp.dbml:40` 직접 확인 | **통과** |
| 절 상호참조 무결성 | §5.4.1~§5.4.5 · §5.5 · §5.6 · §6 · §7 · §10 · §12 참조 절 존재 확인 | **통과** |
| 한자 혼입 점검 | 변경 문서 CJK 문자 스캔 (python) | **통과** (0건) |
| AGENTS.md ↔ 매뉴얼 일치 | §5 5항목 ↔ 매뉴얼 §2 핵심 원칙 8항 대응 확인 | **통과** |
| 빌드·테스트 | 소스 변경 없음 | **미실행** (이유 명시) |

## 7. 커밋

| 커밋 | 내용 |
| --- | --- |
| `0d181e64c` | 기본값을 단일 스키마로 재정립 — 매뉴얼 전면 재작성 + 연관 문서 6개 갱신 |
| `932758348` | `user_id` 전역 유일 확정으로 캐시 키 판정 보완 |
| `2abb15430` | 공유 저장소는 DB Schema 로 격리 — `compOid` 불필요 확정 |

## 8. 잔여 위험 · 후속

- **잔여 위험 0건.** 소스 코드 변경이 없었고, 캐시 키 보정도 불필요함이 확인되었다.
- **후속 후보 (권장하지 않음)**: `multi_tenant_connection_provider` 오기입 수정은 **실제로 여러 회사를 스키마로 분리 운영할 도메인이 생겼을 때** 검토한다. 그전까지는 단일 스키마 검증 기준에서 무해하다.

## 9. 인수인계

- 새 규칙을 따르는 AI 에이전트는 `AGENTS.md` §5 Multi-Tenant Architecture 와 `docs/architecture/multi-tenant.md` 를 읽으면 된다. 후속 작업에서 `compOid` 를 새로 추가하려고 하면 §5.3(금지)을 먼저 확인한다.
- 캐시 키를 새로 만들 때는 §5.4.1 판정(애플리케이션 레벨 생성기 / 단일 컬럼 PK / tenant 간 재사용 없음) 3조로 유일성을 확인한다.
- 다중 스키마 운영 검증이 필요해지면 별도 이슈로 분리한다. 그 전까지는 §10 단일 스키마 검증 기준을 따른다.
