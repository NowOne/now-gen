# now-am 권한·역할 관리

[하위 프로젝트와 소스 경로](../../docs/now-gen/ref/now-am.md) · [GraphQL 필드와 컨트롤러](../../docs/now-gen/ref/am.md) · [관리자 서버 구성](../../docs/now-gen/architecture.md)

AM의 도메인 모델과 기능별 계약은 [권한·퍼미션 요구사항](../../docs/now-gen/requirements/am.md)에서 확인한다. [Gradle 등록 목록](../../settings.gradle)과 [관리 서버 의존성](../../solutions/admin/build.gradle)이 현재 조립 기준이다.

| 작업 | 모듈 |
|---|---|
| DTO와 서비스·저장소·연동 계약 확인 | [now-am-api](api/build.gradle) |
| 업무 규칙·이벤트·연동 구현 변경 | [now-am-application](application/build.gradle) |
| 엔티티와 질의 변경 | [now-am-persistence-jpa](persistence-jpa/build.gradle) |
| 관리자 GraphQL과 스키마 변경 | [now-am-graphql](graphql/build.gradle) |
| 실행 앱에 기본 구현 연결 | [now-am-starter](starter/build.gradle) |

[앱 조립과 구현 교체](../../docs/now-gen/architecture.md#solution-assembly) · [관리자 화면 변경](../../docs/now-gen/web.md)
