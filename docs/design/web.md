---
type: Reference
title: "HTTP, GraphQL, 관리자 화면"
description: "HTTP와 GraphQL 요청이 관리자 화면까지 이어지는 구성 및 스키마와 화면 조립 경로를 설명한다."
tags: [HTTP, GraphQL, 관리자화면]
---
# 05 · HTTP, GraphQL, 관리자 화면

[목차](../guide/contents.md) · [HTTP 매핑](../ref/http.md) · [GraphQL](../ref/schema.md) · [화면](../ref/ui.md) · [프런트 파일](../ref/client.md)

## 서버에서 화면까지

[설정](../../solutions/admin/src/main/resources/application.yml)은 `classpath*:graphqlall/**/`과 `classpath*:graphqlcstm/**/`로 선택한 JAR의 [공통 스키마 2개와 업무 스키마](../ref/schema.md)를 읽는다. 공통 검색 타입에는 `isOrigin`, `isOr`가 있고 `LongMap.value`는 `Long!`이다. 이전 `graphql/` 경로를 하드코딩한 외부 소비자는 경로를 바꾼다. [GraphQlConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlConfig.java)는 Long, BigDecimal, Date, DateTime과 깊이 제한 12, 스키마 매핑 보고서, 암호화 인터셉터를 등록한다.

예를 들어 `HrGroupUser`의 스키마는 Query.hrGroupUser 아래 get/list/listWithPage/count/countAll, Mutation.hrGroupUser 아래 add/edit/remove를 제공한다. 아래는 **스키마에 맞춘 예제**다. 접근 가능한 테스트 사용자·회사와 테스트 행이 필요하다.

```graphql
query Membership($oid: String!) {
  hrGroupUser { item: get(oid: $oid) { oid groupOid userOid startTime endTime } }
}
```

변수가 `{"oid":"first"}`이고 해당 행의 그룹이 A라면 `data.hrGroupUser.item.groupOid`가 A인지 확인한다. 오류 배열, 요청 자체의 실패, 결과 행이 없는 null, 선택하지 않은 필드를 구별한다. 인증·권한·요청 헤더 등 실제 전송 계약은 `ui/runtime/src/network/api.ts`와 서버의 예외 변환기에서 확인한다.

1. `atlas.py HrGroupUser`에서 필드와 시그니처를 찾아 `@QueryMapping`과 `@SchemaMapping`의 이름, 상속 메서드, 실제 주입 서비스를 대조한다. 스키마 선언만 있는 상태는 실행 검증이 필요하다.
2. 업무 서비스는 업무 규칙, GQL 서비스는 응답 조합에 집중한다. `DefaultHrGroupUserGqlService`는 JOB 코드를 읽어 표시값을 채운다. 목록에서 매 행마다 같은 코드를 재조회하지 않는지 확인한다.
3. 기존 JS 쿼리의 operationName, variables, item 별칭, 필드 선택과 오류 콜백을 보존한다. `AmPermHashList`의 스키마는 `am.permhash.graphqls`에 있다. `Query.authenticate`는 직접 인자를 받는 형태다. 파일명과 표준 CRUD 가정만으로 연결을 추정하지 않는다.

## 프롬프트로 관리자 화면 개발

개발자는 업무 목표, 기준 화면과 수락 조건을 설명한다. 화면 도구는 [매핑 파일 목록](../../ui/runtime/tools/mappings.mjs)을 읽고 원본 화면이 속한 관리자 또는 CMS 스타터의 XML에 경로를 등록한다. AI가 [화면 선언](../../ui/runtime/src/data/screens.json)을 찾아 작업한다. [React 진입점](../../ui/runtime/src/main.tsx)은 서버가 정한 뷰를 [A2UI Surface](../../ui/runtime/src/data/surfaces.json)에서 찾아 표시한다. [Express 컴파일러](../../ui/runtime/tools/compile.mjs)는 공식 SDK의 카탈로그로 root, 제목, 본문과 위젯을 구성한다.

| 변경 범위 | 구현 위치 |
|---|---|
| 표시 열, 검색, 기본 행 수, 배치 | [Zod 계약](../../ui/runtime/src/schema.ts)과 [화면 도구](../../ui/runtime/tools/screen.mjs) |
| 표, 트리, 선택 시 재조회 | [TanStack Table과 Query](../../ui/runtime/src/Panel.tsx), [표 렌더링](../../ui/runtime/src/Grid.tsx), [업무 규칙](../../ui/runtime/src/domain/policy.ts) |
| 입력 검증과 변경 | [React Hook Form](../../ui/runtime/src/domain/Editor.tsx), [업무 액션](../../ui/runtime/src/domain/Actions.tsx) |
| 권한, CSRF, 암호화 전송 | [API](../../ui/runtime/src/network/api.ts)와 기존 Spring 서버 |
| 디자인 | [Tailwind CSS](../../ui/runtime/src/styles/nowjs.css), [Radix 기반 공통 컴포넌트](../../ui/runtime/src/ui.tsx) |

[저장 화면 관리](../../ui/runtime/src/domain/Saved.tsx)는 서버가 검증한 화면 정의를 이용한다. 화면 관리에서 적용, 임시 저장, 게시, 버전 복원과 복사를 제공한다. 저장 화면은 원본 화면의 권한을 따르고 브라우저에서 새 메뉴를 열 때 서버에 접근 가능 여부를 다시 확인한다. 실제 서버는 진입 스크립트에 버전 쿼리를 붙이므로 동적 모듈에서 진입 스크립트를 다시 가져오지 않도록 한다.

서버의 허용 메뉴는 앱 내부 경로를 사용한다. 예를 들어 `/adminapp`에 배포할 때 허용 경로 `/adm/hr-dept-user`는 `/adminapp/adm/hr-dept-user` 링크와 대응한다. [관리자 진입점](../../ui/runtime/src/main.tsx)은 같은 출처의 허용 메뉴만 표시하고, 메뉴 이동 시 배포 경로를 제외한 `path`로 서버에 다시 권한을 요청한다. [실행 JAR 검사](../../tools/verification/test/nowjs-vite.cjs)는 하위 경로에서 번들, 메뉴 선택, 부서별 사용자 조회와 직무 검색을 확인한다.

### 목록 엔진과 검색 조건 전달

[그리드 선택](../../ui/runtime/src/domain/grid.ts)은 일반 목록에 DataTables를, 편집형 `InputGrid`에 [Tabulator](../../ui/runtime/src/EditableGrid.tsx)를 쓴다. 정렬·검색·페이지 변경은 두 엔진 모두 서버에 요청한다. `ssx.web.grid.engines`에 JSON 문자열을 설정하면 화면, 솔루션, 위젯 유형, 기본값 순으로 선택한다. 지정할 수 있는 값은 `datatables`와 `tabulator`다. 다음 설정은 공통 코드에 Tabulator를, 다른 화면에는 DataTables를 사용한다. `solution`을 제거하면 `types`를 적용한다.

```properties
ssx.web.grid.engines={"screens":{"share-code":"tabulator"},"solution":"datatables","types":{"InputGrid":"tabulator"}}
```

[CmGrid](../../ui/runtime/src/Grid.tsx)는 두 엔진에 같은 열, 셀, 선택 동작을 넘긴다. [브라우저 시험](../../ui/runtime/test/browser.mjs)은 같은 코드를 수정할 때 두 엔진의 요청과 저장 후 조회가 일치하고, 다른 화면에 다녀와도 저장 요청이 한 번만 발생하는지 검사한다.

여러 페이지가 있는 목록에서 편집을 시작하면 [편집 창](../../ui/runtime/src/domain/Editor.tsx)에 목록 페이지 이동 버튼이 나타난다. 예를 들어 `ssx.web.grid.page-policies={"hr-user":"block","share-code":"keep"}`으로 화면별 동작을 정한다.

| 설정값 | 이전·다음 페이지 버튼을 누른 결과 |
|---|---|
| `confirm` 또는 미지정 | 변경을 버릴지 확인한다. 취소하면 편집을 계속한다. |
| `block` | 저장하거나 취소할 때까지 페이지 이동을 막는다. |
| `keep` | 목록만 이동하고 편집 창의 원래 행과 입력값을 유지한다. |
| `save` | 저장 후 이동 버튼으로 입력값을 검증하고 저장한다. 실패하면 원래 페이지와 입력값을 유지한다. |

주 목록의 **검색 상태로 다시 열기**는 [검색 입력](../../ui/runtime/src/network/searchState.ts) 중 화면에 정의된 문자열 조건만 넘긴다. URL에는 페이지 번호만 붙이고 페이지 크기와 일회성 참조는 현재 탭 이력에 둔다. [임시 상태 API](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminStateController.java)는 사용자·회사·Client·세션·화면과 권한을 다시 검사한다. 검색 조건은 최대 64 KiB이고 세션당 8개까지 보관한다. 5분이 지나거나 한 번 복원하면 다시 쓸 수 없다. 저장 명령과 편집 중인 값은 전달하지 않는다.

[공유 그룹](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareGroupService.java)은 하위 노드의 개별 상태를 보존한다. 활성 상태를 조건으로 조회하면 비활성 조상 아래의 노드는 목록과 건수에서 빠진다. 비활성 자식도 삭제 전 먼저 정리해야 하며 다른 유형의 부모로 옮길 수 없다.

### 권한 여러 건 선택

메뉴·리소스 권한에서 ‘현재 페이지 선택’은 화면에 보이는 권한을 기존 선택에 더한다. ‘검색 결과 전체 선택’은 적용한 검색 조건으로 모든 페이지를 다시 읽고 성공했을 때만 선택 목록을 교체한다. 체크를 해제한 행은 페이지를 이동하거나 정렬해도 제외된다. 다른 검색어를 적용하면 선택을 지운다. 조회가 거절되거나 건수가 달라지면 다시 조회하거나 선택을 해제한다. 최종 저장 요청은 기존 권한 목록 API를 사용한다.

### 숫자·통화·날짜 표시

관리자 앱은 로그인한 회사의 `ssx.web.formats.company.<회사 OID>`와 해당 Client의 `ssx.web.formats.client.<회사 OID>.<Client OID>`에 설정한 JSON만 전달한다. [표시 형식 목록](../../ui/runtime/src/domain/formatters.ts)은 회사와 Client에서 각각 언어별 값, 기본값을 읽고 개인 환경설정, 화면, 필드 순서로 적용한다. 같은 단계에서는 Client가 우선한다.

```json
{
  "languages": {"ko": {"locale": "ko-KR"}},
  "defaults": {"currency": "KRW"},
  "screens": {"share-code": {"timeZone": "Asia/Seoul"}},
  "fields": {
    "ShareCode.sortOrder": {"kind": "number", "digits": 0},
    "ShareCode.code": {"kind": "custom", "pattern": "분류 {value}"}
  }
}
```

금액 필드는 `kind`를 `currency`, 일시 필드는 `date`로 지정한다. 환경설정의 표시 통화는 기호와 소수 표시를 바꾸며 환산하지 않는다. 정밀 소수는 문자열로 전달한다. 자릿수를 줄일 때는 짝수 반올림을 사용한다. 사용자 정의 패턴은 실행 코드 없이 값 한 곳만 치환한다. 조회 결과, 편집 원본과 저장 요청에는 표시 문구를 넣지 않는다.

### 조건부 폼

[필드 규칙](../../ui/runtime/src/domain/conditions.ts)은 솔루션 보기의 `form.rules`에서 지정한다. 다음은 공통 코드가 A일 때 설명을 필수로 하고, 코드 유형과 코드를 합쳐 이름을 계산하는 예다.

```json
{
  "share-code": {
    "form": {
      "model": "ShareCode",
      "mode": "partial",
      "order": ["codeType", "code"],
      "rules": {
        "codeNote": {
          "visible": {"field": "codeType", "equals": "JOB"},
          "enabled": {"field": "code", "equals": "A"},
          "required": {"field": "code", "equals": "A"}
        },
        "codeName": {"calculate": {"op": "concat", "from": ["codeType", "code"], "separator": "-"}}
      }
    }
  }
}
```

조건은 필드 값과 문자열의 일치 여부를 검사한다. `not`이 true이면 반대로 판정한다. 기본 필수 조건은 유지한다. 숨기거나 비활성화한 입력은 수정 전 값을 유지하며 삭제 명령을 적용하지 않는다. 권한 주체의 속성 전환에 필요한 ATTR 값과 참조 초기화는 해당 업무에만 선언했다.

계산은 문자열 결합과 안전한 비음수 정수 합계(`sum`)를 지원한다. 입력 의존 순서로 계산하며 결과를 직접 편집할 수 없다. 순환, 미등록 필드, 숨김 식별자, 비밀 필드 참조는 폼을 열 때 거부한다. 화면 규칙은 서버의 권한과 입력 검증을 변경하지 않는다.

### 편집 보호와 환경설정

관리자 메뉴는 `Ctrl+K`로 검색한다. [편집 창](../../ui/runtime/src/domain/Editor.tsx)에서 값을 바꾼 뒤 닫기, 취소, Esc 또는 다른 메뉴로 이동을 선택하면 변경을 버릴지 확인한다. 저장에 실패하면 입력한 값이 남고, 초기화하면 편집을 시작할 때 읽은 값으로 돌아간다. 새로고침과 탭 닫기에는 [브라우저 이탈 경고](../../ui/runtime/src/domain/lifecycle.ts)를 사용한다.

[세션 확인](../../ui/runtime/src/network/session.ts)은 관리자 화면 진입과 창 포커스 복귀 시 `/adm/api/session`에서 사용자와 로그인 세대를 비교하고 업무 화면의 접근 권한을 재확인한다. 서버가 알려 준 유휴 제한의 4분의 1 또는 60초 중 짧은 시간이 남으면 **로그인 연장**을 제안한다. 응답을 주기적으로 조회해 세션을 계속 살려 두지 않는다. 만료 시 폼을 닫고 다시 로그인해야 한다. 저장 요청은 재전송하지 않는다. 아래에서 설명하는 개인 초안은 같은 계정과 회사, Client로 다시 로그인한 뒤 편집 창에서 복원한다.

같은 출처와 배포 경로의 탭은 BroadcastChannel을 사용한다. 지원하지 않는 브라우저에서는 storage 이벤트를 사용한다. 탭 사이에 사용자 정보, 세션 키, 검색 조건, 편집값을 보내지 않는다.

| 신호 | 발생 조건 | 받은 탭의 동작 |
|---|---|---|
| `changed` | 첫 인증 확인, 로그인 세대·사용자·Client 변경, 제한 시간 만료, 인증 실패 또는 메뉴 접근 거부 | 포커스가 돌아오기 전에도 자기 화면의 접근 권한과 세션을 서버에 확인한다. 해당 메뉴 권한만 회수되면 다른 허용 화면은 입력을 유지한다. |
| `renewed` | 사용자가 선택한 로그인 연장이 성공함 | 자기 세션을 확인하고 서버가 알려 준 제한 시간으로 만료 안내를 다시 계산한다. |
| `expired` | 사용자가 로그아웃을 선택함 | 입력 복원을 취소하고 즉시 화면을 잠근다. |

수신한 신호로 다시 검사한 결과를 다른 탭에 반복해서 알리지 않는다. 출처가 다른 탭은 직접 통신하지 않고 창으로 돌아왔을 때 서버에서 권한 회수와 만료를 확인한다. [두 탭 시험](../../ui/runtime/test/lifecycle.mjs)은 서로 다른 메뉴의 유휴 제한을 120초와 1,200초로 나눠 먼저 만료된 탭이 나머지 탭에 재확인을 요청하는지 검사한다. 로그인 세대 교체, 새 로그인, 401·403, 한 화면만 권한 회수, BroadcastChannel 미지원도 서버 응답 대역으로 검증한다.

[환경설정](../../ui/runtime/src/domain/PreferenceDialog.tsx)에서 테마, 언어, 지역 형식, 시간대를 바꾸고 개인 설정을 초기화할 수 있다. 현재 탭의 사용자·회사·Client별로 저장한다. [내 프로필](../../ui/runtime/src/domain/ProfileForm.tsx)은 [회사별 프로필 수정 권한](business.md)에 따라 서버가 허용한 항목만 표시한다. 프로필 모듈이 없으면 화면 설정은 그대로 사용할 수 있다. [언어와 시간대 선택](../../ui/runtime/src/domain/preferences.ts)에서 지원하지 않는 값은 건너뛴다.

- 로그인 전에는 선택한 언어, 브라우저, Client, 시스템 순으로 결정한다. 로그인 후에는 선택한 언어, 사용자, Client, 회사, 브라우저, 시스템 순으로 한국어와 영어 중에서 고른다.
- 시간대는 현재 탭의 선택을 우선한다. [서버 기본값](../../adapters/integration/web-admin-impl/src/main/java/com/nowone/web/admin/http/service/impl/DefaultAdminHttpModelService.java)은 `ssx.user.zone.<사용자 OID>`, `ssx.client.zone.<Client OID>`, `ssx.company.zone.<회사 OID>`, `ssx.default.zone` 순서로 읽고 모두 없으면 브라우저 시간대를 쓴다. 예를 들어 `ssx.default.zone=Asia/Seoul`로 설정한다. 시각 표시에만 적용하며 날짜 전용 입력값과 저장할 원본 시각은 바꾸지 않는다.

[브라우저 회귀 시험](../../ui/runtime/test/lifecycle.mjs)은 메뉴 검색과 편집 중 이탈, 저장 실패, 환경설정 초기화, 두 탭 로그아웃과 권한 회수를 재현한다. 오류 메시지는 `aria-describedby`로 입력에 연결한다. 창을 닫으면 원래 버튼이 남아 있는 경우 해당 버튼으로 초점을 돌린다. 브라우저의 접근성 트리와 키보드 동작을 검사한다. [단위 시험](../../ui/runtime/test/preferences.test.ts)은 언어 선택 순서와 날짜 경계, 일광 절약 시간 처리를 확인한다.

### 회사별 문구

기존 DB에서는 배포 전에 [문구 테이블 SQL](../../components/reference/persistence-jpa/src/main/resources/db/share/message.sql)을 사용하는 회사 스키마마다 적용한다. **환경설정 → 회사 문구 관리**는 `/adm/share-config` 권한이 있는 관리자가 현재 언어의 문구를 바꾸는 곳이다. **원문 복원**을 누르거나 기본 문구를 그대로 저장하면 해당 회사·언어·키의 변경분만 지운다. 적용 후 화면을 다시 열면 변경이 반영된다.

모듈은 `META-INF/now/messages/` 아래의 [한국어](../../ui/components/src/main/resources/META-INF/now/messages/ko.json)와 [영어](../../ui/components/src/main/resources/META-INF/now/messages/en.json) JSON에 키와 문구를 등록한다. [서버 서비스](../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareMessageService.java)는 같은 언어에서 다른 모듈의 키와 문구가 충돌하면 시작을 중단한다. [관리 API](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/AdminMessageController.java)는 로그인한 회사의 값만 반환한다. [화면](../../ui/runtime/src/network/messages.ts)에서 `message('action.save')`는 저장 버튼, `field.codeName`은 목록과 편집 폼의 공통 필드 이름에 적용된다. 아직 등록하지 않은 고유 문구는 기존 화면 번역을 따른다. [H2 시험](../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareMessageIntegrationTest.java)은 같은 DB에 있는 두 회사와 언어별 변경·원복을 검사한다.

### 업무 대시보드

관리자 메뉴의 **대시보드**에서 업무 현황과 나의 업무를 전환한다. 업무 현황은 권한별 지표와 목록을 보여 준다. 부서를 선택하면 소속 목록을 조회한다. 나의 업무는 바로가기와 공지·일정을 보여 주며 알림, 결재함, 최근 콘텐츠 상태 분포는 해당 원본을 사용할 수 있을 때 표시한다. 조회 범위는 현재 계정의 카탈로그와 각 업무 API에서 결정한다. 조회 결과는 저장하지 않는다.

**위젯 편집**에서 표시 여부·위치·너비를 선택하고 배치를 저장한다. 위치는 화면에서 1부터, 설정 파일에서 0부터 세며 너비는 1~3칸이다. 고정(FIXED)은 변경할 수 없고 필수(REQUIRED)는 숨길 수 없다. 기본(DEFAULT)은 숨김, 선택(OPTIONAL)은 추가가 가능하다. 고정 위치부터 확보하고 겹치는 항목은 다음 빈칸으로 보낸다. 너비 800px 이하에서 두 열, 540px 이하에서 한 열로 바뀐다. 개별 복원 또는 전체 복원 후 저장하면 해당 변경분을 지운다. [배치 변경분](../../ui/runtime/src/domain/widgetLayout.ts)은 현재 탭의 계정·회사·Client·대시보드별로 보관한다.

[기본 배치](../../ui/runtime/src/domain/dashboards.ts)는 공통, 솔루션, 회사, Client, 역할 순서로 적용한다. 같은 ID에 제목만 지정하면 앞 단계의 배치를 유지하고 `slots`를 지정하면 해당 목록을 교체한다. 서버에서 선택한 회사와 Client의 설정만 전달한다. 기존 화면 설정 JSON의 최상위에 다음 항목을 함께 둔다.

```properties
ssx.web.views.solution={"dashboards":[{"id":"main","title":"업무 현황"}]}
ssx.web.views.company.co1={"announcements":["월말 정산 안내"],"agenda":[{"date":"2027-01-29","title":"마감"}]}
ssx.web.views.client.co1.web={"dashboards":[{"id":"work","title":"오늘의 업무"}]}
ssx.web.views.role.ADMIN={"dashboards":[{"id":"team","title":"팀 현황","slots":[{"id":"people","mode":"REQUIRED","position":0,"width":1},{"id":"departments","mode":"FIXED","position":1,"width":2},{"id":"members","mode":"DEFAULT","position":3,"width":3}]}]}
```

개발자는 [createWidgets](../../ui/runtime/src/domain/widgetCatalog.ts)에 등록된 원본·구성요소·동작·포매터를 조합해 템플릿을 추가하고 `Dashboard`에 카탈로그를 넘긴다. `common`은 공통 입력 이름을 조회 열에, `binding.filter`는 조회 열을 상위 선택 필드에 연결한다. [갱신 설정](../../ui/runtime/src/domain/widgetRefresh.ts)의 최소 간격과 주기, [오류 정책](../../ui/runtime/src/domain/widgetFailure.ts)의 유지 시간은 밀리초 단위다. `refreshWidgets(topic)`으로 같은 주제를 구독하는 위젯의 갱신을 요청한다. AI 업무 안내는 `ssx.web.studio.ai=true`와 [공급자 등록](../../ui/runtime/src/domain/widgetData.ts)이 모두 필요하다. 기본 제공 외부 모델은 없다.

### 화면 설정과 권한

다음은 관리자 앱의 시작 설정 예시다. JSON 문자열은 한 줄에 쓴다. 화면 이름은 카탈로그의 route를 사용한다.

```properties
ssx.web.views.solution={"share-code":{"title":"직무 코드","pageSize":20}}
ssx.web.views.company.co1={"share-code":{"columns":["code","codeName","sortOrder"]}}
ssx.web.views.role.ADMIN={"share-code":{"pageSize":30}}
ssx.web.field-roles=HrUser.userEmail=HR_VIEW
ssx.web.studio.ai=false
```

[화면 설정](../../ui/runtime/src/domain/views.ts)은 표준 화면, 솔루션, 회사, 서버가 선택한 역할, 현재 탭의 개인 보기 순으로 적용한다. 제목과 페이지 크기, Row·Column 방향, 표시할 목록 열을 지정한다. 앞 단계가 제외한 열을 개인 보기에서 다시 노출할 수 없다. 개인 보기를 초기화하면 공통 보기가 남는다. Client의 테마와 사이드바 설정은 세션 검증 응답으로 적용하며 개인 테마가 우선한다.

열을 감추는 것만으로는 서버의 읽기 권한이 바뀌지 않는다. [GraphQL 필드 권한](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/GraphQlFieldPolicy.java)은 별칭과 fragment를 사용해도 스키마의 실제 타입과 필드로 판정한다. 위 예시에서는 HR_VIEW가 없으면 이메일 조회를 실행하지 않고 null을 돌려준다. 필수 필드에 적용하면 GraphQL의 null 전파 규칙에 따라 상위 항목도 사라질 수 있다.

[화면 편집](../../ui/runtime/src/domain/studio.ts)에서 제목과 배치를 지정하거나 JSON을 입력한다. Express 입력은 공식 컴파일러로 변환한다. AI 제안 입력은 `ssx.web.studio.ai=true`에서만 노출하며 외부 모델을 자동 호출하지 않는다. A2UI 1.0의 등록된 구성요소, 데이터 연결과 화면 ID는 유지한다. 저장 시 서버도 [카탈로그](../../platform/web/a2ui/src/main/java/com/nowone/cm/a2ui/impl/DefaultA2uiPageCatalog.java)를 대조한다. 업무 조회를 다른 API로 바꿀 때는 [공급자 등록](../../ui/runtime/src/network/api.ts)의 `registerRestProvider`에 조회 작업 이름과 `/api/` 하위 경로를 주거나 `providers.register`에 함수를 넘긴다. 반환한 해제 함수를 호출하면 원래 조회로 돌아간다.

### 폼 배치와 화면 이동

[공통 편집기](../../ui/runtime/src/domain/Editor.tsx)의 CmCrud는 A2UI 위젯의 모델과 [필드 목록](../../ui/runtime/src/data/fields.json)으로 폼을 만든다. 별도 설정이 없으면 자동 배치다. 다음 예시에서는 공통 코드 편집 창의 이름을 맨 앞으로 옮기고, 부서 화면으로 넘어가는 링크와 새 탭으로 사용자 화면을 여는 링크를 추가한다.

```properties
ssx.web.views.solution={"share-code":{"form":{"model":"ShareCode","mode":"partial","order":["codeName"]},"navigation":{"next":"hr-dept","tab":"hr-user"}},"hr-dept":{"navigation":{"previous":"share-code"}}}
```

- `partial`은 지정한 항목을 앞에 배치하고 나머지를 순서대로 붙인다. `dedicated`는 지정한 항목만 표시한다. 예를 들어 전용 폼의 order는 `["codeName","code","codeType"]`이다. 필수 항목을 빼거나 숨김 필드를 노출할 수 없다. 저장 명령과 권한은 원래 업무를 따른다.
- [이동 등록](../../ui/runtime/src/domain/catalog.ts)에서는 destination의 accept에 나열한 인수만 run에 넘긴다. 복귀 시점에 Promise를 완료하면 refresh를 호출한다. 메뉴·단계·새 탭은 로그인한 사용자의 허용된 화면 중에서 고른다. 모달·패널·인라인·맞춤 동작은 조회한 원래 행을 다시 찾는다. 전달받은 값으로 권한이나 업무 모델을 교체하지 않는다.
- 같은 설정 키를 여러 줄로 중복 선언하지 않는다. form, navigation, saveMode는 한 JSON 객체 안에 합친다. 업무 폼과 이동 설정은 솔루션 시작 설정으로 관리한다.

### 공통 코드 편집과 충돌

[입력 규칙](../../ui/runtime/src/domain/input.ts)은 공통 코드와 이름 양끝의 공백만 제거한다. 설명, 암호, 본문 원문은 유지한다. 코드와 이름은 200자, 설명은 2,000자까지 받는다. 수정 시 설명을 빈칸으로 지우고 저장하면 기존 값이 남는다. **설명 지우기**는 `clearCodeNote`, **기본 순서로**는 `defaultSortOrder`를 true로 보낸다. 같은 요청에 대상 값과 초기화 플래그를 함께 넣지 않는다. 새 코드 등록 시 순서 0은 서버 자동 채번에 사용된다.

편집 중 원본이 바뀌면 [편집기](../../ui/runtime/src/domain/Editor.tsx)가 상세 정보를 다시 읽고 변경 필드와 버전을 표시한다. 내 입력은 남아 있다. 원본과 비교한 뒤 편집 창을 다시 열어 필요한 변경만 적용한다. 저장 직전의 경쟁을 방지하려면 업무 서비스에서도 버전을 비교해야 한다. 공통 코드는 읽어 둔 updateTime을 수정 요청에 포함한다. [공개 오류](../../ui/runtime/src/network/publicError.ts)는 errorId와 correlationId를 표시한다. 오류별 문구를 바꾸려면 언어 JSON에 `error.<errorId>` 키를 정의한다.

**여러 행 검증**은 유형·코드·이름·설명·정렬 순서 순으로 탭으로 구분한 1~100행을 받는다. [검증 창](../../ui/runtime/src/domain/ValidationPreview.tsx)은 정수 형식과 건수부터 확인하고 `shareCode.validateRows`의 결과와 화면 오류를 행·열·필드별로 표시한다. 이 명령은 유효한 행도 저장하지 않는다.

### 복합 저장의 범위

[저장 동작](../../ui/runtime/src/domain/composite.ts)은 업무 서비스의 트랜잭션 경계를 따른다. 기본 단건 폼은 독립적으로 저장하고, 게시판 글은 작성·공개·연결을 처리하는 전용 명령을 사용한다. 분류 트리에서 콘텐츠를 등록하면 `addCmsContentTaxon` 한 번으로 콘텐츠와 분류를 함께 저장한다.

```properties
ssx.web.views.solution={"cms-content-taxon":{"saveMode":"staged"}}
```

이 설정은 분류 연결에 실패해도 콘텐츠를 보존하려는 경우에만 사용한다. 콘텐츠를 먼저 확정한 뒤 반환된 콘텐츠 ID와 초안 리비전으로 분류를 연결한다. 두 번째 작업에 실패하면 편집기에서 원본 수정을 잠그고 **분류 연결 재시도**를 제공한다. 재시도할 때 본문을 다시 등록하거나 파일을 다시 올리지 않는다. 창을 닫아도 먼저 저장한 콘텐츠는 남는다.

### CMS 편집 내용 임시 저장

[CMS 설치 기본 설정](../../components/content/starter/src/main/resources/config/optional/cms-writing.properties)은 마지막 변경 10초 후 제목, 본문, 게시판·분류, 이미지·첨부 참조와 추가 설정을 개인 초안에 저장한다. 아래는 제목과 본문만 저장하는 재정의 예시다. `autoSeconds`가 0이면 수동 저장만 허용한다. 정책이 없으면 업무 저장만 가능하다.

**새 글 쓰기**는 목록에서 고른 게시판을 우선하며 선택이 없으면 기본 게시판을 사용한다. HTML은 서식 도구와 원문 중 선택하고 기존 텍스트·마크다운·JSON은 해당 형식으로 편집한다. **저장**은 작업본을 만들고 **바로 게시**는 공개로 전환한다. 사이트와 게시판 경로가 구성돼 방문자가 읽을 수 있을 때 글 보기와 주소 복사를 제공한다. 공식 페이지와 문서는 검토를 요청하고 반려 의견에 따라 수정한 뒤 다시 요청한다. 다른 담당자가 승인한다.

개인 초안은 JSON 직렬화 결과가 65,536바이트를 넘거나 이미지 원본이 들어 있으면 저장하지 않는다. 입력을 줄이거나 업무 저장으로 작업본을 남긴다. 실패한 경우 입력을 유지한 채 **임시 저장 재시도**를 누른다. 초안에는 파일 참조만 저장한다. 복원할 때 회사와 사용자, 첨부 접근 권한을 다시 확인한다.

### CMS 사진과 자료 공개

파일 HTTP 모듈(`http-upload`)과 글·첨부 권한이 있으면 HTML 본문에 사진을 붙여넣거나 끌어놓고 **본문 이미지**로 여러 장을 선택할 수 있다. **기존 이미지**에서 파일명을 검색해 다시 사용한다. 본문 아래에서 대체 텍스트와 너비를 조정하고 교체하거나 제거한다. **글 설정**에서 대표 이미지 한 장과 첨부 한 건을 선택한다. 업로드 실패 시 재시도하면 같은 임시 식별자를 사용한다. 개인 초안에서 참조하는 파일은 정리에서 제외된다.

**게시 시 이미지와 첨부 공개 허용**은 글의 리비전마다 적용하며 처음에는 꺼져 있다. 미리보기는 로그인 세션과 60초 권한에 묶인다. 방문자는 현재 공개 경로에서 해당 리비전에 공개 연결된 자료만 읽는다. 이전 주소와 중단한 글의 파일은 다시 요청해도 열리지 않는다. 원본 삭제 대신 글에서 참조를 제거한 뒤 다시 게시한다. 다른 글의 연결은 유지된다. [실제 파일 시험](../../tools/verification/test/cms-media.cjs)은 임시 저장·복원, 미리보기, 공개와 회수를 같은 파일로 비교한다.

```properties
ssx.web.drafts={"cms-content":{"model":"CmsContent","schema":"1","fields":["cntTitle","cntBody"],"autoSeconds":10}}
```

[임시 저장](../../ui/runtime/src/domain/DraftBar.tsx)은 업무 원본과 공개본을 변경하지 않는다. 기존 게시물은 CMS 초안 리비전 또는 수정 시각으로 식별한다. 신규 작성은 여러 건을 저장할 수 있다. 수정은 같은 사용자와 원본 리비전·화면 버전에 대해 한 건을 갱신한다. [관리자 API](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiDraftController.java)는 요청마다 메뉴 권한과 허용 필드를 검사하며 회사·Client·사용자 범위는 서버가 정한다. 암호와 인증 키를 제외하고 입력 128개, JSON 64 KiB로 제한한다.

같은 화면을 다시 열어 **초안 복원**을 선택한다. 원본 리비전, 화면, 모델, 대상, schema 또는 저장 버전이 달라지면 복원을 중단한다. 호환되지 않는 화면 변경 시 schema 값을 올린다. 개인 임시 저장 파일은 `now.a2ui.directory` 아래 `editor-drafts`에 보관된다. 단일 서버의 파일 저장을 기준으로 시험했다. [서비스 시험](../../platform/web/a2ui/src/test/java/com/nowone/cm/a2ui/impl/A2uiDraftServiceTest.java)은 저장소 재개방·소유자 격리·충돌을, [브라우저 시험](../../ui/runtime/test/draft.mjs)은 고정 응답으로 CMS 원본 유지와 수동·자동 저장을 확인한다.

[관리자 통합 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/CmsEditorialIntegrationTest.java)은 일회용 H2에서 분류·게시판 연결만 실패시켜 원자적 저장과 단계별 저장의 확정 범위를 비교한다. 프로젝트 루트에서 `./gradlew --offline :now-admin-mvc-server:test --rerun --tests '*CmsEditorialIntegrationTest'`를 실행한다. 로그인한 편집자의 수동 저장과 2초 자동 저장도 확인하려면 실행 전에 환경 변수 `NOW_DRAFT_BROWSER=true`, `NODE_PATH`에 `ui/runtime/node_modules`의 절대 경로, `CHROME_PATH`에 Chromium 실행 파일 경로를 지정한다.

알림 모듈을 설치해 `notice-jpa`를 사용하면 [환경설정의 알림](../../ui/runtime/src/domain/NoticePreferences.tsx)에서 일반·선택 알림을 끌 수 있다. 필수·긴급 알림은 해제할 수 없다. 모듈이 없으면 알림 항목은 표시되지 않는다. [알림함](../../ui/runtime/src/domain/NoticeInbox.tsx)은 최근 알림과 확인 대기를 구분한다. [열람·확인과 상위 보고](../requirements/product-04.md#req-068--확인)는 수신자별로 기록한다.

### 로그인 만료 뒤 편집 복원

`ssx.web.drafts`의 화면별 설정에 resume을 추가한다. 예를 들어 다음은 코드 이름과 설명을 임시 저장하도록 허용하고, 만료 직전 탭 메모리에는 코드 이름만 남긴다.

```properties
ssx.web.drafts={"share-code":{"model":"ShareCode","schema":"1","fields":["codeName","codeNote"],"resume":"CUSTOM","restoreFields":["codeName"]}}
```

| resume | 만료 직전에 보관하는 내용 |
|---|---|
| NONE | 메모리에 남기지 않는다. |
| MEMORY | fields에 지정한 일반 입력만 보관한다. |
| DRAFT | 메모리 복사 없이 이미 서버에 저장한 초안을 다시 연다. 설정된 화면의 기본값이다. |
| AUTO | 서버에 반영된 초안과 입력이 같으면 그 초안을 사용하고, 다르면 메모리에 허용 입력을 보관한다. |
| CUSTOM | fields와 restoreFields에 모두 지정한 입력만 메모리에 보관한다. |

만료 안내 뒤 잠긴 화면에 **새 탭에서 로그인**이 보이면 같은 사용자·회사·Client로 로그인한 뒤 원래 탭에서 **재로그인 확인**을 누른다. 편집하던 항목을 다시 열고 **만료 전 입력 복원**을 선택한다. [재인증 확인](../../ui/runtime/src/network/relogin.ts)은 세션 세대와 메뉴 권한, 서버가 다시 렌더링한 화면의 접근 범위와 설정이 일치하는지 대조한다. [복원 처리](../../ui/runtime/src/domain/recovery.ts)는 원본 ID·버전과 화면·모델·스키마가 같을 때만 동작한다. 명시적 로그아웃은 메모리 복원을 제공하지 않는다.

탭 메모리는 최대 64 KiB 한 건이고 5분 안에 한 번만 사용한다. 탭을 닫거나 새로고침하면 사라진다. 암호, 토큰, 키, 파일은 메모리 복원 대상에서 제외한다. 발행·저장·삭제를 자동 재전송하지 않는다. [브라우저 시험](../../ui/runtime/test/recovery.mjs)은 세션과 화면 응답을 교체해 계정 전환, 권한 회수, 원본 변경, 허용 필드와 사용 횟수를 확인한다.

### 스타일과 반응형 화면

CSS는 `src/styles/`에 모은다. [nowjs.css](../../ui/runtime/src/styles/nowjs.css)는 관리자 색상과 테마, 탐색 메뉴, 검색 폼을 관리하고 [records.css](../../ui/runtime/src/styles/records.css)를 불러온다. Tailwind의 소스 경로는 상위 src 전체를 포함해야 한다. [auth.css](../../ui/runtime/src/styles/auth.css)와 [pages.css](../../ui/runtime/src/styles/pages.css)는 각각 인증과 공용 화면 진입점에서 불러온다. 서버가 사용하는 세 번들의 파일명은 유지한다.

부서 사용자 화면에서는 선택한 메뉴, 부서와 현재 목록의 제목을 함께 확인한다. 표 영역이 700px 이하이면 각 행의 열 이름을 값 앞에 표시한다. 작은 화면에서도 정렬, 수정, 작업 메뉴와 페이지 이동을 쓸 수 있다. [브라우저 검사](../../ui/runtime/test/browser.mjs)는 390px과 320px에서 표 내부 가로 넘침을 검사하고, 320px에서 정렬과 행 작업을 확인한다. 새 열에는 한국어·영어 표시 이름을 지정하고 상태는 색상과 텍스트로 구분한다.

### 로컬 모델로 개발

프로젝트 루트에서 `npm install --prefix build/nowjs-inference node-llama-cpp@3.22.5`로 프로젝트 의존성과 분리한 추론 도구를 준비한다. Apple Silicon에서는 Metal을 자동 선택하고 다른 환경에서는 CPU를 사용한다. `NOWJS_GGUF`에 사용 권한이 있는 로컬 GGUF 파일의 절대 경로를 지정한다. 모델을 다른 위치에 설치하면 `NOWJS_LLAMA_HOME`을 설치 루트로 지정한다. 개발 명령은 ui/runtime 안에서 실행한다.

```powershell
pnpm screen ai '공통 코드(share-code)를 기반으로 신규 화면 "코드 검토"를 share-code-review 경로에 만들고 한 페이지에 20건씩 조회해 줘.' '사용자(hr-user) 목록을 한 페이지에 50명씩 표시해 줘.'
node test/real-ai.mjs
node test/real-ai.mjs --complex
node test/real-ai.mjs --both
pnpm screen session
```

`ai`는 기록하지 않는다. `ai-apply`는 새로 추론하고 검증 후 기록한다. [실제 모델 시험](../../ui/runtime/test/real-ai.mjs)은 테스트 사본에서만 기록한다. Chrome 경로는 CHROME_PATH로 지정한다. 기준 화면이 하나로 확정되면 도구가 경로를 유지한다. 후보가 여러 개면 모델이 선택한다. 모델에서 받은 행 수와 배치는 요청과 대조한다. 도구가 경로와 제목을 읽고 표시 열과 검색 조건을 필드 사전에서 찾는다. 기준 화면의 트리, 목록, 선택 관계, 편집기와 업무 동작을 유지한다. 한 목록을 중심으로 구성된 화면에 적용한다. 복수 목록, 새 API와 새 업무 규칙은 코딩 AI가 추가하고 검증한다.

`session`은 한 줄에 요청 하나 또는 JSON 문자열 배열 하나를 받는다. 모델을 재사용하며 매번 화면 정의를 새로 읽고 변경안을 출력한다. `session-apply`는 줄 단위로 반영한다. 표준 입력이 닫히면 모델을 해제한다. 열과 검색 조건은 아래처럼 쉼표로 나열하고 마침표로 구분한다.

> 부서 사용자(hr-dept-user) 기반 신규 화면 "부서별 검토"를 dept-review 경로에 만들고 부서 트리 아래 소속 목록을 세로 배치로 20건씩 표시해. 표시 열은 이름, 직무 아이디, 상태. 검색 조건은 이름, 상태.

> 사용자(hr-user) 목록을 한 페이지에 30명씩 변경해 줘. 표시 열은 이름, 이메일, 상태. 검색 조건은 이메일, 상태.

`--complex`는 위 두 요구를 함께 반영한다. `--both`는 모델 하나로 단순·복합 요청을 순서대로 처리한다. 첫 사본의 검증과 다음 추론을 겹치며 서로 다른 사본에서 두 결과를 검증한다. 기준 화면은 `origin`으로 추적한다. 원본과 작업, 위젯 또는 대화상자 연결이 달라지면 검증에서 거부한다.

코딩 AI는 `pnpm screen ask "부서 사용자"`로 대상을 조회하고 `pnpm screen plan`에 표준 입력으로 변경분을 전달한다. 예를 들어 `{"route":"hr-dept-user","pageSize":20,"direction":"Column","reverse":true}`는 부서 선택과 등록 관계를 유지하고 표시 순서를 바꾼다. `apply`는 변경분을 실제 반영한다. 신규 뷰는 from과 view를 함께 지정한다. 기존 뷰 권한과 별도로 새 경로의 서버 메뉴와 접근 권한을 확인한다.

### 같은 화면의 개발 경로 비교

[동일 과제 비교 시험](../../ui/runtime/test/compare.mjs)은 위 복합 요청을 사용한다. [직접 작성](../../ui/runtime/test/direct-screen.mjs)은 화면 선언과 뷰를 코드로 작성하고 공통 컴파일러를 호출한다. AI 경로는 매번 두 문장을 다시 추론한다. 단일 후보의 표시 열과 검색 조건은 모델 준비 전에 필드 사전에서 확인한다. 잘못된 필드를 묶음 끝에 넣어도 추론하거나 파일을 변경하지 않는다.

로컬 GGUF와 Chrome을 준비한 뒤 macOS에서 저장소 루트 기준으로 실행한다. 의존성 설치와 모델 경로는 위의 로컬 모델 절차를 따른다. 비교 횟수는 1~5이며 생략하면 일반 회귀만 실행한다.

```sh
export CHROME_PATH="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
A2UI_E2E=true A2UI_COMPARE_ROUNDS=5 ./gradlew --offline --max-workers=3 -I tools/verification/a2ui-domains.gradle :now-admin-mvc-server:test --tests '*A2ui*Test' --rerun
grep '^SCREEN ' solutions/admin/build/a2ui-browser.log
```

같은 원본 스냅샷에서 매번 별도 사본을 만들고 직접 작성과 AI의 실행 순서를 바꾼다. 파일 반영 뒤 카탈로그, 타입 검사, Vite 빌드와 Chrome을 실행한다. 번들이 준비되면 로그인한 서버 탭에서 H2 검사도 시작한다. 57개 화면과 필드 조건, 템플릿·Surface·양쪽 카탈로그·뷰 매핑을 모두 대조한다. JSON 객체의 키 순서는 무시하고 배열 순서는 확인한다. 하나라도 실패하면 합산 배율을 출력하지 않는다.

로그의 `SCREEN SAMPLE`에서 `development`는 사본 준비부터 파일 반영까지, `total`은 모든 필수 검사가 끝날 때까지의 밀리초다. `preview`에는 빌드가 포함되며 `types`와 `h2`는 일부 겹친다. `SCREEN PAIRS`는 직접 작성 코드를 재실행한 시간과 실제 추론을 포함한 시간의 비율이다. 최초 작성과 사람의 입력을 포함하는 개발 배율은 [측정 기준과 결과](../review/analysis.md)를 따른다.

### 검증

`pnpm test`, `pnpm build`, `pnpm test:browser dev`, `pnpm test:browser preview`로 단계별 확인한다. [H2 브라우저 시험](../../ui/runtime/test/js/a2ui-e2e.cjs)에서는 실제 관리자 서버로 로그인하고 소속 변경과 권한 거부를 확인한다. [비교 실험](../review/analysis.md)에서 모델 대기와 재작업까지 포함한 총 경과를 비교한다.

PowerShell 7에서 저장소 루트의 `./tools/verification/test-a2ui.ps1 -Full -Offline`을 실행하면 로컬 의존성을 사용해 프런트와 Spring을 함께 검사한다. 모델 경로를 생략하면 AI 시험이 생략된다. 변경한 화면은 먼저 개발 서버와 미리보기에서 확인하고, 실제 업무 데이터의 저장과 변경은 격리한 DB에서 확인한다.

| 대상 | 확인한 범위 | 남은 검증 |
|---|---|---|
| [기준 56개](../../ui/runtime/test/routes.json) | 뷰, 위젯과 조회 연결, Chrome에서 실제 서버 화면 진입 | 화면별 모든 변경 작업과 실패 후 상태 |
| [업무 동작](../../ui/runtime/test/js/a2ui-e2e.cjs) | 로그인, 부서 소속 등록·수정·상세·삭제, 게시된 화면 복원, 파일 업로드와 재조회, 권한 회수 | 다른 검토자의 승인, 모든 권한 조합과 첨부 유형 |
| [브라우저 검사](../../ui/runtime/test/browser.mjs) | 고정 응답에서 목록 행 수, 부서 필터, 이력 복원 변수, 콘텐츠 분류 연결, 좁은 화면과 메뉴 검색 | 실제 작업자 사용성 평가 |
| [실제 모델](../../ui/runtime/test/real-ai.mjs) | 신규 부서별 검토 화면과 사용자 목록 변경, 조회 변수·DOM·선택 창 검증 | 신규 메뉴 배포와 권한 부여, 새로운 업무 규칙 |

[자산 검사](../../ui/runtime/test/assets.test.ts)는 활성 템플릿 44개를 순회한다. [관리자](../../ui/components/src/main/resources/templates/a2ui/admin.html), 인증과 공용 화면이 각각 nowjs, auth, pages 번들을 사용한다. Gradle이 만든 dist/vite 폴더를 NOWJS_ASSET_DIR로 지정하면 Chrome에서 체크리스트와 인증 입력도 확인한다. 외부 계정 동의와 실제 토큰 교환에는 등록한 테스트 앱과 계정이 필요하다.

[화면별 검사](../../ui/runtime/test/js/a2ui-workflows.cjs)는 실제 서버와 [고정 응답](../../ui/runtime/test/js/a2ui-fixture.mjs)을 구분한다. H2 결과는 관리자 서버 build/a2ui-coverage.json, 고정 응답 결과는 now-js/build/a2ui-fixture-coverage.json에 기록된다. [모델 생성 화면과 서버 연결 검사](../../ui/runtime/test/js/model-server.cjs)는 인증된 기준 화면에서 격리 사본의 프런트 번들만 바꾼다. 메뉴를 추가하거나 서버 권한과 GraphQL 응답을 바꾸지 않는다.

[캐시 키 검색](../../ui/runtime/src/domain/cache.ts)은 바이너리 키에 문자열 검색을 보낼 때 발생한 서버 오류를 피하기 위해, 서버 권한과 그룹 조건을 적용한 결과를 100행씩 읽어 키를 정확히 비교한다. 대량 데이터의 요청 수와 응답 시간을 별도로 측정해야 한다.

### 빈 목록에서 실제 데이터 변경까지

[브라우저 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/A2uiBrowserTest.java)은 실행마다 새 H2, 임의의 루프백 포트, 임시 파일 저장소와 테스트 계정을 준비한다. 읽기 검사는 인증 세션을 공유하는 탭 세 개가 나눠 맡는다. 읽기 검사가 끝나면 관리 화면과 파일·CMS를 두 탭에서 나눠 검증한다. CMS가 참조하는 파일은 같은 탭에서 업로드하고 CMS 검사 후 삭제한다. 서버 재시작과 DB 검사가 성공한 뒤에만 H2 결과 파일을 공개한다. 상세 결과는 [화면별 검증표](../../aiworks/records/now-js-screen-coverage.md)에 있다.

| 대상 | 실제로 검증하는 동작 |
|---|---|
| 회사 스키마, IP 필터, 인증 코드, 엔티티 해시, 자동 로그인 키 | 등록한 행의 서버 ID로 수정한 값을 다시 읽고 삭제 후 같은 ID가 사라졌는지 확인한다. |
| 메뉴 권한, 리소스 권한 | 같은 자원의 권한을 하나씩 추가·해제한다. 매번 재진입해 개수와 권한명이 모두 일치하는지 확인한다. |
| 파일 관리 | 테스트 파일을 올려 바이트를 읽고 이름을 고친다. 삭제 후 비활성 상태와 다운로드 거절을 확인한다. |
| 게시판, 게시판 글, 미디어, 발행 이벤트, 미리보기 토큰, 분류, 콘텐츠 분류, 웹훅, 웹훅 이벤트 | 부모·자식과 리비전 관계를 유지하며 등록·수정·삭제한다. 상태로 지우는 데이터와 실제 행이 사라지는 데이터를 구분해 DB와 대조한다. |
| 콘텐츠 검토 | 콘텐츠에서 심사를 요청한다. 본인 반려와 직접 편집이 허용되지 않고 원본 삭제 뒤에도 요청 이력이 남아야 한다. |

정수 입력은 필드 정의의 숫자 형식을 사용한다. 날짜를 편집하지 않으면 [편집기](../../ui/runtime/src/domain/Editor.tsx)가 원래 시각과 밀리초를 보존한다. 미리보기 토큰의 다른 필드만 바꾸는 경우에도 만료 시각을 그대로 둔다.

**새 화면을 추가할 때** [공통 조작](../../ui/runtime/test/js/crud-h2.cjs)의 `open`은 화면 선언의 `primary`와 `binding.source`로 주 위젯과 하위 목록을 찾는다. 일반 그리드는 [관리 화면 사례](../../ui/runtime/test/js/crud-admin.cjs)처럼 경로, 바꿀 필드와 등록값을 지정한다. `grid`가 등록 표식, 동일 ID의 수정값, 재진입 후 값과 삭제 결과를 확인한다. 부모가 필요한 경우 [CMS 사례](../../ui/runtime/test/js/crud-cms.cjs)처럼 `parent`를 넘기고 논리 삭제라면 `status`를 명시한다. 여러 화면에 의존하는 업무나 이력은 원본의 허용된 명령을 사용한다. 목록이 비었는데 변경 검증이 없으면 시험이 실패한다.

macOS에서 아래 순서로 실행한다. 설치된 Chrome의 경로와 로컬 캐시를 사용한다. 캐시가 없으면 `--offline`을 뺀다.

```sh
export CHROME_PATH="/Applications/Google Chrome.app/Contents/MacOS/Google Chrome"
(cd ui/runtime && pnpm install --frozen-lockfile && pnpm test && pnpm build && node test/js/a2ui-fixture.mjs)
A2UI_E2E=true ./gradlew --offline --max-workers=3 -I tools/verification/a2ui-domains.gradle :now-admin-mvc-server:test --tests '*A2ui*Test' --rerun
(cd ui/runtime && node test/coverage-report.mjs)
```

전체 결과를 기록하기 전에 두 검사 모두 성공했는지 확인한다. 단독 재현은 Gradle 선택자를 `*A2uiBrowserTest.exercisesAdminPagesInIsolatedBrowser`로 좁힌다. 같은 작업 사본에서 서버 테스트가 실행되는 동안 런타임 JAR을 다시 빌드하지 않는다.

### Google SSO 확인 범위

[연동 시험](../../solutions/admin/src/test/java/com/nowone/web/mvc/spring/config/GoogleSsoDiscoveryTest.java)은 로컬 OIDC 제공자에서 테스트 키로 서명한 토큰을 교환한다. 테스트용 환경 변수 네 개(`NOWJS_GOOGLE_DISCOVERY=true`, `SNS_GOOGLE_CLIENT_ID=fixture-client`, `SNS_GOOGLE_CLIENT_SECRET=fixture-secret`, `SNS_OPENID_ISSUER=https://fixture.example.test`)를 함께 설정하면 Google 공개 설정을 이용한 인가 URL 생성과 로컬 취소 콜백도 검사한다. 동의를 취소하면 해당 세션의 요청을 소비하고 400을 반환한다. 로컬 로그인에 성공한 일반 사용자는 인증을 유지하며 관리자 전용 경로에서 403 거절을 받는다. [SSO 검증 기록](../../aiworks/records/now-js-sso.md)에 외부 연결과 로컬 시험의 범위, 재실행 명령을 구분해 두었다.

## 사용자가 저장한 페이지

[A2uiPageController](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageController.java) → `DefaultA2uiPageService` → `FileA2uiPageRepository` 순으로 확인한다. 저장 명령은 회사, slug, source, revision, spec을 포함한다. [A2uiPageStore](../../solutions/admin/src/main/java/com/nowone/web/mvc/controller/a2ui/A2uiPageStore.java)는 `now.a2ui.directory` 설정을 사용하고 없으면 사용자 홈의 `.nowone/a2ui`에 기록한다. 서버 클래스패스의 카탈로그와 디스크에 저장된 사용자 화면은 따로 보관한다.

| 요청 | 예상 또는 실패 분기 |
|---|---|
| POST `/adm/api/a2ui/validate` | 유효하면 204, 잘못된 정의는 400 |
| POST `/adm/api/a2ui/pages/{slug}` | 첫 리비전 201, 이후 200, draft 기본 false |
| GET `/adm/api/a2ui/pages/{slug}/history` | 권한과 회사 범위 안에서 버전 확인 |
| 복사·복원·게시 해제 | 현재 버전과 대상 확인, 오래된 버전 또는 원본 변경 충돌 409 |
| 서버의 도메인 오류 변환 | 권한 거절 403, 없음 404. 메뉴 진입 POST는 405 |

409가 발생하면 최신 버전과 저장하려던 변경 차이를 확인한다. 자동 덮어쓰기를 피한다. UI 단위 검증 후에는 브라우저에서 저장·새로고침·재진입·다른 회사 접근을 확인한다.

## 편집 이력

일반 CRUD는 원상 복구가 기본이다. 실행 앱의 `ssx.web.views.solution`에서 각 화면의 `form`에 `"history":{"limit":2,"fields":["codeName","codeNote"]}`를 추가하면 지정한 입력만 취소·재실행한다. 1~50단계이며 한 상태가 64 KiB를 넘으면 이력을 비운다. 비밀값·숨김·읽기 전용 항목은 제외한다. 저장, 원상 복구, 편집 종료와 사용자·회사·Client 변경은 복원 경계다.

## 단계형 폼

화면의 `form.steps`에 2~20개 단계를 등록한다. 각 단계는 중복 없는 `title`과 `fields`를 가지며 편집 가능한 일반 필드를 한 번씩 배치한다. 선택 단계의 `when`은 앞 단계의 `field`와 `equals`로 분기한다. 기본 필수 필드는 항상 방문하는 단계에 둔다. [공통코드 예시](../../ui/runtime/test/steps.mjs)는 기본 단계의 코드에 따라 설명 단계를 건너뛴다.

중단한 입력은 탭 메모리에 한 건만 5분간 유지한다. 다시 편집할 때 기존 조회가 성공하고 사용자·회사·Client·화면 선언·원본과 버전이 같은 경우에만 이어서 입력할 수 있다. 다른 분기와 비밀값은 복원하지 않는다. 영속 초안은 기존 초안 정책을 따른다.

## 단축키

화면별 `ssx.web.views.solution`의 `shortcuts`에서 메뉴 검색(find), 도움말(help), 검색 필드 이동(focus)을 설정한다. 기본값은 각각 Ctrl 또는 Cmd+K, ?, / 이다. 상단 키보드 버튼에서 현재 사용자의 회사·Client·화면별로 변경하거나 해제할 수 있다. 입력기와 모달이 먼저 처리한다. 검색 필드는 활성 위젯에서 먼저 찾고 없으면 화면에서 찾는다. 브라우저 세션을 종료하면 개인 설정이 사라진다.

## 즐겨찾기와 최근 방문

관리자 사이드바의 즐겨찾기는 기본 메뉴·화면의 경로 키만 서버에 보관한다. 고정한 항목이 먼저 나오며 같은 고정 상태 안에서 순서를 바꾼다. 즐겨찾기는 50개까지 등록할 수 있다. 최근 방문은 기본으로 켜져 있으며 중복을 제외한 20개를 유지한다. 한 항목만 잊거나 기록을 꺼서 최근 방문 전체를 지울 수 있다.

`POST /adm/api/a2ui/favorites`는 서버에서 로그인 사용자, 회사와 Client를 확인하고 원본 메뉴 권한을 재검사한다. 회수된 메뉴는 숨긴다. `now.a2ui.directory` 아래 `navigation`에 소유자별 최신 상태만 원자적으로 교체한다. 여러 서버에서 사용하려면 파일 잠금과 원자적 교체를 지원하는 공용 저장 경로가 필요하다.
