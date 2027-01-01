---
type: Reference
title: "저장·조회·트랜잭션"
description: "데이터 모델과 저장소를 변경할 때 확인할 JPA 매핑, 트랜잭션 및 회사 격리 기준을 정리한다."
tags: [JPA, 데이터, 트랜잭션]
---
# 04 · 저장·조회·트랜잭션

[목차](../guide/contents.md) · [테이블별 필드와 제약](../ref/index.md)

## 변경할 데이터의 실제 모양

`python -X utf8 -B docs/tools/atlas.py now_hr_group_user`처럼 테이블명으로 찾는다. `#`는 @Id, `!`는 nullable=false, 괄호 숫자는 명시된 길이다. 색인은 자바 타입과 선언된 인덱스·조인·유일 제약을 보여 준다. DB 전용 제약, 실제 DDL, 운영 데이터의 null 비율과 기본값은 별도 확인한다.

| 상속 원본 | 자동으로 따라오는 관심사 |
|---|---|
| AbstractInsertEntity | 등록자와 등록 시각 |
| AbstractEditEntity | 등록 및 변경 주체·시각 |
| AbstractEntity | 상태·삭제자·삭제 시각과 편집 정보 |
| AbstractTreeEntity | OID, 부모, 전체 경로, 정렬, 깊이와 상태 |
| AbstractSolidCacheEntity | 식별자·키·그룹·바이트·만료 |

필드 하나를 추가할 때 저장 필드 → 변환 양방향 → 부분 수정 → 외부 입력 허용 여부 → 출력 노출 → 검색·정렬 → 화면 순서로 체크한다. 생성 시 기본값과 수정 시 생략은 분리한다. 새 필수 필드는 기존 행 보정과 구버전 읽기·쓰기를 설계한 뒤 제약을 강화한다. 롤백 시 구버전이 새 데이터 형식을 읽을 수 있는지 확인한다.

## 정밀 소수 저장

[REQ-131](../requirements/coverage.md#req-131)의 [DecimalPolicy](../../platform/data/model/src/main/java/com/nowone/cm/data/decimal/DecimalPolicy.java)는 업무별로 계산·저장·표시 단계의 소수 자릿수와 반올림 방식을 받는다. 원본은 정수나 십진 문자열에서 만든 `BigDecimal`로 유지한다. 나눗셈은 `divide`로 처리하고 다른 연산은 업무상 반올림이 필요한 시점에만 `calculation().apply`를 호출한다.

DB의 `DECIMAL(p,s)`와 일치하도록 전체 자릿수와 저장 소수 자릿수를 지정한다. 쓰기 전에 `forStorage`로 반올림 후 범위를 검사한다. 손실을 허용하지 않는 업무는 `RoundingMode.UNNECESSARY`를 지정한다. `format`은 표시용 문자열만 반환하며 저장에는 원본 계산값을 사용한다.

[정산 예제 시험](../../adapters/persistence/jpa/src/test/java/com/nowone/cm/data/jpa/AmountPrecisionIntegrationTest.java)은 계산 12자리, 저장 8자리, 표시 2자리와 10자리를 비교한다. 이 값은 예제에만 적용한다.

## 조회

1. `SearchParam`의 필터명, 관계 속성 경로, 정렬, 페이지·전체 건수 필요 여부를 고정한다. 같은 값이 있으면 고유 키로 순서를 결정할지 계약을 확인한다.
2. 도메인 저장소 인터페이스에서 어댑터로 이동한다. 표준 조건과 DTO 변환을 먼저 찾고, 고유 질의는 가까운 JPA 저장소의 파라미터 바인딩 방식을 따른다. DB별 쿼리는 서버 `resources/dbquery`의 common, h2, mariadb, mssql, mysql, oracle 파일에서 실제 키를 찾는다. 파일이 있다는 사실만으로 해당 DB의 실행 성공을 보장할 수 없다.
3. 목록과 페이지의 ID·정렬·전체 수를 같은 자료로 대조한다. 비활성·중복·빈 페이지·관계가 없는 행을 넣는다. 한 행과 여러 행에서 SQL 수와 연관 조회 수의 증가도 기록한다. [H5](../review/checks.md)는 특정 자료의 상한이다.

## 변경과 부수효과

트랜잭션 진입 메서드, 잠그는 순서, 유효성 검사, 저장 순서, 이벤트 발행, 리스너 실행 시점, 캐시 반영을 한 줄로 기록한다. 프록시를 거치지 않는 내부 호출과 별도 스레드에는 같은 경계가 적용된다고 단정하지 않는다.

- CMS 저장 실패는 리비전·포인터·버전 번호까지 롤백해야 한다. 성공 후 기존 서비스본이 보존되는지 별도로 본다.
- 소속 변경은 동일 사용자·그룹의 중복을 확인한다. 수정 본인 제외와 다른 행 충돌을 나눈다. `HrGroupUserConcurrencyIntegrationTest`에서 동시 실행 결과를 확인한다.
- `HrGroupUserEventListener`의 커밋 후 이력처럼 저장 후 발생하는 효과는 실패 전 발행과 최종 커밋을 분리해 관찰한다. `RegisteredEventListenerRollbackTest`, `RegisteredEventListenerAsyncTest`가 서버 연결 확인 후보이다.

## 회사 분리

[JpaConfig](../../solutions/admin/src/main/java/com/nowone/web/mvc/spring/config/JpaConfig.java)는 기본 스키마를 연결에서 읽고 식별자 해석기와 연결 공급자를 Hibernate에 등록한다. 생성 시 전달하는 매핑은 빈 맵이다. 회사 캐시가 자동으로 연결됐다고 추정하지 않는다.

`SchemaCurrentTenantIdentifierResolver`에서 요청 바인딩 유무를 확인한다. `SchemaMultiTenantConnectionProvider`는 지정된 스키마로 전환하고 반환할 때 원래 스키마로 복구한 뒤 닫는다. 비어 있거나 NO_SCHEMA인 경로를 별도로 본다. 전환과 복구 실패도 검사한다.

회사·클라이언트·로그인에는 일반 엔티티와 `-entity-schema`가 중복된 클래스명으로 존재한다. 현재 JPA 모듈의 실제 의존성과 public_schema 지정 여부를 확인한다. 두 회사가 같은 OID를 사용하게 하고 한쪽만 수정한 뒤 다른 쪽의 조회·캐시·이력·연결 재사용 결과가 유지되는지 확인한다. 독립 H2 두 개의 검증과 하나의 풀에서 스키마를 전환하는 검증은 서로 다른 위험을 다룬다.
