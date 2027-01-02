# [#62 · 공통 코드 배포 시 허용된 운영 변경 보존하기](https://github.com/NowOne/now-gen/issues/62)

2027-01-02 · [REQ-108](../../../docs/requirements/coverage.md#req-108) · local/task62 작업 트리

모듈의 META-INF/nowone/codes.json에서 type, policy, code, name 배열을 읽는다. SYSTEM은 배포만, STANDARD는 운영 표시값 편집, EXTENDABLE은 추가와 추가분 삭제, USER는 일반 편집을 허용한다.

## 검증

H2에서 네 유형을 최초 적용한 뒤 동일 정의를 다시 적용해 변경 0건을 확인했다. 이름을 변경해 재배포하면 시스템 1건만 바뀌고 운영 이름과 추가 코드는 유지됐다. 타사와 무권한 요청은 저장 전에 거절했다.

검사 대상은 ShareCodeConcurrentOrderTest이다.

## 적용 범위

설치한 모듈이 소유하는 신뢰된 정의만 사용한다. 정의에서 빠진 코드는 자동 삭제하지 않는다. 클래스패스 자원 로딩은 JVM 기준이다.

## 2027-01-02 통합 독립 검증

표준 및 확장형 고정 코드의 사용 상태 변경을 추가로 차단했다. 운영 이름은 유지하고 상태 변경은 거절하는 H2 회귀 시험과 공통 업무 178건을 통과했다.
