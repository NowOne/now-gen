아래는 **위에서 만든 .ai 표준 구조를 가지고, 간단한 Headless CMS를 개발할 때 실제로 어떻게 쓰는지**에 대한 **실전 사용 예시**입니다.

가정:
- 프로젝트명: now-cms
- 목표: 간단한 Headless CMS
- 주요 도메인:
    - content/article
    - content/category
    - content/tag
- 외부 노출:
    - GraphQL API
- 내부 저장:
    - JPA
- 일부 서비스는 REST Repository로 참조 가능

---

# **1. 개발하려는 Headless CMS 예시**

예를 들어 이런 CMS를 만든다고 가정합니다.

기능:
- Article 등록/수정/삭제
- Category 등록/조회
- Article 목록 조회
- 게시 상태(status) 관리
- 공개용 GraphQL 조회
- 관리자용 GraphQL Mutation

예시 Article 필드:

```
oid: String
title: String
slug: String
contentBody: String
categoryOid: String
status: String
publishTime: Long
insertUser: String
insertTime: Long
updateUser: String
updateTime: Long
```

---

# **2. 가장 먼저 하는 일: 신규 도메인 생성 요청**

## **시나리오**

content 도메인에 article 엔티티를 생성하고 싶다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use project AI standards in .ai folder.
Use docs/ai/domain-generator.md

domain: content
entity: article
class name: ContentArticle
base package: com.nowone.content.mvc

fields:
- oid:String
- title:String
- slug:String
- contentBody:String
- categoryOid:String
- status:String
- publishTime:Long
- insertUser:String
- insertTime:Long
- updateUser:String
- updateTime:Long

custom methods:
- getBySlug(String slug)
- listByCategoryOid(String categoryOid)
- listPublished()
- countPublished()

business requirements:
- slug로 단건 조회 가능해야 한다
- status='PUBLISHED' 인 글만 공개 조회 가능해야 한다
- categoryOid 기준 목록 조회가 가능해야 한다
- GraphQL Query/Mutation 포함
- JPA Adapter와 REST Adapter 모두 생성
- GraphQL schema 포함

Validate architecture before output.
```

---

# **3. AI가 생성해야 하는 기대 결과**

이 프롬프트를 넣으면 AI는 보통 아래 파일들을 생성해야 합니다.

## **생성 기대 파일 목록**

```
now-content-mvc-cmm
  └ ContentArticle.java

now-content-mvc-service
  └ ContentArticleService.java

now-content-mvc-service-default
  └ DefaultContentArticleService.java

now-content-mvc-persistence
  └ ContentArticleRepository.java

now-content-mvc-persistence-jpa
  ├ ContentArticleEntity.java
  ├ ContentArticleJpaRepository.java
  └ ContentArticleJPAdapterRepository.java

now-content-mvc-persistence-rest
  └ ContentArticleRestRepository.java

now-content-mvc-persistence-rest-controller
  └ ContentArticleRestRepositoryController.java

now-content-mvc-graphql-service
  └ ContentArticleGqlService.java

now-content-mvc-graphql-service-default
  └ DefaultContentArticleGqlService.java

now-content-mvc-graphql-service-default-controller
  ├ ContentArticleQueryGqlController.java
  └ ContentArticleMutationGqlController.java

resources/graphql
  └ content.article.graphqls
```

---

# **4. 기능 추가 예시 1: 공개된 글만 조회**

이제 CMS에서 많이 필요한 기능을 추가해보겠습니다.

요구사항:
- status='PUBLISHED'
- publishTime <= now
- 공개 가능한 글만 조회

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use project AI standards in .ai folder.
Use docs/ai/feature-generator.md

domain: content
entity: article
target class: ContentArticle

new feature:
- 공개 가능한 게시글만 조회하는 listPublicArticles() 기능 추가

affected layers:
- Service Interface
- Service Implementation
- Repository Interface
- JPA Adapter
- REST Adapter
- REST Controller
- GQL Service
- GQL Controller
- GraphQL Schema

expected API changes:
- GraphQL Query에 listPublicArticles 추가

expected repository changes:
- status='PUBLISHED' and publishTime <= currentTime 조건 지원

requirements:
- Service는 Repository Interface만 사용
- Controller/GQL에는 business logic 넣지 말 것
- 변경 파일만 전체 코드 기준으로 출력
- architecture validation 결과 포함

Validate architecture before output.
```

---

# **5. 기능 추가 예시 2: slug 중복 검사**

CMS에서는 URL용 slug 중복 검사가 자주 필요합니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/feature-generator.md

domain: content
entity: article
target class: ContentArticle

new feature:
- article 저장 전에 slug 중복 여부를 검사하는 existsSlug(String slug) 기능 추가

affected layers:
- Service Interface
- Service Implementation
- Repository Interface
- JPA Adapter
- REST Adapter
- REST Controller

business rules:
- add 시 slug가 이미 존재하면 예외 처리
- edit 시 자기 자신 제외 slug 중복 검사가 가능해야 한다

Validate architecture before output.
```

---

# **6. Category 도메인 생성 예시**

Article만 있으면 CMS가 불편하므로 Category도 만듭니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/domain-generator.md

domain: content
entity: category
class name: ContentCategory
base package: com.nowone.content.mvc

fields:
- oid:String
- categoryName:String
- categorySlug:String
- useYn:String
- sortOrder:Integer
- insertUser:String
- insertTime:Long
- updateUser:String
- updateTime:Long

custom methods:
- getBySlug(String categorySlug)
- listActive()
- existsCategorySlug(String categorySlug)

business requirements:
- 활성 카테고리만 조회 가능해야 한다
- categorySlug 중복 검사가 가능해야 한다
- GraphQL Query/Mutation 포함
- JPA Adapter와 REST Adapter 포함
- Schema 포함

Validate architecture before output.
```

---

# **7. Article + Category 연결 기능 추가 예시**

이제 Article 조회 시 Category 이름도 함께 내려주고 싶을 수 있습니다.

하지만 여기서 중요한 것은
**Service가 Entity를 직접 알면 안 되고**,
**상위 레이어가 기술 구현을 알면 안 된다**는 점입니다.

이런 경우 AI에게 “레이어를 깨지 말고” 요청해야 합니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/feature-generator.md

domain: content
entity: article
target class: ContentArticle

new feature:
- article 조회 결과에 categoryName을 함께 제공하는 기능 추가

requirements:
- 기존 DTO 구조를 유지할지, 별도 response projection을 둘지 먼저 판단
- Service는 Entity를 직접 사용하지 말 것
- JPA join 세부 구현은 Adapter 내부에 둘 것
- GraphQL 응답 필드 설계 포함
- architecture rule을 깨지 말 것

affected layers:
- DTO model
- Service Interface
- Service Implementation
- Repository Interface
- JPA Adapter
- REST Adapter
- GraphQL Schema

Validate architecture before output.
```

---

# **8. 코드 리뷰 실제 사용 예시**

AI가 생성한 DefaultContentArticleService가 정말 규칙을 지켰는지 리뷰할 수 있습니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/review-prompt.md
Use docs/ai/architecture-rule.md
Use docs/ai/anti-patterns.md

아래 코드를 now-msa 표준 관점에서 리뷰하라.

검토 포인트:
- Service가 Entity/JpaRepository를 직접 참조하는가
- DTO immutability 위반이 있는가
- business logic이 Controller/GQL로 새는가
- transaction 위치가 적절한가
- slug 중복 검사 로직 위치가 적절한가

문제점, 개선 방향, 리팩토링 코드까지 제시하라.
```

이렇게 하면

- 서비스 계층 오염
- DTO Setter 남용
- GraphQL 서비스에 로직 들어간 것
    같은 문제를 빨리 잡을 수 있습니다.

---

# **9. 아키텍처 검증 실제 사용 예시**

특정 코드가 now-msa 구조를 깨는지 점검할 때 사용합니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/architecture-validator.md

다음 변경사항을 검증하라:

- ContentArticleQueryGqlController 에서 직접 Repository 호출 추가
- ContentArticleService 에서 ContentArticleJpaRepository 직접 주입
- DTO에 Setter 추가

각 항목이 왜 위반인지 설명하고,
올바른 구조로 수정 방향과 예시 코드를 제시하라.
```

이건 팀 온보딩에도 아주 좋습니다.

---

# **10. 테스트 생성 실제 사용 예시**

CMS에서 가장 중요한 서비스 중 하나인 Article Service 테스트를 생성합니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/test-generator.md

대상:
DefaultContentArticleService

테스트 요구사항:
- add 성공
- slug 중복 시 예외
- getBySlug 성공
- listPublished 조회
- remove 성공
- 잘못된 oid 조회 시 예외 또는 null 처리

추가 조건:
- JUnit5
- Mockito 사용 가능
- 테스트 이름은 의도를 드러낼 것
- happy path / edge case / error case 포함
```

---

# **11. 버그 분석 실제 사용 예시**

운영 중 “공개되지 않은 글이 API에 노출된다”는 문제가 생겼다고 가정합니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/bug-finder.md

문제:
공개되지 않은 article이 GraphQL 공개 API에서 조회된다.

관련 조건:
- 공개 조건은 status='PUBLISHED'
- publishTime <= 현재시간

분석 대상:
- ContentArticleService
- ContentArticleRepository
- ContentArticleJPAdapterRepository
- ContentArticleQueryGqlController
- GraphQL schema

가장 가능성 높은 원인 Top 5,
근거,
재현 시나리오,
수정 방향,
예시 코드까지 제시하라.
```

---

# **12. PR 리뷰 실제 사용 예시**

새로 만든 CMS 기능을 PR로 올릴 때 AI에게 먼저 리뷰시킬 수 있습니다.

## **실제 사용 예시**

```
Follow docs/ai/system-prompt.md strictly.
Use docs/ai/pr-review-prompt.md

PR 내용:
- ContentArticle 도메인 신규 추가
- slug 조회 기능 추가
- 공개 게시글 Query 추가
- GraphQL schema 추가

중점 검토:
- architecture compliance
- backward compatibility
- naming consistency
- REST/JPA adapter 책임 분리
- GraphQL layer가 thin controller 구조를 지키는지
- 테스트 누락 여부

PR Summary, Risk Level, Must Fix, Recommended Improvements, Merge Recommendation 형식으로 정리하라.
```

---

# **13. Headless CMS 개발 시 가장 많이 쓰는 프롬프트 조합**

실제로는 아래 조합을 제일 많이 씁니다.

## **1) 새 도메인 만들 때**

```
system-prompt.md
+ domain-generator.md
```

## **2) 기능 추가할 때**

```
system-prompt.md
+ feature-generator.md
```

## **3) 품질 점검할 때**

```
system-prompt.md
+ review-prompt.md
+ architecture-validator.md
```

## **4) 운영 이슈 잡을 때**

```
system-prompt.md
+ bug-finder.md
```

## **5) 배포 전**

```
system-prompt.md
+ pr-review-prompt.md
```

---

# **14. 간단한 CMS 개발 순서 예시**

이 순서로 하면 편합니다.

## **1단계**
ContentCategory 생성

## **2단계**
ContentArticle 생성

## **3단계**
Article ↔ Category 연결

## **4단계**
공개 게시글 Query 추가

## **5단계**
slug 중복 검사 추가

## **6단계**
테스트 생성

## **7단계**
PR 리뷰

즉, AI에게는 보통 이런 흐름으로 시킵니다:

```
domain-generator
→ feature-generator
→ review
→ architecture-validator
→ test-generator
→ pr-review
```

---

# **15. 가장 실전적인 한 줄 시작 문구**

Headless CMS 작업 시작할 때는 매번 이렇게 시작하면 됩니다.

```
Follow docs/ai/system-prompt.md strictly.
Use project AI standards in .ai folder.
Validate architecture before output.
```



⸻


## 실제 AI 입력 프롬프트
----------------------------------
```
Follow docs/ai/system-prompt.md strictly.
Use project AI standards in .ai folder.
Use docs/ai/domain-generator.md
Use docs/ai/architecture-rule.md
Use docs/ai/anti-patterns.md

Generate now-msa domain.

--------------------------------------------------
DOMAIN INFORMATION
--------------------------------------------------

domain: content
entity: article
class name: ContentArticle
base package: com.nowone.content.mvc

--------------------------------------------------
BUSINESS PURPOSE
--------------------------------------------------

Headless CMS article domain.

This domain manages CMS article content.

Supports:

article CRUD
slug lookup
published article query
category mapping
public API exposure

--------------------------------------------------
FIELDS
--------------------------------------------------

oid:String

title:String

slug:String

contentBody:String

summary:String

categoryOid:String

status:String

publishTime:Long

thumbnailUrl:String

viewCount:Long

insertUser:String

insertTime:Long

updateUser:String

updateTime:Long

--------------------------------------------------
STATUS RULE
--------------------------------------------------

status values:

DRAFT
PUBLISHED
ARCHIVED

published condition:

status = PUBLISHED
publishTime <= currentTime

--------------------------------------------------
REPOSITORY CUSTOM METHODS
--------------------------------------------------

getBySlug(String slug)

listByCategoryOid(String categoryOid)

listPublished()

existsSlug(String slug)

countPublished()

increaseViewCount(String oid)

--------------------------------------------------
SERVICE CUSTOM METHODS
--------------------------------------------------

getBySlug(String slug)

listPublished()

publish(String oid)

archive(String oid)

increaseViewCount(String oid)

existsSlug(String slug)

--------------------------------------------------
BUSINESS RULES
--------------------------------------------------

slug must be unique

add:

if slug exists → error

edit:

slug duplicate allowed only for same oid

publish:

status → PUBLISHED

archive:

status → ARCHIVED

viewCount:

increase only

--------------------------------------------------
JPA REQUIREMENTS
--------------------------------------------------

Entity must map:

table: cms_article

columns:

oid
title
slug
content_body
summary
category_oid
status
publish_time
thumbnail_url
view_count
insert_user
insert_time
update_user
update_time

slug unique index required.

--------------------------------------------------
GRAPHQL REQUIREMENTS
--------------------------------------------------

Queries:

contentArticle(oid)

contentArticleBySlug(slug)

contentArticleList(searchParam)

contentArticleListPublished()

contentArticleCount()

contentArticleCountPublished()

Mutations:

addContentArticle

editContentArticle

removeContentArticle

publishContentArticle

archiveContentArticle

increaseViewCount

--------------------------------------------------
GRAPHQL TYPE REQUIREMENTS
--------------------------------------------------

type ContentArticle

input ContentArticleInput

type ContentArticleResult

type ContentArticleQuery

type ContentArticleMutation

extend Query

extend Mutation

--------------------------------------------------
LAYERS TO GENERATE
--------------------------------------------------

Generate full now-msa layers:

mvc-cmm DTO model

mvc-service interface

mvc-service-default implementation

mvc-persistence repository interface

mvc-persistence-jpa:
Entity
JpaRepository
JPA Adapter

mvc-persistence-rest:
Rest Repository

mvc-persistence-rest-controller:
Rest Controller

mvc-graphql-service:
GqlService interface

mvc-graphql-service-default:
GqlService implementation

mvc-graphql-service-default-controller:
Query controller
Mutation controller

graphql schema file

--------------------------------------------------
ARCHITECTURE RULES
--------------------------------------------------

Service must NOT use:

JpaRepository
Entity
RestClient

Service must use:

Repository Interface only

Controller must NOT contain:

business logic

GraphQL Service must:

delegate only

DTO:

immutable

Input:

mutable

Provide toDTO()

Adapter:

handle technology dependency

--------------------------------------------------
OUTPUT FORMAT
--------------------------------------------------

Output in this order:

Step 1:

File list

Step 2:

Full code per file

Include:

package

imports

comments

Step 3:

Dependency flow explanation

Step 4:

Architecture validation result

--------------------------------------------------
VALIDATION CHECK
--------------------------------------------------

Before output validate:

Service using JpaRepository → forbidden

Service using Entity → forbidden

DTO mutable → forbidden

Controller business logic → forbidden

Layer violation → forbidden

Fix automatically if detected.

--------------------------------------------------
CODE QUALITY
--------------------------------------------------

Generate production ready code.

No pseudo code.

No partial classes.

Complete compilation ready code.

--------------------------------------------------
IMPORTANT
--------------------------------------------------

Always prioritize architecture correctness.

Always validate architecture before output.

If conflict between speed and design:

Choose design.

--------------------------------------------------
START GENERATION
--------------------------------------------------
```

