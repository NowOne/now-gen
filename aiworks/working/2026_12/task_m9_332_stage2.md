# #332 M9 Stage 2 — 일반 파일 조회와 권한 회수 (Full HIGH, BATCH)

기준 Stage 1 c2cf89593. Telegram 765ec5ee-150a-44f7-bb1d-8d96e23cbf53의 미디어 연결 보류·독립 M9 계속 결정을 반영했다. M9-01b의 다중 관계 확정/미디어 계약은 BLOCKED, M9-01c 독립 일반 파일 조회와 권한 회수는 실제 JAR로 확인했다. 기존 CMS 업무에서 FLM 연결이 확정되는 것은 후속 계약이 필요하다.

- 선택 화면 `/adm/flm-file-manager?nowJsApp=true`, 지연 로드 `domains/flm/file-manager.ts`, HTTP `FileHttpBrowseController`의 폴더/목록/상세. 로그인·ADMIN·메뉴 접근과 대상 폴더 소유 조건을 서버에서 재검사한다. 표시용 OID와 버전/크기/내용 유형만 반환한다. 페이지 복귀 시 폴더·목록·상세를 재검사한다.
- 권한 정책은 검증 가능한 소유자 기준이다. 공유/업무별 미디어 권한, 확정 첨부 해제·물리 보존은 미디어 연결 보류에 포함한다. 기존 FLM GraphQL의 별도 관리자 조회 계약은 유지한다.
- RED: FileHttpConfigurationTest에서 새 표시용 목록 정책 미연결, GREEN: 현재 권한 있는 폴더 및 목록 허용·다른 폴더 거부. now-js 130/130과 타입검사 PASS, Java 정책·기존 TEMP 계약 PASS.
- `build/332/stage2-jar-2/jar.json`: 9개 PASS. 실제 FLM 일반 업로드는 논리 ID·항목 ID·버전 1, 폴더→목록→상세와 원본 바이트 일치. 소유자를 다른 회사 사용자로 변경한 뒤 기존 원본·view·thumb·meta·list 5 URL 403, 폴더 목록 누락, 열린 화면의 재검사 후 링크 제거를 확인했다. 소유권 복구 뒤 원래 파일 접근 및 보존. 격리 H2 항목 총 2(임시 취소 1), 정규 물리 파일 1로 복구 확인. 최초 probe의 select option 대기가 visible 조건에서 실패해 attached 검사로 정정한 뒤 재실행 PASS.
- 원본 `admin.flm.fileitem.js`는 ShareGroup 선언, `admin.flm.attach.js`는 FlmFileItem 모달을 사용함을 확인했다. 실제 `flmFileItem.get(itemOid)`은 저장한 fileOid/버전 1을 반환했다. `admin.flm.fileasset.js` 는 FlmFileAsset, `admin.flm.file.js` 는 FlmFile이다. 기존 관리자 독립 화면과 미디어 연결의 재구성은 사용자 보류이므로 이식 대상으로 집계하지 않는다. 기존 원본 JS 보존.

사용 스킬: Hyper-Waterfall, Skill Router, Java 코딩 표준과 테스트 우선, now-js TypeScript 기준. 단계 품질 및 후보 대조 후 미디어 없는 CMS 원문 편집을 진행한다.

## 단계 품질

고정 검사 후보 `0b4fe4a5bb6930e93a6d25759e82ab77a1d854e7`. 전체 도메인 quality quick/gate/boundaries/architecture PASS, 로컬 `aiworks/quiality/2026-12-19/hyper-waterfall/18-00-04_all/2026-12-19_18-55-32_stage/evidence.json`. Graphify 증분 PASS 54,917 노드, 140,677 edges, 1,982 communities. 검사 후 이 결과 기록만 추가했다. 단계 자체 PASS(승인된 독립 M9-01c 범위), M9-01b BLOCKED 유지.
