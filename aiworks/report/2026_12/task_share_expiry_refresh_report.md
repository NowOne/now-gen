# 만료 정리 중 갱신된 캐시 보존

2026-12-14 · Light · MEDIUM · `fix/share-expiry-refresh` · 기준 `local/devel` @ `01ec9e7e1`

사용자의 만료 정리 중 데이터 보호 요청에 따라 영속 캐시와 공유 캐시에서 삭제 시점에 만료 여부를 다시 확인한다. 격리 H2에서 후보 조회와 삭제 사이에 커밋된 갱신을 재현했다. 로컬 통합은 승인 대기 중이다.

## 변경과 영향

- 기존 저장 쿼리는 동일 키를 갱신할 때 ID를 유지한다. 기존 정리 경로는 후보를 조회한 뒤 ID로만 삭제하므로 그 사이 TTL이 연장된 행도 삭제했다.
- `ShareDbCacheJPAdapterRepository`와 `ShareSolidCacheJPAdapterRepository`의 `removeExpiresAt`은 정리 시각을 한 번 읽는다. 각 JPA 저장소의 `deleteExpiredByCacheIdIn`은 후보 ID에 속하고 만료 시각이 그 기준보다 이른 행만 한 번의 DELETE로 지운다. 추가 조회와 스키마 변경은 없다.
- 실제 삭제 수를 반환하므로 갱신이 있으면 한도보다 적을 수 있다. 용량 정리인 `removeOldest`는 기존 ID 삭제 경로를 유지한다. [캐시 개발 문서](../../../docs/reference/now-share/cache.md)에 두 경로를 구분했다.

## 검증

`ShareCacheTtlContractTest`에서 정리 세션의 DELETE 실행 직전에 별도 트랜잭션으로 후보 4건 중 3건을 갱신했다. 기존 구현에서는 두 캐시 모두 4건을 삭제해 15건 중 2건이 실패했다. 수정 후에는 만료 시각이 기준보다 1ms 뒤인 행, 무기한 행, 기준 시각과 같은 행을 보존했다. 갱신된 값과 실제 삭제 수 1건도 확인했다. 용량 정리에서 무기한 항목이 삭제되는 테스트를 포함해 15건 모두 통과했다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-persistence-jpa:test --tests "*ShareCacheTtlContractTest" --rerun
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-graphql-service-default-controller:test --rerun :now-share:now-share-persistence-jpa:spotlessCheck --continue
$env:PYTHONPATH='D:/nowworks/now-msa/build/docs-tools'
python -B scripts/check-docs.py
git diff --check
```

전체 `now-share` 테스트 127건 통과, 실패·오류·건너뜀 0건. JPA Spotless와 공백 검사가 통과했고 문서 188개와 링크 2,825개 검사에서 오류가 없었다. 작업 트리의 코드 그래프도 갱신했다. 운영 DB별 격리 수준과 잠금 대기 동작은 검증하지 않았다.
