# #407 HTTP 업로더 단순화 결과

관리자 서버에서 별도 파일 프로필 없이 일반 파일과 임시 첨부를 업로드할 수 있다. 이전 활성화 가드·설정 클래스와 명명 빈 연결을 제거했다. [#407](https://github.com/NowOne/now-msa/issues/407), [계획 v1](../../plans/2026_12/task_m0_407.md), 구현 커밋 `a1795542fa185859b88b2734f70b86347a5e8ce5`를 기준으로 검증했으며, 작업지시자의 최종 승인과 별도 통합 승인에 따라 `local/devel`에 통합했다.

## 변경과 수락 결과

| ID | 결과 |
|---|---|
| AC-01 | 기본 서버 프로필에서 `FileHttpContractTest.uploadIsAvailableWithDefaultServerProfile`의 HTTP 404를 재현했다. 변경 후 201과 파일 식별자 및 원본 저장을 확인했다. 실제 A2UI에서도 일반 파일과 임시 첨부 업로드가 성공했다. |
| AC-02 | 기존 관리자 역할·CSRF 필터를 유지했다. 파일·폴더·임시 첨부 인가는 관리자 컨트롤러에서 해당 작업의 대상으로 검사한다. 거부 또는 판정 실패 시 원본 저장·삭제에 진입하지 않는다. |
| AC-03 | 기존 파일 주소와 성공 응답, 조회·다운로드·삭제, 저장 실패 정리를 유지했다. 실제 임시 첨부에서 동일 ID 재전송, 원본 바이트 일치 및 취소 후 403을 확인했다. |
| AC-04 | `file-http`, `FileHttpActivationGuard`, `FileHttpConfiguration`, 파일 전용 명명 빈, A2UI 파일 프로필 플래그를 제거했다. `now-cm-webmvc-upload` 패키지만 스캔하는 환경에서 파일 HTTP 매핑이 등록되지 않는 것을 확인했다. |

## 검사와 제한

- 자체: 공통 Java 19건, 관리자 Java 및 실제 업로드 브라우저 67건 통과. 실패·건너뜀 0. 원본 `build/task407/red.xml`, `build/task407/test-xml`, `build/task407/targeted-retry.log`, `build/task407/a2ui-upload-pass.log`.
- now-js 단위 검사 279건, 템플릿 검사 3건, 카탈로그와 Vite 빌드 통과. 문서 링크 검사 오류 0. Node 내장 테스트 출력은 외부 검사 수집기에서 인식되지 않아 직접 실행 원본 `build/task407/ui.log`와 `aiworks/.scratch/task_m0_407/external/1798335559654287600-unit/run.log`를 대조했다.
- 누적 품질: 기준 Gate 568건, 단계 Gate 568건·경계 11건·아키텍처 3건, 최종 Full 1,116건·계약 11건·probes 73건, 품질 도구 Python 127건 통과. 근거는 `aiworks/quiality/2026-12-27/hyper-waterfall/10-18-02_all`의 baseline·stage·final `evidence.json`.
- 추가 전체 A2UI 비교는 기준 커밋과 후보 모두 `a2ui-input-modal-e2e.cjs:125`의 같은 너비 단언에서 중단했다(816px 화면, 실제 470.328125px). 해당 단언 이후 전체 화면 흐름은 미검증이다. 기준 원본 `build/task407/browser-baseline.log`, 후보 원본 `build/test-evidence/20261227-102913-505742e9/summary.json`.

## 검증 1회차 · FINAL

- 검증 HEAD a1795542fa185859b88b2734f70b86347a5e8ce5 · 트리 db03c4cb24cc392d72ee01612218b4d83ac1a60b
- 판정 BLOCKED

검증자 `ses_d4ad4a097ffeweJMZmrsSlzOs7`의 실행 환경 사용량 한도로 검사에 착수하지 못했다. 동일 후보를 독립 검증자에게 다시 요청했다.

## 검증 2회차 · FINAL

- 검증 HEAD a1795542fa185859b88b2734f70b86347a5e8ce5 · 트리 db03c4cb24cc392d72ee01612218b4d83ac1a60b
- 판정 PASS

독립 검증자 `ses_d4ad42e3effenu3pclMLW6RGcu` (구현 미참여, 2026-12-27 10:44~10:46 KST, Windows). 기준·운영 규칙 `f6fdebce842ccf3186b91f84451e4f43891a9ab8`, `local/task407`, Full/HIGH 대화형, 계획 v1. 공식 이슈와 변경 27개 파일을 비교했다. 검증 전후 HEAD·트리와 작업 파일이 일치했고 `git diff --check`가 통과했다.

| ID | 독립 검증 관찰 |
|---|---|
| AC-01 | 같은 기본 프로필 계약의 RED 404와 GREEN 201, 실제 일반 파일과 임시 첨부의 저장·조회 확인. |
| AC-02 | 관리자 보안 필터와 파일 HTTP 12개 매핑의 작업별 대상 검사 대조. 역할·CSRF·객체 권한 거부, 판정 실패 시 서비스 미호출과 기존 원본 보존 확인. |
| AC-03 | HTTP 계약 및 저장 실패·재시도 회귀 확인. 실제 업로드에서 목록 재조회, TEMP 동일 ID, 바이트 일치, 취소 후 403 확인. |
| AC-04 | 프로필·설정·명명 빈 참조 제거, 공통 모듈 스캔 시 404, 인가 의존성 누락 시 관리자 컨트롤러 기동 실패 확인. |

`A2UI_E2E=true`로 `FileHttpContractTest`, `FileObjectAccessTest`, `A2uiBrowserTest.uploadsFilesWithDefaultServerProfile`를 강제 재실행했다. 종료 0, 20건 통과, 실패·오류·건너뜀 0. 관리자 테스트 XML과 `build/a2ui-upload.log`, 위 단계·최종 원본 및 변경 전후 전체 A2UI 실패를 대조했다. 신규 결함과 이슈 수락 검사 누락은 확인되지 않았다.

## 최종 승인과 로컬 통합

2026-12-27 작업지시자가 보고서 커밋 `60c7a0d3757c5a0a91440e3a3d938d095a7c88c9`의 결과를 최종 승인하고 로컬 통합을 별도로 승인했다. `local/devel`을 해당 커밋으로 fast-forward했고 검증한 구현과의 차이가 보고서 한 파일뿐임을 확인했다. 통합 작업 트리에서 파일 계약 15건과 기본 기동 업로드 브라우저 1건을 강제 재실행해 모두 통과했다(실패·오류·건너뜀 0). 통합 검사 원본은 `build/task407/integration-smoke.log`다.
