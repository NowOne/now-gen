# [#69 · 필드 변경의 영향 분석과 버전별 승인 적용하기](https://github.com/NowOne/now-gen/issues/69)

2027-01-02 · [REQ-035](../../../docs/requirements/coverage.md#req-035) · local/task69 작업 트리

HR 확장 필드의 추가·유형 변경·논리 삭제를 공통 결재함에 연결했다. 기준 버전과 저장 건수를 고정하고 폼·검색·이력 영향을 표시한다. 반영 전에 권한과 값 호환성을 다시 확인한다.

## 검증

HR 시험 386건이 통과했다. H2와 실제 결재 서비스를 이용해 그룹 필드 추가, 미허용 키·호환 불가·오래된 버전 거절, 사용자 필드 반려 후 재신청과 승인, 폐기 후 저장값 보존을 확인했다.

검사 대상은 HrAliasApprovalIntegrationTest, HrMetaRemovalIntegrationTest이다.

## 적용 범위

결재 모듈과 회사별 now_hr_field_change 테이블을 설치한 환경에서 managed로 지정한 필드에 적용한다. 검색·폼 변경은 검토 대상이며 자동 재작성하지 않는다.
