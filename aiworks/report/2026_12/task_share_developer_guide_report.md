# 이력·그룹·캐시 개발 문서 정비

2026-12-14 · `docs/share-developer-guide` · 기준 `local/devel` @ `0410302ed`

- 변경 전후 — [공유 모듈 안내](../../../docs/modules/now-share.md)에 진입점과 회귀 테스트를 연결했다. 이력의 요청 키·대상 버전·롤백, 그룹 변경 이벤트, 캐시 단위·잠금 계약을 구분하고 명세의 관련 설명과 DBML 주석을 교정했다. 삭제된 문서 워크플로 링크는 로컬 검증 명령으로 정리했다.
- 확인 방법과 결과 — `scripts/test_docs_contracts.py` 8건 및 `scripts/check-docs.py` 188페이지·2,824링크·GraphQL 예제 6개 통과. Gradle에서 공유 모듈 123건, 공통 이력 9건, 관리자 이력과 롤백 32건이 모두 통과했다. 관리자 리소스 중복 문제로 `processResources`와 웹 UI `minifyJS`를 제외했다. 운영 DB와 실제 GraphQL 변경 호출은 검증 범위에 포함하지 않았다. 문서만 수정해 Graphify 갱신은 생략했다.
- 승인 상태 — 사용자의 개발 문서 정비 요청으로 진행했으며 `local/devel` 병합 대기 중이다.
