# #279 3단계 — 계정 정책을 만족하는 자동 초기화와 실제 저장 검증

- m5, local/task279, Full/HIGH. 최초 승인 범위의 관리자 자동 초기화와 사용자 변경, Java 규칙/TDD 적용.
- RED: randomInitializationGeneratesPasswordThatSatisfiesTargetPolicy 한 건 실패(기존 20자 영숫자 생성기가 특수 문자 및 강화 길이를 충족하지 못함).
- GREEN: 무작위 생성기는 적용 정책의 길이·문자 조건을 만족하도록 생성하고 검증 통과 후에만 발급한다. 기존 fixed 생성 결과도 저장 전에 검증한다. 대상 정책 충돌은 저장 전에 거부한다.
- 생성기 빈 조립과 관리자 GraphQL 경로의 영향 때문에 최초 기준 커밋에서 확대 기준선(now-inter,now-login,now-mvc-server) 110건 PASS를 다시 확보했다.
- H2 실제 저장 통합 시험: 회사 A의 완화 설정과 플랫폼 10자 경계, 회사 B의 12자 회사 요구와 14자 HR 연결 요구, 초기화·사용자 변경, 저장 실패 시 이전 비밀번호 유지, 자동 생성 초기화 및 재조회 통과.
- 지정 단위 테스트 12건 통과. 전체 common-impl 38건 통과, 관리자 서버 230건 중 226건 통과/실패 0/조건부 건너뜀 4건(CompanyBrowserTest, A2uiBrowserTest, NowBrowserTest, NowJsViteJarTest 기존 환경 변수 조건). Spotless 대상 4개 모듈 PASS.
- 문서 검사: 격리 Python 가상환경에서 `python -B scripts/check-docs.py` (232페이지, 링크 7616건, 오류 0).
- Graphify 증분 갱신 완료(52,403 노드, 132,916 엣지), 그래프는 로컬 출력이다.
- 상태: 자체 단계 검사 PASS. 확대 도메인 quick/gate/boundaries 모두 PASS. 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-55-35_now-login_now-inter_now-mvc-server/2026-12-18_18-05-38_stage/evidence.json`.

## 독립 검증 결함 수정

1회차 독립 검증에서 자동 생성기의 높은 특수문자 수와 반복 제한이 양립해도 무작위 셔플이 유효 배열을 거의 찾지 못하는 DEF-01을 확인했다. 같은 문자 20개와 30자 길이, 최대 연속 2회 조건의 실패 시험을 실행했다(RED 1건 실패, CmException).

변경 후에는 다음 문자마다 남은 문자 개수와 연속 구간의 배치 가능성을 확인하고 가능한 문자 중 무작위로 선택한다. 기존 Validator로 최종 후보를 재검증하고 실패 후보는 소거한다.

- GREEN: 비밀번호 정책 13건 PASS. common-impl 전체 및 실제 H2 정책 통합 시험, Spotless 통과.
- 독립 검증 1회차 판정은 [검증 보고서](task_m5_279_verify.md)에 보존한다.
- 수정 후보의 확대 도메인 stage 및 누적 FINAL을 다시 실행한다.

- 재검증: 확대 stage quick/gate/boundaries PASS. 근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-55-35_now-login_now-inter_now-mvc-server/2026-12-18_18-13-21_stage/evidence.json`. common-impl 39건 통과, 실제 H2 정책 1건 통과, 문서 검사 오류 0, Graphify 증분 갱신 52,422노드.

## 독립 검증 2회차 추가 결함 수정

DEF-02 RED는 회사 특수문자 5개와 HR 연결 계정 18개, 최대 길이 20, 두 문자 집합의 교집합 1개인 양립 가능한 정책에서 생성기가 실패하는 사례다. 같은 시험을 변경 전 실행해 CmException 1건 실패를 확인했다.

`PasswordCharacterPool`은 각 문자가 만족하는 요구 집합별로 문자를 묶고, 반복 제한으로부터 그룹별 사용 상한을 계산한다. 남은 요구량이 있는 제약을 만족하는 그룹을 모두 탐색하되 남은 위치와 가용량으로 충족 불가능한 상태를 제외한다. 교집합 문자도 동시에 여러 조건을 만족한다. 선택된 구성은 안전한 난수로 실제 문자를 선택하며 반복 제한 배치와 기존 Validator의 최종 판정을 거친다.

- GREEN: 교집합이 있는 유효 정책과 교집합이 없어 최대 길이 내 양립할 수 없는 정책을 포함한 15개 정책 테스트 PASS.
- common-impl 전체 41건 통과, H2 정책 통합 1건 통과, Spotless PASS. 독립 2회차 이력은 [검증 보고서](task_m5_279_verify.md)에 보존한다.

- 재검증: 확대 stage quick/gate/boundaries PASS(근거 `aiworks/quiality/2026-12-18/hyper-waterfall/17-55-35_now-login_now-inter_now-mvc-server/2026-12-18_18-20-10_stage/evidence.json`), 문서 검사 오류 0, Graphify 52,436노드 갱신.
