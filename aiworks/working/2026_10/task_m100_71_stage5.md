# 단계별 완료 보고서 — Task m100 / #71 (Stage 5)

| 항목 | 내용 |
|---|---|
| Task 번호 | #71 [COMMON] 소스 생성 설정 현행화 |
| 단계 | 5 — C2-a 컬럼명 오기 정정 및 최종 검증 |
| 작업 브랜치 | `local/task71` |
| 작성일 | 2026-10-23 |
| 상태 | 완료 |

---

## 1. 단계 목표

dbml 에 존재하지 않는 **잘못된 컬럼명 선언**을 제거한다.

`FieldInfo(fieldName, columnName, ...)` 의 `columnName` 이 실제 DB 컬럼명이 되므로,
오타가 있으면 **DB에 없는 컬럼으로 생성물에 출력**되어 런타임 실패를 유발한다.

## 2. 수행 내용 (5건)

| 파일 | 삭제한 잘못된 선언 | 남긴 올바른 선언 |
|---|---|---|
| `am/mvc/AmRoleGenTest` | `new FieldInfo("securitLevel", "Integer")` (필드명·컬럼명 오타) | `new FieldInfo("securityLevel", "security_level", "Long", false, 0, 0, false, false)` |
| `login/mvc/LoginAlkGenTest` | `new FieldInfo("thirdStr", "thire_str", ...)` (`thire`→`third` 오타) | `new FieldInfo("thirdStr", "third_str", "String", false, 0, 250, true, false)` |
| `login/mvc/LoginHistoryGenTest` | `new FieldInfo("successYn", "successYn", ...)` (컬럼명이 camelCase) | `new FieldInfo("successYn", "success_yn", "String", false, 0, 1, true, false)` |
| `login/mvc/LoginInUserGenTest` | `new FieldInfo("thirdStr", "thire_str", ...)` (`thire`→`third` 오타) | `new FieldInfo("thirdStr", "third_str", "String", false, 0, 250, true, false)` |
| `sync/mvc/SyncRunGenTest` | `new FieldInfo("scanCount", "Long")` (컬럼명 `scan_count`) | `new FieldInfo("scanedCount", "scaned_count", "Long")` |

`AmRoleGenTest` 에는 `// 보안등급(1-5)` 주석이 삭제되는 줄에 있었으므로 남기는 줄로 이동시켰다.

**주의**: Stage 3 에서 dbml 기준 컬럼을 추가하면서 위 5건과 **중복 선언**이 만들어졌다.
Stage 5 는 dbml 정의와 정확히 대응하는 선언 **하나만 남기고** 잘못된 선언을 제거하여 통합한다.

## 3. 변경 파일 (5건)

```
am/mvc/AmRoleGenTest.java        login/mvc/LoginAlkGenTest.java
login/mvc/LoginHistoryGenTest.java  login/mvc/LoginInUserGenTest.java
sync/mvc/SyncRunGenTest.java
```

## 4. 검증

### 4.1 컴파일

```bash
.\gradlew.bat :now-cm:now-cm-gen:compileTestJava
# BUILD SUCCESSFUL
```

### 4.2 오타 잔존 확인

| 확인 대상 | 결과 |
|---|---|
| `Ineger` | 0건 |
| `securit_level` | 0건 |
| `thire_str` | 0건 |
| `scan_count` | 0건 |
| `FieldInfo` 컬럼명 인자 `"successYn"` | 0건 (필드명 `successYn` 은 정상 유지) |

### 4.3 전체 테스트

```bash
.\gradlew.bat :now-cm:now-cm-gen:test
# 1598 tests completed, 1 failed
# DtoToGenInfo > gen_infoFormDTO() FAILED - java.lang.NullPointerException at DtoToGenInfo.java:16
```

**실패 1건은 본 작업과 무관한 기존 결함**임을 확인함:

- 실패 파일 `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/dto/DtoToGenInfo.java` 는
  **본 작업에서 수정하지 않은 파일** (`git status` 에 없음)
- 해당 파일 12행: `Class<?> cls = null; // CmPasswordChangedDTO.class;` — `cls` 가 `null` 하드코딩
- 16행 `cls.getDeclaredFields()` 에서 NPE 발생
- `git stash` 로 작업을 되돌린 **원본 상태에서도 동일하게 실패**함을 재현 검증

→ **기존 결함 (pre-existing)** 으로 본 작업의 회귀(regression)가 아님.

## 5. 최종 대조 결과

| 도메인 | dbml | GenTest | A(없음) | B(초과) | C1 | C2 | C3 | C4 |
|---|---|---|---|---|---|---|---|---|
| am | 10 | 11 | 0 | 1 | 0 | 0 | 0 | 0 |
| cms | 12 | 11 | 1 | 0 | 0 | 1 | 0 | 0 |
| corp | 3 | 4 | 0 | 1 | 0 | 1 | 0 | 0 |
| ct | 3 | 4 | 0 | 1 | 0 | 0 | 0 | 0 |
| flm | 11 | 8 | 3 | 0 | 0 | 0 | 0 | 0 |
| hr | 5 | 7 | 0 | 2 | 0 | 1 | 0 | 0 |
| login | 5 | 6 | 0 | 1 | 0 | 0 | 0 | 0 |
| share | 9 | 10 | 0 | 1 | 0 | 5 | 0 | 0 |
| sync | 3 | 3 | 0 | 0 | 0 | 0 | 0 | 0 |
| **합계** | **61** | **64** | **4** | **7** | **0** | **8** | **0** | **0** |

- **C1 / C3 / C4 = 0** (구조·타입·길이 완전 정합)
- A 4건: flm 3건(dbml `[현행화 미대상]` 명시), cms 1건(`now_cms_cnt_media_ref`, D-5 결정)
- B 7건: `*ModelCacheGenTest` 5건(D-2 유지), `now_hr_hier` / `now_passwd_history` 2건(D-3 보류)
- C2 8건: 모두 보류 대상(C2-b / C2-c)

## 6. 잔여/후속

| ID | 항목 | 상태 |
|---|---|---|
| D-1 | nullability 332건 | Out of Scope — 별도 이슈 |
| D-2 | `*ModelCacheGenTest` 5건 | 유지 |
| D-3 | `now_hr_hier`, `now_passwd_history` | 보류 — 별도 확인 |
| D-4 | C2-b / C2-c 8건 | 보류 — 실제 DB 정의 확인 필요 |
| — | `DtoToGenInfo` NPE | 기존 결함 — 별도 이슈 |
| — | `AbstractSourceGenTest.getBasePath()` macOS 하드코딩 | 별도 이슈 |

## 7. 승인 요청

Stage 5 결과와 전체 대조 결과를 확인하시고 승인해 주시면 최종 결과보고서를 작성하겠습니다.
