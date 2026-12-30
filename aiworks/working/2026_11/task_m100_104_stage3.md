# Stage 3 완료보고서 — [#104] [CMS] 콘텐츠 미디어 참조 구현

- Issue: https://github.com/NowOne/now-msa/issues/104 · Milestone `m100`
- 브랜치: `local/task104` · Stage 3 / 5
- 실행 모드: Interactive (Stage별 승인)

---

## 1. Stage 3 목표

CMS 소유 검증 포트 `CmsMediaValidator` 의 실제 구현(`now-flm` 어댑터)을 실행 모듈에 두고, CMS 가 `now-flm` 에 직접 의존하지 않는 구조를 완성한다.

---

## 2. 변경 내용

| # | 작업 | 파일 |
|---|---|---|
| 3.1 | 어댑터 구현 — `FlmFileInterService.getFile(fileOid)` 조회 후 `FlmFile.DTO.getCompOid()` 와 `comp_oid` 비교. 소유 회사를 확인할 수 없으면 통과시키지 않는다 | `now-cms/now-cms-webmvc-server/src/main/java/com/nowone/web/mvc/spring/media/FlmMediaValidator.java` (신규) |
| 3.2 | 포트 조립 설정 — `now-flm` 공개 계약이 조립된 환경에서만 검증 포트를 제공한다. 조립되지 않은 환경에서는 포트가 없어 CMS 가 외부 참조 검증만 생략한다 | `now-cms/now-cms-webmvc-server/src/main/java/com/nowone/web/mvc/spring/config/CmsMediaValidatorConfig.java` (신규) |
| 3.3 | 어댑터 테스트 5건 | `now-cms/now-cms-webmvc-server/src/test/java/com/nowone/web/mvc/spring/media/FlmMediaValidatorTest.java` (신규) |

### 2.1 어댑터 판정 규칙

| 입력 | 판정 |
|---|---|
| 파일 없음 | `exists=false` · `findOwnerCompOid=null` → CMS 는 `DATA_NOT_FOUND` |
| 다른 회사 소유 | `exists=false` · `findOwnerCompOid=타회사` → CMS 는 `ACCESS_DENIED` |
| 소유 회사 확인 불가(`compOid` null) | `exists=false` · `findOwnerCompOid=null` → **존재만으로 통과시키지 않음** |
| 같은 회사 소유 | `exists=true` → 통과 |
| 필수 인자 공백 | `exists=false` · `findOwnerCompOid=null` |

### 2.2 조건 등록 선택 근거

어댑터를 `@Component` 로 직접 등록하면 `now-flm` 이 조립되지 않은 단독 CMS 서버에서 **빈 부재로 컨텍스트가 뜨지 않는다.** 그래서 `@Component` 를 제거하고 `@Configuration` 의 `@Bean` + `@ConditionalOnBean(FlmFileInterService.class)` 로 등록했다.

- `now-flm` 조립 O → 검증 포트 제공(소유권 강제)
- `now-flm` 미조립 → 포트 부재 → CMS 서비스의 `ObjectProvider.getIfAvailable()` 이 null 을 반환 → **외부 참조 검증만 생략**(§5.9.6 “CMS 단독 서버가 now-flm 없이 뜨면 CMS 기능이 전부 막히면 안 된다”)

---

## 3. 검증 결과

| 시각 | 명령 | 결과 | 근거 |
|---|---|---|---|
| 2026-11-09 | `./gradlew :now-cms:now-cms-webmvc-server:test --tests "*FlmMediaValidatorTest*"` | **PASS** | 5건 / 실패 0 (동일 회사·타 회사·파일 없음·소유 확인 불가·공백 인자) |
| 2026-11-09 | `now-cms` 5개 모듈 회귀 | **PASS** | 318건 / 실패 0 (Stage 2 와 동일) |
| 2026-11-09 | `now-cms-webmvc-server:test` | **PASS** | 5건 / 실패 0 |
| 2026-11-09 | `spotlessApply` (webmvc-server 포함) | **PASS** | BUILD SUCCESSFUL |

**미실행**: `:now-cm:now-cm-gen:test`(금지), 루트 `build`/`test`(금지), `now-cm-webui` `dist/` 재생성(금지), 실제 브라우저 E2E(#107·#108), 운영 DDL.

### 3.1 컨텍스트 부팅 검증 시도 → **미통과(선기존 결함)**

`now-cms-webmvc-server` 의 Spring 컨텍스트를 실제로 띄우는 검증(`@SpringBootTest`)을 시도했고 **부팅에 실패했다.** 원인은 Stage 3 변경이 아니라 **선기존 조립 결함**이다.

```
Caused by: NoSuchBeanDefinitionException: No qualifying bean of type
  'com.nowone.cm.crypto.service.CryptoService' available
  → Error creating bean with name 'defaultHttpCryptoResponseService' (now-cm-webmvc)
Caused by: NoSuchBeanDefinitionException: No qualifying bean of type
  'com.nowone.flm.service.FlmFileService' available
  → Error creating bean with name 'defaultFlmFileInterService' (now-flm-inter-default)
```

- `now-cms-webmvc-server/build.gradle` 에는 `now-flm-inter`·`now-flm-inter-default` 가 이미 dangling 상태로 포함되어 있고(어댑터 클래스만 빠져 있었다), 그 구현체가 요구하는 `FlmFileService` 구현(`now-flm-service-default`) 은 클래스패스에 없다.
- `now-cm-webmvc` 의 `CryptoService` 구현도 이 서버에 포함되지 않는다.
- **Stage 3 이전에도 동일하게 부팅되지 않는 상태였다.** 어댑터를 조건 등록으로 바꾼 뒤에는 신규 실패 유형이 사라지고 기존 실패만 남았다.
- 검증 실패 테스트를 커밋하지 않기 위해 컨텍스트 부팅 테스트는 **삭제**했다. 수정은 `build.gradle` 변경이 필요해 Stage 3 허용 파일 목록 밖이다.

---

## 4. 미해결 — 배치 지점 결정 요청 (F2) → **결정됨 (Stage 3 보완)**

**결정 (작업지시자, 2026-11-09): “CMS 단독 서버에 flm 전체 스택 조립” (선택지 3)**

Issue 수락조건 3(다른 tenant 미디어 참조 거부)이 운영 조합에서 강제되지 않는다.

- 실제 운영 조합인 `now-admin-mvc-server` 는 `now-flm` 전체 스택(`now-flm-inter-default`·`now-flm-service-default`·`now-flm-persistence-jpa`)을 포함하지만 **`now-cms-webmvc-server` 는 포함하지 않는다.** (`build.gradle` 은 `now-cms-webmvc` 만 참조)
- GLOSSARY §5.9.6 규약대로 배치한 어댑터는 따라서 **운영 조합에서 활성화되지 않는다** → 운영 환경에서는 CMS 가 검증 포트를 못 찾아 외부 참조 검증을 생략한다.
- 선택지:
  1. **어댑터를 `now-cms-webmvc`(양쪽 서버가 공통 참조하는 모듈)로 이동** — `now-cms-webmvc` 에 `now-flm-inter` 의존 추가 필요(빌드 변경).
  2. **운영 조합(`now-admin-mvc-server`)에 어댑터 모듈 연결** — `now-cms-webmvc-server` 를 운영 서버에 포함하면 CMS 단독 실행 앱이 섞여 부적합.
  3. **CMS 단독 서버에 flm 전체 스택을 조립** — `now-cms-webmvc-server/build.gradle` 에 `now-flm-service-default`·`now-flm-persistence-jpa` 추가. 선기존 부팅 실패도 함께 해소된다. ← **선택됨**
  4. **현 상태 유지** — 외부 참조 검증을 운영에서 생략하는 것으로 확정하고 잔여 위험으로 기록.

선택 1~3 은 모두 Stage 3 허용 파일 목록(`now-cms-webmvc-server`) 밖의 변경이므로 **재승인**이 필요하다.

### 4.1 Stage 3 보완 (선택지 3 적용) — 커밋 `Stage 3 보완`

| # | 작업 | 파일 |
|---|---|---|
| 3.4 | CMS 단독 서버에 `now-flm` 서비스·영속성 구현을 조립 | `now-cms/now-cms-webmvc-server/build.gradle` (`now-flm-service-default`·`now-flm-persistence-jpa` 추가) |
| 3.5 | 검증 포트 조립을 **무조건 등록**으로 변경 | `now-cms/now-cms-webmvc-server/.../config/CmsMediaValidatorConfig.java` — `@ConditionalOnBean` 제거 |
| 3.6 | 포트 조립 검증 테스트 | `now-cms/now-cms-webmvc-server/src/test/.../CmsMediaValidatorConfigTest.java` (신규) |

**설계 변경 근거**: `@ConditionalOnBean(FlmFileInterService.class)` 는 컴포넌트 스캔 빈과의 평가 순서가 보장되지 않아, **flm 계약 빈이 실제로 있어도 검증 포트가 조립되지 않는** 상황이 테스트에서 재현되었다. flm 스택을 이 서버에 조립하기로 결정했으므로, **검증 포트는 반드시 조립**되도록 바꾸고 스택 누락이 조용히 검증 생략으로 이어지지 않게 했다(스택 누락은 컨텍스트 기동 실패로 드러난다).

**효과**: `now-cms-webmvc-server` 에서 `FlmFileInterService` → `FlmFileService` 빈 부재로 발생하던 **선기존 부팅 실패가 해소**되었다(전체 컨텍스트 부팅 시도 시 남은 실패는 `now-cm` 암호화 모듈 `CryptoService` 빈 부재 1건뿐이며, 이는 CMS 미디어와 무관한 별개 결함이다).

**남는 조립 공백**: `now-admin-mvc-server` 조합은 여전히 `now-cms-webmvc-server` 를 포함하지 않아 **검증 어댑터가 없다.** 이 조합에서의 소유권 강제는 별도 조립 항목으로 남긴다(#108 운영 조립 검증 범위에 포함될 수 있다).


---

## 5. 위험·미해결 (Stage 2 Continuation)

1. **검증 포트가 운영 조합에서 비활성** — 위 §4 참조.
2. **DB UNIQUE 부재로 동시 요청 중복 가능** (D1 잔여 위험).
3. `now-cms-webmvc-server` 컨텍스트는 **선기존 결함으로 부팅되지 않는다** — 운영 검증(#108) 전까지 확인 필요.
4. CMS 단독 서버에서 flm 미조립 시 외부 참조 검증이 **생략**된다(설계된 동작). 소유권 강제는 운영 조합 조립에 의존한다.

---

## 6. 다음 단계 진입 조건

Stage 4 (InterService · GraphQL 공개 계약):
1. 본 Stage 3 보고서 승인
2. **§4 배치 지점 결정** (선택 1~4) — 선택 1~3 을 선택하면 해당 변경은 별도 Stage 로 분리해 승인 받는다
3. Stage 4 승인 범위 = `now-cms-inter`·`now-cms-inter-default`·`now-cms-graphql-service`·`-default`·`-default-controller`(main·test) · `now-admin-mvc-server` SDL 1개 파일 · `aiworks/working/2026_11/task_m100_104_stage4.md`
