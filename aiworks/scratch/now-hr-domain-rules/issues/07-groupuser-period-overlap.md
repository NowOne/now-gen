# orgYn=N 기간 중복 방지 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

동일 user + group의 활성 `orgYn=N` 기간 overlap을 막는다. 과거, 현재, 미래 예약 전체를 대상으로 검사하고, 충돌 시 자동 조정 없이 저장을 거부한다.

## Acceptance criteria

- [ ] 과거/현재/미래 예약 전체에서 overlap 검사
- [ ] `useYn=Y` 관계만 overlap 대상
- [ ] 수정 시 자기 자신 row 제외
- [ ] overlap 발생 시 자동 조정 없이 저장 거부
- [ ] 충돌 관계 정보 반환

## Blocked by

- `.scratch/now-hr-domain-rules/issues/06-groupuser-period-model.md`

## Comments
