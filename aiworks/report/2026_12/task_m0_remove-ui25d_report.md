# UI25D 잔여 기능 제거 — 내부 작업 / MEDIUM

UI25D 실행 코드·서버 API·템플릿·샘플·Phaser 의존성과 빌드 연결을 제거했다. 공용 A2UI readOnly 계약과 CMS SCENE은 유지한다. 과거 UI25D PRD·설계는 `docs/archive/ui25d/`에 보관했다.

**독립 검증 2회차 PASS, 최종 승인 및 로컬 통합 승인 확인.** Java 줄바꿈 결함을 수정하고 관련 서버·CMS 테스트 31건과 포맷 검사를 통과했다. 전체 서버 E2E와 실행 bootJar 검사는 아래 한계에 별도로 명시한다.

- [승인 범위와 계획](../../plans/2026_12/task_m0_remove-ui25d.md)
- 작업 위치: `D:/nowworks/wt/task-remove-ui25d/now-msa`, `local/task-remove-ui25d`
- 기준 HEAD: `9ffde6b2f10fc9450798c2026d2d9aefa98839d5`
- 최초 승인: 사용자 잔여 제거 요청 및 서버·템플릿·빌드를 포함한 범위 확대 선택.
- 최종 승인·로컬 통합 승인: 2026-12-26 대화에서 작업지시자가 검증 보고 후 “통합”을 요청했다. 승인 범위는 이 결과와 `local/devel` 통합이며 원격 push·Worktree 삭제는 포함하지 않는다.
- 원본 `local/devel`의 사용자 삭제 89건은 승인된 삭제 결과에 포함한다. 통합 실행 결과는 아래에 기록한다.

## 변경과 수락 조건

| 조건 | 반영 내용 | 관찰 결과 |
|---|---|---|
| AC-01 | UI25D 소스·샘플·타입·Vite 등록·Phaser 제거 | UI 단위 273건, 템플릿 3건 및 카탈로그·타입 검사·Vite 빌드 통과 |
| AC-02 | 전용 Java 7개·테스트 4개·장면 7개·서버 매핑·템플릿 제거 | 관련 서버 11건 통과. WebUI JAR·sources JAR에 UI25D 산출물 없음 |
| AC-03 | `ui25d=1`의 전용 readOnly 전환만 제거. REST 예외 계약은 테스트용 API 컨트롤러로 유지 | CMS SCENE 20건 통과. 회사 상세 브라우저 5건과 템플릿 7건 통과, CMS 쿼리 123개 내보내기 성공 |
| AC-04 | 현행 사용법 정리, PRD 2건 보관, 삭제 파일을 가리킨 과거 문서 링크 51개를 기준 커밋에 고정 | 문서 검사 오류 0건 |
| AC-05 | 기존 사용자 삭제를 Worktree에 복제 | 원본 89건이 후보에서도 삭제 상태이고 원본의 추가 변경 없음 |

`syncUi25dSamples`는 삭제했다. 이전 빌드 출력에 파일이 남아 있더라도 `sourceSets.main.resources`, `jar`, `sourcesJar`가 UI25D 전용 경로를 제외한다. 검증자가 Worktree의 `build/`에 이전 자산·템플릿 잔재를 모의한 sentinel을 넣고 JAR에서 제외되는지 확인했다. 일반 A2UI 템플릿과 `nowjs.min.js`는 포함된다.

## 검사 근거

검사 원본은 이 Worktree의 ignored 경로 `build/ui25d-verification/`와 `build/ui25d-fixer/`에 있다.

| 명령 또는 범위 | 종료 코드 | 원본 |
|---|---:|---|
| `python -B scripts/worktree.py ui` | 0 | `build/ui25d-verification/ui.log` |
| `node --test test/page-loader.test.mjs` (`now-ui/now-js`) | 0 | `build/ui25d-verification/page-loader-focused.log` |
| `python -B scripts/check-docs.py` (`PYTHONPATH=D:/nowworks/now-msa/build/docs-tools`) | 0 | `build/ui25d-verification/docs-check.log` |
| 관리자 `compileJava`, `compileTestJava`, `test`의 `A2uiPageControllerTest`·`GlobalErrorAdviceContractTest`, `spotlessCheck` | 1 | `build/ui25d-verification/gradle-admin-test.log` — 테스트 성공, 줄바꿈 포맷 실패 |
| CMS `compileJava`, `compileTestJava`, `test`의 `CmsSceneValidatorTest`, `spotlessCheck` | 1 | `build/ui25d-verification/gradle-cms-test.log` — 테스트 성공, 줄바꿈 포맷 실패 |
| WebUI `jar`, `sourcesJar` 및 sentinel을 넣은 `jar` 재실행 | 0 | `build/ui25d-verification/gradle-webui-jar-{sources,forced,forced2}.log` |
| `node --test scripts/test/nowjs-view.test.cjs` | 0 | `build/ui25d-fixer/view-history-preserved.log` |
| `node --disallow-code-generation-from-strings --test scripts/test/nowjs-templates.test.mjs` | 0 | `build/ui25d-fixer/templates.log` |
| `node scripts/export-cms-queries.cjs` | 0 | `build/ui25d-fixer/after-cms-export.log` |

## 독립 검증과 보완

- 1회차 검증자: `ses_d50631d2bffeT2hIQXym3TBSnr`, 구현 미참여.
- 1회차 판정: **FAIL**. 기능·문서·패키징 검사는 통과했으나 Java 8파일의 LF/CRLF 혼용으로 두 모듈의 Spotless가 실패했다.
- 검증 대상 시작·종료 해시: `e82e6f9e551f688569a92f1b64f74b447a0373a8`, 동일.
- 동일 구현자가 지정 Java 8파일의 줄바꿈만 CRLF로 정규화했다. Git 정규화 blob은 동일하며 기능 변경은 없다.
- 2회차 판정: **PASS**. 동일 독립 검증자가 관리자 11건·CMS 20건 및 두 모듈 컴파일을 실제 재실행했고 모두 실패·오류·건너뜀 0건이다. 정규화 직후 실행한 두 모듈 Spotless 성공 원본을 대조했다.
- 2회차 시작·종료 후보 트리: `fa06bb052d38ccb52f5153e5f3c15ac441f244ec`, 동일. 1회차와의 정규화 트리 차이는 이 결과보고서 추가뿐이었다. 이후 변경은 이 보고서와 PRD STATUS의 결과 기록이다.
- 2회차 원본: `build/ui25d-verification/verification-summary-r2.md`, `gradle-admin-r2-test-rerun.log`, `gradle-cms-r2-test-rerun.log`, `gradle-def01-spotless.log`. 아래 세 명령 모두 종료 코드 0이다.

```powershell
python -B scripts/worktree.py gradle --offline --console=plain :now-mvc-server:now-admin-mvc-server:compileJava --rerun :now-mvc-server:now-admin-mvc-server:compileTestJava --rerun :now-mvc-server:now-admin-mvc-server:test --tests "com.nowone.web.mvc.controller.a2ui.A2uiPageControllerTest" --tests "com.nowone.web.mvc.spring.exception.GlobalErrorAdviceContractTest" --rerun
python -B scripts/worktree.py gradle --offline --console=plain :now-cms:now-cms-cmm:compileJava --rerun :now-cms:now-cms-cmm:compileTestJava --rerun :now-cms:now-cms-cmm:test --tests "com.nowone.cms.cmm.util.CmsSceneValidatorTest" --rerun
python -B scripts/worktree.py gradle --offline --console=plain :now-mvc-server:now-admin-mvc-server:spotlessCheck :now-cms:now-cms-cmm:spotlessCheck
```

## 미실행과 한계

- 전체 서버 56화면 E2E와 `bootJar`는 실행하지 않았다. `NowJsViteJarTest`는 컴파일만 확인했고 실행 JAR 내부를 검사하는 단언은 실행하지 않았다. WebUI JAR·sources JAR의 실제 파일 목록 검사는 별도로 수행했다.
- 브라우저 5건·템플릿 7건·CMS 내보내기는 변경 파일 이후 생성된 구현자 원본 로그를 독립 검증자가 대조해 재사용했다.
- 역사 비교용 fixture 표식, 제거 회귀 테스트, 패키징 제외 경로와 아카이브에는 UI25D 문자열이 의도적으로 남는다.
- Graphify는 아래 로컬 통합 시 한 번 갱신했다.

## 로컬 통합 결과

- 2026-12-26 사용자 “통합” 승인으로 구현 커밋 `ed3ec75b8`을 원본 `D:/nowworks/now-msa`의 `local/devel`에 fast-forward 병합했다. 기존 사용자 삭제 89건도 이 커밋에 포함되어 원본 작업 트리는 깨끗하다.
- 통합 직후 작업 브랜치와 `local/devel`의 tree diff는 없었다. 전체 검증 근거를 재사용하고 원본에서 아래 핵심 검사를 실행했다.
- `node --test now-ui/now-js/test/page-loader.test.mjs scripts/test/nowjs-templates.test.mjs`: 종료 0, 20/20 통과, 실패·건너뜀 0.
- `python -B scripts/check-docs.py`: 종료 0, 문서 오류 0 (`PYTHONPATH=build/docs-tools`).
- `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`: 종료 0, 코드 그래프 갱신 완료. 지원하지 않는 파일 263건, 부분 추출 가능 구문 오류 155건, 기호 미추출 108건의 도구 경고가 있었다. 문서 의미 그래프 재추출과 HTML 생성은 수행하지 않았다.
- 위 실행 원본: `C:/Users/nowon/AppData/Local/Temp/opencode/ui25d-integration-{smoke,docs,graphify}.log`.
- 원격 push 및 작업 브랜치·Worktree 삭제는 하지 않았다.
