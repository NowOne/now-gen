# #155 수정 구현계획 v2 — AM 캐시 우회 및 개발자 변경 반영

- `m100` · `local/task155` · 구현계획 v1 (당시 경로 `task_m100_155_impl.md`) · Stage 1 중단 보고 (당시 경로 `../../report/2026_12/task_m100_155_report.md`)
- [수정 수행계획 v2](task_m100_155_v2.md) 및 Stage 1~3 Batch 범위 승인 완료. 수정 구현계획, 운영 코드 변경, 개발자 변경의 별도 커밋 및 Batch 재개는 승인 대기다.

## 개발자 변경

`now-am/now-am-inter-default/src/main/java/com/nowone/am/inter/impl/DefaultAmModelInterService.java`의 미커밋 변경을 그대로 보존한다. 역할·퍼미션·메뉴 조회 키에서 `compOid` 접두사가 제거되어 기존 사용자별 삭제 키와 일치한다. 개발자 변경은 추가 편집하지 않고, 수정 계획 승인 후 검증하여 별도 커밋으로 구분한다.

## 제안 범위와 완료 기준

1. **개발자 변경 검증:** `DefaultAmModelInterService`의 세 조회 식과 `DefaultAmCacheInvalidationService`의 세 삭제 식을 대조한다. 동일 사용자에 대해 같은 키이며 다른 사용자에 대해 키가 다름을 확인한다. 변경 모듈 컴파일을 통과하면 기존 개발자 소스에 추가 편집 없이 별도 커밋한다.
2. **AM 한정 우회:** 관리자 서버 `CacheConfig.java`의 `amRoleSolidCache`, `amPermSolidCache`, `amMenuSolidCache`만 전용 no-op `CmSolidCache`로 연결한다. 빈 이름·타입·관리자 등록을 유지한다. `AmNoOpSolidCache.java`는 읽기 시 미스를 반환하고 로더 결과를 보관하지 않으며 쓰기·삭제는 효과가 없다. `AmCacheBypassTest.java`에서 AM 빈 세 개와 비 AM 빈을 대조하고, 실제 AM 조회/권한 검사 경계에 제어 가능한 가짜 원본을 연결해 철회 전 허용 → 철회 후 불허, 원본 예외 → 과거 권한으로 허용되지 않음을 확인한다. 전체 서버·공유 DB를 기동하지 않는다.
3. **검증과 보고:** 개발자 변경과 AM 우회 증거를 구분한다. 모든 참여 노드에 적용된 이후의 신규 조회만 보장 범위다. 기존 세션·진행 중 요청과 원본 조회 부하·지연은 별도 확인 사항이다.

## 검증 명령과 커밋 경계

```powershell
.\gradlew.bat --offline --console=plain :now-am:now-am-inter-default:compileJava
.\gradlew.bat --offline --console=plain :now-mvc-server:now-admin-mvc-server:test --tests com.nowone.web.mvc.spring.config.AmCacheBypassTest
.\gradlew.bat --offline --console=plain :now-am:now-am-inter-default:spotlessCheck :now-mvc-server:now-admin-mvc-server:spotlessCheck
git diff --check
```

- 최초 실행 전 `--dry-run`으로 생성 테스트·서버 기동·외부 연동 작업이 없는지 확인한다. 없는 의존성을 다운로드하거나 설정을 수정하지 않는다.
- Stage 1: 컴파일 및 키 대조. Stage 2: 선택 테스트 및 대상 포맷 검사. Stage 3: 결과 종합, 선택 테스트 XML에서 실행 건수와 실패·오류·건너뜀 0 확인, 최종 diff 범위 검사. 소스 변경 후 Graphify는 HTML 없이 갱신하되 산출물은 커밋하지 않는다.
- 검증 실패 또는 허용 범위 초과 시 `BLOCKED`. 완료 단계만 명시적 파일 지정으로 커밋한다. 개발자 변경은 기능 변경과 분리하며, 기존 Stage 1 실패 테스트와 v1 자료를 수정하거나 새 Batch 커밋에 섞지 않는다. 완료된 단계 커밋이 롤백 단위이며 자동 롤백은 하지 않는다.

## 미해결 범위와 재개 조건

AM 우회는 일반 L2 삭제 실패를 수정하지 않는다. 기존 Stage 1 재현 테스트는 삭제하거나 성공으로 바꾸지 않으며, 공통 캐시 경합·TTL·그룹 삭제는 미완료로 남긴다. 이 안을 #155의 현 단계 우선 범위로 승인하더라도, 공통 캐시 수락 기준을 별도로 처리하기 전에는 #155를 완료·종료하지 않는다.

수정 구현계획, 운영 소스 변경과 단계 커밋의 명시적 승인 전까지 `BLOCKED`를 유지한다. 공유 DB·외부 서비스, Issue 조작, push/merge는 수행하지 않는다.
