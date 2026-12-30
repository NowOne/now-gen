---
mode: BATCH
batch:
  approved_stages: 1-4
  scope: 'aiworks/plans/2026_12/task_m2_206.md §5 허용 파일 목록'
  budget:
    max_minutes: 120
    max_files: 30
    max_commits: 6
  forbidden: '운영 DDL · Issue 조작 · push/merge'
---

# 수행계획서 v1 — #206 now-cm-web 품질 평가 후속 개선 및 검증

작성일: 2026-12-06 · 상태: `TASK_PLAN_DRAFTED` · Batch 일괄 승인: `PENDING`

## 1. 작업 기준

- [GitHub NowOne/now-msa #206](https://github.com/NowOne/now-msa/issues/206) · OPEN · 담당 `NowOne` · `V1.0.0`(GitHub 번호 2, 오늘 작업 문서의 식별자 `m2`)
- `local/task206` · 원본 기준 `../wt/task206/now-msa` · `local/devel` 기준점 `a6a6f0f87e650958403eabfe1d2ed68529834617`
- HIGH / Full: 공통 라이브러리의 암호화 입력 처리, 공개 웹 계약, 조립 클래스패스 동작에 영향을 준다. 분류: `BUG_FIX`, `SECURITY`, `TEST`, `DOCUMENTATION`.
- 사용자 승인 범위: 작업 브랜치와 Worktree 생성, 할 일·수행계획 초안 작성. 구현계획·소스·커밋 및 Batch 실행은 미승인이다.

## 2. 배경과 기준선

평가 결과는 잠정 69/100, `INCOMPLETE`였다. 평가 보고서 `aiworks/agents/evaluation/reports/projects/now-cm/now-cm-web/2026-12-06.md`는 원본 작업 트리에만 있는 참조 자료이며, 공식 범위는 #206 본문을 따른다. 당시 평가 커밋에서 JDK 25 오프라인 빌드는 성공했으나 모듈 테스트는 0건(`NO-SOURCE`)이었다. 현재 Worktree 기준점에는 #205 메시지 자원 변경이 포함되어 있으므로 이전 보고서의 번들 차이 목록을 그대로 적용하지 않는다. 착수 점검에서 동명 오류 번들의 키 차이가 여전히 있어 비교가 필요함을 확인했다.

`AGENTS.md`, 아키텍처·소스 생성 매뉴얼 및 `GLOSSARY-MAP.md`를 참조했다. `now-cm/GLOSSARY.md` 및 이 Worktree의 `graphify-out/graph.json`은 없었다. UI 변경·엔티티 생성·스키마 변경은 없다. 이 단계는 문서 작성만 허용되어 현재 기준점의 빌드·테스트는 미실행이다. 구현계획 단계에서 안전한 작업 그래프와 회귀 기준선을 확인한다.

## 3. 목표·수락 조건

1. **WEB-03/04/07:** 브라우저 필드 암호화의 현재 선택적 처리, 소비자 정책 책임, 시간 검사의 보장 범위와 버퍼 소유권·요청 정리 동작을 명시한다. 시간 정책에 새 제한을 넣지 않는다.
2. **WEB-02/06:** 정상 브라우저 형식과 호환되는 로컬 계약 테스트를 합성 데이터로 실행하고, 암호화 입력 오류의 일관된 분류와 유효기간 만료 코드 보존을 확인한다. 테스트 결과는 0건이 아니어야 한다. 운영 키, 서비스 접속 또는 공격 재현은 사용하지 않는다.
3. **WEB-01:** 두 모듈의 동일 경로 메시지 파일을 보존하고, 같은 이름의 번들이 어느 순서로 놓여도 대표 한국어·영어 메시지 및 자리표시자 계약이 일관되는지 실측한다.
4. **WEB-05:** MVC 어댑터가 지정된 이름의 쿠키만 반환하며 동일 이름의 여러 값과 값이 없는 경우를 테스트한다.

## 4. 수행 단계와 기본안

| Stage | 범위 | 고정 기본안과 검증 |
|---|---|---|
| 1 | 암호화 오류 계약·회귀 테스트 | 현재 유효 입력 형식과 로그인 선택 동작은 보존한다. 형식 오류를 정상적인 도메인 오류로 분류하고 기존 `CmException` 식별자를 유지한다. 합성 입력 기반의 정상 형식, 선택 정책 및 안전한 오류 분류를 대상 모듈에서 확인한다. |
| 2 | 다국어 번들 일관성 | `now-cm-webmvc-boot`를 기준 소유자로 문서화하고 `now-cm-web` 번들은 호환용으로 보존한다. 양쪽의 기존 키 합집합을 유지하고 값·형식은 기존 호출 계약(특히 #205)이 우선이며 그 외에는 기준 소유자 값을 사용한다. 로더 설정·basename은 바꾸지 않는다. 두 순서의 조립 리소스 조회 및 동명 파일의 키/값 정합을 자동 검사한다. |
| 3 | MVC 쿠키 계약 | 기존 공개 메서드와 목록 순서를 유지하며 이름 비교만 추가한다. 격리된 Servlet 요청 테스트 대역을 사용한다. 테스트에서 Servlet API가 해석되지 않는 경우에만 기존 선언과 동일한 좌표·버전을 테스트 스코프에 추가한다. |
| 4 | 공개 계약 문서 및 최종 범위 검증 | 선택적 처리 및 시간 정책은 문서화만 하고, 필수 모드 도입·미래 시간 정책·단회성 보장은 이 작업에서 추가하지 않는다. 버퍼·`clear()` 동작을 설명하고, 변경 세 모듈의 대상 테스트·포맷·JAR 자원을 검증한다. |

정책을 일괄 강화하거나 번들을 삭제·이동하는 대안은 기존 소비자와의 호환성이 확인되지 않아 제외한다. 이 기본안이 받아들여지면 알려진 설계 미결 사항은 없다. 구현계획 또는 실행에서 기존 호출 계약과 기본안의 충돌이 새로 확인되면 변경을 적용하지 않고 결정을 요청한다.

## 5. 예상 영향 범위 — 허용 파일 목록

아래 표의 접두어는 저장소 루트 기준이다. 중괄호는 표시된 이름만 허용한다.

| Stage | 경로 |
|---|---|
| 1, 4 | `now-cm/now-cm-web/src/main/java/com/nowone/web/cm/service/abst/AbstractWebScriptCrypto.java` (Stage 4는 문서만) |
| 1 | `now-cm/now-cm-web/src/test/java/com/nowone/web/cm/service/WebScriptCryptoContractTest.java` |
| 2 | `now-cm/now-cm-web/src/main/resources/messages/{message_ko,message_en,message-error_ko,message-error_en}.properties` |
| 2 | `now-cm/now-cm-webmvc-boot/src/main/resources/messages/{message_ko,message_en,message-error_ko,message-error_en}.properties` |
| 2 | `now-cm/now-cm-webmvc-boot/src/main/java/com/nowone/web/mvc/spring/config/AbstractMessageConfig.java` (문서만), `now-cm/now-cm-webmvc-boot/src/test/java/com/nowone/web/mvc/spring/config/WebMessageBundleContractTest.java` |
| 3 | `now-cm/now-cm-webmvc/src/main/java/com/nowone/web/mvc/cm/http/CmWebMvcRequest.java`, `now-cm/now-cm-webmvc/src/test/java/com/nowone/web/mvc/cm/http/CmWebMvcRequestTest.java`, `now-cm/now-cm-webmvc/build.gradle` (기존 Servlet API의 테스트 스코프 추가가 필요한 경우만) |
| 4 | `now-cm/now-cm-web/src/main/java/com/nowone/web/cm/service/WebScriptCrypto.java`, `now-cm/now-cm-web/src/main/java/com/nowone/web/cm/http/{CmWebExchange,CmWebRequest,CmWebResponse}.java`, `docs/manual/architecture.md` (계약 설명만) |
| 작업 문서 | `aiworks/todos/2026_12/todo_20261206.md`, `aiworks/plans/2026_12/task_m2_206.md`, `aiworks/plans/2026_12/task_m2_206_impl.md`, `aiworks/working/2026_12/task_m2_206_stage{1,2,3,4}.md`, `aiworks/report/2026_12/task_m2_206_report.md` |
| 로컬 상태 | `.scratch/workflow/state/task_github_206.md` (Git 비추적, 커밋 제외) |

`now-inter` 로그인 구현, `now-cm-webui`, 관리자 서버와 실제 배포 구성은 읽기 확인만 한다. 공개 서명·의존성 버전·DB·운영 환경을 변경하지 않는다. Graphify 갱신이 가능한 경우 시각화 없이 실행하고, 파생 출력은 커밋하지 않는다. 그래프 산출물이 추적 파일 변경을 요구하면 별도 범위 결정 전 커밋하지 않는다.

## 6. 검증·롤백·중단

- 구현 전 Worktree에서 `gradlew.bat --offline --console=plain`과 세 대상 모듈의 `build --dry-run`으로 생성·게시·서버 작업의 부재를 확인한다. 그 뒤 모듈별 안전한 기준선 명령, 기존 테스트 건수와 실패 목록, 새 테스트의 정확한 FQCN을 구현계획에 고정한다.
- Stage 담당자는 해당 계약의 집중 검사만 수행한다. 조율 담당자는 최종 상태에서 세 모듈의 변경 테스트, `spotlessJavaCheck`, 필요한 JAR 자원 검사를 병합된 범위로 확인한다. 종료 코드·테스트 결과 XML 및 실제 자원 비교를 근거로 남긴다. `NO-SOURCE` 또는 `SKIPPED`는 새 동작 검증으로 인정하지 않는다.
- 전체 저장소 테스트, GenTest, 통합 관리자 서버 기동·실제 운영 검증은 실행하지 않는다. 실제 브라우저·운영 TLS 또는 키 운영 상태는 로컬 계약 테스트와 구분해 보고한다.
- 신규 실패나 회귀 기준선 초과, 허용 범위 이탈, 미결 설계, 예산 초과, 파괴적 동작, 외부 시스템 연동 필요, 사용자 변경 충돌 발생 시 `hold=BLOCKED`로 기록한다. 미완료 Stage는 커밋하지 않는다. 마지막 검증 성공 Stage 커밋을 롤백 단위로 유지하며 되돌리기 역시 별도 확인 후 수행한다.

## 7. 승인 요청

이 작업은 **Batch 모드**로 진행됩니다. Stage 1~4 까지는 자동 승인되므로, 이 계획서를 승인하시면 해당 범위가 사전 일괄 승인됩니다. 통합(merge·push)과 Issue 종료는 별도 승인 대상입니다.

본 승인 뒤에는 HIGH 절차에 따라 **구현계획서를 작성하고 별도 승인**을 요청한다. 소스 수정·Stage 로컬 커밋은 구현계획 및 해당 작업 승인 후에만 가능하다. Stage 완료 후 최종 결과 승인도 별도다. Batch 사전 일괄 승인을 원하면 `#206 수행계획서 v1을 Stage 1~4 Batch 모드로 승인`과 같이 명시한다.
