---
provider: github
project: NowOne/now-msa
issue: 244
milestone: m100
release_milestone: V1.0.0
branch: local/task244
base_commit: 5dc52cfa154d634f97ad8b232b28139c43231d0c
version: 3
mode: BATCH
risk: HIGH
status: IMPL_PLAN_APPROVED
approval_status: APPROVED
approved_on: 2026-12-14
---

# [#244](https://github.com/NowOne/now-msa/issues/244) 소속 이력의 리스너 통합 · 구현계획 v3

[수행계획 v3](task_m100_244_v3.md)의 4단계 보완 범위에 작업지시자의 승인을 적용한다. [기존 구현계획](task_m100_244_impl_v2.md)의 관리자 처리자 검사는 그대로 둔다.

1. 등록 목록에 `hrGroupUserEventListener`를 추가하고 관리자 서버의 세 팩터리에서 만든 16종의 정확한 목록과 소속 빈의 출처를 검사한다. 등록 전 소속 한 건이 빠진 실패를 확인하고 등록 후 같은 명령을 통과시킨다.
2. `DefaultHrGroupUserService`의 이력 의존성과 직접 예약을 제거하고 기존 발행만 유지한다. `HrBeanConfig`는 저장 빈을 주입한 `HrGroupUserEventListener`를 한 번 등록한다. 테스트와 운영의 등록 위치를 구분한다.
3. 리스너가 동기적으로 발행 시점 값을 복사해 활성 업무 트랜잭션의 커밋 후에만 처리한다. 이전의 비동기 직접 저장과 별도 `HrGroupUserHistory`를 제거한다. 재시도별 저장과 확인은 기존 `REQUIRES_NEW` 프록시에 맡긴다.
4. 격리 HR 검사는 직접 호출 대신 Spring 이벤트 전달로 실행한다. 관리자 검사에서 실제 빈과 Share JPA를 연결하고 직접 발행·커밋 전후 건수, 롤백, 같은 키 재시도와 응답 유실을 확인한다. 문서·그래프·회귀 결과를 갱신하고 FINAL 3회차 검증을 진행한다.

등록 검사 명령은 아래와 같다. 생성 작업을 제외하고 `--dry-run`으로 먼저 확인한다. 이후 v3 §6의 검사를 수행한다.

```sh
./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --rerun --tests '*RegisteredEventListenerIsolationS0Test.listsExactlyTheSixteenListenersFromProductionBeanFactories' -x :now-cm:now-cm-webui:minifyJS -x :now-mvc-server:now-admin-mvc-server:processResources
```
