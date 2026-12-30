# #138 최종 결과보고서 — DTO 변환 params 처리 및 사용자 유형 목록 교정

- Issue: [GitHub #138](https://github.com/NowOne/now-msa/issues/138) (상위 추적 #137) · 마일스톤 `m100`(`V1.0.0`)
- 브랜치: `local/task138` · Worktree `../wt/task138/now-msa` · 기준 `c72136134250bc2e77af9400806aae6081295fb2`
- 상태: `FINAL_REPORT_DRAFTED` · Batch 모드 · 위험도 `MEDIUM`
- 선택된 Skill: `hyper-waterfall`, `skill-router`, `java-coding-standards`, `graphify`

## 1. 목표와 결과 요약

평가(`docs/evaluation/reports/projects/now-cm-cmm/2026-12-02.md`)에서 F-02·F-03으로 확인된 `now-cm-cmm` 공개 계약 결함을 해결했다. 두 결함은 착수 전에 재현해 확인했고, 수정 후 회귀 테스트로 계약을 고정했다.

| 목표 | 결과 |
|---|---|
| DTO 변환의 `params` 생략·빈 맵·값 있는 맵·명시적 null 일관 처리 | 달성. null만 빈 맵으로 정규화하고 값이 있으면 그대로 전달 |
| 기존 값 전달 유지 | 달성. `params`에 값이 있는 경우 전달 결과 불변 |
| `allUserType()`이 `USER`·`ADMIN`을 각각 한 번씩 반환 | 달성. 순서는 `USER`, `ADMIN` |
| 회귀 테스트와 모듈 빌드 결과 기록 | 달성. 신규 11건, 모듈 테스트 51건 통과·실패 0 |

## 2. 구현 내용

### 2.1 DTO 변환 params 처리 (F-02)

- `CmmRequest.Input.toDTO()`: `Map<String, Object> safeParams = params == null ? Map.of() : params;` 후 Lombok `@Singular` 빌더에 전달.
- `CmmResponse.Input.toDTO()`: `Map<String, String> safeParams = params == null ? Map.of() : params;` 후 빌더에 전달.
- Lombok `@Singular` 빌더는 빈 맵을 허용하므로 빈 맵 전달은 기존 정상 경로와 동일 동작한다. `DTO` 클래스의 `@Singular` 선언·필드·빌더 계약, 공개 시그니처는 변경하지 않았다. `CmmResponse`의 `success`·`errorId`·`errorMsg`·`msgId`·`msgArgs` 처리도 불변이다.

### 2.2 사용자 유형 목록 (F-03)

```java
public List<String> allUserType() {
    return List.of(UserType.USER, UserType.ADMIN);
}
```

`CmConst.UserType`가 선언한 두 값을 중복 없이 모두 포함한다. 메서드는 인스턴스 메서드로 유지했다.

## 3. 변경 파일과 커밋

| 파일 | 변경 | 커밋 |
|---|---|---|
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmRequest.java` | +2/-1 | `c847c726b` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/dto/CmmResponse.java` | +2/-1 | `c847c726b` |
| `now-cm/now-cm-cmm/src/main/java/com/nowone/cm/constant/CmConst.java` | +7/-1 | `ab4a4d6ca` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/CmmRequestTest.java` | 신규 52줄 | `c847c726b` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/dto/CmmResponseTest.java` | 신규 64줄 | `c847c726b` |
| `now-cm/now-cm-cmm/src/test/java/com/nowone/cm/constant/CmConstTest.java` | 신규 37줄 | `ab4a4d6ca` |
| `aiworks/working/2026_12/task_m100_138_stage1.md` | 신규 | `c847c726b` |
| `aiworks/working/2026_12/task_m100_138_stage2.md` | 신규 | `ab4a4d6ca` |
| `aiworks/working/2026_12/task_m100_138_stage3.md` | 신규 | Stage 3 커밋 |
| `aiworks/plans/2026_12/task_m100_138.md`, `aiworks/plans/2026_12/task_m100_138_impl.md`, `aiworks/todos/2026_12/todo_20261202.md` | 신규·갱신 | Stage 3 커밋 |

`now-cm-cmm` 외 모듈의 소스, DBML, 의존성 버전, 빌드 설정 변경 없음.

## 4. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| 결함 재현(Stage 1 소스 원복) | FAIL(재현 성공) | `NullPointerException: params cannot be null` 4건 실패 |
| 결함 재현(Stage 2 소스 원복) | FAIL(재현 성공) | `expected: <[USER, ADMIN]> but was: <[USER, USER]>`, `expected: <1> but was: <2>` 2건 실패 |
| `:now-cm:now-cm-cmm:build --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 6s`. `spotlessCheck`·`test` 포함 |
| `:now-cm:now-cm-cmm:test --offline --rerun-tasks` | PASS | 종료 코드 0. JUnit XML 합계 **51건, 실패 0, 오류 0, 건너뜀 0** |
| `:now-am:now-am-cmm:compileJava --offline` | PASS | 종료 코드 0, `BUILD SUCCESSFUL in 8s` |
| 회귀 기준선 | PASS | 40건 → 48건 → 51건, 각 단계 실패 0·기존 건 불변 |
| 허용 파일 대조 | PASS | 소스 3개·테스트 3개와 착수 전 문서 3개만 확인 |
| Graphify 갱신 | PASS | 종료 코드 0, 38475 노드·91864 엣지, HTML 미생성 |
| 관리자 서버 전체 테스트 | NOT_RUN | 부작용과 기존 기준선 실패가 있어 Batch 검증에서 제외 |
| `:now-cm:now-cm-gen:test`, `spotlessApply`, 전체 `build`, push·merge, Issue 조작, 운영 DDL | NOT_RUN | 금지 동작 |

## 5. 승인 이력

| 종류 | 범위 | 출처 |
|---|---|---|
| 수행계획서 v1 | 기본안과 §5 허용 파일 목록 | 작업지시자 "Batch 모드 승인", 2026-12-02 |
| Batch 사전 일괄 승인 | Stage 1~3 | 같은 승인 |
| 구현계획서 v1 | Stage 1~3 소스 수정·로컬 검증·단계 커밋 | 같은 승인 |
| Stage 1 | DTO 변환 params 처리 교정과 테스트 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 2 | 사용자 유형 목록 교정과 테스트 | 사전 일괄 승인(수행계획서 v1 §3) |
| Stage 3 | 통합 검증·Graphify·보고 | 사전 일괄 승인(수행계획서 v1 §3) |
| 최종 보고서 | - | PENDING |
| 통합(merge·push)·Issue 종료 | - | PENDING |

직접 승인은 수행계획서·구현계획서 승인 1건이며, Stage 1~3은 사전 일괄 승인으로 처리했다.

## 6. 남은 위험·미검증

- **외부 소비자 영향**: `now-cm-cmm`은 외부 publish 대상이다. `toDTO()`는 이전에 실패하던 호출이 이제 성공해 "성공"으로 보이는 경로가 생기고, `allUserType()`의 반환 내용과 길이가 바뀐다. 저장소 내 호출은 없고 컴파일 영향도 없으나, 실패를 감지하던 외부 로직이 있다면 결과가 달라진다.
- **미검증**: 외부 소비자 동작 검증, 실제 서버 기동 후 동작 확인, 운영 배포 환경의 호출 경로 확인.
- **범위 밖 유지**: `allUserType()`의 인스턴스 메서드 성격, `DTO`의 `@Singular` 빌더 계약, `CmmResponse`의 오류 정보 처리 방식.
- **후속**: 상위 #137의 하위 #139(공개 의존성 계약 F-04), F-05~F-08은 별도 작업으로 남아 있다.

## 7. 최종 판정

Stage 1~3의 수락 기준을 모두 충족했고 검증 실패·범위 이탈·미결 설계 결정이 없었다. **PASS**로 기록한다. 외부 소비자 영향은 미검증 항목으로 명시한다.

## 8. 다음 승인 요청

1. 최종 결과보고서 승인
2. `local/devel` 통합 및 `devel` push (별도 승인)
3. GitHub #138 종료 (별도 승인)
