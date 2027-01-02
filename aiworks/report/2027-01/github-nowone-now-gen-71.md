# [#71 · A2UI 단계형 폼에서 분기·검증·중단 후 재개하기](https://github.com/NowOne/now-gen/issues/71)

2027-01-02 · [REQ-140](../../../docs/requirements/coverage.md#req-140) · local/task71 작업 트리

A2UI의 공통 CRUD 폼에 조건 분기, 단계별 검증, 중단 및 재개를 추가했다. 현재 분기만 복원하고 빠진 단계의 값은 원래대로 보존한다.

## 검증

Chrome 공통코드 시험에서 이전 답 변경 후 재개, 오류 위치와 입력 유지, 저장 결과, 다른 회사·원본 조회 거부 시 복원 차단을 확인했다. 단위 시험 84건과 타입·빌드 검사도 통과했다.

검사 대상은 ui/runtime/test/steps.mjs, ui/runtime/test/conditionalForm.mjs이다.

## 적용 범위

기존 초안과 별개로 한 탭에 한 건을 5분간 보관한다. 사용자·회사·Client·화면·원본 버전이 같은 경우에만 재개하며 비밀값과 첨부 파일은 저장하지 않는다. Chrome 시험의 GraphQL 응답은 대체했다.
