# #131 작업 4단계 완료 — Stage 1~5 통합 회귀와 최종 정리

[GitHub #131](https://github.com/NowOne/now-msa/issues/131) · `m100` · `local/task131` · [구현계획서 v1](../../plans/2026_11/task_m100_131_impl.md). 승인된 4개 작업 단계를 모두 마치고, 같은 빌드에서 Node·Chrome 회귀와 허용 파일 대조를 수행했다.

| 검증 | 결과 |
| --- | --- |
| Node Stage 1~5 | 46건 통과, 실패 0. 착수 기준선 30건 대비 16건 추가. `stage4-node.log` |
| Chrome Stage 0~5 | 전 단계 종료 0. 단계마다 서버·브라우저를 분리해 세션·DB 상태를 공유하지 않았다. `chrome-stage4c.log` |
| 관리자 `bootJar --offline` (`-x :now-cm:now-cm-webui:minifyJS`) | 종료 0. 추적 파일·번들 변경 없음. `stage4-gradle.log` |
| 허용 파일 대조 | `1a242d066` 대비 변경 15개 파일이 모두 수행계획 §5 목록 안이다. 범위 밖 변경 0건 |
| Graphify | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 실행. HTML 시각화 미생성. `graphify.log` |

## 회귀와 재현성

- Stage 0~5 브라우저 스모크가 모두 통과했다. Stage 5에서는 같은 등록 Plugin(`stage5-banner` 1.0)으로 두 구성이 각각 `fontSize 10 · #405060`과 `fontSize 14 · #203040 · "B · "`를 그렸고, 전환 후 이전 구성 픽셀은 0건이었다.
- 실행기(`run-smoke.ps1`)가 단계마다 관리자 서버와 Chrome 프로필을 새로 만들도록 바꿨다. 서버를 공유한 첫 실행에서 Stage 0·3이 로그인·회사 선택 타이밍 때문에 일시적으로 실패했고, 단계 격리 후에는 재현되지 않았다. 실패 지점(`base/pagejs/corp/admin.corp.company.view.js`)은 이번 변경 파일이 아니며 #128·#129의 기존 스모크와 동일하다.
- 검증은 Windows 로컬 Headless Chrome 158, 1280×720, DPR 1, 인메모리 H2(`test-db`), 엄격한 CSP(`script-src 'self'; object-src 'none'`) 조건이다. Edge·Safari·실기기·운영 환경은 검증 범위 밖이다.
- 로컬 격리 H2의 시드 계정으로 로그인했다. 자격 증명은 문서·로그·대화에 남기지 않았다.

## 남은 위험

- Stage 5 예제는 단일 항목 WORLD Canvas renderer 한 종류로 제한했다. DOM·Anchor·다중 항목 Plugin은 검증하지 않았다.
- CMS 발행·미리보기 경로와 외부 Plugin 설치 경로는 이번 범위 밖이다.
