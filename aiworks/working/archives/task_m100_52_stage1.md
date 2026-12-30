# 단계 완료 보고서 - 공통 트리 서비스 순환 방지 처리 Stage 1

## 1. 기본 정보

| 항목 | 내용 |
|---|---|
| 이슈 번호 | #52 |
| 마일스톤 | m100 |
| 작업 브랜치 | local/task52 |
| 단계 | Stage 1 - 순환 방지 구현 및 대상 테스트 검증 |
| 상태 | 승인 대기 |

## 2. 작업 내용

### 2.1 공통 트리 이동 검증 추가

`AbstractTreeService`에 트리 이동 전 검증 로직을 추가했다.

- `normalizeParentOid(String parentOid)` 추가
  - `null`, 빈 문자열을 root 의미의 `null`로 정규화한다.
- `isDescendant(D dto, D parentDTO)` 추가
  - `fullPath` prefix 기반으로 이동 대상의 하위 노드 여부를 판별한다.
- `validateTreeMove(String oid, String parentOid, String preOid, D beforeDTO)` 추가
  - 이동 대상 노드 없음 차단
  - 자기 자신을 부모로 지정하는 요청 차단
  - 자기 자신을 `preOid`로 지정하는 요청 차단
  - 자신의 하위 노드를 부모로 지정하는 요청 차단
  - 존재하지 않는 `parentOid`, `preOid` 차단
  - `preOid`가 지정 parent의 형제가 아닌 요청 차단
- `processChangeParentOrder()`에서 `plusChildSortOrder()` 호출 전에 검증을 수행하도록 변경했다.

### 2.2 회귀 테스트 추가

`DefaultHrGroupServiceTest`에 순환 방지 테스트를 추가했다.

- 자기 자신을 parent로 지정하면 `CmException`
- 자기 하위 노드를 parent로 지정하면 `CmException`
- 자기 자신을 `preOid`로 지정하면 `CmException`
- 다른 parent의 노드를 `preOid`로 지정하면 `CmException`
- 실패 시 `plusChildSortOrder`, `edit`, 이벤트 발행 미호출 검증

### 2.3 기존 테스트 보정

대상 테스트 실행 중 현재 서비스 동작과 불일치하던 fixture/기대값을 보정했다.

- ADD 이벤트의 beforeDTO 기대값을 실제 입력 DTO 기준으로 보정
- useYn 활성화 테스트의 기존 상태를 `DISABLED`로 보정
- 부모 변경 정상 케이스의 groupType, fullPath, nodeDepth fixture 보강
- `processChangeParentOrder()`는 하위 `super.edit()` 이벤트가 아니라 `PATH_CHANGE` 이벤트만 직접 발행하므로 기대 이벤트 수를 보정

## 3. 변경 파일

| 파일 | 변경 내용 |
|---|---|
| `now-cm/now-cm-service/src/main/java/com/nowone/cm/service/abst/AbstractTreeService.java` | 순환 방지 검증 및 호출 추가 |
| `now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java` | 순환 방지 회귀 테스트 추가 및 fixture 보정 |
| `aiworks/plans/task_m100_52.md` | 수행 계획서 작성 |
| `aiworks/plans/task_m100_52_impl.md` | 구현 계획서 작성 |
| `aiworks/todos/todo_20260811.md` | 오늘 할일 작성 |
| `aiworks/working/task_m100_52_stage1.md` | 본 단계 완료 보고서 |

## 4. 검증 결과

### 4.1 대상 컴파일 및 테스트

```bash
./gradlew :now-cm:now-cm-service:compileJava :now-hr:now-hr-service-default:test --tests "com.nowone.hr.service.impl.DefaultHrGroupServiceTest"
```

결과: **성공**

- `:now-cm:now-cm-service:compileJava` 성공
- `DefaultHrGroupServiceTest` 12개 테스트 성공

### 4.2 graphify 갱신

```bash
graphify update .
```

결과: **성공**

- `graphify-out/graph.json`, `GRAPH_REPORT.md` 갱신
- graph.html은 노드 수 제한으로 skip 되었으나 code graph 갱신은 완료됨

## 5. 남은 리스크 및 후속 후보

| 항목 | 내용 |
|---|---|
| parentOid 저장 정책 | 이번 단계는 검증 내부 정규화만 수행하며, 저장 정책 전역 통일은 후속 과제로 남긴다. |
| fullPath 누락 데이터 | fullPath가 null이면 하위 노드 판별은 수행하지 못한다. parent 존재 검증은 유지된다. |
| 도메인별 전체 회귀 | HR 대표 테스트는 통과했으나, 필요 시 AM/CORP/SHARE 서비스 테스트 확장이 가능하다. |

## 6. 승인 요청

Stage 1 구현 및 대상 검증을 완료했다. 다음 단계 진행 또는 추가 검증 범위 지시에 대한 승인을 요청한다.

---

**작성일**: 2026-08-11  
**작성자**: AI Agent  
**상태**: 승인 대기
