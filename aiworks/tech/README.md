# 기술 조사와 검증 자료

조사 시점의 가설과 실험 조건을 볼 때 사용한다. 현재 동작은 [모듈별 소스와 테스트](../../docs/now-gen/ref/index.md), 반영 결과는 [작업 기록](../records/README.md)에서 확인한다.

| 주제 | 조사 자료 |
|---|---|
| 전체 구성 | [초기 구조](project_macro_overview_20260626.md) · [생성 결과 분석](ai_anal.md) · [테넌트와 Hibernate](multi_tenant_hibernate_config_issue.md) |
| 공통 라이브러리 | [GraphQL](now-cm-graphql-refactoring-analysis_20261006.md) · [HTTP](now-cm-http-client-refactoring-analysis_20261007.md) · [WebMVC](now-cm-webmvc-refactoring-analysis_20261007.md) · [SNS](now-cm-sns-refactoring-analysis_20261009.md) |
| 암호와 인증 | [기존 암호 모듈](bds-cm-crypto-refactoring-analysis_20261004.md) · [인증서](now-cm-security-cert-bc-refactoring-analysis_20261007.md) · [관리자 비밀번호 변경](login_admin_change_password_flow_review_20261125.md) |
| 업무 모델 | [인사 모델](now_hr_layered_to_rich_domain_analysis_20261006.md) · [권한 격차 분석](now_am_authority_permission_gap_refactor_analysis.md) |
| CMS | [이전 설계 결정](cms_previous_design_decisions.md) · [#85 분류 데이터 전환](task_m100_85_data_transition.md) |
| 이력과 이벤트 | [#184 리스너 검증](2026_12/task_m100_184_feasibility.md) · [#192 필드 분류](2026_12/task_m100_192_field_sensitivity.md) · [후속 검증 계획](2026_12/task_m100_192_followup_verification_plan.md) |
| 지식 모델 | [#117 설계 이력](knowledge-design-history-117.md) · [Account/U 실행 결과](knowledge-account-validation-117.md) · [실험 자료](../draft/README.md) |
| 파일·문서 처리 | [파일 처리 메모](file관련.txt) · [NCF 격차 분석](content_flow/10-ncf-implementation-roadmap-gap-analysis-v1.0.md) · [당시 우선순위](content_flow/ncf-next-work-priority-roadmap.md) |

## #59 문서 블록 처리 조사 과정

[구조 분석](task_m100_59_analysis.md) → [기준선](task_m100_59_baseline.md) → [청커](task_m100_59_chunker.md) → [저장 코덱](task_m100_59_codec.md) → [처리 과정](task_m100_59_pipeline.md) → [검증](task_m100_59_final_verification.md) → [결과보고서](../report/archives/task_m100_59_report.md)

[도메인별 분석](../analysis/README.md) · [현재 문서와 보관본 구분](../../docs/now-gen/maintenance.md) · [작업 공간](../README.md)
