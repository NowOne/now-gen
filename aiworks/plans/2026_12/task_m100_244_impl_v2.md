---
provider: github
project: NowOne/now-msa
issue: 244
milestone: m100
release_milestone: V1.0.0
branch: local/task244
base_commit: 5dc52cfa154d634f97ad8b232b28139c43231d0c
version: 2
mode: BATCH
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
approved_on: 2026-12-14
---

# [#244](https://github.com/NowOne/now-msa/issues/244) 관리자 소속 이력의 처리자 · 구현계획 v2

[구현계획 v1](task_m100_244_impl.md)의 4단계를 [승인한 범위](task_m100_244_v2.md)에서 다시 연다. 변경할 수 있는 입력과 서버가 정하는 감사 값을 분리한다.

1. `HrGroupUserMutationGqlControllerTest`에서 실제 등록·수정·삭제 매핑을 호출한다. 클라이언트가 지정한 등록자와 수정자가 남거나 삭제 처리자가 null인 실패, 로그인 OID를 확인하지 않고 서비스가 호출되는 실패를 먼저 확인한다.
2. `HrGroupUserMutationGqlController`에서 주입된 LoggedInfoService의 로그인 OID를 확인한다. 누락·공백은 ACCESS_DENIED로 거부한다. 등록은 등록자와 수정자를 서버에서 채우고 수정 시 기존 등록자를 덮어쓰지 않는다. 삭제 시 소속 OID와 로그인 처리자 OID를 함께 전달한다. 기존 회사 바인딩과 공개 스키마를 보존한다.
3. 아래 명령을 수정 전후 동일하게 실행한다. 실제 GraphQL 매핑, 입력 누락·위조·로그인 정보 부재를 확인한다. 수행계획 v2 §6 C·A·B와 Graphify, 변경 파일·공백·리뷰를 마치고 4단계 보고서에 결과를 추가한다.
4. 기존 검증자에게 별도 FINAL 2회차를 맡긴다. PASS 후 결과 기록만 커밋하고 최종 승인을 요청한다.

```sh
./gradlew --offline --console=plain :now-hr:now-hr-graphql-service-default-controller:test --rerun --tests '*HrGroupUserMutationGqlControllerTest'
```

작업지시자가 2026-12-14에 위 v2 변경안, 소스 수정, 4단계 Batch 재개와 독립 재검증을 직접 승인했다.
