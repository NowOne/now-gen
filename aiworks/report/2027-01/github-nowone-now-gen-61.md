# [#61 · 허용 범위별 캐시 초기화·감사·통계 제공하기](https://github.com/NowOne/now-gen/issues/61)

2027-01-02 · [REQ-105](../../../docs/requirements/coverage.md#req-105) · local/task61 작업 트리

로그인한 회사 관리자만 자사 설정, 공통 IP, 분류별 공통 코드 캐시를 초기화하고 최근 처리 이력과 통계를 조회할 수 있다. 인증 키와 전체 삭제는 선택할 수 없다.

## 검증

실제 Caffeine에서 A사 도시 코드만 비우고 B사 도시, A사 통화, 인증 키와 설정이 유지됨을 확인했다. 타사 요청, 비관리자의 초기화와 통계 조회, 키 구분자를 포함한 분류를 거절했다.

검사 대상은 CacheOperationsTest, ShareModelCacheIntegrationTest이다.

## 적용 범위

서버 서비스에서 제공한다. 이력은 서버 로그에 남기며 조회 통계는 인스턴스별 회사당 최근 500건이다.
