# #331 M8 1단계 HR 확대 및 FLM 통합 기준 복구

작업지시자의 BATCH, FLM 최신 local/devel 두 차례 병합, 일반 소속 정책(orgYn=N), 문서 처리 모델 분리 승인을 적용했다. 현재 기준 62424eaee323312901bfbf1508786c8dfb2ca43a의 전체 회귀 1,128/1,128 PASS. FLM 서버 기동을 가로막던 두 미등록 Bean의 선행 수정은 local/devel 병합으로 해소했다.

## HR 변경과 검증

- 기존 부서 사용자에 그룹 사용자·가상 그룹 사용자와 사용자·부서·그룹·가상 그룹의 선택 화면을 연결했다. 전체 그룹은 활성 유형 전체, DEPT/VG는 서버 조건을 고정한다. 선택 해제·세션 재확인·화면 이동의 수명은 M7 및 #334 기반이다.
- 기존 그룹 등록의 숨겨진 Y를 승인 정책 N으로 분리하고 대표 소속 해제 요청을 차단했다. 그룹/VG에서 직무를 숨기고 메모 변경 시 OID와 메모만 전송한다. 실제 VG 관계 e2eLink10의 직무·대표 구분 보존을 확인했다.
- 그룹 이동은 동일 유형·활성 부모·비순환 조건을 검사하고 불명확 응답을 실제 OID로 읽어 확인한다. 그룹 이름·메모의 부분 변경과 유형·부모·상태 보존, 사용자 메모의 부분 변경과 계정 식별자·상태·현재 소속/대표 여부 보존을 검사한다.
- RED/GREEN 근거 build/331/hr-group-red.log, hr-protected-red.log, hr-note-red.log, hr-route-red.log, hr-move-red.log, hr-group-edit-red.log. 최종 단위 118건 PASS, typecheck·lint·format·build·표본·소비자 및 #334 Chrome 모의 응답 26건 PASS.
- 실제 JAR의 격리 H2에서 전체 그룹 4개/VG 2개와 관계 한 건, 이동 전후 소속 e2eLink7 보존, 사용자 e2eMember4의 대표 부서·일반 VG 및 ACTIVE 상태 유지 확인. 변경은 합성 fixture에서만 수행한다. 실제 root/비루트의 선택 화면과 기본 복귀에 필요한 URL 경로를 대조하며, 비루트 기본 JS 404 및 시험의 절대 href 오입력은 별도로 수정 후 재검증했다.
- FLM 활성 DBML 5개 모델, 후속 설계 6개와 관계 보존, 개발 문서 참조 정합화. 문서 검사 오류 0, 카탈로그 검사 PASS. Graphify 갱신은 구문 추출 경고와 실제 파일 확인을 기록한다.
- HR의 메모·그룹명 및 일반 소속/이동 범위를 선택 화면 대응으로 검증하고, 기존 업무 화면의 다른 전문 편집 기능은 기본 화면에서 접근할 수 있다. 운영 데이터 변경, 외부 SSO 실서버 검증은 수행하지 않았다.

단계 검사와 최종 후보 고정 후 판정을 추가한다.

- 최신 루트/비루트 선택 JAR 2/2 PASS: build/331/hr-name-root/jar.json, build/331/hr-name-case/jar.json. 메뉴 POST까지 화면별 증명 및 필드 조건을 대조했다. #334 회귀 26/26에 더해 최종 변경 후 단위 118/118 PASS. 문서 234페이지·7,681링크·오류 0.

## 단계 판정

전체 도메인 waterfall stage PASS. 실행 13:48:53, 후보 트리 814b6f40df69462657edf7a31b18b476cd3c7708, 근거 aiworks/quiality/2026-12-19/hyper-waterfall/13-14-31_all/2026-12-19_13-48-53_stage/evidence.json. Quick·gate·boundaries·architecture 모두 PASS. 최종 사용자 승인 및 독립 FINAL 대기.
