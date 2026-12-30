# #136 Stage 4 — 실제 두 세션 통합 검증

`m100` · `local/task136` · 구현계획서 v1 §4 · Stage 1~4 사전 일괄 승인.

- `ui25d-stage10-smoke.cjs`는 독립된 두 Chrome 세션과 루프백 테스트 서버를 사용한다. 상태 공유, 동시 편집 한 건만 반영, Quest 진행·완료 재전송, 같은 ID에 다른 내용 거부, 재연결·이탈을 검증했다.
- 실환경에서 전역 예외 처리기가 서비스의 `409`를 변환하는 문제를 확인했다. 승인 후 신규 협업 컨트롤러에서만 응답 상태를 보존하고 거부 시 본문을 반환하지 않도록 수정했다. 기존 전역 처리·보안 설정은 그대로다.
- 최종 실행 `node now-cm/now-cm-webui/src/test/js/ui25d-stage10-smoke.cjs --run`: 종료 0, 60.008초·60회 관측·238건 요청·오류와 취소 각 0건, p50 8.1ms·p95 14ms. 이탈 후 관측 참가자·타이머·요청 모두 0건. 로그 `stage4-live5.log`.
- 이전 실행은 첫 브라우저 세션의 외부 요청 시도 0건, CDP 요청 처리 오류 6건으로 실패했다. 승인 후 민감정보 없는 진단을 추가했고, 동일 차단 규칙과 합격 기준을 유지한 최종 실행에서 재현되지 않았다. 원인은 미확정이다.

| 검증 | 증거 |
| --- | --- |
| 관리자 대상 Gradle + `bootJar` | JDK 25, `.\gradlew.bat '-Dorg.gradle.jvmargs=-Dfile.encoding=MS949 -Xmx2g' :now-mvc-server:now-admin-mvc-server:test --tests '*Ui25dMultiplayer*' :now-mvc-server:now-admin-mvc-server:bootJar -x :now-cm:now-cm-webui:minifyJS --offline` 종료 0, JUnit XML 21건 통과. `stage4-http-recheck.log` |
| Node UI25D 단위 회귀 | `node --test` + `ui25d-stage*.test.cjs` 전체, 종료 0, 102건 통과. `stage4-node-regression.log` |
| 스모크 도구 검사 | `node --check` 종료 0, `--self-test` 종료 0, 3건 통과 |
| Graphify | `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .` 종료 0, 43,964개 노드·68,814개 엣지, HTML 미생성. `stage4-graphify.log` |

로그 경로: Worktree의 `.scratch/ui25d/136/`. 관리자 모듈 전체 테스트, 운영 부하·다중 노드·실제 스키마 전환, 소스 생성 및 `dist` 재생성은 미실행이다.
