# #151 Stage 3 완료보고서 — 전체 build·대표 소비자·Graphify 재검증

## 1. 단계 개요

- Issue: [GitHub #151](https://github.com/NowOne/now-msa/issues/151), `provider: github`, `NowOne/now-msa`, 마일스톤 `V1.0.0`(GitHub 2 / `m100`).
- 브랜치·Worktree: `local/task151`, `../wt/task151/now-msa`.
- 단계: **Stage 3 / 3**, 상태 `STAGE_REVIEW_PENDING`.
- 승인 근거:
  - 구현계획서 v1 승인: `#151 구현계획서 v1과 Stage 1~3의 소스 수정·로컬 검증·단계 커밋을 승인합니다.`
  - 기대값 한정 수정 승인(verbatim): `승인` — 구현계획 Stage 3 기대 XML `39→42`, `CmDataMapTest` `20→23`, 기준선 `34→37`만 수정하고 Stage 3을 재실행하는 범위.
- 구현계획 rev1 SHA-256: `7b7e43e546a2b927c5aa87cfd6665d62f55123c71faeffe3afedb4a86bf47fe1`.
- Stage 3 커밋은 아직 생성하지 않았다. 상위 세션의 검증·승인 후 단계 커밋 대상이다.

## 2. 실행 명령

```bash
./gradlew :now-cm:now-cm-action:build --offline --console=plain --no-daemon

./gradlew \
  :now-cm:now-cm-webmvc:compileJava \
  :now-cm:now-cm-webmvc-upload:compileJava \
  :now-cm:now-cm-webmvc-boot:compileJava \
  :now-inter:web-common-impl:compileJava \
  --offline --console=plain --no-daemon

git diff --check
git diff --stat 23932351f -- now-cm/now-cm-action/src/main
git diff --name-only 23932351f
git status --porcelain --untracked-files=all

GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
test ! -e graphify-out/graph.html
test -s graphify-out/graph.json
test -s graphify-out/GRAPH_REPORT.md
```

- 증거 로그 디렉터리: `/private/var/folders/2_/cyts3lsd4lqbfljwvzt13z6r0000gn/T/opencode/task151-stage3-rerun.kY6yBa/`
  - `build.log`, `xml.log`, `consumers.log`, `scope.log`, `graphify.log`, `artifacts.log`

## 3. 검증 결과

| 검증 | 결과 | 근거 |
|---|---|---|
| `:now-cm:now-cm-action:build` | **exit 0**, 7s, `test`·`spotlessCheck` UP-TO-DATE | `build.log` |
| XML | **42건 = 23 + 10 + 9**, failures 0, errors 0, skipped 0 | `xml.log` |
| XML 고정 기대 게이트 | **exit 0** (42 = 42) | `xml.log` |
| 대표 소비자 4개 `compileJava` | **exit 0**, 17s, 24 executed/2 up-to-date | `consumers.log` |
| `git diff --check` | **exit 0** | `scope.log` |
| `src/main` diff | 3개: `CmActionRegistry.java`, `AbstractActionRegistry.java`, `AbstractActionExecutor.java` | `scope.log` |
| `now-cm-gen`·`docs/db` diff | **0건** | `scope.log` |
| Graphify | **exit 0**, 15:20:14–15:20:53 KST, 39,574 nodes / 93,717 edges / 2,108 communities | `graphify.log` |
| graph.json | 63,664,106 bytes, 비어 있지 않음 | `artifacts.log` |
| GRAPH_REPORT.md | 485,118 bytes, 비어 있지 않음 | `artifacts.log` |
| graph.html | **부재** | `artifacts.log` |
| `git status` | 구현계획 rev1 modified + 최종 보고서 초안 untracked만 존재. Java·테스트 추가 변경 없음 | `artifacts.log` |

## 4. 빌드/Graphify 경고

- Gradle: `Problems report`(incubating) 안내와 Gradle 10 비호환 deprecated feature 경고가 있었다. build·consumer compile은 모두 성공했으며 이번 변경이 유발한 새 경고인지 분리하지 못했다.
- Graphify:
  - `tree_sitter_sql` 미설치로 `.sql` 17개가 그래프에 기여하지 못했다.
  - 180개 파일의 syntax error로 부분 추출 경고가 있었다(주로 `build.gradle`).
  - 234개 코드 파일에서 symbol을 추출하지 못했다고 보고되었다.
  - 위 경고는 기존 저장소 전체 스캔 범위의 도구 한계이며, 이번 Stage 3의 exit code는 0이다. HTML은 생성하지 않았다.

## 5. 중단·재개 이력

1. 최초 Stage 3 `build`는 exit 0이었으나 XML 실제 42건이 계획 기대 39건과 달라 고정 게이트가 exit 1이었다.
2. 원인은 #150 커밋 `215f82257`이 기준선 `CmDataMapTest`에 3건을 추가해 23건이 된 것을 #151 계획이 20건으로 계산한 것이다. #151의 `CmDataMapTest` diff는 0건이다.
3. `hold: BLOCKED`로 중단하고 HOLD 최종 보고서 초안을 작성했다.
4. 작업지시자가 기대값만 `39→42`, `CmDataMapTest` `20→23`, 기준선 `34→37`로 수정하고 Stage 3을 재실행하는 것을 승인했다.
5. 수정된 기대값으로 위 명령을 재실행해 전 항목 PASS했다.

## 6. 승인 요청

- Stage 3 결과와 XML 42건·소비자 컴파일·범위 대조·Graphify·경고 기록을 승인해 주십시오.
- 승인 후 Stage 3 커밋 1개를 생성하고 최종 결과보고서 승인·통합·Issue 종료 절차로 진행한다.
- 소스·테스트·설정·인덱스·커밋은 이번 Stage 3에서 변경하지 않았다.
