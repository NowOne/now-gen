# [#391](https://github.com/NowOne/now-msa/issues/391) HR 부서 사용자 화면 구조 분리

[통합계획](../../plans/2026_12/task_m6_391.md) · Standard MEDIUM · Batch · 최종 승인 대기

부서 선택·검색과 사용자 표는 [department-users.html](../../../now-ui/now-js/src/department-users.html) 한 곳에서 수정한다. 독립 표본, SPA와 선택 앱이 같은 구조를 사용한다. [배치와 대화상자](../../../now-ui/now-js/src/domains/hr/membership.html)는 소속 편집 가능 여부에 따라 필요한 부분을 복제한다. [SPA 셸](../../../now-ui/now-js/src/spa-shell.html)은 표시 상태에 hidden과 [CSS](../../../now-ui/now-js/src/spa.css)를 쓴다. 라우팅·서버·권한·조회 조건은 바꾸지 않았다.

## 변경 전후 동작

Chrome 159.0.8154.108과 동일한 격리 H2 시드로 [검사](../../../scripts/test/nowjs-hr-baseline.cjs)를 실행했다. 아래는 첫 진입 때의 결과다. 세션 확인과 소속 목록을 따로 집계했다.

| 경로 | 세션 요청 | 소속 목록 요청 | 최초 행 |
|---|---:|---:|---:|
| 기존 관리자 | 0 | 1 | 0 |
| SPA | 7 | 0 | 0 |
| 선택 앱 | 5 | 0 | 0 |

기존 A2UI의 초기 소속 목록 요청은 0회였다. 선택 앱은 반복 진입 시 마지막 직무 joboid02를 복원해 소속을 1회 조회했다. 기존 관리자·SPA·선택 앱 모두 연구소 6행, joboid05 1행, joboid02 0행과 소속 ID가 같았다. 선택 앱에서 사용자 선택·취소, 편집 취소 후 초점 복귀, 직무 변경 저장 1회와 같은 소속 재조회, 선택 해제 후 제어 비활성화를 확인했다.

## 재현 및 범위

- Node 24.24.0, pnpm 10.34.10에서 `python -B scripts/worktree.py ui`, `pnpm --dir now-ui/now-js run build:sample`, `python -B scripts/check-docs.py`를 실행했다. 시험 29파일 176건, 공개 소비자, 타입·린트·형식·앱·SPA·표본 빌드가 통과했다. 패키지 57파일 중 dist/lib/department-users.js만 달라졌다. 공개 타입 선언 변경은 없다.
- [기존 병행 빌드](../../../docs/manual/webui/now-js-migration.md)와 NowJsViteJarTest.packagedSpaUsesRegisteredGet을 사용했다. NOWJS_TEST_SPA 및 NOWJS_RELEASE는 both, NOWJS_BASELINE은 1, NOWJS_M8_AM은 true로 지정했다. 목록 집계에서 기존 GraphQL 별칭을 놓친 검사를 수정한 후 동일한 방식으로 전후를 확인했다.
- 로컬 근거는 전용 worktree의 build/391 아래에 있다. before.log, structure-red.log, ui-final.log, sample.log, control2와 candidate의 hr.json·spa.json, compare.log, docs.log를 참조한다. 관리자·게시·독립 표본은 실제 Chrome으로 검사했고 회사 변경은 모의 세션을 사용했다. workspace와 session 예제는 설치된 playwright-core를 사용하도록 실행 입력에서만 모듈 이름을 바꿨다.
- 고정 HTML 대입은 프로젝트 전체 13→8곳, DOM 생성 호출은 156→133곳이다. 대상 파일의 고정 HTML과 표시 스타일 직접 대입은 0건이다. 남은 고정 화면은 #393에서 다룬다. 로컬 템플릿에는 번들에 포함된 HTML만 전달한다. 서버 응답 장착은 #392 범위다.
- 복구 시 기존 관리자 진입을 유지하고 이 단계 변경을 함께 되돌린다. 승인 전 통합·Graphify 갱신·원격 반영은 하지 않는다. #387은 계속 보류한다.

## 검증 1회차 · FINAL

- 기준 github:NowOne/now-msa#391 · local/task391 · D:/nowworks/wt/task391/now-msa · cd47cfa5b05b22e465ac8acaa28e311b2354d4da
- 검증 HEAD b9c9ab14d5c977440cb31469ef2f417981c14725 · 트리 1e1c64b92671f626a3e7269ccd02f4846aac2022
- 검증자 /root/verify391 · 구현 미참여 · 2026-12-20 20:31:25~20:31:55 KST · Windows · 위 Node와 pnpm 환경
- 분기 시점의 AGENTS.md 및 verify 기준, 구현 커밋의 통합계획과 공식 이슈 원문을 대조했다. 후보와 커밋 트리가 같고 검증 전후 작업 트리 변경은 없었다.

| 조건 | 독립 확인 결과 | 판정 |
|---|---|---|
| AC-01 | compare.py를 재실행해 세 화면에서 최초·반복 6/1/0행과 소속 ID, 초기 목록 조회 1/0/0회 및 선택 앱 반복 1회를 확인했다. | PASS |
| AC-02 | 사용자·소속 대화상자 초점 복귀, 읽기 전용 필드, 저장 1회, 같은 소속 재조회와 선택 해제, 오류 0건을 원본에서 확인했다. | PASS |
| AC-03 | pnpm test 29파일 176건, Chrome 표본 6/1/0행과 초점·해제 재통과. 대상 고정 마크업 및 직접 스타일 대입 0건, 패키지와 공개 타입 대조 완료. | PASS |

- 판정 PASS

제한 계정은 초기 편집 버튼 활성화 0건까지 확인했다. 직접 API 인가는 별도 검증 대상이다. 검증 후 구현·조건이 바뀌면 누적 검증을 다시 수행한다. 작업지시자의 최종 승인과 별도 통합 승인 후 로컬 통합 검증을 진행한다.
