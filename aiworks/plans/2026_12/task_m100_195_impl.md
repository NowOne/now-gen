# 구현계획서 v1 — 인가 Aspect 테스트 실행 복구 (#195)

## 1. 기준·승인 게이트

- Issue: [github:NowOne/now-msa#195](https://github.com/NowOne/now-msa/issues/195), 마일스톤 `V1.0.0` / 문서 `m100`.
- 브랜치 `local/task195`, 기준 `cc9700c8efd48a2d58318c62c5c4741338eb3eb9`, Worktree `D:/now_works/wt/task195/now-msa`.
- 수행계획 v1 D1~D5·§5·Stage 1~3은 사용자 **“수행계획 v1을 batch 모드로 승인”**으로 승인받았다.
- 승인된 수행계획 SHA-256: `0CB1CC37B20E4C8AD0A318F3A33538D8D70EEAEEF7E715F7F91DB1C6445C8225`. 해당 본문은 변경하지 않는다.
- 이 문서는 별도 구현계획 **초안**이다. **본 구현계획·아래 테스트 수정·검증·Stage 로컬 커밋에 대한 명시적 승인 전 소스 수정·커밋하지 않는다.**
- 분류 `BUG_FIX·TEST·DOCUMENTATION`, HIGH, Batch 요청. 수행계획 front matter와 WSM의 승인 범위를 유지하며 3단계를 확대하지 않는다.

## 2. 구현 계약·허용 경로

코드 변경은 다음 한 파일뿐이다.

`now-cm/now-cm-graphql-controller/src/test/java/com/nowone/cm/graphql/controller/GqlSchemaMappingAspectTest.java`

1. 현재 75/95/112/128/144/168/185행의 `when(userInfo.getCompOid()).thenReturn(COMP_OID);` 7개를 제거한다. 실제 수정 시 줄 이동을 감안해 메서드·구문을 대조한다.
2. 참조가 없어지는 `COMP_OID` 상수만 제거한다.
3. 로그인 식별자는 현행 `getOid()`·권한 검사 계약을 사용하므로 불필요한 회사 식별자 스터빙을 제거한다는 한국어 설명을 필요한 위치에 추가한다.
4. 기존 8개 `@Test`, assertion·verify·mock 종류·입력·fixture 클래스·100회 반복을 보존한다. 운영 Aspect는 변경하지 않는다.
5. Mockito strictness를 유지한다. `LENIENT`, `lenient()`, `@Disabled`, 예외 무시·단정 삭제·테스트 필터로 실패 숨김 금지.
6. 필요한 포맷은 이 파일에만 한정한다. 모듈 전체 spotlessApply·자동 리팩토링·다른 파일 정리는 금지한다.
7. 의존성은 현재 전이 공급을 유지한다. SLF4J API/로깅 provider 추가·build.gradle·버전·운영 인가 정책 변경 금지.

문서·로컬 산출물 경로는 수행계획 §5를 그대로 따른다. 작성 소유자는 테스트 작성 담당 한 명과 문서·WSM 담당 오케스트레이터로 분리하며 같은 파일을 병렬 수정하지 않는다.

## 3. Stage 1 — 엄격 스터빙 복구

- 입력: 승인된 계약, 기존 XML 기준선 tests=21/failures=7/errors=0/skipped=0. 해당 7건 모두 미사용 getCompOid 구문을 지목한다.
- 작업: §2의 구문 7개·상수 제거, 설명·파일 한정 포맷. 신규 테스트나 운영 변경 없이 기존 실패 검증 자체를 복구한다.
- 검증 담당: 테스트 작성 담당. 명령·종료 코드·로그·Aspect XML을 반환한다. 오케스트레이터는 실제 diff·테스트 수·검증 구문 보존을 확인한다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test --tests "com.nowone.cm.graphql.controller.GqlSchemaMappingAspectTest"
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJavaCheck
git diff --check
```

- 성공: Aspect **8/8**, failures/errors/skipped 0, 포맷·diff 종료 0. 필터 결과는 전체 모듈 통과로 보고하지 않는다.
- 산출물: `.scratch/workflow/task195-stage1-*` 로그·XML, `aiworks/working/2026_12/task_m100_195_stage1.md`.
- 성공 후에만 테스트·Stage 1 보고·계획·당일 todo를 명시적으로 stage하여 첫 로컬 Stage 커밋을 만든다. 새 검증 실패가 나면 자동 수정/재시도하지 않고 중단한다.

## 4. Stage 2 — 전체 회귀·모듈 build

- 소스 추가 수정 없음. 작성 담당의 diff·로그를 회수한 정착 상태에서 오케스트레이터가 실행한다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:build
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:dependencyInsight --dependency slf4j-api --configuration testRuntimeClasspath
```

- 성공: build 종료 0, 실제 XML 3종 합계 **21/21 이상**, failures/errors/skipped 0. Batch11·바인더2·Aspect8의 기존 개별 수를 보존한다.
- build의 필터 없는 모듈 test로 Stage 1의 필터를 해제한 전체 실행을 확인한다. UP-TO-DATE면 실제 실행으로 부풀리지 않고 코드·입력·XML 유효성을 대조한다.
- API가 `now-cm-graphql`을 통해 testRuntimeClasspath에 공급됨을 확인한다. 현재 조회 버전은 2.0.20이며 이를 새 버전 선언으로 고정하거나 변경하지 않는다. 예기치 않은 해석 변화는 분석·보고 후 범위 판단을 요청한다.
- 기존 dry-run과 테스트 목록에 GenTest가 없음을 확인했다. 루트 build/test·GenTest·서버/DB 검증은 실행하지 않는다.
- 산출물: `.scratch/workflow/task195-stage2-*` 로그·XML, `task_m100_195_stage2.md` 및 Stage 2 보고 로컬 커밋.

## 5. Stage 3 — 정착 상태 리뷰·Graphify·최종 보고

- 오케스트레이터는 실제 한 파일 diff를 수행계획 D1~D5 및 Java 규칙에 대조한다. 정적 독립 리뷰는 테스트·단정·strictness 보존 및 범위 이탈에 집중하고, 리뷰 발견을 추정만으로 수정하지 않는다.
- 코드가 바뀌지 않으면 Stage 1/2의 성공 근거를 재사용한다. 이후 수정이 필요한 경우 자동 진행을 멈추고 승인 범위와 재검증을 확인한다.

```powershell
$env:GRAPHIFY_VIZ_NODE_LIMIT = "0"
graphify update .
git diff --check
git status --short
```

- Graphify HTML 생성·새 패키지 설치·강제 Git 추가 금지. 그래프 출력·추출 경고·성공 여부·실제 변경 파일 수를 확인한다. 검증 실패/예산 초과면 중단한다.
- 산출물: `task_m100_195_stage3.md`, `aiworks/report/2026_12/task_m100_195_report.md`, 당일 todo·WSM. 문서·소스 허용 범위 대조 후 최종 Stage 로컬 커밋을 만든다.
- 최종 보고에는 자동 승인 Stage 목록과 직접 승인 이력, 실제 명령·종료 코드·XML 증거, SLF4J/Mockito 원인 구분, 실제 프록시·인가 정책 미검증 및 #196 경계를 명시한다.
- `FINAL_REPORT_DRAFTED`에서 최종 승인을 요청한다. merge·push·Issue 종료·작업 공간 정리는 하지 않는다.

## 6. 자동 진행·중단·롤백

- 각 Stage는 성공 명령 종료 0·신규 실패 0·허용 파일 내 diff·단계 보고·Stage 커밋을 모두 확인한 뒤 `사전 일괄 승인(수행계획 v1 §6 승인)`으로만 전이한다.
- 예산은 자동 실행 시작부터 120분·30파일·6커밋이다. WSM에 실제 시작 시각과 커밋·파일 목록을 남긴다.
- 강제 중단 7종은 수행계획 §6과 동일하다. 실패를 기존 문제로 넘기거나 범위 확장·새 의존성·전역 포맷을 대안으로 적용하지 않는다.
- 중단 Stage는 커밋하지 않는다. 성공 Stage까지만 보존하고 보고서 최상단에 사유·필요한 승인을 명시한다.
- 롤백 단위는 Stage 커밋이다. 실제 revert·브랜치/Worktree 삭제는 별도 승인 대상이다. reset --hard·clean 금지.

## 7. 현재 승인 요청

**구현계획서 v1, §2의 테스트 한 파일 수정·파일 한정 포맷, §3~5의 지정 검증·문서·Stage별 로컬 커밋을 승인**해 달라.

이미 승인된 수행계획의 **Batch Stage 1~3 사전 일괄 승인**을 사용하며, 본 승인은 최종 결과 승인·merge·push·Issue 종료·Worktree 삭제를 포함하지 않는다.
