# now-js 관리자 화면 단순화 결과 · Standard MEDIUM

[계획](../../plans/2026_12/task_local_now-js-simplify.md)의 세 항목을 구현했다. `local/task-now-js-simplify`의 `04c0afb06`부터 `a3074b734`까지 프로덕션 소스 35개 파일에서 244줄 추가, 636줄 삭제. 서버 권한, 저장 형식과 카탈로그 출력은 유지했다.

작업지시자가 `65898ea3e` 결과보고서와 로컬 통합을 승인했다. `local/devel`에 5개 커밋을 순서대로 반영하고 검증 후보와 소스·테스트·스크립트·개발 문서가 동일함을 확인했다. 통합 후 관리자 공통 동작·Express·번들 검사 17건, CMS 어댑터·분류 브라우저 검사 7건과 카탈로그 대조가 통과했다.

## 검증 1회차 · FINAL

독립 검증자 `ses_d521c805fffe8P1IVrYAln6dPt`는 구현에 참여하지 않고 Windows 작업 트리 `D:\nowworks\wt\task-now-js-simplify\now-msa`에서 변경과 실행 원본을 대조했다. 기준 `04c0afb06cd3c86001c7a90c017aa7dc8400c778`, 검증 HEAD `a3074b7341ff6e728d2fcb1d367a1a7ee2532788`, 트리 `6beae8572de3bf8e1ff8f1947fcd3c02a242782a`. 인덱스·작업 파일 차이 없음. 판정 **PASS**.

| 조건 | 변경 및 확인 | 결과 |
|---|---|---|
| AC-01 | `2077f1191` CMS 두 화면에서 보조 그리드와 검토·미리보기 공유, AM 세 화면에서 권한 다중 선택 공유. `admin-shared.test.mjs`와 `a2ui-adapter.test.cjs`로 선택 모드, 행 식별자와 종료 후 클릭 무시 확인 | 통과 |
| AC-02 | `14998d919` 단일 그리드 23개를 12줄에서 1줄로 축약. [작성 규칙](../../../docs/manual/a2ui/page.md)에 따라 빌드와 내보내기에서 전개. 독립 검증자가 56개 화면의 기준 원문과 변경 후 컴파일 결과를 대조해 차이 0건 확인 | 통과 |
| AC-03 | `c347bbe22` 표준 어댑터와 컨트롤러 관리 분리. `bind.js` 272줄에서 199줄로 축소. 중복 시작, 초기화 실패, 역순 해제 및 재방문 확인. `a3074b734` 브라우저 테스트가 실제 관리자 진입점에서 세션을 획득하도록 수정 | 통과 |

## 검사 근거 및 재검증

- `python -B scripts/worktree.py ui`: 일반 282건, 템플릿 3건 통과. 카탈로그 대조·타입 검사·빌드 성공. 변경 전 일반 279건, 템플릿 3건. 추가한 테스트는 공유 모듈 부재 및 단일 그리드 컴파일 거부를 먼저 확인했다.
- `./scripts/test-a2ui.ps1 -Full -Offline`: JS·Chrome 163건, 서버 48건 통과. `a2ui-browser.log`에서 비로그인 제한, 메뉴 왕복과 실제 테스트 서버 56개 화면 오류 0건 확인. 이후 추가한 CMS 검사는 `a2ui-adapter.test.cjs` 6건으로 별도 통과했다.
- `pnpm --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership`: 기본 브라우저 미설치로 Chrome 경로를 지정했다. 세션 검사의 잘못된 모듈 주소를 수정한 뒤 개발 12건, 배포 13건 통과. 개발에서 제외한 배포 전용 1건은 배포에서 통과했다.
- 독립 검증은 일반·템플릿, 카탈로그, CMS 및 세션 검사를 재실행하고 임시 폴더의 `simplify-ui.log`, `simplify-full.log`, `simplify-recheck.log`와 전후 JSONL을 대조했다. `python -B scripts/check-docs.py`는 기존 문서 검사 의존성을 지정해 오류 0건, `git diff --check` 통과.
- 잔여 차단 결함 없음. 단일 그리드 외 사용자 정의 화면은 전체 Express를 유지한다. 통합 후 Graphify 갱신과 신규 함수 5개 반영을 확인했다. 저장소 전체에서 155개 파일의 일부 추출 가능성과 114개 파일의 심볼 미추출 경고가 있었다.
