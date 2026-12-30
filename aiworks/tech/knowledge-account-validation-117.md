# 이슈 117의 Account/U 검증 기록

[Person과 Affiliation 설계](../../docs/specs/knowledge/person-affiliation.md)와 구분해 읽는다.

## 역사 자료 — #117 Account/U 모델의 실행 및 교육 기록

**여기부터 문서 끝까지는 당시 기준선**이다. 아래 §1~4 및 하위 번호, “현재”, “이 모델”, “실제”는 2026-11-17의 #117 실행 모델·환경을 가리킨다. 지금의 서버 생존·DB 상태를 재확인한 것이 아니며 새 실행 승인도 아니다. 기존 define/insert/delete·복구·실제 조회 안내는 역사적 자료로만 보존하며 이번 문서 정비에서 실행하지 않는다. 실사용·재실행은 현재 상태 확인과 별도 승인 없이는 하지 않는다.

작성일: 2026-11-17.
대상: **이슈 #117에서 구현·검증한 모델·조회·판단 흐름**을 사용하는 설계자·개발자·데이터 조회 담당자.
환경: TypeDB CE **3.14.2 / TypeQL 3.x**, 기본 DB `test_db`.

> **기준과 실행 경계**
>
> 이 매뉴얼에서 “시스템에 정의된 타입”은 #117의 [실행 스키마](../draft/onto/typedb-validation/schema.tql)에 선언된 **Entity 5개·Relation 7개·Attribute 10개**를 뜻한다. 저장소의 모든 업무 테이블이나 TypeDB 시스템 타입을 뜻하지 않는다.
>
> 현재 검증 DB는 `test_db`이고 독립 변형 DB 4개도 존재한다. **이 DB들에 아래 define/insert/delete를 실행하지 않는다.** §4 실습은 별도로 승인받아 만든 빈 연습 DB에서만 수행한다. 이 문서 작성 과정에서는 DB 생성·쓰기·삭제를 실행하지 않았다.
>
> 일반 TypeDB 기능을 망라하는 입문서가 아니다. §1~2는 #117의 실제 타입, §3은 그 타입을 조회·조작하는 데 필요한 문법, §4는 **실제 S1 픽스처를 NowOne Corp 이야기로 풀어 쓴 예제**다. 다른 모델이나 임의의 정책을 추가하지 않는다.
>
> 기존 스키마는 3.13.6에서 시작해 3.14.2에서도 검증했다. 아래 define/insert는 실제 실행 파일과 대응한다. 쿼리는 기존 검증과의 대응을 명시하며, 이번 문서 작성에서 새로 실행했다고 주장하지 않는다. 실제 결과는 [#117 최종 결과보고](../report/2026_11/task_m100_117_report.md)와 JSON 증거를 참고한다.

## 1. Entity, Relation, Attribute 요약표

### 1.1 세 가지 타입의 차이

| 종류 | 표현 대상 | 이 모델의 예 | 설계 관점 |
| --- | --- | --- | --- |
| Entity | 독립적으로 식별할 업무 객체 | 사용자·조직·문서 | 객체의 정체성을 표현한다 |
| Relation | 객체들이 역할을 갖고 참여하는 업무 사실 | 소속·책임·금지 | 관계 자체에도 ID·원천·유효 기간을 붙인다 |
| Attribute | 객체/관계가 소유하는 타입 있는 값 | ID·활성 여부·시각 | 문자열·불리언·datetime 등의 값과 제약을 표현한다 |

Relation은 SQL 외래 키의 별칭이 아니다. “어떤 사용자가 어느 조직에 언제부터 어떤 소속으로 참여했는가”를 독립된 사실로 다룬다.

### 1.2 Entity 전체

아래 `object-id`, `source-system`, `source-version`은 모든 Entity가 소유하는 공통 필수 속성이다.

| 타입명 | 종류 | 설명 | 주요 Attribute | 참여 Relation과 역할 |
| --- | --- | --- | --- | --- |
| `account` | Entity | 로그인 계정 식별 객체. 업무 사용자와 분리한다 | 공통 3개 | `account-link:account` |
| `workforce-user` | Entity | 조직 소속·문서 접근 판단의 주체인 업무 사용자 | 공통 3개, `active` | `account-link:user`, `organization-membership:user`, `read-denial:subject`, `document-management:manager` |
| `organization` | Entity | 부서·팀 등 조직 단위 | 공통 3개, `active`, `valid-from`, 선택 `valid-until` | `organization-membership:organization`, `organization-hierarchy:parent/child`, `document-responsibility:organization` |
| `document` | Entity | 본문과 분리한 문서 식별 객체 | 공통 3개 | `document-responsibility:document`, `policy-application:document`, `read-denial:document`, `document-management:document` |
| `policy-version` | Entity | 행위·하위 조직 포함 옵션을 가진 정책 버전 | 공통 3개, `action`, `include-descendants` | `policy-application:policy` |

이 스키마에는 사람 이름·조직명·문서 제목·회사명 Attribute가 없다. §4의 이름과 제목은 이야기와 ID 대응표에만 사용한다. 임의로 `has name` 같은 구문을 추가하면 미정의 속성 오류가 발생한다.

### 1.3 Relation 전체

모든 Relation은 `fact-id`, `source-system`, `source-version`, `active`, `valid-from`, 선택 `valid-until`을 소유한다.

| 타입명                       | 종류       | 설명                             | 역할 → 참여 Entity                                             | 추가 Attribute      |
| ------------------------- | -------- | ------------------------------ | ---------------------------------------------------------- | ----------------- |
| `account-link`            | Relation | 계정을 업무 사용자에 연결                 | `account` → `account`, `user` → `workforce-user`           | 없음                |
| `organization-membership` | Relation | 사용자의 대표/일반 조직 소속               | `user` → `workforce-user`, `organization` → `organization` | `membership-kind` |
| `organization-hierarchy`  | Relation | 상위→하위 조직 연결                    | `parent` → `organization`, `child` → `organization`        | 없음                |
| `document-responsibility` | Relation | 조직의 문서 책임                      | `organization` → `organization`, `document` → `document`   | 없음                |
| `policy-application`      | Relation | 정책 버전을 특정 문서에 적용               | `policy` → `policy-version`, `document` → `document`       | 없음                |
| `read-denial`             | Relation | 사용자·문서·행위를 특정한 명시적 금지          | `subject` → `workforce-user`, `document` → `document`      | `action`          |
| `document-management`     | Relation | 해당 문서의 사용자 READ 금지 등록·해제 관리 범위 | `manager` → `workforce-user`, `document` → `document`      | 없음                |

각 Relation 인스턴스는 각 역할의 참여자 **정확히 1개**를 갖는다(`relates … @card(1)`). 복수 소속·복수 책임 조직은 별도 Relation 인스턴스를 여러 개 만들어 표현한다. Entity는 각 역할에 여러 번 참여할 수 있다(`plays … @card(0..)`).

### 1.4 Attribute 전체

| 타입명 | 종류·값 타입 | 설명 | 소유 대상·주요 제약 |
| --- | --- | --- | --- |
| `object-id` | Attribute / `string` | 업무 객체 ID | Entity 5종 각각 `@key` |
| `fact-id` | Attribute / `string` | 관계 사실 ID | Relation 7종 각각 `@key` |
| `source-system` | Attribute / `string` | 사실/객체의 원천 시스템 | 모든 Entity·Relation, `@card(1)` |
| `source-version` | Attribute / `string` | 원천 스냅샷/버전 | 모든 Entity·Relation, `@card(1)` |
| `active` | Attribute / `boolean` | 업무상 활성 상태 | 사용자·조직·모든 Relation, `@card(1)` |
| `valid-from` | Attribute / `datetime` | 유효 시작 시각 | 조직·모든 Relation, `@card(1)` |
| `valid-until` | Attribute / `datetime` | 유효 종료 시각 | 조직·모든 Relation, `@card(0..1)`; 미소유는 열린 종료 |
| `membership-kind` | Attribute / `string` | 소속 구분 | `organization-membership`, `@card(1)`; 함수에서 `representative/general` 사용 |
| `action` | Attribute / `string` | 적용/금지 행위 | `policy-version`, `read-denial`, `@card(1)`; 현 검증 정책은 `READ` |
| `include-descendants` | Attribute / `boolean` | 책임 조직 하위까지 인정할지 | `policy-version`, `@card(1)` |

**제약 해석 시 주의**

- `@key`는 해당 소유 타입에 대한 식별·유일성 제약이다. 모든 Entity/Relation을 통틀어 ID가 전역 유일하다고 추정하지 않는다.
- `membership-kind`·`action`은 현재 스키마에서 문자열 타입이다. 표의 업무 값 목록이 곧 스키마 enum 제약이라는 뜻은 아니다.
- 동일한 Attribute 타입·값을 여러 객체가 공유할 수 있다. 속성 인스턴스를 삭제하는 것과 특정 객체의 소유 연결을 제거하는 것은 다르다.
- 기간은 **`[valid-from, valid-until)`**이다. 시작은 포함하고 종료는 포함하지 않는다.
- 현재 `datetime`은 시간대 없는 값을 사용하며, 입력을 **UTC로 정규화**한다. 예: `2026-11-16T09:00:00+09:00` → `2026-11-16T00:00:00`.

## 2. Entity 상세 설명 및 관계 정의

### 2.1 `account` — 인증 계정과 업무 사용자의 분리

로그인 식별과 업무 소속을 같은 객체로 취급하지 않기 위한 Entity다. 계정 연결 사실은 “누구로 해석되는가”만 알려주며 그 자체로 문서 권한을 주지 않는다.

| Attribute        | 필수성  | 의미       |
| ---------------- | ---- | -------- |
| `object-id`      | 필수·키 | 계정 ID    |
| `source-system`  | 필수   | 계정 원천    |
| `source-version` | 필수   | 계정 원천 버전 |

```text
account ── account-link(account: 계정, user: 업무사용자) ── workforce-user
```

- 계정은 `account-link:account`를 수행한다.
- 연결 Relation의 `active`·기간을 평가한다.
- 스키마는 계정이 여러 연결 Relation에 참여하는 것을 허용한다. **유효 사용자 하나로의 해석**은 조회/평가 단계에서 확인한다.
- 반환이 0행·복수행일 때 임의 사용자를 고르지 않는다. 현재 실행기는 식별 미확정으로 처리한다.
- 계정에 `active` Attribute가 정의되어 있다고 착각하지 않는다. 이 스키마의 계정 상태 모델은 사용자 상태와 다르다.

### 2.2 `workforce-user` — 업무 판단의 주체

대표 부서뿐 아니라 일반 소속도 가질 수 있다. 이름이 같다는 이유로 계정을 병합하거나 자연인 동일성을 추론하지 않는다.

| Attribute | 필수성 | 의미 |
| --- | --- | --- |
| `object-id` | 필수·키 | 업무 사용자 ID |
| `source-system`, `source-version` | 각각 필수 | 업무 사용자 원천과 버전 |
| `active` | 필수 | 사용자 활성 여부 |

| 연결 Relation | 사용자 역할 | 상대 참여자 | 의미 |
| --- | --- | --- | --- |
| `account-link` | `user` | `account: account` | 연결된 로그인 계정 |
| `organization-membership` | `user` | `organization: organization` | 대표/일반 소속 |
| `read-denial` | `subject` | `document: document` | 해당 문서 READ 금지 |
| `document-management` | `manager` | `document: document` | 해당 문서 금지 관리 범위 |

소속 Relation이 남아 있어도 사용자 `active=false`이면 READ 허용 후보가 되지 않는다. 사용자 Entity 자체에는 `valid-from/until`이 없으므로 사용자 기간 조회를 임의로 만들지 않는다.

### 2.3 `organization` — 소속·계층·문서 책임의 접점

조직은 단순 문자열 부서코드가 아니라 여러 종류의 사실을 연결하는 객체다.

| Attribute | 필수성 | 의미 |
| --- | --- | --- |
| `object-id` | 필수·키 | 조직 ID |
| `source-system`, `source-version` | 각각 필수 | 조직 원천과 버전 |
| `active` | 필수 | 조직 활성 여부 |
| `valid-from` | 필수 | 유효 시작 |
| `valid-until` | 선택·최대1개 | 유효 종료 |

```text
사용자 ── organization-membership ──> 소속 조직
상위 조직 ── organization-hierarchy(parent → child) ──> 하위 조직
책임 조직 ── document-responsibility ──> 문서
```

- `parent`와 `child`는 **같은 Entity 타입**이 수행하는 서로 다른 역할이다.
- 계층 방향은 상위→하위다. 책임 조직에서 사용자 소속 조직까지 내려가는 경로를 찾는다.
- 관계 H가 활성이라도 중간 조직이 비활성이면 현 정책의 유효 경로가 아니다.
- 조직 계층이 있다는 이유만으로 문서 권한을 주지 않는다. 문서 책임 R과 정책 적용 AP·하위 포함 옵션까지 필요하다.
- 현재 함수는 고정된 비순환 가상 그래프를 검증한다. 스키마만으로 순환이 금지되는 것은 아니다.

### 2.4 `document` — 본문 대신 문서 식별과 접근 근거를 연결

이 모델은 문서 내용을 복제하는 저장소가 아니다. 문서 식별 객체에 책임·정책·금지·관리를 연결한다.

| Attribute | 필수성 | 의미 |
| --- | --- | --- |
| `object-id` | 필수·키 | 문서 ID |
| `source-system`, `source-version` | 각각 필수 | 문서 원천과 버전 |

| 연결 Relation | 문서 역할 | 상대 역할 | 의미 |
| --- | --- | --- | --- |
| `document-responsibility` | `document` | `organization` | 책임 조직. 복수 책임은 별도 R 사실 |
| `policy-application` | `document` | `policy` | 실제로 이 문서에 적용된 정책 버전 |
| `read-denial` | `document` | `subject` | 사용자를 특정한 금지 |
| `document-management` | `document` | `manager` | 문서 한정 금지 관리 |

문서와 사용자를 직접 연결하는 금지 Relation은 조직 소속·책임 Relation과 별개다. 관리 지정도 READ 허용이나 감사 열람 권한으로 확대하지 않는다.

### 2.5 `policy-version` — 정책 내용과 적용 사실의 분리

“하위 조직을 포함하는 READ 정책”이라는 정책 내용과 “그 정책이 D2에 적용된다”는 사실은 다르다. 전자는 Entity, 후자는 `policy-application` Relation이다.

| Attribute | 필수성 | 의미 |
| --- | --- | --- |
| `object-id` | 필수·키 | 정책 버전 ID |
| `source-system`, `source-version` | 각각 필수 | 정책 원천과 버전 |
| `action` | 필수 | 현재 검증에서는 `READ` |
| `include-descendants` | 필수 | 직접 소속만 볼지, 유효 하위 경로도 인정할지 |

```text
policy-version ── policy-application(policy: 정책, document: 문서) ── document
```

정책 Entity가 존재하는 것만으로 문서에 적용되지 않는다. AP의 활성·기간과 문서 연결을 확인한다. `READ` 정책으로 `WRITE`·`DELETE`를 도출하지 않는다.

### 2.6 전체 관계를 읽는 실무 순서

```text
계정 A ─L→ 사용자 U ─M→ 소속 조직
                             ↑
                      H: 상위→하위 경로
                             ↑
                          책임 조직 ─R→ 문서 D
                                         ↑
                                    AP: 정책 적용
                                         ↑
                                     정책 버전 P

사용자 U ─B: READ 금지───────────────→ 문서 D
관리자 U ─G: 금지 관리───────────────→ 문서 D
```

1. 실제 계정 연결 L을 확인한다.
2. 같은 read 거래에서 해당 사용자의 후보·금지·관리 근거를 조회한다.
3. 후보의 M/H/R/AP/P를 **한 행의 연결된 근거**로 보존한다.
4. 확인된 금지를 우선하고 필수 평가의 불완전성을 별도로 확인한다.
5. 완결된 후보 부재와 “확인할 수 없음”을 구분한다.

최종 ALLOW/DENY/INDETERMINATE는 단순 match 한 번이나 금지 부재만으로 완성되지 않는다. 현 구현의 경계는 [실행기 안내](../draft/onto/typedb-validation/README.md)를 따른다.

## 3. TypeDB Match 구문 가이드

### 3.1 먼저 거래 종류를 선택한다

| 목적 | 거래 종류 | 구문 흐름 | 완료 조건 |
| --- | --- | --- | --- |
| 스키마 정의 | `schema` | `define …` | 컴파일·commit 성공 확인 |
| 조회 | `read` | `match … fetch …` | 결과·경고 검사 후 거래 close |
| 신규 데이터 삽입 | `write` | `insert …` | commit 성공 확인 |
| 기존 객체를 찾아 연결 추가 | `write` | `match … insert …` | 매칭 대상 확인 후 commit |
| 데이터를 찾아 삭제 | `write` | `match … delete …` | 대상·영향 확인 후 commit |

세미콜론 `;`은 문장 구분자이지 commit이 아니다. 같은 거래 안에서 오류가 나면 성공으로 처리하지 말고 거래를 닫는다. 이 프로젝트의 실행기는 commit 후에도 거래 종료 결과를 확인한다.

### 3.2 변수 바인딩과 타입·속성 제약

```typeql
match
  $u isa workforce-user,
    has object-id $id,
    has active true;
fetch {
  "userId": $id
};
```

| 표현 | 의미 | 주의 |
| --- | --- | --- |
| `$u`, `$id` | 쿼리 안의 변수 | SQL 문자열 보간이나 애플리케이션 변수와 다르다 |
| `$u isa workforce-user` | 인스턴스 타입 제약 | 타입 상속이 있다면 그 의미도 고려한다 |
| `$u has object-id "U1"` | 특정 타입·값의 속성 소유 | Entity의 필드명을 임의로 만들지 않는다 |
| `$u has object-id $id` | 소유 Attribute를 변수에 바인딩 | fetch에서 값으로 출력할 수 있다 |
| `$left is $right` | 두 변수가 동일한 개념을 가리키는 제약 | 값 비교와 개념 동일성을 구별한다 |
| `let $t = 2026-11-16T00:00:00` | 표현식 값을 변수에 바인딩 | 현재 스키마는 UTC 정규화 datetime |
| `let $u, $l in resolve-account($id, $t)` | 집합 반환 함수의 튜플 바인딩 | 함수가 먼저 정의되어 있어야 한다 |

변수는 이름으로 연결된다. 별도 SQL JOIN 키를 쓰지 않아도 Relation과 Entity 패턴에서 같은 변수를 사용하면 연결된 일치 결과를 찾는다. `match`는 위에서 아래로 데이터를 수정하는 명령 목록이 아니라 **동시에 만족할 패턴/조건**을 기술한다.

### 3.3 Relation의 역할을 명시한다

```typeql
match
  $u isa workforce-user, has object-id "U1";
  $o isa organization, has object-id $organizationId;
  $m isa organization-membership,
    links (user: $u, organization: $o),
    has fact-id $membershipId,
    has membership-kind $kind;
fetch {
  "organizationId": $organizationId,
  "membershipId": $membershipId,
  "kind": $kind
};
```

- `isa`는 Relation 타입, `links`는 역할별 참여자를 표현한다.
- 역할명이 같아도 소속된 Relation 타입이 다르면 다른 역할이다. 스키마의 `plays organization-membership:user`처럼 범위를 확인한다.
- 계층의 `parent/child`처럼 같은 Entity 타입이 양쪽에 참여하면 역할 방향이 특히 중요하다.
- `$m`을 바인딩하면 관계의 원천·기간·ID도 함께 조회할 수 있다.

### 3.4 비교·논리 조건과 기간 필터

값 비교에는 `==`, `!=`, `>`, `>=`, `<`, `<=`를 사용한다. 실제 데이터 타입이 비교 가능한지 확인한다.

| 추가 문법 | #117에서의 활용 예 | 주의 |
| --- | --- | --- |
| `isa!` | 정확히 특정 타입만 찾을 때 | `isa`는 하위 타입도 포함한다 |
| `$type sub organization` | 조직 타입의 상속 구조를 조사할 때 | 조직 데이터의 H 계층과 **타입 상속**은 다르다 |
| `$id contains "U"` | ID 문자열 탐색 | 대소문자 구분 없는 부분 문자열 비교 |
| `$id like "^U[0-9]+$"` | ID 형식 탐색 | Rust regex 문법. 값 비교이지 업무 사용자 식별 정책은 아니다 |
| `try { … };` | 선택 속성이 없어도 바깥 행을 유지할 때 | 3.x의 선택 패턴이며 `optional { … }`이 아니다 |

`!=`는 값 비동등 비교다. Entity가 서로 다른 인스턴스인지 확인하려면 `not { $left is $right; };`처럼 개념 동일성과 구분한다. `boolean`·`duration`은 동등/비동등 비교만 사용한다.

```typeql
match
  let $t = 2026-11-16T00:00:00;
  $u isa workforce-user, has object-id "U1";
  $m isa organization-membership,
    links (user: $u),
    has active true,
    has valid-from $start,
    has fact-id $id;
  $start <= $t;
  {
    not { $m has valid-until $absent-end; };
  } or {
    $m has valid-until $end;
    $t < $end;
  };
fetch {
  "membershipId": $id
};
```

| 패턴 | 의미 | 실무 주의 |
| --- | --- | --- |
| 여러 패턴을 연속 기술 | 논리 AND | 모든 조건이 맞아야 한다 |
| `{ … } or { … };` | 논리 OR | 밖에서 쓸 변수는 각 분기의 바인딩을 맞춘다 |
| `not { … };` | 해당 패턴의 일치 결과가 없음 | 원천이 완전하다는 보장과는 다르다 |
| `try { … };` | 선택 패턴; 내부 값이 없어도 바깥 결과 유지 | 다중 일치면 여러 행이 생길 수 있다. 자동 단일값 선택이 아니다 |
| `$start <= $t` | 시작 포함 | 시작 시각 당일부터 유효 |
| `$t < $end` | 종료 제외 | 종료 시각과 같으면 무효 |

위 쿼리는 **소속 관계의 기간**만 설명한다. 사용자·조직 활성/기간·정책·책임·금지까지 확인한 최종 접근 판단은 아니다.

OR 밖에서 사용하는 신규 변수는 모든 분기에서 바인딩한다. NOT 내부에서만 만든 변수는 밖으로 꺼내지 않는다. `try`의 신규 선택 변수를 다른 sibling 패턴에서 무분별하게 재사용하지 않는다.

### 3.5 fetch·정렬·집계

`fetch`는 필요한 결과 필드를 JSON 문서 모양으로 지정한다. 내부 객체 전체 대신 업무 ID·근거 ID를 선택하면 설명과 검증이 쉬워진다.

```typeql
match
  $u isa workforce-user, has object-id $id, has active true;
sort $id asc;
limit 20;
fetch {
  "userId": $id
};
```

```typeql
match
  $u isa workforce-user, has active true;
reduce $count = count;
fetch {
  "activeUserCount": $count
};
```

정렬·페이지 제한은 탐색 화면에 유용하지만, 권한 근거 전체를 평가해야 할 때 결과를 잘라 놓고 “없음”으로 결론내리면 안 된다. HTTP warning·결과 제한도 확인한다.

파이프라인 순서에 따라 의미가 바뀐다. `sort → limit`은 정렬한 상위 N행이고 `limit → sort`는 먼저 자른 N행만 정렬한다. 전체 집계 전에 limit하지 않는다. `fetch`는 마지막 단계이므로 뒤에 sort/limit을 붙이지 않는다.

### 3.6 match에서 insert로 연결

아래는 기존 계정·사용자를 찾아 **새 연결 사실 하나**를 추가하는 예다. 연습 DB에서만 실행한다.

```typeql
match
  $a isa account, has object-id "A1";
  $u isa workforce-user, has object-id "U1";
insert
  (account: $a, user: $u) isa account-link,
    has fact-id "L-DEMO-EXTRA",
    has source-system "manual-demo",
    has source-version "DEMO-v1",
    has active true,
    has valid-from 2026-01-01T00:00:00;
```

match가 0행이면 추가 대상도 없다. 여러 행이면 여러 삽입을 시도할 수 있다. `@key` 위반·중복 사실·모호한 계정 해석을 피하려면 **같은 조건으로 read 조회하여 행 수를 확인**하고, 실제 write 거래에서도 입력/제약을 검증한다. 사전 read만으로 동시 변경까지 방어되는 것은 아니다.

이 예제를 §4 초기 insert 뒤에 실행하면 U1에 대한 두 번째 연결 사실이 생긴다. 계정 해석 실행기의 “정확히 한 연결” 조건을 어길 수 있으므로 초기 실습 흐름에서는 실행하지 않는다.

### 3.7 삭제와 변경의 안전 원칙

삭제는 먼저 같은 match를 read 거래에서 조회해 대상 ID·종류·행 수를 확인한 뒤, 승인된 연습 DB의 write 거래에서 수행한다. 객체와 관계, 속성 소유 연결의 삭제는 구별해야 한다.

- Relation 사실을 삭제해도 역할 참여 Entity를 함께 삭제하는 의미로 해석하지 않는다.
- 공유 Attribute 인스턴스를 삭제하면 여러 소유자에 영향을 줄 수 있다.
- `@card(1)`·`@key` 등 최종 제약을 위반하면 commit이 실패할 수 있다.
- 이 프로젝트의 유효 기간/이력 모델에서는 업무상 해제와 물리 삭제가 같지 않다. 먼저 활성·기간·감사 보존 규칙을 정한다.
- `delete` 뒤 자동 commit·DB 초기화·실패 후 재삽입을 가정하지 않는다.

**예: 추가 실습에서 만든 L-DEMO-EXTRA 관계만 제거**

```typeql
match
  $l isa account-link, has fact-id "L-DEMO-EXTRA";
delete
  $l;
```

**예: Relation 자체가 아닌 선택 종료 속성의 소유 연결만 제거**

```typeql
match
  $m isa organization-membership, has fact-id "M1", has valid-until $end;
delete
  has $end of $m;
```

두 번째 쿼리는 **실제 실행하면 의미가 바뀐다.** 기본 S1의 M1에는 종료가 없어 매칭되지 않지만, V19 DB에서 실행하면 종료 경계를 제거하므로 절대 실행하지 않는다. 별도 연습 DB에서만 삭제 문법을 이해하는 용도로 사용한다.

| 삭제 구문 | 제거 대상 | #117에서의 주의 |
| --- | --- | --- |
| `delete $r;` | Relation 인스턴스 전체 | 해당 사실/근거가 사라진다 |
| `delete has $a of $x;` | 특정 소유 연결 | 필수 Attribute를 제거하면 commit 제약을 위반한다 |
| `delete links (user: $u) of $r;` | 특정 역할 참여 연결 | 현재 Relation의 각 역할은 `@card(1)`이므로 연결만 끊고 commit하면 실패한다 |

역할/필수 속성 교체라면 같은 write 거래에서 최종 제약을 만족하도록 복구해야 한다. 단순 삭제 예제로 업무 해제 정책을 정하지 않는다. TypeQL 2.x의 `delete $r isa account-link;`·`delete $x has $a;`를 3.x 예제로 사용하지 않는다.

### 3.8 #117의 저장 함수 9개와 Match의 연결

실제 정의는 [functions.tql](../draft/onto/typedb-validation/functions.tql), 매개변수·fetch 필드는 [queries.json](../draft/onto/typedb-validation/queries.json)을 기준으로 한다.

| 함수 | 입력 | 반환 근거·역할 |
| --- | --- | --- |
| `valid-organizations` | 평가 시각 | 활성·기간이 유효한 조직 |
| `resolve-account` | 계정 ID·시각 | 업무 사용자·L 연결. 사용자 active를 필터링하는 함수는 아님 |
| `read-policies` | 문서·시각 | 정책 버전·AP·하위 포함 옵션 |
| `active-memberships` | 사용자·시각 | 유효 조직·M·대표/일반 구분. 사용자 활성도 확인 |
| `descendant-paths` | 책임 조직·시각 | 유효 하위 조직·한 경로의 H ID 문자열 |
| `active-descendants` | 조직·시각 | 유효 하위 조직 |
| `read-candidates` | 사용자·문서·시각 | 정책·AP·R·M·책임/소속 조직·한 경로 |
| `active-read-denials` | 사용자·문서·시각 | 유효 READ 금지 B |
| `management-candidates` | 사용자·문서·시각 | 문서 한정 관리 G |

이 함수들은 일반 사용자 권한을 자동 부여하는 TypeDB 내장 기능이 아니라 **#117에서 구현한 업무 함수**다. `read-candidates`가 한 행을 반환해도 B·필수 평가 완전성을 결합하기 전 최종 ALLOW라고 표시하지 않는다. 과거 실패한 중첩 `candidate-evidence` 함수는 제거됐으므로 호출하지 않는다.

## 4. 가상 회사 NowOne Corp 실전 예제

### 4.1 이야기 — “팀원이라고 모든 본부 문서를 볼 수 있을까?”

NowOne Corp은 #117에서 사용한 가상 조직을 가진 회사라고 생각하자. 김지윤(U1)은 개발팀(O2), 이도현(U2)은 운영팀(O3)에 대표 소속되어 있다. 도현은 개발본부(O1)에도 일반 소속(M3)을 가진다. 박수빈(U3)은 연구팀(O4) 소속이며 D2의 금지 관리자다. 이름은 이해를 돕는 가명이고 실제 데이터에는 ID만 저장한다.

먼저 두 문서를 살펴보자.

- **D1: 개발팀 작업 안내** — 개발팀 직접 소속에게만 READ 정책을 적용한다.
- **D2: 개발본부 운영 안내** — 개발본부와 유효 하위 조직의 소속도 인정한다.

지윤은 D1의 직접 소속 경로와 D2의 하위 팀 경로를 가진다. 도현도 일반 소속 M3으로 D2의 허용 후보가 있지만 명시적 금지 B1이 우선한다. 수빈의 G1은 D2의 금지 관리 범위일 뿐 READ 허용이 아니다. 이 차이가 실제 검증의 V01·V02·V06·V14/MGT01이다.

| 이야기 속 대상 | ID | 표현 |
| --- | --- | --- |
| 지윤의 계정·업무 사용자 | A1 / U1 | `account` / `workforce-user` |
| 도현의 계정·업무 사용자 | A2 / U2 | `account` / `workforce-user` |
| 수빈의 계정·업무 사용자 | A3 / U3 | `account` / `workforce-user` |
| 비활성 사용자 / 소속 종료 사용자 / 비활성 경로 사용자 | A4/U4, A5/U5, A6/U6 | V08·V09·V10의 주체 |
| 개발본부 / 개발팀 / 운영팀 | O1 / O2 / O3 | `organization` |
| 연구팀 / 비활성 플랫폼부 / 플랫폼팀 | O4 / O5 / O6 | `organization` |
| 팀 작업 안내 / 본부 운영 안내 | D1 / D2 | `document` |
| 직접 소속 / 하위 포함 READ 정책 | P-DIRECT-v1 / P-DESC-v1 | `policy-version` |

이하 데이터는 **#117의 FIXTURE-S1과 같은 모델·ID·원천·관계·기간**이다. NowOne Corp은 이를 설명하는 이야기 배경이지 새로운 회사 Entity나 tenant 컬럼이 아니다. D3은 개발·운영 공동 매뉴얼, D4는 책임 조직 없음, D5는 적용 정책 없음, D6은 본부 직접 소속 전용 문서다.

재현 순서: **별도 승인된 빈 연습 DB → schema.tql define/commit → functions.tql define/commit → fixture-s1.tql insert/commit → 같은 read 거래의 계정/후보/금지/관리 조회**. 기본 `test_db`는 이미 준비되었으므로 조회만 한다. 함수가 필요한 조회 E를 실행하려면 [functions.tql](../draft/onto/typedb-validation/functions.tql)의 9개 함수가 저장되어 있어야 한다.

### 4.2 ① 스키마 정의 — define

다음은 이 실습에 필요한 전체 타입 선언이다. §1의 실제 모델과 같은 5/7/10 타입을 사용한다. 같은 DB에서 중복 실행하지 않는다.

```typeql
define
attribute object-id, value string;
attribute fact-id, value string;
attribute source-system, value string;
attribute source-version, value string;
attribute active, value boolean;
attribute valid-from, value datetime;
attribute valid-until, value datetime;
attribute membership-kind, value string;
attribute action, value string;
attribute include-descendants, value boolean;

entity account,
  owns object-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  plays account-link:account @card(0..);

entity workforce-user,
  owns object-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  plays account-link:user @card(0..),
  plays organization-membership:user @card(0..),
  plays read-denial:subject @card(0..),
  plays document-management:manager @card(0..);

entity organization,
  owns object-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1),
  plays organization-membership:organization @card(0..),
  plays organization-hierarchy:parent @card(0..),
  plays organization-hierarchy:child @card(0..),
  plays document-responsibility:organization @card(0..);

entity document,
  owns object-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  plays document-responsibility:document @card(0..),
  plays policy-application:document @card(0..),
  plays read-denial:document @card(0..),
  plays document-management:document @card(0..);

entity policy-version,
  owns object-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns action @card(1),
  owns include-descendants @card(1),
  plays policy-application:policy @card(0..);

relation account-link,
  relates account @card(1),
  relates user @card(1),
  owns fact-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1);

relation organization-membership,
  relates user @card(1),
  relates organization @card(1),
  owns fact-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1),
  owns membership-kind @card(1);

relation organization-hierarchy,
  relates parent @card(1),
  relates child @card(1),
  owns fact-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1);

relation document-responsibility,
  relates organization @card(1),
  relates document @card(1),
  owns fact-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1);

relation policy-application,
  relates policy @card(1),
  relates document @card(1),
  owns fact-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1);

relation read-denial,
  relates subject @card(1),
  relates document @card(1),
  owns fact-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1),
  owns action @card(1);

relation document-management,
  relates manager @card(1),
  relates document @card(1),
  owns fact-id @key,
  owns source-system @card(1),
  owns source-version @card(1),
  owns active @card(1),
  owns valid-from @card(1),
  owns valid-until @card(0..1);
```

`plays`는 Entity가 해당 역할을 할 수 있다는 선언, `relates`는 Relation이 어떤 역할을 갖는다는 선언이다. 둘 다 갖추어야 한다. 순방향 참조로 Relation 선언이 뒤에 있어도 전체 define에 함께 포함된다.

### 4.3 ② 데이터 삽입 — insert

아래는 실제 [fixture-s1.tql](../draft/onto/typedb-validation/fixture-s1.tql)의 S1 insert다. 설명용 주석만 제외했으며 모든 데이터 문장은 원본과 같다. 원천은 `fixture-identity/hr/document/policy/security`, 버전은 `S1`이다. 기본 시작은 `2025-12-31T15:00:00` UTC, 평가 T는 `2026-11-16T00:00:00` UTC다.

```typeql
insert
$a1 isa account, has object-id "A1", has source-system "fixture-identity", has source-version "S1";
$a2 isa account, has object-id "A2", has source-system "fixture-identity", has source-version "S1";
$a3 isa account, has object-id "A3", has source-system "fixture-identity", has source-version "S1";
$a4 isa account, has object-id "A4", has source-system "fixture-identity", has source-version "S1";
$a5 isa account, has object-id "A5", has source-system "fixture-identity", has source-version "S1";
$a6 isa account, has object-id "A6", has source-system "fixture-identity", has source-version "S1";
$u1 isa workforce-user, has object-id "U1", has source-system "fixture-hr", has source-version "S1", has active true;
$u2 isa workforce-user, has object-id "U2", has source-system "fixture-hr", has source-version "S1", has active true;
$u3 isa workforce-user, has object-id "U3", has source-system "fixture-hr", has source-version "S1", has active true;
$u4 isa workforce-user, has object-id "U4", has source-system "fixture-hr", has source-version "S1", has active false;
$u5 isa workforce-user, has object-id "U5", has source-system "fixture-hr", has source-version "S1", has active true;
$u6 isa workforce-user, has object-id "U6", has source-system "fixture-hr", has source-version "S1", has active true;
$o1 isa organization, has object-id "O1", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
$o2 isa organization, has object-id "O2", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
$o3 isa organization, has object-id "O3", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
$o4 isa organization, has object-id "O4", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
$o5 isa organization, has object-id "O5", has source-system "fixture-hr", has source-version "S1", has active false, has valid-from 2025-12-31T15:00:00;
$o6 isa organization, has object-id "O6", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
$d1 isa document, has object-id "D1", has source-system "fixture-document", has source-version "S1";
$d2 isa document, has object-id "D2", has source-system "fixture-document", has source-version "S1";
$d3 isa document, has object-id "D3", has source-system "fixture-document", has source-version "S1";
$d4 isa document, has object-id "D4", has source-system "fixture-document", has source-version "S1";
$d5 isa document, has object-id "D5", has source-system "fixture-document", has source-version "S1";
$d6 isa document, has object-id "D6", has source-system "fixture-document", has source-version "S1";
$pdirect isa policy-version, has object-id "P-DIRECT-v1", has source-system "fixture-policy", has source-version "S1", has action "READ", has include-descendants false;
$pdesc isa policy-version, has object-id "P-DESC-v1", has source-system "fixture-policy", has source-version "S1", has action "READ", has include-descendants true;

(account: $a1, user: $u1) isa account-link, has fact-id "L1", has source-system "fixture-identity", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(account: $a2, user: $u2) isa account-link, has fact-id "L2", has source-system "fixture-identity", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(account: $a3, user: $u3) isa account-link, has fact-id "L3", has source-system "fixture-identity", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(account: $a4, user: $u4) isa account-link, has fact-id "L4", has source-system "fixture-identity", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(account: $a5, user: $u5) isa account-link, has fact-id "L5", has source-system "fixture-identity", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(account: $a6, user: $u6) isa account-link, has fact-id "L6", has source-system "fixture-identity", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(parent: $o1, child: $o2) isa organization-hierarchy, has fact-id "H1", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(parent: $o1, child: $o5) isa organization-hierarchy, has fact-id "H2", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(parent: $o5, child: $o6) isa organization-hierarchy, has fact-id "H3", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(user: $u1, organization: $o2) isa organization-membership, has fact-id "M1", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has membership-kind "representative";
(user: $u2, organization: $o3) isa organization-membership, has fact-id "M2", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has membership-kind "representative";
(user: $u2, organization: $o1) isa organization-membership, has fact-id "M3", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has membership-kind "general";
(user: $u3, organization: $o4) isa organization-membership, has fact-id "M4", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has membership-kind "representative";
(user: $u4, organization: $o2) isa organization-membership, has fact-id "M5", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has membership-kind "representative";
(user: $u5, organization: $o2) isa organization-membership, has fact-id "M6", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has valid-until 2026-11-16T00:00:00, has membership-kind "general";
(user: $u6, organization: $o6) isa organization-membership, has fact-id "M7", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has membership-kind "representative";
(user: $u5, organization: $o4) isa organization-membership, has fact-id "M8", has source-system "fixture-hr", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has membership-kind "representative";

(organization: $o2, document: $d1) isa document-responsibility, has fact-id "R1", has source-system "fixture-document", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(organization: $o1, document: $d2) isa document-responsibility, has fact-id "R2", has source-system "fixture-document", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(organization: $o2, document: $d3) isa document-responsibility, has fact-id "R3", has source-system "fixture-document", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(organization: $o3, document: $d3) isa document-responsibility, has fact-id "R4", has source-system "fixture-document", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(organization: $o2, document: $d5) isa document-responsibility, has fact-id "R5", has source-system "fixture-document", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(organization: $o1, document: $d6) isa document-responsibility, has fact-id "R6", has source-system "fixture-document", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(policy: $pdirect, document: $d1) isa policy-application, has fact-id "AP1", has source-system "fixture-policy", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(policy: $pdesc, document: $d2) isa policy-application, has fact-id "AP2", has source-system "fixture-policy", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(policy: $pdirect, document: $d3) isa policy-application, has fact-id "AP3", has source-system "fixture-policy", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(policy: $pdirect, document: $d4) isa policy-application, has fact-id "AP4", has source-system "fixture-policy", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(policy: $pdirect, document: $d6) isa policy-application, has fact-id "AP6", has source-system "fixture-policy", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
(subject: $u2, document: $d2) isa read-denial, has fact-id "B1", has source-system "fixture-security", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00, has action "READ";
(manager: $u3, document: $d2) isa document-management, has fact-id "G1", has source-system "fixture-security", has source-version "S1", has active true, has valid-from 2025-12-31T15:00:00;
```

아래는 실제 S1 기준선이다. #117에서 이 수량과 ID 전집을 검산했지만, 문서 작성 중 재적재하거나 다시 검산한 결과는 아니다.

| 구분 | 기대 건수 |
| --- | ---: |
| 계정·사용자·조직·문서 | 각각 6 |
| 정책 | 2 |
| 계정 연결 L / 소속 M | 6 / 8 |
| 조직 계층 H | 3 |
| 문서 책임 R / 정책 적용 AP | 6 / 5 |
| READ 금지 B / 문서 관리 G | 각각 1 |

### 4.4 ③ 데이터 조회 — match & fetch

아래는 저장된 사실을 탐색하는 교육용 쿼리다. 조회 A~D만으로 기간·모든 활성 상태·평가 완전성을 결합한 운영 권한 판단을 구현했다고 보지 않는다.

#### 조회 A — “지윤은 어느 조직에 소속되어 있나요?”

```typeql
match
  $u isa workforce-user, has object-id "U1";
  $o isa organization, has object-id $organizationId;
  $m isa organization-membership,
    links (user: $u, organization: $o),
    has fact-id $membershipId,
    has membership-kind $kind,
    has active true;
fetch {
  "organizationId": $organizationId,
  "membershipId": $membershipId,
  "kind": $kind
};
```

문서상 기대: `O2 / M1 / representative`.

#### 조회 B — “개발팀이 직접 책임지는 문서는 무엇인가요?”

```typeql
match
  $o isa organization, has object-id "O2";
  $d isa document, has object-id $documentId;
  $r isa document-responsibility,
    links (organization: $o, document: $d),
    has fact-id $responsibilityId,
    has active true;
fetch {
  "documentId": $documentId,
  "responsibilityId": $responsibilityId
};
```

S1 기준 기대: `D1/R1`, `D3/R3`, `D5/R5`의 세 행. D2를 직접 책임지는 조직은 O1이므로 이 쿼리에 나오지 않는다. D5는 책임은 있지만 정책이 없어 최종 READ 허용은 아니다(V12).

#### 조회 C — “지윤의 하위 팀에서 본부 문서까지 어떤 경로가 있나요?”

```typeql
match
  $u isa workforce-user, has object-id "U1";
  $member isa organization, has object-id $memberId;
  $parent isa organization, has object-id $parentId;
  $d isa document, has object-id "D2";
  $m isa organization-membership,
    links (user: $u, organization: $member), has fact-id $mid, has active true;
  $h isa organization-hierarchy,
    links (parent: $parent, child: $member), has fact-id $hid, has active true;
  $r isa document-responsibility,
    links (organization: $parent, document: $d), has fact-id $rid, has active true;
  $p isa policy-version,
    has object-id $policyId, has action "READ", has include-descendants true;
  $ap isa policy-application,
    links (policy: $p, document: $d), has fact-id $apid, has active true;
fetch {
  "memberOrganization": $memberId,
  "responsibleOrganization": $parentId,
  "membership": $mid,
  "hierarchy": $hid,
  "responsibility": $rid,
  "policy": $policyId,
  "application": $apid
};
```

S1 기준 기대: `O2 소속 / O1 책임 / M1 / H1 / R2 / P-DESC-v1 / AP2`. H1의 저장 방향은 **O1→O2**다. 이 예는 한 단계 계층을 명시적으로 연결했으며 임의 깊이의 재귀 조회는 아니다. 실제 유효 경로 함수는 §3.8과 조회 E를 사용한다. 위 결과만으로 금지 평가를 생략하지 않는다.

#### 조회 D — “도현의 금지와 수빈의 관리 범위는 어떻게 다른가요?”

```typeql
match
  $u isa workforce-user, has object-id "U2";
  $d isa document, has object-id "D2";
  $b isa read-denial,
    links (subject: $u, document: $d),
    has fact-id $denialId, has action "READ", has active true;
fetch {
  "denialId": $denialId
};
```

```typeql
match
  $u isa workforce-user, has object-id "U3";
  $d isa document, has object-id "D2";
  $g isa document-management,
    links (manager: $u, document: $d),
    has fact-id $managementId, has active true;
fetch {
  "managementId": $managementId
};
```

S1 기준 기대: 도현(U2)의 금지 `B1`, 수빈(U3)의 관리 `G1`. 사용자도 다르고 업무 의미도 다르다. 수빈은 D2를 관리하지만 READ 소속 후보는 없어 V14에서 DENY, 관리 요청 MGT01에서는 ALLOW다.

#### 조회 E — 계정·후보의 두 단계 조회와 추가 금지 확인

기본 `test_db`에는 실제 함수9개가 저장되어 있다. **동일한 read 거래**에서 다음을 순서대로 실행한다.

**1단계: A1의 실제 업무 사용자·L 확인**

```typeql
match
  let $id = "A1";
  let $t = 2026-11-16T00:00:00;
  let $u, $l in resolve-account($id, $t);
  $u has object-id $uid;
  $l has fact-id $lid;
fetch {
  "user": $uid,
  "link": $lid
};
```

실제 #117 검증 결과: `{"user":"U1","link":"L1"}`. 다음 U1은 입력 계정에서 추측한 것이 아니라 이 반환값이다. 반환이 0행·복수행이면 2단계로 진행하지 않는다.

**2단계: 반환된 U1의 D2 READ 후보 조회**

```typeql
match
  $u isa workforce-user, has object-id "U1";
  $d isa document, has object-id "D2";
  let $action = "READ";
  $action == "READ";
  let $t = 2026-11-16T00:00:00;
  let $p, $ap, $r, $m, $responsible, $member, $path in read-candidates($u, $d, $t);
  $u has object-id $uid;
  $p has object-id $pid;
  $ap has fact-id $apid;
  $r has fact-id $rid;
  $m has fact-id $mid;
  $responsible has object-id $roid;
  $member has object-id $moid;
fetch {
  "user": $uid,
  "policy": $pid,
  "application": $apid,
  "responsibility": $rid,
  "membership": $mid,
  "responsibleOrganization": $roid,
  "memberOrganization": $moid,
  "path": $path
};
```

#117의 저장된 검증 증거에 대응하는 반환값은 다음과 같다. 이번 문서 작성 중 새로 조회한 결과가 아니다.

```json
{
  "user": "U1",
  "policy": "P-DESC-v1",
  "application": "AP2",
  "responsibility": "R2",
  "membership": "M1",
  "responsibleOrganization": "O1",
  "memberOrganization": "O2",
  "path": "H1"
}
```

**3단계: 같은 거래에서 READ 금지 확인**

```typeql
match
  $u isa workforce-user, has object-id "U1";
  $d isa document, has object-id "D2";
  let $t = 2026-11-16T00:00:00;
  let $b in active-read-denials($u, $d, $t);
  $b has fact-id $bid;
fetch {
  "denial": $bid
};
```

V02의 실제 금지 결과는 빈 배열이다. 완전한 FIXTURE-S1이라는 평가 선언 아래 최종 ALLOW가 된다. 같은 방식으로 A2→U2/L2를 해석해 D2를 조회하면 M3/R2/AP2 후보가 있어도 금지 B1이 반환되어 V06은 DENY다.

근거 JSON의 사용자·L·정책·AP·R·M·H는 서로 다른 거래나 후보 행에서 조합하지 않는다. 경로가 여러 개면 각 경로를 독립된 witness로 유지한다.

### 4.5 #117에서 검증한 24개 판단을 이야기로 읽기

다음은 [실제 run 성공 증거](../draft/onto/typedb-validation/reports/stage3-run-20261117T035725423284Z.json)에 대응한다. 기본 요청 행위는 READ다.

| 사례 | 요청 | 최종 결과 | 업무 해석 |
| --- | --- | --- | --- |
| V01 | A1→D1 | ALLOW | 지윤의 개발팀 직접 소속 |
| V02 | A1→D2 | ALLOW | 지윤의 하위 팀 H1 경로와 하위 포함 정책 |
| V03 | A1→D6 | DENY | D6은 본부 직접 소속만 인정 |
| V04 | A2→D6 | ALLOW | 도현의 일반 소속 M3도 유효 |
| V05 | A2→D3 | ALLOW | 공동 책임 조직 중 운영팀 조건 하나 충족 |
| V06 | A2→D2 | DENY | 허용 후보보다 B1 금지가 우선 |
| V07 | A3→D1 | DENY | 수빈의 연구팀은 개발팀 책임 조건 불충족 |
| V08 | A4→D1 | DENY | U4 비활성 |
| V09 | A5→D1 | DENY | M6은 평가 T에 종료, M8은 무관한 연구팀 소속 |
| V10 | A6→D2 | DENY | O5가 비활성이므로 H2/H3 경로 제외 |
| V11 | A1→D4 | DENY | 책임 조직 없음. 명시적 금지와 구분 |
| V12 | A1→D5 | DENY | 적용 정책 없음 |
| V13 | A1→D1, WRITE | DENY | READ 정책으로 WRITE를 주지 않음 |
| V14 | A3→D2 | DENY | G1 관리 지정으로 READ를 주지 않음 |
| V15 | A1→D1 | INDETERMINATE | 소속 원천 검증 불완전이라는 외부 조건 주입 |
| V16 | A1→D1 | INDETERMINATE | 사용자 연결 모호성이라는 외부 조건 주입 |
| V17 | A2→D2 | ALLOW | 독립 변형에서 B1 해제 결과 상태, 소속 후보는 유지 |
| V18 | A3→D2 | DENY | 독립 변형에서 금지 해제 결과여도 소속이 생기지 않음 |
| V19 | A1→D1 | DENY | 독립 변형에서 M1의 종료=T |
| V20 | A1→D1 | ALLOW | 독립 변형에서 M1의 시작=T |
| V21 | A1→D2 | INDETERMINATE | 경로 상태 불완전이라는 외부 조건 주입 |
| MGT01 | U3의 D2 금지 관리 | ALLOW | G1 범위 |
| MGT02 | U3의 D1 금지 관리 | DENY | 문서 범위 밖 |
| MGT03 | U1의 D1 금지 관리 | DENY | READ 가능과 관리 권한은 별개 |

V15/V16/V21은 실제 DB의 오류를 기대값으로 바꾼 사례가 아니다. 원시 DB 행을 보존하고 평가 조건을 주입한 것이다. INDETERMINATE는 집행 시 허용하지 않는다. V18도 실제 금지 등록·해제 절차를 수행한 검증은 아니다.

### 4.6 현재 검증 환경을 사용하는 방법

| 용도 | 현재 자원·명령 | 주의 |
| --- | --- | --- |
| S1 기본 조회 | `http://localhost:8000`, `test_db` | 이미 schema·함수·픽스처 저장됨. 읽기만 한다 |
| 독립 변형 | `kf_117_v17_r01`~`kf_117_v20_r01` | 기본 DB를 덮어쓰지 않는다 |
| 하네스 자체 검사 | 아래 unittest | 네트워크 없는52개 검사, 실제 판단과 구분 |
| 실제 판단 재확인 | 아래 read-only run | 계정은 보안 프롬프트 입력, 비밀 인자/파일 금지 |
| 신규 생성·재적재 | `prepare-variants` | 현재 준비된 환경에서 다시 실행하지 않는다 |
| 한정 장애 복구 | `recover-variants` | 과거 특정 실패 상태 전용. 현재 재실행하지 않는다 |

```bash
python3 -m unittest discover -s aiworks/draft/onto/typedb-validation -p 'test_validation.py'

python3 aiworks/draft/onto/typedb-validation/validate.py run \
  --preparation aiworks/draft/onto/typedb-validation/reports/stage3-recover-variants-20261117T034117432684Z.json
```

재실행에도 현재 소스·준비 증거 해시와 실제 기준선이 맞아야 한다. 원본을 수정해 검증이 실패하면 기대값 변경·DB 초기화로 우회하지 않는다. `PASS`/`FAIL`과 생성 JSON을 함께 확인한다.

**HTTP8000에 연결되지 않을 때:** 서버 상태와 version 응답부터 확인한다. #117에서는 RocksDB의 `Too many open files`로 서비스가 반복 종료했다. 사용자 승인으로 `~/Library/LaunchAgents/sh.brew.typedb.plist`의 TypeDB 전용 `SoftResourceLimits/HardResourceLimits.NumberOfFiles`를 8192로 조정했다. Homebrew가 plist를 재생성하면 설정이 없어질 수 있다. DB를 삭제하지 말고 [복구 기록](../working/2026_11/task_m100_117_stage3.md#8-homebrew-파일-한도-장애-복구)을 따른다.

### 4.7 실무 적용 체크리스트

- [ ] 연습 DB와 기존 `test_db`/변형 DB를 구분했는가?
- [ ] 스키마의 owns/plays/relates와 필수 Attribute를 모두 맞췄는가?
- [ ] 역할을 생략하지 않고 상위/하위·주체/대상을 올바르게 연결했는가?
- [ ] UTC 평가시점과 `[시작, 종료)`를 일관되게 적용했는가?
- [ ] match의 행 수를 확인하고 insert의 중복·다중 매칭을 방어했는가?
- [ ] 경로 존재·READ 허용·금지 관리 권한을 서로 구분했는가?
- [ ] 결과가 빈 것과 원천/조회 실패를 구분했는가?
- [ ] 판단과 근거를 같은 read 거래에서 확보했는가?
- [ ] 실제 실행하지 않은 기대값을 “테스트 통과”로 표시하지 않았는가?
- [ ] 비밀번호·토큰·민감한 원천 오류 본문을 로그/문서에 남기지 않았는가?

### 참고 문서

- [실제 스키마](../draft/onto/typedb-validation/schema.tql), [기존 S1 가상 데이터](../draft/onto/typedb-validation/fixture-s1.tql), [판단 함수](../draft/onto/typedb-validation/functions.tql).
- [지식 모델 설계](../../docs/specs/knowledge/foundation.md), [가상 모델과 판단 사례](../../docs/specs/knowledge/virtual-model.md).
- [실제24개 판단·최종 검증 보고](../report/2026_11/task_m100_117_report.md).
- [TypeDB 공식 TypeQL 문서](https://typedb.com/docs/typeql-reference/).
- [3.14.2가 사용하는 TypeQL3.14.0 문법](https://github.com/typedb/typeql/blob/3.14.0/rust/parser/typeql.pest), [비교 연산자](https://typedb.com/docs/typeql-reference/statements/comparisons/), [3.x delete](https://typedb.com/docs/typeql-reference/pipelines/delete/).
