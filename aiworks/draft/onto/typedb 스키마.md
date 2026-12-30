기존 **now-msa 통합 온톨로지 및 권한 아키텍처 v5.0**을 기준으로, TypeDB 3.x용 **전체 스키마와 샘플 데이터, 관계 생성, 조회 쿼리**를 작성했습니다.

이번에는 설명만 제공하는 것이 아니라 실제 `.tql` 파일로 구성했습니다.

## 1. 전체 파일 다운로드

**now-ontology-v5.zip**

압축 파일에는 다음 5개 파일이 포함되어 있습니다.

| 파일                 | 내용                               |
| ------------------ | -------------------------------- |
| `schema.tql`       | 전체 Entity·Relation·Attribute 스키마 |
| `01-entities.tql`  | 회사·직원·그룹·프로젝트·문서 샘플              |
| `02-relations.tql` | 조직·고용·프로젝트·권한 관계 생성              |
| `03-queries.tql`   | RBAC·ReBAC·ACL 등 조회 예제 7개        |
| `README.md`        | 실행 순서와 설계 주의사항                   |

**스키마 규모**

|구분|수량|
|---|--:|
|Entity 타입|27개|
|Relation 타입|21개|
|Attribute 타입|45개|
|권한 모델|RBAC + ABAC + ReBAC + ACL|

## 2. 전체 온톨로지 구조

```
Principal
│
├── Person
│   ├── Employment
│   ├── ContractEngagement
│   ├── PartnerAffiliation
│   ├── CustomerRelationship
│   └── AdvisoryEngagement
│
└── Organization
    ├── Company
    └── Group
        ├── Department
        └── VirtualGroup
            ├── PermissionGroup
            ├── TemporaryGroup
            ├── ProjectGroup
            └── DynamicGroup

UserAccount
Project
Position
JobGrade

Role
├── OrganizationRole
├── ProjectRole
└── SecurityRole

Permission
AccessPolicy

Resource
├── Folder
├── Document
├── KnowledgeBlock
├── KnowledgeChunk
└── ApplicationResource
```

조직과 그룹의 계층은 모두 `organization-hierarchy`로 통합했습니다.

`group-hierarchy`는 포함하지 않았습니다.

## 3. ReBAC 예제

다음 상황을 샘플 데이터로 구성했습니다.

```
Person : 김철수
    │
    ├── Employment → NowOne
    │
    └── ProjectMembership
              │
              ▼
         Project : NCF
              │
              ▼
        ProjectResource
              │
              ▼
       Document : NCF 설계서
```

TypeDB 3.x에서 관계 경로를 조회하는 예제입니다.

```
match
  $person isa person,
    has oid "PERSON001";

  $pm isa project-membership,
    links (
      member: $person,
      project: $project
    ),
    has relationship-status "ACTIVE";

  project-resource (
    project: $project,
    resource: $doc
  );

  $doc isa document,
    has oid "DOC001";

select $person, $project, $doc;
```

이 쿼리는 사용자가 프로젝트 구성원이고, 해당 문서가 프로젝트에 연결되어 있는지 확인합니다.

**중요:** 관계가 존재한다고 자동으로 READ를 허용하지 않습니다. `now-iam`에서 활성 ReBAC 정책과 추가 조건을 평가해야 합니다.

## 4. 권한 부여 예제

김철수에게 특정 문서의 WRITE 권한을 직접 부여하는 예제입니다.

```
match
  $person isa person,
    has oid "PERSON001";

  $doc isa document,
    has oid "DOC001";

  $permission isa permission,
    has permission-code "DOCUMENT_WRITE";

insert
  $grant isa permission-grant,
    links (
      grantee: $person,
      target: $doc
    ),
    has oid "GRANT002",
    has grant-effect "ALLOW",
    has inheritance-enabled false;

  grant-permission (
    grant: $grant,
    permission: $permission
  );
```

`PermissionGrant`는 관계 자체에 권한 효과와 유효 기간을 저장할 수 있도록 설계했습니다.

## 5. TypeDB 3.x 문법 반영

이전 설계 초안에서 사용했던 `extends` 대신 TypeDB 3.x의 `sub`를 적용했습니다.

```
entity principal @abstract,
    owns oid @key,
    owns name;

entity person sub principal,
    owns email;

entity organization sub principal @abstract,
    owns organization-code;

entity company sub organization,
    owns company-code;
```

관계 연결에는 `links`를 사용했습니다.

TypeDB 공식 문서의 [Schema Modeling](https://typedb.com/docs/guides/schema-modeling/?utm_source=chatgpt.com) 및 [TypeQL Insert](https://typedb.com/docs/typeql-reference/pipelines/insert/?utm_source=chatgpt.com) 문법을 참고했습니다.

다만 **실제 TypeDB 3.14.x 서버에서 전체 스키마의 생성·삽입·조회 테스트까지 완료한 것은 아닙니다.** 운영 적용 전 서버에서 검증해야 합니다.

## 6. 실행 순서

TypeDB Studio에서 다음 순서로 실행하면 됩니다.

1. `now_ontology_demo` 데이터베이스 생성
2. Schema 트랜잭션에서 `schema.tql` 실행 후 Commit
3. Write 트랜잭션에서 `01-entities.tql` 실행 후 Commit
4. Write 트랜잭션에서 `02-relations.tql`의 각 쿼리 실행 후 Commit
5. Read 트랜잭션에서 `03-queries.tql`의 각 쿼리 실행

### 설계상 추가 검토 사항

현재 스키마는 조직·권한·리소스의 관계를 표현하는 **기본 온톨로지 전체 모델**입니다.

다만 운영 수준의 권한 엔진을 완성하려면 다음 기능은 `now-iam`에서 추가 구현해야 합니다.

- ReBAC 관계 경로의 정책별 평가
- RBAC 역할의 리소스 적용 범위
- ABAC의 IP·시간·보안 등급 조건
- 명시적 DENY 우선 처리
- 조직·리소스 계층의 재귀 탐색 및 상속
- 계약 종료 시 권한 회수
- 권한 캐시 무효화


- Readme
# now-msa TypeDB Ontology v5.1

## Files
- `schema.tql`: 27 entity types, 21 relation types, and attributes.
- `01-entities.tql`: sample entities.
- `02-relations.tql`: sample relationships, RBAC, ACL and ReBAC facts.
- `03-queries.tql`: seven read queries.

## How to run
1. Create a fresh TypeDB 3.x database, e.g. `now_ontology_demo`.
2. Run `schema.tql` in a **schema transaction**, then commit.
3. Run `01-entities.tql` in a **write transaction**, then commit.
4. Run **each `match ... insert ...` query** in `02-relations.tql` in a write transaction, then commit.
5. Run **each `match ... select ...` query** in `03-queries.tql` in a read transaction.

The files are examples and are **not yet validated on a running TypeDB 3.14.x instance**. Syntax is based on official TypeDB 3.x docs (`sub`, `links`, `@key`, `@card`, `select`).

## Important authorization boundaries
- `project-membership + project-resource` is only a ReBAC *fact/path*. It does **not** grant access without an enabled policy.
- ABAC attributes (e.g. security clearance, IP) and time validity are evaluated by `now-iam`.
- Direct DENY overrides ALLOW; default DENY. This decision combination is not encoded as a TypeQL rule here.
- Hierarchy is not automatic authorization inheritance; `hierarchy-type=OWNERSHIP/CORPORATE` is not authorization inheritance.
- Check `start-time`, `end-time`, account status, tenant, policy status, and cache invalidation before making decisions.
- `scope-oid` is an application-resolved role scope. For stronger graph integrity, consider a separate `role-scope` relation.
- For large or cyclic graphs, enforce acyclic hierarchy and path traversal bounds in the service layer.
- Multiple separate `insert` runs can duplicate relations without `@key`; demo is intended for a fresh database.

## Sample scenario
- `COMP001` NowOne; `COMP002` partner A.
- `PERSON001` Kim: NowOne employee, development team member, NCF member, document owner.
- `PERSON002` Park: partner employee, NowOne contractor, NCF member.
- `PERSON003` Lee: NowOne external advisor.
- `PROJ001` NCF -> `DOC001` design document -> `BLOCK001` -> `CHUNK001`.
- `ROLE001` NCF project member grants READ as a role permission; `GRANT001` gives Kim direct WRITE on the document.
- `POL001` records the ReBAC policy identifier; the real policy evaluator lives in `now-iam`.


- schema.tql
```
# now-msa ontology v5.1 - TypeDB 3.x schema draft
# Validate against the deployed TypeDB 3.14.x server before production.
define
# Attributes
attribute oid, value string;
attribute name, value string;
attribute description, value string;
attribute item-status, value string;
attribute email, value string;
attribute employee-no, value string;
attribute start-time, value datetime;
attribute end-time, value datetime;
attribute organization-code, value string;
attribute company-code, value string;
attribute group-code, value string;
attribute department-code, value string;
attribute hierarchy-type, value string;
attribute inheritance-enabled, value boolean;
attribute inheritance-direction, value string;
attribute inheritance-scope, value string;
attribute membership-type, value string;
attribute employment-type, value string;
attribute employment-status, value string;
attribute relationship-status, value string;
attribute login-id, value string;
attribute account-status, value string;
attribute account-type, value string;
attribute auth-provider, value string;
attribute position-code, value string;
attribute grade-code, value string;
attribute grade-level, value integer;
attribute project-code, value string;
attribute role-code, value string;
attribute permission-code, value string;
attribute permission-action, value string;
attribute grant-effect, value string;
attribute resource-code, value string;
attribute resource-type, value string;
attribute document-type, value string;
attribute classification-level, value integer;
attribute security-clearance, value integer;
attribute block-type, value string;
attribute block-order, value integer;
attribute chunk-index, value integer;
attribute policy-code, value string;
attribute policy-type, value string;
attribute policy-priority, value integer;
attribute policy-effect, value string;
attribute relation-path-code, value string;
attribute evaluation-mode, value string;
attribute rule-id, value string;
attribute scope-type, value string;
attribute scope-oid, value string;

# Relations (21)
relation employment, relates employee @card(1), relates employer @card(1), owns oid @key, owns employee-no, owns employment-type, owns employment-status, owns start-time, owns end-time;
relation contract-engagement, relates contractor @card(1), relates client @card(1), owns oid @key, owns relationship-status, owns start-time, owns end-time;
relation partner-affiliation, relates representative @card(1), relates partner-company @card(1), owns oid @key, owns relationship-status, owns start-time, owns end-time;
relation customer-relationship, relates customer @card(1), relates provider @card(1), owns oid @key, owns relationship-status, owns start-time, owns end-time;
relation advisory-engagement, relates advisor @card(1), relates client @card(1), owns oid @key, owns relationship-status, owns start-time, owns end-time;
relation account-ownership, relates owner @card(1), relates account @card(1);
relation organization-hierarchy, relates parent @card(1), relates child @card(1), owns oid @key, owns hierarchy-type, owns inheritance-enabled, owns inheritance-direction, owns inheritance-scope;
relation organization-membership, relates member @card(1), relates organization @card(1), owns oid @key, owns membership-type, owns start-time, owns end-time;
relation department-manager, relates manager @card(1), relates department @card(1);
relation employee-supervisor, relates subordinate @card(1), relates supervisor @card(1);
relation position-assignment, relates person @card(1), relates position @card(1), owns start-time, owns end-time;
relation grade-assignment, relates person @card(1), relates grade @card(1), owns start-time, owns end-time;
relation project-membership, relates member @card(1), relates project @card(1), owns oid @key, owns relationship-status, owns start-time, owns end-time;
relation project-resource, relates project @card(1), relates resource @card(1);
relation role-assignment, relates assignee @card(1), relates role @card(1), relates scope @card(1), owns oid @key, owns start-time, owns end-time;
relation role-permission, relates role @card(1), relates permission @card(1);
relation permission-grant, relates grantee @card(1), relates target @card(1), owns oid @key, owns grant-effect, owns inheritance-enabled, owns start-time, owns end-time, plays grant-permission:grant;
relation grant-permission, relates grant @card(1), relates permission @card(1);
relation resource-hierarchy, relates parent @card(1), relates child @card(1);
relation resource-ownership, relates owner @card(1), relates resource @card(1);
relation policy-assignment, relates policy @card(1), relates resource @card(1);

# Principals
entity principal @abstract, owns oid @key, owns name, owns description, owns item-status, plays role-assignment:assignee, plays permission-grant:grantee, plays resource-ownership:owner;
entity person sub principal, owns email, owns security-clearance, plays employment:employee, plays contract-engagement:contractor, plays partner-affiliation:representative, plays customer-relationship:customer, plays advisory-engagement:advisor, plays account-ownership:owner, plays organization-membership:member, plays department-manager:manager, plays employee-supervisor:subordinate, plays employee-supervisor:supervisor, plays position-assignment:person, plays grade-assignment:person, plays project-membership:member;
entity organization sub principal @abstract, owns organization-code, plays organization-hierarchy:parent, plays organization-hierarchy:child, plays organization-membership:organization, plays role-assignment:scope;
entity company sub organization, owns company-code, plays employment:employer, plays contract-engagement:client, plays partner-affiliation:partner-company, plays customer-relationship:provider, plays advisory-engagement:client;
entity group sub organization @abstract, owns group-code;
entity department sub group, owns department-code, plays department-manager:department;
entity virtual-group sub group @abstract;
entity permission-group sub virtual-group;
entity temporary-group sub virtual-group, owns start-time, owns end-time;
entity project-group sub virtual-group;
entity dynamic-group sub virtual-group, owns rule-id, owns evaluation-mode;

# Supporting entities
entity user-account, owns oid @key, owns login-id, owns account-status, owns account-type, owns auth-provider, plays account-ownership:account;
entity position, owns oid @key, owns name, owns position-code, plays position-assignment:position;
entity job-grade, owns oid @key, owns name, owns grade-code, owns grade-level, plays grade-assignment:grade;
entity project, owns oid @key, owns name, owns project-code, plays project-membership:project, plays project-resource:project, plays role-assignment:scope;
entity role @abstract, owns oid @key, owns name, owns role-code, owns item-status, plays role-assignment:role, plays role-permission:role;
entity global-scope, owns oid @key, owns name, plays role-assignment:scope;
entity organization-role sub role;
entity project-role sub role;
entity security-role sub role;
entity permission, owns oid @key, owns name, owns permission-code, owns permission-action, plays role-permission:permission, plays grant-permission:permission;
entity access-policy, owns oid @key, owns name, owns policy-code, owns policy-type, owns policy-priority, owns policy-effect, owns relation-path-code, owns evaluation-mode, owns item-status, plays policy-assignment:policy;

# Resources
entity resource @abstract, owns oid @key, owns name, owns resource-code, owns resource-type, owns item-status, plays permission-grant:target, plays project-resource:resource, plays resource-hierarchy:parent, plays resource-hierarchy:child, plays resource-ownership:resource, plays policy-assignment:resource, plays role-assignment:scope;
entity folder sub resource;
entity document sub resource, owns document-type, owns classification-level;
entity knowledge-block sub resource, owns block-type, owns block-order, owns classification-level;
entity knowledge-chunk sub resource, owns chunk-index, owns classification-level;
entity application-resource sub resource;
```

- 01-entities.tql
```
# Run in a WRITE transaction and COMMIT.
insert
  $now isa company, has oid "COMP001", has name "NowOne", has company-code "NOW";
  $partner isa company, has oid "COMP002", has name "협력사 A", has company-code "PARTNER-A";
  $hq isa department, has oid "DEPT001", has name "개발본부", has department-code "DEV-HQ";
  $team isa department, has oid "DEPT002", has name "개발1팀", has department-code "DEV-1";
  $research isa permission-group, has oid "GRP001", has name "AI연구그룹";
  $kim isa person, has oid "PERSON001", has name "김철수", has email "kim@example.invalid", has security-clearance 3;
  $park isa person, has oid "PERSON002", has name "박민수", has email "park@example.invalid", has security-clearance 1;
  $lee isa person, has oid "PERSON003", has name "이영희", has security-clearance 2;
  $account isa user-account, has oid "ACCOUNT001", has login-id "kim", has account-status "ACTIVE";
  $project isa project, has oid "PROJ001", has name "NCF", has project-code "NCF";
  $folder isa folder, has oid "FOLDER001", has name "NCF 문서";
  $doc isa document, has oid "DOC001", has name "NCF 설계서", has classification-level 2;
  $block isa knowledge-block, has oid "BLOCK001", has name "보안 설계 블록", has classification-level 2;
  $chunk isa knowledge-chunk, has oid "CHUNK001", has name "보안 설계 청크", has classification-level 2;
  $read isa permission, has oid "PERM001", has name "문서 조회", has permission-code "DOCUMENT_READ", has permission-action "READ";
  $write isa permission, has oid "PERM002", has name "문서 수정", has permission-code "DOCUMENT_WRITE", has permission-action "WRITE";
  $role isa project-role, has oid "ROLE001", has name "NCF 프로젝트 참여자", has role-code "NCF_MEMBER";
  $policy isa access-policy, has oid "POL001", has name "프로젝트 구성원 문서 조회", has policy-code "PROJECT_MEMBER_READ", has policy-type "REBAC", has policy-effect "ALLOW", has relation-path-code "PROJECT_MEMBER_READ", has item-status "ENABLED";

```

- 02-relations.tql
```
# Run AFTER 01-entities.tql. Each block is a separate WRITE query.
# Official org tree
match
  $now isa company, has oid "COMP001";
  $hq isa department, has oid "DEPT001";
  $team isa department, has oid "DEPT002";
  $research isa permission-group, has oid "GRP001";
insert
  $h1 isa organization-hierarchy, links (parent: $now, child: $hq), has oid "HIER001", has hierarchy-type "STRUCTURAL", has inheritance-enabled false;
  $h2 isa organization-hierarchy, links (parent: $hq, child: $team), has oid "HIER002", has hierarchy-type "STRUCTURAL", has inheritance-enabled false;
  $h3 isa organization-hierarchy, links (parent: $now, child: $research), has oid "HIER003", has hierarchy-type "OWNERSHIP", has inheritance-enabled false;

# Employment and contractor relationship
match
  $now isa company, has oid "COMP001";
  $partner isa company, has oid "COMP002";
  $kim isa person, has oid "PERSON001";
  $park isa person, has oid "PERSON002";
  $lee isa person, has oid "PERSON003";
insert
  $e1 isa employment, links (employee: $kim, employer: $now), has oid "EMP001", has employee-no "E001", has employment-status "ACTIVE";
  $e2 isa employment, links (employee: $park, employer: $partner), has oid "EMP002", has employee-no "A001", has employment-status "ACTIVE";
  $c1 isa contract-engagement, links (contractor: $park, client: $now), has oid "CON001", has relationship-status "ACTIVE";
  $a1 isa advisory-engagement, links (advisor: $lee, client: $now), has oid "ADV001", has relationship-status "ACTIVE";

# Membership and account ownership
match
  $kim isa person, has oid "PERSON001";
  $park isa person, has oid "PERSON002";
  $team isa department, has oid "DEPT002";
  $research isa permission-group, has oid "GRP001";
  $account isa user-account, has oid "ACCOUNT001";
insert
  $m1 isa organization-membership, links (member: $kim, organization: $team), has oid "MEM001", has membership-type "PRIMARY";
  $m2 isa organization-membership, links (member: $kim, organization: $research), has oid "MEM002", has membership-type "VIRTUAL";
  $m3 isa organization-membership, links (member: $park, organization: $research), has oid "MEM003", has membership-type "VIRTUAL";
  account-ownership (owner: $kim, account: $account);

# Project, resources, and resource containment
match
  $kim isa person, has oid "PERSON001";
  $park isa person, has oid "PERSON002";
  $project isa project, has oid "PROJ001";
  $folder isa folder, has oid "FOLDER001";
  $doc isa document, has oid "DOC001";
  $block isa knowledge-block, has oid "BLOCK001";
  $chunk isa knowledge-chunk, has oid "CHUNK001";
insert
  $pm1 isa project-membership, links (member: $kim, project: $project), has oid "PM001", has relationship-status "ACTIVE";
  $pm2 isa project-membership, links (member: $park, project: $project), has oid "PM002", has relationship-status "ACTIVE";
  project-resource (project: $project, resource: $folder);
  project-resource (project: $project, resource: $doc);
  resource-hierarchy (parent: $folder, child: $doc);
  resource-hierarchy (parent: $doc, child: $block);
  resource-hierarchy (parent: $block, child: $chunk);
  resource-ownership (owner: $kim, resource: $doc);

# RBAC and direct grant (DENY precedence illustrated separately in README)
match
  $kim isa person, has oid "PERSON001";
  $role isa project-role, has oid "ROLE001";
  $read isa permission, has oid "PERM001";
  $write isa permission, has oid "PERM002";
  $doc isa document, has oid "DOC001";
  $policy isa access-policy, has oid "POL001";
insert
  $ra isa role-assignment, links (assignee: $kim, role: $role), has oid "RA001", has scope-type "PROJECT", has scope-oid "PROJ001";
  role-permission (role: $role, permission: $read);
  $grant isa permission-grant, links (grantee: $kim, target: $doc), has oid "GRANT001", has grant-effect "ALLOW", has inheritance-enabled false;
  grant-permission (grant: $grant, permission: $write);
  policy-assignment (policy: $policy, resource: $doc);

```

- 03-queries.tql
```
# READ queries: execute each block separately.
# Q1 Direct children of NowOne
match
  $company isa company, has oid "COMP001";
  $h isa organization-hierarchy, links (parent: $company, child: $child);
  $child has name $child-name;
select $child, $child-name;

# Q2 Current employment (status-only demo; production must also check dates)
match
  $company isa company, has oid "COMP001";
  $e isa employment, links (employer: $company, employee: $person), has employment-status "ACTIVE";
  $person has name $person-name;
select $person, $person-name;

# Q3 ReBAC: project member -> project -> document
match
  $person isa person, has oid "PERSON002";
  $pm isa project-membership, links (member: $person, project: $project), has relationship-status "ACTIVE";
  project-resource (project: $project, resource: $doc);
  $doc isa document, has oid "DOC001";
select $person, $project, $doc;

# Q4 ACL: direct WRITE grant
match
  $person isa person, has oid "PERSON001";
  $doc isa document, has oid "DOC001";
  $grant isa permission-grant, links (grantee: $person, target: $doc), has grant-effect "ALLOW";
  grant-permission (grant: $grant, permission: $perm);
  $perm has permission-action "WRITE";
select $person, $doc, $perm;

# Q5 RBAC: assigned role -> READ permission
match
  $person isa person, has oid "PERSON001";
  $assignment isa role-assignment, links (assignee: $person, role: $role), has scope-type "PROJECT", has scope-oid "PROJ001";
  role-permission (role: $role, permission: $perm);
  $perm has permission-action "READ";
select $person, $role, $perm;

# Q6 Document -> block -> chunk (two hops, not arbitrary-depth recursion)
match
  $doc isa document, has oid "DOC001";
  resource-hierarchy (parent: $doc, child: $block);
  resource-hierarchy (parent: $block, child: $chunk);
  $chunk isa knowledge-chunk;
select $chunk;

# Q7 Organization member and group membership
match
  $person isa person, has oid "PERSON001";
  organization-membership (member: $person, organization: $org);
  $org has name $org-name;
select $org, $org-name;

```