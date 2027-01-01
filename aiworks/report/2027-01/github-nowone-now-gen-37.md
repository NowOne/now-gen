# 배치 트랜잭션 단위와 사전 검증

[GitHub #37](https://github.com/NowOne/now-gen/issues/37) · [REQ-076](../../../docs/requirements/coverage.md#req-076) · 2027-01-02 · `9ff2180` 기준 `local/task37` 작업본

## 변경 결과

[공통 처리 단위](../../../platform/transaction/src/main/java/com/nowone/cm/service/BatchTransactions.java)를 [공통 코드 일괄 등록](../../../components/reference/api/src/main/java/com/nowone/share/service/ShareCodeBatch.java)에 적용했다. 서버에서 전체, 묶음, 개별 항목, 업무 그룹, 임시 적재, 사용자 정의 중 하나를 선택할 수 있다. [등록 서비스](../../../components/reference/application/src/main/java/com/nowone/share/service/impl/DefaultShareCodeBatch.java)는 기존 등록 권한과 단건 저장을 재사용한다. 별도 실행기나 예약은 필요 없다. [사용 방법](../../../docs/design/business.md#배치-등록의-처리-단위)에 처리 결과와 오류별 동작을 정리했다.

## 수락 조건 검증

변경 전 단건 등록을 행마다 독립 실행하면 둘째 행에서 검증 오류가 발생해도 첫 행이 남았다. 변경 후 같은 세 행을 전체 처리하자 첫 행은 롤백되고 둘째 행은 오류, 마지막 행은 미처리로 반환됐다. H2에 남은 행은 없었다.

[H2·JPA 통합 시험](../../../components/reference/application/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)에서 다섯 행 중 넷째 저장을 CHECK 제약으로 실패시켰다. 세 방식 모두 SQL 상태 23513을 확인했다. 다음 단위는 실행하지 않았다.

| 처리 단위 | 예상 잔여 행 수 | 실제 저장 결과 |
|---|---:|---|
| 전체 | 0 | 없음 |
| 두 행 묶음 | 2 | 첫째·둘째 |
| 개별 | 3 | 첫째·둘째·셋째 |

- 입력 오류는 실패한 단위만 취소하고 다음 단위를 처리했다. 네 행에서 둘째 행이 잘못됐을 때 두 행 묶음은 3·4행, 개별은 1·3·4행, 코드 유형별 그룹은 1·4행, 홀짝으로 나눈 사용자 정의는 1·3행을 저장했다.
- 사전 검증은 필수값 누락, 공백 정리 후 입력 내 중복과 기존 코드 중복을 확인했다. 임시 적재에서 한 행이 잘못되면 저장과 이벤트 발행이 모두 없었다. 유효한 두 행은 두 건을 저장하고 두 번 발행했다.
- 등록 권한이 없거나 마지막 행에 다른 회사가 지정된 경우 검증과 등록을 모두 거부했다. 기존 한 건을 보존하고 코드 서비스와 이벤트 발행을 호출하지 않았다. 로그인 회사와 요청 회사가 다를 때도 검증을 거절했다. 설정 변경 경로는 추가하지 않았다.

## 검사 결과

관련 시험은 공통 서비스 15건, 공통 업무 163건, 기존 GraphQL 행 검증 4건으로 총 182건이 통과했다. 문서 검사 오류는 0건이다.

13개 도메인을 포함한 전체 회귀 시험은 1,303건 통과, 실패·건너뜀·누락·미연결 조건 각 0건이다. 관련 시험과 중복될 수 있어 합산하지 않았다. 실행 근거는 작업 폴더의 `build/test-evidence/20270102-005655-496e85aa/result.md`와 `summary.json`에 있다.

```powershell
.\gradlew.bat :now-cm-service:test --rerun :now-share-application:test --rerun :now-share-graphql:test --tests '*ShareCodeRowValidationTest' --rerun --console=plain
python -B project-test changed --plan
python -B project-test changed
```

## 적용 범위와 한계

서버 서비스에 적용했다. 기존 UI와 GraphQL은 변경하지 않았다. 첫 적용 업무는 한 번에 최대 100행이며 임시 적재는 요청 중 메모리에서만 유지된다. 단위별로 독립 커밋하므로 이후 DB 오류가 앞서 커밋된 단위를 취소하지 않는다. 검증 함수는 조회 전용으로 작성해야 한다. 권한 판정과 이벤트 발행은 시험 대역을 사용했고 실제 외부 발송, 운영 DB와 Native Image는 시험하지 않았다.
