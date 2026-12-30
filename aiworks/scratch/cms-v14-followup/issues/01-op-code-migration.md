# 01: 운영 코드 마이그레이션 (`use_yn` → `item_status`, `AbstractEditEntity` → `AbstractEntity` 5종)

Status: ready-for-agent

## Parent

`aiworks/scratch/cms-v14-followup/PRD.md`

## What to build

DBML v1.4 의 진실(상태 컬럼 4종, `use_yn` 제거)을 운영 코드에 반영한다. DTO / Entity / Repository / Service / Worker / Listener / GraphQL 응답 매핑 / InterService 응답 매핑 전체에 걸쳐 `useYn` 참조를 `itemStatus` 로 전환하고, 5종 Entity(`CmsContentEntity` / `CmsContentRevisionEntity` / `CmsContentPubEventEntity` / `CmsRouteEntity` / `CmsContentReviewEntity`)의 상속 베이스를 `AbstractEditEntity` 에서 `AbstractEntity` 로 승격한다.

변경은 **wide refactor (expand–contract)** 패턴으로 진행한다. expand 단계에서 기존 필드와 신규 필드를 동시에 보유해 호출자에게 회귀를 주지 않고, migrate 단계에서 call site 를 일괄 전환한 뒤, contract 단계에서 구 필드를 제거한다. 같은 트랜잭션에서 DB migration 까지 일관성 있게 완료한다.

## Acceptance criteria

- [ ] **expand**: 12종 DTO 에 `itemStatus` 필드 추가 + `useYn` 유지. 12종 Entity 에 `item_status` 컬럼 매핑 추가 + `useYn` 컬럼 유지. Service / Worker / Listener 의 분기 조건에 `useYn`/`itemStatus` OR 조건 추가.
- [ ] **expand 검증**: 통합 빌드 통과 + 기존 회귀 테스트 모두 통과 + `grep -r "useYn" now-cms/now-cms-service-default/` 분기 양쪽 존재 확인.
- [ ] **migrate**: Service / Worker / Listener / GraphQL 응답 / InterService 응답의 `useYn` 참조를 `itemStatus` 로 일괄 전환 (배치별 검증).
- [ ] **migrate 검증**: 통합 빌드 + 멀티테넌시 격리 테스트 + Worker cleanup 단위 테스트 + 상태 전이 시나리오 테스트 통과.
- [ ] **contract**: DTO `useYn` 필드 제거, Entity `useYn` 컬럼 제거, Service `useYn` 분기 제거, DB migration 스크립트 작성/검증.
- [ ] **contract 검증**: 전체 빌드 + 멀티테넌시 격리 + 상태 전이 시나리오 통과 + `grep -r "useYn" now-cms/` 결과 0건.
- [ ] **`AbstractEditEntity` → `AbstractEntity` 승격 5종**: `CmsContentEntity` / `CmsContentRevisionEntity` / `CmsContentPubEventEntity` / `CmsRouteEntity` / `CmsContentReviewEntity` 의 상속 베이스 교체. 7종 표준 컬럼 (`item_status` / `delete_user` / `delete_time` + `insert_*` / `update_*`) 모두 매핑 검증.
- [ ] **승격 검증**: `grep -r "AbstractEditEntity" now-cms/` 결과 의도적 사용 코멘트만 남거나 0건. 운영 Entity 의 insert/update 검증 단위 테스트 통과.
- [ ] **`CmsContentReviewEntity` 불변 이력 보장**: insert only 정책 유지. update/delete 메서드 미존재 확인.

## Blocked by

None - can start immediately

## Comments
