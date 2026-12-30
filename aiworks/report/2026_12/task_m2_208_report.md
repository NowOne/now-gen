# #208 최종 결과보고서 v3 — 선언 길이 검사 유지

[변경계획 v3](../../plans/2026_12/task_m2_208_v3.md)에 따라 실험용 `CmPayloadSizeLimitFilter`는 기존 선언 길이 검사만 수행한다. POST·PUT·PATCH의 `Content-Length`가 설정 상한보다 크면 기존 `400`과 `Bad Request.`를 반환한다. 선언 길이가 상한 이하거나 알려지지 않았으면 원래 요청을 그대로 전달한다. 필터는 본문을 읽지 않고 요청 래퍼를 만들지 않는다.

고정 기준 `4c32cfac4` 대비 운영 필터에는 동작을 명확히 설명하는 주석 한 줄만 변경됐다. 세션 `getSession()` 계약, 운영 프록시·서버 설정 및 기존 요청 파서에는 변경이 없다. **실제 바이트와 길이 미지정 본문에 새 상한을 적용하지 않는다.**

- 집중 테스트: 선언 길이 초과, 상한과 동일, 길이 미지정, 대상 외 메서드, 본문 미소비 등 7건·실패 0건. 변경 두 Java 파일만 포맷하고 `w/crlf` 일관성과 Spotless 통과를 확인했다.
- 오프라인 전체 모듈 빌드 종료 `0`, **18건**(선언 길이 7건·기존 11건), 실패·오류·건너뜀 각 `0`. Spotless 및 Graphify 종료 `0`, 그래프 HTML 미생성. 근거: `task208-v3-build.log`, `task208-v3-graphify.log`, 대상 모듈 JUnit XML. 기존 SQL·Groovy 그래프 추출 경고는 남았다.
- v2의 병합은 승인 후 취소했다. `local/devel` 기존 커밋과 미추적 평가 파일이 보존됐으며, 이 보완본은 승인받기 전까지 로컬 통합·push·Issue 종료하지 않는다.

## 이전 v2 결과 — 보존 기록, 최종 적용 대상 아님

- [GitHub #208](https://github.com/NowOne/now-msa/issues/208) · `m2` · `local/task208` · 고정 기준 `4c32cfac4`.
- [범위 조정 v2](../../plans/2026_12/task_m2_208_v2.md)에 따라 원시 본문 읽기 상한만 개선했다. 기존 선언 길이 사전 검사와 `400`, 설정값·대상 메서드, 폼 및 multipart 파서, 기존 암호화 요청 래퍼를 유지했다.
- 세션 생성 변경은 작업지시자 결정으로 원복했다. 기준과 비교해 `CmRequestContextFilter` 코드 및 세션 전용 테스트의 최종 diff가 없으며, 실제 세션 ID를 사용하는 기존 `getSession()` 동작과 이력 저장은 변경하지 않았다.

| Stage | 검증 |
|---|---|
| [1](../../working/2026_12/task_m2_208_stage1.md) | `409d23cb1` · 세션 테스트 10건 통과 후 Batch 자동 승인. 이후 범위 변경으로 이 단계의 세션 변경은 원복했다. |
| [2](../../working/2026_12/task_m2_208_stage2.md) | `2bb763f96` · 세션 원복 및 본문 테스트 21건, Spotless·Graphify 통과. |
| [3](../../working/2026_12/task_m2_208_stage3.md) | 폼·multipart·암호화 래퍼 회귀 추가. 대상 모듈 최종 빌드·Spotless·Graphify 통과. 전체 테스트 **35건**(본문 24건, 기존 11건), 실패·오류·건너뜀 각 **0건**. |

Stage 1~3은 사전 일괄 승인에 따른 자동 흐름으로 완료했다. 중단 시엔 사용자가 개별 재개를 승인했고, 세션 작업의 원복 범위도 별도로 승인했다. [Stage 2의 재발 방지 절차](../../working/2026_12/task_m2_208_stage2.md#windows-줄바꿈-재발-방지)에 부분 편집·원복 이후 변경 파일만 포맷하고 검증하는 방법을 남겼다. 최종 근거는 `task208-stage3-build.log`, `task208-stage3-graphify.log` 및 모듈 JUnit XML이다.

운영 프록시의 요청 입장 상한, 컨테이너 폼·multipart 파싱 한도, 기존 암호화 래퍼의 캐시 한도는 별도다. 읽지 않은 본문이나 이미 응답이 커밋된 요청의 전송 수준 거부를 보장하지 않는다. 실제 운영 컨테이너·프록시·부하·메모리의 변화는 미검증이다. 범위 조정 외에 운영 설정, 저장소, 공개 API는 변경하지 않았다.

최종 보고서 승인, 통합, push, Issue 종료는 별도다. 롤백은 계획된 Stage 커밋 단위이며 실제 롤백은 별도 승인한다.

## 부록 — Stage 1 최초 중단 기록

**중단 사유:** 제외 경로 테스트가 `AbstractWebmvcFilter`에 선언된 `protected setExcludeUrls(String)`를 다른 패키지의 테스트에서 직접 호출한다. `CmRequestContextFilterTest.java:162`에서 접근 제어 오류가 발생했으며 아직 런타임 동작을 검증하지 못했다.

- GitHub #208 · `m2` · `local/task208` · `STAGE_IMPLEMENTING / BLOCKED`
- `.\gradlew.bat :now-cm:now-cm-webmvc:test --tests 'com.nowone.web.mvc.cm.filter.impl.CmRequestContextFilterTest' --offline --console=plain` 종료 `1`. `:now-cm:now-cm-webmvc:compileTestJava`에서 실패해 신규 테스트 실행과 결과 XML은 없다. 승인된 두 Java 파일에만 지정한 Palantir 적용은 종료 `0`이었다. `spotlessCheck`, Graphify, Stage 2~3은 미실행이다.
- 승인된 세션 필터와 테스트 파일의 미커밋 변경은 Worktree에 보존했다. 신규 커밋·통합·Issue 조작은 하지 않았다.
- **재개 조건:** 승인된 테스트 파일 안에서 테스트 전용 하위 클래스로 제외 경로를 구성하도록 수정하고, 동일 검증을 재실행하는 승인이 필요하다. 운영 소스의 공개·접근 범위를 확장할 필요는 없다.
