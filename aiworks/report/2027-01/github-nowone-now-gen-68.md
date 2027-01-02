# [#68 · 정적 모델에 허용된 사용자 필드 추가하기](https://github.com/NowOne/now-gen/issues/68)

2027-01-02 · [REQ-034](../../../docs/requirements/coverage.md#req-034) · local/task68 작업 트리

사용자·그룹 메타에 회사와 스키마별 허용 목록을 적용했다. 검토된 X_OFFICE는 기존 값을 그대로 읽는 정적 Workplace 모델로 전환할 수 있다.

## 검증

HR 응용 시험 385건이 통과했다. 미등록 키·타사·권한 회수·잘못된 정수와 키 교체를 거절하고 H2에서 소유자와 기존 값 보존을 확인했다.

검사 대상은 DefaultHrUserMetaServiceTest, DefaultHrGroupMetaServiceTest, HrMetaRemovalIntegrationTest이다.

## 적용 범위

서버의 ssx.fields.<회사>.schema와 administrator, user 또는 group 아래 X_ 필드의 type(TEXT, INTEGER, BOOLEAN)을 사용한다. X_OFFICE.reviewed는 검토 후에만 활성화한다. 기존 속성 이력은 이관하지 않는다.
