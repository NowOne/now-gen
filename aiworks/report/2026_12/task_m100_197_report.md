# 최종 결과보고서 — 검색 인자 계약·상태별 배치 분리 (#197)

> **검증 완료 / 최종 승인 대기.** 테스트39/39·관련 build·포맷·독립 검토·Graphify 갱신을 완료했다. 운영 검증·통합·Issue 종료를 완료했다고 주장하지 않는다.

## 1. 식별·승인

- Issue [github:NowOne/now-msa#197](https://github.com/NowOne/now-msa/issues/197), 상위 #194, `V1.0.0`·문서 `m100`, `local/task197`.
- 기준 `9bbd417acc86d50c388d90e960f74b15f5a5b50b`, Worktree `D:/now_works/wt/task197/now-msa`.
- 수행계획 D1/D2에 사용자 “승인”, 별도 구현계획에 **“구현계획 v1을 batch 모드로 승인”**.
- 자동 승인 대상 Stage: **1·2·3**. 각 단계 검증·범위·보고·로컬 커밋 확인을 조건으로 사전 일괄 승인 처리한다. 개별 구현 Stage 직접 승인은0개다. Graphify 재개는 사용자 직접 승인 이력으로 따로 기록했다.
- Batch 실행 시작20:25:31+09:00. 예산120분·30파일·6커밋을 초기화하지 않았다.
- 선택 Skill: Hyper-Waterfall·Skill Router(승인/분류), Verification Planning(실제 입력/배치 증거), Java Coding Standards(작성·검토).

## 2. 구현 결과

### GC-02

- 선택형 searchParam 생략/null/기본값뿐인 빈 입력을 공통 컨트롤러에서 제한된 첫 페이지로 정규화했다.
- needPage=true·page0·size10·isAllfalse이며 단순 빈 객체 변환으로 비페이징 조회를 새로 허용하지 않는다.
- 기존 필수 조건·비어 있지 않은 입력·count 위임은 보존했다. 호출자의 페이징 값을 변경하지 않는다.
- 실제 annotation 매핑/인자 바인딩에서 list/listWithPage/count에 전달되는 SearchParam과 응답을 검증했다.

### GC-05

- groupMeta DataLoader의 내부 key에 부모와 상태를 함께 담았다. 원래 요청 context의 최초 상태를 공유하지 않는다.
- null을 포함해 상태별로 기존 helper를 호출하고 해당 그룹만 결과를 공유한다.
- 같은 부모·상태 별칭은1회, 여러 부모·같은 상태는IN1회, 서로 다른 상태는독립 조회다.
- 기존 helper의 청크·요청 컨텍스트 캡처/worker 재바인딩·공개 API는 변경하지 않았다.

운영 변경은2Java뿐이며, 테스트3Java 및 테스트 런타임 spring-web2파일이 추가 범위다. 인가·SDL·JPA·DTO·생성기·템플릿·운영 설정은 바꾸지 않았다.

## 3. 객관적 검증·이력

| 단계 | 결과 | 커밋·증거 |
| --- | --- | --- |
| 기준선 | 공통24/24 | task197-baseline-* |
| Stage1 | 공통35/35, 포맷0 | `1e5b08d89`, [보고서](../../working/2026_12/task_m100_197_stage1.md) |
| Stage2 | HR4/4, 포맷0 | `aac1e034c`, [보고서](../../working/2026_12/task_m100_197_stage2.md) |
| Stage3 | 관련2모듈build0, 실제XML 합계39/39, 독립 차단지적0, Graphify 최종 종료0 | [완료보고서](../../working/2026_12/task_m100_197_stage3.md), 본 보고와 동일 커밋 |

- 최종 명령: `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:build :now-hr:now-hr-graphql-service-default-controller:build`, 종료0.
- 37 tasks 중4 executed·33 UP-TO-DATE. 공통 test/포맷은 입력 불변으로 재사용, HR test는 다시 실행했다.
- 로그/XML 경로는 각 단계 보고서에 명시했다. 최종 부모 집계는 `.scratch/workflow/task197-stage3-parent-check.log`.
- Stage1 리뷰의 테스트SDL isOr 불일치는 같은 담당이 실제 공통 SDL에 맞춰 제거한 뒤35/35로 재검증했다. 테스트를 약화하거나 생산 계약을 바꾸지 않았다.

## 4. 미검증·남은 제약

- 기존 isAll/JavaBean all 바인딩 이름 차이는 수정하지 않았다. isAll=true의 **타입화 입력 변환** 보존까지만 확인했으며 GraphQL 종단 간 지원을 보장하지 않는다.
- 서비스는 대역이며 실제 DB 행 제한·운영 데이터·권한·외부 HTTP·전체 서버·schema 전환 검증은 하지 않았다.
- 요청 컨텍스트 분리는 순차 두 요청에서 확인했다. 동시 부하/장시간 캐시 스트레스는 수행하지 않았다.
- source-generation 안전 규칙을 지켰고 GenTest·운영 DDL·Issue 변경·merge/push는 실행하지 않았다.

## 5. 최종 게이트

- 최초 중단 시각20:43:17+09:00. 로그 `.scratch/workflow/task197-stage3-graphify.log`는3463/3463 AST 처리와 경고까지이며 종료143이었다. 성공으로 간주하지 않고 사용자 승인 전 재시도/커밋하지 않았다.
- 경고는 SQL 파서 미설치17파일·구문 오류180파일·심볼 없음236파일이다. 이번 범위에서 의존성을 설치하거나 파일을 고치지 않았다.
- 실패는 기능 테스트가 아니라 Graphify의 도구 제한시간 종료다. 구현 소스는 Stage2 이후 변경하지 않았다.
- 사용자 **“승인”** 뒤 도구 제한600초로 같은 명령을 재실행했다. `.scratch/workflow/task197-stage3-graphify-resume.log` 최종 종료0, **41779노드·99333관계·2180커뮤니티**를 갱신했다.
- 부모가 실제 graph.json·GRAPH_REPORT.md와 HTML 미생성을 확인했다. graphify-out은 미추적/ignored이며 커밋에 추가하지 않았다. 그래프 경고는 미해결로 유지한다.
- 최종20:57:49+09:00 확인 시 기존7소스/구성의 변경 없이 검증 근거가 유효하다. 실행 시작20:25:31 대비 예산 이내이며 로컬 Stage 커밋3개로 정리한다.
- **현재 요청은 최종 결과 승인**이다. 통합·push·Issue 종료·Worktree/브랜치 삭제는 계속 별도 승인 대상이다.
