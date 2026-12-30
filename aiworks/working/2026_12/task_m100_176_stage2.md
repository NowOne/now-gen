# #176 Stage 2 — 기본 이벤트 리스너 라우팅

- **Issue:** NowOne/now-msa #176 · EVT-02 (#178)
- **마일스톤 / 브랜치:** `m100` / `local/task176`
- **현재 상태:** Stage 2 구현 및 위임된 모듈 검증 완료. 수행계획의 소비 모듈 호환성 검증과 단계 커밋은 오케스트레이터에게 남겨 두었다.
- **승인 및 적용 규칙:** Stage 1·2 사전 일괄 승인 범위에서 Hyper-Waterfall 및 Skill Router의 승인·범위 규칙과 저장소의 `java-coding-standards`를 참조했다.

## 변경 및 D2 결정

| 변경 파일 | 내용 및 구현 지점 |
| --- | --- |
| `now-cm/now-cm-event/src/main/java/com/nowone/cm/event/abst/AbstractEventListener.java` | **D2:** `:24–26`의 모듈 내부 상수와 `:35–47`의 `public @Override on` 구현으로 `ADD`, `EDIT`, `REMOVE`를 각각 해당 콜백으로 전달한다. 지원하지 않는 유형, null 유형, null 이벤트는 무시한다. `:5–16`에서 콜백만 구현해도 컴파일됨과 기존 재정의 메서드의 우선 동작 및 애노테이션 유지 책임을 문서화했다. `now-cm-cmm` 의존과 Spring 애노테이션은 추가하지 않았다. |
| `now-cm/now-cm-event/src/test/java/com/nowone/cm/event/abst/AbstractEventContractTest.java` | `:122–154`에서 표준 유형별 단일 콜백 호출과 이벤트 참조 보존, 미지원 유형과 null의 무동작을 검증했다. 기록용 리스너는 `on`을 오버라이드하지 않는다. |
| `now-cm/now-cm-event/build.gradle` | **허용 목록 예외:** `:25–27`의 Stage 1 공용 테스트 픽스처용 테스트 전용 Lombok 설정을 이 단계에서도 사용한다. 테스트 소스 세트가 main 설정을 상속하지 않아 추가 승인을 받은 항목이며, 기존 버전과 운영 의존성을 유지했다. |
| `aiworks/working/2026_12/task_m100_176_stage2.md` | 단계 결정과 검증 결과를 기록했다. |

## 검증

아래는 Stage 1·2를 함께 적용한 뒤 실행한 결과다.

| 실행 명령 | 종료 코드 | 결과 |
| --- | ---: | --- |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | JUnit XML 기준 14건 실행, 14건 성공, 0건 실패, 0건 건너뜀. Stage 2는 표준 유형 3건, 미지원 유형 4건, null 이벤트 1건이다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 1 | 첫 검사에서 허용 범위의 Java 파일 3개에 포맷 위반이 있었다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessApply --console=plain` | 0 | 대상 모듈의 포맷 위반만 수정했다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 0 | 포맷 재검사 통과. |
| `.\gradlew.bat :now-cm:now-cm-event:test --console=plain` | 0 | Stage 1 단언 보강 후 전체 모듈 단위 테스트 재실행: 14건 실행, 14건 성공, 실패·건너뜀 0건. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 1 | 단언 보강 후 테스트 파일의 줄바꿈 포맷 위반 1곳을 확인했다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessApply --console=plain` | 0 | 대상 모듈의 해당 포맷 위반만 수정했다. |
| `.\gradlew.bat :now-cm:now-cm-event:spotlessJavaCheck --console=plain` | 0 | 최종 소스 포맷 확인. |

## 남은 위험 및 다음 단계 진입 조건

- 기존 소비 리스너의 `on`과 애노테이션은 변경하지 않았다. 다만 소비 모듈 컴파일과 Spring 통합 검증은 실행하지 않았으므로 실제 소비 모듈 호환성을 검증했다고 보지 않는다.
- 모듈 Javadoc 태스크, 전체 스위트, GenTest, 관리자 서버 테스트는 실행하지 않았다. 범위 밖 인터페이스에도 기존 Javadoc 문제가 남아 있어 모듈 전체 Javadoc 통과는 보장하지 않는다. Graphify 갱신은 허용 파일 밖 산출물 변경을 방지하기 위해 실행하지 않았다.
- 다음 단계 진입 전 오케스트레이터가 수행계획에 명시된 소비 모듈의 컴파일 호환성을 확인하고, 허용 파일 범위와 결과를 검토한 뒤 단계 커밋을 생성해야 한다.
