# #138 Stage 2 완료보고서 — 사용자 유형 목록 교정

- Issue: [GitHub #138](https://github.com/NowOne/now-msa/issues/138) (상위 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task138` · Worktree `../wt/task138/now-msa` · Stage 1 커밋 `c847c726b`
- 상태: `STAGE_IMPLEMENTING` (Stage 2/3) · Batch 사전 일괄 승인 범위
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `code-review`(오케스트레이터 대조)

## 1. 변경 범위

수행계획서 §5 허용 목록 안에서만 변경했다.

| 파일 | 변경 | 내용 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/constant/CmConst.java` | +7/-1 | `allUserType()`가 `USER`·`ADMIN`을 각각 한 번씩 반환. Javadoc 추가 |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/constant/CmConstTest.java` | 신규 (37줄) | 사용자 유형 목록 회귀 테스트 3건 |

메서드 시그니처와 접근 지정은 인스턴스 메서드로 유지했다. `CmConst.UserType` 상수 선언은 변경하지 않았다.

## 2. 구현 내용

```java
public List<String> allUserType() {
    return List.of(UserType.USER, UserType.ADMIN);
}
```

`CmConst.UserType`가 선언한 두 값(`USER`, `ADMIN`)을 중복 없이 모두 포함하며 순서는 `USER`, `ADMIN`으로 고정했다.

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| 결함 재현(수정 전 소스, `git stash`로 소스만 원복) | FAIL(재현 성공) | `CmConstTest` 3건 중 2건 실패. `expected: <[USER, ADMIN]> but was: <[USER, USER]>`, `expected: <1> but was: <2>` |
| `./gradlew :now-cm:now-cm-cmm:build --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 7s`. `spotlessCheck` 통과 |
| `./gradlew :now-am:now-am-cmm:compileJava --offline --console=plain --no-daemon` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 8s`. `CmConst` 소비 모듈 컴파일 확인 |
| JUnit XML 합계 | PASS | 51건, 실패 0, 오류 0, 건너뜀 0 (`CmConstTest` 3, `CmmRequestTest` 4, `CmmResponseTest` 4 포함) |
| 회귀 기준선 대조 | PASS | Stage 1 종료 시 48건 통과·실패 0 → Stage 2 종료 시 51건 통과·실패 0. 신규 3건 추가, 기존 48건 불변 |
| 허용 범위 대조 | PASS | `git status --porcelain`에서 소스 변경 2개와 착수 전 문서 3개만 확인 |
| 금지 동작 | 미실행 | `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, 운영 DB 접근 미실행 |

포맷 위반이 한 차례 발생했다. `spotlessJavaCheck`가 `CmConstTest`의 줄 길이를 지적했고, `spotlessApply` 대신 소스 수동 수정으로 해결했다.

## 4. 테스트가 고정하는 계약

- `allUserType()`가 크기 2의 목록을 반환한다.
- `USER`가 정확히 한 번, `ADMIN`이 정확히 한 번 포함된다.
- 순서가 `USER`, `ADMIN`이다.
- 두 상수 값이 서로 다르다.

위 2건(중복·순서)은 변경 전 구현에서 실패하고 변경 후 통과함을 `git stash`로 소스를 원복해 확인했다.

## 5. 위험·미해결·다음 단계

- 위험: `allUserType()`의 반환 내용과 길이가 바뀐다. 저장소 내 이 메서드의 호출은 없고 `CmConst`는 다수 도메인이 상수 참조만 하므로 컴파일 영향은 없다. 외부 publish 소비자가 이 목록 길이에 의존했다면 결과가 달라진다. 이는 결함 수정이 지향하는 방향이다.
- 미해결: `allUserType()`이 인스턴스 메서드인 점은 그대로 두었다. 정적 메서드로 바꾸는 것은 공개 API 변경이므로 수행계획서 §5에 따라 범위 밖이다.
- 미실행: 외부 소비자 동작 검증, 실제 서버 기동 검증.
- 다음 단계: Stage 3 — 통합 검증, 변경 파일 허용 범위 대조, Graphify 갱신, 보고서 작성.

## 6. 승인 상태

Stage 2는 사전 일괄 승인(수행계획서 v1 §3, Batch `approved_stages: 1-3`) 범위에 포함된다. 통합(merge·push)과 Issue 종료는 별도 승인 대상이다.
