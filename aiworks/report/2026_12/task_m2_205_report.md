# #205 최종 결과보고서 v1 — 비밀번호 검증 진단정보 보호 및 회귀 테스트

## 1. 작업 및 승인 상태

| 항목 | 값 |
|---|---|
| 공식 원본 | [GitHub NowOne/now-msa #205](https://github.com/NowOne/now-msa/issues/205) / 담당자 `NowOne` |
| 마일스톤 | `m2` (`V1.0.0`, GitHub #2) |
| 작업 브랜치·기준 | `local/task205` / 변경 전 `d12e60367`, 마지막 구현 커밋 `6862fcbd2` |
| 절차 | HIGH · Interactive. 수행계획서에 Batch 범위가 제안됐으나 명시적 일괄 승인이 없어 Stage 1~3을 모두 개별 승인으로 진행했다. 자동 승인 단계는 없다. |
| 현재 상태 | `FINAL_REPORT_DRAFTED`. Stage 3 결과 및 최종 문서 작성·로컬 커밋은 승인되었다. 이 보고서의 최종 승인, 통합·push·Issue 종료는 미승인이다. |

[수행계획서 v1](../../plans/2026_12/task_m2_205.md) · [구현계획서 v1](../../plans/2026_12/task_m2_205_impl.md). Hyper-Waterfall·Workflow State Manager와 Skill Router를 절차에 적용했고, 검증 설계에는 `verification-planning`, Java 변경에는 `java-coding-standards`를 적용했다.

## 2. 구현 및 수락 조건

| 단계 | 결과 | 증거 |
|---|---|---|
| Stage 1 — 진단정보 보호 | DTO·빌더의 진단 출력은 각 타입 이름만 남는다. 반복 오류 인자는 필드 식별자와 임계값으로 제한하고 기존 오류 코드는 유지했다. 운영 메시지 번들 5개의 `{0}`, `{1}`을 맞췄다. | `409d2af99` · [단계 보고서](../../working/2026_12/task_m2_205_stage1.md) |
| Stage 2 — 규칙·선택 데이터 계약 | 잘못된 숫자·범위·정규식 설정을 일반 입력 위반과 구분하고, 진단에 구성값 원문을 전달하지 않는다. `ValidTarget.get`은 추가 데이터·키가 없으면 `null`을 반환한다. 정상 설정의 입력 위반 코드와 기존 개수 규칙의 비활성화 조건은 유지했다. | `a63f80bd7` · [단계 보고서](../../working/2026_12/task_m2_205_stage2.md) |
| Stage 3 — 소비자 회귀 검증 | 실제 규칙을 연결한 `initPassword(..., true)`가 정상 입력에서는 인코딩된 값만 저장 요청으로 전달하고, 정책 위반 시 인코딩 및 저장을 호출하지 않는 것을 확인했다. 외부 의존성은 테스트 대역으로 격리했다. | `6862fcbd2` · [단계 보고서](../../working/2026_12/task_m2_205_stage3.md) |

이슈에 명시한 수락 조건을 승인 범위 내에서 충족했다. 공개 API 시그니처, 비밀번호 소비자의 운영 소스, Gradle 설정, DB/스키마를 변경하지 않았다. 진단 계약 변경에 따라 반복 오류 메시지 인자의 기존 세 자리 형식에 의존하는 저장소 밖 소비자는 호환성을 확인해야 한다.

## 3. 최종 검증

```powershell
.\gradlew.bat --offline --no-daemon --console=plain :now-cm:now-cm-validator:build :now-inter:common-impl:test :now-inter:common-impl:spotlessCheck :now-cm:now-cm-web:processResources :now-cm:now-cm-webmvc-boot:processResources
```

- 종료 **0**. 대상 모듈 빌드, 두 Java 모듈 Spotless, 두 메시지 모듈 리소스 처리 통과.
- `now-cm-validator` **19건**(변경 전 `NO-SOURCE`), `common-impl` **11건**(기준선 9건 + 신규 2건). XML 합계 **30건, 실패·오류·건너뜀 0**. 검증기 빌드 및 테스트는 Stage 2 이후 입력 변경이 없어 최신 결과를 재사용했다. 변경 없는 문서 작성 단계에서 동일 테스트를 반복하지 않았다.
- `$env:GRAPHIFY_VIZ_NODE_LIMIT='0'; graphify update .` 종료 **0**. 작업 워크트리 그래프를 갱신했고 HTML은 미생성이다. SQL 파서 부재 및 일부 파일 추출 경고는 있었으며 그래프는 커밋하지 않았다.
- 원본 로그: OpenCode 임시 경로의 `task205-2348f86d-a298-4426-88c1-23e557e4b31e/` 내 `baseline-retry.log`, `stage1-final.log`, `stage2-final.log`, `stage3-final.log`, `stage3-graphify.log`. 최초 실행 시간 제한 및 보정 전 Spotless 실패는 각 단계 보고서에 기록했다.
- 수행계획서 §5 대조: 구현 완료 시 변경 28개, 이 최종 보고서를 포함하면 추적 변경 29개다. 범위 밖 파일, 운영 시스템, 공유 DB, 소스 생성 테스트는 건드리지 않았다.

## 4. 한계와 후속 판단

서비스 경계 검증은 테스트 대역 기반이다. 운영 로그·실서버 응답이나 외부 패키지 소비자의 호환성, 저장소 전체 테스트는 확인하지 않았다. 정규식 캐시 상한(EV-04)과 `check` 반환값 계약(EV-06)은 범위 밖으로 남겼다. 이 문서는 #205의 이행 결과이며 프로젝트 전체 점수의 재평가가 아니다.

## 5. 승인 요청

최종 결과보고서 v1의 승인을 요청한다. 승인되어도 별도 허가 없이 `local/devel` 통합, push, Issue 종료 또는 워크트리 정리는 수행하지 않는다.
