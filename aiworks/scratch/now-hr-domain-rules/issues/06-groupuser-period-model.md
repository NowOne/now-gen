# orgYn=N 기간 모델 생성/수정 검증 구현

Status: ready-for-agent

## Parent

`.scratch/now-hr-domain-rules/PRD.md`

## What to build

겸직/부가 부서 및 VG 관계의 기간 규칙을 구현한다. `orgYn=N` 관계는 기간 모델을 사용하고, `orgYn=Y` 대표 부서 관계는 기간을 갖지 않도록 한다.

## Acceptance criteria

- [ ] `orgYn=N`은 `start_time` 필수
- [ ] `end_time==null or end_time==0`은  `end_time = CmConst.Date.END_TIME` 으로 설정 
- [ ] `[start_time, end_time)` 반열림 구간 적용
- [ ] `start_time >= end_time` 저장 거부
- [ ] DEPT/VG 모두 `orgYn=N` 관계 허용
- [ ] `orgYn=Y`에는 기간 저장 거부

## Blocked by

- `.scratch/now-hr-domain-rules/issues/01-standard-code-policy.md`

## Comments
