# #129 작업 4단계 완료 — 회사 정보 모달과 Chrome 통합 검증

[GitHub #129](https://github.com/NowOne/now-msa/issues/129) · `m100` · `local/task129` · 2026-11-30. 작업지시자가 [Edge 제외 v2](../../plans/2026_11/task_m100_129_impl_v2.md)와 [CSP 호환 변경 v3](../../plans/2026_11/task_m100_129_impl_v3.md)를 승인했다.

- 기존 회사 정보 화면의 Handlebars 런타임 컴파일이 엄격한 CSP에서 차단됐다. UI25D의 등록된 모달에서는 `?ui25d=1`로 기존 해석 번들을 로드하고 기존 `CmView`를 조회 전용으로 초기화했다. 일반 관리자 페이지, 서버 인가 및 공통 CSP 설정을 유지했다.
- 실제 모달에서 `nowone`과 `나우원`을 표시하고 편집 버튼을 노출하지 않으며 해석 번들을 HTTP 200으로 로드함을 확인했다. 익명 요청은 로그인으로 리다이렉트됐고, 일반 관리자 응답에는 이 번들이 포함되지 않았다.

| 검증 | 결과 |
| --- | --- |
| `node --test now-cm/now-cm-webui/src/test/js/ui25d-stage{1,2,3}.test.cjs` | 종료 0, 26건, 실패 0(착수 기준선 19건). |
| JDK 25 오프라인 관리자 `bootJar` 및 `Ui25dApiControllerTest --rerun`, `minifyJS` 제외 | 종료 0, JUnit 10건, 실패 0(착수 기준선 7건). |
| 인증 Chrome Headless 158, Phaser 4.2.1, 로컬 인메모리 H2, `script-src 'self'; object-src 'none'` | 같은 빌드에서 Stage 0~3 스모크 모두 종료 0. Stage 0 좌표·DPR·수명주기, Stage 1 Scene·배포, Stage 2 이동·깊이·피킹, Stage 3 조회·회사 정보·모달·포커스·전환 통과. Stage 3의 미처리 예외 및 보안 오류 0건. |
| `git diff --check`, 허용 경로 확인, `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` | 통과. Graphify 기존 추출 경고, HTML 미생성. |
| Edge, Safari, 실제 모바일, 운영 환경 | Edge는 승인된 검증 제외. 나머지는 미실행. |

적용 Skill: `diagnosing-bugs`, `browser`, `graphify`, `git`. 로그: `.scratch/ui25d/129/stage4-v3-*.log`. 롤백 단위는 이 단계의 커밋이다.
