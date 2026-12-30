# task_m100_44_stage3.md

## 1. 단계 목표

Stage 2에서 작성한 `AmCacheInvalidationService` 인터페이스의 실제 구현체를 `now-am-inter-default`에 추가하고, 접두사 기반 캐시 제거를 지원하기 위해 `now-cm-cache` 공통 계약을 확장한다.

## 2. 작업 기준

- 브랜치: `local/task44`
- 이전 단계 보고서: `aiworks/working/task_m100_44_stage1.md`, `aiworks/working/task_m100_44_stage2.md`
- 본 단계에서 생산 코드(이벤트 리스너/서비스)에는 아직 무효화 호출을 추가하지 않는다.
- 최종 승인 전까지 별도 커밋은 하지 않는다(변경만 유지).

## 3. CmCache 접두사 제거 계약 확장

### 3.1 변경 파일

- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/CmCache.java`
  - `default Set<String> keys()`: 캐시에 저장된 키 집합을 반환한다. 분산 캐시 등 열거가 불가능하면 빈 집합.
  - `default void removeByPrefix(String prefix)`: 주어진 접두사로 시작하는 키를 모두 제거한다.

### 3.2 구현체 변경

- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/DefaultCmCache.java`
  - Caffeine `cache.asMap().keySet()`을 반환.
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/LocalDistCmCache.java`
  - `keys()`: 로컬과 분산 캐시 키의 합집합을 반환.
  - `removeByPrefix(String)`: 로컬 캐시 기준으로 키를 필터링하여 로컬/분산 양쪽에서 제거. 분산 캐시에서 키 열거가 불가능할 경우를 고려해 로컬 키를 기준으로 처리.
- `EmptyCmCache`, `AbstractSolidCache` 및 기타 구현체는 인터페이스 기본 구현을 사용하므로 추가 수정 없이 컴파일된다.

### 3.3 설계 의도

- `stringSolidCache`는 `now-am`, `now-corp`, `now-ct`, `now-hr`, `now-share` 등 여러 도메인에서 공유한다.
- `CmCache.clear()`는 전체 인스턴스를 비워 다른 도메인 캐시까지 삭제한다.
- `removeByPrefix`는 `ROLE_LIST_`, `PERM_LIST_`, `MENU_LIST_`처럼 도메인별 접두사로 선택적 제거를 가능하게 하며, 1차 안정화에서 정확성과 영향 범위를 동시에 제어할 수 있다.

## 4. DefaultAmCacheInvalidationService 구현

### 4.1 파일

- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationService.java` (신규)

### 4.2 구현 내용

- `@Qualifier("stringSolidCache")`로 주입받은 `CmSolidCache<String>`을 사용한다.
- 접두사 상수:
  - `ROLE_LIST_`
  - `PERM_LIST_`
  - `MENU_LIST_`
- 메서드 구현:
  - `invalidateRoleListCache()`: `stringSolidCache.removeByPrefix("ROLE_LIST_")`
  - `invalidatePermListCache()`: `stringSolidCache.removeByPrefix("PERM_LIST_")`
  - `invalidateMenuListCache()`: `stringSolidCache.removeByPrefix("MENU_LIST_")`
  - `invalidateAllAuthorityCaches()`: 세 접두사 제거를 순서대로 호출.

### 4.3 테스트

- `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationServiceTest.java` (신규)
- Mockito로 `CmSolidCache<String>`을 모의 생성하여 각 메서드 호출 시 정확한 접두사로 `removeByPrefix`가 호출되는지 검증.
- 4개 테스트 모두 통과.

## 5. 빌드 및 테스트 결과

### 5.1 타겟 모듈

```bash
.\gradlew :now-am:now-am-inter-default:test :now-cm:now-cm-cache:test
```

결과: BUILD SUCCESSFUL

- `now-cm:now-cm-cache`: 컴파일 및 테스트 클래스 정상.
- `now-am:now-am-inter-default`: `DefaultAmCacheInvalidationServiceTest` 4건 통과.

### 5.2 Stage 2 테스트 확인

```bash
.\gradlew :now-am:now-am-service-default:test
```

결과: 29건 중 19건 실패, 모두 `WantedButNotInvoked`.

- Stage 3 구현체 추가만으로는 생산 코드에서 무효화 호출이 추가되지 않았으므로, Stage 2 테스트는 여전히 의도한 실패 상태다.
- 이는 Stage 4에서 생산 코드에 무효화 호출을 추가하면 해결된다.

### 5.3 전체 모듈 컴파일

```bash
.\gradlew compileJava
```

결과: `:now-corp:now-corp-webmvc-server:compileJava`에서 사전에 존재하던 `caffeine` 패키지 미존재 오류로 실패.

- 해당 오류는 `now-corp-webmvc-server` 모듈의 의존성 설정 문제로, 본 작업과 무관하다.
- `now-cm-cache`, `now-am-inter-default`, `now-am-service-default`, `now-am-service` 등 본 작업 관련 모듈은 정상 컴파일된다.

## 6. 변경 파일

### 6.1 신규 파일

- `now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationService.java`
- `now-am/now-am-inter-default/src/test/java/com/nowone/am/inter/impl/DefaultAmCacheInvalidationServiceTest.java`

### 6.2 수정 파일

- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/CmCache.java`
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/DefaultCmCache.java`
- `now-cm/now-cm-cache/src/main/java/com/nowone/cm/cache/impl/LocalDistCmCache.java`

## 7. 위험 및 고려사항

- `LocalDistCmCache.removeByPrefix`는 분산 캐시의 키를 직접 열거할 수 없는 구현체(`AbstractSolidCache` 등)에 대해 로컬 캐시 키만 기준으로 제거한다. 운영 환경에서 클러스터 노드 간 완전한 무효화가 필요하다면 별도의 이벤트 브로드캐스트나 분산 캐시 그룹 제거 방식을 Stage 4 이후에 검토해야 한다.
- `CmCache`에 추가된 메서드는 `default` 메서드이므로 기존 구현체와 하위 모듈에 바이너리/소스 호환성을 유지한다.
- `AbstractSolidCache`의 `clear()`는 그룹 전체를 제거할 수 있으므로, 향후 클러스터 전체 무효화가 필요한 경우 대안이 될 수 있다.

## 8. 검증

- `CmCache` 확장 메서드가 인터페이스 기본 구현으로 제공되어 모든 기존 구현체가 컴파일된다.
- `DefaultCmCache.keys()`는 Caffeine의 실제 키 집합을 반환한다.
- `LocalDistCmCache.removeByPrefix`는 로컬 기준 키로 양쪽 캐시에서 제거한다.
- `DefaultAmCacheInvalidationService`는 `stringSolidCache.removeByPrefix`를 올바른 접두사로 호출한다.

## 9. 다음 단계

Stage 4에서는 생산 코드의 이벤트 리스너와 서비스 구현체에 `AmCacheInvalidationService` 무효화 호출을 추가하고, Stage 2에서 작성한 실패 테스트들을 통과시킨다.
