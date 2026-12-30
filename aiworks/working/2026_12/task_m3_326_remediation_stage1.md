# #326 개선 1단계 — 테마·이름공간·접근성

독립 평가 V326-01~03의 현재 UI 결함을 수정했다. 승인 범위 내 기존 기능과 선택 배포 구조를 활용했다. Full HIGH, 라우팅 설계·기능·UI/접근성 및 테스트 우선 검증을 적용했다.

- 기준선 `aiworks/quiality/2026-12-18/hyper-waterfall/16-08-10_all/2026-12-18_16-09-39_baseline/evidence.json` PASS, 전체 기존 1115건, 패키지 21건. 이름공간 RED: `common:button.search`가 키 자체 반환하여 단언 실패. 실제 기존 JAR RED `build/remediate326/m3-red.log`, `build/326/run-12160069205275665528/app.log`, 제목 대비 단언 실패. 독립 문서 lang RED `standalone.cjs:87`.
- i18next 25.0.2를 새로 고정하고 공통·오류·HR 한국어/영어 JSON 및 독립 인스턴스를 사용했다. HR에서 업무 리소스를 등록하고 기존 키 호환, 치환, 누락, 독립 인스턴스, 초기 문서 언어를 검증했다. 패키지 8개 검사 및 Vitest 23/23, 독립 JS/TS 소비·내부 경로 차단 PASS.
- 실제 JAR M3 theme 및 언어 개선 GREEN `build/326/run-1608382695101996109/app.json`, root.json. host light/OS dark 제목·초점 대비 1.6464→6.7384, dark 7.6733, Dialog 초점 대비 각각 7.1031/8.8886, ko/en Accessible Name 및 선택·필터·행 유지. 390/1280 스타일 격리와 기존·A2UI 입력/날짜 및 실제 IME도 PASS. 독립 OS light/dark 대비 7.1031/10.7943, document lang en 및 제목 연결 PASS (`build/remediate326/standalone.json`). 기존 서버·base 자산 변경 없음.
- 품질 및 단계 결과는 아래 근거를 대조한다. 다음 V326-04는 현재 공개 캐시의 손실성 입력 검사부터 진행한다.
- 최종 Stage 1 M2AuthorizationTest 및 M3ViewTest 각 1/1 PASS (`build/remediate326/m2-stage1-final.xml`, `m3-stage1-final.xml`), Graphify 53086노드·132655엣지 갱신, 문서 오류 0. quality quick/gate/boundaries/architecture 모두 PASS, `aiworks/quiality/2026-12-18/hyper-waterfall/16-08-10_all/2026-12-18_16-19-47_stage/evidence.json` 후보 트리 71f7307461529ef1fd4a8fac945a81ca0dd31007. 이후 차이는 검사 결과 기록뿐이다.

- 누적 독립 4회차의 V326-02 추가 경계: 기존 고정 i18next의 defaultValue에도 nesting이 실행되어 미등록 원문 `$t(common:button.search)`가 `Search`로 바뀌었다. `build/remediate326/independent-edge-red.log`의 지정 FAIL에서 재현. 등록 여부를 먼저 검사하고 미등록 코드·키는 그대로 반환한다. 보간 원문도 재현 검사에 추가했으며 GREEN, 해당 두 파일 26/26과 전체 프런트 42/42 통과. 동일 범위 보정으로 독립 후보를 다시 고정한다.
- 보정 후 실제 M2/M3 1/1씩 `build/remediate326/{m2,m3}-edge-green.xml`과 독립 OS/IME 검사 PASS. Graphify 53105노드·132676엣지. 새 고정 후보의 stage 및 누적 FINAL은 workflow 증거에 연결한다.
