# 공통 JPA 대용량 필드와 생성기의 DB 이식성 개선

[GitHub #22](https://github.com/NowOne/now-gen/issues/22) · REQ-040.15 · 2027-01-01 · local/devel 7e5c132 기반 작업 트리

**공통 매핑 수정과 PostgreSQL 캐시 오류 재현 시험을 완료했다. 6개 DB 전체 호환 판정은 보류한다.**

두 캐시가 상속하는 AbstractSolidCacheEntity에서 식별자는 BINARY와 길이 16, 값은 LONG32VARBINARY로 지정했다. 키 길이 512는 유지했다. 콘텐츠·파일·이력 문자열 8개와 캐시 값에 최대 길이를 명시해 MySQL과 MariaDB에서 TINYTEXT와 TINYBLOB이 생성되던 문제를 수정했다. DBML 기반 JPA 생성기는 고정 바이너리, 가변 바이너리, 대용량 문자열과 바이너리를 구별한다. 기존 DB 구조나 데이터를 변경하지 않았다.

## 검증 결과

Hibernate 7.4.1.Final에서 ShareLargeValueDialectTest로 확인한 생성 DDL이다. 실DB 시험 범위는 마지막 열에 구분했다.

| DB와 JDBC 드라이버 | 방언 | ID | 캐시 값 | 변경 이력 | 실제 실행 |
|---|---|---|---|---|---|
| H2 2.4.240 내장 드라이버 | H2Dialect | binary(16) | blob | clob | 공통 매핑 65,537바이트 저장·재조회 및 모듈 시험 |
| PostgreSQL 17.12 / pgJDBC 42.7.14 | PostgreSQLDialect | bytea | bytea | text | 기존 스키마 두 캐시에서 6건 통과 |
| MySQL 미연결 | MySQLDialect | binary(16) | longblob | longtext | 미실행 |
| MariaDB 미연결 | MariaDBDialect | binary(16) | longblob | longtext | 미실행 |
| Oracle 미연결 | OracleDialect | raw(16) | blob | clob | 미실행 |
| SQL Server 미연결 | SQLServerDialect | binary(16) | varbinary(max) | varchar(max) | 미실행 |

[기존 PostgreSQL 스키마](../../../database/postgres/schema.sql)의 두 캐시 테이블을 임시 DB에 만들었다. 직접 SQL로 작성한 바이트 배열을 키 해시와 키로 조회하면 수정 전 PgResultSet.getBlob에서 SQLState 22003이 발생했다. 수정 후 16바이트 ID와 512바이트 키로 각 테이블에서 빈 값·65,537바이트·1MiB를 조회해 원본과 비교하고 JPA 갱신·재조회·삭제까지 통과했다. 해당 실행에서 22003은 0건이었다. 로컬 실행 로그는 build/now22/before.log와 cp.log에 있다.

Gradle 공통 JPA 132건, 참조 JPA 55건, 콘텐츠 JPA 36건, DbmlGenerationTest 22건으로 총 245건 통과했다. 파일 JPA는 컴파일했고 자체 시험은 없었다. 변경 모듈 5개의 Spotless 검사를 통과했다.

## 남은 검증

사용자 요청으로 이슈를 종료한다. 6개 DB의 기존 데이터·다국어 장문·NULL·경계값 전체 조합은 확인하지 못했다. [#14](github-nowone-now-gen-14.md)의 전체 부하 시나리오, 캐시 적중·미적중·갱신과 회사 격리는 이번 재현 시험에 포함하지 않았다. [#21](https://github.com/NowOne/now-gen/issues/21)에서 초기화·예열·동시 조회·재조회 구간을 재확인하고 [#25](https://github.com/NowOne/now-gen/issues/25) 판정에 미검증 범위를 반영해야 한다.
