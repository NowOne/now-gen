# task_m100_44 구현 계획서

## 1. 작업 개요

- 이슈: `#44`
- 제목: now-am 권한 변경 캐시 무효화 1차 안정화
- 수행 계획서: `aiworks/plans/task_m100_44.md`
- 대상 프로젝트: `now-am`
- 구현 성격: 권한 변경 후 사용자별 역할, 퍼미션, 메뉴 캐시가 남지 않도록 1차 무효화 정책과 검증을 추가

## 2. 구현 원칙

- 승인된 수행 계획서 범위 안에서만 진행한다.
- 구현 계획서 승인 전에는 Java, Gradle, GraphQL 스키마 등 소스를 수정하지 않는다.
- 각 단계 완료 후 `aiworks/working/task_m100_44_stage{N}.md` 완료 보고서를 작성하고 승인 요청 후 다음 단계로 진행한다.
- 1차 안정화에서는 정밀 사용자 단위 최적화보다 캐시 정확성을 우선한다.
- `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 파생 관계를 기준으로 상위 변경 시 하위 캐시까지 무효화한다.
- 최종 완료 시 `aiworks/report/task_m100_44_report.md`를 작성하고 `aiworks/todos/todo_20260620.md` 상태를 갱신한다.

## 3. 단계 구성

### Stage 1 - 권한 캐시 무효화 계약 확정

#### 목표

`am_issue_03.md`의 변경 도메인별 무효화 대상을 기준으로 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 캐시의 1차 무효화 계약을 확정한다.

#### 작업 내용

- `DefaultAmModelInterService`의 캐시 키 생성과 TTL 적용 흐름을 확인한다.
- 역할, 역할 대상, 역할 권한, 퍼미션 대상, 리소스, 퍼미션 해시 변경이 어떤 캐시를 무효화해야 하는지 표로 확정한다.
- `PERM_LIST_`와 `MENU_LIST_`의 파생 관계를 명시한다.
- 캐시 무효화 전용 컴포넌트 또는 기존 캐시 주입 방식 중 최소 변경 구조를 확정한다.
- 정밀 최적화와 후속 이슈 범위를 제외 항목으로 다시 확인한다.

#### 산출물

- `aiworks/working/task_m100_44_stage1.md`
- 변경 도메인별 무효화 대상 표
- 구현 대상 파일 목록

#### 검증

- 수행 계획서의 포함 범위와 제외 범위가 Stage 1 결과에 모두 반영되었는지 확인
- 소스 수정 없이 계약과 대상 목록만 확정했는지 확인

### Stage 2 - 캐시 무효화 테스트 시나리오 및 실패 테스트 작성

#### 목표

권한 변경 후 이전 캐시가 재사용되지 않아야 한다는 요구사항을 테스트로 먼저 고정한다.

#### 작업 내용

- `DefaultAmAccessCheckerTest`의 단위 테스트 스타일을 참고해 `now-am` 테스트 구조를 확정한다.
- `now-hr` 이벤트 리스너 테스트의 캐시 제거 검증 패턴을 참고한다.
- 역할 변경, 역할 대상 변경, 역할 권한 변경, 퍼미션 대상 변경, 리소스 변경, 퍼미션 해시 변경 시나리오를 테스트 항목으로 정의한다.
- `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 캐시 제거 호출을 검증하는 실패 테스트를 작성한다.
- 테스트가 구현 세부사항에 과도하게 결합되지 않도록 캐시 계약 중심으로 검증한다.

#### 산출물

- `aiworks/working/task_m100_44_stage2.md`
- 캐시 무효화 테스트 코드
- 테스트 시나리오 목록

#### 검증

- 구현 전 테스트가 실패하는지 확인
- 실패 원인이 캐시 무효화 미구현 또는 누락 때문인지 확인
- 테스트 대상이 수행 계획서의 검증 계획을 모두 포함하는지 확인

### Stage 3 - 이벤트 리스너 기반 무효화 구현

#### 목표

도메인 이벤트가 존재하는 변경 지점에서 권한 캐시가 커밋 이후 무효화되도록 구현한다.

#### 작업 내용

- `AmRoleEventListener`에서 역할 변경 후 필요한 캐시를 무효화한다.
- `AmResourceEventListener`에서 리소스와 메뉴 관련 변경 후 `MENU_LIST_` 파생 캐시를 무효화한다.
- `AmPermSubjectCondEventListener`의 기존 `removeCache` 흐름을 권한 캐시 계약에 맞게 정리할지 확인한다.
- 이벤트 리스너의 `AFTER_COMMIT` 실행 흐름과 비동기 동작을 유지한다.
- Stage 2에서 작성한 이벤트 리스너 관련 테스트를 통과시킨다.

#### 산출물

- `aiworks/working/task_m100_44_stage3.md`
- 이벤트 리스너 캐시 무효화 구현
- 이벤트 리스너 테스트 결과

#### 검증

- 변경 Java 파일 LSP 진단 확인
- 이벤트 리스너 관련 테스트 실행
- 역할 또는 리소스 변경 후 이전 캐시가 남지 않는지 테스트로 확인

### Stage 4 - 서비스 변경 지점 무효화 보완

#### 목표

이벤트가 없거나 이벤트 연결이 충분하지 않은 권한 관계 변경 서비스에서 1차 무효화 계약을 보완한다.

#### 작업 내용

- `DefaultAmRoleSubjectService`의 역할 대상 변경 후 무효화 필요 여부를 구현한다.
- `DefaultAmRolePermService`의 역할 권한 변경 후 `PERM_LIST_`, `MENU_LIST_` 무효화를 구현한다.
- `DefaultAmPermSubjectService`와 관련 조건 변경 흐름에서 퍼미션, 메뉴 캐시 무효화를 보완한다.
- `DefaultAmPermHashService`의 퍼미션 해시 저장 또는 변경 후 메뉴 캐시 무효화 필요 여부를 구현한다.
- 기존 서비스 동작은 유지하고 캐시 무효화만 최소 범위로 추가한다.

#### 산출물

- `aiworks/working/task_m100_44_stage4.md`
- 서비스 변경 지점 캐시 무효화 구현
- 서비스 단위 테스트 결과

#### 검증

- 변경 Java 파일 LSP 진단 확인
- 서비스 단위 테스트 실행
- 역할 대상, 역할 권한, 퍼미션 대상, 퍼미션 해시 변경 후 관련 캐시가 무효화되는지 확인

### Stage 5 - 통합 검증, 그래프 갱신, 최종 문서화

#### 목표

전체 변경이 요구사항을 만족하는지 검증하고 단계 보고서, 최종 보고서, todo 상태를 정리한다.

#### 작업 내용

- 관련 `now-am` 테스트를 실행한다.
- 필요한 경우 관련 모듈 컴파일 또는 빌드를 실행한다.
- `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_` 무효화 시나리오가 모두 검증되었는지 확인한다.
- 구현 후 `graphify update .`를 실행한다.
- `aiworks/report/task_m100_44_report.md` 최종 보고서를 작성한다.
- `aiworks/todos/todo_20260620.md`의 `#44` 상태와 비고를 실제 결과에 맞게 갱신한다.
- `git status`로 미커밋 파일 목록을 확인하고 작업 범위를 재점검한다.

#### 산출물

- `aiworks/working/task_m100_44_stage5.md`
- `aiworks/report/task_m100_44_report.md`
- 갱신된 `aiworks/todos/todo_20260620.md`
- 테스트 및 빌드 결과 요약

#### 검증

- LSP 진단 결과 기록
- Gradle 테스트 또는 빌드 결과 기록
- `graphify update .` 실행 결과 확인
- 수행 계획서와 구현 계획서의 범위를 벗어난 변경이 없는지 확인

## 4. 단계별 승인 기준

| 단계 | 승인 기준 |
|---|---|
| Stage 1 | 무효화 계약, 대상 캐시, 구현 대상 파일 목록이 확정됨 |
| Stage 2 | 캐시 무효화 실패 테스트와 테스트 시나리오가 확정됨 |
| Stage 3 | 이벤트 리스너 기반 무효화가 구현되고 관련 테스트가 통과함 |
| Stage 4 | 서비스 변경 지점 무효화가 보완되고 관련 테스트가 통과함 |
| Stage 5 | 전체 검증, 그래프 갱신, 최종 보고서, todo 갱신이 완료됨 |

## 5. 예상 검증 명령

구체적인 명령은 Stage 1, Stage 2에서 확정한다. 현재 예상 명령은 다음과 같다.

```bash
./gradlew :now-am:now-am-inter-default:test
./gradlew :now-am:now-am-service-default:test
./gradlew :now-am:now-am-graphql-service-default-controller:test
./gradlew :now-am:now-am-service-default:compileJava
graphify update .
```

## 6. 승인 요청

본 구현 계획서 승인 후 Stage 1부터 진행한다. Stage 1 완료 시 `aiworks/working/task_m100_44_stage1.md`를 작성하고 승인 요청 후 Stage 2로 진행한다.
