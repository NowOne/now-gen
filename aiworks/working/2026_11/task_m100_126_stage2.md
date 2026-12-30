# #126 작업 2단계 완료 — 좌표·입력·Depth·DOM Anchor 검증

- Issue [#126](https://github.com/NowOne/now-msa/issues/126), `m100`, `local/task126`. 제품 설계상 Stage 0 검증용 변경이다.
- `/page/ui25d-test`에 등각 격자, 건물·정적 사물·이동 캐릭터, 중첩 객체, HTML Anchor·모달을 추가했다. Phaser 4의 합성 행렬과 `getWorldPoint`로 화면·바닥 좌표를 각각 계산한다.
- 첫 검증에서 Canvas `style`을 직접 바꾸면 Phaser의 입력 배율이 갱신되지 않았다. `ScaleManager.setZoom()`으로 CSS 크기와 좌표를 함께 갱신한 뒤 같은 시험이 통과했다.

| 검사 | 결과 |
| --- | --- |
| JDK 25 오프라인 `bootJar`, 두 JS의 `node --check` | 종료 코드 0 |
| Chrome 158 Headless, CDP, DPR 1/2 × 카메라 zoom 0.5/1/2 | 6개 조합 모두 통과. Anchor 오차 최대 0 CSS px |
| scroll `(12,8)`, viewport offset `(32,24)`, CSS 너비 640/480px | 지정한 픽셀·타일·객체 선택 결과 확인 |
| Depth 앞뒤 전환과 동률 복귀, 비대화형 전경 통과 | 겹친 픽셀 및 선택 결과가 같이 바뀌고 복귀 |
| HTML Anchor, 모달, 드래그 | 중복 이벤트 0건, 공간 입력 차단 및 드래그 무클릭 |

재현은 `node now-cm/now-cm-webui/src/test/js/ui25d-stage0-smoke.cjs`와 로컬 관리자 서버·Chrome의 loopback CDP, 테스트 로그인 환경 변수를 사용한다. 성공 로그는 `.scratch/ui25d/126/chrome-stage2-retry.txt`, 최초 실패 로그는 `chrome-stage2.txt`다. 실제 모바일 기기·회전·교차 브라우저 검증은 수행하지 않았다.
