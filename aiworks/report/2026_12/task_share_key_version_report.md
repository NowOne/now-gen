# 서버 키 동시 발급 시 버전 충돌 방지

2026-12-14 · Light · MEDIUM · `fix/share-key-version` · 기준 `local/devel` @ `a9d722afa`

사용자의 서버 키 동시 채번 충돌 방지 요청에 따라 단일 JVM에서 같은 테넌트와 키 유형의 JPA 발급 순서를 보장한다. 동시 발급 4건의 반환값과 DB 버전이 일치했다. 로컬 통합은 승인 대기 중이다.

## 변경과 검토

- 기존에는 서비스가 최신 키 행을 읽어 버전을 더한 뒤 저장했다. 이제 JPA 삽입 직전에 유형별 최대 버전만 조회한다. 입력 버전은 무시하며 최대 버전이 없으면 1부터 시작한다. 정수 범위 초과는 저장 전에 중단한다.
- 이력 채번 잠금을 `ShareVersionLock`으로 일반화했다. 서버 키와 이력은 서로 다른 레코드를 잠금 키로 사용한다. 동일 트랜잭션의 재진입 시 먼저 flush하고 커밋 또는 롤백 때 잠금을 해제한다. 대기 한도는 10초다. 같은 스레드의 중단된 외부 트랜잭션이 동일 잠금을 보유하면 즉시 예외를 전달한다.
- 키 생성과 변환, 신규 DISABLED 상태, 활성화·만료 처리와 운영 스키마는 유지했다. [명세](../../../docs/specs/now-share/SRS.md)의 FR-005와 DBML 인덱스 설명 및 이력 잠금 참조를 갱신했다.

## 검증

수정 전 최초 발급 및 기존 버전 7 이후의 동시 발급 모두 H2의 유형별 버전 유일 키를 위반했다. 중단된 외부 트랜잭션 보호와 기존 null 버전 처리도 실패했다. 수정 후 첫 발급은 1~4, 기존 7 이후에는 8~11이 저장됐다. 추가로 SIGN과 ENCRYPT의 독립성, 연속 발급, 롤백 후 재발급과 정수 한계를 확인했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests "*ShareServerKeyConcurrentVersionTest" --rerun :now-share:now-share-persistence-jpa:test --tests "*ShareHistoryConcurrentVersionTest" --rerun :now-share:now-share-persistence-jpa:spotlessCheck :now-share:now-share-service-default:spotlessCheck --continue
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck --continue
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
python -B scripts/check-docs.py
git diff --check
```

서버 키 6건과 기존 이력 채번 7건을 포함한 전체 now-share 테스트 150건 통과. 두 모듈 Spotless와 공백 검사, 문서 188개와 링크 2,829개 검사 통과. 작업 트리의 코드 그래프도 갱신했다.

## 적용 범위

이전 이력 작업과 같은 단일 JVM 범위를 적용했다. 앞선 커밋을 읽을 수 있는 격리 수준이 필요하다. 여러 JVM, 직접 SQL 및 기존 키 수정은 보호하지 않는다. 키 생성·변환은 테스트 대역으로 대체했다. 격리 H2에만 DBML 유일 제약을 추가했으며 운영 DB 인덱스는 확인하거나 변경하지 않았다.
