# 공통 코드 동시 등록 시 자동 정렬 순번 중복 방지

2026-12-15 · Light · MEDIUM · `fix/share-code-order` · 기준 `local/devel` @ `b22dd01ab`

작업지시자의 공통 코드 동시 등록 순번 중복 방지 요청에 따라 [FR-004 및 NFR-202](../../../docs/specs/now-share/SRS.md#fr-004--공통-코드sharecode-변경)를 보완했다. 로컬 통합은 별도 승인 대상이다.

## 변경과 적용 범위

- [서비스](../../../now-share/now-share-service-default/src/main/java/com/nowone/share/service/impl/DefaultShareCodeService.java)는 OID를 준비하고 저장된 순번을 포함한 등록 이벤트를 발행한다. 정렬된 마지막 행을 먼저 읽는 경로를 제거했다.
- [JPA 저장소](../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareCodeJPAdapterRepository.java)는 등록 시 스키마와 코드 유형별로 [트랜잭션 잠금](../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/ShareTransactionLock.java)을 얻는다. 순번이 없거나 0 이하이면 [최대 순번 조회](../../../now-share/now-share-persistence-jpa/src/main/java/com/nowone/share/persistence/jpa/repository/ShareCodeJPARepository.java)를 한 번 실행해 다음 양수 순번을 부여한다. 직접 입력한 양수는 유지한다.
- 기존 잠금과 마찬가지로 대기는 최대 10초이며 트랜잭션 종료 시 해제한다. 같은 트랜잭션의 연속 등록과 다른 유형의 독립 등록을 지원한다.
- 단일 JVM에서 앞선 커밋을 볼 수 있는 격리 수준을 전제로 한다. 여러 JVM, 직접 SQL, 기존 행 수정 및 직접 지정한 중복 순번은 보호 범위 밖이다. 기존 데이터와 DB 스키마, 의존성은 변경하지 않았다.

## 검증

[동시 등록 테스트](../../../now-share/now-share-service-default/src/test/java/com/nowone/share/service/impl/ShareCodeConcurrentOrderTest.java)를 H2에서 실행했다. 수정 전 5건 중 4건이 실패했다. 빈 유형은 `[1, 1, 1, 1]`, 기존 최대 순번이 7인 유형은 `[8, 8, 8, 8]`로 중복됐다. 외부 트랜잭션과 같은 유형의 중첩 등록이 차단되지 않았고 최대 순번을 초과해도 저장을 중단하지 않았다.

수정 후 반환값과 저장값은 각각 `[1, 2, 3, 4]`와 `[8, 9, 10, 11]`로 일치했다. 순번이 비어 있거나 음수만 있는 기존 행에 대한 검증을 추가해 6건을 통과했다. 롤백 후 첫 순번을 다시 사용했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-service-default:test --tests '*ShareCodeConcurrentOrderTest' --rerun
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-share:now-share-service-default:spotlessCheck :now-share:now-share-persistence-jpa:spotlessCheck :now-share:now-share-cmm:spotlessCheck :now-share:now-share-inter-default:spotlessCheck :now-share:now-share-persistence:spotlessCheck --continue
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
$env:PYTHONUTF8='1'
python -B scripts/check-docs.py
git diff --cached --check
```

now-share 테스트 185건이 통과했다. 조회 연동 42건, JPA 48건, 서비스 79건, GraphQL 14건, 컨트롤러 2건으로 실패·오류·건너뜀은 0건이다. 5개 모듈 Spotless, 문서 189개와 링크 2,877개 검사를 통과했다. 작업 공간의 코드 그래프도 갱신했다.

저장소 밖의 격리 H2에서 같은 유형에 8건씩 10회 연속 등록해 반환값과 전체 DB 순번을 대조했다. 처음 샌드박스에서 실행한 임시 검사는 응답이 없어 종료했다. 별도 실행에서 이벤트 발행을 생략한 경우와 원래 Mockito 대역을 사용한 경우 모두 80행이 1부터 80까지 중복·누락 없이 저장됐다. 이 검사는 자체 검증이며 운영 DB와 여러 JVM은 검증하지 않았다.
