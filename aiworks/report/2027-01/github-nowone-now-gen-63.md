# [#63 · 같은 삭제 작업의 트리만 원위치나 대체 위치에 복원하기](https://github.com/NowOne/now-gen/issues/63)

2027-01-02 · [REQ-113](../../../docs/requirements/coverage.md#req-113) · local/task63 작업 트리

공통 그룹에 삭제 작업 식별자와 직전 상태를 기록한다. 원래 부모를 우선하고 삭제된 부모 대신 이동 권한이 있는 대체 위치를 사용한다. 같은 삭제 작업만 경로와 깊이를 다시 계산한다.

## 검증

H2의 독립 트리에서 별도 삭제한 손자는 제외하고 같은 작업의 부모와 비활성 자식만 복원했다. 원위치와 대체 위치, 회사 불일치, 무인증, 대체 위치 누락과 중복 복원을 대조했다.

검사 대상은 ShareGroupTreeIntegrationTest이다.

## 적용 범위

기존 DB에는 now_share_group.deletion_id VARCHAR(36), prior_status VARCHAR(20) 두 nullable 열이 필요하다. 작업 식별자가 없는 과거 삭제는 추정 복원하지 않는다. 운영 DB에는 적용하지 않았다.
