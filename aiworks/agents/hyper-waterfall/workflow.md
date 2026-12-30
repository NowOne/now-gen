# Hyper-Waterfall 작업 절차

이 문서에서 §로 인용하는 프로젝트 기준은 [AGENTS.md](../../../AGENTS.md)의 절 번호다. 공통 승인 원칙은 §3을 따른다. 산출물을 작성하거나 보관할 때는 [문서 경로와 파일명 규칙](../../manual/document-policy.md)을 참조한다.

<a id="workflow-roles" name="workflow-roles"></a>

## 역할 분리

| 구성 | 책임 |
| --- | --- |
| Hyper-Waterfall | 작업 상태, 산출물, 계획 점검, 단계 검증, 최초·최종 승인 |
| [Skill Router](../../../.agents/skills/skill-router/SKILL.md) | 작업 유형과 위험도를 평가하고, 설치된 스킬의 선택과 적용 순서를 제안 |
| Matt Pocock Skills | 요구사항 분석, 도메인 모델링, 설계, TDD, 디버깅, 코드 리뷰 |
| 프로젝트 Skills | DBML·JPA·GraphQL·보안·아키텍처 등 프로젝트 고유 규칙 |
| [verify](../../../.agents/skills/verify/SKILL.md) | 구현에 참여하지 않은 검증자가 실제 변경과 검사 결과를 근거로 독립 판정 |
| CI/Gradle | 빌드·테스트 등 객관적 품질 확인 |

<a id="entry"></a>

## 착수 또는 재개

[역할](#workflow-roles)에 맞춰 요청 목적 한 행부터 확인한다. 공식 Issue는 [플랫폼·프로젝트·번호와 권한](issue-provider.md)을 확인하고 작업지시자·마일스톤을 대조한다. 공식 대상이 모호하면 식별에 필요한 정보만 묻는다. 번호 없는 내부 작업은 [원본 요청·주제·기준 커밋](workflow-state-manager.md#internal)으로 식별한다.

| 요청 목적 | 다음 행동 |
| --- | --- |
| 조회·검토 | 읽기 전용으로 요청과 변경을 대조하고 검토 결과를 답한 뒤 종료한다. |
| 신규 구현 | [기존 작업](workflow-state-manager.md#resume)은 재개한다. 신규는 AGENTS.md §2·§7에 따라 [최소 변경안](#minimal-change)을 정하고 [위험도](../../../.agents/skills/skill-router/references/risk-policy.md)와 [Tier](#task-tiers)를 판정한다. [예상 파일·소비자 조회](quality.md#planned-scope)로 승인 요청 전에 검사 범위를 정한다. [수락 ID](#acceptance-id)별 기대값·예상 경로·소비자·필수 검사를 Tier·위험도·변경·실행 범위와 함께 최초 승인에 포함한다. 기본 모드는 대화형이다. |
| 재개 | [재개 대상과 승인](workflow-state-manager.md#resume) 및 [검증 대상](workflow-state-manager.md#verification)을 대조하고 [상태 전이표](state-machine.md#transitions)에서 근거가 유효한 지점부터 이어간다. [구형 상태](workflow-state-manager.md#legacy)는 원본과 대조한다. 기존 모드와 승인 범위를 유지한다. |
| 승인·통합 | [승인 대상](workflow-state-manager.md#resume)과 [필수 독립 판정](verification.md#scope)을 대조하고 [검증과 종료](#completion)를 따른다. 최종 승인 후 [상태 전이 조건](state-machine.md#transitions)에 따라 로컬 통합·원격 반영·Issue 종료·정리 권한을 각각 확인한다. |

### 현재 작업에 필요한 절차

| 조건 | 다음 행동 |
| --- | --- |
| Light | [기록 한 건](#light-result)으로 진행한다. Batch 요청은 [Light 전환 기준](batch-mode.md#batch-mode)을 따른다. |
| Standard·Full Batch 요청·재개 | [실행 승인과 재개 모드](batch-mode.md#batch-mode)와 [예산](batch-mode.md#batch-input)을 대조한다. [두 문서](batch-mode.md#batch-documents)와 내부 상태에서 승인 범위와 누적 사용량을 확인한다. |
| 승인 후 최초 준비 | [작업 공간](git-worktree.md)을 준비하고 승인 범위에서 검사 대상과 비교 대상을 정한다. [최초 기준선](quality.md#initial-baseline)을 확보한 뒤 [Tier별 기록](#task-tiers)을 시작한다. |
| 스킬 선택 | 최초 승인 전과 [Tier별 호출 시점](integration-contract.md#router-timing)에 따라 [Skill Router](../../../.agents/skills/skill-router/SKILL.md)를 적용한다. Router가 없으면 그 사실을 기록하고 같은 기준으로 수동 판단한다. 필수 `verify`와 검증자 독립 요건은 유지한다. |
| 구현·단계 종료 | [테스트 우선 구현](#test-first), [영향별 검사](quality.md), [단계 검사](verification.md#stage-check)를 적용한다. 자체 PASS와 해당 독립 판정을 확인하고 커밋을 대조한 뒤 승인 범위에서 이어간다. 실패·권한 부족은 [보류 절차](state-machine.md#holds)를 따른다. |

<a id="minimal-change" name="minimal-change"></a>

### 영향 범위와 최소 변경안

1. 변경안을 정하기 전에 관련 호출 경로를 따라가며 어떤 사용자 동작·호출자·데이터가 영향을 받는지 확인한다.
2. 수락 조건을 충족하고 확인된 위험을 다룰 수 있는 가장 작은 변경안을 기존 코드와 패턴에서 찾아 최초 승인 요청에 짧게 제시한다. 새 모듈·계층·공통 추상화가 필요하면 기존 방식의 한계를 보여주는 코드 경로, 실패 테스트 또는 충족하기 어려운 수락 조건을 함께 제시한다.
3. 검토나 구현 중 위험을 발견하면 근거와 예상 영향을 작업지시자에게 즉시 알린다. 대응이 승인 범위 안이면 기존 승인으로 진행한다. 범위를 넓혀야 할 때만 확대할 내용과 이유를 제시하고 해당 변경에 착수하기 전에 [추가 승인](state-machine.md#holds)을 받는다.

Light는 최소안을 승인 대화에서 제시하고, 확인한 위험과 대응은 [기존 기록 한 건](#light-result)에 담는다.

<a id="task-tiers" name="task-tiers"></a>

## Tier별 실행

계획·구현·테스트·단계 커밋을 포함한 최초 승인과 검증된 결과에 대한 최종 승인을 받는다. 모든 Tier에서 이 두 시점 사이에는 검증을 통과하면 바로 진행한다. 중간 보고에 답장을 요구하거나 검증 통과를 사용자 승인으로 기록하지 않는다.

| 구분 | 위험도와 적용 조건 | 계획 | 구현 단계 | 완료 기록 |
| --- | --- | --- | --- | --- |
| **Light Task** | 한 프로젝트 안에서 한 번에 검증할 수 있는 LOW·MEDIUM [작은 변경](#light-scope) | 생략 | 1단계 | LOW 짧은 기록 또는 MEDIUM 결과보고서 한 건 |
| **Standard Task** | Light 범위를 벗어난 LOW·MEDIUM | 통합계획 | 필요 단위 | 최종 결과보고서 |
| **Full Task** | HIGH·CRITICAL | 설계와 복구를 포함한 통합계획 | 필요 단위 | 최종 결과보고서 |

독립적으로 검증·복구할 수 있는 변경을 한 단계로 잡는다. Standard와 Full도 한 단계로 끝낼 수 있다. 위험도는 검사 강도를 결정한다. 단계 수가 줄어도 승인과 수락 조건, 독립 검증 및 CRITICAL의 지정 위험 검사는 유지한다.

위험도는 한 번 판정하고 변경 영향이 달라질 때만 다시 정한다. Standard·Full의 관리 문서는 [통합계획과 최종 결과보고서](../../manual/document-policy.md#verification-report) 두 건이다. [Batch 제한](batch-mode.md)은 유지한다. CRITICAL은 대화형으로 복구 계획과 권한을 최초 승인에 포함한다. 범위 확대·소스 생성·운영 변경·파괴적 작업·통합·원격 작업은 해당 권한을 별도로 확인한다.

<a id="plan-check"></a>

### 계획 점검

최초 승인에서 확정한 [수락 ID](#acceptance-id)와 범위를 Standard·Full의 통합계획 또는 Light 기록에서 참조한다. 같은 설명을 다시 쓰지 않는다.

1. 실제 기준 커밋과 [최초 기준선](quality.md#initial-baseline)을 승인 당시 예상 경로·소비자·위험도에 대조한다. 차이만 보완한다. 범위 확대는 [추가 승인](state-machine.md#holds) 후 진행한다.
2. 각 ID의 변경 위치와 데이터, 기대값·테스트, 단계 순서와 의존성, 산출물 경로를 확인한다. [회귀 기준선](batch-mode.md#batch-verification)과 단계별 필수 검사, 비교용 회귀, [독립 검증 대상](verification.md#scope)을 확인한다. HIGH 이상은 설계·계약·복구 방법을 검토하고 CRITICAL은 주요 위험 단계를 지정한다.
3. 누락은 범위 안에서 보완한다. 해결할 수 없는 설계 결정이나 권한 부족은 [보류 기준](state-machine.md#holds)을 따른다. Standard·Full은 [상태 전이](state-machine.md), [갱신 절차](workflow-state-manager.md), [상태 템플릿](task-state-template.md)에 따라 근거를 남긴다.

<a id="acceptance-id"></a>

### 수락 조건을 한 번 기록하고 결과까지 추적하기

원문에 있는 ID를 그대로 쓴다. ID가 없으면 최초 제안에서 `AC-01`부터 부여한다. Light는 같은 기록 한 건에 적는다. 아래는 수량 입력 상한을 수정하는 가상 사례다.

| 작성 위치 | 기록 예시 |
|---|---|
| 계획 | AC-01 · 주문 입력에서 10개까지 접수하고 11개부터 거절한다. 수량 검사와 주문 저장 여부를 함께 확인한다 |
| 단계 상태 | AC-01 · 경계값 테스트가 10개에서 실패했다. 수정 후 두 입력 모두 통과했다. 실행 원본과 후보를 연결한다 |
| 최종 보고 | AC-01 · 10개 주문은 한 건 저장됐고 11개 주문은 저장되지 않았다. 경계값 테스트를 연결한다 |

이 예에서 상한값이 접수되도록 비교 연산자를 바꿨다.

```diff
- return quantity < MAX_QUANTITY;
+ return quantity <= MAX_QUANTITY;
```

최초 승인 원문과 버전은 계획 또는 Light 기록에서 연결한다. 단계와 최종 보고는 같은 ID에 실제 결과와 근거를 연결한다. 범위가 달라지면 기존 ID와 이력을 보존하고 변경 이유·추가 승인 근거를 남긴다. 새 조건에는 새 ID를 쓴다. 미검증·제외 조건도 결과에 남기고 사유와 근거를 적는다. 이전 버전의 성공을 새 조건으로 옮기지 않는다.

<a id="light-result" name="light-result"></a>

### Light 위험도별 기록

착수할 때 범위·수락 조건·위험도를 확인하고 [스킬 선택](integration-contract.md#router-timing)으로 필요한 스킬과 검사를 정해 최초 승인을 받는다. 기능 개발·버그 수정에는 [테스트 우선 구현](#test-first)을 적용한다. 수락 조건을 대조하고 [위험도별 최소 검증](../../../.agents/skills/skill-router/references/risk-policy.md)을 수행해 [단계 검사](verification.md#stage-check)를 통과해야 한다. [Light 독립 검증 조건](verification.md#scope)에 해당하면 같은 기록에 독립 판정까지 남긴다. 아래 형식으로 결과를 기록하고 최종 승인을 요청한다.

| 위험도 | 저장할 문서 | 개발자가 확인할 내용 |
| --- | --- | --- |
| LOW | 짧은 기록 1건 | 변경 전후, 확인 방법과 결과, 승인 상태를 각각 한 줄로 쓴다. |
| MEDIUM | 결과보고서 1건 | 영향 범위와 수락 조건, 변경 위치와 동작, 단위 테스트·회귀 검토·코드 리뷰 결과, 남은 위험과 승인 근거를 담는다. [보고서 작성 기준](#report-format)을 따른다. |

두 형식 모두 `aiworks/report/yyyy_mm/task_{milestone}_{issue}_report.md`를 사용한다. 제목에 [작업 식별자](workflow-state-manager.md#internal)와 위험도를 적는다. 작업지시자가 LOW의 상세 보고를 요청하거나 작업 도중 위험도가 MEDIUM으로 바뀌면 같은 파일을 결과보고서 형식으로 보완한다. 승인 범위가 달라지면 재승인을 받고, [Light 적용 범위](#light-scope)를 벗어나면 Tier를 다시 판정한다.

**LOW 기록 예시**

> **gitlab:group/project#126 · LOW · 조회 버튼 문구 수정**
>
> 변경 — 사용자 목록의 검색 버튼 문구를 ‘조히’에서 ‘조회’로 고쳤다.
>
> 확인 — 사용자 목록을 열어 버튼에 ‘조회’가 표시되는 것을 확인했다.
>
> 승인 — 요청자가 문구 수정과 화면 확인을 승인했다. 최종 승인 대기.

Light의 작업 관리 문서는 이 파일 한 건이다. 기능 개발·버그 수정은 이 파일의 검증 항목에 테스트 이름, 수정 전 실제 실패 이유와 수정 후 통과 결과를 함께 적는다. todo·계획서·상태 파일·단계보고서·피드백 문서·별도 Issue 코멘트는 생략한다. 재개할 때 실제 변경과 승인 대화를 대조하고, 피드백·재검증 결과·최종 승인 근거는 기존 파일에 반영한다. Issue·브랜치와 통합·원격 작업에는 공통 승인 기준을 적용한다.

<a id="light-scope" name="light-scope"></a>

### Light 적용 범위

[도메인 지도](../../../GLOSSARY-MAP.md)의 최상위 프로젝트 하나를 경계로 본다. 예를 들어 `now-hr-service-default`와 `now-hr-persistence-jpa`는 모두 `now-hr` 안에 있다. 한 가지 버그 수정·작은 기능 조정·내부 리팩토링과 그 테스트·문서를 같은 프로젝트에서 한 단계로 검증할 수 있으면 Light를 적용한다. 파일 수에는 상한을 두지 않는다.

- **경계 판단** — 수정 대상과 동작 영향이 어디까지 미치는지 확인한다. 기존 공통 API를 그대로 호출하거나 다른 프로젝트의 코드를 읽는 것은 허용된다. 다른 프로젝트의 수정·호환성 조율까지 필요하면 Standard 이상으로 재분류한다. `docs/`의 도메인 문서는 설명하는 프로젝트를 기준으로 판단하며, 결과보고서의 저장 위치는 경계 판단에서 제외한다. 한 주제의 단순 문서 정정도 Light로 처리할 수 있다.
- **Light 제외 조건** — HIGH 이상이거나 빌드 의존성 변경, 복잡한 통합 검증, 불명확한 운영 영향이 있으면 제외한다. Light에 해당하는 MEDIUM 작업은 [위험도별 최소 검증](../../../.agents/skills/skill-router/references/risk-policy.md)의 결과를 같은 결과보고서에 남긴다.

예를 들어 `now-hr`의 조회 오류 한 건을 서비스 구현·JPA 어댑터·회귀 테스트에서 함께 고치고 도메인 내부에서 검증하면 Light다. 같은 수정에 `now-login`의 호출 방식 변경까지 필요하면 프로젝트 경계를 넘는다.

<a id="test-first" name="test-first"></a>

## 기능 개발·버그 수정의 구현 순서

최초 승인 범위에서 검증할 공개 동작과 기대값을 먼저 정한다. 모든 Tier에서 다음 순서를 적용한다.

1. **RED** — 수락 조건 하나를 고르고 입력·기대 결과를 정한다. 운영 코드를 바꾸기 전에 해당 동작을 검증하는 테스트 한 건을 실행한다. 버그를 재현하는 기존 테스트가 있으면 그대로 쓰고, 없으면 작성한다. 지정한 테스트가 예상한 이유로 실패했는지 실제 출력을 확인한다. 처음부터 통과하면 입력과 재현 조건부터 다시 확인한다. 컴파일·환경 오류나 다른 테스트 실패는 RED로 인정하지 않는다.
2. **GREEN** — 해당 동작을 만족하는 최소 변경을 적용한 뒤 같은 테스트를 다시 실행해 통과를 확인한다. 남은 수락 조건도 한 건씩 반복한다.
3. **회귀 검증** — 정상·오류·경계 사례와 영향받는 호출자의 회귀 테스트를 실행한다. 재개할 때는 같은 작업 브랜치의 테스트·코드와 기존 검증 근거를 대조해 마지막으로 확인한 지점부터 이어간다.

문구·문서만 고치면 표시 결과나 링크를 확인한다. 동작을 보존하는 리팩토링은 기존 동작의 통과 기준선을 먼저 확보한다. 신규 엔티티에 필요한 기본 소스 생성은 [DBML·GenTest 승인 절차](../../../docs/now-gen/patterns.md)를 먼저 따른다.

<a id="completion"></a>

## 검증과 종료

- [단계 검사](verification.md#stage-check)와 [위험도별 실행 순서](quality.md)를 적용한다. 독립 검증 여부는 [적용표](verification.md#scope)에서만 결정한다. 병렬 작업 시 파일 담당을 구분한다.
- DBML 변경은 무결성·마이그레이션 영향·롤백을, API 변경은 계약·인가·하위 호환성을 검증한다. 테넌트 검증은 [멀티테넌트 가이드](../../../docs/now-gen/persistence.md)의 단일 스키마 기준을 따른다. Graphify 실행·생략은 §9를 따르고, 출력 정리와 Git 반영 범위는 [코드 탐색 가이드](../../../docs/now-gen/tools.md#lookup)에서 확인한다.
- 자체 PASS와 해당하는 [독립 STAGE PASS](verification.md#scope)를 확인한 뒤 단계 변경과 산출물을 함께 커밋한다. 실제 커밋을 대조하고 다음 단계로 진행한다.
- 실패하면 [수정·재검증](state-machine.md#holds)을 진행한다. Batch는 [예산과 중단 조건](batch-mode.md#batch-stop)도 확인한다.
- [단계별 보고 항목](#stage-report)은 내부 상태로 관리하고 피드백도 같은 곳에 남긴다. Light는 기존 기록 한 건을 사용한다.
- Standard·Full은 모든 단계의 검사와 커밋을 확인한 뒤 LOW를 제외하고 Router의 `VERIFICATION`으로 진입한다. 별도 검증자에게 [전체 누적 변경](verification.md#target)을 맡긴다. FAIL·BLOCKED이면 최종 승인 요청을 보류한다.
- 최종 결과보고서에 자체 검사와 해당하는 [최신 FINAL 판정](workflow-state-manager.md#verification)을 합친다. 결과를 커밋하고 최종 승인을 요청한다. 별도 최종 리뷰를 반복하지 않는다.
- 결과에 [통합 후 핵심 명령](quality.md#integration-smoke)을 연결한다. 최종 승인 이후에는 [통합·종료 전이 조건](state-machine.md#transitions)과 [Worktree 통합·정리 절차](git-worktree.md)를 따른다.

<a id="report-format" name="report-format"></a>

## 보고서 읽기 쉽게 쓰기

첫 문단에서 개발자가 바로 확인할 동작과 남은 제약을 설명한다. 이어서 재현 명령 또는 테스트 링크와 수락 ID별 관찰 결과를 적는다. 긴 해시·실행 환경·원본 목록은 요약 아래에 모은다. 신규 합본의 검사 표는 [검사 요약 미리보기](../../../docs/now-gen/tools.md#quality)로 확인한 뒤 선택해서 적용할 수 있다. 같은 수치는 한 곳에서만 관리하고 검증자는 직접 재실행한 내용과 원본을 대조한 내용을 구분한다.

Light MEDIUM과 Standard·Full의 최종 결과보고서에 다음 기준을 적용한다.

- 복잡한 **흐름과 분기**만 상자와 화살표로 그린다. 짧은 흐름은 텍스트 도식으로, 호출 관계나 분기가 여러 개면 Mermaid로 표현한다. 화살표에는 호출명이나 분기 조건을 쓰고, 도식에서 읽어야 할 핵심을 본문에 한 문장으로 적는다.
- **구현 동작**이 달라졌으면 필요한 경우에만 실제 변경에서 핵심 줄을 골라 언어를 지정한 코드 블록이나 짧은 `diff`로 보여 준다. 원본 파일을 링크하고, 어떤 입력에서 결과가 달라지는지 예를 든다. 여러 입력이나 설정을 비교할 때는 ‘입력 | 변경 전 | 변경 후’ 표를 사용한다.
- **검증 근거**에는 실제 실행한 명령과 관찰한 결과를 적는다. 설명용 예시는 그렇게 표시하고, 검증하지 못한 항목에는 사유를 남긴다. MEDIUM Light에서는 변경을 검토하는 데 필요한 예시만 고른다.

<a id="batch-report" name="batch-report"></a>

**Batch 보고** — [두 문서 기준](batch-mode.md#batch-documents)을 따른다. 단계별 근거와 예산은 내부 상태에 누적하고 최종 보고에는 핵심 결과와 독립 판정을 합친다.

[수락 ID별 작성 예시](#acceptance-id)처럼 계획에서 정한 입력과 실제 저장 결과를 연결한다.

<a id="stage-report" name="stage-report"></a>

## 단계별 보고 형식

상태에는 단계 번호, 판정, 검사 원본 경로, 후보 트리와 커밋 대조 결과, 다음 행동을 남긴다. 변경된 승인 범위, 새 위험·보류 사유, 미실행·재사용 근거는 발생할 때만 추가한다.

파일 목록·브랜치는 Git, 테스트별 명령·환경·결과는 실행 원본, 목표·설계는 통합계획을 참조한다. 자동 원본이 없는 수동 검사와 RED/GREEN은 재현할 근거를 직접 남긴다. 최종 보고서에는 효과와 핵심 수치, 독립 판정과 잔여 위험을 담는다.

신규 이슈에서는 별도 측정이나 비교군 등록을 하지 않는다. Batch 예산과 필수 검사 기록은 유지한다. 개선 효과를 요청받으면 [Git과 보고서 이력](../../../docs/now-gen/tools.md#quality)을 일괄 조회하고, 실제 검사 결과와 재작업 원인은 기존 실행 원본으로 대조한다.

최종 보고에서 [최종 승인과 별도 권한](state-machine.md#approval-evidence)을 구분한다.
