# [NowOne/now-msa#240](https://github.com/NowOne/now-msa/issues/240) · HR-01 소속 기간과 대표 부서 검증 · MEDIUM

일반 소속의 가입 시각과 적용 기간을 분리하고, 등록과 수정 모두 대표 자격을 확인한 뒤 기존 대표를 해제하도록 변경했다. 대상 테스트 46건과 형식 검사를 통과했다. 모듈 전체에서 변경 전과 같은 34건이 실패했다. 작업지시자가 주석 보완을 포함한 결과를 최종 승인했다.

2026-12-14 · Light · `github:NowOne/now-msa#240` · NowOne · V1.0.0 · `local/task240` · 기준 `39daa878e`

## 변경과 수락 조건

[소속 서비스](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupUserService.java)와 [소속 규칙 §§3·8](../../../docs/reference/now-hr/membership.md)을 함께 수정했다. 서비스 인터페이스와 DB 스키마, JPA 쿼리는 유지했다.

| 입력 | 변경 전 | 변경 후 |
| --- | --- | --- |
| 일반 소속 등록, 가입 시각 50, 시작 100, 종료 생략 | 종료값 참조 중 예외 | 가입 50과 시작 100 유지, 종료는 `END_TIME` |
| 일반 소속 수정, 종료 생략 | 기존 종료를 빼고 중복 검사 | 기존 종료로 검사하고 저장 시 생략한 필드 유지 |
| 일반 소속 수정, 종료 0 | 종료 0을 전달 | 중복 검사와 저장 모두 `END_TIME` 적용 |
| 일반 소속의 대표 승격 | 수정 시 대표 자격 검사 누락 | 시스템 계정은 `userOid`, 비활성 부서와 가상그룹은 `deptGroupOid` 오류. 대표 해제·저장·이벤트 발행 없음 |
| 기존 대표와 다른 부서로 교체 | 등록 경로에 변경 이벤트 누락 | 등록·수정 모두 기존 대표 해제 후 새 대표 저장, 변경 이벤트 1건 |

부분 수정에서는 기존 행과 입력을 합쳐 검증하고, 저장소에는 요청 필드와 필요한 보정값만 전달한다.

```java
HrGroupUser.DTO target = normalizeEditPeriod(resolveEditTarget(dto));
hrGroupUserValidator.validate(new ValidTarget<>(target), "edit");
validateNoPeriodOverlap(target, true);
```

```text
[대표 자격 검증] ─성공→ [기존 대표 조회] ─행 또는 부서 변경→ [기존 대표 해제] ─저장→ [새 대표] ─부서 변경→ [이벤트 1건]
```

최초 지정은 변경 이벤트를 발행하지 않는다. 같은 부서의 다른 소속으로 교체하면 기존 대표는 해제하고 부서 변경 이벤트는 생략한다.

## 테스트 우선 검증

| 테스트 | 수정 전 확인한 실패 | 수정 후 |
| --- | --- | --- |
| `add_shouldNormalizeJoinTimeIndependentlyOfEndTime` | 종료 생략 시 NPE, 종료 0일 때 지정한 가입 시각 덮어쓰기, 가입 0 보정 누락 | 6건 통과 |
| `rejectIneligibleRepresentativeOnAddAndEdit` | 수정 시 부적격 대표 세 유형 모두 예외 누락 | 3건 통과 |
| `edit_shouldNormalizeExplicitOpenEndForOverlapAndStorage` | 종료 기준값 대신 0 전달 | 통과 |
| `add_shouldChangeRepresentativeDeptWhenCurrentRepresentativeDeptAlreadyExists` | 등록 후 대표 변경 이벤트 누락 | 통과 |
| `edit_shouldInvalidateExistingRepresentativeDeptAndPublishRepresentativeDeptChangeEventWhenGroupOidChanged` | 대표 해제 후 부분 수정에 대표 표시가 null | 통과 |
| `add_shouldRejectPeriodStartingAtOrBeyondOpenEnd` | 무기한 종료 기준값과 같거나 그보다 늦은 시작을 허용 | 2건 통과 |
| `edit_shouldReleaseOtherRelationWithoutEventInSameDepartment` | 같은 부서의 다른 소속을 대표로 지정할 때 이전 대표 해제 누락 | 통과 |

[서비스 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupUserServiceTest.java) **40/40**, [중복 기간 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/HrGroupUserPeriodOverlapTest.java) **6/6** 통과, 건너뛴 테스트 없음. 시작 누락, 길이가 0이거나 역전된 구간, 기간 충돌은 각각 `CmException`의 `startTime`, `period`, `periodOverlap` 식별자를 확인했다. 인접 구간은 저장소에 전달된 경계와 중복 0건일 때의 등록을 확인했고, 수정은 자기 OID를 제외했다.

## 실행 결과와 남은 위험

```sh
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests com.nowone.hr.service.impl.DefaultHrGroupUserServiceTest --tests com.nowone.hr.service.impl.HrGroupUserPeriodOverlapTest :now-hr:now-hr-service-default:spotlessCheck
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test :now-hr:now-hr-service-default:spotlessCheck --continue
GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .
git diff --check
```

- 대상 테스트와 Spotless는 종료 코드 0이다. 초기 형식 위반은 모듈의 `spotlessApply`로 정리했다. Graphify 갱신과 공백 검사도 종료 코드 0이다.
- 모듈 전체는 종료 코드 1이다. 기준 커밋을 별도 디렉터리에 풀어 `./gradlew --offline --console=plain :now-hr:now-hr-service-default:test`로 재현했다. 기준 134건 중 100건, 변경 후 148건 중 114건이 통과했다. XML의 클래스·테스트 이름·예외 유형을 대조한 결과 추가되거나 사라진 실패는 없다.
- 기존 실패는 `HrGroupEventListenerTest` 10건, `DefaultHrUserMetaServiceTest` 9건, `DefaultHrUserServiceTest` 8건, `HrGroupMetaEventListenerTest`와 `DefaultHrUserStatusServiceTest` 각 3건, `DefaultHrGroupMetaServiceTest` 1건이다. 이번 수정 범위에서 제외했다.
- 저장소와 이벤트 발행기는 모의 객체로 검증했다. [중복 조회 쿼리](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/repository/HrGroupUserJPARepository.java)의 엄격한 부등호를 확인했다. 실제 DB의 인접 구간 판정과 동시 요청 시 활성 대표 단일성은 검증하지 않았다. 동시성 보장은 [HR-02](https://github.com/NowOne/now-msa/issues/241) 범위다.

## 주석 보완과 재검증

2026-12-14 작업지시자의 요청에 따라 서비스에 가입 시각과 기간의 구분, 부분 수정에서 생략한 값의 처리, 대표 해제와 이벤트 발행 조건을 설명했다. 두 테스트 클래스에서는 경계값을 선택한 이유와 기대 결과를 보완했다. #240에서 수정한 테스트 메서드 19개 모두 첫 애너테이션 위에 Javadoc이 있음을 확인했다.

Java 파일 3개를 `6adf7ccde`와 비교해 주석 이외의 변경이 없음을 확인했다. 위 대상 테스트 재실행과 Spotless 검사에서 종료 코드 0을 확인했다. 서비스 테스트 40건과 중복 기간 테스트 6건이 모두 통과했다. 이번 주석 보완에서는 모듈 전체를 다시 실행하지 않았다.

## 승인 기록

2026-12-14 작업지시자의 “#240부터 작업 시작해줘”를 근거로 #240의 등록·수정 검증과 관련 테스트·문서에 착수했다.

| 승인자 | 대상 | 버전 | 승인 범위 | 근거 | 승인일 |
| --- | --- | --- | --- | --- | --- |
| 작업지시자 | #240 구현·테스트·문서와 결과보고서 | `88498e94d` | 최종 승인, `local/devel` 병합, GitHub #240 종료 | 이 대화의 “#240 최종 승인. local/devel에 병합하고 이슈 종료한 다음 #241 작업 시작해줘” | 2026-12-14 |

## Standards

- 소속 문서 §3.2의 이벤트 설명과 등록 동작이 달랐다. 등록과 수정의 발행 조건을 함께 명시했다.
- 등록과 수정에서 부서 변경 조건을 중복 판정했다. `prepareRepresentativeDeptChange`에서 기존 대표 해제와 부서 변경 여부를 판정한다.

## Spec

- 같은 부서의 다른 행을 대표로 승격하면 두 대표가 남을 수 있었다. 부서와 소속 OID를 각각 비교하고 해제 순서를 테스트했다.
- 무기한 등록에서 기간을 보정하기 전에 검증해 잘못된 구간을 허용했다. 보정한 값으로 검증하고 경계 사례 두 건을 추가했다.
- 기존 문서와 이벤트 발행 기준이 달랐다. 실제 부서 교체에만 이벤트를 한 번 발행하도록 코드와 문서를 맞췄다.

검토 결과는 Standards 2건 중 문서와 동작 불일치, Spec 3건 중 활성 대표 중복 가능성이 각 축의 주요 문제였다. 두 축의 지적을 모두 반영했다.
