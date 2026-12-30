# 단계 1 완료 보고서: 영향 사용자 역산 쿼리 및 Repository 메서드 추가

| 항목 | 내용 |
|---|---|
| 이슈 | #49 |
| 단계 | 1 |
| 완료일 | 2026-06-24 |

## 작업 내용

### 1.1 AmResourceRepository 확장
- `listByPermHashOid(String permHashOid)`: permHashOid로 리소스 목록 조회
- `listByPermHashOidAndResType(String permHashOid, String resType)`: permHashOid 및 resType으로 필터링된 리소스 조회

### 1.2 AmResourceJPAdapterRepository 구현
- `SearchParam` 기반 JPA 조회로 구현
- 기존 `AbstractTreeJPAAdapter.list(SearchParam)` 재사용

## 검증 결과
- `./gradlew :now-am:now-am-service-default:compileJava` BUILD SUCCESSFUL

## 변경 파일
- `now-am/now-am-persistence/src/main/java/com/nowone/am/persistence/AmResourceRepository.java`
- `now-am/now-am-persistence-jpa/src/main/java/com/nowone/am/persistence/jpa/AmResourceJPAdapterRepository.java`
