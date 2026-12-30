# #145 Stage 1 완료보고서 — `listAll()` 반환 계약 교정

- Issue: [GitHub #145](https://github.com/NowOne/now-msa/issues/145), 상위 #137, 마일스톤 `m100`(`V1.0.0`)
- 브랜치/Worktree: `local/task145` / `../wt/task145/now-msa`, 기준 커밋 `4f3a0cded`
- 상태: `STAGE_REVIEW_PENDING` · Stage 1/3 · Batch 모드 · 위험도 `HIGH`
- 승인: 수행계획 v1·Batch Stage 1~3(`#145 수행계획서 v1과 Stage 1~3을 Batch 모드로 승인합니다.`), 구현계획 v1·소스 수정·검증·단계 커밋(`#145 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`, 2026-12-02 KST)
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`. `diagnosing-bugs`는 미설치로 기록하고 원인 진단은 원문 대조로 수행했다.

## 1. 목표와 결과

Stage 1의 목표는 `listAll()`이 내부 맵을 감싼 읽기 전용 라이브 뷰를 반환해 발생하던 `UnsupportedOperationException`을 제거하고, `get`/`add`/`edit`와 같은 "내부 상태와 분리된 복사본" 계약으로 통일하는 것이다. 기존 테스트는 수정하지 않는다.

| 수락 기준 | 결과 |
|---|---|
| `listAll()`이 분리된 가변 복사본을 반환 | 달성. `Collections::unmodifiableMap` 제거, `this::copy` 적용 |
| 기존 테스트 무수정 통과 | 달성. `DefaultMapDataServiceTest`는 변경 0줄이며 25건 전부 통과 |
| 대상 테스트 종료 코드 0 | 달성. 25건·실패 0·오류 0·스킵 0, 11.109초 |
| 모듈 회귀 종료 코드 0 | 달성. 43건·실패 0·오류 0·스킵 0, 7.166초 |
| 역사적 기준선(43건·실패 1건) 대비 신규 실패 0 | 달성. 실패 1건이 사라지고 43건이 모두 통과 |
| 변경 파일이 승인 §5 이내 | 달성. 소스 1개 파일만 변경(+14/−7) |

## 2. 변경 범위

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-data/src/main/java/com/nowone/cm/data/persistence/impl/DefaultMapDataAdapter.java` | +14/−7 | `listAll()` 복사본 반환, `Collections` import 제거, `copy`·`listAll`·클래스 Javadoc 정리 |
| `aiworks/working/2026_12/task_m100_145_stage1.md` | 신규 | 본 보고서 |

- 테스트 소스는 변경하지 않았다. `git diff --stat -- .../DefaultMapDataServiceTest.java` 출력은 0줄이다.
- 공개 시그니처, 필드, 생성자, 다른 메서드 동작, 상속 구조는 변경하지 않았다.
- `now-cm-data/build.gradle`, `AbstractLocalDataAdapter.java`, 다른 모듈 소스, DBML, 의존성은 변경하지 않았다.

## 3. 구현 내용

### 3.1 `listAll()` — 라이브 뷰에서 분리된 복사본으로

```java
@Override
public List<Map<String, Object>> listAll() {
    return dataById.values().stream().map(this::copy).toList();
}
```

- 이전 구현은 `map(Collections::unmodifiableMap)`이었다. 이는 내부 `HashMap` 객체를 그대로 감싼 읽기 전용 뷰라서, 원소에 `put`을 호출하면 `UnsupportedOperationException`이 났고, 이후 `edit`/`add`/`remove`로 내부가 바뀌면 이미 반환한 목록에도 변경이 보였다.
- 새 구현은 원소마다 `copy`를 적용해 새 `HashMap`을 만든다. 반환 원소는 수정 가능하고, 수정해도 내부 상태에 영향을 주지 않는다.
- 리스트 컨테이너는 `Stream.toList()`의 읽기 전용 성질을 유지한다. 이번 계약의 변경 대상이 아니다.

### 3.2 Javadoc 정리

- `copy`: 존재하지 않는 `@param oid`·`@param isCopy`를 제거하고 실제 파라미터 `data`와 반환을 설명한다. "맵 컨테이너만 얕게 복사하며, 가변 값은 참조를 공유해 깊은 격리를 보장하지 않는다"를 명시했다.
- `listAll`: "내부 상태와 분리된 수정 가능한 맵 복사본을 읽기 전용 목록으로 반환한다. 각 맵은 얕은 복사본"을 명시했다.
- 클래스 Javadoc: "조회 결과의 맵은 내부 상태와 분리된 얕은 복사본" 한 줄을 추가했다.

### 3.3 얕은 복사 경계

- 값 타입은 제네릭 `Object`이고 `copy`는 맵 컨테이너만 복사한다. 현재 테스트 데이터의 값은 `String`·`Integer`·`Long`·`Double`로 모두 불변이며, 저장소 안에서 이 어댑터에 값을 넣는 다른 프로덕션 호출자는 확인되지 않았다.
- 따라서 "현재 사용 범위에서 내부 상태와 분리된다"까지만 계약으로 삼았다. 값에 가변 컬렉션이 들어오면 참조가 공유된다. 깊은 복사는 구현하지 않았고 테스트·수용 기준에도 넣지 않았다(구현계획 §1.3).

## 4. 검증 결과

실행 결과는 부모가 검증한 값이며, 이 보고서는 그 결과를 기록한다. 이 보고서 작성 시점에 에이전트가 테스트를 재실행하지는 않았다.

| 명령 | 결과 |
|---|---|
| `./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon --tests 'com.nowone.cm.data.service.DefaultMapDataServiceTest'` | **종료 코드 0**, 25건·실패 0·오류 0·스킵 0, 11.109초 |
| `./gradlew :now-cm:now-cm-data:test --offline --console=plain --no-daemon` | **종료 코드 0**, 43건·실패 0·오류 0·스킵 0, 7.166초 |
| JUnit XML 스위트 | 5개, 합계 43건·실패 0·오류 0·스킵 0 |
| 기존 테스트 무수정 | PASS. `DefaultMapDataServiceTest` diff 0줄 |
| 허용 범위 | PASS. 소스 변경 1개 파일(+14/−7), 테스트·빌드·설정 변경 없음 |

### 4.1 JUnit XML 상세

| 스위트 | tests | failures | errors | skipped |
|---|---:|---:|---:|---:|
| `com.nowone.cm.data.CmmPublicApiDependencyTest` | 4 | 0 | 0 | 0 |
| `com.nowone.cm.data.search.SearchInputTest` | 5 | 0 | 0 | 0 |
| `com.nowone.cm.data.search.SearchParamTest` | 7 | 0 | 0 | 0 |
| `com.nowone.cm.data.search.SearchUtilTest` | 2 | 0 | 0 | 0 |
| `com.nowone.cm.data.service.DefaultMapDataServiceTest` | 25 | 0 | 0 | 0 |
| **합계** | **43** | **0** | **0** | **0** |

### 4.2 기준선 대조

| 구분 | 테스트 | 실패 | 판정 |
|---|---:|---:|---|
| 역사적 기준선(#139 `stage2.md` §3) | 43 | 1 | `DefaultMapDataServiceTest.test_returned_data_does_not_expose_internal_state()` |
| Stage 1 종료 | 43 | 0 | 실패 1건 소멸, 신규 실패 0, 테스트 수 증가 0 |

- 실패 ID가 정확히 교정 대상과 일치했고, 기존 테스트를 수정하지 않은 채 통과했다. 원인 진단과 교정이 같은 지점을 가리킨다.
- 테스트 수가 43건으로 유지된 것은 기존 테스트를 삭제·비활성화하지 않았다는 증거다.

## 5. 위험·미검증·다음 단계

- **공개 동작 변경**: `listAll()` 원소가 읽기 전용 뷰에서 수정 가능한 복사본으로 바뀐다. `UnsupportedOperationException`에 의존하던 소비자는 동작이 달라진다. 저장소 내 호출자는 테스트뿐이나, `now-cm-data`는 게시 모듈이므로 저장소 밖 publish 소비자는 **미검증**이다.
- **얕은 복사 한계**: 가변 값이 들어오면 중첩 객체는 공유된다. 현재 데이터에는 해당하지 않으며 이번 범위 밖이다.
- **성능**: `list`/`listWithPage`/`count`가 `listAll`을 경유해 호출마다 `HashMap`을 할당한다. 로컬 인메모리 어댑터 범위에서 수용했고 측정하지 않았다.
- **미실행**: 전체 저장소 빌드, `:now-cm:now-cm-gen:test`, `spotlessApply`, 다른 모듈 기준선, 운영 환경, 외부 publish 소비자 컴파일·실행.
- **다음 단계**: Stage 2 — `listAll`·`list`·`listWithPage` 반환 원소의 격리를 고정하는 회귀 테스트 3건 추가. Stage 1 커밋은 부모 검토 후 생성한다.

## 6. 승인 상태

- Stage 1은 사전 일괄 승인(수행계획 v1 §4 Stage 1)과 구현계획 v1 승인 범위에 포함된다.
- 단계 커밋은 아직 생성하지 않았다. 부모 검토·검증 후 생성한다.
- 최종 결과보고서, 통합(merge·push), GitHub #145 종료는 각각 별도 승인이다.
