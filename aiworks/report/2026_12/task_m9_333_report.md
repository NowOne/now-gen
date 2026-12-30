# now-js 정리 및 테스트 이전 결과

관리자 화면은 Wunderbaum을 사용한다. jsTree, split.js, split-grid는 관리자 런타임 의존성에서 제거했다. 외부에서 별도로 배포한 화면이 `window.Split`에 의존하는 경우 확인이 필요하다. 저장소 내 사용 화면은 발견되지 않았다.

## 검증 결과

[통합계획](../../plans/2026_12/task_m9_333.md) 기준 `9f570bdd8`부터 `ddcd45956`까지 검토했다. 실행 원본은 작업 트리의 `build/task333`에 두었다.

| 범위 | 관찰 결과 |
|---|---|
| AC-01·05 | 폐기한 SPA 경로와 스크립트를 실행 코드에서 제거했다. 과거 설계 기록에는 폐기 안내와 현재 검사 경로를 표시했다. `python -B scripts/check-docs.py` 오류 0건. |
| AC-02 | `python -B -m unittest discover -s scripts/test -p "test_*.py"` 22건 통과. 관리자 서버 시험 253건 중 실패·오류 0건, 건너뜀 4건. |
| AC-03 | `pnpm --dir now-ui/now-js test` 282건 통과, `test:templates` 3건 통과. `python -B scripts/worktree.py ui --plan`에서 검사·템플릿·빌드 순서를 확인했다. |
| AC-04 | 53개 파일을 `now-ui/now-js/test/js`로 옮겼다. 복합 그리드의 선택자가 빠져 발생한 분류 조회 실패를 시험에서 수정했다. [분류 연결](../../../now-ui/now-js/test/js/a2ui-taxon.test.cjs)은 현재 요청만 연결을 허용한다. 이관 직후 A2UI 163건 통과. |
| 추가 제거 요청 | `pnpm --dir now-ui/now-js run build` 성공. 트리·첨부 브라우저 검사 8건 통과. `:now-mvc-server:now-admin-mvc-server:dependencies --configuration runtimeClasspath`에서 세 라이브러리 모두 미검출. 최종 split-grid 제거 후 `A2uiPageControllerTest` 7건과 WebUI JAR 빌드 성공. |

최종 JS 검사는 `node --test --test-isolation=none --test-force-exit now-ui/now-js/test/js/a2ui*.test.cjs now-ui/now-js/test/js/validator.test.cjs`로 실행했다. 166건 중 165건이 통과했고, 의존성 재최적화 중 `bind.js` 로드가 실패했다. 변경 없이 `a2ui-action.test.cjs`만 다시 실행해 9건 모두 통과했다. 전체 관리자 서버 검사는 split-grid 제거 전에 시작했으며 이후 영향 범위만 재검사했다.

## 독립 검증

첫 검증 중 사용자의 추가 제거 요청으로 대상이 변경되어 판정을 보류했다. 과거 명령의 폐기 여부, 비교용 원본 사용 범위, 모듈 요청 제한 시간을 문서에 명시했다.

재검증 판정: **PASS** (`ddcd45956`). 독립 검증자가 문서 검사, Python 시험, UI 실행 계획을 직접 확인하고 빌드·브라우저 원본 로그와 변경 파일을 대조했다. 첫 실행의 모듈 로드 실패와 최종 의존성 변경 후의 부분 재검사 범위를 함께 확인했다.
