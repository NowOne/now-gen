# [#60 · 그리드 일괄 동작과 배치를 연결하고 권한 재판정하기](https://github.com/NowOne/now-gen/issues/60)

2027-01-02 · [REQ-121](../../../docs/requirements/coverage.md#req-121) · local/task60 작업 트리

메뉴·자원 그리드에서 선택한 권한을 일괄 등록한다. 서버가 같은 트랜잭션에서 모든 행의 사용 상태와 클라이언트를 다시 확인하고 화면은 최종 연결 목록과 대조한다.

## 검증

재검사 도입 전 비활성 권한 등록 거절 시험이 실패했다. 변경 후 비활성, 다른 클라이언트, 누락, 중복을 거부하고 한 건만 재요청하면 해당 권한만 연결했다. Chrome에서 사용자가 제외한 한 건과 권한이 회수된 한 건을 제외하고 11건을 확인했다.

검사 대상은 DefaultAmResourceServiceTest, ui/runtime/test/pickerSelection.mjs이다.

## 적용 범위

Chrome은 모의 GraphQL을 사용했고 Java 서비스 시험은 저장소와 권한 서비스를 대체했다. 권한 묶음 하나를 원자적으로 저장한다.
