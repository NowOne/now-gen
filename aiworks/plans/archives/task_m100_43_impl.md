# task_m100_43 구현 계획서

## 1. 작업 개요

- 이슈: `#43`
- 제목: now-am GraphQL 작업 단위 인가 정책
- 수행 계획서: `aiworks/plans/task_m100_43.md`
- 대상 프로젝트: `now-am`
- 구현 성격: 기존 이월 변경사항 검토, GraphQL 작업 단위 인가 정책 검증, 누락 테스트 및 문서 보완

## 2. 구현 원칙

- 승인된 수행 계획서 범위 안에서만 진행한다.
- 각 단계 완료 후 `aiworks/working/task_m100_43_stage{N}.md` 완료 보고서를 작성하고 승인 요청 후 다음 단계로 진행한다.
- 소스 수정은 단계별 승인 이후 필요한 최소 범위로만 수행한다.
- `#42` HTTP 요청 단위 인가 정책과 `#43` GraphQL 작업 단위 인가 정책의 문서 및 변경 범위를 구분한다.
- 최종 완료 시 `aiworks/report/task_m100_43_report.md`를 작성하고 `aiworks/todos/todo_20260620.md` 상태를 갱신한다.

## 3. 단계 구성

### Stage 1 - 현행 변경사항 및 GraphQL 인가 적용 지점 인벤토리

#### 목표

현재 `local/task43` 브랜치에 이월된 변경사항을 기준으로 GraphQL 작업 단위 인가 정책의 적용 지점과 영향 범위를 확정한다.

#### 작업 내용

- 현재 미커밋 변경 파일을 `#42` 연관 변경과 `#43` 연관 변경으로 분류한다.
- GraphQL controller/service 공통 진입점과 스키마 매핑 지점을 확인한다.
- `CmAccessChecker`, `DefaultAmAccessChecker`, `GqlSchemaMappingAspect`, `AbstractBaseQueryGqlController`의 역할을 정리한다.
- `now-am` GraphQL 작업 단위 인가에 필요한 리소스 URL, 사용자 OID, 퍼미션 해시 조회 흐름을 문서화한다.

#### 산출물

- `aiworks/working/task_m100_43_stage1.md`
- GraphQL 인가 적용 대상 목록
- 변경 파일 분류 결과

#### 검증

- 변경 파일 목록과 적용 대상 목록이 일치하는지 확인
- 수행 계획서 범위 밖 변경이 있는지 확인

### Stage 2 - 테스트 시나리오 정의 및 기존 테스트 구조 확인

#### 목표

GraphQL 작업 단위 인가 정책을 검증할 테스트 시나리오와 테스트 위치를 확정한다.

#### 작업 내용

- `now-am` 및 공통 GraphQL controller/service 테스트 패턴을 확인한다.
- 인가 허용 시나리오를 정의한다.
  - 로그인 사용자 존재
  - 리소스가 존재하고 `useYn = Y`
  - 리소스에 퍼미션 해시가 없어서 공용 접근 허용
  - 사용자 퍼미션과 리소스 퍼미션 교집합 존재
- 인가 거부 시나리오를 정의한다.
  - 사용자 OID 없음
  - 요청 경로 없음
  - 리소스 없음
  - 리소스 비활성
  - 사용자 퍼미션 없음
  - 리소스 퍼미션 없음
  - 퍼미션 교집합 없음
- 테스트 추가 또는 보완 대상 클래스를 확정한다.

#### 산출물

- `aiworks/working/task_m100_43_stage2.md`
- 테스트 시나리오 목록
- 테스트 추가 및 보완 대상 목록

#### 검증

- 허용/거부 케이스가 수행 계획서의 검증 계획을 모두 포함하는지 확인
- 기존 테스트 구조와 충돌하지 않는지 확인

### Stage 3 - 최소 구현 보완 및 테스트 작성

#### 목표

Stage 1, Stage 2에서 확인된 누락 사항을 최소 범위로 보완하고, GraphQL 작업 단위 인가 정책 테스트를 작성한다.

#### 작업 내용

- 승인된 대상 파일에 한해 누락 구현을 보완한다.
- `DefaultAmAccessChecker` 접근 판단 로직을 테스트 가능하게 검증한다.
- GraphQL 공통 진입점 또는 스키마 매핑 인가 적용 로직을 테스트한다.
- 기존 테스트 중 변경된 인가 정책에 맞춰 기대값 조정이 필요한 항목을 보완한다.

#### 산출물

- `aiworks/working/task_m100_43_stage3.md`
- 인가 정책 테스트 코드
- 필요 시 최소 구현 보완 코드

#### 검증

- 변경 Java 파일 LSP 진단 확인
- 관련 테스트 실행
- 테스트 실패 시 원인과 조치 내역 기록

### Stage 4 - 모듈 빌드 및 회귀 검증

#### 목표

GraphQL 작업 단위 인가 정책 변경이 관련 모듈 빌드와 기존 GraphQL 서비스 동작을 깨뜨리지 않는지 확인한다.

#### 작업 내용

- 관련 모듈 컴파일 또는 테스트를 실행한다.
- `now-am` GraphQL service/controller 테스트를 실행한다.
- 공통 GraphQL controller 모듈의 컴파일 또는 테스트를 실행한다.
- HTTP 요청 단위 인가 정책과 GraphQL 작업 단위 인가 정책의 책임 범위가 충돌하지 않는지 확인한다.

#### 산출물

- `aiworks/working/task_m100_43_stage4.md`
- 테스트 및 빌드 결과 요약
- 미해결 이슈 또는 사전 존재 실패 목록

#### 검증

- LSP 진단 결과 기록
- Gradle 테스트/빌드 결과 기록
- 실패가 있을 경우 이번 작업 영향 여부 구분

### Stage 5 - 최종 문서화 및 todo 상태 갱신

#### 목표

작업 결과를 최종 보고서로 정리하고 오늘 할일 상태를 갱신한다.

#### 작업 내용

- `aiworks/report/task_m100_43_report.md` 최종 보고서를 작성한다.
- `aiworks/todos/todo_20260620.md`의 `#43` 상태와 비고를 실제 결과에 맞게 갱신한다.
- 단계별 보고서, 테스트 결과, 남은 위험 요소를 최종 보고서에 연결한다.
- `git status`로 미커밋 파일 목록을 확인하고 작업 범위를 재점검한다.

#### 산출물

- `aiworks/report/task_m100_43_report.md`
- 갱신된 `aiworks/todos/todo_20260620.md`
- 최종 승인 요청

#### 검증

- 최종 보고서가 수행 계획서와 구현 계획서의 범위를 모두 반영하는지 확인
- 오늘 할일 상태가 실제 완료 상태와 일치하는지 확인

## 4. 단계별 승인 기준

| 단계 | 승인 기준 |
|---|---|
| Stage 1 | 변경 파일 분류와 GraphQL 인가 적용 대상 목록이 확정됨 |
| Stage 2 | 허용/거부 테스트 시나리오와 테스트 대상이 확정됨 |
| Stage 3 | 테스트와 최소 구현 보완이 완료되고 관련 진단 및 테스트 결과가 기록됨 |
| Stage 4 | 관련 모듈 빌드/테스트 및 회귀 검증 결과가 기록됨 |
| Stage 5 | 최종 보고서와 todo 상태 갱신이 완료됨 |

## 5. 예상 검증 명령

구체적인 모듈은 Stage 1, Stage 2에서 확정한다. 현재 예상 명령은 다음과 같다.

```bash
./gradlew :now-am:now-am-inter-default:compileJava
./gradlew :now-cm:now-cm-graphql-controller:compileJava
./gradlew :now-am:now-am-graphql-service-default:test
./gradlew :now-am:now-am-graphql-service-default-controller:test
```

## 6. 승인 요청

본 구현 계획서 승인 후 Stage 1부터 진행한다. Stage 1 완료 시 `aiworks/working/task_m100_43_stage1.md`를 작성하고 승인 요청 후 Stage 2로 진행한다.
