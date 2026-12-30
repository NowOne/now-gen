# 캐시 초기 등록 시 키 재조회 제거

2026-12-12 · Light · LOW · 기준 `39bab04d2`

`AbstractCacheConfig.defaultCacheManager()`에서 키를 순회하며 값을 다시 읽던 코드를 `cacheMap.forEach(cacheManager::put)`으로 바꿨다. 초기 맵이 null이면 빈 관리자를 반환하고, 개별 항목 검증과 등록은 기존과 같이 `CmCacheManager.put()`에 맡긴다.

변경 전 `AbstractCacheConfigTest.registersCachesWithoutChangingAccessOrder()`에서 접근 순서로 정렬하는 `LinkedHashMap`에 캐시 두 개를 넣었다. 순회 중 첫 번째 키를 다시 조회하면서 순서가 바뀌어 `ConcurrentModificationException`이 발생했다. 변경 후 원본 순서를 유지한 채 두 캐시가 등록됐다. 빈 맵, null 입력, 이름별 인스턴스 보존도 검증했다.

```powershell
.\gradlew.bat --offline :now-cm:now-cm-webmvc-boot:test --rerun :now-cm:now-cm-cache:test --rerun :now-cm:now-cm-webmvc-boot:spotlessCheck --console=plain
```

`now-cm-webmvc-boot` 테스트 33건과 `now-cm-cache` 테스트 26건이 모두 통과했다. 변경 모듈의 Spotless 검사도 통과했다.
