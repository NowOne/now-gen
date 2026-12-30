# now-msa 통합 온톨로지 및 권한 아키텍처 설계서

**Version:** 5.0  
**작성일:** 2026-11-14  
**기준:** TypeDB 3.x  
**대상 시스템:** now-hr · now-iam · now-cms · NCF  
**권한 모델:** RBAC + ABAC + ReBAC + ACL  
**아키텍처:** RDB + TypeDB + Cache

---

# 1. 개요

## 1.1 목적

본 문서는 `now-msa`에서 사람, 조직, 그룹, 프로젝트, 역할, 권한, 문서 및 AI 지식 리소스를 통합 관리하기 위한 온톨로지와 권한 아키텍처를 정의한다.

TypeDB를 관계 기반 데이터 모델의 중심으로 사용하며, 기존 RDB와 Cache를 함께 활용한다.

주요 목표는 다음과 같다.

1. 내부 직원과 외부 관계자를 통합 관리한다.
    
2. 회사·부서·가상 그룹을 공통 조직 모델로 관리한다.
    
3. 조직 계층을 `organization-hierarchy`로 통합한다.
    
4. 사람의 신분을 고정된 타입이 아닌 관계로 표현한다.
    
5. RBAC, ABAC, ReBAC, ACL을 통합한다.
    
6. 조직 및 리소스 계층의 권한 상속을 제어한다.
    
7. 프로젝트와 문서의 관계 기반 접근을 지원한다.
    
8. CMS 및 NCF의 문서·블록·청크 권한을 관리한다.
    
9. 실시간 권한 평가에 Cache를 활용한다.
    
10. 멀티테넌트 환경에서 데이터와 권한을 격리한다.
    

## 1.2 핵심 설계 원칙

|영역|원칙|
|---|---|
|권한 주체|Principal|
|사람|Person|
|사람의 신분|Relation|
|조직|Organization|
|회사|Company|
|그룹|Group|
|조직 계층|organization-hierarchy|
|조직 소속|organization-membership|
|역할 기반 권한|RBAC|
|속성 기반 권한|ABAC|
|관계 기반 권한|ReBAC|
|명시적 권한|ACL|
|권한 정책|AccessPolicy|
|리소스|Resource|
|HR 원본|RDB|
|관계 저장·탐색|TypeDB|
|최종 권한 판단|now-iam|
|성능 최적화|Cache|
|기본 접근 정책|Default Deny|

**객체의 타입, 객체 간 관계, 권한 부여, 권한 상속은 서로 독립적인 개념으로 관리한다.**

---

# 2. 전체 아키텍처

```
┌──────────────────────────────────────────────┐
│                   now-msa                    │
│                                              │
│  now-hr                                      │
│  ├── Person                                  │
│  ├── Company                                 │
│  ├── Department                              │
│  ├── Group                                   │
│  └── Employment / Affiliation                │
│                                              │
│  now-iam                                     │
│  ├── Role                                    │
│  ├── Permission                              │
│  ├── PermissionGrant                         │
│  └── AccessPolicy                            │
│                                              │
│  now-cms                                     │
│  ├── Folder                                  │
│  └── Document                                │
│                                              │
│  NCF                                         │
│  ├── Document                                │
│  ├── KnowledgeBlock                          │
│  └── KnowledgeChunk                          │
└──────────────────────┬───────────────────────┘
                       │
                       ▼
              Ontology Sync Service
                       │
                       ▼
┌──────────────────────────────────────────────┐
│                    TypeDB                    │
│                                              │
│  Principal Ontology                          │
│  Organization Ontology                       │
│  Affiliation Ontology                        │
│  Project Ontology                            │
│  IAM Ontology                                │
│  Resource Ontology                           │
│                                              │
│  Relationship Traversal                      │
│  Authorization Facts                         │
└──────────────────────┬───────────────────────┘
                       │
                       ▼
┌──────────────────────────────────────────────┐
│                   now-iam                    │
│                                              │
│  Authorization Service                       │
│       │                                      │
│       ├── RBAC Evaluator                     │
│       ├── ABAC Evaluator                     │
│       ├── ReBAC Evaluator                    │
│       └── ACL Evaluator                      │
│       │                                      │
│       ▼                                      │
│  Policy Decision Point                       │
│       │                                      │
│       ▼                                      │
│  Permission Cache                            │
│       │                                      │
│       ▼                                      │
│  ALLOW / DENY                                │
└──────────────────────────────────────────────┘
```

TypeDB는 권한 판단에 필요한 관계와 사실을 저장하고 탐색한다.

최종 권한 결정은 `now-iam`이 담당한다.

---

# 3. 전체 Entity 계층

```
Principal (abstract)
│
├── Person
│
└── Organization (abstract)
    │
    ├── Company
    │
    └── Group (abstract)
        │
        ├── Department
        │
        └── VirtualGroup (abstract)
            │
            ├── PermissionGroup
            ├── TemporaryGroup
            ├── ProjectGroup
            └── DynamicGroup


UserAccount


Role (abstract)
├── OrganizationRole
├── ProjectRole
└── SecurityRole


Resource (abstract)
├── Folder
├── Document
├── KnowledgeBlock
├── KnowledgeChunk
└── ApplicationResource


Project

Position

JobGrade

Permission

AccessPolicy
```

## 3.1 Entity 정의

|Entity|상위 타입|설명|
|---|---|---|
|Principal|-|권한 주체|
|Person|Principal|사람|
|Organization|Principal|조직|
|Company|Organization|회사|
|Group|Organization|그룹|
|Department|Group|공식 부서|
|VirtualGroup|Group|가상 그룹|
|PermissionGroup|VirtualGroup|권한 그룹|
|TemporaryGroup|VirtualGroup|임시 그룹|
|ProjectGroup|VirtualGroup|프로젝트 그룹|
|DynamicGroup|VirtualGroup|동적 그룹|
|UserAccount|-|로그인 계정|
|Role|-|역할|
|OrganizationRole|Role|조직 역할|
|ProjectRole|Role|프로젝트 역할|
|SecurityRole|Role|보안 역할|
|Resource|-|접근 대상|
|Folder|Resource|폴더|
|Document|Resource|문서|
|KnowledgeBlock|Resource|지식 블록|
|KnowledgeChunk|Resource|지식 청크|
|ApplicationResource|Resource|애플리케이션 리소스|
|Project|-|프로젝트|
|Position|-|직책|
|JobGrade|-|직급|
|Permission|-|권한 정의|
|AccessPolicy|-|접근 정책|

총 **27개 Entity 타입**을 기본 모델로 사용한다.

---

# 4. Principal 모델

## 4.1 Principal

`Principal`은 접근 권한을 부여받을 수 있는 주체다.

```
Principal
├── Person
└── Organization
```

주요 속성:

|Attribute|타입|설명|
|---|---|---|
|oid|string|식별자|
|name|string|이름|
|description|string|설명|
|item-status|string|상태|

Principal은 다음 관계에 참여한다.

- role-assignment
    
- permission-grant
    
- resource-ownership
    

## 4.2 Person

Person은 사람 자체를 표현한다.

직원, 계약자, 협력사 관계자, 고객, 자문위원을 별도의 Person 하위 타입으로 고정하지 않는다.

```
Person : 김철수
│
├── Employment → NowOne
│
├── AdvisoryEngagement → 외부회사 A
│
└── ProjectMembership → NCF
```

한 사람이 여러 회사와 여러 관계를 동시에 가질 수 있다.

---

# 5. Affiliation 모델

사람의 업무상 신분은 관계로 표현한다.

```
Person
│
├── Employment ────────────── Company
│
├── ContractEngagement ───── Company
│
├── PartnerAffiliation ───── Company
│
├── CustomerRelationship ─── Company
│
└── AdvisoryEngagement ───── Company
```

## 5.1 관계 정의

|Relation|설명|
|---|---|
|employment|고용 관계|
|contract-engagement|외부 계약 관계|
|partner-affiliation|협력사 관계|
|customer-relationship|고객 관계|
|advisory-engagement|자문 관계|

## 5.2 Employment

고용 관계는 회사별로 관리한다.

주요 속성:

```
oid
employee-no
employment-type
employment-status
start-time
end-time
```

## 5.3 외부 관계

외부 계약자, 협력사 관계자, 고객, 자문위원은 관계별로 유효 기간과 상태를 관리한다.

```
oid
relationship-status
start-time
end-time
```

외부 관계가 종료되면 해당 관계를 근거로 부여한 권한도 더 이상 유효하지 않아야 한다.

다만 Person의 다른 유효한 관계에 의해 부여된 권한까지 자동으로 제거하지 않는다.

---

# 6. Organization 모델

## 6.1 구조

```
Organization
│
├── Company
│
└── Group
    │
    ├── Department
    │
    └── VirtualGroup
        ├── PermissionGroup
        ├── TemporaryGroup
        ├── ProjectGroup
        └── DynamicGroup
```

## 6.2 Organization Hierarchy

모든 조직 계층은 하나의 관계로 표현한다.

```
organization-hierarchy
│
├── parent : Organization
└── child  : Organization
```

기존 `group-hierarchy`는 사용하지 않는다.

## 6.3 HierarchyType

|값|설명|
|---|---|
|STRUCTURAL|공식 조직 계층|
|GROUP|그룹 중첩|
|OWNERSHIP|조직 소유·관리 관계|
|CORPORATE|회사 간 지배 관계|

예시:

```
Company : NowOne
│
├── [STRUCTURAL] 개발본부
│   │
│   ├── [STRUCTURAL] 개발1팀
│   └── [STRUCTURAL] 개발2팀
│
├── [OWNERSHIP] AI연구그룹
│
└── [OWNERSHIP] 보안관리그룹
    │
    └── [GROUP] 문서관리그룹
```

## 6.4 Organization Membership

사람의 조직 소속은 별도 관계로 관리한다.

```
organization-membership
│
├── member : Person
└── organization : Organization
```

예시:

```
Person : 김철수
│
├── 개발1팀
├── AI연구그룹
└── 보안점검TF
```

조직 계층과 조직 소속은 구분한다.

---

# 7. Project 모델

Project는 업무 단위의 독립적인 객체다.

```
Project : NCF
│
├── ProjectMembership : 김철수
├── ProjectMembership : 박민수
└── ProjectMembership : 이영희
```

## 7.1 ProjectMembership

```
project-membership
│
├── member : Person
└── project : Project
```

## 7.2 ProjectResource

ReBAC을 위해 프로젝트와 리소스를 연결하는 관계를 추가한다.

```
project-resource
│
├── project : Project
└── resource : Resource
```

예시:

```
Project : NCF
│
├── Document : NCF 아키텍처
├── Document : NCF 보안설계
└── Folder : NCF 프로젝트 문서
```

이 관계를 통해 프로젝트 참여자가 프로젝트 소속 문서에 접근할 수 있는지 평가할 수 있다.

단, 프로젝트 참여 사실만으로 자동 허용하지 않는다.

---

# 8. IAM 권한 모델

## 8.1 통합 권한 구조

```
                  Authorization
                        │
        ┌───────────────┼───────────────┐
        │               │               │
        ▼               ▼               ▼
       RBAC            ABAC            ReBAC
        │               │               │
       Role          Attribute      Relationship
        │               │               │
        └───────────────┼───────────────┘
                        │
                        ▼
                       ACL
                        │
                        ▼
                  AccessPolicy
                        │
                        ▼
                 Policy Decision
                        │
                        ▼
                   ALLOW/DENY
```

RBAC, ABAC, ReBAC, ACL은 독립적으로 적용할 수 있지만 최종 판단은 공통 정책 엔진에서 수행한다.

---

# 9. RBAC

RBAC은 역할을 기준으로 권한을 판단한다.

## 9.1 Role 계층

```
Role
├── OrganizationRole
├── ProjectRole
└── SecurityRole
```

## 9.2 관계

```
Principal
    │
    ▼
role-assignment
    │
    ▼
Role
    │
    ▼
role-permission
    │
    ▼
Permission
```

예시:

```
Person : 김철수
    │
    └── Role : PROJECT_MANAGER
                │
                ├── DOCUMENT_READ
                ├── DOCUMENT_WRITE
                └── DOCUMENT_APPROVE
```

## 9.3 Role Scope
 - `scope`는 Entity 타입이 아닌 `role-assignment:scope` **관계 역할**이다. 해당 역할에는 실제 Entity가 참여한다.
 - Scope 누락은 전역 권한으로 간주하지 않는다. 누락·해석 불가·만료·상태 이상은 **DENY**한다.
 - `global-scope`는 **현재 테넌트 전체**다. 플랫폼의 여러 테넌트를 넘는 권한이 아니다.
 - Scope의 하위 조직·리소스까지 자동 상속하지 않는다. 명시적인 정책 및 `inheritance-enabled`로 결정한다.

### Scope 모델

```text
role-assignment (relation)
 ├─ assignee : principal        [1]
 ├─ role     : role             [1]
 └─ scope    :                  [1]
      ├─ global-scope           (tenant-wide)
      ├─ organization           (company / department / virtual group ...)
      ├─ project
      └─ resource               (folder / document / block / chunk ...)
```

`@card(1)`은 관계 인스턴스당 참여자 수에 대한 제약을 의도한다. 한 프로젝트·문서는 수많은 역할 부여의 Scope로 재사용될 수 있으므로 Entity의 `plays` 측에 `@card(1)`을 두지 않는다. 실제 TypeDB 버전에서 지원되는 선언 위치와 정확한 문법을 검증해야 한다.

### Scope별 의미

| Scope 대상 | 예시 | 기본 권한 적용 | 확장 조건 |
|---|---|---|---|
| `global-scope` | Tenant A의 관리자 | Tenant A 전체 | 정책상 리소스·행위 제한은 여전히 적용 |
| `organization` | 개발1팀 관리자 | 개발1팀 | 하위 조직 포함 여부는 별도 정책 |
| `project` | NCF 프로젝트 관리자 | NCF 프로젝트 | 프로젝트에 속한 리소스 적용 여부는 `project-resource`와 정책으로 판단 |
| `resource` | DOC001 편집자 | DOC001 | 하위 Block/Chunk는 상속 정책 필요 |

**중요:** Scope는 권한을 자동 생성하지 않는다. `role-permission`의 Permission과 PDP의 정책 평가가 함께 충족되어야 허용된다.

### 권한 부여 예시

- `(김철수, PROJECT_MANAGER, Project(NCF))`
- `(이영희, DEPARTMENT_MANAGER, Department(개발1팀))`
- `(박민수, DOCUMENT_EDITOR, Document(DOC001))`
- `(관리자, SYSTEM_ADMIN, GlobalScope(Tenant A))`

동일 인물·역할이 서로 다른 Scope에 여러 번 부여될 수 있다. `role-assignment.oid`는 각 부여 인스턴스의 식별자다.

---

# 10. ABAC

ABAC은 속성과 조건을 기반으로 권한을 평가한다.

## 10.1 주요 속성

|구분|속성|
|---|---|
|Person|security-clearance|
|Resource|classification-level|
|Request|access-ip|
|Request|request-time|
|Employment|employment-status|
|Contract|relationship-status|
|Account|account-status|

## 10.2 평가 예시

```
Person
    security-clearance = 3

Document
    classification-level = 2

Request
    access-ip = 10.10.1.20
```

정책:

```
security-clearance >= classification-level

AND

access-ip ∈ InternalNetwork
```

조건이 충족되면 해당 ABAC 정책은 허용 조건을 만족한 것으로 평가한다.

다른 필수 조건이나 명시적 DENY가 있다면 최종 결과는 달라질 수 있다.

---

# 11. ReBAC

## 11.1 정의

ReBAC(Relationship-Based Access Control)은 사용자와 리소스 사이의 관계를 기반으로 접근 권한을 판단하는 모델이다.

RBAC은 역할을 평가하고, ABAC은 속성을 평가한다.

ReBAC은 **관계 경로가 존재하고 해당 경로가 정책상 허용되는지** 평가한다.

## 11.2 기본 구조

```
Principal
    │
    ▼
Relationship
    │
    ▼
Organization / Project / Resource
    │
    ▼
Relationship
    │
    ▼
Resource
```

## 11.3 ReBAC에 사용하는 관계

|Relation|활용|
|---|---|
|employment|직원 관계|
|contract-engagement|계약 관계|
|organization-membership|조직 소속|
|organization-hierarchy|조직 계층|
|project-membership|프로젝트 참여|
|project-resource|프로젝트 리소스|
|resource-ownership|리소스 소유|
|resource-hierarchy|리소스 계층|
|department-manager|부서장|
|employee-supervisor|상급자|
|role-assignment|역할 관계|
|permission-grant|명시적 권한 관계|

ReBAC은 새로운 Person 또는 Resource 타입을 요구하지 않는다.

기존 온톨로지의 관계를 조합하여 구현한다.

---

# 12. ReBAC 정책 모델

## 12.1 핵심 구성 요소

ReBAC 정책은 다음 요소로 구성한다.

```
ReBAC Policy
│
├── Subject
├── Resource
├── Action
├── RelationPath
├── Conditions
└── Effect
```

|요소|설명|
|---|---|
|Subject|접근 주체|
|Resource|접근 대상|
|Action|READ, WRITE 등|
|RelationPath|허용된 관계 경로|
|Conditions|유효 기간 및 추가 조건|
|Effect|ALLOW / DENY|

## 12.2 관계 경로

관계 경로는 여러 Relation을 연결하여 정의한다.

예시:

```
Person
  → project-membership
  → Project
  → project-resource
  → Document
```

이 경로가 존재하면 프로젝트 참여자가 프로젝트 문서와 연결되어 있다는 사실을 확인할 수 있다.

그러나 관계가 존재하는 것만으로 접근을 허용하지 않는다.

반드시 해당 관계 경로를 허용하는 정책이 있어야 한다.

## 12.3 정책 식별자

관계 경로를 임의의 문자열로 실행하지 않고, 사전에 정의된 정책 식별자를 사용한다.

예시:

```
PROJECT_MEMBER_READ
RESOURCE_OWNER_WRITE
DEPARTMENT_MANAGER_APPROVE
ORGANIZATION_MEMBER_READ
FOLDER_DESCENDANT_READ
```

각 정책 식별자는 검증된 관계 탐색 로직과 연결한다.

이를 통해 정책 오류와 임의 관계 경로 실행 위험을 줄인다.

---

# 13. ReBAC 사용 사례

## 13.1 프로젝트 참여자 문서 조회

관계:

```
Person : 김철수
    │
    ▼
project-membership
    │
    ▼
Project : NCF
    │
    ▼
project-resource
    │
    ▼
Document : NCF 설계서
```

정책:

```
Policy : PROJECT_MEMBER_READ

Subject : Person
Resource : Document
Action : READ

RelationPath :
    project-membership
    → project-resource

Effect : ALLOW
```

조건:

1. 프로젝트 참여 관계가 유효해야 한다.
    
2. 프로젝트와 문서의 관계가 존재해야 한다.
    
3. 정책이 활성화되어 있어야 한다.
    
4. 명시적 DENY가 없어야 한다.
    

---

## 13.2 문서 소유자 수정

관계:

```
Person : 김철수
    │
    ▼
resource-ownership
    │
    ▼
Document : 기술설계서
```

정책:

```
Policy : RESOURCE_OWNER_WRITE

Action : WRITE

RelationPath :
    resource-ownership

Effect : ALLOW
```

문서 소유자에게 수정 권한을 부여할 수 있다.

단, 문서가 잠금 상태이거나 승인 완료 상태라면 ABAC 또는 도메인 정책에서 수정을 차단할 수 있다.

---

## 13.3 부서장 승인

관계:

```
Person : 김철수
    │
    ▼
department-manager
    │
    ▼
Department : 개발1팀
    │
    ▼
organization-membership
    │
    ▼
Person : 이영희
    │
    ▼
resource-ownership
    │
    ▼
Document : 업무보고서
```

정책:

```
Policy : DEPARTMENT_MANAGER_APPROVE

Action : APPROVE

RelationPath :
    department-manager
    → organization-membership
    → resource-ownership

Effect : ALLOW
```

조건:

- 김철수가 해당 부서의 유효한 관리자여야 한다.
    
- 이영희가 해당 부서의 유효한 구성원이어야 한다.
    
- 문서가 이영희의 승인 대상 업무 문서여야 한다.
    
- 승인 가능한 문서 상태여야 한다.
    

문서 소유 관계만으로 업무보고서 여부를 판단하지 않는다. 문서 유형이나 업무 관계를 추가로 검증한다.

---

## 13.4 협력사 계약자 접근

관계:

```
Person : 박민수
│
├── Employment
│   └── Company : 협력사 A
│
├── ContractEngagement
│   └── Company : NowOne
│
└── ProjectMembership
    └── Project : NCF
              │
              ▼
        project-resource
              │
              ▼
        Document : NCF 설계서
```

정책:

```
Policy : CONTRACTOR_PROJECT_READ

Action : READ

RelationPath :
    contract-engagement
    + project-membership
    + project-resource

Effect : ALLOW
```

조건:

- 계약 관계가 유효해야 한다.
    
- 프로젝트 참여 관계가 유효해야 한다.
    
- 프로젝트 문서에 대한 접근 정책이 존재해야 한다.
    
- 계약 범위가 요청한 리소스를 포함해야 한다.
    

계약 종료 후에는 해당 관계를 근거로 한 권한을 거부한다.

---

## 13.5 폴더 하위 문서 접근

관계:

```
Person : 김철수
    │
    ▼
permission-grant
    │
    ▼
Folder : 개발문서
    │
    ▼
resource-hierarchy
    │
    ▼
Document : 설계서
```

정책:

```
Policy : FOLDER_DESCENDANT_READ

Action : READ

RelationPath :
    permission-grant
    → resource-hierarchy

Effect : ALLOW
```

조건:

- 폴더 READ 권한이 유효해야 한다.
    
- 해당 권한의 하위 리소스 상속이 허용되어야 한다.
    
- 하위 문서에 명시적 DENY가 없어야 한다.
    

---

# 14. ACL

ACL은 특정 Principal과 Resource 사이에 명시적으로 부여된 권한이다.

```
Principal
    │
    ▼
permission-grant
    │
    ├── Resource
    ├── Permission
    ├── ALLOW / DENY
    └── Validity
```

예시:

```
김철수
    → 설계서
    → WRITE
    → ALLOW

이영희
    → 설계서
    → READ
    → DENY
```

ACL은 직접 권한을 표현하는 방식이며, 최종 정책 결정 시 RBAC·ABAC·ReBAC 결과와 함께 평가한다.

---

# 15. AccessPolicy 통합

## 15.1 정책 유형

|PolicyType|설명|
|---|---|
|RBAC|역할 기반|
|ABAC|속성 기반|
|REBAC|관계 기반|
|ACL|명시적 권한|
|COMPOSITE|복합 정책|

## 15.2 AccessPolicy 속성

|Attribute|설명|
|---|---|
|oid|정책 ID|
|policy-code|정책 코드|
|policy-type|정책 유형|
|policy-priority|우선순위|
|policy-effect|ALLOW / DENY|
|evaluation-mode|평가 방식|
|item-status|상태|

## 15.3 복합 정책

예를 들어 다음과 같은 정책을 정의할 수 있다.

```
Policy : NCF_DOCUMENT_READ

조건:

RBAC:
    PROJECT_MEMBER 역할 보유

AND

ReBAC:
    프로젝트와 문서의 관계 존재

AND

ABAC:
    사용자 보안 등급 >= 문서 보안 등급

AND

Account:
    계정 활성 상태

결과:
    ALLOW
```

복합 정책의 조건 결합은 `AND`, `OR` 및 정책별 필수 조건으로 명시한다.

정책 우선순위만으로 모든 충돌을 해결하지 않는다.

---

# 16. 권한 평가 흐름

```
AccessRequest
      │
      ▼
Tenant Validation
      │
      ▼
Authentication Validation
      │
      ▼
Principal Resolution
      │
      ▼
Account / Relationship Validation
      │
      ▼
Permission Cache Lookup
      │
      ├── Valid HIT ───────────────┐
      │                            │
      ▼                            │
RBAC Evaluation                    │
      │                            │
      ▼                            │
ABAC Evaluation                    │
      │                            │
      ▼                            │
ReBAC Evaluation                   │
      │                            │
      ▼                            │
ACL Evaluation                     │
      │                            │
      ▼                            │
Policy Combination                 │
      │                            │
      ▼                            │
Explicit DENY Resolution           │
      │                            │
      ▼                            │
Cache Update                       │
      │                            │
      └────────────┬───────────────┘
                   │
                   ▼
              ALLOW / DENY
```

캐시 적중 시에도 계정 비활성화, 권한 회수, 정책 변경과 관련된 무효화 상태를 반영해야 한다.

---

# 17. 권한 결정 규칙

## 17.1 기본 원칙

1. 기본 접근은 DENY다.
    
2. 명시적 DENY가 우선한다.
    
3. 비활성 계정은 접근할 수 없다.
    
4. 종료된 고용·계약 관계는 권한 근거로 사용하지 않는다.
    
5. 조직 계층 자체는 권한을 부여하지 않는다.
    
6. ReBAC 관계 경로 자체는 권한을 부여하지 않는다.
    
7. 권한을 허용하는 활성 정책이 필요하다.
    
8. 리소스 상속은 별도 정책에 따른다.
    
9. 테넌트 경계를 넘는 권한 상속은 기본적으로 금지한다.
    
10. 권한 판단에 필요한 데이터가 불확실하면 안전하게 DENY한다.
    

## 17.2 권한 충돌

|조건|결과|
|---|---|
|ALLOW 없음|DENY|
|ALLOW 존재|다른 필수 조건 확인|
|ALLOW + Explicit DENY|DENY|
|관계 만료|해당 관계 기반 권한 무효|
|정책 비활성|해당 정책 무효|
|계정 비활성|DENY|
|필수 ABAC 조건 실패|DENY|

단순히 각 평가기의 ALLOW를 OR로 결합하지 않는다.

정책별로 필수 조건과 허용 조건을 명확히 구분한다.

---

# 18. 조직 및 리소스 권한 상속

## 18.1 Organization Hierarchy

```
organization-hierarchy
│
├── hierarchy-type
├── inheritance-enabled
├── inheritance-direction
└── inheritance-scope
```

## 18.2 기본 정책

|HierarchyType|기본 상속|
|---|---|
|STRUCTURAL|정책에 따라|
|GROUP|정책에 따라|
|OWNERSHIP|차단|
|CORPORATE|차단|

## 18.3 Resource Hierarchy

```
Folder
  │
  ▼
Document
  │
  ▼
KnowledgeBlock
  │
  ▼
KnowledgeChunk
```

권한 상속은 리소스 계층 관계와 PermissionGrant의 상속 설정을 함께 평가한다.

민감한 문서나 청크는 상속을 차단하거나 별도 정책을 적용할 수 있다.

---

# 19. 전체 Relation 목록

|번호|Relation|역할|
|---|---|---|
|1|employment|고용|
|2|contract-engagement|외부 계약|
|3|partner-affiliation|협력사 관계|
|4|customer-relationship|고객 관계|
|5|advisory-engagement|자문 관계|
|6|account-ownership|계정 소유|
|7|organization-hierarchy|조직 계층|
|8|organization-membership|조직 소속|
|9|department-manager|부서장|
|10|employee-supervisor|상급자|
|11|position-assignment|직책|
|12|grade-assignment|직급|
|13|project-membership|프로젝트 참여|
|14|project-resource|프로젝트 리소스|
|15|role-assignment|역할 부여|
|16|role-permission|역할 권한|
|17|permission-grant|직접 권한|
|18|grant-permission|권한 종류 연결|
|19|resource-hierarchy|리소스 계층|
|20|resource-ownership|리소스 소유|
|21|policy-assignment|정책 적용|

**기본 Relation은 총 21종이다.**

`group-hierarchy`는 사용하지 않는다.

---

# 20. TypeDB 논리 스키마

이 장의 TypeQL은 설계 초안이다. TypeDB 3.14.x에서 실행 검증을 완료한 스키마가 아니므로, 실제 적용 전 문법·상속·역할 제약을 검증해야 한다.

## 20.1 Principal 및 Organization

```
define

entity principal @abstract,
    owns oid @key,
    owns name,
    owns item-status,
    plays role-assignment:assignee,
    plays permission-grant:grantee,
    plays resource-ownership:owner;

entity person extends principal,
    owns email,
    plays employment:employee,
    plays contract-engagement:contractor,
    plays partner-affiliation:representative,
    plays customer-relationship:customer,
    plays advisory-engagement:advisor,
    plays organization-membership:member,
    plays project-membership:member;

entity organization extends principal @abstract,
    owns organization-code,
    plays organization-hierarchy:parent,
    plays organization-hierarchy:child,
    plays organization-membership:organization;

entity company extends organization,
    owns company-code;

entity group extends organization @abstract,
    owns group-code;

entity department extends group,
    owns department-code;

entity virtual-group extends group @abstract;

entity permission-group extends virtual-group;

entity temporary-group extends virtual-group;

entity project-group extends virtual-group;

entity dynamic-group extends virtual-group;
```

여기에 표시된 선언은 핵심 구조를 보여주기 위한 것이다. 전체 역할 선언과 속성 정의는 통합 스키마에서 완성해야 한다.

## 20.2 Organization Hierarchy

```
define

attribute hierarchy-type, value string;
attribute inheritance-enabled, value boolean;
attribute inheritance-direction, value string;
attribute inheritance-scope, value string;

relation organization-hierarchy,
    relates parent,
    relates child,
    owns oid @key,
    owns hierarchy-type,
    owns inheritance-enabled,
    owns inheritance-direction,
    owns inheritance-scope;
```

## 20.3 ProjectResource

```
define

relation project-resource,
    relates project,
    relates resource;
```

Project와 Resource에는 해당 역할 참여 선언이 필요하다.

## 20.4 AccessPolicy

```
define

attribute policy-code, value string;
attribute policy-type, value string;
attribute policy-priority, value integer;
attribute policy-effect, value string;
attribute evaluation-mode, value string;
attribute relation-path-code, value string;

entity access-policy,
    owns oid @key,
    owns name,
    owns policy-code,
    owns policy-type,
    owns policy-priority,
    owns policy-effect,
    owns evaluation-mode,
    owns relation-path-code,
    owns item-status;
```

`relation-path-code`는 실행 가능한 임의 쿼리가 아니라, `now-iam`에 등록된 관계 평가 규칙의 식별자다.

---

# 21. ReBAC 평가 서비스

## 21.1 서비스 구성

```
now-iam
│
├── AuthorizationService
│
├── PolicyDecisionService
│
├── RbacEvaluator
│
├── AbacEvaluator
│
├── RebacEvaluator
│
├── AclEvaluator
│
├── RelationshipQueryService
│
└── PermissionCacheService
```

## 21.2 ReBAC Evaluator

역할:

1. 요청한 Principal을 확인한다.
    
2. 적용 가능한 ReBAC 정책을 조회한다.
    
3. 정책의 관계 경로 식별자를 확인한다.
    
4. TypeDB에서 해당 관계를 탐색한다.
    
5. 관계의 유효 기간과 상태를 확인한다.
    
6. 정책 조건을 평가한다.
    
7. 정책 평가 결과를 반환한다.
    

ReBAC Evaluator는 최종 ALLOW를 단독으로 결정하지 않는다.

최종 판단은 PolicyDecisionService가 담당한다.

## 21.3 관계 경로 등록

예시:

```
PROJECT_MEMBER_READ
    project-membership
    → project-resource

RESOURCE_OWNER_WRITE
    resource-ownership

DEPARTMENT_MANAGER_APPROVE
    department-manager
    → organization-membership
    → resource-ownership

FOLDER_DESCENDANT_READ
    permission-grant
    → resource-hierarchy
```

관계 경로는 사전에 정의하고 검증한다.

무제한 재귀 탐색이나 임의의 관계 조합을 허용하지 않는다.

---

# 22. Cache 전략

## 22.1 기본 구조

```
Authorization Request
          │
          ▼
    Permission Cache
          │
      ┌───┴───┐
      │       │
     HIT     MISS
      │       │
      │       ▼
      │   TypeDB Query
      │       │
      │       ▼
      │   Policy Evaluation
      │       │
      │       ▼
      │   Cache Update
      │       │
      └───┬───┘
          │
          ▼
      ALLOW/DENY
```

## 22.2 캐시 대상

|항목|권장 방식|
|---|---|
|단순 RBAC|Cache|
|메뉴 권한|Cache|
|API 권한|Cache|
|조직 구성원|관계 조회 결과 Cache|
|프로젝트 구성원|관계 조회 결과 Cache|
|복잡한 ReBAC|TypeDB + Cache|
|문서 권한|TypeDB + Cache|
|청크 권한|사전 필터 + 검증|
|동적 ABAC|요청 속성에 따라 재평가|

## 22.3 캐시 키

캐시 키에는 최소한 다음 정보를 고려한다.

```
tenant
principal
resource
action
policy-version
relationship-version
```

IP나 요청 시간처럼 동적으로 변하는 조건은 단순한 권한 결과 캐시에 포함하기 어렵다.

따라서 동적 조건은 매 요청에서 재평가하거나, 안전한 범위의 캐시 정책을 별도로 정의한다.

## 22.4 캐시 무효화

다음 이벤트에서 관련 캐시를 무효화한다.

- 조직 이동
    
- 그룹 구성원 변경
    
- 역할 변경
    
- 권한 변경
    
- 프로젝트 참여 변경
    
- 프로젝트 리소스 변경
    
- 계약 종료
    
- 고용 종료
    
- 정책 변경
    
- 문서 권한 변경
    

권한 회수 이벤트는 일반 데이터 변경보다 우선적으로 처리한다.

---

# 23. NCF 및 AI 보안

## 23.1 RAG 권한 필터링

```
User Question
      │
      ▼
Vector Search
      │
      ▼
Candidate Chunks
      │
      ▼
Authorization Service
      │
      ├── RBAC
      ├── ABAC
      ├── ReBAC
      └── ACL
      │
      ▼
Authorized Chunks
      │
      ▼
LLM Context
      │
      ▼
Response
```

권한이 없는 청크는 LLM에 전달하지 않는다.

## 23.2 ReBAC 활용

예를 들어 사용자가 NCF 프로젝트 구성원이라면 다음 관계를 확인할 수 있다.

```
Person
  → ProjectMembership
  → Project
  → ProjectResource
  → Document
  → ResourceHierarchy
  → KnowledgeChunk
```

이 관계 경로를 통해 프로젝트 참여자가 특정 청크에 접근할 수 있는지 평가한다.

단, 문서·청크 보안 등급과 명시적 DENY를 추가로 확인한다.

---

# 24. RDB와 TypeDB 매핑

## 24.1 HR

|RDB|TypeDB|
|---|---|
|now_hr_user|Person|
|now_hr_group (DEPT)|Department|
|now_hr_group (PERM)|PermissionGroup|
|now_hr_group (TEMP_ROLE)|TemporaryGroup|
|now_hr_group.parent_oid|organization-hierarchy|
|now_hr_group_user|organization-membership|
|now_hr_user.group_oid|기본 조직 소속|
|고용 정보|employment|

## 24.2 IAM

|RDB|TypeDB|
|---|---|
|now_am_role|SecurityRole|
|now_am_perm|Permission|
|now_am_role_subject|role-assignment|
|now_am_role_perm|role-permission|
|now_am_perm_subject|permission-grant|

## 24.3 CMS

|CMS|TypeDB|
|---|---|
|now_cms_cnt|Document|
|문서 소유자|resource-ownership|
|폴더·문서 관계|resource-hierarchy|
|프로젝트 문서 관계|project-resource|

## 24.4 NCF

|NCF|TypeDB|
|---|---|
|Document|Document|
|Block|KnowledgeBlock|
|Chunk|KnowledgeChunk|
|문서·블록·청크 계층|resource-hierarchy|

---

# 25. 멀티테넌트

## 25.1 RDB

테넌트별 Schema 분리를 사용한다.

```
PostgreSQL
├── tenant_a
└── tenant_b
```

## 25.2 TypeDB

테넌트별 데이터베이스 분리를 우선 검토한다.

```
TypeDB
├── tenant_a_db
└── tenant_b_db
```

## 25.3 권한 격리

테넌트 간 다음 관계를 기본적으로 허용하지 않는다.

- organization-hierarchy
    
- organization-membership
    
- role-assignment
    
- permission-grant
    
- project-resource
    
- resource-hierarchy
    

테넌트 간 공유가 필요한 경우 명시적인 공유 모델과 별도의 권한 정책을 사용한다.

---

# 26. 데이터 동기화

```
RDB / CMS / NCF
       │
       ▼
Domain Event
       │
       ▼
Ontology Sync Service
       │
       ▼
TypeDB
       │
       ▼
Permission Cache Invalidation
```

## 주요 이벤트

|이벤트|처리|
|---|---|
|PersonChanged|사람 정보 갱신|
|EmploymentChanged|고용 관계 갱신|
|OrganizationMoved|조직 계층 갱신|
|MembershipChanged|조직 소속 갱신|
|ProjectMembershipChanged|프로젝트 참여 갱신|
|ProjectResourceChanged|프로젝트 리소스 갱신|
|RoleChanged|역할 갱신|
|PermissionChanged|권한 갱신|
|PolicyChanged|정책 갱신|
|ResourceMoved|리소스 계층 갱신|
|AccessRevoked|권한 회수|

동기화는 멱등성, 재처리, 이벤트 순서 및 장애 복구를 고려한다.

---

# 27. 성능 및 운영 원칙

TypeDB를 모든 HTTP 요청의 필수 조회 경로로 만들지 않는다.

권장 운영 방식:

1. 단순 RBAC은 Cache 중심으로 처리한다.
    
2. 조직·프로젝트 관계는 필요할 때 TypeDB에서 탐색한다.
    
3. ReBAC 평가 결과는 정책 버전과 관계 버전을 기준으로 캐시한다.
    
4. 대량 청크 권한은 개별 조회보다 일괄 조회를 우선한다.
    
5. 관계 탐색의 최대 깊이와 결과 수를 제한한다.
    
6. 자주 사용하는 관계 경로는 최적화된 조회 패턴을 사용한다.
    
7. 권한 변경 이벤트와 캐시 무효화를 연계한다.
    
8. TypeDB 장애 시 민감한 접근 요청은 안전하게 거부한다.
    

실제 성능 목표는 TypeDB 3.14.x에서 벤치마크로 검증해야 한다.

---

# 28. 보안 정책

필수 보안 원칙:

1. Default Deny.
    
2. Explicit Deny 우선.
    
3. 계정 상태 확인.
    
4. 고용·계약 관계 유효성 확인.
    
5. 조직 소속 유효성 확인.
    
6. 조직 계층과 권한 상속 분리.
    
7. ReBAC 관계와 허용 정책 분리.
    
8. 관계 탐색 깊이 제한.
    
9. 테넌트 간 권한 격리.
    
10. 권한 변경 시 캐시 무효화.
    
11. 문서·청크 단위 권한 검증.
    
12. 권한 판단 결과 감사 로그 기록.
    
13. 동기화 실패 시 안전한 처리.
    
14. 정책 변경 이력 관리.
    
15. 민감한 리소스에 대한 추가 ABAC 조건 적용.
    

---

# 29. v4.0 대비 변경 사항

|항목|v4.0|v5.0|
|---|---|---|
|RBAC|포함|유지|
|ABAC|포함|유지|
|ACL|포함|유지|
|ReBAC|관계 기반 구조만 존재|**정식 권한 모델 추가**|
|project-resource|없음|**추가**|
|AccessPolicy|일반 정책|**REBAC/COMPOSITE 확장**|
|RelationPath|미정의|**정책 경로 정의**|
|RebacEvaluator|없음|**추가**|
|관계 경로 검증|없음|**추가**|
|관계 기반 권한 캐시|일반 캐시|**확장**|
|Relation 수|20개|**21개**|
|group-hierarchy|제거|제거 유지|
|organization-hierarchy|통합|통합 유지|

---

# 30. 향후 확장 사항

현재 모델을 기반으로 다음 영역을 확장할 수 있다.

## 30.1 Relationship-Based Sharing

사용자가 소유한 문서를 다른 사람이나 그룹에 공유하는 모델이다.

기존 PermissionGrant로 기본 공유를 구현할 수 있다.

복잡한 공유 정책이 필요하면 별도의 공유 관계를 추가한다.

## 30.2 Delegation

권한 위임을 지원한다.

예시:

```
김철수
  → Delegation
  → 이영희
  → APPROVE
```

위임 범위와 유효 기간을 별도로 정의해야 한다.

## 30.3 Separation of Duties

상충하는 역할이나 권한을 동시에 사용할 수 없도록 제한한다.

예시:

```
작성자 ≠ 최종 승인자
```

## 30.4 Relationship Constraints

특정 관계 조합을 제한한다.

예시:

- 외부 계약자는 특정 보안 그룹에 가입할 수 없음
    
- 프로젝트 관리자만 프로젝트 권한을 위임할 수 있음
    
- 계약 종료자는 프로젝트 접근 불가
    

## 30.5 Policy Explainability

권한 판단 근거를 추적한다.

예시:

```
Decision : ALLOW

Reason:
    PROJECT_MEMBER_READ

Relationship:
    김철수
    → NCF 프로젝트
    → NCF 설계서

Conditions:
    ProjectMembership = ACTIVE
    AccountStatus = ACTIVE
    ClassificationCheck = PASS
```

권한 판단 근거를 기록하면 보안 감사와 장애 분석에 활용할 수 있다.

---

# 31. 최종 통합 구조

```
                         Principal
                             │
              ┌──────────────┴──────────────┐
              │                             │
            Person                    Organization
              │                             │
              │                       ┌─────┴─────┐
              │                       │           │
              │                    Company       Group
              │                                   │
              │                             ┌─────┴─────┐
              │                             │           │
              │                         Department   VirtualGroup
              │
              ├── Employment ───────────── Company
              ├── ContractEngagement ───── Company
              ├── PartnerAffiliation ───── Company
              ├── CustomerRelationship ─── Company
              ├── AdvisoryEngagement ───── Company
              ├── OrganizationMembership ─ Organization
              └── ProjectMembership ────── Project
                                              │
                                              ▼
                                        ProjectResource
                                              │
                                              ▼
                                           Resource
                                              │
                            ┌─────────────────┼─────────────────┐
                            │                 │                 │
                          Folder           Document      ApplicationResource
                                              │
                                        KnowledgeBlock
                                              │
                                        KnowledgeChunk


Organization
      │
      ▼
OrganizationHierarchy
      │
      ├── STRUCTURAL
      ├── GROUP
      ├── OWNERSHIP
      └── CORPORATE


Principal
      │
      ├── RoleAssignment
      │       │
      │       ▼
      │      Role
      │       │
      │       ▼
      │   RolePermission
      │       │
      │       ▼
      │   Permission
      │
      └── PermissionGrant
              │
              ├── Resource
              └── Permission


                    now-iam
                       │
                Authorization
                       │
        ┌──────────────┼──────────────┐
        │              │              │
        ▼              ▼              ▼
       RBAC           ABAC           ReBAC
        │              │              │
       Role         Attributes     Relations
        │              │              │
        └──────────────┼──────────────┘
                       │
                       ▼
                 ACL Evaluation
                       │
                       ▼
                  AccessPolicy
                       │
                       ▼
                Policy Decision
                       │
                       ▼
                  ALLOW / DENY
```

위 Resource 부분은 관계 연결을 개념적으로 나타낸 것이다. 실제 타입 계층에서는 Folder, Document, KnowledgeBlock, KnowledgeChunk가 모두 Resource의 하위 타입이며, 포함 관계는 `resource-hierarchy`로 표현한다.

---

# 32. 최종 결론

`now-msa`의 통합 온톨로지는 다음 구조를 기본으로 한다.

**1. Principal 중심 객체 모델**

Person과 Organization을 공통 권한 주체로 관리한다.

**2. 관계 기반 신분 관리**

직원, 계약자, 협력사 관계자, 고객, 자문위원을 관계로 표현한다.

**3. 통합 Organization Hierarchy**

Company, Department, VirtualGroup의 계층을 `organization-hierarchy`로 통합한다.

**4. RBAC + ABAC + ReBAC + ACL**

역할, 속성, 관계, 명시적 권한을 통합하여 접근을 평가한다.

**5. 관계 경로 기반 ReBAC**

조직 소속, 프로젝트 참여, 문서 소유, 리소스 계층 등의 관계를 활용한다.

**6. 정책 중심 권한 결정**

관계가 존재한다는 사실만으로 접근을 허용하지 않는다. 활성 정책과 필수 조건을 만족해야 한다.

**7. TypeDB + Cache**

복잡한 관계 탐색은 TypeDB에서 처리하고, 반복적인 권한 판단은 Cache로 최적화한다.

**8. 문서 및 AI 지식 접근 제어**

CMS와 NCF의 문서·블록·청크에 통합 권한 모델을 적용한다.

이 설계를 통해 `now-msa`는 조직 및 인사 관계부터 프로젝트 협업, 문서 공유, AI 지식 접근까지 하나의 일관된 권한 아키텍처로 확장할 수 있다.

**본 문서를 now-msa 통합 온톨로지 및 권한 아키텍처 v5.0 기준 설계로 제안한다.**