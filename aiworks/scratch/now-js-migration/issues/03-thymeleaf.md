# [now-js 2.0][P2] Thymeleaf 전체 화면·본문 조각과 Router 연동

Status: ready-for-agent

[공식 이슈 #392](https://github.com/NowOne/now-msa/issues/392) · [승인된 계획](../REFACTORING.md)

**선행** P1 · **최종 판정** #387 보류

## 1. 화면 구조
기존 MVC와 templates/a2ui를 유지한다. A2uiAdminView의 공통 뷰 변환과 session/access.ts의 /adm/spa/ 제약을 분리한다. 선택된 HR만 GET 전체 문서와 POST frag-content로 연결한다. 기존 ui=a2ui 및 SPA 기본 동작과 기존 권한 검사는 보존한다. application/router.ts의 취소·이탈·정리를 재사용한다.

## 2. 데이터 매핑
부서 oid → hrGroupUser.listWithPage의 groupOid 정확 일치. DEPT와 ENABLED 조건을 유지한다. 등록에는 선택 부서의 groupOid, 수정에는 소속 oid를 사용한다. 사용자 상세 userOid와 직무 jobOid를 구분한다. 하위 부서 집계를 추가하지 않는다.

## 3. 초기 상태 동작
기존 관리자는 첫 루트 조회 1회·0행, 기존 A2UI는 미선택·0회·0행이다. 신규 SPA는 P0 실측과 대조하고 세션 사전 조회와 화면 목록 조회를 구분한다. 선택 해제·재진입도 경로별로 확인한다.

## 4. 선행 데이터 준비
docs/reference/now-js-hr-baseline.md의 격리 시험 데이터로 연구소(deptoid0002)와 직무 joboid05를 확인한다. 일반·제한 계정과 다른 회사 세션을 준비한다.

## 5. 로케일과 번들
ko/en 기존 키와 레이블·접근성 이름을 유지한다. 추가 키는 양쪽에 함께 등록한다. Vite 앱·SPA, 독립 표본과 소비자를 확인한다. 기존 JS 번들 수정은 제외한다.

## 6. 수락 조건
- [ ] 루트와 /nowjs-check에서 직접 진입·새로고침·뒤로 가기·메뉴 왕복을 확인한다. 첫 본문 중복 POST 0건. 기존 JS를 차단해도 연구소 6행, 직무 1행이다.
- [ ] 같은 출처, CSRF, 허용된 화면 ID·버전·단일 루트를 확인한다. 로그인 응답·실행 태그·미등록 모듈·오래된 응답을 장착하지 않는다. 이전 dispose가 새 DOM을 지우지 않는다.
- [ ] 미저장 취소 시 입력 유지, 만료·권한 회수·회사 변경 시 보호 데이터 잔존 0건. 타 업무에 HR 권한이나 전용 사전 조회를 강제하지 않는다. 신규 콘솔 오류 0건.

## 7. 변경 범위와 복원
기존 MVC 뷰 선택과 템플릿·라우터에 한정한다. 새 서버는 만들지 않는다. 신규 URL 필요 여부는 기존 계약 시험 후 별도 기록한다. 실패하면 기존 전체 문서로 복귀한다. DBML·GraphQL 스키마 변경 0건.

## 검증 근거
변경 전후 동일 조건의 결과와 SHA, 실패 재현 방법, 미검증 범위를 기록한다. Node 24.24.0과 pnpm 10.34.10에서 `python -B scripts/worktree.py ui`를 실행한다. 기준 문서는 docs/architecture/now-js.md 및 docs/manual/webui/now-js-migration.md다.
