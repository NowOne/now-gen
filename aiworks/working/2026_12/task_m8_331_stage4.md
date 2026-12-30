# #331 M8 4단계 회사·Client·로그인

- 신규 선택 앱 회사·현재 회사·회사 그룹·회사 스키마·Client·로그인 설정·계정·이력·접속·외부계정 10개 화면을 연결했다. 기존 메뉴·템플릿 및 기존 Handlebars 분기를 유지한다.
- 로그인 증명으로 현재 회사를 고정한다. 현재 회사 상세에 과거 회사 OID 직접 접근을 거부하고, 회사별 Client·스키마·로그인 상세 및 관계의 compOid를 서버 요청 및 응답에서 대조한다. 전사 관리자 회사 목록 및 회사 그룹의 기존 조회 범위를 유지한다.
- 로그인/Client 조회 계약에서 비밀번호·salt·세션·토큰·Client secret·로그인 파라미터·설정 비밀값을 제외했다. Client 이름과 URI·계정 연결 정책은 명시적으로 선택한 항목만 수정하며 재조회로 확인한다. 기존 계정을 연결하고 신규 계정 또는 비밀번호를 만들지 않는다.
- Typecheck 및 124/124 Vitest PASS. 회사 전환 후 이전 회사의 상세 경계 및 타회사 응답 거부, 비밀값 조회 계약 부재 검사 포함. `build/331/company-jar-first/jar.json` 10개 화면과 Client 이름 변경 및 원복 PASS. `build/331/company-jar-links/jar.json` 격리 Client URI·기존 계정 연동 및 해제·원복 2/2 PASS.
- URI·IP 검사는 현재 기존 서버 `DefaultClientCheckInterService.checkClient`에서 주석 분기만 있다. 사용자 지시 “기존 서버 범위를 유지하고 별도 후속 이슈로 등록, M8 UI 검증 계속”에 따라 [#336](https://github.com/NowOne/now-msa/issues/336)으로 이관했다. UI 링크 저장·원복은 검증했으며 URI/IP 서버 거부 정책은 후속 이슈에서 검증한다.
- 다음 M8-04c 제품 동기화 실행기는 사용자 승인으로 [#337](https://github.com/NowOne/now-msa/issues/337)에 후속 등록한다. 시험 전용 Sync 조회를 제품 실행과 구분한다. 회사 격리 공식 tenant 브라우저 E2E 1/1 PASS (`build/test-evidence/20261219-154655-f69b3038/summary.json`), 전체 누적 품질 검사 PASS.

- 최종 frontend typecheck·lint·format·Vitest 124/124 PASS. 문서 234페이지·7664링크 오류 0.

- Stage PASS, 후보 b97acf40bdf992ed7b52e3118e5b6b6b19db15ba 및 근거 `aiworks/quiality/2026-12-19/hyper-waterfall/13-14-31_all/2026-12-19_15-50-55_stage/evidence.json`. 사용자 승인 #336 후속 정책 분리 후 M8-03 수락 완료.
