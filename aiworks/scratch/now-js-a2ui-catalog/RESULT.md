---
mode: INTERACTIVE
---

# now-js 카탈로그 정의 통합과 용도별 자동 생성 결과

위젯 속성을 한 번 선언하고 `pnpm --dir now-ui/now-js catalog:generate`를 실행하면 업무 JSON 두 사본, 공식 Express JSON과 한국어 가이드가 함께 갱신된다. 일반 빌드와 WebJar 빌드는 파일을 고치지 않고 누락과 차이를 보고한다. Studio의 기본 응답은 JSON으로 유지했다. 외부 모델의 생성 정확도와 운영 배포는 이번 검증에 포함하지 않았다.

[승인 계획](PLAN.md) · [사용법](../../../docs/manual/a2ui/catalog/README.md) · [공식 형식 JSON](../../../docs/manual/a2ui/catalog/a2ui-admin.express.catalog.json) · [작성 가이드](../../../docs/manual/a2ui/catalog/a2ui-admin.express.md) · [회귀 테스트](../../../now-ui/now-js/test/catalog-export.test.mjs)

## 개발자가 선택할 출력

[등록부](../../../now-ui/now-js/src/a2ui/catalog/now.catalog.js)에서 기본 SDK와 위젯 이름·태그 충돌을 먼저 검사한다. Node에서는 스키마를 만들고 브라우저에서만 DOM 구현을 연결한다. [생성기](../../../scripts/export-a2ui-catalog.mjs)는 이 정의에 정적 화면과 로컬 GraphQL 등록 정보를 연결한다. 서버 런타임은 자체 허용 범위를 유지한다. 생성된 공식 JSON과 안내 문서는 웹에서 내려받지 않는다.

[화면별 출력](../../../now-ui/now-js/tools/catalog/page.mjs)은 등록된 화면 이름으로만 선택한다. 배치를 바꿀 때는 익명 슬롯을, 업무 연결을 확인할 때는 원문과 위젯·작업·바인딩을 받는다. 세 예제에서 표준 출력의 UTF-8 바이트 수를 측정했다. 전체 업무 JSON은 321,023바이트, 공식 JSON은 65,587바이트다. 전송 토큰 수와 모델 품질은 이 수치로 추정하지 않았다.

| 화면 | 기존 `--page` | `--format layout` | `--format context` |
|---|---:|---:|---:|
| 공통 코드 `share-code` | 138,030 | 443 | 1,891 |
| 부서 사용자 `hr-dept-user` | 149,109 | 461 | 4,359 |
| 권한 대상 `am-role-subject` | 152,369 | 482 | 5,600 |

## 수락 조건별 검증

| 조건 | 관찰 결과 |
|---|---|
| AC-01 공통 정의 | 격리본의 그리드에 불리언 속성을 추가했다. 네 파일과 실제 Chrome의 위젯 정의에 함께 나타났고 숫자는 거부했다. 중복 태그·등록 누락·잘못된 타입을 검출했다. 서버 위젯 4종, 모달의 서버 태그 `now-dialog`와 브라우저 태그 `now-modal`, 폼·모달의 서버용 `value`를 유지했다. |
| AC-02 업무 호환 | 기준 커밋 대비 두 업무 JSON의 Git 차이는 0건이다. `hr-dept-user`의 기존 출력과 페이지 매핑을 대조했다. 업무 카탈로그에는 기존 위젯 19종, 레이아웃 7종, 액션 6종, 화면 56개와 작업 271개가 있다. SDK와 업무 카탈로그의 ID가 일치한다. |
| AC-03 SDK 복원 | 기본 18종과 사용자 정의 19종을 포함한 JSON을 복원한 뒤 직렬화한 결과가 일치했다. 위젯마다 정상·미등록 속성·잘못된 타입을 검사했다. 56개 원문의 컴파일 결과와 기준 시점의 한·영 메시지 112건, 배치·어댑터·주 조회가 일치했다. 중복 ID와 미등록 모델 경로는 쓰기 전에 거부했다. |
| AC-04 생성 안전성 | 빈 디렉터리에서 실제 CLI로 네 파일을 만든 뒤 다시 실행했다. 내용과 변경 시각이 유지됐다. 삭제 4건과 변조 4건은 모두 검사에 실패했고 파일 상태가 보존됐다. 교체 도중 실패를 주입하자 이전 파일이 복원되고 새로 만든 파일과 임시 파일이 제거됐다. 잘못된 옵션 조합·중복 인자·경로 순회도 거부했다. |
| AC-05 선택 출력 | 위 세 예제는 실제 CLI에서 확인했다. 56개 전체에서 익명 배치를 다시 적용해 제목 외의 문서가 유지됐고 작업 목록과 변수 타입이 화면별 등록 정보와 일치했다. 잘못된 선택 원본·다른 화면의 작업·해석되지 않는 작업을 거부했다. |
| AC-06 빌드 | 잠금 파일 고정 설치, 일반·WebJar 빌드, 문서와 확장 제외 검사가 통과했다. Gradle은 재실행 시 변경이 없으면 작업을 생략했다. 템플릿 변경·가이드 변조·가이드 삭제를 각각 검출했다. 자동 수정 없이 복원 후 다시 성공했다. 두 JAR에서 업무 리소스와 WebJar 파일 374개가 빌드 결과와 일치했고 공개 Vite 경로에 문서 파일이 없었다. |
| AC-07 소비자 | 일반 서버 2회에서 각각 JUnit 47건 및 화면 56개를 확인했다. 기본 관리자 화면의 AI 확장 요청은 0건이었다. 저장·게시·게시 중지·복원·재시작 후 권한 회수, 부서 사용자 등록·수정·삭제 취소·비활성화, 파일 업로드·복사·다운로드를 검사했다. Studio 수동 편집과 모의 응답을 확인했다. 최소 JAR에서는 40개 화면의 매핑과 선택 16개 미노출을 확인했다. 가상 그룹 두 건의 ID는 기존 조회 16건에서 가상 그룹만 고른 결과와 같았다. |

## 검사와 검토 기록

- 단계별 실패를 먼저 확인했다. Node의 중복 태그 허용, 검증 모듈과 출력 옵션 부재, 파일 복구 처리 부재, 새 입력 여섯 종류의 검사 지문 누락을 각각 `build/catalog-red1.log`, `red2.log`, `red3.log`, `red4.log`, `red5.log`에서 확인했다. 후속 검사는 아래 실행 기록에 포함했다.
- 공식 컴파일러는 등록되지 않은 속성을 거부하지만 숫자형 `label`도 구문으로 받았다. [스키마 검사](../../../now-ui/now-js/tools/catalog/validate.mjs)에서 업무 속성을 별도로 확인한다. 컴파일 성공만으로 저장 권한이나 모든 업무 규칙을 확인할 수 없다.
- [파일 교체](../../../now-ui/now-js/tools/catalog/publish.mjs)는 파일마다 같은 디렉터리의 임시 파일로 교체한다. 처리 중 예외가 나면 이미 바꾼 파일을 역순으로 복구한다. 전원 차단이나 프로세스 강제 종료 시에는 네 파일의 일괄 복원을 보장하지 않는다. 다시 `catalog:check`로 대조하고 승인된 원본에서 재생성한다.
- [WebJar 빌드](../../../now-cm/now-cm-webui/nowjs-vite.gradle)와 [영향 판정](../../../scripts/quality/impact.py)에 입력을 반영했다. `scripts/nowjs_inputs.py`는 별도 입력 매니페스트를 사용하고 `scripts/test/nowjs-release.py`는 별도 배포 조합을 검사한다. 이 생성기의 호출 경로에 속하지 않아 두 파일은 유지했다. 문서 검사는 기존 `--check`를 그대로 사용한다.
- SDK 버전·잠금 파일·페이지 원문·업무 클래스·Java·DB·공개 API·권한 정책을 변경하지 않았다. 전환 당시 개별 업무 시험을 이번 실적으로 합산하지 않았다. 새 작업 트리에서 현재 후보의 대표 업무와 회귀 조건을 확인했다. 되돌릴 때는 [계획의 복구 절차](PLAN.md)에 따라 생성기·등록부·빌드·산출물·배포 번들을 함께 복원한다. 프로덕션 그래프는 최종 통합 시 갱신한다.

## 재현 명령과 증거

전용 작업 트리에서 Node.js 26.15.0, pnpm 10.34.10, Chrome과 Playwright Core를 사용했다. [검사 환경](../../../docs/manual/a2ui/testing.md)과 [Gradle 실행 절차](../../../docs/manual/gradle.md)를 따른다.

```powershell
pnpm --dir now-ui/now-js catalog:check
pnpm --dir now-ui/now-js test
pnpm --dir now-ui/now-js build
pnpm --dir now-ui/now-js build:nowjs
pnpm --dir now-ui/now-js test:browser all a2ui ui25d
./scripts/test-a2ui.ps1
./scripts/test-a2ui.ps1 -CoreOnly
python -B scripts/check-docs.py
python -B -m unittest discover -s scripts/quality
python -B scripts/worktree.py gradle --offline --console=plain :now-cm:now-cm-webui:buildNowJsAdmin
$env:UI25D_E2E='true'
$env:A2UI_E2E='true'
python -B scripts/worktree.py gradle --max-workers=3 --offline --console=plain -I scripts/a2ui-domains.gradle :now-mvc-server:now-admin-mvc-server:bootJar :now-mvc-server:now-admin-mvc-server:minimalBootJar :now-mvc-server:now-admin-mvc-server:test --tests '*A2ui*Test' --rerun
```

- 단위 검사 273건, 품질 도구 125건, A2UI 전체 163건이 통과했다. 선택 확장을 제외한 검사에서는 119건이 통과하고 확장 전용 44건은 제외됐다. 문서 검사 236쪽에서 오류가 없었다.
- 첫 브라우저 실행에서 Vite 초기 의존성 준비 중 체크리스트 진입이 6초를 넘겼다. 제한값을 변경하지 않고 재실행해 개발·미리보기 각각 4건씩 두 번 연속 통과했다.
- 전용 작업 트리의 `build/`에 기준 메시지 `messages.json`, `page-before.json`과 `page-after.json`, 파일 검증 `ex-fixture.log`, Chrome 속성 검사 `ex-probe.log`, 전체 배치 검사 `ex-pages.log`, 증분 빌드 `ex-incr-*.log`, JAR 대조 `ex-jars.log`를 남겼다. `ex-test1.log`, `ex-core.log`, `ex-classic.log`, `ex-browser1~3.log`, `ex-quality.log`, `ex-docs.log`는 개별 실행 원본이다. 임시 파일과 검사 로그는 Git에서 제외했다.
- 서버 검사 원본은 `build/ex-server1-xml`과 `ex-server2-xml`, 같은 접두어의 `-browser.log`와 `-reopened.log`에 보관했다. 최소 서버는 별도 임시 데이터와 루프백 주소에서 `python -B build/a2ui-mini2.py`로 시험했다. `build/ex-minimal.log`에 결과를 남겼다.

## 기준과 품질 검사

- 전용 브랜치 `local/task-now-js-a2ui-catalog`에서 사용자의 계획 승인에 따라 Full HIGH INTERACTIVE로 진행했다. 기준 커밋은 `e13f42bfab16160b17661fe3f4e6ae07502192b1`이다.
- 계획 `890ed7c09`, 공통 등록 검사 `e33cde7c3`, 생성기와 산출물 `24d9c0ce7`, 빌드·문서 연결 `7eaa01779` 순으로 커밋했다. 이전 전환의 검사 결과를 이번 품질 판정에 재사용하지 않았다.
- 저장소의 실행 원본은 `aiworks/quiality/2026-12-25/hyper-waterfall/10-22-04_all`에 있다. 아래 명령에서 기준 검사만 별도 격리본을 사용했다.

```powershell
$base='e13f42bfab16160b17661fe3f4e6ae07502192b1'
python -B scripts/worktree.py waterfall baseline --base $base --domain all --risk HIGH --offline --isolated --gate-baseline
python -B scripts/worktree.py waterfall stage --base $base --domain all --risk HIGH --offline
python -B scripts/worktree.py waterfall final --base $base --domain all --risk HIGH --offline
```

격리 기준선 583건이 통과했다. 단계 검사에서 회귀 583건, 경계 11건, 아키텍처 3건이 통과했다. 최종 검사에서는 전체 1,131건, 계약 11건, 추가 표본 71건이 통과했다. `10-45-28_stage`와 `10-49-29_final`의 검사 대상 커밋·트리와 실행 전후 소스 지문이 일치했다.

이 작업은 Issue 번호 없이 승인받아 계획과 결과를 같은 작업 폴더에 둔다. 번호가 지정된 작업 경로만 받는 `waterfall report --verify`의 대시보드 등록은 수행하지 않는다. 동일 도구의 `validate_verification`으로 최종 검사 원본과 아래 검증 회차의 커밋·트리·판정을 대조한다.

## 검증 1회차 · FINAL

- 검증 HEAD 7eaa0177991373bffd2f47010725122a03d00a8b · 트리 8cdafc1610dae22b1ac45a4bc8b9d157e3c52617
- 판정 PASS

구현에 참여하지 않은 검증자 `/root/verify`가 2026-12-25 10:50:01~10:53:01 KST에 전용 브랜치의 전체 변경 22개 파일을 검토했다. 검증 전후 HEAD·트리·인덱스와 작업 파일 상태가 일치했고 `git diff --check`가 통과했다.

| 조건 | 독립 검증자가 확인한 내용 | 판정 |
|---|---|---|
| AC-01 | 공통 등록 검사, 임시 속성의 네 파일과 Chrome 전파, 잘못된 타입·중복 거부, 서버 전용 계약 유지 | PASS |
| AC-02 | 두 업무 사본과 기존 화면 출력의 기준 해시 일치, 업무 연결 차이 없음 | PASS |
| AC-03 | SDK 복원과 위젯별 입력, 전체 원문 컴파일, 두 언어 메시지와 배치·어댑터·작업 일치 | PASS |
| AC-04 | 최초 생성, 반복 변경 없음, 누락·변조 거부, 교체 실패 시 복구 | PASS |
| AC-05 | 익명 배치와 업무 참조 경계, 잘못된 연결 거부, 위 세 화면의 출력 크기 | PASS |
| AC-06 | 일반·WebJar·문서·확장 제외 검사, 증분 빌드의 입력 변경·출력 변조·삭제 감지 | PASS |
| AC-07 | 두 배포 구성의 화면 범위와 저장·복원·게시·권한 회수, 편집기, 모의 응답, AI 요청 부재 | PASS |

**직접 재검사**에서 카탈로그 검사와 카탈로그·Express 테스트 15건이 통과했다. `messages.json`과 전체 화면의 두 언어 메시지와 업무 연결을 다시 대조했다. `python -B build/check-catalog-jar.py`로 두 JAR의 업무 리소스와 공개 번들이 빌드 결과와 같음을 확인했다.

**실행 원본 대조**에는 생성·빌드·서버 재시작, 앞서 기록한 단계·최종 검사와 입력 지문, 두 서버 회차의 XML과 브라우저 기록이 포함됐다. 첫 브라우저 시간 초과와 이후 연속 통과도 확인했다.

신규 차단 결함은 발견되지 않았다. 업무 연결이 변경된 화면은 없었다. 개별 화면의 모든 쓰기 작업을 전수 재실행하지 않았고, 전원 중단 시 일괄 복구는 검증 범위에서 제외했다. 최종 승인과 `local/devel` 통합은 대기 중이다.
