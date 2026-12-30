# #405 설정 기반 공통 폼과 HR 적용 결과

사용자와 부서의 상세 메뉴는 읽기 전용으로 열리고, 수정 메뉴는 같은 대상을 다시 선택해도 최신 값을 조회한다. 크게 보기에서 닫으면 같은 폼으로 돌아온다. 사용자 삭제와 부서 등록·사용 여부 변경·부서 메타 관리는 연결하지 않았다. 기존 WebUI 번들, 서버 소스, 스키마와 권한 설정은 변경하지 않았다.

[요구사항](https://github.com/NowOne/now-msa/issues/405) · [승인 범위와 계획](../../plans/2026_12/task_m6_405.md) · [화면 구성과 예외](../../../docs/architecture/now-js.md#설정으로-만드는-등록상세수정-폼) · [브라우저 검사](../../../now-ui/now-js/examples/verify-actions.mjs)

## 검증 1회차 · FINAL

- 검증 HEAD 3a0e7c4d3714eb8b2fec4717ea05cbeb18a4fda4 · 트리 14813e2d43e3d107c5395ba0e216053dc617e13d
- 판정 PASS

### 대상과 독립성

- 2026-12-21 채팅의 #405 Batch 요청과 이슈 §7. Full HIGH, 1단계. 계획과 규칙은 구현 커밋 기준이다.
- Windows의 D:/nowworks/wt/task405/now-msa, local/task405. 기준 2c52fb4ce492b74361c4dad6cd6659429f3a5185에서 구현 3a0e7c4d3714eb8b2fec4717ea05cbeb18a4fda4까지, 트리 14813e2d43e3d107c5395ba0e216053dc617e13d.
- 구현에 참여하지 않은 /root/verify405가 2026-12-21 23:59:35부터 12-22 00:00:12까지 한국 시각 기준으로 검증했다. FINAL 1회차 PASS.

### 수락 조건과 설계 검토

| 조건 | 관찰 결과 | 판정 |
| --- | --- | --- |
| AC-01 설정과 값 보호 | [공통 폼](../../../now-ui/now-js/src/ui/form/crud-form.ts)과 [필드](../../../now-ui/now-js/src/ui/form/entity.ts)는 설정 순서를 따르고 [HR 계약](../../../now-ui/now-js/src/pages/hr/shared/entities.ts)에서 지원 속성을 제한한다. 별도 예제에서 기본 코드 a, 필수 오류, 읽기 전용 원문 유지와 상세 전용 표시를 확인했다. 변경된 전화번호에 별표가 남으면 요청 0건이다. | PASS |
| AC-02 업무 동작 | H2에서 첫 목록 8명, 사용자 등록·수정과 메모 복원, 두 사용자 메타 CRUD와 소유자 분리, 부서 4건과 이름·메모·상위 이동 복원을 확인했다. 사용자 삭제 요청은 없었다. | PASS |
| AC-03 제출과 오류 | Chrome에서 메타 등록 1회, 삭제 취소 시 추가 요청 0회, 승인 시 삭제 1회였다. GraphQL 거부 후 입력을 보존하고 저장 확인 후 목록 실패를 따로 알린다. 결과 미확정 시 재전송하지 않는다. | PASS |
| AC-04 전환 | U004 선택 복원, 메타 삭제 후 상세 초기화, 공통 Grid의 마지막 쪽 보정, 트리 상태, 이탈 취소와 지연 응답 차단을 확인했다. 모달 닫기 후 초안, 한영 전환 후 오류와 입력이 유지됐다. 메타 자체는 페이징이 없다. | PASS |
| AC-05 회귀 | Chrome 159.0.8154.108에서 모의 화면과 격리 관리자 서버를 검사했다. 독립 소비자 빌드와 SPA, 문서 검사도 통과했다. | PASS |

### 검사와 회귀 비교

- Windows에서 `python -B scripts/worktree.py ui --install`로 기준선 198건, `python -B scripts/worktree.py ui`로 변경 후 36파일 199건을 확인했다. 타입·생성 계약 대조, lint, 서식, 앱·라이브러리·독립 소비자·SPA 빌드를 포함한다. 원본은 aiworks/.scratch/baseline405.log와 build/ui405c.log다.
- now-ui/now-js에서 `node examples/verify-actions.mjs`를 실행했다. 상세 이름 입력 가능과 마스킹 전화번호 오류 누락을 먼저 재현했다. 수정 후 actions, entities, editing, widget-state, locales, renderer, widgets, admin, am을 각각 두 차례 실행했다. build/*-2.log, *-final.log, action3.log, form-probe.log를 대조했다. 추가한 삭제 확인은 action3과 최종 회차에서 검사했다.
- [관리자 JAR 검사](../../../scripts/test/nowjs-pages.cjs)는 worktree.py gradle의 관리자 bootJar에 -PnowJsSpa=true를 적용했다. 초기에 기본 Chromium이 없어 설치된 Chrome 경로를 CHROME_PATH에 지정했다. build/admin405b.jar와 /nowjs-check, NOWJS_TEST_SPA=spa에서 NOWJS_PAGE_TEST를 both와 entities로 달리해 NowJsViteJarTest.packagedSpaUsesRegisteredGet을 각각 --rerun으로 실행했다. build/jar405b.log, h2405both.log, h2405entities.log와 evidence405both, evidence405entities의 브라우저 기록이 근거다.
- `python -B scripts/check_workflow.py --base 2c52fb4ce`와 `python -B scripts/quality/waterfall.py scope --impact --base 2c52fb4ce --risk HIGH`를 실행했다. build/work405.log와 impact405.log에서 문서 오류 0건, 등록 Java·DB 도메인 0건을 확인했다. 별도 도메인 Gate는 해당하지 않는다.
- 독립 검증자가 actions와 entities를 직접 재실행해 각각 종료 0을 확인했다. 17파일과 실행 전후 트리가 일치했고 git diff --check도 통과했다. 나머지 검사는 위 원본을 대조했다. 차단 결함과 단언 완화는 없었다.

### 잔여 위험과 승인

지원 속성을 확장할 때는 관리용 조회·변경 문서와 업무 예외를 함께 검토한다. 서버 인가와 마스킹 정책은 기존 계약을 유지한다. 운영 데이터는 사용하지 않았다.

기본 예산 120분·35파일·6커밋 중 보고 포함 약 21분, 18파일, 2커밋. 이후 승인된 통합과 종료 기록은 아래와 같다.

### 최종 승인과 통합

2026-12-22 작업지시자가 26261bae5를 최종 승인하고 로컬 통합·Graphify 갱신·종료를 지시했다. local/devel 병합 187261a96의 트리는 승인본과 일치한다. report_pilot은 승인본의 문장형 검증 기록을 읽지 못했다. 상태 파일과 승인본·통합본의 검증 회차, 구현 커밋, 트리, 독립 PASS와 보고서 외 차이 없음을 직접 대조했다. 이 기록에서 검증 요약 두 줄을 표준 형식으로 추가했다.

통합 후 단위 199건과 Chrome actions, entities, editing, widget-state가 통과했다. Graphify는 변경 파일 20개를 재분석하고 그래프와 보고서를 갱신했다. 노드 57,045개, 연결 145,557개다. forms.test.mjs에서는 별도 심볼이 추출되지 않았다. [GitHub #405](https://github.com/NowOne/now-msa/issues/405)는 한국 시각 00시 05분 20초 CLOSED·COMPLETED로 확인했다. 원격 push와 Worktree 정리는 수행하지 않았다.
