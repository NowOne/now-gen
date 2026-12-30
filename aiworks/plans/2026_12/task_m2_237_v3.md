---
provider: github
project: NowOne/now-msa
issue: 237
milestone: m2
milestone_title: V1.0.0
version: 3
mode: BATCH
batch:
  approved_stages: 5
  scope: 'aiworks/plans/2026_12/task_m2_237_impl_v2.md §2 및 기존 구현계획 §3'
  budget:
    max_files: 70
    max_commits: 6
  forbidden: '운영 DDL·데이터 마이그레이션·push·merge·Issue 변경·버전 변경·범위 밖 포맷'
risk: HIGH
status: TASK_PLAN_APPROVED
---

# #237 수행계획 v3 — 일반 외부회원 분류 보완

## 1. 확정 정책·승인 경계

- 사용자 `일반`은 직전 질문의 **일반 외부회원** 선택으로 확인했다. 임직원·계약직·시스템 계정으로 분류하지 않는다.
- 기존 [v2](task_m2_237_v2.md) 및 [구현계획 v1](task_m2_237_impl.md)의 나머지 범위·비범위는 유지한다.
- Stage 1~4는 커밋 완료했다. Stage 5는 실제 HR 검증기가 기존 STAFF를 거부해 중단한 상태다.
- 일반회원 정책과 기존 허용 목록 밖 공통 enum 및 HR 검증기/회귀 테스트의 최소 범위 확대는 사용자 `승인`으로 확인했다. 승인 대상은 본 v3·구현계획 v2와 남은 Stage 5 Batch 재개다.

## 2. 용어·영향 근거

- `docs/db/dbml/hr.dbml:161`은 일반 외부 구분 `EXTERNAL`을 이미 표기한다. VARCHAR(20)이며 별도의 enum CHECK 제약은 확인되지 않았다.
- 실제 `UserDivisionType`은 EMPLOYEE/CONTRACTOR/SYSTEM만 있고 STAFF는 없다. `HrUserValidator`는 valueOf 검증으로 STAFF를 거부한다.
- `docs/specs/now-hr/GLOSSARY.md`와 ADR 0004에서 CONTRACTOR는 계약직/협력자다. 일반 외부회원의 대체 분류로 사용하지 않는다.
- canonical 코드 `EXTERNAL`을 기존 enum의 **끝에 추가**해 기존 값과 순서를 유지한다. 회원가입은 EXTERNAL/ACTIVE로 생성한다.
- 기존 INIT 허용 대상은 EMPLOYEE/CONTRACTOR뿐이다. SYSTEM 제한을 보존하고 EXTERNAL도 INIT을 거부해 기존 정책을 확장 과정에서 느슨하게 만들지 않는다. 신규 입사·일반회원 승인 대기 절차는 만들지 않는다.
- division 자체가 ADMIN/SYSTEM 권한을 부여하는 코드는 확인되지 않았다. 기존 일반 UserInfo 변환은 USER 역할을 사용한다. 통합 테스트에서 일반 분류와 시스템 부서/관리자 경로 미사용을 확인한다.
- GraphQL division은 String이므로 스키마 변경 불필요, GenTest 재생성 불필요. 기존 저장값·STAFF 레코드는 자동 변환하지 않는다.
- HR 관리자 UI에는 기존 별도 STAFF/PARTNER/GUEST/OTHER 목록 불일치가 남아 있다. 이번 SNS 가입/로그인 수정은 이 목록·번들·스타일을 변경하지 않으며 별도 후속 사항으로 명시한다.

## 3. 최소 수정과 수락 조건

정확한 파일 범위는 [구현계획 v2](task_m2_237_impl_v2.md)에 한정한다.

1. 공통 enum에 EXTERNAL 추가, SNS 신규 회원의 STAFF를 EXTERNAL로 수정.
2. 기존 INIT 제한 정책 보존 및 HR 검증기 회귀 테스트.
3. 실제 제품 검증기·JPA 경로로 EXTERNAL/ACTIVE 가입 성공과 저장값·암호화·late 충돌 롤백·unique 경쟁을 검증. 검증기/조회 결과를 대역으로 바꾸어 통과시키지 않는다.
4. 기존 SNS 138건 및 소비자 61건의 유효 증거를 유지하고 관련 변경 후 필요한 범위를 재검증한다. 중복 실행 횟수를 고유 테스트 수에 합산하지 않는다.
5. 최종 정착 검사·Graphify·리뷰·운영 문서·최종 보고 및 로컬 Stage 5 커밋까지 진행한다. 신규 실패·새 미결 결정·범위 초과 시 중단한다.

## 4. 승인 요청

**Batch 모드 — 남은 Stage 5 자동 진행 승인 요청**이다.

수행계획 v3·구현계획 v2 및 명시한 공통/HR 최소 수정, 관련 테스트, 최종 검증·보고·로컬 커밋을 사용자 `승인`으로 사전 일괄 승인받았다. 기존 파일 70개/커밋 6개 상한을 유지하며 시간 제한은 추가하지 않는다. 최종 결과 승인·통합·push·Issue 종료는 여전히 별도다.
