# now-am 권한·퍼미션 관리 갭 및 리팩토링 분석

## 목적

이 문서는 `now-am` 권한·퍼미션 관리 프로젝트의 현재 구현을 기준으로, 운영 전에 검토해야 할 기능 누락, 로직 오류 가능성, 추가 기능 후보, 리팩토링 후보를 정리한다.

분석 결과는 확인된 소스와 기존 요구사항 문서에 근거한다. 다만 실제 운영 장애로 직접 증명된 항목이 아니므로, 본 문서의 발견 사항은 확정된 운영 사고가 아니라 검토가 필요한 기술 분석 항목으로 취급한다.

소스 변경이 필요한 항목은 저장소 작업 규칙에 따라 작업지시자 승인, 이슈 등록, 브랜치 생성, 할일 문서, 수행 계획서, 구현 계획서 승인 후 진행해야 한다.

## 분석 범위

분석 대상은 `now-am`의 권한 산정, 역할·퍼미션 연결, 퍼미션 대상, 리소스 메뉴 조회, GraphQL 관리 API, 사용자별 역할·퍼미션·메뉴 캐시 흐름이다.

확인한 주요 소스는 다음과 같다.

| 구분 | 경로 또는 식별자 | 확인 내용 |
| --- | --- | --- |
| 요구사항 | `docs/manual/arch/reqs/req_now_am_authority_permission.md` | 권한, 역할, 리소스, GraphQL API, REST 저장소 요구사항 |
| 사용자 모델 캐시 | `DefaultAmModelInterService` | `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 캐시 키와 기본 TTL 300초 |
| 역할 대상 서비스 | `DefaultAmRoleSubjectService` | `startTime`, `endTime` 기본값 처리 |
| 역할 권한 서비스 | `DefaultAmRolePermService` | `startTime`, `endTime` 기본값 처리 |
| 퍼미션 대상 서비스 | `DefaultAmPermSubjectService` | `ATTR` 유형 자기참조 처리, 조건 수 갱신 |
| 역할 대상 JPA 어댑터 | `AmRoleSubjectJPAdapterRepository` | `USER`와 비 `USER` 대상 저장 엔티티 분기 |
| 공통 SQL | `nowone.query.common.xml` | 사용자별 역할, 퍼미션, 리소스, 메뉴 산정 쿼리 |

추가 확인 결과는 다음과 같다.

| 항목 | 결과 |
| --- | --- |
| `now-am` Java 소스의 `@PreAuthorize`, `@Secured`, `@RolesAllowed` 검색 | 발견되지 않음 |
| `now-am`의 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 캐시 키 검색 | `DefaultAmModelInterService`에서만 발견 |
| `now-am`의 테스트 지표 검색 | `src/test` 및 `@Test` 계열 파일 발견되지 않음 |

## 요약

현재 `now-am`은 권한·역할·리소스 관리 기능의 기본 CRUD와 사용자별 권한 산정 SQL을 갖추고 있다. 요구사항 문서 기준으로 관리 API, 역할·권한 매핑, 퍼미션 대상, 퍼미션 해시, 리소스 메뉴 조회 기능도 구현 방향이 확인된다.

핵심 위험은 세 가지다.

| 위험 | 요약 | 영향 |
| --- | --- | --- |
| 관리 API 인가 공백 | GraphQL 컨트롤러에서 메서드 수준 인가 애너테이션이 발견되지 않음 | 권한 관리 API 자체가 별도 보호 장치 없이 노출될 가능성 |
| 사용자 권한 캐시 무효화 공백 | 역할, 권한, 리소스 변경 후 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 캐시를 지우는 경로가 발견되지 않음 | 최대 TTL 기간 동안 변경 전 권한이 유지될 가능성 |
| 기간 기본값 불일치 가능성 | 역할 대상과 역할 권한 등록 시 `endTime`이 `null`이면 그대로 저장될 수 있으나 SQL은 `end_time >= now` 조건을 사용 | 신규 매핑이 즉시 권한 산정에서 제외될 가능성 |

## 심각도별 발견 사항

| 심각도 | 발견 사항 | 근거 | 권장 대응 |
| --- | --- | --- | --- |
| P0 | GraphQL 권한 관리 API의 메서드 수준 인가 애너테이션이 발견되지 않음 | `now-am` Java 소스에서 `@PreAuthorize`, `@Secured`, `@RolesAllowed` 검색 결과 없음 | 관리자 API 보호 정책을 정의하고, GraphQL 컨트롤러 또는 서비스 진입점에 인가 규칙을 적용할지 결정 |
| P0 | 권한 변경 후 사용자 역할·퍼미션·메뉴 캐시 무효화 경로가 발견되지 않음 | `DefaultAmModelInterService`가 사용자별 캐시를 저장하지만 역할, 역할 대상, 역할 권한, 퍼미션 대상, 리소스, 퍼미션 해시 변경 시 삭제 흐름이 확인되지 않음 | 권한 변경 이벤트와 캐시 무효화 정책을 설계하고, 사용자 단위 또는 전체 단위 삭제 범위를 명확히 정의 |
| P1 | 역할 대상과 역할 권한의 `endTime` 기본값 처리 불일치 가능성 | `DefaultAmRoleSubjectService`, `DefaultAmRolePermService`는 `endTime`이 명시적으로 `START_TIME`일 때만 `END_TIME`으로 바꾸며, `null`이면 그대로 둠. SQL은 `end_time >= now_ms` 조건 사용 | 등록 DTO에서 `endTime` 미입력 시 `END_TIME`으로 보정할지 검토 |
| P1 | `subjectType` 확장 시 역할 대상 저장 분기 오류 가능성 | `AmRoleSubjectJPAdapterRepository`는 `USER`만 `AmRoleUserEntity`로, 나머지는 모두 `AmRoleGroupEntity`로 라우팅 | 지원 가능한 `subjectType`을 명시하고, 미지원 유형은 저장 전에 거부하거나 별도 엔티티를 설계 |
| P1 | 리소스 메뉴 공개 처리 정책이 명시적이지 않음 | 리소스 쿼리는 `perm_hash_oid IS NULL`이면 공개 메뉴로 포함하고, 퍼미션 메뉴 쿼리는 공개 메뉴와 허용 리소스를 합침 | 공개 메뉴의 의미와 관리자 설정 기준을 문서화하고, 실수로 공개되는 리소스를 막는 검증 추가 검토 |
| P2 | 퍼미션 대상 `ATTR` 자기참조 규칙이 도메인 규칙으로 흩어져 있음 | `DefaultAmPermSubjectService`가 `subjectType`이 `ATTR`이면 `subjectOid`를 자기 `oid`로 설정 | 도메인 모델 문서와 입력 검증에서 `ATTR`의 의미, 조건 연결 방식, 삭제 영향 범위를 명확히 정리 |
| P2 | 사용자별 권한 산정 SQL의 조건이 서비스 기본값과 강하게 결합됨 | SQL은 `start_time <= now_ms`, `end_time >= now_ms`, `use_yn = 'Y'`를 다수 사용 | 기간, 사용 여부, 삭제 정책을 공통 규칙으로 정리하고 서비스와 SQL의 계약을 맞춤 |
| P3 | `now-am` 테스트 파일이 발견되지 않음 | `now-am` 하위 `src/test` 및 `@Test` 검색 결과 없음 | 핵심 권한 산정, 기본값 보정, 캐시 무효화, GraphQL 인가 정책부터 테스트 추가 계획 수립 |

## 기능 누락/추가 필요 기능

### P0. 관리자 GraphQL API 인가 정책

현재 확인된 범위에서는 `now-am` GraphQL 컨트롤러 메서드에 `@PreAuthorize`, `@Secured`, `@RolesAllowed`가 발견되지 않았다. 권한·퍼미션 관리 API는 권한 체계의 루트 관리 기능이므로, 일반 사용자나 낮은 권한 사용자가 접근할 경우 전체 인가 모델이 훼손될 수 있다.

검토할 기능은 다음과 같다.

| 기능 | 설명 |
| --- | --- |
| 관리자 역할 요구 | 권한, 역할, 리소스, 퍼미션 해시, 대상 조건 관리 API에 관리자 권한 요구 |
| 작업별 권한 분리 | 조회, 등록, 수정, 삭제, 리소스 권한 연결, 사용 여부 변경을 별도 퍼미션으로 분리 |
| GraphQL 필드 보호 | 컨트롤러 메서드 보호 외에 스키마 또는 resolver 수준에서 보호가 필요한지 검토 |
| 감사 로그 연계 | 역할·권한 변경 작업에 작업자, 대상, 변경 전후 값을 남기는 정책 정리 |

### P0. 권한 변경 캐시 무효화

`DefaultAmModelInterService`는 사용자별 역할, 퍼미션, 메뉴를 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 키로 캐시한다. 기본 TTL은 설정값이 없을 때 300초다. 현재 확인된 범위에서는 역할, 역할 대상, 역할 권한, 퍼미션 대상, 리소스, 퍼미션 해시 변경 후 해당 캐시를 삭제하는 경로가 발견되지 않았다.

검토할 기능은 다음과 같다.

| 변경 도메인 | 무효화 대상 후보 |
| --- | --- |
| 역할 변경 | 해당 역할을 가진 사용자들의 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` |
| 역할 대상 변경 | 대상 사용자 또는 그룹 소속 사용자의 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` |
| 역할 권한 변경 | 해당 역할을 가진 사용자들의 `PERM_LIST_`, `MENU_LIST_` |
| 퍼미션 대상 변경 | 해당 퍼미션 영향을 받는 사용자들의 `PERM_LIST_`, `MENU_LIST_` |
| 리소스 변경 | 리소스가 메뉴이면 관련 사용자의 `MENU_LIST_` |
| 퍼미션 해시 변경 | 연결 리소스가 메뉴이면 관련 사용자의 `MENU_LIST_` |

무효화 범위 계산이 복잡하면 초기에는 전체 권한 캐시 삭제 정책도 후보가 될 수 있다. 다만 전체 삭제는 부하를 만들 수 있으므로 운영 규모와 캐시 구현체 특성을 함께 검토해야 한다.

### P1. 권한 기간 기본값 정책

SQL은 역할 대상과 역할 권한에 대해 `start_time <= now_ms`, `end_time >= now_ms`를 사용한다. 반면 등록 서비스는 `startTime`이 `null`이면 `START_TIME`으로 보정하지만, `endTime`은 `null`일 때 보정하지 않는다. `endTime`이 실제 DB에 `null`로 저장되면 SQL 비교에서 제외될 가능성이 높다.

검토할 기능은 다음과 같다.

| 기능 | 설명 |
| --- | --- |
| 등록 기본값 통일 | `endTime` 미입력 시 `END_TIME` 적용 여부 결정 |
| 수정 기본값 통일 | 수정 시 `endTime`을 비우는 행위가 권한 만료인지, 무기한인지 정책화 |
| 입력 검증 | `startTime`, `endTime`, `useYn` 필수 여부와 범위 검증 |
| SQL 보완 | 정책상 `end_time IS NULL`이 무기한이면 SQL에 명시 반영 |

### P1. 역할 대상 유형 확장 정책

`AmRoleSubjectJPAdapterRepository`는 `subjectType`이 `USER`이면 사용자 역할 엔티티로 저장하고, 그 외 값은 모두 그룹 역할 엔티티로 저장한다. 요구사항 문서에는 사용자와 그룹 등이 언급되지만, 실제 분기는 `GROUP`만 명시적으로 검증하지 않는다.

검토할 기능은 다음과 같다.

| 기능 | 설명 |
| --- | --- |
| 허용 값 명세 | `USER`, `GROUP` 외 유형 허용 여부 결정 |
| 저장 전 검증 | 알 수 없는 `subjectType` 입력 시 예외 처리 |
| 확장 설계 | 직책, 부서, 속성 등 역할 대상 확장이 필요하면 별도 저장 모델 검토 |

### P2. 공개 메뉴 정책

리소스 조회 SQL은 `perm_hash_oid IS NULL`인 리소스를 공개 리소스로 포함한다. 메뉴 조회는 공개 메뉴와 퍼미션이 일치하는 메뉴를 함께 반환한다. 이 정책 자체는 합리적일 수 있지만, 관리자 화면에서 `permHashOid`를 비워 저장하는 행위가 공개 메뉴 생성이라는 점이 명확해야 한다.

검토할 기능은 다음과 같다.

| 기능 | 설명 |
| --- | --- |
| 공개 메뉴 표시 | 관리자 화면에서 공개 메뉴 상태를 명확히 표시 |
| 저장 경고 | 메뉴 리소스의 `permHashOid`를 비울 때 공개 처리 안내 |
| 클라이언트 제한 | `clientOid` 조건 적용 여부를 메뉴 조회 정책으로 확정 |

### P2. 권한 산정 테스트와 회귀 검증

`now-am` 테스트 파일이 발견되지 않았다. 권한 산정은 작은 조건 차이로 큰 보안 차이를 만들 수 있으므로, 테스트가 기능 자체만큼 중요하다.

우선 검증할 시나리오는 다음과 같다.

| 시나리오 | 기대 검증 |
| --- | --- |
| 사용자 직접 역할 | 사용자에게 부여된 역할이 퍼미션으로 산정됨 |
| 그룹 역할 | 그룹 소속 사용자가 그룹 역할을 상속받음 |
| 기간 만료 | 기간이 지난 역할 대상과 역할 권한이 제외됨 |
| `endTime` 미입력 | 정책에 맞게 포함 또는 제외됨 |
| 공개 메뉴 | `perm_hash_oid IS NULL` 메뉴가 공개로 반환됨 |
| 퍼미션 메뉴 | 보유 퍼미션에 맞는 메뉴와 공개 메뉴가 함께 반환됨 |
| `ATTR` 퍼미션 대상 | 조건 수와 속성 매칭이 맞을 때만 퍼미션 산정됨 |
| 캐시 무효화 | 권한 변경 후 캐시가 즉시 또는 정책대로 갱신됨 |

## 로직 오류 가능성

### P1. `endTime` 미입력 시 권한 산정 제외 가능성

역할 대상 등록과 역할 권한 등록에서 `endTime`이 `null`이면 그대로 저장될 수 있다. SQL은 `rs.end_time >= nt.now_ms`, `rp.end_time >= nt.now_ms`를 사용한다. 일반 SQL 비교에서 `NULL >= 값`은 참이 아니므로, 신규 등록한 역할 대상이나 역할 권한이 권한 산정에서 빠질 가능성이 있다.

이 항목은 실제 DB 스키마의 기본값, 엔티티 기본값, 저장소 공통 처리 여부까지 확인해야 확정할 수 있다. 현재 소스 범위에서는 가능성 높은 결함 후보로 분류한다.

### P1. 비 `USER` 역할 대상이 모두 그룹으로 저장되는 문제 가능성

역할 대상 JPA 어댑터는 `subjectType`이 `USER`가 아니면 `AmRoleGroupEntity`를 생성한다. 입력값이 `GROUP`으로 제한되어 있다면 문제가 아닐 수 있다. 그러나 API나 UI에서 다른 값이 전달될 수 있다면 잘못된 그룹 역할 데이터가 생성될 수 있다.

확인할 사항은 다음과 같다.

| 확인 항목 | 설명 |
| --- | --- |
| GraphQL 입력 스키마 | `subjectType` 값을 enum이나 제한 문자열로 막는지 확인 |
| UI 입력 목록 | 사용자와 그룹 외 값을 선택할 수 있는지 확인 |
| DB 제약 | 저장 테이블에서 `subject_type` 제약이 있는지 확인 |

### P1. 캐시된 메뉴와 권한의 일시 불일치 가능성

`listMenus`는 내부에서 `listPerms`를 호출하고, 결과 메뉴를 `MENU_LIST_`로 캐시한다. 권한 변경 후 `PERM_LIST_`만 갱신되고 `MENU_LIST_`가 남아 있거나, 반대로 메뉴 리소스 변경 후 `MENU_LIST_`가 남아 있으면 사용자 화면과 실제 권한 산정이 일치하지 않을 수 있다.

따라서 캐시 무효화는 키별 독립 처리가 아니라 권한 파생 관계 기준으로 설계해야 한다. 역할은 퍼미션을 바꾸고, 퍼미션은 메뉴를 바꾸므로 상위 변경은 하위 캐시까지 지워야 한다.

### P2. 공개 메뉴와 권한 메뉴의 중복 가능성

퍼미션 메뉴 쿼리는 공개 메뉴와 퍼미션 메뉴를 `UNION ALL`로 합친다. 공개 메뉴는 `perm_hash_oid IS NULL`, 퍼미션 메뉴는 `perm_hash_oid`가 권한 해시에 연결된 메뉴이므로 정상 데이터에서는 중복 가능성이 낮다. 다만 데이터 보정이나 해시 변경 중간 상태에서 동일 메뉴가 양쪽 경로로 들어갈 수 있는지 확인이 필요하다.

### P2. `ATTR` 퍼미션 대상의 삭제 영향 범위 불명확

`ATTR` 퍼미션 대상은 자기 `oid`를 `subjectOid`로 사용한다. 조건 테이블은 `perm_subject_oid`로 연결된다. 이 구조는 구현상 단순하지만, 삭제나 복제, 마이그레이션 시 자기참조 의미가 깨지지 않도록 주의해야 한다.

## 리팩토링 후보

| 우선순위 | 후보 | 설명 |
| --- | --- | --- |
| P1 | 권한 기간 기본값 공통화 | `DefaultAmRoleSubjectService`와 `DefaultAmRolePermService`의 `startTime`, `endTime` 보정 로직을 공통 정책으로 분리 |
| P1 | 캐시 키와 무효화 서비스 분리 | `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 문자열과 TTL, 삭제 규칙을 전용 컴포넌트로 분리 |
| P1 | `subjectType` enum 또는 상수화 | `USER`, `GROUP`, `ATTR`, `DENY_USER` 등 문자열을 공통 상수나 enum으로 정리 |
| P2 | 권한 산정 SQL 키 문서화 | `query.am.role.with.user.all`, `query.am.role.perm.with.user.all`, `query.am.perm.with.user.all`, `query.am.resource.with.user`, `query.am.menu.public`, `query.am.menu.with.perm.list.public`의 입력·출력 계약 정리 |
| P2 | 메뉴 공개 정책 명시화 | `perm_hash_oid IS NULL`의 의미를 리소스 서비스와 관리자 UI에서 명확히 표현 |
| P2 | GraphQL 인가 규칙 중앙화 | 컨트롤러별 애너테이션 반복을 줄이고 공통 정책 이름을 재사용하는 구조 검토 |
| P3 | 테스트 픽스처 구성 | 사용자, 그룹, 역할, 퍼미션, 리소스, 퍼미션 해시를 묶은 최소 테스트 데이터 구성 |

## 검증 체크리스트

| 구분 | 체크 항목 | 기대 결과 |
| --- | --- | --- |
| API 인가 | 권한 관리 GraphQL Query와 Mutation 호출 시 관리자 권한이 필요한지 확인 | 비권한 사용자는 거부됨 |
| 역할 캐시 | 역할 대상 변경 후 `ROLE_LIST_`가 갱신되는지 확인 | 변경 즉시 또는 정책 시간 내 반영 |
| 퍼미션 캐시 | 역할 권한, 퍼미션 대상 변경 후 `PERM_LIST_`가 갱신되는지 확인 | 이전 권한이 남지 않음 |
| 메뉴 캐시 | 리소스 권한, 퍼미션 해시, 공개 메뉴 변경 후 `MENU_LIST_`가 갱신되는지 확인 | 화면 메뉴가 권한과 일치 |
| 기간 기본값 | 역할 대상 등록 시 `endTime` 미입력 데이터가 SQL 권한 산정에 포함되는지 확인 | 정책대로 포함 또는 제외 |
| 기간 만료 | `endTime`이 현재보다 과거인 역할과 역할 권한이 제외되는지 확인 | 만료 권한 제외 |
| 사용 여부 | 역할, 퍼미션, 리소스의 `useYn = N`이 산정에서 제외되는지 확인 | 비활성 데이터 제외 |
| 역할 대상 유형 | `USER`, `GROUP`, 미지원 값 입력 결과 확인 | 미지원 값은 저장 전 차단 |
| `ATTR` 대상 | `subjectOid` 자기참조와 조건 수 매칭 확인 | 조건 충족 사용자만 권한 부여 |
| 공개 메뉴 | `perm_hash_oid IS NULL` 메뉴 반환 확인 | 공개 정책에 맞게 반환 |
| 테스트 | 핵심 권한 산정 테스트 존재 여부 확인 | 회귀 검증 가능 |

## 우선순위 제안

1. P0 항목인 관리자 GraphQL API 인가 정책과 권한 캐시 무효화 정책을 먼저 이슈화한다.
2. P1 항목인 `endTime` 기본값 처리와 `subjectType` 저장 분기 검증을 같은 작업 묶음으로 분석한다.
3. P1과 P2 사이에서 권한 산정 테스트를 먼저 준비한다. 테스트 없이 인가와 캐시 변경을 수정하면 회귀 위험이 크다.
4. P2 항목인 공개 메뉴 정책과 `ATTR` 자기참조 규칙은 관리자 화면과 운영 정책 문서까지 함께 정리한다.
5. P3 리팩토링은 기능 결함 가능성이 큰 항목을 해결한 뒤 진행한다.

권장 작업 순서는 다음과 같다.

| 순서 | 작업 | 산출물 |
| --- | --- | --- |
| 1 | 관리자 API 인가 정책 확정 | 이슈, 수행 계획서, 구현 계획서 |
| 2 | 캐시 무효화 설계 | 영향 범위 표, 이벤트 또는 서비스 설계 |
| 3 | 기간 기본값 정책 확정 | 서비스 계약, SQL 계약, 테스트 시나리오 |
| 4 | 권한 산정 테스트 추가 계획 | 테스트 데이터와 검증 목록 |
| 5 | 공개 메뉴와 대상 유형 정책 정리 | 운영 문서, UI 검증 항목 |

## 참고 소스

| 소스 | 참고 내용 |
| --- | --- |
| `docs/manual/arch/reqs/req_now_am_authority_permission.md` | `now-am` 권한·퍼미션 관리 요구사항, 도메인 모델, GraphQL API 요구사항 |
| `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java` | 사용자별 역할, 퍼미션, 메뉴 캐시 키와 TTL 기본값 |
| `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRoleSubjectService.java` | 역할 대상 등록 시 `startTime`, `endTime` 보정 로직 |
| `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmRolePermService.java` | 역할 권한 등록 시 `startTime`, `endTime` 보정 로직 |
| `now-am/now-am-service-default/src/main/java/com/nowone/am/service/impl/DefaultAmPermSubjectService.java` | `ATTR` 퍼미션 대상 자기참조와 조건 수 갱신 |
| `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmRoleSubjectJPAdapterRepository.java` | `USER`와 비 `USER` 역할 대상 엔티티 분기 |
| `now-cm/now-cm-webmvc-boot/src/main/resources/dbquery/nowone.query.common.xml` | 사용자별 역할·퍼미션·리소스·메뉴 산정 SQL |

참고 SQL 키는 다음과 같다.

| SQL 키 | 용도 |
| --- | --- |
| `query.am.role.with.user.all` | 전체 사용자별 역할 산정 |
| `query.am.role.perm.with.user.all` | 전체 사용자별 역할 기반 퍼미션 산정 |
| `query.am.perm.with.user.all` | 사용자별 퍼미션 산정 |
| `query.am.resource.with.user` | 단일 사용자 리소스 조회 |
| `query.am.menu.public` | 공개 메뉴 조회 |
| `query.am.menu.with.perm.list.public` | 공개 메뉴와 허용 퍼미션 메뉴 통합 조회 |

현재 파일 점검 중 `query.am.perm.cond.with.user.all`도 확인되었다. 기존 분석 컨텍스트의 `query.am.perm.with.user.all`과 함께 사용자별 퍼미션 산정 키 명칭은 구현 계획 단계에서 다시 대조해야 한다.

## 변경 진행 시 주의사항

이 문서는 분석 문서이며 Java, Kotlin, Groovy, Gradle 소스를 변경하지 않았다. 실제 수정은 저장소 워크플로우에 따라 작업지시자 승인 후 진행해야 한다. 특히 권한 관리 도메인은 보안 영향이 크므로, 이슈와 계획서 없이 바로 소스 수정을 진행하면 안 된다.
