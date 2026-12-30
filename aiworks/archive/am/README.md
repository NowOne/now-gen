# AM 권한 정책 검토 기록

01~11은 이 자료에서만 쓰는 주제 번호다. 구현이나 완료 여부는 [권한 모듈](../../../docs/modules/now-am.md)과 [기능 판정표](../../../docs/prd/now-msa/STATUS.md#features)를 확인한다.

[권한·퍼미션 요구사항](../../../docs/specs/now-am/permission-requirements.md)을 세부 주제별로 검토할 때 사용한다. 공개 메뉴를 운영할 때 적용할 기준은 [공개 메뉴 운영 정책](../../../docs/reference/now-am/public-menu.md)에서 확인한다.

| 주제 | 관련 문서 |
| --- | --- |
| 요청·작업 단위 인가 | [01 관리자 서버 HTTP 요청](am_issue_01.md) · [02 GraphQL 작업](am_issue_02.md) |
| 캐시 무효화 | [03 권한 변경 시 기본 처리](am_issue_03.md) · [08 역할·그룹·사용자](am_issue_08.md) · [09 리소스·permHash·메뉴](am_issue_09.md) |
| 권한 데이터 계약 | [04 권한 기간 및 SQL](am_issue_04.md) · [05 역할 대상 subjectType](am_issue_05.md) · [06 ATTR 자기참조·삭제](am_issue_06.md) |
| 공개 메뉴 | [07 공개 메뉴 정책 및 SQL 계약](am_issue_07.md) |
| 회귀 테스트 | [10 권한 산정](am_issue_10.md) · [11 보안·캐시](am_issue_11.md) |
