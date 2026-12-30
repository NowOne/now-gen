# 중단 결과보고서 — 테스트 복구·범위 검사 도구 오류 (#195)

> **후속 상태:** 사용자 “승인”으로 소스 추가 변경 없는 UTF-8 범위 재검증 및 기존 Stage 1~3 재개를 승인받았다. `2026-12-05T18:04:38+09:00` 재검증 종료 0, 승인된 정확한 diff·동일 Aspect8/8 XML·diff-check를 확인했다. 아래는 중단 당시의 이력으로 보존하며 최종 결과는 후속 버전 보고서에 기록한다.

> **Stage 1 자동 진행 중단, 미커밋.** Aspect 테스트 **8/8**·포맷 검사 명령은 종료 0이었으나, 후속 소스 범위 비교 스크립트가 종료 1을 반환했다. Batch의 검증 실패 중단 원칙에 따라 Stage 1 커밋·Stage 2 진입을 하지 않는다.

## 1. 작업·승인

- Issue [github:NowOne/now-msa#195](https://github.com/NowOne/now-msa/issues/195), `m100`, `local/task195`, 기준 `cc9700c8e`.
- 사용자 “수행계획 v1을 batch 모드로 승인” 및 후속 “승인”으로 별도 구현계획·테스트 한 파일 수정·지정 검증·Stage 로컬 커밋 승인을 받았다.
- 현재 `STAGE_IMPLEMENTING`, Stage 1/3, `hold=BLOCKED`. 자동 승인된 Stage 0개, Stage 커밋 0개.
- 적용 Skill: Hyper-Waterfall·Skill Router·Verification Planning·Diagnosing Bugs·Java Coding Standards. 최종 Code Review는 아직 미실행.

## 2. 실제 변경·성공한 검증

- 허용 테스트 `GqlSchemaMappingAspectTest.java`에서 미사용 `getCompOid()` 스터빙 7개와 `COMP_OID` 상수를 제거하고 한국어 설명을 추가했다.
- 기존 assertion·verify·8개 테스트·Mockito 엄격성·운영 코드·의존성을 변경하지 않았다.
- `.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:spotlessJava` 종료 0. 포맷 출력과 허용 파일을 대조했으며 내용 차이는 없고 줄바꿈 형식만 달랐다. 해당 파일에만 준비된 포맷 출력을 반영했다. 모듈 전체 Apply는 하지 않았다.
- 다음 결합 명령 종료 **0**, 실제 `compileTestJava`·`test` 실행. XML은 tests=8/failures=0/errors=0/skipped=0.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-graphql-controller:test --tests "com.nowone.cm.graphql.controller.GqlSchemaMappingAspectTest" :now-cm:now-cm-graphql-controller:spotlessJavaCheck
```

- 근거: `.scratch/workflow/task195-stage1-format-prepare.log`, `.scratch/workflow/task195-stage1-test-format.log`, 대상 `build/test-results/test/TEST-com.nowone.cm.graphql.controller.GqlSchemaMappingAspectTest.xml`.
- 전체 모듈 21건의 수정 후 검증·build는 **아직 미실행**이다. 기존 21건/7실패 조사 결과를 최종 성공으로 대체하지 않는다.

## 3. 중단 원인·진단

- 후속 PowerShell 스크립트가 `git show HEAD:<테스트 경로>`를 문자열로 받아 승인된 정확한 구문 변경과 대조하는 과정에서 `Source change exceeds approved exact diff` 예외로 종료 **1**이었다.
- 실패 후 소스를 수정하지 않고 실제 `git diff`와 같은 비교의 UTF-8 명시 진단을 확인했다. **`[Console]::OutputEncoding=[Text.UTF8Encoding]::new($false)`를 명시하면 승인된 정확한 diff와 일치**했다.
- 실제 diff는 상수→설명 한 곳과 스터빙 7개 제거뿐이다. 처음 비교 실패는 Git 출력의 한글 디코딩 차이에 의한 도구 오류로 확인했으며, 테스트 실패나 실제 범위 초과로 판정하지 않는다.
- 그렇더라도 종료 1 검증을 임의로 무시해 Batch를 계속하지 않는다. Stage 1은 미완료·미커밋으로 유지한다.

## 4. 재개 승인 요청

**소스 변경 없이 UTF-8을 명시해 범위 검사를 다시 수행하고, 성공 시 기존 승인된 Stage 1~3을 재개**하도록 승인해 달라.

- 수행·구현계획의 파일 범위·D1~D5·예산은 유지한다. 도구 인코딩 명시 외 구현 대안은 추가하지 않는다.
- 정착 소스가 같으면 이미 성공한 8/8·포맷 증거를 재사용하고, Stage 2에서 전체 21건·build를 검증한다.
- 재개 후 소스 변경에 따른 Graphify 갱신을 수행한다. 현재는 중단으로 미실행이며 HTML은 생성하지 않았다.
- 최종 승인·merge·push·Issue 종료·Worktree 정리는 여전히 별도다. 원본·다른 Worktree·외부 시스템은 변경하지 않았다.
