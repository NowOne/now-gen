# 공유·영속 캐시 기본 TTL 저장 오류 수정

2026-12-13 · Light · MEDIUM · 기준 `local/devel` @ `c5a3e93f6` · 평가 F-03-003

공유 캐시의 기본 `put(key, value)`이 저장 호출 전에 중단되던 문제와 영속 캐시의 `set(..., null)`에서 예외가 전달되던 문제를 수정했다. 사용자의 진행 요청에 따라 구현했으며 최종 통합은 대기 중이다.

## 변경 범위

- `now-share-inter-default`의 `DefaultShareSolidCacheInterService.put`과 `DefaultSharePersistCacheInterService.set`이 저장 직전에 패키지 내부의 `CacheTtl.inMillis`를 사용한다. TTL 누락·null·0·음수는 `0L`로 통일하고 양수는 밀리초 단위로 유지한다.
- 기존 저장 계층은 `0L`에 대해 `expires_at`을 null로 기록하므로 만료 기한이 없다. [DB 캐시](../../../docs/db/dbml/share.dbml#L544)와 [공유 캐시](../../../docs/db/dbml/share.dbml#L589)의 기존 정책을 따른다. 만료가 필요한 호출은 양수 TTL을 넘겨야 한다.
- `now-share-inter`의 공개 메서드에 TTL 의미를 명시했다. 시그니처, 그룹 태그와 키 인코딩, 직렬화, 예외 처리, DB 스키마, HTTP 파라미터의 기존 기본 만료 시간은 유지했다.

## 검증

수정 전 `ShareCacheTtlDelegationTest` 14건 중 7건이 실패했다. 공유 캐시에서 저장 호출이 누락된 경우 5건, 영속 캐시의 null 언박싱 예외 1건, 음수 전달값 차이 1건이다. 수정 후 신규 14건과 H2 저장소의 기존 `ShareCacheTtlContractTest` 10건이 통과했다. 연계 테스트는 저장 서비스의 호출 횟수와 인자를 검증하고 JPA 테스트는 실제 저장소의 만료·재조회 동작을 검증한다.

```powershell
.\gradlew.bat --offline --console=plain :now-share:now-share-inter-default:test --rerun :now-share:now-share-persistence-jpa:test --rerun :now-share:now-share-service-default:test --rerun :now-share:now-share-graphql-service-default:test --rerun :now-share:now-share-inter:spotlessCheck :now-share:now-share-inter-default:spotlessCheck --continue
```

총 87건 통과. 연계 구현 24건, JPA 31건, 업무 서비스 18건, GraphQL 서비스 14건이다. 두 수정 모듈의 Spotless 검사와 `git diff --check`도 통과했다. 운영 DB와 실제 서버는 사용하지 않았다.
