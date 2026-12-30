---
mode: BATCH
batch:
  scope: 'aiworks/plans/2026_12/task_m6_406.md §1'
  budget:
    max_minutes: 120
    max_files: 35
    max_commits: 6
  forbidden: '서버·기존 번들·DB·스키마·권한 변경, 통합·원격 작업, 삭제·이동'
---

# #406 WebUI 비교와 공통 코드 시범 적용

## 1. 범위와 검사

[공식 요청](https://github.com/NowOne/now-msa/issues/406) §7, 채팅 Batch 지시. local/task406 기준 f283bf8b5. Standard MEDIUM 화면 추가. 이 계획, aiworks/report/2026_12/task_m6_406_report.md, docs/architecture/now-js.md, docs/manual/webui/now-js-migration.md 및 now-ui/now-js 아래 examples/check-entities-jar.mjs, examples/check-parity.mjs, test/share-code.test.mjs, src/pages/share/share-code.{html,ts}, src/i18n/{ko,en}/*.json, legacy.config.mjs, share.config.mjs와 별도 승인 시 src/generated/{webui.json,graphql/membership.ts}.

기준선 build/base.log 199건 및 독립 소비자 통과. 한 단계로 H2의 /adm/hr-user, hr-dept와 /adm/spa 대응 화면에서 사용자 ID·소유자·부서 부모 및 저장 결과를 먼저 대조한다(AC-01). adminShareCode의 ShareCodeGrid, oid와 codeType·code·codeName 검색, listWithPage/get/add/edit/remove를 /adm/spa/share-code에서 검증한다. 등록한 격리 표본만 수정·삭제한다. 원본 설정 누락 실패 확인 후 공통 CRUD·폼·그리드로 연결하고 중복 저장과 잘못된 입력·권한을 검사한다(AC-02~03). 전후 커밋 기준 코드량과 제약을 기록한다(AC-04). worktree.py ui, 한영 브라우저 반복, H2 JAR, A2UI 소비자와 문서 검사 및 고정 커밋 독립 검증을 수행한다(AC-05). 복구는 승인 후 단계 커밋 단위로 한다.
