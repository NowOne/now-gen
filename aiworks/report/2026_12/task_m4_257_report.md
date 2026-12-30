# [#257](https://github.com/NowOne/now-msa/issues/257) AM과 관리자 서버 초기 품질 기준선

관리자 서버가 기동에 사용하는 카탈로그의 중복 사본을 제거한 뒤 AM 인가 54건과 관리자 서버 3건이 두 번 모두 통과했다. 추가 서비스는 두 차례 모두 45건 통과, 2건 실패, 1건 비활성이다. 서비스의 통과율 비교는 보류한다.

[마일스톤 4](https://github.com/NowOne/now-msa/milestone/4) · `local/task257` · [통합계획 v1](../../plans/2026_12/task_m4_257.md) · Standard MEDIUM · INTERACTIVE

## 무엇을 측정했나

[수집기](../../../scripts/quality/collect_am.py)가 추적 소스와 검사 목록을 고정한 다음, 명령을 실행하기 전에 기존 XML을 따로 보관한다. 새 XML의 클래스·사례·합계를 대조하고 명령 종료 코드와 함께 [v1 판정 규칙](../../../docs/manual/quality/quality-metrics.md)에 넘긴다.

```text
[후보·환경·검사 목록 고정] → [기존 XML 격리] → [A 실행] → [B 실행] → [동일 조건으로 반복]
    A  AM 인가와 관리자 조립 → 두 모듈 모두 통과 → READY
    B  추가 서비스 검사     → 실패와 비활성 보존 → HOLD
```

[측정 목록](task_m4_257/manifest.json)에 AM 11개 모듈의 선언 수, 필터와 전체 클래스명이 있다. 직접 선언한 `@Test`는 총 119개다. inter-default 54개, service-default 48개, graphql-service-default-controller 17개, 나머지 8개 모듈은 각각 0개다. 서비스의 비활성 선언은 48개 중 하나다. GraphQL 컨트롤러는 선언만 조사했다. 관리자 서버는 별도 프로젝트로 집계했다.

- 측정 커밋 `2a296382dc8439a343103883ec3c71e0d98c4196`, 트리 `fdd1953e291611d3d125fbfd17b13a27f1bd427a`. 실행 전후 변경이 없었다. 이후 검증 커밋에는 측정 근거와 할 일만 추가했다.
- macOS 27.2.1 arm64 · Homebrew JDK 25.0.2 · Gradle Wrapper 9.1.0. `python3 -B scripts/quality/collect_am.py`로 태스크 사전 확인 후 A1 → B1 → A2 → B2 순서로 실행했다. 명령별 고유 ID와 상대 경로, 현재 XML 40건의 해시를 원본과 대조했다.
- 두 회차 모두 누락·오래된 결과 혼입·빈 클래스·손상·예상 밖 클래스가 없었다. A는 1회에 기존 XML 6개, 2회에 7개를 격리했다. 수정 전 관리자 검사가 차단되어 첫 실행 직전에만 관리자 XML이 없었다. B는 각 13개를 격리했다.

| 대상 | 1회차 | 2회차 | 두 회차 판정 |
| --- | --- | --- | --- |
| A · AM 인가 6클래스 | 54/54 통과 | 54/54 통과 | 실패·오류·건너뜀 0 |
| A · 관리자 조립 1클래스 | 3/3 통과 | 3/3 통과 | 실패·오류·건너뜀 0 |
| A · 합동 명령 | [종료 0 · 14.510초](task_m4_257/A1.json) | [종료 0 · 15.396초](task_m4_257/A2.json) | PASS · 100% → 100% |
| B · 추가 서비스 13클래스 | [종료 1 · 2.324초](task_m4_257/B1.json) | [종료 1 · 2.249초](task_m4_257/B2.json) | FAIL · 각 45/47 통과, 2실패, 1건 건너뜀 |

[비교 결과](task_m4_257/comparisons.json)에서 A는 READY, 변화량 0.0%p다. B는 실행된 47건의 통과율이 각각 95.74%이며, 비활성 사례 때문에 HOLD · INCOMPLETE로 변화량은 null이다. 수집기 종료 1은 B의 실패를 반영했다. `python3 -B scripts/quality/metrics.py <1회차.json> <2회차.json>`은 A에서 0, B에서 3을 반환했다.

사례 집합·결과·예외 유형은 두 회차에서 같았다. A는 1회에만 관리자 compileTestJava를 실행했고 전체 태스크 224개 중 3개와 2개를 각각 실행했다. B는 매번 29개 중 1개를 실행했다. 실행 시간 차이는 A +0.886초, B −0.075초로 원인을 특정할 근거가 없어 성능 변화로 해석하지 않았다.

## 서비스에 남은 사례

사본을 제거하기 전 `60ed96204`의 두 회차와 제거 후 두 회차에서 48건의 상태, 예외 유형, 실패 메시지와 건너뜀을 대조했다. 차이가 없었다. [#50](https://github.com/NowOne/now-msa/issues/50)·[#51](https://github.com/NowOne/now-msa/issues/51)의 도메인 수정은 제외했다.

| 클래스 · 사례 | 확인한 현상 | 근거 |
| --- | --- | --- |
| AmPermHashEventListenerTest · onEdited_whenException_shouldFallbackToClearAll | 사용하지 않은 모의 동작 설정으로 UnnecessaryStubbingException | [1회](task_m4_257/b599347406454024a67d7c14072c8a04/com.nowone.am.service.event.AmPermHashEventListenerTest.json) · [2회](task_m4_257/c0730220a1ad45729e7e2e89bdbde2d0/com.nowone.am.service.event.AmPermHashEventListenerTest.json) |
| AmResourceEventListenerTest · onAdded_shouldUpdateChildrenPath_whenParentExists | 기대한 updateChildrenPath 호출이 없어 WantedButNotInvoked | [1회](task_m4_257/b599347406454024a67d7c14072c8a04/com.nowone.am.service.event.AmResourceEventListenerTest.json) · [2회](task_m4_257/c0730220a1ad45729e7e2e89bdbde2d0/com.nowone.am.service.event.AmResourceEventListenerTest.json) |
| DefaultAmRoleSubjectServiceTest · edit_shouldNormalizeTimeFields | [기존 Disabled 선언](../../../now-am/now-am-service-default/src/test/java/com/nowone/am/service/impl/DefaultAmRoleSubjectServiceTest.java#L112)으로 건너뜀 | [1회](task_m4_257/b599347406454024a67d7c14072c8a04/com.nowone.am.service.impl.DefaultAmRoleSubjectServiceTest.json) · [2회](task_m4_257/c0730220a1ad45729e7e2e89bdbde2d0/com.nowone.am.service.impl.DefaultAmRoleSubjectServiceTest.json) |

## 변경과 자체 검증

- Hyper-Waterfall과 Skill Router로 승인 범위를 확인했다. TDD와 코드 리뷰를 적용해 누락, 종료 코드 충돌, 오래된 XML, 클래스 표시명과 사례 중복을 확인했다. 초기 후보에서 클래스 표시명 4개를 제외하던 오류는 소스의 선언과 사례별 전체 클래스명을 대조해 해결했다.
- 작업지시자의 추가 승인으로 [관리자 빌드](../../../now-mvc-server/now-admin-mvc-server/build.gradle#L206)가 복사하는 [문서 원본](../../../docs/manual/a2ui/catalog/a2ui-admin.catalog.json)과 동일한 서버 리소스 사본만 제거했다. `./gradlew --offline --console=plain :now-mvc-server:now-admin-mvc-server:processResources --rerun`이 중복 오류 종료 1에서 종료 0으로 바뀌었다. 산출물과 원본은 바이트 단위로 같다.
- `python3 -B -m unittest discover -s scripts/quality -p 'test_*.py' -v` 36건 통과. Git 공백 검사 통과. Graphify 갱신은 종료 0이며 일부 Gradle 파일 등은 심벌이 추출되지 않아 직접 대조했다. 전체 문서 보조 검사에는 원본부터 있던 `docs/modules/now-hr.md`의 관리자 모듈 참조 오류 1건이 남아 있다.

## 검증과 승인

[독립 검증 1회차](../../working/2026_12/task_m4_257_verify.md)에서 별도 검증자가 세 후보의 XML 118건을 대조하고 같은 검사를 반복해 FINAL PASS를 판정했다. 2026-12-15 작업지시자는 FINAL 1회차 PASS 보고 직후 이 대화에서 “승인”으로 #257의 구현과 측정 결과를 최종 승인했다. 서비스 실패 수정, 로컬 병합, 원격 반영, 이슈 종료와 작업 공간 정리는 별도 범위다.
