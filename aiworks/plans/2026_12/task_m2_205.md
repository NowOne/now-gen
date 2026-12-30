---
mode: BATCH
batch:
  approved_stages: 1-3
  scope: 'aiworks/plans/2026_12/task_m2_205.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# 수행계획서 v1 — #205 비밀번호 검증 진단정보 보호 및 회귀 테스트

## 1. 작업 식별 및 승인

| 항목 | 값 |
|---|---|
| 공식 Issue | [GitHub NowOne/now-msa #205](https://github.com/NowOne/now-msa/issues/205), 열림, 담당자 `NowOne` |
| 마일스톤 | GitHub `#2` / `V1.0.0`, 문서 식별자 `m2` (동일 마일스톤의 최근 #201~203 문서 기준) |
| 날짜·작업 공간 | 2026-12-06 / `local/task205` / 원본 저장소 기준 `../wt/task205/now-msa` |
| 기준 커밋 | `local/devel`의 `d12e603678d10470818a8e49a21a48ace1f2a1a3` |
| 위험 및 상태 | HIGH · `SECURITY`, `BUG_FIX`, `TEST` · `TASK_PLAN_DRAFTED` |

워크트리 생성만 명시적으로 승인받았다. `approved_stages`는 요청할 범위이며 사용자 승인 증거가 아니다. 수행계획·Batch 범위를 승인한 뒤 별도 구현계획을 작성한다. 구현계획, 소스 수정 및 단계별 로컬 커밋의 명시적 승인 전에는 Batch를 실행하지 않는다.

## 2. 배경과 목표

- 기존 평가(동일 기준 커밋, 2026-12-06)는 67/100(잠정), INCOMPLETE다. 대상 모듈 빌드·Spotless는 통과했지만 `test NO-SOURCE`였다. 공식 Issue가 작업 범위의 원본이며 원본 워크트리의 로컬 평가 보고서는 이동·수정·커밋하지 않는다.
- **P1:** 검증 인자를 담는 `ValidParam`과 빌더의 진단 출력, 반복 규칙 오류에서 비밀번호 입력을 제거한다. 실제 운영 로그·응답에서 유출되었다고 가정하지 않는다. 검증 규칙과 대표 비밀번호 서비스의 회귀 테스트를 확보한다.
- **P2:** 정책 인자의 형식/범위 오류와 일반 입력 위반을 구분하고, `ValidTarget`에서 선택 데이터가 없을 때 조회 계약을 명확히 한다.
- **범위 밖:** 정규식 캐시 한도(EV-04), `check` 반환값 계약의 변경(EV-06)은 후속 검토로만 기록한다. 비밀번호 정책 자체, 공개 API 시그니처, 인증·저장·암호화 구현, UI, DBML·DB 및 운영 설정은 변경하지 않는다.

## 3. 변경 원칙 및 수락 조건

1. **진단 최소화:** DTO·빌더의 진단 출력은 값 없는 고정 표현으로 제한한다. 반복 오류는 현재 오류 코드와 필드 식별자를 유지하고 임계값만 추가 정보로 전달한다. 운영 메시지 번들의 해당 키와 인자 위치를 함께 맞추되 생성기 템플릿은 변경하지 않는다. 비밀이 아닌 테스트 값으로 출력·오류 인자 비포함을 검증한다.
2. **정책/입력 오류 구분:** 숫자 해석 및 정규식 구문 오류는 원문을 포함하지 않는 구성 오류로 분류한다. 검증 값 또는 필수 인자 자체가 `null`일 때의 기존 공통 오류와 정상 설정에서의 입력 위반 코드는 유지한다. 길이의 UTF-16 단위, ASCII 문자 범위, 기존 소비자의 비활성화 기준은 유지한다. 직접 호출의 길이·접두 규칙에 음수 임계값, 반복/연속 규칙에 2 미만 임계값은 구성 오류로 다룬다. 기존 개수 규칙의 0 이하 무검사 분기와 접두 규칙의 짧은 값 처리 방식은 유지한다.
3. **선택 데이터 계약:** `ValidTarget.get`은 추가 데이터 또는 키가 없으면 `null`을 반환한다. 기존 생성자·공개 필드·메타데이터가 있는 경우의 조회 동작은 보존한다.
4. **회귀 확인:** 길이·문자 수·반복 경계 및 조합 순서·실패 중단을 단언한다. 대표 비밀번호 소비 경계에서는 실제 검증기를 사용하고 설정·저장·암호화 의존성을 대역으로 대체해 검증 통과 시 저장 요청, 검증 실패 시 저장 요청 0건을 확인한다. 전체 서비스 기동, 공유 DB 및 GenTest는 불필요하다.

## 4. Batch 단계 및 검증

| 단계 | 산출물 | 최소 통과 증거 |
|---|---|---|
| 1 | EV-01 진단 출력 보호, 반복 오류 인자·번들 정합화, 진단 계약 테스트 | 대상 `build` 및 신규 테스트 실행 건수 확인, 운영 번들 5개에서 해당 키의 자리표시자 일치 확인 |
| 2 | EV-02/03 규칙 인자·선택 데이터 계약, EV-05 핵심 규칙/조합 테스트 | 대상 `build`, 기존 및 추가 경계 테스트 0 실패와 조합 중단 단언 확인 |
| 3 | EV-05 비밀번호 소비 경계 테스트 및 전체 허용 범위 최종 점검 | 대상 `build`, `:now-inter:common-impl:test`, 메시지 보유 두 모듈의 `processResources`, `:now-inter:common-impl:spotlessCheck`; 테스트 건수·실패 수 및 허용 파일 차이 확인 |

- Gradle은 Windows `.\gradlew.bat --offline --no-daemon --console=plain`으로 실행하고, 명시한 모듈 태스크만 선택한다. 수행계획 승인 후 구현계획 단계에서 처음 실행할 태스크 그래프를 `--dry-run`으로 확인하고 `common-impl` 및 신규로 포함하는 모듈의 기준선을 산출한다. 기존 평가에서 검증기 빌드 종료 0, `test NO-SOURCE`가 확인됐지만, Suite 기준은 구현 전 워크트리에서도 확인한다. 신규 테스트 결과는 XML의 실행·실패·건너뜀 수로 확인한다.
- 검증 실패, 범위 이탈, 새 설계 결정, 예산 초과, 파괴적 작업, 외부 시스템 연동 필요, 기존 미커밋 변경 충돌 시 자동 진행을 중단한다. 단계 보고서에 명령·종료 코드·근거를 남기며 실패 단계는 커밋하지 않는다. 롤백 단위는 검증 완료한 Stage 커밋 1개다.
- 소스가 바뀐 뒤 작업 워크트리에서만 `GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`를 시도한다. HTML은 만들지 않으며 그래프 생성물은 커밋하지 않는다. 그래프 부재·실행 실패 시 상태를 기록하고 저장소의 일반 탐색으로 대체한다.

## 5. 예상 영향 범위 — 허용 파일 목록

아래 접두 경로는 치환 표기이며 파일 단위 허용 목록이다. 여기에 없는 파일·설정의 추가·수정은 범위 변경이다.

| 접두 경로 | 정확한 하위 파일 |
|---|---|
| `now-cm/now-cm-validator/src/main/java/com/nowone/cm/` | `validate/dto/ValidParam.java`, `validate/abst/AbstractValidator.java`, `validate/impl/RepeatCountValidator.java`, `validate/impl/ContinueCountValidator.java`, `validate/impl/FirstEnglishCountValidator.java`, `validate/impl/MinLengthValidator.java`, `validate/impl/MaxLengthValidator.java`, `validate/impl/LowerCaseCountValidator.java`, `validate/impl/UpperCaseCountValidator.java`, `validate/impl/NumberCountValidator.java`, `validate/impl/SpecialCharCountValidator.java`, `validate/impl/PatternValidator.java`, `dto/validator/ValidTarget.java` |
| `now-cm/now-cm-validator/src/test/java/com/nowone/cm/` | `validate/dto/ValidParamDiagnosticsTest.java`, `validate/ValidatorContractTest.java`, `dto/validator/DtoValidationContractTest.java` |
| `now-cm/now-cm-webmvc-boot/src/main/resources/messages/` | `message-error.properties`, `message-error_ko.properties`, `message-error_en.properties` |
| `now-cm/now-cm-web/src/main/resources/messages/` | `message-error_ko.properties`, `message-error_en.properties` |
| `now-inter/common-impl/src/test/java/com/nowone/common/service/impl/` | `DefaultPasswordInterServiceValidationTest.java` (기존 서비스 운영 코드는 변경하지 않음) |
| `docs/` | `todos/2026_12/todo_20261206.md`, `plans/2026_12/task_m2_205.md`, `plans/2026_12/task_m2_205_impl.md`, `working/2026_12/task_m2_205_stage1.md`, `working/2026_12/task_m2_205_stage2.md`, `working/2026_12/task_m2_205_stage3.md`, `report/2026_12/task_m2_205_report.md` |
| `.scratch/workflow/state/` (로컬, 커밋 제외) | `task_github_205.md` |

## 6. 참조 및 다음 승인

- 루트 `AGENTS.md`, `now-inter/AGENTS.md`, `docs/manual/architecture.md`, `docs/manual/source-generation-workflow.md` §7, `GLOSSARY-MAP.md` 기준. `now-cm/GLOSSARY.md`, `now-inter/GLOSSARY.md`는 작업 워크트리에 없다. UI·DBML 변경은 범위 밖이다.
- 현재 적용: Hyper-Waterfall과 Workflow State Manager(승인·상태·작업 공간), Skill Router(HIGH 분류·라우팅), verification-planning(증거와 성공 조건), worktrees(승인된 격리). `java-coding-standards`, `tdd`, `code-review`는 후속 단계 후보이며 이번에는 실행하지 않았다.
- 이번 단계는 계획 문서만 변경했다. 새 빌드·테스트·Graphify 갱신은 하지 않았다.

> 이 작업은 **Batch 모드**로 진행됩니다. Stage 1~3까지는 자동 승인되므로, 이 계획서를 승인하시면 해당 범위가 사전 일괄 승인됩니다. 통합(merge·push)과 Issue 종료는 별도 승인 대상입니다.

수행계획서 v1과 Stage 1~3 범위를 명시적으로 Batch 승인받은 뒤에도 HIGH 작업의 별도 구현계획 승인, 소스 수정·단계별 로컬 커밋 승인과 최종 승인은 생략하지 않는다.
