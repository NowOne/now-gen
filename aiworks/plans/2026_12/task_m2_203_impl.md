# #203 구현계획서 v1 — 트리 편집 무결성 및 HR 부서 비활성화 검증

- 공식 이슈: [NowOne/now-msa #203](https://github.com/NowOne/now-msa/issues/203) · `m2` (V1.0.0) · `local/task203`
- 상위 계약: [수행계획서 v1](task_m2_203.md) §4–6, Batch Stage 1~3 승인 확인. 허용 파일, 예산, 금지 동작을 그대로 적용한다.
- 현 상태: **구현계획 및 소스 수정·단계 커밋 승인 대기**. 소스·빌드 설정은 아직 수정하지 않았다.

## 공통 실행 규칙

각 단계는 아래 파일만 수정한다. 검증 전에 해당 Gradle 명령을 `--dry-run`하여 허용한 모듈·태스크만 선택되는지 확인한다. 기존 테스트의 예상 실패를 확인하는 진단은 단계 통과 증거와 구별하며, 각 단계 최종 검증은 종료 코드 0 및 신규 실패 0이 필수다. Stage 1 완료 시 기존 HR 실패 12건도 0건이어야 한다. 소스 생성·운영 DB·공유 DB·서버 전체 테스트·의존성 다운로드는 실행하지 않는다.

Java는 명시적 타입과 프로젝트 주석 규칙을 적용한다. 기존 생산 코드의 선언적 트랜잭션을 유지하고, 범위 밖 자동 포맷을 적용하지 않는다. 각 단계의 명령, 종료 코드, 테스트 XML 집계, 변경 목록과 남은 한계는 해당 Stage 보고서에 기록해 그 단계의 로컬 커밋에 포함한다. 계획 문서와 오늘 할 일은 Stage 1 커밋에, 최종 보고서와 마지막 오늘 할 일 갱신은 결과 보고 커밋에 포함한다. `.scratch/` 상태 파일과 평가 보고서는 커밋하지 않는다.

## Stage 1 — 공통 변경 전 검증 연결 및 HR 회귀 복구

**생산 소스:** `AbstractTreeService.java`, `DefaultHrGroupService.java`(정확한 경로는 수행계획서 §5).

1. 기존 3인자 `processChangeUseYn`을 유지하고, 변경 전 검증 `Consumer<D>`와 기존 변경 후 `BiConsumer<D,D>`를 받는 보호된 오버로드에 위임한다. 실제 상태 변경 때 기존 `processUseYn`의 사전 검증 인자에 콜백을 전달한다. 미존재·동일 상태·변경 불필요·부모 비활성화 처리 및 저장 후 콜백의 순서를 바꾸지 않는다.
2. `DefaultHrGroupService.changeUseYn`에서 기존 `HrGroupValidator.validate(ValidTarget, "changeUseYn")`를 **비활성화일 때만** 연결한다. `null` 입력의 기존 무동작을 유지하고, 비활성화 여부는 공통 `ItemStatus.fromUseYn` 기준과 일치시킨다. HR 업무 규칙을 공통 모듈로 옮기지 않는다. 기존 Share 호출에는 새 검증을 적용하지 않는다.

**테스트:** `AbstractTreeServiceTest.java` 신규, `DefaultHrGroupServiceTest.java`와 `DefaultHrGroupLifecyclePolicyTest.java` 기존 파일 수정.

- 공통 테스트에서 사전 검증 거부가 하위 상태 갱신·`edit`·후처리를 모두 차단하고, 성공 경로에서만 변경 후 콜백이 실행됨을 확인한다. 기존 오버로드와 무변경 분기도 검증한다.
- HR 기존 테스트가 업무 예외의 오류 코드와 대상·하위 대표 부서 구분을 확인하도록 하고, 두 경로 모두 상태 갱신·`edit`·이벤트가 없어야 한다. 정상 부서·VG 비활성화, 활성화, 변경 불필요 분기를 보존한다.
- `plusSiblingSortOrder`의 기본형 인자는 `anyLong()`/`anyInt()`를 사용한다. 정상 변경을 검증하는 경우에만 `repository.edit`가 받은 DTO를 돌려주도록 대역을 구성한다. 엄격한 Mockito 검사를 느슨하게 하거나 실패 케이스를 비활성화하지 않는다.

```powershell
.\gradlew.bat --offline --console=plain :now-cm:now-cm-service:test --tests com.nowone.cm.service.abst.AbstractTreeServiceTest
.\gradlew.bat --offline --console=plain :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck
```

## Stage 2 — Share 일반 편집의 구조 보존

**파일:** `DefaultShareGroupService.java`, `DefaultShareGroupServiceTest.java`(신규).

1. 기존 노드를 한 번 조회하고 없으면 기존의 `DATA_NOT_FOUND` 의미를 유지한다. 들어온 부모가 `null`이면 생략이다. 명시적으로 입력한 부모를 비교할 때는 기존 루트 정규화를 사용한다. 저장된 부모와 다르면 쓰기 전에 `INVALID_STATUS(parentOid)`로 거절한다. 관리자 스키마의 기존 `changeParentOrder`가 구조 변경의 진입점이다.
2. 일반 편집의 저장 DTO에 기존 `parentOid`, `fullPath`, `nodeDepth`, `sortOrder`를 복사하고 비구조 필드만 편집 대상으로 전달한다. 일반 편집에서 `processEdit`의 구조 재계산 및 하위 경로 갱신 분기를 더 이상 사용하지 않는다. 저장 후 기존 `EDIT` 이벤트는 한 번만 발행한다. 별도 `changeParentOrder` 로직·이벤트는 바꾸지 않는다.
3. 대역으로 부모 생략, 동일 부모·루트 표현 정규화, 명시적 부모 변경 거부, 미존재, 입력 구조 값이 기존 값으로 덮이는 경로를 확인한다. 거부·미존재에서 `edit`, `updateChildrenPath`, 이벤트가 없음을 확인한다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests com.nowone.share.service.impl.DefaultShareGroupServiceTest
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:spotlessCheck
```

## Stage 3 — Share의 실제 저장·이동·롤백 및 최종 검증

**파일:** `now-share/now-share-service-default/build.gradle`, `ShareGroupTreeIntegrationTest.java`(신규, DB 설정 지원 코드는 동일 파일의 비공개 중첩 타입).

1. 기존 `now-cms-service-default/build.gradle:41–45`와 같은 방식으로 Share 테스트에서만 `:now-share:now-share-persistence-jpa`, `spring-boot-starter-data-jpa`, `modelmapper:${modelmapperVersion}` 및 H2 런타임을 연결한다. 모두 저장소의 기존 버전을 사용하고 생산 의존성은 바꾸지 않는다.
2. `DefaultCmsBoardServiceTest.java`의 `BoardTestSupport` 방식을 참고해 매 실행 고유한 `jdbc:h2:mem:` URL과 `create-drop`으로 `ShareGroupEntity`만 등록한다. DB URL은 테스트 내부 상수·생성 값에서만 구성하고 애플리케이션 설정 및 프로필을 로드하지 않는다. 실제 `ShareGroupJPAdapterRepository`와 `ShareGroupJPARepository`, `JpaTransactionManager`, 선언적 트랜잭션 프록시를 사용한다. 네이티브 하위 경로 갱신은 H2 테스트 전용 SQL을 생성자로 전달한다.
3. 각각 다른 거래에서 재조회해 ① 일반 필드만 변경되고 네 구조 값이 유지되는지, ② 명시적 이동 시 이동 대상·하위 노드의 경로와 깊이 및 형제 순서가 일치하는지, ③ 이동 후 이벤트 발행 직전에 실패를 주입하면 부모·경로·깊이·형제 순서 갱신이 모두 롤백되는지 확인한다. 실패 주입은 실제 외부 전송 없는 이벤트 발행기 대역으로 한다. 검증용 DB와 엔티티 매니저 팩토리는 매 테스트 종료 시 닫는다.
4. 대상 모듈 3개의 선택 테스트와 Spotless를 최종 상태에서 확인한다. 에이전트별 테스트는 각 단계의 좁은 범위에만 한정하고 최종 증거 대조는 오케스트레이터가 한 번 수행한다. Graphify는 워크트리에서 HTML을 비활성화하고 규칙에 따라 실행한다. 사전 그래프가 없거나 갱신이 실패하면 결과를 보고하고 범위 밖 생성 파일은 커밋하지 않는다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests com.nowone.share.service.impl.DefaultShareGroupServiceTest --tests com.nowone.share.service.impl.ShareGroupTreeIntegrationTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-service:test --tests com.nowone.cm.service.abst.AbstractTreeServiceTest
.\gradlew.bat --offline --console=plain :now-hr:now-hr-service-default:test --tests com.nowone.hr.service.impl.DefaultHrGroupServiceTest --tests com.nowone.hr.service.impl.DefaultHrGroupLifecyclePolicyTest
.\gradlew.bat --offline --console=plain :now-cm:now-cm-service:spotlessCheck :now-hr:now-hr-service-default:spotlessCheck :now-share:now-share-service-default:spotlessCheck
```

격리 H2는 Share의 트랜잭션 동작을 확인한다. 운영 방언 및 잠금 경합, 전체 권한 배선, HR 운영 DB 저장 결과는 이 계획의 검증 대상이 아니다. H2 또는 기존 테스트 의존성을 오프라인에서 사용할 수 없거나 허용 파일 밖 수정이 필요하면 다른 방식으로 통과 처리하지 않고 보류한다.

## 승인 및 중단

현재 승인 요청은 **이 구현계획 v1과 허용 범위의 소스·테스트 설정 변경 및 Stage 1~3 로컬 커밋**이다. 수행계획 v1의 사전 일괄 승인만으로 구현을 시작하지 않는다. Stage별 성공 증거가 없으면 커밋하지 않고 마지막 성공 Stage에서 멈춘다. 최종 보고 승인, 통합/push, 이슈 종료, 워크트리 정리는 별개다.
