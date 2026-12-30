# M6 [#345](https://github.com/NowOne/now-msa/issues/345) 제품 조합과 화면 확장

기본 SPA가 HR 화면을 등록 목록에서 열고, 독립 솔루션은 패키지 공개 API로 CMS를 추가할 수 있다. Vitest 141건과 제품별 배포 청크, 독립 JS·TS 소비로 확인했다. 작업지시자가 최종 승인했으며 local/devel 통합과 핵심 검사를 마쳤다.

## 조합 결과

[시작 문서](../../plans/2026_12/task_m6_345.md) 범위에서 #339·342 기반을 유지했다. 제품 진입점에서 선택한 모듈만 정적 참조하므로 CMS를 제외하면 지연 청크도 생성되지 않는다.

```text
[제품 진입점] ─composeModules→ [의존성·충돌·교체 검사] ─성공→ [등록 목록] ─load→ [화면]
                                       └실패→ [출처와 충돌 ID]
```

[기본 SPA](../../../now-ui/now-js/src/main.ts)와 [독립 솔루션](../../../now-ui/now-js/examples/web/src/modules.ts)의 실제 조합은 다음과 같다.

```ts
const product = composeModules([hr]);
export const full = composeModules([hr, cms]);
```

| 입력 | 변경 전 | 변경 후 및 확인 결과 |
|---|---|---|
| 기본 SPA | HR 화면 직접 import | hr-dept-user 지연 로딩, CMS 표식 8개 모두 없음 |
| 독립 최소 | 조합 API 없음 | hr, Route 1개, 선택 등록 0, 화면 청크 1개 |
| 독립 전체 | 조합 API 없음 | hr·cms, Route 2개, cms.menu·cms.title(카탈로그와 컴포넌트)·cms.limit·cms.ko·cms.list, 화면 청크 2개 |

## 확장 계약

| 공개 지점 | 입력과 실행 | 결과와 종료 |
|---|---|---|
| Action 교체 | 소유자가 replaceable로 공개한 ID에 한 번만 지정. 입력·결과·권한·정리 식별자 일치 필수 | 문자열과 signal을 받고 문자열 value 및 dispose 반환. 권한은 서버에서도 검사 |
| Plugin | 한 createPlugin 인스턴스가 대상별로 즉시 설치 또는 등록 함수로 지연 로딩 | 재설치와 화면 종료 시 signal 중단 후 정리. 이전 해제는 무효 |
| extraActions·extraFields | 소유 화면이 공개한 위치 순서, 위치 안에서 order 오름차순과 동점 등록순. 문자열과 화면 signal 전달 | 포함·활성·권한을 노출과 호출에서 재평가. 거부 시 예외, 반환값과 오류 처리는 화면 담당 |
| Custom Page·Component | 등록된 load 함수로 페이지를 가져오거나 ID와 태그로 컴포넌트 등록 | mount에 루트와 signal 전달. 소유 화면에서 반환한 해제 함수 호출 |

[모듈 구현](../../../now-ui/now-js/src/application/modules.ts)과 [화면 확장 구현](../../../now-ui/now-js/src/application/extensions.ts)은 신뢰된 제품 코드에서 사용한다. 외부 URL 설치와 서버·DBML·GraphQL 스키마 변경은 없다. 전체 예제의 CMS는 조합 확인용이며 실제 서버 질의·브라우저 업무 전환은 후속 단계다. 복원 시 추가 등록을 제거하고 직전 조합으로 재빌드한다.

## 검증 1회차 · FINAL

### 대상과 독립성

GitHub NowOne/now-msa #345 전체 Batch 지시, Full HIGH 1단계. local/task345, D:/nowworks/wt/task345/now-msa. 기준 및 규칙 a972a32ebf75ec4140faaf37fc82546471635164. 시작 문서는 구현과 함께 커밋했다.

- 검증 HEAD d9d0ee8f33fe4ca265f58e991c317e09b2573e12 · 트리 ea6fb242a2f29ef97a8ee3272f0e771acd2e4746

### 수락 조건과 회귀

Windows, Node 24.24.0, pnpm 10.34.10, TypeScript 6.0.3, Vitest 5.1.2, Vite 8.4.4. 작업 트리의 aiworks/.scratch/345-suite.log와 345-graph.log에 실행 결과를 보관했다.

| 요구 | 실제 검사 | 관찰 및 판정 |
|---|---|---|
| S2-01 | modules.test.ts, pnpm test:consumer, node examples/verify-products.mjs | 의존 누락·순환·중복·복수 교체·대상 누락 및 비호환 거부. 누락 시 요청 출처와 없는 ID 표시. 교체 전후 입력·결과·해제 동일. 제품별 등록 및 청크 일치 |
| S2-02 | extensions.test.ts | 재설치 후 클릭 1회, 종료 후 추가 호출 0, 진행 표본 0. 늦은 설치·미공개 위치·URL 거부, 세 조건별 노출과 호출 차단 |
| 공통 | pnpm test | 기준 133 통과. 구현 전 공개 함수 부재 5건 실패 → 동일 5건 통과, 보강 3건 포함 최종 141 통과, 실패·누락·건너뜀 0 |
| 소비자 | pnpm typecheck, lint, format:check, build:app, build:sample, build:spa, test:consumer(라이브러리 빌드 포함) | 모두 종료 0. Git LF 원본으로 기존 생성 파일 대조, 생성 변경 0. D 드라이브 임시 폴더로 오프라인 저장소 공유 |
| 저장소 | python -B scripts/check-docs.py, graphify update . | 문서 오류 0, 그래프 55,294 노드. Gradle 등 153개 파일 구문 추출 경고로 TS 원본·실행 결과를 직접 대조 |
| 범위 | python -B scripts/quality/waterfall.py baseline·stage·final·report --risk HIGH 및 기준 SHA | now-js는 Gradle 검사 도메인 밖. 서버 회귀 제외, 패키지 전체 회귀 1회와 독립 핵심 재검사 적용 |

### 독립 검사와 판정

구현에 참여하지 않은 /root/verify345가 2026-12-20 01:08:43~01:09:16 KST에 기준 대비 16파일과 실행 원본을 검토했다. 검증 전후 HEAD·트리와 깨끗한 상태가 일치했다. 기존 검사 약화는 없었다.

- 전용 작업 트리에서 Vite 임시 파일 쓰기 권한을 확보한 뒤 vitest run src/application --reporter=verbose --no-cache 8/8 통과, node examples/verify-products.mjs 종료 0.
- 입력·결과·권한·해제 계약을 각각 바꿔 거부를 확인했다. 이전 지연 로더가 새 설치 뒤에 완료돼도 설치 1회, 정리 1회였다.
- 차단 결함 0건. 외부 플러그인 런타임 설치는 후속 범위다.
- 판정 PASS

## 최종 승인과 로컬 통합

보고 포함 약 9분/120분, 17파일/35파일, 2커밋/6커밋. 구현과 최종 결과보고서만 작업 브랜치에 남겼다. 작업지시자가 현재 채팅에서 “#345 최종 승인. local/devel에 통합해줘.”라고 승인했다.

- local/devel을 a972a32eb에서 9401b81d6으로 fast-forward 통합했다. 승인 트리 1db4bebd94b89341d0c6906f98b4a09c18a0ec06과 일치했다.
- 통합 후 동일 도구 버전으로 pnpm exec vitest run src/application --no-cache 8/8 통과. pnpm build:lib, pnpm build:spa, node examples/verify-products.mjs 모두 종료 0. 전체 예제에서만 CMS 청크가 생성됐다.
- 부서 사용자 청크는 HTML의 LF·CRLF 차이 62곳을 정규화하면 승인본과 일치했다. 기존 전체 회귀 141건과 독립 판정을 재사용했다.
- 통합 이후 작업 트리를 정리했다. 작업지시자의 승인에 따라 [검증 결과 댓글](https://github.com/NowOne/now-msa/issues/345#issuecomment-7876264791)을 게시하고 2026-12-20 07:58:49 KST에 이슈가 CLOSED·COMPLETED로 종료된 것을 확인했다. 원격 브랜치에는 푸시하지 않았다.
