# #192 Stage 2 — 동시 채번 충돌 재현

M100 / `local/task192` / 승인된 Stage 1~3 범위. `ShareHistoryConcurrentVersionTest.java`는 H2 단일 스키마에 `share.dbml:416`의 유니크 키만 테스트용으로 추가한다. 4개 스레드가 각각 별도 EntityManager·트랜잭션을 사용하며, 모두 실제 어댑터 `getNextTargetVersion` 조회를 끝낸 뒤 INSERT/flush/commit을 시도한다. PK·요청 ID는 서로 다르며 `targetOid`는 비어 있지 않다. 지정 키의 SQLState `23505`만 관측 결과로 분류하고, 그 외 예외는 테스트에 전파한다. 재시도·폴백은 없다.

| 실행 | 명령 | 종료 | JUnit XML 테스트/실패/오류/건너뜀 |
|---|---|---:|---|
| 1 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain` | 0 | 23/0/0/0 |
| 2 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain --rerun` | 0 | 23/0/0/0 |
| 3 | `.\gradlew.bat :now-share:now-share-persistence-jpa:test --console=plain --rerun` | 0 | 23/0/0/0 |
| 포맷 초기 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessJavaCheck --console=plain` | 1 | 해당 없음 — 신규 두 파일 포맷 위반 |
| 포맷 적용 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessApply --console=plain` | 0 | 해당 없음 |
| 포맷 재확인 | `.\gradlew.bat :now-share:now-share-persistence-jpa:spotlessJavaCheck --console=plain` | 0 | 해당 없음 |

`--rerun`은 모듈 테스트 태스크가 캐시/UP-TO-DATE로 생략되지 않도록 사용했다. 각 실행에서 해당 신규 테스트 XML은 `1/0/0/0`이다. 세 번의 결과 원문(1~3회 순서):

```text
history-race reproduced=true versions=[1, 1, 1, 1] success=1 conflicts=3
history-race reproduced=true versions=[1, 1, 1, 1] success=1 conflicts=3
history-race reproduced=true versions=[1, 1, 1, 1] success=1 conflicts=3
```

1회차 대표 예외 원문(2회차 동일, 3회차는 H2 내부 `key:2`):

```text
history-conflict org.hibernate.exception.ConstraintViolationException -> org.h2.jdbc.JdbcSQLIntegrityConstraintViolationException SQLState=23505: Unique index or primary key violation: "PUBLIC.UK_SHARE_HISTORY_TARGET_VERSION INDEX PUBLIC.UK_SHARE_HISTORY_TARGET_VERSION_INDEX_F ON PUBLIC.NOW_SHARE_HISTORY(TARGET_TYPE NULLS FIRST, TARGET_OID NULLS FIRST, TARGET_VERSION NULLS FIRST) VALUES ( /* key:3 */ 'ShareConfig', 'concurrent-target', 1)"; SQL statement:
insert into now_share_history (action_type,actor_client_ip,actor_user_agent,actor_user_oid,client_oid,event_time,first_str,hist_after,hist_before,hist_checksum,hist_reason,hist_summary,hist_system,insert_time,insert_user,request_id,request_seq,rollback_oid,second_str,session_id,target_key1,target_key2,target_oid,target_type,target_version,third_str,oid) values (?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?) [23505-240]
```

**영향:** 같은 버전 `1`을 읽은 네 트랜잭션 중 하나만 커밋했고 세 INSERT는 실패해 이력이 남지 않았다. 행 수가 성공 건수와 같음을 확인했다. 이 스케줄에서 세 번 동일했으나 임의 환경의 안정성을 보증하지 않는다.

**남은 위험·다음 단계:** 운영 유니크 키 배치·NULL 처리·격리·상위 업무 트랜잭션 전파는 미검증이다. Stage 3 진입 조건인 격리 재현 및 3회 검증 확보. Stage 4에서 운영 계열 DB와 호출 체인 영향은 별도 승인 후 확인한다. GenTest·전체 스위트·운영/공유 DB·Graphify 갱신은 제외했다.
