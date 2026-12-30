# 단계별 완료 보고서 — Task m100 / #71 (Stage 2)

| 항목 | 내용 |
|---|---|
| Task 번호 | #71 [COMMON] 소스 생성 설정 현행화 |
| 단계 | 2 — 타입 결함 수정 |
| 작업 브랜치 | `local/task71` |
| 작성일 | 2026-10-23 |
| 상태 | 완료 |

---

## 1. 단계 목표

GenTest의 **타입 선언 오류**를 수정한다. dbml 대조 결과 C3 5건이 검출되었으나,
그중 4건은 단순 불일치가 아니라 **생성된 소스가 컴파일되지 않는** 결함이었다.

## 2. 핵심 발견 — `Ineger` 오타

`now-cm/now-cm-data/src/main/java/com/nowone/cm/data/info/FieldInfo.java` 의 2-인자 생성자:

```java
public FieldInfo(String fieldName, String fieldType) {
    this(fieldName, CamelSnakeUtil.toSnake(fieldName), fieldType);
}
```

7~8인자 생성자 내부의 타입 정규화(75~87행)는 **소문자 원시형 문자열**만 매핑한다.

```java
if ("int".equals(fieldType))      this.fieldType = "Integer";
else if ("long".equals(fieldType)) this.fieldType = "Long";
...
else                               this.fieldType = fieldType;   // ← 그대로 통과
```

따라서 `"Ineger"`(오타)는 정규화를 통과해 **타입 문자열 그대로 생성물에 출력**된다.
`FieldInfo` 의 `fieldType` 은 `String` 타입이라 **컴파일 오류가 발생하지 않으며**,
오직 생성된 도메인 소스에서만 깨진다. → 조용한 결함(silent defect).

## 3. 수행 내용

### 3.1 `Ineger` → `Integer` (4건)

| 파일 | 라인 | 변경 |
|---|---|---|
| `corp/mvc/CorpGroupGenTest.java` | 29 | `new FieldInfo("nodeDepth", "Integer")` |
| `hr/mvc/HrGroupGenTest.java` | 32 | `new FieldInfo("nodeDepth", "Integer")` |
| `am/mvc/AmResourceGenTest.java` | 40 | `new FieldInfo("nodeDepth", "Integer")` |
| `share/mvc/ShareGroupGenTest.java` | 30 | `new FieldInfo("nodeDepth", "Integer")` |

> 참고: `flm/mvc/FlmFileFolderGenTest.java:26` 은 원래 `"Integer"` 로 정상이었음.

### 3.2 `cache_value` BLOB 타입 (1건)

파일: `now-cm/now-cm-gen/src/test/java/com/nowone/cm/gen/source/share/mvc/ShareDbCacheGenTest.java`

dbml: `cache_value blob` → Java `byte[]`

```java
// 변경 전
fieldList.add(new FieldInfo("cacheValue", "cache_value", "String", false, 1, 4000, false, false));
// 변경 후
fieldList.add(new FieldInfo("cacheValue", "cache_value", "byte[]", false, 1, 4000, false, true));
```

`clob` 플래그를 `true` 로 지정. 동일 패턴의 `share/mvc/ShareSolidCacheGenTest.java:24` 를
참조 모델로 사용함.

## 4. 변경 파일 (5건)

```
corp/mvc/CorpGroupGenTest.java
hr/mvc/HrGroupGenTest.java
am/mvc/AmResourceGenTest.java
share/mvc/ShareGroupGenTest.java
share/mvc/ShareDbCacheGenTest.java
```

## 5. 검증

```bash
.\gradlew.bat :now-cm:now-cm-gen:compileTestJava
# BUILD SUCCESSFUL
```

잔존 오타 문자열 확인:

| 확인 대상 | 결과 |
|---|---|
| `Ineger` | **0건** |

> 참고: `ast_grep_replace` 도구가 `[APPLIED]` 를 보고했으나 실제 파일에 반영되지 않는
> 문제가 있어 `edit` 도구로 직접 적용 후 grep 으로 재확인함.

## 6. 계획 대비 차이

| 항목 | 계획 | 실제 | 사유 |
|---|---|---|---|
| 건수 | 5건 | 5건 | 동일 |

## 7. 잔여/후속

- `FieldInfo` 생성자에 타입 문자열 화이트리스트 검증을 넣으면 같은 유형의 오타를
  생성 단계에서 차단할 수 있음 → **후속 이슈로 분리 권장**
- `Ineger` 유형 오류는 `compileTestJava` 로는 검출 불가. 생성물 컴파일이 필수 검증 단계임

## 8. 승인 요청

Stage 2 결과를 확인하시고 승인해 주시면 Stage 3 을 진행하겠습니다.
