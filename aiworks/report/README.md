# 결과보고서와 검증 근거

**[번호별로 계획·검증과 대조](../records/README.md) · [번호가 없는 보고서](../records/topics.md) · [2026년 12월](2026-12/) · [이전 보관분](archives/)**

<a id="issue-report"></a>
## 이슈 완료 보고서

이슈를 완료한 달의 `aiworks/report/yyyy-mm/` 폴더에 이슈별 Markdown 파일을 작성한다. 폴더가 없으면 생성한다. 요구 ID가 있으면 [REQ-502.md](2026-12/REQ-502.md)처럼 사용한다. 공식 이슈는 `github-owner-repo-125.md`, 로컬 이슈는 `기능명-01.md`처럼 출처와 번호를 구분한다. 같은 이슈를 다시 완료하면 기존 보고서에 날짜별 결과를 추가한다.

| 항목 | 기록할 내용 |
|---|---|
| 이슈와 완료일 | 제목, 공식 이슈 URL 또는 로컬 파일 링크, 관련 요구 ID, 완료일 |
| 변경 결과 | 요청한 동작과 실제로 달라진 동작, 영향을 받는 모듈이나 화면 |
| 검증 근거 | 수락 조건별 기대값과 실제 결과, 실행한 검사와 판정, 검증한 커밋 또는 작업 트리 |
| 남은 제약 | 미실행 범위와 이유, 영향 및 후속 이슈. 남은 사항이 없으면 ‘없음’으로 표시한다. |

## 기존 기록 찾기

완료 여부를 확인할 때는 수락 조건별 결과, 실행하지 못한 범위, 검증 대상 커밋, 승인과 통합 근거를 차례로 확인한다. 중단·초안 보고서도 같은 폴더에 있다.

| 확인할 자료 | 위치 |
|---|---|
| 보고서 작성과 검토 | [기록 규칙](../manual/document-policy.md) · [완료 기준](../../docs/requirements/done.md) |
| 당시 저장소 구조 점검 | [전체 기준선](now-msa-baseline-codebase-audit.md) · [공통](now-cm-gradle-architecture-audit.md) · [인터페이스](now-inter-gradle-architecture-audit.md) |
| 이전 코드 검토 | [공통 저장소](archives/report_now-cm-repository_review.md) · [공통 서비스](archives/report_now-cm-service_review.md) |
| 업무별 Gradle 점검 | [인사](now-hr-gradle-architecture-audit.md) · [회사](now-corp-gradle-architecture-audit.md) · [로그인](now-login-gradle-architecture-audit.md) · [권한](now-am-gradle-architecture-audit.md) · [공유](now-share-gradle-architecture-audit.md) |
| 보존한 품질 측정 근거 | [#257 기준선](2026_12/task_m4_257/manifest.json) · [#260 측정](2026_12/task_m4_260/README.md) · [#265 시범 실행](2026_12/task_m4_265/pilot.json) · [#267 전후 비교](2026_12/task_m4_267/README.md) |

도구가 읽는 측정 파일과 하위 폴더의 상대 위치를 유지한다. 새 실행 결과를 찾을 때는 [로컬 결과 안내](../quiality/README.md)를 따른다. [회차별 평가](../agents/evaluation/reports/README.md) · [작업 공간](../README.md)
