# [now-js 2.0][P4] 신규 화면의 기존 WebUI JavaScript 의존성 제거

Status: ready-for-agent

[공식 이슈 #394](https://github.com/NowOne/now-msa/issues/394) · [승인된 계획](../REFACTORING.md)

**선행** P2 · **최종 판정** #387 보류

templates/a2ui/admin.html·test.html과 fragments/a2uilayout.html의 신규 실행 경로에서 기존 admin.js, nowJS.pageData, page-js-path, 기존 전역·모달 의존을 제거한다. 구 화면은 유지하고 양쪽을 전환할 때 전체 문서를 교체한다.

- domains/ui25d/scene-adapter.ts의 기존 base/ui25d/ai 경로와 렌더러 HTML 전달을 대체한다. spa/tools.ts의 WebJar Uppy를 버전 고정한 JS·CSS로 제공한다.
- [ ] 관리자 빌드와 브라우저 요청을 함께 대조한다. 신규 경로에서 기존 base JS·외부 WebJar JS 요청 및 기존 전역 접근 0건.
- [ ] 기존 JS 차단 상태에서 업로드 성공·취소·실패 재시도, 장면 실행·정리, 모달, A2UI 게시·재진입을 확인한다. 미지원 기능은 HOLD로 분리한다.
- [ ] 기존 관리자 경로 회귀와 사용자 입력의 텍스트 처리를 검사한다. 임의 HTML·스크립트 실행 0건.

## 변경 범위와 복원
신규 레이아웃·자산·어댑터와 의존성에 한정한다. 기존 WebUI 자산의 일괄 삭제와 서버 API 변경은 제외한다. 복원 시 기존 실행기로 전체 이동한다. DBML·GraphQL 스키마 변경 0건.

## 검증 근거
변경 전후 동일 조건의 결과와 SHA, 실패 재현 방법, 미검증 범위를 기록한다. Node 24.24.0과 pnpm 10.34.10에서 `python -B scripts/worktree.py ui`를 실행한다. 기준 문서는 docs/architecture/now-js.md 및 docs/manual/webui/now-js-migration.md다.
