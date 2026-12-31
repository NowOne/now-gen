---
type: Playbook
title: "변경 유형별 구현 경로"
description: "변경 유형과 증상에 따라 가장 가까운 구현 계층에서 최소 차이를 수정하는 경로를 제시한다."
tags: [구현, 변경, 패턴]
---
# 변경 유형별 구현 경로

[시작점](../guide/README.md) · [업무별 색인](map.md) · [검증](../review/checks.md)

인사 소속을 예로 든다. 다른 업무에서는 `HrGroupUser`를 해당 업무 클래스명으로 바꾼다. 화살표는 따라가 볼 순서다. 각 단계에서 이미 처리되는 동작은 건너뛴다. 실제 선언과 테스트가 이 예시보다 우선한다.

## 1. 기존 동작을 고칠 때

| 증상 | 첫 확인 → 수정 후보 | 눈여겨볼 결과 |
|---|---|---|
| 입력이 사라짐 | GraphQL Input → `inputToDTO` → 서비스의 부분 수정 → `HrGroupUserJPAdapterRepository` | 필드 생략, 명시적인 0, 빈 문자열이 각각 뜻하는 값 |
| 행 누락·중복 | `SearchParam`의 필터·정렬 → 어댑터 → `HrGroupUserJPARepository` | 목록·페이지·건수의 조건, 정렬 동률, 마지막 빈 페이지 |
| 응답만 틀림 | `DefaultHrGroupUserGqlService`의 DTO 후처리 → 필드 선택과 JS 쿼리 | 단건·목록·페이지별 표시값, 노출 금지 필드 |
| 저장 후 상태 불일치 | `DefaultHrGroupUserService` → 이벤트 발행 → 리스너와 캐시 키 | 커밋·롤백, 재시도, 다른 회사 영향 |
| 권한·회사 혼선 | 진입점의 사용자 정보 → 접근 검사 → 회사별 스키마 선택과 캐시 | 같은 OID를 가진 다른 회사, 거절 시 변경 0건 |
| 화면에만 재현 | 뷰 키 → 등록된 페이지 → 배치·어댑터 → 전송 변수 | 요청 전후 선택 상태, 오류 복구, 늦은 응답 |

**예시** · 일반 소속의 종료일 생략 문제는 [기간 정책](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/HrGroupUserPeriodPolicy.java)의 `normalizeEditPeriod`와 `editPatch`부터 본다. 등록 시 무기한 기본값과 수정 시 기존값 유지는 다르다. 공통 DTO에서 일괄 변환하면 이 차이를 잃는다.

## 2. 도메인 동작을 추가할 때

- `api` 모듈의 `cmm` 패키지에서 `X.DTO`, `X.Input`, `X.Event` 중 실제 존재하는 계약을 확인한다. 같은 모듈의 `service`와 `persistence` 패키지에는 호출자가 필요한 메서드만 둔다. 다른 도메인에서 쓸 때는 먼저 `api`의 `inter` 계약과 `application`의 구현를 찾는다. 공개 인터페이스가 JPA 구현을 가져오지 않도록 한다.
- [AbstractCmService](../../platform/transaction/src/main/java/com/nowone/cm/service/abst/AbstractCmService.java)가 제공하는 CRUD·조회·트랜잭션을 확인한다. 추가 규칙은 `application`의 `DefaultHrGroupUserService`에 둔다. 입력만으로 결정되는 규칙이 여러 경로에서 반복되면 기존 정책 클래스나 검증기에 모은다. 차이가 없는 재정의와 단순 전달 계층은 추가하지 않는다.
- [소속 서비스](../../components/organization/application/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)처럼 변경 전 상태, 유효성, 잠금 순서, 저장, 이벤트의 순서를 고정한다. `addAll`, `edit`, `remove` 등 같은 규칙을 타는 경로를 확인한다. [소속 리스너](../../components/organization/application/src/main/java/com/nowone/hr/service/event/HrGroupUserEventListener.java)의 `afterCommit`처럼 부수효과가 일어나는 시각까지 검증한다.
- `persistence-jpa`에서 `HrGroupUserJPAdapterRepository`는 변환과 저장소 연결, `HrGroupUserJPARepository`는 실제 질의를 맡는 사례가 있다. 기존 검색 조건을 먼저 재사용한다. `Corp`, `Ct`, `Login`은 별도 엔티티 모듈 두 곳을 확인한다. 하나를 수정하면 양쪽 매핑과 스키마 차이를 검사한다.

## 3. API 또는 화면을 연결할 때

1. 뷰·필드·오류 키의 실제 참조를 검색한다. `graphql` 모듈에서 계약과 구현, 컨트롤러의 `@SchemaMapping`, `@QueryMapping`, `@MutationMapping` 및 상속 메서드를 맞춘다. 단순 CRUD는 [인사 기본 빈](../../components/organization/graphql/src/main/java/com/nowone/hr/graphql/service/HrCrudConfiguration.java)처럼 공통 구현을 사용한다. 별도 응답을 조립할 때만 전용 구현을 둔다. 조회 전용 동작에 쓰기 API를 덧붙이지 않는다.
2. [소속 스키마](../../components/organization/graphql/src/main/resources/graphqlall/hr/hr.groupuser.graphqls)와 [JS 쿼리](../../ui/runtime/src/data/operations.json)처럼 인자·타입·필수 여부·별칭을 양쪽에서 대조한다. 조회와 변경이 다른 루트에 연결될 수 있다.
3. [등록부](../../ui/runtime/src/data/screens.json)에서 뷰와 경로를 찾고 [페이지](../../ui/runtime/src/data/screens.json), [Express 배치](../../ui/runtime/src/data/screens.json), [어댑터](../../ui/runtime/src/domain/policy.ts)를 구분한다. 기존 위젯을 조합하고 동작은 어댑터에서 연결한다. 화면 전용 HTML이나 초기화 스크립트를 복제하지 않는다.
4. [프롬프트에서 변경안 만들기](web.md)를 따른다. [화면 선언](../../ui/runtime/src/data/screens.json)의 `panes`가 트리의 `oid`를 그리드의 검색·편집 `groupOid`로 전달한다. 공통 바인딩을 바꾸면 부서·그룹·가상 그룹 세 화면을 확인한다.

## 4. 새 구조가 반복될 때

[생성 진입점](../../tools/ai/src/main/java/com/nowone/cm/gen/source/SourceGenMain.java)과 [산출물 목록](../../tools/ai/src/main/java/com/nowone/cm/gen/source/SourceGenerateService.java)을 확인한다. 프로젝트 템플릿은 업무 스타터를 포함한다. GraphQL SDL과 예제 요청은 업무별 `graphql` 모듈로, SQL과 DBML 문서는 JPA 모듈로 보낸다. 화면 경로는 [현행 등록부](../../ui/runtime/src/data/screens.json)에서 읽는다. 기존 JS·Express 형식의 출력은 호환용이며 현재 관리자 화면 등록부를 자동 변경하지 않는다.

새 모델과 산출물 범위가 결정된 경우에 사용하는 순서다.

1. 현재 작업에서 확정한 DBML 입력을 `-PdbmlFile`로 명시한다. 신규 테이블 하나는 `-Ptable`, 산출물은 `-Partifacts=dto,repository,service`처럼 고른다. 일반 모델은 기본 17종과 업무별 공통 CRUD 설정을 만들고 트리 모델은 기본 19종을 사용한다. 명시적으로 전체 23종을 고르면 전용 GraphQL 구현도 포함된다.
2. `:now-cm-gen:previewSources`로 경로·경고·충돌을 확인한다. 미리보기는 코드를 기록하지 않는다. 새 프로젝트 구조는 `previewProject`로 따로 본다.
3. 소스 생성이 작업 범위에 들어갈 때만 빈 임시 출력 경로를 `-PoutputDir`로 지정해 `generateSources`를 실행한다. [OutputPlan](../../tools/ai/src/main/java/com/nowone/cm/gen/OutputPlan.java)은 기존 파일과 충돌하면 기록을 거부한다. 도중 I/O 실패 때는 부분 출력 여부를 확인한다.
4. 기존 파일에 맞출 때는 차이만 반영한다. 수동 메서드, 빈 이름, 경로, 트랜잭션, 키, 이벤트, 등록부를 보존한다. 생성 결과와 독립적으로 정한 기대값으로 검증한다. 단일 조건 변경은 해당 코드만 수정한다.

[DBML 생성기](../../tools/ai/src/main/java/com/nowone/cm/gen/dbml/DbmlParser.java)는 단일 기본키만 지원한다. 저장소의 [share.dbml](../../database/dbml/share.dbml)에서 회사·언어·문구 키를 복합 기본키로 쓰는 `now_share_message`는 수동 관리 대상이다. 해당 키의 열과 순서를 확인하고 미리보기 경고에 제외 사유를 표시한다. 이 테이블을 직접 선택하거나 다른 파일에서 복합 기본키를 쓰면 생성을 거부한다.

### 계층별로 생성하기

REQ-038의 [생성 범위](../../tools/ai/src/main/java/com/nowone/cm/gen/source/GenerationScope.java)는 `-Pscope=MODEL`처럼 지정한다. `-Partifacts`와 함께 쓰면 기록 전에 거부한다. 프로젝트 템플릿도 필요한 경우 `-PwithSources=true`를 지정한다.

| 범위 | 원본 모델에서 만들어지는 코드 |
|---|---|
| MODEL | DTO와 이벤트 |
| PERSISTENCE | MODEL, 저장소 계약, JPA 엔티티와 어댑터 |
| SERVICE | MODEL, 저장소 계약, 서비스 계약과 기본 구현, 이벤트 리스너 |
| API | MODEL, 서비스 계약, GraphQL 스키마와 요청 예제, GraphQL 서비스와 컨트롤러 |
| FULL | 기본 전체 소스와 호환용 화면 산출물 |

각 범위는 업무별 `api/src/test` 아래에 DTO 추가 이벤트 실행 예제를 포함한다. 업무 디렉터리의 `generation.md`와 `generation.json`에서 실제 출력 목록과 인덱스 등 별도 반영할 제약을 확인한다. 전체 솔루션 기동에는 선택하지 않은 구현을 따로 조립해야 한다. [범위별 검사](../../tools/ai/src/test/java/com/nowone/cm/gen/ProjectGenerationTest.java)는 임시 모델의 생성 코드와 예제를 컴파일해 호출한다. DTO에 업무 메서드를 추가하고 테스트에서 호출하도록 편집한 뒤 동일 대상으로 다시 생성하면 충돌을 거절해야 한다. 생성기 없이 수정된 코드를 다시 컴파일해 실행하며 각 단계 전후의 모든 출력 경로와 내용을 대조한다.

### 새 업무를 연결하는 방법

[템플릿 안내](../../tools/ai/project_template/component/README.md)를 따른다. `hr`과 `organization`은 같은 업무를 가리킨다. DBML과 Java 패키지에 쓰는 코드는 `hr`, 디렉터리는 `components/organization`이다.

새 업무는 임시 폴더에서 생성한 컴포넌트와 모듈 등록 조각을 함께 검토한다. 같은 ID를 덮어쓰지 않도록 루트 [등록부](../../gradle/modules.json)에 새 항목만 합친다. 첫 빌드 전에는 새 모듈에만 `spotlessApply`를 실행하고, `checkComponents`와 해당 모듈 빌드로 역할과 참조를 점검한다. 실행 앱과 관리자 화면 등록은 별도로 선택한다. 선택형 REST 어댑터의 위치는 `adapters/integration/<업무 이름>`이다.

### 재현 예제

[새 예제 모델](../example/demo.dbml)에는 oid, title, page_count가 있다. 기본 검색 경로는 `database/dbml`이다. 다음은 명시한 파일만 사용하는 미리보기다. PowerShell이 확장자를 별도 인자로 전달하지 않도록 각 속성 전체를 따옴표로 감싼다.

```powershell
.\gradlew.bat --offline -q :now-cm-gen:previewSources '-PdbmlFile=docs/example/demo.dbml' '-Ptable=now_demo_book' '-PoutputDir=build/now-gen-preview'
```

실행 결과는 `DOMAIN demo TABLES 1`, `TABLE now_demo_book DemoBook`, `FILES 19 CONFLICTS 0`이다. 일반 모델 17종에 공통 CRUD 설정과 화면 등록부가 하나씩 더 붙었다. 이는 계획된 파일 수다. GraphQL 요청 예제 텍스트가 하나 포함되며 자동으로 실행된 테스트는 아니다. 코드 파일을 기록하거나 컴파일하지 않았다.
