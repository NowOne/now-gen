---
mode: INTERACTIVE
---

# now-js 화면별 JS 자동 번들 적용 결과

배포 환경에서 부서 화면을 열면 `a2ui-page-hr-dept-<hash>.js` 한 개에 화면 정의, 컴파일된 Express 배치와 전용 동작이 들어온다. 개발자는 [화면 클래스](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept.a2ui.js), [Express 배치](../../../now-ui/now-js/src/a2ui/pages/hr/hr-dept.a2ui.expr), [업무 어댑터](../../../now-ui/now-js/src/a2ui/adapters/hr-dept.js)를 따로 편집한다. 공통 렌더러, 공유 어댑터, CSS, API는 별도로 로드한다. Vite 개발 서버는 원본 모듈 로딩을 유지한다.

[승인 계획](PLAN.md) · [화면 작성법](../../../docs/manual/a2ui/page.md) · [검사 안내](../../../docs/manual/a2ui/testing.md) · [빌드 테스트](../../../now-ui/now-js/test/page-bundle.test.mjs) · [브라우저 테스트](../../../scripts/test/nowjs-page-bundle.test.cjs) · [서버 시나리오](../../../now-cm/now-cm-webui/src/test/js/a2ui-e2e.cjs)

## 개발과 배포의 차이

```text
화면 등록부 → Node에서 원문과 업무 연결 검사 → Vite 가상 진입점 생성 → 화면별 JS 출력
메뉴 진입 → 등록된 뷰로 동적 import → 새 페이지·위젯 생성 → 어댑터 연결 후 조회
```

[빌드 입력](../../../now-ui/now-js/tools/bundle/page-inputs.mjs)은 [등록부](../../../now-ui/now-js/src/a2ui/pages.js)와 각 클래스의 어댑터 선택을 읽는다. [Vite 플러그인](../../../now-ui/now-js/tools/bundle/page-bundles.mjs)이 화면 안의 참조를 정적으로 연결하고 [출력 검사](../../../now-ui/now-js/tools/bundle/verify-pages.mjs)가 모듈 소속과 선로딩을 검사한다. 기존 `page-events`와 섞이지 않도록 계획 예시의 `page-` 접두어를 `a2ui-page-`로 구체화했다. 페이지별 진입 파일을 수동으로 관리할 필요가 없다.

| 관리자 유형 | 화면 수 | 변경 전 전용 JS 합계 | 변경 후 | 공유 방식 |
|---|---:|---:|---:|---|
| 전용 어댑터 | 25 | 75 | 25 | 해당 화면에만 포함 |
| 내장 standard | 21 | 42 | 21 | 공통 바인딩 사용 |
| 공유 어댑터 | 10 | 20 | 10 | explore, group-tree, membership을 각각 공유 |
| 전체 | 56 | 137 | 56 | 일반·WebJar 빌드 각각 81개 감소 |

기존 역할 구분과 업무 연결을 보존했다. 고정 이름이 필요한 기존 로더와 체크리스트 부트스트랩을 유지했다. 독립 체크리스트와 Ajax 조각은 [동일한 화면 모듈](../../../now-ui/now-js/src/a2ui/pagejs/checklist-page.js)을 읽는다. Studio가 저장한 문서는 실행 시 적용하고 공개 번들에 넣지 않는다. API, DB, 권한, 의존성, GraphQL 작업과 카탈로그는 변경하지 않았다.

## 수락 조건별 관찰 결과

| 조건 | 입력과 확인 결과 |
|---|---|
| AC-01 자동 등록 | [빌드용 로더](../../../now-ui/now-js/tools/catalog/page.mjs)에서 오류 발생 시 클래스와 원문 경로를 함께 표시한다. 임시 원본과 등록을 추가·제거해 56 → 57 → 56개로 돌아왔다. 짝 누락·중복·미등록, 누락 어댑터, 잘못된 위젯·모델·액션을 거부했다. 개발 서버에서 어댑터를 교체하고 같은 가상 모듈 주소로 새 연결을 확인했다. |
| AC-02 출력 | 두 빌드에서 각 클래스와 컴파일한 배치를 같은 동적 진입점으로 대조했다. 전용 어댑터 분리, 타 화면 정적 참조 및 중복 소유를 주입한 검사가 실패를 검출했다. 배포 미리보기와 실제 서버에서 미방문 화면 요청도 검사했다. |
| AC-03 계약 | 전환 전후 56개 구성과 한국어·영어 메시지 112건, 어댑터와 주 조회가 일치했다. 카탈로그 검사와 서버의 위젯·작업 대조를 통과했다. 56개 각각 `--page`, `--format context`, `--format layout` 출력 총 168개가 기준 버전과 동일했다. |
| AC-04 경계 | 기존 화면 59개와 빈 화면, 고정 복구본, UI25D 10개를 대조했다. 기존 부서 화면 404 복구, 체크리스트 양방향 연결·재진입, 캔버스 해제, 로그인·비밀번호 변경 등 4개 템플릿의 제목 정상 표시와 404 시 문구·양식 유지를 확인했다. 일반 관리자 화면에서 AI 확장 요청은 0건이다. |
| AC-05 요청 | 실제 서버 두 회차에서 각각 56개 화면별로 일치하는 전용 JS URL 한 개를 확인했다. 미리보기에서 재진입 시 새 인스턴스와 조회 횟수를 대조했다. 이동 후 늦게 도착한 모듈, 404와 재시도, 뒤로 가기, 이벤트와 모달 해제를 검증했다. 이전 버전의 공통 코드 화면 JS를 404로 응답시킨 뒤 오류 표시와 새로고침 후 신버전 조회 복구도 확인했다. |
| AC-06 일관성 | 잠금 파일을 사용한 설치와 반복 빌드에서 해시를 대조했다. 부서 클래스·배치·어댑터를 한 개씩 변경하면 부서 화면만, membership 변경 시 부서·그룹·가상 그룹 사용자 세 화면만 갱신됐다. Gradle 재실행은 UP-TO-DATE였다. 일반·최소 JAR의 WebJar 289개 파일을 빌드 결과와 해시로 대조했다. |
| AC-07 회귀 | 일반 서버 56개 조회·재조회·오류 복구, 최소 서버 40개와 선택 16개 미노출을 확인했다. Studio 수동 편집·모의 응답·저장·게시·동시 변경 거부·이전 버전 복원·재시작·권한 회수를 두 회차 검증했다. |

임시 H2에서 공통 코드(내장), 부서 사용자(공유), 서버 키(전용)의 입력 또는 삭제 취소와 쓰기를 확인했다. 세 등록 요청에 한 번씩 GraphQL 실패를 주입해 입력값 유지와 재시도 성공을 확인했다. 사용 중인 서버 키 폐기 거부와 원래 키로 복귀한 뒤의 폐기도 검증했다. 파일은 업로드 실패 후 재시도하고 사본의 독립 ID와 다운로드 내용을 확인했다. 개별 업무 연결 변경은 없어 쓰기는 계획에 따른 유형별 대표 사례로 검사했다.

## 화면 진입 측정

동일 PC의 로컬 최소 JAR과 테스트 데이터로 버전별 세 회차를 측정했다. 앞 두 회차는 기준 버전을 먼저 측정했고 마지막은 전체 도메인 검사 종료 후 변경 버전부터 실행했다. 로그인 후 Chrome 캐시를 비활성화하고 회차마다 각 화면의 첫 실행을 제외한 세 번씩, 버전별 총 아홉 번의 중앙값을 기록했다. 시간은 문서 탐색 시작부터 첫 `data-query-revision` 변경까지다. 해당 시점까지 응답이 끝난 JS의 `transferSize`를 더했다. 공통 열은 화면 전용 이외에 내려받은 JS를 모두 포함한다. 각 셀은 변경 전 → 변경 후 순서다.

| 화면 | 전용 요청 수 | 전용 바이트 | 공통 요청 수 | 공통 바이트 | 전체 JS 요청 수 | 전체 JS 바이트 | 첫 조회 ms |
|---|---:|---:|---:|---:|---:|---:|---:|
| hr-dept | 3 → 1 | 4,215 → 3,590 | 55 → 54 | 3,143,234 → 3,130,569 | 58 → 55 | 3,147,449 → 3,134,159 | 488 → 608 |
| share-code | 2 → 1 | 1,853 → 1,541 | 54 → 53 | 3,142,438 → 3,129,773 | 56 → 54 | 3,144,291 → 3,131,314 | 504 → 519 |
| hr-dept-user | 2 → 1 | 2,216 → 1,914 | 56 → 54 | 3,146,761 → 3,133,782 | 58 → 55 | 3,148,977 → 3,135,696 | 524 → 566 |
| am-role-subject | 3 → 1 | 6,169 → 5,549 | 55 → 54 | 3,143,234 → 3,130,569 | 58 → 55 | 3,149,403 → 3,136,118 | 518 → 493 |

대표 화면에서 전체 JS 2~3건과 12,977~13,290바이트가 줄었다. 첫 조회 중앙값은 부서 120ms, 공통 코드 15ms, 부서 사용자 42ms 증가했고 권한 대상은 25ms 감소했다. 앞 두 회차는 다른 검사와 겹쳐 측정값의 변동이 크다. 전체 검사 종료 후 역순으로 측정한 마지막 회차의 중앙값도 각각 406 → 448ms, 404 → 408ms, 441 → 396ms, 387 → 408ms로 방향이 엇갈렸다. 이 결과만으로 조회 속도 개선을 주장할 수 없다.

재현하려면 같은 계정과 서버 데이터로 각 경로를 새 문서로 열고, 첫 조회까지의 리소스 이름·전송량과 경과 시간을 수집한다. 기준 버전은 `build/ex-perf0.log`, `ex-perf2.log`, `ex-perf5.log`, 변경 버전은 `ex-perf1.log`, `ex-perf3.log`, `ex-perf4.log`에 기록했다. 로컬 측정 도구와 로그는 배포 파일 및 커밋에서 제외했다.

## 실행과 회귀 비교

Windows 전용 작업 트리에서 pnpm 10.34.10과 Chrome을 사용했다. [계획의 검사 명령](PLAN.md#6-구현-승인-후-검증과-복구)에 브라우저 `page-bundle` 그룹을 포함했다. 외부 모델과 운영 데이터는 사용하지 않았다.

```powershell
pnpm --dir now-ui/now-js catalog:check
pnpm --dir now-ui/now-js test
pnpm --dir now-ui/now-js build
pnpm --dir now-ui/now-js build:nowjs
pnpm --dir now-ui/now-js test:browser all a2ui page-bundle pagejs page-scope membership ui25d
./scripts/test-a2ui.ps1
./scripts/test-a2ui.ps1 -CoreOnly
python -B scripts/worktree.py gradle --offline --console=plain :now-cm:now-cm-webui:buildNowJsAdmin
$env:A2UI_E2E='true'
$env:UI25D_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:bootJar :now-mvc-server:now-admin-mvc-server:minimalBootJar :now-mvc-server:now-admin-mvc-server:test --tests '*A2ui*Test' --rerun
python -B scripts/check-docs.py
```

| 검사 | 결과 | 전용 작업 트리의 로컬 근거 |
|---|---|---|
| 실패 재현 → 보완 | 별도 출력, 체크리스트 분리, 모듈 혼입과 미등록 원본의 네 실패를 확인한 뒤 같은 검사를 통과했다. | `build/ex-red1.log`~`ex-red4.log`, `ex-green1.log`~`ex-green4.log` |
| JS·카탈로그·문서 | JS 276건 통과, 카탈로그 일치, 문서 오류 0건 | `ex-unit5.log`, `ex-catalog5.log`, `ex-pages5.log`, `ex-allcli5.log`, `ex-docs.log` |
| 전체·기본 A2UI | 전체 163건 통과, 기본 119건 통과와 선택 기능 44건 제외 | `ex-classic5.log`, `ex-core5.log` |
| 빌드·증분 | 등록 추가와 제거, 해시 전파, 개발 서버 연결 변경, 일반·WebJar 산출물과 실제 JAR 대조 통과 | `ex-combined5.log`, `ex-pack5.log`, `ex-gradle2.log`, `ex-gradle5.log`, `ex-jars5.log` |
| 브라우저 | 두 회차 각각 개발 15건 통과와 배포 전용 1건 제외, 배포 미리보기 16건 통과 | `ex-browser1.log`, `ex-browser3.log`, `ex-auth.log`, `ex-oldtab.log` |
| 서버 | 일반 통합 두 회차 각 47건 통과, 실패·제외 0건. 최소 서버와 별도 업무 검사 통과 | `ex-server2*`, `ex-server3*`의 XML·브라우저·재시작 기록, `ex-minimal.log`, `ex-reps.log`, `ex-repplus.log` |

초기 브라우저 검사가 공통 파일까지 세던 문제는 식별 가능한 접두어로 해결했다. 서버의 기존 상속 검사는 예전 클래스 파일만 가로채고 있어 새 모듈의 Page를 상속하고 배치와 연결 함수를 유지하도록 바꿨다. 페이지 크기 20, 순서 변경, 재조회와 기본 배치 복귀를 다시 확인했다. CoreOnly의 임시 복제본까지 Node가 탐색한 실행은 두 검사를 분리해 재실행했다. 반복 브라우저 검사에서 기존 사용자 화면이 6초 안에 열리지 않은 회차가 있어 제한 시간과 단언을 유지하고 다른 브라우저 작업과 분리해 다시 통과했다.

## 독립 검증 후 수정한 범위

공통 코드 화면의 모델·위젯·액션 오류는 원인을 표시했지만 파일 경로가 빠졌다. [회귀 테스트](../../../now-ui/now-js/test/page-bundle.test.mjs)에 실패를 먼저 추가했다. [카탈로그 내보내기](../../../scripts/export-a2ui-catalog.mjs)와 번들 입력 단계에서 공통으로 사용하는 Node 함수가 두 원본 경로와 기존 오류를 함께 전달하도록 수정했다. 실행 시점의 화면 로더와 오류 처리는 유지했다.

`build/ex-red5.log`에서 경로 누락을 확인했다. 수정 후 `ex-green5.log`의 테스트와 `ex-errors5.log`의 양쪽 도구 오류 주입 6건을 통과했다. `share/share-code.a2ui.js`와 `share/share-code.a2ui.expr`이 오류에 포함됐다. 카탈로그, JS 테스트, 두 빌드, 전체·기본 A2UI 검사와 누적 단계·최종 검사를 다시 실행했다.

보완 전 `build/ac1-prev.json`과 재빌드 결과를 상대 경로별 SHA-256으로 대조했다. 일반 출력 221개, nowjs와 Gradle WebJar 출력 각 289개, 일반·최소 서버 JAR의 내용이 보완 전과 같았다. 서버·브라우저 실행 코드와 시나리오는 변경되지 않아 동일한 산출물에 대한 앞선 통합·복구·성능 측정 원본을 재사용했다.

## 기준과 복구

- 원본 지시 “계획 승인. now-js 전체 페이지 소스 역할별 분리 및 화면별 JS 자동 번들 작업 진행해줘.” 대화형 Full · HIGH, 별도 외부 Issue 없음.
- 기준 `local/devel`의 `2c8b2bbe45ee9d224fd937a6e45c5ffbb00bd935`, 전용 브랜치 `local/task-now-js-page-bundle`, 작업 트리 `D:/nowworks/wt/task-now-js-page-bundle/now-msa`.
- `python -B scripts/worktree.py waterfall <단계> --base 2c8b2bbe45ee9d224fd937a6e45c5ffbb00bd935 --domain all --risk HIGH --offline`을 baseline, stage, final 순서로 실행했다. baseline에는 `--isolated --gate-baseline`을 추가했다. 원본은 `aiworks/quiality/2026-12-25/hyper-waterfall/11-26-00_all` 아래의 각 `evidence.json`이다.
- 격리 기준선 583건, 단계 검사 583건·경계 11건·아키텍처 3건, 최종 검사 1,131건·계약 11건·추가 표본 71건, 품질 도구 125건이 통과했다. 단계(`12-11-08_stage`)와 최종(`12-15-29_final`)의 후보 커밋·트리·검사 전후 입력 지문이 같다. 번호가 없는 작업이므로 `waterfall.validate_verification`으로 아래 회차와 최종 원본을 대조했다.
- 배포 시 부트스트랩과 해시 파일을 같은 버전으로 배포한다. 문제가 생기면 직전 승인 버전의 로더·빌드 설정·WebJar를 함께 복원하고 저장 문서는 유지한다. 원격 배포는 수행하지 않았다. 그래프 갱신은 최종 승인 후 통합 시 진행한다.

## 검증 1회차 · FINAL

- 검증 HEAD 5468ed34b64d47174c11ef9954fc0ccf5d8a3f8d · 트리 722facdbc90d3128ba9650dc4f5a36ff0d9f3b57
- 판정 FAIL

구현 미참여 검증자 `/root/verify`가 2026-12-25 12:02:40~12:04:54 KST에 Windows·Node 26.15.0에서 기준점부터 17개 파일을 검토했다. 전후 HEAD·트리·인덱스와 작업 파일 상태가 일치했고 `git diff --check`를 통과했다.

- **DEF-01 · 중간 · 승인 차단**. AC-01에서 `$/badtitle`, 엔티티 `BadEntity`, 액션 `invalid`를 메모리에서 주입했다. 모두 거부됐지만 오류에 `share-code` 경로가 없었다. 독립 판정이 통과해야 하는 AC-07도 보류됐다.
- AC-02~06은 통과했다. 검증자는 번들·Express 테스트 10건, 카탈로그 일치, 메시지·업무 연결과 빌드·JAR 대조를 직접 실행했다. 두 서버의 조회와 대표 쓰기, 전환·저장 복구, 화면별 측정과 `11-56-41_stage`, `12-02-03_final`의 실행 원본을 확인했다.

## 검증 2회차 · FINAL

- 검증 HEAD 5033008a7e119de253f40aade3bb1c9fe4059a48 · 트리 0232af67a3a6bce5480ad11a962903352a5088d6
- 판정 PASS

구현에 참여하지 않은 `/root/verify`가 Windows·Node 26.15.0 환경에서 2026-12-25 12:15:57~12:16:36 KST에 누적 19개 파일과 1회차 이후 보완한 4개 파일을 검토했다. 검사 전후 커밋과 트리가 같고 인덱스와 작업 파일에 차이가 없었다. `git diff --check`도 통과했다.

| 조건 | 독립 확인 결과 | 판정 |
|---|---|---|
| AC-01 | DEF-01을 재현한 여섯 입력이 각각 종료 코드 1로 거부됐다. 두 원본 경로와 오류 원인이 모두 표시돼 결함을 해소했다. | PASS |
| AC-02 | 두 빌드 각각 화면과 전용 파일이 일대일로 대응한다. | PASS |
| AC-03 | 새 함수로 두 언어 메시지와 배치·어댑터·주 조회를 기준과 다시 대조했다. 화면별 세 출력 형식이 일치했다. | PASS |
| AC-04 | 기존 진입점·체크리스트·인증·UI25D 경계를 확인했다. | PASS |
| AC-05 | 동일한 배포 파일의 화면별 전용 요청, 재진입과 지연·오류 복구 기록을 확인했다. | PASS |
| AC-06 | 등록·제거·수정과 반복 빌드의 변화가 의도한 범위와 같고 오류 안내 보완 전후 파일 해시가 동일했다. | PASS |
| AC-07 | 일반·최소 서버 범위, 대표 업무와 Studio 회귀, 권한·복원 및 새 후보의 단계·최종 판정을 확인했다. | PASS |

검증자가 직접 실행한 `node build/errors5.mjs`, `pnpm --dir now-ui/now-js catalog:check`, `python -B build/check-pages.py`, `python -B build/check-catalog-jar.py`와 메시지·파일 해시 대조는 모두 종료 코드 0이었다. 실패 재현과 보완 후 테스트 원본, 전체 도메인 검사 원본 및 입력 지문을 대조했다. 파일이 같은 브라우저·서버·성능 검사 기록을 재사용했고 필수 검사 누락이나 추가 차단 결함은 없었다.

최종 승인과 `local/devel` 통합은 대기 중이다.
