# [now-js 2.0][P1] HR 부서 사용자 화면의 HTML·CSS·TypeScript 분리

Status: ready-for-agent

[공식 이슈 #391](https://github.com/NowOne/now-msa/issues/391) · [승인된 계획](../REFACTORING.md)

**선행** P0 · **최종 판정** #387 보류

## 1. 화면 구조
부서 선택과 사용자 목록, 검색, 사용자 선택 및 소속 편집 대화상자가 대상이다. src/main.ts, domains/hr/{user-picker,membership-editor}.ts의 고정 구조를 HTML로 옮긴다. src/department-users.html 재사용을 먼저 검토하고 독립 표본과 서버 화면의 구조 원본을 중복 편집하지 않는다. 표현은 CSS, 이벤트·검증·상태는 TS로 분리한다.

## 2. 데이터 매핑
부서 oid → hrGroupUser.listWithPage의 groupOid 정확 일치. DEPT와 ENABLED 조건을 유지한다. 등록에는 선택 부서의 groupOid, 수정에는 소속 oid를 사용한다. 사용자 상세 userOid와 직무 jobOid를 구분한다. 하위 부서 집계를 추가하지 않는다.

## 3. 초기 상태 동작
기존 관리자는 첫 루트 조회 1회·0행, 기존 A2UI는 미선택·0회·0행이다. 신규 SPA는 P0 실측과 대조하고 세션 사전 조회와 화면 목록 조회를 구분한다. 선택 해제·재진입도 경로별로 확인한다.

## 4. 선행 데이터 준비
docs/reference/now-js-hr-baseline.md의 격리 시험 데이터로 연구소(deptoid0002)와 직무 joboid05를 확인한다. 일반·제한 계정과 다른 회사 세션을 준비한다.

## 5. 로케일과 번들
ko/en 기존 키와 레이블·접근성 이름을 유지한다. 추가 키는 양쪽에 함께 등록한다. Vite 앱·SPA, 독립 표본과 소비자를 확인한다. 기존 JS 번들 수정은 제외한다.

## 6. 수락 조건
- [ ] 연구소 6행 → 직무 필터 1행 → 미일치 0행. 사용자 선택·취소·소속 저장·재조회에서 관계 ID가 일치한다.
- [ ] 취소 후 초점 복귀, 저장 요청 1회, 읽기 전용 제어 유지. 새 콘솔 오류 0건.
- [ ] 시범 대상 고정 마크업 문자열과 고정 스타일 직접 대입 0건. 표본과 공개 소비 검사를 통과한다.

## 7. 변경 범위와 복원
서버 코드·라우팅 변경 0건. 신규 템플릿 선택을 해제하면 기존 화면으로 복귀한다. 서버 연결은 P2에서 다룬다. DBML·GraphQL 스키마 변경 0건.

## 검증 근거
변경 전후 동일 조건의 결과와 SHA, 실패 재현 방법, 미검증 범위를 기록한다. Node 24.24.0과 pnpm 10.34.10에서 `python -B scripts/worktree.py ui`를 실행한다. 기준 문서는 docs/architecture/now-js.md 및 docs/manual/webui/now-js-migration.md다.
