# #329 독립 FINAL 검증 보고서

## 검증 1회차 · FINAL

### 1. 대상과 독립성

- github:NowOne/now-msa [#329](https://github.com/NowOne/now-msa/issues/329), 최초 사용자 BATCH 승인 범위. Full HIGH·30파일·4커밋.
- 브랜치 local/task329, D:/nowworks/wt/task329/now-msa. 기준 090e6a70261d511478dd04080a9756d5e194bc42.
- 구현 미참여 검증자 /root/verify329, 2026-12-19 00:44:34~00:47:08 KST. 고정 Node 24.24.0/pnpm 10.34.10. 검증 전후 HEAD/트리 동일, diff/cached 0, 미추적 파일 없음.

### 2. 수락 조건과 검사

| 범위 | 확인 결과 | 판정 |
| --- | --- | --- |
| M6-01a 허용 필드·관계 | DEF-01·DEF-02 직접 재현 | FAIL |
| M6-01b·02·03a·03b·04 | 실제 선택 JAR HR·Studio·AI 및 기존 M5 경계, 권한, 복원, 390px·초점·ko/en | PASS |
| 프런트엔드 | typecheck, lint, format, Vitest 83/83, app/lib/sample, 독립 소비자 | PASS |
| 실제 JAR | NowJsM6JarTest exit 0, build/329/verify-root/m6.json | PASS |

### 3. 차단 결함

- DEF-01: HR 템플릿 Grid_HrGroupUser.binding.subTitle을 missingField로 바꿔도 valid:true. 서버 DefaultA2uiPageCatalog.validate는 등록 원본의 binding 전체 동일을 요구한다.
- DEF-02: 동일 위젯을 binding.source로 지정하고 filter/edit를 oid:oid로 바꾸면 valid:true. 순환 연결 및 등록 원본 관계 불일치 거부가 필요하다.

결함 후보에서 공식 카탈로그·문서·4종 JAR 회귀·공식 HR/A2UI E2E·assets·독립 qualityFull은 미실행. 제품 변경 뒤 새 FINAL에서 재실행한다.

- 검증 HEAD f10ad3f66ef49d1ff1f3167180f6aa54d0d3ac55 · 트리 ee1065b4e86325d22d1e31ffccd1210d327c72f5
- 판정 FAIL

## 검증 2회차 · FINAL

### 1. 대상과 독립성

- github:NowOne/now-msa [#329](https://github.com/NowOne/now-msa/issues/329), [수행계획](../../plans/2026_12/task_m6_329.md), Full HIGH BATCH 최초 승인 범위.
- 기준 090e6a70261d511478dd04080a9756d5e194bc42, local/task329, D:/nowworks/wt/task329/now-msa. 후보 31파일·5커밋.
- 구현 미참여 검증자 /root/verify329. 시작 2026-12-19 01:00:25.580 KST, 종료 01:12:31.650 KST. Node 24.24.0, pnpm 10.34.10, Java 25, Chrome 159.0.8154.108, Windows, 임시 H2 루프백.
- 검증 시작·종료 HEAD/tree 동일. Git 내용 diff/cached 0·미추적 0·기준 diff --check 0. CRLF 작업본 표기 차이만 존재하며 소스 변경 없음.

### 2. 수락 조건과 설계 검토

| ID | 확인 방법과 실제 결과 | 판정 |
| --- | --- | --- |
| M6-01a | DEF-01 subTitle INVALID_RELATION, DEF-02 source INVALID_RELATION 및 CYCLE, 부분 ops INVALID_ACTION 직접 재현. 공식 정상 템플릿 61/61 및 v1 사본 변환 | PASS |
| M6-01b | 검증 전 실행 차단 및 등록 동작·Surface 종료·재진입 실제 회귀 | PASS |
| M6-02 | 실제 부서 선택, 지연 응답 해제/종료 후 반영 0, 그룹 OID 및 HR 조회·추가/수정/해제·권한 및 복구·계정 보존 | PASS |
| M6-03a | 실제 두 편집기 충돌 초안 보존, 게시본 유지, 미리보기 6명·쓰기 0 | PASS |
| M6-03b | 이전 Revision 복원 4, 이전 실행기 6명, 비호환 구성 차단·무권한 게시 403 | PASS |
| M6-04 | 모델 대역 교정 1회·읽기 미리보기 6명, 선택 설치·재설치/종료 지연 반영 0, 업무 쓰기·자동 게시 0, 선택 청크, 명시 해제 | PASS |

### 3. 실제 독립 검사 및 회귀

| 검사 | 종료·실행 수 | 근거 |
| --- | --- | --- |
| pnpm typecheck/lint/format:check/test/build/build:sample/test:consumer | 7/7 exit 0, Vitest 84/84, 13파일 | 독립 재실행 |
| node scripts/export-a2ui-catalog.mjs --check 및 등록 문서 | 0, 61/61 | 직접 검증 |
| python -B scripts/check-docs.py | 0, 233페이지·7,628링크, 오류 0 | 독립 재실행 |
| NowJsM6JarTest (선택-v2, M5_STAGE=3·M6_STUDIO=true·M6_AI=true) | 0, 실제 1/1 | build/329/verify2-root/m6.json |
| NowJsViteJarTest 4종 (선택 root/nonroot·기본·표본) | 각 0, 4/4 | build/329/{verify2-selection-root,verify2-selection-app,verify2-restore-base,verify2-restore-sample}/jar.json |
| python -B project-test e2e hr --offline | 0, 1/1 | build/test-evidence/20261219-010231-7fd4400c/summary.json |
| python -B project-test e2e a2ui --offline | 0, 1/1(61개 화면) | build/test-evidence/20261219-010305-3e479452/summary.json |
| assets.py (final-selection-v2·기본·표본·이전 #328 base) | 0, 535/4/4 | build/329/verify2-assets.json |
| 동일 옵션 qualityFull -Pdomain=all --console=plain --continue --max-workers=4 --no-build-cache -x :now-cm:now-cm-webui:minifyJS --offline | 0, 1128/1128 (실패·건너뜀·누락 0) | 모듈 build/test-results/qualitySample/TEST-*.xml, observe.execute 108334ms |

최초 기준선과 독립 검증의 테스트 ID·상태·모듈·실패 맵 정확히 일치. 누적 FINAL 2026-12-19_00-59-40_final/evidence.json의 full1/full2 1128씩과 contracts 14, boundaries 10, probes 68, Python 85 및 trend PASS 대조. 비루트 로그인 favicon 404 1건 기존 기준선 일치, 앱 자원·실행 신규 오류 0.

### 4. 결함 및 범위

DEF-01 및 DEF-02 수정 확인. 필수 미검증 항목과 신규 차단 결함 0. 외부 실제 모델 평가와 Vite 번들 크기 안내는 후속 평가 범위이며 이번 모델 대역·선택 설치 및 실행 회귀는 통과했다.

- 검증 HEAD d7a768bae38106c2f72d81eb91d82f514e6a002a · 트리 b8b6a32334aed841cc423c18b962d772a082d1bd
- 판정 PASS

작업지시자 최종 승인 대기.
