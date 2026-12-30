# now-msa TypeDB 기반 Semantic Authorization Platform 아키텍처

> 설계 방향: **HR은 기존 RDB를 유지하고, IAM의 권한 저장·관리·평가를 TypeDB 중심으로 전환한다.**  
> 문서 작성일: 2026-11-11  
> 상태: 아키텍처 권고안 — 구현 전 상세 설계 및 검증 필요

> 확장 목표: **AI Agent 위임 권한, Secure RAG, 온톨로지 및 Graph RAG를 지원하는 Semantic Authorization Platform**

## 1. 요약

`now-msa`의 기존 HR, CMS, FLM, NCF 도메인 저장소는 유지한다. IAM의 역할(Role), 권한(Permission), 할당(Assignment), 정책(Policy) 데이터는 TypeDB를 **권한 원본 저장소(Source of Truth)** 로 사용한다. 사용자·조직 및 자원 데이터는 기존 도메인에 원본을 두고, 권한 계산에 필요한 식별자와 관계만 TypeDB에 동기화한다.

IAM 내부의 **PDP(Policy Decision Point)** 가 TypeDB의 관계 탐색 결과와 정책 조건을 종합하여 최종 ALLOW/DENY를 결정한다. 각 서비스의 **PEP(Policy Enforcement Point)** 는 PDP 결과를 강제한다. AI/RAG에도 별도의 권한 체계를 만들지 않고 동일한 IAM을 적용한다.

### 설계 원칙

1. **HR 유지:** 사용자·부서·그룹·조직 계층의 원본은 HR RDB.
2. **IAM 통합:** 역할·권한·정책·할당의 원본은 TypeDB.
3. **도메인 독립:** CMS/FLM/NCF는 TypeDB를 직접 호출하지 않고 IAM API를 사용.
4. **기본 거부:** 권한 미확인, 정책 충돌, 평가 오류, 동기화 신뢰성 부족 시 DENY.
5. **명시적 DENY 우선:** 허용 경로가 존재해도 유효한 거부 정책이 있으면 거부.
6. **테넌트 격리:** 스키마 기반 멀티테넌트 구조와 TypeDB의 데이터·정책 격리 방식을 명시적으로 매핑.
7. **권한 회수 우선:** HR 변경·권한 회수 시 오래된 ALLOW가 유지되지 않도록 설계.

## 2. 목표 아키텍처

```text
                ┌──────────────────────────────────────────┐
                │                 now-msa                  │
                └──────────────────────────────────────────┘
                      │              │              │
                      ▼              ▼              ▼
                 now-hr           now-flm       now-cms / now-ncf
                 HR RDB          Resource RDB    Content / Vector DB
                      │              │              │
                      └──────────────┼──────────────┘
                                     │
                            Outbox / CDC / Events
                                     │
                                     ▼
                          ┌─────────────────────┐
                          │ IAM Sync / PIP      │
                          │ Identity + Resource │
                          │ Projection          │
                          └──────────┬──────────┘
                                     │
                                     ▼
                          ┌─────────────────────┐
                          │ TypeDB              │
                          │ Identity Graph      │
                          │ Resource Graph      │
                          │ Permission Graph    │
                          │ Policy Graph        │
                          └──────────┬──────────┘
                                     │
                                     ▼
                          ┌─────────────────────┐
                          │ now-iam / PDP       │
                          │ RBAC/ABAC/ReBAC     │
                          │ DENY / Conditions   │
                          │ Decision / Audit    │
                          └──────────┬──────────┘
                                     │
                              Authorization API
                                     │
                    ┌────────────────┼────────────────┐
                    ▼                ▼                ▼
                 CMS PEP          FLM PEP          NCF PEP
                                                      │
                                            Secure Retrieval → LLM
```

### 2.1 시스템별 책임

| 시스템 | 원본 저장소 | 주요 책임 |
|---|---|---|
| now-hr | 기존 RDB | 사용자, 부서, 그룹, 조직 관계, 재직 상태 |
| now-iam | **TypeDB** | 역할, 권한, 정책, 할당, 상속, 관계 기반 접근 제어 |
| IAM PDP (Java) | TypeDB 참조 | 정책 결합, DENY 우선, 동적 조건, 최종 결정 |
| now-flm | 기존 RDB | 파일·폴더 및 자원 계층 원본 |
| now-cms | 기존 RDB | 콘텐츠·게시판·분류 원본 |
| now-ncf | 기존 RDB + Vector DB | 문서·Block·Chunk, 파싱, 검색 및 RAG |
| 각 서비스 PEP | — | 권한 검사 요청 및 결과 강제 |

**경계:** TypeDB가 권한 원본이라는 의미는 *인증*과 *HR 사용자 원본*까지 TypeDB로 옮긴다는 뜻이 아니다. 인증·세션·토큰은 기존 Spring Security/인증 구성에서 처리한다.

## 3. TypeDB 통합 권한 모델

### 3.1 Identity Graph

- `User`: `userOid`, 테넌트 식별자, 상태, 보안 등급 등 평가에 필요한 속성.
- `Group` / `Department`: `groupOid`, 유형, 상위 그룹 관계.
- `ServiceAccount`: 서비스 주체가 필요할 때 별도 모델.
- `Membership`: 사용자–그룹 소속, 유효기간.
- `GroupHierarchy`: 조직·그룹 간 계층 관계.

사용자 이름·이메일이 아닌 **불변 식별자(OID)** 로 권한을 연결한다. HR RDB가 원본이며 TypeDB의 Identity Graph는 동기화된 투영이다.

### 3.2 Resource Graph

```text
Resource
├── CMS: Content / Board
├── FLM: Folder / File
└── NCF: Document / Block / Chunk
```

- 공통 속성: `resourceOid`, `resourceType`, `tenantId`, `itemStatus`.
- 필요 시: `classificationLevel`, 소유자, 프로젝트, 보안 레이블.
- 관계: 폴더–파일, 문서–Block–Chunk, 콘텐츠–게시판 등.
- 자원 원본과 본문은 각 도메인 DB에 유지하고 TypeDB에는 **권한 계산에 필요한 메타데이터**만 보관한다.

### 3.3 Permission Graph

```text
Subject(User/Group/Role)
  └── PermissionAssignment
        ├── Resource / ResourceScope
        ├── Action (READ/WRITE/DELETE/EXPORT/...)
        ├── Effect (ALLOW/DENY)
        ├── Inheritance (SELF/CHILDREN/DESCENDANTS)
        └── Validity / Condition
```

- 역할 할당(`User/Group → Role`)과 역할–권한 연결(`Role → Permission`)을 구분.
- 직접 권한과 그룹·역할을 통한 간접 권한을 모두 지원.
- 자원 상속 범위, 상속 중단, 명시적 예외를 모델에 포함.
- 동일 자원에 여러 정책이 적용될 때의 우선순위를 문서화하고 테스트한다.

### 3.4 Policy Graph

- **RBAC:** 역할에 따른 허용/거부.
- **ABAC:** 사용자·자원·환경 속성 조건.
- **ReBAC:** 조직·그룹·프로젝트·폴더 등의 관계 경로.
- **동적 조건:** IP/CIDR, 시간, 보안 등급, 요청 목적(Intent), 데이터 분류.
- **의무(Obligation):** 마스킹, 감사 수준, 추가 승인 등.

TypeDB는 관계·정책 데이터를 저장하고 탐색한다. 복잡한 조건 결합 및 최종 판정은 **IAM 내부 Java PDP** 에서 처리하는 것을 우선 권장한다. TypeDB의 실제 쿼리·추론 지원 범위는 사용하는 버전에 맞춰 검증한다.

## 4. 기존 IAM 테이블 전환 매핑

| 기존 테이블 | 목표 모델 | 비고 |
|---|---|---|
| `now_am_role` | `Role` | TypeDB 권한 원본으로 이전 |
| `now_am_perm` | `Permission` | 동작·범위·효과 표현 |
| `now_am_resource` | `Resource` | 자원 식별·권한 대상 |
| `now_am_role_perm` | `RolePermission` 관계 | 역할–권한 연결 |
| `now_am_role_subject` | `RoleAssignment` 관계 | 사용자·그룹에 역할 할당 |
| `now_am_perm_subject` | `DirectPermission` 관계 | 직접 허용/거부 |
| `now_am_cond` | `PolicyCondition` | 조건 표현식과 평가 의미 검증 |
| `now_hr_user` | `User` 투영 | **HR RDB 유지** |
| `now_hr_group` | `Group` 투영 | **HR RDB 유지** |
| `now_hr_group_user` | `Membership` 투영 | **HR RDB 유지** |

기존 권한의 기간 조건, DENY 우선, 그룹 계층, 조건부 권한을 **의미 손실 없이** 옮겨야 한다. 전환이 끝나기 전에는 기존 테이블을 삭제하지 않는다.

## 5. IAM 내부 구성: PAP / PDP / PIP / PEP

| 요소 | 배치 | 책임 |
|---|---|---|
| PAP (Policy Administration Point) | now-iam | 권한·역할·정책 등록·변경·회수 API 및 관리 UI |
| PDP (Policy Decision Point) | now-iam | TypeDB 기반 최종 ALLOW/DENY/INDETERMINATE 평가 |
| PIP (Policy Information Point) | now-iam | HR·자원·환경 속성 및 TypeDB 관계 제공 |
| PEP (Policy Enforcement Point) | CMS/FLM/NCF/API Gate | 요청 전 권한 검사, 결과 강제, 우회 차단 |

**평가 절차:**

1. 인증된 주체 OID 및 테넌트 경계 확인.
2. 요청 자원·행위·환경·목적 확인.
3. TypeDB에서 직접·간접 권한, 상속 경로, DENY, 관련 조건 조회.
4. Java PDP에서 유효기간, ABAC, 정책 우선순위, 의무사항 결합.
5. 최종 결정과 정책 버전·근거 코드 반환.
6. PEP에서 결과 강제 및 감사 기록.

```text
ALLOW = authenticated
    AND tenant-isolated
    AND applicable-allow
    AND all-required-conditions
    AND NOT applicable-deny
```

정책 평가 실패나 정보 부족은 허가로 간주하지 않는다.

## 6. 권한 API 초안

```java
public interface AuthorizationService {
    AuthorizationDecision check(AuthorizationRequest request);

    Map<String, AuthorizationDecision> checkBatch(
            String subjectOid,
            List<String> resourceOids,
            String action,
            Map<String, Object> context);

    AccessibleResourcePage listAccessible(
            String subjectOid,
            String resourceType,
            String action,
            String cursor,
            int pageSize);
}

public record AuthorizationRequest(
        String subjectOid,
        String resourceOid,
        String resourceType,
        String action,
        Map<String, Object> context) {}

public enum Decision { ALLOW, DENY, INDETERMINATE }

public record AuthorizationDecision(
        Decision decision,
        String reasonCode,
        String policyOid,
        String policyVersion,
        Map<String, Object> obligations) {}
```

> API 모델은 개념 예시다. 실제 구현에서는 `subjectOid`를 클라이언트 입력 그대로 신뢰하지 않고 인증 컨텍스트에서 확정해야 한다. `context`도 서버가 검증한 환경 속성으로 구성한다.

대량 검색은 `checkBatch`를 사용하고, 목록 조회는 가능한 경우 자원 범위 필터·페이지 단위 평가를 제공한다. 전체 접근 가능 ID를 무제한 반환하는 방식은 피한다.

## 7. HR·자원 동기화

### 7.1 HR → IAM

```text
HR RDB 트랜잭션
  ├── 사용자/조직 변경
  └── Outbox Event
         └── Relay / IAM Sync
                └── TypeDB Identity Graph 갱신
```

부서 이동 시 이전 `Membership`을 제거하고 신규 관계를 생성한다. 권한 자체를 사용자별로 복제하지 않고 **현재 조직 관계**를 기준으로 계산한다.

### 7.2 CMS/FLM/NCF → IAM

- 파일·폴더 생성/이동/삭제 및 콘텐츠 상태 변경 이벤트 발행.
- 문서–Block–Chunk 관계를 TypeDB에 투영.
- 삭제·이동·비공개 전환 등 접근 범위를 줄이는 이벤트를 우선 반영.

### 7.3 운영 필수 사항

- 이벤트 멱등성 및 동일 대상 변경 순서 보장.
- 버전 검사로 역순·오래된 이벤트 차단.
- 재시도, 데드레터 큐, 정합성 재검사(Reconciliation).
- 권한 회수와 조직 변경 시 **구 ALLOW 캐시 무효화**.
- 동기화가 지연된 상태에서는 최신 원본 확인 또는 접근 차단.
- TypeDB와 원본 RDB 사이의 분산 트랜잭션을 가정하지 않음.

## 8. CMS / FLM / NCF 연동

### 일반 서비스

```text
Request → Spring Security 인증 → Domain PEP
        → IAM Authorization API → PDP/TypeDB
        → ALLOW 시에만 도메인 데이터 접근
```

### NCF / AI RAG

```text
User Question
   → Vector Search (후보 Chunk ID)
   → IAM Batch Authorization
   → 허용된 Chunk만 본문 조회
   → Masking / DLP
   → LLM Context 구성
   → 출력 검증 / 감사
```

검색 단계에서 권한 범위 필터를 적용할 수 있으면 우선 적용한다. **후보 검색 결과가 곧 접근 허가는 아니다.** LLM에 전달하기 전에 권한 검사를 완료해야 한다. Intent, 대량 추출 제한, 마스킹 등 AI 전용 정책도 IAM의 공통 정책 체계에 확장하되, DLP 실행 자체는 적절한 애플리케이션 계층에서 수행한다.

## 9. 멀티테넌트 격리

HR/도메인에서 스키마 기반 멀티테넌시를 사용한다면 TypeDB에서도 동등한 격리를 설계한다.

- 선택지 A: 테넌트별 TypeDB 데이터베이스 분리.
- 선택지 B: 공유 TypeDB 내 테넌트 식별자·관계 격리 및 모든 쿼리의 강제 스코핑.
- 강한 격리가 필요한 환경에서는 A를 우선 검토.
- 테넌트 간 역할·관계·상속 경로가 연결되지 않도록 제약과 테스트를 마련.
- 관리 API, 동기화 작업, 감사 로그에도 동일한 테넌트 경계를 적용.

## 10. 성능·캐시·가용성

- 단건 평가 외에 **배치 평가**와 권한 범위 조회를 제공.
- 자원 계층·그룹 계층의 깊이 및 순환을 제한·검증.
- 캐시 키: 테넌트, 주체, 자원, 행위, 정책 버전, 평가 컨텍스트 지문.
- 정책 변경·권한 회수·조직 이동·자원 이동 시 관련 캐시 무효화.
- 캐시 TTL만으로 권한 회수의 즉시성을 보장하지 않음.
- TypeDB 장애 시 기본 거부. 대체 경로는 **동일한 최신 정책**을 보장할 때만 허용.
- P95/P99 권한 평가 지연, 대량 검색 처리량, 동기화 지연을 측정.

## 11. 권장 모듈 구성

```text
now-msa/
├── now-hr/                   # HR RDB 원본 유지
├── now-am 또는 now-iam/      # 기존 모듈 명명 체계에 맞춰 선택
│   ├── iam-api/              # Authorization / Administration API
│   ├── iam-core/             # 공통 모델, 정책 결정 흐름
│   ├── iam-typedb/           # TypeDB 저장소·관계 탐색
│   ├── iam-policy/           # ABAC, DENY, 조건 결합
│   └── iam-sync/             # HR/FLM/CMS/NCF 투영 동기화
├── now-flm/
├── now-cms/
└── now-ncf/
```

위는 **논리적 분리안**이다. 초기에는 패키지 수준으로 시작하고 필요 시 Gradle 모듈로 분리해도 된다. 기존 도메인 간에는 JPA Entity를 직접 공유하지 않고 공개 API·이벤트·DTO로 연결한다.

## 12. 단계별 전환 계획

| 단계 | 목표 | 완료 기준 |
|---|---|---|
| 1. 정책 의미 확정 | 기존 IAM 규칙 목록화 | DENY·상속·기간·조건 테스트 명세 |
| 2. TypeDB 모델 | Identity/Resource/Permission/Policy 스키마 | 핵심 관계 조회 검증 |
| 3. 데이터 이관 | 기존 IAM 권한을 TypeDB로 이관 | 데이터 수·참조·정합성 확인 |
| 4. Shadow Evaluation | 기존 IAM PDP와 신규 PDP 동시 평가 | 불일치 원인 분석 및 해소 |
| 5. 제한적 전환 | CMS/FLM 일부 READ API 적용 | 보안·지연·장애 테스트 통과 |
| 6. 전체 전환 | WRITE/DELETE/EXPORT 및 전체 서비스 | 정책 동등성·운영 안정성 확보 |
| 7. IAM 원본 전환 | TypeDB에 권한 쓰기 집중 | 롤백 계획·감사·복구 검증 |
| 8. AI 확장 | NCF RAG·Intent·Masking·DLP | 비인가 Chunk 유입 차단 검증 |

**전환 전 필수 검증:** TypeDB 버전별 TypeQL/드라이버 기능, 데이터 규모별 성능, 다중 테넌트 격리, 정책 우선순위, 장애·복구 시나리오. TypeDB의 관계 추론 기능만으로 모든 ABAC 정책이 자동 집행되는 것은 아니다.

## 13. 최종 결정 사항

### 확정 권고

- **HR:** 현재 RDB 및 관리 구조 유지.
- **IAM:** TypeDB를 역할·권한·정책·할당의 중앙 원본 저장소로 전환.
- **권한 평가:** IAM 내부 Java PDP + TypeDB 관계/정책 데이터.
- **자원 관리:** CMS/FLM/NCF 원본 저장소 유지, 필요한 관계만 IAM으로 동기화.
- **권한 강제:** 각 서비스 PEP에서 공통 IAM API 사용.
- **AI 보안:** 별도 권한 저장소를 만들지 않고 IAM 정책을 확장.

### 상세 설계에서 결정할 항목

1. TypeDB 테넌트별 DB 분리 여부.
2. 기존 IAM 조건식(`now_am_cond`)의 새 정책 표현 형식.
3. 직접 권한·상속·DENY 충돌의 우선순위.
4. 권한 회수 즉시성 목표 및 동기화 지연 처리 방식.
5. 자원별 권한 범위 조회·배치 평가 API 계약.
6. TypeDB 장애 시 운영 정책과 복구 절차.

---

**결론:** `HR(RDB) + IAM(TypeDB 중심) + Java PDP + 도메인 PEP` 구성이 목표 아키텍처다. 기존 HR 및 도메인 데이터의 소유권은 유지하면서 IAM의 권한 원본과 관계 모델을 중앙화하고, 동일한 접근 제어 정책을 일반 API와 AI/RAG에 적용한다.


---

# Part II. AI·온톨로지 확장을 위한 장기 설계

## 14. 비전과 범위

현재 IAM을 단순 RBAC 데이터베이스 교체가 아니라 **Semantic Authorization Platform**으로 발전시킨다. HR의 사용자·조직 원본은 RDB에 유지하고, IAM은 TypeDB에 권한·정책·위임 관계를 저장한다. NCF는 문서 및 지식 원본을 소유하며, AI Agent와 RAG는 기존 IAM의 공통 PDP를 이용한다.

- **현재 필수:** User/Group/Role/Permission/Resource/Policy, 명시적 DENY, 자원 상속, 단건·배치 평가, 감사.
- **미래 확장:** AI Agent/ServiceAccount, 위임 범위, Tool/API 액션, Knowledge Entity, Provenance, Graph RAG, AI 전용 Intent·DLP.
- **비목표:** TypeDB가 인증, HR 마스터, 원문 저장, 벡터 검색, LLM 안전성 전부를 대체하지 않는다.

## 15. 세 가지 논리 그래프

```text
HR RDB ──동기화──> Identity Graph ─────┐
                                       │
IAM TypeDB ───────> Security Graph ────┼──> IAM PDP ──> ALLOW/DENY/Obligations
                                       │                      ▲
NCF / FLM / CMS ──> Knowledge Graph ───┘                      │
                                                   API / RAG / Agent PEP
```

| 그래프 | 소유권 | 주요 엔티티/관계 | 보안 원칙 |
|---|---|---|---|
| Identity | HR 원본, IAM 투영 | User, Group, Department, Membership | 인증된 불변 ID 사용, 최신 조직 상태 확인 |
| Security | IAM TypeDB 원본 | Role, Permission, Policy, Assignment, Delegation, DENY | 최종 허가는 IAM PDP, 기본 거부 |
| Knowledge | NCF/FLM/CMS 원본, 그래프 투영 | Document, Block, Chunk, Entity, Concept, DerivedFrom | 지식 연결은 권한 부여가 아님 |

초기에는 Security Graph와 Knowledge Graph를 **논리적·접근권한 측면에서 분리**한다. 같은 TypeDB 인프라를 사용하더라도 서비스 계정과 접근 경로를 분리한다. 지식 탐색 결과는 원본 자원 식별자로 IAM 평가를 거친다.

## 16. 확장 가능한 온톨로지의 핵심 추상화

### 16.1 Subject

`User`, `Group`, `Department`, `ServiceAccount`, `AiAgent`를 Subject의 하위 유형으로 취급한다. **Subject OID는 이름이나 이메일이 아닌 안정적인 식별자**를 사용한다. Agent는 실행 주체이자 위임받은 주체로 구분한다.

### 16.2 Resource

`Folder`, `File`, `CmsContent`, `Document`, `Block`, `Chunk`, `KnowledgeEntity`, `Api`, `Tool`, `ToolOperation`을 Resource로 모델링한다. 각 자원은 `resourceOid`, `resourceType`, `tenantScope`, `lifecycleStatus`, `sourceVersion`을 가진다. 원문·민감한 본문은 TypeDB에 저장하지 않는다.

### 16.3 Relation

- `member-of`: 사용자/그룹 소속
- `assigned-role`, `grants-permission`: 역할 할당과 권한 부여
- `contains`, `parent-of`: 자원 계층과 상속 가능 경로
- `delegates-to`: 사용자·서비스가 Agent에 위임한 범위
- `derived-from`, `extracted-from`: 지식과 원본 문서의 출처
- `uses-tool`, `acts-on-behalf-of`: Agent의 실행·대리 관계

**관계마다 의미가 다르다.** `contains`가 항상 권한 상속을 뜻하지 않으며, `derived-from`이 자동 접근 허용을 뜻하지 않는다. 상속 여부는 별도 정책으로 명시한다.

### 16.4 Policy

정책은 `subject`, `resource`, `action`, `effect`, `scope`, `condition`, `priority`, `validity`, `obligation`을 분리하여 표현한다. `DENY` 우선, 직접/상속 충돌, 정책 우선순위, 예외 및 기간 제한은 테스트 가능한 명세로 고정한다. TypeDB는 사실·관계·정책 원본을 보유하고, **IAM Java PDP가 최종 정책 결합과 외부 환경 조건을 평가**한다.

### 16.5 Provenance

```text
File → Document → Block → Chunk → Extracted Entity / Claim
                           └─────────── DerivedFrom ───────┘
```

파생 지식은 원본 자원 OID와 생성 버전, 추출 파이프라인 버전, 근거 범위를 추적한다. 여러 원본을 결합한 지식은 **독립적인 공개 정책 또는 모든 필수 원본에 대한 권한 확인**이 필요하다. 한 원본의 ALLOW를 전체 파생 지식에 전파하지 않는다.

## 17. AI Agent 권한 위임

Agent의 실효 권한은 다음의 교집합을 기본으로 한다.

```text
EffectiveAgentAccess =
    UserAllowedActions
  ∩ AgentAllowedActions
  ∩ DelegationScope
  ∩ EnvironmentAndIntentConstraints
  − ExplicitDenies
```

위임에는 `delegatorOid`, `agentOid`, `resourceScope`, `allowedActions`, `expiresAt`, `purpose`, `delegationId`, `revokedAt`을 포함한다. 사용자가 가진 권한을 Agent가 자동으로 모두 얻지 못하도록 한다. 사용자 인증 세션과 Agent 실행 자격을 구분하고, 도구 호출 시마다 PEP에서 권한을 재검증한다.

예시:

```text
사용자: 프로젝트 A 보고서 READ 허용
Agent: 문서 SUMMARY 및 내부 검색만 허용
위임: 프로젝트 A / 30분 / 외부 전송 금지
결과: 요약 가능, EXPORT·외부 API 전송 거부
```

Agent가 생성한 답변이나 실행 로그에도 민감한 원문이 남지 않도록 출력 통제·감사 정책을 별도로 적용한다.

## 18. Secure RAG와 Graph RAG

```text
질문/Agent 요청
    ↓
인증된 사용자·Agent·위임 컨텍스트 확정
    ↓
검색 범위 사전 제한(가능한 경우)
    ↓
Vector / Graph 후보 ID 조회
    ↓
IAM PDP batchCheck(candidate IDs, READ, context)
    ↓
허가된 ID에 대해서만 원문·Chunk 조회
    ↓
마스킹·DLP·프롬프트 주입 방어
    ↓
LLM 입력 및 응답
    ↓
출력 정책 검사·감사
```

- **벡터 검색:** 검색 후보의 내용이 LLM에 들어가기 전에 IAM이 검사한다.
- **Graph RAG:** 지식 관계로 탐색한 각 보호 대상 노드·엣지 및 그 원본 자원에 권한을 적용한다.
- **메타데이터 누출:** 비인가 문서의 제목, 존재 여부, 관계 경로도 민감할 수 있으므로 결과·오류·카운트 응답을 설계한다.
- **TOCTOU:** 권한 회수와 본문 조회 사이의 경합을 줄이기 위해 버전 확인 및 필요한 재검증을 적용한다.
- **출력 보호:** 입력 컨텍스트 필터만으로는 Prompt Injection, 학습된 지식의 재생성, 외부 도구 전송을 막을 수 없으므로 별도 통제가 필요하다.

## 19. IAM 공통 API 확장안

```java
public interface AuthorizationService {
    AuthorizationDecision check(AuthorizationRequest request);
    Map<String, AuthorizationDecision> checkBatch(
        AuthorizationContext context, List<ResourceRef> resources, String action);
    AccessibleResourcePage listAccessible(
        AuthorizationContext context, ResourceQuery query);
    AuthorizationDecision checkDelegatedAction(
        AuthorizationContext context, AgentRef agent, ResourceRef resource, String action);
}
```

`AuthorizationContext`에는 테넌트, 인증된 주체, 대리 Agent, 위임 ID, 목적, 환경 속성, 정책/데이터 버전이 포함된다. 클라이언트가 보낸 `subjectOid` 또는 `tenantId`를 신뢰하지 않고 인증 계층에서 확정한다. 결과는 `ALLOW`, `DENY`, `INDETERMINATE`, 사유 코드, 의무사항(마스킹 등), 정책 버전, 추적 ID를 포함한다. `INDETERMINATE`는 PEP에서 거부한다.

## 20. 멀티테넌트와 데이터 격리

HR·도메인 RDB의 스키마 기반 테넌트 격리를 유지하되, TypeDB의 실제 데이터베이스/스키마 격리 지원과 운영 비용을 확인하여 테넌트별 DB 또는 검증 가능한 동등한 격리 방식을 선택한다. 테넌트 간 자원 관계, 위임, 캐시 키, 검색 결과 혼합을 금지한다. 테넌트 이동과 공유가 필요한 경우에는 별도의 명시적 정책과 감사가 필요하다.

## 21. 개발 로드맵과 검증 게이트

| 단계 | 목표 | 완료 기준 |
|---|---|---|
| 0. 정책 명세 | 기존 IAM 의미 보존 | DENY·상속·기간·조건 테스트 케이스 확정 |
| 1. IAM 핵심 | TypeDB Role/Permission/Assignment | 기존 RDB PDP와 Shadow Evaluation 일치 |
| 2. 운영 전환 | IAM 단일 권한 원본 | 동기화·회수·장애·감사·롤백 검증 |
| 3. 자원 그래프 | CMS/FLM/NCF 계층 연동 | 배치 조회·목록 조회 성능 및 격리 검증 |
| 4. Secure RAG | Chunk 권한 필터 | 비인가 문서/메타데이터 LLM 유입 차단 |
| 5. Agent 위임 | Tool/API·위임 정책 | 사용자 권한 초과·만료·회수 시도 차단 |
| 6. Knowledge Graph | 개념·엔티티·출처 관계 | 다중 원본 파생 지식의 정책 검증 |
| 7. Graph RAG | 의미 탐색 + 권한 | 노드·엣지·출처 권한 및 응답 감사 |

**운영 필수 조건:** TypeDB 3.x 기능·TypeQL·드라이버 호환성 확인, 실제 데이터 분포 기반 부하 테스트, 장애 시 fail-closed, 권한 회수 지연 상한 정의, 재동기화·백업·복구 절차 확보. 그래프 DB 도입 자체가 정책 정확성이나 보안성을 보장하지 않는다.

## 22. 최종 설계 결론

1. **HR은 변경하지 않는다.** 사용자·조직·그룹 원본은 HR RDB에 둔다.
2. **IAM은 TypeDB를 권한 원본으로 사용한다.** 역할·권한·정책·할당·위임 관계를 관리한다.
3. **IAM Java PDP가 최종 허가를 판단한다.** TypeDB 관계 탐색과 ABAC/환경/우선순위 정책을 결합한다.
4. **CMS/FLM/NCF는 공통 IAM PEP를 사용한다.** 도메인 원본과 검색 인덱스는 유지한다.
5. **AI와 온톨로지는 동일한 보안 체계를 재사용한다.** Agent, Tool, Knowledge Entity, Provenance를 단계적으로 확장한다.
6. **지식 그래프와 보안 그래프의 의미·접근 경계를 유지한다.** 지식 관계가 권한을 자동 부여하지 않는다.

> 목표 플랫폼: **HR(RDB) + IAM(TypeDB·Java PDP) + Domain PEP + NCF(Knowledge Graph·Secure RAG) + AI Agent Delegation**
