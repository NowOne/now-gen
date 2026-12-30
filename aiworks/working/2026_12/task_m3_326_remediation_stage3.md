# #326 개선 3단계 — A2UI 전체 검사와 추적 정합화

V326-05~07의 테스트 입력과 추적 근거를 보정했다. 구현 범위는 공식 검사 및 문서이며 #327 기능 구현은 보류한다.

- RED `python -B project-test e2e a2ui --offline`, 실행 `build/test-evidence/20261218-162410-f710a084/summary.json` FAIL(0 통과·1 실패·1 누락), 실제 `build/remediate326/a2ui-red-browser.log`의 `assert.ok(routes.length >= 61)` 실패. 기존 기본 40/선택 21의 등록 경계를 서버와 같이 적용한다.
- 공식 `allPages`는 서버와 동일하게 기본·선택 XML을 읽고 기존 61개 이상 단언, 경로/뷰 중복 거부, 배포 레지스트리 키와 매핑 뷰 집합 양방향 일치를 검사한다. 기존 화면별 단언 유지. GREEN 동일 명령 `build/test-evidence/20261218-162621-66556042/summary.json` PASS 1/1 실패·건너뜀·누락 0. 실제 `build/remediate326/a2ui-green-browser.log`의 `BROWSER 61 []`, 관리자 AI 확장 요청 0건 및 `a2ui-green-reopened.log`의 비로그인 제한·재시작 복원·권한 회수 시 목록/직접 접근 거부 PASS. 카탈로그 --check PASS.
- [원본 대응표 후속 실측](../../../docs/reference/now-js-migration.md#m3-observed)에 기존 M0 상태를 보존하고 M3 5개 원본의 실제 화면 호출·미관찰을 추가했다. PRD STATUS에 개선과 #327 보류, 이후 승인 조건을 연결했다.
- V326-06 공식 상태 정합화 초안 `build/remediate326/issues/` 생성 및 검증. #321 4/4 및 #322 5/5, #324 3/3의 닫힌 이슈 체크 상향, #323 4/4와 #320의 M0-03 체크 및 공식 종료, #327 보류 근거는 최신 독립 복원 PASS 및 작업지시자 최종 통합·이슈 갱신 승인 후 수행한다. 이 과정은 코드 검증 PASS를 공식 승인으로 대체하지 않는다. 공식 이슈 조회 원문은 `/tmp/remediate326-{320..327}.json`.
- 이번 단계는 시험·문서만 변경하여 제품 Graphify 구조는 Stage 2의 갱신을 유지한다. 전체 누적 FINAL 및 구현 미참여 독립 검사에 진입한다.
- 단계 quality quick/gate/boundaries/architecture 모두 PASS, `aiworks/quiality/2026-12-18/hyper-waterfall/16-08-10_all/2026-12-18_16-29-10_stage/evidence.json`, 후보 트리 5018c9019bbccf3675908ce9c5cf89b27945ce72. 문서 232페이지·7611링크 오류 0, 결과 기록만 추가 후 후보 대조. 누적 변경 33파일.
