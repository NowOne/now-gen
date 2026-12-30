# #279 구현계획

공개 검증 경계는 PasswordInterService의 changePassword/initPassword와 DefaultPasswordValidator.check이다. 저장 호출 전 유효성을 검증한다.

| 단계 | 수락 조건 | 검증 |
| --- | --- | --- |
| 1 | 초기화 우회 경로에서도 거부 | 실제 검증기, 저장 호출 없음, RED/GREEN |
| 2 | 플랫폼 최소값, 회사 및 계정 유형별 강화 | 길이·문자 구성·반복 경계와 하위 완화, 대상 계정 기준 |
| 3 | 정상 변경·관리자 자동 초기화 | 생성 결과 저장 전 검증, 기존 소비자 회귀, 비밀번호 원문 비노출 |

도메인 실행기 baseline/stage/final/report, 관련 모듈 test 및 Spotless, Graphify 갱신, 독립 FINAL을 수행한다. 현황은 최종 승인 전 완료로 표시하지 않는다.

초기 기준선: 2026-12-18 now-login/now-inter baseline PASS, evidence `aiworks/quiality/2026-12-18/hyper-waterfall/17-48-05_now-login_now-inter/2026-12-18_17-48-53_baseline/evidence.json`.

확대 기준선: 최초 분기 커밋에서 now-login/now-inter/now-mvc-server baseline PASS, evidence `aiworks/quiality/2026-12-18/hyper-waterfall/17-55-35_now-login_now-inter_now-mvc-server/2026-12-18_17-55-51_baseline/evidence.json`. 관리자 서버 빈 조립 및 H2 실제 저장 검증을 포함한다.
