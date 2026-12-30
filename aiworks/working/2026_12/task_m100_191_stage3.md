# #191 Stage 3 — 모듈 회귀 검증 및 매뉴얼 정합

- **대상:** [NowOne/now-msa #191](https://github.com/NowOne/now-msa/issues/191) · `m100` · `local/task191` · 시작 HEAD `3464a1ba5`
- **상태:** [통합계획 v1 §6](../../plans/2026_12/task_m100_191.md#6-중단-조건롤백승인-게이트)의 사전 일괄 승인 범위에서 검증과 문서 정합을 수행했다. Java 변경 및 커밋 없음.

## 검증 결과

세 명령의 `--dry-run`은 각각 종료 0이었다. 대상 모듈 `test` 외 테스트, GenTest, 포맷 적용 태스크는 그래프에 없었다. 테스트 소스의 세 DB 설정은 모두 `jdbc:h2:mem:`이었다.

| 명령 | 종료 코드 | 실행 상태 | JUnit 전체 / 성공 / 실패 / 오류 / 건너뜀 |
| --- | ---: | --- | --- |
| `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain` | 0 | 대상 태스크 `UP-TO-DATE` | **21 / 21 / 0 / 0 / 0** (재사용 XML) |
| `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessJavaCheck --console=plain` | 0 | 대상 태스크 `UP-TO-DATE` | 해당 없음 |
| `.\gradlew.bat :now-share:now-share-persistence-jpa:compileJava --console=plain` | 0 | 대상 태스크 `UP-TO-DATE` | 해당 없음 |

테스트 명령 직후 `now-share/now-share-persistence-jpa/build/test-results/test/TEST-*.xml` 네 개의 `tests`, `failures`, `errors`, `skipped`와 성공 `testcase`를 직접 집계했다. `ShareHistoryTargetVersionTest` 3/3, `ShareCacheKeyContractTest` 7/7, `ShareCacheTtlContractTest` 8/8, `ShareDbCacheGroupQueryTest` 3/3이다. 실행 전후 XML 수정 시각이 같아 이번 명령에서 테스트가 새로 실행되지는 않았다. 실제 실행 증거는 [Stage 2](task_m100_191_stage2.md)에 있다.

## 매뉴얼 갱신

- [이벤트 이력 기록 정책 §2.3](../../../docs/reference/event-history.md#23-버전-채번-계약--null-식별자-행의-유형별-체인)의 “항상 1” 설명을 “동일 `target_type`의 null-oid 행이 한 체인을 이루고 순차 저장 시 1, 2, 3 …으로 증가”로 바꿨다. §2 표에도 채번 규칙을 추가했다.
- `targetOid == null` 전용 `IS NULL` JPQL 분기, `OR`/`COALESCE` 조건을 쓰지 않은 이유, 식별자 경로 불변을 명시했다.
- 기존 버전 1 이후 `MAX+1`로 이어지는 방식, 데이터 보정·마이그레이션 없음, 복합 유니크 인덱스의 NULL 취급 전제와 미검증 범위를 기록했다. §6 참조와 §7 변경 이력에 #191을 추가했다.

## 남은 위험과 Stage 4 진입 조건

- 동시 `MAX+1` 채번의 중복·제약 충돌, 운영 DB별 실행 계획·NULL 취급, 기존 중복 버전 보정, `ROLLBACK` 체인 정책과의 상호작용은 미검증이다.
- 운영·공유 DB, 운영 DDL, 전체 스위트, GenTest, `spotlessApply`는 실행하지 않았다. Graphify 갱신은 산출물이 계획서 §5 범위 밖이어서 실행하지 않았다.
- 정식 Stage 4 전이에는 사전 일괄 승인 범위, Stage 3 커밋, 검증 종료 0·신규 및 회귀 실패 0, 변경 범위 준수, 강제 중단 조건 미해당이 필요하다. 지정 검증 및 문서 갱신을 마쳤으며 커밋은 오케스트레이터에 인계한다. 요청받은 Stage 4 문서는 미커밋 초안으로 작성하며, 커밋 전 전이가 완료됐다고 주장하지 않는다.
