# [#253](https://github.com/NowOne/now-msa/issues/253) 그룹 신규 등록 시 부모·자식 유형 일치 검증 · Light MEDIUM

부서와 가상그룹을 서로의 자식으로 등록하면 저장과 이벤트 발행 전에 `TYPE_MISMATCH`로 거부한다. 수정 전 두 방향에서 예외가 발생하지 않는 문제를 재현했다. 수정 후 HR 회귀 344건과 서비스 모듈 형식 검사를 통과했고 작업지시자가 최종 승인했다.

- 2026-12-15 · github:NowOne/now-msa#253 · NowOne · V1.0.0 · `local/task253` · 기준 `local/devel 3ab165e72`
- 최초 승인 근거는 작업지시자의 “이슈 등록과 작업 브랜치 생성, 소스·테스트 수정 및 회귀 검증까지 승인”이다. 신규 등록과 검증을 대상으로 한다.
- 최종 승인 확인 시각은 2026-12-15 15:26 KST이다. 작업지시자가 #253 완료 보고에 “승인”으로 답해 `925f9b767`의 신규 등록 검증 구현과 테스트 및 결과보고서를 승인했다.

## 변경과 자체 검토

[DefaultHrGroupService.add](../../../now-hr/now-hr-service-default/src/main/java/com/nowone/hr/service/impl/DefaultHrGroupService.java#L66)는 기존 부모 잠금에서 반환된 그룹을 사용한다. [저장소](../../../now-hr/now-hr-persistence-jpa/src/main/java/com/nowone/hr/persistence/jpa/HrGroupJPAdapterRepository.java#L209)는 부모가 없으면 DATA_NOT_FOUND를 던진다. 일반 수정과 이동에서 사용하던 유형 비교를 재사용했다.

```text
등록 → 부모가 있으면 잠금 → 기존 유형 유효성 검사 → 부모·자식 유형 비교
  ├─ 불일치 → TYPE_MISMATCH → 저장·발행 0회
  └─ 동일 유형 또는 루트 → 기존 processAdd → 저장 → ADD 발행
```

```java
if (parent != null) {
    requireSameGroupType(parent.getGroupType(), dto.getGroupType());
}
```

기존 트랜잭션 안에서 형제 순번 계산 전에 부모를 잠근다. 루트는 부모를 잠그지 않는다. 공통 트리의 경로·깊이·순번 계산과 기존 조회 횟수는 유지한다. 공통 모듈, 공개 API, 스키마와 기존 데이터는 변경하지 않았다.

## 검증

[서비스 등록 테스트](../../../now-hr/now-hr-service-default/src/test/java/com/nowone/hr/service/impl/DefaultHrGroupServiceTest.java#L87)에서 실제 검증기와 모의 저장소·이벤트 발행기를 사용했다. 아래 명령은 먼저 `--dry-run`으로 실행 대상을 확인했다. 소스 생성과 자동 포맷 적용은 실행하지 않았다.

```bash
./gradlew --offline --console=plain :now-hr:now-hr-service-default:test --rerun --tests 'com.nowone.hr.service.impl.DefaultHrGroupServiceTest.rejectsMixedGroupTypesOnAdd'
./gradlew --offline --console=plain --continue \
  :now-hr:now-hr-service-default:spotlessCheck \
  :now-hr:now-hr-service-default:test --rerun \
  :now-hr:now-hr-persistence-jpa:test --rerun \
  :now-hr:now-hr-inter-default:test --rerun \
  :now-hr:now-hr-graphql-service-default:test --rerun \
  :now-hr:now-hr-graphql-service-default-controller:test --rerun \
  :now-hr:now-hr-cmm:test --rerun
```

| 검사 | 결과 |
|---|---|
| rejectsMixedGroupTypesOnAdd | 수정 전 두 방향 모두 CmException 미발생으로 실패(종료 1). 수정 후 두 방향 모두 TYPE_MISMATCH, 저장·이벤트 0회(종료 0) |
| addRootGroup, addChildWithSameGroupType | 부모 생략·빈 문자열의 루트 등록 및 부서끼리·가상그룹끼리의 등록 성공. 경로·깊이·순번과 ADD 이벤트 확인 |
| rejectsMissingParentOnAdd, 기존 알 수 없는 유형 검사 | 부모 부재 오류 유지, 잘못된 유형 저장·발행 차단 |
| 전체 회귀 및 서비스 Spotless | 종료 0. XML 36개, 서비스 구현 302건, GraphQL 구현 12건·컨트롤러 15건, inter 구현 14건, cmm 1건. 실패·오류·건너뜀 0건. JPA 단독은 NO-SOURCE |

#252의 339건과 비교해 기존 루트·자식 등록 2건을 4건으로 확장하고 오류 3건을 추가했다. 나머지 337건의 클래스·테스트명·횟수는 동일하다. 선별 검사는 합계에 다시 더하지 않았다.

`GRAPHIFY_VIZ_NODE_LIMIT=0 graphify update .`는 종료 0으로 완료했다. 일부 SQL과 Gradle 파일은 파서 경고가 있어 변경 근거는 소스와 테스트로 확인했다.

**남은 범위**　신규 등록을 차단해도 기존에 유형이 섞인 계층은 그대로 남는다. 운영 데이터 유무를 확인하거나 일괄 비활성화 동작을 수정하지 않았다. Light MEDIUM의 별도 독립 검증은 요청되지 않았다.
