# Knowledge 설계 결정과 검증 이력

2026-11-18 기준의 결정 기록이다. 설계의 적용 범위와 실험 결과는 [Knowledge 명세](../../docs/specs/knowledge/README.md)에서 구분한다.

## 11. 질문·답변 이력

아래는 당시 답변 기록이다. 과거 제안·실행 범위를 현행 모델 계약으로 재사용하지 않는다.

| ID | 질문·선택 요지 | 답변 및 현재 해석 |
| --- | --- | --- |
| Q1 | 첫 범위 | 조직·사람·문서(2026-11-16) |
| Q2 | 원장 | 기존 업무 시스템 유지 |
| Q3 | 문서 원천 | 가상 문서로 먼저 |
| Q4 | 자연인 식별 근거 | 기존 식별자 있음. 종류·불변성·유일성 미확인 |
| Q5 | 식별자 종류 | 로그인 ID 또는 사용자 OID. Person 불변 식별 근거로 확정하지 않음 |
| Q6 | 첫 READ 근거 | 책임 조직 구성원. 전사 기본 정책 아님 |
| Q7 | 소속 종류 | 대표·일반 모두 |
| Q8 | 하위 조직 | 기본 직접 소속만 |
| Q9 | 하위 포함 옵션 | 정책별 설정. 기본 false |
| Q10 | 공동 책임 | 여러 조직 중 하나 충족 |
| Q11 | 금지 충돌 | 명시적 금지 우선 |
| Q12 | 책임 조직 없음 | 해당 정책의 허용 근거 없음 |
| Q13 | 철회 최신성 | 보류. 임의 지연 기준 없음 |
| Q14 | 금지 관리 | 별도 권한을 받은 문서 관리자도 자기 범위에서 가능 |
| Q15 | 관리자 범위 | 문서별 지정. 계층 자동 확대 없음 |
| Q16 | 관리자 지정·해제 주체 | 보류 |
| Q17 | 하위 경로 상태 | 모든 조직·계층 관계의 활성·유효성 필요 |
| Q18 | 설명 공개 | 일반 사용자 요약·별도 감사 권한자 상세 |
| Q19 | 공식 실행 플랫폼 | GitHub. 이후 #117 실행 작업은 별도 과거 증거 |
| Q20 | 초안 범위 | 당시 초안만 유지 선택. 이후 실행 승인은 별도 계획·보고서에 기록 |
| Q21 | Resource | Document·Folder·ApplicationResource 공통 개념 반영(2026-11-18) |
| Q22 | 블록·청크 | Knowledge 타입·관계·정책·확장 후보에서 제외 |
| Q23 | Account | “Knowledge 모델에서 완전 제외. 다른 도메인 서비스에서 처리”. 당시 사용자 입력은 Q24로 갱신 |
| Q24 | 주체 모델 | “Person + Affiliation 으로 적용해줘.” WorkforceUser는 조회 모델 |
| Q25 | 자원 계층 | 메뉴형 단일 부모 구조 추가. 현행 명칭 resource-hierarchy |
| Q26 | 실행 스키마 직접 교체 | 사용자가 schema.tql을 직접 교체하고 이를 기준으로 재작성하도록 지시했으며 Batch 재개를 승인함. 사용자 제공본 + TypeDB 3.15.0 호환 최소 조정이 실행 SSOT. Account 제외·Person+Affiliation·WorkforceUser 조회모델·Resource 3종·Group 분리·oid/start-time/end-time·통합 온톨로지 명칭은 유지 |

후속 확정 사항: DEPT/VR 계층 혼용 금지, 모든 식별 키 oid, 기간 start-time/end-time, 동일 기능은 통합 온톨로지 명칭 사용. 결정되지 않은 운영 규칙을 사용자 답변으로 기록하지 않는다.

## 12. 과거 실행 증거

GitHub [#117](https://github.com/NowOne/now-msa/issues/117) / m100의 실행은 변경 전 모델의 검증이다. 다음 자료는 실제 승인·구현·실행 사실의 원본으로 보존한다.

- [수행계획](../plans/2026_11/task_m100_117.md), [구현계획 v1](../plans/2026_11/task_m100_117_impl.md)·[v2](../plans/2026_11/task_m100_117_impl_v2.md)
- [Stage 1](../working/2026_11/task_m100_117_stage1.md)·[Stage 2](../working/2026_11/task_m100_117_stage2.md)·[Stage 3](../working/2026_11/task_m100_117_stage3.md)·[Stage 4](../working/2026_11/task_m100_117_stage4.md)
- [최종 보고서](../report/2026_11/task_m100_117_report.md), [실행 산출물 안내](../draft/onto/typedb-validation/README.md)

기존 사용자 입력·함수·24개 판단의 실행 결과를 Person·Employment·새 Group/Resource 계층의 결과로 재해석하지 않는다. U/Account 기반 기대값은 과거 기준선이며 재현은 당시 실행 소스·증거를 따른다. 새 가상 데이터 묶음 이름은 PERSON-AFFILIATION-DRAFT이며 snapshot 속성이 아니다. 이 문서의 새 기대값은 실행 결과가 아니다.
