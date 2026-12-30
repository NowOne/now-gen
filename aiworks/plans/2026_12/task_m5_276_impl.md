# #276 계정 수명주기 구현계획

[수행계획](task_m5_276.md) · [수락 조건](../../../docs/prd/now-msa/ACCEPTANCE.md#req-17)

## 1. 로그인 시 HR 상태 검증과 독립 제한

자격 증명을 검증하는 공통 인증 흐름에서 계정에 연결된 HR 상태를 캐시를 거치지 않고 확인한다. 연결된 HR 조회의 누락·오류 및 사용 불가 상태를 거부한다. HR 제한과 기존 계정 잠금의 판정과 해제 경로를 분리한다. HR 상태 전환 통지와 인증 시점의 재검사를 각각 검증한다. 기존 ID·비밀번호와 연결 인증 경로에 같은 정책을 적용한다.

## 2. 퇴직 ID 예외 재사용

현행 전역 유일 제약과 퇴직 사용자 참조를 보존한다. 승인된 예외 경로에서만 퇴직 사용자와 로그인 계정의 이전 ID를 감사 기록에 남긴다. 이전 계정은 기존 OID를 유지하고 새 계정은 신규 OID로 등록한다. 동시 신청과 중간 쓰기 실패는 트랜잭션과 유일 제약으로 검증한다.

## 3. 검증

변경 전 `waterfall.py baseline`, 단계별 수락 조건 RED·GREEN과 `waterfall.py stage`, 최종 `waterfall.py final` 및 독립 `verify`를 실행한다. 범위는 `now-hr,now-login,now-inter,now-mvc-server`다. `scripts/check-hr-minimal-server.py`를 최소·관리자 배포 JAR에 실행하고 로컬 H2로 HTTP 로그인을 확인한다. 운영 소스 변경 뒤 Graphify를 갱신하고 수락 조건별 결과를 PRD 현황에 연결한다.
