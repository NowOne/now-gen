# 공유 그룹의 루트 추가와 재정렬 동시성 검증

2026-12-14 · Light · MEDIUM · `test/share-group-root` · 기준 `local/devel` @ `35b84fe64`

그룹 루트의 동시 추가·재정렬 테스트에서 순번 충돌이 재현됐다. 작업지시자의 승인으로 현재 스키마에 대한 단일 JVM 잠금 적용과 전체 재검증까지 범위를 확대했다. 로컬 병합은 승인 대기 중이다.

## 재현과 변경

H2에 DBML의 부모와 순번 유일 제약을 적용했지만 부모가 NULL인 루트는 순번이 중복될 수 있었다. 수정 전 전체 157건 중 다음 3건이 실패했다.

| 겹친 요청 | 수정 전 | 수정 후 |
| --- | --- | --- |
| 빈 트리에 두 루트 추가 | 0, 0 | 0, 1 |
| 마지막 순번 10 뒤에 두 루트 추가 | 11, 11 | 11, 12 |
| 루트 추가 직후 기존 루트를 맨 앞으로 이동 | 신규 루트 11 | 신규 루트 12 |

- `DefaultShareGroupService`에서 목적지 부모가 null 또는 빈 문자열이면 순번을 읽기 전에 현재 스키마의 루트 잠금을 획득한다. 자식 추가·이동은 부모 행 잠금을 유지한다.
- `ShareTransactionLock`은 Hibernate 스키마 식별자별로 루트 순번을 보호한다. 회사 조건이나 그룹 유형으로 나누지 않는다. 이력과 서버 키는 각각 독립된 잠금 키를 유지한다.
- 커밋·롤백 시 잠금을 해제한다. 같은 트랜잭션은 재진입 시 앞선 변경을 flush한다. 다른 스레드는 최대 10초 대기하고 같은 스레드의 독립 트랜잭션이 외부 잠금과 충돌하면 즉시 실패한다.

## 검증

그룹 트리 통합 11건과 저장소 잠금 2건을 반복 실행했다. 요청 순서별 커밋 결과, 경로·깊이, 이벤트, 롤백 후 재시도, 연속 쓰기, 중단된 외부 트랜잭션 보호 및 Hibernate 식별자별 잠금 분리를 확인했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests "*ShareGroupTreeIntegrationTest" --rerun :now-share:now-share-persistence-jpa:test --tests "*ShareGroupLockContractTest" --rerun --continue
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck --continue :now-share:now-share-persistence:spotlessCheck
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
python -B scripts/check-docs.py
git diff --cached --check
```

전체 now-share 테스트 159건 통과, 실패·오류·건너뜀 0건. 연동 41건, JPA 48건, 서비스 54건, GraphQL 서비스 14건, 컨트롤러 2건을 실행했다. 수정 모듈 3개의 Spotless와 문서 188개·링크 2,831개 검사를 통과했다.

## 적용 범위

운영 DB와 스키마, 공통 트리 코드는 변경하지 않았다. 단일 JVM에서 대기 후 앞선 커밋을 볼 수 있는 격리 수준을 전제로 한다. 다중 JVM과 직접 SQL은 보호 범위 밖이다. 격리된 H2에서 검증했으며 실제 스키마 전환과 운영 DB는 검증하지 않았다. [그룹 개발 안내](../../../docs/reference/now-share/group.md#잠금과-이력-확인)에 제한을 기록했다.
